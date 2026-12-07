package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.overlay.FloatingOverlayService
import com.example.ui.components.AuthAdminSheet
import com.example.ui.components.ControlDeck
import com.example.ui.components.LiveConsoleCard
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

    val startFloatingOverlay: () -> Unit = {
        val intent = Intent(context, FloatingOverlayService::class.java)
        ContextCompat.startForegroundService(context, intent)
        coroutineScope.launch {
            snackbarHostState.showSnackbar("Floating SGP bubble enabled on display overlay")
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startFloatingOverlay()
        } else {
            // Foreground overlay can still run on Android even if notification is suppressed, start service cleanly
            startFloatingOverlay()
        }
    }

    val overlayPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        if (Settings.canDrawOverlays(context)) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                startFloatingOverlay()
            }
        } else {
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Display over other apps permission required for floating button")
            }
        }
    }

    val toggleFloatingOverlay: () -> Unit = {
        if (state.overlayActive) {
            context.stopService(Intent(context, FloatingOverlayService::class.java))
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Floating overlay disabled")
            }
        } else if (!Settings.canDrawOverlays(context)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}")
            )
            overlayPermissionLauncher.launch(intent)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            startFloatingOverlay()
        }
    }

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
                        onVipClick = { viewModel.setVipComingSoonVisible(true) }
                    )

                    LiveConsoleCard(
                        bridgeStats = state.bridgeStats,
                        liveTeams = state.liveTeams,
                        liveClanInfo = state.liveClanInfo,
                        notices = state.notices,
                        setupStage = state.setupStage,
                        selectedRegion = state.selectedRegion,
                        guildUid = state.guildUid,
                        rejoinEnabled = state.rejoinEnabled,
                        creationPercent = state.creationPercent,
                        creationDoneCount = state.creationDoneCount,
                        creationTotalCount = state.creationTotalCount,
                        creationStageText = state.creationStageText,
                        overlayActive = state.overlayActive,
                        serverConnectionState = state.serverConnectionState,
                        firebaseSyncState = state.firebaseSyncState,
                        onSelectBotCountStep = viewModel::selectBotCountStep,
                        onSelectRejoinStep = viewModel::selectRejoinStep,
                        onConfirmGuildStep = viewModel::setGuildUid,
                        onSelectRegion = viewModel::selectRegion,
                        onToggleOverlay = toggleFloatingOverlay,
                        onOpenAuthAdmin = {
                            viewModel.refreshAuthMe()
                            showAuthAdminSheet = true
                        },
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

        if (state.showVipComingSoonDialog) {
            AlertDialog(
                onDismissRequest = { viewModel.setVipComingSoonVisible(false) },
                containerColor = palette.panelSurface,
                titleContentColor = palette.neonAmber,
                textContentColor = palette.textPrimary,
                title = {
                    Text(
                        text = "VIP • Coming Soon",
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text("VIP features are coming soon in the next update.")
                },
                confirmButton = {
                    TextButton(onClick = { viewModel.setVipComingSoonVisible(false) }) {
                        Text("OK", color = palette.neonCyan, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }

        if (showAuthAdminSheet) {
            AuthAdminSheet(
                connectionState = state.serverConnectionState,
                firebaseSyncState = state.firebaseSyncState,
                serverUrl = state.serverUrl,
                adminApiMessage = state.adminApiMessage,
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
                onAdminSaveSharedApi = viewModel::adminSaveSharedBackendApi,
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
