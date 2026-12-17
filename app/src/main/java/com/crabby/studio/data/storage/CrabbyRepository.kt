package com.crabby.studio.data.storage

import android.content.Context
import com.crabby.studio.data.model.AppNotification
import com.crabby.studio.data.model.AppSettings
import com.crabby.studio.data.model.ChatMessage
import com.crabby.studio.data.model.ChatSession
import com.crabby.studio.data.model.CrabbyProject
import com.crabby.studio.data.model.PartMaterial
import com.crabby.studio.data.model.RobloxUserSession
import com.crabby.studio.data.model.SceneClassName
import com.crabby.studio.data.model.SceneObject
import com.crabby.studio.data.model.ScriptFile
import com.crabby.studio.data.model.ScriptType
import com.crabby.studio.data.model.TerrainCell
import com.crabby.studio.data.model.TerrainMaterial
import com.crabby.studio.data.model.Vec3
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

class CrabbyRepository(private val context: Context) {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val dataDir: File = File(context.filesDir, "crabby_data").apply { mkdirs() }
    private val exportDir: File = File(context.filesDir, "crabby_exports").apply { mkdirs() }

    private val projectsFile = File(dataDir, "projects.json")
    private val settingsFile = File(dataDir, "settings.json")
    private val sessionFile = File(dataDir, "session.json")
    private val chatsFile = File(dataDir, "chats.json")
    private val lessonsFile = File(dataDir, "completed_lessons.json")
    private val notificationsFile = File(dataDir, "notifications.json")

    fun loadProjects(): List<CrabbyProject> {
        if (!projectsFile.exists()) {
            val starter = listOf(
                createProjectFromTemplate("Violet Obby Park", "Obby Starter"),
                createProjectFromTemplate("Neon Plaza Base", "Baseplate")
            )
            saveProjects(starter)
            return starter
        }
        return runCatching {
            json.decodeFromString<List<CrabbyProject>>(projectsFile.readText())
        }.getOrElse { emptyList() }
    }

    fun saveProjects(projects: List<CrabbyProject>) {
        runCatching {
            projectsFile.writeText(json.encodeToString(projects))
        }
    }

    fun loadSettings(): AppSettings {
        if (!settingsFile.exists()) return AppSettings()
        return runCatching {
            json.decodeFromString<AppSettings>(settingsFile.readText())
        }.getOrElse { AppSettings() }
    }

    fun saveSettings(settings: AppSettings) {
        runCatching {
            settingsFile.writeText(json.encodeToString(settings))
        }
    }

    fun loadSession(): RobloxUserSession {
        if (!sessionFile.exists()) return RobloxUserSession()
        return runCatching {
            json.decodeFromString<RobloxUserSession>(sessionFile.readText())
        }.getOrElse { RobloxUserSession() }
    }

    fun saveSession(session: RobloxUserSession) {
        runCatching {
            sessionFile.writeText(json.encodeToString(session))
        }
    }

    fun loadChatSessions(): List<ChatSession> {
        if (!chatsFile.exists()) {
            val welcome = ChatSession(
                title = "Welcome to Crabby AI",
                messages = listOf(
                    ChatMessage(
                        isUser = false,
                        text = "Hey builder! I'm **Crabby AI** 🦀 — your mobile Roblox & Luau coding companion.\n\nAsk me to write Luau scripts, fix errors, design UI with TweenService, or structure your experience. You can insert any generated script straight into your active Studio project!"
                    )
                )
            )
            saveChatSessions(listOf(welcome))
            return listOf(welcome)
        }
        return runCatching {
            json.decodeFromString<List<ChatSession>>(chatsFile.readText())
        }.getOrElse { emptyList() }
    }

    fun saveChatSessions(sessions: List<ChatSession>) {
        runCatching {
            chatsFile.writeText(json.encodeToString(sessions))
        }
    }

    fun loadCompletedLessons(): Set<String> {
        if (!lessonsFile.exists()) return emptySet()
        return runCatching {
            json.decodeFromString<Set<String>>(lessonsFile.readText())
        }.getOrElse { emptySet() }
    }

    fun saveCompletedLessons(ids: Set<String>) {
        runCatching {
            lessonsFile.writeText(json.encodeToString(ids))
        }
    }

    fun loadNotifications(): List<AppNotification> {
        if (!notificationsFile.exists()) {
            val initial = listOf(
                AppNotification(
                    title = "Welcome to Crabby Studio",
                    body = "Your mobile 3D viewport, Luau editor, and .rbxlx exporter are ready to roll.",
                    tag = "Welcome"
                ),
                AppNotification(
                    title = "Tip: Export to Roblox Studio",
                    body = "Tap Export inside Studio anytime to save a genuine .rbxlx place file you can open on desktop.",
                    tag = "Studio"
                )
            )
            saveNotifications(initial)
            return initial
        }
        return runCatching {
            json.decodeFromString<List<AppNotification>>(notificationsFile.readText())
        }.getOrElse { emptyList() }
    }

    fun saveNotifications(items: List<AppNotification>) {
        runCatching {
            notificationsFile.writeText(json.encodeToString(items))
        }
    }

    fun writeExportFile(fileName: String, content: String): File {
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val file = File(exportDir, safeName)
        file.writeText(content)
        return file
    }

    fun calculateStorageBytes(): Long {
        val dataBytes = dataDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        val exportBytes = exportDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        val cacheBytes = context.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        return dataBytes + exportBytes + cacheBytes
    }

    fun clearCache(): Long {
        val before = context.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
        exportDir.listFiles()?.forEach { it.deleteRecursively() }
        return before
    }

    fun createProjectFromTemplate(name: String, template: String): CrabbyProject {
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val baseplate = SceneObject(
            name = "Baseplate",
            className = SceneClassName.Part,
            position = Vec3(0f, -1f, 0f),
            size = Vec3(40f, 2f, 40f),
            colorHex = 0xFF28213DL,
            material = PartMaterial.SmoothPlastic,
            anchored = true
        )
        val spawn = SceneObject(
            name = "SpawnLocation",
            className = SceneClassName.SpawnLocation,
            position = Vec3(0f, 0.5f, 8f),
            size = Vec3(6f, 1f, 6f),
            colorHex = 0xFF9B6BFFL,
            material = PartMaterial.SmoothPlastic,
            anchored = true
        )

        return when (template) {
            "Obby Starter" -> {
                val folderId = UUID.randomUUID().toString()
                val objects = listOf(
                    baseplate,
                    spawn,
                    SceneObject(id = folderId, name = "Stages", className = SceneClassName.Folder),
                    SceneObject(name = "Stage1_Pad", className = SceneClassName.Part, parentId = folderId, position = Vec3(0f, 2f, 0f), size = Vec3(5f, 1f, 5f), colorHex = 0xFF9B6BFFL, material = PartMaterial.Neon),
                    SceneObject(name = "Stage2_Pad", className = SceneClassName.Part, parentId = folderId, position = Vec3(0f, 4f, -8f), size = Vec3(4f, 1f, 4f), colorHex = 0xFFCDB4FFL, material = PartMaterial.SmoothPlastic),
                    SceneObject(name = "Stage3_Pad", className = SceneClassName.Part, parentId = folderId, position = Vec3(5f, 6f, -14f), size = Vec3(4f, 1f, 4f), colorHex = 0xFFFF7AA2L, material = PartMaterial.Neon),
                    SceneObject(name = "VictoryPillar", className = SceneClassName.CylinderPart, parentId = folderId, position = Vec3(0f, 8f, -20f), size = Vec3(4f, 6f, 4f), colorHex = 0xFF63E6BEL, material = PartMaterial.Marble)
                )
                val scripts = listOf(
                    ScriptFile(
                        name = "CheckpointHandler",
                        type = ScriptType.Script,
                        content = """-- Crabby Obby Checkpoint System
local Players = game:GetService("Players")
local stages = workspace:WaitForChild("Stages")

Players.PlayerAdded:Connect(function(player)
    local leaderstats = Instance.new("Folder")
    leaderstats.Name = "leaderstats"
    leaderstats.Parent = player

    local stage = Instance.new("IntValue")
    stage.Name = "Stage"
    stage.Value = 1
    stage.Parent = leaderstats
end)

for index, pad in ipairs(stages:GetChildren()) do
    if pad:IsA("BasePart") then
        pad.Touched:Connect(function(hit)
            local player = Players:GetPlayerFromCharacter(hit.Parent)
            if player and player:FindFirstChild("leaderstats") then
                local stageVal = player.leaderstats.Stage
                if index > stageVal.Value then
                    stageVal.Value = index
                    print(player.Name .. " reached Stage " .. index)
                end
            end
        end)
    end
end
"""
                    ),
                    ScriptFile(
                        name = "JumpBoostClient",
                        type = ScriptType.LocalScript,
                        content = """-- Client Sprint & Jump Feel
local Players = game:GetService("Players")
local player = Players.LocalPlayer

player.CharacterAdded:Connect(function(character)
    local humanoid = character:WaitForChild("Humanoid")
    humanoid.WalkSpeed = 18
    humanoid.JumpPower = 55
end)
"""
                    )
                )
                CrabbyProject(
                    id = id,
                    name = name,
                    description = "Multi-stage obby starter with checkpoints and leaderstats.",
                    template = template,
                    createdAt = now,
                    updatedAt = now,
                    objects = objects,
                    scripts = scripts,
                    terrain = defaultTerrainGrid(),
                    accentHex = 0xFF9B6BFFL
                )
            }

            "Tycoon Base" -> {
                val dropperModelId = UUID.randomUUID().toString()
                val objects = listOf(
                    baseplate,
                    spawn,
                    SceneObject(id = dropperModelId, name = "DropperRig", className = SceneClassName.Model),
                    SceneObject(name = "ConveyorBelt", className = SceneClassName.Part, parentId = dropperModelId, position = Vec3(0f, 1f, -4f), size = Vec3(4f, 1f, 14f), colorHex = 0xFF393252L, material = PartMaterial.Metal),
                    SceneObject(name = "CollectorPad", className = SceneClassName.Part, parentId = dropperModelId, position = Vec3(0f, 1.5f, -12f), size = Vec3(5f, 2f, 4f), colorHex = 0xFF63E6BEL, material = PartMaterial.Neon),
                    SceneObject(name = "UpgradeButton", className = SceneClassName.Part, position = Vec3(7f, 0.8f, -2f), size = Vec3(3f, 0.6f, 3f), colorHex = 0xFFFFB74DL, material = PartMaterial.Neon)
                )
                val scripts = listOf(
                    ScriptFile(
                        name = "TycoonEconomy",
                        type = ScriptType.Script,
                        content = """-- Crabby Tycoon Cash & Collector Loop
local Players = game:GetService("Players")

Players.PlayerAdded:Connect(function(player)
    local stats = Instance.new("Folder")
    stats.Name = "leaderstats"
    stats.Parent = player

    local cash = Instance.new("IntValue")
    cash.Name = "Cash"
    cash.Value = 100
    cash.Parent = stats

    task.spawn(function()
        while player.Parent do
            task.wait(2)
            cash.Value += 15
        end
    end)
end)
"""
                    )
                )
                CrabbyProject(
                    id = id,
                    name = name,
                    description = "Starter tycoon plot with conveyor rig and cash loop.",
                    template = template,
                    createdAt = now,
                    updatedAt = now,
                    objects = objects,
                    scripts = scripts,
                    terrain = defaultTerrainGrid(),
                    accentHex = 0xFF63E6BEL
                )
            }

            "Arena Kit" -> {
                val objects = listOf(
                    baseplate,
                    spawn,
                    SceneObject(name = "NorthWall", className = SceneClassName.Part, position = Vec3(0f, 4f, -18f), size = Vec3(36f, 8f, 2f), colorHex = 0xFF3E355CL, material = PartMaterial.Basalt),
                    SceneObject(name = "CenterCover", className = SceneClassName.WedgePart, position = Vec3(0f, 2f, -4f), size = Vec3(6f, 4f, 6f), colorHex = 0xFF9B6BFFL, material = PartMaterial.Metal),
                    SceneObject(name = "LeftCover", className = SceneClassName.Part, position = Vec3(-10f, 2.5f, -6f), size = Vec3(4f, 5f, 4f), colorHex = 0xFFFF7AA2L, material = PartMaterial.SmoothPlastic),
                    SceneObject(name = "RightCover", className = SceneClassName.Part, position = Vec3(10f, 2.5f, -6f), size = Vec3(4f, 5f, 4f), colorHex = 0xFF63E6BEL, material = PartMaterial.SmoothPlastic)
                )
                val scripts = listOf(
                    ScriptFile(
                        name = "RoundManager",
                        type = ScriptType.Script,
                        content = """-- Arena Round Loop
local ReplicatedStorage = game:GetService("ReplicatedStorage")
local ROUND_TIME = 90
local INTERMISSION = 10

local status = Instance.new("StringValue")
status.Name = "RoundStatus"
status.Parent = ReplicatedStorage

task.spawn(function()
    while true do
        for t = INTERMISSION, 1, -1 do
            status.Value = "Intermission: " .. t .. "s"
            task.wait(1)
        end
        for t = ROUND_TIME, 1, -1 do
            status.Value = "Match Active: " .. t .. "s"
            task.wait(1)
        end
    end
end)
"""
                    )
                )
                CrabbyProject(
                    id = id,
                    name = name,
                    description = "Compact combat arena with cover geometry and round timer.",
                    template = template,
                    createdAt = now,
                    updatedAt = now,
                    objects = objects,
                    scripts = scripts,
                    terrain = defaultTerrainGrid(),
                    accentHex = 0xFFFF7AA2L
                )
            }

            else -> {
                val objects = listOf(
                    baseplate,
                    spawn,
                    SceneObject(
                        name = "CenterBlock",
                        className = SceneClassName.Part,
                        position = Vec3(0f, 2f, -4f),
                        size = Vec3(4f, 4f, 4f),
                        colorHex = 0xFF9B6BFFL,
                        material = PartMaterial.SmoothPlastic
                    ),
                    SceneObject(
                        name = "AccentOrb",
                        className = SceneClassName.SpherePart,
                        position = Vec3(6f, 2.5f, -4f),
                        size = Vec3(3f, 3f, 3f),
                        colorHex = 0xFFCDB4FFL,
                        material = PartMaterial.Neon
                    )
                )
                val scripts = listOf(
                    ScriptFile(
                        name = "MainServer",
                        type = ScriptType.Script,
                        content = """-- Welcome to Crabby Studio!
local Players = game:GetService("Players")

Players.PlayerAdded:Connect(function(player)
    print("Welcome to $name, " .. player.Name .. "!")
end)
"""
                    )
                )
                CrabbyProject(
                    id = id,
                    name = name,
                    description = "Clean baseplate starter ready for building and Luau scripting.",
                    template = "Baseplate",
                    createdAt = now,
                    updatedAt = now,
                    objects = objects,
                    scripts = scripts,
                    terrain = defaultTerrainGrid(),
                    accentHex = 0xFF9B6BFFL
                )
            }
        }
    }

    private fun defaultTerrainGrid(): List<TerrainCell> {
        val cells = mutableListOf<TerrainCell>()
        for (x in -3..3) {
            for (z in -3..3) {
                cells.add(TerrainCell(gridX = x, gridZ = z, height = 0f, material = TerrainMaterial.Grass))
            }
        }
        return cells
    }
}
