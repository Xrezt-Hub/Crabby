package com.crabby.studio.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crabby.studio.CrabbyUiState
import com.crabby.studio.CrabbyViewModel
import com.crabby.studio.data.catalog.CrabbyCatalog
import com.crabby.studio.ui.components.CrabbyGlassCard
import com.crabby.studio.ui.components.CrabbyMascot
import com.crabby.studio.ui.components.CrabbyMood
import com.crabby.studio.ui.components.CrabbyPrimaryPill
import com.crabby.studio.ui.components.MainTab
import com.crabby.studio.ui.theme.LocalCrabbyPalette

@Composable
fun HomeScreen(
    state: CrabbyUiState,
    viewModel: CrabbyViewModel,
    modifier: Modifier = Modifier
) {
    val palette = LocalCrabbyPalette.current
    var searchQuery by remember { mutableStateOf("") }
    var showNewProjectDialog by remember { mutableStateOf(false) }

    val totalObjects = state.projects.sumOf { it.objects.size }
    val totalScripts = state.projects.sumOf { it.scripts.size }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 10.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Bar: Brand + Global Search + Notifications + Profile/Settings
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CrabbyMascot(size = 38.dp, mood = CrabbyMood.HAPPY, animate = false)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Crabby",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.textPrimary
                    )
                }

                // Glass Search Pill
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(palette.surfaceGlass)
                        .border(1.dp, palette.borderSubtle, RoundedCornerShape(20.dp))
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search", tint = palette.textMuted, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text("Search projects, assets...", color = palette.textMuted, fontSize = 12.sp)
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(color = palette.textPrimary, fontSize = 13.sp),
                            cursorBrush = SolidColor(palette.accentPrimary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Notifications Bell
                Box {
                    Surface(
                        shape = CircleShape,
                        color = palette.surfaceGlass,
                        border = BorderStroke(1.dp, palette.borderSubtle)
                    ) {
                        IconButton(onClick = { viewModel.openNotifications(true) }, modifier = Modifier.size(38.dp)) {
                            Icon(Icons.Rounded.Notifications, contentDescription = "Notifications", tint = palette.textPrimary, modifier = Modifier.size(18.dp))
                        }
                    }
                    if (state.unreadNotifications > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(palette.coralHighlight)
                        )
                    }
                }

                // Profile / Settings
                Surface(
                    shape = CircleShape,
                    color = palette.accentPrimary.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, palette.accentPrimary.copy(alpha = 0.5f))
                ) {
                    IconButton(onClick = { viewModel.openSettings(true) }, modifier = Modifier.size(38.dp)) {
                        Icon(
                            if (state.session.isSignedIn) Icons.Rounded.Person else Icons.Rounded.Settings,
                            contentDescription = "Account and Settings",
                            tint = palette.accentSoft,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Live Search Results
        if (searchQuery.isNotBlank()) {
            val matchedProjects = state.projects.filter { it.name.contains(searchQuery, ignoreCase = true) }
            val matchedAssets = CrabbyCatalog.marketplaceAssets.filter {
                it.title.contains(searchQuery, ignoreCase = true) || it.tags.any { t -> t.contains(searchQuery, ignoreCase = true) }
            }
            val matchedLessons = CrabbyCatalog.lessons.filter { it.title.contains(searchQuery, ignoreCase = true) }

            item {
                CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Search Results", style = MaterialTheme.typography.titleMedium, color = palette.accentSoft)
                    Spacer(Modifier.height(8.dp))
                    if (matchedProjects.isEmpty() && matchedAssets.isEmpty() && matchedLessons.isEmpty()) {
                        Text("No matches found for \"$searchQuery\".", color = palette.textSecondary, fontSize = 13.sp)
                    } else {
                        matchedProjects.forEach { proj ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { viewModel.openProject(proj.id) }
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Project: ${proj.name}", color = palette.textPrimary, fontSize = 13.sp)
                                Text("Open →", color = palette.accentSoft, fontSize = 12.sp)
                            }
                        }
                        matchedAssets.forEach { asset ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { viewModel.selectTab(MainTab.MARKETPLACE) }
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Asset: ${asset.title}", color = palette.textPrimary, fontSize = 13.sp)
                                Text("Market →", color = palette.mintSuccess, fontSize = 12.sp)
                            }
                        }
                        matchedLessons.forEach { lesson ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { viewModel.selectTab(MainTab.LEARN) }
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Lesson: ${lesson.title}", color = palette.textPrimary, fontSize = 13.sp)
                                Text("Learn →", color = palette.amberWarn, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // Welcome Hero Banner with Sleek 2D Crabby Mascot
        item {
            val heroShape = RoundedCornerShape(26.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(heroShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF21143E), Color(0xFF341E63), Color(0xFF170F2B))
                        )
                    )
                    .border(1.dp, palette.borderSubtle, heroShape)
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (state.session.isSignedIn) "HEY ${state.session.displayName.uppercase()}" else "BUILD ON MOBILE",
                            color = palette.accentSoft,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Craft your next\nRoblox world.",
                            style = MaterialTheme.typography.headlineLarge,
                            color = palette.textPrimary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "3D parts, Luau scripts, and AI MCP connectors in your pocket.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CrabbyPrimaryPill(
                                text = "New Experience",
                                icon = Icons.Rounded.Add,
                                onClick = { showNewProjectDialog = true }
                            )
                            val latest = state.projects.firstOrNull()
                            if (latest != null) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0x33FFFFFF),
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clickable { viewModel.openProject(latest.id) }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.ArrowForward, contentDescription = "Resume last project", tint = palette.textPrimary, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    CrabbyMascot(size = 104.dp, mood = CrabbyMood.WAVING)
                }
            }
        }

        // Quick Access 2x2 Grid + MCP Connectors Banner
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Quick Access", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                    Text(
                        text = if (state.session.isSignedIn) "@${state.session.username}" else "Sign in →",
                        color = palette.accentSoft,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { viewModel.openAuth(true) }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickAccessCard(
                        title = "Studio",
                        subtitle = "3D & Luau IDE",
                        icon = Icons.Rounded.ViewInAr,
                        tint = palette.accentPrimary,
                        onClick = { viewModel.selectTab(MainTab.STUDIO) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickAccessCard(
                        title = "Crabby AI",
                        subtitle = "Code & debug",
                        icon = Icons.Rounded.AutoAwesome,
                        tint = Color(0xFFC06CFF),
                        onClick = { viewModel.selectTab(MainTab.CHAT) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickAccessCard(
                        title = "Marketplace",
                        subtitle = "Prefabs & scripts",
                        icon = Icons.Rounded.Storefront,
                        tint = palette.mintSuccess,
                        onClick = { viewModel.selectTab(MainTab.MARKETPLACE) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickAccessCard(
                        title = "Learn",
                        subtitle = "Luau & UI guides",
                        icon = Icons.Rounded.School,
                        tint = palette.amberWarn,
                        onClick = { viewModel.selectTab(MainTab.LEARN) },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Crabby Forge AI Card (High-Tech 3D Model & GUI Maker - Free)
                CrabbyGlassCard(
                    onClick = { viewModel.openForgeScreen(true) },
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
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF00F0FF).copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = "Crabby Forge AI", tint = Color(0xFF00F0FF), modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Crabby Forge AI", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                Text(
                                    "High-Tech 3D Model Maker & Forge GUI • 100% Free",
                                    color = Color(0xFF00F0FF),
                                    fontSize = 11.sp
                                )
                            }
                        }
                        Icon(Icons.Rounded.ArrowForward, contentDescription = null, tint = Color(0xFF00F0FF), modifier = Modifier.size(18.dp))
                    }
                }

                // MCP Connectors Quick Card (Claude, Gemini, ChatGPT)
                CrabbyGlassCard(
                    onClick = { viewModel.openMcpConnectors(true) },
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
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.accentPrimary.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Hub, contentDescription = "MCP Connectors", tint = palette.accentSoft, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("MCP Connectors", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                Text(
                                    if (state.mcpServerRunning) "Server Online • Claude, Gemini & ChatGPT"
                                    else "Connect Claude, Gemini & ChatGPT to Studio",
                                    color = if (state.mcpServerRunning) palette.mintSuccess else palette.textSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                        Icon(Icons.Rounded.ArrowForward, contentDescription = null, tint = palette.accentSoft, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Recent Projects Horizontal Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Recent Projects", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                    Text(
                        "See all →",
                        color = palette.accentSoft,
                        fontSize = 12.sp,
                        modifier = Modifier.clickable { viewModel.selectTab(MainTab.STUDIO) }
                    )
                }

                if (state.projects.isEmpty()) {
                    CrabbyGlassCard(onClick = { showNewProjectDialog = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Tap to create your first Roblox project", color = palette.textSecondary)
                    }
                } else {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        state.projects.take(6).forEach { project ->
                            CrabbyGlassCard(
                                onClick = { viewModel.openProject(project.id) },
                                modifier = Modifier.width(196.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(project.accentHex).copy(alpha = 0.25f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.ViewInAr, contentDescription = null, tint = Color(project.accentHex), modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(project.template, color = palette.accentSoft, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(project.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, maxLines = 1)
                                Spacer(Modifier.height(2.dp))
                                Text("${project.objects.size} parts • ${project.scripts.size} scripts", color = palette.textMuted, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }

        // Your Creations Summary
        item {
            CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Your Creations", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    StatColumn("${state.projects.size}", "Projects", palette.accentSoft)
                    StatColumn("$totalObjects", "3D Objects", palette.mintSuccess)
                    StatColumn("$totalScripts", "Luau Scripts", Color(0xFFC06CFF))
                    StatColumn("${state.completedLessons.size}/${CrabbyCatalog.lessons.size}", "Lessons", palette.amberWarn)
                }
            }
        }

        // Recommended Resources
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Recommended Resources", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                CrabbyCatalog.marketplaceAssets.take(2).forEach { asset ->
                    CrabbyGlassCard(
                        onClick = { viewModel.selectTab(MainTab.MARKETPLACE) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(asset.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                Text("by ${asset.creator} • ${asset.sourceBadge}", color = palette.textSecondary, fontSize = 12.sp)
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = palette.accentPrimary.copy(alpha = 0.2f)
                            ) {
                                Text("Explore", color = palette.accentSoft, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewProjectDialog) {
        CreateProjectDialog(
            onDismiss = { showNewProjectDialog = false },
            onCreate = { name, template ->
                viewModel.createProject(name, template, openImmediately = true)
                showNewProjectDialog = false
            },
            officialTemplates = state.officialTemplates,
            iconPaths = state.templateIconPaths,
            onCreateOfficial = { name, tpl ->
                viewModel.createProjectFromOfficialTemplate(tpl, customName = name, openImmediately = true)
                showNewProjectDialog = false
            }
        )
    }
}

@Composable
private fun QuickAccessCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCrabbyPalette.current
    CrabbyGlassCard(onClick = onClick, modifier = modifier) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tint.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                Text(subtitle, color = palette.textSecondary, fontSize = 11.sp)
            }
            Icon(Icons.Rounded.ArrowForward, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun StatColumn(value: String, label: String, color: Color) {
    val palette = LocalCrabbyPalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = color, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(label, color = palette.textMuted, fontSize = 11.sp)
    }
}
