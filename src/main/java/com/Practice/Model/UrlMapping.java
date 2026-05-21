package com.Practice.Model;

import java.math.BigInteger;
import java.time.Instant;

public class UrlMapping {
    private BigInteger shortCodeId;
    private String shortCode;
    private Instant expiresAt;
    private final String originalUrl;
    private final Instant createdAt;
    private final long clickCount;

    public UrlMapping( String originalUrl, Instant createdAt, long clickCount) {
        this.originalUrl = originalUrl;
        this.createdAt = createdAt;
        this.clickCount = clickCount;
    }

    public UrlMapping(BigInteger shortCodeId, String shortCode, String originalUrl, Instant createdAt, long clickCount) {
        this.shortCodeId = shortCodeId;
        this.shortCode = shortCode;
        this.originalUrl = originalUrl;
        this.createdAt = createdAt;
        this.clickCount = clickCount;
    }

    public BigInteger getShortCodeId() {
        return shortCodeId;
    }

    public void setShortCodeId(BigInteger shortCodeId) {
        this.shortCodeId = shortCodeId;
    }

    public String getShortCode() {
        return shortCode;
    }

    public void setShortCode(String shortCode) {
        this.shortCode = shortCode;
    }

    public String getOriginalUrl() {
        return originalUrl;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public long getClickCount() {
        return clickCount;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }

    @Override
    public String toString() {
        return "UrlMapping{" +
                "shortCodeId=" + shortCodeId +
                ", shortCode='" + shortCode + '\'' +
                ", originalUrl='" + originalUrl + '\'' +
                ", createdAt=" + createdAt +
                ", clickCount=" + clickCount +
                '}';
    }
}
