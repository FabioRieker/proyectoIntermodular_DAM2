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
| **Android app** | `android-app/` | In progress: same code as the web client, packaged with Capacitor | `Ionic` `Capacitor` |
| **Database** | `database/` `data/` | PostgreSQL schema (Flyway migrations), JSON test data and audit target folder | `PostgreSQL 16` `JSON` |
| **CI/CD** | `.github/workflows/` | Build, tests and Trivy scan on every pull request; Docker images published from `main` | `GitHub Actions` `Docker` `Trivy` |

---

## How to run it locally

**Requirements:** Docker. You only need Java 21 and Node.js 20.19 or newer for development.

```bash
# 1. Start the database, the backend and the web client
docker compose --profile app up -d --build

# 2. Load the sample data (only the first time)
sh api/cargar-datos.sh http://localhost:4200
```

Open <http://localhost:4200> and log in with one of the test users.

If port 8080 is already in use, choose another one for the backend:
`BACKEND_PORT=8090 docker compose --profile app up -d --build`

The scanner works without an API key, but it is faster with one. You can set it in the `NVD_API_KEY`
environment variable before starting the containers.

### Development

Stop the containers first (`docker compose --profile app down`), because they use the same ports.

```bash
# Database
docker compose up -d

# Backend -> http://localhost:8080
cd backend
./mvnw spring-boot:run

# Web client, in another terminal -> http://localhost:4200
cd desktop-client
npm install
npm start
```

To run the backend tests, use `./mvnw test` inside `backend/` with the database running and empty.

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
├── api/                 # API documentation, Postman collection and sample data script
├── backend/             # Spring Boot server (PSP + AD + SGE)
├── data/                # JSON test data and audit-target folder for the scanner
├── database/            # SQL checks; migrations live in backend/src/main/resources/db
├── desktop-client/      # Ionic + Angular web application (DI)
├── docs/                # Technical documentation per module
│   ├── ad/              # Entity-relationship diagram
│   ├── di/              # Wireframes, style guide (WCAG 2.1 AA) and screenshots
│   ├── digitalizacion/  # Digital transformation report (DORA)
│   ├── english/         # Bilingual glossary, executive summary and video script
│   ├── ipe/             # Meeting minutes, planning and business model
│   ├── sge/             # BPMN diagram of ICT provider management
│   └── sostenibilidad/  # Before/after measurements and SDGs
└── docker-compose.yml   # PostgreSQL 16, backend and web client
```

## Team

| Member | Area |
| :--- | :--- |
| Fabio Rieker (Lead) | DevSecOps, security, concurrency and processes |
| Ricardo Crespo | Database, CVSS logic and ICT providers |
| Guillermo Torres | Web and Android clients, English and business model |
