package com.vorticis.launcher.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.widget.RemoteViews
import com.vorticis.launcher.LauncherActivity
import com.vorticis.launcher.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * AppWidgetProvider nativo exportado pelo Vorticis Launcher para o sistema Android:
 * Permite adicionar o widget "Vorticis Relógio & Atalho" também pelo seletor de widgets do Android/One UI.
 */
class VorticisClockWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_vorticis_clock)
            val locale = Locale("pt", "BR")
            val dateStr = SimpleDateFormat("EEE, d 'de' MMM", locale)
                .format(Date())
                .replaceFirstChar { it.uppercase(locale) }

            val batteryPct = runCatching {
                val i = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                val lvl = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, 100) ?: 100
                val scl = i?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
                ((lvl * 100f) / scl.coerceAtLeast(1)).toInt()
            }.getOrDefault(100)

            views.setTextViewText(R.id.widget_date_battery, "$dateStr • Bateria $batteryPct%")

            val openSettingsIntent = Intent(context, LauncherActivity::class.java).apply {
                putExtra(LauncherActivity.EXTRA_OPEN_SETTINGS, true)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                201,
                openSettingsIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_settings_btn, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
