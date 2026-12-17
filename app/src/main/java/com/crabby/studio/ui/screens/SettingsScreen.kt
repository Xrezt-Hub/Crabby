package com.crabby.studio.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crabby.studio.BuildConfig
import com.crabby.studio.CrabbyUiState
import com.crabby.studio.CrabbyViewModel
import com.crabby.studio.ui.components.CrabbyGlassCard
import com.crabby.studio.ui.components.CrabbyMascot
import com.crabby.studio.ui.components.CrabbyMood
import com.crabby.studio.ui.components.CrabbyPrimaryPill
import com.crabby.studio.ui.theme.LocalCrabbyPalette

@Composable
fun SettingsScreen(
    state: CrabbyUiState,
    viewModel: CrabbyViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCrabbyPalette.current
    val settings = state.settings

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
            Text("Settings", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
        }

        // Publish & Edit Roblox Experiences Shortcut Card
        CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Publish & Edit on Roblox", style = MaterialTheme.typography.titleMedium, color = palette.accentSoft)
                    Text(
                        "Upload .rbxlx directly to your Roblox profile and edit Experience title, description & devices",
                        color = palette.textSecondary,
                        fontSize = 12.sp
                    )
                }
                Spacer(Modifier.width(8.dp))
                CrabbyPrimaryPill(
                    text = "Publish",
                    icon = Icons.Rounded.Publish,
                    onClick = { viewModel.openPublishScreen(true) }
                )
            }
        }

        // MCP Connectors Shortcut Card
        CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("MCP Connectors", style = MaterialTheme.typography.titleMedium, color = palette.accentSoft)
                    Text(
                        if (state.mcpServerRunning) "Background Service Online • Claude, Gemini & ChatGPT"
                        else "Connect Claude, Gemini & ChatGPT to Crabby Studio",
                        color = palette.textSecondary,
                        fontSize = 12.sp
                    )
                }
                Spacer(Modifier.width(8.dp))
                CrabbyPrimaryPill(
                    text = "Open",
                    icon = Icons.Rounded.Hub,
                    onClick = { viewModel.openMcpConnectors(true) }
                )
            }
        }

        // Account Settings
        CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Account & Roblox OAuth", style = MaterialTheme.typography.titleMedium, color = palette.accentSoft)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (state.session.isSignedIn) state.session.displayName else "Not signed in",
                        color = palette.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        if (state.session.isSignedIn) "@${state.session.username} (${state.session.authMethod.name})"
                        else "Connect via Roblox OAuth 2.0 or Local Mode",
                        color = palette.textSecondary,
                        fontSize = 12.sp
                    )
                }
                CrabbyPrimaryPill(
                    text = if (state.session.isSignedIn) "Manage" else "Sign In",
                    icon = Icons.Rounded.Person,
                    onClick = { viewModel.openAuth(true) }
                )
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = settings.robloxOAuthClientId,
                onValueChange = { id -> viewModel.updateSettings { it.copy(robloxOAuthClientId = id) } },
                label = { Text("Roblox OAuth 2.0 Client ID") },
                placeholder = { Text("Redirect URI: crabby://auth/callback") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Theme Settings
        CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Appearance & Theme", style = MaterialTheme.typography.titleMedium, color = palette.accentSoft)
            Spacer(Modifier.height(8.dp))
            Text("Surface Palette", color = palette.textSecondary, fontSize = 12.sp)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "AMETHYST_OBSIDIAN" to "Amethyst",
                    "MIDNIGHT_BERRY" to "Berry",
                    "ULTRA_VOID" to "Ultra Void"
                ).forEach { (key, label) ->
                    val active = settings.themePreset == key
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) palette.accentPrimary.copy(alpha = 0.25f) else palette.bgElevated,
                        border = BorderStroke(1.dp, if (active) palette.accentPrimary else palette.borderSubtle),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { viewModel.updateSettings { it.copy(themePreset = key) } }
                    ) {
                        Text(label, color = if (active) palette.accentSoft else palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(10.dp))
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("Accent Glow", color = palette.textSecondary, fontSize = 12.sp)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "LAVENDER" to "Lavender",
                    "ORCHID" to "Orchid",
                    "MINT_VIOLET" to "Indigo",
                    "ROSE_PLUM" to "Plum"
                ).forEach { (key, label) ->
                    val active = settings.accentPreset == key
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) palette.accentPrimary.copy(alpha = 0.25f) else palette.bgElevated,
                        border = BorderStroke(1.dp, if (active) palette.accentPrimary else palette.borderSubtle),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { viewModel.updateSettings { it.copy(accentPreset = key) } }
                    ) {
                        Text(label, color = if (active) palette.accentSoft else palette.textPrimary, fontSize = 11.sp, modifier = Modifier.padding(8.dp))
                    }
                }
            }
        }

        // Editor Settings
        CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Luau Script Editor", style = MaterialTheme.typography.titleMedium, color = palette.accentSoft)
            Spacer(Modifier.height(8.dp))
            Text("Font Size: ${settings.editorFontSizeSp}sp", color = palette.textPrimary, fontSize = 13.sp)
            Slider(
                value = settings.editorFontSizeSp.toFloat(),
                onValueChange = { v -> viewModel.updateSettings { it.copy(editorFontSizeSp = v.toInt()) } },
                valueRange = 11f..18f
            )
            SettingToggle("Line Numbers", settings.editorLineNumbers) { v -> viewModel.updateSettings { it.copy(editorLineNumbers = v) } }
            SettingToggle("Autocomplete", settings.editorAutoComplete) { v -> viewModel.updateSettings { it.copy(editorAutoComplete = v) } }
            SettingToggle("Auto-Indentation", settings.editorAutoIndent) { v -> viewModel.updateSettings { it.copy(editorAutoIndent = v) } }
            SettingToggle("Word Wrap", settings.editorWordWrap) { v -> viewModel.updateSettings { it.copy(editorWordWrap = v) } }
        }

        // Crabby AI Configuration
        CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Crabby AI Assistant", style = MaterialTheme.typography.titleMedium, color = palette.accentSoft)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("BUILT_IN" to "Built-in", "GEMINI" to "Gemini", "OPENAI" to "OpenAI").forEach { (key, label) ->
                    val active = settings.aiProvider == key
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) palette.accentPrimary.copy(alpha = 0.25f) else palette.bgElevated,
                        border = BorderStroke(1.dp, if (active) palette.accentPrimary else palette.borderSubtle),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { viewModel.updateSettings { it.copy(aiProvider = key) } }
                    ) {
                        Text(label, color = if (active) palette.accentSoft else palette.textPrimary, fontSize = 12.sp, modifier = Modifier.padding(10.dp))
                    }
                }
            }
            if (settings.aiProvider != "BUILT_IN") {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = settings.aiApiKey,
                    onValueChange = { k -> viewModel.updateSettings { it.copy(aiApiKey = k) } },
                    label = { Text("${settings.aiProvider} API Key") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = settings.aiModel,
                    onValueChange = { m -> viewModel.updateSettings { it.copy(aiModel = m) } },
                    label = { Text("Model Name") },
                    placeholder = { Text("gemini-2.0-flash or gpt-4o-mini") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Notifications, Haptics & Privacy
        CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Notifications, Haptics & Privacy", style = MaterialTheme.typography.titleMedium, color = palette.accentSoft)
            Spacer(Modifier.height(6.dp))
            SettingToggle("Notifications", settings.notificationsEnabled) { v -> viewModel.updateSettings { it.copy(notificationsEnabled = v) } }
            SettingToggle("Navigation Haptic Feedback", settings.hapticFeedback) { v -> viewModel.updateSettings { it.copy(hapticFeedback = v) } }
            SettingToggle("Anonymous Diagnostics", settings.analyticsEnabled) { v -> viewModel.updateSettings { it.copy(analyticsEnabled = v) } }
        }

        // Storage Management
        CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Storage Management", style = MaterialTheme.typography.titleMedium, color = palette.accentSoft)
            Spacer(Modifier.height(6.dp))
            val kb = (state.storageBytes / 1024.0)
            Text("Local projects & cache: ${"%.1f".format(kb)} KB", color = palette.textPrimary, fontSize = 13.sp)
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.bgElevated,
                border = BorderStroke(1.dp, palette.borderSubtle),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.clearStorageCache() }
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = palette.accentSoft)
                    Spacer(Modifier.width(8.dp))
                    Text("Clear Export & Temp Cache", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }
        }

        // About Crabby
        CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CrabbyMascot(size = 56.dp, mood = CrabbyMood.HAPPY)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Crabby Mobile Studio", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    Text("Version ${BuildConfig.VERSION_NAME} • Built with Kotlin & Jetpack Compose", color = palette.textSecondary, fontSize = 12.sp)
                    Text("Independent mobile Roblox companion — not affiliated with Roblox Corp.", color = palette.textMuted, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun SettingToggle(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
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
