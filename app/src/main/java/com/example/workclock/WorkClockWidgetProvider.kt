package com.example.workclock

import android.app.PendingIntent
import android.app.admin.DevicePolicyManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class WorkClockWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_secret_clock)
            views.setOnClickPendingIntent(R.id.clock_hour, makePendingIntent(context, ACTION_TAP_HOUR, 1))
            views.setOnClickPendingIntent(R.id.clock_minute, makePendingIntent(context, ACTION_TAP_MINUTE, 2))
            views.setOnClickPendingIntent(R.id.clock_date, makePendingIntent(context, ACTION_TAP_DATE, 3))
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)

        val tapped = when (intent.action) {
            ACTION_TAP_HOUR -> "H"
            ACTION_TAP_MINUTE -> "M"
            ACTION_TAP_DATE -> "D"
            else -> return
        }

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val lastTime = prefs.getLong(KEY_START_TIME, 0L)
        val currentSeq = if (now - lastTime > 4000L) "" else prefs.getString(KEY_SEQ, "") ?: ""

        val nextSeq = currentSeq + tapped

        when {
            nextSeq == "HMDH" -> {
                prefs.edit().remove(KEY_SEQ).remove(KEY_START_TIME).apply()
                onSecretUnlocked(context)
            }
            "HMDH".startsWith(nextSeq) -> {
                val startTime = if (currentSeq.isEmpty()) now else lastTime
                prefs.edit()
                    .putString(KEY_SEQ, nextSeq)
                    .putLong(KEY_START_TIME, startTime)
                    .apply()
            }
            else -> {
                if (tapped == "H") {
                    prefs.edit()
                        .putString(KEY_SEQ, "H")
                        .putLong(KEY_START_TIME, now)
                        .apply()
                } else {
                    prefs.edit().remove(KEY_SEQ).remove(KEY_START_TIME).apply()
                }
            }
        }
    }

    private fun onSecretUnlocked(context: Context) {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val adminComponent = ComponentName(context, WorkAdminReceiver::class.java)

        if (dpm.isProfileOwnerApp(context.packageName)) {
            val prefs = context.getSharedPreferences("work_clock_prefs", Context.MODE_PRIVATE)
            val nextHidden = !prefs.getBoolean("hidden_state", false)
            TARGET_PACKAGES.forEach { pkg ->
                try {
                    dpm.setApplicationHidden(adminComponent, pkg, nextHidden)
                } catch (_: Exception) {
                }
            }
            prefs.edit().putBoolean("hidden_state", nextHidden).apply()
        } else {
            val launch = Intent(context, SetupActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(launch)
        }
    }

    private fun makePendingIntent(context: Context, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, WorkClockWidgetProvider::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        private const val ACTION_TAP_HOUR = "com.example.workclock.TAP_HOUR"
        private const val ACTION_TAP_MINUTE = "com.example.workclock.TAP_MINUTE"
        private const val ACTION_TAP_DATE = "com.example.workclock.TAP_DATE"
        private const val PREFS_NAME = "secret_clock_prefs"
        private const val KEY_SEQ = "tap_seq"
        private const val KEY_START_TIME = "seq_start_time"

        // Add the exact package names of apps inside your Work Profile to hide/show
        val TARGET_PACKAGES = listOf(
            "com.example.targetapp"
        )
    }
}
