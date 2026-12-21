package com.novelune.ui.screen

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.helpers.friendlyDate
import com.novelune.domain.helpers.greetingFor
import com.novelune.domain.model.countWords
import com.novelune.ui.components.AppCard
import com.novelune.ui.components.ConfirmDeleteDialog
import com.novelune.ui.components.ConfettiBurst
import com.novelune.ui.components.PillButton
import com.novelune.ui.components.PillChip
import com.novelune.ui.components.PressMorphBadge
import com.novelune.ui.components.ShapeBadge
import com.novelune.ui.illustration.ExpressiveKind
import com.novelune.ui.components.PillVariant
import com.novelune.ui.components.pressClickable
import com.novelune.ui.illustration.BookCover
import com.novelune.ui.illustration.EmptyShelfIllustration
import com.novelune.ui.illustration.HomeHeroScene
import com.novelune.ui.illustration.WavyProgressIndicator
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneShapes
import com.novelune.ui.theme.NoveluneTypography
import com.novelune.ui.viewmodel.AppViewModelFactory
import com.novelune.ui.viewmodel.HomeViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

/** Home — greeting, Writer's Window scene floating on the desk, resume, goal, shelf, recent chapters. */
@Composable
fun HomeScreen(
    repository: NoveluneRepository,
    onOpenBook: (Long) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSettings: () -> Unit,
    onCreateBook: () -> Unit
) {
    val viewModel: HomeViewModel = viewModel(
        factory = remember(repository) { AppViewModelFactory(repository) }
    )
    val books by viewModel.books.collectAsState()
    val recentChapters by viewModel.recentChapters.collectAsState()
    val penName by viewModel.penName.collectAsState()
    val todayWords by viewModel.todayWords.collectAsState()
    val dailyGoal by viewModel.dailyGoal.collectAsState()
    val goalProgress by viewModel.goalProgress.collectAsState()
    val lastOpenedBookId by viewModel.lastOpenedBookId.collectAsState()
    val perBookWords by viewModel.perBookWords.collectAsState()
    val bookTargets by repository.prefs.bookTargets.collectAsState(initial = emptyMap())
    val resumeBook = lastOpenedBookId?.let { id -> books.firstOrNull { it.id == id } } ?: books.firstOrNull()

    var confettiActive by remember { mutableStateOf(false) }
    var celebratedToday by remember { mutableStateOf(false) }
    LaunchedEffect(goalProgress) {
        if (goalProgress >= 1f && todayWords > 0 && !celebratedToday) {
            celebratedToday = true
            confettiActive = true
            delay(1100)
            confettiActive = false
        }
    }

    val greeting = greetingFor(Calendar.getInstance())
    val displayName = penName.trim().ifBlank { "writer" }
    var menuBookId by remember { mutableStateOf<Long?>(null) }
    var pendingDeleteBookId by remember { mutableStateOf<Long?>(null) }
    var pendingExportBookId by remember { mutableStateOf<Long?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val exportBookLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        val exportId = pendingExportBookId
        pendingExportBookId = null
        if (uri == null || exportId == null) return@rememberLauncherForActivityResult
        scope.launch {
            val list = withContext(Dispatchers.IO) {
                repository.chapters(exportId).first().sortedBy { it.sortOrder }
            }
            val bookTitle = books.firstOrNull { it.id == exportId }?.title ?: "book"
            val md = if (list.isEmpty()) {
                "# $bookTitle\n"
            } else {
                "# $bookTitle\n\n" + list.joinToString("\n\n") { ch -> "## ${ch.title}\n\n${ch.content}" }
            }
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(md.toByteArray(Charsets.UTF_8))
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NoveluneColors.Background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
        ) {
            // Top bar — wordmark + profile circle (opens Settings)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(top = 12.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Novelune",
                    style = NoveluneTypography.titleLarge.copy(
                        fontFamily = com.novelune.ui.theme.FontFamilyFredoka,
                        color = NoveluneColors.Primary
                    )
                )
                PressMorphBadge(
                    restKind = ExpressiveKind.Cookie7,
                    pressedKind = ExpressiveKind.Clover4,
                    size = 44.dp,
                    container = NoveluneColors.PrimaryContainer,
                    onClickLabel = "Open settings",
                    onClick = onOpenSettings
                ) {
                    Text(
                        text = displayName.take(1).uppercase(),
                        style = NoveluneTypography.titleMedium.copy(color = NoveluneColors.OnPrimaryContainer)
                    )
                }
            }

            // Greeting + Writer's Window hero (floats directly on background, no card box)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                Text(
                    text = "$greeting,",
                    style = NoveluneTypography.headlineMedium.copy(lineHeight = 34.sp),
                    color = NoveluneColors.OnBackground
                )
                Text(
                    text = displayName,
                    style = NoveluneTypography.headlineMedium.copy(lineHeight = 38.sp, color = NoveluneColors.Primary),
                    color = NoveluneColors.Primary
                )
            }

            HomeHeroScene(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .height(188.dp)
            )

            // Resume card (only when books exist)
            if (resumeBook != null) {
                val rBook = resumeBook
                AppCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(top = 6.dp),
                    background = NoveluneColors.PrimaryContainer,
                    shape = NoveluneShapes.extraLarge,
                    onClick = { onOpenBook(rBook.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        BookCover(
                            book = rBook,
                            modifier = Modifier
                                .width(44.dp)
                                .aspectRatio(2f / 3f),
                            compact = true
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Continue writing",
                                style = NoveluneTypography.labelMedium,
                                color = NoveluneColors.OnPrimaryContainer
                            )
                            Text(
                                rBook.title,
                                style = NoveluneTypography.titleLarge,
                                color = NoveluneColors.OnPrimaryContainer,
                                maxLines = 1
                            )
                            val words = perBookWords[rBook.id] ?: 0
                            Text(
                                "${compactNumber(words)} words so far",
                                style = NoveluneTypography.bodySmall,
                                color = NoveluneColors.OnPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(NoveluneColors.Primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.KeyboardArrowRight, contentDescription = "Resume", tint = NoveluneColors.OnPrimary)
                        }
                    }
                }
            }

            // Create a New Book CTA
            AppCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(top = 12.dp),
                background = NoveluneColors.SurfaceContainer,
                shape = NoveluneShapes.extraLarge,
                onClick = onCreateBook
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    PressMorphBadge(
                        restKind = ExpressiveKind.Clover4,
                        pressedKind = ExpressiveKind.SoftBurst,
                        size = 46.dp,
                        container = NoveluneColors.Primary,
                        onClickLabel = "Create a new book",
                        onClick = onCreateBook
                    ) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = null,
                            tint = NoveluneColors.OnPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Create a New Book", style = NoveluneTypography.titleMedium, color = NoveluneColors.OnSurface)
                        Text("Cover, genre and an empty first page.", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextSecondary)
                    }
                }
            }

            // Daily goal card with wavy progress
            AppCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(top = 16.dp),
                background = NoveluneColors.SurfaceContainer
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Today's goal", style = NoveluneTypography.titleSmall, color = NoveluneColors.OnSurface)
                        Text(
                            "$todayWords / $dailyGoal",
                            style = NoveluneTypography.labelLarge,
                            color = NoveluneColors.TextSecondary
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    WavyProgressIndicator(
                        progress = goalProgress,
                        modifier = Modifier.fillMaxWidth(),
                        height = 18.dp
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${(goalProgress * 100).toInt()}% of your daily goal",
                            style = NoveluneTypography.bodySmall,
                            color = NoveluneColors.TextDim
                        )
                        if (goalProgress >= 1f) {
                            PillChip("Goal reached", onClick = null, selected = true)
                        }
                    }
                }
            }

            // Your books shelf
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(top = 22.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Your Books", style = NoveluneTypography.titleMedium, color = NoveluneColors.OnBackground)
                if (books.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .pressClickable(onClickLabel = "See all books") { onOpenLibrary() }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("See all", style = NoveluneTypography.labelLarge, color = NoveluneColors.Primary)
                        Icon(Icons.Rounded.KeyboardArrowRight, contentDescription = null, tint = NoveluneColors.Primary, modifier = Modifier.size(16.dp))
                    }
                }
            }

            if (books.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    EmptyShelfIllustration(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(152.dp)
                    )
                    Text(
                        "Two on the shelf, and plenty of room for yours.",
                        style = NoveluneTypography.bodyMedium,
                        color = NoveluneColors.TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    PillButton(
                        text = "Start your first book",
                        onClick = onCreateBook,
                        variant = PillVariant.Outlined,
                        height = 46.dp
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp)
                ) {
                    books.forEach { book ->
                        Box(
                            modifier = Modifier
                                .padding(end = 14.dp)
                                .width(154.dp)
                        ) {
                            AppCard(
                                modifier = Modifier.width(154.dp),
                                background = NoveluneColors.SurfaceContainer,
                                onClick = { onOpenBook(book.id) }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    BookCover(
                                        book = book,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(2f / 3f)
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Text(book.title, style = NoveluneTypography.titleSmall, color = NoveluneColors.OnSurface, maxLines = 2)
                                    Text(friendlyDate(book.updatedAt), style = NoveluneTypography.bodySmall, color = NoveluneColors.TextSecondary)
                                    val target = bookTargets[book.id] ?: 0
                                    if (target > 0) {
                                        val words = perBookWords[book.id] ?: 0
                                        Spacer(Modifier.height(8.dp))
                                        WavyProgressIndicator(
                                            progress = (words.toFloat() / target).coerceIn(0f, 1f),
                                            modifier = Modifier.fillMaxWidth(),
                                            height = 12.dp,
                                            flowing = false
                                        )
                                        Text(
                                            "${compactNumber(words)} / ${compactNumber(target)}",
                                            style = NoveluneTypography.labelSmall,
                                            color = NoveluneColors.TextDim,
                                            modifier = Modifier.padding(top = 4.dp)
                                        )
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(NoveluneColors.Surface.copy(alpha = 0.92f))
                                    .pressClickable(onClickLabel = "Book options") { menuBookId = book.id },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.MoreVert,
                                    contentDescription = "Book options",
                                    tint = NoveluneColors.OnSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = menuBookId == book.id,
                                onDismissRequest = { menuBookId = null }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Open", style = NoveluneTypography.bodyMedium, color = NoveluneColors.OnSurface) },
                                    onClick = {
                                        menuBookId = null
                                        onOpenBook(book.id)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Export Markdown", style = NoveluneTypography.bodyMedium, color = NoveluneColors.OnSurface) },
                                    onClick = {
                                        menuBookId = null
                                        pendingExportBookId = book.id
                                        val safeName = book.title
                                            .replace(Regex("[^A-Za-z0-9 _-]"), "")
                                            .trim()
                                            .ifBlank { "book" }
                                        exportBookLauncher.launch("$safeName.md")
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete", style = NoveluneTypography.bodyMedium, color = NoveluneColors.DangerContent) },
                                    onClick = {
                                        menuBookId = null
                                        pendingDeleteBookId = book.id
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Recent chapters
            Text(
                text = "Recent Chapters",
                style = NoveluneTypography.titleMedium,
                color = NoveluneColors.OnBackground,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 0.dp).padding(top = 22.dp, bottom = 8.dp)
            )

            recentChapters.forEach { ch ->
                AppCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 5.dp),
                    background = NoveluneColors.SurfaceContainer,
                    onClick = { onOpenBook(ch.book.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BookCover(
                            book = ch.book,
                            modifier = Modifier
                                .width(36.dp)
                                .aspectRatio(2f / 3f),
                            compact = true
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ch.book.title, style = NoveluneTypography.labelMedium, color = NoveluneColors.TextSecondary, maxLines = 1)
                            Text(ch.chapter.title, style = NoveluneTypography.titleSmall, color = NoveluneColors.OnSurface, maxLines = 1)
                            Text("${countWords(ch.chapter.content)} words", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextDim)
                        }
                    }
                }
            }
            if (recentChapters.isEmpty()) {
                Text(
                    text = "Chapters you write will appear here.",
                    style = NoveluneTypography.bodyMedium,
                    color = NoveluneColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
                )
            }

            Spacer(Modifier.height(36.dp))
        }

        ConfettiBurst(
            active = confettiActive,
            modifier = Modifier
                .size(240.dp)
                .align(Alignment.Center)
        )

        if (pendingDeleteBookId != null) {
            ConfirmDeleteDialog(
                title = "Delete this book?",
                message = "This deletes the book, all its chapters and Story Bible entries.",
                confirmLabel = "Delete",
                onConfirm = {
                    val id = pendingDeleteBookId
                    pendingDeleteBookId = null
                    if (id != null) {
                        scope.launch {
                            withContext(Dispatchers.IO) {
                                repository.deleteBook(id)
                            }
                        }
                    }
                },
                onDismiss = { pendingDeleteBookId = null }
            )
        }
    }
}

/** 12345 -> "12.3k" for compact progress labels. */
private fun compactNumber(n: Int): String =
    if (n >= 1_000_000) "%.1fm".format(n / 1_000_000.0)
    else if (n >= 1_000) "%.1fk".format(n / 1_000.0)
    else "$n"
