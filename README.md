# Kamus — Offline Indonesian–English Dictionary

**Kamus** is a fast, modern Android dictionary app for bidirectional **Indonesian ↔ English (`ID ↔ EN`)** lookup, built with Kotlin and Jetpack Compose. It works offline out of the box with a built-in starter lexicon and supports a one-tap downloadable **90,497-entry** full SQLite dictionary pack.

---

## Features

- **Fast Bidirectional Lookup (`ID ↔ EN`)**: Smart ranking across exact matches, inflection redirects (e.g., *berlari → lari*, *went → go*), B-tree index prefix range scans, FTS4 full-text search, and typo suggestions with an in-memory LRU cache.
- **Rich Word Details**: Headword, IPA pronunciation, part of speech, verb forms strip, bilingual example sentences, synonyms/antonyms, homograph navigation, and saveable bookmarks.
- **Offline Pronunciation (TTS)**: Dedicated **Listen English** and **Listen Indonesian** buttons at the bottom of the word detail screen powered by Android's built-in `TextToSpeech` engine, with per-language status feedback and softer tonal styling.
- **Optional Online Translation Fallback**: When a word or phrase isn't found offline, Kamus can look up an `EN ↔ ID` translation using Firebase AI Logic with in-memory response caching.
- **Instant Search Experience**: Debounced querying with smooth fade transitions, auto-focused keyboard on first launch, and a subtle one-shot opening glow animation drawn purely in the Compose draw phase.
- **Bilingual UI & Theming**: Switch between English and Bahasa Indonesia UI labels and **System / Light / Dark** Material 3 themes.
- **Recent Lookups & Bookmarks**: Persistent Room-backed history (with quick clear action) and saved bookmarks stored separately from the dictionary pack so pack updates never erase user data.

---

## Offline Dictionary Pack

Kamus ships with a lightweight built-in **200-entry starter seed** so the APK stays small and immediately usable. From **Setting → Offline Dictionary Pack**, you can upgrade anytime with zero storage permissions:

| Metric | Value |
| :--- | :--- |
| Pack Version | `2.0.0` |
| Entries | `90,497` |
| Inflections | `104,212` |
| Download Size | `~30.3 MB` (`31,728,483` bytes `.db.gz`) |
| Unpacked Size | `~72.3 MB` (`75,796,480` bytes SQLite `.db`) |
| Integrity Check | SHA-256 checksum + read-only SQLite & FTS4 probe |

You can either:
1. **Download the default pack** directly from [GitHub Releases](https://github.com/rhdev-studio/kamus/releases/download/v1.0.0/dict_full.db.gz).
2. **Fetch a custom HTTPS `manifest.json`** pointing to your own hosted pack.
3. **Import a local `.db` or `.db.gz` file** using Android's system file picker.

Packs are stored in app-private `noBackupFilesDir`, verified before activation, and atomically swapped in without touching your bookmarks or search history.

---

## Project Structure

```text
.
├── app/src/main/java/com/example/
│   ├── ai/                 # Optional online EN↔ID translation fallback (Firebase AI Logic)
│   ├── data/
│   │   ├── db/             # Room database, DAOs, entities, FTS4 setup
│   │   ├── pack/           # Downloadable/importable read-only SQLite pack manager
│   │   ├── prefs/          # DataStore user preferences (theme, UI language, search settings)
│   │   ├── repo/           # Dictionary repository, ranking, caching, history & bookmarks
│   │   └── seed/           # Built-in 200-entry starter dictionary seed
│   ├── di/                 # Manual AppContainer dependency wiring
│   ├── tts/                # Offline Android TextToSpeech manager
│   └── ui/
│       ├── components/     # Search bar, glow animation, shared UI components
│       ├── i18n/           # English & Bahasa Indonesia UI strings
│       ├── screens/        # Search, Word Detail, Bookmarks, History, Setting screens
│       ├── theme/          # Material 3 color scheme, semantic tokens, typography
│       └── vm/             # ViewModels & StateFlow UI state
└── etl/                    # Python ETL toolkit to build & validate offline packs
```

---

## Tech Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose, Material 3, edge-to-edge layouts
- **Navigation**: Navigation Compose
- **Local Storage**: Room (SQLite + FTS4) & Jetpack DataStore Preferences
- **Concurrency**: Kotlin Coroutines & Flow (`StateFlow`, `collectAsStateWithLifecycle`)
- **Audio**: Android `TextToSpeech` (offline device voices)
- **Online Fallback**: Firebase AI Logic & Firebase App Check
- **Build**: Gradle (Kotlin DSL), Version Catalog, KSP

---

## Getting Started

### Prerequisites
- Android Studio (latest stable)
- JDK 11+
- Android SDK targeting API 37 (`minSdk 24`, `targetSdk 37`)

### Build & Run
1. Clone this repository and open it in Android Studio.
2. Sync Gradle and run the `app` configuration on a device or emulator.
3. Or build from the command line:
   ```bash
   ./gradlew :app:assembleDebug
   ```

> **Note on Online Translation Fallback:** The project uses Firebase AI Logic (`google-services.json`) and App Check. Offline search, starter seed, downloadable dictionary packs, bookmarks, history, and Text-to-Speech work without configuring online translation.

---

## Building Custom Dictionary Packs

The `etl/` directory includes a pure Python 3.9+ toolkit (no `pip install` required) to generate and validate your own `dict_full.db`, `dict_full.db.gz`, and `manifest.json`. See [`etl/README.md`](etl/README.md) for full instructions.

---

## Data Sources & Licenses

The downloadable dictionary pack aggregates open-source linguistic corpora:

| Source | License |
| :--- | :--- |
| [Kaikki.org](https://kaikki.org/) (Wiktionary JSONL, EN & ID) | CC BY-SA 4.0 |
| [WordNet Bahasa](https://github.com/wn-msa/wn-msa) (`I` / `B` Indonesian-tagged entries) | MIT |
| [FreeDict](https://freedict.org/) (`eng-ind`, `ind-eng` TEI XML) | GPL / CC BY-SA |

---

## License

Ensure any redistributed dictionary packs comply with the attribution and share-alike terms of the upstream corpora listed above.
