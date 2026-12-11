package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CohortEntity
import com.example.data.StudyInfoEntity
import com.example.domain.Catalogs
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.EyebrowText
import com.example.ui.components.PrismaCard
import com.example.ui.components.SelectorDropdown
import com.example.ui.theme.SafetyAmber
import com.example.ui.theme.SafetyAmberBright
import com.example.ui.theme.SafetyAmberDark
import com.example.ui.theme.SlateBackground
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SlateLine
import kotlin.math.roundToInt

@Composable
fun PublicSurveyScreen(
    cohort: CohortEntity,
    study: StudyInfoEntity,
    submitted: Boolean,
    onSubmit: (
        cohortId: Int,
        tenure: String,
        shift: String,
        dailyHours: Double,
        effectiveRotation: Boolean,
        symptoms: Map<String, Triple<Int, Int, Int>>,
        exposures: Map<String, Int>,
        openPainTasks: String,
        openProposals: String,
    ) -> Unit,
    onExit: () -> Unit,
) {
    BackHandler { onExit() }

    var tenure by remember { mutableStateOf("2–5 años") }
    var shift by remember { mutableStateOf("Mañana") }
    var dailyHours by remember { mutableStateOf("8") }
    var effectiveRotation by remember { mutableStateOf(false) }
    var openPain by remember { mutableStateOf("") }
    var openProposals by remember { mutableStateOf("") }

    val symptomsState = remember {
        mutableStateMapOf<String, Triple<Int, Int, Int>>().apply {
            Catalogs.REGIONS.forEach { put(it.key, Triple(0, 0, 0)) }
        }
    }
    val exposuresState = remember {
        mutableStateMapOf<String, Int>().apply {
            Catalogs.EXPOSURES.forEach { put(it.key, 0) }
        }
    }

    val severityOpts = listOf(0 to "0 — Sin molestia", 1 to "1 — Leve", 2 to "2 — Moderada", 3 to "3 — Intensa")
    val freqOpts = listOf(0 to "0 — Nunca", 1 to "1 — Ocasional", 2 to "2 — Frecuente", 3 to "3 — Diaria")
    val impactOpts = listOf(0 to "0 — No limita", 1 to "1 — Modifica tarea", 2 to "2 — Impide tarea")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to SlateInk,
                    0.28f to SlateInk,
                    0.281f to SlateBackground,
                    1.0f to SlateBackground,
                ),
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 860.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(
                    color = SlateInk,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        IconButton(onClick = onExit) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = Color.White)
                        }
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_art_1796849143521),
                            contentDescription = null,
                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            EyebrowText("ENCUESTA ANÓNIMA · CONSTRUCCIÓN", color = SafetyAmberBright)
                            Text(cohort.name, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                            Text(
                                "${study.companyName} · ${study.workCenter}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCBD5E1),
                            )
                        }
                    }
                }

                DisclaimerBanner()

                if (submitted) {
                    PrismaCard {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            EyebrowText("ENCUESTA REGISTRADA")
                            Text("Gracias por participar", style = MaterialTheme.typography.headlineMedium)
                            Text(
                                "Tu respuesta se ha incorporado de forma agregada al colectivo ${cohort.code}.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(6.dp))
                            OutlinedButton(onClick = onExit) {
                                Text("Volver")
                            }
                        }
                    }
                } else {
                    PrismaCard {
                        Text("1. Datos generales", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SelectorDropdown(
                                label = "Antigüedad en la tarea",
                                selectedText = tenure,
                                options = Catalogs.TENURE_OPTIONS.map { it to it },
                                onSelected = { tenure = it },
                            )
                            SelectorDropdown(
                                label = "Turno",
                                selectedText = shift,
                                options = Catalogs.SHIFT_OPTIONS.map { it to it },
                                onSelected = { shift = it },
                            )
                            OutlinedTextField(
                                value = dailyHours,
                                onValueChange = { dailyHours = it },
                                label = { Text("Horas diarias aproximadas") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = effectiveRotation, onCheckedChange = { effectiveRotation = it })
                                Text("Alterno tareas que cambian realmente el esfuerzo muscular", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }

                    PrismaCard {
                        Text("2. Molestias o dolor", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Valora intensidad, frecuencia e impacto en tu actividad habitual.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(10.dp))
                        Catalogs.REGIONS.forEachIndexed { idx, (key, label) ->
                            val (s, f, i) = symptomsState[key] ?: Triple(0, 0, 0)
                            Column(modifier = Modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(label, style = MaterialTheme.typography.titleMedium)
                                SelectorDropdown("Intensidad (0–3)", severityOpts.first { it.first == s }.second, severityOpts, { newS ->
                                    symptomsState[key] = Triple(newS, f, i)
                                })
                                SelectorDropdown("Frecuencia (0–3)", freqOpts.first { it.first == f }.second, freqOpts, { newF ->
                                    symptomsState[key] = Triple(s, newF, i)
                                })
                                SelectorDropdown("Impacto (0–2)", impactOpts.first { it.first == i }.second, impactOpts, { newI ->
                                    symptomsState[key] = Triple(s, f, newI)
                                })
                            }
                            if (idx < Catalogs.REGIONS.lastIndex) HorizontalDivider(color = SlateLine)
                        }
                    }

                    PrismaCard {
                        Text("3. Exposición durante la jornada", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Indica el porcentaje aproximado de tu jornada en el que aparece cada factor.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(10.dp))
                        Catalogs.EXPOSURES.forEachIndexed { idx, spec ->
                            val pct = exposuresState[spec.key] ?: 0
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text("${spec.key} · ${spec.label}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                    Text("$pct%", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                Slider(
                                    value = pct.toFloat(),
                                    onValueChange = { raw ->
                                        val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(0, 100)
                                        exposuresState[spec.key] = snapped
                                    },
                                    valueRange = 0f..100f,
                                    steps = 19,
                                    colors = SliderDefaults.colors(
                                        thumbColor = SafetyAmberDark,
                                        activeTrackColor = SafetyAmber,
                                    ),
                                )
                            }
                            if (idx < Catalogs.EXPOSURES.lastIndex) HorizontalDivider(color = SlateLine)
                        }
                    }

                    PrismaCard {
                        Text("4. Comentarios voluntarios", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = openPain,
                            onValueChange = { openPain = it },
                            label = { Text("¿Qué tareas te provocan más molestias?") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = openProposals,
                            onValueChange = { openProposals = it },
                            label = { Text("¿Qué cambiarías para mejorar?") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = {
                                onSubmit(
                                    cohort.id,
                                    tenure,
                                    shift,
                                    dailyHours.toDoubleOrNull() ?: 8.0,
                                    effectiveRotation,
                                    symptomsState.toMap(),
                                    exposuresState.toMap(),
                                    openPain,
                                    openProposals,
                                )
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("submit_public_survey_button"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SafetyAmber, contentColor = Color(0xFF1C1917)),
                        ) {
                            Text("Enviar encuesta anónima", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
