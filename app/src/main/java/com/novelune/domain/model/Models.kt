package com.novelune.domain.model

/** Built-in genres. A book's stored genre keys are either these names or `custom:<name>`. */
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
    }
}

/** Prefix marking a user-defined genre key; the display name is embedded in the key. */
const val CUSTOM_GENRE_PREFIX = "custom:"

/** Builds the stored key for a user-defined genre display name. */
fun customGenreKey(displayName: String): String = CUSTOM_GENRE_PREFIX + displayName

fun isCustomGenre(key: String): Boolean = key.startsWith(CUSTOM_GENRE_PREFIX)

/** Display name for any genre key (built-in enum name or `custom:<name>`). */
fun genreDisplayName(key: String): String =
    if (isCustomGenre(key)) key.removePrefix(CUSTOM_GENRE_PREFIX).trim().ifBlank { "Custom" }
    else Genre.fromKey(key).displayName

/** Parses the stored genre column (comma-separated keys) into a non-empty key list. */
fun decodeGenreKeys(raw: String): List<String> =
    raw.split(',')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .ifEmpty { listOf(Genre.Fantasy.name) }

/** Encodes genre keys for storage; empty selections fall back to [Genre.Fantasy]. */
fun encodeGenreKeys(keys: List<String>): String =
    keys.map { it.trim() }
        .filter { it.isNotEmpty() }
        .ifEmpty { listOf(Genre.Fantasy.name) }
        .joinToString(",")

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
    /** One or more genre keys (built-in or `custom:`); the first one is primary. */
    val genres: List<String>,
    val coverKind: CoverKind = CoverKind.COLOR,
    val coverImagePath: String? = null,
    val coverColor: String? = null,
    val coverEffect: CoverEffect = CoverEffect.NONE,
    val coverText: String? = null,
    val coverTextColor: String? = null,
    val createdAt: Long,
    val updatedAt: Long
) {
    /** Primary genre key — first of the selection; falls back to [Genre.Fantasy]. */
    val genreKey: String
        get() = genres.firstOrNull() ?: Genre.Fantasy.name

    /** Primary genre display name (built-in or custom). */
    val genreName: String
        get() = genreDisplayName(genreKey)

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

/** A saved snapshot of one chapter's text (see the editor's Versions panel). */
data class ChapterVersion(
    val id: Long,
    val chapterId: Long,
    val bookId: Long,
    val title: String,
    val content: String,
    val words: Int,
    val createdAt: Long,
    val reason: String
) {
    /** Human label for the chip: Auto · Manual · Restored. */
    val reasonLabel: String
        get() = when (reason) {
            VersionReason.MANUAL -> "Manual"
            VersionReason.RESTORE -> "Restored"
            else -> "Auto"
        }
}

/** Reasons a snapshot is written. */
object VersionReason {
    const val AUTO = "auto"
    const val MANUAL = "manual"
    const val RESTORE = "restore"
}

/** Snapshot retention policy. */
object VersionLimits {
    /** Newest snapshots kept per chapter. */
    const val MAX_PER_CHAPTER = 30

    /** Auto snapshots are spaced at least this far apart per chapter. */
    const val AUTO_INTERVAL_MS = 10 * 60 * 1000L
}
