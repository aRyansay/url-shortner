package com.aryan.shortener.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Type-safe binding of the "app.*" section in application.yml.
 * Keeping all tunables here (instead of scattered @Value fields) makes the
 * moving parts of the system (cache TTL, rate-limit window, alias rules,
 * id-generator machine id) easy to find and reason about in one place.
 */
@Configuration
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private String baseUrl;
    private final IdGenerator idGenerator = new IdGenerator();
    private final Cache cache = new Cache();
    private final Link link = new Link();
    private final RateLimit rateLimit = new RateLimit();

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public IdGenerator getIdGenerator() {
        return idGenerator;
    }

    public Cache getCache() {
        return cache;
    }

    public Link getLink() {
        return link;
    }

    public RateLimit getRateLimit() {
        return rateLimit;
    }

    public static class IdGenerator {
        private long machineId;

        public long getMachineId() {
            return machineId;
        }

        public void setMachineId(long machineId) {
            this.machineId = machineId;
        }
    }

    public static class Cache {
        private long ttlSeconds;

        public long getTtlSeconds() {
            return ttlSeconds;
        }

        public void setTtlSeconds(long ttlSeconds) {
            this.ttlSeconds = ttlSeconds;
        }
    }

    public static class Link {
        private int defaultExpiryDays;
        private int maxAliasLength;
        private int minAliasLength;
        private String reservedAliases;

        public int getDefaultExpiryDays() {
            return defaultExpiryDays;
        }

        public void setDefaultExpiryDays(int defaultExpiryDays) {
            this.defaultExpiryDays = defaultExpiryDays;
        }

        public int getMaxAliasLength() {
            return maxAliasLength;
        }

        public void setMaxAliasLength(int maxAliasLength) {
            this.maxAliasLength = maxAliasLength;
        }

        public int getMinAliasLength() {
            return minAliasLength;
        }

        public void setMinAliasLength(int minAliasLength) {
            this.minAliasLength = minAliasLength;
        }

        public String getReservedAliases() {
            return reservedAliases;
        }

        public void setReservedAliases(String reservedAliases) {
            this.reservedAliases = reservedAliases;
        }

        public Set<String> reservedAliasSet() {
            if (reservedAliases == null || reservedAliases.isBlank()) {
                return new HashSet<>();
            }
            return new HashSet<>(Arrays.asList(reservedAliases.toLowerCase().split(",")));
        }
    }

    public static class RateLimit {
        private int capacity;
        private int windowSeconds;

        public int getCapacity() {
            return capacity;
        }

        public void setCapacity(int capacity) {
            this.capacity = capacity;
        }

        public int getWindowSeconds() {
            return windowSeconds;
        }

        public void setWindowSeconds(int windowSeconds) {
            this.windowSeconds = windowSeconds;
        }
    }
}
