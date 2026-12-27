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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.DeleteOutline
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novelune.data.repository.NoveluneRepository
import com.novelune.domain.helpers.timeLabel
import com.novelune.domain.model.Chapter
import com.novelune.domain.model.ChapterVersion
import com.novelune.domain.model.VersionLimits
import com.novelune.domain.model.VersionReason
import com.novelune.ui.components.AppCard
import com.novelune.ui.components.PillButton
import com.novelune.ui.components.PillColors
import com.novelune.ui.components.PillVariant
import com.novelune.ui.components.SectionLabel
import com.novelune.ui.components.StaggeredReveal
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneShapes
import com.novelune.ui.theme.NoveluneTypography
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Versions panel — a timeline of full-text snapshots for the active chapter.
 * Autosaves write one every few minutes; the writer can also stamp a manual
 * snapshot before a big rewrite and roll back to any of them in one tap.
 */
@Composable
fun VersionsPanel(
    repository: NoveluneRepository,
    chapter: Chapter?,
    liveContent: String,
    liveWords: Int,
    onRestored: (String) -> Unit
) {
    if (chapter == null) {
        Text(
            "Open a chapter to see its snapshots.",
            style = NoveluneTypography.bodyMedium,
            color = NoveluneColors.TextSecondary
        )
        return
    }

    val versionFlow = remember(chapter.id) { repository.chapterVersions(chapter.id) }
    val versions by versionFlow.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var flash by remember { mutableStateOf<String?>(null) }
    var pendingRestore by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(flash) {
        if (flash != null) {
            delay(1800)
            flash = null
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(NoveluneColors.PrimaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.History,
                    contentDescription = null,
                    tint = NoveluneColors.Primary,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(Modifier.size(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "${versions.size} of ${VersionLimits.MAX_PER_CHAPTER} snapshots",
                    style = NoveluneTypography.titleMedium,
                    color = NoveluneColors.OnBackground
                )
                Text(
                    "Newest first · kept for this chapter only",
                    style = NoveluneTypography.bodySmall,
                    color = NoveluneColors.TextDim
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            "Autosave stamps a copy every few minutes. Save one yourself before a big rewrite, then restore any snapshot in a tap.",
            style = NoveluneTypography.bodySmall,
            color = NoveluneColors.TextSecondary
        )

        Spacer(Modifier.height(12.dp))
        PillButton(
            text = "Save snapshot now",
            onClick = {
                scope.launch {
                    val saved = repository.saveChapterVersion(
                        chapterId = chapter.id,
                        reason = VersionReason.MANUAL,
                        content = liveContent
                    )
                    flash = if (saved) "Snapshot saved" else "Nothing new to save yet"
                }
            },
            variant = PillVariant.Primary,
            colors = PillColors.primary(),
            height = 44.dp,
            leadingIcon = {
                Icon(
                    Icons.Rounded.Save,
                    contentDescription = null,
                    tint = NoveluneColors.OnPrimary,
                    modifier = Modifier.size(16.dp)
                )
            },
            modifier = Modifier.fillMaxWidth()
        )

        if (flash != null) {
            Spacer(Modifier.height(8.dp))
            Text(flash!!, style = NoveluneTypography.bodySmall, color = NoveluneColors.Tertiary)
        }

        Spacer(Modifier.height(14.dp))
        SectionLabel("Snapshots")
        Spacer(Modifier.height(8.dp))

        if (versions.isEmpty()) {
            AppCard(modifier = Modifier.fillMaxWidth(), background = NoveluneColors.Surface) {
                Text(
                    "No snapshots yet — write for a few minutes and the first one appears here on its own.",
                    style = NoveluneTypography.bodySmall,
                    color = NoveluneColors.TextDim,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(versions, key = { _, version -> version.id }) { index, version ->
                    StaggeredReveal(index = index.coerceAtMost(8), modifier = Modifier.fillMaxWidth()) {
                    VersionRow(
                        version = version,
                        liveWords = liveWords,
                        confirming = pendingRestore == version.id,
                        onAskRestore = { pendingRestore = if (pendingRestore == version.id) null else version.id },
                        onRestore = {
                            pendingRestore = null
                            scope.launch {
                                val restored = repository.restoreChapterVersion(version.id)
                                if (restored != null) {
                                    onRestored(restored.content)
                                    flash = "Restored “${version.reasonLabel}” snapshot"
                                }
                            }
                        },
                        onDelete = { scope.launch { repository.deleteChapterVersion(version.id) } }
                    )
                    }
                }
            }
        }
    }
}

@Composable
private fun VersionRow(
    version: ChapterVersion,
    liveWords: Int,
    confirming: Boolean,
    onAskRestore: () -> Unit,
    onRestore: () -> Unit,
    onDelete: () -> Unit
) {
    AppCard(modifier = Modifier.fillMaxWidth(), background = NoveluneColors.Surface) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ReasonChip(version.reasonLabel, version.reason)
                Spacer(Modifier.size(8.dp))
                Text(
                    timeLabel(version.createdAt),
                    style = NoveluneTypography.labelMedium,
                    color = NoveluneColors.TextSecondary,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable(onClickLabel = "Delete snapshot") { onDelete() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete snapshot",
                        tint = NoveluneColors.TextDim,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${version.words} words",
                    style = NoveluneTypography.labelMedium,
                    color = NoveluneColors.OnBackground
                )
                val delta = liveWords - version.words
                if (delta != 0) {
                    Spacer(Modifier.size(8.dp))
                    Text(
                        if (delta > 0) "+$delta since" else "$delta since",
                        style = NoveluneTypography.labelMedium,
                        color = if (delta > 0) NoveluneColors.Primary else NoveluneColors.Tertiary
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                version.content.replace(Regex("\\s+"), " ").trim().take(150),
                style = NoveluneTypography.bodySmall,
                color = NoveluneColors.TextDim,
                maxLines = 3
            )

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                PillButton(
                    text = if (confirming) "Confirm restore" else "Restore",
                    onClick = if (confirming) onRestore else onAskRestore,
                    variant = if (confirming) PillVariant.Primary else PillVariant.Outlined,
                    colors = if (confirming) PillColors.primary() else PillColors.outlined(),
                    height = 38.dp,
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Restore,
                            contentDescription = null,
                            tint = if (confirming) NoveluneColors.OnPrimary else NoveluneColors.Primary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                )
                if (confirming) {
                    Box(
                        modifier = Modifier
                            .height(38.dp)
                            .clip(NoveluneShapes.extraSmall)
                            .clickable(onClickLabel = "Cancel restore") { onAskRestore() }
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Cancel", style = NoveluneTypography.labelMedium, color = NoveluneColors.TextDim)
                    }
                }
            }
        }
    }
}

/** Small tinted chip for the snapshot origin. */
@Composable
private fun ReasonChip(label: String, reason: String) {
    val container = when (reason) {
        VersionReason.MANUAL -> NoveluneColors.PrimaryContainer
        VersionReason.RESTORE -> NoveluneColors.SurfaceContainerHighest
        else -> NoveluneColors.SurfaceContainerHigh
    }
    val content = when (reason) {
        VersionReason.MANUAL -> NoveluneColors.OnPrimaryContainer
        VersionReason.RESTORE -> NoveluneColors.Tertiary
        else -> NoveluneColors.TextSecondary
    }
    Box(
        modifier = Modifier
            .clip(NoveluneShapes.extraSmall)
            .background(container)
            .padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
        Text(
            label,
            style = NoveluneTypography.labelMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 10.sp),
            color = content
        )
    }
}
