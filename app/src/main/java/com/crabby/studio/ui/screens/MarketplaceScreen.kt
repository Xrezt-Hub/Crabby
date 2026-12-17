package com.crabby.studio.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crabby.studio.CrabbyViewModel
import com.crabby.studio.data.catalog.CrabbyCatalog
import com.crabby.studio.data.model.MarketplaceAsset
import com.crabby.studio.data.model.MarketplaceCategory
import com.crabby.studio.ui.components.CrabbyGlassCard
import com.crabby.studio.ui.components.CrabbyPrimaryPill
import com.crabby.studio.ui.theme.LocalCrabbyPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketplaceScreen(
    viewModel: CrabbyViewModel,
    modifier: Modifier = Modifier
) {
    val palette = LocalCrabbyPalette.current
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(MarketplaceCategory.ALL) }
    var inspectedAsset by remember { mutableStateOf<MarketplaceAsset?>(null) }

    val filtered = remember(query, selectedCategory) {
        CrabbyCatalog.marketplaceAssets.filter { asset ->
            val catOk = selectedCategory == MarketplaceCategory.ALL || asset.category == selectedCategory
            val qOk = query.isBlank() ||
                asset.title.contains(query, ignoreCase = true) ||
                asset.description.contains(query, ignoreCase = true) ||
                asset.tags.any { it.contains(query, ignoreCase = true) }
            catOk && qOk
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Marketplace", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                Text("Curated Crabby prefabs, verified Luau scripts & UI kits", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.textMuted) },
                    placeholder = { Text("Search models, scripts, UI kits...") },
                    shape = RoundedCornerShape(18.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MarketplaceCategory.entries.forEach { cat ->
                        val active = cat == selectedCategory
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) palette.accentPrimary.copy(alpha = 0.25f) else palette.surfaceGlass,
                            border = BorderStroke(1.dp, if (active) palette.accentPrimary else palette.borderSubtle),
                            modifier = Modifier.clickable { selectedCategory = cat }
                        ) {
                            Text(
                                text = cat.label,
                                color = if (active) palette.accentSoft else palette.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        items(filtered, key = { it.id }) { asset ->
            CrabbyGlassCard(
                onClick = { inspectedAsset = asset },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(asset.previewColorHex).copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (asset.prefabObjects.isNotEmpty()) Icons.Rounded.ViewInAr else Icons.Rounded.Code,
                            contentDescription = null,
                            tint = Color(asset.previewColorHex),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(asset.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.Rounded.Verified, contentDescription = "Verified", tint = palette.accentSoft, modifier = Modifier.size(14.dp))
                        }
                        Text("by ${asset.creator} • ${asset.category.label}", color = palette.textSecondary, fontSize = 12.sp)
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = palette.amberWarn, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(2.dp))
                                Text("${asset.rating}", color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Text("${asset.installs} inserts", color = palette.textMuted, fontSize = 11.sp)
                            Text(asset.sourceBadge, color = palette.mintSuccess, fontSize = 11.sp)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(asset.description, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary, maxLines = 2)
            }
        }
    }

    inspectedAsset?.let { asset ->
        ModalBottomSheet(onDismissRequest = { inspectedAsset = null }, containerColor = palette.bgElevated) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(asset.title, style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                Text("Creator: ${asset.creator} • ${asset.sourceBadge}", color = palette.accentSoft, fontSize = 12.sp)
                Text(asset.description, style = MaterialTheme.typography.bodyLarge, color = palette.textSecondary)

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    asset.tags.forEach { tag ->
                        Surface(shape = RoundedCornerShape(10.dp), color = palette.surfaceGlass) {
                            Text("#$tag", color = palette.textSecondary, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                }

                if (asset.prefabObjects.isNotEmpty()) {
                    Text("Includes ${asset.prefabObjects.size} 3D Workspace Part(s)", color = palette.mintSuccess, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                if (asset.luauCode != null) {
                    Text("Luau Script Preview:", color = palette.textSecondary, fontSize = 12.sp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0D0A17))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = asset.luauCode.lines().take(8).joinToString("\n"),
                            color = palette.accentSoft,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        )
                    }
                }

                CrabbyPrimaryPill(
                    text = "Insert into Active Project",
                    icon = Icons.Rounded.Download,
                    onClick = {
                        viewModel.insertMarketplaceAsset(asset)
                        inspectedAsset = null
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}
