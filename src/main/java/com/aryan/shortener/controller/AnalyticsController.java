package com.aryan.shortener.controller;

import com.aryan.shortener.dto.StatsResponse;
import com.aryan.shortener.service.AnalyticsService;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @Operation(summary = "Click analytics for a short link: total clicks, referrer breakdown, recent activity")
    @GetMapping("/api/links/{code}/stats")
    public StatsResponse getStats(@PathVariable String code) {
        return analyticsService.buildStats(code);
    }
}
