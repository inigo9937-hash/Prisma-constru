package com.example.data

import com.example.domain.ActionPlanUi
import com.example.domain.AnalyticsEngine
import com.example.domain.Catalogs
import com.example.domain.CohortUi
import com.example.domain.ErgonomicsEngine
import com.example.domain.GlobalSummary
import com.example.domain.OwasSample
import com.example.domain.SecurityEngine
import com.example.domain.TaskUi
import com.example.domain.TechEvalResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

data class AppDomainState(
    val study: StudyInfoEntity,
    val cohorts: List<CohortUi>,
    val summary: GlobalSummary,
    val activeLicense: LicenseEntity?,
    val allLicenses: List<LicenseEntity>,
    val securityEvents: List<SecurityEventEntity>,
)

class PrismaRepository(
    private val dao: PrismaDao,
    val security: SecurityEngine,
) {
    private val dateFmt = DateTimeFormatter.ISO_LOCAL_DATE
    private val tsFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

    private fun today(): String = LocalDate.now().format(dateFmt)
    private fun nowTs(): String = LocalDateTime.now().format(tsFmt)

    private data class CoreFlows(
        val study: StudyInfoEntity?,
        val cohorts: List<CohortEntity>,
        val tasks: List<TaskEntity>,
        val surveys: List<SurveyEntity>,
        val techEvals: List<TechnicalEvalEntity>,
    )

    private val coreFlow = combine(
        dao.observeStudyInfo(),
        dao.observeCohorts(),
        dao.observeTasks(),
        dao.observeSurveys(),
        dao.observeTechnicalEvals(),
    ) { study, cohorts, tasks, surveys, techEvals ->
        CoreFlows(study, cohorts, tasks, surveys, techEvals)
    }

    val stateFlow: Flow<AppDomainState?> = combine(
        coreFlow,
        dao.observeRootCauses(),
        dao.observeActionPlans(),
        dao.observeLicenses(),
        dao.observeSecurityEvents(),
    ) { core, causes, actions, licenses, events ->
        val study = core.study ?: return@combine null
        val todayStr = today()
        val activeLic = licenses.lastOrNull { it.isActive && it.expiresYmd >= todayStr }

        val cohortsUi = core.cohorts.map { cohort ->
            val cid = cohort.id
            val cTasks = core.tasks.filter { it.cohortId == cid }
            val cSurveys = core.surveys.filter { it.cohortId == cid }
            val cTech = core.techEvals.filter { it.cohortId == cid }
            val cCauses = causes.filter { it.cohortId == cid }
            val cActions = actions.filter { it.cohortId == cid }.map { a ->
                val delta = if (a.icpePost != null && a.icpePre > 0.0) {
                    (((a.icpePre - a.icpePost) / a.icpePre) * 100.0 * 10.0).roundToInt() / 10.0
                } else {
                    null
                }
                ActionPlanUi(a, delta)
            }

            val analytics = AnalyticsEngine.computeCohortAnalytics(
                cohort = cohort,
                surveys = cSurveys,
                techEvals = cTech,
                tasks = cTasks,
                minAnon = study.minAnonResponses,
            )

            val seal = activeLic?.let { lic ->
                security.signReportDocument(
                    companyName = study.companyName,
                    cohortCode = cohort.code,
                    icpeScore = analytics.icpeGlobal,
                    licenseRef = lic.canaryId,
                )
            }

            CohortUi(
                entity = cohort,
                tasks = cTasks.map { TaskUi(it, AnalyticsEngine.parseExposureKeys(it.exposureKeysJson)) },
                technicalEvals = cTech,
                rootCauses = cCauses,
                actionPlans = cActions,
                analytics = analytics,
                reportSeal = seal,
            )
        }

        AppDomainState(
            study = study,
            cohorts = cohortsUi,
            summary = AnalyticsEngine.computeGlobalSummary(cohortsUi),
            activeLicense = activeLic,
            allLicenses = licenses,
            securityEvents = events,
        )
    }.onStart {
        DatabaseSeeder.ensureSeeded(dao, security)
    }

    suspend fun findCohortByToken(token: String): CohortEntity? =
        dao.findCohortByToken(token.trim().uppercase())

    suspend fun getStudyOnce(): StudyInfoEntity? = dao.getStudyInfoOnce()

    suspend fun createCohort(
        name: String,
        code: String,
        department: String,
        headcount: Int,
        shiftPattern: String,
        rotationLevel: String,
        description: String,
    ) {
        val cleanName = name.trim().take(160)
        require(cleanName.isNotEmpty()) { "El nombre del colectivo es obligatorio." }
        require(headcount in 1..10000) { "La plantilla debe estar entre 1 y 10.000." }
        val nextNum = dao.countCohorts() + 1
        val finalCode = code.trim().ifEmpty { "GES-%02d".format(nextNum) }.take(40)
        dao.insertCohort(
            CohortEntity(
                code = finalCode,
                name = cleanName,
                department = department.trim().ifEmpty { "Obra" }.take(80),
                headcount = headcount,
                shiftPattern = shiftPattern.trim().ifEmpty { "Jornada completa (8 h)" }.take(120),
                rotationLevel = rotationLevel.trim().ifEmpty { "Sin rotación" }.take(160),
                description = description.trim().take(1000),
                surveyToken = security.generateSurveyToken(),
                createdAt = today(),
            ),
        )
    }

    suspend fun createTask(
        cohortId: Int,
        name: String,
        durationMin: Int,
        frequencyDesc: String,
        postureSummary: String,
        rotationNotes: String,
        exposureKeys: List<String>,
    ) {
        val cleanName = name.trim().take(200)
        require(cleanName.isNotEmpty()) { "El nombre de la tarea es obligatorio." }
        require(durationMin in 5..720) { "La duración debe estar entre 5 y 720 min/día." }
        val validExposures = exposureKeys.map { it.trim().uppercase() }.filter { it in Catalogs.EXPOSURE_KEYS }.distinct()
        dao.insertTask(
            TaskEntity(
                cohortId = cohortId,
                name = cleanName,
                durationMin = durationMin,
                frequencyDesc = frequencyDesc.trim().ifEmpty { "Habitual" }.take(160),
                postureSummary = postureSummary.trim().take(500),
                rotationNotes = rotationNotes.trim().take(500),
                exposureKeysJson = JSONArray(validExposures).toString(),
            ),
        )
    }

    suspend fun updateTaskExposures(taskId: Int, exposureKeys: List<String>) {
        val validExposures = exposureKeys.map { it.trim().uppercase() }.filter { it in Catalogs.EXPOSURE_KEYS }.distinct()
        dao.updateTaskExposures(taskId, JSONArray(validExposures).toString())
    }

    suspend fun deleteTask(taskId: Int) = dao.deleteTaskById(taskId)

    suspend fun submitPublicSurvey(
        cohortId: Int,
        tenure: String,
        shift: String,
        dailyHours: Double,
        effectiveRotation: Boolean,
        symptoms: Map<String, Triple<Int, Int, Int>>,
        exposures: Map<String, Int>,
        openPainTasks: String,
        openProposals: String,
    ) {
        require(dailyHours in 0.5..24.0) { "Las horas diarias deben estar entre 0,5 y 24." }
        val symJson = JSONObject()
        for ((rKey, _) in Catalogs.REGIONS) {
            val (s, f, i) = symptoms[rKey] ?: Triple(0, 0, 0)
            symJson.put(
                rKey,
                JSONObject().apply {
                    put("s", s.coerceIn(0, 3))
                    put("f", f.coerceIn(0, 3))
                    put("i", i.coerceIn(0, 2))
                },
            )
        }
        val expJson = JSONObject()
        for (spec in Catalogs.EXPOSURES) {
            expJson.put(spec.key, (exposures[spec.key] ?: 0).coerceIn(0, 100))
        }
        dao.insertSurvey(
            SurveyEntity(
                cohortId = cohortId,
                tenure = tenure.take(40),
                shift = shift.take(40),
                dailyHours = dailyHours,
                effectiveRotation = effectiveRotation,
                symptomsJson = symJson.toString(),
                exposuresJson = expJson.toString(),
                openPainTasks = openPainTasks.trim().take(2000),
                openProposals = openProposals.trim().take(2000),
                submittedAt = today(),
            ),
        )
    }

    suspend fun saveTechnicalEvaluation(
        cohortId: Int,
        taskId: Int,
        result: TechEvalResult,
        inputsJson: String,
        evaluator: String,
    ) {
        val task = dao.getTaskById(taskId) ?: error("Selecciona una tarea válida del colectivo.")
        dao.insertTechnicalEval(
            TechnicalEvalEntity(
                cohortId = cohortId,
                taskId = task.id,
                taskName = task.name,
                method = result.method.name,
                inputsJson = inputsJson,
                resultSummary = result.summary,
                normalizedCbt = result.cbt.toDouble(),
                semaphore = result.semaphore.label,
                evaluator = evaluator.ifBlank { "Equipo Técnico PRL" }.take(160),
                evaluatedAt = today(),
            ),
        )
    }

    suspend fun relinkTechnicalEval(evalId: Int, taskId: Int) {
        val task = dao.getTaskById(taskId) ?: error("Tarea no encontrada.")
        dao.relinkTechnicalEval(evalId, task.id, task.name)
    }

    suspend fun deleteTechnicalEval(evalId: Int) = dao.deleteTechnicalEvalById(evalId)

    suspend fun createRootCause(
        cohortId: Int,
        taskName: String,
        priorityFactor: String,
        vector6m: String,
        whyChain: String,
        rootCause: String,
        workshopProposal: String,
    ) {
        require(rootCause.isNotBlank()) { "Describe la causa raíz identificada." }
        dao.insertRootCause(
            RootCauseEntity(
                cohortId = cohortId,
                taskName = taskName.trim().ifEmpty { "Tarea de obra" }.take(200),
                priorityFactor = priorityFactor.trim().take(200),
                vector6m = vector6m.take(120),
                whyChain = whyChain.trim().take(1500),
                rootCause = rootCause.trim().take(1000),
                workshopProposal = workshopProposal.trim().take(1000),
                createdAt = today(),
            ),
        )
    }

    suspend fun deleteRootCause(id: Int) = dao.deleteRootCauseById(id)

    suspend fun createActionPlan(
        cohortId: Int,
        measureTitle: String,
        causeRef: String,
        stopLevel: String,
        estimatedReductionPct: Int,
        viability: String,
        costEstimate: String,
        responsible: String,
        dueDate: String,
        icpePre: Double,
        notes: String,
    ) {
        val title = measureTitle.trim().take(300)
        require(title.isNotEmpty()) { "El título de la medida es obligatorio." }
        dao.insertActionPlan(
            ActionPlanEntity(
                cohortId = cohortId,
                causeRef = causeRef.trim().ifEmpty { "Factor prioritario" }.take(300),
                measureTitle = title,
                stopLevel = stopLevel.take(80),
                estimatedReductionPct = estimatedReductionPct.coerceIn(0, 100),
                viability = viability.take(40),
                costEstimate = costEstimate.trim().ifEmpty { "Por presupuestar" }.take(80),
                responsible = responsible.trim().ifEmpty { "Dirección / PRL" }.take(160),
                dueDate = dueDate.trim().ifEmpty { today() }.take(10),
                status = "Propuesta",
                icpePre = icpePre.coerceIn(0.0, 100.0),
                notes = notes.trim().take(1500),
            ),
        )
    }

    suspend fun updateActionPlan(
        existing: ActionPlanEntity,
        status: String,
        icpePost: Double?,
        workerValidationPct: Int?,
        noNewRisks: Boolean,
        notes: String,
    ) {
        dao.updateActionPlan(
            existing.copy(
                status = status,
                icpePost = icpePost?.coerceIn(0.0, 100.0),
                workerValidationPct = workerValidationPct?.coerceIn(0, 100),
                noNewRisks = noNewRisks,
                notes = notes.trim().take(1500),
            ),
        )
    }

    suspend fun deleteActionPlan(id: Int) = dao.deleteActionPlanById(id)

    suspend fun updateStudyInfo(
        companyName: String,
        cifSector: String,
        workCenter: String,
        evaluatorName: String,
        evaluatorCredential: String,
        minAnonResponses: Int,
    ) {
        require(companyName.isNotBlank()) { "El nombre de la empresa es obligatorio." }
        val current = dao.getStudyInfoOnce()
        dao.upsertStudyInfo(
            StudyInfoEntity(
                id = 1,
                companyName = companyName.trim().take(160),
                cifSector = cifSector.trim().take(160),
                workCenter = workCenter.trim().take(200),
                evaluatorName = evaluatorName.trim().take(160),
                evaluatorCredential = evaluatorCredential.trim().take(300),
                coeDate = current?.coeDate ?: today(),
                minAnonResponses = minAnonResponses.coerceIn(2, 100),
            ),
        )
    }

    suspend fun issueLicense(orgName: String, planTier: String, maxSeats: Int, expiresYmd: String) {
        val cleanOrg = orgName.trim().take(160)
        require(cleanOrg.isNotEmpty()) { "La entidad es obligatoria." }
        val seats = maxSeats.coerceIn(1, 999)
        val tier = planTier.trim().uppercase().take(4).ifEmpty { "PRO" }
        val exp = expiresYmd.trim().ifEmpty { "2027-12-31" }.take(10)
        val lkey = security.generateLicenseKey(cleanOrg, tier, seats, exp)
        val canary = security.generateCanaryFingerprint(lkey, cleanOrg)
        dao.insertLicense(
            LicenseEntity(
                orgName = cleanOrg,
                planTier = tier,
                licenseKey = lkey,
                canaryId = canary,
                maxSeats = seats,
                expiresYmd = exp,
                isActive = true,
                createdAt = today(),
            ),
        )
        logSecurityEvent("LICENSE_ISSUED", "Emitida licencia $tier para $cleanOrg")
    }

    suspend fun toggleLicense(license: LicenseEntity) {
        val next = !license.isActive
        dao.setLicenseActive(license.id, next)
        logSecurityEvent(
            if (next) "LICENSE_REACTIVATED" else "LICENSE_REVOKED",
            "Licencia ${license.canaryId} de ${license.orgName}",
        )
    }

    suspend fun logSecurityEvent(eventType: String, detail: String) {
        dao.insertSecurityEvent(
            SecurityEventEntity(
                eventType = eventType.take(40),
                clientIp = "local-device",
                detail = detail.take(240),
                createdAt = nowTs(),
            ),
        )
    }

    fun buildOwasInputsJson(back: Int, arms: Int, legs: Int, load: Int, samples: List<OwasSample>): String {
        val obj = JSONObject()
        obj.put("back", back)
        obj.put("arms", arms)
        obj.put("legs", legs)
        obj.put("load", load)
        if (samples.size > 1) {
            val arr = JSONArray()
            samples.forEach { s ->
                arr.put(
                    JSONObject().apply {
                        put("back", s.back)
                        put("arms", s.arms)
                        put("legs", s.legs)
                        put("load", s.load)
                        put("label", s.label)
                    },
                )
            }
            obj.put("samples", arr)
        }
        return obj.toString()
    }
}
