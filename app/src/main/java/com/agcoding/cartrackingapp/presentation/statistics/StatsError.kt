package com.agcoding.cartrackingapp.presentation.statistics

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.presentation.components.EmptyMessage
import com.agcoding.cartrackingapp.presentation.components.icon
import com.agcoding.cartrackingapp.presentation.components.title
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons

@Composable
fun StatsError(onRetry: () -> Unit, modifier: Modifier = Modifier) = EmptyMessage(
    icon = AppIcons.WarningCircle,
    title = stringResource(R.string.stats_error_title),
    body = stringResource(R.string.home_error_body),
    actionLabel = stringResource(R.string.home_retry),
    onAction = onRetry,
    modifier = modifier,
)
