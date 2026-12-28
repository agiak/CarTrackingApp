package com.agcoding.cartrackingapp.presentation.settings

import com.agcoding.cartrackingapp.data.preferences.AppTheme
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agcoding.cartrackingapp.BuildConfig
import com.agcoding.cartrackingapp.cloud.domain.repository.CloudRepository
import com.agcoding.cartrackingapp.data.local.database.dao.ExpenseCategoryDao
import com.agcoding.cartrackingapp.data.preferences.AppLanguage
import com.agcoding.cartrackingapp.data.preferences.ColorPalette
import com.agcoding.cartrackingapp.data.preferences.ColorPalettePreferences
import com.agcoding.cartrackingapp.data.preferences.DataMetadataPreferences
import com.agcoding.cartrackingapp.data.preferences.SelectedCarPreferences
import com.agcoding.cartrackingapp.data.preferences.selectedCar
import com.agcoding.cartrackingapp.data.preferences.SettingsPreferences
import com.agcoding.cartrackingapp.domain.model.Car
import com.agcoding.cartrackingapp.domain.repository.CarRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Each row says how things stand, so most answers need no second screen. */
data class SettingsHome(
    val email: String? = null,
    val car: Car? = null,
    val cars: Int = 0,
    val palette: ColorPalette = ColorPalette.OCEAN_TEAL,
    val theme: AppTheme = AppTheme.SYSTEM,
    val language: AppLanguage = AppLanguage.GREEK,
    val ownCategories: Int = 0,
    val remindersOn: Boolean = true,
    val lastChange: Long? = null,
    val version: String = BuildConfig.VERSION_NAME,
    val debug: Boolean = BuildConfig.DEBUG,
)

@HiltViewModel
class SettingsHomeViewModel @Inject constructor(
    carRepository: CarRepository,
    selection: SelectedCarPreferences,
    palettes: ColorPalettePreferences,
    settings: SettingsPreferences,
    categories: ExpenseCategoryDao,
    metadata: DataMetadataPreferences,
    cloud: CloudRepository,
) : ViewModel() {
    private val cars = combine(carRepository.getAllCars(), selection.carId) { cars, id ->
        cars.selectedCar(id) to cars.size
    }
    private val extras = combine(
        categories.getCustomCategories(), metadata.lastDataModifiedAt, cloud.state,
    ) { own, changed, state -> Triple(own.size, changed, state.session?.email) }

    val state = combine(
        cars, palettes.selectedPaletteFlow, settings.settingsFlow, extras,
    ) { (car, count), palette, app, (own, changed, email) ->
        SettingsHome(
            email = email,
            car = car,
            cars = count,
            palette = palette,
            theme = app.theme,
            language = app.language,
            ownCategories = own,
            remindersOn = app.notificationsEnabled,
            lastChange = changed,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsHome())
}
