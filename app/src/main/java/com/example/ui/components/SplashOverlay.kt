package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.SaifulTheme

@Composable
fun SplashOverlay(
    visible: Boolean,
    progressPercent: Int,
    stepLabel: String,
    stepCount: String,
    modifier: Modifier = Modifier
) {
    val palette = SaifulTheme.palette
    val animatedProgress by animateFloatAsState(
        targetValue = (progressPercent.coerceIn(0, 100)) / 100f,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "splash_progress"
    )
    val infiniteTransition = rememberInfiniteTransition(label = "wing_pulse")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.96f),
        exit = fadeOut(animationSpec = tween(320))
    ) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(palette.obsidianBg.copy(alpha = 0.90f))
                .padding(horizontal = 24.dp)
                .testTag("splash_overlay"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                palette.panelSurface,
                                palette.obsidianBg
                            )
                        )
                    )
                    .border(
                        width = 1.8.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                palette.neonCyan,
                                palette.neonPurple,
                                palette.neonMagenta
                            )
                        ),
                        shape = RoundedCornerShape(28.dp)
                    )
                    .padding(horizontal = 24.dp, vertical = 28.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Top pill: SAIFUL ENGINE SETUP
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.elevatedWell)
                            .border(
                                width = 1.dp,
                                color = palette.neonCyan.copy(alpha = 0.65f),
                                shape = CircleShape
                            )
                            .padding(horizontal = 18.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.brand_engine_setup),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.neonCyan,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Brand Emblem + Cyber Wings
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val wingBrushLeft = Brush.horizontalGradient(
                                colors = listOf(
                                    palette.neonCyan.copy(alpha = 0.15f),
                                    palette.neonCyan.copy(alpha = glowAlpha),
                                    palette.neonGreen.copy(alpha = glowAlpha)
                                ),
                                startX = 0f,
                                endX = cx
                            )
                            val wingBrushRight = Brush.horizontalGradient(
                                colors = listOf(
                                    palette.neonPurple.copy(alpha = glowAlpha),
                                    palette.neonCyan.copy(alpha = glowAlpha),
                                    palette.neonCyan.copy(alpha = 0.15f)
                                ),
                                startX = cx,
                                endX = size.width
                            )
                            val featherCount = 5
                            for (i in 0 until featherCount) {
                                val yOffset = (i - 2) * 14f
                                val spread = (4 - i) * 10f
                                drawLine(
                                    brush = wingBrushLeft,
                                    start = Offset(cx - 48f, cy + yOffset * 0.45f),
                                    end = Offset(cx - 125f - spread, cy - 26f + yOffset * 1.4f),
                                    strokeWidth = 3.2f,
                                    cap = StrokeCap.Round
                                )
                                drawLine(
                                    brush = wingBrushRight,
                                    start = Offset(cx + 48f, cy + yOffset * 0.45f),
                                    end = Offset(cx + 125f + spread, cy - 26f + yOffset * 1.4f),
                                    strokeWidth = 3.2f,
                                    cap = StrokeCap.Round
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(112.dp)
                                .clip(CircleShape)
                                .border(
                                    width = 2.5.dp,
                                    brush = Brush.sweepGradient(
                                        colors = listOf(
                                            palette.neonCyan,
                                            palette.neonPurple,
                                            palette.neonMagenta,
                                            palette.neonGreen,
                                            palette.neonCyan
                                        )
                                    ),
                                    shape = CircleShape
                                )
                                .padding(4.dp)
                                .clip(CircleShape)
                                .background(palette.obsidianBg)
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_saiful_emblem_1796567204048),
                                contentDescription = stringResource(R.string.cd_app_emblem),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = stringResource(R.string.brand_header),
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.neonCyan,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = stringResource(R.string.splash_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = stringResource(R.string.splash_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$stepLabel $stepCount",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.neonCyanSoft,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(palette.runningPillBg)
                                .border(
                                    width = 1.dp,
                                    color = palette.neonGreen.copy(alpha = 0.7f),
                                    shape = CircleShape
                                )
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "$progressPercent%",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.neonGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Neon Gradient Progress Bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(palette.elevatedWell)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedProgress.coerceAtLeast(0.04f))
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            palette.neonCyan,
                                            palette.neonPurple,
                                            palette.neonMagenta
                                        )
                                    )
                                )
                        )
                    }
                }
            }
        }
    }
}
