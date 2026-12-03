# PulseFit — Free Persistent Deployment Guide (Render Free + TiDB Cloud Starter)

This guide documents how to run **PulseFit** in production at **$0 cost with no credit card**, using **Render Free** (Docker web service hosting the Tomcat 10.1 WAR) and **TiDB Cloud Starter** (managed MySQL-compatible persistent database).

> [!IMPORTANT]
> **Database compatibility note:** TiDB Cloud Starter is a distributed SQL database that speaks the **MySQL 8.0 wire protocol** over TLS (port `4000`). It is **not** Oracle MySQL, although PulseFit's JDBC queries, enums, foreign keys, pessimistic row locks (`SELECT ... FOR UPDATE`), `ONLY_FULL_GROUP_BY` aggregations, and schema migrations are verified to align with TiDB MySQL 8.0 compatibility.

---

## 1. Free-Tier Platform Summary & Constraints

| Component | Platform | Cost & Card Requirement | Operational Limits to Know |
|---|---|---|---|
| **App Hosting** | Render Free Web Service (`runtime: docker`) | $0/month, no credit card required | 750 free instance hours/month, 512 MB RAM / 0.1 vCPU, HTTPS included; spins down after 15 min idle (~30–60 s cold start) |
| **Database** | TiDB Cloud Starter | $0/month, no credit card required | Up to 5 Starter clusters, 5 GiB storage + 50M Request Units/month per cluster, TLS port `4000`, `AUTO_INCREMENT` IDs are unique but non-sequential |
| **CI Pipeline** | GitHub Actions (`ubuntu-latest`) | Free for public repositories | Builds and tests every push/PR to `main`, `master`, and `feature/**`, verifying `target/ROOT.war` |

*(Note: Aiven's legacy free MySQL tier has been retired, so TiDB Cloud Starter is the selected no-card persistent MySQL-compatible target.)*

---

## 2. Production Security Rules

- **Never fall back to H2 in production:** Set `APP_ENV=production` and `DB_ALLOW_H2_FALLBACK=false`. If `DB_URL`, `DB_USER`, or `DB_PASSWORD` is missing or unreachable, `DBConnectionManager` fails closed and `/health` reports HTTP `503`.
- **No default admin accounts in production:** Only execute [`database/schema.sql`](../database/schema.sql) and baseline reference [`database/seed.sql`](../database/seed.sql). **Do not** run `database/seed.dev.sql` in production.
- **No committed secrets:** Credentials live only in Render's encrypted Environment settings (`sync: false` in `render.yaml`). Never commit `.env` or `src/main/resources/db.properties` with real passwords.
- **HTTPS-only session cookies:** Keep `COOKIE_SECURE=true` behind Render's TLS termination so `JSESSIONID` carries `HttpOnly`, `Secure`, and `SameSite=Lax`.

---

## 3. Environment Variables Reference

| Variable | Production Value | Purpose |
|---|---|---|
| `APP_ENV` | `production` | Enables strict config checks, HSTS/cookie flags, and disables dev seeding |
| `DB_ALLOW_H2_FALLBACK` | `false` | Disables embedded in-memory H2 fallback when external DB fails |
| `COOKIE_SECURE` | `true` | Marks session cookie `Secure` behind Render's HTTPS reverse proxy |
| `DB_URL` | `jdbc:mysql://<host>:4000/<db>?sslMode=VERIFY_IDENTITY&enabledTLSProtocols=TLSv1.2,TLSv1.3&useUnicode=true&characterEncoding=UTF-8&serverTimezone=UTC` | TiDB Cloud Starter JDBC TLS connection string |
| `DB_USER` | `<tidb_username>` | Cluster username from TiDB Cloud Connect modal |
| `DB_PASSWORD` | `<tidb_password>` | Generated cluster password (secret; never commit) |
| `DB_DRIVER` | `com.mysql.cj.jdbc.Driver` | Optional override (defaults to MySQL Connector/J) |
| `DB_POOL_MAX_SIZE` | `5` | Conserves RAM on Render Free (512 MB) and DB connections |
| `DB_POOL_MIN_IDLE` | `1` | Keeps one warm pooled connection |

---

## 4. Database Setup (TiDB Cloud Starter)

1. Create a **TiDB Cloud Starter** cluster in the region closest to your Render service (for example AWS `us-east-1` or `eu-central-1` / `ap-southeast-1`) and set a strong SQL password.
2. Open **Connect** in TiDB Cloud and copy the host, port (`4000`), and username. Ensure TLS CA verification (`sslMode=VERIFY_IDENTITY&enabledTLSProtocols=TLSv1.2,TLSv1.3`) is enabled in `DB_URL`.
3. Create the schema and baseline reference data using a MySQL client (or TiDB Cloud SQL Editor):
   1. Run [`database/schema.sql`](../database/schema.sql) (creates `fitness_tracker_db`, tables, foreign keys, `CHECK` constraints, and indexes).
   2. Run [`database/seed.sql`](../database/seed.sql) (inserts reference workout categories, public baseline challenges, and default `app_settings` — **zero** user or admin credentials).
   3. Register your first user through `/register`, then promote an administrator via SQL if needed:
      ```sql
      UPDATE users SET role = 'ADMIN' WHERE email = 'your-admin@example.com';
      ```
4. If upgrading an older `fitness_tracker_db` instance cleanly without dropping tables, apply [`database/migrations/V1__initial_schema.sql`](../database/migrations/V1__initial_schema.sql) and [`database/migrations/V2__constraints_and_indexes.sql`](../database/migrations/V2__constraints_and_indexes.sql) in order.

---

## 5. Application Deployment (Render Free)

The repository includes [`Dockerfile`](../Dockerfile), [`.dockerignore`](../.dockerignore), and [`render.yaml`](../render.yaml) preconfigured for Render Free:

1. [`Dockerfile`](../Dockerfile) runs `mvn clean package -B` (compiling and executing all JUnit 5 tests), copies only `target/ROOT.war` into `tomcat:10.1-jdk17-temurin`, runs Tomcat as non-root user `pulsefit`, sizes JVM heap safely with `-XX:MaxRAMPercentage=75.0`, binds Render's dynamic `$PORT`, and launches `exec catalina.sh run` for clean SIGTERM pool/audit shutdown.
2. [`render.yaml`](../render.yaml) configures:
   - `runtime: docker`
   - `plan: free`
   - `healthCheckPath: /health`
   - `APP_ENV=production`, `DB_ALLOW_H2_FALLBACK=false`, `COOKIE_SECURE=true`
   - Placeholder secret keys `DB_URL`, `DB_USER`, `DB_PASSWORD` (`sync: false`)
3. Connect the repository via **Render -> New -> Blueprint** (or **New -> Web Service** using Docker), supply the three `DB_*` secrets, and deploy.

---

## 6. Post-Deploy Verification Checklist

1. `GET https://<your-app>.onrender.com/health` returns HTTP `200` JSON with `"status": "UP"` and `"database": "UP"`.
2. `GET /` renders the PulseFit landing page cleanly without console/CSP errors.
3. Register a new account via `/register`, log in via `/login`, create a workout/goal, join a challenge, reload the page, and verify persistence in TiDB Cloud.
4. Verify a `USER` session receives `403` on `/admin/dashboard`.
5. Verify unauthenticated `GET /logout` or missing-CSRF `POST /logout` is rejected (`405` / `403`), and form-based CSRF `POST /logout` terminates the session cleanly.

---

## 7. Local Docker & Development Commands

Build and run the exact production container locally (requires Docker Desktop / Engine installed locally):

```bash
docker build -t pulsefit:local .
docker run --rm -p 8080:8080 \
  -e PORT=8080 \
  -e APP_ENV=production \
  -e DB_ALLOW_H2_FALLBACK=false \
  -e COOKIE_SECURE=false \
  -e DB_URL="jdbc:mysql://host.docker.internal:3306/fitness_tracker_db?serverTimezone=UTC&characterEncoding=UTF-8" \
  -e DB_USER="fitness_app" \
  -e DB_PASSWORD="your-local-password" \
  pulsefit:local
```

For quick local development without MySQL installed, leave `APP_ENV=development` (default): `DBConnectionManager` falls back to embedded in-memory H2 seeded with development sample records so you can run Tomcat immediately via `mvn clean package` or `run-server.ps1`.
