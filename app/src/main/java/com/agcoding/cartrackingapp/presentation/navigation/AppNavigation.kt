package com.agcoding.cartrackingapp.presentation.navigation

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.agcoding.cartrackingapp.domain.model.CostGroup
import com.agcoding.cartrackingapp.domain.model.StationPeriod
import com.agcoding.cartrackingapp.presentation.attachments.AttachmentsScreen
import com.agcoding.cartrackingapp.presentation.carcomparison.CarComparisonScreen
import com.agcoding.cartrackingapp.presentation.cardetails.CarDetailsActions
import com.agcoding.cartrackingapp.presentation.cardetails.CarDetailsScreen
import com.agcoding.cartrackingapp.presentation.carform.EditCarScreen
import com.agcoding.cartrackingapp.presentation.carform.NewCarScreen
import com.agcoding.cartrackingapp.presentation.cloud.account.CloudAccountScreen
import com.agcoding.cartrackingapp.presentation.cloud.auth.CloudAuthMode
import com.agcoding.cartrackingapp.presentation.cloud.auth.CloudAuthScreen
import com.agcoding.cartrackingapp.presentation.cloud.password.ChangePasswordScreen
import com.agcoding.cartrackingapp.presentation.cloud.sync.CloudSyncDirection
import com.agcoding.cartrackingapp.presentation.cloud.sync.CloudSyncProgressScreen
import com.agcoding.cartrackingapp.presentation.editexpense.EditExpenseScreen
import com.agcoding.cartrackingapp.presentation.editrefill.EditRefillScreen
import com.agcoding.cartrackingapp.presentation.editreminder.EditReminderScreen
import com.agcoding.cartrackingapp.presentation.entry.EntryKind
import com.agcoding.cartrackingapp.presentation.entry.EntryScreen
import com.agcoding.cartrackingapp.presentation.expensecategories.ManageExpenseCategoriesScreen
import com.agcoding.cartrackingapp.presentation.expensedetails.ExpenseDetailsScreen
import com.agcoding.cartrackingapp.presentation.home.HomeActions
import com.agcoding.cartrackingapp.presentation.home.HomeScreen
import com.agcoding.cartrackingapp.presentation.insights.InsightsScreen
import com.agcoding.cartrackingapp.presentation.notifications.NotificationHistoryScreen
import com.agcoding.cartrackingapp.presentation.notifications.NotificationsScreen
import com.agcoding.cartrackingapp.presentation.onboarding.OnboardingGuideScreen
import com.agcoding.cartrackingapp.presentation.onboarding.OnboardingScreen
import com.agcoding.cartrackingapp.presentation.papers.PapersScreen
import com.agcoding.cartrackingapp.presentation.papers.name
import com.agcoding.cartrackingapp.presentation.periodcomparison.FleetComparisonScreen
import com.agcoding.cartrackingapp.presentation.refilldetails.RefillDetailsScreen
import com.agcoding.cartrackingapp.presentation.settings.SettingsActions
import com.agcoding.cartrackingapp.presentation.settings.SettingsScreen
import com.agcoding.cartrackingapp.presentation.settings.appearance.AppearanceSettingsScreen
import com.agcoding.cartrackingapp.presentation.settings.datastorage.DataStorageSettingsScreen
import com.agcoding.cartrackingapp.presentation.settings.developer.DeveloperSettingsScreen
import com.agcoding.cartrackingapp.presentation.settings.permissions.PermissionsSettingsScreen
import com.agcoding.cartrackingapp.presentation.statistics.FUEL_STATIONS_TAB_ARG
import com.agcoding.cartrackingapp.presentation.statistics.FuelForecastScreen
import com.agcoding.cartrackingapp.presentation.statistics.FuelStationsScreen
import com.agcoding.cartrackingapp.presentation.statistics.FuelStationsTab
import com.agcoding.cartrackingapp.presentation.statistics.MonthDetailsScreen
import com.agcoding.cartrackingapp.presentation.statistics.MonthsScreen
import com.agcoding.cartrackingapp.presentation.statistics.STATION_CARS_ARG
import com.agcoding.cartrackingapp.presentation.statistics.STATION_KEY_ARG
import com.agcoding.cartrackingapp.presentation.statistics.STATION_KEY_UNKNOWN
import com.agcoding.cartrackingapp.presentation.statistics.STATION_PERIOD_ARG
import com.agcoding.cartrackingapp.presentation.statistics.StationRefillsScreen
import com.agcoding.cartrackingapp.presentation.statistics.StatisticsActions
import com.agcoding.cartrackingapp.presentation.statistics.StatisticsScreen
import com.agcoding.cartrackingapp.presentation.statistics.filter.StatsFilter
import com.agcoding.cartrackingapp.presentation.statistics.trend.TrendMetric
import com.agcoding.cartrackingapp.presentation.statistics.trend.TrendScreen
import com.agcoding.cartrackingapp.presentation.transactions.TransactionsScreen
import com.agcoding.cartrackingapp.presentation.transactions.model.TransactionType
import com.agcoding.cartrackingapp.presentation.transactions.model.TransactionWithData
import com.agcoding.cartrackingapp.presentation.trash.TrashScreen
import com.agcoding.cartrackingapp.presentation.trips.TripsScreen
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import java.time.YearMonth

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
    /** Everything one car has falling due. */
    object Papers : Screen("papers/{carId}") {
        fun createRoute(carId: Long) = "papers/$carId"
    }
    object NewCar : Screen("new_car")
    object EditCar : Screen("edit_car/{carId}") {
        fun createRoute(carId: Long) = "edit_car/$carId"
    }
    /** Every entry behind something shown elsewhere: some cars, a month, a category. */
    object Entries : Screen("entries?carId={carId}&month={month}&group={group}") {
        fun createRoute(carIds: Set<Long>, group: CostGroup? = null, month: YearMonth? = null) =
            listOfNotNull(
                carIds.takeIf { it.isNotEmpty() }?.let { "carId=" + it.joinToString(",") },
                month?.let { "month=$it" },
                group?.let { "group=$it" },
            ).joinToString("&").let { if (it.isEmpty()) "entries" else "entries?$it" }
    }
    /** Dedicated statistics for one car (from the per-car breakdown on Statistics). */
    object CarStatistics : Screen("car_statistics/{carId}") {
        fun createRoute(carId: Long) = "car_statistics/$carId"
    }
    object Statistics : Screen("statistics")
    object Settings : Screen("settings")
    /** One figure through the months, for every car or starting on one. */
    object Trend : Screen("trend/{metric}?carId={carId}") {
        fun createRoute(metric: TrendMetric, carId: Long? = null) =
            "trend/${metric.name}" + if (carId != null) "?carId=$carId" else ""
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
    object MonthlyTrends : Screen("monthly_trends?carId={carId}") {
        fun createRoute(carId: Long? = null) = "monthly_trends" + if (carId != null) "?carId=$carId" else ""
    }
    object MonthDetails : Screen("month_details/{month}/{year}?carId={carId}") {
        fun createRoute(month: YearMonth, carId: Long? = null) =
            "month_details/${month.monthValue}/${month.year}" + if (carId != null) "?carId=$carId" else ""
    }
    /** Two periods compared across the fleet, or a subset of it (from Statistics). */
    object FleetComparison : Screen("fleet_comparison?carId={carId}") {
        fun createRoute(carId: Long? = null) = "fleet_comparison" + if (carId != null) "?carId=$carId" else ""
    }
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
    /** A refill or an expense, whichever it turns out to be. */
    object NewEntry : Screen("new_entry/{carId}") {
        fun createRoute(carId: Long) = "new_entry/$carId"
    }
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

    val navState by navigationViewModel.state.collectAsStateWithLifecycle()

    val currentTab = bottomNavItems.firstOrNull { it.route == currentDestination?.route }
    // With no car there is nowhere to go, unless they skipped it to look around.
    val showNav = currentTab != null && (navState.writeCarId != null || navState.lookingAround)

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

    val selectTab: (BottomNavItem) -> Unit = { item ->
        navController.navigate(item.route) {
            // Collapse the tab back stack onto the home tab so switching tabs
            // never piles up entries. This keeps the home tab as a single
            // back-stack entry, so one system Back press from it exits the app
            // instead of walking through accumulated tab history (issue #18).
            popUpTo(BottomNavItem.Cars.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val openEntry: (TransactionWithData) -> Unit = { entry ->
        val id = entry.transaction.id
        navController.navigate(
            when (entry.transaction.type) {
                TransactionType.REFILL -> Screen.RefillDetails.createRoute(id)
                TransactionType.EXPENSE -> Screen.ExpenseDetails.createRoute(id)
            }
        )
    }
    // The entries behind a figure, under the filter that counted them.
    val openAll: (StatsFilter, CostGroup?) -> Unit = { filter, group ->
        navController.navigate(Screen.Entries.createRoute(filter.carIds, group))
    }
    // An entry belongs to a car, so without one that comes first.
    val onWrite: () -> Unit = {
        navController.navigate(navState.writeCarId?.let { Screen.NewEntry.createRoute(it) } ?: Screen.NewCar.route)
    }

    val scheme = LocalAppColorScheme.current
    StatusBarIcons(over = if (currentTab != null) scheme.stage else scheme.backgroundPrimary)

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // The tabs draw to the edges of the screen; `animatedComposable` keeps
        // every other destination clear of the system bars.
        NavHost(
            navController = navController,
            startDestination = Screen.Onboarding.route,
            modifier = Modifier.fillMaxSize(),
        ) {
            // Onboarding screen
            animatedComposable(
                route = Screen.Onboarding.route,
                animationConfig = NavigationAnimations.FadeOnly,
                edgeToEdge = true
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
                animationConfig = NavigationAnimations.FadeOnly,
                edgeToEdge = true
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
                animationConfig = NavigationAnimations.HorizontalSlide,
                edgeToEdge = true
            ) {
                OnboardingGuideScreen(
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
                HomeScreen(
                    HomeActions(
                        onSettings = { navController.navigate(Screen.Settings.route) },
                        onAccount = { navController.navigate(Screen.CloudAccountSettings.route) },
                        onSignIn = {
                            navController.navigate(Screen.CloudAuth.createRoute(CloudAuthMode.SignIn))
                        },
                        onPermissions = { navController.navigate(Screen.PermissionsSettings.route) },
                        onCarDetails = { navController.navigate(Screen.CarDetails.createRoute(it)) },
                        onNewCar = { navController.navigate(Screen.NewCar.route) },
                        onPapers = { navController.navigate(Screen.Papers.createRoute(it)) },
                        onReminder = { navController.navigate(Screen.EditReminder.createRoute(it)) },
                        onEntry = openEntry,
                        onAllEntries = { navController.navigate(Screen.Entries.createRoute(setOf(it))) },
                        onConsumption = { navController.navigate(Screen.Trend.createRoute(TrendMetric.CONSUMPTION, it)) },
                        onCost = { navController.navigate(Screen.Trend.createRoute(TrendMetric.COST, it)) },
                        onMonth = { month, car -> navController.navigate(Screen.MonthDetails.createRoute(month, car)) },
                        onWrite = onWrite,
                    )
                )
            }

            animatedComposable(
                route = Screen.Papers.route,
                animationConfig = NavigationAnimations.HorizontalSlide,
                arguments = listOf(navArgument("carId") { type = NavType.LongType })
            ) {
                PapersScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onReminder = { navController.navigate(Screen.EditReminder.createRoute(it)) },
                )
            }

            composable(BottomNavItem.Transactions.route) {
                TransactionsScreen(
                    onEntry = openEntry,
                    onWrite = onWrite,
                    onSettings = { navController.navigate(Screen.Settings.route) },
                    onAccount = { navController.navigate(Screen.CloudAccountSettings.route) },
                )
            }

            composable(BottomNavItem.Statistics.route) {
                StatisticsScreen(
                    StatisticsActions(
                        onSettings = { navController.navigate(Screen.Settings.route) },
                        onAccount = { navController.navigate(Screen.CloudAccountSettings.route) },
                        onWrite = onWrite,
                        onEntry = openEntry,
                        onAll = openAll,
                        onTrend = { navController.navigate(Screen.Trend.createRoute(it)) },
                        onMonth = { navController.navigate(Screen.MonthDetails.createRoute(it)) },
                        onMonths = { navController.navigate(Screen.MonthlyTrends.createRoute()) },
                        onCar = { navController.navigate(Screen.CarStatistics.createRoute(it)) },
                        onCompareCars = { navController.navigate(Screen.CarComparison.route) },
                        onComparePeriods = { navController.navigate(Screen.FleetComparison.createRoute()) },
                        onForecast = { navController.navigate(Screen.FuelForecast.route) },
                        onInsights = { navController.navigate(Screen.Insights.route) },
                        onStations = {
                            navController.navigate(Screen.FuelStations.createRoute(FuelStationsTab.STATIONS))
                        },
                        onTopRefills = {
                            navController.navigate(Screen.FuelStations.createRoute(FuelStationsTab.TOP_REFILLS))
                        },
                        onTrips = { navController.navigate(Screen.TripAnalytics.route) },
                    )
                )
            }

            animatedComposable(
                route = Screen.Settings.route,
                animationConfig = NavigationAnimations.HorizontalSlide
            ) {
                SettingsScreen(
                    SettingsActions(
                        onBack = { navController.popBackStack() },
                        onAccount = { navController.navigate(Screen.CloudAccountSettings.route) },
                        onCar = { navController.navigate(Screen.CarDetails.createRoute(it)) },
                        onNewCar = { navController.navigate(Screen.NewCar.route) },
                        onAppearance = { navController.navigate(Screen.AppearanceSettings.route) },
                        onNotifications = { navController.navigate(Screen.Notifications.route) },
                        onCategories = { navController.navigate(Screen.ExpenseCategoriesSettings.route) },
                        onData = { navController.navigate(Screen.DataStorageSettings.route) },
                        onPermissions = { navController.navigate(Screen.PermissionsSettings.route) },
                        onGuide = { navController.navigate(Screen.GuideOnly.route) },
                        onDeveloper = { navController.navigate(Screen.DeveloperSettings.route) },
                    )
                )
            }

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
                ManageExpenseCategoriesScreen(
                    onNavigateBack = {
                        navController.popBackStack()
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
                CarDetailsScreen(
                    CarDetailsActions(
                        onBack = { navController.popBackStack() },
                        onEdit = { navController.navigate(Screen.EditCar.createRoute(carId)) },
                        onWrite = { navController.navigate(Screen.NewEntry.createRoute(carId)) },
                        onPapers = { navController.navigate(Screen.Papers.createRoute(carId)) },
                        onReminder = { navController.navigate(Screen.EditReminder.createRoute(it)) },
                        onFiles = { navController.navigate(Screen.Attachments.createRoute(carId)) },
                        onEntries = { navController.navigate(Screen.Entries.createRoute(setOf(carId))) },
                        onStats = { navController.navigate(Screen.CarStatistics.createRoute(carId)) },
                        onPeriods = { navController.navigate(Screen.FleetComparison.createRoute(carId)) },
                        onTrips = { navController.navigate(Screen.TripsList.createRoute(carId)) },
                    )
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
                route = Screen.NewCar.route,
                animationConfig = NavigationAnimations.HorizontalSlide,
            ) {
                NewCarScreen(onDone = { navController.popBackStack() })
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
                route = Screen.CarStatistics.route,
                animationConfig = NavigationAnimations.HorizontalSlide,
                arguments = listOf(navArgument("carId") { type = NavType.LongType }),
                edgeToEdge = true
            ) { entry ->
                val carId = entry.arguments?.getLong("carId") ?: 0L
                StatisticsScreen(
                    onBack = { navController.popBackStack() },
                    actions = StatisticsActions(
                        onWrite = { navController.navigate(Screen.NewEntry.createRoute(carId)) },
                        onEntry = openEntry,
                        onAll = openAll,
                        onTrend = { navController.navigate(Screen.Trend.createRoute(it, carId)) },
                        onMonth = { navController.navigate(Screen.MonthDetails.createRoute(it, carId)) },
                        onMonths = { navController.navigate(Screen.MonthlyTrends.createRoute(carId)) },
                        onComparePeriods = { navController.navigate(Screen.FleetComparison.createRoute(carId)) },
                        onTrips = { navController.navigate(Screen.TripsList.createRoute(carId)) },
                    ),
                )
            }

            animatedComposable(
                route = Screen.Entries.route,
                animationConfig = NavigationAnimations.HorizontalSlide,
                arguments = listOf("carId", "month", "group").map(::optional),
                edgeToEdge = true
            ) { entry ->
                val car = entry.arguments?.getString("carId")?.toLongOrNull()
                TransactionsScreen(
                    onEntry = openEntry,
                    onWrite = {
                        if (car != null) navController.navigate(Screen.NewEntry.createRoute(car)) else onWrite()
                    },
                    onBack = { navController.popBackStack() },
                    initialGroup = entry.arguments?.getString("group")?.let(CostGroup::valueOf),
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
                route = Screen.Trend.route,
                animationConfig = NavigationAnimations.HorizontalSlide,
                arguments = listOf(
                    navArgument("metric") { type = NavType.StringType },
                    navArgument("carId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                )
            ) { entry ->
                TrendScreen(
                    metric = TrendMetric.valueOf(entry.arguments?.getString("metric") ?: TrendMetric.COST.name),
                    onBack = { navController.popBackStack() },
                    onEntry = openEntry,
                    onAll = openAll,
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
                    },
                    onReminder = { navController.navigate(Screen.EditReminder.createRoute(expenseId)) },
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
                animationConfig = NavigationAnimations.HorizontalSlide,
                arguments = listOf(optionalCar)
            ) { entry ->
                val carId = entry.arguments?.getString("carId")?.toLongOrNull()
                MonthsScreen(
                    onBack = { navController.popBackStack() },
                    onMonth = { navController.navigate(Screen.MonthDetails.createRoute(it, carId)) },
                )
            }

            animatedComposable(
                route = Screen.MonthDetails.route,
                animationConfig = NavigationAnimations.HorizontalSlide,
                arguments = listOf(
                    navArgument("month") { type = NavType.IntType },
                    navArgument("year") { type = NavType.IntType },
                    optionalCar
                )
            ) { entry ->
                val now = YearMonth.now()
                val month = YearMonth.of(
                    entry.arguments?.getInt("year") ?: now.year,
                    entry.arguments?.getInt("month") ?: now.monthValue,
                )
                MonthDetailsScreen(
                    month = month,
                    onBack = { navController.popBackStack() },
                    onEntry = openEntry,
                    onAll = { filter, group ->
                        navController.navigate(Screen.Entries.createRoute(filter.carIds, group, month))
                    },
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
                route = Screen.NewEntry.route,
                animationConfig = NavigationAnimations.VerticalSlide,
                arguments = listOf(navArgument("carId") { type = NavType.LongType })
            ) { entry ->
                EntryScreen(
                    carId = entry.arguments?.getLong("carId") ?: 0L,
                    initialKind = EntryKind.REFILL,
                    canSwitch = true,
                    // Closing twice must not take the screen underneath with it.
                    onClose = { if (navController.currentBackStackEntry == entry) navController.popBackStack() },
                )
            }

            animatedComposable(
                route = Screen.AddExpense.route,
                animationConfig = NavigationAnimations.VerticalSlide,
                arguments = listOf(navArgument("carId") { type = NavType.LongType })
            ) { entry ->
                EntryScreen(
                    carId = entry.arguments?.getLong("carId") ?: 0L,
                    initialKind = EntryKind.EXPENSE,
                    canSwitch = false,
                    // Closing twice must not take the screen underneath with it.
                    onClose = { if (navController.currentBackStackEntry == entry) navController.popBackStack() },
                )
            }

            animatedComposable(
                route = Screen.AddRefill.route,
                animationConfig = NavigationAnimations.VerticalSlide,
                arguments = listOf(navArgument("carId") { type = NavType.LongType })
            ) { entry ->
                EntryScreen(
                    carId = entry.arguments?.getLong("carId") ?: 0L,
                    initialKind = EntryKind.REFILL,
                    canSwitch = false,
                    // Closing twice must not take the screen underneath with it.
                    onClose = { if (navController.currentBackStackEntry == entry) navController.popBackStack() },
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
                animationConfig = NavigationAnimations.HorizontalSlide,
                arguments = listOf(optionalCar)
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
                arguments = listOf(navArgument("carId") { type = NavType.LongType })
            ) {
                TripsScreen(
                    onBack = { navController.popBackStack() },
                    onTrip = { navController.navigate(Screen.TripDetails.createRoute(it)) },
                    onNewTrip = { navController.navigate(Screen.CreateTrip.createRoute(it)) },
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
                TripsScreen(
                    onBack = { navController.popBackStack() },
                    onTrip = { navController.navigate(Screen.TripDetails.createRoute(it)) },
                    onNewTrip = { navController.navigate(Screen.CreateTrip.createRoute(it)) },
                )
            }
        }

        AnimatedVisibility(
            visible = showNav,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(120)),
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
        ) {
            FloatingNav(
                current = currentTab?.route,
                alerts = navState.alerts,
                onSelect = selectTab,
            )
        }

        SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }
}

/** The one car a statistics page was opened for. Left out, it counts them all. */
private val optionalCar = optional("carId")

private fun optional(name: String) = navArgument(name) {
    type = NavType.StringType
    nullable = true
}
