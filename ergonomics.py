"""Motor autoritario de evaluación ergonómica para PRISMA-ERGO Construcción.

El servidor recalcula los resultados a partir de las entradas. El cliente puede
mostrar una vista previa, pero su puntuación no se acepta como fuente de verdad.
"""

from __future__ import annotations

import math
from typing import Any


def semaphore_from_score(score: float) -> str:
    if score >= 75:
        return "MORADO"
    if score >= 50:
        return "ROJO"
    if score >= 25:
        return "NARANJA"
    return "VERDE"


def _js_round(value: float) -> int:
    return int(math.floor(value + 0.5))


def _int(value: Any, default: int, minimum: int, maximum: int, label: str) -> int:
    if value is None:
        value = default
    if isinstance(value, bool):
        raise ValueError(f"{label} debe ser un entero entre {minimum} y {maximum}")
    try:
        number = float(value)
    except (TypeError, ValueError) as exc:
        raise ValueError(f"{label} debe ser un entero entre {minimum} y {maximum}") from exc
    if not math.isfinite(number) or not number.is_integer() or not minimum <= number <= maximum:
        raise ValueError(f"{label} debe ser un entero entre {minimum} y {maximum}")
    return int(number)


def _num(value: Any, default: float, minimum: float, maximum: float, label: str) -> float:
    if value is None:
        value = default
    if isinstance(value, bool):
        raise ValueError(f"{label} debe ser un número entre {minimum} y {maximum}")
    try:
        number = float(value)
    except (TypeError, ValueError) as exc:
        raise ValueError(f"{label} debe ser un número entre {minimum} y {maximum}") from exc
    if not math.isfinite(number) or not minimum <= number <= maximum:
        raise ValueError(f"{label} debe ser un número entre {minimum} y {maximum}")
    return number


NIOSH_FM_ROWS = [
    (0.2, (1.0, 1.0), (0.95, 0.95), (0.85, 0.85)),
    (0.5, (0.97, 0.97), (0.92, 0.92), (0.81, 0.81)),
    (1.0, (0.94, 0.94), (0.88, 0.88), (0.75, 0.75)),
    (2.0, (0.91, 0.91), (0.84, 0.84), (0.65, 0.65)),
    (3.0, (0.88, 0.88), (0.79, 0.79), (0.55, 0.55)),
    (4.0, (0.84, 0.84), (0.72, 0.72), (0.45, 0.45)),
    (5.0, (0.80, 0.80), (0.60, 0.60), (0.35, 0.35)),
    (6.0, (0.75, 0.75), (0.50, 0.50), (0.27, 0.27)),
    (7.0, (0.70, 0.70), (0.42, 0.42), (0.22, 0.22)),
    (8.0, (0.60, 0.60), (0.35, 0.35), (0.18, 0.18)),
    (9.0, (0.52, 0.52), (0.30, 0.30), (0.00, 0.15)),
    (10.0, (0.45, 0.45), (0.26, 0.26), (0.00, 0.13)),
    (11.0, (0.41, 0.41), (0.00, 0.23), (0.00, 0.00)),
    (12.0, (0.37, 0.37), (0.00, 0.21), (0.00, 0.00)),
    (13.0, (0.00, 0.00), (0.00, 0.34), (0.00, 0.00)),
    (15.0, (0.00, 0.00), (0.00, 0.28), (0.00, 0.00)),
]

RULA_TABLE_A = [
    [[1, 2], [2, 2], [2, 3], [3, 3]], [[2, 2], [2, 2], [3, 3], [3, 3]],
    [[2, 3], [3, 3], [3, 3], [4, 4]], [[2, 3], [3, 3], [3, 4], [4, 4]],
    [[3, 3], [3, 4], [4, 4], [4, 4]], [[3, 4], [4, 4], [4, 4], [5, 5]],
    [[3, 3], [4, 4], [4, 4], [5, 5]], [[3, 4], [4, 4], [4, 4], [5, 5]],
    [[4, 4], [4, 4], [4, 5], [5, 5]], [[4, 4], [4, 4], [4, 5], [5, 5]],
    [[4, 4], [4, 4], [4, 5], [5, 5]], [[4, 4], [4, 5], [5, 5], [6, 6]],
    [[5, 5], [5, 5], [5, 6], [6, 7]], [[5, 6], [6, 6], [6, 7], [7, 7]],
    [[6, 6], [6, 7], [7, 7], [7, 8]], [[7, 7], [7, 7], [7, 8], [8, 9]],
    [[8, 8], [8, 8], [8, 9], [9, 9]], [[9, 9], [9, 9], [9, 9], [9, 9]],
]

RULA_TABLE_B = [
    [[1, 3], [2, 3], [3, 4], [5, 5], [6, 6], [7, 7]],
    [[2, 3], [2, 3], [4, 5], [5, 5], [6, 7], [7, 7]],
    [[3, 3], [3, 4], [4, 5], [5, 6], [6, 7], [7, 7]],
    [[5, 5], [5, 6], [6, 7], [7, 7], [7, 7], [8, 8]],
    [[7, 7], [7, 7], [7, 8], [8, 8], [8, 8], [8, 8]],
    [[8, 8], [8, 8], [8, 8], [8, 9], [9, 9], [9, 9]],
]

RULA_TABLE_C = [
    [1, 2, 3, 3, 4, 5, 5], [2, 2, 3, 4, 4, 5, 5], [3, 3, 3, 4, 4, 5, 6],
    [3, 3, 3, 4, 5, 6, 6], [4, 4, 4, 5, 6, 7, 7], [4, 4, 5, 6, 6, 7, 7],
    [5, 5, 6, 6, 7, 7, 7], [5, 5, 6, 7, 7, 7, 7],
]

REBA_TABLE_A = [
    [[1, 2, 3, 4], [1, 2, 3, 4], [3, 3, 5, 6]],
    [[2, 3, 4, 5], [3, 4, 5, 6], [4, 5, 6, 7]],
    [[2, 4, 5, 6], [4, 5, 6, 7], [5, 6, 7, 8]],
    [[3, 5, 6, 7], [5, 6, 7, 8], [6, 7, 8, 9]],
    [[4, 6, 7, 8], [6, 7, 8, 9], [7, 8, 9, 9]],
]

REBA_TABLE_B = [
    [[1, 2, 2], [1, 2, 3]], [[1, 2, 3], [2, 3, 4]], [[3, 4, 5], [4, 5, 5]],
    [[4, 5, 5], [5, 6, 7]], [[6, 7, 8], [7, 8, 8]], [[7, 8, 8], [8, 9, 9]],
]

REBA_TABLE_C = [
    [1, 1, 1, 2, 3, 3, 4, 5, 6, 7, 7, 7], [1, 2, 2, 3, 4, 4, 5, 6, 6, 7, 7, 8],
    [2, 3, 3, 3, 4, 5, 6, 7, 7, 8, 8, 8], [3, 4, 4, 4, 5, 6, 7, 8, 8, 9, 9, 9],
    [4, 4, 4, 5, 6, 7, 8, 8, 9, 9, 9, 9], [6, 6, 6, 7, 8, 8, 9, 9, 10, 10, 10, 10],
    [7, 7, 7, 8, 9, 9, 9, 10, 10, 11, 11, 11], [8, 8, 8, 9, 10, 10, 10, 10, 10, 11, 11, 11],
    [9, 9, 9, 10, 10, 10, 11, 11, 11, 12, 12, 12], [10, 10, 10, 11, 11, 11, 11, 12, 12, 12, 12, 12],
    [11, 11, 11, 11, 12, 12, 12, 12, 12, 12, 12, 12], [12, 12, 12, 12, 12, 12, 12, 12, 12, 12, 12, 12],
]

OWAS_MATRIX = {
    "1-1": "111111111222222111111", "1-2": "111111111222222111111", "1-3": "111111111223223111112",
    "2-1": "223223223333333222233", "2-2": "223223233344344334234", "2-3": "334223333344444444234",
    "3-1": "111111112333444111111", "3-2": "223111112444444333111", "3-3": "223112233444444444111",
    "4-1": "233223223444444444234", "4-2": "334234334444444444234", "4-3": "444234334444444444234",
}

EPR_POSTURES = {
    "sentado_normal": ("Sentado: espalda erguida y apoyada", [1, 1, 1, 2, 3]),
    "sentado_inclinado": ("Sentado: tronco inclinado hacia delante", [1, 2, 2, 3, 4]),
    "sentado_brazos_alto": ("Sentado: brazos por encima de los hombros", [1, 2, 3, 4, 4]),
    "pie_normal": ("De pie: erguido con brazos junto al cuerpo", [1, 1, 2, 3, 3]),
    "pie_brazos_ext": ("De pie: brazos extendidos frontalmente", [1, 2, 3, 4, 4]),
    "pie_brazos_alto": ("De pie: brazos por encima del nivel de hombros", [2, 3, 4, 4, 4]),
    "pie_inclinado": ("De pie: tronco inclinado (>30°)", [1, 2, 3, 4, 4]),
    "pie_muy_inclinado": ("De pie: tronco muy inclinado / doblado", [2, 3, 4, 4, 4]),
    "arrodillado_cuclillas": ("Arrodillado o en cuclillas mantenidas", [2, 3, 4, 4, 4]),
    "tumbado_forzado": ("Tumbado con brazos elevados / bajo máquina", [2, 3, 4, 4, 4]),
}


def calc_niosh(p: dict) -> dict:
    weight = _num(p.get("weight"), 15, 0.5, 200, "Peso")
    lc = _num(p.get("lc"), 23, 23, 23, "Constante de carga")
    h = _num(p.get("h"), 35, 25, 80, "Distancia horizontal H")
    v = _num(p.get("v"), 75, 0, 175, "Altura vertical V")
    d = _num(p.get("d"), 30, 25, 175, "Desplazamiento vertical D")
    a = _num(p.get("a"), 0, 0, 135, "Asimetría A")
    freq = _num(p.get("freq"), 1, 0.1, 15, "Frecuencia")
    duration = p.get("duration") or "2-8h"
    coupling = p.get("coupling") or "regular"
    team = 2 if p.get("team") == "2_personas" else 1
    if duration not in {"<=1h", "1-2h", "2-8h"}:
        raise ValueError("Duración NIOSH no válida")
    if coupling not in {"bueno", "regular", "malo"}:
        raise ValueError("Agarre NIOSH no válido")

    hm = 0 if h > 63 else min(1.0, 25 / h)
    vm = 0 if v > 175 else max(0, 1 - 0.003 * abs(v - 75))
    dm = 0 if d > 175 else min(1.0, 0.82 + 4.5 / max(25, d))
    am = 0 if a > 135 else max(0, 1 - 0.0032 * a)
    col = 0 if duration == "<=1h" else 1 if duration == "1-2h" else 2
    idx = 0 if v < 75 else 1
    fm = 0.0
    for max_freq, short, medium, long in NIOSH_FM_ROWS:
        if freq <= max_freq:
            fm = (short, medium, long)[col][idx]
            break
    cm = 1.0 if coupling == "bueno" else (0.95 if v < 75 else 1.0) if coupling == "regular" else 0.90
    team_factor = 2 * 0.85 if team == 2 else 1.0
    rwl = round(lc * hm * vm * dm * am * fm * cm * team_factor + 1e-12, 2)
    li = round(weight / rwl + 1e-12, 2) if rwl > 0.05 else 9.99

    if li > 2.5:
        cbt = min(100, _js_round(75 + (li - 2.5) * 14))
        semaphore = "MORADO"
        interpretation = "Riesgo biomecánico CRÍTICO / intolerable. Exige mecanización o rediseño inmediato en origen."
    elif li > 1.6:
        cbt = _js_round(50 + ((li - 1.6) / 0.9) * 24)
        semaphore = "ROJO"
        interpretation = "Riesgo ALTO de lesión dorsolumbar. Intervención técnica prioritaria sobre los multiplicadores críticos."
    elif li > 1.0:
        cbt = _js_round(25 + ((li - 1.0) / 0.6) * 24)
        semaphore = "NARANJA"
        interpretation = "Riesgo MODERADO. Puede afectar a trabajadores sensibles; programar ajustes organizativos o de cota."
    else:
        cbt = _js_round(min(24, li * 22))
        semaphore = "VERDE"
        interpretation = "Riesgo aceptable para la mayoría de la población trabajadora sana."

    multipliers = [
        ("HM", round(hm, 2)), ("VM", round(vm, 2)), ("DM", round(dm, 2)),
        ("AM", round(am, 2)), ("FM", round(fm, 2)), ("CM", round(cm, 2)),
    ]
    worst_key, worst_val = min(multipliers, key=lambda item: item[1])
    return {
        "rwl": rwl,
        "li": li,
        "cbt": cbt,
        "semaphore": semaphore,
        "interpretation": interpretation,
        "summary": f"RWL = {rwl:g} kg | LI = {li:g} ({semaphore}) — Factor más penalizador: {worst_key} ({worst_val:g})",
    }


def calc_rula(p: dict) -> dict:
    ua = _int(p.get("upper_arm"), 2, 1, 6, "Brazo RULA")
    la = _int(p.get("lower_arm"), 2, 1, 3, "Antebrazo RULA")
    wr = _int(p.get("wrist"), 2, 1, 4, "Muñeca RULA")
    wt = _int(p.get("wrist_twist"), 1, 1, 2, "Pronosupinación RULA")
    nk = _int(p.get("neck"), 2, 1, 6, "Cuello RULA")
    tr = _int(p.get("trunk"), 2, 1, 6, "Tronco RULA")
    lg = _int(p.get("legs"), 1, 1, 2, "Piernas RULA")
    muscle = _int(p.get("muscle"), 0, 0, 1, "Uso muscular RULA")
    force = _int(p.get("force"), 0, 0, 3, "Fuerza RULA")
    posture_a = RULA_TABLE_A[(ua - 1) * 3 + (la - 1)][wr - 1][wt - 1]
    score_c = posture_a + muscle + force
    posture_b = RULA_TABLE_B[nk - 1][tr - 1][lg - 1]
    score_d = posture_b + muscle + force
    final = RULA_TABLE_C[min(8, max(1, score_c)) - 1][min(7, max(1, score_d)) - 1]
    if final <= 2:
        level, cbt, text = 1, final * 10, "Nivel 1 (1–2): Postura aceptable si no se mantiene o repite largos periodos."
    elif final <= 4:
        level, cbt, text = 2, 34 if final == 3 else 46, "Nivel 2 (3–4): Requiere estudio complementario y posibles modificaciones."
    elif final <= 6:
        level, cbt, text = 3, 62 if final == 5 else 73, "Nivel 3 (5–6): Se requiere rediseño e intervención ergonómica a corto plazo."
    else:
        level, cbt, text = 4, 88, "Nivel 4 (7): Riesgo crítico en miembro superior/cervical. Investigar y corregir de inmediato."
    semaphore = semaphore_from_score(cbt)
    return {
        "postureA": posture_a, "postureB": posture_b, "scoreC": score_c, "scoreD": score_d,
        "finalScore": final, "actionLevel": level, "actionText": text, "cbt": cbt, "semaphore": semaphore,
        "summary": f"RULA = {final} / 7 (Grupo A={score_c}, Grupo B={score_d}) — Nivel de actuación {level} ({semaphore})",
    }


def calc_reba(p: dict) -> dict:
    tr = _int(p.get("trunk"), 2, 1, 5, "Tronco REBA")
    nk = _int(p.get("neck"), 1, 1, 3, "Cuello REBA")
    lg = _int(p.get("legs"), 1, 1, 4, "Piernas REBA")
    ua = _int(p.get("upper_arm"), 2, 1, 6, "Brazo REBA")
    la = _int(p.get("lower_arm"), 1, 1, 2, "Antebrazo REBA")
    wr = _int(p.get("wrist"), 1, 1, 3, "Muñeca REBA")
    load = _int(p.get("load"), 0, 0, 3, "Carga REBA")
    coupling = _int(p.get("coupling"), 0, 0, 3, "Agarre REBA")
    activity = _int(p.get("activity"), 0, 0, 3, "Actividad REBA")
    score_a = min(12, REBA_TABLE_A[tr - 1][nk - 1][lg - 1] + load)
    score_b = min(12, REBA_TABLE_B[ua - 1][la - 1][wr - 1] + coupling)
    score_c = REBA_TABLE_C[score_a - 1][score_b - 1]
    final = score_c + activity
    if final == 1:
        label, cbt = "Nivel 0 (1): Riesgo inapreciable — No requiere acción.", 10
    elif final <= 3:
        label, cbt = "Nivel 1 (2–3): Riesgo bajo — Puede ser necesaria alguna corrección.", 32
    elif final <= 7:
        label, cbt = "Nivel 2 (4–7): Riesgo medio/alto — Es necesaria la intervención preventiva.", _js_round(50 + ((final - 4) / 3) * 22)
    elif final <= 10:
        label, cbt = "Nivel 3 (8–10): Riesgo muy alto — Se requiere actuación pronta.", _js_round(76 + ((final - 8) / 2) * 12)
    else:
        label, cbt = "Nivel 4 (11–15): Riesgo crítico — Actuación inmediata obligatoria.", 95
    semaphore = semaphore_from_score(cbt)
    return {
        "scoreA": score_a, "scoreB": score_b, "scoreC": score_c, "finalScore": final,
        "riskLabel": label, "cbt": cbt, "semaphore": semaphore,
        "summary": f"REBA = {final} / 15 (A={score_a}, B={score_b}, Act=+{activity}) — {semaphore}",
    }


def _owas_category(back: int, arms: int, legs: int, load: int) -> int:
    row = OWAS_MATRIX[f"{back}-{arms}"]
    return int(row[(legs - 1) * 3 + (load - 1)])


def calc_owas(p: dict) -> dict:
    back = _int(p.get("back"), 2, 1, 4, "Espalda OWAS")
    arms = _int(p.get("arms"), 1, 1, 3, "Brazos OWAS")
    legs = _int(p.get("legs"), 4, 1, 7, "Piernas OWAS")
    load = _int(p.get("load"), 2, 1, 3, "Carga OWAS")
    category = _owas_category(back, arms, legs, load)
    raw_samples = p.get("samples")
    samples = raw_samples if isinstance(raw_samples, list) and raw_samples else [{"back": back, "arms": arms, "legs": legs, "load": load, "label": "Postura actual"}]
    enriched = []
    for sample in samples:
        if not isinstance(sample, dict):
            raise ValueError("Cada muestra OWAS debe ser un objeto")
        b = _int(sample.get("back"), 1, 1, 4, "Espalda OWAS")
        a = _int(sample.get("arms"), 1, 1, 3, "Brazos OWAS")
        l = _int(sample.get("legs"), 2, 1, 7, "Piernas OWAS")
        w = _int(sample.get("load"), 1, 1, 3, "Carga OWAS")
        enriched.append({"back": b, "arms": a, "legs": l, "load": w, "code": f"{b}{a}{l}{w}", "category": _owas_category(b, a, l, w)})
    effective = max(category, max(sample["category"] for sample in enriched))
    high_risk = _js_round(sum(sample["category"] >= 3 for sample in enriched) / len(enriched) * 100)
    mean_category = sum(sample["category"] for sample in enriched) / len(enriched)
    index = _js_round(mean_category * 100)
    texts = {
        1: "Categoría 1: Postura normal y natural sin efectos dañinos — No requiere acción.",
        2: "Categoría 2: Postura con posibilidad de causar daño — Se requieren acciones correctivas en un futuro cercano.",
        3: "Categoría 3: Postura con efectos claramente dañinos — Se requieren acciones correctivas tan pronto como sea posible.",
        4: "Categoría 4: Carga postural extrema — Se requieren acciones correctivas INMEDIATAS.",
    }
    cbt = {1: 14, 2: 40, 3: 68, 4: 92}[effective]
    semaphore = semaphore_from_score(cbt)
    return {
        "code": f"{back}{arms}{legs}{load}", "category": category, "maxCategory": effective,
        "owasIndex": index, "highRiskPct": high_risk, "samplesCount": len(enriched), "samples": enriched,
        "actionText": texts[effective], "cbt": cbt, "semaphore": semaphore,
        "summary": f"OWAS Código [{back}{arms}{legs}{load}] → Categoría {effective}/4 ({len(enriched)} obs., {high_risk}% en Cat. 3–4, Índice={index}) — {semaphore}",
    }


def calc_epr(p: dict) -> dict:
    posture = p.get("posture") or "pie_inclinado"
    if posture not in EPR_POSTURES:
        raise ValueError("Postura EPR no válida")
    duration_idx = _int(p.get("duration_idx"), 3, 0, 4, "Duración EPR")
    micro_pauses = bool(p.get("micro_pauses"))
    label, scores = EPR_POSTURES[posture]
    level = scores[duration_idx]
    if micro_pauses and level > 1 and duration_idx <= 3:
        level = max(1, level - 1)
    duration_labels = ["< 30 min", "30 a 60 min", "1 a 2 horas", "2 a 4 horas", "> 4 horas"]
    level_map = {
        1: (15, "Nivel 1 (Carga estática débil): Postura admisible; no requiere método específico salvo quejas."),
        2: (36, "Nivel 2 (Carga estática moderada): Recomendable introducir micro-pausas o alternancia postural."),
        3: (64, "Nivel 3 (Carga estática fuerte): Cribado POSITIVO — Aplicar RULA / REBA / OWAS para rediseñar el puesto."),
        4: (85, "Nivel 4 (Carga estática extrema/nociva): Urgencia alta — Aplicar evaluación específica e intervenir de inmediato."),
    }
    cbt, text = level_map[level]
    semaphore = semaphore_from_score(cbt)
    return {
        "postureLabel": label, "durationLabel": duration_labels[duration_idx], "level": level,
        "actionText": text, "cbt": cbt, "semaphore": semaphore,
        "summary": f"EPR Cribado Estático = Nivel {level}/4 ({label}, {duration_labels[duration_idx]}) — {semaphore}",
    }


CALCULATORS = {
    "NIOSH": calc_niosh,
    "RULA": calc_rula,
    "REBA": calc_reba,
    "OWAS": calc_owas,
    "EPR": calc_epr,
}


def calculate(method: str, inputs: dict) -> dict:
    method = (method or "").upper()
    if method not in CALCULATORS:
        raise ValueError("Método no permitido")
    if not isinstance(inputs, dict):
        raise ValueError("inputs debe ser un objeto")
    return CALCULATORS[method](inputs)
