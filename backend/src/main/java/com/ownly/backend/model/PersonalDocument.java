package com.ownly.backend.model;

import com.ownly.backend.model.enums.PersonalDocumentCategory;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "personal_documents")
@CompoundIndexes({
    @CompoundIndex(name = "idx_personal_docs_user_category", def = "{'userId': 1, 'category': 1}"),
    @CompoundIndex(name = "idx_personal_docs_user_expiry", def = "{'userId': 1, 'expiryDate': 1}"),
    @CompoundIndex(name = "idx_personal_docs_user_upload", def = "{'userId': 1, 'createdAt': -1}")
})
public class PersonalDocument {

    @Id
    private String id;

    @Indexed
    private String userId;

    private PersonalDocumentCategory category;
    private String title;
    private String nameOnDocument;
    private String encryptedDocumentNumber;
    private String documentNumberIvBase64;
    private String maskedDocumentNumber;
    private String issuingAuthority;
    private LocalDate issueDate;

    @Indexed
    private LocalDate expiryDate;

    private String notes;

    private String pdfGridFsFileId;
    private String pdfFilename;
    private String pdfMimeType;
    private Long pdfSize;
    private String pdfSha256Hash;
    private String pdfEncryptionIvBase64;

    private String imageGridFsFileId;
    private String imageFilename;
    private String imageMimeType;
    private Long imageSize;
    private String imageEncryptionIvBase64;

    private List<UploadVersionEntry> uploadHistory = new ArrayList<>();
    private Instant createdAt = Instant.now();
    private Instant updatedAt = Instant.now();

    public static class UploadVersionEntry {
        private String fileType;
        private String filename;
        private long sizeBytes;
        private String sha256Hash;
        private Instant uploadedAt;
        private String action;

        public String getFileType() { return fileType; }
        public void setFileType(String fileType) { this.fileType = fileType; }
        public String getFilename() { return filename; }
        public void setFilename(String filename) { this.filename = filename; }
        public long getSizeBytes() { return sizeBytes; }
        public void setSizeBytes(long sizeBytes) { this.sizeBytes = sizeBytes; }
        public String getSha256Hash() { return sha256Hash; }
        public void setSha256Hash(String sha256Hash) { this.sha256Hash = sha256Hash; }
        public Instant getUploadedAt() { return uploadedAt; }
        public void setUploadedAt(Instant uploadedAt) { this.uploadedAt = uploadedAt; }
        public String getAction() { return action; }
        public void setAction(String action) { this.action = action; }
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public PersonalDocumentCategory getCategory() { return category; }
    public void setCategory(PersonalDocumentCategory category) { this.category = category; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getNameOnDocument() { return nameOnDocument; }
    public void setNameOnDocument(String nameOnDocument) { this.nameOnDocument = nameOnDocument; }

    public String getEncryptedDocumentNumber() { return encryptedDocumentNumber; }
    public void setEncryptedDocumentNumber(String encryptedDocumentNumber) { this.encryptedDocumentNumber = encryptedDocumentNumber; }

    public String getDocumentNumberIvBase64() { return documentNumberIvBase64; }
    public void setDocumentNumberIvBase64(String documentNumberIvBase64) { this.documentNumberIvBase64 = documentNumberIvBase64; }

    public String getMaskedDocumentNumber() { return maskedDocumentNumber; }
    public void setMaskedDocumentNumber(String maskedDocumentNumber) { this.maskedDocumentNumber = maskedDocumentNumber; }

    public String getIssuingAuthority() { return issuingAuthority; }
    public void setIssuingAuthority(String issuingAuthority) { this.issuingAuthority = issuingAuthority; }

    public LocalDate getIssueDate() { return issueDate; }
    public void setIssueDate(LocalDate issueDate) { this.issueDate = issueDate; }

    public LocalDate getExpiryDate() { return expiryDate; }
    public void setExpiryDate(LocalDate expiryDate) { this.expiryDate = expiryDate; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public String getPdfGridFsFileId() { return pdfGridFsFileId; }
    public void setPdfGridFsFileId(String pdfGridFsFileId) { this.pdfGridFsFileId = pdfGridFsFileId; }

    public String getPdfFilename() { return pdfFilename; }
    public void setPdfFilename(String pdfFilename) { this.pdfFilename = pdfFilename; }

    public String getPdfMimeType() { return pdfMimeType; }
    public void setPdfMimeType(String pdfMimeType) { this.pdfMimeType = pdfMimeType; }

    public Long getPdfSize() { return pdfSize; }
    public void setPdfSize(Long pdfSize) { this.pdfSize = pdfSize; }

    public String getPdfSha256Hash() { return pdfSha256Hash; }
    public void setPdfSha256Hash(String pdfSha256Hash) { this.pdfSha256Hash = pdfSha256Hash; }

    public String getPdfEncryptionIvBase64() { return pdfEncryptionIvBase64; }
    public void setPdfEncryptionIvBase64(String pdfEncryptionIvBase64) { this.pdfEncryptionIvBase64 = pdfEncryptionIvBase64; }

    public String getImageGridFsFileId() { return imageGridFsFileId; }
    public void setImageGridFsFileId(String imageGridFsFileId) { this.imageGridFsFileId = imageGridFsFileId; }

    public String getImageFilename() { return imageFilename; }
    public void setImageFilename(String imageFilename) { this.imageFilename = imageFilename; }

    public String getImageMimeType() { return imageMimeType; }
    public void setImageMimeType(String imageMimeType) { this.imageMimeType = imageMimeType; }

    public Long getImageSize() { return imageSize; }
    public void setImageSize(Long imageSize) { this.imageSize = imageSize; }

    public String getImageEncryptionIvBase64() { return imageEncryptionIvBase64; }
    public void setImageEncryptionIvBase64(String imageEncryptionIvBase64) { this.imageEncryptionIvBase64 = imageEncryptionIvBase64; }

    public List<UploadVersionEntry> getUploadHistory() { return uploadHistory; }
    public void setUploadHistory(List<UploadVersionEntry> uploadHistory) { this.uploadHistory = uploadHistory; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
