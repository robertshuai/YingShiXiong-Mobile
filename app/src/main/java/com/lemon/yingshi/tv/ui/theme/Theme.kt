package com.lemon.yingshi.tv.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme as MobileMaterialTheme
import androidx.compose.material3.Shapes as MobileShapes
import androidx.compose.material3.Typography as MobileTypography
import androidx.compose.material3.darkColorScheme as mobileDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme as TvMaterialTheme
import androidx.tv.material3.Shapes as TvShapes
import androidx.tv.material3.Typography as TvTypography
import androidx.tv.material3.darkColorScheme as tvDarkColorScheme

@OptIn(ExperimentalTvMaterial3Api::class)
private val TvDarkColorScheme = tvDarkColorScheme(
    primary = PrimaryYellow,
    onPrimary = OnPrimaryDark,
    primaryContainer = PrimaryYellowDark,
    onPrimaryContainer = TextPrimary,
    secondary = SecondaryGreen,
    onSecondary = OnPrimaryDark,
    secondaryContainer = SecondaryGreen.copy(alpha = 0.2f),
    onSecondaryContainer = SecondaryGreenLight,
    tertiary = AccentPink,
    onTertiary = TextPrimary,
    tertiaryContainer = AccentPink.copy(alpha = 0.2f),
    onTertiaryContainer = AccentPink,
    background = BackgroundDark,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceVariant,
    onSurfaceVariant = TextSecondary,
    error = ErrorRed,
    onError = TextPrimary,
    border = Color.Transparent
)

private val MobileDarkColorScheme = mobileDarkColorScheme(
    primary = PrimaryYellow,
    onPrimary = OnPrimaryDark,
    primaryContainer = PrimaryYellow.copy(alpha = 0.18f),
    onPrimaryContainer = PrimaryYellowLight,
    secondary = SecondaryGreen,
    onSecondary = OnPrimaryDark,
    secondaryContainer = SecondaryGreen.copy(alpha = 0.18f),
    onSecondaryContainer = SecondaryGreenLight,
    tertiary = AccentPink,
    onTertiary = TextPrimary,
    background = BackgroundDark,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = GlassBorder,
    outlineVariant = CardBorderSubtle,
    error = ErrorRed,
    onError = TextPrimary
)

@OptIn(ExperimentalTvMaterial3Api::class)
private val LomenTvShapes = TvShapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

private val LomenMobileShapes = MobileShapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

private val displayLargeStyle = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.Bold,
    fontSize = 34.sp,
    lineHeight = 42.sp,
    letterSpacing = (-0.5).sp,
    color = TextPrimary
)
private val displayMediumStyle = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.Bold,
    fontSize = 28.sp,
    lineHeight = 36.sp,
    letterSpacing = (-0.25).sp,
    color = TextPrimary
)
private val displaySmallStyle = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.Bold,
    fontSize = 23.sp,
    lineHeight = 30.sp,
    color = TextPrimary
)
private val headlineLargeStyle = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.Bold,
    fontSize = 22.sp,
    lineHeight = 29.sp,
    color = TextPrimary
)
private val headlineMediumStyle = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.SemiBold,
    fontSize = 20.sp,
    lineHeight = 27.sp,
    color = TextPrimary
)
private val headlineSmallStyle = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.SemiBold,
    fontSize = 18.sp,
    lineHeight = 24.sp,
    color = TextPrimary
)
private val titleLargeStyle = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.SemiBold,
    fontSize = 17.sp,
    lineHeight = 23.sp,
    color = TextPrimary
)
private val titleMediumStyle = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.Medium,
    fontSize = 15.sp,
    lineHeight = 21.sp,
    color = TextPrimary
)
private val titleSmallStyle = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.Medium,
    fontSize = 13.sp,
    lineHeight = 18.sp,
    color = TextSecondary
)
private val bodyLargeStyle = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.Normal,
    fontSize = 15.sp,
    lineHeight = 22.sp,
    color = TextSecondary
)
private val bodyMediumStyle = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.Normal,
    fontSize = 13.sp,
    lineHeight = 19.sp,
    color = TextSecondary
)
private val bodySmallStyle = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.Normal,
    fontSize = 12.sp,
    lineHeight = 17.sp,
    color = TextSecondary
)
private val labelLargeStyle = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.Medium,
    fontSize = 13.sp,
    lineHeight = 18.sp,
    color = TextPrimary
)
private val labelMediumStyle = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.Medium,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    color = TextSecondary
)
private val labelSmallStyle = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.Medium,
    fontSize = 11.sp,
    lineHeight = 15.sp,
    color = TextMuted
)

@OptIn(ExperimentalTvMaterial3Api::class)
private val LomenTvTypography = TvTypography(
    displayLarge = displayLargeStyle,
    displayMedium = displayMediumStyle,
    displaySmall = displaySmallStyle,
    headlineLarge = headlineLargeStyle,
    headlineMedium = headlineMediumStyle,
    headlineSmall = headlineSmallStyle,
    titleLarge = titleLargeStyle,
    titleMedium = titleMediumStyle,
    titleSmall = titleSmallStyle,
    bodyLarge = bodyLargeStyle,
    bodyMedium = bodyMediumStyle,
    bodySmall = bodySmallStyle,
    labelLarge = labelLargeStyle,
    labelMedium = labelMediumStyle,
    labelSmall = labelSmallStyle
)

private val LomenMobileTypography = MobileTypography(
    displayLarge = displayLargeStyle,
    displayMedium = displayMediumStyle,
    displaySmall = displaySmallStyle,
    headlineLarge = headlineLargeStyle,
    headlineMedium = headlineMediumStyle,
    headlineSmall = headlineSmallStyle,
    titleLarge = titleLargeStyle,
    titleMedium = titleMediumStyle,
    titleSmall = titleSmallStyle,
    bodyLarge = bodyLargeStyle,
    bodyMedium = bodyMediumStyle,
    bodySmall = bodySmallStyle,
    labelLarge = labelLargeStyle,
    labelMedium = labelMediumStyle,
    labelSmall = labelSmallStyle
)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun LomenTVTheme(
    content: @Composable () -> Unit
) {
    MobileMaterialTheme(
        colorScheme = MobileDarkColorScheme,
        typography = LomenMobileTypography,
        shapes = LomenMobileShapes
    ) {
        TvMaterialTheme(
            colorScheme = TvDarkColorScheme,
            typography = LomenTvTypography,
            shapes = LomenTvShapes,
            content = content
        )
    }
}
