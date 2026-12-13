package com.novelune.data.local.seed

import com.novelune.data.local.dao.BibleDao
import com.novelune.data.local.dao.BookDao
import com.novelune.data.local.dao.ChapterDao
import com.novelune.data.local.dao.DailySessionDao
import com.novelune.data.local.entity.BibleEntryEntity
import com.novelune.data.local.entity.BookEntity
import com.novelune.data.local.entity.ChapterEntity
import com.novelune.data.local.entity.DailySessionEntity
import com.novelune.domain.helpers.daysAgoKey
import com.novelune.domain.model.BibleType
import com.novelune.domain.model.ChapterStatus
import com.novelune.domain.model.Genre

/**
 * First-run demo data: a shelf of three books with chapters, story-bible
 * entries and ten days of word counts so no screen ever looks empty.
 */
object SeedData {

    suspend fun seed(
        bookDao: BookDao,
        chapterDao: ChapterDao,
        bibleDao: BibleDao,
        dailyDao: DailySessionDao,
        penName: String
    ) {
        val now = System.currentTimeMillis()

        // ---- Books
        val hollowTideId = bookDao.insert(
            BookEntity(
                title = "The Hollow Tide",
                penName = penName,
                genre = Genre.Fantasy.name,
                coverMotif = Genre.Fantasy.motif.name,
                coverSeed = 17,
                createdAt = now - 30L * 24 * 60 * 60 * 1000,
                updatedAt = now - 3L * 24 * 60 * 60 * 1000
            )
        )
        val casaAzulId = bookDao.insert(
            BookEntity(
                title = "Midnight at Casa Azul",
                penName = penName,
                genre = Genre.Mystery.name,
                coverMotif = Genre.Mystery.motif.name,
                coverSeed = 42,
                createdAt = now - 40L * 24 * 60 * 60 * 1000,
                updatedAt = now - 1L * 24 * 60 * 60 * 1000
            )
        )
        val hourglassId = bookDao.insert(
            BookEntity(
                title = "The Hourglass Coast",
                penName = penName,
                genre = Genre.Drama.name,
                coverMotif = Genre.Drama.motif.name,
                coverSeed = 7,
                createdAt = now - 60L * 24 * 60 * 60 * 1000,
                updatedAt = now
            )
        )

        // ---- Chapters
        val hollowTideChapters = listOf(
            ChapterEntity(
                bookId = hollowTideId,
                title = "A Letter from the Tide",
                content = """The lighthouse keeper's daughter found the letter beneath the tide line, folded small and gone soft at the corners. It was addressed to her the way a lullaby is - slowly, and without asking.

Inside, the words were not a message at all but a question. Who keeps the light when the light is the brightest thing in the room? She sat with the letter on her knee and listened to the night do its long arithmetic.""",
                sortOrder = 0,
                status = ChapterStatus.Done.name,
                updatedAt = now - 7L * 24 * 60 * 60 * 1000
            ),
            ChapterEntity(
                bookId = hollowTideId,
                title = "The Tide Remembers",
                content = """Every tide keeps a copy of itself. The one that came with the storm carried the names of everyone who had ever denied what they were. She followed the whispers inland, past the dune grass, toward the place the tide had taught her to fear.

The town did not look up. The town rarely did. Only the gulls, circling over the chapel, turned an unsettling kind of attention toward the dusk.""",
                sortOrder = 1,
                status = ChapterStatus.Revision.name,
                updatedAt = now - 2L * 24 * 60 * 60 * 1000
            ),
            ChapterEntity(
                bookId = hollowTideId,
                title = "What the Light Holds",
                content = """The sea is a very good listener, and a very bad friend. By the time she reached the top of the cliff, she had learned the shape of the lie that kept the hollow tide from returning.

She did not decide yet what to do with it. Some questions keep better company in the dark.""",
                sortOrder = 2,
                status = ChapterStatus.Draft.name,
                updatedAt = now - 3L * 60 * 60 * 1000
            )
        )
        hollowTideChapters.forEach { chapterDao.insert(it) }

        val casaAzulChapters = listOf(
            ChapterEntity(
                bookId = casaAzulId,
                title = "The Quiet House",
                content = """Casa Azul was the kind of house that seemed to listen back. Every hallway had the temperature of a held breath, and every picture on the wall had been rearranged in exactly the same way.

The first thing the detective noticed was the silence. The second was the dust, which was not a shrug of dust. It was a handwriting.""",
                sortOrder = 0,
                status = ChapterStatus.Done.name,
                updatedAt = now - 5L * 24 * 60 * 60 * 1000
            ),
            ChapterEntity(
                bookId = casaAzulId,
                title = "A Note on the Table",
                content = """The note said a single word - Wait. It was printed in ink that dried before she touched it, and under the ink, the table looked exactly as if it had been waiting there for her.

She copied the word on the back of her hand and went to find the one person who knew what the ink meant.""",
                sortOrder = 1,
                status = ChapterStatus.Draft.name,
                updatedAt = now - 1L * 24 * 60 * 60 * 1000
            )
        )
        casaAzulChapters.forEach { chapterDao.insert(it) }

        val hourglassChapters = listOf(
            ChapterEntity(
                bookId = hourglassId,
                title = "Salt and Feathers",
                content = """The hourglass is never exactly the truth, but it is the closest the coast can get to one. Elena stood on the ridge and let the salt wind pick up her feathered coat like a page that had a story to tell.

Below her, the lighthouse kept its patient time. Above her, the sky kept one of its own.""",
                sortOrder = 0,
                status = ChapterStatus.Revision.name,
                updatedAt = now - 2L * 24 * 60 * 60 * 1000
            )
        )
        hourglassChapters.forEach { chapterDao.insert(it) }

        // ---- Story Bible entries
        val bibleEntries = listOf(
            BibleEntryEntity(bookId = hollowTideId, type = BibleType.Worldbuilding.name, title = "The Hollow Tide", summary = "A coast where the sea rewrites memories that are denied.", notes = "The tide is never violent - it only answers.", sortOrder = 0),
            BibleEntryEntity(bookId = hollowTideId, type = BibleType.Characters.name, title = "The Lit Keeper's Daughter", summary = "A restless apprentice who hears the tide in her sleep.", notes = "She cannot hear or speak the tide without the letter.", sortOrder = 1),
            BibleEntryEntity(bookId = hollowTideId, type = BibleType.Plot.name, title = "Three acts, one question", summary = "Will she answer the tide's question or refuse it?", notes = "Act 3 ends with the keeper's daughter choosing to open the light.", sortOrder = 2),
            BibleEntryEntity(bookId = hollowTideId, type = BibleType.Themes.name, title = "Denial", summary = "What is left unsaid shapes the coast better than what is said.", notes = "Motif: the unseen light.", sortOrder = 3),
            BibleEntryEntity(bookId = hollowTideId, type = BibleType.Elements.name, title = "The letter", summary = "A small object carrying an unanswerable question.", notes = "Its ink is always one step ahead of the reader.", sortOrder = 4),

            BibleEntryEntity(bookId = casaAzulId, type = BibleType.Worldbuilding.name, title = "Casa Azul", summary = "A home that preserves the past rather than forgetting it.", notes = "The house rearranges its furniture to remember.", sortOrder = 0),
            BibleEntryEntity(bookId = casaAzulId, type = BibleType.Characters.name, title = "The Detective", summary = "Not afraid of silence; fascinated by it.", notes = "Her gloves stay on the whole time.", sortOrder = 1),
            BibleEntryEntity(bookId = casaAzulId, type = BibleType.Plot.name, title = "The quiet room", summary = "Find the keeper of the note.", notes = "The clue is always written on a surface.", sortOrder = 2),
            BibleEntryEntity(bookId = casaAzulId, type = BibleType.Themes.name, title = "Between the words", summary = "Meaning lives in the gap between two sentences.", notes = "Motif: the single printed word.", sortOrder = 3),
            BibleEntryEntity(bookId = casaAzulId, type = BibleType.Elements.name, title = "The ink", summary = "Dries before it is touched.", notes = "It leaves no smudges, only settlements.", sortOrder = 4),

            BibleEntryEntity(bookId = hourglassId, type = BibleType.Worldbuilding.name, title = "The Hourglass Coast", summary = "A stretch of coast shaped like sand in an impossible hourglass.", notes = "The tide is also a rhythm here.", sortOrder = 0),
            BibleEntryEntity(bookId = hourglassId, type = BibleType.Characters.name, title = "Elena", summary = "A lighthouse walker who can read the wind.", notes = "She names her birds.", sortOrder = 1),
            BibleEntryEntity(bookId = hourglassId, type = BibleType.Plot.name, title = "The ridge", summary = "Hold the light, or watch it go dark.", notes = "Act 2 is told entirely from above.", sortOrder = 2),
            BibleEntryEntity(bookId = hourglassId, type = BibleType.Themes.name, title = "Time as witness", summary = "The hourglass is never exactly the truth.", notes = "Motif: salt and feathers.", sortOrder = 3),
            BibleEntryEntity(bookId = hourglassId, type = BibleType.Elements.name, title = "The feathered coat", summary = "A symbol of the years it covers.", notes = "Feathers never stay where they were put.", sortOrder = 4)
        )
        bibleEntries.forEach { bibleDao.insert(it) }

        // ---- Daily sessions (last 10 days, warm start for streak + goal)
        val sample = mapOf(
            0 to 640, 1 to 420, 2 to 810, 3 to 390, 4 to 550,
            5 to 0, 6 to 700, 7 to 460, 8 to 610, 9 to 480
        )
        sample.forEach { (offset, words) ->
            dailyDao.upsert(DailySessionEntity(date = daysAgoKey(offset), wordsWritten = words))
        }
    }
}
