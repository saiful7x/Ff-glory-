package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import com.example.domain.model.LiveTeamGroup
import com.example.domain.model.Region
import com.example.domain.model.ServerConnectionState
import com.example.ui.theme.SaifulTheme
import java.util.Locale

@Composable
fun LiveDashboardBox(
    connectionState: ServerConnectionState,
    selectedRegion: Region,
    guildUid: String,
    bridgeStats: BridgeStatsSnapshot?,
    liveTeams: List<LiveTeamGroup>,
    onShowLogsClick: () -> Unit,
    onOpenBackendSetup: () -> Unit,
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

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(palette.obsidianBg.copy(alpha = 0.72f))
                .border(1.2.dp, palette.neonCyan.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                .testTag("vip_engine_dashboard_box")
        ) {
            // Section 1: Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "SAIFUL BR GLORY • VIP ENGINE",
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.5.sp),
                    color = palette.neonCyan,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                LabelVal("Guild ", resolvedGuild, palette.neonAmber)
            }

            BoxDivider()

            // Section 2: LIVE SUMMARY
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "LIVE SUMMARY",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.neonAmber,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                if (!isConnected || bridgeStats == null) {
                    Text(
                        text = "  Backend Offline — Tap Connect (:20000) to stream live stats",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.neonRose,
                        modifier = Modifier.clickable(role = Role.Button, onClick = onOpenBackendSetup)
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
                        label = "Total Glory    ",
                        value = "${bridgeStats.totalGlory}",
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
                val prog = bridgeStats?.progressState
                if (prog != null && prog.creating) {
                    Text(
                        text = "  [CREATING] Step ${prog.step} • ${prog.done}/${prog.total}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.neonCyan
                    )
                    Text(
                        text = "  Now: ${prog.stageText}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.neonAmber
                    )
                }
                if (liveTeams.isEmpty()) {
                    Text(
                        text = if (isConnected) "  No active squads yet (tap Backend Setup -> Create Team)" else "  Waiting for backend connection...",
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
                            LabelVal("Glory", "+${team.groupGloryGained}", palette.neonGreen)
                        }
                        Text(
                            text = "  Now: ${team.clanName.ifBlank { "Clan ${team.clanId}" }} (${team.region})",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.neonAmber
                        )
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
                        text = if (isConnected) "  No bots loaded on server" else "  Offline — no live bots",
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
                            Text(
                                text = "${idx + 1}. ",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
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

            // Section 5: Footer Sync & Logs Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onShowLogsClick)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("dashboard_logs_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LabelVal("Live Sync", if (isConnected) "2.5s" else "Paused", palette.neonGreen)
                Text("|", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                LabelVal("Logs", "Hidden (Tap to View)", palette.neonCyanSoft)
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
        Text(
            text = "$label: ",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = valueColor,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SummaryMetricRow(label: String, value: String, valueColor: Color) {
    val palette = SaifulTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$label: ",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = valueColor,
            fontWeight = FontWeight.Bold
        )
    }
}

private fun formatHms(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val hrs = safe / 3600
    val mins = (safe % 3600) / 60
    val secs = safe % 60
    return String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
}
