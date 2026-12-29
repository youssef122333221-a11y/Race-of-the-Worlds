package com.raceoftheworlds.game.net

import android.app.Activity
import com.google.android.gms.games.PlayGames
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class RoomState(val code: String, val hostUid: String, val cityId: Int, val stageId: Int, val playerCount: Int)

class MultiplayerClient(
    private val firebaseProjectId: String = "",
    private val firebaseDatabaseId: String = "(default)"
) {
    private val http = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    /** Automatic Google Play Games Services v2 sign-in with clean callback fallback for non-Play devices. */
    fun tryPlayGamesSignIn(activity: Activity, onResult: (ok: Boolean, playerName: String?) -> Unit) {
        try {
            val gamesSignInClient = PlayGames.getGamesSignInClient(activity)
            gamesSignInClient.isAuthenticated.addOnCompleteListener { task ->
                val authed = task.isSuccessful && (task.result?.isAuthenticated == true)
                if (authed) {
                    PlayGames.getPlayersClient(activity).currentPlayer.addOnCompleteListener { pTask ->
                        val name = if (pTask.isSuccessful) pTask.result?.displayName else null
                        onResult(true, name ?: "PlayPlayer")
                    }
                } else {
                    onResult(false, null)
                }
            }
        } catch (_: Exception) {
            onResult(false, null)
        }
    }

    /** Creates a real multiplayer room document in Firestore when project ID is configured. */
    suspend fun createRoom(code: String, hostUid: String, cityId: Int, stageId: Int, maxPlayers: Int): Result<RoomState> =
        withContext(Dispatchers.IO) {
            if (firebaseProjectId.isBlank()) {
                return@withContext Result.failure(IllegalStateException("اربط معرف مشروع Firebase أولاً من الإعدادات السحابية"))
            }
            try {
                val url = "https://firestore.googleapis.com/v1/projects/$firebaseProjectId/databases/$firebaseDatabaseId/documents/rooms?documentId=$code"
                val body = JSONObject().put("fields", JSONObject()
                    .put("hostUid", JSONObject().put("stringValue", hostUid))
                    .put("cityId", JSONObject().put("integerValue", cityId))
                    .put("stageId", JSONObject().put("integerValue", stageId))
                    .put("maxPlayers", JSONObject().put("integerValue", maxPlayers.coerceIn(2, 10)))
                    .put("status", JSONObject().put("stringValue", "waiting"))
                )
                val req = Request.Builder().url(url).post(body.toString().toRequestBody(jsonType)).build()
                http.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext Result.failure(Exception("HTTP ${resp.code}"))
                    Result.success(RoomState(code, hostUid, cityId, stageId, 1))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /** Joins an existing multiplayer room by code in Firestore. */
    suspend fun joinRoom(code: String, playerUid: String, nickname: String): Result<RoomState> =
        withContext(Dispatchers.IO) {
            if (firebaseProjectId.isBlank()) {
                return@withContext Result.failure(IllegalStateException("اربط معرف مشروع Firebase أولاً من الإعدادات السحابية"))
            }
            try {
                val base = "https://firestore.googleapis.com/v1/projects/$firebaseProjectId/databases/$firebaseDatabaseId/documents/rooms/$code"
                val getReq = Request.Builder().url(base).get().build()
                http.newCall(getReq).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext Result.failure(Exception("الغرفة غير موجودة ($code)"))
                    val json = JSONObject(resp.body?.string() ?: "{}")
                    val fields = json.optJSONObject("fields") ?: JSONObject()
                    val hostUid = fields.optJSONObject("hostUid")?.optString("stringValue") ?: ""
                    val cityId = fields.optJSONObject("cityId")?.optInt("integerValue", 2) ?: 2
                    val stageId = fields.optJSONObject("stageId")?.optInt("integerValue", 0) ?: 0
                    // Register player inside subcollection
                    val pUrl = "$base/players/$playerUid"
                    val pBody = JSONObject().put("fields", JSONObject()
                        .put("nickname", JSONObject().put("stringValue", nickname))
                        .put("x", JSONObject().put("doubleValue", 0.0))
                        .put("y", JSONObject().put("doubleValue", 45.0))
                        .put("z", JSONObject().put("doubleValue", 0.0))
                    )
                    http.newCall(Request.Builder().url(pUrl).patch(pBody.toString().toRequestBody(jsonType)).build()).execute().close()
                    Result.success(RoomState(code, hostUid, cityId, stageId, 2))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /** Checks nickname uniqueness against Firestore /usernames/{lowerName} before claiming it. */
    suspend fun checkNicknameAvailable(nickname: String): Result<Boolean> = withContext(Dispatchers.IO) {
        val clean = nickname.trim().lowercase()
        if (!clean.matches(Regex("^[a-z0-9_]{3,20}$"))) {
            return@withContext Result.failure(IllegalArgumentException("الاسم يجب أن يكون 3–20 حرف إنجليزي/أرقام"))
        }
        if (firebaseProjectId.isBlank()) return@withContext Result.success(true)
        try {
            val url = "https://firestore.googleapis.com/v1/projects/$firebaseProjectId/databases/$firebaseDatabaseId/documents/usernames/$clean"
            http.newCall(Request.Builder().url(url).get().build()).execute().use { resp ->
                when (resp.code) {
                    404 -> Result.success(true)
                    200 -> Result.success(false)
                    else -> Result.failure(Exception("HTTP ${resp.code}"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
