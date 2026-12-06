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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.EngineStatus
import com.example.ui.theme.SaifulTheme

@Composable
fun ControlDeck(
    engineStatus: EngineStatus,
    commandInput: String,
    onCommandInputChange: (String) -> Unit,
    onSubmitCommand: () -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = SaifulTheme.palette
    val isRunning = engineStatus == EngineStatus.RUNNING

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // START / STOP / RESTART Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            EngineActionButton(
                label = stringResource(R.string.btn_start),
                icon = Icons.Rounded.PlayArrow,
                enabled = !isRunning,
                bgColor = palette.startButtonBg,
                borderColor = palette.startButtonBorder,
                contentColor = palette.neonGreen,
                onClick = onStart,
                modifier = Modifier
                    .weight(1f)
                    .testTag("start_button")
            )
            EngineActionButton(
                label = stringResource(R.string.btn_stop),
                icon = Icons.Rounded.Stop,
                enabled = isRunning,
                bgColor = palette.stopButtonBg,
                borderColor = palette.stopButtonBorder,
                contentColor = palette.neonRose,
                onClick = onStop,
                modifier = Modifier
                    .weight(1f)
                    .testTag("stop_button")
            )
            EngineActionButton(
                label = stringResource(R.string.btn_restart),
                icon = Icons.Rounded.Refresh,
                enabled = true,
                bgColor = palette.restartButtonBg,
                borderColor = palette.restartButtonBorder,
                contentColor = palette.neonCyan,
                onClick = onRestart,
                modifier = Modifier
                    .weight(1f)
                    .testTag("restart_button")
            )
        }

        // Command Input Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(palette.panelSurface)
                .border(
                    width = 1.4.dp,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            palette.neonCyan.copy(alpha = 0.85f),
                            palette.neonPurple.copy(alpha = 0.7f),
                            palette.neonCyan.copy(alpha = 0.85f)
                        )
                    ),
                    shape = RoundedCornerShape(26.dp)
                )
                .padding(start = 16.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = ">",
                style = MaterialTheme.typography.titleMedium,
                color = palette.neonCyan,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.width(10.dp))

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (commandInput.isEmpty()) {
                    Text(
                        text = stringResource(R.string.command_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                }
                BasicTextField(
                    value = commandInput,
                    onValueChange = onCommandInputChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(
                        color = palette.textPrimary
                    ),
                    cursorBrush = SolidColor(palette.neonCyan),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { onSubmitCommand() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .testTag("command_input")
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(palette.neonCyan, palette.neonGreen)
                        )
                    )
                    .clickable(
                        role = Role.Button,
                        onClickLabel = stringResource(R.string.cd_send_command),
                        onClick = onSubmitCommand
                    )
                    .testTag("send_command_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = stringResource(R.string.cd_send_command),
                    tint = palette.obsidianBg,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun EngineActionButton(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    bgColor: Color,
    borderColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .height(48.dp)
            .alpha(if (enabled) 1f else 0.42f)
            .clip(CircleShape)
            .background(bgColor)
            .border(width = 1.4.dp, color = borderColor, shape = CircleShape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
            maxLines = 1
        )
    }
}
