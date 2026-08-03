package com.aryan.shortener.model;

import jakarta.persistence.*;

import java.time.Instant;

/**
 * Detailed, per-click record for analytics. The live/authoritative click
 * COUNT lives in Redis (INCR, O(1), never blocks the redirect); rows here
 * are written asynchronously and used for breakdowns (referrer, recent
 * activity) that a simple counter can't answer.
 */
@Entity
@Table(name = "click_events", indexes = {
        @Index(name = "idx_click_events_short_code", columnList = "shortCode"),
        @Index(name = "idx_click_events_clicked_at", columnList = "clickedAt")
})
public class ClickEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20)
    private String shortCode;

    @Column(nullable = false)
    private Instant clickedAt;

    @Column(length = 512)
    private String referrer;

    @Column(length = 512)
    private String userAgent;

    // We hash the client IP (SHA-256) rather than storing it raw - enough to
    // dedupe/approximate unique visitors without keeping PII at rest.
    @Column(length = 64)
    private String ipHash;

    protected ClickEvent() {
        // JPA
    }

    public ClickEvent(String shortCode, Instant clickedAt, String referrer, String userAgent, String ipHash) {
        this.shortCode = shortCode;
        this.clickedAt = clickedAt;
        this.referrer = referrer;
        this.userAgent = userAgent;
        this.ipHash = ipHash;
    }

    public Long getId() {
        return id;
    }

    public String getShortCode() {
        return shortCode;
    }

    public Instant getClickedAt() {
        return clickedAt;
    }

    public String getReferrer() {
        return referrer;
    }

    public String getUserAgent() {
        return userAgent;
    }

    public String getIpHash() {
        return ipHash;
    }
}
