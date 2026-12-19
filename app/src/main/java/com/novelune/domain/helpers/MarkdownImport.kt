package com.novelune.domain.helpers

/** A chapter parsed out of a Markdown document. */
data class ParsedMarkdownChapter(val title: String, val content: String)

/** A book parsed out of a Markdown document: title plus ordered chapters. */
data class ParsedMarkdownBook(val title: String, val chapters: List<ParsedMarkdownChapter>)

/** Export metadata lines such as `*Pen name:* Writer` (produced by exportBookMarkdown). */
private val METADATA_LINE = Regex("\\*[^*]*:\\*.*")

/** Export chapter numbering such as `Chapter 3 — ` or `Chapter 12: `. */
private val EXPORT_NUMBERING = Regex("^Chapter\\s+\\d+\\s*[—\\-–:]\\s*")

/**
 * Parses a Markdown document into a book:
 *
 *  - the first `# ` heading (before any `## `) becomes the title, otherwise [fallbackTitle];
 *  - each `## ` heading starts a chapter — export numbering ("Chapter 3 — ") is stripped
 *    from the heading, so files exported by Novelune round-trip cleanly;
 *  - prose before the first chapter — minus metadata lines and `---` rules — becomes an
 *    "Introduction" chapter when it holds real text;
 *  - documents without any `## ` heading become a single chapter.
 *
 * `---` / `***` separator lines and `*Key:* value` metadata lines are dropped everywhere.
 * Returns a book with an empty chapter list when the document holds no importable text.
 */
fun parseMarkdownBook(raw: String, fallbackTitle: String): ParsedMarkdownBook {
    val lines = raw.replace("\r\n", "\n").replace('\r', '\n').split('\n')

    var title: String? = null
    var sawChapter = false
    val sections = mutableListOf<Pair<String?, MutableList<String>>>()
    var currentHeading: String? = null
    var currentBody = mutableListOf<String>()

    for (line in lines) {
        when {
            line.startsWith("## ") -> {
                sections.add(currentHeading to currentBody)
                currentHeading = line.substring(3).trim()
                currentBody = mutableListOf()
                sawChapter = true
            }
            line.startsWith("# ") && title == null && !sawChapter -> {
                title = line.substring(2).trim()
            }
            else -> currentBody.add(line)
        }
    }
    sections.add(currentHeading to currentBody)

    val parsedTitle = title.orEmpty().ifBlank { fallbackTitle }
    val chapters = mutableListOf<ParsedMarkdownChapter>()

    val chapterSections = sections.drop(1) // index 0 is the preamble (heading == null)
    if (chapterSections.isNotEmpty()) {
        val intro = cleanMarkdownBody(sections.first().second)
        if (intro.isNotBlank()) {
            chapters.add(ParsedMarkdownChapter("Introduction", intro))
        }
        chapterSections.forEach { (heading, body) ->
            chapters.add(
                ParsedMarkdownChapter(
                    title = cleanChapterTitle(heading.orEmpty()),
                    content = cleanMarkdownBody(body)
                )
            )
        }
    } else {
        // No `## ` headings — the whole document is one chapter.
        val single = cleanMarkdownBody(sections.first().second)
        if (single.isNotBlank()) {
            chapters.add(ParsedMarkdownChapter(title = "", content = single))
        }
    }

    return ParsedMarkdownBook(title = parsedTitle, chapters = chapters)
}

/** Strips export numbering from a chapter heading: `Chapter 3 — The Door` → `The Door`. */
fun cleanChapterTitle(raw: String): String =
    raw.replace(EXPORT_NUMBERING, "").trim()

/** Drops export metadata / horizontal-rule lines and trims blank edges. */
private fun cleanMarkdownBody(lines: List<String>): String =
    lines
        .filterNot { line ->
            val trimmed = line.trim()
            trimmed == "---" || trimmed == "***" || METADATA_LINE.matches(trimmed)
        }
        .joinToString("\n")
        .trim()
