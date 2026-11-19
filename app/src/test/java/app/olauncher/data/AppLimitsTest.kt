package app.olauncher.data

import org.junit.Assert.assertEquals
import org.junit.Test

class AppLimitsTest {
    private val min = 60_000L

    @Test
    fun `plenty of time left opens the app`() {
        assertEquals(AppLimits.Check.Allowed, AppLimits.check(usedMs = 5 * min, limitMs = 30 * min))
    }

    @Test
    fun `less than 10 minutes left warns with the time left`() {
        assertEquals(AppLimits.Check.Warn(8 * min), AppLimits.check(usedMs = 22 * min, limitMs = 30 * min))
    }

    @Test
    fun `exactly 10 minutes left does not warn yet`() {
        assertEquals(AppLimits.Check.Allowed, AppLimits.check(usedMs = 20 * min, limitMs = 30 * min))
    }

    @Test
    fun `reaching the limit blocks`() {
        assertEquals(
            AppLimits.Check.Exceeded(30 * min, 30 * min),
            AppLimits.check(usedMs = 30 * min, limitMs = 30 * min)
        )
    }

    @Test
    fun `5 more min lets the app open again until it runs out`() {
        val bonus = 34 * min + AppLimits.BONUS_MS
        assertEquals(AppLimits.Check.Warn(5 * min), AppLimits.check(34 * min, 30 * min, bonus))
        assertEquals(AppLimits.Check.Exceeded(39 * min, 30 * min), AppLimits.check(39 * min, 30 * min, bonus))
    }

    @Test
    fun `with time to spare the next alarm is the 10 minute warning`() {
        assertEquals(AppLimits.Alarm.WARN to 15 * min, AppLimits.nextAlarm(25 * min))
    }

    @Test
    fun `with less than 10 minutes left the next alarm is the end`() {
        assertEquals(AppLimits.Alarm.END to 8 * min, AppLimits.nextAlarm(8 * min))
        assertEquals(AppLimits.Alarm.END to 5 * min, AppLimits.nextAlarm(AppLimits.BONUS_MS))
    }

    @Test
    fun `no alarm when time is already up`() {
        assertEquals(null, AppLimits.nextAlarm(10_000))
    }

    @Test
    fun `warning fires when about 10 minutes are left`() {
        assertEquals(AppLimits.Alarm.WARN, AppLimits.dueNotification(AppLimits.Alarm.WARN, 10 * min + 5_000))
    }

    @Test
    fun `warning is not shown when the app was not used the whole time`() {
        assertEquals(null, AppLimits.dueNotification(AppLimits.Alarm.WARN, 14 * min))
    }

    @Test
    fun `end fires when time is up, also from a late warning`() {
        assertEquals(AppLimits.Alarm.END, AppLimits.dueNotification(AppLimits.Alarm.END, 0))
        assertEquals(AppLimits.Alarm.END, AppLimits.dueNotification(AppLimits.Alarm.WARN, -min))
    }

    @Test
    fun `end waits while time is still left`() {
        assertEquals(null, AppLimits.dueNotification(AppLimits.Alarm.END, 3 * min))
    }

    @Test
    fun `durations read naturally`() {
        assertEquals("15 min", AppLimits.formatMinutes(15))
        assertEquals("1h", AppLimits.formatMinutes(60))
        assertEquals("1h30", AppLimits.formatMinutes(90))
        assertEquals("2h", AppLimits.formatMinutes(120))
    }

    @Test
    fun `drawer usage is compact`() {
        assertEquals("32m", AppLimits.formatCompact(32 * min + 59_000))
        assertEquals("1h", AppLimits.formatCompact(60 * min))
        assertEquals("1h05", AppLimits.formatCompact(65 * min))
    }

    @Test
    fun `time left rounds up so the last seconds still read as 1 min`() {
        assertEquals("1 min", AppLimits.formatRemaining(10_000))
        assertEquals("8 min", AppLimits.formatRemaining(7 * min + 1))
    }
}
