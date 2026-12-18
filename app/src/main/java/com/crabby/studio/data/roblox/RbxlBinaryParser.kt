package com.crabby.studio.data.roblox

import com.crabby.studio.data.model.CrabbyProject
import com.crabby.studio.data.model.PartMaterial
import com.crabby.studio.data.model.SceneClassName
import com.crabby.studio.data.model.SceneObject
import com.crabby.studio.data.model.ScriptFile
import com.crabby.studio.data.model.ScriptType
import com.crabby.studio.data.model.Vec3
import com.github.luben.zstd.Zstd
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.min

/**
 * Full Roblox Binary Place/Model (.rbxl / .rbxm) parser with:
 * - Zstd (zstd-jni) + LZ4 + uncompressed chunk decompression
 * - SSTR (SharedStrings), INST, PROP, PRNT, END chunk parsing
 * - Rustudio-ported `Terrain.SmoothGrid` binary voxel decoder + 2D greedy rectangle slab merger
 *   (with `Terrain.MaterialColors` and Rustudio's 23-material color table)
 * - Full 24-orientation Roblox CFrame table + 3x3 matrix Euler conversion
 * - Workspace 3D hierarchy (Parts, SpawnLocations, Wedges, Spheres, Cylinders, MeshParts, Models, Folders)
 *   and Luau Scripts (Script, LocalScript, ModuleScript)
 */
object RbxlBinaryParser {

    private val MAGIC = byteArrayOf(
        '<'.code.toByte(), 'r'.code.toByte(), 'o'.code.toByte(), 'b'.code.toByte(),
        'l'.code.toByte(), 'o'.code.toByte(), 'x'.code.toByte(), '!'.code.toByte(),
        0x89.toByte(), 0xFF.toByte(), 0x0D, 0x0A, 0x1A, 0x0A
    )

    private data class RawInstance(
        val referent: Int,
        val className: String,
        var parentRef: Int = -1,
        var name: String = "",
        var pos: Vec3 = Vec3(),
        var rotDeg: Vec3 = Vec3(),
        var size: Vec3 = Vec3(4f, 1.2f, 2f),
        var colorHex: Long = 0xFFA3A2A5,
        var hasExplicitColor: Boolean = false,
        var materialEnum: Int = 256,
        var shapeEnum: Int = 1,
        var transparency: Float = 0f,
        var anchored: Boolean = true,
        var canCollide: Boolean = true,
        var source: String = "",
        var smoothGrid: ByteArray? = null,
        var materialColors: ByteArray? = null
    )

    private data class TerrainCol(
        var topY: Int = Int.MIN_VALUE,
        var minY: Int = Int.MAX_VALUE,
        var topMat: Int = 0,
        var waterY: Int = Int.MIN_VALUE
    )

    fun isBinaryRobloxFile(bytes: ByteArray): Boolean {
        if (bytes.size < MAGIC.size) return false
        for (i in MAGIC.indices) {
            if (bytes[i] != MAGIC[i]) return false
        }
        return true
    }

    fun parseToProject(
        bytes: ByteArray,
        projectName: String,
        templateName: String,
        accentHex: Long = 0xFF6BA8FF
    ): Result<CrabbyProject> = runCatching {
        require(isBinaryRobloxFile(bytes)) { "Not a valid Roblox binary (.rbxl/.rbxm) file" }
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        buf.position(14)
        /* version */ buf.short
        /* classCount */ buf.int
        /* instanceCount */ buf.int
        buf.position(buf.position() + 8) // reserved

        val sharedStrings = mutableListOf<ByteArray>()
        val classToRefs = HashMap<Int, IntArray>()
        val instances = HashMap<Int, RawInstance>()

        while (buf.remaining() >= 16) {
            val typeBytes = ByteArray(4)
            buf.get(typeBytes)
            val chunkType = String(typeBytes, Charsets.US_ASCII)
            val compressedLen = buf.int
            val uncompressedLen = buf.int
            /* reserved */ buf.int

            if (chunkType == "END\u0000") break

            val payloadLen = if (compressedLen == 0) uncompressedLen else compressedLen
            if (payloadLen < 0 || payloadLen > buf.remaining()) break

            val rawChunk = ByteArray(payloadLen)
            buf.get(rawChunk)

            val data = when {
                compressedLen == 0 -> rawChunk
                rawChunk.size >= 4 &&
                    rawChunk[0] == 0x28.toByte() &&
                    rawChunk[1] == 0xB5.toByte() &&
                    rawChunk[2] == 0x2F.toByte() &&
                    rawChunk[3] == 0xFD.toByte() -> {
                    Zstd.decompress(rawChunk, uncompressedLen)
                }
                else -> decompressLz4Block(rawChunk, uncompressedLen)
            }

            when (chunkType) {
                "SSTR" -> parseSstrChunk(data, sharedStrings)
                "INST" -> parseInstChunk(data, classToRefs, instances)
                "PROP" -> parsePropChunk(data, classToRefs, instances, sharedStrings)
                "PRNT" -> parsePrntChunk(data, instances)
            }
        }

        // Map parsed Roblox instances into Crabby SceneObjects & ScriptFiles
        val refToUuid = HashMap<Int, String>()
        val objects = mutableListOf<SceneObject>()
        val scripts = mutableListOf<ScriptFile>()

        val workspaceRefs = instances.values.filter { it.className == "Workspace" }.map { it.referent }.toSet()

        fun isUnderWorkspace(ref: Int): Boolean {
            var cur = ref
            var hops = 0
            while (cur >= 0 && hops < 48) {
                if (cur in workspaceRefs) return true
                cur = instances[cur]?.parentRef ?: -1
                hops++
            }
            return workspaceRefs.isEmpty()
        }

        val sortedInstances = instances.values.sortedBy { it.referent }
        for (inst in sortedInstances) {
            when (inst.className) {
                "Part", "WedgePart", "CornerWedgePart", "TrussPart", "SpawnLocation",
                "MeshPart", "UnionOperation", "Seat", "VehicleSeat", "Model", "Folder" -> {
                    if (isUnderWorkspace(inst.referent)) {
                        refToUuid[inst.referent] = UUID.randomUUID().toString()
                    }
                }
            }
        }

        // 1. Decode Workspace.Terrain SmoothGrid (exact Rustudio terrain.rs algorithm)
        val terrainInst = sortedInstances.firstOrNull {
            it.className == "Terrain" && it.smoothGrid != null && it.smoothGrid!!.isNotEmpty()
        }
        if (terrainInst != null) {
            val terrainFolderId = UUID.randomUUID().toString()
            val terrainParts = decodeSmoothGridToSceneObjects(
                bytes = terrainInst.smoothGrid!!,
                materialColors = terrainInst.materialColors,
                parentId = terrainFolderId
            )
            if (terrainParts.isNotEmpty()) {
                objects.add(
                    SceneObject(
                        id = terrainFolderId,
                        name = "Terrain",
                        className = SceneClassName.Folder,
                        parentId = null,
                        position = Vec3(),
                        size = Vec3(1f, 1f, 1f)
                    )
                )
                objects.addAll(terrainParts)
            }
        }

        // 2. Decode Workspace 3D Parts, Models, Folders & Scripts (up to 2,500 parts)
        var partCount = 0
        for (inst in sortedInstances) {
            when (inst.className) {
                "Script", "LocalScript", "ModuleScript" -> {
                    if (inst.source.isNotBlank() && scripts.size < 60) {
                        val sType = when (inst.className) {
                            "LocalScript" -> ScriptType.LocalScript
                            "ModuleScript" -> ScriptType.ModuleScript
                            else -> ScriptType.Script
                        }
                        scripts.add(
                            ScriptFile(
                                name = inst.name.ifBlank { inst.className },
                                type = sType,
                                content = inst.source
                            )
                        )
                    }
                }
                "Part", "WedgePart", "CornerWedgePart", "TrussPart", "SpawnLocation",
                "MeshPart", "UnionOperation", "Seat", "VehicleSeat", "Model", "Folder" -> {
                    val uuid = refToUuid[inst.referent] ?: continue
                    val isContainer = inst.className == "Model" || inst.className == "Folder"
                    if (!isContainer && partCount >= 2500) continue
                    if (!isContainer) partCount++

                    val sceneCls = when (inst.className) {
                        "SpawnLocation" -> SceneClassName.SpawnLocation
                        "WedgePart", "CornerWedgePart" -> SceneClassName.WedgePart
                        "Model" -> SceneClassName.Model
                        "Folder" -> SceneClassName.Folder
                        "Part" -> when (inst.shapeEnum) {
                            0 -> SceneClassName.SpherePart
                            2 -> SceneClassName.CylinderPart
                            else -> SceneClassName.Part
                        }
                        else -> SceneClassName.Part
                    }

                    val parentUuid = refToUuid[inst.parentRef]
                    objects.add(
                        SceneObject(
                            id = uuid,
                            name = inst.name.ifBlank { inst.className },
                            className = sceneCls,
                            parentId = parentUuid,
                            position = inst.pos,
                            size = if (isContainer) Vec3(1f, 1f, 1f) else Vec3(
                                inst.size.x.coerceAtLeast(0.1f),
                                inst.size.y.coerceAtLeast(0.1f),
                                inst.size.z.coerceAtLeast(0.1f)
                            ),
                            rotation = inst.rotDeg,
                            colorHex = inst.colorHex,
                            material = mapMaterialEnum(inst.materialEnum),
                            anchored = inst.anchored,
                            canCollide = inst.canCollide,
                            transparency = inst.transparency.coerceIn(0f, 1f)
                        )
                    )
                }
            }
        }

        require(objects.any { !it.className.isContainer }) {
            "No 3D parts/terrain (inst=${instances.size}, sstr=${sharedStrings.size}, grid=${terrainInst?.smoothGrid?.size ?: -1})"
        }

        if (scripts.isEmpty()) {
            scripts.add(
                ScriptFile(
                    name = "GameInit",
                    type = ScriptType.Script,
                    content = "-- Official Roblox Studio template: $templateName\nprint(\"$projectName loaded!\")\n"
                )
            )
        }

        CrabbyProject(
            name = projectName,
            template = templateName,
            accentHex = accentHex,
            objects = objects,
            scripts = scripts
        )
    }

    private fun parseSstrChunk(data: ByteArray, sharedStrings: MutableList<ByteArray>) {
        val b = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
        if (b.remaining() < 8) return
        /* version */ b.int
        val count = b.int
        for (i in 0 until count) {
            if (b.remaining() < 20) break
            b.position(b.position() + 16) // 16-byte MD5 hash
            val len = b.int
            if (len < 0 || len > b.remaining()) break
            val bytes = ByteArray(len)
            b.get(bytes)
            sharedStrings.add(bytes)
        }
    }

    private fun parseInstChunk(
        data: ByteArray,
        classToRefs: MutableMap<Int, IntArray>,
        instances: MutableMap<Int, RawInstance>
    ) {
        val b = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
        if (b.remaining() < 9) return
        val classId = b.int
        val nameLen = b.int
        if (nameLen < 0 || nameLen > b.remaining()) return
        val nameBytes = ByteArray(nameLen)
        b.get(nameBytes)
        val className = String(nameBytes, Charsets.UTF_8)
        if (b.remaining() < 5) return
        /* objectFormat */ b.get()
        val count = b.int
        if (count <= 0 || count * 4 > b.remaining()) return

        val refs = readInterleavedReferents(b, count)
        classToRefs[classId] = refs
        for (ref in refs) {
            instances[ref] = RawInstance(referent = ref, className = className, name = className)
        }
    }

    private fun parsePropChunk(
        data: ByteArray,
        classToRefs: Map<Int, IntArray>,
        instances: MutableMap<Int, RawInstance>,
        sharedStrings: List<ByteArray>
    ) {
        val b = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
        if (b.remaining() < 9) return
        val classId = b.int
        val refs = classToRefs[classId] ?: return
        val count = refs.size
        val propLen = b.int
        if (propLen < 0 || propLen > b.remaining()) return
        val propBytes = ByteArray(propLen)
        b.get(propBytes)
        val propName = String(propBytes, Charsets.UTF_8)
        if (!b.hasRemaining()) return
        val typeId = b.get().toInt() and 0xFF

        when (typeId) {
            0x01 -> { // String / BinaryString
                for (ref in refs) {
                    if (b.remaining() < 4) break
                    val len = b.int
                    if (len < 0 || len > b.remaining()) break
                    val sBytes = ByteArray(len)
                    b.get(sBytes)
                    val inst = instances[ref] ?: continue
                    when (propName) {
                        "SmoothGrid" -> inst.smoothGrid = sBytes
                        "MaterialColors" -> inst.materialColors = sBytes
                        "Name" -> inst.name = String(sBytes, Charsets.UTF_8)
                        "Source" -> inst.source = String(sBytes, Charsets.UTF_8)
                    }
                }
            }
            0x02 -> { // Bool
                if (b.remaining() < count) return
                for (ref in refs) {
                    val v = b.get().toInt() != 0
                    val inst = instances[ref] ?: continue
                    when (propName) {
                        "Anchored" -> inst.anchored = v
                        "CanCollide" -> inst.canCollide = v
                    }
                }
            }
            0x03 -> { // Int32
                val vals = readInterleavedInt32(b, count)
                for (i in 0 until min(count, vals.size)) {
                    val inst = instances[refs[i]] ?: continue
                    if (propName == "Material") inst.materialEnum = vals[i]
                    else if (propName == "shape" || propName == "Shape") inst.shapeEnum = vals[i]
                }
            }
            0x04 -> { // Float32
                val vals = readInterleavedRobloxFloat(b, count)
                for (i in 0 until min(count, vals.size)) {
                    val inst = instances[refs[i]] ?: continue
                    if (propName == "Transparency") inst.transparency = vals[i]
                }
            }
            0x0B -> { // BrickColor (interleaved uint32)
                val vals = readInterleavedRawUint32(b, count)
                if (propName == "BrickColor") {
                    for (i in 0 until min(count, vals.size)) {
                        val inst = instances[refs[i]] ?: continue
                        if (!inst.hasExplicitColor) {
                            inst.colorHex = brickColorToArgb(vals[i])
                        }
                    }
                }
            }
            0x0C -> { // Color3 (3 interleaved float streams)
                val rs = readInterleavedRobloxFloat(b, count)
                val gs = readInterleavedRobloxFloat(b, count)
                val bs = readInterleavedRobloxFloat(b, count)
                if (propName == "Color" || propName == "Color3") {
                    for (i in 0 until count) {
                        val r = (rs[i].coerceIn(0f, 1f) * 255f).toInt()
                        val g = (gs[i].coerceIn(0f, 1f) * 255f).toInt()
                        val bl = (bs[i].coerceIn(0f, 1f) * 255f).toInt()
                        instances[refs[i]]?.let {
                            it.colorHex = (0xFFL shl 24) or (r.toLong() shl 16) or (g.toLong() shl 8) or bl.toLong()
                            it.hasExplicitColor = true
                        }
                    }
                }
            }
            0x0E -> { // Vector3
                val xs = readInterleavedRobloxFloat(b, count)
                val ys = readInterleavedRobloxFloat(b, count)
                val zs = readInterleavedRobloxFloat(b, count)
                if (propName == "size" || propName == "Size") {
                    for (i in 0 until count) {
                        instances[refs[i]]?.size = Vec3(xs[i], ys[i], zs[i])
                    }
                }
            }
            0x10 -> { // CFrame
                val rotations = Array(count) { Vec3() }
                for (i in 0 until count) {
                    if (!b.hasRemaining()) break
                    val orientId = b.get().toInt() and 0xFF
                    if (orientId == 0) {
                        if (b.remaining() < 36) break
                        val r00 = b.float; val r01 = b.float; val r02 = b.float
                        val r10 = b.float; val r11 = b.float; val r12 = b.float
                        val r20 = b.float; val r21 = b.float; val r22 = b.float
                        rotations[i] = matrixToEulerDeg(r00, r01, r02, r10, r11, r12, r20, r21, r22)
                    } else {
                        rotations[i] = orientIdToEulerDeg(orientId)
                    }
                }
                val xs = readInterleavedRobloxFloat(b, count)
                val ys = readInterleavedRobloxFloat(b, count)
                val zs = readInterleavedRobloxFloat(b, count)
                if (propName == "CFrame") {
                    for (i in 0 until count) {
                        instances[refs[i]]?.let {
                            it.pos = Vec3(xs[i], ys[i], zs[i])
                            it.rotDeg = rotations[i]
                        }
                    }
                }
            }
            0x12 -> { // Enum (interleaved uint32)
                val vals = readInterleavedRawUint32(b, count)
                for (i in 0 until min(count, vals.size)) {
                    val inst = instances[refs[i]] ?: continue
                    if (propName == "Material") inst.materialEnum = vals[i]
                    else if (propName == "shape" || propName == "Shape") inst.shapeEnum = vals[i]
                }
            }
            0x1A -> { // Color3uint8
                if (b.remaining() < count * 3) return
                val rs = ByteArray(count); val gs = ByteArray(count); val bs = ByteArray(count)
                b.get(rs); b.get(gs); b.get(bs)
                if (propName == "Color3uint8") {
                    for (i in 0 until count) {
                        val r = rs[i].toInt() and 0xFF
                        val g = gs[i].toInt() and 0xFF
                        val bl = bs[i].toInt() and 0xFF
                        instances[refs[i]]?.let {
                            it.colorHex = (0xFFL shl 24) or (r.toLong() shl 16) or (g.toLong() shl 8) or bl.toLong()
                            it.hasExplicitColor = true
                        }
                    }
                }
            }
            0x1C -> { // SharedString (index into SSTR table)
                val vals = readInterleavedRawUint32(b, count)
                for (i in 0 until min(count, vals.size)) {
                    val blob = sharedStrings.getOrNull(vals[i]) ?: continue
                    val inst = instances[refs[i]] ?: continue
                    when (propName) {
                        "SmoothGrid" -> inst.smoothGrid = blob
                        "MaterialColors" -> inst.materialColors = blob
                    }
                }
            }
        }
    }

    private fun parsePrntChunk(data: ByteArray, instances: MutableMap<Int, RawInstance>) {
        val b = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
        if (b.remaining() < 5) return
        /* version */ b.get()
        val count = b.int
        if (count <= 0 || count * 8 > b.remaining()) return
        val children = readInterleavedReferents(b, count)
        val parents = readInterleavedReferents(b, count)
        for (i in 0 until count) {
            instances[children[i]]?.parentRef = parents[i]
        }
    }

    // ─── Rustudio-Ported Terrain.SmoothGrid Binary Decoder & 2D Greedy Merger ────

    private fun decodeSmoothGridToSceneObjects(
        bytes: ByteArray,
        materialColors: ByteArray?,
        parentId: String
    ): List<SceneObject> {
        if (bytes.size < 2) return emptyList()
        val version = bytes[0].toInt() and 0xFF
        if (version != 1) return emptyList()
        val exp = bytes[1].toInt() and 0xFF
        if (exp > 8) return emptyList()

        val edge = 1 shl exp
        val cells = edge * edge * edge
        val edgeMask = edge - 1
        var pos = 2
        val cur = IntArray(3)
        val cols = HashMap<Long, TerrainCol>(8192)
        var chunksRead = 0

        while (pos + 12 <= bytes.size && chunksRead < 512) {
            val d = IntArray(3)
            for (k in 0 until 4) {
                for (a in 0 until 3) {
                    d[a] = (d[a] shl 8) or (bytes[pos++].toInt() and 0xFF)
                }
            }
            cur[0] += d[0]
            cur[1] += d[1]
            cur[2] += d[2]
            val ox = cur[0] * edge
            val oy = cur[1] * edge
            val oz = cur[2] * edge

            var i = 0
            while (i < cells && pos < bytes.size) {
                val flag = bytes[pos++].toInt() and 0xFF
                val mat = flag and 0x3F
                val occ = if ((flag and 0x40) != 0) {
                    if (pos >= bytes.size) break
                    bytes[pos++].toInt() and 0xFF
                } else 255
                var n = 1
                if ((flag and 0x80) != 0) {
                    if (pos >= bytes.size) break
                    val c = bytes[pos++].toInt() and 0xFF
                    if (c == 0) {
                        if (pos < bytes.size) pos++ // shoreline water byte
                    } else {
                        n = c + 1
                    }
                }
                if (i + n > cells) break

                if (mat != 0 && occ > 0) {
                    var idx = i
                    val end = i + n
                    while (idx < end) {
                        val lx = idx and edgeMask
                        val lz = (idx shr exp) and edgeMask
                        val ly = idx shr (exp * 2)
                        val wx = ox + lx
                        val wy = oy + ly
                        val wz = oz + lz
                        val key = packXZ(wx, wz)
                        val col = cols.getOrPut(key) { TerrainCol() }
                        if (mat == 1) { // Water
                            if (wy > col.waterY) col.waterY = wy
                        } else {
                            if (wy > col.topY) {
                                col.topY = wy
                                col.topMat = mat
                            }
                            if (wy < col.minY) col.minY = wy
                        }
                        idx++
                    }
                }
                i += n
            }
            chunksRead++
        }

        if (cols.isEmpty()) return emptyList()

        // Find bounding box of decoded columns
        var minX = Int.MAX_VALUE; var maxX = Int.MIN_VALUE
        var minZ = Int.MAX_VALUE; var maxZ = Int.MIN_VALUE
        for (key in cols.keys) {
            val wx = (key shr 32).toInt()
            val wz = key.toInt()
            if (wx < minX) minX = wx
            if (wx > maxX) maxX = wx
            if (wz < minZ) minZ = wz
            if (wz > maxZ) maxZ = wz
        }

        val spanX = (maxX - minX + 1).coerceAtLeast(1)
        val spanZ = (maxZ - minZ + 1).coerceAtLeast(1)
        val step = when {
            spanX * spanZ > 120_000 -> 4
            spanX * spanZ > 36_000 -> 2
            else -> 1
        }
        val gw = (spanX + step - 1) / step
        val gh = (spanZ + step - 1) / step

        // Build compact 2D grids for solid terrain and water
        val solidTop = IntArray(gw * gh) { Int.MIN_VALUE }
        val solidMin = IntArray(gw * gh) { Int.MAX_VALUE }
        val solidMat = IntArray(gw * gh) { 0 }
        val waterTop = IntArray(gw * gh) { Int.MIN_VALUE }

        for ((key, col) in cols) {
            val wx = (key shr 32).toInt()
            val wz = key.toInt()
            val gx = (wx - minX) / step
            val gz = (wz - minZ) / step
            if (gx !in 0 until gw || gz !in 0 until gh) continue
            val gi = gz * gw + gx
            if (col.topY != Int.MIN_VALUE && col.topY > solidTop[gi]) {
                solidTop[gi] = col.topY
                solidMat[gi] = col.topMat
            }
            if (col.minY != Int.MAX_VALUE && col.minY < solidMin[gi]) {
                solidMin[gi] = col.minY
            }
            if (col.waterY != Int.MIN_VALUE && col.waterY > waterTop[gi]) {
                waterTop[gi] = col.waterY
            }
        }

        val voxelSize = 4f * step
        val slabs = mutableListOf<Pair<Int, SceneObject>>() // (area, SceneObject)

        // Greedy 2D rectangle merge for solid terrain columns
        val visited = BooleanArray(gw * gh)
        for (gz in 0 until gh) {
            for (gx in 0 until gw) {
                val gi = gz * gw + gx
                if (visited[gi] || solidTop[gi] == Int.MIN_VALUE) continue
                val tY = solidTop[gi]
                val mY = solidMin[gi].coerceAtLeast(tY - 12)
                val mat = solidMat[gi]

                var w = 1
                while (gx + w < gw) {
                    val ni = gz * gw + (gx + w)
                    if (visited[ni] || solidTop[ni] != tY || solidMat[ni] != mat) break
                    w++
                }
                var h = 1
                outer@ while (gz + h < gh) {
                    for (dx in 0 until w) {
                        val ni = (gz + h) * gw + (gx + dx)
                        if (visited[ni] || solidTop[ni] != tY || solidMat[ni] != mat) break@outer
                    }
                    h++
                }
                for (dz in 0 until h) {
                    for (dx in 0 until w) {
                        visited[(gz + dz) * gw + (gx + dx)] = true
                    }
                }

                val sizeX = w * voxelSize
                val sizeZ = h * voxelSize
                val sizeY = ((tY - mY + 1).coerceAtLeast(1)) * 4f
                val centerX = (minX + gx * step) * 4f + sizeX * 0.5f
                val centerZ = (minZ + gz * step) * 4f + sizeZ * 0.5f
                val topWorldY = (tY + 1) * 4f
                val centerY = topWorldY - sizeY * 0.5f

                val obj = SceneObject(
                    id = UUID.randomUUID().toString(),
                    name = "Terrain_${smoothGridMaterialName(mat)}",
                    className = SceneClassName.Part,
                    parentId = parentId,
                    position = Vec3(centerX, centerY, centerZ),
                    size = Vec3(sizeX, sizeY, sizeZ),
                    colorHex = smoothGridMaterialColor(mat, materialColors),
                    material = smoothGridToPartMaterial(mat),
                    anchored = true,
                    canCollide = true,
                    transparency = 0f
                )
                slabs.add(Pair(w * h, obj))
            }
        }

        // Greedy 2D rectangle merge for water surface
        val waterVisited = BooleanArray(gw * gh)
        for (gz in 0 until gh) {
            for (gx in 0 until gw) {
                val gi = gz * gw + gx
                if (waterVisited[gi] || waterTop[gi] == Int.MIN_VALUE) continue
                val wY = waterTop[gi]
                var w = 1
                while (gx + w < gw) {
                    val ni = gz * gw + (gx + w)
                    if (waterVisited[ni] || waterTop[ni] != wY) break
                    w++
                }
                var h = 1
                outerW@ while (gz + h < gh) {
                    for (dx in 0 until w) {
                        val ni = (gz + h) * gw + (gx + dx)
                        if (waterVisited[ni] || waterTop[ni] != wY) break@outerW
                    }
                    h++
                }
                for (dz in 0 until h) {
                    for (dx in 0 until w) {
                        waterVisited[(gz + dz) * gw + (gx + dx)] = true
                    }
                }
                val sizeX = w * voxelSize
                val sizeZ = h * voxelSize
                val centerX = (minX + gx * step) * 4f + sizeX * 0.5f
                val centerZ = (minZ + gz * step) * 4f + sizeZ * 0.5f
                val centerY = (wY + 1) * 4f - 2f
                val obj = SceneObject(
                    id = UUID.randomUUID().toString(),
                    name = "Terrain_Water",
                    className = SceneClassName.Part,
                    parentId = parentId,
                    position = Vec3(centerX, centerY, centerZ),
                    size = Vec3(sizeX, 4f, sizeZ),
                    colorHex = smoothGridMaterialColor(1, materialColors),
                    material = PartMaterial.Glass,
                    anchored = true,
                    canCollide = false,
                    transparency = 0.28f
                )
                slabs.add(Pair(w * h, obj))
            }
        }

        return slabs
            .sortedByDescending { it.first }
            .take(750)
            .map { it.second }
    }

    private fun packXZ(x: Int, z: Int): Long =
        (x.toLong() shl 32) or (z.toLong() and 0xFFFFFFFFL)

    private fun smoothGridMaterialName(m: Int): String = when (m) {
        1 -> "Water"
        2 -> "Grass"
        3 -> "Slate"
        4 -> "Concrete"
        5 -> "Brick"
        6 -> "Sand"
        7 -> "WoodPlanks"
        8 -> "Rock"
        9 -> "Glacier"
        10 -> "Snow"
        11 -> "Sandstone"
        12 -> "Mud"
        13 -> "Basalt"
        14 -> "Ground"
        15 -> "CrackedLava"
        16 -> "Asphalt"
        17 -> "Cobblestone"
        18 -> "Ice"
        19 -> "LeafyGrass"
        20 -> "Salt"
        21 -> "Limestone"
        22 -> "Pavement"
        else -> "Terrain"
    }

    private fun smoothGridMaterialColor(m: Int, customColors: ByteArray?): Long {
        if (customColors != null && m in 2..22 && customColors.size >= (m + 1) * 3) {
            val r = customColors[m * 3].toInt() and 0xFF
            val g = customColors[m * 3 + 1].toInt() and 0xFF
            val b = customColors[m * 3 + 2].toInt() and 0xFF
            if (r + g + b > 0) {
                return (0xFFL shl 24) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()
            }
        }
        // Exact Rustudio terrain.rs::material_color table
        return when (m) {
            1 -> 0xFF2C709E  // Water
            2 -> 0xFF628A3C  // Grass
            3 -> 0xFF404448  // Slate
            4 -> 0xFF807E79  // Concrete
            5 -> 0xFF8A4A36  // Brick
            6 -> 0xFFC6B684  // Sand
            7 -> 0xFF926C46  // WoodPlanks
            8 -> 0xFF68645E  // Rock
            9 -> 0xFF98C6D8  // Glacier
            10 -> 0xFFE8EDF2 // Snow
            11 -> 0xFFB07A54 // Sandstone
            12 -> 0xFF524030 // Mud
            13 -> 0xFF2E2B2D // Basalt
            14 -> 0xFF66543C // Ground
            15 -> 0xFFC45C2C // CrackedLava
            16 -> 0xFF48484A // Asphalt
            17 -> 0xFF746E66 // Cobblestone
            18 -> 0xFFA8CCE8 // Ice
            19 -> 0xFF709440 // LeafyGrass
            20 -> 0xFFD0CCC6 // Salt
            21 -> 0xFFCCC2A6 // Limestone
            22 -> 0xFF94948F // Pavement
            else -> 0xFF628A3C
        }
    }

    private fun smoothGridToPartMaterial(m: Int): PartMaterial = when (m) {
        1, 9, 18 -> PartMaterial.Glass
        2, 19 -> PartMaterial.Grass
        7 -> PartMaterial.Wood
        3, 4, 8, 12, 13, 14, 16, 17, 22 -> PartMaterial.Basalt
        10, 20, 21 -> PartMaterial.Marble
        15 -> PartMaterial.Neon
        else -> PartMaterial.SmoothPlastic
    }

    // ─── Binary Stream Decoders ──────────────────────────────────────────────────

    private fun readInterleavedRawUint32(b: ByteBuffer, count: Int): IntArray {
        if (count * 4 > b.remaining()) return IntArray(count)
        val raw = ByteArray(count * 4)
        b.get(raw)
        val out = IntArray(count)
        for (i in 0 until count) {
            val b0 = raw[i].toInt() and 0xFF
            val b1 = raw[count + i].toInt() and 0xFF
            val b2 = raw[count * 2 + i].toInt() and 0xFF
            val b3 = raw[count * 3 + i].toInt() and 0xFF
            out[i] = (b0 shl 24) or (b1 shl 16) or (b2 shl 8) or b3
        }
        return out
    }

    private fun readInterleavedInt32(b: ByteBuffer, count: Int): IntArray {
        val raw = readInterleavedRawUint32(b, count)
        for (i in raw.indices) {
            val u = raw[i]
            raw[i] = (u ushr 1) xor -(u and 1)
        }
        return raw
    }

    private fun readInterleavedReferents(b: ByteBuffer, count: Int): IntArray {
        val deltas = readInterleavedInt32(b, count)
        var acc = 0
        for (i in deltas.indices) {
            acc += deltas[i]
            deltas[i] = acc
        }
        return deltas
    }

    private fun readInterleavedRobloxFloat(b: ByteBuffer, count: Int): FloatArray {
        val raw = readInterleavedRawUint32(b, count)
        val out = FloatArray(count)
        for (i in 0 until count) {
            val v = raw[i]
            val ieee = (v ushr 1) or (v shl 31)
            out[i] = java.lang.Float.intBitsToFloat(ieee)
        }
        return out
    }

    private fun matrixToEulerDeg(
        r00: Float, r01: Float, r02: Float,
        r10: Float, r11: Float, r12: Float,
        r20: Float, r21: Float, r22: Float
    ): Vec3 {
        val sy = (-r12).coerceIn(-1f, 1f)
        val rx = Math.toDegrees(asin(sy.toDouble())).toFloat()
        return if (abs(abs(sy) - 1f) < 1e-4f) {
            val ry = Math.toDegrees(atan2((-r20).toDouble(), r00.toDouble())).toFloat()
            Vec3(rx, ry, 0f)
        } else {
            val ry = Math.toDegrees(atan2(r02.toDouble(), r22.toDouble())).toFloat()
            val rz = Math.toDegrees(atan2(r10.toDouble(), r11.toDouble())).toFloat()
            Vec3(rx, ry, rz)
        }
    }

    // Complete 24-orientation Roblox CFrame table
    private fun orientIdToEulerDeg(id: Int): Vec3 = when (id) {
        0x02 -> Vec3(0f, 0f, 0f)
        0x03 -> Vec3(90f, 0f, 0f)
        0x05 -> Vec3(0f, 180f, 180f)
        0x06 -> Vec3(-90f, 0f, 0f)
        0x07 -> Vec3(0f, 180f, 90f)
        0x09 -> Vec3(0f, 90f, 90f)
        0x0A -> Vec3(0f, 0f, 90f)
        0x0C -> Vec3(0f, -90f, 90f)
        0x0D -> Vec3(-90f, -90f, 0f)
        0x0E -> Vec3(0f, -90f, 0f)
        0x10 -> Vec3(90f, -90f, 0f)
        0x11 -> Vec3(0f, 90f, 180f)
        0x14 -> Vec3(0f, 180f, 0f)
        0x15 -> Vec3(-90f, 180f, 0f)
        0x17 -> Vec3(0f, 0f, 180f)
        0x18 -> Vec3(90f, 180f, 0f)
        0x19 -> Vec3(0f, 0f, -90f)
        0x1B -> Vec3(0f, -90f, -90f)
        0x1C -> Vec3(0f, 180f, -90f)
        0x1E -> Vec3(0f, 90f, -90f)
        0x1F -> Vec3(90f, 90f, 0f)
        0x20 -> Vec3(0f, 90f, 0f)
        0x22 -> Vec3(-90f, 90f, 0f)
        0x23 -> Vec3(0f, -90f, 180f)
        else -> Vec3(0f, 0f, 0f)
    }

    private fun brickColorToArgb(num: Int): Long = when (num) {
        1 -> 0xFFF2F3F3
        21 -> 0xFFC4281C
        23 -> 0xFF0D69AC
        24 -> 0xFFF5CD30
        26 -> 0xFF1B2A35
        28 -> 0xFF287F47
        37 -> 0xFF4B974B
        102 -> 0xFF6E99CA
        104 -> 0xFF6B327C
        106 -> 0xFFDA8541
        192 -> 0xFF694028
        194 -> 0xFFA3A2A5
        199 -> 0xFF635F62
        1001 -> 0xFFF8F8F8
        1002 -> 0xFFCDCDCD
        1003 -> 0xFF111111
        1004 -> 0xFFFF0000
        1010 -> 0xFF0000FF
        1020 -> 0xFF00FF00
        else -> 0xFFA3A2A5
    }

    private fun mapMaterialEnum(mat: Int): PartMaterial = when (mat) {
        256 -> PartMaterial.Plastic
        272 -> PartMaterial.SmoothPlastic
        288 -> PartMaterial.Neon
        512, 528 -> PartMaterial.Wood
        784 -> PartMaterial.Marble
        800, 816, 832 -> PartMaterial.Basalt
        1040, 1056, 1088 -> PartMaterial.Metal
        1280, 1284 -> PartMaterial.Grass
        1568 -> PartMaterial.Glass
        else -> PartMaterial.SmoothPlastic
    }

    /**
     * Pure-Kotlin LZ4 raw block decompressor for Roblox binary chunks.
     */
    private fun decompressLz4Block(src: ByteArray, dstLen: Int): ByteArray {
        val dst = ByteArray(dstLen.coerceAtLeast(0))
        var sp = 0
        var dp = 0
        while (sp < src.size && dp < dstLen) {
            val token = src[sp++].toInt() and 0xFF
            var litLen = token ushr 4
            if (litLen == 15) {
                while (sp < src.size) {
                    val add = src[sp++].toInt() and 0xFF
                    litLen += add
                    if (add != 255) break
                }
            }
            if (litLen > 0) {
                val copyLen = min(litLen, min(src.size - sp, dstLen - dp))
                System.arraycopy(src, sp, dst, dp, copyLen)
                sp += copyLen
                dp += copyLen
            }
            if (sp >= src.size || dp >= dstLen) break
            if (sp + 2 > src.size) break
            val offset = (src[sp].toInt() and 0xFF) or ((src[sp + 1].toInt() and 0xFF) shl 8)
            sp += 2
            if (offset <= 0 || offset > dp) break
            var matchLen = (token and 0x0F) + 4
            if ((token and 0x0F) == 15) {
                while (sp < src.size) {
                    val add = src[sp++].toInt() and 0xFF
                    matchLen += add
                    if (add != 255) break
                }
            }
            var mp = dp - offset
            val end = min(dp + matchLen, dstLen)
            while (dp < end) {
                dst[dp++] = dst[mp++]
            }
        }
        return dst
    }
}
