# ClaimSphere
An insurance claims workflow demonstration built with Java 21, Spring Boot, Angular and relational persistence.

## What works in this release
- Three demo user roles: customer, claims officer and administrator.
- BCrypt password hashes, signed JWT authentication, role-based authorization and resource ownership checks.
- Customer policy selection, claim submission, incident and coverage validation.
- Supporting PDF/JPEG/PNG upload and authenticated download. Local storage, file size and signature checks.
- Claims review, admin approval, rejection and a simulated settlement with idempotency protection.
- Transactional status changes, pessimistic locking around approval and settlement, cumulative coverage limits and append-only audit events through application endpoints.
- Explainable rule-based claim risk triage (not a trained model).
- Responsive Angular workspace with dashboard, filters, policy cards, details and action forms.
- OpenAPI UI, health endpoint, JUnit risk unit tests and workflow integration test sources, GitHub Actions CI.
- H2 for simple local setup, or PostgreSQL via Docker Compose.

**Scope:** This is a portfolio modular-monolith MVP; it does not connect to an insurer or bank and does not process real money. It is not a certified insurance system. No Kafka, Redis, microservices gateway, external AI, email notifications, object storage, payment provider, live deployment or production security hardening is implemented. Those are roadmap items.

## Prerequisites
Install Java JDK 21, Apache Maven 3.9+, and Node.js 22 LTS (with npm). Docker is optional. Run commands from the extracted `claimsphere` directory.

### Quick start — no Docker required
Terminal 1 (PowerShell or Bash):
```sh
cd server
mvn spring-boot:run
```
The server runs on http://localhost:8080; the first run creates a demo H2 database and accounts.

Terminal 2, from the project root:
```sh
cd client
npm install
npm start
```
Open http://localhost:4200. Angular CLI forwards /api requests to the backend. Keep both terminals running.

Swagger UI: http://localhost:8080/swagger-ui/index.html
Health: http://localhost:8080/actuator/health

### Demo login
| Role | Email | Password |
| --- | --- | --- |
| Customer | customer@claimsphere.demo | Demo@12345 |
| Claims officer | officer@claimsphere.demo | Demo@12345 |
| Administrator | admin@claimsphere.demo | Demo@12345 |

Use the appropriate quick-fill button on the login screen. Accounts are seeded only for local demos. Access tokens are stored in memory; refreshing the browser requires a new login.

### PostgreSQL mode
From the project root:
```sh
docker compose up -d
cd server
mvn spring-boot:run -Dspring-boot.run.profiles=postgres
```
If using PowerShell, quote the Maven argument:
```powershell
mvn spring-boot:run "-Dspring-boot.run.profiles=postgres"
```
Default local credentials match compose.yml; set DB_URL, DB_USER and DB_PASSWORD as environment variables to change them. The .env.example is documentation, not automatically loaded by Spring Boot.

### Guided workflow
1. Sign in as customer; open Policies and create a claim against an existing policy. Use today's date, a modest amount (e.g. INR 15,000) and a description with at least 10 characters.
2. Upload a harmless sample PDF or image under 5 MB.
3. Sign out; sign in as officer. Open Claims and start review with a note.
4. Sign out; sign in as admin. Open the claim and approve it with a note.
5. Simulate settlement. The payment reference starts with SIM-. No external transfer occurs.
6. Sign in as customer again; check the updated status, timeline and settlement.

## Architecture
```mermaid
flowchart LR
  A[Angular SPA] --> B[Spring Boot REST API]
  B --> C[JWT Security]
  C --> D[Claim and Policy Service]
  C --> E[Document Service]
  D --> F[(H2 or PostgreSQL)]
  D --> G[Rule-based Risk Engine]
  E --> H[Local file storage]
  E --> F
  D --> I[Audit and settlement records]
  I --> F
```

Claim state machine:
```mermaid
stateDiagram-v2
  [*] --> SUBMITTED
  SUBMITTED --> UNDER_REVIEW
  UNDER_REVIEW --> APPROVED
  UNDER_REVIEW --> REJECTED
  APPROVED --> SETTLED
  SETTLED --> [*]
  REJECTED --> [*]
```
Approval requires an admin, a supporting document, and remaining coverage. Officers can begin review and reject. Customers can only access and upload to their own eligible claims. Settlement requires an administrator and a unique idempotency key.

## API
All protected endpoints require Authorization: Bearer <token>.

| Method | Route | Access |
| --- | --- | --- |
| POST | /api/auth/login | Public |
| GET | /api/policies | Signed in; owner-scoped for customers |
| GET | /api/dashboard | Signed in; owner-scoped for customers |
| GET | /api/claims | Signed in; owner-scoped for customers |
| POST | /api/claims | Customer |
| GET | /api/claims/{id} | Claim owner or staff |
| PATCH | /api/claims/{id}/status | Officer/admin; approval admin-only |
| POST | /api/claims/{id}/documents | Customer, own open claim |
| GET | /api/claims/{id}/documents/{docId} | Claim owner or staff |
| POST | /api/claims/{id}/settle | Admin, Idempotency-Key required |

## Data model
- app_users: identities and roles
- policies: customer ID, coverage and validity
- claims: policy/customer IDs, status, monetary amount and timestamps
- claim_documents: metadata and opaque storage key
- claim_audit: workflow history
- settlements: unique claim ID, unique idempotency key, simulated payment reference

## Testing and build
```sh
cd server
mvn test
mvn package
```
```sh
cd client
npm install
npm run typecheck
npm run build
```
CI runs these checks on GitHub. Use Node 22 LTS for Angular 19.
The source package includes the tests and CI configuration. Dependency installation and complete builds must be verified on your machine or in CI.

## GitHub
Create a new empty repository named claimsphere-java-fullstack. From the extracted root:
```sh
git init
git add .
git commit -m "Initial ClaimSphere insurance workflow MVP"
git branch -M main
git remote add origin https://github.com/YOUR_USERNAME/claimsphere-java-fullstack.git
git push -u origin main
```
Replace YOUR_USERNAME. After pushing, check the Actions tab and fix any failing builds before describing the project as tested.

## Production-readiness roadmap
1. Managed identity/OAuth2, onboarding, account administration, rate limiting, secret management, stronger token lifecycle and security review.
2. Flyway migrations and strict DB constraints, PostgreSQL integration tests, transactional outbox and replay.
3. Object storage, antivirus/document content scanning, retention/deletion policy and private audit access.
4. Extract notification and document-processing workers; Kafka for events; Redis only with measured need.
5. Spring AI or another vetted model for document extraction and human-reviewed summaries; measured evaluation and bias safeguards.
6. Add real-time notifications, observability, immutable audit storage, deployment manifests and a payment sandbox with reconciliation.

Local demo credentials and the default JWT secret are unsafe for public deployment. Disable demo seeding and replace all credentials before sharing an instance. Do not enter actual medical, financial or personally identifying information.
