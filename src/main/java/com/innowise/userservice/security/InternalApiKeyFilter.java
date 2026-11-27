package com.innowise.userservice.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.OffsetDateTime;
import java.util.Map;


@Component
public class InternalApiKeyFilter extends OncePerRequestFilter {

    static final String INTERNAL_USERS_PATH = "/api/internal/users";
    private static final String API_KEY_HEADER = "X-Internal-Api-Key";

    private final ObjectMapper objectMapper;
    private final byte[] apiKeyBytes;

    public InternalApiKeyFilter(ObjectMapper objectMapper,
                                @Value("${app.internal.api-key}") String apiKey) {
        this.objectMapper = objectMapper;
        this.apiKeyBytes = apiKey.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        boolean internalPath = INTERNAL_USERS_PATH.equals(uri)
                || uri.startsWith(INTERNAL_USERS_PATH + "/");
        if (!internalPath) {
            return true;
        }
        String method = request.getMethod();
        return !("POST".equalsIgnoreCase(method) || "GET".equalsIgnoreCase(method));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String provided = request.getHeader(API_KEY_HEADER);

        if (provided == null
                || !MessageDigest.isEqual(provided.getBytes(StandardCharsets.UTF_8), apiKeyBytes)) {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            objectMapper.writeValue(response.getOutputStream(), Map.of(
                    "timestamp", OffsetDateTime.now().toString(),
                    "status", HttpStatus.UNAUTHORIZED.value(),
                    "error", "Missing or invalid internal API key"
            ));
            return;
        }

        filterChain.doFilter(request, response);
    }
}
