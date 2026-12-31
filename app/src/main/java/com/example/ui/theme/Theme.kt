package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.domain.AppFontFamily
import com.example.core.domain.SurfaceStyle
import com.example.core.domain.parseHexColorLong

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    AMOLED_BLACK
}

@Immutable
data class OneDialExtendedColors(
    val callGreen: Color,
    val callGreenContainer: Color,
    val messageBlue: Color,
    val messageBlueContainer: Color,
    val missedRed: Color,
    val missedRedContainer: Color,
    val whatsappGreen: Color,
    val noteAmber: Color,
    val isDark: Boolean,
    val isAmoled: Boolean = false,
    val amoledHairlineColor: Color = Color.Transparent,
    val cardCornerRadius: Dp = 24.dp,
    val surfaceStyle: SurfaceStyle = SurfaceStyle.FLAT,
    val cardBorderWidth: Dp = 1.dp,
    val cardBorderOpacity: Float = 0.18f,
    val dialogCornerRadius: Dp = 24.dp,
    val sheetScrimOpacity: Float = 0.48f,
    val highContrastOutlines: Boolean = false
)

private val LightExtendedColors = OneDialExtendedColors(
    callGreen = OneDialCallGreenLight,
    callGreenContainer = OneDialCallGreenContainerLight,
    messageBlue = OneDialMessageBlueLight,
    messageBlueContainer = OneDialMessageBlueContainerLight,
    missedRed = OneDialMissedRedLight,
    missedRedContainer = OneDialMissedRedContainerLight,
    whatsappGreen = OneDialWhatsAppGreen,
    noteAmber = OneDialNoteAmber,
    isDark = false
)

private val DarkExtendedColors = OneDialExtendedColors(
    callGreen = OneDialCallGreenDark,
    callGreenContainer = OneDialCallGreenContainerDark,
    messageBlue = OneDialMessageBlueDark,
    messageBlueContainer = OneDialMessageBlueContainerDark,
    missedRed = OneDialMissedRedDark,
    missedRedContainer = OneDialMissedRedContainerDark,
    whatsappGreen = OneDialWhatsAppGreen,
    noteAmber = OneDialNoteAmberDark,
    isDark = true
)

val LocalOneDialColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = OneDialCallGreenLight,
    onPrimary = Color.White,
    primaryContainer = OneDialCallGreenContainerLight,
    onPrimaryContainer = Color(0xFF003919),
    secondary = OneDialMessageBlueLight,
    onSecondary = Color.White,
    secondaryContainer = OneDialMessageBlueContainerLight,
    onSecondaryContainer = Color(0xFF0C2A57),
    error = OneDialMissedRedLight,
    onError = Color.White,
    errorContainer = OneDialMissedRedContainerLight,
    onErrorContainer = Color(0xFF4A1214),
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant
)

private val DarkColorScheme = darkColorScheme(
    primary = OneDialCallGreenDark,
    onPrimary = Color(0xFF00210C),
    primaryContainer = OneDialCallGreenContainerDark,
    onPrimaryContainer = Color(0xFF9DF7B8),
    secondary = OneDialMessageBlueDark,
    onSecondary = Color(0xFF001C42),
    secondaryContainer = OneDialMessageBlueContainerDark,
    onSecondaryContainer = Color(0xFFD6E6FF),
    error = OneDialMissedRedDark,
    onError = Color(0xFF2D0406),
    errorContainer = OneDialMissedRedContainerDark,
    onErrorContainer = Color(0xFFFFD8D6),
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant
)

private val AmoledColorScheme = DarkColorScheme.copy(
    background = AmoledBackground,
    surface = AmoledSurface,
    surfaceVariant = AmoledSurfaceVariant,
    surfaceContainerLowest = AmoledBackground,
    surfaceContainerLow = AmoledSurfaceContainerLow,
    surfaceContainer = AmoledSurface,
    surfaceContainerHigh = AmoledSurfaceContainerHigh,
    surfaceContainerHighest = AmoledSurfaceVariant,
    outlineVariant = AmoledOutlineVariant
)

@Composable
fun OneDialTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    useDynamicColor: Boolean = false,
    accentHex: String = "#00B755",
    cardCornerRadiusDp: Int = 24,
    surfaceStyle: SurfaceStyle = SurfaceStyle.FLAT,
    fontFamily: AppFontFamily = AppFontFamily.JAKARTA,
    cardBorderWidthDp: Float = 1f,
    cardBorderOpacityPercent: Int = 18,
    dialogCornerRadiusDp: Int = 24,
    sheetScrimOpacityPercent: Int = 48,
    highContrastOutlines: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED_BLACK -> true
    }

    val parsedAccent = Color(parseHexColorLong(accentHex))
    val accentContainer = parsedAccent.copy(alpha = if (isDark) 0.24f else 0.14f)
    val clampedRadius = cardCornerRadiusDp.coerceIn(8, 32).dp

    val colorScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (isDark) {
                val dynamicDark = dynamicDarkColorScheme(context)
                if (themeMode == ThemeMode.AMOLED_BLACK) {
                    dynamicDark.copy(background = AmoledBackground, surfaceContainerLowest = AmoledBackground)
                } else {
                    dynamicDark
                }
            } else {
                dynamicLightColorScheme(context)
            }
        }
        themeMode == ThemeMode.AMOLED_BLACK -> AmoledColorScheme.copy(
            primary = parsedAccent,
            primaryContainer = accentContainer,
            onPrimaryContainer = parsedAccent
        )
        isDark -> DarkColorScheme.copy(
            primary = parsedAccent,
            primaryContainer = accentContainer,
            onPrimaryContainer = parsedAccent
        )
        else -> LightColorScheme.copy(
            primary = parsedAccent,
            primaryContainer = accentContainer,
            onPrimaryContainer = parsedAccent
        )
    }

    val baseExtended = if (isDark) DarkExtendedColors else LightExtendedColors
    val isAmoled = themeMode == ThemeMode.AMOLED_BLACK
    val harmonizedCallGreen = if (useDynamicColor) {
        lerp(baseExtended.callGreen, colorScheme.primary, 0.22f)
    } else {
        parsedAccent
    }
    val harmonizedMissedRed = if (useDynamicColor) {
        lerp(baseExtended.missedRed, colorScheme.error, 0.28f)
    } else {
        baseExtended.missedRed
    }
    val harmonizedMessageBlue = if (useDynamicColor) {
        lerp(baseExtended.messageBlue, colorScheme.tertiary, 0.18f)
    } else {
        baseExtended.messageBlue
    }
    val borderAlpha = if (highContrastOutlines) 0.55f else (cardBorderOpacityPercent.coerceIn(0, 60) / 100f)
    val extendedColors = baseExtended.copy(
        callGreen = harmonizedCallGreen,
        callGreenContainer = if (useDynamicColor) harmonizedCallGreen.copy(alpha = if (isDark) 0.24f else 0.14f) else accentContainer,
        missedRed = harmonizedMissedRed,
        missedRedContainer = if (useDynamicColor) harmonizedMissedRed.copy(alpha = if (isDark) 0.24f else 0.14f) else baseExtended.missedRedContainer,
        messageBlue = harmonizedMessageBlue,
        messageBlueContainer = if (useDynamicColor) harmonizedMessageBlue.copy(alpha = if (isDark) 0.24f else 0.14f) else baseExtended.messageBlueContainer,
        isAmoled = isAmoled,
        amoledHairlineColor = if (isAmoled || highContrastOutlines) Color.White.copy(alpha = borderAlpha.coerceAtLeast(0.14f)) else Color.Transparent,
        cardCornerRadius = clampedRadius,
        surfaceStyle = surfaceStyle,
        cardBorderWidth = cardBorderWidthDp.coerceIn(0f, 3f).dp,
        cardBorderOpacity = borderAlpha,
        dialogCornerRadius = dialogCornerRadiusDp.coerceIn(12, 36).dp,
        sheetScrimOpacity = (sheetScrimOpacityPercent.coerceIn(20, 80) / 100f),
        highContrastOutlines = highContrastOutlines
    )

    val resolvedTypography = when (fontFamily) {
        AppFontFamily.JAKARTA -> OneDialTypography
        AppFontFamily.INTER -> OneDialTypography.copy(
            displaySmall = OneDialTypography.displaySmall.copy(fontFamily = BodyFontFamily),
            headlineMedium = OneDialTypography.headlineMedium.copy(fontFamily = BodyFontFamily),
            headlineSmall = OneDialTypography.headlineSmall.copy(fontFamily = BodyFontFamily),
            titleLarge = OneDialTypography.titleLarge.copy(fontFamily = BodyFontFamily)
        )
        AppFontFamily.SYSTEM -> OneDialTypography.copy(
            displaySmall = OneDialTypography.displaySmall.copy(fontFamily = FontFamily.Default),
            headlineMedium = OneDialTypography.headlineMedium.copy(fontFamily = FontFamily.Default),
            headlineSmall = OneDialTypography.headlineSmall.copy(fontFamily = FontFamily.Default),
            titleLarge = OneDialTypography.titleLarge.copy(fontFamily = FontFamily.Default),
            titleMedium = OneDialTypography.titleMedium.copy(fontFamily = FontFamily.Default),
            titleSmall = OneDialTypography.titleSmall.copy(fontFamily = FontFamily.Default),
            bodyLarge = OneDialTypography.bodyLarge.copy(fontFamily = FontFamily.Default),
            bodyMedium = OneDialTypography.bodyMedium.copy(fontFamily = FontFamily.Default),
            bodySmall = OneDialTypography.bodySmall.copy(fontFamily = FontFamily.Default),
            labelLarge = OneDialTypography.labelLarge.copy(fontFamily = FontFamily.Default),
            labelMedium = OneDialTypography.labelMedium.copy(fontFamily = FontFamily.Default),
            labelSmall = OneDialTypography.labelSmall.copy(fontFamily = FontFamily.Default)
        )
        AppFontFamily.MONO -> OneDialTypography.copy(
            displaySmall = OneDialTypography.displaySmall.copy(fontFamily = FontFamily.Monospace),
            headlineMedium = OneDialTypography.headlineMedium.copy(fontFamily = FontFamily.Monospace),
            headlineSmall = OneDialTypography.headlineSmall.copy(fontFamily = FontFamily.Monospace),
            titleLarge = OneDialTypography.titleLarge.copy(fontFamily = FontFamily.Monospace),
            titleMedium = OneDialTypography.titleMedium.copy(fontFamily = FontFamily.Monospace),
            titleSmall = OneDialTypography.titleSmall.copy(fontFamily = FontFamily.Monospace),
            bodyLarge = OneDialTypography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
            bodyMedium = OneDialTypography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
            bodySmall = OneDialTypography.bodySmall.copy(fontFamily = FontFamily.Monospace)
        )
    }

    CompositionLocalProvider(LocalOneDialColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = resolvedTypography,
            shapes = OneDialShapes.copy(
                large = androidx.compose.foundation.shape.RoundedCornerShape(clampedRadius),
                extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(dialogCornerRadiusDp.coerceIn(12, 36).dp),
                medium = androidx.compose.foundation.shape.RoundedCornerShape((cardCornerRadiusDp - 6).coerceAtLeast(6).dp)
            )
        ) {
            CompositionLocalProvider(
                LocalContentColor provides colorScheme.onBackground,
                content = content
            )
        }
    }
}

object OneDialThemeTokens {
    val colors: OneDialExtendedColors
        @Composable
        get() = LocalOneDialColors.current
}
