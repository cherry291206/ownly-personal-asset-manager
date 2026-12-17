package com.ownly.backend.service;

import com.ownly.backend.dto.DomainDtos.*;
import com.ownly.backend.exception.ApiException;
import com.ownly.backend.model.*;
import com.ownly.backend.model.enums.AssetCategory;
import com.ownly.backend.model.enums.AssetStatus;
import com.ownly.backend.model.enums.DomainEnums.OwnershipEventType;
import com.ownly.backend.model.enums.DomainEnums.ValuationSourceType;
import com.ownly.backend.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
public class AssetService {

    private final AssetRepository assetRepository;
    private final AssetDocumentRepository assetDocumentRepository;
    private final WarrantyRepository warrantyRepository;
    private final InsurancePolicyRepository insurancePolicyRepository;
    private final MaintenanceRecordRepository maintenanceRecordRepository;
    private final ValuationHistoryRepository valuationHistoryRepository;
    private final OwnershipHistoryRepository ownershipHistoryRepository;
    private final GridFsStorageService storageService;
    private final AuditLogService auditLogService;

    public AssetService(
            AssetRepository assetRepository,
            AssetDocumentRepository assetDocumentRepository,
            WarrantyRepository warrantyRepository,
            InsurancePolicyRepository insurancePolicyRepository,
            MaintenanceRecordRepository maintenanceRecordRepository,
            ValuationHistoryRepository valuationHistoryRepository,
            OwnershipHistoryRepository ownershipHistoryRepository,
            GridFsStorageService storageService,
            AuditLogService auditLogService
    ) {
        this.assetRepository = assetRepository;
        this.assetDocumentRepository = assetDocumentRepository;
        this.warrantyRepository = warrantyRepository;
        this.insurancePolicyRepository = insurancePolicyRepository;
        this.maintenanceRecordRepository = maintenanceRecordRepository;
        this.valuationHistoryRepository = valuationHistoryRepository;
        this.ownershipHistoryRepository = ownershipHistoryRepository;
        this.storageService = storageService;
        this.auditLogService = auditLogService;
    }

    public List<AssetResponse> listAssets(
            String userId,
            String search,
            AssetCategory category,
            String sortBy,
            String sortDir
    ) {
        List<Asset> assets = assetRepository.findAllByUserIdOrderByCreatedAtDesc(userId);

        String q = search != null ? search.trim().toLowerCase(Locale.ROOT) : "";
        var stream = assets.stream()
                .filter(a -> category == null || a.getCategory() == category)
                .filter(a -> q.isEmpty()
                        || containsIgnoreCase(a.getName(), q)
                        || containsIgnoreCase(a.getBrand(), q)
                        || containsIgnoreCase(a.getModel(), q)
                        || containsIgnoreCase(a.getSerialNumber(), q)
                        || containsIgnoreCase(a.getRegistrationNumber(), q)
                        || containsIgnoreCase(a.getCurrentLocation(), q));

        Comparator<Asset> comparator = switch (sortBy != null ? sortBy : "createdAt") {
            case "purchaseValue" -> Comparator.comparing(Asset::getPurchaseValue, Comparator.nullsLast(Comparator.naturalOrder()));
            case "currentEstimatedValue" -> Comparator.comparing(Asset::getCurrentEstimatedValue, Comparator.nullsLast(Comparator.naturalOrder()));
            case "name" -> Comparator.comparing(Asset::getName, String.CASE_INSENSITIVE_ORDER);
            default -> Comparator.comparing(Asset::getCreatedAt);
        };
        if ("desc".equalsIgnoreCase(sortDir) || sortDir == null) {
            comparator = comparator.reversed();
        }
        return stream.sorted(comparator).map(AssetService::toResponse).toList();
    }

    public AssetResponse createAsset(String userId, AssetRequest req, String ip) {
        Asset asset = new Asset();
        asset.setUserId(userId);
        applyRequest(asset, req);
        asset = assetRepository.save(asset);

        ValuationHistory baseline = new ValuationHistory();
        baseline.setUserId(userId);
        baseline.setAssetId(asset.getId());
        baseline.setAmount(req.currentEstimatedValue());
        baseline.setValuationDate(req.purchaseDate() != null ? req.purchaseDate() : LocalDate.now());
        baseline.setSourceType(ValuationSourceType.PURCHASE_BASELINE);
        baseline.setSourceLabel("Initial Registration");
        baseline.setNotes("Initial valuation recorded upon asset creation");
        valuationHistoryRepository.save(baseline);

        OwnershipHistory purchase = new OwnershipHistory();
        purchase.setUserId(userId);
        purchase.setAssetId(asset.getId());
        purchase.setEventType(OwnershipEventType.PURCHASE);
        purchase.setEventDate(req.purchaseDate() != null ? req.purchaseDate() : LocalDate.now());
        purchase.setCounterparty(req.sellerOrVendor());
        purchase.setAmount(req.purchaseValue());
        purchase.setNotes("Initial asset registration");
        ownershipHistoryRepository.save(purchase);

        auditLogService.record(userId, "ASSET_CREATED", "ASSET", asset.getId(),
                "Created asset: " + asset.getName(), ip);

        return toResponse(asset);
    }

    public AssetDetailResponse getAssetDetail(String userId, String assetId) {
        Asset asset = requireOwnedAsset(userId, assetId);
        List<AssetDocumentResponse> docs = assetDocumentRepository.findAllByUserIdAndAssetIdOrderByUploadDateDesc(userId, assetId)
                .stream()
                .map(d -> AssetDocumentService.toResponse(d, asset.getName()))
                .toList();
        List<WarrantyResponse> warranties = warrantyRepository.findAllByUserIdAndAssetIdOrderByExpirationDateAsc(userId, assetId)
                .stream()
                .map(w -> LifecycleService.toWarrantyResponse(w, asset.getName()))
                .toList();
        List<InsuranceResponse> policies = insurancePolicyRepository.findAllByUserIdAndAssetIdOrderByExpiryDateAsc(userId, assetId)
                .stream()
                .map(p -> LifecycleService.toInsuranceResponse(p, asset.getName()))
                .toList();
        List<MaintenanceRecord> maintEntities = maintenanceRecordRepository.findAllByUserIdAndAssetIdOrderByServiceDateDesc(userId, assetId);
        List<MaintenanceResponse> maint = maintEntities.stream()
                .map(m -> LifecycleService.toMaintenanceResponse(m, asset.getName()))
                .toList();
        BigDecimal totalMaint = maintEntities.stream()
                .map(MaintenanceRecord::getAmountPaid)
                .filter(v -> v != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        List<ValuationResponse> valuations = valuationHistoryRepository.findAllByUserIdAndAssetIdOrderByValuationDateAsc(userId, assetId)
                .stream()
                .map(AssetService::toValuationResponse)
                .toList();
        List<OwnershipEventResponse> ownership = ownershipHistoryRepository.findAllByUserIdAndAssetIdOrderByEventDateDesc(userId, assetId)
                .stream()
                .map(AssetService::toOwnershipResponse)
                .toList();

        return new AssetDetailResponse(toResponse(asset), docs, warranties, policies, maint, valuations, ownership, totalMaint);
    }

    public AssetResponse updateAsset(String userId, String assetId, AssetRequest req, String ip) {
        Asset asset = requireOwnedAsset(userId, assetId);
        applyRequest(asset, req);
        asset.setUpdatedAt(Instant.now());
        asset = assetRepository.save(asset);
        auditLogService.record(userId, "ASSET_UPDATED", "ASSET", asset.getId(),
                "Updated asset: " + asset.getName(), ip);
        return toResponse(asset);
    }

    public void deleteAsset(String userId, String assetId, String ip) {
        Asset asset = requireOwnedAsset(userId, assetId);
        for (String photoId : asset.getPhotoFileIds()) {
            storageService.deleteOwnedFile(photoId, userId);
        }
        List<AssetDocument> docs = assetDocumentRepository.findAllByUserIdAndAssetIdOrderByUploadDateDesc(userId, assetId);
        for (AssetDocument doc : docs) {
            storageService.deleteOwnedFile(doc.getGridFsFileId(), userId);
        }
        assetDocumentRepository.deleteAll(docs);
        warrantyRepository.deleteAll(warrantyRepository.findAllByUserIdAndAssetIdOrderByExpirationDateAsc(userId, assetId));
        insurancePolicyRepository.deleteAll(insurancePolicyRepository.findAllByUserIdAndAssetIdOrderByExpiryDateAsc(userId, assetId));
        maintenanceRecordRepository.deleteAll(maintenanceRecordRepository.findAllByUserIdAndAssetIdOrderByServiceDateDesc(userId, assetId));
        valuationHistoryRepository.deleteAll(valuationHistoryRepository.findAllByUserIdAndAssetIdOrderByValuationDateAsc(userId, assetId));
        ownershipHistoryRepository.deleteAll(ownershipHistoryRepository.findAllByUserIdAndAssetIdOrderByEventDateDesc(userId, assetId));
        assetRepository.delete(asset);

        auditLogService.record(userId, "ASSET_DELETED", "ASSET", assetId,
                "Deleted asset and associated records: " + asset.getName(), ip);
    }

    public ValuationResponse addValuation(String userId, String assetId, ValuationRequest req, String ip) {
        Asset asset = requireOwnedAsset(userId, assetId);
        ValuationHistory entry = new ValuationHistory();
        entry.setUserId(userId);
        entry.setAssetId(assetId);
        entry.setAmount(req.amount());
        entry.setValuationDate(req.valuationDate());
        entry.setSourceType(req.sourceType());
        entry.setSourceLabel(req.sourceLabel());
        entry.setNotes(req.notes());
        entry = valuationHistoryRepository.save(entry);

        asset.setCurrentEstimatedValue(req.amount());
        asset.setUpdatedAt(Instant.now());
        assetRepository.save(asset);

        auditLogService.record(userId, "VALUATION_ADDED", "ASSET", assetId,
                "Recorded valuation update for asset: " + asset.getName(), ip);
        return toValuationResponse(entry);
    }

    public List<ValuationResponse> listValuations(String userId, String assetId) {
        requireOwnedAsset(userId, assetId);
        return valuationHistoryRepository.findAllByUserIdAndAssetIdOrderByValuationDateAsc(userId, assetId)
                .stream().map(AssetService::toValuationResponse).toList();
    }

    public OwnershipEventResponse addOwnershipEvent(String userId, String assetId, OwnershipEventRequest req, String ip) {
        Asset asset = requireOwnedAsset(userId, assetId);
        OwnershipHistory event = new OwnershipHistory();
        event.setUserId(userId);
        event.setAssetId(assetId);
        event.setEventType(req.eventType());
        event.setEventDate(req.eventDate());
        event.setCounterparty(req.counterparty());
        event.setAmount(req.amount());
        event.setNotes(req.notes());
        event = ownershipHistoryRepository.save(event);

        AssetStatus newStatus = switch (req.eventType()) {
            case SALE -> AssetStatus.SOLD;
            case GIFT -> AssetStatus.GIFTED;
            case TRANSFER -> AssetStatus.TRANSFERRED;
            case DISPOSAL -> AssetStatus.DISPOSED;
            case PURCHASE, INHERITANCE -> AssetStatus.ACTIVE;
        };
        asset.setStatus(newStatus);
        asset.setUpdatedAt(Instant.now());
        assetRepository.save(asset);

        auditLogService.record(userId, "OWNERSHIP_EVENT_RECORDED", "ASSET", assetId,
                "Recorded " + req.eventType() + " for asset: " + asset.getName(), ip);
        return toOwnershipResponse(event);
    }

    public AssetResponse uploadAssetPhoto(String userId, String assetId, MultipartFile file) {
        Asset asset = requireOwnedAsset(userId, assetId);
        GridFsStorageService.StoredFileInfo info = storageService.storeEncryptedImage(file, userId, "ASSET_PHOTO");
        asset.getPhotoFileIds().add(info.gridFsFileId());
        asset.setUpdatedAt(Instant.now());
        asset = assetRepository.save(asset);
        return toResponse(asset);
    }

    public GridFsStorageService.RetrievedFile downloadAssetPhoto(String userId, String assetId, String fileId) {
        Asset asset = requireOwnedAsset(userId, assetId);
        if (!asset.getPhotoFileIds().contains(fileId)) {
            throw ApiException.notFound("Photo not found for this asset");
        }
        return storageService.retrieveDecryptedFile(fileId, userId);
    }

    public Asset requireOwnedAsset(String userId, String assetId) {
        return assetRepository.findByIdAndUserId(assetId, userId)
                .orElseThrow(() -> ApiException.notFound("Asset not found"));
    }

    private void applyRequest(Asset asset, AssetRequest req) {
        asset.setName(req.name().trim());
        asset.setCategory(req.category());
        asset.setPurchaseValue(req.purchaseValue());
        asset.setCurrentEstimatedValue(req.currentEstimatedValue());
        asset.setBrand(trimToNull(req.brand()));
        asset.setModel(trimToNull(req.model()));
        asset.setDescription(trimToNull(req.description()));
        asset.setSerialNumber(trimToNull(req.serialNumber()));
        asset.setRegistrationNumber(trimToNull(req.registrationNumber()));
        asset.setPurchaseDate(req.purchaseDate());
        asset.setPurchaseLocation(trimToNull(req.purchaseLocation()));
        asset.setSellerOrVendor(trimToNull(req.sellerOrVendor()));
        asset.setInvoiceNumber(trimToNull(req.invoiceNumber()));
        asset.setCurrentLocation(trimToNull(req.currentLocation()));
        asset.setOwnershipType(trimToNull(req.ownershipType()));
        asset.setCondition(trimToNull(req.condition()));
        asset.setNotes(trimToNull(req.notes()));
    }

    public static AssetResponse toResponse(Asset a) {
        return new AssetResponse(
                a.getId(), a.getName(), a.getCategory(), a.getPurchaseValue(), a.getCurrentEstimatedValue(),
                a.getBrand(), a.getModel(), a.getDescription(), a.getSerialNumber(), a.getRegistrationNumber(),
                a.getPurchaseDate(), a.getPurchaseLocation(), a.getSellerOrVendor(), a.getInvoiceNumber(),
                a.getCurrentLocation(), a.getOwnershipType(), a.getCondition(), a.getStatus(),
                a.getNotes(), a.getPhotoFileIds(), a.getCreatedAt(), a.getUpdatedAt()
        );
    }

    public static ValuationResponse toValuationResponse(ValuationHistory v) {
        return new ValuationResponse(
                v.getId(), v.getAssetId(), v.getAmount(), v.getValuationDate(),
                v.getSourceType(), v.getSourceLabel(), v.getNotes(), v.getCreatedAt()
        );
    }

    public static OwnershipEventResponse toOwnershipResponse(OwnershipHistory o) {
        return new OwnershipEventResponse(
                o.getId(), o.getAssetId(), o.getEventType(), o.getEventDate(),
                o.getCounterparty(), o.getAmount(), o.getNotes(), o.getCreatedAt()
        );
    }

    private boolean containsIgnoreCase(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }

    private String trimToNull(String val) {
        if (val == null) return null;
        String trimmed = val.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static class ComparatorHelper {}
}
