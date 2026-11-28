package com.nedab.quizbit.ui.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Home-screen widget receiver: renders on system updates (APPWIDGET_UPDATE, placement,
 * 30-min refresh) and on [WidgetUpdater.ACTION_UPDATE_WIDGET] broadcasts from the app.
 * DB/DataStore access is suspend -> runs in goAsync-style coroutine, never on main.
 */
class QuizBitWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        refresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == WidgetUpdater.ACTION_UPDATE_WIDGET ||
            intent.action == AppWidgetManager.ACTION_APPWIDGET_UPDATE
        ) {
            refresh(context)
        }
    }

    private fun refresh(context: Context) {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope.launch { WidgetUpdater.update(context) }
    }
}
