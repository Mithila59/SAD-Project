# Run updated ThreadTrace

1. Back up your current project and database.
2. In VS Code PowerShell terminal set your local DB password:
   `$env:DB_PASSWORD="your_postgres_password"`
3. Set strong local demo passwords:
   `$env:TT_ADMIN_PASSWORD="your_admin_password"`
   `$env:TT_BRAND_PASSWORD="your_brand_password"`
   `$env:TT_AUDITOR_PASSWORD="your_auditor_password"`
4. Run `.\mvnw.cmd clean spring-boot:run`.
5. Open `http://localhost:8080/` and sign in as `admin`.
6. Public passport: `http://localhost:8080/p/CARTON-001`.
7. QR image: `http://localhost:8080/qr/CARTON-001`.
8. API health: `http://localhost:8080/api/health`.

Protected API requests require HTTP Basic credentials. Example:
`curl -u admin:YOUR_PASSWORD http://localhost:8080/api/dashboard/summary`

Keep evidence files in the configured non-public evidence directory. Do not publish passwords.
