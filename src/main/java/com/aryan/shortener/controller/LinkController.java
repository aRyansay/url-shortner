package com.aryan.shortener.controller;

import com.aryan.shortener.config.ApiKeyAuthFilter;
import com.aryan.shortener.dto.CreateLinkRequest;
import com.aryan.shortener.dto.LinkResponse;
import com.aryan.shortener.service.LinkService;
import com.aryan.shortener.service.RateLimiterService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class LinkController {

    private final LinkService linkService;
    private final RateLimiterService rateLimiterService;

    public LinkController(LinkService linkService, RateLimiterService rateLimiterService) {
        this.linkService = linkService;
        this.rateLimiterService = rateLimiterService;
    }

    @Operation(summary = "Create a shortened link, optionally with a custom alias and expiry")
    @PostMapping("/api/links")
    public ResponseEntity<LinkResponse> createLink(@Valid @RequestBody CreateLinkRequest request,
                                                    HttpServletRequest httpRequest) {
        String owner = (String) httpRequest.getAttribute(ApiKeyAuthFilter.OWNER_ATTRIBUTE);
        rateLimiterService.checkLimit(owner);

        LinkResponse response = linkService.createLink(request, owner);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(summary = "Look up metadata for a short link (owner, timestamps, live click count)")
    @GetMapping("/api/links/{code}")
    public ResponseEntity<LinkResponse> getMetadata(@PathVariable String code) {
        return ResponseEntity.ok(linkService.getMetadata(code));
    }

    @Operation(summary = "Deactivate a link you own")
    @DeleteMapping("/api/links/{code}")
    public ResponseEntity<Void> deactivate(@PathVariable String code, HttpServletRequest httpRequest) {
        String owner = (String) httpRequest.getAttribute(ApiKeyAuthFilter.OWNER_ATTRIBUTE);
        linkService.deactivate(code, owner);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Redirect to the original URL for a short code")
    @GetMapping("/{code}")
    public ResponseEntity<Void> redirect(@PathVariable String code, HttpServletRequest request) {
        String referrer = request.getHeader("Referer");
        String userAgent = request.getHeader("User-Agent");
        String clientIp = clientIp(request);

        String longUrl = linkService.resolveAndRecordClick(code, referrer, userAgent, clientIp);

        return ResponseEntity.status(HttpStatus.FOUND)
                .header("Location", longUrl)
                .build();
    }

    private String clientIp(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
