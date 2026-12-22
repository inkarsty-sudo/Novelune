package com.novelune.domain.model

/** Title stored for an entry the writer has not named yet. */
const val UNTITLED_ENTRY = "Untitled entry"

/** One profile line of a Story Bible entry, e.g. "Goal" -> "Win back the throne". */
data class EntryField(val label: String, val value: String)

/** The profile lines and statuses offered for one kind of entry. */
data class EntryTemplate(val fields: List<String> = emptyList(), val statuses: List<String> = emptyList())

/** Suggested profile for a kind of entry. Prose sections (plot, themes…) have none. */
val BibleType.template: EntryTemplate
    get() = when (this) {
        BibleType.Characters -> EntryTemplate(
            fields = listOf(
                "Role", "Age", "Gender", "Appearance", "Personality",
                "Backstory", "Goal", "Motivation", "Fear", "Arc"
            ),
            statuses = listOf("Alive", "Dead", "Missing", "Unknown")
        )
        BibleType.Locations -> EntryTemplate(
            fields = listOf("Kind of place", "Region", "Atmosphere", "Who lives here", "History"),
            statuses = listOf("Intact", "Damaged", "Abandoned", "Destroyed")
        )
        BibleType.Items -> EntryTemplate(
            fields = listOf("Kind of item", "Appearance", "Powers or use", "Origin"),
            statuses = listOf("In use", "Hidden", "Lost", "Destroyed")
        )
        BibleType.Factions -> EntryTemplate(
            fields = listOf("Purpose", "Leader", "Headquarters", "Members"),
            statuses = listOf("Active", "Secret", "Disbanded")
        )
        else -> EntryTemplate()
    }

/** Directed connection between two entries; reads as "from · label · to". */
data class EntryRelation(
    val id: Long,
    val bookId: Long,
    val fromId: Long,
    val toId: Long,
    val label: String
)

/** Manual link: the writer says this entry belongs to this chapter. */
data class EntryChapterLink(val entryId: Long, val chapterId: Long)

/** Something that happens in the story's world. [whenLabel] is free text ("Year 412, spring"). */
data class TimelineEvent(
    val id: Long,
    val bookId: Long,
    val title: String,
    val whenLabel: String,
    val details: String,
    val chapterId: Long?,
    val sortOrder: Int,
    val entryIds: List<Long>
)

/** A chapter an entry appears in: found by name in the text, linked by hand, or both. */
data class ChapterAppearance(val chapter: Chapter, val mentions: Int, val linked: Boolean)

val BibleEntry.isUntitled: Boolean
    get() = title.isBlank() || title == UNTITLED_ENTRY || title == "Untitled"

/** Every name this entry goes by in the manuscript: its title plus comma-separated aliases. */
fun BibleEntry.names(): List<String> =
    ((if (isUntitled) emptyList() else listOf(title)) + aliases.split(','))
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()

fun List<EntryField>.valueOf(label: String): String =
    firstOrNull { it.label.equals(label, ignoreCase = true) }?.value.orEmpty()

/** Sets a profile line, keeping its position, or appends it. */
fun List<EntryField>.withValue(label: String, value: String): List<EntryField> =
    if (any { it.label.equals(label, ignoreCase = true) }) {
        map { if (it.label.equals(label, ignoreCase = true)) it.copy(value = value) else it }
    } else {
        this + EntryField(label, value)
    }

/**
 * Matches any of [names] as whole words, or null when there is nothing to look for.
 * Matching is case-sensitive so that "Will" or "Rose" don't match everyday words; a
 * name written in lower case ("the captain") may still start a sentence.
 */
fun mentionRegex(names: List<String>): Regex? {
    val alternatives = names
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()
        // longest first, so "Mira Vale" counts once rather than also as "Mira"
        .sortedByDescending { it.length }
        .map { name ->
            val first = name.first()
            val upper = first.uppercaseChar()
            val head = if (first != upper) "(?:${Regex.escape(first.toString())}|${Regex.escape(upper.toString())})"
            else Regex.escape(first.toString())
            val tail = name.drop(1).split(Regex("\\s+")).joinToString("\\s+") { if (it.isEmpty()) "" else Regex.escape(it) }
            head + tail
        }
    if (alternatives.isEmpty()) return null
    return Regex("(?<![\\p{L}\\p{N}])(?:${alternatives.joinToString("|")})(?![\\p{L}\\p{N}])")
}

fun countMentions(text: String, names: List<String>): Int =
    mentionRegex(names)?.findAll(text)?.count() ?: 0

/** Chapters [entry] appears in, in reading order. */
fun chapterAppearances(
    entry: BibleEntry,
    chapters: List<Chapter>,
    links: List<EntryChapterLink>
): List<ChapterAppearance> {
    val regex = mentionRegex(entry.names())
    val linkedIds = links.filter { it.entryId == entry.id }.map { it.chapterId }.toSet()
    return chapters.sortedBy { it.sortOrder }.mapNotNull { chapter ->
        val mentions = regex?.findAll(chapter.content)?.count() ?: 0
        val linked = chapter.id in linkedIds
        if (mentions > 0 || linked) ChapterAppearance(chapter, mentions, linked) else null
    }
}
