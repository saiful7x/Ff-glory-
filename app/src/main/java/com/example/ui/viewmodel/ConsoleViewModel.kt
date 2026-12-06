package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PersistedConfig
import com.example.data.local.ProjectAssetsRepository
import com.example.data.local.SaifulPreferencesRepository
import com.example.data.remote.ServerBridgeClient
import com.example.data.remote.ServerProbeResult
import com.example.domain.model.AdminCouponItem
import com.example.domain.model.AdminHistoryRow
import com.example.domain.model.AdminStatsSnapshot
import com.example.domain.model.AdminUserItem
import com.example.domain.model.AuthGuildHistoryItem
import com.example.domain.model.AuthSessionState
import com.example.domain.model.BridgeStatsSnapshot
import com.example.domain.model.ClanSnapshot
import com.example.domain.model.ConsoleLogLine
import com.example.domain.model.DeviceProfile
import com.example.domain.model.DiagnosticItem
import com.example.domain.model.EngineStatus
import com.example.domain.model.GlorySnapshot
import com.example.domain.model.LiveTeamGroup
import com.example.domain.model.LogStyle
import com.example.domain.model.NoticeItem
import com.example.domain.model.ProtobufSchemaSummary
import com.example.domain.model.Region
import com.example.domain.model.RudPMessageEntry
import com.example.domain.model.ServerConnectionState
import com.example.domain.model.SetupStage
import com.example.domain.model.SquadBotCredential
import com.example.domain.protocol.ProtocolCodec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

data class ConsoleUiState(
    val showSplash: Boolean = true,
    val initProgress: Int = 0,
    val initStepLabel: String = "Preparing OkHttp Session Client...",
    val initStepCount: String = "(1/4)",
    val engineStatus: EngineStatus = EngineStatus.IDLE,
    val setupStage: SetupStage = SetupStage.IDLE,
    val elapsedSeconds: Int = 0,
    val selectedRegion: Region = Region.BANGLADESH,
    val guildUid: String = "",
    val squadAccountCount: Int = 4,
    val serverUrl: String = PersistedConfig.DEFAULT_BACKEND_URL,
    val serverConnectionState: ServerConnectionState = ServerConnectionState.NotConfigured,
    val bridgeStats: BridgeStatsSnapshot? = null,
    val liveTeams: List<LiveTeamGroup> = emptyList(),
    val liveClanInfo: ClanSnapshot? = null,
    val notices: List<NoticeItem> = emptyList(),
    val authSession: AuthSessionState = AuthSessionState(),
    val userHistory: List<AuthGuildHistoryItem> = emptyList(),
    val squadCredentials: List<SquadBotCredential> = emptyList(),
    val adminLoggedIn: Boolean = false,
    val adminStats: AdminStatsSnapshot? = null,
    val adminCoupons: List<AdminCouponItem> = emptyList(),
    val adminUsers: List<AdminUserItem> = emptyList(),
    val adminNotices: List<NoticeItem> = emptyList(),
    val adminHistory: List<AdminHistoryRow> = emptyList(),
    val deviceProfiles: List<DeviceProfile> = emptyList(),
    val archiveGlorySnapshot: GlorySnapshot = GlorySnapshot(0, "N/A"),
    val archiveClanSnapshots: List<ClanSnapshot> = emptyList(),
    val messageIdEntries: List<RudPMessageEntry> = emptyList(),
    val protobufSchemas: List<ProtobufSchemaSummary> = ProtocolCodec.bundledSchemas,
    val logs: List<ConsoleLogLine> = emptyList(),
    val commandInput: String = "",
    val showBackendSetupSheet: Boolean = false,
    val showModulesSheet: Boolean = false,
    val modulesInitialTab: Int = 0,
    val isBusy: Boolean = false
) {
    val formattedTimer: String
        get() {
            val mins = elapsedSeconds / 60
            val secs = elapsedSeconds % 60
            return String.format(Locale.US, "%02d:%02d", mins, secs)
        }
}

class ConsoleViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = SaifulPreferencesRepository(application.applicationContext)
    private val assetsRepo = ProjectAssetsRepository(application.applicationContext)
    private val bridge = ServerBridgeClient()
    private val lineIdGenerator = AtomicLong(1L)

    private val _uiState = MutableStateFlow(ConsoleUiState())
    val uiState: StateFlow<ConsoleUiState> = _uiState.asStateFlow()

    private var pollingJob: Job? = null

    init {
        observeConfig()
        initializeApp()
    }

    private fun observeConfig() {
        viewModelScope.launch {
            preferences.configFlow.collect { cfg ->
                _uiState.update {
                    it.copy(
                        selectedRegion = cfg.selectedRegion,
                        guildUid = cfg.guildUid,
                        serverUrl = cfg.serverUrl,
                        squadAccountCount = cfg.squadAccountCount
                    )
                }
            }
        }
    }

    private fun initializeApp() {
        viewModelScope.launch {
            val steps = listOf(
                "Initializing OkHttp CookieJar Client" to 25,
                "Mapping 35 AIOHTTP REST Endpoints" to 52,
                "Indexing 1,883 RUDP Message IDs" to 78,
                "Loading Protocol Codec & Archive" to 100
            )
            val snapshot = preferences.getSnapshot()
            var devices: List<DeviceProfile> = emptyList()
            var glory = GlorySnapshot(0, "N/A")
            var clans: List<ClanSnapshot> = emptyList()
            var msgIds: List<RudPMessageEntry> = emptyList()

            withContext(Dispatchers.IO) {
                devices = assetsRepo.loadDeviceProfiles()
                glory = assetsRepo.loadGlorySnapshot()
                clans = assetsRepo.loadClanHistorySnapshots()
                msgIds = assetsRepo.loadMessageIds()
            }

            for ((idx, pair) in steps.withIndex()) {
                _uiState.update {
                    it.copy(
                        initStepLabel = pair.first,
                        initStepCount = "(${idx + 1}/${steps.size})",
                        initProgress = pair.second
                    )
                }
                delay(200L)
            }

            _uiState.update {
                it.copy(
                    showSplash = false,
                    deviceProfiles = devices,
                    archiveGlorySnapshot = glory,
                    archiveClanSnapshots = clans,
                    messageIdEntries = msgIds,
                    logs = listOf(
                        newLog("SAIFUL GLORY PRO Client Ready (No Demo/Fake Simulation).", LogStyle.INFO_CYAN, true),
                        newLog("Backend Target: ${snapshot.serverUrl} — probing GET /api/ping...", LogStyle.MUTED)
                    )
                )
            }

            connectToBackend(snapshot.serverUrl, startPollingIfUp = true)
        }
    }

    fun onCommandInputChange(value: String) = _uiState.update { it.copy(commandInput = value) }
    fun setBackendSetupSheetVisible(visible: Boolean) = _uiState.update { it.copy(showBackendSetupSheet = visible) }
    fun openModulesSheet(tabIndex: Int = 0) = _uiState.update {
        it.copy(showModulesSheet = true, modulesInitialTab = tabIndex.coerceIn(0, 4))
    }
    fun closeModulesSheet() = _uiState.update { it.copy(showModulesSheet = false) }

    fun connectToBackend(rawUrl: String, startPollingIfUp: Boolean = true) {
        viewModelScope.launch {
            if (rawUrl.isBlank()) {
                _uiState.update {
                    it.copy(serverConnectionState = ServerConnectionState.NotConfigured, engineStatus = EngineStatus.IDLE)
                }
                appendLog("[OFFLINE] Backend URL is blank. Enter e.g. http://10.0.2.2:20000.", LogStyle.ERROR_ROSE, true)
                return@launch
            }
            preferences.saveServerUrl(rawUrl)
            _uiState.update { it.copy(serverConnectionState = ServerConnectionState.Checking) }

            when (val res = bridge.ping(rawUrl)) {
                is ServerProbeResult.Success -> {
                    _uiState.update {
                        it.copy(
                            serverConnectionState = ServerConnectionState.Connected(
                                statusCode = res.statusCode,
                                latencyMs = res.latencyMs,
                                endpoint = res.normalizedUrl,
                                appName = res.appName,
                                version = res.version
                            ),
                            engineStatus = EngineStatus.RUNNING
                        )
                    }
                    appendLog(
                        "[ONLINE] ${res.normalizedUrl}/api/ping -> HTTP ${res.statusCode} (${res.latencyMs}ms) | ${res.appName} ${res.version}",
                        LogStyle.SUCCESS_GREEN,
                        true
                    )
                    refreshBackendData(quiet = false)
                    if (startPollingIfUp) startLivePolling()
                }
                is ServerProbeResult.Failure -> {
                    stopLivePolling()
                    _uiState.update {
                        it.copy(
                            serverConnectionState = ServerConnectionState.Unreachable(res.normalizedUrl, res.errorMessage),
                            engineStatus = EngineStatus.IDLE,
                            bridgeStats = null,
                            liveTeams = emptyList()
                        )
                    }
                    appendLog(
                        "[OFFLINE] ${res.normalizedUrl}/api/ping unreachable: ${res.errorMessage}",
                        LogStyle.ERROR_ROSE,
                        true
                    )
                }
            }
        }
    }

    fun startEngine() {
        val state = _uiState.value
        if (state.serverConnectionState !is ServerConnectionState.Connected) {
            appendLog("[*] Probing Python backend before starting...", LogStyle.INFO_CYAN, true)
            connectToBackend(state.serverUrl, startPollingIfUp = true)
            return
        }
        _uiState.update { it.copy(engineStatus = EngineStatus.RUNNING, setupStage = SetupStage.AWAITING_REGION) }
        startLivePolling()
        appendLogs(ConsoleFormatters.regionPromptBox { lineIdGenerator.getAndIncrement() })
    }

    fun stopEngine() {
        val state = _uiState.value
        stopLivePolling()
        if (state.serverConnectionState !is ServerConnectionState.Connected) {
            _uiState.update { it.copy(engineStatus = EngineStatus.STOPPED, setupStage = SetupStage.IDLE) }
            appendLog("[!] Backend is offline. Polling stopped.", LogStyle.WARNING_AMBER, true)
            return
        }
        viewModelScope.launch {
            bridge.pauseAllAccounts(state.serverUrl)
                .onSuccess { paused ->
                    _uiState.update { it.copy(engineStatus = EngineStatus.STOPPED, setupStage = SetupStage.IDLE) }
                    appendLog("[STOP] POST /api/account/pause_all -> all_paused=$paused", LogStyle.ERROR_ROSE, true)
                    refreshBackendData(quiet = true)
                }
                .onFailure { err ->
                    appendLog("[ERR] /api/account/pause_all failed: ${err.message}", LogStyle.ERROR_ROSE, true)
                }
        }
    }

    fun restartEngine() {
        val url = _uiState.value.serverUrl
        appendLog("[*] Re-syncing Python backend at $url...", LogStyle.WARNING_AMBER, true)
        connectToBackend(url, startPollingIfUp = true)
    }

    fun clearConsole() {
        val state = _uiState.value
        _uiState.update { it.copy(logs = listOf(newLog("Local terminal view cleared.", LogStyle.MUTED))) }
        if (state.serverConnectionState is ServerConnectionState.Connected) {
            viewModelScope.launch {
                bridge.clearServerLogs(state.serverUrl)
                    .onSuccess { appendLog("[OK] POST /api/logs/clear succeeded on server.", LogStyle.SUCCESS_GREEN) }
                    .onFailure { appendLog("[ERR] /api/logs/clear: ${it.message}", LogStyle.ERROR_ROSE) }
            }
        }
    }

    fun selectRegion(region: Region) {
        viewModelScope.launch {
            preferences.saveRegion(region)
            appendLog("[OK] Target Region: ${region.displayName}", LogStyle.SUCCESS_GREEN, true)
            if (_uiState.value.setupStage == SetupStage.AWAITING_REGION) {
                _uiState.update { it.copy(setupStage = SetupStage.AWAITING_GUILD_UID) }
                appendLogs(ConsoleFormatters.guildPromptBox { lineIdGenerator.getAndIncrement() })
            }
        }
    }

    fun setSquadAccountCount(count: Int) {
        val safe = count.coerceIn(1, 4)
        viewModelScope.launch {
            preferences.saveSquadAccountCount(safe)
            appendLog("[*] Team bot count set to $safe (main.py max 4 per squad).", LogStyle.INFO_CYAN)
        }
    }

    fun setGuildUid(rawUid: String) {
        val cleaned = rawUid.trim()
        if (cleaned.isEmpty() || !cleaned.all { it.isDigit() } || cleaned.length !in 5..12) {
            appendLog("[ERR] Guild UID must be 5–12 digits.", LogStyle.ERROR_ROSE, true)
            return
        }
        viewModelScope.launch {
            preferences.saveGuildUid(cleaned)
            appendLog("[OK] Guild UID set: $cleaned", LogStyle.SUCCESS_GREEN, true)
            if (_uiState.value.setupStage == SetupStage.AWAITING_GUILD_UID) {
                _uiState.update { it.copy(setupStage = SetupStage.ACTIVE_SESSION) }
                createTeamOnBackend(_uiState.value.squadAccountCount)
            }
        }
    }

    fun createTeamOnBackend(count: Int = _uiState.value.squadAccountCount) {
        val state = _uiState.value
        if (!requireConnected("POST /api/create_team")) return
        val guild = state.guildUid.ifBlank { "3101807266" }
        val safeCount = count.coerceIn(1, 4)
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            bridge.createTeam(state.serverUrl, state.selectedRegion.code, guild, safeCount)
                .onSuccess { msg ->
                    appendLog("[OK] /api/create_team -> $msg", LogStyle.SUCCESS_GREEN, true)
                    refreshBackendData(quiet = true)
                }
                .onFailure { err ->
                    appendLog("[ERR] /api/create_team: ${err.message}", LogStyle.ERROR_ROSE, true)
                }
            _uiState.update { it.copy(isBusy = false) }
        }
    }

    fun addExistingAccountOnBackend(uid: String, password: String) {
        if (!requireConnected("POST /api/account/add")) return
        val cleanUid = uid.trim()
        val cleanPw = password.trim()
        if (cleanUid.isEmpty() || cleanPw.isEmpty()) {
            appendLog("[ERR] UID and Password are required for /api/account/add.", LogStyle.ERROR_ROSE)
            return
        }
        viewModelScope.launch {
            bridge.addAccount(_uiState.value.serverUrl, cleanUid, cleanPw)
                .onSuccess {
                    appendLog("[OK] POST /api/account/add queued UID $cleanUid.", LogStyle.SUCCESS_GREEN, true)
                    refreshBackendData(quiet = true)
                }
                .onFailure { appendLog("[ERR] /api/account/add: ${it.message}", LogStyle.ERROR_ROSE, true) }
        }
    }

    fun pauseAccountOnBackend(uid: String) {
        if (!requireConnected("POST /api/account/pause")) return
        viewModelScope.launch {
            bridge.pauseAccount(_uiState.value.serverUrl, uid)
                .onSuccess { paused ->
                    appendLog("[OK] Account $uid is_paused=$paused", LogStyle.INFO_CYAN)
                    refreshBackendData(quiet = true)
                }
                .onFailure { appendLog("[ERR] /api/account/pause: ${it.message}", LogStyle.ERROR_ROSE) }
        }
    }

    fun refreshAccountOnBackend(uid: String) {
        if (!requireConnected("POST /api/account/refresh")) return
        viewModelScope.launch {
            bridge.refreshAccount(_uiState.value.serverUrl, uid)
                .onSuccess { appendLog("[OK] Profile refresh queued for $uid.", LogStyle.INFO_CYAN) }
                .onFailure { appendLog("[ERR] /api/account/refresh: ${it.message}", LogStyle.ERROR_ROSE) }
        }
    }

    fun restartAccountOnBackend(uid: String) {
        if (!requireConnected("POST /api/account/restart")) return
        viewModelScope.launch {
            bridge.restartAccount(_uiState.value.serverUrl, uid)
                .onSuccess { msg ->
                    appendLog("[OK] $msg", LogStyle.SUCCESS_GREEN)
                    refreshBackendData(quiet = true)
                }
                .onFailure { appendLog("[ERR] /api/account/restart: ${it.message}", LogStyle.ERROR_ROSE) }
        }
    }

    fun deleteAccountOnBackend(uid: String, authUid: String = "") {
        if (!requireConnected("POST /api/account/delete")) return
        viewModelScope.launch {
            bridge.deleteAccount(_uiState.value.serverUrl, uid, authUid)
                .onSuccess {
                    appendLog("[OK] Deleted account $uid from backend.", LogStyle.WARNING_AMBER)
                    refreshBackendData(quiet = true)
                }
                .onFailure { appendLog("[ERR] /api/account/delete: ${it.message}", LogStyle.ERROR_ROSE) }
        }
    }

    fun deleteTeamOnBackend(groupOrClanId: String) {
        if (!requireConnected("POST /api/team/delete")) return
        viewModelScope.launch {
            bridge.deleteTeam(_uiState.value.serverUrl, groupOrClanId)
                .onSuccess {
                    appendLog("[OK] Deleted team $groupOrClanId.", LogStyle.WARNING_AMBER)
                    refreshBackendData(quiet = true)
                }
                .onFailure { appendLog("[ERR] /api/team/delete: ${it.message}", LogStyle.ERROR_ROSE) }
        }
    }

    fun fetchLiveClanInfo(clanId: String, region: String = _uiState.value.selectedRegion.code) {
        if (!requireConnected("GET /api/clan/info")) return
        val clean = clanId.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            bridge.fetchClanInfo(_uiState.value.serverUrl, clean, region)
                .onSuccess { clan ->
                    _uiState.update { it.copy(liveClanInfo = clan, isBusy = false) }
                    appendLog("[CLAN] ${clan.clanName} (${clan.clanId}) | Glory=${clan.totalGlory} | Members=${clan.memberCount}/${clan.capacity}", LogStyle.SUCCESS_GREEN, true)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isBusy = false) }
                    appendLog("[ERR] /api/clan/info: ${err.message}", LogStyle.ERROR_ROSE, true)
                }
        }
    }

    // Auth & User Credit APIs
    fun authRegister(username: String, password: String) {
        if (!requireConnected("POST /api/auth/register")) return
        viewModelScope.launch {
            bridge.authRegister(_uiState.value.serverUrl, username, password)
                .onSuccess { appendLog("[AUTH] Registered user '$username'. Now sign in.", LogStyle.SUCCESS_GREEN, true) }
                .onFailure { appendLog("[AUTH ERR] ${it.message}", LogStyle.ERROR_ROSE, true) }
        }
    }

    fun authLogin(username: String, password: String) {
        if (!requireConnected("POST /api/auth/login")) return
        viewModelScope.launch {
            bridge.authLogin(_uiState.value.serverUrl, username, password)
                .onSuccess {
                    appendLog("[AUTH] Logged in as '$username' (session cookie saved).", LogStyle.SUCCESS_GREEN, true)
                    refreshAuthMe()
                    loadUserHistory()
                }
                .onFailure { appendLog("[AUTH ERR] ${it.message}", LogStyle.ERROR_ROSE, true) }
        }
    }

    fun authLogout() {
        val url = _uiState.value.serverUrl
        viewModelScope.launch {
            bridge.authLogout(url)
            _uiState.update { it.copy(authSession = AuthSessionState(), userHistory = emptyList(), squadCredentials = emptyList()) }
            appendLog("[AUTH] Logged out.", LogStyle.MUTED)
        }
    }

    fun refreshAuthMe() {
        if (_uiState.value.serverConnectionState !is ServerConnectionState.Connected) return
        viewModelScope.launch {
            bridge.authMe(_uiState.value.serverUrl)
                .onSuccess { me -> _uiState.update { it.copy(authSession = me) } }
        }
    }

    fun redeemCoupon(code: String) {
        if (!requireConnected("POST /api/user/redeem")) return
        viewModelScope.launch {
            bridge.userRedeemCoupon(_uiState.value.serverUrl, code)
                .onSuccess { (added, balance) ->
                    appendLog("[OK] Redeemed +$added credits. Balance=$balance.", LogStyle.SUCCESS_GREEN, true)
                    refreshAuthMe()
                }
                .onFailure { appendLog("[ERR] /api/user/redeem: ${it.message}", LogStyle.ERROR_ROSE) }
        }
    }

    fun startGuildWithCredits(clanId: String, count: Int, region: String) {
        if (!requireConnected("POST /api/user/start_guild")) return
        viewModelScope.launch {
            bridge.userStartGuild(_uiState.value.serverUrl, clanId, count, region)
                .onSuccess { left ->
                    appendLog("[OK] Started guild $clanId ($count bots). Credits left=$left.", LogStyle.SUCCESS_GREEN, true)
                    refreshAuthMe()
                    refreshBackendData(quiet = true)
                }
                .onFailure { appendLog("[ERR] /api/user/start_guild: ${it.message}", LogStyle.ERROR_ROSE) }
        }
    }

    fun changePassword(oldPw: String, newPw: String) {
        if (!requireConnected("POST /api/user/change_password")) return
        viewModelScope.launch {
            bridge.userChangePassword(_uiState.value.serverUrl, oldPw, newPw)
                .onSuccess { appendLog("[AUTH] Password updated.", LogStyle.SUCCESS_GREEN) }
                .onFailure { appendLog("[AUTH ERR] ${it.message}", LogStyle.ERROR_ROSE) }
        }
    }

    fun loadSquadInfo(clanId: String) {
        if (!requireConnected("GET /api/user/squad_info")) return
        viewModelScope.launch {
            bridge.userSquadInfo(_uiState.value.serverUrl, clanId)
                .onSuccess { list -> _uiState.update { it.copy(squadCredentials = list) } }
                .onFailure { appendLog("[ERR] /api/user/squad_info: ${it.message}", LogStyle.ERROR_ROSE) }
        }
    }

    fun loadUserHistory() {
        if (_uiState.value.serverConnectionState !is ServerConnectionState.Connected) return
        viewModelScope.launch {
            bridge.userHistory(_uiState.value.serverUrl)
                .onSuccess { rows -> _uiState.update { it.copy(userHistory = rows) } }
        }
    }

    // Admin APIs
    fun adminLogin(password: String) {
        if (!requireConnected("POST /api/admin/login")) return
        viewModelScope.launch {
            bridge.adminLogin(_uiState.value.serverUrl, password)
                .onSuccess {
                    _uiState.update { it.copy(adminLoggedIn = true) }
                    appendLog("[ADMIN] Admin session authenticated.", LogStyle.SUCCESS_GREEN, true)
                    refreshAdminPanel()
                }
                .onFailure { appendLog("[ADMIN ERR] ${it.message}", LogStyle.ERROR_ROSE, true) }
        }
    }

    fun refreshAdminPanel() {
        val url = _uiState.value.serverUrl
        if (_uiState.value.serverConnectionState !is ServerConnectionState.Connected) return
        viewModelScope.launch {
            bridge.adminStats(url).onSuccess { s -> _uiState.update { it.copy(adminStats = s, adminLoggedIn = true) } }
            bridge.adminCoupons(url).onSuccess { c -> _uiState.update { it.copy(adminCoupons = c) } }
            bridge.adminUsers(url).onSuccess { u -> _uiState.update { it.copy(adminUsers = u) } }
            bridge.adminNotices(url).onSuccess { n -> _uiState.update { it.copy(adminNotices = n) } }
            bridge.adminHistory(url).onSuccess { h -> _uiState.update { it.copy(adminHistory = h) } }
        }
    }

    fun adminCreateCoupon(credits: Int) {
        if (!requireConnected("POST /api/admin/coupon/create")) return
        viewModelScope.launch {
            bridge.adminCreateCoupon(_uiState.value.serverUrl, credits)
                .onSuccess { code ->
                    appendLog("[ADMIN] Created coupon: $code ($credits credits)", LogStyle.SUCCESS_GREEN, true)
                    refreshAdminPanel()
                }
                .onFailure { appendLog("[ADMIN ERR] ${it.message}", LogStyle.ERROR_ROSE) }
        }
    }

    fun adminAddCredits(username: String, amount: Int) {
        if (!requireConnected("POST /api/admin/credits/add")) return
        viewModelScope.launch {
            bridge.adminAddCredits(_uiState.value.serverUrl, username, amount)
                .onSuccess { bal ->
                    appendLog("[ADMIN] $username balance -> $bal", LogStyle.SUCCESS_GREEN)
                    refreshAdminPanel()
                }
                .onFailure { appendLog("[ADMIN ERR] ${it.message}", LogStyle.ERROR_ROSE) }
        }
    }

    fun adminCreateNotice(title: String, msg: String) {
        if (!requireConnected("POST /api/admin/notice/create")) return
        viewModelScope.launch {
            bridge.adminCreateNotice(_uiState.value.serverUrl, title, msg)
                .onSuccess {
                    appendLog("[ADMIN] Notice published.", LogStyle.SUCCESS_GREEN)
                    refreshAdminPanel()
                    refreshBackendData(quiet = true)
                }
                .onFailure { appendLog("[ADMIN ERR] ${it.message}", LogStyle.ERROR_ROSE) }
        }
    }

    fun adminDismissNotice(id: String) {
        if (!requireConnected("POST /api/admin/notice/dismiss")) return
        viewModelScope.launch {
            bridge.adminDismissNotice(_uiState.value.serverUrl, id)
                .onSuccess {
                    refreshAdminPanel()
                    refreshBackendData(quiet = true)
                }
                .onFailure { appendLog("[ADMIN ERR] ${it.message}", LogStyle.ERROR_ROSE) }
        }
    }

    fun refreshBackendData(quiet: Boolean = false) {
        val url = _uiState.value.serverUrl
        viewModelScope.launch {
            bridge.fetchStats(url)
                .onSuccess { stats ->
                    _uiState.update { cur ->
                        cur.copy(
                            bridgeStats = stats,
                            elapsedSeconds = stats.uptimeSec,
                            liveClanInfo = stats.clans.firstOrNull() ?: cur.liveClanInfo
                        )
                    }
                    if (!quiet) {
                        appendLog(
                            "[STATS] Online=${stats.totalOnline}/${stats.totalAccounts} | Matches=${stats.totalMatches} | Glory=${stats.totalGlory} | EXP/hr=${stats.expPerHour}",
                            LogStyle.INFO_CYAN,
                            true
                        )
                    }
                }
                .onFailure { err ->
                    if (!quiet) appendLog("[ERR] /api/stats: ${err.message}", LogStyle.ERROR_ROSE)
                }

            bridge.fetchTeams(url).onSuccess { teams -> _uiState.update { it.copy(liveTeams = teams) } }
            bridge.fetchNotices(url).onSuccess { notices -> _uiState.update { it.copy(notices = notices) } }
            bridge.fetchProgress(url).onSuccess { prog ->
                _uiState.update { cur ->
                    val stats = cur.bridgeStats ?: return@update cur
                    cur.copy(bridgeStats = stats.copy(creating = prog.creating, progressState = prog))
                }
            }
        }
    }

    fun submitCommand() {
        val raw = _uiState.value.commandInput.trim()
        if (raw.isEmpty()) return
        _uiState.update { it.copy(commandInput = "") }
        processCommand(raw)
    }

    private fun processCommand(input: String) {
        val lower = input.lowercase(Locale.US)
        val state = _uiState.value
        appendLog("> $input", LogStyle.PROMPT_BLUE)

        when {
            lower == "help" || lower == "?" -> appendHelpCommands()
            lower == "clear" || lower == "cls" -> clearConsole()
            lower == "ping" -> connectToBackend(state.serverUrl, startPollingIfUp = true)
            lower == "stats" -> refreshBackendData(quiet = false)
            lower == "teams" -> {
                if (state.liveTeams.isEmpty()) appendLog("[*] No teams loaded from /api/teams.", LogStyle.MUTED)
                else state.liveTeams.forEach { t ->
                    appendLog("  Team ${t.groupId} (${t.clanName}) | Alive ${t.aliveBots}/${t.bots.size} | Matches ${t.matchesPlayed} | Glory ${t.groupGlory}", LogStyle.INFO_CYAN)
                }
            }
            lower == "status" -> appendLogs(
                ConsoleFormatters.sessionSummaryBox(
                    nextId = { lineIdGenerator.getAndIncrement() },
                    connectionState = state.serverConnectionState,
                    region = state.selectedRegion,
                    guildUid = state.guildUid,
                    stats = state.bridgeStats
                )
            )
            lower == "start" -> startEngine()
            lower == "stop" || lower == "pauseall" -> stopEngine()
            lower == "restart" -> restartEngine()
            lower == "region bd" -> selectRegion(Region.BANGLADESH)
            lower == "region ind" -> selectRegion(Region.INDIA)
            lower.startsWith("clan ") -> fetchLiveClanInfo(lower.removePrefix("clan ").trim())
            lower.startsWith("create ") -> {
                val n = lower.removePrefix("create ").trim().toIntOrNull() ?: 4
                createTeamOnBackend(n)
            }
            lower.startsWith("add ") -> {
                val parts = input.split(" ").filter { it.isNotBlank() }
                if (parts.size >= 3) addExistingAccountOnBackend(parts[1], parts[2])
                else appendLog("[ERR] Usage: add <uid> <password>", LogStyle.ERROR_ROSE)
            }
            lower.startsWith("pause ") -> pauseAccountOnBackend(input.substring(6).trim())
            lower.startsWith("restart ") -> restartAccountOnBackend(input.substring(8).trim())
            lower.startsWith("delete ") -> deleteAccountOnBackend(input.substring(7).trim())
            lower.startsWith("delteam ") -> deleteTeamOnBackend(input.substring(8).trim())
            lower.startsWith("msg ") -> lookupMessageIds(lower.removePrefix("msg ").trim())
            lower.startsWith("crc7 ") -> computeCrc7Hex(lower.removePrefix("crc7 ").trim())
            state.setupStage == SetupStage.AWAITING_REGION -> {
                when (lower) {
                    "1", "bd" -> selectRegion(Region.BANGLADESH)
                    "2", "ind" -> selectRegion(Region.INDIA)
                    else -> appendLog("[ERR] Enter 1 (BD) or 2 (IND).", LogStyle.ERROR_ROSE)
                }
            }
            state.setupStage == SetupStage.AWAITING_GUILD_UID -> setGuildUid(input)
            else -> appendLog("[?] Unknown command '$input'. Type 'help' for real backend commands.", LogStyle.MUTED)
        }
    }

    private fun lookupMessageIds(query: String) {
        val entries = _uiState.value.messageIdEntries
        val idNum = query.toIntOrNull()
        val matches = if (idNum != null) entries.filter { it.id == idNum }
        else entries.filter { it.name.contains(query, ignoreCase = true) }.take(8)
        if (matches.isEmpty()) appendLog("[*] No RUDP ID match for '$query'.", LogStyle.MUTED)
        else matches.forEach { appendLog("  RUDP #${it.id} -> ${it.name}", LogStyle.SUCCESS_GREEN) }
    }

    private fun computeCrc7Hex(hexStr: String) {
        val clean = hexStr.replace(" ", "")
        if (clean.isEmpty() || clean.length % 2 != 0 || !clean.all { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' }) {
            appendLog("[ERR] Usage: crc7 <even hex>, e.g. crc7 010203", LogStyle.ERROR_ROSE)
            return
        }
        val bytes = clean.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        val crc = ProtocolCodec.crc7(bytes)
        appendLog("[CRC7] 0x$clean -> 0x%02X ($crc)".format(crc), LogStyle.SUCCESS_GREEN, true)
    }

    private fun appendHelpCommands() {
        appendLogs(
            listOf(
                newLog("[*] Saiful Glory Pro Backend Commands:", LogStyle.INFO_CYAN, true),
                newLog("  ping | stats | teams | status  — Query live Python server", LogStyle.PLAIN),
                newLog("  create <1-4> | clan <uid>      — POST /api/create_team & /api/clan/info", LogStyle.PLAIN),
                newLog("  add <uid> <pw> | delete <uid>  — POST /api/account/add & delete", LogStyle.PLAIN),
                newLog("  pause <uid> | pauseall         — POST /api/account/pause & pause_all", LogStyle.PLAIN),
                newLog("  restart <uid> | delteam <id>   — POST /api/account/restart & /api/team/delete", LogStyle.PLAIN),
                newLog("  msg <id|name> | crc7 <hex>     — Local RUDP ID & CRC-7 lookup", LogStyle.PLAIN)
            )
        )
    }

    fun exportConsoleText(): String {
        val liveServerLines = _uiState.value.bridgeStats?.logs.orEmpty().map { "[${it.timeLabel}] ${it.message}" }
        val clientLines = _uiState.value.logs.map { it.text }
        return (clientLines + liveServerLines).joinToString("\n")
    }

    fun getCompatibilityDiagnostics(): List<DiagnosticItem> {
        val s = _uiState.value
        return ConsoleFormatters.buildDiagnostics(
            connectionState = s.serverConnectionState,
            messageIdCount = s.messageIdEntries.size,
            deviceCount = s.deviceProfiles.size
        )
    }

    private fun requireConnected(endpointLabel: String): Boolean {
        if (_uiState.value.serverConnectionState is ServerConnectionState.Connected) return true
        appendLog(
            "[OFFLINE] Cannot call $endpointLabel — Python backend is not connected.",
            LogStyle.ERROR_ROSE,
            true
        )
        return false
    }

    private fun startLivePolling() {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            while (isActive) {
                delay(2500L)
                if (_uiState.value.serverConnectionState is ServerConnectionState.Connected) {
                    refreshBackendData(quiet = true)
                }
            }
        }
    }

    private fun stopLivePolling() {
        pollingJob?.cancel()
        pollingJob = null
    }

    private fun appendLog(text: String, style: LogStyle, showAccentBar: Boolean = false) {
        appendLogs(listOf(newLog(text, style, showAccentBar)))
    }

    private fun appendLogs(newLines: List<ConsoleLogLine>) {
        _uiState.update { it.copy(logs = (it.logs + newLines).takeLast(250)) }
    }

    private fun newLog(text: String, style: LogStyle, showAccentBar: Boolean = false): ConsoleLogLine =
        ConsoleLogLine(lineIdGenerator.getAndIncrement(), text, style, showAccentBar)

    override fun onCleared() {
        super.onCleared()
        pollingJob?.cancel()
    }
}
