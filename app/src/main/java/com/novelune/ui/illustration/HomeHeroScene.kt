package com.novelune.ui.illustration

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.StrokeCap
import androidx.compose.ui.unit.dp
import com.novelune.ui.theme.NoveluneColors

/**
 * Hand-crafted home hero — a cozy midnight desk with an open glowing book, a
 * lamp, a quill, a stack of books and a small plant. Flat shapes only, drawn in
 * code — no photos, no raster.
 */
@Composable
fun HomeHeroScene(modifier: Modifier = Modifier) {
    val cream = NoveluneColors.Cream
    val coral = NoveluneColors.Coral
    val warm = NoveluneColors.WarmGlow
    val ink = NoveluneColors.OnPrimary
    val bg = NoveluneColors.Background
    val surface = NoveluneColors.SurfaceContainer
    val surfaceHigh = NoveluneColors.SurfaceContainerHigh
    val surfaceHighest = NoveluneColors.SurfaceContainerHighest
    val teal = NoveluneColors.Primary
    val tealDark = NoveluneColors.Secondary
    val tealContainer = NoveluneColors.PrimaryContainer
    val tealLight = NoveluneColors.Tertiary

    Canvas(modifier = modifier.fillMaxWidth().height(224.dp)) {
        val w = size.width
        val h = size.height
        fun u(x: Float, y: Float) = Offset(x * w, y * h)

        // ---- focal disc behind the desk
        val disc = u(0.37f, 0.60f)
        drawCircle(color = surface.copy(alpha = 0.85f), radius = h * 0.46f, center = disc)

        // ---- crescent moon, top right
        val moon = u(0.83f, 0.18f)
        drawCircle(color = warm, radius = h * 0.135f, center = moon)
        drawCircle(color = bg, radius = h * 0.108f, center = Offset(moon.x - h * 0.062f, moon.y - h * 0.038f))

        // ---- sparkles scattered around
        drawSpark(u(0.10f, 0.20f), h * 0.052f, warm)
        drawSpark(u(0.66f, 0.10f), h * 0.038f, tealLight)
        drawSpark(u(0.55f, 0.44f), h * 0.032f, coral)
        drawSpark(u(0.90f, 0.40f), h * 0.030f, tealLight)

        // ---- desk plank
        val deskY = 0.74f
        val deskH = 0.055f
        drawRoundRect(
            color = surfaceHigh,
            topLeft = u(0.045f, deskY),
            size = Size(w * 0.905f, h * deskH),
            cornerRadius = CornerRadius(6f)
        )

        // ---- desk lamp (left, standing on the desk plank)
        val lampX = 0.17f
        drawRoundRect(
            color = coral,
            topLeft = u(lampX - 0.028f, deskY - 0.020f),
            size = Size(w * 0.056f, h * 0.032f),
            cornerRadius = CornerRadius(5f)
        )
        drawLine(
            color = coral,
            start = u(lampX, deskY - 0.018f),
            end = u(lampX, 0.40f),
            strokeWidth = h * 0.022f,
            cap = StrokeCap.Round
        )
        // shade — cone facing the book
        val shadeTip = u(lampX, 0.40f)
        drawPath(
            Path().apply {
                moveTo(shadeTip.x - w * 0.004f, shadeTip.y - h * 0.055f)
                lineTo(shadeTip.x + w * 0.088f, shadeTip.y - h * 0.052f)
                lineTo(shadeTip.x + w * 0.088f, shadeTip.y + h * 0.028f)
                lineTo(shadeTip.x - w * 0.004f, shadeTip.y + h * 0.045f)
                close()
            },
            color = coral
        )
        // warm beam toward the open book
        val book = u(0.47f, 0.585f)
        drawPath(
            Path().apply {
                moveTo(shadeTip.x + w * 0.088f, shadeTip.y - h * 0.02f)
                lineTo(book.x - w * 0.055f, book.y - h * 0.055f)
                lineTo(book.x - w * 0.055f, book.y + h * 0.10f)
                close()
            },
            color = warm.copy(alpha = 0.22f)
        )
        drawCircle(color = warm, radius = h * 0.032f, center = Offset(shadeTip.x + w * 0.088f, shadeTip.y - h * 0.01f))

        // ---- open book on the desk (center)
        val cx = book.x
        val cy = book.y + h * 0.10f
        val bookW = w * 0.155f
        val bookH = h * 0.17f
        // teal cover under pages
        drawPath(
            Path().apply {
                moveTo(cx, cy - bookH * 0.58f)
                lineTo(cx - bookW, cy - bookH * 0.40f)
                lineTo(cx - bookW, cy + bookH * 0.52f)
                lineTo(cx, cy + bookH * 0.40f)
                close()
            },
            color = tealDark
        )
        drawPath(
            Path().apply {
                moveTo(cx, cy - bookH * 0.58f)
                lineTo(cx + bookW, cy - bookH * 0.40f)
                lineTo(cx + bookW, cy + bookH * 0.52f)
                lineTo(cx, cy + bookH * 0.40f)
                close()
            },
            color = tealDark
        )
        // cream pages (slightly inset)
        val pageInset = h * 0.016f
        drawPath(
            Path().apply {
                moveTo(cx, cy - bookH * 0.50f)
                lineTo(cx - bookW + pageInset, cy - bookH * 0.34f)
                lineTo(cx - bookW + pageInset, cy + bookH * 0.44f)
                lineTo(cx, cy + bookH * 0.36f)
                close()
            },
            color = cream
        )
        drawPath(
            Path().apply {
                moveTo(cx, cy - bookH * 0.50f)
                lineTo(cx + bookW - pageInset, cy - bookH * 0.34f)
                lineTo(cx + bookW - pageInset, cy + bookH * 0.44f)
                lineTo(cx, cy + bookH * 0.36f)
                close()
            },
            color = cream
        )
        // crease
        drawLine(
            color = ink.copy(alpha = 0.55f),
            start = Offset(cx, cy - bookH * 0.50f),
            end = Offset(cx, cy + bookH * 0.36f),
            strokeWidth = h * 0.008f,
            cap = StrokeCap.Round
        )
        // text lines on the pages — left page
        val textLineColor = ink.copy(alpha = 0.42f)
        for (i in 0 until 3) {
            val ty = cy - bookH * 0.24f + i * bookH * 0.19f
            drawLine(
                color = textLineColor,
                start = Offset(cx - bookW + pageInset * 2f, ty),
                end = Offset(cx - pageInset * 1.5f, ty),
                strokeWidth = h * 0.012f,
                cap = StrokeCap.Round
            )
        }
        // text lines on the right page (shorter — a fresh story)
        for (i in 0 until 2) {
            val ty = cy - bookH * 0.24f + i * bookH * 0.19f
            drawLine(
                color = textLineColor,
                start = Offset(cx + pageInset * 1.5f, ty),
                end = Offset(cx + bookW - pageInset * 2f, ty),
                strokeWidth = h * 0.012f,
                cap = StrokeCap.Round
            )
        }

        // ---- quill in a small cup on the book's right page edge
        val cupX = cx + bookW + w * 0.035f
        val cupY = cy + bookH * 0.28f
        drawRoundRect(
            color = tealContainer,
            topLeft = Offset(cupX - w * 0.021f, cupY - h * 0.012f),
            size = Size(w * 0.042f, h * 0.085f),
            cornerRadius = CornerRadius(5f)
        )
        // quill shaft + feather silhouette
        val tipX = cupX + w * 0.035f
        val tipY = cupY + h * 0.16f
        drawLine(
            color = coral,
            start = Offset(cupX + w * 0.002f, cupY - h * 0.01f),
            end = Offset(tipX, tipY),
            strokeWidth = h * 0.011f,
            cap = StrokeCap.Round
        )
        drawPath(
            Path().apply {
                moveTo(tipX, tipY)
                lineTo(tipX + w * 0.052f, tipY - h * 0.30f)
                quadraticTo(tipX + w * 0.075f, tipY - h * 0.10f, tipX + w * 0.032f, tipY - h * 0.04f)
                close()
            },
            color = warm
        )

        // ---- book stack on the right (above desk)
        val stackX = 0.72f
        val books = listOf(
            Triple(surfaceHighest, 0.105f),
            Triple(coral, 0.080f),
            Triple(teal, 0.100f)
        )
        var stackBase = deskY
        books.forEach { (color, bookH) ->
            val top = stackBase - bookH
            drawRoundRect(
                color = color,
                topLeft = u(stackX, top),
                size = Size(w * 0.20f, h * bookH),
                cornerRadius = CornerRadius(4f)
            )
            // spine line
            drawLine(
                color = ink.copy(alpha = 0.30f),
                start = u(stackX + 0.028f, top + bookH * 0.24f),
                end = u(stackX + 0.028f, top + bookH * 0.76f),
                strokeWidth = h * 0.008f,
                cap = StrokeCap.Round
            )
            stackBase = top
        }

        // ---- small plant on the far right of the desk
        val potX = 0.925f
        val potBase = deskY - 0.028f
        drawPath(
            Path().apply {
                moveTo(w * (potX - 0.042f), potBase * h)
                lineTo(w * (potX - 0.028f), potBase * h - h * 0.085f)
                lineTo(w * (potX + 0.028f), potBase * h - h * 0.085f)
                lineTo(w * (potX + 0.042f), potBase * h)
                close()
            },
            color = coral
        )
        // leaves
        drawLeaf(Offset(w * potX, potBase * h - h * 0.090f), h * 0.052f, teal, -28f)
        drawLeaf(Offset(w * (potX - 0.012f), potBase * h - h * 0.090f), h * 0.044f, tealLight, 18f)
        drawLeaf(Offset(w * potX, potBase * h - h * 0.100f), h * 0.058f, teal, 0f)
    }
}

private fun DrawScope.drawSpark(center: Offset, radius: Float, color: Color) {
    drawPath(sparklePath(center.x, center.y, radius), color = color)
}

private fun DrawScope.drawLeaf(center: Offset, size: Float, color: Color, rotationDeg: Float) {
    drawPath(
        Path().apply {
            moveTo(center.x, center.y - size)
            quadraticTo(center.x + size * 0.55f, center.y - size * 0.25f, center.x, center.y + size)
            quadraticTo(center.x - size * 0.55f, center.y - size * 0.25f, center.x, center.y - size)
            close()
        },
        color = color,
        rotation = rotationDeg,
        pivot = center
    )
}
