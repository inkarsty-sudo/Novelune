package com.novelune.ui.illustration

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.StrokeCap
import com.novelune.domain.model.CoverMotif
import com.novelune.ui.theme.NoveluneColors
import kotlin.random.Random

/**
 * Procedural flat cover art, drawn in Canvas with a genre motif and a
 * palette shifted by the (book-seed) so covers vary slightly.
 * All artwork is flat — no gradients, no shadows.
 */
@Composable
fun BookCover(
    motif: CoverMotif,
    seed: Int,
    modifier: Modifier = Modifier
) {
    // deterministic variety from the book seed
    val rng = Random(seed)
    val hueShift = rng.nextFloat()
    val moonPhase = rng.nextFloat()

    val base = NoveluneColors.IllTeal1
    val low = NoveluneColors.IllTeal2
    val mid = NoveluneColors.IllTeal3
    val soft = NoveluneColors.IllTeal4
    val bright = NoveluneColors.IllTeal5
    val darkBg = NoveluneColors.IllMid

    Canvas(modifier = modifier) {
        val w = this.size.width
        val h = this.size.height
        fun u(x: Float, y: Float) = Offset(x * w, y * h)

        // panel background
        drawRect(darkBg, size = this.size)

        // soft teal horizon band (flat)
        drawRect(
            color = low,
            topLeft = u(0f, 0.66f),
            size = Size(w, h * 0.34f)
        )

        when (motif) {
            CoverMotif.MoonCastle -> drawMoonCastle(::u, w, h, rng, moonPhase, bright, mid, soft, darkBg)
            CoverMotif.CabinForest -> drawCabinForest(::u, w, h, rng, bright, mid, soft, darkBg)
            CoverMotif.Lighthouse -> drawLighthouse(::u, w, h, rng, soft, mid, darkBg)
            CoverMotif.Rocket -> drawRocket(::u, w, h, rng, bright, mid, soft)
            CoverMotif.Heart -> drawHeartCover(::u, w, h, rng, bright, mid, soft)
            CoverMotif.DarkTree -> drawDarkTree(::u, w, h, rng, soft, mid, darkBg)
        }

        // consistent bottom border strip (flat)
        drawRect(
            color = low,
            topLeft = u(0f, 0.9f),
            size = Size(w, h * 0.1f)
        )
    }
}

// ---------- motifs ----------

private fun DrawScope.drawMoonCastle(
    u: (Float, Float) -> Offset,
    w: Float, h: Float,
    rng: Random, moonPhase: Float,
    bright: Color, mid: Color, soft: Color, dark: Color
) {
    val moonCenter = u(0.68f, 0.26f)
    val moonR = w * 0.2f
    drawCircle(bright, radius = moonR, center = moonCenter)
    drawCircle(dark, radius = moonR * 0.72f, center = Offset(moonCenter.x - moonR * 0.38f, moonCenter.y - moonR * 0.22f))

    // tiny stars
    repeatStars(rng, w, h)

    // hills
    drawPath(Path().apply {
        moveTo(0f, h * 0.78f)
        quadraticTo(w * 0.28f, h * 0.62f, w * 0.55f, h * 0.74f)
        quadraticTo(w * 0.8f, h * 0.86f, w, h * 0.72f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }, color = mid)

    // castle silhouette
    val cx = w * 0.3f
    val base = h * 0.8f
    drawRect(dark, Offset(cx - w * 0.16f, base - h * 0.2f), Size(w * 0.32f, h * 0.2f))
    for (i in 0..3) {
        val tw = w * 0.045f
        val th = h * (0.10f + i * 0.02f)
        val tx = cx - w * 0.14f + i * w * 0.09f
        drawRect(dark, Offset(tx, base - th - h * 0.04f), Size(tw, th + h * 0.04f))
        drawRect(dark, Offset(tx - tw * 0.25f, base - th - h * 0.065f), Size(tw * 1.5f, h * 0.03f))
    }
    // windows (flat teal)
    drawRoundRect(soft, Offset(cx - w * 0.03f, base - h * 0.15f), Size(w * 0.05f, h * 0.09f), CornerRadius(3f))
}

private fun DrawScope.drawCabinForest(
    u: (Float, Float) -> Offset,
    w: Float, h: Float,
    rng: Random, bright: Color, mid: Color, soft: Color, dark: Color
) {
    val moonCenter = u(0.7f, 0.22f)
    val moonR = w * 0.17f
    drawCircle(bright, radius = moonR, center = moonCenter)
    drawCircle(dark, radius = moonR * 0.72f, center = Offset(moonCenter.x - moonR * 0.36f, moonCenter.y - moonR * 0.2f))
    repeatStars(rng, w, h)

    // pine trees (two sides)
    for (i in 0..1) {
        val tx = if (i == 0) w * 0.12f else w * 0.78f
        val tw = w * (0.14f + i * 0.04f)
        val ty = h * (0.58f + i * 0.05f)
        drawTriangle(
            Offset(tx, ty - h * 0.32f), tw, ty + h * 0.3f, mid
        )
        drawRect(dark, Offset(tx - tw * 0.09f, ty + h * 0.22f), Size(tw * 0.18f, h * 0.1f))
    }

    // cabin (flat)
    val cx = w * 0.46f
    val cy = h * 0.72f
    drawRect(dark, Offset(cx - w * 0.12f, cy - h * 0.1f), Size(w * 0.24f, h * 0.2f))
    drawTriangle(Offset(cx, cy - h * 0.24f), w * 0.17f, cy - h * 0.1f, soft)
    drawRoundRect(soft, Offset(cx - w * 0.035f, cy - h * 0.02f), Size(w * 0.07f, h * 0.12f), CornerRadius(3f))

    // smoke wisp
    drawPath(
        Path().apply {
            moveTo(cx + w * 0.05f, cy - h * 0.2f)
            quadraticTo(cx + w * 0.1f, cy - h * 0.32f, cx + w * 0.02f, cy - h * 0.4f)
            quadraticTo(cx - w * 0.06f, cy - h * 0.33f, cx + w * 0.05f, cy - h * 0.2f)
        },
        color = soft
    )
}

private fun DrawScope.drawLighthouse(
    u: (Float, Float) -> Offset,
    w: Float, h: Float,
    rng: Random, soft: Color, mid: Color, dark: Color
) {
    val cx = w * 0.5f
    // moon
    drawCircle(soft, radius = w * 0.13f, center = u(0.72f, 0.24f))

    // waves
    drawWaveLine(0f, h * 0.78f, w, mid)
    drawWaveLine(0f, h * 0.86f, w, soft)

    // lighthouse tower
    drawPath(
        Path().apply {
            moveTo(cx - w * 0.13f, h * 0.74f)
            lineTo(cx - w * 0.085f, h * 0.42f)
            lineTo(cx + w * 0.085f, h * 0.42f)
            lineTo(cx + w * 0.13f, h * 0.74f)
            close()
        },
        color = soft
    )
    drawRect(dark, Offset(cx - w * 0.1f, h * 0.36f), Size(w * 0.2f, h * 0.07f))
    drawRect(mid, Offset(cx - w * 0.075f, h * 0.3f), Size(w * 0.15f, h * 0.06f))
    drawRect(soft, Offset(cx - w * 0.02f, h * 0.26f), Size(w * 0.04f, h * 0.04f))
    // lamp glow (flat circle)
    drawCircle(soft, radius = w * 0.035f, center = Offset(cx, h * 0.29f))
    // door
    drawRoundRect(dark, Offset(cx - w * 0.032f, h * 0.62f), Size(w * 0.064f, h * 0.1f), CornerRadius(4f))
    // bands
    drawRect(mid, Offset(cx - w * 0.105f, h * 0.5f), Size(w * 0.21f, h * 0.045f))
    drawRect(mid, Offset(cx - w * 0.11f, h * 0.64f), Size(w * 0.22f, h * 0.045f))

    // light beam (flat triangle from the lamp toward the right edge)
    val beamTip = Offset(cx, h * 0.26f)
    drawPath(
        Path().apply {
            moveTo(beamTip.x, beamTip.y)
            lineTo(w, h * 0.08f)
            lineTo(w, h * 0.46f)
            close()
        },
        color = soft.copy(alpha = 0.26f)
    )
}

private fun DrawScope.drawRocket(
    u: (Float, Float) -> Offset,
    w: Float, h: Float,
    rng: Random, bright: Color, mid: Color, soft: Color
) {
    // planet + ring
    drawCircle(mid, radius = w * 0.2f, center = u(0.78f, 0.32f))
    drawCircle(soft, radius = w * 0.07f, center = u(0.72f, 0.27f))
    drawPath(
        Path().apply {
            moveTo(w * 0.45f, h * 0.46f)
            quadraticTo(w * 0.78f, h * 0.02f, w * 1.05f, h * 0.40f)
            quadraticTo(w * 0.78f, h * 0.58f, w * 0.45f, h * 0.46f)
        },
        color = soft.copy(alpha = 0.35f)
    )

    // rocket
    val rx = w * 0.32f
    val ry = h * 0.62f
    drawCircle(bright, radius = w * 0.05f, center = Offset(rx, ry - h * 0.14f))
    drawPath(
        Path().apply {
            moveTo(rx - w * 0.085f, ry + h * 0.1f)
            quadraticTo(rx - w * 0.1f, ry - h * 0.12f, rx, ry - h * 0.22f)
            quadraticTo(rx + w * 0.1f, ry - h * 0.12f, rx + w * 0.085f, ry + h * 0.1f)
            close()
        },
        color = bright
    )
    drawRoundRect(
        mid, Offset(rx - w * 0.055f, ry - h * 0.04f), Size(w * 0.11f, h * 0.08f), CornerRadius(w * 0.03f)
    )
    // fins
    drawPath(Path().apply {
        moveTo(rx - w * 0.085f, ry + h * 0.02f)
        lineTo(rx - w * 0.16f, ry + h * 0.16f)
        lineTo(rx - w * 0.085f, ry + h * 0.12f)
        close()
    }, color = mid)
    drawPath(Path().apply {
        moveTo(rx + w * 0.085f, ry + h * 0.02f)
        lineTo(rx + w * 0.16f, ry + h * 0.16f)
        lineTo(rx + w * 0.085f, ry + h * 0.12f)
        close()
    }, color = mid)
    // window
    drawCircle(soft, radius = w * 0.028f, center = Offset(rx, ry - h * 0.06f))

    // stars
    repeatStars(rng, w, h)
}

private fun DrawScope.drawHeartCover(
    u: (Float, Float) -> Offset,
    w: Float, h: Float,
    rng: Random, bright: Color, mid: Color, soft: Color
) {
    repeatStars(rng, w, h)

    // small moon
    drawCircle(bright, radius = w * 0.11f, center = u(0.22f, 0.28f))
    drawCircle(soft, radius = w * 0.04f, center = u(0.18f, 0.24f))

    // heart — flat two-circle + triangle
    val cx = w * 0.56f
    val cy = h * 0.42f
    val scale = w * 0.30f
    drawCircle(bright, radius = scale * 0.48f, center = Offset(cx - scale * 0.42f, cy - scale * 0.22f))
    drawCircle(bright, radius = scale * 0.48f, center = Offset(cx + scale * 0.42f, cy - scale * 0.22f))
    drawPath(
        Path().apply {
            moveTo(cx - scale * 0.82f, cy + scale * 0.02f)
            quadraticTo(cx, cy + scale * 1.08f, cx + scale * 0.82f, cy + scale * 0.02f)
            close()
        },
        color = bright
    )
    // shine
    drawCircle(soft, radius = scale * 0.14f, center = Offset(cx - scale * 0.3f, cy - scale * 0.32f))
}

private fun DrawScope.drawDarkTree(
    u: (Float, Float) -> Offset,
    w: Float, h: Float,
    rng: Random, soft: Color, mid: Color, dark: Color
) {
    repeatStars(rng, w, h)

    // crescent moon
    drawCircle(soft, radius = w * 0.18f, center = u(0.72f, 0.28f))
    drawCircle(dark, radius = w * 0.14f, center = u(0.66f, 0.23f))

    // bare tree silhouette
    val baseX = w * 0.34f
    val baseY = h * 0.92f
    drawPath(
        Path().apply {
            moveTo(baseX - w * 0.02f, baseY)
            lineTo(baseX - w * 0.015f, h * 0.5f)
            quadraticTo(baseX - w * 0.01f, h * 0.4f, baseX + w * 0.03f, h * 0.33f)
            quadraticTo(baseX + w * 0.12f, h * 0.28f, baseX + w * 0.2f, h * 0.26f)
            lineTo(baseX + w * 0.17f, h * 0.34f)
            quadraticTo(baseX + w * 0.08f, h * 0.4f, baseX + w * 0.04f, h * 0.47f)
            quadraticTo(baseX + w * 0.01f, h * 0.52f, baseX + w * 0.018f, h * 0.68f)
            lineTo(baseX + w * 0.02f, baseY)
            close()
        },
        color = dark
    )
    // small branch path strokes
    drawLine(dark, Offset(baseX - w * 0.012f, h * 0.55f), Offset(baseX - w * 0.14f, h * 0.38f), strokeWidth = w * 0.018f)
    drawLine(dark, Offset(baseX + w * 0.02f, h * 0.6f), Offset(baseX + w * 0.12f, h * 0.44f), strokeWidth = w * 0.014f)
}

// ---------- shared helpers ----------

private fun DrawScope.repeatStars(rng: Random, w: Float, h: Float) {
    repeat(5) {
        val x = w * (0.08f + rng.nextFloat() * 0.84f)
        val y = h * (0.08f + rng.nextFloat() * 0.3f)
        val radius = w * (0.012f + rng.nextFloat() * 0.02f)
        drawPath(sparklePath(x, y, radius), color = Color(0xFFE0FAFA).copy(alpha = 0.55f + rng.nextFloat() * 0.4f))
    }
}

private fun DrawScope.drawWaveLine(x0: Float, y: Float, width: Float, color: Color) {
    val path = Path()
    val points = 32
    path.moveTo(x0, y)
    for (i in 0..points) {
        val t = i.toFloat() / points.toFloat()
        val x = x0 + t * width
        val yy = y + kotlin.math.sin((t * Math.PI * 4).toDouble()).toFloat() * 4f
        path.lineTo(x, yy)
    }
    drawPath(
        path,
        color = color,
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.5f, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawTriangle(tip: Offset, bottomWidth: Float, bottomY: Float, color: Color, baseTip: Offset? = null) {
    val path = Path()
    if (baseTip != null) {
        // beam-style triangle from a single tip to a wide base
        path.moveTo(tip.x, tip.y)
        path.lineTo(baseTip.x - bottomWidth, baseTip.y)
        path.lineTo(baseTip.x + bottomWidth, baseTip.y)
        path.close()
    } else {
        path.moveTo(tip.x, tip.y)
        path.lineTo(tip.x - bottomWidth / 2f, bottomY)
        path.lineTo(tip.x + bottomWidth / 2f, bottomY)
        path.close()
    }
    drawPath(path, color = color)
}
