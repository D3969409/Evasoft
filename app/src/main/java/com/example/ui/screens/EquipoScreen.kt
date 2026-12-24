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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AccessLevel
import com.example.data.AccessRole
import com.example.data.DefaultOrgCatalog
import com.example.data.DirectoryUser
import com.example.data.Employee
import com.example.data.JobPosition
import com.example.data.SUPER_ADMIN_EMAIL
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
    onSaveEmployee: (String?, String, String, String, String, String?, String?, Boolean, JobPosition, String) -> Unit,
    onToggleEmployee: (Employee) -> Unit,
    onDeleteEmployee: (Employee) -> Unit,
    onSaveDirectoryUser: (String?, String, String, AccessRole, String, Boolean, JobPosition, String) -> Unit,
    onToggleDirectoryUser: (DirectoryUser) -> Unit,
    onDeleteDirectoryUser: (DirectoryUser) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Empleados, 1 = Accesos
    var searchQuery by remember { mutableStateOf("") }

    var editingEmployee by remember { mutableStateOf<Employee?>(null) }
    var showEmployeeSheet by remember { mutableStateOf(false) }
    var pendingDeleteEmp by remember { mutableStateOf<Employee?>(null) }

    var editingUser by remember { mutableStateOf<DirectoryUser?>(null) }
    var showUserSheet by remember { mutableStateOf(false) }
    var pendingDeleteUser by remember { mutableStateOf<DirectoryUser?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (isSuperAdmin) {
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
                        contentDescription = if (selectedTab == 0) "Nuevo empleado" else "Autorizar correo"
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
                    label = { Text("Accesos") }
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            if (!isSuperAdmin) {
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
                            text = "Solo el Súper Administrador ($SUPER_ADMIN_EMAIL) puede dar de alta, editar o suspender empleados y correos autorizados.",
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
                    Text(if (selectedTab == 0) "Buscar empleado o correo..." else "Buscar correo autorizado o rol...")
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
                                    (e.email ?: "").lowercase().contains(q) ||
                                    e.department.lowercase().contains(q) ||
                                    e.roleTitle.lowercase().contains(q)
                            }
                        }
                        if (filtered.isEmpty()) {
                            EmptyStateView(
                                title = "Sin empleados",
                                subtitle = "Registra al personal con su correo de Google para permitirles entrar a la app.",
                                actionLabel = if (isSuperAdmin) "Nuevo empleado" else null,
                                onAction = if (isSuperAdmin) {
                                    { editingEmployee = null; showEmployeeSheet = true }
                                } else null
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(top = 4.dp, bottom = 92.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(filtered, key = { it.id }) { emp ->
                                    EmployeeCard(
                                        employee = emp,
                                        canManage = isSuperAdmin,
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
                                    u.email.lowercase().contains(q) ||
                                    u.parsedRole.label.lowercase().contains(q)
                            }
                        }
                        if (filtered.isEmpty()) {
                            EmptyStateView(
                                title = "Sin accesos registrados",
                                subtitle = "Cada correo de Google autorizado aquí o en Empleados podrá ingresar a la app.",
                                actionLabel = if (isSuperAdmin) "Autorizar correo" else null,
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

    if (showEmployeeSheet && isSuperAdmin) {
        EmployeeEditorSheet(
            initial = editingEmployee,
            isBusy = isBusy,
            onDismiss = { showEmployeeSheet = false },
            onConfirm = { code, name, role, dept, email, phone, active, jobPos, unitId ->
                onSaveEmployee(editingEmployee?.id, code, name, role, dept, email, phone, active, jobPos, unitId)
                showEmployeeSheet = false
            }
        )
    }

    if (showUserSheet && isSuperAdmin) {
        DirectoryUserEditorSheet(
            initial = editingUser,
            isBusy = isBusy,
            onDismiss = { showUserSheet = false },
            onConfirm = { name, email, role, dept, active, jobPos, unitId ->
                onSaveDirectoryUser(editingUser?.id, name, email, role, dept, active, jobPos, unitId)
                showUserSheet = false
            }
        )
    }

    pendingDeleteEmp?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteEmp = null },
            title = { Text("Eliminar empleado") },
            text = { Text("¿Eliminar a ${target.fullName} (${target.code}) y revocar su acceso por correo si tenía uno?") },
            confirmButton = {
                Button(onClick = { onDeleteEmployee(target); pendingDeleteEmp = null }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteEmp = null }) { Text("Cancelar") }
            }
        )
    }

    pendingDeleteUser?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteUser = null },
            title = { Text("Revocar acceso") },
            text = { Text("¿Eliminar a ${target.fullName} (${target.email}) de la lista de accesos autorizados?") },
            confirmButton = {
                Button(onClick = { onDeleteDirectoryUser(target); pendingDeleteUser = null }) { Text("Eliminar") }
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
    canManage: Boolean,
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
                        text = "${employee.code} • ${employee.parsedJobPosition.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${DefaultOrgCatalog.shortUnitName(employee.effectiveUnitId)} • ${employee.department}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (canManage) {
                    Switch(checked = employee.active, onCheckedChange = { onToggle() })
                }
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
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusBadge(
                        text = if (employee.active) "Activo" else "Suspendido",
                        color = if (employee.active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
                    )
                    if (!employee.email.isNullOrBlank()) {
                        StatusBadge(
                            text = if (employee.active) "Google autorizado" else "Acceso revocado",
                            color = if (employee.active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                    }
                }
                if (canManage) {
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
                    Text(user.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${user.parsedJobPosition.label} • ${DefaultOrgCatalog.shortUnitName(user.effectiveUnitId)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
                if (canManage && !user.isPrimaryAdmin) {
                    Switch(checked = user.active, onCheckedChange = { onToggle() })
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusBadge(text = user.parsedJobPosition.level.label, color = roleColor)
                    StatusBadge(
                        text = if (user.active) "Autorizado" else "Suspendido",
                        color = if (user.active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
                    )
                }
                if (canManage && !user.isPrimaryAdmin) {
                    Row {
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Editar acceso", modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Eliminar acceso", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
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
    onConfirm: (String, String, String, String, String?, String?, Boolean, JobPosition, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var code by remember(initial) { mutableStateOf(initial?.code ?: "") }
    var fullName by remember(initial) { mutableStateOf(initial?.fullName ?: "") }
    var jobPosition by remember(initial) { mutableStateOf(initial?.parsedJobPosition ?: JobPosition.COCINERO) }
    var unitId by remember(initial) { mutableStateOf(initial?.effectiveUnitId ?: "dk_box") }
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(if (initial == null) "Nuevo empleado" else "Editar empleado", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "El puesto define exactamente los módulos a los que tendrá acceso en la app.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Clave * (ej. EMP-005)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Nombre completo *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Text("Puesto operativo *", style = MaterialTheme.typography.labelMedium)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                JobPosition.entries.filter { it != JobPosition.DIRECCION }.forEach { pos ->
                    FilterChip(
                        selected = jobPosition == pos,
                        onClick = {
                            jobPosition = pos
                            if (pos.level.canAccess(AccessLevel.GERENCIA)) unitId = DefaultOrgCatalog.ALL_UNITS_ID
                            else if (unitId == DefaultOrgCatalog.ALL_UNITS_ID) unitId = "dk_box"
                        },
                        label = { Text(pos.label) }
                    )
                }
            }
            Text("Unidad de negocio *", style = MaterialTheme.typography.labelMedium)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (jobPosition.level.canAccess(AccessLevel.GERENCIA)) {
                    FilterChip(selected = unitId == DefaultOrgCatalog.ALL_UNITS_ID, onClick = { unitId = DefaultOrgCatalog.ALL_UNITS_ID }, label = { Text("Todas") })
                }
                DefaultOrgCatalog.defaultUnits.forEach { u ->
                    FilterChip(selected = unitId == u.id, onClick = { unitId = u.id }, label = { Text(u.shortName) })
                }
            }
            OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Correo de Google (autoriza acceso)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Teléfono (opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Empleado activo (puede entrar)")
                Switch(checked = active, onCheckedChange = { active = it })
            }
            if (localError != null) Text(localError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                Button(
                    onClick = {
                        val cleanEmail = email.trim().lowercase()
                        if (code.isBlank() || fullName.trim().length < 2) {
                            localError = "Completa clave y nombre completo."
                            return@Button
                        }
                        if (cleanEmail.isNotEmpty() && !cleanEmail.contains("@")) {
                            localError = "Ingresa un correo de Google válido."
                            return@Button
                        }
                        onConfirm(
                            code,
                            fullName,
                            jobPosition.label,
                            DefaultOrgCatalog.unitName(unitId),
                            cleanEmail.ifBlank { null },
                            phone.ifBlank { null },
                            active,
                            jobPosition,
                            unitId
                        )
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
    onConfirm: (String, String, AccessRole, String, Boolean, JobPosition, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var fullName by remember(initial) { mutableStateOf(initial?.fullName ?: "") }
    var email by remember(initial) { mutableStateOf(initial?.email ?: "") }
    var jobPosition by remember(initial) { mutableStateOf(initial?.parsedJobPosition ?: JobPosition.COCINERO) }
    var unitId by remember(initial) { mutableStateOf(initial?.effectiveUnitId ?: "dk_box") }
    var active by remember(initial) { mutableStateOf(initial?.active ?: true) }
    var localError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (initial == null) "Autorizar correo de Google" else "Editar acceso autorizado",
                style = MaterialTheme.typography.headlineSmall
            )
            OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Nombre completo *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Correo de Google *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Text("Puesto / nivel de acceso", style = MaterialTheme.typography.labelMedium)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                JobPosition.entries.filter { it != JobPosition.DIRECCION }.forEach { pos ->
                    FilterChip(
                        selected = jobPosition == pos,
                        onClick = {
                            jobPosition = pos
                            if (pos.level.canAccess(AccessLevel.GERENCIA)) unitId = DefaultOrgCatalog.ALL_UNITS_ID
                            else if (unitId == DefaultOrgCatalog.ALL_UNITS_ID) unitId = "dk_box"
                        },
                        label = { Text(pos.label) }
                    )
                }
            }
            Text("Unidad de negocio", style = MaterialTheme.typography.labelMedium)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (jobPosition.level.canAccess(AccessLevel.GERENCIA)) {
                    FilterChip(selected = unitId == DefaultOrgCatalog.ALL_UNITS_ID, onClick = { unitId = DefaultOrgCatalog.ALL_UNITS_ID }, label = { Text("Todas") })
                }
                DefaultOrgCatalog.defaultUnits.forEach { u ->
                    FilterChip(selected = unitId == u.id, onClick = { unitId = u.id }, label = { Text(u.shortName) })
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
                        val cleanEmail = email.trim().lowercase()
                        if (fullName.trim().length < 2 || !cleanEmail.contains("@")) {
                            localError = "Verifica nombre y correo de Google."
                            return@Button
                        }
                        onConfirm(
                            fullName,
                            cleanEmail,
                            jobPosition.firestoreRole,
                            DefaultOrgCatalog.unitName(unitId),
                            active,
                            jobPosition,
                            unitId
                        )
                    },
                    enabled = !isBusy,
                    modifier = Modifier.weight(1f).testTag("user_save_button")
                ) { Text("Guardar") }
            }
        }
    }
}
