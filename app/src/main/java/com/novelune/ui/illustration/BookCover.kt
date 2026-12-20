package com.novelune.ui.illustration

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novelune.domain.model.Book
import com.novelune.domain.model.CoverEffect
import com.novelune.domain.model.CoverKind
import com.novelune.ui.theme.FontFamilyLiterata
import com.novelune.ui.theme.NoveluneColors
import java.io.File

/**
 * Clothbound board corners: tight hinge on the spine side, softer outer boards.
 * Always give [BookCover] a 2:3 portrait frame for authentic book proportions.
 */
fun bookCoverShape(compact: Boolean = false): Shape = if (compact) {
    RoundedCornerShape(topStart = 2.dp, bottomStart = 2.dp, topEnd = 4.dp, bottomEnd = 4.dp)
} else {
    RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp, topEnd = 7.5.dp, bottomEnd = 7.5.dp)
}

private val genreClothHex = mapOf(
    "Fantasy" to "#1E4B53",
    "Mystery" to "#1D2B3A",
    "Drama" to "#6E2F2B",
    "SciFi" to "#233B5B",
    "Romance" to "#6D3E4A",
    "Thriller" to "#2B2B30"
)

private val customClothHex = listOf("#284B3C", "#4A3B5C", "#5B4636", "#36535A", "#7A4E3B")

/** Curated bookbinding cloth swatches for Cover Studio (8 rich cloths). */
val bookClothSwatches: List<String> = listOf(
    "#1E4B53", "#1D2B3A", "#233B5B", "#6E2F2B",
    "#6D3E4A", "#284B3C", "#2B2B30", "#C48833"
)

private fun hexOfClothKey(key: String?): String {
    if (key.isNullOrBlank()) return genreClothHex.getValue("Fantasy")
    val clean = key.removePrefix("custom:").trim()
    if (clean.equals("Sci-Fi", ignoreCase = true) || clean.equals("SciFi", ignoreCase = true)) return genreClothHex.getValue("SciFi")
    for ((k, v) in genreClothHex) if (clean.equals(k, ignoreCase = true)) return v
    val bucket = Math.floorMod(key.hashCode(), customClothHex.size)
    return customClothHex[bucket]
}

fun defaultClothHexForGenre(genreKey: String?): String = hexOfClothKey(genreKey)

fun clothColorForGenreKey(genreKey: String?): Color = parseHexColor(hexOfClothKey(genreKey))

/** Standalone vector genre foil emblem (for genre tiles / chips / cards). */
@Composable
fun GenreEmblem(
    genreKey: String?,
    color: Color,
    bgColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        drawGenreEmblem(
            genreKey = genreKey,
            cx = size.width * 0.5f,
            cy = size.height * 0.5f,
            r = size.minDimension * 0.46f,
            ink = color,
            bg = bgColor
        )
    }
}

/**
 * Renders a book cover (caller supplies a 2:3 portrait aspect, e.g. `aspectRatio(2f / 3f)`):
 *  - IMAGE  — imported image, full-bleed with spine hinge (falls back to clothbound cover when missing)
 *  - COLOR  — clothbound board with spine hinge, double rule frame and foil genre emblem
 *  - STUDIO — imported image (or chosen cloth backdrop) + effect + custom cover text
 *
 * [compact] renders a clean cloth + emblem thumbnail without text for small thumbnails.
 */
@Composable
fun BookCover(
    book: Book,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val shape = bookCoverShape(compact)
    val cloth = book.coverColor?.let { parseHexColor(it) } ?: clothColorForGenreKey(book.genreKey)

    when (book.coverKind) {
        CoverKind.IMAGE -> ImageOrFallbackCover(
            imagePath = book.coverImagePath,
            fallback = {
                ColorCover(
                    cloth = cloth,
                    text = book.title.ifBlank { "Untitled" },
                    author = book.penName,
                    genreKey = book.genreKey,
                    compact = compact
                )
            },
            modifier = modifier.clip(shape)
        )

        CoverKind.COLOR -> ColorCover(
            cloth = cloth,
            text = book.title.ifBlank { "Untitled" },
            author = book.penName,
            genreKey = book.genreKey,
            modifier = modifier,
            compact = compact
        )

        CoverKind.STUDIO -> StudioCover(
            imagePath = book.coverImagePath,
            effect = book.coverEffect,
            text = book.coverText?.ifBlank { null } ?: book.title.ifBlank { "Untitled" },
            textColor = book.coverTextColor?.let { parseHexColor(it) } ?: Color(0xFFFFFFFF),
            genreKey = book.genreKey,
            cloth = cloth,
            modifier = modifier,
            compact = compact
        )
    }
}

@Composable
private fun ImageOrFallbackCover(
    imagePath: String?,
    fallback: @Composable () -> Unit,
    modifier: Modifier
) {
    val bitmap = remember(imagePath) { loadBitmap(imagePath) }
    Box(modifier = modifier.background(NoveluneColors.SurfaceContainerHigh)) {
        if (bitmap != null) {
            Image(
                painter = BitmapPainter(bitmap),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawSpineHinge(size.width)
            }
        } else {
            fallback()
        }
    }
}

/** Parses "#RRGGBB" or "#RRGGBBAA" hex; falls back to deep teal cloth on bad input. */
internal fun parseHexColor(hex: String): Color {
    return try {
        val h = hex.removePrefix("#")
        when (h.length) {
            6 -> Color(
                h.substring(0, 2).toInt(16),
                h.substring(2, 4).toInt(16),
                h.substring(4, 6).toInt(16)
            )
            8 -> Color(
                h.substring(0, 2).toInt(16),
                h.substring(2, 4).toInt(16),
                h.substring(4, 6).toInt(16),
                h.substring(6, 8).toInt(16)
            )
            else -> Color(0xFF1E4B53)
        }
    } catch (_: Exception) {
        Color(0xFF1E4B53)
    }
}

private fun loadBitmap(path: String?): ImageBitmap? {
    if (path.isNullOrBlank()) return null
    return try {
        val file = File(path)
        if (!file.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        var sample = 1
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
        while (maxDim > 0 && maxDim / sample > 1080) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeFile(path, opts)?.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}

private val FoilCream = Color(0xFFF4EDE0)
private val FoilInk = Color(0xFF172A30)

private fun foilColorFor(cloth: Color): Color {
    val lum = 0.2126f * cloth.red + 0.7152f * cloth.green + 0.0722f * cloth.blue
    return if (lum > 0.44f) FoilInk else FoilCream
}

@Composable
private fun ColorCover(
    cloth: Color,
    text: String,
    author: String,
    genreKey: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val onColor = foilColorFor(cloth)
    val shape = bookCoverShape(compact)

    BoxWithConstraints(
        modifier = modifier
            .clip(shape)
            .background(cloth)
    ) {
        val w = maxWidth
        val h = maxHeight
        val density = LocalDensity.current

        Canvas(modifier = Modifier.fillMaxSize()) {
            val sw = size.width
            val sh = size.height
            if (!compact) {
                val inset = sw * 0.125f
                val inset2 = inset + sw * 0.022f
                drawRect(
                    color = onColor.copy(alpha = 120f / 255f),
                    topLeft = Offset(inset, inset),
                    size = Size(sw - 2f * inset, sh - 2f * inset),
                    style = Stroke(width = (sw * 0.009f).coerceIn(1f, 2.5f))
                )
                drawRect(
                    color = onColor.copy(alpha = 55f / 255f),
                    topLeft = Offset(inset2, inset2),
                    size = Size(sw - 2f * inset2, sh - 2f * inset2),
                    style = Stroke(width = (sw * 0.005f).coerceIn(1f, 1.5f))
                )
            }
            drawGenreEmblem(
                genreKey = genreKey,
                cx = sw * 0.53f,
                cy = if (compact) sh * 0.50f else sh * 0.34f,
                r = if (compact) sw * 0.28f else sw * 0.17f,
                ink = onColor,
                bg = cloth
            )
            drawSpineHinge(sw)
        }

        if (!compact) {
            val titleSize = with(density) { (w * 0.106f).toSp() }.coerceAtLeast(6.sp)
            val authorSize = with(density) { (w * 0.06f).toSp() }.coerceAtLeast(5.sp)

            // Title block centered around ~67% height, slightly right of spine hinge
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = h * 0.505f, bottom = h * 0.175f)
                    .padding(start = w * 0.21f, end = w * 0.145f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = text,
                    fontFamily = FontFamilyLiterata,
                    fontWeight = FontWeight.Medium,
                    fontSize = titleSize,
                    lineHeight = titleSize * 1.18f,
                    color = onColor,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }

            // Author name or small diamond printer's mark near 83% height
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(start = w * 0.20f, end = w * 0.147f, bottom = h * 0.13f),
                contentAlignment = Alignment.Center
            ) {
                if (author.isNotBlank()) {
                    Text(
                        text = author,
                        fontFamily = FontFamilyLiterata,
                        fontSize = authorSize,
                        lineHeight = authorSize * 1.2f,
                        color = onColor.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(w * 0.036f)
                            .rotate(45f)
                            .background(onColor.copy(alpha = 0.85f))
                    )
                }
            }
        }
    }
}

/** Soft dark hinge shadow + fine highlight on the spine edge. */
private fun DrawScope.drawSpineHinge(w: Float) {
    val sx = w * 0.068f
    drawRect(
        color = Color.Black.copy(alpha = 0.18f),
        topLeft = Offset(sx, 0f),
        size = Size((w * 0.018f).coerceAtLeast(1.5f), size.height)
    )
    drawLine(
        color = Color.White.copy(alpha = 0.10f),
        start = Offset(sx + w * 0.018f, 0f),
        end = Offset(sx + w * 0.018f, size.height),
        strokeWidth = 1f
    )
}

@Composable
private fun StudioCover(
    imagePath: String?,
    effect: CoverEffect,
    text: String,
    textColor: Color,
    genreKey: String,
    cloth: Color,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val shape = bookCoverShape(compact)
    val bitmap = remember(imagePath) { loadBitmap(imagePath) }

    BoxWithConstraints(
        modifier = modifier
            .clip(shape)
            .background(cloth)
    ) {
        val w = maxWidth
        val h = maxHeight
        val density = LocalDensity.current

        if (bitmap != null) {
            Image(
                painter = BitmapPainter(bitmap),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val sw = size.width
            val sh = size.height
            if (bitmap == null) {
                // Cloth-only studio backdrop: soft emblem above the text band
                drawGenreEmblem(
                    genreKey = genreKey,
                    cx = sw * 0.53f,
                    cy = sh * 0.30f,
                    r = sw * 0.16f,
                    ink = foilColorFor(cloth).copy(alpha = 0.85f),
                    bg = cloth
                )
            }
            drawSpineHinge(sw)
            when (effect) {
                CoverEffect.SCRIM -> {
                    drawRect(
                        brush = Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.42f to Color.Transparent,
                            0.68f to Color.Black.copy(alpha = 0.48f),
                            1f to Color.Black.copy(alpha = 0.78f)
                        )
                    )
                }

                CoverEffect.VIGNETTE -> {
                    drawRect(
                        brush = Brush.radialGradient(
                            0.32f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.58f),
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = maxOf(size.width, size.height) * 0.78f
                        )
                    )
                }

                CoverEffect.WAVE -> {
                    val wave = Path().apply {
                        moveTo(0f, sh * 0.70f)
                        cubicTo(sw * 0.30f, sh * 0.60f, sw * 0.68f, sh * 0.78f, sw, sh * 0.64f)
                        lineTo(sw, sh)
                        lineTo(0f, sh)
                        close()
                    }
                    drawPath(wave, color = Art.PaperCream)
                }

                CoverEffect.NONE -> Unit
            }
        }

        if (!compact) {
            val ts = with(density) { (w * 0.086f).toSp() }.coerceAtLeast(5.sp)
            if (effect == CoverEffect.WAVE) {
                // Text sits strictly on the solid cream band below the wave trough
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = h * 0.74f, bottom = h * 0.045f, start = w * 0.15f, end = w * 0.10f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = text,
                        fontFamily = FontFamilyLiterata,
                        fontWeight = FontWeight.Medium,
                        fontSize = ts,
                        lineHeight = ts * 1.18f,
                        color = Color(0xFF112C37),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = h * 0.07f, start = w * 0.15f, end = w * 0.10f),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Text(
                        text = text,
                        fontFamily = FontFamilyLiterata,
                        fontWeight = FontWeight.Medium,
                        fontSize = ts,
                        lineHeight = ts * 1.2f,
                        color = textColor,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
