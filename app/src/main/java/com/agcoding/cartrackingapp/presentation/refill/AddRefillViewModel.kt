package com.agcoding.cartrackingapp.presentation.refill

import com.agcoding.cartrackingapp.R
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agcoding.cartrackingapp.BuildConfig
import com.agcoding.cartrackingapp.data.local.LocationProvider
import com.agcoding.cartrackingapp.data.preferences.SettingsPreferences
import com.agcoding.cartrackingapp.data.voice.SpeechRecognitionEvent
import com.agcoding.cartrackingapp.data.voice.SpeechRecognitionService
import com.agcoding.cartrackingapp.domain.model.VoiceParsingResult
import com.agcoding.cartrackingapp.domain.model.VoiceRefillData
import com.agcoding.cartrackingapp.domain.usecase.refill.AddFuelRefillUseCase
import com.agcoding.cartrackingapp.domain.usecase.voice.ParseVoiceRefillUseCase
import com.agcoding.cartrackingapp.domain.usecase.voice.VoiceAutoStopDetector
import com.agcoding.cartrackingapp.domain.validation.RefillValidator
import com.agcoding.cartrackingapp.shared.domain.result.Result
import com.agcoding.cartrackingapp.util.GeocodingUtil
import com.agcoding.cartrackingapp.util.formatForDecimalInput
import com.agcoding.cartrackingapp.util.parseLocalizedDouble
import com.agcoding.cartrackingapp.util.sanitizeDecimalInput
import com.agcoding.cartrackingapp.widget.QuickAddWidgetReceiver
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AddRefillViewModel @Inject constructor(
    private val addFuelRefillUseCase: AddFuelRefillUseCase,
    private val carRepository: com.agcoding.cartrackingapp.domain.repository.CarRepository,
    private val refillRepository: com.agcoding.cartrackingapp.domain.repository.RefillRepository,
    private val locationProvider: LocationProvider,
    private val speechRecognitionService: SpeechRecognitionService,
    private val parseVoiceRefillUseCase: ParseVoiceRefillUseCase,
    private val settingsPreferences: SettingsPreferences,
    @ApplicationContext private val context: android.content.Context,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private var carId: Long = 0L

    /** The car the form is currently prepared for; see [setCarId]. */
    private var preparedCarId: Long? = null

    private val _uiState = MutableStateFlow(AddRefillUiState())
    val uiState: StateFlow<AddRefillUiState> = _uiState.asStateFlow()

    private val _showDatePicker = MutableStateFlow(false)
    val showDatePicker: StateFlow<Boolean> = _showDatePicker.asStateFlow()

    // Voice recognition state
    private val _voiceState = MutableStateFlow<VoiceRefillState>(VoiceRefillState.Idle)
    val voiceState: StateFlow<VoiceRefillState> = _voiceState.asStateFlow()

    // Asked once, not on every read: this is a PackageManager query and the
    // form reads it while composing, so a `get()` here cost a binder call per
    // recomposition — on every keystroke in the sheet. Whether a speech
    // recogniser is installed cannot change while the form is open.
    val isVoiceAvailable: Boolean by lazy { speechRecognitionService.isAvailable() }

    /**
     * Ends the recording by itself once cost, liters and distance have all been
     * heard, exactly as if the user had pressed Stop.
     */
    private val voiceAutoStopDetector = VoiceAutoStopDetector(
        scope = viewModelScope,
        parser = parseVoiceRefillUseCase
    ) { data ->
        Timber.d("Auto-stopping voice entry: all fields captured -> $data")
        speechRecognitionService.stopListeningManually()
    }

    /**
     * Prepares the form for [id]: fills in the odometer the car is on and, with
     * permission, starts looking up where the user is.
     *
     * Both of those write state, so calling this again for a car the form is
     * already prepared for would start a second location fix and a second
     * reverse geocode for nothing. [resetForm] clears the guard, so the next
     * time the form is opened it is prepared again.
     */
    fun setCarId(id: Long) {
        if (preparedCarId == id) return
        preparedCarId = id
        carId = id

        // Load car's current odometer
        viewModelScope.launch {
            try {
                val car = carRepository.getCarById(carId).first()
                if (car != null) {
                    // What this refill is compared with while it is typed.
                    val before = refillRepository.getRefillsByCarId(carId).first()
                        .filter { it.tripDistance > 0 && it.litersAdded > 0 }
                    val km = before.sumOf { it.tripDistance }
                    _uiState.value = _uiState.value.copy(
                        carName = car.name,
                        previousOdometer = car.currentOdometer,
                        odometer = car.currentOdometer.toInt().toString(),
                        averageConsumption = if (km > 0) before.sumOf { it.litersAdded } / km * 100 else null,
                        previousTrip = before.maxByOrNull { it.timestamp }?.tripDistance,
                    )
                }
            } catch (e: Exception) {
                android.util.Log.e("AddRefillVM", "Unexpected error", e)
            }
        }

        if (carId > 0 && locationProvider.hasLocationPermission()) {
            fetchLocation()
        }
    }

    fun updateAmountPaid(value: String) {
        val clean = sanitizeDecimalInput(value)
        val costError = if (clean.isBlank()) null else RefillValidator.validateCost(context, clean)
        _uiState.value = _uiState.value.copy(
            amountPaid = clean,
            errorMessage = null,
            fieldErrors = if (costError != null) {
                _uiState.value.fieldErrors + ("cost" to costError)
            } else {
                _uiState.value.fieldErrors - "cost"
            }
        )
    }

    fun updateLitersAdded(value: String) {
        val clean = sanitizeDecimalInput(value)
        val litersError = if (clean.isBlank()) null else RefillValidator.validateLiters(context, clean)
        _uiState.value = _uiState.value.copy(
            litersAdded = clean,
            errorMessage = null,
            fieldErrors = if (litersError != null) {
                _uiState.value.fieldErrors + ("liters" to litersError)
            } else {
                _uiState.value.fieldErrors - "liters"
            }
        )
    }

    fun updateTripDistance(value: String) {
        val clean = sanitizeDecimalInput(value)
        val distanceError = if (clean.isBlank()) null else RefillValidator.validateDistance(context, clean)
        _uiState.value = _uiState.value.copy(
            tripDistance = clean,
            errorMessage = null,
            fieldErrors = if (distanceError != null) {
                _uiState.value.fieldErrors + ("distance" to distanceError)
            } else {
                _uiState.value.fieldErrors - "distance"
            }
        )
    }

    fun updateOdometer(value: String) {
        val odometerError = RefillValidator.validateOdometer(context, value, _uiState.value.previousOdometer)
        _uiState.value = _uiState.value.copy(
            odometer = value,
            errorMessage = null,
            fieldErrors = if (odometerError != null) {
                _uiState.value.fieldErrors + ("odometer" to odometerError)
            } else {
                _uiState.value.fieldErrors - "odometer"
            }
        )
    }

    fun updateNotes(value: String) {
        _uiState.value = _uiState.value.copy(notes = value)
    }

    fun showDatePicker() {
        _showDatePicker.value = true
    }

    fun hideDatePicker() {
        _showDatePicker.value = false
    }

    fun updateDate(dateMillis: Long) {
        _uiState.value = _uiState.value.copy(selectedDateMillis = dateMillis)
        hideDatePicker()
    }

    private fun fetchLocation() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingLocation = true)
            val location = locationProvider.getCurrentLocation()
            _uiState.value = _uiState.value.copy(
                location = location,
                isLoadingLocation = false
            )

            // Reverse-geocode to a readable name. Don't clobber a name the user
            // already typed manually.
            if (location != null && _uiState.value.locationName.isBlank()) {
                _uiState.value = _uiState.value.copy(isLoadingLocationName = true)
                val name = GeocodingUtil.getAddressFromLocation(
                    context, location.latitude, location.longitude
                )
                _uiState.value = _uiState.value.copy(
                    locationName = if (_uiState.value.locationName.isBlank()) name.orEmpty()
                    else _uiState.value.locationName,
                    isLoadingLocationName = false
                )
            }
        }
    }

    fun updateLocationName(value: String) {
        _uiState.value = _uiState.value.copy(locationName = value)
    }

    fun saveRefill(onSuccess: () -> Unit) {
        val state = _uiState.value

        // Use RefillValidator for comprehensive validation
        val validationResult = RefillValidator.validateRefill(
            context = context,
            liters = state.litersAdded,
            cost = state.amountPaid,
            distance = state.tripDistance
        )

        if (!validationResult.isValid) {
            _uiState.value = state.copy(fieldErrors = validationResult.errors)
            return
        }

        // Parse validated values
        val amount = state.amountPaid.parseLocalizedDouble() ?: 0.0
        val liters = state.litersAdded.parseLocalizedDouble() ?: 0.0
        val distance = state.tripDistance.parseLocalizedDouble() ?: 0.0

        viewModelScope.launch {
            _uiState.value = state.copy(isSaving = true, errorMessage = null, fieldErrors = emptyMap())

            when (val result = addFuelRefillUseCase(
                carId = carId,
                amountPaid = amount,
                litersAdded = liters,
                tripDistance = distance,
                timestamp = state.selectedDateMillis,
                location = state.location,
                locationName = state.locationName.takeIf { it.isNotBlank() },
                notes = state.notes.takeIf { it.isNotBlank() },
            )) {
                is Result.Success -> {
                    QuickAddWidgetReceiver.updateWidgets(context)
                    _uiState.value = state.copy(isSaving = false)
                    resetForm()
                    onSuccess()
                }
                is Result.Error -> _uiState.value = state.copy(
                    isSaving = false,
                    errorMessage = context.getString(R.string.entry_failed),
                )
            }
        }
    }

    // ===== Voice Entry Methods =====

    /**
     * Start voice entry for refill data
     * Prioritizes Greek language support
     */
    fun startVoiceEntry() {
        if (!speechRecognitionService.isAvailable()) {
            _voiceState.value = VoiceRefillState.Error()
            return
        }

        voiceAutoStopDetector.reset()
        _voiceState.value = VoiceRefillState.Listening("")

        viewModelScope.launch {
            // Get device locale, prefer Greek if available
            val deviceLocale = speechRecognitionService.getDeviceLocale()
            val languageCode = if (deviceLocale.startsWith("el")) {
                "el-GR" // Explicitly use Greek
            } else {
                deviceLocale
            }

            Timber.d( "Starting voice recognition with locale: $languageCode")

            speechRecognitionService.startListening(
                languageCode = languageCode
            ).collect { event ->
                handleSpeechRecognitionEvent(event)
            }
        }
    }

    /**
     * Handle speech recognition events
     */
    private suspend fun handleSpeechRecognitionEvent(event: SpeechRecognitionEvent) {
        when (event) {
            is SpeechRecognitionEvent.ReadyForSpeech -> {
                _voiceState.value = VoiceRefillState.Listening("")
            }
            is SpeechRecognitionEvent.BeginningOfSpeech -> {
                _voiceState.value = VoiceRefillState.Listening("")
            }
            is SpeechRecognitionEvent.PartialResults -> {
                // Also drives the auto-stop: recording ends on its own once all
                // three fields have been heard and the reading settles.
                val captured = voiceAutoStopDetector.onPartialTranscript(event.text)
                _voiceState.value = VoiceRefillState.Listening(event.text, captured)
            }
            is SpeechRecognitionEvent.Results -> {
                voiceAutoStopDetector.reset()
                _voiceState.value = VoiceRefillState.Processing(event.text)
                parseVoiceTranscript(event.text, event.alternatives)
            }
            is SpeechRecognitionEvent.Error -> {
                voiceAutoStopDetector.reset()
                Timber.w("Voice entry failed: ${event.message}")
                _voiceState.value = VoiceRefillState.Error()
            }
            else -> { /* Ignore other events */ }
        }
    }

    /**
     * Parse voice transcript using LLM or regex
     * Uses the selected LLM model from settings
     */
    private suspend fun parseVoiceTranscript(
        transcript: String,
        alternatives: List<String> = emptyList()
    ) {
        try {
            Timber.d( "Parsing transcript: '$transcript' (${alternatives.size} alternatives)")

            // Get the selected LLM model from preferences
            val selectedModel = settingsPreferences.llmModelFlow.first()
            Timber.d( "Selected LLM model: ${selectedModel.displayName} (${selectedModel.modelId})")

            // Get OpenAI API key from BuildConfig (if configured)
            // To configure: Add to local.properties: OPENAI_API_KEY=your_key_here
            // Then in build.gradle.kts: buildConfigField("String", "OPENAI_API_KEY", "\"${properties["OPENAI_API_KEY"]}\"")
            val apiKey: String? = try {
                BuildConfig.OPENAI_API_KEY.takeIf { it.isNotBlank() }
            } catch (e: Exception) {
                null // API key not configured, will use regex fallback
            }

            // Pass the API key so the smarter LLM parser is used when one is
            // configured; the use case falls back to local parsing otherwise.
            // Alternatives let the local parser pick the reading that yields valid data.
            val result = parseVoiceRefillUseCase(transcript, apiKey, selectedModel, alternatives)

            when (result) {
                is VoiceParsingResult.Success -> {
                    Timber.d( "Parse SUCCESS: ${result.data}")
                    _voiceState.value = VoiceRefillState.Parsed(result.data)
                }
                is VoiceParsingResult.LowConfidence -> {
                    Timber.d( "Parse LOW CONFIDENCE: ${result.data}")
                    _voiceState.value = VoiceRefillState.Parsed(result.data, lowConfidence = true)
                }
                is VoiceParsingResult.Error -> {
                    Timber.e( "Parse ERROR: ${result.message}")
                    _voiceState.value = VoiceRefillState.Error(result.transcript)
                }
            }
        } catch (e: Exception) {
            Timber.e(e, "Exception parsing transcript: ${e.message}")
            _voiceState.value = VoiceRefillState.Error(transcript)
        }
    }

    /**
     * Confirm and apply parsed voice data to form
     * Uses US Locale to ensure period (.) as decimal separator
     */
    fun confirmVoiceParsedData() {
        val currentVoiceState = _voiceState.value
        if (currentVoiceState is VoiceRefillState.Parsed) {
            val data = currentVoiceState.data

            Timber.d( "Applying parsed data to form:")
            Timber.d( "  cost=${data.cost}, liters=${data.liters}, distance=${data.distance}")

            // Apply parsed data to form fields as raw comma-decimal values. Whole
            // numbers stay whole ("38", not "38,0") — a decimal only appears when
            // the user actually spoke one.
            if (data.cost != null && data.cost > 0) {
                val formatted = data.cost.formatForDecimalInput()
                Timber.d( "  Applying cost: $formatted")
                updateAmountPaid(formatted)
            }
            if (data.liters != null && data.liters > 0) {
                val formatted = data.liters.formatForDecimalInput()
                Timber.d( "  Applying liters: $formatted")
                updateLitersAdded(formatted)
            }
            if (data.distance != null && data.distance > 0) {
                val formatted = data.distance.toInt().toString()
                Timber.d( "  Applying distance: $formatted")
                updateTripDistance(formatted)
            }

            // Reset voice state
            _voiceState.value = VoiceRefillState.Idle
        }
    }

    /**
     * Manually stop voice recording (user pressed Stop button)
     * This triggers the final results processing
     */
    fun stopVoiceRecording() {
        Timber.d( "User manually stopped recording")
        voiceAutoStopDetector.reset()
        speechRecognitionService.stopListeningManually()
        // State will be updated when onResults callback fires
    }

    /**
     * Cancel voice entry (dismiss without processing)
     */
    fun cancelVoiceEntry() {
        Timber.d( "User cancelled voice entry")
        voiceAutoStopDetector.reset()
        speechRecognitionService.stopListening()
        _voiceState.value = VoiceRefillState.Idle
    }

    /**
     * Stop voice listening (internal cleanup)
     */
    fun stopVoiceEntry() {
        speechRecognitionService.stopListening()
    }

    fun resetForm() {
        // The form is no longer prepared for anything, so the next setCarId has
        // to do its work again.
        preparedCarId = null
        _uiState.value = AddRefillUiState()
        _showDatePicker.value = false
        voiceAutoStopDetector.reset()
        _voiceState.value = VoiceRefillState.Idle
        speechRecognitionService.stopListening()
    }

    override fun onCleared() {
        super.onCleared()
        speechRecognitionService.stopListening()
    }
}

/**
 * UI State for refill form
 */
data class AddRefillUiState(
    val carName: String = "",
    val averageConsumption: Double? = null,
    val previousTrip: Double? = null,
    val amountPaid: String = "",
    val litersAdded: String = "",
    val tripDistance: String = "",
    val odometer: String = "",
    val previousOdometer: Double = 0.0,
    val notes: String = "",
    val selectedDateMillis: Long = System.currentTimeMillis(),
    val location: com.agcoding.cartrackingapp.domain.model.Location? = null,
    val locationName: String = "",
    val isLoadingLocation: Boolean = false,
    val isLoadingLocationName: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val fieldErrors: Map<String, String> = emptyMap()
)

/**
 * Voice recognition state
 */
sealed class VoiceRefillState {
    object Idle : VoiceRefillState()
    /**
     * @property captured the fields recognised in [partialText] so far, so the UI
     *   can show which of cost/liters/distance are still missing.
     */
    data class Listening(
        val partialText: String,
        val captured: VoiceRefillData = VoiceRefillData()
    ) : VoiceRefillState()
    data class Processing(val transcript: String) : VoiceRefillState()
    data class Parsed(val data: VoiceRefillData, val lowConfidence: Boolean = false) : VoiceRefillState()
    /** @property transcript what was heard, if anything was. */
    data class Error(val transcript: String = "") : VoiceRefillState()
}

