package com.agcoding.cartrackingapp.presentation.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.data.preferences.AppLanguage
import com.agcoding.cartrackingapp.data.preferences.AppTheme
import com.agcoding.cartrackingapp.data.preferences.ColorPalette
import com.agcoding.cartrackingapp.presentation.components.PrimaryButton
import com.agcoding.cartrackingapp.presentation.components.title
import com.agcoding.cartrackingapp.presentation.look.LookPicker
import com.agcoding.cartrackingapp.presentation.look.LookState
import com.agcoding.cartrackingapp.presentation.settings.SettingsViewModel
import com.agcoding.cartrackingapp.presentation.theme.AppTheme

/** Theme, colour and language, before seeing any of the app. */
@Composable
fun OnboardingThemeScreen(onContinue: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val palette by viewModel.colorPalettePreferences.selectedPaletteFlow
        .collectAsStateWithLifecycle(initialValue = viewModel.colorPalettePreferences.latest)
    LookStep(
        LookState(uiState.appSettings.theme, palette, uiState.appSettings.language),
        viewModel::updateTheme, viewModel::updateColorPalette, viewModel::updateLanguage, onContinue,
    )
}

@Composable
fun LookStep(
    state: LookState,
    onTheme: (AppTheme) -> Unit = {},
    onPalette: (ColorPalette) -> Unit = {},
    onLanguage: (AppLanguage) -> Unit = {},
    onContinue: () -> Unit = {},
) {
    OnboardingStep(
        step = SetupStep.LOOK,
        title = stringResource(R.string.start_look_title),
        body = stringResource(R.string.start_look_body),
        bottom = { PrimaryButton(stringResource(R.string.start_continue), onContinue) },
    ) {
        LookPicker(state, onTheme, onPalette, onLanguage)
    }
}
