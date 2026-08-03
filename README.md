# URL Shortener

A Spring Boot REST API for shortening URLs, built to actually hold up under
multiple instances and real traffic instead of being a single-DB CRUD demo.

Started as a rebuild of a small reference project, redesigned from the
ground up: new package structure, new ID-generation strategy, and five
features the original didn't have (Redis caching, custom aliases, click
analytics, rate limiting, API-key auth).

## Why this exists / what changed vs. a basic version

| Concern | Basic approach | This project |
|---|---|---|
| Short code | Base62(DB auto-increment id) | Base62(Snowflake-style id) — safe across multiple instances, no DB round-trip to mint an id |
| Reads | Hit Postgres every redirect | Redis-first read-through cache, TTL bounded by link expiry |
| Aliases | Generated only | Optional custom alias, validated against a reserved-word list and uniqueness |
| Expiry | None | Configurable per-link TTL, `410 Gone` once expired |
| Analytics | None | Live click counter in Redis (`INCR`, O(1)) + async-persisted detailed events (referrer, user agent, hashed IP) for breakdowns |
| Abuse protection | None | Fixed-window rate limiter on link creation, `429` + `Retry-After` |
| Auth | None | API-key header, scoped only to the write endpoints so the redirect hot path stays unauthenticated |
| Errors | Ad-hoc `ResponseStatusException` per method | Central `@RestControllerAdvice`, consistent JSON error shape |
| Docs | None | OpenAPI / Swagger UI |

## Architecture

```
com.aryan.shortener
├── config/       AppProperties, RedisConfig, OpenApiConfig, ApiKeyAuthFilter, FilterConfig
├── controller/   LinkController (create/redirect/metadata/deactivate), AnalyticsController (stats)
├── service/      LinkService, IdGeneratorService, AnalyticsService, RateLimiterService
├── repository/   LinkRepository, ClickEventRepository, ApiKeyRepository
├── model/        Link, ClickEvent, ApiKey
├── dto/          CreateLinkRequest, LinkResponse, StatsResponse
├── exception/    Domain exceptions + GlobalExceptionHandler
└── util/         Base62
```

### Design decisions worth knowing (and being asked about)

**ID generation.** A Snowflake-style generator (41-bit timestamp + 10-bit
machine id + 12-bit per-ms sequence) produces a unique 63-bit long entirely
in memory — no DB round-trip, and safe across N running instances as long
as each is configured with a distinct `app.id-generator.machine-id`. That id
is Base62-encoded into the public short code. This replaces the common
"Base62 of an auto-increment id" approach, which only guarantees uniqueness
against a single writer.

**Caching strategy.** Read-through cache: on cache miss, read from Postgres
and repopulate Redis; on write, populate Redis immediately (write-through).
Cache TTL is capped at the link's own expiry so an expired link can't be
served stale from cache.

**Rate limiting.** Fixed-window counter via Redis `INCR` + `EXPIRE`. One
round trip per check. Trade-off: a caller can burst up to ~2x the configured
rate right at a window boundary — a sliding-window log or a Lua-scripted
token bucket would close that gap and is the natural next step if this needs
to be airtight.

**Analytics.** The authoritative "live" click count is a Redis counter
(cheap, atomic, never blocks the redirect). Per-click detail (referrer, user
agent, hashed IP) is persisted asynchronously via `@Async` so a slow or
contended Postgres insert never adds latency to the 302 response.

**Auth.** Deliberately not full Spring Security — a single
`OncePerRequestFilter` checks `X-API-Key` only on `POST`/`DELETE`
`/api/links*`, leaving the redirect and stats endpoints public and fast.

## Running it

### With Docker Compose (Postgres + Redis + API)

```bash
docker-compose up --build
```

API comes up on `http://localhost:8080`. A demo API key (`demo-key-123`) is
seeded automatically via `data.sql`.

### Locally (Postgres and Redis running yourself)

```bash
mvn clean package
DB_HOST=localhost REDIS_HOST=localhost java -jar target/url-shortener-1.0.0.jar
```

Swagger UI: `http://localhost:8080/swagger-ui.html`

## API

### Create a short link

```bash
curl -X POST http://localhost:8080/api/links \
  -H "Content-Type: application/json" \
  -H "X-API-Key: demo-key-123" \
  -d '{"longUrl": "https://example.com/some/long/path", "customAlias": "my-link", "expiresInDays": 30}'
```

```json
{
  "shortCode": "my-link",
  "shortUrl": "http://localhost:8080/my-link",
  "longUrl": "https://example.com/some/long/path",
  "createdAt": "2026-08-03T10:00:00Z",
  "expiresAt": "2026-09-02T10:00:00Z",
  "clickCount": 0
}
```

`customAlias` and `expiresInDays` are both optional.

### Follow a short link

```bash
curl -i http://localhost:8080/my-link
# HTTP/1.1 302 Found
# Location: https://example.com/some/long/path
```

### Metadata

```bash
curl http://localhost:8080/api/links/my-link
```

### Click analytics

```bash
curl http://localhost:8080/api/links/my-link/stats
```

```json
{
  "shortCode": "my-link",
  "totalClicks": 42,
  "clicksByReferrer": {"direct": 30, "https://twitter.com/": 12},
  "recentClicks": [{"clickedAt": "2026-08-03T10:05:00Z", "referrer": "direct"}]
}
```

### Deactivate a link you own

```bash
curl -X DELETE http://localhost:8080/api/links/my-link -H "X-API-Key: demo-key-123"
```

### Errors

Every error follows the same shape:

```json
{"timestamp": "...", "status": 404, "error": "Not Found", "message": "No link found for code 'xyz'"}
```

| Status | When |
|---|---|
| 400 | Invalid `longUrl`/`customAlias`/`expiresInDays` |
| 401 | Missing/invalid `X-API-Key` on a write endpoint |
| 404 | Short code doesn't exist |
| 409 | Custom alias already taken, or is a reserved word |
| 410 | Link has expired |
| 429 | Rate limit exceeded (`Retry-After` header set) |

## Tests

```bash
mvn test
```

- `Base62Test` — encode/decode round-trips, invalid-character handling.
- `IdGeneratorServiceTest` — uniqueness under single-threaded and
  16-thread concurrent load, distinct output across machine ids.

## Possible next steps

- Sliding-window or token-bucket rate limiting to close the fixed-window
  boundary-burst gap.
- A `/api/links` "list my links" endpoint with pagination, scoped by owner.
- JWT-based user accounts instead of static API keys, if this needs a
  real dashboard.
- Async batch-flush of click events instead of one insert per click, if
  write volume on `click_events` becomes the bottleneck.
