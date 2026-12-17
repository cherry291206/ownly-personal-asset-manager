package com.ownly.backend.controller;

import com.ownly.backend.dto.DomainDtos.PersonalDocumentResponse;
import com.ownly.backend.dto.DomainDtos.UnmaskedNumberResponse;
import com.ownly.backend.model.enums.PersonalDocumentCategory;
import com.ownly.backend.security.SecurityUtils;
import com.ownly.backend.service.GridFsStorageService;
import com.ownly.backend.service.PersonalDocumentService;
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
@RequestMapping("/api/v1/personal-documents")
public class PersonalDocumentController {

    private final PersonalDocumentService personalDocumentService;
    private final SecurityUtils securityUtils;

    public PersonalDocumentController(PersonalDocumentService personalDocumentService, SecurityUtils securityUtils) {
        this.personalDocumentService = personalDocumentService;
        this.securityUtils = securityUtils;
    }

    @GetMapping
    public ResponseEntity<List<PersonalDocumentResponse>> list(
            @RequestParam(required = false) PersonalDocumentCategory category,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String expiryStatus
    ) {
        return ResponseEntity.ok(personalDocumentService.list(
                securityUtils.currentUserId(), category, search, expiryStatus));
    }

    @GetMapping("/{documentId}")
    public ResponseEntity<PersonalDocumentResponse> getOne(@PathVariable String documentId) {
        return ResponseEntity.ok(personalDocumentService.getById(securityUtils.currentUserId(), documentId));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PersonalDocumentResponse> create(
            @RequestParam PersonalDocumentCategory category,
            @RequestParam String title,
            @RequestParam(required = false) String nameOnDocument,
            @RequestParam(required = false) String documentNumber,
            @RequestParam(required = false) String issuingAuthority,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate issueDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expiryDate,
            @RequestParam(required = false) String notes,
            @RequestPart(value = "pdfFile", required = false) MultipartFile pdfFile,
            @RequestPart(value = "imageFile", required = false) MultipartFile imageFile,
            HttpServletRequest http
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(personalDocumentService.create(
                securityUtils.currentUserId(), category, title, nameOnDocument, documentNumber,
                issuingAuthority, issueDate, expiryDate, notes, pdfFile, imageFile, http.getRemoteAddr()));
    }

    @PutMapping(value = "/{documentId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PersonalDocumentResponse> replace(
            @PathVariable String documentId,
            @RequestParam(required = false) PersonalDocumentCategory category,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String nameOnDocument,
            @RequestParam(required = false) String documentNumber,
            @RequestParam(required = false) String issuingAuthority,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate issueDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expiryDate,
            @RequestParam(required = false) String notes,
            @RequestPart(value = "pdfFile", required = false) MultipartFile pdfFile,
            @RequestPart(value = "imageFile", required = false) MultipartFile imageFile,
            HttpServletRequest http
    ) {
        return ResponseEntity.ok(personalDocumentService.replace(
                securityUtils.currentUserId(), documentId, category, title, nameOnDocument, documentNumber,
                issuingAuthority, issueDate, expiryDate, notes, pdfFile, imageFile, http.getRemoteAddr()));
    }

    @GetMapping("/{documentId}/download-pdf")
    public ResponseEntity<byte[]> downloadPdf(
            @PathVariable String documentId,
            @RequestHeader(value = "X-Reauth-Token", required = false) String reauthToken,
            HttpServletRequest http
    ) {
        String userId = securityUtils.currentUserId();
        securityUtils.requireValidReauthToken(reauthToken, userId);
        GridFsStorageService.RetrievedFile file = personalDocumentService.downloadPdf(userId, documentId, http.getRemoteAddr());
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.mimeType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + file.filename() + "\"")
                .body(file.bytes());
    }

    @GetMapping("/{documentId}/download-image")
    public ResponseEntity<byte[]> downloadImage(
            @PathVariable String documentId,
            @RequestHeader(value = "X-Reauth-Token", required = false) String reauthToken,
            HttpServletRequest http
    ) {
        String userId = securityUtils.currentUserId();
        securityUtils.requireValidReauthToken(reauthToken, userId);
        GridFsStorageService.RetrievedFile file = personalDocumentService.downloadImage(userId, documentId, http.getRemoteAddr());
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.mimeType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + file.filename() + "\"")
                .body(file.bytes());
    }

    @GetMapping("/{documentId}/reveal-number")
    public ResponseEntity<UnmaskedNumberResponse> revealNumber(
            @PathVariable String documentId,
            @RequestHeader(value = "X-Reauth-Token", required = false) String reauthToken,
            HttpServletRequest http
    ) {
        String userId = securityUtils.currentUserId();
        securityUtils.requireValidReauthToken(reauthToken, userId);
        return ResponseEntity.ok(personalDocumentService.revealDocumentNumber(userId, documentId, http.getRemoteAddr()));
    }

    @DeleteMapping("/{documentId}")
    public ResponseEntity<Void> delete(@PathVariable String documentId, HttpServletRequest http) {
        personalDocumentService.delete(securityUtils.currentUserId(), documentId, http.getRemoteAddr());
        return ResponseEntity.noContent().build();
    }
}
