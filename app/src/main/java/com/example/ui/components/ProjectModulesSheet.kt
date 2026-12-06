package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.model.BridgeStatsSnapshot
import com.example.domain.model.ClanSnapshot
import com.example.domain.model.DeviceProfile
import com.example.domain.model.DiagnosticItem
import com.example.domain.model.GlorySnapshot
import com.example.domain.model.LiveBotAccount
import com.example.domain.model.LiveTeamGroup
import com.example.domain.model.ProtobufSchemaSummary
import com.example.domain.model.Region
import com.example.domain.model.RudPMessageEntry
import com.example.domain.model.ServerConnectionState
import com.example.ui.theme.SaifulTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectModulesSheet(
    initialTab: Int,
    connectionState: ServerConnectionState,
    selectedRegion: Region,
    guildUid: String,
    bridgeStats: BridgeStatsSnapshot?,
    liveTeams: List<LiveTeamGroup>,
    liveClanInfo: ClanSnapshot?,
    archiveGlorySnapshot: GlorySnapshot,
    archiveClanSnapshots: List<ClanSnapshot>,
    deviceProfiles: List<DeviceProfile>,
    messageIdEntries: List<RudPMessageEntry>,
    protobufSchemas: List<ProtobufSchemaSummary>,
    diagnostics: List<DiagnosticItem>,
    isBusy: Boolean,
    onRefreshBackend: () -> Unit,
    onPauseBot: (String) -> Unit,
    onRefreshBot: (String) -> Unit,
    onRestartBot: (String) -> Unit,
    onDeleteBot: (String, String) -> Unit,
    onDeleteTeam: (String) -> Unit,
    onFetchClanInfo: (String, String) -> Unit,
    onCopyStartupCmd: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = SaifulTheme.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 3)) }
    val tabs = listOf("Teams & Bots", "Clan Info", "Protocol / Devices", "Backend Guide")
    val isConnected = connectionState is ServerConnectionState.Connected

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.panelSurface,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(palette.elevatedWell)
                        .border(1.5.dp, palette.neonAmber, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = palette.neonAmber,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "SAIFUL BACKEND CONTROL & MODULES",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.neonCyan
                    )
                    val subtitle = when (connectionState) {
                        is ServerConnectionState.Connected -> "ONLINE • ${connectionState.endpoint} (${connectionState.latencyMs}ms)"
                        ServerConnectionState.Checking -> "Checking Python backend..."
                        is ServerConnectionState.Unreachable -> "OFFLINE • ${connectionState.reason}"
                        ServerConnectionState.NotConfigured -> "OFFLINE • Server URL not set"
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isConnected) palette.neonGreen else palette.neonRose
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tabs.forEachIndexed { index, title ->
                    val selected = selectedTab == index
                    val accent = when (index) {
                        0 -> palette.neonGreen
                        1 -> palette.neonCyan
                        2 -> palette.neonPurple
                        else -> palette.neonAmber
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (selected) accent.copy(alpha = 0.18f) else palette.elevatedWell)
                            .border(
                                width = if (selected) 1.4.dp else 1.dp,
                                color = if (selected) accent else palette.borderSubtle,
                                shape = CircleShape
                            )
                            .clickable(role = Role.Tab) { selectedTab = index }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("modules_tab_$index")
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) accent else palette.textSecondary,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            HorizontalDivider(color = palette.borderSubtle)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 260.dp, max = 470.dp)
            ) {
                when (selectedTab) {
                    0 -> LiveTeamsAndBotsTab(
                        isConnected = isConnected,
                        bridgeStats = bridgeStats,
                        liveTeams = liveTeams,
                        isBusy = isBusy,
                        onRefreshBackend = onRefreshBackend,
                        onPauseBot = onPauseBot,
                        onRefreshBot = onRefreshBot,
                        onRestartBot = onRestartBot,
                        onDeleteBot = onDeleteBot,
                        onDeleteTeam = onDeleteTeam
                    )
                    1 -> LiveClanAndArchiveTab(
                        isConnected = isConnected,
                        selectedRegion = selectedRegion,
                        defaultClanId = guildUid,
                        liveClanInfo = liveClanInfo,
                        archiveGlorySnapshot = archiveGlorySnapshot,
                        archiveClanSnapshots = archiveClanSnapshots,
                        isBusy = isBusy,
                        onFetchClanInfo = onFetchClanInfo
                    )
                    2 -> ProtocolAndDevicesTab(
                        deviceProfiles = deviceProfiles,
                        messageIdEntries = messageIdEntries,
                        protobufSchemas = protobufSchemas
                    )
                    else -> BackendGuideAndAuditTab(
                        diagnostics = diagnostics,
                        onCopyStartupCmd = onCopyStartupCmd
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveTeamsAndBotsTab(
    isConnected: Boolean,
    bridgeStats: BridgeStatsSnapshot?,
    liveTeams: List<LiveTeamGroup>,
    isBusy: Boolean,
    onRefreshBackend: () -> Unit,
    onPauseBot: (String) -> Unit,
    onRefreshBot: (String) -> Unit,
    onRestartBot: (String) -> Unit,
    onDeleteBot: (String, String) -> Unit,
    onDeleteTeam: (String) -> Unit
) {
    val palette = SaifulTheme.palette
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Online: ${bridgeStats?.totalOnline ?: 0}/${bridgeStats?.totalAccounts ?: 0} • Active Matches: ${bridgeStats?.totalActiveMatches ?: 0}",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.neonGreen
                )
                Text(
                    text = "Total Matches: ${bridgeStats?.totalMatches ?: 0} • EXP/h: ${bridgeStats?.expPerHour ?: 0} • Glory: ${bridgeStats?.totalGlory ?: 0}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
            }
            Button(
                onClick = onRefreshBackend,
                enabled = isConnected && !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = palette.neonCyan, contentColor = palette.obsidianBg),
                modifier = Modifier.height(40.dp).testTag("refresh_stats_button")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh /api/stats", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Sync", fontWeight = FontWeight.Bold)
            }
        }

        if (!isConnected) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.stopButtonBg)
                    .border(1.dp, palette.stopButtonBorder, RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Text(
                    text = "Python backend is OFFLINE. Open Backend Setup (header server icon) and connect to port 20000 to manage live teams and bots.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.neonRose
                )
            }
            return@Column
        }

        val allAccounts = bridgeStats?.accounts.orEmpty()
        if (liveTeams.isEmpty() && allAccounts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.terminalWell)
                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Text(
                    text = "Connected, but no active bots/teams returned by /api/teams or /api/stats. Use Backend Setup -> Create Team or `create 4`.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(liveTeams, key = { it.groupId }) { team ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.terminalWell)
                            .border(1.dp, palette.neonCyan.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Groups, contentDescription = null, tint = palette.neonCyan, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("${team.clanName.ifBlank { "Squad" }} (${team.groupId})", style = MaterialTheme.typography.titleSmall, color = palette.neonCyan)
                                }
                                Text(
                                    "Clan ${team.clanId} • ${team.region} • Alive ${team.aliveBots}/${team.bots.size} • Glory +${team.groupGloryGained}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                            }
                            IconButton(onClick = { onDeleteTeam(team.groupId) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete team ${team.groupId}", tint = palette.neonRose)
                            }
                        }

                        team.bots.forEach { bot ->
                            BotAccountControlRow(
                                bot = bot,
                                onPause = { onPauseBot(bot.uid) },
                                onRefresh = { onRefreshBot(bot.uid) },
                                onRestart = { onRestartBot(bot.uid) },
                                onDelete = { onDeleteBot(bot.uid, bot.authUid) }
                            )
                        }
                    }
                }

                if (liveTeams.isEmpty()) {
                    items(allAccounts, key = { it.uid }) { bot ->
                        BotAccountControlRow(
                            bot = bot,
                            onPause = { onPauseBot(bot.uid) },
                            onRefresh = { onRefreshBot(bot.uid) },
                            onRestart = { onRestartBot(bot.uid) },
                            onDelete = { onDeleteBot(bot.uid, bot.authUid) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BotAccountControlRow(
    bot: LiveBotAccount,
    onPause: () -> Unit,
    onRefresh: () -> Unit,
    onRestart: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = SaifulTheme.palette
    val statusColor = when {
        bot.isPaused -> palette.neonAmber
        bot.status.equals("ONLINE", ignoreCase = true) || bot.status.equals("IN MATCH", ignoreCase = true) -> palette.neonGreen
        else -> palette.neonCyanSoft
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(palette.elevatedWell)
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("${bot.nickname} (${bot.uid})", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
            Text(
                "${if (bot.isPaused) "PAUSED" else bot.status} • Lv.${bot.level} • M:${bot.matchesPlayed} • +${bot.gainedExp} EXP",
                style = MaterialTheme.typography.labelSmall,
                color = statusColor
            )
        }
        Row {
            IconButton(onClick = onPause, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = if (bot.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    contentDescription = if (bot.isPaused) "Resume ${bot.uid}" else "Pause ${bot.uid}",
                    tint = palette.neonAmber,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = onRefresh, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh ${bot.uid}", tint = palette.neonCyan, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onRestart, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = "Restart ${bot.uid}", tint = palette.neonGreen, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete ${bot.uid}", tint = palette.neonRose, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun LiveClanAndArchiveTab(
    isConnected: Boolean,
    selectedRegion: Region,
    defaultClanId: String,
    liveClanInfo: ClanSnapshot?,
    archiveGlorySnapshot: GlorySnapshot,
    archiveClanSnapshots: List<ClanSnapshot>,
    isBusy: Boolean,
    onFetchClanInfo: (String, String) -> Unit
) {
    val palette = SaifulTheme.palette
    var clanQuery by remember(defaultClanId) { mutableStateOf(defaultClanId.ifBlank { "3101807266" }) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Live Clan Query (GET /api/clan/info)", style = MaterialTheme.typography.titleSmall, color = palette.neonCyan)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = clanQuery,
                onValueChange = { if (it.all { ch -> ch.isDigit() } && it.length <= 12) clanQuery = it },
                label = { Text("Clan UID (${selectedRegion.code})") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.neonCyan,
                    unfocusedBorderColor = palette.borderSubtle,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                ),
                modifier = Modifier.weight(1f).testTag("clan_query_input")
            )
            Button(
                onClick = { onFetchClanInfo(clanQuery, selectedRegion.code) },
                enabled = isConnected && clanQuery.isNotBlank() && !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = palette.neonCyan, contentColor = palette.obsidianBg),
                modifier = Modifier.height(52.dp).testTag("fetch_clan_button")
            ) {
                Text("Fetch", fontWeight = FontWeight.Bold)
            }
        }

        if (liveClanInfo != null) {
            ClanSnapshotCard(clan = liveClanInfo, badge = "LIVE FROM SERVER", isLive = true)
        }

        HorizontalDivider(color = palette.borderSubtle)

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = palette.neonAmber, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "READ-ONLY ARCHIVE (glory.json = ${archiveGlorySnapshot.glory} @ ${archiveGlorySnapshot.updatedAt})",
                style = MaterialTheme.typography.labelMedium,
                color = palette.neonAmber
            )
        }

        archiveClanSnapshots.forEach { clan ->
            ClanSnapshotCard(clan = clan, badge = "READ-ONLY SNAPSHOT", isLive = false)
        }
    }
}

@Composable
private fun ClanSnapshotCard(clan: ClanSnapshot, badge: String, isLive: Boolean) {
    val palette = SaifulTheme.palette
    val accent = if (isLive) palette.neonGreen else palette.neonAmber
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.elevatedWell)
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("${clan.clanName} (${clan.clanId})", style = MaterialTheme.typography.titleSmall, color = palette.neonCyan)
            Text(badge, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
        }
        Text(
            "${clan.region} • Lv.${clan.level} • Members ${clan.memberCount}/${clan.capacity} • Honor ${clan.honorPoints}",
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary
        )
        Text(
            "Total Glory: ${clan.totalGlory} (+${clan.totalGained}) • Weekly: ${clan.weeklyGlory}",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.neonGreen
        )
        if (clan.slogan.isNotBlank()) {
            Text("Slogan: ${clan.slogan}", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
        }
        clan.history.takeLast(4).forEach { pt ->
            Text("  ${pt.timeLabel}: Total ${pt.totalGlory} | Weekly ${pt.weeklyGlory} (+${pt.totalGained})", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
        }
    }
}
