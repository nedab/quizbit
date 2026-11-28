package com.nedab.quizbit

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.nedab.quizbit.data.ReminderScheduler
import com.nedab.quizbit.data.SettingsRepository
import com.nedab.quizbit.data.settingsDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/**
 * Empfängt den täglichen Alarm und BOOT_COMPLETED: zeigt die Erinnerung (falls in den Settings aktiv)
 * und plant den nächsten Tag. DataStore wird hier synchron gelesen (Receiver-Kontext, kurz).
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = runBlocking { context.settingsDataStore.data.first() }
        val enabled = prefs[SettingsRepository.KEY_REMINDER_ENABLED] == true
        val hour = prefs[SettingsRepository.KEY_REMINDER_HOUR] ?: ReminderScheduler.DEFAULT_REMINDER_HOUR
        if (!enabled) return
        ReminderScheduler.showNotificationAndReschedule(context, hour)
    }
}
