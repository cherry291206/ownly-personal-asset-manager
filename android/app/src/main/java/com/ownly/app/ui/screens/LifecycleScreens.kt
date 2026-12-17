package com.ownly.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.ownly.app.data.remote.dto.*
import com.ownly.app.ui.components.*
import com.ownly.app.ui.theme.*
import com.ownly.app.ui.utils.Formatters
import java.time.LocalDate

@Composable
fun WarrantyInsuranceScreen(
    assets: List<AssetDto>,
    warranties: List<WarrantyDto>,
    policies: List<InsuranceDto>,
    currency: String,
    onCreateWarranty: (WarrantyRequestDto, () -> Unit) -> Unit,
    onDeleteWarranty: (String) -> Unit,
    onCreateInsurance: (InsuranceRequestDto, () -> Unit) -> Unit,
    onAddClaim: (String, InsuranceClaimRequestDto) -> Unit,
    onAddPremium: (String, PremiumPaymentRequestDto) -> Unit,
    onDeleteInsurance: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var warrantyFilter by remember { mutableStateOf("ALL") }
    var showAddWarranty by remember { mutableStateOf(false) }
    var showAddInsurance by remember { mutableStateOf(false) }
    var claimPolicy by remember { mutableStateOf<InsuranceDto?>(null) }
    var premiumPolicy by remember { mutableStateOf<InsuranceDto?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Warranty & Insurance", style = MaterialTheme.typography.headlineMedium)
                Button(
                    onClick = { if (selectedTab == 0) showAddWarranty = true else showAddInsurance = true },
                    enabled = assets.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy, contentColor = PureWhite)
                ) {
                    Text(if (selectedTab == 0) "+ Warranty" else "+ Policy")
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(selected = selectedTab == 0, onClick = { selectedTab = 0 }, shape = SegmentedButtonDefaults.itemShape(0, 2)) {
                    Text("Warranties (${warranties.size})")
                }
                SegmentedButton(selected = selectedTab == 1, onClick = { selectedTab = 1 }, shape = SegmentedButtonDefaults.itemShape(1, 2)) {
                    Text("Insurance (${policies.size})")
                }
            }

            if (selectedTab == 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ALL", "ACTIVE", "EXPIRING", "EXPIRED").forEach { st ->
                        FilterChip(selected = warrantyFilter == st, onClick = { warrantyFilter = st }, label = { Text(Formatters.formatEnum(st)) })
                    }
                }
            }
        }

        if (selectedTab == 0) {
            val filtered = warranties.filter { warrantyFilter == "ALL" || it.status == warrantyFilter }
            if (filtered.isEmpty()) {
                Box(Modifier.padding(16.dp)) {
                    OwnlyEmptyState(
                        icon = Icons.Outlined.Verified,
                        title = "No warranty records",
                        description = if (assets.isEmpty()) "Register an asset first to attach warranty coverage." else "Track manufacturer and extended warranties with expiration alerts.",
                        actionLabel = if (assets.isNotEmpty()) "Add Warranty" else null,
                        onAction = { showAddWarranty = true }
                    )
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(filtered, key = { it.id }) { w ->
                        OwnlySurfaceCard(modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                                Column(Modifier.weight(1f)) {
                                    Text("${w.assetName ?: "Asset"} · ${w.provider}", fontWeight = FontWeight.Bold)
                                    Text("Expires: ${w.expirationDate}", style = MaterialTheme.typography.bodyMedium)
                                    if (!w.warrantyNumber.isNullOrBlank()) Text("No: ${w.warrantyNumber}", style = MaterialTheme.typography.labelSmall)
                                    if (!w.coverageDetails.isNullOrBlank()) Text(w.coverageDetails, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                StatusPill(
                                    w.status,
                                    when (w.status) {
                                        "ACTIVE" -> MutedEmerald
                                        "EXPIRING" -> AmberWarning
                                        else -> CrimsonAlert
                                    }
                                )
                            }
                            TextButton(onClick = { onDeleteWarranty(w.id) }) { Text("Delete", color = CrimsonAlert) }
                        }
                    }
                }
            }
        } else {
            if (policies.isEmpty()) {
                Box(Modifier.padding(16.dp)) {
                    OwnlyEmptyState(
                        icon = Icons.Outlined.Security,
                        title = "No insurance policies",
                        description = if (assets.isEmpty()) "Register an asset first to link an insurance policy." else "Track coverage limits, premiums, renewals, and claims.",
                        actionLabel = if (assets.isNotEmpty()) "Add Policy" else null,
                        onAction = { showAddInsurance = true }
                    )
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(policies, key = { it.id }) { p ->
                        OwnlySurfaceCard(modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text("${p.assetName ?: "Asset"} · ${p.provider}", fontWeight = FontWeight.Bold)
                                    Text("${p.policyType} · #${p.policyNumber}", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "Cover: ${Formatters.currency(p.coverageAmount, currency)} · Premium: ${Formatters.currency(p.premium, currency)}",
                                        style = MaterialTheme.typography.bodyMedium, color = MutedEmerald
                                    )
                                    Text("Expires: ${p.expiryDate} · Payments: ${p.premiumHistory.size} · Claims: ${p.claims.size}", style = MaterialTheme.typography.labelSmall)
                                }
                                StatusPill(p.status, if (p.status == "ACTIVE") MutedEmerald else AmberWarning)
                            }
                            if (p.claims.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                p.claims.forEach { c ->
                                    Text("Claim #${c.claimNumber} (${c.status}): ${Formatters.currency(c.claimAmount, currency)}", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { premiumPolicy = p }) { Text("+ Premium") }
                                TextButton(onClick = { claimPolicy = p }) { Text("+ Claim") }
                                TextButton(onClick = { onDeleteInsurance(p.id) }) { Text("Delete", color = CrimsonAlert) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddWarranty && assets.isNotEmpty()) {
        AddWarrantyDialog(assets, { showAddWarranty = false }) { req ->
            onCreateWarranty(req) { showAddWarranty = false }
        }
    }
    if (showAddInsurance && assets.isNotEmpty()) {
        AddInsuranceDialog(assets, { showAddInsurance = false }) { req ->
            onCreateInsurance(req) { showAddInsurance = false }
        }
    }
    if (claimPolicy != null) {
        AddClaimDialog({ claimPolicy = null }) { req ->
            onAddClaim(claimPolicy!!.id, req)
            claimPolicy = null
        }
    }
    if (premiumPolicy != null) {
        AddPremiumDialog({ premiumPolicy = null }) { req ->
            onAddPremium(premiumPolicy!!.id, req)
            premiumPolicy = null
        }
    }
}

@Composable
fun MaintenanceScreen(
    assets: List<AssetDto>,
    records: List<MaintenanceDto>,
    currency: String,
    onCreate: (MaintenanceRequestDto, () -> Unit) -> Unit,
    onDelete: (String) -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }
    val totalSpend = records.sumOf { it.amountPaid }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Maintenance & Service", style = MaterialTheme.typography.headlineMedium)
                    Text("Total expenditure: ${Formatters.currency(totalSpend, currency)}", style = MaterialTheme.typography.bodyMedium, color = MutedEmerald, fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = { showAdd = true },
                    enabled = assets.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy, contentColor = PureWhite)
                ) { Text("+ Log Service") }
            }
        }

        if (records.isEmpty()) {
            Box(Modifier.padding(16.dp)) {
                OwnlyEmptyState(
                    icon = Icons.Outlined.Build,
                    title = "No service history",
                    description = if (assets.isEmpty()) "Register an asset first to log maintenance." else "Log repairs, preventive servicing, and recurring maintenance schedules.",
                    actionLabel = if (assets.isNotEmpty()) "Log Maintenance" else null,
                    onAction = { showAdd = true }
                )
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(records, key = { it.id }) { m ->
                    OwnlySurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text("${m.assetName ?: "Asset"} · ${m.serviceType}", fontWeight = FontWeight.Bold)
                                Text("Date: ${m.serviceDate} · Provider: ${m.serviceProvider ?: "—"}", style = MaterialTheme.typography.bodyMedium)
                                if (!m.nextMaintenanceDate.isNullOrBlank()) {
                                    Text("Next due: ${m.nextMaintenanceDate}", style = MaterialTheme.typography.labelSmall, color = AmberWarning)
                                }
                            }
                            Text(Formatters.currency(m.amountPaid, currency), fontWeight = FontWeight.Bold, color = AntiqueGold)
                        }
                        TextButton(onClick = { onDelete(m.id) }) { Text("Delete", color = CrimsonAlert) }
                    }
                }
            }
        }
    }

    if (showAdd && assets.isNotEmpty()) {
        AddMaintenanceDialog(assets, { showAdd = false }) { req ->
            onCreate(req) { showAdd = false }
        }
    }
}

@Composable
fun RemindersScreen(
    reminders: List<ReminderDto>,
    notifications: List<NotificationDto>,
    onCreateReminder: (ReminderRequestDto, () -> Unit) -> Unit,
    onSnooze: (String, String) -> Unit,
    onComplete: (String) -> Unit,
    onDelete: (String) -> Unit,
    onMarkNotificationRead: (String) -> Unit
) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var showAdd by remember { mutableStateOf(false) }

    var hasNotifPermission by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasNotifPermission = granted
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Reminders & Alerts", style = MaterialTheme.typography.headlineMedium)
                Button(
                    onClick = { showAdd = true },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy, contentColor = PureWhite)
                ) { Text("+ Reminder") }
            }

            if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                OwnlySurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Enable notifications for upcoming expiries & maintenance.", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        TextButton(onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                            Text("Allow")
                        }
                    }
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(selected = tab == 0, onClick = { tab = 0 }, shape = SegmentedButtonDefaults.itemShape(0, 2)) {
                    Text("Reminders (${reminders.size})")
                }
                SegmentedButton(selected = tab == 1, onClick = { tab = 1 }, shape = SegmentedButtonDefaults.itemShape(1, 2)) {
                    Text("History (${notifications.size})")
                }
            }
        }

        if (tab == 0) {
            if (reminders.isEmpty()) {
                Box(Modifier.padding(16.dp)) {
                    OwnlyEmptyState(
                        icon = Icons.Outlined.Notifications,
                        title = "No active reminders",
                        description = "Add custom reminders for property taxes, loan payments, renewals, or document updates.",
                        actionLabel = "Create Reminder",
                        onAction = { showAdd = true }
                    )
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(reminders, key = { it.id }) { r ->
                        OwnlySurfaceCard(modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text(r.title, fontWeight = FontWeight.Bold)
                                    Text("${Formatters.formatEnum(r.reminderType)} · Due ${r.dueDate}", style = MaterialTheme.typography.bodyMedium)
                                    if (!r.description.isNullOrBlank()) Text(r.description, style = MaterialTheme.typography.labelSmall)
                                }
                                StatusPill(r.status, if (r.status == "COMPLETED") MutedEmerald else AntiqueGold)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (r.status != "COMPLETED") {
                                    TextButton(onClick = { onComplete(r.id) }) { Text("Complete") }
                                    TextButton(onClick = {
                                        val nextWeek = LocalDate.now().plusDays(7).toString()
                                        onSnooze(r.id, nextWeek)
                                    }) { Text("Snooze +7d") }
                                }
                                TextButton(onClick = { onDelete(r.id) }) { Text("Delete", color = CrimsonAlert) }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(notifications, key = { it.id }) { n ->
                    OwnlySurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(n.title, fontWeight = FontWeight.Bold)
                                Text(n.message, style = MaterialTheme.typography.bodyMedium)
                            }
                            if (!n.read) {
                                TextButton(onClick = { onMarkNotificationRead(n.id) }) { Text("Mark Read") }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        AddReminderDialog({ showAdd = false }) { req ->
            onCreateReminder(req) { showAdd = false }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AssetPickerField(assets: List<AssetDto>, selectedId: String, onSelect: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = open, onExpandedChange = { open = it }) {
        OutlinedTextField(
            value = assets.firstOrNull { it.id == selectedId }?.name ?: "",
            onValueChange = {}, readOnly = true, label = { Text("Asset *") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(open) },
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            assets.forEach { a -> DropdownMenuItem(text = { Text(a.name) }, onClick = { onSelect(a.id); open = false }) }
        }
    }
}

@Composable
private fun AddWarrantyDialog(assets: List<AssetDto>, onDismiss: () -> Unit, onSave: (WarrantyRequestDto) -> Unit) {
    var assetId by remember { mutableStateOf(assets.first().id) }
    var provider by remember { mutableStateOf("") }
    var number by remember { mutableStateOf("") }
    var startDate by remember { mutableStateOf(LocalDate.now().toString()) }
    var expDate by remember { mutableStateOf(LocalDate.now().plusYears(1).toString()) }
    var coverage by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Warranty") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AssetPickerField(assets, assetId) { assetId = it }
                OutlinedTextField(value = provider, onValueChange = { provider = it }, label = { Text("Provider *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = number, onValueChange = { number = it }, label = { Text("Warranty Number") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = startDate, onValueChange = { startDate = it }, label = { Text("Start Date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = expDate, onValueChange = { expDate = it }, label = { Text("Expiration Date (YYYY-MM-DD) *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = coverage, onValueChange = { coverage = it }, label = { Text("Coverage Details") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(enabled = provider.isNotBlank() && expDate.isNotBlank(), onClick = {
                onSave(WarrantyRequestDto(assetId, provider.trim(), number.ifBlank { null }, startDate.ifBlank { null }, expDate.trim(), coverage.ifBlank { null }))
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddInsuranceDialog(assets: List<AssetDto>, onDismiss: () -> Unit, onSave: (InsuranceRequestDto) -> Unit) {
    var assetId by remember { mutableStateOf(assets.first().id) }
    var provider by remember { mutableStateOf("") }
    var policyNo by remember { mutableStateOf("") }
    var policyType by remember { mutableStateOf("Comprehensive") }
    var coverage by remember { mutableStateOf("") }
    var premium by remember { mutableStateOf("") }
    var expiryDate by remember { mutableStateOf(LocalDate.now().plusYears(1).toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Insurance Policy") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AssetPickerField(assets, assetId) { assetId = it }
                OutlinedTextField(value = provider, onValueChange = { provider = it }, label = { Text("Provider *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = policyNo, onValueChange = { policyNo = it }, label = { Text("Policy Number *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = policyType, onValueChange = { policyType = it }, label = { Text("Policy Type *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = coverage, onValueChange = { coverage = it }, label = { Text("Coverage Amount *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = premium, onValueChange = { premium = it }, label = { Text("Premium *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = expiryDate, onValueChange = { expiryDate = it }, label = { Text("Expiry Date (YYYY-MM-DD) *") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = provider.isNotBlank() && policyNo.isNotBlank() && coverage.toDoubleOrNull() != null && premium.toDoubleOrNull() != null,
                onClick = {
                    onSave(InsuranceRequestDto(assetId, provider.trim(), policyNo.trim(), policyType.trim(), coverage.toDouble(), premium.toDouble(), LocalDate.now().toString(), expiryDate.trim()))
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddClaimDialog(onDismiss: () -> Unit, onSave: (InsuranceClaimRequestDto) -> Unit) {
    var claimNo by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Insurance Claim") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = claimNo, onValueChange = { claimNo = it }, label = { Text("Claim Number *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Claim Amount *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(enabled = claimNo.isNotBlank() && amount.toDoubleOrNull() != null, onClick = {
                onSave(InsuranceClaimRequestDto(claimNo.trim(), LocalDate.now().toString(), amount.toDouble(), "SUBMITTED", desc.ifBlank { null }))
            }) { Text("Submit") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddPremiumDialog(onDismiss: () -> Unit, onSave: (PremiumPaymentRequestDto) -> Unit) {
    var amount by remember { mutableStateOf("") }
    var ref by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Premium Payment") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Amount *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = ref, onValueChange = { ref = it }, label = { Text("Payment Reference") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(enabled = amount.toDoubleOrNull() != null, onClick = {
                onSave(PremiumPaymentRequestDto(amount.toDouble(), LocalDate.now().toString(), ref.ifBlank { null }, null))
            }) { Text("Record") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddMaintenanceDialog(assets: List<AssetDto>, onDismiss: () -> Unit, onSave: (MaintenanceRequestDto) -> Unit) {
    var assetId by remember { mutableStateOf(assets.first().id) }
    var serviceType by remember { mutableStateOf("") }
    var provider by remember { mutableStateOf("") }
    var serviceDate by remember { mutableStateOf(LocalDate.now().toString()) }
    var amountPaid by remember { mutableStateOf("") }
    var nextDate by remember { mutableStateOf("") }
    var recurrenceMonths by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Maintenance") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AssetPickerField(assets, assetId) { assetId = it }
                OutlinedTextField(value = serviceType, onValueChange = { serviceType = it }, label = { Text("Service Type *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = provider, onValueChange = { provider = it }, label = { Text("Service Provider") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = serviceDate, onValueChange = { serviceDate = it }, label = { Text("Service Date (YYYY-MM-DD) *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = amountPaid, onValueChange = { amountPaid = it }, label = { Text("Amount Paid *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = nextDate, onValueChange = { nextDate = it }, label = { Text("Next Service Date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = recurrenceMonths, onValueChange = { recurrenceMonths = it }, label = { Text("Recurrence (Months)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(enabled = serviceType.isNotBlank() && amountPaid.toDoubleOrNull() != null, onClick = {
                onSave(MaintenanceRequestDto(assetId, serviceType.trim(), provider.ifBlank { null }, serviceDate.trim(), null, amountPaid.toDouble(), nextDate.ifBlank { null }, recurrenceMonths.toIntOrNull()))
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddReminderDialog(onDismiss: () -> Unit, onSave: (ReminderRequestDto) -> Unit) {
    var title by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(Formatters.REMINDER_TYPES.last()) }
    var dueDate by remember { mutableStateOf(LocalDate.now().plusDays(7).toString()) }
    var recurrenceDays by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Reminder") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title *") }, modifier = Modifier.fillMaxWidth())
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Formatters.REMINDER_TYPES.forEach { t ->
                        FilterChip(selected = type == t, onClick = { type = t }, label = { Text(Formatters.formatEnum(t)) })
                    }
                }
                OutlinedTextField(value = dueDate, onValueChange = { dueDate = it }, label = { Text("Due Date (YYYY-MM-DD) *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = recurrenceDays, onValueChange = { recurrenceDays = it }, label = { Text("Repeat Every N Days (Optional)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(enabled = title.isNotBlank() && dueDate.isNotBlank(), onClick = {
                onSave(ReminderRequestDto(title.trim(), desc.ifBlank { null }, type, null, null, dueDate.trim(), recurrenceDays.toIntOrNull()))
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
