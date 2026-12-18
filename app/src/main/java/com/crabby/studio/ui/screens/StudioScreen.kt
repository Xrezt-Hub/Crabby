package com.crabby.studio.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Anchor
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Transform
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.ViewSidebar
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.crabby.studio.CrabbyUiState
import com.crabby.studio.CrabbyViewModel
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.crabby.studio.data.roblox.OfficialRobloxTemplate
import com.crabby.studio.data.roblox.RobloxTemplateKind
import com.crabby.studio.data.roblox.RobloxTemplateService
import com.crabby.studio.data.catalog.RobloxTemplatesCatalog
import com.crabby.studio.data.model.CrabbyProject
import com.crabby.studio.data.model.PartMaterial
import com.crabby.studio.data.model.SceneClassName
import com.crabby.studio.data.model.SceneObject
import com.crabby.studio.data.model.TerrainMaterial
import com.crabby.studio.data.model.Vec3
import com.crabby.studio.ui.components.CrabbyGlassCard
import com.crabby.studio.ui.components.CrabbyMascot
import com.crabby.studio.ui.components.CrabbyMood
import com.crabby.studio.ui.components.CrabbyPrimaryPill
import com.crabby.studio.ui.studio.AxisLock
import com.crabby.studio.ui.studio.ScriptEditorView
import com.crabby.studio.ui.studio.TransformTool
import com.crabby.studio.ui.studio.Viewport3DCanvas
import com.crabby.studio.ui.studio.ViewportSkyMode
import com.crabby.studio.ui.theme.LocalCrabbyPalette

@Composable
fun StudioScreen(
    state: CrabbyUiState,
    viewModel: CrabbyViewModel,
    modifier: Modifier = Modifier
) {
    val activeProject = state.activeProject
    if (activeProject == null) {
        ProjectManagerView(state = state, viewModel = viewModel, modifier = modifier)
    } else {
        ActiveStudioWorkspace(
            project = activeProject,
            state = state,
            viewModel = viewModel,
            modifier = modifier
        )
    }
}

@Composable
private fun ProjectManagerView(
    state: CrabbyUiState,
    viewModel: CrabbyViewModel,
    modifier: Modifier = Modifier
) {
    val palette = LocalCrabbyPalette.current
    val context = LocalContext.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<CrabbyProject?>(null) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importRbxlxFromUri(context, uri)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Crabby Studio", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                    Text("16 Official Roblox Studio Templates • OpenGL ES 2.0 & Luau", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = palette.surfaceGlass,
                        border = BorderStroke(1.dp, palette.borderSubtle),
                        modifier = Modifier.clickable { importLauncher.launch(arrayOf("*/*")) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.FileUpload, contentDescription = "Import", tint = palette.accentSoft, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Import .rbxlx", color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    CrabbyPrimaryPill(
                        text = "New Experience",
                        icon = Icons.Rounded.Add,
                        onClick = { showCreateDialog = true }
                    )
                }
            }
        }

        item {
            Text("Official Roblox Studio Templates (Live CDN)", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.officialTemplates.forEach { tpl ->
                    val iconPath = state.templateIconPaths[tpl.universeId]
                    val bitmap = remember(iconPath) {
                        iconPath?.let { runCatching { BitmapFactory.decodeFile(it)?.asImageBitmap() }.getOrNull() }
                    }
                    val isLoading = state.loadingTemplatePlaceId == tpl.placeId
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.bgElevated,
                        border = BorderStroke(1.dp, if (isLoading) palette.accentPrimary else palette.borderSubtle),
                        modifier = Modifier
                            .width(156.dp)
                            .clickable(enabled = state.loadingTemplatePlaceId == null) {
                                viewModel.createProjectFromOfficialTemplate(tpl, openImmediately = true)
                            }
                    ) {
                        Column(modifier = Modifier.padding(7.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(78.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(tpl.skyHex), Color(tpl.accentHex).copy(alpha = 0.85f))
                                        )
                                    ),
                                contentAlignment = Alignment.BottomStart
                            ) {
                                if (bitmap != null) {
                                    Image(
                                        bitmap = bitmap,
                                        contentDescription = tpl.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Text(
                                    tpl.kind.tabLabel.uppercase(),
                                    color = Color.White,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .padding(4.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(palette.bgDeep.copy(alpha = 0.78f))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                                if (isLoading) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(palette.bgDeep.copy(alpha = 0.65f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            color = palette.accentPrimary,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(5.dp))
                            Text(tpl.name, color = palette.textPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Place #${tpl.placeId}", color = palette.textMuted, fontSize = 9.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        item {
            Text("Your Projects (${state.projects.size})", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        }

        if (state.projects.isEmpty()) {
            item {
                CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CrabbyMascot(size = 64.dp, mood = CrabbyMood.WAVING)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("No experiences yet", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                            Text("Pick any Roblox Studio template above or import an existing .rbxlx file.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                        }
                        CrabbyPrimaryPill(text = "Browse Templates", icon = Icons.Rounded.Add, onClick = { showCreateDialog = true })
                    }
                }
            }
        } else {
            items(state.projects, key = { it.id }) { project ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.bgElevated,
                    border = BorderStroke(1.dp, palette.borderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.openProject(project.id) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(project.accentHex).copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.ViewInAr, contentDescription = null, tint = Color(project.accentHex), modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(project.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                Text(
                                    "${project.template} • ${project.objects.size} objects • ${project.scripts.size} scripts" +
                                        (project.lastPublishedVersion?.let { " • v$it" } ?: ""),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary
                                )
                            }
                        }
                        Row {
                            IconButton(onClick = { renameTarget = project }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = "Rename", tint = palette.textSecondary, modifier = Modifier.size(17.dp))
                            }
                            IconButton(onClick = { viewModel.duplicateProject(project.id) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate", tint = palette.textSecondary, modifier = Modifier.size(17.dp))
                            }
                            IconButton(onClick = { viewModel.deleteProject(project.id) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = palette.coralHighlight, modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateProjectDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name, template ->
                viewModel.createProject(name, template, openImmediately = true)
                showCreateDialog = false
            },
            officialTemplates = state.officialTemplates,
            iconPaths = state.templateIconPaths,
            onCreateOfficial = { name, tpl ->
                viewModel.createProjectFromOfficialTemplate(tpl, customName = name, openImmediately = true)
                showCreateDialog = false
            }
        )
    }

    renameTarget?.let { proj ->
        var editedName by remember(proj.id) { mutableStateOf(proj.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Experience") },
            text = {
                OutlinedTextField(
                    value = editedName,
                    onValueChange = { editedName = it },
                    label = { Text("Project Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.renameProject(proj.id, editedName)
                    renameTarget = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun CreateProjectDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String) -> Unit,
    officialTemplates: List<OfficialRobloxTemplate> = RobloxTemplateService.measuredOfficialTemplates,
    iconPaths: Map<Long, String> = emptyMap(),
    onCreateOfficial: ((String, OfficialRobloxTemplate) -> Unit)? = null
) {
    val palette = LocalCrabbyPalette.current
    var name by remember { mutableStateOf("") }
    var selectedTpl by remember(officialTemplates) { mutableStateOf(officialTemplates.first()) }
    var selectedCategory by remember { mutableStateOf("All") }
    val categories = listOf("All", "Blank", "Gameplay", "Themed")
    val filtered = remember(selectedCategory, officialTemplates) {
        if (selectedCategory == "All") officialTemplates
        else officialTemplates.filter { it.kind.tabLabel == selectedCategory }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = palette.bgElevated,
            border = BorderStroke(1.dp, palette.borderSubtle),
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .heightIn(max = 360.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("New Roblox Experience", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                        Text("16 official Roblox Studio templates with OpenGL ES 2.0 Play Preview", color = palette.textSecondary, fontSize = 11.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            placeholder = { Text("Experience name...", fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.width(190.dp)
                        )
                        CrabbyPrimaryPill(
                            text = "Create",
                            icon = Icons.Rounded.Add,
                            onClick = { if (onCreateOfficial != null) onCreateOfficial(name.ifBlank { selectedTpl.name }, selectedTpl) else onCreate(name.ifBlank { selectedTpl.name }, selectedTpl.localFallbackId) }
                        )
                        TextButton(onClick = onDismiss) { Text("Cancel") }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.forEach { cat ->
                        val active = cat == selectedCategory
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (active) palette.accentPrimary else palette.surfaceGlass,
                            border = BorderStroke(1.dp, if (active) palette.accentPrimary else palette.borderSubtle),
                            modifier = Modifier.clickable { selectedCategory = cat }
                        ) {
                            Text(
                                cat,
                                color = if (active) Color.White else palette.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    filtered.chunked(3).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowItems.forEach { tpl ->
                                val active = tpl.placeId == selectedTpl.placeId
                                val iconPath = iconPaths[tpl.universeId]
                                val bitmap = remember(iconPath) {
                                    iconPath?.let { runCatching { BitmapFactory.decodeFile(it)?.asImageBitmap() }.getOrNull() }
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (active) palette.accentGlow else palette.surfaceGlass,
                                    border = BorderStroke(
                                        if (active) 1.5.dp else 1.dp,
                                        if (active) palette.accentSoft else palette.borderSubtle
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedTpl = tpl }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(Color(tpl.skyHex), Color(tpl.accentHex))
                                                    )
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (bitmap != null) {
                                                Image(
                                                    bitmap = bitmap,
                                                    contentDescription = tpl.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                Icon(Icons.Rounded.ViewInAr, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(tpl.name, color = palette.textPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${tpl.kind.tabLabel} • #${tpl.placeId}", color = palette.textSecondary, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                            repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Rustudio-inspired Pro Landscape Roblox Studio IDE Workspace:
 * - Compact Menu & Mode Bar (#272930)
 * - Pro Studio Ribbon Toolbar (#202227) with Transform, Insert, Surface & Lighting tools
 * - Edge-to-edge OpenGL ES 2.0 3D Viewport with 3D gizmos & ViewCube
 * - Docked Right Inspector (Explorer service tree / Properties with XYZ steppers / Output / Terrain)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActiveStudioWorkspace(
    project: CrabbyProject,
    state: CrabbyUiState,
    viewModel: CrabbyViewModel,
    modifier: Modifier = Modifier
) {
    val palette = LocalCrabbyPalette.current
    val context = LocalContext.current

    var activeTool by remember { mutableStateOf(TransformTool.SELECT) }
    var axisLock by remember { mutableStateOf(AxisLock.FREE) }
    var snapGrid by remember { mutableFloatStateOf(1.0f) }
    var skyMode by remember { mutableStateOf(ViewportSkyMode.ROBLOX_DAY) }
    var isPlayMode by remember { mutableStateOf(false) }
    var showRightInspector by remember { mutableStateOf(true) }
    var inspectorTab by remember { mutableIntStateOf(0) } // 0 = Explorer, 1 = Properties, 2 = Output
    var activeTerrainMat by remember { mutableStateOf(TerrainMaterial.Grass) }

    val selectedObj = project.objects.firstOrNull { it.id == state.selectedObjectId }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bgDeep)
    ) {
        // ── ROW 1: RUSTUDIO TOP MENU & MODE BAR (#272930) ────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .background(palette.surfaceGlass)
                .border(0.5.dp, palette.borderSubtle)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(onClick = { viewModel.closeActiveProject() }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary, modifier = Modifier.size(16.dp))
                }
                Text(
                    project.name,
                    color = palette.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.width(6.dp))

                // Rustudio Ribbon Tabs (Home/3D | Scripts | Terrain)
                listOf(
                    Triple(0, "Home", Icons.Rounded.ViewInAr),
                    Triple(2, "Terrain", Icons.Rounded.Landscape),
                    Triple(1, "Scripts", Icons.Rounded.Code)
                ).forEach { (idx, label, icon) ->
                    val selected = state.studioSubMode == idx
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (selected) palette.surfaceGlassStrong else Color.Transparent)
                            .border(
                                width = if (selected) 1.dp else 0.dp,
                                color = if (selected) palette.borderSubtle else Color.Transparent,
                                shape = RoundedCornerShape(5.dp)
                            )
                            .clickable {
                                isPlayMode = false
                                viewModel.setStudioSubMode(idx)
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(icon, contentDescription = label, tint = if (selected) palette.accentSoft else palette.textMuted, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(label, color = if (selected) palette.textPrimary else palette.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                    }
                }
            }

            // Right Action Cluster: Play/Stop, .rbxlx, Forge, Publish, Inspector Toggle
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.studioSubMode != 1) {
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = if (isPlayMode) Color(0xFF5A2323) else Color(0xFF1A4731),
                        border = BorderStroke(1.dp, if (isPlayMode) Color(0xFFF06056) else Color(0xFF2ECC71)),
                        modifier = Modifier.clickable { isPlayMode = !isPlayMode }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (isPlayMode) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlayMode) "Stop" else "Play",
                                tint = if (isPlayMode) Color(0xFFF06056) else Color(0xFF2ECC71),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                if (isPlayMode) "Stop" else "Play",
                                color = if (isPlayMode) Color(0xFFFF8A80) else Color(0xFF69F0AE),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                StudioTopActionBtn(".rbxlx", Icons.Rounded.IosShare, palette.surfaceGlassStrong, palette.borderSubtle, palette.textPrimary) {
                    viewModel.exportActiveProjectRbxlx(context)
                }
                StudioTopActionBtn("Forge", Icons.Rounded.AutoAwesome, Color(0xFF1A2D38), Color(0xFF29B6F6), Color(0xFF4FC3F7)) {
                    viewModel.openForgeScreen(true)
                }
                StudioTopActionBtn("Publish", Icons.Rounded.Publish, palette.accentGlow, palette.accentPrimary, Color.White) {
                    viewModel.openPublishScreen(true)
                }

                if (state.studioSubMode != 1 && !isPlayMode) {
                    IconButton(onClick = { showRightInspector = !showRightInspector }, modifier = Modifier.size(26.dp)) {
                        Icon(
                            Icons.Rounded.ViewSidebar,
                            contentDescription = "Inspector",
                            tint = if (showRightInspector) palette.accentSoft else palette.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // ── ROW 2: RUSTUDIO COMPACT RIBBON TOOLBAR (#202227) ─────────────────────
        if (state.studioSubMode != 1 && !isPlayMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .background(palette.bgElevated)
                    .border(0.5.dp, palette.borderSubtle)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                RibbonToolBtn("Select", Icons.Rounded.TouchApp, activeTool == TransformTool.SELECT) { activeTool = TransformTool.SELECT }
                RibbonToolBtn("Move", Icons.Rounded.OpenWith, activeTool == TransformTool.MOVE) { activeTool = TransformTool.MOVE }
                RibbonToolBtn("Scale", Icons.Rounded.Transform, activeTool == TransformTool.SCALE) { activeTool = TransformTool.SCALE }
                RibbonToolBtn("Rotate", Icons.Rounded.RotateRight, activeTool == TransformTool.ROTATE) { activeTool = TransformTool.ROTATE }

                RibbonDivider()

                // Snap & Axis Quick Toggles
                RibbonPillText(
                    label = if (snapGrid == 0f) "Snap: Off" else "Snap: ${snapGrid}st",
                    active = snapGrid > 0f
                ) {
                    snapGrid = when (snapGrid) {
                        0f -> 0.5f
                        0.5f -> 1.0f
                        else -> 0f
                    }
                }
                if (activeTool != TransformTool.SELECT) {
                    RibbonPillText(
                        label = "Axis: ${axisLock.label}",
                        active = axisLock != AxisLock.FREE
                    ) {
                        val entries = AxisLock.entries
                        axisLock = entries[(entries.indexOf(axisLock) + 1) % entries.size]
                    }
                }

                RibbonDivider()

                // Quick Insert Parts (just like Roblox Studio Home Ribbon)
                RibbonToolBtn("Part", Icons.Rounded.Add, false) { viewModel.addSceneObject(SceneClassName.Part) }
                RibbonPillText("+Sphere", false) { viewModel.addSceneObject(SceneClassName.SpherePart) }
                RibbonPillText("+Cyl", false) { viewModel.addSceneObject(SceneClassName.CylinderPart) }
                RibbonPillText("+Wedge", false) { viewModel.addSceneObject(SceneClassName.WedgePart) }
                RibbonPillText("+Spawn", false) { viewModel.addSceneObject(SceneClassName.SpawnLocation) }

                RibbonDivider()

                // Quick Object Actions when selected
                if (selectedObj != null && !selectedObj.className.isContainer) {
                    RibbonToolBtn("Anchor", Icons.Rounded.Anchor, selectedObj.anchored) {
                        viewModel.updateSceneObject(selectedObj.copy(anchored = !selectedObj.anchored))
                    }
                    RibbonToolBtn("Dup", Icons.Rounded.ContentCopy, false) {
                        viewModel.duplicateSelectedObject()
                    }
                    RibbonToolBtn("Del", Icons.Rounded.Delete, false) {
                        viewModel.deleteSceneObject(selectedObj.id)
                    }
                    RibbonDivider()
                }

                // Sky / Lighting Preset Switcher
                RibbonToolBtn(
                    label = skyMode.label,
                    icon = if (skyMode == ViewportSkyMode.DARK_STUDIO) Icons.Rounded.DarkMode else Icons.Rounded.WbSunny,
                    active = false
                ) {
                    skyMode = when (skyMode) {
                        ViewportSkyMode.ROBLOX_DAY -> ViewportSkyMode.SUNSET
                        ViewportSkyMode.SUNSET -> ViewportSkyMode.DARK_STUDIO
                        ViewportSkyMode.DARK_STUDIO -> ViewportSkyMode.ROBLOX_DAY
                    }
                }
            }
        }

        // ── MAIN WORKSPACE BODY (3D VIEWPORT + DOCKED INSPECTOR) ─────────────────
        when (state.studioSubMode) {
            1 -> {
                ScriptEditorView(
                    scripts = project.scripts,
                    openScriptIds = state.openScriptIds,
                    activeScriptId = state.activeScriptId,
                    settings = state.settings,
                    onSelectTab = { viewModel.openScriptTab(it) },
                    onCloseTab = { viewModel.closeScriptTab(it) },
                    onCreateScript = { name, type -> viewModel.createScript(name, type) },
                    onUpdateContent = { id, code -> viewModel.updateScriptContent(id, code) },
                    onAskCrabby = { script -> viewModel.sendScriptToCrabbyAi(script) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(4.dp)
                )
            }

            else -> {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Edge-to-edge OpenGL ES 2.0 3D Viewport
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .border(1.dp, palette.borderSubtle, RoundedCornerShape(6.dp))
                    ) {
                        Viewport3DCanvas(
                            objects = project.objects,
                            terrain = project.terrain,
                            selectedObjectId = if (state.studioSubMode == 2) null else state.selectedObjectId,
                            activeTool = activeTool,
                            axisLock = axisLock,
                            snapGrid = snapGrid,
                            onSelectObject = {
                                if (state.studioSubMode == 0) {
                                    viewModel.selectSceneObject(it)
                                    if (it != null) inspectorTab = 1
                                }
                            },
                            onUpdateObject = { viewModel.updateSceneObject(it) },
                            isPlayMode = isPlayMode,
                            skyMode = skyMode,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Docked Right Studio Panel (Explorer/Properties/Output OR Terrain Editor)
                    if (showRightInspector && !isPlayMode) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = palette.bgElevated,
                            border = BorderStroke(1.dp, palette.borderSubtle),
                            modifier = Modifier
                                .width(232.dp)
                                .fillMaxHeight()
                        ) {
                            if (state.studioSubMode == 2) {
                                // Compact Non-Clipping Rustudio Terrain Editor
                                TerrainInspectorPanel(
                                    activeMat = activeTerrainMat,
                                    onSelectMat = { activeTerrainMat = it },
                                    onRaiseHill = {
                                        for (gx in -1..1) for (gz in -1..1) {
                                            val boost = if (gx == 0 && gz == 0) 2.0f else 1.0f
                                            viewModel.sculptTerrain(gx, gz, boost, activeTerrainMat)
                                        }
                                    },
                                    onLowerHill = {
                                        for (gx in -1..1) for (gz in -1..1) {
                                            viewModel.sculptTerrain(gx, gz, -1.5f, activeTerrainMat)
                                        }
                                    },
                                    onFlattenAll = {
                                        for (gx in -5..5) for (gz in -5..5) {
                                            viewModel.sculptTerrain(gx, gz, 0f, activeTerrainMat, flatten = true)
                                        }
                                    }
                                )
                            } else {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    // Rustudio Dock Tabs: Explorer | Properties | Output
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(28.dp)
                                            .background(palette.surfaceGlass)
                                            .border(0.5.dp, palette.borderSubtle),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        listOf(0 to "Explorer", 1 to "Properties", 2 to "Output").forEach { (idx, title) ->
                                            val active = inspectorTab == idx
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                                    .background(if (active) palette.bgElevated else Color.Transparent)
                                                    .clickable { inspectorTab = idx },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    title,
                                                    color = if (active) palette.textPrimary else palette.textMuted,
                                                    fontSize = 10.sp,
                                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }

                                    when (inspectorTab) {
                                        0 -> ExplorerTreePanel(
                                            project = project,
                                            selectedObjectId = state.selectedObjectId,
                                            onSelectObj = {
                                                viewModel.selectSceneObject(it)
                                                inspectorTab = 1
                                            },
                                            onDeleteObj = { viewModel.deleteSceneObject(it) },
                                            onOpenScript = {
                                                viewModel.openScriptTab(it)
                                                viewModel.setStudioSubMode(1)
                                            }
                                        )
                                        1 -> {
                                            if (selectedObj == null) {
                                                Box(modifier = Modifier.fillMaxSize().padding(12.dp), contentAlignment = Alignment.Center) {
                                                    Text(
                                                        "Select a Part in the viewport or Explorer to edit Properties.",
                                                        color = palette.textMuted,
                                                        fontSize = 11.sp
                                                    )
                                                }
                                            } else {
                                                PropertiesInspectorInline(
                                                    obj = selectedObj,
                                                    onUpdate = { viewModel.updateSceneObject(it) },
                                                    onDuplicate = { viewModel.duplicateSelectedObject() },
                                                    onDelete = { viewModel.deleteSceneObject(selectedObj.id) }
                                                )
                                            }
                                        }
                                        else -> {
                                            // Rustudio Output Console
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(palette.bgDeep)
                                                    .verticalScroll(rememberScrollState())
                                                    .padding(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text("[Crabby Engine] OpenGL ES 2.0 Ready", color = palette.accentGlow, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                                Text("[Workspace] Loaded \"${project.template}\" (${project.objects.size} parts)", color = palette.textSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                                Text("[Lighting] Sky preset: ${skyMode.label} • Rational Tonemapper ON", color = palette.textSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                                project.scripts.forEach { s ->
                                                    Text("[Luau] Ready: ${s.name} (${s.type.label})", color = Color(0xFF2ECC71), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExplorerTreePanel(
    project: CrabbyProject,
    selectedObjectId: String?,
    onSelectObj: (String) -> Unit,
    onDeleteObj: (String) -> Unit,
    onOpenScript: (String) -> Unit
) {
    val palette = LocalCrabbyPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        // Workspace Service Node
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Layers, contentDescription = null, tint = palette.accentGlow, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(5.dp))
            Text("Workspace", color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(4.dp))
            Text("(${project.objects.size})", color = palette.textMuted, fontSize = 10.sp)
        }

        project.objects.forEach { obj ->
            val isSel = obj.id == selectedObjectId
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (isSel) palette.accentGlow else Color.Transparent)
                    .clickable { onSelectObj(obj.id) }
                    .padding(start = if (obj.parentId != null) 22.dp else 14.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        if (obj.className.isContainer) Icons.Rounded.Folder else Icons.Rounded.ViewInAr,
                        contentDescription = null,
                        tint = if (isSel) Color.White else Color(obj.colorHex),
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        obj.name,
                        color = if (isSel) Color.White else palette.textPrimary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = { onDeleteObj(obj.id) }, modifier = Modifier.size(20.dp)) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = palette.textMuted, modifier = Modifier.size(12.dp))
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // ServerScriptService Node
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Code, contentDescription = null, tint = Color(0xFF2ECC71), modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(5.dp))
            Text("ServerScriptService", color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }

        project.scripts.forEach { script ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .clickable { onOpenScript(script.id) }
                    .padding(start = 14.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Code, contentDescription = null, tint = Color(0xFF2ECC71), modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(5.dp))
                Text(script.name, color = palette.textPrimary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun TerrainInspectorPanel(
    activeMat: TerrainMaterial,
    onSelectMat: (TerrainMaterial) -> Unit,
    onRaiseHill: () -> Unit,
    onLowerHill: () -> Unit,
    onFlattenAll: () -> Unit
) {
    val palette = LocalCrabbyPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text("Terrain Editor", color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Text("Material", color = palette.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)

        TerrainMaterial.entries.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                pair.forEach { mat ->
                    val active = activeMat == mat
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = if (active) palette.accentGlow else palette.surfaceGlass,
                        border = BorderStroke(1.dp, if (active) palette.accentSoft else palette.borderSubtle),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelectMat(mat) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(mat.colorHex))
                            )
                            Text(mat.label, color = palette.textPrimary, fontSize = 10.5.sp, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(2.dp))
        Text("Sculpt Actions", color = palette.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)

        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = palette.accentPrimary,
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onRaiseHill)
            ) {
                Box(modifier = Modifier.padding(vertical = 7.dp), contentAlignment = Alignment.Center) {
                    Text("+ Raise", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = palette.surfaceGlassStrong,
                border = BorderStroke(1.dp, palette.borderSubtle),
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onLowerHill)
            ) {
                Box(modifier = Modifier.padding(vertical = 7.dp), contentAlignment = Alignment.Center) {
                    Text("- Lower", color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(6.dp),
            color = palette.surfaceGlass,
            border = BorderStroke(1.dp, palette.borderSubtle),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onFlattenAll)
        ) {
            Box(modifier = Modifier.padding(vertical = 7.dp), contentAlignment = Alignment.Center) {
                Text("Flatten Terrain", color = palette.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun StudioTopActionBtn(
    label: String,
    icon: ImageVector,
    bg: Color,
    border: Color,
    contentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(5.dp),
        color = bg,
        border = BorderStroke(1.dp, border),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = contentColor, modifier = Modifier.size(12.dp))
            Spacer(Modifier.width(3.dp))
            Text(label, color = contentColor, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
private fun RibbonToolBtn(
    label: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalCrabbyPalette.current
    Surface(
        shape = RoundedCornerShape(5.dp),
        color = if (active) palette.accentGlow else Color.Transparent,
        border = if (active) BorderStroke(1.dp, palette.accentSoft) else null,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = if (active) Color.White else palette.textSecondary, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(3.dp))
            Text(label, color = if (active) Color.White else palette.textPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
private fun RibbonPillText(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalCrabbyPalette.current
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = if (active) palette.accentGlow else palette.surfaceGlass,
        border = BorderStroke(0.5.dp, if (active) palette.accentSoft else palette.borderSubtle),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            label,
            color = if (active) Color.White else palette.textSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun RibbonDivider() {
    val palette = LocalCrabbyPalette.current
    Box(
        modifier = Modifier
            .padding(horizontal = 2.dp)
            .width(1.dp)
            .height(18.dp)
            .background(palette.borderSubtle)
    )
}

@Composable
private fun PropertiesInspectorInline(
    obj: SceneObject,
    onUpdate: (SceneObject) -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalCrabbyPalette.current
    val swatches = listOf(0xFF969BA3L, 0xFF4CAF50L, 0xFF1999FFL, 0xFFF06056L, 0xFFF0C85AL, 0xFF9B6BFFL, 0xFF37474FL, 0xFFFAFAFAL)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(obj.className.displayName, color = palette.accentSoft, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Row {
                IconButton(onClick = onDuplicate, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate", tint = palette.textSecondary, modifier = Modifier.size(14.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = palette.coralHighlight, modifier = Modifier.size(14.dp))
                }
            }
        }

        OutlinedTextField(
            value = obj.name,
            onValueChange = { onUpdate(obj.copy(name = it)) },
            label = { Text("Name", fontSize = 10.sp) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        if (!obj.className.isContainer) {
            // Transform Section (Position & Size)
            Text("Transform", color = palette.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Vec3StepperRow("Pos", obj.position) { onUpdate(obj.copy(position = it)) }
            Vec3StepperRow("Size", obj.size, minVal = 0.5f) { onUpdate(obj.copy(size = it)) }

            // Appearance Section
            Text("Color", color = palette.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                swatches.forEach { hex ->
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(hex))
                            .border(
                                width = if (obj.colorHex == hex) 2.dp else 1.dp,
                                color = if (obj.colorHex == hex) Color.White else palette.borderSubtle,
                                shape = RoundedCornerShape(4.dp)
                            )
                            .clickable { onUpdate(obj.copy(colorHex = hex)) }
                    )
                }
            }

            Text("Material", color = palette.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PartMaterial.entries.forEach { mat ->
                    val sel = obj.material == mat
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (sel) palette.accentGlow else palette.surfaceGlass,
                        border = BorderStroke(0.5.dp, if (sel) palette.accentSoft else palette.borderSubtle),
                        modifier = Modifier.clickable { onUpdate(obj.copy(material = mat)) }
                    ) {
                        Text(mat.label, color = if (sel) Color.White else palette.textSecondary, fontSize = 9.5.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp))
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Anchored", color = palette.textPrimary, fontSize = 11.sp)
                Switch(checked = obj.anchored, onCheckedChange = { onUpdate(obj.copy(anchored = it)) })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("CanCollide", color = palette.textPrimary, fontSize = 11.sp)
                Switch(checked = obj.canCollide, onCheckedChange = { onUpdate(obj.copy(canCollide = it)) })
            }
            Column {
                Text("Transparency: ${"%.2f".format(obj.transparency)}", color = palette.textSecondary, fontSize = 10.sp)
                Slider(
                    value = obj.transparency,
                    onValueChange = { onUpdate(obj.copy(transparency = it)) },
                    valueRange = 0f..0.9f
                )
            }
        }
    }
}

@Composable
private fun Vec3StepperRow(
    label: String,
    vec: Vec3,
    minVal: Float = -500f,
    onChange: (Vec3) -> Unit
) {
    val palette = LocalCrabbyPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(label, color = palette.textMuted, fontSize = 9.5.sp, modifier = Modifier.width(24.dp))
        AxisChip("X", vec.x, Color(0xFFF06056)) { onChange(vec.copy(x = (vec.x + it).coerceAtLeast(minVal))) }
        AxisChip("Y", vec.y, Color(0xFF2ECC71)) { onChange(vec.copy(y = (vec.y + it).coerceAtLeast(minVal))) }
        AxisChip("Z", vec.z, Color(0xFF3388FF)) { onChange(vec.copy(z = (vec.z + it).coerceAtLeast(minVal))) }
    }
}

@Composable
private fun AxisChip(axis: String, value: Float, color: Color, onStep: (Float) -> Unit) {
    val palette = LocalCrabbyPalette.current
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = palette.surfaceGlass,
        border = BorderStroke(0.5.dp, palette.borderSubtle),
        modifier = Modifier.clickable { onStep(1f) }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(axis, color = color, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Text("%.1f".format(value), color = palette.textPrimary, fontSize = 9.sp)
        }
    }
}
