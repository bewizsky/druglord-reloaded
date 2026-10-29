package com.bewiz.druglord.net

import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** A single leaderboard row as stored in Firestore. */
data class LbEntry(
    val name: String,
    val score: Long,
    val day: Int,
    val died: Boolean,
    val daily: String,
    val uid: String,
    val ts: Long,
)

/**
 * Firebase leaderboard over the plain REST API: anonymous Auth for writes and
 * Firestore REST for reads. Needs only a Web API key + project ID — no
 * google-services.json, works on debug builds.
 */
class Leaderboard(private val prefs: SharedPreferences) {

    var apiKey: String
        get() = prefs.getString("fb_key", "")!!
        set(v) = prefs.edit().putString("fb_key", v.trim()).apply()
    var projectId: String
        get() = prefs.getString("fb_project", "")!!
        set(v) = prefs.edit().putString("fb_project", v.trim()).apply()
    var playerName: String
        get() = prefs.getString("lb_name", "")!!
        set(v) = prefs.edit().putString("lb_name", v.trim()).apply()

    val enabled: Boolean get() = apiKey.isNotBlank() && projectId.isNotBlank()

    private var idToken: String? = null
    private var uid: String? = null
    private var tokenAt = 0L

    private fun post(url: String, body: JSONObject, bearer: String? = null): JSONObject? {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.connectTimeout = 8000
        conn.readTimeout = 15000
        conn.doOutput = true
        conn.setRequestProperty("Content-Type", "application/json")
        if (bearer != null) conn.setRequestProperty("Authorization", "Bearer $bearer")
        conn.outputStream.use { it.write(body.toString().toByteArray()) }
        if (conn.responseCode !in 200..299) return null
        return runCatching { JSONObject(conn.inputStream.bufferedReader().use { it.readText() }) }.getOrNull()
    }

    /** Anonymous sign-in; tokens last ~1h, refreshed when older than 45min. */
    private suspend fun auth(): Boolean = withContext(Dispatchers.IO) {
        if (!enabled) return@withContext false
        if (idToken != null && System.currentTimeMillis() - tokenAt < 45 * 60_000L) return@withContext true
        try {
            val r = post(
                "https://identitytoolkit.googleapis.com/v1/accounts:signUp?key=$apiKey",
                JSONObject().put("returnSecureToken", true),
            ) ?: return@withContext false
            idToken = r.optString("idToken").ifBlank { null }
            uid = r.optString("localId").ifBlank { null }
            tokenAt = System.currentTimeMillis()
            idToken != null
        } catch (e: Exception) { false }
    }

    /** Collection a daily board lives in, e.g. runs_20261029. */
    fun dailyCollection(key: String) = "runs_" + key.filter { it.isDigit() }

    fun todayKey(): String = SimpleDateFormat("yyyyMMdd", Locale.US)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date())

    suspend fun submit(entry: LbEntry, collection: String): Boolean = withContext(Dispatchers.IO) {
        try {
            if (!auth()) return@withContext false
            val e = entry.copy(uid = uid ?: "")
            val fields = JSONObject()
                .put("name", JSONObject().put("stringValue", e.name.take(24)))
                .put("score", JSONObject().put("integerValue", e.score.toString()))
                .put("day", JSONObject().put("integerValue", e.day.toString()))
                .put("died", JSONObject().put("booleanValue", e.died))
                .put("daily", JSONObject().put("stringValue", e.daily))
                .put("uid", JSONObject().put("stringValue", e.uid))
                .put("ts", JSONObject().put("integerValue", e.ts.toString()))
            val url = "https://firestore.googleapis.com/v1/projects/$projectId" +
                "/databases/(default)/documents/$collection"
            post(url, JSONObject().put("fields", fields), idToken) != null
        } catch (e: Exception) { false }
    }

    suspend fun top(collection: String, limit: Int = 25): List<LbEntry> = withContext(Dispatchers.IO) {
        if (!enabled) return@withContext emptyList()
        try {
            val url = "https://firestore.googleapis.com/v1/projects/$projectId" +
                "/databases/(default)/documents/$collection" +
                "?orderBy=${URLEncoder.encode("score desc", "UTF-8")}&pageSize=$limit"
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.connectTimeout = 8000
            conn.readTimeout = 15000
            if (conn.responseCode !in 200..299) return@withContext emptyList()
            val docs = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                .optJSONArray("documents") ?: return@withContext emptyList()
            (0 until docs.length()).mapNotNull { i ->
                val f = docs.getJSONObject(i).optJSONObject("fields") ?: return@mapNotNull null
                LbEntry(
                    name = f.optJSONObject("name")?.optString("stringValue") ?: "??",
                    score = f.optJSONObject("score")?.optString("integerValue")?.toLongOrNull() ?: 0L,
                    day = f.optJSONObject("day")?.optString("integerValue")?.toIntOrNull() ?: 0,
                    died = f.optJSONObject("died")?.optBoolean("booleanValue") ?: false,
                    daily = f.optJSONObject("daily")?.optString("stringValue") ?: "",
                    uid = f.optJSONObject("uid")?.optString("stringValue") ?: "",
                    ts = f.optJSONObject("ts")?.optString("integerValue")?.toLongOrNull() ?: 0L,
                )
            }
        } catch (e: Exception) { emptyList() }
    }

    companion object {
        const val GLOBAL = "scores"
        const val RULES = """rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    function validScore() {
      return request.auth != null
        && request.resource.data.score is int
        && request.resource.data.score >= -10000000
        && request.resource.data.score <= 1000000000
        && request.resource.data.day is int
        && request.resource.data.day >= 1
        && request.resource.data.day <= 60
        && request.resource.data.uid is string
        && request.resource.data.uid == request.auth.uid
        && request.resource.data.name is string
        && request.resource.data.name.size() <= 24
        && request.resource.data.keys().hasOnly(
             ['name','score','day','died','daily','uid','ts']);
    }
    match /scores/{doc} {
      allow read: if true;
      allow create: if validScore();
      allow update, delete: if false;
    }
    match /{col}/{doc} {
      allow read: if col.matches('runs_[0-9]{8}');
      allow create: if col.matches('runs_[0-9]{8}') && validScore();
      allow update, delete: if false;
    }
  }
}"""
    }
}
