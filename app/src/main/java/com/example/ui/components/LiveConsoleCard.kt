package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.BridgeStatsSnapshot
import com.example.domain.model.ClanSnapshot
import com.example.domain.model.FirebaseSyncState
import com.example.domain.model.LiveTeamGroup
import com.example.domain.model.NoticeItem
import com.example.domain.model.Region
import com.example.domain.model.ServerConnectionState
import com.example.domain.model.SetupStage
import com.example.ui.theme.SaifulTheme

@Composable
fun LiveConsoleCard(
    bridgeStats: BridgeStatsSnapshot?,
    liveTeams: List<LiveTeamGroup>,
    liveClanInfo: ClanSnapshot?,
    notices: List<NoticeItem>,
    setupStage: SetupStage,
    selectedRegion: Region,
    guildUid: String,
    rejoinEnabled: Boolean,
    creationPercent: Int,
    creationDoneCount: Int,
    creationTotalCount: Int,
    creationStageText: String,
    overlayActive: Boolean,
    serverConnectionState: ServerConnectionState,
    firebaseSyncState: FirebaseSyncState,
    onSelectBotCountStep: (Int) -> Unit,
    onSelectRejoinStep: (Boolean) -> Unit,
    onConfirmGuildStep: (String) -> Unit,
    onSelectRegion: (Region) -> Unit,
    onToggleOverlay: () -> Unit,
    onOpenAuthAdmin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = SaifulTheme.palette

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
            // Minimal Clean Top Chrome Bar (No All/Server/Client, No Quick-Chips Strip)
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
                        text = "SUMMARY",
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
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                            .testTag("mode_status_badge")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Dns,
                            contentDescription = null,
                            tint = statusBadgeColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = statusBadgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusBadgeColor,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    IconButton(
                        onClick = onToggleOverlay,
                        modifier = Modifier.testTag("floating_overlay_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PictureInPictureAlt,
                            contentDescription = "Toggle Floating Display Overlay",
                            tint = if (overlayActive) palette.neonGreen else palette.neonCyanSoft,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = onOpenAuthAdmin,
                        modifier = Modifier.testTag("auth_admin_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = "Auth and Admin Panel",
                            tint = palette.neonMagenta,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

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

            HorizontalDivider(color = palette.borderSubtle.copy(alpha = 0.7f), thickness = 1.dp)

            // Main Viewport: Step-by-Step Interactive Wizard OR Clean Summary Dashboard (No watermark image)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (setupStage) {
                    SetupStage.AWAITING_BOT_COUNT -> {
                        StepBotSelectView(
                            selectedRegion = selectedRegion,
                            onSelectBots = onSelectBotCountStep,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    SetupStage.AWAITING_REJOIN -> {
                        StepRejoinSelectView(
                            onSelectRejoin = onSelectRejoinStep,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    SetupStage.AWAITING_GUILD_UID -> {
                        StepGuildInputView(
                            initialGuildUid = guildUid,
                            onConfirmGuild = onConfirmGuildStep,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    else -> {
                        LiveDashboardBox(
                            connectionState = serverConnectionState,
                            firebaseSyncState = firebaseSyncState,
                            selectedRegion = selectedRegion,
                            guildUid = guildUid,
                            rejoinEnabled = rejoinEnabled,
                            setupStage = setupStage,
                            creationPercent = creationPercent,
                            creationDoneCount = creationDoneCount,
                            creationTotalCount = creationTotalCount,
                            creationStageText = creationStageText,
                            bridgeStats = bridgeStats,
                            liveTeams = liveTeams,
                            liveClanInfo = liveClanInfo,
                            onSelectRegion = onSelectRegion,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StepBotSelectView(
    selectedRegion: Region,
    onSelectBots: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = SaifulTheme.palette
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.SmartToy, contentDescription = null, tint = palette.neonCyan)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "STEP 1 / 3 • SELECT BOT COUNT",
                style = MaterialTheme.typography.titleMedium,
                color = palette.neonCyan,
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            text = "Region: ${selectedRegion.displayName} — Select how many bots to create (25% progress per bot):",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(
                1 to "1 Bot (25% / bot)",
                2 to "2 Bots (Duo)",
                3 to "3 Bots (Trio)",
                4 to "4 Bots (Full Squad)"
            ).forEach { (count, title) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.panelSurface)
                        .border(1.3.dp, palette.neonCyan.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                        .clickable(role = Role.Button) { onSelectBots(count) }
                        .padding(horizontal = 16.dp)
                        .testTag("step_bot_count_$count")
                ) {
                    Text(
                        text = "[$count] $title",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.neonGreen,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Select →",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.neonCyan
                    )
                }
            }
        }
    }
}

@Composable
private fun StepRejoinSelectView(
    onSelectRejoin: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = SaifulTheme.palette
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Autorenew, contentDescription = null, tint = palette.neonAmber)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "STEP 2 / 3 • AUTO REJOIN MODE",
                style = MaterialTheme.typography.titleMedium,
                color = palette.neonAmber,
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            text = "Choose whether bots should automatically rejoin matches:",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(palette.neonGreen.copy(alpha = 0.12f))
                .border(1.5.dp, palette.neonGreen, RoundedCornerShape(14.dp))
                .clickable(role = Role.Button) { onSelectRejoin(true) }
                .padding(horizontal = 16.dp)
                .testTag("step_rejoin_on")
        ) {
            Text("[1] Rejoin ON", style = MaterialTheme.typography.titleSmall, color = palette.neonGreen, fontWeight = FontWeight.Bold)
            Text("Auto Rejoin Enabled →", style = MaterialTheme.typography.labelSmall, color = palette.neonGreen)
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(palette.neonRose.copy(alpha = 0.1f))
                .border(1.5.dp, palette.neonRose, RoundedCornerShape(14.dp))
                .clickable(role = Role.Button) { onSelectRejoin(false) }
                .padding(horizontal = 16.dp)
                .testTag("step_rejoin_off")
        ) {
            Text("[2] Rejoin OFF", style = MaterialTheme.typography.titleSmall, color = palette.neonRose, fontWeight = FontWeight.Bold)
            Text("Single Run →", style = MaterialTheme.typography.labelSmall, color = palette.neonRose)
        }
    }
}

@Composable
private fun StepGuildInputView(
    initialGuildUid: String,
    onConfirmGuild: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = SaifulTheme.palette
    var guildText by remember(initialGuildUid) { mutableStateOf(initialGuildUid) }
    val valid = guildText.length in 5..12 && guildText.all { it.isDigit() }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "STEP 3 / 3 • ENTER GUILD / CLAN UID",
            style = MaterialTheme.typography.titleMedium,
            color = palette.neonPurple,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Enter your numeric Guild UID (5–12 digits), then tap Create & Launch:",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary
        )
        OutlinedTextField(
            value = guildText,
            onValueChange = { v -> if (v.all { it.isDigit() } && v.length <= 12) guildText = v },
            label = { Text("Guild UID") },
            placeholder = { Text("e.g. 3108065184") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = palette.neonCyan,
                unfocusedBorderColor = palette.borderSubtle,
                focusedLabelColor = palette.neonCyan,
                focusedTextColor = palette.textPrimary,
                unfocusedTextColor = palette.textPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("step_guild_uid_input")
        )
        Button(
            onClick = { onConfirmGuild(guildText) },
            enabled = valid,
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.neonGreen,
                contentColor = palette.obsidianBg,
                disabledContainerColor = palette.elevatedWell,
                disabledContentColor = palette.textMuted
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("step_guild_confirm_button")
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Final & Create Bots", fontWeight = FontWeight.Bold)
        }
    }
}
