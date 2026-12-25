package dev.dimension.flare.data.datasource.bluesky

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class KagariMarkReadAtTest {
    private val now = Instant.parse("2026-12-26T00:00:00Z")

    @Test
    fun slowDeviceClockStillMarksTheNewestNotification() {
        assertEquals(now + 1.milliseconds, kagariMarkReadAt(newestAt = now, requestedAt = now - 20.minutes))
    }

    @Test
    fun notificationsArrivingAroundTheRequestStayUnread() {
        assertEquals(now - 10.seconds, kagariMarkReadAt(newestAt = now - 5.minutes, requestedAt = now))
        assertEquals(now - 10.seconds, kagariMarkReadAt(newestAt = null, requestedAt = now))
    }
}
