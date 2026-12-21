package com.novelune.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.helpers.friendlyDate
import com.novelune.ui.illustration.genreShapeColor
import com.novelune.ui.illustration.genreShapeKind
import com.novelune.ui.illustration.inkShape
import com.novelune.ui.components.AppCard
import com.novelune.ui.components.ConfirmDeleteDialog
import com.novelune.ui.components.FlatCheckbox
import com.novelune.ui.components.PillButton
import com.novelune.ui.components.PillChip
import com.novelune.ui.components.PillVariant
import com.novelune.ui.components.pressClickable
import com.novelune.ui.illustration.BookCover
import com.novelune.ui.illustration.EmptyShelfIllustration
import com.novelune.ui.theme.MotionTokens
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import com.novelune.ui.viewmodel.AppViewModelFactory
import com.novelune.ui.viewmodel.LibraryViewModel
import androidx.lifecycle.viewmodel.compose.viewModel

/** Library — 2-column 2:3 cover grid, search, sort, long-press or Select multi-select, real Undo. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LibraryScreen(
    repository: NoveluneRepository,
    onOpenBook: (Long) -> Unit,
    onCreateBook: () -> Unit = {}
) {
    val viewModel: LibraryViewModel = viewModel(
        factory = remember(repository) { AppViewModelFactory(repository) }
    )
    val books by viewModel.books.collectAsState()
    val selection by viewModel.selection.collectAsState()
    val sort by viewModel.sort.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val hasUndo by viewModel.hasUndo.collectAsState()
    val deletedCount by viewModel.lastDeletedCount.collectAsState()
    val gridState = rememberLazyGridState()

    var showSortMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val selectedCount = selection.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NoveluneColors.Background)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Library",
                style = NoveluneTypography.headlineLarge.copy(fontFamily = com.novelune.ui.theme.FontFamilyLiterata),
                color = NoveluneColors.OnBackground,
                modifier = Modifier.weight(1f)
            )
            if (selectedCount > 0) {
                PillButton(
                    text = "Cancel",
                    onClick = { viewModel.clearSelection() },
                    variant = PillVariant.Ghost,
                    height = 44.dp
                )
            }
            Box {
                PillButton(
                    text = sort.displayName,
                    onClick = { showSortMenu = true },
                    variant = PillVariant.Secondary,
                    height = 44.dp
                )
                DropdownMenu(
                    expanded = showSortMenu,
                    onDismissRequest = { showSortMenu = false }
                ) {
                    LibraryViewModel.Sort.entries.forEach { s ->
                        DropdownMenuItem(
                            text = { Text(s.displayName, style = NoveluneTypography.bodyMedium, color = NoveluneColors.OnSurface) },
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
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            placeholder = { Text("Search title, genre or pen name…", style = NoveluneTypography.bodyMedium, color = NoveluneColors.TextDim) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = NoveluneColors.TextSecondary) },
            trailingIcon = {
                Box(
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(NoveluneColors.SurfaceContainerHigh)
                        .pressClickable(
                            onClickLabel = "Clear search",
                            enabled = searchQuery.isNotEmpty(),
                            onClick = { viewModel.searchQuery.value = "" }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (searchQuery.isNotEmpty()) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = if (searchQuery.isNotEmpty()) "Clear search" else "Search",
                        tint = if (searchQuery.isNotEmpty()) NoveluneColors.OnSurface else NoveluneColors.TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(percent = 50),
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

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectedCount > 0) {
                PillChip("$selectedCount selected", onClick = null, selected = true)
                Spacer(Modifier.weight(1f))
                PillButton(
                    text = "Delete",
                    onClick = { showDeleteConfirm = true },
                    variant = PillVariant.Danger,
                    height = 44.dp
                )
            } else {
                Text(
                    text = "${books.size} ${if (books.size == 1) "book" else "books"} · Long-press a cover to select",
                    style = NoveluneTypography.labelMedium,
                    color = NoveluneColors.TextDim,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            if (books.isEmpty()) {
                EmptyLibrary(searchQuery, onCreateBook)
            } else {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 40.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(books, key = { it.id }) { book ->
                        val selected = book.id in selection
                        Column(
                            modifier = Modifier
                                .animateItem(
                                    fadeInSpec = MotionTokens.enter(180),
                                    placementSpec = MotionTokens.spatialIntOffset(damping = 0.92f),
                                    fadeOutSpec = MotionTokens.exit(160)
                                )
                                .combinedClickable(
                                    onClickLabel = if (selectedCount > 0) "Toggle selection" else "Open book",
                                    onLongClickLabel = "Select book",
                                    onClick = {
                                        if (selectedCount > 0) viewModel.toggleSelection(book.id)
                                        else onOpenBook(book.id)
                                    },
                                    onLongClick = { viewModel.toggleSelection(book.id) }
                                )
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                AppCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    background = NoveluneColors.SurfaceContainer,
                                    borderColor = if (selected) NoveluneColors.Primary else null
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        BookCover(
                                            book = book,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(2f / 3f)
                                        )
                                        Spacer(Modifier.height(10.dp))
                                        Text(
                                            text = book.title,
                                            style = NoveluneTypography.titleSmall,
                                            color = NoveluneColors.OnSurface,
                                            maxLines = 2
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(top = 3.dp)
                                        ) {
                                            val gKey = book.genres.firstOrNull().orEmpty()
                                            Box(
                                                modifier = Modifier
                                                    .size(13.dp)
                                                    .clip(inkShape(genreShapeKind(gKey)))
                                                    .background(genreShapeColor(gKey))
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = book.genreName,
                                                style = NoveluneTypography.labelSmall,
                                                color = NoveluneColors.Primary
                                            )
                                        }
                                        Text(
                                            text = friendlyDate(book.updatedAt),
                                            style = NoveluneTypography.labelSmall,
                                            color = NoveluneColors.TextDim,
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                    }
                                }
                                if (selectedCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(NoveluneColors.Surface.copy(alpha = 0.94f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        FlatCheckbox(
                                            checked = selected,
                                            onClick = { viewModel.toggleSelection(book.id) },
                                            size = 22.dp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (hasUndo) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = NoveluneColors.SurfaceContainerHighest,
                    tonalElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Deleted $deletedCount ${if (deletedCount == 1) "book" else "books"}",
                            style = NoveluneTypography.bodyMedium,
                            color = NoveluneColors.OnSurface,
                            modifier = Modifier.weight(1f)
                        )
                        PillButton(
                            text = "Undo",
                            onClick = { viewModel.undo() },
                            variant = PillVariant.Ghost,
                            height = 40.dp
                        )
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        ConfirmDeleteDialog(
            title = "Delete $selectedCount ${if (selectedCount == 1) "book" else "books"}?",
            message = "This deletes the selected books, their chapters and their Story Bible entries. You can undo for a few seconds right after deleting.",
            confirmLabel = "Delete",
            onConfirm = {
                showDeleteConfirm = false
                viewModel.deleteSelected()
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

@Composable
private fun EmptyLibrary(searchQuery: String, onCreateBook: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        EmptyShelfIllustration(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp)
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = if (searchQuery.isBlank()) "Your shelf is waiting" else "No matching books",
            style = NoveluneTypography.titleLarge,
            color = NoveluneColors.OnBackground
        )
        Text(
            text = if (searchQuery.isBlank()) "Give your next idea a spine and a cover — start your first book here."
                   else "Try a different title, genre or pen name.",
            style = NoveluneTypography.bodyMedium,
            color = NoveluneColors.TextSecondary,
            modifier = Modifier.padding(top = 6.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        if (searchQuery.isBlank()) {
            Spacer(Modifier.height(20.dp))
            PillButton(
                text = "Create your first book",
                onClick = onCreateBook,
                height = 50.dp
            )
        }
    }
}
