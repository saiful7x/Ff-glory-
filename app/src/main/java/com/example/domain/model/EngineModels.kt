package com.example.domain.model

enum class Region(
    val displayName: String,
    val code: String,
    val cliChoice: String,
    val languageCode: String
) {
    BANGLADESH("Bangladesh (BD)", "BD", "1", "bn"),
    INDIA("India (IND)", "IND", "2", "hi");

    companion object {
        fun fromCode(code: String?): Region? = entries.find { it.code.equals(code, ignoreCase = true) }
    }
}

enum class EngineStatus {
    INITIALIZING,
    IDLE,
    RUNNING,
    STOPPED
}

enum class SetupStage {
    IDLE,
    AWAITING_REGION,
    AWAITING_BOT_COUNT,
    AWAITING_REJOIN,
    AWAITING_GUILD_UID,
    CREATING_BOTS,
    ACTIVE_SESSION
}

sealed class ServerConnectionState {
    data object NotConfigured : ServerConnectionState()
    data object Checking : ServerConnectionState()
    data class Connected(
        val statusCode: Int,
        val latencyMs: Long,
        val endpoint: String,
        val appName: String,
        val version: String
    ) : ServerConnectionState()
    data class Unreachable(
        val endpoint: String,
        val reason: String
    ) : ServerConnectionState()
}

sealed class FirebaseSyncState {
    data object Idle : FirebaseSyncState()
    data object Syncing : FirebaseSyncState()
    data class Connected(val databaseUrl: String, val note: String) : FirebaseSyncState()
    data class Error(val reason: String) : FirebaseSyncState()
}

data class LiveBotAccount(
    val uid: String,
    val authUid: String,
    val nickname: String,
    val region: String,
    val status: String,
    val isPaused: Boolean,
    val activeMatches: Int,
    val matchesPlayed: Int,
    val level: Int,
    val exp: Int,
    val gainedExp: Int,
    val clanId: String,
    val groupId: String,
    val lastMatchTime: String,
    val clanGlory: Int = 0,
    val gainedGlory: Int = 0
)

data class LiveTeamGroup(
    val groupId: String,
    val clanId: String,
    val clanName: String,
    val region: String,
    val aliveBots: Int,
    val activeMatches: Int,
    val matchesPlayed: Int,
    val totalGainedExp: Int,
    val groupGlory: Int,
    val groupGloryGained: Int,
    val uptimeSeconds: Int,
    val bots: List<LiveBotAccount>
)

data class BridgeProgressState(
    val creating: Boolean = false,
    val stageText: String = "Idle",
    val step: Int = 0,
    val done: Int = 0,
    val total: Int = 0,
    val region: String = "BD",
    val clanId: String = "",
    val progressLines: List<String> = emptyList()
)

data class ServerLogEntry(
    val epochSec: Double,
    val timeLabel: String,
    val message: String,
    val level: String
)

data class BridgeStatsSnapshot(
    val totalAccounts: Int,
    val totalOnline: Int,
    val totalMatches: Int,
    val totalMatchesStarted: Int,
    val totalActiveMatches: Int,
    val totalExpGained: Int,
    val totalGlory: Int,
    val uptimeSec: Int,
    val expPerHour: Int,
    val matchesPerHour: Int,
    val maxConcurrentMatches: Int,
    val creating: Boolean,
    val progressState: BridgeProgressState,
    val accounts: List<LiveBotAccount>,
    val logs: List<ServerLogEntry>,
    val clans: List<ClanSnapshot>
)

data class AuthGuildHistoryItem(
    val guildId: String,
    val clanId: String,
    val count: Int,
    val region: String,
    val currentBots: Int,
    val atEpoch: Double
)

data class SquadBotCredential(
    val nickname: String,
    val accountId: String,
    val authUid: String,
    val password: String,
    val token: String,
    val level: Int,
    val region: String
)

data class AuthSessionState(
    val isLoggedIn: Boolean = false,
    val username: String = "",
    val isAdmin: Boolean = false,
    val credits: Int = 0,
    val guilds: List<AuthGuildHistoryItem> = emptyList()
)

data class NoticeItem(
    val id: String,
    val title: String,
    val message: String,
    val active: Boolean
)

data class AdminCouponItem(
    val code: String,
    val credits: Int,
    val usedBy: String?
)

data class AdminUserItem(
    val username: String,
    val credits: Int,
    val guildCount: Int
)

data class AdminHistoryRow(
    val username: String,
    val guildId: String,
    val count: Int,
    val region: String,
    val atEpoch: Double
)

data class AdminStatsSnapshot(
    val totalUsers: Int,
    val totalCredits: Int,
    val totalCoupons: Int,
    val totalCouponCredits: Int,
    val totalGlory: Int,
    val totalMatches: Int
)

data class DeviceProfile(
    val accountUid: String,
    val uniqueDeviceId: String,
    val brand: String,
    val model: String,
    val gpuRenderer: String,
    val systemSoftware: String,
    val screenWidth: Int,
    val screenHeight: Int,
    val screenDpi: String,
    val memoryMb: Int,
    val processorDetails: String,
    val clientIp: String,
    val isLiveHardware: Boolean = false
)

data class ClanHistoryPoint(
    val epochSec: Long,
    val timeLabel: String,
    val totalGlory: Int,
    val weeklyGlory: Int,
    val weeklyGained: Int,
    val totalGained: Int
)

data class ClanSnapshot(
    val clanId: String,
    val clanName: String,
    val captainUid: Long,
    val level: Int,
    val capacity: Int,
    val memberCount: Int,
    val slogan: String,
    val region: String,
    val honorPoints: Int,
    val totalGlory: Int,
    val weeklyGlory: Int,
    val initialTotalGlory: Int,
    val totalGained: Int,
    val nextRewardAt: Long,
    val history: List<ClanHistoryPoint>,
    val isLiveFromServer: Boolean = false
)

data class GlorySnapshot(
    val glory: Int,
    val updatedAt: String,
    val isLiveFromServer: Boolean = false
)

data class RudPMessageEntry(
    val id: Int,
    val name: String
)

data class ProtobufSchemaSummary(
    val fileName: String,
    val messages: List<String>,
    val purpose: String
)

enum class LogStyle {
    MUTED,
    INFO_CYAN,
    SUCCESS_GREEN,
    WARNING_AMBER,
    ERROR_ROSE,
    PROMPT_BLUE,
    BOX_BORDER,
    BOX_TITLE,
    BOX_OPTION_PRIMARY,
    BOX_OPTION_SECONDARY,
    PLAIN
}

data class ConsoleLogLine(
    val id: Long,
    val text: String,
    val style: LogStyle,
    val showAccentBar: Boolean = false
)

data class DiagnosticItem(
    val title: String,
    val status: String,
    val detail: String,
    val isSupportedNatively: Boolean
)
