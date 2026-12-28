package com.agcoding.cartrackingapp.presentation.trash

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.ExpenseCategories
import com.agcoding.cartrackingapp.domain.model.TrashItem
import com.agcoding.cartrackingapp.domain.model.toLocalDate
import com.agcoding.cartrackingapp.presentation.components.AppConfirmDialog
import com.agcoding.cartrackingapp.presentation.components.AppTextButton
import com.agcoding.cartrackingapp.presentation.components.EmptyMessage
import com.agcoding.cartrackingapp.presentation.components.HeaderIconButton
import com.agcoding.cartrackingapp.presentation.components.IconTile
import com.agcoding.cartrackingapp.presentation.components.Page
import com.agcoding.cartrackingapp.presentation.components.SectionLabel
import com.agcoding.cartrackingapp.presentation.components.color
import com.agcoding.cartrackingapp.presentation.components.detailSkeleton
import com.agcoding.cartrackingapp.presentation.components.icon
import com.agcoding.cartrackingapp.presentation.components.title
import com.agcoding.cartrackingapp.presentation.papers.asDay
import com.agcoding.cartrackingapp.presentation.statistics.trend.label
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import com.agcoding.cartrackingapp.util.formatMoney

@Composable
fun TrashScreen(
    onNavigateBack: () -> Unit,
    viewModel: TrashViewModel = hiltViewModel(),
) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val loading by viewModel.isLoading.collectAsStateWithLifecycle()
    TrashContent(items, loading, onNavigateBack, viewModel::restore, viewModel::permanentlyDelete, viewModel::empty)
}

@Composable
fun TrashContent(
    items: List<TrashItem>,
    loading: Boolean,
    onNavigateBack: () -> Unit = {},
    onRestore: (TrashItem) -> Unit = {},
    onDelete: (TrashItem) -> Unit = {},
    onEmpty: () -> Unit = {},
) {
    var deleting by remember { mutableStateOf<TrashItem?>(null) }
    var emptying by rememberSaveable { mutableStateOf(false) }
    val groups = listOf(
        R.string.trash_group_cars to items.filterIsInstance<TrashItem.CarItem>(),
        R.string.trash_group_entries to items.filter { it is TrashItem.RefillItem || it is TrashItem.ExpenseItem },
        R.string.trash_group_trips to items.filterIsInstance<TrashItem.TripItem>(),
    ).filter { it.second.isNotEmpty() }

    Page(title = stringResource(R.string.trash_title), onBack = onNavigateBack, spacing = 0) {
        when {
            // Only the first read: putting one back must not blank the list.
            loading && items.isEmpty() -> detailSkeleton()
            items.isEmpty() -> item {
                EmptyMessage(
                    icon = AppIcons.Trash,
                    title = stringResource(R.string.trash_none_title),
                    body = stringResource(R.string.trash_none_body),
                )
            }
            else -> {
                groups.forEach { (label, entries) ->
                    item { SectionLabel(stringResource(label), Modifier.padding(top = 20.dp, bottom = 4.dp)) }
                    items(entries, key = { it.key }) { entry ->
                        TrashRow(entry, { onRestore(entry) }, { deleting = entry }, Modifier.animateItem())
                    }
                }
                item {
                    AppTextButton(
                        label = stringResource(R.string.trash_empty_action),
                        onClick = { emptying = true },
                        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                    )
                }
            }
        }
    }

    deleting?.let { entry ->
        AppConfirmDialog(
            title = stringResource(R.string.trash_delete_title),
            message = stringResource(R.string.trash_delete_body, entry.name()),
            confirmLabel = stringResource(R.string.trash_delete_action),
            onConfirm = {
                deleting = null
                onDelete(entry)
            },
            onDismiss = { deleting = null },
            icon = AppIcons.Trash,
            destructive = true,
        )
    }
    if (emptying) {
        AppConfirmDialog(
            title = stringResource(R.string.trash_empty_title),
            message = pluralStringResource(R.plurals.trash_empty_body, items.size, items.size),
            confirmLabel = stringResource(R.string.trash_empty_action),
            onConfirm = {
                emptying = false
                onEmpty()
            },
            onDismiss = { emptying = false },
            icon = AppIcons.Trash,
            destructive = true,
        )
    }
}

private val TrashItem.key: String
    get() = when (this) {
        is TrashItem.CarItem -> "car${car.id}"
        is TrashItem.RefillItem -> "refill${refill.id}"
        is TrashItem.ExpenseItem -> "expense${expense.id}"
        is TrashItem.TripItem -> "trip${trip.id}"
    }

private val TrashItem.icon: ImageVector
    get() = when (this) {
        is TrashItem.CarItem -> AppIcons.CarProfile
        is TrashItem.RefillItem -> AppIcons.GasPump
        is TrashItem.ExpenseItem -> ExpenseCategories.groupOf(expense.category).icon
        is TrashItem.TripItem -> AppIcons.MapTrifold
    }

/** Keeps an amount and its sign on one line. */
private fun String.unbroken() = replace(' ', '\u00A0')

@Composable
private fun TrashItem.name(): String = when (this) {
    is TrashItem.CarItem -> car.name
    is TrashItem.RefillItem -> stringResource(R.string.trash_refill, refill.amountPaid.formatMoney().unbroken())
    is TrashItem.ExpenseItem -> "${expense.category}, ${expense.amount.formatMoney().unbroken()}"
    is TrashItem.TripItem -> trip.name
}

@Composable
private fun TrashRow(item: TrashItem, onRestore: () -> Unit, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = LocalAppColorScheme.current
    val name = item.name()
    val car = when (item) {
        is TrashItem.CarItem -> item.car.licensePlate
        is TrashItem.RefillItem -> item.carName
        is TrashItem.ExpenseItem -> item.carName
        is TrashItem.TripItem -> item.carName
    }
    val deleted = item.deletedAt.toLocalDate().asDay()
    Row(modifier.fillMaxWidth().heightIn(min = 64.dp).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        IconTile(item.icon)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleMedium, color = scheme.contentPrimary)
            Text(
                listOfNotNull(car?.ifBlank { null }, deleted).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.contentSecondary,
            )
        }
        HeaderIconButton(
            AppIcons.ArrowCounterClockwise,
            stringResource(R.string.trash_restore_cd, name),
            onRestore,
        )
        HeaderIconButton(AppIcons.X, stringResource(R.string.trash_delete_cd, name), onDelete)
    }
}
