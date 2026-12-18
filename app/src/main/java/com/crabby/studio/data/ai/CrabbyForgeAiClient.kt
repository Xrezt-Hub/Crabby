package com.crabby.studio.data.ai

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.crabby.studio.data.model.AppSettings
import com.crabby.studio.data.model.PartMaterial
import com.crabby.studio.data.model.SceneClassName
import com.crabby.studio.data.model.SceneObject
import com.crabby.studio.data.model.Vec3
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.util.UUID
import java.util.concurrent.TimeUnit

enum class ForgeGfxType(
    val label: String,
    val width: Int,
    val height: Int,
    val aspectHint: String
) {
    THUMBNAIL("Thumbnail 16:9", 1280, 720, "16:9 widescreen Roblox game thumbnail"),
    ICON("Game Icon 1:1", 768, 768, "1:1 square Roblox game icon")
}

enum class ForgeGfxStyle(
    val label: String,
    val directives: String
) {
    BLENDER_GFX(
        "Blender 3D GFX",
        "Roblox R6 blocky characters, crisp Blender 3D GFX render, volumetric rim lighting, glossy PBR plastic material, dramatic action depth of field, high-CTR composition, no watermark"
    ),
    CARTOONY_CTR(
        "Cartoony High-CTR",
        "vibrant stylized Roblox game art, expressive blocky avatar face, bold saturated colors, clean studio lighting, dynamic focal composition, high click-through rate, no watermark"
    ),
    CYBERPUNK_NEON(
        "Cyberpunk Neon",
        "futuristic cyberpunk Roblox game scene, glowing cyan and amethyst neon accents, dark obsidian atmosphere, glossy reflections, Blender 3D render, no watermark"
    )
}

data class Forge3DResult(
    val model: Forged3DModel,
    val usedCloudAi: Boolean,
    val engineLabel: String,
    val note: String? = null
)

data class ForgeGuiResult(
    val design: ForgedGuiDesign,
    val usedCloudAi: Boolean,
    val engineLabel: String,
    val note: String? = null
)

data class ForgeGfxResult(
    val bitmap: Bitmap,
    val imageBytes: ByteArray,
    val promptUsed: String,
    val type: ForgeGfxType,
    val style: ForgeGfxStyle,
    val seed: Int
)

/**
 * Free-Tier Neural AI Client for Crabby Forge AI:
 * - Supports Free Google AI Studio Gemini API (gemini-2.5-flash / gemini-2.0-flash) and OpenRouter Free models (BYOK).
 * - Generates arbitrary multi-part 3D Roblox Models (JSON -> SceneObject hierarchy) and custom runnable Luau ScreenGuis.
 * - Generates free Roblox GFX Thumbnails (16:9) & Game Icons (1:1) via Pollinations.ai (zero API key required).
 * - Gracefully falls back to the offline CrabbyForgeEngine procedural builder when offline or unconfigured.
 */
object CrabbyForgeAiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    fun hasCloudAiConfigured(settings: AppSettings): Boolean {
        return settings.aiApiKey.trim().isNotEmpty() &&
            settings.aiProvider in listOf("GEMINI", "OPENROUTER", "OPENAI")
    }

    fun activeEngineLabel(settings: AppSettings): String {
        if (!hasCloudAiConfigured(settings)) return "OFFLINE PROCEDURAL"
        return when (settings.aiProvider) {
            "GEMINI" -> "GEMINI FREE AI (${settings.aiModel.ifBlank { "gemini-2.5-flash" }})"
            "OPENROUTER" -> "OPENROUTER FREE AI"
            "OPENAI" -> "OPENAI API"
            else -> "OFFLINE PROCEDURAL"
        }
    }

    // ─── 1. AI 3D MODEL MAKER ────────────────────────────────────────────────────

    suspend fun generate3DModel(
        prompt: String,
        style: ForgeStyle,
        scale: Float,
        materialOverride: PartMaterial?,
        includeBehaviorScript: Boolean,
        settings: AppSettings
    ): Forge3DResult = withContext(Dispatchers.IO) {
        val cleanPrompt = prompt.trim().ifBlank { "Cyberpunk hover car with cyan thrusters" }
        if (!hasCloudAiConfigured(settings)) {
            val offline = CrabbyForgeEngine.forge3DModel(
                prompt = cleanPrompt,
                style = style,
                scale = scale,
                materialOverride = materialOverride,
                includeBehaviorScript = includeBehaviorScript
            )
            return@withContext Forge3DResult(
                model = offline,
                usedCloudAi = false,
                engineLabel = "Offline Procedural"
            )
        }

        val systemPrompt = """
You are Crabby Forge 3D Architect, an expert Roblox 3D model builder.
Design a detailed, recognizable, well-proportioned Roblox 3D Model made of 10 to 22 primitive parts for the user's prompt.
Return ONLY valid raw JSON (no markdown fences, no commentary) matching this exact schema:
{
  "name": "PascalCaseModelName",
  "category": "Short Category",
  "summary": "One sentence describing the forged 3D model.",
  "parts": [
    {
      "name": "PartName",
      "className": "Part | WedgePart | SpherePart | CylinderPart",
      "pos": [0.0, 2.0, 0.0],
      "size": [4.0, 1.5, 4.0],
      "rot": [0.0, 0.0, 0.0],
      "colorHex": "#00F0FF",
      "material": "SmoothPlastic | Metal | Neon | Glass | Wood | Marble | Basalt | Grass",
      "transparency": 0.0
    }
  ],
  "scriptName": "OptionalScriptName",
  "luauScript": "-- Optional short runnable Luau script for workspace:WaitForChild(name)"
}
Rules:
- Keep Y >= 0 so the model sits cleanly above the baseplate (y=0).
- Use cohesive proportions where parts touch and form a recognizable silhouette.
- Use Neon parts sparingly for glowing accents matching the requested style.
- If includeBehaviorScript is false, set scriptName and luauScript to null.
        """.trimIndent()

        val userPrompt = """
Build a Roblox 3D model for: "$cleanPrompt"
Visual Style: ${style.label} (Primary #${hex6(style.primaryHex)}, Accent #${hex6(style.accentHex)}, Surface #${hex6(style.surfaceHex)})
Include Behavior Luau Script: $includeBehaviorScript
        """.trimIndent()

        val result = runCatching {
            val raw = callConfiguredLlmJson(systemPrompt, userPrompt, settings)
            parse3DModelJson(raw, style, scale, materialOverride, includeBehaviorScript, activeEngineLabel(settings))
        }

        if (result.isSuccess) {
            Forge3DResult(
                model = result.getOrThrow(),
                usedCloudAi = true,
                engineLabel = activeEngineLabel(settings)
            )
        } else {
            val offline = CrabbyForgeEngine.forge3DModel(
                prompt = cleanPrompt,
                style = style,
                scale = scale,
                materialOverride = materialOverride,
                includeBehaviorScript = includeBehaviorScript
            )
            Forge3DResult(
                model = offline,
                usedCloudAi = false,
                engineLabel = "Offline Procedural (Fallback)",
                note = "Cloud AI error (${result.exceptionOrNull()?.message?.take(70)}). Used offline engine."
            )
        }
    }

    // ─── 2. AI FORGE GUI BUILDER ─────────────────────────────────────────────────

    suspend fun generateGui(
        prompt: String,
        style: ForgeStyle,
        cornerRadius: Int,
        settings: AppSettings
    ): ForgeGuiResult = withContext(Dispatchers.IO) {
        val cleanPrompt = prompt.trim().ifBlank { "Sci-fi combat health & stamina HUD" }
        if (!hasCloudAiConfigured(settings)) {
            val offline = CrabbyForgeEngine.forgeGui(
                prompt = cleanPrompt,
                style = style,
                cornerRadius = cornerRadius
            )
            return@withContext ForgeGuiResult(
                design = offline,
                usedCloudAi = false,
                engineLabel = "Offline Procedural"
            )
        }

        val systemPrompt = """
You are Crabby Forge GUI, an elite Roblox UI/UX engineer.
Design a custom, high-tech Roblox ScreenGui LocalScript for the user's prompt.
Return ONLY valid raw JSON (no markdown fences, no commentary) matching this exact schema:
{
  "name": "PascalCaseGuiName",
  "category": "Short UI Category",
  "title": "UPPERCASE HEADER TITLE",
  "subtitle": "Short subtitle describing the UI",
  "summary": "One sentence summarizing the generated GUI.",
  "accentHex": "#00F0FF",
  "bgHex": "#141026",
  "elements": [
    {"label": "HEALTH", "kind": "bar", "valueText": "100 / 100", "progress": 0.85},
    {"label": "RANK", "kind": "badge", "valueText": "TIER S"},
    {"label": "EQUIP LOADOUT", "kind": "button", "valueText": "READY"}
  ],
  "luauScript": "-- Complete, runnable Roblox LocalScript placed in StarterPlayerScripts"
}
Rules:
- elements should contain 3 to 6 preview items using kind in ["bar", "button", "badge", "stat"].
- luauScript must be complete, error-free modern Roblox Luau using Players.LocalPlayer, PlayerGui, ScreenGui, Frame, UICorner (CornerRadius = UDim.new(0, $cornerRadius)), UIStroke, and TweenService animations.
        """.trimIndent()

        val userPrompt = """
Create a Roblox GUI for: "$cleanPrompt"
Visual Style: ${style.label} (Primary #${hex6(style.primaryHex)}, Accent #${hex6(style.accentHex)})
Corner Radius: ${cornerRadius}px
        """.trimIndent()

        val result = runCatching {
            val raw = callConfiguredLlmJson(systemPrompt, userPrompt, settings)
            parseGuiJson(raw, style, activeEngineLabel(settings))
        }

        if (result.isSuccess) {
            ForgeGuiResult(
                design = result.getOrThrow(),
                usedCloudAi = true,
                engineLabel = activeEngineLabel(settings)
            )
        } else {
            val offline = CrabbyForgeEngine.forgeGui(
                prompt = cleanPrompt,
                style = style,
                cornerRadius = cornerRadius
            )
            ForgeGuiResult(
                design = offline,
                usedCloudAi = false,
                engineLabel = "Offline Procedural (Fallback)",
                note = "Cloud AI error (${result.exceptionOrNull()?.message?.take(70)}). Used offline engine."
            )
        }
    }

    // ─── 3. FREE ROBLOX GFX THUMBNAIL & ICON STUDIO ──────────────────────────────

    suspend fun generateGfxImage(
        prompt: String,
        type: ForgeGfxType,
        style: ForgeGfxStyle,
        seed: Int,
        settings: AppSettings
    ): Result<ForgeGfxResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanPrompt = prompt.trim().ifBlank { "Cyberpunk samurai fighting a neon mech boss" }

            // If user has a free Gemini/OpenRouter key, optionally enrich the art direction prompt
            val enrichedCore = if (hasCloudAiConfigured(settings)) {
                runCatching {
                    val sys = "Rewrite the user's Roblox game idea into ONE concise, vivid 25-word visual art prompt for a high-CTR Roblox game thumbnail/icon. Output ONLY the prompt text, no quotes or markdown."
                    callConfiguredLlmText(sys, "$cleanPrompt (${style.label}, ${type.aspectHint})", settings)
                        .trim()
                        .replace("\"", "")
                        .take(240)
                        .ifBlank { cleanPrompt }
                }.getOrDefault(cleanPrompt)
            } else {
                cleanPrompt
            }

            val fullPrompt = "$enrichedCore, ${style.directives}, ${type.aspectHint}"
            val encoded = URLEncoder.encode(fullPrompt, "UTF-8").replace("+", "%20")
            val url = "https://image.pollinations.ai/prompt/$encoded?width=${type.width}&height=${type.height}&seed=$seed&nologo=true"

            val req = Request.Builder()
                .url(url)
                .addHeader("User-Agent", "CrabbyStudio-Android/1.0")
                .addHeader("Accept", "image/png,image/jpeg,image/*")
                .get()
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Image service returned HTTP ${resp.code}")
                }
                val bytes = resp.body?.bytes()
                    ?: throw IllegalStateException("Empty image response")
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    ?: throw IllegalStateException("Could not decode generated image")
                ForgeGfxResult(
                    bitmap = bmp,
                    imageBytes = bytes,
                    promptUsed = enrichedCore,
                    type = type,
                    style = style,
                    seed = seed
                )
            }
        }
    }

    suspend fun saveImageToGallery(
        context: Context,
        bytes: ByteArray,
        fileName: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, safeName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/CrabbyForge")
                }
                val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("Failed to create MediaStore entry")
                context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                    ?: throw IllegalStateException("Failed to write image stream")
                "Saved to Pictures/CrabbyForge/$safeName"
            } else {
                val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "CrabbyForge")
                dir.mkdirs()
                val outFile = File(dir, safeName)
                FileOutputStream(outFile).use { it.write(bytes) }
                "Saved to ${outFile.absolutePath}"
            }
        }
    }

    // ─── LLM TRANSPORT LAYER ─────────────────────────────────────────────────────

    private fun callConfiguredLlmJson(systemPrompt: String, userPrompt: String, settings: AppSettings): String {
        return when (settings.aiProvider) {
            "GEMINI" -> callGemini(systemPrompt, userPrompt, settings.aiApiKey.trim(), settings.aiModel.ifBlank { "gemini-2.5-flash" }, expectJson = true)
            "OPENROUTER" -> callOpenAiCompatible(
                endpoint = "https://openrouter.ai/api/v1/chat/completions",
                systemPrompt = systemPrompt,
                userPrompt = userPrompt,
                apiKey = settings.aiApiKey.trim(),
                model = settings.aiModel.ifBlank { "meta-llama/llama-3.3-70b-instruct:free" },
                extraHeaders = mapOf("HTTP-Referer" to "https://github.com/Xrezt-Hub/Crabby", "X-Title" to "Crabby Forge AI")
            )
            else -> callOpenAiCompatible(
                endpoint = "https://api.openai.com/v1/chat/completions",
                systemPrompt = systemPrompt,
                userPrompt = userPrompt,
                apiKey = settings.aiApiKey.trim(),
                model = settings.aiModel.ifBlank { "gpt-4o-mini" }
            )
        }
    }

    private fun callConfiguredLlmText(systemPrompt: String, userPrompt: String, settings: AppSettings): String {
        return when (settings.aiProvider) {
            "GEMINI" -> callGemini(systemPrompt, userPrompt, settings.aiApiKey.trim(), settings.aiModel.ifBlank { "gemini-2.5-flash" }, expectJson = false)
            "OPENROUTER" -> callOpenAiCompatible(
                endpoint = "https://openrouter.ai/api/v1/chat/completions",
                systemPrompt = systemPrompt,
                userPrompt = userPrompt,
                apiKey = settings.aiApiKey.trim(),
                model = settings.aiModel.ifBlank { "meta-llama/llama-3.3-70b-instruct:free" },
                extraHeaders = mapOf("HTTP-Referer" to "https://github.com/Xrezt-Hub/Crabby", "X-Title" to "Crabby Forge AI")
            )
            else -> callOpenAiCompatible(
                endpoint = "https://api.openai.com/v1/chat/completions",
                systemPrompt = systemPrompt,
                userPrompt = userPrompt,
                apiKey = settings.aiApiKey.trim(),
                model = settings.aiModel.ifBlank { "gpt-4o-mini" }
            )
        }
    }

    private fun callGemini(
        systemPrompt: String,
        userPrompt: String,
        apiKey: String,
        model: String,
        expectJson: Boolean
    ): String {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"
        val payload = JSONObject().apply {
            put("systemInstruction", JSONObject().apply {
                put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
            })
            put("contents", JSONArray().put(JSONObject().apply {
                put("role", "user")
                put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
            }))
            put("generationConfig", JSONObject().apply {
                put("temperature", 0.55)
                if (expectJson) put("responseMimeType", "application/json")
            })
        }

        val req = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IllegalStateException("Gemini HTTP ${resp.code}")
            val root = JSONObject(body)
            return root.getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")
        }
    }

    private fun callOpenAiCompatible(
        endpoint: String,
        systemPrompt: String,
        userPrompt: String,
        apiKey: String,
        model: String,
        extraHeaders: Map<String, String> = emptyMap()
    ): String {
        val payload = JSONObject().apply {
            put("model", model)
            put("temperature", 0.55)
            put("messages", JSONArray().apply {
                put(JSONObject().put("role", "system").put("content", systemPrompt))
                put(JSONObject().put("role", "user").put("content", userPrompt))
            })
        }
        val builder = Request.Builder()
            .url(endpoint)
            .addHeader("Authorization", "Bearer $apiKey")
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
        extraHeaders.forEach { (k, v) -> builder.addHeader(k, v) }

        client.newCall(builder.build()).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
            val root = JSONObject(body)
            return root.getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content")
        }
    }

    // ─── JSON PARSERS ────────────────────────────────────────────────────────────

    private fun extractJsonObject(raw: String): JSONObject {
        val trimmed = raw.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = trimmed.indexOf('{')
        val end = trimmed.lastIndexOf('}')
        if (start < 0 || end <= start) throw IllegalStateException("Invalid JSON response")
        return JSONObject(trimmed.substring(start, end + 1))
    }

    private fun parseHexColor(hexStr: String?, fallback: Long): Long {
        if (hexStr.isNullOrBlank()) return fallback
        val clean = hexStr.trim().removePrefix("#").removePrefix("0x").removePrefix("0X")
        return runCatching {
            when (clean.length) {
                6 -> 0xFF000000L or clean.toLong(16)
                8 -> clean.toLong(16)
                else -> fallback
            }
        }.getOrDefault(fallback)
    }

    private fun parseVec3(arr: JSONArray?, default: Vec3, min: Float, max: Float): Vec3 {
        if (arr == null || arr.length() < 3) return default
        return Vec3(
            x = arr.optDouble(0, default.x.toDouble()).toFloat().coerceIn(min, max),
            y = arr.optDouble(1, default.y.toDouble()).toFloat().coerceIn(min, max),
            z = arr.optDouble(2, default.z.toDouble()).toFloat().coerceIn(min, max)
        )
    }

    private fun parse3DModelJson(
        raw: String,
        style: ForgeStyle,
        scale: Float,
        materialOverride: PartMaterial?,
        includeBehaviorScript: Boolean,
        engineLabel: String
    ): Forged3DModel {
        val obj = extractJsonObject(raw)
        val modelName = obj.optString("name", "AiForgedModel")
            .replace(Regex("[^A-Za-z0-9_]"), "")
            .ifBlank { "AiForgedModel" }
        val category = obj.optString("category", "AI 3D Model").ifBlank { "AI 3D Model" }
        val summary = obj.optString("summary", "AI-forged multi-part 3D Roblox model.")
        val partsArr = obj.optJSONArray("parts") ?: throw IllegalStateException("Missing parts array")
        if (partsArr.length() == 0) throw IllegalStateException("Empty parts array")

        val rootId = UUID.randomUUID().toString()
        val objects = mutableListOf(
            SceneObject(
                id = rootId,
                name = modelName,
                className = SceneClassName.Model,
                position = Vec3(0f, 0f, 0f)
            )
        )

        val maxParts = minOf(partsArr.length(), 32)
        for (i in 0 until maxParts) {
            val p = partsArr.optJSONObject(i) ?: continue
            val pName = p.optString("name", "Part_${i + 1}").ifBlank { "Part_${i + 1}" }
            val cls = when (p.optString("className", "Part").lowercase()) {
                "wedgepart", "wedge" -> SceneClassName.WedgePart
                "spherepart", "sphere", "ball" -> SceneClassName.SpherePart
                "cylinderpart", "cylinder" -> SceneClassName.CylinderPart
                else -> SceneClassName.Part
            }
            val pos = parseVec3(p.optJSONArray("pos"), Vec3(0f, 2f, 0f), -45f, 45f)
            val size = parseVec3(p.optJSONArray("size"), Vec3(2f, 2f, 2f), 0.15f, 40f)
            val rot = parseVec3(p.optJSONArray("rot"), Vec3(0f, 0f, 0f), -360f, 360f)
            val color = parseHexColor(p.optString("colorHex"), style.accentHex)
            val mat = materialOverride ?: when (p.optString("material", "").lowercase()) {
                "neon" -> PartMaterial.Neon
                "metal" -> PartMaterial.Metal
                "glass" -> PartMaterial.Glass
                "wood" -> PartMaterial.Wood
                "marble" -> PartMaterial.Marble
                "basalt" -> PartMaterial.Basalt
                "grass" -> PartMaterial.Grass
                "plastic" -> PartMaterial.Plastic
                else -> PartMaterial.SmoothPlastic
            }
            val transparency = p.optDouble("transparency", 0.0).toFloat().coerceIn(0f, 0.9f)

            objects += SceneObject(
                name = pName,
                className = cls,
                parentId = rootId,
                position = Vec3(pos.x * scale, pos.y * scale, pos.z * scale),
                size = Vec3(size.x * scale, size.y * scale, size.z * scale),
                rotation = rot,
                colorHex = color,
                material = mat,
                anchored = true,
                canCollide = true,
                transparency = transparency
            )
        }

        if (objects.size < 2) throw IllegalStateException("No valid parts parsed")

        val scriptName = if (includeBehaviorScript) obj.optString("scriptName", "").takeIf { it.isNotBlank() && it != "null" } else null
        val luauScript = if (includeBehaviorScript) obj.optString("luauScript", "").takeIf { it.isNotBlank() && it != "null" } else null

        return Forged3DModel(
            name = modelName,
            category = category,
            style = style,
            objects = objects,
            optionalScriptName = scriptName,
            optionalLuauScript = luauScript,
            summary = summary,
            poweredBy = engineLabel
        )
    }

    private fun parseGuiJson(raw: String, style: ForgeStyle, engineLabel: String): ForgedGuiDesign {
        val obj = extractJsonObject(raw)
        val name = obj.optString("name", "AiForgeGui")
            .replace(Regex("[^A-Za-z0-9_]"), "")
            .ifBlank { "AiForgeGui" }
        val category = obj.optString("category", "AI Custom UI")
        val title = obj.optString("title", "FORGED INTERFACE").uppercase().take(32)
        val subtitle = obj.optString("subtitle", "AI-Generated Roblox ScreenGui")
        val summary = obj.optString("summary", "Generated custom Roblox ScreenGui via $engineLabel.")
        val accentHex = parseHexColor(obj.optString("accentHex"), style.accentHex)
        val bgHex = parseHexColor(obj.optString("bgHex"), style.primaryHex)
        val luau = obj.optString("luauScript", "").trim()
        if (luau.length < 24) throw IllegalStateException("Missing Luau script in AI response")

        val elementsArr = obj.optJSONArray("elements")
        val elements = mutableListOf<ForgedGuiElement>()
        if (elementsArr != null) {
            for (i in 0 until minOf(elementsArr.length(), 8)) {
                val el = elementsArr.optJSONObject(i) ?: continue
                elements += ForgedGuiElement(
                    label = el.optString("label", "ITEM ${i + 1}"),
                    kind = el.optString("kind", "stat").lowercase(),
                    valueText = el.optString("valueText", ""),
                    progress = if (el.has("progress") && !el.isNull("progress")) {
                        el.optDouble("progress", 0.75).toFloat().coerceIn(0.05f, 1f)
                    } else null
                )
            }
        }
        if (elements.isEmpty()) {
            elements += ForgedGuiElement("STATUS", "badge", "READY")
            elements += ForgedGuiElement("ACTIVATE", "button", "RUN")
        }

        return ForgedGuiDesign(
            name = name,
            category = category,
            style = style,
            title = title,
            subtitle = subtitle,
            elements = elements,
            luauScript = luau,
            summary = summary,
            poweredBy = engineLabel,
            customAccentHex = accentHex,
            customBgHex = bgHex
        )
    }

    private fun hex6(argb: Long): String = "%06X".format(argb and 0xFFFFFF)
}
