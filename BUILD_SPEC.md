# BUILD_SPEC: Personal Calorie Tracker (Android APK)

> **For Claude Code.** Read this entire file before doing anything. It contains the full spec,
> your working rules, and every build phase. The user will only say "start" or "continue".

---

## 0. How you must work (read first)

1. **Progress tracking is mandatory.**
   - At the start of EVERY session, read `PROGRESS.md` first (if it exists) and resume from the first unchecked item. Never redo checked items.
   - If `PROGRESS.md` does not exist, create it from the phase checklists in Section 6.
   - Tick items off as soon as each is done, so work survives usage-limit interruptions and `/clear`.
2. **Keep CLAUDE.md short.** In Phase 0, create a `CLAUDE.md` of at most 40 lines. It should contain only the rules in Section 3 plus: "Full spec: BUILD_SPEC.md. Progress: PROGRESS.md. Read PROGRESS.md at session start." Do NOT copy this whole spec into CLAUDE.md, because it is loaded every turn and wastes tokens.
3. **Build after every phase.**
   - Run `./gradlew assembleDebug --quiet` (on Windows: `.\gradlew.bat assembleDebug --quiet`).
   - On failure, read only the error lines, fix them, and rebuild.
   - A phase is not done until the build passes.
4. **Commit after every phase** with the message `Phase N: <short summary>`.
5. **Stop at 🛑 CHECKPOINTS.** At each one:
   - If `adb devices` shows a device, install with `installDebug`. Otherwise print the APK path.
   - Give the user a short numbered test list.
   - Wait for the user's reply before continuing.
6. **Work autonomously between checkpoints.** Don't ask questions unless truly blocked. Make reasonable choices and note them in `PROGRESS.md` under "Decisions".
7. **If something needs the user** (API key, phone, installing software), add it to `PROGRESS.md` under "Needs user" and continue with other tasks if possible.
8. **Token efficiency:**
   - Never read `build/`, `.gradle/`, or generated files.
   - Never dump full Gradle logs; filter for errors.
   - Don't re-read files you just wrote.
   - Don't write READMEs or docs beyond what's asked.
   - Unit tests only for pure logic: nutrition scaling, BMR/TDEE, target guardrails.
9. **Scope.** Don't add features not in this spec.

---

## 1. Product summary

Personal-use Android app, sideloaded as an APK and never published. Single user, all data stored locally. Features:

1. **Text meal logging.** The user describes a meal with quantities. Gemini splits it into ingredients with grams, kcal, and macros. The user reviews and edits before saving.
2. **Photo meal logging.** The user adds 1–4 photos. Gemini identifies foods and estimates grams, may ask up to 3 clarifying questions, and may request more photos. The user reviews and edits before saving.
3. **Samsung Health data via Health Connect.** Steps, active and total calories burned, exercise sessions, weight.
4. **Nutrition tracking.** Calories, protein, carbs, fat, and fiber per meal and per day, against targets.
5. **Weight tracking.** Trend chart, goal-based targets, and a weekly AI review with suggestions.
6. **Reminders.** Meal logging, weigh-in, evening summary, protein nudge.

---

## 2. Tech stack

- **Language / UI:** Kotlin, Jetpack Compose (Material 3, dark mode), single activity, Navigation Compose.
- **Architecture:** MVVM (ViewModel + StateFlow), repositories, Hilt for DI.
- **Storage:** Room for data. DataStore for settings. The API key is encrypted with Android Keystore.
- **Networking:** Ktor client + kotlinx.serialization.
- **Health data:** `androidx.health.connect:connect-client` (latest stable).
- **Background work:** WorkManager.
- **Other libraries:** Vico for charts, Coil for images, CameraX or the camera intent, the Android Photo Picker.
- **SDK levels:** minSdk 28, targetSdk and compileSdk = latest stable. Use the Gradle Kotlin DSL and a version catalog.
- **Package name:** `com.personal.calorietracker`

---

## 3. Core rules (copy these into CLAUDE.md)

- NEVER hardcode the Gemini API key. The user enters it in Settings, and it is stored encrypted on the device.
- The Gemini model name is a setting (default `gemini-flash-latest`), so it can change without code edits.
- All Gemini calls use `responseMimeType: "application/json"` with a `responseSchema`.
  - Parse with kotlinx.serialization.
  - On malformed JSON, show an error with a Retry button.
- Every AI estimate goes to an editable review screen BEFORE saving.
- Nutrition is stored per item (grams, kcal, macros). Editing grams rescales that item's values linearly.
- Keep the build passing. Build and commit after each phase. Update PROGRESS.md.
- Only implement what BUILD_SPEC.md specifies.

---

## 4. Data model

**Room entities**

- **MealEntry:** id, timestamp, mealType (BREAKFAST / LUNCH / DINNER / SNACK), source (TEXT / PHOTO / MANUAL), note, photoUris (JSON list).
- **FoodItem:** id, mealEntryId (FK, cascade delete), name, grams, kcal, proteinG, carbsG, fatG, fiberG, isEstimated.
- **WeightEntry:** id, date (unique), kg, source (MANUAL / HEALTH_CONNECT).
- **SavedFood:** id, name, kcalPer100g, proteinPer100g, carbsPer100g, fatPer100g, fiberPer100g, defaultGrams.
- **AiReview:** id, createdAt, periodStart, periodEnd, json.

**DataStore (UserProfile + settings)**

- **Profile:** age, sex, heightCm, activityLevel, goal (LOSE / MAINTAIN / GAIN), targetWeightKg, weeklyRateKg.
- **Targets:** calorieTarget, proteinTarget, carbTarget, fatTarget, targetsManuallyOverridden.
- **Settings:** geminiApiKey (encrypted), geminiModel, exerciseAddBackPercent (default 50), writeNutritionToHealthConnect (default false), reminder settings.

---

## 5. Gemini prompt specs

Put all prompts in one file, `ai/Prompts.kt`, so the user can tweak them.

### 5.1 Text meal parsing

System instructions:

- You are a nutrition estimation assistant. Split the meal into individual ingredients.
- Cooking fats (oil, ghee, butter) are separate items. 1 tbsp oil ≈ 13.5 g, 1 tsp ≈ 4.5 g.
- Use standard food composition values: USDA, plus the Indian Food Composition Tables (IFCT 2017) for Indian dishes.
- Assume cooked weights unless the user says raw.
- If a quantity is missing, assume a typical portion, set `assumed=true`, and explain the assumption.
- If the user's saved foods are provided, use their values for matching foods.

Output schema:

```json
{ "items": [{ "name": "", "grams": 0, "kcal": 0, "proteinG": 0, "carbsG": 0, "fatG": 0, "fiberG": 0,
              "assumed": false, "assumptionNote": "" }],
  "totalKcal": 0, "confidence": "high|medium|low", "notes": "" }
```

### 5.2 Photo analysis, step A

Send the images (resized to 1024px on the long edge, JPEG quality ~80, base64) plus the user's optional note.

System instructions:

- Identify each food and estimate grams using visible scale references (hand, spoon, plate).
- Account for hidden oil and ghee in curries and sabzi.
- Give a grams range for each item.
- Ask at most 3 clarifying questions, and only when the answer would change the total by more than 50 kcal. Each question gets 2–4 short options.
- Set `needMorePhotos` if portion size is impossible to judge, and say why.

Output schema:

```json
{ "items": [{ "name": "", "estimatedGrams": 0, "gramsRangeLow": 0, "gramsRangeHigh": 0,
              "kcal": 0, "proteinG": 0, "carbsG": 0, "fatG": 0, "fiberG": 0 }],
  "clarifyingQuestions": [{ "id": "", "question": "", "options": [""] }],
  "needMorePhotos": false, "morePhotosReason": "", "confidence": "high|medium|low" }
```

### 5.3 Photo analysis, step B

Send the same images, the step A JSON, and the user's answers. Gemini returns a refined result in the same schema, with an empty `clarifyingQuestions` list.

### 5.4 Weekly review

Input: compact JSON of the last 7–14 days (daily kcal, macros, steps, active kcal, weight trend, targets, goal). No photos.

Output schema:

```json
{ "summary": "", "wins": [""], "issues": [""],
  "suggestions": [{ "title": "", "detail": "" }],
  "adjustTargets": { "calorieTarget": 0, "proteinTarget": 0, "reason": "" } }
```

Rules for the output:

- At most 4 suggestions. Each must be specific and practical, and reference the user's actual foods where possible.
- `adjustTargets` may be null.
- Never suggest a calorie target below the guardrails in Phase 5.

---

## 6. Phases

### Phase 0: Environment and project setup

- [ ] Detect the OS and check the tools.
  - `java -version` must show JDK 17 or newer. Android Studio's bundled JBR is acceptable.
  - Find the Android SDK. Common paths: Windows `%LOCALAPPDATA%\Android\Sdk`, macOS `~/Library/Android/sdk`, Linux `~/Android/Sdk`.
  - Check whether `adb` is available.
  - If the JDK or SDK is missing, STOP and tell the user exactly what to install (Android Studio).
- [ ] Set up the repo.
  - `git init`.
  - `.gitignore` covering: `build/`, `.gradle/`, `local.properties`, `keystore.properties`, `*.jks`, `.idea/`.
  - Create `local.properties` with `sdk.dir`.
- [ ] Create `CLAUDE.md` (short, see rule 0.2) and `PROGRESS.md`.
- [ ] Create the Android project per Section 2, with the Gradle wrapper. The empty app must build.

### Phase 1: Skeleton, database, core screens

- [ ] Room database with all entities and DAOs from Section 4. DataStore for profile and settings. Encrypted API key storage.
- [ ] Bottom navigation with tabs Today, Log, Progress, Activity, Settings.
- [ ] **Today screen:**
  - Date selector.
  - Calorie ring (eaten vs target).
  - Protein, carbs, and fat progress bars.
  - Meals grouped by meal type, each expandable to show its items.
  - Swipe to delete a meal.
- [ ] **Log tab:** manual add form (name, grams, kcal, macros, meal type).
- [ ] **Settings:** Gemini API key (masked), model name, and a "Test API key" button that makes a tiny request.
- [ ] Default targets until a profile exists: 2000 kcal, 100 g protein.
- [ ] Build, commit.

### Phase 2: Text meal logging

- [ ] `GeminiClient`:
  - REST `generateContent` endpoint, supporting text and text+images.
  - JSON schema output, 60s timeout.
  - Clear errors for: missing key, no network, 429 quota exceeded, 400/403 invalid key or model, bad JSON.
- [ ] **Log tab, "Describe your meal":** multi-line input, meal type picker (auto-selected from time of day), Analyze button, loading state.
- [ ] Before calling Gemini, find SavedFood names mentioned in the text and pass their per-100g values into the prompt.
- [ ] **Review screen** (reused by Phase 3):
  - Items with editable name and grams. Macros rescale when grams change.
  - Delete an item, add an item manually.
  - Items with `assumed=true` are highlighted and show their assumption note.
  - Totals at the top, confidence badge.
  - Buttons: Save, Re-analyze.
  - A "Save to My Foods" action on each item.
- [ ] Saving creates a MealEntry (source TEXT) and its FoodItems (`isEstimated=true`).
- [ ] Unit tests for the grams rescaling logic.
- [ ] Build, commit.

**🛑 CHECKPOINT 1.** Install the app, then ask the user to:
1. Enter the Gemini API key and tap Test.
2. Log a text meal, e.g. "200g rice, 150g dal with 1 tbsp oil, 2 rotis".
3. Edit the grams on one item and save.
4. Confirm the Today screen totals updated.

Wait for feedback and fix any issues before continuing.

### Phase 3: Photo meal logging

- [ ] **"Snap your meal" flow:**
  - Add 1–4 photos from the camera or the Photo Picker.
  - Tip card: include your hand or a spoon for scale, and take one photo from the top and one from the side.
  - Optional note field.
- [ ] Compress images per 5.2 and save copies to app-private storage.
- [ ] Step A call.
  - If `needMorePhotos` is true, show the reason and let the user add photos, then re-run step A.
  - If there are clarifying questions, show them as option chips, then run step B.
- [ ] Review screen shows each item's grams range. Save as MealEntry (source PHOTO) with the photo URIs.
- [ ] Meal photo thumbnail on the Today meal cards.
- [ ] Build, commit.

### Phase 4: Health Connect (Samsung Health)

- [ ] **Manifest:**
  - Read permissions: Steps, ActiveCaloriesBurned, TotalCaloriesBurned, ExerciseSession, Distance, Weight. Write permission: Nutrition.
  - Permissions-rationale activity with intent filter `androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE`.
  - Android 14+ `activity-alias` for `android.intent.action.VIEW_PERMISSION_USAGE` with category `android.intent.category.HEALTH_PERMISSIONS`.
  - `<queries>` entry for the Health Connect package.
- [ ] **HealthRepository:**
  - Check SDK status and show a helpful screen for each state: available / needs install or update / unavailable.
  - Request permissions through the Health Connect permission contract.
  - Use the AGGREGATE APIs for daily steps and calories, because Samsung Health writes steps as daily totals.
  - Read exercise sessions for a given day.
  - Import weight records as WeightEntry (source HEALTH_CONNECT), skipping dates that already have an entry.
- [ ] **Activity tab:**
  - Today's steps with goal progress (default goal 8000).
  - Active and total calories burned.
  - Today's workouts.
  - 7-day steps bar chart.
  - Pull-to-refresh, plus a "last updated" time.
  - Note: "Samsung Health may sync with a delay. Open Samsung Health to force a sync."
- [ ] **Today screen:** add an exercise row. The remaining budget is: target − eaten + (active kcal × exerciseAddBackPercent).
- [ ] **Settings:**
  - Toggle to write saved meals to Health Connect as NutritionRecords (default off).
  - Debug screen listing: SDK status, granted permissions, and raw plus aggregated steps for today with each record's data origin package.
- [ ] Build, commit.

**🛑 CHECKPOINT 2.** Install the app, then give the user exact tap-by-tap steps to:
1. Enable Samsung Health → Settings → Health Connect sharing.
2. Grant the app's permissions.
3. Check that the Activity tab shows the same steps as Samsung Health.
4. Test photo logging with 2 photos.

Wait for feedback and fix any issues before continuing.

### Phase 5: Goals, weight, AI review

- [ ] **Profile / onboarding screen:** age, sex, height, current weight, activity level, goal, target weight, weekly rate. Shown on first launch after Checkpoint 2, and editable later in Settings.
- [ ] **Target calculation** (with unit tests):
  - BMR via Mifflin-St Jeor. TDEE = BMR × activity multiplier.
  - Calorie target = TDEE ± (weeklyRateKg × 7700 / 7).
  - Guardrails:
    - Weekly loss rate is capped at 1% of body weight.
    - The target is never below max(BMR, 1200 kcal).
    - Show a warning when a cap is applied.
  - Protein defaults to 1.6 g per kg of body weight. Fat is at least 25% of calories. Carbs make up the remainder.
  - The user can override any target manually.
- [ ] **Progress tab:**
  - Quick-add weight.
  - Chart of raw weigh-ins as dots plus a 7-day moving average line.
  - Weekly stats: average kcal, average protein, days logged, average steps, change in the moving average.
  - Protein streak.
- [ ] **Weekly AI review:**
  - "Review my week" button, plus an automatic run on Sunday at 8pm via WorkManager.
  - Input and output per 5.4. Show the result as cards.
  - If `adjustTargets` is present, show an "Apply" button. Never apply changes automatically.
  - Past reviews are listed and viewable.
- [ ] Build, commit.

### Phase 6: Reminders

- [ ] Request `POST_NOTIFICATIONS` (Android 13+).
- [ ] **Settings → Reminders**, each with its own toggle and time:
  - Breakfast, lunch, and dinner log reminders. Skip the reminder if that meal is already logged.
  - Morning weigh-in reminder.
  - Evening summary, e.g. "X kcal eaten, Y g protein, Z g protein to go".
  - Protein nudge, sent only if intake is below 50% of the target at the chosen time.
- [ ] Schedule with WorkManager, and reschedule after reboot.
- [ ] Notification taps deep-link to the relevant screen.
- [ ] A Settings row that opens the battery optimization screen, with a note: "Samsung may block reminders unless battery usage is set to Unrestricted."
- [ ] Build, commit.

### Phase 7: Polish and release APK

- [ ] Export and import all data as JSON via the system file picker. Export meals as CSV.
- [ ] Meal card actions: "Repeat meal" (copies to today) and "Copy to date".
- [ ] My Foods library: search, and quick-add by entering grams only.
- [ ] Add empty states, loading indicators, and error snackbars wherever they are missing.
- [ ] Release signing:
  - Read the keystore from `keystore.properties`, which is gitignored.
  - Give the user the exact `keytool` command to generate the keystore.
  - If no keystore exists yet, build a debug APK instead and say so.
- [ ] Final self-review, and fix anything found:
  - API key leaks.
  - Crashes when a permission is missing.
  - Database or network work on the main thread.
  - Unhandled Gemini errors.
- [ ] `assembleRelease` (or `assembleDebug`), commit.

**🛑 FINAL CHECKPOINT.** Print:
- The APK path.
- How to install it on the phone.
- A reminder to back up the `.jks` keystore file (the same keystore is needed to install updates without losing data).
- How to export a data backup.

---

## 7. Resume protocol

When the user says "continue" (for example after a usage limit reset or `/clear`):

1. Read `PROGRESS.md`.
2. State in one line which phase and item you are resuming.
3. Continue working per Section 0.
