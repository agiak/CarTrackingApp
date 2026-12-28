package com.agcoding.cartrackingapp.presentation.navigation

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable

/**
 * Extension function to easily apply navigation animations to composable destinations.
 *
 * Provides default professional animations while allowing per-screen customization.
 *
 * @param route The route for the destination
 * @param animationConfig The animation configuration to use (defaults to horizontal slide)
 * @param arguments Optional navigation arguments
 * @param edgeToEdge The screen draws under the system bars and keeps itself clear of them
 * @param content The composable content for this destination
 */
fun NavGraphBuilder.animatedComposable(
    route: String,
    animationConfig: NavigationAnimationConfig = NavigationAnimations.HorizontalSlide,
    arguments: List<androidx.navigation.NamedNavArgument> = emptyList(),
    enterTransition: (AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition)? = null,
    exitTransition: (AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition)? = null,
    popEnterTransition: (AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition)? = null,
    popExitTransition: (AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition)? = null,
    edgeToEdge: Boolean = false,
    content: @androidx.compose.runtime.Composable AnimatedContentScope.(NavBackStackEntry) -> Unit
) {
    composable(
        route = route,
        arguments = arguments,
        enterTransition = enterTransition ?: NavigationAnimations.defaultEnterTransition(animationConfig),
        exitTransition = exitTransition ?: NavigationAnimations.defaultExitTransition(animationConfig),
        popEnterTransition = popEnterTransition ?: NavigationAnimations.defaultPopEnterTransition(animationConfig),
        popExitTransition = popExitTransition ?: NavigationAnimations.defaultPopExitTransition(animationConfig),
    ) { entry ->
        // The tabs draw under the system bars, so the space for them is no
        // longer reserved around the whole NavHost; every other screen gets it
        // here. The modifier also consumes the insets, which stops a screen's
        // own Scaffold from adding the same band a second time.
        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .then(if (edgeToEdge) Modifier else Modifier.windowInsetsPadding(WindowInsets.systemBars))
        ) {
            this@composable.content(entry)
        }
    }
}

