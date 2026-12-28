package com.agcoding.cartrackingapp.presentation.navigation

import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import com.agcoding.cartrackingapp.R

sealed class BottomNavItem(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    @StringRes val labelResId: Int
) {
    object Cars : BottomNavItem(
        route = "cars",
        selectedIcon = AppIcons.CarProfileFill,
        unselectedIcon = AppIcons.CarProfile,
        labelResId = R.string.nav_cars
    )

    object Transactions : BottomNavItem(
        route = "transactions",
        selectedIcon = AppIcons.Receipt,
        unselectedIcon = AppIcons.Receipt,
        labelResId = R.string.nav_transactions
    )

    object Statistics : BottomNavItem(
        route = "statistics_tab",
        selectedIcon = AppIcons.ChartBarFill,
        unselectedIcon = AppIcons.ChartBar,
        labelResId = R.string.nav_statistics
    )

    object Settings : BottomNavItem(
        route = "settings",
        selectedIcon = AppIcons.GearSix,
        unselectedIcon = AppIcons.GearSix,
        labelResId = R.string.nav_settings
    )
}

val bottomNavItems = listOf(
    BottomNavItem.Cars,
    BottomNavItem.Transactions,
    BottomNavItem.Statistics,
    BottomNavItem.Settings
)

