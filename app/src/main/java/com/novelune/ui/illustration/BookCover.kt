package com.novelune.ui.illustration

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Arrangement
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextAlign
import com.novelune.domain.model.Book
import com.novelune.domain.model.CoverEffect
import com.novelune.domain.model.CoverKind
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import java.io.File

/**
 * Renders a book cover. Three kinds:
 *  - IMAGE  — user-imported image, full-bleed
 *  - COLOR  — flat color with genre label + title
 *  - STUDIO — imported image + overlay effect + custom text
 *
 * Set [compact] for small thumbnails (no text, no genre label).
 */
@Composable
fun BookCover(
    book: Book,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val shape = if (compact) androidx.compose.foundation.shape.RoundedCornerShape(10.dp) else SquircleShapeInstance
    when (book.coverKind) {
        CoverKind.IMAGE -> IdleCover(book.coverImagePath, modifier.clip(shape))
        CoverKind.COLOR -> ColorCover(
            color = book.coverColor?.let { parseHexColor(it) } ?: NoveluneColors.PrimaryContainer,
            text = book.title.ifBlank { "Untitled" },
            genre = book.genre.displayName,
            modifier = modifier.clip(shape),
            compact = compact
        )
        CoverKind.STUDIO -> StudioCover(
            imagePath = book.coverImagePath,
            effect = book.coverEffect,
            text = book.coverText?.ifBlank { null } ?: book.title.ifBlank { "Untitled" },
            textColor = book.coverTextColor?.let { parseHexColor(it) } ?: Color(0xFFFFFFFF),
            modifier = modifier.clip(shape),
            compact = compact
        )
    }
}

/** Parses "#RRGGBB" or "#RRGGBBAA" hex; falls back to transparent. */
val defaultCoverTextColor = Color(0xFFFFFFFF)

internal fun parseHexColor(hex: String): Color {
    return try {
        val h = hex.removePrefix("#")
        when (h.length) {
            6 -> {
                val r = h.substring(0, 2).toInt(16)
                val g = h.substring(2, 4).toInt(16)
                val b = h.substring(4, 6).toInt(16)
                Color(r, g, b)
            }
            8 -> {
                val r = h.substring(0, 2).toInt(16)
                val g = h.substring(2, 4).toInt(16)
                val b = h.substring(4, 6).toInt(16)
                val a = h.substring(6, 8).toInt(16)
                Color(r, g, b, a)
            }
            else -> Color.White
        }
    } catch (_: Exception) {
        Color.White
    }
}

/** Decodes a local image file into an [ImageBitmap] (off the UI thread isn't needed for small covers). */
private fun loadBitmap(path: String): ImageBitmap? = try {
    BitmapFactory.decodeFile(path)?.asImageBitmap()
} catch (_: Exception) {
    null
}

private fun Color.luminance(): Float {
    return 0.2126f * red + 0.7152f * green + 0.0722f * blue
}

private fun contrastOn(color: Color): Color =
    if (color.luminance() > 0.5f) Color(0xFF062B30) else Color(0xFFFFFFFF)

@Composable
private fun IdleCover(imagePath: String?, modifier: Modifier) {
    Box(
        modifier = modifier.background(NoveluneColors.SurfaceContainerHigh),
        contentAlignment = Alignment.Center
    ) {
        val fileBitmap = remember(imagePath) {
            if (imagePath != null && File(imagePath).exists()) loadBitmap(imagePath!!) else null
        }
        if (fileBitmap != null) {
            Image(
                painter = BitmapPainter(fileBitmap),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text("No image", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextDim)
        }
    }
}

@Composable
private fun ColorCover(
    color: Color,
    text: String,
    genre: String,
    modifier: Modifier,
    compact: Boolean
) {
    val onColor = contrastOn(color)
    Box(modifier = modifier.background(color)) {
        if (!compact) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = genre.uppercase(),
                    style = NoveluneTypography.labelSmall.copy(letterSpacing = 2.sp),
                    color = onColor.copy(alpha = 0.75f)
                )
                Text(
                    text = text,
                    style = NoveluneTypography.headlineMedium.copy(lineHeight = 32.sp),
                    color = onColor,
                    maxLines = 3,
                    textAlign = TextAlign.Start
                )
            }
        }
    }
}

@Composable
private fun StudioCover(
    imagePath: String?,
    effect: CoverEffect,
    text: String,
    textColor: Color,
    modifier: Modifier,
    compact: Boolean
) {
    val hasImage = imagePath != null && !imagePath.isBlank() && File(imagePath).exists()
    Box(modifier = modifier.background(NoveluneColors.SurfaceContainerHigh)) {
        val fileBitmap = remember(imagePath) { if (hasImage) loadBitmap(imagePath!!) else null }
        if (fileBitmap != null) {
            Image(
                painter = BitmapPainter(fileBitmap),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            when (effect) {
                CoverEffect.SCRIM -> {
                    drawRect(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.42f to Color.Transparent,
                            0.66f to Color.Black.copy(alpha = 0.5f),
                            1f to Color.Black.copy(alpha = 0.68f)
                        ),
                        topLeft = androidx.compose.ui.geometry.Offset(0f, 0f),
                        size = size
                    )
                }
                CoverEffect.VIGNETTE -> {
                    drawRect(
                        Brush.radialGradient(
                            0.3f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.55f),
                            center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f),
                            radius = maxOf(size.width, size.height) * 0.78f
                        ),
                        topLeft = androidx.compose.ui.geometry.Offset(0f, 0f),
                        size = size
                    )
                }
                CoverEffect.WAVE -> {
                    val w = size.width
                    val h = size.height
                    val midY = h * 0.7f
                    val path = Path()
                    path.moveTo(0f, midY)
                    val points = 48
                    for (i in 0..points) {
                        val x = (i.toFloat() / points.toFloat()) * w
                        val y = midY + kotlin.math.sin(i.toFloat() / points.toFloat() * 3.2f * Math.PI.toFloat()) * h * 0.05f
                        path.lineTo(x, y)
                    }
                    path.lineTo(w, h)
                    path.lineTo(0f, h)
                    path.close()
                    drawPath(path, color = NoveluneColors.Primary.copy(alpha = 0.94f))
                }
                CoverEffect.NONE -> Unit
            }
        }

        if (!compact) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.Bottom
            ) {
                if (effect == CoverEffect.WAVE) {
                    Text(
                        text = text,
                        style = NoveluneTypography.headlineMedium.copy(lineHeight = 30.sp),
                        color = Color(0xFF05262B),
                        maxLines = 3,
                        modifier = Modifier.padding(bottom = 30.dp)
                    )
                } else {
                    Text(
                        text = text,
                        style = NoveluneTypography.headlineMedium.copy(lineHeight = 30.sp),
                        color = textColor,
                        maxLines = 3
                    )
                }
            }
        }
    }
}
