package com.novelune.ui.screen

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.novelune.data.repository.NoveluneRepository
import com.novelune.ui.components.AppCard
import com.novelune.ui.components.SegmentOption
import com.novelune.ui.components.SegmentedPillGroup
import com.novelune.ui.components.ConfirmDeleteDialog
import com.novelune.ui.components.IconPill
import com.novelune.ui.components.PillButton
import com.novelune.ui.components.PillChip
import com.novelune.ui.components.PillColors
import com.novelune.ui.components.PillVariant
import com.novelune.ui.components.SectionLabel
import com.novelune.ui.components.pressClickable
import com.novelune.ui.theme.FontFamilyLiterata
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneShapes
import com.novelune.ui.theme.NoveluneTypography
import com.novelune.ui.viewmodel.AppViewModelFactory
import com.novelune.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Settings — pen name, daily goal, appearance, editor typography, genres, backup & import/export. */
@Composable
fun SettingsScreen(
    repository: NoveluneRepository,
    onOpenBook: (Long) -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val viewModel: SettingsViewModel = viewModel(
        factory = remember(repository) { AppViewModelFactory(repository) }
    )
    val penName by viewModel.penName.collectAsState()
    val dailyGoal by viewModel.dailyGoal.collectAsState()
    val books by repository.books().collectAsState(initial = emptyList())

    val scope = rememberCoroutineScope()
    var exportStatus by remember { mutableStateOf<String?>(null) }
    var pendingBook by remember { mutableStateOf<Long?>(null) }
    var showExportBookMenu by remember { mutableStateOf(false) }

    var importing by remember { mutableStateOf(false) }
    var importStatus by remember { mutableStateOf<String?>(null) }
    var importedBookId by remember { mutableStateOf<Long?>(null) }

    val customGenres by repository.prefs.customGenres.collectAsState(initial = emptyList())
    val themeMode by repository.prefs.themeMode.collectAsState(initial = "system")
    val amoled by repository.prefs.amoled.collectAsState(initial = false)
    val keepScreenOn by repository.prefs.keepScreenOn.collectAsState(initial = false)
    val privacyMode by repository.prefs.privacyMode.collectAsState(initial = false)

    val textSize by repository.prefs.editorTextSize.collectAsState(initial = 17f)
    val lineSpacing by repository.prefs.editorLineSpacing.collectAsState(initial = 1.85f)
    val editorMargin by repository.prefs.editorMargin.collectAsState(initial = 22f)
    var sizeDraft by remember(textSize) { mutableStateOf(textSize) }
    var spacingDraft by remember(lineSpacing) { mutableStateOf(lineSpacing) }
    var marginDraft by remember(editorMargin) { mutableStateOf(editorMargin) }

    var backupStatus by remember { mutableStateOf<String?>(null) }
    var pendingRestore by remember { mutableStateOf<String?>(null) }
    var showShortcuts by remember { mutableStateOf(false) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = NoveluneColors.Primary,
        unfocusedBorderColor = NoveluneColors.Outline,
        focusedContainerColor = NoveluneColors.Surface,
        unfocusedContainerColor = NoveluneColors.Surface,
        focusedTextColor = NoveluneColors.OnSurface,
        unfocusedTextColor = NoveluneColors.OnSurface,
        cursorColor = NoveluneColors.Primary
    )

    val backupExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            backupStatus = null
            val result = runCatching {
                val backup = withContext(Dispatchers.IO) { repository.exportBackup() }
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(backup.json.toByteArray(Charsets.UTF_8))
                    }
                }
                backup
            }
            if (result.isSuccess) repository.prefs.markBackupExported()
            backupStatus = result.fold(
                onSuccess = { b -> "Backed up ${b.books} books · ${b.chapters} chapters · ${b.bible} Bible entries" },
                onFailure = { "Backup failed — nothing was saved." }
            )
        }
    }

    val backupRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            backupStatus = null
            val text = runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
                }
            }.getOrNull()
            if (text == null) {
                backupStatus = "Couldn't read that file."
            } else {
                pendingRestore = text
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        importing = true
        importStatus = null
        importedBookId = null
        scope.launch {
            try {
                val text = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use {
                        it.readBytes().toString(Charsets.UTF_8)
                    }
                }
                val displayName = context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
                } ?: uri.lastPathSegment ?: "import.md"
                if (text == null) {
                    importStatus = "Couldn't read that file."
                } else {
                    val result = withContext(Dispatchers.IO) { repository.importBookMarkdown(displayName, text) }
                    if (result == null) {
                        importStatus = "Nothing to import — no chapters found in that file."
                    } else {
                        importedBookId = result.bookId
                        importStatus = "Imported “${result.title}” · ${result.chapterCount} " +
                            (if (result.chapterCount == 1) "chapter" else "chapters")
                    }
                }
            } catch (_: Exception) {
                importStatus = "Import failed — choose a Markdown or text file."
            } finally {
                importing = false
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        val bookId = pendingBook
        pendingBook = null
        if (uri == null || bookId == null) return@rememberLauncherForActivityResult
        val book = books.firstOrNull { it.id == bookId }
        scope.launch {
            try {
                val md = withContext(Dispatchers.IO) { repository.exportBookMarkdown(bookId) }
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(md.toByteArray(Charsets.UTF_8)) }
                }
                exportStatus = "Exported “${book?.title ?: "book"}” as Markdown"
            } catch (_: Exception) {
                exportStatus = "Export failed"
            }
        }
    }

    fun startExport(bookId: Long) {
        val book = books.firstOrNull { it.id == bookId } ?: return
        pendingBook = bookId
        exportStatus = null
        val safeName = book.title.replace(Regex("[^A-Za-z0-9 _-]"), "").trim().ifBlank { "book" }
        exportLauncher.launch("$safeName.md")
    }

    if (pendingRestore != null) {
        ConfirmDeleteDialog(
            title = "Restore backup?",
            message = "Books, chapters and Story Bible entries from the backup are added as new books alongside your current library — nothing is overwritten or deleted. Daily word counts merge by their highest value. Cover image files, plans, backlogs, chapter tags and word targets are not in backup files (photo covers fall back to their color cover if the image is missing).",
            confirmLabel = "Restore",
            isDestructive = false,
            onConfirm = {
                val text = pendingRestore
                pendingRestore = null
                if (text != null) {
                    scope.launch {
                        backupStatus = runCatching {
                            withContext(Dispatchers.IO) { repository.restoreBackup(text) }
                        }.fold(
                            onSuccess = { r -> "Restored ${r.books} books · ${r.chapters} chapters · ${r.bible} Bible entries" },
                            onFailure = { "Restore failed — that file doesn't look like a Novelune backup." }
                        )
                    }
                }
            },
            onDismiss = { pendingRestore = null }
        )
    }

    if (showShortcuts) {
        AlertDialog(
            onDismissRequest = { showShortcuts = false },
            containerColor = NoveluneColors.SurfaceContainer,
            title = {
                Text("Editor shortcuts", style = NoveluneTypography.titleLarge, color = NoveluneColors.OnSurface)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(
                        "Ctrl + B / I / U" to "Toggle bold, italic, underline text style",
                        "Ctrl + Z / Ctrl + Shift + Z" to "Undo / redo",
                        "Ctrl + Y" to "Redo",
                        "Ctrl + F" to "Find & replace in this chapter",
                        "Back" to "Close an open panel first, or exit focus mode",
                        "Grid handle" to "Open the tools drawer"
                    ).forEach { (keys, what) ->
                        Column {
                            Text(keys, style = NoveluneTypography.labelLarge, color = NoveluneColors.Primary)
                            Text(what, style = NoveluneTypography.bodySmall, color = NoveluneColors.TextSecondary)
                        }
                    }
                }
            },
            confirmButton = {
                PillButton(text = "Done", onClick = { showShortcuts = false }, height = 44.dp)
            }
        )
    }

    var penDraft by remember { mutableStateOf(penName) }
    var penFocused by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(penName) {
        if (!penFocused) penDraft = penName
    }
    val commitPenName: () -> Unit = {
        val clean = penDraft.trim().take(60)
        penDraft = clean
        if (clean != penName) viewModel.setPenName(clean)
    }

    var newGenre by remember { mutableStateOf("") }
    var genreError by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NoveluneColors.Background)
            .statusBarsPadding()
            .imePadding()
    ) {
        Column(modifier = Modifier.padding(horizontal = 24.dp).padding(top = 16.dp, bottom = 8.dp)) {
            Text(
                "Settings",
                style = NoveluneTypography.headlineLarge.copy(fontFamily = FontFamilyLiterata),
                color = NoveluneColors.OnBackground
            )
            Text(
                "Your desk, your habits, your pages.",
                style = NoveluneTypography.bodyMedium,
                color = NoveluneColors.TextSecondary,
                modifier = Modifier.padding(top = 2.dp)
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
        ) {
            Spacer(Modifier.height(12.dp))

            // Pen name — standalone OutlinedTextField, never nested inside a card
            SectionLabel("Pen name")
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = penDraft,
                onValueChange = {
                    if (it.length <= 60) penDraft = it
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { state ->
                        val wasFocused = penFocused
                        penFocused = state.isFocused
                        if (wasFocused && !state.isFocused) commitPenName()
                    },
                label = { Text("Name printed on your books", style = NoveluneTypography.bodySmall) },
                placeholder = { Text("Your pen name", style = NoveluneTypography.bodyMedium, color = NoveluneColors.TextDim) },
                singleLine = true,
                shape = NoveluneShapes.medium,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    commitPenName()
                    focusManager.clearFocus()
                }),
                colors = fieldColors
            )
            Text(
                "Saved when you tap Done or leave the field.",
                style = NoveluneTypography.bodySmall,
                color = NoveluneColors.TextDim,
                modifier = Modifier.padding(top = 6.dp)
            )

            Spacer(Modifier.height(20.dp))

            // Daily goal
            SectionLabel("Daily writing goal")
            Spacer(Modifier.height(8.dp))
            AppCard(modifier = Modifier.fillMaxWidth(), background = NoveluneColors.SurfaceContainer) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${java.text.NumberFormat.getIntegerInstance().format(dailyGoal)} words",
                                style = NoveluneTypography.headlineMedium.copy(fontFamily = FontFamilyLiterata),
                                color = NoveluneColors.OnSurface
                            )
                            Text("Each day, at your own pace", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextSecondary)
                        }
                        IconPill(
                            "Decrease goal by 100",
                            onClick = { viewModel.setDailyGoal((dailyGoal - 100).coerceAtLeast(100)) },
                            size = 44.dp,
                            colors = PillColors(NoveluneColors.SurfaceContainerHigh, NoveluneColors.OnSurface)
                        ) {
                            Box(modifier = Modifier.size(width = 14.dp, height = 2.dp).background(NoveluneColors.OnSurface, RoundedCornerShape(1.dp)))
                        }
                        Spacer(Modifier.width(8.dp))
                        IconPill(
                            "Increase goal by 100",
                            onClick = { viewModel.setDailyGoal((dailyGoal + 100).coerceAtMost(20_000)) },
                            size = 44.dp,
                            colors = PillColors(NoveluneColors.PrimaryContainer, NoveluneColors.OnPrimaryContainer)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = NoveluneColors.OnPrimaryContainer, modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(300, 500, 1000, 2000).forEach { goal ->
                            PillChip(
                                label = if (goal >= 1000) "${goal / 1000}k" else "$goal",
                                onClick = { viewModel.setDailyGoal(goal) },
                                selected = dailyGoal == goal,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // Appearance & privacy
            SectionLabel("Appearance & privacy")
            Spacer(Modifier.height(8.dp))
            AppCard(modifier = Modifier.fillMaxWidth(), background = NoveluneColors.SurfaceContainer) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Theme", style = NoveluneTypography.titleSmall, color = NoveluneColors.OnSurface)
                    Spacer(Modifier.height(8.dp))
                    SegmentedPillGroup(
                        options = listOf(
                            SegmentOption("system", "System"),
                            SegmentOption("dark", "Dark"),
                            SegmentOption("light", "Light")
                        ),
                        selected = themeMode,
                        onSelect = { key -> scope.launch { repository.prefs.setThemeMode(key) } },
                        modifier = Modifier.fillMaxWidth(),
                        height = 48.dp
                    )

                    Spacer(Modifier.height(14.dp))
                    SettingsSwitchRow(
                        title = "Pure black (AMOLED)",
                        subtitle = if (themeMode == "light") "Available in Dark theme" else "True-black desk background",
                        checked = amoled,
                        enabled = themeMode != "light",
                        onChange = { scope.launch { repository.prefs.setAmoled(it) } }
                    )
                    SettingsSwitchRow(
                        title = "Keep screen on",
                        subtitle = "Keep the page awake while you think",
                        checked = keepScreenOn,
                        enabled = true,
                        onChange = { scope.launch { repository.prefs.setKeepScreenOn(it) } }
                    )
                    SettingsSwitchRow(
                        title = "Privacy screen",
                        subtitle = "Block screenshots and hide app content in recents",
                        checked = privacyMode,
                        enabled = true,
                        onChange = { scope.launch { repository.prefs.setPrivacyMode(it) } }
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // Editor typography sliders with live Literata preview
            SectionLabel("Page & typography")
            Spacer(Modifier.height(8.dp))
            AppCard(modifier = Modifier.fillMaxWidth(), background = NoveluneColors.SurfaceContainer) {
                Column(modifier = Modifier.padding(18.dp)) {
                    // Live preview sheet in Literata
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(NoveluneColors.Surface)
                            .padding(vertical = 14.dp, horizontal = (marginDraft / 2f).coerceIn(4f, 24f).dp)
                    ) {
                        Text(
                            "The moon rose over the ink-dark harbor.",
                            style = NoveluneTypography.bodyLarge.copy(
                                fontFamily = FontFamilyLiterata,
                                fontSize = sizeDraft.sp,
                                lineHeight = (sizeDraft * spacingDraft).sp
                            ),
                            color = NoveluneColors.OnSurface
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Text size", style = NoveluneTypography.bodyMedium, color = NoveluneColors.TextSecondary, modifier = Modifier.weight(1f))
                        Text("${sizeDraft.toInt()} sp", style = NoveluneTypography.labelLarge, color = NoveluneColors.OnSurface)
                    }
                    Slider(
                        value = sizeDraft,
                        onValueChange = { sizeDraft = it },
                        onValueChangeFinished = { scope.launch { repository.prefs.setEditorTextSize(sizeDraft) } },
                        valueRange = 12f..28f,
                        steps = 15,
                        colors = sliderColors()
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Line spacing", style = NoveluneTypography.bodyMedium, color = NoveluneColors.TextSecondary, modifier = Modifier.weight(1f))
                        Text("%.2f".format(spacingDraft), style = NoveluneTypography.labelLarge, color = NoveluneColors.OnSurface)
                    }
                    Slider(
                        value = spacingDraft,
                        onValueChange = { spacingDraft = it },
                        onValueChangeFinished = { scope.launch { repository.prefs.setEditorLineSpacing(spacingDraft) } },
                        valueRange = 1.2f..2.8f,
                        colors = sliderColors()
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Page margins", style = NoveluneTypography.bodyMedium, color = NoveluneColors.TextSecondary, modifier = Modifier.weight(1f))
                        Text("${marginDraft.toInt()} dp", style = NoveluneTypography.labelLarge, color = NoveluneColors.OnSurface)
                    }
                    Slider(
                        value = marginDraft,
                        onValueChange = { marginDraft = it },
                        onValueChangeFinished = { scope.launch { repository.prefs.setEditorMargin(marginDraft) } },
                        valueRange = 8f..48f,
                        steps = 39,
                        colors = sliderColors()
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // Backup & restore
            SectionLabel("Backup & restore")
            Spacer(Modifier.height(8.dp))
            AppCard(modifier = Modifier.fillMaxWidth(), background = NoveluneColors.SurfaceContainer) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(50)).background(NoveluneColors.PrimaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, tint = NoveluneColors.OnPrimaryContainer, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Full backup", style = NoveluneTypography.titleSmall, color = NoveluneColors.OnSurface)
                            Text("Books, chapters, Story Bible and word counts in one .json file", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextSecondary)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PillButton(
                            text = "Export backup",
                            onClick = {
                                backupStatus = null
                                backupExportLauncher.launch("novelune-backup.json")
                            },
                            variant = PillVariant.Outlined,
                            height = 46.dp,
                            modifier = Modifier.weight(1f),
                            leadingIcon = { Icon(Icons.Rounded.FileUpload, contentDescription = null, tint = NoveluneColors.Primary, modifier = Modifier.size(18.dp)) }
                        )
                        PillButton(
                            text = "Restore",
                            onClick = {
                                backupStatus = null
                                backupRestoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            variant = PillVariant.Outlined,
                            height = 46.dp,
                            modifier = Modifier.weight(1f),
                            leadingIcon = { Icon(Icons.Rounded.Restore, contentDescription = null, tint = NoveluneColors.Primary, modifier = Modifier.size(18.dp)) }
                        )
                    }
                    if (backupStatus != null) {
                        Text(
                            backupStatus!!,
                            style = NoveluneTypography.bodySmall,
                            color = NoveluneColors.Primary,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // Import & export Markdown
            SectionLabel("Markdown")
            Spacer(Modifier.height(8.dp))
            AppCard(modifier = Modifier.fillMaxWidth(), background = NoveluneColors.SurfaceContainer) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        "Import a .md file as a new book (each # heading becomes a chapter), or export a book as Markdown.",
                        style = NoveluneTypography.bodySmall,
                        color = NoveluneColors.TextSecondary
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PillButton(
                            text = if (importing) "Importing…" else "Import",
                            onClick = { importLauncher.launch(arrayOf("text/markdown", "text/plain", "*/*")) },
                            enabled = !importing,
                            variant = PillVariant.Outlined,
                            height = 46.dp,
                            modifier = Modifier.weight(1f),
                            leadingIcon = { Icon(Icons.Rounded.FileDownload, contentDescription = null, tint = NoveluneColors.Primary, modifier = Modifier.size(18.dp)) }
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            PillButton(
                                text = "Export",
                                onClick = { showExportBookMenu = !showExportBookMenu },
                                enabled = books.isNotEmpty(),
                                variant = PillVariant.Outlined,
                                height = 46.dp,
                                modifier = Modifier.fillMaxWidth(),
                                leadingIcon = { Icon(Icons.Rounded.FileUpload, contentDescription = null, tint = NoveluneColors.Primary, modifier = Modifier.size(18.dp)) }
                            )
                            DropdownMenu(
                                expanded = showExportBookMenu,
                                onDismissRequest = { showExportBookMenu = false }
                            ) {
                                books.forEach { b ->
                                    DropdownMenuItem(
                                        text = { Text(b.title, style = NoveluneTypography.bodyMedium, color = NoveluneColors.OnSurface, maxLines = 1) },
                                        onClick = {
                                            showExportBookMenu = false
                                            startExport(b.id)
                                        }
                                    )
                                }
                            }
                        }
                    }
                    if (books.isEmpty()) {
                        Text("Create a book first to export it.", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextDim, modifier = Modifier.padding(top = 8.dp))
                    }
                    if (exportStatus != null) {
                        Text(exportStatus!!, style = NoveluneTypography.bodySmall, color = NoveluneColors.Primary, modifier = Modifier.padding(top = 10.dp))
                    }
                    if (importStatus != null) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 10.dp)) {
                            Text(
                                importStatus!!,
                                style = NoveluneTypography.bodySmall,
                                color = NoveluneColors.Primary,
                                modifier = Modifier.weight(1f)
                            )
                            val openId = importedBookId
                            if (openId != null) {
                                Spacer(Modifier.width(8.dp))
                                PillButton(
                                    text = "Open",
                                    onClick = {
                                        importedBookId = null
                                        onOpenBook(openId)
                                    },
                                    variant = PillVariant.Ghost,
                                    height = 38.dp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // Custom genres
            SectionLabel("Custom genres")
            Spacer(Modifier.height(8.dp))
            AppCard(modifier = Modifier.fillMaxWidth(), background = NoveluneColors.SurfaceContainer) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newGenre,
                            onValueChange = {
                                if (it.length <= 28) {
                                    newGenre = it
                                    genreError = false
                                }
                            },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("e.g. Cozy", style = NoveluneTypography.bodyMedium, color = NoveluneColors.TextDim) },
                            singleLine = true,
                            shape = NoveluneShapes.medium,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = {
                                scope.launch {
                                    val clean = repository.prefs.addCustomGenre(newGenre)
                                    if (clean != null) {
                                        newGenre = ""
                                        genreError = false
                                    } else {
                                        genreError = true
                                    }
                                }
                            }),
                            colors = fieldColors
                        )
                        PillButton(
                            text = "Add",
                            onClick = {
                                scope.launch {
                                    val clean = repository.prefs.addCustomGenre(newGenre)
                                    if (clean != null) {
                                        newGenre = ""
                                        genreError = false
                                    } else {
                                        genreError = true
                                    }
                                }
                            },
                            enabled = newGenre.isNotBlank(),
                            height = 48.dp,
                            leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, tint = NoveluneColors.OnPrimary, modifier = Modifier.size(18.dp)) }
                        )
                    }
                    if (genreError) {
                        Text("Already in your list or too long (max 28 characters).", style = NoveluneTypography.bodySmall, color = NoveluneColors.DangerContent, modifier = Modifier.padding(top = 8.dp))
                    }
                    if (customGenres.isEmpty()) {
                        Text("Built-in genres are always available — add your own labels here.", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextDim, modifier = Modifier.padding(top = 10.dp))
                    }
                    customGenres.forEach { name ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(name, style = NoveluneTypography.bodyMedium, color = NoveluneColors.OnSurface, modifier = Modifier.weight(1f))
                            IconButton(onClick = { scope.launch { repository.prefs.removeCustomGenre(name) } }, modifier = Modifier.size(44.dp)) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Remove $name from genre picker", tint = NoveluneColors.TextSecondary, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                    if (customGenres.isNotEmpty()) {
                        Text(
                            "Books already using a custom genre keep their genre label.",
                            style = NoveluneTypography.bodySmall,
                            color = NoveluneColors.TextDim,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // Keyboard shortcuts
            SectionLabel("Keyboard shortcuts")
            Spacer(Modifier.height(8.dp))
            AppCard(modifier = Modifier.fillMaxWidth(), background = NoveluneColors.SurfaceContainer, onClick = { showShortcuts = true }) {
                Row(modifier = Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(50)).background(NoveluneColors.PrimaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Keyboard, contentDescription = null, tint = NoveluneColors.OnPrimaryContainer, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Editor shortcuts", style = NoveluneTypography.titleSmall, color = NoveluneColors.OnSurface)
                        Text("Formatting, undo/redo, find — quick reference", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextSecondary)
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = NoveluneColors.TextDim, modifier = Modifier.size(20.dp))
                }
            }

            Spacer(Modifier.height(20.dp))

            // About — quiet colophon card with moon emblem
            SectionLabel("About")
            Spacer(Modifier.height(8.dp))
            AppCard(modifier = Modifier.fillMaxWidth(), background = NoveluneColors.SurfaceContainer) {
                Row(modifier = Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(46.dp).clip(RoundedCornerShape(50)).background(NoveluneColors.PrimaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "N",
                            style = NoveluneTypography.headlineMedium.copy(fontFamily = FontFamilyLiterata, fontWeight = FontWeight.Medium, color = NoveluneColors.OnPrimaryContainer)
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("Novelune", style = NoveluneTypography.titleLarge.copy(fontFamily = FontFamilyLiterata), color = NoveluneColors.OnSurface)
                        Text("New moon, new story.", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextSecondary)
                        Text("Fully offline. No accounts.", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextDim)
                    }
                }
            }

            Spacer(Modifier.height(40.dp))
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .pressClickable(onClickLabel = title, enabled = enabled, onClick = { onChange(!checked) }),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = NoveluneTypography.titleSmall, color = if (enabled) NoveluneColors.OnSurface else NoveluneColors.TextDim)
            Text(subtitle, style = NoveluneTypography.bodySmall, color = NoveluneColors.TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = NoveluneColors.OnPrimary,
                checkedTrackColor = NoveluneColors.Primary,
                uncheckedThumbColor = NoveluneColors.TextSecondary,
                uncheckedTrackColor = NoveluneColors.SurfaceContainerHigh,
                uncheckedBorderColor = NoveluneColors.Outline
            )
        )
    }
}

@Composable
private fun sliderColors() = SliderDefaults.colors(
    thumbColor = NoveluneColors.Primary,
    activeTrackColor = NoveluneColors.Primary,
    inactiveTrackColor = NoveluneColors.SurfaceContainerHighest
)
