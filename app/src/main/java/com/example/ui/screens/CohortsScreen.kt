package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import com.example.domain.Catalogs
import com.example.domain.CohortUi
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EyebrowText
import com.example.ui.components.PrismaCard
import com.example.ui.components.SemaphoreBadge
import com.example.ui.theme.SemRed
import com.example.ui.theme.SafetyAmber
import com.example.ui.theme.SlateLine
import com.example.ui.theme.SlateSurfaceSubtle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CohortsScreen(
    cohort: CohortUi?,
    onCreateCohort: (String, String, String, Int, String, String, String, () -> Unit) -> Unit,
    onCreateTask: (Int, String, Int, String, String, String, List<String>, () -> Unit) -> Unit,
    onUpdateTaskExposures: (Int, List<String>) -> Unit,
    onDeleteTask: (Int) -> Unit,
) {
    var showNewCohortForm by remember { mutableStateOf(false) }
    var cName by remember { mutableStateOf("") }
    var cCode by remember { mutableStateOf("") }
    var cDept by remember { mutableStateOf("") }
    var cHeadcount by remember { mutableStateOf("10") }
    var cShift by remember { mutableStateOf("") }
    var cRotation by remember { mutableStateOf("") }
    var cDesc by remember { mutableStateOf("") }

    var showNewTaskForm by remember { mutableStateOf(false) }
    var tName by remember { mutableStateOf("") }
    var tDuration by remember { mutableStateOf("60") }
    var tFreq by remember { mutableStateOf("") }
    var tPosture by remember { mutableStateOf("") }
    var tRotation by remember { mutableStateOf("") }
    var tExposures by remember { mutableStateOf(setOf<String>()) }

    var editingTaskId by remember { mutableStateOf<Int?>(null) }
    var editingExposures by remember { mutableStateOf(setOf<String>()) }
    var pendingDeleteTaskId by remember { mutableStateOf<Int?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (cohort != null) {
            PrismaCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        EyebrowText("COLECTIVO ACTIVO")
                        Spacer(Modifier.height(4.dp))
                        Text(cohort.entity.name, style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = "${cohort.entity.code} · ${cohort.entity.department} · ${cohort.entity.headcount} personas",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    SemaphoreBadge(cohort.analytics.semaphore)
                }
                if (cohort.entity.description.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(cohort.entity.description, style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Turno", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(cohort.entity.shiftPattern, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Rotación", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(cohort.entity.rotationLevel, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { showNewCohortForm = !showNewCohortForm },
                    modifier = Modifier.testTag("toggle_new_cohort_button"),
                    shape = RoundedCornerShape(9.dp),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.padding(horizontal = 4.dp))
                    Text(if (showNewCohortForm) "Ocultar formulario de colectivo" else "Nuevo colectivo de obra")
                }
            }
        }

        AnimatedVisibility(visible = showNewCohortForm || cohort == null) {
            PrismaCard {
                Text("Nuevo colectivo de obra", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Agrupa por oficio, fase o exposición similar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = cName,
                    onValueChange = { cName = it },
                    label = { Text("Nombre (ej. Encofrado de losa)") },
                    modifier = Modifier.fillMaxWidth().testTag("cohort_name_input"),
                    singleLine = true,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = cCode,
                        onValueChange = { cCode = it },
                        label = { Text("Código (GES-EST-04)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = cHeadcount,
                        onValueChange = { cHeadcount = it },
                        label = { Text("Plantilla") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = cDept,
                    onValueChange = { cDept = it },
                    label = { Text("Oficio / área (Estructuras, albañilería…)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = cShift,
                    onValueChange = { cShift = it },
                    label = { Text("Turno (Mañana 07:00–15:00)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = cRotation,
                    onValueChange = { cRotation = it },
                    label = { Text("Rotación") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = cDesc,
                    onValueChange = { cDesc = it },
                    label = { Text("Descripción de tareas y condiciones") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        onCreateCohort(
                            cName,
                            cCode,
                            cDept,
                            cHeadcount.toIntOrNull() ?: 10,
                            cShift,
                            cRotation,
                            cDesc,
                        ) {
                            cName = ""; cCode = ""; cDept = ""; cHeadcount = "10"
                            cShift = ""; cRotation = ""; cDesc = ""
                            showNewCohortForm = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("create_cohort_submit"),
                    colors = ButtonDefaults.buttonColors(containerColor = SafetyAmber, contentColor = Color(0xFF1C1917)),
                ) {
                    Text("Crear colectivo", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (cohort != null) {
            PrismaCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Tareas de ${cohort.entity.name}", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Duración, posturas y rotación para priorizar la evaluación.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    OutlinedButton(
                        onClick = { showNewTaskForm = !showNewTaskForm },
                        modifier = Modifier.testTag("toggle_new_task_button"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Text(if (showNewTaskForm) "Cerrar" else "Añadir")
                    }
                }
                Spacer(Modifier.height(12.dp))

                AnimatedVisibility(visible = showNewTaskForm) {
                    Surface(
                        color = SlateSurfaceSubtle,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, SlateLine),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Nueva tarea", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = tName,
                                onValueChange = { tName = it },
                                label = { Text("Nombre de la tarea") },
                                modifier = Modifier.fillMaxWidth().testTag("task_name_input"),
                                singleLine = true,
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = tDuration,
                                    onValueChange = { tDuration = it },
                                    label = { Text("Min/día") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                )
                                OutlinedTextField(
                                    value = tFreq,
                                    onValueChange = { tFreq = it },
                                    label = { Text("Frecuencia") },
                                    modifier = Modifier.weight(1.4f),
                                    singleLine = true,
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = tPosture,
                                onValueChange = { tPosture = it },
                                label = { Text("Postura principal") },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = tRotation,
                                onValueChange = { tRotation = it },
                                label = { Text("Rotación / pausas") },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "Exposiciones asociadas (sólo éstas reciben carga técnica):",
                                style = MaterialTheme.typography.labelLarge,
                            )
                            Spacer(Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Catalogs.EXPOSURES.forEach { exp ->
                                    val selected = exp.key in tExposures
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            tExposures = if (selected) tExposures - exp.key else tExposures + exp.key
                                        },
                                        label = { Text("${exp.key} · ${exp.label.take(28)}…", style = MaterialTheme.typography.bodySmall) },
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    onCreateTask(
                                        cohort.entity.id,
                                        tName,
                                        tDuration.toIntOrNull() ?: 60,
                                        tFreq,
                                        tPosture,
                                        tRotation,
                                        tExposures.toList(),
                                    ) {
                                        tName = ""; tDuration = "60"; tFreq = ""; tPosture = ""; tRotation = ""
                                        tExposures = emptySet()
                                        showNewTaskForm = false
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().testTag("save_task_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = SafetyAmber, contentColor = Color(0xFF1C1917)),
                            ) {
                                Text("Guardar tarea", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                if (cohort.tasks.isEmpty()) {
                    Text(
                        "Sin tareas registradas en este colectivo.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    cohort.tasks.forEachIndexed { idx, taskUi ->
                        val t = taskUi.entity
                        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(t.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${t.durationMin} min/día · ${t.frequencyDesc}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (t.postureSummary.isNotBlank()) {
                                        Text("Postura: ${t.postureSummary}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (t.rotationNotes.isNotBlank()) {
                                        Text("Rotación: ${t.rotationNotes}", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                Row {
                                    IconButton(
                                        onClick = {
                                            if (editingTaskId == t.id) {
                                                editingTaskId = null
                                            } else {
                                                editingTaskId = t.id
                                                editingExposures = taskUi.exposureKeys.toSet()
                                            }
                                        },
                                    ) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Editar exposiciones")
                                    }
                                    IconButton(onClick = { pendingDeleteTaskId = t.id }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Eliminar tarea", tint = SemRed)
                                    }
                                }
                            }
                            val expLabels = taskUi.exposureKeys.map { key ->
                                val lbl = Catalogs.EXPOSURES.firstOrNull { it.key == key }?.label ?: key
                                "$key: $lbl"
                            }
                            Text(
                                text = if (expLabels.isEmpty()) "Exposiciones: Sin asignar" else expLabels.joinToString(" | "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            if (editingTaskId == t.id) {
                                Surface(
                                    color = SlateSurfaceSubtle,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, SlateLine),
                                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text("Editar exposiciones de la tarea", style = MaterialTheme.typography.labelLarge)
                                        Spacer(Modifier.height(4.dp))
                                        Catalogs.EXPOSURES.forEach { exp ->
                                            val checked = exp.key in editingExposures
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        editingExposures = if (checked) editingExposures - exp.key else editingExposures + exp.key
                                                    }
                                                    .padding(vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Checkbox(
                                                    checked = checked,
                                                    onCheckedChange = { isChecked ->
                                                        editingExposures = if (isChecked) editingExposures + exp.key else editingExposures - exp.key
                                                    },
                                                )
                                                Text("${exp.key} · ${exp.label}", style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                        Button(
                                            onClick = {
                                                onUpdateTaskExposures(t.id, editingExposures.toList())
                                                editingTaskId = null
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = SafetyAmber, contentColor = Color(0xFF1C1917)),
                                        ) {
                                            Text("Guardar exposiciones", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                        if (idx < cohort.tasks.lastIndex) {
                            HorizontalDivider(color = SlateLine)
                        }
                    }
                }
            }
        }
    }

    pendingDeleteTaskId?.let { idToDelete ->
        ConfirmActionDialog(
            title = "Eliminar tarea",
            message = "¿Confirmas eliminar esta tarea? Las evaluaciones vinculadas quedarán sin tarea asignada.",
            onConfirm = {
                onDeleteTask(idToDelete)
                pendingDeleteTaskId = null
            },
            onDismiss = { pendingDeleteTaskId = null },
        )
    }
}
