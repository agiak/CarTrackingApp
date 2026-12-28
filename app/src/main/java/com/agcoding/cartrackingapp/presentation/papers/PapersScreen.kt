package com.agcoding.cartrackingapp.presentation.papers

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.CarPaper
import com.agcoding.cartrackingapp.domain.model.Deadline
import com.agcoding.cartrackingapp.domain.model.deadlines
import com.agcoding.cartrackingapp.domain.repository.CarRepository
import com.agcoding.cartrackingapp.domain.usecase.car.SetPaperDateUseCase
import com.agcoding.cartrackingapp.domain.usecase.transaction.GetAllTransactionsUseCase
import com.agcoding.cartrackingapp.presentation.components.Banner
import com.agcoding.cartrackingapp.presentation.components.BannerTone
import com.agcoding.cartrackingapp.presentation.components.ScreenHeader
import com.agcoding.cartrackingapp.presentation.components.SectionLabel
import com.agcoding.cartrackingapp.presentation.components.SkeletonBlock
import com.agcoding.cartrackingapp.presentation.transactions.model.TransactionWithData
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppDimens
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PapersUiState(
    val carName: String = "",
    val deadlines: List<Deadline> = emptyList(),
    val loading: Boolean = true,
)

@HiltViewModel
class PapersViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    carRepository: CarRepository,
    getAllTransactions: GetAllTransactionsUseCase,
    private val setPaperDate: SetPaperDateUseCase,
) : ViewModel() {
    private val carId: Long = savedStateHandle["carId"] ?: 0L

    val uiState = combine(carRepository.getCarById(carId), getAllTransactions()) { car, entries ->
        val expenses = entries.filterIsInstance<TransactionWithData.ExpenseTransaction>().map { it.expense }
        PapersUiState(car?.name.orEmpty(), car?.deadlines(expenses).orEmpty(), loading = false)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PapersUiState())

    fun renew(paper: CarPaper, date: Long?) {
        viewModelScope.launch { setPaperDate(carId, paper, date) }
    }
}

@Composable
fun PapersScreen(
    onNavigateBack: () -> Unit,
    onReminder: (Long) -> Unit,
    viewModel: PapersViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var muted by remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        muted = !NotificationManagerCompat.from(context).areNotificationsEnabled()
        onPauseOrDispose {}
    }
    var renewing by rememberSaveable { mutableStateOf<CarPaper?>(null) }

    PapersContent(
        state = state,
        muted = muted,
        onNavigateBack = onNavigateBack,
        onOpen = { deadline ->
            val paper = deadline.paper
            if (paper != null) renewing = paper else deadline.reminder?.let { onReminder(it.id) }
        },
        onTurnOn = {
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            )
        },
    )

    renewing?.let { paper ->
        RenewSheet(
            paper = paper,
            current = state.deadlines.firstOrNull { it.paper == paper }?.date,
            onDismiss = { renewing = null },
            onSave = { date ->
                viewModel.renew(paper, date)
                renewing = null
            },
        )
    }
}

@Composable
fun PapersContent(
    state: PapersUiState,
    muted: Boolean,
    onNavigateBack: () -> Unit,
    onOpen: (Deadline) -> Unit,
    onTurnOn: () -> Unit,
) {
    val margin = LocalAppDimens.current.spacing.screenHorizontal
    val (urgent, rest) = state.deadlines.partition { it.level.needsAttention }
    val inset = Modifier.padding(horizontal = margin)

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
        item {
            ScreenHeader(
                title = stringResource(R.string.papers_title),
                meta = state.carName.ifBlank { null },
                onBack = onNavigateBack,
            )
        }
        if (state.loading) {
            items(5) { SkeletonBlock(inset.padding(vertical = 6.dp).height(56.dp).fillParentMaxWidth()) }
            return@LazyColumn
        }
        if (muted) {
            item {
                Banner(
                    title = stringResource(R.string.papers_muted_title),
                    body = stringResource(R.string.papers_muted_body),
                    icon = AppIcons.BellSlash,
                    tone = BannerTone.WARNING,
                    actionLabel = stringResource(R.string.papers_muted_action),
                    onClick = onTurnOn,
                    modifier = inset.padding(bottom = 16.dp),
                )
            }
        }
        if (urgent.isNotEmpty()) {
            item { SectionLabel(stringResource(R.string.papers_attention), inset.padding(vertical = 8.dp)) }
            items(urgent) { DeadlineRow(it, { onOpen(it) }, horizontalPadding = margin) }
            item {
                Spacer(Modifier.height(12.dp))
                SectionLabel(stringResource(R.string.papers_rest), inset.padding(vertical = 8.dp))
            }
        }
        items(rest) { DeadlineRow(it, { onOpen(it) }, horizontalPadding = margin) }
        if (!muted) {
            item {
                Text(
                    stringResource(R.string.papers_footer),
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalAppColorScheme.current.contentSecondary,
                    modifier = inset.padding(top = 16.dp),
                )
            }
        }
    }
}
