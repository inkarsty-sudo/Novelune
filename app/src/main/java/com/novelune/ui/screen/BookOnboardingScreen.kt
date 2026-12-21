package com.novelune.ui.screen

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novelune.R
import com.novelune.data.repository.CoverSpec
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.model.BibleType
import com.novelune.domain.model.Book
import com.novelune.domain.model.CoverEffect
import com.novelune.domain.model.CoverKind
import com.novelune.domain.model.Genre
import com.novelune.domain.model.countWords
import com.novelune.domain.model.customGenreKey
import com.novelune.domain.model.genreDisplayName
import com.novelune.ui.components.AddGenreDialog
import com.novelune.ui.components.AppCard
import com.novelune.ui.components.IconPill
import com.novelune.ui.components.PillButton
import com.novelune.ui.components.PillChip
import com.novelune.ui.components.PillColors
import com.novelune.ui.components.PillVariant
import com.novelune.ui.components.MorphingShapeBadge
import com.novelune.ui.components.SectionLabel
import com.novelune.ui.illustration.BookCover
import com.novelune.ui.illustration.SquircleShapeInstance
import com.novelune.ui.illustration.WaveLoader
import com.novelune.ui.illustration.genreShapeColor
import com.novelune.ui.illustration.ExpressiveKind
import com.novelune.ui.illustration.genreShapeKind
import com.novelune.ui.illustration.reducedMotionEnabled
import com.novelune.ui.theme.ExpressiveMotion
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import com.novelune.ui.theme.NoveluneShapes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Pages of the book onboarding. Guided-only pages are appended after [Mode]. */
private enum class BookOnboardingStep { Name, Cover, Genres, Mode, Characters, Description, Synopsis, Setting }

/** One cast member collected on the guided characters page. */
private data class GuidedCharacter(val name: String, val bio: String)

/**
 * Book onboarding — same idea as the app onboarding, but one page per piece of
 * book info:
 *
 *  1. Name → 2. Cover → 3. Genre(s) → 4. Writing mode,
 *
 * where the mode is either "write directly" (blank draft) or "guided writing",
 * which appends 5. Characters → 6. Description → 7. Synopsis → 8. Setting.
 *
 * The final page creates the book; guided answers are seeded into the Story
 * Bible (Characters / Plot Overview / Worldbuilding entries).
 */
@Composable
fun BookOnboardingScreen(
    repository: NoveluneRepository,
    onCreated: (Long) -> Unit,
    onBack: () -> Unit
) {
    // collected info (genre keys: built-in names or custom:<name>)
    var name by remember { mutableStateOf("") }
    var selectedGenres by remember { mutableStateOf(listOf(Genre.Fantasy.name)) }
    val customGenres by repository.prefs.customGenres.collectAsState(initial = emptyList())
    var guided by remember { mutableStateOf(false) }
    var characters by remember { mutableStateOf(listOf(GuidedCharacter("", ""))) }
    var description by remember { mutableStateOf("") }
    var synopsis by remember { mutableStateOf("") }
    var setting by remember { mutableStateOf("") }

    // pending cover spec (defaults to a flat midnight color)
    var coverKind by remember { mutableStateOf(CoverKind.COLOR) }
    var coverImagePath by remember { mutableStateOf<String?>(null) }
    var coverColor by remember { mutableStateOf<String?>("#1E4B53") }
    var coverEffect by remember { mutableStateOf(CoverEffect.NONE) }
    var coverText by remember { mutableStateOf<String?>(null) }
    var coverTextColor by remember { mutableStateOf<String?>(null) }

    var creating by remember { mutableStateOf(false) }
    var createError by remember { mutableStateOf<String?>(null) }
    var showCoverDialog by remember { mutableStateOf(false) }

    val penName by repository.prefs.penName.collectAsState(initial = "")
    val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current

    // The page list depends on the chosen mode; only the Mode page can change it,
    // so the current index is always valid afterwards.
    val steps = remember(guided) {
        if (guided) {
            listOf(
                BookOnboardingStep.Name,
                BookOnboardingStep.Cover,
                BookOnboardingStep.Genres,
                BookOnboardingStep.Mode,
                BookOnboardingStep.Characters,
                BookOnboardingStep.Description,
                BookOnboardingStep.Synopsis,
                BookOnboardingStep.Setting
            )
        } else {
            listOf(
                BookOnboardingStep.Name,
                BookOnboardingStep.Cover,
                BookOnboardingStep.Genres,
                BookOnboardingStep.Mode
            )
        }
    }
    var stepIndex by remember { mutableStateOf(0) }
    val safeIndex = stepIndex.coerceIn(0, steps.lastIndex)
    val step = steps[safeIndex]
    val isLast = safeIndex == steps.lastIndex
    val canProceed = when (step) {
        BookOnboardingStep.Name -> name.trim().isNotEmpty()
        BookOnboardingStep.Genres -> selectedGenres.isNotEmpty()
        else -> true
    }

    val previewBook = remember(
        name, penName, selectedGenres,
        coverKind, coverImagePath, coverColor, coverEffect, coverText, coverTextColor
    ) {
        Book(
            id = 0,
            title = name.trim().ifBlank { "Untitled story" },
            penName = penName,
            genres = selectedGenres,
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

    fun createBook() {
        if (creating || name.isBlank() || selectedGenres.isEmpty()) return
        creating = true
        createError = null
        coroutineScope.launch {
            try {
                val id = withContext(Dispatchers.IO) {
                    repository.addBook(
                        title = name.trim(),
                        genres = selectedGenres,
                        penName = penName.trim().ifBlank { "Writer" },
                        cover = CoverSpec(
                            kind = coverKind,
                            imagePath = coverImagePath,
                            color = coverColor,
                            effect = coverEffect,
                            text = coverText?.trim()?.ifBlank { null },
                            textColor = coverTextColor
                        )
                    )
                }
                if (guided) {
                    runCatching {
                        withContext(Dispatchers.IO) {
                            characters.filter { it.name.isNotBlank() }.forEachIndexed { index, character ->
                                repository.upsertBibleEntry(
                                    bookId = id,
                                    type = BibleType.Characters,
                                    title = character.name.trim(),
                                    summary = character.bio.trim(),
                                    notes = "",
                                    sortOrder = index
                                )
                            }
                            if (description.isNotBlank()) {
                                repository.upsertBibleEntry(
                                    bookId = id,
                                    type = BibleType.Plot,
                                    title = "Description",
                                    summary = description.trim(),
                                    notes = "",
                                    sortOrder = 10
                                )
                            }
                            if (synopsis.isNotBlank()) {
                                repository.upsertBibleEntry(
                                    bookId = id,
                                    type = BibleType.Plot,
                                    title = "Synopsis",
                                    summary = synopsis.trim(),
                                    notes = "",
                                    sortOrder = 11
                                )
                            }
                            if (setting.isNotBlank()) {
                                repository.upsertBibleEntry(
                                    bookId = id,
                                    type = BibleType.Worldbuilding,
                                    title = "Setting",
                                    summary = setting.trim(),
                                    notes = "",
                                    sortOrder = 10
                                )
                            }
                        }
                    }
                }
                onCreated(id)
            } catch (e: Exception) {
                createError = "Couldn't create the book right now. Please try again."
                creating = false
            }
        }
    }

    androidx.activity.compose.BackHandler(enabled = !creating) {
        if (safeIndex > 0) stepIndex = safeIndex - 1 else onBack()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NoveluneColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconPill(
                    contentDescription = "Back",
                    onClick = {
                        if (!creating) {
                            if (safeIndex > 0) stepIndex = safeIndex - 1 else onBack()
                        }
                    },
                    size = 46.dp,
                    shape = RoundedCornerShape(50)
                ) {
                    Icon(Icons.Rounded.KeyboardArrowLeft, contentDescription = null, tint = NoveluneColors.OnSurface)
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "New Book",
                    style = NoveluneTypography.headlineMedium,
                    color = NoveluneColors.OnBackground,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${safeIndex + 1} / ${steps.size}",
                    style = NoveluneTypography.labelLarge,
                    color = NoveluneColors.TextSecondary
                )
            }

            Spacer(Modifier.height(14.dp))

            com.novelune.ui.illustration.WavyProgressIndicator(
                progress = (safeIndex + 1f) / steps.size.toFloat(),
                modifier = Modifier.fillMaxWidth().height(14.dp),
                flowing = !creating
            )

            Spacer(Modifier.height(20.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                val reduceMotion = reducedMotionEnabled()
                androidx.compose.animation.AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val forward = targetState.ordinal >= initialState.ordinal
                        val dir = if (forward) 1 else -1
                        if (reduceMotion) {
                            androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(120)) togetherWith
                                androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(120))
                        } else {
                            (
                                androidx.compose.animation.slideInHorizontally(
                                    animationSpec = androidx.compose.animation.core.tween(360, easing = ExpressiveMotion.EmphasizedDecelerate),
                                    initialOffsetX = { fullWidth -> dir * (fullWidth / 5) }
                                ) + androidx.compose.animation.fadeIn(
                                    animationSpec = androidx.compose.animation.core.tween(300, easing = ExpressiveMotion.EmphasizedDecelerate)
                                )
                            ) togetherWith (
                                androidx.compose.animation.slideOutHorizontally(
                                    animationSpec = androidx.compose.animation.core.tween(240, easing = ExpressiveMotion.EmphasizedAccelerate),
                                    targetOffsetX = { fullWidth -> -dir * (fullWidth / 5) }
                                ) + androidx.compose.animation.fadeOut(
                                    animationSpec = androidx.compose.animation.core.tween(200)
                                )
                            )
                        }
                    },
                    label = "book-wizard-step"
                ) { targetStep ->
                    when (targetStep) {
                        BookOnboardingStep.Name -> NameStep(
                            name = name,
                            onNameChange = { if (it.length <= 120) name = it }
                        )

                        BookOnboardingStep.Cover -> CoverStep(
                            previewBook = previewBook,
                            onChangeCover = { showCoverDialog = true }
                        )

                        BookOnboardingStep.Genres -> GenresStep(
                            selectedKeys = selectedGenres,
                            customGenres = customGenres,
                            onToggle = { key ->
                                selectedGenres = when {
                                    key in selectedGenres && selectedGenres.size > 1 -> selectedGenres - key
                                    key in selectedGenres -> selectedGenres
                                    else -> selectedGenres + key
                                }
                            },
                            onAddCustom = { customName ->
                                val clean = repository.prefs.addCustomGenre(customName)
                                if (clean != null) {
                                    val key = customGenreKey(clean)
                                    selectedGenres = if (key !in selectedGenres) selectedGenres + key else selectedGenres
                                    true
                                } else false
                            }
                        )

                        BookOnboardingStep.Mode -> ModeStep(
                            guided = guided,
                            onModeChange = { guided = it }
                        )

                        BookOnboardingStep.Characters -> CharactersStep(
                            characters = characters,
                            onCharacterChange = { index, updated ->
                                characters = characters.toMutableList().also { it[index] = updated }
                            },
                            onAdd = { if (characters.size < 20) characters = characters + GuidedCharacter("", "") },
                            onRemove = { index ->
                                if (characters.size > 1) {
                                    characters = characters.filterIndexed { i, _ -> i != index }
                                }
                            }
                        )

                        BookOnboardingStep.Description -> DescriptionStep(
                            description = description,
                            onDescriptionChange = { description = it }
                        )

                        BookOnboardingStep.Synopsis -> SynopsisStep(
                            synopsis = synopsis,
                            onSynopsisChange = { synopsis = it }
                        )

                        BookOnboardingStep.Setting -> SettingStep(
                            setting = setting,
                            onSettingChange = { setting = it }
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
            }

            if (createError != null) {
                Text(
                    text = createError!!,
                    style = NoveluneTypography.bodyMedium,
                    color = NoveluneColors.DangerContent,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }

            if (isLast) {
                PillButton(
                    text = if (creating) "Creating your book…" else "Create Book",
                    onClick = { createBook() },
                    enabled = canProceed && !creating,
                    height = 56.dp,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp, top = 6.dp),
                    leadingIcon = if (creating) {
                        {
                            com.novelune.ui.illustration.MorphingLoadingIndicator(
                                modifier = Modifier.size(24.dp),
                                color = NoveluneColors.OnPrimary
                            )
                        }
                    } else null
                )
            } else {
                PillButton(
                    text = "Continue",
                    onClick = { stepIndex = safeIndex + 1 },
                    enabled = canProceed && !creating,
                    height = 56.dp,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp, top = 6.dp)
                )
            }
        }

        if (showCoverDialog) {
            CoverStudioDialog(
                title = name,
                defaultGenreKey = selectedGenres.firstOrNull() ?: Genre.Fantasy.name,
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
                        runCatching {
                            val coversDir = java.io.File(context.filesDir, "covers").canonicalFile
                            val candidate = java.io.File(oldImagePath).canonicalFile
                            if (candidate.parentFile == coversDir) candidate.delete()
                        }
                    }
                },
                onClose = { showCoverDialog = false }
            )
        }
    }
}

/** Left-hand footer label shown next to the circular next button. */
private fun nextLabel(step: BookOnboardingStep): String = when (step) {
    BookOnboardingStep.Name,
    BookOnboardingStep.Cover,
    BookOnboardingStep.Genres -> "Next"
    BookOnboardingStep.Mode -> "Set up my story"
    else -> "Continue"
}

/** Two-tone display heading + subtitle, same voice as the app onboarding. */
@Composable
private fun StepHeading(firstLine: String, secondLine: String, subtitle: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = firstLine,
            style = NoveluneTypography.displayMedium.copy(lineHeight = 36.sp),
            color = NoveluneColors.OnBackground
        )
        Text(
            text = secondLine,
            style = NoveluneTypography.displayMedium.copy(lineHeight = 40.sp),
            color = NoveluneColors.Primary
        )
        Text(
            text = subtitle,
            style = NoveluneTypography.bodyLarge,
            color = NoveluneColors.TextSecondary,
            modifier = Modifier.padding(top = 10.dp)
        )
    }
}

/** Shared field styling for the wizard's text inputs. */
@Composable
private fun wizardFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = NoveluneColors.Primary,
    unfocusedBorderColor = NoveluneColors.Outline,
    focusedContainerColor = NoveluneColors.Surface,
    unfocusedContainerColor = NoveluneColors.Surface,
    focusedTextColor = NoveluneColors.OnBackground,
    unfocusedTextColor = NoveluneColors.OnBackground,
    cursorColor = NoveluneColors.Primary
)

// ---------- 1 · Name ----------

@Composable
private fun NameStep(name: String, onNameChange: (String) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        StepHeading(
            firstLine = "First —",
            secondLine = "name your book.",
            subtitle = "A working title is fine; you can rename it any time."
        )

        Spacer(Modifier.height(24.dp))

        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text("Untitled story", style = NoveluneTypography.bodyLarge, color = NoveluneColors.TextDim)
            },
            leadingIcon = {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, tint = NoveluneColors.Primary)
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(100.dp),
            colors = wizardFieldColors(),
            textStyle = TextStyle(
                fontFamily = NoveluneTypography.labelLarge.fontFamily,
                fontSize = 17.sp
            )
        )
    }
}

// ---------- 2 · Cover ----------

@Composable
private fun CoverStep(previewBook: Book, onChangeCover: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StepHeading(
            firstLine = "Now —",
            secondLine = "give it a cover.",
            subtitle = "Start with a clothbound board and its genre emblem, or design one in the cover studio."
        )

        Spacer(Modifier.height(20.dp))

        BookCover(
            book = previewBook,
            modifier = Modifier
                .height(220.dp)
                .aspectRatio(2f / 3f)
        )

        Spacer(Modifier.height(18.dp))

        PillButton(
            text = "Change cover",
            onClick = onChangeCover,
            variant = PillVariant.Outlined,
            height = 48.dp
        )
        Spacer(Modifier.height(8.dp))
    }
}

// ---------- 3 · Genre(s) ----------

@Composable
private fun GenresStep(
    selectedKeys: List<String>,
    customGenres: List<String>,
    onToggle: (String) -> Unit,
    onAddCustom: suspend (String) -> Boolean
) {
    var showAdd by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        StepHeading(
            firstLine = "Which",
            secondLine = "genres fit it?",
            subtitle = "Pick one or more — the first one you choose becomes the book's primary genre."
        )

        Spacer(Modifier.height(22.dp))

        // built-in genres
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Genre.entries.slice(0..2).forEach { genre ->
                    PillChip(
                        label = genre.displayName,
                        onClick = { onToggle(genre.name) },
                        selected = genre.name in selectedKeys,
                        modifier = Modifier.weight(1f),
                        shapeKind = genreShapeKind(genre.name),
                        leadingColor = genreShapeColor(genre.name)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Genre.entries.slice(3..5).forEach { genre ->
                    PillChip(
                        label = genre.displayName,
                        onClick = { onToggle(genre.name) },
                        selected = genre.name in selectedKeys,
                        modifier = Modifier.weight(1f),
                        shapeKind = genreShapeKind(genre.name),
                        leadingColor = genreShapeColor(genre.name)
                    )
                }
            }
        }

        // user-defined genres
        if (customGenres.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                customGenres.chunked(3).forEach { rowNames ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                        rowNames.forEach { name ->
                            PillChip(
                                label = name,
                                onClick = { onToggle(customGenreKey(name)) },
                                selected = customGenreKey(name) in selectedKeys,
                                modifier = Modifier.weight(1f),
                                shapeKind = genreShapeKind(name),
                                leadingColor = genreShapeColor(name)
                            )
                        }
                        repeat(3 - rowNames.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        PillButton(
            text = "New genre",
            onClick = { showAdd = true },
            variant = PillVariant.Outlined,
            colors = PillColors.ghost(),
            height = 42.dp,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(14.dp))

        Text(
            text = "Primary genre: ${genreDisplayName(selectedKeys.firstOrNull() ?: Genre.Fantasy.name)}",
            style = NoveluneTypography.bodyMedium,
            color = NoveluneColors.TextSecondary
        )

        if (showAdd) {
            AddGenreDialog(
                onAdd = onAddCustom,
                onDismiss = { showAdd = false }
            )
        }
    }
}

// ---------- 4 · Writing mode ----------

@Composable
private fun ModeStep(guided: Boolean, onModeChange: (Boolean) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        StepHeading(
            firstLine = "How do you",
            secondLine = "want to write?",
            subtitle = "Guided writing seeds your Story Bible — you can edit everything there later."
        )

        Spacer(Modifier.height(20.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ModeOptionCard(
                icon = Icons.Rounded.Edit,
                title = "Write directly",
                subtitle = "Start from a blank draft and build your world as you go.",
                selected = !guided,
                onClick = { onModeChange(false) }
            )
            ModeOptionCard(
                icon = Icons.Rounded.AutoStories,
                title = "Guided writing",
                subtitle = "Answer a few setup pages first: characters, description, synopsis and setting.",
                selected = guided,
                onClick = { onModeChange(true) }
            )
        }

        com.novelune.ui.illustration.ModeChoiceScene(
            guided = guided,
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .padding(top = 18.dp)
        )
    }
}

@Composable
private fun ModeOptionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    AppCard(
        modifier = Modifier.fillMaxWidth(),
        background = if (selected) NoveluneColors.PrimaryContainer else NoveluneColors.SurfaceContainer,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MorphingShapeBadge(
                selected = selected,
                selectedKind = ExpressiveKind.Clover4,
                baseKind = ExpressiveKind.Cookie7,
                size = 46.dp,
                container = NoveluneColors.SurfaceContainerHigh,
                selectedContainer = NoveluneColors.Primary
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (selected) NoveluneColors.OnPrimary else NoveluneColors.Primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = NoveluneTypography.titleMedium, color = NoveluneColors.OnBackground)
                Text(
                    subtitle,
                    style = NoveluneTypography.bodySmall,
                    color = NoveluneColors.TextSecondary,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(NoveluneColors.Primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = NoveluneColors.OnPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

// ---------- 5 · Characters (guided) ----------

@Composable
private fun CharactersStep(
    characters: List<GuidedCharacter>,
    onCharacterChange: (Int, GuidedCharacter) -> Unit,
    onAdd: () -> Unit,
    onRemove: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        StepHeading(
            firstLine = "Who are",
            secondLine = "your characters?",
            subtitle = "Add your main cast — a name and a line about each. They land in the Story Bible."
        )

        Spacer(Modifier.height(18.dp))

        characters.forEachIndexed { index, character ->
            AppCard(
                modifier = Modifier.fillMaxWidth(),
                background = NoveluneColors.Surface
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SectionLabel("Character ${index + 1}", modifier = Modifier.weight(1f))
                        if (characters.size > 1) {
                            IconButton(
                                onClick = { onRemove(index) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "Remove character",
                                    tint = NoveluneColors.TextDim,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = character.name,
                        onValueChange = { onCharacterChange(index, character.copy(name = it)) },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text("Name", style = NoveluneTypography.bodyMedium, color = NoveluneColors.TextDim)
                        },
                        singleLine = true,
                        shape = NoveluneShapes.small,
                        colors = wizardFieldColors()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = character.bio,
                        onValueChange = { onCharacterChange(index, character.copy(bio = it)) },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text(
                                "One line about them — role, goal, flaw…",
                                style = NoveluneTypography.bodyMedium,
                                color = NoveluneColors.TextDim
                            )
                        },
                        minLines = 2,
                        shape = NoveluneShapes.small,
                        colors = wizardFieldColors()
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        PillButton(
            text = "Add character",
            onClick = onAdd,
            variant = PillVariant.Outlined,
            colors = PillColors.ghost(),
            height = 44.dp,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            leadingIcon = {
                Icon(
                    Icons.Rounded.Add,
                    contentDescription = null,
                    tint = NoveluneColors.Primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        )
    }
}

// ---------- 6 · Description (guided) ----------

@Composable
private fun DescriptionStep(description: String, onDescriptionChange: (String) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        StepHeading(
            firstLine = "What is",
            secondLine = "it about?",
            subtitle = "Your premise — one or two sentences you could pitch to a friend."
        )

        Spacer(Modifier.height(20.dp))

        OutlinedTextField(
            value = description,
            onValueChange = onDescriptionChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(
                    "A librarian discovers the books she shelves rewrite reality…",
                    style = NoveluneTypography.bodyMedium,
                    color = NoveluneColors.TextDim
                )
            },
            minLines = 4,
            shape = NoveluneShapes.small,
            colors = wizardFieldColors()
        )
    }
}

// ---------- 7 · Synopsis (guided) ----------

@Composable
private fun SynopsisStep(synopsis: String, onSynopsisChange: (String) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        StepHeading(
            firstLine = "Tell me",
            secondLine = "the synopsis.",
            subtitle = "Beginning, middle and end — a paragraph is plenty to start with."
        )

        Spacer(Modifier.height(18.dp))

        OutlinedTextField(
            value = synopsis,
            onValueChange = onSynopsisChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(
                    "How does it start? What changes? How does it end?",
                    style = NoveluneTypography.bodyMedium,
                    color = NoveluneColors.TextDim
                )
            },
            minLines = 6,
            shape = NoveluneShapes.small,
            colors = wizardFieldColors()
        )

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            horizontalArrangement = Arrangement.End
        ) {
            Text(
                text = "${countWords(synopsis)} words",
                style = NoveluneTypography.bodySmall,
                color = NoveluneColors.TextDim
            )
        }
    }
}

// ---------- 8 · Setting (guided) ----------

@Composable
private fun SettingStep(setting: String, onSettingChange: (String) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        StepHeading(
            firstLine = "Where does",
            secondLine = "it all happen?",
            subtitle = "The world, the era, the atmosphere — the rules your story plays by."
        )

        Spacer(Modifier.height(20.dp))

        OutlinedTextField(
            value = setting,
            onValueChange = onSettingChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(
                    "Time, place, mood, and anything unusual about this world…",
                    style = NoveluneTypography.bodyMedium,
                    color = NoveluneColors.TextDim
                )
            },
            minLines = 4,
            shape = NoveluneShapes.small,
            colors = wizardFieldColors()
        )
    }
}
