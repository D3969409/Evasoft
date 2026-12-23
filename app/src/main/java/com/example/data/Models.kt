package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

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
data class WorkspaceProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val companyName: String = "Grupo Evasoft",
    val superAdminName: String? = null,
    val superAdminEmail: String? = null,
    val superAdminPasswordHash: String? = null,
    val superAdminPasswordSalt: String? = null,
    val privateModeEnabled: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Employee(
    @DocumentId val id: String = "",
    val userId: String = "",
    val code: String = "",
    val fullName: String = "",
    val roleTitle: String = "",
    val department: String = "",
    val email: String? = null,
    val phone: String? = null,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Goal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val department: String = "",
    val targetValue: Double = 100.0,
    val currentValue: Double = 0.0,
    val unit: String = "%",
    val dueDate: String? = null,
    val status: String = GoalStatus.ACTIVA.name,
    val notes: String? = null,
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
    val userId: String = "",
    val folioNumber: String = "",
    val title: String = "",
    val category: String = "",
    val assignedTo: String? = null,
    val amount: Double = 0.0,
    val status: String = FolioStatus.PENDIENTE.name,
    val notes: String? = null,
    val photoBase64: String? = null,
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
    val userId: String = "",
    val fullName: String = "",
    val username: String? = null,
    val email: String = "",
    val accessRole: String = AccessRole.OPERADOR.name,
    val department: String = "",
    val passwordHash: String? = null,
    val passwordSalt: String? = null,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: AccessRole
        get() = AccessRole.fromRaw(accessRole)

    val hasCredentials: Boolean
        get() = !passwordHash.isNullOrBlank() && !passwordSalt.isNullOrBlank()
}

data class ActiveStaffSession(
    val displayName: String,
    val email: String,
    val role: AccessRole,
    val department: String,
    val isSuperAdmin: Boolean
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
