package com.ownly.backend.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "user_profiles")
public class UserProfile {

    @Id
    private String id;

    @Indexed(unique = true)
    private String userId;

    private String currency = "INR";
    private String preferredTheme = "SYSTEM";
    private int notificationLeadDays = 14;
    private boolean biometricLockEnabled = false;
    private String addressSummary;
    private String emergencyContactName;
    private Instant updatedAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public String getPreferredTheme() { return preferredTheme; }
    public void setPreferredTheme(String preferredTheme) { this.preferredTheme = preferredTheme; }

    public int getNotificationLeadDays() { return notificationLeadDays; }
    public void setNotificationLeadDays(int notificationLeadDays) { this.notificationLeadDays = notificationLeadDays; }

    public boolean isBiometricLockEnabled() { return biometricLockEnabled; }
    public void setBiometricLockEnabled(boolean biometricLockEnabled) { this.biometricLockEnabled = biometricLockEnabled; }

    public String getAddressSummary() { return addressSummary; }
    public void setAddressSummary(String addressSummary) { this.addressSummary = addressSummary; }

    public String getEmergencyContactName() { return emergencyContactName; }
    public void setEmergencyContactName(String emergencyContactName) { this.emergencyContactName = emergencyContactName; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
