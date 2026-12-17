package com.novelune.ui.illustration

import androidx.compose.foundation.Canvas
import kotlin.math.pow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.novelune.ui.theme.NoveluneColors

/**
 * Simple, clean hero scene for the home screen. Big squircle card, one moon,
 * a hand-placed star, a cookie shape, a wavy horizon. Flat shapes only.
 */
@Composable
fun HomeHeroScene(modifier: Modifier = Modifier) {
    val tealDark = NoveluneColors.PrimaryContainer
    val teal = NoveluneColors.Primary
    val warm = NoveluneColors.WarmGlow
    val coral = NoveluneColors.Coral
    val cream = NoveluneColors.Cream

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp)
    ) {
        val w = size.width
        val h = size.height

        // squircle card backdrop
        val card = androidx.compose.ui.geometry.Rect(w * 0.04f, h * 0.06f, w * 0.96f, h * 0.94f)
        drawSquircle(card, tealDark)

        // wavy horizon band at the bottom inside the card
        val lineY = h * 0.66f
        val wave = Path()
        wave.moveTo(card.left, lineY)
        val steps = 48
        for (i in 0..steps) {
            val x = card.left + (card.width * i.toFloat() / steps.toFloat())
            val y = lineY + kotlin.math.sin(i.toFloat() / steps.toFloat() * 2.4f * Math.PI.toFloat()) * h * 0.052f
            wave.lineTo(x, y)
        }
        wave.lineTo(card.right, card.bottom)
        wave.lineTo(card.left, card.bottom)
        wave.close()
        drawPath(wave, color = NoveluneColors.Secondary.copy(alpha = 0.55f))

        // crescent moon — top right
        val moonCx = w * 0.72f
        val moonCy = h * 0.30f
        val moonR = h * 0.115f
        drawCircle(color = warm, radius = moonR, center = Offset(moonCx, moonCy))
        drawCircle(color = tealDark, radius = moonR * 0.78f, center = Offset(moonCx - moonR * 0.45f, moonCy - moonR * 0.3f))

        // 4-point star — a little off center, cream
        val starCx = w * 0.36f
        val starCy = h * 0.44f
        val starR = h * 0.16f
        drawPath(sparklePath(starCx, starCy, starR), color = cream)

        // small stars around
        drawPath(sparklePath(w * 0.15f, h * 0.30f, h * 0.052f), color = NoveluneColors.Tertiary)
        drawPath(sparklePath(w * 0.52f, h * 0.18f, h * 0.04f), color = NoveluneColors.OnBackground.copy(alpha = 0.7f))
        drawPath(sparklePath(w * 0.60f, h * 0.78f, h * 0.042f), color = coral)

        // cookie planet — bottom left, inside the wave area
        val cookieCx = w * 0.24f
        val cookieCy = h * 0.80f
        val cookieR = h * 0.085f
        drawCookie(cookieCx, cookieCy, cookieR, coral)
        // tiny shine dot
        drawCircle(color = coral.copy(alpha = 0.6f), radius = cookieR * 0.34f, center = Offset(cookieCx - cookieR * 0.42f, cookieCy - cookieR * 0.44f))
    }
}

private fun DrawScope.drawSquircle(card: androidx.compose.ui.geometry.Rect, color: Color) {
    val cx = card.center.x
    val cy = card.center.y
    val a = card.width / 2f
    val b = card.height / 2f
    val n = 5f
    val steps = 96
    val path = Path()
    for (i in 0..steps) {
        val t = i.toFloat() / steps.toFloat() * 2f * Math.PI.toFloat()
        val ct = kotlin.math.cos(t)
        val st = kotlin.math.sin(t)
        val sx = kotlin.math.sign(ct) * kotlin.math.abs(ct).pow(2f / n)
        val sy = kotlin.math.sign(st) * kotlin.math.abs(st).pow(2f / n)
        val x = cx + a * sx
        val y = cy + b * sy
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = color)
}

private fun DrawScope.drawCookie(cx: Float, cy: Float, r: Float, color: Color) {
    val midAngle = -Math.PI.toFloat() / 4f
    val wedge = 0.62f
    val rimLo = midAngle + wedge
    val rimHi = midAngle - wedge + 2f * Math.PI.toFloat()

    fun point(angle: Float, radius: Float) = Offset(cx + radius * kotlin.math.cos(angle), cy + radius * kotlin.math.sin(angle))

    val path = Path()
    val steps = 96
    for (i in 0..steps) {
        val t = rimLo + (rimHi - rimLo) * (i.toFloat() / steps.toFloat())
        val p = point(t, r)
        if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
    }
    val B = point(rimHi, r)
    val A = point(rimLo, r)
    path.lineTo(B.x, B.y)
    path.quadraticTo(
        point(midAngle - wedge * 0.55f, r * 0.72f).x, point(midAngle - wedge * 0.55f, r * 0.72f).y,
        point(midAngle, r * 0.58f).x, point(midAngle, r * 0.58f).y
    )
    path.quadraticTo(
        point(midAngle + wedge * 0.55f, r * 0.72f).x, point(midAngle + wedge * 0.55f, r * 0.72f).y,
        A.x, A.y
    )
    path.close()
    drawPath(path, color = color)
}
