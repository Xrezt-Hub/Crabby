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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
 * Sleek, iconic 2D cel-shaded purple Crabby mascot:
 * smooth rounded dome silhouette, chunky stylized claws, crisp minimal vertical oval eyes,
 * and subtle floating/waving animation (no spindly legs).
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
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bob"
    )
    val waveAngle by infinite.animateFloat(
        initialValue = -10f,
        targetValue = 16f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wave"
    )

    val dy = if (animate) bobOffset else 0f
    val rightClawRotation = when {
        !animate -> 0f
        mood == CrabbyMood.WAVING || mood == CrabbyMood.CELEBRATING -> waveAngle
        else -> bobOffset * 1.3f
    }
    val leftClawRotation = if (animate && mood == CrabbyMood.CELEBRATING) -waveAngle else -bobOffset * 1.1f

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val cy = h * 0.58f + dy

        val shellBrush = Brush.linearGradient(
            colors = listOf(Color(0xFFE2CEFF), Color(0xFFA774FF), Color(0xFF6B38D6)),
            start = Offset(cx - w * 0.15f, cy - h * 0.30f),
            end = Offset(cx + w * 0.15f, cy + h * 0.28f)
        )
        val clawBrush = Brush.linearGradient(
            colors = listOf(Color(0xFFD8C0FF), Color(0xFF9B63F5), Color(0xFF6935CE)),
            start = Offset(0f, cy - h * 0.35f),
            end = Offset(0f, cy + h * 0.12f)
        )

        // Subtle purple glow shadow underneath
        drawOval(
            color = Color(0x406B38D6),
            topLeft = Offset(cx - w * 0.34f, h * 0.83f),
            size = Size(w * 0.68f, h * 0.12f)
        )

        // Left Chunky Stylized Claw (2D sleek mitten-pincer)
        rotate(degrees = leftClawRotation, pivot = Offset(cx - w * 0.28f, cy + h * 0.02f)) {
            val leftClaw = Path().apply {
                moveTo(cx - w * 0.24f, cy + h * 0.08f)
                cubicTo(cx - w * 0.44f, cy + h * 0.02f, cx - w * 0.48f, cy - h * 0.18f, cx - w * 0.37f, cy - h * 0.27f)
                cubicTo(cx - w * 0.30f, cy - h * 0.32f, cx - w * 0.22f, cy - h * 0.24f, cx - w * 0.26f, cy - h * 0.15f)
                cubicTo(cx - w * 0.22f, cy - h * 0.13f, cx - w * 0.19f, cy - h * 0.20f, cx - w * 0.18f, cy - h * 0.14f)
                cubicTo(cx - w * 0.16f, cy - h * 0.03f, cx - w * 0.19f, cy + h * 0.06f, cx - w * 0.24f, cy + h * 0.08f)
                close()
            }
            drawPath(path = leftClaw, brush = clawBrush)
        }

        // Right Chunky Stylized Claw
        rotate(degrees = rightClawRotation, pivot = Offset(cx + w * 0.28f, cy + h * 0.02f)) {
            val rightClaw = Path().apply {
                moveTo(cx + w * 0.24f, cy + h * 0.08f)
                cubicTo(cx + w * 0.44f, cy + h * 0.02f, cx + w * 0.48f, cy - h * 0.18f, cx + w * 0.37f, cy - h * 0.27f)
                cubicTo(cx + w * 0.30f, cy - h * 0.32f, cx + w * 0.22f, cy - h * 0.24f, cx + w * 0.26f, cy - h * 0.15f)
                cubicTo(cx + w * 0.22f, cy - h * 0.13f, cx + w * 0.19f, cy - h * 0.20f, cx + w * 0.18f, cy - h * 0.14f)
                cubicTo(cx + w * 0.16f, cy - h * 0.03f, cx + w * 0.19f, cy + h * 0.06f, cx + w * 0.24f, cy + h * 0.08f)
                close()
            }
            drawPath(path = rightClaw, brush = clawBrush)
        }

        // Main Sleek 2D Rounded Dome Body
        val bodyW = w * 0.64f
        val bodyH = h * 0.48f
        drawRoundRect(
            brush = shellBrush,
            topLeft = Offset(cx - bodyW / 2f, cy - bodyH / 2f),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(bodyW * 0.48f, bodyH * 0.52f)
        )

        // Crisp 2D Rim Highlight along top edge
        drawOval(
            color = Color(0x45FFFFFF),
            topLeft = Offset(cx - bodyW * 0.30f, cy - bodyH * 0.42f),
            size = Size(bodyW * 0.56f, bodyH * 0.14f)
        )

        // Crisp Minimal Vertical Oval Eyes (iconic 2D look)
        val eyeW = w * 0.105f
        val eyeH = when (mood) {
            CrabbyMood.THINKING -> h * 0.12f
            CrabbyMood.SAD -> h * 0.11f
            else -> h * 0.155f
        }
        val eyeY = cy - eyeH * 0.36f
        val eyeColor = Color(0xFF130A24)

        drawOval(
            color = eyeColor,
            topLeft = Offset(cx - w * 0.155f - eyeW / 2f, eyeY),
            size = Size(eyeW, eyeH)
        )
        drawOval(
            color = eyeColor,
            topLeft = Offset(cx + w * 0.155f - eyeW / 2f, eyeY),
            size = Size(eyeW, eyeH)
        )

        // Optional sleek cyan visor line in CODING mood
        if (mood == CrabbyMood.CODING) {
            drawRoundRect(
                color = Color(0x448BE9FD),
                topLeft = Offset(cx - w * 0.24f, eyeY - h * 0.02f),
                size = Size(w * 0.48f, eyeH + h * 0.04f),
                cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                style = Stroke(width = w * 0.024f, cap = StrokeCap.Round)
            )
        }

        // Little celebratory sparkle above Crabby when WAVING / CELEBRATING
        if (mood == CrabbyMood.WAVING || mood == CrabbyMood.CELEBRATING) {
            val sx = cx + w * 0.32f
            val sy = cy - h * 0.40f
            val r = w * 0.055f
            val star = Path().apply {
                moveTo(sx, sy - r)
                quadraticTo(sx, sy, sx + r, sy)
                quadraticTo(sx, sy, sx, sy + r)
                quadraticTo(sx, sy, sx - r, sy)
                quadraticTo(sx, sy, sx, sy - r)
                close()
            }
            drawPath(path = star, color = Color(0xFFD6BEFF))
        }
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
