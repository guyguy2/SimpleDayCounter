# AGENTS.md

## Project

SimpleDayCounter (`:app`, package `com.happypuppy.daycounter`) tracks named date events with days remaining or elapsed. Stack: Kotlin, Jetpack Compose + Material 3, Room (`items` and `categories`, v6), DataStore Preferences, Koin, type-safe Navigation Compose. No network layer. `minSdk 31`, `compileSdk 37.1`, `targetSdk 36`, JVM 17 bytecode. Source root: `app/src/main/java/com/happypuppy/daycounter`.

## Commands & JDK Pin

```bash
./gradlew testDebugUnitTest lintDebug assembleDebug                            # PR CI gate
./gradlew testDebugUnitTest                                                    # JVM unit tests only
./gradlew assembleRelease                                                      # R8-minified APK
./gradlew lintRelease bundleRelease -PversionCode=N -PversionName=X.Y.Z        # release AAB
```

- **JDK 21 daemon pin (`gradle/gradle-daemon-jvm.properties`):** Required because `IsSingleGraphemeTest` uses `BreakIterator` grapheme-cluster rules from JDK >= 20. Bytecode remains JVM 17; no specific shell `JAVA_HOME` is needed.
- **Emulator tests (`app/src/androidTest`):** Wipe Room DB and DataStore - run on `Pixel_10` only (`adb -s emulator-5554 ...`), never on a physical phone. `StartupInstrumentedTest` needs no splash timer; `ThemeMatrixInstrumentedTest` runs in a warm process, so first-frame splash/flash verification is manual via `adb -s emulator-5554 shell "screenrecord --time-limit 6 --size 540x1212 /sdcard/cold.mp4" &` before `am start -W -n com.happypuppy.daycounter/.MainActivity`.
- **Pseudolocales:** Debug builds enable `isPseudoLocalesEnabled`; switch/reset via `android-emulator-verify` (`cmd locale set-app-locales`) and always reset before instrumented tests.

## Architecture & Invariants

- **DI (`di/AppModule.kt`, `MainApp`):**
  - Koin binds `AppDatabase`, `ItemDao`, `CategoryDao`, `ItemRepository`, `CategoryRepository`, `TransactionRunner`, `Clock`, `DataStoreManager`, `EventListPreferences`, `EventViewModel`, and `CategoryManagementViewModel`.
  - `MainScreen` splits into stateful `MainScreen` and stateless `MainScreenContent` (`@Preview`s); `MainActivity`, `SettingsScreen`, and `CategoryManagementScreen` call `koinInject`/`koinViewModel` directly.
- **ProGuard (`app/proguard-rules.pro`):** Keeps `di.**`, `EventViewModel`, `CategoryManagementViewModel`, `data.database.**`, `DateConverters`, and `navigation.**` (including `kotlinx.serialization` `Companion`/`serializer(...)`). Update when adding ViewModels, `TypeConverter`s, or `@Serializable` routes.
- **Navigation (`navigation/Navigation.kt`, `AppNavigation.kt`):** `@Serializable` `Screen` (`Main`, `Settings`, `CategoryManagement`), no in-app splash route, and no `BackHandler` (platform predictive back).
- **Room v6 (`data/database/`):**
  - `items` + `categories` (`app_database`) with `RESTRICT` FK (`items.category_id` -> `categories.id`). Keep `AppDatabase` in `com.happypuppy.daycounter.data.database` so `app/schemas/` (`4.json`, `5.json`, `6.json`) remain intact.
  - `di/AppModule.kt` registers `MIGRATION_4_5` and `MIGRATION_5_6` (`repeats_yearly` default `0`) and only allows `fallbackToDestructiveMigrationFrom(dropAllTables = true, 1, 2, 3)`. `DateConverters` lives in `data/repository/DateConverters.kt`.
  - Update `res/xml/data_extraction_rules.xml` if DB or DataStore filenames change.
- **DataStore (`data/preferences/DataStoreManager.kt`, `settings`):**
  - Keep one `Context.dataStore` instance per process (constructor takes `DataStore<Preferences>` for JVM tests).
  - `settingsFlow` catches `IOException`, emits defaults, and completes (root `StartupSettings` stops updating until activity recreation; `FIRST_READ_TIMEOUT_MS = 2000` caps splash hold).
  - `CATEGORIES_MIGRATED_TO_ROOM_KEY` guards one-time custom-category migration to Room. `DateFormat` tokens are frozen (`PreferenceEnumsTest`): unset reads `DateFormat.SYSTEM`, stored `default` displays as "Short".
- **State, Yearly Recurrence & Undo (`ui/screens/EventViewModel.kt`):**
  - Mutations write to repositories and rely on Flow re-emission (never re-fetch after writes).
  - When `repeatsYearly` is true, `Item.toEventUi` derives `nextYearlyOccurrence(targetDate, today)` (Feb 29 clamps to Feb 28 in non-leap years) and `years` at read time without mutating Room `target_date`.
  - Delete/undo uses LIFO `undoStack`, `dbMutex`, `pendingDeletedIds`, `restoreVersions`, and buffered `Channel<MainUiEvent>` collected with `collectLatest`.
  - `EventFormStateSaver` uses a tolerant 5-element `listSaver` (index 4 defaults `false` for legacy 4-element bundles).
- **Splash, Theme & Adaptive (`MainActivity.kt`, `ui/theme/Theme.kt`, `ui/layout/AdaptiveLayout.kt`):**
  - `MainActivity` sets `configChanges="orientation|screenSize|screenLayout|keyboardHidden|uiMode"` to avoid recreation.
  - `Theme.SimpleDayCounter` keeps `android:Theme.Material.Light.NoActionBar` in both modes (trade-off: avoids darkening platform selection toolbars in forced Light mode; `SplashColorsTest` pins `colors.xml` to `LightColorScheme`/`DarkBackground`). Dynamic color defaults OFF.
  - `AdaptiveLayout` switches to a `<= 840.dp` grid + `Dialog` form at `>= 600.dp` (disabling swipe-to-delete on grid cells while keeping hardware `Delete` key and TalkBack action). `SwipeToDeleteItem` uses 2-stage visuals (`SwipeDeleteColorsTest`).
- **Strings, Lint & CI quirks:**
  - `StringLiteralGuardTest` scans `app/src/main/java` (allow-list: `Alpha Animation`, `SwipeDeleteBackground`, `SwipeDeleteIconScale`).
  - `date_format_iso` (`2020-12-31`) triggers an intentional `TypographyDashes` lint warning.
  - `.github/workflows/release-internal.yml` is `workflow_dispatch` only; CI generates `app/src/main/play/release-notes/` from commit subjects (`wip`/`ci`/`chore`/`docs`/`build`/`merge` dropped, 500-char cap).

## Release & Emulator Pointer

- **Alias:** `daycounter` | **Package:** `com.happypuppy.daycounter` | **Canonical `Pixel_10` port:** `emulator-5554`
- **Local CI/CD & release:** `cd /Users/guy/dev/android/cicd && rex do rex/pipeline.lua app=daycounter mode=verify` (or `scripts/local-ci.sh --app daycounter`)
- **Workspace rules & live Play status:** `/Users/guy/dev/android/cicd/AGENTS.md` and `/Users/guy/dev/android/cicd/app-state.md`

## Agent Execution

- Use subagents (`invoke_subagent`, `run_workflow`, `/swarm`) and/or Rex panes running separate `agy` instances (`rex split` / `rex window new ... -- agy -i "..."` or `agy -p "..."`) as needed when parallelism, context isolation, or a live monitorable session makes sense. Skip delegation for trivial edits; isolate concurrent writers via `workspace: "share"` or `git worktree add`, and follow `/Users/guy/dev/android/AGENTS.md` (Section 4) and `android-orchestration`.
- Prompt the user **one decision or action at a time** (multiple choice via `ask_question` when available, with `(Recommended)` first and a brief reason; see `/Users/guy/dev/android/AGENTS.md` Section 5).
- **UI Controls:** Prefer clear, recognizable icons over text labels in buttons, toolbars, and compact controls whenever the meaning is obvious (pair icon-only controls with localized `contentDescription`, tooltips where helpful, and `>= 48.dp` touch targets; keep concise text only when an icon alone would be ambiguous).
