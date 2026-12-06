package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.ConsoleLogLine
import com.example.domain.model.LogStyle
import com.example.ui.theme.SaifulTheme

@Composable
internal fun TrafficDot(color: Color) {
    Box(
        modifier = Modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
internal fun DashboardChip(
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
internal fun QuickPromptPill(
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
internal fun ConsoleLogRow(line: ConsoleLogLine) {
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
