# PulseFit — Online Fitness Tracking Application

**Team:** General Coders  
**Stack:** Java 17 · Jakarta Servlet 6.0 · JSP 3.1 · JSTL 3.0 · Apache Tomcat 10.1+ · Maven · JDBC + HikariCP · MySQL 8+ / TiDB Cloud Starter (MySQL-compatible) · jBCrypt · Chart.js · JUnit 5

PulseFit is an enterprise-hardened Java web application built on a clean layered WAR architecture (`model`, `dao`, `service`, `servlet`, `filter`, `listener`, `util`) for logging workouts, automatically synchronizing fitness goals and challenges inside atomic JDBC transactions, tracking analytics, sharing community fitness guides, and administering platform operations.

---

## Key Capabilities

### Public & Authentication
- Cinematic dark-graphite & electric-lime landing experience with zero fabricated vanity telemetry
- Member registration and authentication (`jBCrypt` password hashing, session ID regeneration on login/password change, relative redirect validation)
- CSRF-enforced `POST /logout` (`GET` returns HTTP `405`)
- Explicit `APP_ENV=production` mode with zero hardcoded credentials in UI or production seeds

### Member Workspace
- **Dashboard (`/dashboard`):** Live workout, calorie, goal, challenge, and Chart.js activity summaries
- **Workouts (`/workouts`):** Full create, detail view, edit, delete, keyword/category/intensity/date filtering, sorting, and MET-based calorie estimation
- **Atomic Workout + Goal + Challenge Sync:** Logging a workout in `WorkoutServiceImpl` atomically updates active `WORKOUT_COUNT` / `CALORIES_BURNED` / `DURATION_MINUTES` goals and joined `IN_PROGRESS` challenges in a single JDBC transaction
- **Progress Analytics (`/workouts/progress`):** Daily duration trends and workout-category calorie breakdowns rendered via external CSP-safe Chart.js bindings
- **Fitness Goals (`/goals`):** Create, track, increment/adjust progress (`WORKOUT_COUNT`, `CALORIES_BURNED`, `DURATION_MINUTES`, `WEIGHT_TARGET`), and remove goals
- **Challenges (`/challenges`):** Browse challenges, join, leave, and inspect completion history
- **Insights & Community Guides (`/recommendations`, `/content/submit`):** Rule-based workout/goal recommendations plus authenticated member guide submissions routed into admin moderation
- **Profile (`/profile`):** Update body metrics/fitness level and rotate passwords with current-password verification

### Administrator Console
- **Admin Dashboard (`/admin/dashboard`):** Live user, workout, pending-content, challenge, and Chart.js platform metrics
- **Users (`/admin/users`):** Search, filter, activate/deactivate, and change roles (with self-demotion/self-deactivation protection)
- **Content Moderation (`/admin/content`):** Approve or reject guides with mandatory rejection-reason modal feedback
- **Challenges (`/admin/challenges`):** Create, edit, and delete platform challenges (`targetDays > 0`, validated dates)
- **Settings (`/admin/settings`):** Live toggle of `app.maintenance.mode`, `app.registration.enabled`, `app.max.workout.duration`, and `app.site.name`
- **Audit Log (`/admin/activity`):** Paginated, filterable activity trail backed by bounded-queue `AsyncAuditLogger` with batch shutdown draining

---

## Architecture & Security

```text
Browser ──► EncodingFilter (CSP / Security Headers / Charset)
        ──► AuthenticationFilter (Live ACTIVE status & maintenance gate)
        ──► AdminAuthorizationFilter (Live ADMIN + ACTIVE re-check on /admin/*)
        ──► Jakarta Servlets (Request validation & PRG redirects)
        ──► Service Layer (Business rules & multi-DAO JDBC transactions)
        ──► DAO Layer (PreparedStatements, pagination, strict user ownership)
        ──► HikariCP Pool ──► MySQL 8+ / TiDB Cloud Starter (or dev-only H2)
```

- **Strict XSS Protection:** All JSP user/DB outputs use `<c:out>` / `fn:escapeXml`; all interactive scripts live in [`assets/js/app.js`](src/main/webapp/assets/js/app.js) with strict Content Security Policy headers (`script-src 'self' https://cdn.jsdelivr.net`).
- **Health Probe:** `GET /health` returns JSON status (`200 UP` or `503 DEGRADED`) for container orchestrators and Render health checks.
- **Graceful Lifecycle:** `AppLifecycleListener` configures `HttpOnly`/`SameSite=Lax` session cookies, drains `AsyncAuditLogger`, and closes `DBConnectionManager` HikariCP pools cleanly on shutdown.

---

## Database & Environment Configuration

PulseFit targets **MySQL 8+** locally and **TiDB Cloud Starter** (distributed MySQL-compatible database over TLS port `4000`, **not** Oracle MySQL) for zero-cost persistent cloud deployment.

Copy [`.env.example`](.env.example) or [`src/main/resources/db.properties.example`](src/main/resources/db.properties.example) for local setup. **Never commit real passwords.**

| Environment Variable | Default (Dev) | Production Recommended | Notes |
|---|---|---|---|
| `APP_ENV` | `development` | `production` | Enables fail-closed DB & strict prod checks |
| `DB_ALLOW_H2_FALLBACK` | `true` (dev) | `false` | Must be `false` in production |
| `COOKIE_SECURE` | `false` (local HTTP) | `true` | Forces `Secure` flag behind HTTPS proxy |
| `DB_URL` | `jdbc:mysql://localhost:3306/...` | TiDB TLS port `4000` JDBC URL | See [`docs/DEPLOYMENT.md`](docs/DEPLOYMENT.md) |
| `DB_USER` | `root` | `<tidb_user>` | Supplied via secret store |
| `DB_PASSWORD` | _(empty)_ | `<tidb_password>` | Supplied via secret store |
| `DB_POOL_MAX_SIZE` | `5` | `5` | Tuned for 512 MB Render Free containers |
| `DB_POOL_MIN_IDLE` | `1` | `1` | Keeps pool lightweight |

### SQL Schema & Migrations
- [`database/schema.sql`](database/schema.sql) — Full relational schema, `CHECK` constraints, foreign keys, and query indexes
- [`database/migrations/V1__initial_schema.sql`](database/migrations/V1__initial_schema.sql) — Idempotent base tables
- [`database/migrations/V2__constraints_and_indexes.sql`](database/migrations/V2__constraints_and_indexes.sql) — Non-destructive constraint & index upgrades
- [`database/seed.sql`](database/seed.sql) — Production-safe baseline categories, baseline challenges, and `app_settings` (zero credentials)
- [`database/seed.dev.sql`](database/seed.dev.sql) — **Local development only** sample users and activity data (**never** execute in production)

---

## Build, Test & Local Run

### Prerequisites
- Java 17+ (`JAVA_HOME` configured)
- Maven 3.9+
- Apache Tomcat 10.1+ (for standalone WAR deployment)
- Optional locally: MySQL 8+ (if unavailable in `development` mode, embedded H2 fallback initializes automatically)

### Run Tests & Build WAR
```bash
mvn clean test
mvn clean package
```
Produces `target/ROOT.war` and runs **42 JUnit 5 tests** across DAO, service orchestration, atomic workout-goal-challenge sync, RBAC/CSRF/XSS/redirect security, `AsyncAuditLogger` draining, `/health`, and production fail-closed DB behavior.

### Run Locally on Tomcat 10.1
1. Copy `target/ROOT.war` into `<TOMCAT_HOME>/webapps/ROOT.war` (removing any stale `<TOMCAT_HOME>/webapps/ROOT` folder).
2. Run `<TOMCAT_HOME>/bin/catalina.bat run` (Windows) or `run-server.ps1` with `APP_ENV=development`.
3. Open `http://localhost:8080/` and verify `GET http://localhost:8080/health`.

---

## CI/CD & Cloud Deployment

- **CI Pipeline:** [`.github/workflows/maven.yml`](.github/workflows/maven.yml) runs `mvn clean test` and packages/verifies `target/ROOT.war` on pushes and PRs (`main`, `master`, `feature/**`).
- **Docker & Render Blueprint:** [`Dockerfile`](Dockerfile) builds and runs `target/ROOT.war` on Tomcat 10.1 as non-root user `pulsefit`; [`render.yaml`](render.yaml) targets **Render Free** (`plan: free`, `healthCheckPath: /health`).
- Full Render Free + TiDB Cloud Starter setup instructions and operational limits: **[`docs/DEPLOYMENT.md`](docs/DEPLOYMENT.md)**.

---

## Team

**General Coders**
