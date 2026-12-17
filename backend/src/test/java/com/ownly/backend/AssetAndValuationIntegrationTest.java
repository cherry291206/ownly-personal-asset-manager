package com.ownly.backend;

import com.fasterxml.jackson.databind.JsonNode;
import com.ownly.backend.dto.DomainDtos.AssetRequest;
import com.ownly.backend.dto.DomainDtos.OwnershipEventRequest;
import com.ownly.backend.dto.DomainDtos.ValuationRequest;
import com.ownly.backend.model.enums.AssetCategory;
import com.ownly.backend.model.enums.DomainEnums.OwnershipEventType;
import com.ownly.backend.model.enums.DomainEnums.ValuationSourceType;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AssetAndValuationIntegrationTest extends BaseIntegrationTest {

    @Test
    void assetCrudValuationHistoryAndOwnershipPreservation() throws Exception {
        AuthTokens user = registerUser("Asset Tester", "asset_tester", "assets@ownly.test", "StrongPass!123");

        AssetRequest createReq = new AssetRequest(
                "Honda City ZX", AssetCategory.CARS,
                new BigDecimal("1650000"), new BigDecimal("1400000"),
                "Honda", "City ZX CVT", "Family Sedan", "ENG-9911", "KA-01-XX-0001",
                LocalDate.of(2024, 1, 10), "Bengaluru", "Whitefield Honda", "INV-2024-9",
                "Apartment Basement", "Individual", "Excellent", "Daily commuter"
        );
        MvcResult createRes = mockMvc.perform(post("/api/v1/assets")
                        .header("Authorization", "Bearer " + user.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andReturn();
        String assetId = objectMapper.readTree(createRes.getResponse().getContentAsString()).get("id").asText();

        // Add user valuation & external appraisal
        mockMvc.perform(post("/api/v1/assets/" + assetId + "/valuations")
                        .header("Authorization", "Bearer " + user.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ValuationRequest(
                                new BigDecimal("1320000"), LocalDate.of(2025, 6, 1),
                                ValuationSourceType.USER_ESTIMATE, "Owner Estimate", "Mid-year estimate"
                        ))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/assets/" + assetId + "/valuations")
                        .header("Authorization", "Bearer " + user.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ValuationRequest(
                                new BigDecimal("1285000"), LocalDate.of(2026, 2, 1),
                                ValuationSourceType.EXTERNAL_APPRAISAL, "Certified Dealer Inspection", "Appraisal report"
                        ))))
                .andExpect(status().isCreated());

        // Record sale event -> status transitions to SOLD while preserving history
        mockMvc.perform(post("/api/v1/assets/" + assetId + "/ownership-events")
                        .header("Authorization", "Bearer " + user.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new OwnershipEventRequest(
                                OwnershipEventType.SALE, LocalDate.of(2026, 11, 1),
                                "Verified Buyer", new BigDecimal("1275000"), "Sold with all documents"
                        ))))
                .andExpect(status().isCreated());

        MvcResult detailRes = mockMvc.perform(get("/api/v1/assets/" + assetId)
                        .header("Authorization", "Bearer " + user.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.asset.status").value("SOLD"))
                .andExpect(jsonPath("$.asset.currentEstimatedValue").value(1285000))
                .andReturn();

        JsonNode detail = objectMapper.readTree(detailRes.getResponse().getContentAsString());
        assertThat(detail.get("valuationHistory")).hasSize(3);
        assertThat(detail.get("ownershipHistory")).hasSize(2);

        // Delete asset
        mockMvc.perform(delete("/api/v1/assets/" + assetId)
                        .header("Authorization", "Bearer " + user.accessToken()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/assets/" + assetId)
                        .header("Authorization", "Bearer " + user.accessToken()))
                .andExpect(status().isNotFound());
    }
}
