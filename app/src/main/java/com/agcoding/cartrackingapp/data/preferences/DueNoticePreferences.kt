package com.agcoding.cartrackingapp.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.agcoding.cartrackingapp.domain.model.Deadline
import com.agcoding.cartrackingapp.presentation.papers.name
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNot
import kotlinx.coroutines.flow.map

private val Context.dueNoticeDataStore: DataStore<Preferences>
    by preferencesDataStore(name = "due_notice_preferences")

/**
 * What a cleared notice was about. A new date or a more urgent level makes a new
 * key, so clearing "in five days" does not silence "expired".
 */
fun Deadline.noticeKey(carId: Long): String =
    listOf(carId, paper ?: "reminder-${reminder?.id}", date, targetKm, level).joinToString("|")

/** The due notices cleared from the home screen. */
@Singleton
class DueNoticePreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val key = stringSetPreferencesKey("cleared")

    val cleared: Flow<Set<String>> = context.dueNoticeDataStore.data.map { it[key].orEmpty() }

    /** Older keys of the same car are dropped: they can never match again. */
    suspend fun clear(carId: Long, due: List<Deadline>) {
        context.dueNoticeDataStore.edit { stored ->
            stored[key] = stored[key].orEmpty().filterNot { it.startsWith("$carId|") }.toSet() +
                due.map { it.noticeKey(carId) }
        }
    }
}
