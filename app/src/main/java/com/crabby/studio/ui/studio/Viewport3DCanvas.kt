package com.crabby.studio.ui.studio

import android.opengl.GLSurfaceView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowUp
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.crabby.studio.data.model.SceneClassName
import com.crabby.studio.data.model.SceneObject
import com.crabby.studio.data.model.TerrainCell
import com.crabby.studio.data.model.Vec3
import com.crabby.studio.ui.theme.LocalCrabbyPalette
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt

enum class TransformTool(val label: String) {
    SELECT("Orbit"),
    MOVE("Move"),
    ROTATE("Rotate"),
    SCALE("Scale")
}

enum class AxisLock(val label: String) {
    FREE("Free"),
    X("X"),
    Y("Y"),
    Z("Z")
}

enum class ViewportSkyMode(val label: String) {
    ROBLOX_DAY("Roblox Day"),
    SUNSET("Sunset"),
    DARK_STUDIO("Dark")
}

@Composable
fun Viewport3DCanvas(
    objects: List<SceneObject>,
    terrain: List<TerrainCell>,
    selectedObjectId: String?,
    activeTool: TransformTool,
    axisLock: AxisLock,
    snapGrid: Float,
    onSelectObject: (String?) -> Unit,
    onUpdateObject: (SceneObject) -> Unit,
    modifier: Modifier = Modifier,
    isPlayMode: Boolean = false,
    initialSkyMode: ViewportSkyMode = ViewportSkyMode.ROBLOX_DAY
) {
    val palette = LocalCrabbyPalette.current
    val renderer = remember { RobloxGLRenderer() }

    var skyMode by remember { mutableStateOf(initialSkyMode) }
    var camYaw by remember { mutableFloatStateOf(0.62f) }
    var camPitch by remember { mutableFloatStateOf(0.36f) }
    var camDist by remember { mutableFloatStateOf(24f) }
    var targetX by remember { mutableFloatStateOf(0f) }
    var targetY by remember { mutableFloatStateOf(1.2f) }
    var targetZ by remember { mutableFloatStateOf(0f) }

    // In-Game Playtest R6 Avatar State
    val spawnObj = remember(objects) { objects.firstOrNull { it.className == SceneClassName.SpawnLocation } }
    var playerX by remember(isPlayMode) { mutableFloatStateOf(spawnObj?.position?.x ?: 0f) }
    var playerY by remember(isPlayMode) { mutableFloatStateOf((spawnObj?.let { it.position.y + it.size.y / 2f } ?: 0.5f)) }
    var playerZ by remember(isPlayMode) { mutableFloatStateOf(spawnObj?.position?.z ?: 0f) }
    var playerVy by remember(isPlayMode) { mutableFloatStateOf(0f) }
    var playerFacingYaw by remember(isPlayMode) { mutableFloatStateOf(0f) }
    var walkTick by remember { mutableIntStateOf(0) }

    // Smooth gravity & ground landing loop while in Play Mode
    LaunchedEffect(isPlayMode) {
        if (isPlayMode) {
            camDist = 16f
            camPitch = 0.28f
            while (true) {
                delay(24)
                if (playerVy != 0f || playerY > 0.05f) {
                    playerVy -= 0.36f
                    val nextY = playerY + playerVy
                    var floorY = 0f
                    objects.filter { it.visible && !it.className.isContainer && it.canCollide }.forEach { obj ->
                        val halfX = obj.size.x / 2f + 0.6f
                        val halfZ = obj.size.z / 2f + 0.6f
                        if (abs(playerX - obj.position.x) <= halfX && abs(playerZ - obj.position.z) <= halfZ) {
                            val top = obj.position.y + obj.size.y / 2f
                            if (top <= playerY + 1.2f && top > floorY) floorY = top
                        }
                    }
                    if (nextY <= floorY) {
                        playerY = floorY
                        playerVy = 0f
                    } else {
                        playerY = nextY
                    }
                }
            }
        }
    }

    fun movePlayer(forwardAmt: Float, rightAmt: Float) {
        val fwdX = -sin(camYaw)
        val fwdZ = -cos(camYaw)
        val rgtX = cos(camYaw)
        val rgtZ = -sin(camYaw)
        val step = 1.6f
        val dx = (fwdX * forwardAmt + rgtX * rightAmt) * step
        val dz = (fwdZ * forwardAmt + rgtZ * rightAmt) * step
        playerX = (playerX + dx).coerceIn(-160f, 160f)
        playerZ = (playerZ + dz).coerceIn(-160f, 160f)
        playerFacingYaw = atan2(dx, dz)
        walkTick++

        var floorY = 0f
        objects.filter { it.visible && !it.className.isContainer && it.canCollide }.forEach { obj ->
            val halfX = obj.size.x / 2f + 0.6f
            val halfZ = obj.size.z / 2f + 0.6f
            if (abs(playerX - obj.position.x) <= halfX && abs(playerZ - obj.position.z) <= halfZ) {
                val top = obj.position.y + obj.size.y / 2f
                if (top <= playerY + 1.6f && top > floorY) floorY = top
            }
        }
        if (playerY < floorY) playerY = floorY
        else if (playerY > floorY && playerVy == 0f) playerVy = -0.1f
    }

    // Push latest Compose state to the OpenGL ES 2.0 renderer thread atomically
    renderer.updateState(
        GLSceneState(
            objects = objects,
            terrain = terrain,
            selectedObjectId = selectedObjectId,
            skyMode = skyMode,
            camYaw = camYaw,
            camPitch = camPitch,
            camDist = camDist,
            targetX = targetX,
            targetY = targetY,
            targetZ = targetZ,
            isPlayMode = isPlayMode,
            playerX = playerX,
            playerY = playerY,
            playerZ = playerZ,
            playerFacingYaw = playerFacingYaw,
            walkTick = walkTick
        )
    )

    val selectedObj = objects.firstOrNull { it.id == selectedObjectId }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF8EC5EC))
            .pointerInput(selectedObj, activeTool, axisLock, snapGrid, isPlayMode) {
                detectTransformGestures { _, pan, zoom, _ ->
                    if (zoom != 1f) {
                        camDist = (camDist / zoom).coerceIn(6f, 130f)
                    }
                    if (!isPlayMode && selectedObj != null && activeTool != TransformTool.SELECT && !selectedObj.className.isContainer) {
                        val sens = 0.042f * (camDist / 26f)
                        when (activeTool) {
                            TransformTool.MOVE -> {
                                val rightX = cos(camYaw)
                                val rightZ = -sin(camYaw)
                                val dx = when (axisLock) {
                                    AxisLock.X -> pan.x * sens
                                    AxisLock.Y, AxisLock.Z -> 0f
                                    AxisLock.FREE -> pan.x * sens * rightX
                                }
                                val dy = when (axisLock) {
                                    AxisLock.Y -> -pan.y * sens
                                    AxisLock.FREE -> -pan.y * sens * 0.6f
                                    else -> 0f
                                }
                                val dz = when (axisLock) {
                                    AxisLock.Z -> pan.y * sens
                                    AxisLock.FREE -> pan.x * sens * rightZ
                                    else -> 0f
                                }
                                val nx = snapValue(selectedObj.position.x + dx, snapGrid)
                                val ny = snapValue(selectedObj.position.y + dy, snapGrid)
                                val nz = snapValue(selectedObj.position.z + dz, snapGrid)
                                onUpdateObject(selectedObj.copy(position = Vec3(nx, ny, nz)))
                            }
                            TransformTool.ROTATE -> {
                                val deg = pan.x * 0.5f
                                val nr = when (axisLock) {
                                    AxisLock.X -> selectedObj.rotation.copy(x = (selectedObj.rotation.x + deg) % 360f)
                                    AxisLock.Z -> selectedObj.rotation.copy(z = (selectedObj.rotation.z + deg) % 360f)
                                    else -> selectedObj.rotation.copy(y = (selectedObj.rotation.y + deg) % 360f)
                                }
                                onUpdateObject(selectedObj.copy(rotation = nr))
                            }
                            TransformTool.SCALE -> {
                                val delta = pan.x * 0.03f
                                val ns = when (axisLock) {
                                    AxisLock.X -> selectedObj.size.copy(x = (selectedObj.size.x + delta).coerceIn(0.5f, 400f))
                                    AxisLock.Y -> selectedObj.size.copy(y = (selectedObj.size.y - pan.y * 0.03f).coerceIn(0.5f, 400f))
                                    AxisLock.Z -> selectedObj.size.copy(z = (selectedObj.size.z + delta).coerceIn(0.5f, 400f))
                                    AxisLock.FREE -> Vec3(
                                        (selectedObj.size.x + delta).coerceIn(0.5f, 400f),
                                        (selectedObj.size.y + delta).coerceIn(0.5f, 400f),
                                        (selectedObj.size.z + delta).coerceIn(0.5f, 400f)
                                    )
                                }
                                onUpdateObject(selectedObj.copy(size = ns))
                            }
                            TransformTool.SELECT -> Unit
                        }
                    } else {
                        camYaw -= pan.x * 0.008f
                        camPitch = (camPitch + pan.y * 0.007f).coerceIn(0.06f, 1.44f)
                    }
                }
            }
            .pointerInput(objects, isPlayMode) {
                detectTapGestures { tapOffset ->
                    if (!isPlayMode) {
                        val picked = renderer.pickObject(tapOffset.x, tapOffset.y)
                        onSelectObject(picked)
                    }
                }
            }
    ) {
        // Hardware-Accelerated OpenGL ES 2.0 Roblox 3D Viewport
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                GLSurfaceView(ctx).apply {
                    setEGLContextClientVersion(2)
                    setEGLConfigChooser(8, 8, 8, 8, 16, 0)
                    preserveEGLContextOnPause = true
                    setRenderer(renderer)
                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                }
            }
        )

        // Top-left Studio / Playtest Status Pill
        Surface(
            color = palette.bgDeep.copy(alpha = 0.74f),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, if (isPlayMode) Color(0xFF00E676) else palette.borderSubtle),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        isPlayMode -> "IN-GAME PLAYTEST • Drag to orbit"
                        selectedObj != null -> "${selectedObj.name} (${selectedObj.className.displayName})"
                        else -> "Workspace • ${objects.size} objects"
                    },
                    color = if (isPlayMode) Color(0xFF69F0AE) else Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Top-right Roblox Studio ViewCube + Sky & Zoom Controls
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = palette.bgDeep.copy(alpha = 0.74f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, palette.borderSubtle),
                    modifier = Modifier.clickable {
                        skyMode = when (skyMode) {
                            ViewportSkyMode.ROBLOX_DAY -> ViewportSkyMode.SUNSET
                            ViewportSkyMode.SUNSET -> ViewportSkyMode.DARK_STUDIO
                            ViewportSkyMode.DARK_STUDIO -> ViewportSkyMode.ROBLOX_DAY
                        }
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (skyMode == ViewportSkyMode.DARK_STUDIO) Icons.Rounded.DarkMode else Icons.Rounded.WbSunny,
                            contentDescription = "Sky",
                            tint = if (skyMode == ViewportSkyMode.DARK_STUDIO) palette.accentSoft else Color(0xFFFFD54F),
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(skyMode.label, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Surface(color = palette.bgDeep.copy(alpha = 0.74f), shape = CircleShape) {
                    IconButton(onClick = { camDist = (camDist - 5f).coerceIn(6f, 130f) }, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Rounded.Add, contentDescription = "Zoom in", tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                }
                Surface(color = palette.bgDeep.copy(alpha = 0.74f), shape = CircleShape) {
                    IconButton(onClick = { camDist = (camDist + 5f).coerceIn(6f, 130f) }, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Zoom out", tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                }
            }

            // Authentic Roblox Studio 3D ViewCube (tap to reset camera angle)
            RobloxViewCube(
                camYaw = camYaw,
                camPitch = camPitch,
                onResetClick = {
                    camYaw = 0.62f; camPitch = 0.36f; camDist = if (isPlayMode) 16f else 24f
                    targetX = 0f; targetY = 1.2f; targetZ = 0f
                },
                modifier = Modifier.size(62.dp)
            )
        }

        // In-Game Roblox Mobile Controls (D-Pad + Jump) during Play Mode
        if (isPlayMode) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PlayControlBtn(Icons.Rounded.ArrowUpward, "Forward") { movePlayer(1f, 0f) }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PlayControlBtn(Icons.Rounded.ChevronLeft, "Left") { movePlayer(0f, -1f) }
                    PlayControlBtn(Icons.Rounded.ChevronRight, "Right") { movePlayer(0f, 1f) }
                }
                PlayControlBtn(Icons.Rounded.ArrowDownward, "Back") { movePlayer(-1f, 0f) }
            }

            Surface(
                shape = CircleShape,
                color = Color(0xFF00E676).copy(alpha = 0.88f),
                border = BorderStroke(2.dp, Color.White),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(14.dp)
                    .size(54.dp)
                    .clickable {
                        if (playerVy == 0f) playerVy = 2.3f
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.KeyboardDoubleArrowUp, contentDescription = "Jump", tint = Color(0xFF0A1410), modifier = Modifier.size(26.dp))
                }
            }
        }
    }
}

/**
 * Interactive Roblox Studio-style 3D ViewCube with Front/Back/Left/Right/Top/Bottom faces
 * and X/Y/Z axis triad that rotates live with the viewport camera.
 */
@Composable
private fun RobloxViewCube(
    camYaw: Float,
    camPitch: Float,
    onResetClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val textPaint = remember {
        android.graphics.Paint().apply {
            color = android.graphics.Color.rgb(52, 58, 68)
            textAlign = android.graphics.Paint.Align.CENTER
            isAntiAlias = true
            isFakeBoldText = true
            textSize = 18f
        }
    }

    Canvas(modifier = modifier.clickable(onClick = onResetClick)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val scale = size.minDimension * 0.27f

        val cosY = cos(-camYaw)
        val sinY = sin(-camYaw)
        val cosP = cos(camPitch)
        val sinP = sin(camPitch)

        fun rot(x: Float, y: Float, z: Float): Triple<Float, Float, Float> {
            val x1 = x * cosY - z * sinY
            val z1 = x * sinY + z * cosY
            val y2 = y * cosP - z1 * sinP
            val z2 = y * sinP + z1 * cosP
            return Triple(x1, y2, z2)
        }

        fun proj(p: Triple<Float, Float, Float>): Offset =
            Offset(cx + p.first * scale, cy - p.second * scale)

        // Draw RGB Axis Triad anchored at (-1, -1, -1)
        val o = proj(rot(-1.15f, -1.15f, -1.15f))
        val ax = proj(rot(0.4f, -1.15f, -1.15f))
        val ay = proj(rot(-1.15f, 0.4f, -1.15f))
        val az = proj(rot(-1.15f, -1.15f, 0.4f))
        drawLine(Color(0xFFFF4D4D), o, ax, strokeWidth = 2.5f)
        drawLine(Color(0xFF4CAF50), o, ay, strokeWidth = 2.5f)
        drawLine(Color(0xFF448AFF), o, az, strokeWidth = 2.5f)

        val verts = listOf(
            rot(-1f, -1f, -1f), rot(1f, -1f, -1f), rot(1f, -1f, 1f), rot(-1f, -1f, 1f),
            rot(-1f, 1f, -1f), rot(1f, 1f, -1f), rot(1f, 1f, 1f), rot(-1f, 1f, 1f)
        )
        data class CubeFace(val idx: List<Int>, val label: String, val shade: Float)
        val faces = listOf(
            CubeFace(listOf(4, 5, 6, 7), "Top", 0.96f),
            CubeFace(listOf(0, 3, 2, 1), "Bot", 0.72f),
            CubeFace(listOf(3, 7, 6, 2), "Front", 0.88f),
            CubeFace(listOf(0, 1, 5, 4), "Back", 0.80f),
            CubeFace(listOf(0, 4, 7, 3), "Left", 0.84f),
            CubeFace(listOf(1, 2, 6, 5), "Right", 0.86f)
        )

        faces.map { f ->
            val zAvg = f.idx.map { verts[it].third }.average().toFloat()
            f to zAvg
        }.sortedBy { it.second }.forEach { (face, zAvg) ->
            if (zAvg > -0.15f) {
                val pts = face.idx.map { proj(verts[it]) }
                val path = Path().apply {
                    moveTo(pts[0].x, pts[0].y)
                    for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
                    close()
                }
                val c = (232 * face.shade).toInt().coerceIn(0, 255)
                drawPath(path, Color(c, c + 4, (c + 8).coerceAtMost(255), 235))
                drawPath(path, Color(0xFF7B8794), style = Stroke(width = 1.6f))
                val fx = pts.map { it.x }.average().toFloat()
                val fy = pts.map { it.y }.average().toFloat() + 6f
                drawContext.canvas.nativeCanvas.drawText(face.label, fx, fy, textPaint)
            }
        }
    }
}

@Composable
private fun PlayControlBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = Color(0xAA120D22),
        border = BorderStroke(1.dp, Color(0x66FFFFFF)),
        modifier = Modifier
            .size(38.dp)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(20.dp))
        }
    }
}

private fun snapValue(value: Float, step: Float): Float {
    if (step <= 0f) return value
    return round(value / step) * step
}
