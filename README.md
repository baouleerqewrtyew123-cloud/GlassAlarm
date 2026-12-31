<div align="center">

**English** · [Русский](README.ru.md)

</div>

<div align="center">
  <img src="assets/hero-en.svg" width="100%" alt="GlassAlarm — Android alarm clock with missions, MP3 ringtones, sleep music and Liquid Glass style">
</div>

<p align="center">
  <a href="https://github.com/baouleerqewrtyew123-cloud/GlassAlarm/releases/latest"><img src="https://img.shields.io/badge/DOWNLOAD-APK%202.4.1-171013?style=for-the-badge&logo=android&logoColor=ff4d6d" alt="Download APK 2.4.1"></a>
  <a href="https://github.com/baouleerqewrtyew123-cloud/GlassAlarm/actions/workflows/build.yml"><img src="https://github.com/baouleerqewrtyew123-cloud/GlassAlarm/actions/workflows/build.yml/badge.svg" alt="Build APK"></a>
  <br>
  <img src="https://img.shields.io/badge/KOTLIN-2.1.21-171013?style=for-the-badge&logo=kotlin&logoColor=f5e6e9" alt="Kotlin 2.1.21">
  <img src="https://img.shields.io/badge/COMPOSE-171013?style=for-the-badge&logo=jetpackcompose&logoColor=f5e6e9" alt="Jetpack Compose">
  <img src="https://img.shields.io/badge/ANDROID-8.0%2B-171013?style=for-the-badge&logo=android&logoColor=f5e6e9" alt="Android 8.0+">
  <img src="https://img.shields.io/badge/VERSION-2.4.1-171013?style=for-the-badge&logo=git&logoColor=f5e6e9" alt="Version 2.4.1">
  <img src="https://img.shields.io/badge/LICENSE-GPL--3.0--or--later-171013?style=for-the-badge&logo=opensourceinitiative&logoColor=f5e6e9" alt="License GPL-3.0-or-later">
</p>

<div align="center">
  <img src="assets/divider.svg" width="100%" alt="">
</div>

**GlassAlarm** is a free, local-first alarm clock for Android in **Kotlin + Jetpack Compose**: wake-up missions, your own AI key, custom MP3 ringtones, a full-screen alarm background, an additive quick alarm, a 15-tap emergency skip, sleep music with covers and an off-timer, and three complete visual styles — **Default**, **Liquid Glass** and **Frosted Glass**.

- No accounts, no ads, no Pro tier, no analytics, no cloud and no privacy-policy walls — **everything is free and stays on the device**.
- Russian and English, switchable right on the welcome screen.
- Built by GitHub Actions; APKs are attached to [Releases](https://github.com/baouleerqewrtyew123-cloud/GlassAlarm/releases/latest).

<div align="center">
  <img src="assets/divider.svg" width="100%" alt="">
</div>

## 📥 Download

Ready APK: [**Releases → `GlassAlarm-2.4.1.apk`**](https://github.com/baouleerqewrtyew123-cloud/GlassAlarm/releases/latest) (version 2.4.1, versionCode 9, ~40 MB, Android 8.0+). Allow installation from unknown sources and install.

> The release APK is signed with the project key from GitHub Secrets (v2 signature); the debug APK is attached next to it together with `SHA256SUMS.txt`.

On first launch choose the language and style, then open **Options → Permissions** and allow notifications, exact alarms, full-screen alarms and **Display over other apps** — this is what makes the alarm throw its full-screen screen over any app. Camera permission is requested only when you use a camera mission.

<div align="center">
  <img src="assets/divider.svg" width="100%" alt="">
</div>

## ✨ Features

### Alarms that actually wake you up

- **Full-screen ringing screen** — the moment the alarm fires, the app opens its own full-screen ringing UI over the lock screen and over other apps (with the overlay permission). No “open the app first” step: ringing, background, missions and snooze all live on one screen. Back is blocked while the alarm rings.
- **Your alarm background** — choose any image for each alarm; it fills the whole ringing screen behind the mission. It is stored separately from the app background.
- **Your own MP3 ringtones** — in the sound picker tap **Add your own MP3**; the file is stored in the app and shared with the sleep-music library.
- **Up to five sequential missions** per alarm, all configurable one by one.
- **Gentle volume wake-up**, vibration, snooze with a configurable count, exact `AlarmManager.setAlarmClock` scheduling, reboot/timezone rescheduling and a foreground ringing service.
- **Wake-up check** — after dismissing the alarm GlassAlarm rings again after 1–10 minutes unless you confirm that you are awake.
- **Habit alarm** — a three-step flow: habit → time → mission.
- **Quick alarm** — no missions, no snooze. Tap **+1 min, +5 min, +10 min, +15 min, +30 min or +1 hour**: every tap adds to the ring time. Two taps on `+1 min` = rings in 2 minutes; `+1 hour` then `+15 min` = rings in 1 h 15 min. **Reset** clears the accumulated time.
- **Emergency skip — two-stage humiliation** — hidden at the bottom of the ringing screen. Pressing **Emergency skip** silences the ringtone and vibration immediately. First read the long confession and tap the big button **15 times** (each tap pulses, fills the ring and vibrates). Then the keyboard opens and a ready UwU catboy confession template is shown; **copy it word for word on one line** (typos in up to 10 words are allowed), including the humiliating actions inside `**...**` (for example `**guiltily lowering my ears and tucking my tail between my paws**`). Any mistake clears the whole text and you start over. Closing the emergency screen brings the ringtone back. Only an exact copy dismisses the alarm; the wake-up record is marked as an emergency skip.

### Alarm guard — making bypass hard

An ordinary alarm screen can be escaped with Home, Recents, the power menu or Settings. GlassAlarm adds a user-enabled **Accessibility alarm guard** that is active **only while an alarm is actually ringing**:

- **Power menu** — detects the system shutdown/reboot dialog (`GlobalActions` / power-menu windows and texts) and immediately closes it with `GLOBAL_ACTION_BACK`.
- **Settings, uninstall/permission screens, Home, Recents and other apps** — immediately brings the ringing activity back to the front; if the activity is not in front, a full-screen **`TYPE_ACCESSIBILITY_OVERLAY`** covers the desktop, status bar and navigation bar and returns to the alarm on tap. Permission dialogs and the keyboard are explicitly allowed so camera permission and typing missions still work.
- **Lock Task Mode** — the ringing activity calls `startLockTask()` and hides system bars; the task is excluded from Recents and stops lock task only on dismiss/snooze.
- **No predictive back** — `android:enableOnBackInvokedCallback="false"` in the manifest so Android 16 does not bypass the legacy Back interception.
- **Foreground service + `START_STICKY`** — the ringing service keeps the process alive and restores ringing state after being restarted; `onTaskRemoved` restarts the service and reopens the ringing screen after the app is swiped from Recents.
- **Reboot protection** — the ringing state is persisted; on `BOOT_COMPLETED` the `BootReceiver` schedules the ring broadcast for “right now” so rebooting does not dismiss an active alarm.
- **No Device Admin, no `Intent.ACTION_CLOSE_SYSTEM_DIALOGS`, no `onBackPressed`-only hacks.**

The guard is opt-in: enable **Options → Permissions → Alarm guard (Accessibility)**. Android shows a standard accessibility warning; GlassAlarm only uses it for the alarm scenarios above and collects no data. Without it the alarm still opens full-screen via notification and `SYSTEM_ALERT_WINDOW`, but Android may allow Home/Recents or the power menu to escape.

### Missions — configurable, previewable, motivating

| Mission | What you configure | What happens at wake-up |
| --- | --- | --- |
| **Find items at home (AI)** | Household items from the preset list or your own; AI provider, model and key | Take a photo for each chosen item in order; if several items are in the same frame, AI accepts them all at once |
| **Find the color tiles** | Grid 4×4 / 5×5 / 6×6; 3 / 5 / 7 target tiles | Tap every tile matching the target color; a wrong tile resets progress |
| **Type the text** | 1–3 phrases; short or long texts | Type each phrase exactly, one after another |
| **Math** | 1 / 3 / 5 problems; Easy / Normal / Hard | Solve the equations; difficulty changes the ranges and operations |
| **Barcode or QR code** | Scan the code in advance; 1–3 scans required | Scan the same saved code again — twice or three times if configured. Any other code is rejected |
| **Shake** | 10 / 25 / 40 / 60 shakes; Normal or Strong threshold | Shake the phone hard until the ring fills; only strong acceleration spikes count |

- **Preview mission** — every mission configuration sheet has a **Preview mission** button. It opens a full-screen alarm preview with your current alarm background, the same time and label, and the real interactive mission. Complete it to see the celebration and close the preview. Nothing is saved and no alarm sound plays.
- **Celebration after every mission** — confetti, a springy check mark and a random motivational phrase. In a real alarm the next mission starts after the animation; in preview a Done button appears.
- **Removed for good:** steps, squats, “say it in English in rhythm” and photo-only missions are not part of GlassAlarm.

### Sleep music

- **Your own MP3 library** — add MP3 (or other MediaPlayer-friendly audio) files with the **Add your own MP3** button. The same library feeds both alarm ringtones and sleep music, and files are copied into private app storage.
- **Covers for sounds** — attach a picture to any sound; it appears in the sound list, the sound picker and the large now-playing card.
- **Background playback with an off-timer** — choose 5, 15, 30, 60, 90 or 120 minutes (or no timer). A foreground service loops the track, shows a notification with a Stop action and turns the music off automatically when the timer ends. An alarm silences sleep music immediately.
- **Sleep mode and sleep reports are gone** — no accelerometer tracking, no microphone recording and no sleep history; only the music player remains.

### Your own AI key

Open **Options → AI connection** and choose a provider:

| Provider | Default base URL | Default model |
| --- | --- | --- |
| OpenAI-compatible | `https://api.openai.com/v1` | `openai/gpt-4o-mini` |
| OpenRouter | `https://openrouter.ai/api/v1` | `openai/gpt-4o-mini` |
| Gemini | `https://generativelanguage.googleapis.com/v1beta` | `gemini-2.0-flash` |

Paste your key, adjust the base URL or model if needed, tap **Test connection**, then **Save AI settings**. Keys are stored only in the app’s private preferences; requests go straight from the phone to the provider you configured. HTTP (cleartext) endpoints are allowed for local Ollama / LM Studio servers. The AI photo is resized to 1024 px and sent only when you press **Check with AI**.

### Backgrounds and appearance

- **App background** — choose your own picture behind tabs, settings, menus and the welcome screen. It is cropped to fill the screen and darkened for readability. It is **never** used on the alarm ringing screen.
- **Alarm background** — a separate picture per alarm, shown only while that alarm rings.
- **Three styles** — Default (deep dark cards, crimson accent), Liquid Glass (translucent dark glass, luminous orbs, hairline specular rims) and Frosted Glass (milky light panels, airy depth), all with adjustable glass depth, palettes, fonts and backgrounds.
- **Snooze lock** — after snoozing, the alarm switch, editor and delete action stay locked until the alarm rings again, so a snooze cannot be cancelled by unlocking the phone and opening the app.
- **Item hunt checks** — with several chosen items the AI checks them one by one by default (check 1 — first item, check 2 — second item); if several items are in the same photo, all of them count at once.
- **Ten palettes** — Glass Dark, Crimson, Blue, Violet, Emerald, Orange, Solar, Teal, Rose, Minimal.
- **Fonts** — System, Serif, Mono or your own `.ttf` / `.otf` imported from the device.
- **Text size** — 85–120 % slider.

### Animations everywhere

- See-through sliding animated **bottom dock** with a springy selection pill, scaled icons and press feedback.
- Animated **screen transitions** between tabs, subpages, the alarm editor, the habit flow and the ringing screen.
- Springy **press animation** on every button, card, chip, FAB and dock item.
- Animated **FAB speed dial** with rotating plus and staggered actions.
- **Animated alarm list** — cards animate when added, removed or reordered.
- Animated progress rings, waveform, sleep-music cover art, selection chips and the emergency-skip button.
- **Confetti celebration** after every completed mission.

### Reports

- Weekly **wake-up report** with previous/next week navigation.
- Average wake-up time, number of wake-ups and a 7-day bar chart.
- Daily lists; emergency skips are labelled in the wake-up history.
- The sleep report has been removed together with sleep mode.

<div align="center">
  <img src="assets/divider.svg" width="100%" alt="">
</div>

## 🔐 Permissions

| Permission | Why |
| --- | --- |
| Notifications | Ringing alarm notification, full-screen intent and the sleep-music player status |
| Exact alarms / Alarm clock | Ring at the exact minute and show the alarm icon |
| Full-screen intent | Show the mission screen over the lock screen |
| Display over other apps | Force the ringing screen over whatever app is open |
| Accessibility (Alarm guard) | While an alarm rings only: close the power menu, return from Home/Recents/Settings, and show a full-screen accessibility overlay |
| Camera | Barcode scanning and the AI photo mission (requested when used) |
| Foreground services | Play the alarm reliably and run the sleep-music player with its off-timer |
| Wake lock / vibrate / boot completed | Keep ringing and restore alarms after reboot |
| Internet | Only for the AI provider request you configure |
| Battery optimization exemption (optional) | Helps OEMs keep alarms and sleep music alive |

GlassAlarm contains no ads, trackers, accounts or telemetry. There is no privacy policy to accept because there is no server collecting your data.

<div align="center">
  <img src="assets/divider.svg" width="100%" alt="">
</div>

## 🛠 Build and release

No local Android SDK is needed: the APK is built by GitHub Actions in [`.github/workflows/build.yml`](.github/workflows/build.yml).

- Push to `main` or a `v*` tag, or run `gh workflow run build.yml --ref main`.
- The workflow installs Android 16 (API 36) platform/build-tools on the runner, runs unit tests, assembles debug and release APKs, uploads artifacts and — for tags — creates a GitHub Release with both APKs and `SHA256SUMS.txt`.
- Release signing uses repository secrets: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. Without them the release APK is signed with the runner debug key.

```bash
# only if you have your own Android SDK installed
./gradlew :app:testDebugUnitTest :app:assembleRelease
```

**Stack:** Kotlin 2.1.21, Jetpack Compose BOM 2025.05.01, Material 3, AGP 8.11.1, Gradle 8.13, compileSdk 36, minSdk 26. CameraX 1.4.2, ML Kit barcode-scanning 17.3.0 (bundled offline model), ExifInterface 1.4.1, AlarmManager, foreground services, `MediaPlayer` for custom MP3 ringtones and sleep music, `SharedPreferences` JSON storage, `AccessibilityService` + `TYPE_ACCESSIBILITY_OVERLAY` + Lock Task Mode alarm guard. No database, no DI framework, no navigation library, no backend.

```
app/src/main/java/com/glassalarm/app/
├── MainActivity.kt              # animated navigation, tabs, sliding dock, onboarding gate
├── GlassAlarmApplication.kt     # locale, notification channels
├── data/                        # models, mission codec, JSON preferences
├── alarm/                       # scheduler, receiver, ringing service + full-screen activity
├── music/                       # sleep-music foreground service with MP3 playback and off-timer
├── ai/                          # OpenAI-compatible / OpenRouter / Gemini client
├── ui/                          # Compose screens, glass components, missions, preview, celebration
└── util/                        # sound playback, system intents
```

## 📄 License

GlassAlarm is free software: you can redistribute it and/or modify it under the terms of the **GNU General Public License v3.0** as published by the Free Software Foundation. See [LICENSE](LICENSE).

<div align="center">
  <sub>made with ♥, Kotlin and crimson glass · if it helps you wake up — star the repo</sub>
</div>
