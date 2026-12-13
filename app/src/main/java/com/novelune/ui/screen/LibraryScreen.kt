package com.novelune.ui.screen

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.helpers.friendlyDate
import com.novelune.ui.components.AppCard
import com.novelune.ui.components.FlatCheckbox
import com.novelune.ui.components.PillButton
import com.novelune.ui.components.PillChip
import com.novelune.ui.illustration.BookCover
import com.novelune.ui.illustration.OpenBookScene
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import com.novelune.ui.viewmodel.LibraryViewModel
import com.novelune.ui.viewmodel.AppViewModelFactory
import androidx.lifecycle.viewmodel.compose.viewModel

/** Library — 2-column cover grid, search, sort, long-press multi-select. */
@Composable
fun LibraryScreen(
    repository: NoveluneRepository,
    onOpenBook: (Long) -> Unit
) {
    val viewModel: LibraryViewModel = viewModel(
        factory = androidx.compose.runtime.remember(repository) { AppViewModelFactory(repository) }
    )
    val books by viewModel.books.collectAsState()
    val selection by viewModel.selection.collectAsState()
    val sort by viewModel.sort.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()

    var showSortMenu by remember { mutableStateOf(false) }

    val selectedCount = selection.size

    Column(
        modifier = Modifier.fillMaxSize().background(NoveluneColors.Background)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Library", style = NoveluneTypography.headlineLarge, color = NoveluneColors.OnBackground, modifier = Modifier.weight(1f))
            Box {
                PillButton(
                    text = "Sort: ${sort.displayName}",
                    onClick = { showSortMenu = true },
                    variant = com.novelune.ui.components.PillVariant.Secondary,
                    height = 44.dp
                )
                DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                    LibraryViewModel.Sort.entries.forEach { s ->
                        DropdownMenuItem(
                            text = { Text(s.displayName, style = NoveluneTypography.bodyMedium, color = NoveluneColors.OnBackground) },
                            onClick = {
                                viewModel.sort.value = s
                                showSortMenu = false
                            }
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { viewModel.searchQuery.value = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            placeholder = { Text("Search your books…", style = NoveluneTypography.bodyMedium, color = NoveluneColors.TextDim) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = NoveluneColors.TextSecondary) },
            singleLine = true,
            shape = RoundedCornerShape(100.dp),
            colors = TextFieldDefaults.colors(
                focusedBorderColor = NoveluneColors.Primary,
                unfocusedBorderColor = NoveluneColors.Outline,
                focusedContainerColor = NoveluneColors.Surface,
                unfocusedContainerColor = NoveluneColors.Surface,
                focusedTextColor = NoveluneColors.OnBackground,
                unfocusedTextColor = NoveluneColors.OnBackground
            )
        )

        if (selectedCount > 0) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PillChip("$selectedCount selected", onClick = null, selected = true)
                Spacer(Modifier.weight(1f))
                PillButton(
                    text = "Delete",
                    onClick = { viewModel.deleteSelected() },
                    variant = com.novelune.ui.components.PillVariant.Danger,
                    height = 44.dp
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
        ) {
            if (books.isEmpty()) {
                EmptyLibrary(searchQuery)
            } else {
                books.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
                        pair.forEach { book ->
                            val selected = selection.contains(book.id)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(
                                        onClickLabel = "Open book",
                                        onClick = {
                                            if (selectedCount > 0) viewModel.toggleSelection(book.id)
                                            else onOpenBook(book.id)
                                        }
                                    )
                            ) {
                                AppCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    background = if (selected) NoveluneColors.SurfaceContainerHigh else NoveluneColors.SurfaceContainer
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        BookCover(
                                            motif = book.coverMotif,
                                            seed = book.coverSeed,
                                            modifier = Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(16.dp))
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(book.title, style = NoveluneTypography.titleSmall, color = NoveluneColors.OnBackground, maxLines = 2)
                                        Text(friendlyDate(book.updatedAt), style = NoveluneTypography.bodySmall, color = NoveluneColors.TextDim)
                                    }
                                }
                                if (selectedCount > 0) {
                                    Box(modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)) {
                                        FlatCheckbox(checked = selected, onClick = { viewModel.toggleSelection(book.id) }, size = 26.dp)
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun EmptyLibrary(searchQuery: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 40.dp, bottom = 60.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.size(96.dp).background(NoveluneColors.Surface, RoundedCornerShape(100.dp)), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = NoveluneColors.Primary, modifier = Modifier.size(36.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text(if (searchQuery.isBlank()) "Your library is empty" else "No matches", style = NoveluneTypography.titleMedium, color = NoveluneColors.OnBackground)
        Text(
            if (searchQuery.isBlank()) "Create your first book to start writing." else "Try a different search.",
            style = NoveluneTypography.bodyMedium,
            color = NoveluneColors.TextSecondary,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}
