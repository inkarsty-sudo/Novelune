package com.novelune.domain.helpers

import com.novelune.domain.model.BibleEntry
import com.novelune.domain.model.EntryRelation
import com.novelune.domain.model.TimelineEvent
import com.novelune.domain.model.mentionRegex
import com.novelune.domain.model.names

/** Story database facts about the entries named in a text; [titles] says who and what is covered. */
data class StoryNotes(val titles: List<String>, val text: String)

/**
 * Collects what the story database knows about everyone and everything named in [source]:
 * profile, relationships and events. Whole entries are dropped once [maxChars] is reached,
 * so [StoryNotes.titles] always matches what the text contains.
 */
fun buildStoryNotes(
    source: String,
    entries: List<BibleEntry>,
    relations: List<EntryRelation>,
    events: List<TimelineEvent>,
    maxChars: Int
): StoryNotes {
    val byId = entries.associateBy { it.id }
    val titles = mutableListOf<String>()
    val out = StringBuilder()
    entries.filter { mentionRegex(it.names())?.containsMatchIn(source) == true }.forEach { entry ->
        val block = buildString {
            append("## ").append(entry.title).append(" (").append(entry.type.displayName).append(")\n")
            fun line(label: String, value: String) {
                if (value.isNotBlank()) append(label).append(": ").append(value.trim()).append('\n')
            }
            line("Also called", entry.aliases)
            line("Status", entry.status)
            line("Summary", entry.summary)
            entry.fields.forEach { line(it.label, it.value) }
            line("Notes", entry.notes)
            relations.filter { it.fromId == entry.id || it.toId == entry.id }.forEach { relation ->
                val from = byId[relation.fromId]?.title
                val to = byId[relation.toId]?.title
                if (from != null && to != null) line("Relationship", "$from — ${relation.label} — $to")
            }
            events.filter { entry.id in it.entryIds }.forEach { event ->
                val heading = listOf(event.whenLabel, event.title).filter { it.isNotBlank() }.joinToString(" — ")
                line("Event", if (event.details.isBlank()) heading else "$heading. ${event.details.trim()}")
            }
            append('\n')
        }
        if (out.length + block.length <= maxChars) {
            out.append(block)
            titles += entry.title
        }
    }
    return StoryNotes(titles, out.toString().trimEnd())
}
