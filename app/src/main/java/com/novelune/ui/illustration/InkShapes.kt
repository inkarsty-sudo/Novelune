package com.novelune.ui.illustration

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.novelune.domain.model.BibleType
import com.novelune.domain.model.Genre
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Signature silhouettes from the Material 3 Expressive shape family — circles,
 * squircles, soft squares, scalloped cookies, clovers, flowers, sun bursts,
 * rounded polygons, arches, ghost, fan, slanted and heart.
 *
 * Every kind produces [SAMPLE_COUNT] points in normalized [0..1] space sampled
 * at equal arc-length along its perimeter, starting at a canonical top anchor,
 * so [morphShape] can blend any pair smoothly without twisting or lobe drift.
 */
enum class ExpressiveKind {
    Circle,
    Oval,
    Pill,
    SoftSquare,
    Squircle,
    Clover4,
    Clover8,
    Cookie4,
    Cookie7,
    Cookie9,
    Cookie12,
    Flower5,
    Flower8,
    Sunny,
    VerySunny,
    SoftBurst,
    Burst,
    SpikyBurst,
    Triangle,
    Diamond,
    Pentagon,
    Hexagon,
    Heptagon,
    Octagon,
    Gem,
    Trapezoid,
    Slanted,
    Arch,
    Ghost,
    Semicircle,
    Fan,
    Heart
}

private const val SAMPLE_COUNT = 180

private val shapeSampleCache = ConcurrentHashMap<ExpressiveKind, List<Offset>>()

internal fun samplesForKind(kind: ExpressiveKind): List<Offset> =
    shapeSampleCache.computeIfAbsent(kind) { computeKindPoints(it) }

/** Closed Catmull-Rom spline through [points] — passes through every sample cleanly. */
internal fun closedSplinePath(points: List<Offset>): Path {
    val path = Path()
    val n = points.size
    if (n < 3) {
        if (n > 0) path.addOval(androidx.compose.ui.geometry.Rect(points[0], 1f))
        path.close()
        return path
    }
    path.moveTo(points[0].x, points[0].y)
    for (i in 0 until n) {
        val p0 = points[(i - 1 + n) % n]
        val p1 = points[i]
        val p2 = points[(i + 1) % n]
        val p3 = points[(i + 2) % n]
        val cp1x = p1.x + (p2.x - p0.x) / 6f
        val cp1y = p1.y + (p2.y - p0.y) / 6f
        val cp2x = p2.x - (p3.x - p1.x) / 6f
        val cp2y = p2.y - (p3.y - p1.y) / 6f
        path.cubicTo(cp1x, cp1y, cp2x, cp2y, p2.x, p2.y)
    }
    path.close()
    return path
}

private class KindShape(private val kind: ExpressiveKind) : Shape {
    override fun createOutline(size: androidx.compose.ui.geometry.Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val samples = samplesForKind(kind)
        val pts = ArrayList<Offset>(samples.size)
        for (p in samples) pts.add(Offset(p.x * size.width, p.y * size.height))
        return Outline.Generic(closedSplinePath(pts))
    }
}

private class MorphKindShape(
    private val from: ExpressiveKind,
    private val to: ExpressiveKind,
    private val fraction: Float,
    private val rotationDeg: Float
) : Shape {
    override fun createOutline(size: androidx.compose.ui.geometry.Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val a = samplesForKind(from)
        val b = samplesForKind(to)
        val t = fraction.coerceIn(0f, 1f)
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val rotate = rotationDeg != 0f
        val rad = rotationDeg * (Math.PI.toFloat() / 180f)
        val cr = cos(rad)
        val sr = sin(rad)
        val pts = ArrayList<Offset>(a.size)
        for (i in a.indices) {
            val ux = (a[i].x + (b[i].x - a[i].x) * t - 0.5f) * size.width
            val uy = (a[i].y + (b[i].y - a[i].y) * t - 0.5f) * size.height
            val dx = if (rotate) (ux * cr - uy * sr) else ux
            val dy = if (rotate) (ux * sr + uy * cr) else uy
            pts.add(Offset(cx + dx, cy + dy))
        }
        return Outline.Generic(closedSplinePath(pts))
    }
}

/** Static [Shape] for one expressive kind. */
fun inkShape(kind: ExpressiveKind): Shape = KindShape(kind)

/** Interpolated [Shape] blending [from] into [to] at [fraction] (0f..1f), with optional spin. */
fun morphShape(
    from: ExpressiveKind,
    to: ExpressiveKind,
    fraction: Float,
    rotationDeg: Float = 0f
): Shape = MorphKindShape(from, to, fraction.coerceIn(0f, 1f), rotationDeg)

/** Named [Shape] accessors for the M3 Expressive shape family. */
object InkShapes {
    fun of(kind: ExpressiveKind): Shape = inkShape(kind)

    val Circle: Shape get() = inkShape(ExpressiveKind.Circle)
    val Oval: Shape get() = inkShape(ExpressiveKind.Oval)
    val Pill: Shape get() = inkShape(ExpressiveKind.Pill)
    val SoftSquare: Shape get() = inkShape(ExpressiveKind.SoftSquare)
    val Squircle: Shape get() = inkShape(ExpressiveKind.Squircle)
    val Clover4: Shape get() = inkShape(ExpressiveKind.Clover4)
    val Clover8: Shape get() = inkShape(ExpressiveKind.Clover8)
    val Cookie4: Shape get() = inkShape(ExpressiveKind.Cookie4)
    val Cookie7: Shape get() = inkShape(ExpressiveKind.Cookie7)
    val Cookie9: Shape get() = inkShape(ExpressiveKind.Cookie9)
    val Cookie12: Shape get() = inkShape(ExpressiveKind.Cookie12)
    val Flower5: Shape get() = inkShape(ExpressiveKind.Flower5)
    val Flower8: Shape get() = inkShape(ExpressiveKind.Flower8)
    val Sunny: Shape get() = inkShape(ExpressiveKind.Sunny)
    val VerySunny: Shape get() = inkShape(ExpressiveKind.VerySunny)
    val SoftBurst: Shape get() = inkShape(ExpressiveKind.SoftBurst)
    val Burst: Shape get() = inkShape(ExpressiveKind.Burst)
    val SpikyBurst: Shape get() = inkShape(ExpressiveKind.SpikyBurst)
    val Triangle: Shape get() = inkShape(ExpressiveKind.Triangle)
    val Diamond: Shape get() = inkShape(ExpressiveKind.Diamond)
    val Pentagon: Shape get() = inkShape(ExpressiveKind.Pentagon)
    val Hexagon: Shape get() = inkShape(ExpressiveKind.Hexagon)
    val Heptagon: Shape get() = inkShape(ExpressiveKind.Heptagon)
    val Octagon: Shape get() = inkShape(ExpressiveKind.Octagon)
    val Gem: Shape get() = inkShape(ExpressiveKind.Gem)
    val Trapezoid: Shape get() = inkShape(ExpressiveKind.Trapezoid)
    val Slanted: Shape get() = inkShape(ExpressiveKind.Slanted)
    val Arch: Shape get() = inkShape(ExpressiveKind.Arch)
    val Ghost: Shape get() = inkShape(ExpressiveKind.Ghost)
    val Semicircle: Shape get() = inkShape(ExpressiveKind.Semicircle)
    val Fan: Shape get() = inkShape(ExpressiveKind.Fan)
    val Heart: Shape get() = inkShape(ExpressiveKind.Heart)
}

// ---------------- Geometry builders (pure math) ----------------

private val PI_F: Float get() = Math.PI.toFloat()

private fun superellipseLoop(nExp: Double, xScale: Float, yScale: Float, steps: Int = 800): Pair<List<Offset>, Offset> {
    val out = ArrayList<Offset>(steps)
    val exp = 2.0 / nExp
    for (i in 0 until steps) {
        val u = i.toDouble() / steps
        val a = -PI_F / 2.0 + u * 2.0 * PI_F
        val c = cos(a)
        val s = sin(a)
        val px = (if (c < 0) -1f else 1f) * abs(c).toFloat().pow(exp.toFloat()) * xScale
        val py = (if (s < 0) -1f else 1f) * abs(s).toFloat().pow(exp.toFloat()) * yScale
        out.add(Offset(px, py))
    }
    return out to Offset(0f, -yScale)
}

private fun waveLoop(lobes: Int, floorR: Float, sharpness: Double = 1.0, steps: Int = 1200): Pair<List<Offset>, Offset> {
    val out = ArrayList<Offset>(steps)
    for (i in 0 until steps) {
        val localA = (i.toDouble() / steps) * 2.0 * PI_F
        val c = ((1.0 + cos(lobes * localA)) / 2.0).coerceIn(0.0, 1.0)
        val rf = (floorR + (1f - floorR) * c.pow(sharpness).toFloat()).coerceAtLeast(0.02f)
        val a = -PI_F / 2f + localA.toFloat()
        out.add(Offset(rf * cos(a), rf * sin(a)))
    }
    return out to Offset(0f, -1f)
}

/** Rounded polygon built from corner quadratic fillets. */
private fun roundedPolyLoop(
    verts: List<Offset>,
    roundFrac: Float,
    yStretch: Float = 1f,
    anchor: Offset? = null
): Pair<List<Offset>, Offset?> {
    val scaled = verts.map { Offset(it.x, it.y * yStretch) }
    val out = ArrayList<Offset>(scaled.size * 20)
    val n = scaled.size
    for (i in 0 until n) {
        val prev = scaled[(i - 1 + n) % n]
        val cur = scaled[i]
        val next = scaled[(i + 1) % n]
        val a = Offset(cur.x + (prev.x - cur.x) * roundFrac, cur.y + (prev.y - cur.y) * roundFrac)
        val b = Offset(cur.x + (next.x - cur.x) * roundFrac, cur.y + (next.y - cur.y) * roundFrac)
        val steps = 14
        for (s in 0 until steps) {
            val t = s.toFloat() / steps
            val u = 1f - t
            val x = u * u * a.x + 2f * u * t * cur.x + t * t * b.x
            val y = u * u * a.y + 2f * u * t * cur.y + t * t * b.y
            out.add(Offset(x, y))
        }
        // Straight edge subdivisions between this fillet end and next fillet start (incl. midpoint)
        val nextCur = scaled[(i + 1) % n]
        val nextA = Offset(nextCur.x + (cur.x - nextCur.x) * roundFrac, nextCur.y + (cur.y - nextCur.y) * roundFrac)
        for (k in 1 until 8) {
            val t = k / 8f
            out.add(Offset(b.x + (nextA.x - b.x) * t, b.y + (nextA.y - b.y) * t))
        }
    }
    val chosenAnchor = anchor?.let { Offset(it.x, it.y * yStretch) } ?: scaled[0]
    return out to chosenAnchor
}

private fun regularPoly(
    sides: Int,
    rotOffsetRad: Double = -Math.PI / 2.0,
    yStretch: Float = 1f,
    roundFrac: Float = 0.14f,
    customAnchorY: Float? = null
): Pair<List<Offset>, Offset?> {
    val verts = (0 until sides).map { k ->
        val a = (rotOffsetRad + k * (2.0 * Math.PI / sides)).toFloat()
        Offset(cos(a), sin(a))
    }
    val anchor = if (customAnchorY != null) {
        Offset(0f, customAnchorY)
    } else {
        Offset(cos(rotOffsetRad.toFloat()), sin(rotOffsetRad.toFloat()))
    }
    return roundedPolyLoop(verts, roundFrac, yStretch = yStretch, anchor = anchor)
}

private fun archLoop(radius: Float = 0.9f): Pair<List<Offset>, Offset?> {
    val out = ArrayList<Offset>(180)
    // Start at top center (0, -radius) moving clockwise
    for (i in 0..40) {
        val a = (-PI_F / 2f) + (PI_F / 2f) * (i / 40f)
        out.add(Offset(radius * cos(a), radius * sin(a)))
    }
    // Right side down to bottom corner fillet center y = radius * 1.05
    val wallBottomY = radius * 1.12f
    val filletR = radius * 0.24f
    val fy = wallBottomY - filletR
    val fx = radius - filletR
    for (i in 0..16) {
        val a = (PI_F / 2f) * (i / 16f)
        out.add(Offset(fx + filletR * cos(a), fy + filletR * sin(a)))
    }
    // Bottom left fillet
    val lx = -(radius - filletR)
    for (i in 0..16) {
        val a = PI_F / 2f + (PI_F / 2f) * (i / 16f)
        out.add(Offset(lx + filletR * cos(a), fy + filletR * sin(a)))
    }
    // Left wall up and left dome arc from PI to 3PI/2
    for (i in 0..40) {
        val a = PI_F + (PI_F / 2f) * (i / 40f)
        out.add(Offset(radius * cos(a), radius * sin(a)))
    }
    return out to Offset(0f, -radius)
}

private fun ghostLoop(radius: Float = 1f): Pair<List<Offset>, Offset?> {
    val out = ArrayList<Offset>(240)
    // Top dome from (0, -radius) clockwise to (radius, 0)
    for (i in 0..40) {
        val a = (-PI_F / 2f) + (PI_F / 2f) * (i / 40f)
        out.add(Offset(radius * cos(a), radius * sin(a)))
    }
    val hemY = radius * 0.62f
    // Right wall down from (radius, 0) to (radius, hemY)
    for (i in 1 until 24) {
        val t = i / 24f
        out.add(Offset(radius, hemY * t))
    }
    // Three smooth rounded scallop waves along the hem from x = +radius to x = -radius
    for (i in 0..120) {
        val u = i / 120f
        val x = radius * (1f - 2f * u)
        val wave = 0.5f - 0.5f * cos(6f * PI_F * u)
        val y = hemY + radius * 0.34f * wave
        out.add(Offset(x, y))
    }
    // Left wall up from (-radius, hemY) to (-radius, 0)
    for (i in 1 until 24) {
        val t = i / 24f
        out.add(Offset(-radius, hemY * (1f - t)))
    }
    // Left dome from PI to 3PI/2 back to (0, -radius)
    for (i in 0..40) {
        val a = PI_F + (PI_F / 2f) * (i / 40f)
        out.add(Offset(radius * cos(a), radius * sin(a)))
    }
    return out to Offset(0f, -radius)
}

private fun semicircleLoop(): Pair<List<Offset>, Offset?> {
    val out = ArrayList<Offset>(160)
    val r = 1f
    val bottomY = 0.16f
    val cr = 0.14f
    // Top dome from (0, -1) clockwise to (1, 0)
    for (i in 0..40) {
        val a = (-PI_F / 2f) + (PI_F / 2f) * (i / 40f)
        out.add(Offset(r * cos(a), r * sin(a)))
    }
    // Bottom-right fillet centered at (r - cr, bottomY - cr)
    val bcy = bottomY - cr
    val bcx = r - cr
    for (i in 0..12) {
        val a = (PI_F / 2f) * (i / 12f)
        out.add(Offset(bcx + cr * cos(a), bcy + cr * sin(a)))
    }
    // Bottom-left fillet centered at (-bcx, bcy)
    for (i in 0..12) {
        val a = PI_F / 2f + (PI_F / 2f) * (i / 12f)
        out.add(Offset(-bcx + cr * cos(a), bcy + cr * sin(a)))
    }
    // Left wall back to (-r, 0) then left dome back to (0, -1)
    for (i in 0..40) {
        val a = PI_F + (PI_F / 2f) * (i / 40f)
        out.add(Offset(r * cos(a), r * sin(a)))
    }
    return out to Offset(0f, -1f)
}

private fun pillLoop(): Pair<List<Offset>, Offset?> {
    val out = ArrayList<Offset>(140)
    val r = 0.5f
    val cxR = 0.55f
    val cxL = -0.55f
    // From top-center (0, -r) clockwise to right end, right semicircle, bottom, left semicircle
    out.add(Offset(0f, -r))
    for (i in 0..20) out.add(Offset(cxR * (i / 20f), -r))
    for (i in 1..36) {
        val a = (-PI_F / 2f) + PI_F * (i / 36f)
        out.add(Offset(cxR + r * cos(a), r * sin(a)))
    }
    for (i in 0..20) out.add(Offset(cxR + (cxL - cxR) * (i / 20f), r))
    for (i in 1..36) {
        val a = (PI_F / 2f) + PI_F * (i / 36f)
        out.add(Offset(cxL + r * cos(a), r * sin(a)))
    }
    return out to Offset(0f, -r)
}

private fun heartLoop(): Pair<List<Offset>, Offset?> {
    val out = ArrayList<Offset>(1000)
    val steps = 1000
    for (i in 0 until steps) {
        val u = (i.toDouble() / steps) * (2.0 * Math.PI)
        val su = sin(u)
        val x = (16.0 * su * su * su).toFloat()
        val y = (-(13.0 * cos(u) - 5.0 * cos(2 * u) - 2.0 * cos(3 * u) - cos(4 * u))).toFloat()
        out.add(Offset(x, y))
    }
    // Smooth the bottom point just a touch so it reads like M3's soft heart
    var pts = out
    repeat(2) {
        val next = ArrayList<Offset>(pts.size)
        val m = pts.size
        for (i in 0 until m) {
            val a = pts[i]
            val b = pts[(i + 1) % m]
            next.add(Offset(0.94f * a.x + 0.06f * b.x, 0.94f * a.y + 0.06f * b.y))
        }
        pts = next
    }
    // Local cleft point is (0, -5)
    return pts to Offset(0f, -5f)
}

private fun fanLoop(): Pair<List<Offset>, Offset?> {
    val out = ArrayList<Offset>(160)
    // Fan sector symmetric around straight up, apex at origin (0,0), outer radius 1.0
    val halfSpread = 0.96f // radians (~55 deg)
    // Build polygon order: apex -> right arc start -> along arc to left -> back to apex (clockwise)
    val apex = Offset(0f, 0f)
    val verts = ArrayList<Offset>()
    verts.add(apex)
    for (i in 0..40) {
        val a = (-PI_F / 2f + halfSpread) - (2f * halfSpread) * (i / 40f)
        verts.add(Offset(cos(a), sin(a)))
    }
    return roundedPolyLoop(verts, 0.10f, yStretch = 1f, anchor = Offset(0f, -1f))
}

private fun computeKindPoints(kind: ExpressiveKind): List<Offset> {
    val rawAndAnchor: Pair<List<Offset>, Offset?> = when (kind) {
        ExpressiveKind.Circle -> superellipseLoop(2.0, 1f, 1f)
        ExpressiveKind.Oval -> superellipseLoop(2.0, 1.32f, 0.84f)
        ExpressiveKind.Pill -> pillLoop()
        ExpressiveKind.SoftSquare -> superellipseLoop(6.2, 1f, 1f)
        ExpressiveKind.Squircle -> superellipseLoop(3.5, 1f, 1f)
        ExpressiveKind.Clover4 -> waveLoop(4, 0.50f, sharpness = 0.40)
        ExpressiveKind.Clover8 -> waveLoop(8, 0.56f, sharpness = 0.48)
        ExpressiveKind.Cookie4 -> waveLoop(4, 0.83f, sharpness = 0.72)
        ExpressiveKind.Cookie7 -> waveLoop(7, 0.85f, sharpness = 0.68)
        ExpressiveKind.Cookie9 -> waveLoop(9, 0.86f, sharpness = 0.75)
        ExpressiveKind.Cookie12 -> waveLoop(12, 0.88f, sharpness = 0.80)
        ExpressiveKind.Flower5 -> waveLoop(5, 0.54f, sharpness = 0.42)
        ExpressiveKind.Flower8 -> waveLoop(8, 0.64f, sharpness = 0.50)
        ExpressiveKind.Sunny -> waveLoop(12, 0.76f, sharpness = 0.55)
        ExpressiveKind.VerySunny -> waveLoop(16, 0.82f, sharpness = 0.60)
        ExpressiveKind.SoftBurst -> waveLoop(4, 0.55f, sharpness = 1.25)
        ExpressiveKind.Burst -> waveLoop(12, 0.52f, sharpness = 1.20)
        ExpressiveKind.SpikyBurst -> waveLoop(16, 0.62f, sharpness = 1.15)
        ExpressiveKind.Triangle -> regularPoly(3, -Math.PI / 2.0, roundFrac = 0.18f)
        ExpressiveKind.Diamond -> regularPoly(4, -Math.PI / 2.0, roundFrac = 0.12f)
        ExpressiveKind.Pentagon -> regularPoly(5, -Math.PI / 2.0, roundFrac = 0.15f)
        ExpressiveKind.Hexagon -> regularPoly(6, -Math.PI / 2.0, roundFrac = 0.13f)
        ExpressiveKind.Heptagon -> regularPoly(7, -Math.PI / 2.0, roundFrac = 0.15f)
        ExpressiveKind.Octagon -> regularPoly(
            8,
            -Math.PI / 2.0 + Math.PI / 8.0,
            roundFrac = 0.12f,
            customAnchorY = -cos(Math.PI / 8.0).toFloat()
        )
        ExpressiveKind.Gem -> regularPoly(
            6,
            -Math.PI / 2.0 + Math.PI / 6.0,
            yStretch = 0.90f,
            roundFrac = 0.15f,
            customAnchorY = -0.8660254f
        )
        ExpressiveKind.Trapezoid -> roundedPolyLoop(
            listOf(Offset(-0.62f, -0.85f), Offset(0.62f, -0.85f), Offset(1.1f, 0.85f), Offset(-1.1f, 0.85f)),
            roundFrac = 0.18f,
            anchor = Offset(0f, -0.85f)
        )
        ExpressiveKind.Slanted -> roundedPolyLoop(
            listOf(Offset(-0.42f, -0.85f), Offset(0.98f, -0.85f), Offset(0.42f, 0.85f), Offset(-0.98f, 0.85f)),
            roundFrac = 0.20f,
            anchor = Offset(0f, -0.85f)
        )
        ExpressiveKind.Arch -> archLoop()
        ExpressiveKind.Ghost -> ghostLoop()
        ExpressiveKind.Semicircle -> semicircleLoop()
        ExpressiveKind.Fan -> fanLoop()
        ExpressiveKind.Heart -> heartLoop()
    }

    val oriented = ensureClockwise(rawAndAnchor.first)
    val anchor = rawAndAnchor.second
    val rotated = if (anchor != null) {
        var bestIdx = 0
        var bestD = Float.MAX_VALUE
        for (i in oriented.indices) {
            val dx = oriented[i].x - anchor.x
            val dy = oriented[i].y - anchor.y
            val d = dx * dx + dy * dy
            if (d < bestD) { bestD = d; bestIdx = i }
        }
        List(oriented.size) { oriented[(bestIdx + it) % oriented.size] }
    } else {
        // Pick topmost point nearest horizontal center
        var bestIdx = 0
        var bestScore = Float.MAX_VALUE
        val meanX = oriented.map { it.x }.average().toFloat()
        for (i in oriented.indices) {
            val score = oriented[i].y + abs(oriented[i].x - meanX) * 0.6f
            if (score < bestScore) { bestScore = score; bestIdx = i }
        }
        List(oriented.size) { oriented[(bestIdx + it) % oriented.size] }
    }
    val fitted = fitUniform(rotated, targetSpan = 0.94f)
    return resampleClosedFromStart(fitted, SAMPLE_COUNT)
}

private fun signedDoubleArea(pts: List<Offset>): Float {
    var a = 0f
    for (i in pts.indices) {
        val p = pts[i]
        val q = pts[(i + 1) % pts.size]
        a += p.x * q.y - q.x * p.y
    }
    return a
}

private fun ensureClockwise(pts: List<Offset>): List<Offset> =
    if (signedDoubleArea(pts) < 0f) pts.asReversed() else pts

private fun fitUniform(pts: List<Offset>, targetSpan: Float): List<Offset> {
    var minX = Float.MAX_VALUE
    var maxX = -Float.MAX_VALUE
    var minY = Float.MAX_VALUE
    var maxY = -Float.MAX_VALUE
    for (p in pts) {
        minX = min(minX, p.x)
        maxX = max(maxX, p.x)
        minY = min(minY, p.y)
        maxY = max(maxY, p.y)
    }
    val w = maxX - minX
    val h = maxY - minY
    val span = maxOf(w, h).coerceAtLeast(0.0001f)
    val scale = targetSpan / span
    val cx = (minX + maxX) / 2f
    val cy = (minY + maxY) / 2f
    return pts.map { Offset(0.5f + (it.x - cx) * scale, 0.5f + (it.y - cy) * scale) }
}

/** Walks arc-length from index 0 of [dense] returning [count] uniformly spaced points. */
private fun resampleClosedFromStart(dense: List<Offset>, count: Int): List<Offset> {
    val n = dense.size
    if (n < 2) return List(count) { dense.firstOrNull() ?: Offset(0.5f, 0.5f) }
    val cum = FloatArray(n + 1)
    for (i in 0 until n) {
        val a = dense[i]
        val b = dense[(i + 1) % n]
        val dx = b.x - a.x
        val dy = b.y - a.y
        cum[i + 1] = cum[i] + sqrt(dx * dx + dy * dy)
    }
    val total = cum[n]
    if (total <= 0.00001f) return List(count) { dense[0] }

    val out = ArrayList<Offset>(count)
    var seg = 0
    for (k in 0 until count) {
        val target = (total.toDouble() * (k.toDouble() / count)).toFloat()
        while (seg < n - 1 && cum[seg + 1] < target) seg++
        val segStart = cum[seg]
        val segLen = (cum[seg + 1] - segStart).coerceAtLeast(0.000001f)
        val t = ((target - segStart) / segLen).coerceIn(0f, 1f)
        val p = dense[seg]
        val q = dense[(seg + 1) % n]
        out.add(Offset(p.x + (q.x - p.x) * t, p.y + (q.y - p.y) * t))
    }
    return out
}

// ---------------- Domain mappings ----------------

/** Signature M3 Expressive shape for a genre key (built-in or custom). */
fun genreShapeKind(genreKey: String): ExpressiveKind = when (genreKey) {
    Genre.Fantasy.name -> ExpressiveKind.SoftBurst
    Genre.Mystery.name -> ExpressiveKind.Arch
    Genre.Drama.name -> ExpressiveKind.Gem
    Genre.SciFi.name -> ExpressiveKind.Hexagon
    Genre.Romance.name -> ExpressiveKind.Heart
    Genre.Thriller.name -> ExpressiveKind.Slanted
    else -> {
        val palette = listOf(
            ExpressiveKind.Cookie7,
            ExpressiveKind.Flower5,
            ExpressiveKind.Clover4,
            ExpressiveKind.Fan,
            ExpressiveKind.Octagon,
            ExpressiveKind.Ghost
        )
        val idx = ((genreKey.hashCode() % palette.size) + palette.size) % palette.size
        palette[idx]
    }
}

/** Vivid fixed M3 Expressive accent color for genre shapes (reads on light & dark). */
fun genreShapeColor(genreKey: String): Color = when (genreKey) {
    Genre.Fantasy.name -> Color(0xFFA372F5) // vivid violet
    Genre.Mystery.name -> Color(0xFF5B9FE0) // moonlit blue
    Genre.Drama.name -> Color(0xFFE06379) // coral crimson
    Genre.SciFi.name -> Color(0xFF35B5A8) // bright teal
    Genre.Romance.name -> Color(0xFFE57BA8) // soft pink
    Genre.Thriller.name -> Color(0xFFE88A47) // warm tangerine
    else -> {
        val pool = listOf(
            Color(0xFFA372F5),
            Color(0xFF5B9FE0),
            Color(0xFF35B5A8),
            Color(0xFFE57BA8),
            Color(0xFFE88A47),
            Color(0xFFE06379)
        )
        pool[((genreKey.hashCode() % pool.size) + pool.size) % pool.size]
    }
}

/** Distinct expressive shape per Story Bible section. */
fun bibleTypeShapeKind(type: BibleType): ExpressiveKind = when (type) {
    BibleType.Worldbuilding -> ExpressiveKind.Octagon
    BibleType.Characters -> ExpressiveKind.Arch
    BibleType.Plot -> ExpressiveKind.Slanted
    BibleType.Themes -> ExpressiveKind.Clover4
    BibleType.Elements -> ExpressiveKind.Diamond
}
