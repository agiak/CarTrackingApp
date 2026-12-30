package com.agcoding.cartrackingapp.presentation.settings

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.Car
import com.agcoding.cartrackingapp.domain.repository.CarRepository
import com.agcoding.cartrackingapp.presentation.components.AppBottomSheet
import com.agcoding.cartrackingapp.presentation.components.CarField
import com.agcoding.cartrackingapp.presentation.components.LinkRow
import com.agcoding.cartrackingapp.presentation.components.SectionLabel
import com.agcoding.cartrackingapp.presentation.components.SheetHeader
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import com.agcoding.cartrackingapp.widget.QuickAddWidgetConfigActivity
import com.agcoding.cartrackingapp.widget.QuickAddWidgetReceiver
import com.agcoding.cartrackingapp.widget.WidgetDataProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/** What the widgets write to, and the ones already on the phone's home screen. */
data class WidgetSettings(
    val cars: List<Car> = emptyList(),
    val car: Car? = null,
    val placed: List<PlacedWidget> = emptyList(),
)

/** One widget on the home screen and the car it shows. */
data class PlacedWidget(val id: Int, val carName: String)

@HiltViewModel
class WidgetSettingsViewModel @Inject constructor(
    carRepository: CarRepository,
    @ApplicationContext private val context: Context,
) : ViewModel() {
    // The answers live in plain preferences the widgets can read, and those do not
    // announce their changes. This asks for another look.
    private val looks = MutableStateFlow(0)

    val state: StateFlow<WidgetSettings> = combine(carRepository.getAllCars(), looks) { cars, _ ->
        val car = WidgetDataProvider.defaultCar(context, cars)
        WidgetSettings(cars, car, placed(cars, car))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WidgetSettings())

    private fun placed(cars: List<Car>, default: Car?): List<PlacedWidget> =
        AppWidgetManager.getInstance(context)
            ?.getAppWidgetIds(ComponentName(context, QuickAddWidgetReceiver::class.java))
            .orEmpty()
            .toList()
            .mapNotNull { id ->
                val own = QuickAddWidgetConfigActivity.getWidgetCarId(context, id)
                (cars.firstOrNull { it.id == own } ?: default)?.let { PlacedWidget(id, it.name) }
            }

    fun refresh() = looks.update { it + 1 }

    fun choose(car: Car) {
        WidgetDataProvider.saveDefaultCarId(context, car.id)
        QuickAddWidgetReceiver.updateWidgets(context)
        refresh()
    }
}

private fun IntArray?.orEmpty(): IntArray = this ?: IntArray(0)

/** The car for the widgets, those in place, and how to add one, which only the phone can do. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WidgetSheet(widgets: WidgetSettings, onCar: (Car) -> Unit, onDismiss: () -> Unit) {
    AppBottomSheet(onDismissRequest = onDismiss) { WidgetSheetContent(widgets, onCar, onDismiss) }
}

@Composable
fun WidgetSheetContent(widgets: WidgetSettings, onCar: (Car) -> Unit, onDismiss: () -> Unit) {
    val scheme = LocalAppColorScheme.current
    val context = LocalContext.current
    Column(
        Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
    ) {
        SheetHeader(title = stringResource(R.string.settings_widgets), onClose = onDismiss)
        Spacer(Modifier.height(12.dp))
        if (widgets.car != null) {
            CarField(widgets.cars, widgets.car, onCar)
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.widget_car_body),
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.contentSecondary,
            )
        }
        if (widgets.placed.isNotEmpty()) {
            SectionLabel(stringResource(R.string.widget_placed), Modifier.padding(top = 24.dp, bottom = 4.dp))
            widgets.placed.forEach { widget ->
                LinkRow(
                    AppIcons.SquaresFour,
                    widget.carName,
                    onClick = {
                        context.startActivity(
                            Intent(context, QuickAddWidgetConfigActivity::class.java)
                                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widget.id)
                        )
                    },
                    detail = stringResource(R.string.widget_placed_change),
                    horizontalPadding = 0,
                )
            }
        }
        SectionLabel(stringResource(R.string.widget_help), Modifier.padding(top = 24.dp, bottom = 8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(R.string.widget_help_1, R.string.widget_help_2, R.string.widget_help_3).forEachIndexed { i, step ->
                Text(
                    "${i + 1}. ${stringResource(step)}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = scheme.contentPrimary,
                )
            }
        }
    }
}
