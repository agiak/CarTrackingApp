package com.agcoding.cartrackingapp.presentation.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.CarPaper
import com.agcoding.cartrackingapp.domain.model.Deadline
import com.agcoding.cartrackingapp.presentation.components.AppBottomSheet
import com.agcoding.cartrackingapp.presentation.components.EmptyMessage
import com.agcoding.cartrackingapp.presentation.components.SheetHeader
import com.agcoding.cartrackingapp.presentation.components.TonalButton
import com.agcoding.cartrackingapp.presentation.components.color
import com.agcoding.cartrackingapp.presentation.components.icon
import com.agcoding.cartrackingapp.presentation.components.title
import com.agcoding.cartrackingapp.presentation.papers.DeadlineRow
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons

/** A paper is renewed where you are; a reminder has a page of its own. */
fun Deadline.open(onRenew: (CarPaper) -> Unit, onReminder: (Long) -> Unit) {
    val paper = paper
    if (paper != null) onRenew(paper) else reminder?.let { onReminder(it.id) }
}

/** What the line over the car's name is about. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DueSheet(
    car: String,
    due: List<Deadline>,
    onOpen: (Deadline) -> Unit,
    onAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    AppBottomSheet(onDismissRequest = onDismiss) { DueSheetContent(car, due, onOpen, onAll, onDismiss) }
}

@Composable
fun DueSheetContent(
    car: String,
    due: List<Deadline>,
    onOpen: (Deadline) -> Unit = {},
    onAll: () -> Unit = {},
    onDismiss: () -> Unit = {},
) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
        SheetHeader(title = stringResource(R.string.papers_attention), onClose = onDismiss)
        Text(
            car,
            style = MaterialTheme.typography.bodyMedium,
            color = LocalAppColorScheme.current.contentSecondary,
        )
        Spacer(Modifier.height(8.dp))
        if (due.isEmpty()) {
            EmptyMessage(icon = AppIcons.Check, title = stringResource(R.string.due_none))
        } else {
            due.forEach { DeadlineRow(it, { onOpen(it) }, horizontalPadding = 0.dp) }
        }
        Spacer(Modifier.height(12.dp))
        TonalButton(stringResource(R.string.due_all), onAll, Modifier.fillMaxWidth())
    }
}
