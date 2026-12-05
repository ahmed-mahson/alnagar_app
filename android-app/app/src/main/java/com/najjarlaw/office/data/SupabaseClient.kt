package com.najjarlaw.office.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object SupabaseConfig {
    const val URL = "https://tkppgneehnkxtbofonhd.supabase.co"
    const val PUBLISHABLE_KEY = "sb_publishable_7OO0_lQ92GpKwVkr4ZRogw_S9iJxyHN"
    const val DOCUMENTS_BUCKET = "documents"
}

data class SupabaseSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String
)

class SupabaseException(val statusCode: Int, val serverMessage: String) :
    Exception("Supabase [$statusCode]: $serverMessage")

/**
 * Small typed REST client for Supabase (Auth + PostgREST).
 *
 * It deliberately uses HttpURLConnection + org.json so the app keeps building
 * without extra Gradle dependencies. The same calls map 1:1 to supabase-kt:
 * select -> from().select(), insert -> from().insert(), rpc -> rpc().
 */
class SupabaseClient(context: Context) {

    private val prefs =
        context.applicationContext.getSharedPreferences("najjarlaw_session", Context.MODE_PRIVATE)

    @Volatile
    var session: SupabaseSession? = readSession()
        private set

    private fun readSession(): SupabaseSession? {
        val token = prefs.getString("access_token", null) ?: return null
        val refresh = prefs.getString("refresh_token", null) ?: return null
        val userId = prefs.getString("user_id", null) ?: return null
        val email = prefs.getString("email", "") ?: ""
        return SupabaseSession(token, refresh, userId, email)
    }

    private fun persist(session: SupabaseSession): SupabaseSession {
        prefs.edit()
            .putString("access_token", session.accessToken)
            .putString("refresh_token", session.refreshToken)
            .putString("user_id", session.userId)
            .putString("email", session.email)
            .apply()
        this.session = session
        return session
    }

    private fun clearSession() {
        prefs.edit().clear().apply()
        session = null
    }

    suspend fun signIn(email: String, password: String): SupabaseSession =
        withContext(Dispatchers.IO) {
            val payload = JSONObject()
                .put("email", email)
                .put("password", password)
                .toString()
            val response = request(
                method = "POST",
                path = "/auth/v1/token?grant_type=password",
                body = payload,
                authenticated = false
            )
            persist(parseSession(JSONObject(response)))
        }

    /**
     * Returns a session when the project has email confirmation disabled.
     * When confirmation is required, Supabase returns the user only and this
     * method returns null so the UI can ask the user to confirm the email.
     */
    suspend fun signUp(email: String, password: String, fullName: String): SupabaseSession? =
        withContext(Dispatchers.IO) {
            val payload = JSONObject()
                .put("email", email)
                .put("password", password)
                .put("data", JSONObject().put("full_name", fullName))
                .toString()
            val response = request(
                method = "POST",
                path = "/auth/v1/signup",
                body = payload,
                authenticated = false
            )
            val json = JSONObject(response)
            val sessionJson = json.optJSONObject("session") ?: json
            if (sessionJson.optString("access_token").isBlank()) {
                null
            } else {
                persist(parseSession(sessionJson))
            }
        }

    suspend fun signOut() = withContext(Dispatchers.IO) {
        runCatching {
            request(
                method = "POST",
                path = "/auth/v1/logout",
                body = "{}",
                authenticated = true
            )
        }
        clearSession()
    }

    suspend fun select(table: String, query: String = "select=*"): JSONArray =
        withContext(Dispatchers.IO) {
            JSONArray(
                request(
                    method = "GET",
                    path = "/rest/v1/$table?$query",
                    body = null,
                    authenticated = true
                )
            )
        }

    suspend fun insert(table: String, payload: JSONObject): JSONArray =
        withContext(Dispatchers.IO) {
            JSONArray(
                request(
                    method = "POST",
                    path = "/rest/v1/$table",
                    body = payload.toString(),
                    authenticated = true,
                    prefer = "return=representation"
                )
            )
        }

    suspend fun rpc(function: String, payload: JSONObject = JSONObject()): String =
        withContext(Dispatchers.IO) {
            request(
                method = "POST",
                path = "/rest/v1/rpc/$function",
                body = payload.toString(),
                authenticated = true
            )
        }

    private fun parseSession(json: JSONObject): SupabaseSession {
        val accessToken = json.optString("access_token")
        val refreshToken = json.optString("refresh_token")
        val user = json.optJSONObject("user") ?: JSONObject()
        if (accessToken.isBlank()) {
            throw SupabaseException(200, "لم يتم إرجاع جلسة صالحة. تأكد من تأكيد البريد الإلكتروني.")
        }
        return SupabaseSession(
            accessToken = accessToken,
            refreshToken = refreshToken,
            userId = user.optString("id"),
            email = user.optString("email")
        )
    }

    /**
     * Exchanges the stored refresh token for a new access token. Called
     * automatically when PostgREST answers 401 (expired access token).
     */
    private fun refreshSession(): Boolean {
        val current = session ?: return false
        if (current.refreshToken.isBlank()) return false
        return try {
            val payload = JSONObject().put("refresh_token", current.refreshToken).toString()
            val response = request(
                method = "POST",
                path = "/auth/v1/token?grant_type=refresh_token",
                body = payload,
                authenticated = false,
                prefer = null,
                allowRefresh = false
            )
            persist(parseSession(JSONObject(response)))
            true
        } catch (e: Exception) {
            clearSession()
            false
        }
    }

    private fun request(
        method: String,
        path: String,
        body: String?,
        authenticated: Boolean,
        prefer: String? = null,
        allowRefresh: Boolean = true
    ): String {
        val connection = (URL(SupabaseConfig.URL + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("apikey", SupabaseConfig.PUBLISHABLE_KEY)
            val bearer =
                if (authenticated) session?.accessToken ?: SupabaseConfig.PUBLISHABLE_KEY
                else SupabaseConfig.PUBLISHABLE_KEY
            setRequestProperty("Authorization", "Bearer $bearer")
            setRequestProperty("Accept", "application/json")
            if (prefer != null) setRequestProperty("Prefer", prefer)
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
            }
        }

        return try {
            if (body != null) {
                connection.outputStream.use { output ->
                    output.write(body.toByteArray(Charsets.UTF_8))
                }
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
            if (code == 401 && authenticated && allowRefresh && refreshSession()) {
                connection.disconnect()
                return request(method, path, body, authenticated, prefer, allowRefresh = false)
            }
            if (code !in 200..299) {
                throw SupabaseException(code, text)
            }
            text
        } finally {
            connection.disconnect()
        }
    }
}
