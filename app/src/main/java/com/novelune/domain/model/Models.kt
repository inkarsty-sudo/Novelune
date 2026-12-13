package com.novelune.domain.model

/** Genre of a book. Each genre maps to a signature flat-illustration cover motif. */
enum class Genre(val displayName: String, val motif: CoverMotif) {
    Fantasy("Fantasy", CoverMotif.MoonCastle),
    Mystery("Mystery", CoverMotif.CabinForest),
    Drama("Drama", CoverMotif.Lighthouse),
    SciFi("Sci-Fi", CoverMotif.Rocket),
    Romance("Romance", CoverMotif.Heart),
    Thriller("Thriller", CoverMotif.DarkTree);

    companion object {
        fun fromKey(key: String): Genre =
            entries.find { it.name == key } ?: Fantasy
    }
}

/** Procedural cover motif (flat vector, teal on navy). */
enum class CoverMotif(val displayName: String) {
    MoonCastle("Moon + Castle"),
    CabinForest("Cabin + Forest"),
    Lighthouse("Lighthouse"),
    Rocket("Rocket"),
    Heart("Heart"),
    DarkTree("Dark Tree");

    companion object {
        fun fromKey(key: String): CoverMotif =
            entries.find { it.name == key } ?: MoonCastle
    }
}

/** Chapter status chips. */
enum class ChapterStatus(val displayName: String) {
    Draft("Draft"),
    Revision("Revision"),
    Done("Done");

    companion object {
        fun fromKey(key: String): ChapterStatus =
            entries.find { it.name == key } ?: Draft
    }
}

/** Story Bible section keys. */
enum class BibleType(val displayName: String) {
    Worldbuilding("Worldbuilding"),
    Characters("Characters"),
    Plot("Plot Overview"),
    Themes("Themes & Motifs"),
    Elements("Important Elements");

    companion object {
        fun fromKey(key: String): BibleType =
            entries.find { it.name == key } ?: Worldbuilding
    }
}

data class Book(
    val id: Long,
    val title: String,
    val penName: String,
    val genre: Genre,
    val coverMotif: CoverMotif,
    val coverSeed: Int,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun coverKey(): String = "book-cover-$id"
}

data class Chapter(
    val id: Long,
    val bookId: Long,
    val title: String,
    val content: String,
    val sortOrder: Int,
    val status: ChapterStatus,
    val updatedAt: Long
) {
    fun wordCount(): Int = countWords(content)
}

data class BibleEntry(
    val id: Long,
    val bookId: Long,
    val type: BibleType,
    val title: String,
    val summary: String,
    val notes: String,
    val sortOrder: Int
)

data class DailySession(
    val date: String,
    val wordsWritten: Int
)

/** Counts words in a plain-text document. Words are non-whitespace runs. */
fun countWords(text: String): Int {
    if (text.isBlank()) return 0
    return text.split(Regex("\\s+")).count { it.isNotBlank() }
}


/** A chapter paired with its parent book (used for Recent Chapters + Stats). */
data class ChapterWithBook(val chapter: Chapter, val book: Book)
