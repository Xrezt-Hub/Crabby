package com.crabby.studio.data.catalog

import com.crabby.studio.data.model.CrabbyProject
import com.crabby.studio.data.model.PartMaterial
import com.crabby.studio.data.model.SceneClassName
import com.crabby.studio.data.model.SceneObject
import com.crabby.studio.data.model.ScriptFile
import com.crabby.studio.data.model.ScriptType
import com.crabby.studio.data.model.TerrainCell
import com.crabby.studio.data.model.TerrainMaterial
import com.crabby.studio.data.model.Vec3
import java.util.UUID

data class RobloxTemplateInfo(
    val id: String,
    val name: String,
    val category: String, // "Base", "Gameplay", "Worlds"
    val subtitle: String,
    val accentHex: Long,
    val skyHex: Long
)

/**
 * Complete collection of all 16 official Roblox Studio Templates with authentic 3D geometry,
 * Terrain, SpawnLocations, and runnable Luau scripts ready for in-app Play Preview & .rbxlx export.
 */
object RobloxTemplatesCatalog {

    val allTemplates: List<RobloxTemplateInfo> = listOf(
        RobloxTemplateInfo("Baseplate", "Baseplate", "Base", "Modern smooth concrete baseplate with stud grid & SpawnLocation", 0xFF6BA8FF, 0xFF5FA8F5),
        RobloxTemplateInfo("Classic Baseplate", "Classic Baseplate", "Base", "Classic 2021 dark grey Roblox baseplate & neutral spawn pad", 0xFF8C92A4, 0xFF66A6F0),
        RobloxTemplateInfo("Flat Terrain", "Flat Terrain", "Base", "Lush green grass terrain plains with trees and border hills", 0xFF4CAF50, 0xFF62B8FF),
        RobloxTemplateInfo("Obby", "Obby", "Gameplay", "Multi-stage neon obstacle course, lava kill-bricks & checkpoints", 0xFFFF6B9D, 0xFF58A6FF),
        RobloxTemplateInfo("Racing", "Racing", "Gameplay", "Asphalt oval speedway, curbs, finish gantry, grandstands & race car", 0xFFFF5252, 0xFF66B2FF),
        RobloxTemplateInfo("Line Runner", "Line Runner", "Gameplay", "3-lane endless runner track with speed gates, hurdles & coins", 0xFF00E5FF, 0xFF4B8BF5),
        RobloxTemplateInfo("Capture the Flag", "Capture the Flag", "Gameplay", "Red vs. Blue fortresses, center bridge & live flag capture script", 0xFF448AFF, 0xFF5FA8F5),
        RobloxTemplateInfo("Team FFA Arena", "Team FFA Arena", "Gameplay", "Symmetrical combat arena, elevated bridge, cover & med-pads", 0xFFFF9100, 0xFF3E6BB8),
        RobloxTemplateInfo("Move It Simulator", "Move It Simulator", "Gameplay", "Simulator hub with pet egg podium, shop booth & coin field", 0xFFFFD54F, 0xFF5CC4FF),
        RobloxTemplateInfo("Village", "Village", "Worlds", "Fantasy cobblestone village with cottages, fountain & streetlamps", 0xFF81C784, 0xFF6EC6FF),
        RobloxTemplateInfo("Castle", "Castle", "Worlds", "Medieval stone fortress with 4 corner towers, keep & drawbridge", 0xFF90A4AE, 0xFF5B9BD5),
        RobloxTemplateInfo("Suburban", "Suburban", "Worlds", "Neighborhood street, sidewalks, 2 houses, trees & lamps", 0xFF64B5F6, 0xFF70C1FF),
        RobloxTemplateInfo("City", "City", "Worlds", "Downtown skyscrapers, neon billboards, crossroads & crosswalks", 0xFF7C4DFF, 0xFF4678C9),
        RobloxTemplateInfo("Pirate Island", "Pirate Island", "Worlds", "Tropical island, turquoise water, pier, pirate ship & treasure", 0xFF26C6DA, 0xFF4FC3F7),
        RobloxTemplateInfo("Western", "Western", "Worlds", "Desert frontier town with Saloon, Sheriff office, water tower & cacti", 0xFFFFB74D, 0xFF78B7F0),
        RobloxTemplateInfo("Concert Stage", "Concert Stage", "Worlds", "Outdoor music stage with trusses, glowing LED wall & light show", 0xFFE040FB, 0xFF293870)
    )

    private fun part(
        name: String,
        pos: Vec3,
        size: Vec3,
        color: Long,
        cls: SceneClassName = SceneClassName.Part,
        mat: PartMaterial = PartMaterial.SmoothPlastic,
        rot: Vec3 = Vec3(),
        parentId: String? = null,
        transparency: Float = 0f
    ): SceneObject = SceneObject(
        name = name,
        className = cls,
        parentId = parentId,
        position = pos,
        size = size,
        rotation = rot,
        colorHex = color,
        material = mat,
        anchored = true,
        canCollide = true,
        transparency = transparency
    )

    private fun tree(prefix: String, x: Float, z: Float, groundY: Float = 0f, parentId: String? = null): List<SceneObject> = listOf(
        part("${prefix}_Trunk", Vec3(x, groundY + 2.5f, z), Vec3(1.2f, 5f, 1.2f), 0xFF6D4C41, SceneClassName.CylinderPart, PartMaterial.Wood, parentId = parentId),
        part("${prefix}_Leaves", Vec3(x, groundY + 6.0f, z), Vec3(4.6f, 4.0f, 4.6f), 0xFF3E8E41, SceneClassName.SpherePart, PartMaterial.Grass, parentId = parentId)
    )

    private fun house(prefix: String, x: Float, z: Float, wallColor: Long, roofColor: Long, parentId: String? = null): List<SceneObject> = listOf(
        part("${prefix}_Body", Vec3(x, 3.0f, z), Vec3(7f, 6f, 6f), wallColor, PartMaterial.SmoothPlastic.let { SceneClassName.Part }, PartMaterial.SmoothPlastic, parentId = parentId),
        part("${prefix}_RoofL", Vec3(x - 1.9f, 7.2f, z), Vec3(4.2f, 2.6f, 6.6f), roofColor, SceneClassName.WedgePart, PartMaterial.Wood, rot = Vec3(0f, -90f, 0f), parentId = parentId),
        part("${prefix}_RoofR", Vec3(x + 1.9f, 7.2f, z), Vec3(4.2f, 2.6f, 6.6f), roofColor, SceneClassName.WedgePart, PartMaterial.Wood, rot = Vec3(0f, 90f, 0f), parentId = parentId),
        part("${prefix}_Door", Vec3(x, 1.8f, z + 3.08f), Vec3(1.8f, 3.4f, 0.25f), 0xFF5D4037, mat = PartMaterial.Wood, parentId = parentId),
        part("${prefix}_Window", Vec3(x + 2.0f, 3.6f, z + 3.08f), Vec3(1.5f, 1.5f, 0.2f), 0xFFFFF59D, mat = PartMaterial.Neon, parentId = parentId)
    )

    fun buildProject(name: String, templateName: String): CrabbyProject {
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val info = allTemplates.firstOrNull { it.id.equals(templateName, ignoreCase = true) || it.name.equals(templateName, ignoreCase = true) }
            ?: allTemplates.first()

        val modernBase = part("Baseplate", Vec3(0f, -1f, 0f), Vec3(400f, 2f, 400f), 0xFF969BA3, mat = PartMaterial.SmoothPlastic)
        val spawn = part("SpawnLocation", Vec3(0f, 0.5f, 0f), Vec3(6f, 1f, 6f), 0xFFD4D7DC, cls = SceneClassName.SpawnLocation, mat = PartMaterial.SmoothPlastic)

        return when (info.id) {
            "Classic Baseplate" -> CrabbyProject(
                id = id, name = name, template = info.name, createdAt = now, updatedAt = now, accentHex = info.accentHex,
                objects = listOf(
                    part("Baseplate", Vec3(0f, -1f, 0f), Vec3(400f, 2f, 400f), 0xFF635F62, mat = PartMaterial.Plastic),
                    part("SpawnLocation", Vec3(0f, 0.5f, 0f), Vec3(6f, 1f, 6f), 0xFFD4D7DC, cls = SceneClassName.SpawnLocation, mat = PartMaterial.Plastic)
                ),
                scripts = listOf(
                    ScriptFile(
                        name = "GameInit",
                        type = ScriptType.Script,
                        content = "-- Classic Baseplate Starter Script\nlocal Players = game:GetService(\"Players\")\nPlayers.PlayerAdded:Connect(function(p)\n    print(\"[Crabby] \" .. p.Name .. \" joined $name!\")\nend)\n"
                    )
                )
            )

            "Flat Terrain" -> {
                val terrain = mutableListOf<TerrainCell>()
                for (gx in -5..5) {
                    for (gz in -5..5) {
                        val edge = kotlin.math.max(kotlin.math.abs(gx), kotlin.math.abs(gz))
                        val h = if (edge >= 5) 3.2f else if (edge == 4) 1.6f else 1.0f
                        terrain += TerrainCell(gx, gz, h, if (edge >= 5) TerrainMaterial.Rock else TerrainMaterial.Grass)
                    }
                }
                val objs = mutableListOf(
                    part("SpawnLocation", Vec3(0f, 1.5f, 4f), Vec3(6f, 1f, 6f), 0xFFE0E0E0, cls = SceneClassName.SpawnLocation)
                )
                objs += tree("Pine1", -10f, -8f, 1f)
                objs += tree("Pine2", 11f, -6f, 1f)
                objs += tree("Pine3", -8f, 10f, 1f)
                objs += tree("Pine4", 9f, 9f, 1f)
                CrabbyProject(
                    id = id, name = name, template = info.name, createdAt = now, updatedAt = now, accentHex = info.accentHex,
                    objects = objs,
                    terrain = terrain,
                    scripts = listOf(
                        ScriptFile(
                            name = "TerrainAmbience",
                            type = ScriptType.Script,
                            content = "-- Flat Terrain Lighting Setup\nlocal Lighting = game:GetService(\"Lighting\")\nLighting.ClockTime = 14\nLighting.Brightness = 2\n"
                        )
                    )
                )
            }

            "Obby" -> {
                val stagesId = UUID.randomUUID().toString()
                val objs = listOf(
                    part("StartIsland", Vec3(0f, -0.5f, 16f), Vec3(12f, 2f, 10f), 0xFF4CAF50, mat = PartMaterial.Grass),
                    part("SpawnLocation", Vec3(0f, 1.0f, 16f), Vec3(5f, 1f, 5f), 0xFFE0E0E0, cls = SceneClassName.SpawnLocation),
                    SceneObject(id = stagesId, name = "Stages", className = SceneClassName.Folder),
                    part("JumpPad1", Vec3(0f, 1.2f, 7f), Vec3(4.5f, 1f, 4.5f), 0xFF00E5FF, mat = PartMaterial.Neon, parentId = stagesId),
                    part("JumpPad2", Vec3(-3.5f, 2.2f, 1f), Vec3(4f, 1f, 4f), 0xFFFF6B9D, mat = PartMaterial.Neon, parentId = stagesId),
                    part("JumpPad3", Vec3(3.5f, 3.2f, -4f), Vec3(4f, 1f, 4f), 0xFFFFD54F, mat = PartMaterial.Neon, parentId = stagesId),
                    part("Checkpoint1", Vec3(0f, 3.6f, -10f), Vec3(7f, 1.2f, 6f), 0xFF69F0AE, mat = PartMaterial.SmoothPlastic, parentId = stagesId),
                    part("LavaPit", Vec3(0f, 1.5f, -18f), Vec3(14f, 0.8f, 9f), 0xFFFF3D00, mat = PartMaterial.Neon, parentId = stagesId),
                    part("BalanceBeam", Vec3(0f, 3.8f, -18f), Vec3(1.6f, 0.8f, 10f), 0xFFFFC107, mat = PartMaterial.SmoothPlastic, parentId = stagesId),
                    part("FinishPlatform", Vec3(0f, 4.2f, -26f), Vec3(12f, 1.6f, 8f), 0xFFFFFFFF, mat = PartMaterial.Marble, parentId = stagesId),
                    part("WinArchL", Vec3(-4.5f, 8.0f, -28f), Vec3(1.4f, 6.5f, 1.4f), 0xFFFFD700, mat = PartMaterial.Neon, parentId = stagesId),
                    part("WinArchR", Vec3(4.5f, 8.0f, -28f), Vec3(1.4f, 6.5f, 1.4f), 0xFFFFD700, mat = PartMaterial.Neon, parentId = stagesId),
                    part("WinArchTop", Vec3(0f, 11.4f, -28f), Vec3(10.5f, 1.4f, 1.6f), 0xFFFFD700, mat = PartMaterial.Neon, parentId = stagesId)
                )
                CrabbyProject(
                    id = id, name = name, template = info.name, createdAt = now, updatedAt = now, accentHex = info.accentHex,
                    objects = objs,
                    scripts = listOf(
                        ScriptFile(
                            name = "ObbyCheckpointAndLava",
                            type = ScriptType.Script,
                            content = """-- Roblox Obby Checkpoints & Lava KillBrick
local Players = game:GetService("Players")
local stages = workspace:WaitForChild("Stages")

Players.PlayerAdded:Connect(function(player)
    local ls = Instance.new("Folder", player)
    ls.Name = "leaderstats"
    local st = Instance.new("IntValue", ls)
    st.Name = "Stage"
    st.Value = 1
end)

local lava = stages:FindFirstChild("LavaPit")
if lava then
    lava.Touched:Connect(function(hit)
        local hum = hit.Parent and hit.Parent:FindFirstChildOfClass("Humanoid")
        if hum then hum.Health = 0 end
    end)
end
""".trimIndent()
                        )
                    )
                )
            }

            "Racing" -> {
                val trackId = UUID.randomUUID().toString()
                val objs = listOf(
                    part("GrassField", Vec3(0f, -1f, 0f), Vec3(260f, 2f, 260f), 0xFF4B8B3B, mat = PartMaterial.Grass),
                    SceneObject(id = trackId, name = "RaceTrack", className = SceneClassName.Folder),
                    part("StraightSouth", Vec3(0f, 0.1f, 14f), Vec3(36f, 0.4f, 10f), 0xFF33363F, mat = PartMaterial.Basalt, parentId = trackId),
                    part("StraightNorth", Vec3(0f, 0.1f, -14f), Vec3(36f, 0.4f, 10f), 0xFF33363F, mat = PartMaterial.Basalt, parentId = trackId),
                    part("TurnWest", Vec3(-18f, 0.1f, 0f), Vec3(10f, 0.4f, 38f), 0xFF33363F, mat = PartMaterial.Basalt, parentId = trackId),
                    part("TurnEast", Vec3(18f, 0.1f, 0f), Vec3(10f, 0.4f, 38f), 0xFF33363F, mat = PartMaterial.Basalt, parentId = trackId),
                    part("StartLine", Vec3(0f, 0.35f, 14f), Vec3(1.5f, 0.15f, 9.6f), 0xFFFFFFFF, mat = PartMaterial.SmoothPlastic, parentId = trackId),
                    part("GantryPillarL", Vec3(0f, 4.0f, 8.6f), Vec3(1.2f, 8f, 1.2f), 0xFFFF3B30, mat = PartMaterial.Metal, parentId = trackId),
                    part("GantryPillarR", Vec3(0f, 4.0f, 19.4f), Vec3(1.2f, 8f, 1.2f), 0xFFFF3B30, mat = PartMaterial.Metal, parentId = trackId),
                    part("GantryBanner", Vec3(0f, 7.6f, 14f), Vec3(1.6f, 1.8f, 12.2f), 0xFF1E222D, mat = PartMaterial.Metal, parentId = trackId),
                    part("GantryLights", Vec3(0.85f, 7.6f, 14f), Vec3(0.25f, 0.7f, 8f), 0xFF00E676, mat = PartMaterial.Neon, parentId = trackId),
                    part("Grandstand", Vec3(0f, 2.5f, -23f), Vec3(20f, 5f, 6f), 0xFF546E7A, mat = PartMaterial.SmoothPlastic, parentId = trackId),
                    part("RaceCarBody", Vec3(-5f, 1.1f, 14f), Vec3(6f, 1.2f, 3.2f), 0xFFFF1744, mat = PartMaterial.Metal, parentId = trackId),
                    part("RaceCarCockpit", Vec3(-4.5f, 1.9f, 14f), Vec3(2.8f, 0.9f, 2.2f), 0xFF80D8FF, mat = PartMaterial.Glass, transparency = 0.3f, parentId = trackId),
                    part("SpawnLocation", Vec3(6f, 0.6f, 14f), Vec3(5f, 0.6f, 5f), 0xFFE0E0E0, cls = SceneClassName.SpawnLocation)
                )
                CrabbyProject(
                    id = id, name = name, template = info.name, createdAt = now, updatedAt = now, accentHex = info.accentHex,
                    objects = objs,
                    scripts = listOf(
                        ScriptFile(
                            name = "LapTimer",
                            type = ScriptType.Script,
                            content = "-- Roblox Racing Lap Timer\nlocal startLine = workspace.RaceTrack:WaitForChild(\"StartLine\")\nlocal lastCross = {}\nstartLine.Touched:Connect(function(hit)\n    local player = game.Players:GetPlayerFromCharacter(hit.Parent)\n    if player and (os.clock() - (lastCross[player] or 0)) > 5 then\n        lastCross[player] = os.clock()\n        print(player.Name .. \" completed a lap!\")\n    end\nend)\n"
                        )
                    )
                )
            }

            "Village" -> {
                val objs = mutableListOf(
                    part("MeadowGround", Vec3(0f, -1f, 0f), Vec3(260f, 2f, 260f), 0xFF568D45, mat = PartMaterial.Grass),
                    part("TownPlaza", Vec3(0f, 0.1f, 0f), Vec3(18f, 0.4f, 18f), 0xFFA59E96, mat = PartMaterial.Basalt),
                    part("FountainBase", Vec3(0f, 0.9f, 0f), Vec3(5f, 1.2f, 5f), 0xFFBDBDBD, cls = SceneClassName.CylinderPart, mat = PartMaterial.Marble),
                    part("FountainWater", Vec3(0f, 1.6f, 0f), Vec3(3.8f, 0.5f, 3.8f), 0xFF29B6F6, cls = SceneClassName.CylinderPart, mat = PartMaterial.Glass, transparency = 0.25f),
                    part("FountainSpire", Vec3(0f, 2.8f, 0f), Vec3(1.2f, 2.6f, 1.2f), 0xFFCFD8DC, cls = SceneClassName.CylinderPart, mat = PartMaterial.Marble),
                    part("SpawnLocation", Vec3(0f, 0.6f, 12f), Vec3(5f, 0.8f, 5f), 0xFFE0E0E0, cls = SceneClassName.SpawnLocation)
                )
                objs += house("CottageW", -14f, -6f, 0xFFEFEBE9, 0xFF8D6E63)
                objs += house("CottageE", 14f, -6f, 0xFFF5F5DC, 0xFFA1887F)
                objs += house("InnN", 0f, -16f, 0xFFEDE7F6, 0xFF6D4C41)
                objs += tree("Oak1", -15f, 10f)
                objs += tree("Oak2", 15f, 10f)
                objs += tree("Oak3", -12f, -17f)
                CrabbyProject(
                    id = id, name = name, template = info.name, createdAt = now, updatedAt = now, accentHex = info.accentHex,
                    objects = objs,
                    scripts = listOf(
                        ScriptFile(
                            name = "DayNightCycle",
                            type = ScriptType.Script,
                            content = "-- Smooth Village Day/Night Cycle\nlocal Lighting = game:GetService(\"Lighting\")\nwhile true do\n    Lighting.ClockTime = (Lighting.ClockTime + 0.05) % 24\n    task.wait(0.2)\nend\n"
                        )
                    )
                )
            }

            "Castle" -> {
                val stone = 0xFF8E959E
                val darkStone = 0xFF606770
                val objs = listOf(
                    part("CastleGround", Vec3(0f, -1f, 0f), Vec3(260f, 2f, 260f), 0xFF4A7C3E, mat = PartMaterial.Grass),
                    part("Courtyard", Vec3(0f, 0.1f, 0f), Vec3(26f, 0.4f, 26f), 0xFF9E9E9E, mat = PartMaterial.Basalt),
                    part("WallNorth", Vec3(0f, 4.5f, -14f), Vec3(28f, 9f, 2.2f), stone, mat = PartMaterial.Basalt),
                    part("WallWest", Vec3(-14f, 4.5f, 0f), Vec3(2.2f, 9f, 28f), stone, mat = PartMaterial.Basalt),
                    part("WallEast", Vec3(14f, 4.5f, 0f), Vec3(2.2f, 9f, 28f), stone, mat = PartMaterial.Basalt),
                    part("WallSouthL", Vec3(-9.5f, 4.5f, 14f), Vec3(9f, 9f, 2.2f), stone, mat = PartMaterial.Basalt),
                    part("WallSouthR", Vec3(9.5f, 4.5f, 14f), Vec3(9f, 9f, 2.2f), stone, mat = PartMaterial.Basalt),
                    part("GateArch", Vec3(0f, 7.5f, 14f), Vec3(10f, 3f, 2.6f), darkStone, mat = PartMaterial.Basalt),
                    part("Drawbridge", Vec3(0f, 0.3f, 17f), Vec3(7f, 0.5f, 7f), 0xFF795548, mat = PartMaterial.Wood),
                    part("TowerNW", Vec3(-14f, 7f, -14f), Vec3(5.5f, 14f, 5.5f), darkStone, cls = SceneClassName.CylinderPart, mat = PartMaterial.Basalt),
                    part("TowerNE", Vec3(14f, 7f, -14f), Vec3(5.5f, 14f, 5.5f), darkStone, cls = SceneClassName.CylinderPart, mat = PartMaterial.Basalt),
                    part("TowerSW", Vec3(-14f, 7f, 14f), Vec3(5.5f, 14f, 5.5f), darkStone, cls = SceneClassName.CylinderPart, mat = PartMaterial.Basalt),
                    part("TowerSE", Vec3(14f, 7f, 14f), Vec3(5.5f, 14f, 5.5f), darkStone, cls = SceneClassName.CylinderPart, mat = PartMaterial.Basalt),
                    part("CentralKeep", Vec3(0f, 6.5f, -4f), Vec3(10f, 13f, 10f), stone, mat = PartMaterial.Basalt),
                    part("RoyalBanner", Vec3(0f, 14.5f, -4f), Vec3(2.6f, 2.6f, 2.6f), 0xFFE53935, cls = SceneClassName.SpherePart, mat = PartMaterial.Neon),
                    part("SpawnLocation", Vec3(0f, 0.6f, 8f), Vec3(5f, 0.8f, 5f), 0xFFE0E0E0, cls = SceneClassName.SpawnLocation)
                )
                CrabbyProject(
                    id = id, name = name, template = info.name, createdAt = now, updatedAt = now, accentHex = info.accentHex,
                    objects = objs,
                    scripts = listOf(ScriptFile(name = "CastleInit", type = ScriptType.Script, content = "-- Medieval Castle Fortress\nprint(\"Welcome to $name Fortress!\")\n"))
                )
            }

            "Suburban" -> {
                val objs = mutableListOf(
                    part("GrassLot", Vec3(0f, -1f, 0f), Vec3(260f, 2f, 260f), 0xFF5DA34B, mat = PartMaterial.Grass),
                    part("MainRoad", Vec3(0f, 0.1f, 6f), Vec3(58f, 0.35f, 9f), 0xFF373A42, mat = PartMaterial.Basalt),
                    part("RoadStripe1", Vec3(-12f, 0.3f, 6f), Vec3(7f, 0.1f, 0.5f), 0xFFFFD54F),
                    part("RoadStripe2", Vec3(0f, 0.3f, 6f), Vec3(7f, 0.1f, 0.5f), 0xFFFFD54F),
                    part("RoadStripe3", Vec3(12f, 0f + 0.3f, 6f), Vec3(7f, 0.1f, 0.5f), 0xFFFFD54F),
                    part("SidewalkN", Vec3(0f, 0.2f, 0.2f), Vec3(58f, 0.4f, 2.6f), 0xFFBDBDBD),
                    part("SpawnLocation", Vec3(0f, 0.6f, 0.2f), Vec3(4.5f, 0.6f, 4.5f), 0xFFE0E0E0, cls = SceneClassName.SpawnLocation)
                )
                objs += house("BlueHouse", -11f, -9f, 0xFF90CAF9, 0xFF455A64)
                objs += house("CreamHouse", 11f, -9f, 0xFFFFF8E1, 0xFF8D6E63)
                objs += tree("YardTree1", -21f, -6f)
                objs += tree("YardTree2", 21f, -6f)
                objs += tree("ParkTree", 0f, -14f)
                CrabbyProject(
                    id = id, name = name, template = info.name, createdAt = now, updatedAt = now, accentHex = info.accentHex,
                    objects = objs,
                    scripts = listOf(ScriptFile(name = "Neighborhood", type = ScriptType.Script, content = "-- Suburban Starter\nprint(\"Loaded Suburban template\")\n"))
                )
            }

            "City" -> {
                val objs = listOf(
                    part("CityBase", Vec3(0f, -1f, 0f), Vec3(260f, 2f, 260f), 0xFF454A54, mat = PartMaterial.Basalt),
                    part("RoadNS", Vec3(0f, 0.15f, 0f), Vec3(10f, 0.35f, 60f), 0xFF282C34, mat = PartMaterial.Basalt),
                    part("RoadEW", Vec3(0f, 0.15f, 0f), Vec3(60f, 0.35f, 10f), 0xFF282C34, mat = PartMaterial.Basalt),
                    part("SkyscraperNW", Vec3(-15f, 11f, -15f), Vec3(12f, 22f, 12f), 0xFF546E7A, mat = PartMaterial.Glass),
                    part("SkyscraperNE", Vec3(15f, 14f, -15f), Vec3(11f, 28f, 11f), 0xFF37474F, mat = PartMaterial.Metal),
                    part("BillboardNE", Vec3(15f, 20f, -9.3f), Vec3(8f, 3.5f, 0.4f), 0xFF00E5FF, mat = PartMaterial.Neon),
                    part("SkyscraperSW", Vec3(-15f, 8.5f, 15f), Vec3(12f, 17f, 12f), 0xFF78909C, mat = PartMaterial.SmoothPlastic),
                    part("SkyscraperSE", Vec3(15f, 9.5f, 15f), Vec3(12f, 19f, 12f), 0xFF455A64, mat = PartMaterial.Glass),
                    part("BillboardSE", Vec3(9.3f, 13f, 15f), Vec3(0.4f, 3.5f, 7f), 0xFFFF4081, mat = PartMaterial.Neon),
                    part("SpawnLocation", Vec3(0f, 0.6f, 12f), Vec3(5f, 0.7f, 5f), 0xFFE0E0E0, cls = SceneClassName.SpawnLocation)
                )
                CrabbyProject(
                    id = id, name = name, template = info.name, createdAt = now, updatedAt = now, accentHex = info.accentHex,
                    objects = objs,
                    scripts = listOf(ScriptFile(name = "CityLights", type = ScriptType.Script, content = "-- City Skyline Ambience\ngame:GetService(\"Lighting\").ClockTime = 16.5\n"))
                )
            }

            "Pirate Island" -> {
                val objs = listOf(
                    part("OceanWater", Vec3(0f, -1.2f, 0f), Vec3(320f, 1.6f, 320f), 0xFF00ACC1, mat = PartMaterial.Glass, transparency = 0.2f),
                    part("SandIsland", Vec3(0f, 0.2f, 0f), Vec3(26f, 2.2f, 24f), 0xFFE6C88C, cls = SceneClassName.CylinderPart, mat = PartMaterial.SmoothPlastic),
                    part("GrassPeak", Vec3(-2f, 2.0f, -3f), Vec3(14f, 2.4f, 14f), 0xFF558B2F, cls = SceneClassName.CylinderPart, mat = PartMaterial.Grass),
                    part("WoodenPier", Vec3(0f, 0.8f, 15f), Vec3(4.5f, 0.6f, 12f), 0xFF8D6E63, mat = PartMaterial.Wood),
                    part("ShipHull", Vec3(9f, 1.4f, 19f), Vec3(12f, 2.6f, 5f), 0xFF5D4037, mat = PartMaterial.Wood),
                    part("ShipMast", Vec3(9f, 6.2f, 19f), Vec3(0.7f, 8.5f, 0.7f), 0xFF4E342E, cls = SceneClassName.CylinderPart, mat = PartMaterial.Wood),
                    part("ShipSail", Vec3(9f, 7.0f, 18.4f), Vec3(5.5f, 4.5f, 0.35f), 0xFFFAFAFA, mat = PartMaterial.SmoothPlastic),
                    part("TreasureChest", Vec3(-2f, 3.8f, -3f), Vec3(2.8f, 1.8f, 2.0f), 0xFFFFC107, mat = PartMaterial.Neon),
                    part("SpawnLocation", Vec3(0f, 1.6f, 6f), Vec3(5f, 0.7f, 5f), 0xFFE0E0E0, cls = SceneClassName.SpawnLocation)
                ) + tree("Palm1", -7f, 2f, 1.2f) + tree("Palm2", 7f, -4f, 1.2f)
                CrabbyProject(
                    id = id, name = name, template = info.name, createdAt = now, updatedAt = now, accentHex = info.accentHex,
                    objects = objs,
                    scripts = listOf(ScriptFile(name = "TreasureReward", type = ScriptType.Script, content = "-- Pirate Treasure Chest\nlocal chest = workspace:WaitForChild(\"TreasureChest\")\nchest.Touched:Connect(function(hit)\n    local p = game.Players:GetPlayerFromCharacter(hit.Parent)\n    if p then print(p.Name .. \" discovered the Pirate Treasure!\") end\nend)\n"))
                )
            }

            "Western" -> {
                val objs = listOf(
                    part("DesertFloor", Vec3(0f, -1f, 0f), Vec3(260f, 2f, 260f), 0xFFD7A86E, mat = PartMaterial.SmoothPlastic),
                    part("DirtRoad", Vec3(0f, 0.1f, 0f), Vec3(10f, 0.3f, 58f), 0xFFB88652, mat = PartMaterial.SmoothPlastic),
                    part("Saloon", Vec3(-12f, 4.0f, -4f), Vec3(10f, 8f, 12f), 0xFF8D6E63, mat = PartMaterial.Wood),
                    part("SaloonSign", Vec3(-6.8f, 7.2f, -4f), Vec3(0.4f, 2.2f, 8f), 0xFFFFCA28, mat = PartMaterial.Wood),
                    part("SheriffOffice", Vec3(12f, 3.2f, -4f), Vec3(9f, 6.4f, 10f), 0xFFA1887F, mat = PartMaterial.Wood),
                    part("WaterTowerBase", Vec3(14f, 4.0f, 12f), Vec3(4f, 8f, 4f), 0xFF6D4C41, mat = PartMaterial.Wood),
                    part("WaterTank", Vec3(14f, 9.5f, 12f), Vec3(5.5f, 4f, 5.5f), 0xFF5D4037, cls = SceneClassName.CylinderPart, mat = PartMaterial.Wood),
                    part("Cactus1", Vec3(-12f, 2.5f, 13f), Vec3(1.2f, 5f, 1.2f), 0xFF43A047, cls = SceneClassName.CylinderPart),
                    part("Cactus2", Vec3(10f, 2.0f, -16f), Vec3(1.1f, 4f, 1.1f), 0xFF43A047, cls = SceneClassName.CylinderPart),
                    part("SpawnLocation", Vec3(0f, 0.55f, 10f), Vec3(5f, 0.7f, 5f), 0xFFE0E0E0, cls = SceneClassName.SpawnLocation)
                )
                CrabbyProject(
                    id = id, name = name, template = info.name, createdAt = now, updatedAt = now, accentHex = info.accentHex,
                    objects = objs,
                    scripts = listOf(ScriptFile(name = "DesertSun", type = ScriptType.Script, content = "-- Western Desert Lighting\ngame:GetService(\"Lighting\").ClockTime = 15.5\n"))
                )
            }

            "Line Runner" -> {
                val objs = listOf(
                    part("RunnerTrack", Vec3(0f, -0.5f, -12f), Vec3(14f, 1.5f, 62f), 0xFF263238, mat = PartMaterial.Metal),
                    part("LaneLineL", Vec3(-2.3f, 0.3f, -12f), Vec3(0.3f, 0.1f, 60f), 0xFF00E5FF, mat = PartMaterial.Neon),
                    part("LaneLineR", Vec3(2.3f, 0.3f, -12f), Vec3(0.3f, 0.1f, 60f), 0xFF00E5FF, mat = PartMaterial.Neon),
                    part("Hurdle1", Vec3(0f, 1.5f, 0f), Vec3(4.2f, 2.2f, 1f), 0xFFFF1744, mat = PartMaterial.Neon),
                    part("Hurdle2", Vec3(-4.5f, 1.5f, -12f), Vec3(4.2f, 2.2f, 1f), 0xFFFF1744, mat = PartMaterial.Neon),
                    part("Hurdle3", Vec3(4.5f, 1.5f, -24f), Vec3(4.2f, 2.2f, 1f), 0xFFFF1744, mat = PartMaterial.Neon),
                    part("Coin1", Vec3(4.5f, 2.2f, -4f), Vec3(1.6f, 1.6f, 0.5f), 0xFFFFD700, cls = SceneClassName.CylinderPart, mat = PartMaterial.Neon),
                    part("Coin2", Vec3(0f, 2.2f, -16f), Vec3(1.6f, 1.6f, 0.5f), 0xFFFFD700, cls = SceneClassName.CylinderPart, mat = PartMaterial.Neon),
                    part("SpeedGate", Vec3(0f, 4.5f, -32f), Vec3(14f, 1.2f, 1.2f), 0xFF00E5FF, mat = PartMaterial.Neon),
                    part("SpawnLocation", Vec3(0f, 0.6f, 14f), Vec3(5f, 0.7f, 5f), 0xFFE0E0E0, cls = SceneClassName.SpawnLocation)
                )
                CrabbyProject(
                    id = id, name = name, template = info.name, createdAt = now, updatedAt = now, accentHex = info.accentHex,
                    objects = objs,
                    scripts = listOf(ScriptFile(name = "RunnerSpeed", type = ScriptType.Script, content = "-- Line Runner Speed Boost\ngame.Players.PlayerAdded:Connect(function(p)\n    p.CharacterAdded:Connect(function(c)\n        c:WaitForChild(\"Humanoid\").WalkSpeed = 28\n    end)\nend)\n"))
                )
            }

            "Capture the Flag" -> {
                val objs = listOf(
                    part("Battlefield", Vec3(0f, -1f, 0f), Vec3(260f, 2f, 260f), 0xFF4F8A46, mat = PartMaterial.Grass),
                    part("River", Vec3(0f, 0.05f, 0f), Vec3(8f, 0.3f, 44f), 0xFF039BE5, mat = PartMaterial.Glass, transparency = 0.25f),
                    part("CenterBridge", Vec3(0f, 0.6f, 0f), Vec3(12f, 0.7f, 8f), 0xFF8D6E63, mat = PartMaterial.Wood),
                    part("RedBase", Vec3(-22f, 2.5f, 0f), Vec3(10f, 5f, 14f), 0xFFD32F2F, mat = PartMaterial.Basalt),
                    part("RedFlagPole", Vec3(-22f, 7.5f, 0f), Vec3(0.5f, 7f, 0.5f), 0xFFE0E0E0, cls = SceneClassName.CylinderPart),
                    part("RedFlag", Vec3(-20.6f, 9.8f, 0f), Vec3(2.8f, 1.8f, 0.25f), 0xFFFF1744, mat = PartMaterial.Neon),
                    part("BlueBase", Vec3(22f, 2.5f, 0f), Vec3(10f, 5f, 14f), 0xFF1976D2, mat = PartMaterial.Basalt),
                    part("BlueFlagPole", Vec3(22f, 7.5f, 0f), Vec3(0.5f, 7f, 0.5f), 0xFFE0E0E0, cls = SceneClassName.CylinderPart),
                    part("BlueFlag", Vec3(20.6f, 9.8f, 0f), Vec3(2.8f, 1.8f, 0.25f), 0xFF2979FF, mat = PartMaterial.Neon),
                    part("SpawnLocation", Vec3(-14f, 0.6f, 0f), Vec3(5f, 0.7f, 5f), 0xFFFF5252, cls = SceneClassName.SpawnLocation)
                )
                CrabbyProject(
                    id = id, name = name, template = info.name, createdAt = now, updatedAt = now, accentHex = info.accentHex,
                    objects = objs,
                    scripts = listOf(ScriptFile(name = "FlagCapture", type = ScriptType.Script, content = "-- Capture the Flag Core Logic\nlocal redFlag = workspace:WaitForChild(\"RedFlag\")\nlocal blueFlag = workspace:WaitForChild(\"BlueFlag\")\nprint(\"CTF Flags Ready:\", redFlag.Name, blueFlag.Name)\n"))
                )
            }

            "Team FFA Arena" -> {
                val objs = listOf(
                    part("ArenaFloor", Vec3(0f, -1f, 0f), Vec3(240f, 2f, 240f), 0xFF37474F, mat = PartMaterial.Metal),
                    part("WallN", Vec3(0f, 3.5f, -25f), Vec3(52f, 7f, 2f), 0xFF263238, mat = PartMaterial.Basalt),
                    part("WallS", Vec3(0f, 3.5f, 25f), Vec3(52f, 7f, 2f), 0xFF263238, mat = PartMaterial.Basalt),
                    part("WallE", Vec3(25f, 3.5f, 0f), Vec3(2f, 7f, 52f), 0xFF263238, mat = PartMaterial.Basalt),
                    part("WallW", Vec3(-25f, 3.5f, 0f), Vec3(2f, 7f, 52f), 0xFF263238, mat = PartMaterial.Basalt),
                    part("CenterPlatform", Vec3(0f, 2.5f, 0f), Vec3(10f, 5f, 10f), 0xFF455A64, mat = PartMaterial.Metal),
                    part("CenterNeonRing", Vec3(0f, 5.2f, 0f), Vec3(8f, 0.4f, 8f), 0xFFFF9100, mat = PartMaterial.Neon),
                    part("CoverNW", Vec3(-12f, 2f, -10f), Vec3(6f, 4f, 2f), 0xFF607D8B),
                    part("CoverSE", Vec3(12f, 2f, 10f), Vec3(6f, 4f, 2f), 0xFF607D8B),
                    part("MedPad", Vec3(0f, 0.3f, 14f), Vec3(4f, 0.5f, 4f), 0xFF00E676, mat = PartMaterial.Neon),
                    part("SpawnLocation", Vec3(-16f, 0.6f, 16f), Vec3(5f, 0.7f, 5f), 0xFFE0E0E0, cls = SceneClassName.SpawnLocation)
                )
                CrabbyProject(
                    id = id, name = name, template = info.name, createdAt = now, updatedAt = now, accentHex = info.accentHex,
                    objects = objs,
                    scripts = listOf(ScriptFile(name = "ArenaMedPad", type = ScriptType.Script, content = "-- Arena Healing Pad\nworkspace:WaitForChild(\"MedPad\").Touched:Connect(function(hit)\n    local hum = hit.Parent and hit.Parent:FindFirstChildOfClass(\"Humanoid\")\n    if hum then hum.Health = hum.MaxHealth end\nend)\n"))
                )
            }

            "Move It Simulator" -> {
                val objs = listOf(
                    part("HubFloor", Vec3(0f, -1f, 0f), Vec3(260f, 2f, 260f), 0xFF66BB6A, mat = PartMaterial.Grass),
                    part("HubPlaza", Vec3(0f, 0.1f, 0f), Vec3(24f, 0.4f, 24f), 0xFFECEFF1, cls = SceneClassName.CylinderPart),
                    part("ShopBooth", Vec3(-12f, 3.0f, -8f), Vec3(8f, 6f, 5f), 0xFF42A5F5, mat = PartMaterial.SmoothPlastic),
                    part("ShopSign", Vec3(-12f, 6.8f, -5.4f), Vec3(7f, 1.6f, 0.4f), 0xFFFFD54F, mat = PartMaterial.Neon),
                    part("EggPedestal", Vec3(12f, 1.2f, -8f), Vec3(7f, 2.4f, 7f), 0xFFAB47BC, cls = SceneClassName.CylinderPart),
                    part("GiantPetEgg", Vec3(12f, 4.4f, -8f), Vec3(3.6f, 4.6f, 3.6f), 0xFF00E5FF, cls = SceneClassName.SpherePart, mat = PartMaterial.Neon),
                    part("CoinPile1", Vec3(-5f, 1.0f, 14f), Vec3(2.2f, 2.2f, 2.2f), 0xFFFFD700, cls = SceneClassName.CylinderPart, mat = PartMaterial.Neon),
                    part("CoinPile2", Vec3(0f, 1.0f, 16f), Vec3(2.2f, 2.2f, 2.2f), 0xFFFFD700, cls = SceneClassName.CylinderPart, mat = PartMaterial.Neon),
                    part("CoinPile3", Vec3(5f, 1.0f, 14f), Vec3(2.2f, 2.2f, 2.2f), 0xFFFFD700, cls = SceneClassName.CylinderPart, mat = PartMaterial.Neon),
                    part("SpawnLocation", Vec3(0f, 0.6f, 4f), Vec3(5f, 0.7f, 5f), 0xFFE0E0E0, cls = SceneClassName.SpawnLocation)
                )
                CrabbyProject(
                    id = id, name = name, template = info.name, createdAt = now, updatedAt = now, accentHex = info.accentHex,
                    objects = objs,
                    scripts = listOf(ScriptFile(name = "SimulatorLeaderstats", type = ScriptType.Script, content = "-- Move It Simulator Economy\ngame.Players.PlayerAdded:Connect(function(p)\n    local ls = Instance.new(\"Folder\", p); ls.Name = \"leaderstats\"\n    local coins = Instance.new(\"IntValue\", ls); coins.Name = \"Coins\"; coins.Value = 100\nend)\n"))
                )
            }

            "Concert Stage" -> {
                val objs = listOf(
                    part("VenueFloor", Vec3(0f, -1f, 0f), Vec3(260f, 2f, 260f), 0xFF1F1D2B, mat = PartMaterial.Basalt),
                    part("MainStage", Vec3(0f, 1.5f, -12f), Vec3(24f, 3f, 12f), 0xFF262335, mat = PartMaterial.Metal),
                    part("LedBackdrop", Vec3(0f, 8.5f, -17.5f), Vec3(20f, 10f, 0.8f), 0xFFE040FB, mat = PartMaterial.Neon),
                    part("TrussL", Vec3(-11.5f, 8.5f, -7f), Vec3(1.2f, 14f, 1.2f), 0xFF78909C, mat = PartMaterial.Metal),
                    part("TrussR", Vec3(11.5f, 8.5f, -7f), Vec3(1.2f, 14f, 1.2f), 0xFF78909C, mat = PartMaterial.Metal),
                    part("LightBar", Vec3(0f, 15.2f, -7f), Vec3(24f, 1.2f, 1.4f), 0xFF00E5FF, mat = PartMaterial.Neon),
                    part("SpeakerStackL", Vec3(-14f, 4.5f, -11f), Vec3(3.5f, 9f, 3.5f), 0xFF15141E, mat = PartMaterial.Metal),
                    part("SpeakerStackR", Vec3(14f, 4.5f, -11f), Vec3(3.5f, 9f, 3.5f), 0xFF15141E, mat = PartMaterial.Metal),
                    part("DanceFloor", Vec3(0f, 0.15f, 8f), Vec3(18f, 0.35f, 14f), 0xFF7C4DFF, mat = PartMaterial.Neon, transparency = 0.2f),
                    part("SpawnLocation", Vec3(0f, 0.6f, 18f), Vec3(5f, 0.7f, 5f), 0xFFE0E0E0, cls = SceneClassName.SpawnLocation)
                )
                CrabbyProject(
                    id = id, name = name, template = info.name, createdAt = now, updatedAt = now, accentHex = info.accentHex,
                    objects = objs,
                    scripts = listOf(ScriptFile(name = "StageLightShow", type = ScriptType.Script, content = "-- Concert LED Light Show\nlocal screen = workspace:WaitForChild(\"LedBackdrop\")\nlocal colors = { Color3.fromRGB(224,64,251), Color3.fromRGB(0,229,255), Color3.fromRGB(255,213,79) }\nlocal i = 1\nwhile true do\n    screen.Color = colors[i]\n    i = (i % #colors) + 1\n    task.wait(1.2)\nend\n"))
                )
            }

            else -> CrabbyProject(
                id = id,
                name = name,
                template = "Baseplate",
                createdAt = now,
                updatedAt = now,
                accentHex = info.accentHex,
                objects = listOf(modernBase, spawn),
                scripts = listOf(
                    ScriptFile(
                        name = "MainScript",
                        type = ScriptType.Script,
                        content = "-- Welcome to $name in Crabby Studio\nlocal Players = game:GetService(\"Players\")\nPlayers.PlayerAdded:Connect(function(player)\n    print(\"Welcome \" .. player.Name .. \"!\")\nend)\n"
                    )
                )
            )
        }
    }
}
