package com.novelune.domain.model

/** Gamified writing milestones — evaluated from stats, persisted as ids. */
data class Achievement(val id: String, val title: String, val description: String)

object Achievements {
    val all: List<Achievement> = listOf(
        Achievement("first_book", "First story", "Create your first book"),
        Achievement("words_10k", "Wordsmith", "Credit 10,000 written words"),
        Achievement("words_50k", "Novelist", "Credit 50,000 written words"),
        Achievement("words_100k", "Bestseller", "Credit 100,000 written words"),
        Achievement("streak_7", "Week of words", "Write 7 days in a row"),
        Achievement("streak_30", "Unstoppable", "Write 30 days in a row"),
        Achievement("chapters_50", "Prolific", "Hold 50 chapters"),
        Achievement("sprints_25", "On the clock", "Finish 25 focus sprints"),
        Achievement("backup_1", "Archivist", "Export a full backup")
    )

    /** Ids of every achievement the given stats satisfy. */
    fun satisfied(
        totalWords: Int,
        streak: Int,
        chapters: Int,
        sprints: Int,
        books: Int,
        hasBackup: Boolean
    ): List<String> = buildList {
        if (books >= 1) add("first_book")
        if (totalWords >= 10_000) add("words_10k")
        if (totalWords >= 50_000) add("words_50k")
        if (totalWords >= 100_000) add("words_100k")
        if (streak >= 7) add("streak_7")
        if (streak >= 30) add("streak_30")
        if (chapters >= 50) add("chapters_50")
        if (sprints >= 25) add("sprints_25")
        if (hasBackup) add("backup_1")
    }
}
