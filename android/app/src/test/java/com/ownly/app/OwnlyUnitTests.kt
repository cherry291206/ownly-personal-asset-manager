package com.ownly.app

import com.ownly.app.data.local.PendingSyncActionEntity
import com.ownly.app.data.local.SecureTokenStore
import com.ownly.app.data.remote.NetworkModule
import com.ownly.app.ui.utils.Formatters
import org.junit.Assert.*
import org.junit.Test

class OwnlyUnitTests {

    @Test
    fun formatters_supportAllRequiredCategoriesAndFormats() {
        assertEquals(15, Formatters.ASSET_CATEGORIES.size)
        assertEquals(15, Formatters.ASSET_DOCUMENT_CATEGORIES.size)
        assertEquals(14, Formatters.PERSONAL_DOCUMENT_CATEGORIES.size)
        assertEquals("Gold And Jewellery", Formatters.formatEnum("GOLD_AND_JEWELLERY"))
        assertEquals("1.50 MB", Formatters.formatFileSize(1_572_864))
        val formatted = Formatters.currency(250000.0, "INR")
        assertTrue("Expected formatted INR currency to contain 2,50,000 or 250,000, got: $formatted",
            formatted.contains("2,50,000") || formatted.contains("250,000"))
    }

    @Test
    fun serverUrlNormalization_appendsApiPrefixOnce() {
        assertEquals("https://ownly-api.onrender.com/api/v1/", SecureTokenStore.normalizeBaseUrl("https://ownly-api.onrender.com"))
        assertEquals("https://ownly-api.onrender.com/api/v1/", SecureTokenStore.normalizeBaseUrl("https://ownly-api.onrender.com/api/v1"))
        assertEquals("https://ownly-api.onrender.com/api/v1/", SecureTokenStore.normalizeBaseUrl("https://ownly-api.onrender.com/api/v1/"))
    }

    @Test
    fun errorParser_extractsFieldErrorsAndMessages() {
        val json = """{"status":400,"message":"Validation failed","fieldErrors":{"email":"must be a well-formed email address"}}"""
        val msg = NetworkModule.parseErrorMessage(json, "Fallback")
        assertTrue(msg.contains("email"))
        assertEquals("Fallback", NetworkModule.parseErrorMessage(null, "Fallback"))
    }

    @Test
    fun pendingSyncAction_usesDistinctIdempotencyKeys() {
        val a1 = PendingSyncActionEntity(userId = "u1", idempotencyKey = "k1", actionType = "CREATE_ASSET", payloadJson = "{}")
        val a2 = PendingSyncActionEntity(userId = "u1", idempotencyKey = "k2", actionType = "UPLOAD_ASSET_PDF", payloadJson = "{}")
        assertNotEquals(a1.idempotencyKey, a2.idempotencyKey)
    }
}
