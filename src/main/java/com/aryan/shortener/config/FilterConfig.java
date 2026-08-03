package com.aryan.shortener.config;

import com.aryan.shortener.repository.ApiKeyRepository;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Scopes ApiKeyAuthFilter to only the write endpoints under /api/links so the
 * public redirect (GET /{code}) and stats (GET /api/links/{code}/stats)
 * endpoints stay unauthenticated and fast.
 */
@Configuration
public class FilterConfig {

    @Bean
    public FilterRegistrationBean<ApiKeyAuthFilter> apiKeyAuthFilter(ApiKeyRepository apiKeyRepository) {
        FilterRegistrationBean<ApiKeyAuthFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(new ApiKeyAuthFilter(apiKeyRepository));
        // Covers POST /api/links (create) and DELETE /api/links/{code} (deactivate).
        // The filter itself no-ops for GET so metadata/stats stay public.
        registration.addUrlPatterns("/api/links", "/api/links/*");
        registration.setOrder(1);
        return registration;
    }
}
