# Novelune

A fully offline Android app for novel-writing. Plan, write and keep your world consistent.

**New moon, new story.**

Novelune is a Material 3-inspired, dark-first showcase: springy motion,
playful shapes, and a calm midnight-desk mood with teal ink.

## Features

- **Onboarding** — Welcome screen with a beta chip, an inline pen-name step, and a wavy
  divider.
- **Book onboarding** — One page per piece of book info: name → cover → genre(s) → writing
  mode (write directly, or guided writing with characters, description, synopsis and
  setting pages); guided answers are seeded into the Story Bible.
- **Home** — Greeting with a daily writing nudge, hero illustration, continue-writing card
  (resumes the last opened book), daily word goal (linear progress), quick-create card,
  horizontal books row, recent chapters.
- **Editor** — The text field is the whole screen: floating back / chapter-pill /
  parameters controls over a full-bleed serif page (Literata). A **parameters** sheet
  (top right) holds chapter status, text size, line spacing, margins, formatting,
  book details and actions;
  a right-edge handle opens a **Niagara-style tools drawer** — an alphabetical list
  (Backlog, Chapters, Find & replace, Focus, New chapter, Plan, Preview, Proofread, Spell check,
  Search, Spell check, Stats, Story Bible, Style analysis, Timer, Versions) with an A–Z edge
  scrubber. Find & replace supports
  regex, match case and replace-all; Proofread reads the chapter aloud (TTS with speed
  control); Style analysis reports Flesch readability, sentence stats and overused
  words. **Search** looks across every chapter with highlighted snippets and
  jump-to-match (optionally filtered by tag), **Backlog** collects ideas for future
  scenes, chapters take up to 8 labels, and a pomodoro **Timer** runs focus sprints
  with a daily completed counter. **Versions** keeps a rolling timeline of full-text
  snapshots for every chapter — autosaves stamp one every few minutes, “Save snapshot
  now” takes one before a rewrite, and any snapshot restores in a tap (the text being
  replaced is snapshotted first, so restoring is never destructive). Plus focus mode,
  debounced autosave, keyboard shortcuts (Ctrl+B/I/U, Ctrl+Z/Y) and reader preview.
- **Chapters** — Add / rename / delete / reorder (drag), Draft · Revision · Done chips.
- **Story Bible** — Worldbuilding, Characters, Plot Overview, Themes & Motifs, Important
  Elements — collapsible, with an inline detail editor and a persistent 0/1000 notes card,
  plus a full reader-style view.
- **Library** — 2-column cover grid, search, sort, long-press multi-select with flat
  checkboxes and bulk delete.
- **Search the whole library** — the magnifier on Home and Library opens one search field
  that scans every chapter's text, every book title and the whole Story Bible at once.
  Hits show a highlighted snippet and jump straight to that chapter in the editor
  (optionally narrowed with All · Chapters · Books · Bible chips).
- **Inspire** — a writer's-block panel in the tools drawer (I): shuffled writing
  prompts, random character names and plot tropes, all bundled offline
- **Chapter tools** — from the book card: duplicate a chapter (copy + content),
  share it as plain text, or export it as a Markdown file; backlog ideas promote
  to real chapters with one tap (the idea leaves the queue)
- **Export a whole book as Markdown** — from the home card's ⋮ menu; the editor
  search summary now reports the total words living in the matched chapters
- **Book targets** — set a word goal per book (None / 25k / 50k / 100k); the home card
  shows a progress bar with `12.3k / 50k words`, the parameters sheet shows the live count
- **Achievements** — nine unlockable badges (first story, word milestones, streaks, sprint
  totals, archivist) that light up as your stats qualify; stored offline
- **Sprint history** — every finished focus sprint is logged (last 50) with its length and
  end time; the Pomodoro panel lists the recent five under "Recent sprints"
- **Stats** — 7/30-day daily words bar chart, 12-week activity heatmap, reading-time
  estimate, streak counter, all-time total, per-book totals.
- **Appearance** — System / Dark / Light theme with a true-black **AMOLED** option;
  Material 3 Expressive foundations: hand-tuned spring/easing motion tokens,
  a unified shape scale (14/20/24/28dp cards, fields, sheets), and animated
  screen transitions (rise + scale in, ease away out); press-scale feedback on
  every tap target, slide/fade panels, sheet and drawer, cascading heatmap and
  staggered stat bars, animated counters and save toast
  (Settings → Appearance); the teal identity and all cover artwork carry over.
- **EPUB export** — build a real EPUB 3 e-book from any book (Settings → Export, or the
  home card's ⋮ menu): title page, contents, one XHTML file per chapter and a serif
  stylesheet, written fully offline with no third-party library.
- **Expressive motion** — a drifting **aurora glow** sits behind Home, Library,
  Chapters, Search and Onboarding; cards, book rows and search hits rise in with a
  stagger; the hero scene parallaxes as you scroll with twinkling stars over it; the
  editor's tools handle breathes, the write button wears a pulsing halo and tilts on
  press; counters (daily words, editor word count) spring into place; completed goal
  bars get a light **sheen sweep**, and chips pop when selected. Every new animation
  honours the system "remove animations" setting.
- **Editorial design pass** — every page now shares one scaffold: a vertical wash that
  fades from the surface tone into the midnight background, an aurora glow near the top,
  a small sparkle-marked eyebrow above a large display title, and sparkle section
  headings. The library header puts search and sort in circular icon pills (the active
  sort is check-marked) and book cards carry an uppercase genre tag; Home leads with the
  day's editorial date. Secondary and dim text were re-tuned to clear WCAG AA in dark,
  light and AMOLED, and the type scale gained a compact 10sp label for meta rows.
- **Settings** — Full JSON **backup & restore** (whole library in one file), keep-screen-awake
  and privacy (no-screenshot) toggles, editor shortcut cheat sheet; pen name, daily goal
  stepper, custom genres (create your own labels — they
  appear in every genre picker), export to Markdown per book (SAF), export to EPUB per book
  (SAF), import a Markdown file as a new book (SAF — `# ` title, `## ` chapters, round-trips
  with export), about card.

## Tech

Kotlin · Jetpack Compose (single-activity) · Navigation Compose · Room (offline
persistence) · DataStore (preferences) · Coroutines + Flow · ViewModel · WorkManager
(periodic Markdown export) / manual DI. No network, no accounts, no backend.

- **minSdk 26** · targetSdk 35 · Compose Material 3 (dark-first)
- Dark palette: `#0B1A22` background, `#14303A` surface container, `#58DAD9` primary
- Typography: Fredoka (SemiBold) display 42/34sp · Nunito (SemiBold) body 16/14/12sp ·
  Literata (serif) editor · labels 13/11/10sp, tightened tracking on display and titles
- Shape system: cards 24–28dp radius, pill buttons, sheets 32dp top radius
- Hero illustrations are flat-style raster art tuned to the dark palette; covers are
  drawn in code from the book's genre motif + seed

## Running

1. **Android Studio** → **File → Open** → select the `Novelune` folder. Let Gradle sync.
2. Or build from the CLI:
   ```bash
   ./gradlew :app:assembleDebug     # or: ./gradlew :app:installDebug
   ```
3. A complete Gradle wrapper (8.11.1) is committed in this repository — `gradlew`,
   `gradlew.bat` and `gradle/wrapper/gradle-wrapper.jar` all ship with the source tree.

Requires JDK 17 and Android SDK 35 (compileSdk/targetSdk 35). No API keys, no network
access required by the app itself.

## Building & installing

- **GitHub Actions** runs on every push to `main`/`arena/**` and every pull request:
  it builds `app-debug.apk` (`.github/workflows/build-apk.yml`) and uploads it as an
  artifact named `app-debug`.
- Download the artifact from the workflow run (Actions tab → pick the run → Artifacts),
  or download the APK attached to the latest GitHub release.
- Install it on a phone or emulator: `adb install app-debug.apk`, or copy the APK to the
  device and open it. Because this is a debug-signed APK, Android will ask for “install
  from unknown sources” once. The app is fully offline — no accounts or network required.
- Debug APKs are not code-signed for production distribution. Release builds require a
  signing keystore (`app/build.gradle.kts` release block) — we never commit signing
  material.

## Project structure

```
app/src/main/java/com/novelune/
├── data/           # Room DAOs, entities, repository, DataStore prefs, seed, worker
│   ├── local/      # AppDatabase, entities, DAOs, seed
│   ├── prefs/      # DataStorePrefs
│   ├── repository/ # NoveluneRepository (entity ↔ domain mapping, word-delta tracking)
│   └── worker/     # AutosaveExportWorker (periodic Markdown export)
├── domain/
│   ├── model/      # Book, Chapter, ChapterVersion, BibleEntry, DailySession, Genre, …
│   └── helpers/    # date helpers, Markdown import, EPUB builder
├── di/             # AppContainer (manual DI, no Hilt)
├── ui/
│   ├── components/  # Pill/AppCard/StatusChip/Accordion/FlatCheckbox/Morph/WavyProgress/SparkleLoader/Confetti
│   ├── illustration/ # WriterAtDesk, BookshelfScene, OpenBookScene, FlyingPapersScene, BookCover, Sparkle
│   ├── nav/         # NoveluneNav (NavHost + bottom navigation)
│   ├── screen/      # Onboarding / BookOnboarding / Home / Editor / Chapters / Bible / Library / Stats / Settings
│   └── theme/      # NoveluneTheme, NoveluneColors, NoveluneTypography, NoveluneShapes, MotionTokens
└── MainActivity.kt / NoveluneApp.kt
```

## Screen-by-screen checklist

See the in-repo README above; the full walkthrough lives in the repo root at
`README.md` — every screen has an offline seed (three books with chapters, story-bible
entries and ten days of word counts) so no screen is ever empty.

- [ ] Onboarding — Welcome step → Pen-name step (skip and continue both work)
- [ ] Book onboarding — name → cover → genre(s) → mode (direct | guided) → guided pages → create
- [ ] Home — greeting by pen name, hero illustration, resume card, create card, goal strip, books, chapters
- [ ] Editor — full-screen text field, parameters sheet, Niagara-style tools drawer with
      edge scrubber, find & replace (regex), book-wide search + tags + backlog, TTS
      proofreading, style analysis, pomodoro timer, focus mode, autosave, shortcuts
- [ ] Chapters — add / rename / delete / reorder / status chips
- [ ] Story Bible — sections, inline detail editor, notes counter, reader view
- [ ] Library — search, sort, multi-select + bulk delete
- [ ] Stats — chart window toggle, 12-week activity heatmap, reading time, streak,
      all-time total, per-book totals
- [ ] Settings — pen name, daily goal stepper, theme + AMOLED, custom genres, Markdown export (SAF, per
      book), Markdown import

## Licenses

The three bundled fonts (Fredoka, Nunito, Literata) are licensed under the SIL Open Font
License; see `fonts/OFL-*.txt`. The app is released under the MIT license (see LICENSE).
