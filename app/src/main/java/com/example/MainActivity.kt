package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Biotech
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.auth.authStateFlow
import com.example.auth.signOutUser
import com.example.data.LabRepository
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LabProfileScreen
import com.example.ui.screens.ReportDetailScreen
import com.example.ui.screens.ReportEditorScreen
import com.example.ui.screens.ReportsListScreen
import com.example.ui.screens.TestCatalogScreen
import com.example.ui.theme.MaheshwariLabTheme
import com.example.viewmodel.LabViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private const val ROUTE_DASHBOARD = "dashboard"
private const val ROUTE_REPORTS = "reports"
private const val ROUTE_CATALOG = "catalog"
private const val ROUTE_PROFILE = "profile"
private const val ROUTE_EDITOR = "editor"
private const val ROUTE_DETAIL = "detail/{reportId}"

private data class LabNavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val TopDestinations = listOf(
    LabNavDestination(ROUTE_DASHBOARD, "Home", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    LabNavDestination(ROUTE_REPORTS, "Reports", Icons.Rounded.Assignment, Icons.Outlined.Assignment),
    LabNavDestination(ROUTE_CATALOG, "Tests", Icons.Rounded.Biotech, Icons.Outlined.Biotech),
    LabNavDestination(ROUTE_PROFILE, "Lab Info", Icons.Rounded.LocalHospital, Icons.Outlined.LocalHospital)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaheshwariLabTheme {
                MaheshwariLabRoot()
            }
        }
    }
}

@Composable
private fun MaheshwariLabRoot() {
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { /* authStateFlow emits signed-in user automatically */ })
    } else {
        key(user.uid) {
            AuthenticatedLabApp(
                currentUserId = user.uid,
                userEmail = user.email
            )
        }
    }
}

@Composable
private fun AuthenticatedLabApp(
    currentUserId: String,
    userEmail: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val labViewModel: LabViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                LabViewModel(LabRepository(db), currentUserId)
            }
        }
    )

    val profile by labViewModel.labProfile.collectAsStateWithLifecycle()
    val reportsState by labViewModel.reportsState.collectAsStateWithLifecycle()
    val filteredReportsState by labViewModel.filteredReports.collectAsStateWithLifecycle()
    val customTestsState by labViewModel.customTestsState.collectAsStateWithLifecycle()
    val metrics by labViewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val searchQuery by labViewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedFilter by labViewModel.selectedFilter.collectAsStateWithLifecycle()
    val isSaving by labViewModel.isSaving.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(labViewModel) {
        labViewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val isTopLevel = currentRoute in TopDestinations.map { it.route }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(ROUTE_DASHBOARD) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openEditor(reportId: String? = null, panelId: String? = null) {
        val queryParts = buildList {
            if (!reportId.isNullOrBlank()) add("reportId=$reportId")
            if (!panelId.isNullOrBlank()) add("panelId=$panelId")
        }
        val dest = if (queryParts.isEmpty()) ROUTE_EDITOR else "$ROUTE_EDITOR?${queryParts.joinToString("&")}"
        navController.navigate(dest)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavigationRail && isTopLevel) {
                NavigationRail {
                    TopDestinations.forEach { dest ->
                        val selected = currentRoute == dest.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopLevel(dest.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = dest.label
                                )
                            },
                            label = { Text(dest.label) },
                            modifier = Modifier.testTag("nav_rail_${dest.route}")
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                floatingActionButton = {
                    if (currentRoute == ROUTE_DASHBOARD || currentRoute == ROUTE_REPORTS) {
                        ExtendedFloatingActionButton(
                            onClick = { openEditor() },
                            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                            text = { Text("New Report") },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_new_report")
                        )
                    }
                },
                bottomBar = {
                    if (!useNavigationRail && isTopLevel) {
                        NavigationBar(windowInsets = WindowInsets.navigationBars) {
                            TopDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label) },
                                    modifier = Modifier.testTag("nav_bar_${dest.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = ROUTE_DASHBOARD,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    composable(ROUTE_DASHBOARD) {
                        DashboardScreen(
                            profile = profile,
                            metrics = metrics,
                            reportsState = reportsState,
                            onCreateNewReport = { panelId -> openEditor(panelId = panelId) },
                            onOpenReport = { reportId -> navController.navigate("detail/$reportId") },
                            onViewAllReports = { navigateTopLevel(ROUTE_REPORTS) }
                        )
                    }

                    composable(ROUTE_REPORTS) {
                        ReportsListScreen(
                            searchQuery = searchQuery,
                            selectedFilter = selectedFilter,
                            reportsState = filteredReportsState,
                            onSearchChange = labViewModel::updateSearchQuery,
                            onFilterChange = labViewModel::selectFilter,
                            onOpenReport = { reportId -> navController.navigate("detail/$reportId") },
                            onCreateNewReport = { openEditor() }
                        )
                    }

                    composable(ROUTE_CATALOG) {
                        TestCatalogScreen(
                            customTestsState = customTestsState,
                            onLaunchPanelReport = { panelId -> openEditor(panelId = panelId) },
                            onSaveCustomTest = { item -> labViewModel.saveCustomTest(item) },
                            onDeleteCustomTest = { id -> labViewModel.deleteCustomTest(id) }
                        )
                    }

                    composable(ROUTE_PROFILE) {
                        LabProfileScreen(
                            profile = profile,
                            userEmail = userEmail,
                            isSaving = isSaving,
                            onSaveProfile = labViewModel::saveLabProfile,
                            onSignOut = {
                                signOutUser(
                                    credentialManager = credentialManager,
                                    scope = scope
                                )
                            }
                        )
                    }

                    composable(
                        route = "$ROUTE_EDITOR?reportId={reportId}&panelId={panelId}",
                        arguments = listOf(
                            navArgument("reportId") {
                                type = NavType.StringType
                                nullable = true
                                defaultValue = null
                            },
                            navArgument("panelId") {
                                type = NavType.StringType
                                nullable = true
                                defaultValue = null
                            }
                        )
                    ) { entry ->
                        val reportId = entry.arguments?.getString("reportId")
                        val panelId = entry.arguments?.getString("panelId")
                        val existing = remember(reportId, reportsState) {
                            reportId?.let { labViewModel.getReportById(it) }
                        }
                        val customList = (customTestsState as? UiState.Success)?.data.orEmpty()
                        ReportEditorScreen(
                            existingReport = existing,
                            preselectedPanelId = panelId,
                            defaultReportNumber = remember { labViewModel.generateNextReportNumber() },
                            customTests = customList,
                            isSaving = isSaving,
                            onBack = { navController.popBackStack() },
                            onSave = { report, isEdit ->
                                labViewModel.saveReport(report, isEdit) { savedId ->
                                    navController.navigate("detail/$savedId") {
                                        popUpTo(ROUTE_DASHBOARD)
                                    }
                                }
                            }
                        )
                    }

                    composable(
                        route = ROUTE_DETAIL,
                        arguments = listOf(
                            navArgument("reportId") { type = NavType.StringType }
                        )
                    ) { entry ->
                        val reportId = entry.arguments?.getString("reportId").orEmpty()
                        val report = (reportsState as? UiState.Success)?.data
                            ?.firstOrNull { it.id == reportId }
                        ReportDetailScreen(
                            report = report,
                            profile = profile,
                            onBack = { navController.popBackStack() },
                            onEdit = { id -> openEditor(reportId = id) },
                            onDelete = { id ->
                                labViewModel.deleteReport(id) {
                                    navController.popBackStack()
                                }
                            },
                            onSettlePayment = { rep, paid ->
                                labViewModel.settlePayment(rep, paid)
                            },
                            onShowMessage = { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                        )
                    }
                }
            }
        }
    }
}
