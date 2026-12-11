package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.CohortUi
import com.example.domain.EprResult
import com.example.domain.ErgonomicsEngine
import com.example.domain.NioshResult
import com.example.domain.OwasResult
import com.example.domain.OwasSample
import com.example.domain.RebaResult
import com.example.domain.RulaResult
import com.example.domain.TechMethod
import com.example.ui.TechPreviewState
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.PrismaCard
import com.example.ui.components.SelectorDropdown
import com.example.ui.components.SemaphoreBadge
import com.example.ui.theme.SafetyAmber
import com.example.ui.theme.SafetyAmberInk
import com.example.ui.theme.SafetyAmberSoft
import com.example.ui.theme.SemRed
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SlateLine
import com.example.ui.theme.SlateSurfaceSubtle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TechnicalScreen(
    cohort: CohortUi?,
    selectedMethod: TechMethod,
    preview: TechPreviewState?,
    onSelectMethod: (TechMethod) -> Unit,
    onCalculateReba: (Int, String, Int, Int, Int, Int, Int, Int, Int, Int, Int) -> Unit,
    onCalculateOwas: (Int, String, Int, Int, Int, Int, List<OwasSample>) -> Unit,
    onCalculateNiosh: (Int, String, Double, Double, Double, Double, Double, Double, String, String, String) -> Unit,
    onCalculateRula: (Int, String, Int, Int, Int, Int, Int, Int, Int, Int, Int) -> Unit,
    onCalculateEpr: (Int, String, String, Int, Boolean) -> Unit,
    onSavePreview: () -> Unit,
    onRelinkEval: (Int, Int) -> Unit,
    onDeleteEval: (Int) -> Unit,
) {
    if (cohort == null) {
        PrismaCard { Text("Selecciona un colectivo primero.") }
        return
    }

    var selectedTaskId by remember(cohort.entity.id, cohort.tasks) {
        mutableStateOf(cohort.tasks.firstOrNull()?.entity?.id)
    }
    var showAssistantDialog by remember { mutableStateOf(false) }
    var pendingDeleteEvalId by remember { mutableStateOf<Int?>(null) }

    // REBA state
    var rebaTrunk by remember { mutableIntStateOf(2) }
    var rebaNeck by remember { mutableIntStateOf(1) }
    var rebaLegs by remember { mutableIntStateOf(1) }
    var rebaUpperArm by remember { mutableIntStateOf(2) }
    var rebaLowerArm by remember { mutableIntStateOf(1) }
    var rebaWrist by remember { mutableIntStateOf(1) }
    var rebaLoad by remember { mutableIntStateOf(0) }
    var rebaCoupling by remember { mutableIntStateOf(0) }
    var rebaActivity by remember { mutableIntStateOf(0) }

    // OWAS state
    var owasBack by remember { mutableIntStateOf(2) }
    var owasArms by remember { mutableIntStateOf(1) }
    var owasLegs by remember { mutableIntStateOf(4) }
    var owasLoad by remember { mutableIntStateOf(2) }

    // NIOSH state
    var nWeight by remember { mutableStateOf("15") }
    var nH by remember { mutableStateOf("35") }
    var nV by remember { mutableStateOf("75") }
    var nD by remember { mutableStateOf("30") }
    var nA by remember { mutableStateOf("0") }
    var nFreq by remember { mutableStateOf("1") }
    var nDuration by remember { mutableStateOf("2-8h") }
    var nCoupling by remember { mutableStateOf("regular") }
    var nTeam by remember { mutableStateOf("1_persona") }

    // RULA state
    var rulaUpperArm by remember { mutableIntStateOf(2) }
    var rulaLowerArm by remember { mutableIntStateOf(2) }
    var rulaWrist by remember { mutableIntStateOf(2) }
    var rulaWristTwist by remember { mutableIntStateOf(1) }
    var rulaNeck by remember { mutableIntStateOf(2) }
    var rulaTrunk by remember { mutableIntStateOf(2) }
    var rulaLegs by remember { mutableIntStateOf(1) }
    var rulaMuscle by remember { mutableIntStateOf(0) }
    var rulaForce by remember { mutableIntStateOf(0) }

    // EPR state
    var eprPosture by remember { mutableStateOf("pie_inclinado") }
    var eprDurationIdx by remember { mutableIntStateOf(3) }
    var eprMicroPauses by remember { mutableStateOf(false) }

    val selectedTask = cohort.tasks.firstOrNull { it.entity.id == selectedTaskId }?.entity

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        PrismaCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Selecciona el método", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "REBA y OWAS para cuerpo entero; NIOSH para cargas; RULA para miembro superior; EPR como cribado rápido.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(
                    onClick = { showAssistantDialog = true },
                    modifier = Modifier.testTag("method_assistant_button"),
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.padding(horizontal = 2.dp))
                    Text("Asistente")
                }
            }
            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TechMethod.entries.forEach { method ->
                    val active = method == selectedMethod
                    FilterChip(
                        selected = active,
                        onClick = { onSelectMethod(method) },
                        modifier = Modifier.testTag("method_chip_${method.name}"),
                        label = {
                            Text(
                                method.displayName,
                                fontWeight = FontWeight.Bold,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SafetyAmberSoft,
                            selectedLabelColor = SafetyAmberInk,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = active,
                            selectedBorderColor = SafetyAmber,
                        ),
                    )
                }
            }
        }

        PrismaCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Evaluación ${selectedMethod.displayName}", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${cohort.entity.name} · ${selectedMethod.subtitle}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (preview != null) {
                    SemaphoreBadge(preview.result.semaphore)
                }
            }
            Spacer(Modifier.height(12.dp))

            if (cohort.tasks.isEmpty()) {
                Text(
                    "Registra primero una tarea en Colectivos y tareas para vincular la evaluación técnica.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SemRed,
                )
            } else {
                SelectorDropdown(
                    label = "Tarea evaluada",
                    selectedText = selectedTask?.name ?: "Selecciona una tarea",
                    options = cohort.tasks.map { it.entity.id to it.entity.name },
                    onSelected = { selectedTaskId = it },
                    testTag = "tech_task_dropdown",
                )
                Spacer(Modifier.height(12.dp))

                when (selectedMethod) {
                    TechMethod.REBA -> {
                        val trunkOpts = listOf(1 to "1 — Neutro", 2 to "2 — Flexión 0–20°", 3 to "3 — Flexión 20–60°", 4 to "4 — Flexión >60°", 5 to "5 — Con torsión")
                        val neckOpts = listOf(1 to "1 — 0–20°", 2 to "2 — >20° o extensión", 3 to "3 — Con giro o inclinación")
                        val legsOpts = listOf(1 to "1 — Apoyo bilateral", 2 to "2 — Unilateral / 30–60°", 3 to "3 — Flexión >60°", 4 to "4 — Cuclillas o inestable")
                        val uaOpts = listOf(1 to "1 — 0–20°", 2 to "2 — 20–45°", 3 to "3 — 45–90°", 4 to "4 — >90°", 5 to "5 — Con abducción", 6 to "6 — Hombro elevado")
                        val laOpts = listOf(1 to "1 — 60–100°", 2 to "2 — Fuera de rango")
                        val wristOpts = listOf(1 to "1 — 0–15°", 2 to "2 — >15°", 3 to "3 — Con desviación")
                        val loadOpts = listOf(0 to "0 — <5 kg", 1 to "1 — 5–10 kg", 2 to "2 — >10 kg", 3 to "3 — Brusca o repetida")
                        val coupOpts = listOf(0 to "0 — Bueno", 1 to "1 — Regular", 2 to "2 — Malo", 3 to "3 — Inaceptable")
                        val actOpts = listOf(0 to "0 — Sin adición", 1 to "1 — Estática >1 min", 2 to "2 — Repetitiva", 3 to "3 — Cambio brusco")

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SelectorDropdown("Tronco", trunkOpts.first { it.first == rebaTrunk }.second, trunkOpts, { rebaTrunk = it })
                            SelectorDropdown("Cuello", neckOpts.first { it.first == rebaNeck }.second, neckOpts, { rebaNeck = it })
                            SelectorDropdown("Piernas", legsOpts.first { it.first == rebaLegs }.second, legsOpts, { rebaLegs = it })
                            SelectorDropdown("Brazo", uaOpts.first { it.first == rebaUpperArm }.second, uaOpts, { rebaUpperArm = it })
                            SelectorDropdown("Antebrazo", laOpts.first { it.first == rebaLowerArm }.second, laOpts, { rebaLowerArm = it })
                            SelectorDropdown("Muñeca", wristOpts.first { it.first == rebaWrist }.second, wristOpts, { rebaWrist = it })
                            SelectorDropdown("Carga / fuerza", loadOpts.first { it.first == rebaLoad }.second, loadOpts, { rebaLoad = it })
                            SelectorDropdown("Calidad del agarre", coupOpts.first { it.first == rebaCoupling }.second, coupOpts, { rebaCoupling = it })
                            SelectorDropdown("Actividad", actOpts.first { it.first == rebaActivity }.second, actOpts, { rebaActivity = it })
                        }
                    }

                    TechMethod.OWAS -> {
                        val backOpts = listOf(1 to "1 — Recta", 2 to "2 — 10–20°", 3 to "3 — >20°", 4 to "4 — Con torsión")
                        val armsOpts = listOf(1 to "1 — Junto al cuerpo", 2 to "2 — Elevados", 3 to "3 — Sobre hombros")
                        val legsOpts = listOf(1 to "1 — Apoyo bilateral", 2 to "2 — Peso uniforme", 3 to "3 — Apoyo unilateral", 4 to "4 — Rodilla 30–60°", 5 to "5 — Rodilla >60°", 6 to "6 — Arrodillado", 7 to "7 — Sentado")
                        val loadOpts = listOf(1 to "1 — <10 kg", 2 to "2 — 10–20 kg", 3 to "3 — >20 kg")
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SelectorDropdown("Espalda", backOpts.first { it.first == owasBack }.second, backOpts, { owasBack = it })
                            SelectorDropdown("Brazos", armsOpts.first { it.first == owasArms }.second, armsOpts, { owasArms = it })
                            SelectorDropdown("Piernas", legsOpts.first { it.first == owasLegs }.second, legsOpts, { owasLegs = it })
                            SelectorDropdown("Carga", loadOpts.first { it.first == owasLoad }.second, loadOpts, { owasLoad = it })
                        }
                    }

                    TechMethod.NIOSH -> {
                        val durOpts = listOf("<=1h" to "≤1 hora", "1-2h" to "1–2 horas", "2-8h" to "2–8 horas")
                        val coupOpts = listOf("bueno" to "Bueno", "regular" to "Regular", "malo" to "Malo")
                        val teamOpts = listOf("1_persona" to "Individual", "2_personas" to "Dos personas")
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = nWeight,
                                    onValueChange = { nWeight = it },
                                    label = { Text("Peso (kg)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = nH,
                                    onValueChange = { nH = it },
                                    label = { Text("Dist. H (cm)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = nV,
                                    onValueChange = { nV = it },
                                    label = { Text("Altura V (cm)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = nD,
                                    onValueChange = { nD = it },
                                    label = { Text("Despl. D (cm)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = nA,
                                    onValueChange = { nA = it },
                                    label = { Text("Asimetría A (°)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = nFreq,
                                    onValueChange = { nFreq = it },
                                    label = { Text("Frec. (lev/min)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            SelectorDropdown("Duración", durOpts.first { it.first == nDuration }.second, durOpts, { nDuration = it })
                            SelectorDropdown("Agarre", coupOpts.first { it.first == nCoupling }.second, coupOpts, { nCoupling = it })
                            SelectorDropdown("Manipulación", teamOpts.first { it.first == nTeam }.second, teamOpts, { nTeam = it })
                        }
                    }

                    TechMethod.RULA -> {
                        val uaOpts = listOf(1 to "1 — Neutro", 2 to "2 — 20–45°", 3 to "3 — 45–90°", 4 to "4 — >90°", 5 to "5 — Con abducción", 6 to "6 — Hombro elevado")
                        val laOpts = listOf(1 to "1 — 60–100°", 2 to "2 — Fuera de rango", 3 to "3 — Cruza línea media")
                        val wrOpts = listOf(1 to "1 — Neutra", 2 to "2 — 0–15°", 3 to "3 — >15°", 4 to "4 — Con desviación")
                        val wtOpts = listOf(1 to "1 — Rango medio", 2 to "2 — Giro extremo")
                        val nkOpts = listOf(1 to "1 — 0–10°", 2 to "2 — 10–20°", 3 to "3 — >20°", 4 to "4 — Extensión", 5 to "5 — Con giro", 6 to "6 — Inclinación lateral")
                        val trOpts = listOf(1 to "1 — Apoyado", 2 to "2 — 0–20°", 3 to "3 — 20–60°", 4 to "4 — >60°", 5 to "5 — Con giro", 6 to "6 — Inclinación lateral")
                        val lgOpts = listOf(1 to "1 — Apoyo estable", 2 to "2 — Apoyo inestable")
                        val musOpts = listOf(0 to "0 — No", 1 to "1 — Sí")
                        val frcOpts = listOf(0 to "0 — <2 kg", 1 to "1 — 2–10 kg", 2 to "2 — 10–100 kg", 3 to "3 — Brusca o repetida")

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SelectorDropdown("Brazo / hombro", uaOpts.first { it.first == rulaUpperArm }.second, uaOpts, { rulaUpperArm = it })
                            SelectorDropdown("Antebrazo", laOpts.first { it.first == rulaLowerArm }.second, laOpts, { rulaLowerArm = it })
                            SelectorDropdown("Muñeca", wrOpts.first { it.first == rulaWrist }.second, wrOpts, { rulaWrist = it })
                            SelectorDropdown("Pronosupinación", wtOpts.first { it.first == rulaWristTwist }.second, wtOpts, { rulaWristTwist = it })
                            SelectorDropdown("Cuello", nkOpts.first { it.first == rulaNeck }.second, nkOpts, { rulaNeck = it })
                            SelectorDropdown("Tronco", trOpts.first { it.first == rulaTrunk }.second, trOpts, { rulaTrunk = it })
                            SelectorDropdown("Piernas", lgOpts.first { it.first == rulaLegs }.second, lgOpts, { rulaLegs = it })
                            SelectorDropdown("Uso muscular", musOpts.first { it.first == rulaMuscle }.second, musOpts, { rulaMuscle = it })
                            SelectorDropdown("Fuerza / carga", frcOpts.first { it.first == rulaForce }.second, frcOpts, { rulaForce = it })
                        }
                    }

                    TechMethod.EPR -> {
                        val postureOpts = ErgonomicsEngine.EPR_POSTURES.map { it.key to it.label }
                        val durOpts = ErgonomicsEngine.EPR_DURATIONS.mapIndexed { idx, s -> idx to s }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SelectorDropdown("Postura", postureOpts.first { it.first == eprPosture }.second, postureOpts, { eprPosture = it })
                            SelectorDropdown("Duración mantenida", durOpts[eprDurationIdx].second, durOpts, { eprDurationIdx = it })
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = eprMicroPauses, onCheckedChange = { eprMicroPauses = it })
                                Text("Existen micro-pausas reales", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            val t = selectedTask ?: return@Button
                            when (selectedMethod) {
                                TechMethod.REBA -> onCalculateReba(t.id, t.name, rebaTrunk, rebaNeck, rebaLegs, rebaUpperArm, rebaLowerArm, rebaWrist, rebaLoad, rebaCoupling, rebaActivity)
                                TechMethod.OWAS -> onCalculateOwas(t.id, t.name, owasBack, owasArms, owasLegs, owasLoad, emptyList())
                                TechMethod.NIOSH -> onCalculateNiosh(
                                    t.id, t.name,
                                    nWeight.toDoubleOrNull() ?: 15.0,
                                    nH.toDoubleOrNull() ?: 35.0,
                                    nV.toDoubleOrNull() ?: 75.0,
                                    nD.toDoubleOrNull() ?: 30.0,
                                    nA.toDoubleOrNull() ?: 0.0,
                                    nFreq.toDoubleOrNull() ?: 1.0,
                                    nDuration, nCoupling, nTeam,
                                )
                                TechMethod.RULA -> onCalculateRula(t.id, t.name, rulaUpperArm, rulaLowerArm, rulaWrist, rulaWristTwist, rulaNeck, rulaTrunk, rulaLegs, rulaMuscle, rulaForce)
                                TechMethod.EPR -> onCalculateEpr(t.id, t.name, eprPosture, eprDurationIdx, eprMicroPauses)
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("calculate_tech_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = SlateInk, contentColor = Color.White),
                    ) {
                        Text("Calcular resultado", fontWeight = FontWeight.Bold)
                    }
                    if (preview != null) {
                        Button(
                            onClick = onSavePreview,
                            modifier = Modifier.weight(1f).testTag("save_tech_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = SafetyAmber, contentColor = Color(0xFF1C1917)),
                        ) {
                            Text("Guardar evaluación", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (preview != null) {
            Surface(
                color = SlateSurfaceSubtle,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SafetyAmber),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Resultado ${preview.result.method.displayName}", style = MaterialTheme.typography.titleLarge)
                        SemaphoreBadge(preview.result.semaphore)
                    }
                    Text(preview.result.summary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    when (val r = preview.result) {
                        is NioshResult -> Text(r.interpretation, style = MaterialTheme.typography.bodySmall)
                        is RulaResult -> Text(r.actionText, style = MaterialTheme.typography.bodySmall)
                        is RebaResult -> Text(r.riskLabel, style = MaterialTheme.typography.bodySmall)
                        is OwasResult -> Text(r.actionText, style = MaterialTheme.typography.bodySmall)
                        is EprResult -> Text(r.actionText, style = MaterialTheme.typography.bodySmall)
                    }
                    Text("CBT normalizada: ${preview.result.cbt} / 100", style = MaterialTheme.typography.labelLarge)
                    HorizontalDivider(color = SlateLine, modifier = Modifier.padding(vertical = 4.dp))
                    preview.result.details.forEach { (k, v) ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(k, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                            Text(v, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        PrismaCard {
            Text("Evaluaciones registradas", style = MaterialTheme.typography.titleLarge)
            Text(
                "Historial técnico del colectivo. Las evaluaciones sin tarea vinculada no influyen en el ICPE hasta vincularse.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            if (cohort.technicalEvals.isEmpty()) {
                Text("Sin evaluaciones registradas.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                cohort.technicalEvals.forEachIndexed { idx, ev ->
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${ev.method} · ${ev.taskName}", style = MaterialTheme.typography.titleMedium)
                                Text(ev.resultSummary, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    "${ev.evaluatedAt} · CBT ${ev.normalizedCbt}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SemaphoreBadge(com.example.domain.SemaphoreLevel.fromString(ev.semaphore))
                                IconButton(onClick = { pendingDeleteEvalId = ev.id }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Eliminar evaluación", tint = SemRed)
                                }
                            }
                        }
                        if (ev.taskId == null && cohort.tasks.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            SelectorDropdown(
                                label = "Vincular a una tarea:",
                                selectedText = "Selecciona una tarea",
                                options = cohort.tasks.map { it.entity.id to it.entity.name },
                                onSelected = { tid -> onRelinkEval(ev.id, tid) },
                            )
                        }
                    }
                    if (idx < cohort.technicalEvals.lastIndex) HorizontalDivider(color = SlateLine)
                }
            }
        }
    }

    if (showAssistantDialog) {
        MethodAssistantDialog(
            onSelectRecommended = { method ->
                onSelectMethod(method)
                showAssistantDialog = false
            },
            onDismiss = { showAssistantDialog = false },
        )
    }

    pendingDeleteEvalId?.let { evalId ->
        ConfirmActionDialog(
            title = "Eliminar evaluación técnica",
            message = "¿Confirmas eliminar esta evaluación técnica del historial?",
            onConfirm = {
                onDeleteEval(evalId)
                pendingDeleteEvalId = null
            },
            onDismiss = { pendingDeleteEvalId = null },
        )
    }
}

@Composable
private fun MethodAssistantDialog(
    onSelectRecommended: (TechMethod) -> Unit,
    onDismiss: () -> Unit,
) {
    var env by remember { mutableStateOf("dinamico_inestable") }
    var focus by remember { mutableStateOf("cuerpo_entero") }
    var regime by remember { mutableStateOf("estatico") }

    val rec = ErgonomicsEngine.recommendMethod(env, focus, regime)
    val envOpts = listOf(
        "cribado_rapido" to "Cribado inicial rápido",
        "dinamico_inestable" to "Entorno dinámico / inestable (obra)",
        "multita_variado" to "Múltiples tareas variadas en turno",
        "industrial_ciclo" to "Ciclo repetitivo / puesto fijo",
    )
    val focusOpts = listOf(
        "cuerpo_entero" to "Cuerpo entero / espalda / piernas",
        "mms_cuello" to "Miembro superior, muñeca y cuello",
    )
    val regimeOpts = listOf(
        "estatico" to "Posturas estáticas mantenidas",
        "brusco_impredecible" to "Cambios bruscos o agarres deficientes",
        "muestreo_turno" to "Muestreo por fases del turno",
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Asistente de selección de método") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SelectorDropdown("Entorno", envOpts.first { it.first == env }.second, envOpts, { env = it })
                SelectorDropdown("Zona principal", focusOpts.first { it.first == focus }.second, focusOpts, { focus = it })
                SelectorDropdown("Régimen", regimeOpts.first { it.first == regime }.second, regimeOpts, { regime = it })
                Surface(color = SafetyAmberSoft, shape = RoundedCornerShape(8.dp)) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Recomendado: ${rec.title}", style = MaterialTheme.typography.labelLarge, color = SafetyAmberInk)
                        Spacer(Modifier.height(4.dp))
                        Text(rec.reason, style = MaterialTheme.typography.bodySmall, color = SafetyAmberInk)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val m = TechMethod.entries.firstOrNull { it.name == rec.primary } ?: TechMethod.REBA
                onSelectRecommended(m)
            }) {
                Text("Usar ${rec.primary}", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        },
    )
}
