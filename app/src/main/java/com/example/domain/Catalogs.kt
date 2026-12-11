package com.example.domain

enum class SemaphoreLevel(val label: String) {
    VERDE("VERDE"),
    NARANJA("NARANJA"),
    ROJO("ROJO"),
    MORADO("MORADO");

    companion object {
        fun fromScore(score: Double): SemaphoreLevel = when {
            score >= 75.0 -> MORADO
            score >= 50.0 -> ROJO
            score >= 25.0 -> NARANJA
            else -> VERDE
        }

        fun fromString(value: String?): SemaphoreLevel =
            entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) } ?: VERDE
    }
}

data class RegionSpec(val key: String, val label: String)

data class ExposureSpec(val key: String, val label: String, val linkedRegions: List<String>)

object Catalogs {
    val REGIONS = listOf(
        RegionSpec("cervical", "Cervical / Cuello"),
        RegionSpec("hombros", "Hombros"),
        RegionSpec("dorsal", "Espalda Dorsal"),
        RegionSpec("lumbar", "Espalda Lumbar"),
        RegionSpec("codos", "Codos / Antebrazos"),
        RegionSpec("munecas", "Muñecas / Manos"),
        RegionSpec("caderas", "Caderas / Muslos"),
        RegionSpec("rodillas", "Rodillas"),
        RegionSpec("pies", "Tobillos / Pies"),
    )

    val EXPOSURES = listOf(
        ExposureSpec("E1", "Sedestación estática prolongada (conducción u oficina de obra)", listOf("cervical", "lumbar", "caderas")),
        ExposureSpec("E2", "Bipedestación estática, escaleras o cuclillas", listOf("lumbar", "rodillas", "pies")),
        ExposureSpec("E3", "Posturas forzadas o repetidas de cuello", listOf("cervical", "dorsal")),
        ExposureSpec("E4", "Flexión (>20°) o torsión de tronco sin apoyo", listOf("lumbar", "dorsal")),
        ExposureSpec("E5", "Brazos sobre nivel de hombros o alcances lejanos", listOf("hombros", "cervical", "dorsal")),
        ExposureSpec("E6", "Movimientos repetitivos de manos, agarre con fuerza o vibraciones", listOf("munecas", "codos")),
        ExposureSpec("E7", "Manipulación manual de cargas / empuje-arrastre (>3 kg)", listOf("lumbar", "hombros", "munecas")),
        ExposureSpec("E8", "Uso de pantallas y exigencias visuales en obra", listOf("cervical", "munecas", "dorsal")),
        ExposureSpec("E9", "Disconfort ambiental (luz, ruido, clima, vibraciones o polvo)", listOf("cervical", "lumbar", "munecas")),
        ExposureSpec("E10", "Ritmo elevado, presión de tiempos o falta de micro-pausas", listOf("cervical", "lumbar", "hombros", "munecas")),
    )

    val EXPOSURE_KEYS = EXPOSURES.map { it.key }.toSet()

    val STOP_LEVELS = listOf(
        "E — Eliminación",
        "S — Sustitución",
        "T - Ingeniería",
        "O — Organización",
        "P — Protección",
    )

    val ACTION_STATUSES = listOf("Propuesta", "Aprobada", "En curso", "Implantada", "Verificada")
    val VIABILITY_OPTIONS = listOf("Alta", "Media", "Baja")
    val PLAN_TIERS = listOf("PRO", "CORP", "OWNR")
    val TENURE_OPTIONS = listOf("< 6 meses", "6–24 meses", "2–5 años", "> 5 años")
    val SHIFT_OPTIONS = listOf("Mañana", "Tarde", "Noche", "Rotativo")

    val VECTOR_6M_OPTIONS = listOf(
        "M1. Diseño del puesto y espacio",
        "M2. Equipos, útiles y cargas",
        "M3. Método y secuencia operativa",
        "M4. Organización, turnos y pausas",
        "M5. Entorno físico y ambiental",
        "M6. Competencia, instrucción y hábitos",
    )
}
