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
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Group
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
import com.example.data.EvasoftRepository
import com.example.data.UiState
import com.example.ui.EvasoftViewModel
import com.example.ui.components.LoadingStateView
import com.example.ui.screens.AccessDeniedScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CloudScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.EquipoScreen
import com.example.ui.screens.FoliosScreen
import com.example.ui.screens.MetasScreen
import com.example.ui.theme.GrupoEvasoftTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

enum class EvasoftTab(
    val label: String,
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Inicio", "Grupo Evasoft", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    FOLIOS("Folios", "Folios y Evidencias", Icons.AutoMirrored.Rounded.Assignment, Icons.AutoMirrored.Outlined.Assignment),
    GOALS("Metas", "Metas y KPIs", Icons.Rounded.Flag, Icons.Outlined.Flag),
    TEAM("Equipo", "Empleados y Accesos", Icons.Rounded.Group, Icons.Outlined.Group),
    CLOUD("Nube", "Nube y Reportes", Icons.Rounded.CloudDone, Icons.Outlined.CloudQueue)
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
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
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
        key = userUid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                EvasoftViewModel(repository = EvasoftRepository(db))
            }
        }
    )

    val accessState by viewModel.accessState.collectAsStateWithLifecycle()
    val employeesState by viewModel.employees.collectAsStateWithLifecycle()
    val goalsState by viewModel.goals.collectAsStateWithLifecycle()
    val foliosState by viewModel.folios.collectAsStateWithLifecycle()
    val directoryUsersState by viewModel.directoryUsers.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val lastExport by viewModel.lastExport.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val doSignOut: () -> Unit = {
        performSignOut(credentialManager = credentialManager, scope = scope)
    }

    when (val access = accessState) {
        AccessCheckState.Checking -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                LoadingStateView()
            }
            return
        }

        is AccessCheckState.Denied -> {
            AccessDeniedScreen(
                email = access.email,
                reason = access.reason,
                onRetry = { viewModel.verifyAccessAndSeed() },
                onSignOut = doSignOut
            )
            return
        }

        is AccessCheckState.Authorized -> {
            val session = access.session
            var currentTab by rememberSaveable { mutableStateOf(EvasoftTab.HOME) }
            if (currentTab != EvasoftTab.HOME) {
                BackHandler { currentTab = EvasoftTab.HOME }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        CenterAlignedTopAppBar(
                            title = {
                                Text(
                                    text = currentTab.title,
                                    style = MaterialTheme.typography.titleLarge
                                )
                            },
                            actions = {
                                IconButton(onClick = doSignOut) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                                        contentDescription = "Cerrar sesión de Google"
                                    )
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
                                EvasoftTab.entries.forEach { tab ->
                                    val selected = tab == currentTab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label, maxLines = 1) }
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useRail) {
                            NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                                EvasoftTab.entries.forEach { tab ->
                                    val selected = tab == currentTab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label, maxLines = 1) }
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            val contentModifier = Modifier.widthIn(max = 860.dp)
                            when (currentTab) {
                                EvasoftTab.HOME -> DashboardScreen(
                                    userName = session.displayName,
                                    isSuperAdmin = session.isSuperAdmin,
                                    employeesState = employeesState,
                                    goalsState = goalsState,
                                    foliosState = foliosState,
                                    directoryUsersState = directoryUsersState,
                                    isBusy = isBusy,
                                    onNavigateFolios = { currentTab = EvasoftTab.FOLIOS },
                                    onNavigateGoals = { currentTab = EvasoftTab.GOALS },
                                    onNavigateTeam = { currentTab = EvasoftTab.TEAM },
                                    onNavigateCloud = { currentTab = EvasoftTab.CLOUD },
                                    onSeedInitialData = { viewModel.seedInitialData() },
                                    onExportCsv = { viewModel.exportCsv(context) },
                                    onExportPdf = { viewModel.exportPdf(context) },
                                    modifier = contentModifier
                                )

                                EvasoftTab.FOLIOS -> FoliosScreen(
                                    foliosState = foliosState,
                                    employees = (employeesState as? UiState.Success)?.data.orEmpty(),
                                    isBusy = isBusy,
                                    onSaveFolio = viewModel::saveFolio,
                                    onUpdateStatus = viewModel::updateFolioStatus,
                                    onDeleteFolio = viewModel::deleteFolio,
                                    modifier = contentModifier
                                )

                                EvasoftTab.GOALS -> MetasScreen(
                                    goalsState = goalsState,
                                    isBusy = isBusy,
                                    onSaveGoal = viewModel::saveGoal,
                                    onIncrementGoal = { viewModel.incrementGoal(it) },
                                    onCompleteGoal = { viewModel.markGoalCompleted(it) },
                                    onDeleteGoal = viewModel::deleteGoal,
                                    modifier = contentModifier
                                )

                                EvasoftTab.TEAM -> EquipoScreen(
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
                                    modifier = contentModifier
                                )

                                EvasoftTab.CLOUD -> CloudScreen(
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
                                    modifier = contentModifier
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
