package app.olauncher.helper

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import app.olauncher.MainActivity
import app.olauncher.R
import app.olauncher.data.AppLimits
import app.olauncher.data.Prefs
import app.olauncher.helper.usageStats.EventLogWrapper
import kotlin.math.max

/**
 * Notifications while a limited app is open: "10 min left" and "time is up".
 *
 * Opening a limited app from the launcher sets one alarm for it. When the alarm goes off the
 * real usage is read again: if the app is still open and it is time, the notification shows and
 * the next alarm is set. If the app was left, the chain stops until it is opened from the launcher
 * again. Nothing runs in between, the system wakes the launcher only at those moments.
 */
object AppLimitAlarms {

    private const val CHANNEL_ID = "app_limits"
    private const val EXTRA_PACKAGE = "package"
    private const val EXTRA_LABEL = "label"
    private const val EXTRA_ALARM = "alarm"

    // Screen locked while in the app: look again once the phone is in use, for up to 30 minutes
    private const val RECHECK_MS = 60_000L
    private const val RECHECK_FOR_MS = 30 * 60_000L

    /** Called right after a limited app is opened with [remainingMs] left today. */
    fun scheduleNext(context: Context, appPackage: String, appLabel: String, remainingMs: Long) {
        val (alarm, inMs) = AppLimits.nextAlarm(remainingMs) ?: return
        schedule(context, appPackage, appLabel, alarm, System.currentTimeMillis() + inMs, wakeUp = true)
    }

    // One alarm per app: setting a new one replaces the previous
    private fun schedule(
        context: Context,
        appPackage: String,
        appLabel: String,
        alarm: AppLimits.Alarm,
        atMillis: Long,
        wakeUp: Boolean,
    ) {
        val intent = Intent(context, AppLimitAlarmReceiver::class.java)
            .putExtra(EXTRA_PACKAGE, appPackage)
            .putExtra(EXTRA_LABEL, appLabel)
            .putExtra(EXTRA_ALARM, alarm.name)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            appPackage.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val type = if (wakeUp) AlarmManager.RTC_WAKEUP else AlarmManager.RTC
        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms())
                alarmManager.setExactAndAllowWhileIdle(type, atMillis, pendingIntent)
            else
                alarmManager.setAndAllowWhileIdle(type, atMillis, pendingIntent) // May come a few minutes late
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(type, atMillis, pendingIntent)
        }
    }

    /** Runs off the main thread, from [AppLimitAlarmReceiver]. */
    @RequiresApi(Build.VERSION_CODES.Q)
    fun onAlarm(context: Context, intent: Intent) {
        val appPackage = intent.getStringExtra(EXTRA_PACKAGE) ?: return
        val appLabel = intent.getStringExtra(EXTRA_LABEL) ?: return
        val alarm = intent.getStringExtra(EXTRA_ALARM)
            ?.let { name -> AppLimits.Alarm.entries.firstOrNull { it.name == name } } ?: return

        val prefs = Prefs(context)
        val limitMinutes = prefs.getAppLimitMinutes(appPackage)
        if (limitMinutes <= 0 || !context.appUsagePermissionGranted()) return // Limit removed meanwhile

        val now = System.currentTimeMillis()
        val startOfDay = now.convertEpochToMidnight()
        val usage = readUsage(context, appPackage, startOfDay, now)

        if (!usage.inForeground) {
            if (usage.wasLastApp && now - usage.lastSeen < RECHECK_FOR_MS)
                schedule(context, appPackage, appLabel, alarm, now + RECHECK_MS, wakeUp = false)
            return
        }

        val allowedMs = max(limitMinutes * 60_000L, prefs.getAppLimitBonus(appPackage, startOfDay))
        val remainingMs = allowedMs - usage.usedMs
        val due = AppLimits.dueNotification(alarm, remainingMs)
        if (due != null) notify(context, appPackage, appLabel, due, remainingMs)
        if (due != AppLimits.Alarm.END) scheduleNext(context, appPackage, appLabel, remainingMs)
    }

    private class Usage(val usedMs: Long, val inForeground: Boolean, val wasLastApp: Boolean, val lastSeen: Long)

    // Today's time in the app, including the session still open. The usage log only counts a
    // session once the app is left, so the open one is measured from the app's own events.
    @RequiresApi(Build.VERSION_CODES.Q)
    private fun readUsage(context: Context, appPackage: String, startOfDay: Long, now: Long): Usage {
        val eventLogWrapper = EventLogWrapper(context)
        val closedMs = eventLogWrapper
            .aggregateForegroundStats(eventLogWrapper.getForegroundStatsByTimestamps(startOfDay, now))
            .firstOrNull { it.applicationId == appPackage }?.timeUsed ?: 0L

        val usageStatsManager = context.getSystemService(UsageStatsManager::class.java)
        val events = usageStatsManager.queryEvents(startOfDay, now)
        val event = UsageEvents.Event()
        val resumedActivities = mutableSetOf<String?>()
        var openSince = 0L
        var lastSeen = 0L
        var lastResumedPackage: String? = null
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED) lastResumedPackage = event.packageName
            if (event.packageName != appPackage) continue
            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> {
                    if (resumedActivities.isEmpty()) openSince = event.timeStamp
                    resumedActivities.add(event.className)
                    lastSeen = event.timeStamp
                }

                UsageEvents.Event.ACTIVITY_PAUSED, UsageEvents.Event.ACTIVITY_STOPPED -> {
                    resumedActivities.remove(event.className)
                    lastSeen = event.timeStamp
                }
            }
        }

        val inForeground = resumedActivities.isNotEmpty()
        val openMs = if (inForeground) now - openSince else 0L
        return Usage(closedMs + openMs, inForeground, lastResumedPackage == appPackage, lastSeen)
    }

    @SuppressLint("MissingPermission") // Checked right before notifying
    private fun notify(context: Context, appPackage: String, appLabel: String, alarm: AppLimits.Alarm, remainingMs: Long) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        createChannel(context)

        val text = when (alarm) {
            AppLimits.Alarm.WARN ->
                context.getString(R.string.app_limit_remaining, AppLimits.formatRemaining(remainingMs), appLabel)

            AppLimits.Alarm.END -> context.getString(R.string.app_limit_time_up, appLabel)
        }
        // Tapping it goes to the home screen
        val openHome = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_timer)
            .setContentTitle(appLabel)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(openHome)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(appPackage.hashCode(), notification)
    }

    // High importance so it shows on top of the app in use
    private fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.app_limits),
            NotificationManager.IMPORTANCE_HIGH
        )
        context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
    }
}

/** Receives the limit alarms. Not exported: only this app's own alarms can reach it. */
class AppLimitAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        val pendingResult = goAsync()
        // Reading the usage log is slow, keep it off the main thread
        Thread {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
                    AppLimitAlarms.onAlarm(appContext, intent)
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                pendingResult.finish()
            }
        }.start()
    }
}
