package com.novelune.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.Font
import com.novelune.R

/**
 * UI-chrome colors for one theme variant. Illustration/cover colors are NOT
 * part of this — artwork stays fixed across themes.
 * Flat only, no gradients/shadows/blurs.
 */
data class NovelunePalette(
    val light: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerHighest: Color,
    val outline: Color,
    val outlineVariant: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val tertiary: Color,
    val onBackground: Color,
    val onSurface: Color,
    val textSecondary: Color,
    val textDim: Color,
    val onErrorContainer: Color
)

/** Midnight desk — the original dark identity. */
private val DarkPalette = NovelunePalette(
    light = false,
    background = Color(0xFF0B1A22),
    surface = Color(0xFF10242F),
    surfaceContainer = Color(0xFF14303A),
    surfaceContainerHigh = Color(0xFF1A3742),
    surfaceContainerHighest = Color(0xFF203F4A),
    outline = Color(0xFF2A4C58),
    outlineVariant = Color(0xFF1F3A45),
    primary = Color(0xFF58DAD9),
    onPrimary = Color(0xFF05262B),
    primaryContainer = Color(0xFF1C5B66),
    onPrimaryContainer = Color(0xFFA9F1EE),
    secondary = Color(0xFF2AA7B0),
    tertiary = Color(0xFF7EE8F2),
    onBackground = Color(0xFFDFF3F4),
    onSurface = Color(0xFFDFF3F4),
    textSecondary = Color(0xFF95B8BE),
    textDim = Color(0xFF74A0A8),
    onErrorContainer = Color(0xFFFFC4BB)
)

/** Daylight desk — same teal ink on warm paper. */
private val LightPalette = NovelunePalette(
    light = true,
    background = Color(0xFFF3F7F7),
    surface = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFEAF2F2),
    surfaceContainerHigh = Color(0xFFE0ECEC),
    surfaceContainerHighest = Color(0xFFD4E4E4),
    outline = Color(0xFFA9C0C0),
    outlineVariant = Color(0xFFC6D8D8),
    primary = Color(0xFF0A6E77),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFB7E7E8),
    onPrimaryContainer = Color(0xFF052F34),
    secondary = Color(0xFF0F6E76),
    tertiary = Color(0xFF0A6670),
    onBackground = Color(0xFF0E2229),
    onSurface = Color(0xFF0E2229),
    textSecondary = Color(0xFF3F5C63),
    textDim = Color(0xFF556F77),
    onErrorContainer = Color(0xFF7A2E24)
)

/** AMOLED-friendly dark: true-black background, everything else unchanged. */
private val AmoledPalette = DarkPalette.copy(background = Color.Black, surface = Color(0xFF0D1F28))

/**
 * Novelune identity palette — midnight desk, teal ink, sparkles.
 * Backed by snapshot state so a theme switch repaints the whole app; the
 * artwork colors below stay fixed in every theme.
 */
object NoveluneColors {
    private var palette by mutableStateOf(DarkPalette)

    /** Applied by [NoveluneTheme] via SideEffect on every theme change. */
    internal fun apply(p: NovelunePalette) {
        palette = p
    }

    val Background: Color get() = palette.background
    val Surface: Color get() = palette.surface
    val SurfaceContainer: Color get() = palette.surfaceContainer
    val SurfaceContainerHigh: Color get() = palette.surfaceContainerHigh
    val SurfaceContainerHighest: Color get() = palette.surfaceContainerHighest
    val Outline: Color get() = palette.outline
    val OutlineVariant: Color get() = palette.outlineVariant

    val Primary: Color get() = palette.primary
    val OnPrimary: Color get() = palette.onPrimary
    val PrimaryContainer: Color get() = palette.primaryContainer
    val OnPrimaryContainer: Color get() = palette.onPrimaryContainer
    val Secondary: Color get() = palette.secondary
    val Tertiary: Color get() = palette.tertiary

    val OnBackground: Color get() = palette.onBackground
    val OnSurface: Color get() = palette.onSurface
    val TextSecondary: Color get() = palette.textSecondary
    val TextDim: Color get() = palette.textDim
    val OnErrorContainer: Color get() = palette.onErrorContainer

    // Illustration / cover palette (teal tones from #0FA3B1 to #E0FAFA) — fixed artwork
    val IllTeal1 = Color(0xFF0FA3B1)
    val IllTeal2 = Color(0xFF2FBBBD)
    val IllTeal3 = Color(0xFF58D5CB)
    val IllTeal4 = Color(0xFF9FE9E6)
    val IllTeal5 = Color(0xFFE0FAFA)
    val IllDark = Color(0xFF0B1A22)
    val IllMid = Color(0xFF123642)

    // Warm accents for the hand-crafted hero scene (midnight desk)
    val Cream = Color(0xFFF5E3C8)
    val Coral = Color(0xFFE8907A)
    val WarmGlow = Color(0xFFF0C877)
}

/** Shape language: cards 24–28dp, buttons pill, sheets 32dp. */
val NoveluneShapes = Shapes(
    extraLarge = RoundedCornerShape(28.dp),
    large = RoundedCornerShape(24.dp),
    medium = RoundedCornerShape(20.dp),
    small = RoundedCornerShape(14.dp),
    extraSmall = RoundedCornerShape(100.dp)
)

/** Material 3 scheme for a palette — always built from the given palette, never from NoveluneColors. */
fun noveluneScheme(p: NovelunePalette): ColorScheme = if (p.light) {
    lightColorScheme(
        primary = p.primary,
        onPrimary = p.onPrimary,
        primaryContainer = p.primaryContainer,
        onPrimaryContainer = p.onPrimaryContainer,
        secondary = p.secondary,
        tertiary = p.tertiary,
        background = p.background,
        onBackground = p.onBackground,
        surface = p.surface,
        onSurface = p.onSurface,
        surfaceContainer = p.surfaceContainer,
        surfaceContainerHigh = p.surfaceContainerHigh,
        surfaceContainerHighest = p.surfaceContainerHighest,
        surfaceVariant = p.surfaceContainer,
        onSurfaceVariant = p.textSecondary,
        outline = p.outline,
        outlineVariant = p.outlineVariant,
        error = Color(0xFFB3261E),
        errorContainer = Color(0xFFF9DEDB),
        onError = Color.White,
        onErrorContainer = p.onErrorContainer,
        inverseSurface = p.onBackground,
        inverseOnSurface = p.background,
        inversePrimary = Color(0xFF58DAD9)
    )
} else {
    darkColorScheme(
        primary = p.primary,
        onPrimary = p.onPrimary,
        primaryContainer = p.primaryContainer,
        onPrimaryContainer = p.onPrimaryContainer,
        secondary = p.secondary,
        tertiary = p.tertiary,
        background = p.background,
        onBackground = p.onBackground,
        surface = p.surface,
        onSurface = p.onSurface,
        surfaceContainer = p.surfaceContainer,
        surfaceContainerHigh = p.surfaceContainerHigh,
        surfaceContainerHighest = p.surfaceContainerHighest,
        surfaceVariant = p.surfaceContainer,
        onSurfaceVariant = p.textSecondary,
        outline = p.outline,
        outlineVariant = p.outlineVariant,
        error = Color(0xFFFF8A7A),
        errorContainer = Color(0xFF3D2422),
        onError = p.onPrimary,
        onErrorContainer = p.onErrorContainer,
        inverseSurface = Color(0xFFDFF3F4),
        inverseOnSurface = p.background,
        inversePrimary = Color(0xFF0FA3B1)
    )
}

// ---------- Font families ----------

val FontFamilyFredoka = FontFamily(
    Font(R.font.fredoka_medium, FontWeight.Medium),
    Font(R.font.fredoka_semibold, FontWeight.SemiBold)
)

val FontFamilyNunito = FontFamily(
    Font(R.font.nunito_regular, FontWeight.Normal),
    Font(R.font.nunito_semibold, FontWeight.SemiBold),
    Font(R.font.nunito_bold, FontWeight.Bold)
)

val FontFamilyLiterata = FontFamily(
    Font(R.font.literata_regular, FontWeight.Normal),
    Font(R.font.literata_medium, FontWeight.Medium)
)

val NoveluneTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamilyFredoka,
        fontWeight = FontWeight.SemiBold,
        fontSize = 42.sp,
        lineHeight = 50.sp,
        letterSpacing = (-0.6).sp
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamilyFredoka,
        fontWeight = FontWeight.SemiBold,
        fontSize = 34.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamilyFredoka,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 35.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamilyFredoka,
        fontWeight = FontWeight.SemiBold,
        fontSize = 23.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamilyFredoka,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.1).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamilyFredoka,
        fontWeight = FontWeight.Medium,
        fontSize = 17.sp,
        lineHeight = 24.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamilyFredoka,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamilyNunito,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 27.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamilyNunito,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 22.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamilyNunito,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamilyNunito,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamilyNunito,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamilyNunito,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.4.sp
    )
)

/** Expressive, hand-tuned motion tokens (Material 3 Expressive-style motion). */
object MotionTokens {
    // ---- durations (ms) ----
    const val SHORT = 150
    const val MEDIUM = 300
    const val LONG = 500

    // ---- easings (Material 3 curves) ----
    /** General-purpose standard curve: slow start, quick settle. */
    val EaseStandard: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    /** Content arriving: decelerate into place. */
    val EaseDecelerate: Easing = CubicBezierEasing(0f, 0f, 0f, 1f)
    /** Content leaving: accelerate away. */
    val EaseAccelerate: Easing = CubicBezierEasing(0.3f, 0f, 1f, 1f)

    // ---- tween helpers (pair a duration with the right curve) ----
    fun <T> ease(duration: Int = MEDIUM): TweenSpec<T> = tween(duration, easing = EaseStandard)
    fun <T> enter(duration: Int = MEDIUM): TweenSpec<T> = tween(duration, easing = EaseDecelerate)
    fun <T> exit(duration: Int = SHORT): TweenSpec<T> = tween(duration, easing = EaseAccelerate)

    // ---- springs ----
    /** Snappy, low-overshoot entrance/exit. */
    val Standard = androidx.compose.animation.core.spring<Float>(dampingRatio = 0.8f, stiffness = 420f)
    /** Springy hero moments — higher bounce, medium settle. */
    val Expressive = androidx.compose.animation.core.spring<Float>(dampingRatio = 0.6f, stiffness = 380f)
    /** Extra-bouncy delight — for morphs and goal celebrations. */
    val Bouncy = androidx.compose.animation.core.spring<Float>(dampingRatio = 0.45f, stiffness = 340f)
    /** Effects: no bounce, resolve fast. */
    val Effects = androidx.compose.animation.core.spring<Float>(dampingRatio = 1.0f, stiffness = 700f)
    /** Tap feedback: instant press, then a small pop-back overshoot on release. */
    val Tap = androidx.compose.animation.core.spring<Float>(dampingRatio = 0.55f, stiffness = 900f)
}

/**
 * Applies the active theme. [themeMode] is "system", "dark" or "light";
 * [amoled] swaps the dark background for true black.
 */
@Composable
fun NoveluneTheme(
    themeMode: String = "system",
    amoled: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val dark = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> systemDark
    }
    val palette = remember(dark, amoled) {
        when {
            !dark -> LightPalette
            amoled -> AmoledPalette
            else -> DarkPalette
        }
    }
    SideEffect { NoveluneColors.apply(palette) }
    MaterialTheme(
        colorScheme = noveluneScheme(palette),
        typography = NoveluneTypography,
        shapes = NoveluneShapes,
        content = content
    )
}
