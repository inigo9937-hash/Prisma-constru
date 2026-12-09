/**
 * PRISMA-ERGO Construcción v2.2.1 — Motores Algorítmicos Normativos y Posturales
 * Basados exclusivamente en publicaciones científicas abiertas y normativa oficial:
 *  - Ecuación NIOSH revisada (Waters et al., 1993) + RD 487/1997 / ISO 11228-1
 *  - Método RULA (McAtamney & Corlett, Applied Ergonomics, 1993)
 *  - Método REBA (Hignett & McAtamney, Applied Ergonomics, 2000)
 *  - Método OWAS (Karhu, Kansi & Kuorinka, Applied Ergonomics, 1977) — Matriz completa 4x3x7x3 + muestreo
 *  - Método EPR (Evaluación Postural Rápida — Cribado de carga postural estática basado en LEST)
 * * */

window.PrismaAlgorithms = (function () {
  function intInput(value, fallback, min, max, label) {
    const n = Number(value ?? fallback);
    if (!Number.isInteger(n) || n < min || n > max) {
      throw new Error(`${label} debe ser un entero entre ${min} y ${max}`);
    }
    return n;
  }
  function numInput(value, fallback, min, max, label) {
    const n = Number(value ?? fallback);
    if (!Number.isFinite(n) || n < min || n > max) {
      throw new Error(`${label} debe ser un número entre ${min} y ${max}`);
    }
    return n;
  }
  function semaphoreFromScore(score) {
    if (score >= 75) return "MORADO";
    if (score >= 50) return "ROJO";
    if (score >= 25) return "NARANJA";
    return "VERDE";
  }

  // ==================== ASISTENTE DE SELECCIÓN DE MÉTODO OBSERVACIONAL ====================
  function recommendMethod(criteria) {
    const env = criteria.environment || "industrial_ciclo"; // industrial_ciclo | dinamico_inestable | multita_variado | cribado_rapido
    const bodyFocus = criteria.body_focus || "cuerpo_entero"; // mms_cuello | cuerpo_entero | mobiliario_pvd
    const regime = criteria.regime || "estatico"; // estatico | repetitivo | brusco_impredecible | muestreo_turno

    if (env === "cribado_rapido") {
      return {
        primary: "EPR",
        secondary: "RULA / OWAS",
        title: "EPR (Evaluación Postural Rápida)",
        reason: "Ideal como valoración inicial rápida de posturas estáticas mantenidas antes de decidir si profundizar con RULA, REBA u OWAS.",
      };
    }
    if (env === "dinamico_inestable" || regime === "brusco_impredecible") {
      return {
        primary: "REBA",
        secondary: "NIOSH",
        title: "REBA (Rapid Entire Body Assessment)",
        reason: "Existen posturas impredecibles, cambios bruscos o agarres deficientes (habitual en almacenes, sanidad o atención asistencial).",
      };
    }
    if (env === "multita_variado" || regime === "muestreo_turno") {
      return {
        primary: "OWAS",
        secondary: "REBA",
        title: "OWAS (Muestreo de Cuerpo Entero por Códigos de 4 Dígitos)",
        reason: "El turno combina múltiples tareas variadas (industria, construcción, logística o mantenimiento): el muestreo OWAS ofrece la visión global del ciclo.",
      };
    }
    if (bodyFocus === "mms_cuello") {
      return {
        primary: "RULA",
        secondary: "EPR",
        title: "RULA (Rapid Upper Limb Assessment)",
        reason: "La carga recae principalmente en extremidades superiores, cuello y tronco en banco de ensamblaje o puesto sentado/de pie fijo.",
      };
    }
    return {
      primary: "REBA",
      secondary: "OWAS",
      title: "REBA / OWAS",
      reason: "Exposición de cuerpo entero con carga y demanda articular combinada.",
    };
  }

  // ==================== CONVERSIÓN DE ÁNGULOS GONIOMÉTRICOS A PUNTUACIONES ====================
  function mapAnglesToScores(angles) {
    // angles in degrees: neckFlex, trunkFlex, upperArmFlex, elbowFlex, wristFlex, kneeFlex
    const neck = Number(angles.neck ?? 15);
    const trunk = Number(angles.trunk ?? 25);
    const arm = Number(angles.upper_arm ?? 50);
    const elbow = Number(angles.elbow ?? 85);
    const wrist = Number(angles.wrist ?? 12);
    const knee = Number(angles.knee ?? 15);

    return {
      rula: {
        upper_arm: arm < 20 ? 1 : arm <= 45 ? 2 : arm <= 90 ? 3 : 4,
        lower_arm: elbow >= 60 && elbow <= 100 ? 1 : 2,
        wrist: wrist === 0 ? 1 : wrist <= 15 ? 2 : 3,
        neck: neck < 0 ? 4 : neck <= 10 ? 1 : neck <= 20 ? 2 : 3,
        trunk: trunk <= 2 ? 1 : trunk <= 20 ? 2 : trunk <= 60 ? 3 : 4,
      },
      reba: {
        trunk: trunk <= 2 ? 1 : trunk <= 20 ? 2 : trunk <= 60 ? 3 : 4,
        neck: neck < 0 || neck > 20 ? 2 : 1,
        legs: knee > 60 ? 3 : knee >= 30 ? 2 : 1,
        upper_arm: arm <= 20 ? 1 : arm <= 45 ? 2 : arm <= 90 ? 3 : 4,
        lower_arm: elbow >= 60 && elbow <= 100 ? 1 : 2,
        wrist: wrist <= 15 ? 1 : 2,
      },
      owas: {
        back: trunk > 20 ? 2 : 1,
        arms: arm >= 90 ? 2 : 1,
        legs: knee >= 30 ? 4 : 2,
      },
    };
  }

  // ==================== 1. ECUACIÓN NIOSH / MMC ====================
  function getNioshFM(freq, duration, v) {
    const vLow = v < 75;
    const rows = [
      { maxF: 0.2, s: [1.0, 1.0], m: [0.95, 0.95], l: [0.85, 0.85] },
      { maxF: 0.5, s: [0.97, 0.97], m: [0.92, 0.92], l: [0.81, 0.81] },
      { maxF: 1.0, s: [0.94, 0.94], m: [0.88, 0.88], l: [0.75, 0.75] },
      { maxF: 2.0, s: [0.91, 0.91], m: [0.84, 0.84], l: [0.65, 0.65] },
      { maxF: 3.0, s: [0.88, 0.88], m: [0.79, 0.79], l: [0.55, 0.55] },
      { maxF: 4.0, s: [0.84, 0.84], m: [0.72, 0.72], l: [0.45, 0.45] },
      { maxF: 5.0, s: [0.80, 0.80], m: [0.60, 0.60], l: [0.35, 0.35] },
      { maxF: 6.0, s: [0.75, 0.75], m: [0.50, 0.50], l: [0.27, 0.27] },
      { maxF: 7.0, s: [0.70, 0.70], m: [0.42, 0.42], l: [0.22, 0.22] },
      { maxF: 8.0, s: [0.60, 0.60], m: [0.35, 0.35], l: [0.18, 0.18] },
      { maxF: 9.0, s: [0.52, 0.52], m: [0.30, 0.30], l: [0.00, 0.15] },
      { maxF: 10.0, s: [0.45, 0.45], m: [0.26, 0.26], l: [0.00, 0.13] },
      { maxF: 11.0, s: [0.41, 0.41], m: [0.00, 0.23], l: [0.00, 0.00] },
      { maxF: 12.0, s: [0.37, 0.37], m: [0.00, 0.21], l: [0.00, 0.00] },
      { maxF: 13.0, s: [0.00, 0.34], m: [0.00, 0.00], l: [0.00, 0.00] },
      { maxF: 15.0, s: [0.00, 0.28], m: [0.00, 0.00], l: [0.00, 0.00] },
    ];
    const colKey = duration === "<=1h" ? "s" : duration === "1-2h" ? "m" : "l";
    const idx = vLow ? 0 : 1;
    for (const r of rows) {
      if (freq <= r.maxF) return r[colKey][idx];
    }
    return 0.0;
  }

  function getNioshCM(coupling, v) {
    if (coupling === "bueno") return 1.0;
    if (coupling === "regular") return v < 75 ? 0.95 : 1.0;
    return 0.90;
  }

  function calcNIOSH(p) {
    const weight = numInput(p.weight, 15, 0.5, 200, "Peso");
    const lc = numInput(p.lc, 23, 23, 23, "Constante de carga");
    const h = numInput(p.h, 35, 25, 80, "Distancia horizontal H");
    const v = numInput(p.v, 75, 0, 175, "Altura vertical V");
    const d = numInput(p.d, 30, 25, 175, "Desplazamiento vertical D");
    const a = numInput(p.a, 0, 0, 135, "Asimetría A");
    const freq = numInput(p.freq, 1, 0.1, 15, "Frecuencia");
    const duration = p.duration || "2-8h";
    const coupling = p.coupling || "regular";
    const team = p.team === "2_personas" ? 2 : 1;
    if (!["<=1h", "1-2h", "2-8h"].includes(duration)) throw new Error("Duración NIOSH no válida");
    if (!["bueno", "regular", "malo"].includes(coupling)) throw new Error("Agarre NIOSH no válido");

    const hm = h > 63 ? 0 : Math.min(1.0, 25 / h);
    const vm = v > 175 ? 0 : Math.max(0, 1 - 0.003 * Math.abs(v - 75));
    const dm = d > 175 ? 0 : Math.min(1.0, 0.82 + 4.5 / Math.max(25, d));
    const am = a > 135 ? 0 : Math.max(0, 1 - 0.0032 * a);
    const fm = getNioshFM(freq, duration, v);
    const cm = getNioshCM(coupling, v);
    const teamFactor = team === 2 ? 2 * 0.85 : 1.0;

    const rwl = Number((lc * hm * vm * dm * am * fm * cm * teamFactor).toFixed(2));
    const li = rwl > 0.05 ? Number((weight / rwl).toFixed(2)) : 9.99;

    const mults = [
      { key: "HM", label: "Distancia Horizontal (HM)", val: Number(hm.toFixed(2)), hint: `H = ${h} cm (óptimo ≤ 25 cm)` },
      { key: "VM", label: "Altura Vertical Origen (VM)", val: Number(vm.toFixed(2)), hint: `V = ${v} cm (óptimo = 75 cm)` },
      { key: "DM", label: "Desplazamiento Vertical (DM)", val: Number(dm.toFixed(2)), hint: `D = ${d} cm (óptimo ≤ 25 cm)` },
      { key: "AM", label: "Asimetría / Torsión (AM)", val: Number(am.toFixed(2)), hint: `A = ${a}° (óptimo = 0°)` },
      { key: "FM", label: "Frecuencia y Duración (FM)", val: Number(fm.toFixed(2)), hint: `${freq} lev/min (${duration})` },
      { key: "CM", label: "Calidad de Agarre (CM)", val: Number(cm.toFixed(2)), hint: `Agarre ${coupling}` },
    ];
    const worst = [...mults].sort((x, y) => x.val - y.val)[0];

    let cbt = 15;
    let semaphore = "VERDE";
    let interpretation = "Riesgo aceptable para la mayoría de la población trabajadora sana.";
    if (li > 2.5) {
      cbt = Math.min(100, Math.round(75 + (li - 2.5) * 14));
      semaphore = "MORADO";
      interpretation = "Riesgo biomecánico CRÍTICO / intolerable. Exige mecanización o rediseño inmediato en origen.";
    } else if (li > 1.6) {
      cbt = Math.round(50 + ((li - 1.6) / 0.9) * 24);
      semaphore = "ROJO";
      interpretation = "Riesgo ALTO de lesión dorsolumbar. Intervención técnica prioritaria sobre los multiplicadores críticos.";
    } else if (li > 1.0) {
      cbt = Math.round(25 + ((li - 1.0) / 0.6) * 24);
      semaphore = "NARANJA";
      interpretation = "Riesgo MODERADO. Puede afectar a trabajadores sensibles; programar ajustes organizativos o de cota.";
    } else {
      cbt = Math.round(Math.min(24, li * 22));
    }

    return {
      rwl,
      li,
      multipliers: mults,
      worst,
      cbt,
      semaphore,
      interpretation,
      summary: `RWL = ${rwl} kg | LI = ${li} (${semaphore}) — Factor más penalizador: ${worst.key} (${worst.val})`,
    };
  }

  // ==================== 2. RULA (McAtamney & Corlett, 1993) ====================
  const RULA_TABLE_A = [
    [[1,2],[2,2],[2,3],[3,3]], [[2,2],[2,2],[3,3],[3,3]], [[2,3],[3,3],[3,3],[4,4]],
    [[2,3],[3,3],[3,4],[4,4]], [[3,3],[3,4],[4,4],[4,4]], [[3,4],[4,4],[4,4],[5,5]],
    [[3,3],[4,4],[4,4],[5,5]], [[3,4],[4,4],[4,4],[5,5]], [[4,4],[4,4],[4,5],[5,5]],
    [[4,4],[4,4],[4,5],[5,5]], [[4,4],[4,4],[4,5],[5,5]], [[4,4],[4,5],[5,5],[6,6]],
    [[5,5],[5,5],[5,6],[6,7]], [[5,6],[6,6],[6,7],[7,7]], [[6,6],[6,7],[7,7],[7,8]],
    [[7,7],[7,7],[7,8],[8,9]], [[8,8],[8,8],[8,9],[9,9]], [[9,9],[9,9],[9,9],[9,9]],
  ];

  const RULA_TABLE_B = [
    [[1,3],[2,3],[3,4],[5,5],[6,6],[7,7]],
    [[2,3],[2,3],[4,5],[5,5],[6,7],[7,7]],
    [[3,3],[3,4],[4,5],[5,6],[6,7],[7,7]],
    [[5,5],[5,6],[6,7],[7,7],[7,7],[8,8]],
    [[7,7],[7,7],[7,8],[8,8],[8,8],[8,8]],
    [[8,8],[8,8],[8,8],[8,9],[9,9],[9,9]],
  ];

  const RULA_TABLE_C = [
    [1,2,3,3,4,5,5],
    [2,2,3,4,4,5,5],
    [3,3,3,4,4,5,6],
    [3,3,3,4,5,6,6],
    [4,4,4,5,6,7,7],
    [4,4,5,6,6,7,7],
    [5,5,6,6,7,7,7],
    [5,5,6,7,7,7,7],
  ];

  function calcRULA(p) {
    const ua = intInput(p.upper_arm, 2, 1, 6, "Brazo RULA");
    const la = intInput(p.lower_arm, 2, 1, 3, "Antebrazo RULA");
    const wr = intInput(p.wrist, 2, 1, 4, "Muñeca RULA");
    const wt = intInput(p.wrist_twist, 1, 1, 2, "Pronosupinación RULA");
    const nk = intInput(p.neck, 2, 1, 6, "Cuello RULA");
    const tr = intInput(p.trunk, 2, 1, 6, "Tronco RULA");
    const lg = intInput(p.legs, 1, 1, 2, "Piernas RULA");
    const muscle = intInput(p.muscle, 0, 0, 1, "Uso muscular RULA");
    const force = intInput(p.force, 0, 0, 3, "Fuerza RULA");

    const rowA = (ua - 1) * 3 + (la - 1);
    const postureA = RULA_TABLE_A[rowA][wr - 1][wt - 1];
    const scoreC = postureA + muscle + force;

    const postureB = RULA_TABLE_B[nk - 1][tr - 1][lg - 1];
    const scoreD = postureB + muscle + force;

    const cIdx = Math.min(8, Math.max(1, scoreC)) - 1;
    const dIdx = Math.min(7, Math.max(1, scoreD)) - 1;
    const finalScore = RULA_TABLE_C[cIdx][dIdx];

    let actionLevel = 1;
    let actionText = "Nivel 1 (1–2): Postura aceptable si no se mantiene o repite largos periodos.";
    let cbt = 16;
    if (finalScore <= 2) {
      actionLevel = 1;
      cbt = finalScore * 10;
    } else if (finalScore <= 4) {
      actionLevel = 2;
      cbt = finalScore === 3 ? 34 : 46;
      actionText = "Nivel 2 (3–4): Requiere estudio complementario y posibles modificaciones.";
    } else if (finalScore <= 6) {
      actionLevel = 3;
      cbt = finalScore === 5 ? 62 : 73;
      actionText = "Nivel 3 (5–6): Se requiere rediseño e intervención ergonómica a corto plazo.";
    } else {
      actionLevel = 4;
      cbt = 88;
      actionText = "Nivel 4 (7): Riesgo crítico en miembro superior/cervical. Investigar y corregir de inmediato.";
    }

    const semaphore = semaphoreFromScore(cbt);
    return {
      postureA,
      postureB,
      scoreC,
      scoreD,
      finalScore,
      actionLevel,
      actionText,
      cbt,
      semaphore,
      summary: `RULA = ${finalScore} / 7 (Grupo A=${scoreC}, Grupo B=${scoreD}) — Nivel de actuación ${actionLevel} (${semaphore})`,
    };
  }

  // ==================== 3. REBA (Hignett & McAtamney, 2000) ====================
  const REBA_TABLE_A = [
    [[1,2,3,4],[1,2,3,4],[3,3,5,6]],
    [[2,3,4,5],[3,4,5,6],[4,5,6,7]],
    [[2,4,5,6],[4,5,6,7],[5,6,7,8]],
    [[3,5,6,7],[5,6,7,8],[6,7,8,9]],
    [[4,6,7,8],[6,7,8,9],[7,8,9,9]],
  ];

  const REBA_TABLE_B = [
    [[1,2,2],[1,2,3]],
    [[1,2,3],[2,3,4]],
    [[3,4,5],[4,5,5]],
    [[4,5,5],[5,6,7]],
    [[6,7,8],[7,8,8]],
    [[7,8,8],[8,9,9]],
  ];

  const REBA_TABLE_C = [
    [1,1,1,2,3,3,4,5,6,7,7,7],
    [1,2,2,3,4,4,5,6,6,7,7,8],
    [2,3,3,3,4,5,6,7,7,8,8,8],
    [3,4,4,4,5,6,7,8,8,9,9,9],
    [4,4,4,5,6,7,8,8,9,9,9,9],
    [6,6,6,7,8,8,9,9,10,10,10,10],
    [7,7,7,8,9,9,9,10,10,11,11,11],
    [8,8,8,9,10,10,10,10,10,11,11,11],
    [9,9,9,10,10,10,11,11,11,12,12,12],
    [10,10,10,11,11,11,11,12,12,12,12,12],
    [11,11,11,11,12,12,12,12,12,12,12,12],
    [12,12,12,12,12,12,12,12,12,12,12,12],
  ];

  function calcREBA(p) {
    const tr = intInput(p.trunk, 2, 1, 5, "Tronco REBA");
    const nk = intInput(p.neck, 1, 1, 3, "Cuello REBA");
    const lg = intInput(p.legs, 1, 1, 4, "Piernas REBA");
    const ua = intInput(p.upper_arm, 2, 1, 6, "Brazo REBA");
    const la = intInput(p.lower_arm, 1, 1, 2, "Antebrazo REBA");
    const wr = intInput(p.wrist, 1, 1, 3, "Muñeca REBA");
    const load = intInput(p.load, 0, 0, 3, "Carga REBA");
    const coupling = intInput(p.coupling, 0, 0, 3, "Agarre REBA");
    const activity = intInput(p.activity, 0, 0, 3, "Actividad REBA");

    const scoreA = Math.min(12, REBA_TABLE_A[tr - 1][nk - 1][lg - 1] + load);
    const scoreB = Math.min(12, REBA_TABLE_B[ua - 1][la - 1][wr - 1] + coupling);
    const scoreC = REBA_TABLE_C[scoreA - 1][scoreB - 1];
    const finalScore = scoreC + activity;

    let riskLabel = "Inapreciable";
    let cbt = 10;
    if (finalScore === 1) {
      riskLabel = "Nivel 0 (1): Riesgo inapreciable — No requiere acción.";
      cbt = 10;
    } else if (finalScore <= 3) {
      riskLabel = "Nivel 1 (2–3): Riesgo bajo — Puede ser necesaria alguna corrección.";
      cbt = 32;
    } else if (finalScore <= 7) {
      riskLabel = "Nivel 2 (4–7): Riesgo medio/alto — Es necesaria la intervención preventiva.";
      cbt = Math.round(50 + ((finalScore - 4) / 3) * 22);
    } else if (finalScore <= 10) {
      riskLabel = "Nivel 3 (8–10): Riesgo muy alto — Se requiere actuación pronta.";
      cbt = Math.round(76 + ((finalScore - 8) / 2) * 12);
    } else {
      riskLabel = "Nivel 4 (11–15): Riesgo crítico — Actuación inmediata obligatoria.";
      cbt = 95;
    }

    const semaphore = semaphoreFromScore(cbt);
    return {
      scoreA,
      scoreB,
      scoreC,
      finalScore,
      riskLabel,
      cbt,
      semaphore,
      summary: `REBA = ${finalScore} / 15 (A=${scoreA}, B=${scoreB}, Act=+${activity}) — ${semaphore}`,
    };
  }

  // ==================== 4. OWAS (Karhu, Kansi & Kuorinka, 1977) ====================
  // Matriz oficial OWAS [back 1..4][arms 1..3] -> string de 21 dígitos correspondientes a legs(1..7)*3 + load(1..3)
  const OWAS_MATRIX = {
    "1-1": "111111111222222111111",
    "1-2": "111111111222222111111",
    "1-3": "111111111223223111112",
    "2-1": "223223223333333222233",
    "2-2": "223223233344344334234",
    "2-3": "334223333344444444234",
    "3-1": "111111112333444111111",
    "3-2": "223111112444444333111",
    "3-3": "223112233444444444111",
    "4-1": "233223223444444444234",
    "4-2": "334234334444444444234",
    "4-3": "444234334444444444234",
  };

  function owasSingleCategory(back, arms, legs, load) {
    const b = intInput(back, 1, 1, 4, "Espalda OWAS");
    const a = intInput(arms, 1, 1, 3, "Brazos OWAS");
    const l = intInput(legs, 2, 1, 7, "Piernas OWAS");
    const w = intInput(load, 1, 1, 3, "Carga OWAS");
    const rowStr = OWAS_MATRIX[`${b}-${a}`];
    const idx = (l - 1) * 3 + (w - 1);
    return Number(rowStr[idx]);
  }

  function calcOWAS(p) {
    const back = intInput(p.back, 2, 1, 4, "Espalda OWAS");
    const arms = intInput(p.arms, 1, 1, 3, "Brazos OWAS");
    const legs = intInput(p.legs, 4, 1, 7, "Piernas OWAS");
    const load = intInput(p.load, 2, 1, 3, "Carga OWAS");
    const code = `${back}${arms}${legs}${load}`;
    const cat = owasSingleCategory(back, arms, legs, load);

    // Muestreo multi-observación opcional
    const samples = Array.isArray(p.samples) && p.samples.length > 0 ? p.samples : [{ back, arms, legs, load, label: "Postura actual" }];
    const enrichedSamples = samples.map((s) => {
      const c = owasSingleCategory(s.back, s.arms, s.legs, s.load);
      return { ...s, code: `${s.back}${s.arms}${s.legs}${s.load}`, category: c };
    });

    const maxCat = Math.max(cat, ...enrichedSamples.map((s) => s.category));
    const highRiskPct = Math.round((enrichedSamples.filter((s) => s.category >= 3).length / enrichedSamples.length) * 100);

    // Índice global OWAS ponderado (100 a 400 -> normalizado)
    const meanCat = enrichedSamples.reduce((acc, s) => acc + s.category, 0) / enrichedSamples.length;
    const owasIndex = Math.round(meanCat * 100);

    const actionTexts = {
      1: "Categoría 1: Postura normal y natural sin efectos dañinos — No requiere acción.",
      2: "Categoría 2: Postura con posibilidad de causar daño — Se requieren acciones correctivas en un futuro cercano.",
      3: "Categoría 3: Postura con efectos claramente dañinos — Se requieren acciones correctivas tan pronto como sea posible.",
      4: "Categoría 4: Carga postural extrema — Se requieren acciones correctivas INMEDIATAS.",
    };

    const effectiveCat = enrichedSamples.length > 1 ? maxCat : cat;
    const cbtMap = { 1: 14, 2: 40, 3: 68, 4: 92 };
    const cbt = cbtMap[effectiveCat] || 40;
    const semaphore = semaphoreFromScore(cbt);

    return {
      code,
      category: cat,
      maxCategory: effectiveCat,
      owasIndex,
      highRiskPct,
      samplesCount: enrichedSamples.length,
      samples: enrichedSamples,
      actionText: actionTexts[effectiveCat],
      cbt,
      semaphore,
      summary: `OWAS Código [${code}] → Categoría ${effectiveCat}/4 (${enrichedSamples.length} obs., ${highRiskPct}% en Cat. 3–4, Índice=${owasIndex}) — ${semaphore}`,
    };
  }

  // ==================== 6. EPR (Evaluación Postural Rápida — Cribado Estático) ====================
  const EPR_POSTURES = {
    sentado_normal: { label: "Sentado: espalda erguida y apoyada", scores: [1, 1, 1, 2, 3] },
    sentado_inclinado: { label: "Sentado: tronco inclinado hacia delante", scores: [1, 2, 2, 3, 4] },
    sentado_brazos_alto: { label: "Sentado: brazos por encima de los hombros", scores: [1, 2, 3, 4, 4] },
    pie_normal: { label: "De pie: erguido con brazos junto al cuerpo", scores: [1, 1, 2, 3, 3] },
    pie_brazos_ext: { label: "De pie: brazos extendidos frontalmente", scores: [1, 2, 3, 4, 4] },
    pie_brazos_alto: { label: "De pie: brazos por encima del nivel de hombros", scores: [2, 3, 4, 4, 4] },
    pie_inclinado: { label: "De pie: tronco inclinado (>30°)", scores: [1, 2, 3, 4, 4] },
    pie_muy_inclinado: { label: "De pie: tronco muy inclinado / doblado", scores: [2, 3, 4, 4, 4] },
    arrodillado_cuclillas: { label: "Arrodillado o en cuclillas mantenidas", scores: [2, 3, 4, 4, 4] },
    tumbado_forzado: { label: "Tumbado con brazos elevados / bajo máquina", scores: [2, 3, 4, 4, 4] },
  };

  function calcEPR(p) {
    const postureKey = p.posture || "pie_inclinado";
    const durIdx = intInput(p.duration_idx, 3, 0, 4, "Duración EPR"); // 0:<30m, 1:30-60m, 2:1-2h, 3:2-4h, 4:>4h
    const microPauses = Boolean(p.micro_pauses);
    const info = EPR_POSTURES[postureKey] || EPR_POSTURES.pie_inclinado;

    let level = info.scores[durIdx];
    if (microPauses && level > 1 && durIdx <= 3) {
      level = Math.max(1, level - 1);
    }

    const durLabels = ["< 30 min", "30 a 60 min", "1 a 2 horas", "2 a 4 horas", "> 4 horas"];
    const levelMap = {
      1: { cbt: 15, text: "Nivel 1 (Carga estática débil): Postura admisible; no requiere método específico salvo quejas." },
      2: { cbt: 36, text: "Nivel 2 (Carga estática moderada): Recomendable introducir micro-pausas o alternancia postural." },
      3: { cbt: 64, text: "Nivel 3 (Carga estática fuerte): Cribado POSITIVO — Aplicar RULA / REBA / OWAS para rediseñar el puesto." },
      4: { cbt: 85, text: "Nivel 4 (Carga estática extrema/nociva): Urgencia alta — Aplicar evaluación específica e intervenir de inmediato." },
    };

    const meta = levelMap[level];
    const semaphore = semaphoreFromScore(meta.cbt);

    return {
      postureLabel: info.label,
      durationLabel: durLabels[durIdx],
      level,
      actionText: meta.text,
      cbt: meta.cbt,
      semaphore,
      summary: `EPR Cribado Estático = Nivel ${level}/4 (${info.label}, ${durLabels[durIdx]}) — ${semaphore}`,
    };
  }

  return {
    semaphoreFromScore,
    recommendMethod,
    mapAnglesToScores,
    EPR_POSTURES,
    calcNIOSH,
    calcRULA,
    calcREBA,
    calcOWAS,
    calcEPR,
  };
})();
