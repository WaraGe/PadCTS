# PadCTS

[한국어](../README.md) | **English** | [中文](README.zh.md) | [日本語](README.ja.md) | [Русский](README.ru.md) | [ไทย](README.th.md)

<img src="icon.png" width="108" align="right" alt="PadCTS icon" style="border-radius:24px;">

A lightweight Android app that launches **Circle to Search and Gemini on the OPPO Pad Mini (OPD2515 · ColorOS 17) using only temporary root (`su`)**.

- **No Xposed, Vector, Zygisk or launcher hooks** — hooks inside `system_server` (Vector/Zygisk) caused `oplus.fg` `DeadObjectException` soft-reboot crashes on this tablet. PadCTS excludes that whole family of code.
- **Minimal permissions** — no `INTERNET`, `READ_LOGS`, `WRITE_SECURE_SETTINGS` or accessibility permission. Only the three permissions for the optional Breeno log watcher: `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`. Root is used only to run `su -c` commands.
- **Two Quick Settings tiles** — `Circle to Search (CTS)` and `Gemini`. Tapping collapses the shade first, then launches.
- **One-tap setup & restore stock** — set Google as the default assistant, turn screen reading (Assistant can see the screen) on/off, disable/re-enable Breeno, read-only check of HeyTap App Market. Values are backed up to `/data/adb/padcts/backup.env` before the first change.
- **Optional Breeno log watcher (off by default)** — reads `logcat -b system` through `su` and detects a bottom-bar long press (with Breeno disabled) and a power-button long press to launch CTS / Gemini. **No ADB `READ_LOGS` re-grant**, turn it off at once from the notification. While the watcher is on, a **resident (warm-up) helper** (`padcts.sh warm`, a single `app_process`) pre-binds the `IVoiceInteractionManagerService` binder so a detected gesture is one pipe line away (closed cleanly via pipe EOF + `warm.pid` check when the watcher stops or the generation changes).
- **Hide from recents toggle (off by default)** — hides only this screen's task from recents with `ActivityManager.getAppTasks()` → `AppTask.setExcludeFromRecents`, with no root or hooks. The tile trampoline (`TriggerActivity`) task is never touched.
- **Five selectable app icons (v0.2.1)** — tap one of **Amber, Indigo, Aurora, Titanium, Violet** in the `ICON` card and PadCTS switches the five `<activity-alias>` entries with `PackageManager.setComponentEnabledSetting(..., DONT_KILL_APP)`. The chosen alias is enabled first, the other four disabled afterwards, and the choice is saved in the `ui` SharedPreferences (`icon`).
- **Six languages (v0.2.2)** — the whole app UI is available in **한국어 · English · 中文 · 日本語 · Русский · ไทย**. The `LANGUAGE · 언어` card offers `Auto (device language)` plus each language under its own name. Auto follows the device locale; `zh-CN`/`zh-TW`/`zh` map to Chinese, and **any unsupported language falls back to English**. Tapping saves to SharedPreferences and applies immediately; `busy`/`triggering`/`watchBusy` are guarded.
- **Interactive STATUS checklist (v0.2)** — badge (`N/7 ready`), nine items (temporary root, notification permission, Google app, default assistant, screen reading, Breeno, HeyTap App Market, Breeno log watcher, fast call) that can be tapped to re-check only that item, with a result callout and the fix (permission request, notification settings, app details, Shark-en/KernelSU guidance).
- **Elapsed time + route (v0.2)** — trigger result callouts, toasts and the last-run record show actual call time and route (`Fast call` / `Direct call` / `Fallback`), e.g. `Gemini call complete · 12ms (Fast call)`.

Version: **v0.2.8** (pre-release before on-device verification · keep the callout across a second theme switch + fix watcher stop retry check)

---

## Honest limits

> **Without Vector hooks the OS blocks intercepting the bottom gesture bar and the hardware power button, so PadCTS safely replaces them with Quick Settings tiles, one-tap launch and the Breeno log watcher.**

- Real "gesture bar long press" / "power button hardware intercept" hooks require Vector/Zygisk inside `system_server` / `com.android.launcher`. PadCTS does not use that approach.
- Instead it offers three safe routes: (1) Quick Settings tiles, (2) in-app one-tap test buttons, (3) `su` log watching (system log patterns left while Breeno is disabled).
- 🔴 **This build has not been verified on a real OPD2515 · ColorOS 17 device.** The direct call (`showSessionFromSession`) and log patterns are based on what [`JngVedere/OPD2515_CST`](https://github.com/JngVedere/OPD2515_CST) observed on OPD2515; actual behavior in this app needs on-device checking.

---

## Usage (3 steps)

1. Temporarily root with **Shark-en v2.6.1** and allow PadCTS's `su` request in **KernelSU v3.3.1**.
2. In **SETUP**, tap **[Set Google as default assistant]** → **[Turn on screen reading]**. If you will use the log watcher, tap **[Disable Breeno]** too (original values are backed up automatically).
3. In **TRIGGERS**, verify **[Test Circle to Search]** and **[Test Gemini]**, then add the **'Circle to Search (CTS)'** and **'Gemini'** tiles in the notification panel edit screen.

> ⚠️ Watcher and tile runs work only while the screen is on and unlocked (the lock screen asks for unlock first).

### Screen layout

| Card | Contents |
|---|---|
| Header | `PadCTS` · dark/light theme toggle · refresh status |
| STATUS · Current status | `N/7 ready` badge · tap to re-check an item + callout + fix · temporary root (su) · notification permission · Google app · default assistant · screen reading · Breeno · HeyTap App Market · Breeno log watcher · fast call |
| SETUP · One-tap setup & restore stock | Set Google as default assistant · screen reading on/off · enable Google app (when needed) · disable/re-enable Breeno · restore stock |
| TRIGGERS · One-tap launch | Test Circle to Search · Test Gemini (per-step log + **ms/route callout**) · Quick Settings tile help · Breeno log watcher on/off |
| RECENTS · Hide from recents | Hide from recents toggle (off by default) · guidance |
| ICON · App icon | Five previews (Amber·Indigo·Aurora·Titanium·Violet) · selected border/check badge · launcher delay note |
| LANGUAGE · Language | Auto (device language) · 한국어 · English · 中文 · 日本語 · Русский · ไทย — tap to save and apply immediately |
| GUIDE | Shark-en temporary root 3 steps · honest limits · pre-verification notice · collapsible "Good to know" |

---

## How it works

```
/data/adb/padcts/                    ← PadCTS only
  padcts.sh                          ← status | trigger | watch | watch-stop | warm | warm-stop | warm-status (deployed from APK assets)
  trigger-helper.dex                 ← small direct-call helper run by su + app_process (one-shot + resident daemon protocol)
  backup.env                         ← original values saved before the first change (0600)
  watch.pid                          ← log watcher PID
  warm.pid                           ← resident (warm-up) helper PID (trusted/killed only after cmdline check)
```

### 1. Circle to Search / Gemini trigger order

Every step runs through `su` and stops at the first accepted request.

**Fast path (v0.1.12)**: while the watcher is on, the **resident helper** held by `WarmHelper` (`padcts.sh warm` → `app_process --nice-name=padcts-warm TriggerHelper daemon`) has already cached the `IVoiceInteractionManagerService` binder and method. One line (`gemini`/`cts`) on the pipe calls `showSessionFromSession` immediately through the cached binder — no `su` fork, no `app_process` cold start, no `status` script, no binder lookup. If the helper is missing (watcher off) or unresponsive, it is restarted once and retried, then falls back to the one-shot path below. On `DeadObjectException` the helper rebinds once and retries once. One-tap buttons and tiles also reuse a live helper first.

**One-shot cold path (fallback, same as v0.1.11)**:

| Order | Circle to Search (CTS) | Gemini |
|---|---|---|
| 1 | `padcts.sh trigger cts` → `app_process` helper calls `IVoiceInteractionManagerService.showSessionFromSession(null, {omni.entry_point=1, invocation_time_ms}, 7)` | `padcts.sh trigger gemini` → same call without the CTS argument |
| 2 | `am start -n …AssistantHandoffActivity` (Google handoff activity) | `am start -a ….action.CLASSIC_GSA_VOICE_SEARCH -p com.google.android.googlequicksearchbox` |
| 3 | `am start -a android.intent.action.ASSIST` | `am start -a android.intent.action.ASSIST` |
| 4 | `am start -a android.search.action.GLOBAL_SEARCH -p com.google.android.googlequicksearchbox` | `am start` Gemini app (`com.google.android.apps.bard`, if installed) |
| 5 | — | `am start -a android.search.action.GLOBAL_SEARCH -p com.google.android.googlequicksearchbox` |

- The direct call's `flags=7`, `omni.entry_point=1`, and the handoff/voice-search/global-search intents are grounded in OPD2515 observations by `JngVedere/OPD2515_CST`.
- **Lens / Search Live deep links close themselves on this ROM**, so they are intentionally left out of the fallbacks.
- The direct call runs in a root (uid 0) `app_process`, bypassing the app's hidden-API limits (not Xposed/Zygisk). If the system refuses, the next fallback runs immediately.

### 2. Breeno log watcher (optional, off by default)

```
su -c "sh /data/adb/padcts/padcts.sh watch"
  → logcat -b system -T 1 -v threadtime -s ActivityManager:W KEYLOG_SinglePowerKeyMonitor:V KEYLOG_PhoneWindowManagerExtImpl:V UserAwareMgr:I
```

| Log | Detected | Runs |
|---|---|---|
| `ActivityManager` W `Unable to start service Intent { …ACTIVATE_SPEECH_ASSIST… } … mCallingUid=<SystemUI/launcher UID> } U=0: not found` | Bottom gesture bar long press (Breeno disabled) | Circle to Search |
| Same line, `mCallingUid=1000` | Three-button home long press | Circle to Search (power long-press tail ignored by 1s window) |
| `KEYLOG_SinglePowerKeyMonitor` `PowerKey:onLongPress` | Power button long press | Gemini |
| `KEYLOG_PhoneWindowManagerExtImpl` `PowerKey: send base.powerPress…` / `onMultiPress … count:2` | Power single/double press (dedupe only) | — |
| `UserAwareMgr` I `process killed: {pkgName='com.google.android.googlequicksearchbox'…` | Google stopped by recents cleanup | Status only (no launch) |

- Raw log text is never stored or sent anywhere; only structured event kinds are handled. The notification **[Stop]** action or the app button cleans up the `watch.pid` process immediately.
- `watch.pid` is trusted/killed only after checking `/proc/<pid>/cmdline` is `logcat` (or the `padcts.sh watch` shell), protecting against PID reuse.

### 3. Backup · restore stock

- Before the first change, `assistant`, `voice_interaction_service`, `assist_structure_enabled`, `assist_screenshot_enabled`, `breeno_state` are saved to `backup.env` (0600, single-quote format) written atomically via `backup.env.tmp` → `mv -f`. Existing backups are never overwritten.
- **[Restore stock]** deletes `null` values and restores the others, then re-reads the status and removes `backup.env` **only when every value matches**. A partial restore or timeout keeps the backup so you can retry.

---

## Build & test

Android SDK (`platforms;android-35`, `build-tools;35.0.0`) and JDK 17 are all you need. No Gradle dependencies.

```bash
# 1) tests: JVM 803 checks + padcts.sh 80 checks + CI helper 38 checks
sh tests/run-tests.sh

# 2) APK build → padcts-unsigned.apk (builds the helper dex and embeds it as assets/padcts/trigger-helper.dex)
export ANDROID_HOME=/path/to/android-sdk
bash build.sh

# 3) sign (keystore is kept outside the repository)
apksigner sign --ks /path/to/padcts-release.jks --ks-key-alias padcts \
  --out PadCTS-0.2.3.apk padcts-unsigned.apk
apksigner verify --verbose --print-certs PadCTS-0.2.2.apk
zipalign -c 4 PadCTS-0.2.2.apk
```

The emulator UI smoke test (`ci/emulator-smoke.sh`) runs on API 34 and checks card text as **Korean|English** pairs, so it passes on both the emulator default `en-US` and a Korean locale.

---

## Changes (v0.2.3)

- Patch build: `dev.warage.padcts` v0.2.3 (versionCode 17), minSdk 28, targetSdk 35, same three permissions · zero hooks.
- **STATUS tap result callout stayed in the old language**: `checkResult` is a pre-localized `StatusCheck.Row`, so switching the language and re-rendering left only that callout in the previous language → `onLanguageChoice()` re-evaluates the same item with `StatusCheck.evaluate(checkResult.item, status, checkEnv())`.
- **Running watcher notification and channel name stayed in the old language**: `WatcherService.refreshNotification(Context)` re-posts the standing notification and refreshes the channel name/description in the new language (re-posting the same channel id only updates name and description); called from `onLanguageChoice()`.
- **Last watcher event is translated at display time**: `KEY_LAST_EVENT` now stores the Lang key (`watch_event_bar` / `watch_event_home` / `watch_event_power` / `watch_event_google_died`); the notification body and the `Watcher log: …` caption resolve it through `Lang.t()`. Text saved by older builds passes through unchanged.
- **Quick Settings tile label follows the app language**: `Lang` gains `tile_label_cts` and `tile_label_gemini`; `BaseLaunchTile.onStartListening()` calls `tile.setLabel(Lang.t(labelKey()))` on API 29+ (API 28 keeps the resource label).
- Tests: JVM 803 → **815 checks**, `padcts.sh` 80, CI helper 38.

## Changes (v0.2.2)

- Six-language build: `dev.warage.padcts` v0.2.2 (versionCode 16), minSdk 28, targetSdk 35, same three permissions · zero hooks.
- **Pure-Java `Lang.java`**: translation table for `ko`/`en`/`zh`/`ja`/`ru`/`th` (300+ keys) with automatic detection and manual priority. Missing/`system` follows the device locale (`ko`/`en`/`zh` including `zh-CN`·`zh-TW`/`ja`/`ru`/`th`); **every other language (`fr`, `de`, `es`, `vi`, `ar` …) falls back to English**. `Languages.java` reads the `ui` SharedPreferences (`lang`) and the device locale.
- **`LANGUAGE · 언어` card**: `Auto (device language)` + `한국어`/`English`/`中文`/`日本語`/`Русский`/`ไทย` shown as self-names; tap saves and re-renders immediately while guarded by `busy`/`triggering`/`watchBusy`.
- **All UI strings translated**: MainActivity, StatusCheck, TriggerPlan/TriggerRunner, IconChoice/LauncherIcons, CtsRepository/RootRunner/RecentAppsHider, WatcherService notifications/stop action, Quick Settings tile subtitle/toast, accessibility descriptions. Zero missing keys, zero empty strings.
- **Localized tile label resources**: default `res/values/strings.xml` is English fallback; `values-ko`/`values-zh`/`values-ja`/`values-ru`/`values-th` add translated tile labels and channel names.
- **GitHub docs**: language bar at the top of the Korean README + translated docs in English, Chinese, Japanese, Russian and Thai.
- Tests: JVM 693 → **803 checks**, `padcts.sh` 80, CI helper 38. The emulator smoke script now accepts Korean or English text and checks the `LANGUAGE` card and six self-names.

### Known unverified items

- **On-device behavior not yet confirmed**: immediate language switching from the `LANGUAGE` card, notification/tile text in the chosen language, and keeping in-flight work during a switch are all pending OPD2515 verification.
- **Language switch on device**: whether the STATUS tap callout, the standing watcher notification, the channel name and the Quick Settings tile label switch to the new language right after a tap on OPD2515 · ColorOS 17 — and whether re-posting keeps the foreground-service notification intact — is still pending on-device verification. (API 28 has no `Tile.setLabel`, so its tile label keeps the device-locale resource.)
- **Emulator UI smoke**: cannot run locally here (no `/dev/kvm`); only the script/text checks were run. CI API 34 smoke accepts both Korean and English locales.

---

## License

GPL-3.0-only. See [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md) for third-party notices.
UI design system inspired by [`wolfdate25/ember`](https://github.com/wolfdate25/ember); trigger/log facts from [`JngVedere/OPD2515_CST`](https://github.com/JngVedere/OPD2515_CST).
