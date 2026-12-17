package com.ownly.backend.model;

import com.ownly.backend.model.enums.DomainEnums.ValuationSourceType;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Document(collection = "valuation_history")
@CompoundIndex(name = "idx_valuation_user_asset_date", def = "{'userId': 1, 'assetId': 1, 'valuationDate': -1}")
public class ValuationHistory {

    @Id
    private String id;

    @Indexed
    private String userId;

    @Indexed
    private String assetId;

    private BigDecimal amount;
    private LocalDate valuationDate;
    private ValuationSourceType sourceType = ValuationSourceType.USER_ESTIMATE;
    private String sourceLabel;
    private String notes;
    private Instant createdAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getAssetId() { return assetId; }
    public void setAssetId(String assetId) { this.assetId = assetId; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public LocalDate getValuationDate() { return valuationDate; }
    public void setValuationDate(LocalDate valuationDate) { this.valuationDate = valuationDate; }

    public ValuationSourceType getSourceType() { return sourceType; }
    public void setSourceType(ValuationSourceType sourceType) { this.sourceType = sourceType; }

    public String getSourceLabel() { return sourceLabel; }
    public void setSourceLabel(String sourceLabel) { this.sourceLabel = sourceLabel; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
