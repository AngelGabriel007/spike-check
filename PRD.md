# PRD — Spike Check (v1.0, agreed 2026-12-01)

## 1. Problem
Calorie apps say *how much* you ate, not *whether it was good for you* or which ingredients to watch. Nigerian dishes and African-store products are poorly covered by UK apps, yet some (swallows, fried snacks) have a big blood-sugar impact.

## 2. Users & situation
- Two test users (owner and partner), both on Android, separate accounts. Goal: general health and weight control (not a medical condition).
- Used at the shelf, at a restaurant or takeaway, or at the table, both **before eating** ("should I?") and **after** ("log it").

## 3. Goal
One scan answers "is this good for me, and is it likely to spike my blood sugar?" and keeps each person within their own calorie budget (owner: 2,400 kcal/day).

## 4. Core journey
1. **Scan**: barcode (most accurate), label (reads ingredients and nutrition panel), or meal photo (estimate shown as a range plus a confidence level).
2. **Verdict card**: calories, blood-sugar impact (Low/Medium/High) with a plain-words reason, up to 3 ingredients to watch, quality (Good/OK/Limit), calories left today.
3. **Act**: Log it, Log as treat, Skip, or Find cheaper (opens Trolley search).
4. **Today screen**: calories in, gym calories (Health Connect), progress to target, daily health summary.

## 5. First release
| Feature | Detail |
|---|---|
| Scan barcode, label or meal photo | Core |
| Blood-sugar impact and ingredients to watch | Core differentiator |
| Daily "eating healthy?" summary | Simple score with a reason |
| Calorie target and alerts | Alert at 70% by default (editable), plus 100% |
| Personal targets | Each person sets their own on first use |
| Gym calories | Read from Health Connect (Google Fit syncs into it) |
| Find cheaper | Opens Trolley search, packaged products only |
| Nigerian foods | Starter list of about 30 dishes with default portions |
| Treat days | See below |

**Treat days (budget within the week):** weekly budget = daily target × 7. Weekdays bank 200 kcal/day by default (editable), giving about 1,000 kcal for the weekend. At setup each person lists favourite treats (owner: Crunchy Nut, powdered milk, digestives, Oreos, honey roasted peanuts, popcorn). Any logged item can be tagged as a treat, which adds it to the treat list. On Fridays the app suggests 2–3 weekend options with portion, calories, blood-sugar impact and fit against banked calories.

## 6. Not in the first release
Weekly meal plans, tailored recommendations (release 2, after 3–4 weeks of logs); stored deals data and African-store deals; iPhone, web, social, medical claims.

## 7. Accessibility
WCAG 2.2 AA applied to mobile, plus Android accessibility guidelines: contrast ≥ 4.5:1, tap targets ≥ 48dp, TalkBack and large-font support, verdicts never conveyed by colour alone, text labels on all controls. Checked with Accessibility Scanner before testing.

## 8. Success (4-week test)
- Each person logs at least 5 days a week.
- Weight trends in the right direction for each person.

## 9. Assumptions to check during the test
- Photo AI recognises Nigerian dishes and portion sizes well enough.
- Barcode databases cover enough of the shopping, including African-store products.
- Glycaemic index/load is a good enough stand-in for "insulin spike".
- Google Fit data reaches Health Connect on both phones.
- Trolley search links reliably find products.
- Gym calories are shown separately and not added back to the budget.
- A thumbs up/down on each verdict stays in as a diagnostic, not a target.
- Treat banking defaults to 200 kcal/day.

## 10. Risks
- Verdicts read as medical advice → clear "not medical advice" note.
- Photo calorie errors erode trust → ranges and confidence levels.
- Meal photos are personal data → each person's data private to their account.
