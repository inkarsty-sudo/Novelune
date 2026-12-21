package com.novelune.ui.illustration

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.novelune.ui.theme.MotionTokens
import com.novelune.ui.theme.ExpressiveMotion
import com.novelune.ui.theme.NoveluneColors
import kotlin.math.cos
import kotlin.math.sin

private fun polarOutline(
    size: Size,
    insetPx: Float,
    radiusAt: (Float) -> Float,
    rotationRad: Float = 0f
): Outline {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f
    val maxR = ((minOf(w, h) / 2f) - insetPx).coerceAtLeast(1f)
    val points = ArrayList<Offset>(120)
    for (i in 0 until 120) {
        val t = i.toFloat() / 120f * 2f * Math.PI.toFloat() + rotationRad
        val rr = maxR * radiusAt(t)
        points.add(Offset(cx + rr * cos(t), cy + rr * sin(t)))
    }
    return Outline.Generic(smoothClosedPath(points))
}

/** Smooth Material 3 Expressive squircle (superellipse with n = 4.6). */
class SquircleShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val n = 4.6
        return polarOutline(size, insetPx = 0f, radiusAt = { t ->
            val cx = kotlin.math.abs(cos(t)).toDouble().pow(n)
            val sy = kotlin.math.abs(sin(t)).toDouble().pow(n)
            (1.0 / (cx + sy).pow(1.0 / n)).toFloat()
        })
    }
}

private fun Double.pow(exp: Double): Double = Math.pow(this, exp)

/** Symmetric scalloped cookie shape (M3 Expressive cookie family, never a pac-man wedge). */
class CookieShape(
    private val lobes: Int = 6,
    private val depth: Float = 0.13f
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val inset = with(density) { 2.dp.toPx() }
        val peak = (1f + depth)
        return polarOutline(size, insetPx = inset, radiusAt = { t ->
            (1f + depth * cos(lobes * t)) / peak
        })
    }
}

/** Four-leaf clover — classic Material 3 Expressive soft star-clover. */
class CloverShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val inset = with(density) { 1.5.dp.toPx() }
        return polarOutline(size, insetPx = inset, radiusAt = { t ->
            val base = 0.80f
            val amp = 0.20f
            (base + amp * cos(4f * t)) / (base + amp)
        })
    }
}

val SquircleShapeInstance = SquircleShape()
val CookieShapeInstance = CookieShape(6)
val CloverShapeInstance = CloverShape()

// ---------- Vector shape morphing on Canvas (radius interpolation) ----------

internal data class BlobShape(val lobes: Int, val base: Float, val amp: Float) {
    fun rAt(angle: Float): Float = (base + amp * cos(lobes * angle))
}

private val BLOB_FAMILY = listOf(
    BlobShape(lobes = 4, base = 1f, amp = 0f),             // Circle
    BlobShape(lobes = 4, base = 0.80f, amp = 0.20f),       // Soft 4-clover
    BlobShape(lobes = 6, base = 0.87f, amp = 0.13f),       // 6-scallop cookie
    BlobShape(lobes = 5, base = 0.80f, amp = 0.20f)        // 5-petal soft flower
)

/** Normalized radial blob path interpolated smoothly through [BLOB_FAMILY]. */
internal fun morphBlobPath(size: Size, cycleProgress: Float, rotationRad: Float = 0f, scaleFraction: Float = 1f): Path {
    val count = BLOB_FAMILY.size
    val raw = (cycleProgress % 1f + 1f) % 1f * count
    val idxA = raw.toInt().coerceIn(0, count - 1)
    val idxB = (idxA + 1) % count
    val localT = FastOutSlowInEasing.transform(raw - idxA)
    val a = BLOB_FAMILY[idxA]
    val b = BLOB_FAMILY[idxB]

    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f
    val maxR = (minOf(w, h) / 2f).coerceAtLeast(1f) * scaleFraction
    val pts = ArrayList<Offset>(96)
    for (i in 0 until 96) {
        val t = i.toFloat() / 96f * 2f * Math.PI.toFloat()
        val rA = a.rAt(t)
        val rB = b.rAt(t)
        val rNorm = rA * (1f - localT) + rB * localT
        // Keep outer radius within ~maxR: shapes have peak = base + amp
        val peakNorm = ((a.base + a.amp) * (1f - localT) + (b.base + b.amp) * localT).coerceAtLeast(0.4f)
        val r = maxR * (rNorm / peakNorm) * 0.96f
        val rr = t + rotationRad
        pts.add(Offset(cx + r * cos(rr), cy + r * sin(rr)))
    }
    return smoothClosedPath(pts)
}

/**
 * Material 3 Expressive morphing loading indicator: a single soft blob that
 * morphs between circle, clover, cookie and flower while gently turning.
 * Static when reduced motion is enabled.
 */
@Composable
fun MorphingLoadingIndicator(
    modifier: Modifier = Modifier,
    color: Color = NoveluneColors.Primary
) {
    val reduceMotion = reducedMotionEnabled()
    val transition = rememberInfiniteTransition(label = "ink-morph-loader")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(6400, easing = LinearEasing), RepeatMode.Restart),
        label = "phase"
    )
    val family = listOf(
        ExpressiveKind.Cookie7,
        ExpressiveKind.Clover4,
        ExpressiveKind.Sunny,
        ExpressiveKind.SoftBurst,
        ExpressiveKind.Flower5,
        ExpressiveKind.Cookie12,
        ExpressiveKind.Cookie7
    )
    val activePhase = if (reduceMotion) 0f else phase
    val segF = (activePhase * (family.size - 1)).coerceIn(0f, (family.size - 1).toFloat())
    val segIdx = segF.toInt().coerceAtMost(family.size - 2)
    val local = segF - segIdx
    val eased = ExpressiveMotion.EmphasizedStandard.transform(local)
    val from = family[segIdx]
    val to = family[segIdx + 1]
    // Gentle sway that loops seamlessly at phase=0 -> 1 without snapping rotation.
    val swayDeg = if (reduceMotion) 0f else kotlin.math.sin(activePhase * (2f * Math.PI.toFloat())) * 16f
    val shape = if (reduceMotion) inkShape(from) else morphShape(from, to, eased, rotationDeg = swayDeg)

    Canvas(modifier = modifier) {
        val d = minOf(size.width, size.height)
        if (d > 0f) {
            val outline = shape.createOutline(
                size = Size(d, d),
                layoutDirection = layoutDirection,
                density = this
            )
            if (outline is Outline.Generic) {
                withTransform({
                    translate(left = (size.width - d) * 0.5f, top = (size.height - d) * 0.5f)
                }) {
                    drawPath(path = outline.path, color = color)
                }
            }
        }
    }
}

/** Kept for existing callers — renders a compact morphing cookie/clover badge. */
@Composable
fun WaveLoader(
    modifier: Modifier = Modifier,
    color: Color = NoveluneColors.Primary,
    barCount: Int = 5,
    height: Dp = 24.dp,
    width: Dp = 64.dp
) {
    MorphingLoadingIndicator(
        modifier = modifier.width(width).height(height),
        color = color
    )
}

/**
 * Material 3 Expressive wavy linear progress indicator.
 * The active portion flows gently as a wave; respects reduced motion.
 */
@Composable
fun WavyProgressIndicator(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = NoveluneColors.Primary,
    trackColor: Color = NoveluneColors.SurfaceContainerHighest,
    height: Dp = 18.dp,
    flowing: Boolean = true
) {
    val reduceMotion = reducedMotionEnabled()
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = MotionTokens.effects(600f),
        label = "wavy-progress"
    )
    val flowEnabled = flowing && !reduceMotion && animated > 0.01f
    val phase: Float
    if (flowEnabled) {
        val transition = rememberInfiniteTransition(label = "progress-flow")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
            label = "progress-phase"
        )
        phase = p
    } else {
        phase = 0f
    }

    Canvas(modifier = modifier.height(height)) {
        val w = size.width
        val h = size.height
        val midY = h / 2f
        val strokeW = (h * 0.40f).coerceAtLeast(4.dp.toPx())
        val trackH = (h * 0.30f).coerceAtLeast(3.dp.toPx())
        val sidePad = h * 0.22f
        val usableW = (w - sidePad * 2f).coerceAtLeast(0f)

        // Track bar
        drawRoundRect(
            color = trackColor,
            topLeft = Offset(sidePad, midY - trackH / 2f),
            size = Size(usableW, trackH),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(trackH / 2f)
        )

        if (animated <= 0.004f || usableW <= 0f) return@Canvas

        // M3-style stop dot at far end of track
        drawCircle(
            color = trackColor,
            radius = strokeW * 0.46f,
            center = Offset(w - sidePad * 0.45f, midY)
        )

        val fillEnd = sidePad + usableW * animated
        val amp = ((h - strokeW) / 2f - 1.dp.toPx()).coerceAtLeast(1.dp.toPx())
        val wavePath = Path()
        val wavelength = (38.dp.toPx()).coerceAtLeast(16f)
        val samples = ((fillEnd - sidePad) / (wavelength / 18f)).toInt().coerceIn(8, 160)
        for (i in 0..samples) {
            val x = sidePad + (fillEnd - sidePad) * (i.toFloat() / samples)
            // taper amplitude smoothly at the very start and the growing tip
            val distToTip = (fillEnd - x)
            val distFromStart = (x - sidePad)
            val tipEnvelope = (distToTip / (wavelength * 0.45f)).coerceIn(0f, 1f)
            val startEnvelope = (distFromStart / (wavelength * 0.25f)).coerceIn(0f, 1f)
            val env = tipEnvelope * startEnvelope
            val theta = (x - sidePad) / wavelength * 2f * Math.PI.toFloat() - phase * 2f * Math.PI.toFloat()
            val y = midY + sin(theta) * amp * env
            if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
        }
        drawPath(
            path = wavePath,
            color = color,
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )
    }
}
