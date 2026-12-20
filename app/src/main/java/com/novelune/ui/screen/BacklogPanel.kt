package com.novelune.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneShapes
import com.novelune.ui.theme.NoveluneTypography

/**
 * Scratch backlog of future scenes/chapter ideas — add, remove by index, and
 * promote a specific row (by index) to a chapter.
 */
@Composable
fun BacklogPanel(
    items: List<String>,
    onAdd: (String) -> Unit,
    onRemove: (Int) -> Unit,
    onPromote: (Int) -> Unit
) {
    var draft by remember { mutableStateOf("") }

    fun addDraft() {
        val clean = draft.trim()
        if (clean.isNotEmpty()) {
            onAdd(clean)
            draft = ""
        }
    }

    Column {
        Text(
            "Ideas for scenes you haven't written yet. Tap the plus icon on a row to turn it into a chapter.",
            style = NoveluneTypography.bodyMedium,
            color = NoveluneColors.TextSecondary
        )

        Spacer(Modifier.height(14.dp))

        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it.replace('\n', ' ') },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Capture an idea…", style = NoveluneTypography.bodyMedium, color = NoveluneColors.TextDim) },
            singleLine = true,
            shape = NoveluneShapes.medium,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { addDraft() }),
            trailingIcon = {
                IconButton(onClick = { addDraft() }, enabled = draft.isNotBlank(), modifier = Modifier.size(44.dp)) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = "Add idea to backlog",
                        tint = if (draft.isNotBlank()) NoveluneColors.Primary else NoveluneColors.TextDim
                    )
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NoveluneColors.Primary,
                unfocusedBorderColor = NoveluneColors.Outline,
                focusedContainerColor = NoveluneColors.Surface,
                unfocusedContainerColor = NoveluneColors.Surface,
                focusedTextColor = NoveluneColors.OnSurface,
                unfocusedTextColor = NoveluneColors.OnSurface,
                cursorColor = NoveluneColors.Primary
            )
        )

        Spacer(Modifier.height(16.dp))

        if (items.isEmpty()) {
            Text(
                "Nothing queued yet — jot down the next turn of the story here.",
                style = NoveluneTypography.bodyMedium,
                color = NoveluneColors.TextDim
            )
        }

        items.forEachIndexed { index, item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clip(NoveluneShapes.medium)
                    .background(NoveluneColors.Surface)
                    .heightIn(min = 60.dp)
                    .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    item,
                    style = NoveluneTypography.bodyMedium,
                    color = NoveluneColors.OnSurface,
                    modifier = Modifier.weight(1f).padding(vertical = 4.dp)
                )
                IconButton(
                    onClick = { onPromote(index) },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = "Create chapter from this idea",
                        tint = NoveluneColors.Primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = { onRemove(index) },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Remove idea from backlog",
                        tint = NoveluneColors.TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
