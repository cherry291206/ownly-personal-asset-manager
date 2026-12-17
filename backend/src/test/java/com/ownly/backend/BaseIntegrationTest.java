package com.ownly.backend;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ownly.backend.dto.AuthDtos.*;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.nio.charset.StandardCharsets;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
public abstract class BaseIntegrationTest {

    @Autowired
    protected WebApplicationContext webApplicationContext;

    @Autowired
    protected MongoTemplate mongoTemplate;

    protected final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    protected MockMvc mockMvc;

    @BeforeEach
    void setupBase() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
        mongoTemplate.getDb().drop();
    }

    protected record AuthTokens(String accessToken, String refreshToken, String userId) {}

    protected AuthTokens registerUser(String fullName, String username, String email, String password) throws Exception {
        RegisterRequest req = new RegisterRequest(
                fullName, username, email, "+919900001111", password, password, true, true, "TestDevice"
        );
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return new AuthTokens(
                json.get("accessToken").asText(),
                json.get("refreshToken").asText(),
                json.get("user").get("id").asText()
        );
    }

    protected String reauthenticate(String accessToken, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/reauthenticate")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ReauthRequest(password))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("reauthToken").asText();
    }

    protected byte[] syntheticPdfBytes(String label) {
        return ("%PDF-1.4\n1 0 obj << /Type /Catalog >> endobj\n% Synthetic test document: " + label + "\n%%EOF\n")
                .getBytes(StandardCharsets.UTF_8);
    }

    protected byte[] syntheticPngBytes() {
        return new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00, 0x00, 0x0D};
    }
}
