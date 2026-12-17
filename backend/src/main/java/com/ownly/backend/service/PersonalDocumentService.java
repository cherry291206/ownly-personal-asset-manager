package com.ownly.backend.service;

import com.ownly.backend.dto.DomainDtos.PersonalDocumentResponse;
import com.ownly.backend.dto.DomainDtos.UnmaskedNumberResponse;
import com.ownly.backend.exception.ApiException;
import com.ownly.backend.model.PersonalDocument;
import com.ownly.backend.model.enums.PersonalDocumentCategory;
import com.ownly.backend.repository.PersonalDocumentRepository;
import com.ownly.backend.security.AesGcmEncryptionService;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

@Service
public class PersonalDocumentService {

    private final PersonalDocumentRepository personalDocumentRepository;
    private final GridFsStorageService storageService;
    private final AesGcmEncryptionService encryptionService;
    private final AuditLogService auditLogService;

    public PersonalDocumentService(
            PersonalDocumentRepository personalDocumentRepository,
            GridFsStorageService storageService,
            AesGcmEncryptionService encryptionService,
            AuditLogService auditLogService
    ) {
        this.personalDocumentRepository = personalDocumentRepository;
        this.storageService = storageService;
        this.encryptionService = encryptionService;
        this.auditLogService = auditLogService;
    }

    public List<PersonalDocumentResponse> list(
            String userId,
            PersonalDocumentCategory category,
            String search,
            String expiryStatus
    ) {
        List<PersonalDocument> docs = personalDocumentRepository.findAllByUserIdOrderByCreatedAtDesc(userId);
        String q = search != null ? search.trim().toLowerCase(Locale.ROOT) : "";
        LocalDate today = LocalDate.now();
        LocalDate soon = today.plusDays(30);

        return docs.stream()
                .filter(d -> category == null || d.getCategory() == category)
                .filter(d -> q.isEmpty()
                        || containsIgnoreCase(d.getTitle(), q)
                        || containsIgnoreCase(d.getNameOnDocument(), q)
                        || containsIgnoreCase(d.getIssuingAuthority(), q))
                .filter(d -> matchesExpiryFilter(d.getExpiryDate(), expiryStatus, today, soon))
                .map(PersonalDocumentService::toResponse)
                .toList();
    }

    public PersonalDocumentResponse getById(String userId, String documentId) {
        PersonalDocument doc = requireOwned(userId, documentId);
        return toResponse(doc);
    }

    public PersonalDocumentResponse create(
            String userId,
            PersonalDocumentCategory category,
            String title,
            String nameOnDocument,
            String documentNumber,
            String issuingAuthority,
            LocalDate issueDate,
            LocalDate expiryDate,
            String notes,
            MultipartFile pdfFile,
            MultipartFile imageFile,
            String ip
    ) {
        if ((pdfFile == null || pdfFile.isEmpty()) && (imageFile == null || imageFile.isEmpty())) {
            throw ApiException.badRequest("Please attach a PDF or image file for this personal document");
        }

        PersonalDocument doc = new PersonalDocument();
        doc.setUserId(userId);
        doc.setCategory(category);
        doc.setTitle(title.trim());
        doc.setNameOnDocument(trimToNull(nameOnDocument));
        applyEncryptedDocumentNumber(doc, documentNumber);
        doc.setIssuingAuthority(trimToNull(issuingAuthority));
        doc.setIssueDate(issueDate);
        doc.setExpiryDate(expiryDate);
        doc.setNotes(trimToNull(notes));

        if (pdfFile != null && !pdfFile.isEmpty()) {
            GridFsStorageService.StoredFileInfo pdf = storageService.storeEncryptedPdf(pdfFile, userId, "PERSONAL_PDF");
            doc.setPdfGridFsFileId(pdf.gridFsFileId());
            doc.setPdfFilename(pdf.originalFilename());
            doc.setPdfMimeType(pdf.mimeType());
            doc.setPdfSize(pdf.originalSize());
            doc.setPdfSha256Hash(pdf.sha256Hash());
            doc.setPdfEncryptionIvBase64(pdf.ivBase64());
            doc.getUploadHistory().add(historyEntry("PDF", pdf.originalFilename(), pdf.originalSize(), pdf.sha256Hash(), "UPLOADED"));
        }

        if (imageFile != null && !imageFile.isEmpty()) {
            GridFsStorageService.StoredFileInfo img = storageService.storeEncryptedImage(imageFile, userId, "PERSONAL_IMAGE");
            doc.setImageGridFsFileId(img.gridFsFileId());
            doc.setImageFilename(img.originalFilename());
            doc.setImageMimeType(img.mimeType());
            doc.setImageSize(img.originalSize());
            doc.setImageEncryptionIvBase64(img.ivBase64());
            doc.getUploadHistory().add(historyEntry("IMAGE", img.originalFilename(), img.originalSize(), img.sha256Hash(), "UPLOADED"));
        }

        doc = personalDocumentRepository.save(doc);
        auditLogService.record(userId, "PERSONAL_DOCUMENT_CREATED", "PERSONAL_DOCUMENT", doc.getId(),
                "Uploaded personal document category=" + doc.getCategory(), ip);
        return toResponse(doc);
    }

    public PersonalDocumentResponse replace(
            String userId,
            String documentId,
            PersonalDocumentCategory category,
            String title,
            String nameOnDocument,
            String documentNumber,
            String issuingAuthority,
            LocalDate issueDate,
            LocalDate expiryDate,
            String notes,
            MultipartFile pdfFile,
            MultipartFile imageFile,
            String ip
    ) {
        PersonalDocument doc = requireOwned(userId, documentId);
        if (category != null) doc.setCategory(category);
        if (title != null && !title.isBlank()) doc.setTitle(title.trim());
        if (nameOnDocument != null) doc.setNameOnDocument(trimToNull(nameOnDocument));
        if (documentNumber != null && !documentNumber.isBlank()) {
            applyEncryptedDocumentNumber(doc, documentNumber);
        }
        if (issuingAuthority != null) doc.setIssuingAuthority(trimToNull(issuingAuthority));
        if (issueDate != null) doc.setIssueDate(issueDate);
        if (expiryDate != null) doc.setExpiryDate(expiryDate);
        if (notes != null) doc.setNotes(trimToNull(notes));

        if (pdfFile != null && !pdfFile.isEmpty()) {
            String oldId = doc.getPdfGridFsFileId();
            GridFsStorageService.StoredFileInfo pdf = storageService.storeEncryptedPdf(pdfFile, userId, "PERSONAL_PDF");
            doc.setPdfGridFsFileId(pdf.gridFsFileId());
            doc.setPdfFilename(pdf.originalFilename());
            doc.setPdfMimeType(pdf.mimeType());
            doc.setPdfSize(pdf.originalSize());
            doc.setPdfSha256Hash(pdf.sha256Hash());
            doc.setPdfEncryptionIvBase64(pdf.ivBase64());
            doc.getUploadHistory().add(historyEntry("PDF", pdf.originalFilename(), pdf.originalSize(), pdf.sha256Hash(), "REPLACED"));
            storageService.deleteOwnedFile(oldId, userId);
        }

        if (imageFile != null && !imageFile.isEmpty()) {
            String oldId = doc.getImageGridFsFileId();
            GridFsStorageService.StoredFileInfo img = storageService.storeEncryptedImage(imageFile, userId, "PERSONAL_IMAGE");
            doc.setImageGridFsFileId(img.gridFsFileId());
            doc.setImageFilename(img.originalFilename());
            doc.setImageMimeType(img.mimeType());
            doc.setImageSize(img.originalSize());
            doc.setImageEncryptionIvBase64(img.ivBase64());
            doc.getUploadHistory().add(historyEntry("IMAGE", img.originalFilename(), img.originalSize(), img.sha256Hash(), "REPLACED"));
            storageService.deleteOwnedFile(oldId, userId);
        }

        doc.setUpdatedAt(Instant.now());
        doc = personalDocumentRepository.save(doc);
        auditLogService.record(userId, "PERSONAL_DOCUMENT_UPDATED", "PERSONAL_DOCUMENT", doc.getId(),
                "Updated/replaced personal document category=" + doc.getCategory(), ip);
        return toResponse(doc);
    }

    public GridFsStorageService.RetrievedFile downloadPdf(String userId, String documentId, String ip) {
        PersonalDocument doc = requireOwned(userId, documentId);
        if (doc.getPdfGridFsFileId() == null) {
            throw ApiException.notFound("No PDF attached to this personal document");
        }
        auditLogService.record(userId, "PERSONAL_DOCUMENT_DOWNLOADED", "PERSONAL_DOCUMENT", documentId,
                "Downloaded encrypted personal PDF", ip);
        return storageService.retrieveDecryptedFile(doc.getPdfGridFsFileId(), userId);
    }

    public GridFsStorageService.RetrievedFile downloadImage(String userId, String documentId, String ip) {
        PersonalDocument doc = requireOwned(userId, documentId);
        if (doc.getImageGridFsFileId() == null) {
            throw ApiException.notFound("No image attached to this personal document");
        }
        auditLogService.record(userId, "PERSONAL_DOCUMENT_IMAGE_DOWNLOADED", "PERSONAL_DOCUMENT", documentId,
                "Downloaded encrypted personal image", ip);
        return storageService.retrieveDecryptedFile(doc.getImageGridFsFileId(), userId);
    }

    public UnmaskedNumberResponse revealDocumentNumber(String userId, String documentId, String ip) {
        PersonalDocument doc = requireOwned(userId, documentId);
        if (doc.getEncryptedDocumentNumber() == null || doc.getDocumentNumberIvBase64() == null) {
            throw ApiException.notFound("No document number stored for this record");
        }
        String plaintext = encryptionService.decryptString(doc.getEncryptedDocumentNumber(), doc.getDocumentNumberIvBase64());
        auditLogService.record(userId, "PERSONAL_NUMBER_REVEALED", "PERSONAL_DOCUMENT", documentId,
                "Revealed masked document number after re-authentication", ip);
        return new UnmaskedNumberResponse(documentId, plaintext);
    }

    public void delete(String userId, String documentId, String ip) {
        PersonalDocument doc = requireOwned(userId, documentId);
        storageService.deleteOwnedFile(doc.getPdfGridFsFileId(), userId);
        storageService.deleteOwnedFile(doc.getImageGridFsFileId(), userId);
        personalDocumentRepository.delete(doc);
        auditLogService.record(userId, "PERSONAL_DOCUMENT_DELETED", "PERSONAL_DOCUMENT", documentId,
                "Permanently deleted personal document category=" + doc.getCategory(), ip);
    }

    private PersonalDocument requireOwned(String userId, String documentId) {
        return personalDocumentRepository.findByIdAndUserId(documentId, userId)
                .orElseThrow(() -> ApiException.notFound("Personal document not found"));
    }

    private void applyEncryptedDocumentNumber(PersonalDocument doc, String rawNumber) {
        String trimmed = trimToNull(rawNumber);
        if (trimmed == null) {
            doc.setEncryptedDocumentNumber(null);
            doc.setDocumentNumberIvBase64(null);
            doc.setMaskedDocumentNumber(null);
            return;
        }
        AesGcmEncryptionService.EncryptedText enc = encryptionService.encryptString(trimmed);
        doc.setEncryptedDocumentNumber(enc.ciphertextBase64());
        doc.setDocumentNumberIvBase64(enc.ivBase64());
        doc.setMaskedDocumentNumber(AesGcmEncryptionService.maskSensitiveNumber(trimmed));
    }

    private PersonalDocument.UploadVersionEntry historyEntry(String type, String filename, long size, String sha, String action) {
        PersonalDocument.UploadVersionEntry entry = new PersonalDocument.UploadVersionEntry();
        entry.setFileType(type);
        entry.setFilename(filename);
        entry.setSizeBytes(size);
        entry.setSha256Hash(sha);
        entry.setUploadedAt(Instant.now());
        entry.setAction(action);
        return entry;
    }

    public static PersonalDocumentResponse toResponse(PersonalDocument d) {
        return new PersonalDocumentResponse(
                d.getId(), d.getCategory(), d.getTitle(), d.getNameOnDocument(),
                d.getMaskedDocumentNumber(), d.getEncryptedDocumentNumber() != null,
                d.getIssuingAuthority(), d.getIssueDate(), d.getExpiryDate(), d.getNotes(),
                d.getPdfFilename(), d.getPdfSize(), d.getImageFilename(), d.getImageSize(),
                d.getUploadHistory(), d.getCreatedAt(), d.getUpdatedAt()
        );
    }

    private boolean matchesExpiryFilter(LocalDate expiry, String status, LocalDate today, LocalDate soon) {
        if (status == null || status.isBlank() || "ALL".equalsIgnoreCase(status)) return true;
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
