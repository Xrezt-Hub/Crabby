package com.crabby.studio.data.auth

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.browser.customtabs.CustomTabsIntent
import com.crabby.studio.data.model.AuthMethod
import com.crabby.studio.data.model.RobloxUserSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.TimeUnit

data class QuickSignInCodeResult(
    val code: String,
    val privateKey: String,
    val expirationIso: String,
    val confirmUrl: String
)

/**
 * Handles official Roblox authentication flows without ever collecting user passwords:
 * 1. Official Roblox OAuth 2.0 + PKCE (apis.roblox.com/oauth/v1)
 * 2. Official Roblox Cross-Device Quick Sign-In Code (apis.roblox.com/auth-token-service/v1)
 */
class RobloxAuthManager {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private var pendingCodeVerifier: String? = null
    private var pendingState: String? = null
    private var pendingClientId: String? = null

    val redirectUri: String = "crabby://auth/callback"

    fun launchRobloxOAuth(context: Context, clientId: String): Result<Unit> {
        if (clientId.isBlank()) {
            return Result.failure(
                IllegalArgumentException(
                    "Set your Roblox OAuth 2.0 Client ID in Settings > Account (registered at create.roblox.com with redirect URI $redirectUri)."
                )
            )
        }
        val verifier = generateCodeVerifier()
        val challenge = generateCodeChallenge(verifier)
        val state = generateRandomState()
        pendingCodeVerifier = verifier
        pendingState = state
        pendingClientId = clientId.trim()

        val authUri = Uri.parse("https://apis.roblox.com/oauth/v1/authorize")
            .buildUpon()
            .appendQueryParameter("client_id", clientId.trim())
            .appendQueryParameter("redirect_uri", redirectUri)
            .appendQueryParameter("scope", "openid profile")
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("code_challenge", challenge)
            .appendQueryParameter("code_challenge_method", "S256")
            .appendQueryParameter("state", state)
            .build()

        return runCatching {
            val customTabs = CustomTabsIntent.Builder().setShowTitle(true).build()
            customTabs.launchUrl(context, authUri)
        }
    }

    suspend fun handleOAuthCallback(uri: Uri): Result<RobloxUserSession> = withContext(Dispatchers.IO) {
        val error = uri.getQueryParameter("error")
        if (!error.isNullOrBlank()) {
            return@withContext Result.failure(IllegalStateException("Roblox OAuth denied: $error"))
        }
        val code = uri.getQueryParameter("code")
            ?: return@withContext Result.failure(IllegalStateException("Missing authorization code in callback."))
        val returnedState = uri.getQueryParameter("state")
        if (pendingState != null && returnedState != pendingState) {
            return@withContext Result.failure(IllegalStateException("OAuth state mismatch. Please try signing in again."))
        }
        val verifier = pendingCodeVerifier
            ?: return@withContext Result.failure(IllegalStateException("OAuth session expired. Start login again."))
        val clientId = pendingClientId
            ?: return@withContext Result.failure(IllegalStateException("Missing Roblox OAuth Client ID."))

        runCatching {
            val formBody = FormBody.Builder()
                .add("grant_type", "authorization_code")
                .add("code", code)
                .add("client_id", clientId)
                .add("redirect_uri", redirectUri)
                .add("code_verifier", verifier)
                .build()

            val tokenReq = Request.Builder()
                .url("https://apis.roblox.com/oauth/v1/token")
                .post(formBody)
                .build()

            val tokenJson = client.newCall(tokenReq).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Token exchange failed (${resp.code}): $body")
                }
                JSONObject(body)
            }

            val accessToken = tokenJson.getString("access_token")
            val refreshToken = tokenJson.optString("refresh_token", "")
            val expiresInSec = tokenJson.optLong("expires_in", 3600L)

            val userReq = Request.Builder()
                .url("https://apis.roblox.com/oauth/v1/userinfo")
                .addHeader("Authorization", "Bearer $accessToken")
                .get()
                .build()

            val userJson = client.newCall(userReq).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Profile fetch failed (${resp.code})")
                }
                JSONObject(body)
            }

            RobloxUserSession(
                userId = userJson.optString("sub", ""),
                username = userJson.optString("preferred_username", "RobloxCreator"),
                displayName = userJson.optString("name", userJson.optString("nickname", "Roblox Creator")),
                avatarUrl = userJson.optString("picture", ""),
                authMethod = AuthMethod.ROBLOX_OAUTH_PKCE,
                accessToken = accessToken,
                refreshToken = refreshToken,
                expiresAtEpochMs = System.currentTimeMillis() + (expiresInSec * 1000L)
            )
        }
    }

    /**
     * Requests an official Roblox Cross-Device Quick Sign-In code from Roblox's auth-token-service.
     * The user confirms the code directly on roblox.com/crossdevicelogin/ConfirmCode.
     */
    suspend fun requestQuickSignInCode(): Result<QuickSignInCodeResult> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("https://apis.roblox.com/auth-token-service/v1/login/create")
                .post("{}".toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Roblox Quick Sign-In endpoint returned HTTP ${resp.code}")
                }
                val json = JSONObject(body)
                QuickSignInCodeResult(
                    code = json.getString("code"),
                    privateKey = json.optString("privateKey", ""),
                    expirationIso = json.optString("expirationTime", "5 minutes"),
                    confirmUrl = "https://www.roblox.com/crossdevicelogin/ConfirmCode"
                )
            }
        }
    }

    fun openQuickSignInPortal(context: Context, url: String = "https://www.roblox.com/crossdevicelogin/ConfirmCode") {
        runCatching {
            val customTabs = CustomTabsIntent.Builder().setShowTitle(true).build()
            customTabs.launchUrl(context, Uri.parse(url))
        }
    }

    private fun generateCodeVerifier(): String {
        val bytes = ByteArray(32)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    private fun generateCodeChallenge(verifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
        return Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    private fun generateRandomState(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }
}
