# VulnFollowUp

![Course](https://img.shields.io/badge/CFGS_2nd_DAM-Instituto_Nebrija-000000?style=for-the-badge)
[![CI/CD Pipeline](https://github.com/FabioRieker/proyectoIntermodular_DAM2/actions/workflows/ci.yml/badge.svg)](https://github.com/FabioRieker/proyectoIntermodular_DAM2/actions)

**VulnFollowUp is a platform for financial entities to register their IT assets, assess vulnerabilities
with the CVSS standard (v3.1 / v4.0), manage their remediation and monitor the risk of their ICT providers,
in line with the European DORA regulation.**

Intermodular project of the 2nd year of the Higher Vocational Training in Multiplatform Application
Development (DAM) at Instituto Nebrija.

---

## Architecture

| Component | Folder | Description | Stack |
| :--- | :--- | :--- | :--- |
| **Backend REST API** | `backend/` | JWT security with 3 roles, CVSS validation, background dependency scanner, concurrency control | `Java 21` `Spring Boot` `Maven` `JPA` |
| **Web client (SPA)** | `desktop-client/` | Login, vulnerabilities with combined filters, CVSS history, assets, ICT providers, audit launcher | `Ionic` `Angular` `TypeScript` |
| **Android app** | `android-app/` | Same code as the web client packaged with Capacitor, adapted to small screens with offline cache | `Ionic` `Capacitor` |
| **Database** | `database/` `data/` | PostgreSQL schema (Flyway migrations), JSON test data and audit target folder | `PostgreSQL 16` `JSON` |
| **CI/CD** | `.github/workflows/` | Build, tests, repository checks and Trivy security scan on every pull request | `GitHub Actions` `Docker` `Trivy` |

---

## How to run it locally

**Requirements:** Docker and Node.js 20.19 or newer (Java 21 only if you run the backend from the IDE).

```bash
# 1. Database + backend (the image already includes Trivy) -> http://localhost:8080
docker compose --profile app up -d --build

# 2. Web client -> http://localhost:4200
cd desktop-client
npm install
npm start
```

To develop the backend from the IDE instead, start only the database with `docker compose up -d`
and run `./mvnw spring-boot:run` inside `backend/`.

### Test users (local environment only)

| Role | Email | Permissions |
| :--- | :--- | :--- |
| ADMIN | `admin@vulnfollowup.local` | Everything |
| ANALYST | `analyst@vulnfollowup.local` | Create vulnerabilities and launch audits |
| VIEWER | `viewer@vulnfollowup.local` | Read only |

---

## Repository structure

```text
├── .github/workflows/   # CI/CD pipeline and Trivy scan
├── android-app/         # Android project generated with Capacitor (PMDM)
├── api/                 # REST contract documentation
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
└── docker-compose.yml   # Local PostgreSQL 16
```

## Team

| Member | Area |
| :--- | :--- |
| Member 1 (Lead) | DevSecOps, security, concurrency and processes |
| Member 2 | Database, CVSS logic and ICT providers |
| Member 3 | Web and Android clients, English and business model |
