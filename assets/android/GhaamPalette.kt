package ir.ghaam.app.ui

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

private fun color(hex: String): Color {
    val digits = hex.removePrefix("#")
    require(digits.length == 6 || digits.length == 8) { "Expected #RRGGBB or #AARRGGBB, got: $hex" }
    val value = digits.toLong(16)
    val argb = if (digits.length == 6) (0xFF000000L or value) else value
    return Color(argb)
}

data class GhaamPalette(
    val id: String,
    val name: String,
    val darkBackground: Color,
    val darkSurface: Color,
    val darkCard: Color,
    val darkPrimary: Color,
    val darkAccent: Color,
    val darkText: Color,
    val darkMuted: Color,
    val lightBackground: Color,
    val lightSurface: Color,
    val lightCard: Color,
    val lightPrimary: Color,
    val lightAccent: Color,
    val lightText: Color,
    val lightMuted: Color,
    val samples: List<Color>
) {
    private fun readableContentColor(background: Color): Color {
        fun luminance(value: Color): Double {
            fun linear(channel: Float): Double = if (channel <= 0.04045f) {
                (channel / 12.92f).toDouble()
            } else {
                Math.pow(((channel + 0.055f) / 1.055f).toDouble(), 2.4)
            }
            return 0.2126 * linear(value.red) +
                0.7152 * linear(value.green) +
                0.0722 * linear(value.blue)
        }
        val backgroundLuminance = luminance(background)
        val darkContent = color("#17231D")
        val lightContent = color("#FFFFFF")
        val darkContrast = (backgroundLuminance + 0.05) / (luminance(darkContent) + 0.05)
        val lightContrast = 1.05 / (backgroundLuminance + 0.05)
        return if (darkContrast >= lightContrast) darkContent else lightContent
    }

    fun scheme(dark: Boolean) = if (dark) {
        darkColorScheme(
            primary = darkPrimary,
            onPrimary = readableContentColor(darkPrimary),
            secondary = darkAccent,
            onSecondary = readableContentColor(darkAccent),
            background = darkBackground,
            onBackground = darkText,
            surface = darkSurface,
            onSurface = darkText,
            surfaceVariant = darkCard,
            onSurfaceVariant = darkMuted,
            outline = darkMuted.copy(alpha = 0.45f),
            error = color("#F28B82")
        )
    } else {
        lightColorScheme(
            primary = lightPrimary,
            onPrimary = readableContentColor(lightPrimary),
            secondary = lightAccent,
            onSecondary = readableContentColor(lightAccent),
            background = lightBackground,
            onBackground = lightText,
            surface = lightSurface,
            onSurface = lightText,
            surfaceVariant = lightCard,
            onSurfaceVariant = lightMuted,
            outline = lightMuted.copy(alpha = 0.45f),
            error = color("#B3261E")
        )
    }

    fun background(dark: Boolean) = if (dark) darkBackground else lightBackground
    fun surface(dark: Boolean) = if (dark) darkSurface else lightSurface
    fun card(dark: Boolean) = if (dark) darkCard else lightCard
    fun accent(dark: Boolean) = if (dark) darkAccent else lightAccent
}

object GhaamPalettes {
    val all = listOf(
        GhaamPalette(
            "forest", "سرمه‌ای و برنز",
            color("#141D2B"), color("#202D40"), color("#2D3C52"), color("#8EA6C9"), color("#D6B77D"), color("#F2F4F8"), color("#C2CBD9"),
            color("#EDE8DD"), color("#F5F1E7"), color("#E3DCCC"), color("#4B607D"), color("#987344"), color("#332F28"), color("#615C54"),
            listOf(color("#141D2B"), color("#8EA6C9"), color("#D6B77D"), color("#E3DCCC"))
        ),
        GhaamPalette(
            "emerald", "سبز دریایی",
            color("#112521"), color("#193C35"), color("#28564B"), color("#63A28F"), color("#D0B77C"), color("#F0F6F2"), color("#B8CEC5"),
            color("#E9EFE8"), color("#F3F6EF"), color("#DBE6DD"), color("#39705E"), color("#927443"), color("#28382F"), color("#4F5D52"),
            listOf(color("#112521"), color("#63A28F"), color("#D0B77C"), color("#DBE6DD"))
        ),
        GhaamPalette(
            "coffee", "قهوه‌ای و کرم",
            color("#2C1B12"), color("#493324"), color("#6F4E37"), color("#C9B39B"), color("#C9B39B"), color("#FAF6F0"), color("#D9C6B3"),
            color("#EFE6DA"), color("#F6F0E7"), color("#E7DACB"), color("#735038"), color("#A77E4D"), color("#34281F"), color("#64564B"),
            listOf(color("#2C1B12"), color("#6F4E37"), color("#B99870"), color("#E7DACB"))
        ),
        GhaamPalette(
            "gold", "سبز و طلایی",
            color("#05241F"), color("#0B5345"), color("#164F42"), color("#0B5345"), color("#DFB15B"), color("#F4F8F5"), color("#B9D2C7"),
            color("#E9EDE1"), color("#F2F4EA"), color("#DCE4D4"), color("#355F4B"), color("#96713B"), color("#29382F"), color("#4F5D52"),
            listOf(color("#05241F"), color("#0B5345"), color("#DFB15B"), color("#DCE4D4"))
        ),
        GhaamPalette(
            "clay", "رز خاکی",
            color("#261D22"), color("#3B2B34"), color("#523B45"), color("#C88FA2"), color("#D6B58B"), color("#F7EFF2"), color("#D6C1C9"),
            color("#F1E7E5"), color("#F8F0ED"), color("#E8D8D8"), color("#965B6B"), color("#9A754E"), color("#3A2B2B"), color("#6A575B"),
            listOf(color("#261D22"), color("#C88FA2"), color("#D6B58B"), color("#E8D8D8"))
        ),
        GhaamPalette(
            "sage", "سبز خزه‌ای",
            color("#1B2B26"), color("#304B42"), color("#43766C"), color("#B19470"), color("#76453B"), color("#F8FAE5"), color("#C2D0C1"),
            color("#E9E9DD"), color("#F2F1E5"), color("#DBE0D0"), color("#526C5C"), color("#94774D"), color("#2D382F"), color("#586458"),
            listOf(color("#1B2B26"), color("#43766C"), color("#B19470"), color("#DBE0D0"))
        ),
        GhaamPalette(
            "paper", "کاغذی و سرمه‌ای",
            color("#1D2530"), color("#293648"), color("#3A4B5D"), color("#93A8BB"), color("#D5B98C"), color("#F4F2EB"), color("#C3CED8"),
            color("#E9E6DC"), color("#F2EFE5"), color("#DEDCD2"), color("#526779"), color("#94764D"), color("#2B333A"), color("#5A626A"),
            listOf(color("#1D2530"), color("#526779"), color("#D5B98C"), color("#DEDCD2"))
        ),
        GhaamPalette(
            "lavender", "یاسی و خاکستری",
            color("#231E2B"), color("#342A3E"), color("#4A3A54"), color("#B89BC9"), color("#D4A8A0"), color("#F6F0F7"), color("#D0C2D6"),
            color("#ECE5EE"), color("#F4EFF5"), color("#E3D9E9"), color("#765F90"), color("#956C78"), color("#342A3C"), color("#655B6C"),
            listOf(color("#231E2B"), color("#B89BC9"), color("#D4A8A0"), color("#E3D9E9"))
        ),
        GhaamPalette(
            "blue", "آبی مه‌آلود",
            color("#13232E"), color("#1D3544"), color("#2A4A5C"), color("#79ADC0"), color("#D5AD73"), color("#F0F6F8"), color("#B7CBD2"),
            color("#E7EEF0"), color("#F1F4F3"), color("#D9E4E6"), color("#3F7185"), color("#826FA3"), color("#293640"), color("#4D6571"),
            listOf(color("#13232E"), color("#79ADC0"), color("#D5AD73"), color("#D9E4E6"))
        ),
        GhaamPalette(
            "monochrome", "سیاه‌وسفید مات",
            color("#111214"), color("#1B1C1F"), color("#25272B"), color("#D7DADF"), color("#AEB4BD"), color("#F2F3F4"), color("#BFC3CA"),
            color("#EAE9E4"), color("#F1F0EA"), color("#D9D8D1"), color("#45484E"), color("#77736B"), color("#292A2D"), color("#575960"),
            listOf(color("#111214"), color("#25272B"), color("#AEB4BD"), color("#D9D8D1"))
        ),
        GhaamPalette(
            "pastel-lilac", "یاسی و نعنایی",
            color("#211D2B"), color("#2B2638"), color("#383246"), color("#D0B8F0"), color("#A9DCCB"), color("#F5F0FA"), color("#C8BDCE"),
            color("#EEE9F2"), color("#F5F1F7"), color("#E4DCEB"), color("#765F90"), color("#518272"), color("#332B3B"), color("#655D6D"),
            listOf(color("#D0B8F0"), color("#A9DCCB"), color("#E4DCEB"), color("#518272"))
        ),
        GhaamPalette(
            "pastel-peach", "هلویی و رز",
            color("#2B2023"), color("#392A2E"), color("#4B363B"), color("#F0B9B2"), color("#EDC99F"), color("#FFF3F0"), color("#D9C3C3"),
            color("#F0E6E1"), color("#F7EFEA"), color("#E8D9D1"), color("#965A66"), color("#9A754E"), color("#3A2B2B"), color("#6A575B"),
            listOf(color("#F0B9B2"), color("#EDC99F"), color("#E8D9D1"), color("#965A66"))
        ),
        GhaamPalette(
            "pastel-sky", "آبی آسمانی",
            color("#19252E"), color("#223641"), color("#2D4756"), color("#A7D8EA"), color("#CDBCEB"), color("#F0F8FB"), color("#BBD0D7"),
            color("#E5EDF0"), color("#F0F4F3"), color("#D7E3E7"), color("#3F7185"), color("#78669D"), color("#293640"), color("#4D6571"),
            listOf(color("#A7D8EA"), color("#CDBCEB"), color("#D7E3E7"), color("#3F7185"))
        ),
        GhaamPalette(
            "pastel-sage", "مریم‌گلی و لیمویی",
            color("#202A22"), color("#2C3A30"), color("#3A4B3D"), color("#BBDDB6"), color("#E8D59A"), color("#F4F8EF"), color("#C1CEBF"),
            color("#E7EAE0"), color("#F1F2E9"), color("#DCE2D4"), color("#506E59"), color("#89713E"), color("#2D3A30"), color("#536156"),
            listOf(color("#BBDDB6"), color("#E8D59A"), color("#DCE2D4"), color("#506E59"))
        )
    )

    fun find(id: String): GhaamPalette = all.firstOrNull { it.id == id } ?: all.first()
}
