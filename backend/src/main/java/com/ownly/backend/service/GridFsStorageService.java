package com.ownly.backend.service;

import com.mongodb.client.gridfs.model.GridFSFile;
import com.ownly.backend.config.AppProperties;
import com.ownly.backend.exception.ApiException;
import com.ownly.backend.security.AesGcmEncryptionService;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.gridfs.GridFsResource;
import org.springframework.data.mongodb.gridfs.GridFsTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Set;

@Service
public class GridFsStorageService {

    private static final Set<String> ALLOWED_IMAGE_MIME = Set.of("image/jpeg", "image/png", "image/webp");

    private final GridFsTemplate gridFsTemplate;
    private final AesGcmEncryptionService encryptionService;
    private final AppProperties props;

    public GridFsStorageService(
            GridFsTemplate gridFsTemplate,
            AesGcmEncryptionService encryptionService,
            AppProperties props
    ) {
        this.gridFsTemplate = gridFsTemplate;
        this.encryptionService = encryptionService;
        this.props = props;
    }

    public record StoredFileInfo(
            String gridFsFileId,
            String originalFilename,
            String mimeType,
            long originalSize,
            String sha256Hash,
            String ivBase64
    ) {}

    public record RetrievedFile(
            byte[] bytes,
            String filename,
            String mimeType
    ) {}

    public StoredFileInfo storeEncryptedPdf(MultipartFile file, String userId, String purpose) {
        byte[] rawBytes = readAndValidateSize(file);
        validatePdfBytes(rawBytes, file.getContentType());
        return encryptAndStore(rawBytes, sanitizeFilename(file.getOriginalFilename(), "document.pdf"),
                "application/pdf", userId, purpose);
    }

    public StoredFileInfo storeEncryptedImage(MultipartFile file, String userId, String purpose) {
        byte[] rawBytes = readAndValidateSize(file);
        String detectedMime = validateImageBytes(rawBytes, file.getContentType());
        return encryptAndStore(rawBytes, sanitizeFilename(file.getOriginalFilename(), "image.jpg"),
                detectedMime, userId, purpose);
    }

    public RetrievedFile retrieveDecryptedFile(String gridFsFileId, String expectedUserId) {
        if (gridFsFileId == null || gridFsFileId.isBlank()) {
            throw ApiException.notFound("File not attached");
        }
        GridFSFile gridFSFile = gridFsTemplate.findOne(new Query(Criteria.where("_id").is(gridFsFileId)));
        if (gridFSFile == null) {
            throw ApiException.notFound("File not found");
        }
        Document metadata = gridFSFile.getMetadata();
        String ownerId = metadata != null ? metadata.getString("userId") : null;
        if (ownerId == null || !ownerId.equals(expectedUserId)) {
            throw ApiException.forbidden("You do not have permission to access this document");
        }
        String ivBase64 = metadata.getString("ivBase64");
        String mimeType = metadata.getString("mimeType");
        String originalFilename = metadata.getString("originalFilename");
        try {
            GridFsResource resource = gridFsTemplate.getResource(gridFSFile);
            byte[] ciphertext = resource.getInputStream().readAllBytes();
            byte[] plaintext = encryptionService.decryptBytes(ciphertext, ivBase64);
            return new RetrievedFile(
                    plaintext,
                    originalFilename != null ? originalFilename : gridFSFile.getFilename(),
                    mimeType != null ? mimeType : "application/octet-stream"
            );
        } catch (IOException ex) {
            throw ApiException.badRequest("Failed to read stored document");
        }
    }

    public void deleteOwnedFile(String gridFsFileId, String expectedUserId) {
        if (gridFsFileId == null || gridFsFileId.isBlank()) {
            return;
        }
        GridFSFile gridFSFile = gridFsTemplate.findOne(new Query(Criteria.where("_id").is(gridFsFileId)));
        if (gridFSFile == null) {
            return;
        }
        Document metadata = gridFSFile.getMetadata();
        String ownerId = metadata != null ? metadata.getString("userId") : null;
        if (!expectedUserId.equals(ownerId)) {
            throw ApiException.forbidden("You do not have permission to delete this file");
        }
        gridFsTemplate.delete(new Query(Criteria.where("_id").is(gridFsFileId)));
    }

    private StoredFileInfo encryptAndStore(
            byte[] rawBytes,
            String filename,
            String mimeType,
            String userId,
            String purpose
    ) {
        String sha256 = sha256Hex(rawBytes);
        AesGcmEncryptionService.EncryptedBytes encrypted = encryptionService.encryptBytes(rawBytes);

        Document metadata = new Document();
        metadata.put("userId", userId);
        metadata.put("purpose", purpose);
        metadata.put("mimeType", mimeType);
        metadata.put("originalFilename", filename);
        metadata.put("originalSize", (long) rawBytes.length);
        metadata.put("sha256Hash", sha256);
        metadata.put("ivBase64", encrypted.ivBase64());
        metadata.put("algorithm", "AES-256-GCM");

        ObjectId id = gridFsTemplate.store(
                new ByteArrayInputStream(encrypted.ciphertext()),
                filename + ".enc",
                "application/octet-stream",
                metadata
        );

        return new StoredFileInfo(id.toHexString(), filename, mimeType, rawBytes.length, sha256, encrypted.ivBase64());
    }

    private byte[] readAndValidateSize(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("Uploaded file cannot be empty");
        }
        if (file.getSize() > props.getStorage().getMaxUploadBytes()) {
            throw ApiException.badRequest("File exceeds maximum allowed size of 15 MB");
        }
        try {
            byte[] bytes = file.getBytes();
            if (bytes.length == 0) {
                throw ApiException.badRequest("Uploaded file cannot be empty");
            }
            if (bytes.length > props.getStorage().getMaxUploadBytes()) {
                throw ApiException.badRequest("File exceeds maximum allowed size of 15 MB");
            }
            return bytes;
        } catch (IOException ex) {
            throw ApiException.badRequest("Unable to read uploaded file");
        }
    }

    private void validatePdfBytes(byte[] bytes, String declaredMime) {
        if (declaredMime != null && !declaredMime.isBlank()
                && !declaredMime.equalsIgnoreCase("application/pdf")
                && !declaredMime.equalsIgnoreCase("application/octet-stream")) {
            throw ApiException.badRequest("Invalid MIME type. Only PDF files (application/pdf) are allowed.");
        }
        // Check %PDF- magic header within the first 16 bytes
        byte[] prefix = Arrays.copyOf(bytes, Math.min(bytes.length, 16));
        String header = new String(prefix);
        if (!header.contains("%PDF-")) {
            throw ApiException.badRequest("Invalid file content: file does not match valid PDF signature (%PDF-)");
        }
    }

    private String validateImageBytes(byte[] bytes, String declaredMime) {
        if (declaredMime != null && !declaredMime.isBlank()
                && !ALLOWED_IMAGE_MIME.contains(declaredMime.toLowerCase())
                && !declaredMime.equalsIgnoreCase("application/octet-stream")) {
            throw ApiException.badRequest("Invalid image MIME type. Allowed: JPEG, PNG, WEBP");
        }
        if (bytes.length >= 3 && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if (bytes.length >= 8 && (bytes[0] & 0xFF) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47) {
            return "image/png";
        }
        if (bytes.length >= 12 && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
            return "image/webp";
        }
        throw ApiException.badRequest("Invalid image content: file signature is not a valid JPEG, PNG, or WEBP image");
    }

    private String sanitizeFilename(String name, String fallback) {
        if (name == null || name.isBlank()) {
            return fallback;
        }
        return name.replaceAll("[^a-zA-Z0-9._\\- ]", "_");
    }

    private String sha256Hex(byte[] bytes) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(bytes);
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to hash file", ex);
        }
    }
}
