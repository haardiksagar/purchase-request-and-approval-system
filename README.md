# StrainX Biotech — Purchase Request & Approval System

Internal lab procurement portal built with **Spring Boot 4.2 (Java 21, Maven)**, **PostgreSQL 16 + Flyway**, and **React 19 + TypeScript + Tailwind CSS**. Supports server-side INR pricing, a guarded 2-stage approval state machine, AI-assisted natural-language request drafting, Tally CSV export, and stale-approval alerts.

![StrainX PR Portal Screenshot](docs/screenshot.png)

---

## Prerequisites

- **Java 21** (JDK)
- **Docker** & **Docker Compose** (for PostgreSQL + Testcontainers)
- **Node.js 20+** (`npm` or `pnpm`)
- *(Optional for AI auto-fill)* An OpenRouter, Gemini, or local Ollama API key

---

## Quick Start (Fresh Clone)

### 1. Start PostgreSQL
```bash
docker compose up -d
```

### 2. Run the Backend (Spring Boot + Flyway)
```bash
cd backend
# Optional: set AI_API_KEY / AI_BASE_URL / AI_MODEL for /api/ai/parse-request
./mvnw spring-boot:run
```
Flyway automatically creates the schema, seeds 4 users + 8 INR biotech products + 2 historical requests (`ORDERED` and `REJECTED`), and Hibernate boots with `ddl-auto: validate`.

### 3. Run the Frontend (Vite + React 19)
```bash
cd frontend
npm install
npm run dev
```
Open `http://localhost:5173`. All `/api/*` requests are proxied to `http://localhost:8080`.

### 4. Run the Integration Test Suite (17 Tests + Context Load)
```bash
cd backend
./mvnw test
```
Runs 10 state-machine tests, 4 authorization tests, 2 validation tests, and 1 mocked AI parser test against a shared PostgreSQL Testcontainer.

---

## Seeded Test Accounts

Password for all accounts: `password`

| Role | Email | Name | Capabilities |
| :--- | :--- | :--- | :--- |
| `EMPLOYEE` | `employee@strainx.test` | Aarav Mehta | Draft & submit requests, AI auto-fill, view own requests |
| `MANAGER` | `manager@strainx.test` | Dr. Priya Nair | Approve/reject direct reports' `PENDING_MANAGER` requests |
| `MANAGER` | `manager2@strainx.test` | Dr. Vikram Rao | Second manager (used to verify manager-of-record `403` check) |
| `PROCUREMENT` | `procurement@strainx.test` | Rohan Kulkarni | Approve/reject `PENDING_PROCUREMENT`, mark `ORDERED` with PO#, export Tally CSV |

---

## Workflow State Machine (6-Row Transition Table)

Status changes are enforced exclusively through `purchaseRequest.apply(Action)` backed by an immutable transition map, optimistic locking (`@Version`), and a guarded `@Modifying` SQL `UPDATE ... WHERE decision = 'PENDING'` query.

| Current Status | Action | Next Status | Allowed Role |
| :--- | :--- | :--- | :--- |
| `DRAFT` | `SUBMIT` | `PENDING_MANAGER` | Requester (`EMPLOYEE` / `MANAGER`) |
| `PENDING_MANAGER` | `APPROVE` | `PENDING_PROCUREMENT` | Requester's Manager of Record |
| `PENDING_MANAGER` | `REJECT` | `REJECTED` | Requester's Manager of Record |
| `PENDING_PROCUREMENT` | `APPROVE` | `APPROVED` | `PROCUREMENT` |
| `PENDING_PROCUREMENT` | `REJECT` | `REJECTED` | `PROCUREMENT` |
| `APPROVED` | `ORDER` | `ORDERED` | `PROCUREMENT` |

Any transition outside this table returns `409 Conflict` (`INVALID_TRANSITION`), and a duplicate approval returns `409 Conflict` (`DUPLICATE_DECISION`).

---

## API `curl` Examples

### 1. Log in and save the session cookie
```bash
curl -i -c cookies.txt -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"employee@strainx.test","password":"password"}'
```

### 2. Create a purchase request (server computes INR totals)
```bash
curl -b cookies.txt -X POST http://localhost:8080/api/requests \
  -H "Content-Type: application/json" \
  -d '{
    "justification": "Need Taq polymerase and pipette tips for Q3 PCR validation batch",
    "submit": true,
    "items": [
      {"productId": 1, "quantity": 2},
      {"productId": 3, "quantity": 1}
    ]
  }'
```

### 3. Download Tally-ready CSV (Procurement only)
```bash
curl -c proc.txt -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"procurement@strainx.test","password":"password"}'

curl -b proc.txt "http://localhost:8080/api/requests/export?status=ORDERED"
```

---

## Security & CSRF Trade-off Note

This application uses stateful `JSESSIONID` session cookies for authentication, with Spring Security's CSRF protection disabled on `/api/**` (`csrf.ignoringRequestMatchers("/api/**")`) to keep `curl` testing and single-page app prototyping friction-free behind Vite's same-origin proxy.

**Production trade-off:** Disabling CSRF with cookie-based auth exposes state-changing endpoints to cross-site request forgery if cookies are sent on cross-site requests. Before deploying to production, we would either:
1. Re-enable Spring Security's `CookieCsrfTokenRepository.withHttpOnlyFalse()` and send the `X-XSRF-TOKEN` header from `api.ts`, and/or
2. Enforce `SameSite=Lax` (or `Strict`) + `Secure` + `HttpOnly` session cookies in `application.yml`.
