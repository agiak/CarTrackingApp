package com.agcoding.cartrackingapp.presentation.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.agcoding.cartrackingapp.domain.model.Expense
import com.agcoding.cartrackingapp.domain.model.FuelRefill
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppDimens

/**
 * A refill as a card of its own. While picking several, the picked ones are
 * told apart by colour, the same as everywhere else a choice is shown.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RefillItemCard(
    refill: FuelRefill,
    carName: String? = null,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    tripName: String? = null
) {
    val scheme = LocalAppColorScheme.current
    RefillRow(
        refill = refill,
        extra = listOfNotNull(carName, tripName).joinToString(" · ").ifBlank { null },
        container = if (isSelected) scheme.backgroundCard else scheme.backgroundSecondary,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(LocalAppDimens.current.radius.card))
            .background(if (isSelected) scheme.selected else scheme.backgroundCard)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .then(if (isSelectionMode) Modifier.semantics { selected = isSelected } else Modifier),
    )
}

@Composable
fun ExpenseItemCard(
    expense: Expense,
    carName: String? = null,
    onClick: () -> Unit
) {
    ExpenseRow(
        expense = expense,
        extra = carName,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(LocalAppDimens.current.radius.card))
            .background(LocalAppColorScheme.current.backgroundCard)
            .clickable(onClick = onClick),
    )
}
