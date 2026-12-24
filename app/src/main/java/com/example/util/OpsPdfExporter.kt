package com.example.util

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.example.data.CashPreliminaryCard
import com.example.data.CedisOrder
import com.example.data.DailyValuesCut
import com.example.data.DefaultOrgCatalog
import com.example.data.PeriodFinancialSummary
import com.example.data.SalesChannel
import com.example.data.ShiftChecklist
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object OpsPdfExporter {

    private fun slug(): String = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
    private fun mxn(value: Double): String = NumberFormat.getCurrencyInstance(Locale("es", "MX")).format(value)

    private fun titlePaint() = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(15, 45, 76); textSize = 17f; isFakeBoldText = true
    }

    private fun sectionPaint() = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(13, 148, 136); textSize = 11.5f; isFakeBoldText = true
    }

    private fun boldPaint() = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(15, 23, 42); textSize = 9.5f; isFakeBoldText = true
    }

    private fun bodyPaint() = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(30, 41, 59); textSize = 9f
    }

    private fun subtlePaint() = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(100, 116, 139); textSize = 8.5f
    }

    private fun linePaint() = Paint().apply {
        color = Color.rgb(203, 213, 225); strokeWidth = 1f
    }

    suspend fun exportDailyValuesCutPdf(
        context: Context,
        cut: DailyValuesCut,
        unitName: String
    ): Result<ExportResult> = withContext(Dispatchers.IO) {
        runCatching {
            val pdf = PdfDocument()
            val w = 595; val h = 842; val m = 36f
            var pNum = 1
            var page = pdf.startPage(PdfDocument.PageInfo.Builder(w, h, pNum).create())
            var c = page.canvas
            var y = 44f
            fun ensure(need: Float) {
                if (y + need > h - 42f) {
                    pdf.finishPage(page); pNum++
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(w, h, pNum).create())
                    c = page.canvas; y = 44f
                }
            }

            val tP = titlePaint(); val sP = sectionPaint(); val bP = boldPaint()
            val rP = bodyPaint(); val subP = subtlePaint(); val lP = linePaint()

            c.drawText("CORTE DE VALORES DIARIOS — ${unitName.uppercase()}", m, y, tP); y += 16f
            c.drawText("Folio: ${cut.folioCode}   |   Fecha: ${cut.date}   |   Turno: ${cut.shift}", m, y, subP); y += 10f
            c.drawLine(m, y, w - m, y, lP); y += 18f

            c.drawText("1. DESGLOSE DE VENTAS POR TIENDA Y CANAL", m, y, sP); y += 15f
            c.drawText("Tienda", m, y, bP)
            c.drawText("Uber", m + 125f, y, bP)
            c.drawText("DiDi", m + 195f, y, bP)
            c.drawText("Rappi", m + 260f, y, bP)
            c.drawText("DiDi Ef.", m + 325f, y, bP)
            c.drawText("Física", m + 395f, y, bP)
            c.drawText("Total", m + 460f, y, bP)
            y += 12f; c.drawLine(m, y, w - m, y, lP); y += 12f

            cut.storeSales.forEach { (store, chMap) ->
                ensure(16f)
                val uber = chMap[SalesChannel.UBER.name] ?: 0.0
                val didi = chMap[SalesChannel.DIDI_VOUCHER.name] ?: 0.0
                val rappi = chMap[SalesChannel.RAPPI.name] ?: 0.0
                val didiCash = chMap[SalesChannel.DIDI_EFECTIVO.name] ?: 0.0
                val phys = chMap[SalesChannel.VENTA_FISICA.name] ?: 0.0
                val rowTotal = uber + didi + rappi + didiCash + phys
                c.drawText(store.take(18), m, y, rP)
                c.drawText(mxn(uber), m + 125f, y, rP)
                c.drawText(mxn(didi), m + 195f, y, rP)
                c.drawText(mxn(rappi), m + 260f, y, rP)
                c.drawText(mxn(didiCash), m + 325f, y, rP)
                c.drawText(mxn(phys), m + 395f, y, rP)
                c.drawText(mxn(rowTotal), m + 460f, y, bP)
                y += 14f
            }
            y += 8f; c.drawLine(m, y, w - m, y, lP); y += 18f

            c.drawText("2. RESUMEN CONSOLIDADO", m, y, sP); y += 14f
            c.drawText("Voucher digital (Uber + DiDi Food + Rappi): ${mxn(cut.digitalVoucherTotal)}", m, y, rP); y += 13f
            c.drawText("DiDi Efectivo: ${mxn(cut.didiCashTotal)}   |   Venta Física: ${mxn(cut.physicalSaleTotal)}", m, y, rP); y += 13f
            c.drawText("GRAN TOTAL VENTA DIARIA: ${mxn(cut.grossSalesTotal)}", m, y, bP); y += 18f

            c.drawText("3. VALORES RECIBIDOS EN SUCURSAL", m, y, sP); y += 14f
            c.drawText("Efectivo físico: ${mxn(cut.cashPhysicalReceived)}   |   Transferencia: ${mxn(cut.bankTransferReceived)}   |   TPV: ${mxn(cut.terminalCardReceived)}", m, y, rP); y += 13f
            c.drawText("TOTAL VALORES RECIBIDOS: ${mxn(cut.valuesReceivedInBranch)}", m, y, bP); y += 18f

            c.drawText("4. CONTROL DE GASTOS POR PROVEEDOR", m, y, sP); y += 14f
            DefaultOrgCatalog.expenseSuppliers.forEach { sup ->
                val entry = cut.supplierExpenses[sup]
                val amt = (entry?.get("amount") as? Number)?.toDouble() ?: 0.0
                val concept = (entry?.get("concept") as? String).orEmpty()
                val ticket = if (entry?.get("hasTicket") == true) "Sí" else "No"
                if (amt > 0.0 || concept.isNotBlank()) {
                    ensure(16f)
                    c.drawText("${sup.take(18)}  |  ${concept.take(36)}  |  Ticket: $ticket  |  ${mxn(amt)}", m, y, rP)
                    y += 14f
                }
            }
            c.drawText("TOTAL GASTOS DEL DÍA: ${mxn(cut.expensesTotal)}", m, y + 4f, bP); y += 36f

            ensure(54f)
            c.drawLine(m, y, m + 210f, y, lP)
            c.drawLine(w - m - 210f, y, w - m, y, lP)
            y += 12f
            c.drawText("Entrega: ${cut.deliveredBy}", m, y, bP)
            c.drawText("Recibe: ${cut.receivedBy}", w - m - 210f, y, bP)

            pdf.finishPage(page)
            val baos = ByteArrayOutputStream()
            pdf.writeTo(baos); pdf.close()
            ReportExporter.persistAndPrepareShare(context, "CorteValores_${cut.folioCode}_${slug()}.pdf", "application/pdf", baos.toByteArray())
        }
    }

    suspend fun exportPreliminaryCutPdf(
        context: Context,
        card: CashPreliminaryCard,
        unitName: String
    ): Result<ExportResult> = withContext(Dispatchers.IO) {
        runCatching {
            val pdf = PdfDocument()
            val w = 595; val h = 842; val m = 40f
            val page = pdf.startPage(PdfDocument.PageInfo.Builder(w, h, 1).create())
            val c = page.canvas
            var y = 48f
            val tP = titlePaint(); val sP = sectionPaint(); val bP = boldPaint()
            val rP = bodyPaint(); val subP = subtlePaint(); val lP = linePaint()

            c.drawText("TARJETA DE CORTE DE CAJA — ${unitName.uppercase()}", m, y, tP); y += 16f
            c.drawText("Folio: ${card.folioCode}   |   Fecha: ${card.date}   |   Turno: ${card.shift}", m, y, subP); y += 12f
            c.drawLine(m, y, w - m, y, lP); y += 20f

            c.drawText("1. APERTURA DE CAJA", m, y, sP); y += 15f
            c.drawText("Efectivo inicial de caja: ${mxn(card.openingCash)}", m, y, bP); y += 22f

            c.drawText("2. ÚLTIMO NÚMERO DE PEDIDO POR TIENDA Y CANAL", m, y, sP); y += 15f
            c.drawText("TIENDA", m, y, bP)
            c.drawText("UBER", m + 160f, y, bP)
            c.drawText("DIDI FOOD", m + 250f, y, bP)
            c.drawText("RAPPI", m + 350f, y, bP)
            c.drawText("VENTA FÍSICA", m + 430f, y, bP)
            y += 10f; c.drawLine(m, y, w - m, y, lP); y += 14f

            card.lastOrderNumbers.forEach { (store, chMap) ->
                c.drawText(store.take(22), m, y, rP)
                c.drawText("#${chMap[SalesChannel.UBER.name].orEmpty().ifBlank { "—" }}", m + 160f, y, rP)
                c.drawText("#${chMap[SalesChannel.DIDI_VOUCHER.name].orEmpty().ifBlank { "—" }}", m + 250f, y, rP)
                c.drawText("#${chMap[SalesChannel.RAPPI.name].orEmpty().ifBlank { "—" }}", m + 350f, y, rP)
                c.drawText("#${chMap[SalesChannel.VENTA_FISICA.name].orEmpty().ifBlank { "—" }}", m + 430f, y, rP)
                y += 16f
            }

            y += 16f
            c.drawText("3. CIERRE DE EFECTIVO", m, y, sP); y += 15f
            c.drawText("Efectivo entregado a fin de turno: ${mxn(card.closingCashDelivered)}", m, y, bP); y += 16f
            if (!card.withdrawalsNotes.isNullOrBlank()) {
                c.drawText("Observaciones / Retiros: ${card.withdrawalsNotes.take(90)}", m, y, rP); y += 16f
            }

            y += 40f
            c.drawLine(m, y, m + 200f, y, lP)
            c.drawLine(w - m - 200f, y, w - m, y, lP)
            y += 14f
            c.drawText("Entrega: ${card.deliveredBy}", m, y, bP)
            c.drawText("Recibe: ${card.receivedBy}", w - m - 200f, y, bP)

            pdf.finishPage(page)
            val baos = ByteArrayOutputStream()
            pdf.writeTo(baos); pdf.close()
            ReportExporter.persistAndPrepareShare(context, "Preliminar_${card.folioCode}_${slug()}.pdf", "application/pdf", baos.toByteArray())
        }
    }

    suspend fun exportCedisOrderPdf(
        context: Context,
        order: CedisOrder,
        unitName: String
    ): Result<ExportResult> = withContext(Dispatchers.IO) {
        runCatching {
            val pdf = PdfDocument()
            val w = 595; val h = 842; val m = 36f
            var pNum = 1
            var page = pdf.startPage(PdfDocument.PageInfo.Builder(w, h, pNum).create())
            var c = page.canvas
            var y = 44f
            fun ensure(need: Float) {
                if (y + need > h - 42f) {
                    pdf.finishPage(page); pNum++
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(w, h, pNum).create())
                    c = page.canvas; y = 44f
                }
            }
            val tP = titlePaint(); val sP = sectionPaint(); val bP = boldPaint()
            val rP = bodyPaint(); val subP = subtlePaint(); val lP = linePaint()

            c.drawText("PEDIDO A CEDIS POR PROVEEDOR — ${unitName.uppercase()}", m, y, tP); y += 16f
            c.drawText("Folio: ${order.folioCode}  |  Solicitud: ${order.requestDate}  |  Entrega: ${order.deliveryDate.ifBlank { "Por confirmar" }}  |  Estado: ${order.parsedStatus.label}", m, y, subP); y += 10f
            c.drawLine(m, y, w - m, y, lP); y += 16f

            DefaultOrgCatalog.cedisCatalogBySupplier.forEach { (supplier, products) ->
                val activeRows = products.mapNotNull { prod ->
                    val key = "$supplier::$prod"
                    val vals = order.items[key] ?: return@mapNotNull null
                    val ex = vals["existencia"] ?: 0.0
                    val pe = vals["pedido"] ?: 0.0
                    val me = vals["merma"] ?: 0.0
                    if (ex > 0 || pe > 0 || me > 0) Triple(prod, ex, Pair(pe, me)) else null
                }
                if (activeRows.isNotEmpty()) {
                    ensure(36f)
                    c.drawText("PROVEEDOR: $supplier", m, y, sP); y += 13f
                    c.drawText("Insumo / Producto", m, y, bP)
                    c.drawText("Exist.", m + 280f, y, bP)
                    c.drawText("Pedido", m + 360f, y, bP)
                    c.drawText("Mermas", m + 440f, y, bP)
                    y += 12f
                    activeRows.forEach { (prod, ex, peMe) ->
                        ensure(14f)
                        c.drawText(prod.take(38), m, y, rP)
                        c.drawText("%.1f".format(ex), m + 280f, y, rP)
                        c.drawText("%.1f".format(peMe.first), m + 360f, y, bP)
                        c.drawText("%.1f".format(peMe.second), m + 440f, y, rP)
                        y += 13f
                    }
                    y += 8f
                }
            }

            if (order.extraordinaryItems.isNotEmpty()) {
                ensure(36f)
                c.drawText("INSUMOS EXTRAORDINARIOS", m, y, sP); y += 14f
                order.extraordinaryItems.forEach { row ->
                    ensure(14f)
                    c.drawText("${row["description"].orEmpty().take(42)}  |  Ex: ${row["existencia"]}  Ped: ${row["pedido"]}  Merma: ${row["merma"]}", m, y, rP)
                    y += 13f
                }
                y += 8f
            }

            if (order.estimatedTotalCost > 0.0) {
                ensure(20f)
                c.drawText("Costo estimado de producción CEDIS: ${mxn(order.estimatedTotalCost)}", m, y, bP); y += 16f
            }
            if (!order.observations.isNullOrBlank()) {
                ensure(30f)
                c.drawText("Observaciones / Justificación de mermas: ${order.observations.take(110)}", m, y, rP); y += 20f
            }

            ensure(56f); y += 20f
            c.drawLine(m, y, m + 150f, y, lP)
            c.drawLine(m + 185f, y, m + 335f, y, lP)
            c.drawLine(m + 370f, y, w - m, y, lP)
            y += 12f
            c.drawText("Solicita: ${order.requestedBy.take(20)}", m, y, subP)
            c.drawText("Firma: ${order.reviewedBy.take(20)}", m + 185f, y, subP)
            c.drawText("Autoriza: ${order.authorizedBy.take(20)}", m + 370f, y, subP)

            pdf.finishPage(page)
            val baos = ByteArrayOutputStream()
            pdf.writeTo(baos); pdf.close()
            ReportExporter.persistAndPrepareShare(context, "PedidoCEDIS_${order.folioCode}_${slug()}.pdf", "application/pdf", baos.toByteArray())
        }
    }

    suspend fun exportIncomeStatementPdf(
        context: Context,
        summary: PeriodFinancialSummary
    ): Result<ExportResult> = withContext(Dispatchers.IO) {
        runCatching {
            val pdf = PdfDocument()
            val w = 595; val h = 842; val m = 40f
            val page = pdf.startPage(PdfDocument.PageInfo.Builder(w, h, 1).create())
            val c = page.canvas
            var y = 48f
            val tP = titlePaint(); val sP = sectionPaint(); val bP = boldPaint()
            val rP = bodyPaint(); val subP = subtlePaint(); val lP = linePaint()

            c.drawText("ESTADO DE RESULTADOS — ${summary.period.label.uppercase()}", m, y, tP); y += 16f
            c.drawText("Unidad: ${summary.unitLabel}   |   Cortes: ${summary.cutsCount}   |   Pedidos CEDIS: ${summary.cedisOrdersCount}", m, y, subP); y += 12f
            c.drawLine(m, y, w - m, y, lP); y += 20f

            c.drawText("INGRESOS POR CANAL", m, y, sP); y += 15f
            summary.salesByChannel.forEach { (ch, amt) ->
                c.drawText("${ch.label}:", m, y, rP); c.drawText(mxn(amt), m + 250f, y, rP); y += 14f
            }
            c.drawText("VENTA BRUTA TOTAL:", m, y, bP); c.drawText(mxn(summary.grossSales), m + 250f, y, bP); y += 14f
            c.drawText("Meta del periodo (${"%.1f".format(summary.salesGoalAttainmentPct)}%):", m, y, subP); c.drawText(mxn(summary.salesGoal), m + 250f, y, subP); y += 14f
            c.drawText("Efectivo recibido (DiDi Ef. + Física):", m, y, bP); c.drawText(mxn(summary.cashReceived), m + 250f, y, bP); y += 22f

            c.drawText("VENTAS POR TIENDA / MARCA", m, y, sP); y += 15f
            summary.salesByStore.forEach { (store, amt) ->
                c.drawText(store, m, y, rP); c.drawText(mxn(amt), m + 250f, y, rP); y += 13f
            }
            y += 12f

            c.drawText("COSTOS, IMPUESTOS Y RESULTADO OPERATIVO", m, y, sP); y += 15f
            fun row(lbl: String, amt: Double, bold: Boolean = false) {
                val p = if (bold) bP else rP
                c.drawText(lbl, m, y, p); c.drawText(mxn(amt), m + 250f, y, p); y += 14f
            }
            row("Impuesto Apps (Uber/Rappi/DiDi):", summary.appTaxPayable)
            row("Compras diarias en sucursal:", summary.dailyPurchasesCost)
            row("Pedidos a CEDIS:", summary.cedisCost)
            row("Costo total de producción (${"%.1f".format(summary.productionCostPct)}%):", summary.totalProductionCost, true)
            row("Servicios reales:", summary.servicesCost)
            row("Renta real:", summary.rentCost)
            row("Costos indirectos:", summary.indirectCost)
            row("Nómina:", summary.payrollCost)
            row("Comida de personal:", summary.staffFoodCost)
            c.drawLine(m, y - 6f, w - m, y - 6f, lP); y += 8f
            row("UTILIDAD OPERATIVA ESTIMADA:", summary.estimatedOperatingProfit, true)
            y += 16f
            c.drawText("KPIs Calidad — Calificación prom.: ${"%.2f".format(summary.avgAppRating)}★   |   Reclamos: ${summary.totalComplaints} / ${summary.maxComplaintsGoal} máx.", m, y, subP)

            pdf.finishPage(page)
            val baos = ByteArrayOutputStream()
            pdf.writeTo(baos); pdf.close()
            ReportExporter.persistAndPrepareShare(context, "EstadoResultados_${summary.period.label}_${slug()}.pdf", "application/pdf", baos.toByteArray())
        }
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var current = ""
        for (w in words) {
            val candidate = if (current.isEmpty()) w else "$current $w"
            if (paint.measureText(candidate) <= maxWidth) {
                current = candidate
            } else {
                if (current.isNotEmpty()) lines.add(current)
                current = w
            }
        }
        if (current.isNotEmpty()) lines.add(current)
        return lines
    }

    suspend fun exportShiftChecklistPdf(
        context: Context,
        checklist: ShiftChecklist,
        unitName: String
    ): Result<ExportResult> = withContext(Dispatchers.IO) {
        runCatching {
            val tmpl = checklist.parsedType.template
            val pdf = PdfDocument()
            val w = 595; val h = 842; val m = 34f
            val contentW = w - m * 2
            var pNum = 1
            var page = pdf.startPage(PdfDocument.PageInfo.Builder(w, h, pNum).create())
            var c = page.canvas
            var y = 40f

            val olive = Color.rgb(74, 93, 47)
            val softBg = Color.rgb(244, 245, 240)
            val headerBgPaint = Paint().apply { color = olive }
            val badgePaint = Paint().apply { color = olive }
            val calloutBgPaint = Paint().apply { color = softBg }
            val whiteTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 15f; isFakeBoldText = true }
            val whiteSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(235, 240, 226); textSize = 8.5f }
            val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 8f; isFakeBoldText = true }
            val sP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = olive; textSize = 9.5f; isFakeBoldText = true }
            val bP = boldPaint()
            val rP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(30, 41, 59); textSize = 8.5f }
            val detP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(90, 102, 114); textSize = 7.8f }
            val lP = linePaint()

            fun ensure(need: Float) {
                if (y + need > h - 42f) {
                    c.drawText("Mercadito de Sabores • ${tmpl.title} • Página $pNum", m, h - 22f, detP)
                    pdf.finishPage(page); pNum++
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(w, h, pNum).create())
                    c = page.canvas; y = 38f
                }
            }

            // Header banner
            c.drawRoundRect(m, y, w - m, y + 44f, 6f, 6f, headerBgPaint)
            c.drawText(tmpl.title.uppercase(), m + 12f, y + 20f, whiteTitlePaint)
            c.drawText("${tmpl.subtitle}   |   ${tmpl.schedule}", m + 12f, y + 34f, whiteSubPaint)
            y += 56f

            // Meta bar
            val dayPart = checklist.dayLabel?.takeIf { it.isNotBlank() }?.let { "   |   Día: $it" }.orEmpty()
            c.drawText("Unidad: $unitName   |   Fecha: ${checklist.date}$dayPart", m, y, bP); y += 13f
            c.drawText("${tmpl.responsibleFieldLabel}: ${checklist.completedBy}   |   Avance: ${checklist.doneCount} / ${tmpl.totalCount}", m, y, rP); y += 10f
            c.drawLine(m, y, w - m, y, lP); y += 14f

            tmpl.sections.forEach { sec ->
                ensure(36f)
                val bw = (badgeTextPaint.measureText(sec.timeBadge) + 14f).coerceAtLeast(48f)
                c.drawRoundRect(m, y - 9f, m + bw, y + 5f, 3f, 3f, badgePaint)
                c.drawText(sec.timeBadge, m + 7f, y + 1f, badgeTextPaint)
                c.drawText(sec.title, m + bw + 8f, y + 1f, sP)
                y += 14f
                if (!sec.subtitle.isNullOrBlank()) {
                    c.drawText(sec.subtitle, m + 4f, y, detP); y += 11f
                }

                var lastGroup: String? = null
                sec.items.forEach { item ->
                    if (item.subGroup != null && item.subGroup != lastGroup) {
                        ensure(16f)
                        lastGroup = item.subGroup
                        c.drawText(item.subGroup, m + 4f, y + 2f, sP)
                        y += 12f
                    }
                    val checked = checklist.isItemChecked(item)
                    val mark = if (checked) "[X]" else "[ ]"
                    val mainLines = wrapText(item.text, rP, contentW - 26f)
                    val detLines = if (!item.detail.isNullOrBlank()) wrapText(item.detail, detP, contentW - 26f) else emptyList()
                    ensure((mainLines.size * 11f) + (detLines.size * 9.5f) + 6f)
                    c.drawText(mark, m + 2f, y, bP)
                    mainLines.forEachIndexed { idx, line ->
                        c.drawText(line, m + 22f, y + idx * 10.5f, rP)
                    }
                    y += mainLines.size * 10.5f
                    detLines.forEach { line ->
                        c.drawText(line, m + 22f, y, detP)
                        y += 9.5f
                    }
                    y += 3f
                }
                y += 6f
                c.drawLine(m, y - 3f, w - m, y - 3f, lP)
                y += 8f
            }

            // Policy box
            if (!tmpl.policyTitle.isNullOrBlank() && !tmpl.policyText.isNullOrBlank()) {
                val pLines = wrapText(tmpl.policyText, rP, contentW - 20f)
                val boxH = 22f + pLines.size * 11f
                ensure(boxH + 12f)
                c.drawRoundRect(m, y, w - m, y + boxH, 5f, 5f, calloutBgPaint)
                c.drawText(tmpl.policyTitle, m + 10f, y + 13f, sP)
                pLines.forEachIndexed { i, ln -> c.drawText(ln, m + 10f, y + 25f + i * 11f, rP) }
                y += boxH + 14f
            }

            // Observations
            val obsText = checklist.notes?.takeIf { it.isNotBlank() } ?: "Sin observaciones registradas."
            val obsLines = wrapText(obsText, rP, contentW - 12f)
            ensure(26f + obsLines.size * 11f + 24f)
            c.drawText(tmpl.notesLabel.uppercase(), m, y, sP); y += 13f
            obsLines.forEach { ln -> c.drawText(ln, m + 4f, y, rP); y += 11f }
            y += 12f

            // Photo evidences if any
            if (checklist.evidencePhotos.isNotEmpty()) {
                ensure(110f)
                c.drawText("EVIDENCIAS FOTOGRÁFICAS (${checklist.evidencePhotos.size})", m, y, sP); y += 12f
                var px = m
                val thumb = 82f
                checklist.evidencePhotos.forEach { (label, b64) ->
                    val bmp = ImageCompressor.decodeBase64ToBitmap(b64)
                    if (bmp != null) {
                        if (px + thumb > w - m) {
                            px = m; y += thumb + 18f; ensure(thumb + 20f)
                        }
                        val dst = android.graphics.RectF(px, y, px + thumb, y + thumb)
                        c.drawBitmap(bmp, null, dst, null)
                        c.drawText(label.take(14), px, y + thumb + 10f, detP)
                        px += thumb + 10f
                    }
                }
                y += thumb + 22f
            }

            // Approval status note
            val statusLine = "Estatus de aprobación: ${checklist.parsedApprovalStatus.label}" +
                (checklist.approvedBy?.takeIf { it.isNotBlank() }?.let { " • Por: $it" }.orEmpty())
            ensure(68f)
            c.drawText(statusLine, m, y, bP); y += 22f

            // Signatures
            c.drawLine(m, y, m + 215f, y, lP)
            c.drawLine(w - m - 215f, y, w - m, y, lP)
            y += 12f
            c.drawText(tmpl.signLeftLabel, m, y, detP)
            c.drawText(tmpl.signRightLabel, w - m - 215f, y, detP)
            y += 11f
            c.drawText(checklist.completedBy, m, y, bP)
            c.drawText(checklist.reviewedBy?.takeIf { it.isNotBlank() } ?: "Pendiente de revisión", w - m - 215f, y, bP)

            c.drawText("Mercadito de Sabores • ${tmpl.title} • Página $pNum", m, h - 22f, detP)
            pdf.finishPage(page)
            val baos = ByteArrayOutputStream()
            pdf.writeTo(baos); pdf.close()
            ReportExporter.persistAndPrepareShare(context, "Checklist_${checklist.parsedType.label}_${checklist.date}_${slug()}.pdf", "application/pdf", baos.toByteArray())
        }
    }
}
