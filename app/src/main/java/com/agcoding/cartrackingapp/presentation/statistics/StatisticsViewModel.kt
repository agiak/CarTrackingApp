package com.agcoding.cartrackingapp.presentation.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agcoding.cartrackingapp.data.preferences.SettingsPreferences
import com.agcoding.cartrackingapp.domain.model.ForecastResult
import com.agcoding.cartrackingapp.domain.model.FuelRefill
import com.agcoding.cartrackingapp.domain.model.Car
import com.agcoding.cartrackingapp.domain.model.DateFilter
import com.agcoding.cartrackingapp.domain.model.GlobalStatistics
import com.agcoding.cartrackingapp.domain.repository.CarRepository
import com.agcoding.cartrackingapp.domain.repository.ExpenseRepository
import com.agcoding.cartrackingapp.domain.repository.RefillRepository
import com.agcoding.cartrackingapp.domain.usecase.forecast.ForecastFuelCostPerKmUseCase
import com.agcoding.cartrackingapp.domain.usecase.forecast.ForecastFuelEfficiencyUseCase
import com.agcoding.cartrackingapp.domain.usecase.statistics.GetGlobalStatisticsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class StatisticsViewModel @Inject constructor(
    private val getGlobalStatisticsUseCase: GetGlobalStatisticsUseCase,
    private val forecastCostPerKmUseCase: ForecastFuelCostPerKmUseCase,
    private val forecastEfficiencyUseCase: ForecastFuelEfficiencyUseCase,
    private val carRepository: CarRepository,
    private val refillRepository: RefillRepository,
    private val expenseRepository: ExpenseRepository,
    private val settingsPreferences: SettingsPreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow<StatisticsUiState>(StatisticsUiState.Loading)
    val uiState: StateFlow<StatisticsUiState> = _uiState.asStateFlow()

    private val _forecastUiState = MutableStateFlow<List<FuelForecastUiState>>(emptyList())
    val forecastUiState: StateFlow<List<FuelForecastUiState>> = _forecastUiState.asStateFlow()

    private val _forecastingEnabled = MutableStateFlow(true)
    val forecastingEnabled: StateFlow<Boolean> = _forecastingEnabled.asStateFlow()

    private val _filter = MutableStateFlow(StatisticsFilter())
    val filter: StateFlow<StatisticsFilter> = _filter.asStateFlow()

    private val _cars = MutableStateFlow<List<Car>>(emptyList())
    val cars: StateFlow<List<Car>> = _cars.asStateFlow()

    /**
     * What the sheet is showing while it is open.
     *
     * Separate from [filter] so that closing the sheet without applying
     * changes nothing: the committed selection is only written when Apply is
     * pressed.
     */
    private val _pendingCarIds = MutableStateFlow<Set<Long>>(emptySet())
    val pendingCarIds: StateFlow<Set<Long>> = _pendingCarIds.asStateFlow()

    private val _showCarFilter = MutableStateFlow(false)
    val showCarFilter: StateFlow<Boolean> = _showCarFilter.asStateFlow()

    private val _showDateFilter = MutableStateFlow(false)
    val showDateFilter: StateFlow<Boolean> = _showDateFilter.asStateFlow()

    /**
     * The years the date sheet offers, from every dated record rather than
     * from refills alone: a year with only expenses in it is still a year the
     * user can ask about.
     */
    val availableYears: StateFlow<List<Int>> = combine(
        refillRepository.getAllRefills(),
        expenseRepository.getAllExpenses(),
    ) { refills, expenses ->
        DateFilter.availableYears(refills.map { it.timestamp } + expenses.map { it.timestamp })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        loadStatistics()
        observeCars()
        observeForecastingSettings()
        loadForecasts()
    }

    private fun loadStatistics() {
        viewModelScope.launch {
            _filter
                .flatMapLatest { filter ->
                    getGlobalStatisticsUseCase(
                        carIds = filter.carIds,
                        dateFilter = filter.dateFilter,
                    )
                }
                .catch { e ->
                    _uiState.value = StatisticsUiState.Error(e.message ?: "Unknown error")
                }
                .collect { statistics ->
                    _uiState.value = StatisticsUiState.Success(statistics)
                }
        }
    }

    private fun observeCars() {
        viewModelScope.launch {
            carRepository.getAllCars().collect { _cars.value = it }
        }
    }

    fun setDateFilter(dateFilter: DateFilter) {
        _filter.value = _filter.value.copy(dateFilter = dateFilter.normalized)
    }

    fun showDateFilter() {
        _showDateFilter.value = true
    }

    fun hideDateFilter() {
        _showDateFilter.value = false
    }

    /** Opens the sheet on the committed selection, or on everything when unfiltered. */
    fun showCarFilter() {
        val committed = _filter.value.carIds
        _pendingCarIds.value = committed.ifEmpty { _cars.value.mapTo(mutableSetOf()) { it.id } }
        _showCarFilter.value = true
    }

    fun hideCarFilter() {
        _showCarFilter.value = false
    }

    fun togglePendingCar(carId: Long, selected: Boolean) {
        _pendingCarIds.value = _pendingCarIds.value.toMutableSet().apply {
            if (selected) add(carId) else remove(carId)
        }
    }

    fun selectAllPendingCars() {
        _pendingCarIds.value = _cars.value.mapTo(mutableSetOf()) { it.id }
    }

    fun clearPendingCars() {
        _pendingCarIds.value = emptySet()
    }

    /**
     * Commits the sheet's selection.
     *
     * Everything selected is stored as "no filter" rather than as the full
     * list, so that a car added later is counted instead of silently sitting
     * outside a filter the user does not remember setting.
     */
    fun applyCarFilter() {
        val pending = _pendingCarIds.value
        val everything = _cars.value.mapTo(mutableSetOf()) { it.id }
        _filter.value = _filter.value.copy(
            carIds = if (pending.isEmpty() || pending == everything) emptySet() else pending
        )
        _showCarFilter.value = false
    }

    private fun observeForecastingSettings() {
        viewModelScope.launch {
            settingsPreferences.settingsFlow
                .collect { settings ->
                    _forecastingEnabled.value = settings.forecastingEnabled
                }
        }
    }

    private fun loadForecasts() {
        viewModelScope.launch {
            // Observe both cars and refills, recompute when either changes
            combine(
                carRepository.getAllCars(),
                refillRepository.getAllRefills(),
                settingsPreferences.settingsFlow
            ) { cars, refills, settings ->
                Triple(cars, refills, settings.forecastingEnabled)
            }.collect { (cars, refills, enabled) ->
                if (!enabled || cars.isEmpty()) {
                    _forecastUiState.value = emptyList()
                    return@collect
                }

                // Compute forecasts on background dispatcher
                val forecasts = withContext(Dispatchers.Default) {
                    cars.map { car ->
                        val carRefills = refills.filter { it.carId == car.id }
                            .sortedBy { it.timestamp }

                        val costPerKmForecast = forecastCostPerKmUseCase(carRefills)
                        val efficiencyForecast = forecastEfficiencyUseCase(carRefills)

                        // Calculate car-specific insights
                        val insights = calculateCarInsights(carRefills, efficiencyForecast)

                        FuelForecastUiState(
                            carId = car.id,
                            carName = car.name,
                            costPerKmForecast = costPerKmForecast,
                            efficiencyForecast = efficiencyForecast,
                            carInsights = insights
                        )
                    }.filter { it.hasSufficientData || it.showLowDataWarning }
                }

                // Hide feature if ALL cars have very low confidence (<20%)
                val hasAnyReliableData = forecasts.any { forecast ->
                    val costConfidence = forecast.costPerKmForecast?.confidence ?: 0.0
                    val efficiencyConfidence = forecast.efficiencyForecast?.confidence ?: 0.0
                    val maxConfidence = maxOf(costConfidence, efficiencyConfidence)
                    maxConfidence >= 0.20 // At least 20% confidence
                }

                _forecastUiState.value = if (hasAnyReliableData) forecasts else emptyList()
            }
        }
    }

    /**
     * Analyze car refill patterns to generate personalized insights.
     */
    private fun calculateCarInsights(
        refills: List<FuelRefill>,
        efficiencyForecast: ForecastResult?
    ): CarSpecificInsights {
        if (refills.size < 3) return CarSpecificInsights()

        // Group refills by month
        val refillsByMonth = refills.groupBy {
            val date = java.time.Instant.ofEpochMilli(it.timestamp)
                .atZone(java.time.ZoneId.systemDefault())
                .toLocalDate()
            date.month.value
        }

        // Calculate average efficiency per month
        val monthlyEfficiency = refillsByMonth.mapValues { (_, monthRefills) ->
            val validRefills = monthRefills.filter { it.tripDistance > 0 && it.litersAdded > 0 }
            if (validRefills.isEmpty()) return@mapValues null

            val totalDistance = validRefills.sumOf { it.tripDistance }
            val totalLiters = validRefills.sumOf { it.litersAdded }
            (totalLiters / totalDistance) * 100
        }.filterValues { it != null }.mapValues { it.value!! }

        if (monthlyEfficiency.isEmpty()) return CarSpecificInsights()

        // Summer months: June, July, August (6, 7, 8)
        val summerMonths = listOf(6, 7, 8)
        val winterMonths = listOf(12, 1, 2)

        val summerEfficiency = monthlyEfficiency.filterKeys { it in summerMonths }.values
        val winterEfficiency = monthlyEfficiency.filterKeys { it in winterMonths }.values
        val otherMonthsEfficiency = monthlyEfficiency.filterKeys { it !in summerMonths && it !in winterMonths }.values

        val avgSummer = if (summerEfficiency.isNotEmpty()) summerEfficiency.average() else null
        val avgWinter = if (winterEfficiency.isNotEmpty()) winterEfficiency.average() else null
        val avgOther = if (otherMonthsEfficiency.isNotEmpty()) otherMonthsEfficiency.average() else null

        // Detect seasonal issues (>10% worse than other months)
        val hasSummerIssue = avgSummer != null && avgOther != null && avgSummer > avgOther * 1.1
        val hasWinterIssue = avgWinter != null && avgOther != null && avgWinter > avgOther * 1.1

        // Weather stable if all seasons are within 5% of each other
        val isWeatherStable = if (avgSummer != null && avgWinter != null && avgOther != null) {
            val max = maxOf(avgSummer, avgWinter, avgOther)
            val min = minOf(avgSummer, avgWinter, avgOther)
            (max - min) / min < 0.05
        } else false

        // Calculate monthly variation
        val avgEfficiency = monthlyEfficiency.values.average()
        val variation = if (monthlyEfficiency.size > 1) {
            monthlyEfficiency.values.map { kotlin.math.abs(it - avgEfficiency) / avgEfficiency }.average()
        } else 0.0

        // Trend detection
        val trend = efficiencyForecast?.trend ?: 0.0
        val hasIncreasingTrend = trend > 0.001
        val hasImprovingTrend = trend < -0.001

        return CarSpecificInsights(
            hasSummerConsumptionIssue = hasSummerIssue,
            hasWinterConsumptionIssue = hasWinterIssue,
            isWeatherStable = isWeatherStable,
            hasIncreasingTrend = hasIncreasingTrend,
            hasImprovingTrend = hasImprovingTrend,
            avgMonthlyVariation = variation
        )
    }
}

/**
 * What the screen is counting.
 *
 * An empty [carIds] means every car, not none: see applyCarFilter.
 */
data class StatisticsFilter(
    val dateFilter: DateFilter = DateFilter(),
    val carIds: Set<Long> = emptySet(),
) {
    val isAllCars: Boolean get() = carIds.isEmpty()
}

sealed class StatisticsUiState {
    object Loading : StatisticsUiState()
    data class Success(val statistics: GlobalStatistics) : StatisticsUiState()
    data class Error(val message: String) : StatisticsUiState()
}

