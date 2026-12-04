# Shreya Hospital Website & Dynamic CMS Admin Panel

Modern, database-driven hospital website and full Content Management System (CMS) for **Shreya Hospital (Ghaziabad)** — NABH Accredited & CGHS Empanelled Multi-Speciality Hospital.

---

## 1. Overview & Architecture

The platform has been modernized from a pure Java SE flat-file HTTP server to a layered **Spring Boot 3.2.2 + Spring Security + Spring Data JPA + Flyway + MySQL 8.0** application.

### Key Architectural Layers
- **Controllers** (`src/main/java/com/shreya/hospital/controller/`):
  - `PublicApiController` — Public REST APIs (`/api/**`)
  - `AdminAuthController` — Session-based authentication, CSRF, password change (`/admin/api/login`, `/logout`, `/me`, `/change-password`)
  - `AdminDashboardController` — Live database metrics & audit logs (`/admin/api/stats`, `/audit-logs`)
  - `AdminCmsController` — Full CMS CRUD for Doctors, Specialties, Departments, Services, Facilities, Panels, Homepage, Testimonials, Gallery, Website Pages, SEO, Hospital Settings, and Media Upload (`/admin/api/**`)
  - `AdminOperationsController` — Appointment & Inquiry management, CSV export, and Super Admin user management
- **Services** (`service/`): Transactional business logic, validation, slug management, CSV export, and secure file storage.
- **Repositories** (`repository/`): Spring Data JPA interfaces with parameterized JPQL queries.
- **Entities & DTOs** (`entity/`, `dto/`): Normalized relational entities separated from API DTOs with Jakarta Bean Validation.
- **Security** (`security/`):
  - Spring Security with BCrypt (strength 12) password hashing
  - Role-Based Access Control (`SUPER_ADMIN`, `ADMIN`, `CONTENT_MANAGER`, `APPOINTMENT_MANAGER`)
  - CSRF protection (`XSRF-TOKEN` cookie + `X-XSRF-TOKEN` header)
  - Login brute-force rate limiting & public form rate limiting
  - Restricted CORS (no wildcards), HttpOnly session cookies, and security headers
- **Migrations** (`src/main/resources/db/migration/V1__init_schema.sql`): Flyway schema migrations.
- **Frontend** (`web/`): Responsive public website (`web/js/cms.js`) + full CMS Admin Dashboard (`web/admin/`).

---

## 2. Prerequisites

- **Java**: JDK 17+ (tested on JDK 24 with `--release 17` and `-Dnet.bytebuddy.experimental=true`)
- **Maven**: Included via Maven Wrapper (`mvnw.cmd` / `mvnw`)
- **Database**: MySQL Server 8.0+

---

## 3. MySQL Database Setup

1. Ensure MySQL 8.0 is running on `localhost:3306`.
2. Connect to MySQL as `root` and create the database and application user:

```sql
CREATE DATABASE IF NOT EXISTS shreya_hospital
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'shreya_app'@'localhost'
  IDENTIFIED BY 'REPLACE_WITH_STRONG_PASSWORD';

GRANT ALL PRIVILEGES ON shreya_hospital.* TO 'shreya_app'@'localhost';
FLUSH PRIVILEGES;
```

---

## 4. Environment Configuration & Admin Setup

1. Run `setup.bat` (or copy `.env.example` to `.env`):
   ```cmd
   setup.bat
   ```
2. Edit `.env` and set:
   - `DB_URL` (default points to `localhost:3306/shreya_hospital`)
   - `DB_USERNAME` (`shreya_app`)
   - `DB_PASSWORD` (the password you created in MySQL)
   - `SHREYA_INIT_ADMIN_USER` (e.g. `admin`)
   - `SHREYA_INIT_ADMIN_PASSWORD` (set a strong initial password for first startup)
   - `APP_UPLOAD_DIR` (default `./uploads`)

> **Security Note:** On first startup, if `admin_users` is empty and `SHREYA_INIT_ADMIN_PASSWORD` is set, the application creates the initial `SUPER_ADMIN` user with a BCrypt-hashed password. Remove `SHREYA_INIT_ADMIN_PASSWORD` from `.env` after initial setup. Never commit `.env` to Git.

---

## 5. Starting & Stopping Locally (Windows)

- **Start**:
  ```cmd
  start.bat
  ```
  Or directly via Maven Wrapper:
  ```cmd
  mvnw.cmd spring-boot:run -Dspring-boot.run.jvmArguments="-Dnet.bytebuddy.experimental=true"
  ```
- **Stop**:
  ```cmd
  stop.bat
  ```

### Application URLs
- **Public Website**: `http://localhost:8080/`
- **Admin Login**: `http://localhost:8080/admin/login.html`
- **Admin Dashboard**: `http://localhost:8080/admin/dashboard.html`

---

## 6. Using the Dynamic CMS (No Code Edits Required)

Log in to the Admin Dashboard to manage all website content:
- **Doctors**: `Doctors` → Add/Edit/Delete/Disable doctors, upload profile photos, update qualifications, timings, and featured status.
- **Specialties**: `Specialties` → Add/Edit/Delete clinical specialties, upload images, edit descriptions and treatment procedures.
- **Services & Facilities**: `Services` / `Facilities` → Full CRUD with image uploads and homepage featuring.
- **Hospital Info & Branding**: `Hospital Settings` → Update hospital name, logo, About Us, mission, vision, address, helpline numbers, Google Maps URL, social links, and theme colors.
- **Homepage & Testimonials**: `Homepage Management` → Edit Hero heading, description, CTA buttons, announcement strip, and patient testimonials.
- **Gallery**: `Gallery` → Upload, categorize, reorder, and hide/show photos.
- **Website Pages & SEO**: `Website Pages` / `SEO Settings` → Edit page content, publish/unpublish pages, and manage `<title>`, meta descriptions, and Open Graph tags.

---

## 7. Image Upload Rules

- Allowed formats: **PNG, JPEG, GIF, WEBP** (validated by actual file magic bytes, not just file extension).
- Maximum file size: **5 MB**.
- Files are stored with generated UUID filenames in `APP_UPLOAD_DIR` (`./uploads/`), outside source/web directories, and served via `/uploads/**`.

---

## 8. Testing & Verification

Run the automated Spring Boot integration and security test suite:

```cmd
mvnw.cmd test
```

The test suite (`ShreyaHospitalIntegrationTest`) verifies:
- Flyway schema migration and JSON/log data preservation
- Public APIs (`/api/hospital`, `/api/doctors`, `/api/specialties`, `/api/facilities`, `/api/panels`, `/api/homepage`, `/api/pages/*`, `/api/seo/*`)
- Appointment booking validation and CSRF enforcement
- Admin authentication, BCrypt verification, removal of legacy hardcoded passwords, and RBAC role isolation
- Doctor & Specialty CRUD reflected on public APIs
- Magic-byte file upload validation

---

## 9. Troubleshooting

- **MySQL Access Denied**: Verify `DB_USERNAME` and `DB_PASSWORD` in `.env` match the MySQL user privileges.
- **`JAVA_HOME not found`**: Set `JAVA_HOME` to your JDK installation directory (e.g., `C:\Program Files\Java\jdk-24`).
- **Port 8080 already in use**: Run `stop.bat` or change `SERVER_PORT` in `.env`.
