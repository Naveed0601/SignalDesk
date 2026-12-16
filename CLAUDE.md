# SignalDesk — Mentoring Handover

This file carries a system design mentoring session between chats and projects.
Read it fully before responding. Continue from **Section 10: Where we are right now**.
Last updated: 2026-12-16 (state of `main` at commit `8d5c09c`).

---

## 1. Who I am and how to teach me

- **Learner:** Mohd Abdul Naveed — Java Backend / Full Stack Developer (~1.8 years).
- **Baseline:** Java intermediate, Spring Boot beginner, system design beginner. 10–15 hours/week.
- **Goal:** become a backend engineer who can design, implement, explain, test and troubleshoot
  scalable distributed systems, and be interview-ready for product-company backend roles.

### Mentoring rules (keep these)
1. **Do not write complete implementations for me to copy.** I write the code. You guide, review,
   and point out architectural and programming mistakes. Small illustrative snippets, setup work
   (Docker, Maven `pom.xml`, config, moving files) are fine — and I may explicitly ask you to do setup.
2. Never introduce a technology without first explaining the problem it solves.
3. Finish one chapter before starting the next. No jumping ahead.
4. Challenge me with interview-style questions and real failure scenarios.
5. Review my code critically, as a senior engineer would.
6. If I insist on an approach you think is wrong, say why once, clearly, then respect my choice.

### What works for me
- **Small steps.** 1–2 questions at a time, not 8.
- **Worked example first, then a practice problem** with new numbers.
- **"Connects to" boxes:** e.g. "🔗 Connects to Chapter 1: same problem as revoked tokens in memory".
- **Use SignalDesk as the running example** for every concept.
- **Concrete pictures** (ASCII diagrams, tables).
- Reviews as tables: `# | file:line | problem | what happens | fix hint`, grouped by severity.
- When I say "I'm getting confused": slow down, restate the goal in one sentence, show the pattern
  with 2–3 examples, give one tiny task.
- English, plain wording, short sentences.

### Mistakes I tend to make (correct gently)
- Adding information not in the requirement (inventing "5 mins", changing 100 → 150).
- Answering for the wrong unit/period (per-year vs per-month; 1 year vs 2 years of storage).
- Comparing units instead of values. Using `%` to mean division (it is modulo in Java).
- Saying "instance has a rate limit" when the limit is per service in a shared store.
- Confusing **replication** (copies of the same data) with **sharding** (splitting data).
- Jumping ahead to tutorial code (e.g. copied a token bucket + gateway before finishing the
  fixed-window step). Make sure I can explain every line I commit.

---

## 2. Project overview — SignalDesk

**Intelligent Incident Management & Response Platform.** Monitored services send alerts;
SignalDesk groups related alerts into incidents, assigns engineers, tracks progress and escalates.

**Core engineering problem:** an outage storm (Payment Service sends 10,000 identical alerts in
5 minutes) must become **one incident**, not 10,000.

**Tech stack** (introduce each only when a real problem needs it): Java 17 (target 21+),
Spring Boot 4.x, PostgreSQL, Redis, Spring Cloud Gateway, Kafka (later), Docker, Flyway,
JUnit 5, Mockito, Testcontainers, Prometheus + Grafana. React frontend at the very end.

**Learning reference:** Alex Xu, *System Design Interview* Vol 1 & Vol 2, **in the book's chapter
order**. The PDFs are NOT in the repo (copyrighted — never commit them).
Vol 1: 1 Scale from Zero to Millions · 2 Back-of-the-Envelope · 3 Framework · 4 Rate Limiter ·
5 Consistent Hashing · 6 Key-Value Store · 7 Unique ID Generator · 8 URL Shortener · 9 Web Crawler ·
10 Notification System · 11 News Feed · 12 Chat · 13 Autocomplete · 14 YouTube · 15 Google Drive.
Especially relevant later: Vol 1 Ch 7 (IDs), Ch 10 (notifications), Vol 2 Distributed Message Queue,
Metrics Monitoring & Alerting, Payment System (idempotency).

---

## 3. Repository layout (on `main`)

Two separate Spring Boot projects. Their dependencies must stay separate.

```
SignalDesk/
├── backend/                     # WebMVC app, port 8080, Spring Boot 4.1.2
│   └── src/main/java/SignalDesk/SignalDesk/
│       Controller/  AlertController, AuthenticationController, UserController
│       DTO/         AlertRequestDTO, AlertResponseDTO, LoginRequestDTO, LoginResponseDTO,
│                    UserRegisterDTO, UserResponseDTO
│       Entity/      Alert, Users, RevokedToken
│       Repository/  AlertRepository, UserRepository, RevokedTokenRepository
│       Service/     AlertService, UserService, AuthenticationService,
│                    CustomUserDetailsService, TokenBlackListService
│       Security/    SecurityConfig
│       Util/        JwtService, JwtAuthenticationFilter
│       enums/       AlertStatus, Role, Severity
└── signaldesk/signaldesk/       # GATEWAY: WebFlux app, port 8000, Spring Boot 4.2.0
    └── src/main/java/signaldesk/gateway/
        SignaldeskApplication
        config/      GatewayConfig, RateLimiterProperties, RedisProperties
        controller/  StatusController
        filter/      TokenBucketRateLimiterFilter
        service/     RateLimiterService, RedisTokenBucketService
```

Target picture:
```
Alertmanager ──► gateway :8000 ─────────► backend :8080
                 (WebFlux)                 (WebMVC)
                 rate limit                JWT auth, AlertController /api/v1/alerts
                     │                          │
                     ▼                          ▼
                   Redis                     PostgreSQL
```

**Dependencies**
- backend: webmvc, security, data-jpa, postgresql, validation, jjwt 0.12.7, lombok,
  plus unused `amqp` and `websocket` starters (remove when convenient). No Spring Cloud, no Redis.
- gateway: Spring Cloud BOM **2026.0.0** (matches Boot 4.2.0),
  `spring-cloud-starter-gateway-server-webflux`, actuator, jedis 8.1.0 (blocking — to be replaced
  with `spring-boot-starter-data-redis-reactive`), lombok. No Spring Security (it blocked everything).
- Version rule learned: Spring Cloud 2025.1.x ↔ Boot 4.0.x/4.1.x; 2026.0.x ↔ Boot 4.2.x.
  Old artifact `spring-cloud-starter-gateway` (4.3.x) is for Boot 3 — don't use.
- Why two projects: Spring Cloud Gateway filters (`AbstractGatewayFilterFactory`) only run in a
  reactive (WebFlux) app. With webmvc on the classpath, Boot starts MVC and the gateway never runs.

**Backend features done:** registration, BCrypt, login, JWT generation/validation, JWT filter,
stateless security, logout via revoked tokens (SHA-256 hash in PostgreSQL with expiry),
`ROLE_` authorities, Long IDs, `Optional<Users>` lookup, DB unique constraints on users,
constructor injection, shared JWT secret, alert DTO validation (`@NotBlank`, `@Size`).
`POST /api/v1/alerts` → AlertController → AlertService → AlertRepository.save() → 201.

**Experiment done:** two backend instances (8080, 8081) on one PostgreSQL: JWT from 8080 works on
8081; alert created via 8081 persists. NOT yet proven: load balancing, failover, HA, replication.

---

## 4. Chapter 1 — Scale from Zero to Millions (COMPLETE in theory)

- App instances are disposable; state lives in the shared data tier.
- Crash before commit → request lost; client retry + LB recover it.
- DB crash → second app instance is a copy of the *code*, not the *data*. DB is the SPOF.
  Fix: primary–replica + automatic failover. Async = possible loss (lag); sync = slower writes.
- Crash after commit, before response → client retries → duplicate alert → idempotency keys later.
- Commit → 201 → crash is safe (PostgreSQL WAL). Reply success only after commit.
- Replication = availability + read scaling. Sharding = write/storage scaling.
  `id % N` reshuffles data when N changes → consistent hashing (Ch 5).
- LB spreads traffic + health checks/failover. A single LB is a SPOF.
- Logout is stateful → revoked tokens in a shared store. Different JWT secrets per instance → 401s.
- Local cache → stale data across instances → shared cache; writes must update/delete cache; TTL.

## 5. Chapter 2 — Back-of-the-Envelope Estimation (COMPLETE)

- Powers of two; latency (memory ~100 ns, DC round trip ~0.5 ms, disk seek ~10 ms);
  99.9% ≈ 43.8 min/month, 8.77 h/year.
- Method: assumptions → avg QPS (÷ ~100,000 s/day) → peak → storage. Label units. Round.
- SignalDesk: 500 companies × 50 services = 25,000 services; 2.5M alerts/day; ~25 QPS avg;
  ~50 peak; one storm 10,000/300 s ≈ 33/s; 10 storms ≈ 330/s; 2.5 GB/day; ~1 TB/year.
- Key insight: alert traffic is bursty and correlated — design for storms, not averages.

## 6. Chapter 3 — Framework (step 1 COMPLETE, step 2 PENDING)

4 steps: understand & scope (3–10 min) · high-level design + buy-in (10–15) ·
deep dive (10–25) · wrap up: bottlenecks, SPOFs, failures, 10× scale (3–5).

**Functional requirements**
1. Accept alerts via HTTP API (Prometheus Alertmanager, Grafana, custom scripts).
2. Group alerts with same service + same error type within 5 minutes into one incident.
3. Create an incident immediately for HIGH or CRITICAL alerts.
4. Store LOW alerts without creating an incident.
5. Notify on-call engineer by email and Slack when an incident is created (once per incident).
6. Escalate to the next engineer if not acknowledged within 15 minutes.
7. VIEWER: view incidents. 8. RESPONDER: view, acknowledge, resolve.
9. ADMIN: everything RESPONDER can + manage users. (Roles are cumulative.)

**Non-functional:** keep alerts 1 year · notify within 1 minute · 99.9% ingestion availability ·
330 alerts/s in storms today, ~1,000/s in one year · never lose an accepted alert.
~10,000 engineer users; alert ~1 KB typical, 10 KB max. Out of scope v1: multi-region, SMS.

**Trade-off:** NFR5 needs a durable DB write before replying; NFR4 needs storm throughput →
DB bottleneck → later: durable message queue (reply 202, process async). That is why Kafka exists.

## 7. Chapter 4 — Rate Limiter (IN PROGRESS)

**Covered:** placement (client/server/middleware/gateway), 5 algorithms (token bucket, leaking
bucket, fixed window, sliding window log, sliding window counter), Redis `INCR` + `EXPIRE`,
429 + `X-Ratelimit-*` / `Retry-After`, race conditions (atomic ops / Lua), synchronization
(central store).

**My answers so far:** "bursts of 50, average 100/min" → I said fixed window (wrong); correct is
**token bucket** (bucket size = burst, refill = average). Fixed-window edge: 100 at 12:00:59 +
100 at 12:01:01 = 200 in 2 s ✅. 429 does not violate NFR5; retry after 429 cannot duplicate ✅.

**Decisions:**
- Limit **per service** (not per IP: one Alertmanager IP carries many services; not global).
- Counters in **Redis** (shared), not per-instance HashMap (2 instances → 2× limit).
- Original plan: v1 fixed window in Redis → observe edge problem → v2 token bucket (Lua).
- **What actually happened:** I chose to build a token bucket in a **separate Spring Cloud
  Gateway** (my choice, after the trade-off was explained). Open consequence: a gateway filter
  can't easily read `serviceName` from the JSON body → need a header like `X-Service-Name`
  or accept per-IP limiting. Must be settled in the Chapter 3 step 2 design.

### Rate limiter bugs still open (in the gateway code — I fix these myself)

🔴 Breaks at runtime
| # | Where | Bug |
|---|---|---|
| 1 | `TokenBucketRateLimiterFilter.getClientId()` and `StatusController.getClientId()` | `xForwardFor == null && xForwardFor.isEmpty()` → NPE when missing; header never used when present. Should be "not null and not empty". |
| 2 | Filter, 429 body | `String.format("...%s...")` with no argument → exception → 500 instead of 429. |
| 3 | Filter | Headers added after `chain.filter()` (response already committed). Add before. |
| 6 | `GatewayConfig` | `.stripPrefix(1)` turns `/api/v1/alerts` into `/v1/alerts` → 404 at backend. Remove it. |
| — | `RedisTokenBucketService` | Jedis is blocking inside WebFlux → blocks event loop. Move to reactive Redis. |

Fixed already: #4 (`getAvailableCapacity` in StatusController), #5/#7 (WebFlux vs MVC — solved by
the separate gateway project).

🟠 Chapter 4 concept bugs
| # | Bug | Book concept |
|---|---|---|
| 8 | `refillTokens()` does GET → compute → SET; two instances overwrite each other's DECR → limit exceeded | Race condition → Lua script |
| 9 | Key is IP, decision was per `serviceName` | Key choice |
| 10 | Trusts `X-Forwarded-For` (client can spoof → bypass) | Identifying the client |
| 11 | No `EXPIRE` on keys → Redis grows forever | TTL |
| 12 | No `Retry-After` on 429 | Headers |
| 13 | 3 calls per request (isAllowed, getCapacity, getAvailableCapacity) → 6–8 round trips | One Lua call returns everything |

🟡 Small: refill loses leftover ms (`lastRefill = now`); `getHostName()` DNS lookup and different
key in StatusController; typo `isAllwoed`; `TOKEN_KEY_PREFIX` not static; typos `descremented`,
`LAST_REFIL`; `timeout` unused; `refillRate` unit (tokens/s) undocumented; `@Bean` inside
`RedisProperties` (move to `@Configuration`); `testOnReturn` extra PING.

**Fix order:** #6 stripPrefix → 1, 2, 3 → 12 Retry-After → 11 TTL → 8 + 13 with one Lua script →
reactive Redis → settle per-service key (#9/#10).

---

## 8. Codebase audit against Chapters 1–3 (done 2026-12-15)

| Concept | Status |
|---|---|
| Stateless web tier (JWT, `STATELESS`), shared secret, shared state in PostgreSQL/Redis | ✅ |
| Horizontal scaling | 🟡 code allows it; nothing in repo runs multiple instances |
| Load balancer, health checks for LB | ❌ (gateway has `/actuator/health` now) |
| DB replication / sharding | ❌ (single PostgreSQL = SPOF; sharding not needed at ~1 TB/yr) |
| Cache | 🟡 JWT filter does 2 DB queries per request (cache candidate) |
| Revoked-token cleanup of expired rows | ❌ |
| CDN | n/a until React frontend |
| Message queue | ❌ (amqp starter unused) |
| Logging, metrics, monitoring | ❌ |
| CI/CD, tests | ❌ (only `contextLoads`) |
| Flyway migrations | ❌ (`ddl-auto=update`) |
| Alert `createdAt`, indexes, 1-year retention | ❌ |
| FR2–FR6 (incidents, severity rules, notifications, escalation) | ❌ — no `Incident` entity yet |
| FR7–9 roles | ❌ `Role` enum is `USER, ADMIN`, needs VIEWER/RESPONDER/ADMIN; no `hasRole` rules |
| NFR5 idempotency key | ❌ |
| Chapter 3 step 2 high-level design | ❌ pending |

**Security:** `backend/src/main/resources/application.properties` contains the DB password and JWT
secret and is committed. Move to environment variables and rotate both.

### Other code review items still to verify
Login DTO validation · User response DTO never exposes password · JWT filter handles invalid /
expired / unknown-user tokens · consistent error responses (`@RestControllerAdvice`) · unit +
integration tests for auth and alert creation · RBAC rules.

---

## 9. Roadmap (in order)

1. Finish Chapter 4: fix rate-limiter bugs (order above), run gateway + backend + Redis end to end.
2. Chapter 3 step 2: draw SignalDesk high-level design (start with ~3 boxes; include gateway +
   Redis; decide the per-service key).
3. `docker-compose.yml`: PostgreSQL + Redis + 2 backend instances + nginx LB + gateway; kill one
   instance to prove Chapter 1.
4. Actuator in backend, Flyway, `createdAt` on Alert, indexes.
5. Features: incidents → notifications (Vol 1 Ch 10) → escalation; then Ch 5, 6, 7 …
6. Short Q&A summary at the end of every chapter for my notes.

---

## 10. Where we are right now

Open questions I have NOT answered yet (ask them again, one or two at a time):
1. **Task 1 (Redis by hand):** run `INCR` ×3, `GET`, `EXPIRE 60`, `TTL` (twice, 10 s apart) on key
   `ratelimit:payment:test` in `redis-cli`. What did `INCR` return and what would the limiter
   compare it to? What does `TTL` show, why does it decrease, what happens at 0?
2. Race condition: if 8080 and 8081 both read tokens at the same moment, what happens? Which
   Redis feature makes refill + decrement one atomic step? (Answer: Lua script.)
3. Write the correct `X-Forwarded-For` `if` condition; why is trusting that header dangerous?
4. Why doesn't adding more app instances remove the DB SPOF? (copy of code vs copy of data)
5. In WebFlux, what happens to other requests while one waits on a blocking Redis call?
6. With the gateway on :8000, what stops someone calling backend :8080 directly and skipping the
   rate limiter? (public vs private network)

**Next tiny task:** remove `.stripPrefix(1)` from `GatewayConfig`. Start Redis, backend (8080) and
gateway (8000). Send one alert to `http://localhost:8000/api/v1/alerts` and report the status code
(expect 201, or 401 without a JWT).

Optional cleanup: rename `signaldesk/signaldesk/` → `gateway/`, artifact `signaldesk-gateway`,
class `GatewayApplication`; add `.idea/` and `target/` to `.gitignore`.
