package com.crabby.studio.ui.studio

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CenterFocusStrong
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crabby.studio.data.model.PartMaterial
import com.crabby.studio.data.model.SceneClassName
import com.crabby.studio.data.model.SceneObject
import com.crabby.studio.data.model.TerrainCell
import com.crabby.studio.data.model.Vec3
import com.crabby.studio.ui.theme.LocalCrabbyPalette
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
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

private data class Vec3f(val x: Float, val y: Float, val z: Float)

private data class ProjectedFace(
    val objectId: String?,
    val points: List<Offset>,
    val depth: Float,
    val fillColor: Color,
    val strokeColor: Color,
    val isSelected: Boolean,
    val isNeon: Boolean = false,
    val isSpawnTop: Boolean = false
)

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

    var skyMode by remember { mutableStateOf(initialSkyMode) }
    var camYaw by remember { mutableFloatStateOf(0.58f) }
    var camPitch by remember { mutableFloatStateOf(0.38f) }
    var camDist by remember { mutableFloatStateOf(38f) }
    var targetX by remember { mutableFloatStateOf(0f) }
    var targetY by remember { mutableFloatStateOf(2f) }
    var targetZ by remember { mutableFloatStateOf(0f) }

    // In-Game Playtest R6 Avatar State
    val spawnObj = remember(objects) { objects.firstOrNull { it.className == SceneClassName.SpawnLocation } }
    var playerX by remember(isPlayMode) { mutableFloatStateOf(spawnObj?.position?.x ?: 0f) }
    var playerY by remember(isPlayMode) { mutableFloatStateOf((spawnObj?.let { it.position.y + it.size.y / 2f } ?: 0.5f)) }
    var playerZ by remember(isPlayMode) { mutableFloatStateOf(spawnObj?.position?.z ?: 8f) }
    var playerVy by remember(isPlayMode) { mutableFloatStateOf(0f) }
    var playerFacingYaw by remember(isPlayMode) { mutableFloatStateOf(0f) }
    var walkTick by remember { mutableIntStateOf(0) }

    // Smooth gravity & ground landing loop while in Play Mode
    LaunchedEffect(isPlayMode) {
        if (isPlayMode) {
            camDist = 18f
            camPitch = 0.28f
            while (true) {
                delay(32)
                if (playerVy != 0f || playerY > 0.05f) {
                    playerVy -= 0.45f
                    val nextY = playerY + playerVy
                    // Find highest supporting surface directly underneath avatar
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
        playerX = (playerX + dx).coerceIn(-36f, 36f)
        playerZ = (playerZ + dz).coerceIn(-36f, 36f)
        playerFacingYaw = kotlin.math.atan2(dx, dz)
        walkTick++
        // Re-check floor height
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

    // Screen-space hit boxes updated every render frame for accurate tap picking
    var hitBoxes by remember { mutableStateOf<List<Pair<String, Rect>>>(emptyList()) }
    val selectedObj = objects.firstOrNull { it.id == selectedObjectId }

    val skyBrush = when (skyMode) {
        ViewportSkyMode.ROBLOX_DAY -> Brush.verticalGradient(
            listOf(Color(0xFF3E8EE0), Color(0xFF7EC4FA), Color(0xFFD6EEFF), Color(0xFF9FB8C9))
        )
        ViewportSkyMode.SUNSET -> Brush.verticalGradient(
            listOf(Color(0xFF28204E), Color(0xFF8B477D), Color(0xFFF39C6B), Color(0xFF3A2A4A))
        )
        ViewportSkyMode.DARK_STUDIO -> Brush.verticalGradient(
            listOf(Color(0xFF0E091A), Color(0xFF19112D), Color(0xFF0B0814))
        )
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(skyBrush)
            .pointerInput(selectedObj, activeTool, axisLock, snapGrid, isPlayMode) {
                detectTransformGestures { _, pan, zoom, _ ->
                    if (zoom != 1f) {
                        camDist = (camDist / zoom).coerceIn(8f, 95f)
                    }
                    if (!isPlayMode && selectedObj != null && activeTool != TransformTool.SELECT && !selectedObj.className.isContainer) {
                        val sens = 0.045f * (camDist / 30f)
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
                                    AxisLock.X -> selectedObj.size.copy(x = (selectedObj.size.x + delta).coerceIn(0.5f, 60f))
                                    AxisLock.Y -> selectedObj.size.copy(y = (selectedObj.size.y - pan.y * 0.03f).coerceIn(0.5f, 60f))
                                    AxisLock.Z -> selectedObj.size.copy(z = (selectedObj.size.z + delta).coerceIn(0.5f, 60f))
                                    AxisLock.FREE -> Vec3(
                                        (selectedObj.size.x + delta).coerceIn(0.5f, 60f),
                                        (selectedObj.size.y + delta).coerceIn(0.5f, 60f),
                                        (selectedObj.size.z + delta).coerceIn(0.5f, 60f)
                                    )
                                }
                                onUpdateObject(selectedObj.copy(size = ns))
                            }
                            TransformTool.SELECT -> Unit
                        }
                    } else {
                        camYaw -= pan.x * 0.008f
                        camPitch = (camPitch + pan.y * 0.007f).coerceIn(0.08f, 1.42f)
                    }
                }
            }
            .pointerInput(objects, isPlayMode) {
                detectTapGestures { tapOffset ->
                    if (!isPlayMode) {
                        val picked = hitBoxes.firstOrNull { (_, rect) -> rect.contains(tapOffset) }?.first
                        onSelectObject(picked)
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val fov = min(w, h) * 1.05f

            // Draw Roblox Sun & Soft Sky Clouds in Daylight / Sunset
            if (skyMode != ViewportSkyMode.DARK_STUDIO) {
                val sunCenter = Offset(w * 0.80f, h * 0.16f)
                val sunColor = if (skyMode == ViewportSkyMode.ROBLOX_DAY) Color(0xFFFFF9D6) else Color(0xFFFFC178)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(sunColor.copy(alpha = 0.85f), sunColor.copy(alpha = 0.18f), Color.Transparent),
                        center = sunCenter,
                        radius = min(w, h) * 0.24f
                    ),
                    radius = min(w, h) * 0.24f,
                    center = sunCenter
                )
                drawCircle(color = sunColor, radius = min(w, h) * 0.045f, center = sunCenter)
            }

            val focusX = if (isPlayMode) playerX else targetX
            val focusY = if (isPlayMode) playerY + 3.2f else targetY
            val focusZ = if (isPlayMode) playerZ else targetZ

            val camX = focusX + camDist * cos(camPitch) * sin(camYaw)
            val camY = focusY + camDist * sin(camPitch)
            val camZ = focusZ + camDist * cos(camPitch) * cos(camYaw)

            val forward = normalize(Vec3f(focusX - camX, focusY - camY, focusZ - camZ))
            val right = normalize(cross(forward, Vec3f(0f, 1f, 0f)))
            val up = cross(right, forward)

            fun project(p: Vec3f): Pair<Offset, Float>? {
                val rel = Vec3f(p.x - camX, p.y - camY, p.z - camZ)
                val vz = dot(rel, forward)
                if (vz <= 0.4f) return null
                val vx = dot(rel, right)
                val vy = dot(rel, up)
                val sx = cx + (vx / vz) * fov
                val sy = cy - (vy / vz) * fov
                return Offset(sx, sy) to vz
            }

            // World Reference Stud Grid (subtle in Roblox Day, purple in Dark Studio)
            val gridColor = when (skyMode) {
                ViewportSkyMode.ROBLOX_DAY -> Color(0x2A1A2A3A)
                ViewportSkyMode.SUNSET -> Color(0x28FFFFFF)
                ViewportSkyMode.DARK_STUDIO -> Color(0x289B6BFF)
            }
            for (i in -28..28 step 4) {
                val a1 = project(Vec3f(i.toFloat(), 0.02f, -28f))
                val a2 = project(Vec3f(i.toFloat(), 0.02f, 28f))
                if (a1 != null && a2 != null) drawLine(gridColor, a1.first, a2.first, strokeWidth = 1.1f)
                val b1 = project(Vec3f(-28f, 0.02f, i.toFloat()))
                val b2 = project(Vec3f(28f, 0.02f, i.toFloat()))
                if (b1 != null && b2 != null) drawLine(gridColor, b1.first, b2.first, strokeWidth = 1.1f)
            }

            // World Axis Indicators (hidden during Play Mode for clean in-game look)
            if (!isPlayMode) {
                val origin = project(Vec3f(0f, 0.08f, 0f))
                val xAxis = project(Vec3f(6f, 0.08f, 0f))
                val yAxis = project(Vec3f(0f, 6f, 0f))
                val zAxis = project(Vec3f(0f, 0.08f, 6f))
                if (origin != null) {
                    if (xAxis != null) drawLine(Color(0xFFFF5252), origin.first, xAxis.first, strokeWidth = 2.6f)
                    if (yAxis != null) drawLine(Color(0xFF00E676), origin.first, yAxis.first, strokeWidth = 2.6f)
                    if (zAxis != null) drawLine(Color(0xFF448AFF), origin.first, zAxis.first, strokeWidth = 2.6f)
                }
            }

            val lightDir = normalize(Vec3f(0.45f, 0.88f, 0.35f))
            val ambientFloor = if (skyMode == ViewportSkyMode.DARK_STUDIO) 0.48f else 0.62f
            val facesToDraw = mutableListOf<ProjectedFace>()

            // Render Terrain Heightmap Cells
            terrain.filter { it.height > 0.05f }.forEach { cell ->
                val obj = SceneObject(
                    id = "terrain_${cell.gridX}_${cell.gridZ}",
                    name = "Terrain",
                    className = SceneClassName.Part,
                    position = Vec3(cell.gridX * 4f, cell.height / 2f, cell.gridZ * 4f),
                    size = Vec3(4.05f, cell.height, 4.05f),
                    colorHex = cell.material.colorHex
                )
                collectObjectFaces(obj, false, lightDir, ambientFloor, ::project, facesToDraw, null)
            }

            // Render Scene Objects
            objects.filter { it.visible && !it.className.isContainer && it.className != SceneClassName.PointLight }.forEach { obj ->
                val isSel = !isPlayMode && obj.id == selectedObjectId
                collectObjectFaces(obj, isSel, lightDir, ambientFloor, ::project, facesToDraw, obj.id)
            }

            // Render Classic R6 Roblox Character when in Play Mode!
            if (isPlayMode) {
                val swing = if (walkTick % 2 == 0) 0.25f else -0.25f
                val degY = Math.toDegrees(playerFacingYaw.toDouble()).toFloat()
                val r6Parts = listOf(
                    // Left & Right Legs (classic Roblox green)
                    SceneObject(name = "LeftLeg", className = SceneClassName.Part, position = Vec3(playerX - 0.52f, playerY + 1.0f, playerZ), size = Vec3(0.95f, 2.0f, 1.0f), rotation = Vec3(swing * 20f, degY, 0f), colorHex = 0xFF4CAF50),
                    SceneObject(name = "RightLeg", className = SceneClassName.Part, position = Vec3(playerX + 0.52f, playerY + 1.0f, playerZ), size = Vec3(0.95f, 2.0f, 1.0f), rotation = Vec3(-swing * 20f, degY, 0f), colorHex = 0xFF4CAF50),
                    // Torso (classic Roblox blue)
                    SceneObject(name = "Torso", className = SceneClassName.Part, position = Vec3(playerX, playerY + 3.0f, playerZ), size = Vec3(2.0f, 2.0f, 1.0f), rotation = Vec3(0f, degY, 0f), colorHex = 0xFF1976D2),
                    // Arms (classic Roblox yellow)
                    SceneObject(name = "LeftArm", className = SceneClassName.Part, position = Vec3(playerX - 1.52f, playerY + 3.0f, playerZ), size = Vec3(0.95f, 2.0f, 1.0f), rotation = Vec3(-swing * 20f, degY, 0f), colorHex = 0xFFFFD54F),
                    SceneObject(name = "RightArm", className = SceneClassName.Part, position = Vec3(playerX + 1.52f, playerY + 3.0f, playerZ), size = Vec3(0.95f, 2.0f, 1.0f), rotation = Vec3(swing * 20f, degY, 0f), colorHex = 0xFFFFD54F),
                    // Head (classic Roblox yellow)
                    SceneObject(name = "Head", className = SceneClassName.Part, position = Vec3(playerX, playerY + 4.65f, playerZ), size = Vec3(1.25f, 1.25f, 1.25f), rotation = Vec3(0f, degY, 0f), colorHex = 0xFFFFD54F)
                )
                r6Parts.forEach { part ->
                    collectObjectFaces(part, false, lightDir, ambientFloor, ::project, facesToDraw, null)
                }
            }

            // Sort farthest to nearest (Painter's Algorithm)
            facesToDraw.sortByDescending { it.depth }

            val newHits = mutableListOf<Pair<String, Rect>>()
            facesToDraw.forEach { face ->
                val path = Path().apply {
                    moveTo(face.points[0].x, face.points[0].y)
                    for (idx in 1 until face.points.size) {
                        lineTo(face.points[idx].x, face.points[idx].y)
                    }
                    close()
                }
                if (face.isNeon) {
                    drawPath(
                        path = path,
                        color = face.fillColor.copy(alpha = 0.35f),
                        style = Stroke(width = 7f)
                    )
                }
                drawPath(path = path, color = face.fillColor)
                drawPath(
                    path = path,
                    color = face.strokeColor,
                    style = Stroke(width = if (face.isSelected) 3.2f else 0.9f)
                )
                // Draw subtle SpawnLocation decal emblem on top face
                if (face.isSpawnTop && face.points.size == 4) {
                    val centerX = face.points.map { it.x }.average().toFloat()
                    val centerY = face.points.map { it.y }.average().toFloat()
                    val r = (face.points[0] - Offset(centerX, centerY)).getDistance() * 0.42f
                    drawCircle(color = Color(0x88FFFFFF), radius = r, center = Offset(centerX, centerY), style = Stroke(width = 2.2f))
                    drawCircle(color = Color(0x99FFFFFF), radius = r * 0.28f, center = Offset(centerX, centerY))
                }
                if (face.objectId != null) {
                    val minX = face.points.minOf { it.x }
                    val maxX = face.points.maxOf { it.x }
                    val minY = face.points.minOf { it.y }
                    val maxY = face.points.maxOf { it.y }
                    newHits.add(face.objectId to Rect(minX, minY, maxX, maxY))
                }
            }
            hitBoxes = newHits.asReversed()
        }

        // Top-left Studio / Playtest Status Pill
        Surface(
            color = palette.bgDeep.copy(alpha = 0.78f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, if (isPlayMode) Color(0xFF00E676) else palette.borderSubtle),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = when {
                        isPlayMode -> "IN-GAME PLAYTEST • Drag to orbit camera"
                        selectedObj != null -> "${selectedObj.name} (${selectedObj.className.displayName})"
                        else -> "Workspace • ${objects.size} objects"
                    },
                    color = if (isPlayMode) Color(0xFF69F0AE) else palette.textPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Top-right Camera & Sky Controls
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = palette.bgDeep.copy(alpha = 0.78f),
                shape = RoundedCornerShape(12.dp),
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
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (skyMode == ViewportSkyMode.DARK_STUDIO) Icons.Rounded.DarkMode else Icons.Rounded.WbSunny,
                        contentDescription = "Sky Lighting",
                        tint = if (skyMode == ViewportSkyMode.DARK_STUDIO) palette.accentSoft else Color(0xFFFFD54F),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(skyMode.label, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
            Surface(color = palette.bgDeep.copy(alpha = 0.78f), shape = CircleShape) {
                IconButton(onClick = { camDist = (camDist - 5f).coerceIn(8f, 95f) }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.Add, contentDescription = "Zoom in", tint = palette.accentSoft, modifier = Modifier.size(16.dp))
                }
            }
            Surface(color = palette.bgDeep.copy(alpha = 0.78f), shape = CircleShape) {
                IconButton(onClick = { camDist = (camDist + 5f).coerceIn(8f, 95f) }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Zoom out", tint = palette.accentSoft, modifier = Modifier.size(16.dp))
                }
            }
            Surface(color = palette.bgDeep.copy(alpha = 0.78f), shape = CircleShape) {
                IconButton(
                    onClick = {
                        camYaw = 0.58f; camPitch = 0.38f; camDist = if (isPlayMode) 18f else 38f
                        targetX = 0f; targetY = 2f; targetZ = 0f
                    },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(Icons.Rounded.CenterFocusStrong, contentDescription = "Reset camera", tint = palette.accentSoft, modifier = Modifier.size(16.dp))
                }
            }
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
                color = Color(0xFF00E676).copy(alpha = 0.85f),
                border = BorderStroke(2.dp, Color.White),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .size(56.dp)
                    .clickable {
                        if (playerVy == 0f) playerVy = 2.6f
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.KeyboardDoubleArrowUp, contentDescription = "Jump", tint = Color(0xFF0A1410), modifier = Modifier.size(28.dp))
                }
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

private fun collectObjectFaces(
    obj: SceneObject,
    isSelected: Boolean,
    lightDir: Vec3f,
    ambientFloor: Float,
    project: (Vec3f) -> Pair<Offset, Float>?,
    out: MutableList<ProjectedFace>,
    clickableId: String?
) {
    val hx = obj.size.x / 2f
    val hy = obj.size.y / 2f
    val hz = obj.size.z / 2f
    val baseColor = Color(obj.colorHex)
    val alpha = (1f - obj.transparency).coerceIn(0.18f, 1f)
    val isNeon = obj.material == PartMaterial.Neon

    // 8-sided 3D Cylinder rendering for CylinderPart / SpherePart approximation
    if (obj.className == SceneClassName.CylinderPart) {
        val sides = 8
        val topRing = mutableListOf<Vec3f>()
        val botRing = mutableListOf<Vec3f>()
        for (i in 0 until sides) {
            val angle = (2.0 * PI * i / sides).toFloat()
            val lx = cos(angle) * hx
            val lz = sin(angle) * hz
            val rt = rotateEuler(Vec3f(lx, hy, lz), obj.rotation)
            val rb = rotateEuler(Vec3f(lx, -hy, lz), obj.rotation)
            topRing += Vec3f(rt.x + obj.position.x, rt.y + obj.position.y, rt.z + obj.position.z)
            botRing += Vec3f(rb.x + obj.position.x, rb.y + obj.position.y, rb.z + obj.position.z)
        }
        // Top cap
        emitPoly(topRing, baseColor, alpha, isNeon, isSelected, false, lightDir, ambientFloor, project, out, clickableId)
        // Sides
        for (i in 0 until sides) {
            val next = (i + 1) % sides
            val quad = listOf(botRing[i], botRing[next], topRing[next], topRing[i])
            emitPoly(quad, baseColor, alpha, isNeon, isSelected, false, lightDir, ambientFloor, project, out, clickableId)
        }
        return
    }

    val localVerts = if (obj.className == SceneClassName.WedgePart) {
        listOf(
            Vec3f(-hx, -hy, -hz), Vec3f(hx, -hy, -hz), Vec3f(hx, -hy, hz), Vec3f(-hx, -hy, hz),
            Vec3f(-hx, hy, -hz), Vec3f(hx, hy, -hz)
        )
    } else {
        listOf(
            Vec3f(-hx, -hy, -hz), Vec3f(hx, -hy, -hz), Vec3f(hx, -hy, hz), Vec3f(-hx, -hy, hz),
            Vec3f(-hx, hy, -hz), Vec3f(hx, hy, -hz), Vec3f(hx, hy, hz), Vec3f(-hx, hy, hz)
        )
    }

    val worldVerts = localVerts.map { v ->
        val r = rotateEuler(v, obj.rotation)
        Vec3f(r.x + obj.position.x, r.y + obj.position.y, r.z + obj.position.z)
    }

    val faceIndexList = if (obj.className == SceneClassName.WedgePart) {
        listOf(
            listOf(0, 3, 2, 1), // Bottom
            listOf(0, 1, 5, 4), // Back
            listOf(4, 5, 2, 3), // Sloped front
            listOf(0, 4, 3),    // Left triangle
            listOf(1, 2, 5)     // Right triangle
        )
    } else {
        listOf(
            listOf(4, 5, 6, 7), // Top
            listOf(0, 3, 2, 1), // Bottom
            listOf(3, 7, 6, 2), // Front
            listOf(0, 1, 5, 4), // Back
            listOf(0, 4, 7, 3), // Left
            listOf(1, 2, 6, 5)  // Right
        )
    }

    faceIndexList.forEachIndexed { faceIdx, indices ->
        val wPts = indices.map { worldVerts[it] }
        val isSpawnTop = obj.className == SceneClassName.SpawnLocation && faceIdx == 0
        emitPoly(wPts, baseColor, alpha, isNeon, isSelected, isSpawnTop, lightDir, ambientFloor, project, out, clickableId)
    }
}

private fun emitPoly(
    wPts: List<Vec3f>,
    baseColor: Color,
    alpha: Float,
    isNeon: Boolean,
    isSelected: Boolean,
    isSpawnTop: Boolean,
    lightDir: Vec3f,
    ambientFloor: Float,
    project: (Vec3f) -> Pair<Offset, Float>?,
    out: MutableList<ProjectedFace>,
    clickableId: String?
) {
    val projected = wPts.map { project(it) }
    if (projected.any { it == null }) return
    val screenPts = projected.map { it!!.first }
    val avgDepth = projected.map { it!!.second }.average().toFloat()

    val e1 = Vec3f(wPts[1].x - wPts[0].x, wPts[1].y - wPts[0].y, wPts[1].z - wPts[0].z)
    val e2 = Vec3f(wPts[2].x - wPts[0].x, wPts[2].y - wPts[0].y, wPts[2].z - wPts[0].z)
    val normal = normalize(cross(e1, e2))
    val shade = if (isNeon) 1.08f else (ambientFloor + (1f - ambientFloor) * abs(dot(normal, lightDir)))

    val shaded = Color(
        red = (baseColor.red * shade).coerceIn(0f, 1f),
        green = (baseColor.green * shade).coerceIn(0f, 1f),
        blue = (baseColor.blue * shade).coerceIn(0f, 1f),
        alpha = alpha
    )
    val stroke = if (isSelected) Color(0xFF00F0FF) else Color(0x2A000000)

    out.add(
        ProjectedFace(
            objectId = clickableId,
            points = screenPts,
            depth = avgDepth,
            fillColor = shaded,
            strokeColor = stroke,
            isSelected = isSelected,
            isNeon = isNeon,
            isSpawnTop = isSpawnTop
        )
    )
}

private fun rotateEuler(v: Vec3f, rotDeg: Vec3): Vec3f {
    val rx = Math.toRadians(rotDeg.x.toDouble()).toFloat()
    val ry = Math.toRadians(rotDeg.y.toDouble()).toFloat()
    val rz = Math.toRadians(rotDeg.z.toDouble()).toFloat()

    val y1 = v.y * cos(rx) - v.z * sin(rx)
    val z1 = v.y * sin(rx) + v.z * cos(rx)
    val x2 = v.x * cos(ry) + z1 * sin(ry)
    val z2 = -v.x * sin(ry) + z1 * cos(ry)
    val x3 = x2 * cos(rz) - y1 * sin(rz)
    val y3 = x2 * sin(rz) + y1 * cos(rz)
    return Vec3f(x3, y3, z2)
}

private fun snapValue(value: Float, step: Float): Float {
    if (step <= 0f) return value
    return round(value / step) * step
}

private fun dot(a: Vec3f, b: Vec3f): Float = a.x * b.x + a.y * b.y + a.z * b.z

private fun cross(a: Vec3f, b: Vec3f): Vec3f = Vec3f(
    a.y * b.z - a.z * b.y,
    a.z * b.x - a.x * b.z,
    a.x * b.y - a.y * b.x
)

private fun normalize(v: Vec3f): Vec3f {
    val len = sqrt(v.x * v.x + v.y * v.y + v.z * v.z)
    return if (len > 0.0001f) Vec3f(v.x / len, v.y / len, v.z / len) else Vec3f(0f, 1f, 0f)
}
