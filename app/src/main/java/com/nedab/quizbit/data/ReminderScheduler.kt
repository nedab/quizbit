package com.nedab.quizbit.data

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.nedab.quizbit.ReminderReceiver
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.nedab.quizbit.MainActivity
import com.nedab.quizbit.R
import kotlinx.coroutines.flow.first
import java.util.Calendar

/**
 * Tägliche Lern-Erinnerung (lokal, ohne Konto/Cloud): AlarmManager + BroadcastReceiver,
 * Notification um [REMINDER_HOUR] Uhr. Reine Zeit-Logik in [nextReminderMillis] (testbar).
 *
 * Permissions: POST_NOTIFICATIONS (Android 13+, runtime) – in Settings beim Einschalten abgefragt.
 */
object ReminderScheduler {

    const val DEFAULT_REMINDER_HOUR = 18
    const val MIN_HOUR = 6
    const val MAX_HOUR = 22
    private const val CHANNEL_ID = "erinnerung"
    private const val REQUEST_CODE = 4711

    /** Nächster Erinnerungszeitpunkt (heute [hour]:00, falls schon vorbei → morgen). */
    fun nextReminderMillis(nowMillis: Long, hour: Int = DEFAULT_REMINDER_HOUR): Long {
        val c = Calendar.getInstance().apply { timeInMillis = nowMillis }
        c.set(Calendar.HOUR_OF_DAY, hour)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        if (c.timeInMillis <= nowMillis) c.add(Calendar.DAY_OF_YEAR, 1)
        return c.timeInMillis
    }

    /** (Re-)plant die tägliche Erinnerung. */
    fun schedule(context: Context, hour: Int = DEFAULT_REMINDER_HOUR) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context, REQUEST_CODE, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val at = nextReminderMillis(System.currentTimeMillis(), hour)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending) // ungenau, aber ok
            }
        } else {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        }
    }

    /** Schaltet die Erinnerung aus (Alarm löschen). */
    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context, REQUEST_CODE, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarmManager.cancel(pending)
    }

    /** Zeigt die Notification (nur wenn POST_NOTIFICATIONS erteilt) und plant den nächsten Tag. */
    fun showNotificationAndReschedule(context: Context, hour: Int = DEFAULT_REMINDER_HOUR) {
        createChannel(context)
        val hasPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            val tapIntent = Intent(context, MainActivity::class.java)
            val tapPending = PendingIntent.getActivity(
                context, 0, tapIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_bell)
                .setContentTitle("Zeit zum Lernen! 🃏")
                .setContentText("Öffne QuizBit und mach eine kurze Runde.")
                .setContentIntent(tapPending)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .build()
            NotificationManagerCompat.from(context).notify(4711, notification)
        }
        // Stunde aus den Settings lesen und morgen neu planen
        val hour = kotlinx.coroutines.runBlocking {
            context.settingsDataStore.data.first()[SettingsRepository.KEY_REMINDER_HOUR] ?: DEFAULT_REMINDER_HOUR
        }
        schedule(context, hour)
    }

    private fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Tägliche Erinnerung", NotificationManager.IMPORTANCE_DEFAULT)
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
}
