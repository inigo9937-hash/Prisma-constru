package com.example.domain

import com.example.data.ActionPlanEntity
import com.example.data.CohortEntity
import com.example.data.RootCauseEntity
import com.example.data.SurveyEntity
import com.example.data.TaskEntity
import com.example.data.TechnicalEvalEntity
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class RegionStat(
    val key: String,
    val label: String,
    val pps: Double,
    val prevalencePct: Double,
    val severeLimitPct: Double,
    val semaphore: SemaphoreLevel,
)

data class ExposurePriorityStat(
    val key: String,
    val label: String,
    val linkedRegions: List<String>,
    val idec: Double,
    val highDosePct: Double,
    val linkedPps: Double,
    val matchedCbt: Double?,
    val icpe: Double,
    val semaphore: SemaphoreLevel,
)

data class OpenComment(
    val pain: String,
    val proposal: String,
)

data class CohortAnalytics(
    val nResponses: Int,
    val participationPct: Double,
    val representativityOk: Boolean,
    val anonShieldActive: Boolean,
    val regions: List<RegionStat>,
    val exposures: List<ExposurePriorityStat>,
    val priorities: List<ExposurePriorityStat>,
    val ppsTop: Double,
    val idecTop: Double,
    val cbtTop: Double,
    val icpeGlobal: Double,
    val semaphore: SemaphoreLevel,
    val openComments: List<OpenComment>,
)

data class ActionPlanUi(
    val entity: ActionPlanEntity,
    val deltaRrPct: Double?,
)

data class TaskUi(
    val entity: TaskEntity,
    val exposureKeys: List<String>,
)

data class CohortUi(
    val entity: CohortEntity,
    val tasks: List<TaskUi>,
    val technicalEvals: List<TechnicalEvalEntity>,
    val rootCauses: List<RootCauseEntity>,
    val actionPlans: List<ActionPlanUi>,
    val analytics: CohortAnalytics,
    val reportSeal: ReportSeal?,
)

data class GlobalSummary(
    val cohortsCount: Int,
    val totalHeadcount: Int,
    val totalSurveys: Int,
    val globalParticipationPct: Double,
    val avgIcpe: Double,
    val globalSemaphore: SemaphoreLevel,
    val totalActions: Int,
    val verifiedActions: Int,
    val avgDeltaRrPct: Double,
)

object AnalyticsEngine {

    private fun round1(value: Double): Double = (value * 10.0).roundToInt() / 10.0

    fun parseExposureKeys(json: String?): List<String> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { idx ->
                val v = arr.optString(idx).trim().uppercase()
                v.takeIf { it in Catalogs.EXPOSURE_KEYS }
            }.distinct()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun computeCohortAnalytics(
        cohort: CohortEntity,
        surveys: List<SurveyEntity>,
        techEvals: List<TechnicalEvalEntity>,
        tasks: List<TaskEntity>,
        minAnon: Int,
    ): CohortAnalytics {
        val n = surveys.size
        val headcount = max(1, cohort.headcount)
        val participationPct = round1(min(100.0, (n.toDouble() / headcount) * 100.0))
        val anonProtected = n < minAnon
        val taskIds = tasks.map { it.id }.toSet()
        val linkedTech = techEvals.filter { it.taskId != null && it.taskId in taskIds }
        val cbtMax = linkedTech.maxOfOrNull { it.normalizedCbt } ?: 0.0

        if (n == 0 || anonProtected) {
            val regionStats = Catalogs.REGIONS.map { (key, label) ->
                RegionStat(key, label, 0.0, 0.0, 0.0, SemaphoreLevel.VERDE)
            }
            val exposureStats = Catalogs.EXPOSURES.map { spec ->
                ExposurePriorityStat(
                    key = spec.key,
                    label = spec.label,
                    linkedRegions = spec.linkedRegions,
                    idec = 0.0,
                    highDosePct = 0.0,
                    linkedPps = 0.0,
                    matchedCbt = null,
                    icpe = 0.0,
                    semaphore = SemaphoreLevel.VERDE,
                )
            }
            val icpeGlobal = round1(cbtMax)
            return CohortAnalytics(
                nResponses = n,
                participationPct = participationPct,
                representativityOk = participationPct >= 60.0,
                anonShieldActive = anonProtected,
                regions = regionStats,
                exposures = exposureStats,
                priorities = emptyList(),
                ppsTop = 0.0,
                idecTop = 0.0,
                cbtTop = round1(cbtMax),
                icpeGlobal = icpeGlobal,
                semaphore = SemaphoreLevel.fromScore(icpeGlobal),
                openComments = emptyList(),
            )
        }

        val parsedSurveys = surveys.map { s ->
            val symObj = try { JSONObject(s.symptomsJson) } catch (_: Exception) { JSONObject() }
            val expObj = try { JSONObject(s.exposuresJson) } catch (_: Exception) { JSONObject() }
            Triple(symObj, expObj, OpenComment(s.openPainTasks, s.openProposals))
        }

        val regionMap = mutableMapOf<String, RegionStat>()
        val regionStats = Catalogs.REGIONS.map { (rKey, rLabel) ->
            var csiSum = 0.0
            var anySym = 0
            var severeLim = 0
            for ((symObj, _, _) in parsedSurveys) {
                val item = symObj.optJSONObject(rKey)
                val sv = item?.optDouble("s", 0.0) ?: 0.0
                val fv = item?.optDouble("f", 0.0) ?: 0.0
                val iv = item?.optDouble("i", 0.0) ?: 0.0
                if (sv > 0.0) anySym += 1
                if (iv >= 2.0) severeLim += 1
                val csi = ((sv / 3.0) * 0.45 + (fv / 3.0) * 0.35 + (iv / 2.0) * 0.20) * 100.0
                csiSum += csi
            }
            val meanCsi = csiSum / n
            val prevPct = (anySym.toDouble() / n) * 100.0
            val sevPct = (severeLim.toDouble() / n) * 100.0
            val boost = min(18.0, max(0.0, (sevPct - 15.0) * 0.55))
            val pps = round1(min(100.0, meanCsi + boost))
            val stat = RegionStat(
                key = rKey,
                label = rLabel,
                pps = pps,
                prevalencePct = round1(prevPct),
                severeLimitPct = round1(sevPct),
                semaphore = SemaphoreLevel.fromScore(pps),
            )
            regionMap[rKey] = stat
            stat
        }

        val taskExposureMap = tasks.associate { it.id to parseExposureKeys(it.exposureKeysJson).toSet() }
        val hasTech = linkedTech.isNotEmpty()

        val exposureStats = Catalogs.EXPOSURES.map { spec ->
            val vals = parsedSurveys.map { (_, expObj, _) -> expObj.optDouble(spec.key, 0.0) }
            val idec = round1(vals.sum() / n)
            val highDose = round1((vals.count { it >= 50.0 }.toDouble() / n) * 100.0)
            val linkedPps = spec.linkedRegions.mapNotNull { regionMap[it]?.pps }.maxOrNull() ?: 0.0

            val matchedValues = linkedTech.mapNotNull { eval ->
                val tid = eval.taskId
                if (tid != null && spec.key in (taskExposureMap[tid] ?: emptySet())) {
                    eval.normalizedCbt
                } else {
                    null
                }
            }
            val matchedCbt = matchedValues.maxOrNull()
            val icpeItem = if (matchedCbt != null) {
                round1(0.35 * linkedPps + 0.30 * idec + 0.35 * matchedCbt)
            } else {
                round1(0.52 * linkedPps + 0.48 * idec)
            }
            ExposurePriorityStat(
                key = spec.key,
                label = spec.label,
                linkedRegions = spec.linkedRegions,
                idec = idec,
                highDosePct = highDose,
                linkedPps = linkedPps,
                matchedCbt = matchedCbt,
                icpe = icpeItem,
                semaphore = SemaphoreLevel.fromScore(icpeItem),
            )
        }

        val priorities = exposureStats.sortedByDescending { it.icpe }
        val ppsSorted = regionStats.map { it.pps }.sortedDescending()
        val idecSorted = exposureStats.map { it.idec }.sortedDescending()
        val ppsTop = round1(ppsSorted.take(2).average().takeIf { !it.isNaN() } ?: 0.0)
        val idecTop = round1(idecSorted.take(2).average().takeIf { !it.isNaN() } ?: 0.0)

        val icpeGlobal = if (hasTech) {
            round1(0.35 * ppsTop + 0.30 * idecTop + 0.35 * cbtMax)
        } else {
            round1(0.52 * ppsTop + 0.48 * idecTop)
        }

        val openComments = parsedSurveys
            .map { it.third }
            .filter { it.pain.isNotBlank() || it.proposal.isNotBlank() }

        return CohortAnalytics(
            nResponses = n,
            participationPct = participationPct,
            representativityOk = participationPct >= 60.0,
            anonShieldActive = false,
            regions = regionStats,
            exposures = exposureStats,
            priorities = priorities,
            ppsTop = ppsTop,
            idecTop = idecTop,
            cbtTop = round1(cbtMax),
            icpeGlobal = icpeGlobal,
            semaphore = SemaphoreLevel.fromScore(icpeGlobal),
            openComments = openComments,
        )
    }

    fun computeGlobalSummary(cohorts: List<CohortUi>): GlobalSummary {
        val totalHeadcount = cohorts.sumOf { it.entity.headcount }
        val totalSurveys = cohorts.sumOf { it.analytics.nResponses }
        val avgIcpe = if (cohorts.isEmpty()) 0.0 else round1(cohorts.sumOf { it.analytics.icpeGlobal } / cohorts.size)
        val allActions = cohorts.flatMap { it.actionPlans }
        val deltas = allActions.mapNotNull { it.deltaRrPct }
        val avgDelta = if (deltas.isEmpty()) 0.0 else round1(deltas.average())
        return GlobalSummary(
            cohortsCount = cohorts.size,
            totalHeadcount = totalHeadcount,
            totalSurveys = totalSurveys,
            globalParticipationPct = round1((totalSurveys.toDouble() / max(1, totalHeadcount)) * 100.0),
            avgIcpe = avgIcpe,
            globalSemaphore = SemaphoreLevel.fromScore(avgIcpe),
            totalActions = allActions.size,
            verifiedActions = deltas.size,
            avgDeltaRrPct = avgDelta,
        )
    }
}
