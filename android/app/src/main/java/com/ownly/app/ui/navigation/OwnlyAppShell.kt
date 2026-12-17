package com.ownly.app.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ownly.app.ui.components.OfflineAndSyncBanner
import com.ownly.app.ui.components.PdfViewerDialog
import com.ownly.app.ui.components.ReauthDialog
import com.ownly.app.ui.screens.*
import com.ownly.app.ui.theme.AntiqueGold
import com.ownly.app.ui.theme.Ivory
import com.ownly.app.ui.theme.RoyalNavy

enum class OwnlySection(val label: String, val icon: ImageVector) {
    DASHBOARD("Dashboard", Icons.Outlined.Dashboard),
    ASSETS("My Assets", Icons.Outlined.Inventory2),
    ASSET_DOCS("Asset Docs", Icons.Outlined.Description),
    PERSONAL_VAULT("Personal Vault", Icons.Outlined.Badge),
    WARRANTY_INSURANCE("Warranty & Insurance", Icons.Outlined.Security),
    MAINTENANCE("Maintenance", Icons.Outlined.Build),
    REMINDERS("Reminders", Icons.Outlined.Notifications),
    REPORTS("Reports", Icons.Outlined.Analytics),
    PROFILE("Profile & Settings", Icons.Outlined.Settings)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OwnlyAppShell(
    viewModel: MainViewModel,
    widthSizeClass: WindowWidthSizeClass
) {
    val state by viewModel.state.collectAsState()
    val user by viewModel.currentUser.collectAsState()
    val isOnline by viewModel.isOnline.collectAsState()
    val serverUrl by viewModel.serverUrl.collectAsState()
    val lastSyncAt by viewModel.lastSyncAt.collectAsState()
    val pendingActions by viewModel.pendingSyncActions.collectAsState()

    var currentSection by remember { mutableStateOf(OwnlySection.DASHBOARD) }
    var showMoreSheet by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var preselectedAssetForUpload by remember { mutableStateOf<String?>(null) }

    val currency = user?.currency ?: "INR"
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.toast, state.error) {
        val msg = state.toast ?: state.error
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    val useRail = widthSizeClass != WindowWidthSizeClass.Compact

    // If an Asset Detail is open, render it full-screen cleanly
    val activeDetail = state.selectedAssetDetail
    if (activeDetail != null) {
        AssetDetailScreen(
            detail = activeDetail,
            currency = currency,
            onBack = { viewModel.clearSelectedAssetDetail() },
            onSaveAsset = { id, req, done -> viewModel.saveAsset(id, req, done) },
            onDeleteAsset = { id -> viewModel.deleteAsset(id) {} },
            onAddValuation = { id, req -> viewModel.addValuation(id, req) },
            onAddOwnershipEvent = { id, req -> viewModel.addOwnershipEvent(id, req) },
            onPreviewPdf = { doc -> viewModel.previewAssetPdf(doc) },
            onUploadPdfToAsset = { assetId ->
                preselectedAssetForUpload = assetId
                currentSection = OwnlySection.ASSET_DOCS
                viewModel.clearSelectedAssetDetail()
            }
        )
        state.previewPdf?.let { (title, file) ->
            PdfViewerDialog(title = title, pdfFile = file, onDismiss = { viewModel.closePdfPreview() })
        }
        return
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = RoyalNavy,
                    titleContentColor = Ivory,
                    actionIconContentColor = Ivory
                ),
                title = {
                    Column {
                        Text("OWNLY", style = MaterialTheme.typography.titleLarge, color = AntiqueGold, fontWeight = FontWeight.Bold)
                        Text(currentSection.label, style = MaterialTheme.typography.labelSmall, color = Ivory.copy(alpha = 0.8f))
                    }
                },
                actions = {
                    IconButton(onClick = { showSearchDialog = true }) {
                        Icon(Icons.Outlined.Search, contentDescription = "Global Search")
                    }
                    IconButton(onClick = { viewModel.triggerSyncNow() }) {
                        Icon(Icons.Outlined.Sync, contentDescription = "Sync Now")
                    }
                    IconButton(onClick = { currentSection = OwnlySection.REMINDERS }) {
                        BadgedBox(badge = {
                            val unread = state.notifications.count { !it.read }
                            if (unread > 0) Badge { Text(unread.toString()) }
                        }) {
                            Icon(Icons.Outlined.Notifications, contentDescription = "Reminders")
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (!useRail) {
                NavigationBar {
                    listOf(
                        OwnlySection.DASHBOARD,
                        OwnlySection.ASSETS,
                        OwnlySection.ASSET_DOCS,
                        OwnlySection.PERSONAL_VAULT
                    ).forEach { sec ->
                        NavigationBarItem(
                            selected = currentSection == sec,
                            onClick = { preselectedAssetForUpload = null; currentSection = sec },
                            icon = { Icon(sec.icon, contentDescription = sec.label) },
                            label = { Text(sec.label, maxLines = 1) }
                        )
                    }
                    NavigationBarItem(
                        selected = currentSection.ordinal >= OwnlySection.WARRANTY_INSURANCE.ordinal,
                        onClick = { showMoreSheet = true },
                        icon = { Icon(Icons.Outlined.Apps, contentDescription = "More") },
                        label = { Text("More") }
                    )
                }
            }
        }
    ) { padding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (useRail) {
                NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                    OwnlySection.entries.forEach { sec ->
                        NavigationRailItem(
                            selected = currentSection == sec,
                            onClick = { preselectedAssetForUpload = null; currentSection = sec },
                            icon = { Icon(sec.icon, contentDescription = sec.label) },
                            label = { Text(sec.label, maxLines = 1) }
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                OfflineAndSyncBanner(
                    isOnline = isOnline,
                    pendingCount = pendingActions.size,
                    onRetrySync = { viewModel.triggerSyncNow() }
                )

                when (currentSection) {
                    OwnlySection.DASHBOARD -> DashboardScreen(
                        dashboard = state.dashboard,
                        currency = currency,
                        isLoading = state.isLoading,
                        onRefresh = { viewModel.refreshAll() },
                        onNavigateAssets = { currentSection = OwnlySection.ASSETS },
                        onOpenAsset = { id -> viewModel.loadAssetDetail(id) },
                        onNavigateAddAsset = { currentSection = OwnlySection.ASSETS },
                        onNavigatePersonalVault = { currentSection = OwnlySection.PERSONAL_VAULT }
                    )
                    OwnlySection.ASSETS -> AssetsScreen(
                        assets = state.assets,
                        currency = currency,
                        onFilterChange = { q, cat, sBy, sDir -> viewModel.loadAssets(q, cat, sBy, sDir) },
                        onSaveAsset = { id, req, done -> viewModel.saveAsset(id, req, done) },
                        onOpenAsset = { id -> viewModel.loadAssetDetail(id) }
                    )
                    OwnlySection.ASSET_DOCS -> AssetDocumentsScreen(
                        documents = state.assetDocuments,
                        assets = state.assets,
                        uploadProgress = state.uploadProgress,
                        preselectedAssetId = preselectedAssetForUpload,
                        readUriSummary = { viewModel.readUriSummary(it) },
                        onUploadPdf = { assetId, title, cat, issue, exp, notes, uri, done ->
                            preselectedAssetForUpload = null
                            viewModel.uploadAssetPdf(assetId, title, cat, issue, exp, notes, uri, done)
                        },
                        onReplacePdf = { docId, title, cat, issue, exp, notes, uri, done ->
                            viewModel.replaceAssetPdf(docId, title, cat, issue, exp, notes, uri, done)
                        },
                        onPreviewPdf = { doc -> viewModel.previewAssetPdf(doc) },
                        onDeletePdf = { id -> viewModel.deleteAssetDocument(id) }
                    )
                    OwnlySection.PERSONAL_VAULT -> PersonalVaultScreen(
                        documents = state.personalDocuments,
                        revealedNumbers = state.revealedNumbers,
                        uploadProgress = state.uploadProgress,
                        readUriSummary = { viewModel.readUriSummary(it) },
                        onCreateDoc = { cat, title, nameOnDoc, docNo, auth, issue, exp, notes, pdf, img, done ->
                            viewModel.uploadPersonalDocument(cat, title, nameOnDoc, docNo, auth, issue, exp, notes, pdf, img, done)
                        },
                        onReplaceDoc = { docId, title, docNo, exp, notes, pdf, img, done ->
                            viewModel.replacePersonalDocument(docId, title, docNo, exp, notes, pdf, img, done)
                        },
                        onRevealNumber = { id -> viewModel.revealPersonalNumber(id) },
                        onHideNumber = { id -> viewModel.hidePersonalNumber(id) },
                        onPreviewPdf = { doc -> viewModel.previewPersonalPdf(doc) },
                        onDeleteDoc = { id -> viewModel.deletePersonalDocument(id) }
                    )
                    OwnlySection.WARRANTY_INSURANCE -> WarrantyInsuranceScreen(
                        assets = state.assets,
                        warranties = state.warranties,
                        policies = state.insurancePolicies,
                        currency = currency,
                        onCreateWarranty = { req, done -> viewModel.createWarranty(req, done) },
                        onDeleteWarranty = { id -> viewModel.deleteWarranty(id) },
                        onCreateInsurance = { req, done -> viewModel.createInsurance(req, done) },
                        onAddClaim = { pid, req -> viewModel.addClaim(pid, req) },
                        onAddPremium = { pid, req -> viewModel.addPremium(pid, req) },
                        onDeleteInsurance = { id -> viewModel.deleteInsurance(id) }
                    )
                    OwnlySection.MAINTENANCE -> MaintenanceScreen(
                        assets = state.assets,
                        records = state.maintenanceRecords,
                        currency = currency,
                        onCreate = { req, done -> viewModel.createMaintenance(req, done) },
                        onDelete = { id -> viewModel.deleteMaintenance(id) }
                    )
                    OwnlySection.REMINDERS -> RemindersScreen(
                        reminders = state.reminders,
                        notifications = state.notifications,
                        onCreateReminder = { req, done -> viewModel.createReminder(req, done) },
                        onSnooze = { id, until -> viewModel.snoozeReminder(id, until) },
                        onComplete = { id -> viewModel.completeReminder(id) },
                        onDelete = { id -> viewModel.deleteReminder(id) },
                        onMarkNotificationRead = { id -> viewModel.markNotificationRead(id) }
                    )
                    OwnlySection.REPORTS -> ReportsAnalyticsScreen(
                        dashboard = state.dashboard,
                        currency = currency
                    )
                    OwnlySection.PROFILE -> ProfileSettingsScreen(
                        user = user,
                        serverUrl = serverUrl,
                        lastSyncAt = lastSyncAt,
                        activityLogs = state.activityLogs,
                        onUpdateProfile = { viewModel.updateProfile(it) },
                        onChangePassword = { req, done -> viewModel.changePassword(req, done) },
                        onLoadActivityLogs = { viewModel.loadActivityLogs() },
                        onSaveServerUrl = { viewModel.saveServerUrl(it) },
                        onLogout = { viewModel.logout() },
                        onRequestDeleteAccount = { viewModel.requestDeleteAccount() }
                    )
                }
            }
        }
    }

    if (showMoreSheet) {
        ModalBottomSheet(onDismissRequest = { showMoreSheet = false }) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("All OWNLY Modules", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 8.dp))
                listOf(
                    OwnlySection.WARRANTY_INSURANCE,
                    OwnlySection.MAINTENANCE,
                    OwnlySection.REMINDERS,
                    OwnlySection.REPORTS,
                    OwnlySection.PROFILE
                ).forEach { sec ->
                    ListItem(
                        headlineContent = { Text(sec.label) },
                        leadingContent = { Icon(sec.icon, contentDescription = null, tint = AntiqueGold) },
                        modifier = Modifier.clickable {
                            currentSection = sec
                            showMoreSheet = false
                        }
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showSearchDialog) {
        var q by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSearchDialog = false },
            title = { Text("Global Search") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = q,
                        onValueChange = { q = it; viewModel.runGlobalSearch(it) },
                        placeholder = { Text("Search assets, docs, warranties, reminders...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    val hits = state.searchResults?.hits.orEmpty()
                    LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                        items(hits) { hit ->
                            ListItem(
                                headlineContent = { Text(hit.title) },
                                supportingContent = { Text("${hit.type} · ${hit.subtitle.orEmpty()}") },
                                modifier = Modifier.clickable {
                                    showSearchDialog = false
                                    when (hit.type) {
                                        "ASSET" -> viewModel.loadAssetDetail(hit.id)
                                        "ASSET_DOCUMENT" -> currentSection = OwnlySection.ASSET_DOCS
                                        "PERSONAL_DOCUMENT" -> currentSection = OwnlySection.PERSONAL_VAULT
                                        "WARRANTY", "INSURANCE" -> currentSection = OwnlySection.WARRANTY_INSURANCE
                                        "MAINTENANCE" -> currentSection = OwnlySection.MAINTENANCE
                                        "REMINDER" -> currentSection = OwnlySection.REMINDERS
                                    }
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSearchDialog = false }) { Text("Close") } }
        )
    }

    state.previewPdf?.let { (title, file) ->
        PdfViewerDialog(title = title, pdfFile = file, onDismiss = { viewModel.closePdfPreview() })
    }

    if (state.needsReauthForAction != null) {
        ReauthDialog(
            onDismiss = { viewModel.dismissReauth() },
            onConfirmPassword = { pw -> viewModel.submitReauth(pw) },
            errorMessage = state.reauthError,
            isLoading = state.reauthLoading
        )
    }
}
