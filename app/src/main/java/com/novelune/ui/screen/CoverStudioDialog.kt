package com.novelune.ui.screen

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.novelune.domain.model.Book
import com.novelune.domain.model.CoverEffect
import com.novelune.domain.model.CoverKind
import com.novelune.ui.components.PillButton
import com.novelune.ui.components.PillChip
import com.novelune.ui.components.PillVariant
import com.novelune.ui.components.pressClickable
import com.novelune.ui.components.SectionLabel
import com.novelune.ui.illustration.BookCover
import com.novelune.ui.illustration.bookClothSwatches
import com.novelune.ui.illustration.reducedMotionEnabled
import com.novelune.ui.theme.MotionTokens
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneShapes
import com.novelune.ui.theme.NoveluneTypography
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Cover Studio modal — live 2:3 cloth-corner preview, three cover modes (Image, Color, Studio),
 * gallery image import (downscaled to JPEG inside `filesDir/covers`), curated cloth swatches,
 * effects and text colors.
 *
 * Never deletes an existing book's image on Remove or Cancel — file cleanup belongs solely to
 * the caller's `onSave` (when the saved path actually changes and lives in `filesDir/covers`).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CoverStudioDialog(
    title: String,
    defaultGenreKey: String,
    initialKind: CoverKind,
    initialImagePath: String?,
    initialColor: String?,
    initialEffect: CoverEffect,
    initialText: String?,
    initialTextColor: String?,
    onSave: (
        kind: CoverKind,
        imagePath: String?,
        color: String?,
        effect: CoverEffect,
        text: String?,
        textColor: String?
    ) -> Unit,
    onClose: () -> Unit,
    authorName: String = ""
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var kind by remember { mutableStateOf(initialKind) }
    var imagePath by remember { mutableStateOf(initialImagePath) }
    var color by remember { mutableStateOf(initialColor ?: bookClothSwatches.first()) }
    var effect by remember { mutableStateOf(initialEffect) }
    var text by remember { mutableStateOf(initialText ?: "") }
    var textColor by remember { mutableStateOf(initialTextColor ?: TEXT_COLOR_SWATCHES.first()) }
    var importing by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null && !importing) {
            importing = true
            scope.launch {
                val copied = withContext(Dispatchers.IO) { copyImageIntoCovers(context, uri) }
                importing = false
                if (copied != null) {
                    // Only clean up unsaved temporary imports from earlier picks in THIS dialog session.
                    val prev = imagePath
                    if (prev != null && prev != initialImagePath && isInsideCoversDir(context, prev)) {
                        File(prev).delete()
                    }
                    imagePath = copied
                    if (kind == CoverKind.COLOR) kind = CoverKind.STUDIO
                }
            }
        }
    }

    fun close() {
        // Discard only brand-new unsaved imports created in this session; never touch the original image.
        val current = imagePath
        if (current != null && current != initialImagePath && isInsideCoversDir(context, current)) {
            File(current).delete()
        }
        onClose()
    }

    val previewBook = remember(kind, imagePath, color, effect, text, textColor, authorName, title, defaultGenreKey) {
        Book(
            id = 0,
            title = title.ifBlank { "Untitled" },
            penName = authorName,
            genres = listOf(defaultGenreKey),
            coverKind = kind,
            coverImagePath = imagePath,
            coverColor = color,
            coverEffect = effect,
            coverText = text.trim().ifBlank { null },
            coverTextColor = textColor,
            createdAt = 0,
            updatedAt = 0
        )
    }

    val reduceMotion = reducedMotionEnabled()
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val scale by animateFloatAsState(
        targetValue = if (shown) 1f else 0.92f,
        animationSpec = MotionTokens.spatial(damping = 0.92f, stiffness = 480f),
        label = "studio-scale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = MotionTokens.effects(1200f),
        label = "studio-alpha"
    )

    Dialog(
        onDismissRequest = { close() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.46f))
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .fillMaxHeight(0.92f)
                    .graphicsLayer {
                        val s = if (reduceMotion) 1f else scale
                        scaleX = s
                        scaleY = s
                        this.alpha = if (reduceMotion) 1f else alpha
                    },
                shape = NoveluneShapes.extraLarge,
                color = NoveluneColors.Background,
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Cover Studio", style = NoveluneTypography.titleLarge, color = NoveluneColors.OnBackground)
                            Text("Clothbound, photo or designed — make it yours.", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextSecondary)
                        }
                        PillButton(
                            text = "Cancel",
                            onClick = { close() },
                            variant = PillVariant.Ghost,
                            height = 44.dp
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            BookCover(
                                book = previewBook,
                                modifier = Modifier
                                    .height(220.dp)
                                    .aspectRatio(2f / 3f)
                            )
                        }

                        SectionLabel("Cover type")
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            PillChip("Image", onClick = { kind = CoverKind.IMAGE }, selected = kind == CoverKind.IMAGE, modifier = Modifier.weight(1f))
                            PillChip("Color", onClick = { kind = CoverKind.COLOR }, selected = kind == CoverKind.COLOR, modifier = Modifier.weight(1f))
                            PillChip("Studio", onClick = { kind = CoverKind.STUDIO }, selected = kind == CoverKind.STUDIO, modifier = Modifier.weight(1f))
                        }

                        when (kind) {
                            CoverKind.IMAGE -> {
                                SectionLabel("Image")
                                PillButton(
                                    text = when {
                                        importing -> "Importing image…"
                                        imagePath != null -> "Change image"
                                        else -> "Import from gallery"
                                    },
                                    onClick = { launcher.launch("image/*") },
                                    variant = PillVariant.Secondary,
                                    enabled = !importing,
                                    height = 50.dp,
                                    modifier = Modifier.fillMaxWidth(),
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Image, contentDescription = null, tint = NoveluneColors.Primary, modifier = Modifier.size(20.dp))
                                    }
                                )
                                if (imagePath != null && !importing) {
                                    PillButton(
                                        text = "Remove image",
                                        onClick = { imagePath = null },
                                        variant = PillVariant.Outlined,
                                        colors = com.novelune.ui.components.PillColors.danger(),
                                        height = 44.dp
                                    )
                                }
                            }

                            CoverKind.COLOR -> {
                                SectionLabel("Cloth color")
                                ColorSwatchGrid(selected = color, onSelect = { color = it })
                                Text(
                                    text = "Covers add the genre emblem, frame and your title on top.",
                                    style = NoveluneTypography.bodySmall,
                                    color = NoveluneColors.TextSecondary
                                )
                            }

                            CoverKind.STUDIO -> {
                                SectionLabel("Image")
                                PillButton(
                                    text = when {
                                        importing -> "Importing image…"
                                        imagePath != null -> "Change image"
                                        else -> "Import image (optional)"
                                    },
                                    onClick = { launcher.launch("image/*") },
                                    variant = PillVariant.Secondary,
                                    enabled = !importing,
                                    height = 50.dp,
                                    modifier = Modifier.fillMaxWidth(),
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Image, contentDescription = null, tint = NoveluneColors.Primary, modifier = Modifier.size(20.dp))
                                    }
                                )
                                if (imagePath != null && !importing) {
                                    PillButton(
                                        text = "Remove image",
                                        onClick = { imagePath = null },
                                        variant = PillVariant.Outlined,
                                        height = 44.dp
                                    )
                                }
                                if (imagePath == null) {
                                    SectionLabel("Cloth background")
                                    ColorSwatchGrid(selected = color, onSelect = { color = it })
                                }

                                Spacer(Modifier.height(4.dp))
                                SectionLabel("Text")
                                OutlinedTextField(
                                    value = text,
                                    onValueChange = { if (it.length <= 60) text = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    placeholder = { Text("Book title (optional)", color = NoveluneColors.TextDim, style = NoveluneTypography.bodyMedium) },
                                    singleLine = true,
                                    shape = NoveluneShapes.medium,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = NoveluneColors.Primary,
                                        unfocusedBorderColor = NoveluneColors.Outline,
                                        focusedContainerColor = NoveluneColors.Surface,
                                        unfocusedContainerColor = NoveluneColors.Surface,
                                        focusedTextColor = NoveluneColors.OnSurface,
                                        unfocusedTextColor = NoveluneColors.OnSurface,
                                        cursorColor = NoveluneColors.Primary
                                    )
                                )

                                SectionLabel("Effect")
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    CoverEffect.entries.forEach { eff ->
                                        PillChip(
                                            label = eff.displayName,
                                            onClick = { effect = eff },
                                            selected = effect == eff
                                        )
                                    }
                                }

                                if (text.isNotBlank() && effect != CoverEffect.WAVE) {
                                    SectionLabel("Text color")
                                    TextColorGrid(selected = textColor, onSelect = { textColor = it })
                                }
                            }
                        }
                    }

                    PillButton(
                        text = "Save cover",
                        onClick = {
                            onSave(kind, imagePath, color, effect, text.trim().ifBlank { null }, textColor)
                        },
                        enabled = !importing,
                        height = 54.dp,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                    )
                }
            }
        }
    }
}

private fun isInsideCoversDir(context: Context, path: String?): Boolean {
    if (path.isNullOrBlank()) return false
    return try {
        val dir = File(context.filesDir, "covers").canonicalPath
        File(path).canonicalPath.startsWith(dir + File.separator)
    } catch (_: Exception) {
        false
    }
}

/**
 * Decodes a picked image with bounds sampling, scales the longest edge to at most 1200px,
 * and compresses real JPEG bytes (quality 85) into a `.jpg` file inside `filesDir/covers`.
 */
private fun copyImageIntoCovers(context: Context, uri: android.net.Uri): String? {
    val outName = "cover_${System.currentTimeMillis()}_${(1000..9999).random()}.jpg"
    val coversDir = File(context.filesDir, "covers").also { it.mkdirs() }
    val out = File(coversDir, outName)
    return try {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        val srcW = bounds.outWidth
        val srcH = bounds.outHeight
        if (srcW <= 0 || srcH <= 0) return null

        var sample = 1
        while (maxOf(srcW, srcH) / sample > 2400) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded: Bitmap? = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)
        }
        if (decoded == null) return null

        val longest = maxOf(decoded.width, decoded.height).toFloat()
        val factor = minOf(1f, 1200f / longest.coerceAtLeast(1f))
        val outBmp = if (factor < 1f) {
            Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * factor).toInt().coerceAtLeast(1),
                (decoded.height * factor).toInt().coerceAtLeast(1),
                true
            )
        } else decoded

        out.outputStream().use { outStream ->
            outBmp.compress(Bitmap.CompressFormat.JPEG, 85, outStream)
            outStream.flush()
        }
        if (outBmp !== decoded) outBmp.recycle()
        decoded.recycle()
        if (out.exists() && out.length() > 0L) out.absolutePath else null
    } catch (_: Exception) {
        if (out.exists()) out.delete()
        null
    }
}

@Composable
private fun ColorSwatchGrid(selected: String, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        for (i in bookClothSwatches.indices step 4) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                for (j in i until minOf(i + 4, bookClothSwatches.size)) {
                    val hex = bookClothSwatches[j]
                    val isSel = selected.equals(hex, ignoreCase = true)
                    val shape = RoundedCornerShape(14.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(shape)
                            .background(Color(parseColor(hex)))
                            .border(
                                width = if (isSel) 3.dp else 1.dp,
                                color = if (isSel) NoveluneColors.Primary else NoveluneColors.OutlineVariant,
                                shape = shape
                            )
                            .pressClickable(onClickLabel = "Select cloth $hex") { onSelect(hex) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSel) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = null,
                                tint = contrastOnHex(hex),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TextColorGrid(selected: String, onSelect: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        TEXT_COLOR_SWATCHES.forEach { hex ->
            val isSel = selected.equals(hex, ignoreCase = true)
            val shape = RoundedCornerShape(12.dp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .clip(shape)
                    .background(Color(parseColor(hex)))
                    .border(
                        width = if (isSel) 3.dp else 1.dp,
                        color = if (isSel) NoveluneColors.Primary else NoveluneColors.OutlineVariant,
                        shape = shape
                    )
                    .pressClickable(onClickLabel = "Text color $hex") { onSelect(hex) },
                contentAlignment = Alignment.Center
            ) {
                Text("Aa", style = NoveluneTypography.labelLarge, color = contrastOnHex(hex))
            }
        }
    }
}

private val TEXT_COLOR_SWATCHES = listOf("#FFFFFF", "#F2C46C", "#62D5CE", "#172A30")

private fun parseColor(hex: String): Int {
    return try {
        android.graphics.Color.parseColor(hex)
    } catch (_: Exception) {
        0xFFFFFF
    }
}

private fun contrastOnHex(hex: String): Color {
    return try {
        val c = android.graphics.Color.parseColor(hex)
        val r = (c shr 16 and 0xFF) / 255f
        val g = (c shr 8 and 0xFF) / 255f
        val b = (c and 0xFF) / 255f
        val lum = 0.2126f * r + 0.7152f * g + 0.0722f * b
        if (lum > 0.44f) Color(0xFF172A30) else Color(0xFFFFFFFF)
    } catch (_: Exception) {
        Color.White
    }
}
