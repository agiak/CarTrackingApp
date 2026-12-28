package com.agcoding.cartrackingapp.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.CostGroup
import com.agcoding.cartrackingapp.domain.model.Expense
import com.agcoding.cartrackingapp.domain.model.ExpenseCategories
import com.agcoding.cartrackingapp.domain.model.FuelRefill
import com.agcoding.cartrackingapp.domain.model.toLocalDate
import com.agcoding.cartrackingapp.presentation.transactions.model.TransactionWithData
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppDimens
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import com.agcoding.cartrackingapp.shared.ui.tokens.AppNumbers
import com.agcoding.cartrackingapp.shared.ui.tokens.categoryFuel
import com.agcoding.cartrackingapp.shared.ui.tokens.categoryOther
import com.agcoding.cartrackingapp.shared.ui.tokens.categoryPapers
import com.agcoding.cartrackingapp.shared.ui.tokens.categoryService
import com.agcoding.cartrackingapp.util.formatNumber
import java.time.LocalDate
import java.time.format.DateTimeFormatter

val CostGroup.icon: ImageVector
    get() = when (this) {
        CostGroup.FUEL -> AppIcons.GasPump
        CostGroup.SERVICE -> AppIcons.Wrench
        CostGroup.PAPERS -> AppIcons.ShieldCheck
        CostGroup.OTHER -> AppIcons.DotsThreeCircle
    }

val CostGroup.labelRes: Int
    get() = when (this) {
        CostGroup.FUEL -> R.string.group_fuel
        CostGroup.SERVICE -> R.string.group_service
        CostGroup.PAPERS -> R.string.group_papers
        CostGroup.OTHER -> R.string.group_other
    }

@Composable
fun CostGroup.color(): Color {
    val scheme = LocalAppColorScheme.current
    return when (this) {
        CostGroup.FUEL -> scheme.categoryFuel
        CostGroup.SERVICE -> scheme.categoryService
        CostGroup.PAPERS -> scheme.categoryPapers
        CostGroup.OTHER -> scheme.categoryOther
    }
}

val TransactionWithData.group: CostGroup
    get() = when (this) {
        is TransactionWithData.RefillTransaction -> CostGroup.FUEL
        is TransactionWithData.ExpenseTransaction -> ExpenseCategories.groupOf(expense.category)
    }

/**
 * One refill or expense in a list: what, when, how much.
 *
 * The icon tile stays neutral. Colour belongs to the charts, where it separates
 * the categories; repeated down a list it would only be noise.
 */
@Composable
fun EntryRow(
    icon: ImageVector,
    title: String,
    detail: String,
    amount: String,
    modifier: Modifier = Modifier,
    amountDetail: String? = null,
    extra: String? = null,
    container: Color = LocalAppColorScheme.current.backgroundSecondary,
    horizontalPadding: Dp = 16.dp,
) {
    val scheme = LocalAppColorScheme.current
    val dimens = LocalAppDimens.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .padding(horizontal = horizontalPadding, vertical = 10.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(dimens.size.iconTile)
                .clip(RoundedCornerShape(dimens.radius.iconTile))
                .background(container),
        ) {
            Icon(icon, null, tint = scheme.contentPrimary, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                color = scheme.contentPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.contentSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (extra != null) {
                Text(
                    extra,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.contentSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(amount, style = AppNumbers.value, color = scheme.contentPrimary, maxLines = 1)
            if (amountDetail != null) {
                Text(
                    amountDetail,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.contentSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}

private val ThisYear: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM")
private val OtherYear: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

/** "24/12", with the year only when it is not this one. */
fun Long.asEntryDay(): String {
    val day = toLocalDate()
    return day.format(if (day.year == LocalDate.now().year) ThisYear else OtherYear)
}

/** The station if it is known, otherwise simply "refill". */
@Composable
fun FuelRefill.title(): String =
    locationName?.takeIf { it.isNotBlank() } ?: stringResource(R.string.entry_refill)

@Composable
fun FuelRefill.detail(): String = buildList {
    add(timestamp.asEntryDay())
    if (litersAdded > 0) add(stringResource(R.string.liters_format, litersAdded.formatNumber(1)))
    if (tripDistance > 0) add(stringResource(R.string.kilometers_format, tripDistance.formatNumber(0)))
}.joinToString(" · ")

fun FuelRefill.consumption(): Double? =
    if (tripDistance > 0 && litersAdded > 0) litersAdded / tripDistance * 100 else null

@Composable
fun RefillRow(
    refill: FuelRefill,
    modifier: Modifier = Modifier,
    extra: String? = null,
    container: Color = LocalAppColorScheme.current.backgroundSecondary,
    horizontalPadding: Dp = 16.dp,
) {
    EntryRow(
        icon = AppIcons.GasPump,
        title = refill.title(),
        detail = refill.detail(),
        amount = stringResource(R.string.currency_eur_format, refill.amountPaid.formatNumber(2)),
        amountDetail = refill.consumption()?.let { "${it.formatNumber(1)} L/100" },
        extra = extra,
        container = container,
        horizontalPadding = horizontalPadding,
        modifier = modifier,
    )
}

@Composable
fun ExpenseRow(
    expense: Expense,
    modifier: Modifier = Modifier,
    extra: String? = null,
    horizontalPadding: Dp = 16.dp,
) {
    EntryRow(
        icon = ExpenseCategories.groupOf(expense.category).icon,
        title = expense.category,
        detail = expense.timestamp.asEntryDay(),
        amount = stringResource(R.string.currency_eur_format, expense.amount.formatNumber(2)),
        extra = extra,
        horizontalPadding = horizontalPadding,
        modifier = modifier,
    )
}

/** Either kind, for lists that mix them. */
@Composable
fun TransactionRow(
    entry: TransactionWithData,
    modifier: Modifier = Modifier,
    showCar: Boolean = false,
    horizontalPadding: Dp = 16.dp,
) {
    val car = if (showCar) entry.transaction.carName else null
    when (entry) {
        is TransactionWithData.RefillTransaction ->
            RefillRow(entry.refill, modifier, extra = car, horizontalPadding = horizontalPadding)
        is TransactionWithData.ExpenseTransaction ->
            ExpenseRow(entry.expense, modifier, extra = car, horizontalPadding = horizontalPadding)
    }
}
