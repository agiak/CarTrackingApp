package com.agcoding.cartrackingapp.presentation.cardetails

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.Car
import com.agcoding.cartrackingapp.domain.model.CarPaper
import com.agcoding.cartrackingapp.domain.model.Deadline
import com.agcoding.cartrackingapp.domain.model.deadlines
import com.agcoding.cartrackingapp.domain.model.toLocalDate
import com.agcoding.cartrackingapp.presentation.carform.CarGone
import com.agcoding.cartrackingapp.presentation.components.ActionRow
import com.agcoding.cartrackingapp.presentation.components.AppBottomSheet
import com.agcoding.cartrackingapp.presentation.components.AppConfirmDialog
import com.agcoding.cartrackingapp.presentation.components.DeletedSheet
import com.agcoding.cartrackingapp.presentation.components.HeaderIconButton
import com.agcoding.cartrackingapp.presentation.components.IconTile
import com.agcoding.cartrackingapp.presentation.components.InfoLine
import com.agcoding.cartrackingapp.presentation.components.Kpi
import com.agcoding.cartrackingapp.presentation.components.KpiGrid
import com.agcoding.cartrackingapp.presentation.components.LicensePlateBadge
import com.agcoding.cartrackingapp.presentation.components.LinkRow
import com.agcoding.cartrackingapp.presentation.components.Page
import com.agcoding.cartrackingapp.presentation.components.SectionCard
import com.agcoding.cartrackingapp.presentation.components.SectionLabel
import com.agcoding.cartrackingapp.presentation.components.SheetHeader
import com.agcoding.cartrackingapp.presentation.components.TonalButton
import com.agcoding.cartrackingapp.presentation.components.color
import com.agcoding.cartrackingapp.presentation.components.consumption
import com.agcoding.cartrackingapp.presentation.components.detail
import com.agcoding.cartrackingapp.presentation.components.detailSkeleton
import com.agcoding.cartrackingapp.presentation.components.icon
import com.agcoding.cartrackingapp.presentation.components.labelRes
import com.agcoding.cartrackingapp.presentation.components.title
import com.agcoding.cartrackingapp.presentation.entry.EntryKind
import com.agcoding.cartrackingapp.presentation.papers.DeadlineRow
import com.agcoding.cartrackingapp.presentation.papers.RenewSheet
import com.agcoding.cartrackingapp.presentation.papers.asDay
import com.agcoding.cartrackingapp.presentation.papers.name
import com.agcoding.cartrackingapp.presentation.statistics.trend.label
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppDimens
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import com.agcoding.cartrackingapp.shared.ui.tokens.AppNumbers
import com.agcoding.cartrackingapp.util.formatMoney
import com.agcoding.cartrackingapp.util.formatNumber

data class CarDetailsActions(
    val onBack: () -> Unit = {},
    val onEdit: () -> Unit = {},
    val onWrite: (EntryKind) -> Unit = {},
    val onPapers: () -> Unit = {},
    val onReminder: (Long) -> Unit = {},
    val onFiles: () -> Unit = {},
    val onEntries: () -> Unit = {},
    val onStats: () -> Unit = {},
    val onPeriods: () -> Unit = {},
    val onTrips: () -> Unit = {},
)

/** One car: what is due, where its records are, and what is known about it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CarDetailsScreen(actions: CarDetailsActions, viewModel: CarDetailsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val deleted by viewModel.deleted.collectAsStateWithLifecycle()
    val ready = state as? CarDetailsState.Ready
    var more by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    var renewing by rememberSaveable { mutableStateOf<CarPaper?>(null) }

    CarDetailsContent(
        state = state,
        actions = actions,
        onMore = { more = true },
        onDelete = { deleting = true },
        onDeadline = { deadline ->
            val paper = deadline.paper
            if (paper != null) renewing = paper else deadline.reminder?.let { actions.onReminder(it.id) }
        },
    )

    if (more && ready != null) {
        AppBottomSheet(onDismissRequest = { more = false }) {
            CarActions(
                car = ready.car,
                onClose = { more = false },
                onWrite = {
                    more = false
                    actions.onWrite(it)
                },
                onOpenFirst = {
                    more = false
                    viewModel.openFirst()
                },
                onFiles = {
                    more = false
                    actions.onFiles()
                },
            )
        }
    }

    renewing?.let { paper ->
        RenewSheet(
            paper = paper,
            current = ready?.deadlines?.firstOrNull { it.paper == paper }?.date,
            onDismiss = { renewing = null },
            onSave = { date ->
                viewModel.renew(paper, date)
                renewing = null
            },
        )
    }

    if (deleting && ready != null) {
        AppConfirmDialog(
            title = stringResource(R.string.car_delete_title, ready.car.name),
            message = stringResource(R.string.car_delete_text),
            confirmLabel = stringResource(R.string.car_delete_yes),
            destructive = true,
            onConfirm = {
                deleting = false
                viewModel.delete()
            },
            onDismiss = { deleting = false },
        )
    }

    DeletedSheet(
        visible = deleted,
        message = stringResource(R.string.car_deleted),
        onUndo = viewModel::restore,
        onFinished = actions.onBack,
    )
}

@Composable
fun CarDetailsContent(
    state: CarDetailsState,
    actions: CarDetailsActions = CarDetailsActions(),
    onMore: () -> Unit = {},
    onDelete: () -> Unit = {},
    onDeadline: (Deadline) -> Unit = {},
) {
    Page(
        title = stringResource(R.string.car_title),
        onBack = actions.onBack,
        actions = {
            if (state is CarDetailsState.Ready) {
                HeaderIconButton(AppIcons.Trash, stringResource(R.string.car_delete_yes), onDelete)
            }
        },
        bottom = if (state !is CarDetailsState.Ready) null else {
            {
                TonalButton(
                    label = stringResource(R.string.car_edit),
                    onClick = actions.onEdit,
                    icon = AppIcons.PencilSimple,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
    ) {
        when (state) {
            CarDetailsState.Loading -> detailSkeleton()
            CarDetailsState.Gone -> item { CarGone(actions.onBack) }
            is CarDetailsState.Ready -> {
                item { CarCard(state, onMore) }
                item { YearFigures(state) }
                item {
                    SectionCard(
                        title = stringResource(R.string.car_due),
                        action = stringResource(R.string.car_due_all),
                        onAction = actions.onPapers,
                    ) {
                        state.deadlines.forEach { DeadlineRow(it, { onDeadline(it) }) }
                    }
                }
                item { SectionLabel(stringResource(R.string.car_see), Modifier.padding(top = 16.dp)) }
                item { Links(state, actions) }
                item { SectionLabel(stringResource(R.string.car_facts), Modifier.padding(top = 16.dp)) }
                item { Facts(state, actions) }
            }
        }
    }
}

@Composable
private fun CarCard(state: CarDetailsState.Ready, onMore: () -> Unit) {
    val scheme = LocalAppColorScheme.current
    val car = state.car
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(LocalAppDimens.current.radius.hero))
            .background(scheme.backgroundCard)
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(AppIcons.CarProfile)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    car.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = scheme.contentPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (car.licensePlate.isBlank()) Small(stringResource(R.string.car_no_plate))
                    else LicensePlateBadge(car.licensePlate)
                    if (car.isDefault) Small(stringResource(R.string.car_opens_first))
                }
            }
            HeaderIconButton(
                AppIcons.DotsThreeVertical,
                stringResource(R.string.car_more),
                onMore,
                Modifier.offset(x = 12.dp),
            )
        }
        HorizontalDivider(Modifier.padding(vertical = 12.dp), color = scheme.borderDefault)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.car_odometer),
                style = MaterialTheme.typography.bodyLarge,
                color = scheme.contentPrimary,
                modifier = Modifier.weight(1f),
            )
            Text("${car.currentOdometer.formatNumber(0)} km", style = AppNumbers.value, color = scheme.contentPrimary)
        }
        Spacer(Modifier.height(4.dp))
        Small(
            if (state.lastRefill == null) stringResource(R.string.car_odometer_start)
            else stringResource(R.string.car_odometer_computed, state.lastRefill.asDay())
        )
    }
}

@Composable
private fun Small(text: String) = Text(
    text,
    style = MaterialTheme.typography.bodySmall,
    color = LocalAppColorScheme.current.contentSecondary,
)

@Composable
private fun YearFigures(state: CarDetailsState.Ready) {
    if (state.year.count == 0) return
    KpiGrid(
        listOf(
            Kpi(
                stringResource(R.string.car_cost_year, state.today.year),
                state.year.cost.formatNumber(0), "€", icon = AppIcons.Receipt,
            ),
            Kpi(
                stringResource(R.string.car_consumption_year, state.today.year),
                state.year.consumption?.formatNumber(1) ?: "–", "L/100", icon = AppIcons.Drop,
            ),
        )
    )
}

@Composable
private fun Facts(state: CarDetailsState.Ready, actions: CarDetailsActions) {
    val car = state.car
    val add = stringResource(R.string.car_add_it)
    val lines = listOf(
        Triple(AppIcons.Receipt, R.string.car_road_tax, car.roadTaxAmount?.formatMoney()),
        Triple(AppIcons.Wrench, R.string.car_last_service, car.lastServiceDate?.toLocalDate()?.asDay()),
        Triple(
            AppIcons.Tire,
            R.string.car_tyres,
            listOfNotNull(car.tireBrand, car.tireDimensions).filter { it.isNotBlank() }.joinToString(", ").ifEmpty { null },
        ),
        Triple(AppIcons.CalendarBlank, R.string.car_tyres_since, car.tireInstallationDate?.toLocalDate()?.asDay()),
        Triple(AppIcons.ArrowsClockwise, R.string.car_tyre_change, car.lastTireChangeDate?.toLocalDate()?.asDay()),
    )
    Column {
        lines.forEach { (icon, label, value) ->
            InfoLine(icon, stringResource(label), value ?: add, onClick = actions.onEdit)
        }
        InfoLine(
            icon = AppIcons.Paperclip,
            label = stringResource(R.string.car_files),
            value = if (state.files == 0) stringResource(R.string.car_files_none)
            else pluralStringResource(R.plurals.car_files_count, state.files, state.files),
            onClick = actions.onFiles,
        )
    }
}

@Composable
private fun Links(state: CarDetailsState.Ready, actions: CarDetailsActions) = Column {
    LinkRow(AppIcons.Receipt, stringResource(R.string.car_see_entries), actions.onEntries, horizontalPadding = 0)
    LinkRow(AppIcons.ChartBar, stringResource(R.string.car_see_stats), actions.onStats, horizontalPadding = 0)
    LinkRow(AppIcons.Scales, stringResource(R.string.car_see_periods), actions.onPeriods, horizontalPadding = 0)
    LinkRow(
        AppIcons.MapTrifold,
        stringResource(R.string.car_see_trips),
        actions.onTrips,
        horizontalPadding = 0,
        detail = if (state.trips == 0) stringResource(R.string.car_see_trips_none)
        else pluralStringResource(R.plurals.car_trips_count, state.trips, state.trips),
    )
}

@Composable
fun CarActions(
    car: Car,
    onClose: () -> Unit = {},
    onWrite: (EntryKind) -> Unit = {},
    onOpenFirst: () -> Unit = {},
    onFiles: () -> Unit = {},
) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        SheetHeader(title = car.name, onClose = onClose, modifier = Modifier.padding(start = 20.dp, end = 12.dp))
        Column(Modifier.padding(horizontal = 8.dp)) {
            EntryKind.entries.forEach { kind ->
                ActionRow(kind.icon, stringResource(kind.labelRes), { onWrite(kind) })
            }
            ActionRow(
                AppIcons.Star,
                stringResource(if (car.isDefault) R.string.car_first_already else R.string.car_first_make),
                onOpenFirst,
                detail = stringResource(R.string.car_first_body),
                enabled = !car.isDefault,
            )
            ActionRow(
                AppIcons.Paperclip, stringResource(R.string.car_files), onFiles,
                detail = stringResource(R.string.car_files_body),
            )
        }
    }
}
