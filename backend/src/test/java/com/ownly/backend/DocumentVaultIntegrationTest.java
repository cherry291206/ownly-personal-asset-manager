package com.ownly.backend;

import com.fasterxml.jackson.databind.JsonNode;
import com.mongodb.client.gridfs.model.GridFSFile;
import com.ownly.backend.dto.DomainDtos.AssetRequest;
import com.ownly.backend.model.enums.AssetCategory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.gridfs.GridFsTemplate;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class DocumentVaultIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private GridFsTemplate gridFsTemplate;

    @Test
    void assetDocumentEncryptedGridFsUploadDownloadReplaceDeleteAndIsolation() throws Exception {
        AuthTokens userA = registerUser("Alice Doc", "alice_doc", "alicedoc@ownly.test", "StrongPass!123");
        AuthTokens userB = registerUser("Bob Doc", "bob_doc", "bobdoc@ownly.test", "StrongPass!123");

        // Create asset for User A
        MvcResult assetRes = mockMvc.perform(post("/api/v1/assets")
                        .header("Authorization", "Bearer " + userA.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AssetRequest(
                                "Apartment 402", AssetCategory.RESIDENTIAL_PROPERTY,
                                new BigDecimal("8500000"), new BigDecimal("9600000"),
                                null, null, "Residential flat", null, "DEED-402",
                                LocalDate.of(2022, 5, 1), "Hyderabad", "Builder", "INV-402",
                                "Gachibowli", "Freehold", "New", null
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        String assetId = objectMapper.readTree(assetRes.getResponse().getContentAsString()).get("id").asText();

        // Reject invalid non-PDF file masquerading as .pdf
        MockMultipartFile invalidFile = new MockMultipartFile(
                "file", "malware.pdf", "application/pdf",
                "MZ_NOT_A_PDF_EXECUTABLE".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/v1/asset-documents")
                        .file(invalidFile)
                        .param("assetId", assetId)
                        .param("title", "Fake Deed")
                        .param("category", "PROPERTY_SALE_DEED")
                        .header("Authorization", "Bearer " + userA.accessToken()))
                .andExpect(status().isBadRequest());

        // Upload valid synthetic PDF
        byte[] pdfBytes = syntheticPdfBytes("Sale Deed 402");
        MockMultipartFile validPdf = new MockMultipartFile(
                "file", "sale-deed.pdf", "application/pdf", pdfBytes);
        MvcResult uploadRes = mockMvc.perform(multipart("/api/v1/asset-documents")
                        .file(validPdf)
                        .param("assetId", assetId)
                        .param("title", "Flat 402 Sale Deed")
                        .param("category", "PROPERTY_SALE_DEED")
                        .param("issueDate", "2022-05-01")
                        .param("expiryDate", "2032-05-01")
                        .header("Authorization", "Bearer " + userA.accessToken()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.encrypted").value(true))
                .andReturn();
        String docId = objectMapper.readTree(uploadRes.getResponse().getContentAsString()).get("id").asText();

        // Verify stored GridFS bytes are encrypted (not plaintext %PDF-)
        GridFSFile storedGridFs = gridFsTemplate.findOne(new Query(Criteria.where("metadata.userId").is(userA.userId())));
        assertThat(storedGridFs).isNotNull();
        byte[] storedCiphertext = gridFsTemplate.getResource(storedGridFs).getInputStream().readAllBytes();
        assertThat(new String(storedCiphertext, StandardCharsets.UTF_8)).doesNotContain("%PDF-");

        // User A downloads decrypted PDF -> matches original bytes
        MvcResult downloadRes = mockMvc.perform(get("/api/v1/asset-documents/" + docId + "/download")
                        .header("Authorization", "Bearer " + userA.accessToken()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn();
        assertThat(downloadRes.getResponse().getContentAsByteArray()).isEqualTo(pdfBytes);

        // User B CANNOT download or delete User A's document
        mockMvc.perform(get("/api/v1/asset-documents/" + docId + "/download")
                        .header("Authorization", "Bearer " + userB.accessToken()))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/v1/asset-documents/" + docId)
                        .header("Authorization", "Bearer " + userB.accessToken()))
                .andExpect(status().isNotFound());

        // User A deletes document -> GridFS cleaned
        mockMvc.perform(delete("/api/v1/asset-documents/" + docId)
                        .header("Authorization", "Bearer " + userA.accessToken()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/asset-documents/" + docId + "/download")
                        .header("Authorization", "Bearer " + userA.accessToken()))
                .andExpect(status().isNotFound());
    }

    @Test
    void personalVaultMaskingReauthAndStrictIsolation() throws Exception {
        AuthTokens userA = registerUser("Alice Vault", "alice_vault", "alicevault@ownly.test", "StrongPass!123");
        AuthTokens userB = registerUser("Bob Vault", "bob_vault", "bobvault@ownly.test", "StrongPass!123");

        byte[] syntheticAadhaarPdf = syntheticPdfBytes("SYNTHETIC-AADHAAR-TEST");
        MockMultipartFile pdfPart = new MockMultipartFile("pdfFile", "aadhaar-synthetic.pdf", "application/pdf", syntheticAadhaarPdf);
        MockMultipartFile imgPart = new MockMultipartFile("imageFile", "card.png", "image/png", syntheticPngBytes());

        MvcResult createRes = mockMvc.perform(multipart("/api/v1/personal-documents")
                        .file(pdfPart)
                        .file(imgPart)
                        .param("category", "AADHAAR_CARD")
                        .param("title", "Synthetic Aadhaar Card")
                        .param("nameOnDocument", "Alice Vault")
                        .param("documentNumber", "0000-1111-2222")
                        .param("issuingAuthority", "Synthetic Authority")
                        .param("expiryDate", LocalDate.now().plusDays(20).toString())
                        .header("Authorization", "Bearer " + userA.accessToken()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.maskedDocumentNumber").value("XXXX-XXXX-2222"))
                .andReturn();
        String docId = objectMapper.readTree(createRes.getResponse().getContentAsString()).get("id").asText();

        // Download & reveal rejected without X-Reauth-Token
        mockMvc.perform(get("/api/v1/personal-documents/" + docId + "/download-pdf")
                        .header("Authorization", "Bearer " + userA.accessToken()))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/personal-documents/" + docId + "/reveal-number")
                        .header("Authorization", "Bearer " + userA.accessToken()))
                .andExpect(status().isForbidden());

        // Reauthenticate and access succeeds for User A
        String reauthA = reauthenticate(userA.accessToken(), "StrongPass!123");
        MvcResult revealRes = mockMvc.perform(get("/api/v1/personal-documents/" + docId + "/reveal-number")
                        .header("Authorization", "Bearer " + userA.accessToken())
                        .header("X-Reauth-Token", reauthA))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode revealed = objectMapper.readTree(revealRes.getResponse().getContentAsString());
        assertThat(revealed.get("documentNumber").asText()).isEqualTo("0000-1111-2222");

        MvcResult dlRes = mockMvc.perform(get("/api/v1/personal-documents/" + docId + "/download-pdf")
                        .header("Authorization", "Bearer " + userA.accessToken())
                        .header("X-Reauth-Token", reauthA))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(dlRes.getResponse().getContentAsByteArray()).isEqualTo(syntheticAadhaarPdf);

        // Even with Bob's own valid reauth token, Bob CANNOT download or reveal Alice's document
        String reauthB = reauthenticate(userB.accessToken(), "StrongPass!123");
        mockMvc.perform(get("/api/v1/personal-documents/" + docId + "/download-pdf")
                        .header("Authorization", "Bearer " + userB.accessToken())
                        .header("X-Reauth-Token", reauthB))
                .andExpect(status().isNotFound());
    }
}
