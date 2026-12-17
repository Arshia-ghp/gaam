package ir.ghaam.app.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class JalaliDateUtilsTest {
    @Test
    fun convertsGregorianDateToPersianDate() {
        val epochDay = LocalDate.of(2026, 12, 17).toEpochDay()
        assertEquals(JalaliDate(1405, 9, 26), JalaliDateUtils.fromEpochDay(epochDay))
    }

    @Test
    fun convertsPersianDateBackToGregorianDate() {
        val epochDay = JalaliDateUtils.toEpochDay(JalaliDate(1405, 9, 26))
        assertEquals(LocalDate.of(2026, 12, 17).toEpochDay(), epochDay)
    }

    @Test
    fun handlesLeapAndNonLeapEsfand() {
        assertEquals(30, JalaliDateUtils.daysInMonth(JalaliMonth(1403, 12)))
        assertEquals(29, JalaliDateUtils.daysInMonth(JalaliMonth(1404, 12)))
    }

    @Test
    fun usesSaturdayAsFirstCalendarDay() {
        val firstOfFarvardin1405 = JalaliDateUtils.toEpochDay(JalaliDate(1405, 1, 1))
        assertEquals(0, JalaliDateUtils.firstDayOffset(JalaliMonth(1405, 1)))
        assertEquals("شنبه", JalaliDateUtils.weekdayName(firstOfFarvardin1405))
    }
}
