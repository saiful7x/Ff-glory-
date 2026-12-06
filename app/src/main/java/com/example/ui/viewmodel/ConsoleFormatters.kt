package com.example.ui.viewmodel

import com.example.domain.model.BridgeStatsSnapshot
import com.example.domain.model.ConsoleLogLine
import com.example.domain.model.DiagnosticItem
import com.example.domain.model.LogStyle
import com.example.domain.model.Region
import com.example.domain.model.ServerConnectionState

object ConsoleFormatters {

    fun regionPromptBox(nextId: () -> Long): List<ConsoleLogLine> = listOf(
        ConsoleLogLine(nextId(), "┌───────────────────────────────────────────┐", LogStyle.BOX_BORDER),
        ConsoleLogLine(nextId(), "│  01 • BACKEND TARGET REGION               │", LogStyle.BOX_TITLE),
        ConsoleLogLine(nextId(), "├───────────────────────────────────────────┤", LogStyle.BOX_BORDER),
        ConsoleLogLine(nextId(), "│  [1] Bangladesh (BD)   ▸ BD Server        │", LogStyle.BOX_OPTION_PRIMARY),
        ConsoleLogLine(nextId(), "│  [2] India (IND)       ▸ IND Server       │", LogStyle.BOX_OPTION_SECONDARY),
        ConsoleLogLine(nextId(), "└───────────────────────────────────────────┘", LogStyle.BOX_BORDER),
        ConsoleLogLine(nextId(), "> Choose Region (1 / 2) [1]:", LogStyle.PROMPT_BLUE)
    )

    fun guildPromptBox(nextId: () -> Long): List<ConsoleLogLine> = listOf(
        ConsoleLogLine(nextId(), "┌───────────────────────────────────────────┐", LogStyle.BOX_BORDER),
        ConsoleLogLine(nextId(), "│  02 • GUILD / CLAN UID (FOR /create_team) │", LogStyle.BOX_TITLE),
        ConsoleLogLine(nextId(), "├───────────────────────────────────────────┤", LogStyle.BOX_BORDER),
        ConsoleLogLine(nextId(), "│  Enter numeric Guild UID (5–12 digits)    │", LogStyle.BOX_OPTION_PRIMARY),
        ConsoleLogLine(nextId(), "└───────────────────────────────────────────┘", LogStyle.BOX_BORDER),
        ConsoleLogLine(nextId(), "> Guild UID:", LogStyle.PROMPT_BLUE)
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
                "ONLINE (${connectionState.endpoint} • ${connectionState.latencyMs}ms • ${connectionState.version})"
            is ServerConnectionState.Unreachable ->
                "OFFLINE (${connectionState.endpoint}: ${connectionState.reason})"
            ServerConnectionState.Checking -> "CHECKING (/api/ping)..."
            ServerConnectionState.NotConfigured -> "NOT CONFIGURED"
        }
        return listOf(
            ConsoleLogLine(nextId(), "┌───────────────────────────────────────────┐", LogStyle.BOX_BORDER),
            ConsoleLogLine(nextId(), "│  SAIFUL GLORY PRO • LIVE BACKEND SUMMARY  │", LogStyle.BOX_TITLE),
            ConsoleLogLine(nextId(), "├───────────────────────────────────────────┤", LogStyle.BOX_BORDER),
            ConsoleLogLine(nextId(), "│  Server  : $connLabel", LogStyle.INFO_CYAN),
            ConsoleLogLine(nextId(), "│  Region  : ${region.displayName}", LogStyle.BOX_OPTION_PRIMARY),
            ConsoleLogLine(nextId(), "│  Guild   : ${guildUid.ifBlank { "Not set" }}", LogStyle.PLAIN),
            ConsoleLogLine(
                nextId(),
                "│  Live    : Online=${stats?.totalOnline ?: 0}/${stats?.totalAccounts ?: 0} | Matches=${stats?.totalMatches ?: 0} | Glory=${stats?.totalGlory ?: 0}",
                LogStyle.SUCCESS_GREEN
            ),
            ConsoleLogLine(nextId(), "└───────────────────────────────────────────┘", LogStyle.BOX_BORDER),
            ConsoleLogLine(nextId(), "Commands: ping | stats | teams | clan <id> | create <1-4> | add <uid> <pw> | pauseall | help", LogStyle.MUTED)
        )
    }

    fun buildDiagnostics(
        connectionState: ServerConnectionState,
        messageIdCount: Int,
        deviceCount: Int
    ): List<DiagnosticItem> {
        val serverDetail = when (connectionState) {
            is ServerConnectionState.Connected ->
                "Connected to ${connectionState.endpoint} (${connectionState.appName} ${connectionState.version}, ${connectionState.latencyMs}ms)."
            is ServerConnectionState.Unreachable ->
                "Unreachable at ${connectionState.endpoint}: ${connectionState.reason}."
            ServerConnectionState.Checking -> "Probing /api/ping via OkHttp..."
            ServerConnectionState.NotConfigured -> "Backend URL not configured."
        }
        return listOf(
            DiagnosticItem(
                title = "35 Python AIOHTTP REST Endpoints (main.py)",
                status = "IMPLEMENTED (OkHttp + Cookies)",
                detail = "All 35 routes from create_web_app() implemented: /api/ping, /api/stats, /api/state, /api/progress, /api/logs/clear, /api/create_team, /api/account/*, /api/teams, /api/team/delete, /api/clan/info, /api/auth/*, /api/user/*, /api/notices, and /api/admin/*. $serverDetail",
                isSupportedNatively = true
            ),
            DiagnosticItem(
                title = "CRITICAL: main.py Entrypoint Missing HTTP Server Start",
                status = "BACKEND HOST ACTION NEEDED",
                detail = "In the uploaded main.py, create_web_app() defines WEB_PORT=20000, but async def main() only runs _mini_terminal_wizard() and never starts aiohttp.web.AppRunner/TCPSite. Launch the server with web.run_app(main.create_web_app(), host='0.0.0.0', port=20000).",
                isSupportedNatively = false
            ),
            DiagnosticItem(
                title = "HTML Web Routes (/, /login, /dashboard, /admin-panel)",
                status = "NOT USED (NATIVE COMPOSE UI)",
                detail = "main.py serves templates/*.html for browser views, which were not uploaded. The Android app replaces those HTML pages with native Jetpack Compose screens calling the /api/* JSON endpoints directly.",
                isSupportedNatively = true
            ),
            DiagnosticItem(
                title = "Python Engine Execution (br_engine.py & guest_generator.py)",
                status = "RUNS ON PYTHON HOST ONLY",
                detail = "Android APK does not bundle CPython/pip packages (aiohttp, httpx, requests, pycryptodome, protobuf, google-play-scraper, protobuf-decoder). Run Python 3.10+ on PC/VPS/Termux and point Android to its IP:20000.",
                isSupportedNatively = false
            ),
            DiagnosticItem(
                title = "Interactive Stdin Terminal Wizard (_mini_terminal_wizard)",
                status = "REPLACED BY REST ENDPOINTS",
                detail = "main.py's stdin input() prompts are not exposed over HTTP/WebSocket. Instead, this Android app drives the backend through /api/create_team, /api/account/add, /api/user/start_guild, and /api/account/pause_all.",
                isSupportedNatively = false
            ),
            DiagnosticItem(
                title = "Bundled Read-Only Protocol & Asset Tools",
                status = "NATIVE KOTLIN UTILITIES",
                detail = "CRC-7 (0x09), TEA-CBC + OICQ, Protobuf wire codec (*_pb2.py), $messageIdCount RUDP message IDs (message_ids.py), and $deviceCount read-only device profiles (devices.json + local Android Build) are available natively.",
                isSupportedNatively = true
            )
        )
    }
}
