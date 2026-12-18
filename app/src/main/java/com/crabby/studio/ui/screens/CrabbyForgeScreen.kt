package com.crabby.studio.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crabby.studio.CrabbyUiState
import com.crabby.studio.CrabbyViewModel
import com.crabby.studio.data.ai.CrabbyForgeAiClient
import com.crabby.studio.data.ai.CrabbyForgeEngine
import com.crabby.studio.data.ai.ForgeGfxResult
import com.crabby.studio.data.ai.ForgeGfxStyle
import com.crabby.studio.data.ai.ForgeGfxType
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
import kotlinx.coroutines.launch
import kotlin.random.Random

@Composable
fun CrabbyForgeScreen(
    state: CrabbyUiState,
    viewModel: CrabbyViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCrabbyPalette.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // 0 = 3D Model Maker, 1 = Forge GUI Builder, 2 = GFX Thumbnails & Icons
    var forgeMode by remember { mutableIntStateOf(0) }

    // Free AI Engine Config Drawer State
    var showAiConfig by remember { mutableStateOf(false) }
    var configProvider by remember(state.settings.aiProvider) {
        mutableStateOf(
            if (state.settings.aiProvider in listOf("GEMINI", "OPENROUTER", "BUILT_IN")) {
                state.settings.aiProvider
            } else "GEMINI"
        )
    }
    var configKey by remember(state.settings.aiApiKey) { mutableStateOf(state.settings.aiApiKey) }
    var configModel by remember(state.settings.aiModel) {
        mutableStateOf(state.settings.aiModel.ifBlank { "gemini-2.5-flash" })
    }
    var revealKey by remember { mutableStateOf(false) }

    // Shared / 3D / GUI State
    var prompt3D by remember { mutableStateOf("Cyberpunk hover car with cyan thrusters") }
    var promptGui by remember { mutableStateOf("Sci-fi combat health & stamina HUD") }
    var selectedStyle by remember { mutableStateOf(ForgeStyle.CYBERPUNK) }
    var modelScale by remember { mutableFloatStateOf(1.0f) }
    var selectedMaterial by remember { mutableStateOf<PartMaterial?>(null) }
    var includeBehaviorScript by remember { mutableStateOf(true) }
    var cornerRadius by remember { mutableFloatStateOf(14f) }
    var showGuiCode by remember { mutableStateOf(false) }

    var isForging3D by remember { mutableStateOf(false) }
    var isForgingGui by remember { mutableStateOf(false) }
    var forgeStatusNote by remember { mutableStateOf<String?>(null) }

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

    // GFX Studio State (Free Thumbnails & Icons)
    var promptGfx by remember { mutableStateOf("Cyberpunk samurai fighting a giant neon mech boss in a rainy city") }
    var selectedGfxType by remember { mutableStateOf(ForgeGfxType.THUMBNAIL) }
    var selectedGfxStyle by remember { mutableStateOf(ForgeGfxStyle.BLENDER_GFX) }
    var isGeneratingGfx by remember { mutableStateOf(false) }
    var gfxResult by remember { mutableStateOf<ForgeGfxResult?>(null) }
    var gfxError by remember { mutableStateOf<String?>(null) }
    var gfxSaveMessage by remember { mutableStateOf<String?>(null) }

    val cloudActive = CrabbyForgeAiClient.hasCloudAiConfigured(state.settings)

    val quick3DPrompts = listOf(
        "Cyberpunk hover car",
        "Medieval dragon statue",
        "Plasma laser katana",
        "Floating pirate ship",
        "Combat mech turret",
        "Sci-fi ramen shop"
    )
    val quickGuiPrompts = listOf(
        "Sci-fi combat HUD",
        "Pet hatching gacha UI",
        "Cyber armory shop",
        "Car racing speedometer"
    )
    val quickGfxPrompts = listOf(
        "Blocky warrior holding glowing purple katana",
        "Neon hover car racing through futuristic city",
        "Cute glowing pet egg hatching explosion",
        "Giant mech boss battle in lava arena"
    )

    fun runForge3D(inputPrompt: String) {
        if (isForging3D) return
        scope.launch {
            isForging3D = true
            forgeStatusNote = null
            val res = CrabbyForgeAiClient.generate3DModel(
                prompt = inputPrompt,
                style = selectedStyle,
                scale = modelScale,
                materialOverride = selectedMaterial,
                includeBehaviorScript = includeBehaviorScript,
                settings = state.settings
            )
            forgedModel = res.model
            selectedPreviewPartId = null
            forgeStatusNote = res.note
            isForging3D = false
        }
    }

    fun runForgeGui(inputPrompt: String) {
        if (isForgingGui) return
        scope.launch {
            isForgingGui = true
            forgeStatusNote = null
            val res = CrabbyForgeAiClient.generateGui(
                prompt = inputPrompt,
                style = selectedStyle,
                cornerRadius = cornerRadius.toInt(),
                settings = state.settings
            )
            forgedGui = res.design
            forgeStatusNote = res.note
            isForgingGui = false
        }
    }

    fun runGenerateGfx(seed: Int = Random.nextInt(1000, 999999)) {
        if (isGeneratingGfx) return
        scope.launch {
            isGeneratingGfx = true
            gfxError = null
            gfxSaveMessage = null
            val res = CrabbyForgeAiClient.generateGfxImage(
                prompt = promptGfx,
                type = selectedGfxType,
                style = selectedGfxStyle,
                seed = seed,
                settings = state.settings
            )
            if (res.isSuccess) {
                gfxResult = res.getOrThrow()
            } else {
                gfxError = res.exceptionOrNull()?.message ?: "Failed to generate GFX image"
            }
            isGeneratingGfx = false
        }
    }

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
                    Text(
                        if (cloudActive) "NEURAL FORGE v3 • ${CrabbyForgeAiClient.activeEngineLabel(state.settings)}"
                        else "FORGE ENGINE v3 • FREE AI + GFX",
                        color = Color(0xFF00F0FF),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp
                    )
                }
            }
            CrabbyMascot(size = 42.dp, mood = CrabbyMood.CELEBRATING)
        }

        // Free AI Engine Config Bar (BYOK Gemini Free / OpenRouter Free)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (cloudActive) Color(0xFF00F0FF).copy(alpha = 0.10f) else palette.surfaceGlass,
            border = BorderStroke(
                1.dp,
                if (cloudActive) Color(0xFF00F0FF).copy(alpha = 0.55f) else palette.accentPrimary.copy(alpha = 0.45f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showAiConfig = !showAiConfig }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        if (cloudActive) Icons.Rounded.Bolt else Icons.Rounded.Key,
                        contentDescription = null,
                        tint = if (cloudActive) Color(0xFF00F0FF) else palette.accentSoft,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            if (cloudActive) "Free Neural AI Active (${state.settings.aiProvider})"
                            else "Unlock Free Neural AI (Gemini / OpenRouter)",
                            color = palette.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (cloudActive) "Generates custom 3D models & GUIs from any prompt"
                            else "Add a free Google AI Studio key for custom 3D & GUI prompts",
                            color = palette.textSecondary,
                            fontSize = 10.sp
                        )
                    }
                }
                Text(
                    if (showAiConfig) "Hide" else "Configure",
                    color = Color(0xFF00F0FF),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        if (showAiConfig) {
            CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Free AI Engine Settings (BYOK)", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Stored locally on your phone. Works in both Crabby Forge and Crabby Chat. GFX Studio works free even without a key.",
                    color = palette.textSecondary,
                    fontSize = 11.sp
                )
                Spacer(Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        "GEMINI" to "Gemini Free",
                        "OPENROUTER" to "OpenRouter Free",
                        "BUILT_IN" to "Offline Only"
                    ).forEach { (id, label) ->
                        val selected = configProvider == id
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) Color(0xFF00F0FF).copy(alpha = 0.2f) else palette.bgElevated,
                            border = BorderStroke(1.dp, if (selected) Color(0xFF00F0FF) else palette.borderSubtle),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    configProvider = id
                                    if (id == "GEMINI" && !configModel.startsWith("gemini")) {
                                        configModel = "gemini-2.5-flash"
                                    } else if (id == "OPENROUTER" && !configModel.contains("/")) {
                                        configModel = "meta-llama/llama-3.3-70b-instruct:free"
                                    }
                                }
                        ) {
                            Text(
                                label,
                                color = if (selected) palette.textPrimary else palette.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(vertical = 9.dp, horizontal = 6.dp)
                            )
                        }
                    }
                }

                if (configProvider != "BUILT_IN") {
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = configKey,
                        onValueChange = { configKey = it },
                        label = { Text(if (configProvider == "GEMINI") "Free Gemini API Key" else "Free OpenRouter API Key") },
                        singleLine = true,
                        visualTransformation = if (revealKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            Text(
                                if (revealKey) "Hide" else "Show",
                                color = palette.accentSoft,
                                fontSize = 11.sp,
                                modifier = Modifier
                                    .clickable { revealKey = !revealKey }
                                    .padding(end = 10.dp)
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = configModel,
                        onValueChange = { configModel = it },
                        label = { Text("Model ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))

                    val modelChips = if (configProvider == "GEMINI") {
                        listOf("gemini-2.5-flash", "gemini-2.0-flash")
                    } else {
                        listOf("meta-llama/llama-3.3-70b-instruct:free", "qwen/qwen-2.5-coder-32b-instruct:free")
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        modelChips.forEach { m ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = palette.bgElevated,
                                border = BorderStroke(1.dp, palette.borderSubtle),
                                modifier = Modifier.clickable { configModel = m }
                            ) {
                                Text(m, color = palette.accentSoft, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = palette.bgElevated,
                            border = BorderStroke(1.dp, Color(0xFF00F0FF).copy(alpha = 0.5f)),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    val url = if (configProvider == "GEMINI") {
                                        "https://aistudio.google.com/apikey"
                                    } else {
                                        "https://openrouter.ai/keys"
                                    }
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 11.dp, horizontal = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = Color(0xFF00F0FF), modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Get Free Key", color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        CrabbyPrimaryPill(
                            text = "Save Engine",
                            icon = Icons.Rounded.Bolt,
                            onClick = {
                                viewModel.updateSettings {
                                    it.copy(
                                        aiProvider = configProvider,
                                        aiApiKey = configKey.trim(),
                                        aiModel = configModel.trim()
                                    )
                                }
                                showAiConfig = false
                                forgeStatusNote = "Saved $configProvider engine!"
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Spacer(Modifier.height(10.dp))
                    CrabbyPrimaryPill(
                        text = "Use Offline Mode",
                        icon = Icons.Rounded.Bolt,
                        onClick = {
                            viewModel.updateSettings { it.copy(aiProvider = "BUILT_IN") }
                            showAiConfig = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // 3-Mode Switcher: 3D Maker | Forge GUI | GFX Studio
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.surfaceGlass)
                .border(1.dp, palette.borderSubtle, RoundedCornerShape(16.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            ForgeModeTab(
                label = "3D Maker",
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
            ForgeModeTab(
                label = "GFX Studio",
                icon = Icons.Rounded.Image,
                selected = forgeMode == 2,
                onClick = { forgeMode = 2 },
                modifier = Modifier.weight(1f)
            )
        }

        if (forgeStatusNote != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.bgElevated,
                border = BorderStroke(1.dp, Color(0xFF00F0FF).copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    forgeStatusNote!!,
                    color = palette.textPrimary,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        // Style Preset Strip (for 3D & GUI modes)
        if (forgeMode != 2) {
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
        }

        when (forgeMode) {
            0 -> {
                // ─── 3D MODEL MAKER ──────────────────────────────────────────────
                CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Describe Any 3D Roblox Model", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = prompt3D,
                        onValueChange = { prompt3D = it },
                        label = { Text("Prompt (e.g. dragon statue, ramen shop, cyber katana)") },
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
                                    runForge3D(chip)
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
                    if (isForging3D) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.5.dp,
                                color = Color(0xFF00F0FF)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "Synthesizing 3D geometry via ${if (cloudActive) state.settings.aiProvider else "Forge"}...",
                                color = Color(0xFF00F0FF),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        CrabbyPrimaryPill(
                            text = if (cloudActive) "Forge 3D Model with AI (Free)" else "Forge 3D Model (Offline)",
                            icon = Icons.Rounded.AutoAwesome,
                            onClick = { runForge3D(prompt3D) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Live Interactive 3D Viewport Preview
                CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(forgedModel.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text(
                                "${forgedModel.category} • ${forgedModel.objects.size - 1} parts • ${forgedModel.poweredBy}",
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
            }

            1 -> {
                // ─── FORGE GUI BUILDER ───────────────────────────────────────────
                CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Describe Any Roblox GUI", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = promptGui,
                        onValueChange = { promptGui = it },
                        label = { Text("Prompt (e.g. pet gacha screen, speedometer, combat HUD)") },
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
                                    runForgeGui(chip)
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
                    if (isForgingGui) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.5.dp,
                                color = Color(0xFF00F0FF)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "Generating custom Luau ScreenGui...",
                                color = Color(0xFF00F0FF),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        CrabbyPrimaryPill(
                            text = if (cloudActive) "Forge GUI with AI (Free)" else "Forge GUI (Offline)",
                            icon = Icons.Rounded.AutoAwesome,
                            onClick = { runForgeGui(promptGui) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Live Visual Roblox GUI Preview Card
                CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Live GUI Preview", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text(
                                "${forgedGui.poweredBy} • ${forgedGui.summary}",
                                color = palette.textSecondary,
                                fontSize = 11.sp
                            )
                        }
                        Spacer(Modifier.width(8.dp))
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
                                forgeStatusNote = "Copied Luau GUI script to clipboard!"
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

            else -> {
                // ─── FREE ROBLOX GFX THUMBNAIL & GAME ICON STUDIO ────────────────
                CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Roblox GFX Thumbnail & Icon Studio", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    Text(
                        "100% Free AI image generation (no API key required). Ready to upload to Roblox Creator Hub.",
                        color = palette.textSecondary,
                        fontSize = 11.sp
                    )
                    Spacer(Modifier.height(10.dp))

                    // Aspect Type Selector (16:9 Thumbnail vs 1:1 Game Icon)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        ForgeGfxType.entries.forEach { t ->
                            val selected = t == selectedGfxType
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) Color(0xFF00F0FF).copy(alpha = 0.2f) else palette.bgElevated,
                                border = BorderStroke(1.dp, if (selected) Color(0xFF00F0FF) else palette.borderSubtle),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedGfxType = t }
                            ) {
                                Text(
                                    t.label,
                                    color = if (selected) palette.textPrimary else palette.textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 10.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // GFX Style Selector
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ForgeGfxStyle.entries.forEach { st ->
                            val selected = st == selectedGfxStyle
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) palette.accentPrimary.copy(alpha = 0.28f) else palette.bgElevated,
                                border = BorderStroke(1.dp, if (selected) palette.accentPrimary else palette.borderSubtle),
                                modifier = Modifier.clickable { selectedGfxStyle = st }
                            ) {
                                Text(
                                    st.label,
                                    color = if (selected) palette.textPrimary else palette.textSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = promptGfx,
                        onValueChange = { promptGfx = it },
                        label = { Text("Describe your Roblox thumbnail or icon scene") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickGfxPrompts.forEach { chip ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = palette.bgElevated,
                                border = BorderStroke(1.dp, palette.borderSubtle),
                                modifier = Modifier.clickable { promptGfx = chip }
                            ) {
                                Text(chip, color = palette.accentSoft, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    if (isGeneratingGfx) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp,
                                color = Color(0xFF00F0FF)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "Rendering ${selectedGfxType.label} (${selectedGfxStyle.label})...",
                                color = Color(0xFF00F0FF),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        CrabbyPrimaryPill(
                            text = "Generate ${selectedGfxType.label} (Free)",
                            icon = Icons.Rounded.AutoAwesome,
                            onClick = { runGenerateGfx() },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (gfxError != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(gfxError!!, color = Color(0xFFFF6B6B), fontSize = 12.sp)
                    }
                }

                // Generated GFX Preview & Save Card
                gfxResult?.let { result ->
                    CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("${result.type.label} Ready", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                Text("${result.type.width}×${result.type.height} • ${result.style.label} • Seed #${result.seed}", color = Color(0xFF00F0FF), fontSize = 11.sp)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        val aspect = if (result.type == ForgeGfxType.THUMBNAIL) 16f / 9f else 1f
                        Image(
                            bitmap = result.bitmap.asImageBitmap(),
                            contentDescription = "Generated Roblox GFX",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(aspect)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.5.dp, Color(0xFF00F0FF).copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            CrabbyPrimaryPill(
                                text = "Save PNG to Gallery",
                                icon = Icons.Rounded.Download,
                                onClick = {
                                    scope.launch {
                                        val fileName = "CrabbyForge_${result.type.name.lowercase()}_${result.seed}.png"
                                        val saved = CrabbyForgeAiClient.saveImageToGallery(context, result.imageBytes, fileName)
                                        gfxSaveMessage = saved.getOrElse { "Save failed: ${it.message}" }
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = palette.bgElevated,
                                border = BorderStroke(1.dp, palette.borderSubtle),
                                modifier = Modifier.clickable { runGenerateGfx() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Regenerate", tint = Color(0xFF00F0FF), modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Retry", color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        if (gfxSaveMessage != null) {
                            Spacer(Modifier.height(8.dp))
                            Text(gfxSaveMessage!!, color = Color(0xFF5EE8B7), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ForgeGuiLivePreview(design: ForgedGuiDesign, cornerRadiusDp: Int) {
    val accent = Color(design.customAccentHex ?: design.style.accentHex)
    val surface = Color(design.customBgHex ?: design.style.primaryHex)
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
                Column(modifier = Modifier.weight(1f)) {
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
            Icon(icon, contentDescription = null, tint = if (selected) palette.accentSoft else palette.textMuted, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(5.dp))
            Text(label, color = if (selected) palette.textPrimary else palette.textMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}
