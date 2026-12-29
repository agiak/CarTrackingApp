package com.agcoding.cartrackingapp.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.navigation.FloatingWindow
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.Navigator
import androidx.navigation.compose.LocalOwnersProvider
import androidx.navigation.get
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Destinations that open over the screen you are on, which stays where it is.
 *
 * Each opening is a back stack entry like any other, so its ViewModels are new
 * every time and gone when it closes. The destination draws its own sheet and
 * pops itself once that has slid away.
 */
@Navigator.Name("sheet")
class SheetNavigator : Navigator<SheetNavigator.Destination>() {

    internal val open: StateFlow<List<NavBackStackEntry>>
        get() = if (isAttached) state.backStack else MutableStateFlow(emptyList())

    override fun createDestination() = Destination(this) {}

    override fun navigate(entries: List<NavBackStackEntry>, navOptions: NavOptions?, navigatorExtras: Extras?) =
        entries.forEach { state.push(it) }

    override fun popBackStack(popUpTo: NavBackStackEntry, savedState: Boolean) = state.pop(popUpTo, savedState)

    class Destination(
        navigator: SheetNavigator,
        internal val content: @Composable (NavBackStackEntry) -> Unit,
    ) : NavDestination(navigator), FloatingWindow
}

fun NavGraphBuilder.sheet(
    route: String,
    arguments: List<NamedNavArgument> = emptyList(),
    content: @Composable (NavBackStackEntry) -> Unit,
) = addDestination(
    SheetNavigator.Destination(provider[SheetNavigator::class], content).also { destination ->
        destination.route = route
        arguments.forEach { destination.addArgument(it.name, it.argument) }
    }
)

/** Goes after the NavHost, which gives the navigator its back stack. */
@Composable
fun SheetHost(navigator: SheetNavigator) {
    val holder = rememberSaveableStateHolder()
    val open by navigator.open.collectAsState()
    open.forEach { entry ->
        key(entry.id) {
            entry.LocalOwnersProvider(holder) { (entry.destination as SheetNavigator.Destination).content(entry) }
        }
    }
}
