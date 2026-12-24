package com.example.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class OpsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    private val workspaceRef get() = db.collection("workspaces").document(WORKSPACE_DOC_ID)
    private val unitsCol get() = workspaceRef.collection("businessUnits")
    private val dailyCutsCol get() = workspaceRef.collection("dailyCuts")
    private val preliminaryCutsCol get() = workspaceRef.collection("preliminaryCuts")
    private val cedisOrdersCol get() = workspaceRef.collection("cedisOrders")
    private val unitCostsCol get() = workspaceRef.collection("unitCosts")
    private val shiftChecklistsCol get() = workspaceRef.collection("shiftChecklists")
    private val supervisionVisitsCol get() = workspaceRef.collection("supervisionVisits")
    private val attendanceCol get() = workspaceRef.collection("attendanceRecords")
    private val staffCreditsCol get() = workspaceRef.collection("staffCredits")
    private val workTasksCol get() = workspaceRef.collection("workTasks")

    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Inicia sesión con Google primero.")

    private fun todayStr(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private inline fun <reified T : Any> observeList(
        query: com.google.firebase.firestore.Query,
        path: String,
        crossinline sortKey: (T) -> String
    ): Flow<List<T>> = callbackFlow {
        val reg: ListenerRegistration = query.addSnapshotListener { snap, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.LIST, path)
                close(error)
                return@addSnapshotListener
            }
            val list = snap?.documents?.mapNotNull { doc ->
                doc.toObject(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }.orEmpty().sortedByDescending { sortKey(it) }
            trySend(list)
        }
        awaitClose { reg.remove() }
    }

    // --- Real-time Observers (unit-scoped when !canSeeAllUnits to match Firestore rules) ---
    fun observeBusinessUnits(): Flow<List<BusinessUnit>> = callbackFlow {
        val reg = unitsCol.addSnapshotListener { snap, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.LIST, unitsCol.path)
                close(error)
                return@addSnapshotListener
            }
            val loaded = snap?.documents?.mapNotNull { doc ->
                doc.toObject(BusinessUnit::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }.orEmpty()
            val merged = if (loaded.isEmpty()) DefaultOrgCatalog.defaultUnits else {
                val order = DefaultOrgCatalog.defaultUnits.map { it.id }
                loaded.sortedBy { u -> order.indexOf(u.id).takeIf { it >= 0 } ?: 99 }
            }
            trySend(merged)
        }
        awaitClose { reg.remove() }
    }

    fun observeDailyCuts(canSeeAllUnits: Boolean, unitId: String): Flow<List<DailyValuesCut>> {
        val q = if (canSeeAllUnits) dailyCutsCol else dailyCutsCol.whereEqualTo("unitId", unitId)
        return observeList(q, dailyCutsCol.path) { "${it.date}_${it.createdAt?.seconds ?: 0}" }
    }

    fun observePreliminaryCuts(canSeeAllUnits: Boolean, unitId: String): Flow<List<CashPreliminaryCard>> {
        val q = if (canSeeAllUnits) preliminaryCutsCol else preliminaryCutsCol.whereEqualTo("unitId", unitId)
        return observeList(q, preliminaryCutsCol.path) { "${it.date}_${it.createdAt?.seconds ?: 0}" }
    }

    fun observeCedisOrders(canSeeAllUnits: Boolean, unitId: String): Flow<List<CedisOrder>> {
        val q = if (canSeeAllUnits) cedisOrdersCol else cedisOrdersCol.whereEqualTo("unitId", unitId)
        return observeList(q, cedisOrdersCol.path) { "${it.requestDate}_${it.createdAt?.seconds ?: 0}" }
    }

    fun observeOperatingCosts(): Flow<List<UnitOperatingCost>> =
        observeList(unitCostsCol, unitCostsCol.path) { "${it.date}_${it.createdAt?.seconds ?: 0}" }

    fun observeShiftChecklists(canSeeAllUnits: Boolean, unitId: String): Flow<List<ShiftChecklist>> {
        val q = if (canSeeAllUnits) shiftChecklistsCol else shiftChecklistsCol.whereEqualTo("unitId", unitId)
        return observeList(q, shiftChecklistsCol.path) { "${it.date}_${it.createdAt?.seconds ?: 0}" }
    }

    fun observeSupervisionVisits(): Flow<List<SupervisionVisit>> =
        observeList(supervisionVisitsCol, supervisionVisitsCol.path) { "${it.date}_${it.createdAt?.seconds ?: 0}" }

    fun observeAttendanceRecords(canSeeAllUnits: Boolean, unitId: String): Flow<List<AttendanceRecord>> {
        val q = if (canSeeAllUnits) attendanceCol else attendanceCol.whereEqualTo("unitId", unitId)
        return observeList(q, attendanceCol.path) { "${it.date}_${it.employeeName}" }
    }

    fun observeStaffCredits(): Flow<List<StaffCredit>> =
        observeList(staffCreditsCol, staffCreditsCol.path) { "${it.date}_${it.createdAt?.seconds ?: 0}" }

    fun observeWorkTasks(canSeeAllUnits: Boolean, unitId: String): Flow<List<WorkTask>> {
        val q = if (canSeeAllUnits) workTasksCol else workTasksCol.whereEqualTo("unitId", unitId)
        return observeList(q, workTasksCol.path) { "${it.dueDate}_${it.createdAt?.seconds ?: 0}" }
    }

    // --- Idempotent Business Units Seed (Dirección only) ---
    suspend fun autoSeedBusinessUnitsIfEmpty(): Result<Unit> {
        return try {
            val existingIds = unitsCol.get().await().documents.mapTo(hashSetOf()) { it.id }
            val batch = db.batch()
            val ts = FieldValue.serverTimestamp()
            var writes = 0
            DefaultOrgCatalog.defaultUnits.forEach { u ->
                if (u.id !in existingIds) {
                    batch.set(
                        unitsCol.document(u.id),
                        mapOf(
                            "name" to u.name,
                            "shortName" to u.shortName,
                            "weeklySalesGoal" to u.weeklySalesGoal,
                            "prodCostTargetPct" to u.prodCostTargetPct,
                            "appTaxPct" to u.appTaxPct,
                            "indirectCostPct" to u.indirectCostPct,
                            "rentPct" to u.rentPct,
                            "staffFoodPct" to u.staffFoodPct,
                            "payrollPct" to u.payrollPct,
                            "minAppRating" to u.minAppRating,
                            "maxWeeklyComplaints" to u.maxWeeklyComplaints,
                            "hasAppChannels" to u.hasAppChannels,
                            "stores" to u.stores,
                            "active" to true,
                            "createdAt" to ts,
                            "updatedAt" to ts
                        )
                    )
                    writes++
                }
            }
            if (writes > 0) batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, unitsCol.path)
            Result.failure(e)
        }
    }

    suspend fun updateBusinessUnit(unit: BusinessUnit): Result<Unit> {
        val docRef = unitsCol.document(unit.id)
        return try {
            val snap = docRef.get().await()
            val ts = FieldValue.serverTimestamp()
            val payload = mutableMapOf<String, Any>(
                "name" to unit.name.trim().take(80),
                "shortName" to unit.shortName.trim().take(40),
                "weeklySalesGoal" to unit.weeklySalesGoal.coerceAtLeast(0.0),
                "prodCostTargetPct" to unit.prodCostTargetPct.coerceIn(0.0, 100.0),
                "appTaxPct" to unit.appTaxPct.coerceIn(0.0, 100.0),
                "indirectCostPct" to unit.indirectCostPct.coerceIn(0.0, 100.0),
                "rentPct" to unit.rentPct.coerceIn(0.0, 100.0),
                "staffFoodPct" to unit.staffFoodPct.coerceIn(0.0, 100.0),
                "payrollPct" to unit.payrollPct.coerceIn(0.0, 100.0),
                "minAppRating" to unit.minAppRating.coerceIn(0.0, 5.0),
                "maxWeeklyComplaints" to unit.maxWeeklyComplaints.coerceIn(0, 1000),
                "hasAppChannels" to unit.hasAppChannels,
                "stores" to unit.stores.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(40),
                "active" to unit.active,
                "updatedAt" to ts
            )
            if (snap.exists()) {
                docRef.update(payload).await()
            } else {
                payload["createdAt"] = ts
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    // --- 1. Daily Values Cut (Corte del Día) ---
    suspend fun saveDailyCut(cut: DailyValuesCut): Result<Unit> {
        val docId = cut.id.ifBlank { UUID.randomUUID().toString() }
        val docRef = dailyCutsCol.document(docId)
        return try {
            val uid = requireUid()
            val ts = FieldValue.serverTimestamp()
            val folio = cut.folioCode.ifBlank { "CVD-${todayStr().replace("-", "")}-${(100..999).random()}" }
            val payload = mutableMapOf<String, Any>(
                "unitId" to cut.unitId,
                "folioCode" to folio.take(40),
                "date" to cut.date.ifBlank { todayStr() }.take(20),
                "shift" to cut.shift.ifBlank { "Completo" }.take(40),
                "storeSales" to cut.storeSales,
                "cashPhysicalReceived" to cut.cashPhysicalReceived.coerceAtLeast(0.0),
                "bankTransferReceived" to cut.bankTransferReceived.coerceAtLeast(0.0),
                "terminalCardReceived" to cut.terminalCardReceived.coerceAtLeast(0.0),
                "supplierExpenses" to cut.supplierExpenses,
                "appRatingAvg" to cut.appRatingAvg.coerceIn(0.0, 5.0),
                "complaintsCount" to cut.complaintsCount.coerceIn(0, 5000),
                "deliveredBy" to cut.deliveredBy.trim().take(100),
                "receivedBy" to cut.receivedBy.trim().take(100),
                "updatedAt" to ts
            )
            cut.notes?.trim()?.takeIf { it.isNotEmpty() }?.let { payload["notes"] = it.take(1000) }
            payload["approvalStatus"] = cut.parsedApprovalStatus.name
            cut.submittedBy?.trim()?.takeIf { it.isNotEmpty() }?.let { payload["submittedBy"] = it.take(100) }
            cut.approvedBy?.trim()?.takeIf { it.isNotEmpty() }?.let { payload["approvedBy"] = it.take(100) }
            cut.approvalNote?.trim()?.takeIf { it.isNotEmpty() }?.let { payload["approvalNote"] = it.take(500) }
            if (cut.id.isBlank()) {
                payload["createdBy"] = uid
                payload["createdAt"] = ts
                docRef.set(payload).await()
            } else {
                payload["createdBy"] = cut.createdBy.ifBlank { uid }
                payload["createdAt"] = cut.createdAt ?: ts
                docRef.update(payload.filterKeys { it != "unitId" && it != "createdBy" && it != "createdAt" }).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    // --- 2. Preliminary Cash Card (Tarjeta de Corte de Caja) ---
    suspend fun savePreliminaryCut(card: CashPreliminaryCard): Result<Unit> {
        val docId = card.id.ifBlank { UUID.randomUUID().toString() }
        val docRef = preliminaryCutsCol.document(docId)
        return try {
            val uid = requireUid()
            val ts = FieldValue.serverTimestamp()
            val folio = card.folioCode.ifBlank { "PRE-${todayStr().replace("-", "")}-${(100..999).random()}" }
            val payload = mutableMapOf<String, Any>(
                "unitId" to card.unitId,
                "folioCode" to folio.take(40),
                "date" to card.date.ifBlank { todayStr() }.take(20),
                "shift" to card.shift.ifBlank { "Matutino" }.take(40),
                "openingCash" to card.openingCash.coerceAtLeast(0.0),
                "lastOrderNumbers" to card.lastOrderNumbers,
                "closingCashDelivered" to card.closingCashDelivered.coerceAtLeast(0.0),
                "deliveredBy" to card.deliveredBy.trim().take(100),
                "receivedBy" to card.receivedBy.trim().take(100),
                "updatedAt" to ts
            )
            card.withdrawalsNotes?.trim()?.takeIf { it.isNotEmpty() }?.let { payload["withdrawalsNotes"] = it.take(1000) }
            payload["approvalStatus"] = card.parsedApprovalStatus.name
            card.submittedBy?.trim()?.takeIf { it.isNotEmpty() }?.let { payload["submittedBy"] = it.take(100) }
            card.approvedBy?.trim()?.takeIf { it.isNotEmpty() }?.let { payload["approvedBy"] = it.take(100) }
            card.approvalNote?.trim()?.takeIf { it.isNotEmpty() }?.let { payload["approvalNote"] = it.take(500) }
            if (card.id.isBlank()) {
                payload["createdBy"] = uid
                payload["createdAt"] = ts
                docRef.set(payload).await()
            } else {
                docRef.update(payload.filterKeys { it != "unitId" }).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    // --- 3. CEDIS Order ---
    suspend fun saveCedisOrder(order: CedisOrder): Result<Unit> {
        val docId = order.id.ifBlank { UUID.randomUUID().toString() }
        val docRef = cedisOrdersCol.document(docId)
        return try {
            val uid = requireUid()
            val ts = FieldValue.serverTimestamp()
            val folio = order.folioCode.ifBlank { "CED-${todayStr().replace("-", "")}-${(100..999).random()}" }
            val payload = mutableMapOf<String, Any>(
                "unitId" to order.unitId,
                "folioCode" to folio.take(40),
                "requestDate" to order.requestDate.ifBlank { todayStr() }.take(20),
                "deliveryDate" to order.deliveryDate.trim().take(20),
                "status" to order.parsedStatus.name,
                "items" to order.items,
                "extraordinaryItems" to order.extraordinaryItems.take(20),
                "estimatedTotalCost" to order.estimatedTotalCost.coerceAtLeast(0.0),
                "requestedBy" to order.requestedBy.trim().take(100),
                "reviewedBy" to order.reviewedBy.trim().take(100),
                "authorizedBy" to order.authorizedBy.trim().take(100),
                "updatedAt" to ts
            )
            order.observations?.trim()?.takeIf { it.isNotEmpty() }?.let { payload["observations"] = it.take(1500) }
            payload["approvalStatus"] = order.parsedApprovalStatus.name
            order.submittedBy?.trim()?.takeIf { it.isNotEmpty() }?.let { payload["submittedBy"] = it.take(100) }
            order.approvedBy?.trim()?.takeIf { it.isNotEmpty() }?.let { payload["approvedBy"] = it.take(100) }
            order.approvalNote?.trim()?.takeIf { it.isNotEmpty() }?.let { payload["approvalNote"] = it.take(500) }
            if (order.id.isBlank()) {
                payload["createdBy"] = uid
                payload["createdAt"] = ts
                docRef.set(payload).await()
            } else {
                docRef.update(payload.filterKeys { it != "unitId" }).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    // --- 4. Operating Costs (Dirección writes for P&L) ---
    suspend fun saveOperatingCost(cost: UnitOperatingCost): Result<Unit> {
        val docId = cost.id.ifBlank { UUID.randomUUID().toString() }
        val docRef = unitCostsCol.document(docId)
        return try {
            val uid = requireUid()
            val ts = FieldValue.serverTimestamp()
            val payload = mutableMapOf<String, Any>(
                "unitId" to cost.unitId,
                "date" to cost.date.ifBlank { todayStr() }.take(20),
                "servicesCost" to cost.servicesCost.coerceAtLeast(0.0),
                "rentCost" to cost.rentCost.coerceAtLeast(0.0),
                "indirectCost" to cost.indirectCost.coerceAtLeast(0.0),
                "payrollCost" to cost.payrollCost.coerceAtLeast(0.0),
                "staffFoodCost" to cost.staffFoodCost.coerceAtLeast(0.0),
                "updatedAt" to ts
            )
            cost.notes?.trim()?.takeIf { it.isNotEmpty() }?.let { payload["notes"] = it.take(1000) }
            if (cost.id.isBlank()) {
                payload["createdBy"] = uid
                payload["createdAt"] = ts
                docRef.set(payload).await()
            } else {
                docRef.update(payload.filterKeys { it != "unitId" }).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    // --- 5. Shift Checklists ---
    suspend fun saveShiftChecklist(checklist: ShiftChecklist): Result<Unit> {
        val docId = checklist.id.ifBlank { UUID.randomUUID().toString() }
        val docRef = shiftChecklistsCol.document(docId)
        return try {
            val uid = requireUid()
            val ts = FieldValue.serverTimestamp()
            val payload = mutableMapOf<String, Any>(
                "unitId" to checklist.unitId,
                "type" to checklist.parsedType.name,
                "date" to checklist.date.ifBlank { todayStr() }.take(20),
                "checkedItems" to checklist.checkedItems,
                "evidencePhotos" to checklist.evidencePhotos.entries.take(10).associate { (k, v) -> k.take(60) to v },
                "completedBy" to checklist.completedBy.trim().take(100),
                "approvalStatus" to checklist.parsedApprovalStatus.name,
                "updatedAt" to ts
            )
            checklist.notes?.trim()?.takeIf { it.isNotEmpty() }?.let { payload["notes"] = it.take(1000) }
            checklist.dayLabel?.trim()?.takeIf { it.isNotEmpty() }?.let { payload["dayLabel"] = it.take(30) }
            checklist.reviewedBy?.trim()?.takeIf { it.isNotEmpty() }?.let { payload["reviewedBy"] = it.take(100) }
            checklist.submittedBy?.trim()?.takeIf { it.isNotEmpty() }?.let { payload["submittedBy"] = it.take(100) }
            checklist.approvedBy?.trim()?.takeIf { it.isNotEmpty() }?.let { payload["approvedBy"] = it.take(100) }
            checklist.approvalNote?.trim()?.takeIf { it.isNotEmpty() }?.let { payload["approvalNote"] = it.take(500) }
            if (checklist.id.isBlank()) {
                payload["createdBy"] = uid
                payload["createdAt"] = ts
                docRef.set(payload).await()
            } else {
                docRef.update(payload.filterKeys { it != "unitId" }).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    // --- 6. Supervision Visits (Gerencia+) ---
    suspend fun saveSupervisionVisit(visit: SupervisionVisit): Result<Unit> {
        val docId = visit.id.ifBlank { UUID.randomUUID().toString() }
        val docRef = supervisionVisitsCol.document(docId)
        return try {
            val uid = requireUid()
            val ts = FieldValue.serverTimestamp()
            val allKeys = visit.equipmentList + DefaultOrgCatalog.defaultLocalAndQualityChecks
            val compliant = allKeys.count { visit.itemStatuses[it] == "CUMPLE" }
            val evaluated = allKeys.count { visit.itemStatuses[it] in listOf("CUMPLE", "NO_CUMPLE") }
            val score = if (evaluated == 0) 0 else ((compliant * 100) / evaluated).coerceIn(0, 100)
            val payload = mutableMapOf<String, Any>(
                "unitId" to visit.unitId,
                "date" to visit.date.ifBlank { todayStr() }.take(20),
                "supervisorName" to visit.supervisorName.trim().ifEmpty { "Supervisor" }.take(100),
                "equipmentList" to visit.equipmentList.take(50),
                "itemStatuses" to visit.itemStatuses,
                "itemNotes" to visit.itemNotes,
                "itemPhotos" to visit.itemPhotos,
                "overallScorePct" to score,
                "updatedAt" to ts
            )
            visit.summary?.trim()?.takeIf { it.isNotEmpty() }?.let { payload["summary"] = it.take(1500) }
            payload["approvalStatus"] = visit.parsedApprovalStatus.name
            visit.submittedBy?.trim()?.takeIf { it.isNotEmpty() }?.let { payload["submittedBy"] = it.take(100) }
            visit.approvedBy?.trim()?.takeIf { it.isNotEmpty() }?.let { payload["approvedBy"] = it.take(100) }
            visit.approvalNote?.trim()?.takeIf { it.isNotEmpty() }?.let { payload["approvalNote"] = it.take(500) }
            if (visit.id.isBlank()) {
                payload["createdBy"] = uid
                payload["createdAt"] = ts
                docRef.set(payload).await()
            } else {
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Unified Approval Workflow (Submit / Approve / Reject) ---
    suspend fun updateDocumentApproval(
        collectionName: String,
        docId: String,
        status: ApprovalStatus,
        actorName: String,
        note: String?
    ): Result<Unit> {
        val docRef = workspaceRef.collection(collectionName).document(docId)
        return try {
            val cleanActor = actorName.trim().ifBlank { "Usuario" }.take(100)
            val updates = mutableMapOf<String, Any>(
                "approvalStatus" to status.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            when (status) {
                ApprovalStatus.ENVIADO -> updates["submittedBy"] = cleanActor
                ApprovalStatus.APROBADO, ApprovalStatus.RECHAZADO -> updates["approvedBy"] = cleanActor
                ApprovalStatus.BORRADOR -> Unit
            }
            val cleanNote = note?.trim()?.takeIf { it.isNotEmpty() }?.take(500)
            if (cleanNote != null) {
                updates["approvalNote"] = cleanNote
            }
            // Keep legacy FormRecord status in sync for backwards compatibility
            if (collectionName == "formRecords") {
                updates["status"] = when (status) {
                    ApprovalStatus.BORRADOR -> FormStatus.BORRADOR.name
                    ApprovalStatus.ENVIADO -> FormStatus.ENVIADO.name
                    ApprovalStatus.APROBADO -> FormStatus.APROBADO.name
                    ApprovalStatus.RECHAZADO -> FormStatus.OBSERVADO.name
                }
            }
            // Keep CEDIS status aligned when approved
            if (collectionName == "cedisOrders" && status == ApprovalStatus.APROBADO) {
                updates["status"] = CedisOrderStatus.AUTORIZADO.name
                updates["authorizedBy"] = cleanActor
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- 7. Attendance & Pre-payroll ---
    suspend fun saveAttendance(record: AttendanceRecord): Result<Unit> {
        val docId = record.id.ifBlank { UUID.randomUUID().toString() }
        val docRef = attendanceCol.document(docId)
        return try {
            val uid = requireUid()
            val ts = FieldValue.serverTimestamp()
            val payload = mutableMapOf<String, Any>(
                "unitId" to record.unitId,
                "date" to record.date.ifBlank { todayStr() }.take(20),
                "employeeId" to record.employeeId.ifBlank { "manual_${UUID.randomUUID()}" }.take(128),
                "employeeName" to record.employeeName.trim().take(100),
                "jobPosition" to record.parsedPosition.name,
                "status" to record.parsedStatus.name,
                "dailyWage" to record.dailyWage.coerceAtLeast(0.0),
                "extraPay" to record.extraPay.coerceAtLeast(0.0),
                "deduction" to record.deduction.coerceAtLeast(0.0),
                "updatedAt" to ts
            )
            record.notes?.trim()?.takeIf { it.isNotEmpty() }?.let { payload["notes"] = it.take(500) }
            if (record.id.isBlank()) {
                payload["createdBy"] = uid
                payload["createdAt"] = ts
                docRef.set(payload).await()
            } else {
                docRef.update(payload.filterKeys { it != "unitId" }).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    // --- 8. Staff Credits & Consumptions (Gerencia+) ---
    suspend fun saveStaffCredit(credit: StaffCredit): Result<Unit> {
        val docId = credit.id.ifBlank { UUID.randomUUID().toString() }
        val docRef = staffCreditsCol.document(docId)
        return try {
            val uid = requireUid()
            val ts = FieldValue.serverTimestamp()
            val payload = mutableMapOf<String, Any>(
                "unitId" to credit.unitId,
                "date" to credit.date.ifBlank { todayStr() }.take(20),
                "employeeId" to credit.employeeId.ifBlank { "manual" }.take(128),
                "employeeName" to credit.employeeName.trim().take(100),
                "type" to credit.parsedType.name,
                "concept" to credit.concept.trim().take(160),
                "amount" to credit.amount.coerceAtLeast(0.0),
                "settled" to credit.settled,
                "updatedAt" to ts
            )
            if (credit.id.isBlank()) {
                payload["createdBy"] = uid
                payload["createdAt"] = ts
                docRef.set(payload).await()
            } else {
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    // --- 9. Work Tasks & Transfers (all roles scoped by unit) ---
    suspend fun saveWorkTask(task: WorkTask): Result<Unit> {
        val docId = task.id.ifBlank { UUID.randomUUID().toString() }
        val docRef = workTasksCol.document(docId)
        return try {
            val uid = requireUid()
            val ts = FieldValue.serverTimestamp()
            val cleanPhoto = task.evidencePhotoBase64?.takeIf { it.isNotBlank() }
            require(cleanPhoto == null || cleanPhoto.length <= 120_000) {
                "La foto de evidencia excede el límite permitido."
            }
            val payload = mutableMapOf<String, Any>(
                "unitId" to task.unitId,
                "title" to task.title.trim().take(140),
                "description" to task.description.trim().take(1000),
                "assignedBy" to task.assignedBy.trim().ifEmpty { "Equipo" }.take(100),
                "assignedTo" to task.assignedTo.trim().take(100),
                "dueDate" to task.dueDate.ifBlank { todayStr() }.take(20),
                "priority" to if (task.priority in listOf("ALTA", "MEDIA", "BAJA")) task.priority else "MEDIA",
                "status" to task.parsedStatus.name,
                "transferHistory" to task.transferHistory.take(30),
                "updatedAt" to ts
            )
            if (cleanPhoto != null) payload["evidencePhotoBase64"] = cleanPhoto
            task.completionNote?.trim()?.takeIf { it.isNotEmpty() }?.let { payload["completionNote"] = it.take(1000) }
            if (task.id.isBlank()) {
                payload["createdBy"] = uid
                payload["createdAt"] = ts
                docRef.set(payload).await()
            } else {
                docRef.update(payload.filterKeys { it != "unitId" }).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteWorkTask(taskId: String): Result<Unit> {
        val docRef = workTasksCol.document(taskId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }
}
