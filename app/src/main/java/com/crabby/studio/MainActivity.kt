package com.crabby.studio

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crabby.studio.ui.components.CrabbyFloatingNavBar
import com.crabby.studio.ui.components.CrabbyGlassCard
import com.crabby.studio.ui.components.CrabbyMascot
import com.crabby.studio.ui.components.CrabbyMood
import com.crabby.studio.ui.components.CrabbyPrimaryPill
import com.crabby.studio.ui.components.MainTab
import com.crabby.studio.ui.screens.AiAssistantScreen
import com.crabby.studio.ui.screens.AuthScreen
import com.crabby.studio.ui.screens.HomeScreen
import com.crabby.studio.ui.screens.LearnScreen
import com.crabby.studio.ui.screens.MarketplaceScreen
import com.crabby.studio.ui.screens.McpConnectorsScreen
import com.crabby.studio.ui.screens.CrabbyForgeScreen
import com.crabby.studio.ui.screens.RobloxPublishScreen
import com.crabby.studio.ui.screens.SettingsScreen
import com.crabby.studio.ui.screens.StudioScreen
import com.crabby.studio.ui.theme.CrabbyTheme
import com.crabby.studio.ui.theme.LocalCrabbyPalette
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val viewModel: CrabbyViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        intent?.data?.let { viewModel.handleOAuthDeepLink(it) }

        setContent {
            val state by viewModel.uiState.collectAsState()
            CrabbyTheme(
                themePreset = state.settings.themePreset,
                accentPreset = state.settings.accentPreset
            ) {
                CrabbyAppRoot(state = state, viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.data?.let { viewModel.handleOAuthDeepLink(it) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CrabbyAppRoot(state: CrabbyUiState, viewModel: CrabbyViewModel) {
    val palette = LocalCrabbyPalette.current

    LaunchedEffect(state.showSplash) {
        if (state.showSplash) {
            delay(1100)
            viewModel.dismissSplash()
        }
    }

    LaunchedEffect(state.statusBanner) {
        if (state.statusBanner != null) {
            delay(2800)
            viewModel.clearBanner()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(palette.bgDeep, palette.bgElevated, palette.bgDeep)
                )
            )
            .safeDrawingPadding()
    ) {
        when {
            state.showSplash -> {
                SplashView()
            }
            !state.settings.hasCompletedOnboarding -> {
                OnboardingView(
                    onStartLocal = {
                        viewModel.signInLocalGuest("Crabby Builder")
                        viewModel.completeOnboarding()
                    },
                    onOpenRobloxAuth = {
                        viewModel.completeOnboarding()
                        viewModel.openAuth(true)
                    }
                )
            }
            state.showForgeScreen -> {
                CrabbyForgeScreen(
                    state = state,
                    viewModel = viewModel,
                    onBack = { viewModel.openForgeScreen(false) }
                )
            }
            state.showPublishScreen -> {
                RobloxPublishScreen(
                    state = state,
                    viewModel = viewModel,
                    onBack = { viewModel.openPublishScreen(false) }
                )
            }
            state.showMcpScreen -> {
                McpConnectorsScreen(
                    state = state,
                    viewModel = viewModel,
                    onBack = { viewModel.openMcpConnectors(false) }
                )
            }
            state.showAuthScreen -> {
                AuthScreen(
                    state = state,
                    viewModel = viewModel,
                    onBack = { viewModel.openAuth(false) }
                )
            }
            state.showSettings -> {
                SettingsScreen(
                    state = state,
                    viewModel = viewModel,
                    onBack = { viewModel.openSettings(false) }
                )
            }
            else -> {
                when (state.currentTab) {
                    MainTab.HOME -> HomeScreen(state = state, viewModel = viewModel)
                    MainTab.STUDIO -> StudioScreen(state = state, viewModel = viewModel)
                    MainTab.CHAT -> AiAssistantScreen(state = state, viewModel = viewModel)
                    MainTab.MARKETPLACE -> MarketplaceScreen(viewModel = viewModel)
                    MainTab.LEARN -> LearnScreen(state = state, viewModel = viewModel)
                }

                val inActiveStudio = state.currentTab == MainTab.STUDIO && state.activeProject != null
                if (!inActiveStudio) {
                    CrabbyFloatingNavBar(
                        currentTab = state.currentTab,
                        hapticsEnabled = state.settings.hapticFeedback,
                        onSelectTab = { viewModel.selectTab(it) },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }

        // Floating Status Banner
        AnimatedVisibility(
            visible = state.statusBanner != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 14.dp, end = 16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.accentGlow.copy(alpha = 0.94f),
                shadowElevation = 10.dp
            ) {
                Text(
                    text = state.statusBanner.orEmpty(),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }
    }

    if (state.showNotifications) {
        ModalBottomSheet(onDismissRequest = { viewModel.openNotifications(false) }, containerColor = palette.bgElevated) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Notifications", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                    Row {
                        TextButton(onClick = { viewModel.markAllNotificationsRead() }) { Text("Mark read") }
                        TextButton(onClick = { viewModel.clearNotifications() }) { Text("Clear") }
                    }
                }
                if (state.notifications.isEmpty()) {
                    Text("You're all caught up! 🦀", color = palette.textSecondary, modifier = Modifier.padding(vertical = 12.dp))
                } else {
                    state.notifications.forEach { n ->
                        CrabbyGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(n.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Spacer(Modifier.height(3.dp))
                            Text(n.body, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                        }
                    }
                }
                Spacer(Modifier.height(22.dp))
            }
        }
    }
}

@Composable
private fun SplashView() {
    val palette = LocalCrabbyPalette.current
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CrabbyMascot(size = 128.dp, mood = CrabbyMood.WAVING)
            Spacer(Modifier.height(16.dp))
            Text(
                text = "CRABBY",
                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 3.sp),
                color = palette.textPrimary
            )
            Spacer(Modifier.height(4.dp))
            Text("Mobile Roblox Studio", color = palette.accentSoft, fontSize = 13.sp)
        }
    }
}

@Composable
private fun OnboardingView(
    onStartLocal: () -> Unit,
    onOpenRobloxAuth: () -> Unit
) {
    val palette = LocalCrabbyPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(16.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CrabbyMascot(size = 132.dp, mood = CrabbyMood.CELEBRATING)
            Spacer(Modifier.height(18.dp))
            Text(
                text = "Meet Crabby 🦀",
                style = MaterialTheme.typography.headlineLarge,
                color = palette.textPrimary
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Build 3D Roblox worlds, write highlighted Luau scripts, publish straight to Roblox Open Cloud, and connect Claude, Gemini & ChatGPT via MCP.",
                style = MaterialTheme.typography.bodyLarge,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            CrabbyPrimaryPill(
                text = "Start Building Now",
                onClick = onStartLocal,
                modifier = Modifier.fillMaxWidth()
            )
            TextButton(onClick = onOpenRobloxAuth, modifier = Modifier.fillMaxWidth()) {
                Text("Sign in with Official Roblox OAuth / Quick Code", color = palette.accentSoft)
            }
        }
    }
}
