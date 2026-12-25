**English** | [简体中文](README.zh-CN.md)

# Lightnovel / Ka小说家

A local-first Android app for translating and reading Japanese light novels.

`main` now only maintains the Kotlin + Jetpack Compose native client. The legacy Web/Python implementation no longer participates in builds, tests, or releases; its final source code is kept only in the remote read-only archive branch:

- Archive branch: <https://github.com/Aknpa-Kacyraho/lightnovel/tree/archive/web>
- Current release: [v1.10.0](https://github.com/Aknpa-Kacyraho/lightnovel/releases/tag/v1.10.0)
- Changelog: [android/CHANGELOG.md](android/CHANGELOG.md)

## Current Version

Android **1.10.0** (versionCode 71):

- Four top-level entry points: bookshelf, discover, tasks, and settings.
- Local TXT / EPUB import, plus Kakuyomu and Shōsetsuka ni Narō search and download.
- DeepSeek and generic OpenAI-compatible translation endpoints, with model calibration, budgets, and background tasks.
- The reader supports font size, paper color, page-turn gestures, read-aloud, terminology annotations, query mode, and worldlines.
- Each book independently stores terminology, characters, chapter summaries, factual knowledge, translation versions, and reading progress.
- Backup export, backup import, compatibility with legacy Python backups, and verifiable restore.
- Opening the table of contents of an online book automatically syncs new chapters from the source site, adding only missing chapters without touching existing progress or translations.
- The task center shows translation failure reasons and paragraph progress within a chapter; reasons persist after restart.
- Release APKs are signed with a dedicated certificate; the signing private key and password never enter the repository.
- Undo is ignored on the task page; the reader adds accessibility descriptions for page numbers.
- The empty bookshelf has only one primary button, "Go to Discover"; backup reminders jump directly to the Data group in Settings;
  reader menus are grouped into Reading / Translation / Reference / Worldlines.
- Tablet/landscape body text is limited to 680dp wide; action rows wrap automatically under large fonts; the current chapter's word count is shown before translation.
- Reader paper color can follow the system; untranslated chapters no longer show a permanent notice; night-time body text is softer.
- Dark mode secondary text and labels are toned down, and card borders are lighter.
- Single-tap on the body toggles immersive mode; the bottom bar and continue-reading card have reading progress lines.
- Local imports are deduplicated by content; the bookshelf supports sorting by title / recently read / recently added.
- Re-translating a single paragraph no longer falsely reports it as stale; translation confirmation shows a cost range; retryable failures are automatically retried once more.
- Removed books can have their local data deleted; background tasks are stopped before deletion.
- The reader supports adding bookmarks, viewing the bookmark list, and returning to the original paragraph.
- The reader supports in-book search: results include context and navigate to the paragraph within the same chapter.
- The reader offers adjustable typography (font size / line spacing / margins / paragraph spacing), and page-turn progress can be dragged.
- Immersive reading hides system bars; persistent controls on the reading page are more minimal.
- The glossary is searchable; both overrides and deletions show notices.
- Bookshelf filters are consolidated into 4 controls; the reader's "More" is now a scrollable bottom sheet.
- Fixed misaligned progress in scroll/page-turn modes, incorrect bookmark positions in scroll mode, and jumps that did not scroll.
- Fixed content corruption when quickly switching language modes; cross-chapter bookmarks/search now automatically locate the paragraph.
- Fixed losing the last page on exit, bookshelf filter flickering, and duplicate translation requests for book titles.
- Translation errors no longer get stuck in "Translating"; re-translating a paragraph preserves its original formatting; non-retryable errors fail immediately.
- Manual translation takes priority over automatic pre-translation; duplicate tasks do not count as failures; pausing stops immediately.
- Glossary staleness is only reported when a term actually changes; editing terms during translation still triggers a notice; synopses can be re-translated.
- Re-importing backups no longer overwrites book titles, tags, chapter info, or reading progress; only missing content is added.
- Re-translating a single paragraph no longer masks chapter-wide glossary staleness; EPUB import cleans up furigana; backups skip legacy directories.
- Scroll-mode bookmarks no longer jump back to old pages; positions stay consistent across modes; local import deduplication still works after restoring a backup.
- Batch retry is unaffected by filters; the search loading state is correct; failed worldline updates roll back knowledge.
- After canceling translation/search/worldline generation, background requests no longer continue writing summaries, characters, knowledge, or cache.
- Unified Chinese typography and five levels of rounded corners; lighter card borders for a quieter interface.
- The bookshelf is now a reading list; covers are standardized to 2:3; outlined cards are removed from Settings groups.
- Softer night paper color; warmer paper-white/eye-care colors; unified reader warning bar and sheet corner radii.
- Importing old backups no longer zeroes local progress; export failures leave no partial files; state recovers after canceling translation.
- EPUBs with a `.txt` extension are identified by file header; single-quote spine order is correct; download cancellation propagates through.
- Bookmarks are restored with backups; undownloaded books no longer disappear; bad sidecars no longer crash polishing.
- Completely untranslated chapters can be retried for real; scroll search/bookmarks/mode switching no longer drift.
- Chapter metadata is restored with backups; retries correspond to the original operation; Settings and the reader stay in sync.
- The empty state for removed books is accurate; errors adding books from preview are visible; after selecting a chapter from the table of contents and returning, navigation no longer passes through the old reader.
- Progress for non-contiguous chapter numbers is no longer reset; complete translations are not downgraded by partial re-translation.
- Backups of the same file with different ids merge into the existing book; legacy backup directories are filled in by chapter count; cache is invalidated after polishing.
- Fixed operation notices being cleared early and becoming invisible; "View" on the Discover page now opens new books properly.
- Fixed being unable to enter/exit immersive mode by tapping the body in page-turn mode; long chapters support chunked read-aloud.
- When chapter numbers are non-contiguous, previous/next chapter jumps to the actual adjacent chapter; page numbers now show chapter position.
- The reader bottom bar now uses a two-row information hierarchy, with source/translation type moved to the top; author names are less prominent in the primary color.
- Translation failures retain the real reason; polishing/single-paragraph re-translation/endpoint errors no longer get stuck in "Translating".
- Deleting a book during translation no longer leaves orphan files; interrupted tasks show a retryable reason after restart.
- The translation queue supports pause and resume without losing targets; metadata cards make only one concurrent request; summaries refresh when the source changes.
- Progress bars and tappable author names reach 44dp touch targets; typing a Base URL in Settings no longer decrypts Keystore on every keystroke.
- File IO and tag computation moved off the main thread; backup import only upgrades chapter state and never downgrades it; failed local imports clean up files.

## Requirements

- JDK 17
- Android SDK 36
- minSdk 26
- Windows, Linux, or macOS

On Windows, setting UTF-8 first is recommended for the first build:

```powershell
chcp 65001 | Out-Null
$env:ANDROID_HOME="D:\Android\Sdk"
$env:ANDROID_SDK_ROOT="D:\Android\Sdk"
```

## Build and Verification

```powershell
cd android
.\gradlew.bat --no-daemon :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

Debug APK:

```text
android/app/build/outputs/apk/debug/app-debug.apk
```

Install:

```powershell
adb install -r android/app/build/outputs/apk/debug/app-debug.apk
```

On Linux/macOS, use `./gradlew`. CI runs JVM tests, lint, and the debug build on `ubuntu-latest`; tag builds additionally run signed Release builds and certificate verification.

## Translation Endpoints

The Settings page provides entry points for DeepSeek, OpenAI, OpenRouter, SiliconFlow, Moonshot, and Gemini-compatible services, and also supports self-hosted gateways such as Ollama / LM Studio and one-api.

On first saving a new endpoint or model, the app calibrates using a built-in Japanese sample chapter:

1. Determine whether numbered batching or whole-block translation is suitable;
2. Measure the stable block size from largest to smallest;
3. Validate paragraphs, numbering, dialogue, and Chinese ratio;
4. Save endpoint- and model-specific configuration.

Calibration only sends the built-in sample chapter and consumes a small number of tokens. API keys are only stored in the Android Keystore.

## Reading and Story Memory

- Each book has an independent `story.json` that stores terminology, character cards, chapter summaries, style, and book-specific experience.
- Translation only injects terms that actually appear in the current paragraph, relevant characters, prior context, and the tail of the previous block's translation.
- Query mode filters facts against the current reading anchor, so later spoilers are not shown ahead of time.
- Worldline branches are stored independently and do not overwrite the original book text.
- Reader polishing only changes expression; if validation of paragraph count, dialogue count, and locked translations fails, the original translation is kept.

## Data and Privacy

The following content does not enter Git or release APKs:

- User books, source text, translations, reading progress, favorites, and backups.
- Glossaries, character cards, knowledge bases, worldlines, and personal profiles.
- API keys, signing private keys, passwords, tokens, logs, and build artifacts.

Books and backups are stored only on the device by default; the app does not provide cloud account sync.

## Layout

```text
android/           Android app, tests, design docs, and release notes
.github/           Android CI and signed Release workflows
CONTEXT.md         Android domain model and terminology
AGENTS.md          Android-only development constraints
LICENSE            Main license
NOTICE             Copyright and project notices
```

## License

GNU Affero General Public License v3.0 or later (AGPL-3.0-or-later).

You may use it commercially, modify it, and distribute it; however, if you distribute a modified version or make it available to others as a network service, you must provide the complete corresponding source code under the AGPL.

`0.9.5` and earlier Android versions were released under Apache-2.0; existing grants cannot be revoked.
