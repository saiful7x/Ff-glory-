package com.example.ui.viewmodel

import com.example.domain.model.BridgeStatsSnapshot
import com.example.domain.model.ClanSnapshot
import com.example.domain.model.ConsoleLogLine
import com.example.domain.model.LiveTeamGroup
import com.example.domain.model.LogStyle
import com.example.domain.model.Region
import com.example.domain.model.ServerConnectionState
import java.util.Locale

object ConsoleFormatters {

    fun computeCreationPercent(done: Int, total: Int): Int {
        if (total <= 0) return 0
        return ((done.coerceAtLeast(0) * 100) / total).coerceIn(0, 100)
    }

    fun regionPromptBox(nextId: () -> Long): List<ConsoleLogLine> = listOf(
        ConsoleLogLine(nextId(), "┌──────────────────────────────────────────┐", LogStyle.BOX_BORDER),
        ConsoleLogLine(nextId(), "│   SAIFUL BR GLORY BOT • SETUP            │", LogStyle.BOX_TITLE),
        ConsoleLogLine(nextId(), "├──────────────────────────────────────────┤", LogStyle.BOX_BORDER),
        ConsoleLogLine(nextId(), "│  Select Your Country / Region:           │", LogStyle.PLAIN),
        ConsoleLogLine(nextId(), "│    [1] Bangladesh (BD)                   │", LogStyle.BOX_OPTION_PRIMARY),
        ConsoleLogLine(nextId(), "│    [2] India (IND)                       │", LogStyle.BOX_OPTION_SECONDARY),
        ConsoleLogLine(nextId(), "└──────────────────────────────────────────┘", LogStyle.BOX_BORDER),
        ConsoleLogLine(nextId(), "> Choice (1/2) [1]:", LogStyle.PROMPT_BLUE)
    )

    fun botCountPromptBox(nextId: () -> Long): List<ConsoleLogLine> = listOf(
        ConsoleLogLine(nextId(), "┌──────────────────────────────────────────┐", LogStyle.BOX_BORDER),
        ConsoleLogLine(nextId(), "│   SELECT BOT COUNT (1 - 4)               │", LogStyle.BOX_TITLE),
        ConsoleLogLine(nextId(), "├──────────────────────────────────────────┤", LogStyle.BOX_BORDER),
        ConsoleLogLine(nextId(), "│  Select Bots to Create:                  │", LogStyle.PLAIN),
        ConsoleLogLine(nextId(), "│    [1] 1 Bot   [2] 2 Bots                │", LogStyle.BOX_OPTION_PRIMARY),
        ConsoleLogLine(nextId(), "│    [3] 3 Bots  [4] 4 Bots (Full Squad)   │", LogStyle.BOX_OPTION_SECONDARY),
        ConsoleLogLine(nextId(), "└──────────────────────────────────────────┘", LogStyle.BOX_BORDER),
        ConsoleLogLine(nextId(), "> Choice (1-4) [4]:", LogStyle.PROMPT_BLUE)
    )

    fun rejoinPromptBox(nextId: () -> Long): List<ConsoleLogLine> = listOf(
        ConsoleLogLine(nextId(), "┌──────────────────────────────────────────┐", LogStyle.BOX_BORDER),
        ConsoleLogLine(nextId(), "│   AUTO REJOIN MODE                       │", LogStyle.BOX_TITLE),
        ConsoleLogLine(nextId(), "├──────────────────────────────────────────┤", LogStyle.BOX_BORDER),
        ConsoleLogLine(nextId(), "│  Enable Auto Rejoin?                     │", LogStyle.PLAIN),
        ConsoleLogLine(nextId(), "│    [1] Rejoin ON  (Auto Rejoin)          │", LogStyle.BOX_OPTION_PRIMARY),
        ConsoleLogLine(nextId(), "│    [2] Rejoin OFF (Single Session)       │", LogStyle.BOX_OPTION_SECONDARY),
        ConsoleLogLine(nextId(), "└──────────────────────────────────────────┘", LogStyle.BOX_BORDER),
        ConsoleLogLine(nextId(), "> Choice (1/2) [1]:", LogStyle.PROMPT_BLUE)
    )

    fun guildPromptBox(nextId: () -> Long): List<ConsoleLogLine> = listOf(
        ConsoleLogLine(nextId(), "┌──────────────────────────────────────────┐", LogStyle.BOX_BORDER),
        ConsoleLogLine(nextId(), "│   GUILD / CLAN UID                       │", LogStyle.BOX_TITLE),
        ConsoleLogLine(nextId(), "├──────────────────────────────────────────┤", LogStyle.BOX_BORDER),
        ConsoleLogLine(nextId(), "│  Enter numeric Guild UID (5-12 digits)   │", LogStyle.BOX_OPTION_PRIMARY),
        ConsoleLogLine(nextId(), "└──────────────────────────────────────────┘", LogStyle.BOX_BORDER),
        ConsoleLogLine(nextId(), "> Guild UID:", LogStyle.PROMPT_BLUE)
    )

    fun finalLaunchSummaryBox(
        nextId: () -> Long,
        region: Region,
        botCount: Int,
        rejoinEnabled: Boolean,
        guildUid: String
    ): List<ConsoleLogLine> = listOf(
        ConsoleLogLine(nextId(), "┌──────────────────────────────────────────┐", LogStyle.BOX_BORDER),
        ConsoleLogLine(nextId(), "│   FINAL • CREATING BOTS                  │", LogStyle.BOX_TITLE),
        ConsoleLogLine(nextId(), "├──────────────────────────────────────────┤", LogStyle.BOX_BORDER),
        ConsoleLogLine(nextId(), "│  Region : ${region.displayName}", LogStyle.INFO_CYAN),
        ConsoleLogLine(nextId(), "│  Bots   : $botCount | Rejoin: ${if (rejoinEnabled) "ON" else "OFF"}", LogStyle.BOX_OPTION_PRIMARY),
        ConsoleLogLine(nextId(), "│  Guild  : $guildUid", LogStyle.PLAIN),
        ConsoleLogLine(nextId(), "└──────────────────────────────────────────┘", LogStyle.BOX_BORDER)
    )

    fun buildLiveSummaryAsciiLines(
        connectionState: ServerConnectionState,
        region: Region,
        guildUid: String,
        rejoinEnabled: Boolean,
        stats: BridgeStatsSnapshot?,
        liveTeams: List<LiveTeamGroup>,
        liveClanInfo: ClanSnapshot?,
        isCreating: Boolean = false,
        creationPercent: Int = 0,
        creationDoneCount: Int = 0,
        creationTotalCount: Int = 0,
        creationStageText: String = ""
    ): List<ConsoleLogLine> {
        var lineId = 10_000L
        fun add(text: String, style: LogStyle): ConsoleLogLine =
            ConsoleLogLine(lineId++, text, style)

        val isConnected = connectionState is ServerConnectionState.Connected
        val uptimeLabel = formatHms(stats?.uptimeSec ?: 0)
        val resolvedGuild = guildUid.ifBlank {
            liveTeams.firstOrNull()?.clanId?.takeIf { it.isNotBlank() }
                ?: stats?.accounts?.firstOrNull()?.clanId?.takeIf { it.isNotBlank() }
                ?: "Not Set"
        }
        val realTimeGlory = maxOf(
            stats?.totalGlory ?: 0,
            liveClanInfo?.totalGlory ?: 0,
            liveTeams.sumOf { it.groupGlory }
        )
        val gloryGained = maxOf(
            liveClanInfo?.totalGained ?: 0,
            liveTeams.sumOf { it.groupGloryGained }
        )
        val glorySuffix = if (gloryGained > 0) " (+$gloryGained)" else ""

        return buildList {
            if (isCreating) {
                val safeTotal = creationTotalCount.coerceAtLeast(1)
                val filled = ((creationPercent.coerceIn(0, 100) * 16) / 100).coerceIn(0, 16)
                val bar = "█".repeat(filled) + "░".repeat(16 - filled)
                add(add("┌──────────────────────────────────────────┐", LogStyle.SUCCESS_GREEN))
                add(add("│  CREATING BOTS : $creationDoneCount / $safeTotal ($creationPercent%)", LogStyle.INFO_CYAN))
                add(add("│  [$bar] $creationPercent%", LogStyle.SUCCESS_GREEN))
                if (creationStageText.isNotBlank()) {
                    add(add("│  $creationStageText", LogStyle.WARNING_AMBER))
                }
                add(add("└──────────────────────────────────────────┘", LogStyle.SUCCESS_GREEN))
            }

            add(add("┌──────────────────────────────────────────┐", LogStyle.INFO_CYAN))
            add(add("│  SAIFUL BR GLORY • VIP ENGINE            │", LogStyle.WARNING_AMBER))
            add(add("│  Region : ${region.code}  | Up: $uptimeLabel", LogStyle.INFO_CYAN))
            add(add("│  Guild  : $resolvedGuild", LogStyle.WARNING_AMBER))
            add(add("├──────────────────────────────────────────┤", LogStyle.INFO_CYAN))
            add(add("│  LIVE SUMMARY", LogStyle.WARNING_AMBER))
            if (!isConnected || stats == null) {
                add(add("│   Status         : OFFLINE", LogStyle.ERROR_ROSE))
                add(add("│   Rejoin Mode    : ${if (rejoinEnabled) "ON" else "OFF"}", LogStyle.PLAIN))
            } else {
                add(add("│   Online Bots    : ${stats.totalOnline} / ${stats.totalAccounts}", LogStyle.SUCCESS_GREEN))
                add(add("│   Groups Created : ${liveTeams.size}", LogStyle.INFO_CYAN))
                add(add("│   Match Started  : ${stats.totalMatchesStarted} / ${stats.totalActiveMatches}", LogStyle.WARNING_AMBER))
                add(add("│   Match Complete : ${stats.totalMatches}", LogStyle.BOX_OPTION_SECONDARY))
                add(add("│   Total Glory    : $realTimeGlory$glorySuffix", LogStyle.SUCCESS_GREEN))
                add(add("│   EXP Gained     : +${stats.totalExpGained} (${stats.expPerHour}/h)", LogStyle.INFO_CYAN))
            }
            add(add("├──────────────────────────────────────────┤", LogStyle.INFO_CYAN))
            add(add("│  SQUAD ACTIVITY", LogStyle.WARNING_AMBER))
            if (liveTeams.isEmpty()) {
                add(add("│   No active squads yet", LogStyle.MUTED))
            } else {
                liveTeams.forEachIndexed { idx, team ->
                    val name = team.groupId.ifBlank { "SQUAD_${idx + 1}" }
                    add(add("│   [$name]", LogStyle.PLAIN))
                    add(add("│    On:${team.aliveBots}/${team.bots.size} Act:${team.activeMatches} Mat:${team.matchesPlayed} Glory:${team.groupGlory}", LogStyle.SUCCESS_GREEN))
                    add(add("│    Now: ${team.clanName.ifBlank { "Searching BR Match..." }}", LogStyle.BOX_OPTION_SECONDARY))
                }
            }
            add(add("├──────────────────────────────────────────┤", LogStyle.INFO_CYAN))
            add(add("│  BOTS LIVE STATUS", LogStyle.WARNING_AMBER))
            val bots = stats?.accounts.orEmpty()
            if (bots.isEmpty()) {
                add(add("│   Waiting for bots...", LogStyle.MUTED))
            } else {
                bots.forEachIndexed { idx, bot ->
                    val st = if (bot.isPaused) "PAUSED" else bot.status.uppercase(Locale.US)
                    val style = when {
                        bot.isPaused -> LogStyle.WARNING_AMBER
                        st.contains("ERR") || st.contains("FAIL") -> LogStyle.ERROR_ROSE
                        st.contains("MATCH") || st.contains("ONLINE") -> LogStyle.SUCCESS_GREEN
                        else -> LogStyle.BOX_OPTION_SECONDARY
                    }
                    add(add("│   ${idx + 1}. ${bot.uid} Lv${bot.level} $st", style))
                }
            }
            add(add("├──────────────────────────────────────────┤", LogStyle.INFO_CYAN))
            add(add("│  Live Sync: ${if (isConnected) "2.5s" else "Offline"} | Rejoin: ${if (rejoinEnabled) "ON" else "OFF"}", LogStyle.INFO_CYAN))
            add(add("└──────────────────────────────────────────┘", LogStyle.INFO_CYAN))
        }
    }

    private fun formatHms(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val hrs = safe / 3600
        val mins = (safe % 3600) / 60
        val secs = safe % 60
        return String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
    }
}
