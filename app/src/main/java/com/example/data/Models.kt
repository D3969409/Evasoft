package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val SUPER_ADMIN_EMAIL = "boxburguertgz@gmail.com"
const val WORKSPACE_DOC_ID = "evasoft"

enum class GoalStatus(val label: String) {
    ACTIVA("Activa"),
    COMPLETADA("Completada"),
    PAUSADA("Pausada");

    companion object {
        fun fromRaw(raw: String?): GoalStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVA
    }
}

enum class FolioStatus(val label: String) {
    PENDIENTE("Pendiente"),
    EN_REVISION("En revisión"),
    APROBADO("Aprobado"),
    RECHAZADO("Rechazado");

    companion object {
        fun fromRaw(raw: String?): FolioStatus =
            entries.firstOrNull { it.name == raw } ?: PENDIENTE
    }
}

enum class AccessRole(val label: String) {
    SUPER_ADMIN("Súper Admin"),
    ADMIN("Administrador"),
    SUPERVISOR("Supervisor"),
    OPERADOR("Operador");

    companion object {
        fun fromRaw(raw: String?): AccessRole =
            entries.firstOrNull { it.name == raw } ?: OPERADOR
    }
}

@Keep
@IgnoreExtraProperties
data class AllowedEmail(
    @DocumentId val id: String = "",
    val email: String = "",
    val fullName: String = "",
    val accessRole: String = AccessRole.OPERADOR.name,
    val jobPosition: String? = null,
    val unitId: String? = null,
    val employeeId: String? = null,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: AccessRole
        get() = AccessRole.fromRaw(accessRole)

    val parsedJobPosition: JobPosition
        get() = jobPosition?.let { JobPosition.fromRaw(it) } ?: JobPosition.fromRole(parsedRole)
}

@Keep
@IgnoreExtraProperties
data class Employee(
    @DocumentId val id: String = "",
    val code: String = "",
    val fullName: String = "",
    val roleTitle: String = "",
    val department: String = "",
    val jobPosition: String? = null,
    val unitId: String? = null,
    val email: String? = null,
    val phone: String? = null,
    val active: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedJobPosition: JobPosition
        get() = jobPosition?.let { JobPosition.fromRaw(it) } ?: JobPosition.COCINERO

    val effectiveUnitId: String
        get() = unitId?.takeIf { it.isNotBlank() } ?: "dk_box"
}

@Keep
@IgnoreExtraProperties
data class Goal(
    @DocumentId val id: String = "",
    val title: String = "",
    val department: String = "",
    val targetValue: Double = 100.0,
    val currentValue: Double = 0.0,
    val unit: String = "%",
    val dueDate: String? = null,
    val status: String = GoalStatus.ACTIVA.name,
    val notes: String? = null,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: GoalStatus
        get() = GoalStatus.fromRaw(status)

    val progressFraction: Float
        get() = if (targetValue <= 0.0) 0f else (currentValue / targetValue).toFloat().coerceIn(0f, 1f)
}

@Keep
@IgnoreExtraProperties
data class Folio(
    @DocumentId val id: String = "",
    val folioNumber: String = "",
    val title: String = "",
    val category: String = "",
    val assignedTo: String? = null,
    val amount: Double = 0.0,
    val status: String = FolioStatus.PENDIENTE.name,
    val notes: String? = null,
    val photoBase64: String? = null,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: FolioStatus
        get() = FolioStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class DirectoryUser(
    @DocumentId val id: String = "",
    val fullName: String = "",
    val email: String = "",
    val accessRole: String = AccessRole.OPERADOR.name,
    val jobPosition: String? = null,
    val unitId: String? = null,
    val department: String = "",
    val active: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: AccessRole
        get() = AccessRole.fromRaw(accessRole)

    val parsedJobPosition: JobPosition
        get() = jobPosition?.let { JobPosition.fromRaw(it) } ?: JobPosition.fromRole(parsedRole)

    val effectiveUnitId: String
        get() = unitId?.takeIf { it.isNotBlank() } ?: DefaultOrgCatalog.ALL_UNITS_ID

    val isPrimaryAdmin: Boolean
        get() = email.trim().lowercase() == SUPER_ADMIN_EMAIL
}

data class ActiveMemberSession(
    val uid: String,
    val displayName: String,
    val email: String,
    val role: AccessRole,
    val isSuperAdmin: Boolean,
    val jobPosition: JobPosition = if (isSuperAdmin) JobPosition.DIRECCION else JobPosition.fromRole(role),
    val unitId: String = DefaultOrgCatalog.ALL_UNITS_ID
) {
    val accessLevel: AccessLevel
        get() = if (isSuperAdmin) AccessLevel.DIRECCION else jobPosition.level

    val canApproveDocuments: Boolean
        get() = isSuperAdmin ||
            jobPosition == JobPosition.DIRECCION ||
            jobPosition == JobPosition.GERENTE_ADMINISTRATIVO
}

sealed interface AccessCheckState {
    data object Checking : AccessCheckState
    data class Authorized(val session: ActiveMemberSession) : AccessCheckState
    data class Denied(val email: String, val reason: String) : AccessCheckState
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
