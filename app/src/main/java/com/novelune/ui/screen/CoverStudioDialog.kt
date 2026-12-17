package com.novelune.ui.screen

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.novelune.domain.model.Book
import com.novelune.domain.model.CoverEffect
import com.novelune.domain.model.CoverKind
import com.novelune.domain.model.Genre
import com.novelune.ui.components.PillButton
import com.novelune.ui.components.PillVariant
import com.novelune.ui.components.PillChip
import com.novelune.ui.components.SectionLabel
import com.novelune.ui.illustration.BookCover
import com.novelune.ui.illustration.SquircleShapeInstance
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import java.io.File

/**
 * Cover Studio — choose a cover kind (Image / Color / Studio), import an
 * image, pick a color, and add text and effects over it.
 *
 * New in this build: deliberately separate from the procedural cover art.
 */
@Composable
fun CoverStudioDialog(
    title: String,
    defaultGenre: Genre,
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
    onClose: () -> Unit
) {
    val context = LocalContext.current

    var kind by remember { mutableStateOf(initialKind) }
    var imagePath by remember { mutableStateOf(initialImagePath) }
    var color by remember { mutableStateOf(initialColor ?: COLOR_SWATCHES.first()) }
    var effect by remember { mutableStateOf(initialEffect) }
    var text by remember { mutableStateOf(initialText ?: "") }
    var textColor by remember { mutableStateOf(initialTextColor ?: TEXT_COLOR_SWATCHES.first()) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        copyImageIntoCovers(context, uri)?.let { copied ->
            // delete any previously copied (but never saved) file
            if (imagePath != null && imagePath != initialImagePath) File(imagePath!!).delete()
            imagePath = copied
        }
    }

    fun importImage() {
        launcher.launch("image/*")
    }

    fun close() {
        // delete the image we copied if it wasn't part of the original cover
        if (imagePath != null && imagePath != initialImagePath) {
            File(imagePath!!).delete()
        }
        onClose()
    }

    val genre = defaultGenre

    val previewBook = remember(kind, imagePath, color, effect, text, textColor) {
        Book(
            id = 0,
            title = title.ifBlank { "Untitled" },
            penName = "",
            genres = listOf(genre),
            coverKind = kind,
            coverImagePath = imagePath,
            coverColor = color,
            coverEffect = effect,
            coverText = text.ifBlank { null },
            coverTextColor = textColor,
            createdAt = 0,
            updatedAt = 0
        )
    }

    Dialog(
        onDismissRequest = { close() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(modifier = Modifier.fillMaxSize().background(NoveluneColors.Background)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp)
                    .padding(top = 56.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // header
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Cover Studio", style = NoveluneTypography.headlineMedium, color = NoveluneColors.OnBackground)
                        Text("Style it with your own image or flat color.", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextSecondary)
                    }
                    PillButton(
                        text = "Cancel",
                        onClick = { close() },
                        variant = PillVariant.Ghost,
                        height = 44.dp
                    )
                }

                // preview — vertically scrollable so small screens stay usable
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // live preview
                    BookCover(
                        book = previewBook,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(248.dp)
                            .clip(SquircleShapeInstance)
                            .border(1.dp, NoveluneColors.OutlineVariant, SquircleShapeInstance)
                    )

                    // kind chips
                    SectionLabel("Cover type")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CoverKindOption("Image", kind == CoverKind.IMAGE, Modifier.weight(1f)) { kind = CoverKind.IMAGE }
                        CoverKindOption("Color", kind == CoverKind.COLOR, Modifier.weight(1f)) { kind = CoverKind.COLOR }
                        CoverKindOption("Studio", kind == CoverKind.STUDIO, Modifier.weight(1f)) { kind = CoverKind.STUDIO }
                    }

                    when (kind) {
                        CoverKind.IMAGE -> {
                            SectionLabel("Image")
                            ButtonLikeBar(
                                onClick = { importImage() },
                                label = if (imagePath != null) "Change image" else "Import image from gallery",
                                icon = { androidx.compose.material3.Icon(Icons.Rounded.Image, contentDescription = null, tint = NoveluneColors.Primary, modifier = Modifier.size(20.dp)) }
                            )
                            if (imagePath != null) {
                                PillButton(
                                    text = "Remove image",
                                    onClick = {
                                        File(imagePath!!).delete()
                                        imagePath = null
                                    },
                                    variant = PillVariant.Danger,
                                    height = 44.dp
                                )
                            }
                        }
                        CoverKind.COLOR -> {
                            SectionLabel("Color")
                            ColorSwatchGrid(
                                selected = color,
                                onSelect = { color = it }
                            )
                        }
                        CoverKind.STUDIO -> {
                            SectionLabel("Image")
                            ButtonLikeBar(
                                onClick = { importImage() },
                                label = if (imagePath != null) "Change image" else "Import image from gallery",
                                icon = { androidx.compose.material3.Icon(Icons.Rounded.Image, contentDescription = null, tint = NoveluneColors.Primary, modifier = Modifier.size(20.dp)) }
                            )
                            SectionLabel("Text")
                            OutlinedTextField(
                                value = text,
                                onValueChange = { text = it },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = { Text("Book title (optional)", color = NoveluneColors.TextDim, style = NoveluneTypography.bodyMedium) },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NoveluneColors.Primary,
                                    unfocusedBorderColor = NoveluneColors.Outline,
                                    focusedContainerColor = NoveluneColors.Surface,
                                    unfocusedContainerColor = NoveluneColors.Surface,
                                    focusedTextColor = NoveluneColors.OnBackground,
                                    unfocusedTextColor = NoveluneColors.OnBackground
                                ),
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 15.sp)
                            )
                            SectionLabel("Effect")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                CoverEffect.entries.forEach { eff ->
                                    PillChip("${eff.displayName}", onClick = { effect = eff }, selected = effect == eff)
                                }
                            }
                            SectionLabel("Text color")
                            TextColorGrid(
                                selected = textColor,
                                onSelect = { textColor = it }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                PillButton(
                    text = "Save cover",
                    onClick = {
                        onSave(kind, imagePath, color, effect, text.ifBlank { null }, textColor)
                        // the caller decides how to close
                    },
                    height = 54.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

// ---------- pieces ----------

private fun copyImageIntoCovers(context: Context, uri: android.net.Uri): String? {
    return try {
        val coversDir = File(context.filesDir, "covers").also { it.mkdirs() }
        val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
        val ext = when {
            mime.contains("png") -> "png"
            mime.contains("webp") -> "webp"
            mime.contains("gif") -> "gif"
            else -> "jpg"
        }
        val out = File(coversDir, "cover_${System.currentTimeMillis()}_${(0..999).random()}.$ext")
        context.contentResolver.openInputStream(uri)?.use { input ->
            out.outputStream().use { output -> input.copyTo(output) }
        }
        if (out.exists() && out.length() > 0) out.absolutePath else null
    } catch (e: Exception) {
        null
    }
}

@Composable
private fun CoverKindOption(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(100.dp))
            .background(if (selected) NoveluneColors.Primary else NoveluneColors.Surface)
            .then(
                if (!selected)
                    Modifier.border(1.dp, NoveluneColors.OutlineVariant, RoundedCornerShape(100.dp))
                else Modifier
            )
            .clickable(onClickLabel = label) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = NoveluneTypography.labelMedium, color = if (selected) NoveluneColors.OnPrimary else NoveluneColors.OnBackground)
    }
}

@Composable
private fun ButtonLikeBar(onClick: () -> Unit, label: String, icon: @Composable (() -> Unit)?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(100.dp))
            .background(NoveluneColors.SurfaceContainerHigh)
            .border(1.5.dp, NoveluneColors.Outline, RoundedCornerShape(100.dp))
            .clickable(onClickLabel = label) { onClick() }
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        icon?.invoke()
        Text(label, style = NoveluneTypography.labelLarge, color = NoveluneColors.OnBackground)
    }
}

@Composable
private fun ColorSwatchGrid(selected: String, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        for (i in COLOR_SWATCHES.indices step 4) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                for (j in i until minOf(i + 4, COLOR_SWATCHES.size)) {
                    val hex = COLOR_SWATCHES[j]
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .clip(SquircleShapeInstance)
                            .background(Color(parseColor(hex)))
                            .border(
                                if (selected == hex) 3.dp else 1.5.dp,
                                if (selected == hex) NoveluneColors.OnBackground else NoveluneColors.OutlineVariant,
                                SquircleShapeInstance
                            )
                            .clickable(onClickLabel = "Select $hex") { onSelect(hex) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected == hex) {
                            Text("✓", style = NoveluneTypography.labelLarge, color = contrastOnHex(hex))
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
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(SquircleShapeInstance)
                    .background(Color(parseColor(hex)))
                    .border(
                        if (selected == hex) 3.dp else 1.5.dp,
                        if (selected == hex) NoveluneColors.Primary else NoveluneColors.OutlineVariant,
                        SquircleShapeInstance
                    )
                    .clickable(onClickLabel = "Text color $hex") { onSelect(hex) },
                contentAlignment = Alignment.Center
            ) {
                Text("Aa", style = NoveluneTypography.labelLarge, color = contrastOnHex(hex))
            }
        }
    }
}

private val COLOR_SWATCHES = listOf(
    "#0B1A22", "#14303A", "#1C5B66", "#58DAD9",
    "#E8907A", "#F0C877", "#7EE8F2", "#1B3A54"
)

private val TEXT_COLOR_SWATCHES = listOf("#FFFFFF", "#F5E3C8", "#58DAD9", "#0B1A22")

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
        if (lum > 0.5f) Color(0xFF062B30) else Color(0xFFFFFFFF)
    } catch (_: Exception) {
        Color.White
    }
}
