package app.olauncher.data

import kotlin.math.max

/**
 * Daily per-app time limits. Everything is decided on the device from the system's own
 * usage log, nothing leaves the phone.
 */
object AppLimits {

    /** Limits offered in settings, in minutes. */
    val DURATIONS_MINUTES = intArrayOf(15, 30, 45, 60, 90, 120)

    /** A limit freshly added from the app picker starts here until a duration is chosen. */
    const val DEFAULT_MINUTES = 30

    /** Opening an app with less than this left shows how much is left. */
    const val WARN_BEFORE_MS = 10 * 60_000L

    /** Extra time granted by "5 more min" on the limit screen. */
    const val BONUS_MS = 5 * 60_000L

    /** Seconds the "5 more min" button stays disabled. */
    const val BONUS_WAIT_SECONDS = 10

    /** Margin for alarms firing a little early or late. */
    const val ALARM_SLACK_MS = 30_000L

    /** Notifications while a limited app is open: 10 minutes left, then time is up. */
    enum class Alarm { WARN, END }

    /**
     * Next alarm for [remainingMs] of continuous use: the 10 minute warning, or the end when
     * that has already passed. Returns the alarm and how long from now it is due.
     */
    fun nextAlarm(remainingMs: Long): Pair<Alarm, Long>? = when {
        remainingMs > WARN_BEFORE_MS + ALARM_SLACK_MS -> Alarm.WARN to remainingMs - WARN_BEFORE_MS
        remainingMs > ALARM_SLACK_MS -> Alarm.END to remainingMs
        else -> null
    }

    /**
     * When an [alarm] fires with [remainingMs] actually left: the notification to show now,
     * or null when the app was not used the whole time and it is not due yet.
     */
    fun dueNotification(alarm: Alarm, remainingMs: Long): Alarm? = when {
        remainingMs <= ALARM_SLACK_MS -> Alarm.END
        alarm == Alarm.WARN && remainingMs <= WARN_BEFORE_MS + ALARM_SLACK_MS -> Alarm.WARN
        else -> null
    }

    sealed interface Check {
        /** Plenty of time left: open the app. */
        data object Allowed : Check

        /** Open the app, but say how much is left. */
        data class Warn(val remainingMs: Long) : Check

        /** Out of time: show the limit screen instead of opening the app. */
        data class Exceeded(val usedMs: Long, val limitMs: Long) : Check
    }

    /**
     * @param usedMs time the app has been in the foreground today
     * @param limitMs the daily limit
     * @param bonusAllowedMs today's total allowance after "5 more min", 0 when none was granted
     */
    fun check(usedMs: Long, limitMs: Long, bonusAllowedMs: Long = 0L): Check {
        val allowedMs = max(limitMs, bonusAllowedMs)
        val remainingMs = allowedMs - usedMs
        return when {
            remainingMs <= 0 -> Check.Exceeded(usedMs, limitMs)
            remainingMs < WARN_BEFORE_MS -> Check.Warn(remainingMs)
            else -> Check.Allowed
        }
    }

    /** "15 min", "1h", "1h30". */
    fun formatMinutes(minutes: Long): String = when {
        minutes < 60 -> "$minutes min"
        minutes % 60 == 0L -> "${minutes / 60}h"
        else -> String.format(java.util.Locale.ROOT, "%dh%02d", minutes / 60, minutes % 60)
    }

    /** Compact form for the app drawer: "32m", "1h", "1h05". */
    fun formatCompact(ms: Long): String {
        val minutes = ms / 60_000
        return when {
            minutes < 60 -> "${minutes}m"
            minutes % 60 == 0L -> "${minutes / 60}h"
            else -> String.format(java.util.Locale.ROOT, "%dh%02d", minutes / 60, minutes % 60)
        }
    }

    /** Time used, rounded down to whole minutes. */
    fun formatUsed(ms: Long): String = formatMinutes(ms / 60_000)

    /** Time left, rounded up so "less than a minute" still reads as 1 min. */
    fun formatRemaining(ms: Long): String = formatMinutes(max(1L, (ms + 59_999) / 60_000))
}
