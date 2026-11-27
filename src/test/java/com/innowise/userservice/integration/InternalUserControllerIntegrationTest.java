package com.innowise.userservice.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Covers the internal user API introduced for the apiGateway/orderService flows:
 * the profile is saved by the provided keycloakId (no Keycloak calls — the client
 * is mocked in {@link AbstractIntegrationTest}), profiles are readable by id and
 * by email, and every endpoint is guarded by the internal API key
 * (constant-time check, 401 otherwise).
 */
class InternalUserControllerIntegrationTest extends AbstractIntegrationTest {

    private static final String TEST_API_KEY = "test-internal-key";

    @Autowired
    private MockMvc mockMvc;

    private static String validBody(UUID keycloakId, String email) {
        return """
                {
                  "keycloakId": "%s",
                  "name": "John",
                  "surname": "Doe",
                  "birthDate": "1990-01-01",
                  "email": "%s"
                }""".formatted(keycloakId, email);
    }

    private void createInternal(UUID keycloakId, String email) throws Exception {
        mockMvc.perform(post("/api/internal/users")
                        .header("X-Internal-Api-Key", TEST_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody(keycloakId, email)))
                .andExpect(status().isCreated());
    }

    @Test
    void create_withInternalApiKey_savesProfileUnderKeycloakId() throws Exception {
        UUID keycloakId = UUID.randomUUID();

        mockMvc.perform(post("/api/internal/users")
                        .header("X-Internal-Api-Key", TEST_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody(keycloakId, "internal-flow@example.com")))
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
                        .content(validBody(UUID.randomUUID(), "unauthorized@example.com")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value(containsString("internal API key")));
    }

    @Test
    void create_withWrongApiKey_isUnauthorized() throws Exception {
        mockMvc.perform(post("/api/internal/users")
                        .header("X-Internal-Api-Key", "wrong-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody(UUID.randomUUID(), "wrong-key@example.com")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getById_withInternalApiKey_returnsProfile() throws Exception {
        UUID keycloakId = UUID.randomUUID();
        String email = "internal-by-id-" + keycloakId + "@example.com";
        createInternal(keycloakId, email);

        mockMvc.perform(get("/api/internal/users/{id}", keycloakId)
                        .header("X-Internal-Api-Key", TEST_API_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(keycloakId.toString()))
                .andExpect(jsonPath("$.email").value(email));
    }

    @Test
    void getByEmail_withInternalApiKey_returnsProfile() throws Exception {
        UUID keycloakId = UUID.randomUUID();
        String email = "internal-by-email-" + keycloakId + "@example.com";
        createInternal(keycloakId, email);

        mockMvc.perform(get("/api/internal/users/by-email")
                        .param("email", email)
                        .header("X-Internal-Api-Key", TEST_API_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(keycloakId.toString()))
                .andExpect(jsonPath("$.email").value(email));
    }

    @Test
    void getById_withoutApiKey_isUnauthorized() throws Exception {
        mockMvc.perform(get("/api/internal/users/{id}", UUID.randomUUID()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getByEmail_withoutApiKey_isUnauthorized() throws Exception {
        mockMvc.perform(get("/api/internal/users/by-email")
                        .param("email", "any@example.com"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getById_unknownId_isNotFound() throws Exception {
        mockMvc.perform(get("/api/internal/users/{id}", UUID.randomUUID())
                        .header("X-Internal-Api-Key", TEST_API_KEY))
                .andExpect(status().isNotFound());
    }

    @Test
    void getByEmail_unknownEmail_isNotFound() throws Exception {
        mockMvc.perform(get("/api/internal/users/by-email")
                        .param("email", "missing-" + UUID.randomUUID() + "@example.com")
                        .header("X-Internal-Api-Key", TEST_API_KEY))
                .andExpect(status().isNotFound());
    }
}
