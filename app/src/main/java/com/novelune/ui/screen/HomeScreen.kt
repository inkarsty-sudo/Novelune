package com.novelune.ui.screen

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Add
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.helpers.EpubBuilder
import com.novelune.domain.helpers.friendlyDate
import com.novelune.domain.helpers.dailyNudge
import com.novelune.domain.helpers.greetingFor
import com.novelune.domain.model.countWords
import com.novelune.ui.components.AppCard
import com.novelune.ui.components.AuroraBackdrop
import com.novelune.ui.components.ConfettiBurst
import com.novelune.ui.components.SheenSweep
import com.novelune.ui.components.StaggeredReveal
import com.novelune.ui.components.PillChip
import com.novelune.ui.components.SectionLabel
import com.novelune.ui.illustration.BookCover
import com.novelune.ui.illustration.HomeHeroScene
import com.novelune.ui.illustration.TwinkleSparkle
import com.novelune.ui.theme.MotionTokens
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import com.novelune.ui.theme.NoveluneShapes
import com.novelune.ui.viewmodel.AppViewModelFactory
import com.novelune.ui.viewmodel.HomeViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

/** Home — greeting, hero illustration, create card, goal, recent chapters. */
@Composable
fun HomeScreen(
    repository: NoveluneRepository,
    onOpenBook: (Long) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSettings: () -> Unit,
    onCreateBook: () -> Unit,
    onOpenSearch: () -> Unit = {}
) {
    val viewModel: HomeViewModel = androidx.lifecycle.viewmodel.compose.viewModel(
        factory = androidx.compose.runtime.remember(repository) { AppViewModelFactory(repository) }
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
    val resumeBook = lastOpenedBookId?.let { id -> books.firstOrNull { it.id == id } }

    var confettiActive by remember { mutableStateOf(false) }
    var celebratedToday by remember { mutableStateOf(false) }
    LaunchedEffect(goalProgress) {
        if (goalProgress >= 1f && !celebratedToday) {
            celebratedToday = true
            confettiActive = true
            delay(1100)
            confettiActive = false
        }
    }

    val greeting = greetingFor(Calendar.getInstance())
    val nudge = remember { dailyNudge() }
    val displayName = penName.ifBlank { "writer" }
    var menuBookId by remember { mutableStateOf<Long?>(null) }
    var pendingDeleteBookId by remember { mutableStateOf<Long?>(null) }
    var pendingExportBookId by remember { mutableStateOf<Long?>(null) }
    val context = LocalContext.current
    val exportScope = rememberCoroutineScope()
    val exportBookLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        val exportId = pendingExportBookId
        pendingExportBookId = null
        if (uri == null || exportId == null) return@rememberLauncherForActivityResult
        exportScope.launch {
            val list = repository.chapters(exportId).first().sortedBy { it.sortOrder }
            val bookTitle = books.firstOrNull { it.id == exportId }?.title ?: "book"
            val md = if (list.isEmpty()) {
                "# $bookTitle\n"
            } else {
                list.joinToString("\n\n---\n\n") { ch -> "# ${ch.title}\n\n${ch.content}" }
            }
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(md.toByteArray(Charsets.UTF_8))
                }
            }
        }
    }

    var pendingEpubBookId by remember { mutableStateOf<Long?>(null) }
    val epubBookLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/epub+zip")
    ) { uri ->
        val epubId = pendingEpubBookId
        pendingEpubBookId = null
        if (uri == null || epubId == null) return@rememberLauncherForActivityResult
        exportScope.launch {
            val book = books.firstOrNull { it.id == epubId } ?: return@launch
            val list = repository.chapters(epubId).first().sortedBy { it.sortOrder }
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    EpubBuilder.write(out, book, list)
                }
            }
        }
    }

    // live, springy counters — numbers tick into place instead of snapping
    val animatedTodayWords by animateIntAsState(
        targetValue = todayWords,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 240f),
        label = "today-words"
    )
    val homeScroll = rememberScrollState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NoveluneColors.Background)
    ) {
        // drifting aurora glow behind the header and hero
        AuroraBackdrop(
            modifier = Modifier
                .fillMaxWidth()
                .height(560.dp)
                .align(Alignment.TopCenter)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(homeScroll)
        ) {
            // header — wordmark + avatar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(top = 54.dp, bottom = 10.dp),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(NoveluneColors.SurfaceContainerHigh)
                            .clickable(onClickLabel = "Search the library") { onOpenSearch() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = "Search the library",
                            tint = NoveluneColors.TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(NoveluneColors.Primary)
                            .clickable(onClickLabel = "Open settings") { onOpenSettings() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = displayName.take(1).uppercase(),
                            style = NoveluneTypography.titleMedium.copy(color = NoveluneColors.OnPrimary)
                        )
                    }
                }
            }

            // greeting
            StaggeredReveal(index = 0) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                Text(
                    text = "$greeting,",
                    style = NoveluneTypography.headlineMedium.copy(lineHeight = 36.sp),
                    color = NoveluneColors.OnBackground
                )
                Text(
                    text = displayName,
                    style = NoveluneTypography.headlineMedium.copy(lineHeight = 38.sp, color = NoveluneColors.Primary),
                    color = NoveluneColors.Primary
                )
                Text(
                    text = nudge,
                    style = NoveluneTypography.bodyMedium,
                    color = NoveluneColors.TextSecondary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            }

            // hero illustration — hand-crafted scene drawn with shapes, with a
            // gentle parallax as the page scrolls and two twinkling stars
            StaggeredReveal(index = 1) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            translationY = homeScroll.value * 0.22f
                            alpha = (1f - homeScroll.value / 1100f).coerceIn(0.4f, 1f)
                        }
                ) {
                    HomeHeroScene(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 6.dp)
                    )
                    TwinkleSparkle(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 30.dp, end = 48.dp),
                        color = NoveluneColors.IllTeal5,
                        size = 12.dp,
                        phase = 0.12f
                    )
                    TwinkleSparkle(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(bottom = 34.dp, start = 54.dp),
                        color = NoveluneColors.Cream,
                        size = 9.dp,
                        phase = 0.58f
                    )
                }
            }

            // resume — continue the last opened book, when it still exists
            if (resumeBook != null) {
                StaggeredReveal(index = 2) {
                AppCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(top = 6.dp),
                    background = NoveluneColors.PrimaryContainer,
                    shape = NoveluneShapes.extraLarge,
                    onClick = { onOpenBook(resumeBook.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(NoveluneColors.Primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = NoveluneColors.OnPrimary)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Continue writing", style = NoveluneTypography.titleLarge, color = NoveluneColors.OnBackground)
                            Text(resumeBook.title, style = NoveluneTypography.bodySmall, color = NoveluneColors.OnPrimaryContainer, maxLines = 1)
                        }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(NoveluneColors.Primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.KeyboardArrowRight, contentDescription = "Resume", tint = NoveluneColors.OnPrimary, modifier = Modifier.size(20.dp))
                        }
                    }
                }
                }
            }

            // create new book CTA
            StaggeredReveal(index = 3) {
            AppCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(top = if (resumeBook != null) 12.dp else 0.dp),
                background = NoveluneColors.SurfaceContainerHigh,
                shape = NoveluneShapes.extraLarge,
                onClick = onCreateBook
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(NoveluneColors.Primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = NoveluneColors.OnPrimary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Create a New Book", style = NoveluneTypography.titleLarge, color = NoveluneColors.OnBackground)
                        Text("Bring your next story to life.", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextSecondary)
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(NoveluneColors.PrimaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.KeyboardArrowRight, contentDescription = "Create", tint = NoveluneColors.OnPrimaryContainer, modifier = Modifier.size(20.dp))
                    }
                }
            }
            }

            // daily goal card
            StaggeredReveal(index = 4) {
            AppCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(top = 18.dp),
                background = NoveluneColors.Surface
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Today's goal", style = NoveluneTypography.titleSmall, color = NoveluneColors.OnBackground)
                        Text(
                            "$animatedTodayWords / $dailyGoal",
                            style = NoveluneTypography.labelMedium,
                            color = NoveluneColors.TextSecondary
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(100.dp))
                    ) {
                        LinearProgress(progress = goalProgress)
                        SheenSweep(
                            active = goalProgress >= 1f,
                            modifier = Modifier.matchParentSize()
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${(goalProgress * 100).toInt()}% of your daily words",
                            style = NoveluneTypography.bodySmall,
                            color = NoveluneColors.TextDim
                        )
                        if (goalProgress >= 1f) {
                            PillChip("Goal hit!", onClick = null, selected = true)
                        }
                    }
                }
            }
            }

            // YOUR BOOKS
            StaggeredReveal(index = 5) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(top = 22.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Your Books", style = NoveluneTypography.titleMedium, color = NoveluneColors.OnBackground)
                Row(
                    modifier = Modifier
                        .clickable(onClickLabel = "See all") { onOpenLibrary() }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("See all", style = NoveluneTypography.labelLarge, color = NoveluneColors.Primary)
                    Icon(Icons.Rounded.KeyboardArrowRight, contentDescription = null, tint = NoveluneColors.Primary, modifier = Modifier.size(16.dp))
                }
            }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp)
            ) {
                books.forEachIndexed { bookIndex, book ->
                    StaggeredReveal(index = 6 + bookIndex.coerceAtMost(3)) {
                    Box(
                        modifier = Modifier
                            .padding(end = 14.dp)
                            .width(142.dp)
                    ) {
                        AppCard(
                            modifier = Modifier.width(142.dp),
                            onClick = { onOpenBook(book.id) }
                        ) {
                            Column(modifier = Modifier.padding(11.dp)) {
                                BookCover(
                                    book = book,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(168.dp)
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(book.title, style = NoveluneTypography.titleSmall, color = NoveluneColors.OnBackground, maxLines = 2)
                                Text(friendlyDate(book.updatedAt), style = NoveluneTypography.bodySmall, color = NoveluneColors.TextSecondary)
                                val target = bookTargets[book.id] ?: 0
                                if (target > 0) {
                                    val words = perBookWords[book.id] ?: 0
                                    Spacer(Modifier.height(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(100.dp))
                                    ) {
                                        LinearProgress(progress = (words.toFloat() / target).coerceIn(0f, 1f))
                                        SheenSweep(
                                            active = words >= target,
                                            modifier = Modifier.matchParentSize()
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "${compactNumber(words)} / ${compactNumber(target)} words",
                                        style = NoveluneTypography.labelMedium,
                                        color = NoveluneColors.TextDim
                                    )
                                }
                            }
                        }
                        Box(modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(36.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.MoreVert,
                                contentDescription = "Book options",
                                tint = NoveluneColors.OnBackground,
                                modifier = Modifier.clickable(onClickLabel = "Options") { menuBookId = book.id }
                            )
                            DropdownMenu(
                                expanded = menuBookId == book.id,
                                onDismissRequest = { menuBookId = null }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Open", style = NoveluneTypography.bodyMedium, color = NoveluneColors.OnBackground) },
                                    onClick = {
                                        menuBookId = null
                                        onOpenBook(book.id)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Export Markdown", style = NoveluneTypography.bodyMedium, color = NoveluneColors.OnBackground) },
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
                                    text = { Text("Export EPUB", style = NoveluneTypography.bodyMedium, color = NoveluneColors.OnBackground) },
                                    onClick = {
                                        menuBookId = null
                                        pendingEpubBookId = book.id
                                        epubBookLauncher.launch(EpubBuilder.fileName(book))
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete", style = NoveluneTypography.bodyMedium, color = NoveluneColors.OnBackground) },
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
                if (books.isEmpty()) {
                    AnimatedVisibility(
                        visible = true,
                        enter = fadeIn(MotionTokens.enter()) +
                            scaleIn(initialScale = 0.95f, animationSpec = MotionTokens.enter()) +
                            slideInVertically(animationSpec = MotionTokens.enter()) { fullHeight -> fullHeight / 6 }
                    ) {
                        Box(
                            modifier = Modifier
                                .width(280.dp)
                                .height(150.dp)
                                .background(NoveluneColors.Surface, NoveluneShapes.large),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No books yet — create one above.", style = NoveluneTypography.bodyMedium, color = NoveluneColors.TextSecondary)
                        }
                    }
                }
            }

            // Recent chapters
            StaggeredReveal(index = 9) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(top = 22.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Recent Chapters", style = NoveluneTypography.titleMedium, color = NoveluneColors.OnBackground)
            }
            }

            recentChapters.forEachIndexed { chapterIndex, ch ->
                StaggeredReveal(index = 10 + chapterIndex.coerceAtMost(4)) {
                AppCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 5.dp),
                    background = NoveluneColors.Surface,
                    onClick = { onOpenBook(ch.book.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BookCover(
                            book = ch.book,
                            modifier = Modifier.size(46.dp),
                            compact = true
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ch.book.title, style = NoveluneTypography.labelMedium, color = NoveluneColors.TextSecondary, maxLines = 1)
                            Text(ch.chapter.title, style = NoveluneTypography.titleSmall, color = NoveluneColors.OnBackground, maxLines = 1)
                            Text("${countWords(ch.chapter.content)} words", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextDim)
                        }
                        Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = NoveluneColors.TextSecondary)
                    }
                }
                }
            }
            if (recentChapters.isEmpty()) {
                SectionLabel("Your chapters will appear here as you write.", modifier = Modifier.padding(horizontal = 24.dp))
            }

            Spacer(Modifier.height(40.dp))
        }
        ConfettiBurst(
            active = confettiActive,
            modifier = Modifier
                .size(220.dp)
                .align(Alignment.Center)
        )

    // delete confirmation — launched from the book dropdown
    if (pendingDeleteBookId != null) {
        com.novelune.ui.components.ConfirmDeleteDialog(
            title = "Delete this book?",
            message = "This deletes the book, all its chapters and Bible entries. This cannot be undone.",
            confirmLabel = "Delete",
            onConfirm = {
                val id = pendingDeleteBookId
                pendingDeleteBookId = null
                if (id != null) {
                    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                        repository.deleteBook(id)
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

@Composable
private fun LinearProgress(progress: Float) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = MotionTokens.Effects,
        label = "linear-progress"
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(100.dp))
            .background(NoveluneColors.SurfaceContainerHighest)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animated)
                .height(10.dp)
                .clip(RoundedCornerShape(100.dp))
                .background(NoveluneColors.Primary)
        )
    }
}
