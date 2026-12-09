#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
PRISMA-ERGO Construcción v2.2.1 — Backend HTTP + Motor ICPE + Persistencia SQLite.
Diseñado para ejecución local sin dependencias externas. Para exponerlo en red
debe configurarse PRISMA_HOST y usarse siempre HTTPS y un proxy inverso.
"""

import json
import math
import os
import secrets
import sqlite3
import urllib.parse
from datetime import datetime
from http.server import ThreadingHTTPServer, BaseHTTPRequestHandler
import ergonomics
import qr_svg
import security_shield

RATE_LIMITER = security_shield.SlidingRateLimiter()

BASE_DIR = os.path.dirname(os.path.abspath(__file__))
PUBLIC_DIR = os.path.join(BASE_DIR, "public")
DOCS_DIR = os.path.join(BASE_DIR, "docs")
DATA_DIR = os.path.join(BASE_DIR, "data")
DB_PATH = os.path.join(DATA_DIR, "prisma_ergo.db")
MAX_BODY_BYTES = 1024 * 1024
CONSTRUCTION_METHODS = {"EPR", "RULA", "REBA", "OWAS", "NIOSH"}
SCHEMA_VERSION = 2

REGIONS = [
    ("cervical", "Cervical / Cuello"),
    ("hombros", "Hombros"),
    ("dorsal", "Espalda Dorsal"),
    ("lumbar", "Espalda Lumbar"),
    ("codos", "Codos / Antebrazos"),
    ("munecas", "Muñecas / Manos"),
    ("caderas", "Caderas / Muslos"),
    ("rodillas", "Rodillas"),
    ("pies", "Tobillos / Pies"),
]

EXPOSURES = [
    ("E1", "Sedestación estática prolongada (conducción u oficicia de obra)", "cervical,lumbar,caderas"),
    ("E2", "Bipedestación estática, escaleras o cuclillas", "lumbar,rodillas,pies"),
    ("E3", "Posturas forzadas o repetidas de cuello", "cervical,dorsal"),
    ("E4", "Flexión (>20°) o torsión de tronco sin apoyo", "lumbar,dorsal"),
    ("E5", "Brazos sobre nivel de hombros o alcances lejanos", "hombros,cervical,dorsal"),
    ("E6", "Movimientos repetitivos de manos, agarre con fuerza o vibraciones", "munecas,codos"),
    ("E7", "Manipulación manual de cargas / empuje-arrastre (>3 kg)", "lumbar,hombros,munecas"),
    ("E8", "Uso de pantallas y exigencias visuales en obra", "cervical,munecas,dorsal"),
    ("E9", "Disconfort ambiental (luz, ruido, clima, vibraciones o polvo)", "cervical,lumbar,munecas"),
    ("E10", "Ritmo elevado, presión de tiempos o falta de micro-pausas", "cervical,lumbar,hombros,munecas"),
]


def get_conn():
    os.makedirs(DATA_DIR, exist_ok=True)
    conn = sqlite3.connect(DB_PATH)
    conn.row_factory = sqlite3.Row
    conn.execute("PRAGMA foreign_keys = ON;")
    return conn


def migrate_schema(conn: sqlite3.Connection) -> None:
    """Migración ligera y compatible para bases creadas por versiones anteriores."""
    cur = conn.cursor()
    task_columns = {row[1] for row in cur.execute("PRAGMA table_info(tasks)")}
    if "exposure_keys_json" not in task_columns:
        cur.execute("ALTER TABLE tasks ADD COLUMN exposure_keys_json TEXT NOT NULL DEFAULT '[]'")
    tech_columns = {row[1] for row in cur.execute("PRAGMA table_info(technical_evals)")}
    if "task_id" not in tech_columns:
        cur.execute("ALTER TABLE technical_evals ADD COLUMN task_id INTEGER REFERENCES tasks(id) ON DELETE SET NULL")
    cur.execute("CREATE TABLE IF NOT EXISTS schema_migrations (version INTEGER PRIMARY KEY, applied_at TEXT NOT NULL)")
    cur.execute(
        """
        UPDATE technical_evals
        SET task_id = (
            SELECT t.id FROM tasks t
            WHERE t.name = technical_evals.task_name AND t.cohort_id = technical_evals.cohort_id
        )
        WHERE task_id IS NULL AND (
            SELECT COUNT(*) FROM tasks t
            WHERE t.name = technical_evals.task_name AND t.cohort_id = technical_evals.cohort_id
        ) = 1
        """
    )
    cur.execute(
        "INSERT OR IGNORE INTO schema_migrations (version, applied_at) VALUES (?, ?)",
        (SCHEMA_VERSION, datetime.now().strftime("%Y-%m-%d %H:%M:%S")),
    )
    conn.commit()


def semaphore_from_score(score: float) -> str:
    if score >= 75:
        return "MORADO"
    if score >= 50:
        return "ROJO"
    if score >= 25:
        return "NARANJA"
    return "VERDE"


def init_db(force_reset: bool = False):
    if force_reset and os.path.exists(DB_PATH):
        os.remove(DB_PATH)

    conn = get_conn()
    cur = conn.cursor()

    cur.executescript(
        """
        CREATE TABLE IF NOT EXISTS study_info (
            id INTEGER PRIMARY KEY CHECK (id = 1),
            company_name TEXT NOT NULL,
            cif_sector TEXT NOT NULL,
            work_center TEXT NOT NULL,
            evaluator_name TEXT NOT NULL,
            evaluator_credential TEXT NOT NULL,
            coe_date TEXT NOT NULL,
            min_anon_responses INTEGER NOT NULL DEFAULT 3
        );

        CREATE TABLE IF NOT EXISTS cohorts (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            code TEXT NOT NULL,
            name TEXT NOT NULL,
            department TEXT NOT NULL,
            headcount INTEGER NOT NULL,
            shift_pattern TEXT NOT NULL,
            rotation_level TEXT NOT NULL,
            description TEXT NOT NULL,
            survey_token TEXT NOT NULL,
            created_at TEXT NOT NULL
        );

        CREATE TABLE IF NOT EXISTS tasks (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            cohort_id INTEGER NOT NULL REFERENCES cohorts(id) ON DELETE CASCADE,
            name TEXT NOT NULL,
            duration_min INTEGER NOT NULL,
            frequency_desc TEXT NOT NULL,
            posture_summary TEXT NOT NULL,
            rotation_notes TEXT NOT NULL,
            exposure_keys_json TEXT NOT NULL DEFAULT '[]'
        );

        CREATE TABLE IF NOT EXISTS surveys (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            cohort_id INTEGER NOT NULL REFERENCES cohorts(id) ON DELETE CASCADE,
            tenure TEXT NOT NULL,
            shift TEXT NOT NULL,
            daily_hours REAL NOT NULL,
            effective_rotation INTEGER NOT NULL,
            symptoms_json TEXT NOT NULL,
            exposures_json TEXT NOT NULL,
            open_pain_tasks TEXT DEFAULT '',
            open_proposals TEXT DEFAULT '',
            submitted_at TEXT NOT NULL
        );

        CREATE TABLE IF NOT EXISTS technical_evals (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            cohort_id INTEGER NOT NULL REFERENCES cohorts(id) ON DELETE CASCADE,
            task_id INTEGER REFERENCES tasks(id) ON DELETE SET NULL,
            task_name TEXT NOT NULL,
            method TEXT NOT NULL,
            inputs_json TEXT NOT NULL,
            result_summary TEXT NOT NULL,
            normalized_cbt REAL NOT NULL,
            semaphore TEXT NOT NULL,
            evaluator TEXT NOT NULL,
            evaluated_at TEXT NOT NULL
        );

        CREATE TABLE IF NOT EXISTS root_causes (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            cohort_id INTEGER NOT NULL REFERENCES cohorts(id) ON DELETE CASCADE,
            task_name TEXT NOT NULL,
            priority_factor TEXT NOT NULL,
            vector_6m TEXT NOT NULL,
            why_chain TEXT NOT NULL,
            root_cause TEXT NOT NULL,
            workshop_proposal TEXT NOT NULL,
            created_at TEXT NOT NULL
        );

        CREATE TABLE IF NOT EXISTS action_plans (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            cohort_id INTEGER NOT NULL REFERENCES cohorts(id) ON DELETE CASCADE,
            cause_ref TEXT NOT NULL,
            measure_title TEXT NOT NULL,
            stop_level TEXT NOT NULL,
            estimated_reduction_pct INTEGER NOT NULL,
            viability TEXT NOT NULL,
            cost_estimate TEXT NOT NULL,
            responsible TEXT NOT NULL,
            due_date TEXT NOT NULL,
            status TEXT NOT NULL,
            icpe_pre REAL NOT NULL,
            icpe_post REAL,
            worker_validation_pct INTEGER,
            no_new_risks INTEGER DEFAULT 1,
            notes TEXT DEFAULT ''
        );


        CREATE TABLE IF NOT EXISTS licenses (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            org_name TEXT NOT NULL,
            plan_tier TEXT NOT NULL,
            license_key TEXT NOT NULL,
            canary_id TEXT NOT NULL,
            max_seats INTEGER NOT NULL DEFAULT 3,
            expires_ymd TEXT NOT NULL,
            is_active INTEGER NOT NULL DEFAULT 1,
            created_at TEXT NOT NULL
        );

        CREATE TABLE IF NOT EXISTS security_events (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            event_type TEXT NOT NULL,
            client_ip TEXT NOT NULL,
            detail TEXT NOT NULL,
            created_at TEXT NOT NULL
        );

        CREATE TABLE IF NOT EXISTS schema_migrations (
            version INTEGER PRIMARY KEY,
            applied_at TEXT NOT NULL
        );
        """
    )

    migrate_schema(conn)

    existing = cur.execute("SELECT COUNT(*) AS c FROM study_info").fetchone()["c"]
    if existing == 0:
        seed_demo_data(conn)
    conn.commit()
    conn.close()


def seed_demo_data(conn: sqlite3.Connection):
    """Datos de ejemplo exclusivamente orientados a construcción."""
    cur = conn.cursor()
    cur.execute(
        """
        INSERT INTO study_info (id, company_name, cif_sector, work_center, evaluator_name, evaluator_credential, coe_date, min_anon_responses)
        VALUES (1, ?, ?, ?, ?, ?, ?, 3)
        """,
        (
            "Obra Demostración Madrid Río S.L.",
            "B-12345678 · Construcción",
            "Promoción residencial Madrid Río — Fase de estructura",
            "Equipo Técnico PRL",
            "Coordinación de Seguridad y Salud — Datos de demostración",
            "2026-12-01",
        ),
    )

    cohorts_seed = [
        (
            "GES-EST-01",
            "Estructuras y hormigonado",
            "Estructuras",
            18,
            "Turno de mañana (07:00–15:00)",
            "Parcial; alterna tareas sin reducir siempre la carga lumbar",
            "Hormigonado, encofrado, desencofrado y manipulación de materiales en fase de estructura.",
            "PRISMA-EST-01",
            "2026-12-01",
        ),
        (
            "GES-ALB-02",
            "Albañilería y revestimientos",
            "Albañilería",
            14,
            "Turno de mañana (07:00–15:00)",
            "Baja; predominan posturas de rodilla flexionada y tronco inclinado",
            "Ejecución de muros y tabiques, solados, alicatados y aplicación de revestimientos.",
            "PRISMA-ALB-02",
            "2026-12-01",
        ),
        (
            "GES-INS-03",
            "Instalaciones y montaje",
            "Instalaciones",
            12,
            "Turno rotativo M/T (8 h)",
            "Media; alterna montaje en altura y trabajo a nivel de suelo",
            "Montaje de conductos, cableado, fijaciones y uso de herramientas manuales o vibratorias.",
            "PRISMA-INS-03",
            "2026-12-01",
        ),
    ]
    cohort_ids = []
    for c in cohorts_seed:
        cur.execute(
            """
            INSERT INTO cohorts (code, name, department, headcount, shift_pattern, rotation_level, description, survey_token, created_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """,
            c,
        )
        cohort_ids.append(cur.lastrowid)
    g1, g2, g3 = cohort_ids

    tasks_seed = [
        (g1, "Hormigonado desde bomba y colocación con regla vibratoria", 240, "2–3 vertidos/día", "Tronco inclinado, brazos elevados y vibración manual", "Alterna con maquinista de bomba", json.dumps(["E2", "E4", "E5", "E6", "E9", "E10"])),
        (g1, "Encofrado y desencofrado de muros y losas", 150, "Ciclos de 45–60 min", "Flexión lumbar, giros y carga de paneles", "Rotación con hormigonado", json.dumps(["E2", "E4", "E5", "E7", "E10"])),
        (g1, "Corte y doblado de ferralla", 90, "4–6 cortes/min", "Flexión de tronco y muñeca, agarre repetitivo", "Micro-pausas entre mesas", json.dumps(["E3", "E4", "E5", "E6", "E10"])),
        (g2, "Ejecución de muros y tabiques de ladrillo o bloque", 260, "6–8 hiladas/hora", "Cuclillas, flexión lumbar y alcance repetitivo", "Alterna con solado", json.dumps(["E2", "E4", "E5", "E7", "E10"])),
        (g2, "Solado y alicatado con herramientas eléctricas", 140, "2–4 m²/hora", "Rodilla flexionada, tronco inclinado y muñecas forzadas", "Pausas cada 60–90 min", json.dumps(["E2", "E4", "E5", "E6", "E9", "E10"])),
        (g2, "Transporte manual de sacos y escombro", 80, "8–15 viajes/hora", "Carga asimétrica y empuje de carretilla", "Integrado en la jornada", json.dumps(["E2", "E4", "E7", "E10"])),
        (g3, "Montaje de conductos y soportes en altura", 220, "3–5 unidades/hora", "Brazos sobre hombros, cuello extendido y apoyo inestable", "Alterna con tendido en suelo", json.dumps(["E3", "E5", "E6", "E10"])),
        (g3, "Atornillado y fijación con herramienta eléctrica", 160, "10–15 acciones/min", "Repetitividad de muñeca, hombro y agarre", "Rotación de herramienta", json.dumps(["E5", "E6", "E10"])),
        (g3, "Tendido de cable y conexionado en bandeja", 100, "Ciclos de 30–60 min", "Flexión cervical y postura estática de hombros", "Micro-pausas y cambios de nivel", json.dumps(["E3", "E5", "E6", "E10"])),
    ]
    cur.executemany(
        """
        INSERT INTO tasks (cohort_id, name, duration_min, frequency_desc, posture_summary, rotation_notes, exposure_keys_json)
        VALUES (?, ?, ?, ?, ?, ?, ?)
        """,
        tasks_seed,
    )
    task_id_by_name = {
        row["name"]: row["id"]
        for row in cur.execute("SELECT id, name FROM tasks")
    }

    def make_survey(cid, tenure, shift, rot, sym_map, exp_map, pain_txt, prop_txt):
        full_sym = {r: {"s": 0, "f": 0, "i": 0} for r, _ in REGIONS}
        for k, v in sym_map.items():
            full_sym[k] = v
        full_exp = {e: 0 for e, _, _ in EXPOSURES}
        for k, v in exp_map.items():
            full_exp[k] = v
        return (
            cid,
            tenure,
            shift,
            8.0,
            rot,
            json.dumps(full_sym),
            json.dumps(full_exp),
            pain_txt,
            prop_txt,
            "2026-12-02",
        )

    surveys_seed = []
    estructuras = [
        ("2–5 años", "Mañana", 0, {"lumbar": {"s": 3, "f": 3, "i": 2}, "hombros": {"s": 2, "f": 2, "i": 1}, "munecas": {"s": 2, "f": 2, "i": 1}}, {"E2": 80, "E4": 90, "E5": 80, "E6": 80, "E7": 90, "E9": 60, "E10": 80}, "Molestia lumbar al desencofrar paneles y vibración en manos con la regla.", "Usar mesas elevadoras y herramientas con menor vibración."),
        ("> 5 años", "Mañana", 0, {"lumbar": {"s": 3, "f": 3, "i": 2}, "rodillas": {"s": 2, "f": 2, "i": 1}, "pies": {"s": 2, "f": 2, "i": 1}}, {"E2": 90, "E4": 100, "E5": 70, "E7": 100, "E9": 50, "E10": 90}, "Dolor lumbar al colocar paneles y estar de rodillas en la losa.", "Planificar el izado con equipo auxiliar y alternar tareas."),
        ("6–24 meses", "Mañana", 1, {"hombros": {"s": 2, "f": 2, "i": 1}, "munecas": {"s": 2, "f": 3, "i": 1}, "cervical": {"s": 1, "f": 2, "i": 0}}, {"E3": 60, "E5": 80, "E6": 90, "E10": 70}, "Sobrecarga en hombro y muñeca durante el corte de ferralla.", "Ajustar la mesa de corte y rotar con tareas de montaje."),
    ]
    for profile in estructuras:
        surveys_seed.append(make_survey(g1, *profile))

    albanileria = [
        ("2–5 años", "Mañana", 0, {"lumbar": {"s": 3, "f": 3, "i": 2}, "rodillas": {"s": 3, "f": 3, "i": 2}, "hombros": {"s": 2, "f": 2, "i": 1}}, {"E2": 100, "E4": 90, "E5": 70, "E7": 70, "E10": 80}, "Dolor lumbar y de rodilla por trabajo prolongado en cuclillas.", "Usar banquetas de rodilleras y alternar con trabajo de pie."),
        ("> 5 años", "Mañana", 0, {"lumbar": {"s": 2, "f": 3, "i": 1}, "munecas": {"s": 2, "f": 2, "i": 1}, "codos": {"s": 2, "f": 2, "i": 0}}, {"E4": 80, "E6": 90, "E7": 60, "E9": 50, "E10": 70}, "Molestia de muñeca con la llana y al transportar sacos.", "Herramientas más ligeras y carretilla para sacos."),
        ("< 6 meses", "Mañana", 1, {"rodillas": {"s": 2, "f": 2, "i": 1}, "lumbar": {"s": 2, "f": 2, "i": 1}}, {"E2": 80, "E4": 70, "E5": 50, "E10": 60}, "Fatiga en rodillas al final del turno de alicatado.", "Micro-pausas y cambios de postura."),
    ]
    for profile in albanileria:
        surveys_seed.append(make_survey(g2, *profile))

    instalaciones = [
        ("2–5 años", "Rotativo", 0, {"hombros": {"s": 3, "f": 3, "i": 2}, "cervical": {"s": 3, "f": 2, "i": 1}, "munecas": {"s": 2, "f": 3, "i": 1}}, {"E3": 80, "E5": 100, "E6": 90, "E9": 50, "E10": 80}, "Sobrecarga de hombro y cuello al montar conductos por encima de la cabeza.", "Usar plataformas elevadoras y brazos de soporte."),
        ("> 5 años", "Rotativo", 0, {"munecas": {"s": 3, "f": 3, "i": 2}, "codos": {"s": 2, "f": 2, "i": 1}, "hombros": {"s": 2, "f": 2, "i": 1}}, {"E5": 80, "E6": 100, "E10": 90}, "Dolor de muñeca y codo con el atornillador eléctrico.", "Alternar herramienta y usar suspensiones de brazo."),
        ("6–24 meses", "Rotativo", 1, {"cervical": {"s": 2, "f": 2, "i": 1}, "hombros": {"s": 2, "f": 2, "i": 0}}, {"E3": 70, "E5": 70, "E6": 60, "E10": 60}, "Cuello cargado durante el tendido de cable en bandeja.", "Subir el plano de trabajo y rotar con montaje en suelo."),
    ]
    for profile in instalaciones:
        surveys_seed.append(make_survey(g3, *profile))

    cur.executemany(
        """
        INSERT INTO surveys (cohort_id, tenure, shift, daily_hours, effective_rotation, symptoms_json, exposures_json, open_pain_tasks, open_proposals, submitted_at)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """,
        surveys_seed,
    )

    tech_seed = [
        (g1, "Hormigonado desde bomba y colocación con regla vibratoria", "REBA", json.dumps({"trunk": 4, "neck": 2, "legs": 3, "upper_arm": 4, "lower_arm": 2, "wrist": 2, "load": 2, "coupling": 1, "activity": 1}), "REBA = 10 / 15 — riesgo muy alto; actuar con prontitud", 88, "ROJO", "Equipo Técnico PRL", "2026-12-03"),
        (g1, "Encofrado y desencofrado de muros y losas", "NIOSH", json.dumps({"weight": 25, "lc": 23, "h": 45, "v": 30, "d": 80, "a": 45, "freq": 4, "duration": "2-8h", "coupling": "malo", "team": "1_persona"}), "RWL = 8,42 kg | LI = 2,97 — riesgo crítico dorsolumbar", 92, "MORADO", "Equipo Técnico PRL", "2026-12-03"),
        (g2, "Solado y alicatado con herramientas eléctricas", "OWAS", json.dumps({"back": 3, "arms": 2, "legs": 5, "load": 1}), "OWAS código 3251 — categoría 3; corrección tan pronto como sea posible", 68, "ROJO", "Equipo Técnico PRL", "2026-12-03"),
        (g3, "Atornillado y fijación con herramienta eléctrica", "RULA", json.dumps({"upper_arm": 3, "lower_arm": 2, "wrist": 3, "wrist_twist": 2, "neck": 3, "trunk": 2, "legs": 1, "muscle": 1, "force": 1}), "RULA = 6 / 7 — intervención a corto plazo", 73, "ROJO", "Equipo Técnico PRL", "2026-12-03"),
        (g1, "Encofrado y desencofrado de muros y losas", "EPR", json.dumps({"posture": "pie_inclinado", "duration_idx": 3, "micro_pauses": False}), "EPR nivel 3 — cribado positivo; aplicar evaluación específica", 64, "ROJO", "Equipo Técnico PRL", "2026-12-03"),
    ]
    tech_seed = [(task_id_by_name[item[1]],) + item for item in tech_seed]
    cur.executemany(
        """
        INSERT INTO technical_evals (task_id, cohort_id, task_name, method, inputs_json, result_summary, normalized_cbt, semaphore, evaluator, evaluated_at)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """,
        tech_seed,
    )

    causes_seed = [
        (g1, "Manipulación de sacos y paneles", "Carga manual y altura de trabajo", "M2. Equipos, útiles y cargas", "LI NIOSH > 2,5 -> sacos de 25 kg tomados a 30 cm del suelo -> ausencia de mesas elevadoras y ayudas de izado.", "No se planifica la manipulación con equipos auxiliares ni se limitan los pesos.", "Mesas elevadoras, reparto de cargas y plan de izado.", "2026-12-04"),
        (g2, "Alicatado y solado", "Postura de rodilla flexionada", "M1. Diseño del puesto y espacio", "OWAS categoría 3 -> tronco inclinado y rodilla apoyada -> superficie de trabajo a nivel de suelo.", "Diseño de la tarea sin alternancia postural ni útiles de apoyo.", "Banquetas de rodilleras, plataformas y rotación de tareas.", "2026-12-04"),
        (g3, "Montaje de conductos en altura", "Brazos sobre hombros", "M3. Método y secuencia operativa", "RULA 6 -> elevación mantenida de brazos -> montaje manual sin soporte auxiliar.", "Secuencia de montaje que obliga a sostener piezas por encima de la cabeza.", "Plataformas elevadoras, soportes de brazo y prefabricación.", "2026-12-04"),
    ]
    cur.executemany(
        """
        INSERT INTO root_causes (cohort_id, task_name, priority_factor, vector_6m, why_chain, root_cause, workshop_proposal, created_at)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?)
        """,
        causes_seed,
    )

    actions_seed = [
        (g1, "Sacos de 25 kg a ras de suelo", "Incorporar 4 mesas elevadoras y acordar sacos <= 15 kg con asas", "T - Ingeniería", 70, "Alta", "8.500 €", "Jefatura de obra / PRL", "2027-01-15", "En curso", 88.0, None, None, 1, "Pendiente de pedido y formación en su uso."),
        (g2, "Alicatado en rodilla flexionada", "Banquetas de rodilleras, plataformas y rotación cada 60 min", "S - Sustitución y organización", 60, "Alta", "1.200 €", "Encargado de albañilería", "2026-12-20", "Aprobada", 68.0, None, None, 1, "Validar con trabajadores antes de implantar."),
        (g3, "Montaje manual sobre cabeza", "Plataforma elevadora y soportes de brazo para conductos", "T - Ingeniería", 75, "Alta", "12.000 €", "Jefatura de instalaciones", "2027-01-10", "Propuesta", 73.0, None, None, 1, "Requiere revisión de espacio y maniobra en obra."),
    ]
    cur.executemany(
        """
        INSERT INTO action_plans (cohort_id, cause_ref, measure_title, stop_level, estimated_reduction_pct, viability, cost_estimate, responsible, due_date, status, icpe_pre, icpe_post, worker_validation_pct, no_new_risks, notes)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """,
        actions_seed,
    )

    for org_n, tier_n, seats_n, exp_n, c_at in [
        ("Titular Propietario PRISMA-ERGO", "OWNR", 99, "2029-12-31", "2026-12-01"),
        ("Obra Demostración Madrid Río S.L.", "CORP", 10, "2027-12-31", "2026-12-01"),
    ]:
        lkey = security_shield.generate_license_key(org_n, tier_n, seats_n, exp_n)
        can_id = security_shield.generate_canary_fingerprint(lkey, org_n)
        cur.execute(
            """
            INSERT INTO licenses (org_name, plan_tier, license_key, canary_id, max_seats, expires_ymd, is_active, created_at)
            VALUES (?, ?, ?, ?, ?, ?, 1, ?)
            """,
            (org_n, tier_n, lkey, can_id, seats_n, exp_n, c_at),
        )

    cur.executemany(
        """
        INSERT INTO security_events (event_type, client_ip, detail, created_at)
        VALUES (?, ?, ?, ?)
        """,
        [
            ("CONSTRUCTION_BUILD", "127.0.0.1", "Versión orientada exclusivamente a construcción.", "2026-12-05 09:00"),
            ("AUTH_ENABLED", "127.0.0.1", "API administrativa protegida con token de sesion HMAC.", "2026-12-05 09:00"),
            ("DISCLAIMER_ACTIVE", "127.0.0.1", "Aviso de no sustitucion de formacion ni obligaciones de PRL visible en producto e informes.", "2026-12-05 09:00"),
        ],
    )


def compute_cohort_analytics(cohort_row, surveys_rows, tech_rows, tasks_rows, min_anon: int):
    n = len(surveys_rows)
    headcount = max(1, cohort_row["headcount"])
    participation_pct = round(min(100.0, (n / headcount) * 100.0), 1)
    anon_protected = n < min_anon
    task_ids = {task["id"] for task in tasks_rows}
    linked_tech_rows = [evaluation for evaluation in tech_rows if evaluation.get("task_id") in task_ids]

    region_stats = []
    exposures_stats = []

    if n == 0 or anon_protected:
        # Return zeroed/shielded details when under RGPD minimum threshold
        for r_key, r_label in REGIONS:
            region_stats.append({
                "key": r_key,
                "label": r_label,
                "pps": 0.0,
                "prevalence_pct": 0.0,
                "severe_limit_pct": 0.0,
                "semaphore": "VERDE",
            })
        for e_key, e_label, linked in EXPOSURES:
            exposures_stats.append({
                "key": e_key,
                "label": e_label,
                "linked_regions": linked.split(","),
                "idec": 0.0,
                "high_dose_pct": 0.0,
                "semaphore": "VERDE",
            })
        cbt_max = max([float(t["normalized_cbt"]) for t in linked_tech_rows], default=0.0)
        icpe_global = round(cbt_max, 1)
        return {
            "n_responses": n,
            "participation_pct": participation_pct,
            "representativity_ok": participation_pct >= 60.0,
            "anon_shield_active": anon_protected,
            "regions": region_stats,
            "exposures": exposures_stats,
            "priorities": [],
            "pps_top": 0.0,
            "idec_top": 0.0,
            "cbt_top": round(cbt_max, 1),
            "icpe_global": icpe_global,
            "semaphore": semaphore_from_score(icpe_global),
            "open_comments": [],
        }

    # Compute PPS per anatomical region
    parsed_surveys = []
    for s in surveys_rows:
        parsed_surveys.append({
            "sym": json.loads(s["symptoms_json"]),
            "exp": json.loads(s["exposures_json"]),
            "pain": s["open_pain_tasks"],
            "prop": s["open_proposals"],
        })

    region_map = {}
    for r_key, r_label in REGIONS:
        csi_list = []
        any_sym = 0
        severe_lim = 0
        for ps in parsed_surveys:
            item = ps["sym"].get(r_key, {"s": 0, "f": 0, "i": 0})
            sv = float(item.get("s", 0))
            fv = float(item.get("f", 0))
            iv = float(item.get("i", 0))
            if sv > 0:
                any_sym += 1
            if iv >= 2:
                severe_lim += 1
            csi = ((sv / 3.0) * 0.45 + (fv / 3.0) * 0.35 + (iv / 2.0) * 0.20) * 100.0
            csi_list.append(csi)

        mean_csi = sum(csi_list) / n
        prev_pct = (any_sym / n) * 100.0
        sev_pct = (severe_lim / n) * 100.0
        # Critical functional impact boost (original PRISMA-ERGO formula)
        boost = min(18.0, max(0.0, (sev_pct - 15.0) * 0.55))
        pps = round(min(100.0, mean_csi + boost), 1)
        st = {
            "key": r_key,
            "label": r_label,
            "pps": pps,
            "prevalence_pct": round(prev_pct, 1),
            "severe_limit_pct": round(sev_pct, 1),
            "semaphore": semaphore_from_score(pps),
        }
        region_stats.append(st)
        region_map[r_key] = st

    # Compute IDEC per exposure factor
    cbt_max = max([float(t["normalized_cbt"]) for t in linked_tech_rows], default=0.0)
    has_tech = bool(linked_tech_rows)

    task_exposure_map = {}
    for task in tasks_rows:
        try:
            task_exposure_map[task["id"]] = set(json.loads(task.get("exposure_keys_json") or "[]"))
        except (TypeError, json.JSONDecodeError):
            task_exposure_map[task["id"]] = set()

    priorities = []
    for e_key, e_label, linked in EXPOSURES:
        vals = [float(ps["exp"].get(e_key, 0)) for ps in parsed_surveys]
        idec = round(sum(vals) / n, 1)
        high_dose = round((sum(1 for v in vals if v >= 50.0) / n) * 100.0, 1)
        linked_list = [x.strip() for x in linked.split(",") if x.strip()]
        linked_pps = max([region_map[rk]["pps"] for rk in linked_list if rk in region_map], default=0.0)

        # Una evaluación técnica sólo influye en las exposiciones de su tarea.
        matched_values = []
        for evaluation in linked_tech_rows:
            task_id = evaluation.get("task_id")
            if task_id and e_key in task_exposure_map.get(task_id, set()):
                matched_values.append(float(evaluation["normalized_cbt"]))
        matched_cbt = max(matched_values) if matched_values else None

        if matched_cbt is not None:
            icpe_item = round(0.35 * linked_pps + 0.30 * idec + 0.35 * matched_cbt, 1)
        else:
            icpe_item = round(0.52 * linked_pps + 0.48 * idec, 1)

        exp_obj = {
            "key": e_key,
            "label": e_label,
            "linked_regions": linked_list,
            "idec": idec,
            "high_dose_pct": high_dose,
            "linked_pps": linked_pps,
            "matched_cbt": matched_cbt,
            "icpe": icpe_item,
            "semaphore": semaphore_from_score(icpe_item),
        }
        exposures_stats.append(exp_obj)
        priorities.append(exp_obj)

    priorities.sort(key=lambda x: x["icpe"], reverse=True)

    # Top-2 convergence for Cohort global ICPE
    pps_sorted = sorted([r["pps"] for r in region_stats], reverse=True)
    idec_sorted = sorted([e["idec"] for e in exposures_stats], reverse=True)
    pps_top = round(sum(pps_sorted[:2]) / max(1, len(pps_sorted[:2])), 1)
    idec_top = round(sum(idec_sorted[:2]) / max(1, len(idec_sorted[:2])), 1)

    if has_tech:
        icpe_global = round(0.35 * pps_top + 0.30 * idec_top + 0.35 * cbt_max, 1)
    else:
        icpe_global = round(0.52 * pps_top + 0.48 * idec_top, 1)

    open_comments = [
        {"pain": ps["pain"], "proposal": ps["prop"]}
        for ps in parsed_surveys
        if ps["pain"] or ps["prop"]
    ]

    return {
        "n_responses": n,
        "participation_pct": participation_pct,
        "representativity_ok": participation_pct >= 60.0,
        "anon_shield_active": False,
        "regions": region_stats,
        "exposures": exposures_stats,
        "priorities": priorities,
        "pps_top": pps_top,
        "idec_top": idec_top,
        "cbt_top": round(cbt_max, 1),
        "icpe_global": icpe_global,
        "semaphore": semaphore_from_score(icpe_global),
        "open_comments": open_comments,
    }


def build_full_state():
    conn = get_conn()
    cur = conn.cursor()

    study = dict(cur.execute("SELECT * FROM study_info WHERE id = 1").fetchone())
    min_anon = int(study["min_anon_responses"])

    cohorts_raw = [dict(r) for r in cur.execute("SELECT * FROM cohorts ORDER BY id ASC").fetchall()]
    tasks_raw = [dict(r) for r in cur.execute("SELECT * FROM tasks ORDER BY id ASC").fetchall()]
    surveys_raw = [dict(r) for r in cur.execute("SELECT * FROM surveys ORDER BY id ASC").fetchall()]
    tech_raw = [dict(r) for r in cur.execute("SELECT * FROM technical_evals ORDER BY id DESC").fetchall()]
    causes_raw = [dict(r) for r in cur.execute("SELECT * FROM root_causes ORDER BY id DESC").fetchall()]
    actions_raw = [dict(r) for r in cur.execute("SELECT * FROM action_plans ORDER BY id DESC").fetchall()]
    licenses_raw = [dict(r) for r in cur.execute("SELECT * FROM licenses ORDER BY id ASC").fetchall()]

    conn.close()

    today_ymd = datetime.now().strftime("%Y-%m-%d")
    active_lic = next(
        (l for l in licenses_raw if l["is_active"] and l["expires_ymd"] >= today_ymd),
        None,
    )
    active_lkey = active_lic["canary_id"] if active_lic else None

    cohorts_enriched = []
    for c in cohorts_raw:
        cid = c["id"]
        c_surveys = [s for s in surveys_raw if s["cohort_id"] == cid]
        c_tech = [t for t in tech_raw if t["cohort_id"] == cid]
        c_tasks = [t for t in tasks_raw if t["cohort_id"] == cid]
        c_causes = [rc for rc in causes_raw if rc["cohort_id"] == cid]
        c_actions = []
        for a in actions_raw:
            if a["cohort_id"] == cid:
                a_copy = dict(a)
                if a_copy["icpe_post"] is not None and a_copy["icpe_pre"] > 0:
                    a_copy["delta_rr_pct"] = round(((a_copy["icpe_pre"] - a_copy["icpe_post"]) / a_copy["icpe_pre"]) * 100.0, 1)
                else:
                    a_copy["delta_rr_pct"] = None
                c_actions.append(a_copy)

        analytics = compute_cohort_analytics(c, c_surveys, c_tech, c_tasks, min_anon)
        c_out = dict(c)
        c_out["analytics"] = analytics
        for task in c_tasks:
            try:
                task["exposure_keys"] = json.loads(task.get("exposure_keys_json") or "[]")
            except (TypeError, json.JSONDecodeError):
                task["exposure_keys"] = []
        c_out["tasks"] = c_tasks
        c_out["technical_evals"] = c_tech
        c_out["root_causes"] = c_causes
        c_out["action_plans"] = c_actions
        c_out["report_seal"] = (
            security_shield.sign_report_document(
                study["company_name"], c["code"], analytics["icpe_global"], active_lkey
            )
            if active_lkey
            else None
        )
        cohorts_enriched.append(c_out)

    # Global executive summary
    total_headcount = sum(c["headcount"] for c in cohorts_enriched)
    total_surveys = sum(c["analytics"]["n_responses"] for c in cohorts_enriched)
    avg_icpe = round(
        sum(c["analytics"]["icpe_global"] for c in cohorts_enriched) / max(1, len(cohorts_enriched)),
        1,
    )
    verified_deltas = [
        a["delta_rr_pct"]
        for c in cohorts_enriched
        for a in c["action_plans"]
        if a["delta_rr_pct"] is not None
    ]
    avg_delta_rr = round(sum(verified_deltas) / len(verified_deltas), 1) if verified_deltas else 0.0

    return {
        "study": study,
        "catalogs": {
            "regions": [{"key": k, "label": lbl} for k, lbl in REGIONS],
            "exposures": [{"key": k, "label": lbl, "linked": lnk.split(",")} for k, lbl, lnk in EXPOSURES],
        },
        "summary": {
            "cohorts_count": len(cohorts_enriched),
            "total_headcount": total_headcount,
            "total_surveys": total_surveys,
            "global_participation_pct": round((total_surveys / max(1, total_headcount)) * 100.0, 1),
            "avg_icpe": avg_icpe,
            "global_semaphore": semaphore_from_score(avg_icpe),
            "total_actions": len(actions_raw),
            "verified_actions": len(verified_deltas),
            "avg_delta_rr_pct": avg_delta_rr,
        },
        "cohorts": cohorts_enriched,
        "license": {
            "valid": active_lic is not None,
            "org_name": active_lic["org_name"] if active_lic else None,
            "plan_tier": active_lic["plan_tier"] if active_lic else None,
            "max_seats": active_lic["max_seats"] if active_lic else 0,
            "expires_ymd": active_lic["expires_ymd"] if active_lic else None,
        },
        "product": {
            "name": "PRISMA-ERGO Construcción",
            "version": "2.2.1",
            "sector": "construccion",
            "disclaimer": (
                "Herramienta de apoyo a la prevención. No sustituye la formación en prevención de riesgos, "
                "la evaluación de riesgos, la vigilancia de la salud, la supervisión técnica, el uso de EPI, "
                "los permisos de trabajo ni el cumplimiento de las obligaciones legales. No es un diagnóstico médico."
            ),
        },
    }


MIME_TYPES = {
    ".html": "text/html; charset=utf-8",
    ".css": "text/css; charset=utf-8",
    ".js": "application/javascript; charset=utf-8",
    ".json": "application/json; charset=utf-8",
    ".md": "text/markdown; charset=utf-8",
    ".svg": "image/svg+xml",
    ".png": "image/png",
    ".ico": "image/x-icon",
    ".docx": "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
    ".xlsx": "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
}


def validate_exposure_keys(value) -> tuple[list[str], str | None]:
    if not isinstance(value, list):
        return [], "exposure_keys debe ser una lista"
    allowed = {key for key, _, _ in EXPOSURES}
    clean = []
    for item in value:
        key = str(item).strip().upper()
        if key not in allowed:
            return [], f"Exposición no válida: {key}"
        if key not in clean:
            clean.append(key)
    return clean, None


def validate_survey_payload(data: dict, conn: sqlite3.Connection):
    try:
        cid = int(data.get("cohort_id"))
    except Exception:
        return None, "cohort_id debe ser un entero válido"
    row = conn.execute("SELECT * FROM cohorts WHERE id = ?", (cid,)).fetchone()
    if not row:
        return None, "Colectivo no encontrado"
    token = (data.get("survey_token") or "").strip().upper()
    if not token or token != row["survey_token"].upper():
        return None, "Código de encuesta no válido para este colectivo"

    symptoms = data.get("symptoms")
    exposures = data.get("exposures")
    if not isinstance(symptoms, dict) or not isinstance(exposures, dict):
        return None, "symptoms y exposures deben ser objetos JSON"

    clean_sym = {}
    for rkey, _ in REGIONS:
        item = symptoms.get(rkey, {"s": 0, "f": 0, "i": 0})
        if not isinstance(item, dict):
            return None, f"Síntomas inválidos para {rkey}"
        clean_item = {}
        for key, maximum in (("s", 3), ("f", 3), ("i", 2)):
            value = item.get(key, 0)
            if isinstance(value, bool) or not isinstance(value, (int, float)):
                return None, f"{rkey}.{key} debe ser numérico"
            if not math.isfinite(value) or value < 0 or value > maximum or int(value) != value:
                return None, f"{rkey}.{key} debe ser un entero entre 0 y {maximum}"
            clean_item[key] = int(value)
        clean_sym[rkey] = clean_item

    clean_exp = {}
    for ekey, _, _ in EXPOSURES:
        value = exposures.get(ekey, 0)
        if isinstance(value, bool) or not isinstance(value, (int, float)):
            return None, f"{ekey} debe ser numérico"
        if not math.isfinite(value) or value < 0 or value > 100:
            return None, f"{ekey} debe estar entre 0 y 100"
        clean_exp[ekey] = round(float(value), 1)

    try:
        daily_hours = float(data.get("daily_hours", 8.0))
    except Exception:
        return None, "daily_hours debe ser numérico"
    if not math.isfinite(daily_hours) or daily_hours <= 0 or daily_hours > 24:
        return None, "daily_hours debe estar entre 0 y 24"

    pain = str(data.get("open_pain_tasks") or "").strip()
    proposals = str(data.get("open_proposals") or "").strip()
    if len(pain) > 2000 or len(proposals) > 2000:
        return None, "El texto libre no puede superar 2000 caracteres"

    return {
        "cohort_id": cid,
        "tenure": str(data.get("tenure") or "2–5 años")[:40],
        "shift": str(data.get("shift") or "Mañana")[:40],
        "daily_hours": daily_hours,
        "effective_rotation": 1 if data.get("effective_rotation") else 0,
        "symptoms": clean_sym,
        "exposures": clean_exp,
        "open_pain_tasks": pain,
        "open_proposals": proposals,
    }, None


class PrismaErgoHandler(BaseHTTPRequestHandler):
    def log_message(self, fmt, *args):
        print(f"[{self.log_date_time_string()}] {fmt % args}", flush=True)

    def _client_ip(self) -> str:
        peer = self.client_address[0] if self.client_address else "0.0.0.0"
        trust_proxy = os.environ.get("PRISMA_TRUST_PROXY") == "1" or peer in ("127.0.0.1", "::1")
        if trust_proxy:
            xff = (self.headers.get("X-Forwarded-For") or "").split(",")[0].strip()
            if xff:
                return xff[:64]
        return peer[:64]

    def _log_sec_event(self, event_type: str, detail: str):
        try:
            conn = get_conn()
            conn.execute(
                "INSERT INTO security_events (event_type, client_ip, detail, created_at) VALUES (?, ?, ?, ?)",
                (event_type[:40], self._client_ip(), detail[:240], datetime.now().strftime("%Y-%m-%d %H:%M:%S")),
            )
            conn.commit()
            conn.close()
        except Exception:
            pass

    def _send_common_headers(self, status=200, content_type="application/json; charset=utf-8", extra_headers=None):
        self.send_response(status)
        self.send_header("Content-Type", content_type)
        origin = self.headers.get("Origin")
        allowed_origin = os.environ.get("PRISMA_ALLOWED_ORIGIN", "")
        if allowed_origin and origin == allowed_origin:
            self.send_header("Access-Control-Allow-Origin", allowed_origin)
            self.send_header("Vary", "Origin")
        self.send_header("Access-Control-Allow-Methods", "GET, POST, PUT, PATCH, DELETE, OPTIONS")
        self.send_header("Access-Control-Allow-Headers", "Content-Type, Authorization")
        self.send_header("Cache-Control", "private, no-store")
        self.send_header("X-Content-Type-Options", "nosniff")
        self.send_header("X-Frame-Options", "SAMEORIGIN")
        self.send_header("Referrer-Policy", "same-origin")
        self.send_header("Permissions-Policy", "camera=(), microphone=(), geolocation=()")
        self.send_header("Cross-Origin-Resource-Policy", "same-origin")
        self.send_header("X-Robots-Tag", "noindex, nofollow, noarchive, nosnippet")
        self.send_header(
            "Content-Security-Policy",
            "default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; "
            "img-src 'self' data:; connect-src 'self'; object-src 'none'; base-uri 'self'; form-action 'self'",
        )
        if extra_headers:
            for key, value in extra_headers.items():
                self.send_header(key, value)
        self.end_headers()

    def _send_json(self, payload, status=200):
        raw = json.dumps(payload, ensure_ascii=False).encode("utf-8")
        self._send_common_headers(
            status=status,
            content_type="application/json; charset=utf-8",
            extra_headers={"Content-Length": str(len(raw))},
        )
        self.wfile.write(raw)

    def _read_json(self):
        try:
            length = int(self.headers.get("Content-Length", "0"))
        except Exception as exc:
            raise ValueError("Content-Length inválido") from exc
        if length <= 0:
            return {}
        if length > MAX_BODY_BYTES:
            raise ValueError("El cuerpo de la petición supera el máximo de 1 MB")
        body = self.rfile.read(length).decode("utf-8")
        data = json.loads(body) if body else {}
        if not isinstance(data, dict):
            raise ValueError("El cuerpo JSON debe ser un objeto")
        return data

    def _rate_limit(self, path: str, limit: int | None = None):
        if limit is None:
            limit = 30 if path == "/api/login" else 120
        ok, count = RATE_LIMITER.allow(f"{self._client_ip()}:{path}", limit=limit, window_sec=60)
        if not ok:
            self._log_sec_event("RATE_LIMIT_BLOCK", f"Exceso de peticiones ({count}/min) en {path}")
            self._send_json({"error": "Demasiadas solicitudes por minuto"}, status=429)
            return False
        return True

    def _active_license(self):
        conn = get_conn()
        try:
            row = conn.execute(
                "SELECT * FROM licenses WHERE is_active = 1 AND expires_ymd >= ? ORDER BY id DESC LIMIT 1",
                (datetime.now().strftime("%Y-%m-%d"),),
            ).fetchone()
            return dict(row) if row else None
        finally:
            conn.close()

    def _require_auth(self):
        auth = self.headers.get("Authorization", "")
        token = auth[7:] if auth.startswith("Bearer ") else ""
        if not security_shield.verify_admin_token(token):
            self._send_json({"error": "No autenticado. Inicia sesión de nuevo."}, status=401)
            return False
        if not self._active_license():
            self._send_json({"error": "No hay una licencia activa y vigente."}, status=402)
            return False
        return True

    def do_OPTIONS(self):
        self._send_common_headers(status=204)

    def do_HEAD(self):
        self._send_common_headers(status=200, content_type="text/html; charset=utf-8", extra_headers={"Content-Length": "0"})

    def do_GET(self):
        parsed = urllib.parse.urlparse(self.path)
        path = urllib.parse.unquote(parsed.path)
        if path.startswith("/api/") and not self._rate_limit(path):
            return

        if path == "/api/state":
            if not self._require_auth():
                return
            return self._send_json(build_full_state())

        if path == "/api/admin/security":
            if not self._require_auth():
                return
            conn = get_conn()
            licenses_raw = [dict(r) for r in conn.execute("SELECT * FROM licenses ORDER BY id ASC")]
            events = [dict(r) for r in conn.execute("SELECT * FROM security_events ORDER BY id DESC LIMIT 50")]
            conn.close()
            licenses = []
            for item in licenses_raw:
                key = item["license_key"]
                licenses.append({
                    **item,
                    "license_key": f"{key[:14]}…{key[-4:]}",
                })
            return self._send_json({"licenses": licenses, "events": events, "product": build_full_state()["product"]})

        if path == "/api/qr":
            qs = urllib.parse.parse_qs(parsed.query)
            text = (qs.get("text") or ["https://prisma-ergo.es"])[0]
            if len(text.encode("utf-8")) > 134:
                return self._send_json({"error": "El texto del QR supera 134 bytes UTF-8"}, status=400)
            try:
                svg = qr_svg.make_qr_svg(text, box_size=6, border=3).encode("utf-8")
            except ValueError as exc:
                return self._send_json({"error": str(exc)}, status=400)
            self._send_common_headers(
                status=200,
                content_type="image/svg+xml; charset=utf-8",
                extra_headers={"Content-Length": str(len(svg))},
            )
            self.wfile.write(svg)
            return

        if path == "/api/public-cohort":
            qs = urllib.parse.parse_qs(parsed.query)
            token = (qs.get("token") or [""])[0].strip().upper()
            conn = get_conn()
            study = dict(conn.execute("SELECT company_name, work_center FROM study_info WHERE id = 1").fetchone())
            row = conn.execute(
                "SELECT id, code, name, department FROM cohorts WHERE UPPER(survey_token) = ?",
                (token,),
            ).fetchone()
            conn.close()
            if not row:
                return self._send_json({"error": "Código de puesto no encontrado. Verifica el cartel QR de tu obra."}, status=404)
            return self._send_json({"study": study, "cohort": dict(row)})

        if path.startswith("/docs/"):
            fname = os.path.basename(path)
            fpath = os.path.join(DOCS_DIR, fname)
            if os.path.isfile(fpath):
                ext = os.path.splitext(fname)[1].lower()
                ctype = MIME_TYPES.get(ext, "application/octet-stream")
                with open(fpath, "rb") as handle:
                    data = handle.read()
                self._send_common_headers(
                    status=200,
                    content_type=ctype,
                    extra_headers={
                        "Content-Length": str(len(data)),
                        "Content-Disposition": f'attachment; filename="{fname}"',
                    },
                )
                self.wfile.write(data)
                return
            return self._send_json({"error": "Archivo documental no encontrado"}, status=404)

        rel = "index.html" if path in ("/", "") else path.lstrip("/")
        target = os.path.normpath(os.path.join(PUBLIC_DIR, rel))
        if os.path.commonpath([PUBLIC_DIR, target]) != PUBLIC_DIR or not os.path.isfile(target):
            target = os.path.join(PUBLIC_DIR, "index.html")
        ext = os.path.splitext(target)[1].lower()
        ctype = MIME_TYPES.get(ext, "text/plain; charset=utf-8")
        with open(target, "rb") as handle:
            data = handle.read()
        self._send_common_headers(status=200, content_type=ctype, extra_headers={"Content-Length": str(len(data))})
        self.wfile.write(data)

    def do_POST(self):
        parsed = urllib.parse.urlparse(self.path)
        path = parsed.path
        if not self._rate_limit(path):
            return
        try:
            data = self._read_json()
        except Exception as exc:
            return self._send_json({"error": f"JSON inválido: {exc}"}, status=400)

        if path == "/api/login":
            token = security_shield.issue_admin_token(data.get("password", ""))
            if not token:
                self._log_sec_event("LOGIN_FAILED", "Contraseña administrativa incorrecta")
                return self._send_json({"error": "Contraseña incorrecta"}, status=401)
            return self._send_json({"token": token, "expires_in": security_shield.TOKEN_TTL_SECONDS})

        public_paths = {"/api/surveys", "/api/verify-license", "/api/verify-seal", "/api/security-event"}
        if path not in public_paths and not self._require_auth():
            return

        if path == "/api/reset-demo":
            if os.environ.get("PRISMA_ENABLE_DEMO_RESET") != "1":
                return self._send_json({"error": "El restablecimiento de demo está deshabilitado"}, status=403)
            init_db(force_reset=True)
            return self._send_json(build_full_state())

        conn = get_conn()
        cur = conn.cursor()
        try:
            if path == "/api/cohorts":
                name = str(data.get("name") or "").strip()
                if not name or len(name) > 160:
                    return self._send_json({"error": "El nombre del colectivo es obligatorio (máx. 160)"}, status=400)
                code = str(data.get("code") or f"GES-{cur.execute('SELECT COUNT(*)+1 FROM cohorts').fetchone()[0]:02d}").strip()
                try:
                    headcount = int(data.get("headcount", 10))
                except Exception:
                    return self._send_json({"error": "headcount debe ser un entero"}, status=400)
                if headcount < 1 or headcount > 10000:
                    return self._send_json({"error": "headcount debe estar entre 1 y 10000"}, status=400)
                token = "PRISMA-" + secrets.token_urlsafe(12).upper()
                cur.execute(
                    """
                    INSERT INTO cohorts (code, name, department, headcount, shift_pattern, rotation_level, description, survey_token, created_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    (
                        code[:40], name, str(data.get("department") or "Obra")[:80], headcount,
                        str(data.get("shift_pattern") or "Jornada completa (8 h)")[:120],
                        str(data.get("rotation_level") or "Sin rotación")[:160],
                        str(data.get("description") or "")[:1000], token, datetime.now().strftime("%Y-%m-%d"),
                    ),
                )
                conn.commit()
                return self._send_json(build_full_state(), status=201)

            if path == "/api/tasks":
                clean, error = validate_survey_payload({"cohort_id": data.get("cohort_id"), "survey_token": data.get("survey_token"), "symptoms": {}, "exposures": {}}, conn)
                if error:
                    return self._send_json({"error": error}, status=400)
                name = str(data.get("name") or "").strip()
                if not name or len(name) > 200:
                    return self._send_json({"error": "El nombre de la tarea es obligatorio (máx. 200)"}, status=400)
                try:
                    duration = int(data.get("duration_min", 60))
                except Exception:
                    return self._send_json({"error": "duration_min debe ser un entero"}, status=400)
                if duration < 5 or duration > 720:
                    return self._send_json({"error": "duration_min debe estar entre 5 y 720"}, status=400)
                exposure_keys, exposure_error = validate_exposure_keys(data.get("exposure_keys", []))
                if exposure_error:
                    return self._send_json({"error": exposure_error}, status=400)
                cur.execute(
                    """
                    INSERT INTO tasks (cohort_id, name, duration_min, frequency_desc, posture_summary, rotation_notes, exposure_keys_json)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    """,
                    (
                        clean["cohort_id"], name, duration,
                        str(data.get("frequency_desc") or "Habitual")[:160],
                        str(data.get("posture_summary") or "")[:500],
                        str(data.get("rotation_notes") or "")[:500],
                        json.dumps(exposure_keys),
                    ),
                )
                conn.commit()
                return self._send_json(build_full_state(), status=201)

            if path == "/api/surveys":
                clean, error = validate_survey_payload(data, conn)
                if error:
                    return self._send_json({"error": error}, status=400)
                cur.execute(
                    """
                    INSERT INTO surveys (cohort_id, tenure, shift, daily_hours, effective_rotation, symptoms_json, exposures_json, open_pain_tasks, open_proposals, submitted_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    (
                        clean["cohort_id"], clean["tenure"], clean["shift"], clean["daily_hours"],
                        clean["effective_rotation"], json.dumps(clean["symptoms"]), json.dumps(clean["exposures"]),
                        clean["open_pain_tasks"], clean["open_proposals"], datetime.now().strftime("%Y-%m-%d"),
                    ),
                )
                conn.commit()
                return self._send_json({"ok": True, "message": "Encuesta registrada. Gracias por participar."}, status=201)

            if path == "/api/technical-evals":
                method = str(data.get("method") or "").strip().upper()
                if method not in CONSTRUCTION_METHODS:
                    return self._send_json({"error": "Método no permitido en esta versión"}, status=400)
                try:
                    cid = int(data.get("cohort_id"))
                    task_id = int(data.get("task_id"))
                except Exception:
                    return self._send_json({"error": "cohort_id o task_id inválidos"}, status=400)
                if not cur.execute("SELECT 1 FROM cohorts WHERE id = ?", (cid,)).fetchone():
                    return self._send_json({"error": "Colectivo no encontrado"}, status=404)
                task_row = cur.execute("SELECT * FROM tasks WHERE id = ? AND cohort_id = ?", (task_id, cid)).fetchone()
                if not task_row:
                    return self._send_json({"error": "La tarea no pertenece al colectivo indicado"}, status=404)
                if not isinstance(data.get("inputs"), dict):
                    return self._send_json({"error": "inputs debe ser un objeto"}, status=400)
                try:
                    result = ergonomics.calculate(method, data["inputs"])
                except ValueError as exc:
                    return self._send_json({"error": str(exc)}, status=400)
                summary = result["summary"]
                cbt = result["cbt"]
                cur.execute(
                    """
                    INSERT INTO technical_evals (task_id, cohort_id, task_name, method, inputs_json, result_summary, normalized_cbt, semaphore, evaluator, evaluated_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    (
                        task_id, cid, task_row["name"], method,
                        json.dumps(data["inputs"]), summary, round(float(cbt), 1), result["semaphore"],
                        str(data.get("evaluator") or "Equipo Técnico PRL")[:160], datetime.now().strftime("%Y-%m-%d"),
                    ),
                )
                conn.commit()
                return self._send_json(build_full_state(), status=201)

            if path == "/api/causes":
                try:
                    cid = int(data.get("cohort_id"))
                except Exception:
                    return self._send_json({"error": "cohort_id inválido"}, status=400)
                if not cur.execute("SELECT 1 FROM cohorts WHERE id = ?", (cid,)).fetchone():
                    return self._send_json({"error": "Colectivo no encontrado"}, status=404)
                cur.execute(
                    """
                    INSERT INTO root_causes (cohort_id, task_name, priority_factor, vector_6m, why_chain, root_cause, workshop_proposal, created_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    (
                        cid, str(data.get("task_name") or "Tarea de obra")[:200],
                        str(data.get("priority_factor") or "")[:200], str(data.get("vector_6m") or "M1. Diseño del puesto y espacio")[:120],
                        str(data.get("why_chain") or "")[:1500], str(data.get("root_cause") or "")[:1000],
                        str(data.get("workshop_proposal") or "")[:1000], datetime.now().strftime("%Y-%m-%d"),
                    ),
                )
                conn.commit()
                return self._send_json(build_full_state(), status=201)

            if path == "/api/actions":
                try:
                    cid = int(data.get("cohort_id"))
                    icpe_pre = float(data.get("icpe_pre", 60.0))
                    reduction = int(data.get("estimated_reduction_pct", 65))
                except Exception:
                    return self._send_json({"error": "Datos numéricos inválidos"}, status=400)
                if not cur.execute("SELECT 1 FROM cohorts WHERE id = ?", (cid,)).fetchone():
                    return self._send_json({"error": "Colectivo no encontrado"}, status=404)
                title = str(data.get("measure_title") or "").strip()
                if not title or len(title) > 300:
                    return self._send_json({"error": "measure_title es obligatorio (máx. 300)"}, status=400)
                if not 0 <= icpe_pre <= 100 or not 0 <= reduction <= 100:
                    return self._send_json({"error": "ICPE y reducción deben estar entre 0 y 100"}, status=400)
                status = str(data.get("status") or "Propuesta")
                if status not in {"Propuesta", "Aprobada", "En curso", "Implantada", "Verificada"}:
                    return self._send_json({"error": "Estado de medida no válido"}, status=400)
                cur.execute(
                    """
                    INSERT INTO action_plans (cohort_id, cause_ref, measure_title, stop_level, estimated_reduction_pct, viability, cost_estimate, responsible, due_date, status, icpe_pre, icpe_post, worker_validation_pct, no_new_risks, notes)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    (
                        cid, str(data.get("cause_ref") or "Factor prioritario")[:300], title,
                        str(data.get("stop_level") or "T - Ingeniería")[:80], reduction,
                        str(data.get("viability") or "Alta")[:40], str(data.get("cost_estimate") or "Por presupuestar")[:80],
                        str(data.get("responsible") or "Dirección / PRL")[:160], str(data.get("due_date") or datetime.now().strftime("%Y-%m-%d"))[:10],
                        status, icpe_pre, None, None, 1 if data.get("no_new_risks", True) else 0,
                        str(data.get("notes") or "")[:1500],
                    ),
                )
                conn.commit()
                return self._send_json(build_full_state(), status=201)

            if path == "/api/licenses":
                org_name = str(data.get("org_name") or "").strip()
                if not org_name or len(org_name) > 160:
                    return self._send_json({"error": "org_name es obligatorio (máx. 160)"}, status=400)
                try:
                    seats = int(data.get("max_seats", 3))
                except Exception:
                    return self._send_json({"error": "max_seats debe ser un entero"}, status=400)
                if not 1 <= seats <= 999:
                    return self._send_json({"error": "max_seats debe estar entre 1 y 999"}, status=400)
                tier = str(data.get("plan_tier") or "PRO").strip().upper()[:4]
                expires = str(data.get("expires_ymd") or "2027-12-31").strip()
                lkey = security_shield.generate_license_key(org_name, tier, seats, expires)
                can_id = security_shield.generate_canary_fingerprint(lkey, org_name)
                cur.execute(
                    """
                    INSERT INTO licenses (org_name, plan_tier, license_key, canary_id, max_seats, expires_ymd, is_active, created_at)
                    VALUES (?, ?, ?, ?, ?, ?, 1, ?)
                    """,
                    (org_name, tier, lkey, can_id, seats, expires, datetime.now().strftime("%Y-%m-%d")),
                )
                self._log_sec_event("LICENSE_ISSUED", f"Emitida licencia para {org_name}")
                conn.commit()
                return self._send_json(build_full_state(), status=201)

            if path == "/api/licenses/toggle":
                try:
                    lid = int(data.get("id"))
                except Exception:
                    return self._send_json({"error": "id de licencia inválido"}, status=400)
                row = cur.execute("SELECT * FROM licenses WHERE id = ?", (lid,)).fetchone()
                if not row:
                    return self._send_json({"error": "Licencia no encontrada"}, status=404)
                new_state = 0 if row["is_active"] else 1
                cur.execute("UPDATE licenses SET is_active = ? WHERE id = ?", (new_state, lid))
                self._log_sec_event("LICENSE_REVOKED" if new_state == 0 else "LICENSE_REACTIVATED", f"Licencia {row['canary_id']} de {row['org_name']}")
                conn.commit()
                return self._send_json(build_full_state())

            if path == "/api/verify-license":
                lkey = str(data.get("license_key") or "").strip()
                org_name = str(data.get("org_name") or "").strip()
                res = security_shield.verify_license_key(lkey, org_name)
                db_row = cur.execute("SELECT is_active, expires_ymd FROM licenses WHERE license_key = ?", (lkey,)).fetchone()
                if res["valid"] and (not db_row or not db_row["is_active"] or db_row["expires_ymd"] < datetime.now().strftime("%Y-%m-%d")):
                    res = {"valid": False, "reason": "Clave no registrada, revocada o expirada"}
                if not res["valid"]:
                    self._log_sec_event("INVALID_KEY_CHECK", f"Clave no válida: {res['reason']}")
                return self._send_json(res)

            if path == "/api/verify-seal":
                try:
                    score = float(data.get("icpe_score"))
                except Exception:
                    return self._send_json({"error": "icpe_score inválido"}, status=400)
                ok = security_shield.verify_report_seal(
                    str(data.get("company_name") or ""), str(data.get("cohort_code") or ""), score,
                    str(data.get("license_ref") or ""), str(data.get("issued_date") or ""),
                    str(data.get("seal_code") or ""),
                )
                return self._send_json({
                    "valid": ok,
                    "message": "Sello auténtico" if ok else "El sello no coincide con los datos aportados",
                })

            if path == "/api/security-event":
                cur.execute(
                    "INSERT INTO security_events (event_type, client_ip, detail, created_at) VALUES (?, ?, ?, ?)",
                    (
                        str(data.get("event_type") or "CLIENT_GUARD")[:40], self._client_ip(),
                        str(data.get("detail") or "Evento de protección cliente")[:220], datetime.now().strftime("%Y-%m-%d %H:%M:%S"),
                    ),
                )
                conn.commit()
                return self._send_json({"ok": True})

            return self._send_json({"error": "Ruta POST no reconocida"}, status=404)
        finally:
            conn.close()

    def do_PUT(self):
        parsed = urllib.parse.urlparse(self.path)
        parts = [part for part in parsed.path.split("/") if part]
        if not self._rate_limit(parsed.path) or not self._require_auth():
            return
        try:
            data = self._read_json()
        except Exception as exc:
            return self._send_json({"error": f"JSON inválido: {exc}"}, status=400)
        if len(parts) == 3 and parts[0] == "api" and parts[1] == "technical-evals":
            try:
                evaluation_id = int(parts[2])
                task_id = int(data.get("task_id"))
            except Exception:
                return self._send_json({"error": "ID de evaluación o task_id inválido"}, status=400)
            conn = get_conn()
            evaluation = conn.execute("SELECT * FROM technical_evals WHERE id = ?", (evaluation_id,)).fetchone()
            if not evaluation:
                conn.close()
                return self._send_json({"error": "Evaluación no encontrada"}, status=404)
            task = conn.execute("SELECT * FROM tasks WHERE id = ? AND cohort_id = ?", (task_id, evaluation["cohort_id"])).fetchone()
            if not task:
                conn.close()
                return self._send_json({"error": "La tarea no pertenece al colectivo de la evaluación"}, status=404)
            conn.execute(
                "UPDATE technical_evals SET task_id = ?, task_name = ? WHERE id = ?",
                (task_id, task["name"], evaluation_id),
            )
            conn.commit()
            conn.close()
            return self._send_json(build_full_state())

        if len(parts) == 3 and parts[0] == "api" and parts[1] == "tasks":
            try:
                task_id = int(parts[2])
            except Exception:
                return self._send_json({"error": "ID de tarea inválido"}, status=400)
            exposure_keys, exposure_error = validate_exposure_keys(data.get("exposure_keys", []))
            if exposure_error:
                return self._send_json({"error": exposure_error}, status=400)
            conn = get_conn()
            row = conn.execute("SELECT 1 FROM tasks WHERE id = ?", (task_id,)).fetchone()
            if not row:
                conn.close()
                return self._send_json({"error": "Tarea no encontrada"}, status=404)
            conn.execute("UPDATE tasks SET exposure_keys_json = ? WHERE id = ?", (json.dumps(exposure_keys), task_id))
            conn.commit()
            conn.close()
            return self._send_json(build_full_state())
        if parsed.path != "/api/study":
            return self._send_json({"error": "Ruta PUT no reconocida"}, status=404)
        try:
            min_anon = int(data.get("min_anon_responses", 3))
        except Exception:
            return self._send_json({"error": "min_anon_responses debe ser un entero"}, status=400)
        if not 2 <= min_anon <= 100:
            return self._send_json({"error": "min_anon_responses debe estar entre 2 y 100"}, status=400)
        conn = get_conn()
        conn.execute(
            """
            UPDATE study_info SET company_name = ?, cif_sector = ?, work_center = ?, evaluator_name = ?, evaluator_credential = ?, min_anon_responses = ?
            WHERE id = 1
            """,
            (
                str(data.get("company_name") or "")[:160], str(data.get("cif_sector") or "")[:160],
                str(data.get("work_center") or "")[:200], str(data.get("evaluator_name") or "")[:160],
                str(data.get("evaluator_credential") or "")[:300], min_anon,
            ),
        )
        conn.commit()
        conn.close()
        return self._send_json(build_full_state())

    def do_PATCH(self):
        parsed = urllib.parse.urlparse(self.path)
        parts = [part for part in parsed.path.split("/") if part]
        if not self._rate_limit(parsed.path) or not self._require_auth():
            return
        try:
            data = self._read_json()
            aid = int(parts[2])
        except Exception as exc:
            return self._send_json({"error": f"Petición inválida: {exc}"}, status=400)
        if len(parts) != 3 or parts[0] != "api" or parts[1] != "actions":
            return self._send_json({"error": "Ruta PATCH no reconocida"}, status=404)
        conn = get_conn()
        row = conn.execute("SELECT * FROM action_plans WHERE id = ?", (aid,)).fetchone()
        if not row:
            conn.close()
            return self._send_json({"error": "Medida no encontrada"}, status=404)
        status = str(data.get("status", row["status"]))
        if status not in {"Propuesta", "Aprobada", "En curso", "Implantada", "Verificada"}:
            conn.close()
            return self._send_json({"error": "Estado no válido"}, status=400)
        try:
            raw_post = data.get("icpe_post", row["icpe_post"])
            raw_val = data.get("worker_validation_pct", row["worker_validation_pct"])
            icpe_post = float(raw_post) if raw_post not in (None, "") else None
            val_pct = int(raw_val) if raw_val not in (None, "") else None
        except Exception:
            conn.close()
            return self._send_json({"error": "ICPE post o validación inválidos"}, status=400)
        if (icpe_post is not None and not 0 <= icpe_post <= 100) or (val_pct is not None and not 0 <= val_pct <= 100):
            conn.close()
            return self._send_json({"error": "ICPE post y validación deben estar entre 0 y 100"}, status=400)
        conn.execute(
            "UPDATE action_plans SET status = ?, icpe_post = ?, worker_validation_pct = ?, no_new_risks = ?, notes = ? WHERE id = ?",
            (status, icpe_post, val_pct, 1 if data.get("no_new_risks", bool(row["no_new_risks"])) else 0, str(data.get("notes", row["notes"]))[:1500], aid),
        )
        conn.commit()
        conn.close()
        return self._send_json(build_full_state())

    def do_DELETE(self):
        parsed = urllib.parse.urlparse(self.path)
        parts = [part for part in parsed.path.split("/") if part]
        if not self._rate_limit(parsed.path) or not self._require_auth():
            return
        table_map = {
            "cohorts": "cohorts", "tasks": "tasks", "technical-evals": "technical_evals",
            "causes": "root_causes", "actions": "action_plans",
        }
        try:
            item_id = int(parts[2])
        except Exception:
            return self._send_json({"error": "ID inválido"}, status=400)
        if len(parts) != 3 or parts[0] != "api" or parts[1] not in table_map:
            return self._send_json({"error": "Ruta DELETE no reconocida"}, status=404)
        conn = get_conn()
        conn.execute(f"DELETE FROM {table_map[parts[1]]} WHERE id = ?", (item_id,))
        conn.commit()
        conn.close()
        return self._send_json(build_full_state())



def main():
    security_shield.require_configuration()
    init_db(force_reset=False)
    port = int(os.environ.get("PORT", "8000"))
    host = os.environ.get("PRISMA_HOST", "127.0.0.1")
    server = ThreadingHTTPServer((host, port), PrismaErgoHandler)
    print(f"PRISMA-ERGO Construcción escuchando en http://{host}:{port}", flush=True)
    server.serve_forever()


if __name__ == "__main__":
    main()
