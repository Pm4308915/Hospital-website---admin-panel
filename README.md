<<<<<<< HEAD
# Shreya Hospital Ghaziabad — Modern Healthcare Web Platform (Java)

NABH Accredited & CGHS Empanelled Multi-Speciality Hospital in Shalimar Garden Ext-I, Ghaziabad.  
Built with pure Java SE (`com.sun.net.httpserver.HttpServer`) — **Zero external JAR or Maven dependencies required.**

---

## 🚀 Quick Start Guide (Kaise Run Karein)

### 1. Server Start Karein:
Folder open karein aur `run.bat` par double-click karein:
```cmd
cd "C:\Users\pm430\.gemini\antigravity\scratch\shreya 2"
run.bat
```

### 2. Website Access Karein:
- **Public Website**: [http://localhost:8080/](http://localhost:8080/)
- **Admin Login Portal**: [http://localhost:8080/admin](http://localhost:8080/admin) *(ya `http://localhost:8080/admin/login.html`)*
- **Admin Dashboard**: [http://localhost:8080/admin/dashboard.html](http://localhost:8080/admin/dashboard.html)

### 3. Default Admin Credentials:
- **Username**: `admin`
- **Password**: `shreya@2026` *(ya `ShreyaAdmin@2026`)*

---

## 🗺️ Project Editing Map (Kaha Kya Edit Karna Hai)

Agar aapko website ka koi bhi text, photo, doctor, ya setting badalni ho, toh ye map follow karein:

| Aapko Kya Badlna Hai? | Kaunsi File Edit Karni Hai? | Kaise Edit Karein? |
| :--- | :--- | :--- |
| **Hospital Phone, Email, Address, Emergency No.** | `web/data/hospital_info.json` | JSON text change karein (Auto hot-reload, bina server restart ke update ho jata hai) |
| **Doctors ki List, OPD Timings, Qualification** | `web/data/doctors.json` | JSON mein doctor ka naam, timings, photo path edit karein (ya Admin Dashboard se karein) |
| **Specialties & Key Treatments / Procedures** | `web/data/specialties.json` | Department name, description aur procedures list edit karein |
| **Facilities (ICU, OT, CT Scan, Pharmacy, Ambulance)** | `web/data/facilities.json` | Facility title, description aur image badlein |
| **TPA / Cashless Insurance Companies List** | `web/data/panels.json` | TPA, insurance aur corporate panel names add/remove karein |
| **Website Colors, Fonts, Header Style, Buttons** | `web/css/styles.css` | CSS variables (`--primary`, `--accent`, `--secondary`) change karein |
| **Navigation Menu (Header)** | `web/partials/header.html` | Menu links ya buttons change karein |
| **Website Footer (Contact, Links, Social Icons)** | `web/partials/footer.html` | Footer text aur social links edit karein |
| **Homepage Banners, Hero Text, Action Strip** | `web/index.html` | HTML text badlein |
| **About Us Page (Mission, Vision, Director)** | `web/about.html` | Mission, Vision aur Hospital history text badlein |
| **Online Appointment Booking Form** | `web/appointment.html` | Form inputs aur wizard steps edit karein |
| **Contact Us Page & Google Maps** | `web/contact.html` | Contact form aur map iframe edit karein |
| **Hospital Images & Doctor Photos** | `web/images/` | New photo yahan copy karein aur JSON mein filename de dein |

---

## 🛠️ Admin Dashboard Editing Guide (Admin Panel Kaise Edit Karein)

Admin panel **`web/admin/`** folder mein situated hai:

```text
web/admin/
├── login.html        # Admin login page ka HTML & layout
├── dashboard.html    # Main dashboard (embedded modern CSS + sidebar, stat cards, tables, forms)
├── admin.css         # External admin stylesheet (backup/shared styles)
├── admin.js          # Table search, dynamic stats, delete appointment/doctor, CSV export, logout & API calls
└── index.html        # /admin request ko login.html par auto-redirect karta hai
```

### 1. Agar Admin Login Page Edit Karna Ho (`web/admin/login.html`):
- **Logo ya Title Badlna**: `<h1>Shreya Hospital</h1>` aur logo image path badlein.
- **Form Layout**: Username aur password input fields login form section mein hain.

### 2. Agar Dashboard ka Design / Tabs Edit Karne Ho (`web/admin/dashboard.html`):
- **Colors & Styling (`<style>` block, lines 12–915)**: `:root` CSS variables (`--primary`, `--accent`, `--danger`, `--sidebar-width`) aur `.sidebar`, `.stat-card`, `.btn-delete` classes se design customize karein.
- **Sidebar Tabs (`<aside class="sidebar">`)**: `Dashboard`, `Appointments`, `Inquiries`, `Doctors`, `Specialties`, `Panels`, `Settings` links hain. Naya tab add karne ke liye `<a class="nav-item" data-section="...">` add karein.
- **Stats Cards (`.stats-grid`)**: 6 stat cards hain (`Appointments`, `Inquiries`, `Doctors`, `Specialties`, `TPA Partners`, `Insurers`).
- **Appointments Table (`#sec-appointments`)**: Columns mein `Token`, `Patient`, `Phone`, `Specialty`, `Doctor`, `Date`, `Slot`, `Status`, aur `Actions` (Delete button) shamil hain.
- **Doctor Add Form (`#addDoctorCard` / `#addDoctorForm`)**: Naye doctor ko add karne ka expandable form hai.
- **Hospital Settings Form (`#settingsForm`)**: Hospital details update karne aur admin password change karne ka form hai.

### 3. Agar Admin ki Functionality / JavaScript Edit Karni Ho (`web/admin/admin.js`):
- `loadDashboardData()`: Dashboard open hote hi stats aur recent appointments load karta hai.
- `loadAppointments()`: Appointments table fill karta hai (har row mein Delete button ke sath).
- `deleteAppointment(i)`: Confirmation dialog ke baad `DELETE /admin/api/appointments/<token>` call karke appointment permanently delete karta hai.
- `loadContacts()`: Inquiries table fill karta hai.
- `loadDoctors()` / `handleAddDoctor()` / `deleteDoctor()`: Doctor directory load, add, aur delete karta hai.
- `exportCSV(type)`: Appointments aur inquiries ko Excel CSV format mein download karta hai.
- `handleChangePassword()`: Naya password save karta hai.

### 4. Admin Password Kahan Store Hota Hai?
- File: `private/admin.properties`
- Example:
  ```properties
  admin.username=admin
  admin.password=shreya@2026
  ```
- *Note: `private/` folder security ke liye HTTP par kabhi expose nahi hota.*

### 5. Admin Backend APIs (`src/com/shreya/hospital/handler/AdminHandler.java`):
- `POST /admin/api/login` / `POST /admin/api/logout` / `GET /admin/api/check` — Session auth (8-hour Bearer token)
- `GET /admin/api/appointments` — Sabhi appointments list
- `DELETE /admin/api/appointments/<token>` — Appointment delete (`HospitalData.deleteAppointment()`)
- `GET /admin/api/contacts` & `DELETE /admin/api/contacts/<id>` — Patient inquiries list & delete (`HospitalData.deleteInquiry()`)
- `GET /admin/api/stats` — Live dashboard statistics
- `POST /admin/api/doctors` & `DELETE /admin/api/doctors` — Doctor add / remove
- `POST /admin/api/settings` — Hospital info aur admin password update

> **Important:** Agar aap Java files (`src/`) mein koi change karte hain, toh `build.bat` (ya `javac`) se recompile karke server (`run.bat`) ko **restart** zaroor karein.

---

## 🔗 Clean URLs Explanation (URL mein `.html` kyo show hota hai?)

### Pehle `.html` kyo aata tha?
Traditional websites mein web pages physical files hoti hain (jaise `about.html`, `doctors.html`). Jab aap link par click karte the toh browser us file ka exact naam show karta tha:
- `http://localhost:8080/about.html`
- `http://localhost:8080/doctors.html`
- `http://localhost:8080/index.html`

### Ab Clean URLs Support Add Ho Gaya Hai!
Humne `StaticFileHandler.java` aur `header.html` ko update kar diya hai:
1. **Modern Clean URLs** (Bina `.html` ke):
   - Home: `http://localhost:8080/`
   - About: `http://localhost:8080/about`
   - Doctors: `http://localhost:8080/doctors`
   - Specialties: `http://localhost:8080/specialties`
   - Facilities: `http://localhost:8080/facilities`
   - Panels: `http://localhost:8080/panels`
   - Book OPD: `http://localhost:8080/appointment`
   - Contact: `http://localhost:8080/contact`
   - Admin Login: `http://localhost:8080/admin`
2. **Backward Compatibility**: Agar koi purana link ya direct `.html` likhega (e.g. `/about.html`), tab bhi page bilkul perfectly khulega! Dono tarike fully supported hain.

---

## 📂 Complete Folder Structure

```text
shreya 2/
├── build.bat                         # Java code compile karne ke liye
├── run.bat                           # Server start karne ka Windows batch file
├── run.sh                            # Linux / Mac launcher
├── test_admin.py                     # Admin panel automated test script
├── test_server.py                    # Complete server automated test suite
├── private/                          # PRIVATE (Direct browser access blocked)
│   ├── appointments.log              # Sabhi OPD bookings (JSON Lines format)
│   ├── inquiries.log                 # Sabhi contact inquiries
│   └── admin.properties              # Admin login credentials
├── src/com/shreya/hospital/          # Java Backend Source Code
│   ├── HospitalServer.java           # Main HTTP server entrypoint
│   ├── util/JsonParser.java          # Zero-dependency fast JSON parser
│   ├── model/HospitalData.java       # Data loader, hot-reloading, token generation & record deletion
│   └── handler/
│       ├── StaticFileHandler.java    # HTML/CSS/JS file server & Clean URL resolver
│       ├── ApiHandler.java           # Public REST APIs (/api/doctors, /api/appointments)
│       └── AdminHandler.java         # Admin REST APIs (/admin/api/login, stats, appointments/contacts delete, doctors, settings)
└── web/                              # PUBLIC Web Assets
    ├── partials/                     # Reusable components (header, footer, topbar)
    ├── data/                         # hospital_info, doctors, specialties, facilities, panels JSONs
    ├── css/                          # styles.css (Global design system)
    ├── js/                           # app.js (Search, booking wizard, mobile nav)
    ├── images/                       # Hospital photos, doctor icons, logo
    ├── admin/                        # Dedicated Staff Admin Panel
    │   ├── login.html                # Admin login screen
    │   ├── dashboard.html            # Admin dashboard screen
    │   ├── admin.css                 # Admin styling
    │   └── admin.js                  # Admin client-side logic
    └── *.html                        # index, about, specialties, doctors, facilities, panels, appointment, contact, privacy, 404
```

---

## 🧪 Testing & Verification

Project mein 2 automated test suites built-in hain:

1. **Admin Panel Test**:
   ```cmd
   python test_admin.py
   ```
   *(13 out of 13 tests PASSED: login, tokens, stats, appointments, unauthorized blocks, logout)*

2. **Full Server Test**:
   ```cmd
   python test_server.py
   ```
   *(All tests PASSED: compilation, partials SSR, hot-reload, appointment tokens, clean URLs, and rate limiters)*
=======
# Hospital-website---admin-panel
>>>>>>> 29cb22c86edbfc620533f55fff960df35c652ebd
