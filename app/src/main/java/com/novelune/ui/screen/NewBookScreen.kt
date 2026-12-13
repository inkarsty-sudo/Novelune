package com.novelune.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.border
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.model.Genre
import com.novelune.ui.components.AppCard
import com.novelune.ui.components.PillChip
import com.novelune.ui.components.SectionLabel
import com.novelune.ui.illustration.BookCover
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.weight

/** New book creation — title + genre, live cover preview, then Create. */
@Composable
fun NewBookScreen(
    repository: NoveluneRepository,
    onCreated: (Long) -> Unit,
    onBack: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var genre by remember { mutableStateOf(Genre.Fantasy) }
    var creating by remember { mutableStateOf(false) }
    val coroutineScope = remember { CoroutineScope(Dispatchers.IO) }

    Column(
        modifier = Modifier.fillMaxSize().background(NoveluneColors.Background).padding(24.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp).background(NoveluneColors.SurfaceContainer, RoundedCornerShape(100.dp))) {
                Icon(Icons.Rounded.KeyboardArrowLeft, contentDescription = "Back", tint = NoveluneColors.OnBackground)
            }
            Spacer(Modifier.width(8.dp))
            Text("New Book", style = NoveluneTypography.headlineMedium, color = NoveluneColors.OnBackground)
        }

        Spacer(Modifier.height(22.dp))

        BookCover(
            motif = genre.motif,
            seed = title.ifBlank { "story" }.hashCode().let { if (it == 0) 1 else it },
            modifier = Modifier.fillMaxWidth().height(220.dp).border(2.dp, NoveluneColors.OutlineVariant, RoundedCornerShape(24.dp))
        )

        Spacer(Modifier.height(20.dp))

        val penName by repository.prefs.penName.collectAsState(initial = "")

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Untitled story", style = NoveluneTypography.titleMedium, color = NoveluneColors.TextDim) },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = TextFieldDefaults.colors(
                focusedBorderColor = NoveluneColors.Primary,
                unfocusedBorderColor = NoveluneColors.Outline,
                focusedContainerColor = NoveluneColors.Surface,
                unfocusedContainerColor = NoveluneColors.Surface,
                focusedTextColor = NoveluneColors.OnBackground,
                unfocusedTextColor = NoveluneColors.OnBackground
            ),
            textStyle = TextStyle(fontFamily = NoveluneTypography.titleMedium.fontFamily, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, fontSize = 19.sp)
        )

        Spacer(Modifier.height(18.dp))

        SectionLabel("Genre")
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillChip("Fantasy", onClick = { genre = Genre.Fantasy }, selected = genre == Genre.Fantasy)
                PillChip("Mystery", onClick = { genre = Genre.Mystery }, selected = genre == Genre.Mystery)
                PillChip("Drama", onClick = { genre = Genre.Drama }, selected = genre == Genre.Drama)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillChip("Sci-Fi", onClick = { genre = Genre.SciFi }, selected = genre == Genre.SciFi)
                PillChip("Romance", onClick = { genre = Genre.Romance }, selected = genre == Genre.Romance)
                PillChip("Thriller", onClick = { genre = Genre.Thriller }, selected = genre == Genre.Thriller)
            }
        }

        Spacer(Modifier.weight(1f))

        AppCard(
            modifier = Modifier.fillMaxWidth(),
            background = NoveluneColors.Primary,
            onClick = {
                if (creating || title.isBlank()) return@AppCard
                creating = true
                coroutineScope.launch {
                    val id = repository.addBook(title.trim(), genre, penName.ifBlank { "Writer" })
                    onCreated(id)
                }
            }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = NoveluneColors.OnPrimary, modifier = Modifier.padding(end = 8.dp))
                Text(
                    if (creating) "Creating…" else "Create Book",
                    style = NoveluneTypography.labelLarge,
                    color = NoveluneColors.OnPrimary,
                    fontSize = 16.sp
                )
            }
        }
        Spacer(Modifier.height(28.dp))
    }
}
