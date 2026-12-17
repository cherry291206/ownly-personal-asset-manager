package com.ownly.backend;

import com.fasterxml.jackson.databind.JsonNode;
import com.ownly.backend.dto.DomainDtos.*;
import com.ownly.backend.model.enums.AssetCategory;
import com.ownly.backend.model.enums.DomainEnums.ClaimStatus;
import com.ownly.backend.model.enums.DomainEnums.ReminderType;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class LifecycleModulesIntegrationTest extends BaseIntegrationTest {

    @Test
    void warrantyInsuranceMaintenanceRemindersAndDashboardAggregates() throws Exception {
        AuthTokens user = registerUser("Dashboard User", "dash_user", "dash@ownly.test", "StrongPass!123");

        // Create two assets
        MvcResult asset1Res = mockMvc.perform(post("/api/v1/assets")
                        .header("Authorization", "Bearer " + user.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AssetRequest(
                                "Dell XPS 15", AssetCategory.LAPTOPS,
                                new BigDecimal("180000"), new BigDecimal("150000"),
                                "Dell", "9530", null, "SN-XPS", null,
                                LocalDate.now().minusMonths(6), "Online", "Dell India", "INV-1",
                                "Desk", "Individual", "Good", null
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        String assetId1 = objectMapper.readTree(asset1Res.getResponse().getContentAsString()).get("id").asText();

        // Add expiring warranty (10 days)
        mockMvc.perform(post("/api/v1/warranties")
                        .header("Authorization", "Bearer " + user.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new WarrantyRequest(
                                assetId1, "Dell ProSupport", "WAR-999",
                                LocalDate.now().minusMonths(11), LocalDate.now().plusDays(10),
                                "Onsite accidental damage", null, null
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("EXPIRING"));

        // Add active insurance policy + premium + claim
        MvcResult insRes = mockMvc.perform(post("/api/v1/insurance")
                        .header("Authorization", "Bearer " + user.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new InsuranceRequest(
                                assetId1, "HDFC Ergo", "POL-777", "Gadget Shield",
                                new BigDecimal("150000"), new BigDecimal("4500"),
                                LocalDate.now().minusMonths(2), LocalDate.now().plusMonths(10),
                                LocalDate.now().plusMonths(9), null, null
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        String policyId = objectMapper.readTree(insRes.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(post("/api/v1/insurance/" + policyId + "/claims")
                        .header("Authorization", "Bearer " + user.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new InsuranceClaimRequest(
                                "CLM-101", LocalDate.now(), new BigDecimal("12000"),
                                ClaimStatus.IN_REVIEW, "Display replacement"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.claims[0].claimNumber").value("CLM-101"));

        // Add maintenance record
        mockMvc.perform(post("/api/v1/maintenance")
                        .header("Authorization", "Bearer " + user.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new MaintenanceRequest(
                                assetId1, "Thermal Repaste & Fan Clean", "Dell Service Center",
                                LocalDate.now().minusDays(5), "Preventive service",
                                new BigDecimal("3500"), LocalDate.now().plusDays(15), 6, null, null
                        ))))
                .andExpect(status().isCreated());

        // Custom recurring reminder + complete -> shifts due date forward
        MvcResult remRes = mockMvc.perform(post("/api/v1/reminders")
                        .header("Authorization", "Bearer " + user.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ReminderRequest(
                                "Property Tax Check", "Quarterly check", ReminderType.PROPERTY_TAX_DATE,
                                assetId1, "ASSET", LocalDate.now().plusDays(5), 90
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        String reminderId = objectMapper.readTree(remRes.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(post("/api/v1/reminders/" + reminderId + "/complete")
                        .header("Authorization", "Bearer " + user.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"));

        // Sync notifications
        MvcResult notifRes = mockMvc.perform(get("/api/v1/notifications")
                        .header("Authorization", "Bearer " + user.accessToken()))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(objectMapper.readTree(notifRes.getResponse().getContentAsString()).size()).isGreaterThanOrEqualTo(1);

        // Verify real Dashboard totals
        MvcResult dashRes = mockMvc.perform(get("/api/v1/dashboard")
                        .header("Authorization", "Bearer " + user.accessToken()))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode dash = objectMapper.readTree(dashRes.getResponse().getContentAsString());
        assertThat(dash.get("totalAssets").asLong()).isEqualTo(1);
        assertThat(dash.get("totalPurchaseValue").decimalValue()).isEqualByComparingTo("180000");
        assertThat(dash.get("totalCurrentValue").decimalValue()).isEqualByComparingTo("150000");
        assertThat(dash.get("activeWarranties").asLong()).isEqualTo(1);
        assertThat(dash.get("expiringWarranties").asLong()).isEqualTo(1);
        assertThat(dash.get("activeInsurancePolicies").asLong()).isEqualTo(1);
        assertThat(dash.get("totalMaintenanceExpenditure").decimalValue()).isEqualByComparingTo("3500");

        // Global search finds asset & warranty
        MvcResult searchRes = mockMvc.perform(get("/api/v1/search?q=Dell")
                        .header("Authorization", "Bearer " + user.accessToken()))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(objectMapper.readTree(searchRes.getResponse().getContentAsString()).get("hits").size())
                .isGreaterThanOrEqualTo(2);
    }
}
