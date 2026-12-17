package com.ownly.backend.model.enums;

public enum DomainEnums {
    ;
    public enum OwnershipEventType {
        PURCHASE, GIFT, SALE, TRANSFER, INHERITANCE, DISPOSAL
    }

    public enum ValuationSourceType {
        PURCHASE_BASELINE, USER_ESTIMATE, EXTERNAL_APPRAISAL
    }

    public enum ReminderType {
        WARRANTY_EXPIRY,
        INSURANCE_EXPIRY,
        DOCUMENT_EXPIRY,
        VEHICLE_DOCUMENT_RENEWAL,
        MAINTENANCE_DATE,
        PROPERTY_TAX_DATE,
        LOAN_PAYMENT_DATE,
        CUSTOM
    }

    public enum ReminderStatus {
        PENDING, SNOOZED, COMPLETED
    }

    public enum ClaimStatus {
        SUBMITTED, IN_REVIEW, APPROVED, SETTLED, REJECTED
    }
}
