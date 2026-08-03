package com.aryan.shortener.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

public class CreateLinkRequest {

    @NotBlank(message = "longUrl is required")
    @Pattern(regexp = "^https?://.+", message = "longUrl must start with http:// or https://")
    private String longUrl;

    // Optional. If omitted, a code is generated.
    @Pattern(regexp = "^[a-zA-Z0-9-]{3,20}$",
            message = "customAlias must be 3-20 characters, alphanumeric or hyphen")
    private String customAlias;

    // Optional. If omitted, app.link.default-expiry-days is used.
    @Positive
    @Max(3650)
    private Integer expiresInDays;

    public CreateLinkRequest() {
    }

    public String getLongUrl() {
        return longUrl;
    }

    public void setLongUrl(String longUrl) {
        this.longUrl = longUrl;
    }

    public String getCustomAlias() {
        return customAlias;
    }

    public void setCustomAlias(String customAlias) {
        this.customAlias = customAlias;
    }

    public Integer getExpiresInDays() {
        return expiresInDays;
    }

    public void setExpiresInDays(Integer expiresInDays) {
        this.expiresInDays = expiresInDays;
    }
}
