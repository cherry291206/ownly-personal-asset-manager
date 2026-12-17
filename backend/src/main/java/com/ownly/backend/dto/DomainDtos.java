package com.ownly.backend.dto;

import com.ownly.backend.model.InsurancePolicy;
import com.ownly.backend.model.PersonalDocument;
import com.ownly.backend.model.enums.AssetCategory;
import com.ownly.backend.model.enums.AssetDocumentCategory;
import com.ownly.backend.model.enums.AssetStatus;
import com.ownly.backend.model.enums.DomainEnums.*;
import com.ownly.backend.model.enums.PersonalDocumentCategory;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class DomainDtos {
    private DomainDtos() {}

    // ---- Assets ----
    public record AssetRequest(
            @NotBlank @Size(max = 150) String name,
            @NotNull AssetCategory category,
            @NotNull @DecimalMin("0.0") BigDecimal purchaseValue,
            @NotNull @DecimalMin("0.0") BigDecimal currentEstimatedValue,
            @Size(max = 100) String brand,
            @Size(max = 100) String model,
            @Size(max = 1000) String description,
            @Size(max = 120) String serialNumber,
            @Size(max = 120) String registrationNumber,
            LocalDate purchaseDate,
            @Size(max = 200) String purchaseLocation,
            @Size(max = 150) String sellerOrVendor,
            @Size(max = 100) String invoiceNumber,
            @Size(max = 200) String currentLocation,
            @Size(max = 80) String ownershipType,
            @Size(max = 80) String condition,
            @Size(max = 1500) String notes
    ) {}

    public record AssetResponse(
            String id,
            String name,
            AssetCategory category,
            BigDecimal purchaseValue,
            BigDecimal currentEstimatedValue,
            String brand,
            String model,
            String description,
            String serialNumber,
            String registrationNumber,
            LocalDate purchaseDate,
            String purchaseLocation,
            String sellerOrVendor,
            String invoiceNumber,
            String currentLocation,
            String ownershipType,
            String condition,
            AssetStatus status,
            String notes,
            List<String> photoFileIds,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record ValuationRequest(
            @NotNull @DecimalMin("0.0") BigDecimal amount,
            @NotNull LocalDate valuationDate,
            @NotNull ValuationSourceType sourceType,
            @Size(max = 150) String sourceLabel,
            @Size(max = 500) String notes
    ) {}

    public record ValuationResponse(
            String id,
            String assetId,
            BigDecimal amount,
            LocalDate valuationDate,
            ValuationSourceType sourceType,
            String sourceLabel,
            String notes,
            Instant createdAt
    ) {}

    public record OwnershipEventRequest(
            @NotNull OwnershipEventType eventType,
            @NotNull LocalDate eventDate,
            @Size(max = 150) String counterparty,
            @DecimalMin("0.0") BigDecimal amount,
            @Size(max = 500) String notes
    ) {}

    public record OwnershipEventResponse(
            String id,
            String assetId,
            OwnershipEventType eventType,
            LocalDate eventDate,
            String counterparty,
            BigDecimal amount,
            String notes,
            Instant createdAt
    ) {}

    // ---- Asset Documents ----
    public record AssetDocumentResponse(
            String id,
            String assetId,
            String assetName,
            String title,
            AssetDocumentCategory category,
            String originalFilename,
            String mimeType,
            long fileSize,
            String sha256Hash,
            Instant uploadDate,
            LocalDate issueDate,
            LocalDate expiryDate,
            String notes,
            boolean encrypted,
            String encryptionAlgorithm
    ) {}

    // ---- Personal Document Vault ----
    public record PersonalDocumentResponse(
            String id,
            PersonalDocumentCategory category,
            String title,
            String nameOnDocument,
            String maskedDocumentNumber,
            boolean hasDocumentNumber,
            String issuingAuthority,
            LocalDate issueDate,
            LocalDate expiryDate,
            String notes,
            String pdfFilename,
            Long pdfSize,
            String imageFilename,
            Long imageSize,
            List<PersonalDocument.UploadVersionEntry> uploadHistory,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record UnmaskedNumberResponse(
            String documentId,
            String documentNumber
    ) {}

    // ---- Warranties ----
    public record WarrantyRequest(
            @NotBlank String assetId,
            @NotBlank @Size(max = 150) String provider,
            @Size(max = 100) String warrantyNumber,
            LocalDate startDate,
            @NotNull LocalDate expirationDate,
            @Size(max = 500) String coverageDetails,
            String documentId,
            @Size(max = 500) String notes
    ) {}

    public record WarrantyResponse(
            String id,
            String assetId,
            String assetName,
            String provider,
            String warrantyNumber,
            LocalDate startDate,
            LocalDate expirationDate,
            String coverageDetails,
            String documentId,
            String notes,
            String status,
            Instant createdAt
    ) {}

    // ---- Insurance ----
    public record InsuranceRequest(
            @NotBlank String assetId,
            @NotBlank @Size(max = 150) String provider,
            @NotBlank @Size(max = 100) String policyNumber,
            @NotBlank @Size(max = 100) String policyType,
            @NotNull @DecimalMin("0.0") BigDecimal coverageAmount,
            @NotNull @DecimalMin("0.0") BigDecimal premium,
            LocalDate startDate,
            @NotNull LocalDate expiryDate,
            LocalDate renewalDate,
            String documentId,
            @Size(max = 500) String notes
    ) {}

    public record PremiumPaymentRequest(
            @NotNull @DecimalMin("0.0") BigDecimal amount,
            @NotNull LocalDate paidDate,
            @Size(max = 120) String reference,
            @Size(max = 300) String notes
    ) {}

    public record InsuranceClaimRequest(
            @NotBlank @Size(max = 100) String claimNumber,
            @NotNull LocalDate claimDate,
            @NotNull @DecimalMin("0.0") BigDecimal claimAmount,
            @NotNull ClaimStatus status,
            @Size(max = 500) String description
    ) {}

    public record InsuranceResponse(
            String id,
            String assetId,
            String assetName,
            String provider,
            String policyNumber,
            String policyType,
            BigDecimal coverageAmount,
            BigDecimal premium,
            LocalDate startDate,
            LocalDate expiryDate,
            LocalDate renewalDate,
            String documentId,
            String notes,
            String status,
            List<InsurancePolicy.PremiumEntry> premiumHistory,
            List<InsurancePolicy.ClaimEntry> claims,
            Instant createdAt
    ) {}

    // ---- Maintenance ----
    public record MaintenanceRequest(
            @NotBlank String assetId,
            @NotBlank @Size(max = 120) String serviceType,
            @Size(max = 150) String serviceProvider,
            @NotNull LocalDate serviceDate,
            @Size(max = 500) String description,
            @NotNull @DecimalMin("0.0") BigDecimal amountPaid,
            LocalDate nextMaintenanceDate,
            Integer recurrenceMonths,
            String invoiceDocumentId,
            @Size(max = 500) String notes
    ) {}

    public record MaintenanceResponse(
            String id,
            String assetId,
            String assetName,
            String serviceType,
            String serviceProvider,
            LocalDate serviceDate,
            String description,
            BigDecimal amountPaid,
            LocalDate nextMaintenanceDate,
            Integer recurrenceMonths,
            String invoiceDocumentId,
            String notes,
            Instant createdAt
    ) {}

    // ---- Reminders & Notifications ----
    public record ReminderRequest(
            @NotBlank @Size(max = 150) String title,
            @Size(max = 500) String description,
            @NotNull ReminderType reminderType,
            String relatedEntityId,
            String relatedEntityType,
            @NotNull LocalDate dueDate,
            Integer recurrenceDays
    ) {}

    public record SnoozeRequest(
            @NotNull LocalDate snoozeUntil
    ) {}

    public record ReminderResponse(
            String id,
            String title,
            String description,
            ReminderType reminderType,
            String relatedEntityId,
            String relatedEntityType,
            LocalDate dueDate,
            Integer recurrenceDays,
            ReminderStatus status,
            LocalDate snoozedUntil,
            Instant completedAt,
            Instant createdAt
    ) {}

    public record NotificationResponse(
            String id,
            String reminderId,
            String title,
            String message,
            String channel,
            boolean read,
            Instant triggeredAt
    ) {}

    // ---- Asset Detail Bundle ----
    public record AssetDetailResponse(
            AssetResponse asset,
            List<AssetDocumentResponse> documents,
            List<WarrantyResponse> warranties,
            List<InsuranceResponse> insurancePolicies,
            List<MaintenanceResponse> maintenanceRecords,
            List<ValuationResponse> valuationHistory,
            List<OwnershipEventResponse> ownershipHistory,
            BigDecimal totalMaintenanceExpenditure
    ) {}

    // ---- Dashboard & Global Search ----
    public record CategoryAllocationPoint(
            String category,
            long count,
            BigDecimal totalPurchaseValue,
            BigDecimal totalCurrentValue
    ) {}

    public record MonthlySpendPoint(
            String month,
            BigDecimal amount
    ) {}

    public record AcquisitionPoint(
            String period,
            long count,
            BigDecimal totalPurchaseValue
    ) {}

    public record ExpirationItem(
            String id,
            String title,
            String type,
            LocalDate expiryDate,
            long daysRemaining
    ) {}

    public record DashboardResponse(
            long totalAssets,
            BigDecimal totalPurchaseValue,
            BigDecimal totalCurrentValue,
            long totalPersonalDocuments,
            long totalAssetDocuments,
            long activeWarranties,
            long expiringWarranties,
            long activeInsurancePolicies,
            long upcomingDocumentExpirationsCount,
            long upcomingMaintenanceCount,
            BigDecimal totalMaintenanceExpenditure,
            List<AssetResponse> recentAssets,
            List<AssetDocumentResponse> recentDocuments,
            List<ExpirationItem> upcomingExpirations,
            List<MaintenanceResponse> upcomingMaintenance,
            List<CategoryAllocationPoint> categoryDistribution,
            List<MonthlySpendPoint> maintenanceExpenditureSeries,
            List<AcquisitionPoint> acquisitionHistory
    ) {}

    public record SearchHit(
            String id,
            String type,
            String title,
            String subtitle,
            String parentId
    ) {}

    public record GlobalSearchResponse(
            String query,
            List<SearchHit> hits
    ) {}
}
