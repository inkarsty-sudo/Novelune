package com.novelune.domain.helpers

import com.novelune.domain.model.Book
import com.novelune.domain.model.Chapter
import com.novelune.domain.model.genreDisplayName
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Builds a standards-compliant EPUB 3 file straight from a book — no libraries,
 * no network. The archive holds the uncompressed `mimetype` entry first, then
 * META-INF/container.xml, an OPF package (with a nav document) and one XHTML
 * file per chapter, styled with a calm serif stylesheet.
 */
object EpubBuilder {

    private const val MIMETYPE = "application/epub+zip"

    /** Safe `<title>.epub` file name for the system file picker. */
    fun fileName(book: Book): String {
        val base = book.title
            .replace(Regex("[^A-Za-z0-9 _.-]"), "")
            .trim()
            .ifBlank { "book" }
        return "$base.epub"
    }

    /** Writes [book] and its [chapters] (already sorted) as an EPUB to [out]. */
    fun write(out: OutputStream, book: Book, chapters: List<Chapter>) {
        val sorted = chapters.sortedBy { it.sortOrder }
        val zip = ZipOutputStream(out)
        zip.use { z ->
            writeMimetype(z)
            z.putText("META-INF/container.xml", containerXml())
            z.putText("OEBPS/style.css", STYLE_CSS)
            z.putText("OEBPS/nav.xhtml", navXhtml(book, sorted))
            z.putText("OEBPS/title.xhtml", titleXhtml(book))
            sorted.forEachIndexed { index, chapter ->
                z.putText("OEBPS/${chapterFile(index)}", chapterXhtml(index, chapter, sorted.size))
            }
            z.putText("OEBPS/content.opf", contentOpf(book, sorted))
        }
    }

    // ---------- archive helpers ----------

    private fun writeMimetype(zip: ZipOutputStream) {
        val bytes = MIMETYPE.toByteArray(Charsets.US_ASCII)
        val crc = CRC32().apply { update(bytes) }
        val entry = ZipEntry("mimetype").apply {
            method = ZipEntry.STORED
            size = bytes.size.toLong()
            compressedSize = bytes.size.toLong()
            this.crc = crc.value
        }
        zip.putNextEntry(entry)
        zip.write(bytes)
        zip.closeEntry()
    }

    private fun ZipOutputStream.putText(path: String, text: String) {
        putNextEntry(ZipEntry(path))
        write(text.toByteArray(Charsets.UTF_8))
        closeEntry()
    }

    private fun chapterFile(index: Int): String = "chapter-${index + 1}.xhtml"

    private val modifiedFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }

    private fun uuidFor(book: Book): String =
        UUID.nameUUIDFromBytes("novelune:${book.id}:${book.createdAt}".toByteArray()).toString()

    // ---------- package documents ----------

    private fun containerXml(): String = """
        |<?xml version="1.0" encoding="UTF-8"?>
        |<container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
        |  <rootfiles>
        |    <rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/>
        |  </rootfiles>
        |</container>
    """.trimMargin()

    private fun contentOpf(book: Book, chapters: List<Chapter>): String {
        val manifest = StringBuilder()
        manifest.appendLine("""    <item id="nav" href="nav.xhtml" media-type="application/xhtml+xml" properties="nav"/>""")
        manifest.appendLine("""    <item id="css" href="style.css" media-type="text/css"/>""")
        manifest.appendLine("""    <item id="title" href="title.xhtml" media-type="application/xhtml+xml"/>""")
        chapters.forEachIndexed { index, _ ->
            manifest.appendLine(
                """    <item id="ch${index + 1}" href="${chapterFile(index)}" media-type="application/xhtml+xml"/>"""
            )
        }
        val spine = StringBuilder()
        spine.appendLine("""    <itemref idref="title"/>""")
        chapters.indices.forEach { index ->
            spine.appendLine("""    <itemref idref="ch${index + 1}"/>""")
        }
        val genre = book.genres.joinToString(", ") { genreDisplayName(it) }
        val subjects = book.genres.joinToString("") { key ->
            "    <dc:subject>${escape(genreDisplayName(key))}</dc:subject>\n"
        }
        return buildString {
            appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
            appendLine("""<package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="pub-id" xml:lang="en">""")
            appendLine("""  <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">""")
            appendLine("""    <dc:identifier id="pub-id">urn:uuid:${uuidFor(book)}</dc:identifier>""")
            appendLine("""    <dc:title>${escape(book.title)}</dc:title>""")
            appendLine("""    <dc:creator>${escape(book.penName.ifBlank { "Unknown author" })}</dc:creator>""")
            appendLine("""    <dc:language>en</dc:language>""")
            if (genre.isNotBlank()) appendLine("""    <dc:description>${escape(genre)}</dc:description>""")
            append(subjects)
            appendLine("""    <meta property="dcterms:modified">${modifiedFormat.format(Date())}</meta>""")
            appendLine("""    <meta name="generator" content="Novelune"/>""")
            appendLine("""  </metadata>""")
            appendLine("""  <manifest>""")
            append(manifest)
            appendLine("""  </manifest>""")
            appendLine("""  <spine>""")
            append(spine)
            appendLine("""  </spine>""")
            appendLine("""</package>""")
        }
    }

    private fun navXhtml(book: Book, chapters: List<Chapter>): String {
        val items = buildString {
            if (chapters.isEmpty()) {
                appendLine("""        <li><a href="title.xhtml">Title page</a></li>""")
            } else {
                chapters.forEachIndexed { index, chapter ->
                    appendLine(
                        """        <li><a href="${chapterFile(index)}">${escape(chapter.title)}</a></li>"""
                    )
                }
            }
        }
        return buildString {
            appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
            appendLine("""<!DOCTYPE html>""")
            appendLine("""<html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops" xml:lang="en" lang="en">""")
            appendLine("""  <head><title>${escape(book.title)}</title><link rel="stylesheet" type="text/css" href="style.css"/></head>""")
            appendLine("""  <body>""")
            appendLine("""    <nav epub:type="toc" id="toc"><h1>Contents</h1><ol>""")
            append(items)
            appendLine("""    </ol></nav>""")
            appendLine("""  </body>""")
            appendLine("""</html>""")
        }
    }

    private fun titleXhtml(book: Book): String {
        val genre = book.genres.joinToString(" · ") { genreDisplayName(it) }
        return buildString {
            appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
            appendLine("""<!DOCTYPE html>""")
            appendLine("""<html xmlns="http://www.w3.org/1999/xhtml" xml:lang="en" lang="en">""")
            appendLine("""  <head><title>${escape(book.title)}</title><link rel="stylesheet" type="text/css" href="style.css"/></head>""")
            appendLine("""  <body>""")
            appendLine("""    <section class="titlepage">""")
            appendLine("""      <h1 class="booktitle">${escape(book.title)}</h1>""")
            appendLine("""      <p class="author">by ${escape(book.penName.ifBlank { "Unknown author" })}</p>""")
            if (genre.isNotBlank()) appendLine("""      <p class="genre">${escape(genre)}</p>""")
            appendLine("""      <p class="imprint">Made with Novelune</p>""")
            appendLine("""    </section>""")
            appendLine("""  </body>""")
            appendLine("""</html>""")
        }
    }

    private fun chapterXhtml(index: Int, chapter: Chapter, total: Int): String {
        val body = chapterParagraphs(chapter.content).joinToString("\n") { line ->
            if (line.startsWith("***")) """      <p class="break">* * *</p>"""
            else """      <p>${escape(line)}</p>"""
        }
        val nav = if (total > 1) "Chapter ${index + 1} of $total" else ""
        return buildString {
            appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
            appendLine("""<!DOCTYPE html>""")
            appendLine("""<html xmlns="http://www.w3.org/1999/xhtml" xml:lang="en" lang="en">""")
            appendLine("""  <head><title>${escape(chapter.title)}</title><link rel="stylesheet" type="text/css" href="style.css"/></head>""")
            appendLine("""  <body>""")
            appendLine("""    <section class="chapter">""")
            if (nav.isNotBlank()) appendLine("""      <p class="chapter-number">$nav</p>""")
            appendLine("""      <h2>${escape(chapter.title)}</h2>""")
            if (body.isNotBlank()) appendLine(body)
            else appendLine("""      <p class="empty">This chapter is still blank.</p>""")
            appendLine("""    </section>""")
            appendLine("""  </body>""")
            appendLine("""</html>""")
        }
    }

    /** Splits chapter text into paragraphs, dropping blank lines. */
    private fun chapterParagraphs(text: String): List<String> =
        text.replace("\r\n", "\n")
            .split('\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    /** XML-safe text (also drops control characters that would break readers). */
    private fun escape(raw: String): String {
        val cleaned = buildString(raw.length) {
            raw.forEach { ch ->
                when {
                    ch == '\t' || ch == '\n' || ch == '\r' -> append(ch)
                    ch.code < 0x20 -> Unit
                    else -> append(ch)
                }
            }
        }
        return cleaned
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }

    private val STYLE_CSS = """
        |html, body { margin: 0; padding: 0; }
        |body {
        |  font-family: "Literata", Georgia, "Times New Roman", serif;
        |  color: #14232b;
        |  background: #fdfcf8;
        |  line-height: 1.65;
        |  padding: 6% 8%;
        |}
        |h1, h2 {
        |  font-family: "Fredoka", "Trebuchet MS", sans-serif;
        |  font-weight: 600;
        |  line-height: 1.25;
        |  color: #0d3a44;
        |}
        |h2 { margin: 1.6em 0 0.8em; font-size: 1.5em; }
        |p { margin: 0 0 0.95em; text-align: justify; hyphens: auto; }
        |.titlepage { min-height: 80vh; display: flex; flex-direction: column; justify-content: center; text-align: center; }
        |.titlepage .booktitle { font-size: 2.4em; margin: 0 0 0.4em; }
        |.titlepage .author { font-size: 1.15em; color: #2f5b63; }
        |.titlepage .genre { font-size: 0.95em; color: #6c8a90; letter-spacing: 0.04em; }
        |.titlepage .imprint { margin-top: 3em; font-size: 0.8em; color: #94a8ac; }
        |.chapter-number { font-size: 0.8em; letter-spacing: 0.14em; text-transform: uppercase; color: #6c8a90; }
        |.chapter p:first-of-type { text-indent: 0; }
        |.break { text-align: center; letter-spacing: 0.5em; color: #6c8a90; }
        |.empty { font-style: italic; color: #6c8a90; }
    """.trimMargin()
}
