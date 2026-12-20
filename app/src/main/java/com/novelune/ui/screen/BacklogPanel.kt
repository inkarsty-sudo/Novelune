package com.novelune.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.novelune.ui.components.PillButton
import com.novelune.ui.theme.MotionTokens
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import com.novelune.ui.theme.NoveluneShapes

/**
 * Sidebar panel: a scratch backlog of future scenes/chapter ideas — add and
 * remove items; stored per book in DataStore.
 */
@Composable
fun BacklogPanel(
    items: List<String>,
    onAdd: (String) -> Unit,
    onRemove: (Int) -> Unit,
    onPromote: (String) -> Unit
) {
    var draft by remember { mutableStateOf("") }

    Column {
        Text(
            "Ideas for scenes and chapters you haven't written yet.",
            style = NoveluneTypography.bodyMedium,
            color = NoveluneColors.TextSecondary
        )

        Spacer(Modifier.height(12.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it.replace('\n', ' ') },
                modifier = Modifier.weight(1f),
                placeholder = {
                    Text("Add an idea…", style = NoveluneTypography.bodyMedium, color = NoveluneColors.TextDim)
                },
                singleLine = true,
                shape = NoveluneShapes.small,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NoveluneColors.Primary,
                    unfocusedBorderColor = NoveluneColors.Outline,
                    focusedContainerColor = NoveluneColors.Surface,
                    unfocusedContainerColor = NoveluneColors.Surface,
                    focusedTextColor = NoveluneColors.OnBackground,
                    unfocusedTextColor = NoveluneColors.OnBackground,
                    cursorColor = NoveluneColors.Primary
                )
            )
            PillButton(
                text = "Add",
                onClick = {
                    val item = draft.trim()
                    if (item.isNotEmpty()) {
                        onAdd(item)
                        draft = ""
                    }
                },
                enabled = draft.isNotBlank(),
                height = 46.dp
            )
        }

        Spacer(Modifier.height(12.dp))

        if (items.isEmpty()) {
            AnimatedVisibility(
                visible = true,
                enter = fadeIn(MotionTokens.enter()) +
                    slideInVertically(animationSpec = MotionTokens.enter()) { fullHeight -> fullHeight / 8 }
            ) {
                Text(
                    "Nothing queued yet — capture the next idea before it escapes.",
                    style = NoveluneTypography.bodySmall,
                    color = NoveluneColors.TextDim
                )
            }
        }

        items.forEachIndexed { index, item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
                    .clip(NoveluneShapes.small)
                    .background(NoveluneColors.Surface)
                    .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    item,
                    style = NoveluneTypography.bodyMedium,
                    color = NoveluneColors.OnBackground,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { onPromote(item) },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = "Promote to chapter",
                        tint = NoveluneColors.Tertiary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(
                    onClick = { onRemove(index) },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Remove idea",
                        tint = NoveluneColors.TextDim,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
