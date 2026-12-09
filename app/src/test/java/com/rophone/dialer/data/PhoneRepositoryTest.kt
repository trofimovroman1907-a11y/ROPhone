package com.rophone.dialer.data

import org.junit.Assert.assertEquals
import org.junit.Test

class PhoneRepositoryTest {
    @Test
    fun normalizePhoneNumberKeepsDigitsAndLeadingPlusCharacters() {
        assertEquals("+358401234567", PhoneRepository.normalizePhoneNumber("+358 (40) 123-4567"))
    }

    @Test
    fun normalizePhoneNumberRemovesFormatting() {
        assertEquals("00441234567890", PhoneRepository.normalizePhoneNumber("00 44 123 456 7890"))
    }
}
