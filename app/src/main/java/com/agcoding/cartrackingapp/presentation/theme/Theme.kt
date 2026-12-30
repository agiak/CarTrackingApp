package com.agcoding.cartrackingapp.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.agcoding.cartrackingapp.data.preferences.ColorPalette

@Composable
fun CarTrackingAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    colorPalette: ColorPalette = ColorPalette.OCEAN_TEAL,
    content: @Composable () -> Unit
) {
    // Previews only. The app itself calls AppTheme from MainActivity; this
    // delegates to it so that what a preview shows is what ships, rather than
    // a second design system that drifts quietly away from the first.
    AppTheme(colorPalette = colorPalette, isDark = darkTheme) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            content()
        }
    }
}
