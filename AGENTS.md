---
description: Always-on workspace rules for «دوائي» (Dawai) — Arabic Prescription Scanner & Family Medication Reminder Android App.
---

# «دوائي» (Dawai) — Workspace Agent Rules

Native Android app (`com.dawai.app`, Kotlin + Jetpack Compose Material 3 RTL + Room + AlarmManager + Bundled CameraX + Automatic In-App Updates + Gemini Interactions API) hosted at `https://github.com/Elamin75/Dawai`.

## 1. Mandatory Product & Engineering Guardrails
- **100% Arabic RTL User Interface:** Every user-facing screen, dialog, notification, and TTS readout must be in natural Arabic (`LayoutDirection.Rtl`). The AI prescription scanner reads both Arabic and English prescriptions and translates instructions into simple Arabic while preserving original brand names for box verification.
- **Vector-Only Zero-Emoji + Tajawal Design System:** Never render raw Unicode emojis anywhere in the Compose UI, notifications, or release notes. Always use the bundled `Tajawal` font family (`Type.kt`), custom Canvas medical illustrations (`DawaiMedicalArt.kt`), Material Rounded vector icons (`ProfileAvatarBadge`, `PeriodVectorIcon`), crisp `PureCardSurface` + `HairlineBorder` cards, and `surfaceTint = Color.Transparent` (zero M3 lavender tint).
- **False-Negative Clinical Safety First:** Never auto-schedule AI-extracted medications silently. Every scan must pass through the human-in-the-loop review screen (`ScanReviewScreen`) showing cropped handwriting snippets and confidence indicators (`HIGH` / `MEDIUM` / `LOW`).
- **Gemini API Rules:** Always use current Gemini models (`gemini-helium` default, `gemini-3.5-flash-lite` fast high-availability failover, `gemini-4-neon` high-accuracy option) via the stable Interactions API (`POST https://generativelanguage.googleapis.com/v1/interactions`). Never downgrade to deprecated `gemini-2.5-*`, `gemini-2.0-*`, or `gemini-1.5-*` models.
- **Android Exact Alarm Compliance:** Use `SCHEDULE_EXACT_ALARM` (never restricted `USE_EXACT_ALARM`), always check `AlarmScheduler.canScheduleExactAlarms(context)`, and preserve lock-screen `AlarmActivity` + `BootReceiver` rescheduling.
- **Cross-Platform Gradle Hygiene:** Never commit machine-local JDK paths (`org.gradle.java.home`), API keys, or `local.properties` into the repository. Keep `gradlew` executable (`git update-index --chmod=+x gradlew`).

## 2. Standard CI/CD & Release Delivery Workflow
1. **Quality Gate Before Push:** Run `./gradlew testDebugUnitTest assembleRelease` locally (or on PR) to verify unit tests and R8 minification/resource shrinking pass with zero errors.
2. **Cumulative `release_notes.json` Rule:** Before pushing user-facing changes to `main`, update `app/src/main/assets/release_notes.json` with concise Arabic (`ar`) and English (`en`) bullets (`< 500` chars per language, zero emojis, zero raw `&`, `<`, `>`).
3. **Automatic CI Build & Internal Release (`build.yml`):** Every push to `main` automatically runs:
   - `node --check` on publisher scripts + `release_notes.json` validation
   - `./gradlew testDebugUnitTest`
   - `./gradlew assembleRelease` + `./gradlew bundleRelease -PusePlayUploadKey=true` (auto-versioned `1.<GITHUB_RUN_NUMBER>`)
   - Publishes `Dawai.apk`, `Dawai.aab`, `version.json`, and R8 `mapping.txt` to GitHub Releases (`v<N>`)
   - Uploads `Dawai.aab`, `mapping.txt`, and localized release notes to Google Play `internal` track (gracefully skipped until `PLAY_SERVICE_ACCOUNT_JSON` secret is configured).
4. **Staged Production Promotion (`promote-release.yml`):** After confirming an Internal build on device, promote without rebuilding via `node scripts/promote_release.mjs` (`--percent 25`, `--full`, `--complete`, `--halt`, `--version <N>`) or via GitHub Actions **Promote Tested Release to Google Play**.
