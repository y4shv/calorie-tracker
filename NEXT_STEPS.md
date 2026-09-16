# What to do now

The build is finished: all 7 phases of BUILD_SPEC.md are implemented, the project
compiles clean, and 46 unit tests pass.

**Nothing has ever run on a phone.** No device was connected at any point during the
build, so every screen, every Gemini call, Health Connect, photos and notifications are
unverified. The tests cover pure logic only: nutrition scaling, BMR/TDEE and the target
guardrails, weight stats, and reminder scheduling times.

So the job now is testing on your phone, and fixing whatever it turns up.

---

## Step 0: install it

APK: `app/build/outputs/apk/debug/app-debug.apk` (debug build, 70 MB)

Connect the phone with USB debugging on, then:

```
~/Library/Android/sdk/platform-tools/adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Or copy the APK to the phone and tap it, allowing "install unknown apps".

You will also need a Gemini API key from https://aistudio.google.com/apikey — the app
has no key baked in, by design.

---

## Step 1: the basics

Do these first. Everything later depends on them.

1. **First launch** shows the onboarding profile screen. Fill in age, sex, height,
   weight, activity level and goal. Check the targets it previews look sane, then save.
2. **Settings → API key.** Paste your Gemini key, tap **Test API key**. Expect "Key works".
   - If this fails, nothing AI-related will work. Fix it before going further.
3. **Log → Manual.** Add something simple by hand. Confirm it appears on **Today** and
   the calorie ring and macro bars move.

## Step 2: text meal logging

4. **Log → Describe.** Enter `200g rice, 150g dal with 1 tbsp oil, 2 rotis` and tap
   **Analyze**.
   - Expect a review screen with separate items, the oil broken out on its own, and a
     confidence badge.
5. On the review screen, **change the grams on one item.** Its kcal and macros should
   rescale proportionally, and the totals at the top should follow.
6. Tap the bookmark icon on an item to **Save to My Foods**, then **Save** the meal.
7. Check **Today**: the meal is there, expands to show its items, and the ring updated.
8. Swipe a meal card left to **delete** it.

## Step 3: photo meal logging

9. **Log → Photo.** Add 2 photos of a real meal, one from the top and one from the side,
   with your hand or a spoon in frame for scale. Tap **Analyze**.
   - It may ask up to 3 questions as chips. Answer them and tap **Continue**.
   - It may instead say it needs more photos. Add one and analyze again.
10. Check the review screen shows a **grams range** per item, then save.
11. Back on **Today**, the meal card should show a **photo thumbnail**.

## Step 4: Health Connect and Samsung Health

This is the fiddliest part, and the most likely to need work.

12. On the phone: **Samsung Health → Settings → Health Connect**, and turn on sharing for
    steps, calories, exercise and weight.
13. **Activity tab** in this app → **Grant permissions**, and allow everything it asks for.
14. Compare the **steps shown here against Samsung Health for the same day.** They should
    match. If they do not, open **Settings → Health Connect debug**, which lists the raw
    records with the app that wrote each one, next to the aggregated total — send me what
    it says.
15. Check active calories, today's workouts, and the 7-day bar chart. Pull down to refresh.
16. **Today** should now show an exercise row, and the remaining budget should include the
    added-back share of active calories (50% by default, set in Settings).

Note: Samsung Health syncs on a delay. Open Samsung Health to force it.

## Step 5: weight, targets and the AI review

17. **Progress → quick-add weight.** Log today's weight. After a few days you will see
    dots plus the 7-day average line; with one weigh-in the chart just says so.
18. Check the weekly stats and protein streak read correctly.
19. Tap **Review my week.** This calls Gemini with your logged days.
    - With only a day or two of data the review will be thin. That is expected — it gets
      useful after a week.
    - If it suggests new targets, an **Apply** button appears. Nothing is ever applied
      automatically.

## Step 6: reminders

20. **Settings → Reminders.** Turn one on and set it a few minutes ahead. Grant the
    notification permission when asked.
21. Wait for it to fire, then **tap it** — it should open the right screen.
22. Check the skip logic: a meal reminder should stay silent if that meal is already
    logged, and the protein nudge only fires below half your protein target.
23. **Settings → Battery settings for reminders.** Set this app to **Unrestricted**.
    Samsung will otherwise hold reminders back, and this is the single most common reason
    reminders never arrive.

## Step 7: backup

24. **Settings → Backup → Export JSON.** Save it somewhere real, like Drive.
25. **Export meals as CSV** and open it on a computer to confirm it looks right.
26. Do this periodically. All your data lives only on the phone.

---

## What is left

### For me, once you have tested
- Fix whatever the testing turns up. Report it however is easiest — a description, a
  screenshot, or the logcat output.
- Most likely candidates, in rough order: Health Connect permissions and step matching,
  the Gemini photo flow, notification delivery on Samsung, and Compose layout issues on
  a real screen size.

### For you, when you are ready
- **Make a release keystore.** Until then this stays a debug build. In the repo root:
  ```
  keytool -genkeypair -v -keystore release.jks -keyalg RSA -keysize 2048 \
    -validity 10000 -alias calorietracker
  ```
  Then create `keystore.properties` (gitignored) with:
  ```
  storeFile=../release.jks
  storePassword=<your password>
  keyAlias=calorietracker
  keyPassword=<your password>
  ```
  and run `./gradlew assembleRelease`.
- **Back up `release.jks` somewhere safe.** Android refuses updates signed with a
  different key, so losing it means uninstalling to update, which wipes your logged data.

### Not done, and worth deciding on
- **This repo is not on GitHub.** There is no remote: all 8 commits exist only on this
  Mac. A private GitHub repo would protect the work. Note that `local.properties`,
  `keystore.properties` and `*.jks` are already gitignored, so no secrets would be
  pushed. Say the word and I will set it up.

---

## Reference

| Thing | Where |
| --- | --- |
| Build the APK | `./gradlew assembleDebug --quiet` |
| Run the tests | `./gradlew testDebugUnitTest --quiet` |
| Debug APK | `app/build/outputs/apk/debug/app-debug.apk` |
| adb | `~/Library/Android/sdk/platform-tools/adb` (not on PATH) |
| Full spec | `BUILD_SPEC.md` |
| Build history and decisions | `PROGRESS.md` |
| Gemini prompts, to tweak freely | `app/src/main/kotlin/com/personal/calorietracker/ai/Prompts.kt` |

Two things worth knowing about the code: the Gemini model name is a setting, so you can
switch models in Settings without touching code, and every AI estimate goes through the
editable review screen before it is saved, so nothing is logged that you did not approve.
