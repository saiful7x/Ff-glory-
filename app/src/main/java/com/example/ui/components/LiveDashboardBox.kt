package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.BridgeStatsSnapshot
import com.example.domain.model.ClanSnapshot
import com.example.domain.model.FirebaseSyncState
import com.example.domain.model.LiveTeamGroup
import com.example.domain.model.Region
import com.example.domain.model.ServerConnectionState
import com.example.domain.model.SetupStage
import com.example.ui.theme.SaifulTheme
import java.util.Locale

@Composable
fun LiveDashboardBox(
    connectionState: ServerConnectionState,
    firebaseSyncState: FirebaseSyncState,
    selectedRegion: Region,
    guildUid: String,
    rejoinEnabled: Boolean,
    setupStage: SetupStage,
    creationPercent: Int,
    creationDoneCount: Int,
    creationTotalCount: Int,
    creationStageText: String,
    bridgeStats: BridgeStatsSnapshot?,
    liveTeams: List<LiveTeamGroup>,
    liveClanInfo: ClanSnapshot?,
    onSelectRegion: (Region) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = SaifulTheme.palette
    val isConnected = connectionState is ServerConnectionState.Connected
    val uptimeLabel = formatHms(bridgeStats?.uptimeSec ?: 0)
    val resolvedGuild = guildUid.ifBlank {
        liveTeams.firstOrNull()?.clanId?.takeIf { it.isNotBlank() }
            ?: bridgeStats?.accounts?.firstOrNull()?.clanId?.takeIf { it.isNotBlank() }
            ?: "Not Set"
    }
    val realTimeGlory = maxOf(
        bridgeStats?.totalGlory ?: 0,
        liveClanInfo?.totalGlory ?: 0,
        liveTeams.sumOf { it.groupGlory }
    )
    val gloryGained = maxOf(
        liveClanInfo?.totalGained ?: 0,
        liveTeams.sumOf { it.groupGloryGained }
    )

    val prog = bridgeStats?.progressState
    val isCreating = setupStage == SetupStage.CREATING_BOTS || (prog != null && prog.creating)
    val displayDone = if (prog != null && prog.creating) prog.done else creationDoneCount
    val displayTotal = (if (prog != null && prog.creating && prog.total > 0) prog.total else creationTotalCount).coerceAtLeast(1)
    val displayPercent = creationPercent.coerceIn(0, 100)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Real-Time Bot Creation Loading Card (25% per bot -> 100%)
        if (isCreating) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.panelSurface)
                    .border(1.4.dp, palette.neonGreen.copy(alpha = 0.8f), RoundedCornerShape(12.dp))
                    .padding(12.dp)
                    .testTag("bot_creation_loading_card"),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CREATING BOTS ($displayDone / $displayTotal)",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.neonCyan,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$displayPercent%",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.neonGreen,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("bot_creation_percent_text")
                    )
                }
                LinearProgressIndicator(
                    progress = { displayPercent / 100f },
                    color = palette.neonGreen,
                    trackColor = palette.elevatedWell,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
                Text(
                    text = creationStageText.ifBlank { prog?.stageText ?: "Launching bots..." },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.neonAmber
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(palette.obsidianBg.copy(alpha = 0.78f))
                .border(1.2.dp, palette.neonCyan.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                .testTag("vip_engine_dashboard_box")
        ) {
            // Section 1: Summary Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SAIFUL BR GLORY • SUMMARY",
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.5.sp),
                        color = palette.neonCyan,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Region.entries.forEach { region ->
                            val selected = region == selectedRegion
                            val accent = if (region == Region.BANGLADESH) palette.neonGreen else palette.neonPurple
                            Text(
                                text = region.code,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) accent else palette.textMuted,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (selected) accent.copy(alpha = 0.16f) else palette.elevatedWell)
                                    .border(1.dp, if (selected) accent else palette.borderSubtle, RoundedCornerShape(6.dp))
                                    .clickable(role = Role.Button) { onSelectRegion(region) }
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                                    .testTag("summary_region_${region.code.lowercase()}")
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    LabelVal("Region", selectedRegion.code, palette.neonCyanSoft)
                    Text("|", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                    LabelVal("Up", uptimeLabel, palette.textPrimary)
                    Text("|", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                    Text(
                        text = if (isConnected) "ONLINE" else "OFFLINE",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isConnected) palette.neonGreen else palette.neonRose,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    LabelVal("Guild", resolvedGuild, palette.neonAmber)
                    LabelVal("Rejoin", if (rejoinEnabled) "ON" else "OFF", if (rejoinEnabled) palette.neonGreen else palette.neonRose)
                }
            }

            BoxDivider()

            // Section 2: REAL-TIME GLORY & LIVE SUMMARY
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "REAL-TIME GLORY & SUMMARY",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.neonAmber,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.neonGreen.copy(alpha = 0.08f))
                        .border(1.dp, palette.neonGreen.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = liveClanInfo?.clanName?.takeIf { it.isNotBlank() } ?: "Real-Time Guild Glory",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                        Text(
                            text = "$realTimeGlory Glory",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.neonGreen,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("realtime_glory_value")
                        )
                    }
                    Text(
                        text = if (gloryGained > 0) "+$gloryGained Gained" else if (isConnected) "Live" else "Offline",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (gloryGained > 0) palette.neonAmber else palette.neonCyanSoft,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (!isConnected || bridgeStats == null) {
                    Text(
                        text = "  Server Offline — Waiting for active server",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.neonRose,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                } else {
                    SummaryMetricRow(
                        label = "Online Bots    ",
                        value = "${bridgeStats.totalOnline} / ${bridgeStats.totalAccounts}",
                        valueColor = if (bridgeStats.totalOnline > 0) palette.neonGreen else palette.neonAmber
                    )
                    SummaryMetricRow(
                        label = "Active Squads  ",
                        value = "${liveTeams.size}",
                        valueColor = palette.neonCyanSoft
                    )
                    SummaryMetricRow(
                        label = "Match Started  ",
                        value = "${bridgeStats.totalMatchesStarted}",
                        valueColor = palette.neonCyanSoft
                    )
                    SummaryMetricRow(
                        label = "Match Complete ",
                        value = "${bridgeStats.totalMatches} (Active: ${bridgeStats.totalActiveMatches})",
                        valueColor = palette.neonGreen
                    )
                    SummaryMetricRow(
                        label = "EXP Gained     ",
                        value = "+${bridgeStats.totalExpGained} (${bridgeStats.expPerHour}/h)",
                        valueColor = palette.neonPurple
                    )
                }
            }

            BoxDivider()

            // Section 3: SQUAD ACTIVITY
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "SQUAD ACTIVITY",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.neonAmber,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                if (liveTeams.isEmpty()) {
                    Text(
                        text = if (isConnected) "  Tap START below to configure Bots -> Rejoin -> Guild" else "  Waiting for backend connection...",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                } else {
                    liveTeams.forEachIndexed { idx, team ->
                        Text(
                            text = "  [${team.groupId.ifBlank { "SQUAD_${idx + 1}" }}]",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.neonCyan,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.padding(start = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LabelVal("On", "${team.aliveBots}/${team.bots.size}", palette.neonGreen)
                            LabelVal("Act", "${team.activeMatches}", palette.neonCyanSoft)
                            LabelVal("Mat", "${team.matchesPlayed}", palette.neonAmber)
                            LabelVal("Glory", "${team.groupGlory} (+${team.groupGloryGained})", palette.neonGreen)
                        }
                    }
                }
            }

            BoxDivider()

            // Section 4: BOTS LIVE STATUS
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "BOTS LIVE STATUS",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.neonAmber,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                val bots = bridgeStats?.accounts.orEmpty()
                if (bots.isEmpty()) {
                    Text(
                        text = if (isConnected) "  No bots running yet" else "  Offline — no live bots",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                } else {
                    bots.forEachIndexed { idx, bot ->
                        val statusLabel = if (bot.isPaused) "PAUSED" else bot.status.uppercase(Locale.US)
                        val statusColor = when {
                            bot.isPaused -> palette.neonAmber
                            statusLabel.contains("ONLINE") || statusLabel.contains("MATCH") -> palette.neonGreen
                            statusLabel.contains("ERR") || statusLabel.contains("FAIL") -> palette.neonRose
                            else -> palette.neonCyanSoft
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${idx + 1}. ", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                            Text(
                                text = bot.uid,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textPrimary,
                                modifier = Modifier.width(96.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Lv${bot.level}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.neonAmber,
                                modifier = Modifier.width(38.dp)
                            )
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = statusColor,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            BoxDivider()

            // Section 5: Real Server & Firebase Sync Status Footer (No logs toggle)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LabelVal("Live Sync", if (isConnected) "Active" else "Offline", if (isConnected) palette.neonGreen else palette.neonRose)
                val fbLabel = when (firebaseSyncState) {
                    is FirebaseSyncState.Connected -> "Firebase: Online"
                    FirebaseSyncState.Syncing -> "Firebase: Syncing"
                    is FirebaseSyncState.Error -> "Firebase: Retry"
                    FirebaseSyncState.Idle -> "Firebase: Ready"
                }
                val fbColor = when (firebaseSyncState) {
                    is FirebaseSyncState.Connected -> palette.neonCyan
                    is FirebaseSyncState.Error -> palette.neonRose
                    else -> palette.textSecondary
                }
                Text(text = fbLabel, style = MaterialTheme.typography.labelSmall, color = fbColor, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun BoxDivider() {
    HorizontalDivider(
        color = SaifulTheme.palette.neonCyan.copy(alpha = 0.4f),
        thickness = 1.dp
    )
}

@Composable
private fun LabelVal(label: String, value: String, valueColor: Color) {
    val palette = SaifulTheme.palette
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text = "$label: ", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        Text(text = value, style = MaterialTheme.typography.bodySmall, color = valueColor, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SummaryMetricRow(label: String, value: String, valueColor: Color) {
    val palette = SaifulTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = "$label: ", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        Text(text = value, style = MaterialTheme.typography.bodySmall, color = valueColor, fontWeight = FontWeight.Bold)
    }
}

private fun formatHms(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val hrs = safe / 3600
    val mins = (safe % 3600) / 60
    val secs = safe % 60
    return String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
}
