package com.aryan.shortener.service;

import com.aryan.shortener.config.AppProperties;
import com.aryan.shortener.exception.RateLimitExceededException;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * Fixed-window rate limiter backed by Redis INCR + EXPIRE.
 *
 * Simpler than a sliding-window or token-bucket algorithm, and cheap
 * (one round trip per check), at the cost of allowing up to 2x the
 * configured rate right at a window boundary. That tradeoff is explicitly
 * called out here because it's the kind of thing an interviewer will ask
 * about - the fix would be a sliding-window log or a Redis-Lua token
 * bucket, left as a documented next step in the README rather than
 * over-engineered up front.
 */
@Service
public class RateLimiterService {

    private final RedisTemplate<String, String> redisTemplate;
    private final AppProperties appProperties;

    public RateLimiterService(RedisTemplate<String, String> redisTemplate, AppProperties appProperties) {
        this.redisTemplate = redisTemplate;
        this.appProperties = appProperties;
    }

    /**
     * @param identifier API key or client IP - whatever identifies the caller
     * @throws RateLimitExceededException if the caller has exceeded the configured
     *         requests-per-window budget
     */
    public void checkLimit(String identifier) {
        int capacity = appProperties.getRateLimit().getCapacity();
        int windowSeconds = appProperties.getRateLimit().getWindowSeconds();

        String key = "ratelimit:" + identifier + ":" + (currentWindow(windowSeconds));

        Long count = redisTemplate.opsForValue().increment(key);
        if (count != null && count == 1L) {
            // first request in this window - set the window's expiry
            redisTemplate.expire(key, Duration.ofSeconds(windowSeconds));
        }

        if (count != null && count > capacity) {
            long retryAfter = redisTemplate.getExpire(key) != null
                    ? redisTemplate.getExpire(key)
                    : windowSeconds;
            throw new RateLimitExceededException(retryAfter);
        }
    }

    private long currentWindow(int windowSeconds) {
        return System.currentTimeMillis() / 1000 / windowSeconds;
    }
}
