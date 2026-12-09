import http.client
import json
import os
import shutil
import sqlite3
import tempfile
import threading
import unittest
from http.server import ThreadingHTTPServer

os.environ.setdefault("PRISMA_MASTER_SECRET", "test-secret-0123456789abcdef0123456789abcdef")
os.environ.setdefault("PRISMA_ADMIN_PASSWORD", "test-password-2026")

import ergonomics
import server
import security_shield


class BackendTests(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        server.DATA_DIR = self.tmp.name
        server.DB_PATH = os.path.join(self.tmp.name, "test.db")
        server.init_db(force_reset=True)

    def tearDown(self):
        self.tmp.cleanup()

    def test_seed_is_construction_only(self):
        state = server.build_full_state()
        self.assertEqual(state["product"]["sector"], "construccion")
        self.assertEqual(len(state["cohorts"]), 3)
        self.assertEqual(state["cohorts"][0]["name"], "Estructuras y hormigonado")
        self.assertNotIn("leads", state)
        self.assertNotIn("security", state)
        self.assertTrue(state["license"]["valid"])
        self.assertTrue(all(task.get("exposure_keys") for task in state["cohorts"][0]["tasks"]))
        self.assertTrue(all(evaluation.get("task_id") for evaluation in state["cohorts"][0]["technical_evals"]))

    def test_admin_token(self):
        token = security_shield.issue_admin_token("test-password-2026")
        self.assertIsNotNone(token)
        self.assertTrue(security_shield.verify_admin_token(token))
        self.assertIsNone(security_shield.issue_admin_token("incorrecta"))
        self.assertFalse(security_shield.verify_admin_token("falso"))

    def test_survey_validation_rejects_non_numeric_symptom(self):
        conn = server.get_conn()
        payload = {
            "cohort_id": 1,
            "survey_token": "PRISMA-EST-01",
            "symptoms": {"lumbar": {"s": "not-a-number", "f": 0, "i": 0}},
            "exposures": {},
        }
        clean, error = server.validate_survey_payload(payload, conn)
        conn.close()
        self.assertIsNone(clean)
        self.assertIn("debe ser numérico", error)
        self.assertEqual(server.build_full_state()["summary"]["total_surveys"], 9)

    def test_valid_survey_persists_and_state_remains_readable(self):
        conn = server.get_conn()
        regions = [key for key, _ in server.REGIONS]
        payload = {
            "cohort_id": 1,
            "survey_token": "PRISMA-EST-01",
            "tenure": "2–5 años",
            "shift": "Mañana",
            "daily_hours": 8,
            "effective_rotation": True,
            "symptoms": {key: {"s": 1, "f": 1, "i": 0} for key in regions},
            "exposures": {key: 25 for key, _, _ in server.EXPOSURES},
            "open_pain_tasks": "Prueba",
            "open_proposals": "Rotación",
        }
        clean, error = server.validate_survey_payload(payload, conn)
        self.assertIsNone(error)
        conn.execute(
            """
            INSERT INTO surveys (cohort_id, tenure, shift, daily_hours, effective_rotation, symptoms_json, exposures_json, open_pain_tasks, open_proposals, submitted_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """,
            (
                clean["cohort_id"], clean["tenure"], clean["shift"], clean["daily_hours"], clean["effective_rotation"],
                json.dumps(clean["symptoms"]), json.dumps(clean["exposures"]), clean["open_pain_tasks"],
                clean["open_proposals"], "2026-12-05",
            ),
        )
        conn.commit()
        conn.close()
        state = server.build_full_state()
        self.assertEqual(state["summary"]["total_surveys"], 10)
        self.assertEqual(state["cohorts"][0]["analytics"]["n_responses"], 4)

    def test_report_seal_round_trip(self):
        license_row = server.get_conn().execute("SELECT canary_id FROM licenses LIMIT 1").fetchone()
        ref = license_row["canary_id"]
        seal = security_shield.sign_report_document("Obra Demo", "GES-EST-01", 68.0, ref)
        self.assertTrue(
            security_shield.verify_report_seal(
                "Obra Demo", "GES-EST-01", 68.0, ref, seal["issued_date"], seal["seal_code"]
            )
        )
        self.assertFalse(
            security_shield.verify_report_seal(
                "Obra Demo", "GES-EST-01", 69.0, ref, seal["issued_date"], seal["seal_code"]
            )
        )

    def test_server_side_ergonomics(self):
        reba = ergonomics.calculate("REBA", {
            "trunk": 2, "neck": 1, "legs": 1, "upper_arm": 2, "lower_arm": 1,
            "wrist": 1, "load": 0, "coupling": 0, "activity": 0,
        })
        self.assertEqual(reba["finalScore"], 1)
        self.assertEqual(reba["cbt"], 10)
        self.assertIn("Act=+0", reba["summary"])
        niosh = ergonomics.calculate("NIOSH", {
            "weight": 18, "lc": 23, "h": 44, "v": 0, "d": 55, "a": 35,
            "freq": 3.5, "duration": "2-8h", "coupling": "malo",
        })
        self.assertNotEqual(niosh["rwl"], 4.24)
        with self.assertRaises(ValueError):
            ergonomics.calculate("REBA", {"activity": 1.5})

    def test_http_legacy_technical_eval_can_be_linked_to_task(self):
        conn = server.get_conn()
        conn.execute("UPDATE technical_evals SET task_id = NULL WHERE id = 1")
        conn.commit()
        conn.close()

        httpd = ThreadingHTTPServer(("127.0.0.1", 0), server.PrismaErgoHandler)
        thread = threading.Thread(target=httpd.serve_forever, daemon=True)
        thread.start()
        port = httpd.server_address[1]
        try:
            conn = http.client.HTTPConnection("127.0.0.1", port, timeout=5)
            conn.request("POST", "/api/login", body=json.dumps({"password": "test-password-2026"}), headers={"Content-Type": "application/json"})
            response = conn.getresponse()
            token = json.loads(response.read())["token"]
            conn.close()
            headers = {"Authorization": f"Bearer {token}", "Content-Type": "application/json"}

            def request(method, path, payload=None):
                conn = http.client.HTTPConnection("127.0.0.1", port, timeout=5)
                body = json.dumps(payload) if payload is not None else None
                conn.request(method, path, body=body, headers=headers)
                response = conn.getresponse()
                raw = response.read()
                conn.close()
                return response.status, json.loads(raw) if raw else None

            status, state = request("PUT", "/api/technical-evals/1", {"task_id": 1})
            self.assertEqual(status, 200)
            evaluation = next(item for item in state["cohorts"][0]["technical_evals"] if item["id"] == 1)
            self.assertEqual(evaluation["task_id"], 1)
            self.assertEqual(evaluation["task_name"], state["cohorts"][0]["tasks"][0]["name"])

            other_task_id = state["cohorts"][1]["tasks"][0]["id"]
            status, _ = request("PUT", "/api/technical-evals/1", {"task_id": other_task_id})
            self.assertEqual(status, 404)
            status, _ = request("PUT", "/api/technical-evals/1", {})
            self.assertEqual(status, 400)
            status, state = request("GET", "/api/state")
            self.assertEqual(status, 200)
            unchanged = next(item for item in state["cohorts"][0]["technical_evals"] if item["id"] == 1)
            self.assertEqual(unchanged["task_id"], 1)
        finally:
            httpd.shutdown()
            httpd.server_close()
            thread.join(timeout=5)

    def test_http_technical_eval_recomputes_client_score(self):
        httpd = ThreadingHTTPServer(("127.0.0.1", 0), server.PrismaErgoHandler)
        thread = threading.Thread(target=httpd.serve_forever, daemon=True)
        thread.start()
        port = httpd.server_address[1]
        try:
            conn = http.client.HTTPConnection("127.0.0.1", port, timeout=5)
            conn.request("POST", "/api/login", body=json.dumps({"password": "test-password-2026"}), headers={"Content-Type": "application/json"})
            response = conn.getresponse()
            token = json.loads(response.read())["token"]
            conn.close()
            headers = {"Authorization": f"Bearer {token}", "Content-Type": "application/json"}
            payload = {
                "cohort_id": 1,
                "task_id": 1,
                "task_name": "Prueba de integridad",
                "method": "REBA",
                "inputs": {"trunk": 2, "neck": 1, "legs": 1, "upper_arm": 2, "lower_arm": 1, "wrist": 1, "load": 0, "coupling": 0, "activity": 0},
                "normalized_cbt": 100,
                "result_summary": "Resultado manipulado",
            }
            conn = http.client.HTTPConnection("127.0.0.1", port, timeout=5)
            conn.request("POST", "/api/technical-evals", body=json.dumps(payload), headers=headers)
            response = conn.getresponse()
            self.assertEqual(response.status, 201)
            state = json.loads(response.read())
            latest = state["cohorts"][0]["technical_evals"][0]
            self.assertEqual(latest["normalized_cbt"], 10.0)
            self.assertIn("REBA = 1 / 15", latest["result_summary"])
            self.assertNotIn("manipulado", latest["result_summary"])
            self.assertEqual(latest["task_name"], state["cohorts"][0]["tasks"][0]["name"])
            other_task_id = state["cohorts"][1]["tasks"][0]["id"]
            conn.close()

            conn = http.client.HTTPConnection("127.0.0.1", port, timeout=5)
            conn.request(
                "POST", "/api/technical-evals",
                body=json.dumps({**payload, "task_id": other_task_id}),
                headers=headers,
            )
            response = conn.getresponse()
            self.assertEqual(response.status, 404)
            response.read()
            conn.close()

            missing_task = dict(payload)
            missing_task.pop("task_id")
            conn = http.client.HTTPConnection("127.0.0.1", port, timeout=5)
            conn.request("POST", "/api/technical-evals", body=json.dumps(missing_task), headers=headers)
            response = conn.getresponse()
            self.assertEqual(response.status, 400)
            response.read()
            conn.close()
        finally:
            httpd.shutdown()
            httpd.server_close()
            thread.join(timeout=5)

    def test_icpe_technical_cbt_only_matches_task_exposures(self):
        conn = server.get_conn()
        cur = conn.cursor()
        cur.execute(
            """
            INSERT INTO cohorts (code, name, department, headcount, shift_pattern, rotation_level, description, survey_token, created_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """,
            ("GES-TEST", "Colectivo de prueba", "Estructuras", 3, "Mañana", "Alta", "Prueba", "PRISMA-TEST", "2026-12-05"),
        )
        cid = cur.lastrowid
        cur.execute(
            """
            INSERT INTO tasks (cohort_id, name, duration_min, frequency_desc, posture_summary, rotation_notes, exposure_keys_json)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """,
            (cid, "Carga aislada", 60, "1/min", "Flexión lumbar", "Sin rotación", json.dumps(["E7"])),
        )
        task_id = cur.lastrowid
        cur.execute(
            """
            INSERT INTO tasks (cohort_id, name, duration_min, frequency_desc, posture_summary, rotation_notes, exposure_keys_json)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """,
            (cid, "Postura aislada", 60, "1/min", "Cuclillas", "Sin rotación", json.dumps(["E2"])),
        )
        posture_task_id = cur.lastrowid
        symptoms = {key: {"s": 0, "f": 0, "i": 0} for key, _ in server.REGIONS}
        exposures = {key: 0 for key, _, _ in server.EXPOSURES}
        exposures["E7"] = 100
        cur.execute(
            """
            INSERT INTO surveys (cohort_id, tenure, shift, daily_hours, effective_rotation, symptoms_json, exposures_json, open_pain_tasks, open_proposals, submitted_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """,
            (cid, "2–5 años", "Mañana", 8, 0, json.dumps(symptoms), json.dumps(exposures), "", "", "2026-12-05"),
        )
        cur.execute(
            """
            INSERT INTO technical_evals (task_id, cohort_id, task_name, method, inputs_json, result_summary, normalized_cbt, semaphore, evaluator, evaluated_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """,
            (task_id, cid, "Carga aislada", "NIOSH", "{}", "Prueba", 99.0, "MORADO", "Test", "2026-12-05"),
        )
        cur.execute(
            """
            INSERT INTO technical_evals (task_id, cohort_id, task_name, method, inputs_json, result_summary, normalized_cbt, semaphore, evaluator, evaluated_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """,
            (posture_task_id, cid, "Postura aislada", "REBA", "{}", "Prueba", 10.0, "VERDE", "Test", "2026-12-05"),
        )
        cur.execute(
            """
            INSERT INTO technical_evals (task_id, cohort_id, task_name, method, inputs_json, result_summary, normalized_cbt, semaphore, evaluator, evaluated_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """,
            (None, cid, "Evaluación heredada ambigua", "RULA", "{}", "Prueba", 100.0, "MORADO", "Test", "2026-12-05"),
        )
        conn.commit()
        cohort = dict(cur.execute("SELECT * FROM cohorts WHERE id = ?", (cid,)).fetchone())
        surveys = [dict(row) for row in cur.execute("SELECT * FROM surveys WHERE cohort_id = ?", (cid,))]
        tech = [dict(row) for row in cur.execute("SELECT * FROM technical_evals WHERE cohort_id = ?", (cid,))]
        tasks = [dict(row) for row in cur.execute("SELECT * FROM tasks WHERE cohort_id = ?", (cid,))]
        conn.close()
        analytics = server.compute_cohort_analytics(cohort, surveys, tech, tasks, 1)
        priorities = {item["key"]: item for item in analytics["priorities"]}
        self.assertEqual(priorities["E7"]["matched_cbt"], 99.0)
        self.assertEqual(priorities["E2"]["matched_cbt"], 10.0)
        self.assertIsNone(priorities["E4"]["matched_cbt"])
        self.assertEqual(analytics["cbt_top"], 99.0)

    def test_schema_migration_preserves_legacy_database_and_backfills_tasks(self):
        legacy_path = os.path.join(self.tmp.name, "legacy.db")
        shutil.copy2(server.DB_PATH, legacy_path)
        conn = sqlite3.connect(legacy_path)
        # Simula una base anterior sin las columnas introducidas por el esquema 2.
        conn.execute(
            """
            INSERT INTO tasks (cohort_id, name, duration_min, frequency_desc, posture_summary, rotation_notes, exposure_keys_json)
            SELECT cohort_id, name, duration_min, frequency_desc, posture_summary, rotation_notes, exposure_keys_json
            FROM tasks WHERE id = 1
            """
        )
        conn.execute("ALTER TABLE technical_evals DROP COLUMN task_id")
        conn.execute("ALTER TABLE tasks DROP COLUMN exposure_keys_json")
        conn.execute("DROP TABLE schema_migrations")
        conn.commit()
        conn.close()

        server.DB_PATH = legacy_path
        server.init_db()
        conn = server.get_conn()
        server.migrate_schema(conn)  # La segunda ejecución debe ser inocua.
        conn.close()

        conn = server.get_conn()
        task_columns = {row[1] for row in conn.execute("PRAGMA table_info(tasks)")}
        tech_columns = {row[1] for row in conn.execute("PRAGMA table_info(technical_evals)")}
        self.assertIn("exposure_keys_json", task_columns)
        self.assertIn("task_id", tech_columns)
        self.assertEqual(conn.execute("SELECT COUNT(*) FROM cohorts").fetchone()[0], 3)
        self.assertEqual(conn.execute("SELECT COUNT(*) FROM surveys").fetchone()[0], 9)
        self.assertEqual(conn.execute("SELECT COUNT(*) FROM tasks").fetchone()[0], 10)
        self.assertEqual(conn.execute("SELECT COUNT(*) FROM technical_evals").fetchone()[0], 5)
        self.assertEqual(conn.execute("SELECT COUNT(*) FROM technical_evals WHERE task_id IS NOT NULL").fetchone()[0], 4)
        self.assertEqual(conn.execute("SELECT COUNT(*) FROM technical_evals WHERE task_id IS NULL").fetchone()[0], 1)
        self.assertTrue(all(row[0] == "[]" for row in conn.execute("SELECT exposure_keys_json FROM tasks")))
        version = conn.execute("SELECT MAX(version) FROM schema_migrations").fetchone()[0]
        conn.close()
        self.assertGreaterEqual(version, 2)

    def test_http_task_exposure_validation_and_update(self):
        httpd = ThreadingHTTPServer(("127.0.0.1", 0), server.PrismaErgoHandler)
        thread = threading.Thread(target=httpd.serve_forever, daemon=True)
        thread.start()
        port = httpd.server_address[1]
        try:
            conn = http.client.HTTPConnection("127.0.0.1", port, timeout=5)
            conn.request("POST", "/api/login", body=json.dumps({"password": "test-password-2026"}), headers={"Content-Type": "application/json"})
            response = conn.getresponse()
            token = json.loads(response.read())["token"]
            conn.close()
            headers = {"Authorization": f"Bearer {token}", "Content-Type": "application/json"}

            def request(method, path, payload=None):
                conn = http.client.HTTPConnection("127.0.0.1", port, timeout=5)
                body = json.dumps(payload) if payload is not None else None
                conn.request(method, path, body=body, headers=headers)
                response = conn.getresponse()
                raw = response.read()
                conn.close()
                return response.status, json.loads(raw) if raw else None

            base_payload = {
                "cohort_id": 1,
                "survey_token": "PRISMA-EST-01",
                "name": "Tarea de prueba ICPE",
                "duration_min": 45,
                "frequency_desc": "2 ciclos/hora",
                "posture_summary": "Tronco inclinado",
                "rotation_notes": "Alterna con montaje",
                "exposure_keys": ["E2", "e2", " E7 "],
            }
            status, state = request("POST", "/api/tasks", base_payload)
            self.assertEqual(status, 201)
            task = next(item for item in state["cohorts"][0]["tasks"] if item["name"] == base_payload["name"])
            task_id = task["id"]
            self.assertEqual(task["exposure_keys"], ["E2", "E7"])

            invalid_payload = {**base_payload, "name": "Tarea no válida", "exposure_keys": ["E99"]}
            status, _ = request("POST", "/api/tasks", invalid_payload)
            self.assertEqual(status, 400)
            status, _ = request("POST", "/api/tasks", {**base_payload, "name": "Tipo no válido", "exposure_keys": "E2"})
            self.assertEqual(status, 400)

            status, state = request("PUT", f"/api/tasks/{task_id}", {"exposure_keys": ["E5"]})
            self.assertEqual(status, 200)
            updated = next(item for item in state["cohorts"][0]["tasks"] if item["id"] == task_id)
            self.assertEqual(updated["exposure_keys"], ["E5"])

            status, _ = request("PUT", f"/api/tasks/{task_id}", {"exposure_keys": ["E99"]})
            self.assertEqual(status, 400)
            status, state = request("GET", "/api/state")
            self.assertEqual(status, 200)
            unchanged = next(item for item in state["cohorts"][0]["tasks"] if item["id"] == task_id)
            self.assertEqual(unchanged["exposure_keys"], ["E5"])
            status, _ = request("PUT", "/api/tasks/999999", {"exposure_keys": ["E5"]})
            self.assertEqual(status, 404)
        finally:
            httpd.shutdown()
            httpd.server_close()
            thread.join(timeout=5)

    def test_http_auth_validation_and_reset(self):
        httpd = ThreadingHTTPServer(("127.0.0.1", 0), server.PrismaErgoHandler)
        thread = threading.Thread(target=httpd.serve_forever, daemon=True)
        thread.start()
        port = httpd.server_address[1]
        try:
            conn = http.client.HTTPConnection("127.0.0.1", port, timeout=5)
            conn.request("GET", "/api/state")
            response = conn.getresponse()
            self.assertEqual(response.status, 401)
            response.read()
            conn.close()

            conn = http.client.HTTPConnection("127.0.0.1", port, timeout=5)
            conn.request(
                "POST", "/api/login",
                body=json.dumps({"password": "test-password-2026"}),
                headers={"Content-Type": "application/json"},
            )
            response = conn.getresponse()
            self.assertEqual(response.status, 200)
            token = json.loads(response.read())["token"]
            conn.close()

            headers = {"Authorization": f"Bearer {token}", "Content-Type": "application/json"}
            conn = http.client.HTTPConnection("127.0.0.1", port, timeout=5)
            conn.request("GET", "/api/state", headers=headers)
            response = conn.getresponse()
            self.assertEqual(response.status, 200)
            self.assertEqual(json.loads(response.read())["product"]["sector"], "construccion")
            conn.close()

            conn = http.client.HTTPConnection("127.0.0.1", port, timeout=5)
            conn.request("POST", "/api/reset-demo", body="{}", headers=headers)
            response = conn.getresponse()
            self.assertEqual(response.status, 403)
            response.read()
            conn.close()

            conn = http.client.HTTPConnection("127.0.0.1", port, timeout=5)
            conn.request(
                "POST", "/api/surveys",
                body=json.dumps({
                    "cohort_id": 1,
                    "survey_token": "PRISMA-EST-01",
                    "symptoms": {"lumbar": {"s": "x", "f": 0, "i": 0}},
                    "exposures": {},
                }),
                headers={"Content-Type": "application/json"},
            )
            response = conn.getresponse()
            self.assertEqual(response.status, 400)
            response.read()
            conn.close()
        finally:
            httpd.shutdown()
            httpd.server_close()
            thread.join(timeout=5)


if __name__ == "__main__":
    unittest.main()
