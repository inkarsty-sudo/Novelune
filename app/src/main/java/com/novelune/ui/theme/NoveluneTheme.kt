package com.novelune.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novelune.R

/**
 * UI-chrome colors for one theme variant. Illustration/cover colors are NOT
 * part of this — artwork stays fixed across themes.
 * Flat, editorial surfaces; hairlines only when a divider earns its place.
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
    val onErrorContainer: Color,
    val dangerContainer: Color,
    val dangerContent: Color
)

/** Midnight desk — the original dark identity. */
private val DarkPalette = NovelunePalette(
    light = false,
    background = Color(0xFF0B1A22),
    surface = Color(0xFF10242F),
    surfaceContainer = Color(0xFF14303A),
    surfaceContainerHigh = Color(0xFF1A3742),
    surfaceContainerHighest = Color(0xFF203F4A),
    outline = Color(0xFF2C4E5A),
    outlineVariant = Color(0xFF1E3844),
    primary = Color(0xFF58DAD9),
    onPrimary = Color(0xFF05262B),
    primaryContainer = Color(0xFF1C5B66),
    onPrimaryContainer = Color(0xFFA9F1EE),
    secondary = Color(0xFF2AA7B0),
    tertiary = Color(0xFF7EE8F2),
    onBackground = Color(0xFFDFF3F4),
    onSurface = Color(0xFFDFF3F4),
    textSecondary = Color(0xFF8FB2B8),
    textDim = Color(0xFF5F8A92),
    onErrorContainer = Color(0xFFFFC4BB),
    dangerContainer = Color(0xFF4B2824),
    dangerContent = Color(0xFFFFB4A6)
)

/** Daylight desk — warm paper with deep teal ink. */
private val LightPalette = NovelunePalette(
    light = true,
    background = Color(0xFFF4F3EE),
    surface = Color(0xFFFCFBF7),
    surfaceContainer = Color(0xFFECEEE8),
    surfaceContainerHigh = Color(0xFFE1E7E2),
    surfaceContainerHighest = Color(0xFFD4DFDB),
    outline = Color(0xFFB2C3C0),
    outlineVariant = Color(0xFFD5E0DC),
    primary = Color(0xFF0D7F89),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC3E8E7),
    onPrimaryContainer = Color(0xFF07363B),
    secondary = Color(0xFF17808A),
    tertiary = Color(0xFF0A7580),
    onBackground = Color(0xFF12262C),
    onSurface = Color(0xFF12262C),
    textSecondary = Color(0xFF4B666C),
    textDim = Color(0xFF718B90),
    onErrorContainer = Color(0xFF7A2E24),
    dangerContainer = Color(0xFFF7DDD7),
    dangerContent = Color(0xFFA33528)
)

/** AMOLED-friendly dark: true-black background, surfaces lifted a touch for separation. */
private val AmoledPalette = DarkPalette.copy(
    background = Color.Black,
    surface = Color(0xFF0C1C24),
    surfaceContainer = Color(0xFF122A34)
)

/**
 * Novelune identity palette — backed by snapshot state so a theme switch
 * repaints the whole app. Fixed artwork tokens below never change with theme.
 */
object NoveluneColors {
    private var palette by androidx.compose.runtime.mutableStateOf(DarkPalette)

    /** Applied by [NoveluneTheme] on every theme change. */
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
    val DangerContainer: Color get() = palette.dangerContainer
    val DangerContent: Color get() = palette.dangerContent

    // Fixed illustration / cover palette
    val IllTeal1 = Color(0xFF0FA3B1)
    val IllTeal2 = Color(0xFF2FBBBD)
    val IllTeal3 = Color(0xFF58D5CB)
    val IllTeal4 = Color(0xFF9FE9E6)
    val IllTeal5 = Color(0xFFE0FAFA)
    val IllDark = Color(0xFF0B1A22)
    val IllMid = Color(0xFF123642)

    // Warm accents for artwork (midnight desk)
    val Cream = Color(0xFFF6EFE1)
    val Coral = Color(0xFFE8907A)
    val WarmGlow = Color(0xFFF2C46C)
}

/** Shape language: generous, organic corners; pills reserved for compact controls. */
val NoveluneShapes = Shapes(
    extraLarge = RoundedCornerShape(28.dp),
    large = RoundedCornerShape(24.dp),
    medium = RoundedCornerShape(18.dp),
    small = RoundedCornerShape(12.dp),
    extraSmall = RoundedCornerShape(8.dp)
)

/** Material 3 scheme built from the given palette. */
fun noveluneScheme(p: NovelunePalette): ColorScheme = if (p.light) {
    lightColorScheme(
        primary = p.primary,
        onPrimary = p.onPrimary,
        primaryContainer = p.primaryContainer,
        onPrimaryContainer = p.onPrimaryContainer,
        secondary = p.secondary,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFD7EAE8),
        onSecondaryContainer = Color(0xFF0B3D41),
        tertiary = p.tertiary,
        onTertiary = Color.White,
        background = p.background,
        onBackground = p.onBackground,
        surface = p.surface,
        onSurface = p.onSurface,
        surfaceDim = Color(0xFFE4E7E1),
        surfaceBright = p.surface,
        surfaceContainerLowest = p.surface,
        surfaceContainerLow = p.background,
        surfaceContainer = p.surfaceContainer,
        surfaceContainerHigh = p.surfaceContainerHigh,
        surfaceContainerHighest = p.surfaceContainerHighest,
        surfaceVariant = p.surfaceContainer,
        onSurfaceVariant = p.textSecondary,
        outline = p.outline,
        outlineVariant = p.outlineVariant,
        error = Color(0xFFA33528),
        errorContainer = p.dangerContainer,
        onError = Color.White,
        onErrorContainer = p.dangerContent,
        inverseSurface = Color(0xFF142A32),
        inverseOnSurface = Color(0xFFE4F3F3),
        inversePrimary = Color(0xFF6CE2DF),
        scrim = Color.Black,
        shadow = Color.Black
    )
} else {
    darkColorScheme(
        primary = p.primary,
        onPrimary = p.onPrimary,
        primaryContainer = p.primaryContainer,
        onPrimaryContainer = p.onPrimaryContainer,
        secondary = p.secondary,
        onSecondary = Color(0xFF032326),
        secondaryContainer = Color(0xFF16444C),
        onSecondaryContainer = Color(0xFFB5EEEC),
        tertiary = p.tertiary,
        onTertiary = Color(0xFF04282C),
        background = p.background,
        onBackground = p.onBackground,
        surface = p.surface,
        onSurface = p.onSurface,
        surfaceDim = p.background,
        surfaceBright = p.surfaceContainerHighest,
        surfaceContainerLowest = p.background,
        surfaceContainerLow = p.surface,
        surfaceContainer = p.surfaceContainer,
        surfaceContainerHigh = p.surfaceContainerHigh,
        surfaceContainerHighest = p.surfaceContainerHighest,
        surfaceVariant = p.surfaceContainer,
        onSurfaceVariant = p.textSecondary,
        outline = p.outline,
        outlineVariant = p.outlineVariant,
        error = Color(0xFFFF8A7A),
        errorContainer = p.dangerContainer,
        onError = p.onPrimary,
        onErrorContainer = p.dangerContent,
        inverseSurface = Color(0xFFDFF3F4),
        inverseOnSurface = p.background,
        inversePrimary = Color(0xFF0E8C96),
        scrim = Color.Black,
        shadow = Color.Black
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
        fontSize = 40.sp,
        lineHeight = 48.sp,
        letterSpacing = (-0.4).sp
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamilyFredoka,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.2).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamilyFredoka,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 35.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamilyFredoka,
        fontWeight = FontWeight.SemiBold,
        fontSize = 23.sp,
        lineHeight = 30.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamilyFredoka,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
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
        fontSize = 14.5.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamilyNunito,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 25.sp,
        letterSpacing = 0.1.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamilyNunito,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.1.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamilyNunito,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.1.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamilyNunito,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamilyNunito,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.1.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamilyNunito,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.1.sp
    )
)

/**
 * Material 3 Expressive motion tokens.
 *
 * Spatial motion (position, size, scale, corner radius, rotation) uses springs
 * that are allowed to overshoot and settle naturally (damping 0.45–0.8).
 * Effects motion (alpha, color, scrim opacity) uses critically-damped springs
 * or clean tweens that NEVER bounce.
 */
object MotionTokens {
    const val SHORT = 150
    const val MEDIUM = 300
    const val LONG = 500

    val EaseStandard: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val EaseDecelerate: Easing = CubicBezierEasing(0f, 0f, 0f, 1f)
    val EaseAccelerate: Easing = CubicBezierEasing(0.3f, 0f, 1f, 1f)

    fun <T> ease(duration: Int = MEDIUM): TweenSpec<T> = tween(duration, easing = EaseStandard)
    fun <T> enter(duration: Int = MEDIUM): TweenSpec<T> = tween(duration, easing = EaseDecelerate)
    fun <T> exit(duration: Int = SHORT): TweenSpec<T> = tween(duration, easing = EaseAccelerate)

    /** Spatial spring: movement & geometry, allowed to overshoot. */
    fun <T> spatial(
        damping: Float = 0.9f,
        stiffness: Float = 480f,
        threshold: T? = null
    ): SpringSpec<T> = spring(dampingRatio = damping, stiffness = stiffness, visibilityThreshold = threshold)

    /** Effects spring: alpha/color, critically damped, snappy settle (damping 1.0). */
    fun <T> effects(stiffness: Float = 1200f): SpringSpec<T> =
        spring(dampingRatio = 1f, stiffness = stiffness)

    fun <T> smoothSpatial(): SpringSpec<T> = spatial(damping = 0.92f, stiffness = 620f)
    fun <T> expressiveSpatial(): SpringSpec<T> = spatial(damping = 0.9f, stiffness = 420f)
    fun <T> bouncySpatial(): SpringSpec<T> = spatial(damping = 0.92f, stiffness = 360f)

    /** IntOffset spatial spring with pixel threshold — for slides & shared-axis moves. */
    fun spatialIntOffset(damping: Float = 0.92f, stiffness: Float = 520f): SpringSpec<IntOffset> =
        spring(
            dampingRatio = damping,
            stiffness = stiffness,
            visibilityThreshold = IntOffset.VisibilityThreshold
        )

    // Float getters kept for existing callers passing a spec directly.
    val Standard: SpringSpec<Float> get() = spatial(0.92f, 420f)
    val Expressive: SpringSpec<Float> get() = expressiveSpatial()
    val Bouncy: SpringSpec<Float> get() = bouncySpatial()
    val Effects: SpringSpec<Float> get() = effects(1200f)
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
    val palette = rememberThemePalette(dark, amoled)
    NoveluneColors.apply(palette)
    MaterialTheme(
        colorScheme = noveluneScheme(palette),
        typography = NoveluneTypography,
        shapes = NoveluneShapes,
        content = content
    )
}

@Composable
private fun rememberThemePalette(dark: Boolean, amoled: Boolean): NovelunePalette =
    androidx.compose.runtime.remember(dark, amoled) {
        when {
            !dark -> LightPalette
            amoled -> AmoledPalette
            else -> DarkPalette
        }
    }
