package com.ownly.backend.controller;

import com.ownly.backend.dto.DomainDtos.*;
import com.ownly.backend.model.enums.DomainEnums.ReminderStatus;
import com.ownly.backend.security.SecurityUtils;
import com.ownly.backend.service.LifecycleService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class LifecycleController {

    private final LifecycleService lifecycleService;
    private final SecurityUtils securityUtils;

    public LifecycleController(LifecycleService lifecycleService, SecurityUtils securityUtils) {
        this.lifecycleService = lifecycleService;
        this.securityUtils = securityUtils;
    }

    // ---- Warranties ----
    @GetMapping("/warranties")
    public ResponseEntity<List<WarrantyResponse>> listWarranties(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String assetId
    ) {
        return ResponseEntity.ok(lifecycleService.listWarranties(securityUtils.currentUserId(), status, assetId));
    }

    @PostMapping("/warranties")
    public ResponseEntity<WarrantyResponse> createWarranty(@Valid @RequestBody WarrantyRequest req, HttpServletRequest http) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(lifecycleService.createWarranty(securityUtils.currentUserId(), req, http.getRemoteAddr()));
    }

    @PutMapping("/warranties/{id}")
    public ResponseEntity<WarrantyResponse> updateWarranty(@PathVariable String id, @Valid @RequestBody WarrantyRequest req) {
        return ResponseEntity.ok(lifecycleService.updateWarranty(securityUtils.currentUserId(), id, req));
    }

    @DeleteMapping("/warranties/{id}")
    public ResponseEntity<Void> deleteWarranty(@PathVariable String id) {
        lifecycleService.deleteWarranty(securityUtils.currentUserId(), id);
        return ResponseEntity.noContent().build();
    }

    // ---- Insurance ----
    @GetMapping("/insurance")
    public ResponseEntity<List<InsuranceResponse>> listInsurance(@RequestParam(required = false) String assetId) {
        return ResponseEntity.ok(lifecycleService.listInsurance(securityUtils.currentUserId(), assetId));
    }

    @PostMapping("/insurance")
    public ResponseEntity<InsuranceResponse> createInsurance(@Valid @RequestBody InsuranceRequest req, HttpServletRequest http) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(lifecycleService.createInsurance(securityUtils.currentUserId(), req, http.getRemoteAddr()));
    }

    @PutMapping("/insurance/{id}")
    public ResponseEntity<InsuranceResponse> updateInsurance(@PathVariable String id, @Valid @RequestBody InsuranceRequest req) {
        return ResponseEntity.ok(lifecycleService.updateInsurance(securityUtils.currentUserId(), id, req));
    }

    @PostMapping("/insurance/{id}/premiums")
    public ResponseEntity<InsuranceResponse> addPremium(@PathVariable String id, @Valid @RequestBody PremiumPaymentRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(lifecycleService.addPremiumPayment(securityUtils.currentUserId(), id, req));
    }

    @PostMapping("/insurance/{id}/claims")
    public ResponseEntity<InsuranceResponse> addClaim(@PathVariable String id, @Valid @RequestBody InsuranceClaimRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(lifecycleService.addInsuranceClaim(securityUtils.currentUserId(), id, req));
    }

    @DeleteMapping("/insurance/{id}")
    public ResponseEntity<Void> deleteInsurance(@PathVariable String id) {
        lifecycleService.deleteInsurance(securityUtils.currentUserId(), id);
        return ResponseEntity.noContent().build();
    }

    // ---- Maintenance ----
    @GetMapping("/maintenance")
    public ResponseEntity<List<MaintenanceResponse>> listMaintenance(@RequestParam(required = false) String assetId) {
        return ResponseEntity.ok(lifecycleService.listMaintenance(securityUtils.currentUserId(), assetId));
    }

    @PostMapping("/maintenance")
    public ResponseEntity<MaintenanceResponse> createMaintenance(@Valid @RequestBody MaintenanceRequest req, HttpServletRequest http) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(lifecycleService.createMaintenance(securityUtils.currentUserId(), req, http.getRemoteAddr()));
    }

    @PutMapping("/maintenance/{id}")
    public ResponseEntity<MaintenanceResponse> updateMaintenance(@PathVariable String id, @Valid @RequestBody MaintenanceRequest req) {
        return ResponseEntity.ok(lifecycleService.updateMaintenance(securityUtils.currentUserId(), id, req));
    }

    @DeleteMapping("/maintenance/{id}")
    public ResponseEntity<Void> deleteMaintenance(@PathVariable String id) {
        lifecycleService.deleteMaintenance(securityUtils.currentUserId(), id);
        return ResponseEntity.noContent().build();
    }

    // ---- Reminders & Notifications ----
    @GetMapping("/reminders")
    public ResponseEntity<List<ReminderResponse>> listReminders(@RequestParam(required = false) ReminderStatus status) {
        return ResponseEntity.ok(lifecycleService.listReminders(securityUtils.currentUserId(), status));
    }

    @PostMapping("/reminders")
    public ResponseEntity<ReminderResponse> createReminder(@Valid @RequestBody ReminderRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(lifecycleService.createReminder(securityUtils.currentUserId(), req));
    }

    @PostMapping("/reminders/{id}/snooze")
    public ResponseEntity<ReminderResponse> snoozeReminder(@PathVariable String id, @Valid @RequestBody SnoozeRequest req) {
        return ResponseEntity.ok(lifecycleService.snoozeReminder(securityUtils.currentUserId(), id, req.snoozeUntil()));
    }

    @PostMapping("/reminders/{id}/complete")
    public ResponseEntity<ReminderResponse> completeReminder(@PathVariable String id) {
        return ResponseEntity.ok(lifecycleService.completeReminder(securityUtils.currentUserId(), id));
    }

    @DeleteMapping("/reminders/{id}")
    public ResponseEntity<Void> deleteReminder(@PathVariable String id) {
        lifecycleService.deleteReminder(securityUtils.currentUserId(), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/notifications")
    public ResponseEntity<List<NotificationResponse>> listNotifications() {
        return ResponseEntity.ok(lifecycleService.syncAndListNotifications(securityUtils.currentUserId()));
    }

    @PostMapping("/notifications/{id}/read")
    public ResponseEntity<Void> markNotificationRead(@PathVariable String id) {
        lifecycleService.markNotificationRead(securityUtils.currentUserId(), id);
        return ResponseEntity.noContent().build();
    }
}
