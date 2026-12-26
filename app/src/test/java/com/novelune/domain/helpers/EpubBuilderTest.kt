package com.novelune.domain.helpers

import com.novelune.domain.model.Book
import com.novelune.domain.model.Chapter
import com.novelune.domain.model.ChapterStatus
import com.novelune.domain.model.CoverKind
import com.novelune.domain.model.Genre
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Document

/** Guards the offline EPUB writer: structure, XML well-formedness and escaping. */
class EpubBuilderTest {

    private val book = Book(
        id = 7L,
        title = "The Tides & You",
        penName = "Ada Morrow",
        genres = listOf(Genre.Fantasy.name, Genre.Mystery.name),
        coverKind = CoverKind.COLOR,
        createdAt = 1_700_000_000_000L,
        updatedAt = 1_700_000_100_000L
    )

    private val chapters = listOf(
        Chapter(
            id = 1L,
            bookId = 7L,
            title = "First light",
            content = "The sea was quiet.\n\n***\n\nThen it was <not> & calm.",
            sortOrder = 0,
            status = ChapterStatus.Draft,
            updatedAt = 1_700_000_050_000L
        ),
        Chapter(
            id = 2L,
            bookId = 7L,
            title = "A blank page",
            content = "",
            sortOrder = 1,
            status = ChapterStatus.Revision,
            updatedAt = 1_700_000_060_000L
        )
    )

    private class Archive(val entries: List<ZipEntry>, val files: Map<String, ByteArray>)

    private fun buildEpub(source: List<Chapter> = chapters): Archive {
        val buffer = ByteArrayOutputStream()
        EpubBuilder.write(buffer, book, source)
        val entries = ArrayList<ZipEntry>()
        val files = LinkedHashMap<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(buffer.toByteArray())).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                files[entry.name] = zip.readBytes()
                entries.add(entry)
                entry = zip.nextEntry
            }
        }
        return Archive(entries, files)
    }

    private fun parse(archive: Archive, path: String): Document {
        val bytes = archive.files[path] ?: error("missing archive entry: $path")
        val factory = DocumentBuilderFactory.newInstance()
        factory.isNamespaceAware = true
        return factory.newDocumentBuilder().parse(ByteArrayInputStream(bytes))
    }

    private fun text(archive: Archive, path: String): String =
        String(archive.files[path] ?: error("missing archive entry: $path"), Charsets.UTF_8)

    @Test
    fun mimetypeIsFirstAndStoredUncompressed() {
        val archive = buildEpub()
        val first = archive.entries.first()
        assertEquals("mimetype", first.name)
        assertEquals(ZipEntry.STORED, first.method)
        assertEquals("application/epub+zip", text(archive, "mimetype"))
    }

    @Test
    fun archiveHoldsEveryRequiredPart() {
        val archive = buildEpub()
        listOf(
            "META-INF/container.xml",
            "OEBPS/content.opf",
            "OEBPS/nav.xhtml",
            "OEBPS/title.xhtml",
            "OEBPS/style.css",
            "OEBPS/chapter-1.xhtml",
            "OEBPS/chapter-2.xhtml"
        ).forEach { path ->
            assertTrue("missing $path", archive.files.containsKey(path))
        }
    }

    @Test
    fun everyXmlDocumentIsWellFormed() {
        val archive = buildEpub()
        archive.files.keys
            .filter { it.endsWith(".xml") || it.endsWith(".opf") || it.endsWith(".xhtml") }
            .forEach { path -> assertNotNull("could not parse $path", parse(archive, path)) }
    }

    @Test
    fun packageReferencesOnlyExistingFiles() {
        val archive = buildEpub()
        val opf = parse(archive, "OEBPS/content.opf")

        val rootfile = parse(archive, "META-INF/container.xml")
            .getElementsByTagName("rootfile")
            .item(0)
            .attributes
            .getNamedItem("full-path")
            .nodeValue
        assertEquals("OEBPS/content.opf", rootfile)

        val items = opf.getElementsByTagName("item")
        val manifestIds = HashSet<String>()
        for (i in 0 until items.length) {
            val item = items.item(i)
            val id = item.attributes.getNamedItem("id").nodeValue
            val href = item.attributes.getNamedItem("href").nodeValue
            manifestIds.add(id)
            assertTrue("manifest points at missing $href", archive.files.containsKey("OEBPS/$href"))
        }

        val spineRefs = opf.getElementsByTagName("itemref")
        assertTrue(spineRefs.length > 0)
        for (i in 0 until spineRefs.length) {
            val idref = spineRefs.item(i).attributes.getNamedItem("idref").nodeValue
            assertTrue("spine references unknown id $idref", manifestIds.contains(idref))
        }

        val title = opf.getElementsByTagName("dc:title").item(0).textContent
        assertEquals(book.title, title)
    }

    @Test
    fun chapterTextIsEscapedAndSplitIntoParagraphs() {
        val archive = buildEpub()
        val xhtml = text(archive, "OEBPS/chapter-1.xhtml")
        assertTrue(xhtml.contains("<p>The sea was quiet.</p>"))
        assertTrue(xhtml.contains("Then it was &lt;not&gt; &amp; calm."))
        assertFalse(xhtml.contains("<not>"))
        assertTrue(xhtml.contains("""<p class="break">* * *</p>"""))
    }

    @Test
    fun emptyBookStillHasATableOfContentsEntry() {
        val archive = buildEpub(emptyList())
        val nav = text(archive, "OEBPS/nav.xhtml")
        assertTrue(nav.contains("<li>"))
        assertTrue(nav.contains("title.xhtml"))
    }
}
