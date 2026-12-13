package io.github.search4asraful.urpwallet.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.github.search4asraful.urpwallet.R

val OpenSansFontFamily = FontFamily(
    Font(R.font.open_sans_regular, FontWeight.Normal),
    Font(R.font.open_sans_semibold, FontWeight.Medium),
    Font(R.font.open_sans_semibold, FontWeight.SemiBold),
    Font(R.font.open_sans_bold, FontWeight.Bold)
)

object UrpTextStyles {
    val amountHero = TextStyle(
        fontFamily = OpenSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum"
    )
    val amountLarge = TextStyle(
        fontFamily = OpenSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.25).sp,
        fontFeatureSettings = "tnum"
    )
    val amountMedium = TextStyle(
        fontFamily = OpenSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.5.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.1).sp,
        fontFeatureSettings = "tnum"
    )
    val amountSmall = TextStyle(
        fontFamily = OpenSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    )
}

@Immutable
data class UrpColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceHover: Color,
    val surfaceSubtle: Color,
    val border: Color,
    val borderStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val primary: Color,
    val primaryHover: Color,
    val primarySubtle: Color,
    val inputBackground: Color,
    val inputBorder: Color,
    val danger: Color,
    val dangerSubtle: Color,
    val info: Color,
    val infoSubtle: Color,
    val warning: Color,
    val warningSubtle: Color,
    val purple: Color,
    val accent: Color,
    // Tactile Neo-Mono tokens
    val canvas: Color = background,
    val cardSurface: Color = surface,
    val cardSurfaceSubtle: Color = surfaceSubtle,
    val cardBorder: Color = border,
    val invertedSurface: Color = textPrimary,
    val onInvertedSurface: Color = background
)

fun colorsForMode(mode: Int): UrpColors = when (mode) {
    0 -> UrpColors( // Light
        isDark = false,
        background = Color(0xFFECEFF4),
        surface = Color(0xFFFFFFFF),
        surfaceHover = Color(0xFFF1F5F9),
        surfaceSubtle = Color(0xFFF5F7FA),
        border = Color(0xFFE2E8F0),
        borderStrong = Color(0xFFCBD5E1),
        textPrimary = Color(0xFF0F172A),
        textSecondary = Color(0xFF334155),
        textMuted = Color(0xFF64748B),
        primary = Color(0xFF10B981),
        primaryHover = Color(0xFF059669),
        primarySubtle = Color(0xFFE2F7EE),
        inputBackground = Color(0xFFF5F7FA),
        inputBorder = Color(0xFFCBD5E1),
        danger = Color(0xFFF43F5E),
        dangerSubtle = Color(0xFFFFF1F2),
        info = Color(0xFF0284C7),
        infoSubtle = Color(0xFFF0F9FF),
        warning = Color(0xFFF59E0B),
        warningSubtle = Color(0xFFFFFBEB),
        purple = Color(0xFF8B5CF6),
        accent = Color(0xFF8B5CF6),
        canvas = Color(0xFFECEFF4),
        cardSurface = Color(0xFFFFFFFF),
        cardSurfaceSubtle = Color(0xFFF5F7FA),
        cardBorder = Color(0xFFE2E8F0),
        invertedSurface = Color(0xFF0F172A),
        onInvertedSurface = Color(0xFFFFFFFF)
    )
    2 -> UrpColors( // Midnight OLED
        isDark = true,
        background = Color(0xFF000000),
        surface = Color(0xFF0A0A0E),
        surfaceHover = Color(0xFF121218),
        surfaceSubtle = Color(0xFF121218),
        border = Color(0xFF1E1E26),
        borderStrong = Color(0xFF2E2E3A),
        textPrimary = Color(0xFFE2E8F0),
        textSecondary = Color(0xFFCBD5E1),
        textMuted = Color(0xFF94A3B8),
        primary = Color(0xFF10B981),
        primaryHover = Color(0xFF059669),
        primarySubtle = Color(0xFF052E16),
        inputBackground = Color(0xFF050507),
        inputBorder = Color(0xFF1E1E26),
        danger = Color(0xFFF43F5E),
        dangerSubtle = Color(0xFF3B0312),
        info = Color(0xFF38BDF8),
        infoSubtle = Color(0xFF051F31),
        warning = Color(0xFFFBBF24),
        warningSubtle = Color(0xFF301202),
        purple = Color(0xFFA78BFA),
        accent = Color(0xFFA78BFA),
        canvas = Color(0xFF000000),
        cardSurface = Color(0xFF0A0A0E),
        cardSurfaceSubtle = Color(0xFF121218),
        cardBorder = Color(0xFF1E1E26),
        invertedSurface = Color(0xFFFFFFFF),
        onInvertedSurface = Color(0xFF000000)
    )
    3 -> UrpColors( // Emerald Forest
        isDark = true,
        background = Color(0xFF06110D),
        surface = Color(0xFF0B1C16),
        surfaceHover = Color(0xFF10261E),
        surfaceSubtle = Color(0xFF10261E),
        border = Color(0xFF183B2D),
        borderStrong = Color(0xFF21523E),
        textPrimary = Color(0xFFD1FAE5),
        textSecondary = Color(0xFFA7F3D0),
        textMuted = Color(0xFF6EE7B7),
        primary = Color(0xFF34D399),
        primaryHover = Color(0xFF10B981),
        primarySubtle = Color(0xFF0B291D),
        inputBackground = Color(0xFF081611),
        inputBorder = Color(0xFF183B2D),
        danger = Color(0xFFFB7185),
        dangerSubtle = Color(0xFF30030E),
        info = Color(0xFF38BDF8),
        infoSubtle = Color(0xFF05232A),
        warning = Color(0xFFFBBF24),
        warningSubtle = Color(0xFF2E1903),
        purple = Color(0xFFA78BFA),
        accent = Color(0xFF34D399),
        canvas = Color(0xFF06110D),
        cardSurface = Color(0xFF0B1C16),
        cardSurfaceSubtle = Color(0xFF10261E),
        cardBorder = Color(0xFF183B2D),
        invertedSurface = Color(0xFFD1FAE5),
        onInvertedSurface = Color(0xFF06110D)
    )
    else -> UrpColors( // 1: Dark Obsidian
        isDark = true,
        background = Color(0xFF090B10),
        surface = Color(0xFF151921),
        surfaceHover = Color(0xFF1B212C),
        surfaceSubtle = Color(0xFF1B212C),
        border = Color(0xFF232938),
        borderStrong = Color(0xFF323A4F),
        textPrimary = Color(0xFFE2E8F0),
        textSecondary = Color(0xFFCBD5E1),
        textMuted = Color(0xFF94A3B8),
        primary = Color(0xFF10B981),
        primaryHover = Color(0xFF059669),
        primarySubtle = Color(0xFF064E3B),
        inputBackground = Color(0xFF0D1017),
        inputBorder = Color(0xFF232938),
        danger = Color(0xFFF43F5E),
        dangerSubtle = Color(0xFF4C0519),
        info = Color(0xFF38BDF8),
        infoSubtle = Color(0xFF082F49),
        warning = Color(0xFFFBBF24),
        warningSubtle = Color(0xFF451A03),
        purple = Color(0xFFA78BFA),
        accent = Color(0xFFA78BFA),
        canvas = Color(0xFF090B10),
        cardSurface = Color(0xFF151921),
        cardSurfaceSubtle = Color(0xFF1B212C),
        cardBorder = Color(0xFF232938),
        invertedSurface = Color(0xFFF8FAFC),
        onInvertedSurface = Color(0xFF090B10)
    )
}

val LocalUrpColors = staticCompositionLocalOf { colorsForMode(1) }

@Composable
fun UrpWalletTheme(
    themeMode: Int = 1,
    content: @Composable () -> Unit
) {
    val urpColors = colorsForMode(themeMode)
    val colorScheme = if (urpColors.isDark) {
        darkColorScheme(
            primary = urpColors.primary,
            onPrimary = Color(0xFFF1F5F9),
            primaryContainer = urpColors.primarySubtle,
            onPrimaryContainer = urpColors.primary,
            secondary = urpColors.accent,
            background = urpColors.background,
            onBackground = urpColors.textPrimary,
            surface = urpColors.surface,
            onSurface = urpColors.textPrimary,
            surfaceVariant = urpColors.surfaceSubtle,
            onSurfaceVariant = urpColors.textSecondary,
            surfaceTint = Color.Transparent,
            surfaceContainerLowest = urpColors.background,
            surfaceContainerLow = urpColors.surface,
            surfaceContainer = urpColors.surface,
            surfaceContainerHigh = urpColors.surface,
            surfaceContainerHighest = urpColors.surfaceSubtle,
            outline = urpColors.border,
            error = urpColors.danger
        )
    } else {
        lightColorScheme(
            primary = urpColors.primary,
            onPrimary = Color(0xFFF1F5F9),
            primaryContainer = urpColors.primarySubtle,
            onPrimaryContainer = urpColors.primary,
            secondary = urpColors.accent,
            background = urpColors.background,
            onBackground = urpColors.textPrimary,
            surface = urpColors.surface,
            onSurface = urpColors.textPrimary,
            surfaceVariant = urpColors.surfaceSubtle,
            onSurfaceVariant = urpColors.textSecondary,
            surfaceTint = Color.Transparent,
            surfaceContainerLowest = urpColors.background,
            surfaceContainerLow = urpColors.surface,
            surfaceContainer = urpColors.surface,
            surfaceContainerHigh = urpColors.surface,
            surfaceContainerHighest = urpColors.surfaceSubtle,
            outline = urpColors.border,
            error = urpColors.danger
        )
    }

    val defaultTypo = Typography()
    val typography = Typography(
        displayLarge = defaultTypo.displayLarge.copy(fontFamily = OpenSansFontFamily, letterSpacing = (-0.5).sp, fontFeatureSettings = "tnum"),
        headlineLarge = defaultTypo.headlineLarge.copy(fontFamily = OpenSansFontFamily, letterSpacing = (-0.5).sp, fontFeatureSettings = "tnum"),
        headlineMedium = defaultTypo.headlineMedium.copy(fontFamily = OpenSansFontFamily, letterSpacing = (-0.25).sp, fontFeatureSettings = "tnum"),
        headlineSmall = defaultTypo.headlineSmall.copy(fontFamily = OpenSansFontFamily, letterSpacing = (-0.2).sp, fontFeatureSettings = "tnum"),
        titleLarge = defaultTypo.titleLarge.copy(fontFamily = OpenSansFontFamily, letterSpacing = (-0.15).sp, fontFeatureSettings = "tnum"),
        titleMedium = defaultTypo.titleMedium.copy(fontFamily = OpenSansFontFamily, fontFeatureSettings = "tnum"),
        titleSmall = defaultTypo.titleSmall.copy(fontFamily = OpenSansFontFamily, fontFeatureSettings = "tnum"),
        bodyLarge = defaultTypo.bodyLarge.copy(fontFamily = OpenSansFontFamily, fontFeatureSettings = "tnum"),
        bodyMedium = defaultTypo.bodyMedium.copy(fontFamily = OpenSansFontFamily, fontFeatureSettings = "tnum"),
        bodySmall = defaultTypo.bodySmall.copy(fontFamily = OpenSansFontFamily, fontFeatureSettings = "tnum"),
        labelLarge = defaultTypo.labelLarge.copy(fontFamily = OpenSansFontFamily, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
        labelMedium = defaultTypo.labelMedium.copy(fontFamily = OpenSansFontFamily, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
        labelSmall = defaultTypo.labelSmall.copy(fontFamily = OpenSansFontFamily, fontFeatureSettings = "tnum")
    )

    CompositionLocalProvider(LocalUrpColors provides urpColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}
