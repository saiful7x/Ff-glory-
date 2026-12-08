package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.PersonAddAlt1
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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
import com.example.domain.model.ClanSnapshot
import com.example.domain.model.ConsoleLogLine
import com.example.domain.model.LiveTeamGroup
import com.example.domain.model.NoticeItem
import com.example.domain.model.Region
import com.example.domain.model.ServerConnectionState
import com.example.domain.model.SetupStage
import com.example.ui.theme.SaifulTheme
import com.example.ui.viewmodel.ConsoleFormatters
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LiveConsoleCard(
    logs: List<ConsoleLogLine>,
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
    onToggleOverlay: () -> Unit,
    onOpenAuthAdmin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = SaifulTheme.palette
    val listState = rememberLazyListState()

    val isCreating = setupStage == SetupStage.CREATING_BOTS || bridgeStats?.progressState?.creating == true
    val showLiveSummary = setupStage == SetupStage.ACTIVE_SESSION || isCreating || liveTeams.isNotEmpty()

    val displayedLines: List<ConsoleLogLine> = remember(
        showLiveSummary,
        logs,
        serverConnectionState,
        selectedRegion,
        guildUid,
        rejoinEnabled,
        bridgeStats,
        liveTeams,
        liveClanInfo,
        isCreating,
        creationPercent,
        creationDoneCount,
        creationTotalCount,
        creationStageText
    ) {
        if (showLiveSummary) {
            ConsoleFormatters.buildLiveSummaryAsciiLines(
                connectionState = serverConnectionState,
                region = selectedRegion,
                guildUid = guildUid,
                rejoinEnabled = rejoinEnabled,
                stats = bridgeStats,
                liveTeams = liveTeams,
                liveClanInfo = liveClanInfo,
                isCreating = isCreating,
                creationPercent = creationPercent,
                creationDoneCount = creationDoneCount,
                creationTotalCount = creationTotalCount,
                creationStageText = creationStageText
            )
        } else {
            logs
        }
    }

    LaunchedEffect(displayedLines.size, showLiveSummary) {
        if (!showLiveSummary && displayedLines.isNotEmpty()) {
            listState.animateScrollToItem(displayedLines.lastIndex)
        }
    }

    val isConnected = serverConnectionState is ServerConnectionState.Connected
    val statusBadgeText = when (serverConnectionState) {
        is ServerConnectionState.Connected -> stringResource(R.string.mode_server_connected)
        ServerConnectionState.Checking -> "CHECKING"
        else -> stringResource(R.string.mode_server_offline)
    }
    val statusBadgeColor = when (serverConnectionState) {
        is ServerConnectionState.Connected -> palette.neonGreen
        ServerConnectionState.Checking -> palette.neonCyan
        else -> palette.neonRose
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
            // Top Chrome Bar matching screenshot (Dots + LIVE CONSOLE | ONLINE + Overlay + Auth/Admin)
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
                    Text(
                        text = statusBadgeText,
                        style = MaterialTheme.typography.labelMedium,
                        color = statusBadgeColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .testTag("mode_status_badge")
                    )

                    IconButton(
                        onClick = onToggleOverlay,
                        modifier = Modifier.testTag("floating_overlay_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PictureInPictureAlt,
                            contentDescription = "Toggle Display Floating Overlay",
                            tint = if (overlayActive) palette.neonGreen else palette.neonCyanSoft,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = onOpenAuthAdmin,
                        modifier = Modifier.testTag("auth_admin_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PersonAddAlt1,
                            contentDescription = "User Account and Admin Panel",
                            tint = palette.neonRose,
                            modifier = Modifier.size(21.dp)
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

            // Clean Dark Terminal Viewport (No watermark image, pure ASCII terminal lines)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("console_log_list"),
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = 10.dp,
                        bottom = 78.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    items(
                        items = displayedLines,
                        key = { it.id }
                    ) { line ->
                        ConsoleLogRow(line = line)
                    }
                }

                // Bottom-right Animated Glowing RGB Ring SGP Button (matches A9X ring in screenshot)
                GlowingSgpRingButton(
                    isConnected = isConnected,
                    overlayActive = overlayActive,
                    onClick = onToggleOverlay,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp)
                        .testTag("glowing_sgp_overlay_button")
                )
            }
        }
    }
}

@Composable
private fun GlowingSgpRingButton(
    isConnected: Boolean,
    overlayActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = SaifulTheme.palette
    val infiniteTransition = rememberInfiniteTransition(label = "sgp_ring_glow")
    val rotationDeg by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_rotation"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Box(
        modifier = modifier
            .size(62.dp)
            .clip(CircleShape)
            .clickable(
                role = Role.Button,
                onClickLabel = "Toggle Floating Display Overlay",
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            // Outer soft neon aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.neonCyan.copy(alpha = 0.42f * pulseAlpha),
                        palette.neonMagenta.copy(alpha = 0.25f * pulseAlpha),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )

            // Dark center core
            drawCircle(
                color = palette.panelSurface,
                radius = radius - 6.dp.toPx(),
                center = center
            )

            // Rotating rainbow neon lighting ring
            rotate(degrees = rotationDeg, pivot = center) {
                val ringRadius = radius - 5.dp.toPx()
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            palette.neonCyan,
                            palette.neonPurple,
                            palette.neonMagenta,
                            palette.neonAmber,
                            palette.neonGreen,
                            palette.neonCyan
                        ),
                        center = center
                    ),
                    radius = ringRadius,
                    center = center,
                    style = Stroke(width = 3.8.dp.toPx(), cap = StrokeCap.Round)
                )

                // Bright lighting spark dots on ring
                val rad1 = Math.toRadians(0.0)
                val rad2 = Math.toRadians(180.0)
                drawCircle(
                    color = Color.White.copy(alpha = 0.9f),
                    radius = 2.4.dp.toPx(),
                    center = Offset(
                        center.x + (ringRadius * cos(rad1)).toFloat(),
                        center.y + (ringRadius * sin(rad1)).toFloat()
                    )
                )
                drawCircle(
                    color = palette.neonCyan,
                    radius = 2.4.dp.toPx(),
                    center = Offset(
                        center.x + (ringRadius * cos(rad2)).toFloat(),
                        center.y + (ringRadius * sin(rad2)).toFloat()
                    )
                )
            }
        }

        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(palette.obsidianBg),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(R.drawable.ic_ff_ops_logo),
                contentDescription = stringResource(R.string.cd_app_emblem),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 6.dp)
                .size(8.dp)
                .clip(CircleShape)
                .background(palette.obsidianBg)
                .padding(1.5.dp)
                .clip(CircleShape)
                .background(
                    when {
                        overlayActive -> palette.neonCyan.copy(alpha = pulseAlpha)
                        isConnected -> palette.neonGreen.copy(alpha = pulseAlpha)
                        else -> palette.neonRose
                    }
                )
        )
    }
}
