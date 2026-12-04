import subprocess
import time
import urllib.request
import urllib.error
import json
import sys
import os

PORT = 8089
BASE = f"http://127.0.0.1:{PORT}"

def run_tests():
    print(f"--- Starting Shreya Hospital Server on port {PORT} ---")
    proc = subprocess.Popen(
        ["java", "-cp", "bin", "com.shreya.hospital.HospitalServer", str(PORT), "web"],
        cwd=r"C:\Users\pm430\.gemini\antigravity\scratch\shreya 2",
        stdout=subprocess.PIPE,
        stderr=subprocess.PIPE,
        text=True
    )

    try:
        time.sleep(2.5) # Give Java server time to start

        results = []

        def test(name, fn):
            try:
                fn()
                results.append((name, True, "OK"))
                print(f"  [PASS] {name}")
            except Exception as e:
                results.append((name, False, str(e)))
                print(f"  [FAIL] {name}: {e}")

        # Test 1: GET /admin/login.html
        def t1():
            req = urllib.request.Request(f"{BASE}/admin/login.html")
            with urllib.request.urlopen(req) as resp:
                assert resp.status == 200, f"Status {resp.status}"
                body = resp.read().decode('utf-8')
                assert "Administrator Login" in body, "Expected title in login.html"
        test("GET /admin/login.html", t1)

        # Test 2: GET /admin/dashboard.html
        def t2():
            req = urllib.request.Request(f"{BASE}/admin/dashboard.html")
            with urllib.request.urlopen(req) as resp:
                assert resp.status == 200, f"Status {resp.status}"
                body = resp.read().decode('utf-8')
                assert "Admin Dashboard" in body, "Expected title in dashboard.html"
        test("GET /admin/dashboard.html", t2)

        # Test 3: GET /admin/admin.css
        def t3():
            req = urllib.request.Request(f"{BASE}/admin/admin.css")
            with urllib.request.urlopen(req) as resp:
                assert resp.status == 200, f"Status {resp.status}"
                assert "text/css" in resp.headers.get("Content-Type", "")
        test("GET /admin/admin.css", t3)

        # Test 4: GET /admin/admin.js
        def t4():
            req = urllib.request.Request(f"{BASE}/admin/admin.js")
            with urllib.request.urlopen(req) as resp:
                assert resp.status == 200, f"Status {resp.status}"
                assert "javascript" in resp.headers.get("Content-Type", "")
        test("GET /admin/admin.js", t4)

        # Test 5: Bad Login -> 401
        def t5():
            data = json.dumps({"username": "admin", "password": "wrongpassword"}).encode('utf-8')
            req = urllib.request.Request(f"{BASE}/admin/api/login", data=data, headers={"Content-Type": "application/json"})
            try:
                urllib.request.urlopen(req)
                assert False, "Expected 401 Unauthorized"
            except urllib.error.HTTPError as err:
                assert err.code == 401, f"Expected 401, got {err.code}"
        test("POST /admin/api/login (invalid credentials) -> 401", t5)

        # Test 6: Good Login with shreya@2026 -> 200 + token
        token_holder = {}
        def t6():
            data = json.dumps({"username": "admin", "password": "shreya@2026"}).encode('utf-8')
            req = urllib.request.Request(f"{BASE}/admin/api/login", data=data, headers={"Content-Type": "application/json"})
            with urllib.request.urlopen(req) as resp:
                assert resp.status == 200, f"Status {resp.status}"
                body = json.loads(resp.read().decode('utf-8'))
                assert body.get("success") is True, "Expected success=True"
                assert "token" in body, "Expected token in response"
                token_holder["token"] = body["token"]
        test("POST /admin/api/login with shreya@2026 -> 200 OK + Token", t6)

        token = token_holder.get("token", "")

        # Test 7: GET /admin/api/check with token -> 200
        def t7():
            req = urllib.request.Request(f"{BASE}/admin/api/check?token={token}")
            with urllib.request.urlopen(req) as resp:
                assert resp.status == 200, f"Status {resp.status}"
                body = json.loads(resp.read().decode('utf-8'))
                assert body.get("valid") is True, "Expected valid=True"
        test("GET /admin/api/check?token=... -> 200 OK", t7)

        # Test 8: GET /admin/api/stats with Bearer token
        def t8():
            req = urllib.request.Request(f"{BASE}/admin/api/stats", headers={"Authorization": f"Bearer {token}"})
            with urllib.request.urlopen(req) as resp:
                assert resp.status == 200, f"Status {resp.status}"
                body = json.loads(resp.read().decode('utf-8'))
                assert body.get("success") is True, "Expected success=True"
                assert body.get("totalDoctors") == 16, f"Expected 16 doctors, got {body.get('totalDoctors')}"
                assert body.get("totalSpecialties") >= 9, f"Expected at least 9 specialties, got {body.get('totalSpecialties')}"
        test("GET /admin/api/stats -> 200 OK (stats verified)", t8)

        # Test 9: GET /admin/api/appointments with Bearer token
        def t9():
            req = urllib.request.Request(f"{BASE}/admin/api/appointments", headers={"Authorization": f"Bearer {token}"})
            with urllib.request.urlopen(req) as resp:
                assert resp.status == 200, f"Status {resp.status}"
                body = json.loads(resp.read().decode('utf-8'))
                assert body.get("success") is True
                assert "appointments" in body
                print(f"    (Found {len(body['appointments'])} existing appointments)")
        test("GET /admin/api/appointments -> 200 OK", t9)

        # Test 10: GET /admin/api/contacts with Bearer token
        def t10():
            req = urllib.request.Request(f"{BASE}/admin/api/contacts", headers={"Authorization": f"Bearer {token}"})
            with urllib.request.urlopen(req) as resp:
                assert resp.status == 200, f"Status {resp.status}"
                body = json.loads(resp.read().decode('utf-8'))
                assert body.get("success") is True
                assert "contacts" in body
        test("GET /admin/api/contacts -> 200 OK", t10)

        # Test 11: GET /admin/api/appointments WITHOUT token -> 401
        def t11():
            req = urllib.request.Request(f"{BASE}/admin/api/appointments")
            try:
                urllib.request.urlopen(req)
                assert False, "Expected 401 Unauthorized"
            except urllib.error.HTTPError as err:
                assert err.code == 401, f"Expected 401, got {err.code}"
        test("GET /admin/api/appointments (no auth) -> 401 Unauthorized", t11)

        # Test 12: Good Login with ShreyaAdmin@2026 -> 200 + token
        def t12():
            data = json.dumps({"username": "admin", "password": "ShreyaAdmin@2026"}).encode('utf-8')
            req = urllib.request.Request(f"{BASE}/admin/api/login", data=data, headers={"Content-Type": "application/json"})
            with urllib.request.urlopen(req) as resp:
                assert resp.status == 200
                body = json.loads(resp.read().decode('utf-8'))
                assert body.get("success") is True
        test("POST /admin/api/login with ShreyaAdmin@2026 -> 200 OK", t12)

        # Test 13: Logout -> 200, then token invalidated
        def t13():
            req = urllib.request.Request(f"{BASE}/admin/api/logout", data=b"{}", headers={
                "Content-Type": "application/json",
                "Authorization": f"Bearer {token}"
            })
            with urllib.request.urlopen(req) as resp:
                assert resp.status == 200
            # Now verify check fails
            req2 = urllib.request.Request(f"{BASE}/admin/api/check?token={token}")
            try:
                urllib.request.urlopen(req2)
                assert False, "Expected token to be invalidated"
            except urllib.error.HTTPError as err:
                assert err.code == 401
        test("POST /admin/api/logout & session invalidation", t13)

        passed = sum(1 for _, ok, _ in results if ok)
        total = len(results)
        print(f"\n==========================================")
        print(f"  ADMIN TEST RESULTS: {passed}/{total} PASSED")
        print(f"==========================================")
        return passed == total

    finally:
        print("\n--- Shutting down test server ---")
        proc.terminate()
        try:
            proc.wait(timeout=3)
        except subprocess.TimeoutExpired:
            proc.kill()
        print("Server stopped.")

if __name__ == "__main__":
    success = run_tests()
    sys.exit(0 if success else 1)
