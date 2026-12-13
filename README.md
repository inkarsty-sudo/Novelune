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
3. A complete Gradle wrapper (8.11.1) is committed in this repository — `gradlew`,
   `gradlew.bat` and `gradle/wrapper/gradle-wrapper.jar` all ship with the source tree.

Requires JDK 17 and Android SDK 35 (compileSdk/targetSdk 35). No API keys, no network
access required by the app itself.

## Building & installing

- **GitHub Actions** runs on every push to `main`/`arena/**` and every pull request:
  it builds `app-debug.apk` (`.github/workflows/build-apk.yml`) and uploads it as an
  artifact named `app-debug`.
- Download the artifact from the workflow run (Actions tab → pick the run → Artifacts),
  or use the first release attached to the v0.1.0 release.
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
