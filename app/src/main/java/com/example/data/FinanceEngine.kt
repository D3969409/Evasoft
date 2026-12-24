package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class PeriodFinancialSummary(
    val period: ReportPeriod,
    val unitLabel: String,
    val grossSales: Double,
    val digitalVoucherSales: Double,
    val didiCashSales: Double,
    val physicalSales: Double,
    val salesByChannel: Map<SalesChannel, Double>,
    val salesByStore: Map<String, Double>,
    val appTaxPayable: Double, // strictly on Uber + Rappi + DiDi
    val cashReceived: Double,
    val dailyPurchasesCost: Double,
    val cedisCost: Double,
    val totalProductionCost: Double,
    val productionCostPct: Double,
    val servicesCost: Double,
    val rentCost: Double,
    val indirectCost: Double,
    val payrollCost: Double,
    val staffFoodCost: Double,
    val estimatedOperatingProfit: Double,
    val salesGoal: Double,
    val targetProdCostPct: Double,
    val targetIndirectPct: Double,
    val targetRentPct: Double,
    val targetStaffFoodPct: Double,
    val targetPayrollPct: Double,
    val avgAppRating: Double,
    val totalComplaints: Int,
    val maxComplaintsGoal: Int,
    val cutsCount: Int,
    val cedisOrdersCount: Int
) {
    val salesGoalAttainmentPct: Double
        get() = if (salesGoal <= 0.0) 0.0 else (grossSales / salesGoal) * 100.0
}

object FinanceEngine {
    private val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun todayStr(): String = fmt.format(Date())

    fun isDateInPeriod(dateStr: String, period: ReportPeriod, referenceDate: String = todayStr()): Boolean {
        val ref = runCatching { fmt.parse(referenceDate) }.getOrNull() ?: Date()
        val parsed = runCatching { fmt.parse(dateStr) }.getOrNull() ?: return false
        val calRef = Calendar.getInstance().apply { time = ref }
        val calDoc = Calendar.getInstance().apply { time = parsed }
        return when (period) {
            ReportPeriod.DIARIO ->
                calRef.get(Calendar.YEAR) == calDoc.get(Calendar.YEAR) &&
                    calRef.get(Calendar.DAY_OF_YEAR) == calDoc.get(Calendar.DAY_OF_YEAR)
            ReportPeriod.SEMANAL -> {
                calRef.firstDayOfWeek = Calendar.MONDAY
                calDoc.firstDayOfWeek = Calendar.MONDAY
                calRef.get(Calendar.YEAR) == calDoc.get(Calendar.YEAR) &&
                    calRef.get(Calendar.WEEK_OF_YEAR) == calDoc.get(Calendar.WEEK_OF_YEAR)
            }
            ReportPeriod.MENSUAL ->
                calRef.get(Calendar.YEAR) == calDoc.get(Calendar.YEAR) &&
                    calRef.get(Calendar.MONTH) == calDoc.get(Calendar.MONTH)
        }
    }

    fun calculate(
        period: ReportPeriod,
        selectedUnitId: String,
        units: List<BusinessUnit>,
        dailyCuts: List<DailyValuesCut>,
        cedisOrders: List<CedisOrder>,
        operatingCosts: List<UnitOperatingCost>,
        attendanceRecords: List<AttendanceRecord>,
        referenceDate: String = todayStr()
    ): PeriodFinancialSummary {
        val unitMap = units.associateBy { it.id }
        val filteredUnits = if (selectedUnitId == DefaultOrgCatalog.ALL_UNITS_ID) units
        else listOfNotNull(unitMap[selectedUnitId])

        val cuts = dailyCuts.filter {
            (selectedUnitId == DefaultOrgCatalog.ALL_UNITS_ID || it.unitId == selectedUnitId) &&
                isDateInPeriod(it.date, period, referenceDate)
        }
        val orders = cedisOrders.filter {
            (selectedUnitId == DefaultOrgCatalog.ALL_UNITS_ID || it.unitId == selectedUnitId) &&
                isDateInPeriod(it.requestDate, period, referenceDate)
        }
        val costs = operatingCosts.filter {
            (selectedUnitId == DefaultOrgCatalog.ALL_UNITS_ID || it.unitId == selectedUnitId) &&
                isDateInPeriod(it.date, period, referenceDate)
        }
        val attendance = attendanceRecords.filter {
            (selectedUnitId == DefaultOrgCatalog.ALL_UNITS_ID || it.unitId == selectedUnitId) &&
                isDateInPeriod(it.date, period, referenceDate)
        }

        val salesByChannel = linkedMapOf<SalesChannel, Double>()
        SalesChannel.entries.forEach { ch -> salesByChannel[ch] = cuts.sumOf { it.channelTotal(ch) } }

        val salesByStore = linkedMapOf<String, Double>()
        cuts.forEach { cut ->
            cut.storeSales.forEach { (store, chMap) ->
                val sum = chMap.values.sum()
                salesByStore[store] = (salesByStore[store] ?: 0.0) + sum
            }
        }

        val grossSales = cuts.sumOf { it.grossSalesTotal }
        val voucherTotal = cuts.sumOf { it.digitalVoucherTotal }
        val didiCash = cuts.sumOf { it.didiCashTotal }
        val physicalSales = cuts.sumOf { it.physicalSaleTotal }
        val cashReceived = didiCash + physicalSales

        // Tax ONLY on Uber, Rappi, and DiDi (both voucher and DiDi efectivo) per unit's configured tax rate
        val taxPayable = cuts.sumOf { cut ->
            val taxRate = (unitMap[cut.unitId]?.appTaxPct ?: 11.0) / 100.0
            cut.digitalTaxableSales * taxRate
        }

        val dailyPurchases = cuts.sumOf { it.expensesTotal }
        val cedisCost = orders.sumOf { it.estimatedTotalCost }
        val totalProdCost = dailyPurchases + cedisCost
        val prodCostPct = if (grossSales <= 0.0) 0.0 else (totalProdCost / grossSales) * 100.0

        val servicesCost = costs.sumOf { it.servicesCost }
        val rentCost = costs.sumOf { it.rentCost }
        val indirectCost = costs.sumOf { it.indirectCost }
        val explicitPayroll = costs.sumOf { it.payrollCost }
        val attendancePayroll = attendance.sumOf { it.netDayPay }
        val payrollCost = if (explicitPayroll > 0.0) explicitPayroll else attendancePayroll
        val staffFoodCost = costs.sumOf { it.staffFoodCost }

        val operatingProfit = grossSales - taxPayable - totalProdCost - servicesCost - rentCost - indirectCost - payrollCost - staffFoodCost

        // Scale weekly sales goals to Diario (/7), Semanal (x1), Mensual (x4.33)
        val factor = when (period) {
            ReportPeriod.DIARIO -> 1.0 / 7.0
            ReportPeriod.SEMANAL -> 1.0
            ReportPeriod.MENSUAL -> 4.33
        }
        val salesGoal = filteredUnits.sumOf { it.weeklySalesGoal } * factor
        val avgProdTarget = if (filteredUnits.isEmpty()) 44.0 else filteredUnits.map { it.prodCostTargetPct }.average()
        val avgIndirectTarget = if (filteredUnits.isEmpty()) 3.2 else filteredUnits.map { it.indirectCostPct }.average()
        val avgRentTarget = if (filteredUnits.isEmpty()) 6.0 else filteredUnits.map { it.rentPct }.average()
        val avgStaffFoodTarget = if (filteredUnits.isEmpty()) 1.8 else filteredUnits.map { it.staffFoodPct }.average()
        val avgPayrollTarget = if (filteredUnits.isEmpty()) 15.0 else filteredUnits.map { it.payrollPct }.average()

        val ratedCuts = cuts.filter { it.appRatingAvg > 0.0 }
        val avgRating = if (ratedCuts.isEmpty()) 0.0 else ratedCuts.map { it.appRatingAvg }.average()
        val totalComplaints = cuts.sumOf { it.complaintsCount }
        val maxComplaintsBase = filteredUnits.sumOf { it.maxWeeklyComplaints }
        val maxComplaintsGoal = when (period) {
            ReportPeriod.DIARIO -> (maxComplaintsBase / 7.0).toInt().coerceAtLeast(1)
            ReportPeriod.SEMANAL -> maxComplaintsBase
            ReportPeriod.MENSUAL -> (maxComplaintsBase * 4.33).toInt()
        }

        val unitLabel = if (selectedUnitId == DefaultOrgCatalog.ALL_UNITS_ID) "Todas las unidades"
        else unitMap[selectedUnitId]?.name ?: DefaultOrgCatalog.unitName(selectedUnitId)

        return PeriodFinancialSummary(
            period = period,
            unitLabel = unitLabel,
            grossSales = grossSales,
            digitalVoucherSales = voucherTotal,
            didiCashSales = didiCash,
            physicalSales = physicalSales,
            salesByChannel = salesByChannel,
            salesByStore = salesByStore,
            appTaxPayable = taxPayable,
            cashReceived = cashReceived,
            dailyPurchasesCost = dailyPurchases,
            cedisCost = cedisCost,
            totalProductionCost = totalProdCost,
            productionCostPct = prodCostPct,
            servicesCost = servicesCost,
            rentCost = rentCost,
            indirectCost = indirectCost,
            payrollCost = payrollCost,
            staffFoodCost = staffFoodCost,
            estimatedOperatingProfit = operatingProfit,
            salesGoal = salesGoal,
            targetProdCostPct = avgProdTarget,
            targetIndirectPct = avgIndirectTarget,
            targetRentPct = avgRentTarget,
            targetStaffFoodPct = avgStaffFoodTarget,
            targetPayrollPct = avgPayrollTarget,
            avgAppRating = avgRating,
            totalComplaints = totalComplaints,
            maxComplaintsGoal = maxComplaintsGoal,
            cutsCount = cuts.size,
            cedisOrdersCount = orders.size
        )
    }
}
