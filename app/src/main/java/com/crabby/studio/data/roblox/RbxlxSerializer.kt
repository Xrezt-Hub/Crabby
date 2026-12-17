package com.crabby.studio.data.roblox

import android.util.Xml
import com.crabby.studio.data.model.CrabbyProject
import com.crabby.studio.data.model.PartMaterial
import com.crabby.studio.data.model.SceneClassName
import com.crabby.studio.data.model.SceneObject
import com.crabby.studio.data.model.ScriptFile
import com.crabby.studio.data.model.ScriptType
import com.crabby.studio.data.model.Vec3
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import kotlin.math.cos
import kotlin.math.sin

/**
 * Native Roblox Studio XML (.rbxlx / .rbxmx) exporter and importer.
 * Produces genuine Roblox Studio place XML that opens directly in Roblox Studio Desktop.
 */
object RbxlxSerializer {

    fun exportToRbxlx(project: CrabbyProject): String {
        val sb = StringBuilder()
        sb.appendLine("""<roblox xmlns:xmime="http://www.w3.org/2005/05/xmlmime" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xsi:noNamespaceSchemaLocation="http://www.roblox.com/roblox.xsd" version="4">""")
        sb.appendLine("  <Meta name=\"ExplicitAutoJoints\">true</Meta>")
        sb.appendLine("  <External>null</External>")
        sb.appendLine("  <External>nil</External>")

        // Workspace
        sb.appendLine("  <Item class=\"Workspace\" referent=\"RBX_WORKSPACE\">")
        sb.appendLine("    <Properties>")
        sb.appendLine("      <string name=\"Name\">Workspace</string>")
        sb.appendLine("    </Properties>")

        val workspaceObjects = project.objects.filter { it.serviceRoot == "Workspace" }
        val topLevelWorkspace = workspaceObjects.filter { it.parentId == null }
        for (obj in topLevelWorkspace) {
            appendSceneObject(sb, obj, workspaceObjects, indent = "    ")
        }

        // Export terrain heightmap cells as a clean CrabbyTerrain folder of parts for Studio fidelity
        if (project.terrain.any { it.height > 0.05f }) {
            sb.appendLine("    <Item class=\"Folder\" referent=\"RBX_CRABBY_TERRAIN\">")
            sb.appendLine("      <Properties><string name=\"Name\">CrabbyTerrain</string></Properties>")
            project.terrain.filter { it.height > 0.05f }.forEachIndexed { idx, cell ->
                val wx = cell.gridX * 4f
                val wz = cell.gridZ * 4f
                val h = cell.height.coerceAtLeast(0.5f)
                sb.appendLine("      <Item class=\"Part\" referent=\"RBX_TERRAIN_$idx\">")
                sb.appendLine("        <Properties>")
                sb.appendLine("          <string name=\"Name\">Terrain_${cell.gridX}_${cell.gridZ}</string>")
                sb.appendLine("          <bool name=\"Anchored\">true</bool>")
                sb.appendLine("          <bool name=\"CanCollide\">true</bool>")
                sb.appendLine("          <Color3uint8 name=\"Color3uint8\">${cell.material.colorHex and 0xFFFFFF}</Color3uint8>")
                sb.appendLine(formatCFrame(Vec3(wx, h / 2f, wz), Vec3(0f, 0f, 0f), "          "))
                sb.appendLine("          <Vector3 name=\"size\"><X>4</X><Y>$h</Y><Z>4</Z></Vector3>")
                sb.appendLine("        </Properties>")
                sb.appendLine("      </Item>")
            }
            sb.appendLine("    </Item>")
        }

        sb.appendLine("  </Item>")

        // ServerScriptService
        sb.appendLine("  <Item class=\"ServerScriptService\" referent=\"RBX_SSS\">")
        sb.appendLine("    <Properties><string name=\"Name\">ServerScriptService</string></Properties>")
        project.scripts.filter { it.type == ScriptType.Script }.forEach { script ->
            appendScript(sb, script, "    ")
        }
        sb.appendLine("  </Item>")

        // ReplicatedStorage
        sb.appendLine("  <Item class=\"ReplicatedStorage\" referent=\"RBX_REP\">")
        sb.appendLine("    <Properties><string name=\"Name\">ReplicatedStorage</string></Properties>")
        project.scripts.filter { it.type == ScriptType.ModuleScript }.forEach { script ->
            appendScript(sb, script, "    ")
        }
        sb.appendLine("  </Item>")

        // StarterPlayer -> StarterPlayerScripts
        sb.appendLine("  <Item class=\"StarterPlayer\" referent=\"RBX_SP\">")
        sb.appendLine("    <Properties><string name=\"Name\">StarterPlayer</string></Properties>")
        sb.appendLine("    <Item class=\"StarterPlayerScripts\" referent=\"RBX_SPS\">")
        sb.appendLine("      <Properties><string name=\"Name\">StarterPlayerScripts</string></Properties>")
        project.scripts.filter { it.type == ScriptType.LocalScript }.forEach { script ->
            appendScript(sb, script, "      ")
        }
        sb.appendLine("    </Item>")
        sb.appendLine("  </Item>")

        sb.appendLine("</roblox>")
        return sb.toString()
    }

    private fun appendSceneObject(
        sb: StringBuilder,
        obj: SceneObject,
        allObjects: List<SceneObject>,
        indent: String
    ) {
        val robloxClass = when (obj.className) {
            SceneClassName.SpherePart, SceneClassName.CylinderPart -> "Part"
            else -> obj.className.name
        }
        sb.appendLine("$indent<Item class=\"$robloxClass\" referent=\"RBX_${obj.id.take(8)}\">")
        sb.appendLine("$indent  <Properties>")
        sb.appendLine("$indent    <string name=\"Name\">${escapeXml(obj.name)}</string>")
        if (!obj.className.isContainer && obj.className != SceneClassName.PointLight) {
            sb.appendLine("$indent    <bool name=\"Anchored\">${obj.anchored}</bool>")
            sb.appendLine("$indent    <bool name=\"CanCollide\">${obj.canCollide}</bool>")
            sb.appendLine("$indent    <float name=\"Transparency\">${obj.transparency}</float>")
            sb.appendLine("$indent    <Color3uint8 name=\"Color3uint8\">${obj.colorHex and 0xFFFFFF}</Color3uint8>")
            sb.appendLine(formatCFrame(obj.position, obj.rotation, "$indent    "))
            sb.appendLine("$indent    <Vector3 name=\"size\"><X>${obj.size.x}</X><Y>${obj.size.y}</Y><Z>${obj.size.z}</Z></Vector3>")
            if (obj.className == SceneClassName.SpherePart) {
                sb.appendLine("$indent    <token name=\"shape\">0</token>")
            } else if (obj.className == SceneClassName.CylinderPart) {
                sb.appendLine("$indent    <token name=\"shape\">2</token>")
            }
        }
        sb.appendLine("$indent  </Properties>")
        val children = allObjects.filter { it.parentId == obj.id }
        for (child in children) {
            appendSceneObject(sb, child, allObjects, "$indent  ")
        }
        sb.appendLine("$indent</Item>")
    }

    private fun appendScript(sb: StringBuilder, script: ScriptFile, indent: String) {
        sb.appendLine("$indent<Item class=\"${script.type.name}\" referent=\"RBX_SCR_${script.id.take(8)}\">")
        sb.appendLine("$indent  <Properties>")
        sb.appendLine("$indent    <string name=\"Name\">${escapeXml(script.name)}</string>")
        sb.appendLine("$indent    <ProtectedString name=\"Source\"><![CDATA[${script.content.replace("]]>", "]]]]><![CDATA[>")}]]></ProtectedString>")
        sb.appendLine("$indent  </Properties>")
        sb.appendLine("$indent</Item>")
    }

    private fun formatCFrame(pos: Vec3, rotDeg: Vec3, indent: String): String {
        val rx = Math.toRadians(rotDeg.x.toDouble())
        val ry = Math.toRadians(rotDeg.y.toDouble())
        val rz = Math.toRadians(rotDeg.z.toDouble())
        val cx = cos(rx); val sx = sin(rx)
        val cy = cos(ry); val sy = sin(ry)
        val cz = cos(rz); val sz = sin(rz)

        val r00 = (cy * cz).toFloat()
        val r01 = (-cy * sz).toFloat()
        val r02 = sy.toFloat()
        val r10 = (sx * sy * cz + cx * sz).toFloat()
        val r11 = (-sx * sy * sz + cx * cz).toFloat()
        val r12 = (-sx * cy).toFloat()
        val r20 = (-cx * sy * cz + sx * sz).toFloat()
        val r21 = (cx * sy * sz + sx * cz).toFloat()
        val r22 = (cx * cy).toFloat()

        return """$indent<CoordinateFrame name="CFrame">
$indent  <X>${pos.x}</X><Y>${pos.y}</Y><Z>${pos.z}</Z>
$indent  <R00>$r00</R00><R01>$r01</R01><R02>$r02</R02>
$indent  <R10>$r10</R10><R11>$r11</R11><R12>$r12</R12>
$indent  <R20>$r20</R20><R21>$r21</R21><R22>$r22</R22>
$indent</CoordinateFrame>"""
    }

    fun importFromRbxlx(xmlContent: String, projectName: String): CrabbyProject {
        val objects = mutableListOf<SceneObject>()
        val scripts = mutableListOf<ScriptFile>()

        try {
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(StringReader(xmlContent))

            val classStack = ArrayDeque<String>()
            var currentItemClass: String? = null
            var currentName = "ImportedPart"
            var currentSource = ""
            var posX = 0f; var posY = 2f; var posZ = 0f
            var sizeX = 4f; var sizeY = 2f; var sizeZ = 4f
            var colorHex = 0xFF9B6BFFL
            var anchored = true
            var canCollide = true
            var transparency = 0f
            var activeVectorTarget = ""

            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        when (parser.name) {
                            "Item" -> {
                                val cls = parser.getAttributeValue(null, "class") ?: ""
                                classStack.addLast(cls)
                                currentItemClass = cls
                                currentName = cls.ifBlank { "Part" }
                                currentSource = ""
                                posX = 0f; posY = 2f; posZ = 0f
                                sizeX = 4f; sizeY = 2f; sizeZ = 4f
                                colorHex = 0xFF9B6BFFL
                                anchored = true
                                canCollide = true
                                transparency = 0f
                            }
                            "string" -> {
                                if (parser.getAttributeValue(null, "name") == "Name") {
                                    currentName = parser.nextText().ifBlank { currentName }
                                }
                            }
                            "ProtectedString" -> {
                                if (parser.getAttributeValue(null, "name") == "Source") {
                                    currentSource = parser.nextText()
                                }
                            }
                            "bool" -> {
                                val attr = parser.getAttributeValue(null, "name")
                                val v = parser.nextText().equals("true", ignoreCase = true)
                                if (attr == "Anchored") anchored = v
                                if (attr == "CanCollide") canCollide = v
                            }
                            "float" -> {
                                if (parser.getAttributeValue(null, "name") == "Transparency") {
                                    transparency = parser.nextText().toFloatOrNull() ?: 0f
                                }
                            }
                            "Color3uint8" -> {
                                val raw = parser.nextText().toLongOrNull()
                                if (raw != null) {
                                    colorHex = 0xFF000000L or (raw and 0xFFFFFFL)
                                }
                            }
                            "CoordinateFrame" -> {
                                if (parser.getAttributeValue(null, "name") == "CFrame") {
                                    activeVectorTarget = "CFrame"
                                }
                            }
                            "Vector3" -> {
                                if (parser.getAttributeValue(null, "name") == "size") {
                                    activeVectorTarget = "size"
                                }
                            }
                            "X", "Y", "Z" -> {
                                val coord = parser.name
                                val value = parser.nextText().toFloatOrNull()
                                if (value != null) {
                                    when (activeVectorTarget) {
                                        "CFrame" -> when (coord) {
                                            "X" -> posX = value
                                            "Y" -> posY = value
                                            "Z" -> posZ = value
                                        }
                                        "size" -> when (coord) {
                                            "X" -> sizeX = value.coerceAtLeast(0.2f)
                                            "Y" -> sizeY = value.coerceAtLeast(0.2f)
                                            "Z" -> sizeZ = value.coerceAtLeast(0.2f)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        when (parser.name) {
                            "CoordinateFrame", "Vector3" -> activeVectorTarget = ""
                            "Properties" -> {
                                when (currentItemClass) {
                                    "Part", "WedgePart", "SpawnLocation", "Model", "Folder" -> {
                                        val mapped = when (currentItemClass) {
                                            "WedgePart" -> SceneClassName.WedgePart
                                            "SpawnLocation" -> SceneClassName.SpawnLocation
                                            "Model" -> SceneClassName.Model
                                            "Folder" -> SceneClassName.Folder
                                            else -> SceneClassName.Part
                                        }
                                        objects.add(
                                            SceneObject(
                                                name = currentName,
                                                className = mapped,
                                                position = Vec3(posX, posY, posZ),
                                                size = Vec3(sizeX, sizeY, sizeZ),
                                                colorHex = colorHex,
                                                material = PartMaterial.SmoothPlastic,
                                                anchored = anchored,
                                                canCollide = canCollide,
                                                transparency = transparency
                                            )
                                        )
                                    }
                                    "Script", "LocalScript", "ModuleScript" -> {
                                        val sType = when (currentItemClass) {
                                            "LocalScript" -> ScriptType.LocalScript
                                            "ModuleScript" -> ScriptType.ModuleScript
                                            else -> ScriptType.Script
                                        }
                                        scripts.add(
                                            ScriptFile(
                                                name = currentName,
                                                type = sType,
                                                content = currentSource
                                            )
                                        )
                                    }
                                }
                            }
                            "Item" -> {
                                if (classStack.isNotEmpty()) classStack.removeLast()
                                currentItemClass = classStack.lastOrNull()
                            }
                        }
                    }
                }
                eventType = parser.next()
            }
        } catch (_: Exception) {
            // Fallback handled below if XML had minimal structure
        }

        if (objects.isEmpty()) {
            objects.add(
                SceneObject(
                    name = "Baseplate",
                    className = SceneClassName.Part,
                    position = Vec3(0f, -1f, 0f),
                    size = Vec3(32f, 2f, 32f),
                    colorHex = 0xFF2B2440L
                )
            )
        }
        if (scripts.isEmpty()) {
            scripts.add(
                ScriptFile(
                    name = "ImportedMain",
                    type = ScriptType.Script,
                    content = "-- Imported into Crabby Studio\nprint(\"Loaded $projectName\")\n"
                )
            )
        }

        return CrabbyProject(
            name = projectName,
            description = "Imported from Roblox XML (.rbxlx/.rbxmx)",
            template = "Imported",
            objects = objects,
            scripts = scripts
        )
    }

    private fun escapeXml(input: String): String = input
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
