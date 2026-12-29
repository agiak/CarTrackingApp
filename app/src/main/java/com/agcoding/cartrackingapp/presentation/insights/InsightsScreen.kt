package com.agcoding.cartrackingapp.presentation.insights

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.Anomaly
import com.agcoding.cartrackingapp.domain.model.AnomalySeverity
import com.agcoding.cartrackingapp.domain.model.AnomalyType
import com.agcoding.cartrackingapp.presentation.components.AppFilterChip
import com.agcoding.cartrackingapp.presentation.components.AppTextButton
import com.agcoding.cartrackingapp.presentation.components.EmptyMessage
import com.agcoding.cartrackingapp.presentation.components.Page
import com.agcoding.cartrackingapp.presentation.components.ScrollingChips
import com.agcoding.cartrackingapp.presentation.components.color
import com.agcoding.cartrackingapp.presentation.components.title
import com.agcoding.cartrackingapp.presentation.home.ListSkeleton
import com.agcoding.cartrackingapp.presentation.papers.asDay
import com.agcoding.cartrackingapp.presentation.statistics.StatsError
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppDimens
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons

private val AnomalyType.icon: ImageVector
    get() = when (this) {
        AnomalyType.FUEL_PRICE_SPIKE -> AppIcons.TrendUp
        AnomalyType.CONSUMPTION_SPIKE -> AppIcons.Gauge
        AnomalyType.MAINTENANCE_OUTLIER -> AppIcons.Wrench
        AnomalyType.MONTHLY_SPENDING_INCREASE -> AppIcons.Wallet
        AnomalyType.COST_PER_KM_DEVIATION -> AppIcons.CurrencyEur
        AnomalyType.MISSING_TRIP_REFILL -> AppIcons.MapTrifold
    }

private val AnomalyType.labelRes: Int
    get() = when (this) {
        AnomalyType.FUEL_PRICE_SPIKE -> R.string.anomaly_type_fuel_price
        AnomalyType.CONSUMPTION_SPIKE -> R.string.anomaly_type_consumption
        AnomalyType.MAINTENANCE_OUTLIER -> R.string.anomaly_type_maintenance
        AnomalyType.MONTHLY_SPENDING_INCREASE -> R.string.anomaly_type_spending
        AnomalyType.COST_PER_KM_DEVIATION -> R.string.anomaly_type_cost_per_km
        AnomalyType.MISSING_TRIP_REFILL -> R.string.anomaly_type_missing_trip_refill
    }

/** Everything that stood out from the usual, and where to look for it. */
@Composable
fun InsightsScreen(
    onBackClick: () -> Unit,
    onNavigateToRefillDetails: (Long) -> Unit,
    onNavigateToExpenseDetails: (Long) -> Unit,
    viewModel: InsightsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    InsightsContent(
        state = state,
        onBack = onBackClick,
        onRefill = onNavigateToRefillDetails,
        onExpense = onNavigateToExpenseDetails,
        onAddToTrip = viewModel::addToTrip,
        onRetry = viewModel::retry,
    )
}

@Composable
fun InsightsContent(
    state: InsightsState,
    onBack: () -> Unit = {},
    onRefill: (Long) -> Unit = {},
    onExpense: (Long) -> Unit = {},
    onAddToTrip: (refillId: Long, tripId: Long) -> Unit = { _, _ -> },
    onRetry: () -> Unit = {},
) {
    val ready = state as? InsightsState.Ready
    val all = ready?.all.orEmpty()
    // Only the kinds there are: a chip that leads to nothing is not a choice.
    val kinds = remember(all) { AnomalyType.entries.filter { kind -> all.any { it.type == kind } } }
    var wanted by rememberSaveable { mutableStateOf<AnomalyType?>(null) }
    // The last one of its kind can leave the list while its chip is on.
    val kind = wanted?.takeIf { it in kinds }

    Page(
        title = stringResource(R.string.stats_deeper_insights),
        onBack = onBack,
        pinned = if (kinds.size > 1) {
            {
                ScrollingChips {
                    AppFilterChip(stringResource(R.string.filter_all), kind == null, { wanted = null })
                    kinds.forEach { AppFilterChip(stringResource(it.labelRes), it == kind, { wanted = it }) }
                }
            }
        } else null,
    ) {
        when {
            state is InsightsState.Loading -> item { ListSkeleton() }
            state is InsightsState.Failed -> item { StatsError(onRetry) }
            all.isEmpty() -> item {
                EmptyMessage(
                    icon = AppIcons.CheckCircle,
                    title = stringResource(R.string.insights_none),
                    body = stringResource(R.string.insights_none_body),
                )
            }
            else -> items(all.filter { kind == null || it.type == kind }, key = { it.id }) { anomaly ->
                InsightCard(
                    anomaly = anomaly,
                    carName = ready?.carNames?.get(anomaly.carId),
                    onOpen = anomaly.relatedTransactionId?.let { id ->
                        { if (anomaly.type == AnomalyType.MAINTENANCE_OUTLIER) onExpense(id) else onRefill(id) }
                    },
                    onAddToTrip = onAddToTrip,
                )
            }
        }
    }
}

@Composable
private fun InsightCard(
    anomaly: Anomaly,
    carName: String?,
    onOpen: (() -> Unit)?,
    onAddToTrip: (refillId: Long, tripId: Long) -> Unit,
) {
    val scheme = LocalAppColorScheme.current
    val context = LocalContext.current
    val words = remember(context) { AnomalyLocalizer(context) }
    val serious = anomaly.severity == AnomalySeverity.HIGH
    val suggestion = anomaly.type == AnomalyType.MISSING_TRIP_REFILL
    val (tint, ground) = when {
        suggestion -> scheme.actionPrimary to scheme.actionSecondary
        serious -> scheme.statusError to scheme.statusErrorSubtle
        else -> scheme.onWarningContainer to scheme.statusWarningSubtle
    }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(LocalAppDimens.current.radius.card))
            .background(scheme.backgroundCard)
            .then(if (onOpen != null) Modifier.clickable(onClick = onOpen) else Modifier)
            .padding(16.dp),
    ) {
        Row {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(LocalAppDimens.current.size.iconTile)
                    .clip(RoundedCornerShape(LocalAppDimens.current.radius.iconTile))
                    .background(ground),
            ) {
                Icon(anomaly.type.icon, null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    words.getLocalizedTitle(anomaly),
                    style = MaterialTheme.typography.titleSmall,
                    color = scheme.contentPrimary,
                )
                // When it was, whose, and in words when it is more than a remark.
                val about = buildList {
                    if (!suggestion) add(anomaly.detectedAt.asDay())
                    carName?.let(::add)
                    if (serious) add(stringResource(R.string.insight_serious))
                }.joinToString(" · ")
                if (about.isNotEmpty()) {
                    Text(about, style = MaterialTheme.typography.bodyMedium, color = scheme.contentSecondary)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    words.getLocalizedDescription(anomaly),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.contentPrimary,
                )
            }
            if (onOpen != null) {
                Icon(
                    AppIcons.CaretRight,
                    null,
                    tint = scheme.contentSecondary,
                    modifier = Modifier.padding(start = 8.dp).size(18.dp).align(Alignment.CenterVertically),
                )
            }
        }
        val refill = anomaly.relatedTransactionId
        val trip = anomaly.suggestedTripId
        if (suggestion && refill != null && trip != null) {
            AppTextButton(
                stringResource(R.string.insight_add_to_trip),
                { onAddToTrip(refill, trip) },
                Modifier.align(Alignment.End),
            )
        }
    }
}
