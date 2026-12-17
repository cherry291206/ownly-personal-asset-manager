package com.ownly.app.ui.screens

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ownly.app.data.local.PendingSyncActionEntity
import com.ownly.app.data.remote.dto.*
import com.ownly.app.data.repository.ApiResult
import com.ownly.app.data.repository.OwnlyRepository
import com.ownly.app.worker.SyncWorker
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File

data class MainUiState(
    val isLoading: Boolean = false,
    val fromCache: Boolean = false,
    val error: String? = null,
    val toast: String? = null,
    val uploadProgress: Float? = null,
    val dashboard: DashboardDto? = null,
    val assets: List<AssetDto> = emptyList(),
    val selectedAssetDetail: AssetDetailDto? = null,
    val assetDocuments: List<AssetDocumentDto> = emptyList(),
    val personalDocuments: List<PersonalDocumentDto> = emptyList(),
    val warranties: List<WarrantyDto> = emptyList(),
    val insurancePolicies: List<InsuranceDto> = emptyList(),
    val maintenanceRecords: List<MaintenanceDto> = emptyList(),
    val reminders: List<ReminderDto> = emptyList(),
    val notifications: List<NotificationDto> = emptyList(),
    val activityLogs: List<ActivityLogDto> = emptyList(),
    val searchResults: GlobalSearchDto? = null,
    val previewPdf: Pair<String, File>? = null,
    val revealedNumbers: Map<String, String> = emptyMap(),
    val needsReauthForAction: (() -> Unit)? = null,
    val reauthError: String? = null,
    val reauthLoading: Boolean = false
)

class MainViewModel(
    private val appContext: Context,
    private val repo: OwnlyRepository
) : ViewModel() {

    private val _state = MutableStateFlow(MainUiState())
    val state: StateFlow<MainUiState> = _state.asStateFlow()

    val currentUser: StateFlow<UserProfileDto?> = repo.currentUserFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val isOnline: StateFlow<Boolean> = repo.isOnlineFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val serverUrl: StateFlow<String> = repo.serverUrlFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val lastSyncAt: StateFlow<String?> = repo.lastSyncAtFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val pendingSyncActions: StateFlow<List<PendingSyncActionEntity>> = currentUser
        .flatMapLatest { user ->
            if (user == null) flowOf(emptyList()) else repo.observePendingSync(user.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            currentUser.collectLatest { user ->
                if (user != null) {
                    refreshAll()
                }
            }
        }
        viewModelScope.launch {
            isOnline.collectLatest { online ->
                val user = currentUser.value
                if (online && user != null) {
                    val synced = repo.flushPendingSyncQueue(user.id)
                    if (synced > 0) {
                        _state.update { it.copy(toast = "Synced $synced queued item(s) to cloud") }
                        refreshAll()
                    }
                }
            }
        }
    }

    fun clearBanner() {
        _state.update { it.copy(error = null, toast = null) }
    }

    fun closePdfPreview() {
        _state.update { it.copy(previewPdf = null) }
    }

    fun clearSelectedAssetDetail() {
        _state.update { it.copy(selectedAssetDetail = null) }
    }

    fun dismissReauth() {
        _state.update { it.copy(needsReauthForAction = null, reauthError = null, reauthLoading = false) }
    }

    fun submitReauth(password: String) {
        val pending = _state.value.needsReauthForAction ?: return
        viewModelScope.launch {
            _state.update { it.copy(reauthLoading = true, reauthError = null) }
            when (val res = repo.reauthenticate(password)) {
                is ApiResult.Success -> {
                    _state.update { it.copy(reauthLoading = false, needsReauthForAction = null, reauthError = null) }
                    pending()
                }
                is ApiResult.Error -> {
                    _state.update { it.copy(reauthLoading = false, reauthError = res.message) }
                }
            }
        }
    }

    fun triggerSyncNow() {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            val count = repo.flushPendingSyncQueue(user.id)
            SyncWorker.enqueueNow(appContext)
            refreshAll()
            _state.update {
                it.copy(
                    isLoading = false,
                    toast = if (count > 0) "Synced $count queued item(s)" else "Synchronized with cloud"
                )
            }
        }
    }

    fun refreshAll() {
        val userId = currentUser.value?.id ?: return
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            val dashRes = repo.getDashboard(userId)
            val assetsRes = repo.listAssets(userId)
            val docsRes = repo.listAssetDocuments(userId)
            val vaultRes = repo.listPersonalDocuments(userId)
            val warRes = repo.listWarranties()
            val insRes = repo.listInsurance()
            val maintRes = repo.listMaintenance()
            val remRes = repo.listReminders(userId)
            val notifRes = repo.listNotifications()

            _state.update { curr ->
                curr.copy(
                    isLoading = false,
                    fromCache = (dashRes as? ApiResult.Success)?.fromCache == true ||
                            (assetsRes as? ApiResult.Success)?.fromCache == true,
                    dashboard = (dashRes as? ApiResult.Success)?.data ?: curr.dashboard,
                    assets = (assetsRes as? ApiResult.Success)?.data ?: curr.assets,
                    assetDocuments = (docsRes as? ApiResult.Success)?.data ?: curr.assetDocuments,
                    personalDocuments = (vaultRes as? ApiResult.Success)?.data ?: curr.personalDocuments,
                    warranties = (warRes as? ApiResult.Success)?.data ?: curr.warranties,
                    insurancePolicies = (insRes as? ApiResult.Success)?.data ?: curr.insurancePolicies,
                    maintenanceRecords = (maintRes as? ApiResult.Success)?.data ?: curr.maintenanceRecords,
                    reminders = (remRes as? ApiResult.Success)?.data ?: curr.reminders,
                    notifications = (notifRes as? ApiResult.Success)?.data ?: curr.notifications,
                    error = listOfNotNull(
                        (dashRes as? ApiResult.Error)?.takeUnless { it.offline }?.message
                    ).firstOrNull()
                )
            }
        }
    }

    // ---- Global Search ----
    fun runGlobalSearch(query: String) {
        if (query.isBlank()) {
            _state.update { it.copy(searchResults = null) }
            return
        }
        viewModelScope.launch {
            when (val res = repo.globalSearch(query)) {
                is ApiResult.Success -> _state.update { it.copy(searchResults = res.data) }
                is ApiResult.Error -> _state.update { it.copy(error = res.message) }
            }
        }
    }

    // ---- Assets ----
    fun loadAssets(search: String? = null, category: String? = null, sortBy: String? = null, sortDir: String? = null) {
        val userId = currentUser.value?.id ?: return
        viewModelScope.launch {
            when (val res = repo.listAssets(userId, search, category, sortBy, sortDir)) {
                is ApiResult.Success -> _state.update { it.copy(assets = res.data, fromCache = res.fromCache) }
                is ApiResult.Error -> _state.update { it.copy(error = res.message) }
            }
        }
    }

    fun loadAssetDetail(assetId: String) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            when (val res = repo.getAssetDetail(assetId)) {
                is ApiResult.Success -> _state.update { it.copy(isLoading = false, selectedAssetDetail = res.data) }
                is ApiResult.Error -> _state.update { it.copy(isLoading = false, error = res.message) }
            }
        }
    }

    fun saveAsset(editingId: String?, req: AssetRequestDto, onDone: () -> Unit) {
        val userId = currentUser.value?.id ?: return
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            val res = if (editingId == null) repo.createAsset(userId, req) else repo.updateAsset(editingId, req)
            when (res) {
                is ApiResult.Success -> {
                    _state.update { it.copy(isLoading = false, toast = "Asset saved to cloud") }
                    refreshAll()
                    if (editingId != null) loadAssetDetail(editingId)
                    onDone()
                }
                is ApiResult.Error -> {
                    _state.update { it.copy(isLoading = false, error = res.message) }
                    if (res.offline) onDone()
                }
            }
        }
    }

    fun deleteAsset(assetId: String, onDone: () -> Unit) {
        viewModelScope.launch {
            when (val res = repo.deleteAsset(assetId)) {
                is ApiResult.Success -> {
                    _state.update { it.copy(toast = "Asset deleted", selectedAssetDetail = null) }
                    refreshAll()
                    onDone()
                }
                is ApiResult.Error -> _state.update { it.copy(error = res.message) }
            }
        }
    }

    fun addValuation(assetId: String, req: ValuationRequestDto) {
        viewModelScope.launch {
            when (val res = repo.addValuation(assetId, req)) {
                is ApiResult.Success -> {
                    _state.update { it.copy(toast = "Valuation recorded") }
                    loadAssetDetail(assetId)
                    refreshAll()
                }
                is ApiResult.Error -> _state.update { it.copy(error = res.message) }
            }
        }
    }

    fun addOwnershipEvent(assetId: String, req: OwnershipEventRequestDto) {
        viewModelScope.launch {
            when (val res = repo.addOwnershipEvent(assetId, req)) {
                is ApiResult.Success -> {
                    _state.update { it.copy(toast = "Ownership event recorded") }
                    loadAssetDetail(assetId)
                    refreshAll()
                }
                is ApiResult.Error -> _state.update { it.copy(error = res.message) }
            }
        }
    }

    // ---- Asset Documents ----
    fun readUriSummary(uri: Uri) = repo.readUriFileSummary(uri)

    fun uploadAssetPdf(
        assetId: String?,
        title: String,
        category: String,
        issueDate: String?,
        expiryDate: String?,
        notes: String?,
        fileUri: Uri,
        onDone: () -> Unit
    ) {
        val userId = currentUser.value?.id ?: return
        viewModelScope.launch {
            _state.update { it.copy(uploadProgress = 0.05f, error = null) }
            when (val res = repo.uploadAssetDocument(userId, assetId, title, category, issueDate, expiryDate, notes, fileUri) { p ->
                _state.update { it.copy(uploadProgress = p) }
            }) {
                is ApiResult.Success -> {
                    _state.update { it.copy(uploadProgress = null, toast = "Encrypted PDF uploaded to GridFS") }
                    refreshAll()
                    if (!assetId.isNullOrBlank()) loadAssetDetail(assetId)
                    onDone()
                }
                is ApiResult.Error -> {
                    _state.update { it.copy(uploadProgress = null, error = res.message) }
                    if (res.offline) onDone()
                }
            }
        }
    }

    fun replaceAssetPdf(
        docId: String,
        title: String?,
        category: String?,
        issueDate: String?,
        expiryDate: String?,
        notes: String?,
        fileUri: Uri?,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _state.update { it.copy(uploadProgress = 0.05f, error = null) }
            when (val res = repo.replaceAssetDocument(docId, title, category, issueDate, expiryDate, notes, fileUri) { p ->
                _state.update { it.copy(uploadProgress = p) }
            }) {
                is ApiResult.Success -> {
                    _state.update { it.copy(uploadProgress = null, toast = "Document updated") }
                    refreshAll()
                    onDone()
                }
                is ApiResult.Error -> _state.update { it.copy(uploadProgress = null, error = res.message) }
            }
        }
    }

    fun previewAssetPdf(doc: AssetDocumentDto) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            when (val res = repo.downloadAssetDocumentToCache(doc.id, doc.originalFilename)) {
                is ApiResult.Success -> _state.update { it.copy(isLoading = false, previewPdf = doc.title to res.data) }
                is ApiResult.Error -> _state.update { it.copy(isLoading = false, error = res.message) }
            }
        }
    }

    fun deleteAssetDocument(docId: String) {
        viewModelScope.launch {
            when (val res = repo.deleteAssetDocument(docId)) {
                is ApiResult.Success -> {
                    _state.update { it.copy(toast = "Document deleted") }
                    refreshAll()
                }
                is ApiResult.Error -> _state.update { it.copy(error = res.message) }
            }
        }
    }

    // ---- Personal Document Vault ----
    fun uploadPersonalDocument(
        category: String,
        title: String,
        nameOnDoc: String?,
        docNumber: String?,
        authority: String?,
        issueDate: String?,
        expiryDate: String?,
        notes: String?,
        pdfUri: Uri?,
        imageUri: Uri?,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _state.update { it.copy(uploadProgress = 0.05f, error = null) }
            when (val res = repo.uploadPersonalDocument(
                category, title, nameOnDoc, docNumber, authority, issueDate, expiryDate, notes, pdfUri, imageUri
            ) { p -> _state.update { it.copy(uploadProgress = p) } }) {
                is ApiResult.Success -> {
                    _state.update { it.copy(uploadProgress = null, toast = "Personal document secured in cloud vault") }
                    refreshAll()
                    onDone()
                }
                is ApiResult.Error -> _state.update { it.copy(uploadProgress = null, error = res.message) }
            }
        }
    }

    fun replacePersonalDocument(
        docId: String,
        title: String?,
        docNumber: String?,
        expiryDate: String?,
        notes: String?,
        pdfUri: Uri?,
        imageUri: Uri?,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _state.update { it.copy(uploadProgress = 0.05f, error = null) }
            when (val res = repo.replacePersonalDocument(docId, title, docNumber, expiryDate, notes, pdfUri, imageUri) { p ->
                _state.update { it.copy(uploadProgress = p) }
            }) {
                is ApiResult.Success -> {
                    _state.update { it.copy(uploadProgress = null, toast = "Vault record updated") }
                    refreshAll()
                    onDone()
                }
                is ApiResult.Error -> _state.update { it.copy(uploadProgress = null, error = res.message) }
            }
        }
    }

    fun revealPersonalNumber(docId: String) {
        viewModelScope.launch {
            when (val res = repo.revealPersonalNumber(docId)) {
                is ApiResult.Success -> _state.update {
                    it.copy(revealedNumbers = it.revealedNumbers + (docId to res.data))
                }
                is ApiResult.Error -> {
                    if (res.requiresReauth) {
                        _state.update { it.copy(needsReauthForAction = { revealPersonalNumber(docId) }) }
                    } else _state.update { it.copy(error = res.message) }
                }
            }
        }
    }

    fun hidePersonalNumber(docId: String) {
        _state.update { it.copy(revealedNumbers = it.revealedNumbers - docId) }
    }

    fun previewPersonalPdf(doc: PersonalDocumentDto) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            when (val res = repo.downloadPersonalPdfToCache(doc.id, doc.pdfFilename ?: "document.pdf")) {
                is ApiResult.Success -> _state.update { it.copy(isLoading = false, previewPdf = doc.title to res.data) }
                is ApiResult.Error -> {
                    if (res.requiresReauth) {
                        _state.update { it.copy(isLoading = false, needsReauthForAction = { previewPersonalPdf(doc) }) }
                    } else _state.update { it.copy(isLoading = false, error = res.message) }
                }
            }
        }
    }

    fun deletePersonalDocument(docId: String) {
        viewModelScope.launch {
            when (val res = repo.deletePersonalDocument(docId)) {
                is ApiResult.Success -> {
                    _state.update { it.copy(toast = "Personal document permanently deleted") }
                    refreshAll()
                }
                is ApiResult.Error -> _state.update { it.copy(error = res.message) }
            }
        }
    }

    // ---- Warranties, Insurance, Maintenance, Reminders ----
    fun createWarranty(req: WarrantyRequestDto, onDone: () -> Unit) {
        viewModelScope.launch {
            when (val res = repo.createWarranty(req)) {
                is ApiResult.Success -> { _state.update { it.copy(toast = "Warranty saved") }; refreshAll(); onDone() }
                is ApiResult.Error -> _state.update { it.copy(error = res.message) }
            }
        }
    }

    fun deleteWarranty(id: String) {
        viewModelScope.launch {
            when (val res = repo.deleteWarranty(id)) {
                is ApiResult.Success -> { _state.update { it.copy(toast = "Warranty deleted") }; refreshAll() }
                is ApiResult.Error -> _state.update { it.copy(error = res.message) }
            }
        }
    }

    fun createInsurance(req: InsuranceRequestDto, onDone: () -> Unit) {
        viewModelScope.launch {
            when (val res = repo.createInsurance(req)) {
                is ApiResult.Success -> { _state.update { it.copy(toast = "Insurance policy saved") }; refreshAll(); onDone() }
                is ApiResult.Error -> _state.update { it.copy(error = res.message) }
            }
        }
    }

    fun addClaim(policyId: String, req: InsuranceClaimRequestDto) {
        viewModelScope.launch {
            when (val res = repo.addInsuranceClaim(policyId, req)) {
                is ApiResult.Success -> { _state.update { it.copy(toast = "Claim recorded") }; refreshAll() }
                is ApiResult.Error -> _state.update { it.copy(error = res.message) }
            }
        }
    }

    fun addPremium(policyId: String, req: PremiumPaymentRequestDto) {
        viewModelScope.launch {
            when (val res = repo.addInsurancePremium(policyId, req)) {
                is ApiResult.Success -> { _state.update { it.copy(toast = "Premium payment recorded") }; refreshAll() }
                is ApiResult.Error -> _state.update { it.copy(error = res.message) }
            }
        }
    }

    fun deleteInsurance(id: String) {
        viewModelScope.launch {
            when (val res = repo.deleteInsurance(id)) {
                is ApiResult.Success -> { _state.update { it.copy(toast = "Policy deleted") }; refreshAll() }
                is ApiResult.Error -> _state.update { it.copy(error = res.message) }
            }
        }
    }

    fun createMaintenance(req: MaintenanceRequestDto, onDone: () -> Unit) {
        viewModelScope.launch {
            when (val res = repo.createMaintenance(req)) {
                is ApiResult.Success -> { _state.update { it.copy(toast = "Maintenance logged") }; refreshAll(); onDone() }
                is ApiResult.Error -> _state.update { it.copy(error = res.message) }
            }
        }
    }

    fun deleteMaintenance(id: String) {
        viewModelScope.launch {
            when (val res = repo.deleteMaintenance(id)) {
                is ApiResult.Success -> { _state.update { it.copy(toast = "Record deleted") }; refreshAll() }
                is ApiResult.Error -> _state.update { it.copy(error = res.message) }
            }
        }
    }

    fun createReminder(req: ReminderRequestDto, onDone: () -> Unit) {
        viewModelScope.launch {
            when (val res = repo.createReminder(req)) {
                is ApiResult.Success -> { _state.update { it.copy(toast = "Reminder created") }; refreshAll(); onDone() }
                is ApiResult.Error -> _state.update { it.copy(error = res.message) }
            }
        }
    }

    fun snoozeReminder(id: String, snoozeUntil: String) {
        viewModelScope.launch {
            when (val res = repo.snoozeReminder(id, snoozeUntil)) {
                is ApiResult.Success -> { _state.update { it.copy(toast = "Reminder snoozed") }; refreshAll() }
                is ApiResult.Error -> _state.update { it.copy(error = res.message) }
            }
        }
    }

    fun completeReminder(id: String) {
        viewModelScope.launch {
            when (val res = repo.completeReminder(id)) {
                is ApiResult.Success -> { _state.update { it.copy(toast = "Reminder updated") }; refreshAll() }
                is ApiResult.Error -> _state.update { it.copy(error = res.message) }
            }
        }
    }

    fun deleteReminder(id: String) {
        viewModelScope.launch {
            when (val res = repo.deleteReminder(id)) {
                is ApiResult.Success -> { _state.update { it.copy(toast = "Reminder deleted") }; refreshAll() }
                is ApiResult.Error -> _state.update { it.copy(error = res.message) }
            }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            repo.markNotificationRead(id)
            refreshAll()
        }
    }

    // ---- Profile & Account ----
    fun updateProfile(req: UpdateProfileRequestDto) {
        viewModelScope.launch {
            when (val res = repo.updateProfile(req)) {
                is ApiResult.Success -> _state.update { it.copy(toast = "Profile & settings saved") }
                is ApiResult.Error -> _state.update { it.copy(error = res.message) }
            }
        }
    }

    fun changePassword(req: ChangePasswordRequestDto, onDone: () -> Unit) {
        viewModelScope.launch {
            when (val res = repo.changePassword(req)) {
                is ApiResult.Success -> { _state.update { it.copy(toast = "Password updated") }; onDone() }
                is ApiResult.Error -> _state.update { it.copy(error = res.message) }
            }
        }
    }

    fun loadActivityLogs() {
        viewModelScope.launch {
            when (val res = repo.getActivityLogs()) {
                is ApiResult.Success -> _state.update { it.copy(activityLogs = res.data) }
                is ApiResult.Error -> _state.update { it.copy(error = res.message) }
            }
        }
    }

    fun saveServerUrl(url: String) {
        viewModelScope.launch {
            repo.tokenStore.setServerBaseUrl(url)
            _state.update { it.copy(toast = "Server endpoint updated") }
        }
    }

    fun logout() {
        viewModelScope.launch { repo.logout() }
    }

    fun requestDeleteAccount() {
        val reauth = repo.tokenStore.getValidReauthToken()
        if (reauth == null) {
            _state.update { it.copy(needsReauthForAction = { requestDeleteAccount() }) }
            return
        }
        viewModelScope.launch {
            when (val res = repo.deleteAccount(reauth)) {
                is ApiResult.Success -> {}
                is ApiResult.Error -> _state.update { it.copy(error = res.message) }
            }
        }
    }
}
