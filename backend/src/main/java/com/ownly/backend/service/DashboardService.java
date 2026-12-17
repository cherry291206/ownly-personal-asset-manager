package com.ownly.backend.service;

import com.ownly.backend.dto.DomainDtos.*;
import com.ownly.backend.model.*;
import com.ownly.backend.repository.*;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class DashboardService {

    private final AssetRepository assetRepository;
    private final AssetDocumentRepository assetDocumentRepository;
    private final PersonalDocumentRepository personalDocumentRepository;
    private final WarrantyRepository warrantyRepository;
    private final InsurancePolicyRepository insurancePolicyRepository;
    private final MaintenanceRecordRepository maintenanceRecordRepository;
    private final ReminderRepository reminderRepository;

    public DashboardService(
            AssetRepository assetRepository,
            AssetDocumentRepository assetDocumentRepository,
            PersonalDocumentRepository personalDocumentRepository,
            WarrantyRepository warrantyRepository,
            InsurancePolicyRepository insurancePolicyRepository,
            MaintenanceRecordRepository maintenanceRecordRepository,
            ReminderRepository reminderRepository
    ) {
        this.assetRepository = assetRepository;
        this.assetDocumentRepository = assetDocumentRepository;
        this.personalDocumentRepository = personalDocumentRepository;
        this.warrantyRepository = warrantyRepository;
        this.insurancePolicyRepository = insurancePolicyRepository;
        this.maintenanceRecordRepository = maintenanceRecordRepository;
        this.reminderRepository = reminderRepository;
    }

    public DashboardResponse buildDashboard(String userId) {
        LocalDate today = LocalDate.now();
        LocalDate soon30 = today.plusDays(30);
        LocalDate soon60 = today.plusDays(60);

        List<Asset> assets = assetRepository.findAllByUserIdOrderByCreatedAtDesc(userId);
        List<AssetDocument> assetDocs = assetDocumentRepository.findAllByUserIdOrderByUploadDateDesc(userId);
        List<PersonalDocument> personalDocs = personalDocumentRepository.findAllByUserIdOrderByCreatedAtDesc(userId);
        List<Warranty> warranties = warrantyRepository.findAllByUserIdOrderByExpirationDateAsc(userId);
        List<InsurancePolicy> policies = insurancePolicyRepository.findAllByUserIdOrderByExpiryDateAsc(userId);
        List<MaintenanceRecord> maintRecords = maintenanceRecordRepository.findAllByUserIdOrderByServiceDateDesc(userId);

        Map<String, String> assetNames = assets.stream()
                .collect(Collectors.toMap(Asset::getId, Asset::getName, (a, b) -> a));

        BigDecimal totalPurchase = assets.stream()
                .map(Asset::getPurchaseValue).filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalCurrent = assets.stream()
                .map(Asset::getCurrentEstimatedValue).filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long activeWarranties = warranties.stream().filter(w -> !w.getExpirationDate().isBefore(today)).count();
        long expiringWarranties = warranties.stream()
                .filter(w -> !w.getExpirationDate().isBefore(today) && !w.getExpirationDate().isAfter(soon30))
                .count();
        long activePolicies = policies.stream().filter(p -> !p.getExpiryDate().isBefore(today)).count();

        List<ExpirationItem> expirations = new ArrayList<>();
        warranties.stream()
                .filter(w -> !w.getExpirationDate().isBefore(today) && !w.getExpirationDate().isAfter(soon60))
                .forEach(w -> expirations.add(new ExpirationItem(
                        w.getId(),
                        "Warranty: " + assetNames.getOrDefault(w.getAssetId(), w.getProvider()),
                        "WARRANTY",
                        w.getExpirationDate(),
                        ChronoUnit.DAYS.between(today, w.getExpirationDate())
                )));
        policies.stream()
                .filter(p -> !p.getExpiryDate().isBefore(today) && !p.getExpiryDate().isAfter(soon60))
                .forEach(p -> expirations.add(new ExpirationItem(
                        p.getId(),
                        "Insurance: " + assetNames.getOrDefault(p.getAssetId(), p.getProvider()),
                        "INSURANCE",
                        p.getExpiryDate(),
                        ChronoUnit.DAYS.between(today, p.getExpiryDate())
                )));
        assetDocs.stream()
                .filter(d -> d.getExpiryDate() != null && !d.getExpiryDate().isBefore(today) && !d.getExpiryDate().isAfter(soon60))
                .forEach(d -> expirations.add(new ExpirationItem(
                        d.getId(),
                        d.getTitle(),
                        "ASSET_DOCUMENT",
                        d.getExpiryDate(),
                        ChronoUnit.DAYS.between(today, d.getExpiryDate())
                )));
        personalDocs.stream()
                .filter(d -> d.getExpiryDate() != null && !d.getExpiryDate().isBefore(today) && !d.getExpiryDate().isAfter(soon60))
                .forEach(d -> expirations.add(new ExpirationItem(
                        d.getId(),
                        d.getTitle(),
                        "PERSONAL_DOCUMENT",
                        d.getExpiryDate(),
                        ChronoUnit.DAYS.between(today, d.getExpiryDate())
                )));
        expirations.sort(Comparator.comparing(ExpirationItem::expiryDate));

        long upcomingDocExpirationsCount = expirations.stream()
                .filter(e -> e.type().equals("ASSET_DOCUMENT") || e.type().equals("PERSONAL_DOCUMENT"))
                .count();

        List<MaintenanceResponse> upcomingMaint = maintRecords.stream()
                .filter(m -> m.getNextMaintenanceDate() != null && !m.getNextMaintenanceDate().isBefore(today)
                        && !m.getNextMaintenanceDate().isAfter(soon60))
                .sorted(Comparator.comparing(MaintenanceRecord::getNextMaintenanceDate))
                .map(m -> LifecycleService.toMaintenanceResponse(m, assetNames.getOrDefault(m.getAssetId(), "")))
                .toList();

        BigDecimal totalMaintSpend = maintRecords.stream()
                .map(MaintenanceRecord::getAmountPaid).filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<AssetResponse> recentAssets = assets.stream().limit(5).map(AssetService::toResponse).toList();
        List<AssetDocumentResponse> recentDocs = assetDocs.stream().limit(5)
                .map(d -> AssetDocumentService.toResponse(d, assetNames.getOrDefault(d.getAssetId(), ""))).toList();

        // Category distribution
        Map<String, List<Asset>> byCategory = assets.stream()
                .collect(Collectors.groupingBy(a -> a.getCategory().name()));
        List<CategoryAllocationPoint> categoryPoints = byCategory.entrySet().stream()
                .map(e -> new CategoryAllocationPoint(
                        e.getKey(),
                        e.getValue().size(),
                        e.getValue().stream().map(Asset::getPurchaseValue).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add),
                        e.getValue().stream().map(Asset::getCurrentEstimatedValue).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add)
                ))
                .sorted(Comparator.comparing(CategoryAllocationPoint::totalCurrentValue).reversed())
                .toList();

        // Monthly maintenance expenditure
        Map<YearMonth, BigDecimal> spendByMonth = new TreeMap<>();
        for (MaintenanceRecord m : maintRecords) {
            if (m.getServiceDate() != null && m.getAmountPaid() != null) {
                YearMonth ym = YearMonth.from(m.getServiceDate());
                spendByMonth.merge(ym, m.getAmountPaid(), BigDecimal::add);
            }
        }
        List<MonthlySpendPoint> spendSeries = spendByMonth.entrySet().stream()
                .map(e -> new MonthlySpendPoint(e.getKey().toString(), e.getValue()))
                .toList();

        // Acquisition history by year-month
        Map<String, List<Asset>> acqMap = new TreeMap<>();
        for (Asset a : assets) {
            LocalDate date = a.getPurchaseDate() != null
                    ? a.getPurchaseDate()
                    : a.getCreatedAt().atZone(ZoneOffset.UTC).toLocalDate();
            String period = YearMonth.from(date).toString();
            acqMap.computeIfAbsent(period, k -> new ArrayList<>()).add(a);
        }
        List<AcquisitionPoint> acqHistory = acqMap.entrySet().stream()
                .map(e -> new AcquisitionPoint(
                        e.getKey(),
                        e.getValue().size(),
                        e.getValue().stream().map(Asset::getPurchaseValue).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add)
                ))
                .toList();

        return new DashboardResponse(
                assets.size(),
                totalPurchase,
                totalCurrent,
                personalDocs.size(),
                assetDocs.size(),
                activeWarranties,
                expiringWarranties,
                activePolicies,
                upcomingDocExpirationsCount,
                upcomingMaint.size(),
                totalMaintSpend,
                recentAssets,
                recentDocs,
                expirations,
                upcomingMaint,
                categoryPoints,
                spendSeries,
                acqHistory
        );
    }

    public GlobalSearchResponse globalSearch(String userId, String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) {
            return new GlobalSearchResponse("", List.of());
        }
        List<SearchHit> hits = new ArrayList<>();

        assetRepository.findAllByUserIdOrderByCreatedAtDesc(userId).stream()
                .filter(a -> match(q, a.getName(), a.getBrand(), a.getModel(), a.getSerialNumber(), a.getRegistrationNumber()))
                .forEach(a -> hits.add(new SearchHit(a.getId(), "ASSET", a.getName(), a.getCategory().name(), null)));

        assetDocumentRepository.findAllByUserIdOrderByUploadDateDesc(userId).stream()
                .filter(d -> match(q, d.getTitle(), d.getOriginalFilename(), d.getNotes()))
                .forEach(d -> hits.add(new SearchHit(d.getId(), "ASSET_DOCUMENT", d.getTitle(), d.getCategory().name(), d.getAssetId())));

        personalDocumentRepository.findAllByUserIdOrderByCreatedAtDesc(userId).stream()
                .filter(d -> match(q, d.getTitle(), d.getNameOnDocument(), d.getIssuingAuthority()))
                .forEach(d -> hits.add(new SearchHit(d.getId(), "PERSONAL_DOCUMENT", d.getTitle(), d.getCategory().name(), null)));

        warrantyRepository.findAllByUserIdOrderByExpirationDateAsc(userId).stream()
                .filter(w -> match(q, w.getProvider(), w.getWarrantyNumber(), w.getCoverageDetails()))
                .forEach(w -> hits.add(new SearchHit(w.getId(), "WARRANTY", w.getProvider(), "Expires " + w.getExpirationDate(), w.getAssetId())));

        insurancePolicyRepository.findAllByUserIdOrderByExpiryDateAsc(userId).stream()
                .filter(p -> match(q, p.getProvider(), p.getPolicyNumber(), p.getPolicyType()))
                .forEach(p -> hits.add(new SearchHit(p.getId(), "INSURANCE", p.getProvider(), p.getPolicyType(), p.getAssetId())));

        maintenanceRecordRepository.findAllByUserIdOrderByServiceDateDesc(userId).stream()
                .filter(m -> match(q, m.getServiceType(), m.getServiceProvider(), m.getDescription()))
                .forEach(m -> hits.add(new SearchHit(m.getId(), "MAINTENANCE", m.getServiceType(), "Date " + m.getServiceDate(), m.getAssetId())));

        reminderRepository.findAllByUserIdOrderByDueDateAsc(userId).stream()
                .filter(r -> match(q, r.getTitle(), r.getDescription()))
                .forEach(r -> hits.add(new SearchHit(r.getId(), "REMINDER", r.getTitle(), "Due " + r.getDueDate(), r.getRelatedEntityId())));

        return new GlobalSearchResponse(query.trim(), hits);
    }

    private boolean match(String q, String... fields) {
        for (String f : fields) {
            if (f != null && f.toLowerCase(Locale.ROOT).contains(q)) {
                return true;
            }
        }
        return false;
    }
}
