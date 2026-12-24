package com.example.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class WorkplaceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    private val workspaceRef get() = db.collection("workspaces").document(WORKSPACE_DOC_ID)
    private val formRecordsCol get() = workspaceRef.collection("formRecords")
    private val learningModulesCol get() = workspaceRef.collection("learningModules")
    private val learningProgressCol get() = workspaceRef.collection("learningProgress")

    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Inicia sesión con Google primero.")

    private fun currentEmail(): String =
        auth.currentUser?.email?.trim()?.lowercase().orEmpty()

    private fun todayDateString(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    // --- Real-time Observers ---
    fun observeFormRecords(): Flow<List<FormRecord>> = callbackFlow {
        val reg: ListenerRegistration = formRecordsCol
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, formRecordsCol.path)
                    close(error)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(FormRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeLearningModules(): Flow<List<LearningModule>> = callbackFlow {
        val reg: ListenerRegistration = learningModulesCol
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, learningModulesCol.path)
                    close(error)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(LearningModule::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeLearningProgress(isSuperAdmin: Boolean, uid: String): Flow<List<LearningProgress>> = callbackFlow {
        val query = if (isSuperAdmin) {
            learningProgressCol
        } else {
            learningProgressCol.whereEqualTo("userId", uid)
        }
        val reg: ListenerRegistration = query.addSnapshotListener { snap, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.LIST, learningProgressCol.path)
                close(error)
                return@addSnapshotListener
            }
            val list = snap?.documents?.mapNotNull { doc ->
                doc.toObject(LearningProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }.orEmpty()
            trySend(list)
        }
        awaitClose { reg.remove() }
    }

    // --- Form Records CRUD ---
    suspend fun saveFormRecord(
        existingId: String?,
        templateType: FormTemplateType,
        existingFolioCode: String?,
        title: String,
        department: String,
        preparedBy: String,
        recordDate: String,
        status: FormStatus,
        fields: Map<String, String>,
        checklistStates: Map<String, Boolean>,
        observations: String?,
        signatureConfirmed: Boolean
    ): Result<Unit> {
        var path = formRecordsCol.path
        return try {
            val uid = requireUid()
            val cleanTitle = title.trim().take(140)
            val cleanDept = department.trim().take(60)
            val cleanPrepared = preparedBy.trim().take(100)
            val cleanDate = recordDate.trim().ifEmpty { todayDateString() }.take(30)
            val cleanObs = observations?.trim()?.takeIf { it.isNotEmpty() }?.take(1000)
            require(cleanTitle.length >= 2 && cleanDept.isNotEmpty() && cleanPrepared.length >= 2) {
                "Completa el título, área y responsable del formato."
            }
            val cleanFields = fields.entries
                .take(20)
                .associate { (k, v) -> k.take(60) to v.trim().take(400) }
            val cleanChecklist = checklistStates.entries
                .take(25)
                .associate { (k, v) -> k.take(120) to v }

            val ts = FieldValue.serverTimestamp()
            if (existingId.isNullOrBlank()) {
                val docRef = formRecordsCol.document(UUID.randomUUID().toString())
                path = docRef.path
                val year = SimpleDateFormat("yyyy", Locale.US).format(Date())
                val code = existingFolioCode?.trim()?.takeIf { it.length in 2..40 }
                    ?: "${templateType.codePrefix}-$year-${(1000..9999).random()}"
                val payload = mutableMapOf<String, Any>(
                    "templateType" to templateType.name,
                    "folioCode" to code,
                    "title" to cleanTitle,
                    "department" to cleanDept,
                    "preparedBy" to cleanPrepared,
                    "recordDate" to cleanDate,
                    "status" to status.name,
                    "fields" to cleanFields,
                    "checklistStates" to cleanChecklist,
                    "signatureConfirmed" to signatureConfirmed,
                    "createdBy" to uid,
                    "createdAt" to ts,
                    "updatedAt" to ts
                )
                if (cleanObs != null) payload["observations"] = cleanObs
                docRef.set(payload).await()
            } else {
                val docRef = formRecordsCol.document(existingId)
                path = docRef.path
                val updates = mutableMapOf<String, Any>(
                    "title" to cleanTitle,
                    "department" to cleanDept,
                    "preparedBy" to cleanPrepared,
                    "recordDate" to cleanDate,
                    "status" to status.name,
                    "fields" to cleanFields,
                    "checklistStates" to cleanChecklist,
                    "signatureConfirmed" to signatureConfirmed,
                    "updatedAt" to ts
                )
                updates["observations"] = cleanObs ?: FieldValue.delete()
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateFormStatus(formId: String, status: FormStatus): Result<Unit> {
        val docRef = formRecordsCol.document(formId)
        return try {
            docRef.update(mapOf("status" to status.name, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteFormRecord(formId: String): Result<Unit> {
        val docRef = formRecordsCol.document(formId)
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

    // --- Learning Modules (Super Admin mutates; all authorized members read) ---
    suspend fun saveLearningModule(
        existingId: String?,
        title: String,
        category: LearningCategory,
        level: LearningLevel,
        durationMinutes: Int,
        summary: String,
        steps: List<String>,
        keyPoints: List<String>,
        quizQuestion: String,
        quizOptions: List<String>,
        quizCorrectIndex: Int
    ): Result<Unit> {
        var path = learningModulesCol.path
        return try {
            val uid = requireUid()
            val cleanTitle = title.trim().take(140)
            val cleanSummary = summary.trim().take(400)
            val cleanSteps = steps.map { it.trim().take(400) }.filter { it.isNotEmpty() }.take(20)
            val cleanKeys = keyPoints.map { it.trim().take(240) }.filter { it.isNotEmpty() }.take(15)
            val cleanQuestion = quizQuestion.trim().take(240)
            val cleanOptions = quizOptions.map { it.trim().take(180) }.filter { it.isNotEmpty() }.take(5)
            require(cleanTitle.length >= 2 && cleanSummary.length >= 2 && cleanSteps.isNotEmpty()) {
                "Completa el título, resumen y al menos un paso."
            }
            require(cleanQuestion.length >= 4 && cleanOptions.size >= 2) {
                "La evaluación necesita una pregunta y al menos 2 opciones."
            }
            val safeCorrectIdx = quizCorrectIndex.coerceIn(0, cleanOptions.lastIndex)
            val safeDuration = durationMinutes.coerceIn(1, 300)
            val ts = FieldValue.serverTimestamp()

            if (existingId.isNullOrBlank()) {
                val docRef = learningModulesCol.document(UUID.randomUUID().toString())
                path = docRef.path
                docRef.set(
                    mapOf(
                        "title" to cleanTitle,
                        "category" to category.name,
                        "level" to level.name,
                        "durationMinutes" to safeDuration,
                        "summary" to cleanSummary,
                        "steps" to cleanSteps,
                        "keyPoints" to cleanKeys,
                        "quizQuestion" to cleanQuestion,
                        "quizOptions" to cleanOptions,
                        "quizCorrectIndex" to safeCorrectIdx,
                        "createdBy" to uid,
                        "createdAt" to ts,
                        "updatedAt" to ts
                    )
                ).await()
            } else {
                val docRef = learningModulesCol.document(existingId)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "title" to cleanTitle,
                        "category" to category.name,
                        "level" to level.name,
                        "durationMinutes" to safeDuration,
                        "summary" to cleanSummary,
                        "steps" to cleanSteps,
                        "keyPoints" to cleanKeys,
                        "quizQuestion" to cleanQuestion,
                        "quizOptions" to cleanOptions,
                        "quizCorrectIndex" to safeCorrectIdx,
                        "updatedAt" to ts
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteLearningModule(moduleId: String): Result<Unit> {
        val docRef = learningModulesCol.document(moduleId)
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

    // --- Per-User Learning Progress ---
    suspend fun saveLearningProgress(
        moduleId: String,
        completed: Boolean,
        quizScore: Int
    ): Result<Unit> {
        var path = learningProgressCol.path
        return try {
            val uid = requireUid()
            val email = currentEmail()
            require(email.length >= 3) { "Correo no verificado." }
            val safeDocId = "${uid}_${moduleId}".replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
            val docRef = learningProgressCol.document(safeDocId)
            path = docRef.path
            val snap = docRef.get().await()
            val ts = FieldValue.serverTimestamp()
            val safeScore = quizScore.coerceIn(0, 100)
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "userEmail" to email,
                        "moduleId" to moduleId,
                        "completed" to completed,
                        "quizScore" to safeScore,
                        "createdAt" to ts,
                        "updatedAt" to ts
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "completed" to completed,
                        "quizScore" to safeScore,
                        "updatedAt" to ts
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Idempotent Workplace Seed (Super Admin only) ---
    suspend fun autoSeedWorkplaceIfEmpty(): Result<Unit> {
        return try {
            val formsEmpty = formRecordsCol.limit(1).get().await().isEmpty
            val modulesEmpty = learningModulesCol.limit(1).get().await().isEmpty
            val hasNom251 = !modulesEmpty && learningModulesCol.document("seed_mod_nom251_1").get().await().exists()
            if (formsEmpty || modulesEmpty || !hasNom251) {
                seedWorkplaceContent()
            } else {
                Result.success(Unit)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, formRecordsCol.path)
            Result.failure(e)
        }
    }

    suspend fun seedWorkplaceContent(): Result<Unit> {
        return try {
            val uid = requireUid()
            val existingFormIds = formRecordsCol.get().await().documents.mapTo(hashSetOf()) { it.id }
            val existingModIds = learningModulesCol.get().await().documents.mapTo(hashSetOf()) { it.id }
            val batch = db.batch()
            val ts = FieldValue.serverTimestamp()
            val today = todayDateString()
            var writes = 0

            // Sample operational form records
            val seedForms = listOf(
                Triple("seed_fmt_1", FormTemplateType.CHECKLIST_APERTURA, "Apertura sucursal Matriz Tuxtla") to mapOf(
                    "sede" to "Matriz Tuxtla",
                    "tipoControl" to "Apertura",
                    "responsableTurno" to "Carlos Méndez Ruiz",
                    "hallazgos" to "Sin novedades, sistemas en línea."
                ),
                Triple("seed_fmt_2", FormTemplateType.ORDEN_SERVICIO, "Mantenimiento estación caja 2") to mapOf(
                    "clienteArea" to "Operaciones",
                    "equipoSistema" to "Terminal POS y lector",
                    "fallaReportada" to "Impresora térmica intermitente",
                    "solucionAplicada" to "Limpieza de cabezal y cable USB nuevo"
                ),
                Triple("seed_fmt_3", FormTemplateType.VIATICOS, "Comisión visita sucursal Tapachula") to mapOf(
                    "destino" to "Tapachula",
                    "motivo" to "Revisión operativa y respaldo",
                    "montoEstimado" to "2850.00",
                    "metodoPago" to "Transferencia corporativa"
                ),
                Triple("seed_fmt_4", FormTemplateType.MINUTA_REUNION, "Minuta semanal de coordinación") to mapOf(
                    "temaPrincipal" to "Avance metas Q4 y folios",
                    "asistentes" to "Dirección, Operaciones, Soporte TI",
                    "acuerdos" to "Cerrar auditoría documental antes del viernes.",
                    "proximaReunion" to "Lunes 09:30"
                )
            )
            seedForms.forEachIndexed { idx, (triple, fields) ->
                val (docId, template, title) = triple
                if (docId !in existingFormIds) {
                    val checks = template.defaultChecklistItems.associateWith { idx != 2 || it != template.defaultChecklistItems.last() }
                    batch.set(
                        formRecordsCol.document(docId),
                        mapOf(
                            "templateType" to template.name,
                            "folioCode" to "${template.codePrefix}-2026-${101 + idx}",
                            "title" to title,
                            "department" to if (idx == 1) "Soporte TI" else if (idx == 2) "Administración" else "Operaciones",
                            "preparedBy" to if (idx == 1) "Jorge Herrera Cruz" else if (idx == 2) "Mariana Torres Vega" else "Carlos Méndez Ruiz",
                            "recordDate" to today,
                            "status" to if (idx == 0) FormStatus.APROBADO.name else if (idx == 2) FormStatus.ENVIADO.name else FormStatus.BORRADOR.name,
                            "fields" to fields,
                            "checklistStates" to checks,
                            "observations" to "Formato inicial de referencia para el entorno de trabajo de Grupo Evasoft.",
                            "signatureConfirmed" to (idx != 3),
                            "createdBy" to uid,
                            "createdAt" to ts,
                            "updatedAt" to ts
                        )
                    )
                    writes++
                }
            }

            // 6 Workplace Learning & SOP Modules
            val seedModules = listOf(
                mapOf(
                    "id" to "seed_mod_induccion",
                    "title" to "Inducción y Cultura Grupo Evasoft",
                    "category" to LearningCategory.INDUCCION.name,
                    "level" to LearningLevel.BASICO.name,
                    "durationMinutes" to 12,
                    "summary" to "Conoce cómo funciona nuestro entorno de trabajo digital, roles, comunicación y estándares de servicio.",
                    "steps" to listOf(
                        "Ingresa siempre con tu cuenta de Google previamente autorizada por el Súper Administrador.",
                        "Revisa el tablero de Inicio al arrancar turno para ver folios pendientes, metas y formatos.",
                        "Mantén actualizados los estados de tus registros para que todo el equipo vea avances en tiempo real.",
                        "Ante dudas operativas, documenta los detalles en una Minuta o Folio y escala al responsable de área."
                    ),
                    "keyPoints" to listOf(
                        "Acceso protegido mediante lista blanca de correos",
                        "Sincronización automática en tiempo real con Firebase",
                        "Respeto a los procesos y horarios de cierre"
                    ),
                    "quizQuestion" to "¿Qué requisito debe cumplir un empleado para entrar a la app?",
                    "quizOptions" to listOf(
                        "Usar cualquier correo personal sin registro",
                        "Tener su correo de Google activo en la base de empleados",
                        "Compartir la cuenta del administrador"
                    ),
                    "quizCorrectIndex" to 1
                ),
                mapOf(
                    "id" to "seed_mod_folios",
                    "title" to "Gestión de Folios y Evidencias",
                    "category" to LearningCategory.OPERACIONES.name,
                    "level" to LearningLevel.BASICO.name,
                    "durationMinutes" to 15,
                    "summary" to "Aprende a registrar folios operativos completos con fotografía nítida, monto correcto y seguimiento de aprobación.",
                    "steps" to listOf(
                        "Abre la pestaña Folios y pulsa el botón + para crear un registro nuevo.",
                        "Escribe un título descriptivo, selecciona el área correcta y asigna al responsable.",
                        "Adjunta evidencia fotográfica legible (la app comprime automáticamente la imagen).",
                        "Cambia el estado a En revisión cuando la documentación esté completa para validación."
                    ),
                    "keyPoints" to listOf(
                        "Fotos bien iluminadas y enfocadas en tickets o evidencias",
                        "Montos capturados en MXN con decimales exactos",
                        "Solo el Súper Administrador puede eliminar folios"
                    ),
                    "quizQuestion" to "¿Por qué se debe actualizar el estado de un folio a 'En revisión'?",
                    "quizOptions" to listOf(
                        "Para borrarlo automáticamente",
                        "Para avisar que la evidencia está lista para validación",
                        "Para ocultar el monto"
                    ),
                    "quizCorrectIndex" to 1
                ),
                mapOf(
                    "id" to "seed_mod_formatos",
                    "title" to "Uso de Formatos y Exportación PDF",
                    "category" to LearningCategory.FORMATOS.name,
                    "level" to LearningLevel.BASICO.name,
                    "durationMinutes" to 14,
                    "summary" to "Domina las 6 plantillas oficiales (Viáticos, Orden de Servicio, Bitácora, Checklist, Equipo y Minuta).",
                    "steps" to listOf(
                        "Desde Formatos, elige la plantilla adecuada según tu actividad laboral.",
                        "Llena todos los campos requeridos y marca los puntos de verificación del checklist.",
                        "Activa la confirmación de firma del responsable antes de enviar.",
                        "Usa el botón PDF para generar la hoja imprimible y compartirla por WhatsApp o correo."
                    ),
                    "keyPoints" to listOf(
                        "Cada formato recibe un código único consecutivo",
                        "Los PDFs se guardan en Descargas/GrupoEvasoft",
                        "Las observaciones ayudan en auditorías posteriores"
                    ),
                    "quizQuestion" to "¿Dónde se guardan los reportes y formatos exportados en PDF?",
                    "quizOptions" to listOf(
                        "Solo en memoria temporal",
                        "En la carpeta Descargas/GrupoEvasoft",
                        "En una red externa sin permiso"
                    ),
                    "quizCorrectIndex" to 1
                ),
                mapOf(
                    "id" to "seed_mod_seguridad",
                    "title" to "Seguridad de Accesos y Datos",
                    "category" to LearningCategory.SEGURIDAD.name,
                    "level" to LearningLevel.INTERMEDIO.name,
                    "durationMinutes" to 10,
                    "summary" to "Buenas prácticas para proteger las cuentas corporativas, equipos asignados y la información interna.",
                    "steps" to listOf(
                        "Nunca compartas tu sesión de Google ni prestes tu dispositivo desbloqueado.",
                        "Cierra sesión si utilizas un equipo compartido en sucursal.",
                        "Reporta inmediatamente la pérdida de cualquier activo registrado en Entrega de Equipo.",
                        "Verifica que las bajas de personal sean notificadas para suspender su acceso al instante."
                    ),
                    "keyPoints" to listOf(
                        "Al desactivar un empleado, pierde acceso de inmediato",
                        "Todos los cambios quedan vinculados al usuario creador",
                        "Prohibido enviar datos sensibles fuera de canales oficiales"
                    ),
                    "quizQuestion" to "¿Qué ocurre en la nube cuando el Súper Admin suspende a un empleado?",
                    "quizOptions" to listOf(
                        "Sigue entrando por 30 días",
                        "Pierde acceso inmediatamente a los datos de la empresa",
                        "Se borran todos sus folios históricos"
                    ),
                    "quizCorrectIndex" to 1
                ),
                mapOf(
                    "id" to "seed_mod_soporte",
                    "title" to "Protocolo de Soporte Técnico TI",
                    "category" to LearningCategory.SOPORTE_TI.name,
                    "level" to LearningLevel.INTERMEDIO.name,
                    "durationMinutes" to 18,
                    "summary" to "Estándar paso a paso para diagnosticar incidencias, respaldar información y documentar Órdenes de Servicio.",
                    "steps" to listOf(
                        "Registra la falla reportada con el equipo/serie exacto y la prioridad operativa.",
                        "Realiza respaldo preventivo antes de reinstalar software o reemplazar componentes.",
                        "Ejecuta pruebas completas de conectividad, impresión y acceso al sistema.",
                        "Cierra la Orden de Servicio con solución aplicada y conformidad del área."
                    ),
                    "keyPoints" to listOf(
                        "Respaldo antes de cualquier intervención crítica",
                        "Documentar número de serie y refacciones usadas",
                        "Cumplir el SLA objetivo del departamento"
                    ),
                    "quizQuestion" to "¿Qué paso es obligatorio antes de intervenir un equipo con datos operativos?",
                    "quizOptions" to listOf(
                        "Formatear de inmediato",
                        "Verificar o realizar respaldo de información",
                        "Desactivar la red de toda la oficina"
                    ),
                    "quizCorrectIndex" to 1
                ),
                mapOf(
                    "id" to "seed_mod_calidad",
                    "title" to "Calidad, Metas KPI y Cierre Semanal",
                    "category" to LearningCategory.CALIDAD.name,
                    "level" to LearningLevel.AVANZADO.name,
                    "durationMinutes" to 16,
                    "summary" to "Cómo alinear tu operación diaria con los KPIs corporativos y preparar el corte semanal sin retrasos.",
                    "steps" to listOf(
                        "Consulta tus metas activas en la sección Metas y actualiza el avance con datos reales.",
                        "Revisa que no queden bitácoras o checklists en estado Borrador al cierre de jornada.",
                        "Documenta los acuerdos de mejora en una Minuta de Reunión.",
                        "Exporta el resumen global CSV/PDF desde Nube para el reporte de Dirección."
                    ),
                    "keyPoints" to listOf(
                        "Cero formatos en borrador al cerrar semana",
                        "Seguimiento transparente con el equipo",
                        "Mejora continua basada en evidencia"
                    ),
                    "quizQuestion" to "¿Qué archivo se recomienda exportar desde Nube para análisis en Excel?",
                    "quizOptions" to listOf(
                        "Archivo CSV",
                        "Imagen JPG",
                        "Archivo APK"
                    ),
                    "quizCorrectIndex" to 0
                ),
                // --- NOM-251-SSA1-2009 Official Food Safety Courses ---
                mapOf(
                    "id" to "seed_mod_nom251_1",
                    "title" to "NOM-251: Higiene Personal y Lavado de Manos",
                    "category" to LearningCategory.NOM_251.name,
                    "level" to LearningLevel.BASICO.name,
                    "durationMinutes" to 12,
                    "summary" to "Requisitos obligatorios de presentación, salud y técnica correcta de lavado de manos en cocina.",
                    "steps" to listOf(
                        "Preséntate con uniforme limpio, cofia o red cubriendo totalmente el cabello, uñas cortas y sin esmalte ni joyería.",
                        "Retira relojes, anillos y pulseras antes de ingresar a la zona de preparación de alimentos.",
                        "Lava tus manos con agua potable y jabón líquido durante al menos 20 segundos: palmas, dorsos, entre dedos y muñecas.",
                        "Seca con toalla desechable y aplica gel antibacterial; repite después de ir al baño, manipular crudos, basura o celular."
                    ),
                    "keyPoints" to listOf(
                        "Prohibido comer, fumar o usar celular en línea de cocina",
                        "Reportar heridas, gripe o malestar estomacal al Jefe de Cocina",
                        "Usar guantes desechables nunca sustituye el lavado de manos"
                    ),
                    "quizQuestion" to "¿Cuál es la duración mínima recomendada para tallar las manos según la NOM-251?",
                    "quizOptions" to listOf(
                        "5 segundos solo con agua",
                        "20 segundos con agua y jabón líquido",
                        "No hace falta si usas guantes"
                    ),
                    "quizCorrectIndex" to 1
                ),
                mapOf(
                    "id" to "seed_mod_nom251_2",
                    "title" to "NOM-251: Control de Temperaturas Seguras",
                    "category" to LearningCategory.NOM_251.name,
                    "level" to LearningLevel.BASICO.name,
                    "durationMinutes" to 15,
                    "summary" to "Prevención de bacterias controlando refrigeración, congelación, cocción y la zona de peligro.",
                    "steps" to listOf(
                        "Mantén refrigeradores a 4 °C o menos y verifica termómetros en apertura, intermedio y cierre.",
                        "Mantén congeladores a -18 °C o menos; descongela siempre en refrigeración, nunca a temperatura ambiente.",
                        "Evita dejar alimentos en la Zona de Peligro (4 °C a 60 °C) por más de 2 horas.",
                        "Cocina carnes a temperatura interna segura: aves >= 74 °C, res/molida >= 71 °C y pescados >= 63 °C."
                    ),
                    "keyPoints" to listOf(
                        "Alimentos calientes listos para servicio deben mantenerse >= 60 °C",
                        "Registrar lecturas de temperatura en el checklist de turno",
                        "Enfriar salsas y caldos rápido antes de refrigerar"
                    ),
                    "quizQuestion" to "¿Cuál es la temperatura máxima segura para equipos de refrigeración?",
                    "quizOptions" to listOf(
                        "4 °C o menos",
                        "12 °C",
                        "20 °C temperatura ambiente"
                    ),
                    "quizCorrectIndex" to 0
                ),
                mapOf(
                    "id" to "seed_mod_nom251_3",
                    "title" to "NOM-251: Sistema PEPS y Almacenamiento",
                    "category" to LearningCategory.NOM_251.name,
                    "level" to LearningLevel.BASICO.name,
                    "durationMinutes" to 12,
                    "summary" to "Acomodo correcto de almacén seco y cámaras frías usando Primeras Entradas, Primeras Salidas.",
                    "steps" to listOf(
                        "Etiqueta cada insumo abierto o porcionado con nombre del producto, fecha de elaboración/apertura y caducidad.",
                        "Acomoda lo más próximo a caducar al frente para garantizar rotación PEPS y cero mermas.",
                        "Coloca insumos en anaqueles mínimo a 15 cm del piso y separados de paredes para ventilación y limpieza.",
                        "En refrigeración, coloca alimentos listos para comer ARRIBA y carnes crudas siempre ABAJO en recipientes cerrados."
                    ),
                    "keyPoints" to listOf(
                        "Nunca almacenar químicos junto a alimentos o empaques",
                        "Retirar cartón corrugado antes de meter insumos a cámara fría",
                        "Desechar inmediatamente productos vencidos o con envase dañado"
                    ),
                    "quizQuestion" to "¿En qué nivel del refrigerador deben guardarse las carnes crudas?",
                    "quizOptions" to listOf(
                        "Arriba de las verduras y postres",
                        "En la parte inferior en recipientes cerrados",
                        "En la puerta sin tapa"
                    ),
                    "quizCorrectIndex" to 1
                ),
                mapOf(
                    "id" to "seed_mod_nom251_4",
                    "title" to "NOM-251: Prevención de Contaminación Cruzada",
                    "category" to LearningCategory.NOM_251.name,
                    "level" to LearningLevel.INTERMEDIO.name,
                    "durationMinutes" to 14,
                    "summary" to "Uso de código de colores en tablas/cuchillos y separación estricta entre crudos y cocidos.",
                    "steps" to listOf(
                        "Utiliza tablas y cuchillos exclusivos por grupo: Rojo (carnes rojas), Amarillo (aves), Azul (mariscos), Verde (frutas/verduras) y Blanco (pan/lácteos).",
                        "Lava, enjuaga y sanitiza mesas de trabajo y utensilios al cambiar de alimento o mínimo cada 4 horas.",
                        "Usa utensilios distintos para manipular alimento crudo y alimento ya cocido.",
                        "Desinfecta frutas y verduras con agua potable y solución desinfectante según dosificación del fabricante."
                    ),
                    "keyPoints" to listOf(
                        "No usar el mismo trapo para limpiar plancha, mesas y manos",
                        "Mantener recipientes de basura con tapa y bolsa cerrada",
                        "Proteger aderezos y toppings en insertos con tapa"
                    ),
                    "quizQuestion" to "¿Qué color de tabla corresponde a aves crudas (pollo/alitas)?",
                    "quizOptions" to listOf(
                        "Verde",
                        "Amarillo",
                        "Blanco"
                    ),
                    "quizCorrectIndex" to 1
                ),
                mapOf(
                    "id" to "seed_mod_nom251_5",
                    "title" to "NOM-251: Limpieza y Sanitización de Cocina",
                    "category" to LearningCategory.NOM_251.name,
                    "level" to LearningLevel.INTERMEDIO.name,
                    "durationMinutes" to 14,
                    "summary" to "Diferencia entre lavar y desinfectar equipos industriales: plancha, freidora, salamandra y pisos.",
                    "steps" to listOf(
                        "Retira restos sólidos de comida antes de aplicar detergente.",
                        "Lava y talla con agua limpia y detergente autorizado superficies de contacto con alimentos.",
                        "Enjuaga con agua potable hasta eliminar por completo espuma y residuos.",
                        "Aplica solución sanitizante (cloro diluido o yodo autorizado) respetando el tiempo de contacto y deja secar al aire."
                    ),
                    "keyPoints" to listOf(
                        "Lavar no es lo mismo que sanitizar",
                        "Pisos, paredes y drenajes deben limpiarse al cierre diario",
                        "Mantener productos de limpieza etiquetados y en bodega aparte"
                    ),
                    "quizQuestion" to "¿Cuál es el orden correcto para sanitizar una mesa de trabajo?",
                    "quizOptions" to listOf(
                        "Sanitizar -> Enjuagar -> Tallar",
                        "Retirar restos -> Lavar -> Enjuagar -> Sanitizar",
                        "Solo pasar un trapo húmedo"
                    ),
                    "quizCorrectIndex" to 1
                ),
                mapOf(
                    "id" to "seed_mod_nom251_6",
                    "title" to "NOM-251: Control de Plagas y Manejo de Residuos",
                    "category" to LearningCategory.NOM_251.name,
                    "level" to LearningLevel.AVANZADO.name,
                    "durationMinutes" to 10,
                    "summary" to "Prevención de fauna nociva, sellado de accesos, drenajes y manejo higiénico de basura en Dark Kitchen.",
                    "steps" to listOf(
                        "Mantén coladeras con rejilla limpia, cortinas hawaianas cerradas y puertas sin rendijas.",
                        "No dejes grasa acumulada en campanas, freidoras ni detrás de congeladores o refrigeradores.",
                        "Retira la basura cuando llegue al 75% de capacidad; nunca arrastres bolsas rotas por la zona de cocina.",
                        "Conserva la bitácora y certificado vigente de fumigación disponible para visitas de supervisión y COFEPRIS."
                    ),
                    "keyPoints" to listOf(
                        "Reportar cualquier señal de plaga el mismo día a Gerencia",
                        "Lavar y desinfectar botes de basura al cierre de turno",
                        "Cero comida descubierta fuera de servicio"
                    ),
                    "quizQuestion" to "¿Cuándo debe retirarse la bolsa de basura de la estación de cocina?",
                    "quizOptions" to listOf(
                        "Hasta que se desborde al día siguiente",
                        "Al llegar al 75% de capacidad o al cierre de turno",
                        "Una vez por semana"
                    ),
                    "quizCorrectIndex" to 1
                ),
                // --- Starter Recetarios Module (Ready for Dirección / Gerencia to populate with official recipes) ---
                mapOf(
                    "id" to "seed_mod_recetarios_base",
                    "title" to "Recetarios Oficiales (Espacio listo para cargar)",
                    "category" to LearningCategory.RECETARIOS.name,
                    "level" to LearningLevel.BASICO.name,
                    "durationMinutes" to 8,
                    "summary" to "Esta categoría está preparada para que Dirección y Gerencia publiquen las recetas estándar de Box Burguer, Vital Box, Wings Box, Kitchen Box, Nori Box, Pasta Mía y Sal & Sur.",
                    "steps" to listOf(
                        "Pulsa el botón + en esta pantalla para publicar una nueva receta estándar.",
                        "Selecciona la categoría 'Recetarios' y especifica el gramaje, ingredientes y paso a paso de montaje.",
                        "Incluye temperatura de cocción, tiempos de producción y tipo de empaque en los puntos clave.",
                        "Todo el equipo de Jefatura y Cocina podrá consultarla y completar su evaluación al instante."
                    ),
                    "keyPoints" to listOf(
                        "Estandarización de porciones para cuidar el costo de producción",
                        "Presentación y montaje consistentes en apps de delivery",
                        "Reducción de reclamos y calificaciones arriba de 4.6★"
                    ),
                    "quizQuestion" to "¿Por qué es clave seguir el gramaje exacto del recetario?",
                    "quizOptions" to listOf(
                        "Solo por estética",
                        "Para garantizar sabor uniforme y cumplir la meta de costo de producción",
                        "No influye en la operación"
                    ),
                    "quizCorrectIndex" to 1
                )
            )

            seedModules.forEach { mod ->
                val docId = mod["id"] as String
                if (docId !in existingModIds) {
                    batch.set(
                        learningModulesCol.document(docId),
                        mapOf(
                            "title" to mod["title"]!!,
                            "category" to mod["category"]!!,
                            "level" to mod["level"]!!,
                            "durationMinutes" to mod["durationMinutes"]!!,
                            "summary" to mod["summary"]!!,
                            "steps" to mod["steps"]!!,
                            "keyPoints" to mod["keyPoints"]!!,
                            "quizQuestion" to mod["quizQuestion"]!!,
                            "quizOptions" to mod["quizOptions"]!!,
                            "quizCorrectIndex" to mod["quizCorrectIndex"]!!,
                            "createdBy" to uid,
                            "createdAt" to ts,
                            "updatedAt" to ts
                        )
                    )
                    writes++
                }
            }

            if (writes > 0) {
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, workspaceRef.path)
            Result.failure(e)
        }
    }
}
