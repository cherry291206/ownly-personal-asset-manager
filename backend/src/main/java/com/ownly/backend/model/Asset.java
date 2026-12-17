package com.ownly.backend.model;

import com.ownly.backend.model.enums.AssetCategory;
import com.ownly.backend.model.enums.AssetStatus;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "assets")
@CompoundIndexes({
    @CompoundIndex(name = "idx_assets_user_category", def = "{'userId': 1, 'category': 1}"),
    @CompoundIndex(name = "idx_assets_user_name", def = "{'userId': 1, 'name': 1}"),
    @CompoundIndex(name = "idx_assets_user_status", def = "{'userId': 1, 'status': 1}")
})
public class Asset {

    @Id
    private String id;

    @Indexed
    private String userId;

    @Indexed
    private String name;

    private AssetCategory category;
    private BigDecimal purchaseValue;
    private BigDecimal currentEstimatedValue;

    private String brand;
    private String model;
    private String description;
    private String serialNumber;
    private String registrationNumber;
    private LocalDate purchaseDate;
    private String purchaseLocation;
    private String sellerOrVendor;
    private String invoiceNumber;
    private String currentLocation;
    private String ownershipType;
    private String condition;
    private AssetStatus status = AssetStatus.ACTIVE;
    private String notes;
    private List<String> photoFileIds = new ArrayList<>();
    private Instant createdAt = Instant.now();
    private Instant updatedAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public AssetCategory getCategory() { return category; }
    public void setCategory(AssetCategory category) { this.category = category; }

    public BigDecimal getPurchaseValue() { return purchaseValue; }
    public void setPurchaseValue(BigDecimal purchaseValue) { this.purchaseValue = purchaseValue; }

    public BigDecimal getCurrentEstimatedValue() { return currentEstimatedValue; }
    public void setCurrentEstimatedValue(BigDecimal currentEstimatedValue) { this.currentEstimatedValue = currentEstimatedValue; }

    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getSerialNumber() { return serialNumber; }
    public void setSerialNumber(String serialNumber) { this.serialNumber = serialNumber; }

    public String getRegistrationNumber() { return registrationNumber; }
    public void setRegistrationNumber(String registrationNumber) { this.registrationNumber = registrationNumber; }

    public LocalDate getPurchaseDate() { return purchaseDate; }
    public void setPurchaseDate(LocalDate purchaseDate) { this.purchaseDate = purchaseDate; }

    public String getPurchaseLocation() { return purchaseLocation; }
    public void setPurchaseLocation(String purchaseLocation) { this.purchaseLocation = purchaseLocation; }

    public String getSellerOrVendor() { return sellerOrVendor; }
    public void setSellerOrVendor(String sellerOrVendor) { this.sellerOrVendor = sellerOrVendor; }

    public String getInvoiceNumber() { return invoiceNumber; }
    public void setInvoiceNumber(String invoiceNumber) { this.invoiceNumber = invoiceNumber; }

    public String getCurrentLocation() { return currentLocation; }
    public void setCurrentLocation(String currentLocation) { this.currentLocation = currentLocation; }

    public String getOwnershipType() { return ownershipType; }
    public void setOwnershipType(String ownershipType) { this.ownershipType = ownershipType; }

    public String getCondition() { return condition; }
    public void setCondition(String condition) { this.condition = condition; }

    public AssetStatus getStatus() { return status; }
    public void setStatus(AssetStatus status) { this.status = status; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public List<String> getPhotoFileIds() { return photoFileIds; }
    public void setPhotoFileIds(List<String> photoFileIds) { this.photoFileIds = photoFileIds; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
