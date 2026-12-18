package com.crabby.studio.ui.screens

import android.content.Intent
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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Key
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
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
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
    var cookieInput by remember { mutableStateOf("") }

    val publishedGames = state.projects.filter {
        it.robloxPlaceId.isNotBlank() || it.lastPublishedVersion != null
    }

    fun openBrowser(url: String) {
        val uri = Uri.parse(url)
        val ok = runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
        }.isSuccess
        if (!ok) {
            runCatching {
                CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(context, uri)
            }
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
                        "Sign in via Roblox Quick Sign-In to unlock exact official Roblox Studio .rbxl templates directly from Roblox CDN.",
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

        // Official Roblox Quick Sign-In Code (Ported from Rustudio quick_login.rs)
        CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Roblox Quick Sign-In (Recommended)", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Spacer(Modifier.height(4.dp))
            Text(
                "Generates a 6-character code, copies it automatically, and opens Roblox in your browser. Once you tap Confirm on Roblox, Crabby signs you in automatically!",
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
                        .clickable { viewModel.copyQuickCodeAndOpen(context) }
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = palette.accentSoft, modifier = Modifier.size(13.dp))
                            Text("TAP CODE TO COPY & OPEN BROWSER", color = palette.textMuted, fontSize = 10.sp, letterSpacing = 0.8.sp)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = quick.code,
                            color = palette.accentSoft,
                            fontSize = 32.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 6.sp
                        )
                        if (state.quickSignInStatus != null) {
                            Spacer(Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(13.dp),
                                    strokeWidth = 2.dp,
                                    color = palette.mintSuccess
                                )
                                Text(
                                    text = state.quickSignInStatus,
                                    color = palette.mintSuccess,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CrabbyPrimaryPill(
                        text = "Copy Code & Open Roblox",
                        icon = Icons.Rounded.OpenInBrowser,
                        onClick = { viewModel.copyQuickCodeAndOpen(context) },
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { viewModel.cancelQuickSignIn() }) {
                        Text("Cancel", color = palette.textSecondary)
                    }
                }
            } else {
                CrabbyPrimaryPill(
                    text = if (state.authLoading) "Requesting Code..." else "Generate Code & Open Roblox",
                    icon = Icons.Rounded.QrCode2,
                    onClick = { if (!state.authLoading) viewModel.generateQuickSignInCode(context) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Direct .ROBLOSECURITY Cookie Sign-In (Rustudio fallback)
        CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Key, contentDescription = null, tint = palette.accentSoft, modifier = Modifier.size(16.dp))
                Text("Sign In with .ROBLOSECURITY Cookie", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "If Roblox blocks Quick Sign-In with a captcha, paste your .ROBLOSECURITY cookie here to unlock official Roblox Studio .rbxl template downloads.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = cookieInput,
                onValueChange = { cookieInput = it },
                label = { Text(".ROBLOSECURITY cookie") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            CrabbyPrimaryPill(
                text = "Sign In with Cookie",
                icon = Icons.Rounded.Login,
                onClick = {
                    if (cookieInput.isNotBlank() && !state.authLoading) {
                        viewModel.signInWithRobloxCookie(cookieInput)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Official Roblox OAuth 2.0 PKCE
        CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Official Roblox OAuth 2.0 (PKCE)", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Spacer(Modifier.height(4.dp))
            Text(
                "Redirects securely to apis.roblox.com using S256 PKCE. Configure your OAuth Client ID in Settings → Account.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
            Spacer(Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = palette.surfaceGlassStrong,
                border = BorderStroke(1.dp, palette.borderSubtle),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.startRobloxOAuth(context) }
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Login, contentDescription = null, tint = palette.accentSoft, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Continue with Roblox OAuth", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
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
    }
}
