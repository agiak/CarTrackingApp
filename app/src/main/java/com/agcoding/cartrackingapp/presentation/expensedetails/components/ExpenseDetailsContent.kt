package com.agcoding.cartrackingapp.presentation.expensedetails.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.Deadline
import com.agcoding.cartrackingapp.domain.model.Expense
import com.agcoding.cartrackingapp.domain.model.ExpenseCategories
import com.agcoding.cartrackingapp.presentation.components.AmountCard
import com.agcoding.cartrackingapp.presentation.components.InfoLine
import com.agcoding.cartrackingapp.presentation.components.SectionLabel
import com.agcoding.cartrackingapp.presentation.components.color
import com.agcoding.cartrackingapp.presentation.components.icon
import com.agcoding.cartrackingapp.presentation.components.labelRes
import com.agcoding.cartrackingapp.presentation.papers.DeadlineRow
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons

/** One expense: how much, for what, and when it comes round again. */
fun LazyListScope.expenseDetails(
    expense: Expense,
    carName: String,
    carPlate: String?,
    next: Deadline?,
    onReminder: () -> Unit,
) {
    val group = ExpenseCategories.groupOf(expense.category)
    item {
        AmountCard(expense.timestamp, group.icon, expense.amount) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(group.color()))
                Spacer(Modifier.width(8.dp))
                Text(
                    expense.category,
                    style = MaterialTheme.typography.titleMedium,
                    color = LocalAppColorScheme.current.contentPrimary,
                )
            }
        }
    }
    if (next != null) {
        item {
            SectionLabel(stringResource(R.string.detail_next_time), Modifier.padding(top = 12.dp))
        }
        item { DeadlineRow(next, onReminder, horizontalPadding = 0.dp) }
    }
    item { SectionLabel(stringResource(R.string.detail_info), Modifier.padding(top = 12.dp)) }
    item {
        InfoLine(
            AppIcons.CarProfile,
            stringResource(R.string.detail_car),
            listOfNotNull(carName, carPlate).joinToString(" · "),
        )
    }
    item { InfoLine(group.icon, stringResource(R.string.detail_counts_as), stringResource(group.labelRes)) }
    expense.notes?.takeIf { it.isNotBlank() }?.let { note ->
        item { InfoLine(AppIcons.Note, stringResource(R.string.detail_note), note) }
    }
}
