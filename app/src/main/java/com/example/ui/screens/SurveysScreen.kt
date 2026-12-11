package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.CohortUi
import com.example.domain.QrCodeGenerator
import com.example.ui.components.CodePill
import com.example.ui.components.EyebrowText
import com.example.ui.components.KpiCard
import com.example.ui.components.PrismaCard
import com.example.ui.components.QrMatrixView
import com.example.ui.components.SemaphoreBadge
import com.example.ui.theme.SafetyAmber
import com.example.ui.theme.SafetyAmberSoft
import com.example.ui.theme.SafetyAmberInk
import com.example.ui.theme.SlateLine

@Composable
fun SurveysScreen(
    cohort: CohortUi?,
    minAnonResponses: Int,
    onOpenSurveyForCohort: (String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    if (cohort == null) {
        PrismaCard { Text("Selecciona o crea un colectivo primero.") }
        return
    }
    val context = LocalContext.current
    val analytics = cohort.analytics
    val surveyPayload = "prisma-ergo://survey?token=${cohort.entity.surveyToken}"
    val qrMatrix = remember(surveyPayload) { QrCodeGenerator.generate(surveyPayload) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        PrismaCard {
            EyebrowText("ENCUESTA PARTICIPATIVA")
            Spacer(Modifier.height(4.dp))
            Text(cohort.entity.name, style = MaterialTheme.typography.headlineSmall)
            Text(
                "Comparte el QR o el código con el colectivo. La encuesta no solicita nombre, DNI ni correo electrónico.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    QrMatrixView(
                        matrix = qrMatrix,
                        modifier = Modifier.size(164.dp),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(cohort.entity.code, style = MaterialTheme.typography.labelLarge)
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Código de encuesta:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    CodePill(cohort.entity.surveyToken)
                    OutlinedButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("PRISMA QR", cohort.entity.surveyToken))
                            onShowMessage("Código de encuesta copiado: ${cohort.entity.surveyToken}")
                        },
                        modifier = Modifier.fillMaxWidth().testTag("copy_survey_code_button"),
                        shape = RoundedCornerShape(9.dp),
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Copiar código")
                    }
                    Button(
                        onClick = { onOpenSurveyForCohort(cohort.entity.surveyToken) },
                        modifier = Modifier.fillMaxWidth().testTag("launch_survey_button"),
                        shape = RoundedCornerShape(9.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SafetyAmber, contentColor = Color(0xFF1C1917)),
                    ) {
                        Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Abrir encuesta aquí", fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                KpiCard(
                    label = "Respuestas",
                    value = "${analytics.nResponses}",
                    subtitle = "Mínimo anonimato: $minAnonResponses",
                    modifier = Modifier.weight(1f),
                )
                KpiCard(
                    label = "Participación",
                    value = "${analytics.participationPct}%",
                    subtitle = "${cohort.entity.headcount} personas",
                    modifier = Modifier.weight(1f),
                )
                KpiCard(
                    label = "ICPE",
                    value = "${analytics.icpeGlobal}",
                    subtitle = "Global",
                    badge = analytics.semaphore,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        if (analytics.anonShieldActive) {
            Surface(
                color = SafetyAmberSoft,
                shape = RoundedCornerShape(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Shield, contentDescription = null, tint = SafetyAmberInk)
                    Text(
                        "Escudo de anonimato activo: se requieren al menos $minAnonResponses respuestas para desagregar molestias, exposiciones y comentarios.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SafetyAmberInk,
                    )
                }
            }
        }

        PrismaCard {
            Text("Molestias por región", style = MaterialTheme.typography.titleLarge)
            Text(
                "PPS (Puntuación Participativa) y prevalencia agregada del colectivo.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            analytics.regions.forEachIndexed { idx, reg ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(reg.label, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "PPS: ${reg.pps} · Prevalencia: ${reg.prevalencePct}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    SemaphoreBadge(reg.semaphore)
                }
                if (idx < analytics.regions.lastIndex) HorizontalDivider(color = SlateLine)
            }
        }

        PrismaCard {
            Text("Prioridades de exposición", style = MaterialTheme.typography.titleLarge)
            Text(
                "IDEC, carga técnica asociada (CBT) e ICPE por factor.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            if (analytics.priorities.isEmpty()) {
                Text(
                    "Datos agregados ocultos hasta alcanzar el umbral de anonimato.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                analytics.priorities.forEachIndexed { idx, prio ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("${prio.key} · ${prio.label}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "IDEC: ${prio.idec} · CBT: ${prio.matchedCbt ?: "—"} · Dosis alta: ${prio.highDosePct}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("ICPE ${prio.icpe}", style = MaterialTheme.typography.titleMedium)
                            SemaphoreBadge(prio.semaphore)
                        }
                    }
                    if (idx < analytics.priorities.lastIndex) HorizontalDivider(color = SlateLine)
                }
            }
        }

        PrismaCard {
            Text("Comentarios de participantes", style = MaterialTheme.typography.titleLarge)
            Text(
                "Texto libre aportado voluntariamente en las encuestas.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            if (analytics.openComments.isEmpty()) {
                Text(
                    "Sin comentarios registrados o protegidos por umbral de anonimato.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                analytics.openComments.forEachIndexed { idx, c ->
                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                        if (c.pain.isNotBlank()) {
                            Text("Molestias expresadas", style = MaterialTheme.typography.labelLarge)
                            Text(c.pain, style = MaterialTheme.typography.bodyMedium)
                        }
                        if (c.proposal.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text("Propuestas", style = MaterialTheme.typography.labelLarge)
                            Text(c.proposal, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    if (idx < analytics.openComments.lastIndex) HorizontalDivider(color = SlateLine)
                }
            }
        }
    }
}
