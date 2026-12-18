package com.crabby.studio.data.ai

import com.crabby.studio.data.model.PartMaterial
import com.crabby.studio.data.model.SceneClassName
import com.crabby.studio.data.model.SceneObject
import com.crabby.studio.data.model.Vec3
import java.util.UUID

enum class ForgeStyle(
    val label: String,
    val primaryHex: Long,
    val accentHex: Long,
    val surfaceHex: Long,
    val defaultMaterial: PartMaterial
) {
    CYBERPUNK("Cyberpunk", 0xFF1A142E, 0xFF00F0FF, 0xFF9B6BFF, PartMaterial.Neon),
    SCIFI("Sci-Fi", 0xFF1F2738, 0xFF5EE8B7, 0xFF4C8BFF, PartMaterial.Metal),
    AMETHYST("Amethyst", 0xFF241642, 0xFFCDB4FF, 0xFF9B6BFF, PartMaterial.SmoothPlastic),
    FANTASY("Fantasy", 0xFF4A3728, 0xFFFFC857, 0xFF6B5B95, PartMaterial.Wood),
    TACTICAL("Tactical", 0xFF23282D, 0xFFFF6B6B, 0xFF4E5968, PartMaterial.Basalt),
    MINIMAL("Minimal", 0xFF2B2D38, 0xFFE2E8F0, 0xFF94A3B8, PartMaterial.SmoothPlastic)
}

data class Forged3DModel(
    val name: String,
    val category: String,
    val style: ForgeStyle,
    val objects: List<SceneObject>,
    val optionalScriptName: String? = null,
    val optionalLuauScript: String? = null,
    val summary: String,
    val poweredBy: String = "Offline Procedural"
)

data class ForgedGuiElement(
    val label: String,
    val kind: String, // "bar", "button", "stat", "badge", "input"
    val valueText: String,
    val progress: Float? = null
)

data class ForgedGuiDesign(
    val name: String,
    val category: String,
    val style: ForgeStyle,
    val title: String,
    val subtitle: String,
    val elements: List<ForgedGuiElement>,
    val luauScript: String,
    val summary: String,
    val poweredBy: String = "Offline Procedural",
    val customAccentHex: Long? = null,
    val customBgHex: Long? = null
)

/**
 * 100% Free, On-Device Procedural 3D Model & High-Tech Roblox GUI Forge Engine.
 * Generates genuine multi-part Roblox SceneObject Models (.rbxlx ready) and runnable Luau ScreenGui LocalScripts.
 */
object CrabbyForgeEngine {

    private fun resolveColorOverride(prompt: String, fallback: Long): Long {
        val p = prompt.lowercase()
        return when {
            "cyan" in p || "aqua" in p -> 0xFF00F0FFL
            "red" in p || "crimson" in p || "lava" in p -> 0xFFFF4D6DL
            "green" in p || "emerald" in p || "toxic" in p -> 0xFF3EF29EL
            "gold" in p || "yellow" in p || "amber" in p -> 0xFFFFC857L
            "pink" in p || "magenta" in p -> 0xFFFF6EC7L
            "blue" in p || "ice" in p || "frost" in p -> 0xFF4C8BFFL
            "orange" in p || "fire" in p -> 0xFFFF8C42L
            "white" in p || "silver" in p -> 0xFFE6ECF5L
            "purple" in p || "violet" in p -> 0xFF9B6BFFL
            else -> fallback
        }
    }

    private fun cleanModelName(prompt: String, fallback: String): String {
        val words = prompt.trim()
            .replace(Regex("[^A-Za-z0-9 ]"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(3)
        if (words.isEmpty()) return fallback
        return words.joinToString("") { it.replaceFirstChar { c -> c.uppercase() } }
    }

    private fun part(
        name: String,
        parentId: String,
        className: SceneClassName = SceneClassName.Part,
        pos: Vec3,
        size: Vec3,
        rot: Vec3 = Vec3(),
        color: Long,
        mat: PartMaterial = PartMaterial.SmoothPlastic,
        transparency: Float = 0f,
        scale: Float = 1f
    ): SceneObject = SceneObject(
        name = name,
        className = className,
        parentId = parentId,
        position = Vec3(pos.x * scale, pos.y * scale, pos.z * scale),
        size = Vec3(size.x * scale, size.y * scale, size.z * scale),
        rotation = rot,
        colorHex = color,
        material = mat,
        anchored = true,
        canCollide = className != SceneClassName.PointLight,
        transparency = transparency
    )

    fun forge3DModel(
        prompt: String,
        style: ForgeStyle = ForgeStyle.CYBERPUNK,
        scale: Float = 1.0f,
        materialOverride: PartMaterial? = null,
        includeBehaviorScript: Boolean = true
    ): Forged3DModel {
        val p = prompt.lowercase()
        val accent = resolveColorOverride(prompt, style.accentHex)
        val body = style.primaryHex
        val secondary = style.surfaceHex
        val bodyMat = materialOverride ?: if (style == ForgeStyle.CYBERPUNK || style == ForgeStyle.SCIFI) PartMaterial.Metal else style.defaultMaterial
        val glowMat = PartMaterial.Neon

        val rootId = UUID.randomUUID().toString()

        return when {
            listOf("car", "hover", "vehicle", "ship", "jet", "speeder", "bike").any { it in p } -> {
                val modelName = cleanModelName(prompt, "CyberHoverCar")
                val root = SceneObject(id = rootId, name = modelName, className = SceneClassName.Model, position = Vec3(0f, 0f, 0f))
                val parts = listOf(
                    root,
                    part("ChassisCore", rootId, SceneClassName.Part, Vec3(0f, 2.0f, 0f), Vec3(5.2f, 1.1f, 10.5f), color = body, mat = bodyMat, scale = scale),
                    part("AeroNose", rootId, SceneClassName.WedgePart, Vec3(0f, 2.2f, -6.5f), Vec3(4.8f, 1.0f, 2.6f), color = secondary, mat = bodyMat, scale = scale),
                    part("GlassCanopy", rootId, SceneClassName.Part, Vec3(0f, 3.1f, -0.4f), Vec3(3.8f, 1.1f, 4.8f), color = accent, mat = PartMaterial.Glass, transparency = 0.35f, scale = scale),
                    part("RearSpoilerWing", rootId, SceneClassName.Part, Vec3(0f, 3.4f, 4.9f), Vec3(5.6f, 0.35f, 1.2f), color = body, mat = bodyMat, scale = scale),
                    part("SpoilerStrutL", rootId, SceneClassName.Part, Vec3(-2.1f, 2.8f, 4.8f), Vec3(0.35f, 1.1f, 0.7f), color = secondary, mat = bodyMat, scale = scale),
                    part("SpoilerStrutR", rootId, SceneClassName.Part, Vec3(2.1f, 2.8f, 4.8f), Vec3(0.35f, 1.1f, 0.7f), color = secondary, mat = bodyMat, scale = scale),
                    part("HoverPodFL", rootId, SceneClassName.CylinderPart, Vec3(-2.9f, 1.3f, -3.4f), Vec3(1.5f, 0.7f, 1.5f), color = accent, mat = glowMat, scale = scale),
                    part("HoverPodFR", rootId, SceneClassName.CylinderPart, Vec3(2.9f, 1.3f, -3.4f), Vec3(1.5f, 0.7f, 1.5f), color = accent, mat = glowMat, scale = scale),
                    part("HoverPodRL", rootId, SceneClassName.CylinderPart, Vec3(-2.9f, 1.3f, 3.4f), Vec3(1.5f, 0.7f, 1.5f), color = accent, mat = glowMat, scale = scale),
                    part("HoverPodRR", rootId, SceneClassName.CylinderPart, Vec3(2.9f, 1.3f, 3.4f), Vec3(1.5f, 0.7f, 1.5f), color = accent, mat = glowMat, scale = scale),
                    part("HeadlightBar", rootId, SceneClassName.Part, Vec3(0f, 2.0f, -7.85f), Vec3(4.2f, 0.35f, 0.3f), color = accent, mat = glowMat, scale = scale),
                    part("ThrusterGlow", rootId, SceneClassName.Part, Vec3(0f, 2.0f, 5.4f), Vec3(3.6f, 0.5f, 0.35f), color = accent, mat = glowMat, scale = scale)
                )
                Forged3DModel(
                    name = modelName,
                    category = "Vehicle / Hovercraft",
                    style = style,
                    objects = parts,
                    optionalScriptName = if (includeBehaviorScript) "${modelName}Hover" else null,
                    optionalLuauScript = if (includeBehaviorScript) """
-- Forged by Crabby Forge AI: Smooth Hover Animation
local RunService = game:GetService("RunService")
local model = workspace:WaitForChild("$modelName")
local basePivot = model:GetPivot()
local t = 0

RunService.Heartbeat:Connect(function(dt)
    t += dt * 2.4
    local offset = Vector3.new(0, math.sin(t) * 0.45, 0)
    model:PivotTo(basePivot + offset)
end)
                    """.trimIndent() else null,
                    summary = "Forged ${parts.size - 1}-part aerodynamic hovercraft with 4 neon pods, glass canopy, and rear wing."
                )
            }

            listOf("sword", "katana", "blade", "weapon", "axe", "staff", "laser", "gun").any { it in p } -> {
                val modelName = cleanModelName(prompt, "PlasmaKatana")
                val root = SceneObject(id = rootId, name = modelName, className = SceneClassName.Model, position = Vec3(0f, 0f, 0f))
                val parts = listOf(
                    root,
                    part("PommelCrystal", rootId, SceneClassName.SpherePart, Vec3(0f, 1.0f, 0f), Vec3(0.9f, 0.9f, 0.9f), color = accent, mat = glowMat, scale = scale),
                    part("GripHilt", rootId, SceneClassName.CylinderPart, Vec3(0f, 2.6f, 0f), Vec3(0.65f, 2.6f, 0.65f), color = body, mat = bodyMat, scale = scale),
                    part("CrossGuard", rootId, SceneClassName.Part, Vec3(0f, 4.1f, 0f), Vec3(3.2f, 0.55f, 1.1f), color = secondary, mat = PartMaterial.Metal, scale = scale),
                    part("GuardCore", rootId, SceneClassName.Part, Vec3(0f, 4.1f, 0f), Vec3(1.1f, 0.7f, 1.25f), color = accent, mat = glowMat, scale = scale),
                    part("BladeSpine", rootId, SceneClassName.Part, Vec3(-0.18f, 8.2f, 0f), Vec3(0.55f, 7.6f, 0.35f), color = body, mat = PartMaterial.Metal, scale = scale),
                    part("PlasmaEdge", rootId, SceneClassName.Part, Vec3(0.24f, 8.2f, 0f), Vec3(0.32f, 7.6f, 0.25f), color = accent, mat = glowMat, scale = scale),
                    part("BladeTip", rootId, SceneClassName.WedgePart, Vec3(0f, 12.9f, 0f), Vec3(0.85f, 1.9f, 0.35f), color = accent, mat = glowMat, scale = scale)
                )
                Forged3DModel(
                    name = modelName,
                    category = "Weapon / Melee",
                    style = style,
                    objects = parts,
                    optionalScriptName = if (includeBehaviorScript) "${modelName}Pulse" else null,
                    optionalLuauScript = if (includeBehaviorScript) """
-- Forged by Crabby Forge AI: Plasma Energy Pulse & Hitbox
local model = workspace:WaitForChild("$modelName")
local edge = model:FindFirstChild("PlasmaEdge")
local debounce = false

if edge and edge:IsA("BasePart") then
    edge.Touched:Connect(function(hit)
        if debounce then return end
        local hum = hit.Parent and hit.Parent:FindFirstChildOfClass("Humanoid")
        if hum then
            debounce = true
            hum:TakeDamage(25)
            task.wait(0.4)
            debounce = false
        end
    end)
end
                    """.trimIndent() else null,
                    summary = "Forged ${parts.size - 1}-part energy weapon with neon plasma edge, crossguard core, and damage script."
                )
            }

            listOf("portal", "gate", "teleporter", "stargate", "obby", "ring").any { it in p } -> {
                val modelName = cleanModelName(prompt, "HyperPortal")
                val root = SceneObject(id = rootId, name = modelName, className = SceneClassName.Model, position = Vec3(0f, 0f, 0f))
                val parts = listOf(
                    root,
                    part("BasePlatform", rootId, SceneClassName.Part, Vec3(0f, 0.6f, 0f), Vec3(10f, 1.2f, 5f), color = body, mat = bodyMat, scale = scale),
                    part("LeftPylon", rootId, SceneClassName.Part, Vec3(-4.0f, 5.2f, 0f), Vec3(1.5f, 8.2f, 2.0f), color = secondary, mat = bodyMat, scale = scale),
                    part("RightPylon", rootId, SceneClassName.Part, Vec3(4.0f, 5.2f, 0f), Vec3(1.5f, 8.2f, 2.0f), color = secondary, mat = bodyMat, scale = scale),
                    part("TopArch", rootId, SceneClassName.Part, Vec3(0f, 9.6f, 0f), Vec3(9.6f, 1.4f, 2.2f), color = body, mat = bodyMat, scale = scale),
                    part("PortalVortex", rootId, SceneClassName.Part, Vec3(0f, 5.2f, 0f), Vec3(6.4f, 7.6f, 0.35f), color = accent, mat = glowMat, transparency = 0.25f, scale = scale),
                    part("OrbitalCrystalL", rootId, SceneClassName.SpherePart, Vec3(-4.0f, 10.6f, 0f), Vec3(1.3f, 1.3f, 1.3f), color = accent, mat = glowMat, scale = scale),
                    part("OrbitalCrystalR", rootId, SceneClassName.SpherePart, Vec3(4.0f, 10.6f, 0f), Vec3(1.3f, 1.3f, 1.3f), color = accent, mat = glowMat, scale = scale),
                    part("RunicTrim", rootId, SceneClassName.Part, Vec3(0f, 1.25f, -2.2f), Vec3(8.5f, 0.25f, 0.4f), color = accent, mat = glowMat, scale = scale)
                )
                Forged3DModel(
                    name = modelName,
                    category = "Portal / Teleporter",
                    style = style,
                    objects = parts,
                    optionalScriptName = if (includeBehaviorScript) "${modelName}Teleport" else null,
                    optionalLuauScript = if (includeBehaviorScript) """
-- Forged by Crabby Forge AI: Portal Teleporter Script
local portal = workspace:WaitForChild("$modelName"):WaitForChild("PortalVortex")
local DESTINATION = Vector3.new(0, 12, -60)
local cooldown = {}

portal.Touched:Connect(function(hit)
    local char = hit.Parent
    local root = char and char:FindFirstChild("HumanoidRootPart")
    if root and not cooldown[char] then
        cooldown[char] = true
        root.CFrame = CFrame.new(DESTINATION)
        task.delay(1.5, function() cooldown[char] = nil end)
    end
end)
                    """.trimIndent() else null,
                    summary = "Forged ${parts.size - 1}-part energy portal with twin pylons, translucent vortex core, and teleport script."
                )
            }

            listOf("mech", "robot", "turret", "drone", "bot", "boss", "sentinel").any { it in p } -> {
                val modelName = cleanModelName(prompt, "CyberMech")
                val root = SceneObject(id = rootId, name = modelName, className = SceneClassName.Model, position = Vec3(0f, 0f, 0f))
                val parts = listOf(
                    root,
                    part("FootL", rootId, SceneClassName.Part, Vec3(-1.8f, 0.6f, 0f), Vec3(1.8f, 1.0f, 2.6f), color = body, mat = bodyMat, scale = scale),
                    part("FootR", rootId, SceneClassName.Part, Vec3(1.8f, 0.6f, 0f), Vec3(1.8f, 1.0f, 2.6f), color = body, mat = bodyMat, scale = scale),
                    part("LegL", rootId, SceneClassName.Part, Vec3(-1.8f, 2.8f, 0f), Vec3(1.3f, 3.6f, 1.4f), color = secondary, mat = bodyMat, scale = scale),
                    part("LegR", rootId, SceneClassName.Part, Vec3(1.8f, 2.8f, 0f), Vec3(1.3f, 3.6f, 1.4f), color = secondary, mat = bodyMat, scale = scale),
                    part("ArmoredTorso", rootId, SceneClassName.Part, Vec3(0f, 6.2f, 0f), Vec3(5.0f, 3.8f, 3.2f), color = body, mat = bodyMat, scale = scale),
                    part("ReactorCore", rootId, SceneClassName.SpherePart, Vec3(0f, 6.3f, -1.55f), Vec3(1.5f, 1.5f, 0.9f), color = accent, mat = glowMat, scale = scale),
                    part("HeadUnit", rootId, SceneClassName.Part, Vec3(0f, 8.9f, 0f), Vec3(2.4f, 1.8f, 2.2f), color = secondary, mat = bodyMat, scale = scale),
                    part("VisorOptic", rootId, SceneClassName.Part, Vec3(0f, 9.0f, -1.12f), Vec3(2.0f, 0.55f, 0.25f), color = accent, mat = glowMat, scale = scale),
                    part("CannonArmL", rootId, SceneClassName.CylinderPart, Vec3(-3.3f, 6.4f, -1.2f), Vec3(1.1f, 4.2f, 1.1f), rot = Vec3(90f, 0f, 0f), color = body, mat = PartMaterial.Metal, scale = scale),
                    part("CannonArmR", rootId, SceneClassName.CylinderPart, Vec3(3.3f, 6.4f, -1.2f), Vec3(1.1f, 4.2f, 1.1f), rot = Vec3(90f, 0f, 0f), color = body, mat = PartMaterial.Metal, scale = scale),
                    part("MuzzleGlowL", rootId, SceneClassName.SpherePart, Vec3(-3.3f, 6.4f, -3.3f), Vec3(0.75f, 0.75f, 0.75f), color = accent, mat = glowMat, scale = scale),
                    part("MuzzleGlowR", rootId, SceneClassName.SpherePart, Vec3(3.3f, 6.4f, -3.3f), Vec3(0.75f, 0.75f, 0.75f), color = accent, mat = glowMat, scale = scale)
                )
                Forged3DModel(
                    name = modelName,
                    category = "Mech / Turret",
                    style = style,
                    objects = parts,
                    optionalScriptName = if (includeBehaviorScript) "${modelName}Scan" else null,
                    optionalLuauScript = if (includeBehaviorScript) """
-- Forged by Crabby Forge AI: Sentinel Scanning Behavior
local RunService = game:GetService("RunService")
local mech = workspace:WaitForChild("$modelName")
local head = mech:FindFirstChild("HeadUnit")
local baseCFrame = head and head.CFrame
local t = 0

RunService.Heartbeat:Connect(function(dt)
    if not head or not baseCFrame then return end
    t += dt * 1.4
    head.CFrame = baseCFrame * CFrame.Angles(0, math.sin(t) * 0.6, 0)
end)
                    """.trimIndent() else null,
                    summary = "Forged ${parts.size - 1}-part combat mech with reactor core, glowing visor, and dual arm cannons."
                )
            }

            listOf("castle", "tower", "house", "base", "building", "fort", "city", "shop").any { it in p } -> {
                val modelName = cleanModelName(prompt, "CyberCitadel")
                val root = SceneObject(id = rootId, name = modelName, className = SceneClassName.Model, position = Vec3(0f, 0f, 0f))
                val parts = listOf(
                    root,
                    part("Foundation", rootId, SceneClassName.Part, Vec3(0f, 0.6f, 0f), Vec3(12f, 1.2f, 12f), color = body, mat = bodyMat, scale = scale),
                    part("TowerCore", rootId, SceneClassName.Part, Vec3(0f, 5.6f, 0f), Vec3(8.5f, 9.0f, 8.5f), color = secondary, mat = bodyMat, scale = scale),
                    part("PillarFL", rootId, SceneClassName.Part, Vec3(-4.5f, 6.0f, -4.5f), Vec3(1.6f, 10.0f, 1.6f), color = body, mat = bodyMat, scale = scale),
                    part("PillarFR", rootId, SceneClassName.Part, Vec3(4.5f, 6.0f, -4.5f), Vec3(1.6f, 10.0f, 1.6f), color = body, mat = bodyMat, scale = scale),
                    part("PillarRL", rootId, SceneClassName.Part, Vec3(-4.5f, 6.0f, 4.5f), Vec3(1.6f, 10.0f, 1.6f), color = body, mat = bodyMat, scale = scale),
                    part("PillarRR", rootId, SceneClassName.Part, Vec3(4.5f, 6.0f, 4.5f), Vec3(1.6f, 10.0f, 1.6f), color = body, mat = bodyMat, scale = scale),
                    part("RoofDeck", rootId, SceneClassName.Part, Vec3(0f, 10.6f, 0f), Vec3(10.8f, 1.0f, 10.8f), color = body, mat = bodyMat, scale = scale),
                    part("EnergyDoor", rootId, SceneClassName.Part, Vec3(0f, 3.2f, -4.35f), Vec3(3.0f, 4.4f, 0.4f), color = accent, mat = glowMat, transparency = 0.2f, scale = scale),
                    part("RoofBeacon", rootId, SceneClassName.SpherePart, Vec3(0f, 12.2f, 0f), Vec3(2.0f, 2.0f, 2.0f), color = accent, mat = glowMat, scale = scale)
                )
                Forged3DModel(
                    name = modelName,
                    category = "Architecture / Base",
                    style = style,
                    objects = parts,
                    optionalScriptName = null,
                    optionalLuauScript = null,
                    summary = "Forged ${parts.size - 1}-part fortified tower with 4 corner pillars, glowing entrance, and roof beacon."
                )
            }

            listOf("tree", "forest", "nature", "crystal", "island", "campfire", "rock").any { it in p } -> {
                val modelName = cleanModelName(prompt, "MysticCrystalTree")
                val root = SceneObject(id = rootId, name = modelName, className = SceneClassName.Model, position = Vec3(0f, 0f, 0f))
                val isCrystal = "crystal" in p
                val leafColor = if (isCrystal) accent else resolveColorOverride(prompt, 0xFF3E9B5FL)
                val leafMat = if (isCrystal) glowMat else PartMaterial.Grass
                val parts = listOf(
                    root,
                    part("GroundMound", rootId, SceneClassName.CylinderPart, Vec3(0f, 0.4f, 0f), Vec3(6.5f, 0.8f, 6.5f), color = body, mat = PartMaterial.Basalt, scale = scale),
                    part("MainTrunk", rootId, SceneClassName.CylinderPart, Vec3(0f, 4.0f, 0f), Vec3(1.8f, 6.8f, 1.8f), color = 0xFF5A3D2BL, mat = PartMaterial.Wood, scale = scale),
                    part("CanopyLower", rootId, SceneClassName.SpherePart, Vec3(0f, 8.2f, 0f), Vec3(6.5f, 4.2f, 6.5f), color = leafColor, mat = leafMat, scale = scale),
                    part("CanopyTop", rootId, SceneClassName.SpherePart, Vec3(0.4f, 10.6f, -0.3f), Vec3(4.6f, 3.6f, 4.6f), color = accent, mat = leafMat, scale = scale),
                    part("CrystalShard1", rootId, SceneClassName.WedgePart, Vec3(-2.4f, 1.6f, -1.6f), Vec3(1.1f, 2.4f, 1.1f), color = accent, mat = glowMat, scale = scale),
                    part("CrystalShard2", rootId, SceneClassName.WedgePart, Vec3(2.3f, 1.4f, 1.5f), Vec3(0.9f, 2.0f, 0.9f), color = accent, mat = glowMat, scale = scale)
                )
                Forged3DModel(
                    name = modelName,
                    category = "Environment / Nature",
                    style = style,
                    objects = parts,
                    summary = "Forged ${parts.size - 1}-part stylized tree with layered canopy and glowing crystal accents."
                )
            }

            else -> {
                val modelName = cleanModelName(prompt, "ForgeArtifact")
                val root = SceneObject(id = rootId, name = modelName, className = SceneClassName.Model, position = Vec3(0f, 0f, 0f))
                val parts = listOf(
                    root,
                    part("PedestalBase", rootId, SceneClassName.Part, Vec3(0f, 0.7f, 0f), Vec3(7.0f, 1.4f, 7.0f), color = body, mat = bodyMat, scale = scale),
                    part("MidTier", rootId, SceneClassName.Part, Vec3(0f, 2.0f, 0f), Vec3(5.0f, 1.2f, 5.0f), color = secondary, mat = bodyMat, scale = scale),
                    part("HoloCore", rootId, SceneClassName.SpherePart, Vec3(0f, 5.2f, 0f), Vec3(2.6f, 2.6f, 2.6f), color = accent, mat = glowMat, scale = scale),
                    part("FinNorth", rootId, SceneClassName.WedgePart, Vec3(0f, 4.6f, -2.8f), Vec3(1.0f, 3.8f, 1.4f), color = body, mat = bodyMat, scale = scale),
                    part("FinSouth", rootId, SceneClassName.WedgePart, Vec3(0f, 4.6f, 2.8f), Vec3(1.0f, 3.8f, 1.4f), rot = Vec3(0f, 180f, 0f), color = body, mat = bodyMat, scale = scale),
                    part("EnergyRingL", rootId, SceneClassName.Part, Vec3(-2.6f, 5.2f, 0f), Vec3(0.45f, 3.4f, 0.45f), color = accent, mat = glowMat, scale = scale),
                    part("EnergyRingR", rootId, SceneClassName.Part, Vec3(2.6f, 5.2f, 0f), Vec3(0.45f, 3.4f, 0.45f), color = accent, mat = glowMat, scale = scale)
                )
                Forged3DModel(
                    name = modelName,
                    category = "Custom 3D Prop",
                    style = style,
                    objects = parts,
                    optionalScriptName = if (includeBehaviorScript) "${modelName}Orbit" else null,
                    optionalLuauScript = if (includeBehaviorScript) """
-- Forged by Crabby Forge AI: Floating Core Rotation
local RunService = game:GetService("RunService")
local core = workspace:WaitForChild("$modelName"):WaitForChild("HoloCore")
local baseCFrame = core.CFrame
local t = 0

RunService.Heartbeat:Connect(function(dt)
    t += dt * 2.0
    core.CFrame = baseCFrame * CFrame.new(0, math.sin(t) * 0.4, 0) * CFrame.Angles(0, t, 0)
end)
                    """.trimIndent() else null,
                    summary = "Forged ${parts.size - 1}-part modular 3D artifact with glowing core and animated rotation script."
                )
            }
        }
    }

    private fun hexToRgbTuple(hex: Long): String {
        val r = (hex shr 16) and 0xFF
        val g = (hex shr 8) and 0xFF
        val b = hex and 0xFF
        return "$r, $g, $b"
    }

    fun forgeGui(
        prompt: String,
        style: ForgeStyle = ForgeStyle.CYBERPUNK,
        cornerRadius: Int = 14
    ): ForgedGuiDesign {
        val p = prompt.lowercase()
        val accentHex = resolveColorOverride(prompt, style.accentHex)
        val bgRgb = hexToRgbTuple(style.primaryHex)
        val accentRgb = hexToRgbTuple(accentHex)
        val guiName = cleanModelName(prompt, "ForgeHUD")

        return when {
            listOf("hud", "health", "hp", "combat", "stamina", "mana").any { it in p } -> {
                val elements = listOf(
                    ForgedGuiElement("HEALTH", "bar", "100 / 100", 0.86f),
                    ForgedGuiElement("SHIELD / STAMINA", "bar", "74 / 100", 0.74f),
                    ForgedGuiElement("DASH [Q]", "button", "READY"),
                    ForgedGuiElement("ULTIMATE [E]", "button", "85%")
                )
                val code = """
-- Forged by Crabby Forge GUI (${style.label} Combat HUD)
-- Place in StarterPlayerScripts as a LocalScript
local Players = game:GetService("Players")
local TweenService = game:GetService("TweenService")
local player = Players.LocalPlayer

local gui = Instance.new("ScreenGui")
gui.Name = "${guiName}_HUD"
gui.ResetOnSpawn = false
gui.Parent = player:WaitForChild("PlayerGui")

local container = Instance.new("Frame")
container.Size = UDim2.fromOffset(310, 118)
container.Position = UDim2.new(0, 24, 1, -142)
container.BackgroundColor3 = Color3.fromRGB($bgRgb)
container.BackgroundTransparency = 0.14
container.Parent = gui

local corner = Instance.new("UICorner")
corner.CornerRadius = UDim.new(0, $cornerRadius)
corner.Parent = container

local stroke = Instance.new("UIStroke")
stroke.Color = Color3.fromRGB($accentRgb)
stroke.Thickness = 1.6
stroke.Transparency = 0.25
stroke.Parent = container

local title = Instance.new("TextLabel")
title.Size = UDim2.new(1, -24, 0, 22)
title.Position = UDim2.fromOffset(14, 10)
title.BackgroundTransparency = 1
title.Text = "COMBAT TELEMETRY • LVL 12"
title.TextColor3 = Color3.fromRGB($accentRgb)
title.Font = Enum.Font.GothamBold
title.TextSize = 12
title.TextXAlignment = Enum.TextXAlignment.Left
title.Parent = container

local hpTrack = Instance.new("Frame")
hpTrack.Size = UDim2.new(1, -28, 0, 18)
hpTrack.Position = UDim2.fromOffset(14, 40)
hpTrack.BackgroundColor3 = Color3.fromRGB(18, 16, 28)
hpTrack.Parent = container
Instance.new("UICorner", hpTrack).CornerRadius = UDim.new(0, 8)

local hpFill = Instance.new("Frame")
hpFill.Size = UDim2.fromScale(1, 1)
hpFill.BackgroundColor3 = Color3.fromRGB($accentRgb)
hpFill.Parent = hpTrack
Instance.new("UICorner", hpFill).CornerRadius = UDim.new(0, 8)

local function bindCharacter(char)
    local hum = char:WaitForChild("Humanoid")
    local function update()
        local ratio = math.clamp(hum.Health / math.max(hum.MaxHealth, 1), 0, 1)
        TweenService:Create(hpFill, TweenInfo.new(0.22, Enum.EasingStyle.Quad), {
            Size = UDim2.fromScale(ratio, 1)
        }):Play()
    end
    hum.HealthChanged:Connect(update)
    update()
end

if player.Character then bindCharacter(player.Character) end
player.CharacterAdded:Connect(bindCharacter)
                """.trimIndent()
                ForgedGuiDesign(
                    name = "${guiName}HUD",
                    category = "Combat HUD",
                    style = style,
                    title = "COMBAT TELEMETRY",
                    subtitle = "Live Humanoid HP & Ability Dock",
                    elements = elements,
                    luauScript = code,
                    summary = "Generated animated ${style.label} Combat HUD with live Humanoid.HealthChanged tweening."
                )
            }

            listOf("shop", "store", "inventory", "crate", "buy", "coins").any { it in p } -> {
                val elements = listOf(
                    ForgedGuiElement("CREDITS", "badge", "2,450 CR"),
                    ForgedGuiElement("PLASMA BLADE", "button", "500 CR"),
                    ForgedGuiElement("JETPACK MK-II", "button", "1,200 CR"),
                    ForgedGuiElement("HYPER SHIELD", "button", "800 CR")
                )
                val code = """
-- Forged by Crabby Forge GUI (${style.label} Shop Modal)
-- Place in StarterPlayerScripts as a LocalScript
local Players = game:GetService("Players")
local TweenService = game:GetService("TweenService")
local player = Players.LocalPlayer

local gui = Instance.new("ScreenGui")
gui.Name = "${guiName}_Shop"
gui.ResetOnSpawn = false
gui.Parent = player:WaitForChild("PlayerGui")

local modal = Instance.new("Frame")
modal.Size = UDim2.fromOffset(420, 290)
modal.Position = UDim2.fromScale(0.5, 0.5)
modal.AnchorPoint = Vector2.new(0.5, 0.5)
modal.BackgroundColor3 = Color3.fromRGB($bgRgb)
modal.BackgroundTransparency = 0.08
modal.Parent = gui
Instance.new("UICorner", modal).CornerRadius = UDim.new(0, $cornerRadius)

local stroke = Instance.new("UIStroke", modal)
stroke.Color = Color3.fromRGB($accentRgb)
stroke.Thickness = 1.8

local header = Instance.new("TextLabel")
header.Size = UDim2.new(1, -24, 0, 36)
header.Position = UDim2.fromOffset(16, 12)
header.BackgroundTransparency = 1
header.Text = "CYBER ARMORY SHOP"
header.TextColor3 = Color3.fromRGB($accentRgb)
header.Font = Enum.Font.GothamBlack
header.TextSize = 18
header.TextXAlignment = Enum.TextXAlignment.Left
header.Parent = modal

local items = {
    { Name = "Plasma Blade", Price = 500 },
    { Name = "Jetpack MK-II", Price = 1200 },
    { Name = "Hyper Shield", Price = 800 },
}

for i, item in ipairs(items) do
    local btn = Instance.new("TextButton")
    btn.Size = UDim2.new(1, -32, 0, 56)
    btn.Position = UDim2.fromOffset(16, 58 + (i - 1) * 68)
    btn.BackgroundColor3 = Color3.fromRGB(28, 24, 44)
    btn.TextColor3 = Color3.fromRGB(240, 240, 255)
    btn.Font = Enum.Font.GothamBold
    btn.TextSize = 14
    btn.Text = item.Name .. "  —  " .. tostring(item.Price) .. " CR"
    btn.Parent = modal
    Instance.new("UICorner", btn).CornerRadius = UDim.new(0, 12)

    btn.MouseButton1Click:Connect(function()
        TweenService:Create(btn, TweenInfo.new(0.1), { BackgroundColor3 = Color3.fromRGB($accentRgb) }):Play()
        task.delay(0.18, function()
            TweenService:Create(btn, TweenInfo.new(0.2), { BackgroundColor3 = Color3.fromRGB(28, 24, 44) }):Play()
        end)
        print("Purchase requested:", item.Name)
    end)
end
                """.trimIndent()
                ForgedGuiDesign(
                    name = "${guiName}Shop",
                    category = "Shop / Store UI",
                    style = style,
                    title = "CYBER ARMORY SHOP",
                    subtitle = "Interactive Store Modal with Tween Feedback",
                    elements = elements,
                    luauScript = code,
                    summary = "Generated ${style.label} Shop Modal with 3 interactive item cards and click-feedback tweens."
                )
            }

            listOf("quest", "mission", "objective", "task", "tracker").any { it in p } -> {
                val elements = listOf(
                    ForgedGuiElement("ACTIVE MISSION", "badge", "SECTOR 04"),
                    ForgedGuiElement("Collect Energy Cores", "bar", "3 / 5", 0.6f),
                    ForgedGuiElement("TRACK WAYPOINT", "button", "ACTIVE")
                )
                val code = """
-- Forged by Crabby Forge GUI (${style.label} Quest Tracker)
local Players = game:GetService("Players")
local player = Players.LocalPlayer

local gui = Instance.new("ScreenGui")
gui.Name = "${guiName}_QuestTracker"
gui.ResetOnSpawn = false
gui.Parent = player:WaitForChild("PlayerGui")

local panel = Instance.new("Frame")
panel.Size = UDim2.fromOffset(270, 130)
panel.Position = UDim2.new(1, -290, 0, 24)
panel.BackgroundColor3 = Color3.fromRGB($bgRgb)
panel.BackgroundTransparency = 0.14
panel.Parent = gui
Instance.new("UICorner", panel).CornerRadius = UDim.new(0, $cornerRadius)

local stroke = Instance.new("UIStroke", panel)
stroke.Color = Color3.fromRGB($accentRgb)
stroke.Thickness = 1.5

local title = Instance.new("TextLabel")
title.Size = UDim2.new(1, -20, 0, 24)
title.Position = UDim2.fromOffset(12, 10)
title.BackgroundTransparency = 1
title.Text = "ACTIVE MISSION • +500 XP"
title.TextColor3 = Color3.fromRGB($accentRgb)
title.Font = Enum.Font.GothamBold
title.TextSize = 12
title.TextXAlignment = Enum.TextXAlignment.Left
title.Parent = panel

local desc = Instance.new("TextLabel")
desc.Size = UDim2.new(1, -20, 0, 38)
desc.Position = UDim2.fromOffset(12, 36)
desc.BackgroundTransparency = 1
desc.Text = "Collect 5 Energy Cores across Sector 04"
desc.TextWrapped = true
desc.TextColor3 = Color3.fromRGB(235, 235, 250)
desc.Font = Enum.Font.Gotham
desc.TextSize = 13
desc.TextXAlignment = Enum.TextXAlignment.Left
desc.Parent = panel
                """.trimIndent()
                ForgedGuiDesign(
                    name = "${guiName}Quest",
                    category = "Quest Tracker",
                    style = style,
                    title = "MISSION TRACKER",
                    subtitle = "Top-Right HUD Objective Card",
                    elements = elements,
                    luauScript = code,
                    summary = "Generated top-right ${style.label} Quest Tracker HUD with progress bar and XP header."
                )
            }

            else -> {
                val cleanTitle = prompt.trim().ifBlank { "CRABBY SYSTEM PANEL" }.uppercase().take(26)
                val elements = listOf(
                    ForgedGuiElement("STATUS", "badge", "ONLINE"),
                    ForgedGuiElement("POWER LEVEL", "bar", "92%", 0.92f),
                    ForgedGuiElement("ACTIVATE MODULE", "button", "EXECUTE"),
                    ForgedGuiElement("SETTINGS", "button", "OPEN")
                )
                val code = """
-- Forged by Crabby Forge GUI ($cleanTitle)
-- Place in StarterPlayerScripts as a LocalScript
local Players = game:GetService("Players")
local TweenService = game:GetService("TweenService")
local player = Players.LocalPlayer

local gui = Instance.new("ScreenGui")
gui.Name = "${guiName}_GUI"
gui.ResetOnSpawn = false
gui.Parent = player:WaitForChild("PlayerGui")

local frame = Instance.new("Frame")
frame.Size = UDim2.fromOffset(360, 210)
frame.Position = UDim2.fromScale(0.5, 0.5)
frame.AnchorPoint = Vector2.new(0.5, 0.5)
frame.BackgroundColor3 = Color3.fromRGB($bgRgb)
frame.BackgroundTransparency = 0.12
frame.Parent = gui
Instance.new("UICorner", frame).CornerRadius = UDim.new(0, $cornerRadius)

local stroke = Instance.new("UIStroke", frame)
stroke.Color = Color3.fromRGB($accentRgb)
stroke.Thickness = 1.6

local title = Instance.new("TextLabel")
title.Size = UDim2.new(1, -24, 0, 34)
title.Position = UDim2.fromOffset(14, 12)
title.BackgroundTransparency = 1
title.Text = "$cleanTitle"
title.TextColor3 = Color3.fromRGB($accentRgb)
title.Font = Enum.Font.GothamBlack
title.TextSize = 16
title.TextXAlignment = Enum.TextXAlignment.Left
title.Parent = frame

local actionBtn = Instance.new("TextButton")
actionBtn.Size = UDim2.new(1, -28, 0, 46)
actionBtn.Position = UDim2.new(0, 14, 1, -60)
actionBtn.BackgroundColor3 = Color3.fromRGB($accentRgb)
actionBtn.TextColor3 = Color3.fromRGB(12, 10, 20)
actionBtn.Font = Enum.Font.GothamBold
actionBtn.TextSize = 14
actionBtn.Text = "ACTIVATE MODULE"
actionBtn.Parent = frame
Instance.new("UICorner", actionBtn).CornerRadius = UDim.new(0, 12)

actionBtn.MouseButton1Click:Connect(function()
    TweenService:Create(frame, TweenInfo.new(0.2, Enum.EasingStyle.Back), {
        Size = UDim2.fromOffset(372, 218)
    }):Play()
    task.delay(0.22, function()
        TweenService:Create(frame, TweenInfo.new(0.2), {
            Size = UDim2.fromOffset(360, 210)
        }):Play()
    end)
end)
                """.trimIndent()
                ForgedGuiDesign(
                    name = "${guiName}GUI",
                    category = "High-Tech Interface",
                    style = style,
                    title = cleanTitle,
                    subtitle = "${style.label} Animated ScreenGui",
                    elements = elements,
                    luauScript = code,
                    summary = "Generated custom ${style.label} ScreenGui LocalScript with TweenService interactions."
                )
            }
        }
    }
}
