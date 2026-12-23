package com.novelune.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.novelune.data.backup.SnapshotStore
import com.novelune.data.repository.NoveluneRepository
import com.novelune.ui.components.AppCard
import com.novelune.ui.components.SectionLabel
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.DateFormat
import java.util.Date

@Composable
fun SnapshotsPanel(repository: NoveluneRepository) {
    val context = LocalContext.current
    val store = remember { SnapshotStore(File(context.filesDir, "snapshots")) }
    val scope = rememberCoroutineScope()
    var snapshots by remember { mutableStateOf<List<SnapshotStore.Snapshot>>(emptyList()) }
    var name by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var restore by remember { mutableStateOf<SnapshotStore.Snapshot?>(null) }
    var delete by remember { mutableStateOf<SnapshotStore.Snapshot?>(null) }

    LaunchedEffect(store) { snapshots = withContext(Dispatchers.IO) { store.list() } }
    restore?.let { snapshot ->
        AlertDialog(
            onDismissRequest = { restore = null },
            title = { Text("Restore snapshot?") },
            text = { Text("“${snapshot.name}” will add copies of its books, chapters and Story Bible entries to your library. Existing books are not overwritten; daily stats merge by maximum. Preferences, tags, plans and cover image files are not included.") },
            confirmButton = { TextButton(onClick = {
                restore = null
                busy = true
                scope.launch {
                    try {
                        val json = withContext(Dispatchers.IO) { store.load(snapshot.id) }
                        val result = repository.restoreBackup(json)
                        status = "Restored ${result.books} books · ${result.chapters} chapters · ${result.bible} Bible entries."
                    } catch (e: CancellationException) { throw e }
                    catch (_: Exception) { status = "Restore failed; the snapshot may be damaged." }
                    finally { busy = false }
                }
            }) { Text("Restore copies") } },
            dismissButton = { TextButton(onClick = { restore = null }) { Text("Cancel") } }
        )
    }
    delete?.let { snapshot ->
        AlertDialog(
            onDismissRequest = { delete = null },
            title = { Text("Delete snapshot?") },
            text = { Text("Permanently delete “${snapshot.name}”? Your current library will not change.") },
            confirmButton = { TextButton(onClick = {
                delete = null
                busy = true
                scope.launch {
                    try {
                        val removed = withContext(Dispatchers.IO) { store.delete(snapshot.id) }
                        snapshots = withContext(Dispatchers.IO) { store.list() }
                        status = if (removed) "Snapshot deleted." else "Could not delete snapshot."
                    } finally { busy = false }
                }
            }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { delete = null }) { Text("Cancel") } }
        )
    }

    SectionLabel("Local snapshots")
    Spacer(Modifier.height(8.dp))
    AppCard(modifier = Modifier.fillMaxWidth(), background = NoveluneColors.Surface) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Save up to 30 named library snapshots on this device. They are not cloud backups and are lost if app data is removed. Export a backup separately for safekeeping.", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextSecondary)
            Spacer(Modifier.height(8.dp))
            Text("Includes books, chapters, Story Bible and daily stats. Preferences, tags, plans and cover image files are not included.", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextSecondary)
            OutlinedTextField(value = name, onValueChange = { name = it.take(80) }, label = { Text("Snapshot name (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !busy)
            Button(enabled = !busy, onClick = {
                busy = true
                status = ""
                val snapshotName = name
                scope.launch {
                    try {
                        val backup = repository.exportBackup()
                        withContext(Dispatchers.IO) { store.create(snapshotName, backup.json) }
                        snapshots = withContext(Dispatchers.IO) { store.list() }
                        name = ""
                        status = "Snapshot created."
                    } catch (e: CancellationException) { throw e }
                    catch (e: IllegalStateException) { status = e.message ?: "Could not create snapshot." }
                    catch (e: IllegalArgumentException) { status = e.message ?: "Could not create snapshot." }
                    catch (_: Exception) { status = "Could not create snapshot." }
                    finally { busy = false }
                }
            }) { Text(if (busy) "Working…" else "Create snapshot") }
            if (status.isNotBlank()) Text(status, style = NoveluneTypography.bodySmall, color = NoveluneColors.TextSecondary)
            if (snapshots.isEmpty()) Text("No snapshots yet.", style = NoveluneTypography.bodySmall, color = NoveluneColors.TextDim)
            snapshots.forEach { snapshot ->
                HorizontalDivider(modifier = Modifier.padding(top = 8.dp))
                Text(snapshot.name, style = NoveluneTypography.titleSmall, color = NoveluneColors.OnBackground, modifier = Modifier.padding(top = 8.dp))
                Text(DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(snapshot.createdAt)), style = NoveluneTypography.bodySmall, color = NoveluneColors.TextSecondary)
                Row {
                    TextButton(enabled = !busy, onClick = { restore = snapshot }) { Text("Restore") }
                    TextButton(enabled = !busy, onClick = { delete = snapshot }) { Text("Delete") }
                }
            }
        }
    }
}
