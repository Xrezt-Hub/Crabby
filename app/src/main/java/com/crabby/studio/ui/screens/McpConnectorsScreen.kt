package com.crabby.studio.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crabby.studio.CrabbyUiState
import com.crabby.studio.CrabbyViewModel
import com.crabby.studio.data.mcp.CrabbyMcpServer
import com.crabby.studio.ui.components.CrabbyGlassCard
import com.crabby.studio.ui.components.CrabbyMascot
import com.crabby.studio.ui.components.CrabbyMood
import com.crabby.studio.ui.components.CrabbyPrimaryPill
import com.crabby.studio.ui.theme.LocalCrabbyPalette

@Composable
fun McpConnectorsScreen(
    state: CrabbyUiState,
    viewModel: CrabbyViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCrabbyPalette.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var selectedConnector by remember { mutableStateOf("CLAUDE") }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.toggleMcpServer()
    }

    val powerManager = remember(context) { context.getSystemService(Context.POWER_SERVICE) as PowerManager }
    val ignoringBattery = remember(context, state.mcpServerRunning) {
        powerManager.isIgnoringBatteryOptimizations(context.packageName)
    }

    val endpoint = state.mcpEndpointUrl
    val token = state.settings.mcpAuthToken

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 10.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
            }
            Column {
                Text("MCP Connectors", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                Text("Runs in background via Android Foreground Service", color = palette.textSecondary, fontSize = 12.sp)
            }
        }

        // Live MCP Foreground Service Control Card
        CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CrabbyMascot(
                        size = 52.dp,
                        mood = if (state.mcpServerRunning) CrabbyMood.CODING else CrabbyMood.HAPPY
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(if (state.mcpServerRunning) palette.mintSuccess else palette.textMuted)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (state.mcpServerRunning) "Background Service Online" else "MCP Server Stopped",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                        }
                        Text(
                            text = "JSON-RPC 2.0 • Stays alive in background",
                            color = palette.accentSoft,
                            fontSize = 11.sp
                        )
                    }
                }

                CrabbyPrimaryPill(
                    text = if (state.mcpServerRunning) "Stop" else "Start",
                    icon = if (state.mcpServerRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    onClick = {
                        if (!state.mcpServerRunning && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            viewModel.toggleMcpServer()
                        }
                    }
                )
            }

            Spacer(Modifier.height(10.dp))

            // Battery Optimization Keep-Alive Row
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (ignoringBattery) palette.mintSuccess.copy(alpha = 0.14f) else palette.amberWarn.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, if (ignoringBattery) palette.mintSuccess.copy(alpha = 0.35f) else palette.amberWarn.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (!ignoringBattery) {
                            runCatching {
                                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                            }
                        }
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            Icons.Rounded.BatteryChargingFull,
                            contentDescription = null,
                            tint = if (ignoringBattery) palette.mintSuccess else palette.amberWarn,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (ignoringBattery) "Unrestricted background battery active" else "Allow unrestricted background battery (prevents Doze sleep)",
                            color = palette.textPrimary,
                            fontSize = 11.sp
                        )
                    }
                    if (!ignoringBattery) {
                        Text("Allow →", color = palette.amberWarn, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Endpoint + Copy
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.bgDeep)
                    .padding(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("MCP ENDPOINT URL", color = palette.textMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(endpoint, color = palette.accentSoft, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                    }
                    IconButton(onClick = { clipboard.setText(AnnotatedString(endpoint)) }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy URL", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Bearer Token + Regenerate
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.bgDeep)
                    .padding(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("BEARER AUTH TOKEN", color = palette.textMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(token, color = palette.mintSuccess, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                    }
                    Row {
                        IconButton(onClick = { clipboard.setText(AnnotatedString(token)) }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Token", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { viewModel.regenerateMcpToken() }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Regenerate Token", tint = palette.accentSoft, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Optional Public Relay / Tunnel URL
            OutlinedTextField(
                value = state.settings.mcpPublicRelayUrl,
                onValueChange = { url -> viewModel.updateSettings { it.copy(mcpPublicRelayUrl = url) } },
                label = { Text("Public Tunnel / Cloudflare Relay URL (Optional)") },
                placeholder = { Text("https://crabby-mcp.your-worker.workers.dev/mcp") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Connector Selector Tabs: Claude | Gemini | ChatGPT
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(
                Triple("CLAUDE", "Claude", Color(0xFFE08D5B)),
                Triple("GEMINI", "Gemini", Color(0xFF9B6BFF)),
                Triple("CHATGPT", "ChatGPT", Color(0xFF5EE8B7))
            ).forEach { (key, label, dotColor) ->
                val active = selectedConnector == key
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (active) dotColor.copy(alpha = 0.22f) else palette.surfaceGlass,
                    border = BorderStroke(1.dp, if (active) dotColor else palette.borderSubtle),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { selectedConnector = key }
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 11.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor))
                        Spacer(Modifier.width(6.dp))
                        Text(label, color = if (active) palette.textPrimary else palette.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Connector Details & 1-Tap Copy Config Card
        val (title, instructions, snippet, clientName) = when (selectedConnector) {
            "GEMINI" -> Quad(
                "Gemini MCP Connector",
                "Paste into ~/.gemini/settings.json (Gemini CLI) or your Gemini MCP extension settings. Supports Streamable HTTP directly.",
                CrabbyMcpServer.buildGeminiMcpConfig(endpoint, token),
                "Gemini"
            )
            "CHATGPT" -> Quad(
                "ChatGPT MCP Connector",
                "In ChatGPT Settings → Connectors (Developer Mode) → Create Custom MCP Connector, enter the Streamable HTTP URL and Bearer Token below.",
                CrabbyMcpServer.buildChatGptConnectorSummary(endpoint, token),
                "ChatGPT"
            )
            else -> Quad(
                "Claude MCP Connector",
                "For Claude Desktop, paste into claude_desktop_config.json. For Claude.ai Web/Mobile Connectors, paste the Public Tunnel URL + Bearer token.",
                CrabbyMcpServer.buildClaudeDesktopConfig(endpoint, token),
                "Claude"
            )
        }

        CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Hub, contentDescription = null, tint = palette.accentSoft, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            }
            Spacer(Modifier.height(6.dp))
            Text(instructions, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
            Spacer(Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0C0816))
                    .padding(12.dp)
            ) {
                Text(
                    text = snippet,
                    color = palette.accentSoft,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CrabbyPrimaryPill(
                    text = "Copy Config",
                    icon = Icons.Rounded.ContentCopy,
                    onClick = { clipboard.setText(AnnotatedString(snippet)) },
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.bgElevated,
                    border = BorderStroke(1.dp, palette.borderSubtle),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { viewModel.runMcpSelfTest(clientName) }
                ) {
                    Box(modifier = Modifier.padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                        Text("Test Tools", color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Exposed MCP Tools List
        CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Exposed Crabby Studio Tools (7)", style = MaterialTheme.typography.titleMedium, color = palette.accentSoft)
            Spacer(Modifier.height(6.dp))
            val tools = listOf(
                "list_projects" to "List all Roblox projects in Crabby",
                "get_active_project" to "Inspect active 3D Workspace & scripts",
                "create_part" to "Spawn 3D Parts, Spheres, Wedges, Models, Folders",
                "delete_object" to "Remove any 3D object by ID",
                "list_scripts" to "List Luau scripts in active project",
                "read_script" to "Read full Luau source code",
                "write_script" to "Create or edit Luau scripts live"
            )
            tools.forEach { (name, desc) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(name, color = palette.textPrimary, fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(8.dp))
                    Text(desc, color = palette.textSecondary, fontSize = 11.sp, modifier = Modifier.weight(1f))
                }
            }
        }

        // Live Activity Log
        CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Terminal, contentDescription = null, tint = palette.accentSoft, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Live MCP Activity", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            }
            Spacer(Modifier.height(8.dp))
            if (state.mcpLogs.isEmpty()) {
                Text("Start the background MCP service or tap 'Test Tools' to see live JSON-RPC traffic here.", color = palette.textMuted, fontSize = 12.sp)
            } else {
                state.mcpLogs.take(8).forEach { log ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (log.success) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = if (log.success) palette.mintSuccess else palette.coralHighlight,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "[${log.clientLabel}] ${log.method} — ${log.summary}",
                            color = palette.textSecondary,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}

private data class Quad(val a: String, val b: String, val c: String, val d: String)
