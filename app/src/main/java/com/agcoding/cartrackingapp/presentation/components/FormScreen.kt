@file:OptIn(ExperimentalMaterial3Api::class)

package com.agcoding.cartrackingapp.presentation.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.presentation.statistics.trend.label
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import kotlin.math.max

/**
 * Every form of the app: a title with a way out, the fields, and one button that
 * is always in reach and never silent about why it will not press.
 */
@Composable
fun FormScreen(
    title: String,
    onClose: () -> Unit,
    saveLabel: String,
    canSave: Boolean,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    hint: String? = null,
    saving: Boolean = false,
    scrollState: ScrollState = rememberScrollState(),
    besideSave: @Composable RowScope.() -> Unit = {},
    belowSave: @Composable ColumnScope.() -> Unit = {},
    /** In a sheet it is only as tall as its fields; the sheet does the rest. */
    inSheet: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = LocalAppColorScheme.current
    Box(
        if (inSheet) modifier.fillMaxWidth() else modifier.fillMaxSize().background(scheme.backgroundPrimary),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(Modifier.widthIn(max = 640.dp).then(if (inSheet) Modifier else Modifier.fillMaxSize().imePadding())) {
            SheetHeader(
                title = title,
                subtitle = subtitle,
                onClose = onClose,
                modifier = Modifier.padding(start = 20.dp, end = 12.dp, top = if (inSheet) 0.dp else 12.dp),
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .weight(1f, fill = !inSheet)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                content = content,
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 20.dp).padding(top = 8.dp, bottom = 16.dp),
            ) {
                if (hint != null) {
                    Text(
                        hint,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.contentSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryButton(
                        label = saveLabel,
                        onClick = onSave,
                        enabled = canSave,
                        isBusy = saving,
                        modifier = Modifier.weight(1f),
                    )
                    besideSave()
                }
                belowSave()
            }
        }
    }
}

/**
 * Asks before throwing away what was typed. Returns what the close button should
 * do; the back gesture is already taken care of.
 */
@Composable
fun rememberDiscard(dirty: Boolean, onLeave: () -> Unit): () -> Unit {
    var asking by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = dirty) { asking = true }
    if (asking) {
        AppBottomSheet(onDismissRequest = { asking = false }) {
            DiscardContent(onKeep = { asking = false }, onDiscard = onLeave)
        }
    }
    return { if (dirty) asking = true else onLeave() }
}

@Composable
fun DiscardContent(onKeep: () -> Unit, onDiscard: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp),
    ) {
        SheetHeader(title = stringResource(R.string.entry_discard_title))
        Text(
            stringResource(R.string.entry_discard_body),
            style = MaterialTheme.typography.bodyLarge,
            color = LocalAppColorScheme.current.contentSecondary,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(20.dp))
        PrimaryButton(stringResource(R.string.entry_discard_keep), onKeep)
        AppTextButton(stringResource(R.string.entry_discard_yes), onDiscard)
    }
}
