# Personal Calorie Tracker

Full spec: BUILD_SPEC.md. Progress: PROGRESS.md. Read PROGRESS.md at session start.

## Core rules

- NEVER hardcode the Gemini API key. The user enters it in Settings, stored encrypted on device.
- The Gemini model name is a setting (default `gemini-flash-latest`), changeable without code edits.
- All Gemini calls use `responseMimeType: "application/json"` with a `responseSchema`.
  - Parse with kotlinx.serialization.
  - On malformed JSON, show an error with a Retry button.
- Every AI estimate goes to an editable review screen BEFORE saving.
- Nutrition is stored per item (grams, kcal, macros). Editing grams rescales that item's values linearly.
- Keep the build passing. Build and commit after each phase. Update PROGRESS.md.
- Only implement what BUILD_SPEC.md specifies.

## Checkpoints

The user tests everything at the END of the build, not at each checkpoint.
At a 🛑 CHECKPOINT: note it in PROGRESS.md, print the APK path, and KEEP GOING.
Do not stop and wait for feedback. This overrides rule 0.5 in BUILD_SPEC.md.

## Model and effort per phase

Before starting each phase, print one line:
"Suggested for this phase: <model> at <effort>", then proceed with the
current session's model — do not wait for the user to switch.

- Phases 0, 1, 6, 7 (setup, skeleton/CRUD, reminders, polish): sonnet, medium effort
- Phases 2, 3, 5 (Gemini parsing, photo flow, BMR/TDEE math): opusplan, high effort
- Phase 4 (Health Connect): opusplan, high effort
- If the SAME error survives 2 fix attempts: stop, say "Suggest running with the
  word 'ultrathink' in your next message, or /effort xhigh for this session",
  and wait. Do not retry blindly at the same effort.
- Never suggest fable or max effort unless everything above has failed twice.
