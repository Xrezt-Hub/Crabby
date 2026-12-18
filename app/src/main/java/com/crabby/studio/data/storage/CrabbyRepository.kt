package com.crabby.studio.data.storage

import com.crabby.studio.data.catalog.RobloxTemplatesCatalog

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
        return RobloxTemplatesCatalog.buildProject(name, template)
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
