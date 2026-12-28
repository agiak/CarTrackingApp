package com.agcoding.cartrackingapp.presentation.transactions

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.presentation.components.AppBottomSheet
import com.agcoding.cartrackingapp.presentation.components.ChoiceList
import com.agcoding.cartrackingapp.presentation.components.SheetHeader
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SortBottomSheet(
    currentSort: SortOption,
    onSortSelected: (SortOption) -> Unit,
    onDismiss: () -> Unit,
) {
    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            SheetHeader(title = stringResource(R.string.sort_title), onClose = onDismiss)
            Spacer(Modifier.height(12.dp))
            ChoiceList(
                options = SortOption.entries.map { stringResource(it.labelRes) },
                selected = currentSort.ordinal,
                onSelect = {
                    onSortSelected(SortOption.entries[it])
                    onDismiss()
                },
            )
        }
    }
}
