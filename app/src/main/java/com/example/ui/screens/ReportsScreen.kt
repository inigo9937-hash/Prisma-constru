package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.StudyInfoEntity
import com.example.domain.CohortUi
import com.example.ui.components.EyebrowText
import com.example.ui.components.PrismaCard
import com.example.ui.components.SemaphoreBadge
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SafetyAmber
import com.example.ui.theme.SafetyAmberBorder
import com.example.ui.theme.SafetyAmberInk
import com.example.ui.theme.SafetyAmberSoft
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SlateLine
import java.time.LocalDate

@Composable
fun ReportsScreen(
    study: StudyInfoEntity,
    cohort: CohortUi?,
    onExportPdf: () -> Unit,
    onExportJson: () -> Unit,
) {
    if (cohort == null) {
        PrismaCard { Text("Selecciona un colectivo para generar el informe.") }
        return
    }
    val analytics = cohort.analytics
    val seal = cohort.reportSeal

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = onExportPdf,
                modifier = Modifier.weight(1f).testTag("export_pdf_button"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SlateInk, contentColor = Color.White),
            ) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("Compartir PDF", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onExportJson,
                modifier = Modifier.weight(1f).testTag("export_json_button"),
                shape = RoundedCornerShape(10.dp),
            ) {
                Icon(Icons.Filled.DataObject, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("Exportar JSON", fontWeight = FontWeight.Bold)
            }
        }

        PrismaCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    EyebrowText("INFORME ERGONÓMICO DE OBRA")
                    Spacer(Modifier.height(4.dp))
                    Text(cohort.entity.name, style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "${cohort.entity.code} · ${cohort.entity.department}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("PRISMA-ERGO", style = MaterialTheme.typography.labelLarge)
                    Text("Construcción · v2.2.1", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(seal?.issuedDate ?: LocalDate.now().toString(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            HorizontalDivider(color = SafetyAmber, thickness = 3.dp, modifier = Modifier.padding(vertical = 14.dp))

            val meta = listOf(
                "Empresa" to study.companyName,
                "Obra / centro" to study.workCenter,
                "Evaluador" to study.evaluatorName,
                "Plantilla" to "${cohort.entity.headcount} personas",
                "Respuestas" to "${analytics.nResponses} (${analytics.participationPct}%)",
                "ICPE global" to "${analytics.icpeGlobal} / 100",
            )
            meta.forEachIndexed { idx, (label, value) ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    }
                    if (label == "ICPE global") {
                        SemaphoreBadge(analytics.semaphore)
                    }
                }
                if (idx < meta.lastIndex) HorizontalDivider(color = SlateLine)
            }

            Spacer(Modifier.height(16.dp))
            Text("1. Tareas evaluadas", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(6.dp))
            if (cohort.tasks.isEmpty()) {
                Text("Sin tareas registradas.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                cohort.tasks.forEach { t ->
                    Text("• ${t.entity.name} (${t.entity.durationMin} min/día)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    if (t.entity.postureSummary.isNotBlank()) {
                        Text("  ${t.entity.postureSummary}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text("2. Evaluación técnica", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(6.dp))
            if (cohort.technicalEvals.isEmpty()) {
                Text("Sin evaluaciones técnicas registradas.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                cohort.technicalEvals.forEach { ev ->
                    Text("• [${ev.method}] ${ev.taskName}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text("  ${ev.resultSummary} · CBT ${ev.normalizedCbt}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Spacer(Modifier.height(16.dp))
            Text("3. Plan de mejora", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(6.dp))
            if (cohort.actionPlans.isEmpty()) {
                Text("Sin medidas registradas.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                cohort.actionPlans.forEach { ap ->
                    val a = ap.entity
                    Text("• [${a.status}] ${a.measureTitle}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text("  Resp.: ${a.responsible} · Fecha: ${a.dueDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Spacer(Modifier.height(18.dp))
            Surface(
                color = SafetyAmberSoft,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, SafetyAmberBorder),
            ) {
                Text(
                    text = "Alcance y límites. Este informe es una herramienta de apoyo a la prevención de riesgos laborales. No sustituye la formación en prevención, la evaluación de riesgos, la vigilancia de la salud, la supervisión técnica, el uso de EPI, los permisos de trabajo ni las obligaciones legales aplicables a la obra. No constituye un diagnóstico médico ni certifica el cumplimiento normativo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SafetyAmberInk,
                    modifier = Modifier.padding(12.dp),
                )
            }

            Spacer(Modifier.height(14.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, Color(0xFF94A3B8)),
                color = Color(0xFFF8FAFC),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    if (seal != null) {
                        Text(
                            text = "Sello de integridad: ${seal.sealCode}",
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                        )
                        val ref = seal.canonicalSummary.split("|").getOrNull(3).orEmpty()
                        Text(
                            text = "Referencia de licencia: $ref · Emisión: ${seal.issuedDate}",
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            text = "Sin sello: no hay licencia activa vigente.",
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }
}
