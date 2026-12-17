package com.ownly.backend.model;

import com.ownly.backend.model.enums.DomainEnums.ClaimStatus;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "insurance_policies")
@CompoundIndex(name = "idx_insurance_user_expiry", def = "{'userId': 1, 'expiryDate': 1}")
public class InsurancePolicy {

    @Id
    private String id;

    @Indexed
    private String userId;

    @Indexed
    private String assetId;

    private String provider;
    private String policyNumber;
    private String policyType;
    private BigDecimal coverageAmount;
    private BigDecimal premium;
    private LocalDate startDate;

    @Indexed
    private LocalDate expiryDate;

    private LocalDate renewalDate;
    private String documentId;
    private String notes;
    private List<PremiumEntry> premiumHistory = new ArrayList<>();
    private List<ClaimEntry> claims = new ArrayList<>();
    private Instant createdAt = Instant.now();
    private Instant updatedAt = Instant.now();

    public static class PremiumEntry {
        private String id;
        private BigDecimal amount;
        private LocalDate paidDate;
        private String reference;
        private String notes;

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public BigDecimal getAmount() { return amount; }
        public void setAmount(BigDecimal amount) { this.amount = amount; }
        public LocalDate getPaidDate() { return paidDate; }
        public void setPaidDate(LocalDate paidDate) { this.paidDate = paidDate; }
        public String getReference() { return reference; }
        public void setReference(String reference) { this.reference = reference; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
    }

    public static class ClaimEntry {
        private String id;
        private String claimNumber;
        private LocalDate claimDate;
        private BigDecimal claimAmount;
        private ClaimStatus status = ClaimStatus.SUBMITTED;
        private String description;
        private Instant updatedAt = Instant.now();

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getClaimNumber() { return claimNumber; }
        public void setClaimNumber(String claimNumber) { this.claimNumber = claimNumber; }
        public LocalDate getClaimDate() { return claimDate; }
        public void setClaimDate(LocalDate claimDate) { this.claimDate = claimDate; }
        public BigDecimal getClaimAmount() { return claimAmount; }
        public void setClaimAmount(BigDecimal claimAmount) { this.claimAmount = claimAmount; }
        public ClaimStatus getStatus() { return status; }
        public void setStatus(ClaimStatus status) { this.status = status; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public Instant getUpdatedAt() { return updatedAt; }
        public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getAssetId() { return assetId; }
    public void setAssetId(String assetId) { this.assetId = assetId; }

    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }

    public String getPolicyNumber() { return policyNumber; }
    public void setPolicyNumber(String policyNumber) { this.policyNumber = policyNumber; }

    public String getPolicyType() { return policyType; }
    public void setPolicyType(String policyType) { this.policyType = policyType; }

    public BigDecimal getCoverageAmount() { return coverageAmount; }
    public void setCoverageAmount(BigDecimal coverageAmount) { this.coverageAmount = coverageAmount; }

    public BigDecimal getPremium() { return premium; }
    public void setPremium(BigDecimal premium) { this.premium = premium; }

    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public LocalDate getExpiryDate() { return expiryDate; }
    public void setExpiryDate(LocalDate expiryDate) { this.expiryDate = expiryDate; }

    public LocalDate getRenewalDate() { return renewalDate; }
    public void setRenewalDate(LocalDate renewalDate) { this.renewalDate = renewalDate; }

    public String getDocumentId() { return documentId; }
    public void setDocumentId(String documentId) { this.documentId = documentId; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public List<PremiumEntry> getPremiumHistory() { return premiumHistory; }
    public void setPremiumHistory(List<PremiumEntry> premiumHistory) { this.premiumHistory = premiumHistory; }

    public List<ClaimEntry> getClaims() { return claims; }
    public void setClaims(List<ClaimEntry> claims) { this.claims = claims; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
