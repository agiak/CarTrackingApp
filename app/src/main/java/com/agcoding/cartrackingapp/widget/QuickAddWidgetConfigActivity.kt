package com.agcoding.cartrackingapp.widget

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.Car
import com.agcoding.cartrackingapp.domain.repository.CarRepository
import com.agcoding.cartrackingapp.presentation.components.CarChoices
import com.agcoding.cartrackingapp.presentation.components.EmptyMessage
import com.agcoding.cartrackingapp.presentation.components.LicensePlateBadge
import com.agcoding.cartrackingapp.presentation.components.Page
import com.agcoding.cartrackingapp.presentation.components.PrimaryButton
import com.agcoding.cartrackingapp.presentation.components.SectionLabel
import com.agcoding.cartrackingapp.presentation.components.SkeletonBlock
import com.agcoding.cartrackingapp.presentation.components.SwitchRow
import com.agcoding.cartrackingapp.presentation.statistics.filter.carName
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppDimens
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import com.agcoding.cartrackingapp.util.formatMoney
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * What the widget is for, asked once when it is dropped on the home screen.
 *
 * The choice sits under a live preview, so the two switches below show their
 * effect as they are flipped rather than describing it.
 */
@AndroidEntryPoint
class QuickAddWidgetConfigActivity : AppCompatActivity() {

    private val viewModel: WidgetConfigViewModel by viewModels()
    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Cancelled unless the user actually finishes: a widget whose
        // configuration was abandoned must not be placed.
        setResult(RESULT_CANCELED)

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        setContent {
            QuickEntryTheme {
                WidgetConfigScreen(
                    viewModel = viewModel,
                    widgetId = appWidgetId,
                    onConfirm = { carId, showSpend, showVoice ->
                        save(carId, showSpend, showVoice)
                        finishConfiguration()
                    },
                    onCancel = { finish() }
                )
            }
        }

        viewModel.loadCars()
    }

    private fun save(carId: Long, showSpend: Boolean, showVoice: Boolean) {
        // commit() rather than apply(): the widget is redrawn as soon as this
        // activity returns, and it reads these very keys.
        applicationContext
            .getSharedPreferences(WIDGET_PREFS_NAME, Context.MODE_PRIVATE)
            .edit(commit = true) {
                putLong(carIdKey(appWidgetId), carId)
                putBoolean(showSpendKey(appWidgetId), showSpend)
                putBoolean(showVoiceKey(appWidgetId), showVoice)
            }
    }

    private fun finishConfiguration() {
        QuickAddWidgetReceiver.updateWidgets(applicationContext)

        setResult(
            RESULT_OK,
            Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        )
        finish()
    }

    companion object {
        const val WIDGET_PREFS_NAME = "quick_add_widget_prefs"

        private fun carIdKey(widgetId: Int) = "widget_${widgetId}_car_id"
        private fun showSpendKey(widgetId: Int) = "widget_${widgetId}_show_spend"
        private fun showVoiceKey(widgetId: Int) = "widget_${widgetId}_show_voice"

        private fun prefs(context: Context) = context.applicationContext
            .getSharedPreferences(WIDGET_PREFS_NAME, Context.MODE_PRIVATE)

        fun getWidgetCarId(context: Context, widgetId: Int): Long =
            prefs(context).getLong(carIdKey(widgetId), -1L)

        /**
         * Both default to on: a widget placed before these switches existed,
         * or restored from a backup, should look like the one in the preview
         * rather than like the stripped-down version.
         */
        fun showsSpend(context: Context, widgetId: Int): Boolean =
            prefs(context).getBoolean(showSpendKey(widgetId), true)

        fun showsVoice(context: Context, widgetId: Int): Boolean =
            prefs(context).getBoolean(showVoiceKey(widgetId), true)

        fun removeWidgetConfig(context: Context, widgetId: Int) {
            prefs(context).edit {
                remove(carIdKey(widgetId))
                remove(showSpendKey(widgetId))
                remove(showVoiceKey(widgetId))
            }
        }
    }
}

@Composable
private fun WidgetConfigScreen(
    viewModel: WidgetConfigViewModel,
    widgetId: Int,
    onConfirm: (carId: Long, showSpend: Boolean, showVoice: Boolean) -> Unit,
    onCancel: () -> Unit,
) {
    val cars by viewModel.cars.collectAsStateWithLifecycle()
    val preview by viewModel.preview.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Opened again for a widget that is already in place, it starts from what that one has.
    val configuredId = remember(widgetId) { QuickAddWidgetConfigActivity.getWidgetCarId(context, widgetId) }
    val placed = configuredId != -1L
    var pickedId by rememberSaveable { mutableLongStateOf(configuredId) }
    var showSpend by rememberSaveable { mutableStateOf(QuickAddWidgetConfigActivity.showsSpend(context, widgetId)) }
    var showVoice by rememberSaveable {
        mutableStateOf(
            WidgetPermissionChecker.hasMicrophonePermission(context) &&
                QuickAddWidgetConfigActivity.showsVoice(context, widgetId)
        )
    }
    var denied by rememberSaveable { mutableStateOf(false) }
    val askForMic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        showVoice = granted
        denied = !granted
    }

    // Always opens with something chosen, so the button is never dead on arrival.
    val selected = cars?.let { all ->
        all.firstOrNull { it.id == pickedId } ?: WidgetDataProvider.defaultCar(context, all)
    }
    LaunchedEffect(selected?.id) { selected?.let { viewModel.loadPreview(it.id) } }

    WidgetConfigContent(
        cars = cars,
        selected = selected,
        preview = preview,
        showSpend = showSpend,
        showVoice = showVoice,
        voiceNote = stringResource(
            when {
                denied -> R.string.widget_config_voice_denied
                showVoice -> R.string.widget_config_voice_ready
                else -> R.string.widget_config_voice_description
            }
        ),
        onCar = { pickedId = it.id },
        onSpend = { showSpend = it },
        onVoice = { on ->
            if (on && !WidgetPermissionChecker.hasMicrophonePermission(context)) {
                askForMic.launch(Manifest.permission.RECORD_AUDIO)
            } else {
                showVoice = on
            }
        },
        onConfirm = { selected?.let { onConfirm(it.id, showSpend, showVoice) } },
        onCancel = onCancel,
        placed = placed,
    )
}

@Composable
internal fun WidgetConfigContent(
    cars: List<Car>?,
    selected: Car?,
    preview: WidgetData?,
    showSpend: Boolean,
    showVoice: Boolean,
    voiceNote: String,
    onCar: (Car) -> Unit,
    onSpend: (Boolean) -> Unit,
    onVoice: (Boolean) -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    placed: Boolean = false,
) {
    val scheme = LocalAppColorScheme.current
    // The launcher starts this screen, so it gets no insets from anywhere else.
    Column(Modifier.fillMaxSize().background(scheme.backgroundPrimary).safeDrawingPadding()) {
        Page(
            title = stringResource(R.string.widget_config_title),
            onBack = onCancel,
            modifier = Modifier.weight(1f),
        ) {
            if (cars == null) {
                item { SkeletonBlock(Modifier.fillMaxWidth().height(180.dp)) }
            } else if (cars.isEmpty()) {
                item {
                    EmptyMessage(
                        icon = AppIcons.CarProfile,
                        title = stringResource(R.string.widget_no_car),
                        body = stringResource(R.string.widget_add_car_first),
                    )
                }
            } else {
                item { WidgetPreview(preview, showSpend, showVoice) }
                item { SectionLabel(stringResource(R.string.widget_config_car), Modifier.padding(top = 16.dp)) }
                item { CarChoices(cars, selected, onCar) }
                item { SectionLabel(stringResource(R.string.widget_config_shown), Modifier.padding(top = 16.dp)) }
                item {
                    SwitchRow(
                        AppIcons.Receipt,
                        stringResource(R.string.widget_config_spend),
                        stringResource(R.string.widget_config_spend_description),
                        showSpend,
                        onSpend,
                    )
                }
                item {
                    SwitchRow(
                        AppIcons.Microphone,
                        stringResource(R.string.widget_config_voice),
                        voiceNote,
                        showVoice,
                        onVoice,
                    )
                }
            }
        }
        if (selected != null) {
            PrimaryButton(
                label = stringResource(if (placed) R.string.entry_save else R.string.widget_config_add),
                onClick = onConfirm,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
            )
        }
    }
}

/** The widget as it will look: the same values, in the same colours. */
@Composable
private fun WidgetPreview(data: WidgetData?, showSpend: Boolean, showVoice: Boolean) {
    val scheme = LocalAppColorScheme.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(LocalAppDimens.current.radius.hero))
            .background(scheme.stage)
            .padding(horizontal = 12.dp, vertical = 24.dp),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(scheme.backgroundCard)
                .padding(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    data?.carName.orEmpty(),
                    style = MaterialTheme.typography.titleSmall,
                    color = scheme.contentPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (!data?.licensePlate.isNullOrBlank()) LicensePlateBadge(data?.licensePlate.orEmpty())
            }
            Spacer(Modifier.height(12.dp))
            Row {
                if (showSpend) {
                    PreviewFigure(data?.monthLabel.orEmpty(), (data?.monthlyTotal ?: 0.0).formatMoney())
                }
                PreviewFigure(stringResource(R.string.widget_last_refill), data?.lastRefill ?: "—")
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PreviewButton(
                    AppIcons.GasPump,
                    stringResource(if (showVoice) R.string.group_fuel else R.string.widget_add_fuel),
                    true,
                    Modifier.weight(1f),
                )
                PreviewButton(AppIcons.Receipt, stringResource(R.string.widget_add_expense), false, Modifier.weight(1f))
                if (showVoice) PreviewButton(AppIcons.Microphone, null, false, Modifier.width(40.dp))
            }
        }
    }
}

@Composable
private fun RowScope.PreviewFigure(label: String, value: String) {
    val scheme = LocalAppColorScheme.current
    Column(Modifier.weight(1f)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = scheme.contentSecondary)
        Text(value, style = MaterialTheme.typography.titleSmall, color = scheme.contentPrimary)
    }
}

@Composable
private fun PreviewButton(icon: ImageVector, label: String?, primary: Boolean, modifier: Modifier) {
    val scheme = LocalAppColorScheme.current
    val ink = if (primary) scheme.actionContent else scheme.contentPrimary
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .height(40.dp)
            .clip(CircleShape)
            .background(if (primary) scheme.actionPrimary else scheme.backgroundSecondary),
    ) {
        Icon(icon, null, tint = ink, modifier = Modifier.size(20.dp))
        if (label != null) {
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = ink, maxLines = 1)
        }
    }
}

@HiltViewModel
class WidgetConfigViewModel @Inject constructor(
    private val carRepository: CarRepository,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _cars = MutableStateFlow<List<Car>?>(null)
    val cars: StateFlow<List<Car>?> = _cars.asStateFlow()

    /** Exactly what the widget will show for the car currently highlighted. */
    private val _preview = MutableStateFlow<WidgetData?>(null)
    val preview: StateFlow<WidgetData?> = _preview.asStateFlow()

    fun loadCars() {
        viewModelScope.launch {
            try {
                carRepository.getAllCars().collect { _cars.value = it }
            } catch (e: Exception) {
                Timber.e(e, "Error loading cars for the widget configuration")
                _cars.value = emptyList()
            }
        }
    }

    fun loadPreview(carId: Long) {
        viewModelScope.launch {
            _preview.value = WidgetDataProvider.getWidgetDataForCar(context, carId)
        }
    }
}
