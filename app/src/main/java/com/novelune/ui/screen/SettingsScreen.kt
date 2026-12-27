package com.novelune.ui.screen

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import android.provider.OpenableColumns
import androidx.compose.ui.unit.sp
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.helpers.EpubBuilder
import com.novelune.ui.components.PillVariant
import com.novelune.ui.components.PillColors
import com.novelune.ui.components.ConfirmDeleteDialog
import com.novelune.ui.components.AppCard
import com.novelune.ui.components.PageBackground
import com.novelune.ui.components.PageHeader
import com.novelune.ui.components.SectionLabel
import com.novelune.ui.components.PillButton
import com.novelune.ui.components.PillChip
import com.novelune.ui.components.IconPill
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import com.novelune.ui.theme.NoveluneShapes
import com.novelune.ui.viewmodel.AppViewModelFactory
import com.novelune.ui.viewmodel.SettingsViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Settings — pen name, daily goal stepper, export, import, about. */
@Composable
fun SettingsScreen(
    repository: NoveluneRepository,
    onOpenBook: (Long) -> Unit
) {
    val context = LocalContext.current
    val viewModel: SettingsViewModel = viewModel(
        factory = androidx.compose.runtime.remember(repository) { AppViewModelFactory(repository) }
    )
    val penName by viewModel.penName.collectAsState()
    val dailyGoal by viewModel.dailyGoal.collectAsState()
    val books by repository.books().collectAsState(initial = emptyList())

    val scope = rememberCoroutineScope()
    var exportStatus by remember { mutableStateOf<String?>(null) }
    var exporting by remember { mutableStateOf<Long?>(null) }
    var pendingBook by remember { mutableStateOf<Long?>(null) }

    var importing by remember { mutableStateOf(false) }
    var importStatus by remember { mutableStateOf<String?>(null) }
    var importedBookId by remember { mutableStateOf<Long?>(null) }

    val customGenres by repository.prefs.customGenres.collectAsState(initial = emptyList())
    val themeMode by repository.prefs.themeMode.collectAsState(initial = "system")
    val amoled by repository.prefs.amoled.collectAsState(initial = false)
    val keepScreenOn by repository.prefs.keepScreenOn.collectAsState(initial = false)
    val privacyMode by repository.prefs.privacyMode.collectAsState(initial = false)
    var backupStatus by remember { mutableStateOf<String?>(null) }
    var pendingRestore by remember { mutableStateOf<String?>(null) }
    var showShortcuts by remember { mutableStateOf(false) }

    val backupExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            backupStatus = null
            val result = runCatching {
                val backup = repository.exportBackup()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(backup.json.toByteArray(Charsets.UTF_8))
                }
                backup
            }
            if (result.isSuccess) repository.prefs.markBackupExported()
            backupStatus = result.fold(
                onSuccess = { b -> "Backed up ${b.books} books · ${b.chapters} chapters · ${b.bible} bible entries" },
                onFailure = { "Backup failed" }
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
                context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
            }.getOrNull()
            if (text == null) {
                backupStatus = "Couldn't read that file."
            } else {
                pendingRestore = text
            }
        }
    }

    if (pendingRestore != null) {
        ConfirmDeleteDialog(
            title = "Restore backup?",
            message = "Books and chapters from the backup are added alongside your current library — nothing is deleted. Continue?",
            confirmLabel = "Restore",
            onConfirm = {
                val text = pendingRestore
                pendingRestore = null
                if (text != null) {
                    scope.launch {
                        backupStatus = runCatching { repository.restoreBackup(text) }.fold(
                            onSuccess = { r -> "Restored ${r.books} books · ${r.chapters} chapters · ${r.bible} bible entries" },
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
            title = { Text("Editor shortcuts", style = NoveluneTypography.titleLarge, color = NoveluneColors.OnBackground) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(
                        "Ctrl + B / I / U" to "Bold, italic, underline",
                        "Ctrl + Z" to "Undo (Ctrl + Shift + Z redoes)",
                        "Ctrl + Y" to "Redo",
                        "Ctrl + F" to "Find & replace in this chapter",
                        "Esc" to "Close the open panel or sheet",
                        "Grid button" to "Open the full tools drawer"
                    ).forEach { (keys, what) ->
                        Column {
                            Text(keys, style = NoveluneTypography.labelLarge, color = NoveluneColors.Primary)
                            Text(what, style = NoveluneTypography.bodySmall, color = NoveluneColors.TextSecondary)
                        }
                    }
                }
            },
            confirmButton = {
                PillButton(
                    text = "Done",
                    onClick = { showShortcuts = false },
                    height = 42.dp
                )
            }
        )
    }
    var newGenre by remember { mutableStateOf("") }
    var genreError by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        importing = true
        importStatus = null
        importedBookId = null
        scope.launch {
            try {
                val text = context.contentResolver.openInputStream(uri)?.use {
                    it.readBytes().toString(Charsets.UTF_8)
                }
                val displayName = context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
                } ?: uri.lastPathSegment ?: "import.md"
                if (text == null) {
                    importStatus = "Couldn't read that file."
                } else {
                    val result = repository.importBookMarkdown(displayName, text)
                    if (result == null) {
                        importStatus = "Nothing to import — no chapters found in that file."
                    } else {
                        importedBookId = result.bookId
                        importStatus = "Imported “${result.title}” · ${result.chapterCount} " +
                            (if (result.chapterCount == 1) "chapter" else "chapters")
                    }
                }
            } catch (e: Exception) {
                importStatus = "Import failed."
            } finally {
                importing = false
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        if (uri == null) { pendingBook = null; return@rememberLauncherForActivityResult }
        val bookId = pendingBook ?: return@rememberLauncherForActivityResult
        val book = books.firstOrNull { it.id == bookId }
        exporting = bookId
        scope.launch {
            try {
                val md = repository.exportBookMarkdown(bookId)
                val out = context.contentResolver.openOutputStream(uri)
                out?.use { it.write(md.toByteArray(Charsets.UTF_8)) }
                exportStatus = "Exported “${book?.title ?: "book"}” as Markdown"
            } catch (e: Exception) {
                exportStatus = "Export failed"
            } finally {
                exporting = null
                pendingBook = null
            }
        }
    }

    fun exportBook(bookId: Long) {
        val book = books.firstOrNull { it.id == bookId } ?: return
        pendingBook = bookId
        exportStatus = null
        exportLauncher.launch("${book.title.ifBlank { "book" }}.md")
    }

    // EPUB export — a self-contained e-reader file per book
    var epubStatus by remember { mutableStateOf<String?>(null) }
    var epubBook by remember { mutableStateOf<Long?>(null) }
    var epubBusy by remember { mutableStateOf<Long?>(null) }
    val epubLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/epub+zip")
    ) { uri ->
        val bookId = epubBook
        epubBook = null
        if (uri == null || bookId == null) return@rememberLauncherForActivityResult
        epubBusy = bookId
        epubStatus = null
        scope.launch {
            try {
                val book = repository.book(bookId).first()
                if (book == null) {
                    epubStatus = "That book is gone."
                } else {
                    val chapters = repository.chapters(bookId).first().sortedBy { it.sortOrder }
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        EpubBuilder.write(out, book, chapters)
                    }
                    epubStatus = "Exported “${book.title}” as EPUB · ${chapters.size} " +
                        (if (chapters.size == 1) "chapter" else "chapters")
                }
            } catch (e: Exception) {
                epubStatus = "EPUB export failed"
            } finally {
                epubBusy = null
            }
        }
    }

    fun exportEpub(bookId: Long) {
        val book = books.firstOrNull { it.id == bookId } ?: return
        epubBook = bookId
        epubStatus = null
        epubLauncher.launch(EpubBuilder.fileName(book))
    }

    PageBackground(glowHeight = 420.dp) {
    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        PageHeader(
            eyebrow = "Preferences",
            title = "Settings",
            subtitle = "Make Novelune yours.",
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(top = 12.dp)
        )

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 22.dp)
        ) {
            Spacer(Modifier.height(16.dp))

            // pen name
            SectionLabel("Pen name")
            Spacer(Modifier.height(8.dp))
            AppCard(modifier = Modifier.fillMaxWidth(), background = NoveluneColors.Surface) {
                OutlinedTextField(
                    value = penName,
                    onValueChange = { viewModel.setPenName(it) },
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    placeholder = { Text("Your pen name", style = NoveluneTypography.bodyMedium, color = NoveluneColors.TextDim) },
                    singleLine = true,
                    shape = NoveluneShapes.small,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NoveluneColors.Primary,
                        unfocusedBorderColor = NoveluneColors.Outline,
                        focusedContainerColor = NoveluneColors.SurfaceContainer,
                        unfocusedContainerColor = NoveluneColors.SurfaceContainer,
                        focusedTextColor = NoveluneColors.OnBackground,
                        unfocusedTextColor = NoveluneColors.OnBackground
                    )
                )
            }

            Spacer(Modifier.height(16.dp))

            // daily goal
            SectionLabel("Daily goal")
            Spacer(Modifier.height(8.dp))
            AppCard(modifier = Modifier.fillMaxWidth(), background = NoveluneColors.Surface) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconPill("Decrease", onClick = { viewModel.setDailyGoal(dailyGoal - 100) }, size = 44.dp, shape = RoundedCornerShape(100.dp)) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = NoveluneColors.Primary)
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$dailyGoal", style = NoveluneTypography.headlineLarge.copy(fontSize = 28.sp), color = NoveluneColors.OnBackground)
                        Text("words per day", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextSecondary)
                    }
                    IconPill("Increase", onClick = { viewModel.setDailyGoal(dailyGoal + 100) }, size = 44.dp, shape = RoundedCornerShape(100.dp)) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = NoveluneColors.Primary)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // appearance — theme + AMOLED
            SectionLabel("Appearance")
            Spacer(Modifier.height(8.dp))
            AppCard(modifier = Modifier.fillMaxWidth(), background = NoveluneColors.Surface) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Theme", style = NoveluneTypography.bodyMedium, color = NoveluneColors.TextSecondary)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "System" to "system",
                            "Dark" to "dark",
                            "Light" to "light"
                        ).forEach { (label, mode) ->
                            PillChip(
                                label = label,
                                onClick = { scope.launch { repository.prefs.setThemeMode(mode) } },
                                selected = themeMode == mode,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("AMOLED black", style = NoveluneTypography.bodyMedium, color = NoveluneColors.OnBackground)
                            Text(
                                "True-black background in dark mode",
                                style = NoveluneTypography.bodySmall,
                                color = NoveluneColors.TextDim
                            )
                        }
                        Switch(
                            checked = amoled,
                            onCheckedChange = { v -> scope.launch { repository.prefs.setAmoled(v) } },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = NoveluneColors.OnPrimary,
                                checkedTrackColor = NoveluneColors.Primary,
                                checkedBorderColor = NoveluneColors.Primary,
                                uncheckedThumbColor = NoveluneColors.TextSecondary,
                                uncheckedTrackColor = NoveluneColors.SurfaceContainerHigh,
                                uncheckedBorderColor = NoveluneColors.Outline
                            )
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Keep screen awake", style = NoveluneTypography.bodyMedium, color = NoveluneColors.OnBackground)
                            Text(
                                "Screen stays on while Novelune is open",
                                style = NoveluneTypography.bodySmall,
                                color = NoveluneColors.TextDim
                            )
                        }
                        Switch(
                            checked = keepScreenOn,
                            onCheckedChange = { v -> scope.launch { repository.prefs.setKeepScreenOn(v) } },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = NoveluneColors.OnPrimary,
                                checkedTrackColor = NoveluneColors.Primary,
                                checkedBorderColor = NoveluneColors.Primary,
                                uncheckedThumbColor = NoveluneColors.TextSecondary,
                                uncheckedTrackColor = NoveluneColors.SurfaceContainerHigh,
                                uncheckedBorderColor = NoveluneColors.Outline
                            )
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Privacy mode", style = NoveluneTypography.bodyMedium, color = NoveluneColors.OnBackground)
                            Text(
                                "Block screenshots and app-switcher previews",
                                style = NoveluneTypography.bodySmall,
                                color = NoveluneColors.TextDim
                            )
                        }
                        Switch(
                            checked = privacyMode,
                            onCheckedChange = { v -> scope.launch { repository.prefs.setPrivacyMode(v) } },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = NoveluneColors.OnPrimary,
                                checkedTrackColor = NoveluneColors.Primary,
                                checkedBorderColor = NoveluneColors.Primary,
                                uncheckedThumbColor = NoveluneColors.TextSecondary,
                                uncheckedTrackColor = NoveluneColors.SurfaceContainerHigh,
                                uncheckedBorderColor = NoveluneColors.Outline
                            )
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // export — one .md file per book
            SectionLabel("Export")
            Spacer(Modifier.height(8.dp))
            AppCard(modifier = Modifier.fillMaxWidth(), background = NoveluneColors.Surface) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(46.dp).clip(RoundedCornerShape(100.dp)).background(NoveluneColors.PrimaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.FileDownload, contentDescription = null, tint = NoveluneColors.OnPrimaryContainer, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Export to Markdown", style = NoveluneTypography.titleSmall, color = NoveluneColors.OnBackground)
                            Text("Save each book as a .md file", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextSecondary)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    if (books.isEmpty()) {
                        Text("No books yet — create one first.", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextDim)
                    } else {
                        books.forEach { book ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clickable(onClickLabel = "Export ${book.title}") { exportBook(book.id) }
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(book.title, style = NoveluneTypography.bodyMedium, color = NoveluneColors.OnBackground, modifier = Modifier.weight(1f), maxLines = 1)
                                Text(
                                    if (exporting == book.id) "Exporting…" else "Export",
                                    style = NoveluneTypography.labelMedium,
                                    color = if (exporting == book.id) NoveluneColors.TextDim else NoveluneColors.Primary
                                )
                            }
                        }
                    }
                    if (exportStatus != null) {
                        Text(exportStatus!!, style = NoveluneTypography.bodySmall, color = NoveluneColors.Tertiary, modifier = Modifier.padding(top = 8.dp))
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // EPUB — one e-reader file per book
            AppCard(modifier = Modifier.fillMaxWidth(), background = NoveluneColors.Surface) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(46.dp).clip(RoundedCornerShape(100.dp)).background(NoveluneColors.PrimaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = NoveluneColors.OnPrimaryContainer, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Export to EPUB", style = NoveluneTypography.titleSmall, color = NoveluneColors.OnBackground)
                            Text("Read your book on any e-reader", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextSecondary)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    if (books.isEmpty()) {
                        Text("No books yet — create one first.", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextDim)
                    } else {
                        books.forEach { book ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clickable(onClickLabel = "Export ${book.title} as EPUB") { exportEpub(book.id) }
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(book.title, style = NoveluneTypography.bodyMedium, color = NoveluneColors.OnBackground, modifier = Modifier.weight(1f), maxLines = 1)
                                Text(
                                    if (epubBusy == book.id) "Exporting…" else "EPUB",
                                    style = NoveluneTypography.labelMedium,
                                    color = if (epubBusy == book.id) NoveluneColors.TextDim else NoveluneColors.Primary
                                )
                            }
                        }
                    }
                    if (epubStatus != null) {
                        Text(epubStatus!!, style = NoveluneTypography.bodySmall, color = NoveluneColors.Tertiary, modifier = Modifier.padding(top = 8.dp))
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // import — bring a .md file in as a new book
            SectionLabel("Import")
            Spacer(Modifier.height(8.dp))
            AppCard(
                modifier = Modifier.fillMaxWidth(),
                background = NoveluneColors.Surface,
                onClick = {
                    if (!importing) {
                        importStatus = null
                        importedBookId = null
                        importLauncher.launch(arrayOf("text/markdown", "text/plain", "*/*"))
                    }
                }
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(46.dp).clip(RoundedCornerShape(100.dp)).background(NoveluneColors.PrimaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.FileUpload, contentDescription = null, tint = NoveluneColors.OnPrimaryContainer, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Import from Markdown", style = NoveluneTypography.titleSmall, color = NoveluneColors.OnBackground)
                            Text("Bring a .md file in as a new book", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextSecondary)
                        }
                        Text(
                            if (importing) "Importing…" else "Choose file",
                            style = NoveluneTypography.labelMedium,
                            color = if (importing) NoveluneColors.TextDim else NoveluneColors.Primary
                        )
                    }
                    if (importStatus != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                importStatus!!,
                                style = NoveluneTypography.bodySmall,
                                color = NoveluneColors.Tertiary,
                                modifier = Modifier.weight(1f)
                            )
                            if (importedBookId != null) {
                                Text(
                                    "Open book →",
                                    style = NoveluneTypography.labelLarge,
                                    color = NoveluneColors.Primary,
                                    modifier = Modifier
                                        .clickable(onClickLabel = "Open imported book") { onOpenBook(importedBookId!!) }
                                        .padding(start = 10.dp, top = 6.dp, bottom = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Spacer(Modifier.height(16.dp))

            // backup — the whole library as one .json file
            SectionLabel("Backup")
            Spacer(Modifier.height(8.dp))
            AppCard(modifier = Modifier.fillMaxWidth(), background = NoveluneColors.Surface) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(46.dp).clip(RoundedCornerShape(100.dp)).background(NoveluneColors.PrimaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, tint = NoveluneColors.OnPrimaryContainer, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Full backup", style = NoveluneTypography.titleSmall, color = NoveluneColors.OnBackground)
                            Text("Books, chapters, Story Bible and stats in one .json file", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextSecondary)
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
                            colors = PillColors.ghost(),
                            height = 44.dp,
                            modifier = Modifier.weight(1f)
                        )
                        PillButton(
                            text = "Restore",
                            onClick = {
                                backupStatus = null
                                backupRestoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            variant = PillVariant.Outlined,
                            colors = PillColors.ghost(),
                            height = 44.dp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (backupStatus != null) {
                        Text(backupStatus!!, style = NoveluneTypography.bodySmall, color = NoveluneColors.Tertiary, modifier = Modifier.padding(top = 8.dp))
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // keyboard shortcuts cheat sheet
            SectionLabel("Keyboard shortcuts")
            Spacer(Modifier.height(8.dp))
            AppCard(modifier = Modifier.fillMaxWidth(), background = NoveluneColors.Surface, onClick = { showShortcuts = true }) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(46.dp).clip(RoundedCornerShape(100.dp)).background(NoveluneColors.PrimaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Keyboard, contentDescription = null, tint = NoveluneColors.OnPrimaryContainer, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Editor shortcuts", style = NoveluneTypography.titleSmall, color = NoveluneColors.OnBackground)
                        Text("Formatting, undo/redo, find — the quick reference", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextSecondary)
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = NoveluneColors.TextDim, modifier = Modifier.size(20.dp))
                }
            }

            // custom genres — user-defined labels available in every genre picker
            SectionLabel("Custom genres")
            Spacer(Modifier.height(8.dp))
            AppCard(modifier = Modifier.fillMaxWidth(), background = NoveluneColors.Surface) {
                Column(modifier = Modifier.padding(16.dp)) {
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
                            placeholder = {
                                Text(
                                    "e.g. Cozy, Dark academia",
                                    style = NoveluneTypography.bodyMedium,
                                    color = NoveluneColors.TextDim
                                )
                            },
                            singleLine = true,
                            shape = NoveluneShapes.small,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NoveluneColors.Primary,
                                unfocusedBorderColor = NoveluneColors.Outline,
                                focusedContainerColor = NoveluneColors.SurfaceContainer,
                                unfocusedContainerColor = NoveluneColors.SurfaceContainer,
                                focusedTextColor = NoveluneColors.OnBackground,
                                unfocusedTextColor = NoveluneColors.OnBackground,
                                cursorColor = NoveluneColors.Primary
                            )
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
                            height = 48.dp
                        )
                    }
                    if (genreError) {
                        Text(
                            "Couldn't add that — already exists or invalid.",
                            style = NoveluneTypography.bodySmall,
                            color = NoveluneColors.Tertiary,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    if (customGenres.isEmpty()) {
                        Text(
                            "Built-in genres are always available — add your own labels here.",
                            style = NoveluneTypography.bodySmall,
                            color = NoveluneColors.TextDim,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                    }
                    customGenres.forEach { name ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                name,
                                style = NoveluneTypography.bodyMedium,
                                color = NoveluneColors.OnBackground,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { scope.launch { repository.prefs.removeCustomGenre(name) } },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "Remove $name",
                                    tint = NoveluneColors.TextDim,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // about
            SectionLabel("About")
            Spacer(Modifier.height(8.dp))
            AppCard(modifier = Modifier.fillMaxWidth(), background = NoveluneColors.Surface) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(46.dp).clip(RoundedCornerShape(100.dp)).background(NoveluneColors.Tertiary.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = NoveluneColors.Tertiary, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("Novelune", style = NoveluneTypography.titleSmall, color = NoveluneColors.OnBackground)
                        Text("New moon, new story.", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextSecondary)
                        Text("Fully offline. No accounts.", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextDim)
                    }
                }
            }

            Spacer(Modifier.height(48.dp))
        }
    }
    }
}
