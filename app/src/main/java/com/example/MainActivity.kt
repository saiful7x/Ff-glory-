package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.AuthAdminSheet
import com.example.ui.components.BackendSetupSheet
import com.example.ui.components.ControlDeck
import com.example.ui.components.LiveConsoleCard
import com.example.ui.components.ProjectModulesSheet
import com.example.ui.components.SplashOverlay
import com.example.ui.components.TopHeaderBar
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SaifulGloryProTheme
import com.example.ui.theme.SaifulTheme
import com.example.ui.viewmodel.ConsoleViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val darkScrim = ObsidianBg.toArgb()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(darkScrim),
            navigationBarStyle = SystemBarStyle.dark(darkScrim)
        )
        setContent {
            SaifulGloryProTheme {
                SaifulGloryProScreen()
            }
        }
    }
}

@Composable
fun SaifulGloryProScreen(
    viewModel: ConsoleViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = SaifulTheme.palette
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var showAuthAdminSheet by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.obsidianBg,
                        palette.panelSurface.copy(alpha = 0.72f),
                        palette.obsidianBg
                    )
                )
            )
    ) {
        Scaffold(
            containerColor = palette.obsidianBg.copy(alpha = 0f),
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = palette.elevatedWell,
                        contentColor = palette.neonCyan
                    )
                }
            }
        ) { _ ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .imePadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TopHeaderBar(
                        engineStatus = state.engineStatus,
                        formattedTimer = state.formattedTimer,
                        onVipClick = { viewModel.openModulesSheet(tabIndex = 3) }
                    )

                    LiveConsoleCard(
                        logs = state.logs,
                        bridgeStats = state.bridgeStats,
                        liveTeams = state.liveTeams,
                        notices = state.notices,
                        engineStatus = state.engineStatus,
                        setupStage = state.setupStage,
                        selectedRegion = state.selectedRegion,
                        guildUid = state.guildUid,
                        messageIdCount = state.messageIdEntries.size,
                        serverConnectionState = state.serverConnectionState,
                        onCopyLogs = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(
                                ClipData.newPlainText("Saiful Glory Pro Console", viewModel.exportConsoleText())
                            )
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Console logs copied to clipboard")
                            }
                        },
                        onClearLogs = viewModel::clearConsole,
                        onOpenBackendSetup = { viewModel.setBackendSetupSheetVisible(true) },
                        onOpenAuthAdmin = {
                            viewModel.refreshAuthMe()
                            showAuthAdminSheet = true
                        },
                        onOpenModulesTab = { tab -> viewModel.openModulesSheet(tab) },
                        onQuickRegionSelect = viewModel::selectRegion,
                        onQuickCreateTeam = { viewModel.createTeamOnBackend(state.squadAccountCount) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )

                    ControlDeck(
                        engineStatus = state.engineStatus,
                        commandInput = state.commandInput,
                        onCommandInputChange = viewModel::onCommandInputChange,
                        onSubmitCommand = viewModel::submitCommand,
                        onStart = viewModel::startEngine,
                        onStop = viewModel::stopEngine,
                        onRestart = viewModel::restartEngine
                    )
                }
            }
        }

        SplashOverlay(
            visible = state.showSplash,
            progressPercent = state.initProgress,
            stepLabel = state.initStepLabel,
            stepCount = state.initStepCount
        )

        if (state.showBackendSetupSheet) {
            BackendSetupSheet(
                serverUrl = state.serverUrl,
                connectionState = state.serverConnectionState,
                selectedRegion = state.selectedRegion,
                guildUid = state.guildUid,
                squadAccountCount = state.squadAccountCount,
                bridgeStats = state.bridgeStats,
                isBusy = state.isBusy,
                onDismiss = { viewModel.setBackendSetupSheetVisible(false) },
                onConnectBackend = { url -> viewModel.connectToBackend(url, startPollingIfUp = true) },
                onSelectRegion = viewModel::selectRegion,
                onSaveGuildUid = viewModel::setGuildUid,
                onSelectSquadCount = viewModel::setSquadAccountCount,
                onCreateTeam = viewModel::createTeamOnBackend,
                onAddExistingAccount = viewModel::addExistingAccountOnBackend
            )
        }

        if (state.showModulesSheet) {
            ProjectModulesSheet(
                initialTab = state.modulesInitialTab,
                connectionState = state.serverConnectionState,
                selectedRegion = state.selectedRegion,
                guildUid = state.guildUid,
                bridgeStats = state.bridgeStats,
                liveTeams = state.liveTeams,
                liveClanInfo = state.liveClanInfo,
                archiveGlorySnapshot = state.archiveGlorySnapshot,
                archiveClanSnapshots = state.archiveClanSnapshots,
                deviceProfiles = state.deviceProfiles,
                messageIdEntries = state.messageIdEntries,
                protobufSchemas = state.protobufSchemas,
                diagnostics = viewModel.getCompatibilityDiagnostics(),
                isBusy = state.isBusy,
                onRefreshBackend = { viewModel.refreshBackendData(quiet = false) },
                onPauseBot = viewModel::pauseAccountOnBackend,
                onRefreshBot = viewModel::refreshAccountOnBackend,
                onRestartBot = viewModel::restartAccountOnBackend,
                onDeleteBot = viewModel::deleteAccountOnBackend,
                onDeleteTeam = viewModel::deleteTeamOnBackend,
                onFetchClanInfo = viewModel::fetchLiveClanInfo,
                onCopyStartupCmd = { cmd ->
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Python Backend Startup", cmd))
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar("Python startup command copied")
                    }
                },
                onDismiss = viewModel::closeModulesSheet
            )
        }

        if (showAuthAdminSheet) {
            AuthAdminSheet(
                connectionState = state.serverConnectionState,
                selectedRegion = state.selectedRegion,
                authSession = state.authSession,
                userHistory = state.userHistory,
                squadCredentials = state.squadCredentials,
                notices = state.notices,
                adminLoggedIn = state.adminLoggedIn,
                adminStats = state.adminStats,
                adminCoupons = state.adminCoupons,
                adminUsers = state.adminUsers,
                adminNotices = state.adminNotices,
                adminHistory = state.adminHistory,
                onRegister = viewModel::authRegister,
                onLogin = viewModel::authLogin,
                onLogout = viewModel::authLogout,
                onRefreshMe = viewModel::refreshAuthMe,
                onRedeemCoupon = viewModel::redeemCoupon,
                onStartGuildWithCredits = viewModel::startGuildWithCredits,
                onChangePassword = viewModel::changePassword,
                onLoadSquadInfo = viewModel::loadSquadInfo,
                onAdminLogin = viewModel::adminLogin,
                onRefreshAdmin = viewModel::refreshAdminPanel,
                onAdminCreateCoupon = viewModel::adminCreateCoupon,
                onAdminAddCredits = viewModel::adminAddCredits,
                onAdminCreateNotice = viewModel::adminCreateNotice,
                onAdminDismissNotice = viewModel::adminDismissNotice,
                onDismiss = { showAuthAdminSheet = false }
            )
        }
    }
}
