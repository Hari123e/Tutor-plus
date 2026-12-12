package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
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
data class TutorExtendedColors(
    val presentFg: Color,
    val presentBg: Color,
    val lateFg: Color,
    val lateBg: Color,
    val absentFg: Color,
    val absentBg: Color,
    val excusedFg: Color,
    val excusedBg: Color,
    val whatsappFg: Color,
    val whatsappBg: Color,
    val cardBorder: Color,
    val subtleSurface: Color
)

private val LightExtendedColors = TutorExtendedColors(
    presentFg = PresentGreen,
    presentBg = PresentGreenBg,
    lateFg = LateAmber,
    lateBg = LateAmberBg,
    absentFg = AbsentRed,
    absentBg = AbsentRedBg,
    excusedFg = ExcusedIndigo,
    excusedBg = ExcusedIndigoBg,
    whatsappFg = WhatsAppGreen,
    whatsappBg = WhatsAppGreenBg,
    cardBorder = SlateOutline,
    subtleSurface = IvorySurfaceVariant
)

private val DarkExtendedColors = TutorExtendedColors(
    presentFg = Color(0xFF4ADE80),
    presentBg = PresentGreenDarkBg,
    lateFg = Color(0xFFFBBF24),
    lateBg = LateAmberDarkBg,
    absentFg = Color(0xFFF87171),
    absentBg = AbsentRedDarkBg,
    excusedFg = Color(0xFFA5B4FC),
    excusedBg = ExcusedIndigoDarkBg,
    whatsappFg = Color(0xFF4ADE80),
    whatsappBg = PresentGreenDarkBg,
    cardBorder = DarkOutline,
    subtleSurface = DarkSurfaceVariant
)

val LocalTutorColors = staticCompositionLocalOf { LightExtendedColors }

private val DarkColorScheme = darkColorScheme(
    primary = IndigoDarkPrimary,
    onPrimary = IndigoDarkOnPrimary,
    primaryContainer = IndigoDarkContainer,
    onPrimaryContainer = IndigoDarkOnContainer,
    secondary = TealDarkSecondary,
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = TealDarkContainer,
    onSecondaryContainer = TealDarkOnContainer,
    tertiary = Color(0xFFFCD34D),
    onTertiary = Color(0xFF451A03),
    tertiaryContainer = Color(0xFF78350F),
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2)
)

private val LightColorScheme = lightColorScheme(
    primary = IndigoPrimary,
    onPrimary = Color.White,
    primaryContainer = IndigoContainer,
    onPrimaryContainer = OnIndigoContainer,
    secondary = TealSecondary,
    onSecondary = Color.White,
    secondaryContainer = TealContainer,
    onSecondaryContainer = OnTealContainer,
    tertiary = WarmAmberTertiary,
    onTertiary = Color.White,
    tertiaryContainer = WarmAmberContainer,
    onTertiaryContainer = OnWarmAmberContainer,
    background = IvoryBackground,
    onBackground = SlateTextPrimary,
    surface = IvorySurface,
    onSurface = SlateTextPrimary,
    surfaceVariant = IvorySurfaceVariant,
    onSurfaceVariant = SlateTextSecondary,
    outline = SlateOutline,
    error = AbsentRed,
    onError = Color.White,
    errorContainer = AbsentRedBg,
    onErrorContainer = Color(0xFF7F1D1D)
)

val TutorPulseShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TutorPulseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalTutorColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TutorPulseTypography,
            shapes = TutorPulseShapes,
            content = content
        )
    }
}
