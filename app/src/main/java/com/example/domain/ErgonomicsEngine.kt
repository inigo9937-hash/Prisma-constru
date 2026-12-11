package com.example.domain

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class TechMethod(val displayName: String, val subtitle: String) {
    REBA("REBA", "Cuerpo entero dinámico / impredecible"),
    OWAS("OWAS", "Muestreo por códigos de 4 dígitos"),
    NIOSH("NIOSH", "Levantamiento manual de cargas"),
    RULA("RULA", "Miembro superior, cuello y tronco"),
    EPR("EPR", "Cribado rápido de carga estática"),
}

sealed interface TechEvalResult {
    val method: TechMethod
    val cbt: Int
    val semaphore: SemaphoreLevel
    val summary: String
    val details: List<Pair<String, String>>
}

data class NioshMultiplier(
    val key: String,
    val label: String,
    val value: Double,
    val hint: String,
)

data class NioshResult(
    val rwl: Double,
    val li: Double,
    val multipliers: List<NioshMultiplier>,
    val worst: NioshMultiplier,
    override val cbt: Int,
    override val semaphore: SemaphoreLevel,
    val interpretation: String,
    override val summary: String,
) : TechEvalResult {
    override val method: TechMethod = TechMethod.NIOSH
    override val details: List<Pair<String, String>>
        get() = listOf(
            "Peso Límite Recomendado (RWL)" to "$rwl kg",
            "Índice de Levantamiento (LI)" to "$li",
            "Factor más penalizador" to "${worst.key} (${worst.value})",
        ) + multipliers.map { it.label to "${it.value} · ${it.hint}" }
}

data class RulaResult(
    val postureA: Int,
    val postureB: Int,
    val scoreC: Int,
    val scoreD: Int,
    val finalScore: Int,
    val actionLevel: Int,
    val actionText: String,
    override val cbt: Int,
    override val semaphore: SemaphoreLevel,
    override val summary: String,
) : TechEvalResult {
    override val method: TechMethod = TechMethod.RULA
    override val details: List<Pair<String, String>>
        get() = listOf(
            "Puntuación final RULA" to "$finalScore / 7",
            "Nivel de actuación" to "Nivel $actionLevel",
            "Grupo A (Postura=$postureA, Total C)" to "$scoreC",
            "Grupo B (Postura=$postureB, Total D)" to "$scoreD",
        )
}

data class RebaResult(
    val scoreA: Int,
    val scoreB: Int,
    val scoreC: Int,
    val finalScore: Int,
    val riskLabel: String,
    override val cbt: Int,
    override val semaphore: SemaphoreLevel,
    override val summary: String,
) : TechEvalResult {
    override val method: TechMethod = TechMethod.REBA
    override val details: List<Pair<String, String>>
        get() = listOf(
            "Puntuación final REBA" to "$finalScore / 15",
            "Grupo A (Tronco/Cuello/Piernas+Carga)" to "$scoreA",
            "Grupo B (Brazo/Antebrazo/Muñeca+Agarre)" to "$scoreB",
            "Tabla C" to "$scoreC",
        )
}

data class OwasSample(
    val back: Int,
    val arms: Int,
    val legs: Int,
    val load: Int,
    val label: String = "Postura actual",
) {
    val code: String get() = "$back$arms$legs$load"
}

data class OwasSampleResult(
    val sample: OwasSample,
    val category: Int,
)

data class OwasResult(
    val code: String,
    val category: Int,
    val maxCategory: Int,
    val owasIndex: Int,
    val highRiskPct: Int,
    val samplesCount: Int,
    val samples: List<OwasSampleResult>,
    val actionText: String,
    override val cbt: Int,
    override val semaphore: SemaphoreLevel,
    override val summary: String,
) : TechEvalResult {
    override val method: TechMethod = TechMethod.OWAS
    override val details: List<Pair<String, String>>
        get() = listOf(
            "Código OWAS" to code,
            "Categoría efectiva" to "$maxCategory / 4",
            "Índice global OWAS" to "$owasIndex / 400",
            "Observaciones en Cat. 3–4" to "$highRiskPct% ($samplesCount obs.)",
        )
}

data class EprResult(
    val postureLabel: String,
    val durationLabel: String,
    val level: Int,
    val actionText: String,
    override val cbt: Int,
    override val semaphore: SemaphoreLevel,
    override val summary: String,
) : TechEvalResult {
    override val method: TechMethod = TechMethod.EPR
    override val details: List<Pair<String, String>>
        get() = listOf(
            "Postura evaluada" to postureLabel,
            "Duración mantenida" to durationLabel,
            "Nivel de carga estática" to "Nivel $level / 4",
        )
}

data class MethodRecommendation(
    val primary: String,
    val secondary: String,
    val title: String,
    val reason: String,
)

data class EprPostureDef(val key: String, val label: String, val scores: List<Int>)

object ErgonomicsEngine {

    private fun jsRound(value: Double): Int = floor(value + 0.5).toInt()

    private fun round2(value: Double): Double = ((value + 1e-12) * 100.0).roundToInt() / 100.0

    private data class NioshFmRow(val maxF: Double, val s: Pair<Double, Double>, val m: Pair<Double, Double>, val l: Pair<Double, Double>)

    private val NIOSH_FM_ROWS = listOf(
        NioshFmRow(0.2, 1.0 to 1.0, 0.95 to 0.95, 0.85 to 0.85),
        NioshFmRow(0.5, 0.97 to 0.97, 0.92 to 0.92, 0.81 to 0.81),
        NioshFmRow(1.0, 0.94 to 0.94, 0.88 to 0.88, 0.75 to 0.75),
        NioshFmRow(2.0, 0.91 to 0.91, 0.84 to 0.84, 0.65 to 0.65),
        NioshFmRow(3.0, 0.88 to 0.88, 0.79 to 0.79, 0.55 to 0.55),
        NioshFmRow(4.0, 0.84 to 0.84, 0.72 to 0.72, 0.45 to 0.45),
        NioshFmRow(5.0, 0.80 to 0.80, 0.60 to 0.60, 0.35 to 0.35),
        NioshFmRow(6.0, 0.75 to 0.75, 0.50 to 0.50, 0.27 to 0.27),
        NioshFmRow(7.0, 0.70 to 0.70, 0.42 to 0.42, 0.22 to 0.22),
        NioshFmRow(8.0, 0.60 to 0.60, 0.35 to 0.35, 0.18 to 0.18),
        NioshFmRow(9.0, 0.52 to 0.52, 0.30 to 0.30, 0.00 to 0.15),
        NioshFmRow(10.0, 0.45 to 0.45, 0.26 to 0.26, 0.00 to 0.13),
        NioshFmRow(11.0, 0.41 to 0.41, 0.00 to 0.23, 0.00 to 0.00),
        NioshFmRow(12.0, 0.37 to 0.37, 0.00 to 0.21, 0.00 to 0.00),
        NioshFmRow(13.0, 0.00 to 0.34, 0.00 to 0.00, 0.00 to 0.00),
        NioshFmRow(15.0, 0.00 to 0.28, 0.00 to 0.00, 0.00 to 0.00),
    )

    private val RULA_TABLE_A = arrayOf(
        arrayOf(intArrayOf(1, 2), intArrayOf(2, 2), intArrayOf(2, 3), intArrayOf(3, 3)),
        arrayOf(intArrayOf(2, 2), intArrayOf(2, 2), intArrayOf(3, 3), intArrayOf(3, 3)),
        arrayOf(intArrayOf(2, 3), intArrayOf(3, 3), intArrayOf(3, 3), intArrayOf(4, 4)),
        arrayOf(intArrayOf(2, 3), intArrayOf(3, 3), intArrayOf(3, 4), intArrayOf(4, 4)),
        arrayOf(intArrayOf(3, 3), intArrayOf(3, 4), intArrayOf(4, 4), intArrayOf(4, 4)),
        arrayOf(intArrayOf(3, 4), intArrayOf(4, 4), intArrayOf(4, 4), intArrayOf(5, 5)),
        arrayOf(intArrayOf(3, 3), intArrayOf(4, 4), intArrayOf(4, 4), intArrayOf(5, 5)),
        arrayOf(intArrayOf(3, 4), intArrayOf(4, 4), intArrayOf(4, 4), intArrayOf(5, 5)),
        arrayOf(intArrayOf(4, 4), intArrayOf(4, 4), intArrayOf(4, 5), intArrayOf(5, 5)),
        arrayOf(intArrayOf(4, 4), intArrayOf(4, 4), intArrayOf(4, 5), intArrayOf(5, 5)),
        arrayOf(intArrayOf(4, 4), intArrayOf(4, 4), intArrayOf(4, 5), intArrayOf(5, 5)),
        arrayOf(intArrayOf(4, 4), intArrayOf(4, 5), intArrayOf(5, 5), intArrayOf(6, 6)),
        arrayOf(intArrayOf(5, 5), intArrayOf(5, 5), intArrayOf(5, 6), intArrayOf(6, 7)),
        arrayOf(intArrayOf(5, 6), intArrayOf(6, 6), intArrayOf(6, 7), intArrayOf(7, 7)),
        arrayOf(intArrayOf(6, 6), intArrayOf(6, 7), intArrayOf(7, 7), intArrayOf(7, 8)),
        arrayOf(intArrayOf(7, 7), intArrayOf(7, 7), intArrayOf(7, 8), intArrayOf(8, 9)),
        arrayOf(intArrayOf(8, 8), intArrayOf(8, 8), intArrayOf(8, 9), intArrayOf(9, 9)),
        arrayOf(intArrayOf(9, 9), intArrayOf(9, 9), intArrayOf(9, 9), intArrayOf(9, 9)),
    )

    private val RULA_TABLE_B = arrayOf(
        arrayOf(intArrayOf(1, 3), intArrayOf(2, 3), intArrayOf(3, 4), intArrayOf(5, 5), intArrayOf(6, 6), intArrayOf(7, 7)),
        arrayOf(intArrayOf(2, 3), intArrayOf(2, 3), intArrayOf(4, 5), intArrayOf(5, 5), intArrayOf(6, 7), intArrayOf(7, 7)),
        arrayOf(intArrayOf(3, 3), intArrayOf(3, 4), intArrayOf(4, 5), intArrayOf(5, 6), intArrayOf(6, 7), intArrayOf(7, 7)),
        arrayOf(intArrayOf(5, 5), intArrayOf(5, 6), intArrayOf(6, 7), intArrayOf(7, 7), intArrayOf(7, 7), intArrayOf(8, 8)),
        arrayOf(intArrayOf(7, 7), intArrayOf(7, 7), intArrayOf(7, 8), intArrayOf(8, 8), intArrayOf(8, 8), intArrayOf(8, 8)),
        arrayOf(intArrayOf(8, 8), intArrayOf(8, 8), intArrayOf(8, 8), intArrayOf(8, 9), intArrayOf(9, 9), intArrayOf(9, 9)),
    )

    private val RULA_TABLE_C = arrayOf(
        intArrayOf(1, 2, 3, 3, 4, 5, 5),
        intArrayOf(2, 2, 3, 4, 4, 5, 5),
        intArrayOf(3, 3, 3, 4, 4, 5, 6),
        intArrayOf(3, 3, 3, 4, 5, 6, 6),
        intArrayOf(4, 4, 4, 5, 6, 7, 7),
        intArrayOf(4, 4, 5, 6, 6, 7, 7),
        intArrayOf(5, 5, 6, 6, 7, 7, 7),
        intArrayOf(5, 5, 6, 7, 7, 7, 7),
    )

    private val REBA_TABLE_A = arrayOf(
        arrayOf(intArrayOf(1, 2, 3, 4), intArrayOf(1, 2, 3, 4), intArrayOf(3, 3, 5, 6)),
        arrayOf(intArrayOf(2, 3, 4, 5), intArrayOf(3, 4, 5, 6), intArrayOf(4, 5, 6, 7)),
        arrayOf(intArrayOf(2, 4, 5, 6), intArrayOf(4, 5, 6, 7), intArrayOf(5, 6, 7, 8)),
        arrayOf(intArrayOf(3, 5, 6, 7), intArrayOf(5, 6, 7, 8), intArrayOf(6, 7, 8, 9)),
        arrayOf(intArrayOf(4, 6, 7, 8), intArrayOf(6, 7, 8, 9), intArrayOf(7, 8, 9, 9)),
    )

    private val REBA_TABLE_B = arrayOf(
        arrayOf(intArrayOf(1, 2, 2), intArrayOf(1, 2, 3)),
        arrayOf(intArrayOf(1, 2, 3), intArrayOf(2, 3, 4)),
        arrayOf(intArrayOf(3, 4, 5), intArrayOf(4, 5, 5)),
        arrayOf(intArrayOf(4, 5, 5), intArrayOf(5, 6, 7)),
        arrayOf(intArrayOf(6, 7, 8), intArrayOf(7, 8, 8)),
        arrayOf(intArrayOf(7, 8, 8), intArrayOf(8, 9, 9)),
    )

    private val REBA_TABLE_C = arrayOf(
        intArrayOf(1, 1, 1, 2, 3, 3, 4, 5, 6, 7, 7, 7),
        intArrayOf(1, 2, 2, 3, 4, 4, 5, 6, 6, 7, 7, 8),
        intArrayOf(2, 3, 3, 3, 4, 5, 6, 7, 7, 8, 8, 8),
        intArrayOf(3, 4, 4, 4, 5, 6, 7, 8, 8, 9, 9, 9),
        intArrayOf(4, 4, 4, 5, 6, 7, 8, 8, 9, 9, 9, 9),
        intArrayOf(6, 6, 6, 7, 8, 8, 9, 9, 10, 10, 10, 10),
        intArrayOf(7, 7, 7, 8, 9, 9, 9, 10, 10, 11, 11, 11),
        intArrayOf(8, 8, 8, 9, 10, 10, 10, 10, 10, 11, 11, 11),
        intArrayOf(9, 9, 9, 10, 10, 10, 11, 11, 11, 12, 12, 12),
        intArrayOf(10, 10, 10, 11, 11, 11, 11, 12, 12, 12, 12, 12),
        intArrayOf(11, 11, 11, 11, 12, 12, 12, 12, 12, 12, 12, 12),
        intArrayOf(12, 12, 12, 12, 12, 12, 12, 12, 12, 12, 12, 12),
    )

    private val OWAS_MATRIX = mapOf(
        "1-1" to "111111111222222111111",
        "1-2" to "111111111222222111111",
        "1-3" to "111111111223223111112",
        "2-1" to "223223223333333222233",
        "2-2" to "223223233344344334234",
        "2-3" to "334223333344444444234",
        "3-1" to "111111112333444111111",
        "3-2" to "223111112444444333111",
        "3-3" to "223112233444444444111",
        "4-1" to "233223223444444444234",
        "4-2" to "334234334444444444234",
        "4-3" to "444234334444444444234",
    )

    val EPR_POSTURES = listOf(
        EprPostureDef("sentado_normal", "Sentado: espalda erguida y apoyada", listOf(1, 1, 1, 2, 3)),
        EprPostureDef("sentado_inclinado", "Sentado: tronco inclinado hacia delante", listOf(1, 2, 2, 3, 4)),
        EprPostureDef("sentado_brazos_alto", "Sentado: brazos por encima de los hombros", listOf(1, 2, 3, 4, 4)),
        EprPostureDef("pie_normal", "De pie: erguido con brazos junto al cuerpo", listOf(1, 1, 2, 3, 3)),
        EprPostureDef("pie_brazos_ext", "De pie: brazos extendidos frontalmente", listOf(1, 2, 3, 4, 4)),
        EprPostureDef("pie_brazos_alto", "De pie: brazos por encima del nivel de hombros", listOf(2, 3, 4, 4, 4)),
        EprPostureDef("pie_inclinado", "De pie: tronco inclinado (>30°)", listOf(1, 2, 3, 4, 4)),
        EprPostureDef("pie_muy_inclinado", "De pie: tronco muy inclinado / doblado", listOf(2, 3, 4, 4, 4)),
        EprPostureDef("arrodillado_cuclillas", "Arrodillado o en cuclillas mantenidas", listOf(2, 3, 4, 4, 4)),
        EprPostureDef("tumbado_forzado", "Tumbado con brazos elevados / bajo máquina", listOf(2, 3, 4, 4, 4)),
    )

    val EPR_DURATIONS = listOf("< 30 min", "30 a 60 min", "1 a 2 horas", "2 a 4 horas", "> 4 horas")

    fun recommendMethod(environment: String, bodyFocus: String, regime: String): MethodRecommendation {
        if (environment == "cribado_rapido") {
            return MethodRecommendation(
                primary = "EPR",
                secondary = "RULA / OWAS",
                title = "EPR (Evaluación Postural Rápida)",
                reason = "Ideal como valoración inicial rápida de posturas estáticas mantenidas antes de decidir si profundizar con RULA, REBA u OWAS.",
            )
        }
        if (environment == "dinamico_inestable" || regime == "brusco_impredecible") {
            return MethodRecommendation(
                primary = "REBA",
                secondary = "NIOSH",
                title = "REBA (Rapid Entire Body Assessment)",
                reason = "Existen posturas impredecibles, cambios bruscos o agarres deficientes (habitual en obra, montaje y manipulación).",
            )
        }
        if (environment == "multita_variado" || regime == "muestreo_turno") {
            return MethodRecommendation(
                primary = "OWAS",
                secondary = "REBA",
                title = "OWAS (Muestreo de Cuerpo Entero por Códigos de 4 Dígitos)",
                reason = "El turno combina múltiples tareas variadas en construcción o mantenimiento: el muestreo OWAS ofrece la visión global del ciclo.",
            )
        }
        if (bodyFocus == "mms_cuello") {
            return MethodRecommendation(
                primary = "RULA",
                secondary = "EPR",
                title = "RULA (Rapid Upper Limb Assessment)",
                reason = "La carga recae principalmente en extremidades superiores, cuello y tronco en tareas repetitivas o con herramientas.",
            )
        }
        return MethodRecommendation(
            primary = "REBA",
            secondary = "OWAS",
            title = "REBA / OWAS",
            reason = "Exposición de cuerpo entero con carga y demanda articular combinada.",
        )
    }

    fun calcNIOSH(
        weight: Double,
        h: Double,
        v: Double,
        d: Double,
        a: Double,
        freq: Double,
        duration: String,
        coupling: String,
        team: String,
        lc: Double = 23.0,
    ): NioshResult {
        require(weight in 0.5..200.0) { "El peso debe estar entre 0,5 y 200 kg." }
        require(h in 25.0..80.0) { "La distancia horizontal H debe estar entre 25 y 80 cm." }
        require(v in 0.0..175.0) { "La altura vertical V debe estar entre 0 y 175 cm." }
        require(d in 25.0..175.0) { "El desplazamiento D debe estar entre 25 y 175 cm." }
        require(a in 0.0..135.0) { "La asimetría A debe estar entre 0 y 135°." }
        require(freq in 0.1..15.0) { "La frecuencia debe estar entre 0,1 y 15 lev/min." }
        require(duration in setOf("<=1h", "1-2h", "2-8h")) { "Duración NIOSH no válida." }
        require(coupling in setOf("bueno", "regular", "malo")) { "Agarre NIOSH no válido." }

        val hm = if (h > 63.0) 0.0 else min(1.0, 25.0 / h)
        val vm = if (v > 175.0) 0.0 else max(0.0, 1.0 - 0.003 * abs(v - 75.0))
        val dm = if (d > 175.0) 0.0 else min(1.0, 0.82 + 4.5 / max(25.0, d))
        val am = if (a > 135.0) 0.0 else max(0.0, 1.0 - 0.0032 * a)

        val isVLow = v < 75.0
        var fm = 0.0
        for (row in NIOSH_FM_ROWS) {
            if (freq <= row.maxF) {
                val pair = when (duration) {
                    "<=1h" -> row.s
                    "1-2h" -> row.m
                    else -> row.l
                }
                fm = if (isVLow) pair.first else pair.second
                break
            }
        }

        val cm = when (coupling) {
            "bueno" -> 1.0
            "regular" -> if (v < 75.0) 0.95 else 1.0
            else -> 0.90
        }
        val teamFactor = if (team == "2_personas") 2.0 * 0.85 else 1.0

        val rwl = round2(lc * hm * vm * dm * am * fm * cm * teamFactor)
        val li = if (rwl > 0.05) round2(weight / rwl) else 9.99

        val mults = listOf(
            NioshMultiplier("HM", "Distancia Horizontal (HM)", round2(hm), "H = ${h.toInt()} cm (óptimo ≤ 25 cm)"),
            NioshMultiplier("VM", "Altura Vertical Origen (VM)", round2(vm), "V = ${v.toInt()} cm (óptimo = 75 cm)"),
            NioshMultiplier("DM", "Desplazamiento Vertical (DM)", round2(dm), "D = ${d.toInt()} cm (óptimo ≤ 25 cm)"),
            NioshMultiplier("AM", "Asimetría / Torsión (AM)", round2(am), "A = ${a.toInt()}° (óptimo = 0°)"),
            NioshMultiplier("FM", "Frecuencia y Duración (FM)", round2(fm), "$freq lev/min ($duration)"),
            NioshMultiplier("CM", "Calidad de Agarre (CM)", round2(cm), "Agarre $coupling"),
        )
        val worst = mults.minBy { it.value }

        val cbt: Int
        val semaphore: SemaphoreLevel
        val interpretation: String
        when {
            li > 2.5 -> {
                cbt = min(100, jsRound(75.0 + (li - 2.5) * 14.0))
                semaphore = SemaphoreLevel.MORADO
                interpretation = "Riesgo biomecánico CRÍTICO / intolerable. Exige mecanización o rediseño inmediato en origen."
            }
            li > 1.6 -> {
                cbt = jsRound(50.0 + ((li - 1.6) / 0.9) * 24.0)
                semaphore = SemaphoreLevel.ROJO
                interpretation = "Riesgo ALTO de lesión dorsolumbar. Intervención técnica prioritaria sobre los multiplicadores críticos."
            }
            li > 1.0 -> {
                cbt = jsRound(25.0 + ((li - 1.0) / 0.6) * 24.0)
                semaphore = SemaphoreLevel.NARANJA
                interpretation = "Riesgo MODERADO. Puede afectar a trabajadores sensibles; programar ajustes organizativos o de cota."
            }
            else -> {
                cbt = jsRound(min(24.0, li * 22.0))
                semaphore = SemaphoreLevel.VERDE
                interpretation = "Riesgo aceptable para la mayoría de la población trabajadora sana."
            }
        }

        return NioshResult(
            rwl = rwl,
            li = li,
            multipliers = mults,
            worst = worst,
            cbt = cbt,
            semaphore = semaphore,
            interpretation = interpretation,
            summary = "RWL = $rwl kg | LI = $li (${semaphore.label}) — Factor más penalizador: ${worst.key} (${worst.value})",
        )
    }

    fun calcRULA(
        upperArm: Int,
        lowerArm: Int,
        wrist: Int,
        wristTwist: Int,
        neck: Int,
        trunk: Int,
        legs: Int,
        muscle: Int,
        force: Int,
    ): RulaResult {
        val ua = upperArm.coerceIn(1, 6)
        val la = lowerArm.coerceIn(1, 3)
        val wr = wrist.coerceIn(1, 4)
        val wt = wristTwist.coerceIn(1, 2)
        val nk = neck.coerceIn(1, 6)
        val tr = trunk.coerceIn(1, 6)
        val lg = legs.coerceIn(1, 2)
        val mus = muscle.coerceIn(0, 1)
        val frc = force.coerceIn(0, 3)

        val rowA = (ua - 1) * 3 + (la - 1)
        val postureA = RULA_TABLE_A[rowA][wr - 1][wt - 1]
        val scoreC = postureA + mus + frc

        val postureB = RULA_TABLE_B[nk - 1][tr - 1][lg - 1]
        val scoreD = postureB + mus + frc

        val finalScore = RULA_TABLE_C[scoreC.coerceIn(1, 8) - 1][scoreD.coerceIn(1, 7) - 1]

        val actionLevel: Int
        val cbt: Int
        val actionText: String
        when {
            finalScore <= 2 -> {
                actionLevel = 1
                cbt = finalScore * 10
                actionText = "Nivel 1 (1–2): Postura aceptable si no se mantiene o repite largos periodos."
            }
            finalScore <= 4 -> {
                actionLevel = 2
                cbt = if (finalScore == 3) 34 else 46
                actionText = "Nivel 2 (3–4): Requiere estudio complementario y posibles modificaciones."
            }
            finalScore <= 6 -> {
                actionLevel = 3
                cbt = if (finalScore == 5) 62 else 73
                actionText = "Nivel 3 (5–6): Se requiere rediseño e intervención ergonómica a corto plazo."
            }
            else -> {
                actionLevel = 4
                cbt = 88
                actionText = "Nivel 4 (7): Riesgo crítico en miembro superior/cervical. Investigar y corregir de inmediato."
            }
        }
        val semaphore = SemaphoreLevel.fromScore(cbt.toDouble())
        return RulaResult(
            postureA = postureA,
            postureB = postureB,
            scoreC = scoreC,
            scoreD = scoreD,
            finalScore = finalScore,
            actionLevel = actionLevel,
            actionText = actionText,
            cbt = cbt,
            semaphore = semaphore,
            summary = "RULA = $finalScore / 7 (Grupo A=$scoreC, Grupo B=$scoreD) — Nivel de actuación $actionLevel (${semaphore.label})",
        )
    }

    fun calcREBA(
        trunk: Int,
        neck: Int,
        legs: Int,
        upperArm: Int,
        lowerArm: Int,
        wrist: Int,
        load: Int,
        coupling: Int,
        activity: Int,
    ): RebaResult {
        val tr = trunk.coerceIn(1, 5)
        val nk = neck.coerceIn(1, 3)
        val lg = legs.coerceIn(1, 4)
        val ua = upperArm.coerceIn(1, 6)
        val la = lowerArm.coerceIn(1, 2)
        val wr = wrist.coerceIn(1, 3)
        val ld = load.coerceIn(0, 3)
        val cp = coupling.coerceIn(0, 3)
        val act = activity.coerceIn(0, 3)

        val scoreA = min(12, REBA_TABLE_A[tr - 1][nk - 1][lg - 1] + ld)
        val scoreB = min(12, REBA_TABLE_B[ua - 1][la - 1][wr - 1] + cp)
        val scoreC = REBA_TABLE_C[scoreA - 1][scoreB - 1]
        val finalScore = scoreC + act

        val riskLabel: String
        val cbt: Int
        when {
            finalScore == 1 -> {
                riskLabel = "Nivel 0 (1): Riesgo inapreciable — No requiere acción."
                cbt = 10
            }
            finalScore <= 3 -> {
                riskLabel = "Nivel 1 (2–3): Riesgo bajo — Puede ser necesaria alguna corrección."
                cbt = 32
            }
            finalScore <= 7 -> {
                riskLabel = "Nivel 2 (4–7): Riesgo medio/alto — Es necesaria la intervención preventiva."
                cbt = jsRound(50.0 + ((finalScore - 4) / 3.0) * 22.0)
            }
            finalScore <= 10 -> {
                riskLabel = "Nivel 3 (8–10): Riesgo muy alto — Se requiere actuación pronta."
                cbt = jsRound(76.0 + ((finalScore - 8) / 2.0) * 12.0)
            }
            else -> {
                riskLabel = "Nivel 4 (11–15): Riesgo crítico — Actuación inmediata obligatoria."
                cbt = 95
            }
        }
        val semaphore = SemaphoreLevel.fromScore(cbt.toDouble())
        return RebaResult(
            scoreA = scoreA,
            scoreB = scoreB,
            scoreC = scoreC,
            finalScore = finalScore,
            riskLabel = riskLabel,
            cbt = cbt,
            semaphore = semaphore,
            summary = "REBA = $finalScore / 15 (A=$scoreA, B=$scoreB, Act=+$act) — ${semaphore.label}",
        )
    }

    private fun owasCategory(back: Int, arms: Int, legs: Int, load: Int): Int {
        val b = back.coerceIn(1, 4)
        val a = arms.coerceIn(1, 3)
        val l = legs.coerceIn(1, 7)
        val w = load.coerceIn(1, 3)
        val row = OWAS_MATRIX["$b-$a"] ?: error("Matriz OWAS inválida")
        val idx = (l - 1) * 3 + (w - 1)
        return row[idx].digitToInt()
    }

    fun calcOWAS(
        back: Int,
        arms: Int,
        legs: Int,
        load: Int,
        extraSamples: List<OwasSample> = emptyList(),
    ): OwasResult {
        val b = back.coerceIn(1, 4)
        val a = arms.coerceIn(1, 3)
        val l = legs.coerceIn(1, 7)
        val w = load.coerceIn(1, 3)
        val code = "$b$a$l$w"
        val cat = owasCategory(b, a, l, w)
        val samples = if (extraSamples.isNotEmpty()) {
            extraSamples
        } else {
            listOf(OwasSample(b, a, l, w, "Postura actual"))
        }
        val enriched = samples.map { s ->
            OwasSampleResult(s, owasCategory(s.back, s.arms, s.legs, s.load))
        }
        val maxCat = max(cat, enriched.maxOf { it.category })
        val highRiskPct = jsRound((enriched.count { it.category >= 3 }.toDouble() / enriched.size) * 100.0)
        val meanCat = enriched.sumOf { it.category }.toDouble() / enriched.size
        val owasIndex = jsRound(meanCat * 100.0)
        val effectiveCat = if (enriched.size > 1) maxCat else cat
        val cbt = when (effectiveCat) {
            1 -> 14
            2 -> 40
            3 -> 68
            else -> 92
        }
        val actionText = when (effectiveCat) {
            1 -> "Categoría 1: Postura normal y natural sin efectos dañinos — No requiere acción."
            2 -> "Categoría 2: Postura con posibilidad de causar daño — Se requieren acciones correctivas en un futuro cercano."
            3 -> "Categoría 3: Postura con efectos claramente dañinos — Se requieren acciones correctivas tan pronto como sea posible."
            else -> "Categoría 4: Carga postural extrema — Se requieren acciones correctivas INMEDIATAS."
        }
        val semaphore = SemaphoreLevel.fromScore(cbt.toDouble())
        return OwasResult(
            code = code,
            category = cat,
            maxCategory = effectiveCat,
            owasIndex = owasIndex,
            highRiskPct = highRiskPct,
            samplesCount = enriched.size,
            samples = enriched,
            actionText = actionText,
            cbt = cbt,
            semaphore = semaphore,
            summary = "OWAS Código [$code] → Categoría $effectiveCat/4 (${enriched.size} obs., $highRiskPct% en Cat. 3–4, Índice=$owasIndex) — ${semaphore.label}",
        )
    }

    fun calcEPR(
        postureKey: String,
        durationIdx: Int,
        microPauses: Boolean,
    ): EprResult {
        val def = EPR_POSTURES.firstOrNull { it.key == postureKey } ?: EPR_POSTURES[6]
        val dIdx = durationIdx.coerceIn(0, 4)
        var level = def.scores[dIdx]
        if (microPauses && level > 1 && dIdx <= 3) {
            level = max(1, level - 1)
        }
        val cbt: Int
        val text: String
        when (level) {
            1 -> {
                cbt = 15
                text = "Nivel 1 (Carga estática débil): Postura admisible; no requiere método específico salvo quejas."
            }
            2 -> {
                cbt = 36
                text = "Nivel 2 (Carga estática moderada): Recomendable introducir micro-pausas o alternancia postural."
            }
            3 -> {
                cbt = 64
                text = "Nivel 3 (Carga estática fuerte): Cribado POSITIVO — Aplicar RULA / REBA / OWAS para rediseñar el puesto."
            }
            else -> {
                cbt = 85
                text = "Nivel 4 (Carga estática extrema/nociva): Urgencia alta — Aplicar evaluación específica e intervenir de inmediato."
            }
        }
        val semaphore = SemaphoreLevel.fromScore(cbt.toDouble())
        val durLabel = EPR_DURATIONS[dIdx]
        return EprResult(
            postureLabel = def.label,
            durationLabel = durLabel,
            level = level,
            actionText = text,
            cbt = cbt,
            semaphore = semaphore,
            summary = "EPR Cribado Estático = Nivel $level/4 (${def.label}, $durLabel) — ${semaphore.label}",
        )
    }
}
