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
import com.ownly.app.data.remote.dto.AssetDocumentDto
import com.ownly.app.data.remote.dto.AssetDto
import com.ownly.app.ui.components.*
import com.ownly.app.ui.theme.*
import com.ownly.app.ui.utils.Formatters

@Composable
fun AssetDocumentsScreen(
    documents: List<AssetDocumentDto>,
    assets: List<AssetDto>,
    uploadProgress: Float?,
    preselectedAssetId: String?,
    readUriSummary: (Uri) -> Pair<String, Long>?,
    onUploadPdf: (assetId: String?, title: String, category: String, issueDate: String?, expiryDate: String?, notes: String?, Uri, () -> Unit) -> Unit,
    onReplacePdf: (docId: String, title: String?, category: String?, issueDate: String?, expiryDate: String?, notes: String?, Uri?, () -> Unit) -> Unit,
    onPreviewPdf: (AssetDocumentDto) -> Unit,
    onDeletePdf: (String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var expiryFilter by remember { mutableStateOf("ALL") }
    var showUploadDialog by remember { mutableStateOf(preselectedAssetId != null) }
    var replacingDoc by remember { mutableStateOf<AssetDocumentDto?>(null) }

    val filtered = remember(documents, search, selectedCategory, expiryFilter) {
        val q = search.trim().lowercase()
        documents.filter { d ->
            (selectedCategory == null || d.category == selectedCategory) &&
                    (q.isEmpty() || d.title.lowercase().contains(q) || d.originalFilename.lowercase().contains(q) || (d.assetName?.lowercase()?.contains(q) == true))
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
                Column {
                    Text("Asset Documents", style = MaterialTheme.typography.headlineMedium)
                    Text("Encrypted PDF storage in MongoDB GridFS", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(
                    onClick = { showUploadDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy, contentColor = PureWhite)
                ) {
                    Icon(Icons.Outlined.UploadFile, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Upload PDF")
                }
            }

            if (uploadProgress != null) {
                LinearProgressIndicator(
                    progress = { uploadProgress },
                    modifier = Modifier.fillMaxWidth(),
                    color = AntiqueGold
                )
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search title, filename, or asset...") },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = selectedCategory == null, onClick = { selectedCategory = null }, label = { Text("All") })
                Formatters.ASSET_DOCUMENT_CATEGORIES.forEach { cat ->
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
                    icon = Icons.Outlined.PictureAsPdf,
                    title = "No asset PDFs uploaded",
                    description = "Upload sale deeds, purchase invoices, vehicle RCs, warranty certificates, and service records.",
                    actionLabel = "Upload Asset PDF",
                    onAction = { showUploadDialog = true }
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { doc ->
                    OwnlySurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(doc.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    listOfNotNull(
                                        doc.assetName?.takeIf { it.isNotBlank() },
                                        Formatters.formatEnum(doc.category),
                                        Formatters.formatFileSize(doc.fileSize)
                                    ).joinToString(" · "),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(doc.originalFilename, style = MaterialTheme.typography.labelSmall, color = Slate)
                                if (!doc.expiryDate.isNullOrBlank()) {
                                    Text("Expires: ${doc.expiryDate}", style = MaterialTheme.typography.labelSmall, color = AmberWarning)
                                }
                            }
                            StatusPill("AES-256", MutedEmerald)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onPreviewPdf(doc) }) {
                                Icon(Icons.Outlined.Visibility, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("View / Export")
                            }
                            TextButton(onClick = { replacingDoc = doc }) { Text("Replace") }
                            TextButton(onClick = { onDeletePdf(doc.id) }) { Text("Delete", color = CrimsonAlert) }
                        }
                    }
                }
            }
        }
    }

    if (showUploadDialog) {
        UploadOrReplaceAssetPdfDialog(
            existing = null,
            assets = assets,
            preselectedAssetId = preselectedAssetId,
            readUriSummary = readUriSummary,
            onDismiss = { showUploadDialog = false },
            onSubmit = { assetId, title, category, issueDate, expiryDate, notes, uri ->
                if (uri != null) {
                    onUploadPdf(assetId, title, category, issueDate, expiryDate, notes, uri) {
                        showUploadDialog = false
                    }
                }
            }
        )
    }

    if (replacingDoc != null) {
        UploadOrReplaceAssetPdfDialog(
            existing = replacingDoc,
            assets = assets,
            preselectedAssetId = replacingDoc?.assetId,
            readUriSummary = readUriSummary,
            onDismiss = { replacingDoc = null },
            onSubmit = { _, title, category, issueDate, expiryDate, notes, uri ->
                onReplacePdf(replacingDoc!!.id, title, category, issueDate, expiryDate, notes, uri) {
                    replacingDoc = null
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UploadOrReplaceAssetPdfDialog(
    existing: AssetDocumentDto?,
    assets: List<AssetDto>,
    preselectedAssetId: String?,
    readUriSummary: (Uri) -> Pair<String, Long>?,
    onDismiss: () -> Unit,
    onSubmit: (assetId: String?, title: String, category: String, issueDate: String?, expiryDate: String?, notes: String?, uri: Uri?) -> Unit
) {
    var selectedAssetId by remember { mutableStateOf(preselectedAssetId ?: assets.firstOrNull()?.id) }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: Formatters.ASSET_DOCUMENT_CATEGORIES.first()) }
    var issueDate by remember { mutableStateOf(existing?.issueDate ?: "") }
    var expiryDate by remember { mutableStateOf(existing?.expiryDate ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var pickedSummary by remember { mutableStateOf<Pair<String, Long>?>(null) }

    var assetMenu by remember { mutableStateOf(false) }
    var catMenu by remember { mutableStateOf(false) }

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            pickedUri = uri
            pickedSummary = readUriSummary(uri)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Upload Asset PDF" else "Replace Asset Document") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (existing == null) {
                    ExposedDropdownMenuBox(expanded = assetMenu, onExpandedChange = { assetMenu = it }) {
                        val assetName = assets.firstOrNull { it.id == selectedAssetId }?.name ?: "Unlinked / General"
                        OutlinedTextField(
                            value = assetName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Associated Asset") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(assetMenu) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = assetMenu, onDismissRequest = { assetMenu = false }) {
                            assets.forEach { a ->
                                DropdownMenuItem(text = { Text(a.name) }, onClick = { selectedAssetId = a.id; assetMenu = false })
                            }
                        }
                    }
                }

                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Document Title *") }, modifier = Modifier.fillMaxWidth())

                ExposedDropdownMenuBox(expanded = catMenu, onExpandedChange = { catMenu = it }) {
                    OutlinedTextField(
                        value = Formatters.formatEnum(category),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Document Category *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(catMenu) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = catMenu, onDismissRequest = { catMenu = false }) {
                        Formatters.ASSET_DOCUMENT_CATEGORIES.forEach { c ->
                            DropdownMenuItem(text = { Text(Formatters.formatEnum(c)) }, onClick = { category = c; catMenu = false })
                        }
                    }
                }

                OutlinedTextField(value = issueDate, onValueChange = { issueDate = it }, label = { Text("Issue Date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = expiryDate, onValueChange = { expiryDate = it }, label = { Text("Expiry Date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())

                OutlinedButton(
                    onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.AttachFile, null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (pickedSummary != null) "Change Selected PDF" else "Choose PDF from Device *")
                }

                if (pickedSummary != null) {
                    Text(
                        "Selected: ${pickedSummary!!.first} (${Formatters.formatFileSize(pickedSummary!!.second)})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedEmerald
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank() && (existing != null || pickedUri != null),
                onClick = {
                    onSubmit(
                        selectedAssetId, title.trim(), category,
                        issueDate.ifBlank { null }, expiryDate.ifBlank { null }, notes.ifBlank { null }, pickedUri
                    )
                }
            ) { Text(if (existing == null) "Upload" else "Update") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
