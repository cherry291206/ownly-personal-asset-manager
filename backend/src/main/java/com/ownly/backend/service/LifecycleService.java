package com.ownly.backend.service;

import com.ownly.backend.dto.DomainDtos.*;
import com.ownly.backend.exception.ApiException;
import com.ownly.backend.model.*;
import com.ownly.backend.model.enums.DomainEnums.ReminderStatus;
import com.ownly.backend.model.enums.DomainEnums.ReminderType;
import com.ownly.backend.repository.*;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class LifecycleService {

    private final AssetRepository assetRepository;
    private final WarrantyRepository warrantyRepository;
    private final InsurancePolicyRepository insurancePolicyRepository;
    private final MaintenanceRecordRepository maintenanceRecordRepository;
    private final ReminderRepository reminderRepository;
    private final AppNotificationRepository notificationRepository;
    private final AuditLogService auditLogService;

    public LifecycleService(
            AssetRepository assetRepository,
            WarrantyRepository warrantyRepository,
            InsurancePolicyRepository insurancePolicyRepository,
            MaintenanceRecordRepository maintenanceRecordRepository,
            ReminderRepository reminderRepository,
            AppNotificationRepository notificationRepository,
            AuditLogService auditLogService
    ) {
        this.assetRepository = assetRepository;
        this.warrantyRepository = warrantyRepository;
        this.insurancePolicyRepository = insurancePolicyRepository;
        this.maintenanceRecordRepository = maintenanceRecordRepository;
        this.reminderRepository = reminderRepository;
        this.notificationRepository = notificationRepository;
        this.auditLogService = auditLogService;
    }

    // ---- Warranties ----
    public List<WarrantyResponse> listWarranties(String userId, String statusFilter, String assetId) {
        Map<String, String> assetNames = assetNameMap(userId);
        List<Warranty> list = (assetId != null && !assetId.isBlank())
                ? warrantyRepository.findAllByUserIdAndAssetIdOrderByExpirationDateAsc(userId, assetId)
                : warrantyRepository.findAllByUserIdOrderByExpirationDateAsc(userId);

        return list.stream()
                .map(w -> toWarrantyResponse(w, assetNames.getOrDefault(w.getAssetId(), "")))
                .filter(w -> statusFilter == null || statusFilter.isBlank() || "ALL".equalsIgnoreCase(statusFilter)
                        || w.status().equalsIgnoreCase(statusFilter))
                .toList();
    }

    public WarrantyResponse createWarranty(String userId, WarrantyRequest req, String ip) {
        Asset asset = requireOwnedAsset(userId, req.assetId());
        Warranty w = new Warranty();
        w.setUserId(userId);
        applyWarranty(w, req);
        w = warrantyRepository.save(w);

        createAutoReminderIfAbsent(userId, "Warranty expiring: " + asset.getName(),
                "Provider: " + w.getProvider(), ReminderType.WARRANTY_EXPIRY, w.getId(), "WARRANTY", w.getExpirationDate());

        auditLogService.record(userId, "WARRANTY_CREATED", "WARRANTY", w.getId(),
                "Added warranty for asset: " + asset.getName(), ip);
        return toWarrantyResponse(w, asset.getName());
    }

    public WarrantyResponse updateWarranty(String userId, String id, WarrantyRequest req) {
        Asset asset = requireOwnedAsset(userId, req.assetId());
        Warranty w = warrantyRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> ApiException.notFound("Warranty not found"));
        applyWarranty(w, req);
        w.setUpdatedAt(Instant.now());
        w = warrantyRepository.save(w);
        return toWarrantyResponse(w, asset.getName());
    }

    public void deleteWarranty(String userId, String id) {
        Warranty w = warrantyRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> ApiException.notFound("Warranty not found"));
        warrantyRepository.delete(w);
    }

    // ---- Insurance ----
    public List<InsuranceResponse> listInsurance(String userId, String assetId) {
        Map<String, String> assetNames = assetNameMap(userId);
        List<InsurancePolicy> list = (assetId != null && !assetId.isBlank())
                ? insurancePolicyRepository.findAllByUserIdAndAssetIdOrderByExpiryDateAsc(userId, assetId)
                : insurancePolicyRepository.findAllByUserIdOrderByExpiryDateAsc(userId);

        return list.stream()
                .map(p -> toInsuranceResponse(p, assetNames.getOrDefault(p.getAssetId(), "")))
                .toList();
    }

    public InsuranceResponse createInsurance(String userId, InsuranceRequest req, String ip) {
        Asset asset = requireOwnedAsset(userId, req.assetId());
        InsurancePolicy p = new InsurancePolicy();
        p.setUserId(userId);
        applyInsurance(p, req);
        if (req.premium() != null) {
            InsurancePolicy.PremiumEntry initial = new InsurancePolicy.PremiumEntry();
            initial.setId(UUID.randomUUID().toString());
            initial.setAmount(req.premium());
            initial.setPaidDate(req.startDate() != null ? req.startDate() : LocalDate.now());
            initial.setReference("Initial Policy Premium");
            p.getPremiumHistory().add(initial);
        }
        p = insurancePolicyRepository.save(p);

        createAutoReminderIfAbsent(userId, "Insurance renewal: " + asset.getName(),
                p.getProvider() + " (" + p.getPolicyNumber() + ")", ReminderType.INSURANCE_EXPIRY,
                p.getId(), "INSURANCE", p.getExpiryDate());

        auditLogService.record(userId, "INSURANCE_CREATED", "INSURANCE", p.getId(),
                "Added insurance policy for asset: " + asset.getName(), ip);
        return toInsuranceResponse(p, asset.getName());
    }

    public InsuranceResponse updateInsurance(String userId, String id, InsuranceRequest req) {
        Asset asset = requireOwnedAsset(userId, req.assetId());
        InsurancePolicy p = insurancePolicyRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> ApiException.notFound("Insurance policy not found"));
        applyInsurance(p, req);
        p.setUpdatedAt(Instant.now());
        p = insurancePolicyRepository.save(p);
        return toInsuranceResponse(p, asset.getName());
    }

    public InsuranceResponse addPremiumPayment(String userId, String policyId, PremiumPaymentRequest req) {
        InsurancePolicy p = insurancePolicyRepository.findByIdAndUserId(policyId, userId)
                .orElseThrow(() -> ApiException.notFound("Insurance policy not found"));
        InsurancePolicy.PremiumEntry entry = new InsurancePolicy.PremiumEntry();
        entry.setId(UUID.randomUUID().toString());
        entry.setAmount(req.amount());
        entry.setPaidDate(req.paidDate());
        entry.setReference(req.reference());
        entry.setNotes(req.notes());
        p.getPremiumHistory().add(entry);
        p.setUpdatedAt(Instant.now());
        p = insurancePolicyRepository.save(p);
        return toInsuranceResponse(p, assetNameMap(userId).getOrDefault(p.getAssetId(), ""));
    }

    public InsuranceResponse addInsuranceClaim(String userId, String policyId, InsuranceClaimRequest req) {
        InsurancePolicy p = insurancePolicyRepository.findByIdAndUserId(policyId, userId)
                .orElseThrow(() -> ApiException.notFound("Insurance policy not found"));
        InsurancePolicy.ClaimEntry claim = new InsurancePolicy.ClaimEntry();
        claim.setId(UUID.randomUUID().toString());
        claim.setClaimNumber(req.claimNumber());
        claim.setClaimDate(req.claimDate());
        claim.setClaimAmount(req.claimAmount());
        claim.setStatus(req.status());
        claim.setDescription(req.description());
        claim.setUpdatedAt(Instant.now());
        p.getClaims().add(claim);
        p.setUpdatedAt(Instant.now());
        p = insurancePolicyRepository.save(p);
        return toInsuranceResponse(p, assetNameMap(userId).getOrDefault(p.getAssetId(), ""));
    }

    public void deleteInsurance(String userId, String id) {
        InsurancePolicy p = insurancePolicyRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> ApiException.notFound("Insurance policy not found"));
        insurancePolicyRepository.delete(p);
    }

    // ---- Maintenance ----
    public List<MaintenanceResponse> listMaintenance(String userId, String assetId) {
        Map<String, String> assetNames = assetNameMap(userId);
        List<MaintenanceRecord> list = (assetId != null && !assetId.isBlank())
                ? maintenanceRecordRepository.findAllByUserIdAndAssetIdOrderByServiceDateDesc(userId, assetId)
                : maintenanceRecordRepository.findAllByUserIdOrderByServiceDateDesc(userId);
        return list.stream()
                .map(m -> toMaintenanceResponse(m, assetNames.getOrDefault(m.getAssetId(), "")))
                .toList();
    }

    public MaintenanceResponse createMaintenance(String userId, MaintenanceRequest req, String ip) {
        Asset asset = requireOwnedAsset(userId, req.assetId());
        MaintenanceRecord m = new MaintenanceRecord();
        m.setUserId(userId);
        applyMaintenance(m, req);
        m = maintenanceRecordRepository.save(m);

        if (m.getNextMaintenanceDate() != null) {
            Integer days = m.getRecurrenceMonths() != null ? m.getRecurrenceMonths() * 30 : null;
            createAutoReminderIfAbsent(userId, "Maintenance due: " + asset.getName(),
                    m.getServiceType(), ReminderType.MAINTENANCE_DATE, m.getId(), "MAINTENANCE",
                    m.getNextMaintenanceDate(), days);
        }

        auditLogService.record(userId, "MAINTENANCE_CREATED", "MAINTENANCE", m.getId(),
                "Added maintenance record for asset: " + asset.getName(), ip);
        return toMaintenanceResponse(m, asset.getName());
    }

    public MaintenanceResponse updateMaintenance(String userId, String id, MaintenanceRequest req) {
        Asset asset = requireOwnedAsset(userId, req.assetId());
        MaintenanceRecord m = maintenanceRecordRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> ApiException.notFound("Maintenance record not found"));
        applyMaintenance(m, req);
        m.setUpdatedAt(Instant.now());
        m = maintenanceRecordRepository.save(m);
        return toMaintenanceResponse(m, asset.getName());
    }

    public void deleteMaintenance(String userId, String id) {
        MaintenanceRecord m = maintenanceRecordRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> ApiException.notFound("Maintenance record not found"));
        maintenanceRecordRepository.delete(m);
    }

    // ---- Reminders & Notifications ----
    public List<ReminderResponse> listReminders(String userId, ReminderStatus status) {
        List<Reminder> list = status == null
                ? reminderRepository.findAllByUserIdOrderByDueDateAsc(userId)
                : reminderRepository.findAllByUserIdAndStatusOrderByDueDateAsc(userId, status);
        return list.stream().map(LifecycleService::toReminderResponse).toList();
    }

    public ReminderResponse createReminder(String userId, ReminderRequest req) {
        Reminder r = new Reminder();
        r.setUserId(userId);
        r.setTitle(req.title().trim());
        r.setDescription(req.description());
        r.setReminderType(req.reminderType());
        r.setRelatedEntityId(req.relatedEntityId());
        r.setRelatedEntityType(req.relatedEntityType());
        r.setDueDate(req.dueDate());
        r.setRecurrenceDays(req.recurrenceDays());
        r.setStatus(ReminderStatus.PENDING);
        return toReminderResponse(reminderRepository.save(r));
    }

    public ReminderResponse snoozeReminder(String userId, String id, LocalDate snoozeUntil) {
        Reminder r = reminderRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> ApiException.notFound("Reminder not found"));
        r.setStatus(ReminderStatus.SNOOZED);
        r.setSnoozedUntil(snoozeUntil);
        r.setDueDate(snoozeUntil);
        r.setUpdatedAt(Instant.now());
        return toReminderResponse(reminderRepository.save(r));
    }

    public ReminderResponse completeReminder(String userId, String id) {
        Reminder r = reminderRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> ApiException.notFound("Reminder not found"));
        if (r.getRecurrenceDays() != null && r.getRecurrenceDays() > 0) {
            r.setDueDate(r.getDueDate().plusDays(r.getRecurrenceDays()));
            r.setStatus(ReminderStatus.PENDING);
            r.setSnoozedUntil(null);
        } else {
            r.setStatus(ReminderStatus.COMPLETED);
            r.setCompletedAt(Instant.now());
        }
        r.setUpdatedAt(Instant.now());
        return toReminderResponse(reminderRepository.save(r));
    }

    public void deleteReminder(String userId, String id) {
        Reminder r = reminderRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> ApiException.notFound("Reminder not found"));
        reminderRepository.delete(r);
    }

    public List<NotificationResponse> syncAndListNotifications(String userId) {
        LocalDate horizon = LocalDate.now().plusDays(14);
        List<Reminder> dueReminders = reminderRepository.findAllByUserIdOrderByDueDateAsc(userId).stream()
                .filter(r -> r.getStatus() != ReminderStatus.COMPLETED)
                .filter(r -> !r.getDueDate().isAfter(horizon))
                .toList();

        List<AppNotification> existing = notificationRepository.findAllByUserIdOrderByCreatedAtDesc(userId);
        var existingReminderIds = existing.stream()
                .map(AppNotification::getReminderId)
                .filter(id -> id != null)
                .collect(Collectors.toSet());

        for (Reminder r : dueReminders) {
            if (!existingReminderIds.contains(r.getId())) {
                AppNotification n = new AppNotification();
                n.setUserId(userId);
                n.setReminderId(r.getId());
                n.setTitle(r.getTitle());
                n.setMessage("Due on " + r.getDueDate() + (r.getDescription() != null ? " — " + r.getDescription() : ""));
                n.setChannel("BACKEND_SYNC");
                notificationRepository.save(n);
            }
        }
        return notificationRepository.findAllByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(n -> new NotificationResponse(n.getId(), n.getReminderId(), n.getTitle(), n.getMessage(),
                        n.getChannel(), n.isRead(), n.getTriggeredAt()))
                .toList();
    }

    public void markNotificationRead(String userId, String notificationId) {
        AppNotification n = notificationRepository.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> ApiException.notFound("Notification not found"));
        n.setRead(true);
        notificationRepository.save(n);
    }

    private void createAutoReminderIfAbsent(
            String userId, String title, String description, ReminderType type,
            String entityId, String entityType, LocalDate dueDate
    ) {
        createAutoReminderIfAbsent(userId, title, description, type, entityId, entityType, dueDate, null);
    }

    private void createAutoReminderIfAbsent(
            String userId, String title, String description, ReminderType type,
            String entityId, String entityType, LocalDate dueDate, Integer recurrenceDays
    ) {
        if (dueDate == null) return;
        Reminder r = new Reminder();
        r.setUserId(userId);
        r.setTitle(title);
        r.setDescription(description);
        r.setReminderType(type);
        r.setRelatedEntityId(entityId);
        r.setRelatedEntityType(entityType);
        r.setDueDate(dueDate);
        r.setRecurrenceDays(recurrenceDays);
        r.setStatus(ReminderStatus.PENDING);
        reminderRepository.save(r);
    }

    private Asset requireOwnedAsset(String userId, String assetId) {
        return assetRepository.findByIdAndUserId(assetId, userId)
                .orElseThrow(() -> ApiException.notFound("Asset not found"));
    }

    private Map<String, String> assetNameMap(String userId) {
        return assetRepository.findAllByUserIdOrderByCreatedAtDesc(userId).stream()
                .collect(Collectors.toMap(Asset::getId, Asset::getName, (a, b) -> a));
    }

    private void applyWarranty(Warranty w, WarrantyRequest req) {
        w.setAssetId(req.assetId());
        w.setProvider(req.provider().trim());
        w.setWarrantyNumber(req.warrantyNumber());
        w.setStartDate(req.startDate());
        w.setExpirationDate(req.expirationDate());
        w.setCoverageDetails(req.coverageDetails());
        w.setDocumentId(req.documentId());
        w.setNotes(req.notes());
    }

    private void applyInsurance(InsurancePolicy p, InsuranceRequest req) {
        p.setAssetId(req.assetId());
        p.setProvider(req.provider().trim());
        p.setPolicyNumber(req.policyNumber().trim());
        p.setPolicyType(req.policyType().trim());
        p.setCoverageAmount(req.coverageAmount());
        p.setPremium(req.premium());
        p.setStartDate(req.startDate());
        p.setExpiryDate(req.expiryDate());
        p.setRenewalDate(req.renewalDate());
        p.setDocumentId(req.documentId());
        p.setNotes(req.notes());
    }

    private void applyMaintenance(MaintenanceRecord m, MaintenanceRequest req) {
        m.setAssetId(req.assetId());
        m.setServiceType(req.serviceType().trim());
        m.setServiceProvider(req.serviceProvider());
        m.setServiceDate(req.serviceDate());
        m.setDescription(req.description());
        m.setAmountPaid(req.amountPaid() != null ? req.amountPaid() : BigDecimal.ZERO);
        LocalDate next = req.nextMaintenanceDate();
        if (next == null && req.recurrenceMonths() != null && req.recurrenceMonths() > 0 && req.serviceDate() != null) {
            next = req.serviceDate().plusMonths(req.recurrenceMonths());
        }
        m.setNextMaintenanceDate(next);
        m.setRecurrenceMonths(req.recurrenceMonths());
        m.setInvoiceDocumentId(req.invoiceDocumentId());
        m.setNotes(req.notes());
    }

    public static WarrantyResponse toWarrantyResponse(Warranty w, String assetName) {
        LocalDate today = LocalDate.now();
        String status;
        if (w.getExpirationDate().isBefore(today)) {
            status = "EXPIRED";
        } else if (!w.getExpirationDate().isAfter(today.plusDays(30))) {
            status = "EXPIRING";
        } else {
            status = "ACTIVE";
        }
        return new WarrantyResponse(
                w.getId(), w.getAssetId(), assetName, w.getProvider(), w.getWarrantyNumber(),
                w.getStartDate(), w.getExpirationDate(), w.getCoverageDetails(),
                w.getDocumentId(), w.getNotes(), status, w.getCreatedAt()
        );
    }

    public static InsuranceResponse toInsuranceResponse(InsurancePolicy p, String assetName) {
        LocalDate today = LocalDate.now();
        String status;
        if (p.getExpiryDate().isBefore(today)) {
            status = "EXPIRED";
        } else if (!p.getExpiryDate().isAfter(today.plusDays(30))) {
            status = "EXPIRING";
        } else {
            status = "ACTIVE";
        }
        return new InsuranceResponse(
                p.getId(), p.getAssetId(), assetName, p.getProvider(), p.getPolicyNumber(),
                p.getPolicyType(), p.getCoverageAmount(), p.getPremium(), p.getStartDate(),
                p.getExpiryDate(), p.getRenewalDate(), p.getDocumentId(), p.getNotes(),
                status, p.getPremiumHistory(), p.getClaims(), p.getCreatedAt()
        );
    }

    public static MaintenanceResponse toMaintenanceResponse(MaintenanceRecord m, String assetName) {
        return new MaintenanceResponse(
                m.getId(), m.getAssetId(), assetName, m.getServiceType(), m.getServiceProvider(),
                m.getServiceDate(), m.getDescription(), m.getAmountPaid(), m.getNextMaintenanceDate(),
                m.getRecurrenceMonths(), m.getInvoiceDocumentId(), m.getNotes(), m.getCreatedAt()
        );
    }

    public static ReminderResponse toReminderResponse(Reminder r) {
        return new ReminderResponse(
                r.getId(), r.getTitle(), r.getDescription(), r.getReminderType(),
                r.getRelatedEntityId(), r.getRelatedEntityType(), r.getDueDate(),
                r.getRecurrenceDays(), r.getStatus(), r.getSnoozedUntil(),
                r.getCompletedAt(), r.getCreatedAt()
        );
    }
}
