package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = PrimarySun,
    onPrimary = Color.White,
    primaryContainer = PrimarySunLight,
    onPrimaryContainer = PrimarySunDark,
    secondary = SecondarySky,
    onSecondary = Color.White,
    secondaryContainer = SecondarySkyLight,
    onSecondaryContainer = SecondarySkyDark,
    tertiary = JoyGreen,
    onTertiary = Color.White,
    tertiaryContainer = TertiaryMintLight,
    onTertiaryContainer = TertiaryMint,
    background = BackgroundLight,
    onBackground = TextPrimary,
    surface = SurfaceCard,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceCardAlt,
    onSurfaceVariant = TextSecondary,
    outline = Color(0xFFFFCC80),
    error = WrongRed,
    onError = Color.White
)

val KidShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography,
        shapes = KidShapes,
        content = content
    )
}
