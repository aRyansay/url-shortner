package com.aryan.shortener.model;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "links", indexes = {
        @Index(name = "idx_links_short_code", columnList = "shortCode", unique = true)
})
public class Link {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // The Snowflake-derived, Base62-encoded code used in the public short URL.
    // This is independent of the surrogate primary key above - that's the point:
    // the short code no longer depends on (or leaks) the DB auto-increment value.
    @Column(nullable = false, unique = true, length = 20)
    private String shortCode;

    @Column(nullable = false, length = 2048)
    private String longUrl;

    @Column(nullable = false)
    private boolean customAlias;

    @Column
    private String ownerApiKeyOwner;

    @Column(nullable = false)
    private Instant createdAt;

    @Column
    private Instant expiresAt;

    @Column(nullable = false)
    private boolean active = true;

    protected Link() {
        // JPA
    }

    public Link(String shortCode, String longUrl, boolean customAlias, String ownerApiKeyOwner,
                Instant createdAt, Instant expiresAt) {
        this.shortCode = shortCode;
        this.longUrl = longUrl;
        this.customAlias = customAlias;
        this.ownerApiKeyOwner = ownerApiKeyOwner;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
        this.active = true;
    }

    public boolean isExpired() {
        return expiresAt != null && Instant.now().isAfter(expiresAt);
    }

    public Long getId() {
        return id;
    }

    public String getShortCode() {
        return shortCode;
    }

    public String getLongUrl() {
        return longUrl;
    }

    public boolean isCustomAlias() {
        return customAlias;
    }

    public String getOwnerApiKeyOwner() {
        return ownerApiKeyOwner;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
