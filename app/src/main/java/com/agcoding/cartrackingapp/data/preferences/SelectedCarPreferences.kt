package com.agcoding.cartrackingapp.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.agcoding.cartrackingapp.domain.model.Car
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.selectedCarDataStore by preferencesDataStore(name = "selected_car")

/**
 * The car the home screen is showing, remembered between launches.
 *
 * Separate from the default car on purpose: looking at the other car for a
 * moment must not change which one the widgets write to.
 */
@Singleton
class SelectedCarPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val key = longPreferencesKey("car_id")

    val carId: Flow<Long?> = context.selectedCarDataStore.data.map { it[key] }

    suspend fun select(carId: Long) {
        context.selectedCarDataStore.edit { it[key] = carId }
    }
}

/** The chosen car, or the default one, or the first — in that order. */
fun List<Car>.selectedCar(id: Long?): Car? =
    firstOrNull { it.id == id } ?: firstOrNull { it.isDefault } ?: firstOrNull()
