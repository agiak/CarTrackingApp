package com.agcoding.cartrackingapp.widget

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.presentation.components.CarField
import com.agcoding.cartrackingapp.presentation.components.EmptyMessage
import com.agcoding.cartrackingapp.presentation.components.icon
import com.agcoding.cartrackingapp.presentation.components.title
import com.agcoding.cartrackingapp.presentation.entry.EntryKind
import com.agcoding.cartrackingapp.presentation.entry.EntryScreen
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppDimens
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import dagger.hilt.android.AndroidEntryPoint

/**
 * Quick entry: the app's own refill or expense form, opened over the home
 * screen by a widget. The only thing it adds is a field for the car, since a
 * 1×1 button does not know which one is meant.
 */
@AndroidEntryPoint
class QuickEntryActivity : AppCompatActivity() {

    private val viewModel: QuickEntryViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val action = intent.getStringExtra(EXTRA_ACTION) ?: ACTION_ADD_REFILL
        if (savedInstanceState == null) viewModel.pick(intent.getLongExtra(EXTRA_CAR_ID, -1L))

        setContent {
            QuickEntryTheme {
                val cars by viewModel.cars.collectAsStateWithLifecycle()
                val car by viewModel.car.collectAsStateWithLifecycle()
                OverHomeScreen {
                    val chosen = car
                    when {
                        cars == null -> Unit
                        chosen == null -> NoCar(::openApp)
                        else -> EntryScreen(
                            carId = chosen.id,
                            initialKind = if (action == ACTION_ADD_EXPENSE) EntryKind.EXPENSE else EntryKind.REFILL,
                            canSwitch = false,
                            onClose = ::finish,
                            listenAtOnce = action == ACTION_VOICE && savedInstanceState == null,
                            carField = {
                                CarField(cars.orEmpty(), chosen, onSelect = { viewModel.pick(it.id) })
                            },
                        )
                    }
                }
            }
        }
    }

    private fun openApp() {
        packageManager.getLaunchIntentForPackage(packageName)?.let(::startActivity)
        finish()
    }

    companion object {
        private const val EXTRA_ACTION = "action"
        private const val EXTRA_CAR_ID = "car_id"
        private const val ACTION_ADD_REFILL = "add_refill"
        private const val ACTION_ADD_EXPENSE = "add_expense"
        private const val ACTION_VOICE = "voice_refill"

        fun createRefillIntent(context: Context, carId: Long = -1L): Intent =
            entryIntent(context, ACTION_ADD_REFILL, carId)

        fun createExpenseIntent(context: Context, carId: Long = -1L): Intent =
            entryIntent(context, ACTION_ADD_EXPENSE, carId)

        fun createVoiceIntent(context: Context, carId: Long = -1L): Intent =
            entryIntent(context, ACTION_VOICE, carId)

        private fun entryIntent(context: Context, action: String, carId: Long): Intent =
            Intent(context, QuickEntryActivity::class.java).apply {
                putExtra(EXTRA_ACTION, action)
                if (carId != -1L) putExtra(EXTRA_CAR_ID, carId)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
    }
}

/** A sheet's shape, with the home screen showing above it. */
@Composable
private fun OverHomeScreen(content: @Composable () -> Unit) {
    val radius = LocalAppDimens.current.radius.hero
    Box(
        Modifier
            .fillMaxSize()
            .background(LocalAppColorScheme.current.backgroundOverlay)
            .statusBarsPadding()
            .padding(top = 48.dp)
            .clip(RoundedCornerShape(topStart = radius, topEnd = radius))
            .background(LocalAppColorScheme.current.backgroundPrimary)
            .navigationBarsPadding(),
    ) { content() }
}

@Composable
private fun NoCar(onOpen: () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        EmptyMessage(
            icon = AppIcons.CarProfile,
            title = stringResource(R.string.widget_no_car),
            body = stringResource(R.string.widget_add_car_first),
            actionLabel = stringResource(R.string.quick_open_app),
            onAction = onOpen,
        )
    }
}
