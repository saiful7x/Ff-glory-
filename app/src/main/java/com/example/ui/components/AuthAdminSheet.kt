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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.domain.model.AdminCouponItem
import com.example.domain.model.AdminHistoryRow
import com.example.domain.model.AdminStatsSnapshot
import com.example.domain.model.AdminUserItem
import com.example.domain.model.AuthGuildHistoryItem
import com.example.domain.model.AuthSessionState
import com.example.domain.model.FirebaseSyncState
import com.example.domain.model.NoticeItem
import com.example.domain.model.Region
import com.example.domain.model.ServerConnectionState
import com.example.domain.model.SquadBotCredential
import com.example.ui.theme.SaifulTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthAdminSheet(
    connectionState: ServerConnectionState,
    firebaseSyncState: FirebaseSyncState,
    serverUrl: String,
    adminApiMessage: String,
    selectedRegion: Region,
    authSession: AuthSessionState,
    userHistory: List<AuthGuildHistoryItem>,
    squadCredentials: List<SquadBotCredential>,
    notices: List<NoticeItem>,
    adminLoggedIn: Boolean,
    adminStats: AdminStatsSnapshot?,
    adminCoupons: List<AdminCouponItem>,
    adminUsers: List<AdminUserItem>,
    adminNotices: List<NoticeItem>,
    adminHistory: List<AdminHistoryRow>,
    onRegister: (String, String) -> Unit,
    onLogin: (String, String) -> Unit,
    onLogout: () -> Unit,
    onRefreshMe: () -> Unit,
    onRedeemCoupon: (String) -> Unit,
    onStartGuildWithCredits: (String, Int, String) -> Unit,
    onChangePassword: (String, String) -> Unit,
    onLoadSquadInfo: (String) -> Unit,
    onAdminLogin: (String, String) -> Unit,
    onAdminSaveSharedApi: (String) -> Unit,
    onRefreshAdmin: () -> Unit,
    onAdminCreateCoupon: (Int) -> Unit,
    onAdminAddCredits: (String, Int) -> Unit,
    onAdminCreateNotice: (String, String) -> Unit,
    onAdminDismissNotice: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = SaifulTheme.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tab by remember { mutableIntStateOf(0) }
    val isBackendConnected = connectionState is ServerConnectionState.Connected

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = palette.neonMagenta)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("ACCOUNT & ADMIN PANEL", style = MaterialTheme.typography.titleMedium, color = palette.neonCyan)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = palette.neonGreen, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    val fbLabel = if (firebaseSyncState is FirebaseSyncState.Error) "Firebase Retry" else "Firebase Sync"
                    Text(fbLabel, style = MaterialTheme.typography.labelSmall, color = palette.neonGreen)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("User Account", "Admin Panel").forEachIndexed { idx, label ->
                    val active = tab == idx
                    val accent = if (idx == 0) palette.neonCyan else palette.neonMagenta
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(if (active) accent.copy(alpha = 0.16f) else palette.elevatedWell)
                            .border(1.dp, if (active) accent else palette.borderSubtle, CircleShape)
                            .clickable(role = Role.Tab) { tab = idx }
                            .padding(vertical = 8.dp)
                            .testTag("auth_tab_$idx")
                    ) {
                        Text(label, style = MaterialTheme.typography.labelMedium, color = if (active) accent else palette.textSecondary, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Box(modifier = Modifier.fillMaxWidth().heightIn(min = 240.dp, max = 460.dp)) {
                if (tab == 0) {
                    UserAuthTab(
                        isBackendConnected = isBackendConnected,
                        selectedRegion = selectedRegion,
                        authSession = authSession,
                        userHistory = userHistory,
                        squadCredentials = squadCredentials,
                        notices = notices,
                        onRegister = onRegister,
                        onLogin = onLogin,
                        onLogout = onLogout,
                        onRefreshMe = onRefreshMe,
                        onRedeemCoupon = onRedeemCoupon,
                        onStartGuildWithCredits = onStartGuildWithCredits,
                        onChangePassword = onChangePassword,
                        onLoadSquadInfo = onLoadSquadInfo
                    )
                } else {
                    AdminPanelTab(
                        connectionState = connectionState,
                        serverUrl = serverUrl,
                        adminApiMessage = adminApiMessage,
                        adminLoggedIn = adminLoggedIn,
                        adminStats = adminStats,
                        adminCoupons = adminCoupons,
                        adminUsers = adminUsers,
                        adminNotices = adminNotices,
                        adminHistory = adminHistory,
                        onAdminLogin = onAdminLogin,
                        onAdminSaveSharedApi = onAdminSaveSharedApi,
                        onRefreshAdmin = onRefreshAdmin,
                        onAdminCreateCoupon = onAdminCreateCoupon,
                        onAdminAddCredits = onAdminAddCredits,
                        onAdminCreateNotice = onAdminCreateNotice,
                        onAdminDismissNotice = onAdminDismissNotice
                    )
                }
            }
        }
    }
}

@Composable
private fun UserAuthTab(
    isBackendConnected: Boolean,
    selectedRegion: Region,
    authSession: AuthSessionState,
    userHistory: List<AuthGuildHistoryItem>,
    squadCredentials: List<SquadBotCredential>,
    notices: List<NoticeItem>,
    onRegister: (String, String) -> Unit,
    onLogin: (String, String) -> Unit,
    onLogout: () -> Unit,
    onRefreshMe: () -> Unit,
    onRedeemCoupon: (String) -> Unit,
    onStartGuildWithCredits: (String, Int, String) -> Unit,
    onChangePassword: (String, String) -> Unit,
    onLoadSquadInfo: (String) -> Unit
) {
    val palette = SaifulTheme.palette
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var couponCode by remember { mutableStateOf("") }
    var guildId by remember { mutableStateOf("") }
    var botCount by remember { mutableStateOf("4") }
    var oldPw by remember { mutableStateOf("") }
    var newPw by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        notices.filter { it.active }.forEach { n ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.neonAmber.copy(alpha = 0.1f))
                    .border(1.dp, palette.neonAmber.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                Icon(Icons.Rounded.Campaign, contentDescription = null, tint = palette.neonAmber, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("${n.title}: ${n.message}", style = MaterialTheme.typography.labelSmall, color = palette.neonAmber)
            }
        }

        if (!authSession.isLoggedIn) {
            OutlinedTextField(
                value = username,
                onValueChange = { username = it.trim() },
                label = { Text("Username") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = palette.neonCyan, unfocusedBorderColor = palette.borderSubtle, focusedTextColor = palette.textPrimary, unfocusedTextColor = palette.textPrimary),
                modifier = Modifier.fillMaxWidth().testTag("auth_username_input")
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = palette.neonCyan, unfocusedBorderColor = palette.borderSubtle, focusedTextColor = palette.textPrimary, unfocusedTextColor = palette.textPrimary),
                modifier = Modifier.fillMaxWidth().testTag("auth_password_input")
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onLogin(username, password) },
                    enabled = username.isNotBlank() && password.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.neonCyan, contentColor = palette.obsidianBg),
                    modifier = Modifier.weight(1f).height(46.dp).testTag("auth_login_button")
                ) { Text("Login", fontWeight = FontWeight.Bold) }
                OutlinedButton(
                    onClick = { onRegister(username, password) },
                    enabled = username.isNotBlank() && password.isNotBlank(),
                    modifier = Modifier.weight(1f).height(46.dp).testTag("auth_register_button")
                ) { Text("Register", color = palette.neonGreen, fontWeight = FontWeight.Bold) }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.terminalWell)
                    .border(1.dp, palette.neonGreen.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Person, contentDescription = null, tint = palette.neonGreen)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(authSession.username, style = MaterialTheme.typography.titleSmall, color = palette.neonCyan)
                        Text("Credits: ${authSession.credits} • Guilds: ${authSession.guilds.size}", style = MaterialTheme.typography.labelSmall, color = palette.neonGreen)
                    }
                }
                Row {
                    OutlinedButton(onClick = onRefreshMe, modifier = Modifier.height(36.dp)) { Text("Sync", color = palette.neonCyan) }
                    IconButton(onClick = onLogout) { Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Logout", tint = palette.neonRose) }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = couponCode,
                    onValueChange = { couponCode = it.trim() },
                    label = { Text("Coupon Code") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = palette.neonAmber, unfocusedBorderColor = palette.borderSubtle, focusedTextColor = palette.textPrimary, unfocusedTextColor = palette.textPrimary),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { onRedeemCoupon(couponCode) },
                    enabled = couponCode.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.neonAmber, contentColor = palette.obsidianBg),
                    modifier = Modifier.height(50.dp)
                ) { Text("Redeem", fontWeight = FontWeight.Bold) }
            }

            HorizontalDivider(color = palette.borderSubtle)
            Text("Start Guild with Credits", style = MaterialTheme.typography.labelLarge, color = palette.neonGreen)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = guildId,
                    onValueChange = { if (it.all { ch -> ch.isDigit() }) guildId = it },
                    label = { Text("Guild UID") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = palette.neonGreen, unfocusedBorderColor = palette.borderSubtle, focusedTextColor = palette.textPrimary, unfocusedTextColor = palette.textPrimary),
                    modifier = Modifier.weight(2f)
                )
                OutlinedTextField(
                    value = botCount,
                    onValueChange = { if (it.all { ch -> ch.isDigit() }) botCount = it },
                    label = { Text("Bots") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = palette.neonGreen, unfocusedBorderColor = palette.borderSubtle, focusedTextColor = palette.textPrimary, unfocusedTextColor = palette.textPrimary),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onStartGuildWithCredits(guildId, (botCount.toIntOrNull() ?: 4).coerceIn(1, 4), selectedRegion.code) },
                    enabled = isBackendConnected && guildId.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.neonGreen, contentColor = palette.obsidianBg),
                    modifier = Modifier.weight(1f).height(46.dp)
                ) { Text("Launch (${selectedRegion.code})", fontWeight = FontWeight.Bold) }
                OutlinedButton(
                    onClick = { onLoadSquadInfo(guildId) },
                    enabled = isBackendConnected && guildId.isNotBlank(),
                    modifier = Modifier.weight(1f).height(46.dp)
                ) { Text("Squad Creds", color = palette.neonCyan) }
            }

            squadCredentials.forEach { cred ->
                Text(
                    "${cred.nickname} | UID: ${cred.accountId} | PW: ${cred.password} | Lv.${cred.level}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.neonCyanSoft
                )
            }

            if (userHistory.isNotEmpty()) {
                Text("History (${userHistory.size}):", style = MaterialTheme.typography.labelMedium, color = palette.neonPurple)
                userHistory.take(5).forEach { h ->
                    Text("  Guild ${h.guildId} • ${h.count} bots (${h.region})", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                }
            }

            HorizontalDivider(color = palette.borderSubtle)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = oldPw,
                    onValueChange = { oldPw = it },
                    label = { Text("Old PW") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = palette.neonPurple, unfocusedBorderColor = palette.borderSubtle, focusedTextColor = palette.textPrimary, unfocusedTextColor = palette.textPrimary),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = newPw,
                    onValueChange = { newPw = it },
                    label = { Text("New PW") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = palette.neonPurple, unfocusedBorderColor = palette.borderSubtle, focusedTextColor = palette.textPrimary, unfocusedTextColor = palette.textPrimary),
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedButton(
                onClick = { onChangePassword(oldPw, newPw) },
                enabled = oldPw.isNotBlank() && newPw.length >= 4,
                modifier = Modifier.fillMaxWidth().height(42.dp)
            ) { Text("Change Password", color = palette.neonPurple) }
        }
    }
}

@Composable
private fun AdminPanelTab(
    connectionState: ServerConnectionState,
    serverUrl: String,
    adminApiMessage: String,
    adminLoggedIn: Boolean,
    adminStats: AdminStatsSnapshot?,
    adminCoupons: List<AdminCouponItem>,
    adminUsers: List<AdminUserItem>,
    adminNotices: List<NoticeItem>,
    adminHistory: List<AdminHistoryRow>,
    onAdminLogin: (String, String) -> Unit,
    onAdminSaveSharedApi: (String) -> Unit,
    onRefreshAdmin: () -> Unit,
    onAdminCreateCoupon: (Int) -> Unit,
    onAdminAddCredits: (String, Int) -> Unit,
    onAdminCreateNotice: (String, String) -> Unit,
    onAdminDismissNotice: (String) -> Unit
) {
    val palette = SaifulTheme.palette
    var adminUsername by remember { mutableStateOf("") }
    var adminPass by remember { mutableStateOf("") }
    var apiUrlInput by remember(serverUrl) { mutableStateOf(serverUrl) }
    var couponCredits by remember { mutableStateOf("10") }
    var targetUser by remember { mutableStateOf("") }
    var creditAmount by remember { mutableStateOf("10") }
    var noticeTitle by remember { mutableStateOf("") }
    var noticeMessage by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (!adminLoggedIn) {
            Text(
                text = "Firebase Admin Authentication",
                style = MaterialTheme.typography.labelMedium,
                color = palette.neonMagenta,
                fontWeight = FontWeight.Bold
            )
            OutlinedTextField(
                value = adminUsername,
                onValueChange = { adminUsername = it.trim() },
                label = { Text("Admin Username") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.neonMagenta,
                    unfocusedBorderColor = palette.borderSubtle,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                ),
                modifier = Modifier.fillMaxWidth().testTag("admin_username_input")
            )
            OutlinedTextField(
                value = adminPass,
                onValueChange = { adminPass = it },
                label = { Text("Admin Password") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.neonMagenta,
                    unfocusedBorderColor = palette.borderSubtle,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                ),
                modifier = Modifier.fillMaxWidth().testTag("admin_password_input")
            )
            Button(
                onClick = { onAdminLogin(adminUsername, adminPass) },
                enabled = adminUsername.isNotBlank() && adminPass.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = palette.neonMagenta, contentColor = palette.obsidianBg),
                modifier = Modifier.fillMaxWidth().height(46.dp).testTag("admin_login_button")
            ) { Text("Login Admin Panel", fontWeight = FontWeight.Bold) }
        } else {
            // Shared Server API Config (Synced via Firebase RTDB for All Users)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.terminalWell)
                    .border(1.dp, palette.neonCyan.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Dns, contentDescription = null, tint = palette.neonCyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Shared Bot API (All Users)", style = MaterialTheme.typography.labelLarge, color = palette.neonCyan, fontWeight = FontWeight.Bold)
                    }
                    val statusColor = if (connectionState is ServerConnectionState.Connected) palette.neonGreen else palette.neonRose
                    val statusLabel = if (connectionState is ServerConnectionState.Connected) "ONLINE" else "OFFLINE"
                    Text(statusLabel, style = MaterialTheme.typography.labelSmall, color = statusColor, fontWeight = FontWeight.Bold)
                }

                OutlinedTextField(
                    value = apiUrlInput,
                    onValueChange = { apiUrlInput = it },
                    label = { Text("Server API URL") },
                    placeholder = { Text("http://127.0.0.1:20000") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.neonCyan,
                        unfocusedBorderColor = palette.borderSubtle,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("admin_shared_api_input")
                )

                Button(
                    onClick = { onAdminSaveSharedApi(apiUrlInput) },
                    enabled = apiUrlInput.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.neonCyan, contentColor = palette.obsidianBg),
                    modifier = Modifier.fillMaxWidth().height(44.dp).testTag("admin_save_shared_api_button")
                ) {
                    Text("Save API to Firebase & Connect All Users", fontWeight = FontWeight.Bold)
                }

                if (adminApiMessage.isNotBlank()) {
                    Text(adminApiMessage, style = MaterialTheme.typography.labelSmall, color = palette.neonAmber)
                }
            }

            HorizontalDivider(color = palette.borderSubtle)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Users: ${adminStats?.totalUsers ?: 0} • Credits: ${adminStats?.totalCredits ?: 0} • Coupons: ${adminStats?.totalCoupons ?: 0}",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.neonGreen
                )
                OutlinedButton(onClick = onRefreshAdmin, modifier = Modifier.height(36.dp)) { Text("Refresh", color = palette.neonCyan) }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = couponCredits,
                    onValueChange = { if (it.all { c -> c.isDigit() }) couponCredits = it },
                    label = { Text("Coupon Credits") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = palette.neonAmber, unfocusedBorderColor = palette.borderSubtle, focusedTextColor = palette.textPrimary, unfocusedTextColor = palette.textPrimary),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { onAdminCreateCoupon(couponCredits.toIntOrNull() ?: 10) },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.neonAmber, contentColor = palette.obsidianBg),
                    modifier = Modifier.height(50.dp)
                ) {
                    Icon(Icons.Rounded.ConfirmationNumber, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Create", fontWeight = FontWeight.Bold)
                }
            }

            adminCoupons.take(4).forEach { c ->
                Text("  ${c.code} (${c.credits} cr) -> ${c.usedBy ?: "Unused"}", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
            }

            HorizontalDivider(color = palette.borderSubtle)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = targetUser,
                    onValueChange = { targetUser = it.trim() },
                    label = { Text("Username") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = palette.neonCyan, unfocusedBorderColor = palette.borderSubtle, focusedTextColor = palette.textPrimary, unfocusedTextColor = palette.textPrimary),
                    modifier = Modifier.weight(1.5f)
                )
                OutlinedTextField(
                    value = creditAmount,
                    onValueChange = { if (it.all { c -> c.isDigit() || c == '-' }) creditAmount = it },
                    label = { Text("Credits") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = palette.neonCyan, unfocusedBorderColor = palette.borderSubtle, focusedTextColor = palette.textPrimary, unfocusedTextColor = palette.textPrimary),
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedButton(
                onClick = { onAdminAddCredits(targetUser, creditAmount.toIntOrNull() ?: 0) },
                enabled = targetUser.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(42.dp)
            ) { Text("Add Credits (Firebase)", color = palette.neonCyan) }

            adminUsers.take(5).forEach { u ->
                Text("  ${u.username}: ${u.credits} credits (${u.guildCount} guilds)", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
            }

            HorizontalDivider(color = palette.borderSubtle)
            OutlinedTextField(
                value = noticeTitle,
                onValueChange = { noticeTitle = it },
                label = { Text("Notice Title") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = palette.neonMagenta, unfocusedBorderColor = palette.borderSubtle, focusedTextColor = palette.textPrimary, unfocusedTextColor = palette.textPrimary),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = noticeMessage,
                onValueChange = { noticeMessage = it },
                label = { Text("Notice Message") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = palette.neonMagenta, unfocusedBorderColor = palette.borderSubtle, focusedTextColor = palette.textPrimary, unfocusedTextColor = palette.textPrimary),
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { onAdminCreateNotice(noticeTitle, noticeMessage) },
                enabled = noticeMessage.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = palette.neonMagenta, contentColor = palette.obsidianBg),
                modifier = Modifier.fillMaxWidth().height(44.dp)
            ) { Text("Publish Notice", fontWeight = FontWeight.Bold) }

            adminNotices.take(4).forEach { n ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${n.title}: ${n.message} (${if (n.active) "Active" else "Dismissed"})", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, modifier = Modifier.weight(1f))
                    if (n.active) {
                        OutlinedButton(onClick = { onAdminDismissNotice(n.id) }, modifier = Modifier.height(32.dp)) {
                            Text("Dismiss", style = MaterialTheme.typography.labelSmall, color = palette.neonRose)
                        }
                    }
                }
            }

            if (adminHistory.isNotEmpty()) {
                Text("Recent Guild Launches (${adminHistory.size}):", style = MaterialTheme.typography.labelMedium, color = palette.neonPurple)
                adminHistory.take(4).forEach { h ->
                    Text("  ${h.username} -> ${h.guildId} (${h.count}x ${h.region})", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                }
            }
        }
    }
}
