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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Transform
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crabby.studio.CrabbyUiState
import com.crabby.studio.CrabbyViewModel
import com.crabby.studio.data.model.CrabbyProject
import com.crabby.studio.data.model.PartMaterial
import com.crabby.studio.data.model.SceneClassName
import com.crabby.studio.data.model.SceneObject
import com.crabby.studio.data.model.TerrainMaterial
import com.crabby.studio.ui.components.CrabbyGlassCard
import com.crabby.studio.ui.components.CrabbyMascot
import com.crabby.studio.ui.components.CrabbyMood
import com.crabby.studio.ui.components.CrabbyPrimaryPill
import com.crabby.studio.ui.studio.AxisLock
import com.crabby.studio.ui.studio.ScriptEditorView
import com.crabby.studio.ui.studio.TransformTool
import com.crabby.studio.ui.studio.Viewport3DCanvas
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
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 110.dp),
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
                    Text("Mobile 3D & Luau Workspace", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.surfaceGlass,
                        border = BorderStroke(1.dp, palette.borderSubtle),
                        modifier = Modifier.clickable { importLauncher.launch(arrayOf("*/*")) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.FileUpload, contentDescription = "Import", tint = palette.accentSoft, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Import", color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    CrabbyPrimaryPill(
                        text = "New",
                        icon = Icons.Rounded.Add,
                        onClick = { showCreateDialog = true }
                    )
                }
            }
        }

        if (state.projects.isEmpty()) {
            item {
                CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CrabbyMascot(size = 90.dp, mood = CrabbyMood.WAVING)
                        Spacer(Modifier.height(12.dp))
                        Text("No experiences yet", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text("Create a fresh Baseplate, Obby, or import an existing .rbxlx file.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                        Spacer(Modifier.height(16.dp))
                        CrabbyPrimaryPill(text = "Create First Experience", icon = Icons.Rounded.Add, onClick = { showCreateDialog = true })
                    }
                }
            }
        } else {
            items(state.projects, key = { it.id }) { project ->
                CrabbyGlassCard(
                    onClick = { viewModel.openProject(project.id) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(project.accentHex).copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.ViewInAr, contentDescription = null, tint = Color(project.accentHex))
                            }
                            Spacer(Modifier.width(12.dp))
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
                            IconButton(onClick = { renameTarget = project }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = "Rename", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { viewModel.duplicateProject(project.id) }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { viewModel.deleteProject(project.id) }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = palette.coralHighlight, modifier = Modifier.size(18.dp))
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
    onCreate: (String, String) -> Unit
) {
    val palette = LocalCrabbyPalette.current
    var name by remember { mutableStateOf("") }
    var selectedTemplate by remember { mutableStateOf("Baseplate") }
    val templates = listOf("Baseplate", "Obby Starter", "Tycoon Base", "Arena Kit")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Roblox Experience") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Experience Name") },
                    placeholder = { Text("e.g. Crystal Obby") },
                    singleLine = true
                )
                Text("Template", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    templates.forEach { tpl ->
                        val active = tpl == selectedTemplate
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) palette.accentPrimary.copy(alpha = 0.24f) else palette.surfaceGlass,
                            border = BorderStroke(1.dp, if (active) palette.accentPrimary else palette.borderSubtle),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedTemplate = tpl }
                        ) {
                            Text(
                                text = tpl,
                                color = if (active) palette.accentSoft else palette.textPrimary,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onCreate(name, selectedTemplate) }) { Text("Create") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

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
    var snapGrid by remember { mutableFloatStateOf(0.5f) }
    var showExplorerSheet by remember { mutableStateOf(false) }
    var showPropertiesSheet by remember { mutableStateOf(false) }
    var showAddPartSheet by remember { mutableStateOf(false) }
    var showCompatInfo by remember { mutableStateOf(false) }
    var activeTerrainMat by remember { mutableStateOf(TerrainMaterial.Grass) }

    val selectedObj = project.objects.firstOrNull { it.id == state.selectedObjectId }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
            .padding(top = 6.dp, bottom = 94.dp)
    ) {
        // Top Studio Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = { viewModel.closeActiveProject() }, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Projects", tint = palette.textPrimary)
                }
                Spacer(Modifier.width(4.dp))
                Column {
                    Text(project.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, maxLines = 1)
                    Text("${project.objects.size} objs • ${project.scripts.size} scripts", fontSize = 11.sp, color = palette.textSecondary)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { showCompatInfo = true }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Info, contentDescription = "Capabilities", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.surfaceGlass,
                    border = BorderStroke(1.dp, palette.borderSubtle),
                    modifier = Modifier.clickable { viewModel.exportActiveProjectRbxlx(context) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.IosShare, contentDescription = "Export .rbxlx", tint = palette.textPrimary, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(".rbxlx", color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF00F0FF).copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color(0xFF00F0FF).copy(alpha = 0.65f)),
                    modifier = Modifier.clickable { viewModel.openForgeScreen(true) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = "Crabby Forge AI", tint = Color(0xFF00F0FF), modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("Forge", color = Color(0xFF00F0FF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.accentPrimary.copy(alpha = 0.28f),
                    border = BorderStroke(1.dp, palette.accentPrimary),
                    modifier = Modifier.clickable { viewModel.openPublishScreen(true) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Publish, contentDescription = "Publish to Roblox", tint = palette.accentSoft, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("Publish", color = palette.accentSoft, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Studio Sub-Mode Switcher (3D Viewport | Script Editor | Terrain)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.surfaceGlass)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val modes = listOf(
                Triple(0, "3D Viewport", Icons.Rounded.ViewInAr),
                Triple(1, "Scripts", Icons.Rounded.Code),
                Triple(2, "Terrain", Icons.Rounded.Landscape)
            )
            modes.forEach { (idx, label, icon) ->
                val selected = state.studioSubMode == idx
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) palette.accentPrimary.copy(alpha = 0.26f) else Color.Transparent)
                        .clickable { viewModel.setStudioSubMode(idx) }
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(icon, contentDescription = label, tint = if (selected) palette.accentSoft else palette.textMuted, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(label, color = if (selected) palette.textPrimary else palette.textMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        when (state.studioSubMode) {
            0 -> {
                Viewport3DCanvas(
                    objects = project.objects,
                    terrain = project.terrain,
                    selectedObjectId = state.selectedObjectId,
                    activeTool = activeTool,
                    axisLock = axisLock,
                    snapGrid = snapGrid,
                    onSelectObject = { viewModel.selectSceneObject(it) },
                    onUpdateObject = { viewModel.updateSceneObject(it) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))

                if (activeTool != TransformTool.SELECT) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            AxisLock.entries.forEach { axis ->
                                val active = axisLock == axis
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) palette.accentPrimary.copy(alpha = 0.28f) else palette.surfaceGlass,
                                    modifier = Modifier.clickable { axisLock = axis }
                                ) {
                                    Text(
                                        text = axis.label,
                                        color = if (active) palette.accentSoft else palette.textSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.surfaceGlass,
                            modifier = Modifier.clickable {
                                snapGrid = when (snapGrid) {
                                    0f -> 0.5f
                                    0.5f -> 1f
                                    else -> 0f
                                }
                            }
                        ) {
                            Text(
                                text = if (snapGrid == 0f) "Snap: Off" else "Snap: ${snapGrid}st",
                                color = palette.accentSoft,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ToolChip("Orbit", Icons.Rounded.TouchApp, activeTool == TransformTool.SELECT) { activeTool = TransformTool.SELECT }
                    ToolChip("Move", Icons.Rounded.OpenWith, activeTool == TransformTool.MOVE) { activeTool = TransformTool.MOVE }
                    ToolChip("Rotate", Icons.Rounded.RotateRight, activeTool == TransformTool.ROTATE) { activeTool = TransformTool.ROTATE }
                    ToolChip("Scale", Icons.Rounded.Transform, activeTool == TransformTool.SCALE) { activeTool = TransformTool.SCALE }
                    ToolChip("Add", Icons.Rounded.Add, false) { showAddPartSheet = true }
                    ToolChip("Explorer", Icons.Rounded.AccountTree, false) { showExplorerSheet = true }
                    ToolChip("Props", Icons.Rounded.Tune, selectedObj != null) { showPropertiesSheet = true }
                }
            }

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
                    modifier = Modifier.weight(1f)
                )
            }

            2 -> {
                Viewport3DCanvas(
                    objects = project.objects,
                    terrain = project.terrain,
                    selectedObjectId = null,
                    activeTool = TransformTool.SELECT,
                    axisLock = AxisLock.FREE,
                    snapGrid = 0f,
                    onSelectObject = {},
                    onUpdateObject = {},
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Terrain Brush (Sculpt 3D heightmap)", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TerrainMaterial.entries.forEach { mat ->
                            val active = activeTerrainMat == mat
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) Color(mat.colorHex).copy(alpha = 0.35f) else palette.bgElevated,
                                border = BorderStroke(1.dp, if (active) Color(mat.colorHex) else palette.borderSubtle),
                                modifier = Modifier.clickable { activeTerrainMat = mat }
                            ) {
                                Text(
                                    text = mat.label,
                                    color = palette.textPrimary,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CrabbyPrimaryPill(
                            text = "Raise Center Hill",
                            onClick = {
                                for (gx in -1..1) for (gz in -1..1) {
                                    val boost = if (gx == 0 && gz == 0) 2.0f else 1.0f
                                    viewModel.sculptTerrain(gx, gz, boost, activeTerrainMat)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = palette.bgElevated,
                            border = BorderStroke(1.dp, palette.borderSubtle),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    for (gx in -3..3) for (gz in -3..3) {
                                        viewModel.sculptTerrain(gx, gz, 0f, activeTerrainMat, flatten = true)
                                    }
                                }
                        ) {
                            Box(modifier = Modifier.padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                                Text("Flatten All", color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddPartSheet) {
        ModalBottomSheet(onDismissRequest = { showAddPartSheet = false }, containerColor = palette.bgElevated) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Insert into Workspace", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                val insertables = listOf(
                    SceneClassName.Part,
                    SceneClassName.SpherePart,
                    SceneClassName.CylinderPart,
                    SceneClassName.WedgePart,
                    SceneClassName.SpawnLocation,
                    SceneClassName.Model,
                    SceneClassName.Folder
                )
                insertables.forEach { cls ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.surfaceGlass,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.addSceneObject(cls)
                                showAddPartSheet = false
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (cls.isContainer) Icons.Rounded.Folder else Icons.Rounded.ViewInAr,
                                contentDescription = null,
                                tint = palette.accentSoft
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(cls.displayName, color = palette.textPrimary, fontWeight = FontWeight.Medium)
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }

    if (showExplorerSheet) {
        ModalBottomSheet(onDismissRequest = { showExplorerSheet = false }, containerColor = palette.bgElevated) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Object Explorer", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                Text("Workspace (${project.objects.size})", style = MaterialTheme.typography.labelMedium, color = palette.accentSoft)
                project.objects.forEach { obj ->
                    val isSel = obj.id == state.selectedObjectId
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSel) palette.accentPrimary.copy(alpha = 0.24f) else palette.surfaceGlass,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.selectSceneObject(obj.id)
                                showExplorerSheet = false
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (obj.parentId != null) Spacer(Modifier.width(16.dp))
                                Icon(
                                    if (obj.className.isContainer) Icons.Rounded.Folder else Icons.Rounded.ViewInAr,
                                    contentDescription = null,
                                    tint = Color(obj.colorHex),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(obj.name, color = palette.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Text(obj.className.displayName, color = palette.textMuted, fontSize = 11.sp)
                                }
                            }
                            IconButton(onClick = { viewModel.deleteSceneObject(obj.id) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = palette.coralHighlight, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Scripts (${project.scripts.size})", style = MaterialTheme.typography.labelMedium, color = palette.accentSoft)
                project.scripts.forEach { script ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.surfaceGlass,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.openScriptTab(script.id)
                                viewModel.setStudioSubMode(1)
                                showExplorerSheet = false
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Code, contentDescription = null, tint = palette.mintSuccess, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(script.name, color = palette.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text("${script.type.label} • ${script.serviceRoot}", color = palette.textMuted, fontSize = 11.sp)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(22.dp))
            }
        }
    }

    if (showPropertiesSheet) {
        ModalBottomSheet(onDismissRequest = { showPropertiesSheet = false }, containerColor = palette.bgElevated) {
            if (selectedObj == null) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Tap a 3D object in the viewport or Explorer to inspect its properties.", color = palette.textSecondary)
                }
            } else {
                PropertiesInspectorSheet(
                    obj = selectedObj,
                    onUpdate = { viewModel.updateSceneObject(it) },
                    onDuplicate = { viewModel.duplicateSelectedObject() },
                    onDelete = {
                        viewModel.deleteSceneObject(selectedObj.id)
                        showPropertiesSheet = false
                    }
                )
            }
        }
    }

    if (showCompatInfo) {
        AlertDialog(
            onDismissRequest = { showCompatInfo = false },
            title = { Text("Crabby Native vs. Roblox Studio") },
            text = {
                Text(
                    "Native in Crabby:\n• Interactive 3D Viewport, Parts, Models, Folders & Terrain Sculpting\n• Crabby Forge AI: Free on-device 3D Model Maker & High-Tech Forge GUI\n• Luau Script Editor with syntax highlighting, autocomplete & linter\n• Genuine .rbxlx / .rbxmx XML import & export\n• Direct publishing & Experience metadata editing via official Roblox Open Cloud APIs\n• Background MCP Server for Claude, Gemini & ChatGPT\n\nRequires Roblox Studio Desktop:\n• Live local Roblox physics/server playtest engine",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showCompatInfo = false }) { Text("Got it") }
            }
        )
    }
}

@Composable
private fun ToolChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalCrabbyPalette.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) palette.accentPrimary.copy(alpha = 0.28f) else palette.surfaceGlass,
        border = BorderStroke(1.dp, if (selected) palette.accentPrimary else palette.borderSubtle),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = if (selected) palette.accentSoft else palette.textSecondary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text(label, color = if (selected) palette.textPrimary else palette.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun PropertiesInspectorSheet(
    obj: SceneObject,
    onUpdate: (SceneObject) -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalCrabbyPalette.current
    val swatches = listOf(0xFF9B6BFFL, 0xFFCDB4FFL, 0xFFFF7AA2L, 0xFF5EE8B7L, 0xFFFFC266L, 0xFF6B9BFFL, 0xFF28213DL, 0xFFF5F2FCL)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Properties • ${obj.className.displayName}", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
            Row {
                IconButton(onClick = onDuplicate) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate", tint = palette.accentSoft)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = palette.coralHighlight)
                }
            }
        }

        OutlinedTextField(
            value = obj.name,
            onValueChange = { onUpdate(obj.copy(name = it)) },
            label = { Text("Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        if (!obj.className.isContainer) {
            Text("Color", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                swatches.forEach { hex ->
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(
                                width = if (obj.colorHex == hex) 2.5.dp else 1.dp,
                                color = if (obj.colorHex == hex) Color.White else palette.borderSubtle,
                                shape = CircleShape
                            )
                            .clickable { onUpdate(obj.copy(colorHex = hex)) }
                    )
                }
            }

            Text("Material", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PartMaterial.entries.forEach { mat ->
                    val sel = obj.material == mat
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (sel) palette.accentPrimary.copy(alpha = 0.28f) else palette.surfaceGlass,
                        modifier = Modifier.clickable { onUpdate(obj.copy(material = mat)) }
                    ) {
                        Text(mat.label, color = if (sel) palette.accentSoft else palette.textSecondary, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Anchored", color = palette.textPrimary)
                Switch(checked = obj.anchored, onCheckedChange = { onUpdate(obj.copy(anchored = it)) })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("CanCollide", color = palette.textPrimary)
                Switch(checked = obj.canCollide, onCheckedChange = { onUpdate(obj.copy(canCollide = it)) })
            }

            Column {
                Text("Transparency: ${"%.2f".format(obj.transparency)}", color = palette.textSecondary, fontSize = 12.sp)
                Slider(
                    value = obj.transparency,
                    onValueChange = { onUpdate(obj.copy(transparency = it)) },
                    valueRange = 0f..0.9f
                )
            }
        }
        Spacer(Modifier.height(22.dp))
    }
}
