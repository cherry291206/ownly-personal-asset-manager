package com.ownly.backend.controller;

import com.ownly.backend.dto.DomainDtos.AssetDocumentResponse;
import com.ownly.backend.model.enums.AssetDocumentCategory;
import com.ownly.backend.security.SecurityUtils;
import com.ownly.backend.service.AssetDocumentService;
import com.ownly.backend.service.GridFsStorageService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/asset-documents")
public class AssetDocumentController {

    private final AssetDocumentService assetDocumentService;
    private final SecurityUtils securityUtils;

    public AssetDocumentController(AssetDocumentService assetDocumentService, SecurityUtils securityUtils) {
        this.assetDocumentService = assetDocumentService;
        this.securityUtils = securityUtils;
    }

    @GetMapping
    public ResponseEntity<List<AssetDocumentResponse>> list(
            @RequestParam(required = false) String assetId,
            @RequestParam(required = false) AssetDocumentCategory category,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String expiryStatus
    ) {
        return ResponseEntity.ok(assetDocumentService.list(
                securityUtils.currentUserId(), assetId, category, search, expiryStatus));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<AssetDocumentResponse> upload(
            @RequestParam(required = false) String assetId,
            @RequestParam String title,
            @RequestParam AssetDocumentCategory category,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate issueDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expiryDate,
            @RequestParam(required = false) String notes,
            @RequestPart("file") MultipartFile file,
            HttpServletRequest http
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(assetDocumentService.upload(
                securityUtils.currentUserId(), assetId, title, category, issueDate, expiryDate, notes, file, http.getRemoteAddr()));
    }

    @PutMapping(value = "/{documentId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<AssetDocumentResponse> replace(
            @PathVariable String documentId,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) AssetDocumentCategory category,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate issueDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expiryDate,
            @RequestParam(required = false) String notes,
            @RequestPart(value = "file", required = false) MultipartFile file,
            HttpServletRequest http
    ) {
        return ResponseEntity.ok(assetDocumentService.replace(
                securityUtils.currentUserId(), documentId, title, category, issueDate, expiryDate, notes, file, http.getRemoteAddr()));
    }

    @GetMapping("/{documentId}/download")
    public ResponseEntity<byte[]> download(@PathVariable String documentId) {
        GridFsStorageService.RetrievedFile file =
                assetDocumentService.download(securityUtils.currentUserId(), documentId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.mimeType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + file.filename() + "\"")
                .body(file.bytes());
    }

    @DeleteMapping("/{documentId}")
    public ResponseEntity<Void> delete(@PathVariable String documentId, HttpServletRequest http) {
        assetDocumentService.delete(securityUtils.currentUserId(), documentId, http.getRemoteAddr());
        return ResponseEntity.noContent().build();
    }
}
