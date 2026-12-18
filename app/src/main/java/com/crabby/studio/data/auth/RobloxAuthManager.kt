package com.crabby.studio.data.auth

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import androidx.browser.customtabs.CustomTabsIntent
import com.crabby.studio.data.model.AuthMethod
import com.crabby.studio.data.model.RobloxUserSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.Headers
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

sealed class QuickLoginPollStatus {
    data object Created : QuickLoginPollStatus()
    data class UserLinked(val accountName: String?) : QuickLoginPollStatus()
    data object Validated : QuickLoginPollStatus()
    data object Cancelled : QuickLoginPollStatus()
    data object Expired : QuickLoginPollStatus()
}

/**
 * Ported directly from Rustudio (`crates/rustudio-account/src/quick_login.rs` & `session.rs`):
 * 1. Official Roblox Cross-Device Quick Sign-In with full CSRF 403 retry, handshake cookie jar,
 *    live status polling (`auth-token-service/v1/login/status`), and AuthToken exchange (`auth.roblox.com/v2/login`)
 *    for a real `.ROBLOSECURITY` session cookie.
 * 2. Direct `.ROBLOSECURITY` cookie sign-in fallback (validated via `users.roblox.com/v1/users/authenticated`).
 * 3. Official Roblox OAuth 2.0 + PKCE (`apis.roblox.com/oauth/v1`).
 */
class RobloxAuthManager {

    companion object {
        const val CONFIRM_URL = "https://www.roblox.com/crossdevicelogin/ConfirmCode"
        private const val QUICK_CREATE_URL = "https://apis.roblox.com/auth-token-service/v1/login/create"
        private const val QUICK_STATUS_URL = "https://apis.roblox.com/auth-token-service/v1/login/status"
        private const val QUICK_LOGIN_URL = "https://auth.roblox.com/v2/login"
        private const val AUTHENTICATED_USER_URL = "https://users.roblox.com/v1/users/authenticated"

        private const val ROBLOX_ORIGIN = "https://www.roblox.com"
        private const val ROBLOX_REFERER = "https://www.roblox.com/"
        private const val BROWSER_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
        private const val CSRF_MAX_RETRIES = 3
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    // Preserved across create -> status polls -> v2/login exchange just like Rustudio's QuickLogin
    private var quickCsrfToken: String? = null
    private val handshakeCookies = LinkedHashMap<String, String>()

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

    // ─── Rustudio Quick Sign-In Flow ─────────────────────────────────────────────

    /**
     * Step 1: Requests an official Roblox Cross-Device Quick Sign-In code with proper
     * Origin/Referer/User-Agent headers, automatic `x-csrf-token` 403 retry, and handshake cookies.
     */
    suspend fun requestQuickSignInCode(): Result<QuickSignInCodeResult> = withContext(Dispatchers.IO) {
        runCatching {
            quickCsrfToken = null
            handshakeCookies.clear()
            val (status, text, challenged, _) = postQuickJson(QUICK_CREATE_URL, "{}")
            if (status != 200) {
                val detail = extractRobloxError(text)
                if (challenged) {
                    error("Roblox requested extra verification (HTTP $status$detail). Paste your .ROBLOSECURITY cookie below instead.")
                }
                error("Roblox Quick Sign-In returned HTTP $status$detail")
            }
            val json = JSONObject(text)
            val code = json.optString("code", "").trim()
            val privateKey = json.optString("privateKey", "").trim()
            if (code.isBlank() || privateKey.isBlank()) {
                error("Roblox returned an empty sign-in code.")
            }
            QuickSignInCodeResult(
                code = code,
                privateKey = privateKey,
                expirationIso = json.optString("expirationTime", "5 minutes"),
                confirmUrl = CONFIRM_URL
            )
        }
    }

    /**
     * Step 2: Polls Roblox `auth-token-service/v1/login/status` until the user confirms the code.
     */
    suspend fun checkQuickSignInStatus(code: String, privateKey: String): Result<QuickLoginPollStatus> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = JSONObject()
                    .put("code", code)
                    .put("privateKey", privateKey)
                    .toString()
                val (status, text, challenged, _) = postQuickJson(QUICK_STATUS_URL, payload)
                if (status == 400 || status == 404) {
                    return@runCatching QuickLoginPollStatus.Expired
                }
                if (status != 200) {
                    val detail = extractRobloxError(text)
                    if (challenged) {
                        error("Roblox requested extra verification (HTTP $status$detail). Paste your .ROBLOSECURITY cookie instead.")
                    }
                    error("Status check failed (HTTP $status$detail)")
                }
                val json = JSONObject(text)
                when (json.optString("status", "")) {
                    "UserLinked" -> QuickLoginPollStatus.UserLinked(
                        json.optString("accountName", "").takeIf { it.isNotBlank() }
                    )
                    "Validated" -> QuickLoginPollStatus.Validated
                    "Cancelled" -> QuickLoginPollStatus.Cancelled
                    "Created" -> QuickLoginPollStatus.Created
                    else -> QuickLoginPollStatus.Expired
                }
            }
        }

    /**
     * Step 3: Trades the confirmed code + privateKey at `auth.roblox.com/v2/login` for a real
     * `.ROBLOSECURITY` session cookie, then fetches the authenticated Roblox user profile.
     */
    suspend fun finishQuickSignIn(code: String, privateKey: String): Result<RobloxUserSession> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = JSONObject()
                    .put("ctype", "AuthToken")
                    .put("cvalue", code)
                    .put("password", privateKey)
                    .toString()
                val (status, text, challenged, roblosecurity) = postQuickJson(QUICK_LOGIN_URL, payload)
                if (roblosecurity.isNullOrBlank()) {
                    val detail = extractRobloxError(text)
                    if (challenged) {
                        error("Roblox requested extra verification on login (HTTP $status$detail). Paste your .ROBLOSECURITY cookie instead.")
                    }
                    error("Roblox login exchange failed (HTTP $status$detail)")
                }
                verifyCookieAndFetchUser(roblosecurity).getOrThrow()
            }
        }

    /**
     * Validates any `.ROBLOSECURITY` cookie against `users.roblox.com/v1/users/authenticated`
     * (matching Rustudio `session.rs::AUTHENTICATED_URL`) and builds a live RobloxUserSession.
     */
    suspend fun verifyCookieAndFetchUser(rawCookie: String): Result<RobloxUserSession> =
        withContext(Dispatchers.IO) {
            runCatching {
                val clean = cleanCookieValue(rawCookie)
                require(clean.isNotBlank()) { "Please paste a valid .ROBLOSECURITY cookie." }

                val req = Request.Builder()
                    .url(AUTHENTICATED_USER_URL)
                    .header("Cookie", ".ROBLOSECURITY=$clean")
                    .header("Accept", "application/json")
                    .header("User-Agent", BROWSER_UA)
                    .get()
                    .build()

                client.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        error("Roblox rejected this session cookie (HTTP ${resp.code}). Make sure you copied the full .ROBLOSECURITY value.")
                    }
                    val json = JSONObject(body)
                    val userId = json.optLong("id", 0L).toString()
                    val username = json.optString("name", "RobloxCreator")
                    val displayName = json.optString("displayName", username)
                    RobloxUserSession(
                        userId = userId,
                        username = username,
                        displayName = displayName,
                        avatarUrl = "",
                        authMethod = AuthMethod.ROBLOX_QUICK_SIGN_IN,
                        accessToken = clean,
                        refreshToken = "",
                        expiresAtEpochMs = 0L
                    )
                }
            }
        }

    /**
     * Copies the Quick Sign-In code to the Android clipboard and opens Roblox's ConfirmCode page
     * directly in the user's default browser (so their existing Roblox login session is available).
     */
    fun copyCodeAndOpenBrowser(context: Context, code: String, url: String = CONFIRM_URL) {
        runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("Roblox Quick Sign-In Code", code))
        }
        openQuickSignInPortal(context, url)
    }

    fun openQuickSignInPortal(context: Context, url: String = CONFIRM_URL) {
        val uri = Uri.parse(url)
        val openedExternal = runCatching {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.isSuccess
        if (!openedExternal) {
            runCatching {
                val customTabs = CustomTabsIntent.Builder().setShowTitle(true).build()
                customTabs.launchUrl(context, uri)
            }
        }
    }

    private data class QuickHttpReply(
        val status: Int,
        val body: String,
        val challenged: Boolean,
        val roblosecurity: String?
    )

    private fun postQuickJson(url: String, jsonBody: String): QuickHttpReply {
        val mediaType = "application/json; charset=utf-8".toMediaType()
        for (attempt in 0..CSRF_MAX_RETRIES) {
            val builder = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("Origin", ROBLOX_ORIGIN)
                .header("Referer", ROBLOX_REFERER)
                .header("User-Agent", BROWSER_UA)
                .post(jsonBody.toRequestBody(mediaType))

            quickCsrfToken?.let { builder.header("x-csrf-token", it) }
            if (handshakeCookies.isNotEmpty()) {
                val cookieStr = handshakeCookies.entries.joinToString("; ") { "${it.key}=${it.value}" }
                builder.header("Cookie", cookieStr)
            }

            val reply = client.newCall(builder.build()).execute().use { resp ->
                mergeHandshakeCookies(resp.headers)
                val freshCsrf = resp.header("x-csrf-token")?.trim()?.takeIf { it.isNotEmpty() }
                val challenged = resp.header("rblx-challenge-id") != null
                val roblosecurity = extractRoblosecurity(resp.headers)
                val status = resp.code
                val text = resp.body?.string().orEmpty()

                if (!roblosecurity.isNullOrBlank()) {
                    QuickHttpReply(status, text, challenged, roblosecurity)
                } else if (status == 403 && !challenged && freshCsrf != null && freshCsrf != quickCsrfToken) {
                    quickCsrfToken = freshCsrf
                    null
                } else {
                    QuickHttpReply(status, text, challenged, null)
                }
            }
            if (reply != null) return reply
        }
        error("Roblox kept refusing the CSRF token for Quick Sign-In")
    }

    private fun mergeHandshakeCookies(headers: Headers) {
        for (raw in headers.values("Set-Cookie")) {
            val pair = raw.substringBefore(';')
            val idx = pair.indexOf('=')
            if (idx <= 0) continue
            val name = pair.substring(0, idx).trim()
            val value = pair.substring(idx + 1).trim()
            if (name.isEmpty() || name.equals(".ROBLOSECURITY", ignoreCase = true)) continue
            if (value.isEmpty()) handshakeCookies.remove(name) else handshakeCookies[name] = value
        }
    }

    private fun extractRoblosecurity(headers: Headers): String? {
        for (raw in headers.values("Set-Cookie")) {
            val pair = raw.substringBefore(';')
            val idx = pair.indexOf('=')
            if (idx <= 0) continue
            val name = pair.substring(0, idx).trim()
            val value = pair.substring(idx + 1).trim()
            if (name.equals(".ROBLOSECURITY", ignoreCase = true) && value.isNotEmpty()) {
                return value
            }
        }
        return null
    }

    private fun extractRobloxError(text: String): String {
        val msg = runCatching {
            JSONObject(text).optJSONArray("errors")?.optJSONObject(0)?.optString("message", "")
        }.getOrNull().orEmpty().trim()
        return if (msg.isNotEmpty()) ": $msg" else ""
    }

    private fun cleanCookieValue(raw: String): String {
        var s = raw.trim().trim('"', '\'')
        if (s.startsWith(".ROBLOSECURITY=", ignoreCase = true)) {
            s = s.substringAfter('=').substringBefore(';').trim()
        }
        return s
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
