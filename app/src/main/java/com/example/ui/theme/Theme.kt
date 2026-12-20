package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.R

val InterFontFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold)
)

val NotoSerifFontFamily = FontFamily(
    Font(R.font.noto_serif, FontWeight.Normal),
    Font(R.font.noto_serif, FontWeight.SemiBold),
    Font(R.font.noto_serif, FontWeight.Bold)
)

val JetBrainsMonoFontFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

@Immutable
data class VaultPalette(
    val id: String,
    val label: String,
    val subtitle: String,
    val isDark: Boolean,
    val isManga: Boolean,
    val bgPrimary: Color,
    val bgCard: Color,
    val bgRaised: Color,
    val border: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSecondary: Color,
    val chipText: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val info: Color
)

val SakuraDarkPalette = VaultPalette(
    id = "dark",
    label = "Sakura Dark",
    subtitle = "Dark canvas · Indigo & crimson",
    isDark = true,
    isManga = false,
    bgPrimary = Color(0xFF0B0C10),
    bgCard = Color(0xFF14161D),
    bgRaised = Color(0xFF1C1F29),
    border = Color(0x28FFFFFF),
    accent = Color(0xFFD92D45),
    onAccent = Color(0xFFFFFFFF),
    accentSecondary = Color(0xFF8B8CFF),
    chipText = Color(0xFFFF7083),
    textPrimary = Color(0xFFF2F3F7),
    textSecondary = Color(0xFFB4B9CA),
    textMuted = Color(0xFF8E94A8),
    success = Color(0xFF5ED6A0),
    warning = Color(0xFFF2B94B),
    danger = Color(0xFFFF8A8A),
    info = Color(0xFF60A5FA)
)

val SakuraLightPalette = VaultPalette(
    id = "light",
    label = "Sakura Light",
    subtitle = "Light canvas · Crisp studio",
    isDark = false,
    isManga = false,
    bgPrimary = Color(0xFFF5F5F7),
    bgCard = Color(0xFFFFFFFF),
    bgRaised = Color(0xFFECECF1),
    border = Color(0x24000000),
    accent = Color(0xFFD92D45),
    onAccent = Color(0xFFFFFFFF),
    accentSecondary = Color(0xFF4B4DD6),
    chipText = Color(0xFFB3122D),
    textPrimary = Color(0xFF1D1D1F),
    textSecondary = Color(0xFF4A4A55),
    textMuted = Color(0xFF62626D),
    success = Color(0xFF0E7A4D),
    warning = Color(0xFF8A5A00),
    danger = Color(0xFFB3261E),
    info = Color(0xFF1865B4)
)

val MangaLightPalette = VaultPalette(
    id = "manga_light",
    label = "Manga Brutalism Light",
    subtitle = "Paper canvas · Editorial coral",
    isDark = false,
    isManga = true,
    bgPrimary = Color(0xFFEEF0F5),
    bgCard = Color(0xFFFFFFFF),
    bgRaised = Color(0xFFE2E5ED),
    border = Color(0xFFC4C9D4),
    accent = Color(0xFFFF2E93),
    onAccent = Color(0xFF0A0A0A),
    accentSecondary = Color(0xFF1865B4),
    chipText = Color(0xFFC4005F),
    textPrimary = Color(0xFF111217),
    textSecondary = Color(0xFF535B6D),
    textMuted = Color(0xFF596175),
    success = Color(0xFF0E7A4D),
    warning = Color(0xFF805000),
    danger = Color(0xFFB3261E),
    info = Color(0xFF1865B4)
)

val MangaDarkPalette = VaultPalette(
    id = "manga_dark",
    label = "Manga Brutalism Dark",
    subtitle = "Charcoal canvas · Electric sakura",
    isDark = true,
    isManga = true,
    bgPrimary = Color(0xFF121315),
    bgCard = Color(0xFF16171A),
    bgRaised = Color(0xFF222429),
    border = Color(0xFF2C2E33),
    accent = Color(0xFFFF2E93),
    onAccent = Color(0xFF0A0A0A),
    accentSecondary = Color(0xFF8DC5FF),
    chipText = Color(0xFFFF73AE),
    textPrimary = Color(0xFFE5E2E1),
    textSecondary = Color(0xFFB8929E),
    textMuted = Color(0xFFAC939D),
    success = Color(0xFF5DD7A8),
    warning = Color(0xFFEFC078),
    danger = Color(0xFFFFADA6),
    info = Color(0xFF8DC5FF)
)

val ALL_VAULT_PALETTES = listOf(
    SakuraDarkPalette,
    SakuraLightPalette,
    MangaLightPalette,
    MangaDarkPalette
)

fun paletteForId(id: String): VaultPalette =
    ALL_VAULT_PALETTES.firstOrNull { it.id == id } ?: MangaDarkPalette

val LocalVaultPalette = staticCompositionLocalOf { MangaDarkPalette }
val LocalVaultDecorations = staticCompositionLocalOf { true }
val LocalVaultReduceMotion = staticCompositionLocalOf { false }

private fun VaultPalette.toColorScheme(highContrast: Boolean): ColorScheme {
    val outlineColor = if (highContrast) textSecondary else border
    return if (isDark) {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accent.copy(alpha = 0.18f),
            onPrimaryContainer = if (isManga) chipText else textPrimary,
            secondary = accentSecondary,
            onSecondary = Color(0xFF0A0A0A),
            secondaryContainer = bgRaised,
            onSecondaryContainer = textPrimary,
            background = bgPrimary,
            onBackground = textPrimary,
            surface = bgCard,
            onSurface = textPrimary,
            surfaceVariant = bgRaised,
            onSurfaceVariant = textSecondary,
            outline = outlineColor,
            outlineVariant = outlineColor.copy(alpha = 0.6f),
            error = danger,
            onError = Color(0xFF1A0606)
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accent.copy(alpha = 0.14f),
            onPrimaryContainer = chipText,
            secondary = accentSecondary,
            onSecondary = Color.White,
            secondaryContainer = bgRaised,
            onSecondaryContainer = textPrimary,
            background = bgPrimary,
            onBackground = textPrimary,
            surface = bgCard,
            onSurface = textPrimary,
            surfaceVariant = bgRaised,
            onSurfaceVariant = textSecondary,
            outline = outlineColor,
            outlineVariant = outlineColor.copy(alpha = 0.65f),
            error = danger,
            onError = Color.White
        )
    }
}

private fun buildTypography(isManga: Boolean, scale: Float): Typography {
    val displayFamily = if (isManga) NotoSerifFontFamily else InterFontFamily
    return Typography(
        displaySmall = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (28 * scale).sp,
            lineHeight = (34 * scale).sp,
            letterSpacing = (-0.5).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (22 * scale).sp,
            lineHeight = (28 * scale).sp,
            letterSpacing = (-0.3).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (18 * scale).sp,
            lineHeight = (24 * scale).sp
        ),
        titleLarge = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (18 * scale).sp,
            lineHeight = (24 * scale).sp
        ),
        titleMedium = TextStyle(
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (15 * scale).sp,
            lineHeight = (20 * scale).sp
        ),
        titleSmall = TextStyle(
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (13 * scale).sp,
            lineHeight = (18 * scale).sp
        ),
        bodyLarge = TextStyle(
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (15 * scale).sp,
            lineHeight = (22 * scale).sp
        ),
        bodyMedium = TextStyle(
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (13 * scale).sp,
            lineHeight = (19 * scale).sp
        ),
        bodySmall = TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (11.5 * scale).sp,
            lineHeight = (16 * scale).sp
        ),
        labelLarge = TextStyle(
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (13 * scale).sp,
            lineHeight = (18 * scale).sp
        ),
        labelMedium = TextStyle(
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (11.5 * scale).sp,
            lineHeight = (15 * scale).sp
        ),
        labelSmall = TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (10.5 * scale).sp,
            lineHeight = (14 * scale).sp
        )
    )
}

private val VaultShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun AnimeVaultTheme(
    themeId: String = "manga_dark",
    textScale: Float = 1.0f,
    highContrast: Boolean = false,
    decorations: Boolean = true,
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    val basePalette = paletteForId(themeId)
    val palette = if (highContrast) {
        basePalette.copy(border = basePalette.textSecondary.copy(alpha = 0.7f))
    } else basePalette

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !palette.isDark
            insetsController.isAppearanceLightNavigationBars = !palette.isDark
        }
    }

    CompositionLocalProvider(
        LocalVaultPalette provides palette,
        LocalVaultDecorations provides decorations,
        LocalVaultReduceMotion provides reduceMotion
    ) {
        MaterialTheme(
            colorScheme = palette.toColorScheme(highContrast),
            typography = buildTypography(palette.isManga, textScale),
            shapes = VaultShapes,
            content = content
        )
    }
}
