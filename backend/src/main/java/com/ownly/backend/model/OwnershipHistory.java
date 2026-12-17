package com.ownly.backend.model;

import com.ownly.backend.model.enums.DomainEnums.OwnershipEventType;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Document(collection = "ownership_history")
@CompoundIndex(name = "idx_ownership_user_asset_date", def = "{'userId': 1, 'assetId': 1, 'eventDate': -1}")
public class OwnershipHistory {

    @Id
    private String id;

    @Indexed
    private String userId;

    @Indexed
    private String assetId;

    private OwnershipEventType eventType;
    private LocalDate eventDate;
    private String counterparty;
    private BigDecimal amount;
    private String notes;
    private Instant createdAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getAssetId() { return assetId; }
    public void setAssetId(String assetId) { this.assetId = assetId; }

    public OwnershipEventType getEventType() { return eventType; }
    public void setEventType(OwnershipEventType eventType) { this.eventType = eventType; }

    public LocalDate getEventDate() { return eventDate; }
    public void setEventDate(LocalDate eventDate) { this.eventDate = eventDate; }

    public String getCounterparty() { return counterparty; }
    public void setCounterparty(String counterparty) { this.counterparty = counterparty; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
