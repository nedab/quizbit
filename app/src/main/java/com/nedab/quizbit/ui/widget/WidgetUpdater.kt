package com.nedab.quizbit.ui.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import androidx.room.Room
import com.nedab.quizbit.MainActivity
import com.nedab.quizbit.R
import com.nedab.quizbit.data.MIGRATION_1_2
import com.nedab.quizbit.data.MIGRATION_2_3
import com.nedab.quizbit.data.MIGRATION_3_4
import com.nedab.quizbit.data.QuizDatabase
import com.nedab.quizbit.data.SettingsRepository
import com.nedab.quizbit.data.settingsDataStore
import kotlinx.coroutines.flow.first

/**
 * Renders the home-screen widget ([QuizBitWidgetProvider]) from the current data:
 * due questions (L0–L1 across all sets) + streak. Runs off the main thread (caller
 * uses goAsync / a coroutine scope).
 *
 * The DB is opened manually here (the widget host has no Hilt) with the same
 * migrations as [com.nedab.quizbit.data.QuizModule.provideDatabase].
 */
object WidgetUpdater {

    /** Custom broadcast to force a widget refresh (sent by the app after answers / on resume). */
    const val ACTION_UPDATE_WIDGET = "com.nedab.quizbit.action.UPDATE_WIDGET"

    suspend fun update(context: Context) {
        val appContext = context.applicationContext
        val db = Room.databaseBuilder(appContext, QuizDatabase::class.java, "quiz.db")
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
            .build()
        val due = try {
            db.quizDao().countDueQuestions()
        } finally {
            db.close()
        }
        val streak = SettingsRepository(appContext.settingsDataStore, appContext).streak.first()

        val views = RemoteViews(appContext.packageName, R.layout.widget_quizbit)
        views.setTextViewText(
            R.id.widget_due,
            if (due > 0) appContext.getString(R.string.widget_due, due)
            else appContext.getString(R.string.widget_empty),
        )
        views.setTextViewText(R.id.widget_streak, appContext.getString(R.string.widget_streak, streak))

        // tap anywhere on the widget opens the app
        val intent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            appContext, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        views.setOnClickPendingIntent(R.id.widget_root, pending)

        val manager = AppWidgetManager.getInstance(appContext)
        val ids = manager.getAppWidgetIds(ComponentName(appContext, QuizBitWidgetProvider::class.java))
        if (ids.isNotEmpty()) manager.updateAppWidget(ids, views)
    }
}
