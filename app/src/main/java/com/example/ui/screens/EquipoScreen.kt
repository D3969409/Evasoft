package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AccessRole
import com.example.data.DirectoryUser
import com.example.data.Employee
import com.example.data.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.StatusBadge

@Composable
fun EquipoScreen(
    isSuperAdmin: Boolean,
    employeesState: UiState<List<Employee>>,
    directoryUsersState: UiState<List<DirectoryUser>>,
    isBusy: Boolean,
    onSaveEmployee: (String?, String, String, String, String, String?, String?, Boolean) -> Unit,
    onToggleEmployee: (Employee) -> Unit,
    onDeleteEmployee: (String) -> Unit,
    onSaveDirectoryUser: (
        existingId: String?,
        fullName: String,
        username: String?,
        email: String,
        accessRole: AccessRole,
        department: String,
        active: Boolean,
        rawPassword: String?
    ) -> Unit,
    onToggleDirectoryUser: (DirectoryUser) -> Unit,
    onDeleteDirectoryUser: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Empleados, 1 = Usuarios
    var searchQuery by remember { mutableStateOf("") }

    var editingEmployee by remember { mutableStateOf<Employee?>(null) }
    var showEmployeeSheet by remember { mutableStateOf(false) }
    var pendingDeleteEmp by remember { mutableStateOf<Employee?>(null) }

    var editingUser by remember { mutableStateOf<DirectoryUser?>(null) }
    var showUserSheet by remember { mutableStateOf(false) }
    var pendingDeleteUser by remember { mutableStateOf<DirectoryUser?>(null) }

    val canShowFab = selectedTab == 0 || isSuperAdmin

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (canShowFab) {
                FloatingActionButton(
                    onClick = {
                        if (selectedTab == 0) {
                            editingEmployee = null
                            showEmployeeSheet = true
                        } else {
                            editingUser = null
                            showUserSheet = true
                        }
                    },
                    modifier = Modifier.testTag("add_team_fab"),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = if (selectedTab == 0) "Nuevo empleado" else "Nuevo usuario"
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    label = { Text("Empleados") }
                )
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    label = { Text("Usuarios") }
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            if (selectedTab == 1 && !isSuperAdmin) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Solo el Súper Administrador puede crear, editar o suspender usuarios de la plantilla.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(if (selectedTab == 0) "Buscar empleado..." else "Buscar usuario o rol...")
                },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (selectedTab == 0) {
                when (employeesState) {
                    UiState.Loading -> LoadingStateView()
                    is UiState.Error -> ErrorStateView(employeesState.message)
                    is UiState.Success -> {
                        val filtered = remember(employeesState.data, searchQuery) {
                            val q = searchQuery.trim().lowercase()
                            employeesState.data.filter { e ->
                                q.isEmpty() ||
                                    e.fullName.lowercase().contains(q) ||
                                    e.code.lowercase().contains(q) ||
                                    e.department.lowercase().contains(q) ||
                                    e.roleTitle.lowercase().contains(q)
                            }
                        }
                        if (filtered.isEmpty()) {
                            EmptyStateView(
                                title = "Sin empleados",
                                subtitle = "Registra al personal operativo y administrativo de Grupo Evasoft.",
                                actionLabel = "Nuevo empleado",
                                onAction = { editingEmployee = null; showEmployeeSheet = true }
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(top = 4.dp, bottom = 92.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(filtered, key = { it.id }) { emp ->
                                    EmployeeCard(
                                        employee = emp,
                                        onToggle = { onToggleEmployee(emp) },
                                        onEdit = { editingEmployee = emp; showEmployeeSheet = true },
                                        onDelete = { pendingDeleteEmp = emp }
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                when (directoryUsersState) {
                    UiState.Loading -> LoadingStateView()
                    is UiState.Error -> ErrorStateView(directoryUsersState.message)
                    is UiState.Success -> {
                        val filtered = remember(directoryUsersState.data, searchQuery) {
                            val q = searchQuery.trim().lowercase()
                            directoryUsersState.data.filter { u ->
                                q.isEmpty() ||
                                    u.fullName.lowercase().contains(q) ||
                                    (u.username ?: "").lowercase().contains(q) ||
                                    u.email.lowercase().contains(q) ||
                                    u.parsedRole.label.lowercase().contains(q)
                            }
                        }
                        if (filtered.isEmpty()) {
                            EmptyStateView(
                                title = "Sin usuarios autorizados",
                                subtitle = if (isSuperAdmin)
                                    "Genera las cuentas de tu plantilla con contraseña cifrada para acceso privado."
                                else "Aún no hay otros usuarios registrados por el Súper Administrador.",
                                actionLabel = if (isSuperAdmin) "Crear usuario" else null,
                                onAction = if (isSuperAdmin) {
                                    { editingUser = null; showUserSheet = true }
                                } else null
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(top = 4.dp, bottom = 92.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(filtered, key = { it.id }) { user ->
                                    DirectoryUserCard(
                                        user = user,
                                        canManage = isSuperAdmin,
                                        onToggle = { onToggleDirectoryUser(user) },
                                        onEdit = { editingUser = user; showUserSheet = true },
                                        onDelete = { pendingDeleteUser = user }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEmployeeSheet) {
        EmployeeEditorSheet(
            initial = editingEmployee,
            isBusy = isBusy,
            onDismiss = { showEmployeeSheet = false },
            onConfirm = { code, name, role, dept, email, phone, active ->
                onSaveEmployee(editingEmployee?.id, code, name, role, dept, email, phone, active)
                showEmployeeSheet = false
            }
        )
    }

    if (showUserSheet && isSuperAdmin) {
        DirectoryUserEditorSheet(
            initial = editingUser,
            isBusy = isBusy,
            onDismiss = { showUserSheet = false },
            onConfirm = { name, username, email, role, dept, active, rawPassword ->
                onSaveDirectoryUser(editingUser?.id, name, username, email, role, dept, active, rawPassword)
                showUserSheet = false
            }
        )
    }

    pendingDeleteEmp?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteEmp = null },
            title = { Text("Eliminar empleado") },
            text = { Text("¿Eliminar a ${target.fullName} (${target.code})?") },
            confirmButton = {
                Button(onClick = { onDeleteEmployee(target.id); pendingDeleteEmp = null }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteEmp = null }) { Text("Cancelar") }
            }
        )
    }

    pendingDeleteUser?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteUser = null },
            title = { Text("Eliminar usuario") },
            text = { Text("¿Revocar el acceso y eliminar a ${target.fullName} de la plantilla?") },
            confirmButton = {
                Button(onClick = { onDeleteDirectoryUser(target.id); pendingDeleteUser = null }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteUser = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun EmployeeCard(
    employee: Employee,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val initials = remember(employee.fullName) {
        employee.fullName.split(" ").filter { it.isNotBlank() }.take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }.ifBlank { "EV" }
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            if (employee.active) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (employee.active) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = employee.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${employee.code} • ${employee.roleTitle}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = employee.department,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Switch(checked = employee.active, onCheckedChange = { onToggle() })
            }

            if (!employee.email.isNullOrBlank() || !employee.phone.isNullOrBlank()) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (!employee.email.isNullOrBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(employee.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (!employee.phone.isNullOrBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(employee.phone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                StatusBadge(
                    text = if (employee.active) "Activo" else "Inactivo",
                    color = if (employee.active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
                )
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Editar empleado", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Eliminar empleado", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun DirectoryUserCard(
    user: DirectoryUser,
    canManage: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val roleColor = when (user.parsedRole) {
        AccessRole.SUPER_ADMIN -> MaterialTheme.colorScheme.primary
        AccessRole.ADMIN -> MaterialTheme.colorScheme.secondary
        AccessRole.SUPERVISOR -> MaterialTheme.colorScheme.tertiary
        AccessRole.OPERADOR -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(user.fullName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val subtitle = buildString {
                        if (!user.username.isNullOrBlank()) append("@${user.username} • ")
                        append(user.email)
                    }
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(user.department, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
                if (canManage) {
                    Switch(checked = user.active, onCheckedChange = { onToggle() })
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusBadge(text = user.parsedRole.label, color = roleColor)
                    StatusBadge(
                        text = if (user.hasCredentials && user.active) "Acceso listo"
                        else if (!user.active) "Suspendido"
                        else "Sin contraseña",
                        color = if (user.hasCredentials && user.active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary
                    )
                }
                if (canManage) {
                    Row {
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Editar usuario", modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Eliminar usuario", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EmployeeEditorSheet(
    initial: Employee?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, String?, String?, Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var code by remember(initial) { mutableStateOf(initial?.code ?: "") }
    var fullName by remember(initial) { mutableStateOf(initial?.fullName ?: "") }
    var roleTitle by remember(initial) { mutableStateOf(initial?.roleTitle ?: "") }
    var department by remember(initial) { mutableStateOf(initial?.department ?: "Operaciones") }
    var email by remember(initial) { mutableStateOf(initial?.email ?: "") }
    var phone by remember(initial) { mutableStateOf(initial?.phone ?: "") }
    var active by remember(initial) { mutableStateOf(initial?.active ?: true) }
    var localError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(if (initial == null) "Nuevo empleado" else "Editar empleado", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Clave * (ej. EMP-005)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Nombre completo *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = roleTitle, onValueChange = { roleTitle = it }, label = { Text("Puesto *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = department, onValueChange = { department = it }, label = { Text("Área / Departamento *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Correo (opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Teléfono (opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Empleado activo")
                Switch(checked = active, onCheckedChange = { active = it })
            }
            if (localError != null) Text(localError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                Button(
                    onClick = {
                        if (code.isBlank() || fullName.trim().length < 2 || roleTitle.isBlank() || department.isBlank()) {
                            localError = "Completa los campos obligatorios."
                            return@Button
                        }
                        onConfirm(code, fullName, roleTitle, department, email.ifBlank { null }, phone.ifBlank { null }, active)
                    },
                    enabled = !isBusy,
                    modifier = Modifier.weight(1f)
                ) { Text("Guardar") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DirectoryUserEditorSheet(
    initial: DirectoryUser?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, String?, String, AccessRole, String, Boolean, String?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var fullName by remember(initial) { mutableStateOf(initial?.fullName ?: "") }
    var username by remember(initial) { mutableStateOf(initial?.username ?: "") }
    var email by remember(initial) { mutableStateOf(initial?.email ?: "") }
    var password by remember(initial) { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var role by remember(initial) { mutableStateOf(initial?.parsedRole ?: AccessRole.OPERADOR) }
    var department by remember(initial) { mutableStateOf(initial?.department ?: "Operaciones") }
    var active by remember(initial) { mutableStateOf(initial?.active ?: true) }
    var localError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initial == null) "Generar usuario de plantilla" else "Editar usuario autorizado",
                style = MaterialTheme.typography.headlineSmall
            )
            OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Nombre completo *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Usuario corto (opcional, ej. carlos.m)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Correo electrónico *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = {
                    Text(
                        if (initial == null || !initial.hasCredentials) "Contraseña inicial (mín. 6) *"
                        else "Nueva contraseña (vacío para conservar)"
                    )
                },
                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = "Mostrar contraseña"
                        )
                    }
                },
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("user_password_input")
            )
            OutlinedTextField(value = department, onValueChange = { department = it }, label = { Text("Área *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Text("Rol operativo", style = MaterialTheme.typography.labelMedium)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(AccessRole.OPERADOR, AccessRole.SUPERVISOR, AccessRole.ADMIN).forEach { r ->
                    FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r.label) })
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Acceso activo")
                Switch(checked = active, onCheckedChange = { active = it })
            }
            if (localError != null) Text(localError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                Button(
                    onClick = {
                        if (fullName.trim().length < 2 || !email.contains("@") || department.isBlank()) {
                            localError = "Verifica nombre, correo y área."
                            return@Button
                        }
                        if ((initial == null || !initial.hasCredentials) && password.trim().length < 6) {
                            localError = "Asigna una contraseña de al menos 6 caracteres."
                            return@Button
                        }
                        if (password.isNotEmpty() && password.trim().length < 6) {
                            localError = "La nueva contraseña debe tener al menos 6 caracteres."
                            return@Button
                        }
                        onConfirm(
                            fullName,
                            username.ifBlank { null },
                            email,
                            role,
                            department,
                            active,
                            password.ifBlank { null }
                        )
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("user_save_button")
                ) { Text("Guardar") }
            }
        }
    }
}
