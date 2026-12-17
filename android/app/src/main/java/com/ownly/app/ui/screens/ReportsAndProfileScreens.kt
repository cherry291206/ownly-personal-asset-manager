package com.ownly.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.ownly.app.data.remote.dto.*
import com.ownly.app.ui.components.*
import com.ownly.app.ui.theme.*
import com.ownly.app.ui.utils.Formatters

@Composable
fun ReportsAnalyticsScreen(
    dashboard: DashboardDto?,
    currency: String
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Reports & Analytics", style = MaterialTheme.typography.headlineMedium)
            Text("Real-time aggregations from your MongoDB vault", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        if (dashboard == null || dashboard.totalAssets == 0L) {
            item {
                OwnlyEmptyState(
                    icon = Icons.Outlined.Analytics,
                    title = "No analytics data yet",
                    description = "Register assets and maintenance records to inspect valuation deltas, category shares, and spend trends."
                )
            }
            return@LazyColumn
        }

        item {
            OwnlySurfaceCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader("Portfolio Valuation Summary")
                Spacer(Modifier.height(10.dp))
                val delta = dashboard.totalCurrentValue - dashboard.totalPurchaseValue
                val pct = if (dashboard.totalPurchaseValue > 0) (delta / dashboard.totalPurchaseValue) * 100.0 else 0.0
                Text("Total Purchase Basis: ${Formatters.currency(dashboard.totalPurchaseValue, currency)}")
                Text("Total Current Estimate: ${Formatters.currency(dashboard.totalCurrentValue, currency)}", fontWeight = FontWeight.Bold, color = MutedEmerald)
                Text(
                    "Net Change: ${if (delta >= 0) "+" else ""}${Formatters.currency(delta, currency)} (${String.format(java.util.Locale.US, "%.1f", pct)}%)",
                    color = if (delta >= 0) MutedEmerald else CrimsonAlert
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Note: Valuations reflect user-entered estimates or externally recorded appraisals. OWNLY does not fabricate live market feeds.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            OwnlySurfaceCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader("Category Breakdown")
                Spacer(Modifier.height(12.dp))
                CategoryDonutChart(dashboard.categoryDistribution, currency)
                Spacer(Modifier.height(14.dp))
                dashboard.categoryDistribution.forEach { c ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${Formatters.formatEnum(c.category)} (${c.count})")
                        Text(Formatters.currency(c.totalCurrentValue, currency), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item {
            OwnlySurfaceCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader("Purchase vs Current Valuation")
                Spacer(Modifier.height(12.dp))
                PurchaseVsCurrentBarChart(dashboard.categoryDistribution, currency)
            }
        }

        if (dashboard.maintenanceExpenditureSeries.isNotEmpty()) {
            item {
                OwnlySurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader("Maintenance Spend Trend", "Total: ${Formatters.currency(dashboard.totalMaintenanceExpenditure, currency)}")
                    Spacer(Modifier.height(12.dp))
                    MaintenanceSpendChart(dashboard.maintenanceExpenditureSeries, currency)
                }
            }
        }
    }
}

@Composable
fun ProfileSettingsScreen(
    user: UserProfileDto?,
    serverUrl: String,
    lastSyncAt: String?,
    activityLogs: List<ActivityLogDto>,
    onUpdateProfile: (UpdateProfileRequestDto) -> Unit,
    onChangePassword: (ChangePasswordRequestDto, () -> Unit) -> Unit,
    onLoadActivityLogs: () -> Unit,
    onSaveServerUrl: (String) -> Unit,
    onLogout: () -> Unit,
    onRequestDeleteAccount: () -> Unit
) {
    if (user == null) return

    var fullName by remember(user) { mutableStateOf(user.fullName) }
    var phone by remember(user) { mutableStateOf(user.phoneNumber ?: "") }
    var currency by remember(user) { mutableStateOf(user.currency) }
    var theme by remember(user) { mutableStateOf(user.preferredTheme) }
    var leadDays by remember(user) { mutableStateOf(user.notificationLeadDays.toString()) }
    var address by remember(user) { mutableStateOf(user.addressSummary ?: "") }
    var emergency by remember(user) { mutableStateOf(user.emergencyContactName ?: "") }

    var showChangePassword by remember { mutableStateOf(false) }
    var showServerDialog by remember { mutableStateOf(false) }
    var showActivityDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Profile & Settings", style = MaterialTheme.typography.headlineMedium)
            Text("@${user.username} · ${user.email}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        item {
            OwnlySurfaceCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader("Account Details & Preferences")
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = currency, onValueChange = { currency = it.uppercase() }, label = { Text("Currency (INR/USD)") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = leadDays, onValueChange = { leadDays = it }, label = { Text("Alert Lead Days") }, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Text("Theme", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("SYSTEM", "LIGHT", "DARK").forEach { t ->
                        FilterChip(selected = theme == t, onClick = { theme = t }, label = { Text(Formatters.formatEnum(t)) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address Summary") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = emergency, onValueChange = { emergency = it }, label = { Text("Emergency Contact") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        onUpdateProfile(
                            UpdateProfileRequestDto(
                                fullName = fullName.trim(),
                                phoneNumber = phone.ifBlank { null },
                                currency = currency.ifBlank { "INR" },
                                preferredTheme = theme,
                                notificationLeadDays = leadDays.toIntOrNull() ?: 14,
                                biometricLockEnabled = user.biometricLockEnabled,
                                addressSummary = address.ifBlank { null },
                                emergencyContactName = emergency.ifBlank { null }
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy, contentColor = PureWhite),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save Profile & Preferences") }
            }
        }

        item {
            OwnlySurfaceCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader("Security & Cloud Connectivity")
                Spacer(Modifier.height(8.dp))
                Text("Endpoint: $serverUrl", style = MaterialTheme.typography.bodyMedium)
                if (!lastSyncAt.isNullOrBlank()) {
                    Text("Last cloud sync: $lastSyncAt", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = { showServerDialog = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Dns, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Configure Backend Server URL")
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { showChangePassword = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Password, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Change Password")
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { onLoadActivityLogs(); showActivityDialog = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.History, null)
                    Spacer(Modifier.width(8.dp))
                    Text("View Security & Audit Activity Log")
                }
            }
        }

        item {
            OwnlySurfaceCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader("Privacy & Data Usage")
                Spacer(Modifier.height(6.dp))
                Text(
                    "Your assets, uploaded PDFs, and personal documents are stored isolated to your account in MongoDB Atlas / GridFS and encrypted at rest using AES-256-GCM. Authentication tokens are encrypted on-device with Android Keystore.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onLogout, modifier = Modifier.weight(1f)) {
                    Icon(Icons.AutoMirrored.Outlined.Logout, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Sign Out")
                }
                Button(
                    onClick = { showDeleteConfirm = true },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert, contentColor = PureWhite),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Delete Account")
                }
            }
        }
    }

    if (showChangePassword) {
        ChangePasswordDialog(
            onDismiss = { showChangePassword = false },
            onConfirm = { req -> onChangePassword(req) { showChangePassword = false } }
        )
    }

    if (showServerDialog) {
        ServerEndpointDialog(
            currentUrl = serverUrl,
            onDismiss = { showServerDialog = false },
            onSaveUrl = { onSaveServerUrl(it); showServerDialog = false }
        )
    }

    if (showActivityDialog) {
        AlertDialog(
            onDismissRequest = { showActivityDialog = false },
            title = { Text("Account Audit Trail") },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(activityLogs) { log ->
                        Column {
                            Text(log.action, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge)
                            Text(log.summary ?: "", style = MaterialTheme.typography.bodyMedium)
                            Text(log.createdAt ?: "", style = MaterialTheme.typography.labelSmall, color = Slate)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showActivityDialog = false }) { Text("Close") } }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Permanently Delete Account?") },
            text = { Text("This irreversibly deletes your account, assets, personal documents, encrypted GridFS PDFs, warranties, insurance, and reminders. Password re-verification will be required.") },
            confirmButton = {
                Button(
                    onClick = { showDeleteConfirm = false; onRequestDeleteAccount() },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert, contentColor = PureWhite)
                ) { Text("Continue") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ChangePasswordDialog(onDismiss: () -> Unit, onConfirm: (ChangePasswordRequestDto) -> Unit) {
    var current by remember { mutableStateOf("") }
    var next by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Change Password") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = current, onValueChange = { current = it }, label = { Text("Current Password") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = next, onValueChange = { next = it }, label = { Text("New Password (min 8 chars)") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = confirm, onValueChange = { confirm = it }, label = { Text("Confirm New Password") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(enabled = current.isNotBlank() && next.length >= 8 && next == confirm, onClick = {
                onConfirm(ChangePasswordRequestDto(current, next, confirm))
            }) { Text("Update") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
