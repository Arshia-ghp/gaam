package ir.ghaam.app.ui

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GhaamPaletteAccessibilityTest {
    private fun luminance(color: Color): Double {
        fun linear(channel: Float): Double = if (channel <= 0.04045f) {
            (channel / 12.92f).toDouble()
        } else {
            Math.pow(((channel + 0.055f) / 1.055f).toDouble(), 2.4)
        }
        return 0.2126 * linear(color.red) +
            0.7152 * linear(color.green) +
            0.0722 * linear(color.blue)
    }

    private fun contrast(foreground: Color, background: Color): Double {
        val values = listOf(luminance(foreground), luminance(background)).sortedDescending()
        return (values[0] + 0.05) / (values[1] + 0.05)
    }

    @Test
    fun includesNineExistingAndFiveNewPalettes() {
        assertEquals(14, GhaamPalettes.all.size)
        assertTrue(GhaamPalettes.all.any { it.id == "monochrome" })
        assertEquals(4, GhaamPalettes.all.count { it.id.startsWith("pastel-") })
    }

    @Test
    fun lightSurfacesAvoidPureWhite() {
        GhaamPalettes.all.forEach { palette ->
            assertFalse("${palette.id} background must not be pure white", palette.lightBackground == Color.White)
            assertFalse("${palette.id} surface must not be pure white", palette.lightSurface == Color.White)
            assertFalse("${palette.id} card must not be pure white", palette.lightCard == Color.White)
        }
    }

    @Test
    fun lightTextAndMutedTextRemainReadable() {
        GhaamPalettes.all.forEach { palette ->
            listOf(palette.lightBackground, palette.lightSurface, palette.lightCard).forEach { surface ->
                assertTrue(
                    "${palette.id} primary text contrast is too low",
                    contrast(palette.lightText, surface) >= 4.5
                )
                assertTrue(
                    "${palette.id} secondary text contrast is too low",
                    contrast(palette.lightMuted, surface) >= 4.5
                )
            }
        }
    }

    @Test
    fun monochromeDarkThemeUsesMatteNearBlack() {
        val palette = GhaamPalettes.find("monochrome")
        assertEquals(Color(0xFF111214), palette.darkBackground)
        assertEquals(Color(0xFF1B1C1F), palette.darkSurface)
        assertEquals(Color(0xFF25272B), palette.darkCard)
    }
}
