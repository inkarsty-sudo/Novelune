# Novelune

A fully offline Android app for novel-writing. Plan, write and keep your world consistent.

**New moon, new story.**

Novelune is a Material 3 Expressive-style showcase: playful shape morphs, springy motion,
wavy progress indicators, and hand-crafted flat vector illustration. Midnight-desk mood,
teal ink, sparkles, quills and flying papers.

## Features

- **Onboarding** — Welcome screen with language chips and an inline pen-name step.
- **Home** — Greeting, hero bookshelf illustration, daily word goal (wavy progress bar),
  recent chapters, quick-create card.
- **Editor** — Inline-editable title, genre dropdown chip, distraction-free serif editor
  (Literata), debounced autosave, Save → check pill morph, floating formatting toolbar,
  word-count pill, Chapters & Preview pills, full-bleed focus mode.
- **Chapters** — Add / rename / delete / reorder (drag), Draft · Revision · Done chips.
- **Story Bible** — Worldbuilding, Characters, Plot Overview, Themes & Motifs, Important
  Elements — collapsible, with an inline detail editor and a 0/1000 notes card, plus a
  full reader-style view.
- **Library** — 2-column cover grid, search, sort, long-press multi-select with morphing
  flat checkboxes and bulk delete.
- **Stats** — 7/30-day daily words bar chart, streak sparkle counter, per-book totals.
- **Settings** — Pen name, daily goal stepper, language, export to Markdown (SAF), about card.

## Tech

Kotlin · Jetpack Compose (single-activity) · Navigation Compose · Room (offline
persistence) · DataStore (preferences) · Coroutines + Flow · ViewModel · WorkManager
(periodic Markdown export) / manual DI. No network, no accounts, no backend.

- **minSdk 26** · targetSdk 35 · Compose Material 3 (dark-first)
- Dark palette: `#0B1A22` background, `#14303A` surface container, `#58DAD9` primary
- Typography: Fredoka (SemiBold) display · Nunito (SemiBold) body · Literata (serif) editor
- Shape system: cards 24–28dp radius, pill buttons, sheets 32dp top radius
- All illustration is hand-crafted flat Canvas / Path vector — never photos/bitmaps

## Running

1. **Android Studio** → **File → Open** → select the `Novelune` folder. Let Gradle sync.
2. Or build from the CLI:
   ```bash
   ./gradlew :app:assembleDebug     # or: ./gradlew :app:installDebug
   ```
3. The project uses the Gradle wrapper properties at `gradle/wrapper/gradle-wrapper.properties`
   (Gradle 8.11.1). The wrapper jar is intentionally not committed — generate it once with
   your local Gradle install (`gradle wrapper`) or let Android Studio do it on first sync.

Requires JDK 17 and Android SDK 35. No API keys, no network access required.

## Project structure

```
app/src/main/java/com/novelune/
├── data/           # Room DAOs, entities, repository, DataStore prefs, seed, worker
│   ├── local/      # AppDatabase, entities, DAOs, seed
│   ├── prefs/      # DataStorePrefs
│   ├── repository/ # NoveluneRepository (entity ↔ domain mapping, word-delta tracking)
│   └── worker/     # AutosaveExportWorker (periodic Markdown export)
├── domain/
│   ├── model/      # Book, Chapter, BibleEntry, DailySession, Genre, ChapterStatus, …
│   └── helpers/    # DateKey / greeting / friendly date helpers
├── di/             # AppContainer (manual DI, no Hilt)
├── ui/
│   ├── components/  # Pill/AppCard/StatusChip/Accordion/FlatCheckbox/Morph/WavyProgress/SparkleLoader/Confetti
│   ├── illustration/ # WriterAtDesk, BookshelfScene, OpenBookScene, FlyingPapersScene, BookCover, Sparkle
│   ├── nav/         # NoveluneNav (NavHost + bottom navigation)
│   ├── screen/      # Onboarding / Home / NewBook / Editor / Chapters / Bible / Library / Stats / Settings
│   └── theme/      # NoveluneTheme, NoveluneColors, NoveluneTypography, NoveluneShapes, MotionTokens
└── MainActivity.kt / NoveluneApp.kt
```

## Screen-by-screen checklist

See the in-repo README above; the full walkthrough lives in the repo root at
`README.md` — every screen has an offline seed (three books with chapters, story-bible
entries and ten days of word counts) so no screen is ever empty.

- [ ] Onboarding — Welcome step → Pen-name step (skip and continue both work)
- [ ] Home — greeting by pen name, hero bookshelf, create card, goal strip, books, chapters
- [ ] Editor — title edit, autosave flash pill, formatting toolbar, focus mode,
      chapters sheet, preview reader, word-count pill
- [ ] Chapters — add / rename / delete / reorder / status chips
- [ ] Story Bible — sections, inline detail editor, notes counter, reader view
- [ ] Library — search, sort, multi-select + bulk delete
- [ ] Stats — chart window toggle, streak, per-book totals
- [ ] Settings — pen name, daily goal stepper, language, Markdown export (SAF)

## Licenses

The three bundled fonts (Fredoka, Nunito, Literata) are licensed under the SIL Open Font
License; see `fonts/OFL-*.txt`. The app is released under the MIT license (see LICENSE).
