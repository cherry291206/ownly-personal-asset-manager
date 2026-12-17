package com.ownly.app.data.remote.dto

data class ErrorDto(
    val timestamp: String? = null,
    val status: Int = 0,
    val error: String? = null,
    val message: String? = null,
    val fieldErrors: Map<String, String>? = null
)

data class RegisterRequestDto(
    val fullName: String,
    val username: String,
    val email: String,
    val phoneNumber: String?,
    val password: String,
    val confirmPassword: String,
    val acceptedTerms: Boolean,
    val rememberMe: Boolean,
    val deviceLabel: String = "Android"
)

data class LoginRequestDto(
    val identifier: String,
    val password: String,
    val rememberMe: Boolean,
    val deviceLabel: String = "Android"
)

data class RefreshRequestDto(val refreshToken: String)
data class LogoutRequestDto(val refreshToken: String?)
data class ForgotPasswordRequestDto(val email: String)
data class ResetPasswordRequestDto(
    val email: String,
    val resetCode: String,
    val newPassword: String,
    val confirmPassword: String
)

data class ChangePasswordRequestDto(
    val currentPassword: String,
    val newPassword: String,
    val confirmPassword: String
)

data class ReauthRequestDto(val password: String)
data class ReauthResponseDto(val reauthToken: String, val expiresInSeconds: Long)

data class UpdateProfileRequestDto(
    val fullName: String,
    val phoneNumber: String?,
    val currency: String?,
    val preferredTheme: String?,
    val notificationLeadDays: Int?,
    val biometricLockEnabled: Boolean?,
    val addressSummary: String?,
    val emergencyContactName: String?
)

data class UserProfileDto(
    val id: String,
    val fullName: String,
    val username: String,
    val email: String,
    val phoneNumber: String? = null,
    val currency: String = "INR",
    val preferredTheme: String = "SYSTEM",
    val notificationLeadDays: Int = 14,
    val biometricLockEnabled: Boolean = false,
    val addressSummary: String? = null,
    val emergencyContactName: String? = null,
    val createdAt: String? = null
)

data class AuthResponseDto(
    val accessToken: String,
    val refreshToken: String,
    val accessTokenExpiresInSeconds: Long,
    val user: UserProfileDto
)

data class MessageResponseDto(
    val message: String,
    val devResetCode: String? = null
)

data class ActivityLogDto(
    val id: String,
    val action: String,
    val resourceType: String?,
    val summary: String?,
    val createdAt: String?
)

data class PageActivityResponseDto(
    val content: List<ActivityLogDto> = emptyList()
)

data class AssetRequestDto(
    val name: String,
    val category: String,
    val purchaseValue: Double,
    val currentEstimatedValue: Double,
    val brand: String? = null,
    val model: String? = null,
    val description: String? = null,
    val serialNumber: String? = null,
    val registrationNumber: String? = null,
    val purchaseDate: String? = null,
    val purchaseLocation: String? = null,
    val sellerOrVendor: String? = null,
    val invoiceNumber: String? = null,
    val currentLocation: String? = null,
    val ownershipType: String? = null,
    val condition: String? = null,
    val notes: String? = null
)

data class AssetDto(
    val id: String,
    val name: String,
    val category: String,
    val purchaseValue: Double,
    val currentEstimatedValue: Double,
    val brand: String? = null,
    val model: String? = null,
    val description: String? = null,
    val serialNumber: String? = null,
    val registrationNumber: String? = null,
    val purchaseDate: String? = null,
    val purchaseLocation: String? = null,
    val sellerOrVendor: String? = null,
    val invoiceNumber: String? = null,
    val currentLocation: String? = null,
    val ownershipType: String? = null,
    val condition: String? = null,
    val status: String = "ACTIVE",
    val notes: String? = null,
    val photoFileIds: List<String> = emptyList(),
    val createdAt: String? = null,
    val updatedAt: String? = null
)

data class ValuationRequestDto(
    val amount: Double,
    val valuationDate: String,
    val sourceType: String,
    val sourceLabel: String?,
    val notes: String?
)

data class ValuationDto(
    val id: String,
    val assetId: String,
    val amount: Double,
    val valuationDate: String,
    val sourceType: String,
    val sourceLabel: String? = null,
    val notes: String? = null,
    val createdAt: String? = null
)

data class OwnershipEventRequestDto(
    val eventType: String,
    val eventDate: String,
    val counterparty: String?,
    val amount: Double?,
    val notes: String?
)

data class OwnershipEventDto(
    val id: String,
    val assetId: String,
    val eventType: String,
    val eventDate: String,
    val counterparty: String? = null,
    val amount: Double? = null,
    val notes: String? = null,
    val createdAt: String? = null
)

data class AssetDocumentDto(
    val id: String,
    val assetId: String? = null,
    val assetName: String? = null,
    val title: String,
    val category: String,
    val originalFilename: String,
    val mimeType: String,
    val fileSize: Long,
    val sha256Hash: String? = null,
    val uploadDate: String? = null,
    val issueDate: String? = null,
    val expiryDate: String? = null,
    val notes: String? = null,
    val encrypted: Boolean = true,
    val encryptionAlgorithm: String? = "AES-256-GCM"
)

data class UploadVersionEntryDto(
    val fileType: String? = null,
    val filename: String? = null,
    val sizeBytes: Long = 0,
    val sha256Hash: String? = null,
    val uploadedAt: String? = null,
    val action: String? = null
)

data class PersonalDocumentDto(
    val id: String,
    val category: String,
    val title: String,
    val nameOnDocument: String? = null,
    val maskedDocumentNumber: String? = null,
    val hasDocumentNumber: Boolean = false,
    val issuingAuthority: String? = null,
    val issueDate: String? = null,
    val expiryDate: String? = null,
    val notes: String? = null,
    val pdfFilename: String? = null,
    val pdfSize: Long? = null,
    val imageFilename: String? = null,
    val imageSize: Long? = null,
    val uploadHistory: List<UploadVersionEntryDto> = emptyList(),
    val createdAt: String? = null,
    val updatedAt: String? = null
)

data class UnmaskedNumberDto(
    val documentId: String,
    val documentNumber: String
)

data class WarrantyRequestDto(
    val assetId: String,
    val provider: String,
    val warrantyNumber: String? = null,
    val startDate: String? = null,
    val expirationDate: String,
    val coverageDetails: String? = null,
    val documentId: String? = null,
    val notes: String? = null
)

data class WarrantyDto(
    val id: String,
    val assetId: String,
    val assetName: String? = null,
    val provider: String,
    val warrantyNumber: String? = null,
    val startDate: String? = null,
    val expirationDate: String,
    val coverageDetails: String? = null,
    val documentId: String? = null,
    val notes: String? = null,
    val status: String = "ACTIVE",
    val createdAt: String? = null
)

data class InsuranceRequestDto(
    val assetId: String,
    val provider: String,
    val policyNumber: String,
    val policyType: String,
    val coverageAmount: Double,
    val premium: Double,
    val startDate: String? = null,
    val expiryDate: String,
    val renewalDate: String? = null,
    val documentId: String? = null,
    val notes: String? = null
)

data class PremiumPaymentRequestDto(
    val amount: Double,
    val paidDate: String,
    val reference: String?,
    val notes: String?
)

data class InsuranceClaimRequestDto(
    val claimNumber: String,
    val claimDate: String,
    val claimAmount: Double,
    val status: String,
    val description: String?
)

data class PremiumEntryDto(
    val id: String? = null,
    val amount: Double = 0.0,
    val paidDate: String? = null,
    val reference: String? = null,
    val notes: String? = null
)

data class ClaimEntryDto(
    val id: String? = null,
    val claimNumber: String? = null,
    val claimDate: String? = null,
    val claimAmount: Double = 0.0,
    val status: String? = null,
    val description: String? = null
)

data class InsuranceDto(
    val id: String,
    val assetId: String,
    val assetName: String? = null,
    val provider: String,
    val policyNumber: String,
    val policyType: String,
    val coverageAmount: Double,
    val premium: Double,
    val startDate: String? = null,
    val expiryDate: String,
    val renewalDate: String? = null,
    val documentId: String? = null,
    val notes: String? = null,
    val status: String = "ACTIVE",
    val premiumHistory: List<PremiumEntryDto> = emptyList(),
    val claims: List<ClaimEntryDto> = emptyList(),
    val createdAt: String? = null
)

data class MaintenanceRequestDto(
    val assetId: String,
    val serviceType: String,
    val serviceProvider: String? = null,
    val serviceDate: String,
    val description: String? = null,
    val amountPaid: Double,
    val nextMaintenanceDate: String? = null,
    val recurrenceMonths: Int? = null,
    val invoiceDocumentId: String? = null,
    val notes: String? = null
)

data class MaintenanceDto(
    val id: String,
    val assetId: String,
    val assetName: String? = null,
    val serviceType: String,
    val serviceProvider: String? = null,
    val serviceDate: String,
    val description: String? = null,
    val amountPaid: Double,
    val nextMaintenanceDate: String? = null,
    val recurrenceMonths: Int? = null,
    val invoiceDocumentId: String? = null,
    val notes: String? = null,
    val createdAt: String? = null
)

data class ReminderRequestDto(
    val title: String,
    val description: String?,
    val reminderType: String,
    val relatedEntityId: String?,
    val relatedEntityType: String?,
    val dueDate: String,
    val recurrenceDays: Int?
)

data class SnoozeRequestDto(val snoozeUntil: String)

data class ReminderDto(
    val id: String,
    val title: String,
    val description: String? = null,
    val reminderType: String,
    val relatedEntityId: String? = null,
    val relatedEntityType: String? = null,
    val dueDate: String,
    val recurrenceDays: Int? = null,
    val status: String = "PENDING",
    val snoozedUntil: String? = null,
    val completedAt: String? = null,
    val createdAt: String? = null
)

data class NotificationDto(
    val id: String,
    val reminderId: String? = null,
    val title: String,
    val message: String,
    val channel: String,
    val read: Boolean,
    val triggeredAt: String? = null
)

data class AssetDetailDto(
    val asset: AssetDto,
    val documents: List<AssetDocumentDto> = emptyList(),
    val warranties: List<WarrantyDto> = emptyList(),
    val insurancePolicies: List<InsuranceDto> = emptyList(),
    val maintenanceRecords: List<MaintenanceDto> = emptyList(),
    val valuationHistory: List<ValuationDto> = emptyList(),
    val ownershipHistory: List<OwnershipEventDto> = emptyList(),
    val totalMaintenanceExpenditure: Double = 0.0
)

data class CategoryAllocationDto(
    val category: String,
    val count: Long,
    val totalPurchaseValue: Double,
    val totalCurrentValue: Double
)

data class MonthlySpendDto(val month: String, val amount: Double)
data class AcquisitionPointDto(val period: String, val count: Long, val totalPurchaseValue: Double)
data class ExpirationItemDto(
    val id: String,
    val title: String,
    val type: String,
    val expiryDate: String,
    val daysRemaining: Long
)

data class DashboardDto(
    val totalAssets: Long = 0,
    val totalPurchaseValue: Double = 0.0,
    val totalCurrentValue: Double = 0.0,
    val totalPersonalDocuments: Long = 0,
    val totalAssetDocuments: Long = 0,
    val activeWarranties: Long = 0,
    val expiringWarranties: Long = 0,
    val activeInsurancePolicies: Long = 0,
    val upcomingDocumentExpirationsCount: Long = 0,
    val upcomingMaintenanceCount: Long = 0,
    val totalMaintenanceExpenditure: Double = 0.0,
    val recentAssets: List<AssetDto> = emptyList(),
    val recentDocuments: List<AssetDocumentDto> = emptyList(),
    val upcomingExpirations: List<ExpirationItemDto> = emptyList(),
    val upcomingMaintenance: List<MaintenanceDto> = emptyList(),
    val categoryDistribution: List<CategoryAllocationDto> = emptyList(),
    val maintenanceExpenditureSeries: List<MonthlySpendDto> = emptyList(),
    val acquisitionHistory: List<AcquisitionPointDto> = emptyList()
)

data class SearchHitDto(
    val id: String,
    val type: String,
    val title: String,
    val subtitle: String?,
    val parentId: String?
)

data class GlobalSearchDto(
    val query: String,
    val hits: List<SearchHitDto> = emptyList()
)
