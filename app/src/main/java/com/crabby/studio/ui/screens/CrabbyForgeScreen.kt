package com.crabby.studio.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crabby.studio.CrabbyUiState
import com.crabby.studio.CrabbyViewModel
import com.crabby.studio.data.ai.CrabbyForgeEngine
import com.crabby.studio.data.ai.ForgeStyle
import com.crabby.studio.data.ai.ForgedGuiDesign
import com.crabby.studio.data.model.PartMaterial
import com.crabby.studio.ui.components.CrabbyGlassCard
import com.crabby.studio.ui.components.CrabbyMascot
import com.crabby.studio.ui.components.CrabbyMood
import com.crabby.studio.ui.components.CrabbyPrimaryPill
import com.crabby.studio.ui.studio.AxisLock
import com.crabby.studio.ui.studio.TransformTool
import com.crabby.studio.ui.studio.Viewport3DCanvas
import com.crabby.studio.ui.theme.LocalCrabbyPalette

@Composable
fun CrabbyForgeScreen(
    state: CrabbyUiState,
    viewModel: CrabbyViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCrabbyPalette.current
    val clipboard = LocalClipboardManager.current

    // 0 = 3D Model Maker, 1 = Forge GUI Builder
    var forgeMode by remember { mutableIntStateOf(0) }
    var prompt3D by remember { mutableStateOf("Cyberpunk hover car with cyan thrusters") }
    var promptGui by remember { mutableStateOf("Sci-fi combat health & stamina HUD") }
    var selectedStyle by remember { mutableStateOf(ForgeStyle.CYBERPUNK) }
    var modelScale by remember { mutableFloatStateOf(1.0f) }
    var selectedMaterial by remember { mutableStateOf<PartMaterial?>(null) }
    var includeBehaviorScript by remember { mutableStateOf(true) }
    var cornerRadius by remember { mutableFloatStateOf(14f) }
    var showGuiCode by remember { mutableStateOf(false) }

    var forgedModel by remember {
        mutableStateOf(
            CrabbyForgeEngine.forge3DModel(
                prompt = "Cyberpunk hover car with cyan thrusters",
                style = ForgeStyle.CYBERPUNK,
                scale = 1.0f,
                includeBehaviorScript = true
            )
        )
    }
    var selectedPreviewPartId by remember { mutableStateOf<String?>(null) }

    var forgedGui by remember {
        mutableStateOf(
            CrabbyForgeEngine.forgeGui(
                prompt = "Sci-fi combat health & stamina HUD",
                style = ForgeStyle.CYBERPUNK,
                cornerRadius = 14
            )
        )
    }

    val quick3DPrompts = listOf(
        "Cyberpunk hover car",
        "Plasma laser katana",
        "Neon obby portal",
        "Combat mech turret",
        "Sci-fi citadel tower",
        "Glowing crystal tree"
    )
    val quickGuiPrompts = listOf(
        "Sci-fi combat HUD",
        "Cyber armory shop",
        "Mission quest tracker",
        "Hologram admin panel"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 10.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // High-Tech Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                }
                Column {
                    Text("Crabby Forge AI", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                    Text("FORGE ENGINE v2 • 100% FREE ON-DEVICE", color = Color(0xFF00F0FF), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                }
            }
            CrabbyMascot(size = 42.dp, mood = CrabbyMood.CELEBRATING)
        }

        // Mode Switcher: 3D Model Maker vs Forge GUI
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.surfaceGlass)
                .border(1.dp, palette.borderSubtle, RoundedCornerShape(16.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ForgeModeTab(
                label = "3D Model Maker",
                icon = Icons.Rounded.ViewInAr,
                selected = forgeMode == 0,
                onClick = { forgeMode = 0 },
                modifier = Modifier.weight(1f)
            )
            ForgeModeTab(
                label = "Forge GUI",
                icon = Icons.Rounded.DashboardCustomize,
                selected = forgeMode == 1,
                onClick = { forgeMode = 1 },
                modifier = Modifier.weight(1f)
            )
        }

        // Style Preset Strip
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ForgeStyle.entries.forEach { st ->
                val active = st == selectedStyle
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (active) Color(st.accentHex).copy(alpha = 0.22f) else palette.surfaceGlass,
                    border = BorderStroke(1.dp, if (active) Color(st.accentHex) else palette.borderSubtle),
                    modifier = Modifier.clickable { selectedStyle = st }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(st.accentHex))
                        )
                        Text(
                            st.label,
                            color = if (active) palette.textPrimary else palette.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (forgeMode == 0) {
            // ─── 3D MODEL MAKER ──────────────────────────────────────────────────
            CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Describe Your 3D Roblox Model", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = prompt3D,
                    onValueChange = { prompt3D = it },
                    label = { Text("Prompt (e.g. gold plasma sword, neon portal, hover car)") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quick3DPrompts.forEach { chip ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = palette.bgElevated,
                            border = BorderStroke(1.dp, palette.borderSubtle),
                            modifier = Modifier.clickable {
                                prompt3D = chip
                                forgedModel = CrabbyForgeEngine.forge3DModel(
                                    prompt = chip,
                                    style = selectedStyle,
                                    scale = modelScale,
                                    materialOverride = selectedMaterial,
                                    includeBehaviorScript = includeBehaviorScript
                                )
                            }
                        ) {
                            Text(chip, color = palette.accentSoft, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Scale: ${"%.1f".format(modelScale)}x", color = palette.textSecondary, fontSize = 12.sp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Behavior Luau", color = palette.textSecondary, fontSize = 11.sp)
                        Spacer(Modifier.width(6.dp))
                        Switch(checked = includeBehaviorScript, onCheckedChange = { includeBehaviorScript = it })
                    }
                }
                Slider(value = modelScale, onValueChange = { modelScale = it }, valueRange = 0.5f..2.5f)

                Spacer(Modifier.height(6.dp))
                CrabbyPrimaryPill(
                    text = "Forge 3D Model (Free)",
                    icon = Icons.Rounded.AutoAwesome,
                    onClick = {
                        forgedModel = CrabbyForgeEngine.forge3DModel(
                            prompt = prompt3D,
                            style = selectedStyle,
                            scale = modelScale,
                            materialOverride = selectedMaterial,
                            includeBehaviorScript = includeBehaviorScript
                        )
                        selectedPreviewPartId = null
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Live Interactive 3D Viewport Preview
            CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(forgedModel.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Text(
                            "${forgedModel.category} • ${forgedModel.objects.size - 1} parts • Orbit & zoom preview",
                            color = Color(selectedStyle.accentHex),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, Color(selectedStyle.accentHex).copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                ) {
                    Viewport3DCanvas(
                        objects = forgedModel.objects,
                        terrain = emptyList(),
                        selectedObjectId = selectedPreviewPartId,
                        activeTool = TransformTool.SELECT,
                        axisLock = AxisLock.FREE,
                        snapGrid = 0.5f,
                        onSelectObject = { selectedPreviewPartId = it },
                        onUpdateObject = { updated ->
                            forgedModel = forgedModel.copy(
                                objects = forgedModel.objects.map { if (it.id == updated.id) updated else it }
                            )
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(forgedModel.summary, color = palette.textSecondary, fontSize = 12.sp)
                Spacer(Modifier.height(10.dp))
                CrabbyPrimaryPill(
                    text = "Insert 3D Model into Studio",
                    icon = Icons.Rounded.Add,
                    onClick = { viewModel.insertForged3DModel(forgedModel) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            // ─── FORGE GUI BUILDER ───────────────────────────────────────────────
            CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Describe Your Roblox GUI", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = promptGui,
                    onValueChange = { promptGui = it },
                    label = { Text("Prompt (e.g. combat HUD, shop modal, quest tracker)") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickGuiPrompts.forEach { chip ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = palette.bgElevated,
                            border = BorderStroke(1.dp, palette.borderSubtle),
                            modifier = Modifier.clickable {
                                promptGui = chip
                                forgedGui = CrabbyForgeEngine.forgeGui(
                                    prompt = chip,
                                    style = selectedStyle,
                                    cornerRadius = cornerRadius.toInt()
                                )
                            }
                        ) {
                            Text(chip, color = palette.accentSoft, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Corner Radius: ${cornerRadius.toInt()}px", color = palette.textSecondary, fontSize = 12.sp)
                Slider(value = cornerRadius, onValueChange = { cornerRadius = it }, valueRange = 4f..24f)

                Spacer(Modifier.height(6.dp))
                CrabbyPrimaryPill(
                    text = "Forge High-Tech GUI (Free)",
                    icon = Icons.Rounded.AutoAwesome,
                    onClick = {
                        forgedGui = CrabbyForgeEngine.forgeGui(
                            prompt = promptGui,
                            style = selectedStyle,
                            cornerRadius = cornerRadius.toInt()
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Live Visual Roblox GUI Preview Card
            CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Live GUI Preview", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Text(forgedGui.summary, color = palette.textSecondary, fontSize = 11.sp)
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.bgElevated,
                        border = BorderStroke(1.dp, palette.borderSubtle),
                        modifier = Modifier.clickable { showGuiCode = !showGuiCode }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Code, contentDescription = null, tint = palette.accentSoft, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (showGuiCode) "Preview" else "Luau", color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))

                if (!showGuiCode) {
                    ForgeGuiLivePreview(design = forgedGui, cornerRadiusDp = cornerRadius.toInt())
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF0B0816))
                            .border(1.dp, palette.borderSubtle, RoundedCornerShape(14.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = forgedGui.luauScript,
                            color = Color(0xFFD8D0F5),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CrabbyPrimaryPill(
                        text = "Insert GUI into Studio",
                        icon = Icons.Rounded.Add,
                        onClick = { viewModel.insertForgedGui(forgedGui) },
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.bgElevated,
                        border = BorderStroke(1.dp, palette.borderSubtle),
                        modifier = Modifier.clickable {
                            clipboard.setText(AnnotatedString(forgedGui.luauScript))
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Luau", tint = palette.accentSoft, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Copy", color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ForgeGuiLivePreview(design: ForgedGuiDesign, cornerRadiusDp: Int) {
    val accent = Color(design.style.accentHex)
    val surface = Color(design.style.primaryHex)
    val shape = RoundedCornerShape(cornerRadiusDp.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(surface, Color(0xFF0E0B1C), surface.copy(alpha = 0.9f))
                )
            )
            .border(1.5.dp, accent.copy(alpha = 0.75f), shape)
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(design.title, color = accent, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                    Text(design.subtitle, color = Color(0xFFB5B0D0), fontSize = 11.sp)
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accent.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
                ) {
                    Text("LIVE", color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                }
            }

            design.elements.forEach { el ->
                when (el.kind) {
                    "bar" -> {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(el.label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text(el.valueText, color = accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFF171326))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(el.progress ?: 0.75f)
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(accent)
                                )
                            }
                        }
                    }
                    "button" -> {
                        Surface(
                            shape = RoundedCornerShape((cornerRadiusDp - 2).coerceAtLeast(6).dp),
                            color = accent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(el.label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text(el.valueText, color = accent, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                    else -> {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(el.label, color = Color(0xFFB5B0D0), fontSize = 11.sp)
                            Text(el.valueText, color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ForgeModeTab(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCrabbyPalette.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) palette.accentPrimary.copy(alpha = 0.28f) else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, palette.accentPrimary) else null,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = if (selected) palette.accentSoft else palette.textMuted, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, color = if (selected) palette.textPrimary else palette.textMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}
