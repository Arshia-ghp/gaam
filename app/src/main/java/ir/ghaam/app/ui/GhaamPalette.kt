package ir.ghaam.app.ui

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

private fun color(hex: String): Color = Color(android.graphics.Color.parseColor(hex))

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
    fun scheme(dark: Boolean) = if (dark) {
        darkColorScheme(
            primary = darkPrimary,
            onPrimary = color("#F8F5EC"),
            secondary = darkAccent,
            onSecondary = color("#10201B"),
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
            onPrimary = color("#FFFFFF"),
            secondary = lightAccent,
            onSecondary = color("#FFFFFF"),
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
            "forest", "جنگل و آلویی",
            color("#0A1511"), color("#19332E"), color("#2B5354"), color("#2B5354"), color("#894D58"), color("#F5F1E8"), color("#B8C8BF"),
            color("#F1F5F1"), color("#FFFFFF"), color("#E3ECE6"), color("#2B5354"), color("#774055"), color("#172A24"), color("#64766D"),
            listOf(color("#0A1511"), color("#19332E"), color("#2B5354"), color("#774055"), color("#894D58"))
        ),
        GhaamPalette(
            "emerald", "زمردی",
            color("#022C22"), color("#044635"), color("#065F46"), color("#10B981"), color("#6EE7B7"), color("#ECFDF5"), color("#A7DCC7"),
            color("#EFFAF5"), color("#FFFFFF"), color("#DDF5E8"), color("#065F46"), color("#10B981"), color("#103C2D"), color("#648577"),
            listOf(color("#022C22"), color("#065F46"), color("#10B981"), color("#6EE7B7"))
        ),
        GhaamPalette(
            "coffee", "قهوه‌ای و کرم",
            color("#2C1B12"), color("#493324"), color("#6F4E37"), color("#C9B39B"), color("#C9B39B"), color("#FAF6F0"), color("#D9C6B3"),
            color("#FAF6F0"), color("#FFFFFF"), color("#EEE2D4"), color("#6F4E37"), color("#C9B39B"), color("#2C1B12"), color("#806D5B"),
            listOf(color("#6F4E37"), color("#C9B39B"), color("#FAF6F0"), color("#2C1B12"))
        ),
        GhaamPalette(
            "gold", "سبز و طلایی",
            color("#05241F"), color("#0B5345"), color("#164F42"), color("#0B5345"), color("#DFB15B"), color("#F4F8F5"), color("#B9D2C7"),
            color("#F4F8F5"), color("#FFFFFF"), color("#E0EBE4"), color("#0B5345"), color("#DFB15B"), color("#142B24"), color("#667D70"),
            listOf(color("#0B5345"), color("#05241F"), color("#DFB15B"), color("#F4F8F5"))
        ),
        GhaamPalette(
            "clay", "خاکی و سفالی",
            color("#39251D"), color("#644B3C"), color("#A47764"), color("#CEA889"), color("#E4D1B9"), color("#F7E8DB"), color("#D8BFAE"),
            color("#F7E8DB"), color("#FFFBF7"), color("#E4D1B9"), color("#A47764"), color("#CEA889"), color("#39251D"), color("#856E5F"),
            listOf(color("#A47764"), color("#CEA889"), color("#E4D1B9"), color("#F7E8DB"))
        ),
        GhaamPalette(
            "sage", "سبز خزه‌ای",
            color("#1B2B26"), color("#304B42"), color("#43766C"), color("#B19470"), color("#76453B"), color("#F8FAE5"), color("#C2D0C1"),
            color("#F8FAE5"), color("#FFFFFF"), color("#E8EED8"), color("#43766C"), color("#B19470"), color("#28382D"), color("#77856F"),
            listOf(color("#43766C"), color("#76453B"), color("#B19470"), color("#F8FAE5"))
        )
    )

    fun find(id: String): GhaamPalette = all.firstOrNull { it.id == id } ?: all.first()
}
