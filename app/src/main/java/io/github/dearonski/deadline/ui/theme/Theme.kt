package io.github.dearonski.deadline.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DeadlineColors = lightColorScheme(
    primary = Blue,
    onPrimary = White,
    primaryContainer = Sand,
    onPrimaryContainer = Blue,
    secondaryContainer = Sand,
    onSecondaryContainer = Blue,
    background = Paper,
    onBackground = Ink,
    surface = White,
    onSurface = Ink,
    surfaceVariant = Paper,
    onSurfaceVariant = InkSecondary,
    surfaceContainer = White,
    surfaceContainerLow = White,
    surfaceContainerHigh = White,
    surfaceContainerHighest = White,
    outline = InputOutline,
    outlineVariant = Outline,
    error = Danger,
    onError = White,
    errorContainer = DangerContainer,
    onErrorContainer = Danger,
)

private val DeadlineShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
)

@Composable
fun DeadlineTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DeadlineColors,
        typography = DeadlineTypography,
        shapes = DeadlineShapes,
        content = content,
    )
}
