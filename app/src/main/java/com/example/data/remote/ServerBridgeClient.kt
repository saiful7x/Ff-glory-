package com.example.data.remote

import com.example.domain.model.AdminCouponItem
import com.example.domain.model.AdminHistoryRow
import com.example.domain.model.AdminStatsSnapshot
import com.example.domain.model.AdminUserItem
import com.example.domain.model.AuthGuildHistoryItem
import com.example.domain.model.AuthSessionState
import com.example.domain.model.BridgeProgressState
import com.example.domain.model.BridgeStatsSnapshot
import com.example.domain.model.ClanSnapshot
import com.example.domain.model.LiveBotAccount
import com.example.domain.model.LiveTeamGroup
import com.example.domain.model.NoticeItem
import com.example.domain.model.SquadBotCredential
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

sealed class ServerProbeResult {
    data class Success(
        val statusCode: Int,
        val latencyMs: Long,
        val normalizedUrl: String,
        val appName: String,
        val version: String,
        val rawBody: String
    ) : ServerProbeResult()

    data class Failure(
        val normalizedUrl: String,
        val errorMessage: String
    ) : ServerProbeResult()
}

private class SessionCookieJar : CookieJar {
    private val store = ConcurrentHashMap<String, List<Cookie>>()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val current = store[url.host].orEmpty().associateBy { it.name }.toMutableMap()
        cookies.forEach { cookie ->
            if (cookie.value.isEmpty() || cookie.expiresAt <= System.currentTimeMillis()) {
                current.remove(cookie.name)
            } else {
                current[cookie.name] = cookie
            }
        }
        store[url.host] = current.values.toList()
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val now = System.currentTimeMillis()
        return store[url.host].orEmpty().filter { it.expiresAt > now }
    }

    fun clearHost(host: String) {
        store.remove(host)
    }
}

/**
 * Complete OkHttp client implementing all 35 REST API endpoints defined in `main.py`'s `create_web_app()`.
 * Includes an HTTP session CookieJar so `/api/auth/login` and `/api/admin/login` `session` cookies work seamlessly.
 */
class ServerBridgeClient {

    private val cookieJar = SessionCookieJar()
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()

    fun normalizeAndValidateUrl(rawUrl: String): Result<String> {
        val trimmed = rawUrl.trim().trimEnd('/')
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Server URL is empty"))
        val candidate = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed else "http://$trimmed"
        val parsed = candidate.toHttpUrlOrNull() ?: return Result.failure(IllegalArgumentException("Invalid URL: $rawUrl"))
        val safeUrl = if (parsed.host == "0.0.0.0") {
            parsed.newBuilder().host("127.0.0.1").build()
        } else {
            parsed
        }
        return Result.success(safeUrl.toString().trimEnd('/'))
    }

    // 1. GET /api/ping
    suspend fun ping(rawUrl: String): ServerProbeResult = withContext(Dispatchers.IO) {
        val baseUrl = normalizeAndValidateUrl(rawUrl).getOrElse {
            return@withContext ServerProbeResult.Failure(rawUrl, it.message ?: "Invalid URL")
        }
        val startNs = System.nanoTime()
        try {
            val req = Request.Builder().url("$baseUrl/api/ping").get().header("Accept", "application/json").build()
            httpClient.newCall(req).execute().use { resp ->
                val latency = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext ServerProbeResult.Failure(baseUrl, "HTTP ${resp.code} ${resp.message}".trim())
                }
                val json = runCatching { JSONObject(body) }.getOrNull()
                if (json == null || !json.optBoolean("pong", false)) {
                    return@withContext ServerProbeResult.Failure(baseUrl, "Unexpected /api/ping payload: ${body.take(120)}")
                }
                ServerProbeResult.Success(
                    statusCode = resp.code,
                    latencyMs = latency,
                    normalizedUrl = baseUrl,
                    appName = json.optString("app", "SAIFUL GLORY PRO"),
                    version = json.optString("version", "OB55"),
                    rawBody = body
                )
            }
        } catch (e: Exception) {
            ServerProbeResult.Failure(baseUrl, e.localizedMessage ?: e.javaClass.simpleName)
        }
    }

    // 2. GET /api/stats
    suspend fun fetchStats(rawUrl: String): Result<BridgeStatsSnapshot> = getJson(rawUrl, "/api/stats") {
        ServerJsonParsers.parseStatsJson(it)
    }

    // 3. GET /api/state
    suspend fun fetchState(rawUrl: String): Result<List<LiveBotAccount>> = getJson(rawUrl, "/api/state") {
        ServerJsonParsers.parseAccountsArray(JSONObject(it).optJSONArray("accounts"))
    }

    // 4. GET /api/progress
    suspend fun fetchProgress(rawUrl: String): Result<BridgeProgressState> = getJson(rawUrl, "/api/progress") {
        val o = JSONObject(it)
        ServerJsonParsers.parseProgressState(
            creating = o.optBoolean("creating", false),
            meta = o.optJSONObject("create_meta"),
            lines = o.optJSONArray("create_progress")
        )
    }

    // 5. POST /api/logs/clear
    suspend fun clearServerLogs(rawUrl: String): Result<Boolean> = postJsonOk(rawUrl, "/api/logs/clear", JSONObject())

    // 6. POST /api/create_team
    suspend fun createTeam(
        rawUrl: String,
        region: String,
        clanId: String,
        count: Int,
        rejoin: Boolean = true
    ): Result<String> =
        postJson(rawUrl, "/api/create_team", JSONObject().apply {
            put("region", region)
            put("clan_id", clanId)
            put("count", count)
            put("rejoin", rejoin)
        }) { raw ->
            val o = JSONObject(raw)
            if (!o.optBoolean("ok", false)) error(o.optString("error", "Create team failed"))
            o.optString("msg", "Squad creation started")
        }

    // 7. POST /api/account/add
    suspend fun addAccount(rawUrl: String, uid: String, password: String): Result<Unit> =
        postJsonStatus(rawUrl, "/api/account/add", JSONObject().apply {
            put("uid", uid)
            put("password", password)
        })

    // 8. POST /api/account/delete
    suspend fun deleteAccount(rawUrl: String, uid: String, authUid: String = ""): Result<Unit> =
        postJsonStatus(rawUrl, "/api/account/delete", JSONObject().apply {
            put("uid", uid)
            put("auth_uid", authUid)
        })

    // 9. POST /api/account/refresh
    suspend fun refreshAccount(rawUrl: String, uid: String): Result<Unit> =
        postJsonStatus(rawUrl, "/api/account/refresh", JSONObject().apply { put("uid", uid) })

    // 10. POST /api/account/pause
    suspend fun pauseAccount(rawUrl: String, uid: String): Result<Boolean> =
        postJson(rawUrl, "/api/account/pause", JSONObject().apply { put("uid", uid) }) { raw ->
            val o = JSONObject(raw)
            if (o.optString("status") != "ok") error(o.optString("error", "Pause failed"))
            o.optBoolean("is_paused", false)
        }

    // 11. POST /api/account/pause_all
    suspend fun pauseAllAccounts(rawUrl: String): Result<Boolean> =
        postJson(rawUrl, "/api/account/pause_all", JSONObject()) { raw ->
            val o = JSONObject(raw)
            if (o.optString("status") != "ok") error(o.optString("error", "Pause all failed"))
            o.optBoolean("all_paused", true)
        }

    // 12. POST /api/account/restart
    suspend fun restartAccount(rawUrl: String, uid: String): Result<String> =
        postJson(rawUrl, "/api/account/restart", JSONObject().apply { put("uid", uid) }) { raw ->
            val o = JSONObject(raw)
            if (!o.optBoolean("ok", false)) error(o.optString("error", "Restart failed"))
            o.optString("message", "Restarted $uid")
        }

    // 13. GET /api/teams
    suspend fun fetchTeams(rawUrl: String): Result<List<LiveTeamGroup>> = getJson(rawUrl, "/api/teams") {
        ServerJsonParsers.parseTeamsJson(it)
    }

    // 14. POST /api/team/delete
    suspend fun deleteTeam(rawUrl: String, groupOrClanId: String): Result<Boolean> =
        postJsonOk(rawUrl, "/api/team/delete", JSONObject().apply {
            put("group_id", groupOrClanId)
            put("clan_id", groupOrClanId)
        })

    // 15. GET /api/clan/info
    suspend fun fetchClanInfo(rawUrl: String, clanId: String, region: String): Result<ClanSnapshot> =
        getJson(rawUrl, "/api/clan/info?clan_id=$clanId&region=$region&refresh=1") {
            ServerJsonParsers.parseClanObject(clanId, JSONObject(it), isLive = true)
        }

    // 16. POST /api/auth/register
    suspend fun authRegister(rawUrl: String, username: String, password: String): Result<Boolean> =
        postJsonOk(rawUrl, "/api/auth/register", JSONObject().apply {
            put("username", username)
            put("password", password)
        })

    // 17. POST /api/auth/login
    suspend fun authLogin(rawUrl: String, username: String, password: String): Result<Boolean> =
        postJsonOk(rawUrl, "/api/auth/login", JSONObject().apply {
            put("username", username)
            put("password", password)
        })

    // 18. POST /api/auth/logout
    suspend fun authLogout(rawUrl: String): Result<Boolean> {
        val res = postJsonOk(rawUrl, "/api/auth/logout", JSONObject())
        rawUrl.toHttpUrlOrNull()?.host?.let { cookieJar.clearHost(it) }
        return res
    }

    // 19. GET /api/auth/me
    suspend fun authMe(rawUrl: String): Result<AuthSessionState> = getJson(rawUrl, "/api/auth/me") {
        ServerJsonParsers.parseAuthMe(it)
    }

    // 20. POST /api/user/redeem
    suspend fun userRedeemCoupon(rawUrl: String, code: String): Result<Pair<Int, Int>> =
        postJson(rawUrl, "/api/user/redeem", JSONObject().apply { put("code", code) }) { raw ->
            val o = JSONObject(raw)
            if (!o.optBoolean("ok", false)) error(o.optString("error", "Redeem failed"))
            o.optInt("credits_added", 0) to o.optInt("new_balance", 0)
        }

    // 21. POST /api/user/start_guild
    suspend fun userStartGuild(rawUrl: String, clanId: String, count: Int, region: String): Result<Int> =
        postJson(rawUrl, "/api/user/start_guild", JSONObject().apply {
            put("clan_id", clanId)
            put("guild_id", clanId)
            put("count", count)
            put("region", region)
        }) { raw ->
            val o = JSONObject(raw)
            if (!o.optBoolean("ok", false)) error(o.optString("error", "Start guild failed"))
            o.optInt("credits_left", 0)
        }

    // 22. POST /api/user/change_password
    suspend fun userChangePassword(rawUrl: String, oldPw: String, newPw: String): Result<Boolean> =
        postJsonOk(rawUrl, "/api/user/change_password", JSONObject().apply {
            put("old_password", oldPw)
            put("new_password", newPw)
        })

    // 23. GET /api/user/squad_info
    suspend fun userSquadInfo(rawUrl: String, clanId: String): Result<List<SquadBotCredential>> =
        getJson(rawUrl, "/api/user/squad_info?clan_id=$clanId") { raw ->
            val o = JSONObject(raw)
            if (!o.optBoolean("ok", false)) error(o.optString("error", "Failed to load squad info"))
            ServerJsonParsers.parseSquadInfo(raw)
        }

    // 24. GET /api/user/history
    suspend fun userHistory(rawUrl: String): Result<List<AuthGuildHistoryItem>> =
        getJson(rawUrl, "/api/user/history") { raw ->
            val o = JSONObject(raw)
            if (!o.optBoolean("ok", false)) error(o.optString("error", "Failed to load history"))
            ServerJsonParsers.parseGuildHistory(o.optJSONArray("history"))
        }

    // 25. GET /api/notices
    suspend fun fetchNotices(rawUrl: String): Result<List<NoticeItem>> =
        getJson(rawUrl, "/api/notices") { ServerJsonParsers.parseNotices(it) }

    // 26. POST /api/admin/login
    suspend fun adminLogin(rawUrl: String, password: String): Result<Boolean> =
        postJsonOk(rawUrl, "/api/admin/login", JSONObject().apply { put("password", password) })

    // 27. POST /api/admin/coupon/create
    suspend fun adminCreateCoupon(rawUrl: String, credits: Int): Result<String> =
        postJson(rawUrl, "/api/admin/coupon/create", JSONObject().apply { put("credits", credits) }) { raw ->
            val o = JSONObject(raw)
            if (!o.optBoolean("ok", false)) error(o.optString("error", "Unauthorized"))
            o.optString("code", "")
        }

    // 28. GET /api/admin/coupons
    suspend fun adminCoupons(rawUrl: String): Result<List<AdminCouponItem>> =
        getJson(rawUrl, "/api/admin/coupons") { raw ->
            val o = JSONObject(raw)
            if (!o.optBoolean("ok", false)) error(o.optString("error", "Unauthorized"))
            ServerJsonParsers.parseAdminCoupons(raw)
        }

    // 29. GET /api/admin/users
    suspend fun adminUsers(rawUrl: String): Result<List<AdminUserItem>> =
        getJson(rawUrl, "/api/admin/users") { raw ->
            val o = JSONObject(raw)
            if (!o.optBoolean("ok", false)) error(o.optString("error", "Unauthorized"))
            ServerJsonParsers.parseAdminUsers(raw)
        }

    // 30. POST /api/admin/credits/add
    suspend fun adminAddCredits(rawUrl: String, username: String, amount: Int): Result<Int> =
        postJson(rawUrl, "/api/admin/credits/add", JSONObject().apply {
            put("username", username)
            put("amount", amount)
        }) { raw ->
            val o = JSONObject(raw)
            if (!o.optBoolean("ok", false)) error(o.optString("error", "Failed"))
            o.optInt("new_balance", 0)
        }

    // 31. GET /api/admin/notices
    suspend fun adminNotices(rawUrl: String): Result<List<NoticeItem>> =
        getJson(rawUrl, "/api/admin/notices") { raw ->
            val o = JSONObject(raw)
            if (!o.optBoolean("ok", false)) error(o.optString("error", "Unauthorized"))
            ServerJsonParsers.parseNotices(raw)
        }

    // 32. POST /api/admin/notice/create
    suspend fun adminCreateNotice(rawUrl: String, title: String, message: String): Result<Boolean> =
        postJsonOk(rawUrl, "/api/admin/notice/create", JSONObject().apply {
            put("title", title)
            put("message", message)
        })

    // 33. POST /api/admin/notice/dismiss
    suspend fun adminDismissNotice(rawUrl: String, noticeId: String): Result<Boolean> =
        postJsonOk(rawUrl, "/api/admin/notice/dismiss", JSONObject().apply { put("id", noticeId) })

    // 34. GET /api/admin/stats
    suspend fun adminStats(rawUrl: String): Result<AdminStatsSnapshot> =
        getJson(rawUrl, "/api/admin/stats") { raw ->
            val o = JSONObject(raw)
            if (!o.optBoolean("ok", false)) error(o.optString("error", "Unauthorized"))
            ServerJsonParsers.parseAdminStats(raw)
        }

    // 35. GET /api/admin/history
    suspend fun adminHistory(rawUrl: String): Result<List<AdminHistoryRow>> =
        getJson(rawUrl, "/api/admin/history") { raw ->
            val o = JSONObject(raw)
            if (!o.optBoolean("ok", false)) error(o.optString("error", "Unauthorized"))
            ServerJsonParsers.parseAdminHistory(raw)
        }

    private suspend fun <T> getJson(rawUrl: String, path: String, parser: (String) -> T): Result<T> =
        withContext(Dispatchers.IO) {
            runCatching {
                val baseUrl = normalizeAndValidateUrl(rawUrl).getOrThrow()
                val req = Request.Builder().url("$baseUrl$path").get().header("Accept", "application/json").build()
                httpClient.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) error("HTTP ${resp.code} ${resp.message}".trim())
                    parser(body)
                }
            }
        }

    private suspend fun <T> postJson(rawUrl: String, path: String, json: JSONObject, parser: (String) -> T): Result<T> =
        withContext(Dispatchers.IO) {
            runCatching {
                val baseUrl = normalizeAndValidateUrl(rawUrl).getOrThrow()
                val body = json.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
                val req = Request.Builder().url("$baseUrl$path").post(body).header("Accept", "application/json").build()
                httpClient.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) error("HTTP ${resp.code} ${resp.message}".trim())
                    parser(raw)
                }
            }
        }

    private suspend fun postJsonOk(rawUrl: String, path: String, json: JSONObject): Result<Boolean> =
        postJson(rawUrl, path, json) { raw ->
            val o = JSONObject(raw)
            if (!o.optBoolean("ok", false)) error(o.optString("error", "Request rejected"))
            true
        }

    private suspend fun postJsonStatus(rawUrl: String, path: String, json: JSONObject): Result<Unit> =
        postJson(rawUrl, path, json) { raw ->
            val o = JSONObject(raw)
            if (o.optString("status") != "ok") error(o.optString("error", "Request rejected"))
        }
}
