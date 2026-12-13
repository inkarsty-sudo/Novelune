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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.helpers.friendlyDate
import com.novelune.ui.components.AppCard
import com.novelune.ui.components.PillChip
import com.novelune.ui.components.SectionLabel
import com.novelune.ui.components.PillButton
import com.novelune.ui.components.IconPill
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import com.novelune.ui.viewmodel.AppViewModelFactory
import com.novelune.ui.viewmodel.SettingsViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch

/** Settings — pen name, daily goal stepper, language, export, about. */
@Composable
fun SettingsScreen(
    repository: NoveluneRepository
) {
    val context = LocalContext.current
    val viewModel: SettingsViewModel = viewModel(
        factory = androidx.compose.runtime.remember(repository) { AppViewModelFactory(repository) }
    )
    val penName by viewModel.penName.collectAsState()
    val dailyGoal by viewModel.dailyGoal.collectAsState()
    val language by viewModel.language.collectAsState()
    val books by repository.books().collectAsState(initial = emptyList())

    val scope = rememberCoroutineScope()
    var exportStatus by remember { mutableStateOf<String?>(null) }
    var exporting by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        exporting = true
        scope.launch {
            try {
                val bookId = books.firstOrNull()?.id ?: return@launch
                val md = repository.exportBookMarkdown(bookId)
                val out = context.contentResolver.openOutputStream(uri)
                out?.use { it.write(md.toByteArray(Charsets.UTF_8)) }
                exportStatus = "Exported successfully"
            } catch (e: Exception) {
                exportStatus = "Export failed"
            } finally {
                exporting = false
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(NoveluneColors.Background)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 22.dp).padding(top = 56.dp)
        ) {
            Text("Settings", style = NoveluneTypography.headlineLarge, color = NoveluneColors.OnBackground)
            Text("Make Novelune yours.", style = NoveluneTypography.bodyMedium, color = NoveluneColors.TextSecondary, modifier = Modifier.padding(top = 2.dp))
        }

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
                    shape = RoundedCornerShape(16.dp),
                    colors = TextFieldDefaults.colors(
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

            // language
            SectionLabel("Language")
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillChip("English", onClick = { viewModel.setLanguage("en") }, selected = language == "en")
                PillChip("Français", onClick = { viewModel.setLanguage("fr") }, selected = language == "fr")
            }

            Spacer(Modifier.height(16.dp))

            // export
            SectionLabel("Export")
            Spacer(Modifier.height(8.dp))
            AppCard(modifier = Modifier.fillMaxWidth(), background = NoveluneColors.Surface) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(46.dp).clip(RoundedCornerShape(100.dp)).background(NoveluneColors.PrimaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Description, contentDescription = null, tint = NoveluneColors.OnPrimaryContainer, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Export to Markdown", style = NoveluneTypography.titleSmall, color = NoveluneColors.OnBackground)
                            Text("Save the first book as .md", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextSecondary)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    PillButton(
                        text = if (exporting) "Exporting…" else "Export",
                        onClick = { exportLauncher.launch("novelune-export.md") },
                        variant = com.novelune.ui.components.PillVariant.Secondary,
                        height = 46.dp
                    )
                    if (exportStatus != null) {
                        Text(exportStatus!!, style = NoveluneTypography.bodySmall, color = NoveluneColors.Tertiary, modifier = Modifier.padding(top = 8.dp))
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
                        Text("New moon, new story — Beta 1.0.0", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextSecondary)
                        Text("Fully offline. No accounts.", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextDim)
                    }
                }
            }

            Spacer(Modifier.height(48.dp))
        }
    }
}
