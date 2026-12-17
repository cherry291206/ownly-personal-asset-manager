package com.ownly.backend;

import com.fasterxml.jackson.databind.JsonNode;
import com.ownly.backend.dto.AuthDtos.*;
import com.ownly.backend.dto.DomainDtos.AssetRequest;
import com.ownly.backend.model.enums.AssetCategory;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AuthAndIsolationIntegrationTest extends BaseIntegrationTest {

    @Test
    void fullAuthLifecycleAndTokenRotation() throws Exception {
        AuthTokens userA = registerUser("Alice Owner", "alice_owner", "alice@ownly.test", "StrongPass!123");

        // Unauthenticated rejected
        mockMvc.perform(get("/api/v1/assets"))
                .andExpect(status().isUnauthorized());

        // Invalid credentials rejected
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("alice@ownly.test", "WrongPass!1", false, "Test"))))
                .andExpect(status().isUnauthorized());

        // Login with username succeeds
        MvcResult loginRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("alice_owner", "StrongPass!123", true, "Test"))))
                .andExpect(status().isOk())
                .andReturn();
        String refreshToken = objectMapper.readTree(loginRes.getResponse().getContentAsString()).get("refreshToken").asText();

        // Refresh token rotates and old refresh token is rejected
        MvcResult refreshRes = mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RefreshRequest(refreshToken))))
                .andExpect(status().isOk())
                .andReturn();
        String rotatedRefresh = objectMapper.readTree(refreshRes.getResponse().getContentAsString()).get("refreshToken").asText();
        assertThat(rotatedRefresh).isNotEqualTo(refreshToken);

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RefreshRequest(refreshToken))))
                .andExpect(status().isUnauthorized());

        // Forgot password + Reset password
        MvcResult forgotRes = mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ForgotPasswordRequest("alice@ownly.test"))))
                .andExpect(status().isOk())
                .andReturn();
        String resetCode = objectMapper.readTree(forgotRes.getResponse().getContentAsString()).get("devResetCode").asText();
        assertThat(resetCode).hasSize(6);

        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ResetPasswordRequest("alice@ownly.test", resetCode, "NewStrongPass!456", "NewStrongPass!456"))))
                .andExpect(status().isOk());

        // Login with new password works
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("alice@ownly.test", "NewStrongPass!456", false, "Test"))))
                .andExpect(status().isOk());

        // Expired/invalid JWT token rejected
        mockMvc.perform(get("/api/v1/account/profile")
                        .header("Authorization", "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized());

        // Reauthentication required for account deletion
        mockMvc.perform(delete("/api/v1/account")
                        .header("Authorization", "Bearer " + userA.accessToken()))
                .andExpect(status().isForbidden());

        String reauthToken = reauthenticate(userA.accessToken(), "NewStrongPass!456");
        mockMvc.perform(delete("/api/v1/account")
                        .header("Authorization", "Bearer " + userA.accessToken())
                        .header("X-Reauth-Token", reauthToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void strictUserIsolationAcrossAssetsAndRecords() throws Exception {
        AuthTokens userA = registerUser("Alice Owner", "alice_a", "alice.a@ownly.test", "StrongPass!123");
        AuthTokens userB = registerUser("Bob Owner", "bob_b", "bob.b@ownly.test", "StrongPass!123");

        // User A creates an asset
        AssetRequest reqA = new AssetRequest(
                "MacBook Pro 16", AssetCategory.LAPTOPS,
                new BigDecimal("240000"), new BigDecimal("210000"),
                "Apple", "M4 Max", "Workstation", "SN-ALICE-01", null,
                LocalDate.of(2025, 3, 15), "Bengaluru", "Apple Store", "INV-100",
                "Home Office", "Individual", "Mint", "Primary laptop"
        );
        MvcResult createRes = mockMvc.perform(post("/api/v1/assets")
                        .header("Authorization", "Bearer " + userA.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reqA)))
                .andExpect(status().isCreated())
                .andReturn();
        String assetIdA = objectMapper.readTree(createRes.getResponse().getContentAsString()).get("id").asText();

        // User B lists assets -> empty
        MvcResult listB = mockMvc.perform(get("/api/v1/assets")
                        .header("Authorization", "Bearer " + userB.accessToken()))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode arrB = objectMapper.readTree(listB.getResponse().getContentAsString());
        assertThat(arrB).isEmpty();

        // User B cannot view, edit, or delete User A's asset
        mockMvc.perform(get("/api/v1/assets/" + assetIdA)
                        .header("Authorization", "Bearer " + userB.accessToken()))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/v1/assets/" + assetIdA)
                        .header("Authorization", "Bearer " + userB.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reqA)))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/v1/assets/" + assetIdA)
                        .header("Authorization", "Bearer " + userB.accessToken()))
                .andExpect(status().isNotFound());

        // User A's asset still intact
        mockMvc.perform(get("/api/v1/assets/" + assetIdA)
                        .header("Authorization", "Bearer " + userA.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.asset.name").value("MacBook Pro 16"));
    }
}
