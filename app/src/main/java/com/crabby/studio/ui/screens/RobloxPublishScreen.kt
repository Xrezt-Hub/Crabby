package com.crabby.studio.ui.screens

import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crabby.studio.CrabbyUiState
import com.crabby.studio.CrabbyViewModel
import com.crabby.studio.ui.components.CrabbyGlassCard
import com.crabby.studio.ui.components.CrabbyMascot
import com.crabby.studio.ui.components.CrabbyMood
import com.crabby.studio.ui.components.CrabbyPrimaryPill
import com.crabby.studio.ui.theme.LocalCrabbyPalette

@Composable
fun RobloxPublishScreen(
    state: CrabbyUiState,
    viewModel: CrabbyViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCrabbyPalette.current
    val context = LocalContext.current

    val project = state.activeProject ?: state.projects.firstOrNull()
    var universeId by remember(project?.id, project?.robloxUniverseId) { mutableStateOf(project?.robloxUniverseId.orEmpty()) }
    var placeId by remember(project?.id, project?.robloxPlaceId) { mutableStateOf(project?.robloxPlaceId.orEmpty()) }

    val loaded = state.loadedUniverse
    val currentVisibility = (loaded?.visibility ?: project?.robloxVisibility ?: "PRIVATE").uppercase()
    val isPublic = currentVisibility == "PUBLIC"

    var expName by remember(loaded?.displayName, project?.name) {
        mutableStateOf(loaded?.displayName ?: project?.name.orEmpty())
    }
    var expDesc by remember(loaded?.description, project?.description) {
        mutableStateOf(loaded?.description ?: project?.description.orEmpty())
    }
    var desktopEnabled by remember(loaded) { mutableStateOf(loaded?.desktopEnabled ?: true) }
    var mobileEnabled by remember(loaded) { mutableStateOf(loaded?.mobileEnabled ?: true) }
    var tabletEnabled by remember(loaded) { mutableStateOf(loaded?.tabletEnabled ?: true) }
    var consoleEnabled by remember(loaded) { mutableStateOf(loaded?.consoleEnabled ?: false) }
    var voiceChatEnabled by remember(loaded) { mutableStateOf(loaded?.voiceChatEnabled ?: false) }

    LaunchedEffect(universeId, placeId) {
        if (project != null) {
            viewModel.updateProjectRobloxIds(project.id, universeId, placeId)
        }
    }

    fun openBrowser(url: String) {
        runCatching {
            CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(context, Uri.parse(url))
        }
    }

    val robloxProfileCreationsUrl = if (state.session.userId.isNotBlank() && !state.session.userId.startsWith("local_")) {
        "https://www.roblox.com/users/${state.session.userId}/profile#!/creations"
    } else {
        "https://www.roblox.com/my/profile#!/creations"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 10.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
            }
            Column {
                Text("Publish to Roblox Profile", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                Text("Create, Publish, Set Public & Add to Profile", color = palette.textSecondary, fontSize = 12.sp)
            }
        }

        // Open Cloud API Key Setup Card
        CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CrabbyMascot(size = 50.dp, mood = if (state.publishLoading) CrabbyMood.THINKING else CrabbyMood.HAPPY)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Roblox Open Cloud Key", style = MaterialTheme.typography.titleMedium, color = palette.accentSoft)
                    Text(
                        "Enable universe-places:write, universe:write, and legacy-universe:manage on Creator Hub. Stored only on your device.",
                        color = palette.textSecondary,
                        fontSize = 11.sp
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = state.settings.robloxOpenCloudApiKey,
                onValueChange = { k -> viewModel.updateSettings { it.copy(robloxOpenCloudApiKey = k) } },
                label = { Text("x-api-key (Open Cloud API Key)") },
                leadingIcon = { Icon(Icons.Rounded.VpnKey, contentDescription = null, tint = palette.accentSoft) },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.bgElevated,
                border = BorderStroke(1.dp, palette.borderSubtle),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { openBrowser("https://create.roblox.com/dashboard/credentials") }
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, tint = palette.accentSoft, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open Roblox Creator Hub Credentials", color = palette.accentSoft, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (project == null) {
            CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Create or open a Crabby project first to publish it to Roblox.", color = palette.textSecondary)
            }
            return
        }

        // Target Experience & One-Tap Create / Publish Card
        CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Target Experience (${project.name})", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            if (project.lastPublishedVersion != null) {
                Text(
                    "Published on Roblox: Version #${project.lastPublishedVersion} • $currentVisibility",
                    color = if (isPublic) palette.mintSuccess else palette.accentSoft,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(10.dp))

            // One-Tap Create New Experience on Roblox
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.accentPrimary.copy(alpha = 0.2f),
                border = BorderStroke(1.dp, palette.accentPrimary.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !state.publishLoading) {
                        viewModel.createAndPublishNewRobloxExperience(project.id)
                    }
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.AddCircle, contentDescription = null, tint = palette.accentSoft, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Create Brand-New Game on Roblox & Publish", color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = universeId,
                    onValueChange = { universeId = it },
                    label = { Text("Universe ID") },
                    placeholder = { Text("Auto-filled or paste") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = placeId,
                    onValueChange = { placeId = it },
                    label = { Text("Place ID") },
                    placeholder = { Text("Auto-filled or paste") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(12.dp))

            if (state.publishLoading) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = palette.accentSoft)
                    Spacer(Modifier.width(10.dp))
                    Text("Syncing with Roblox Open Cloud...", color = palette.textSecondary, fontSize = 12.sp)
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CrabbyPrimaryPill(
                        text = "Publish Live",
                        icon = Icons.Rounded.Publish,
                        onClick = { viewModel.publishProjectToRoblox(project.id, publishLive = true) },
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.bgElevated,
                        border = BorderStroke(1.dp, palette.borderSubtle),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { viewModel.publishProjectToRoblox(project.id, publishLive = false) }
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 11.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.CloudUpload, contentDescription = null, tint = palette.accentSoft, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Save Draft", color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Status / Error Feedback
        if (state.publishMessage != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.mintSuccess.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, palette.mintSuccess.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(state.publishMessage, color = palette.mintSuccess, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(12.dp))
            }
        }
        if (state.publishError != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.coralHighlight.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, palette.coralHighlight.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(state.publishError, color = palette.coralHighlight, fontSize = 12.sp)
                    if (universeId.isNotBlank() && state.publishError.contains("Maturity", ignoreCase = true)) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.bgElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    openBrowser("https://create.roblox.com/dashboard/creations/experiences/${universeId.trim()}/audience")
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = palette.accentSoft, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Complete Maturity Questionnaire on Creator Hub", color = palette.accentSoft, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Add to Roblox Profile & Visibility Card
        CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Show on Your Roblox Profile", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    Text(
                        "Make your experience Public via Open Cloud, then pin it to your Roblox Profile's Creations tab.",
                        color = palette.textSecondary,
                        fontSize = 11.sp
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isPublic) palette.mintSuccess.copy(alpha = 0.2f) else palette.bgElevated,
                    border = BorderStroke(1.dp, if (isPublic) palette.mintSuccess else palette.borderSubtle)
                ) {
                    Text(
                        text = currentVisibility,
                        color = if (isPublic) palette.mintSuccess else palette.textSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CrabbyPrimaryPill(
                    text = if (isPublic) "Make Private" else "Make Public",
                    icon = if (isPublic) Icons.Rounded.Lock else Icons.Rounded.Public,
                    onClick = {
                        viewModel.setProjectRobloxVisibility(
                            projectId = project.id,
                            universeId = universeId,
                            makePublic = !isPublic
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
                if (universeId.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.bgElevated,
                        border = BorderStroke(1.dp, palette.borderSubtle),
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                openBrowser("https://create.roblox.com/dashboard/creations/experiences/${universeId.trim()}/audience")
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 11.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = palette.accentSoft, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Maturity Rating", color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (placeId.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.accentPrimary.copy(alpha = 0.16f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            viewModel.markAddedToRobloxProfile(project.id, true)
                            openBrowser("https://www.roblox.com/games/${placeId.trim()}")
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = palette.accentSoft, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open Game Page → Tap ⋯ → Add to Profile", color = palette.accentSoft, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.bgElevated,
                    border = BorderStroke(1.dp, palette.borderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { openBrowser(robloxProfileCreationsUrl) }
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("View My Roblox Profile Creations Tab", color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Live Roblox Experience Profile Editor (Universes API v2)
        CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Edit Experience on Roblox", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    Text(
                        loaded?.let { "Visibility: ${it.visibility}" } ?: "Load live settings from Roblox Open Cloud",
                        color = palette.accentSoft,
                        fontSize = 11.sp
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.bgElevated,
                    border = BorderStroke(1.dp, palette.borderSubtle),
                    modifier = Modifier.clickable { viewModel.fetchRobloxUniverseProfile(universeId) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Fetch", tint = palette.accentSoft, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Load Live", color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = expName,
                onValueChange = { expName = it },
                label = { Text("Experience Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = expDesc,
                onValueChange = { expDesc = it },
                label = { Text("Experience Description") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))

            PlatformToggle("Mobile Playable", mobileEnabled) { mobileEnabled = it }
            PlatformToggle("Desktop Playable", desktopEnabled) { desktopEnabled = it }
            PlatformToggle("Tablet Playable", tabletEnabled) { tabletEnabled = it }
            PlatformToggle("Console Playable", consoleEnabled) { consoleEnabled = it }
            PlatformToggle("Voice Chat Enabled", voiceChatEnabled) { voiceChatEnabled = it }

            Spacer(Modifier.height(10.dp))

            CrabbyPrimaryPill(
                text = "Save Changes to Roblox",
                icon = Icons.Rounded.Save,
                onClick = {
                    viewModel.saveRobloxUniverseProfile(
                        universeId = universeId,
                        displayName = expName,
                        description = expDesc,
                        desktopEnabled = desktopEnabled,
                        mobileEnabled = mobileEnabled,
                        tabletEnabled = tabletEnabled,
                        consoleEnabled = consoleEnabled,
                        voiceChatEnabled = voiceChatEnabled
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun PlatformToggle(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val palette = LocalCrabbyPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = palette.textPrimary, fontSize = 13.sp)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
