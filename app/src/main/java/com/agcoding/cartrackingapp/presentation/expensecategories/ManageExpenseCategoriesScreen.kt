package com.agcoding.cartrackingapp.presentation.expensecategories

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.ExpenseCategories
import com.agcoding.cartrackingapp.presentation.components.AppBottomSheet
import com.agcoding.cartrackingapp.presentation.components.AppFilterChip
import com.agcoding.cartrackingapp.presentation.components.AppTextField
import com.agcoding.cartrackingapp.presentation.components.DeletedSheet
import com.agcoding.cartrackingapp.presentation.components.EmptyMessage
import com.agcoding.cartrackingapp.presentation.components.HeaderIconButton
import com.agcoding.cartrackingapp.presentation.components.Page
import com.agcoding.cartrackingapp.presentation.components.PrimaryButton
import com.agcoding.cartrackingapp.presentation.components.SectionLabel
import com.agcoding.cartrackingapp.presentation.components.SheetHeader
import com.agcoding.cartrackingapp.presentation.components.TonalButton
import com.agcoding.cartrackingapp.presentation.components.color
import com.agcoding.cartrackingapp.presentation.components.detailSkeleton
import com.agcoding.cartrackingapp.presentation.components.group
import com.agcoding.cartrackingapp.presentation.components.icon
import com.agcoding.cartrackingapp.presentation.components.labelRes
import com.agcoding.cartrackingapp.presentation.components.title
import com.agcoding.cartrackingapp.presentation.statistics.trend.label
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import kotlinx.coroutines.flow.map

/** Longest a name may be, so it still fits a chip. */
private const val MAX_NAME = 30

data class CategoriesActions(
    val onBack: () -> Unit = {},
    val onAdd: (String) -> Unit = {},
    val onDelete: (String) -> Unit = {},
    val onFirst: (CategoryWithQuickPick) -> Unit = {},
)

@Composable
fun ManageExpenseCategoriesScreen(
    onNavigateBack: () -> Unit,
    viewModel: ManageExpenseCategoriesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var deleted by remember { mutableStateOf<String?>(null) }

    CategoriesContent(
        state = state,
        actions = CategoriesActions(
            onBack = onNavigateBack,
            onAdd = viewModel::addCategory,
            onDelete = {
                viewModel.deleteCategory(it)
                deleted = it
            },
            onFirst = { viewModel.toggleQuickPick(it.name, it.isQuickPick) },
        ),
    )

    DeletedSheet(
        visible = deleted != null,
        message = stringResource(R.string.category_deleted),
        supportingText = deleted,
        onUndo = {
            deleted = null
            viewModel.restoreLastDeletedCategory()
        },
        onFinished = { deleted = null },
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CategoriesContent(
    state: ManageExpenseCategoriesUiState,
    actions: CategoriesActions = CategoriesActions(),
) {
    var adding by rememberSaveable { mutableStateOf(false) }

    Page(title = stringResource(R.string.categories_title), onBack = actions.onBack) {
        when (state) {
            ManageExpenseCategoriesUiState.Loading -> detailSkeleton()
            is ManageExpenseCategoriesUiState.Error -> item {
                EmptyMessage(AppIcons.WarningCircle, stringResource(R.string.categories_error))
            }
            is ManageExpenseCategoriesUiState.Success -> {
                item {
                    Text(
                        stringResource(R.string.categories_intro),
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalAppColorScheme.current.contentSecondary,
                    )
                }
                item { SectionLabel(stringResource(R.string.categories_yours), Modifier.padding(top = 16.dp)) }
                items(state.customCategories, key = { it.name }) { category ->
                    OwnCategory(category, actions, Modifier.animateItem())
                }
                item {
                    TonalButton(stringResource(R.string.categories_new), { adding = true }, icon = AppIcons.Plus)
                }
                state.predefinedCategories
                    .groupBy { ExpenseCategories.groupOf(it.name) }
                    .toSortedMap()
                    .forEach { (group, categories) ->
                        item { SectionLabel(stringResource(group.labelRes), Modifier.padding(top = 16.dp)) }
                        item {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                categories.forEach { category ->
                                    AppFilterChip(
                                        label = category.name,
                                        selected = category.isQuickPick,
                                        onClick = { actions.onFirst(category) },
                                    )
                                }
                            }
                        }
                    }
            }
        }
    }

    if (adding && state is ManageExpenseCategoriesUiState.Success) {
        AppBottomSheet(onDismissRequest = { adding = false }) {
            NewCategory(
                taken = (state.predefinedCategories + state.customCategories).map { it.name },
                onClose = { adding = false },
                onSave = {
                    adding = false
                    actions.onAdd(it)
                },
            )
        }
    }
}

@Composable
private fun OwnCategory(category: CategoryWithQuickPick, actions: CategoriesActions, modifier: Modifier = Modifier) {
    val scheme = LocalAppColorScheme.current
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) {
            AppFilterChip(category.name, category.isQuickPick, { actions.onFirst(category) })
        }
        HeaderIconButton(
            AppIcons.Trash,
            stringResource(R.string.categories_delete_cd, category.name),
            { actions.onDelete(category.name) },
        )
    }
}

@Composable
fun NewCategory(
    taken: List<String>,
    onClose: () -> Unit = {},
    onSave: (String) -> Unit = {},
    initial: String = "",
) {
    var name by rememberSaveable { mutableStateOf(initial) }
    val clean = name.trim()
    val exists = taken.any { it.equals(clean, ignoreCase = true) }
    val focus = remember { FocusRequester() }
    val inspecting = LocalInspectionMode.current
    LaunchedEffect(Unit) { if (!inspecting) focus.requestFocus() }
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxWidth().imePadding().padding(horizontal = 24.dp).padding(bottom = 24.dp),
    ) {
        SheetHeader(title = stringResource(R.string.categories_new), onClose = onClose)
        AppTextField(
            value = name,
            onValueChange = { if (it.length <= MAX_NAME) name = it },
            label = { Text(stringResource(R.string.categories_name)) },
            isError = exists,
            supportingText = if (exists) {
                { Text(stringResource(R.string.categories_exists)) }
            } else null,
            singleLine = true,
            modifier = Modifier.fillMaxWidth().focusRequester(focus),
        )
        PrimaryButton(
            label = stringResource(R.string.entry_save),
            onClick = { onSave(clean) },
            enabled = clean.isNotEmpty() && !exists,
        )
    }
}
