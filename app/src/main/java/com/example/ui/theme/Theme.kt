package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val TalkStageDarkColorScheme = darkColorScheme(
    primary = PaltalkBlue,
    onPrimary = Color.White,
    primaryContainer = PaltalkBlueContainer,
    onPrimaryContainer = OnPaltalkBlueContainer,
    secondary = PaltalkBlueBright,
    onSecondary = Color(0xFF041D2E),
    secondaryContainer = Color(0xFF132D42),
    onSecondaryContainer = Color(0xFFC8E9FF),
    tertiary = OwnerRoyalGold,
    onTertiary = Color(0xFF211600),
    tertiaryContainer = StageAmberContainer,
    onTertiaryContainer = OnStageAmberContainer,
    background = ObsidianBg,
    onBackground = TextPrimaryDark,
    surface = ObsidianSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurfaceLow,
    surfaceContainer = ObsidianSurface,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = ObsidianSurfaceHighest,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineVariant,
    error = PaltalkAdminRed,
    onError = Color.White
)

private val TalkStageLightColorScheme = lightColorScheme(
    primary = PaltalkBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD9F0FC),
    onPrimaryContainer = Color(0xFF063854),
    secondary = PaltalkGreen,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDF8E6),
    onSecondaryContainer = Color(0xFF0A4722),
    tertiary = LightTertiary,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFF3CC),
    onTertiaryContainer = Color(0xFF4D3200),
    background = LightBg,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightSurfaceHigh,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSurfaceLow,
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceHigh,
    surfaceContainerHighest = LightSurfaceHighest,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = PaltalkAdminRed,
    onError = Color.White
)

val TalkStageShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun TalkStageTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) TalkStageDarkColorScheme else TalkStageLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = TalkStageTypography,
        shapes = TalkStageShapes,
        content = content
    )
}
