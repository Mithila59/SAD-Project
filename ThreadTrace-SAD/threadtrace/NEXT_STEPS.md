# ThreadTrace - Updated Increment

This update extends the uploaded, already-running project. It does not replace its existing JDBC architecture.

## Added
- Facility and production-line registration APIs
- Evidence metadata registration and 30-day expiry query
- Process footprint recording and per-lot totals
- Passport snapshot version storage and history API
- Dashboard summary API and Thymeleaf admin dashboard
- Basic CSV lot import endpoint with rejected-row reasons
- Removed exact supplier address from the backward-trace result used by the public passport flow
- Database credentials moved to environment-variable placeholders

## Important setup
1. Open the project folder in VS Code.
2. Set your PostgreSQL password as an environment variable before running:
   PowerShell:
   `$env:DB_PASSWORD="your_actual_postgres_password"`
3. Keep your database name as `threadtrace_db`.
4. Run `.\mvnw.cmd spring-boot:run`.

Schema changes are additive (`CREATE TABLE IF NOT EXISTS`). Existing data is retained.

## New APIs
- `GET /api/dashboard/summary`
- `POST /api/facilities`
- `GET /api/facilities`
- `POST /api/production-lines`
- `POST /api/evidence`
- `GET /api/evidence/expiring?days=30`
- `GET /api/lots/{id}/evidence-status`
- `POST /api/footprints`
- `GET /api/footprints/{lotCode}`
- `POST /api/passports/versions`
- `GET /api/passports/{lotCode}/versions`
- `POST /api/imports/lots` (multipart field name: `file`)

### Example requests

Create a facility:
```json
{
  "partyId": 2,
  "name": "Rose Garments Main Factory",
  "type": "GARMENT_FACTORY",
  "identifier": "FAC-ASH-001",
  "location": "Ashulia, Bangladesh"
}
```

Register evidence metadata:
```json
{
  "partyId": 1,
  "lotId": null,
  "type": "GRS",
  "issuer": "Example Certification Body",
  "scope": "Recycled polyester fabric",
  "fileName": "grs-certificate.pdf",
  "storagePath": "evidence/grs-certificate.pdf",
  "validFrom": "2026-01-01",
  "validUntil": "2027-01-01"
}
```
Note: This endpoint registers metadata only. A secure evidence-file storage adapter and upload workflow are still required.

Record footprint:
```json
{
  "lotCode": "CARTON-001",
  "process": "PACK",
  "waterLiters": 0,
  "energyKwh": 12.5,
  "co2eKg": 4.2
}
```

Create a passport snapshot version:
```json
{
  "lotCode": "CARTON-001",
  "snapshotJson": "{\"material\":\"cotton\",\"recycledPct\":30}"
}
```

CSV format for lot import (header required):
`partyId,code,kind,quantity,unit,massKg,recycledPct`

## Remaining work (not yet complete)
- Full Spring Security authentication, role-based public/brand/auditor projections and tenant isolation
- Actual certificate file upload/storage, evidence-scope validation and automatic claim suppression
- True one-to-many lot split operation and configurable loss flag/block policies
- Correct lineage-wide mass balance and certified-content propagation across split/merge
- Footprint allocation through lineage by mass or piece count
- QR image generation, public JSON/HTML passport version retrieval and ETag/cache fallback
- Spring Batch job-based CSV/Excel processing (current CSV endpoint is a basic import, not Spring Batch)
- Database-level immutable event enforcement and robust hash-chain verification across all lots
- Automated QA1-QA5 load, privacy and seeded-defect tests

Do not describe the project as fully satisfying FR1-FR10 until these remaining items are implemented and tested.
