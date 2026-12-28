package com.agcoding.cartrackingapp.data.preferences

import kotlinx.coroutines.flow.first
import androidx.datastore.preferences.core.stringSetPreferencesKey
import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import com.agcoding.cartrackingapp.presentation.papers.name
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

private val Context.sentRemindersDataStore by preferencesDataStore(name = "sent_reminders")

/** The reminders this phone has already shown, so each is shown once. */
@Singleton
class SentReminderPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val key = stringSetPreferencesKey("sent")

    suspend fun sent(): Set<String> = context.sentRemindersDataStore.data.first()[key].orEmpty()

    /** Replaces the set, so what is no longer due does not pile up. */
    suspend fun keep(sent: Set<String>) {
        context.sentRemindersDataStore.edit { it[key] = sent }
    }
}
