package ir.ghaam.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

@Composable
fun GhaamTheme(
    palette: GhaamPalette,
    dark: Boolean,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = palette.scheme(dark),
        content = content
    )
}
