package com.agcoding.cartrackingapp.presentation.navigation

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.presentation.attachments.AttachmentsScreen
import com.agcoding.cartrackingapp.presentation.carcomparison.CarComparisonScreen
import com.agcoding.cartrackingapp.presentation.cardetails.CarDetailsScreen
import com.agcoding.cartrackingapp.presentation.carlist.CarListScreen
import com.agcoding.cartrackingapp.presentation.carstatistics.CarStatisticsScreen
import com.agcoding.cartrackingapp.presentation.cartransactions.CarTransactionsScreen
import com.agcoding.cartrackingapp.presentation.cloud.account.CloudAccountScreen
import com.agcoding.cartrackingapp.presentation.cloud.auth.CloudAuthMode
import com.agcoding.cartrackingapp.presentation.cloud.auth.CloudAuthScreen
import com.agcoding.cartrackingapp.presentation.cloud.password.ChangePasswordScreen
import com.agcoding.cartrackingapp.presentation.cloud.sync.CloudSyncDirection
import com.agcoding.cartrackingapp.presentation.cloud.sync.CloudSyncProgressScreen
import com.agcoding.cartrackingapp.presentation.consumptiongraph.ConsumptionGraphScreen
import com.agcoding.cartrackingapp.presentation.distancegraph.DistanceGraphScreen
import com.agcoding.cartrackingapp.presentation.editcar.EditCarScreen
import com.agcoding.cartrackingapp.presentation.editexpense.EditExpenseScreen
import com.agcoding.cartrackingapp.presentation.editrefill.EditRefillScreen
import com.agcoding.cartrackingapp.presentation.editreminder.EditReminderScreen
import com.agcoding.cartrackingapp.presentation.expense.AddExpenseScreen
import com.agcoding.cartrackingapp.presentation.expensecategories.ManageExpenseCategoriesScreen
import com.agcoding.cartrackingapp.presentation.expensedetails.ExpenseDetailsScreen
import com.agcoding.cartrackingapp.presentation.expensehistory.ExpenseHistoryScreen
import com.agcoding.cartrackingapp.presentation.insights.InsightsScreen
import com.agcoding.cartrackingapp.presentation.notifications.NotificationHistoryScreen
import com.agcoding.cartrackingapp.presentation.notifications.NotificationsScreen
import com.agcoding.cartrackingapp.presentation.onboarding.OnboardingGuideScreen
import com.agcoding.cartrackingapp.presentation.onboarding.OnboardingScreen
import com.agcoding.cartrackingapp.presentation.periodcomparison.FleetComparisonScreen
import com.agcoding.cartrackingapp.presentation.periodcomparison.PeriodComparisonScreen
import com.agcoding.cartrackingapp.presentation.refill.AddRefillScreen
import com.agcoding.cartrackingapp.presentation.refilldetails.RefillDetailsScreen
import com.agcoding.cartrackingapp.presentation.refillhistory.RefillHistoryScreen
import com.agcoding.cartrackingapp.presentation.settings.SettingsScreen
import com.agcoding.cartrackingapp.presentation.settings.appearance.AppearanceSettingsScreen
import com.agcoding.cartrackingapp.presentation.settings.datastorage.DataStorageSettingsScreen
import com.agcoding.cartrackingapp.presentation.settings.developer.DeveloperSettingsScreen
import com.agcoding.cartrackingapp.presentation.settings.expensecategories.ExpenseCategoriesSettingsScreen
import com.agcoding.cartrackingapp.presentation.settings.helpabout.HelpAboutSettingsScreen
import com.agcoding.cartrackingapp.presentation.settings.permissions.PermissionsSettingsScreen
import com.agcoding.cartrackingapp.presentation.trash.TrashScreen
import com.agcoding.cartrackingapp.domain.model.StationPeriod
import com.agcoding.cartrackingapp.presentation.statistics.FuelForecastScreen
import com.agcoding.cartrackingapp.presentation.statistics.FuelStationsScreen
import com.agcoding.cartrackingapp.presentation.statistics.FUEL_STATIONS_TAB_ARG
import com.agcoding.cartrackingapp.presentation.statistics.FuelStationsTab
import com.agcoding.cartrackingapp.presentation.statistics.MonthDetailsScreen
import com.agcoding.cartrackingapp.presentation.statistics.MonthlyTrendsScreen
import com.agcoding.cartrackingapp.presentation.statistics.STATION_CARS_ARG
import com.agcoding.cartrackingapp.presentation.statistics.STATION_KEY_ARG
import com.agcoding.cartrackingapp.presentation.statistics.STATION_KEY_UNKNOWN
import com.agcoding.cartrackingapp.presentation.statistics.STATION_PERIOD_ARG
import com.agcoding.cartrackingapp.presentation.statistics.StationRefillsScreen
import com.agcoding.cartrackingapp.presentation.statistics.StatisticsScreen
import com.agcoding.cartrackingapp.presentation.transactions.TransactionsScreen
import com.agcoding.cartrackingapp.presentation.transactions.model.TransactionType
import com.agcoding.cartrackingapp.presentation.tripsanalytics.TripsAnalyticsScreen
import com.agcoding.cartrackingapp.util.PermissionUtil
import kotlinx.coroutines.launch

sealed class Screen(val route: String) {
    object Onboarding : Screen("onboarding")

    /**
     * The account step of onboarding on its own, re-entered after a sign-out.
     * Not the start destination — it is navigated to, and it pops itself.
     */
    object OnboardingAccount : Screen("onboarding/account")
    object GuideOnly : Screen("guide_only") // For viewing guide from settings
    object CarList : Screen("car_list")
    object CarDetails : Screen("car_details/{carId}") {
        fun createRoute(carId: Long) = "car_details/$carId"
    }
    object Attachments : Screen("attachments/{carId}") {
        fun createRoute(carId: Long) = "attachments/$carId"
    }
    object EditCar : Screen("edit_car/{carId}") {
        fun createRoute(carId: Long) = "edit_car/$carId"
    }
    object RefillHistory : Screen("refill_history/{carId}") {
        fun createRoute(carId: Long) = "refill_history/$carId"
    }
    object ExpenseHistory : Screen("expense_history/{carId}") {
        fun createRoute(carId: Long) = "expense_history/$carId"
    }
    /** Unified refills + expenses history for one car ("See all" from car details). */
    object CarTransactions : Screen("car_transactions/{carId}") {
        fun createRoute(carId: Long) = "car_transactions/$carId"
    }
    /** Dedicated statistics for one car (from the per-car breakdown on Statistics). */
    object CarStatistics : Screen("car_statistics/{carId}") {
        fun createRoute(carId: Long) = "car_statistics/$carId"
    }
    /** Two periods of one car's history compared side by side (from car details). */
    object PeriodComparison : Screen("period_comparison/{carId}") {
        fun createRoute(carId: Long) = "period_comparison/$carId"
    }
    object Statistics : Screen("statistics")
    object Settings : Screen("settings")
    object ConsumptionGraph : Screen("consumption_graph?carId={carId}") {
        fun createRoute(carId: Long? = null) = if (carId != null) "consumption_graph?carId=$carId" else "consumption_graph"
    }
    object DistanceGraph : Screen("distance_graph?carId={carId}") {
        fun createRoute(carId: Long? = null) = if (carId != null) "distance_graph?carId=$carId" else "distance_graph"
    }
    object CostGraph : Screen("cost_graph?carId={carId}") {
        fun createRoute(carId: Long? = null) = if (carId != null) "cost_graph?carId=$carId" else "cost_graph"
    }
    object RefillsGraph : Screen("refills_graph?carId={carId}") {
        fun createRoute(carId: Long? = null) = if (carId != null) "refills_graph?carId=$carId" else "refills_graph"
    }
    object RefillDetails : Screen("refill_details/{refillId}") {
        fun createRoute(refillId: Long) = "refill_details/$refillId"
    }
    object EditRefill : Screen("edit_refill/{refillId}") {
        fun createRoute(refillId: Long) = "edit_refill/$refillId"
    }
    object ExpenseDetails : Screen("expense_details/{expenseId}") {
        fun createRoute(expenseId: Long) = "expense_details/$expenseId"
    }
    object EditExpense : Screen("edit_expense/{expenseId}") {
        fun createRoute(expenseId: Long) = "edit_expense/$expenseId"
    }
    object MonthlyTrends : Screen("monthly_trends")
    object MonthDetails : Screen("month_details/{month}/{year}") {
        fun createRoute(month: Int, year: Int) = "month_details/$month/$year"
    }
    /** Two periods compared across the fleet, or a subset of it (from Statistics). */
    object FleetComparison : Screen("fleet_comparison")
    object CarComparison : Screen("car_comparison")
    object FuelForecast : Screen("fuel_forecast")
    object Insights : Screen("insights")

    /** Fuel stations and Top refills, on whichever tab the entry tile asked for. */
    object FuelStations : Screen("fuel_stations?tab={tab}") {
        fun createRoute(tab: FuelStationsTab) = "fuel_stations?tab=${tab.name}"
    }

    /**
     * One station's refills, carrying the filters the station list was under.
     *
     * The station arrives as its grouping key rather than as the raw location
     * strings behind it: those are free text of any length, and the key is
     * enough for [StationRefillsViewModel] to find the station again.
     */
    object StationRefills :
        Screen("station_refills?stationKey={stationKey}&period={period}&cars={cars}") {
        fun createRoute(
            stationKey: String,
            period: StationPeriod,
            carIds: Set<Long>,
        ): String {
            val key = stationKey.ifEmpty { STATION_KEY_UNKNOWN }
            return "station_refills?stationKey=${Uri.encode(key)}" +
                "&period=${period.name}" +
                "&cars=${carIds.joinToString(",")}"
        }
    }
    object ManageExpenseCategories : Screen("manage_expense_categories")
    object AddExpense : Screen("add_expense/{carId}") {
        fun createRoute(carId: Long) = "add_expense/$carId"
    }
    object AddRefill : Screen("add_refill/{carId}") {
        fun createRoute(carId: Long) = "add_refill/$carId"
    }
    object Notifications : Screen("notifications")
    object EditReminder : Screen("edit_reminder/{expenseId}") {
        fun createRoute(expenseId: Long) = "edit_reminder/$expenseId"
    }

    // Trip Screens
    object TripsList : Screen("trips_list/{carId}") {
        fun createRoute(carId: Long) = "trips_list/$carId"
    }
    object CreateTrip : Screen("create_trip/{carId}") {
        fun createRoute(carId: Long) = "create_trip/$carId"
    }
    object TripDetails : Screen("trip_details/{tripId}") {
        fun createRoute(tripId: Long) = "trip_details/$tripId"
    }

    object TripAnalytics : Screen("trip_analytics")

    // Settings Group Screens
    object AppearanceSettings : Screen("settings/appearance")
    object DataStorageSettings : Screen("settings/data_storage")
    object ExpenseCategoriesSettings : Screen("settings/expense_categories")
    object HelpAboutSettings : Screen("settings/help_about")
    object PermissionsSettings : Screen("settings/permissions")
    object DeveloperSettings : Screen("settings/developer")
    object CloudAccountSettings : Screen("settings/cloud_account")

    /** @param mode a [CloudAuthMode] name: which of the two to open on. */
    object CloudAuth : Screen("settings/cloud_account/auth/{mode}") {
        fun createRoute(mode: CloudAuthMode) = "settings/cloud_account/auth/${mode.name}"
    }

    /** @param forced true after signing in with an emailed temporary password. */
    object CloudChangePassword : Screen("settings/cloud_account/password/{forced}") {
        fun createRoute(forced: Boolean) = "settings/cloud_account/password/$forced"
    }

    /**
     * The first sync after signing in or registering.
     *
     * @param direction a [CloudSyncDirection] name: which way the data moves,
     *   which decides both the wording and whether there is a bar at all.
     */
    object CloudSync : Screen("cloud/sync/{direction}") {
        fun createRoute(direction: CloudSyncDirection) = "cloud/sync/${direction.name}"
    }
    object NotificationHistory : Screen("notification_history")
    object Trash : Screen("trash")
}

@Composable
fun AppNavigation(
    navController: NavHostController = rememberNavController(),
    navigationViewModel: NavigationViewModel = hiltViewModel(),
    widgetAction: String? = null,
    widgetCarId: Long? = null,
    notificationExpenseId: Long? = null
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Handle widget deep links
    LaunchedEffect(widgetAction, widgetCarId) {
        when (widgetAction) {
            "add_refill" -> {
                widgetCarId?.let { carId ->
                    navController.navigate(Screen.AddRefill.createRoute(carId))
                }
            }
            "add_expense" -> {
                widgetCarId?.let { carId ->
                    navController.navigate(Screen.AddExpense.createRoute(carId))
                }
            }
        }
    }

    // Handle notification deep links — navigate to the specific reminder
    LaunchedEffect(notificationExpenseId) {
        notificationExpenseId?.let { expenseId ->
            navController.navigate(Screen.EditReminder.createRoute(expenseId)) {
                launchSingleTop = true
            }
        }
    }

    // Get pending alerts count for badge
    val pendingAlertsCount by navigationViewModel.pendingAlertsCount.collectAsStateWithLifecycle(initialValue = 0)

    // Determine if we should show bottom bar
    val showBottomBar = currentDestination?.route in listOf(
        BottomNavItem.Cars.route,
        BottomNavItem.Transactions.route,
        BottomNavItem.Statistics.route,
        BottomNavItem.Settings.route
    )

    // A single system-Back press on the home tab must close the app. The NavHost
    // start destination is the onboarding gate rather than the home tab, so
    // Navigation-Compose won't treat the home tab as the root that lets Back fall
    // through to the system — leaving Back feeling stuck. Handle it explicitly so
    // one press always exits from home (issue #18).
    val context = LocalContext.current
    val onHomeTab = currentDestination?.route == BottomNavItem.Cars.route
    BackHandler(enabled = onHomeTab) {
        context.findActivity()?.finish()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                Column(
                    modifier = Modifier.background(MaterialTheme.colorScheme.background)
                ) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.background,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        bottomNavItems.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any {
                                it.route == item.route
                            } == true

                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(item.route) {
                                        // Collapse the tab back stack onto the home tab so
                                        // switching tabs never piles up entries. This keeps the
                                        // home tab as a single back-stack entry, so one system
                                        // Back press from it exits the app instead of walking
                                        // through accumulated tab history (issue #18).
                                        popUpTo(BottomNavItem.Cars.route) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    // Show badge on Settings if there are pending alerts
                                    if (item is BottomNavItem.Settings && pendingAlertsCount > 0) {
                                        BadgedBox(
                                            badge = { Badge() }
                                        ) {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = stringResource(item.labelResId)
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = stringResource(item.labelResId)
                                        )
                                    }
                                },
                                label = { Text(stringResource(item.labelResId)) }
                            )
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        NavHost(
            navController = navController,
            startDestination = Screen.Onboarding.route,
            // padding() reserves the space; consumeWindowInsets() tells every
            // screen below that the space is already reserved.
            //
            // Without the second line the system bar insets are counted twice.
            // Nearly every screen in here has a Scaffold of its own, and a
            // Scaffold's default contentWindowInsets are the window's system
            // bars — which this padding has already moved the content clear
            // of. The result is a dead band the exact height of the
            // navigation bar between a screen's content and the tab bar, and
            // the same again under the status bar. It shows up worst on
            // Samsung with three-button navigation, where that inset is about
            // 48dp rather than the ~16dp of a gesture bar.
            modifier = Modifier
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues)
        ) {
            // Onboarding screen
            animatedComposable(
                route = Screen.Onboarding.route,
                animationConfig = NavigationAnimations.FadeOnly
            ) {
                OnboardingScreen(
                    onOnboardingComplete = {
                        navController.navigate(BottomNavItem.Cars.route) {
                            popUpTo(Screen.Onboarding.route) {
                                inclusive = true
                            }
                            // Never stack a second home entry if this fires again.
                            launchSingleTop = true
                        }
                    },
                    onNavigateToAuth = { mode ->
                        navController.navigate(Screen.CloudAuth.createRoute(mode))
                    },
                    // A deep link pushes its destination on top of this one.
                    // Without this, pressing back out of it would uncover the
                    // account prompt instead of the home screen.
                    openedByDeepLink = widgetAction != null || notificationExpenseId != null
                )
            }

            // The account question again, after signing out.
            animatedComposable(
                route = Screen.OnboardingAccount.route,
                animationConfig = NavigationAnimations.FadeOnly
            ) {
                OnboardingScreen(
                    restartAtAccount = true,
                    onOnboardingComplete = {
                        navController.navigate(BottomNavItem.Cars.route) {
                            // Only this screen is popped. What is underneath is
                            // the account screen they signed out from, and its
                            // own back behaviour is still the right one.
                            popUpTo(Screen.OnboardingAccount.route) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    onNavigateToAuth = { mode ->
                        navController.navigate(Screen.CloudAuth.createRoute(mode))
                    }
                )
            }

            // Guide only screen (accessed from settings)
            animatedComposable(
                route = Screen.GuideOnly.route,
                animationConfig = NavigationAnimations.HorizontalSlide
            ) {
                OnboardingGuideScreen(
                    viewModel = hiltViewModel(),
                    onSkip = {
                        navController.popBackStack()
                    },
                    onComplete = {
                        navController.popBackStack()
                    }
                )
            }

            // Bottom Navigation Destinations
            composable(BottomNavItem.Cars.route) {
                CarListScreen(
                    onCarClick = { carId ->
                        navController.navigate(Screen.CarDetails.createRoute(carId))
                    },
                    onStatisticsClick = {
                        navController.navigate(BottomNavItem.Statistics.route) {
                            // Same home-anchored back stack as the bottom bar (issue #18).
                            popUpTo(BottomNavItem.Cars.route) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onAddRefillClick = { carId ->
                        navController.navigate(Screen.AddRefill.createRoute(carId))
                    },
                    onAddServiceClick = { carId ->
                        navController.navigate(Screen.AddExpense.createRoute(carId))
                    },
                    onNavigateToReminders = {
                        navController.navigate(Screen.Notifications.route)
                    },
                    onNavigateToPermissionsSettings = {
                        navController.navigate(Screen.PermissionsSettings.route)
                    },
                    onNavigateToProfile = {
                        navController.navigate(Screen.CloudAccountSettings.route)
                    }
                )
            }

            composable(BottomNavItem.Transactions.route) {
                TransactionsScreen(
                    onTransactionClick = { transaction ->
                        when (transaction.type) {
                            TransactionType.REFILL -> {
                                navController.navigate(Screen.RefillDetails.createRoute(transaction.id))
                            }
                            TransactionType.EXPENSE -> {
                                navController.navigate(Screen.ExpenseDetails.createRoute(transaction.id))
                            }
                        }
                    },
                    onAddRefill = { carId -> navController.navigate(Screen.AddRefill.createRoute(carId)) },
                    onAddExpense = { carId -> navController.navigate(Screen.AddExpense.createRoute(carId)) },
                    onNavigateToProfile = {
                        navController.navigate(Screen.CloudAccountSettings.route)
                    }
                )
            }

            composable(BottomNavItem.Statistics.route) {
                StatisticsScreen(
                    onNavigateBack = null, // No back button when in bottom nav
                    onConsumptionGraphClick = {
                        navController.navigate(Screen.ConsumptionGraph.createRoute())
                    },
                    onDistanceGraphClick = {
                        navController.navigate(Screen.DistanceGraph.createRoute())
                    },
                    onCostGraphClick = {
                        navController.navigate(Screen.CostGraph.createRoute())
                    },
                    onRefillsGraphClick = {
                        navController.navigate(Screen.RefillsGraph.createRoute())
                    },
                    onMonthlyTrendsClick = {
                        navController.navigate(Screen.MonthlyTrends.route)
                    },
                    onPeriodComparisonClick = {
                        navController.navigate(Screen.FleetComparison.route)
                    },
                    onCarComparisonClick = {
                        navController.navigate(Screen.CarComparison.route)
                    },
                    onInsightsClick = {
                        navController.navigate(Screen.Insights.route)
                    },
                    onFuelForecastClick = {
                        navController.navigate(Screen.FuelForecast.route)
                    },
                    onFuelStationsClick = {
                        navController.navigate(
                            Screen.FuelStations.createRoute(FuelStationsTab.STATIONS)
                        )
                    },
                    onTopRefillsClick = {
                        navController.navigate(
                            Screen.FuelStations.createRoute(FuelStationsTab.TOP_REFILLS)
                        )
                    },
                    onTripAnalyticsClick = {
                        navController.navigate(Screen.TripAnalytics.route)
                    },
                    onMonthClick = { month, year ->
                        navController.navigate(Screen.MonthDetails.createRoute(month, year))
                    },
                    onCarStatisticsClick = { carId ->
                        navController.navigate(Screen.CarStatistics.createRoute(carId))
                    },
                    onNavigateToProfile = {
                        navController.navigate(Screen.CloudAccountSettings.route)
                    },
                    onNavigateToNotifications = {
                        navController.navigate(Screen.Notifications.route)
                    }
                )
            }

            composable(BottomNavItem.Settings.route) {
                SettingsScreen(
                    onNavigateToAppearance = {
                        navController.navigate(Screen.AppearanceSettings.route)
                    },
                    onNavigateToDataStorage = {
                        navController.navigate(Screen.DataStorageSettings.route)
                    },
                    onNavigateToExpenseCategories = {
                        navController.navigate(Screen.ExpenseCategoriesSettings.route)
                    },
                    onNavigateToHelpAbout = {
                        navController.navigate(Screen.HelpAboutSettings.route)
                    },
                    onNavigateToNotifications = {
                        navController.navigate(Screen.Notifications.route)
                    },
                    onNavigateToPermissions = {
                        navController.navigate(Screen.PermissionsSettings.route)
                    },
                    onNavigateToDeveloper = {
                        navController.navigate(Screen.DeveloperSettings.route)
                    },
                    onNavigateToCloudAccount = {
                        navController.navigate(Screen.CloudAccountSettings.route)
                    }
                )
            }

            // Settings Group Screens
            animatedComposable(
                route = Screen.AppearanceSettings.route,
                animationConfig = NavigationAnimations.HorizontalSlide
            ) {
                AppearanceSettingsScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            animatedComposable(
                route = Screen.DataStorageSettings.route,
                animationConfig = NavigationAnimations.HorizontalSlide
            ) {
                DataStorageSettingsScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onNavigateToTrash = {
                        navController.navigate(Screen.Trash.route)
                    }
                )
            }

            animatedComposable(
                route = Screen.Trash.route,
                animationConfig = NavigationAnimations.HorizontalSlide
            ) {
                TrashScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            animatedComposable(
                route = Screen.ExpenseCategoriesSettings.route,
                animationConfig = NavigationAnimations.HorizontalSlide
            ) {
                ExpenseCategoriesSettingsScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            animatedComposable(
                route = Screen.HelpAboutSettings.route,
                animationConfig = NavigationAnimations.HorizontalSlide
            ) {
                val context = LocalContext.current
                HelpAboutSettingsScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onViewGuide = {
                        navController.navigate(Screen.GuideOnly.route)
                    },
                    onViewNotifications = {
                        navController.navigate(Screen.Notifications.route)
                    },
                    onViewNotificationHistory = {
                        navController.navigate(Screen.NotificationHistory.route)
                    },
                    onOpenSettings = {
                        PermissionUtil.openAppSettings(context)
                    }
                )
            }

            animatedComposable(
                route = Screen.PermissionsSettings.route,
                animationConfig = NavigationAnimations.HorizontalSlide
            ) {
                PermissionsSettingsScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            animatedComposable(
                route = Screen.DeveloperSettings.route,
                animationConfig = NavigationAnimations.HorizontalSlide
            ) {
                DeveloperSettingsScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            // Cloud account
            animatedComposable(
                route = Screen.CloudAccountSettings.route,
                animationConfig = NavigationAnimations.HorizontalSlide
            ) {
                CloudAccountScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onNavigateToAuth = { mode ->
                        navController.navigate(Screen.CloudAuth.createRoute(mode))
                    },
                    onNavigateToChangePassword = {
                        navController.navigate(Screen.CloudChangePassword.createRoute(forced = false))
                    },
                    onSignedOut = {
                        navController.navigate(Screen.OnboardingAccount.route)
                    }
                )
            }

            animatedComposable(
                route = Screen.CloudAuth.route,
                animationConfig = NavigationAnimations.HorizontalSlide,
                arguments = listOf(navArgument("mode") { type = NavType.StringType })
            ) { backStackEntry ->
                val mode = backStackEntry.arguments?.getString("mode")
                    ?.let { runCatching { CloudAuthMode.valueOf(it) }.getOrNull() }
                    ?: CloudAuthMode.SignIn
                CloudAuthScreen(
                    initialMode = mode,
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onSignedIn = { signedInMode ->
                        // Straight into the first sync, replacing this screen:
                        // going back from a sync in progress should not land
                        // on a sign-in form for an account already signed in.
                        val direction = if (signedInMode == CloudAuthMode.SignIn) {
                            CloudSyncDirection.Download
                        } else {
                            CloudSyncDirection.Upload
                        }
                        navController.navigate(Screen.CloudSync.createRoute(direction)) {
                            popUpTo(Screen.CloudAuth.route) { inclusive = true }
                        }
                    },
                    onMustChangePassword = {
                        // Replaces the auth screen rather than stacking on it:
                        // going "back" from a mandatory password change should
                        // not land on a sign-in form for an account the user
                        // is already signed in to.
                        navController.navigate(
                            Screen.CloudChangePassword.createRoute(forced = true)
                        ) {
                            popUpTo(Screen.CloudAuth.route) { inclusive = true }
                        }
                    }
                )
            }

            animatedComposable(
                route = Screen.CloudSync.route,
                animationConfig = NavigationAnimations.FadeOnly,
                arguments = listOf(navArgument("direction") { type = NavType.StringType })
            ) { backStackEntry ->
                val direction = backStackEntry.arguments?.getString("direction")
                    ?.let { runCatching { CloudSyncDirection.valueOf(it) }.getOrNull() }
                    ?: CloudSyncDirection.Upload
                CloudSyncProgressScreen(
                    direction = direction,
                    onFinished = {
                        navController.popBackStack()
                    }
                )
            }

            animatedComposable(
                route = Screen.CloudChangePassword.route,
                animationConfig = NavigationAnimations.HorizontalSlide,
                arguments = listOf(navArgument("forced") { type = NavType.BoolType })
            ) { backStackEntry ->
                ChangePasswordScreen(
                    forced = backStackEntry.arguments?.getBoolean("forced") == true,
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onChanged = {
                        navController.popBackStack()
                    }
                )
            }

            animatedComposable(
                route = Screen.NotificationHistory.route,
                animationConfig = NavigationAnimations.HorizontalSlide
            ) {
                NotificationHistoryScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            // Detail Screens (without bottom bar)
            animatedComposable(
                route = Screen.CarDetails.route,
                animationConfig = NavigationAnimations.HorizontalSlide,
                arguments = listOf(
                    navArgument("carId") { type = NavType.LongType }
                )
            ) { backStackEntry ->
                val carId = backStackEntry.arguments?.getLong("carId") ?: 0L
                val defaultCarUpdatedMsg = stringResource(R.string.default_car_updated)
                CarDetailsScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onAddRefillClick = {
                        navController.navigate(Screen.AddRefill.createRoute(carId))
                    },
                    onAddExpenseClick = {
                        navController.navigate(Screen.AddExpense.createRoute(carId))
                    },
                    onRefillClick = { refillId ->
                        navController.navigate(Screen.RefillDetails.createRoute(refillId))
                    },
                    onExpenseClick = { expenseId ->
                        navController.navigate(Screen.ExpenseDetails.createRoute(expenseId))
                    },
                    onEditCarClick = {
                        navController.navigate(Screen.EditCar.createRoute(carId))
                    },
                    onViewAllTransactionsClick = {
                        navController.navigate(Screen.CarTransactions.createRoute(carId))
                    },
                    onComparePeriodsClick = {
                        navController.navigate(Screen.PeriodComparison.createRoute(carId))
                    },
                    onViewAllTripsClick = {
                        navController.navigate(Screen.TripsList.createRoute(carId))
                    },
                    onTripClick = { tripId ->
                        navController.navigate(Screen.TripDetails.createRoute(tripId))
                    },
                    onCreateTripClick = {
                        navController.navigate(Screen.CreateTrip.createRoute(carId))
                    },
                    onDefaultCarSet = {
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                message = defaultCarUpdatedMsg,
                                duration = androidx.compose.material3.SnackbarDuration.Short
                            )
                        }
                    },
                    onViewAttachments = {
                        navController.navigate(Screen.Attachments.createRoute(carId))
                    }
                )
            }

            animatedComposable(
                route = Screen.Attachments.route,
                animationConfig = NavigationAnimations.HorizontalSlide,
                arguments = listOf(
                    navArgument("carId") { type = NavType.LongType }
                )
            ) { backStackEntry ->
                val carId = backStackEntry.arguments?.getLong("carId") ?: 0L
                AttachmentsScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            animatedComposable(
                route = Screen.EditCar.route,
                animationConfig = NavigationAnimations.HorizontalSlide,
                arguments = listOf(
                    navArgument("carId") { type = NavType.LongType }
                )
            ) { backStackEntry ->
                val carId = backStackEntry.arguments?.getLong("carId") ?: 0L
                EditCarScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            animatedComposable(
                route = Screen.RefillHistory.route,
                animationConfig = NavigationAnimations.HorizontalSlide,
                arguments = listOf(
                    navArgument("carId") { type = NavType.LongType }
                )
            ) { backStackEntry ->
                val carId = backStackEntry.arguments?.getLong("carId") ?: 0L
                RefillHistoryScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onRefillClick = { refillId ->
                        navController.navigate(Screen.RefillDetails.createRoute(refillId))
                    },
                    onCreateTripClick = {
                        navController.navigate(Screen.CreateTrip.createRoute(carId))
                    }
                )
            }

            animatedComposable(
                route = Screen.CarStatistics.route,
                animationConfig = NavigationAnimations.HorizontalSlide,
                arguments = listOf(
                    navArgument("carId") { type = NavType.LongType }
                )
            ) {
                CarStatisticsScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onRefillClick = { refillId ->
                        navController.navigate(Screen.RefillDetails.createRoute(refillId))
                    },
                    onExpenseClick = { expenseId ->
                        navController.navigate(Screen.ExpenseDetails.createRoute(expenseId))
                    }
                )
            }

            animatedComposable(
                route = Screen.PeriodComparison.route,
                animationConfig = NavigationAnimations.HorizontalSlide,
                arguments = listOf(
                    navArgument("carId") { type = NavType.LongType }
                )
            ) {
                PeriodComparisonScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            animatedComposable(
                route = Screen.CarTransactions.route,
                animationConfig = NavigationAnimations.HorizontalSlide,
                arguments = listOf(
                    navArgument("carId") { type = NavType.LongType }
                )
            ) {
                CarTransactionsScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onRefillClick = { refillId ->
                        navController.navigate(Screen.RefillDetails.createRoute(refillId))
                    },
                    onExpenseClick = { expenseId ->
                        navController.navigate(Screen.ExpenseDetails.createRoute(expenseId))
                    }
                )
            }

            animatedComposable(
                route = Screen.ExpenseHistory.route,
                animationConfig = NavigationAnimations.HorizontalSlide,
                arguments = listOf(
                    navArgument("carId") { type = NavType.LongType }
                )
            ) { backStackEntry ->
                val carId = backStackEntry.arguments?.getLong("carId") ?: 0L
                ExpenseHistoryScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onExpenseClick = { expenseId ->
                        navController.navigate(Screen.ExpenseDetails.createRoute(expenseId))
                    }
                )
            }

            animatedComposable(
                route = Screen.RefillDetails.route,
                animationConfig = NavigationAnimations.HorizontalSlide,
                arguments = listOf(
                    navArgument("refillId") { type = NavType.LongType }
                )
            ) { backStackEntry ->
                val refillId = backStackEntry.arguments?.getLong("refillId") ?: 0L
                RefillDetailsScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onEditClick = {
                        navController.navigate(Screen.EditRefill.createRoute(refillId))
                    }
                )
            }

            animatedComposable(
                route = Screen.ConsumptionGraph.route,
                animationConfig = NavigationAnimations.HorizontalSlide,
                arguments = listOf(
                    navArgument("carId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) {
                ConsumptionGraphScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            animatedComposable(
                route = Screen.DistanceGraph.route,
                animationConfig = NavigationAnimations.HorizontalSlide,
                arguments = listOf(
                    navArgument("carId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) {
                DistanceGraphScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    viewModel = hiltViewModel()
                )
            }

            animatedComposable(
                route = Screen.CostGraph.route,
                animationConfig = NavigationAnimations.HorizontalSlide,
                arguments = listOf(
                    navArgument("carId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) {
                com.agcoding.cartrackingapp.presentation.costgraph.CostGraphScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    viewModel = hiltViewModel()
                )
            }

            animatedComposable(
                route = Screen.RefillsGraph.route,
                animationConfig = NavigationAnimations.HorizontalSlide,
                arguments = listOf(
                    navArgument("carId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) {
                com.agcoding.cartrackingapp.presentation.refillsgraph.RefillsGraphScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    viewModel = hiltViewModel()
                )
            }

            animatedComposable(
                route = Screen.EditRefill.route,
                animationConfig = NavigationAnimations.HorizontalSlide,
                arguments = listOf(
                    navArgument("refillId") { type = NavType.LongType }
                )
            ) {
                EditRefillScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            animatedComposable(
                route = Screen.ExpenseDetails.route,
                animationConfig = NavigationAnimations.HorizontalSlide,
                arguments = listOf(
                    navArgument("expenseId") { type = NavType.LongType }
                )
            ) { backStackEntry ->
                val expenseId = backStackEntry.arguments?.getLong("expenseId") ?: 0L
                ExpenseDetailsScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onEditExpense = {
                        navController.navigate(Screen.EditExpense.createRoute(expenseId))
                    }
                )
            }

            animatedComposable(
                route = Screen.EditExpense.route,
                animationConfig = NavigationAnimations.HorizontalSlide,
                arguments = listOf(
                    navArgument("expenseId") { type = NavType.LongType }
                )
            ) {
                EditExpenseScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            animatedComposable(
                route = Screen.MonthlyTrends.route,
                animationConfig = NavigationAnimations.HorizontalSlide
            ) {
                MonthlyTrendsScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onMonthClick = { month, year ->
                        navController.navigate(Screen.MonthDetails.createRoute(month, year))
                    }
                )
            }

            animatedComposable(
                route = Screen.MonthDetails.route,
                animationConfig = NavigationAnimations.HorizontalSlide,
                arguments = listOf(
                    navArgument("month") { type = NavType.IntType },
                    navArgument("year") { type = NavType.IntType }
                )
            ) { backStackEntry ->
                val month = backStackEntry.arguments?.getInt("month") ?: 0
                val year = backStackEntry.arguments?.getInt("year") ?: 2024
                MonthDetailsScreen(
                    month = month,
                    year = year,
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onRefillClick = { refillId ->
                        navController.navigate(Screen.RefillDetails.createRoute(refillId))
                    },
                    onExpenseClick = { expenseId ->
                        navController.navigate(Screen.ExpenseDetails.createRoute(expenseId))
                    }
                )
            }

            animatedComposable(
                route = Screen.ManageExpenseCategories.route,
                animationConfig = NavigationAnimations.HorizontalSlide
            ) {
                ManageExpenseCategoriesScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            animatedComposable(
                route = Screen.AddExpense.route,
                animationConfig = NavigationAnimations.VerticalSlide,
                arguments = listOf(
                    navArgument("carId") { type = NavType.LongType }
                )
            ) { backStackEntry ->
                val carId = backStackEntry.arguments?.getLong("carId") ?: 0L
                AddExpenseScreen(
                    carId = carId,
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onExpenseSaved = {
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                message = navController.context.getString(R.string.expense_saved),
                                duration = androidx.compose.material3.SnackbarDuration.Short
                            )
                        }
                    }
                )
            }

            animatedComposable(
                route = Screen.AddRefill.route,
                animationConfig = NavigationAnimations.VerticalSlide,
                arguments = listOf(
                    navArgument("carId") { type = NavType.LongType }
                )
            ) { backStackEntry ->
                val carId = backStackEntry.arguments?.getLong("carId") ?: 0L
                AddRefillScreen(
                    carId = carId,
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onRefillSaved = {
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                message = navController.context.getString(R.string.refill_saved),
                                duration = androidx.compose.material3.SnackbarDuration.Short
                            )
                        }
                    }
                )
            }

            animatedComposable(
                route = Screen.Notifications.route,
                animationConfig = NavigationAnimations.HorizontalSlide
            ) {
                NotificationsScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onEditExpense = { expenseId ->
                        navController.navigate(Screen.EditReminder.createRoute(expenseId))
                    },
                    onViewAllReceived = {
                        navController.navigate(Screen.NotificationHistory.route)
                    }
                )
            }

            animatedComposable(
                route = Screen.EditReminder.route,
                animationConfig = NavigationAnimations.HorizontalSlide,
                arguments = listOf(
                    navArgument("expenseId") { type = NavType.LongType }
                )
            ) { backStackEntry ->
                val expenseId = backStackEntry.arguments?.getLong("expenseId") ?: 0L
                EditReminderScreen(
                    expenseId = expenseId,
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            animatedComposable(
                route = Screen.FleetComparison.route,
                animationConfig = NavigationAnimations.HorizontalSlide
            ) {
                FleetComparisonScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            animatedComposable(
                route = Screen.CarComparison.route,
                animationConfig = NavigationAnimations.HorizontalSlide
            ) {
                CarComparisonScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            animatedComposable(
                route = Screen.FuelForecast.route,
                animationConfig = NavigationAnimations.HorizontalSlide
            ) {
                FuelForecastScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            animatedComposable(
                route = Screen.Insights.route,
                animationConfig = NavigationAnimations.HorizontalSlide
            ) {
                InsightsScreen(
                    onBackClick = {
                        navController.popBackStack()
                    },
                    onNavigateToRefillDetails = { refillId ->
                        navController.navigate(Screen.RefillDetails.createRoute(refillId))
                    },
                    onNavigateToExpenseDetails = { expenseId ->
                        navController.navigate(Screen.ExpenseDetails.createRoute(expenseId))
                    }
                )
            }

            animatedComposable(
                route = Screen.FuelStations.route,
                animationConfig = NavigationAnimations.HorizontalSlide,
                arguments = listOf(
                    navArgument(FUEL_STATIONS_TAB_ARG) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) {
                FuelStationsScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onStationRefillsClick = { station, period, carIds ->
                        navController.navigate(
                            Screen.StationRefills.createRoute(station.key, period, carIds)
                        )
                    },
                    onRefillClick = { refillId ->
                        navController.navigate(Screen.RefillDetails.createRoute(refillId))
                    }
                )
            }

            animatedComposable(
                route = Screen.StationRefills.route,
                animationConfig = NavigationAnimations.HorizontalSlide,
                arguments = listOf(
                    navArgument(STATION_KEY_ARG) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = STATION_KEY_UNKNOWN
                    },
                    navArgument(STATION_PERIOD_ARG) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                    navArgument(STATION_CARS_ARG) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) {
                StationRefillsScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onRefillClick = { refillId ->
                        navController.navigate(Screen.RefillDetails.createRoute(refillId))
                    }
                )
            }

            // Trip Screens
            animatedComposable(
                route = Screen.TripsList.route,
                animationConfig = NavigationAnimations.HorizontalSlide,
                arguments = listOf(
                    navArgument("carId") { type = NavType.LongType }
                )
            ) { backStackEntry ->
                val carId = backStackEntry.arguments?.getLong("carId") ?: 0L
                com.agcoding.cartrackingapp.presentation.tripslist.TripsListScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onTripClick = { tripId ->
                        navController.navigate(Screen.TripDetails.createRoute(tripId))
                    },
                    onCreateTripClick = {
                        navController.navigate(Screen.CreateTrip.createRoute(carId))
                    }
                )
            }

            animatedComposable(
                route = Screen.CreateTrip.route,
                animationConfig = NavigationAnimations.VerticalSlide,
                arguments = listOf(
                    navArgument("carId") { type = NavType.LongType }
                )
            ) { backStackEntry ->
                val carId = backStackEntry.arguments?.getLong("carId") ?: 0L
                com.agcoding.cartrackingapp.presentation.createtrip.CreateTripScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            animatedComposable(
                route = Screen.TripDetails.route,
                animationConfig = NavigationAnimations.HorizontalSlide,
                arguments = listOf(
                    navArgument("tripId") { type = NavType.LongType }
                )
            ) { backStackEntry ->
                val tripId = backStackEntry.arguments?.getLong("tripId") ?: 0L
                com.agcoding.cartrackingapp.presentation.tripdetails.TripDetailsScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onRefillClick = { refillId ->
                        navController.navigate(Screen.RefillDetails.createRoute(refillId))
                    }
                )
            }

            animatedComposable(
                route = Screen.TripAnalytics.route,
                animationConfig = NavigationAnimations.HorizontalSlide
            ) {
                TripsAnalyticsScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onTripClick = { tripId ->
                        navController.navigate(Screen.TripDetails.createRoute(tripId))
                    }
                )
            }
        }
    }
}

/** Walk up the context wrappers to reach the hosting Activity, if any. */
private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
