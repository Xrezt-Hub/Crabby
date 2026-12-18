package com.crabby.studio.data.roblox

import android.content.Context
import com.crabby.studio.data.model.CrabbyProject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

enum class RobloxTemplateKind(val tabLabel: String) {
    GENERIC("Blank"),
    GAMEPLAY("Gameplay"),
    THEME("Themed");

    companion object {
        fun parse(raw: String): RobloxTemplateKind = when (raw) {
            "Generic" -> GENERIC
            "Gameplay" -> GAMEPLAY
            else -> THEME
        }
    }
}

data class OfficialRobloxTemplate(
    val universeId: Long,
    val placeId: Long,
    val name: String,
    val kind: RobloxTemplateKind,
    val localFallbackId: String = name,
    val accentHex: Long = 0xFF6BA8FF,
    val skyHex: Long = 0xFF5FA8F5
)

data class TemplateDownloadResult(
    val project: CrabbyProject,
    val sourceLabel: String // e.g. "Roblox CDN v42" or "Cached Roblox .rbxl"
)

/**
 * Ported directly from Rustudio (`src/start_page/templates.rs`, `crates/rustudio-account/src/cloud.rs` & `session.rs`):
 * 1. Fetches Roblox Studio's live template catalog from `https://develop.roblox.com/v1/gametemplates` (public, no login needed).
 * 2. Fetches official 256x256 Roblox template thumbnails from `https://thumbnails.roblox.com/v1/games/icons` (public, cached on disk).
 * 3. Downloads real Roblox `.rbxl` / `.rbxlx` template place files from `https://assetdelivery.roblox.com/v2/assetId/<placeId>`
 *    using Roblox Studio's exact User-Agent and `.ROBLOSECURITY` session cookie, caches them locally, and parses both Zstd & LZ4 `.rbxl`.
 */
object RobloxTemplateService {

    private const val STUDIO_ASSET_USER_AGENT =
        "RobloxStudio/WinInet RobloxApp/0.744.0.7441077 (GlobalDist; RobloxDirectDownload)"

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    /**
     * Exact 16 official Roblox Studio templates (universeId, rootPlaceId, name, kind)
     * matching Rustudio's `templates.rs::MEASURED` list for instant startup & offline fallback.
     */
    val measuredOfficialTemplates: List<OfficialRobloxTemplate> = listOf(
        OfficialRobloxTemplate(28220420L, 95206881L, "Baseplate", RobloxTemplateKind.GENERIC, "Baseplate", 0xFF6BA8FF, 0xFF5FA8F5),
        OfficialRobloxTemplate(2464612126L, 6560363541L, "Classic Baseplate", RobloxTemplateKind.GENERIC, "Classic Baseplate", 0xFF8C92A4, 0xFF66A6F0),
        OfficialRobloxTemplate(28223770L, 95206192L, "Flat Terrain", RobloxTemplateKind.GENERIC, "Flat Terrain", 0xFF4CAF50, 0xFF62B8FF),
        OfficialRobloxTemplate(6314775459L, 18636963376L, "Platformer", RobloxTemplateKind.GAMEPLAY, "Obby", 0xFF00E5FF, 0xFF4B8BF5),
        OfficialRobloxTemplate(6106389365L, 17823019220L, "Laser Tag", RobloxTemplateKind.GAMEPLAY, "Team FFA Arena", 0xFFFF9100, 0xFF3E6BB8),
        OfficialRobloxTemplate(10774682086L, 84442400172515L, "Boneheads", RobloxTemplateKind.GAMEPLAY, "Capture the Flag", 0xFF448AFF, 0xFF5FA8F5),
        OfficialRobloxTemplate(6680068955L, 110446511895848L, "UGC Homestore", RobloxTemplateKind.THEME, "Move It Simulator", 0xFFFFD54F, 0xFF5CC4FF),
        OfficialRobloxTemplate(6106388692L, 17823017290L, "FPS System", RobloxTemplateKind.GAMEPLAY, "Team FFA Arena", 0xFFFF5252, 0xFF4678C9),
        OfficialRobloxTemplate(5557500170L, 16078915506L, "Racing", RobloxTemplateKind.GAMEPLAY, "Racing", 0xFFFF5252, 0xFF66B2FF),
        OfficialRobloxTemplate(93412282L, 203812057L, "Classic Obby", RobloxTemplateKind.GAMEPLAY, "Obby", 0xFFFF6B9D, 0xFF58A6FF),
        OfficialRobloxTemplate(202770430L, 520390648L, "Village", RobloxTemplateKind.THEME, "Village", 0xFF81C784, 0xFF6EC6FF),
        OfficialRobloxTemplate(93411794L, 203810088L, "Castle", RobloxTemplateKind.THEME, "Castle", 0xFF90A4AE, 0xFF5B9BD5),
        OfficialRobloxTemplate(138962641L, 366130569L, "Suburban", RobloxTemplateKind.THEME, "Suburban", 0xFF64B5F6, 0xFF70C1FF),
        OfficialRobloxTemplate(107387509L, 264719325L, "Pirate Island", RobloxTemplateKind.THEME, "Pirate Island", 0xFF26C6DA, 0xFF4FC3F7),
        OfficialRobloxTemplate(142606178L, 379736082L, "Starting Place", RobloxTemplateKind.THEME, "Village", 0xFFFFB74D, 0xFF78B7F0),
        OfficialRobloxTemplate(4594822820L, 13165709401L, "Modern City", RobloxTemplateKind.THEME, "City", 0xFF7C4DFF, 0xFF4678C9)
    )

    suspend fun fetchOfficialTemplates(): List<OfficialRobloxTemplate> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("https://develop.roblox.com/v1/gametemplates")
                .header("Accept", "application/json")
                .get()
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext measuredOfficialTemplates
                val body = resp.body?.string().orEmpty()
                val root = JSONObject(body)
                val rows = root.optJSONArray("data") ?: return@withContext measuredOfficialTemplates
                val byPlace = measuredOfficialTemplates.associateBy { it.placeId }
                val out = mutableListOf<OfficialRobloxTemplate>()
                for (i in 0 until rows.length()) {
                    val row = rows.optJSONObject(i) ?: continue
                    val u = row.optJSONObject("universe") ?: continue
                    val uId = u.optLong("id", 0L)
                    val pId = u.optLong("rootPlaceId", 0L)
                    val name = u.optString("name", "").trim()
                    if (uId <= 0L || pId <= 0L || name.isBlank()) continue
                    val kind = RobloxTemplateKind.parse(row.optString("gameTemplateType", "Theme"))
                    val known = byPlace[pId]
                    out.add(
                        OfficialRobloxTemplate(
                            universeId = uId,
                            placeId = pId,
                            name = name,
                            kind = kind,
                            localFallbackId = known?.localFallbackId ?: mapFallbackTemplate(name),
                            accentHex = known?.accentHex ?: 0xFF6BA8FF,
                            skyHex = known?.skyHex ?: 0xFF5FA8F5
                        )
                    )
                }
                if (out.isNotEmpty()) out else measuredOfficialTemplates
            }
        }.getOrElse { measuredOfficialTemplates }
    }

    suspend fun fetchTemplateIcons(
        context: Context,
        templates: List<OfficialRobloxTemplate>
    ): Map<Long, String> = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "roblox_template_icons").apply { mkdirs() }
        val result = mutableMapOf<Long, String>()
        val missing = mutableListOf<Long>()

        for (t in templates) {
            val file = File(dir, "${t.universeId}.png")
            if (file.isFile && file.length() > 128L) {
                result[t.universeId] = file.absolutePath
            } else {
                missing.add(t.universeId)
            }
        }

        if (missing.isEmpty()) return@withContext result

        runCatching {
            for (chunk in missing.chunked(50)) {
                val ids = chunk.joinToString(",")
                val url = "https://thumbnails.roblox.com/v1/games/icons?universeIds=$ids&size=256x256&format=Png&isCircular=false"
                val req = Request.Builder().url(url).get().build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use
                    val arr = JSONObject(resp.body?.string().orEmpty()).optJSONArray("data") ?: return@use
                    for (i in 0 until arr.length()) {
                        val item = arr.optJSONObject(i) ?: continue
                        val targetId = item.optLong("targetId", 0L)
                        val state = item.optString("state", "")
                        val imgUrl = item.optString("imageUrl", "")
                        if (targetId <= 0L || state != "Completed" || imgUrl.isBlank()) continue
                        runCatching {
                            client.newCall(Request.Builder().url(imgUrl).get().build()).execute().use { imgResp ->
                                if (imgResp.isSuccessful) {
                                    val pngBytes = imgResp.body?.bytes()
                                    if (pngBytes != null && pngBytes.size > 128) {
                                        val outFile = File(dir, "$targetId.png")
                                        outFile.writeBytes(pngBytes)
                                        result[targetId] = outFile.absolutePath
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        result
    }

    /**
     * Downloads the REAL Roblox `.rbxl` / `.rbxlx` template place file from Roblox AssetDelivery
     * (matching Rustudio `cloud.rs::descriptor` + `download` + `session.rs::STUDIO_ASSET_USER_AGENT`),
     * caches it locally, and decodes it (both Zstd & LZ4 chunks) into a CrabbyProject.
     */
    suspend fun downloadAndParseTemplate(
        context: Context,
        template: OfficialRobloxTemplate,
        projectName: String,
        robloxCookieOrToken: String?
    ): Result<TemplateDownloadResult> = withContext(Dispatchers.IO) {
        val cacheDir = File(context.cacheDir, "roblox_templates/${template.placeId}").apply { mkdirs() }
        val cachedFile = cacheDir.listFiles()
            ?.filter { it.name.startsWith("v") && (it.name.endsWith(".rbxl") || it.name.endsWith(".rbxlx")) }
            ?.maxByOrNull { it.lastModified() }

        val cookie = robloxCookieOrToken?.trim().orEmpty()

        // Try downloading from Roblox Asset Delivery v2 (with v1 fallback), matching Rustudio
        val downloaded = runCatching {
            val descBuilder = Request.Builder()
                .url("https://assetdelivery.roblox.com/v2/assetId/${template.placeId}")
                .header("Accept", "application/json")
                .header("User-Agent", STUDIO_ASSET_USER_AGENT)
                .header("Roblox-Place-Id", template.placeId.toString())

            if (cookie.isNotBlank()) {
                descBuilder.header("Cookie", ".ROBLOSECURITY=$cookie")
            }

            client.newCall(descBuilder.build()).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (resp.code == 401 || resp.code == 403) {
                    error("Sign in to Roblox first to download official ${template.name} (.rbxl)")
                }
                val versionNum = resp.header("roblox-assetversionnumber")?.trim()?.toLongOrNull() ?: 0L
                val json = JSONObject(text)
                val locations = json.optJSONArray("locations")
                val cdnUrl = locations?.optJSONObject(0)?.optString("location", "").orEmpty()
                if (cdnUrl.isBlank()) {
                    val errMsg = json.optJSONArray("errors")?.optJSONObject(0)?.optString("message")
                        ?: "HTTP ${resp.code}"
                    error("Roblox AssetDelivery: $errMsg")
                }

                val cdnReq = Request.Builder()
                    .url(cdnUrl)
                    .header("User-Agent", STUDIO_ASSET_USER_AGENT)
                    .get()
                    .build()

                client.newCall(cdnReq).execute().use { cdnResp ->
                    if (!cdnResp.isSuccessful) error("CDN download HTTP ${cdnResp.code}")
                    val bytes = cdnResp.body?.bytes() ?: error("Empty place file")
                    val isXml = bytes.size >= 7 &&
                        String(bytes, 0, 7, Charsets.US_ASCII) == "<roblox" &&
                        (bytes.size < 8 || bytes[7] != '!'.code.toByte())
                    val ext = if (isXml) "rbxlx" else "rbxl"
                    val target = File(cacheDir, "v$versionNum.$ext")
                    target.writeBytes(bytes)
                    Pair(bytes, "Official Roblox CDN v$versionNum")
                }
            }
        }

        val (bytes, sourceLabel) = downloaded.getOrElse { err ->
            if (cachedFile != null && cachedFile.isFile) {
                Pair(cachedFile.readBytes(), "Cached Roblox ${cachedFile.name}")
            } else {
                return@withContext Result.failure(err)
            }
        }

        parsePlaceBytes(bytes, projectName, template, sourceLabel)
    }

    private fun parsePlaceBytes(
        bytes: ByteArray,
        projectName: String,
        template: OfficialRobloxTemplate,
        sourceLabel: String
    ): Result<TemplateDownloadResult> {
        val isXml = bytes.size >= 7 &&
            String(bytes, 0, 7, Charsets.US_ASCII) == "<roblox" &&
            (bytes.size < 8 || bytes[7] != '!'.code.toByte())

        return if (isXml) {
            runCatching {
                val proj = RbxlxSerializer.importFromRbxlx(String(bytes, Charsets.UTF_8), projectName)
                    .copy(template = template.name, accentHex = template.accentHex)
                TemplateDownloadResult(proj, sourceLabel)
            }
        } else {
            RbxlBinaryParser.parseToProject(bytes, projectName, template.name, template.accentHex)
                .map { TemplateDownloadResult(it, sourceLabel) }
        }
    }

    private fun mapFallbackTemplate(name: String): String = when {
        name.contains("Classic Baseplate", true) -> "Classic Baseplate"
        name.contains("Baseplate", true) -> "Baseplate"
        name.contains("Flat Terrain", true) -> "Flat Terrain"
        name.contains("Obby", true) || name.contains("Platformer", true) -> "Obby"
        name.contains("Racing", true) -> "Racing"
        name.contains("Village", true) || name.contains("Starting", true) -> "Village"
        name.contains("Castle", true) -> "Castle"
        name.contains("Suburban", true) -> "Suburban"
        name.contains("Pirate", true) -> "Pirate Island"
        name.contains("City", true) -> "City"
        name.contains("FPS", true) || name.contains("Laser", true) -> "Team FFA Arena"
        name.contains("Homestore", true) -> "Move It Simulator"
        else -> "Baseplate"
    }
}
