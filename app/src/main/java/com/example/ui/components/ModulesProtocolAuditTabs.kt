package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.DeviceProfile
import com.example.domain.model.DiagnosticItem
import com.example.domain.model.ProtobufSchemaSummary
import com.example.domain.model.RudPMessageEntry
import com.example.domain.protocol.ProtocolCodec
import com.example.ui.theme.SaifulTheme

const val PYTHON_STARTUP_COMMAND =
    "python -c \"from aiohttp import web; import main; web.run_app(main.create_web_app(), host='0.0.0.0', port=20000)\""

@Composable
fun ProtocolAndDevicesTab(
    deviceProfiles: List<DeviceProfile>,
    messageIdEntries: List<RudPMessageEntry>,
    protobufSchemas: List<ProtobufSchemaSummary>
) {
    val palette = SaifulTheme.palette
    var query by remember { mutableStateOf("") }
    var crcInput by remember { mutableStateOf("010203") }
    val filtered = remember(query, messageIdEntries) {
        if (query.isBlank()) messageIdEntries.take(20)
        else messageIdEntries.filter {
            it.name.contains(query, ignoreCase = true) || it.id.toString() == query.trim()
        }.take(35)
    }

    val crcPreview = remember(crcInput) {
        val clean = crcInput.trim().replace(" ", "")
        if (clean.isNotEmpty() && clean.length % 2 == 0 && clean.all { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' }) {
            val bytes = clean.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
            "CRC7 = 0x%02X (${ProtocolCodec.crc7(bytes)})".format(ProtocolCodec.crc7(bytes))
        } else {
            "Enter even hex bytes (e.g. 010203)"
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text("Local Android Build & devices.json Templates:", style = MaterialTheme.typography.titleSmall, color = palette.neonPurple)
        }
        items(deviceProfiles.take(6), key = { "${it.accountUid}_${it.uniqueDeviceId}" }) { d ->
            val accent = if (d.isLiveHardware) palette.neonGreen else palette.neonPurple
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.terminalWell)
                    .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                    .padding(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("${d.brand} ${d.model}", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                    }
                    Text(if (d.isLiveHardware) "LIVE DEVICE" else "TEMPLATE ${d.accountUid}", style = MaterialTheme.typography.labelSmall, color = accent)
                }
                Text("${d.systemSoftware} • ${d.screenWidth}x${d.screenHeight} • ${d.memoryMb}MB", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = crcInput,
                    onValueChange = { crcInput = it },
                    label = { Text("CRC-7 Hex Tester") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.neonCyan,
                        unfocusedBorderColor = palette.borderSubtle,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    ),
                    modifier = Modifier.weight(1f)
                )
                Text(crcPreview, style = MaterialTheme.typography.labelSmall, color = palette.neonGreen, modifier = Modifier.weight(1f))
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.neonCyan) },
                label = { Text("Search ${messageIdEntries.size} RUDP IDs (e.g. 248 or SKILL)") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.neonCyan,
                    unfocusedBorderColor = palette.borderSubtle,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                ),
                modifier = Modifier.fillMaxWidth().testTag("rudp_search_input")
            )
        }

        items(filtered, key = { it.id }) { entry ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.terminalWell)
                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(entry.name, style = MaterialTheme.typography.labelMedium, color = palette.textPrimary, modifier = Modifier.weight(1f))
                Text("#${entry.id}", style = MaterialTheme.typography.labelMedium, color = palette.neonCyan, fontWeight = FontWeight.Bold)
            }
        }

        item {
            Text("Protobuf Schemas (*_pb2.py -> Kotlin):", style = MaterialTheme.typography.titleSmall, color = palette.neonPurple)
        }
        items(protobufSchemas, key = { it.fileName }) { schema ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.elevatedWell)
                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Code, contentDescription = null, tint = palette.neonPurple, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(schema.fileName, style = MaterialTheme.typography.labelLarge, color = palette.neonCyan)
                }
                Text("Messages: ${schema.messages.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, color = palette.neonGreen)
                Text(schema.purpose, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
            }
        }
    }
}

@Composable
fun BackendGuideAndAuditTab(
    diagnostics: List<DiagnosticItem>,
    onCopyStartupCmd: (String) -> Unit
) {
    val palette = SaifulTheme.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(palette.elevatedWell)
                .border(1.dp, palette.neonCyan.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("HOW TO RUN THE REAL PYTHON BACKEND", style = MaterialTheme.typography.titleSmall, color = palette.neonCyan)
            Text(
                "1. Install pip dependencies in your Python 3.10+ folder containing main.py, br_engine.py, guest_generator.py, homor_rudp.py, message_ids.py, and *_pb2.py:\n" +
                    "   pip install aiohttp httpx requests pycryptodome protobuf google-play-scraper protobuf-decoder\n" +
                    "2. Start the AIOHTTP web API server (main.py defines create_web_app() on port 20000, but main() does not start it automatically):",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary
            )
            Text(
                text = PYTHON_STARTUP_COMMAND,
                style = MaterialTheme.typography.labelSmall,
                color = palette.neonGreen
            )
            Text(
                "3. Connect Android: use http://10.0.2.2:20000 on Emulator, or http://<PC-LAN-IP>:20000 on a real phone on the same Wi-Fi.",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary
            )
            Button(
                onClick = { onCopyStartupCmd(PYTHON_STARTUP_COMMAND) },
                colors = ButtonDefaults.buttonColors(containerColor = palette.neonCyan, contentColor = palette.obsidianBg),
                modifier = Modifier.fillMaxWidth().height(42.dp)
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Copy Python Server Command", fontWeight = FontWeight.Bold)
            }
        }

        diagnostics.forEach { item ->
            val accent: Color = if (item.isSupportedNatively) palette.neonGreen else palette.neonAmber
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.terminalWell)
                    .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(item.title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                    }
                    Text(item.status, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(5.dp))
                Text(item.detail, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
            }
        }
    }
}
