package com.crabby.studio.data.mcp

import android.content.Context
import com.crabby.studio.data.model.McpLogEntry
import com.crabby.studio.data.model.SceneObject
import com.crabby.studio.data.model.ScriptFile
import com.crabby.studio.data.storage.CrabbyRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Process-wide MCP runtime bridge shared between McpForegroundService and CrabbyViewModel.
 * Operates directly against CrabbyRepository so Claude, Gemini, and ChatGPT can read/modify
 * projects even while Crabby is in the background.
 */
object CrabbyMcpRuntime {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var server: CrabbyMcpServer? = null

    @Volatile
    var activeProjectIdHint: String? = null

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    private val _logs = MutableStateFlow<List<McpLogEntry>>(emptyList())
    val logs: StateFlow<List<McpLogEntry>> = _logs.asStateFlow()

    private val _projectsVersion = MutableStateFlow(0L)
    val projectsVersion: StateFlow<Long> = _projectsVersion.asStateFlow()

    private fun ensureServer(context: Context): CrabbyMcpServer {
        server?.let { return it }
        val appCtx = context.applicationContext
        val repo = CrabbyRepository(appCtx)
        val created = CrabbyMcpServer(
            scope = scope,
            getProjects = { repo.loadProjects() },
            getActiveProject = {
                val all = repo.loadProjects()
                all.firstOrNull { it.id == activeProjectIdHint } ?: all.firstOrNull()
            },
            onCreatePart = { name, cls, pos, size, colorHex, material ->
                val all = repo.loadProjects()
                val target = all.firstOrNull { it.id == activeProjectIdHint } ?: all.firstOrNull()
                    ?: return@CrabbyMcpServer null
                val obj = SceneObject(
                    name = name,
                    className = cls,
                    position = pos,
                    size = size,
                    colorHex = colorHex,
                    material = material
                )
                val updated = all.map { p ->
                    if (p.id == target.id) p.copy(objects = p.objects + obj, updatedAt = System.currentTimeMillis()) else p
                }
                repo.saveProjects(updated)
                _projectsVersion.update { it + 1 }
                obj
            },
            onDeleteObject = { objectId ->
                val all = repo.loadProjects()
                val target = all.firstOrNull { it.id == activeProjectIdHint } ?: all.firstOrNull()
                    ?: return@CrabbyMcpServer false
                val exists = target.objects.any { it.id == objectId }
                if (exists) {
                    val updated = all.map { p ->
                        if (p.id == target.id) p.copy(objects = p.objects.filterNot { it.id == objectId }, updatedAt = System.currentTimeMillis()) else p
                    }
                    repo.saveProjects(updated)
                    _projectsVersion.update { it + 1 }
                }
                exists
            },
            onWriteScript = { name, type, content ->
                val all = repo.loadProjects()
                val target = all.firstOrNull { it.id == activeProjectIdHint } ?: all.firstOrNull()
                    ?: return@CrabbyMcpServer "No active project."
                val existing = target.scripts.firstOrNull { it.name.equals(name, ignoreCase = true) }
                val updated = if (existing != null) {
                    all.map { p ->
                        if (p.id == target.id) {
                            p.copy(
                                scripts = p.scripts.map { s ->
                                    if (s.id == existing.id) s.copy(content = content, lastModified = System.currentTimeMillis()) else s
                                },
                                updatedAt = System.currentTimeMillis()
                            )
                        } else p
                    }
                } else {
                    val newScript = ScriptFile(name = name, type = type, content = content)
                    all.map { p ->
                        if (p.id == target.id) p.copy(scripts = p.scripts + newScript, updatedAt = System.currentTimeMillis()) else p
                    }
                }
                repo.saveProjects(updated)
                _projectsVersion.update { it + 1 }
                if (existing != null) "Updated script '${existing.name}' in '${target.name}'."
                else "Created ${type.label} '$name' in '${target.name}'."
            },
            onLog = { entry ->
                _logs.update { current -> (listOf(entry) + current).take(35) }
            }
        )
        server = created
        return created
    }

    fun start(context: Context, port: Int, authToken: String): Result<Int> {
        val srv = ensureServer(context)
        val res = srv.start(port, authToken)
        _isRunning.value = res.isSuccess
        return res
    }

    fun stop() {
        server?.stop()
        _isRunning.value = false
    }

    fun runSelfTest(context: Context, clientLabel: String) {
        val srv = ensureServer(context)
        val payload = """{"jsonrpc":"2.0","id":1,"method":"tools/list","params":{}}"""
        srv.processJsonRpc(payload, clientLabel = "$clientLabel (Test)")
    }
}
