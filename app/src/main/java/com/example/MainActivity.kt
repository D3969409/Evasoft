package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.performSignOut
import com.example.data.AccessCheckState
import com.example.data.AccessLevel
import com.example.data.AppModule
import com.example.data.EvasoftRepository
import com.example.data.OpsRepository
import com.example.data.UiState
import com.example.data.WorkplaceRepository
import com.example.ui.EvasoftViewModel
import com.example.ui.OpsViewModel
import com.example.ui.components.LoadingStateView
import com.example.data.ApprovalStatus
import com.example.ui.screens.AccessDeniedScreen
import com.example.ui.screens.AprobacionesScreen
import com.example.ui.screens.AprendizajeScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CedisOrderScreen
import com.example.ui.screens.ChecklistsScreen
import com.example.ui.screens.CloudScreen
import com.example.ui.screens.CortesCajaScreen
import com.example.ui.screens.DireccionReportsScreen
import com.example.ui.screens.EquipoScreen
import com.example.ui.screens.FoliosScreen
import com.example.ui.screens.FormatosScreen
import com.example.ui.screens.MetasScreen
import com.example.ui.screens.OpsHomeScreen
import com.example.ui.screens.PersonalNominaScreen
import com.example.ui.screens.SupervisionScreen
import com.example.ui.screens.TareasScreen
import com.example.ui.theme.GrupoEvasoftTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

enum class EvasoftDestination(
    val label: String,
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val showOnCompactBar: Boolean,
    val minLevel: AccessLevel = AccessLevel.COCINA
) {
    HOME("Inicio", "Grupo Evasoft", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, true),
    CORTES("Cortes", "Corte de Caja", Icons.Rounded.PointOfSale, Icons.Outlined.PointOfSale, true),
    TAREAS("Tareas", "Tareas y Traspasos", Icons.Rounded.TaskAlt, Icons.Outlined.TaskAlt, true),
    LEARN("Aprender", "Recetarios y NOM-251", Icons.Rounded.School, Icons.Outlined.School, true),
    FORMS("Formatos", "Formatos y Plantillas", Icons.AutoMirrored.Rounded.Assignment, Icons.AutoMirrored.Outlined.Assignment, true),
    DIRECCION("Informes", "Informes Dirección", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, false, AccessLevel.DIRECCION),
    GERENCIA_STATS("Ventas", "Ventas y Costos", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, false, AccessLevel.GERENCIA),
    CEDIS("CEDIS", "Pedido a CEDIS", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, false),
    CHECKLISTS("Checklists", "Checklists de Turno", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, false),
    SUPERVISION("Supervisión", "Visitas de Supervisión", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, false, AccessLevel.GERENCIA),
    PERSONAL("Personal", "Asistencia y Pre-nómina", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, false, AccessLevel.JEFATURA),
    FOLIOS("Folios", "Folios y Evidencias", Icons.AutoMirrored.Rounded.Assignment, Icons.AutoMirrored.Outlined.Assignment, false),
    GOALS("Metas", "Metas y KPIs", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, false, AccessLevel.JEFATURA),
    TEAM("Equipo", "Personal y Accesos", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, false, AccessLevel.DIRECCION),
    APROBACIONES("Aprobaciones", "Bandeja de Aprobaciones", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, false, AccessLevel.GERENCIA),
    CLOUD("Nube", "Nube y Reportes", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, false, AccessLevel.GERENCIA)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GrupoEvasoftTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            EvasoftAppShell(userUid = user.uid)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EvasoftAppShell(userUid: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: EvasoftViewModel = viewModel(
        key = "core_$userUid",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                EvasoftViewModel(EvasoftRepository(db), WorkplaceRepository(db))
            }
        }
    )

    val opsViewModel: OpsViewModel = viewModel(
        key = "ops_$userUid",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                OpsViewModel(OpsRepository(db), viewModel.accessState)
            }
        }
    )

    val accessState by viewModel.accessState.collectAsStateWithLifecycle()
    val employeesState by viewModel.employees.collectAsStateWithLifecycle()
    val goalsState by viewModel.goals.collectAsStateWithLifecycle()
    val foliosState by viewModel.folios.collectAsStateWithLifecycle()
    val directoryUsersState by viewModel.directoryUsers.collectAsStateWithLifecycle()
    val formRecordsState by viewModel.formRecords.collectAsStateWithLifecycle()
    val learningModulesState by viewModel.learningModules.collectAsStateWithLifecycle()
    val learningProgressState by viewModel.learningProgress.collectAsStateWithLifecycle()
    val coreBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val lastExport by viewModel.lastExport.collectAsStateWithLifecycle()

    val units by opsViewModel.businessUnits.collectAsStateWithLifecycle()
    val dailyCuts by opsViewModel.dailyCuts.collectAsStateWithLifecycle()
    val preliminaryCuts by opsViewModel.preliminaryCuts.collectAsStateWithLifecycle()
    val cedisOrders by opsViewModel.cedisOrders.collectAsStateWithLifecycle()
    val operatingCosts by opsViewModel.operatingCosts.collectAsStateWithLifecycle()
    val shiftChecklists by opsViewModel.shiftChecklists.collectAsStateWithLifecycle()
    val supervisionVisits by opsViewModel.supervisionVisits.collectAsStateWithLifecycle()
    val attendanceRecords by opsViewModel.attendanceRecords.collectAsStateWithLifecycle()
    val staffCredits by opsViewModel.staffCredits.collectAsStateWithLifecycle()
    val workTasks by opsViewModel.workTasks.collectAsStateWithLifecycle()
    val opsBusy by opsViewModel.isBusy.collectAsStateWithLifecycle()
    val isBusy = coreBusy || opsBusy

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) { viewModel.messages.collect { snackbarHostState.showSnackbar(it) } }
    LaunchedEffect(opsViewModel) { opsViewModel.messages.collect { snackbarHostState.showSnackbar(it) } }

    val doSignOut: () -> Unit = { performSignOut(credentialManager = credentialManager, scope = scope) }

    when (val access = accessState) {
        AccessCheckState.Checking -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingStateView() }
        }

        is AccessCheckState.Denied -> {
            AccessDeniedScreen(
                email = access.email,
                reason = access.reason,
                onRetry = { viewModel.verifyAccessAndSeed() },
                onSignOut = doSignOut
            )
        }

        is AccessCheckState.Authorized -> {
            val session = access.session
            var currentDest by rememberSaveable { mutableStateOf(EvasoftDestination.HOME) }
            val employees = (employeesState as? UiState.Success)?.data.orEmpty()
            val forms = (formRecordsState as? UiState.Success)?.data.orEmpty()
            val modules = (learningModulesState as? UiState.Success)?.data.orEmpty()
            val progressList = (learningProgressState as? UiState.Success)?.data.orEmpty()
            val myCompletedModules = modules.count { m ->
                progressList.any { it.userId == session.uid && it.moduleId == m.id && it.completed }
            }

            if (currentDest != EvasoftDestination.HOME) {
                BackHandler { currentDest = EvasoftDestination.HOME }
            }

            val pendingApprovalsCount = dailyCuts.count { it.parsedApprovalStatus == ApprovalStatus.ENVIADO } +
                preliminaryCuts.count { it.parsedApprovalStatus == ApprovalStatus.ENVIADO } +
                cedisOrders.count { it.parsedApprovalStatus == ApprovalStatus.ENVIADO } +
                shiftChecklists.count { it.parsedApprovalStatus == ApprovalStatus.ENVIADO } +
                supervisionVisits.count { it.parsedApprovalStatus == ApprovalStatus.ENVIADO } +
                forms.count { it.parsedApprovalStatus == ApprovalStatus.ENVIADO }

            val openModule: (AppModule) -> Unit = { mod ->
                val allowed = if (mod == AppModule.APROBACIONES) session.canApproveDocuments
                else session.accessLevel.canAccess(mod.minLevel)
                if (allowed) {
                    currentDest = when (mod) {
                        AppModule.DIRECCION_INFORMES -> EvasoftDestination.DIRECCION
                        AppModule.GERENCIA_ESTADISTICAS -> EvasoftDestination.GERENCIA_STATS
                        AppModule.PERSONAL_NOMINA, AppModule.ASISTENCIAS -> EvasoftDestination.PERSONAL
                        AppModule.SUPERVISION -> EvasoftDestination.SUPERVISION
                        AppModule.CORTE_VALORES, AppModule.CORTE_PRELIMINAR -> EvasoftDestination.CORTES
                        AppModule.METAS_UNIDAD -> EvasoftDestination.GOALS
                        AppModule.CHECKLISTS -> EvasoftDestination.CHECKLISTS
                        AppModule.TAREAS -> EvasoftDestination.TAREAS
                        AppModule.PEDIDO_CEDIS -> EvasoftDestination.CEDIS
                        AppModule.APRENDIZAJE -> EvasoftDestination.LEARN
                        AppModule.APROBACIONES -> EvasoftDestination.APROBACIONES
                        AppModule.EQUIPO -> EvasoftDestination.TEAM
                        AppModule.NUBE -> EvasoftDestination.CLOUD
                    }
                }
            }

            val compactTabs = remember { EvasoftDestination.entries.filter { it.showOnCompactBar } }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        CenterAlignedTopAppBar(
                            navigationIcon = {
                                if (!currentDest.showOnCompactBar) {
                                    IconButton(onClick = { currentDest = EvasoftDestination.HOME }) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Regresar a Inicio")
                                    }
                                }
                            },
                            title = { Text(text = currentDest.title, style = MaterialTheme.typography.titleLarge) },
                            actions = {
                                IconButton(onClick = doSignOut) {
                                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Cerrar sesión de Google")
                                }
                            },
                            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background,
                                titleContentColor = MaterialTheme.colorScheme.onBackground
                            )
                        )
                    },
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                                compactTabs.forEach { tab ->
                                    val selected = tab == currentDest
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentDest = tab },
                                        icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = tab.label) },
                                        label = { Text(tab.label, maxLines = 1) }
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        if (useRail) {
                            NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                                compactTabs.forEach { tab ->
                                    val selected = tab == currentDest
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentDest = tab },
                                        icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = tab.label) },
                                        label = { Text(tab.label, maxLines = 1) }
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                            val mod = Modifier.widthIn(max = 860.dp)
                            val safeDest = when {
                                currentDest == EvasoftDestination.APROBACIONES && !session.canApproveDocuments -> EvasoftDestination.HOME
                                session.accessLevel.canAccess(currentDest.minLevel) -> currentDest
                                else -> EvasoftDestination.HOME
                            }

                            when (safeDest) {
                                EvasoftDestination.HOME -> OpsHomeScreen(
                                    session = session,
                                    units = units,
                                    dailyCuts = dailyCuts,
                                    preliminaryCuts = preliminaryCuts,
                                    cedisOrders = cedisOrders,
                                    operatingCosts = operatingCosts,
                                    checklists = shiftChecklists,
                                    attendanceRecords = attendanceRecords,
                                    tasks = workTasks,
                                    learningCompleted = myCompletedModules,
                                    learningTotal = modules.size,
                                    formsCount = forms.size,
                                    pendingApprovalsCount = pendingApprovalsCount,
                                    onOpenModule = openModule,
                                    onOpenForms = { currentDest = EvasoftDestination.FORMS },
                                    onOpenFolios = { currentDest = EvasoftDestination.FOLIOS },
                                    modifier = mod
                                )

                                EvasoftDestination.DIRECCION,
                                EvasoftDestination.GERENCIA_STATS -> DireccionReportsScreen(
                                    isDireccion = session.accessLevel.canAccess(AccessLevel.DIRECCION),
                                    units = units,
                                    dailyCuts = dailyCuts,
                                    cedisOrders = cedisOrders,
                                    operatingCosts = operatingCosts,
                                    attendanceRecords = attendanceRecords,
                                    isBusy = isBusy,
                                    onSaveOperatingCost = opsViewModel::saveOperatingCost,
                                    onUpdateUnit = opsViewModel::updateBusinessUnit,
                                    onExportPdf = { summary -> opsViewModel.exportIncomeStatementPdf(context, summary) },
                                    modifier = mod
                                )

                                EvasoftDestination.CORTES -> CortesCajaScreen(
                                    session = session,
                                    units = units,
                                    dailyCuts = dailyCuts,
                                    preliminaryCuts = preliminaryCuts,
                                    isBusy = isBusy,
                                    onSaveDailyCut = opsViewModel::saveDailyCut,
                                    onSavePreliminaryCut = opsViewModel::savePreliminaryCut,
                                    onSubmitDailyCut = { opsViewModel.submitForApproval("dailyCuts", it.id, session.displayName, it.folioCode) },
                                    onSubmitPrelimCut = { opsViewModel.submitForApproval("preliminaryCuts", it.id, session.displayName, it.folioCode) },
                                    onExportDailyPdf = { cut, uName -> opsViewModel.exportDailyCutPdf(context, cut, uName) },
                                    onExportPrelimPdf = { card, uName -> opsViewModel.exportPreliminaryPdf(context, card, uName) },
                                    modifier = mod
                                )

                                EvasoftDestination.CEDIS -> CedisOrderScreen(
                                    session = session,
                                    units = units,
                                    orders = cedisOrders,
                                    isBusy = isBusy,
                                    onSaveOrder = opsViewModel::saveCedisOrder,
                                    onSubmitOrder = { opsViewModel.submitForApproval("cedisOrders", it.id, session.displayName, it.folioCode) },
                                    onExportPdf = { order, uName -> opsViewModel.exportCedisPdf(context, order, uName) },
                                    modifier = mod
                                )

                                EvasoftDestination.CHECKLISTS -> ChecklistsScreen(
                                    session = session,
                                    units = units,
                                    checklists = shiftChecklists,
                                    isBusy = isBusy,
                                    onSaveChecklist = opsViewModel::saveShiftChecklist,
                                    onSubmitForApproval = { opsViewModel.submitForApproval("shiftChecklists", it.id, session.displayName, "Checklist ${it.parsedType.label}") },
                                    onExportPdf = { chk, uName -> opsViewModel.exportShiftChecklistPdf(context, chk, uName) },
                                    modifier = mod
                                )

                                EvasoftDestination.SUPERVISION -> SupervisionScreen(
                                    session = session,
                                    units = units,
                                    visits = supervisionVisits,
                                    isBusy = isBusy,
                                    onSaveVisit = opsViewModel::saveSupervisionVisit,
                                    onSubmitVisit = { opsViewModel.submitForApproval("supervisionVisits", it.id, session.displayName, "Visita de supervisión") },
                                    modifier = mod
                                )

                                EvasoftDestination.APROBACIONES -> AprobacionesScreen(
                                    session = session,
                                    units = units,
                                    dailyCuts = dailyCuts,
                                    preliminaryCuts = preliminaryCuts,
                                    cedisOrders = cedisOrders,
                                    checklists = shiftChecklists,
                                    supervisionVisits = supervisionVisits,
                                    formRecords = forms,
                                    isBusy = isBusy,
                                    onDecide = { col, id, approved, note -> opsViewModel.decideApproval(col, id, approved, session.displayName, note) },
                                    onExportDailyPdf = { cut, uName -> opsViewModel.exportDailyCutPdf(context, cut, uName) },
                                    onExportPrelimPdf = { card, uName -> opsViewModel.exportPreliminaryPdf(context, card, uName) },
                                    onExportCedisPdf = { order, uName -> opsViewModel.exportCedisPdf(context, order, uName) },
                                    onExportChecklistPdf = { chk, uName -> opsViewModel.exportShiftChecklistPdf(context, chk, uName) },
                                    onExportFormPdf = { viewModel.exportFormPdf(context, it, shareAfter = true) },
                                    modifier = mod
                                )

                                EvasoftDestination.PERSONAL -> PersonalNominaScreen(
                                    session = session,
                                    units = units,
                                    employees = employees,
                                    attendanceRecords = attendanceRecords,
                                    staffCredits = staffCredits,
                                    onSaveAttendance = opsViewModel::saveAttendance,
                                    onSaveCredit = opsViewModel::saveStaffCredit,
                                    modifier = mod
                                )

                                EvasoftDestination.TAREAS -> TareasScreen(
                                    session = session,
                                    units = units,
                                    employees = employees,
                                    tasks = workTasks,
                                    onSaveTask = opsViewModel::saveWorkTask,
                                    onDeleteTask = opsViewModel::deleteWorkTask,
                                    modifier = mod
                                )

                                EvasoftDestination.LEARN -> AprendizajeScreen(
                                    currentUserUid = session.uid,
                                    isSuperAdmin = session.accessLevel.canAccess(AccessLevel.GERENCIA),
                                    canDeleteModule = session.accessLevel == AccessLevel.DIRECCION,
                                    modulesState = learningModulesState,
                                    progressState = learningProgressState,
                                    isBusy = isBusy,
                                    onCompleteModule = viewModel::recordModuleProgress,
                                    onSaveModule = viewModel::saveLearningModule,
                                    onDeleteModule = viewModel::deleteLearningModule,
                                    modifier = mod
                                )

                                EvasoftDestination.FORMS -> FormatosScreen(
                                    currentUserName = session.displayName,
                                    isSuperAdmin = session.isSuperAdmin,
                                    canApprove = session.canApproveDocuments,
                                    formRecordsState = formRecordsState,
                                    employees = employees,
                                    isBusy = isBusy,
                                    onSaveFormRecord = viewModel::saveFormRecord,
                                    onUpdateStatus = viewModel::updateFormStatus,
                                    onSubmitForApproval = { opsViewModel.submitForApproval("formRecords", it.id, session.displayName, it.folioCode) },
                                    onDeleteForm = viewModel::deleteFormRecord,
                                    onExportFormPdf = { viewModel.exportFormPdf(context, it, shareAfter = true) },
                                    modifier = mod
                                )

                                EvasoftDestination.FOLIOS -> FoliosScreen(
                                    foliosState = foliosState,
                                    employees = employees,
                                    isBusy = isBusy,
                                    onSaveFolio = viewModel::saveFolio,
                                    onUpdateStatus = viewModel::updateFolioStatus,
                                    onDeleteFolio = viewModel::deleteFolio,
                                    modifier = mod
                                )

                                EvasoftDestination.GOALS -> MetasScreen(
                                    goalsState = goalsState,
                                    isBusy = isBusy,
                                    onSaveGoal = viewModel::saveGoal,
                                    onIncrementGoal = { viewModel.incrementGoal(it) },
                                    onCompleteGoal = { viewModel.markGoalCompleted(it) },
                                    onDeleteGoal = viewModel::deleteGoal,
                                    modifier = mod
                                )

                                EvasoftDestination.TEAM -> EquipoScreen(
                                    isSuperAdmin = session.isSuperAdmin,
                                    employeesState = employeesState,
                                    directoryUsersState = directoryUsersState,
                                    isBusy = isBusy,
                                    onSaveEmployee = viewModel::saveEmployee,
                                    onToggleEmployee = viewModel::toggleEmployeeActive,
                                    onDeleteEmployee = viewModel::deleteEmployee,
                                    onSaveDirectoryUser = viewModel::saveDirectoryUser,
                                    onToggleDirectoryUser = viewModel::toggleDirectoryUserActive,
                                    onDeleteDirectoryUser = viewModel::deleteDirectoryUser,
                                    modifier = mod
                                )

                                EvasoftDestination.CLOUD -> CloudScreen(
                                    activeSession = session,
                                    employeesState = employeesState,
                                    goalsState = goalsState,
                                    foliosState = foliosState,
                                    directoryUsersState = directoryUsersState,
                                    lastExport = lastExport,
                                    isBusy = isBusy,
                                    onSeedInitialData = { viewModel.seedInitialData() },
                                    onExportCsv = { viewModel.exportCsv(context) },
                                    onExportPdf = { viewModel.exportPdf(context) },
                                    onSignOut = doSignOut,
                                    modifier = mod
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
