# ThreadTrace update status

## Added in this package
- Spring Security HTTP Basic and form login with ADMIN, BRAND and AUDITOR demo accounts.
- Public passport and QR routes; API routes require authentication.
- Local evidence file upload (PDF/PNG/JPG, maximum 10 MB).
- Recycled-content claim gate based on valid evidence found in lineage.
- QR code PNG endpoint.
- PostgreSQL trigger rejecting UPDATE/DELETE on lot_event.
- Emission factor configuration table.
- Health endpoint.

## Still required before claiming full FR1-FR10 / QA1-QA5 completion
1. Replace in-memory demo users with persistent user management and enforce brand-to-brand row-level scoping in every repository query.
2. Verify evidence certificate type, issuer, scope, dates and chain-of-custody; implement organic claims.
3. Implement true split-to-many operation and concurrency-safe lot consumption.
4. Implement mass-balance allocation and recycled content propagation by actual certified material mass.
5. Implement footprint allocation through splits/merges using configurable by-mass/by-piece strategies.
6. Implement RFC 4180 CSV and Excel import as Spring Batch jobs with durable row-level rejection reports.
7. Generate passport snapshots automatically, complete version retrieval, all required passport fields, ETags and offline cache behavior.
8. Add protected evidence download and MinIO storage adapter.
9. Benchmark QA1 on 200,000 lots / 2 million events; implement seeded QA2 tests, automated QA3 scan, QA4 throttled/offline cache test and QA5 configuration-only tests.
10. Event trigger prevents ordinary updates/deletes, but database owner can disable triggers; production permissions and independent backups are needed.

Demo account names: admin, brand-demo, auditor. Override passwords with TT_ADMIN_PASSWORD, TT_BRAND_PASSWORD, TT_AUDITOR_PASSWORD environment variables. Do not deploy default credentials.
