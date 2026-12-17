package com.crabby.studio.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crabby.studio.ui.theme.LocalCrabbyPalette

enum class CrabbyMood {
    HAPPY,
    WAVING,
    THINKING,
    CODING,
    SAD,
    CELEBRATING
}

/**
 * Original 3D-shaded purple Crabby mascot drawn with smooth radial lighting,
 * expressive glossy eyes, rounded claws, and subtle idle motion.
 */
@Composable
fun CrabbyMascot(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    mood: CrabbyMood = CrabbyMood.HAPPY,
    animate: Boolean = true
) {
    val infinite = rememberInfiniteTransition(label = "crabby_idle")
    val bobOffset by infinite.animateFloat(
        initialValue = -2.2f,
        targetValue = 2.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bob"
    )
    val waveAngle by infinite.animateFloat(
        initialValue = -10f,
        targetValue = 16f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wave"
    )

    val dy = if (animate) bobOffset else 0f
    val rightClawRotation = when {
        !animate -> 0f
        mood == CrabbyMood.WAVING || mood == CrabbyMood.CELEBRATING -> waveAngle
        else -> bobOffset * 1.4f
    }
    val leftClawRotation = if (animate && mood == CrabbyMood.CELEBRATING) -waveAngle else -bobOffset * 1.2f

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val cy = h * 0.56f + dy

        // Soft ambient drop shadow
        drawOval(
            color = Color(0x45000000),
            topLeft = Offset(cx - w * 0.30f, h * 0.84f),
            size = Size(w * 0.60f, h * 0.11f)
        )

        // Little rounded legs
        val legColor = Color(0xFF7B44D6)
        val legStroke = w * 0.065f
        listOf(-1f, 1f).forEach { dir ->
            drawLine(
                color = legColor,
                start = Offset(cx + dir * w * 0.22f, cy + h * 0.12f),
                end = Offset(cx + dir * w * 0.34f, cy + h * 0.24f),
                strokeWidth = legStroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFF8C56E8),
                start = Offset(cx + dir * w * 0.15f, cy + h * 0.16f),
                end = Offset(cx + dir * w * 0.24f, cy + h * 0.28f),
                strokeWidth = legStroke * 0.92f,
                cap = StrokeCap.Round
            )
        }

        // Left Claw
        rotate(degrees = leftClawRotation, pivot = Offset(cx - w * 0.26f, cy - h * 0.02f)) {
            drawLine(
                color = Color(0xFF8A4EE3),
                start = Offset(cx - w * 0.24f, cy + h * 0.02f),
                end = Offset(cx - w * 0.35f, cy - h * 0.14f),
                strokeWidth = w * 0.08f,
                cap = StrokeCap.Round
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFD5B9FF), Color(0xFF9B63F5), Color(0xFF6B34C2)),
                    center = Offset(cx - w * 0.38f, cy - h * 0.23f),
                    radius = w * 0.14f
                ),
                radius = w * 0.11f,
                center = Offset(cx - w * 0.36f, cy - h * 0.21f)
            )
            // Small pincer notch
            drawCircle(
                color = Color(0xFF160E26),
                radius = w * 0.036f,
                center = Offset(cx - w * 0.33f, cy - h * 0.29f)
            )
        }

        // Right Claw
        rotate(degrees = rightClawRotation, pivot = Offset(cx + w * 0.26f, cy - h * 0.02f)) {
            drawLine(
                color = Color(0xFF8A4EE3),
                start = Offset(cx + w * 0.24f, cy + h * 0.02f),
                end = Offset(cx + w * 0.35f, cy - h * 0.14f),
                strokeWidth = w * 0.08f,
                cap = StrokeCap.Round
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFD5B9FF), Color(0xFF9B63F5), Color(0xFF6B34C2)),
                    center = Offset(cx + w * 0.34f, cy - h * 0.23f),
                    radius = w * 0.14f
                ),
                radius = w * 0.11f,
                center = Offset(cx + w * 0.36f, cy - h * 0.21f)
            )
            drawCircle(
                color = Color(0xFF160E26),
                radius = w * 0.036f,
                center = Offset(cx + w * 0.33f, cy - h * 0.29f)
            )
        }

        // Main 3D Rounded Shell
        val shellW = w * 0.62f
        val shellH = h * 0.44f
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFDDC5FF), Color(0xFFA06AF7), Color(0xFF6330B8)),
                center = Offset(cx - shellW * 0.16f, cy - shellH * 0.24f),
                radius = shellW * 0.72f
            ),
            topLeft = Offset(cx - shellW / 2f, cy - shellH / 2f),
            size = Size(shellW, shellH)
        )

        // Glossy top specular reflection
        drawOval(
            color = Color(0x4DFFFFFF),
            topLeft = Offset(cx - shellW * 0.22f, cy - shellH * 0.38f),
            size = Size(shellW * 0.34f, shellH * 0.15f)
        )

        // Soft cheeks
        drawCircle(
            color = Color(0x44FF88C2),
            radius = w * 0.055f,
            center = Offset(cx - w * 0.18f, cy + h * 0.05f)
        )
        drawCircle(
            color = Color(0x44FF88C2),
            radius = w * 0.055f,
            center = Offset(cx + w * 0.18f, cy + h * 0.05f)
        )

        // Expressive Eyes
        val eyeRadius = w * 0.068f
        val leftEye = Offset(cx - w * 0.125f, cy - h * 0.02f)
        val rightEye = Offset(cx + w * 0.125f, cy - h * 0.02f)

        listOf(leftEye, rightEye).forEach { eye ->
            drawCircle(color = Color(0xFF150D24), radius = eyeRadius, center = eye)
            drawCircle(
                color = Color.White,
                radius = eyeRadius * 0.36f,
                center = Offset(eye.x - eyeRadius * 0.28f, eye.y - eyeRadius * 0.30f)
            )
            drawCircle(
                color = Color(0x99FFFFFF),
                radius = eyeRadius * 0.16f,
                center = Offset(eye.x + eyeRadius * 0.26f, eye.y + eyeRadius * 0.28f)
            )
        }

        // Coding visor accent if in CODING mood
        if (mood == CrabbyMood.CODING) {
            drawRoundRect(
                color = Color(0x337CE8FF),
                topLeft = Offset(cx - w * 0.22f, cy - h * 0.09f),
                size = Size(w * 0.44f, h * 0.14f),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
                style = Stroke(width = w * 0.022f)
            )
        }

        // Mouth expression
        val mouthPath = Path()
        when (mood) {
            CrabbyMood.SAD -> {
                mouthPath.moveTo(cx - w * 0.06f, cy + h * 0.11f)
                mouthPath.quadraticTo(cx, cy + h * 0.05f, cx + w * 0.06f, cy + h * 0.11f)
            }
            CrabbyMood.THINKING -> {
                mouthPath.moveTo(cx - w * 0.045f, cy + h * 0.09f)
                mouthPath.lineTo(cx + w * 0.045f, cy + h * 0.08f)
            }
            else -> {
                mouthPath.moveTo(cx - w * 0.065f, cy + h * 0.075f)
                mouthPath.quadraticTo(cx, cy + h * 0.145f, cx + w * 0.065f, cy + h * 0.075f)
            }
        }
        drawPath(
            path = mouthPath,
            color = Color(0xFF1B0E33),
            style = Stroke(width = w * 0.032f, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun CrabbyGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalCrabbyPalette.current
    val shape = RoundedCornerShape(cornerRadius)
    val baseModifier = modifier
        .shadow(elevation = 10.dp, shape = shape, ambientColor = Color(0x55000000), spotColor = Color(0x44000000))
        .clip(shape)
        .background(
            Brush.linearGradient(
                colors = listOf(
                    palette.surfaceGlassStrong.copy(alpha = 0.88f),
                    palette.surfaceGlass.copy(alpha = 0.78f)
                )
            )
        )
        .border(BorderStroke(1.dp, palette.borderSubtle), shape)
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }

    Column(modifier = baseModifier.padding(16.dp), content = content)
}

@Composable
fun CrabbyPrimaryPill(
    text: String,
    icon: ImageVector? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCrabbyPalette.current
    val shape = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    listOf(palette.accentPrimary, palette.accentSoft)
                )
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFF140A29),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text,
            color = Color(0xFF140A29),
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        )
    }
}

enum class MainTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    STUDIO("Studio", Icons.Rounded.ViewInAr),
    CHAT("Chat", Icons.Rounded.AutoAwesome),
    MARKETPLACE("Market", Icons.Rounded.Storefront),
    LEARN("Learn", Icons.Rounded.School)
}

@Composable
fun CrabbyFloatingNavBar(
    currentTab: MainTab,
    hapticsEnabled: Boolean,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCrabbyPalette.current
    val haptic = LocalHapticFeedback.current
    val dockShape = RoundedCornerShape(30.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = dockShape,
            color = palette.bgElevated.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, palette.borderSubtle),
            shadowElevation = 18.dp
        ) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MainTab.entries.forEach { tab ->
                    val selected = tab == currentTab
                    val bgColor by animateColorAsState(
                        targetValue = if (selected) palette.accentPrimary.copy(alpha = 0.24f) else Color.Transparent,
                        animationSpec = tween(220),
                        label = "tab_bg"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) palette.accentSoft else palette.textMuted,
                        animationSpec = tween(220),
                        label = "tab_fg"
                    )
                    val horizontalPad by animateDpAsState(
                        targetValue = if (selected) 14.dp else 10.dp,
                        animationSpec = spring(dampingRatio = 0.78f),
                        label = "tab_pad"
                    )

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(22.dp))
                            .background(bgColor)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                if (hapticsEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onSelectTab(tab)
                            }
                            .padding(horizontal = horizontalPad, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = contentColor,
                            modifier = Modifier.size(20.dp)
                        )
                        if (selected) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = tab.label,
                                color = palette.textPrimary,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                }
            }
        }
    }
}
