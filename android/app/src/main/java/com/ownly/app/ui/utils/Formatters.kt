package com.ownly.app.ui.utils

import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

object Formatters {
    fun currency(amount: Double, currencyCode: String = "INR"): String {
        val locale = if (currencyCode.equals("INR", ignoreCase = true)) {
            Locale.forLanguageTag("en-IN")
        } else {
            Locale.US
        }
        val fmt = NumberFormat.getCurrencyInstance(locale)
        runCatching { fmt.currency = Currency.getInstance(currencyCode.uppercase()) }
        fmt.maximumFractionDigits = 0
        return fmt.format(amount)
    }

    fun formatEnum(raw: String): String =
        raw.lowercase().split("_").joinToString(" ") { word ->
            word.replaceFirstChar { it.uppercaseChar() }
        }

    fun formatFileSize(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        return String.format(Locale.US, "%.2f MB", mb)
    }

    val ASSET_CATEGORIES = listOf(
        "RESIDENTIAL_PROPERTY", "COMMERCIAL_PROPERTY", "LAND",
        "CARS", "MOTORCYCLES", "SCOOTERS",
        "ELECTRONICS", "MOBILE_PHONES", "LAPTOPS", "HOME_APPLIANCES",
        "FURNITURE", "GOLD_AND_JEWELLERY", "WATCHES", "COLLECTIBLES",
        "OTHER_PERSONAL_BELONGINGS"
    )

    val ASSET_DOCUMENT_CATEGORIES = listOf(
        "PROPERTY_SALE_DEED", "PROPERTY_REGISTRATION_CERTIFICATE", "LAND_OWNERSHIP_RECORD",
        "PURCHASE_INVOICE", "VEHICLE_REGISTRATION_CERTIFICATE", "VEHICLE_INSURANCE_DOCUMENT",
        "POLLUTION_CERTIFICATE", "ELECTRONICS_PURCHASE_BILL", "WARRANTY_CERTIFICATE",
        "JEWELLERY_PURCHASE_RECEIPT", "VALUATION_CERTIFICATE", "REPAIR_INVOICE",
        "SERVICE_RECORD", "PRODUCT_MANUAL", "OTHER"
    )

    val PERSONAL_DOCUMENT_CATEGORIES = listOf(
        "AADHAAR_CARD", "PAN_CARD", "DRIVING_LICENCE", "PASSPORT", "VOTER_ID",
        "BIRTH_CERTIFICATE", "EDUCATIONAL_CERTIFICATES", "CASTE_CERTIFICATE",
        "INCOME_CERTIFICATE", "RESIDENCE_CERTIFICATE", "RATION_CARD",
        "BANK_RELATED_DOCUMENTS", "INSURANCE_DOCUMENTS", "OTHER_PERSONAL_DOCUMENTS"
    )

    val REMINDER_TYPES = listOf(
        "WARRANTY_EXPIRY", "INSURANCE_EXPIRY", "DOCUMENT_EXPIRY",
        "VEHICLE_DOCUMENT_RENEWAL", "MAINTENANCE_DATE",
        "PROPERTY_TAX_DATE", "LOAN_PAYMENT_DATE", "CUSTOM"
    )
}
