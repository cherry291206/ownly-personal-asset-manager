package com.ownly.app.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.provider.OpenableColumns
import com.google.gson.Gson
import com.ownly.app.data.local.*
import com.ownly.app.data.remote.NetworkModule
import com.ownly.app.data.remote.OwnlyApiService
import com.ownly.app.data.remote.dto.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSink
import retrofit2.Response
import java.io.File
import java.io.IOException
import java.time.Instant
import java.util.UUID

sealed class ApiResult<out T> {
    data class Success<T>(val data: T, val fromCache: Boolean = false) : ApiResult<T>()
    data class Error(val message: String, val requiresReauth: Boolean = false, val offline: Boolean = false) : ApiResult<Nothing>()
}

class ProgressRequestBody(
    private val bytes: ByteArray,
    private val contentType: String,
    private val onProgress: (Float) -> Unit
) : RequestBody() {
    override fun contentType() = contentType.toMediaTypeOrNull()
    override fun contentLength() = bytes.size.toLong()
    override fun writeTo(sink: BufferedSink) {
        val total = bytes.size.toFloat().coerceAtLeast(1f)
        var offset = 0
        val chunkSize = 8192
        while (offset < bytes.size) {
            val count = minOf(chunkSize, bytes.size - offset)
            sink.write(bytes, offset, count)
            offset += count
            onProgress((offset / total).coerceIn(0f, 1f))
        }
    }
}

data class QueuedAssetPdfPayload(
    val assetId: String?,
    val title: String,
    val category: String,
    val issueDate: String?,
    val expiryDate: String?,
    val notes: String?,
    val filename: String
)

class OwnlyRepository(
    private val context: Context,
    private val api: OwnlyApiService,
    private val db: OwnlyDatabase,
    val tokenStore: SecureTokenStore
) {
    private val dao = db.ownlyDao()
    private val gson = Gson()

    val currentUserFlow: Flow<UserProfileDto?> = tokenStore.loggedInUserFlow
    val onboardingDoneFlow: Flow<Boolean> = tokenStore.onboardingCompletedFlow
    val themePreferenceFlow: Flow<String> = tokenStore.themePreferenceFlow
    val serverUrlFlow: Flow<String> = tokenStore.serverUrlFlow
    val lastSyncAtFlow: Flow<String?> = tokenStore.lastSyncAtFlow

    val isOnlineFlow: Flow<Boolean> = callbackFlow {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        fun checkOnline(): Boolean {
            val net = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }
        trySend(checkOnline())
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { trySend(checkOnline()) }
            override fun onLost(network: Network) { trySend(checkOnline()) }
            override fun onCapabilitiesChanged(network: Network, nc: NetworkCapabilities) { trySend(checkOnline()) }
        }
        cm.registerDefaultNetworkCallback(cb)
        awaitClose { cm.unregisterNetworkCallback(cb) }
    }.distinctUntilChanged()

    fun observePendingSync(userId: String): Flow<List<PendingSyncActionEntity>> = dao.observePendingActions(userId)

    // ---- Auth ----
    suspend fun register(req: RegisterRequestDto): ApiResult<AuthResponseDto> = safeCall {
        val res = api.register(req)
        if (res.isSuccessful && res.body() != null) {
            val body = res.body()!!
            tokenStore.saveSession(body.accessToken, body.refreshToken, body.user)
            ApiResult.Success(body)
        } else errorOf(res, "Registration failed")
    }

    suspend fun login(req: LoginRequestDto): ApiResult<AuthResponseDto> = safeCall {
        val res = api.login(req)
        if (res.isSuccessful && res.body() != null) {
            val body = res.body()!!
            tokenStore.saveSession(body.accessToken, body.refreshToken, body.user)
            ApiResult.Success(body)
        } else errorOf(res, "Login failed")
    }

    suspend fun forgotPassword(email: String): ApiResult<MessageResponseDto> = safeCall {
        val res = api.forgotPassword(ForgotPasswordRequestDto(email))
        if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
        else errorOf(res, "Failed to initiate password reset")
    }

    suspend fun resetPassword(req: ResetPasswordRequestDto): ApiResult<MessageResponseDto> = safeCall {
        val res = api.resetPassword(req)
        if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
        else errorOf(res, "Password reset failed")
    }

    suspend fun changePassword(req: ChangePasswordRequestDto): ApiResult<MessageResponseDto> = safeCall {
        val res = api.changePassword(req)
        if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
        else errorOf(res, "Password change failed")
    }

    suspend fun reauthenticate(password: String): ApiResult<String> = safeCall {
        val res = api.reauthenticate(ReauthRequestDto(password))
        if (res.isSuccessful && res.body() != null) {
            val body = res.body()!!
            tokenStore.cacheReauthToken(body.reauthToken, body.expiresInSeconds)
            ApiResult.Success(body.reauthToken)
        } else errorOf(res, "Re-authentication failed")
    }

    suspend fun logout() {
        val refresh = tokenStore.getRefreshTokenBlocking()
        val userId = currentUserFlow.first()?.id
        runCatching { api.logout(LogoutRequestDto(refresh)) }
        tokenStore.clearSession()
        if (userId != null) {
            dao.clearAssets(userId)
            dao.clearAssetDocuments(userId)
            dao.clearPersonalDocuments(userId)
            dao.clearReminders(userId)
            dao.wipeDashboard(userId)
        }
    }

    suspend fun getProfile(): ApiResult<UserProfileDto> = safeCall {
        val res = api.getProfile()
        if (res.isSuccessful && res.body() != null) {
            tokenStore.saveUser(res.body()!!)
            ApiResult.Success(res.body()!!)
        } else errorOf(res, "Failed to load profile")
    }

    suspend fun updateProfile(req: UpdateProfileRequestDto): ApiResult<UserProfileDto> = safeCall {
        val res = api.updateProfile(req)
        if (res.isSuccessful && res.body() != null) {
            tokenStore.saveUser(res.body()!!)
            ApiResult.Success(res.body()!!)
        } else errorOf(res, "Failed to update profile")
    }

    suspend fun getActivityLogs(): ApiResult<List<ActivityLogDto>> = safeCall {
        val res = api.getActivityLogs()
        if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!.content)
        else errorOf(res, "Failed to load activity logs")
    }

    suspend fun deleteAccount(reauthToken: String): ApiResult<Unit> = safeCall {
        val userId = currentUserFlow.first()?.id
        val res = api.deleteAccount(reauthToken)
        if (res.isSuccessful) {
            tokenStore.clearSession()
            if (userId != null) {
                dao.wipeAssets(userId)
                dao.clearAssetDocuments(userId)
                dao.clearPersonalDocuments(userId)
                dao.clearReminders(userId)
                dao.wipeDashboard(userId)
                dao.wipePending(userId)
            }
            ApiResult.Success(Unit)
        } else errorOf(res, "Account deletion failed")
    }

    // ---- Dashboard & Global Search ----
    suspend fun getDashboard(userId: String): ApiResult<DashboardDto> = withContext(Dispatchers.IO) {
        try {
            val res = api.getDashboard()
            if (res.isSuccessful && res.body() != null) {
                val body = res.body()!!
                dao.upsertDashboard(CachedDashboardEntity(userId, gson.toJson(body), System.currentTimeMillis()))
                tokenStore.setLastSyncAt(Instant.now().toString())
                ApiResult.Success(body)
            } else {
                loadCachedDashboard(userId, parseError(res, "Unable to refresh dashboard"))
            }
        } catch (ex: IOException) {
            loadCachedDashboard(userId, "Offline mode — showing last synchronized figures")
        }
    }

    private suspend fun loadCachedDashboard(userId: String, errMsg: String): ApiResult<DashboardDto> {
        val cached = dao.observeDashboard(userId).first()
        return if (cached != null) {
            val dto = gson.fromJson(cached.jsonPayload, DashboardDto::class.java)
            ApiResult.Success(dto, fromCache = true)
        } else {
            ApiResult.Error(errMsg, offline = true)
        }
    }

    suspend fun globalSearch(query: String): ApiResult<GlobalSearchDto> = safeCall {
        val res = api.globalSearch(query)
        if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
        else errorOf(res, "Search failed")
    }

    // ---- Assets ----
    suspend fun listAssets(
        userId: String,
        search: String? = null,
        category: String? = null,
        sortBy: String? = null,
        sortDir: String? = null
    ): ApiResult<List<AssetDto>> = withContext(Dispatchers.IO) {
        try {
            val res = api.listAssets(search, category, sortBy, sortDir)
            if (res.isSuccessful && res.body() != null) {
                val items = res.body()!!
                if (search.isNullOrBlank() && category == null) {
                    dao.clearAssets(userId)
                    dao.upsertAssets(items.map {
                        CachedAssetEntity(
                            id = it.id,
                            userId = userId,
                            name = it.name,
                            category = it.category,
                            purchaseValue = it.purchaseValue,
                            currentEstimatedValue = it.currentEstimatedValue,
                            status = it.status,
                            jsonPayload = gson.toJson(it),
                            updatedAtMs = System.currentTimeMillis()
                        )
                    })
                }
                ApiResult.Success(items)
            } else {
                loadCachedAssets(userId, search, category, parseError(res, "Unable to load assets"))
            }
        } catch (ex: IOException) {
            loadCachedAssets(userId, search, category, "Offline — showing cached assets")
        }
    }

    private suspend fun loadCachedAssets(
        userId: String,
        search: String?,
        category: String?,
        errMsg: String
    ): ApiResult<List<AssetDto>> {
        val cached = dao.observeAssets(userId).first()
        if (cached.isNotEmpty()) {
            val q = search?.trim()?.lowercase().orEmpty()
            val list = cached.map { gson.fromJson(it.jsonPayload, AssetDto::class.java) }
                .filter { category == null || it.category == category }
                .filter { q.isEmpty() || it.name.lowercase().contains(q) || (it.brand?.lowercase()?.contains(q) == true) }
            return ApiResult.Success(list, fromCache = true)
        }
        return ApiResult.Error(errMsg, offline = true)
    }

    suspend fun createAsset(userId: String, req: AssetRequestDto): ApiResult<AssetDto> = withContext(Dispatchers.IO) {
        try {
            val res = api.createAsset(req)
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else errorOf(res, "Failed to save asset")
        } catch (ex: IOException) {
            val key = "asset_${userId}_${req.name}_${req.category}_${req.purchaseValue}_${System.currentTimeMillis()}"
            dao.insertPendingAction(
                PendingSyncActionEntity(
                    userId = userId,
                    idempotencyKey = key,
                    actionType = "CREATE_ASSET",
                    payloadJson = gson.toJson(req)
                )
            )
            ApiResult.Error("Offline: Asset queued for automatic sync when connectivity returns.", offline = true)
        }
    }

    suspend fun updateAsset(id: String, req: AssetRequestDto): ApiResult<AssetDto> = safeCall {
        val res = api.updateAsset(id, req)
        if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
        else errorOf(res, "Failed to update asset")
    }

    suspend fun getAssetDetail(id: String): ApiResult<AssetDetailDto> = safeCall {
        val res = api.getAssetDetail(id)
        if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
        else errorOf(res, "Failed to load asset detail")
    }

    suspend fun deleteAsset(id: String): ApiResult<Unit> = safeCall {
        val res = api.deleteAsset(id)
        if (res.isSuccessful) ApiResult.Success(Unit)
        else errorOf(res, "Failed to delete asset")
    }

    suspend fun addValuation(assetId: String, req: ValuationRequestDto): ApiResult<ValuationDto> = safeCall {
        val res = api.addValuation(assetId, req)
        if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
        else errorOf(res, "Failed to record valuation")
    }

    suspend fun addOwnershipEvent(assetId: String, req: OwnershipEventRequestDto): ApiResult<OwnershipEventDto> = safeCall {
        val res = api.addOwnershipEvent(assetId, req)
        if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
        else errorOf(res, "Failed to record ownership event")
    }

    // ---- Asset Documents ----
    suspend fun listAssetDocuments(
        userId: String,
        assetId: String? = null,
        category: String? = null,
        search: String? = null,
        expiryStatus: String? = null
    ): ApiResult<List<AssetDocumentDto>> = withContext(Dispatchers.IO) {
        try {
            val res = api.listAssetDocuments(assetId, category, search, expiryStatus)
            if (res.isSuccessful && res.body() != null) {
                val list = res.body()!!
                if (assetId == null && category == null && search.isNullOrBlank()) {
                    dao.clearAssetDocuments(userId)
                    dao.upsertAssetDocuments(list.map {
                        CachedAssetDocumentEntity(
                            id = it.id,
                            userId = userId,
                            assetId = it.assetId,
                            title = it.title,
                            category = it.category,
                            expiryDate = it.expiryDate,
                            jsonPayload = gson.toJson(it),
                            updatedAtMs = System.currentTimeMillis()
                        )
                    })
                }
                ApiResult.Success(list)
            } else {
                val cached = dao.observeAssetDocuments(userId).first()
                if (cached.isNotEmpty()) {
                    ApiResult.Success(cached.map { gson.fromJson(it.jsonPayload, AssetDocumentDto::class.java) }, fromCache = true)
                } else errorOf(res, "Failed to load asset documents")
            }
        } catch (ex: IOException) {
            val cached = dao.observeAssetDocuments(userId).first()
            if (cached.isNotEmpty()) {
                ApiResult.Success(cached.map { gson.fromJson(it.jsonPayload, AssetDocumentDto::class.java) }, fromCache = true)
            } else ApiResult.Error("Offline — no cached documents available", offline = true)
        }
    }

    suspend fun uploadAssetDocument(
        userId: String,
        assetId: String?,
        title: String,
        category: String,
        issueDate: String?,
        expiryDate: String?,
        notes: String?,
        fileUri: Uri,
        onProgress: (Float) -> Unit
    ): ApiResult<AssetDocumentDto> = withContext(Dispatchers.IO) {
        val (filename, bytes) = readUriBytes(fileUri)
            ?: return@withContext ApiResult.Error("Unable to read selected file from device")
        try {
            val part = MultipartBody.Part.createFormData(
                "file", filename, ProgressRequestBody(bytes, "application/pdf", onProgress)
            )
            val res = api.uploadAssetDocument(
                assetId?.takeIf { it.isNotBlank() }?.toPlainBody(),
                title.toPlainBody(),
                category.toPlainBody(),
                issueDate?.takeIf { it.isNotBlank() }?.toPlainBody(),
                expiryDate?.takeIf { it.isNotBlank() }?.toPlainBody(),
                notes?.takeIf { it.isNotBlank() }?.toPlainBody(),
                part
            )
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
            else errorOf(res, "Document upload failed")
        } catch (ex: IOException) {
            // Persist bytes to internal staging dir so interrupted uploads can retry without duplicates
            val stagedFile = stagePendingFile(bytes, filename)
            val key = "pdf_${userId}_${assetId.orEmpty()}_${title}_${bytes.size}"
            dao.insertPendingAction(
                PendingSyncActionEntity(
                    userId = userId,
                    idempotencyKey = key,
                    actionType = "UPLOAD_ASSET_PDF",
                    payloadJson = gson.toJson(QueuedAssetPdfPayload(assetId, title, category, issueDate, expiryDate, notes, filename)),
                    localFileUri = stagedFile.absolutePath,
                    status = "FAILED",
                    lastError = "Network interrupted during upload. Tap Retry or wait for auto-sync."
                )
            )
            ApiResult.Error("Upload interrupted due to network loss. Saved to retry queue.", offline = true)
        }
    }

    suspend fun replaceAssetDocument(
        docId: String,
        title: String?,
        category: String?,
        issueDate: String?,
        expiryDate: String?,
        notes: String?,
        fileUri: Uri?,
        onProgress: (Float) -> Unit
    ): ApiResult<AssetDocumentDto> = safeCall {
        val part = if (fileUri != null) {
            val (filename, bytes) = readUriBytes(fileUri)
                ?: return@safeCall ApiResult.Error("Unable to read replacement PDF")
            MultipartBody.Part.createFormData("file", filename, ProgressRequestBody(bytes, "application/pdf", onProgress))
        } else null
        val res = api.replaceAssetDocument(
            docId,
            title?.takeIf { it.isNotBlank() }?.toPlainBody(),
            category?.takeIf { it.isNotBlank() }?.toPlainBody(),
            issueDate?.takeIf { it.isNotBlank() }?.toPlainBody(),
            expiryDate?.takeIf { it.isNotBlank() }?.toPlainBody(),
            notes?.takeIf { it.isNotBlank() }?.toPlainBody(),
            part
        )
        if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
        else errorOf(res, "Failed to replace document")
    }

    suspend fun downloadAssetDocumentToCache(docId: String, filename: String): ApiResult<File> = withContext(Dispatchers.IO) {
        try {
            val res = api.downloadAssetDocument(docId)
            if (res.isSuccessful && res.body() != null) {
                val outFile = writeStreamToDocCache("asset_${docId}_$filename", res.body()!!.byteStream())
                ApiResult.Success(outFile)
            } else errorOf(res, "Failed to download document")
        } catch (ex: IOException) {
            val existing = File(File(context.cacheDir, "documents"), "asset_${docId}_$filename")
            if (existing.exists()) ApiResult.Success(existing, fromCache = true)
            else ApiResult.Error("Offline and document is not cached locally", offline = true)
        }
    }

    suspend fun deleteAssetDocument(docId: String): ApiResult<Unit> = safeCall {
        val res = api.deleteAssetDocument(docId)
        if (res.isSuccessful) ApiResult.Success(Unit) else errorOf(res, "Failed to delete document")
    }

    // ---- Personal Document Vault ----
    suspend fun listPersonalDocuments(
        userId: String,
        category: String? = null,
        search: String? = null,
        expiryStatus: String? = null
    ): ApiResult<List<PersonalDocumentDto>> = withContext(Dispatchers.IO) {
        try {
            val res = api.listPersonalDocuments(category, search, expiryStatus)
            if (res.isSuccessful && res.body() != null) {
                val list = res.body()!!
                if (category == null && search.isNullOrBlank() && expiryStatus == null) {
                    dao.clearPersonalDocuments(userId)
                    dao.upsertPersonalDocuments(list.map {
                        CachedPersonalDocumentEntity(
                            id = it.id,
                            userId = userId,
                            title = it.title,
                            category = it.category,
                            expiryDate = it.expiryDate,
                            jsonPayload = gson.toJson(it),
                            updatedAtMs = System.currentTimeMillis()
                        )
                    })
                }
                ApiResult.Success(list)
            } else {
                val cached = dao.observePersonalDocuments(userId).first()
                if (cached.isNotEmpty()) {
                    ApiResult.Success(cached.map { gson.fromJson(it.jsonPayload, PersonalDocumentDto::class.java) }, fromCache = true)
                } else errorOf(res, "Failed to load personal vault")
            }
        } catch (ex: IOException) {
            val cached = dao.observePersonalDocuments(userId).first()
            if (cached.isNotEmpty()) {
                ApiResult.Success(cached.map { gson.fromJson(it.jsonPayload, PersonalDocumentDto::class.java) }, fromCache = true)
            } else ApiResult.Error("Offline — no cached vault records available", offline = true)
        }
    }

    suspend fun uploadPersonalDocument(
        category: String,
        title: String,
        nameOnDocument: String?,
        documentNumber: String?,
        issuingAuthority: String?,
        issueDate: String?,
        expiryDate: String?,
        notes: String?,
        pdfUri: Uri?,
        imageUri: Uri?,
        onProgress: (Float) -> Unit
    ): ApiResult<PersonalDocumentDto> = safeCall {
        val pdfPart = pdfUri?.let {
            val (name, bytes) = readUriBytes(it) ?: return@safeCall ApiResult.Error("Unable to read PDF")
            MultipartBody.Part.createFormData("pdfFile", name, ProgressRequestBody(bytes, "application/pdf", onProgress))
        }
        val imagePart = imageUri?.let {
            val (name, bytes) = readUriBytes(it) ?: return@safeCall ApiResult.Error("Unable to read image")
            val mime = context.contentResolver.getType(it) ?: "image/jpeg"
            MultipartBody.Part.createFormData("imageFile", name, ProgressRequestBody(bytes, mime, onProgress))
        }
        val res = api.createPersonalDocument(
            category.toPlainBody(),
            title.toPlainBody(),
            nameOnDocument?.takeIf { it.isNotBlank() }?.toPlainBody(),
            documentNumber?.takeIf { it.isNotBlank() }?.toPlainBody(),
            issuingAuthority?.takeIf { it.isNotBlank() }?.toPlainBody(),
            issueDate?.takeIf { it.isNotBlank() }?.toPlainBody(),
            expiryDate?.takeIf { it.isNotBlank() }?.toPlainBody(),
            notes?.takeIf { it.isNotBlank() }?.toPlainBody(),
            pdfPart,
            imagePart
        )
        if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
        else errorOf(res, "Failed to upload personal document")
    }

    suspend fun replacePersonalDocument(
        docId: String,
        title: String?,
        documentNumber: String?,
        expiryDate: String?,
        notes: String?,
        pdfUri: Uri?,
        imageUri: Uri?,
        onProgress: (Float) -> Unit
    ): ApiResult<PersonalDocumentDto> = safeCall {
        val pdfPart = pdfUri?.let {
            val (name, bytes) = readUriBytes(it) ?: return@safeCall ApiResult.Error("Unable to read PDF")
            MultipartBody.Part.createFormData("pdfFile", name, ProgressRequestBody(bytes, "application/pdf", onProgress))
        }
        val imagePart = imageUri?.let {
            val (name, bytes) = readUriBytes(it) ?: return@safeCall ApiResult.Error("Unable to read image")
            val mime = context.contentResolver.getType(it) ?: "image/jpeg"
            MultipartBody.Part.createFormData("imageFile", name, ProgressRequestBody(bytes, mime, onProgress))
        }
        val res = api.replacePersonalDocument(
            docId, null,
            title?.takeIf { it.isNotBlank() }?.toPlainBody(),
            null,
            documentNumber?.takeIf { it.isNotBlank() }?.toPlainBody(),
            null, null,
            expiryDate?.takeIf { it.isNotBlank() }?.toPlainBody(),
            notes?.takeIf { it.isNotBlank() }?.toPlainBody(),
            pdfPart, imagePart
        )
        if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!)
        else errorOf(res, "Failed to update personal document")
    }

    suspend fun revealPersonalNumber(docId: String): ApiResult<String> {
        val reauth = tokenStore.getValidReauthToken()
            ?: return ApiResult.Error("Re-authentication required", requiresReauth = true)
        return safeCall {
            val res = api.revealPersonalNumber(docId, reauth)
            if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!.documentNumber)
            else if (res.code() == 403) {
                tokenStore.clearReauthToken()
                ApiResult.Error("Re-authentication required", requiresReauth = true)
            } else errorOf(res, "Failed to reveal document number")
        }
    }

    suspend fun downloadPersonalPdfToCache(docId: String, filename: String): ApiResult<File> {
        val reauth = tokenStore.getValidReauthToken()
            ?: return ApiResult.Error("Re-authentication required", requiresReauth = true)
        return safeCall {
            val res = api.downloadPersonalPdf(docId, reauth)
            if (res.isSuccessful && res.body() != null) {
                ApiResult.Success(writeStreamToDocCache("personal_${docId}_$filename", res.body()!!.byteStream()))
            } else if (res.code() == 403) {
                tokenStore.clearReauthToken()
                ApiResult.Error("Re-authentication required", requiresReauth = true)
            } else errorOf(res, "Failed to download PDF")
        }
    }

    suspend fun deletePersonalDocument(docId: String): ApiResult<Unit> = safeCall {
        val res = api.deletePersonalDocument(docId)
        if (res.isSuccessful) ApiResult.Success(Unit) else errorOf(res, "Failed to delete document")
    }

    // ---- Warranties, Insurance, Maintenance, Reminders, Notifications ----
    suspend fun listWarranties(status: String? = null) = safeCall {
        val res = api.listWarranties(status)
        if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!) else errorOf(res, "Failed to load warranties")
    }

    suspend fun createWarranty(req: WarrantyRequestDto) = safeCall {
        val res = api.createWarranty(req)
        if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!) else errorOf(res, "Failed to add warranty")
    }

    suspend fun deleteWarranty(id: String) = safeCall {
        val res = api.deleteWarranty(id)
        if (res.isSuccessful) ApiResult.Success(Unit) else errorOf(res, "Failed to delete warranty")
    }

    suspend fun listInsurance() = safeCall {
        val res = api.listInsurance()
        if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!) else errorOf(res, "Failed to load insurance")
    }

    suspend fun createInsurance(req: InsuranceRequestDto) = safeCall {
        val res = api.createInsurance(req)
        if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!) else errorOf(res, "Failed to add policy")
    }

    suspend fun addInsuranceClaim(policyId: String, req: InsuranceClaimRequestDto) = safeCall {
        val res = api.addClaim(policyId, req)
        if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!) else errorOf(res, "Failed to add claim")
    }

    suspend fun addInsurancePremium(policyId: String, req: PremiumPaymentRequestDto) = safeCall {
        val res = api.addPremium(policyId, req)
        if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!) else errorOf(res, "Failed to add premium")
    }

    suspend fun deleteInsurance(id: String) = safeCall {
        val res = api.deleteInsurance(id)
        if (res.isSuccessful) ApiResult.Success(Unit) else errorOf(res, "Failed to delete policy")
    }

    suspend fun listMaintenance() = safeCall {
        val res = api.listMaintenance()
        if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!) else errorOf(res, "Failed to load maintenance")
    }

    suspend fun createMaintenance(req: MaintenanceRequestDto) = safeCall {
        val res = api.createMaintenance(req)
        if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!) else errorOf(res, "Failed to save maintenance")
    }

    suspend fun deleteMaintenance(id: String) = safeCall {
        val res = api.deleteMaintenance(id)
        if (res.isSuccessful) ApiResult.Success(Unit) else errorOf(res, "Failed to delete maintenance")
    }

    suspend fun listReminders(userId: String): ApiResult<List<ReminderDto>> = withContext(Dispatchers.IO) {
        try {
            val res = api.listReminders()
            if (res.isSuccessful && res.body() != null) {
                val items = res.body()!!
                dao.clearReminders(userId)
                dao.upsertReminders(items.map {
                    CachedReminderEntity(it.id, userId, it.title, it.dueDate, it.status, gson.toJson(it), System.currentTimeMillis())
                })
                ApiResult.Success(items)
            } else {
                val cached = dao.observeReminders(userId).first()
                if (cached.isNotEmpty()) {
                    ApiResult.Success(cached.map { gson.fromJson(it.jsonPayload, ReminderDto::class.java) }, fromCache = true)
                } else errorOf(res, "Failed to load reminders")
            }
        } catch (ex: IOException) {
            val cached = dao.observeReminders(userId).first()
            if (cached.isNotEmpty()) {
                ApiResult.Success(cached.map { gson.fromJson(it.jsonPayload, ReminderDto::class.java) }, fromCache = true)
            } else ApiResult.Error("Offline — no cached reminders", offline = true)
        }
    }

    suspend fun createReminder(req: ReminderRequestDto) = safeCall {
        val res = api.createReminder(req)
        if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!) else errorOf(res, "Failed to create reminder")
    }

    suspend fun snoozeReminder(id: String, snoozeUntil: String) = safeCall {
        val res = api.snoozeReminder(id, SnoozeRequestDto(snoozeUntil))
        if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!) else errorOf(res, "Failed to snooze reminder")
    }

    suspend fun completeReminder(id: String) = safeCall {
        val res = api.completeReminder(id)
        if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!) else errorOf(res, "Failed to complete reminder")
    }

    suspend fun deleteReminder(id: String) = safeCall {
        val res = api.deleteReminder(id)
        if (res.isSuccessful) ApiResult.Success(Unit) else errorOf(res, "Failed to delete reminder")
    }

    suspend fun listNotifications() = safeCall {
        val res = api.listNotifications()
        if (res.isSuccessful && res.body() != null) ApiResult.Success(res.body()!!) else errorOf(res, "Failed to sync notifications")
    }

    suspend fun markNotificationRead(id: String) = safeCall {
        val res = api.markNotificationRead(id)
        if (res.isSuccessful) ApiResult.Success(Unit) else errorOf(res, "Failed to update notification")
    }

    // ---- Pending Sync Execution ----
    suspend fun flushPendingSyncQueue(userId: String): Int = withContext(Dispatchers.IO) {
        val actions = dao.getPendingActionsOnce(userId)
        var syncedCount = 0
        for (action in actions) {
            if (action.status == "UPLOADING") continue
            dao.updatePendingAction(action.copy(status = "UPLOADING", lastError = null))
            val ok = when (action.actionType) {
                "CREATE_ASSET" -> {
                    val req = gson.fromJson(action.payloadJson, AssetRequestDto::class.java)
                    val res = runCatching { api.createAsset(req) }.getOrNull()
                    res != null && res.isSuccessful
                }
                "UPLOAD_ASSET_PDF" -> {
                    val payload = gson.fromJson(action.payloadJson, QueuedAssetPdfPayload::class.java)
                    val file = action.localFileUri?.let { File(it) }
                    if (file == null || !file.exists()) {
                        dao.deletePendingAction(action.id)
                        false
                    } else {
                        val bytes = file.readBytes()
                        val part = MultipartBody.Part.createFormData(
                            "file", payload.filename, ProgressRequestBody(bytes, "application/pdf") {}
                        )
                        val res = runCatching {
                            api.uploadAssetDocument(
                                payload.assetId?.toPlainBody(),
                                payload.title.toPlainBody(),
                                payload.category.toPlainBody(),
                                payload.issueDate?.toPlainBody(),
                                payload.expiryDate?.toPlainBody(),
                                payload.notes?.toPlainBody(),
                                part
                            )
                        }.getOrNull()
                        if (res != null && res.isSuccessful) {
                            file.delete()
                            true
                        } else false
                    }
                }
                else -> true
            }
            if (ok) {
                dao.deletePendingAction(action.id)
                syncedCount++
            } else {
                dao.updatePendingAction(
                    action.copy(
                        status = "FAILED",
                        retryCount = action.retryCount + 1,
                        lastError = "Sync attempt failed — will retry when server is reachable"
                    )
                )
            }
        }
        if (syncedCount > 0) {
            tokenStore.setLastSyncAt(Instant.now().toString())
        }
        syncedCount
    }

    suspend fun removePendingAction(id: Long) {
        dao.deletePendingAction(id)
    }

    // ---- Helpers ----
    fun readUriFileSummary(uri: Uri): Pair<String, Long>? {
        var name = "document.pdf"
        var size = 0L
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (cursor.moveToFirst()) {
                if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
                if (sizeIdx >= 0) size = cursor.getLong(sizeIdx)
            }
        }
        return name to size
    }

    private fun readUriBytes(uri: Uri): Pair<String, ByteArray>? {
        val summary = readUriFileSummary(uri)
        val name = summary?.first ?: "document.pdf"
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        return name to bytes
    }

    private fun stagePendingFile(bytes: ByteArray, filename: String): File {
        val dir = File(context.filesDir, "pending_uploads").apply { mkdirs() }
        val target = File(dir, "${UUID.randomUUID()}_$filename")
        target.writeBytes(bytes)
        return target
    }

    private fun writeStreamToDocCache(filename: String, input: java.io.InputStream): File {
        val dir = File(context.cacheDir, "documents").apply { mkdirs() }
        val safeName = filename.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val file = File(dir, safeName)
        input.use { ins -> file.outputStream().use { out -> ins.copyTo(out) } }
        return file
    }

    private fun String.toPlainBody(): RequestBody = this.toRequestBody("text/plain".toMediaTypeOrNull())

    private suspend fun <T> safeCall(block: suspend () -> ApiResult<T>): ApiResult<T> = withContext(Dispatchers.IO) {
        try {
            block()
        } catch (ex: IOException) {
            ApiResult.Error("Unable to reach server. Check your internet connection or Server URL.", offline = true)
        } catch (ex: Exception) {
            ApiResult.Error(ex.message ?: "Unexpected error")
        }
    }

    private fun <T> errorOf(res: Response<*>, fallback: String): ApiResult<T> =
        ApiResult.Error(parseError(res, fallback), requiresReauth = res.code() == 403)

    private fun parseError(res: Response<*>, fallback: String): String {
        val body = runCatching { res.errorBody()?.string() }.getOrNull()
        return NetworkModule.parseErrorMessage(body, "$fallback (${res.code()})")
    }
}
