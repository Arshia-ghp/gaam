package ir.ghaam.app.util

private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

fun String.toPersianDigits(): String = buildString(length) {
    this@toPersianDigits.forEach { ch ->
        append(if (ch in '0'..'9') persianDigits[ch - '0'] else ch)
    }
}

fun Int.toPersianDigits(): String = toString().toPersianDigits()

fun formatMinutes(minutes: Int): String {
    val safe = minutes.coerceAtLeast(0)
    val hours = safe / 60
    val mins = safe % 60
    return when {
        hours == 0 -> "${mins.toPersianDigits()} دقیقه"
        mins == 0 -> "${hours.toPersianDigits()} ساعت"
        else -> "${hours.toPersianDigits()} ساعت و ${mins.toPersianDigits()} دقیقه"
    }
}

fun formatClock(totalMinutes: Int): String {
    val safe = totalMinutes.coerceIn(0, 1439)
    val hour = safe / 60
    val minute = safe % 60
    return String.format(java.util.Locale.ROOT, "%02d:%02d", hour, minute).toPersianDigits()
}


/** Converts Persian and Arabic-Indic numerals to ASCII digits before numeric parsing. */
fun String.toAsciiDigits(): String = buildString(length) {
    this@toAsciiDigits.forEach { ch ->
        val ascii = when (ch) {
            in '۰'..'۹' -> '0' + (ch - '۰')
            in '٠'..'٩' -> '0' + (ch - '٠')
            else -> ch
        }
        append(ascii)
    }
}
