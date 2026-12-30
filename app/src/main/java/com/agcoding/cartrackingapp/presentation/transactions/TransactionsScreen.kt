package com.agcoding.cartrackingapp.presentation.transactions

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.get
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.CostGroup
import com.agcoding.cartrackingapp.presentation.components.AppFilterChip
import com.agcoding.cartrackingapp.presentation.components.EmptyMessage
import com.agcoding.cartrackingapp.presentation.components.FilterChipRow
import com.agcoding.cartrackingapp.presentation.components.HeaderIconButton
import com.agcoding.cartrackingapp.presentation.components.TransactionRow
import com.agcoding.cartrackingapp.presentation.components.group
import com.agcoding.cartrackingapp.presentation.components.icon
import com.agcoding.cartrackingapp.presentation.components.labelRes
import com.agcoding.cartrackingapp.presentation.components.stage.StageAmount
import com.agcoding.cartrackingapp.presentation.components.stage.StageBackBar
import com.agcoding.cartrackingapp.presentation.components.stage.StageScreen
import com.agcoding.cartrackingapp.presentation.components.stage.StageSync
import com.agcoding.cartrackingapp.presentation.components.stage.StageTitle
import com.agcoding.cartrackingapp.presentation.components.stage.StageTopBar
import com.agcoding.cartrackingapp.presentation.components.stage.rememberStageSync
import com.agcoding.cartrackingapp.presentation.entry.EntryKind
import com.agcoding.cartrackingapp.presentation.home.HeroSkeleton
import com.agcoding.cartrackingapp.presentation.home.ListSkeleton
import com.agcoding.cartrackingapp.presentation.navigation.StatusBarIcons
import com.agcoding.cartrackingapp.presentation.statistics.byMonth
import com.agcoding.cartrackingapp.presentation.statistics.filter.FilterActions
import com.agcoding.cartrackingapp.presentation.statistics.filter.FilterSheetHost
import com.agcoding.cartrackingapp.presentation.statistics.filter.FilterSheets
import com.agcoding.cartrackingapp.presentation.statistics.filter.NothingInFilter
import com.agcoding.cartrackingapp.presentation.statistics.filter.StageFilter
import com.agcoding.cartrackingapp.presentation.statistics.filter.StatsScopeViewModel
import com.agcoding.cartrackingapp.presentation.statistics.filter.StatsState
import com.agcoding.cartrackingapp.presentation.statistics.filter.carName
import com.agcoding.cartrackingapp.presentation.statistics.filter.filterActions
import com.agcoding.cartrackingapp.presentation.statistics.filter.rememberFilterSheets
import com.agcoding.cartrackingapp.presentation.transactions.model.TransactionWithData
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import com.agcoding.cartrackingapp.util.appLocale
import com.agcoding.cartrackingapp.util.formatNumber
import com.agcoding.cartrackingapp.util.nominative
import java.time.LocalDate

enum class SortOption(val labelRes: Int) {
    DATE_NEWEST(R.string.sort_newest),
    DATE_OLDEST(R.string.sort_oldest),
    COST_HIGHEST(R.string.sort_most),
    COST_LOWEST(R.string.sort_least);

    /** The order it opens in, which needs no saying. */
    val usual: Boolean get() = this == DATE_NEWEST

    val byDate: Boolean get() = this == DATE_NEWEST || this == DATE_OLDEST
}

fun List<TransactionWithData>.sorted(by: SortOption): List<TransactionWithData> = when (by) {
    SortOption.DATE_NEWEST -> sortedByDescending { it.transaction.timestamp }
    SortOption.DATE_OLDEST -> sortedBy { it.transaction.timestamp }
    SortOption.COST_HIGHEST -> sortedByDescending { it.transaction.amount }
    SortOption.COST_LOWEST -> sortedBy { it.transaction.amount }
}

/** Everything written down, month by month. */
@Composable
fun TransactionsScreen(
    onEntry: (TransactionWithData) -> Unit,
    onWrite: (EntryKind) -> Unit,
    onSettings: () -> Unit = {},
    onAccount: () -> Unit = {},
    /** Set when it was opened for one car and not as a tab. */
    onBack: (() -> Unit)? = null,
    initialGroup: CostGroup? = null,
    viewModel: StatsScopeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var group by rememberSaveable { mutableStateOf(initialGroup) }
    var sort by rememberSaveable { mutableStateOf(SortOption.DATE_NEWEST) }
    var sorting by rememberSaveable { mutableStateOf(false) }

    TransactionsContent(
        state = state,
        group = group,
        sort = sort,
        filters = remember(viewModel) { viewModel.filterActions() },
        sync = rememberStageSync(onAccount),
        onGroup = { group = it },
        onSort = { sorting = true },
        onUsualSort = { sort = SortOption.DATE_NEWEST },
        onEntry = onEntry,
        onWrite = onWrite,
        onSettings = onSettings,
        onBack = onBack,
        onRetry = viewModel::retry,
    )

    if (sorting) {
        SortBottomSheet(
            currentSort = sort,
            onSortSelected = { sort = it },
            onDismiss = { sorting = false },
        )
    }
}

@Composable
fun TransactionsContent(
    state: StatsState,
    group: CostGroup?,
    sort: SortOption,
    filters: FilterActions = FilterActions(),
    sheets: FilterSheets = rememberFilterSheets(),
    sync: StageSync? = null,
    onGroup: (CostGroup?) -> Unit = {},
    onSort: () -> Unit = {},
    onUsualSort: () -> Unit = {},
    onEntry: (TransactionWithData) -> Unit = {},
    onWrite: (EntryKind) -> Unit = {},
    onSettings: () -> Unit = {},
    onBack: (() -> Unit)? = null,
    onRetry: () -> Unit = {},
) {
    if (onBack != null) StatusBarIcons(over = LocalAppColorScheme.current.stage)
    val topBar = @Composable {
        if (onBack != null) StageBackBar(state.carName() ?: stringResource(R.string.entries_title), onBack)
        else StageTopBar(onSettings, sync) { StageTitle(stringResource(R.string.entries_title)) }
    }
    val scope = when (state) {
        StatsState.Loading -> return StageScreen(topBar = topBar, hero = { HeroSkeleton() }) { margin ->
            item { ListSkeleton(Modifier.padding(horizontal = margin)) }
        }
        StatsState.Error -> return StageScreen(topBar = topBar) {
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
        is StatsState.Ready -> state.scope
    }

    val shown = remember(scope, group, sort) {
        scope.entries.filter { group == null || it.group == group }.sorted(sort)
    }
    val showCar = scope.countedCars.size > 1
    val locale = appLocale()

    StageScreen(
        topBar = topBar,
        hero = {
            // Summed from the list below it, so the two can never disagree.
            StageAmount(
                label = stringResource(R.string.stats_cost),
                amount = shown.sumOf { it.transaction.amount },
                chip = pluralStringResource(R.plurals.entries_count, shown.size, shown.size),
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            )
        },
        filters = { if (scope.everything.isNotEmpty()) StageFilter(scope, filters, sheets, oneCar = onBack != null && state.carName() != null) },
    ) { margin ->
        if (scope.everything.isEmpty()) {
            item {
                EmptyMessage(
                    icon = AppIcons.Receipt,
                    title = stringResource(R.string.entries_none),
                    body = stringResource(R.string.entries_none_body),
                    actionLabel = stringResource(R.string.entries_none_action).takeIf { scope.cars.isNotEmpty() },
                    onAction = { onWrite(EntryKind.REFILL) },
                )
            }
            return@StageScreen
        }
        if (scope.entries.isEmpty()) {
            item { NothingInFilter(scope, filters.onReset) }
            return@StageScreen
        }

        item(key = "groups") { GroupChips(group, sort, onGroup, onSort) }
        if (!sort.usual) item(key = "sort") { SortLine(sort, margin, onSort, onUsualSort) }

        if (shown.isEmpty() && group != null) {
            item {
                EmptyMessage(
                    icon = AppIcons.Funnel,
                    title = stringResource(R.string.entries_none_group, stringResource(group.labelRes)),
                    body = pluralStringResource(
                        R.plurals.entries_none_group_body, scope.entries.size, scope.entries.size,
                    ),
                    actionLabel = stringResource(R.string.entries_show_all),
                    onAction = { onGroup(null) },
                )
            }
        } else if (sort.byDate) {
            val months = shown.byMonth().let { if (sort == SortOption.DATE_OLDEST) it.reversed() else it }
            months.forEach { (month, entries) ->
                item(key = "month-$month", contentType = "month") {
                    MonthHeader(
                        // The year only once it is not the obvious one.
                        label = month.nominative(locale) +
                            if (month.year != LocalDate.now().year) " ${month.year}" else "",
                        total = entries.sumOf { it.transaction.amount },
                        margin = margin,
                    )
                }
                rows(entries, showCar, margin, onEntry)
            }
        } else {
            rows(shown, showCar, margin, onEntry)
        }
    }

    FilterSheetHost(scope, filters, sheets)
}

@Composable
private fun GroupChips(
    selected: CostGroup?,
    sort: SortOption,
    onSelect: (CostGroup?) -> Unit,
    onSort: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 8.dp)) {
        FilterChipRow(Modifier.weight(1f)) {
            AppFilterChip(stringResource(R.string.group_all), selected == null, { onSelect(null) })
            // Papers are too few to look for here. The statistics can still open
            // on them, and then the chip says what is being shown.
            CostGroup.entries.filter { it != CostGroup.PAPERS || it == selected }.forEach { group ->
                AppFilterChip(stringResource(group.labelRes), selected == group, { onSelect(group) })
            }
        }
        HeaderIconButton(AppIcons.SortAscending, stringResource(R.string.sort_title), onSort, showDot = !sort.usual)
    }
}

/** Which order the list is in, when it is not the usual one, and the way back from it. */
@Composable
private fun SortLine(sort: SortOption, margin: Dp, onSort: () -> Unit, onClear: () -> Unit) {
    val scheme = LocalAppColorScheme.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(start = margin, end = 8.dp),
    ) {
        Text(
            stringResource(sort.labelRes),
            style = MaterialTheme.typography.labelLarge,
            color = scheme.actionPrimary,
            modifier = Modifier.weight(1f).clickable(onClick = onSort).padding(vertical = 12.dp),
        )
        HeaderIconButton(AppIcons.X, stringResource(R.string.sort_clear), onClear)
    }
}

@Composable
fun MonthHeader(label: String, total: Double, margin: Dp) {
    val scheme = LocalAppColorScheme.current
    Row(Modifier.fillMaxWidth().padding(horizontal = margin).padding(top = 16.dp, bottom = 4.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = scheme.contentSecondary,
            modifier = Modifier.weight(1f),
        )
        Text(
            stringResource(R.string.currency_eur_format, total.formatNumber(2)),
            style = MaterialTheme.typography.labelLarge,
            color = scheme.contentSecondary,
        )
    }
}

private fun LazyListScope.rows(
    entries: List<TransactionWithData>,
    showCar: Boolean,
    margin: Dp,
    onEntry: (TransactionWithData) -> Unit,
) = items(
    items = entries,
    key = { "${it.transaction.type}-${it.transaction.id}" },
    contentType = { "entry" },
) { entry ->
    TransactionRow(
        entry = entry,
        showCar = showCar,
        horizontalPadding = margin,
        modifier = Modifier.clickable { onEntry(entry) },
    )
}
