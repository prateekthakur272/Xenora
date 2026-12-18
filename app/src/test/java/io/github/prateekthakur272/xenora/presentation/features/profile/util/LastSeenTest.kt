package io.github.prateekthakur272.xenora.presentation.features.profile.util

import io.github.prateekthakur272.xenora.domain.model.UserStatus
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LastSeenTest {
    private fun at(daysAgo: Int, hour: Int = 14, minute: Int = 5) = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, -daysAgo); set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, minute)
    }

    private fun seconds(c: Calendar) = (c.timeInMillis / 1000).toInt()

    @Test fun fuzzyStatusesReadNaturally() {
        assertEquals("online", lastSeenText(UserStatus.Online))
        assertEquals("last seen recently", lastSeenText(UserStatus.Recently))
        assertEquals("last seen within a week", lastSeenText(UserStatus.LastWeek))
        assertEquals("last seen within a month", lastSeenText(UserStatus.LastMonth))
        assertEquals("last seen a long time ago", lastSeenText(UserStatus.LongAgo))
    }

    @Test fun exactTimesAreRelativeToToday() {
        val noon = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 12) }
        assertEquals("last seen today at 14:05", lastSeenText(UserStatus.Offline(seconds(at(0))), noon))
        assertEquals("last seen yesterday at 14:05", lastSeenText(UserStatus.Offline(seconds(at(1))), noon))
        val older = lastSeenText(UserStatus.Offline(seconds(at(3))), noon)
        assertTrue(older.startsWith("last seen "))
        assertFalse(older.contains("today") || older.contains("yesterday"))
    }
}
