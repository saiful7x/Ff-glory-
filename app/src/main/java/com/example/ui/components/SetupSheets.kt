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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.domain.model.Region
import com.example.domain.model.ServerConnectionState
import com.example.ui.theme.SaifulTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackendSetupSheet(
    serverUrl: String,
    connectionState: ServerConnectionState,
    selectedRegion: Region,
    guildUid: String,
    squadAccountCount: Int,
    bridgeStats: BridgeStatsSnapshot?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConnectBackend: (String) -> Unit,
    onSelectRegion: (Region) -> Unit,
    onSaveGuildUid: (String) -> Unit,
    onSelectSquadCount: (Int) -> Unit,
    onCreateTeam: (Int) -> Unit,
    onAddExistingAccount: (String, String) -> Unit
) {
    val palette = SaifulTheme.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var urlInput by remember(serverUrl) { mutableStateOf(serverUrl) }
    var guildInput by remember(guildUid) { mutableStateOf(guildUid) }
    var existingUid by remember { mutableStateOf("") }
    var existingPassword by remember { mutableStateOf("") }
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Dns, contentDescription = null, tint = palette.neonCyan)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "PYTHON BACKEND & TEAM LAUNCH",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.neonCyan
                )
            }

            Text(
                text = "No demo or simulated mode exists. Connect to your running Python AIOHTTP server (`main.create_web_app()` on port 20000) to launch real teams and stream live logs.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )

            // Quick URL Presets
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "Emulator Host (10.0.2.2)" to "http://10.0.2.2:20000",
                    "Localhost (127.0.0.1)" to "http://127.0.0.1:20000"
                ).forEach { (label, presetUrl) ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.elevatedWell)
                            .border(1.dp, palette.neonCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .clickable(role = Role.Button) { urlInput = presetUrl }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(label, style = MaterialTheme.typography.labelSmall, color = palette.neonCyan)
                    }
                }
            }

            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                label = { Text("Python AIOHTTP Server URL") },
                placeholder = { Text("http://192.168.1.10:20000") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.neonCyan,
                    unfocusedBorderColor = palette.borderSubtle,
                    focusedLabelColor = palette.neonCyan,
                    cursorColor = palette.neonCyan,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                ),
                modifier = Modifier.fillMaxWidth().testTag("server_url_input")
            )

            Button(
                onClick = { onConnectBackend(urlInput) },
                colors = ButtonDefaults.buttonColors(containerColor = palette.neonCyan, contentColor = palette.obsidianBg),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("test_server_button")
            ) {
                Text("Connect (GET /api/ping)", fontWeight = FontWeight.Bold)
            }

            ServerProbeStatusBanner(connectionState = connectionState)

            HorizontalDivider(color = palette.borderSubtle)

            // Region & Guild Configuration
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.GroupAdd, contentDescription = null, tint = palette.neonGreen)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Create Team (POST /api/create_team)", style = MaterialTheme.typography.titleSmall, color = palette.neonGreen)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Region.entries.forEach { region ->
                    val selected = region == selectedRegion
                    val accent = if (region == Region.BANGLADESH) palette.neonGreen else palette.neonPurple
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) accent.copy(alpha = 0.16f) else palette.elevatedWell)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) accent else palette.borderSubtle,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable(role = Role.Button) { onSelectRegion(region) }
                            .padding(horizontal = 10.dp)
                            .testTag("sheet_region_${region.code.lowercase()}")
                    ) {
                        Icon(Icons.Rounded.Public, contentDescription = null, tint = if (selected) accent else palette.textSecondary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = region.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) accent else palette.textSecondary,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = guildInput,
                    onValueChange = { v -> if (v.all { it.isDigit() } && v.length <= 12) guildInput = v },
                    label = { Text("Guild / Clan UID (5–12 digits)") },
                    placeholder = { Text("e.g. 3101807266") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.neonCyan,
                        unfocusedBorderColor = palette.borderSubtle,
                        focusedLabelColor = palette.neonCyan,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    ),
                    modifier = Modifier.weight(1f).testTag("guild_uid_input")
                )
                OutlinedButton(
                    onClick = { onSaveGuildUid(guildInput) },
                    modifier = Modifier.height(52.dp).testTag("apply_guild_button")
                ) {
                    Text("Save", color = palette.neonCyan)
                }
            }

            // Bot count 1..4 selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Bots:", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                (1..4).forEach { count ->
                    val active = squadAccountCount == count
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) palette.neonPurple.copy(alpha = 0.2f) else palette.elevatedWell)
                            .border(
                                width = if (active) 1.5.dp else 1.dp,
                                color = if (active) palette.neonPurple else palette.borderSubtle,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable(role = Role.Button) { onSelectSquadCount(count) }
                            .testTag("bot_count_$count")
                    ) {
                        Text(
                            text = "$count",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (active) palette.neonPurple else palette.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Button(
                onClick = {
                    if (guildInput.length in 5..12) onSaveGuildUid(guildInput)
                    onCreateTeam(squadAccountCount)
                },
                enabled = isConnected && !isBusy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.neonGreen,
                    contentColor = palette.obsidianBg,
                    disabledContainerColor = palette.elevatedWell,
                    disabledContentColor = palette.textMuted
                ),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("create_team_button")
            ) {
                Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isConnected) "Create $squadAccountCount-Bot Team (${selectedRegion.code})" else "Connect Backend First",
                    fontWeight = FontWeight.Bold
                )
            }

            // Live /api/progress indicator while backend creates team
            val prog = bridgeStats?.progressState
            if (prog != null && prog.creating) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.terminalWell)
                        .border(1.dp, palette.neonCyan.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("${prog.stageText} (${prog.done}/${prog.total})", style = MaterialTheme.typography.labelMedium, color = palette.neonCyan)
                    val frac = if (prog.total > 0) (prog.done.toFloat() / prog.total.toFloat()).coerceIn(0f, 1f) else 0.15f
                    LinearProgressIndicator(
                        progress = { frac },
                        color = palette.neonGreen,
                        trackColor = palette.elevatedWell,
                        modifier = Modifier.fillMaxWidth()
                    )
                    prog.progressLines.takeLast(3).forEach { line ->
                        Text(line, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    }
                }
            }

            HorizontalDivider(color = palette.borderSubtle)

            // Add Existing Account (POST /api/account/add)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = palette.neonPurple)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Existing Account (POST /api/account/add)", style = MaterialTheme.typography.titleSmall, color = palette.neonPurple)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = existingUid,
                    onValueChange = { existingUid = it.trim() },
                    label = { Text("Guest UID") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.neonPurple,
                        unfocusedBorderColor = palette.borderSubtle,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    ),
                    modifier = Modifier.weight(1f).testTag("add_account_uid_input")
                )
                OutlinedTextField(
                    value = existingPassword,
                    onValueChange = { existingPassword = it },
                    label = { Text("Password") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.neonPurple,
                        unfocusedBorderColor = palette.borderSubtle,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    ),
                    modifier = Modifier.weight(1f).testTag("add_account_pw_input")
                )
            }

            OutlinedButton(
                onClick = { onAddExistingAccount(existingUid, existingPassword) },
                enabled = isConnected && existingUid.isNotBlank() && existingPassword.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_account_button")
            ) {
                Text("Queue Existing Account on Backend", color = if (isConnected) palette.neonPurple else palette.textMuted, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ServerProbeStatusBanner(connectionState: ServerConnectionState) {
    val palette = SaifulTheme.palette
    val (bg, border, title, detail, color) = when (connectionState) {
        ServerConnectionState.NotConfigured -> Tuple5(
            palette.elevatedWell, palette.borderSubtle,
            "No Endpoint Configured", "Enter your Python bridge URL above and tap Connect.", palette.textSecondary
        )
        ServerConnectionState.Checking -> Tuple5(
            palette.restartButtonBg, palette.restartButtonBorder,
            "Probing Endpoint...", "Sending HTTP GET /api/ping via OkHttp...", palette.neonCyan
        )
        is ServerConnectionState.Connected -> Tuple5(
            palette.runningPillBg, palette.runningPillBorder,
            "ONLINE (${connectionState.appName} ${connectionState.version} • ${connectionState.latencyMs}ms)",
            "${connectionState.endpoint} returned HTTP ${connectionState.statusCode}", palette.neonGreen
        )
        is ServerConnectionState.Unreachable -> Tuple5(
            palette.stopButtonBg, palette.stopButtonBorder,
            "OFFLINE / Unreachable", "${connectionState.endpoint}\nError: ${connectionState.reason}", palette.neonRose
        )
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        if (connectionState is ServerConnectionState.Checking) {
            CircularProgressIndicator(color = color, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
        } else {
            Icon(
                imageVector = if (connectionState is ServerConnectionState.Connected) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall, color = color, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(detail, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
        }
    }
}

private data class Tuple5<A, B, C, D, E>(val first: A, val second: B, val third: C, val fourth: D, val fifth: E)
