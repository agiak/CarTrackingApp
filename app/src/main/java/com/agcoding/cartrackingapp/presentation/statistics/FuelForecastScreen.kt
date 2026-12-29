package com.agcoding.cartrackingapp.presentation.statistics

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.presentation.components.AppFilterChip
import com.agcoding.cartrackingapp.presentation.components.EmptyMessage
import com.agcoding.cartrackingapp.presentation.components.Page
import com.agcoding.cartrackingapp.presentation.components.ScrollingChips
import com.agcoding.cartrackingapp.presentation.components.detailSkeleton
import com.agcoding.cartrackingapp.presentation.components.icon
import com.agcoding.cartrackingapp.presentation.components.title
import com.agcoding.cartrackingapp.presentation.statistics.components.FuelForecastSection
import com.agcoding.cartrackingapp.presentation.statistics.filter.carName
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons

/**
 * What next month is likely to cost, one car at a time. How much to trust it is
 * said by the bar inside each forecast, where it applies.
 */
@Composable
fun FuelForecastScreen(
    onNavigateBack: () -> Unit,
    viewModel: FuelForecastViewModel = hiltViewModel(),
) {
    val forecasts by viewModel.forecastUiState.collectAsStateWithLifecycle()
    val enabled by viewModel.forecastingEnabled.collectAsStateWithLifecycle()
    FuelForecastContent(forecasts, enabled, onNavigateBack)
}

/** [forecasts] is null until it has been worked out. */
@Composable
fun FuelForecastContent(
    forecasts: List<FuelForecastUiState>?,
    enabled: Boolean = true,
    onBack: () -> Unit = {},
) {
    // By id and not by place, so a car added meanwhile does not move the choice.
    var carId by rememberSaveable { mutableLongStateOf(-1L) }
    val shown = forecasts?.firstOrNull { it.carId == carId } ?: forecasts?.firstOrNull()
    Page(
        title = stringResource(R.string.stats_deeper_forecast),
        onBack = onBack,
        pinned = if (enabled && forecasts != null && forecasts.size > 1) {
            {
                ScrollingChips {
                    forecasts.forEach {
                        AppFilterChip(it.carName, it.carId == shown?.carId, { carId = it.carId })
                    }
                }
            }
        } else null,
    ) {
        when {
            !enabled -> item {
                EmptyMessage(
                    icon = AppIcons.ChartLineUp,
                    title = stringResource(R.string.forecast_off),
                    body = stringResource(R.string.forecast_off_body),
                )
            }
            forecasts == null -> detailSkeleton()
            shown == null -> item {
                EmptyMessage(
                    icon = AppIcons.ChartLineUp,
                    title = stringResource(R.string.forecast_none),
                    body = stringResource(R.string.forecast_none_body),
                )
            }
            else -> item { FuelForecastSection(shown) }
        }
    }
}
