package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.DirectoryUser
import com.example.data.Employee
import com.example.data.Folio
import com.example.data.FormRecord
import com.example.data.Goal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ExportResult(
    val fileName: String,
    val displayPath: String,
    val shareUri: Uri,
    val mimeType: String
)

object ReportExporter {

    private fun timestampSlug(): String =
        SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())

    private fun escapeCsv(value: String?): String {
        val safe = (value ?: "").replace("\"", "\"\"").replace("\n", " ")
        return "\"$safe\""
    }

    suspend fun exportCsv(
        context: Context,
        employees: List<Employee>,
        goals: List<Goal>,
        folios: List<Folio>,
        directoryUsers: List<DirectoryUser>
    ): Result<ExportResult> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = "GrupoEvasoft_Reporte_${timestampSlug()}.csv"
            val sb = StringBuilder()
            sb.append('\uFEFF') // UTF-8 BOM for Excel compatibility
            sb.appendLine("SECCION,ID_CODIGO,TITULO_NOMBRE,AREA_CATEGORIA,RESPONSABLE_CORREO,MONTO_AVANCE,ESTADO,NOTAS")

            folios.forEach { f ->
                sb.appendLine(
                    listOf(
                        "FOLIO",
                        f.folioNumber,
                        f.title,
                        f.category,
                        f.assignedTo ?: "",
                        "%.2f".format(Locale.US, f.amount),
                        f.parsedStatus.label,
                        f.notes ?: ""
                    ).joinToString(",") { escapeCsv(it) }
                )
            }
            goals.forEach { g ->
                sb.appendLine(
                    listOf(
                        "META",
                        g.id,
                        g.title,
                        g.department,
                        g.dueDate ?: "",
                        "${g.currentValue}/${g.targetValue} ${g.unit}",
                        g.parsedStatus.label,
                        g.notes ?: ""
                    ).joinToString(",") { escapeCsv(it) }
                )
            }
            employees.forEach { e ->
                sb.appendLine(
                    listOf(
                        "EMPLEADO",
                        e.code,
                        e.fullName,
                        "${e.department} - ${e.roleTitle}",
                        e.email ?: "",
                        e.phone ?: "",
                        if (e.active) "Activo" else "Inactivo",
                        ""
                    ).joinToString(",") { escapeCsv(it) }
                )
            }
            directoryUsers.forEach { u ->
                sb.appendLine(
                    listOf(
                        "USUARIO",
                        u.id,
                        u.fullName,
                        u.department,
                        u.email,
                        u.parsedRole.label,
                        if (u.active) "Activo" else "Inactivo",
                        ""
                    ).joinToString(",") { escapeCsv(it) }
                )
            }

            val bytes = sb.toString().toByteArray(Charsets.UTF_8)
            persistAndPrepareShare(context, fileName, "text/csv", bytes)
        }
    }

    suspend fun exportPdf(
        context: Context,
        employees: List<Employee>,
        goals: List<Goal>,
        folios: List<Folio>,
        directoryUsers: List<DirectoryUser>
    ): Result<ExportResult> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = "GrupoEvasoft_Reporte_${timestampSlug()}.pdf"
            val pdf = PdfDocument()
            val pageWidth = 595
            val pageHeight = 842
            val margin = 40f

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(15, 76, 129)
                textSize = 20f
                isFakeBoldText = true
            }
            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(13, 148, 136)
                textSize = 13f
                isFakeBoldText = true
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(30, 41, 59)
                textSize = 10f
            }
            val subtlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(100, 116, 139)
                textSize = 9f
            }
            val linePaint = Paint().apply {
                color = Color.rgb(203, 213, 225)
                strokeWidth = 1f
            }

            var pageNumber = 1
            var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            var canvas = page.canvas
            var y = 48f

            fun newPageIfNeeded(neededHeight: Float) {
                if (y + neededHeight > pageHeight - 40f) {
                    pdf.finishPage(page)
                    pageNumber++
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                    canvas = page.canvas
                    y = 48f
                }
            }

            val dateStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
            val currency = NumberFormat.getCurrencyInstance(Locale("es", "MX"))

            canvas.drawText("Grupo Evasoft — Reporte Operativo", margin, y, titlePaint)
            y += 18f
            canvas.drawText("Generado: $dateStr  •  Sincronizado con Firebase Firestore", margin, y, subtlePaint)
            y += 14f
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 22f

            // Summary KPI strip
            val totalFoliosAmount = folios.sumOf { it.amount }
            val avgGoal = if (goals.isEmpty()) 0 else (goals.map { it.progressFraction }.average() * 100).toInt()
            canvas.drawText(
                "Folios: ${folios.size} (${currency.format(totalFoliosAmount)})   |   Metas: ${goals.size} ($avgGoal% prom.)   |   Empleados: ${employees.count { it.active }} activos   |   Usuarios: ${directoryUsers.size}",
                margin,
                y,
                bodyPaint
            )
            y += 26f

            // Folios section
            newPageIfNeeded(40f)
            canvas.drawText("FOLIOS OPERATIVOS (${folios.size})", margin, y, headerPaint)
            y += 16f
            if (folios.isEmpty()) {
                canvas.drawText("Sin folios registrados.", margin, y, subtlePaint)
                y += 16f
            } else {
                folios.forEach { f ->
                    newPageIfNeeded(28f)
                    val line = "${f.folioNumber}  •  ${f.title.take(42)}  —  ${currency.format(f.amount)}  [${f.parsedStatus.label}]"
                    canvas.drawText(line, margin, y, bodyPaint)
                    y += 13f
                    canvas.drawText("   Área: ${f.category}  |  Resp: ${f.assignedTo ?: "Sin asignar"}", margin, y, subtlePaint)
                    y += 15f
                }
            }
            y += 12f

            // Goals section
            newPageIfNeeded(40f)
            canvas.drawText("METAS Y KPIS (${goals.size})", margin, y, headerPaint)
            y += 16f
            if (goals.isEmpty()) {
                canvas.drawText("Sin metas registradas.", margin, y, subtlePaint)
                y += 16f
            } else {
                goals.forEach { g ->
                    newPageIfNeeded(26f)
                    val pct = (g.progressFraction * 100).toInt()
                    canvas.drawText(
                        "${g.title.take(48)}  —  ${g.currentValue}/${g.targetValue} ${g.unit} ($pct%)  [${g.parsedStatus.label}]",
                        margin,
                        y,
                        bodyPaint
                    )
                    y += 14f
                }
            }
            y += 12f

            // Employees section
            newPageIfNeeded(40f)
            canvas.drawText("EMPLEADOS (${employees.size})", margin, y, headerPaint)
            y += 16f
            if (employees.isEmpty()) {
                canvas.drawText("Sin empleados registrados.", margin, y, subtlePaint)
                y += 16f
            } else {
                employees.forEach { e ->
                    newPageIfNeeded(22f)
                    val st = if (e.active) "Activo" else "Inactivo"
                    canvas.drawText(
                        "${e.code}  •  ${e.fullName}  —  ${e.roleTitle} (${e.department}) [$st]",
                        margin,
                        y,
                        bodyPaint
                    )
                    y += 14f
                }
            }
            y += 12f

            // Directory Users section
            newPageIfNeeded(40f)
            canvas.drawText("USUARIOS DEL SISTEMA (${directoryUsers.size})", margin, y, headerPaint)
            y += 16f
            directoryUsers.forEach { u ->
                newPageIfNeeded(22f)
                val st = if (u.active) "Activo" else "Inactivo"
                canvas.drawText(
                    "${u.fullName}  —  ${u.email}  (${u.parsedRole.label}) [$st]",
                    margin,
                    y,
                    bodyPaint
                )
                y += 14f
            }

            pdf.finishPage(page)
            val baos = ByteArrayOutputStream()
            pdf.writeTo(baos)
            pdf.close()

            persistAndPrepareShare(context, fileName, "application/pdf", baos.toByteArray())
        }
    }

    suspend fun exportFormPdf(
        context: Context,
        record: FormRecord
    ): Result<ExportResult> = withContext(Dispatchers.IO) {
        runCatching {
            val safeCode = record.folioCode.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val fileName = "GrupoEvasoft_${safeCode}_${timestampSlug()}.pdf"
            val pdf = PdfDocument()
            val pageWidth = 595
            val pageHeight = 842
            val margin = 40f

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(15, 76, 129)
                textSize = 18f
                isFakeBoldText = true
            }
            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(13, 148, 136)
                textSize = 12f
                isFakeBoldText = true
            }
            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(71, 85, 105)
                textSize = 10f
                isFakeBoldText = true
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(15, 23, 42)
                textSize = 10f
            }
            val linePaint = Paint().apply {
                color = Color.rgb(203, 213, 225)
                strokeWidth = 1f
            }

            var pageNumber = 1
            var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            var canvas = page.canvas
            var y = 48f

            fun newPageIfNeeded(needed: Float) {
                if (y + needed > pageHeight - 50f) {
                    pdf.finishPage(page)
                    pageNumber++
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                    canvas = page.canvas
                    y = 48f
                }
            }

            val template = record.parsedTemplate
            canvas.drawText("GRUPO EVASOFT — ${template.label.uppercase(Locale.getDefault())}", margin, y, titlePaint)
            y += 18f
            canvas.drawText(
                "Folio: ${record.folioCode}   •   Estado: ${record.parsedStatus.label}   •   Fecha: ${record.recordDate}",
                margin,
                y,
                labelPaint
            )
            y += 12f
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 22f

            canvas.drawText("Asunto: ${record.title}", margin, y, bodyPaint)
            y += 16f
            canvas.drawText("Área: ${record.department}   |   Elaboró: ${record.preparedBy}", margin, y, bodyPaint)
            y += 24f

            canvas.drawText("DATOS DEL FORMATO", margin, y, headerPaint)
            y += 16f
            template.fieldSpecs.forEach { spec ->
                newPageIfNeeded(28f)
                val value = record.fields[spec.key].orEmpty().ifBlank { "—" }
                canvas.drawText("${spec.label}:", margin, y, labelPaint)
                y += 13f
                canvas.drawText(value.take(90), margin + 10f, y, bodyPaint)
                y += 17f
            }
            y += 8f

            newPageIfNeeded(32f)
            canvas.drawText("LISTA DE VERIFICACIÓN", margin, y, headerPaint)
            y += 16f
            template.defaultChecklistItems.forEach { item ->
                newPageIfNeeded(18f)
                val checked = record.checklistStates[item] == true
                val mark = if (checked) "[✓]" else "[ ]"
                canvas.drawText("$mark  $item", margin + 4f, y, bodyPaint)
                y += 16f
            }
            y += 10f

            if (!record.observations.isNullOrBlank()) {
                newPageIfNeeded(44f)
                canvas.drawText("OBSERVACIONES", margin, y, headerPaint)
                y += 16f
                record.observations.chunked(88).forEach { chunk ->
                    newPageIfNeeded(16f)
                    canvas.drawText(chunk, margin + 4f, y, bodyPaint)
                    y += 14f
                }
                y += 16f
            }

            newPageIfNeeded(70f)
            y += 24f
            canvas.drawLine(margin, y, margin + 210f, y, linePaint)
            canvas.drawLine(pageWidth - margin - 210f, y, pageWidth - margin, y, linePaint)
            y += 14f
            val sigState = if (record.signatureConfirmed) "Firmado digitalmente" else "Pendiente de firma"
            canvas.drawText("Elaboró: ${record.preparedBy} ($sigState)", margin, y, labelPaint)
            canvas.drawText("Autorizó / Revisó", pageWidth - margin - 210f, y, labelPaint)

            pdf.finishPage(page)
            val baos = ByteArrayOutputStream()
            pdf.writeTo(baos)
            pdf.close()

            persistAndPrepareShare(context, fileName, "application/pdf", baos.toByteArray())
        }
    }

    internal fun persistAndPrepareShare(
        context: Context,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): ExportResult {
        // Save cache copy for FileProvider sharing
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val shareFile = File(exportDir, fileName)
        shareFile.writeBytes(bytes)
        val shareUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            shareFile
        )

        // Save public copy in Descargas/GrupoEvasoft via zero-permission MediaStore (API 29+)
        val displayPath = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(
                    MediaStore.Downloads.RELATIVE_PATH,
                    "${Environment.DIRECTORY_DOWNLOADS}/GrupoEvasoft"
                )
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(bytes)
                }
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
            }
            "Descargas/GrupoEvasoft/$fileName"
        } else {
            val appDir = File(
                context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),
                "GrupoEvasoft"
            ).apply { mkdirs() }
            File(appDir, fileName).writeBytes(bytes)
            "Android/data/${context.packageName}/files/Download/GrupoEvasoft/$fileName"
        }

        return ExportResult(
            fileName = fileName,
            displayPath = displayPath,
            shareUri = shareUri,
            mimeType = mimeType
        )
    }

    fun launchShareIntent(context: Context, result: ExportResult) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = result.mimeType
            putExtra(Intent.EXTRA_STREAM, result.shareUri)
            putExtra(Intent.EXTRA_SUBJECT, "Reporte Grupo Evasoft")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Compartir reporte de Grupo Evasoft")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }
}
