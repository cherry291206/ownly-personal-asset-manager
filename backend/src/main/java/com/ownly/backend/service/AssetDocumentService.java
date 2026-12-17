package com.ownly.backend.service;

import com.ownly.backend.dto.DomainDtos.AssetDocumentResponse;
import com.ownly.backend.exception.ApiException;
import com.ownly.backend.model.Asset;
import com.ownly.backend.model.AssetDocument;
import com.ownly.backend.model.enums.AssetDocumentCategory;
import com.ownly.backend.repository.AssetDocumentRepository;
import com.ownly.backend.repository.AssetRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AssetDocumentService {

    private final AssetDocumentRepository assetDocumentRepository;
    private final AssetRepository assetRepository;
    private final GridFsStorageService storageService;
    private final AuditLogService auditLogService;

    public AssetDocumentService(
            AssetDocumentRepository assetDocumentRepository,
            AssetRepository assetRepository,
            GridFsStorageService storageService,
            AuditLogService auditLogService
    ) {
        this.assetDocumentRepository = assetDocumentRepository;
        this.assetRepository = assetRepository;
        this.storageService = storageService;
        this.auditLogService = auditLogService;
    }

    public List<AssetDocumentResponse> list(
            String userId,
            String assetId,
            AssetDocumentCategory category,
            String search,
            String expiryStatus
    ) {
        List<AssetDocument> docs = (assetId != null && !assetId.isBlank())
                ? assetDocumentRepository.findAllByUserIdAndAssetIdOrderByUploadDateDesc(userId, assetId)
                : assetDocumentRepository.findAllByUserIdOrderByUploadDateDesc(userId);

        Map<String, String> assetNames = assetRepository.findAllByUserIdOrderByCreatedAtDesc(userId)
                .stream().collect(Collectors.toMap(Asset::getId, Asset::getName, (a, b) -> a));

        String q = search != null ? search.trim().toLowerCase(Locale.ROOT) : "";
        LocalDate today = LocalDate.now();
        LocalDate soon = today.plusDays(30);

        return docs.stream()
                .filter(d -> category == null || d.getCategory() == category)
                .filter(d -> q.isEmpty()
                        || containsIgnoreCase(d.getTitle(), q)
                        || containsIgnoreCase(d.getOriginalFilename(), q)
                        || containsIgnoreCase(d.getNotes(), q))
                .filter(d -> matchesExpiryFilter(d.getExpiryDate(), expiryStatus, today, soon))
                .map(d -> toResponse(d, assetNames.getOrDefault(d.getAssetId(), "")))
                .toList();
    }

    public AssetDocumentResponse upload(
            String userId,
            String assetId,
            String title,
            AssetDocumentCategory category,
            LocalDate issueDate,
            LocalDate expiryDate,
            String notes,
            MultipartFile file,
            String ip
    ) {
        Asset asset = null;
        if (assetId != null && !assetId.isBlank()) {
            asset = assetRepository.findByIdAndUserId(assetId, userId)
                    .orElseThrow(() -> ApiException.notFound("Associated asset not found"));
        }

        GridFsStorageService.StoredFileInfo stored = storageService.storeEncryptedPdf(file, userId, "ASSET_DOCUMENT");

        AssetDocument doc = new AssetDocument();
        doc.setUserId(userId);
        doc.setAssetId(asset != null ? asset.getId() : null);
        doc.setTitle(title.trim());
        doc.setCategory(category);
        doc.setOriginalFilename(stored.originalFilename());
        doc.setMimeType(stored.mimeType());
        doc.setFileSize(stored.originalSize());
        doc.setGridFsFileId(stored.gridFsFileId());
        doc.setSha256Hash(stored.sha256Hash());
        doc.setIssueDate(issueDate);
        doc.setExpiryDate(expiryDate);
        doc.setNotes(trimToNull(notes));
        doc.setEncrypted(true);
        doc.setEncryptionAlgorithm("AES-256-GCM");
        doc.setEncryptionIvBase64(stored.ivBase64());
        doc = assetDocumentRepository.save(doc);

        auditLogService.record(userId, "ASSET_DOCUMENT_UPLOADED", "ASSET_DOCUMENT", doc.getId(),
                "Uploaded encrypted PDF: " + doc.getTitle(), ip);
        return toResponse(doc, asset != null ? asset.getName() : "");
    }

    public AssetDocumentResponse replace(
            String userId,
            String documentId,
            String title,
            AssetDocumentCategory category,
            LocalDate issueDate,
            LocalDate expiryDate,
            String notes,
            MultipartFile file,
            String ip
    ) {
        AssetDocument doc = assetDocumentRepository.findByIdAndUserId(documentId, userId)
                .orElseThrow(() -> ApiException.notFound("Asset document not found"));

        if (file != null && !file.isEmpty()) {
            String oldGridFsId = doc.getGridFsFileId();
            GridFsStorageService.StoredFileInfo stored = storageService.storeEncryptedPdf(file, userId, "ASSET_DOCUMENT");
            doc.setOriginalFilename(stored.originalFilename());
            doc.setMimeType(stored.mimeType());
            doc.setFileSize(stored.originalSize());
            doc.setGridFsFileId(stored.gridFsFileId());
            doc.setSha256Hash(stored.sha256Hash());
            doc.setEncryptionIvBase64(stored.ivBase64());
            doc.setUploadDate(Instant.now());
            storageService.deleteOwnedFile(oldGridFsId, userId);
        }
        if (title != null && !title.isBlank()) {
            doc.setTitle(title.trim());
        }
        if (category != null) {
            doc.setCategory(category);
        }
        if (issueDate != null) {
            doc.setIssueDate(issueDate);
        }
        if (expiryDate != null) {
            doc.setExpiryDate(expiryDate);
        }
        if (notes != null) {
            doc.setNotes(trimToNull(notes));
        }
        doc.setUpdatedAt(Instant.now());
        doc = assetDocumentRepository.save(doc);

        String assetName = doc.getAssetId() == null ? "" : assetRepository.findByIdAndUserId(doc.getAssetId(), userId)
                .map(Asset::getName).orElse("");

        auditLogService.record(userId, "ASSET_DOCUMENT_REPLACED", "ASSET_DOCUMENT", doc.getId(),
                "Updated/replaced asset document: " + doc.getTitle(), ip);
        return toResponse(doc, assetName);
    }

    public GridFsStorageService.RetrievedFile download(String userId, String documentId) {
        AssetDocument doc = assetDocumentRepository.findByIdAndUserId(documentId, userId)
                .orElseThrow(() -> ApiException.notFound("Asset document not found"));
        return storageService.retrieveDecryptedFile(doc.getGridFsFileId(), userId);
    }

    public void delete(String userId, String documentId, String ip) {
        AssetDocument doc = assetDocumentRepository.findByIdAndUserId(documentId, userId)
                .orElseThrow(() -> ApiException.notFound("Asset document not found"));
        storageService.deleteOwnedFile(doc.getGridFsFileId(), userId);
        assetDocumentRepository.delete(doc);
        auditLogService.record(userId, "ASSET_DOCUMENT_DELETED", "ASSET_DOCUMENT", documentId,
                "Deleted asset document: " + doc.getTitle(), ip);
    }

    public static AssetDocumentResponse toResponse(AssetDocument d, String assetName) {
        return new AssetDocumentResponse(
                d.getId(), d.getAssetId(), assetName, d.getTitle(), d.getCategory(),
                d.getOriginalFilename(), d.getMimeType(), d.getFileSize(), d.getSha256Hash(),
                d.getUploadDate(), d.getIssueDate(), d.getExpiryDate(), d.getNotes(),
                d.isEncrypted(), d.getEncryptionAlgorithm()
        );
    }

    private boolean matchesExpiryFilter(LocalDate expiry, String status, LocalDate today, LocalDate soon) {
        if (status == null || status.isBlank() || "ALL".equalsIgnoreCase(status)) {
            return true;
        }
        return switch (status.toUpperCase(Locale.ROOT)) {
            case "EXPIRED" -> expiry != null && expiry.isBefore(today);
            case "EXPIRING_SOON" -> expiry != null && !expiry.isBefore(today) && !expiry.isAfter(soon);
            case "ACTIVE" -> expiry == null || !expiry.isBefore(today);
            default -> true;
        };
    }

    private boolean containsIgnoreCase(String value, String q) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(q);
    }

    private String trimToNull(String val) {
        if (val == null) return null;
        String t = val.trim();
        return t.isEmpty() ? null : t;
    }
}
