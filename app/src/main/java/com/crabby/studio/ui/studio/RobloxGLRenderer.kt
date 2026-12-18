package com.crabby.studio.ui.studio

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.crabby.studio.data.model.PartMaterial
import com.crabby.studio.data.model.SceneClassName
import com.crabby.studio.data.model.SceneObject
import com.crabby.studio.data.model.TerrainCell
import com.crabby.studio.data.model.Vec3
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.atomic.AtomicReference
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class GLSceneState(
    val objects: List<SceneObject> = emptyList(),
    val terrain: List<TerrainCell> = emptyList(),
    val selectedObjectId: String? = null,
    val activeTool: TransformTool = TransformTool.SELECT,
    val skyMode: ViewportSkyMode = ViewportSkyMode.ROBLOX_DAY,
    val camYaw: Float = 0.68f,
    val camPitch: Float = 0.34f,
    val camDist: Float = 24f,
    val targetX: Float = 0f,
    val targetY: Float = 1.0f,
    val targetZ: Float = 0f,
    val isPlayMode: Boolean = false,
    val playerX: Float = 0f,
    val playerY: Float = 1f,
    val playerZ: Float = 0f,
    val playerFacingYaw: Float = 0f,
    val walkTick: Int = 0
)

private data class MeshBuffers(
    val vertexBuffer: FloatBuffer,
    val vertexCount: Int
)

/**
 * Rustudio-inspired Hardware-Accelerated OpenGL ES 2.0 Roblox 3D Engine.
 * Ports key visual techniques from Rustudio (shader.wgsl / clouds.wgsl / postfx.wgsl):
 * - True 3D ray-reconstructed sky dome with undistorted angular sun disc + double-Gaussian halo
 * - Procedural Roblox wispy sky clouds + Rustudio atmos_t horizon haze + night starfield
 * - Linear-space PBR lighting with hemisphere irradiance, GGX-style specular, Fresnel rim & ground AO
 * - Exact Roblox Studio Rational Tonemapper: y*(0.3*y+0.4)/(y*(0.3*y+0.38)+0.12)
 * - Distance-filtered anti-aliased Roblox Baseplate stud grid & SpawnLocation 8-point starburst decal
 * - 3D RGB Transform Gizmos (Move/Scale/Rotate) & Rustudio #1999FF selection outline
 */
class RobloxGLRenderer : GLSurfaceView.Renderer {

    private val stateRef = AtomicReference(GLSceneState())
    private val startTimeMs = System.currentTimeMillis()

    @Volatile private var viewportWidth: Int = 1
    @Volatile private var viewportHeight: Int = 1

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val invVpMatrix = FloatArray(16)
    private val skyViewMatrix = FloatArray(16)
    private val skyVpMatrix = FloatArray(16)
    private val invSkyVpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    // Shader programs
    private var skyProgram = 0
    private var sceneProgram = 0
    private var lineProgram = 0

    // Sky uniforms/attribs
    private var skyPosAttr = 0
    private var skyInvVpLoc = 0
    private var skyTopColorLoc = 0
    private var skyMidColorLoc = 0
    private var skyHorizonColorLoc = 0
    private var skySunDirLoc = 0
    private var skyModeLoc = 0
    private var skyTimeLoc = 0

    // Scene uniforms/attribs
    private var scenePosAttr = 0
    private var sceneNormalAttr = 0
    private var sceneUvAttr = 0
    private var uMvpLoc = 0
    private var uModelLoc = 0
    private var uColorLoc = 0
    private var uAlphaLoc = 0
    private var uMaterialLoc = 0
    private var uPartTypeLoc = 0
    private var uCamPosLoc = 0
    private var uSunDirLoc = 0
    private var uFogColorLoc = 0
    private var uSkyTopLoc = 0
    private var uAmbientLoc = 0
    private var uSunColorLoc = 0
    private var uSpawnPosLoc = 0

    // Line uniforms/attribs
    private var linePosAttr = 0
    private var lineMvpLoc = 0
    private var lineColorLoc = 0

    // Geometry buffers
    private lateinit var skyQuad: FloatBuffer
    private lateinit var boxMesh: MeshBuffers
    private lateinit var wedgeMesh: MeshBuffers
    private lateinit var cylinderMesh: MeshBuffers
    private lateinit var sphereMesh: MeshBuffers
    private lateinit var wireBoxBuffer: FloatBuffer
    private var wireBoxVertexCount = 0
    private lateinit var gizmoXBuffer: FloatBuffer
    private lateinit var gizmoYBuffer: FloatBuffer
    private lateinit var gizmoZBuffer: FloatBuffer

    fun updateState(newState: GLSceneState) {
        stateRef.set(newState)
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.72f, 0.85f, 0.92f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        initShaders()
        initMeshes()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewportWidth = max(1, width)
        viewportHeight = max(1, height)
        GLES20.glViewport(0, 0, viewportWidth, viewportHeight)
        val aspect = viewportWidth.toFloat() / viewportHeight.toFloat()
        Matrix.perspectiveM(projMatrix, 0, 50f, aspect, 0.25f, 520f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val state = stateRef.get()
        val elapsedSec = ((System.currentTimeMillis() - startTimeMs) % 600_000L) / 1000f

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val focusX = if (state.isPlayMode) state.playerX else state.targetX
        val focusY = if (state.isPlayMode) state.playerY + 3.0f else state.targetY
        val focusZ = if (state.isPlayMode) state.playerZ else state.targetZ

        val camX = focusX + state.camDist * cos(state.camPitch) * sin(state.camYaw)
        val camY = focusY + state.camDist * sin(state.camPitch)
        val camZ = focusZ + state.camDist * cos(state.camPitch) * cos(state.camYaw)

        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, focusX, focusY, focusZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
        Matrix.invertM(invVpMatrix, 0, vpMatrix, 0)

        // Pure rotation-only view matrix for sky dome ray reconstruction (prevents sky wobble!)
        Matrix.setLookAtM(
            skyViewMatrix, 0,
            0f, 0f, 0f,
            focusX - camX, focusY - camY, focusZ - camZ,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(skyVpMatrix, 0, projMatrix, 0, skyViewMatrix, 0)
        Matrix.invertM(invSkyVpMatrix, 0, skyVpMatrix, 0)

        // Sun direction per lighting preset
        val sunDir = when (state.skyMode) {
            ViewportSkyMode.ROBLOX_DAY -> floatArrayOf(0.45f, 0.72f, -0.52f)
            ViewportSkyMode.SUNSET -> floatArrayOf(0.75f, 0.22f, -0.62f)
            ViewportSkyMode.DARK_STUDIO -> floatArrayOf(-0.40f, 0.65f, -0.64f)
        }
        val sunLen = sqrt(sunDir[0] * sunDir[0] + sunDir[1] * sunDir[1] + sunDir[2] * sunDir[2])
        sunDir[0] /= sunLen; sunDir[1] /= sunLen; sunDir[2] /= sunLen

        // 1. Draw Rustudio-grade Atmospheric Sky Dome + Procedural Clouds + True Angular Sun
        drawSkyDome(state, sunDir, elapsedSec)

        // 2. Draw 3D Scene (Opaque pass, then depth-sorted transparent pass)
        GLES20.glUseProgram(sceneProgram)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthMask(true)

        val (fogRgb, skyTopRgb, sunCol, ambientStrength) = when (state.skyMode) {
            ViewportSkyMode.ROBLOX_DAY -> Quad4(
                floatArrayOf(0.74f, 0.85f, 0.90f),
                floatArrayOf(0.24f, 0.54f, 0.88f),
                floatArrayOf(1.18f, 1.14f, 1.04f),
                0.48f
            )
            ViewportSkyMode.SUNSET -> Quad4(
                floatArrayOf(0.88f, 0.56f, 0.44f),
                floatArrayOf(0.14f, 0.16f, 0.38f),
                floatArrayOf(1.30f, 0.76f, 0.46f),
                0.38f
            )
            ViewportSkyMode.DARK_STUDIO -> Quad4(
                floatArrayOf(0.08f, 0.10f, 0.15f),
                floatArrayOf(0.03f, 0.05f, 0.11f),
                floatArrayOf(0.55f, 0.68f, 0.92f),
                0.30f
            )
        }

        val spawnObj = state.objects.firstOrNull { it.className == SceneClassName.SpawnLocation }
        val spawnPos = if (spawnObj != null) floatArrayOf(spawnObj.position.x, spawnObj.position.z, spawnObj.size.x * 0.5f)
        else floatArrayOf(9999f, 9999f, 0f)

        GLES20.glUniform3f(uCamPosLoc, camX, camY, camZ)
        GLES20.glUniform3f(uSunDirLoc, sunDir[0], sunDir[1], sunDir[2])
        GLES20.glUniform3f(uFogColorLoc, fogRgb[0], fogRgb[1], fogRgb[2])
        GLES20.glUniform3f(uSkyTopLoc, skyTopRgb[0], skyTopRgb[1], skyTopRgb[2])
        GLES20.glUniform3f(uSunColorLoc, sunCol[0], sunCol[1], sunCol[2])
        GLES20.glUniform1f(uAmbientLoc, ambientStrength)
        GLES20.glUniform3f(uSpawnPosLoc, spawnPos[0], spawnPos[1], spawnPos[2])

        // Render Terrain Heightmap Cells
        state.terrain.filter { it.height > 0.05f }.forEach { cell ->
            val tObj = SceneObject(
                id = "terrain_${cell.gridX}_${cell.gridZ}",
                name = "Terrain",
                className = SceneClassName.Part,
                position = Vec3(cell.gridX * 4f, cell.height / 2f, cell.gridZ * 4f),
                size = Vec3(4.04f, cell.height, 4.04f),
                colorHex = cell.material.colorHex,
                material = when (cell.material.label) {
                    "Grass" -> PartMaterial.Grass
                    "Water" -> PartMaterial.Glass
                    "Rock", "Basalt" -> PartMaterial.Basalt
                    else -> PartMaterial.SmoothPlastic
                },
                transparency = if (cell.material.label == "Water") 0.30f else 0f
            )
            if (tObj.transparency <= 0.02f) {
                drawSceneObject(tObj, overridePartType = 0)
            }
        }

        val visibleObjs = state.objects.filter {
            it.visible && !it.className.isContainer && it.className != SceneClassName.PointLight
        }
        val opaqueObjs = visibleObjs.filter { it.transparency <= 0.02f }
        val transparentObjs = visibleObjs.filter { it.transparency > 0.02f }.sortedByDescending { obj ->
            val dx = obj.position.x - camX
            val dy = obj.position.y - camY
            val dz = obj.position.z - camZ
            dx * dx + dy * dy + dz * dz
        }

        opaqueObjs.forEach { obj ->
            drawSceneObject(obj, overridePartType = detectPartType(obj))
        }

        if (state.isPlayMode) {
            drawR6Avatar(state)
        }

        if (transparentObjs.isNotEmpty()) {
            GLES20.glDepthMask(false)
            transparentObjs.forEach { obj ->
                drawSceneObject(obj, overridePartType = 0)
            }
            GLES20.glDepthMask(true)
        }

        // 3. Rustudio Selection Wireframe (#1999FF) & 3D Axis Transform Gizmos
        if (!state.isPlayMode && state.selectedObjectId != null) {
            val sel = visibleObjs.firstOrNull { it.id == state.selectedObjectId }
            if (sel != null) {
                drawSelectionBox(sel)
                if (state.activeTool != TransformTool.SELECT) {
                    drawTransformGizmo(sel)
                }
            }
        }
    }

    private data class Quad4(
        val fog: FloatArray,
        val skyTop: FloatArray,
        val sunCol: FloatArray,
        val ambient: Float
    )

    private fun detectPartType(obj: SceneObject): Int {
        if (obj.className == SceneClassName.SpawnLocation) return 2
        val isLargeGround = (obj.size.x >= 40f && obj.size.z >= 40f && obj.size.y <= 24f)
        val isBaseplateName = obj.name.contains("Baseplate", ignoreCase = true)
        if (isBaseplateName || isLargeGround) {
            if (obj.material == PartMaterial.Plastic) return 4
            if (obj.material == PartMaterial.SmoothPlastic) return 1
        }
        return 0
    }

    private fun drawR6Avatar(state: GLSceneState) {
        val swing = if (state.walkTick % 2 == 0) 14f else -14f
        val degY = Math.toDegrees(state.playerFacingYaw.toDouble()).toFloat()
        val px = state.playerX
        val py = state.playerY
        val pz = state.playerZ

        val cosY = cos(state.playerFacingYaw)
        val sinY = sin(state.playerFacingYaw)
        fun offsetPart(lx: Float, ly: Float, lz: Float): Vec3 {
            val wx = px + lx * cosY + lz * sinY
            val wz = pz - lx * sinY + lz * cosY
            return Vec3(wx, py + ly, wz)
        }

        val parts = listOf(
            Pair(SceneObject(name = "LeftLeg", className = SceneClassName.Part, position = offsetPart(-0.52f, 1.0f, 0f), size = Vec3(0.95f, 2.0f, 1.0f), rotation = Vec3(swing, degY, 0f), colorHex = 0xFF4CAF50, material = PartMaterial.SmoothPlastic), 0),
            Pair(SceneObject(name = "RightLeg", className = SceneClassName.Part, position = offsetPart(0.52f, 1.0f, 0f), size = Vec3(0.95f, 2.0f, 1.0f), rotation = Vec3(-swing, degY, 0f), colorHex = 0xFF4CAF50, material = PartMaterial.SmoothPlastic), 0),
            Pair(SceneObject(name = "Torso", className = SceneClassName.Part, position = offsetPart(0f, 3.0f, 0f), size = Vec3(2.0f, 2.0f, 1.0f), rotation = Vec3(0f, degY, 0f), colorHex = 0xFF1E88E5, material = PartMaterial.SmoothPlastic), 0),
            Pair(SceneObject(name = "LeftArm", className = SceneClassName.Part, position = offsetPart(-1.52f, 3.0f, 0f), size = Vec3(0.95f, 2.0f, 1.0f), rotation = Vec3(-swing, degY, 0f), colorHex = 0xFFFFD54F, material = PartMaterial.SmoothPlastic), 0),
            Pair(SceneObject(name = "RightArm", className = SceneClassName.Part, position = offsetPart(1.52f, 3.0f, 0f), size = Vec3(0.95f, 2.0f, 1.0f), rotation = Vec3(swing, degY, 0f), colorHex = 0xFFFFD54F, material = PartMaterial.SmoothPlastic), 0),
            Pair(SceneObject(name = "Head", className = SceneClassName.Part, position = offsetPart(0f, 4.65f, 0f), size = Vec3(1.22f, 1.22f, 1.22f), rotation = Vec3(0f, degY, 0f), colorHex = 0xFFFFD54F, material = PartMaterial.SmoothPlastic), 3)
        )
        parts.forEach { (part, pType) -> drawSceneObject(part, overridePartType = pType) }
    }

    private fun drawSkyDome(state: GLSceneState, sunDir: FloatArray, elapsedSec: Float) {
        GLES20.glUseProgram(skyProgram)
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthMask(false)

        GLES20.glUniformMatrix4fv(skyInvVpLoc, 1, false, invSkyVpMatrix, 0)
        GLES20.glUniform3f(skySunDirLoc, sunDir[0], sunDir[1], sunDir[2])
        GLES20.glUniform1f(skyTimeLoc, elapsedSec)

        when (state.skyMode) {
            ViewportSkyMode.ROBLOX_DAY -> {
                GLES20.glUniform3f(skyTopColorLoc, 0.24f, 0.55f, 0.89f)
                GLES20.glUniform3f(skyMidColorLoc, 0.56f, 0.78f, 0.94f)
                GLES20.glUniform3f(skyHorizonColorLoc, 0.74f, 0.85f, 0.90f)
                GLES20.glUniform1i(skyModeLoc, 0)
            }
            ViewportSkyMode.SUNSET -> {
                GLES20.glUniform3f(skyTopColorLoc, 0.14f, 0.16f, 0.38f)
                GLES20.glUniform3f(skyMidColorLoc, 0.62f, 0.34f, 0.48f)
                GLES20.glUniform3f(skyHorizonColorLoc, 0.88f, 0.56f, 0.44f)
                GLES20.glUniform1i(skyModeLoc, 1)
            }
            ViewportSkyMode.DARK_STUDIO -> {
                GLES20.glUniform3f(skyTopColorLoc, 0.03f, 0.05f, 0.11f)
                GLES20.glUniform3f(skyMidColorLoc, 0.06f, 0.08f, 0.15f)
                GLES20.glUniform3f(skyHorizonColorLoc, 0.08f, 0.10f, 0.15f)
                GLES20.glUniform1i(skyModeLoc, 2)
            }
        }

        skyQuad.position(0)
        GLES20.glEnableVertexAttribArray(skyPosAttr)
        GLES20.glVertexAttribPointer(skyPosAttr, 2, GLES20.GL_FLOAT, false, 0, skyQuad)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glDisableVertexAttribArray(skyPosAttr)

        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
    }

    private fun drawSceneObject(obj: SceneObject, overridePartType: Int) {
        val mesh = when (obj.className) {
            SceneClassName.WedgePart -> wedgeMesh
            SceneClassName.CylinderPart -> cylinderMesh
            SceneClassName.SpherePart -> sphereMesh
            else -> boxMesh
        }

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, obj.position.x, obj.position.y, obj.position.z)
        if (obj.rotation.y != 0f) Matrix.rotateM(modelMatrix, 0, obj.rotation.y, 0f, 1f, 0f)
        if (obj.rotation.x != 0f) Matrix.rotateM(modelMatrix, 0, obj.rotation.x, 1f, 0f, 0f)
        if (obj.rotation.z != 0f) Matrix.rotateM(modelMatrix, 0, obj.rotation.z, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, max(0.05f, obj.size.x), max(0.05f, obj.size.y), max(0.05f, obj.size.z))

        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        GLES20.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModelLoc, 1, false, modelMatrix, 0)

        val r = ((obj.colorHex shr 16) and 0xFF) / 255f
        val g = ((obj.colorHex shr 8) and 0xFF) / 255f
        val b = (obj.colorHex and 0xFF) / 255f
        val alpha = (1f - obj.transparency).coerceIn(0.15f, 1f)

        GLES20.glUniform3f(uColorLoc, r, g, b)
        GLES20.glUniform1f(uAlphaLoc, alpha)
        GLES20.glUniform1i(uMaterialLoc, materialToInt(obj.material))
        GLES20.glUniform1i(uPartTypeLoc, overridePartType)

        val stride = 8 * 4
        val buf = mesh.vertexBuffer
        buf.position(0)
        GLES20.glEnableVertexAttribArray(scenePosAttr)
        GLES20.glVertexAttribPointer(scenePosAttr, 3, GLES20.GL_FLOAT, false, stride, buf)

        buf.position(3)
        GLES20.glEnableVertexAttribArray(sceneNormalAttr)
        GLES20.glVertexAttribPointer(sceneNormalAttr, 3, GLES20.GL_FLOAT, false, stride, buf)

        buf.position(6)
        GLES20.glEnableVertexAttribArray(sceneUvAttr)
        GLES20.glVertexAttribPointer(sceneUvAttr, 2, GLES20.GL_FLOAT, false, stride, buf)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)

        GLES20.glDisableVertexAttribArray(scenePosAttr)
        GLES20.glDisableVertexAttribArray(sceneNormalAttr)
        GLES20.glDisableVertexAttribArray(sceneUvAttr)
    }

    private fun drawSelectionBox(obj: SceneObject) {
        GLES20.glUseProgram(lineProgram)
        GLES20.glLineWidth(3.5f)

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, obj.position.x, obj.position.y, obj.position.z)
        if (obj.rotation.y != 0f) Matrix.rotateM(modelMatrix, 0, obj.rotation.y, 0f, 1f, 0f)
        if (obj.rotation.x != 0f) Matrix.rotateM(modelMatrix, 0, obj.rotation.x, 1f, 0f, 0f)
        if (obj.rotation.z != 0f) Matrix.rotateM(modelMatrix, 0, obj.rotation.z, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, obj.size.x + 0.12f, obj.size.y + 0.12f, obj.size.z + 0.12f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        GLES20.glUniformMatrix4fv(lineMvpLoc, 1, false, mvpMatrix, 0)
        // Rustudio theme.rs SELECT: rgb(25, 153, 255)
        GLES20.glUniform4f(lineColorLoc, 0.098f, 0.60f, 1.0f, 1.0f)

        wireBoxBuffer.position(0)
        GLES20.glEnableVertexAttribArray(linePosAttr)
        GLES20.glVertexAttribPointer(linePosAttr, 3, GLES20.GL_FLOAT, false, 0, wireBoxBuffer)
        GLES20.glDrawArrays(GLES20.GL_LINES, 0, wireBoxVertexCount)
        GLES20.glDisableVertexAttribArray(linePosAttr)
    }

    /**
     * Rustudio-style 3D RGB Axis Transform Gizmos rendered cleanly over selected parts.
     */
    private fun drawTransformGizmo(obj: SceneObject) {
        GLES20.glUseProgram(lineProgram)
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glLineWidth(5.5f)

        val gizmoScale = max(4.2f, max(obj.size.x, max(obj.size.y, obj.size.z)) * 0.65f).coerceAtMost(14f)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, obj.position.x, obj.position.y, obj.position.z)
        Matrix.scaleM(modelMatrix, 0, gizmoScale, gizmoScale, gizmoScale)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(lineMvpLoc, 1, false, mvpMatrix, 0)

        GLES20.glEnableVertexAttribArray(linePosAttr)

        // X Axis (Red)
        GLES20.glUniform4f(lineColorLoc, 0.96f, 0.28f, 0.28f, 1.0f)
        gizmoXBuffer.position(0)
        GLES20.glVertexAttribPointer(linePosAttr, 3, GLES20.GL_FLOAT, false, 0, gizmoXBuffer)
        GLES20.glDrawArrays(GLES20.GL_LINES, 0, 6)

        // Y Axis (Green)
        GLES20.glUniform4f(lineColorLoc, 0.24f, 0.85f, 0.42f, 1.0f)
        gizmoYBuffer.position(0)
        GLES20.glVertexAttribPointer(linePosAttr, 3, GLES20.GL_FLOAT, false, 0, gizmoYBuffer)
        GLES20.glDrawArrays(GLES20.GL_LINES, 0, 6)

        // Z Axis (Blue)
        GLES20.glUniform4f(lineColorLoc, 0.22f, 0.56f, 1.0f, 1.0f)
        gizmoZBuffer.position(0)
        GLES20.glVertexAttribPointer(linePosAttr, 3, GLES20.GL_FLOAT, false, 0, gizmoZBuffer)
        GLES20.glDrawArrays(GLES20.GL_LINES, 0, 6)

        GLES20.glDisableVertexAttribArray(linePosAttr)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
    }

    /**
     * Accurate 3D raycast tap-picking against all visible SceneObjects.
     */
    fun pickObject(tapX: Float, tapY: Float): String? {
        val state = stateRef.get()
        if (state.isPlayMode || viewportWidth <= 1 || viewportHeight <= 1) return null

        val ndcX = (2f * tapX / viewportWidth) - 1f
        val ndcY = 1f - (2f * tapY / viewportHeight)

        val nearNdc = floatArrayOf(ndcX, ndcY, -1f, 1f)
        val farNdc = floatArrayOf(ndcX, ndcY, 1f, 1f)
        val nearWorld = FloatArray(4)
        val farWorld = FloatArray(4)

        Matrix.multiplyMV(nearWorld, 0, invVpMatrix, 0, nearNdc, 0)
        Matrix.multiplyMV(farWorld, 0, invVpMatrix, 0, farNdc, 0)
        if (abs(nearWorld[3]) < 1e-5f || abs(farWorld[3]) < 1e-5f) return null

        val ox = nearWorld[0] / nearWorld[3]
        val oy = nearWorld[1] / nearWorld[3]
        val oz = nearWorld[2] / nearWorld[3]
        val fx = farWorld[0] / farWorld[3]
        val fy = farWorld[1] / farWorld[3]
        val fz = farWorld[2] / farWorld[3]

        val dx = fx - ox
        val dy = fy - oy
        val dz = fz - oz
        val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(1e-5f)
        val rdx = dx / len
        val rdy = dy / len
        val rdz = dz / len

        var bestId: String? = null
        var bestT = Float.MAX_VALUE

        state.objects.filter { it.visible && !it.className.isContainer }.forEach { obj ->
            val minX = obj.position.x - obj.size.x / 2f
            val maxX = obj.position.x + obj.size.x / 2f
            val minY = obj.position.y - obj.size.y / 2f
            val maxY = obj.position.y + obj.size.y / 2f
            val minZ = obj.position.z - obj.size.z / 2f
            val maxZ = obj.position.z + obj.size.z / 2f

            val t = rayAabbIntersect(ox, oy, oz, rdx, rdy, rdz, minX, minY, minZ, maxX, maxY, maxZ)
            if (t != null && t > 0f && t < bestT) {
                bestT = t
                bestId = obj.id
            }
        }
        return bestId
    }

    private fun rayAabbIntersect(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        minX: Float, minY: Float, minZ: Float,
        maxX: Float, maxY: Float, maxZ: Float
    ): Float? {
        var tMin = -Float.MAX_VALUE
        var tMax = Float.MAX_VALUE

        fun slab(o: Float, d: Float, lo: Float, hi: Float): Boolean {
            if (abs(d) < 1e-6f) return o in lo..hi
            var t1 = (lo - o) / d
            var t2 = (hi - o) / d
            if (t1 > t2) { val tmp = t1; t1 = t2; t2 = tmp }
            tMin = max(tMin, t1)
            tMax = min(tMax, t2)
            return tMin <= tMax
        }

        if (!slab(ox, dx, minX, maxX)) return null
        if (!slab(oy, dy, minY, maxY)) return null
        if (!slab(oz, dz, minZ, maxZ)) return null
        return if (tMax < 0f) null else if (tMin >= 0f) tMin else tMax
    }

    private fun materialToInt(mat: PartMaterial): Int = when (mat) {
        PartMaterial.SmoothPlastic -> 0
        PartMaterial.Plastic -> 1
        PartMaterial.Neon -> 2
        PartMaterial.Wood -> 3
        PartMaterial.Metal -> 4
        PartMaterial.Glass -> 5
        PartMaterial.Marble -> 6
        PartMaterial.Grass -> 7
        PartMaterial.Basalt -> 8
    }

    private fun initShaders() {
        val skyVs = """
            attribute vec2 aPos;
            varying vec2 vNdc;
            void main() {
                vNdc = aPos;
                gl_Position = vec4(aPos, 0.9999, 1.0);
            }
        """.trimIndent()

        // Rustudio-faithful 3D ray-reconstructed sky dome with undistorted angular sun,
        // atmospheric horizon haze (atmos_t), procedural wispy clouds & night starfield.
        val skyFs = """
            precision highp float;
            varying vec2 vNdc;
            uniform mat4 uInvVp;
            uniform vec3 uTopColor;
            uniform vec3 uMidColor;
            uniform vec3 uHorizonColor;
            uniform vec3 uSunDir;
            uniform int uSkyMode;
            uniform float uTime;

            float hash21(vec2 p) {
                p = fract(p * vec2(127.1, 311.7));
                p += dot(p, p + 34.53);
                return fract(p.x * p.y);
            }

            float vnoise(vec2 p) {
                vec2 i = floor(p);
                vec2 f = fract(p);
                vec2 u = f * f * (3.0 - 2.0 * f);
                return mix(
                    mix(hash21(i), hash21(i + vec2(1.0, 0.0)), u.x),
                    mix(hash21(i + vec2(0.0, 1.0)), hash21(i + vec2(1.0, 1.0)), u.x),
                    u.y
                );
            }

            float fbm(vec2 p) {
                float v = 0.0;
                float a = 0.5;
                for (int i = 0; i < 4; i++) {
                    v += a * vnoise(p);
                    p = p * 2.05 + vec2(17.1, 31.7);
                    a *= 0.5;
                }
                return v;
            }

            void main() {
                vec4 farP = uInvVp * vec4(vNdc, 1.0, 1.0);
                vec3 dir = normalize(farP.xyz / farP.w);
                float y = dir.y;

                // Rustudio atmos_t horizon haze curve
                float elev = max(y, 0.0001);
                float hazeVis = clamp(exp2(-0.24 / (0.045 + pow(elev, 0.72))), 0.0, 1.0);

                vec3 skyGrad = mix(uMidColor, uTopColor, smoothstep(0.06, 0.72, elev));
                vec3 col = mix(uHorizonColor, skyGrad, hazeVis);
                if (y < 0.0) {
                    col = mix(uHorizonColor, uHorizonColor * 0.88, clamp(-y * 2.5, 0.0, 1.0));
                }

                // Soft Roblox-style high-altitude wispy clouds (Day & Sunset)
                if (y > 0.025 && uSkyMode < 2) {
                    vec2 cloudUv = dir.xz / (y + 0.14) * 1.15 + vec2(uTime * 0.008, uTime * 0.003);
                    float c1 = fbm(cloudUv);
                    float c2 = fbm(cloudUv * 2.1 - vec2(uTime * 0.005, 0.0));
                    float cloudMask = smoothstep(0.48, 0.78, c1 * 0.72 + c2 * 0.28);
                    float horizonFade = smoothstep(0.025, 0.22, y);
                    vec3 cloudCol = (uSkyMode == 1) ? vec3(0.98, 0.78, 0.65) : vec3(0.97, 0.98, 1.0);
                    col = mix(col, cloudCol, cloudMask * horizonFade * 0.52);
                }

                // Night Starfield (Rustudio fs_sky style)
                if (uSkyMode == 2 && y > 0.02) {
                    vec2 cell = floor(dir.xz / (y + 0.35) * 90.0);
                    float s = step(0.988, hash21(cell)) * pow(hash21(cell + 13.7), 2.5);
                    col += vec3(0.85, 0.90, 1.0) * s * hazeVis * 0.85;
                }

                // True undistorted 3D angular Sun / Moon disc + double-Gaussian halo (Rustudio fs_sky)
                vec3 sDir = normalize(uSunDir);
                float cosAng = clamp(dot(dir, sDir), -1.0, 1.0);
                float sunAng = acos(cosAng);
                float aboveGround = smoothstep(-0.02, 0.03, y);
                if (uSkyMode < 2) {
                    float disc = 1.0 - smoothstep(0.024, 0.033, sunAng);
                    float u1 = sunAng / 0.11;
                    float u2 = sunAng / 0.34;
                    float halo = exp(-u1 * u1) * 0.42 + exp(-u2 * u2) * 0.16;
                    vec3 sunCol = (uSkyMode == 1) ? vec3(1.0, 0.76, 0.46) : vec3(1.0, 0.97, 0.90);
                    col += sunCol * (disc * 1.45 + halo * 0.85) * aboveGround * mix(0.4, 1.0, hazeVis);
                } else {
                    float moonDisc = 1.0 - smoothstep(0.022, 0.027, sunAng);
                    float moonHalo = exp(-(sunAng * sunAng) / 0.015) * 0.25;
                    col += vec3(0.82, 0.88, 0.98) * (moonDisc * 0.95 + moonHalo) * aboveGround;
                }

                gl_FragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
            }
        """.trimIndent()

        skyProgram = linkProgram(skyVs, skyFs)
        skyPosAttr = GLES20.glGetAttribLocation(skyProgram, "aPos")
        skyInvVpLoc = GLES20.glGetUniformLocation(skyProgram, "uInvVp")
        skyTopColorLoc = GLES20.glGetUniformLocation(skyProgram, "uTopColor")
        skyMidColorLoc = GLES20.glGetUniformLocation(skyProgram, "uMidColor")
        skyHorizonColorLoc = GLES20.glGetUniformLocation(skyProgram, "uHorizonColor")
        skySunDirLoc = GLES20.glGetUniformLocation(skyProgram, "uSunDir")
        skyModeLoc = GLES20.glGetUniformLocation(skyProgram, "uSkyMode")
        skyTimeLoc = GLES20.glGetUniformLocation(skyProgram, "uTime")

        val sceneVs = """
            attribute vec3 aPos;
            attribute vec3 aNormal;
            attribute vec2 aUv;
            uniform mat4 uMvp;
            uniform mat4 uModel;
            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec2 vUv;
            void main() {
                vec4 wp = uModel * vec4(aPos, 1.0);
                vWorldPos = wp.xyz;
                vNormal = normalize(mat3(uModel) * aNormal);
                vUv = aUv;
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """.trimIndent()

        // Rustudio-inspired Linear PBR + Roblox Rational Tonemapper + Distance-Filtered Baseplate Stud Grid
        val sceneFs = """
            precision highp float;
            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec2 vUv;

            uniform vec3 uColor;
            uniform float uAlpha;
            uniform int uMaterial;
            uniform int uPartType; // 0=normal, 1=modern baseplate grid, 2=spawnLocation, 3=R6 head, 4=classic studded baseplate
            uniform vec3 uCamPos;
            uniform vec3 uSunDir;
            uniform vec3 uFogColor;
            uniform vec3 uSkyTop;
            uniform vec3 uSunColor;
            uniform float uAmbient;
            uniform vec3 uSpawnPos; // (x, z, halfExtent) for soft contact shadow on baseplate

            float hash21(vec2 p) {
                p = fract(p * vec2(123.34, 456.21));
                p += dot(p, p + 45.32);
                return fract(p.x * p.y);
            }

            float vnoise2(vec2 p) {
                vec2 i = floor(p);
                vec2 f = fract(p);
                vec2 u = f * f * (3.0 - 2.0 * f);
                float a = hash21(i);
                float b = hash21(i + vec2(1.0, 0.0));
                float c = hash21(i + vec2(0.0, 1.0));
                float d = hash21(i + vec2(1.0, 1.0));
                return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
            }

            float fbm2(vec2 p) {
                float v = 0.0;
                float a = 0.5;
                for (int i = 0; i < 3; i++) {
                    v += a * vnoise2(p);
                    p *= 2.07;
                    a *= 0.5;
                }
                return v;
            }

            // Exact Roblox Studio / Rustudio rational tonemapper (shader.wgsl L175)
            vec3 robloxTonemap(vec3 x) {
                vec3 y = max(x, vec3(0.0));
                vec3 mapped = y * (0.3 * y + vec3(0.4)) / (y * (0.3 * y + vec3(0.38)) + vec3(0.12));
                return clamp(mapped, vec3(0.0), vec3(1.0));
            }

            void main() {
                vec3 N = normalize(vNormal);
                vec3 L = normalize(uSunDir);
                vec3 V = normalize(uCamPos - vWorldPos);
                vec3 H = normalize(L + V);
                float camDist = length(uCamPos - vWorldPos);
                float nDotV = max(dot(N, V), 0.001);
                float nDotL = max(dot(N, L), 0.0);

                // Work in linear color space
                vec3 albedo = pow(max(uColor, vec3(0.001)), vec3(2.0));
                float roughness = 0.55;
                float metallic = 0.0;

                // 1. Authentic Roblox Studio Baseplate Stud Grid (anti-aliased by distance)
                if (uPartType == 1 && N.y > 0.75) {
                    float fade1 = 1.0 - smoothstep(14.0, 58.0, camDist);
                    float fade4 = 1.0 - smoothstep(42.0, 175.0, camDist);

                    // 4x4 major tile subtle checkerboard
                    vec2 tileIdx = floor(vWorldPos.xz * 0.25);
                    float checker = mod(tileIdx.x + tileIdx.y, 2.0);
                    albedo *= mix(0.96, 1.04, checker * fade4);

                    // Distance-compensated anti-aliased grid line widths (eliminates shimmer!)
                    float aa = clamp(camDist * 0.0022, 0.012, 0.14);

                    vec2 p1 = fract(vWorldPos.xz);
                    vec2 d1 = min(p1, 1.0 - p1);
                    float minorLine = 1.0 - smoothstep(0.018, 0.018 + aa * 1.4, min(d1.x, d1.y));

                    vec2 p4 = fract(vWorldPos.xz * 0.25);
                    vec2 d4 = min(p4, 1.0 - p4);
                    float majorLine = 1.0 - smoothstep(0.009, 0.009 + aa * 0.7, min(d4.x, d4.y));

                    // Subtle recessed stud ring up close
                    float studDist = length(p1 - vec2(0.5, 0.5));
                    float studRing = (1.0 - smoothstep(0.24, 0.29 + aa, studDist)) * smoothstep(0.18, 0.22, studDist);
                    albedo = mix(albedo, albedo * 1.12, studRing * 0.28 * fade1);

                    // Crisp Roblox Baseplate grid lines
                    albedo = mix(albedo, albedo * 0.76, minorLine * 0.48 * fade1);
                    albedo = mix(albedo, albedo * 1.24 + vec3(0.05), majorLine * 0.42 * fade4);

                    // Soft grounded contact AO shadow around SpawnLocation
                    if (uSpawnPos.z > 0.1) {
                        vec2 rel = abs(vWorldPos.xz - uSpawnPos.xy) - vec2(uSpawnPos.z);
                        float boxDist = length(max(rel, vec2(0.0)));
                        float ao = smoothstep(0.0, 1.65, boxDist);
                        albedo *= mix(0.62, 1.0, ao);
                    }
                    roughness = 0.72;
                }

                // 1b. Classic Roblox Baseplate (Dark Stone Grey 1x1 raised plastic studs, no 4x4 grid)
                if (uPartType == 4 && N.y > 0.75) {
                    float studFade = 1.0 - smoothstep(26.0, 95.0, camDist);
                    float aa = clamp(camDist * 0.0028, 0.015, 0.16);
                    vec2 cell = fract(vWorldPos.xz) - vec2(0.5, 0.5);
                    float dist = length(cell);

                    // Raised circular stud cap + directional bevel highlight/shadow
                    float cap = 1.0 - smoothstep(0.28 - aa, 0.28 + aa, dist);
                    float ringOuter = 1.0 - smoothstep(0.32 - aa, 0.32 + aa, dist);
                    float rimMask = clamp(ringOuter - cap, 0.0, 1.0);
                    float bevelLight = clamp(dot(normalize(cell + vec2(0.0001)), normalize(uSunDir.xz)), -1.0, 1.0);

                    // Subtle 1x1 seam between studs + crisp raised stud shading
                    vec2 edgeD = min(fract(vWorldPos.xz), 1.0 - fract(vWorldPos.xz));
                    float seam = (1.0 - smoothstep(0.012, 0.026 + aa, min(edgeD.x, edgeD.y))) * 0.12;

                    albedo *= mix(1.0, 0.90, seam * studFade);
                    albedo = mix(albedo, albedo * 1.11, cap * 0.65 * studFade);
                    albedo = mix(albedo, albedo * mix(0.66, 1.28, bevelLight * 0.5 + 0.5), rimMask * 0.85 * studFade);
                    roughness = 0.52;
                }

                // 2. Authentic Roblox SpawnLocation 8-Point Starburst Decal + Bevel
                if (uPartType == 2 && N.y > 0.80) {
                    vec2 c = vUv - vec2(0.5, 0.5);
                    float r = length(c);
                    float ang = atan(c.y, c.x);

                    float edge = max(abs(c.x), abs(c.y));
                    if (edge > 0.445) {
                        albedo *= 0.84;
                    }

                    float rays = pow(max(0.0, cos(ang * 8.0 + r * 2.2)), 4.0);
                    float starOuter = 0.20 + rays * 0.21;
                    float inStar = smoothstep(starOuter + 0.012, starOuter - 0.012, r);
                    float centerHole = smoothstep(0.125, 0.145, r);
                    float ring = smoothstep(0.165, 0.148, r) * smoothstep(0.105, 0.120, r);
                    float decalMask = clamp(inStar * centerHole + ring, 0.0, 1.0);
                    albedo = mix(albedo, vec3(0.012, 0.014, 0.018), decalMask * 0.94);
                    roughness = 0.45;
                }

                // 3. Classic R6 Avatar Smiley Face on Head
                if (uPartType == 3 && N.z > 0.70) {
                    vec2 c = vUv - vec2(0.5, 0.5);
                    float leftEye = smoothstep(0.065, 0.045, length(vec2((c.x + 0.16) * 1.25, c.y - 0.10)));
                    float rightEye = smoothstep(0.065, 0.045, length(vec2((c.x - 0.16) * 1.25, c.y - 0.10)));
                    float smileR = length(vec2(c.x, c.y + 0.02));
                    float smileArc = smoothstep(0.032, 0.014, abs(smileR - 0.20)) * step(c.y, -0.06);
                    float faceMask = clamp(leftEye + rightEye + smileArc, 0.0, 1.0);
                    albedo = mix(albedo, vec3(0.015, 0.015, 0.02), faceMask);
                }

                // Procedural Roblox PBR Materials
                if (uMaterial == 1 && uPartType == 0 && N.y > 0.80) {
                    vec2 p = fract(vWorldPos.xz);
                    float sd = length(p - vec2(0.5, 0.5));
                    float stud = smoothstep(0.30, 0.24, sd) * (1.0 - smoothstep(22.0, 65.0, camDist));
                    albedo = mix(albedo, albedo * 1.12, stud * 0.35);
                    roughness = 0.48;
                } else if (uMaterial == 3) {
                    float grain = sin(vWorldPos.x * 5.2 + sin(vWorldPos.z * 2.4) * 1.5) * 0.5 + 0.5;
                    albedo *= mix(0.84, 1.12, grain);
                    roughness = 0.78;
                } else if (uMaterial == 4) {
                    metallic = 0.82;
                    roughness = 0.26;
                } else if (uMaterial == 5) {
                    roughness = 0.12;
                } else if (uMaterial == 6 || uMaterial == 8) {
                    float n = fbm2(vWorldPos.xz * 0.45 + vWorldPos.yy * 0.55);
                    float fine = vnoise2(vWorldPos.xz * 2.2 + vWorldPos.yy * 2.2);
                    albedo *= mix(0.84, 1.14, n * 0.72 + fine * 0.28);
                    roughness = 0.74;
                } else if (uMaterial == 7) {
                    // Smooth Roblox Studio / Rustudio organic terrain grass with earthy cliff sides
                    float macro = fbm2(vWorldPos.xz * 0.085);
                    float blades = vnoise2(vWorldPos.xz * 1.65);
                    float grassVar = macro * 0.68 + blades * 0.32;
                    vec3 grassCol = albedo * mix(0.84, 1.18, grassVar);
                    vec3 dirtCol = vec3(0.14, 0.10, 0.065) * mix(0.85, 1.15, macro);
                    float topMask = smoothstep(0.45, 0.78, N.y);
                    albedo = mix(dirtCol, grassCol, topMask);
                    roughness = 0.90;
                }

                // Subtle vertical edge contact darkening on side faces near ground y=0
                if (uPartType != 1 && abs(N.y) < 0.5) {
                    float baseAo = smoothstep(-0.05, 0.65, vWorldPos.y);
                    albedo *= mix(0.76, 1.0, baseAo);
                }

                // Linear PBR Lighting + Hemisphere Sky/Ground Irradiance
                vec3 litLinear;
                if (uMaterial == 2) {
                    // Neon emissive
                    litLinear = albedo * 1.85 + vec3(0.08);
                } else {
                    float hemi = N.y * 0.5 + 0.5;
                    vec3 groundCol = vec3(0.18, 0.20, 0.23);
                    vec3 skyEnv = mix(groundCol, pow(uSkyTop, vec3(2.0)) * 1.35 + vec3(0.24), hemi);
                    vec3 ambient = albedo * (1.0 - metallic * 0.5) * skyEnv * (uAmbient * 1.45);

                    // Blinn-GGX style specular + Fresnel
                    float specPow = mix(96.0, 12.0, roughness);
                    float fresnel = pow(1.0 - nDotV, 4.0);
                    vec3 f0 = mix(vec3(0.04), albedo, metallic);
                    vec3 specCol = mix(f0, vec3(1.0), fresnel * (1.0 - roughness * 0.6));
                    float specTerm = pow(max(dot(N, H), 0.0), specPow) * (1.0 - roughness * 0.72);

                    vec3 diffuse = albedo * (1.0 - metallic) * uSunColor * nDotL * 0.92;
                    vec3 specular = specCol * uSunColor * specTerm * 0.85;
                    vec3 envSpec = specCol * skyEnv * (0.22 + fresnel * 0.35) * (1.0 - roughness * 0.65);

                    litLinear = ambient + diffuse + specular + envSpec;
                }

                // Apply exact Roblox Studio / Rustudio Rational Tonemapper
                vec3 toneMapped = robloxTonemap(litLinear);

                // Rustudio exponential atmospheric fog (seamless blend into sky horizon!)
                float fogAmt = 1.0 - clamp(exp2(-0.0092 * max(camDist - 26.0, 0.0)), 0.0, 1.0);
                vec3 finalCol = mix(toneMapped, uFogColor, fogAmt);

                gl_FragColor = vec4(finalCol, uAlpha);
            }
        """.trimIndent()

        sceneProgram = linkProgram(sceneVs, sceneFs)
        scenePosAttr = GLES20.glGetAttribLocation(sceneProgram, "aPos")
        sceneNormalAttr = GLES20.glGetAttribLocation(sceneProgram, "aNormal")
        sceneUvAttr = GLES20.glGetAttribLocation(sceneProgram, "aUv")
        uMvpLoc = GLES20.glGetUniformLocation(sceneProgram, "uMvp")
        uModelLoc = GLES20.glGetUniformLocation(sceneProgram, "uModel")
        uColorLoc = GLES20.glGetUniformLocation(sceneProgram, "uColor")
        uAlphaLoc = GLES20.glGetUniformLocation(sceneProgram, "uAlpha")
        uMaterialLoc = GLES20.glGetUniformLocation(sceneProgram, "uMaterial")
        uPartTypeLoc = GLES20.glGetUniformLocation(sceneProgram, "uPartType")
        uCamPosLoc = GLES20.glGetUniformLocation(sceneProgram, "uCamPos")
        uSunDirLoc = GLES20.glGetUniformLocation(sceneProgram, "uSunDir")
        uFogColorLoc = GLES20.glGetUniformLocation(sceneProgram, "uFogColor")
        uSkyTopLoc = GLES20.glGetUniformLocation(sceneProgram, "uSkyTop")
        uSunColorLoc = GLES20.glGetUniformLocation(sceneProgram, "uSunColor")
        uAmbientLoc = GLES20.glGetUniformLocation(sceneProgram, "uAmbient")
        uSpawnPosLoc = GLES20.glGetUniformLocation(sceneProgram, "uSpawnPos")

        val lineVs = """
            attribute vec3 aPos;
            uniform mat4 uMvp;
            void main() {
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """.trimIndent()
        val lineFs = """
            precision mediump float;
            uniform vec4 uColor;
            void main() {
                gl_FragColor = uColor;
            }
        """.trimIndent()
        lineProgram = linkProgram(lineVs, lineFs)
        linePosAttr = GLES20.glGetAttribLocation(lineProgram, "aPos")
        lineMvpLoc = GLES20.glGetUniformLocation(lineProgram, "uMvp")
        lineColorLoc = GLES20.glGetUniformLocation(lineProgram, "uColor")
    }

    private fun linkProgram(vsSource: String, fsSource: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vsSource)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fsSource)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        return prog
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        return shader
    }

    private fun initMeshes() {
        skyQuad = toFloatBuffer(floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f))
        boxMesh = buildBoxMesh()
        wedgeMesh = buildWedgeMesh()
        cylinderMesh = buildCylinderMesh(24)
        sphereMesh = buildSphereMesh(18, 12)

        val h = 0.5f
        val wire = floatArrayOf(
            -h,-h,-h,  h,-h,-h,   h,-h,-h,  h,-h, h,   h,-h, h, -h,-h, h,  -h,-h, h, -h,-h,-h,
            -h, h,-h,  h, h,-h,   h, h,-h,  h, h, h,   h, h, h, -h, h, h,  -h, h, h, -h, h,-h,
            -h,-h,-h, -h, h,-h,   h,-h,-h,  h, h,-h,   h,-h, h,  h, h, h,  -h,-h, h, -h, h, h
        )
        wireBoxBuffer = toFloatBuffer(wire)
        wireBoxVertexCount = wire.size / 3

        // 3D Axis arrows (shaft + arrowhead wings)
        gizmoXBuffer = toFloatBuffer(floatArrayOf(0f,0f,0f, 1f,0f,0f,  1f,0f,0f, 0.82f,0.12f,0f,  1f,0f,0f, 0.82f,-0.12f,0f))
        gizmoYBuffer = toFloatBuffer(floatArrayOf(0f,0f,0f, 0f,1f,0f,  0f,1f,0f, 0.12f,0.82f,0f,  0f,1f,0f, -0.12f,0.82f,0f))
        gizmoZBuffer = toFloatBuffer(floatArrayOf(0f,0f,0f, 0f,0f,1f,  0f,0f,1f, 0f,0.12f,0.82f,  0f,0f,1f, 0f,-0.12f,0.82f))
    }

    private fun buildBoxMesh(): MeshBuffers {
        val v = mutableListOf<Float>()
        fun quad(
            x0: Float, y0: Float, z0: Float,
            x1: Float, y1: Float, z1: Float,
            x2: Float, y2: Float, z2: Float,
            x3: Float, y3: Float, z3: Float,
            nx: Float, ny: Float, nz: Float
        ) {
            fun add(x: Float, y: Float, z: Float, u: Float, w: Float) {
                v.add(x); v.add(y); v.add(z); v.add(nx); v.add(ny); v.add(nz); v.add(u); v.add(w)
            }
            add(x0, y0, z0, 0f, 0f); add(x1, y1, z1, 1f, 0f); add(x2, y2, z2, 1f, 1f)
            add(x0, y0, z0, 0f, 0f); add(x2, y2, z2, 1f, 1f); add(x3, y3, z3, 0f, 1f)
        }
        val h = 0.5f
        quad(-h, h, h, h, h, h, h, h, -h, -h, h, -h, 0f, 1f, 0f)
        quad(-h, -h, -h, h, -h, -h, h, -h, h, -h, -h, h, 0f, -1f, 0f)
        quad(-h, -h, h, h, -h, h, h, h, h, -h, h, h, 0f, 0f, 1f)
        quad(h, -h, -h, -h, -h, -h, -h, h, -h, h, h, -h, 0f, 0f, -1f)
        quad(-h, -h, -h, -h, -h, h, -h, h, h, -h, h, -h, -1f, 0f, 0f)
        quad(h, -h, h, h, -h, -h, h, h, -h, h, h, h, 1f, 0f, 0f)
        return MeshBuffers(toFloatBuffer(v.toFloatArray()), v.size / 8)
    }

    private fun buildWedgeMesh(): MeshBuffers {
        val v = mutableListOf<Float>()
        fun tri(
            x0: Float, y0: Float, z0: Float,
            x1: Float, y1: Float, z1: Float,
            x2: Float, y2: Float, z2: Float,
            nx: Float, ny: Float, nz: Float
        ) {
            fun add(x: Float, y: Float, z: Float, u: Float, w: Float) {
                v.add(x); v.add(y); v.add(z); v.add(nx); v.add(ny); v.add(nz); v.add(u); v.add(w)
            }
            add(x0, y0, z0, 0f, 0f); add(x1, y1, z1, 1f, 0f); add(x2, y2, z2, 0.5f, 1f)
        }
        fun quad(
            x0: Float, y0: Float, z0: Float,
            x1: Float, y1: Float, z1: Float,
            x2: Float, y2: Float, z2: Float,
            x3: Float, y3: Float, z3: Float,
            nx: Float, ny: Float, nz: Float
        ) {
            tri(x0, y0, z0, x1, y1, z1, x2, y2, z2, nx, ny, nz)
            tri(x0, y0, z0, x2, y2, z2, x3, y3, z3, nx, ny, nz)
        }
        val h = 0.5f
        val sn = 0.70710677f
        quad(-h, -h, -h, h, -h, -h, h, -h, h, -h, -h, h, 0f, -1f, 0f)
        quad(h, -h, -h, -h, -h, -h, -h, h, -h, h, h, -h, 0f, 0f, -1f)
        quad(-h, -h, h, h, -h, h, h, h, -h, -h, h, -h, 0f, sn, sn)
        tri(-h, -h, -h, -h, -h, h, -h, h, -h, -1f, 0f, 0f)
        tri(h, -h, h, h, -h, -h, h, h, -h, 1f, 0f, 0f)
        return MeshBuffers(toFloatBuffer(v.toFloatArray()), v.size / 8)
    }

    private fun buildCylinderMesh(segments: Int): MeshBuffers {
        val v = mutableListOf<Float>()
        fun add(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, u: Float, w: Float) {
            v.add(x); v.add(y); v.add(z); v.add(nx); v.add(ny); v.add(nz); v.add(u); v.add(w)
        }
        val h = 0.5f
        for (i in 0 until segments) {
            val a0 = (2.0 * PI * i / segments).toFloat()
            val a1 = (2.0 * PI * (i + 1) / segments).toFloat()
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val x0 = c0 * h; val z0 = s0 * h
            val x1 = c1 * h; val z1 = s1 * h

            add(0f, h, 0f, 0f, 1f, 0f, 0.5f, 0.5f)
            add(x1, h, z1, 0f, 1f, 0f, 0.5f + x1, 0.5f + z1)
            add(x0, h, z0, 0f, 1f, 0f, 0.5f + x0, 0.5f + z0)

            add(0f, -h, 0f, 0f, -1f, 0f, 0.5f, 0.5f)
            add(x0, -h, z0, 0f, -1f, 0f, 0.5f + x0, 0.5f + z0)
            add(x1, -h, z1, 0f, -1f, 0f, 0.5f + x1, 0.5f + z1)

            add(x0, -h, z0, c0, 0f, s0, i.toFloat() / segments, 0f)
            add(x1, -h, z1, c1, 0f, s1, (i + 1f) / segments, 0f)
            add(x1, h, z1, c1, 0f, s1, (i + 1f) / segments, 1f)

            add(x0, -h, z0, c0, 0f, s0, i.toFloat() / segments, 0f)
            add(x1, h, z1, c1, 0f, s1, (i + 1f) / segments, 1f)
            add(x0, h, z0, c0, 0f, s0, i.toFloat() / segments, 1f)
        }
        return MeshBuffers(toFloatBuffer(v.toFloatArray()), v.size / 8)
    }

    private fun buildSphereMesh(slices: Int, stacks: Int): MeshBuffers {
        val v = mutableListOf<Float>()
        fun add(nx: Float, ny: Float, nz: Float, u: Float, w: Float) {
            v.add(nx * 0.5f); v.add(ny * 0.5f); v.add(nz * 0.5f)
            v.add(nx); v.add(ny); v.add(nz)
            v.add(u); v.add(w)
        }
        for (st in 0 until stacks) {
            val phi0 = (PI * st / stacks - PI / 2.0).toFloat()
            val phi1 = (PI * (st + 1) / stacks - PI / 2.0).toFloat()
            val y0 = sin(phi0); val r0 = cos(phi0)
            val y1 = sin(phi1); val r1 = cos(phi1)
            for (sl in 0 until slices) {
                val t0 = (2.0 * PI * sl / slices).toFloat()
                val t1 = (2.0 * PI * (sl + 1) / slices).toFloat()
                val c0 = cos(t0); val s0 = sin(t0)
                val c1 = cos(t1); val s1 = sin(t1)

                add(r0 * c0, y0, r0 * s0, sl.toFloat() / slices, st.toFloat() / stacks)
                add(r0 * c1, y0, r0 * s1, (sl + 1f) / slices, st.toFloat() / stacks)
                add(r1 * c1, y1, r1 * s1, (sl + 1f) / slices, (st + 1f) / stacks)

                add(r0 * c0, y0, r0 * s0, sl.toFloat() / slices, st.toFloat() / stacks)
                add(r1 * c1, y1, r1 * s1, (sl + 1f) / slices, (st + 1f) / stacks)
                add(r1 * c0, y1, r1 * s0, sl.toFloat() / slices, (st + 1f) / stacks)
            }
        }
        return MeshBuffers(toFloatBuffer(v.toFloatArray()), v.size / 8)
    }

    private fun toFloatBuffer(data: FloatArray): FloatBuffer =
        ByteBuffer.allocateDirect(data.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(data)
                position(0)
            }
}
