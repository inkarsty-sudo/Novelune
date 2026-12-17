package com.novelune.ui.screen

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novelune.data.repository.NoveluneRepository
import com.novelune.data.repository.CoverSpec
import com.novelune.domain.model.Book
import com.novelune.domain.model.CoverEffect
import com.novelune.domain.model.CoverKind
import com.novelune.domain.model.Genre
import com.novelune.ui.components.AppCard
import com.novelune.ui.components.PillChip
import com.novelune.ui.components.SectionLabel
import com.novelune.ui.illustration.BookCover
import com.novelune.ui.illustration.SquircleShapeInstance
import com.novelune.ui.illustration.WaveLoader
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** New book creation — title, genre, live cover preview, then Create. */
@Composable
fun NewBookScreen(
    repository: NoveluneRepository,
    onCreated: (Long) -> Unit,
    onBack: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var genre by remember { mutableStateOf(Genre.Fantasy) }
    var creating by remember { mutableStateOf(false) }
    var showCoverDialog by remember { mutableStateOf(false) }
    val coroutineScope = remember { CoroutineScope(Dispatchers.IO) }

    // pending cover spec (defaults to color/midnight)
    var coverKind by remember { mutableStateOf(CoverKind.COLOR) }
    var coverImagePath by remember { mutableStateOf<String?>(null) }
    var coverColor by remember { mutableStateOf<String?>("#0B1A22") }
    var coverEffect by remember { mutableStateOf(CoverEffect.NONE) }
    var coverText by remember { mutableStateOf<String?>(null) }
    var coverTextColor by remember { mutableStateOf<String?>(null) }

    val penName by repository.prefs.penName.collectAsState(initial = "")

    val previewBook = remember(title, genre, coverKind, coverImagePath, coverColor, coverEffect, coverText, coverTextColor) {
        Book(
            id = 0,
            title = title.ifBlank { "Untitled story" },
            penName = penName,
            genre = genre,
            coverKind = coverKind,
            coverImagePath = coverImagePath,
            coverColor = coverColor,
            coverEffect = coverEffect,
            coverText = coverText,
            coverTextColor = coverTextColor,
            createdAt = 0,
            updatedAt = 0
        )
    }

    Box(modifier = Modifier.fillMaxSize().background(NoveluneColors.Background)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(48.dp).background(NoveluneColors.SurfaceContainer, RoundedCornerShape(100.dp))
                ) {
                    Icon(Icons.Rounded.KeyboardArrowLeft, contentDescription = "Back", tint = NoveluneColors.OnBackground)
                }
                Spacer(Modifier.width(8.dp))
                Text("New Book", style = NoveluneTypography.headlineMedium, color = NoveluneColors.OnBackground)
            }

            Spacer(Modifier.height(20.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(SquircleShapeInstance)
                    .border(1.dp, NoveluneColors.OutlineVariant, SquircleShapeInstance)
                    .clickable(onClickLabel = "Change cover") { showCoverDialog = true }
            ) {
                BookCover(
                    book = previewBook,
                    modifier = Modifier.fillMaxSize(),
                    compact = false
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .background(NoveluneColors.Primary, RoundedCornerShape(100.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("Change cover", style = NoveluneTypography.labelSmall, color = NoveluneColors.OnPrimary)
                }
            }

            Spacer(Modifier.height(18.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Untitled story", style = NoveluneTypography.titleMedium, color = NoveluneColors.TextDim) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NoveluneColors.Primary,
                    unfocusedBorderColor = NoveluneColors.Outline,
                    focusedContainerColor = NoveluneColors.Surface,
                    unfocusedContainerColor = NoveluneColors.Surface,
                    focusedTextColor = NoveluneColors.OnBackground,
                    unfocusedTextColor = NoveluneColors.OnBackground
                ),
                textStyle = TextStyle(fontSize = 18.sp)
            )

            Spacer(Modifier.height(18.dp))

            SectionLabel("Genre")
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Genre.entries.slice(0..2).forEach { g ->
                        GenreChip(g, genre == g, Modifier.weight(1f)) { genre = g }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Genre.entries.slice(3..5).forEach { g ->
                        GenreChip(g, genre == g, Modifier.weight(1f)) { genre = g }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            AppCard(
                modifier = Modifier.fillMaxWidth(),
                background = NoveluneColors.Primary,
                onClick = {
                    if (!creating && title.isNotBlank()) {
                        creating = true
                        coroutineScope.launch {
                            val id = repository.addBook(
                                title.trim(),
                                genre,
                                penName.ifBlank { "Writer" },
                                CoverSpec(
                                    kind = coverKind,
                                    imagePath = coverImagePath,
                                    color = coverColor,
                                    effect = coverEffect,
                                    text = coverText,
                                    textColor = coverTextColor
                                )
                            )
                            onCreated(id)
                        }
                    }
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (creating) {
                        WaveLoader(width = 44.dp, height = 20.dp, barCount = 4)
                    } else {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = NoveluneColors.OnPrimary, modifier = Modifier.padding(end = 8.dp))
                        Text(
                            "Create Book",
                            style = NoveluneTypography.labelLarge,
                            color = NoveluneColors.OnPrimary,
                            fontSize = 16.sp
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        if (showCoverDialog) {
            CoverStudioDialog(
                title = title,
                defaultGenre = genre,
                initialKind = coverKind,
                initialImagePath = coverImagePath,
                initialColor = coverColor,
                initialEffect = coverEffect,
                initialText = coverText,
                initialTextColor = coverTextColor,
                onSave = { kind, imagePath, color, effect, text, textColor ->
                    val oldImagePath = coverImagePath
                    coverKind = kind
                    coverImagePath = imagePath
                    coverColor = color
                    coverEffect = effect
                    coverText = text
                    coverTextColor = textColor
                    showCoverDialog = false
                    if (oldImagePath != null && oldImagePath != imagePath) {
                        java.io.File(oldImagePath).delete()
                    }
                },
                onClose = { showCoverDialog = false }
            )
        }
    }
}

@Composable
private fun GenreChip(
    genre: Genre,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    PillChip("${genre.displayName}", onClick = onClick, selected = selected, modifier = modifier)
}
