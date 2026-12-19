# Larp — Dark Luxury Android Tablet App & Widgets

A native Android tablet app (Kotlin + Jetpack Compose + Jetpack Glance) featuring a dark-luxury obsidian & brushed champagne-gold interface and **4 independent selectable home-screen widgets**:

1. **Larp — Habit Grid** (`LarpHabitWidget`): Weekly habit grid with Today-only one-tap completion, solid gold tiles, and live weekly percentage.
2. **Larp — Assignments** (`LarpAssignmentsWidget`): Priority-sorted assignments with progressive due-date urgency highlighting and one-tap completion.
3. **Larp — Consistency** (`LarpConsistencyWidget`): Compact brushed-gold daily completion area chart and top 3 habits for the month.
4. **Larp — Mental State** (`LarpMentalWidget`): Quick Mood & Drive steppers with a 7-day gold/platinum dual-line trend chart.

## In-App Features
- **Editable Habits:** Tap `EDIT HABITS` inside Larp to add, rename, change custom monochrome icons, or remove habits.
- **Animations:** Filled-gold rising sun for `06:00 Rise`, odometer rolling numbers, sliding `W1–W4` week control, animated `+` assignment drawer, bespoke dark-luxury calendar with fast 12-month picker, and 3-stage assignment completion (**left-to-right strike → paper crumple → parabolic toss into the lower-right garbage bin**).
- **Courses Pre-loaded:** Math, Digital Logic, Fundamental Programming Concept, Aspirasi, Database.
- **Themes:** Switch between **Obsidian** and **Smoked Glass**.

## Building the APK
- **Option A (Android Studio):** Open this folder in Android Studio → **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
- **Option B (GitHub Actions):** Push this repository to GitHub; `.github/workflows/build-apk.yml` automatically compiles and uploads `app-debug.apk`.
- **Option C (Local CLI):** Requires JDK 17 + Android SDK (API 35) + Gradle 8.10+, then run `gradle assembleDebug`.
