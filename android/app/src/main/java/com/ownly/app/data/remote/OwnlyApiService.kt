package com.ownly.app.data.remote

import com.ownly.app.data.remote.dto.*
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.*

interface OwnlyApiService {

    // ---- Auth & Account ----
    @POST("auth/register")
    suspend fun register(@Body req: RegisterRequestDto): Response<AuthResponseDto>

    @POST("auth/login")
    suspend fun login(@Body req: LoginRequestDto): Response<AuthResponseDto>

    @POST("auth/refresh")
    suspend fun refresh(@Body req: RefreshRequestDto): Response<AuthResponseDto>

    @POST("auth/logout")
    suspend fun logout(@Body req: LogoutRequestDto): Response<Unit>

    @POST("auth/forgot-password")
    suspend fun forgotPassword(@Body req: ForgotPasswordRequestDto): Response<MessageResponseDto>

    @POST("auth/reset-password")
    suspend fun resetPassword(@Body req: ResetPasswordRequestDto): Response<MessageResponseDto>

    @POST("auth/change-password")
    suspend fun changePassword(@Body req: ChangePasswordRequestDto): Response<MessageResponseDto>

    @POST("auth/reauthenticate")
    suspend fun reauthenticate(@Body req: ReauthRequestDto): Response<ReauthResponseDto>

    @GET("account/profile")
    suspend fun getProfile(): Response<UserProfileDto>

    @PUT("account/profile")
    suspend fun updateProfile(@Body req: UpdateProfileRequestDto): Response<UserProfileDto>

    @GET("account/activity")
    suspend fun getActivityLogs(@Query("page") page: Int = 0, @Query("size") size: Int = 30): Response<PageActivityResponseDto>

    @DELETE("account")
    suspend fun deleteAccount(@Header("X-Reauth-Token") reauthToken: String): Response<Unit>

    // ---- Dashboard & Search ----
    @GET("dashboard")
    suspend fun getDashboard(): Response<DashboardDto>

    @GET("search")
    suspend fun globalSearch(@Query("q") query: String): Response<GlobalSearchDto>

    // ---- Assets ----
    @GET("assets")
    suspend fun listAssets(
        @Query("search") search: String? = null,
        @Query("category") category: String? = null,
        @Query("sortBy") sortBy: String? = null,
        @Query("sortDir") sortDir: String? = null
    ): Response<List<AssetDto>>

    @POST("assets")
    suspend fun createAsset(@Body req: AssetRequestDto): Response<AssetDto>

    @GET("assets/{id}")
    suspend fun getAssetDetail(@Path("id") id: String): Response<AssetDetailDto>

    @PUT("assets/{id}")
    suspend fun updateAsset(@Path("id") id: String, @Body req: AssetRequestDto): Response<AssetDto>

    @DELETE("assets/{id}")
    suspend fun deleteAsset(@Path("id") id: String): Response<Unit>

    @POST("assets/{id}/valuations")
    suspend fun addValuation(@Path("id") assetId: String, @Body req: ValuationRequestDto): Response<ValuationDto>

    @POST("assets/{id}/ownership-events")
    suspend fun addOwnershipEvent(@Path("id") assetId: String, @Body req: OwnershipEventRequestDto): Response<OwnershipEventDto>

    @Multipart
    @POST("assets/{id}/photos")
    suspend fun uploadAssetPhoto(@Path("id") assetId: String, @Part file: MultipartBody.Part): Response<AssetDto>

    @Streaming
    @GET("assets/{id}/photos/{fileId}")
    suspend fun downloadAssetPhoto(@Path("id") assetId: String, @Path("fileId") fileId: String): Response<ResponseBody>

    // ---- Asset Documents ----
    @GET("asset-documents")
    suspend fun listAssetDocuments(
        @Query("assetId") assetId: String? = null,
        @Query("category") category: String? = null,
        @Query("search") search: String? = null,
        @Query("expiryStatus") expiryStatus: String? = null
    ): Response<List<AssetDocumentDto>>

    @Multipart
    @POST("asset-documents")
    suspend fun uploadAssetDocument(
        @Part("assetId") assetId: RequestBody?,
        @Part("title") title: RequestBody,
        @Part("category") category: RequestBody,
        @Part("issueDate") issueDate: RequestBody?,
        @Part("expiryDate") expiryDate: RequestBody?,
        @Part("notes") notes: RequestBody?,
        @Part file: MultipartBody.Part
    ): Response<AssetDocumentDto>

    @Multipart
    @PUT("asset-documents/{id}")
    suspend fun replaceAssetDocument(
        @Path("id") id: String,
        @Part("title") title: RequestBody?,
        @Part("category") category: RequestBody?,
        @Part("issueDate") issueDate: RequestBody?,
        @Part("expiryDate") expiryDate: RequestBody?,
        @Part("notes") notes: RequestBody?,
        @Part file: MultipartBody.Part?
    ): Response<AssetDocumentDto>

    @Streaming
    @GET("asset-documents/{id}/download")
    suspend fun downloadAssetDocument(@Path("id") id: String): Response<ResponseBody>

    @DELETE("asset-documents/{id}")
    suspend fun deleteAssetDocument(@Path("id") id: String): Response<Unit>

    // ---- Personal Document Vault ----
    @GET("personal-documents")
    suspend fun listPersonalDocuments(
        @Query("category") category: String? = null,
        @Query("search") search: String? = null,
        @Query("expiryStatus") expiryStatus: String? = null
    ): Response<List<PersonalDocumentDto>>

    @Multipart
    @POST("personal-documents")
    suspend fun createPersonalDocument(
        @Part("category") category: RequestBody,
        @Part("title") title: RequestBody,
        @Part("nameOnDocument") nameOnDocument: RequestBody?,
        @Part("documentNumber") documentNumber: RequestBody?,
        @Part("issuingAuthority") issuingAuthority: RequestBody?,
        @Part("issueDate") issueDate: RequestBody?,
        @Part("expiryDate") expiryDate: RequestBody?,
        @Part("notes") notes: RequestBody?,
        @Part pdfFile: MultipartBody.Part?,
        @Part imageFile: MultipartBody.Part?
    ): Response<PersonalDocumentDto>

    @Multipart
    @PUT("personal-documents/{id}")
    suspend fun replacePersonalDocument(
        @Path("id") id: String,
        @Part("category") category: RequestBody?,
        @Part("title") title: RequestBody?,
        @Part("nameOnDocument") nameOnDocument: RequestBody?,
        @Part("documentNumber") documentNumber: RequestBody?,
        @Part("issuingAuthority") issuingAuthority: RequestBody?,
        @Part("issueDate") issueDate: RequestBody?,
        @Part("expiryDate") expiryDate: RequestBody?,
        @Part("notes") notes: RequestBody?,
        @Part pdfFile: MultipartBody.Part?,
        @Part imageFile: MultipartBody.Part?
    ): Response<PersonalDocumentDto>

    @Streaming
    @GET("personal-documents/{id}/download-pdf")
    suspend fun downloadPersonalPdf(
        @Path("id") id: String,
        @Header("X-Reauth-Token") reauthToken: String
    ): Response<ResponseBody>

    @Streaming
    @GET("personal-documents/{id}/download-image")
    suspend fun downloadPersonalImage(
        @Path("id") id: String,
        @Header("X-Reauth-Token") reauthToken: String
    ): Response<ResponseBody>

    @GET("personal-documents/{id}/reveal-number")
    suspend fun revealPersonalNumber(
        @Path("id") id: String,
        @Header("X-Reauth-Token") reauthToken: String
    ): Response<UnmaskedNumberDto>

    @DELETE("personal-documents/{id}")
    suspend fun deletePersonalDocument(@Path("id") id: String): Response<Unit>

    // ---- Warranties, Insurance, Maintenance ----
    @GET("warranties")
    suspend fun listWarranties(
        @Query("status") status: String? = null,
        @Query("assetId") assetId: String? = null
    ): Response<List<WarrantyDto>>

    @POST("warranties")
    suspend fun createWarranty(@Body req: WarrantyRequestDto): Response<WarrantyDto>

    @DELETE("warranties/{id}")
    suspend fun deleteWarranty(@Path("id") id: String): Response<Unit>

    @GET("insurance")
    suspend fun listInsurance(@Query("assetId") assetId: String? = null): Response<List<InsuranceDto>>

    @POST("insurance")
    suspend fun createInsurance(@Body req: InsuranceRequestDto): Response<InsuranceDto>

    @POST("insurance/{id}/premiums")
    suspend fun addPremium(@Path("id") policyId: String, @Body req: PremiumPaymentRequestDto): Response<InsuranceDto>

    @POST("insurance/{id}/claims")
    suspend fun addClaim(@Path("id") policyId: String, @Body req: InsuranceClaimRequestDto): Response<InsuranceDto>

    @DELETE("insurance/{id}")
    suspend fun deleteInsurance(@Path("id") id: String): Response<Unit>

    @GET("maintenance")
    suspend fun listMaintenance(@Query("assetId") assetId: String? = null): Response<List<MaintenanceDto>>

    @POST("maintenance")
    suspend fun createMaintenance(@Body req: MaintenanceRequestDto): Response<MaintenanceDto>

    @DELETE("maintenance/{id}")
    suspend fun deleteMaintenance(@Path("id") id: String): Response<Unit>

    // ---- Reminders & Notifications ----
    @GET("reminders")
    suspend fun listReminders(@Query("status") status: String? = null): Response<List<ReminderDto>>

    @POST("reminders")
    suspend fun createReminder(@Body req: ReminderRequestDto): Response<ReminderDto>

    @POST("reminders/{id}/snooze")
    suspend fun snoozeReminder(@Path("id") id: String, @Body req: SnoozeRequestDto): Response<ReminderDto>

    @POST("reminders/{id}/complete")
    suspend fun completeReminder(@Path("id") id: String): Response<ReminderDto>

    @DELETE("reminders/{id}")
    suspend fun deleteReminder(@Path("id") id: String): Response<Unit>

    @GET("notifications")
    suspend fun listNotifications(): Response<List<NotificationDto>>

    @POST("notifications/{id}/read")
    suspend fun markNotificationRead(@Path("id") id: String): Response<Unit>
}
