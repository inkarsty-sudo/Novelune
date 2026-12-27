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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ManageSearch
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.helpers.friendlyDate
import com.novelune.ui.components.AppCard
import com.novelune.ui.components.IconPill
import com.novelune.ui.components.PageBackground
import com.novelune.ui.components.PageHeader
import com.novelune.ui.components.PillColors
import com.novelune.ui.components.StaggeredReveal
import com.novelune.ui.components.pressClickable
import com.novelune.ui.components.FlatCheckbox
import com.novelune.ui.components.PillButton
import com.novelune.ui.components.PillChip
import com.novelune.ui.illustration.BookCover
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import com.novelune.ui.viewmodel.LibraryViewModel
import com.novelune.ui.viewmodel.AppViewModelFactory
import androidx.lifecycle.viewmodel.compose.viewModel

/** Library — 2-column cover grid, search, sort, long-press multi-select. */
@Composable
fun LibraryScreen(
    repository: NoveluneRepository,
    onOpenBook: (Long) -> Unit,
    onOpenSearch: () -> Unit = {}
) {
    val viewModel: LibraryViewModel = viewModel(
        factory = androidx.compose.runtime.remember(repository) { AppViewModelFactory(repository) }
    )
    val books by viewModel.books.collectAsState()
    val selection by viewModel.selection.collectAsState()
    val sort by viewModel.sort.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()

    var showSortMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val selectedCount = selection.size

    PageBackground(glowHeight = 420.dp) {
        Column(modifier = Modifier.fillMaxSize()) {
        PageHeader(
            eyebrow = "Your shelf",
            title = "Library",
            subtitle = if (books.isEmpty()) {
                "Your stories will live here"
            } else {
                "${books.size} ${if (books.size == 1) "book" else "books"} · sorted by ${sort.displayName.lowercase()}"
            },
            modifier = Modifier
                .statusBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 2.dp),
            trailing = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        IconPill(
                            contentDescription = "Sort books",
                            onClick = { showSortMenu = true },
                            size = 44.dp,
                            shape = CircleShape,
                            colors = PillColors(NoveluneColors.SurfaceContainerHigh, NoveluneColors.TextSecondary)
                        ) {
                            Icon(Icons.Rounded.Sort, contentDescription = null, tint = NoveluneColors.TextSecondary, modifier = Modifier.size(19.dp))
                        }
                        DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                            LibraryViewModel.Sort.entries.forEach { s ->
                                DropdownMenuItem(
                                    text = { Text(s.displayName, style = NoveluneTypography.bodyMedium, color = NoveluneColors.OnBackground) },
                                    trailingIcon = if (sort == s) {
                                        { Icon(Icons.Rounded.Check, contentDescription = null, tint = NoveluneColors.Primary, modifier = Modifier.size(18.dp)) }
                                    } else null,
                                    onClick = {
                                        viewModel.sort.value = s
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        )

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { viewModel.searchQuery.value = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 12.dp),
            placeholder = { Text("Search your books…", style = NoveluneTypography.bodyMedium, color = NoveluneColors.TextDim) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = NoveluneColors.TextSecondary) },
            trailingIcon = {
                Box(
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable(onClickLabel = "Search the whole library") { onOpenSearch() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.ManageSearch,
                        contentDescription = "Search the whole library",
                        tint = NoveluneColors.Primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(100.dp),
            colors = OutlinedTextFieldDefaults.colors(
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
                    onClick = { showDeleteConfirm = true },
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
                books.chunked(2).forEachIndexed { rowIndex, pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
                        pair.forEachIndexed { columnIndex, book ->
                            val selected = selection.contains(book.id)
                            StaggeredReveal(
                                index = (rowIndex * 2 + columnIndex).coerceAtMost(8),
                                modifier = Modifier.weight(1f)
                            ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pressClickable(onClickLabel = "Open book") {
                                        if (selectedCount > 0) viewModel.toggleSelection(book.id)
                                        else onOpenBook(book.id)
                                    }
                            ) {
                                AppCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    background = if (selected) NoveluneColors.SurfaceContainerHigh else NoveluneColors.SurfaceContainer
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        BookCover(
                                            book = book,
                                            modifier = Modifier.fillMaxWidth().height(170.dp)
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(book.title, style = NoveluneTypography.titleSmall, color = NoveluneColors.OnBackground, maxLines = 2)
                                        Spacer(Modifier.height(4.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                book.genreName.uppercase(),
                                                style = NoveluneTypography.labelSmall.copy(letterSpacing = 0.8.sp),
                                                color = NoveluneColors.Primary,
                                                maxLines = 1,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                friendlyDate(book.updatedAt),
                                                style = NoveluneTypography.bodySmall,
                                                color = NoveluneColors.TextDim
                                            )
                                        }
                                    }
                                }
                                if (selectedCount > 0) {
                                    Box(modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)) {
                                        FlatCheckbox(checked = selected, onClick = { viewModel.toggleSelection(book.id) }, size = 26.dp)
                                    }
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

    if (showDeleteConfirm) {
        com.novelune.ui.components.ConfirmDeleteDialog(
            title = "Delete $selectedCount ${if (selectedCount == 1) "book" else "books"}?",
            message = "This deletes the selected books and everything inside them. This cannot be undone.",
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
private fun EmptyLibrary(searchQuery: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 60.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(com.novelune.R.drawable.ic_preview),
            contentDescription = null,
            modifier = Modifier.height(240.dp)
        )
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
