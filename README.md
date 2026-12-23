# Novelune

An offline-first Android app for novel-writing. Plan, write and keep your world consistent; optional AI assistance requires an internet connection and your own provider key.

**New moon, new story.**

Novelune is a Material 3-inspired, dark-first showcase: springy motion,
playful shapes, and a calm midnight-desk mood with teal ink.

## Features

- **Onboarding** — Welcome screen with a beta chip, an inline pen-name step, and a wavy
  divider.
- **Book onboarding** — One page per piece of book info: name → cover → genre(s) → writing
  mode (write directly, or guided writing with characters, description, synopsis and
  setting pages); guided answers are seeded into the Story Bible.
- **Home** — Greeting, hero illustration, continue-writing card (resumes the last opened
  book), daily word goal (linear progress), quick-create card, horizontal books row,
  recent chapters.
- **Editor** — The text field is the whole screen: floating back / chapter-pill /
  parameters controls over a full-bleed serif page (Literata). A **parameters** sheet
  (top right) holds chapter status, text size, line spacing, margins, formatting,
  book details and actions;
  a right-edge handle opens a **Niagara-style tools drawer** — an alphabetical list
  (Backlog, Chapters, Find & replace, Focus, New chapter, Plan, Preview, Proofread, Spell check,
  Search, Spell check, Stats, Story Bible, Style analysis, Timer) with an A–Z edge
  scrubber. Find & replace supports
  regex, match case and replace-all; Proofread reads the chapter aloud (TTS with speed
  control); Style analysis reports Flesch readability, sentence stats and overused
  words. Its revision checklist estimates reading and speaking time, counts unique words
  and long paragraphs, and flags adjacent repeated words for review. **Search** looks across every chapter with highlighted snippets and
  jump-to-match (optionally filtered by tag), **Backlog** collects ideas for future
  scenes, chapters take up to 8 labels, and a pomodoro **Timer** runs focus sprints
  with a daily completed counter. Plus focus mode, debounced autosave, keyboard
  shortcuts (Ctrl+B/I/U, Ctrl+Z/Y) and reader preview.
- **Chapters** — Add / rename / delete / reorder (drag), Draft · Revision · Done chips.
- **Story Bible** — Worldbuilding, Characters, Locations, Items, Factions, Plot Overview,
  Themes & Motifs, Important Elements — collapsible, with a persistent 0/1000 notes card
  and a full reader-style view.
- **Story database** — every Bible entry has its own autosaved page: a profile suited to
  its kind (role, goal, fear… for characters; region, history… for places), your own custom
  fields, aliases, a status (Alive / Dead / Missing…), relationships to other entries
  ("Mira · mentor of · Aldric"), and the chapters it appears in — found automatically by
  name or alias, or linked by hand. Tap a chapter to open it in the editor.
- **Timeline** — story events in the order they happen, with free-text dates, the entries
  involved and the chapter that tells them.
- The editor's Story Bible panel lists who and what appears **in this chapter**.
- **Library** — 2-column cover grid, search, sort, long-press multi-select with flat
  checkboxes and bulk delete.
- **Inspire** — a writer's-block panel in the tools drawer (I): shuffled writing
  prompts, random character names and plot tropes, all bundled offline
- **Chapter tools** — from the book card: duplicate a chapter (copy + content),
  share it as plain text, or export it as a Markdown file; backlog ideas promote
  to real chapters with one tap (the idea leaves the queue)
- **Export a whole book as Markdown** — from the home card's ⋮ menu; the editor
  search summary now reports the total words living in the matched chapters
- **Local snapshots** — create, name, restore or delete up to 30 library snapshots in
  Settings. Restore adds copies instead of overwriting books. Snapshots stay on-device
  and do not include preferences, chapter tags, plans, or cover image files; export
  a separate backup for safekeeping.
- **HTML export** — save a whole book as a standalone, printable HTML page with a linked
  table of contents. Manuscript text is escaped and kept as plain text, not rendered Markdown.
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
- **Settings** — Full JSON **backup & restore** (whole library in one file), keep-screen-awake
  and privacy (no-screenshot) toggles, editor shortcut cheat sheet; pen name, daily goal
  stepper, custom genres (create your own labels — they
  appear in every genre picker), export to Markdown per book (SAF), import a Markdown file
  as a new book (SAF — `# ` title, `## ` chapters, round-trips with export), about card.

## Optional AI assistant

Open **AI assistant** in the editor tools drawer. Enter your own API key, model name,
and HTTPS OpenAI-compatible **chat completions** URL (the default is OpenAI's). Select
an action or use a custom instruction, then choose no manuscript context, the selected
text, or the current chapter. Select text in the editor before opening the panel.
Tap **Send to provider** to make a request, review the result, and copy it if useful.
No text is sent automatically. Context is limited to 40,000 characters per request.

Tick **Include story notes** to add what your Story Bible knows about everyone and
everything named in the text or your instructions — profile, relationships and timeline
events. The panel lists whose notes would be sent; nobody else's are.

The endpoint and model are remembered. Your key is only kept if you tick **Remember key on
this phone**: it is then encrypted with the Android Keystore, and never part of a backup.
Only use an endpoint you trust: it receives your key, instruction, selected context and
any story notes you include. Provider privacy policies, rate
limits, and charges apply. HTTPS is required and redirects are blocked. Native
Anthropic/Google protocols, multiple profiles, streaming, quotas and cloud
collaboration are not included in this initial implementation.

## Tech

Kotlin · Jetpack Compose (single-activity) · Navigation Compose · Room (offline
persistence) · DataStore (preferences) · Coroutines + Flow · ViewModel · WorkManager
(periodic Markdown export) / manual DI. Core writing works offline; optional AI requests go directly to the configured provider. No Novelune account or backend.

- **minSdk 26** · targetSdk 35 · Compose Material 3 (dark-first)
- Dark palette: `#0B1A22` background, `#14303A` surface container, `#58DAD9` primary
- Typography: Fredoka (SemiBold) display · Nunito (SemiBold) body · Literata (serif) editor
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

Requires JDK 17 and Android SDK 35 (compileSdk/targetSdk 35). Core writing needs no API key or network access; the optional AI assistant needs both.

## Building & installing

- **GitHub Actions** runs on every push to `main`/`arena/**` and every pull request:
  it runs the unit tests and builds `app-debug.apk` (`.github/workflows/build-apk.yml`) and uploads it as an
  artifact named `app-debug`.
- Download the artifact from the workflow run (Actions tab → pick the run → Artifacts),
  or download the APK attached to the latest GitHub release.
- Install it on a phone or emulator: `adb install app-debug.apk`, or copy the APK to the
  device and open it. Because this is a debug-signed APK, Android will ask for “install
  from unknown sources” once. Core writing works offline; optional AI requests require network access and a provider key.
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
│   ├── model/      # Book, Chapter, BibleEntry, DailySession, Genre, ChapterStatus, …
│   └── helpers/    # DateKey / greeting / friendly date helpers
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
- [ ] Story Bible — sections, entry pages (profile, status, relationships, chapters), notes
      counter, reader view
- [ ] Timeline — add / edit / reorder / delete events, link entries and a chapter
- [ ] Library — search, sort, multi-select + bulk delete
- [ ] Stats — chart window toggle, 12-week activity heatmap, reading time, streak,
      all-time total, per-book totals
- [ ] Settings — pen name, daily goal stepper, theme + AMOLED, custom genres, Markdown export (SAF, per
      book), Markdown import

## Licenses

The three bundled fonts (Fredoka, Nunito, Literata) are licensed under the SIL Open Font
License; see `fonts/OFL-*.txt`. The app is released under the MIT license (see LICENSE).
