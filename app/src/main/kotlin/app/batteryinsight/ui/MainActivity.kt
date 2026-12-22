package app.batteryinsight.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.painterResource
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import app.batteryinsight.BatteryInsightApp
import app.batteryinsight.R
import app.batteryinsight.telemetry.MonitoringService
import app.batteryinsight.ui.charge.ChargeScreen
import app.batteryinsight.ui.charge.ChargeViewModel
import app.batteryinsight.ui.health.HealthScreen
import app.batteryinsight.ui.health.HealthViewModel
import app.batteryinsight.ui.history.HistoryDetailScreen
import app.batteryinsight.ui.history.HistoryDetailViewModel
import app.batteryinsight.ui.history.HistoryScreen
import app.batteryinsight.ui.history.HistoryViewModel
import app.batteryinsight.ui.onboarding.OnboardingScreen
import app.batteryinsight.ui.onboarding.OnboardingViewModel
import app.batteryinsight.settings.ThemeMode
import app.batteryinsight.ui.settings.SettingsScreen
import app.batteryinsight.ui.settings.SettingsViewModel
import app.batteryinsight.ui.theme.BatteryInsightTheme
import app.batteryinsight.ui.use.UseScreen
import app.batteryinsight.ui.use.UseViewModel
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.viewmodel.initializer

private sealed class Destination(val route: String, val labelRes: Int) {
    data object Charge : Destination("charge", R.string.nav_charge)
    data object Use : Destination("use", R.string.nav_use)
    data object Health : Destination("health", R.string.nav_health)
    data object History : Destination("history", R.string.nav_history)
    data object Settings : Destination("settings", R.string.nav_settings)
}

class MainActivity : ComponentActivity() {
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    @OptIn(
        androidx.compose.material3.ExperimentalMaterial3Api::class,
        androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    )
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MonitoringService.start(this)

        val app = application as BatteryInsightApp
        setContent {
            val settings by app.settingsRepository.settings.collectAsState(initial = null)
            val themeMode = settings?.themeMode ?: ThemeMode.SYSTEM
            val darkTheme = when (themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK, ThemeMode.AMOLED -> true
                ThemeMode.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
            }
            // System bar icons follow the app's theme, not the system's.
            LaunchedEffect(darkTheme) {
                val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme }
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
            }
            BatteryInsightTheme(themeMode = themeMode, darkTheme = darkTheme) {
                // Onboarding has no Scaffold; this gives it the themed background and text color.
                Surface(color = MaterialTheme.colorScheme.background) {
                    AppRoot(app, onRequestNotificationPermission = ::requestNotificationPermissionIfNeeded)
                }
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

@Composable
private fun AppRoot(app: BatteryInsightApp, onRequestNotificationPermission: () -> Unit) {
    val settings by app.settingsRepository.settings.collectAsState(initial = null)
    when (val s = settings) {
        null -> Unit
        else -> if (!s.onboardingCompleted) {
            val vm: OnboardingViewModel = viewModel(factory = viewModelFactory {
                initializer { OnboardingViewModel(app.settingsRepository) }
            })
            OnboardingScreen(
                viewModel = vm,
                onRequestNotificationPermission = onRequestNotificationPermission,
                onFinished = {},
            )
        } else {
            MainScaffold(app)
        }
    }
}

@OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
private fun MainScaffold(app: BatteryInsightApp) {
    val navController = rememberNavController()
    val destinations = listOf(Destination.Charge, Destination.Use, Destination.Health, Destination.History)

    var overflowOpen by remember { mutableStateOf(false) }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route
    val isDetail = route == Destination.Settings.route || route?.startsWith("history/") == true

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = {
                    val labelRes = destinations.find { it.route == route }?.labelRes
                        ?: if (route == "settings") R.string.nav_settings else if (route?.startsWith("history/") == true) R.string.title_session else R.string.app_name
                    Text(stringResource(labelRes))
                },
                navigationIcon = {
                    if (isDetail) {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.cd_back))
                        }
                    }
                },
                actions = {
                    if (!isDetail) {
                        IconButton(onClick = { overflowOpen = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.cd_more_options))
                        }
                        DropdownMenu(expanded = overflowOpen, onDismissRequest = { overflowOpen = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.nav_settings)) },
                                leadingIcon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                                onClick = {
                                    overflowOpen = false
                                    navController.navigate(Destination.Settings.route) { launchSingleTop = true }
                                },
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (!isDetail) Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            NavigationBar {
                val currentDestination = backStackEntry?.destination
                destinations.forEach { destination ->
                    val selected = currentDestination?.hierarchy?.any { it.route == destination.route } == true
                    NavigationBarItem(
                        selected = selected,
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(painterResource(iconFor(destination)), contentDescription = null) },
                        label = { Text(stringResource(destination.labelRes)) },
                    )
                }
            }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Destination.Charge.route,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
        ) {
            composable(Destination.Charge.route) {
                val vm: ChargeViewModel = viewModel(factory = viewModelFactory {
                    initializer { ChargeViewModel(app, app.repository, app.settingsRepository) }
                })
                ChargeScreen(vm)
            }
            composable(Destination.Use.route) {
                val vm: UseViewModel = viewModel(factory = viewModelFactory {
                    initializer { UseViewModel(app, app.repository) }
                })
                UseScreen(vm)
            }
            composable(Destination.Health.route) {
                val vm: HealthViewModel = viewModel(factory = viewModelFactory {
                    initializer { HealthViewModel(app.repository, app.settingsRepository) }
                })
                HealthScreen(vm)
            }
            composable(Destination.History.route) {
                val vm: HistoryViewModel = viewModel(factory = viewModelFactory {
                    initializer { HistoryViewModel(app.repository) }
                })
                HistoryScreen(vm, onOpenSession = { id -> navController.navigate("history/$id") })
            }
            composable(
                "history/{sessionId}",
                arguments = listOf(navArgument("sessionId") { type = NavType.LongType }),
            ) { backStackEntry ->
                val sessionId = backStackEntry.arguments!!.getLong("sessionId")
                val vm: HistoryDetailViewModel = viewModel(
                    key = "detail-$sessionId",
                    factory = viewModelFactory { initializer { HistoryDetailViewModel(app.repository, sessionId) } },
                )
                HistoryDetailScreen(vm, onDeleted = { navController.popBackStack() })
            }
            composable(Destination.Settings.route) {
                val vm: SettingsViewModel = viewModel(factory = viewModelFactory {
                    initializer { SettingsViewModel(app, app.repository, app.settingsRepository) }
                })
                SettingsScreen(vm)
            }
        }
    }
}

private fun iconFor(destination: Destination) = when (destination) {
    Destination.Charge -> R.drawable.ic_bolt
    Destination.Use -> R.drawable.ic_bar_chart
    Destination.Health -> R.drawable.ic_monitor_heart
    Destination.History -> R.drawable.ic_history
    Destination.Settings -> error("Settings is not a bottom navigation destination")
}
