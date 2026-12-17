package com.crabby.studio.data.roblox

import com.crabby.studio.data.model.RobloxUniverseInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Official Roblox Open Cloud REST client for:
 * 1. Publishing / Saving .rbxlx place files (Places API v1)
 * 2. Reading & editing Experience profile metadata (Universes API v2)
 */
class RobloxOpenCloudService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .build()

    /**
     * Uploads a .rbxlx XML file directly to Roblox via Open Cloud Places API v1.
     * Requires an API key with `universe-places:write` scope for the target Universe.
     */
    suspend fun publishPlace(
        universeId: String,
        placeId: String,
        apiKey: String,
        rbxlxXml: String,
        publishLive: Boolean
    ): Result<Int> = withContext(Dispatchers.IO) {
        val uId = universeId.trim()
        val pId = placeId.trim()
        val key = apiKey.trim()
        if (uId.isEmpty() || pId.isEmpty() || key.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Universe ID, Place ID, and Open Cloud API Key are required."))
        }

        val versionType = if (publishLive) "Published" else "Saved"
        val url = "https://apis.roblox.com/universes/v1/$uId/places/$pId/versions?versionType=$versionType"

        runCatching {
            val req = Request.Builder()
                .url(url)
                .addHeader("x-api-key", key)
                .post(rbxlxXml.toRequestBody("application/xml".toMediaType()))
                .build()

            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Roblox Open Cloud HTTP ${resp.code}: ${body.take(220)}")
                }
                val json = JSONObject(body)
                json.optInt("versionNumber", 1)
            }
        }
    }

    /**
     * Fetches live Experience metadata from Roblox Open Cloud Universes API v2.
     */
    suspend fun fetchUniverse(
        universeId: String,
        apiKey: String
    ): Result<RobloxUniverseInfo> = withContext(Dispatchers.IO) {
        val uId = universeId.trim()
        val key = apiKey.trim()
        if (uId.isEmpty() || key.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Universe ID and Open Cloud API Key are required."))
        }

        val url = "https://apis.roblox.com/cloud/v2/universes/$uId"
        runCatching {
            val req = Request.Builder()
                .url(url)
                .addHeader("x-api-key", key)
                .get()
                .build()

            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Fetch failed (HTTP ${resp.code}): ${body.take(220)}")
                }
                parseUniverseJson(uId, JSONObject(body))
            }
        }
    }

    /**
     * Updates Experience metadata (name, description, platform support, voice chat) on Roblox.
     * Requires an Open Cloud API key with `universe:write` permission.
     */
    suspend fun updateUniverse(
        universeId: String,
        apiKey: String,
        displayName: String,
        description: String,
        desktopEnabled: Boolean,
        mobileEnabled: Boolean,
        tabletEnabled: Boolean,
        consoleEnabled: Boolean,
        voiceChatEnabled: Boolean
    ): Result<RobloxUniverseInfo> = withContext(Dispatchers.IO) {
        val uId = universeId.trim()
        val key = apiKey.trim()
        if (uId.isEmpty() || key.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Universe ID and Open Cloud API Key are required."))
        }

        val updateMask = "displayName,description,desktopEnabled,mobileEnabled,tabletEnabled,consoleEnabled,voiceChatEnabled"
        val url = "https://apis.roblox.com/cloud/v2/universes/$uId?updateMask=$updateMask"
        val payload = JSONObject().apply {
            put("displayName", displayName.trim())
            put("description", description.trim())
            put("desktopEnabled", desktopEnabled)
            put("mobileEnabled", mobileEnabled)
            put("tabletEnabled", tabletEnabled)
            put("consoleEnabled", consoleEnabled)
            put("voiceChatEnabled", voiceChatEnabled)
        }

        runCatching {
            val req = Request.Builder()
                .url(url)
                .addHeader("x-api-key", key)
                .patch(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Update failed (HTTP ${resp.code}): ${body.take(220)}")
                }
                parseUniverseJson(uId, JSONObject(body))
            }
        }
    }

    private fun parseUniverseJson(universeId: String, json: JSONObject): RobloxUniverseInfo {
        return RobloxUniverseInfo(
            universeId = universeId,
            displayName = json.optString("displayName", "Untitled Experience"),
            description = json.optString("description", ""),
            visibility = json.optString("visibility", "PRIVATE"),
            desktopEnabled = json.optBoolean("desktopEnabled", true),
            mobileEnabled = json.optBoolean("mobileEnabled", true),
            tabletEnabled = json.optBoolean("tabletEnabled", true),
            consoleEnabled = json.optBoolean("consoleEnabled", false),
            voiceChatEnabled = json.optBoolean("voiceChatEnabled", false),
            updateTime = json.optString("updateTime", "")
        )
    }
}
