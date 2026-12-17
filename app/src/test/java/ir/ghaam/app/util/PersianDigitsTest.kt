package ir.ghaam.app.util

import org.junit.Assert.assertEquals
import org.junit.Test

class PersianDigitsTest {
    @Test
    fun convertsPersianAndArabicIndicDigitsBeforeParsing() {
        assertEquals("40", "۴۰".toAsciiDigits())
        assertEquals("42", "٤٢".toAsciiDigits())
    }

    @Test
    fun formatsClockUsingPersianDigits() {
        assertEquals("۱۶:۰۵", formatClock(16 * 60 + 5))
    }
}
