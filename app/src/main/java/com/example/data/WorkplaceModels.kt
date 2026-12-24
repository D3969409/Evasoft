package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

data class FormFieldSpec(
    val key: String,
    val label: String,
    val placeholder: String
)

enum class FormTemplateType(
    val label: String,
    val shortLabel: String,
    val codePrefix: String,
    val description: String,
    val fieldSpecs: List<FormFieldSpec>,
    val defaultChecklistItems: List<String>
) {
    VIATICOS(
        label = "Solicitud de Viáticos y Gastos",
        shortLabel = "Viáticos",
        codePrefix = "VIA",
        description = "Control de comisiones, traslados, hospedaje y comprobantes.",
        fieldSpecs = listOf(
            FormFieldSpec("destino", "Destino o sucursal", "Ej. Tapachula / San Cristóbal"),
            FormFieldSpec("motivo", "Motivo de la comisión", "Ej. Visita técnica y auditoría"),
            FormFieldSpec("montoEstimado", "Monto estimado (MXN)", "Ej. 2500.00"),
            FormFieldSpec("metodoPago", "Método / tarjeta asignada", "Ej. Efectivo / Transferencia")
        ),
        defaultChecklistItems = listOf(
            "Autorización previa de gerencia",
            "Itinerario y fechas confirmadas",
            "Facturas fiscales CFDI solicitadas",
            "Comprobantes anexos para reembolso"
        )
    ),
    ORDEN_SERVICIO(
        label = "Orden de Servicio Técnico",
        shortLabel = "Servicio",
        codePrefix = "OST",
        description = "Diagnóstico, refacciones y entrega de soporte en campo o remoto.",
        fieldSpecs = listOf(
            FormFieldSpec("clienteArea", "Cliente o área solicitante", "Ej. Sucursal Centro"),
            FormFieldSpec("equipoSistema", "Equipo / sistema atendido", "Ej. Servidor NAS / Punto de venta"),
            FormFieldSpec("fallaReportada", "Falla o requerimiento", "Descripción breve del reporte"),
            FormFieldSpec("solucionAplicada", "Solución y refacciones", "Acciones realizadas")
        ),
        defaultChecklistItems = listOf(
            "Respaldo de información verificado",
            "Pruebas de funcionamiento completadas",
            "Área limpia y cableado ordenado",
            "Conformidad del usuario solicitante"
        )
    ),
    BITACORA_DIARIA(
        label = "Bitácora Diaria de Operaciones",
        shortLabel = "Bitácora",
        codePrefix = "BIT",
        description = "Registro diario de turno, incidencias, entregas y pendientes.",
        fieldSpecs = listOf(
            FormFieldSpec("turno", "Turno / horario", "Ej. Matutino 08:00 - 16:00"),
            FormFieldSpec("resumenActividades", "Resumen de actividades", "Principales logros del día"),
            FormFieldSpec("incidencias", "Incidencias o bloqueos", "Novedades a escalar"),
            FormFieldSpec("pendientesSiguiente", "Pendientes siguiente turno", "Tareas prioritarias")
        ),
        defaultChecklistItems = listOf(
            "Revisión de folios pendientes",
            "Seguimiento a metas KPI del área",
            "Comunicación de incidencias críticas",
            "Entrega de turno documentada"
        )
    ),
    CHECKLIST_APERTURA(
        label = "Checklist Apertura y Cierre",
        shortLabel = "Checklist",
        codePrefix = "CHK",
        description = "Verificación operativa diaria de instalaciones, sistemas y seguridad.",
        fieldSpecs = listOf(
            FormFieldSpec("sede", "Sede / oficina", "Ej. Matriz Tuxtla"),
            FormFieldSpec("tipoControl", "Tipo de revisión", "Apertura / Cierre"),
            FormFieldSpec("responsableTurno", "Responsable en turno", "Nombre completo"),
            FormFieldSpec("hallazgos", "Hallazgos o mantenimiento", "Ninguno / detalle")
        ),
        defaultChecklistItems = listOf(
            "Accesos y cerraduras asegurados",
            "Energía, clima e iluminación verificados",
            "Equipos de cómputo y red en línea",
            "Caja / documentación resguardada",
            "Residuos retirados y orden general"
        )
    ),
    ENTREGA_EQUIPO(
        label = "Entrega / Recepción de Equipo",
        shortLabel = "Equipo",
        codePrefix = "ACT",
        description = "Carta responsiva de entrega, resguardo o devolución de activos.",
        fieldSpecs = listOf(
            FormFieldSpec("tipoMovimiento", "Tipo de movimiento", "Entrega / Devolución"),
            FormFieldSpec("descripcionEquipo", "Equipo / marca / modelo", "Ej. Laptop Dell Latitude"),
            FormFieldSpec("numeroSerie", "Número de serie / inventario", "Ej. EV-LAP-042"),
            FormFieldSpec("recibeEntrega", "Colaborador que recibe", "Nombre completo")
        ),
        defaultChecklistItems = listOf(
            "Cargador y accesorios completos",
            "Estado físico revisado sin daños",
            "Cuentas y permisos configurados",
            "Política de cuidado aceptada"
        )
    ),
    MINUTA_REUNION(
        label = "Minuta de Reunión y Acuerdos",
        shortLabel = "Minuta",
        codePrefix = "MIN",
        description = "Seguimiento formal de acuerdos, responsables y fechas compromiso.",
        fieldSpecs = listOf(
            FormFieldSpec("temaPrincipal", "Tema principal", "Ej. Seguimiento semanal"),
            FormFieldSpec("asistentes", "Asistentes", "Lista breve de participantes"),
            FormFieldSpec("acuerdos", "Acuerdos clave", "Decisiones tomadas"),
            FormFieldSpec("proximaReunion", "Próxima revisión", "Ej. Viernes 10:00")
        ),
        defaultChecklistItems = listOf(
            "Objetivos de la reunión cumplidos",
            "Responsables asignados por acuerdo",
            "Fechas compromiso definidas",
            "Minuta compartida al equipo"
        )
    );

    companion object {
        fun fromRaw(raw: String?): FormTemplateType =
            entries.firstOrNull { it.name == raw } ?: BITACORA_DIARIA
    }
}

enum class FormStatus(val label: String) {
    BORRADOR("Borrador"),
    ENVIADO("Enviado"),
    APROBADO("Aprobado"),
    OBSERVADO("Observado");

    companion object {
        fun fromRaw(raw: String?): FormStatus =
            entries.firstOrNull { it.name == raw } ?: ENVIADO
    }
}

@Keep
@IgnoreExtraProperties
data class FormRecord(
    @DocumentId val id: String = "",
    val templateType: String = FormTemplateType.BITACORA_DIARIA.name,
    val folioCode: String = "",
    val title: String = "",
    val department: String = "",
    val preparedBy: String = "",
    val recordDate: String = "",
    val status: String = FormStatus.ENVIADO.name,
    val fields: Map<String, String> = emptyMap(),
    val checklistStates: Map<String, Boolean> = emptyMap(),
    val observations: String? = null,
    val signatureConfirmed: Boolean = false,
    val approvalStatus: String? = null,
    val submittedBy: String? = null,
    val approvedBy: String? = null,
    val approvalNote: String? = null,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedTemplate: FormTemplateType
        get() = FormTemplateType.fromRaw(templateType)

    val parsedStatus: FormStatus
        get() = FormStatus.fromRaw(status)

    val parsedApprovalStatus: ApprovalStatus
        get() = approvalStatus?.let { ApprovalStatus.fromRaw(it) } ?: when (parsedStatus) {
            FormStatus.APROBADO -> ApprovalStatus.APROBADO
            FormStatus.OBSERVADO -> ApprovalStatus.RECHAZADO
            FormStatus.ENVIADO -> ApprovalStatus.ENVIADO
            FormStatus.BORRADOR -> ApprovalStatus.BORRADOR
        }

    val checklistCompletedCount: Int
        get() = checklistStates.values.count { it }
}

enum class LearningCategory(val label: String) {
    RECETARIOS("Recetarios"),
    NOM_251("NOM-251"),
    INDUCCION("Inducción"),
    OPERACIONES("Operaciones"),
    FORMATOS("Formatos"),
    SEGURIDAD("Seguridad"),
    CALIDAD("Calidad"),
    SOPORTE_TI("Soporte TI");

    companion object {
        fun fromRaw(raw: String?): LearningCategory =
            entries.firstOrNull { it.name == raw } ?: NOM_251
    }
}

enum class LearningLevel(val label: String) {
    BASICO("Básico"),
    INTERMEDIO("Intermedio"),
    AVANZADO("Avanzado");

    companion object {
        fun fromRaw(raw: String?): LearningLevel =
            entries.firstOrNull { it.name == raw } ?: BASICO
    }
}

@Keep
@IgnoreExtraProperties
data class LearningModule(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = LearningCategory.INDUCCION.name,
    val level: String = LearningLevel.BASICO.name,
    val durationMinutes: Int = 10,
    val summary: String = "",
    val steps: List<String> = emptyList(),
    val keyPoints: List<String> = emptyList(),
    val quizQuestion: String = "",
    val quizOptions: List<String> = emptyList(),
    val quizCorrectIndex: Int = 0,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedCategory: LearningCategory
        get() = LearningCategory.fromRaw(category)

    val parsedLevel: LearningLevel
        get() = LearningLevel.fromRaw(level)
}

@Keep
@IgnoreExtraProperties
data class LearningProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val moduleId: String = "",
    val completed: Boolean = false,
    val quizScore: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
