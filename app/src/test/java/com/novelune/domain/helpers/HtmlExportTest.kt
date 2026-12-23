package com.novelune.domain.helpers

import org.junit.Assert.*
import org.junit.Test

class HtmlExportTest {
    @Test fun escapesUserContentAndPreservesLineBreaks() {
        val html = exportBookHtml("A <book>", "A & B", listOf(HtmlChapter("\"Chapter\"", "<script>alert('x')</script>\nNext")))
        assertTrue(html.contains("A &lt;book&gt;"))
        assertTrue(html.contains("By A &amp; B"))
        assertTrue(html.contains("&quot;Chapter&quot;"))
        assertTrue(html.contains("&lt;script&gt;alert(&#39;x&#39;)&lt;/script&gt;\nNext"))
        assertFalse(html.contains("<script>"))
    }

    @Test fun contentsLinksPointToNumberedSectionsInOrder() {
        val html = exportBookHtml("Title", "", listOf(HtmlChapter("First", "one"), HtmlChapter("", "two")))
        assertTrue(html.contains("href=\"#chapter-1\">First"))
        assertTrue(html.contains("href=\"#chapter-2\">Chapter 2"))
        assertTrue(html.indexOf("id=\"chapter-1\"") < html.indexOf("id=\"chapter-2\""))
        assertFalse(html.contains("<p>By "))
    }

    @Test fun emptyBookStillProducesACompleteDocument() {
        val html = exportBookHtml("", "", emptyList())
        assertTrue(html.contains("<title>Untitled</title>"))
        assertFalse(html.contains("<nav"))
        assertTrue(html.endsWith("</body></html>\n"))
    }
}
