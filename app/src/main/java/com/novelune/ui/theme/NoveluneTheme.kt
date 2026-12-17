package com.novelune.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.Font
import com.novelune.R

/**
 * Novelune identity palette — midnight desk, teal ink, sparkles.
 * Flat only, no gradients/shadows/blurs.
 */
object NoveluneColors {
    val Background = Color(0xFF0B1A22)
    val Surface = Color(0xFF10242F)
    val SurfaceContainer = Color(0xFF14303A)
    val SurfaceContainerHigh = Color(0xFF1A3742)
    val SurfaceContainerHighest = Color(0xFF203F4A)
    val Outline = Color(0xFF22434E)
    val OutlineVariant = Color(0xFF1B323C)

    val Primary = Color(0xFF58DAD9)
    val OnPrimary = Color(0xFF05262B)
    val PrimaryContainer = Color(0xFF1C5B66)
    val OnPrimaryContainer = Color(0xFFA9F1EE)
    val Secondary = Color(0xFF2AA7B0)
    val Tertiary = Color(0xFF7EE8F2)

    val OnBackground = Color(0xFFDFF3F4)
    val OnSurface = Color(0xFFDFF3F4)
    val TextSecondary = Color(0xFF8FB2B8)
    val TextDim = Color(0xFF5F8A92)
    val OnErrorContainer = Color(0xFFFFC4BB)

    // Illustration / cover palette (teal tones from #0FA3B1 to #E0FAFA)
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

/** The app's single dark color scheme (dark-first). */
val NoveluneColorScheme: ColorScheme = darkColorScheme(
    primary = NoveluneColors.Primary,
    onPrimary = NoveluneColors.OnPrimary,
    primaryContainer = NoveluneColors.PrimaryContainer,
    onPrimaryContainer = NoveluneColors.OnPrimaryContainer,
    secondary = NoveluneColors.Secondary,
    tertiary = NoveluneColors.Tertiary,
    background = NoveluneColors.Background,
    onBackground = NoveluneColors.OnBackground,
    surface = NoveluneColors.Surface,
    onSurface = NoveluneColors.OnSurface,
    surfaceContainer = NoveluneColors.SurfaceContainer,
    surfaceContainerHigh = NoveluneColors.SurfaceContainerHigh,
    surfaceContainerHighest = NoveluneColors.SurfaceContainerHighest,
    surfaceVariant = NoveluneColors.SurfaceContainer,
    onSurfaceVariant = NoveluneColors.TextSecondary,
    outline = NoveluneColors.Outline,
    outlineVariant = NoveluneColors.OutlineVariant,
    error = Color(0xFFFF8A7A),
    errorContainer = Color(0xFF3D2422),
    onError = NoveluneColors.OnPrimary,
    onErrorContainer = NoveluneColors.OnErrorContainer,
    inverseSurface = Color(0xFFDFF3F4),
    inverseOnSurface = NoveluneColors.Background,
    inversePrimary = Color(0xFF0FA3B1)
)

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
        letterSpacing = 0.sp
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamilyFredoka,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 40.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamilyFredoka,
        fontWeight = FontWeight.SemiBold,
        fontSize = 27.sp,
        lineHeight = 34.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamilyFredoka,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 29.sp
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
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamilyNunito,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 26.sp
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
        letterSpacing = 0.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamilyNunito,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 15.sp
    )
)

/** Expressive, hand-tuned spring tokens (Material 3 Expressive-style motion). */
object MotionTokens {
    /** Snappy, low-overshoot entrance/exit. */
    val Standard = androidx.compose.animation.core.spring<Float>(dampingRatio = 0.8f, stiffness = 420f)
    /** Springy hero moments — higher bounce, medium settle. */
    val Expressive = androidx.compose.animation.core.spring<Float>(dampingRatio = 0.6f, stiffness = 380f)
    /** Extra-bouncy delight — for morphs and goal celebrations. */
    val Bouncy = androidx.compose.animation.core.spring<Float>(dampingRatio = 0.45f, stiffness = 340f)
    /** Effects: no bounce, resolve fast. */
    val Effects = androidx.compose.animation.core.spring<Float>(dampingRatio = 1.0f, stiffness = 700f)
}

@Composable
fun NoveluneTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NoveluneColorScheme,
        typography = NoveluneTypography,
        shapes = NoveluneShapes,
        content = content
    )
}
