package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class PosExtendedColors(
    val deepNavBg: Color,
    val elevatedSurface: Color,
    val border: Color,
    val textMuted: Color,
    val amberBright: Color,
    val amberSoft: Color,
    val amberContainer: Color,
    val pending: Color,
    val pendingContainer: Color,
    val preparing: Color,
    val preparingContainer: Color,
    val dispatch: Color,
    val dispatchContainer: Color,
    val delivered: Color,
    val deliveredContainer: Color,
    val cancelled: Color,
    val cancelledContainer: Color,
    val errorText: Color,
    val skyBlue: Color,
    val skyBlueContainer: Color,
    val thermalPaper: Color,
    val thermalInk: Color,
    val thermalMuted: Color,
    val thermalDivider: Color,
    val whatsapp: Color,
    val onWhatsapp: Color
)

private val DarkPosExtendedColors = PosExtendedColors(
    deepNavBg = DarkDeepNavBg,
    elevatedSurface = DarkElevatedSurface,
    border = DarkBorder,
    textMuted = DarkTextMuted,
    amberBright = DarkAmberBright,
    amberSoft = DarkAmberSoft,
    amberContainer = DarkAmberContainer,
    pending = DarkAmberSoft,
    pendingContainer = DarkAmberContainer,
    preparing = DarkAmberBright,
    preparingContainer = DarkAmberContainer,
    dispatch = DarkSkyBlue,
    dispatchContainer = DarkSkyBlueContainer,
    delivered = DarkEmerald,
    deliveredContainer = DarkEmeraldContainer,
    cancelled = DarkCoral,
    cancelledContainer = DarkCoralContainer,
    errorText = DarkErrorText,
    skyBlue = DarkSkyBlue,
    skyBlueContainer = DarkSkyBlueContainer,
    thermalPaper = ThermalPaper,
    thermalInk = ThermalInk,
    thermalMuted = ThermalMuted,
    thermalDivider = ThermalDivider,
    whatsapp = WhatsAppGreen,
    onWhatsapp = OnWhatsAppGreen
)

private val LightPosExtendedColors = PosExtendedColors(
    deepNavBg = LightDeepNavBg,
    elevatedSurface = LightElevatedSurface,
    border = LightBorder,
    textMuted = LightTextMuted,
    amberBright = LightAmberBright,
    amberSoft = LightAmberBright,
    amberContainer = LightAmberContainer,
    pending = LightAmberBright,
    pendingContainer = LightAmberContainer,
    preparing = BrandAmber,
    preparingContainer = LightAmberContainer,
    dispatch = LightSkyBlue,
    dispatchContainer = LightSkyBlueContainer,
    delivered = LightEmerald,
    deliveredContainer = LightEmeraldContainer,
    cancelled = LightCoral,
    cancelledContainer = LightCoralContainer,
    errorText = LightErrorText,
    skyBlue = LightSkyBlue,
    skyBlueContainer = LightSkyBlueContainer,
    thermalPaper = ThermalPaper,
    thermalInk = ThermalInk,
    thermalMuted = ThermalMuted,
    thermalDivider = ThermalDivider,
    whatsapp = WhatsAppGreen,
    onWhatsapp = OnWhatsAppGreen
)

val LocalPosColors = staticCompositionLocalOf { DarkPosExtendedColors }

private val EatAndEarnDarkColorScheme = darkColorScheme(
    primary = BrandAmber,
    onPrimary = OnBrandAmber,
    primaryContainer = DarkAmberContainer,
    onPrimaryContainer = DarkAmberSoft,
    secondary = DarkSkyBlue,
    onSecondary = Color(0xFF041D2E),
    secondaryContainer = DarkSkyBlueContainer,
    onSecondaryContainer = DarkSkyBlue,
    tertiary = DarkEmerald,
    onTertiary = Color(0xFF022C22),
    tertiaryContainer = DarkEmeraldContainer,
    onTertiaryContainer = DarkEmerald,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLowest = DarkDeepNavBg,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkElevatedSurface,
    surfaceContainerHigh = DarkSurfaceVariant,
    surfaceContainerHighest = DarkBorder,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = DarkCoral,
    onError = Color.White,
    errorContainer = DarkCoralContainer,
    onErrorContainer = DarkErrorText
)

private val EatAndEarnLightColorScheme = lightColorScheme(
    primary = BrandAmber,
    onPrimary = OnBrandAmber,
    primaryContainer = LightAmberContainer,
    onPrimaryContainer = LightAmberBright,
    secondary = LightSkyBlue,
    onSecondary = Color.White,
    secondaryContainer = LightSkyBlueContainer,
    onSecondaryContainer = LightSkyBlue,
    tertiary = LightEmerald,
    onTertiary = Color.White,
    tertiaryContainer = LightEmeraldContainer,
    onTertiaryContainer = LightEmerald,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightElevatedSurface,
    surfaceContainer = LightElevatedSurface,
    surfaceContainerHigh = LightSurfaceVariant,
    surfaceContainerHighest = LightDeepNavBg,
    outline = LightBorder,
    outlineVariant = LightBorder,
    error = LightCoral,
    onError = Color.White,
    errorContainer = LightCoralContainer,
    onErrorContainer = LightErrorText
)

val EatAndEarnShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun EatAndEarnTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) EatAndEarnDarkColorScheme else EatAndEarnLightColorScheme
    val posColors = if (darkTheme) DarkPosExtendedColors else LightPosExtendedColors

    CompositionLocalProvider(LocalPosColors provides posColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = EatAndEarnTypography,
            shapes = EatAndEarnShapes,
            content = content
        )
    }
}

object EnePosThemeExtras {
    val colors: PosExtendedColors
        @Composable
        get() = LocalPosColors.current
}
