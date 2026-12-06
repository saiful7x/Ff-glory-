package com.example.data.remote

import com.example.domain.model.AdminCouponItem
import com.example.domain.model.AdminHistoryRow
import com.example.domain.model.AdminStatsSnapshot
import com.example.domain.model.AdminUserItem
import com.example.domain.model.AuthGuildHistoryItem
import com.example.domain.model.AuthSessionState
import com.example.domain.model.BridgeProgressState
import com.example.domain.model.BridgeStatsSnapshot
import com.example.domain.model.ClanHistoryPoint
import com.example.domain.model.ClanSnapshot
import com.example.domain.model.LiveBotAccount
import com.example.domain.model.LiveTeamGroup
import com.example.domain.model.NoticeItem
import com.example.domain.model.ServerLogEntry
import com.example.domain.model.SquadBotCredential
import org.json.JSONArray
import org.json.JSONObject

object ServerJsonParsers {

    fun parseStatsJson(rawJson: String): BridgeStatsSnapshot {
        val obj = JSONObject(rawJson)
        val clansObj = obj.optJSONObject("clans")
        val clans = mutableListOf<ClanSnapshot>()
        if (clansObj != null) {
            val keys = clansObj.keys()
            while (keys.hasNext()) {
                val cid = keys.next()
                val cObj = clansObj.optJSONObject(cid) ?: continue
                clans += parseClanObject(cid, cObj, isLive = true)
            }
        }
        val accounts = parseAccountsArray(obj.optJSONArray("accounts"))
        val logs = parseLogsArray(obj.optJSONArray("logs"))
        val progress = parseProgressState(
            creating = obj.optBoolean("creating", false),
            meta = obj.optJSONObject("create_meta"),
            lines = obj.optJSONArray("create_progress")
        )
        return BridgeStatsSnapshot(
            totalAccounts = obj.optInt("total_accounts", accounts.size),
            totalOnline = obj.optInt("total_online", 0),
            totalMatches = obj.optInt("total_matches", 0),
            totalMatchesStarted = obj.optInt("total_matches_started", 0),
            totalActiveMatches = obj.optInt("total_active_matches", 0),
            totalExpGained = obj.optInt("total_gained_exp", 0),
            totalGlory = obj.optInt("total_glory", 0),
            uptimeSec = obj.optInt("uptime", 0),
            expPerHour = obj.optInt("exp_per_hour", 0),
            matchesPerHour = obj.optInt("matches_per_hour", 0),
            maxConcurrentMatches = obj.optInt("max_concurrent_matches", 0),
            creating = obj.optBoolean("creating", false),
            progressState = progress,
            accounts = accounts,
            logs = logs,
            clans = clans
        )
    }

    fun parseProgressState(creating: Boolean, meta: JSONObject?, lines: JSONArray?): BridgeProgressState {
        val progressLines = buildList {
            if (lines != null) {
                for (i in 0 until lines.length()) {
                    add(lines.optString(i))
                }
            }
        }
        return BridgeProgressState(
            creating = creating,
            stageText = meta?.optString("stage_text", if (creating) "Creating..." else "Idle") ?: "Idle",
            step = meta?.optInt("step", 0) ?: 0,
            done = meta?.optInt("done", 0) ?: 0,
            total = meta?.optInt("total", 0) ?: 0,
            region = meta?.optString("region", "BD") ?: "BD",
            clanId = meta?.optString("clan_id", "") ?: "",
            progressLines = progressLines
        )
    }

    fun parseAccountsArray(arr: JSONArray?): List<LiveBotAccount> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val a = arr.optJSONObject(i) ?: continue
                add(
                    LiveBotAccount(
                        uid = a.optString("uid", a.optString("account_id")),
                        authUid = a.optString("auth_uid", a.optString("uid")),
                        nickname = a.optString("nickname", "Bot"),
                        region = a.optString("region", "BD"),
                        status = a.optString("status", "UNKNOWN"),
                        isPaused = a.optBoolean("is_paused", false),
                        activeMatches = a.optInt("active_matches", 0),
                        matchesPlayed = a.optInt("matches_played", a.optInt("matches", 0)),
                        level = a.optInt("level", 2),
                        exp = a.optInt("exp", 0),
                        gainedExp = a.optInt("gained_exp", 0),
                        clanId = a.optString("clan_id", ""),
                        groupId = a.optString("group_id", ""),
                        lastMatchTime = a.optString("last_match_time", "Ready"),
                        clanGlory = a.optInt("clan_glory", 0),
                        gainedGlory = a.optInt("gained_glory", 0)
                    )
                )
            }
        }
    }

    fun parseLogsArray(arr: JSONArray?): List<ServerLogEntry> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val l = arr.optJSONObject(i) ?: continue
                add(
                    ServerLogEntry(
                        epochSec = l.optDouble("t", 0.0),
                        timeLabel = l.optString("time", "--:--:--"),
                        message = l.optString("message", ""),
                        level = l.optString("level", "info")
                    )
                )
            }
        }
    }

    fun parseTeamsJson(rawJson: String): List<LiveTeamGroup> {
        val obj = JSONObject(rawJson)
        val arr = obj.optJSONArray("teams") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val t = arr.optJSONObject(i) ?: continue
                val bots = parseAccountsArray(t.optJSONArray("bots_live"))
                add(
                    LiveTeamGroup(
                        groupId = t.optString("group_id", t.optString("clan_id", "team_$i")),
                        clanId = t.optString("clan_id", ""),
                        clanName = t.optString("clan_name", "Guild"),
                        region = t.optString("region", "BD"),
                        aliveBots = t.optInt("alive_bots", 0),
                        activeMatches = t.optInt("active_matches", 0),
                        matchesPlayed = t.optInt("matches_played", 0),
                        totalGainedExp = t.optInt("total_gained_exp", 0),
                        groupGlory = t.optInt("group_glory", 0),
                        groupGloryGained = t.optInt("group_glory_gained", 0),
                        uptimeSeconds = t.optInt("uptime_seconds", 0),
                        bots = bots
                    )
                )
            }
        }
    }

    fun parseClanObject(cid: String, obj: JSONObject, isLive: Boolean): ClanSnapshot {
        val historyArr = obj.optJSONArray("history")
        val history = buildList {
            if (historyArr != null) {
                for (i in 0 until historyArr.length()) {
                    val h = historyArr.optJSONObject(i) ?: continue
                    add(
                        ClanHistoryPoint(
                            epochSec = h.optLong("t", 0L),
                            timeLabel = h.optString("time", "--:--"),
                            totalGlory = h.optInt("total_glory", 0),
                            weeklyGlory = h.optInt("weekly_glory", 0),
                            weeklyGained = h.optInt("weekly_gained", 0),
                            totalGained = h.optInt("total_gained", 0)
                        )
                    )
                }
            }
        }
        val initialTotal = obj.optInt("initial_total_glory", 0)
        val totalGlory = obj.optInt("total_glory", 0)
        val totalGained = obj.optInt("total_gained", (totalGlory - initialTotal).coerceAtLeast(0))
        return ClanSnapshot(
            clanId = obj.optString("clan_id", cid),
            clanName = obj.optString("clan_name", "Guild $cid"),
            captainUid = obj.optLong("captain_uid", 0L),
            level = obj.optInt("level", 1),
            capacity = obj.optInt("capacity", 55),
            memberCount = obj.optInt("member_count", 0),
            slogan = obj.optString("slogan", ""),
            region = obj.optString("region", "BD"),
            honorPoints = obj.optInt("honor_points", 0),
            totalGlory = totalGlory,
            weeklyGlory = obj.optInt("weekly_glory", 0),
            initialTotalGlory = initialTotal,
            totalGained = totalGained,
            nextRewardAt = obj.optLong("next_reward_at", 0L),
            history = history,
            isLiveFromServer = isLive
        )
    }

    fun parseAuthMe(rawJson: String): AuthSessionState {
        val obj = JSONObject(rawJson)
        if (!obj.optBoolean("ok", false)) return AuthSessionState(isLoggedIn = false)
        return AuthSessionState(
            isLoggedIn = true,
            username = obj.optString("username", ""),
            isAdmin = obj.optBoolean("is_admin", false),
            credits = obj.optInt("credits", 0),
            guilds = parseGuildHistory(obj.optJSONArray("guilds"))
        )
    }

    fun parseGuildHistory(arr: JSONArray?): List<AuthGuildHistoryItem> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val g = arr.optJSONObject(i) ?: continue
                add(
                    AuthGuildHistoryItem(
                        guildId = g.optString("guild_id", g.optString("clan_id")),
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

    fun parseSquadInfo(rawJson: String): List<SquadBotCredential> {
        val obj = JSONObject(rawJson)
        val arr = obj.optJSONArray("bots") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val b = arr.optJSONObject(i) ?: continue
                add(
                    SquadBotCredential(
                        nickname = b.optString("nickname", ""),
                        accountId = b.optString("account_id", ""),
                        authUid = b.optString("auth_uid", ""),
                        password = b.optString("password", ""),
                        token = b.optString("token", ""),
                        level = b.optInt("level", 2),
                        region = b.optString("region", "BD")
                    )
                )
            }
        }
    }

    fun parseNotices(rawJson: String): List<NoticeItem> {
        val obj = JSONObject(rawJson)
        val arr = obj.optJSONArray("notices") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val n = arr.optJSONObject(i) ?: continue
                add(
                    NoticeItem(
                        id = n.optString("id", "n_$i"),
                        title = n.optString("title", ""),
                        message = n.optString("message", ""),
                        active = n.optBoolean("active", true)
                    )
                )
            }
        }
    }

    fun parseAdminCoupons(rawJson: String): List<AdminCouponItem> {
        val obj = JSONObject(rawJson)
        val arr = obj.optJSONArray("coupons") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val c = arr.optJSONObject(i) ?: continue
                add(
                    AdminCouponItem(
                        code = c.optString("code", ""),
                        credits = c.optInt("credits", 0),
                        usedBy = c.optString("used_by").takeIf { it.isNotBlank() && it != "null" }
                    )
                )
            }
        }
    }

    fun parseAdminUsers(rawJson: String): List<AdminUserItem> {
        val obj = JSONObject(rawJson)
        val arr = obj.optJSONArray("users") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val u = arr.optJSONObject(i) ?: continue
                add(
                    AdminUserItem(
                        username = u.optString("username", ""),
                        credits = u.optInt("credits", 0),
                        guildCount = u.optJSONArray("guilds")?.length() ?: 0
                    )
                )
            }
        }
    }

    fun parseAdminStats(rawJson: String): AdminStatsSnapshot {
        val obj = JSONObject(rawJson)
        return AdminStatsSnapshot(
            totalUsers = obj.optInt("total_users", 0),
            totalCredits = obj.optInt("total_credits", 0),
            totalCoupons = obj.optInt("total_coupons", 0),
            totalCouponCredits = obj.optInt("total_coupon_credits", 0),
            totalGlory = obj.optInt("total_glory", 0),
            totalMatches = obj.optInt("total_matches", 0)
        )
    }

    fun parseAdminHistory(rawJson: String): List<AdminHistoryRow> {
        val obj = JSONObject(rawJson)
        val arr = obj.optJSONArray("history") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val h = arr.optJSONObject(i) ?: continue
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
        }
    }
}
