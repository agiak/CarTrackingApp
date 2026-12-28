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
        selectedIcon = AppIcons.ArrowsDownUpFill,
        unselectedIcon = AppIcons.ArrowsDownUp,
        labelResId = R.string.nav_transactions
    )

    object Statistics : BottomNavItem(
        route = "statistics_tab",
        selectedIcon = AppIcons.ChartBarFill,
        unselectedIcon = AppIcons.ChartBar,
        labelResId = R.string.nav_statistics
    )
}

val bottomNavItems = listOf(
    BottomNavItem.Cars,
    BottomNavItem.Transactions,
    BottomNavItem.Statistics,
)
