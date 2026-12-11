# VulnFollowUp

![Course](https://img.shields.io/badge/CFGS_2nd_DAM-Instituto_Nebrija-000000?style=for-the-badge)
[![CI/CD Pipeline](https://github.com/FabioRieker/proyectoIntermodular_DAM2/actions/workflows/ci.yml/badge.svg)](https://github.com/FabioRieker/proyectoIntermodular_DAM2/actions)

**VulnFollowUp is a platform for financial entities to register their IT assets, assess vulnerabilities
with the CVSS standard (v3.1), manage their remediation and monitor the risk of their ICT providers,
in line with the European DORA regulation.**

Intermodular project of the 2nd year of the Higher Vocational Training in Multiplatform Application
Development (DAM) at Instituto Nebrija.

---

## Architecture

| Component | Folder | Description | Stack |
| :--- | :--- | :--- | :--- |
| **Backend REST API** | `backend/` | JWT security with 3 roles, CVSS validation, remediation workflow, background dependency scanner and reports, concurrency control | `Java 21` `Spring Boot` `Maven` `JPA` |
| **Web client (SPA)** | `desktop-client/` | Login, vulnerabilities with combined filters, CVSS history, assets, ICT providers, audit launcher | `Ionic` `Angular` `TypeScript` |
| **Android app** | `android-app/` | Same code as the web client, packaged with Capacitor, with an offline mode | `Ionic` `Capacitor` |
| **Database** | `database/` `data/` | PostgreSQL schema (Flyway migrations), JSON test data and audit target folder | `PostgreSQL 16` `JSON` |
| **CI/CD** | `.github/workflows/` | Build, tests and Trivy scan on every pull request; Docker images published from `main` | `GitHub Actions` `Docker` `Trivy` |

---

## How to run it locally

**Requirements:** Git and Docker (started). Ports 4200, 8080 and 5432 must be free. Java 21 and
Node.js 20.19 or newer are only needed for development, HTTPS and the tests.

**On Windows**, run all the commands of this guide in **Git Bash** (installed with Git), not in
PowerShell or CMD.

```bash
# 1. Download the project
git clone https://github.com/FabioRieker/proyectoIntermodular_DAM2.git
cd proyectoIntermodular_DAM2

# 2. Start the database, the backend and the web client (the first time takes a few minutes)
docker compose --profile app up -d --build

# 3. Wait until the backend is ready: it ends when it shows {"status":"UP"}
until curl -sf http://localhost:4200/api/health; do sleep 2; done

# 4. Load the sample data (only the first time)
sh api/cargar-datos.sh http://localhost:4200
```

Step 4 must end with `{"imported":20}`. Then open <http://localhost:4200> and log in with one of
these users:

| Role | Email | Password |
| :--- | :--- | :--- |
| ADMIN | `admin@vulnfollowup.local` | `AdminSec2026!` |
| ANALYST | `analyst@vulnfollowup.local` | `AnalystSec2026!` |
| VIEWER | `viewer@vulnfollowup.local` | `ViewerSec2026!` |

To stop everything: `docker compose --profile app down` (the data is kept).

If something fails:

- **Port 8080 is already in use:** start with another one,
  `BACKEND_PORT=8090 docker compose --profile app up -d --build`
- **Step 3 does not end after two minutes:** look at the error with `docker logs vulnfollowup-backend`
- **`password authentication failed`:** the password in `.env` was changed after the database was
  created. Delete the database and start again from step 2:
  `docker compose --profile app down -v` (this erases the data)

The dependency scanner works without an API key, but it is faster with one. You can set it in the
`NVD_API_KEY` environment variable before starting the containers.

### Development

Stop the containers first (`docker compose --profile app down`), because they use the same ports.

```bash
# Database
docker compose up -d

# Backend -> http://localhost:8080
cd backend
./mvnw spring-boot:run

# Web client, in another terminal at the root of the repository -> http://localhost:4200
cd desktop-client
npm install
npm start
```

### Database: Flyway and the SQL scripts

The backend database must be empty only the first time you set it up. On that first start, Flyway
creates the tables, the roles and the test users (`backend/src/main/resources/db`). The
`vulnfollowup` database that `docker compose` creates is already empty, so you don't need to run any
script before starting the backend. Later starts reuse the same database, with its data and the
Flyway history.

`database/schema.sql`, `database/data.sql` and `database/comprobar.sql` are the SQL deliverable. They
let you review the data model with `psql`. Run them in that order on a separate empty database, never
on the one the backend uses. If the backend starts on a database created with these scripts, Flyway
stops with *"Found non-empty schema(s) "public" but no schema history table"*.
[`database/README.md`](database/README.md) explains both routes step by step.

### Configuration

**This step is optional:** the project works without a `.env` file, with development values. All the
credentials are read from environment variables and the repository never contains real ones.

To use your own values, copy the template and change them **before starting the database for the
first time**, because PostgreSQL saves the password when it creates the database:

```bash
cp .env.example .env
```

`docker compose` reads `.env` automatically. To use it when you start the backend from the terminal:

```bash
set -a; . ../.env; set +a      # inside backend/
```

### HTTPS (SSL)

The API runs over HTTPS with the `ssl` Spring profile and a self-signed certificate created with
`keytool` (included in the JDK, so Java 21 is needed). The certificate is not stored in the repository.
The database must be running.

```bash
# At the root of the repository
docker compose up -d
cd backend

# 1. Create the certificate (backend/certs/vulnfollowup.p12, valid for 365 days)
SSL_KEYSTORE_PASSWORD=your_password sh generar-certificado.sh

# 2. Start the backend with HTTPS -> https://localhost:8443
SPRING_PROFILES_ACTIVE=ssl SSL_KEYSTORE_PASSWORD=your_password ./mvnw spring-boot:run

# 3. Check it from another terminal (-k accepts the self-signed certificate)
curl -k https://localhost:8443/api/health
```

The browser and Postman will warn that the certificate is self-signed: this is expected in a local
environment. Inside `docker compose` the backend keeps HTTP, because only the web container (nginx)
talks to it through the internal Docker network.

---

## Tests

### Unit and integration tests (JUnit)

They need Java 21. The tests use their own empty database, so the sample data you load for the demo does not get in the
way. With the database container running (`docker compose up -d`), create it once:

```bash
docker exec vulnfollowup-db createdb -U vuln_admin vulnfollowup_test
```

Then run the tests against it (Flyway creates the tables on the first run):

```bash
cd backend
DB_URL=jdbc:postgresql://localhost:5432/vulnfollowup_test ./mvnw test
```

### Postman collection

`backend/tests/` contains the collection and the environment. They test the login with the three
roles, the JSON import (valid file and rollback of a file with errors), registering and filtering
assets and vulnerabilities, new CVSS assessments, the remediation workflow, and requests that must be
rejected (no token, wrong role, invalid data).

1. Start the backend with HTTPS (see above).
2. In Postman, import `vulnfollowup.postman_collection.json` and `vulnfollowup.postman_environment.json`
   and select the environment *VulnFollowUp local (HTTPS)*.
3. Turn off *SSL certificate verification* in the Postman settings (self-signed certificate).
4. Run the whole collection in order. Folder 2 loads the sample data from `data/`, so set the
   working directory to the root of the repository.

Or from another terminal, at the root of the repository, with Newman (it only needs Node.js):

```bash
npx newman run backend/tests/vulnfollowup.postman_collection.json \
  -e backend/tests/vulnfollowup.postman_environment.json --working-dir . -k
```

The result must be 41 requests and 49 assertions with 0 failures.

The collection can be run more than once: if the sample data is already loaded, the import requests
check that the duplicates are rejected.

### Test users (local environment only)

| Role | Email | Password | Permissions |
| :--- | :--- | :--- | :--- |
| ADMIN | `admin@vulnfollowup.local` | `AdminSec2026!` | Everything |
| ANALYST | `analyst@vulnfollowup.local` | `AnalystSec2026!` | Manage vulnerabilities, launch audits and create reports |
| VIEWER | `viewer@vulnfollowup.local` | `ViewerSec2026!` | Read only |

---

## Repository structure

```text
├── .github/workflows/   # CI/CD pipeline and Trivy scan
├── android-app/         # Android project generated with Capacitor (PMDM)
├── api/                 # REST API documentation and sample data script
├── backend/             # Spring Boot server (PSP + AD + SGE)
│   ├── generar-certificado.sh  # Self-signed SSL certificate for local HTTPS
│   └── tests/           # Postman collection and environment
├── data/                # JSON test data and audit-target folder for the scanner
├── database/            # SQL scripts (schema, sample data, checks); Flyway migrations live in backend/src/main/resources/db
├── desktop-client/      # Ionic + Angular web application (DI)
├── docs/                # Technical documentation per module
│   ├── ad/              # Entity-relationship diagram
│   ├── di/              # Wireframes, style guide (WCAG 2.1 AA) and screenshots
│   ├── english/         # Bilingual glossary, executive summary and video script
│   ├── ipe/             # Meeting minutes, planning and business model
│   ├── casos-uso/       # Use cases with their flow diagrams
│   ├── memoria/         # Project reports (PDF) and technology stack
│   ├── psp/             # Concurrency, processes, security (SSL/RBAC) and threat model
│   ├── sge/             # BPMN diagram of ICT provider management
│   ├── sostenibilidad/  # Before/after measurements and SDGs
│   └── ui/              # Static export of the Figma wireframes (PDF/PNG)
├── .env.example         # Configuration template (copy it to .env)
└── docker-compose.yml   # PostgreSQL 16, backend and web client
```

## UI/UX Design & Prototypes

- **Figma (read-only):** _link pending_
- **Offline copy:** [`docs/ui/`](docs/ui/) contains a static export of the wireframes (PDF and PNG), so
  they can be checked without a Figma account or an internet connection.

## Team

| Member | Area |
| :--- | :--- |
| Fabio Rieker (Lead) | DevSecOps, security, concurrency and processes |
| Ricardo Crespo | Database, CVSS logic and ICT providers |
| Guillermo Torres | Web and Android clients, English and business model |
