package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PersistedConfig
import com.example.data.local.SaifulPreferencesRepository
import com.example.data.remote.FirebaseRealtimeClient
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
import com.example.domain.model.EngineStatus
import com.example.domain.model.FirebaseSyncState
import com.example.domain.model.LiveTeamGroup
import com.example.domain.model.LogStyle
import com.example.domain.model.NoticeItem
import com.example.domain.model.Region
import com.example.domain.model.ServerConnectionState
import com.example.domain.model.SetupStage
import com.example.domain.model.SquadBotCredential
import com.example.overlay.OverlaySnapshot
import com.example.overlay.OverlayStateBridge
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

data class ConsoleUiState(
    val showSplash: Boolean = true,
    val initProgress: Int = 0,
    val initStepLabel: String = "Connecting Engine & Firebase...",
    val initStepCount: String = "(1/3)",
    val engineStatus: EngineStatus = EngineStatus.IDLE,
    val setupStage: SetupStage = SetupStage.IDLE,
    val elapsedSeconds: Int = 0,
    val selectedRegion: Region = Region.BANGLADESH,
    val guildUid: String = "",
    val squadAccountCount: Int = 4,
    val rejoinEnabled: Boolean = true,
    val creationPercent: Int = 0,
    val creationDoneCount: Int = 0,
    val creationTotalCount: Int = 0,
    val creationStageText: String = "",
    val serverUrl: String = PersistedConfig.DEFAULT_BACKEND_URL,
    val serverConnectionState: ServerConnectionState = ServerConnectionState.NotConfigured,
    val firebaseSyncState: FirebaseSyncState = FirebaseSyncState.Idle,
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
    val logs: List<ConsoleLogLine> = emptyList(),
    val commandInput: String = "",
    val adminApiMessage: String = "",
    val showVipComingSoonDialog: Boolean = false,
    val overlayActive: Boolean = false,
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
    private val bridge = ServerBridgeClient()
    private val firebase = FirebaseRealtimeClient()
    private val lineIdGenerator = AtomicLong(1L)

    private val _uiState = MutableStateFlow(ConsoleUiState())
    val uiState: StateFlow<ConsoleUiState> = _uiState.asStateFlow()

    private var pollingJob: Job? = null
    private var creationProgressJob: Job? = null
    private var pollTick = 0

    init {
        observeConfig()
        observeOverlayBridge()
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
                        squadAccountCount = cfg.squadAccountCount,
                        rejoinEnabled = cfg.rejoinEnabled
                    )
                }
                publishOverlaySnapshot()
            }
        }
    }

    private fun observeOverlayBridge() {
        OverlayStateBridge.onToggleStartStop = {
            if (_uiState.value.engineStatus == EngineStatus.RUNNING) stopEngine() else startEngine()
        }
        OverlayStateBridge.onCommandSubmitted = { cmd ->
            processCommand(cmd)
        }
        viewModelScope.launch {
            OverlayStateBridge.overlayActive.collect { active ->
                _uiState.update { it.copy(overlayActive = active) }
            }
        }
    }

    private fun initializeApp() {
        viewModelScope.launch {
            val steps = listOf(
                "Initializing Console Terminal" to 35,
                "Connecting Firebase RTDB" to 70,
                "Syncing Shared Server API" to 100
            )
            val snapshot = preferences.getSnapshot()

            for ((idx, pair) in steps.withIndex()) {
                _uiState.update {
                    it.copy(
                        initStepLabel = pair.first,
                        initStepCount = "(${idx + 1}/${steps.size})",
                        initProgress = pair.second
                    )
                }
                delay(180L)
            }

            _uiState.update {
                it.copy(
                    showSplash = false,
                    logs = listOf(
                        newLog("Terminal Ready — Tap START.", LogStyle.INFO_CYAN)
                    )
                )
            }
            publishOverlaySnapshot()

            pingFirebaseAndLoadNotices()
            val sharedUrl = firebase.fetchSharedBackendUrl().getOrNull()
            val targetUrl = if (!sharedUrl.isNullOrBlank()) {
                val normalized = bridge.normalizeAndValidateUrl(sharedUrl).getOrDefault(sharedUrl)
                preferences.saveServerUrl(normalized)
                normalized
            } else {
                snapshot.serverUrl
            }
            connectToBackend(targetUrl, startPollingIfUp = true)
        }
    }

    fun onCommandInputChange(value: String) = _uiState.update { it.copy(commandInput = value) }
    fun setVipComingSoonVisible(visible: Boolean) = _uiState.update { it.copy(showVipComingSoonDialog = visible) }

    fun pingFirebaseAndLoadNotices() {
        viewModelScope.launch {
            _uiState.update { it.copy(firebaseSyncState = FirebaseSyncState.Syncing) }
            firebase.pingDatabase()
                .onSuccess { msg ->
                    _uiState.update { it.copy(firebaseSyncState = FirebaseSyncState.Connected(firebase.databaseUrl, msg)) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(firebaseSyncState = FirebaseSyncState.Error(err.message ?: "Firebase error")) }
                }
            firebase.fetchNotices()
                .onSuccess { fbNotices ->
                    if (fbNotices.isNotEmpty()) {
                        _uiState.update { cur ->
                            val merged = (fbNotices + cur.notices).distinctBy { it.id }
                            cur.copy(notices = merged)
                        }
                    }
                }
        }
    }

    fun connectToBackend(rawUrl: String, startPollingIfUp: Boolean = true) {
        viewModelScope.launch {
            if (rawUrl.isBlank()) {
                _uiState.update {
                    it.copy(serverConnectionState = ServerConnectionState.NotConfigured, engineStatus = EngineStatus.IDLE)
                }
                publishOverlaySnapshot()
                return@launch
            }
            val normalizedInput = bridge.normalizeAndValidateUrl(rawUrl).getOrDefault(rawUrl.trim())
            preferences.saveServerUrl(normalizedInput)
            _uiState.update { it.copy(serverConnectionState = ServerConnectionState.Checking) }
            publishOverlaySnapshot()

            when (val res = bridge.ping(normalizedInput)) {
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
                    publishOverlaySnapshot()
                    refreshBackendData(quiet = true)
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
                    publishOverlaySnapshot()
                }
            }
        }
    }

    fun startEngine() {
        val state = _uiState.value
        appendLog("[*] Starting...", LogStyle.INFO_CYAN, true)
        if (state.serverConnectionState !is ServerConnectionState.Connected) {
            viewModelScope.launch {
                val sharedUrl = firebase.fetchSharedBackendUrl().getOrNull()
                val targetUrl = if (!sharedUrl.isNullOrBlank()) {
                    val normalized = bridge.normalizeAndValidateUrl(sharedUrl).getOrDefault(sharedUrl)
                    preferences.saveServerUrl(normalized)
                    normalized
                } else {
                    state.serverUrl
                }
                val res = bridge.ping(targetUrl)
                if (res is ServerProbeResult.Success) {
                    _uiState.update {
                        it.copy(
                            serverConnectionState = ServerConnectionState.Connected(
                                statusCode = res.statusCode,
                                latencyMs = res.latencyMs,
                                endpoint = res.normalizedUrl,
                                appName = res.appName,
                                version = res.version
                            ),
                            engineStatus = EngineStatus.RUNNING,
                            setupStage = SetupStage.AWAITING_REGION
                        )
                    }
                    startLivePolling()
                    appendLog("[*] Ready.", LogStyle.SUCCESS_GREEN, true)
                    appendLogs(ConsoleFormatters.regionPromptBox { lineIdGenerator.getAndIncrement() })
                    publishOverlaySnapshot()
                } else {
                    _uiState.update {
                        val reason = (res as? ServerProbeResult.Failure)?.errorMessage ?: "Server unreachable"
                        val endpoint = (res as? ServerProbeResult.Failure)?.normalizedUrl ?: targetUrl
                        it.copy(serverConnectionState = ServerConnectionState.Unreachable(endpoint, reason))
                    }
                    appendLog("[OFFLINE] Server unavailable. Ask Admin to check API.", LogStyle.ERROR_ROSE, true)
                    publishOverlaySnapshot()
                }
            }
            return
        }

        _uiState.update {
            it.copy(
                engineStatus = EngineStatus.RUNNING,
                setupStage = SetupStage.AWAITING_REGION
            )
        }
        startLivePolling()
        appendLog("[*] Ready.", LogStyle.SUCCESS_GREEN, true)
        appendLogs(ConsoleFormatters.regionPromptBox { lineIdGenerator.getAndIncrement() })
        publishOverlaySnapshot()
    }

    fun stopEngine() {
        val state = _uiState.value
        creationProgressJob?.cancel()
        stopLivePolling()
        if (state.serverConnectionState !is ServerConnectionState.Connected) {
            _uiState.update {
                it.copy(
                    engineStatus = EngineStatus.STOPPED,
                    setupStage = SetupStage.IDLE,
                    creationPercent = 0
                )
            }
            appendLog("[!] Stopped.", LogStyle.WARNING_AMBER, true)
            publishOverlaySnapshot()
            return
        }
        viewModelScope.launch {
            bridge.pauseAllAccounts(state.serverUrl)
                .onSuccess { paused ->
                    _uiState.update {
                        it.copy(
                            engineStatus = EngineStatus.STOPPED,
                            setupStage = SetupStage.IDLE,
                            creationPercent = 0
                        )
                    }
                    appendLog("[STOP] All bots paused=$paused", LogStyle.ERROR_ROSE, true)
                    publishOverlaySnapshot()
                    refreshBackendData(quiet = true)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(engineStatus = EngineStatus.STOPPED, setupStage = SetupStage.IDLE) }
                    appendLog("[ERR] /api/account/pause_all: ${err.message}", LogStyle.ERROR_ROSE, true)
                    publishOverlaySnapshot()
                }
        }
    }

    fun restartEngine() {
        val url = _uiState.value.serverUrl
        appendLog("[*] Restarting & re-syncing server...", LogStyle.WARNING_AMBER, true)
        _uiState.update { it.copy(setupStage = SetupStage.IDLE, creationPercent = 0) }
        connectToBackend(url, startPollingIfUp = true)
    }

    // Step 1: Region -> advances to Step 2 (Bot Count)
    fun selectRegion(region: Region) {
        viewModelScope.launch {
            preferences.saveRegion(region)
            appendLog("[OK] Region: ${region.displayName}", LogStyle.SUCCESS_GREEN, true)
            if (_uiState.value.setupStage == SetupStage.AWAITING_REGION) {
                _uiState.update { it.copy(setupStage = SetupStage.AWAITING_BOT_COUNT) }
                appendLogs(ConsoleFormatters.botCountPromptBox { lineIdGenerator.getAndIncrement() })
            }
            publishOverlaySnapshot()
        }
    }

    // Step 2: Bot Count (1..4) -> advances to Step 3 (Rejoin)
    fun selectBotCountStep(count: Int) {
        val safe = count.coerceIn(1, 4)
        viewModelScope.launch {
            preferences.saveSquadAccountCount(safe)
            appendLog("[OK] Bots Selected: $safe", LogStyle.SUCCESS_GREEN, true)
            if (_uiState.value.setupStage == SetupStage.AWAITING_BOT_COUNT) {
                _uiState.update { it.copy(setupStage = SetupStage.AWAITING_REJOIN) }
                appendLogs(ConsoleFormatters.rejoinPromptBox { lineIdGenerator.getAndIncrement() })
            }
            publishOverlaySnapshot()
        }
    }

    // Step 3: Rejoin (ON/OFF) -> advances to Step 4 (Guild UID)
    fun selectRejoinStep(enabled: Boolean) {
        viewModelScope.launch {
            preferences.saveRejoinEnabled(enabled)
            appendLog("[OK] Auto Rejoin: ${if (enabled) "ON" else "OFF"}", LogStyle.SUCCESS_GREEN, true)
            if (_uiState.value.setupStage == SetupStage.AWAITING_REJOIN) {
                _uiState.update { it.copy(setupStage = SetupStage.AWAITING_GUILD_UID) }
                appendLogs(ConsoleFormatters.guildPromptBox { lineIdGenerator.getAndIncrement() })
            }
            publishOverlaySnapshot()
        }
    }

    // Step 4: Guild UID -> Final Summary + Live Bot Creation Loading (25%..100%)
    fun setGuildUid(rawUid: String) {
        val cleaned = rawUid.trim()
        if (cleaned.isEmpty() || !cleaned.all { it.isDigit() } || cleaned.length !in 5..12) {
            appendLog("[ERR] Guild UID must be 5–12 digits.", LogStyle.ERROR_ROSE, true)
            return
        }
        viewModelScope.launch {
            preferences.saveGuildUid(cleaned)
            appendLog("[OK] Guild UID: $cleaned", LogStyle.SUCCESS_GREEN, true)
            if (_uiState.value.setupStage == SetupStage.AWAITING_GUILD_UID) {
                launchFinalCreationFlow(cleaned)
            } else {
                publishOverlaySnapshot()
            }
        }
    }

    private fun launchFinalCreationFlow(guild: String) {
        val state = _uiState.value
        val count = state.squadAccountCount.coerceIn(1, 4)
        val region = state.selectedRegion
        val rejoin = state.rejoinEnabled

        _uiState.update {
            it.copy(
                setupStage = SetupStage.CREATING_BOTS,
                creationPercent = 0,
                creationDoneCount = 0,
                creationTotalCount = count,
                creationStageText = "Creating $count bots...",
                isBusy = true
            )
        }
        appendLogs(
            ConsoleFormatters.finalLaunchSummaryBox(
                nextId = { lineIdGenerator.getAndIncrement() },
                region = region,
                botCount = count,
                rejoinEnabled = rejoin,
                guildUid = guild
            )
        )
        publishOverlaySnapshot()

        viewModelScope.launch {
            val activeUser = _uiState.value.authSession.username.ifBlank {
                if (_uiState.value.adminLoggedIn) FirebaseRealtimeClient.FIXED_ADMIN_USERNAME else "operator"
            }
            launch { firebase.recordGuildLaunch(activeUser, guild, count, region.code) }

            bridge.createTeam(state.serverUrl, region.code, guild, count, rejoin)
                .onSuccess { msg ->
                    appendLog("[FINAL] $msg", LogStyle.INFO_CYAN, true)
                    pollBotCreationUntilComplete(state.serverUrl, count, guild, region.code)
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            setupStage = SetupStage.ACTIVE_SESSION,
                            creationStageText = "Failed: ${err.message}"
                        )
                    }
                    appendLog("[ERR] /api/create_team: ${err.message}", LogStyle.ERROR_ROSE, true)
                    publishOverlaySnapshot()
                }
        }
    }

    private fun pollBotCreationUntilComplete(serverUrl: String, targetCount: Int, guild: String, regionCode: String) {
        creationProgressJob?.cancel()
        creationProgressJob = viewModelScope.launch {
            var sawCreatingTrue = false
            var polls = 0
            while (isActive && polls < 180) {
                polls++
                val prog = bridge.fetchProgress(serverUrl).getOrNull()
                if (prog != null) {
                    if (prog.creating) sawCreatingTrue = true
                    val total = prog.total.takeIf { it > 0 } ?: targetCount.coerceAtLeast(1)
                    val done = prog.done.coerceIn(0, total)
                    val pct = if (!prog.creating && sawCreatingTrue) {
                        100
                    } else {
                        ConsoleFormatters.computeCreationPercent(done, total)
                    }

                    _uiState.update { cur ->
                        val updatedStats = cur.bridgeStats?.copy(creating = prog.creating, progressState = prog)
                        cur.copy(
                            bridgeStats = updatedStats,
                            creationPercent = pct,
                            creationDoneCount = if (!prog.creating && sawCreatingTrue) total else done,
                            creationTotalCount = total,
                            creationStageText = prog.stageText.ifBlank { "Creating bots $done/$total ($pct%)" }
                        )
                    }
                    publishOverlaySnapshot()

                    if (!prog.creating && (sawCreatingTrue || polls >= 3)) {
                        break
                    }
                }
                delay(600L)
            }

            _uiState.update {
                it.copy(
                    isBusy = false,
                    setupStage = SetupStage.ACTIVE_SESSION,
                    creationPercent = 100
                )
            }
            refreshBackendData(quiet = true)
            fetchLiveClanInfo(guild, regionCode, quiet = true)
            publishOverlaySnapshot()
        }
    }

    fun createTeamOnBackend(count: Int = _uiState.value.squadAccountCount) {
        val state = _uiState.value
        if (!requireConnected("POST /api/create_team")) return
        val guild = state.guildUid.ifBlank {
            appendLog("[ERR] Enter Guild UID first.", LogStyle.ERROR_ROSE, true)
            return
        }
        viewModelScope.launch {
            preferences.saveSquadAccountCount(count.coerceIn(1, 4))
            launchFinalCreationFlow(guild)
        }
    }

    fun fetchLiveClanInfo(
        clanId: String,
        region: String = _uiState.value.selectedRegion.code,
        quiet: Boolean = false
    ) {
        if (_uiState.value.serverConnectionState !is ServerConnectionState.Connected) return
        val clean = clanId.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            bridge.fetchClanInfo(_uiState.value.serverUrl, clean, region)
                .onSuccess { clan ->
                    _uiState.update { it.copy(liveClanInfo = clan) }
                    if (!quiet) {
                        appendLog("[GLORY] ${clan.clanName} | Total=${clan.totalGlory} | Gained=+${clan.totalGained}", LogStyle.SUCCESS_GREEN, true)
                    }
                    publishOverlaySnapshot()
                }
                .onFailure { err ->
                    if (!quiet) appendLog("[ERR] /api/clan/info: ${err.message}", LogStyle.ERROR_ROSE, true)
                }
        }
    }

    // Auth & Credits backed by Firebase RTDB + Python Backend when connected
    fun authRegister(username: String, password: String) {
        viewModelScope.launch {
            firebase.registerUser(username, password)
                .onSuccess { appendLog("[AUTH] Registered '$username'. Now login.", LogStyle.SUCCESS_GREEN, true) }
                .onFailure { appendLog("[AUTH ERR] ${it.message}", LogStyle.ERROR_ROSE, true) }

            if (_uiState.value.serverConnectionState is ServerConnectionState.Connected) {
                bridge.authRegister(_uiState.value.serverUrl, username, password)
            }
        }
    }

    fun authLogin(username: String, password: String) {
        viewModelScope.launch {
            firebase.loginUser(username, password)
                .onSuccess { session ->
                    _uiState.update { it.copy(authSession = session, userHistory = session.guilds) }
                    appendLog("[AUTH] Logged in as '${session.username}'.", LogStyle.SUCCESS_GREEN, true)
                }
                .onFailure { appendLog("[AUTH ERR] ${it.message}", LogStyle.ERROR_ROSE, true) }

            if (_uiState.value.serverConnectionState is ServerConnectionState.Connected) {
                bridge.authLogin(_uiState.value.serverUrl, username, password).onSuccess {
                    bridge.authMe(_uiState.value.serverUrl).onSuccess { pyMe ->
                        if (pyMe.isLoggedIn) {
                            _uiState.update { cur ->
                                cur.copy(
                                    authSession = cur.authSession.copy(
                                        isLoggedIn = true,
                                        username = pyMe.username.ifBlank { cur.authSession.username },
                                        credits = maxOf(cur.authSession.credits, pyMe.credits)
                                    )
                                )
                            }
                        }
                    }
                    loadUserHistory()
                }
            }
        }
    }

    fun authLogout() {
        val url = _uiState.value.serverUrl
        viewModelScope.launch {
            if (_uiState.value.serverConnectionState is ServerConnectionState.Connected) {
                bridge.authLogout(url)
            }
            _uiState.update { it.copy(authSession = AuthSessionState(), userHistory = emptyList(), squadCredentials = emptyList()) }
            appendLog("[AUTH] Logged out.", LogStyle.MUTED)
        }
    }

    fun refreshAuthMe() {
        val username = _uiState.value.authSession.username
        viewModelScope.launch {
            if (username.isNotBlank()) {
                firebase.fetchUserSession(username).onSuccess { fbSession ->
                    if (fbSession.isLoggedIn) {
                        _uiState.update { it.copy(authSession = fbSession, userHistory = fbSession.guilds) }
                    }
                }
            }
            if (_uiState.value.serverConnectionState is ServerConnectionState.Connected) {
                bridge.authMe(_uiState.value.serverUrl).onSuccess { me ->
                    if (me.isLoggedIn) _uiState.update { it.copy(authSession = me) }
                }
            }
        }
    }

    fun redeemCoupon(code: String) {
        val username = _uiState.value.authSession.username
        if (username.isBlank()) {
            appendLog("[ERR] Login first before redeeming coupon.", LogStyle.ERROR_ROSE)
            return
        }
        viewModelScope.launch {
            firebase.redeemCoupon(username, code)
                .onSuccess { (added, balance) ->
                    _uiState.update { it.copy(authSession = it.authSession.copy(credits = balance)) }
                    appendLog("[COUPON] +$added credits. Balance=$balance.", LogStyle.SUCCESS_GREEN, true)
                }
                .onFailure { appendLog("[ERR] ${it.message}", LogStyle.ERROR_ROSE) }

            if (_uiState.value.serverConnectionState is ServerConnectionState.Connected) {
                bridge.userRedeemCoupon(_uiState.value.serverUrl, code)
            }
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
        val username = _uiState.value.authSession.username
        if (username.isBlank()) return
        viewModelScope.launch {
            firebase.changePassword(username, oldPw, newPw)
                .onSuccess { appendLog("[AUTH] Password updated.", LogStyle.SUCCESS_GREEN) }
                .onFailure { appendLog("[AUTH ERR] ${it.message}", LogStyle.ERROR_ROSE) }

            if (_uiState.value.serverConnectionState is ServerConnectionState.Connected) {
                bridge.userChangePassword(_uiState.value.serverUrl, oldPw, newPw)
            }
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

    // Fixed Admin Panel (Username = SAIFUL7X, Password = SAIFUL) backed by Firebase RTDB
    fun adminLogin(username: String, password: String) {
        if (!firebase.verifyFixedAdminCredentials(username, password)) {
            appendLog("[ADMIN ERR] Invalid admin username or password.", LogStyle.ERROR_ROSE, true)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(adminLoggedIn = true) }
            appendLog("[ADMIN] Authenticated as ${FirebaseRealtimeClient.FIXED_ADMIN_USERNAME}.", LogStyle.SUCCESS_GREEN, true)
            refreshAdminPanel()

            if (_uiState.value.serverConnectionState is ServerConnectionState.Connected) {
                bridge.adminLogin(_uiState.value.serverUrl, password)
            }
        }
    }

    fun refreshAdminPanel() {
        if (!_uiState.value.adminLoggedIn) return
        viewModelScope.launch {
            val stats = _uiState.value.bridgeStats
            firebase.fetchAdminStats(stats?.totalGlory ?: 0, stats?.totalMatches ?: 0)
                .onSuccess { s -> _uiState.update { it.copy(adminStats = s) } }
            firebase.adminListCoupons()
                .onSuccess { c -> _uiState.update { it.copy(adminCoupons = c) } }
            firebase.adminListUsers()
                .onSuccess { u -> _uiState.update { it.copy(adminUsers = u) } }
            firebase.fetchNotices()
                .onSuccess { n -> _uiState.update { it.copy(adminNotices = n, notices = n) } }
            firebase.fetchAdminHistory()
                .onSuccess { h -> _uiState.update { it.copy(adminHistory = h) } }
        }
    }

    fun adminCreateCoupon(credits: Int) {
        if (!_uiState.value.adminLoggedIn) return
        viewModelScope.launch {
            firebase.adminCreateCoupon(credits)
                .onSuccess { code ->
                    appendLog("[ADMIN] Coupon created: $code ($credits cr).", LogStyle.SUCCESS_GREEN, true)
                    refreshAdminPanel()
                }
                .onFailure { appendLog("[ADMIN ERR] ${it.message}", LogStyle.ERROR_ROSE) }

            if (_uiState.value.serverConnectionState is ServerConnectionState.Connected) {
                bridge.adminCreateCoupon(_uiState.value.serverUrl, credits)
            }
        }
    }

    fun adminAddCredits(username: String, amount: Int) {
        if (!_uiState.value.adminLoggedIn) return
        viewModelScope.launch {
            firebase.adminAddCredits(username, amount)
                .onSuccess { bal ->
                    appendLog("[ADMIN] $username balance -> $bal.", LogStyle.SUCCESS_GREEN)
                    refreshAdminPanel()
                }
                .onFailure { appendLog("[ADMIN ERR] ${it.message}", LogStyle.ERROR_ROSE) }

            if (_uiState.value.serverConnectionState is ServerConnectionState.Connected) {
                bridge.adminAddCredits(_uiState.value.serverUrl, username, amount)
            }
        }
    }

    fun adminCreateNotice(title: String, msg: String) {
        if (!_uiState.value.adminLoggedIn) return
        viewModelScope.launch {
            firebase.adminCreateNotice(title, msg)
                .onSuccess {
                    appendLog("[ADMIN] Notice published.", LogStyle.SUCCESS_GREEN)
                    refreshAdminPanel()
                }
                .onFailure { appendLog("[ADMIN ERR] ${it.message}", LogStyle.ERROR_ROSE) }

            if (_uiState.value.serverConnectionState is ServerConnectionState.Connected) {
                bridge.adminCreateNotice(_uiState.value.serverUrl, title, msg)
            }
        }
    }

    fun adminSaveSharedBackendApi(rawUrl: String) {
        if (!_uiState.value.adminLoggedIn) return
        val normalized = bridge.normalizeAndValidateUrl(rawUrl).getOrElse { err ->
            _uiState.update { it.copy(adminApiMessage = "Invalid URL: ${err.message}") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(adminApiMessage = "Saving to Firebase RTDB...") }
            firebase.saveSharedBackendConfig(normalized, FirebaseRealtimeClient.FIXED_ADMIN_USERNAME)
                .onSuccess { saved ->
                    _uiState.update { it.copy(adminApiMessage = "Saved ($saved) — connecting...") }
                    appendLog("[ADMIN] Shared API updated: $saved", LogStyle.SUCCESS_GREEN, true)
                    connectToBackend(saved, startPollingIfUp = true)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(adminApiMessage = "Firebase save error: ${err.message}") }
                }
        }
    }

    fun adminDismissNotice(id: String) {
        if (!_uiState.value.adminLoggedIn) return
        viewModelScope.launch {
            firebase.adminDismissNotice(id)
                .onSuccess { refreshAdminPanel() }
                .onFailure { appendLog("[ADMIN ERR] ${it.message}", LogStyle.ERROR_ROSE) }

            if (_uiState.value.serverConnectionState is ServerConnectionState.Connected) {
                bridge.adminDismissNotice(_uiState.value.serverUrl, id)
            }
        }
    }

    fun refreshBackendData(quiet: Boolean = false) {
        val url = _uiState.value.serverUrl
        viewModelScope.launch {
            bridge.fetchStats(url)
                .onSuccess { stats ->
                    val prog = stats.progressState
                    val pct = if (prog.creating) {
                        ConsoleFormatters.computeCreationPercent(prog.done, prog.total)
                    } else {
                        _uiState.value.creationPercent
                    }
                    _uiState.update { cur ->
                        cur.copy(
                            bridgeStats = stats,
                            elapsedSeconds = stats.uptimeSec,
                            liveClanInfo = stats.clans.firstOrNull() ?: cur.liveClanInfo,
                            creationPercent = pct,
                            creationDoneCount = if (prog.creating) prog.done else cur.creationDoneCount,
                            creationTotalCount = if (prog.creating) prog.total else cur.creationTotalCount,
                            creationStageText = if (prog.creating) prog.stageText else cur.creationStageText
                        )
                    }
                    publishOverlaySnapshot()
                    launch {
                        firebase.pushLiveTelemetry(
                            region = _uiState.value.selectedRegion.code,
                            guildUid = _uiState.value.guildUid,
                            stats = stats
                        )
                    }
                    if (!quiet) {
                        appendLog(
                            "[STATS] Online=${stats.totalOnline}/${stats.totalAccounts} | Matches=${stats.totalMatches} | Glory=${stats.totalGlory}",
                            LogStyle.INFO_CYAN,
                            true
                        )
                    }
                }
                .onFailure { err ->
                    if (!quiet) appendLog("[ERR] /api/stats: ${err.message}", LogStyle.ERROR_ROSE)
                }

            bridge.fetchTeams(url).onSuccess { teams ->
                _uiState.update { it.copy(liveTeams = teams) }
                publishOverlaySnapshot()
            }
            bridge.fetchNotices(url).onSuccess { pyNotices ->
                _uiState.update { cur ->
                    val merged = (cur.notices + pyNotices).distinctBy { it.id }
                    cur.copy(notices = merged)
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
        val trimmed = input.trim()
        val lower = trimmed.lowercase(Locale.US)
        val state = _uiState.value
        appendLog("> $trimmed", LogStyle.PROMPT_BLUE)

        when {
            state.setupStage == SetupStage.AWAITING_REGION -> {
                when (lower) {
                    "1", "bd" -> selectRegion(Region.BANGLADESH)
                    "2", "ind" -> selectRegion(Region.INDIA)
                    else -> appendLog("[ERR] Type 1 (BD) or 2 (IND) and press Send.", LogStyle.ERROR_ROSE)
                }
            }
            state.setupStage == SetupStage.AWAITING_BOT_COUNT -> {
                val n = lower.toIntOrNull()
                if (n != null && n in 1..4) selectBotCountStep(n)
                else appendLog("[ERR] Type 1, 2, 3, or 4 and press Send.", LogStyle.ERROR_ROSE)
            }
            state.setupStage == SetupStage.AWAITING_REJOIN -> {
                when (lower) {
                    "1", "on", "yes", "y", "true" -> selectRejoinStep(true)
                    "2", "off", "no", "n", "false" -> selectRejoinStep(false)
                    else -> appendLog("[ERR] Type 1 (ON) or 2 (OFF) and press Send.", LogStyle.ERROR_ROSE)
                }
            }
            state.setupStage == SetupStage.AWAITING_GUILD_UID -> setGuildUid(trimmed)
            lower == "start" -> startEngine()
            lower == "stop" || lower == "pauseall" -> stopEngine()
            lower == "restart" -> restartEngine()
            lower == "ping" -> connectToBackend(state.serverUrl, startPollingIfUp = true)
            lower == "stats" -> refreshBackendData(quiet = false)
            lower == "region bd" -> selectRegion(Region.BANGLADESH)
            lower == "region ind" -> selectRegion(Region.INDIA)
            lower.startsWith("clan ") -> fetchLiveClanInfo(lower.removePrefix("clan ").trim())
            lower.startsWith("create ") -> {
                val n = lower.removePrefix("create ").trim().toIntOrNull() ?: 4
                createTeamOnBackend(n)
            }
            else -> appendLog("[?] Tap START or enter: ping | stats | clan <uid> | stop", LogStyle.MUTED)
        }
    }

    private fun requireConnected(endpointLabel: String): Boolean {
        if (_uiState.value.serverConnectionState is ServerConnectionState.Connected) return true
        appendLog("[OFFLINE] Server unavailable.", LogStyle.ERROR_ROSE, true)
        return false
    }

    private fun startLivePolling() {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            while (isActive) {
                delay(2500L)
                pollTick++
                val s = _uiState.value
                if (pollTick % 4 == 0) {
                    val sharedUrl = firebase.fetchSharedBackendUrl().getOrNull()
                    if (!sharedUrl.isNullOrBlank()) {
                        val normalized = bridge.normalizeAndValidateUrl(sharedUrl).getOrDefault(sharedUrl)
                        if (normalized != s.serverUrl) {
                            connectToBackend(normalized, startPollingIfUp = true)
                            continue
                        }
                    }
                }
                if (s.serverConnectionState is ServerConnectionState.Connected) {
                    refreshBackendData(quiet = true)
                    if (pollTick % 2 == 0 && s.guildUid.length in 5..12) {
                        fetchLiveClanInfo(s.guildUid, s.selectedRegion.code, quiet = true)
                    }
                }
            }
        }
    }

    private fun stopLivePolling() {
        pollingJob?.cancel()
        pollingJob = null
    }

    private fun publishOverlaySnapshot() {
        val s = _uiState.value
        val connected = s.serverConnectionState is ServerConnectionState.Connected
        val liveGlory = maxOf(
            s.bridgeStats?.totalGlory ?: 0,
            s.liveClanInfo?.totalGlory ?: 0,
            s.liveTeams.sumOf { it.groupGlory }
        )
        val isCreating = s.setupStage == SetupStage.CREATING_BOTS || s.bridgeStats?.progressState?.creating == true
        val isSummaryMode = s.setupStage == SetupStage.ACTIVE_SESSION || isCreating || s.liveTeams.isNotEmpty()
        val summaryLines = if (isSummaryMode) {
            ConsoleFormatters.buildLiveSummaryAsciiLines(
                connectionState = s.serverConnectionState,
                region = s.selectedRegion,
                guildUid = s.guildUid,
                rejoinEnabled = s.rejoinEnabled,
                stats = s.bridgeStats,
                liveTeams = s.liveTeams,
                liveClanInfo = s.liveClanInfo,
                isCreating = isCreating,
                creationPercent = s.creationPercent,
                creationDoneCount = s.creationDoneCount,
                creationTotalCount = s.creationTotalCount,
                creationStageText = s.creationStageText
            )
        } else {
            emptyList()
        }
        val pct: Int? = if (isCreating) s.creationPercent else null

        OverlayStateBridge.publishSnapshot(
            OverlaySnapshot(
                isConnected = connected,
                isRunning = s.engineStatus == EngineStatus.RUNNING,
                regionCode = s.selectedRegion.code,
                guildUid = s.guildUid,
                totalGlory = liveGlory,
                onlineBots = s.bridgeStats?.totalOnline ?: 0,
                totalBots = s.bridgeStats?.totalAccounts ?: 0,
                totalMatches = s.bridgeStats?.totalMatches ?: 0,
                creationPercent = pct,
                statusText = if (connected) "Running" else "Offline",
                stagePrompt = "",
                isActiveSummary = isSummaryMode,
                summaryLines = summaryLines,
                terminalLines = s.logs
            )
        )
    }

    private fun appendLog(text: String, style: LogStyle, showAccentBar: Boolean = false) {
        appendLogs(listOf(newLog(text, style, showAccentBar)))
    }

    private fun appendLogs(newLines: List<ConsoleLogLine>) {
        _uiState.update { it.copy(logs = (it.logs + newLines).takeLast(160)) }
        publishOverlaySnapshot()
    }

    private fun newLog(text: String, style: LogStyle, showAccentBar: Boolean = false): ConsoleLogLine =
        ConsoleLogLine(lineIdGenerator.getAndIncrement(), text, style, showAccentBar)

    override fun onCleared() {
        super.onCleared()
        pollingJob?.cancel()
        creationProgressJob?.cancel()
        OverlayStateBridge.onToggleStartStop = null
        OverlayStateBridge.onCommandSubmitted = null
    }
}
