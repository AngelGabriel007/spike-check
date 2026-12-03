# Spike Check

An Android app that tells you, from one scan, whether a food is good for you and whether it's likely to spike your blood sugar, and keeps you within your daily calorie budget. See [PRD.md](PRD.md) for the agreed product requirements.

## What's in the first release

- **Scan:** barcode (Open Food Facts lookup), label photo or meal photo (Claude vision), or pick from about 30 common Nigerian dishes.
- **Verdict card:** calories (as a range for photos), blood-sugar impact (Low, Medium or High) with the reason, up to 3 ingredients to watch, quality (Good, OK or Limit), and the calories left today. Actions: Log it, Log as treat, Skip, Find cheaper (opens Trolley search), and 👍/👎 on the verdict.
- **Today screen:** progress toward your target, an alert at 70% by default (editable) and again at 100%, calories banked for the weekend, gym calories from Health Connect (shown separately, not added to the budget), a daily health score, and weekend treat ideas from Friday.
- **On-phone only:** each person installs the app on their own phone and sets their own target. Nothing is uploaded except the scan sent for analysis.

## Setup

1. Install [Android Studio](https://developer.android.com/studio) and run its setup wizard with the defaults.
2. Copy `local.properties.example` to `local.properties` and add your Anthropic API key (create one at console.anthropic.com):
   ```
   ANTHROPIC_API_KEY=sk-ant-...
   ```
   Without a key, barcodes (using the offline label rules) and Nigerian dishes still work; label and meal photos don't.
3. Open this folder in Android Studio and let it sync.
4. On each phone, enable **Developer options → USB debugging**, plug in, and press **Run**.
5. In the Google Fit app, turn on **Sync with Health Connect**, then tap **Connect Health Connect** in Spike Check.

> The API key is built into the app. That's fine for a private two-person test, but don't publish this build or share the APK.

## Cost

Each photo or barcode analysis is one Claude Opus 5.5 call, which costs roughly 1–3p. Treat ideas are fetched at most once a week.

## Project layout

```
app/src/main/java/com/spikecheck/app/
  analysis/   Claude analyser, Open Food Facts lookup, offline label rules
  data/       Room database, profile settings, budget and treat-day maths, Nigerian dish list
  health/     Health Connect (gym calories)
  ui/         Compose screens and accessible verdict badges
```

## Tests

```
./gradlew testDebugUnitTest
```

These cover the weekly budget and treat-day banking, the alert thresholds and the offline label rules.
