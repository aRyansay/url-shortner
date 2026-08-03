package com.aryan.shortener.service;

import com.aryan.shortener.config.AppProperties;
import com.aryan.shortener.dto.CreateLinkRequest;
import com.aryan.shortener.dto.LinkResponse;
import com.aryan.shortener.exception.AliasAlreadyExistsException;
import com.aryan.shortener.exception.LinkExpiredException;
import com.aryan.shortener.exception.LinkNotFoundException;
import com.aryan.shortener.exception.ReservedAliasException;
import com.aryan.shortener.exception.UnauthorizedException;
import com.aryan.shortener.model.Link;
import com.aryan.shortener.repository.LinkRepository;
import com.aryan.shortener.util.Base62;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
public class LinkService {

    private static final String CACHE_PREFIX = "link:";

    private final LinkRepository linkRepository;
    private final RedisTemplate<String, String> redisTemplate;
    private final IdGeneratorService idGeneratorService;
    private final AnalyticsService analyticsService;
    private final AppProperties appProperties;

    public LinkService(LinkRepository linkRepository,
                        RedisTemplate<String, String> redisTemplate,
                        IdGeneratorService idGeneratorService,
                        AnalyticsService analyticsService,
                        AppProperties appProperties) {
        this.linkRepository = linkRepository;
        this.redisTemplate = redisTemplate;
        this.idGeneratorService = idGeneratorService;
        this.analyticsService = analyticsService;
        this.appProperties = appProperties;
    }

    public LinkResponse createLink(CreateLinkRequest request, String ownerApiKeyOwner) {
        String shortCode = (request.getCustomAlias() != null && !request.getCustomAlias().isBlank())
                ? reserveCustomAlias(request.getCustomAlias())
                : generateShortCode();

        Instant now = Instant.now();
        int expiryDays = request.getExpiresInDays() != null
                ? request.getExpiresInDays()
                : appProperties.getLink().getDefaultExpiryDays();
        Instant expiresAt = now.plus(expiryDays, ChronoUnit.DAYS);

        Link link = new Link(
                shortCode,
                request.getLongUrl(),
                request.getCustomAlias() != null,
                ownerApiKeyOwner,
                now,
                expiresAt
        );
        link = linkRepository.save(link);

        cacheLink(link);

        return toResponse(link, 0L);
    }

    /**
     * Resolves a short code to its long URL for the redirect endpoint.
     * Redis-first read path; falls back to Postgres on a cache miss and
     * repopulates the cache so subsequent hits stay fast.
     */
    public String resolveAndRecordClick(String shortCode, String referrer, String userAgent, String clientIp) {
        String cachedUrl = redisTemplate.opsForValue().get(CACHE_PREFIX + shortCode);

        String longUrl;
        if (cachedUrl != null) {
            longUrl = cachedUrl;
        } else {
            Link link = linkRepository.findByShortCodeAndActiveTrue(shortCode)
                    .orElseThrow(() -> new LinkNotFoundException(shortCode));
            if (link.isExpired()) {
                throw new LinkExpiredException(shortCode);
            }
            cacheLink(link);
            longUrl = link.getLongUrl();
        }

        analyticsService.recordClickAndGetLiveCount(shortCode, referrer, userAgent, clientIp);
        return longUrl;
    }

    public LinkResponse getMetadata(String shortCode) {
        Link link = linkRepository.findByShortCodeAndActiveTrue(shortCode)
                .orElseThrow(() -> new LinkNotFoundException(shortCode));
        long clicks = analyticsService.getLiveClickCount(shortCode);
        return toResponse(link, clicks);
    }

    public void deactivate(String shortCode, String requesterOwner) {
        Link link = linkRepository.findByShortCodeAndActiveTrue(shortCode)
                .orElseThrow(() -> new LinkNotFoundException(shortCode));

        if (link.getOwnerApiKeyOwner() != null && !link.getOwnerApiKeyOwner().equals(requesterOwner)) {
            throw new UnauthorizedException("You do not own this link");
        }

        link.setActive(false);
        linkRepository.save(link);
        redisTemplate.delete(CACHE_PREFIX + shortCode);
    }

    private String reserveCustomAlias(String alias) {
        String normalized = alias.toLowerCase();

        if (appProperties.getLink().reservedAliasSet().contains(normalized)) {
            throw new ReservedAliasException(alias);
        }
        if (linkRepository.existsByShortCode(alias)) {
            throw new AliasAlreadyExistsException(alias);
        }
        return alias;
    }

    private String generateShortCode() {
        long id = idGeneratorService.nextId();
        return Base62.encode(id);
    }

    private void cacheLink(Link link) {
        long ttl = appProperties.getCache().getTtlSeconds();
        if (link.getExpiresAt() != null) {
            long secondsUntilExpiry = Duration.between(Instant.now(), link.getExpiresAt()).getSeconds();
            ttl = Math.max(1, Math.min(ttl, secondsUntilExpiry));
        }
        redisTemplate.opsForValue().set(CACHE_PREFIX + link.getShortCode(), link.getLongUrl(), Duration.ofSeconds(ttl));
    }

    private LinkResponse toResponse(Link link, long clickCount) {
        String shortUrl = appProperties.getBaseUrl() + "/" + link.getShortCode();
        return new LinkResponse(
                link.getShortCode(),
                shortUrl,
                link.getLongUrl(),
                link.getCreatedAt(),
                link.getExpiresAt(),
                clickCount
        );
    }
}
