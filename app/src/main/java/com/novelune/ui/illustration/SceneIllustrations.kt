package com.novelune.ui.illustration

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import com.novelune.ui.theme.MotionTokens
import com.novelune.ui.theme.NoveluneColors
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private val NibInk = Color(0xFF1D7A84)
private val NibInkFresh = Color(0xFF269BA6)
private val SheetEdge = Color(0xFFD5CBB6)
private val HoleColor = Color(0xFFC9BFA9)
private val MarginBlue = Color(0xFFCFE2E4)
private val DarkMoonBody = Color(0xFF102B36)
private val OrbitTeal = Color(0xFF4B8992)
private val OrbitCross = Color(0xFF2C6370)
private val ConstellationTeal = Color(0xFF9ADBD8)
private val IndexBarColor = Color(0xFF2A4E5B)

private fun bezierPoints(p0: Offset, p1: Offset, p2: Offset, p3: Offset, steps: Int): List<Offset> =
    (0..steps).map { i ->
        val t = i.toFloat() / steps
        val m = 1f - t
        Offset(
            x = m * m * m * p0.x + 3 * m * m * t * p1.x + 3 * m * t * t * p2.x + t * t * t * p3.x,
            y = m * m * m * p0.y + 3 * m * m * t * p1.y + 3 * m * t * t * p2.y + t * t * t * p3.y
        )
    }

/**
 * Fountain-pen flourish on lined notebook paper — the nib draws an ink wave along the
 * curve and turns with the curve's tangent as [progress] goes 0..1.
 * Replaces the stock illustration on the pen-name page.
 */
@Composable
fun NibIllustration(
    progress: Float = 1f,
    modifier: Modifier = Modifier
) {
    val reduceMotion = reducedMotionEnabled()
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = MotionTokens.spatial(damping = 0.85f, stiffness = 180f),
        label = "nib-draw-progress"
    )
    val p = if (reduceMotion) progress.coerceIn(0f, 1f) else animated.coerceIn(0f, 1f)

    ArtCanvas(designW = 300f, designH = 210f, modifier = modifier) { w, h ->
        val px = w * 0.16f
        val py = h * 0.14f
        val pw = w * 0.68f
        val ph = h * 0.74f

        // Soft tonal drop edge so cream paper stands out from Daylight paper backgrounds
        drawRoundRect(
            color = Color(0xFF102B36).copy(alpha = 0.07f),
            topLeft = Offset(px, py + h * 0.014f),
            size = Size(pw, ph),
            cornerRadius = CornerRadius(w * 0.035f)
        )
        drawRoundRect(
            color = Art.PaperCream,
            topLeft = Offset(px, py),
            size = Size(pw, ph),
            cornerRadius = CornerRadius(w * 0.035f)
        )
        drawRoundRect(
            color = SheetEdge,
            topLeft = Offset(px, py),
            size = Size(pw, ph),
            cornerRadius = CornerRadius(w * 0.035f),
            style = Stroke(width = w * 0.004f)
        )

        // Ruled lines
        for (i in 0 until 5) {
            val yy = py + ph * 0.26f + i * ph * 0.13f
            drawLine(
                color = Art.PaperLine,
                start = Offset(px + pw * 0.12f, yy),
                end = Offset(px + pw * 0.88f, yy),
                strokeWidth = w * 0.004f
            )
        }
        // Pale blue margin rule (classic notebook)
        drawLine(
            color = MarginBlue,
            start = Offset(px + pw * 0.22f, py + ph * 0.1f),
            end = Offset(px + pw * 0.22f, py + ph * 0.9f),
            strokeWidth = w * 0.005f
        )
        // Binding holes on left edge
        for (i in 0 until 7) {
            val yy = py + ph * 0.12f + i * ph * 0.12f
            drawCircle(color = HoleColor, radius = w * 0.013f, center = Offset(px + pw * 0.055f, yy))
        }

        val p0 = Offset(px + pw * 0.30f, py + ph * 0.60f)
        val p1 = Offset(px + pw * 0.42f, py + ph * 0.34f)
        val p2 = Offset(px + pw * 0.58f, py + ph * 0.78f)
        val p3 = Offset(px + pw * 0.70f, py + ph * 0.46f)
        val firstCurve = bezierPoints(p0, p1, p2, p3, 50)
        val tail = bezierPoints(
            p3,
            Offset(px + pw * 0.82f, py + ph * 0.24f),
            Offset(px + pw * 0.86f, py + ph * 0.58f),
            Offset(px + pw * 0.69f, py + ph * 0.62f),
            40
        ).drop(1)
        val fullInk = firstCurve + tail

        val upto = (fullInk.size * p).toInt().coerceIn(2, fullInk.size)
        val shown = fullInk.subList(0, upto)
        val inkPath = Path().apply {
            moveTo(shown.first().x, shown.first().y)
            for (i in 1 until shown.size) lineTo(shown[i].x, shown[i].y)
        }
        strokePath(inkPath, if (p < 0.5f) NibInkFresh else NibInk, width = w * 0.014f)

        // Nib tip at the end of drawn stroke, rotated along tangent angle
        val endPt = shown.last()
        val prevPt = shown[maxOf(0, shown.size - 4)]
        val dx = endPt.x - prevPt.x
        val dy = endPt.y - prevPt.y
        val angDeg = Math.toDegrees(atan2(dy, dx).toDouble()).toFloat()

        withTransform({
            translate(left = endPt.x, top = endPt.y)
            rotate(degrees = angDeg, pivot = Offset.Zero)
        }) {
            // Local frame: nib tip at (0, 0), body along -x. Matches flat geometric artwork.
            val nibLen = h * 0.19f
            val barrelEnd = -nibLen * 2.1f

            // Barrel with rounded cap end (slightly tapered)
            val barrel = Path().apply {
                moveTo(barrelEnd, -nibLen * 0.36f)
                lineTo(-nibLen * 0.92f, -nibLen * 0.42f)
                lineTo(-nibLen * 0.92f, nibLen * 0.42f)
                lineTo(barrelEnd, nibLen * 0.36f)
                quadraticTo(barrelEnd - nibLen * 0.24f, 0f, barrelEnd, -nibLen * 0.36f)
                close()
            }
            drawPath(barrel, color = Art.FrameTeal)

            // Subtle barrel sheen stripe
            drawLine(
                color = Art.PaperCream.copy(alpha = 0.16f),
                start = Offset(barrelEnd + nibLen * 0.16f, -nibLen * 0.18f),
                end = Offset(-nibLen * 1.05f, -nibLen * 0.22f),
                strokeWidth = nibLen * 0.05f,
                cap = StrokeCap.Round
            )

            // Gold collar band at nib base
            val collar = Path().apply {
                moveTo(-nibLen * 1.12f, -nibLen * 0.40f)
                lineTo(-nibLen * 0.94f, -nibLen * 0.40f)
                lineTo(-nibLen * 0.94f, nibLen * 0.40f)
                lineTo(-nibLen * 1.12f, nibLen * 0.40f)
                close()
            }
            drawPath(collar, color = Art.MoonGold)

            // Clean gold nib body
            val nib = Path().apply {
                moveTo(-nibLen * 0.96f, -nibLen * 0.40f)
                quadraticTo(-nibLen * 0.42f, -nibLen * 0.30f, 0f, 0f)
                quadraticTo(-nibLen * 0.42f, nibLen * 0.30f, -nibLen * 0.96f, nibLen * 0.40f)
                lineTo(-nibLen * 1.06f, nibLen * 0.40f)
                lineTo(-nibLen * 1.06f, -nibLen * 0.40f)
                close()
            }
            drawPath(nib, color = Art.MoonGold)

            // Nib slit and breather hole
            drawLine(
                color = Art.NibDetail,
                start = Offset(-0.04f * nibLen, 0f),
                end = Offset(-nibLen * 0.55f, 0f),
                strokeWidth = w * 0.004f
            )
            drawCircle(color = Art.NibDetail, radius = nibLen * 0.075f, center = Offset(-nibLen * 0.55f, 0f))
        }
    }
}

/** Friendly alias for the pen-name flourish. */
@Composable
fun InkFlourishScene(progress: Float = 1f, modifier: Modifier = Modifier) =
    NibIllustration(progress = progress, modifier = modifier)

/**
 * Story Bible header plate — celestial star-chart medallion (story-arc constellation,
 * crescent, dashed orbit ring) beside five moon phases of a novel. Replaces stock art.
 */
@Composable
fun StoryBibleIllustration(modifier: Modifier = Modifier) {
    val reduceMotion = reducedMotionEnabled()
    val orbitRot = if (reduceMotion) 0f else {
        val transition = rememberInfiniteTransition(label = "bible-orbit")
        val r by transition.animateFloat(
            initialValue = 0f,
            targetValue = 2f * Math.PI.toFloat(),
            animationSpec = infiniteRepeatable(tween(42000, easing = LinearEasing), RepeatMode.Restart),
            label = "bible-orbit-rot"
        )
        r
    }

    ArtCanvas(designW = 320f, designH = 150f, modifier = modifier) { w, h ->
        val cx = w * 0.30f
        val cy = h * 0.48f
        val r = h * 0.40f

        // Outer dashed orbit ring (turns very slowly)
        val ringR = r * 1.13f
        val segs = 20
        for (i in 0 until segs) {
            val a0 = orbitRot + i * (2f * Math.PI.toFloat() / segs)
            val segArc = 4f * (2f * Math.PI.toFloat() / 120f)
            val seg = Path().apply {
                for (k in 0..5) {
                    val a = a0 + segArc * (k / 5f)
                    val px = cx + cos(a) * ringR
                    val py = cy + sin(a) * ringR
                    if (k == 0) moveTo(px, py) else lineTo(px, py)
                }
            }
            strokePath(seg, OrbitTeal, width = h * 0.005f)
        }

        // Star-chart medallion disc
        drawCircle(color = Art.SkyTop, radius = r, center = Offset(cx, cy))
        drawCircle(
            color = Art.MoonGold,
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = h * 0.012f)
        )
        val r2 = r * 0.86f
        drawCircle(
            color = OrbitTeal,
            radius = r2,
            center = Offset(cx, cy),
            style = Stroke(width = h * 0.006f)
        )
        drawLine(OrbitCross, Offset(cx - r * 0.88f, cy), Offset(cx + r * 0.88f, cy), strokeWidth = h * 0.005f)
        drawLine(OrbitCross, Offset(cx, cy - r * 0.88f), Offset(cx, cy + r * 0.88f), strokeWidth = h * 0.005f)

        withTransform({ rotate(degrees = -20f, pivot = Offset(cx, cy)) }) {
            drawOval(
                color = OrbitTeal,
                topLeft = Offset(cx - r * 0.84f, cy - r * 0.26f),
                size = Size(r * 1.68f, r * 0.52f),
                style = Stroke(width = h * 0.006f)
            )
        }

        // Story-arc constellation
        val cstars = listOf(
            Offset(cx - r * 0.48f, cy + r * 0.12f),
            Offset(cx - r * 0.20f, cy - r * 0.28f),
            Offset(cx + r * 0.18f, cy - r * 0.08f),
            Offset(cx + r * 0.52f, cy - r * 0.34f)
        )
        for (i in 0 until cstars.size - 1) {
            drawLine(ConstellationTeal, cstars[i], cstars[i + 1], strokeWidth = h * 0.006f)
        }
        cstars.forEachIndexed { i, s ->
            drawStar4(s.x, s.y, h * (if (i == 0 || i == 3) 0.028f else 0.022f), if (i == 3) Art.MoonGold else Art.PaperCream)
        }
        drawCrescent(cx - r * 0.42f, cy - r * 0.46f, r * 0.15f, Art.MoonGold, 0.5f, -0.15f, 0.9f)

        // Five moon phases on the right (new → crescent → quarter → gibbous → full)
        val mx = w * 0.64f
        val covers = listOf(1.0f, 0.74f, 0.5f, 0.24f, 0.0f)
        val barLens = listOf(w * 0.22f, w * 0.18f, w * 0.26f, w * 0.20f, w * 0.24f)
        for (i in 0 until 5) {
            val my = h * 0.24f + i * h * 0.125f
            val mr = h * 0.040f
            drawCircle(color = DarkMoonBody, radius = mr, center = Offset(mx, my))
            val moonCircle = Path().apply {
                addOval(Rect(mx - mr, my - mr, mx + mr, my + mr))
            }
            clipPath(moonCircle) {
                val cr = covers[i]
                if (cr < 1f) {
                    drawRect(color = Art.MoonGold)
                    if (cr > 0f) {
                        drawOval(
                            color = DarkMoonBody,
                            topLeft = Offset(mx - mr, my - mr),
                            size = Size(2f * mr * cr, 2f * mr)
                        )
                    }
                }
            }
            drawCircle(color = Art.MoonGold, radius = mr, center = Offset(mx, my), style = Stroke(width = h * 0.0035f))

            // Section index bar
            drawRoundRect(
                color = IndexBarColor,
                topLeft = Offset(w * 0.71f, my - h * 0.012f),
                size = Size(barLens[i], h * 0.024f),
                cornerRadius = CornerRadius(h * 0.012f)
            )
        }
    }
}

@Composable
fun AtlasBibleScene(modifier: Modifier = Modifier) = StoryBibleIllustration(modifier)

/**
 * Library / shelf empty state — a warm wooden shelf with two upright clothbound books
 * (forest & oxblood), a leaning ochre book, brass L-bookends, and a dashed teal slot
 * with a sparkle for your next book. Works on both light and dark backgrounds.
 */
@Composable
fun EmptyShelfIllustration(modifier: Modifier = Modifier) {
    val reduceMotion = reducedMotionEnabled()
    val pulse = if (reduceMotion) 1f else {
        val transition = rememberInfiniteTransition(label = "empty-slot-star")
        val p by transition.animateFloat(
            initialValue = 0.88f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing), RepeatMode.Reverse),
            label = "star-pulse"
        )
        p
    }

    ArtCanvas(designW = 260f, designH = 170f, modifier = modifier) { w, h ->
        val shelfY = h * 0.76f
        // Plank + top highlight
        drawRoundRect(
            color = Art.Wood,
            topLeft = Offset(w * 0.08f, shelfY),
            size = Size(w * 0.84f, h * 0.055f),
            cornerRadius = CornerRadius(h * 0.02f)
        )
        drawRect(
            color = Art.WoodLight,
            topLeft = Offset(w * 0.10f, shelfY + h * 0.008f),
            size = Size(w * 0.80f, h * 0.009f)
        )

        // Brass L-shaped bookends on left and right
        drawPath(Path().apply {
            moveTo(w * 0.135f, shelfY)
            lineTo(w * 0.185f, shelfY)
            lineTo(w * 0.185f, shelfY - h * 0.015f)
            lineTo(w * 0.148f, shelfY - h * 0.015f)
            lineTo(w * 0.148f, shelfY - h * 0.11f)
            lineTo(w * 0.135f, shelfY - h * 0.11f)
            close()
        }, color = Art.MoonGold)

        // Two standing books: forest green and oxblood
        fun standing(x0: Float, bw: Float, bh: Float, col: Color) {
            drawRoundRect(
                color = col,
                topLeft = Offset(x0, shelfY - bh),
                size = Size(bw, bh),
                cornerRadius = CornerRadius(w * 0.008f)
            )
            drawRect(
                color = Art.MoonGold,
                topLeft = Offset(x0 + bw * 0.14f, shelfY - bh * 0.88f),
                size = Size(bw * 0.72f, bh * 0.06f)
            )
            drawRect(
                color = Art.MoonGold,
                topLeft = Offset(x0 + bw * 0.14f, shelfY - bh * 0.16f),
                size = Size(bw * 0.72f, bh * 0.06f)
            )
        }
        standing(w * 0.19f, w * 0.085f, h * 0.44f, Art.Forest)
        standing(w * 0.282f, w * 0.082f, h * 0.50f, Art.Oxblood)

        // Leaning ochre book (-16 degrees around bottom-left corner)
        val bx = w * 0.375f
        val bw = w * 0.085f
        val bh = h * 0.47f
        withTransform({
            translate(left = bx, top = shelfY)
            rotate(degrees = -16f, pivot = Offset.Zero)
        }) {
            drawRoundRect(
                color = Art.Ochre,
                topLeft = Offset(0f, -bh),
                size = Size(bw, bh),
                cornerRadius = CornerRadius(w * 0.008f)
            )
            drawLine(
                color = Art.PaperCream,
                start = Offset(bw * 0.25f, -bh * 0.88f),
                end = Offset(bw * 0.75f, -bh * 0.88f),
                strokeWidth = w * 0.006f
            )
        }

        // Dashed teal outline for the next book slot
        val gx0 = w * 0.53f
        val gx1 = w * 0.635f
        val gy0 = shelfY - h * 0.48f
        val dash = h * 0.035f
        val gap = h * 0.025f
        val strokeW = h * 0.012f
        val ghostCol = NoveluneColors.Primary
        var yy = gy0
        while (yy < shelfY - 1f) {
            val y2 = minOf(shelfY, yy + dash)
            drawLine(ghostCol, Offset(gx0, yy), Offset(gx0, y2), strokeWidth = strokeW, cap = StrokeCap.Round)
            drawLine(ghostCol, Offset(gx1, yy), Offset(gx1, y2), strokeWidth = strokeW, cap = StrokeCap.Round)
            yy += dash + gap
        }
        var xx = gx0
        while (xx < gx1 - 1f) {
            val x2 = minOf(gx1, xx + dash)
            drawLine(ghostCol, Offset(xx, gy0), Offset(x2, gy0), strokeWidth = strokeW, cap = StrokeCap.Round)
            xx += dash + gap
        }
        drawStar4((gx0 + gx1) / 2f, h * 0.20f, h * 0.055f * pulse, NoveluneColors.Primary, pinch = 0.24f)

        // Right brass L-bookend
        drawPath(Path().apply {
            moveTo(w * 0.74f, shelfY)
            lineTo(w * 0.80f, shelfY)
            lineTo(w * 0.80f, shelfY - h * 0.12f)
            lineTo(w * 0.787f, shelfY - h * 0.12f)
            lineTo(w * 0.787f, shelfY - h * 0.015f)
            lineTo(w * 0.74f, shelfY - h * 0.015f)
            close()
        }, color = Art.MoonGold)
    }
}

@Composable
fun EmptyShelfScene(modifier: Modifier = Modifier) = EmptyShelfIllustration(modifier)

/**
 * Writing-mode spot scene for the book wizard — a slightly tilted free-writing page with
 * a flowing teal ink line beside an upright guided outline card with golden beat markers
 * and a bookmark ribbon. Highlights whichever side matches [guided].
 */
@Composable
fun ModeChoiceScene(
    guided: Boolean = false,
    modifier: Modifier = Modifier
) {
    val highlight = NoveluneColors.Primary

    ArtCanvas(designW = 280f, designH = 140f, modifier = modifier) { w, h ->
        val s = w / 280f
        val outlineCol = SheetEdge

        // LEFT: free-writing manuscript page (slightly tilted)
        withTransform({
            translate(left = 86f * s, top = 72f * s)
            rotate(degrees = -4f, pivot = Offset.Zero)
            translate(left = -86f * s, top = -72f * s)
        }) {
            val x0 = 42f * s
            val y0 = 22f * s
            val pw = 88f * s
            val ph = 100f * s
            drawRoundRect(
                color = Art.PaperCream,
                topLeft = Offset(x0, y0),
                size = Size(pw, ph),
                cornerRadius = CornerRadius(9f * s)
            )
            drawRoundRect(
                color = if (!guided) highlight else outlineCol,
                topLeft = Offset(x0, y0),
                size = Size(pw, ph),
                cornerRadius = CornerRadius(9f * s),
                style = Stroke(width = if (!guided) 1.8f * s else 1.1f * s)
            )
            for (i in 0 until 5) {
                val yy = y0 + 22f * s + i * 15f * s
                drawLine(Art.PaperLine, Offset(x0 + 12f * s, yy), Offset(x0 + pw - 12f * s, yy), strokeWidth = 1.2f * s)
            }
            val curve = bezierPoints(
                Offset(x0 + 13f * s, y0 + 48f * s),
                Offset(x0 + 32f * s, y0 + 18f * s),
                Offset(x0 + 50f * s, y0 + 82f * s),
                Offset(x0 + pw - 12f * s, y0 + 38f * s),
                40
            )
            val cp = Path().apply {
                moveTo(curve.first().x, curve.first().y)
                curve.drop(1).forEach { lineTo(it.x, it.y) }
            }
            strokePath(cp, NibInk, width = 2.6f * s)
        }

        // RIGHT: guided outline card
        run {
            val x1 = 150f * s
            val y1 = 16f * s
            val pw = 90f * s
            val ph = 108f * s
            drawRoundRect(
                color = Art.PaperCream,
                topLeft = Offset(x1, y1),
                size = Size(pw, ph),
                cornerRadius = CornerRadius(9f * s)
            )
            drawRoundRect(
                color = if (guided) highlight else outlineCol,
                topLeft = Offset(x1, y1),
                size = Size(pw, ph),
                cornerRadius = CornerRadius(9f * s),
                style = Stroke(width = if (guided) 1.8f * s else 1.1f * s)
            )
            // Bookmark ribbon
            val rx = x1 + pw - 24f * s
            val ribbon = Path().apply {
                moveTo(rx, y1)
                lineTo(rx + 9f * s, y1)
                lineTo(rx + 9f * s, y1 + 26f * s)
                lineTo(rx + 4.5f * s, y1 + 22f * s)
                lineTo(rx, y1 + 26f * s)
                close()
            }
            drawPath(ribbon, color = Art.Oxblood)

            val bys = listOf(y1 + 30f * s, y1 + 56f * s, y1 + 82f * s)
            // Dotted vertical connector between beats
            var yy = bys[0] + 6f * s
            while (yy < bys[2] - 3f * s) {
                drawLine(Color(0xFFC8BCA4), Offset(x1 + 16f * s, yy), Offset(x1 + 16f * s, yy + 2f * s), strokeWidth = 1.3f * s)
                yy += 5f * s
            }
            val lens = listOf(46f, 34f, 42f)
            bys.forEachIndexed { i, y ->
                drawCircle(
                    color = if (i != 1) Art.MoonGold else Art.TealMid,
                    radius = 5f * s,
                    center = Offset(x1 + 16f * s, y)
                )
                drawRoundRect(
                    color = Art.FrameTeal,
                    topLeft = Offset(x1 + 26f * s, y - 3f * s),
                    size = Size(lens[i] * s, 6f * s),
                    cornerRadius = CornerRadius(3f * s)
                )
            }
        }

        drawStar4(140f * s, 72f * s, 8f * s, Art.MoonGold, pinch = 0.24f)
        drawStar4(154f * s, 30f * s, 4f * s, Art.TealMid, pinch = 0.28f)
    }
}
