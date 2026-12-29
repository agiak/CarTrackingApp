package com.agcoding.cartrackingapp.presentation.settings.appearance

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.data.preferences.AppLanguage
import com.agcoding.cartrackingapp.data.preferences.AppTheme
import com.agcoding.cartrackingapp.data.preferences.ColorPalette
import com.agcoding.cartrackingapp.presentation.components.Page
import com.agcoding.cartrackingapp.presentation.components.title
import com.agcoding.cartrackingapp.presentation.look.LookPicker
import com.agcoding.cartrackingapp.presentation.look.LookState
import com.agcoding.cartrackingapp.presentation.settings.SettingsViewModel

@Composable
fun AppearanceSettingsScreen(
    onNavigateBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val palette by viewModel.colorPalettePreferences.selectedPaletteFlow
        .collectAsStateWithLifecycle(initialValue = viewModel.colorPalettePreferences.latest)
    AppearanceContent(
        state = LookState(uiState.appSettings.theme, palette, uiState.appSettings.language),
        onNavigateBack = onNavigateBack,
        onTheme = viewModel::updateTheme,
        onPalette = viewModel::updateColorPalette,
        onLanguage = viewModel::updateLanguage,
    )
}

@Composable
fun AppearanceContent(
    state: LookState,
    onNavigateBack: () -> Unit = {},
    onTheme: (AppTheme) -> Unit = {},
    onPalette: (ColorPalette) -> Unit = {},
    onLanguage: (AppLanguage) -> Unit = {},
) {
    Page(title = stringResource(R.string.look_title), onBack = onNavigateBack) {
        item { LookPicker(state, onTheme, onPalette, onLanguage) }
    }
}
