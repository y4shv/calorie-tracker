# Progress

## Phase 0: Environment and project setup
- [x] Detect OS and check tools (JDK 22 found, Android SDK at ~/Library/Android/sdk, platform 36 + build-tools 36.1.0 present, adb present in platform-tools but not on PATH)
- [ ] Set up the repo (git init BLOCKED — see Needs user; .gitignore and local.properties done)
- [x] .gitignore created
- [x] local.properties created (sdk.dir)
- [x] CLAUDE.md created
- [x] PROGRESS.md created
- [x] Create the Android project per Section 2, with Gradle wrapper (Gradle 8.12, AGP 8.7.3, Kotlin 2.1.0). Empty app builds (`./gradlew assembleDebug --quiet` succeeded, APK at app/build/outputs/apk/debug/app-debug.apk).

**Phase 0 build: PASSING. Commit: PENDING (git blocked, see Needs user). Will commit Phase 0-N in sequence once git is unblocked.**

## Phase 1: Skeleton, database, core screens
- [x] Room database with all entities and DAOs (MealEntry, FoodItem, WeightEntry, SavedFood, AiReview)
- [x] DataStore for profile and settings (UserPreferencesDataStore), encrypted API key storage (SecureKeyStore via EncryptedSharedPreferences/Keystore)
- [x] Bottom navigation: Today, Log, Progress, Activity, Settings (AppNavHost)
- [x] Today screen (date selector, calorie ring, macro bars, meals grouped, swipe to delete via SwipeToDismissBox)
- [x] Log tab manual add form
- [x] Settings: API key (masked, toggle visibility), model name, Test API key button (minimal GeminiClient.testConnection())
- [x] Default targets until profile exists: 2000 kcal, 100g protein (DataStore defaults)
- [x] Build, commit — build PASSING. Commit still PENDING (git blocked, see Needs user).

Progress/Activity tabs are placeholders, built out in Phase 5 / Phase 4 respectively.

## Phase 2: Text meal logging
- [ ] GeminiClient (REST generateContent, text + text+images, JSON schema, 60s timeout, clear errors)
- [ ] Log tab "Describe your meal"
- [ ] SavedFood matching passed into prompt
- [ ] Review screen (editable items, rescale, delete/add item, assumed highlight, totals, confidence, Save/Re-analyze, Save to My Foods)
- [ ] Save creates MealEntry (TEXT) + FoodItems (isEstimated=true)
- [ ] Unit tests for grams rescaling
- [ ] Build, commit

**CHECKPOINT 1** — not reached yet.

## Phase 3: Photo meal logging
- [ ] Snap your meal flow (1-4 photos, tip card, note field)
- [ ] Compress images, save to app-private storage
- [ ] Step A call, needMorePhotos handling, clarifying questions -> Step B
- [ ] Review screen with grams range, save as MealEntry (PHOTO) with photo URIs
- [ ] Meal photo thumbnail on Today cards
- [ ] Build, commit

## Phase 4: Health Connect (Samsung Health)
- [ ] Manifest permissions, rationale activity, activity-alias, queries
- [ ] HealthRepository (SDK status, permissions, aggregate APIs, exercise sessions, weight import)
- [ ] Activity tab
- [ ] Today screen exercise row + remaining budget calc
- [ ] Settings toggle + debug screen
- [ ] Build, commit

**CHECKPOINT 2** — not reached yet.

## Phase 5: Goals, weight, AI review
- [ ] Profile/onboarding screen
- [ ] Target calculation + guardrails + unit tests
- [ ] Progress tab
- [ ] Weekly AI review (button + WorkManager Sunday 8pm)
- [ ] Build, commit

## Phase 6: Reminders
- [ ] POST_NOTIFICATIONS request
- [ ] Settings -> Reminders (breakfast/lunch/dinner, weigh-in, evening summary, protein nudge)
- [ ] WorkManager scheduling + reboot reschedule
- [ ] Notification deep links
- [ ] Battery optimization settings row
- [ ] Build, commit

## Phase 7: Polish and release APK
- [ ] Export/import JSON, export CSV
- [ ] Repeat meal / Copy to date
- [ ] My Foods library
- [ ] Empty states, loading, error snackbars
- [ ] Release signing (keystore.properties) or debug APK fallback
- [ ] Final self-review (API key leaks, permission crashes, main-thread work, unhandled Gemini errors)
- [ ] assembleRelease/assembleDebug, commit

**FINAL CHECKPOINT** — not reached yet.

---

## Decisions
- (none yet)

## Needs user
- **git init blocked**: Xcode license not accepted on this Mac. Run `sudo xcodebuild -license accept` in Terminal (needs password + reading license), then tell me to continue. All git operations (init, commits) are blocked until this is done. Proceeding with non-git setup in the meantime.
