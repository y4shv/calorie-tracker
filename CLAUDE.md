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
