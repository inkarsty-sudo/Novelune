package com.novelune.ui.screen

import android.content.Context
import android.view.textservice.SpellCheckerSession
import android.view.textservice.SentenceSuggestionsInfo
import android.view.textservice.SuggestionsInfo
import android.view.textservice.TextInfo
import android.view.textservice.TextServicesManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.novelune.ui.components.PillButton
import com.novelune.ui.components.PillVariant
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography
import com.novelune.ui.theme.NoveluneShapes
import java.util.Locale
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Spellcheck

/** One flagged word: the word, its offset in the scanned text, surrounding context and suggestions. */
data class SpellIssue(
    val word: String,
    val offset: Int,
    val context: String,
    val suggestions: List<String>
)

/**
 * Drives the device's spell checker service over a piece of text, one word at a time
 * (a single request in flight makes result correlation unambiguous). A word is flagged
 * when the service returns at least one suggestion for it.
 *
 * Everything is defensive: devices without an enabled spell checker surface
 * [unavailable] instead of crashing, and a service failure simply stops the scan.
 */
class SpellScan : SpellCheckerSession.SpellCheckerSessionListener {

    var issues by mutableStateOf<List<SpellIssue>>(emptyList())
    var scanning by mutableStateOf(false)
    var doneCount by mutableStateOf(0)
    var totalCount by mutableStateOf(0)
    var unavailable by mutableStateOf(false)

    private data class Occurrence(val word: String, val offset: Int, val context: String)

    private var session: SpellCheckerSession? = null
    private val pending = ArrayDeque<Occurrence>()
    private var current: Occurrence? = null
    private val ignored = mutableSetOf<String>()
    private var closed = false

    /** Starts a scan of [text]. No-op while a scan is already running. */
    fun start(context: Context, text: String) {
        if (scanning || closed) return
        issues = emptyList()
        val words = extractOccurrences(text)
        totalCount = words.size
        doneCount = 0
        if (words.isEmpty()) return
        scanning = true
        try {
            if (session == null) {
                val manager = context.getSystemService(TextServicesManager::class.java)
                val created = manager?.newSpellCheckerSession(null, Locale.getDefault(), this, true)
                if (created == null) {
                    unavailable = true
                    scanning = false
                    return
                }
                session = created
            }
            pending.clear()
            pending.addAll(words)
            pump()
        } catch (e: Exception) {
            unavailable = true
            scanning = false
        }
    }

    private fun pump() {
        if (closed) return
        val next = pending.removeFirstOrNull()
        if (next == null) {
            scanning = false
            current = null
            return
        }
        current = next
        try {
            session?.getSuggestions(TextInfo(next.word), 5)
        } catch (e: Exception) {
            scanning = false
            current = null
        }
    }

    override fun onGetSentenceSuggestions(results: Array<out SentenceSuggestionsInfo>?) = Unit

    override fun onGetSuggestions(results: Array<out SuggestionsInfo>?) {
        val occurrence = current ?: return
        current = null
        val info = results?.firstOrNull()
        if (info != null && info.suggestionsCount > 0 && occurrence.word.lowercase() !in ignored) {
            val suggestions = (0 until info.suggestionsCount)
                .map { info.getSuggestionAt(it)?.toString() ?: "" }
                .filter { it.isNotBlank() }
                .distinct()
                .take(4)
            issues = issues + SpellIssue(
                word = occurrence.word,
                offset = occurrence.offset,
                context = occurrence.context,
                suggestions = suggestions
            )
        }
        doneCount++
        pump()
    }

    /** Stops flagging [word] for the rest of this panel session. */
    fun ignore(word: String) {
        ignored.add(word.lowercase())
        issues = issues.filterNot { it.word.equals(word, ignoreCase = true) }
    }

    /** Drops a single issue from the list (used right after replacing it). */
    fun remove(issue: SpellIssue) {
        issues = issues.filterNot { it.word == issue.word && it.offset == issue.offset }
    }

    fun dispose() {
        closed = true
        scanning = false
        try {
            session?.close()
        } catch (e: Exception) {
            // service already gone — nothing to release
        }
        session = null
    }

    private fun extractOccurrences(text: String): List<Occurrence> {
        val out = ArrayList<Occurrence>()
        for (match in WORD_REGEX.findAll(text)) {
            val word = match.value
            if (word.length < 3) continue
            if (word.all { it.isUpperCase() }) continue // acronyms (NASA, …)
            val from = (match.range.first - 34).coerceAtLeast(0)
            val to = (match.range.last + 35).coerceAtMost(text.length)
            out.add(Occurrence(word, match.range.first, text.substring(from, to).replace('\n', ' ').trim()))
            if (out.size >= MAX_WORDS) break
        }
        return out
    }

    companion object {
        private val WORD_REGEX = Regex("[A-Za-z]+(?:['’][A-Za-z]+)?")
        private const val MAX_WORDS = 800
    }
}

/**
 * Best-effort replacement of [word] near [offset] — scan offsets drift as the text is
 * edited, so we fall back to the nearest whole-word occurrence.
 */
fun replaceWordNear(content: String, word: String, offset: Int, replacement: String): String {
    if (offset >= 0 && offset + word.length <= content.length &&
        content.regionMatches(offset, word, 0, word.length, ignoreCase = false)
    ) {
        return content.take(offset) + replacement + content.substring(offset + word.length)
    }
    val candidates = listOf(
        content.indexOf(word, startIndex = offset.coerceIn(0, content.length)),
        content.lastIndexOf(word, startIndex = (offset - 1).coerceIn(0, content.length))
    )
    val boundary = candidates
        .filter { it >= 0 && isWholeWordAt(content, it, word) }
        .minByOrNull { kotlin.math.abs(it - offset) }
        ?: return content
    return content.take(boundary) + replacement + content.substring(boundary + word.length)
}

private fun isWholeWordAt(content: String, index: Int, word: String): Boolean {
    val beforeOk = index == 0 || !content[index - 1].isLetterOrDigit()
    val afterIndex = index + word.length
    val afterOk = afterIndex >= content.length || !content[afterIndex].isLetterOrDigit()
    return beforeOk && afterOk
}

/**
 * Sidebar panel: scan the current chapter with the system spell checker, review
 * flagged words with suggestions, tap to replace or ignore.
 */
@Composable
fun SpellPanel(
    text: String,
    onReplace: (SpellIssue, String) -> Unit
) {
    val context = LocalContext.current
    val scan = remember { SpellScan() }
    var attempted by remember { mutableStateOf(false) }
    DisposableEffect(scan) {
        onDispose { scan.dispose() }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        if (scan.unavailable) {
            Text(
                "No spell checker is available on this device.\n\nEnable one in Android Settings → System → Languages & input → Spell checker, then try again.",
                style = NoveluneTypography.bodyMedium,
                color = NoveluneColors.TextSecondary
            )
            Spacer(Modifier.height(14.dp))
            PillButton(
                text = "Try again",
                onClick = { attempted = true; scan.unavailable = false; scan.start(context, text) },
                variant = PillVariant.Outlined,
                height = 48.dp,
                modifier = Modifier.fillMaxWidth()
            )
            return@Column
        }

        Text(
            "Checks this chapter with your device's spell checker. Flagged words and suggestions appear below.",
            style = NoveluneTypography.bodyMedium,
            color = NoveluneColors.TextSecondary
        )
        Spacer(Modifier.height(12.dp))

        PillButton(
            text = if (scan.scanning) "Scanning… ${scan.doneCount}/${scan.totalCount}" else "Scan chapter",
            onClick = { attempted = true; scan.start(context, text) },
            enabled = !scan.scanning,
            height = 48.dp,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(16.dp))

        if (attempted && !scan.unavailable && !scan.scanning && (text.isBlank() || scan.totalCount == 0)) {
            Text(
                "Nothing to check here — this chapter has no words to scan yet.",
                style = NoveluneTypography.bodySmall,
                color = NoveluneColors.TextSecondary,
                modifier = Modifier.padding(bottom = 10.dp)
            )
        }

        if (attempted && scan.issues.isEmpty() && !scan.scanning && scan.totalCount > 0 && !scan.unavailable) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(NoveluneShapes.medium)
                    .background(NoveluneColors.Surface)
                    .padding(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(NoveluneColors.PrimaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Spellcheck,
                        contentDescription = null,
                        tint = NoveluneColors.OnPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.size(12.dp))
                Text(
                    "All clear — no flagged words in this chapter.",
                    style = NoveluneTypography.bodyMedium,
                    color = NoveluneColors.OnSurface,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            scan.issues.forEach { issue ->
                SpellIssueCard(
                    issue = issue,
                    onReplace = { suggestion ->
                        scan.remove(issue)
                        onReplace(issue, suggestion)
                    },
                    onIgnore = { scan.ignore(issue.word) }
                )
            }
        }
    }
}

@Composable
private fun SpellIssueCard(
    issue: SpellIssue,
    onReplace: (String) -> Unit,
    onIgnore: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(NoveluneShapes.medium)
            .background(NoveluneColors.Surface)
            .padding(14.dp)
    ) {
        Text(
            issue.context,
            style = NoveluneTypography.bodySmall,
            color = NoveluneColors.TextSecondary,
            maxLines = 2
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                issue.word,
                style = NoveluneTypography.titleSmall,
                color = NoveluneColors.OnSurface,
                textDecoration = TextDecoration.LineThrough,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .clickable(onClickLabel = "Ignore ${issue.word}") { onIgnore() }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Ignore", style = NoveluneTypography.labelMedium, color = NoveluneColors.TextSecondary)
            }
        }
        if (issue.suggestions.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            issue.suggestions.chunked(2).forEach { rowSug ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowSug.forEach { suggestion ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(percent = 50))
                                .background(NoveluneColors.PrimaryContainer)
                                .clickable(onClickLabel = "Replace with $suggestion") { onReplace(suggestion) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                suggestion,
                                style = NoveluneTypography.labelMedium,
                                color = NoveluneColors.OnPrimaryContainer,
                                maxLines = 1,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                    if (rowSug.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
