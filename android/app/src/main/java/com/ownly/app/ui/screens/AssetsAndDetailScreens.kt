package com.ownly.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ownly.app.data.remote.dto.*
import com.ownly.app.ui.components.*
import com.ownly.app.ui.theme.*
import com.ownly.app.ui.utils.Formatters
import java.time.LocalDate

@Composable
fun AssetsScreen(
    assets: List<AssetDto>,
    currency: String,
    onFilterChange: (search: String?, category: String?, sortBy: String?, sortDir: String?) -> Unit,
    onSaveAsset: (editingId: String?, AssetRequestDto, onDone: () -> Unit) -> Unit,
    onOpenAsset: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var sortBy by remember { mutableStateOf("createdAt") }
    var showAddDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("My Assets", style = MaterialTheme.typography.headlineMedium)
                Button(
                    onClick = { showAddDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy, contentColor = PureWhite)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Add Asset")
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                    onFilterChange(it.ifBlank { null }, selectedCategory, sortBy, "desc")
                },
                placeholder = { Text("Search name, brand, model, serial, registration...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = {
                        selectedCategory = null
                        onFilterChange(searchQuery.ifBlank { null }, null, sortBy, "desc")
                    },
                    label = { Text("All") }
                )
                Formatters.ASSET_CATEGORIES.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = {
                            selectedCategory = if (selectedCategory == cat) null else cat
                            onFilterChange(searchQuery.ifBlank { null }, selectedCategory, sortBy, "desc")
                        },
                        label = { Text(Formatters.formatEnum(cat)) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Sort:", style = MaterialTheme.typography.labelLarge)
                FilterChip(
                    selected = sortBy == "createdAt",
                    onClick = { sortBy = "createdAt"; onFilterChange(searchQuery.ifBlank { null }, selectedCategory, sortBy, "desc") },
                    label = { Text("Newest") }
                )
                FilterChip(
                    selected = sortBy == "currentEstimatedValue",
                    onClick = { sortBy = "currentEstimatedValue"; onFilterChange(searchQuery.ifBlank { null }, selectedCategory, sortBy, "desc") },
                    label = { Text("Valuation") }
                )
                FilterChip(
                    selected = sortBy == "purchaseValue",
                    onClick = { sortBy = "purchaseValue"; onFilterChange(searchQuery.ifBlank { null }, selectedCategory, sortBy, "desc") },
                    label = { Text("Purchase") }
                )
            }
        }

        if (assets.isEmpty()) {
            Box(modifier = Modifier.padding(16.dp)) {
                OwnlyEmptyState(
                    icon = Icons.Outlined.Inventory2,
                    title = "No assets registered yet",
                    description = "Add properties, vehicles, electronics, jewellery, or collectibles to track valuations and documents.",
                    actionLabel = "Add Asset",
                    onAction = { showAddDialog = true }
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(assets, key = { it.id }) { asset ->
                    OwnlySurfaceCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onOpenAsset(asset.id) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(asset.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    listOfNotNull(Formatters.formatEnum(asset.category), asset.brand, asset.model).joinToString(" · "),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                label = asset.status,
                                color = if (asset.status == "ACTIVE") MutedEmerald else Slate
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Purchase", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(Formatters.currency(asset.purchaseValue, currency), style = MaterialTheme.typography.bodyMedium)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Current Estimate", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(Formatters.currency(asset.currentEstimatedValue, currency), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MutedEmerald)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddEditAssetDialog(
            existing = null,
            onDismiss = { showAddDialog = false },
            onSave = { req -> onSaveAsset(null, req) { showAddDialog = false } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetDetailScreen(
    detail: AssetDetailDto,
    currency: String,
    onBack: () -> Unit,
    onSaveAsset: (editingId: String, AssetRequestDto, onDone: () -> Unit) -> Unit,
    onDeleteAsset: (String) -> Unit,
    onAddValuation: (String, ValuationRequestDto) -> Unit,
    onAddOwnershipEvent: (String, OwnershipEventRequestDto) -> Unit,
    onPreviewPdf: (AssetDocumentDto) -> Unit,
    onUploadPdfToAsset: (String) -> Unit
) {
    val asset = detail.asset
    var showEdit by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showValuationDialog by remember { mutableStateOf(false) }
    var showOwnershipDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(asset.name, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showEdit = true }) { Icon(Icons.Outlined.Edit, contentDescription = "Edit") }
                    IconButton(onClick = { showDeleteConfirm = true }) { Icon(Icons.Outlined.Delete, contentDescription = "Delete", tint = CrimsonAlert) }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                OwnlySurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(Formatters.formatEnum(asset.category), style = MaterialTheme.typography.labelLarge, color = AntiqueGold)
                        StatusPill(asset.status, if (asset.status == "ACTIVE") MutedEmerald else Slate)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Purchase Value", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(Formatters.currency(asset.purchaseValue, currency), style = MaterialTheme.typography.titleMedium)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Current Estimated Value", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(Formatters.currency(asset.currentEstimatedValue, currency), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MutedEmerald)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    listOfNotNull(
                        asset.brand?.let { "Brand: $it" },
                        asset.model?.let { "Model: $it" },
                        asset.serialNumber?.let { "Serial No: $it" },
                        asset.registrationNumber?.let { "Registration No: $it" },
                        asset.purchaseDate?.let { "Purchased: $it" },
                        asset.sellerOrVendor?.let { "Vendor: $it" },
                        asset.invoiceNumber?.let { "Invoice: $it" },
                        asset.currentLocation?.let { "Location: $it" },
                        asset.ownershipType?.let { "Ownership: $it" },
                        asset.condition?.let { "Condition: $it" },
                        asset.notes?.let { "Notes: $it" }
                    ).forEach { line ->
                        Text(line, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 2.dp))
                    }
                }
            }

            // Valuation History
            item {
                OwnlySurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader("Valuation History", "Distinguishes user estimates from external appraisals", action = {
                        TextButton(onClick = { showValuationDialog = true }) { Text("+ Record") }
                    })
                    Spacer(Modifier.height(10.dp))
                    if (detail.valuationHistory.isNotEmpty()) {
                        ValuationLineChart(detail.valuationHistory, currency)
                        Spacer(Modifier.height(10.dp))
                        detail.valuationHistory.forEach { v ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${v.valuationDate} · ${Formatters.formatEnum(v.sourceType)}", fontWeight = FontWeight.Medium)
                                    if (!v.sourceLabel.isNullOrBlank()) Text(v.sourceLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(Formatters.currency(v.amount, currency), fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            // Associated PDFs
            item {
                OwnlySurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader("Asset Documents (${detail.documents.size})", action = {
                        TextButton(onClick = { onUploadPdfToAsset(asset.id) }) { Text("+ Upload PDF") }
                    })
                    Spacer(Modifier.height(8.dp))
                    if (detail.documents.isEmpty()) {
                        Text("No PDFs attached to this asset yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        detail.documents.forEach { doc ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(doc.title, fontWeight = FontWeight.Medium)
                                    Text("${Formatters.formatEnum(doc.category)} · ${Formatters.formatFileSize(doc.fileSize)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                OutlinedButton(onClick = { onPreviewPdf(doc) }) { Text("View PDF") }
                            }
                        }
                    }
                }
            }

            // Warranties & Insurance
            item {
                OwnlySurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader("Warranties & Insurance")
                    Spacer(Modifier.height(8.dp))
                    if (detail.warranties.isEmpty() && detail.insurancePolicies.isEmpty()) {
                        Text("No warranties or insurance policies linked.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        detail.warranties.forEach { w ->
                            Text("Warranty: ${w.provider} (${w.status}) · Expires ${w.expirationDate}", style = MaterialTheme.typography.bodyMedium)
                        }
                        detail.insurancePolicies.forEach { p ->
                            Text("Insurance: ${p.provider} · ${p.policyNumber} (${p.status}) · Expires ${p.expiryDate}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            // Maintenance Summary
            item {
                OwnlySurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader(
                        "Maintenance History (${detail.maintenanceRecords.size})",
                        "Total spent: ${Formatters.currency(detail.totalMaintenanceExpenditure, currency)}"
                    )
                    Spacer(Modifier.height(8.dp))
                    if (detail.maintenanceRecords.isEmpty()) {
                        Text("No service records yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        detail.maintenanceRecords.forEach { m ->
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${m.serviceDate} · ${m.serviceType}", modifier = Modifier.weight(1f))
                                Text(Formatters.currency(m.amountPaid, currency), fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            // Ownership History & Transfer/Disposal
            item {
                OwnlySurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader("Ownership History", "Preserves purchase, gift, sale, transfer, inheritance & disposal records", action = {
                        TextButton(onClick = { showOwnershipDialog = true }) { Text("+ Transfer/Dispose") }
                    })
                    Spacer(Modifier.height(8.dp))
                    detail.ownershipHistory.forEach { ev ->
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${ev.eventDate} · ${ev.eventType}", fontWeight = FontWeight.Medium)
                                if (!ev.counterparty.isNullOrBlank()) Text("Party: ${ev.counterparty}", style = MaterialTheme.typography.labelSmall)
                            }
                            if (ev.amount != null) Text(Formatters.currency(ev.amount, currency))
                        }
                    }
                }
            }
        }
    }

    if (showEdit) {
        AddEditAssetDialog(
            existing = asset,
            onDismiss = { showEdit = false },
            onSave = { req -> onSaveAsset(asset.id, req) { showEdit = false } }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Asset?") },
            text = { Text("This permanently deletes '${asset.name}' and its attached documents and history. To keep history while marking as sold/disposed, use Ownership Transfer instead.") },
            confirmButton = {
                Button(
                    onClick = { showDeleteConfirm = false; onDeleteAsset(asset.id) },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert, contentColor = PureWhite)
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } }
        )
    }

    if (showValuationDialog) {
        AddValuationDialog(
            onDismiss = { showValuationDialog = false },
            onConfirm = { req ->
                onAddValuation(asset.id, req)
                showValuationDialog = false
            }
        )
    }

    if (showOwnershipDialog) {
        AddOwnershipEventDialog(
            onDismiss = { showOwnershipDialog = false },
            onConfirm = { req ->
                onAddOwnershipEvent(asset.id, req)
                showOwnershipDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditAssetDialog(
    existing: AssetDto?,
    onDismiss: () -> Unit,
    onSave: (AssetRequestDto) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: Formatters.ASSET_CATEGORIES.first()) }
    var purchaseValue by remember { mutableStateOf(existing?.purchaseValue?.toString() ?: "") }
    var currentValue by remember { mutableStateOf(existing?.currentEstimatedValue?.toString() ?: "") }
    var brand by remember { mutableStateOf(existing?.brand ?: "") }
    var model by remember { mutableStateOf(existing?.model ?: "") }
    var serialNumber by remember { mutableStateOf(existing?.serialNumber ?: "") }
    var regNumber by remember { mutableStateOf(existing?.registrationNumber ?: "") }
    var purchaseDate by remember { mutableStateOf(existing?.purchaseDate ?: LocalDate.now().toString()) }
    var purchaseLocation by remember { mutableStateOf(existing?.purchaseLocation ?: "") }
    var seller by remember { mutableStateOf(existing?.sellerOrVendor ?: "") }
    var invoiceNumber by remember { mutableStateOf(existing?.invoiceNumber ?: "") }
    var currentLocation by remember { mutableStateOf(existing?.currentLocation ?: "") }
    var ownershipType by remember { mutableStateOf(existing?.ownershipType ?: "Individual") }
    var condition by remember { mutableStateOf(existing?.condition ?: "Good") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var categoryMenu by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(if (existing == null) "Register Asset" else "Edit Asset") },
                    navigationIcon = { IconButton(onClick = onDismiss) { Icon(Icons.Outlined.Close, null) } },
                    actions = {
                        TextButton(
                            enabled = name.isNotBlank() && purchaseValue.toDoubleOrNull() != null && currentValue.toDoubleOrNull() != null,
                            onClick = {
                                onSave(
                                    AssetRequestDto(
                                        name = name.trim(),
                                        category = category,
                                        purchaseValue = purchaseValue.toDouble(),
                                        currentEstimatedValue = currentValue.toDouble(),
                                        brand = brand.ifBlank { null },
                                        model = model.ifBlank { null },
                                        serialNumber = serialNumber.ifBlank { null },
                                        registrationNumber = regNumber.ifBlank { null },
                                        purchaseDate = purchaseDate.ifBlank { null },
                                        purchaseLocation = purchaseLocation.ifBlank { null },
                                        sellerOrVendor = seller.ifBlank { null },
                                        invoiceNumber = invoiceNumber.ifBlank { null },
                                        currentLocation = currentLocation.ifBlank { null },
                                        ownershipType = ownershipType.ifBlank { null },
                                        condition = condition.ifBlank { null },
                                        notes = notes.ifBlank { null }
                                    )
                                )
                            }
                        ) { Text("Save", fontWeight = FontWeight.Bold) }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Asset Name *") }, modifier = Modifier.fillMaxWidth())

                ExposedDropdownMenuBox(expanded = categoryMenu, onExpandedChange = { categoryMenu = it }) {
                    OutlinedTextField(
                        value = Formatters.formatEnum(category),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryMenu) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = categoryMenu, onDismissRequest = { categoryMenu = false }) {
                        Formatters.ASSET_CATEGORIES.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(Formatters.formatEnum(cat)) },
                                onClick = { category = cat; categoryMenu = false }
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = purchaseValue, onValueChange = { purchaseValue = it },
                        label = { Text("Purchase Value *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = currentValue, onValueChange = { currentValue = it },
                        label = { Text("Current Estimate *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = brand, onValueChange = { brand = it }, label = { Text("Brand") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = model, onValueChange = { model = it }, label = { Text("Model") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = serialNumber, onValueChange = { serialNumber = it }, label = { Text("Serial Number") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = regNumber, onValueChange = { regNumber = it }, label = { Text("Reg / Deed No.") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = purchaseDate, onValueChange = { purchaseDate = it }, label = { Text("Purchase Date (YYYY-MM-DD)") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = invoiceNumber, onValueChange = { invoiceNumber = it }, label = { Text("Invoice No.") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = seller, onValueChange = { seller = it }, label = { Text("Seller or Vendor") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = purchaseLocation, onValueChange = { purchaseLocation = it }, label = { Text("Purchase Location") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = currentLocation, onValueChange = { currentLocation = it }, label = { Text("Current Location") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = ownershipType, onValueChange = { ownershipType = it }, label = { Text("Ownership Type") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = condition, onValueChange = { condition = it }, label = { Text("Condition") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun AddValuationDialog(onDismiss: () -> Unit, onConfirm: (ValuationRequestDto) -> Unit) {
    var amount by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now().toString()) }
    var sourceType by remember { mutableStateOf("USER_ESTIMATE") }
    var sourceLabel by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Valuation") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = amount, onValueChange = { amount = it },
                    label = { Text("Valuation Amount *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = sourceType == "USER_ESTIMATE",
                        onClick = { sourceType = "USER_ESTIMATE" },
                        label = { Text("User Estimate") }
                    )
                    FilterChip(
                        selected = sourceType == "EXTERNAL_APPRAISAL",
                        onClick = { sourceType = "EXTERNAL_APPRAISAL" },
                        label = { Text("External Appraisal") }
                    )
                }
                OutlinedTextField(value = sourceLabel, onValueChange = { sourceLabel = it }, label = { Text("Source / Appraiser") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = amount.toDoubleOrNull() != null && date.isNotBlank(),
                onClick = {
                    onConfirm(ValuationRequestDto(amount.toDouble(), date.trim(), sourceType, sourceLabel.ifBlank { null }, notes.ifBlank { null }))
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddOwnershipEventDialog(onDismiss: () -> Unit, onConfirm: (OwnershipEventRequestDto) -> Unit) {
    val types = listOf("SALE", "GIFT", "TRANSFER", "DISPOSAL", "INHERITANCE", "PURCHASE")
    var selectedType by remember { mutableStateOf("SALE") }
    var date by remember { mutableStateOf(LocalDate.now().toString()) }
    var counterparty by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Ownership Event") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    types.forEach { t ->
                        FilterChip(selected = selectedType == t, onClick = { selectedType = t }, label = { Text(t) })
                    }
                }
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Event Date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = counterparty, onValueChange = { counterparty = it }, label = { Text("Buyer / Recipient / Party") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = amount, onValueChange = { amount = it },
                    label = { Text("Amount (Optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = date.isNotBlank(),
                onClick = {
                    onConfirm(OwnershipEventRequestDto(selectedType, date.trim(), counterparty.ifBlank { null }, amount.toDoubleOrNull(), notes.ifBlank { null }))
                }
            ) { Text("Record Event") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
