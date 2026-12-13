package com.novelune.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.helpers.friendlyDate
import com.novelune.domain.helpers.greetingFor
import com.novelune.domain.model.Book
import com.novelune.domain.model.ChapterWithBook
import com.novelune.domain.model.countWords
import com.novelune.ui.components.AppCard
import com.novelune.ui.components.PillButton
import com.novelune.ui.components.SectionLabel
import com.novelune.ui.components.StatusChip
import com.novelune.ui.components.WavyProgressBar
import com.novelune.ui.components.ConfettiBurst
import com.novelune.ui.illustration.BookshelfScene
import com.novelune.ui.illustration.BookCover
import com.novelune.ui.theme.MotionTokens
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import com.novelune.ui.viewmodel.AppViewModelFactory
import com.novelune.ui.viewmodel.HomeViewModel
import java.util.Calendar
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.verticalScroll

/** Home — greeting, shelf, create, daily goal, recent chapters. */
@Composable
fun HomeScreen(
    repository: NoveluneRepository,
    onOpenBook: (Long) -> Unit,
    onOpenLibrary: () -> Unit,
    onCreateBook: () -> Unit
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

    // celebrate a goal hit once per session (fresh burst each time above 100%)
    var confettiActive by remember { mutableStateOf(false) }
    var celebratedToday by remember { mutableStateOf(false) }
    LaunchedEffect(goalProgress) {
        if (goalProgress >= 1f && !celebratedToday) {
            celebratedToday = true
            confettiActive = true
            delay(900)
            confettiActive = false
        }
    }

    val greeting = greetingFor(Calendar.getInstance())
    var menuBookId by remember { mutableStateOf<Long?>(null) }

    androidx.compose.foundation.layout.Box(
        modifier = Modifier.fillMaxSize().background(NoveluneColors.Background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(androidx.compose.foundation.rememberScrollState())
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // greeting
                Column(modifier = Modifier.padding(top = 56.dp).padding(bottom = 4.dp)) {
                    Text(
                        text = "$greeting, ${if (penName.isNotBlank()) penName else "writer"}",
                        style = NoveluneTypography.headlineLarge,
                        color = NoveluneColors.OnBackground
                    )
                    Text(
                        text = "Let's keep your stories alive.",
                        style = NoveluneTypography.bodyMedium,
                        color = NoveluneColors.TextSecondary,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                // hero bookshelf
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    BookshelfScene(
                        modifier = Modifier.fillMaxWidth().height(150.dp).padding(12.dp)
                    )
                }

                // create new book CTA
                AppCard(
                    modifier = Modifier.fillMaxWidth(),
                    background = NoveluneColors.SurfaceContainerHigh,
                    onClick = onCreateBook
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(100.dp))
                                .background(NoveluneColors.Primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = NoveluneColors.OnPrimary)
                        }
                        Column {
                            Text("Create a New Book", style = NoveluneTypography.titleLarge, color = NoveluneColors.OnBackground)
                            Text("Start a new story", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextSecondary)
                        }
                    }
                }

                // daily goal strip
                Box(modifier = Modifier.fillMaxWidth()) {
                AppCard(modifier = Modifier.fillMaxWidth(), background = NoveluneColors.Surface) {
                    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Today's goal", style = NoveluneTypography.labelLarge, color = NoveluneColors.OnBackground)
                            Text(
                                "$todayWords / $dailyGoal",
                                style = NoveluneTypography.labelMedium,
                                color = NoveluneColors.TextSecondary
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        WavyProgressBar(
                            progress = goalProgress,
                            modifier = Modifier.fillMaxWidth().height(10.dp),
                            height = 10.dp,
                            periods = 5f
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "${(goalProgress * 100).toInt()}% of today's words",
                            style = NoveluneTypography.bodySmall,
                            color = NoveluneColors.TextDim
                        )
                    }
                }
                ConfettiBurst(
                    active = confettiActive,
                    modifier = Modifier.align(Alignment.Center).size(200.dp).height(120.dp)
                )
                }

                // Your Books
                SectionLabel("Your Books")
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(androidx.compose.foundation.rememberScrollState())
                ) {
                    books.forEach { book ->
                        Box(modifier = Modifier.padding(end = 12.dp).width(132.dp)) {
                            AppCard(
                                modifier = Modifier.width(132.dp),
                                onClick = { onOpenBook(book.id) }
                            ) {
                                Column(modifier = Modifier.padding(12.dp).padding(top = 0.dp)) {
                                    BookCover(
                                        motif = book.coverMotif,
                                        seed = book.coverSeed,
                                        modifier = Modifier.height(168.dp).clip(RoundedCornerShape(18.dp))
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(book.title, style = NoveluneTypography.titleSmall, color = NoveluneColors.OnBackground, maxLines = 2)
                                    Text(friendlyDate(book.updatedAt), style = NoveluneTypography.bodySmall, color = NoveluneColors.TextSecondary)
                                }
                            }
                            Box(modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(36.dp), contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.MoreVert,
                                    contentDescription = "Book options",
                                    tint = NoveluneColors.TextSecondary,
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
                                        text = { Text("Delete", style = NoveluneTypography.bodyMedium, color = NoveluneColors.OnBackground) },
                                        onClick = {
                                            menuBookId = null
                                            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                                                repository.deleteBook(book.id)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                    if (books.isEmpty()) {
                        Text("Your library is empty", style = NoveluneTypography.bodyMedium, color = NoveluneColors.TextDim, modifier = Modifier.padding(16.dp))
                    }
                }

                // Recent chapters
                SectionLabel("Recent Chapters")
                recentChapters.forEach { ch ->
                    AppCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onOpenBook(ch.book.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            BookCover(
                                motif = ch.book.coverMotif,
                                seed = ch.book.coverSeed,
                                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp))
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

                Spacer(Modifier.height(40.dp))
            }
        }
    }
}