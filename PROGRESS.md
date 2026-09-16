# Progress

## RESUME HERE

**All 7 phases are complete, building, and committed. The build is done; the app has NOT been run on a device yet.**

Nothing is half-finished. `git status` is clean. Next work is whatever the user finds while testing.

Standing instructions from the user (do not ask again):
- The user tests everything at the END. Do NOT stop and wait at 🛑 checkpoints —
  note the checkpoint in this file, print the APK path, and continue to the next phase.
- Print the model/effort suggestion line before each phase (see CLAUDE.md), then keep working.

Environment notes:
- Build: `./gradlew assembleDebug --quiet` from the repo root. Tests: `./gradlew testDebugUnitTest --quiet`.
- `adb` is NOT on PATH — use `~/Library/Android/sdk/platform-tools/adb`.
- No device has been connected so far, so checkpoints have printed the APK path instead of installing.

## Phase 0: Environment and project setup
- [x] Detect OS and check tools (JDK 22 found, Android SDK at ~/Library/Android/sdk, platform 36 + build-tools 36.1.0 present, adb present in platform-tools but not on PATH)
- [x] Set up the repo (git init done after user accepted the Xcode license; .gitignore, local.properties)
- [x] .gitignore created
- [x] local.properties created (sdk.dir)
- [x] CLAUDE.md created
- [x] PROGRESS.md created
- [x] Create the Android project per Section 2, with Gradle wrapper (Gradle 8.12, AGP 8.7.3, Kotlin 2.1.0). Empty app builds (`./gradlew assembleDebug --quiet` succeeded, APK at app/build/outputs/apk/debug/app-debug.apk).

**Phase 0 build: PASSING. Committed together with Phase 1 (5acb188) — git was blocked at the Phase 0 boundary.**

## Phase 1: Skeleton, database, core screens
- [x] Room database with all entities and DAOs (MealEntry, FoodItem, WeightEntry, SavedFood, AiReview)
- [x] DataStore for profile and settings (UserPreferencesDataStore), encrypted API key storage (SecureKeyStore via EncryptedSharedPreferences/Keystore)
- [x] Bottom navigation: Today, Log, Progress, Activity, Settings (AppNavHost)
- [x] Today screen (date selector, calorie ring, macro bars, meals grouped, swipe to delete via SwipeToDismissBox)
- [x] Log tab manual add form
- [x] Settings: API key (masked, toggle visibility), model name, Test API key button (minimal GeminiClient.testConnection())
- [x] Default targets until profile exists: 2000 kcal, 100g protein (DataStore defaults)
- [x] Build, commit — build PASSING, committed as 5acb188.

Progress/Activity tabs are placeholders, built out in Phase 5 / Phase 4 respectively.

## Phase 2: Text meal logging
- [x] GeminiClient (REST generateContent, text + text+images, JSON schema + systemInstruction, 60s timeout, clear errors)
- [x] Log tab "Describe your meal" (Describe/Manual tabs, meal type auto-selected from time of day, Analyze + loading state)
- [x] SavedFood matching passed into prompt (TextMealAnalyzer.matchSavedFoods)
- [x] Review screen (editable items, rescale, delete/add item, assumed highlight, totals, confidence, Save/Re-analyze, Save to My Foods)
- [x] Save creates MealEntry (TEXT) + FoodItems (isEstimated=true)
- [x] Unit tests for grams rescaling (10 tests in NutritionCalcTest, all passing)
- [x] Build, commit

**CHECKPOINT 1** — reached 2026-09-15. APK built at app/build/outputs/apk/debug/app-debug.apk (no device attached). User chose to defer all testing to the end of the build, so phases continue without waiting for checkpoint feedback.

## Phase 3: Photo meal logging
- [x] Snap your meal flow (1-4 photos from Photo Picker or camera, tip card, note field)
- [x] Compress images (1024px long edge, JPEG 80, EXIF rotation applied), save to app-private storage (MealPhotoStore)
- [x] Step A call, needMorePhotos handling (re-run step A), clarifying questions as chips -> Step B
- [x] Review screen with grams range, save as MealEntry (PHOTO) with photo URIs; Re-analyze re-runs step A for photo meals
- [x] Meal photo thumbnail on Today cards
- [x] Build, commit

## Phase 4: Health Connect (Samsung Health)
- [x] Manifest permissions (read steps/active+total calories/exercise/distance/weight, write nutrition), rationale activity, Android 14+ activity-alias, `<queries>` for com.google.android.apps.healthdata
- [x] HealthRepository (SDK status, permissions, AGGREGATE APIs for steps/calories, exercise sessions, weight import skipping existing dates, NutritionRecord write)
- [x] Activity tab (steps + goal, active/total kcal, workouts, 7-day bar chart, pull-to-refresh, last updated, Samsung sync note, per-state setup cards)
- [x] Today screen exercise row + remaining budget = target - eaten + (active kcal x exerciseAddBackPercent)
- [x] Settings toggle (writes meals as NutritionRecords) + Health Connect debug screen (SDK status, granted permissions, raw vs aggregated steps with data origin package)
- [x] Build, commit

**CHECKPOINT 2** — reached. Not tested yet: user is testing everything at the end of the build, so phases continue.

**NEXT UP: Phase 5 (goals, weight, AI review).** Nothing is half-finished — Phases 0-4 are complete, building, and committed.

## Phase 5: Goals, weight, AI review
- [x] Profile/onboarding screen (shown on first launch when profile.isSet is false; editable later via Settings -> Profile and targets)
- [x] Target calculation + guardrails + unit tests (Mifflin-St Jeor BMR, TDEE, 1%-of-bodyweight weekly cap, max(BMR, 1200) floor, warnings surfaced in the UI; protein 1.6 g/kg, fat >=25% kcal, carbs remainder; manual override toggle)
- [x] Progress tab (quick-add weight, dots + 7-day moving average chart, weekly stats, protein streak)
- [x] Weekly AI review ("Review my week" button + WorkManager Sunday 8pm, result cards, Apply button clamped to the calorie floor, past reviews listed and viewable)
- [x] Build, commit

Tests now: 41 passing (NutritionCalc 10, TargetCalculator 15, WeightStats 11, WeeklyReviewSchedule 5).

## Phase 6: Reminders
- [x] POST_NOTIFICATIONS requested on Android 13+ when a reminder is switched on
- [x] Settings -> Reminders (breakfast/lunch/dinner skip when already logged, weigh-in skips when already weighed, evening summary with kcal + protein to go, protein nudge only under 50% of target), each with its own toggle and time picker
- [x] WorkManager daily scheduling (ExistingPeriodicWorkPolicy.UPDATE so time changes take effect) + BootReceiver reschedules after reboot
- [x] Notification taps deep-link to the relevant screen (Log / Progress / Today)
- [x] Battery optimization settings row with the Samsung note
- [x] Build, commit

Tests now: 46 passing (added ReminderScheduler 5).

## Phase 7: Polish and release APK
- [x] Export/import JSON and export meals as CSV via the system file picker (Settings -> Backup)
- [x] Repeat meal / Copy to date on the Today meal cards (expand a card to see both)
- [x] My Foods library as a 4th Log tab: search, quick-add by grams only, delete
- [x] Empty states, loading indicators and error snackbars; analysis failures now offer a Retry action
- [x] Release signing reads keystore.properties (gitignored). No keystore exists yet, so this ships a DEBUG APK.
- [x] Final self-review — two real issues found and fixed:
  - API key leak: Ktor logging was at INFO, which logs the request URL, and the key was a URL query param. Logging is now NONE and the key moved to the `x-goog-api-key` header.
  - Main-thread I/O: SecureKeyStore built EncryptedSharedPreferences eagerly (Keystore + disk) and SettingsViewModel read the key synchronously on the main thread. Now lazy, with suspend accessors on Dispatchers.IO.
  - Checked and clear: Health Connect calls degrade to defaults when permissions are missing, notifications no-op without POST_NOTIFICATIONS, Room/Ktor/backup/photo work is all off the main thread, and every Gemini call site catches and surfaces its errors.
- [x] assembleDebug, commit

**FINAL CHECKPOINT** — reached 2026-09-16. Clean build passing, 46 tests passing, debug APK at app/build/outputs/apk/debug/app-debug.apk.

NOT YET VERIFIED ON A DEVICE: no phone has ever been connected during this build, so nothing has been exercised at runtime. The user is testing everything now.

---

## Decisions
- Versions: Gradle 8.12 (already cached locally), AGP 8.7.3, Kotlin 2.1.0, compileSdk/targetSdk 36, minSdk 28.
- `adb` is not on PATH; use `~/Library/Android/sdk/platform-tools/adb`.
- API key uses EncryptedSharedPreferences (Keystore-backed master key) rather than DataStore, since DataStore is not encrypted at rest.
- Renamed `BUILD_SPEC (1).md` to `BUILD_SPEC.md` to match the references in CLAUDE.md.
- Phases 0 and 1 share one commit because git was unusable until the Xcode license was accepted.
- A minimal `GeminiClient` landed in Phase 1 (the Settings "Test API key" button needs it); Phase 2 extends it rather than rewriting it.
- Reminder settings keys are deferred to Phase 6 rather than stubbed in Phase 1.
- Health Connect 1.1.0-alpha12 removed the plain `Metadata()` constructor; writes use `Metadata.manualEntry()`.
- `MealRepository` takes `Provider<HealthRepository>` to avoid a construction cycle while still writing nutrition on save.
- Steps use the AGGREGATE API (never summing raw records), because Samsung Health writes daily totals.
- Charts are hand-drawn with Compose Canvas (7-day steps bars, weight dots + trend line) rather than Vico; the unused Vico dependency was removed to keep the APK smaller.
- A new weigh-in recalculates targets automatically, unless the user has turned on the manual-override toggle.
- AI-suggested calorie targets are clamped to the Phase 5 floor on Apply, so a bad suggestion cannot push the target below max(BMR, 1200).

## Needs user
- Nothing right now.
