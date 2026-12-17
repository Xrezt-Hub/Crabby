package com.crabby.studio.ui.screens

import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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
fun AuthScreen(
    state: CrabbyUiState,
    viewModel: CrabbyViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCrabbyPalette.current
    val context = LocalContext.current
    var guestName by remember { mutableStateOf(state.session.displayName.ifBlank { "Crabby Builder" }) }

    val publishedGames = state.projects.filter {
        it.robloxPlaceId.isNotBlank() || it.lastPublishedVersion != null
    }

    fun openBrowser(url: String) {
        runCatching {
            CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(context, Uri.parse(url))
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 10.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
            }
            Text("Roblox Profile & Account", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
        }

        // Security Guarantee Card
        CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CrabbyMascot(size = 64.dp, mood = if (state.session.isSignedIn) CrabbyMood.CELEBRATING else CrabbyMood.HAPPY)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = palette.mintSuccess, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Zero Password Collection", color = palette.mintSuccess, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Crabby never asks for your Roblox password. Sign in strictly via official Roblox OAuth 2.0 PKCE, Cross-Device Quick Sign-In, or Local Studio mode.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }
            }
        }

        if (state.session.isSignedIn) {
            CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.mintSuccess, modifier = Modifier.size(26.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(state.session.displayName, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                        Text("@${state.session.username} • ${state.session.authMethod.name}", color = palette.accentSoft, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.bgElevated,
                        border = BorderStroke(1.dp, palette.borderSubtle),
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                val profileUrl = if (state.session.userId.isNotBlank() && !state.session.userId.startsWith("local_")) {
                                    "https://www.roblox.com/users/${state.session.userId}/profile#!/creations"
                                } else {
                                    "https://www.roblox.com/my/profile#!/creations"
                                }
                                openBrowser(profileUrl)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, tint = palette.accentSoft, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Roblox Profile", color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.coralHighlight.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, palette.coralHighlight.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { viewModel.logout() }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Logout, contentDescription = "Sign out", tint = palette.coralHighlight, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sign Out", color = palette.coralHighlight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Published Roblox Games on Your Profile
        CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Games on Your Profile", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                Text("${publishedGames.size} linked", color = palette.accentSoft, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(8.dp))
            if (publishedGames.isEmpty()) {
                Text(
                    "No games published to Roblox yet. Open any project in Studio and tap Publish to create & add it to your Roblox profile.",
                    color = palette.textSecondary,
                    fontSize = 12.sp
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    publishedGames.forEach { proj ->
                        val isPub = proj.robloxVisibility.equals("PUBLIC", ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.bgElevated,
                            border = BorderStroke(1.dp, palette.borderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(proj.name, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text(
                                            buildString {
                                                append(if (isPub) "PUBLIC" else "PRIVATE")
                                                proj.lastPublishedVersion?.let { append(" • v$it") }
                                                if (proj.robloxPlaceId.isNotBlank()) append(" • Place ${proj.robloxPlaceId}")
                                            },
                                            color = if (isPub) palette.mintSuccess else palette.textSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = palette.accentPrimary.copy(alpha = 0.2f),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                viewModel.openProject(proj.id)
                                                viewModel.openAuth(false)
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(vertical = 8.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = palette.accentSoft, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Edit Game", color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = palette.bgDeep,
                                        border = BorderStroke(1.dp, palette.borderSubtle),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                viewModel.openProject(proj.id)
                                                viewModel.openAuth(false)
                                                viewModel.openPublishScreen(true)
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(vertical = 8.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Rounded.Publish, contentDescription = null, tint = palette.accentSoft, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Roblox Settings", color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    if (proj.robloxPlaceId.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = palette.bgDeep,
                                            border = BorderStroke(1.dp, palette.borderSubtle),
                                            modifier = Modifier.clickable {
                                                openBrowser("https://www.roblox.com/games/${proj.robloxPlaceId.trim()}")
                                            }
                                        ) {
                                            Icon(
                                                Icons.Rounded.OpenInBrowser,
                                                contentDescription = "Open on Roblox",
                                                tint = palette.accentSoft,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp).size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Official Roblox OAuth 2.0 PKCE
        CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Official Roblox OAuth 2.0 (PKCE)", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Spacer(Modifier.height(4.dp))
            Text(
                "Redirects securely to apis.roblox.com in Chrome Custom Tabs using S256 PKCE. Configure your OAuth Client ID in Settings → Account.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
            Spacer(Modifier.height(12.dp))
            CrabbyPrimaryPill(
                text = "Continue with Roblox OAuth",
                icon = Icons.Rounded.Login,
                onClick = { viewModel.startRobloxOAuth(context) },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Official Roblox Quick Sign-In Code
        CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Roblox Quick Sign-In Code", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Spacer(Modifier.height(4.dp))
            Text(
                "Generates an official cross-device login code from Roblox's auth-token-service so you can approve sign-in directly inside the Roblox app or website.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
            Spacer(Modifier.height(12.dp))

            val quick = state.quickSignInCode
            if (quick != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.bgDeep)
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("YOUR ROBLOX CODE", color = palette.textMuted, fontSize = 11.sp, letterSpacing = 1.sp)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = quick.code,
                            color = palette.accentSoft,
                            fontSize = 30.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 6.sp
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                CrabbyPrimaryPill(
                    text = "Confirm Code on Roblox.com",
                    icon = Icons.Rounded.OpenInBrowser,
                    onClick = { viewModel.authManager.openQuickSignInPortal(context, quick.confirmUrl) },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.surfaceGlassStrong,
                    border = BorderStroke(1.dp, palette.borderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.generateQuickSignInCode() }
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (state.authLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = palette.accentSoft)
                        } else {
                            Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = palette.accentSoft, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Generate Quick Sign-In Code", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // Local Offline Studio Profile
        CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Local Studio Profile (Offline)", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Spacer(Modifier.height(4.dp))
            Text(
                "Build 3D scenes, edit Luau scripts, and export .rbxlx files immediately without connecting a Roblox account.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = guestName,
                onValueChange = { guestName = it },
                label = { Text("Builder Display Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            CrabbyPrimaryPill(
                text = "Use Local Studio Profile",
                onClick = { viewModel.signInLocalGuest(guestName) },
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (state.authError != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.coralHighlight.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, palette.coralHighlight.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = state.authError,
                    color = palette.coralHighlight,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }
}
