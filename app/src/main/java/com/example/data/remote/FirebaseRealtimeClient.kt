package com.example.data.remote

import com.example.BuildConfig
import com.example.domain.model.AdminCouponItem
import com.example.domain.model.AdminHistoryRow
import com.example.domain.model.AdminStatsSnapshot
import com.example.domain.model.AdminUserItem
import com.example.domain.model.AuthGuildHistoryItem
import com.example.domain.model.AuthSessionState
import com.example.domain.model.BridgeStatsSnapshot
import com.example.domain.model.NoticeItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Real Firebase Realtime Database REST client targeting `account-636da`
 * (`https://account-636da-default-rtdb.firebaseio.com`) for user accounts,
 * credits, coupons, notices, guild launch history, and live telemetry sync.
 */
class FirebaseRealtimeClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()

    val databaseUrl: String
        get() = BuildConfig.FIREBASE_DATABASE_URL
            .ifBlank { "https://account-636da-default-rtdb.firebaseio.com" }
            .trimEnd('/')

    fun verifyFixedAdminCredentials(username: String, password: String): Boolean {
        return username.trim().equals(FIXED_ADMIN_USERNAME, ignoreCase = false) &&
            sha256(password) == FIXED_ADMIN_PASSWORD_SHA256
    }

    suspend fun pingDatabase(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("$databaseUrl/saiful_glory/telemetry/live.json")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    error("Firebase HTTP ${resp.code}: ${extractFirebaseError(body)}")
                }
                "Firebase RTDB Connected ($databaseUrl)"
            }
        }
    }

    suspend fun fetchSharedBackendUrl(): Result<String?> = withContext(Dispatchers.IO) {
        runCatching {
            val obj = getJsonNullable("/saiful_glory/config/backend.json") ?: return@runCatching null
            obj.optString("api_url").trim().takeIf { it.isNotBlank() }
        }
    }

    suspend fun saveSharedBackendConfig(
        apiUrl: String,
        updatedBy: String = FIXED_ADMIN_USERNAME
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = apiUrl.trim().trimEnd('/')
            require(clean.isNotBlank()) { "API URL cannot be empty" }
            val payload = JSONObject().apply {
                put("api_url", clean)
                put("updated_by", updatedBy)
                put("updated_at_ms", System.currentTimeMillis())
            }
            putJson("/saiful_glory/config/backend.json", payload)
            clean
        }
    }

    suspend fun pushLiveTelemetry(
        region: String,
        guildUid: String,
        stats: BridgeStatsSnapshot
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("region", region)
                put("guild_uid", guildUid)
                put("total_accounts", stats.totalAccounts)
                put("total_online", stats.totalOnline)
                put("total_matches", stats.totalMatches)
                put("total_matches_started", stats.totalMatchesStarted)
                put("total_active_matches", stats.totalActiveMatches)
                put("total_glory", stats.totalGlory)
                put("total_gained_exp", stats.totalExpGained)
                put("exp_per_hour", stats.expPerHour)
                put("uptime_sec", stats.uptimeSec)
                put("updated_at_ms", System.currentTimeMillis())
            }
            putJson("/saiful_glory/telemetry/live.json", payload)
            Unit
        }
    }

    suspend fun registerUser(username: String, password: String): Result<AuthSessionState> = withContext(Dispatchers.IO) {
        runCatching {
            val key = sanitizeKey(username)
            require(key.length >= 3) { "Username must be at least 3 valid characters" }
            require(password.length >= 4) { "Password must be at least 4 characters" }

            val existing = getJsonNullable("/saiful_glory/users/$key.json")
            if (existing != null && existing.has("username")) {
                error("Username '$key' already exists in Firebase")
            }

            val obj = JSONObject().apply {
                put("username", key)
                put("password_sha256", sha256(password))
                put("credits", 0)
                put("created_at", System.currentTimeMillis())
            }
            putJson("/saiful_glory/users/$key.json", obj)
            AuthSessionState(isLoggedIn = true, username = key, credits = 0)
        }
    }

    suspend fun loginUser(username: String, password: String): Result<AuthSessionState> = withContext(Dispatchers.IO) {
        runCatching {
            val key = sanitizeKey(username)
            val obj = getJsonNullable("/saiful_glory/users/$key.json")
                ?: error("User '$key' not found in Firebase")
            if (obj.optString("password_sha256") != sha256(password)) {
                error("Invalid password")
            }
            AuthSessionState(
                isLoggedIn = true,
                username = obj.optString("username", key),
                credits = obj.optInt("credits", 0),
                guilds = parseUserGuilds(obj.optJSONArray("guilds"))
            )
        }
    }

    suspend fun fetchUserSession(username: String): Result<AuthSessionState> = withContext(Dispatchers.IO) {
        runCatching {
            val key = sanitizeKey(username)
            val obj = getJsonNullable("/saiful_glory/users/$key.json")
                ?: return@runCatching AuthSessionState(isLoggedIn = false)
            AuthSessionState(
                isLoggedIn = true,
                username = obj.optString("username", key),
                credits = obj.optInt("credits", 0),
                guilds = parseUserGuilds(obj.optJSONArray("guilds"))
            )
        }
    }

    suspend fun changePassword(username: String, oldPw: String, newPw: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val key = sanitizeKey(username)
            val obj = getJsonNullable("/saiful_glory/users/$key.json") ?: error("User not found")
            if (obj.optString("password_sha256") != sha256(oldPw)) error("Current password mismatch")
            require(newPw.length >= 4) { "New password too short" }
            patchJson("/saiful_glory/users/$key.json", JSONObject().apply {
                put("password_sha256", sha256(newPw))
            })
            Unit
        }
    }

    suspend fun redeemCoupon(username: String, code: String): Result<Pair<Int, Int>> = withContext(Dispatchers.IO) {
        runCatching {
            val userKey = sanitizeKey(username)
            val couponKey = sanitizeKey(code.uppercase(Locale.US))
            val coupon = getJsonNullable("/saiful_glory/coupons/$couponKey.json")
                ?: error("Coupon '$couponKey' does not exist in Firebase")
            val usedBy = coupon.optString("used_by").takeIf { it.isNotBlank() && it != "null" }
            if (usedBy != null) error("Coupon already redeemed by $usedBy")

            val added = coupon.optInt("credits", 0).coerceAtLeast(0)
            val user = getJsonNullable("/saiful_glory/users/$userKey.json") ?: error("User not found")
            val newBalance = user.optInt("credits", 0) + added

            patchJson("/saiful_glory/coupons/$couponKey.json", JSONObject().apply {
                put("used_by", userKey)
                put("used_at", System.currentTimeMillis())
            })
            patchJson("/saiful_glory/users/$userKey.json", JSONObject().apply {
                put("credits", newBalance)
            })
            added to newBalance
        }
    }

    suspend fun adminCreateCoupon(credits: Int): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val safeCredits = credits.coerceAtLeast(1)
            val code = "SGP-" + UUID.randomUUID().toString().substring(0, 6).uppercase(Locale.US)
            putJson("/saiful_glory/coupons/$code.json", JSONObject().apply {
                put("code", code)
                put("credits", safeCredits)
                put("created_at", System.currentTimeMillis())
            })
            code
        }
    }

    suspend fun adminListCoupons(): Result<List<AdminCouponItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val root = getJsonNullable("/saiful_glory/coupons.json") ?: return@runCatching emptyList()
            buildList {
                val keys = root.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val o = root.optJSONObject(k) ?: continue
                    add(
                        AdminCouponItem(
                            code = o.optString("code", k),
                            credits = o.optInt("credits", 0),
                            usedBy = o.optString("used_by").takeIf { it.isNotBlank() && it != "null" }
                        )
                    )
                }
            }
        }
    }

    suspend fun adminListUsers(): Result<List<AdminUserItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val root = getJsonNullable("/saiful_glory/users.json") ?: return@runCatching emptyList()
            buildList {
                val keys = root.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val o = root.optJSONObject(k) ?: continue
                    add(
                        AdminUserItem(
                            username = o.optString("username", k),
                            credits = o.optInt("credits", 0),
                            guildCount = o.optJSONArray("guilds")?.length() ?: 0
                        )
                    )
                }
            }
        }
    }

    suspend fun adminAddCredits(username: String, amount: Int): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val key = sanitizeKey(username)
            val user = getJsonNullable("/saiful_glory/users/$key.json") ?: error("User '$key' not found")
            val newBal = (user.optInt("credits", 0) + amount).coerceAtLeast(0)
            patchJson("/saiful_glory/users/$key.json", JSONObject().apply {
                put("credits", newBal)
            })
            newBal
        }
    }

    suspend fun fetchNotices(): Result<List<NoticeItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val root = getJsonNullable("/saiful_glory/notices.json") ?: return@runCatching emptyList()
            buildList {
                val keys = root.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val o = root.optJSONObject(k) ?: continue
                    add(
                        NoticeItem(
                            id = o.optString("id", k),
                            title = o.optString("title", "Notice"),
                            message = o.optString("message", ""),
                            active = o.optBoolean("active", true)
                        )
                    )
                }
            }.reversed()
        }
    }

    suspend fun adminCreateNotice(title: String, message: String): Result<NoticeItem> = withContext(Dispatchers.IO) {
        runCatching {
            val id = "n_${System.currentTimeMillis()}"
            val cleanTitle = title.ifBlank { "Announcement" }
            putJson("/saiful_glory/notices/$id.json", JSONObject().apply {
                put("id", id)
                put("title", cleanTitle)
                put("message", message)
                put("active", true)
                put("created_at", System.currentTimeMillis())
            })
            NoticeItem(id = id, title = cleanTitle, message = message, active = true)
        }
    }

    suspend fun adminDismissNotice(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val key = sanitizeKey(id)
            patchJson("/saiful_glory/notices/$key.json", JSONObject().apply { put("active", false) })
            Unit
        }
    }

    suspend fun recordGuildLaunch(
        username: String,
        guildId: String,
        count: Int,
        region: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val id = "h_${System.currentTimeMillis()}"
            putJson("/saiful_glory/history/$id.json", JSONObject().apply {
                put("username", username.ifBlank { "SAIFUL7X" })
                put("guild_id", guildId)
                put("count", count)
                put("region", region)
                put("at", System.currentTimeMillis() / 1000.0)
            })
            Unit
        }
    }

    suspend fun fetchAdminHistory(): Result<List<AdminHistoryRow>> = withContext(Dispatchers.IO) {
        runCatching {
            val root = getJsonNullable("/saiful_glory/history.json") ?: return@runCatching emptyList()
            buildList {
                val keys = root.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val h = root.optJSONObject(k) ?: continue
                    add(
                        AdminHistoryRow(
                            username = h.optString("username", ""),
                            guildId = h.optString("guild_id", ""),
                            count = h.optInt("count", 0),
                            region = h.optString("region", "BD"),
                            atEpoch = h.optDouble("at", 0.0)
                        )
                    )
                }
            }.sortedByDescending { it.atEpoch }
        }
    }

    suspend fun fetchAdminStats(liveGlory: Int, liveMatches: Int): Result<AdminStatsSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val users = adminListUsers().getOrDefault(emptyList())
            val coupons = adminListCoupons().getOrDefault(emptyList())
            AdminStatsSnapshot(
                totalUsers = users.size,
                totalCredits = users.sumOf { it.credits },
                totalCoupons = coupons.size,
                totalCouponCredits = coupons.filter { it.usedBy == null }.sumOf { it.credits },
                totalGlory = liveGlory,
                totalMatches = liveMatches
            )
        }
    }

    private fun parseUserGuilds(arr: JSONArray?): List<AuthGuildHistoryItem> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val g = arr.optJSONObject(i) ?: continue
                add(
                    AuthGuildHistoryItem(
                        guildId = g.optString("guild_id", ""),
                        clanId = g.optString("clan_id", g.optString("guild_id")),
                        count = g.optInt("count", 0),
                        region = g.optString("region", "BD"),
                        currentBots = g.optInt("current_bots", 0),
                        atEpoch = g.optDouble("at", 0.0)
                    )
                )
            }
        }
    }

    private fun getJsonNullable(path: String): JSONObject? {
        val req = Request.Builder().url("$databaseUrl$path").get().build()
        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("Firebase HTTP ${resp.code}: ${extractFirebaseError(raw)}")
            if (raw.isBlank() || raw == "null") return null
            return JSONObject(raw)
        }
    }

    private fun putJson(path: String, json: JSONObject): JSONObject {
        val body = json.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
        val req = Request.Builder().url("$databaseUrl$path").put(body).build()
        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("Firebase HTTP ${resp.code}: ${extractFirebaseError(raw)}")
            return if (raw.isBlank() || raw == "null") json else JSONObject(raw)
        }
    }

    private fun patchJson(path: String, json: JSONObject): JSONObject {
        val body = json.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
        val req = Request.Builder().url("$databaseUrl$path").patch(body).build()
        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("Firebase HTTP ${resp.code}: ${extractFirebaseError(raw)}")
            return if (raw.isBlank() || raw == "null") json else JSONObject(raw)
        }
    }

    private fun extractFirebaseError(raw: String): String {
        return runCatching { JSONObject(raw).optString("error").ifBlank { raw } }.getOrDefault(raw).take(140)
    }

    private fun sanitizeKey(raw: String): String =
        raw.trim().replace(Regex("[.#$\\[\\]/]"), "_")

    private fun sha256(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    companion object {
        const val FIXED_ADMIN_USERNAME = "SAIFUL7X"
        private const val FIXED_ADMIN_PASSWORD_SHA256 =
            "fccbc79341d5ea6a466ca2f902db474c51906dad45ce25878038ea5648e42d98"
    }
}
