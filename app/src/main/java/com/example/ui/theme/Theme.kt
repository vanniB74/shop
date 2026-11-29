package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val CarrelloLightColorScheme = lightColorScheme(
    primary = ForestPrimary,
    onPrimary = Color.White,
    primaryContainer = MintContainer,
    onPrimaryContainer = OnMintContainer,
    secondary = GoldSecondary,
    onSecondary = Color.White,
    secondaryContainer = WarmSand,
    onSecondaryContainer = WarmSandText,
    tertiary = TerracottaTertiary,
    onTertiary = Color.White,
    tertiaryContainer = TerracottaContainer,
    onTertiaryContainer = OnTerracottaContainer,
    background = SageBackground,
    onBackground = DeepForestInk,
    surface = PureCardSurface,
    onSurface = DeepForestInk,
    surfaceVariant = SoftSurfaceVariant,
    onSurfaceVariant = MutedSageText,
    outline = BorderSage
)

private val CarrelloDarkColorScheme = darkColorScheme(
    primary = ForestDarkPrimary,
    onPrimary = Color(0xFF062916),
    primaryContainer = ForestDarkContainer,
    onPrimaryContainer = MintContainer,
    secondary = GoldDarkSecondary,
    onSecondary = Color(0xFF2B2004),
    secondaryContainer = GoldDarkContainer,
    onSecondaryContainer = GoldContainer,
    tertiary = Color(0xFFFFB59D),
    onTertiary = Color(0xFF5D1D08),
    background = DarkSageBackground,
    onBackground = WarmCreamText,
    surface = DarkSurfaceCard,
    onSurface = WarmCreamText,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = MutedSandText,
    outline = Color(0xFF2D3C34)
)

val CarrelloShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp)
)

@Composable
fun CarrelloGiustoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) CarrelloDarkColorScheme else CarrelloLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = CarrelloTypography,
        shapes = CarrelloShapes,
        content = content
    )
}
