package com.novelune.domain.helpers

/** A plain-text chapter in reading order. */
data class HtmlChapter(val title: String, val content: String)

private fun escapeHtml(value: String): String = buildString {
    value.forEach { ch ->
        append(when (ch) {
            '&' -> "&amp;"
            '<' -> "&lt;"
            '>' -> "&gt;"
            '"' -> "&quot;"
            '\'' -> "&#39;"
            else -> ch.toString()
        })
    }
}

/** Self-contained, script-free HTML; manuscript markup is deliberately treated as plain text. */
fun exportBookHtml(title: String, author: String, chapters: List<HtmlChapter>): String = buildString {
    val bookTitle = escapeHtml(title.ifBlank { "Untitled" })
    appendLine("<!doctype html>")
    appendLine("<html><head><meta charset=\"utf-8\">")
    appendLine("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">")
    appendLine("<title>$bookTitle</title>")
    appendLine("<style>body{max-width:44rem;margin:3rem auto;padding:0 1.25rem;font:1.1rem/1.7 Georgia,serif;color:#222}h1,h2{line-height:1.2}nav{margin:2rem 0}section{margin:3rem 0;break-before:page}.prose{white-space:pre-wrap;overflow-wrap:anywhere}@media print{nav{display:none}body{max-width:none;margin:0}}</style>")
    appendLine("</head><body><header><h1>$bookTitle</h1>")
    if (author.isNotBlank()) appendLine("<p>By ${escapeHtml(author)}</p>")
    appendLine("</header>")
    if (chapters.isNotEmpty()) {
        appendLine("<nav aria-label=\"Table of contents\"><h2>Contents</h2><ol>")
        chapters.forEachIndexed { index, chapter ->
            val heading = escapeHtml(chapter.title.ifBlank { "Chapter ${index + 1}" })
            appendLine("<li><a href=\"#chapter-${index + 1}\">$heading</a></li>")
        }
        appendLine("</ol></nav><main>")
        chapters.forEachIndexed { index, chapter ->
            val heading = escapeHtml(chapter.title.ifBlank { "Chapter ${index + 1}" })
            appendLine("<section id=\"chapter-${index + 1}\"><h2>$heading</h2>")
            append("<div class=\"prose\">").append(escapeHtml(chapter.content)).appendLine("</div></section>")
        }
        appendLine("</main>")
    }
    appendLine("</body></html>")
}
