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
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Transform
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.ViewSidebar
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.crabby.studio.CrabbyUiState
import com.crabby.studio.CrabbyViewModel
import com.crabby.studio.data.catalog.RobloxTemplatesCatalog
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
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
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
                    Text("16 Official Roblox Studio Templates • Landscape 3D & Luau", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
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

        // Quick Template Launcher Strip right in Studio Home!
        item {
            Text("Roblox Studio Templates", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RobloxTemplatesCatalog.allTemplates.forEach { tpl ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.surfaceGlass,
                        border = BorderStroke(1.dp, Color(tpl.accentHex).copy(alpha = 0.45f)),
                        modifier = Modifier
                            .width(172.dp)
                            .clickable {
                                viewModel.createProject(tpl.name, tpl.id, openImmediately = true)
                            }
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(tpl.skyHex), Color(tpl.accentHex).copy(alpha = 0.85f))
                                        )
                                    ),
                                contentAlignment = Alignment.BottomStart
                            ) {
                                Text(
                                    tpl.category.uppercase(),
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier
                                        .padding(6.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0x66000000))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(tpl.name, color = palette.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(tpl.subtitle, color = palette.textSecondary, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 13.sp)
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
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        CrabbyMascot(size = 70.dp, mood = CrabbyMood.WAVING)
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
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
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
    var selectedCategory by remember { mutableStateOf("All") }
    val categories = listOf("All", "Base", "Gameplay", "Worlds")
    val filtered = remember(selectedCategory) {
        if (selectedCategory == "All") RobloxTemplatesCatalog.allTemplates
        else RobloxTemplatesCatalog.allTemplates.filter { it.category == selectedCategory }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = palette.bgElevated,
            border = BorderStroke(1.dp, palette.borderSubtle),
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .heightIn(max = 360.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("New Roblox Experience", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                        Text("All 16 official Roblox Studio templates with live 3D Play Preview", color = palette.textSecondary, fontSize = 11.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            placeholder = { Text("Experience name...", fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.width(200.dp)
                        )
                        CrabbyPrimaryPill(
                            text = "Create",
                            icon = Icons.Rounded.Add,
                            onClick = { onCreate(name.ifBlank { selectedTemplate }, selectedTemplate) }
                        )
                        TextButton(onClick = onDismiss) { Text("Cancel") }
                    }
                }

                // Category filter strip
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.forEach { cat ->
                        val active = cat == selectedCategory
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) palette.accentPrimary.copy(alpha = 0.28f) else palette.surfaceGlass,
                            border = BorderStroke(1.dp, if (active) palette.accentPrimary else palette.borderSubtle),
                            modifier = Modifier.clickable { selectedCategory = cat }
                        ) {
                            Text(
                                cat,
                                color = if (active) palette.textPrimary else palette.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                // Landscape 2-column scrollable template grid
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filtered.chunked(3).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { tpl ->
                                val active = tpl.id == selectedTemplate
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (active) Color(tpl.accentHex).copy(alpha = 0.22f) else palette.surfaceGlass,
                                    border = BorderStroke(
                                        if (active) 2.dp else 1.dp,
                                        if (active) Color(tpl.accentHex) else palette.borderSubtle
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedTemplate = tpl.id }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(Color(tpl.skyHex), Color(tpl.accentHex))
                                                    )
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.ViewInAr, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(tpl.name, color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(tpl.subtitle, color = palette.textSecondary, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                            repeat(3 - rowItems.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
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
    var isPlayMode by remember { mutableStateOf(false) }
    var showRightInspector by remember { mutableStateOf(true) }
    var inspectorTab by remember { mutableIntStateOf(0) } // 0 = Explorer, 1 = Properties
    var showAddPartSheet by remember { mutableStateOf(false) }
    var showCompatInfo by remember { mutableStateOf(false) }
    var activeTerrainMat by remember { mutableStateOf(TerrainMaterial.Grass) }

    val selectedObj = project.objects.firstOrNull { it.id == state.selectedObjectId }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        // Compact Landscape Pro Studio Top Bar (zero overlap!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(onClick = { viewModel.closeActiveProject() }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Projects", tint = palette.textPrimary, modifier = Modifier.size(18.dp))
                }
                Column {
                    Text(project.name, color = palette.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${project.template} • ${project.objects.size} objs • ${project.scripts.size} scripts", fontSize = 10.sp, color = palette.textSecondary)
                }

                Spacer(Modifier.width(6.dp))

                // Mode Switcher Pills inline in landscape top bar
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surfaceGlass)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    val modes = listOf(
                        Triple(0, "3D", Icons.Rounded.ViewInAr),
                        Triple(1, "Scripts", Icons.Rounded.Code),
                        Triple(2, "Terrain", Icons.Rounded.Landscape)
                    )
                    modes.forEach { (idx, label, icon) ->
                        val selected = state.studioSubMode == idx
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (selected) palette.accentPrimary.copy(alpha = 0.28f) else Color.Transparent)
                                .clickable {
                                    isPlayMode = false
                                    viewModel.setStudioSubMode(idx)
                                }
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(icon, contentDescription = label, tint = if (selected) palette.accentSoft else palette.textMuted, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(label, color = if (selected) palette.textPrimary else palette.textMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Right Action Controls: Play/Stop, .rbxlx, Forge, Publish, Sidebar Toggle
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.studioSubMode == 0) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isPlayMode) Color(0xFFFF5252).copy(alpha = 0.24f) else Color(0xFF00E676).copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, if (isPlayMode) Color(0xFFFF5252) else Color(0xFF00E676)),
                        modifier = Modifier.clickable { isPlayMode = !isPlayMode }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (isPlayMode) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlayMode) "Stop" else "Play",
                                tint = if (isPlayMode) Color(0xFFFF5252) else Color(0xFF69F0AE),
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                if (isPlayMode) "Stop" else "Play",
                                color = if (isPlayMode) Color(0xFFFF8A80) else Color(0xFF69F0AE),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.surfaceGlass,
                    border = BorderStroke(1.dp, palette.borderSubtle),
                    modifier = Modifier.clickable { viewModel.exportActiveProjectRbxlx(context) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.IosShare, contentDescription = "Export .rbxlx", tint = palette.textPrimary, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(".rbxlx", color = palette.textPrimary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF00F0FF).copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color(0xFF00F0FF).copy(alpha = 0.65f)),
                    modifier = Modifier.clickable { viewModel.openForgeScreen(true) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = "Crabby Forge AI", tint = Color(0xFF00F0FF), modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("Forge", color = Color(0xFF00F0FF), fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.accentPrimary.copy(alpha = 0.28f),
                    border = BorderStroke(1.dp, palette.accentPrimary),
                    modifier = Modifier.clickable { viewModel.openPublishScreen(true) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Publish, contentDescription = "Publish to Roblox", tint = palette.accentSoft, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("Publish", color = palette.accentSoft, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                }
                if (state.studioSubMode == 0 && !isPlayMode) {
                    IconButton(onClick = { showRightInspector = !showRightInspector }, modifier = Modifier.size(28.dp)) {
                        Icon(
                            Icons.Rounded.ViewSidebar,
                            contentDescription = "Toggle Inspector",
                            tint = if (showRightInspector) palette.accentSoft else palette.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                IconButton(onClick = { showCompatInfo = true }, modifier = Modifier.size(26.dp)) {
                    Icon(Icons.Rounded.Info, contentDescription = "Info", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                }
            }
        }

        // Main Landscape Split Body
        when (state.studioSubMode) {
            0 -> {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Left/Center: Widescreen 3D Viewport + Bottom Transform Strip
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Viewport3DCanvas(
                            objects = project.objects,
                            terrain = project.terrain,
                            selectedObjectId = state.selectedObjectId,
                            activeTool = activeTool,
                            axisLock = axisLock,
                            snapGrid = snapGrid,
                            onSelectObject = {
                                viewModel.selectSceneObject(it)
                                if (it != null) inspectorTab = 1
                            },
                            onUpdateObject = { viewModel.updateSceneObject(it) },
                            isPlayMode = isPlayMode,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        )

                        if (!isPlayMode) {
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ToolChip("Orbit", Icons.Rounded.TouchApp, activeTool == TransformTool.SELECT) { activeTool = TransformTool.SELECT }
                                ToolChip("Move", Icons.Rounded.OpenWith, activeTool == TransformTool.MOVE) { activeTool = TransformTool.MOVE }
                                ToolChip("Rotate", Icons.Rounded.RotateRight, activeTool == TransformTool.ROTATE) { activeTool = TransformTool.ROTATE }
                                ToolChip("Scale", Icons.Rounded.Transform, activeTool == TransformTool.SCALE) { activeTool = TransformTool.SCALE }
                                ToolChip("Add Part", Icons.Rounded.Add, false) { showAddPartSheet = true }

                                if (activeTool != TransformTool.SELECT) {
                                    AxisLock.entries.forEach { axis ->
                                        val active = axisLock == axis
                                        Surface(
                                            shape = RoundedCornerShape(9.dp),
                                            color = if (active) palette.accentPrimary.copy(alpha = 0.28f) else palette.surfaceGlass,
                                            modifier = Modifier.clickable { axisLock = axis }
                                        ) {
                                            Text(axis.label, color = if (active) palette.accentSoft else palette.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(9.dp),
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
                                            if (snapGrid == 0f) "Snap:Off" else "Snap:${snapGrid}st",
                                            color = palette.accentSoft,
                                            fontSize = 10.sp,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Right Side Panel: Docked Explorer & Properties Inspector (Landscape Pro Studio!)
                    if (showRightInspector && !isPlayMode) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = palette.surfaceGlass,
                            border = BorderStroke(1.dp, palette.borderSubtle),
                            modifier = Modifier
                                .width(228.dp)
                                .fillMaxHeight()
                        ) {
                            Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                                // Inspector Tabs
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.bgDeep.copy(alpha = 0.6f))
                                        .padding(3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    listOf(0 to "Explorer", 1 to "Properties").forEach { (idx, title) ->
                                        val active = inspectorTab == idx
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (active) palette.accentPrimary.copy(alpha = 0.3f) else Color.Transparent)
                                                .clickable { inspectorTab = idx }
                                                .padding(vertical = 5.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(title, color = if (active) palette.textPrimary else palette.textMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))

                                if (inspectorTab == 0) {
                                    // Explorer Tree
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .verticalScroll(rememberScrollState()),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text("Workspace (${project.objects.size})", color = palette.accentSoft, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        project.objects.forEach { obj ->
                                            val isSel = obj.id == state.selectedObjectId
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (isSel) palette.accentPrimary.copy(alpha = 0.26f) else Color.Transparent)
                                                    .clickable {
                                                        viewModel.selectSceneObject(obj.id)
                                                        inspectorTab = 1
                                                    }
                                                    .padding(horizontal = 6.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                                    if (obj.parentId != null) Spacer(Modifier.width(10.dp))
                                                    Icon(
                                                        if (obj.className.isContainer) Icons.Rounded.Folder else Icons.Rounded.ViewInAr,
                                                        contentDescription = null,
                                                        tint = Color(obj.colorHex),
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(obj.name, color = palette.textPrimary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                                IconButton(onClick = { viewModel.deleteSceneObject(obj.id) }, modifier = Modifier.size(22.dp)) {
                                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = palette.coralHighlight, modifier = Modifier.size(13.dp))
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text("Scripts (${project.scripts.size})", color = palette.mintSuccess, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        project.scripts.forEach { script ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable {
                                                        viewModel.openScriptTab(script.id)
                                                        viewModel.setStudioSubMode(1)
                                                    }
                                                    .padding(horizontal = 6.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Rounded.Code, contentDescription = null, tint = palette.mintSuccess, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(script.name, color = palette.textPrimary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }
                                } else {
                                    // Properties Panel
                                    if (selectedObj == null) {
                                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                            Text("Tap any 3D part to inspect & edit properties.", color = palette.textMuted, fontSize = 11.sp)
                                        }
                                    } else {
                                        PropertiesInspectorInline(
                                            obj = selectedObj,
                                            onUpdate = { viewModel.updateSceneObject(it) },
                                            onDuplicate = { viewModel.duplicateSelectedObject() },
                                            onDelete = { viewModel.deleteSceneObject(selectedObj.id) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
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
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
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
                            .fillMaxHeight()
                    )
                    CrabbyGlassCard(modifier = Modifier.width(230.dp).fillMaxHeight()) {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Terrain Sculpt", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text("Material", color = palette.textSecondary, fontSize = 11.sp)
                            TerrainMaterial.entries.chunked(2).forEach { pair ->
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    pair.forEach { mat ->
                                        val active = activeTerrainMat == mat
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (active) Color(mat.colorHex).copy(alpha = 0.35f) else palette.bgElevated,
                                            border = BorderStroke(1.dp, if (active) Color(mat.colorHex) else palette.borderSubtle),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { activeTerrainMat = mat }
                                        ) {
                                            Text(mat.label, color = palette.textPrimary, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
                                        }
                                    }
                                }
                            }
                            CrabbyPrimaryPill(
                                text = "Raise Center Hill",
                                onClick = {
                                    for (gx in -1..1) for (gz in -1..1) {
                                        val boost = if (gx == 0 && gz == 0) 2.0f else 1.0f
                                        viewModel.sculptTerrain(gx, gz, boost, activeTerrainMat)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = palette.bgElevated,
                                border = BorderStroke(1.dp, palette.borderSubtle),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        for (gx in -4..4) for (gz in -4..4) {
                                            viewModel.sculptTerrain(gx, gz, 0f, activeTerrainMat, flatten = true)
                                        }
                                    }
                            ) {
                                Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                    Text("Flatten All", color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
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
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    insertables.forEach { cls ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.surfaceGlass,
                            border = BorderStroke(1.dp, palette.borderSubtle),
                            modifier = Modifier.clickable {
                                viewModel.addSceneObject(cls)
                                showAddPartSheet = false
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    if (cls.isContainer) Icons.Rounded.Folder else Icons.Rounded.ViewInAr,
                                    contentDescription = null,
                                    tint = palette.accentSoft,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(cls.displayName, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }

    if (showCompatInfo) {
        AlertDialog(
            onDismissRequest = { showCompatInfo = false },
            title = { Text("Crabby Native vs. Roblox Studio") },
            text = {
                Text(
                    "Native in Crabby:\n• All 16 Roblox Studio Templates with live In-Game Playtest Preview\n• Landscape 3D Viewport with Roblox Skybox, Explorer & Properties\n• Luau Script Editor, Crabby Forge AI & GFX Studio\n• Genuine .rbxlx / .rbxmx XML export & Roblox Open Cloud publishing\n\nFull multiplayer physics & Luau server runtime run when published to Roblox.",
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
        shape = RoundedCornerShape(11.dp),
        color = if (selected) palette.accentPrimary.copy(alpha = 0.28f) else palette.surfaceGlass,
        border = BorderStroke(1.dp, if (selected) palette.accentPrimary else palette.borderSubtle),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = if (selected) palette.accentSoft else palette.textSecondary, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, color = if (selected) palette.textPrimary else palette.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun PropertiesInspectorInline(
    obj: SceneObject,
    onUpdate: (SceneObject) -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCrabbyPalette.current
    val swatches = listOf(0xFFA3A2A5L, 0xFF4CAF50L, 0xFF00E5FFL, 0xFFFF5252L, 0xFFFFD54FL, 0xFF9B6BFFL, 0xFF37474FL, 0xFFFAFAFAL)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(obj.className.displayName, color = palette.accentSoft, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Row {
                IconButton(onClick = onDuplicate, modifier = Modifier.size(26.dp)) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate", tint = palette.accentSoft, modifier = Modifier.size(15.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(26.dp)) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = palette.coralHighlight, modifier = Modifier.size(15.dp))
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
            Text("Color", color = palette.textSecondary, fontSize = 10.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                swatches.forEach { hex ->
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(
                                width = if (obj.colorHex == hex) 2.dp else 1.dp,
                                color = if (obj.colorHex == hex) Color.White else palette.borderSubtle,
                                shape = CircleShape
                            )
                            .clickable { onUpdate(obj.copy(colorHex = hex)) }
                    )
                }
            }

            Text("Material", color = palette.textSecondary, fontSize = 10.sp)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PartMaterial.entries.forEach { mat ->
                    val sel = obj.material == mat
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (sel) palette.accentPrimary.copy(alpha = 0.28f) else palette.bgElevated,
                        modifier = Modifier.clickable { onUpdate(obj.copy(material = mat)) }
                    ) {
                        Text(mat.label, color = if (sel) palette.accentSoft else palette.textSecondary, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp))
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
