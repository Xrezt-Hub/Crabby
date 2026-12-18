package com.crabby.studio

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.crabby.studio.data.ai.CrabbyAiService
import com.crabby.studio.data.ai.Forged3DModel
import com.crabby.studio.data.ai.ForgedGuiDesign
import com.crabby.studio.data.auth.QuickLoginPollStatus
import com.crabby.studio.data.auth.QuickSignInCodeResult
import com.crabby.studio.data.auth.RobloxAuthManager
import com.crabby.studio.data.mcp.CrabbyMcpRuntime
import com.crabby.studio.data.mcp.CrabbyMcpServer
import com.crabby.studio.data.mcp.McpForegroundService
import com.crabby.studio.data.model.AppNotification
import com.crabby.studio.data.model.AppSettings
import com.crabby.studio.data.model.AuthMethod
import com.crabby.studio.data.model.ChatMessage
import com.crabby.studio.data.model.ChatSession
import com.crabby.studio.data.model.CrabbyProject
import com.crabby.studio.data.model.MarketplaceAsset
import com.crabby.studio.data.model.McpLogEntry
import com.crabby.studio.data.model.RobloxUniverseInfo
import com.crabby.studio.data.model.RobloxUserSession
import com.crabby.studio.data.model.SceneClassName
import com.crabby.studio.data.model.SceneObject
import com.crabby.studio.data.model.ScriptFile
import com.crabby.studio.data.model.ScriptType
import com.crabby.studio.data.model.TerrainCell
import com.crabby.studio.data.model.TerrainMaterial
import com.crabby.studio.data.model.Vec3
import com.crabby.studio.data.roblox.OfficialRobloxTemplate
import com.crabby.studio.data.roblox.RbxlxSerializer
import com.crabby.studio.data.roblox.RobloxTemplateService
import com.crabby.studio.data.roblox.RobloxOpenCloudService
import com.crabby.studio.data.storage.CrabbyRepository
import com.crabby.studio.ui.components.MainTab
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID

data class CrabbyUiState(
    val currentTab: MainTab = MainTab.HOME,
    val showSplash: Boolean = true,
    val showSettings: Boolean = false,
    val showAuthScreen: Boolean = false,
    val showMcpScreen: Boolean = false,
    val showPublishScreen: Boolean = false,
    val showForgeScreen: Boolean = false,
    val showNotifications: Boolean = false,
    val projects: List<CrabbyProject> = emptyList(),
    val activeProjectId: String? = null,
    val selectedObjectId: String? = null,
    val openScriptIds: List<String> = emptyList(),
    val activeScriptId: String? = null,
    val studioSubMode: Int = 0, // 0 = 3D Viewport, 1 = Script Editor, 2 = Terrain
    val settings: AppSettings = AppSettings(),
    val session: RobloxUserSession = RobloxUserSession(),
    val quickSignInCode: QuickSignInCodeResult? = null,
    val quickSignInStatus: String? = null,
    val authLoading: Boolean = false,
    val authError: String? = null,
    val chatSessions: List<ChatSession> = emptyList(),
    val activeChatSessionId: String? = null,
    val aiLoading: Boolean = false,
    val completedLessons: Set<String> = emptySet(),
    val notifications: List<AppNotification> = emptyList(),
    val storageBytes: Long = 0L,
    val mcpServerRunning: Boolean = false,
    val mcpLanIp: String = "127.0.0.1",
    val mcpLogs: List<McpLogEntry> = emptyList(),
    val publishLoading: Boolean = false,
    val publishMessage: String? = null,
    val publishError: String? = null,
    val loadedUniverse: RobloxUniverseInfo? = null,
    val officialTemplates: List<OfficialRobloxTemplate> = RobloxTemplateService.measuredOfficialTemplates,
    val templateIconPaths: Map<Long, String> = emptyMap(),
    val loadingTemplatePlaceId: Long? = null,
    val statusBanner: String? = null
) {
    val activeProject: CrabbyProject?
        get() = projects.firstOrNull { it.id == activeProjectId }

    val activeChatSession: ChatSession?
        get() = chatSessions.firstOrNull { it.id == activeChatSessionId } ?: chatSessions.firstOrNull()

    val unreadNotifications: Int
        get() = notifications.count { !it.isRead }

    val mcpEndpointUrl: String
        get() = settings.mcpPublicRelayUrl.trim().ifBlank { "http://$mcpLanIp:${settings.mcpPort}/mcp" }
}

class CrabbyViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repo = CrabbyRepository(appContext)
    val authManager = RobloxAuthManager()
    private val aiService = CrabbyAiService()
    private val openCloud = RobloxOpenCloudService()
    private var quickLoginPollJob: Job? = null

    private val _uiState = MutableStateFlow(CrabbyUiState())
    val uiState: StateFlow<CrabbyUiState> = _uiState.asStateFlow()

    init {
        val projects = repo.loadProjects()
        val settings = repo.loadSettings()
        val session = repo.loadSession()
        val chats = repo.loadChatSessions()
        val lessons = repo.loadCompletedLessons()
        val notifications = repo.loadNotifications()
        val bytes = repo.calculateStorageBytes()
        val lanIp = CrabbyMcpServer.getLocalLanIp()

        val firstProj = projects.firstOrNull()
        CrabbyMcpRuntime.activeProjectIdHint = firstProj?.id

        _uiState.value = CrabbyUiState(
            showSplash = true,
            projects = projects,
            activeProjectId = null,
            selectedObjectId = firstProj?.objects?.firstOrNull()?.id,
            settings = settings,
            session = if (session.isExpired) RobloxUserSession() else session,
            chatSessions = chats,
            activeChatSessionId = chats.firstOrNull()?.id,
            completedLessons = lessons,
            notifications = notifications,
            storageBytes = bytes,
            mcpServerRunning = CrabbyMcpRuntime.isRunning.value,
            mcpLanIp = lanIp,
            mcpLogs = CrabbyMcpRuntime.logs.value
        )

        viewModelScope.launch {
            CrabbyMcpRuntime.isRunning.collect { running ->
                _uiState.update { it.copy(mcpServerRunning = running) }
            }
        }
        viewModelScope.launch {
            CrabbyMcpRuntime.logs.collect { logs ->
                _uiState.update { it.copy(mcpLogs = logs) }
            }
        }
        refreshOfficialRobloxTemplates()
        viewModelScope.launch {
            CrabbyMcpRuntime.projectsVersion.collect { version ->
                if (version > 0L) {
                    _uiState.update { it.copy(projects = repo.loadProjects()) }
                }
            }
        }
    }

    fun dismissSplash() {
        _uiState.update { it.copy(showSplash = false) }
    }

    fun completeOnboarding() {
        updateSettings { it.copy(hasCompletedOnboarding = true) }
    }

    fun selectTab(tab: MainTab) {
        _uiState.update {
            it.copy(
                currentTab = tab,
                showSettings = false,
                showAuthScreen = false,
                showMcpScreen = false,
                showPublishScreen = false,
                showForgeScreen = false,
                showNotifications = false
            )
        }
    }

    fun openSettings(open: Boolean) {
        _uiState.update {
            it.copy(
                showSettings = open,
                showMcpScreen = false,
                showPublishScreen = false,
                showForgeScreen = false,
                showNotifications = false,
                storageBytes = if (open) repo.calculateStorageBytes() else it.storageBytes
            )
        }
    }

    fun openMcpConnectors(open: Boolean) {
        _uiState.update {
            it.copy(
                showMcpScreen = open,
                showSettings = false,
                showAuthScreen = false,
                showPublishScreen = false,
                showForgeScreen = false,
                showNotifications = false,
                mcpLanIp = CrabbyMcpServer.getLocalLanIp()
            )
        }
    }

    fun openForgeScreen(open: Boolean) {
        _uiState.update {
            it.copy(
                showForgeScreen = open,
                showSettings = false,
                showAuthScreen = false,
                showMcpScreen = false,
                showPublishScreen = false,
                showNotifications = false
            )
        }
    }

    fun insertForged3DModel(model: Forged3DModel) {
        val targetId = _uiState.value.activeProjectId ?: _uiState.value.projects.firstOrNull()?.id
        if (targetId == null) {
            createProject(model.name, "Baseplate", openImmediately = true)
        }
        val projectId = _uiState.value.activeProjectId ?: _uiState.value.projects.first().id
        val idMap = model.objects.associate { it.id to UUID.randomUUID().toString() }
        val clonedObjects = model.objects.map { obj ->
            obj.copy(
                id = idMap[obj.id] ?: UUID.randomUUID().toString(),
                parentId = obj.parentId?.let { idMap[it] }
            )
        }
        val newScript = if (model.optionalLuauScript != null && model.optionalScriptName != null) {
            ScriptFile(
                name = model.optionalScriptName,
                type = ScriptType.Script,
                content = model.optionalLuauScript
            )
        } else null

        mutateProjects { list ->
            list.map { p ->
                if (p.id == projectId) {
                    p.copy(
                        objects = p.objects + clonedObjects,
                        scripts = if (newScript != null) p.scripts + newScript else p.scripts,
                        updatedAt = System.currentTimeMillis()
                    )
                } else p
            }
        }
        _uiState.update { state ->
            state.copy(
                activeProjectId = projectId,
                selectedObjectId = clonedObjects.firstOrNull { it.className != SceneClassName.Model }?.id ?: clonedObjects.firstOrNull()?.id,
                openScriptIds = if (newScript != null) (state.openScriptIds + newScript.id).distinct() else state.openScriptIds,
                activeScriptId = newScript?.id ?: state.activeScriptId,
                showForgeScreen = false,
                currentTab = MainTab.STUDIO,
                studioSubMode = 0,
                statusBanner = "Inserted forged 3D model \"${model.name}\" (${clonedObjects.size - 1} parts)!"
            )
        }
    }

    fun insertForgedGui(gui: ForgedGuiDesign) {
        val targetId = _uiState.value.activeProjectId ?: _uiState.value.projects.firstOrNull()?.id
        if (targetId == null) {
            createProject(gui.name, "Baseplate", openImmediately = true)
        }
        val projectId = _uiState.value.activeProjectId ?: _uiState.value.projects.first().id
        val script = ScriptFile(
            name = gui.name,
            type = ScriptType.LocalScript,
            content = gui.luauScript
        )
        mutateProjects { list ->
            list.map { p ->
                if (p.id == projectId) p.copy(scripts = p.scripts + script, updatedAt = System.currentTimeMillis()) else p
            }
        }
        _uiState.update { state ->
            state.copy(
                activeProjectId = projectId,
                openScriptIds = (state.openScriptIds + script.id).distinct(),
                activeScriptId = script.id,
                showForgeScreen = false,
                currentTab = MainTab.STUDIO,
                studioSubMode = 1,
                statusBanner = "Inserted Forge GUI \"${gui.name}\" into StarterPlayerScripts!"
            )
        }
    }

    fun openPublishScreen(open: Boolean) {
        _uiState.update {
            it.copy(
                showPublishScreen = open,
                showSettings = false,
                showAuthScreen = false,
                showMcpScreen = false,
                showNotifications = false,
                publishError = null,
                publishMessage = null
            )
        }
    }

    fun openAuth(open: Boolean) {
        _uiState.update {
            it.copy(showAuthScreen = open, showMcpScreen = false, showPublishScreen = false, authError = null, quickSignInCode = null)
        }
    }

    fun openNotifications(open: Boolean) {
        _uiState.update { it.copy(showNotifications = open) }
    }

    fun clearBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    private fun showBanner(msg: String) {
        _uiState.update { it.copy(statusBanner = msg) }
    }

    // ─── Roblox Open Cloud Publishing & Experience Profile Editing ───────────────

    fun updateProjectRobloxIds(projectId: String, universeId: String, placeId: String) {
        mutateProjects { list ->
            list.map { p ->
                if (p.id == projectId) p.copy(
                    robloxUniverseId = universeId.trim(),
                    robloxPlaceId = placeId.trim(),
                    updatedAt = System.currentTimeMillis()
                ) else p
            }
        }
    }

    fun createAndPublishNewRobloxExperience(projectId: String) {
        val proj = _uiState.value.projects.firstOrNull { it.id == projectId } ?: return
        val apiKey = _uiState.value.settings.robloxOpenCloudApiKey
        viewModelScope.launch {
            _uiState.update { it.copy(publishLoading = true, publishError = null, publishMessage = null) }
            val created = openCloud.createExperience(apiKey)
            if (created.isFailure) {
                _uiState.update {
                    it.copy(
                        publishLoading = false,
                        publishError = created.exceptionOrNull()?.message ?: "Could not create new Experience on Roblox"
                    )
                }
                return@launch
            }
            val exp = created.getOrThrow()
            mutateProjects { list ->
                list.map { p ->
                    if (p.id == proj.id) p.copy(
                        robloxUniverseId = exp.universeId,
                        robloxPlaceId = exp.rootPlaceId,
                        updatedAt = System.currentTimeMillis()
                    ) else p
                }
            }

            // Immediately publish the .rbxlx build into the newly created experience
            val xml = RbxlxSerializer.exportToRbxlx(proj)
            val pubRes = openCloud.publishPlace(
                universeId = exp.universeId,
                placeId = exp.rootPlaceId,
                apiKey = apiKey,
                rbxlxXml = xml,
                publishLive = true
            )
            val version = pubRes.getOrNull()
            val now = System.currentTimeMillis()
            if (version != null) {
                mutateProjects { list ->
                    list.map { p ->
                        if (p.id == proj.id) p.copy(lastPublishedVersion = version, lastPublishedAt = now, updatedAt = now) else p
                    }
                }
            }

            // Sync project title & description onto the newly created Roblox Experience
            val metaRes = openCloud.updateUniverse(
                universeId = exp.universeId,
                apiKey = apiKey,
                displayName = proj.name,
                description = proj.description.ifBlank { "Created with Crabby Mobile Studio" },
                desktopEnabled = true,
                mobileEnabled = true,
                tabletEnabled = true,
                consoleEnabled = false,
                voiceChatEnabled = false
            )

            _uiState.update {
                it.copy(
                    publishLoading = false,
                    loadedUniverse = metaRes.getOrNull() ?: it.loadedUniverse,
                    publishMessage = buildString {
                        append("Created new Roblox Experience (Universe ${exp.universeId}, Place ${exp.rootPlaceId})")
                        if (version != null) append(" and published Version #$version!")
                        append(" Tap 'Make Public' below to show it on your Roblox profile.")
                    },
                    publishError = if (pubRes.isFailure) pubRes.exceptionOrNull()?.message else null,
                    statusBanner = "New Roblox Experience created!"
                )
            }
        }
    }

    fun setProjectRobloxVisibility(projectId: String, universeId: String, makePublic: Boolean) {
        val apiKey = _uiState.value.settings.robloxOpenCloudApiKey
        viewModelScope.launch {
            _uiState.update { it.copy(publishLoading = true, publishError = null, publishMessage = null) }
            val res = openCloud.setUniversePublic(universeId, apiKey, makePublic)
            if (res.isSuccess) {
                val info = res.getOrThrow()
                mutateProjects { list ->
                    list.map { p ->
                        if (p.id == projectId) p.copy(robloxVisibility = info.visibility, updatedAt = System.currentTimeMillis()) else p
                    }
                }
                _uiState.update {
                    it.copy(
                        publishLoading = false,
                        loadedUniverse = info,
                        publishMessage = "Experience is now ${info.visibility} on Roblox!",
                        statusBanner = "Game visibility set to ${info.visibility}!"
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        publishLoading = false,
                        publishError = res.exceptionOrNull()?.message ?: "Failed to update visibility"
                    )
                }
            }
        }
    }

    fun markAddedToRobloxProfile(projectId: String, added: Boolean) {
        mutateProjects { list ->
            list.map { p ->
                if (p.id == projectId) p.copy(addedToRobloxProfile = added, updatedAt = System.currentTimeMillis()) else p
            }
        }
    }

    fun publishProjectToRoblox(projectId: String, publishLive: Boolean) {
        val proj = _uiState.value.projects.firstOrNull { it.id == projectId } ?: return
        val apiKey = _uiState.value.settings.robloxOpenCloudApiKey
        viewModelScope.launch {
            _uiState.update { it.copy(publishLoading = true, publishError = null, publishMessage = null) }
            val xml = RbxlxSerializer.exportToRbxlx(proj)
            val res = openCloud.publishPlace(
                universeId = proj.robloxUniverseId,
                placeId = proj.robloxPlaceId,
                apiKey = apiKey,
                rbxlxXml = xml,
                publishLive = publishLive
            )
            if (res.isSuccess) {
                val version = res.getOrThrow()
                val now = System.currentTimeMillis()
                mutateProjects { list ->
                    list.map { p ->
                        if (p.id == proj.id) p.copy(lastPublishedVersion = version, lastPublishedAt = now, updatedAt = now) else p
                    }
                }
                val actionWord = if (publishLive) "Published LIVE" else "Saved draft"
                _uiState.update {
                    it.copy(
                        publishLoading = false,
                        publishMessage = "$actionWord to Roblox! Version #$version",
                        statusBanner = "$actionWord (v$version) on Roblox!"
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        publishLoading = false,
                        publishError = res.exceptionOrNull()?.message ?: "Publish failed"
                    )
                }
            }
        }
    }

    fun fetchRobloxUniverseProfile(universeId: String) {
        val apiKey = _uiState.value.settings.robloxOpenCloudApiKey
        viewModelScope.launch {
            _uiState.update { it.copy(publishLoading = true, publishError = null, publishMessage = null) }
            val res = openCloud.fetchUniverse(universeId, apiKey)
            if (res.isSuccess) {
                _uiState.update {
                    it.copy(
                        publishLoading = false,
                        loadedUniverse = res.getOrThrow(),
                        publishMessage = "Loaded live Roblox Experience metadata"
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        publishLoading = false,
                        publishError = res.exceptionOrNull()?.message ?: "Failed to load Experience"
                    )
                }
            }
        }
    }

    fun saveRobloxUniverseProfile(
        universeId: String,
        displayName: String,
        description: String,
        desktopEnabled: Boolean,
        mobileEnabled: Boolean,
        tabletEnabled: Boolean,
        consoleEnabled: Boolean,
        voiceChatEnabled: Boolean
    ) {
        val apiKey = _uiState.value.settings.robloxOpenCloudApiKey
        viewModelScope.launch {
            _uiState.update { it.copy(publishLoading = true, publishError = null, publishMessage = null) }
            val res = openCloud.updateUniverse(
                universeId = universeId,
                apiKey = apiKey,
                displayName = displayName,
                description = description,
                desktopEnabled = desktopEnabled,
                mobileEnabled = mobileEnabled,
                tabletEnabled = tabletEnabled,
                consoleEnabled = consoleEnabled,
                voiceChatEnabled = voiceChatEnabled
            )
            if (res.isSuccess) {
                _uiState.update {
                    it.copy(
                        publishLoading = false,
                        loadedUniverse = res.getOrThrow(),
                        publishMessage = "Updated Experience profile on Roblox!",
                        statusBanner = "Saved Experience settings to Roblox!"
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        publishLoading = false,
                        publishError = res.exceptionOrNull()?.message ?: "Update failed"
                    )
                }
            }
        }
    }

    // ─── Background MCP Foreground Service & Connectors ──────────────────────────

    fun toggleMcpServer() {
        if (_uiState.value.mcpServerRunning) {
            McpForegroundService.stopService(appContext)
            showBanner("Background MCP Server stopped")
        } else {
            val port = _uiState.value.settings.mcpPort
            val token = _uiState.value.settings.mcpAuthToken
            McpForegroundService.startService(appContext, port, token)
            _uiState.update {
                it.copy(
                    mcpLanIp = CrabbyMcpServer.getLocalLanIp(),
                    statusBanner = "Background MCP Service started on port $port"
                )
            }
        }
    }

    fun regenerateMcpToken() {
        val nextToken = "crabby_mcp_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        updateSettings { it.copy(mcpAuthToken = nextToken) }
        if (_uiState.value.mcpServerRunning) {
            McpForegroundService.startService(appContext, _uiState.value.settings.mcpPort, nextToken)
        }
        showBanner("Generated new MCP Bearer token")
    }

    fun runMcpSelfTest(clientLabel: String) {
        CrabbyMcpRuntime.runSelfTest(appContext, clientLabel)
        showBanner("Verified MCP JSON-RPC tools/list for $clientLabel!")
    }

    // ─── Auth & Account ──────────────────────────────────────────────────────────

    fun signInLocalGuest(displayName: String = "Crabby Builder") {
        val clean = displayName.trim().ifBlank { "Crabby Builder" }
        val session = RobloxUserSession(
            userId = "local_${UUID.randomUUID().toString().take(8)}",
            username = clean.lowercase().replace(" ", "_"),
            displayName = clean,
            authMethod = AuthMethod.LOCAL_GUEST,
            expiresAtEpochMs = 0L
        )
        repo.saveSession(session)
        _uiState.update {
            it.copy(
                session = session,
                showAuthScreen = false,
                authError = null,
                statusBanner = "Signed in as $clean (Local Studio Mode)"
            )
        }
    }

    fun startRobloxOAuth(context: Context) {
        val clientId = _uiState.value.settings.robloxOAuthClientId
        val result = authManager.launchRobloxOAuth(context, clientId)
        if (result.isFailure) {
            _uiState.update { it.copy(authError = result.exceptionOrNull()?.message) }
        } else {
            _uiState.update { it.copy(authError = null) }
        }
    }

    fun handleOAuthDeepLink(uri: Uri) {
        if (uri.scheme != "crabby" || uri.host != "auth") return
        viewModelScope.launch {
            _uiState.update { it.copy(authLoading = true, authError = null) }
            val result = authManager.handleOAuthCallback(uri)
            if (result.isSuccess) {
                val session = result.getOrThrow()
                repo.saveSession(session)
                _uiState.update {
                    it.copy(
                        session = session,
                        authLoading = false,
                        showAuthScreen = false,
                        statusBanner = "Connected Roblox account @${session.username}"
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        authLoading = false,
                        authError = result.exceptionOrNull()?.message ?: "OAuth login failed"
                    )
                }
            }
        }
    }

    fun generateQuickSignInCode(context: Context? = null) {
        quickLoginPollJob?.cancel()
        viewModelScope.launch {
            _uiState.update { it.copy(authLoading = true, authError = null, quickSignInStatus = "Requesting code from Roblox...") }
            val res = authManager.requestQuickSignInCode()
            if (res.isSuccess) {
                val quick = res.getOrThrow()
                if (context != null) {
                    authManager.copyCodeAndOpenBrowser(context, quick.code, quick.confirmUrl)
                }
                _uiState.update {
                    it.copy(
                        authLoading = false,
                        quickSignInCode = quick,
                        quickSignInStatus = "Code ${quick.code} copied! Paste it in your browser & tap Confirm.",
                        statusBanner = "Copied ${quick.code} & opened Roblox Quick Sign-In!"
                    )
                }
                startQuickSignInPolling(quick)
            } else {
                _uiState.update {
                    it.copy(
                        authLoading = false,
                        quickSignInStatus = null,
                        authError = res.exceptionOrNull()?.message ?: "Could not request Quick Sign-In code from Roblox."
                    )
                }
            }
        }
    }

    fun copyQuickCodeAndOpen(context: Context) {
        val quick = _uiState.value.quickSignInCode ?: return
        authManager.copyCodeAndOpenBrowser(context, quick.code, quick.confirmUrl)
        _uiState.update {
            it.copy(statusBanner = "Copied ${quick.code} to clipboard & opened Roblox!")
        }
    }

    fun cancelQuickSignIn() {
        quickLoginPollJob?.cancel()
        quickLoginPollJob = null
        _uiState.update { it.copy(quickSignInCode = null, quickSignInStatus = null, authLoading = false) }
    }

    private fun startQuickSignInPolling(quick: QuickSignInCodeResult) {
        quickLoginPollJob?.cancel()
        quickLoginPollJob = viewModelScope.launch {
            var transientFailures = 0
            while (true) {
                delay(2000L)
                val poll = authManager.checkQuickSignInStatus(quick.code, quick.privateKey)
                if (poll.isFailure) {
                    val msg = poll.exceptionOrNull()?.message.orEmpty()
                    if (transientFailures < 6 && !msg.contains("extra verification", ignoreCase = true)) {
                        transientFailures++
                        continue
                    }
                    _uiState.update {
                        it.copy(
                            quickSignInCode = null,
                            quickSignInStatus = null,
                            authError = msg.ifBlank { "Quick Sign-In polling stopped." }
                        )
                    }
                    return@launch
                }
                transientFailures = 0
                when (val status = poll.getOrThrow()) {
                    is QuickLoginPollStatus.Created -> {
                        // Still waiting for user to paste the code on roblox.com
                    }
                    is QuickLoginPollStatus.UserLinked -> {
                        val acct = status.accountName?.let { "@$it" } ?: "your Roblox account"
                        _uiState.update {
                            it.copy(quickSignInStatus = "Linked to $acct — tap Confirm in your browser!")
                        }
                    }
                    is QuickLoginPollStatus.Validated -> {
                        _uiState.update { it.copy(quickSignInStatus = "Confirmed! Finishing Roblox sign-in...") }
                        val loginRes = authManager.finishQuickSignIn(quick.code, quick.privateKey)
                        if (loginRes.isSuccess) {
                            val session = loginRes.getOrThrow()
                            repo.saveSession(session)
                            _uiState.update {
                                it.copy(
                                    session = session,
                                    quickSignInCode = null,
                                    quickSignInStatus = null,
                                    authError = null,
                                    showAuthScreen = false,
                                    statusBanner = "Signed in to Roblox as @${session.username}!"
                                )
                            }
                        } else {
                            _uiState.update {
                                it.copy(
                                    quickSignInCode = null,
                                    quickSignInStatus = null,
                                    authError = loginRes.exceptionOrNull()?.message ?: "Failed to complete Roblox login."
                                )
                            }
                        }
                        return@launch
                    }
                    is QuickLoginPollStatus.Cancelled -> {
                        _uiState.update {
                            it.copy(
                                quickSignInCode = null,
                                quickSignInStatus = null,
                                authError = "Quick Sign-In was cancelled in the browser."
                            )
                        }
                        return@launch
                    }
                    is QuickLoginPollStatus.Expired -> {
                        _uiState.update {
                            it.copy(
                                quickSignInCode = null,
                                quickSignInStatus = null,
                                authError = "Quick Sign-In code expired. Tap Generate to get a fresh code."
                            )
                        }
                        return@launch
                    }
                }
            }
        }
    }

    fun signInWithRobloxCookie(rawCookie: String) {
        quickLoginPollJob?.cancel()
        viewModelScope.launch {
            _uiState.update { it.copy(authLoading = true, authError = null) }
            val res = authManager.verifyCookieAndFetchUser(rawCookie)
            if (res.isSuccess) {
                val session = res.getOrThrow()
                repo.saveSession(session)
                _uiState.update {
                    it.copy(
                        session = session,
                        authLoading = false,
                        quickSignInCode = null,
                        quickSignInStatus = null,
                        showAuthScreen = false,
                        statusBanner = "Signed in to Roblox as @${session.username}!"
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        authLoading = false,
                        authError = res.exceptionOrNull()?.message ?: "Invalid .ROBLOSECURITY cookie."
                    )
                }
            }
        }
    }

    fun logout() {
        quickLoginPollJob?.cancel()
        val empty = RobloxUserSession()
        repo.saveSession(empty)
        _uiState.update {
            it.copy(
                session = empty,
                quickSignInCode = null,
                quickSignInStatus = null,
                statusBanner = "Signed out of Crabby"
            )
        }
    }

    // ─── Project Management ──────────────────────────────────────────────────────

    fun refreshOfficialRobloxTemplates() {
        viewModelScope.launch {
            val templates = RobloxTemplateService.fetchOfficialTemplates()
            _uiState.update { it.copy(officialTemplates = templates) }
            val icons = RobloxTemplateService.fetchTemplateIcons(appContext, templates)
            if (icons.isNotEmpty()) {
                _uiState.update { it.copy(templateIconPaths = icons) }
            }
        }
    }

    /**
     * Ported from Rustudio: downloads the REAL Roblox Studio template place (.rbxl/.rbxlx)
     * from assetdelivery.roblox.com/v2/assetId/<placeId>, caches it locally, parses it into
     * 3D SceneObjects + Luau scripts, and falls back to the built-in template if offline/auth-gated.
     */
    fun createProjectFromOfficialTemplate(
        template: OfficialRobloxTemplate,
        customName: String = "",
        openImmediately: Boolean = true
    ) {
        val safeName = customName.trim().ifBlank { template.name }
        if (_uiState.value.loadingTemplatePlaceId != null) return

        _uiState.update {
            it.copy(
                loadingTemplatePlaceId = template.placeId,
                statusBanner = "Fetching ${template.name} (Place ${template.placeId}) from Roblox..."
            )
        }

        viewModelScope.launch {
            val cookie = _uiState.value.session.takeIf { it.authMethod == AuthMethod.ROBLOX_QUICK_SIGN_IN }?.accessToken?.takeIf { it.isNotBlank() }
            val result = RobloxTemplateService.downloadAndParseTemplate(
                context = appContext,
                template = template,
                projectName = safeName,
                robloxCookieOrToken = cookie
            )

            val (proj, banner) = result.fold(
                onSuccess = { dl ->
                    Pair(dl.project, "Loaded official ${template.name} (${dl.sourceLabel} • ${dl.project.objects.size} parts)")
                },
                onFailure = { err ->
                    val fallback = repo.createProjectFromTemplate(safeName, template.localFallbackId)
                        .copy(template = template.name, accentHex = template.accentHex)
                    val reason = err.message?.take(60) ?: "offline"
                    Pair(fallback, "Loaded ${template.name} built-in ($reason)")
                }
            )

            val updated = listOf(proj) + _uiState.value.projects
            repo.saveProjects(updated)
            if (openImmediately) CrabbyMcpRuntime.activeProjectIdHint = proj.id
            _uiState.update {
                it.copy(
                    projects = updated,
                    activeProjectId = if (openImmediately) proj.id else it.activeProjectId,
                    selectedObjectId = if (openImmediately) null else it.selectedObjectId,
                    openScriptIds = if (openImmediately) proj.scripts.take(1).map { s -> s.id } else it.openScriptIds,
                    activeScriptId = if (openImmediately) proj.scripts.firstOrNull()?.id else it.activeScriptId,
                    currentTab = if (openImmediately) MainTab.STUDIO else it.currentTab,
                    studioSubMode = if (openImmediately) 0 else it.studioSubMode,
                    loadingTemplatePlaceId = null,
                    storageBytes = repo.calculateStorageBytes(),
                    statusBanner = banner
                )
            }
        }
    }

    fun createProject(name: String, template: String, openImmediately: Boolean = true) {
        val safeName = name.trim().ifBlank { "Untitled Experience" }
        val proj = repo.createProjectFromTemplate(safeName, template)
        val updated = listOf(proj) + _uiState.value.projects
        repo.saveProjects(updated)
        if (openImmediately) CrabbyMcpRuntime.activeProjectIdHint = proj.id
        _uiState.update {
            it.copy(
                projects = updated,
                activeProjectId = if (openImmediately) proj.id else it.activeProjectId,
                selectedObjectId = if (openImmediately) null else it.selectedObjectId,
                openScriptIds = if (openImmediately) proj.scripts.take(1).map { s -> s.id } else it.openScriptIds,
                activeScriptId = if (openImmediately) proj.scripts.firstOrNull()?.id else it.activeScriptId,
                currentTab = if (openImmediately) MainTab.STUDIO else it.currentTab,
                studioSubMode = 0,
                statusBanner = "Created \"$safeName\""
            )
        }
    }

    fun openProject(projectId: String, subMode: Int = 0) {
        val proj = _uiState.value.projects.firstOrNull { it.id == projectId } ?: return
        CrabbyMcpRuntime.activeProjectIdHint = proj.id
        _uiState.update {
            it.copy(
                activeProjectId = proj.id,
                selectedObjectId = null,
                openScriptIds = proj.scripts.take(2).map { s -> s.id },
                activeScriptId = proj.scripts.firstOrNull()?.id,
                currentTab = MainTab.STUDIO,
                studioSubMode = subMode
            )
        }
    }

    fun closeActiveProject() {
        _uiState.update { it.copy(activeProjectId = null) }
    }

    fun setStudioSubMode(mode: Int) {
        _uiState.update { it.copy(studioSubMode = mode) }
    }

    fun renameProject(projectId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        mutateProjects { list ->
            list.map { if (it.id == projectId) it.copy(name = clean, updatedAt = System.currentTimeMillis()) else it }
        }
        showBanner("Renamed project to \"$clean\"")
    }

    fun duplicateProject(projectId: String) {
        val original = _uiState.value.projects.firstOrNull { it.id == projectId } ?: return
        val copy = original.copy(
            id = UUID.randomUUID().toString(),
            name = "${original.name} Copy",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        val updated = listOf(copy) + _uiState.value.projects
        repo.saveProjects(updated)
        _uiState.update { it.copy(projects = updated, statusBanner = "Duplicated \"${original.name}\"") }
    }

    fun deleteProject(projectId: String) {
        val updated = _uiState.value.projects.filterNot { it.id == projectId }
        repo.saveProjects(updated)
        _uiState.update {
            it.copy(
                projects = updated,
                activeProjectId = if (it.activeProjectId == projectId) null else it.activeProjectId,
                statusBanner = "Project deleted"
            )
        }
    }

    fun importRbxlxFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Unable to read selected file.")
                val fileName = uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.') ?: "ImportedPlace"
                val imported = RbxlxSerializer.importFromRbxlx(content, fileName)
                val updated = listOf(imported) + _uiState.value.projects
                repo.saveProjects(updated)
                CrabbyMcpRuntime.activeProjectIdHint = imported.id
                _uiState.update {
                    it.copy(
                        projects = updated,
                        activeProjectId = imported.id,
                        selectedObjectId = imported.objects.firstOrNull()?.id,
                        openScriptIds = imported.scripts.take(1).map { s -> s.id },
                        activeScriptId = imported.scripts.firstOrNull()?.id,
                        currentTab = MainTab.STUDIO,
                        statusBanner = "Imported ${imported.objects.size} objects & ${imported.scripts.size} scripts!"
                    )
                }
            }.onFailure { err ->
                showBanner("Import failed: ${err.message}")
            }
        }
    }

    fun exportActiveProjectRbxlx(context: Context) {
        val project = _uiState.value.activeProject ?: return
        runCatching {
            val xml = RbxlxSerializer.exportToRbxlx(project)
            val file = repo.writeExportFile("${project.name}.rbxlx", xml)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/xml"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "${project.name}.rbxlx (Crabby Studio)")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Export ${project.name}.rbxlx").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
            showBanner("Exported ${file.name}")
        }.onFailure { err ->
            showBanner("Export error: ${err.message}")
        }
    }

    // ─── 3D Scene & Terrain Operations ───────────────────────────────────────────

    fun selectSceneObject(objectId: String?) {
        _uiState.update { it.copy(selectedObjectId = objectId) }
    }

    fun addSceneObject(className: SceneClassName, parentId: String? = null) {
        val proj = _uiState.value.activeProject ?: return
        val count = proj.objects.count { it.className == className } + 1
        val newObj = SceneObject(
            name = "${className.displayName}$count",
            className = className,
            parentId = parentId,
            position = Vec3(((count % 5) - 2) * 3f, 2f, -((count % 4) * 2.5f)),
            size = when (className) {
                SceneClassName.SpawnLocation -> Vec3(6f, 1f, 6f)
                SceneClassName.SpherePart -> Vec3(3f, 3f, 3f)
                SceneClassName.CylinderPart -> Vec3(3f, 4f, 3f)
                else -> Vec3(4f, 2f, 4f)
            },
            colorHex = when (className) {
                SceneClassName.SpawnLocation -> 0xFF5EE8B7L
                SceneClassName.WedgePart -> 0xFFFF7AA2L
                SceneClassName.SpherePart -> 0xFFCDB4FFL
                else -> 0xFF9B6BFFL
            }
        )
        updateActiveProject { it.copy(objects = it.objects + newObj) }
        _uiState.update { it.copy(selectedObjectId = newObj.id) }
    }

    fun updateSceneObject(updatedObj: SceneObject) {
        updateActiveProject { proj ->
            proj.copy(objects = proj.objects.map { if (it.id == updatedObj.id) updatedObj else it })
        }
    }

    fun duplicateSelectedObject() {
        val proj = _uiState.value.activeProject ?: return
        val sel = proj.objects.firstOrNull { it.id == _uiState.value.selectedObjectId } ?: return
        val clone = sel.copy(
            id = UUID.randomUUID().toString(),
            name = "${sel.name}_Copy",
            position = Vec3(sel.position.x + 2f, sel.position.y, sel.position.z)
        )
        updateActiveProject { it.copy(objects = it.objects + clone) }
        _uiState.update { it.copy(selectedObjectId = clone.id) }
    }

    fun deleteSceneObject(objectId: String) {
        updateActiveProject { proj ->
            proj.copy(objects = proj.objects.filterNot { it.id == objectId || it.parentId == objectId })
        }
        _uiState.update { state ->
            state.copy(selectedObjectId = if (state.selectedObjectId == objectId) null else state.selectedObjectId)
        }
    }

    fun sculptTerrain(gridX: Int, gridZ: Int, deltaHeight: Float, material: TerrainMaterial, flatten: Boolean = false) {
        updateActiveProject { proj ->
            val existing = proj.terrain.associateBy { it.gridX to it.gridZ }.toMutableMap()
            val cur = existing[gridX to gridZ] ?: TerrainCell(gridX, gridZ, 0f, material)
            val nextH = if (flatten) 0f else (cur.height + deltaHeight).coerceIn(0f, 12f)
            existing[gridX to gridZ] = cur.copy(height = nextH, material = material)
            proj.copy(terrain = existing.values.toList())
        }
    }

    // ─── Script Editor Operations ────────────────────────────────────────────────

    fun createScript(name: String, type: ScriptType, initialCode: String? = null) {
        val proj = _uiState.value.activeProject ?: return
        val cleanName = name.trim().ifBlank { "${type.label}${proj.scripts.size + 1}" }
        val script = ScriptFile(
            name = cleanName,
            type = type,
            content = initialCode ?: "-- $cleanName (${type.label})\nlocal Players = game:GetService(\"Players\")\n\nprint(\"$cleanName running!\")\n"
        )
        updateActiveProject { it.copy(scripts = it.scripts + script) }
        _uiState.update { state ->
            state.copy(
                openScriptIds = (state.openScriptIds + script.id).distinct(),
                activeScriptId = script.id
            )
        }
    }

    fun openScriptTab(scriptId: String) {
        _uiState.update { state ->
            state.copy(
                openScriptIds = (state.openScriptIds + scriptId).distinct(),
                activeScriptId = scriptId
            )
        }
    }

    fun closeScriptTab(scriptId: String) {
        _uiState.update { state ->
            val nextTabs = state.openScriptIds.filterNot { it == scriptId }
            val nextActive = if (state.activeScriptId == scriptId) nextTabs.lastOrNull() else state.activeScriptId
            state.copy(openScriptIds = nextTabs, activeScriptId = nextActive)
        }
    }

    fun updateScriptContent(scriptId: String, newContent: String) {
        updateActiveProject { proj ->
            proj.copy(
                scripts = proj.scripts.map {
                    if (it.id == scriptId) it.copy(content = newContent, lastModified = System.currentTimeMillis()) else it
                }
            )
        }
    }

    fun deleteScript(scriptId: String) {
        updateActiveProject { proj ->
            proj.copy(scripts = proj.scripts.filterNot { it.id == scriptId })
        }
        closeScriptTab(scriptId)
    }

    fun sendScriptToCrabbyAi(script: ScriptFile) {
        val prompt = "Review and improve this Roblox ${script.type.label} named '${script.name}', and explain any potential issues:\n```lua\n${script.content}\n```"
        _uiState.update { it.copy(currentTab = MainTab.CHAT) }
        sendAiMessage(prompt)
    }

    // ─── Crabby AI Assistant ─────────────────────────────────────────────────────

    fun newChatSession() {
        val session = ChatSession(
            title = "Chat ${_uiState.value.chatSessions.size + 1}",
            messages = listOf(
                ChatMessage(
                    isUser = false,
                    text = "Fresh workspace, fresh ideas! 🦀 What are we building or scripting today?"
                )
            )
        )
        val updated = listOf(session) + _uiState.value.chatSessions
        repo.saveChatSessions(updated)
        _uiState.update { it.copy(chatSessions = updated, activeChatSessionId = session.id) }
    }

    fun selectChatSession(sessionId: String) {
        _uiState.update { it.copy(activeChatSessionId = sessionId) }
    }

    fun deleteChatSession(sessionId: String) {
        val remaining = _uiState.value.chatSessions.filterNot { it.id == sessionId }
        val ensured = remaining.ifEmpty {
            listOf(
                ChatSession(
                    title = "Crabby AI",
                    messages = listOf(ChatMessage(isUser = false, text = "Ready to help with Luau & Roblox Studio! 🦀"))
                )
            )
        }
        repo.saveChatSessions(ensured)
        _uiState.update {
            it.copy(
                chatSessions = ensured,
                activeChatSessionId = ensured.first().id
            )
        }
    }

    fun sendAiMessage(text: String) {
        val prompt = text.trim()
        if (prompt.isEmpty() || _uiState.value.aiLoading) return
        val session = _uiState.value.activeChatSession ?: return
        val userMsg = ChatMessage(isUser = true, text = prompt)
        val newTitle = if (session.messages.size <= 1) prompt.take(28) else session.title
        updateChatSession(session.id) {
            it.copy(title = newTitle, updatedAt = System.currentTimeMillis(), messages = it.messages + userMsg)
        }

        viewModelScope.launch {
            _uiState.update { it.copy(aiLoading = true) }
            val reply = aiService.askCrabby(prompt, _uiState.value.settings, _uiState.value.activeProject)
            val botMsg = ChatMessage(isUser = false, text = reply)
            updateChatSession(session.id) {
                it.copy(updatedAt = System.currentTimeMillis(), messages = it.messages + botMsg)
            }
            _uiState.update { it.copy(aiLoading = false) }
        }
    }

    fun regenerateLastAiReply() {
        val session = _uiState.value.activeChatSession ?: return
        val lastUser = session.messages.lastOrNull { it.isUser } ?: return
        val trimmed = if (session.messages.lastOrNull()?.isUser == false) {
            session.messages.dropLast(1)
        } else session.messages

        updateChatSession(session.id) { it.copy(messages = trimmed) }
        viewModelScope.launch {
            _uiState.update { it.copy(aiLoading = true) }
            val reply = aiService.askCrabby(lastUser.text, _uiState.value.settings, _uiState.value.activeProject)
            updateChatSession(session.id) {
                it.copy(updatedAt = System.currentTimeMillis(), messages = it.messages + ChatMessage(isUser = false, text = reply))
            }
            _uiState.update { it.copy(aiLoading = false) }
        }
    }

    fun insertCodeIntoStudio(code: String, suggestedName: String = "CrabbyGenerated") {
        val targetProject = _uiState.value.activeProject ?: _uiState.value.projects.firstOrNull()
        if (targetProject == null) {
            createProject("AI Prototype", "Baseplate", openImmediately = true)
        }
        val activeId = _uiState.value.activeProjectId ?: _uiState.value.projects.first().id
        val script = ScriptFile(name = suggestedName, type = ScriptType.Script, content = code)
        mutateProjects { list ->
            list.map { p ->
                if (p.id == activeId) p.copy(scripts = p.scripts + script, updatedAt = System.currentTimeMillis()) else p
            }
        }
        _uiState.update { state ->
            state.copy(
                activeProjectId = activeId,
                openScriptIds = (state.openScriptIds + script.id).distinct(),
                activeScriptId = script.id,
                currentTab = MainTab.STUDIO,
                studioSubMode = 1,
                statusBanner = "Inserted \"$suggestedName\" into Studio!"
            )
        }
    }

    // ─── Marketplace & Learn ─────────────────────────────────────────────────────

    fun insertMarketplaceAsset(asset: MarketplaceAsset) {
        val targetId = _uiState.value.activeProjectId ?: _uiState.value.projects.firstOrNull()?.id
        if (targetId == null) {
            createProject("Marketplace World", "Baseplate", openImmediately = true)
        }
        val projectId = _uiState.value.activeProjectId ?: _uiState.value.projects.first().id
        val newObjects = asset.prefabObjects.map { it.copy(id = UUID.randomUUID().toString()) }
        val newScript = asset.luauCode?.let {
            ScriptFile(
                name = asset.scriptName ?: asset.title.replace(" ", ""),
                type = asset.scriptType,
                content = it
            )
        }

        mutateProjects { list ->
            list.map { p ->
                if (p.id == projectId) {
                    p.copy(
                        objects = p.objects + newObjects,
                        scripts = if (newScript != null) p.scripts + newScript else p.scripts,
                        updatedAt = System.currentTimeMillis()
                    )
                } else p
            }
        }

        _uiState.update { state ->
            state.copy(
                activeProjectId = projectId,
                selectedObjectId = newObjects.firstOrNull()?.id ?: state.selectedObjectId,
                openScriptIds = if (newScript != null) (state.openScriptIds + newScript.id).distinct() else state.openScriptIds,
                activeScriptId = newScript?.id ?: state.activeScriptId,
                currentTab = MainTab.STUDIO,
                studioSubMode = if (newObjects.isNotEmpty()) 0 else 1,
                statusBanner = "Inserted \"${asset.title}\" into your project!"
            )
        }
    }

    fun markLessonCompleted(lessonId: String) {
        val next = _uiState.value.completedLessons + lessonId
        repo.saveCompletedLessons(next)
        _uiState.update { it.copy(completedLessons = next, statusBanner = "Lesson completed! Great work 🦀") }
    }

    // ─── Notifications & Settings ────────────────────────────────────────────────

    fun markAllNotificationsRead() {
        val next = _uiState.value.notifications.map { it.copy(isRead = true) }
        repo.saveNotifications(next)
        _uiState.update { it.copy(notifications = next) }
    }

    fun clearNotifications() {
        repo.saveNotifications(emptyList())
        _uiState.update { it.copy(notifications = emptyList()) }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val next = transform(_uiState.value.settings)
        repo.saveSettings(next)
        _uiState.update { it.copy(settings = next) }
    }

    fun clearStorageCache() {
        repo.clearCache()
        _uiState.update {
            it.copy(
                storageBytes = repo.calculateStorageBytes(),
                statusBanner = "Cleared temporary exports and cache"
            )
        }
    }

    private fun updateActiveProject(transform: (CrabbyProject) -> CrabbyProject) {
        val activeId = _uiState.value.activeProjectId ?: return
        mutateProjects { list ->
            list.map { if (it.id == activeId) transform(it).copy(updatedAt = System.currentTimeMillis()) else it }
        }
    }

    private fun mutateProjects(transform: (List<CrabbyProject>) -> List<CrabbyProject>) {
        val next = transform(_uiState.value.projects)
        repo.saveProjects(next)
        _uiState.update { it.copy(projects = next) }
    }

    private fun updateChatSession(sessionId: String, transform: (ChatSession) -> ChatSession) {
        val next = _uiState.value.chatSessions.map { if (it.id == sessionId) transform(it) else it }
        repo.saveChatSessions(next)
        _uiState.update { it.copy(chatSessions = next) }
    }
}
