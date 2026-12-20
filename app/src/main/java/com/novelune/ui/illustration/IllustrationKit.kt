package com.novelune.ui.illustration

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.cos
import kotlin.math.sin

/**
 * Fixed artwork palette — stays consistent in Midnight, Daylight and AMOLED themes
 * so illustrations and covers look like printed ink on paper, not theme widgets.
 */
internal object Art {
    val SkyTop = Color(0xFF102B36)
    val SkyMid = Color(0xFF1D505D)
    val SkyLow = Color(0xFF235C69)
    val InkDeep = Color(0xFF0B222C)
    val SkyDark = Color(0xFF112C37)
    val RoofFar = Color(0xFF2B6A76)
    val RoofNear = Color(0xFF133844)

    val MoonGold = Color(0xFFF2C46C)
    val GoldDeep = Color(0xFFD8A44C)
    val PaperCream = Color(0xFFF6EFE1)
    val PaperLine = Color(0xFFDDD3BE)
    val PaperMargin = Color(0xFFCFE2E4)
    val HoleShadow = Color(0xFFC9BFA9)

    val TealBright = Color(0xFF62D5CE)
    val TealInk = Color(0xFF2B8F98)
    val TealMid = Color(0xFF2AA7B0)
    val LineInk = Color(0xFF3E646E)
    val FrameTeal = Color(0xFF2A4E5B)
    val CollarGold = Color(0xFFF2C46C)
    val NibDetail = Color(0xFF7A5324)

    val Wood = Color(0xFFB87A50)
    val WoodLight = Color(0xFFD99C6C)
    val Oxblood = Color(0xFF8C3B35)
    val Ochre = Color(0xFFD39A44)
    val Forest = Color(0xFF2E6355)
    val Plum = Color(0xFF6D3E4A)
    val Navy = Color(0xFF1D2B3A)
    val Prussian = Color(0xFF233B5B)
}

/** Smooth closed path through points using quadratic curves through midpoints. */
internal fun smoothClosedPath(points: List<Offset>): Path {
    val path = Path()
    if (points.size < 3) return path
    val last = points.last()
    val first = points.first()
    path.moveTo((last.x + first.x) / 2f, (last.y + first.y) / 2f)
    for (i in points.indices) {
        val current = points[i]
        val next = points[(i + 1) % points.size]
        path.quadraticTo(current.x, current.y, (current.x + next.x) / 2f, (current.y + next.y) / 2f)
    }
    path.close()
    return path
}

/** Filled pointed leaf / petal shape from base to tip along angle. */
internal fun pointedLeafPath(bx: Float, by: Float, angleRad: Float, length: Float, widthScale: Float = 0.38f): Path {
    val dx = cos(angleRad) * length
    val dy = sin(angleRad) * length
    val nx = -sin(angleRad)
    val ny = cos(angleRad)
    val lw = length * widthScale
    val p = Path()
    p.moveTo(bx, by)
    p.cubicTo(
        bx + dx * 0.35f + nx * lw,
        by + dy * 0.35f + ny * lw,
        bx + dx * 0.78f + nx * lw * 0.7f,
        by + dy * 0.78f + ny * lw * 0.7f,
        bx + dx, by + dy
    )
    p.cubicTo(
        bx + dx * 0.78f - nx * lw * 0.7f,
        by + dy * 0.78f - ny * lw * 0.7f,
        bx + dx * 0.35f - nx * lw,
        by + dy * 0.35f - ny * lw,
        bx, by
    )
    p.close()
    return p
}

internal fun DrawScope.lineRound(color: Color, x1: Float, y1: Float, x2: Float, y2: Float, width: Float) {
    drawLine(color = color, start = Offset(x1, y1), end = Offset(x2, y2), strokeWidth = width, cap = StrokeCap.Round)
}

internal fun DrawScope.strokePath(path: Path, color: Color, width: Float) {
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

internal fun DrawScope.drawCrescent(
    cx: Float,
    cy: Float,
    r: Float,
    color: Color,
    shiftX: Float = 0.46f,
    shiftY: Float = -0.2f,
    innerRatio: Float = 0.88f
) {
    val p = Path()
    p.addOval(Rect(cx - r, cy - r, cx + r, cy + r))
    val ir = r * innerRatio
    val ix = cx + r * shiftX
    val iy = cy + r * shiftY
    p.addOval(Rect(ix - ir, iy - ir, ix + ir, iy + ir))
    p.fillType = PathFillType.EvenOdd
    drawPath(p, color = color)
}

internal fun DrawScope.drawStar4(
    cx: Float,
    cy: Float,
    r: Float,
    color: Color,
    pinch: Float = 0.24f,
    rotateRad: Float = 0f
) {
    val p = Path()
    for (i in 0 until 8) {
        val a = rotateRad - Math.PI.toFloat() / 2f + i * Math.PI.toFloat() / 4f
        val rr = if (i % 2 == 0) r else r * pinch
        val x = cx + cos(a) * rr
        val y = cy + sin(a) * rr
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    drawPath(p, color = color)
}

/**
 * Draws one of our bespoke genre foil emblems in a box of radius [r] centered at ([cx], [cy]).
 * [bg] is the exact cloth/background color used for clean ring knock-outs (Sci-Fi planet ring).
 */
internal fun DrawScope.drawGenreEmblem(
    genreKey: String?,
    cx: Float,
    cy: Float,
    r: Float,
    ink: Color,
    bg: Color
) {
    val key = genreKey.orEmpty().removePrefix("custom:")
    val builtin = when {
        key.equals("Sci-Fi", ignoreCase = true) || key.equals("SciFi", ignoreCase = true) -> "SciFi"
        key.equals("Fantasy", ignoreCase = true) -> "Fantasy"
        key.equals("Mystery", ignoreCase = true) -> "Mystery"
        key.equals("Drama", ignoreCase = true) -> "Drama"
        key.equals("Romance", ignoreCase = true) -> "Romance"
        key.equals("Thriller", ignoreCase = true) -> "Thriller"
        else -> "Custom"
    }
    val sw = (r * 0.135f).coerceAtLeast(1.4f)
    fun px(x: Float) = cx + x * r
    fun py(y: Float) = cy + y * r

    when (builtin) {
        "Fantasy" -> {
            drawCrescent(cx - r * 0.06f, cy + r * 0.08f, r * 0.72f, ink, shiftX = 0.48f, shiftY = -0.1f, innerRatio = 0.86f)
            drawStar4(px(0.34f), py(-0.2f), r * 0.31f, ink, pinch = 0.24f)
            drawCircle(color = ink, radius = r * 0.065f, center = Offset(px(0.55f), py(0.26f)))
        }

        "Mystery" -> {
            drawCircle(color = ink, radius = r * 0.82f, center = Offset(cx, cy), style = Stroke(width = sw * 0.85f))
            val kx = px(0f)
            val ky = py(-0.13f)
            val kr = r * 0.23f
            drawCircle(color = ink, radius = kr, center = Offset(kx, ky))
            val pts = Path().apply {
                moveTo(px(-0.11f), py(-0.07f))
                lineTo(px(-0.24f), py(0.43f))
                lineTo(px(0.24f), py(0.43f))
                lineTo(px(0.11f), py(-0.07f))
                close()
            }
            drawPath(pts, color = ink)
        }

        "Drama" -> {
            val arch = Path()
            arch.moveTo(px(-0.80f), py(0.72f))
            arch.lineTo(px(-0.80f), py(-0.12f))
            // semicircle from pi down to 0 (left to right over the top)
            val steps = 40
            for (i in 0..steps) {
                val a = Math.PI.toFloat() - Math.PI.toFloat() * (i.toFloat() / steps)
                arch.lineTo(cx + cos(a) * r * 0.80f, py(-0.12f) - sin(a) * r * 0.68f)
            }
            arch.lineTo(px(0.80f), py(0.72f))
            strokePath(arch, ink, sw)

            val leftDrape = Path().apply {
                moveTo(px(-0.80f), py(-0.42f))
                cubicTo(px(-0.28f), py(-0.34f), px(-0.06f), py(0.04f), px(-0.38f), py(0.72f))
            }
            val rightDrape = Path().apply {
                moveTo(px(0.80f), py(-0.42f))
                cubicTo(px(0.28f), py(-0.34f), px(0.06f), py(0.04f), px(0.38f), py(0.72f))
            }
            strokePath(leftDrape, ink, sw * 0.78f)
            strokePath(rightDrape, ink, sw * 0.78f)
            lineRound(ink, px(-0.86f), py(0.72f), px(0.86f), py(0.72f), sw)
            // Footlights sitting along the stage apron
            for (fx in listOf(-0.32f, 0f, 0.32f)) {
                drawCircle(color = ink, radius = r * 0.055f, center = Offset(px(fx), py(0.88f)))
            }
        }

        "SciFi" -> {
            val ang = (-22.0 * Math.PI / 180.0).toFloat()
            val ca = cos(ang)
            val sa = sin(ang)
            fun ringPt(t: Float): Offset {
                val x = cos(t) * r * 1.06f
                val y = sin(t) * r * 0.34f
                return Offset(cx + x * ca - y * sa, cy + x * sa + y * ca)
            }
            val back = Path()
            for (i in 0..40) {
                val t = Math.PI.toFloat() + Math.PI.toFloat() * (i.toFloat() / 40f)
                val pt = ringPt(t)
                if (i == 0) back.moveTo(pt.x, pt.y) else back.lineTo(pt.x, pt.y)
            }
            strokePath(back, ink, sw * 0.85f)

            val pr = r * 0.48f
            drawCircle(color = bg, radius = pr, center = Offset(cx, cy))
            drawCircle(color = ink, radius = pr, center = Offset(cx, cy), style = Stroke(width = sw))

            val front = Path()
            for (i in 0..40) {
                val t = Math.PI.toFloat() * (i.toFloat() / 40f)
                val pt = ringPt(t)
                if (i == 0) front.moveTo(pt.x, pt.y) else front.lineTo(pt.x, pt.y)
            }
            strokePath(front, ink, sw * 0.85f)
            drawStar4(px(0.72f), py(-0.66f), r * 0.2f, ink, pinch = 0.26f)
        }

        "Romance" -> {
            val stem = Path().apply {
                moveTo(px(-0.38f), py(0.82f))
                cubicTo(px(-0.52f), py(0.25f), px(0.05f), py(-0.12f), px(0.22f), py(-0.76f))
            }
            strokePath(stem, ink, sw * 0.8f)

            fun leafAlong(bx: Float, by: Float, deg: Float, lengthFrac: Float, wScale: Float = 0.38f) {
                val a = (deg * Math.PI / 180.0).toFloat()
                drawPath(pointedLeafPath(bx, by, a, r * lengthFrac, wScale), color = ink)
            }
            // Approximate positions along the cubic stem via cubic bezier evaluation
            fun bezierOnStem(t: Float): Offset {
                val mt = 1f - t
                val x = mt * mt * mt * px(-0.38f) + 3 * mt * mt * t * px(-0.52f) + 3 * mt * t * t * px(0.05f) + t * t * t * px(0.22f)
                val y = mt * mt * mt * py(0.82f) + 3 * mt * mt * t * py(0.25f) + 3 * mt * t * t * py(-0.12f) + t * t * t * py(-0.76f)
                return Offset(x, y)
            }
            val b1 = bezierOnStem(0.26f)
            val b2 = bezierOnStem(0.46f)
            val b3 = bezierOnStem(0.66f)
            val b4 = bezierOnStem(0.80f)
            leafAlong(b1.x, b1.y, -158f, 0.50f)
            leafAlong(b2.x, b2.y, -22f, 0.52f)
            leafAlong(b3.x, b3.y, -152f, 0.46f)
            leafAlong(b4.x, b4.y, -32f, 0.42f)
            leafAlong(px(0.23f), py(-0.78f), -68f, 0.27f, 0.65f)
        }

        "Thriller" -> {
            lineRound(ink, px(-0.62f), py(-0.80f), px(0.62f), py(-0.80f), sw)
            lineRound(ink, px(-0.62f), py(0.80f), px(0.62f), py(0.80f), sw)
            val h1 = Path().apply {
                moveTo(px(-0.46f), py(-0.70f))
                cubicTo(px(-0.46f), py(-0.14f), px(0.46f), py(0.12f), px(0.46f), py(0.70f))
            }
            val h2 = Path().apply {
                moveTo(px(0.46f), py(-0.70f))
                cubicTo(px(0.46f), py(-0.14f), px(-0.46f), py(0.12f), px(-0.46f), py(0.70f))
            }
            strokePath(h1, ink, sw)
            strokePath(h2, ink, sw)
            // Sand mound and a falling stream
            val mound = Path().apply {
                moveTo(px(-0.32f), py(0.72f))
                quadraticTo(px(0f), py(0.30f), px(0.32f), py(0.72f))
                close()
            }
            drawPath(mound, color = ink)
            lineRound(ink, px(0f), py(-0.06f), px(0f), py(0.32f), sw * 0.9f)
            drawCircle(color = ink, radius = r * 0.045f, center = Offset(px(0f), py(0.14f)))
            // upper sand reservoir
            val topSand = Path().apply {
                moveTo(px(-0.34f), py(-0.56f))
                quadraticTo(px(0f), py(-0.28f), px(0.34f), py(-0.56f))
                close()
            }
            drawPath(topSand, color = ink)
        }

        else -> {
            // Custom genres: compass rose
            drawCircle(color = ink, radius = r * 0.80f, center = Offset(cx, cy), style = Stroke(width = sw * 0.8f))
            drawStar4(cx, cy, r * 0.66f, ink, pinch = 0.20f)
        }
    }
}

/**
 * Canvas that fits a fixed design coordinate space ([designW] x [designH]) uniformly
 * inside the composable's bounds without skewing or stretching the artwork.
 */
@Composable
internal fun ArtCanvas(
    designW: Float,
    designH: Float,
    modifier: Modifier = Modifier,
    drawArt: DrawScope.(dw: Float, dh: Float) -> Unit
) {
    Canvas(modifier = modifier) {
        val scale = minOf(size.width / designW, size.height / designH)
        val offsetX = (size.width - designW * scale) / 2f
        val offsetY = (size.height - designH * scale) / 2f
        withTransform({
            translate(left = offsetX, top = offsetY)
            scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
        }) {
            drawArt(designW, designH)
        }
    }
}

internal fun DrawScope.rr(x0: Float, y0: Float, x1: Float, y1: Float, r: Float, color: Color) {
    drawRoundRect(
        color = color,
        topLeft = Offset(x0, y0),
        size = Size(x1 - x0, y1 - y0),
        cornerRadius = CornerRadius(r, r)
    )
}
