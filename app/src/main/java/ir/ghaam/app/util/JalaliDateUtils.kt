package ir.ghaam.app.util

import java.time.LocalDate

/**
 * Persian (Jalaali) calendar conversion using the well-tested break-year algorithm.
 * The supported range covers modern Persian dates and the full range used by the app.
 */
data class JalaliDate(val year: Int, val month: Int, val day: Int)
data class JalaliMonth(val year: Int, val month: Int)

object JalaliDateUtils {
    private val breaks = intArrayOf(
        -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181,
        1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178
    )

    private val months = listOf(
        "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
    )
    private val weekdays = listOf(
        "شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه"
    )

    // Kotlin's Int division and remainder intentionally truncate toward zero,
    // matching the arithmetic used by the Jalaali break-year algorithm.
    private fun div(a: Int, b: Int): Int = a / b
    private fun mod(a: Int, b: Int): Int = a % b

    private data class JalCalResult(val leap: Int, val gregorianYear: Int, val marchDay: Int)
    private data class GregorianDate(val year: Int, val month: Int, val day: Int)

    private fun jalCal(jalaaliYear: Int): JalCalResult {
        val bl = breaks.size
        val gy = jalaaliYear + 621
        var leapJ = -14
        var jp = breaks[0]
        var jump = 0

        require(jalaaliYear >= breaks.first() && jalaaliYear < breaks.last()) {
            "Persian calendar year is outside the supported range."
        }

        for (i in 1 until bl) {
            val jm = breaks[i]
            jump = jm - jp
            if (jalaaliYear < jm) break
            leapJ += div(jump, 33) * 8 + div(mod(jump, 33), 4)
            jp = jm
        }

        var n = jalaaliYear - jp
        leapJ += div(n, 33) * 8 + div(mod(n, 33) + 3, 4)
        if (mod(jump, 33) == 4 && jump - n == 4) leapJ++

        val leapG = div(gy, 4) - div((div(gy, 100) + 1) * 3, 4) - 150
        val march = 20 + leapJ - leapG

        if (jump - n < 6) {
            n = n - jump + div(jump + 4, 33) * 33
        }
        var leap = mod(mod(n + 1, 33) - 1, 4)
        if (leap == -1) leap = 4

        return JalCalResult(leap = leap, gregorianYear = gy, marchDay = march)
    }

    private fun isLeapYear(year: Int): Boolean = jalCal(year).leap == 0

    private fun jalaliToJulianDay(year: Int, month: Int, day: Int): Int {
        require(year in -61 until 3178) { "Persian year is outside the supported range." }
        require(month in 1..12) { "Persian month must be between 1 and 12." }
        require(day in 1..daysInMonth(JalaliMonth(year, month))) { "Invalid Persian day." }
        val result = jalCal(year)
        return gregorianToJulianDay(result.gregorianYear, 3, result.marchDay) +
            (month - 1) * 31 - div(month, 7) * (month - 7) + day - 1
    }

    private fun julianDayToJalali(jdn: Int): JalaliDate {
        val gregorian = julianDayToGregorian(jdn)
        var jy = gregorian.year - 621
        val result = jalCal(jy)
        val firstFarvardin = gregorianToJulianDay(gregorian.year, 3, result.marchDay)
        var k = jdn - firstFarvardin

        if (k >= 0) {
            if (k <= 185) {
                val jm = 1 + div(k, 31)
                val jd = mod(k, 31) + 1
                return JalaliDate(jy, jm, jd)
            }
            k -= 186
        } else {
            jy -= 1
            k += 179
            if (result.leap == 1) k += 1
        }

        val jm = 7 + div(k, 30)
        val jd = mod(k, 30) + 1
        return JalaliDate(jy, jm, jd)
    }

    private fun gregorianToJulianDay(year: Int, month: Int, day: Int): Int {
        var value = div(
            (year + div(month - 8, 6) + 100100) * 1461,
            4
        ) + div(153 * mod(month + 9, 12) + 2, 5) + day - 34840408
        value = value - div(div(year + 100100 + div(month - 8, 6), 100) * 3, 4) + 752
        return value
    }

    private fun julianDayToGregorian(jdn: Int): GregorianDate {
        var j = 4 * jdn + 139361631
        j = j + div(div(4 * jdn + 183187720, 146097) * 3, 4) * 4 - 3908
        val i = div(mod(j, 1461), 4) * 5 + 308
        val gd = div(mod(i, 153), 5) + 1
        val gm = mod(div(i, 153), 12) + 1
        val gy = div(j, 1461) - 100100 + div(8 - gm, 6)
        return GregorianDate(gy, gm, gd)
    }

    fun fromEpochDay(epochDay: Long): JalaliDate {
        val date = LocalDate.ofEpochDay(epochDay)
        val jdn = gregorianToJulianDay(date.year, date.monthValue, date.dayOfMonth)
        return julianDayToJalali(jdn)
    }

    fun toEpochDay(date: JalaliDate): Long {
        val jdn = jalaliToJulianDay(date.year, date.month, date.day)
        val gregorian = julianDayToGregorian(jdn)
        return LocalDate.of(gregorian.year, gregorian.month, gregorian.day).toEpochDay()
    }

    fun monthName(month: Int): String = months[(month - 1).coerceIn(0, 11)]

    fun weekdayName(epochDay: Long): String {
        // java.time: Monday=1 ... Sunday=7. Persian week begins on Saturday.
        val index = (LocalDate.ofEpochDay(epochDay).dayOfWeek.value + 1) % 7
        return weekdays[index]
    }

    fun fullDate(epochDay: Long): String {
        val date = fromEpochDay(epochDay)
        return "${weekdayName(epochDay)} ${date.day.toPersianDigits()} ${monthName(date.month)} ${date.year.toPersianDigits()}"
    }

    fun monthTitle(month: JalaliMonth): String = "${monthName(month.month)} ${month.year.toPersianDigits()}"

    fun daysInMonth(month: JalaliMonth): Int = when {
        month.month in 1..6 -> 31
        month.month in 7..11 -> 30
        month.month == 12 && isLeapYear(month.year) -> 30
        month.month == 12 -> 29
        else -> 0
    }

    /** Column offset for a Saturday-first calendar: Saturday=0 ... Friday=6. */
    fun firstDayOffset(month: JalaliMonth): Int {
        val firstDay = toEpochDay(JalaliDate(month.year, month.month, 1))
        return (LocalDate.ofEpochDay(firstDay).dayOfWeek.value + 1) % 7
    }

    fun shiftMonth(month: JalaliMonth, delta: Int): JalaliMonth {
        val absolute = month.year * 12 + (month.month - 1) + delta
        val year = Math.floorDiv(absolute, 12)
        val monthIndex = Math.floorMod(absolute, 12)
        return JalaliMonth(year, monthIndex + 1)
    }

    fun monthOf(epochDay: Long): JalaliMonth {
        val date = fromEpochDay(epochDay)
        return JalaliMonth(date.year, date.month)
    }
}
