# Baskt

![CI](https://github.com/amandeepnitj/Baskt/actions/workflows/ci.yml/badge.svg)

Platform to connect customers with local grocery vendors

### Problem: 
           Customers can't tell which nearby kirana store has an item or its price

## Phase 1 Scope

Phase 1 delivers a deployed, tested, discovery-only platform. Local grocery stores list items and prices, and customers search for the nearest stores that stock what they need and contact them on WhatsApp.

### Included
- **Authentication and roles:** JWT login for customers, store owners and admins
- **Store onboarding:** owners register stores with location, phone and address; admins verify stores
- **Product catalog:** a shared master catalog of items
- **Per-store inventory:** each store sets its own price and stock for catalog items
- **CSV bulk upload:** owners update inventory from a spreadsheet
- **Nearest-store search:** find stores within a chosen radius that stock an item, sorted by distance, with typo-tolerant matching
- **WhatsApp click-to-chat:** a pre-filled message with the customer's item list
- **Stale-stock alerts:** items not updated recently are flagged to customers
- **Owner notifications:** store owners are emailed when a customer sends an inquiry
- **Performance and reliability:** Redis caching and rate limiting, health checks and metrics
- **Quality and delivery:** automated tests, CI pipeline, Docker Compose setup and a live deployment

### Not included (future phases)
- Online orders and payments
- Delivery and logistics
- WhatsApp Business API automation
- Mobile app
- Elasticsearch and microservices

### Tech stack
Java 21, Spring Boot, Spring Security (JWT), Spring Data JPA, PostgreSQL with PostGIS, Flyway, Redis, RabbitMQ, Docker, GitHub Actions, JUnit 5, Mockito, Testcontainers, Swagger (OpenAPI)

### How to Run :

### Run everything with Docker
docker compose up --build



## What
Week 3, Session 3 — API quality pass.

- `ApiExceptionHandler` maps every domain exception to `{"error": "..."}`:
  - 400 `BadRequestException`, `MethodArgumentNotValidException`, `MethodArgumentTypeMismatchException`
  - 401 `UnauthorizedException`, `BadCredentialsException`
  - 403 `ForbiddenException`, `AccessDeniedException`
  - 404 `NotFoundException`
  - 409 `ConflictException`
  - 500 unexpected errors (specific handlers still win; `AccessDeniedException` is explicitly mapped so a 403 never becomes a 500)
- Validation errors join field messages: `"name: must not be blank; price: must be greater than or equal to 0"`
- `ErrorResponse` record — single stable `{error}` field
- springdoc 3.2.0 (Boot 4 compatible), Swagger UI at `/swagger-ui.html`
- Bearer auth scheme so the "Authorize" button works with a JWT
- `SecurityConfig` permits `/swagger-ui.html`, `/swagger-ui/**`, `/v3/api-docs/**`

## Why springdoc 3.2.0
Spring Boot 4 requires the springdoc 3.x line; 2.x only targets Boot 3. 3.2.1 is documented but not yet published to Maven Central, so 3.2.0 is the latest resolvable release.

## Tests
`ErrorHandlingIntegrationTest` asserts the `{error}` shape and status for 400, 401, 403, 404, 409, and that `/v3/api-docs` is publicly reachable (200, `paths` present).

## What
Week 4, Session 1 — `GET /api/search`.

One PostgreSQL query does three jobs:
- `ST_DWithin(location, origin, radius_m)` — GiST-indexed radius filter
- `p.name % :q` OR `ILIKE` — trigram fuzzy match (GIN-indexed) with a correctness fallback
- `ORDER BY ST_Distance(...)` — nearest-first ordering

Returns verified stores that stock a matching product, with price, stock,
distance (km), and a stale flag (updated_at older than 7 days).

## API
`GET /api/search?q=&lat=&lng=&radiusKm=&page=&size=`
- `q`, `lat`, `lng` required; `radiusKm` defaults 5, capped at 50; `size` capped 50
- Logged-in users only (default per Phase 1 doc)
- 400 on blank `q`, invalid lat/lng, or `radiusKm` out of range
- 401 without a token

## Tests
- verified store within radius is returned with distance + not-stale
- store outside radius is excluded
- unverified store is excluded
- missing `q` → 400 `{error}`
- `radiusKm=999` → 400
- anonymous → 401

## Also fixed
`MissingServletRequestParameterException` now maps to 400 `{error}` in
`ApiExceptionHandler` — previously fell through to the catch-all and returned
500 for any endpoint with a missing required `@RequestParam`.

