# VulnFollowUp REST API

Base URL: `https://localhost:8443` with the `ssl` profile (or `http://localhost:8080` without it). All bodies are JSON (UTF-8), except the two file imports.

- Postman collection and environment with automatic tests: `backend/tests/` (see the main README).
- `cargar-datos.sh`: loads the sample data from `data/`. Run it once with the backend started: `sh api/cargar-datos.sh`

## Authentication

```http
POST /api/auth/login
{"email": "analyst@vulnfollowup.local", "password": "AnalystSec2026!"}

200 OK
{"token": "eyJhbGciOi...", "role": "ANALYST", "expiresIn": 86400}
```

Send the token in every other request: `Authorization: Bearer <token>`. It expires after 24 hours.

Test users (local environment only): `admin@vulnfollowup.local` / `AdminSec2026!`,
`analyst@vulnfollowup.local` / `AnalystSec2026!`, `viewer@vulnfollowup.local` / `ViewerSec2026!`.

## Endpoints

| Method and path | Use | Roles |
|---|---|---|
| GET `/`, GET `/api/health` | Service information and status | Public |
| POST `/api/auth/login` | Get a token | Public |
| GET `/api/vulnerabilities` | List with filters and pages | All |
| GET `/api/vulnerabilities/{identifier}` | Detail with the CVSS history | All |
| POST `/api/vulnerabilities/{identifier}/assessments` | New CVSS assessment (keeps the history) | ADMIN, ANALYST |
| POST `/api/vulnerabilities` | Register a vulnerability | ADMIN, ANALYST |
| POST `/api/vulnerabilities/import` | Import a JSON file (field `file`) | ADMIN, ANALYST |
| PATCH `/api/vulnerabilities/{identifier}/status` | Change status, assignee, due date, evidence | ADMIN, ANALYST |
| GET `/api/vulnerabilities/{identifier}/events` | Remediation history | All |
| GET `/api/users/assignees` | Users who can be responsible for a case | ADMIN, ANALYST |
| GET `/api/dashboard/summary` | Totals by severity and status | All |
| GET `/api/assets` | Assets, with optional filters `type`, `environment`, `active`, `providerCode` | All |
| POST `/api/assets` | Register an asset | ADMIN, ANALYST |
| GET `/api/providers` | ICT providers | All |
| POST `/api/providers`, DELETE `/api/providers/{code}` | Register or delete a provider (409 if it has assets) | ADMIN |
| POST `/api/catalog/import` | Load providers and assets (fields `providers`, `assets`) | ADMIN |
| POST `/api/scans` | Start a dependency scan in the background | ADMIN, ANALYST |
| GET `/api/scans`, GET `/api/scans/{id}` | Scan status and findings | All |
| POST `/api/reports` | Generate the report of pending cases in the background | ADMIN, ANALYST |
| GET `/api/reports/{id}` | Report status | All |
| GET `/api/reports/{id}/csv`, GET `/api/reports/{id}/html` | Download the report | All |

### List vulnerabilities

All the parameters are optional and can be combined: `status`, `severity`, `assetCode`, `assigneeId`,
`minScore`, `maxScore`, `page` (from 0) and `size` (1 to 100, default 20).

```http
GET /api/vulnerabilities?severity=CRITICA&assetCode=AST-PAGOS&size=1

200 OK
{
  "content": [{"id": 1, "identifier": "VFU-IMP-0001", "title": "Discrepancia documentada en ...",
               "status": "ABIERTA", "assigneeId": null, "baseScore": 9.8, "severity": "CRITICA"}],
  "page": 0, "size": 1, "totalElements": 4, "totalPages": 4
}
```

- Status: `ABIERTA`, `PENDIENTE_DE_REMEDIACION`, `RESUELTA`, `CERRADA`.
- Severity: `NINGUNA`, `BAJA`, `MEDIA`, `ALTA`, `CRITICA`.

### Register a vulnerability

Every field is required. The score must match the vector, and only CVSS 3.1 is accepted for now.

```http
POST /api/vulnerabilities
{
  "identifier": "VFU-DOC-0001", "title": "SQL injection in the login",
  "description": "The user parameter is not escaped", "detectedOn": "2026-11-20",
  "assetCodes": ["AST-PORTAL"], "cvssVersion": "3.1",
  "cvssVector": "CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H", "baseScore": 9.8
}

201 Created
```

### Remediation

Read the detail first and send back its `version`. If another user changed the case in the meantime, the
answer is `409` and nothing is saved. Fields that are not sent do not change, and `"assigneeEmail": ""`
removes the assignee.

```http
PATCH /api/vulnerabilities/VFU-IMP-0001/status
{
  "version": 0, "status": "PENDIENTE_DE_REMEDIACION",
  "assigneeEmail": "analyst@vulnfollowup.local", "dueDate": "2027-01-15", "comment": "Patch planned"
}

200 OK   (the updated detail, with "version": 1)
```

| From | To |
|---|---|
| `ABIERTA` | `PENDIENTE_DE_REMEDIACION` |
| `PENDIENTE_DE_REMEDIACION` | `RESUELTA` (`evidence` is required) or back to `ABIERTA` |
| `RESUELTA` | `CERRADA`, or back to `PENDIENTE_DE_REMEDIACION` |
| `CERRADA` | Final status: the case cannot be changed |

### Dashboard

```http
GET /api/dashboard/summary

200 OK
{
  "total": 20, "pending": 20, "overdue": 0,
  "bySeverity": {"CRITICA": 4, "ALTA": 4, "MEDIA": 6, "BAJA": 3, "NINGUNA": 3},
  "byStatus": {"ABIERTA": 20, "PENDIENTE_DE_REMEDIACION": 0, "RESUELTA": 0, "CERRADA": 0}
}
```

### Scans and reports

Both work in the same way: the `POST` answers `202` with an `id`, and the client asks for the status every
2 or 3 seconds until it is `COMPLETADO` or `FALLIDO`.

- `POST /api/scans?assetCode=AST-PORTAL` saves the CVEs found as vulnerabilities of that asset. Without
  `assetCode` the results are only shown. A second scan at the same time gets a `409`.
- Without an `NVD_API_KEY` a scan takes about 2 minutes, because the NVD only allows 5 requests every 30 seconds.

## Errors

All the errors have the same format:

```json
{"status": 400, "error": "Bad Request", "message": "Activos inexistentes: NO-EXISTE", "path": "/api/vulnerabilities"}
```

| Code | Meaning |
|---|---|
| 400 | Invalid data. `message` explains the problem |
| 401 | No token, expired token or wrong credentials |
| 403 | The role does not have permission |
| 404 | Not found |
| 409 | Duplicated record, scan already running, or the case was changed by another user |
