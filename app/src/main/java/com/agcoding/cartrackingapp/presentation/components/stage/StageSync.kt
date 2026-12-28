package com.agcoding.cartrackingapp.presentation.components.stage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.cloud.domain.model.CloudMode
import com.agcoding.cartrackingapp.cloud.domain.repository.CloudRepository
import com.agcoding.cartrackingapp.presentation.papers.asDay
import com.agcoding.cartrackingapp.domain.model.toLocalDate
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class StageSyncViewModel @Inject constructor(cloud: CloudRepository) : ViewModel() {
    val state = combine(cloud.mode, cloud.state) { mode, state -> mode to state.lastSyncAt }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CloudMode.OFFLINE_MODE to null)
}

/** Nothing without an account: there is no sync to report on. */
@Composable
fun rememberStageSync(
    onClick: () -> Unit,
    viewModel: StageSyncViewModel = hiltViewModel(),
): StageSync? {
    val (mode, lastSync) = viewModel.state.collectAsStateWithLifecycle().value
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(lastSync) {
        while (true) {
            now = System.currentTimeMillis()
            delay(60_000)
        }
    }
    return when (mode) {
        CloudMode.OFFLINE_MODE -> null
        CloudMode.SYNCING ->
            StageSync(AppIcons.ArrowsClockwise, stringResource(R.string.sync_syncing), onClick)
        CloudMode.NO_INTERNET ->
            StageSync(AppIcons.CloudSlash, stringResource(R.string.sync_offline), onClick)
        CloudMode.SYNC_ERROR ->
            StageSync(AppIcons.WarningCircle, stringResource(R.string.sync_failed), onClick)
        CloudMode.ONLINE -> {
            if (lastSync == null) return null
            val minutes = ((now - lastSync) / 60_000).coerceAtLeast(0)
            val label = when {
                minutes < 2 -> stringResource(R.string.sync_now)
                minutes < 60 -> stringResource(R.string.sync_minutes, minutes.toInt())
                minutes < 24 * 60 -> stringResource(R.string.sync_hours, (minutes / 60).toInt())
                else -> lastSync.toLocalDate().asDay()
            }
            StageSync(AppIcons.CloudCheck, label, onClick)
        }
    }
}
