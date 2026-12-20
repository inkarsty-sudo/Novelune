package com.novelune.ui.illustration

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val InkOnPaper = Color(0xFF4E7C85)
private val FarRoof = Color(0xFF2B6A76)
private val NearRoof = Color(0xFF133844)
private val UnlitWindow = Color(0xFF1E4C59)
private val CorkTeal = Color(0xFF3B6773)

private fun cubicPt(p0: Offset, p1: Offset, p2: Offset, p3: Offset, t: Float): Offset {
    val m = 1f - t
    return Offset(
        x = m * m * m * p0.x + 3 * m * m * t * p1.x + 3 * m * t * t * p2.x + t * t * t * p3.x,
        y = m * m * m * p0.y + 3 * m * m * t * p1.y + 3 * m * t * t * p2.y + t * t * t * p3.y
    )
}

private fun cubicList(p0: Offset, p1: Offset, p2: Offset, p3: Offset, steps: Int): List<Offset> =
    (0..steps).map { cubicPt(p0, p1, p2, p3, it.toFloat() / steps) }

/**
 * "The writer's window at night" — an arched attic window above Haussmann mansard roofs,
 * a gold crescent moon, warm attic windows, a stack of clothbound books with an inkwell
 * and quill, and an open notebook whose lines write themselves. Fixed storybook palette.
 */
@Composable
fun HomeHeroScene(modifier: Modifier = Modifier) {
    val reduceMotion = reducedMotionEnabled()
    var start by remember { mutableFloatStateOf(0f) }
    val inkAnimated by animateFloatAsState(
        targetValue = start,
        animationSpec = tween(durationMillis = 2000, delayMillis = 250, easing = FastOutSlowInEasing),
        label = "hero-ink-progress"
    )
    LaunchedEffect(Unit) { start = 1f }
    val prog = if (reduceMotion) 1f else inkAnimated

    ArtCanvas(designW = 348f, designH = 200f, modifier = modifier) { w, h ->
        val l = w * 0.275f
        val r = w * 0.725f
        val cw = (r - l) / 2f
        val ccx = (l + r) / 2f
        val springY = h * 0.34f
        val winBot = h * 0.79f

        // Outer window arch surround (wood/stone frame)
        val surround = Path().apply {
            val ol = l - w * 0.022f
            val orr = r + w * 0.022f
            val orad = (orr - ol) / 2f
            moveTo(ol, winBot)
            lineTo(ol, springY)
            for (i in 0..60) {
                val a = PI.toFloat() - PI.toFloat() * (i / 60f)
                lineTo(ccx + orad * cos(a), springY - orad * sin(a))
            }
            lineTo(orr, winBot)
            close()
        }
        drawPath(surround, color = Art.FrameTeal)

        val skyPath = Path().apply {
            moveTo(l, winBot)
            lineTo(l, springY)
            for (i in 0..60) {
                val a = PI.toFloat() - PI.toFloat() * (i / 60f)
                lineTo(ccx + cw * cos(a), springY - cw * sin(a))
            }
            lineTo(r, winBot)
            close()
        }

        clipPath(skyPath) {
            drawRect(color = Art.SkyLow, topLeft = Offset(l, 0f), size = Size(r - l, winBot))
            drawRect(color = Art.SkyTop, topLeft = Offset(l, 0f), size = Size(r - l, h * 0.38f))

            // Soft two-tone horizon wave
            val wavePts = (0..40).map { i ->
                val fx = l + (r - l) * (i / 40f)
                val fy = h * 0.43f + sin(i / 40f * PI.toFloat()) * h * 0.035f
                Offset(fx, fy)
            }
            val wave = Path().apply {
                moveTo(wavePts.first().x, wavePts.first().y)
                wavePts.drop(1).forEach { lineTo(it.x, it.y) }
                lineTo(r, winBot)
                lineTo(l, winBot)
                close()
            }
            drawPath(wave, color = Art.SkyMid)

            // Stars and sparkles
            val stars = listOf(
                floatArrayOf(0.355f, 0.17f, 0.008f, 1f),
                floatArrayOf(0.605f, 0.16f, 0.007f, 1f),
                floatArrayOf(0.455f, 0.12f, 0.006f, 1f),
                floatArrayOf(0.31f, 0.42f, 0.006f, 1f),
                floatArrayOf(0.68f, 0.38f, 0.007f, 1f)
            )
            for (s in stars) {
                drawCircle(color = Art.PaperCream, radius = w * s[2], center = Offset(w * s[0], h * s[1]))
            }
            drawStar4(w * 0.365f, h * 0.255f, w * 0.012f, Art.MoonGold, pinch = 0.25f)
            drawStar4(w * 0.64f, h * 0.27f, w * 0.010f, Art.TealBright, pinch = 0.25f)
            val faintLine = Art.PaperCream.copy(alpha = 60f / 255f)
            drawLine(faintLine, Offset(w * 0.605f, h * 0.16f), Offset(w * 0.64f, h * 0.27f), strokeWidth = w * 0.0035f)
            drawLine(faintLine, Offset(w * 0.64f, h * 0.27f), Offset(w * 0.67f, h * 0.34f), strokeWidth = w * 0.0035f)

            // Crescent moon
            drawCrescent(
                cx = w * 0.435f,
                cy = h * 0.225f,
                r = h * 0.088f,
                color = Art.MoonGold,
                shiftX = 0.46f,
                shiftY = -0.20f,
                innerRatio = 0.88f
            )

            // Far mansard skyline
            fun building(bx0: Float, bx1: Float, base: Float, top: Float, roofH: Float, col: Color) {
                val p = Path().apply {
                    moveTo(bx0, base)
                    lineTo(bx0, top + roofH)
                    lineTo(bx0 + (bx1 - bx0) * 0.14f, top)
                    lineTo(bx1 - (bx1 - bx0) * 0.14f, top)
                    lineTo(bx1, top + roofH)
                    lineTo(bx1, base)
                    close()
                }
                drawPath(p, color = col)
            }
            drawRect(color = FarRoof, topLeft = Offset(l, h * 0.62f), size = Size(r - l, winBot - h * 0.62f))
            building(w * 0.25f, w * 0.36f, h * 0.62f, h * 0.54f, h * 0.05f, FarRoof)
            building(w * 0.34f, w * 0.48f, h * 0.62f, h * 0.50f, h * 0.05f, FarRoof)
            building(w * 0.46f, w * 0.58f, h * 0.62f, h * 0.53f, h * 0.04f, FarRoof)
            building(w * 0.56f, w * 0.71f, h * 0.62f, h * 0.48f, h * 0.05f, FarRoof)
            building(w * 0.68f, w * 0.77f, h * 0.62f, h * 0.55f, h * 0.04f, FarRoof)

            // Near mansard row
            drawRect(color = NearRoof, topLeft = Offset(l, h * 0.70f), size = Size(r - l, winBot - h * 0.70f))
            building(w * 0.24f, w * 0.35f, h * 0.70f, h * 0.63f, h * 0.04f, NearRoof)
            building(w * 0.33f, w * 0.47f, h * 0.70f, h * 0.59f, h * 0.04f, NearRoof)
            building(w * 0.45f, w * 0.55f, h * 0.70f, h * 0.62f, h * 0.04f, NearRoof)
            building(w * 0.53f, w * 0.66f, h * 0.70f, h * 0.57f, h * 0.04f, NearRoof)
            building(w * 0.63f, w * 0.76f, h * 0.70f, h * 0.64f, h * 0.03f, NearRoof)

            for ((chx, chy) in listOf(0.30f to 0.615f, 0.42f to 0.575f, 0.61f to 0.555f)) {
                drawRect(
                    color = NearRoof,
                    topLeft = Offset(w * chx - w * 0.008f, h * chy - h * 0.035f),
                    size = Size(w * 0.016f, h * 0.035f)
                )
            }

            // Warm lit windows
            val winList = listOf(
                tripleLit(0.295f, 0.675f, true), tripleLit(0.315f, 0.675f, false),
                tripleLit(0.385f, 0.645f, true), tripleLit(0.405f, 0.645f, false),
                tripleLit(0.575f, 0.625f, true), tripleLit(0.598f, 0.625f, true),
                tripleLit(0.482f, 0.665f, false), tripleLit(0.675f, 0.69f, true)
            )
            for ((fx, fy, lit) in winList) {
                val ww = w * 0.015f
                val wh = h * 0.03f
                drawRoundRect(
                    color = if (lit) Art.MoonGold else UnlitWindow,
                    topLeft = Offset(w * fx - ww / 2f, h * fy - wh / 2f),
                    size = Size(ww, wh),
                    cornerRadius = CornerRadius(ww * 0.2f)
                )
            }
        }

        // Inner highlight rim along arch
        val innerRim = Path().apply {
            moveTo(l, winBot)
            lineTo(l, springY)
            for (i in 0..60) {
                val a = PI.toFloat() - PI.toFloat() * (i / 60f)
                lineTo(ccx + cw * cos(a), springY - cw * sin(a))
            }
            lineTo(r, winBot)
        }
        drawPath(innerRim, color = Art.PaperCream, style = Stroke(width = w * 0.009f))

        // Mullion + transom bar
        val mullW = w * 0.018f
        drawRect(
            color = Art.FrameTeal,
            topLeft = Offset(ccx - mullW / 2f, springY - cw + h * 0.012f),
            size = Size(mullW, winBot - (springY - cw + h * 0.012f))
        )
        drawRect(
            color = Art.FrameTeal,
            topLeft = Offset(l, springY - mullW * 0.3f),
            size = Size(r - l, mullW)
        )

        // Wide wooden shelf across the bottom
        val shelfL = w * 0.08f
        val shelfR = w * 0.92f
        val shelfTop = winBot - h * 0.006f
        val shelfH = h * 0.05f
        drawRoundRect(
            color = Art.Wood,
            topLeft = Offset(shelfL, shelfTop),
            size = Size(shelfR - shelfL, shelfH),
            cornerRadius = CornerRadius(h * 0.02f)
        )
        drawRect(
            color = Art.WoodLight,
            topLeft = Offset(shelfL, shelfTop),
            size = Size(shelfR - shelfL, h * 0.014f)
        )
        val baseY = shelfTop

        // Left group: two stacked flat books + inkwell + quill
        val bx0 = w * 0.09f
        fun flatBook(x0: Float, yBottom: Float, bw: Float, bh: Float, col: Color) {
            drawRoundRect(
                color = col,
                topLeft = Offset(x0, yBottom - bh),
                size = Size(bw, bh),
                cornerRadius = CornerRadius(bh * 0.22f)
            )
            drawRect(
                color = Art.MoonGold,
                topLeft = Offset(x0 + bw * 0.08f, yBottom - bh * 0.82f),
                size = Size(bw * 0.04f, bh * 0.64f)
            )
            for (k in listOf(0.3f, 0.6f)) {
                val yy = yBottom - bh + bh * k
                drawLine(
                    color = Art.PaperCream,
                    start = Offset(x0 + bw * 0.86f, yy),
                    end = Offset(x0 + bw * 0.96f, yy),
                    strokeWidth = h * 0.004f
                )
            }
        }
        flatBook(bx0, baseY, w * 0.155f, h * 0.062f, Art.Oxblood)
        flatBook(bx0 + w * 0.008f, baseY - h * 0.062f, w * 0.138f, h * 0.056f, Art.FrameTeal)

        val ix0 = bx0 + w * 0.05f
        val iy0 = baseY - h * 0.118f
        val iw = w * 0.048f
        val ih = h * 0.075f
        drawRoundRect(
            color = Art.InkDeep,
            topLeft = Offset(ix0, iy0 - ih),
            size = Size(iw, ih),
            cornerRadius = CornerRadius(iw * 0.22f)
        )
        drawRect(
            color = CorkTeal,
            topLeft = Offset(ix0 + iw * 0.28f, iy0 - ih - h * 0.018f),
            size = Size(iw * 0.44f, h * 0.018f)
        )
        drawRoundRect(
            color = Art.MoonGold,
            topLeft = Offset(ix0 + iw * 0.22f, iy0 - ih * 0.66f),
            size = Size(iw * 0.56f, ih * 0.46f),
            cornerRadius = CornerRadius(w * 0.004f)
        )

        val penStart = Offset(ix0 + iw * 0.5f, iy0 - ih - h * 0.01f)
        val penTip = Offset(ix0 + iw * 1.55f, iy0 - ih - h * 0.15f)
        val m1 = Offset(ix0 + iw * 0.85f, iy0 - ih - h * 0.09f)
        val m2 = Offset(ix0 + iw * 1.25f, iy0 - ih - h * 0.13f)
        val leftWing = cubicList(
            penStart,
            Offset(penStart.x + w * 0.005f, penStart.y - h * 0.04f),
            Offset(penTip.x - w * 0.05f, penTip.y - h * 0.02f),
            penTip, 24
        )
        val rightWing = cubicList(
            penTip,
            Offset(penTip.x - w * 0.02f, penTip.y + h * 0.03f),
            Offset(penStart.x + w * 0.04f, penStart.y + h * 0.015f),
            penStart, 24
        )
        val feather = Path().apply {
            moveTo(leftWing.first().x, leftWing.first().y)
            leftWing.drop(1).forEach { lineTo(it.x, it.y) }
            rightWing.forEach { lineTo(it.x, it.y) }
            close()
        }
        drawPath(feather, color = Art.TealBright)
        val shaft = cubicList(penStart, m1, m2, penTip, 30)
        val shaftPath = Path().apply {
            moveTo(shaft.first().x, shaft.first().y)
            shaft.drop(1).forEach { lineTo(it.x, it.y) }
        }
        strokePath(shaftPath, Art.PaperCream, width = w * 0.004f)

        // Right group: open clothbound book with lines writing themselves
        val obx0 = w * 0.745f
        val obx1 = w * 0.905f
        val obMid = (obx0 + obx1) / 2f
        val obTop = baseY - h * 0.085f

        val backing = Path().apply {
            moveTo(obx0 - w * 0.008f, baseY)
            lineTo(obMid, baseY + h * 0.008f)
            lineTo(obx1 + w * 0.008f, baseY)
            lineTo(obx1 + w * 0.008f, obTop + h * 0.012f)
            lineTo(obMid, obTop + h * 0.018f)
            lineTo(obx0 - w * 0.008f, obTop + h * 0.012f)
            close()
        }
        drawPath(backing, color = Art.Oxblood)

        val lpTop = cubicList(
            Offset(obMid - 1f, obTop + h * 0.012f),
            Offset(obx0 + (obMid - obx0) * 0.5f, obTop - h * 0.012f),
            Offset(obx0 + w * 0.02f, obTop - h * 0.008f),
            Offset(obx0, obTop + h * 0.008f), 20
        )
        val leftPage = Path().apply {
            moveTo(lpTop.first().x, lpTop.first().y)
            lpTop.drop(1).forEach { lineTo(it.x, it.y) }
            lineTo(obx0, baseY - h * 0.004f)
            lineTo(obMid - 1f, baseY)
            close()
        }
        drawPath(leftPage, color = Art.PaperCream)

        val rpTop = cubicList(
            Offset(obMid + 1f, obTop + h * 0.012f),
            Offset(obx1 - (obx1 - obMid) * 0.5f, obTop - h * 0.012f),
            Offset(obx1 - w * 0.02f, obTop - h * 0.008f),
            Offset(obx1, obTop + h * 0.008f), 20
        )
        val rightPage = Path().apply {
            moveTo(rpTop.first().x, rpTop.first().y)
            rpTop.drop(1).forEach { lineTo(it.x, it.y) }
            lineTo(obx1, baseY - h * 0.004f)
            lineTo(obMid + 1f, baseY)
            close()
        }
        drawPath(rightPage, color = Art.PaperCream)

        for (li in 0 until 4) {
            val yy = obTop + h * 0.018f + li * h * 0.016f
            if (li < 2) {
                val xa = obx0 + w * 0.012f
                val factor = if (prog < 0.5f) prog * 2f else 1f
                val xb = xa + (obMid - xa - w * 0.022f) * factor
                drawLine(InkOnPaper, Offset(xa, yy + h * 0.003f), Offset(xb, yy - h * 0.002f), strokeWidth = h * 0.004f)
            } else {
                val startT = 0.3f + (li - 2) * 0.3f
                if (prog > startT) {
                    val p2 = ((prog - startT) / 0.3f).coerceIn(0f, 1f)
                    val xa = obMid + w * 0.012f
                    val xb = xa + (obx1 - xa - w * 0.024f) * p2
                    drawLine(InkOnPaper, Offset(xa, yy - h * 0.002f), Offset(xb, yy + h * 0.003f), strokeWidth = h * 0.004f)
                }
            }
        }
    }
}

private fun tripleLit(a: Float, b: Float, c: Boolean): Triple<Float, Float, Boolean> = Triple(a, b, c)

/** Alias for onboarding Welcome step — same bespoke writer's window scene. */
@Composable
fun WriterWindowScene(modifier: Modifier = Modifier) = HomeHeroScene(modifier)
