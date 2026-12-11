package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.CohortUi
import com.example.domain.GlobalSummary
import com.example.ui.AppDestination
import com.example.ui.components.EyebrowText
import com.example.ui.components.KpiCard
import com.example.ui.components.PrismaCard
import com.example.ui.components.SemaphoreBadge
import com.example.ui.theme.SafetyAmber
import com.example.ui.theme.SafetyAmberSoft
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SlateLine

@Composable
fun DashboardScreen(
    summary: GlobalSummary,
    cohorts: List<CohortUi>,
    activeCohortId: Int?,
    isWideLayout: Boolean,
    onSelectCohort: (Int) -> Unit,
    onNavigate: (AppDestination) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (isWideLayout) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                KpiCard(
                    label = "Colectivos",
                    value = "${summary.cohortsCount}",
                    subtitle = "Grupos homogéneos de obra",
                    modifier = Modifier.weight(1f),
                )
                KpiCard(
                    label = "Plantilla analizada",
                    value = "${summary.totalHeadcount}",
                    subtitle = "Personas en los colectivos",
                    modifier = Modifier.weight(1f),
                )
                KpiCard(
                    label = "Participación",
                    value = "${summary.globalParticipationPct}%",
                    subtitle = "${summary.totalSurveys} encuestas registradas",
                    modifier = Modifier.weight(1f),
                )
                KpiCard(
                    label = "ICPE medio",
                    value = "${summary.avgIcpe}",
                    subtitle = "Índice de prioridad ergonómica",
                    badge = summary.globalSemaphore,
                    modifier = Modifier.weight(1f),
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                KpiCard(
                    label = "Colectivos",
                    value = "${summary.cohortsCount}",
                    subtitle = "Grupos homogéneos",
                    modifier = Modifier.weight(1f),
                )
                KpiCard(
                    label = "Plantilla",
                    value = "${summary.totalHeadcount}",
                    subtitle = "Personas analizadas",
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                KpiCard(
                    label = "Participación",
                    value = "${summary.globalParticipationPct}%",
                    subtitle = "${summary.totalSurveys} encuestas",
                    modifier = Modifier.weight(1f),
                )
                KpiCard(
                    label = "ICPE medio",
                    value = "${summary.avgIcpe}",
                    subtitle = "Semáforo global",
                    badge = summary.globalSemaphore,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        PrismaCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Colectivos de obra",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = "Toca un colectivo para seleccionarlo y revisar tareas, encuestas o medidas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Button(
                    onClick = { onNavigate(AppDestination.COHORTS) },
                    modifier = Modifier.testTag("dashboard_add_cohort_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SafetyAmber,
                        contentColor = Color(0xFF1C1917),
                    ),
                ) {
                    Text("Añadir colectivo", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(14.dp))

            cohorts.forEachIndexed { idx, cohort ->
                val isSelected = cohort.entity.id == activeCohortId
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectCohort(cohort.entity.id) }
                        .testTag("cohort_row_${cohort.entity.code}"),
                    color = if (isSelected) SafetyAmberSoft else Color.Transparent,
                    shape = RoundedCornerShape(10.dp),
                    border = if (isSelected) BorderStroke(1.dp, SafetyAmber) else null,
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${cohort.entity.code} · ${cohort.entity.name}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = SlateInk,
                                )
                                Text(
                                    text = "${cohort.entity.department} · ${cohort.entity.headcount} personas",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            SemaphoreBadge(cohort.analytics.semaphore)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Participación: ${cohort.analytics.participationPct}% (${cohort.analytics.nResponses} resp.)",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Text(
                                text = "ICPE: ${cohort.analytics.icpeGlobal}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Eval: ${cohort.technicalEvals.size} · Med: ${cohort.actionPlans.size}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (idx < cohorts.lastIndex) {
                    HorizontalDivider(color = SlateLine, modifier = Modifier.padding(vertical = 4.dp))
                }
            }
        }

        val steps = listOf(
            Triple("PASO 1", "Define la obra", "Crea colectivos homogéneos por oficio, fase o tarea y registra duración, posturas y rotación."),
            Triple("PASO 2", "Escucha y evalúa", "Difunde la encuesta QR y aplica REBA, OWAS, NIOSH, RULA o EPR a las tareas prioritarias."),
            Triple("PASO 3", "Actúa y verifica", "Registra medidas de mejora, responsable y fecha, y reevalúa después de implantarlas."),
        )
        if (isWideLayout) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                steps.forEach { (eyebrow, title, desc) ->
                    PrismaCard(modifier = Modifier.weight(1f)) {
                        EyebrowText(eyebrow)
                        Spacer(Modifier.height(4.dp))
                        Text(title, style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = desc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            steps.forEach { (eyebrow, title, desc) ->
                PrismaCard {
                    EyebrowText(eyebrow)
                    Spacer(Modifier.height(4.dp))
                    Text(title, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = desc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
