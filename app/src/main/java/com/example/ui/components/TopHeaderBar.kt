package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import com.example.domain.model.EngineStatus
import com.example.domain.model.ServerConnectionState
import com.example.ui.theme.SaifulTheme

@Composable
fun TopHeaderBar(
    engineStatus: EngineStatus,
    serverConnectionState: ServerConnectionState,
    formattedTimer: String,
    onVipClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = SaifulTheme.palette
    val isRunning = engineStatus == EngineStatus.RUNNING
    val isServerConnected = serverConnectionState is ServerConnectionState.Connected
    val infiniteTransition = rememberInfiniteTransition(label = "status_dot")
    val dotAlpha by infiniteTransition.animateFloat(
        initialValue = if (isRunning) 0.35f else 0.85f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot_alpha"
    )

    val pillBg by animateColorAsState(
        targetValue = when (engineStatus) {
            EngineStatus.RUNNING -> palette.runningPillBg
            EngineStatus.STOPPED -> palette.stopButtonBg
            else -> palette.elevatedWell
        },
        label = "pill_bg"
    )
    val pillBorder by animateColorAsState(
        targetValue = when (engineStatus) {
            EngineStatus.RUNNING -> palette.runningPillBorder
            EngineStatus.STOPPED -> palette.stopButtonBorder
            else -> palette.borderSubtle
        },
        label = "pill_border"
    )
    val statusDotColor = when (engineStatus) {
        EngineStatus.RUNNING -> palette.neonGreen.copy(alpha = dotAlpha)
        EngineStatus.STOPPED -> palette.neonRose
        else -> palette.neonCyan
    }
    val statusTextColor = when (engineStatus) {
        EngineStatus.RUNNING -> palette.neonGreen
        EngineStatus.STOPPED -> palette.neonRose
        else -> palette.textSecondary
    }
    val statusLabel = when (engineStatus) {
        EngineStatus.RUNNING -> "Running • $formattedTimer"
        EngineStatus.STOPPED -> "Stopped • $formattedTimer"
        EngineStatus.IDLE -> "Ready • $formattedTimer"
        EngineStatus.INITIALIZING -> "Init • $formattedTimer"
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(palette.headerGlass)
            .border(
                width = 1.4.dp,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        palette.neonCyan.copy(alpha = 0.85f),
                        palette.neonPurple.copy(alpha = 0.75f),
                        palette.neonCyan.copy(alpha = 0.65f)
                    )
                ),
                shape = RoundedCornerShape(22.dp)
            )
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Emblem + Brand Title + Connected/Offline Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .border(
                            width = 1.5.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(palette.neonCyan, palette.neonGreen)
                            ),
                            shape = CircleShape
                        )
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(palette.obsidianBg)
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_ff_ops_logo),
                        contentDescription = stringResource(R.string.cd_app_emblem),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = stringResource(R.string.brand_header),
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (isServerConnected) palette.runningPillBg else palette.stopButtonBg)
                            .border(
                                1.dp,
                                if (isServerConnected) palette.runningPillBorder else palette.stopButtonBorder,
                                CircleShape
                            )
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (isServerConnected) palette.neonGreen else palette.neonRose)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (isServerConnected) "Connected" else "Offline",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = if (isServerConnected) palette.neonGreen else palette.neonRose,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Right: VIP Badge + Running Timer Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(palette.obsidianBg)
                        .border(
                            width = 2.dp,
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    palette.neonCyan,
                                    palette.neonPurple,
                                    palette.neonMagenta,
                                    palette.neonAmber,
                                    palette.neonCyan
                                )
                            ),
                            shape = CircleShape
                        )
                        .clickable(
                            role = Role.Button,
                            onClickLabel = stringResource(R.string.cd_vip_badge),
                            onClick = onVipClick
                        )
                        .testTag("vip_badge_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = stringResource(R.string.cd_vip_badge),
                            tint = palette.neonAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "VIP",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = palette.textPrimary
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(pillBg)
                        .border(width = 1.dp, color = pillBorder, shape = CircleShape)
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                        .testTag("running_timer_pill")
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(statusDotColor)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = statusTextColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
