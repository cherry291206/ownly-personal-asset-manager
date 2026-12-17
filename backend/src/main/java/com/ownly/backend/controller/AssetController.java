package com.ownly.backend.controller;

import com.ownly.backend.dto.DomainDtos.*;
import com.ownly.backend.model.enums.AssetCategory;
import com.ownly.backend.security.SecurityUtils;
import com.ownly.backend.service.AssetService;
import com.ownly.backend.service.GridFsStorageService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/assets")
public class AssetController {

    private final AssetService assetService;
    private final SecurityUtils securityUtils;

    public AssetController(AssetService assetService, SecurityUtils securityUtils) {
        this.assetService = assetService;
        this.securityUtils = securityUtils;
    }

    @GetMapping
    public ResponseEntity<List<AssetResponse>> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) AssetCategory category,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String sortDir
    ) {
        return ResponseEntity.ok(assetService.listAssets(
                securityUtils.currentUserId(), search, category, sortBy, sortDir));
    }

    @PostMapping
    public ResponseEntity<AssetResponse> create(@Valid @RequestBody AssetRequest req, HttpServletRequest http) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(assetService.createAsset(securityUtils.currentUserId(), req, http.getRemoteAddr()));
    }

    @GetMapping("/{assetId}")
    public ResponseEntity<AssetDetailResponse> detail(@PathVariable String assetId) {
        return ResponseEntity.ok(assetService.getAssetDetail(securityUtils.currentUserId(), assetId));
    }

    @PutMapping("/{assetId}")
    public ResponseEntity<AssetResponse> update(
            @PathVariable String assetId,
            @Valid @RequestBody AssetRequest req,
            HttpServletRequest http
    ) {
        return ResponseEntity.ok(assetService.updateAsset(securityUtils.currentUserId(), assetId, req, http.getRemoteAddr()));
    }

    @DeleteMapping("/{assetId}")
    public ResponseEntity<Void> delete(@PathVariable String assetId, HttpServletRequest http) {
        assetService.deleteAsset(securityUtils.currentUserId(), assetId, http.getRemoteAddr());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{assetId}/valuations")
    public ResponseEntity<ValuationResponse> addValuation(
            @PathVariable String assetId,
            @Valid @RequestBody ValuationRequest req,
            HttpServletRequest http
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(assetService.addValuation(securityUtils.currentUserId(), assetId, req, http.getRemoteAddr()));
    }

    @GetMapping("/{assetId}/valuations")
    public ResponseEntity<List<ValuationResponse>> listValuations(@PathVariable String assetId) {
        return ResponseEntity.ok(assetService.listValuations(securityUtils.currentUserId(), assetId));
    }

    @PostMapping("/{assetId}/ownership-events")
    public ResponseEntity<OwnershipEventResponse> addOwnershipEvent(
            @PathVariable String assetId,
            @Valid @RequestBody OwnershipEventRequest req,
            HttpServletRequest http
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(assetService.addOwnershipEvent(securityUtils.currentUserId(), assetId, req, http.getRemoteAddr()));
    }

    @PostMapping(value = "/{assetId}/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<AssetResponse> uploadPhoto(
            @PathVariable String assetId,
            @RequestPart("file") MultipartFile file
    ) {
        return ResponseEntity.ok(assetService.uploadAssetPhoto(securityUtils.currentUserId(), assetId, file));
    }

    @GetMapping("/{assetId}/photos/{fileId}")
    public ResponseEntity<byte[]> downloadPhoto(@PathVariable String assetId, @PathVariable String fileId) {
        GridFsStorageService.RetrievedFile file =
                assetService.downloadAssetPhoto(securityUtils.currentUserId(), assetId, fileId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.mimeType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + file.filename() + "\"")
                .body(file.bytes());
    }
}
