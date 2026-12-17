package io.github.thomaswcode.notificationvibrator.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import io.github.thomaswcode.notificationvibrator.R
import io.github.thomaswcode.notificationvibrator.appContainer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * 1×1 home screen tile that turns every pattern this app plays on or off. The label shows the kill switch's state:
 * "On" means nothing vibrates. Other apps' own vibration, calls and alarms are not affected.
 */
class VibrationsOffWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val container = context.appContainer
        val pending = goAsync()
        container.appScope.launch {
            try {
                val off = container.settingsStore.settings.first().vibrationsOff
                appWidgetManager.updateAppWidget(appWidgetIds, buildViews(context, off))
            } finally {
                pending.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action != ACTION_TOGGLE) return
        val container = context.appContainer
        val pending = goAsync()
        container.appScope.launch {
            try {
                val off = container.settingsStore.toggleVibrationsOff()
                // AppContainer also reacts to the change; set both here so the tap takes effect before this receiver ends
                container.patternPlayer.blocked = off
                if (off) container.patternPlayer.cancel()
                updateAll(context, off)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_TOGGLE = "io.github.thomaswcode.notificationvibrator.action.TOGGLE_VIBRATIONS_OFF"

        /** Redraws every placed copy of the widget. */
        fun updateAll(context: Context, off: Boolean) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, VibrationsOffWidget::class.java))
            if (ids.isNotEmpty()) manager.updateAppWidget(ids, buildViews(context, off))
        }

        fun buildViews(context: Context, off: Boolean): RemoteViews {
            val state = context.getString(if (off) R.string.widget_state_on else R.string.widget_state_off)
            val toggle = PendingIntent.getBroadcast(
                context,
                0,
                Intent(context, VibrationsOffWidget::class.java).setAction(ACTION_TOGGLE),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            return RemoteViews(context.packageName, R.layout.widget_vibrations_off).apply {
                setTextViewText(R.id.widget_state, state)
                setInt(
                    R.id.widget_root,
                    "setBackgroundResource",
                    if (off) R.drawable.widget_background_on else R.drawable.widget_background,
                )
                setContentDescription(R.id.widget_root, context.getString(R.string.widget_content_description, state))
                setOnClickPendingIntent(R.id.widget_root, toggle)
            }
        }
    }
}
