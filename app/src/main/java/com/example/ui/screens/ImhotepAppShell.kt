package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.auth.signOutUser
import com.example.data.catalog.ProcedureGuide
import com.example.data.repository.ImhotepRepository
import com.example.sensors.BleGattStatus
import com.example.sensors.LiveStepTelemetry
import com.example.sensors.SamsungWatchManager
import com.example.sensors.WearableStepSensorManager
import com.example.ui.theme.BasaltSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PharaohGold
import com.example.ui.theme.SandstoneMuted
import com.example.ui.theme.ScarabCyan
import com.example.ui.viewmodel.ImhotepViewModel
import com.google.firebase.firestore.FirebaseFirestore

private data class ImhotepTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val IMHOTEP_TABS = listOf(
    ImhotepTab("sanctum", R.string.nav_sanctum, Icons.Filled.Home, Icons.Outlined.Home),
    ImhotepTab("portals", R.string.nav_portals, Icons.Filled.Link, Icons.Outlined.Link),
    ImhotepTab("vitals", R.string.nav_vitals, Icons.Filled.MonitorHeart, Icons.Outlined.MonitorHeart),
    ImhotepTab("guides", R.string.nav_guides, Icons.Filled.MedicalServices, Icons.Outlined.MedicalServices),
    ImhotepTab("costs", R.string.nav_costs, Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet)
)

@Composable
fun ImhotepAppShell(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: ImhotepViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ImhotepViewModel(
                    repository = ImhotepRepository(db),
                    currentUserId = currentUserId,
                    userDisplayName = userDisplayName,
                    userEmail = userEmail
                )
            }
        }
    )

    val workspace by viewModel.workspaceState.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    var sensorTrigger by remember { mutableIntStateOf(0) }
    val hasActivityPerm = remember(context, sensorTrigger) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }
    val stepFlow = remember(context, hasActivityPerm) {
        if (hasActivityPerm) {
            WearableStepSensorManager.observeStepCounter(context)
        } else {
            kotlinx.coroutines.flow.flowOf(
                LiveStepTelemetry(
                    sensorAvailable = WearableStepSensorManager.isStepCounterAvailable(context),
                    totalBootSteps = 0
                )
            )
        }
    }
    val stepTelemetry by stepFlow.collectAsStateWithLifecycle(
        initialValue = LiveStepTelemetry(
            sensorAvailable = WearableStepSensorManager.isStepCounterAvailable(context),
            totalBootSteps = 0
        )
    )

    val samsungWatchManager = remember(context, viewModel) {
        SamsungWatchManager(context) { payload ->
            viewModel.logWearableReading(
                metricType = payload.metricType,
                value = payload.value,
                unit = payload.unit,
                contextTag = if (payload.metricType == "STEPS") "ACTIVE" else "RESTING",
                deviceName = payload.deviceName
            )
        }
    }
    DisposableEffect(samsungWatchManager) {
        onDispose { samsungWatchManager.release() }
    }
    val samsungWatchState by samsungWatchManager.state.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearActionMessage()
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "sanctum"
    var selectedGuideForCost by remember { mutableStateOf<ProcedureGuide?>(null) }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo("sanctum") { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianVoid,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = BasaltSurface,
                        tonalElevation = 4.dp
                    ) {
                        IMHOTEP_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(id = tab.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(id = tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ScarabCyan,
                                    selectedTextColor = ScarabCyan,
                                    indicatorColor = ScarabCyan.copy(alpha = 0.16f),
                                    unselectedIconColor = SandstoneMuted,
                                    unselectedTextColor = SandstoneMuted
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.route}")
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
                    NavigationRail(
                        containerColor = BasaltSurface
                    ) {
                        IMHOTEP_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(id = tab.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(id = tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ScarabCyan,
                                    selectedTextColor = PharaohGold,
                                    indicatorColor = ScarabCyan.copy(alpha = 0.16f),
                                    unselectedIconColor = SandstoneMuted,
                                    unselectedTextColor = SandstoneMuted
                                ),
                                modifier = Modifier.testTag("rail_tab_${tab.route}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = "sanctum"
                    ) {
                        composable("sanctum") {
                            SanctumScreen(
                                userName = userDisplayName,
                                workspace = workspace,
                                liveSteps = stepTelemetry.totalBootSteps,
                                stepSensorAvailable = stepTelemetry.sensorAvailable,
                                liveWatchHeartRate = samsungWatchState.liveHeartRateBpm,
                                watchNodeConnected = samsungWatchState.wearNodes.isNotEmpty() ||
                                    samsungWatchState.bleGattStatus == BleGattStatus.CONNECTED_STREAMING,
                                isBusy = isBusy,
                                onNavigateTab = ::navigateToTab,
                                onToggleReminder = { viewModel.toggleAppointmentReminder(it) },
                                onSyncAllPortals = { list -> list.forEach { viewModel.syncAccount(it) } },
                                onLoadSampleWorkspace = { viewModel.loadSampleWorkspace() },
                                onSignOut = {
                                    signOutUser(credentialManager = credentialManager, scope = scope)
                                }
                            )
                        }
                        composable("portals") {
                            PortalsAndRecordsScreen(
                                workspace = workspace,
                                viewModel = viewModel
                            )
                        }
                        composable("vitals") {
                            WearablesScreen(
                                workspace = workspace,
                                liveSteps = stepTelemetry.totalBootSteps,
                                stepSensorAvailable = stepTelemetry.sensorAvailable,
                                onActivityPermissionGranted = { sensorTrigger++ },
                                samsungWatchState = samsungWatchState,
                                samsungWatchManager = samsungWatchManager,
                                viewModel = viewModel
                            )
                        }
                        composable("guides") {
                            ProcedureGuideScreen(
                                workspace = workspace,
                                viewModel = viewModel,
                                onEstimateCostForGuide = { guide ->
                                    selectedGuideForCost = guide
                                    navigateToTab("costs")
                                }
                            )
                        }
                        composable("costs") {
                            CostNavigatorScreen(
                                workspace = workspace,
                                viewModel = viewModel,
                                initialGuideForCost = selectedGuideForCost
                            )
                        }
                    }
                }
            }
        }
    }
}
