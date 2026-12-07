package com.example.ui.viewmodel

import com.example.domain.model.BridgeStatsSnapshot
import com.example.domain.model.ConsoleLogLine
import com.example.domain.model.LogStyle
import com.example.domain.model.Region
import com.example.domain.model.ServerConnectionState

object ConsoleFormatters {

    fun computeCreationPercent(done: Int, total: Int): Int {
        if (total <= 0) return 0
        return ((done.coerceAtLeast(0) * 100) / total).coerceIn(0, 100)
    }

    fun botCountPromptBox(nextId: () -> Long): List<ConsoleLogLine> = listOf(
        ConsoleLogLine(nextId(), "┌───────────────────────────────────────────┐", LogStyle.BOX_BORDER),
        ConsoleLogLine(nextId(), "│  STEP 1 • SELECT BOT COUNT (1 - 4)        │", LogStyle.BOX_TITLE),
        ConsoleLogLine(nextId(), "├───────────────────────────────────────────┤", LogStyle.BOX_BORDER),
        ConsoleLogLine(nextId(), "│  [1] 1 Bot   [2] 2 Bots                   │", LogStyle.BOX_OPTION_PRIMARY),
        ConsoleLogLine(nextId(), "│  [3] 3 Bots  [4] 4 Bots (Full Squad)      │", LogStyle.BOX_OPTION_SECONDARY),
        ConsoleLogLine(nextId(), "└───────────────────────────────────────────┘", LogStyle.BOX_BORDER),
        ConsoleLogLine(nextId(), "> Select Bot Count (1-4):", LogStyle.PROMPT_BLUE)
    )

    fun rejoinPromptBox(nextId: () -> Long): List<ConsoleLogLine> = listOf(
        ConsoleLogLine(nextId(), "┌───────────────────────────────────────────┐", LogStyle.BOX_BORDER),
        ConsoleLogLine(nextId(), "│  STEP 2 • AUTO REJOIN MODE                │", LogStyle.BOX_TITLE),
        ConsoleLogLine(nextId(), "├───────────────────────────────────────────┤", LogStyle.BOX_BORDER),
        ConsoleLogLine(nextId(), "│  [1] Rejoin ON  ▸ Auto Rejoin Enabled     │", LogStyle.BOX_OPTION_PRIMARY),
        ConsoleLogLine(nextId(), "│  [2] Rejoin OFF ▸ Single Session          │", LogStyle.BOX_OPTION_SECONDARY),
        ConsoleLogLine(nextId(), "└───────────────────────────────────────────┘", LogStyle.BOX_BORDER),
        ConsoleLogLine(nextId(), "> Choose Rejoin (1=ON / 2=OFF):", LogStyle.PROMPT_BLUE)
    )

    fun guildPromptBox(nextId: () -> Long): List<ConsoleLogLine> = listOf(
        ConsoleLogLine(nextId(), "┌───────────────────────────────────────────┐", LogStyle.BOX_BORDER),
        ConsoleLogLine(nextId(), "│  STEP 3 • ENTER GUILD / CLAN UID          │", LogStyle.BOX_TITLE),
        ConsoleLogLine(nextId(), "├───────────────────────────────────────────┤", LogStyle.BOX_BORDER),
        ConsoleLogLine(nextId(), "│  Enter numeric Guild UID (5–12 digits)    │", LogStyle.BOX_OPTION_PRIMARY),
        ConsoleLogLine(nextId(), "└───────────────────────────────────────────┘", LogStyle.BOX_BORDER),
        ConsoleLogLine(nextId(), "> Guild UID:", LogStyle.PROMPT_BLUE)
    )

    fun finalLaunchSummaryBox(
        nextId: () -> Long,
        region: Region,
        botCount: Int,
        rejoinEnabled: Boolean,
        guildUid: String
    ): List<ConsoleLogLine> = listOf(
        ConsoleLogLine(nextId(), "┌───────────────────────────────────────────┐", LogStyle.BOX_BORDER),
        ConsoleLogLine(nextId(), "│  FINAL • CREATING BOTS & LAUNCHING        │", LogStyle.BOX_TITLE),
        ConsoleLogLine(nextId(), "├───────────────────────────────────────────┤", LogStyle.BOX_BORDER),
        ConsoleLogLine(nextId(), "│  Region : ${region.displayName}", LogStyle.INFO_CYAN),
        ConsoleLogLine(nextId(), "│  Bots   : $botCount | Rejoin: ${if (rejoinEnabled) "ON" else "OFF"}", LogStyle.BOX_OPTION_PRIMARY),
        ConsoleLogLine(nextId(), "│  Guild  : $guildUid", LogStyle.PLAIN),
        ConsoleLogLine(nextId(), "└───────────────────────────────────────────┘", LogStyle.BOX_BORDER)
    )

    fun sessionSummaryBox(
        nextId: () -> Long,
        connectionState: ServerConnectionState,
        region: Region,
        guildUid: String,
        stats: BridgeStatsSnapshot?
    ): List<ConsoleLogLine> {
        val connLabel = when (connectionState) {
            is ServerConnectionState.Connected ->
                "ONLINE (${connectionState.endpoint} • ${connectionState.latencyMs}ms)"
            is ServerConnectionState.Unreachable ->
                "OFFLINE (${connectionState.endpoint}: ${connectionState.reason})"
            ServerConnectionState.Checking -> "CHECKING (/api/ping)..."
            ServerConnectionState.NotConfigured -> "NOT CONFIGURED"
        }
        return listOf(
            ConsoleLogLine(nextId(), "┌───────────────────────────────────────────┐", LogStyle.BOX_BORDER),
            ConsoleLogLine(nextId(), "│  SAIFUL GLORY PRO • SUMMARY               │", LogStyle.BOX_TITLE),
            ConsoleLogLine(nextId(), "├───────────────────────────────────────────┤", LogStyle.BOX_BORDER),
            ConsoleLogLine(nextId(), "│  Server  : $connLabel", LogStyle.INFO_CYAN),
            ConsoleLogLine(nextId(), "│  Region  : ${region.displayName}", LogStyle.BOX_OPTION_PRIMARY),
            ConsoleLogLine(nextId(), "│  Guild   : ${guildUid.ifBlank { "Not set" }}", LogStyle.PLAIN),
            ConsoleLogLine(
                nextId(),
                "│  Live    : Online=${stats?.totalOnline ?: 0}/${stats?.totalAccounts ?: 0} | Matches=${stats?.totalMatches ?: 0} | Glory=${stats?.totalGlory ?: 0}",
                LogStyle.SUCCESS_GREEN
            ),
            ConsoleLogLine(nextId(), "└───────────────────────────────────────────┘", LogStyle.BOX_BORDER)
        )
    }
}
