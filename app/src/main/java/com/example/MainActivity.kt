package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppDestination
import com.example.ui.AuthMode
import com.example.ui.PrismaUiState
import com.example.ui.PrismaViewModel
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.EyebrowText
import com.example.ui.components.SelectorDropdown
import com.example.ui.screens.ActionsScreen
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.CohortsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.PublicSurveyScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SurveysScreen
import com.example.ui.screens.TechnicalScreen
import com.example.ui.theme.PrismaErgoTheme
import com.example.ui.theme.SafetyAmber
import com.example.ui.theme.SafetyAmberDark
import com.example.ui.theme.SlateBackground
import com.example.ui.theme.SlateDeep
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SlateLine
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PrismaErgoTheme {
                PrismaRootApp()
            }
        }
    }
}

private fun iconForDestination(dest: AppDestination): ImageVector = when (dest) {
    AppDestination.DASHBOARD -> Icons.Filled.Dashboard
    AppDestination.COHORTS -> Icons.Filled.Groups
    AppDestination.SURVEYS -> Icons.Filled.QrCode2
    AppDestination.TECHNICAL -> Icons.Filled.Build
    AppDestination.ACTIONS -> Icons.Filled.Checklist
    AppDestination.REPORTS -> Icons.AutoMirrored.Filled.Assignment
    AppDestination.ADMIN -> Icons.Filled.AdminPanelSettings
}

@Composable
fun PrismaRootApp(vm: PrismaViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        vm.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (val auth = state.authMode) {
            AuthMode.Login -> {
                LoginScreen(
                    hasCustomPassword = state.hasCustomPassword,
                    errorMessage = state.loginError,
                    availableCohorts = state.domain?.cohorts?.map { it.entity } ?: emptyList(),
                    onDemoLogin = vm::loginDemo,
                    onPasswordLogin = vm::loginWithPassword,
                    onOpenSurveyByToken = vm::openPublicSurveyByToken,
                )
            }

            is AuthMode.PublicSurvey -> {
                PublicSurveyScreen(
                    cohort = auth.cohort,
                    study = auth.study,
                    submitted = auth.submitted,
                    onSubmit = vm::submitPublicSurvey,
                    onExit = {
                        if (state.currentTab == AppDestination.SURVEYS && state.domain != null) {
                            vm.returnFromSurveyToPanel()
                        } else {
                            vm.closePublicSurvey()
                        }
                    },
                )
            }

            AuthMode.TechnicalPanel -> {
                TechnicalShell(
                    state = state,
                    snackbarHostState = snackbarHostState,
                    onSelectTab = vm::selectTab,
                    onSelectCohort = vm::selectCohort,
                    onLogout = vm::logout,
                    onCreateCohort = vm::createCohort,
                    onCreateTask = vm::createTask,
                    onUpdateTaskExposures = vm::updateTaskExposures,
                    onDeleteTask = vm::deleteTask,
                    onOpenSurvey = vm::openPublicSurveyByToken,
                    onShowMessage = { msg -> /* snackbar triggered via flow if needed */ },
                    onSelectMethod = vm::selectMethod,
                    onCalculateReba = vm::previewReba,
                    onCalculateOwas = vm::previewOwas,
                    onCalculateNiosh = vm::previewNiosh,
                    onCalculateRula = vm::previewRula,
                    onCalculateEpr = vm::previewEpr,
                    onSavePreview = vm::saveTechnicalPreview,
                    onRelinkEval = vm::relinkTechnicalEval,
                    onDeleteEval = vm::deleteTechnicalEval,
                    onCreateAction = vm::createActionPlan,
                    onUpdateAction = vm::updateActionPlan,
                    onDeleteAction = vm::deleteActionPlan,
                    onCreateRootCause = vm::createRootCause,
                    onDeleteRootCause = vm::deleteRootCause,
                    onExportPdf = { vm.exportPdfReport(context) },
                    onExportJson = { vm.exportJsonReport(context) },
                    onUpdateStudy = vm::updateStudyInfo,
                    onIssueLicense = vm::issueLicense,
                    onToggleLicense = vm::toggleLicense,
                    onSetCustomPassword = vm::setCustomPassword,
                    onClearCustomPassword = vm::clearCustomPassword,
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TechnicalShell(
    state: PrismaUiState,
    snackbarHostState: SnackbarHostState,
    onSelectTab: (AppDestination) -> Unit,
    onSelectCohort: (Int) -> Unit,
    onLogout: () -> Unit,
    onCreateCohort: (String, String, String, Int, String, String, String, () -> Unit) -> Unit,
    onCreateTask: (Int, String, Int, String, String, String, List<String>, () -> Unit) -> Unit,
    onUpdateTaskExposures: (Int, List<String>) -> Unit,
    onDeleteTask: (Int) -> Unit,
    onOpenSurvey: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    onSelectMethod: (com.example.domain.TechMethod) -> Unit,
    onCalculateReba: (Int, String, Int, Int, Int, Int, Int, Int, Int, Int, Int) -> Unit,
    onCalculateOwas: (Int, String, Int, Int, Int, Int, List<com.example.domain.OwasSample>) -> Unit,
    onCalculateNiosh: (Int, String, Double, Double, Double, Double, Double, Double, String, String, String) -> Unit,
    onCalculateRula: (Int, String, Int, Int, Int, Int, Int, Int, Int, Int, Int) -> Unit,
    onCalculateEpr: (Int, String, String, Int, Boolean) -> Unit,
    onSavePreview: () -> Unit,
    onRelinkEval: (Int, Int) -> Unit,
    onDeleteEval: (Int) -> Unit,
    onCreateAction: (Int, String, String, String, Int, String, String, String, String, Double, String, () -> Unit) -> Unit,
    onUpdateAction: (com.example.data.ActionPlanEntity, String, Double?, Int?, Boolean, String) -> Unit,
    onDeleteAction: (Int) -> Unit,
    onCreateRootCause: (Int, String, String, String, String, String, String, () -> Unit) -> Unit,
    onDeleteRootCause: (Int) -> Unit,
    onExportPdf: () -> Unit,
    onExportJson: () -> Unit,
    onUpdateStudy: (String, String, String, String, String, Int) -> Unit,
    onIssueLicense: (String, String, Int, String, () -> Unit) -> Unit,
    onToggleLicense: (com.example.data.LicenseEntity) -> Unit,
    onSetCustomPassword: (String, () -> Unit) -> Unit,
    onClearCustomPassword: () -> Unit,
) {
    if (state.currentTab != AppDestination.DASHBOARD) {
        BackHandler { onSelectTab(AppDestination.DASHBOARD) }
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackScope = rememberCoroutineScope()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 840.dp
        val isMedium = maxWidth >= 600.dp

        val primaryTabs = listOf(
            AppDestination.DASHBOARD,
            AppDestination.COHORTS,
            AppDestination.SURVEYS,
            AppDestination.TECHNICAL,
            AppDestination.ACTIONS,
        )

        val shellContent: @Composable () -> Unit = {
            Scaffold(
                containerColor = SlateBackground,
                topBar = {
                    Surface(color = Color.White, shadowElevation = 1.dp) {
                        Column {
                            TopAppBar(
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = Color.White,
                                    titleContentColor = SlateInk,
                                ),
                                navigationIcon = {
                                    if (!isMedium) {
                                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                            Icon(Icons.Filled.Menu, contentDescription = "Abrir menú")
                                        }
                                    }
                                },
                                title = {
                                    Column {
                                        EyebrowText("PREVENCIÓN · ERGONOMÍA · OBRA", color = SafetyAmberDark)
                                        Text(
                                            text = state.currentTab.title,
                                            style = MaterialTheme.typography.titleLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                },
                                actions = {
                                    IconButton(
                                        onClick = onLogout,
                                        modifier = Modifier.testTag("logout_button"),
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Cerrar sesión")
                                    }
                                },
                            )
                            val cohorts = state.domain?.cohorts.orEmpty()
                            if (cohorts.isNotEmpty()) {
                                val active = state.activeCohort
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        "Colectivo activo:",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    SelectorDropdown(
                                        label = "",
                                        selectedText = active?.let { "${it.entity.code} · ${it.entity.name}" } ?: "",
                                        options = cohorts.map { it.entity.id to "${it.entity.code} · ${it.entity.name}" },
                                        onSelected = onSelectCohort,
                                        modifier = Modifier.weight(1f),
                                        testTag = "global_cohort_selector",
                                    )
                                }
                            }
                            HorizontalDivider(color = SlateLine)
                        }
                    }
                },
                bottomBar = {
                    if (!isMedium) {
                        NavigationBar(
                            containerColor = SlateDeep,
                            contentColor = Color.White,
                        ) {
                            primaryTabs.forEach { dest ->
                                val selected = state.currentTab == dest
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { onSelectTab(dest) },
                                    modifier = Modifier.testTag("bottom_nav_${dest.name.lowercase()}"),
                                    icon = { Icon(iconForDestination(dest), contentDescription = dest.title) },
                                    label = {
                                        Text(
                                            text = when (dest) {
                                                AppDestination.DASHBOARD -> "Obra"
                                                AppDestination.COHORTS -> "Tareas"
                                                AppDestination.SURVEYS -> "QR"
                                                AppDestination.TECHNICAL -> "Técnica"
                                                AppDestination.ACTIONS -> "Mejora"
                                                else -> dest.title
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = SlateDeep,
                                        selectedTextColor = SafetyAmber,
                                        indicatorColor = SafetyAmber,
                                        unselectedIconColor = Color(0xFF94A3B8),
                                        unselectedTextColor = Color(0xFF94A3B8),
                                    ),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (isMedium) {
                        NavigationRail(
                            containerColor = SlateDeep,
                            contentColor = Color.White,
                            modifier = Modifier.fillMaxHeight(),
                        ) {
                            Spacer(Modifier.height(12.dp))
                            Image(
                                painter = painterResource(id = R.drawable.ic_launcher_art_1796849143521),
                                contentDescription = "PRISMA-ERGO",
                                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(8.dp)),
                            )
                            Spacer(Modifier.height(16.dp))
                            AppDestination.entries.forEach { dest ->
                                val selected = state.currentTab == dest
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { onSelectTab(dest) },
                                    icon = { Icon(iconForDestination(dest), contentDescription = dest.title) },
                                    label = { Text(dest.code, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = SlateDeep,
                                        selectedTextColor = SafetyAmber,
                                        indicatorColor = SafetyAmber,
                                        unselectedIconColor = Color(0xFF94A3B8),
                                        unselectedTextColor = Color(0xFF94A3B8),
                                    ),
                                )
                            }
                        }
                    }

                    val domain = state.domain
                    if (domain == null) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = SafetyAmber)
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Column(
                                modifier = Modifier.widthIn(max = 1100.dp).fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                DisclaimerBanner()

                                when (state.currentTab) {
                                    AppDestination.DASHBOARD -> DashboardScreen(
                                        summary = domain.summary,
                                        cohorts = domain.cohorts,
                                        activeCohortId = state.selectedCohortId,
                                        isWideLayout = isWide,
                                        onSelectCohort = onSelectCohort,
                                        onNavigate = onSelectTab,
                                    )

                                    AppDestination.COHORTS -> CohortsScreen(
                                        cohort = state.activeCohort,
                                        onCreateCohort = onCreateCohort,
                                        onCreateTask = onCreateTask,
                                        onUpdateTaskExposures = onUpdateTaskExposures,
                                        onDeleteTask = onDeleteTask,
                                    )

                                    AppDestination.SURVEYS -> SurveysScreen(
                                        cohort = state.activeCohort,
                                        minAnonResponses = domain.study.minAnonResponses,
                                        onOpenSurveyForCohort = onOpenSurvey,
                                        onShowMessage = { msg ->
                                            snackScope.launch { snackbarHostState.showSnackbar(msg) }
                                            onShowMessage(msg)
                                        },
                                    )

                                    AppDestination.TECHNICAL -> TechnicalScreen(
                                        cohort = state.activeCohort,
                                        selectedMethod = state.selectedMethod,
                                        preview = state.techPreview,
                                        onSelectMethod = onSelectMethod,
                                        onCalculateReba = onCalculateReba,
                                        onCalculateOwas = onCalculateOwas,
                                        onCalculateNiosh = onCalculateNiosh,
                                        onCalculateRula = onCalculateRula,
                                        onCalculateEpr = onCalculateEpr,
                                        onSavePreview = onSavePreview,
                                        onRelinkEval = onRelinkEval,
                                        onDeleteEval = onDeleteEval,
                                    )

                                    AppDestination.ACTIONS -> ActionsScreen(
                                        cohort = state.activeCohort,
                                        onCreateAction = onCreateAction,
                                        onUpdateAction = onUpdateAction,
                                        onDeleteAction = onDeleteAction,
                                        onCreateRootCause = onCreateRootCause,
                                        onDeleteRootCause = onDeleteRootCause,
                                    )

                                    AppDestination.REPORTS -> ReportsScreen(
                                        study = domain.study,
                                        cohort = state.activeCohort,
                                        onExportPdf = onExportPdf,
                                        onExportJson = onExportJson,
                                    )

                                    AppDestination.ADMIN -> AdminScreen(
                                        study = domain.study,
                                        activeLicense = domain.activeLicense,
                                        allLicenses = domain.allLicenses,
                                        securityEvents = domain.securityEvents,
                                        hasCustomPassword = state.hasCustomPassword,
                                        onUpdateStudy = onUpdateStudy,
                                        onIssueLicense = onIssueLicense,
                                        onToggleLicense = onToggleLicense,
                                        onSetCustomPassword = onSetCustomPassword,
                                        onClearCustomPassword = onClearCustomPassword,
                                    )
                                }
                                Spacer(Modifier.height(24.dp))
                            }
                        }
                    }
                }
            }
        }

        if (isMedium) {
            shellContent()
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = SlateDeep,
                        drawerContentColor = Color.White,
                        modifier = Modifier.width(280.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_launcher_art_1796849143521),
                                contentDescription = null,
                                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)),
                            )
                            Column {
                                Text("PRISMA-ERGO", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                EyebrowText("CONSTRUCCIÓN", color = SafetyAmber)
                            }
                        }
                        HorizontalDivider(color = Color(0xFF1E293B))
                        Spacer(Modifier.height(8.dp))
                        AppDestination.entries.forEach { dest ->
                            NavigationDrawerItem(
                                label = { Text("${dest.code}  ${dest.title}") },
                                selected = state.currentTab == dest,
                                onClick = {
                                    onSelectTab(dest)
                                    scope.launch { drawerState.close() }
                                },
                                icon = { Icon(iconForDestination(dest), contentDescription = null) },
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                                colors = NavigationDrawerItemDefaults.colors(
                                    selectedContainerColor = SafetyAmber,
                                    selectedIconColor = SlateDeep,
                                    selectedTextColor = SlateDeep,
                                    unselectedIconColor = Color(0xFF94A3B8),
                                    unselectedTextColor = Color(0xFFCBD5E1),
                                ),
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        HorizontalDivider(color = Color(0xFF1E293B))
                        Text(
                            text = "Versión 2.2.1 · Edición Construcción",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF64748B),
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                },
                content = shellContent,
            )
        }
    }
}
