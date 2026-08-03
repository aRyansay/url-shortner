package com.aryan.shortener.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public class StatsResponse {

    private String shortCode;
    private long totalClicks;
    private Map<String, Long> clicksByReferrer;
    private List<RecentClick> recentClicks;

    public StatsResponse(String shortCode, long totalClicks,
                          Map<String, Long> clicksByReferrer, List<RecentClick> recentClicks) {
        this.shortCode = shortCode;
        this.totalClicks = totalClicks;
        this.clicksByReferrer = clicksByReferrer;
        this.recentClicks = recentClicks;
    }

    public String getShortCode() {
        return shortCode;
    }

    public long getTotalClicks() {
        return totalClicks;
    }

    public Map<String, Long> getClicksByReferrer() {
        return clicksByReferrer;
    }

    public List<RecentClick> getRecentClicks() {
        return recentClicks;
    }

    public static class RecentClick {
        private Instant clickedAt;
        private String referrer;

        public RecentClick(Instant clickedAt, String referrer) {
            this.clickedAt = clickedAt;
            this.referrer = referrer;
        }

        public Instant getClickedAt() {
            return clickedAt;
        }

        public String getReferrer() {
            return referrer;
        }
    }
}
