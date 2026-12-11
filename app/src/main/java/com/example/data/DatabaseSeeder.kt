package com.example.data

import com.example.domain.Catalogs
import com.example.domain.SecurityEngine
import org.json.JSONArray
import org.json.JSONObject

object DatabaseSeeder {

    suspend fun ensureSeeded(dao: PrismaDao, securityEngine: SecurityEngine) {
        if (dao.getStudyInfoOnce() != null) return

        dao.upsertStudyInfo(
            StudyInfoEntity(
                id = 1,
                companyName = "Obra Demostración Madrid Río S.L.",
                cifSector = "B-12345678 · Construcción",
                workCenter = "Promoción residencial Madrid Río — Fase de estructura",
                evaluatorName = "Equipo Técnico PRL",
                evaluatorCredential = "Coordinación de Seguridad y Salud — Datos de demostración",
                coeDate = "2026-12-01",
                minAnonResponses = 3,
            ),
        )

        val g1 = dao.insertCohort(
            CohortEntity(
                code = "GES-EST-01",
                name = "Estructuras y hormigonado",
                department = "Estructuras",
                headcount = 18,
                shiftPattern = "Turno de mañana (07:00–15:00)",
                rotationLevel = "Parcial; alterna tareas sin reducir siempre la carga lumbar",
                description = "Hormigonado, encofrado, desencofrado y manipulación de materiales en fase de estructura.",
                surveyToken = "PRISMA-EST-01",
                createdAt = "2026-12-01",
            ),
        ).toInt()

        val g2 = dao.insertCohort(
            CohortEntity(
                code = "GES-ALB-02",
                name = "Albañilería y revestimientos",
                department = "Albañilería",
                headcount = 14,
                shiftPattern = "Turno de mañana (07:00–15:00)",
                rotationLevel = "Baja; predominan posturas de rodilla flexionada y tronco inclinado",
                description = "Ejecución de muros y tabiques, solados, alicatados y aplicación de revestimientos.",
                surveyToken = "PRISMA-ALB-02",
                createdAt = "2026-12-01",
            ),
        ).toInt()

        val g3 = dao.insertCohort(
            CohortEntity(
                code = "GES-INS-03",
                name = "Instalaciones y montaje",
                department = "Instalaciones",
                headcount = 12,
                shiftPattern = "Turno rotativo M/T (8 h)",
                rotationLevel = "Media; alterna montaje en altura y trabajo a nivel de suelo",
                description = "Montaje de conductos, cableado, fijaciones y uso de herramientas manuales o vibratorias.",
                surveyToken = "PRISMA-INS-03",
                createdAt = "2026-12-01",
            ),
        ).toInt()

        val t1 = dao.insertTask(
            TaskEntity(
                cohortId = g1,
                name = "Hormigonado desde bomba y colocación con regla vibratoria",
                durationMin = 240,
                frequencyDesc = "2–3 vertidos/día",
                postureSummary = "Tronco inclinado, brazos elevados y vibración manual",
                rotationNotes = "Alterna con maquinista de bomba",
                exposureKeysJson = JSONArray(listOf("E2", "E4", "E5", "E6", "E9", "E10")).toString(),
            ),
        ).toInt()

        val t2 = dao.insertTask(
            TaskEntity(
                cohortId = g1,
                name = "Encofrado y desencofrado de muros y losas",
                durationMin = 150,
                frequencyDesc = "Ciclos de 45–60 min",
                postureSummary = "Flexión lumbar, giros y carga de paneles",
                rotationNotes = "Rotación con hormigonado",
                exposureKeysJson = JSONArray(listOf("E2", "E4", "E5", "E7", "E10")).toString(),
            ),
        ).toInt()

        dao.insertTasks(
            listOf(
                TaskEntity(
                    cohortId = g1,
                    name = "Corte y doblado de ferralla",
                    durationMin = 90,
                    frequencyDesc = "4–6 cortes/min",
                    postureSummary = "Flexión de tronco y muñeca, agarre repetitivo",
                    rotationNotes = "Micro-pausas entre mesas",
                    exposureKeysJson = JSONArray(listOf("E3", "E4", "E5", "E6", "E10")).toString(),
                ),
                TaskEntity(
                    cohortId = g2,
                    name = "Ejecución de muros y tabiques de ladrillo o bloque",
                    durationMin = 260,
                    frequencyDesc = "6–8 hiladas/hora",
                    postureSummary = "Cuclillas, flexión lumbar y alcance repetitivo",
                    rotationNotes = "Alterna con solado",
                    exposureKeysJson = JSONArray(listOf("E2", "E4", "E5", "E7", "E10")).toString(),
                ),
            ),
        )

        val t5 = dao.insertTask(
            TaskEntity(
                cohortId = g2,
                name = "Solado y alicatado con herramientas eléctricas",
                durationMin = 140,
                frequencyDesc = "2–4 m²/hora",
                postureSummary = "Rodilla flexionada, tronco inclinado y muñecas forzadas",
                rotationNotes = "Pausas cada 60–90 min",
                exposureKeysJson = JSONArray(listOf("E2", "E4", "E5", "E6", "E9", "E10")).toString(),
            ),
        ).toInt()

        dao.insertTasks(
            listOf(
                TaskEntity(
                    cohortId = g2,
                    name = "Transporte manual de sacos y escombro",
                    durationMin = 80,
                    frequencyDesc = "8–15 viajes/hora",
                    postureSummary = "Carga asimétrica y empuje de carretilla",
                    rotationNotes = "Integrado en la jornada",
                    exposureKeysJson = JSONArray(listOf("E2", "E4", "E7", "E10")).toString(),
                ),
                TaskEntity(
                    cohortId = g3,
                    name = "Montaje de conductos y soportes en altura",
                    durationMin = 220,
                    frequencyDesc = "3–5 unidades/hora",
                    postureSummary = "Brazos sobre hombros, cuello extendido y apoyo inestable",
                    rotationNotes = "Alterna con tendido en suelo",
                    exposureKeysJson = JSONArray(listOf("E3", "E5", "E6", "E10")).toString(),
                ),
            ),
        )

        val t8 = dao.insertTask(
            TaskEntity(
                cohortId = g3,
                name = "Atornillado y fijación con herramienta eléctrica",
                durationMin = 160,
                frequencyDesc = "10–15 acciones/min",
                postureSummary = "Repetitividad de muñeca, hombro y agarre",
                rotationNotes = "Rotación de herramienta",
                exposureKeysJson = JSONArray(listOf("E5", "E6", "E10")).toString(),
            ),
        ).toInt()

        dao.insertTask(
            TaskEntity(
                cohortId = g3,
                name = "Tendido de cable y conexionado en bandeja",
                durationMin = 100,
                frequencyDesc = "Ciclos de 30–60 min",
                postureSummary = "Flexión cervical y postura estática de hombros",
                rotationNotes = "Micro-pausas y cambios de nivel",
                exposureKeysJson = JSONArray(listOf("E3", "E5", "E6", "E10")).toString(),
            ),
        )

        fun buildSurvey(
            cid: Int,
            tenure: String,
            shift: String,
            rot: Boolean,
            symMap: Map<String, Triple<Int, Int, Int>>,
            expMap: Map<String, Int>,
            pain: String,
            prop: String,
        ): SurveyEntity {
            val symJson = JSONObject()
            for ((key, _) in Catalogs.REGIONS) {
                val (s, f, i) = symMap[key] ?: Triple(0, 0, 0)
                symJson.put(key, JSONObject().apply { put("s", s); put("f", f); put("i", i) })
            }
            val expJson = JSONObject()
            for (spec in Catalogs.EXPOSURES) {
                expJson.put(spec.key, expMap[spec.key] ?: 0)
            }
            return SurveyEntity(
                cohortId = cid,
                tenure = tenure,
                shift = shift,
                dailyHours = 8.0,
                effectiveRotation = rot,
                symptomsJson = symJson.toString(),
                exposuresJson = expJson.toString(),
                openPainTasks = pain,
                openProposals = prop,
                submittedAt = "2026-12-02",
            )
        }

        dao.insertSurveys(
            listOf(
                buildSurvey(
                    g1, "2–5 años", "Mañana", false,
                    mapOf("lumbar" to Triple(3, 3, 2), "hombros" to Triple(2, 2, 1), "munecas" to Triple(2, 2, 1)),
                    mapOf("E2" to 80, "E4" to 90, "E5" to 80, "E6" to 80, "E7" to 90, "E9" to 60, "E10" to 80),
                    "Molestia lumbar al desencofrar paneles y vibración en manos con la regla.",
                    "Usar mesas elevadoras y herramientas con menor vibración.",
                ),
                buildSurvey(
                    g1, "> 5 años", "Mañana", false,
                    mapOf("lumbar" to Triple(3, 3, 2), "rodillas" to Triple(2, 2, 1), "pies" to Triple(2, 2, 1)),
                    mapOf("E2" to 90, "E4" to 100, "E5" to 70, "E7" to 100, "E9" to 50, "E10" to 90),
                    "Dolor lumbar al colocar paneles y estar de rodillas en la losa.",
                    "Planificar el izado con equipo auxiliar y alternar tareas.",
                ),
                buildSurvey(
                    g1, "6–24 meses", "Mañana", true,
                    mapOf("hombros" to Triple(2, 2, 1), "munecas" to Triple(2, 3, 1), "cervical" to Triple(1, 2, 0)),
                    mapOf("E3" to 60, "E5" to 80, "E6" to 90, "E10" to 70),
                    "Sobrecarga en hombro y muñeca durante el corte de ferralla.",
                    "Ajustar la mesa de corte y rotar con tareas de montaje.",
                ),
                buildSurvey(
                    g2, "2–5 años", "Mañana", false,
                    mapOf("lumbar" to Triple(3, 3, 2), "rodillas" to Triple(3, 3, 2), "hombros" to Triple(2, 2, 1)),
                    mapOf("E2" to 100, "E4" to 90, "E5" to 70, "E7" to 70, "E10" to 80),
                    "Dolor lumbar y de rodilla por trabajo prolongado en cuclillas.",
                    "Usar banquetas de rodilleras y alternar con trabajo de pie.",
                ),
                buildSurvey(
                    g2, "> 5 años", "Mañana", false,
                    mapOf("lumbar" to Triple(2, 3, 1), "munecas" to Triple(2, 2, 1), "codos" to Triple(2, 2, 0)),
                    mapOf("E4" to 80, "E6" to 90, "E7" to 60, "E9" to 50, "E10" to 70),
                    "Molestia de muñeca con la llana y al transportar sacos.",
                    "Herramientas más ligeras y carretilla para sacos.",
                ),
                buildSurvey(
                    g2, "< 6 meses", "Mañana", true,
                    mapOf("rodillas" to Triple(2, 2, 1), "lumbar" to Triple(2, 2, 1)),
                    mapOf("E2" to 80, "E4" to 70, "E5" to 50, "E10" to 60),
                    "Fatiga en rodillas al final del turno de alicatado.",
                    "Micro-pausas y cambios de postura.",
                ),
                buildSurvey(
                    g3, "2–5 años", "Rotativo", false,
                    mapOf("hombros" to Triple(3, 3, 2), "cervical" to Triple(3, 2, 1), "munecas" to Triple(2, 3, 1)),
                    mapOf("E3" to 80, "E5" to 100, "E6" to 90, "E9" to 50, "E10" to 80),
                    "Sobrecarga de hombro y cuello al montar conductos por encima de la cabeza.",
                    "Usar plataformas elevadoras y brazos de soporte.",
                ),
                buildSurvey(
                    g3, "> 5 años", "Rotativo", false,
                    mapOf("munecas" to Triple(3, 3, 2), "codos" to Triple(2, 2, 1), "hombros" to Triple(2, 2, 1)),
                    mapOf("E5" to 80, "E6" to 100, "E10" to 90),
                    "Dolor de muñeca y codo con el atornillador eléctrico.",
                    "Alternar herramienta y usar suspensiones de brazo.",
                ),
                buildSurvey(
                    g3, "6–24 meses", "Rotativo", true,
                    mapOf("cervical" to Triple(2, 2, 1), "hombros" to Triple(2, 2, 0)),
                    mapOf("E3" to 70, "E5" to 70, "E6" to 60, "E10" to 60),
                    "Cuello cargado durante el tendido de cable en bandeja.",
                    "Subir el plano de trabajo y rotar con montaje en suelo.",
                ),
            ),
        )

        dao.insertTechnicalEvals(
            listOf(
                TechnicalEvalEntity(
                    cohortId = g1,
                    taskId = t1,
                    taskName = "Hormigonado desde bomba y colocación con regla vibratoria",
                    method = "REBA",
                    inputsJson = """{"trunk":4,"neck":2,"legs":3,"upper_arm":4,"lower_arm":2,"wrist":2,"load":2,"coupling":1,"activity":1}""",
                    resultSummary = "REBA = 10 / 15 — riesgo muy alto; actuar con prontitud",
                    normalizedCbt = 88.0,
                    semaphore = "ROJO",
                    evaluator = "Equipo Técnico PRL",
                    evaluatedAt = "2026-12-03",
                ),
                TechnicalEvalEntity(
                    cohortId = g1,
                    taskId = t2,
                    taskName = "Encofrado y desencofrado de muros y losas",
                    method = "NIOSH",
                    inputsJson = """{"weight":25,"lc":23,"h":45,"v":30,"d":80,"a":45,"freq":4,"duration":"2-8h","coupling":"malo","team":"1_persona"}""",
                    resultSummary = "RWL = 8,42 kg | LI = 2,97 — riesgo crítico dorsolumbar",
                    normalizedCbt = 92.0,
                    semaphore = "MORADO",
                    evaluator = "Equipo Técnico PRL",
                    evaluatedAt = "2026-12-03",
                ),
                TechnicalEvalEntity(
                    cohortId = g2,
                    taskId = t5,
                    taskName = "Solado y alicatado con herramientas eléctricas",
                    method = "OWAS",
                    inputsJson = """{"back":3,"arms":2,"legs":5,"load":1}""",
                    resultSummary = "OWAS código 3251 — categoría 3; corrección tan pronto como sea posible",
                    normalizedCbt = 68.0,
                    semaphore = "ROJO",
                    evaluator = "Equipo Técnico PRL",
                    evaluatedAt = "2026-12-03",
                ),
                TechnicalEvalEntity(
                    cohortId = g3,
                    taskId = t8,
                    taskName = "Atornillado y fijación con herramienta eléctrica",
                    method = "RULA",
                    inputsJson = """{"upper_arm":3,"lower_arm":2,"wrist":3,"wrist_twist":2,"neck":3,"trunk":2,"legs":1,"muscle":1,"force":1}""",
                    resultSummary = "RULA = 6 / 7 — intervención a corto plazo",
                    normalizedCbt = 73.0,
                    semaphore = "ROJO",
                    evaluator = "Equipo Técnico PRL",
                    evaluatedAt = "2026-12-03",
                ),
                TechnicalEvalEntity(
                    cohortId = g1,
                    taskId = t2,
                    taskName = "Encofrado y desencofrado de muros y losas",
                    method = "EPR",
                    inputsJson = """{"posture":"pie_inclinado","duration_idx":3,"micro_pauses":false}""",
                    resultSummary = "EPR nivel 3 — cribado positivo; aplicar evaluación específica",
                    normalizedCbt = 64.0,
                    semaphore = "ROJO",
                    evaluator = "Equipo Técnico PRL",
                    evaluatedAt = "2026-12-03",
                ),
            ),
        )

        dao.insertRootCauses(
            listOf(
                RootCauseEntity(
                    cohortId = g1,
                    taskName = "Manipulación de sacos y paneles",
                    priorityFactor = "Carga manual y altura de trabajo",
                    vector6m = "M2. Equipos, útiles y cargas",
                    whyChain = "LI NIOSH > 2,5 -> sacos de 25 kg tomados a 30 cm del suelo -> ausencia de mesas elevadoras y ayudas de izado.",
                    rootCause = "No se planifica la manipulación con equipos auxiliares ni se limitan los pesos.",
                    workshopProposal = "Mesas elevadoras, reparto de cargas y plan de izado.",
                    createdAt = "2026-12-04",
                ),
                RootCauseEntity(
                    cohortId = g2,
                    taskName = "Alicatado y solado",
                    priorityFactor = "Postura de rodilla flexionada",
                    vector6m = "M1. Diseño del puesto y espacio",
                    whyChain = "OWAS categoría 3 -> tronco inclinado y rodilla apoyada -> superficie de trabajo a nivel de suelo.",
                    rootCause = "Diseño de la tarea sin alternancia postural ni útiles de apoyo.",
                    workshopProposal = "Banquetas de rodilleras, plataformas y rotación de tareas.",
                    createdAt = "2026-12-04",
                ),
                RootCauseEntity(
                    cohortId = g3,
                    taskName = "Montaje de conductos en altura",
                    priorityFactor = "Brazos sobre hombros",
                    vector6m = "M3. Método y secuencia operativa",
                    whyChain = "RULA 6 -> elevación mantenida de brazos -> montaje manual sin soporte auxiliar.",
                    rootCause = "Secuencia de montaje que obliga a sostener piezas por encima de la cabeza.",
                    workshopProposal = "Plataformas elevadoras, soportes de brazo y prefabricación.",
                    createdAt = "2026-12-04",
                ),
            ),
        )

        dao.insertActionPlans(
            listOf(
                ActionPlanEntity(
                    cohortId = g1,
                    causeRef = "Sacos de 25 kg a ras de suelo",
                    measureTitle = "Incorporar 4 mesas elevadoras y acordar sacos <= 15 kg con asas",
                    stopLevel = "T - Ingeniería",
                    estimatedReductionPct = 70,
                    viability = "Alta",
                    costEstimate = "8.500 €",
                    responsible = "Jefatura de obra / PRL",
                    dueDate = "2027-01-15",
                    status = "En curso",
                    icpePre = 88.0,
                    notes = "Pendiente de pedido y formación en su uso.",
                ),
                ActionPlanEntity(
                    cohortId = g2,
                    causeRef = "Alicatado en rodilla flexionada",
                    measureTitle = "Banquetas de rodilleras, plataformas y rotación cada 60 min",
                    stopLevel = "S — Sustitución",
                    estimatedReductionPct = 60,
                    viability = "Alta",
                    costEstimate = "1.200 €",
                    responsible = "Encargado de albañilería",
                    dueDate = "2026-12-20",
                    status = "Aprobada",
                    icpePre = 68.0,
                    notes = "Validar con trabajadores antes de implantar.",
                ),
                ActionPlanEntity(
                    cohortId = g3,
                    causeRef = "Montaje manual sobre cabeza",
                    measureTitle = "Plataforma elevadora y soportes de brazo para conductos",
                    stopLevel = "T - Ingeniería",
                    estimatedReductionPct = 75,
                    viability = "Alta",
                    costEstimate = "12.000 €",
                    responsible = "Jefatura de instalaciones",
                    dueDate = "2027-01-10",
                    status = "Propuesta",
                    icpePre = 73.0,
                    notes = "Requiere revisión de espacio y maniobra en obra.",
                ),
            ),
        )

        val l1Key = securityEngine.generateLicenseKey("Titular Propietario PRISMA-ERGO", "OWNR", 99, "2029-12-31")
        val l1Canary = securityEngine.generateCanaryFingerprint(l1Key, "Titular Propietario PRISMA-ERGO")
        dao.insertLicense(
            LicenseEntity(
                orgName = "Titular Propietario PRISMA-ERGO",
                planTier = "OWNR",
                licenseKey = l1Key,
                canaryId = l1Canary,
                maxSeats = 99,
                expiresYmd = "2029-12-31",
                isActive = true,
                createdAt = "2026-12-01",
            ),
        )

        val l2Key = securityEngine.generateLicenseKey("Obra Demostración Madrid Río S.L.", "CORP", 10, "2027-12-31")
        val l2Canary = securityEngine.generateCanaryFingerprint(l2Key, "Obra Demostración Madrid Río S.L.")
        dao.insertLicense(
            LicenseEntity(
                orgName = "Obra Demostración Madrid Río S.L.",
                planTier = "CORP",
                licenseKey = l2Key,
                canaryId = l2Canary,
                maxSeats = 10,
                expiresYmd = "2027-12-31",
                isActive = true,
                createdAt = "2026-12-01",
            ),
        )

        dao.insertSecurityEvents(
            listOf(
                SecurityEventEntity(
                    eventType = "CONSTRUCTION_BUILD",
                    clientIp = "local-device",
                    detail = "Versión nativa Android orientada exclusivamente a construcción.",
                    createdAt = "2026-12-05 09:00",
                ),
                SecurityEventEntity(
                    eventType = "STORAGE_PROTECTED",
                    clientIp = "local-device",
                    detail = "Base de datos Room local con firma criptográfica de licencias e informes.",
                    createdAt = "2026-12-05 09:00",
                ),
                SecurityEventEntity(
                    eventType = "DISCLAIMER_ACTIVE",
                    clientIp = "local-device",
                    detail = "Aviso de no sustitución de formación ni obligaciones de PRL visible en producto e informes.",
                    createdAt = "2026-12-05 09:00",
                ),
            ),
        )
    }
}
