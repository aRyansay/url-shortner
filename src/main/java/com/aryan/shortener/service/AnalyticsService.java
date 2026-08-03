package com.aryan.shortener.service;

import com.aryan.shortener.dto.StatsResponse;
import com.aryan.shortener.model.ClickEvent;
import com.aryan.shortener.repository.ClickEventRepository;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AnalyticsService {

    private static final String CLICK_COUNTER_PREFIX = "clicks:";

    private final RedisTemplate<String, String> redisTemplate;
    private final ClickEventRepository clickEventRepository;

    public AnalyticsService(RedisTemplate<String, String> redisTemplate,
                             ClickEventRepository clickEventRepository) {
        this.redisTemplate = redisTemplate;
        this.clickEventRepository = clickEventRepository;
    }

    /**
     * Called on every redirect. The Redis INCR is synchronous and O(1) - it's
     * cheap enough not to add meaningful latency to the redirect. The detailed
     * row write goes through @Async so a slow/contended Postgres insert never
     * delays the 302 response the visitor is waiting on.
     */
    public long recordClickAndGetLiveCount(String shortCode, String referrer, String userAgent, String clientIp) {
        long count = redisTemplate.opsForValue().increment(CLICK_COUNTER_PREFIX + shortCode);
        persistClickEventAsync(shortCode, referrer, userAgent, clientIp);
        return count;
    }

    @Async
    public void persistClickEventAsync(String shortCode, String referrer, String userAgent, String clientIp) {
        String ipHash = hash(clientIp);
        ClickEvent event = new ClickEvent(shortCode, Instant.now(), referrer, userAgent, ipHash);
        clickEventRepository.save(event);
    }

    public long getLiveClickCount(String shortCode) {
        String raw = redisTemplate.opsForValue().get(CLICK_COUNTER_PREFIX + shortCode);
        if (raw != null) {
            return Long.parseLong(raw);
        }
        // Redis counter not warmed yet (e.g. after a cache flush) - fall back to Postgres.
        return clickEventRepository.countByShortCode(shortCode);
    }

    public StatsResponse buildStats(String shortCode) {
        long totalClicks = getLiveClickCount(shortCode);

        Map<String, Long> byReferrer = clickEventRepository.topReferrers(shortCode).stream()
                .collect(Collectors.toMap(
                        row -> row[0] == null ? "direct" : (String) row[0],
                        row -> (Long) row[1],
                        (a, b) -> a,
                        LinkedHashMap::new));

        List<StatsResponse.RecentClick> recent = clickEventRepository
                .findTop10ByShortCodeOrderByClickedAtDesc(shortCode).stream()
                .map(e -> new StatsResponse.RecentClick(e.getClickedAt(), e.getReferrer()))
                .collect(Collectors.toList());

        return new StatsResponse(shortCode, totalClicks, byReferrer, recent);
    }

    private String hash(String value) {
        if (value == null) {
            return null;
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hashed) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 is guaranteed available on every standard JVM; this is unreachable.
            throw new IllegalStateException(e);
        }
    }
}
