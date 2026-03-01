# XYZ Car Rental — Booking Service

A Spring Boot microservice for confirming car rental bookings. It validates the customer's driving license against an external API, fetches the rental rate for the requested car segment, calculates the total price, and persists the booking.

---

## Tech Stack

- Java 21
- SpringBoot 4.0.3
- Spring WebClient
- openapi-generator `library=webclient`
- Spring Data JPA, PostgreSQL (docker), H2 (local/test)
- Flyway
- MapStruct — `BookingEntity` → `BookingDetailsResponse` (record)
- Lombok
- SpringDoc / Swagger UI
- Docker multi-stage, Docker Compose
- Micrometer

---


## Profiles

| Profile | Database | External APIs |

-  `local` | H2 in-memory (PostgreSQL mode) | WireMock on `localhost:8089` |
- `docker` | PostgreSQL container | WireMock container (`wiremock:8080`) |

---

## Running Locally

### Option 1 — Full Docker stack
```bash
docker-compose up --build
```

| URL | Description |

- http://localhost:8080/swagger-ui.html | Swagger UI |
- http://localhost:8080/actuator/health | Health check |


### Option 2 — IDE + WireMock (local profile)
```bash
# 1. Start WireMock standalone
docker run --rm -p 8089:8080 \
  -v $(pwd)/wiremock:/home/wiremock \
  wiremock/wiremock:3.5.4-alpine \
  --root-dir=/home/wiremock --verbose

# 2. Run app
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

H2 console available at: http://localhost:8080/h2-console

---


## API Reference

### POST /api/v1/bookings
```json
{
  "licenseNumber": "DL123456789",
  "age": 30,
  "startDate": "2026-04-01",
  "endDate": "2026-04-08",
  "carSegment": "MEDIUM"
}
```
**Response 201:**
```json
{ "bookingId": "uuid", "message": "Booking confirmed successfully" }
```

### GET /api/v1/bookings/{bookingId}
**Response 200:**
```json
{
  "bookingId": "uuid",
  "licenseNumber": "DL123456789",
  "customerName": "John Doe",
  "age": 30,
  "startDate": "2026-04-01",
  "endDate": "2026-04-08",
  "carSegment": "MEDIUM",
  "rentalPrice": 321.93
}
```

---

## Business Rules
1. Reservation period must not exceed **30 days**
2. License validated via DrivingLicense API (404 → rejected)
3. License must have **at least 1 year of remaining validity**
   *(Assumption: API returns only expiryDate — and the licence is valid for 10 years )*
4. `rentalPrice = ratePerDay × numberOfDays` (rounded to 2 decimal places)

---

## WireMock Test Data

| License Number | Name | Expiry | Result |
|---|---|---|---|
| `DL123456789` | John Doe | 2028-06-15 | ✅ Accepted |
| `DL987654321` | Jane Smith | 2029-03-20 | ✅ Accepted |
| `DL_EXPIRING` | Bob Expiring | 2026-06-01 | ❌ Rejected (< 1yr validity) |
| `DL_NOT_FOUND` | — | — | ❌ 404 Not Found |
|`DL_RECENT` | Expiry 2036-01-01 | derived issue 2026-01-01 | ❌ less than 1 year old, rejected |
---
| Segment | Rate/Day |
|---|---|
| SMALL | €29.99 |
| MEDIUM | €45.99 |
| LARGE | €69.99 |
| EXTRA_LARGE | €99.99 |

---

## Design Decisions & Trade-offs

### License Age Validation — Assumption

The assignment states the license must be "at least 1 year old" — meaning issued 
at least a year ago. The provided `LicenseResponse` only returns `expiryDate`, 
not `issueDate`, so I can't check this directly.
Rather than skip the rule entirely, I made a documented assumption: Driving licenses are valid for **10 years** in most countries 
From that, the issue date can be derived:
```
derivedIssueDate = expiryDate - 10 years
licenseAge       = today - derivedIssueDate
```

### Synchronous API Design
Although Spring WebClient is used for external API calls, the service exposes
a synchronous REST API and uses `.block()` internally. This was a deliberate
choice to keep the service simple and aligned with the assignment scope.
A fully reactive design could be introduced if throughput or scalability
requirements increase.


## Future Enhancements

### Resilience4j — Circuit Breaker + Retry +exponential backoff

Adding resilience patterns at this stage would introduce unnecessary complexity
given the assumption of stable in-house dependencies. If external API instability
is observed in production, this would be the first enhancement applied.

```java
// In BookingServiceImpl — add when external API instability is observed:
return drivingLicenseApi.getLicenseDetails(req)
    .transformDeferred(CircuitBreakerOperator.of(circuitBreaker))
    .transformDeferred(RetryOperator.of(retry))
    .onErrorMap(...)
    .block();
```

Trigger: > 1% failure rate or P99 latency > 2s on either external API.

### Connection Pool Tuning

The current WebClient configuration uses default connection pooling, which is sufficient
for the expected load of this service.

Under increased traffic or concurrent usage, connection pooling would be explicitly
configured to prevent resource exhaustion and improve throughput.

```java
// In ExternalApiConfig.buildWebClient() — add under load:
ConnectionProvider pool = ConnectionProvider.builder("http-pool")
    .maxConnections(50)
    .pendingAcquireTimeout(Duration.ofSeconds(10))
    .evictInBackground(Duration.ofSeconds(30))
    .build();
```

### Idempotency handling

Client can retry and duplicate booking is possible
