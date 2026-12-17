package com.ownly.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ownly.app.data.remote.dto.PersonalDocumentDto
import com.ownly.app.ui.components.*
import com.ownly.app.ui.theme.*
import com.ownly.app.ui.utils.Formatters

@Composable
fun PersonalVaultScreen(
    documents: List<PersonalDocumentDto>,
    revealedNumbers: Map<String, String>,
    uploadProgress: Float?,
    readUriSummary: (Uri) -> Pair<String, Long>?,
    onCreateDoc: (category: String, title: String, nameOnDoc: String?, docNumber: String?, authority: String?, issueDate: String?, expiryDate: String?, notes: String?, pdfUri: Uri?, imageUri: Uri?, () -> Unit) -> Unit,
    onReplaceDoc: (docId: String, title: String?, docNumber: String?, expiryDate: String?, notes: String?, pdfUri: Uri?, imageUri: Uri?, () -> Unit) -> Unit,
    onRevealNumber: (String) -> Unit,
    onHideNumber: (String) -> Unit,
    onPreviewPdf: (PersonalDocumentDto) -> Unit,
    onDeleteDoc: (String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var expiryFilter by remember { mutableStateOf("ALL") }
    var showCreate by remember { mutableStateOf(false) }
    var editingDoc by remember { mutableStateOf<PersonalDocumentDto?>(null) }
    var historyDoc by remember { mutableStateOf<PersonalDocumentDto?>(null) }

    val filtered = remember(documents, search, selectedCategory, expiryFilter) {
        val q = search.trim().lowercase()
        val today = java.time.LocalDate.now()
        documents.filter { d ->
            val catOk = selectedCategory == null || d.category == selectedCategory
            val qOk = q.isEmpty() || d.title.lowercase().contains(q) || (d.nameOnDocument?.lowercase()?.contains(q) == true)
            val expDate = d.expiryDate?.let { runCatching { java.time.LocalDate.parse(it) }.getOrNull() }
            val expOk = when (expiryFilter) {
                "EXPIRED" -> expDate != null && expDate.isBefore(today)
                "EXPIRING" -> expDate != null && !expDate.isBefore(today) && !expDate.isAfter(today.plusDays(30))
                else -> true
            }
            catOk && qOk && expOk
        }
    }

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
                Column(modifier = Modifier.weight(1f)) {
                    Text("My Personal Documents", style = MaterialTheme.typography.headlineMedium)
                    Text("Identity & personal vault (isolated & AES-256-GCM encrypted)", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(
                    onClick = { showCreate = true },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy, contentColor = PureWhite)
                ) {
                    Icon(Icons.Outlined.Add, null)
                    Spacer(Modifier.width(4.dp))
                    Text("Add")
                }
            }

            OwnlySurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Shield, null, tint = AntiqueGold)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Documents and ID numbers are encrypted at rest, masked by default, and require password re-verification to reveal or download. OWNLY stores user-uploaded copies and does not claim government verification.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            if (uploadProgress != null) {
                LinearProgressIndicator(progress = { uploadProgress }, modifier = Modifier.fillMaxWidth(), color = AntiqueGold)
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search personal documents...") },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = expiryFilter == "ALL", onClick = { expiryFilter = "ALL" }, label = { Text("All Status") })
                FilterChip(selected = expiryFilter == "EXPIRING", onClick = { expiryFilter = "EXPIRING" }, label = { Text("Expiring Soon") })
                FilterChip(selected = expiryFilter == "EXPIRED", onClick = { expiryFilter = "EXPIRED" }, label = { Text("Expired") })
            }

            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = selectedCategory == null, onClick = { selectedCategory = null }, label = { Text("All Types") })
                Formatters.PERSONAL_DOCUMENT_CATEGORIES.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text(Formatters.formatEnum(cat)) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.padding(16.dp)) {
                OwnlyEmptyState(
                    icon = Icons.Outlined.Badge,
                    title = "Personal Vault is empty",
                    description = "Securely store Aadhaar, PAN, Driving Licence, Passport, Voter ID, Educational & Bank documents.",
                    actionLabel = "Upload Personal Document",
                    onAction = { showCreate = true }
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { doc ->
                    val revealed = revealedNumbers[doc.id]
                    OwnlySurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(doc.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(Formatters.formatEnum(doc.category), style = MaterialTheme.typography.labelLarge, color = AntiqueGold)
                                if (!doc.nameOnDocument.isNullOrBlank()) {
                                    Text("Name: ${doc.nameOnDocument}", style = MaterialTheme.typography.bodyMedium)
                                }
                                if (doc.hasDocumentNumber) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            "ID: ${revealed ?: (doc.maskedDocumentNumber ?: "XXXX")}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                        TextButton(onClick = {
                                            if (revealed == null) onRevealNumber(doc.id) else onHideNumber(doc.id)
                                        }) {
                                            Text(if (revealed == null) "Reveal" else "Mask")
                                        }
                                    }
                                }
                                if (!doc.issuingAuthority.isNullOrBlank()) {
                                    Text("Authority: ${doc.issuingAuthority}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (!doc.expiryDate.isNullOrBlank()) {
                                    Text("Expiry: ${doc.expiryDate}", style = MaterialTheme.typography.labelSmall, color = AmberWarning)
                                }
                            }
                            StatusPill("Encrypted", MutedEmerald)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (!doc.pdfFilename.isNullOrBlank()) {
                                OutlinedButton(onClick = { onPreviewPdf(doc) }) {
                                    Icon(Icons.Outlined.LockOpen, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("View PDF")
                                }
                            }
                            TextButton(onClick = { editingDoc = doc }) { Text("Replace / Edit") }
                            TextButton(onClick = { historyDoc = doc }) { Text("History (${doc.uploadHistory.size})") }
                            TextButton(onClick = { onDeleteDoc(doc.id) }) { Text("Delete", color = CrimsonAlert) }
                        }
                    }
                }
            }
        }
    }

    if (showCreate || editingDoc != null) {
        PersonalDocDialog(
            existing = editingDoc,
            readUriSummary = readUriSummary,
            onDismiss = { showCreate = false; editingDoc = null },
            onSubmit = { cat, title, nameOnDoc, docNo, auth, issue, expiry, notes, pdfUri, imgUri ->
                if (editingDoc == null) {
                    onCreateDoc(cat, title, nameOnDoc, docNo, auth, issue, expiry, notes, pdfUri, imgUri) {
                        showCreate = false
                    }
                } else {
                    onReplaceDoc(editingDoc!!.id, title, docNo, expiry, notes, pdfUri, imgUri) {
                        editingDoc = null
                    }
                }
            }
        )
    }

    if (historyDoc != null) {
        AlertDialog(
            onDismissRequest = { historyDoc = null },
            title = { Text("Upload History · ${historyDoc!!.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (historyDoc!!.uploadHistory.isEmpty()) {
                        Text("No upload versions recorded.")
                    } else {
                        historyDoc!!.uploadHistory.forEach { h ->
                            Text("${h.action} · ${h.fileType} · ${h.filename} (${Formatters.formatFileSize(h.sizeBytes)})", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { historyDoc = null }) { Text("Close") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PersonalDocDialog(
    existing: PersonalDocumentDto?,
    readUriSummary: (Uri) -> Pair<String, Long>?,
    onDismiss: () -> Unit,
    onSubmit: (category: String, title: String, nameOnDoc: String?, docNumber: String?, authority: String?, issue: String?, expiry: String?, notes: String?, pdfUri: Uri?, imageUri: Uri?) -> Unit
) {
    var category by remember { mutableStateOf(existing?.category ?: Formatters.PERSONAL_DOCUMENT_CATEGORIES.first()) }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var nameOnDoc by remember { mutableStateOf(existing?.nameOnDocument ?: "") }
    var docNumber by remember { mutableStateOf("") }
    var authority by remember { mutableStateOf(existing?.issuingAuthority ?: "") }
    var issueDate by remember { mutableStateOf(existing?.issueDate ?: "") }
    var expiryDate by remember { mutableStateOf(existing?.expiryDate ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var pdfUri by remember { mutableStateOf<Uri?>(null) }
    var pdfSummary by remember { mutableStateOf<Pair<String, Long>?>(null) }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var imageSummary by remember { mutableStateOf<Pair<String, Long>?>(null) }
    var catMenu by remember { mutableStateOf(false) }

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { pdfUri = uri; pdfSummary = readUriSummary(uri) }
    }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { imageUri = uri; imageSummary = readUriSummary(uri) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Personal Document" else "Update / Replace Document") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (existing == null) {
                    ExposedDropdownMenuBox(expanded = catMenu, onExpandedChange = { catMenu = it }) {
                        OutlinedTextField(
                            value = Formatters.formatEnum(category),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Category *") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(catMenu) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = catMenu, onDismissRequest = { catMenu = false }) {
                            Formatters.PERSONAL_DOCUMENT_CATEGORIES.forEach { c ->
                                DropdownMenuItem(text = { Text(Formatters.formatEnum(c)) }, onClick = { category = c; catMenu = false })
                            }
                        }
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Document Title *") }, modifier = Modifier.fillMaxWidth())
                if (existing == null) {
                    OutlinedTextField(value = nameOnDoc, onValueChange = { nameOnDoc = it }, label = { Text("Name on Document (Optional)") }, modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(value = docNumber, onValueChange = { docNumber = it }, label = { Text("Document Number (Encrypted & Masked)") }, modifier = Modifier.fillMaxWidth())
                if (existing == null) {
                    OutlinedTextField(value = authority, onValueChange = { authority = it }, label = { Text("Issuing Authority") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = issueDate, onValueChange = { issueDate = it }, label = { Text("Issue Date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(value = expiryDate, onValueChange = { expiryDate = it }, label = { Text("Expiry Date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())

                OutlinedButton(onClick = { pdfPicker.launch(arrayOf("application/pdf")) }, modifier = Modifier.fillMaxWidth()) {
                    Text(pdfSummary?.let { "PDF: ${it.first} (${Formatters.formatFileSize(it.second)})" } ?: "Attach PDF")
                }
                OutlinedButton(onClick = { imagePicker.launch(arrayOf("image/jpeg", "image/png", "image/webp")) }, modifier = Modifier.fillMaxWidth()) {
                    Text(imageSummary?.let { "Image: ${it.first}" } ?: "Attach Optional Image")
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank() && (existing != null || pdfUri != null || imageUri != null),
                onClick = {
                    onSubmit(
                        category, title.trim(), nameOnDoc.ifBlank { null }, docNumber.ifBlank { null },
                        authority.ifBlank { null }, issueDate.ifBlank { null }, expiryDate.ifBlank { null },
                        notes.ifBlank { null }, pdfUri, imageUri
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
