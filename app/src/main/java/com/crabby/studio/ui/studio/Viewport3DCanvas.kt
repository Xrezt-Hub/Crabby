package com.crabby.studio.ui.studio

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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

private data class Vec3f(val x: Float, val y: Float, val z: Float)
private data class ProjectedFace(
    val objectId: String?,
    val points: List<Offset>,
    val depth: Float,
    val fillColor: Color,
    val strokeColor: Color,
    val isSelected: Boolean,
    val isNeon: Boolean = false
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
    modifier: Modifier = Modifier
) {
    val palette = LocalCrabbyPalette.current

    var camYaw by remember { mutableFloatStateOf(0.65f) }
    var camPitch by remember { mutableFloatStateOf(0.45f) }
    var camDist by remember { mutableFloatStateOf(36f) }
    var targetX by remember { mutableFloatStateOf(0f) }
    var targetY by remember { mutableFloatStateOf(2f) }
    var targetZ by remember { mutableFloatStateOf(-4f) }

    // Screen-space hit boxes updated every render frame for accurate tap picking
    var hitBoxes by remember { mutableStateOf<List<Pair<String, Rect>>>(emptyList()) }

    val selectedObj = objects.firstOrNull { it.id == selectedObjectId }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0E091A), Color(0xFF19112D), Color(0xFF0B0814))
                )
            )
            .pointerInput(selectedObj, activeTool, axisLock, snapGrid) {
                detectTransformGestures { _, pan, zoom, _ ->
                    if (zoom != 1f) {
                        camDist = (camDist / zoom).coerceIn(10f, 90f)
                    }
                    if (selectedObj != null && activeTool != TransformTool.SELECT && !selectedObj.className.isContainer) {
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
                        // Orbit camera
                        camYaw -= pan.x * 0.008f
                        camPitch = (camPitch + pan.y * 0.007f).coerceIn(0.08f, 1.45f)
                    }
                }
            }
            .pointerInput(objects) {
                detectTapGestures { tapOffset ->
                    val picked = hitBoxes.firstOrNull { (_, rect) -> rect.contains(tapOffset) }?.first
                    onSelectObject(picked)
                }
            }
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val fov = min(w, h) * 0.92f

            val camX = targetX + camDist * cos(camPitch) * sin(camYaw)
            val camY = targetY + camDist * sin(camPitch)
            val camZ = targetZ + camDist * cos(camPitch) * cos(camYaw)

            val forward = normalize(Vec3f(targetX - camX, targetY - camY, targetZ - camZ))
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

            // Draw 3D World Reference Grid
            val gridColor = Color(0x289B6BFF)
            for (i in -20..20 step 4) {
                val a1 = project(Vec3f(i.toFloat(), 0f, -20f))
                val a2 = project(Vec3f(i.toFloat(), 0f, 20f))
                if (a1 != null && a2 != null) {
                    drawLine(gridColor, a1.first, a2.first, strokeWidth = 1.2f)
                }
                val b1 = project(Vec3f(-20f, 0f, i.toFloat()))
                val b2 = project(Vec3f(20f, 0f, i.toFloat()))
                if (b1 != null && b2 != null) {
                    drawLine(gridColor, b1.first, b2.first, strokeWidth = 1.2f)
                }
            }

            // World Axis Indicators
            val origin = project(Vec3f(0f, 0.05f, 0f))
            val xAxis = project(Vec3f(6f, 0.05f, 0f))
            val yAxis = project(Vec3f(0f, 6f, 0f))
            val zAxis = project(Vec3f(0f, 0.05f, 6f))
            if (origin != null) {
                if (xAxis != null) drawLine(Color(0xFFFF6B8A), origin.first, xAxis.first, strokeWidth = 2.6f)
                if (yAxis != null) drawLine(Color(0xFF5EE8B7), origin.first, yAxis.first, strokeWidth = 2.6f)
                if (zAxis != null) drawLine(Color(0xFF6B9BFF), origin.first, zAxis.first, strokeWidth = 2.6f)
            }

            val lightDir = normalize(Vec3f(0.45f, 0.85f, 0.35f))
            val facesToDraw = mutableListOf<ProjectedFace>()

            // Add Terrain Heightmap Blocks
            terrain.filter { it.height > 0.05f }.forEach { cell ->
                val obj = SceneObject(
                    id = "terrain_${cell.gridX}_${cell.gridZ}",
                    name = "Terrain",
                    className = SceneClassName.Part,
                    position = Vec3(cell.gridX * 4f, cell.height / 2f, cell.gridZ * 4f),
                    size = Vec3(4f, cell.height, 4f),
                    colorHex = cell.material.colorHex
                )
                collectBoxFaces(obj, isSelected = false, lightDir = lightDir, project = ::project, out = facesToDraw, clickableId = null)
            }

            // Add Scene Objects
            objects.filter { it.visible && !it.className.isContainer && it.className != SceneClassName.PointLight }.forEach { obj ->
                val isSel = obj.id == selectedObjectId
                collectBoxFaces(obj, isSelected = isSel, lightDir = lightDir, project = ::project, out = facesToDraw, clickableId = obj.id)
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
                drawPath(path = path, color = face.fillColor)
                drawPath(
                    path = path,
                    color = face.strokeColor,
                    style = Stroke(width = if (face.isSelected) 3.2f else 1.1f)
                )
                if (face.objectId != null) {
                    val minX = face.points.minOf { it.x }
                    val maxX = face.points.maxOf { it.x }
                    val minY = face.points.minOf { it.y }
                    val maxY = face.points.maxOf { it.y }
                    newHits.add(face.objectId to Rect(minX, minY, maxX, maxY))
                }
            }
            // Reverse so nearest faces get checked first on tap
            hitBoxes = newHits.asReversed()
        }

        // Top-left Studio Viewport Pill
        Surface(
            color = palette.bgDeep.copy(alpha = 0.72f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (selectedObj != null) "${selectedObj.name} (${selectedObj.className.displayName})" else "3D Workspace • ${objects.size} objects",
                    color = palette.textPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Top-right Camera Controls
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(color = palette.bgDeep.copy(alpha = 0.78f), shape = CircleShape) {
                IconButton(
                    onClick = { camDist = (camDist - 5f).coerceIn(10f, 90f) },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Zoom in", tint = palette.accentSoft, modifier = Modifier.size(18.dp))
                }
            }
            Surface(color = palette.bgDeep.copy(alpha = 0.78f), shape = CircleShape) {
                IconButton(
                    onClick = { camDist = (camDist + 5f).coerceIn(10f, 90f) },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Zoom out", tint = palette.accentSoft, modifier = Modifier.size(18.dp))
                }
            }
            Surface(color = palette.bgDeep.copy(alpha = 0.78f), shape = CircleShape) {
                IconButton(
                    onClick = {
                        camYaw = 0.65f; camPitch = 0.45f; camDist = 36f
                        targetX = 0f; targetY = 2f; targetZ = -4f
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.Rounded.CenterFocusStrong, contentDescription = "Reset camera", tint = palette.accentSoft, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

private fun collectBoxFaces(
    obj: SceneObject,
    isSelected: Boolean,
    lightDir: Vec3f,
    project: (Vec3f) -> Pair<Offset, Float>?,
    out: MutableList<ProjectedFace>,
    clickableId: String?
) {
    val hx = obj.size.x / 2f
    val hy = obj.size.y / 2f
    val hz = obj.size.z / 2f

    val localVerts = if (obj.className == SceneClassName.WedgePart) {
        listOf(
            Vec3f(-hx, -hy, -hz), Vec3f(hx, -hy, -hz), Vec3f(hx, -hy, hz), Vec3f(-hx, -hy, hz),
            Vec3f(-hx, hy, -hz), Vec3f(hx, hy, -hz), Vec3f(hx, -hy, hz), Vec3f(-hx, -hy, hz)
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

    val baseColor = Color(obj.colorHex)
    val alpha = (1f - obj.transparency).coerceIn(0.15f, 1f)
    val isNeon = obj.material == PartMaterial.Neon

    val quadIndices = listOf(
        listOf(4, 5, 6, 7), // Top
        listOf(0, 3, 2, 1), // Bottom
        listOf(3, 7, 6, 2), // Front
        listOf(0, 1, 5, 4), // Back
        listOf(0, 4, 7, 3), // Left
        listOf(1, 2, 6, 5)  // Right
    )

    for (indices in quadIndices) {
        val wPts = indices.map { worldVerts[it] }
        val projected = wPts.map { project(it) }
        if (projected.any { it == null }) continue
        val screenPts = projected.map { it!!.first }
        val avgDepth = projected.map { it!!.second }.average().toFloat()

        val e1 = Vec3f(wPts[1].x - wPts[0].x, wPts[1].y - wPts[0].y, wPts[1].z - wPts[0].z)
        val e2 = Vec3f(wPts[2].x - wPts[0].x, wPts[2].y - wPts[0].y, wPts[2].z - wPts[0].z)
        val normal = normalize(cross(e1, e2))
        val shade = if (isNeon) 1.05f else (0.48f + 0.52f * max(0f, dot(normal, lightDir)))

        val shaded = Color(
            red = (baseColor.red * shade).coerceIn(0f, 1f),
            green = (baseColor.green * shade).coerceIn(0f, 1f),
            blue = (baseColor.blue * shade).coerceIn(0f, 1f),
            alpha = alpha
        )
        val stroke = if (isSelected) Color(0xFFD5BEFF) else Color(0x35FFFFFF)

        out.add(
            ProjectedFace(
                objectId = clickableId,
                points = screenPts,
                depth = avgDepth,
                fillColor = shaded,
                strokeColor = stroke,
                isSelected = isSelected,
                isNeon = isNeon
            )
        )
    }
}

private fun rotateEuler(v: Vec3f, rotDeg: Vec3): Vec3f {
    val rx = Math.toRadians(rotDeg.x.toDouble()).toFloat()
    val ry = Math.toRadians(rotDeg.y.toDouble()).toFloat()
    val rz = Math.toRadians(rotDeg.z.toDouble()).toFloat()

    // Rotate X
    val y1 = v.y * cos(rx) - v.z * sin(rx)
    val z1 = v.y * sin(rx) + v.z * cos(rx)
    // Rotate Y
    val x2 = v.x * cos(ry) + z1 * sin(ry)
    val z2 = -v.x * sin(ry) + z1 * cos(ry)
    // Rotate Z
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
