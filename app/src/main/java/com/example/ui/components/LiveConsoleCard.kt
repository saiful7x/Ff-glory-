package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.BridgeStatsSnapshot
import com.example.domain.model.ConsoleLogLine
import com.example.domain.model.EngineStatus
import com.example.domain.model.LogStyle
import com.example.domain.model.NoticeItem
import com.example.domain.model.Region
import com.example.domain.model.ServerConnectionState
import com.example.domain.model.SetupStage
import com.example.ui.theme.SaifulTheme
import kotlinx.coroutines.launch

@Composable
fun LiveConsoleCard(
    logs: List<ConsoleLogLine>,
    bridgeStats: BridgeStatsSnapshot?,
    notices: List<NoticeItem>,
    engineStatus: EngineStatus,
    setupStage: SetupStage,
    selectedRegion: Region,
    guildUid: String,
    messageIdCount: Int,
    serverConnectionState: ServerConnectionState,
    onCopyLogs: () -> Unit,
    onClearLogs: () -> Unit,
    onOpenBackendSetup: () -> Unit,
    onOpenAuthAdmin: () -> Unit,
    onOpenModulesTab: (Int) -> Unit,
    onQuickRegionSelect: (Region) -> Unit,
    onQuickCreateTeam: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = SaifulTheme.palette
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    // 0 = Combined (Client + Server), 1 = Server Logs Only, 2 = Client Logs Only
    var streamFilter by remember { mutableIntStateOf(0) }

    val combinedLines: List<ConsoleLogLine> = remember(logs, bridgeStats, streamFilter) {
        val serverConverted = bridgeStats?.logs.orEmpty().mapIndexed { idx, entry ->
            val style = when (entry.level.lowercase()) {
                "error", "err" -> LogStyle.ERROR_ROSE
                "warn", "warning" -> LogStyle.WARNING_AMBER
                "ok", "success" -> LogStyle.SUCCESS_GREEN
                "info" -> LogStyle.INFO_CYAN
                else -> LogStyle.PLAIN
            }
            val prefix = if (entry.timeLabel.isNotBlank()) "[${entry.timeLabel}] " else ""
            ConsoleLogLine(
                id = 1_000_000L + idx,
                text = "$prefix${entry.message}",
                style = style,
                showAccentBar = style == LogStyle.ERROR_ROSE || style == LogStyle.SUCCESS_GREEN
            )
        }
        when (streamFilter) {
            1 -> if (serverConverted.isNotEmpty()) serverConverted else listOf(
                ConsoleLogLine(999_001L, "[*] No server logs received yet from GET /api/stats.", LogStyle.MUTED)
            )
            2 -> logs
            else -> logs + serverConverted
        }
    }

    LaunchedEffect(combinedLines.size) {
        if (combinedLines.isNotEmpty()) {
            listState.animateScrollToItem(combinedLines.lastIndex)
        }
    }

    val statusBadgeText: String
    val statusBadgeColor: Color
    val statusBadgeBg: Color
    val statusBadgeBorder: Color

    when (serverConnectionState) {
        is ServerConnectionState.Connected -> {
            statusBadgeText = "${stringResource(R.string.mode_server_connected)} • ${serverConnectionState.latencyMs}ms"
            statusBadgeColor = palette.neonGreen
            statusBadgeBg = palette.runningPillBg
            statusBadgeBorder = palette.runningPillBorder
        }
        ServerConnectionState.Checking -> {
            statusBadgeText = "CHECKING..."
            statusBadgeColor = palette.neonCyan
            statusBadgeBg = palette.restartButtonBg
            statusBadgeBorder = palette.restartButtonBorder
        }
        is ServerConnectionState.Unreachable, ServerConnectionState.NotConfigured -> {
            statusBadgeText = stringResource(R.string.mode_server_offline)
            statusBadgeColor = palette.neonRose
            statusBadgeBg = palette.stopButtonBg
            statusBadgeBorder = palette.stopButtonBorder
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(palette.terminalWell)
            .border(
                width = 1.6.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        palette.neonCyan,
                        palette.neonPurple.copy(alpha = 0.85f),
                        palette.neonCyan.copy(alpha = 0.85f)
                    )
                ),
                shape = RoundedCornerShape(22.dp)
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Chrome Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.panelSurface)
                    .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TrafficDot(color = palette.neonRose)
                    Spacer(modifier = Modifier.width(6.dp))
                    TrafficDot(color = palette.neonAmber)
                    Spacer(modifier = Modifier.width(6.dp))
                    TrafficDot(color = palette.neonGreen)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.brand_console_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textSecondary,
                        letterSpacing = 1.2.sp
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(statusBadgeBg)
                            .border(1.dp, statusBadgeBorder, CircleShape)
                            .clickable(
                                role = Role.Button,
                                onClickLabel = stringResource(R.string.cd_server_settings),
                                onClick = onOpenBackendSetup
                            )
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .testTag("mode_status_badge")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Dns,
                            contentDescription = null,
                            tint = statusBadgeColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = statusBadgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusBadgeColor,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    IconButton(
                        onClick = onCopyLogs,
                        modifier = Modifier.testTag("copy_logs_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.cd_copy_logs),
                            tint = palette.neonCyanSoft,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    IconButton(
                        onClick = onOpenBackendSetup,
                        modifier = Modifier.testTag("backend_setup_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SettingsEthernet,
                            contentDescription = stringResource(R.string.cd_server_settings),
                            tint = palette.neonCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = palette.borderSubtle, thickness = 1.dp)

            // Quick-Controls Strip (All functional backend modules)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.headerGlass.copy(alpha = 0.7f))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DashboardChip(
                    icon = Icons.Rounded.Public,
                    label = "Region: ${selectedRegion.code}",
                    accent = palette.neonGreen,
                    onClick = onOpenBackendSetup,
                    tag = "chip_region"
                )
                DashboardChip(
                    icon = Icons.Rounded.Groups,
                    label = "Bots: ${bridgeStats?.totalOnline ?: 0}/${bridgeStats?.totalAccounts ?: 0}",
                    accent = palette.neonPurple,
                    onClick = { onOpenModulesTab(0) },
                    tag = "chip_teams"
                )
                DashboardChip(
                    icon = Icons.Rounded.AccountTree,
                    label = if (guildUid.isBlank()) "Guild: None" else "Guild: $guildUid",
                    accent = palette.neonCyan,
                    onClick = onOpenBackendSetup,
                    tag = "chip_guild"
                )
                DashboardChip(
                    icon = Icons.Rounded.EmojiEvents,
                    label = "Glory: ${bridgeStats?.totalGlory ?: 0}",
                    accent = palette.neonAmber,
                    onClick = { onOpenModulesTab(1) },
                    tag = "chip_glory"
                )
                DashboardChip(
                    icon = Icons.Rounded.AdminPanelSettings,
                    label = "Auth / Admin",
                    accent = palette.neonMagenta,
                    onClick = onOpenAuthAdmin,
                    tag = "chip_auth_admin"
                )
                DashboardChip(
                    icon = Icons.Rounded.Code,
                    label = "RUDP: $messageIdCount",
                    accent = palette.neonCyanSoft,
                    onClick = { onOpenModulesTab(2) },
                    tag = "chip_protocol"
                )
                DashboardChip(
                    icon = Icons.Rounded.DeleteSweep,
                    label = "Clear",
                    accent = palette.textSecondary,
                    onClick = onClearLogs,
                    tag = "chip_clear"
                )
            }

            // Live Telemetry & Stream Filter Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.panelSurface.copy(alpha = 0.65f))
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val statsSummary = if (bridgeStats != null) {
                    "Matches: ${bridgeStats.totalMatches} • Active: ${bridgeStats.totalActiveMatches} • ${bridgeStats.expPerHour} EXP/h"
                } else {
                    "Not polling — connect Python backend (:20000)"
                }
                Text(
                    text = statsSummary,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (bridgeStats != null) palette.neonGreen else palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("All", "Server", "Client").forEachIndexed { idx, label ->
                        val active = streamFilter == idx
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) palette.neonCyan.copy(alpha = 0.18f) else palette.elevatedWell)
                                .border(
                                    1.dp,
                                    if (active) palette.neonCyan else palette.borderSubtle,
                                    RoundedCornerShape(6.dp)
                                )
                                .clickable(role = Role.Tab) { streamFilter = idx }
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) palette.neonCyan else palette.textMuted,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }

            // Optional Live Notice Banner from /api/notices
            val activeNotice = notices.firstOrNull { it.active }
            if (activeNotice != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.neonAmber.copy(alpha = 0.12f))
                        .clickable(role = Role.Button, onClick = onOpenAuthAdmin)
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Icon(Icons.Rounded.Campaign, contentDescription = null, tint = palette.neonAmber, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${activeNotice.title}: ${activeNotice.message}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.neonAmber,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(color = palette.borderSubtle.copy(alpha = 0.6f), thickness = 1.dp)

            // Terminal Viewport
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_saiful_emblem_1796567204048),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(220.dp)
                        .align(Alignment.Center)
                        .alpha(0.08f)
                )

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("console_log_list"),
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = 10.dp,
                        bottom = 64.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(
                        items = combinedLines,
                        key = { it.id }
                    ) { line ->
                        ConsoleLogRow(line = line)
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = engineStatus == EngineStatus.RUNNING &&
                        (setupStage == SetupStage.AWAITING_REGION || setupStage == SetupStage.AWAITING_GUILD_UID),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 12.dp, end = 68.dp, bottom = 12.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        when (setupStage) {
                            SetupStage.AWAITING_REGION -> {
                                QuickPromptPill(
                                    text = "[1] Bangladesh (BD)",
                                    color = palette.neonGreen,
                                    onClick = { onQuickRegionSelect(Region.BANGLADESH) },
                                    tag = "quick_region_bd"
                                )
                                QuickPromptPill(
                                    text = "[2] India (IND)",
                                    color = palette.neonPurple,
                                    onClick = { onQuickRegionSelect(Region.INDIA) },
                                    tag = "quick_region_ind"
                                )
                            }
                            SetupStage.AWAITING_GUILD_UID -> {
                                QuickPromptPill(
                                    text = "Configure Guild / Create Team",
                                    color = palette.neonCyan,
                                    onClick = onOpenBackendSetup,
                                    tag = "quick_enter_guild"
                                )
                                if (guildUid.isNotBlank()) {
                                    QuickPromptPill(
                                        text = "Use $guildUid & Create Team",
                                        color = palette.neonGreen,
                                        onClick = onQuickCreateTeam,
                                        tag = "quick_create_team"
                                    )
                                }
                            }
                            else -> Unit
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(palette.panelSurface.copy(alpha = 0.92f))
                        .border(1.2.dp, palette.borderSubtle, CircleShape)
                        .clickable(
                            role = Role.Button,
                            onClickLabel = stringResource(R.string.cd_scroll_bottom),
                            onClick = {
                                if (combinedLines.isNotEmpty()) {
                                    coroutineScope.launch {
                                        listState.animateScrollToItem(combinedLines.lastIndex)
                                    }
                                }
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "SGP",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (serverConnectionState is ServerConnectionState.Connected) palette.neonGreen
                                    else palette.neonRose
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrafficDot(color: Color) {
    Box(
        modifier = Modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
private fun DashboardChip(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    tag: String
) {
    val palette = SaifulTheme.palette
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(palette.elevatedWell)
            .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp)
            .testTag(tag)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(13.dp))
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QuickPromptPill(
    text: String,
    color: Color,
    onClick: () -> Unit,
    tag: String
) {
    val palette = SaifulTheme.palette
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(palette.panelSurface.copy(alpha = 0.95f))
            .border(1.dp, color.copy(alpha = 0.75f), CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
            .testTag(tag)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun ConsoleLogRow(line: ConsoleLogLine) {
    val palette = SaifulTheme.palette
    val textColor = when (line.style) {
        LogStyle.MUTED -> palette.textMuted
        LogStyle.INFO_CYAN -> palette.neonCyanSoft
        LogStyle.SUCCESS_GREEN -> palette.neonGreen
        LogStyle.WARNING_AMBER -> palette.neonAmber
        LogStyle.ERROR_ROSE -> palette.neonRose
        LogStyle.PROMPT_BLUE -> palette.neonBlue
        LogStyle.BOX_BORDER -> palette.neonAmber
        LogStyle.BOX_TITLE -> palette.neonCyan
        LogStyle.BOX_OPTION_PRIMARY -> palette.neonGreen
        LogStyle.BOX_OPTION_SECONDARY -> palette.neonPurple
        LogStyle.PLAIN -> palette.textPrimary
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (line.showAccentBar) {
                    Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(textColor.copy(alpha = 0.06f))
                        .padding(vertical = 2.dp)
                } else {
                    Modifier
                }
            )
    ) {
        if (line.showAccentBar) {
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height(14.dp)
                    .background(textColor)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = line.text,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 11.5.sp,
                lineHeight = 16.sp
            ),
            color = textColor,
            maxLines = 4
        )
    }
}
