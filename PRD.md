# PRD — Spike Check (v2.0 draft, 3 December 2026)

Draft for review. Replaces v1.0 (agreed 1 December 2026). See section 12 for what changed.

## 1. Problem
Calorie apps tell you *how much* you ate. They don't tell you *whether it was good for you*, which ingredients to watch, or what a food will do to your body over the next few hours. UK apps also cover Nigerian dishes and African-store products poorly, yet some of these foods (swallows, white rice, fried snacks, malt drinks) have a big blood-sugar impact.

## 2. Users and situation
- Two test users (owner and partner), both on Android, with separate private accounts. Goal: general health and weight control, not a medical condition.
- Used at the shelf, at a restaurant or takeaway, and at the table: both **before eating** ("should I?") and **after** ("log it").
- The owner fasts regularly: usually 20 hours, sometimes 60 hours. Hour 45 is where it gets hard.
- Faith matters to the owner. Encouragement can come from Scripture, from quotes, or from plain tips, and each person chooses which.

## 3. Goal
Spike Check is an educational, coach-like app about ingredients and their cause and effect. One check should answer three questions:
1. Is this good for me?
2. Is it likely to spike my blood sugar, and why?
3. What one change would make it steadier?

It should also keep each person within their own calorie budget (owner: 2,400 kcal a day), help them save for the weekend, and help them finish a fast well.

## 4. Platform and approach
- **Now: a web app on claude.ai.** It's a single page, published as a private claude.ai artifact, and works on the phone's browser. This lets us change design and features quickly during the test.
- **Next: the Android app.** A first native version already exists (Kotlin/Compose, from 1 December). It will be brought up to date with the web app once the design settles.
- **Design workflow.** New ideas are mocked on the design canvas first, and only the chosen option is built. A screen gallery (56 screens) collects per-screen notes.
- **Claude.** In the web app, food checks use Claude through the person's own claude.ai account, which asks permission the first time. In Android, Claude is called with an API key kept out of the code.

## 5. Core journey
1. **Plate.** Pick the meal (Breakfast, Lunch, Dinner, Snacks or Drinks) and the day, then tap + to add food.
2. **Check it** in one of four ways:
   - **Label photo:** take a photo or pick one from the gallery. Claude reads the per-100 g values, serving and pack size. The numbers come straight from the label.
   - **Meal photo:** Claude names the food and estimates the portion and its weight. Calories are given as a range, because hidden oil and sauces can make photos 30–50% out.
   - **Type it:** describe the food in words. Claude uses typical UK product and portion values and says what it assumed.
   - **Nigerian dish:** 33 dishes built into the app, with figures from the FAO West African food table 2019. Free, instant and offline.
3. **Result.** Every check ends on the same result screen (section 6.3). It shows how much you're having, calories, likely blood-sugar impact with a reason, what this plate does, how to make it steadier, the ingredient X-ray, and quality.
4. **Act.** The choices are:
   - Log it to the chosen meal and day (with Undo).
   - Save it as a favourite.
   - Log it as a treat.
   - Find a cheaper price on Trolley (packaged products only).
   - Skip.
   - Say whether the blood-sugar call was right.
5. **Today.** Shows calories in, gym calories, progress to target, the weekend bank, weigh-ins, the daily score and encouragement.
6. **Fast.** Fasting timer with the Valley walk or Classic view, stage-by-stage benefits, check-ins and Breathe.

## 6. Features in the current build (web app)

### 6.1 Setup (first time, or again from Settings)
- Name; goal (lose weight or maintain); today's weight, goal weight and pace (Relaxed, Steady, Faster, or by a date, with a limit of 1 kg a week).
- Daily calorie budget (1,200–4,000) and when to be nudged (60, 70, 80 or 90%).
- Weekend bank mode (section 6.5).
- Favourite treats.
- A summary of your choices, then Start. (A short "how a spike works" primer and a guided first check were mocked on the canvas, but aren't built.)

### 6.2 Plate (food diary)
- Day switcher to browse or back-fill earlier days.
- For each meal: the likely spike (Low, Medium or High), the number of foods and spike triggers, and kcal.
- Tap a food to open it in place. You see carbs, sugars, kcal and the spike rating with the reason, plus ingredient pills (▲ spike drivers, ✓ steady ones; tap one for the reason). From there you can:
  - Change the amount.
  - Move or copy it to another meal or day.
  - Favourite it.
  - Delete it (with Undo).
  - Open full details to edit.
- **Favourites:** search and filter (All, Low spike, Labels, Nigerian), then add any favourite to any meal and day at the amount you choose, without a new check.
- Foods keep their ingredient details. Older foods can be checked once more to fill them in.

### 6.3 Result screen
- **Back button:** returns to where you came from without saving. The photo or typed words are kept.
- **How much are you having?** Portion rows with kcal, carbs and sugars, or a weight you type in. The blood-sugar rating changes with the amount (glycaemic-load bands): a small portion of rice can be Medium where a full plate is High.
- Calories (a range when estimated), what's left today, blood-sugar and quality ratings, and carbs, fibre, protein and fat.
- **What this plate does:** a likely blood-sugar curve, shown as an illustration rather than a measurement. Below it, a timeline: 0–15 minutes, 30–60 minutes, 1–3 hours, then what it means for your day.
- **Make it steadier:** up to three changes (swap, pair, order, portion). Picking one updates the numbers and what gets logged.
- **Ingredient X-ray:** spike drivers, steady and protective, worth knowing.
- **While fasting:** a banner says whether the food will break your fast, and "Save for my eating window" keeps it for later.
- **While checking:** a "Did you know?" fact card shows during the 5–30 second wait. If a check fails, a plain-English reason, tips and other ways to check are shown.

### 6.4 Today
- Calorie ring, with % used, kcal left and gym calories shown separately (they aren't added back to the budget).
- Weekend bank card, week chart, gym, weekly weigh-in with a trend against the planned pace, daily score out of 100, a plate summary, and encouragement.
- Warning pop-up when a log crosses your nudge level and again at 100%.
- A fasting card while a fast is running.

### 6.5 Weekend bank (treat days)
There are three modes:
- **Bank what's left (default for new setups).** Whatever you don't eat on a weekday goes into the bank, up to a daily cap of 400, 600 or 800 kcal.
- **Set amount.** You aim under target by a fixed 100–300 kcal each weekday.
- **No banking.**

How banking works:
- A weekday with nothing logged banks nothing. Overeating takes from the bank.
- **Close the day:** on weekday evenings from 8 pm, once food is logged, you're asked "Done eating for today?". The day closes at midnight anyway.
- **Light days:** a day under 1,500 kcal still banks, with a gentle check that you're eating enough.
- **Breakdown screen:**
  - each weekday's contribution
  - the weekend split (Even, More Saturday or More Sunday) with each day's target
  - what the bank buys from your treat list.
- **Weekend treat ideas** (on Today, towards the weekend): Claude suggests 2–3 options from your treat list, with portion, calories and blood-sugar impact, sized to the bank's headroom. Kept for the week.

### 6.6 Fasting
- Pick a fast: 16, 20, 24, 36, 40, 48 or 60 hours, or a custom length from 12 to 72 hours. Say when you stopped eating, and add an optional "why".
- A long-fast safety note for fasts of 36 hours or more covers your GP, medication, and when to stop and eat.
- **Two views, chosen with a switch at the top and remembered per person:**
  - **Valley walk (default):** an illustrated walk through Psalm 23. The stops are spread across your goal, so a 20-hour fast makes the same journey as a 60-hour one:
    - green pastures (from 20%)
    - still waters (from 27%)
    - paths (from 40%)
    - the valley (60–83%), where the page goes dark and a lamp and a light ahead are the only light
    - first light (from 83%)
    - the table (100%).

    The screen shows:
    - the timer over the scene, with the verse for the current stretch
    - "voices" left and right (milestones such as passing your usual or longest fast, your why, and how much of what's left is sleep)
    - a route strip with every stop
    - the benefit for the current hour.

    In the valley, Psalm 23:4 is shown with "your rod and staff": Breathe, Read my why (or write one), and Water + salt. Gentle animation turns off when the phone asks for reduced motion.
  - **Classic:** a ring timer, the current stage, your why, a verse, quote or tip, and an hour-by-hour timeline.
- **"How are you holding up?" (both views).** It's asked automatically three-quarters of the way through (hour 45 of 60), and any time by tapping the walker or a link. Each answer leads somewhere:
  - "I'm struggling" opens the rod and staff help.
  - "I'm okay" lets you carry on.
  - "I feel unwell" opens "Let's end it safely" with gentle guidance.
- **"While you were away" (both views).** If 2 or more hours have passed since you last looked, a pop-up lists the stages you passed. Valley walk also lists the stops you reached.
- **Breathe:** five slow breaths with a rising-sun animation and Psalm 46:10.
- **Goal reached and ending the fast:** tips for breaking the fast gently, matched to its length, plus Log first meal / Check my first meal. Fast history and a weekly count.
- Stage wording is cautious: it describes what's *likely* happening for most people, and marks where the evidence is mostly from animals.

### 6.7 Settings
- Change anything from setup.
- Weekend bank mode and cap.
- Encouragement: Scripture and quotes, quotes only, or tips only. This also controls the Psalm 23 verses in Valley walk.
- Go through setup again.

## 7. Designed, not built yet
- **Coach's take on the result screen.** One or two sentences under the food name, before the numbers. It says what this food means for your day and suggests the one best change, with a single button to apply it. It uses context: what's left today, a running fast, the weekend bank, the time of day, and this week's patterns. It should sometimes just give a green light. Options T1 (line), T2 (line + action, recommended) and T3 (coach with context) are on the canvas. **Decision needed.**

## 8. Not in this release
- Weekly meal plans and tailored recommendations: release 2, after 3–4 weeks of logs.
- Stored deals data and African-store deals.
- Sharing with a partner, social features, iPhone, and medical claims.
- Web-app limits, which come back in the Android app:
  - Barcode scanning: claude.ai pages can't reach the product database.
  - Automatic gym calories: Health Connect works only on Android. Gym calories are typed in by hand on the web.

## 9. Accessibility
WCAG 2.2 AA, plus the Android accessibility guidelines:
- Contrast of at least 4.5:1, and tap targets of at least 44 px on the web and 48 dp on Android.
- Screen reader labels and headings, and support for large fonts.
- Verdicts never shown by colour alone: they always come with words and icons.
- Motion turns off with the reduced-motion setting.
- The dark valley scenes keep text contrast.
- Checked with Accessibility Scanner before the Android test.

## 10. Success (phone test)
- The test runs for about 3 weeks from 2 December 2026, on the web app, before any Android upload.
- Each person logs at least 5 days a week.
- Weight trends in the right direction for each person.
- Verdict feedback (was the blood-sugar call right?) is reviewed as a diagnostic, not a target.
- Fasts are logged, including whether they were completed or ended early.

## 11. Assumptions and risks

### Assumptions to check during the test
- Claude recognises Nigerian dishes and portion sizes from photos well enough.
- Glycaemic index and load are a good enough stand-in for "insulin spike". The app always says "likely".
- The "bank what's left" mode with a daily cap feels fair and doesn't encourage under-eating.
- The Valley walk helps at the hard point (hour 45) rather than distracting.
- Each check costs 5–30 seconds and the person's own claude.ai allowance. That's acceptable during the test.
- Trolley search links reliably find products.

### Risks and how we handle them
- **Verdicts or fasting stages read as medical advice.** "Not medical advice" notes, cautious wording, and long-fast safety notes. "I feel unwell" always leads to ending the fast safely.
- **Photo calorie errors erode trust.** Ranges, confidence levels, and portion weights you can correct.
- **Banking or long fasts encourage under-eating.** Daily cap, a light-day check, and the "How are you holding up?" check-in.
- **Personal data.** Each person's log, photos, weights and fasts stay private to their own account. Photos go to Claude for that one check and aren't stored.
- **Android falls behind the web app.** Android still has the v1.0 features and the old fixed weekend bank. Bring it up to date before release.

## 12. What changed since v1.0
- **Platform:** the web app on claude.ai is now the test vehicle, and Android follows. Web was "not in first release" in v1.0.
- **Food diary:** a new Plate tab with meals, days, food actions (amount, move or copy, favourite, delete with Undo) and favourites.
- **Checking food:** "Type it" added. The Nigerian list grew to 33 dishes with WAFCT-based figures. Results let you weigh your own portion, and the spike rating scales with the amount.
- **Coaching result:** "What this plate does", "Make it steadier" (which changes what's logged), the ingredient X-ray, the fasting banner, a back button, a loading fact and a helpful error screen.
- **Weekend bank:** "bank what's left" with a daily cap, close the day, a breakdown screen, the weekend split and a light-day check. Unlogged days bank nothing.
- **Weight:** a goal weight, pace and goal date, plus weekly weigh-ins with a trend chart.
- **Fasting:** a new feature. It includes:
  - presets and a custom length
  - your why
  - cautious stage wording
  - the Valley walk (Psalm 23) and Classic views
  - the "How are you holding up?" check-in
  - "While you were away"
  - Breathe
  - break-fast tips
  - history.
- **Encouragement:** Scripture, quotes or tips, chosen in Settings.
- **Test length:** about 3 weeks on the web app, changed from 4 weeks.
