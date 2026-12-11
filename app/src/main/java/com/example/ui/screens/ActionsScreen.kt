package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.ActionPlanEntity
import com.example.domain.Catalogs
import com.example.domain.CohortUi
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EyebrowText
import com.example.ui.components.PrismaCard
import com.example.ui.components.SelectorDropdown
import com.example.ui.theme.SafetyAmber
import com.example.ui.theme.SemGreen
import com.example.ui.theme.SemRed
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SlateLine
import java.time.LocalDate

@Composable
fun ActionsScreen(
    cohort: CohortUi?,
    onCreateAction: (Int, String, String, String, Int, String, String, String, String, Double, String, () -> Unit) -> Unit,
    onUpdateAction: (ActionPlanEntity, String, Double?, Int?, Boolean, String) -> Unit,
    onDeleteAction: (Int) -> Unit,
    onCreateRootCause: (Int, String, String, String, String, String, String, () -> Unit) -> Unit,
    onDeleteRootCause: (Int) -> Unit,
) {
    if (cohort == null) {
        PrismaCard { Text("Selecciona un colectivo primero.") }
        return
    }

    var showNewActionForm by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var causeRef by remember { mutableStateOf("") }
    var stopLevel by remember { mutableStateOf(Catalogs.STOP_LEVELS[2]) }
    var reduction by remember { mutableStateOf("60") }
    var viability by remember { mutableStateOf("Alta") }
    var cost by remember { mutableStateOf("") }
    var responsible by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf(LocalDate.now().plusDays(30).toString()) }
    var icpePre by remember(cohort.entity.id, cohort.analytics.icpeGlobal) {
        mutableStateOf(cohort.analytics.icpeGlobal.toString())
    }
    var notes by remember { mutableStateOf("") }

    var showNewCauseForm by remember { mutableStateOf(false) }
    var rcTask by remember { mutableStateOf("") }
    var rcFactor by remember { mutableStateOf("") }
    var rcVector by remember { mutableStateOf(Catalogs.VECTOR_6M_OPTIONS.first()) }
    var rcWhy by remember { mutableStateOf("") }
    var rcRoot by remember { mutableStateOf("") }
    var rcWorkshop by remember { mutableStateOf("") }

    var pendingDeleteActionId by remember { mutableStateOf<Int?>(null) }
    var pendingDeleteCauseId by remember { mutableStateOf<Int?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        PrismaCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Nueva medida de mejora", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Define una acción concreta, responsable y verificación.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(
                    onClick = { showNewActionForm = !showNewActionForm },
                    modifier = Modifier.testTag("toggle_new_action_button"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Text(if (showNewActionForm) "Ocultar" else "Nueva")
                }
            }

            AnimatedVisibility(visible = showNewActionForm) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 12.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Medida (ej. Mesa elevadora y sacos <= 15 kg)") },
                        modifier = Modifier.fillMaxWidth().testTag("action_title_input"),
                    )
                    OutlinedTextField(
                        value = causeRef,
                        onValueChange = { causeRef = it },
                        label = { Text("Causa / factor asociado") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    SelectorDropdown(
                        label = "Nivel de intervención (STOP)",
                        selectedText = stopLevel,
                        options = Catalogs.STOP_LEVELS.map { it to it },
                        onSelected = { stopLevel = it },
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = reduction,
                            onValueChange = { reduction = it },
                            label = { Text("Reducción est. (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                        SelectorDropdown(
                            label = "Viabilidad",
                            selectedText = viability,
                            options = Catalogs.VIABILITY_OPTIONS.map { it to it },
                            onSelected = { viability = it },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = cost,
                            onValueChange = { cost = it },
                            label = { Text("Coste estimado") },
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = icpePre,
                            onValueChange = { icpePre = it },
                            label = { Text("ICPE previo") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = responsible,
                            onValueChange = { responsible = it },
                            label = { Text("Responsable") },
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = dueDate,
                            onValueChange = { dueDate = it },
                            label = { Text("Fecha (YYYY-MM-DD)") },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notas") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                    )
                    Button(
                        onClick = {
                            onCreateAction(
                                cohort.entity.id,
                                title,
                                causeRef,
                                stopLevel,
                                reduction.toIntOrNull() ?: 60,
                                viability,
                                cost,
                                responsible,
                                dueDate,
                                icpePre.toDoubleOrNull() ?: cohort.analytics.icpeGlobal,
                                notes,
                            ) {
                                title = ""; causeRef = ""; cost = ""; responsible = ""; notes = ""
                                showNewActionForm = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("create_action_submit"),
                        colors = ButtonDefaults.buttonColors(containerColor = SafetyAmber, contentColor = Color(0xFF1C1917)),
                    ) {
                        Text("Crear medida", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (cohort.actionPlans.isEmpty()) {
            PrismaCard {
                Text("Sin medidas registradas en este colectivo.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            cohort.actionPlans.forEach { apUi ->
                val a = apUi.entity
                var st by remember(a.id, a.status) { mutableStateOf(a.status) }
                var postStr by remember(a.id, a.icpePost) { mutableStateOf(a.icpePost?.toString() ?: "") }
                var valStr by remember(a.id, a.workerValidationPct) { mutableStateOf(a.workerValidationPct?.toString() ?: "") }
                var noNew by remember(a.id, a.noNewRisks) { mutableStateOf(a.noNewRisks) }
                var notesEdit by remember(a.id, a.notes) { mutableStateOf(a.notes) }

                PrismaCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            EyebrowText("${a.status} · ${a.stopLevel}")
                            Spacer(Modifier.height(4.dp))
                            Text(a.measureTitle, style = MaterialTheme.typography.titleLarge)
                            Text(a.causeRef, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            text = apUi.deltaRrPct?.let { "−$it%" } ?: "Pend.",
                            style = MaterialTheme.typography.headlineSmall,
                            color = if (apUi.deltaRrPct != null) SemGreen else SlateInk,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Responsable", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(a.responsible, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Fecha objetivo", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(a.dueDate, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Coste", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(a.costEstimate, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        }
                    }
                    HorizontalDivider(color = SlateLine, modifier = Modifier.padding(vertical = 10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SelectorDropdown(
                            label = "Estado",
                            selectedText = st,
                            options = Catalogs.ACTION_STATUSES.map { it to it },
                            onSelected = { st = it },
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = postStr,
                                onValueChange = { postStr = it },
                                label = { Text("ICPE posterior") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = valStr,
                                onValueChange = { valStr = it },
                                label = { Text("Validación (%)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                            )
                        }
                        val riskOpts = listOf(true to "Sí, sin nuevos riesgos", false to "No / revisar")
                        SelectorDropdown(
                            label = "Sin nuevos riesgos",
                            selectedText = riskOpts.first { it.first == noNew }.second,
                            options = riskOpts,
                            onSelected = { noNew = it },
                        )
                        OutlinedTextField(
                            value = notesEdit,
                            onValueChange = { notesEdit = it },
                            label = { Text("Notas de verificación") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    onUpdateAction(
                                        a,
                                        st,
                                        postStr.toDoubleOrNull(),
                                        valStr.toIntOrNull(),
                                        noNew,
                                        notesEdit,
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(9.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SafetyAmber, contentColor = Color(0xFF1C1917)),
                            ) {
                                Text("Guardar seguimiento", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { pendingDeleteActionId = a.id },
                                shape = RoundedCornerShape(9.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = SemRed),
                            ) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Eliminar medida")
                            }
                        }
                    }
                }
            }
        }

        // Root causes analysis section (from SQLite root_causes table)
        PrismaCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Análisis de causas raíz (6M / 5 Porqués)", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Diagnóstico participativo previo a la definición de medidas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(onClick = { showNewCauseForm = !showNewCauseForm }) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Text(if (showNewCauseForm) "Cerrar" else "Añadir")
                }
            }
            AnimatedVisibility(visible = showNewCauseForm) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 12.dp)) {
                    OutlinedTextField(value = rcTask, onValueChange = { rcTask = it }, label = { Text("Tarea") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = rcFactor, onValueChange = { rcFactor = it }, label = { Text("Factor prioritario") }, modifier = Modifier.fillMaxWidth())
                    SelectorDropdown("Vector 6M", rcVector, Catalogs.VECTOR_6M_OPTIONS.map { it to it }, { rcVector = it })
                    OutlinedTextField(value = rcWhy, onValueChange = { rcWhy = it }, label = { Text("Cadena de porqués") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = rcRoot, onValueChange = { rcRoot = it }, label = { Text("Causa raíz identificada") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = rcWorkshop, onValueChange = { rcWorkshop = it }, label = { Text("Propuesta de taller") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            onCreateRootCause(cohort.entity.id, rcTask, rcFactor, rcVector, rcWhy, rcRoot, rcWorkshop) {
                                rcTask = ""; rcFactor = ""; rcWhy = ""; rcRoot = ""; rcWorkshop = ""
                                showNewCauseForm = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = SlateInk, contentColor = Color.White),
                    ) {
                        Text("Registrar causa raíz", fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            if (cohort.rootCauses.isEmpty()) {
                Text("Sin análisis de causas raíz registrados.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                cohort.rootCauses.forEachIndexed { idx, rc ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            EyebrowText("${rc.vector6m} · ${rc.taskName}")
                            Text(rc.rootCause, style = MaterialTheme.typography.titleMedium)
                            if (rc.whyChain.isNotBlank()) Text("Porqués: ${rc.whyChain}", style = MaterialTheme.typography.bodySmall)
                            if (rc.workshopProposal.isNotBlank()) {
                                Text("Propuesta: ${rc.workshopProposal}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = { pendingDeleteCauseId = rc.id }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Eliminar causa raíz", tint = SemRed)
                        }
                    }
                    if (idx < cohort.rootCauses.lastIndex) HorizontalDivider(color = SlateLine)
                }
            }
        }
    }

    pendingDeleteActionId?.let { id ->
        ConfirmActionDialog(
            title = "Eliminar medida",
            message = "¿Confirmas eliminar esta medida del plan de mejora?",
            onConfirm = { onDeleteAction(id); pendingDeleteActionId = null },
            onDismiss = { pendingDeleteActionId = null },
        )
    }

    pendingDeleteCauseId?.let { id ->
        ConfirmActionDialog(
            title = "Eliminar causa raíz",
            message = "¿Confirmas eliminar este análisis de causa raíz?",
            onConfirm = { onDeleteRootCause(id); pendingDeleteCauseId = null },
            onDismiss = { pendingDeleteCauseId = null },
        )
    }
}
