package com.novelune.domain.model

/** Genre of a book. Genre is a label only — covers are never derived from it. */
enum class Genre(val displayName: String) {
    Fantasy("Fantasy"),
    Mystery("Mystery"),
    Drama("Drama"),
    SciFi("Sci-Fi"),
    Romance("Romance"),
    Thriller("Thriller");

    companion object {
        fun fromKey(key: String): Genre =
            entries.find { it.name == key } ?: Fantasy

        /**
         * Parses a stored genre column: comma-separated keys (books may carry several
         * genres). Unknown or empty input falls back to a single [Fantasy].
         */
        fun listFromKey(key: String): List<Genre> =
            key.split(',')
                .mapNotNull { part -> entries.find { it.name == part.trim() } }
                .ifEmpty { listOf(Fantasy) }

        /** Encodes a genre selection for storage; empty selections fall back to [Fantasy]. */
        fun encodeList(genres: List<Genre>): String =
            genres.ifEmpty { listOf(Fantasy) }.joinToString(",") { it.name }
    }
}

/** Cover kind: image (user-imported), color (flat), or studio (image + text/effects). */
enum class CoverKind(val displayName: String) {
    IMAGE("Image"),
    COLOR("Color"),
    STUDIO("Studio");

    companion object {
        fun fromKey(key: String): CoverKind =
            entries.find { it.name == key } ?: COLOR
    }
}

/** Studio overlay effect. */
enum class CoverEffect(val displayName: String) {
    NONE("None"),
    SCRIM("Scrim"),
    VIGNETTE("Vignette"),
    WAVE("Wave");

    companion object {
        fun fromKey(key: String?): CoverEffect =
            entries.find { it.name == key } ?: NONE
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
    /** One or more genres; the first one is the primary (shown on covers). */
    val genres: List<Genre>,
    val coverKind: CoverKind = CoverKind.COLOR,
    val coverImagePath: String? = null,
    val coverColor: String? = null,
    val coverEffect: CoverEffect = CoverEffect.NONE,
    val coverText: String? = null,
    val coverTextColor: String? = null,
    val createdAt: Long,
    val updatedAt: Long
) {
    /** Primary genre — first of the selection; falls back to [Genre.Fantasy]. */
    val genre: Genre
        get() = genres.firstOrNull() ?: Genre.Fantasy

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
