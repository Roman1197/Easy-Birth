package com.birthease.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.birthease.app.domain.model.ThemePreference

object BirthEaseColors {
    val Sage = Color(0xFF6B8E78)
    val SageLight = Color(0xFFDCE7DF)
    val Sand = Color(0xFFFAF7F2)
    val SandDeep = Color(0xFFF1EBE1)
    val Terracotta = Color(0xFFD48C70)
    val TerracottaDeep = Color(0xFFB86F55)
    val Charcoal = Color(0xFF2C302E)
    val Stone = Color(0xFF5E6461)

    // Low-Light Labor mode: warm, very dark, no blue light, low contrast glare.
    val NightBackground = Color(0xFF121412)
    val NightSurface = Color(0xFF1C1F1C)
    val NightSurfaceHigh = Color(0xFF262A26)
    val NightText = Color(0xFFE8E1D6)
    val NightTextMuted = Color(0xFFB3AA9C)
    val NightSage = Color(0xFF8FAE99)
    val NightTerracotta = Color(0xFFC98468)

    /** Calm "all good" and "time to call" banner tones. */
    val Calm = Color(0xFF6B8E78)
    val Attention = Color(0xFFC07A3A)
}

private val LightColors = lightColorScheme(
    primary = BirthEaseColors.Terracotta,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF6DED3),
    onPrimaryContainer = BirthEaseColors.Charcoal,
    secondary = BirthEaseColors.Sage,
    onSecondary = Color.White,
    secondaryContainer = BirthEaseColors.SageLight,
    onSecondaryContainer = BirthEaseColors.Charcoal,
    tertiary = BirthEaseColors.TerracottaDeep,
    background = BirthEaseColors.Sand,
    onBackground = BirthEaseColors.Charcoal,
    surface = BirthEaseColors.Sand,
    onSurface = BirthEaseColors.Charcoal,
    surfaceVariant = BirthEaseColors.SandDeep,
    onSurfaceVariant = BirthEaseColors.Stone,
    surfaceContainer = Color(0xFFF5F0E8),
    surfaceContainerHigh = BirthEaseColors.SandDeep,
    outline = Color(0xFFCFC6B8),
    error = Color(0xFFB3412F),
)

private val LowLightColors = darkColorScheme(
    primary = BirthEaseColors.NightTerracotta,
    onPrimary = BirthEaseColors.NightBackground,
    primaryContainer = Color(0xFF4A3024),
    onPrimaryContainer = BirthEaseColors.NightText,
    secondary = BirthEaseColors.NightSage,
    onSecondary = BirthEaseColors.NightBackground,
    secondaryContainer = Color(0xFF2B3A30),
    onSecondaryContainer = BirthEaseColors.NightText,
    tertiary = BirthEaseColors.NightTerracotta,
    background = BirthEaseColors.NightBackground,
    onBackground = BirthEaseColors.NightText,
    surface = BirthEaseColors.NightBackground,
    onSurface = BirthEaseColors.NightText,
    surfaceVariant = BirthEaseColors.NightSurface,
    onSurfaceVariant = BirthEaseColors.NightTextMuted,
    surfaceContainer = BirthEaseColors.NightSurface,
    surfaceContainerHigh = BirthEaseColors.NightSurfaceHigh,
    outline = Color(0xFF3E433E),
    error = Color(0xFFE59A87),
)

private val AppTypography = Typography(
    displaySmall = TextStyle(fontSize = 34.sp, lineHeight = 40.sp, fontWeight = FontWeight.SemiBold),
    headlineMedium = TextStyle(fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.SemiBold),
    headlineSmall = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 17.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontSize = 17.sp, lineHeight = 26.sp),
    bodyMedium = TextStyle(fontSize = 15.sp, lineHeight = 22.sp),
    labelLarge = TextStyle(fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
)

private val AppShapes = Shapes(
    small = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
)

object Dimens {
    /** Minimum height for primary actions (stressed users, shaky hands). */
    val PrimaryButtonHeight = 56.dp
    val ScreenPadding = 20.dp
    val CardSpacing = 12.dp
}

@Composable
fun BirthEaseTheme(
    preference: ThemePreference,
    forceLowLight: Boolean = false,
    content: @Composable () -> Unit,
) {
    val lowLight = forceLowLight || when (preference) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.LIGHT -> false
        ThemePreference.LOW_LIGHT_DARK -> true
    }
    MaterialTheme(
        colorScheme = if (lowLight) LowLightColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
