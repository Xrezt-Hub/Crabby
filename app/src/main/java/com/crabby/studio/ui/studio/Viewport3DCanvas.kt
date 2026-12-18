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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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

enum class TransformTool(val label: String) {
    SELECT("Select"),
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
    ROBLOX_DAY("Day"),
    SUNSET("Sunset"),
    DARK_STUDIO("Night")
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
    skyMode: ViewportSkyMode = ViewportSkyMode.ROBLOX_DAY
) {
    val renderer = remember { RobloxGLRenderer() }
    val palette = LocalCrabbyPalette.current

    var camYaw by remember { mutableFloatStateOf(0.68f) }
    var camPitch by remember { mutableFloatStateOf(0.34f) }
    var camDist by remember { mutableFloatStateOf(24f) }
    var targetX by remember { mutableFloatStateOf(0f) }
    var targetY by remember { mutableFloatStateOf(1.0f) }
    var targetZ by remember { mutableFloatStateOf(0f) }

    // In-Game Playtest R6 Avatar State
    val spawnObj = remember(objects) { objects.firstOrNull { it.className == SceneClassName.SpawnLocation } }

    // Auto-frame camera onto SpawnLocation or scene/terrain center whenever a new template/project loads
    val sceneKey = remember(objects) { objects.firstOrNull()?.id }
    LaunchedEffect(sceneKey) {
        val focus = objects.firstOrNull { it.className == SceneClassName.SpawnLocation }
            ?: objects.firstOrNull { !it.className.isContainer && !it.name.startsWith("Terrain_") && it.size.x < 180f }
            ?: objects.firstOrNull { !it.className.isContainer }
        if (focus != null) {
            targetX = focus.position.x
            targetY = focus.position.y + focus.size.y * 0.5f + 1.5f
            targetZ = focus.position.z
            camYaw = 0.68f
            camPitch = 0.36f
            camDist = if (focus.name.startsWith("Terrain_")) 48f else 28f
        }
    }
    var playerX by remember(isPlayMode) { mutableFloatStateOf(spawnObj?.position?.x ?: 0f) }
    var playerY by remember(isPlayMode) { mutableFloatStateOf((spawnObj?.let { it.position.y + it.size.y / 2f } ?: 0.5f)) }
    var playerZ by remember(isPlayMode) { mutableFloatStateOf(spawnObj?.position?.z ?: 0f) }
    var playerVy by remember(isPlayMode) { mutableFloatStateOf(0f) }
    var playerFacingYaw by remember(isPlayMode) { mutableFloatStateOf(0f) }
    var walkTick by remember { mutableIntStateOf(0) }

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

    renderer.updateState(
        GLSceneState(
            objects = objects,
            terrain = terrain,
            selectedObjectId = selectedObjectId,
            activeTool = activeTool,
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
            .clip(RoundedCornerShape(6.dp))
            .background(palette.bgDeep)
            .pointerInput(selectedObj, activeTool, axisLock, snapGrid, isPlayMode) {
                detectTransformGestures { _, pan, zoom, _ ->
                    if (zoom != 1f) {
                        camDist = (camDist / zoom).coerceIn(6f, 420f)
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
                        camYaw -= pan.x * 0.0075f
                        camPitch = (camPitch + pan.y * 0.0065f).coerceIn(0.04f, 1.44f)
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
        // Hardware-Accelerated OpenGL ES 2.0 Roblox 3D Engine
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

        // Crisp Roblox Studio / Rustudio 3D ViewCube (top-right, zero text clipping!)
        RobloxViewCube(
            camYaw = camYaw,
            camPitch = camPitch,
            onResetClick = {
                camYaw = 0.68f; camPitch = 0.34f; camDist = if (isPlayMode) 16f else 24f
                targetX = 0f; targetY = 1.0f; targetZ = 0f
            },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .size(64.dp)
        )

        // Subtle Rustudio-style bottom-left viewport micro-HUD
        if (!isPlayMode) {
            Surface(
                color = palette.bgDeep.copy(alpha = 0.72f),
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(0.5.dp, palette.borderSubtle),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
            ) {
                Text(
                    text = if (selectedObj != null) {
                        "${selectedObj.name} (${selectedObj.className.displayName}) • ${activeTool.label}"
                    } else {
                        "Viewport • ${objects.size} objs • Pinch to zoom"
                    },
                    color = palette.textPrimary,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
        } else {
            // In-Game Playtest Banner + Mobile Controls
            Surface(
                color = palette.bgDeep.copy(alpha = 0.82f),
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(1.dp, Color(0xFF2ECC71)),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            ) {
                Text(
                    "PLAYING • Drag to look",
                    color = Color(0xFF2ECC71),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }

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
                color = Color(0xDD2ECC71),
                border = BorderStroke(1.5.dp, Color.White),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(14.dp)
                    .size(50.dp)
                    .clickable {
                        if (playerVy == 0f) playerVy = 2.3f
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.KeyboardDoubleArrowUp, contentDescription = "Jump", tint = Color(0xFF0E1612), modifier = Modifier.size(24.dp))
                }
            }
        }
    }
}

/**
 * Clean Rustudio / Roblox Studio 3D ViewCube with face-normal culling so labels
 * only render on clearly facing polygons (zero text clipping or overflow).
 */
@Composable
private fun RobloxViewCube(
    camYaw: Float,
    camPitch: Float,
    onResetClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val labelPaint = remember {
        android.graphics.Paint().apply {
            color = android.graphics.Color.rgb(38, 42, 50)
            textAlign = android.graphics.Paint.Align.CENTER
            isAntiAlias = true
            isFakeBoldText = true
        }
    }

    Canvas(modifier = modifier.clickable(onClick = onResetClick)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val scale = size.minDimension * 0.25f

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

        // Draw crisp RGB Axis Triad behind the cube
        val o = proj(rot(-1.18f, -1.18f, -1.18f))
        val ax = proj(rot(0.55f, -1.18f, -1.18f))
        val ay = proj(rot(-1.18f, 0.55f, -1.18f))
        val az = proj(rot(-1.18f, -1.18f, 0.55f))
        drawLine(Color(0xFFF06056), o, ax, strokeWidth = 2.6f)
        drawLine(Color(0xFF2ECC71), o, ay, strokeWidth = 2.6f)
        drawLine(Color(0xFF3388FF), o, az, strokeWidth = 2.6f)

        val verts = listOf(
            rot(-1f, -1f, -1f), rot(1f, -1f, -1f), rot(1f, -1f, 1f), rot(-1f, -1f, 1f),
            rot(-1f, 1f, -1f), rot(1f, 1f, -1f), rot(1f, 1f, 1f), rot(-1f, 1f, 1f)
        )
        data class CubeFace(val idx: List<Int>, val normal: Triple<Float, Float, Float>, val label: String, val shade: Float)
        val faces = listOf(
            CubeFace(listOf(4, 5, 6, 7), rot(0f, 1f, 0f), "Top", 0.96f),
            CubeFace(listOf(0, 3, 2, 1), rot(0f, -1f, 0f), "Bot", 0.72f),
            CubeFace(listOf(3, 7, 6, 2), rot(0f, 0f, 1f), "Front", 0.89f),
            CubeFace(listOf(0, 1, 5, 4), rot(0f, 0f, -1f), "Back", 0.80f),
            CubeFace(listOf(0, 4, 7, 3), rot(-1f, 0f, 0f), "Left", 0.84f),
            CubeFace(listOf(1, 2, 6, 5), rot(1f, 0f, 0f), "Right", 0.86f)
        )

        faces.filter { it.normal.third > 0.05f }
            .sortedBy { it.normal.third }
            .forEach { face ->
                val pts = face.idx.map { proj(verts[it]) }
                val path = Path().apply {
                    moveTo(pts[0].x, pts[0].y)
                    for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
                    close()
                }
                val base = (224 * face.shade).toInt().coerceIn(0, 255)
                drawPath(path, Color(base, base + 4, (base + 10).coerceAtMost(255), 242))
                drawPath(path, Color(0xFF5A6270), style = Stroke(width = 1.4f))

                // Only draw label if face is clearly facing the camera (prevents crooked overflow!)
                if (face.normal.third > 0.42f) {
                    val fx = pts.map { it.x }.average().toFloat()
                    val fy = pts.map { it.y }.average().toFloat()
                    val fontSize = (size.minDimension * 0.145f * face.normal.third.coerceIn(0.65f, 1f))
                    labelPaint.textSize = fontSize
                    drawContext.canvas.nativeCanvas.drawText(face.label, fx, fy + fontSize * 0.34f, labelPaint)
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
    val palette = LocalCrabbyPalette.current
    Surface(
        shape = CircleShape,
        color = palette.bgDeep.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, palette.borderSubtle),
        modifier = Modifier
            .size(36.dp)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(19.dp))
        }
    }
}

private fun snapValue(value: Float, step: Float): Float {
    if (step <= 0f) return value
    return round(value / step) * step
}
