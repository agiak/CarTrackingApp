package com.agcoding.cartrackingapp.presentation.statistics

import com.agcoding.cartrackingapp.presentation.components.group
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.CostGroup
import com.agcoding.cartrackingapp.presentation.components.AppBottomSheet
import com.agcoding.cartrackingapp.presentation.components.SheetHeader
import com.agcoding.cartrackingapp.presentation.components.TonalButton
import com.agcoding.cartrackingapp.presentation.components.TransactionRow
import com.agcoding.cartrackingapp.presentation.components.color
import com.agcoding.cartrackingapp.presentation.components.labelRes
import com.agcoding.cartrackingapp.presentation.components.title
import com.agcoding.cartrackingapp.presentation.home.CardHeader
import com.agcoding.cartrackingapp.presentation.transactions.model.TransactionWithData
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.util.formatNumber

/** Enough to recognise what a figure is made of. The rest has its own screen. */
const val LATEST_COUNT = 5

fun List<TransactionWithData>.latest(): List<TransactionWithData> =
    sortedByDescending { it.transaction.timestamp }.take(LATEST_COUNT)

/** The last few entries behind a figure, and the way to all of them. */
fun LazyListScope.latestEntries(
    entries: List<TransactionWithData>,
    showCar: Boolean,
    onEntry: (TransactionWithData) -> Unit,
    onAll: () -> Unit,
) {
    item(key = "latest-header") {
        CardHeader(
            stringResource(R.string.home_latest),
            stringResource(R.string.see_all),
            Modifier.padding(top = 8.dp),
            onAction = onAll,
        )
    }
    items(entries.latest(), key = { "${it.transaction.type}-${it.transaction.id}" }) { entry ->
        TransactionRow(
            entry,
            showCar = showCar,
            horizontalPadding = 0.dp,
            modifier = Modifier.clickable { onEntry(entry) },
        )
    }
}

/** Where the money went. A category opens on its last few entries. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SplitSection(
    entries: List<TransactionWithData>,
    showCar: Boolean,
    onEntry: (TransactionWithData) -> Unit,
    onAll: (CostGroup) -> Unit,
) {
    val totals = remember(entries) { entries.totals() }
    var open by rememberSaveable { mutableStateOf<CostGroup?>(null) }
    SplitCard(totals, title = stringResource(R.string.stats_where), onGroup = { open = it })
    open?.let { group ->
        AppBottomSheet(onDismissRequest = { open = null }) {
            GroupLatest(
                group = group,
                entries = entries.filter { it.group == group },
                showCar = showCar,
                onClose = { open = null },
                onEntry = {
                    open = null
                    onEntry(it)
                },
                onAll = {
                    open = null
                    onAll(group)
                },
            )
        }
    }
}

@Composable
fun GroupLatest(
    group: CostGroup,
    entries: List<TransactionWithData>,
    showCar: Boolean,
    onClose: () -> Unit = {},
    onEntry: (TransactionWithData) -> Unit = {},
    onAll: () -> Unit = {},
) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
        SheetHeader(title = stringResource(group.labelRes), onClose = onClose)
        Text(
            stringResource(R.string.currency_eur_format, entries.sumOf { it.transaction.amount }.formatNumber(2)) +
                " · " + pluralStringResource(R.plurals.entries_count, entries.size, entries.size),
            style = MaterialTheme.typography.bodyMedium,
            color = LocalAppColorScheme.current.contentSecondary,
        )
        Spacer(Modifier.height(8.dp))
        entries.latest().forEach { entry ->
            TransactionRow(
                entry,
                showCar = showCar,
                horizontalPadding = 0.dp,
                modifier = Modifier.clickable { onEntry(entry) },
            )
        }
        Spacer(Modifier.height(12.dp))
        TonalButton(stringResource(R.string.see_all), onAll)
    }
}
