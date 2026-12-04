import datetime
import http.cookiejar
import json
import os
import re
import shutil
import subprocess
import sys
import tempfile
import time
import urllib.error
import urllib.parse
import urllib.request

ROOT = os.path.dirname(os.path.abspath(__file__))
PORT = "8085"
BASE_URL = f"http://localhost:{PORT}"


def http_request(path, method="GET", data=None, headers=None, opener=None):
    req_headers = dict(headers or {})
    body = None
    if isinstance(data, dict):
        body = json.dumps(data).encode("utf-8")
        req_headers.setdefault("Content-Type", "application/json")
    elif isinstance(data, str):
        body = data.encode("utf-8")
    elif isinstance(data, bytes):
        body = data

    req = urllib.request.Request(BASE_URL + path, data=body, headers=req_headers, method=method)
    open_fn = opener.open if opener else urllib.request.urlopen
    try:
        with open_fn(req) as resp:
            return resp.status, dict(resp.headers), resp.read().decode("utf-8", errors="replace")
    except urllib.error.HTTPError as err:
        return err.code, dict(err.headers), err.read().decode("utf-8", errors="replace")


def next_weekday(target_weekday):
    # Monday=0 .. Sunday=6
    d = datetime.date.today()
    while d.weekday() != target_weekday:
        d += datetime.timedelta(days=1)
    return d


def main():
    print("Testing Shreya Hospital Java Web Server...")

    compile_cmd = [
        "javac", "-encoding", "UTF-8", "-d", "bin",
        "src/com/shreya/hospital/util/JsonParser.java",
        "src/com/shreya/hospital/model/HospitalData.java",
        "src/com/shreya/hospital/handler/StaticFileHandler.java",
        "src/com/shreya/hospital/handler/ApiHandler.java",
        "src/com/shreya/hospital/handler/AdminHandler.java",
        "src/com/shreya/hospital/HospitalServer.java",
    ]
    res = subprocess.run(compile_cmd, cwd=ROOT, capture_output=True, text=True)
    if res.returncode != 0:
        print("Compilation failed:\n", res.stderr)
        sys.exit(1)
    print("[PASS] Java compilation succeeded")

    temp_dir = tempfile.mkdtemp(prefix="shreya_test_")
    temp_private = os.path.join(temp_dir, "private")
    os.makedirs(temp_private, exist_ok=True)
    shutil.copyfile(os.path.join(ROOT, "private", "appointments.log"), os.path.join(temp_private, "appointments.log"))
    shutil.copyfile(os.path.join(ROOT, "private", "admin.properties"), os.path.join(temp_private, "admin.properties"))

    # Run from temp_dir (a different CWD!) with explicit web and private paths to verify path bug fix
    proc = subprocess.Popen(
        [
            "java", "-cp", os.path.join(ROOT, "bin"),
            "com.shreya.hospital.HospitalServer",
            PORT, os.path.join(ROOT, "web"), temp_private
        ],
        cwd=temp_dir,
        stdout=subprocess.PIPE,
        stderr=subprocess.PIPE,
        text=True,
    )

    time.sleep(1.5)
    try:
        # 1. Verify all public HTML pages, partials, active menu, OG tags, placeholders, SSR
        pages = [
            ("/", "Home", ["SHREYA HOSPITAL", "Dr. Anshul Sharma", "og:title"]),
            ("/about.html", "About Us", ["Institutional Profile", "og:title"]),
            ("/specialties.html", "Specialties", ["General &amp; Internal Medicine", "Orthopaedics", "og:title"]),
            ("/doctors.html", "Doctors &amp; OPD", ["Specialist Doctors", "og:title"]),
            ("/facilities.html", "Facilities", ["Multi-Slice CT", "Automated Pathology", "og:title"]),
            ("/panels.html", "Cashless Panels", ["panels-corporate-grid", "og:title"]),
            ("/appointment.html", None, ["appt-consent", "privacy.html", "og:title"]),
            ("/contact.html", "Contact", ["contact-consent", "privacy.html", "og:title"]),
            ("/privacy.html", None, ["DPDP", "Privacy Policy", "og:title"]),
        ]
        for path, active_label, expected_tokens in pages:
            status, _, html = http_request(path)
            assert status == 200, f"Expected 200 for {path}, got {status}"
            assert not re.search(r"\{\{[a-zA-Z0-9_:.-]+\}\}", html), f"Unresolved placeholder in {path}"
            assert "Dr. Example Kumar" not in html, f"Example doctor leaked into {path}"
            assert "40+" not in html, f"Hardcoded 40+ found in {path}"
            for tok in expected_tokens:
                assert tok in html, f"Missing '{tok}' in {path}"
            if active_label:
                assert f'class="nav-link active">{active_label}</a>' in html, f"Active nav link not set for {path}"
        print("[PASS] Partials, active links, placeholders, OG tags, and SSR checks passed")

        # 2. Verify SEO files & Security restrictions
        status, _, robots = http_request("/robots.txt")
        assert status == 200 and "Disallow: /admin" in robots
        status, _, sitemap = http_request("/sitemap.xml")
        assert status == 200 and "<urlset" in sitemap and "privacy.html" in sitemap

        for blocked in ["/data/appointments.log", "/partials/header.html", "/../private/admin.properties", "/../../pom.xml"]:
            st, _, _ = http_request(blocked)
            assert st in (403, 404), f"Expected 403/404 for {blocked}, got {st}"

        # Create a temporary disallowed extension file inside web/ to verify unknown extensions return 403
        temp_bad_ext = os.path.join(ROOT, "web", "temp_probe.log")
        with open(temp_bad_ext, "w", encoding="utf-8") as f:
            f.write("secret")
        try:
            st, _, _ = http_request("/temp_probe.log")
            assert st == 403, f"Expected 403 for unknown extension .log, got {st}"
        finally:
            os.remove(temp_bad_ext)
        print("[PASS] SEO files and StaticFileHandler security checks passed")

        # 3. Verify Doctors, Stats, and Hot-Reload
        st, _, docs_raw = http_request("/api/doctors")
        assert st == 200
        docs = json.loads(docs_raw)
        assert len(docs) == 16, f"Expected 16 doctors, got {len(docs)}"
        assert all(d["id"] != "dr-example-kumar" for d in docs)

        st, _, stats_raw = http_request("/api/stats")
        stats = json.loads(stats_raw)
        assert st == 200 and stats["doctors"] == 16

        # Hot reload doctors.json test (touch mtime without changing contents permanently)
        docs_file = os.path.join(ROOT, "web", "data", "doctors.json")
        orig_bytes = open(docs_file, "rb").read()
        try:
            modified_docs = json.loads(orig_bytes.decode("utf-8"))
            modified_docs[0]["experience"] = "15+ Years"
            with open(docs_file, "w", encoding="utf-8") as fw:
                json.dump(modified_docs, fw, indent=2)
            time.sleep(0.2)
            st, _, reloaded_raw = http_request("/api/doctors")
            reloaded = json.loads(reloaded_raw)
            assert reloaded[0]["experience"] == "15+ Years", "Hot reload did not pick up doctors.json edit"
        finally:
            with open(docs_file, "wb") as fw:
                fw.write(orig_bytes)
            time.sleep(0.2)
        print("[PASS] Doctors API, stats API, and lastModified hot-reload passed")

        # 4. Appointment validation, doctor slot/day enforcement, escaped quotes, genderAge, unique tokens
        sat = next_weekday(5).isoformat()
        tue = next_weekday(1).isoformat()
        past_date = (datetime.date.today() - datetime.timedelta(days=2)).isoformat()

        invalid_cases = [
            # Bad phone
            ({"patientName": "Test User", "phone": "12345", "specialty": "orthopaedics", "doctorId": "dr-anshul-sharma",
              "date": sat, "timeSlot": "Evening (05:00 PM - 09:00 PM)", "consent": True}, 400, "phone"),
            # Past date
            ({"patientName": "Test User", "phone": "9876543210", "specialty": "orthopaedics", "doctorId": "dr-anshul-sharma",
              "date": past_date, "timeSlot": "Evening (05:00 PM - 09:00 PM)", "consent": True}, 400, "past date"),
            # Notes too long
            ({"patientName": "Test User", "phone": "9876543210", "specialty": "orthopaedics", "doctorId": "dr-anshul-sharma",
              "date": sat, "timeSlot": "Evening (05:00 PM - 09:00 PM)", "notes": "x" * 501, "consent": True}, 400, "notes length"),
            # Missing consent
            ({"patientName": "Test User", "phone": "9876543210", "specialty": "orthopaedics", "doctorId": "dr-anshul-sharma",
              "date": sat, "timeSlot": "Evening (05:00 PM - 09:00 PM)", "consent": False}, 400, "consent"),
            # Dr. Sumit Kumar in Morning slot (evening only)
            ({"patientName": "Test User", "phone": "9876543210", "specialty": "cardiology", "doctorId": "dr-sumit-kumar",
              "date": sat, "timeSlot": "Morning (08:30 AM - 12:00 PM)", "consent": True}, 400, "doctor slot"),
            # Dr. Sumit Kumar on Tuesday (Mon/Wed/Fri/Sat only)
            ({"patientName": "Test User", "phone": "9876543210", "specialty": "cardiology", "doctorId": "dr-sumit-kumar",
              "date": tue, "timeSlot": "Evening (05:00 PM - 09:00 PM)", "consent": True}, 400, "doctor day"),
        ]
        for idx, (payload, expected_code, label) in enumerate(invalid_cases):
            ip = f"203.0.113.{10 + idx // 3}"
            st, _, resp_txt = http_request(
                "/api/appointments", method="POST", data=payload, headers={"X-Forwarded-For": ip}
            )
            assert st == expected_code, f"Validation '{label}' expected {expected_code}, got {st}: {resp_txt}"

        # Oversized payload (>16 KB) -> 413
        big_body = json.dumps({"patientName": "A", "notes": "Z" * 18000})
        st, _, _ = http_request(
            "/api/appointments",
            method="POST",
            data=big_body,
            headers={"Content-Type": "application/json", "X-Forwarded-For": "203.0.113.19"},
        )
        assert st == 413, f"Expected 413 for oversized payload, got {st}"
        print("[PASS] Server-side validation (phone, past date, notes limit, consent, doctor slot/day, 16KB limit) passed")
    finally:
        proc.terminate()
        try:
            proc.wait(timeout=3)
        except Exception:
            proc.kill()

    # Phase 2: Fresh server instance to test Valid Bookings, Escaped Quotes, GenderAge, Contact, Rate Limit & Admin Portal cleanly
    proc2 = subprocess.Popen(
        [
            "java", "-cp", os.path.join(ROOT, "bin"),
            "com.shreya.hospital.HospitalServer",
            PORT, os.path.join(ROOT, "web"), temp_private
        ],
        cwd=temp_dir,
        stdout=subprocess.PIPE,
        stderr=subprocess.PIPE,
        text=True,
    )
    time.sleep(1.5)
    try:
        sat = next_weekday(5).isoformat()

        # Valid booking 1 with escaped quotes & genderAge & <script> XSS probe
        st, _, r1 = http_request("/api/appointments", method="POST", data={
            "patientName": "Aarav <script>alert(1)</script> Sharma",
            "phone": "9876543210",
            "email": "aarav@example.com",
            "genderAge": "Male, 34",
            "specialty": "cardiology",
            "doctorId": "dr-sumit-kumar",
            "date": sat,
            "timeSlot": "Evening (05:00 PM - 09:00 PM)",
            "notes": 'Patient reports "chest tightness" and \"mild\" fatigue',
            "consent": True,
        })
        assert st == 201, f"Valid booking 1 failed: {st} {r1}"
        d1 = json.loads(r1)
        tok1 = d1["token"]
        assert re.match(r"^SHR-\d{8}-\d{4}$", tok1), f"Unexpected token format: {tok1}"

        # Valid booking 2 -> unique sequential token
        st, _, r2 = http_request("/api/appointments", method="POST", data={
            "patientName": "Meera Verma",
            "phone": "9811223344",
            "genderAge": "Female, 29",
            "specialty": "orthopaedics",
            "doctorId": "dr-anshul-sharma",
            "date": sat,
            "timeSlot": "Morning (08:30 AM - 12:00 PM)",
            "notes": "Knee follow-up",
            "consent": True,
        })
        assert st == 201, f"Valid booking 2 failed: {st} {r2}"
        d2 = json.loads(r2)
        tok2 = d2["token"]
        assert tok2 != tok1, "Duplicate tokens generated"

        # Verify appointments.log in temp_private contains genderAge and escaped notes cleanly
        log_lines = open(os.path.join(temp_private, "appointments.log"), encoding="utf-8").read().strip().splitlines()
        last_rec = json.loads(log_lines[-2])
        assert last_rec["genderAge"] == "Male, 34"
        assert '"chest tightness"' in last_rec["notes"]
        print(f"[PASS] Bookings persisted with unique tokens ({tok1}, {tok2}), genderAge, and quotes in private/appointments.log")

        # Valid contact submission + rate limiting test (5 allowed per min -> 6th returns 429)
        st, _, c_resp = http_request("/api/contact", method="POST", data={
            "name": "Rohan Gupta",
            "phone": "9899887766",
            "email": "rohan@example.com",
            "subject": "Cashless Insurance / TPA Query",
            "message": "Need TPA pre-auth details.",
            "consent": True,
        })
        assert st == 200 and json.loads(c_resp)["success"] is True

        # Trigger rate limit (already 3 submissions made in this window, 4th and 5th succeed, 6th returns 429)
        got_429 = False
        for i in range(5):
            st_rl, _, _ = http_request("/api/contact", method="POST", data={
                "name": "Spam Probe",
                "phone": "9899887766",
                "message": "Test",
                "consent": True,
            })
            if st_rl == 429:
                got_429 = True
                break
        assert got_429, "Rate limiter did not return 429 after >5 submissions/min"
        print("[PASS] Contact API and per-IP 5/min rate limiter verified")

        # Modern Admin Portal Tests
        st, _, login_page = http_request("/admin/login.html")
        assert st == 200 and "Administrator Login" in login_page, "Expected modern Admin Login page"

        st, _, dash_page = http_request("/admin/dashboard.html")
        assert st == 200 and "Admin Dashboard" in dash_page, "Expected modern Admin Dashboard page"

        # Wrong credentials -> 401
        bad_json = json.dumps({"username": "admin", "password": "wrongpassword"}).encode('utf-8')
        st_bad, _, _ = http_request("/admin/api/login", method="POST", data=bad_json,
                                    headers={"Content-Type": "application/json"})
        assert st_bad == 401, f"Expected 401 for bad password, got {st_bad}"

        # Valid login -> 200 + token
        good_json = json.dumps({"username": "admin", "password": "shreya@2026"}).encode('utf-8')
        st_ok, _, resp_body = http_request("/admin/api/login", method="POST", data=good_json,
                                          headers={"Content-Type": "application/json"})
        assert st_ok == 200, f"Expected 200 for valid login, got {st_ok}"
        login_res = json.loads(resp_body)
        assert login_res.get("success") is True and "token" in login_res
        admin_token = login_res["token"]

        # Check session valid
        st_chk, _, chk_body = http_request(f"/admin/api/check?token={admin_token}")
        assert st_chk == 200 and json.loads(chk_body).get("valid") is True

        # Fetch stats via Bearer token
        st_stats, _, stats_body = http_request("/admin/api/stats",
                                              headers={"Authorization": f"Bearer {admin_token}"})
        assert st_stats == 200
        stats_obj = json.loads(stats_body)
        assert stats_obj.get("totalDoctors") == 16
        assert stats_obj.get("totalSpecialties") >= 9

        # Fetch appointments via Bearer token
        st_app, _, app_body = http_request("/admin/api/appointments",
                                          headers={"Authorization": f"Bearer {admin_token}"})
        assert st_app == 200
        app_list = json.loads(app_body).get("appointments", [])
        assert len(app_list) >= 2

        # Unauthenticated request -> 401
        st_noauth, _, _ = http_request("/admin/api/appointments")
        assert st_noauth == 401

        # Logout
        st_out, _, _ = http_request("/admin/api/logout", method="POST", data=b"{}",
                                   headers={"Content-Type": "application/json", "Authorization": f"Bearer {admin_token}"})
        assert st_out == 200

        print("[PASS] Modern Admin Login, Dashboard, Stats, Appointments API, Security, and Logout verified")

        print("\n=======================================================")
        print(" ALL VERIFICATION CHECKS PASSED SUCCESSFULLY!")
        print("=======================================================")
    finally:
        proc2.terminate()
        try:
            proc2.wait(timeout=3)
        except Exception:
            proc2.kill()
        shutil.rmtree(temp_dir, ignore_errors=True)


if __name__ == "__main__":
    main()
