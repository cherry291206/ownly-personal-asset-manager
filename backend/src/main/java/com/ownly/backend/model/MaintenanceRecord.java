package com.ownly.backend.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Document(collection = "maintenance_records")
@CompoundIndex(name = "idx_maint_user_asset_date", def = "{'userId': 1, 'assetId': 1, 'serviceDate': -1}")
public class MaintenanceRecord {

    @Id
    private String id;

    @Indexed
    private String userId;

    @Indexed
    private String assetId;

    private String serviceType;
    private String serviceProvider;
    private LocalDate serviceDate;
    private String description;
    private BigDecimal amountPaid;
    private LocalDate nextMaintenanceDate;
    private Integer recurrenceMonths;
    private String invoiceDocumentId;
    private String notes;
    private Instant createdAt = Instant.now();
    private Instant updatedAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getAssetId() { return assetId; }
    public void setAssetId(String assetId) { this.assetId = assetId; }

    public String getServiceType() { return serviceType; }
    public void setServiceType(String serviceType) { this.serviceType = serviceType; }

    public String getServiceProvider() { return serviceProvider; }
    public void setServiceProvider(String serviceProvider) { this.serviceProvider = serviceProvider; }

    public LocalDate getServiceDate() { return serviceDate; }
    public void setServiceDate(LocalDate serviceDate) { this.serviceDate = serviceDate; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public BigDecimal getAmountPaid() { return amountPaid; }
    public void setAmountPaid(BigDecimal amountPaid) { this.amountPaid = amountPaid; }

    public LocalDate getNextMaintenanceDate() { return nextMaintenanceDate; }
    public void setNextMaintenanceDate(LocalDate nextMaintenanceDate) { this.nextMaintenanceDate = nextMaintenanceDate; }

    public Integer getRecurrenceMonths() { return recurrenceMonths; }
    public void setRecurrenceMonths(Integer recurrenceMonths) { this.recurrenceMonths = recurrenceMonths; }

    public String getInvoiceDocumentId() { return invoiceDocumentId; }
    public void setInvoiceDocumentId(String invoiceDocumentId) { this.invoiceDocumentId = invoiceDocumentId; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
