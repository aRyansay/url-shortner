package com.aryan.shortener.config;

import com.aryan.shortener.repository.ApiKeyRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;

/**
 * Very deliberately NOT full Spring Security - a lightweight
 * OncePerRequestFilter that only guards the two write endpoints
 * (create link, delete link). Everything else (redirects, stats, health)
 * stays open so the redirect hot-path never pays an auth-lookup cost.
 *
 * X-API-Key header -> looked up against api_keys table -> request attribute
 * "apiKeyOwner" set for downstream code to use for ownership checks.
 */
public class ApiKeyAuthFilter extends OncePerRequestFilter {

    public static final String OWNER_ATTRIBUTE = "apiKeyOwner";
    private static final String HEADER_NAME = "X-API-Key";

    private final ApiKeyRepository apiKeyRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ApiKeyAuthFilter(ApiKeyRepository apiKeyRepository) {
        this.apiKeyRepository = apiKeyRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        // Only guard the write operations. GET /api/links/{code} (metadata) and
        // GET /api/links/{code}/stats stay open to anyone with the short code,
        // same as the public redirect.
        String method = request.getMethod();
        if (!"POST".equalsIgnoreCase(method) && !"DELETE".equalsIgnoreCase(method)) {
            filterChain.doFilter(request, response);
            return;
        }

        String key = request.getHeader(HEADER_NAME);

        if (key == null || key.isBlank()) {
            writeError(response, HttpServletResponse.SC_UNAUTHORIZED, "Missing X-API-Key header");
            return;
        }

        Optional<String> owner = apiKeyRepository.findActiveOwnerByKey(key);
        if (owner.isEmpty()) {
            writeError(response, HttpServletResponse.SC_UNAUTHORIZED, "Invalid or inactive API key");
            return;
        }

        request.setAttribute(OWNER_ATTRIBUTE, owner.get());
        filterChain.doFilter(request, response);
    }

    private void writeError(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        Map<String, Object> body = Map.of(
                "timestamp", Instant.now().toString(),
                "status", status,
                "error", "Unauthorized",
                "message", message
        );
        response.getWriter().write(objectMapper.writeValueAsString(body));
    }
}
