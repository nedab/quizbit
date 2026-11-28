package com.example.android_app_test_v1.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

/** Tests für die Erinnerungs-Zeitlogik (wann ist der nächste Alarm). */
class ReminderSchedulerTest {

    private fun at(hour: Int, minute: Int = 0): Long {
        val c = Calendar.getInstance()
        c.set(Calendar.HOUR_OF_DAY, hour)
        c.set(Calendar.MINUTE, minute)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    @Test
    fun `vor 18 Uhr liegt der naechste Alarm heute um 18`() {
        val next = ReminderScheduler.nextReminderMillis(at(10, 0), hour = 18)
        val c = Calendar.getInstance().apply { timeInMillis = next }
        assertEquals(18, c.get(Calendar.HOUR_OF_DAY))
        assertTrue(next > at(10, 0))
    }

    @Test
    fun `nach 18 Uhr liegt der naechste Alarm morgen um 18`() {
        val now = at(20, 0)
        val next = ReminderScheduler.nextReminderMillis(now, hour = 18)
        val c = Calendar.getInstance().apply { timeInMillis = next }
        assertEquals(18, c.get(Calendar.HOUR_OF_DAY))
        assertTrue(next > now)
        assertTrue(next - now <= 24L * 3600_000) // spätestens morgen
    }
}
