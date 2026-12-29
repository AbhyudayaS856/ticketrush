# 🎟️ TicketRush

A backend for booking seats at college events, built with **Java 25, Spring Boot 4 and PostgreSQL**.

Students browse events, hold seats, pay, and get a QR-code ticket that organisers scan at the gate. The focus of the project is **correctness under concurrency**: when hundreds of students try to book the last few seats at the same moment, no seat is ever sold twice and no ticket is ever admitted twice. Every guarantee is backed by an automated test.

## Highlights

- **No double-booking under load.** Reproduced a real race condition (10 of 100 simultaneous requests booked the same seat), fixed it with pessimistic row locking, and proved the fix with a 100-thread test (exactly 1 succeeds).
- **Seat holds that expire.** Seats are held for 5 minutes while the user pays; a scheduled job releases unpaid holds automatically.
- **Idempotent payments.** Retrying a payment with the same `Idempotency-Key` returns the original result instead of charging twice.
- **Unguessable QR tickets** (128-bit `SecureRandom` codes) and **single-use gate check-in**, proven with a 50-gate concurrency test.
- **4.6× higher throughput** on the hottest read endpoint with a short-lived cache, measured with k6.
- **Token-bucket rate limiting** on login, sign-up and booking (`429` with `Retry-After`).
- **JWT authentication** with student / organiser roles, BCrypt password hashing.
- **Flyway migrations**, **Swagger docs**, and **one-command startup with Docker Compose**.

## Results

### Concurrency tests

| Scenario | Before fix | After fix |
|---|---|---|
| 100 students book the **same seat** at the same instant | **10** bookings succeeded ❌ | **1** succeeded, 99 rejected ✅ |
| 50 gates scan the **same ticket** at the same instant | — | **1** admitted, 49 refused ✅ |

Why 10? Spring's default database connection pool has 10 connections, so 10 transactions ran truly in parallel and all read the seat as `AVAILABLE` before any of them saved `BOOKED` (a classic *check-then-act* race).

### Load test (k6, 50 virtual users, 30 s, seat map of 200 seats)

| Metric | No cache | With cache | Change |
|---|---|---|---|
| Requests / second | 1,171 | **5,379** | **4.6×** |
| Average latency | 39.2 ms | **8.2 ms** | 4.8× faster |
| p95 latency | 104 ms | **18.2 ms** | 5.7× faster |
| Errors | 0% | 0% | |

The cache only serves *reads* (event lists, seat maps) for up to 5 seconds. Booking decisions always read the database with a row lock, so stale cached data can never cause a double booking: the worst case is a user picking a seat that was just taken and getting `409 Conflict`.

## How it works

```mermaid
flowchart LR
    Client -->|HTTP + JWT| RL[Rate limit filter]
    RL --> SEC[Spring Security<br/>JWT + roles]
    SEC --> C[Controllers]
    C --> S[Services<br/>business rules + transactions]
    S --> CACHE[(Caffeine cache<br/>reads only)]
    S --> R[Repositories<br/>Spring Data JPA]
    R --> DB[(PostgreSQL<br/>schema by Flyway)]
    JOB[Hold expiry job<br/>every 30 s] --> S
```

### Booking lifecycle

```mermaid
stateDiagram-v2
    [*] --> PENDING_PAYMENT: book (seats HELD, 5 min)
    PENDING_PAYMENT --> CONFIRMED: pay (seats BOOKED, tickets issued)
    PENDING_PAYMENT --> EXPIRED: hold runs out (seats released)
    PENDING_PAYMENT --> CANCELLED: cancel (seats released)
    CONFIRMED --> CANCELLED: cancel (seats released, tickets cancelled)
```

### Key design decisions

- **Pessimistic locking (`SELECT … FOR UPDATE`)** for seats, bookings and tickets. Chosen over optimistic locking because "many buyers, few seats" means frequent collisions, where queueing is simpler and fairer than retrying. Seats are always locked **in id order**, so two overlapping multi-seat bookings can't deadlock.
- **Lock and re-check** in the expiry job: between finding an expired hold and releasing it, the user might have just paid, so the job locks the row and checks again.
- **Cancelled bookings are kept**, not deleted, so history survives (needed for refunds). A snapshot of seat labels is stored on the booking.
- **"Not found" instead of "forbidden"** when touching someone else's booking or ticket, so ids of other users' data aren't revealed.
- **Same error for wrong email and wrong password** at login, so attackers can't discover which emails are registered.
- **Errors follow RFC 9457** (`ProblemDetail`), including field-level validation errors.
- **Flyway owns the schema**; Hibernate only validates it. Learned the hard way: `ddl-auto=update` silently left an outdated check constraint that rejected a new enum value.

## API overview

Interactive docs: **`/swagger-ui.html`** (use the **Authorize** button with a token from login).

| Method | Endpoint | Who |
|---|---|---|
| POST | `/api/auth/register` | Anyone |
| POST | `/api/auth/login` | Anyone |
| GET | `/api/users/me` | Logged in |
| GET | `/api/events`, `/api/events/{id}`, `/api/events/{id}/seats` | Anyone |
| POST | `/api/events` | Organiser |
| POST | `/api/bookings` | Logged in |
| GET | `/api/bookings/my` | Logged in |
| POST | `/api/bookings/{id}/pay` (header `Idempotency-Key`) | Owner |
| POST | `/api/bookings/{id}/cancel` | Owner |
| GET | `/api/tickets/my` | Logged in |
| GET | `/api/tickets/{code}/qr` (PNG) | Owner |
| POST | `/api/checkin` | Organiser |

## Tech stack

Java 25 · Spring Boot 4.2 · Spring Security 7 (JWT, HS256) · Spring Data JPA / Hibernate 7 · PostgreSQL · Flyway · Caffeine · ZXing (QR codes) · springdoc-openapi (Swagger) · JUnit · k6 · Docker Compose

## Run it

### With Docker (easiest)

```bash
git clone https://github.com/AbhyudayaS856/ticketrush.git
cd ticketrush
cp .env.example .env        # then edit .env: set DB_PASSWORD and JWT_SECRET
docker compose up --build
```

Open **http://localhost:8081/swagger-ui.html**. Flyway creates the schema automatically.

`JWT_SECRET` must be a Base64 key of at least 32 bytes. One way to generate it:

```bash
openssl rand -base64 32
```

### Locally (for development)

1. Install Java 25 and PostgreSQL, and create two databases: `ticketrush` and `ticketrush_test`.
2. Set the environment variables `DB_PASSWORD` and `JWT_SECRET`.
3. Run `./mvnw spring-boot:run` and open **http://localhost:8080/swagger-ui.html**.

### Tests

```bash
./mvnw test
```

Tests run against the `ticketrush_test` database (Flyway builds it) and need `DB_PASSWORD` set. They include the booking and gate concurrency tests and the hold-expiry test.

### Load test

```bash
k6 run load-tests/seat-map.js
```

## Limitations and future work

Being honest about trade-offs:

- **Anyone can sign up as an organiser.** A real system would need admin approval.
- **Payments are simulated.** The idempotent flow is in place; the next step is calling a real gateway (e.g. Razorpay) with the same idempotency key.
- **Cache and rate limits are per server.** With several app instances, both should move to **Redis** so they're shared.
- **Rate limits are keyed by IP.** Behind a load balancer, the real client IP should come from a trusted `X-Forwarded-For` header, and logged-in users could be limited per user id.
- **Tests use a local PostgreSQL.** Testcontainers would make them fully self-contained.

## Author

**Abhyudaya S** · [github.com/AbhyudayaS856](https://github.com/AbhyudayaS856)