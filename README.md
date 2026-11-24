# Blossom

Smart Menstrual Cycle Tracker & Body Literacy Android Application.

Open `C:\Users\arend\AndroidStudioProjects\Blossom` in Android Studio, sync Gradle, select an Android emulator or phone (API 26 or newer), and run `app`.

## Implemented

- Period record CRUD, ongoing periods, notes, overlap and future-date validation.
- Daily check-in CRUD with mood, flow, optional symptoms and individual severity values.
- Monthly calendar with text/symbol indicators, selected-day records, history, and date transfer to editors.
- Descriptive cycle-length and completed-period duration summaries.
- Eight offline lessons with health references, search, topic filters, bookmarks, and knowledge checks.
- Persistent learning progress; completing a question correctly grows one of eight learning petals. Repeating a lesson does not add extra petals.
- Private SQLite storage, background database operations, non-destructive version 1 to 2 migration, and disabled cloud backup/data transfer.
- Required-input, empty/error/success states, delete confirmation, and draft restoration.

This version uses native Android Views constructed in Kotlin; shared messages and visual styling use Android resources. It does not use Compose. Health information is educational, checked against the cited sources, and not clinically reviewed. Summaries do not diagnose conditions, predict fertility, or provide contraception advice. The app does not collect analytics or require an account.

## Code guide

- `Period.kt`, `DailyLog.kt`: models and validation.
- `PeriodDatabase.kt`: nine SQLite tables, seed content, CRUD, and migration.
- `MainActivity.kt`: dashboard and learning flower.
- `CalendarActivity.kt`, `HistoryActivity.kt`: browsing records.
- `PeriodEditorActivity.kt`, `DailyLogActivity.kt`: editors and draft state.
- `LearnActivity.kt`, `ArticleActivity.kt`, `Lesson.kt`: learning library and progress.
- `BlossomActivity.kt`, `FlowerView.kt`: shared UI and flower drawing.

## Build and check

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:assembleDebugAndroidTest
.\gradlew.bat :app:connectedDebugAndroidTest
```

The debug APK is `app/build/outputs/apk/debug/app-debug.apk`.

Tests include 29 JVM tests and 14 emulator tests covering database CRUD/persistence, duplicate dates, migration, foreign keys, bookmark/completion persistence, wrong-answer rejection, navigation, required inputs, search empty states, and draft recreation. Database tests use a separate temporary database and remove it afterward. Screen tests do not save personal tracking records.

Formal submission documentation and filename personalization remain separate work. Review and understand the implementation, verify the educational lessons, and accurately declare actual AI assistance according to the course policy.
