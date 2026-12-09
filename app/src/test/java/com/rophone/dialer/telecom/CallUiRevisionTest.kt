package com.rophone.dialer.telecom

import org.junit.Assert.assertEquals
import org.junit.Test

class CallUiRevisionTest {
    @Test
    fun everyCallCallbackPublishesANewRevision() {
        val revision = CallUiRevision()
        assertEquals(0L, revision.updates.value)

        revision.notifyChanged()
        assertEquals(1L, revision.updates.value)

        revision.notifyChanged()
        assertEquals(2L, revision.updates.value)
    }
}
