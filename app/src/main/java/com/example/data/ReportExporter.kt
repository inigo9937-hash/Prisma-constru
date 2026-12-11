package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.domain.CohortUi
import com.google.gson.GsonBuilder
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.OffsetDateTime

object ReportExporter {

    private fun reportsDir(context: Context): File {
        val dir = File(context.cacheDir, "reports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun exportAndShareJson(context: Context, study: StudyInfoEntity, cohort: CohortUi) {
        val gson = GsonBuilder().setPrettyPrinting().create()
        val payload = mapOf(
            "product" to mapOf(
                "name" to "PRISMA-ERGO Construcción",
                "version" to "2.2.1",
                "sector" to "construccion",
                "disclaimer" to "Herramienta de apoyo a la prevención. No sustituye la formación en prevención, la evaluación de riesgos, la vigilancia de la salud, la supervisión técnica, el uso de EPI ni las obligaciones legales. No es un diagnóstico médico.",
            ),
            "study" to study,
            "cohort" to cohort.entity,
            "analytics" to cohort.analytics,
            "tasks" to cohort.tasks.map { mapOf("task" to it.entity, "exposureKeys" to it.exposureKeys) },
            "technicalEvals" to cohort.technicalEvals,
            "rootCauses" to cohort.rootCauses,
            "actionPlans" to cohort.actionPlans,
            "reportSeal" to cohort.reportSeal,
            "exportedAt" to OffsetDateTime.now().toString(),
        )
        val file = File(reportsDir(context), "PRISMA-ERGO_${cohort.entity.code}_${LocalDate.now()}.json")
        file.writeText(gson.toJson(payload), Charsets.UTF_8)
        shareFile(context, file, "application/json", "Exportar informe JSON — ${cohort.entity.code}")
    }

    fun exportAndSharePdf(context: Context, study: StudyInfoEntity, cohort: CohortUi) {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 40f
        val contentWidth = (pageWidth - margin * 2).toInt()

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        var y = margin

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val eyebrowPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B45309")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val h2Paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 10f
        }
        val mutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 9f
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#F59E0B")
            strokeWidth = 3f
        }
        val dividerPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1f
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > pageHeight - margin) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = margin
            }
        }

        fun drawWrapped(text: String, paint: TextPaint, xOffset: Float = 0f, extraAfter: Float = 6f) {
            val layout = StaticLayout.Builder.obtain(
                text, 0, text.length, paint, (contentWidth - xOffset).toInt().coerceAtLeast(100),
            ).setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(2f, 1f).build()
            ensureSpace(layout.height + extraAfter)
            canvas.save()
            canvas.translate(margin + xOffset, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + extraAfter
        }

        drawWrapped("INFORME ERGONÓMICO DE OBRA · PRISMA-ERGO CONSTRUCCIÓN v2.2.1", eyebrowPaint, extraAfter = 3f)
        drawWrapped(cohort.entity.name, titlePaint, extraAfter = 2f)
        drawWrapped("${cohort.entity.code} · ${cohort.entity.department} · Emitido: ${cohort.reportSeal?.issuedDate ?: LocalDate.now()}", mutedPaint, extraAfter = 10f)
        canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
        y += 14f

        drawWrapped("Empresa: ${study.companyName}", bodyPaint, extraAfter = 2f)
        drawWrapped("Obra / centro: ${study.workCenter}", bodyPaint, extraAfter = 2f)
        drawWrapped("Evaluador: ${study.evaluatorName} (${study.evaluatorCredential})", bodyPaint, extraAfter = 2f)
        drawWrapped(
            "Plantilla: ${cohort.entity.headcount} personas  |  Respuestas: ${cohort.analytics.nResponses} (${cohort.analytics.participationPct}%)  |  ICPE Global: ${cohort.analytics.icpeGlobal} / 100 [${cohort.analytics.semaphore.label}]",
            bodyPaint,
            extraAfter = 12f,
        )

        drawWrapped("1. Tareas evaluadas (${cohort.tasks.size})", h2Paint, extraAfter = 6f)
        if (cohort.tasks.isEmpty()) {
            drawWrapped("Sin tareas registradas.", mutedPaint, extraAfter = 10f)
        } else {
            cohort.tasks.forEach { t ->
                drawWrapped("• ${t.entity.name} (${t.entity.durationMin} min/día) — ${t.entity.postureSummary}", bodyPaint, 6f, 4f)
            }
            y += 6f
        }

        drawWrapped("2. Evaluación técnica (${cohort.technicalEvals.size})", h2Paint, extraAfter = 6f)
        if (cohort.technicalEvals.isEmpty()) {
            drawWrapped("Sin evaluaciones técnicas registradas.", mutedPaint, extraAfter = 10f)
        } else {
            cohort.technicalEvals.forEach { ev ->
                drawWrapped("• [${ev.method}] ${ev.taskName}: ${ev.resultSummary} (CBT ${ev.normalizedCbt})", bodyPaint, 6f, 4f)
            }
            y += 6f
        }

        drawWrapped("3. Plan de mejora (${cohort.actionPlans.size})", h2Paint, extraAfter = 6f)
        if (cohort.actionPlans.isEmpty()) {
            drawWrapped("Sin medidas registradas.", mutedPaint, extraAfter = 10f)
        } else {
            cohort.actionPlans.forEach { ap ->
                val a = ap.entity
                val deltaTxt = ap.deltaRrPct?.let { " | ΔRR: −$it%" } ?: ""
                drawWrapped("• [${a.status}] ${a.measureTitle} — Resp.: ${a.responsible} (${a.dueDate})$deltaTxt", bodyPaint, 6f, 4f)
            }
            y += 8f
        }

        ensureSpace(70f)
        canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
        y += 10f
        drawWrapped(
            "Alcance y límites: Este informe es una herramienta de apoyo a la prevención de riesgos laborales. No sustituye la formación en prevención, la evaluación de riesgos, la vigilancia de la salud, la supervisión técnica, el uso de EPI, los permisos de trabajo ni las obligaciones legales aplicables a la obra.",
            mutedPaint,
            extraAfter = 8f,
        )
        val sealText = cohort.reportSeal?.let {
            "Sello de integridad: ${it.sealCode}  |  Emisión: ${it.issuedDate}"
        } ?: "Sin sello de integridad: no hay licencia activa vigente."
        drawWrapped(sealText, bodyPaint, extraAfter = 4f)

        doc.finishPage(page)

        val file = File(reportsDir(context), "Informe_PRISMA_${cohort.entity.code}_${LocalDate.now()}.pdf")
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()

        shareFile(context, file, "application/pdf", "Compartir Informe PDF — ${cohort.entity.code}")
    }

    private fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }
}
