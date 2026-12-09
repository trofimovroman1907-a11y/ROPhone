package com.rophone.dialer.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class CallDurationFormatterTest {
    @Test
    fun formatsShortAndLongCallDurations() {
        assertEquals("00:00", formatCallDuration(0L))
        assertEquals("00:24", formatCallDuration(24_000L))
        assertEquals("01:02:03", formatCallDuration(3_723_000L))
    }

    @Test
    fun clampsNegativeDurationsToZero() {
        assertEquals("00:00", formatCallDuration(-500L))
    }
}
