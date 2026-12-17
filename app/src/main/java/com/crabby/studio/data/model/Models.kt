package com.crabby.studio.data.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class Vec3(
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f
)

@Serializable
enum class SceneClassName(val displayName: String, val isContainer: Boolean = false) {
    Part("Part"),
    WedgePart("WedgePart"),
    SpherePart("Sphere"),
    CylinderPart("Cylinder"),
    SpawnLocation("SpawnLocation"),
    Model("Model", isContainer = true),
    Folder("Folder", isContainer = true),
    PointLight("PointLight"),
    Script("Script"),
    LocalScript("LocalScript"),
    ModuleScript("ModuleScript")
}

@Serializable
enum class PartMaterial(val label: String) {
    SmoothPlastic("SmoothPlastic"),
    Plastic("Plastic"),
    Neon("Neon"),
    Wood("Wood"),
    Metal("Metal"),
    Glass("Glass"),
    Marble("Marble"),
    Grass("Grass"),
    Basalt("Basalt")
}

@Serializable
enum class TerrainMaterial(val label: String, val colorHex: Long) {
    Grass("Grass", 0xFF3E7B48),
    Rock("Rock", 0xFF6B6874),
    Sand("Sand", 0xFFC7B27C),
    Water("Water", 0xFF2D76B8),
    Snow("Snow", 0xFFDCE4F2),
    Basalt("Basalt", 0xFF352F42)
}

@Serializable
data class SceneObject(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val className: SceneClassName,
    val parentId: String? = null,
    val serviceRoot: String = "Workspace",
    val position: Vec3 = Vec3(0f, 2f, 0f),
    val rotation: Vec3 = Vec3(0f, 0f, 0f),
    val size: Vec3 = Vec3(4f, 2f, 4f),
    val colorHex: Long = 0xFF9B6BFF,
    val material: PartMaterial = PartMaterial.SmoothPlastic,
    val anchored: Boolean = true,
    val canCollide: Boolean = true,
    val transparency: Float = 0f,
    val visible: Boolean = true,
    val locked: Boolean = false
)

@Serializable
enum class ScriptType(val label: String, val defaultService: String) {
    Script("Script", "ServerScriptService"),
    LocalScript("LocalScript", "StarterPlayerScripts"),
    ModuleScript("ModuleScript", "ReplicatedStorage")
}

@Serializable
data class ScriptFile(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val type: ScriptType = ScriptType.Script,
    val serviceRoot: String = type.defaultService,
    val content: String = "",
    val lastModified: Long = System.currentTimeMillis()
)

@Serializable
data class TerrainCell(
    val gridX: Int,
    val gridZ: Int,
    val height: Float = 0f,
    val material: TerrainMaterial = TerrainMaterial.Grass
)

@Serializable
data class CrabbyProject(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val template: String = "Baseplate",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val objects: List<SceneObject> = emptyList(),
    val scripts: List<ScriptFile> = emptyList(),
    val terrain: List<TerrainCell> = emptyList(),
    val accentHex: Long = 0xFF9B6BFF,
    val robloxUniverseId: String = "",
    val robloxPlaceId: String = "",
    val lastPublishedVersion: Int? = null,
    val lastPublishedAt: Long? = null,
    val robloxVisibility: String = "PRIVATE",
    val addedToRobloxProfile: Boolean = false
)

data class RobloxUniverseInfo(
    val universeId: String,
    val displayName: String,
    val description: String,
    val visibility: String,
    val desktopEnabled: Boolean,
    val mobileEnabled: Boolean,
    val tabletEnabled: Boolean,
    val consoleEnabled: Boolean,
    val voiceChatEnabled: Boolean,
    val updateTime: String
)

@Serializable
enum class AuthMethod {
    NONE,
    LOCAL_GUEST,
    ROBLOX_OAUTH_PKCE,
    ROBLOX_QUICK_SIGN_IN
}

@Serializable
data class RobloxUserSession(
    val userId: String = "",
    val username: String = "Builder",
    val displayName: String = "Crabby Builder",
    val avatarUrl: String = "",
    val authMethod: AuthMethod = AuthMethod.NONE,
    val accessToken: String = "",
    val refreshToken: String = "",
    val expiresAtEpochMs: Long = 0L
) {
    val isSignedIn: Boolean
        get() = authMethod != AuthMethod.NONE

    val isExpired: Boolean
        get() = expiresAtEpochMs > 0L && System.currentTimeMillis() > expiresAtEpochMs
}

@Serializable
data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Serializable
data class ChatSession(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val updatedAt: Long = System.currentTimeMillis(),
    val messages: List<ChatMessage> = emptyList()
)

@Serializable
enum class MarketplaceCategory(val label: String) {
    ALL("All"),
    MODELS("Models"),
    SCRIPTS("Scripts"),
    UI_TEMPLATES("UI Templates"),
    GAME_TEMPLATES("Game Templates"),
    BUILDING("Building"),
    COMMUNITY("Community")
}

data class MarketplaceAsset(
    val id: String,
    val title: String,
    val creator: String,
    val category: MarketplaceCategory,
    val rating: Float,
    val installs: Int,
    val description: String,
    val tags: List<String>,
    val sourceBadge: String,
    val previewColorHex: Long,
    val luauCode: String? = null,
    val scriptName: String? = null,
    val scriptType: ScriptType = ScriptType.Script,
    val prefabObjects: List<SceneObject> = emptyList()
)

data class LessonSection(
    val heading: String,
    val body: String,
    val codeSnippet: String? = null
)

data class Lesson(
    val id: String,
    val title: String,
    val category: String,
    val difficulty: String,
    val durationMinutes: Int,
    val summary: String,
    val sections: List<LessonSection>,
    val starterCode: String,
    val quizQuestion: String,
    val quizOptions: List<String>,
    val quizCorrectIndex: Int
)

@Serializable
data class AppNotification(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val body: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false,
    val tag: String = "Studio"
)

data class McpLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val clientLabel: String,
    val method: String,
    val summary: String,
    val success: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)

@Serializable
data class AppSettings(
    val themePreset: String = "AMETHYST_OBSIDIAN",
    val accentPreset: String = "LAVENDER",
    val editorFontSizeSp: Int = 13,
    val editorTabSize: Int = 4,
    val editorWordWrap: Boolean = false,
    val editorAutoComplete: Boolean = true,
    val editorLineNumbers: Boolean = true,
    val editorAutoIndent: Boolean = true,
    val hapticFeedback: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val aiProvider: String = "BUILT_IN",
    val aiApiKey: String = "",
    val aiModel: String = "gemini-2.0-flash",
    val robloxOAuthClientId: String = "",
    val robloxOpenCloudApiKey: String = "",
    val analyticsEnabled: Boolean = false,
    val hasCompletedOnboarding: Boolean = false,
    val mcpPort: Int = 3842,
    val mcpAuthToken: String = "crabby_mcp_${UUID.randomUUID().toString().take(10)}",
    val mcpPublicRelayUrl: String = ""
)
