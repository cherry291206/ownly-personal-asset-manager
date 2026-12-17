package com.ownly.backend.model;

import com.ownly.backend.model.enums.AssetDocumentCategory;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.time.LocalDate;

@Document(collection = "asset_documents")
@CompoundIndexes({
    @CompoundIndex(name = "idx_asset_docs_user_asset", def = "{'userId': 1, 'assetId': 1}"),
    @CompoundIndex(name = "idx_asset_docs_user_category", def = "{'userId': 1, 'category': 1}"),
    @CompoundIndex(name = "idx_asset_docs_user_expiry", def = "{'userId': 1, 'expiryDate': 1}"),
    @CompoundIndex(name = "idx_asset_docs_user_upload", def = "{'userId': 1, 'uploadDate': -1}")
})
public class AssetDocument {

    @Id
    private String id;

    @Indexed
    private String userId;

    @Indexed
    private String assetId;

    private String title;
    private AssetDocumentCategory category;
    private String originalFilename;
    private String mimeType;
    private long fileSize;
    private String gridFsFileId;
    private String sha256Hash;

    @Indexed
    private Instant uploadDate = Instant.now();

    private LocalDate issueDate;

    @Indexed
    private LocalDate expiryDate;

    private String notes;
    private boolean encrypted = true;
    private String encryptionAlgorithm = "AES-256-GCM";
    private String encryptionIvBase64;
    private Instant createdAt = Instant.now();
    private Instant updatedAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getAssetId() { return assetId; }
    public void setAssetId(String assetId) { this.assetId = assetId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public AssetDocumentCategory getCategory() { return category; }
    public void setCategory(AssetDocumentCategory category) { this.category = category; }

    public String getOriginalFilename() { return originalFilename; }
    public void setOriginalFilename(String originalFilename) { this.originalFilename = originalFilename; }

    public String getMimeType() { return mimeType; }
    public void setMimeType(String mimeType) { this.mimeType = mimeType; }

    public long getFileSize() { return fileSize; }
    public void setFileSize(long fileSize) { this.fileSize = fileSize; }

    public String getGridFsFileId() { return gridFsFileId; }
    public void setGridFsFileId(String gridFsFileId) { this.gridFsFileId = gridFsFileId; }

    public String getSha256Hash() { return sha256Hash; }
    public void setSha256Hash(String sha256Hash) { this.sha256Hash = sha256Hash; }

    public Instant getUploadDate() { return uploadDate; }
    public void setUploadDate(Instant uploadDate) { this.uploadDate = uploadDate; }

    public LocalDate getIssueDate() { return issueDate; }
    public void setIssueDate(LocalDate issueDate) { this.issueDate = issueDate; }

    public LocalDate getExpiryDate() { return expiryDate; }
    public void setExpiryDate(LocalDate expiryDate) { this.expiryDate = expiryDate; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public boolean isEncrypted() { return encrypted; }
    public void setEncrypted(boolean encrypted) { this.encrypted = encrypted; }

    public String getEncryptionAlgorithm() { return encryptionAlgorithm; }
    public void setEncryptionAlgorithm(String encryptionAlgorithm) { this.encryptionAlgorithm = encryptionAlgorithm; }

    public String getEncryptionIvBase64() { return encryptionIvBase64; }
    public void setEncryptionIvBase64(String encryptionIvBase64) { this.encryptionIvBase64 = encryptionIvBase64; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
