package com.innowise.userservice.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Covers the internal registration endpoint introduced for the apiGateway flow:
 * the profile is saved by the provided keycloakId (no Keycloak calls — the client
 * is mocked in {@link AbstractIntegrationTest}), and the endpoint is guarded by the
 * internal API key (constant-time check, 401 otherwise).
 */
class InternalUserControllerIntegrationTest extends AbstractIntegrationTest {

    private static final String TEST_API_KEY = "test-internal-key";

    @Autowired
    private MockMvc mockMvc;

    private static String validBody(UUID keycloakId) {
        return """
                {
                  "keycloakId": "%s",
                  "name": "John",
                  "surname": "Doe",
                  "birthDate": "1990-01-01",
                  "email": "internal-flow@example.com"
                }""".formatted(keycloakId);
    }

    @Test
    void create_withInternalApiKey_savesProfileUnderKeycloakId() throws Exception {
        UUID keycloakId = UUID.randomUUID();

        mockMvc.perform(post("/api/internal/users")
                        .header("X-Internal-Api-Key", TEST_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody(keycloakId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(keycloakId.toString()))
                .andExpect(jsonPath("$.email").value("internal-flow@example.com"))
                .andExpect(jsonPath("$.name").value("John"))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void create_withoutApiKey_isUnauthorized() throws Exception {
        mockMvc.perform(post("/api/internal/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody(UUID.randomUUID())))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value(containsString("internal API key")));
    }

    @Test
    void create_withWrongApiKey_isUnauthorized() throws Exception {
        mockMvc.perform(post("/api/internal/users")
                        .header("X-Internal-Api-Key", "wrong-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody(UUID.randomUUID())))
                .andExpect(status().isUnauthorized());
    }
}
