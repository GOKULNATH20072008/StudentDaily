package com.example.studentdaily

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.studentdaily.data.AppClock
import com.example.studentdaily.data.AppDatabase
import com.example.studentdaily.ui.NavRoutes
import com.example.studentdaily.ui.screen.*
import com.example.studentdaily.ui.theme.StudentdailyTheme
import com.example.studentdaily.ui.viewmodel.*

class MainActivity : ComponentActivity() {
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                refreshNotificationPermissionState()
            } else {
                val permanentlyDenied = notificationPrefs.getBoolean("notification_permanently_denied", false)
                if (!permanentlyDenied && !shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
                    // First permanent denial: remember it and do not prompt again until user changes settings manually
                    notificationPrefs.edit().putBoolean("notification_permanently_denied", true).apply()
                } else {
                    refreshNotificationPermissionState()
                }
            }
        }

    private var notificationPermissionState by mutableStateOf(NotificationPermissionState.REQUESTABLE)

    private val notificationPrefs by lazy {
        getSharedPreferences("student_daily_prefs", Context.MODE_PRIVATE)
    }

    override fun onResume() {
        super.onResume()
        AppClock.refresh()
        refreshNotificationPermissionState()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        refreshNotificationPermissionState()

        enableEdgeToEdge()
        setContent {
            val context = this
            val database = remember { AppDatabase.getInstance(context) }
            val factory = remember { ViewModelFactory(database, application) }

            val attendanceViewModel: AttendanceViewModel = viewModel(factory = factory)
            val messViewModel: MessViewModel = viewModel(factory = factory)
            val expenseViewModel: ExpenseViewModel = viewModel(factory = factory)
            val backupViewModel: BackupViewModel = viewModel(factory = factory)
            val settingsViewModel: SettingsViewModel = viewModel(factory = factory)
            val academicViewModel: AcademicViewModel = viewModel(factory = factory)
            val plannerViewModel: PlannerViewModel = viewModel(factory = factory)
            val financeViewModel: FinanceViewModel = viewModel(factory = factory)

            val themeMode by settingsViewModel.themeMode.collectAsState()
            val themeStyleKey by settingsViewModel.themeStyle.collectAsState()
            val amoledMode by settingsViewModel.amoledMode.collectAsState()
            val useDarkTheme = when (themeMode) {
                "LIGHT" -> false
                "DARK" -> true
                else -> isSystemInDarkTheme()
            }
            val themeStyle = remember(themeStyleKey) {
                com.example.studentdaily.ui.theme.ThemeStyle.fromKey(themeStyleKey)
            }

            StudentdailyTheme(
                darkTheme = useDarkTheme,
                themeStyle = themeStyle,
                amoledMode = amoledMode
            ) {
                val navController = rememberNavController()

                val tabs = listOf(
                    TabItem("Home", NavRoutes.Home.route, Icons.Default.Home),
                    TabItem("Schedule", NavRoutes.Planner.route, Icons.Default.DateRange),
                    TabItem("Meals", NavRoutes.Mess.route, Icons.Default.Restaurant),
                    TabItem("Money", NavRoutes.Expenses.route, Icons.Default.AccountBalanceWallet),
                    TabItem("Grades", NavRoutes.Academic.route, Icons.Default.School)
                )

                val settings by settingsViewModel.settings.collectAsState(initial = null)

                val currentSettings = settings
                if (currentSettings != null) {
                    val (resolvedStartRoute, initialPlannerMode) = remember(currentSettings.startDestination) {
                        NavRoutes.resolveStartDestination(currentSettings.startDestination)
                    }

                    Scaffold(
                        bottomBar = {
                            val navBackStackEntry by navController.currentBackStackEntryAsState()
                            val currentDestination = navBackStackEntry?.destination
                            
                            // Only show bottom bar on main tabs
                            val showBottomBar = tabs.any { tab -> 
                                currentDestination?.hierarchy?.any { it.route == tab.route || (it.route?.startsWith("planner") == true && tab.route.startsWith("planner")) } == true 
                            }

                            if (showBottomBar) {
                                val isFloating = com.example.studentdaily.ui.theme.StudentTheme.shapes.floatingNavBar
                                val navBarContent: @Composable () -> Unit = {
                                    NavigationBar(
                                        containerColor = if (isFloating) MaterialTheme.colorScheme.surfaceVariant else NavigationBarDefaults.containerColor,
                                        tonalElevation = if (isFloating) 0.dp else NavigationBarDefaults.Elevation
                                    ) {
                                        tabs.forEach { tab ->
                                            NavigationBarItem(
                                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                                label = { Text(tab.label, maxLines = 1) },
                                                selected = currentDestination?.hierarchy?.any {
                                                    it.route == tab.route || (it.route?.startsWith("planner") == true && tab.route.startsWith("planner"))
                                                } == true,
                                                onClick = {
                                                    val alreadySelected = currentDestination?.hierarchy?.any {
                                                        it.route == tab.route ||
                                                            (it.route?.startsWith("planner") == true && tab.route.startsWith("planner"))
                                                    } == true
                                                    if (!alreadySelected) {
                                                        navController.navigate(tab.route) {
                                                            popUpTo(navController.graph.findStartDestination().id) {
                                                                saveState = true
                                                            }
                                                            launchSingleTop = true
                                                            restoreState = true
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }

                                if (isFloating) {
                                    Surface(
                                        modifier = Modifier
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
                                        border = androidx.compose.foundation.BorderStroke(
                                            com.example.studentdaily.ui.theme.StudentTheme.shapes.borderWidth,
                                            MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        navBarContent()
                                    }
                                } else {
                                    navBarContent()
                                }
                            }
                        }
                    ) { innerPadding ->
                        NavHost(
                            navController = navController,
                            startDestination = resolvedStartRoute,
                            modifier = Modifier.padding(innerPadding),
                            enterTransition = {
                                androidx.compose.animation.fadeIn(
                                    animationSpec = androidx.compose.animation.core.tween(
                                        durationMillis = com.example.studentdaily.ui.theme.StudentMotion.PushDurationMs,
                                        easing = com.example.studentdaily.ui.theme.StudentMotion.EaseOutCubic
                                    )
                                )
                            },
                            exitTransition = {
                                androidx.compose.animation.fadeOut(
                                    animationSpec = androidx.compose.animation.core.tween(
                                        durationMillis = com.example.studentdaily.ui.theme.StudentMotion.PopDurationMs,
                                        easing = com.example.studentdaily.ui.theme.StudentMotion.EaseOutCubic
                                    )
                                )
                            },
                            popEnterTransition = {
                                androidx.compose.animation.fadeIn(
                                    animationSpec = androidx.compose.animation.core.tween(
                                        durationMillis = com.example.studentdaily.ui.theme.StudentMotion.PushDurationMs,
                                        easing = com.example.studentdaily.ui.theme.StudentMotion.EaseOutCubic
                                    )
                                )
                            },
                            popExitTransition = {
                                androidx.compose.animation.fadeOut(
                                    animationSpec = androidx.compose.animation.core.tween(
                                        durationMillis = com.example.studentdaily.ui.theme.StudentMotion.PopDurationMs,
                                        easing = com.example.studentdaily.ui.theme.StudentMotion.EaseOutCubic
                                    )
                                )
                            }
                        ) {
                            composable(NavRoutes.Home.route) {
                                HomeScreen(
                                    attendanceViewModel = attendanceViewModel,
                                    messViewModel = messViewModel,
                                    expenseViewModel = expenseViewModel,
                                    settingsViewModel = settingsViewModel,
                                    plannerViewModel = plannerViewModel,
                                    onNavigate = { route -> navController.navigate(route) }
                                )
                            }
                            composable(
                                route = NavRoutes.Planner.routeDefinition,
                                arguments = listOf(navArgument("mode") { 
                                    type = NavType.StringType
                                    nullable = true
                                    defaultValue = initialPlannerMode
                                })
                            ) { backStackEntry ->
                                val mode = backStackEntry.arguments?.getString("mode") ?: initialPlannerMode
                                PlannerScreen(
                                    viewModel = attendanceViewModel,
                                    plannerViewModel = plannerViewModel,
                                    initialMode = mode,
                                    onAddClass = { navController.navigate(NavRoutes.AddClass.route) }
                                )
                            }
                            composable(NavRoutes.Mess.route) {
                                MessScreen(
                                    viewModel = messViewModel,
                                    onAddMenu = { navController.navigate(NavRoutes.AddMenu.route) },
                                    onEditFullWeek = { navController.navigate(NavRoutes.WeekMenuForm.route) }
                                )
                            }
                            composable(NavRoutes.Expenses.route) {
                                FinanceScreen(viewModel = financeViewModel)
                            }
                            composable(NavRoutes.Academic.route) {
                                AcademicScreen(
                                    academicViewModel = academicViewModel,
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }
                            
                            // Quick Add Screens
                            composable(NavRoutes.AddClass.route) {
                                AddClassScreen(viewModel = attendanceViewModel, onBack = { navController.popBackStack() })
                            }
                            composable(NavRoutes.AddMenu.route) {
                                AddMenuScreen(viewModel = messViewModel, onBack = { navController.popBackStack() })
                            }
                            composable(NavRoutes.AddExpense.route) {
                                AddExpenseScreen(viewModel = expenseViewModel, onBack = { navController.popBackStack() })
                            }
                            composable(NavRoutes.WeekMenuForm.route) {
                                WeekMenuFormScreen(viewModel = messViewModel, onBack = { navController.popBackStack() })
                            }
                            composable(NavRoutes.Settings.route) {
                                SettingsScreen(
                                    backupViewModel = backupViewModel,
                                    settingsViewModel = settingsViewModel,
                                    notificationPermissionState = notificationPermissionState,
                                    onRequestNotificationPermission = { requestNotificationPermission() },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun refreshNotificationPermissionState() {
        val permission = Manifest.permission.POST_NOTIFICATIONS
        notificationPermissionState = when {
            ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED ->
                NotificationPermissionState.GRANTED
            shouldShowRequestPermissionRationale(permission) ||
                !notificationPrefs.getBoolean(KEY_NOTIFICATION_PERMISSION_REQUESTED, false) ->
                NotificationPermissionState.REQUESTABLE
            else -> NotificationPermissionState.BLOCKED
        }
    }

    private fun requestNotificationPermission() {
        val permission = Manifest.permission.POST_NOTIFICATIONS
        if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) return
        notificationPrefs.edit().putBoolean(KEY_NOTIFICATION_PERMISSION_REQUESTED, true).apply()
        notificationPermissionLauncher.launch(permission)
    }

    companion object {
        private const val KEY_NOTIFICATION_PERMISSION_REQUESTED = "notification_permission_requested"
    }
}

enum class NotificationPermissionState { GRANTED, REQUESTABLE, BLOCKED }

data class TabItem(val label: String, val route: String, val icon: ImageVector)
