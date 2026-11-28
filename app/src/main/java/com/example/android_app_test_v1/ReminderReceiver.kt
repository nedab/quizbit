package com.example.android_app_test_v1

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.android_app_test_v1.data.ReminderScheduler
import com.example.android_app_test_v1.data.SettingsRepository
import com.example.android_app_test_v1.data.settingsDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/**
 * Empfängt den täglichen Alarm und BOOT_COMPLETED: zeigt die Erinnerung (falls in den Settings aktiv)
 * und plant den nächsten Tag. DataStore wird hier synchron gelesen (Receiver-Kontext, kurz).
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val enabled = runBlocking {
            context.settingsDataStore.data.first()[SettingsRepository.KEY_REMINDER_ENABLED] == true
        }
        if (!enabled) return
        ReminderScheduler.showNotificationAndReschedule(context)
    }
}
