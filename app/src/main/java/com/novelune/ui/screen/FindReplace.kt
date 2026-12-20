package com.novelune.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.novelune.ui.components.PillButton
import com.novelune.ui.components.PillChip
import com.novelune.ui.components.PillVariant
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import com.novelune.ui.theme.NoveluneShapes
import java.util.regex.PatternSyntaxException

/** True when [query] is a regex pattern that fails to compile. */
internal fun isInvalidPattern(query: String): Boolean = try {
    Regex(query)
    false
} catch (e: PatternSyntaxException) {
    true
}

/**
 * Finds every occurrence of [query] in [text] as (start, end-exclusive) pairs.
 * Literal search advances by the match length (non-overlapping); regex mode
 * ignores invalid patterns (see [isInvalidPattern]) and yields an empty list.
 */
internal fun computeMatches(
    text: String,
    query: String,
    regex: Boolean,
    matchCase: Boolean
): List<Pair<Int, Int>> {
    if (query.isEmpty() || text.isEmpty()) return emptyList()
    if (regex) {
        val pattern = try {
            Regex(query, if (matchCase) emptySet() else setOf(RegexOption.IGNORE_CASE))
        } catch (e: PatternSyntaxException) {
            return emptyList()
        }
        val matches = mutableListOf<Pair<Int, Int>>()
        for (m in pattern.findAll(text)) {
            val range = m.range
            // guard against zero-length matches (e.g. "a*")
            val end = if (range.last < range.first) range.first + 1 else range.last + 1
            if (end > text.length) break
            matches.add(range.first to end)
        }
        return matches
    }
    val needle = if (matchCase) query else query.lowercase()
    val haystack = if (matchCase) text else text.lowercase()
    val matches = mutableListOf<Pair<Int, Int>>()
    var index = haystack.indexOf(needle)
    while (index >= 0) {
        matches.add(index to index + needle.length)
        index = haystack.indexOf(needle, startIndex = index + needle.length)
    }
    return matches
}

/**
 * Sidebar panel: search the current chapter (literal or regex, optional case
 * sensitivity), jump between matches, replace the current one or all of them.
 * Rendered inside the already-scrolling tool sheet column (no inner scroll here).
 */
@Composable
fun FindPanel(
    text: String,
    onJump: (start: Int, end: Int) -> Unit,
    onReplace: (start: Int, end: Int, replacement: String) -> Unit,
    onReplaceAll: (matches: List<Pair<Int, Int>>, replacement: String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var replacement by remember { mutableStateOf("") }
    var useRegex by remember { mutableStateOf(false) }
    var matchCase by remember { mutableStateOf(false) }
    var current by remember { mutableStateOf(0) }

    val invalidPattern = remember(query, useRegex) { useRegex && query.isNotEmpty() && isInvalidPattern(query) }
    val matches = remember(text, query, useRegex, matchCase) {
        computeMatches(text, query, useRegex, matchCase)
    }

    LaunchedEffect(matches.size) {
        if (matches.isEmpty()) current = 0
        else if (current >= matches.size) current = matches.size - 1
    }

    val activeIndex = if (matches.isEmpty()) -1 else current.coerceIn(0, matches.size - 1)

    fun jumpToIndex(i: Int) {
        current = i
        matches.getOrNull(i)?.let { (s, e) -> onJump(s, e) }
    }

    Column {
        OutlinedTextField(
            value = query,
            onValueChange = {
                query = it
                current = 0
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Find in chapter", style = NoveluneTypography.bodySmall) },
            singleLine = true,
            shape = NoveluneShapes.medium,
            colors = fieldColors()
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = replacement,
            onValueChange = { replacement = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Replace with", style = NoveluneTypography.bodySmall) },
            singleLine = true,
            shape = NoveluneShapes.medium,
            colors = fieldColors()
        )

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PillChip(label = "Aa", onClick = { matchCase = !matchCase }, selected = matchCase)
            PillChip(label = "Regex", onClick = { useRegex = !useRegex }, selected = useRegex)
            Spacer(Modifier.weight(1f))
            IconButton(
                onClick = { jumpToIndex((activeIndex - 1 + matches.size) % matches.size) },
                enabled = matches.isNotEmpty(),
                modifier = Modifier.size(44.dp)
            ) {
                Icon(Icons.Rounded.KeyboardArrowLeft, contentDescription = "Previous match", tint = NoveluneColors.OnSurface)
            }
            IconButton(
                onClick = { jumpToIndex((activeIndex + 1) % matches.size) },
                enabled = matches.isNotEmpty(),
                modifier = Modifier.size(44.dp)
            ) {
                Icon(Icons.Rounded.KeyboardArrowRight, contentDescription = "Next match", tint = NoveluneColors.OnSurface)
            }
        }

        Text(
            text = when {
                query.isEmpty() -> "Type above to find matches in this chapter"
                invalidPattern -> "Invalid regular expression"
                matches.isEmpty() -> "No matches"
                else -> "Match ${activeIndex + 1} of ${matches.size}"
            },
            style = NoveluneTypography.bodyMedium,
            color = when {
                invalidPattern -> NoveluneColors.DangerContent
                matches.isEmpty() -> NoveluneColors.TextDim
                else -> NoveluneColors.OnSurface
            },
            modifier = Modifier.padding(top = 4.dp, bottom = 14.dp)
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PillButton(
                text = "Replace",
                onClick = {
                    if (activeIndex in matches.indices) {
                        val (st, en) = matches[activeIndex]
                        onReplace(st, en, replacement)
                    }
                },
                variant = PillVariant.Outlined,
                enabled = activeIndex in matches.indices,
                height = 46.dp,
                modifier = Modifier.weight(1f)
            )
            PillButton(
                text = "Replace all",
                onClick = { onReplaceAll(matches, replacement) },
                enabled = matches.isNotEmpty(),
                height = 46.dp,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = NoveluneColors.Primary,
    unfocusedBorderColor = NoveluneColors.Outline,
    focusedContainerColor = NoveluneColors.Surface,
    unfocusedContainerColor = NoveluneColors.Surface,
    focusedTextColor = NoveluneColors.OnSurface,
    unfocusedTextColor = NoveluneColors.OnSurface,
    cursorColor = NoveluneColors.Primary
)
