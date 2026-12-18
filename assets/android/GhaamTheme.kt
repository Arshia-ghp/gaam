package ir.ghaam.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import ir.ghaam.app.R

private val GhaamVazirmatn = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_semibold, FontWeight.SemiBold),
    Font(R.font.vazirmatn_bold, FontWeight.Bold)
)

private val GhaamTypography = Typography().let { base ->
    base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = GhaamVazirmatn),
        displayMedium = base.displayMedium.copy(fontFamily = GhaamVazirmatn),
        displaySmall = base.displaySmall.copy(fontFamily = GhaamVazirmatn),
        headlineLarge = base.headlineLarge.copy(fontFamily = GhaamVazirmatn),
        headlineMedium = base.headlineMedium.copy(fontFamily = GhaamVazirmatn),
        headlineSmall = base.headlineSmall.copy(fontFamily = GhaamVazirmatn),
        titleLarge = base.titleLarge.copy(fontFamily = GhaamVazirmatn),
        titleMedium = base.titleMedium.copy(fontFamily = GhaamVazirmatn),
        titleSmall = base.titleSmall.copy(fontFamily = GhaamVazirmatn),
        bodyLarge = base.bodyLarge.copy(fontFamily = GhaamVazirmatn),
        bodyMedium = base.bodyMedium.copy(fontFamily = GhaamVazirmatn),
        bodySmall = base.bodySmall.copy(fontFamily = GhaamVazirmatn),
        labelLarge = base.labelLarge.copy(fontFamily = GhaamVazirmatn),
        labelMedium = base.labelMedium.copy(fontFamily = GhaamVazirmatn),
        labelSmall = base.labelSmall.copy(fontFamily = GhaamVazirmatn)
    )
}

@Composable
fun GhaamTheme(
    palette: GhaamPalette,
    dark: Boolean,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = palette.scheme(dark),
        typography = GhaamTypography,
        content = content
    )
}
