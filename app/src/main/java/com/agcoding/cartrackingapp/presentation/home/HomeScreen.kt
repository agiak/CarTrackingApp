package com.agcoding.cartrackingapp.presentation.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.CarPaper
import com.agcoding.cartrackingapp.domain.model.ExpiryLevel
import com.agcoding.cartrackingapp.domain.model.deadlines
import com.agcoding.cartrackingapp.presentation.carlist.components.PermissionsBanner
import com.agcoding.cartrackingapp.presentation.components.Banner
import com.agcoding.cartrackingapp.presentation.components.EmptyMessage
import com.agcoding.cartrackingapp.presentation.components.GroupedListContainer
import com.agcoding.cartrackingapp.presentation.components.GroupedRow
import com.agcoding.cartrackingapp.presentation.components.Kpi
import com.agcoding.cartrackingapp.presentation.components.KpiGrid
import com.agcoding.cartrackingapp.presentation.components.SkeletonBlock
import com.agcoding.cartrackingapp.presentation.components.TransactionRow
import com.agcoding.cartrackingapp.presentation.components.consumption
import com.agcoding.cartrackingapp.presentation.components.stage.StageAmount
import com.agcoding.cartrackingapp.presentation.components.stage.StageBar
import com.agcoding.cartrackingapp.presentation.components.stage.StageBars
import com.agcoding.cartrackingapp.presentation.components.stage.StageChip
import com.agcoding.cartrackingapp.presentation.components.stage.StageNotice
import com.agcoding.cartrackingapp.presentation.components.stage.StagePill
import com.agcoding.cartrackingapp.presentation.components.stage.StageScreen
import com.agcoding.cartrackingapp.presentation.components.stage.StageSync
import com.agcoding.cartrackingapp.presentation.components.stage.StageTopBar
import com.agcoding.cartrackingapp.presentation.components.stage.WriteButtons
import com.agcoding.cartrackingapp.presentation.components.stage.rememberStageSync
import com.agcoding.cartrackingapp.presentation.entry.EntryKind
import com.agcoding.cartrackingapp.presentation.papers.DeadlineRow
import com.agcoding.cartrackingapp.presentation.papers.RenewSheet
import com.agcoding.cartrackingapp.presentation.papers.icon
import com.agcoding.cartrackingapp.presentation.papers.nameRes
import com.agcoding.cartrackingapp.presentation.papers.sentence
import com.agcoding.cartrackingapp.presentation.statistics.latest
import com.agcoding.cartrackingapp.presentation.statistics.trend.label
import com.agcoding.cartrackingapp.presentation.transactions.model.TransactionWithData
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import com.agcoding.cartrackingapp.util.accusative
import com.agcoding.cartrackingapp.util.appLocale
import com.agcoding.cartrackingapp.util.formatNumber
import com.agcoding.cartrackingapp.util.genitive
import com.agcoding.cartrackingapp.util.nominative
import com.agcoding.cartrackingapp.util.short
import java.time.YearMonth
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/** Where the home screen can send you. */
data class HomeActions(
    val onSettings: () -> Unit = {},
    val onAccount: () -> Unit = {},
    val onSignIn: () -> Unit = {},
    val onPermissions: () -> Unit = {},
    val onCarDetails: (Long) -> Unit = {},
    val onNewCar: () -> Unit = {},
    val onPapers: (Long) -> Unit = {},
    val onReminder: (Long) -> Unit = {},
    val onEntry: (TransactionWithData) -> Unit = {},
    val onAllEntries: (Long) -> Unit = {},
    val onConsumption: (Long) -> Unit = {},
    val onCost: (Long) -> Unit = {},
    val onMonth: (YearMonth, Long) -> Unit = { _, _ -> },
    val onWrite: (EntryKind) -> Unit = {},
)

@Composable
fun HomeScreen(
    actions: HomeActions,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val permissionBanner by viewModel.showPermissionBanner.collectAsStateWithLifecycle()
    val sync = rememberStageSync(actions.onAccount)

    LifecycleResumeEffect(Unit) {
        // Permissions change in the system settings, behind our back.
        viewModel.refreshPermissions()
        onPauseOrDispose {}
    }

    var pickingCar by rememberSaveable { mutableStateOf(false) }
    var showingDue by rememberSaveable { mutableStateOf(false) }
    var renewing by rememberSaveable { mutableStateOf<CarPaper?>(null) }

    HomeContent(
        state = state,
        sync = sync,
        showPermissionBanner = permissionBanner,
        actions = actions,
        onPickCar = { pickingCar = true },
        onDue = { showingDue = true },
        onClearDue = viewModel::clearNotice,
        onAddCar = actions.onNewCar,
        onRenew = { renewing = it },
        onDismissPermissions = viewModel::dismissPermissionBanner,
        onSkipCar = viewModel::skipFirstCar,
        onRetry = viewModel::retry,
    )

    val ready = state as? HomeUiState.Ready
    if (pickingCar && ready != null) {
        CarSheet(
            cars = ready.cars,
            current = ready.car,
            onPick = {
                viewModel.selectCar(it.id)
                pickingCar = false
            },
            onAdd = {
                pickingCar = false
                actions.onNewCar()
            },
            onDetails = {
                pickingCar = false
                actions.onCarDetails(it.id)
            },
            onDismiss = { pickingCar = false },
        )
    }

    if (showingDue && ready != null) {
        DueSheet(
            car = ready.car.name,
            due = ready.notice,
            onOpen = {
                showingDue = false
                it.open({ paper -> renewing = paper }, actions.onReminder)
            },
            onAll = {
                showingDue = false
                actions.onPapers(ready.car.id)
            },
            onDismiss = { showingDue = false },
        )
    }

    renewing?.let { paper ->
        if (ready != null) {
            val name = stringResource(paper.nameRes)
            RenewSheet(
                paper = paper,
                current = ready.deadlines.firstOrNull { it.paper == paper }?.date,
                onDismiss = { renewing = null },
                onSave = { date -> viewModel.renew(ready.car, paper, date) { renewing = null } },
            )
        }
    }

}

@Composable
fun HomeContent(
    state: HomeUiState,
    actions: HomeActions = HomeActions(),
    sync: StageSync? = null,
    showPermissionBanner: Boolean = false,
    onPickCar: () -> Unit = {},
    onDue: () -> Unit = {},
    onClearDue: () -> Unit = {},
    onAddCar: () -> Unit = {},
    onRenew: (CarPaper) -> Unit = {},
    onDismissPermissions: () -> Unit = {},
    onRetry: () -> Unit = {},
    onSkipCar: () -> Unit = {},
) {
    when (state) {
        HomeUiState.NoCars -> FirstRun(onAddCar, actions.onSignIn.takeIf { sync == null }, onSkipCar)
        HomeUiState.LookingAround -> StageScreen(
            topBar = { StageTopBar(actions.onSettings, sync) {} },
        ) {
            item {
                EmptyMessage(
                    icon = AppIcons.CarProfile,
                    title = stringResource(R.string.home_no_car_title),
                    body = stringResource(R.string.home_empty_body),
                    actionLabel = stringResource(R.string.cars_sheet_add),
                    onAction = onAddCar,
                )
            }
        }
        HomeUiState.Loading -> StageScreen(
            topBar = { StageTopBar(actions.onSettings, sync) {} },
            hero = { HeroSkeleton() },
        ) { margin ->
            item { ListSkeleton(Modifier.padding(horizontal = margin)) }
        }
        HomeUiState.Error -> StageScreen(
            topBar = { StageTopBar(actions.onSettings, sync) {} },
        ) {
            item {
                EmptyMessage(
                    icon = AppIcons.WarningCircle,
                    title = stringResource(R.string.home_error_title),
                    body = stringResource(R.string.home_error_body),
                    actionLabel = stringResource(R.string.home_retry),
                    onAction = onRetry,
                )
            }
        }
        is HomeUiState.Ready -> StageScreen(
            topBar = {
                Column {
                    val due = state.notice
                    due.firstOrNull()?.let {
                        StageNotice(it.sentence(), it.icon, onDue, onClearDue, more = due.size - 1)
                    }
                    StageTopBar(actions.onSettings, sync, action = { WriteButtons(actions.onWrite) }) {
                        StagePill(state.car.name, onPickCar, large = true)
                    }
                }
            },
            hero = { MonthHero(state) { actions.onMonth(it, state.car.id) } },
        ) { margin ->
            readyItems(
                state, margin, showPermissionBanner, actions, onAddCar, onRenew, onDismissPermissions,
            )
        }
    }
}

/** The month's cost. Another column brings its own month up here. */
@Composable
private fun MonthHero(state: HomeUiState.Ready, onMonth: (YearMonth) -> Unit) {
    val locale = appLocale()
    val scheme = LocalAppColorScheme.current
    // Back to this month with another car, and when the month turns.
    var selected by rememberSaveable(state.car.id, state.months.last().month.toString()) {
        mutableIntStateOf(state.months.lastIndex)
    }
    val now = state.months[selected]
    val before = state.months.getOrNull(selected - 1)
    val change = before?.takeIf { it.cost > 0 }?.let { ((now.cost - it.cost) / it.cost * 100).roundToInt() }
    val chip = when {
        now.entries == 0 && selected == state.months.lastIndex -> stringResource(R.string.home_no_entries)
        change == null || before == null -> pluralStringResource(R.plurals.entries_count, now.entries, now.entries)
        // "+4.660%" is noise. Past double, the amount itself says more.
        abs(change) >= 100 -> stringResource(
            R.string.home_previous_month, before.month.nominative(locale), before.cost.formatNumber(0),
        )
        else -> stringResource(
            R.string.home_change,
            (if (change > 0) "+" else if (change < 0) "−" else "") + abs(change) + "%",
            before.month.accusative(locale),
        )
    }
    Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 16.dp)) {
        StageAmount(
            label = stringResource(R.string.home_month_cost, now.month.genitive(locale)),
            amount = now.cost,
            large = true,
        )
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 48.dp)) {
            StageChip(chip)
            Spacer(Modifier.weight(1f))
            if (now.entries > 0) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(role = Role.Button) { onMonth(now.month) }
                        .heightIn(min = 48.dp)
                        .padding(start = 12.dp, end = 4.dp),
                ) {
                    Text(
                        stringResource(R.string.home_month_details),
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.onStage,
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(AppIcons.CaretRight, null, tint = scheme.onStage, modifier = Modifier.size(16.dp))
                }
            }
        }
        // Bars need something to be compared with.
        if (state.months.count { it.cost > 0 } > 1) {
            Spacer(Modifier.height(8.dp))
            StageBars(
                bars = state.months.map {
                    StageBar(
                        label = it.month.short(locale),
                        value = it.cost,
                        description = stringResource(
                            R.string.home_bar_cd,
                            it.month.nominative(locale),
                            stringResource(R.string.currency_eur_format, it.cost.formatNumber(0)),
                        ),
                    )
                },
                selected = selected,
                onSelect = { selected = it },
            )
        }
    }
}

private fun LazyListScope.readyItems(
    state: HomeUiState.Ready,
    margin: Dp,
    showPermissionBanner: Boolean,
    actions: HomeActions,
    onAddCar: () -> Unit,
    onRenew: (CarPaper) -> Unit,
    onDismissPermissions: () -> Unit,
) {
    val inset = Modifier.padding(horizontal = margin).padding(bottom = 12.dp)

    if (showPermissionBanner) {
        item(key = "permissions") {
            PermissionsBanner(
                onClick = actions.onPermissions,
                onDismiss = onDismissPermissions,
                modifier = inset,
            )
        }
    }

    if (!state.hasAnyDate) {
        item(key = "no-dates") {
            Banner(
                title = stringResource(R.string.papers_when_title),
                body = stringResource(R.string.papers_when_body),
                icon = AppIcons.CalendarBlank,
                onClick = { actions.onPapers(state.car.id) },
                modifier = inset,
            )
        }
    }

    if (state.consumption != null && state.fuelPerKm != null) {
        item(key = "figures") {
            KpiGrid(
                listOf(
                    Kpi(
                        label = stringResource(
                            if (state.refillCount == 1) R.string.home_consumption_one else R.string.home_consumption
                        ),
                        value = state.consumption.formatNumber(1),
                        unit = "L/100",
                        icon = AppIcons.Drop,
                        onClick = { actions.onConsumption(state.car.id) },
                    ),
                    Kpi(
                        label = stringResource(R.string.home_fuel_per_km),
                        value = state.fuelPerKm.formatNumber(2),
                        unit = "€/km",
                        icon = AppIcons.RoadHorizon,
                        onClick = { actions.onCost(state.car.id) },
                    ),
                ),
                modifier = inset,
            )
        }
    }

    // What the notice over the car's name says is not said twice. Cleared, it is here.
    val later = state.deadlines.filter { it.level != ExpiryLevel.NONE && it !in state.notice }
    if (later.isNotEmpty()) {
        item(key = "deadlines") {
            GroupedListContainer(inset) {
                CardHeader(
                    stringResource(R.string.papers_title),
                    stringResource(R.string.papers_all),
                    Modifier.padding(start = 20.dp, end = 8.dp, top = 8.dp),
                ) { actions.onPapers(state.car.id) }
                later.take(3).forEach { DeadlineRow(it, { it.open(onRenew, actions.onReminder) }) }
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    if (state.latest.isEmpty()) {
        item(key = "first-entry") {
            EmptyMessage(
                icon = AppIcons.GasPump,
                title = stringResource(R.string.home_first_title),
                body = stringResource(R.string.home_first_body),
            )
        }
    } else {
        item(key = "latest-header") {
            CardHeader(
                stringResource(R.string.home_latest),
                stringResource(R.string.home_latest_all),
                Modifier.padding(start = margin, end = (margin - 12.dp).coerceAtLeast(0.dp), top = 4.dp),
            ) { actions.onAllEntries(state.car.id) }
        }
        items(state.latest, key = { "${it.transaction.type}-${it.transaction.id}" }) { entry ->
            TransactionRow(
                entry,
                horizontalPadding = 0.dp,
                modifier = Modifier
                    .clickable { actions.onEntry(entry) }
                    .padding(horizontal = margin),
            )
        }
    }

    item(key = "car") {
        GroupedListContainer(Modifier.padding(horizontal = margin).padding(top = 12.dp)) {
            GroupedRow(
                title = state.car.name,
                subtitle = stringResource(R.string.home_car_details),
                icon = AppIcons.CarProfile,
                onClick = { actions.onCarDetails(state.car.id) },
            )
            GroupedRow(
                title = stringResource(R.string.cars_sheet_add),
                icon = AppIcons.Plus,
                onClick = onAddCar,
            )
        }
    }
}

/** A card's title with the way to the rest of what it shows. */
@Composable
fun CardHeader(title: String, action: String, modifier: Modifier = Modifier, onAction: () -> Unit) {
    val scheme = LocalAppColorScheme.current
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth()) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = scheme.contentPrimary,
            modifier = Modifier.weight(1f),
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onAction)
                .heightIn(min = 48.dp)
                .padding(horizontal = 12.dp),
        ) {
            Text(action, style = MaterialTheme.typography.labelLarge, color = scheme.actionPrimary)
        }
    }
}

/** No car yet: the one screen with the deer, and one thing to do. */
@Composable
private fun FirstRun(onAdd: () -> Unit, onSignIn: (() -> Unit)?, onSkip: () -> Unit) {
    val scheme = LocalAppColorScheme.current
    Box(Modifier.fillMaxSize().background(scheme.stage).systemBarsPadding(), contentAlignment = Alignment.Center) {
        Column(
            verticalArrangement = Arrangement.Bottom,
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
        ) {
            Image(
                painterResource(R.drawable.ic_cariboo_glyph),
                contentDescription = null,
                colorFilter = ColorFilter.tint(scheme.onStage),
                modifier = Modifier.width(200.dp),
            )
            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(R.string.home_empty_title),
                style = MaterialTheme.typography.headlineMedium,
                color = scheme.onStage,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.home_empty_body),
                style = MaterialTheme.typography.bodyLarge,
                color = scheme.stageMuted,
            )
            Spacer(Modifier.height(12.dp))
            listOf(R.string.home_empty_point_offline, R.string.home_empty_point_reminders).forEach {
                Row(Modifier.padding(vertical = 4.dp)) {
                    Icon(AppIcons.Check, null, tint = scheme.onStage, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(it), style = MaterialTheme.typography.bodyMedium, color = scheme.onStage)
                }
            }
            Spacer(Modifier.height(24.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(scheme.selected)
                    .clickable(onClick = onAdd)
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 24.dp),
            ) {
                Icon(AppIcons.Plus, null, tint = scheme.onSelected, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    stringResource(R.string.cars_sheet_add),
                    style = MaterialTheme.typography.titleSmall,
                    color = scheme.onSelected,
                )
            }
            Spacer(Modifier.height(4.dp))
            if (onSignIn != null) FirstRunLink(stringResource(R.string.home_empty_account), onSignIn)
            FirstRunLink(stringResource(R.string.skip), onSkip)
        }
    }
}

@Composable
private fun FirstRunLink(label: String, onClick: () -> Unit) {
    Text(
        label,
        style = MaterialTheme.typography.labelLarge,
        color = LocalAppColorScheme.current.onStage,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 16.dp),
    )
}

@Composable
fun HeroSkeleton() {
    val color = LocalAppColorScheme.current.stageChip
    Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 16.dp)) {
        SkeletonBlock(Modifier.size(120.dp, 16.dp), color)
        Spacer(Modifier.height(12.dp))
        SkeletonBlock(Modifier.size(200.dp, 56.dp), color)
        Spacer(Modifier.height(12.dp))
        SkeletonBlock(Modifier.fillMaxWidth().height(92.dp), color)
    }
}

@Composable
fun ListSkeleton(modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(2) { SkeletonBlock(Modifier.weight(1f).height(96.dp)) }
        }
        repeat(4) { SkeletonBlock(Modifier.fillMaxWidth().height(60.dp)) }
    }
}
