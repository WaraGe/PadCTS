# PadCTS

[한국어](../README.md) | **English** | [中文](README.zh.md) | [日本語](README.ja.md) | [Русский](README.ru.md) | [ไทย](README.th.md)

<img src="icon.png" width="108" align="right" alt="PadCTS icon" style="border-radius:24px;">

A lightweight Android app that launches **Circle to Search and Gemini on the OPPO Pad Mini (OPD2515 · ColorOS 17) using only temporary root (`su`)**.

- **No Xposed, Vector, Zygisk or launcher hooks** — hooks inside `system_server` (Vector/Zygisk) caused `oplus.fg` `DeadObjectException` soft-reboot crashes on this tablet. PadCTS excludes that whole family of code.
- **Minimal permissions · 0 hooks** — exactly 5 permissions: three for the optional Breeno log watcher (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`) plus two for in-app updates (`INTERNET`, `REQUEST_INSTALL_PACKAGES`). No `READ_LOGS`, `WRITE_SECURE_SETTINGS`, external storage or accessibility permission. Root is used only to run `su -c` commands.
- **Two Quick Settings tiles** — `Circle to Search (CTS)` and `Gemini`. Tapping collapses the shade first, then launches.
- **One-tap setup & restore stock** — set Google as the default assistant, turn screen reading (Assistant can see the screen) on/off, disable/re-enable Breeno, read-only check of HeyTap App Market. Values are backed up to `/data/adb/padcts/backup.env` before the first change.
- **Optional Breeno log watcher (off by default)** — reads `logcat -b system` through `su` and detects a bottom-bar long press (with Breeno disabled) and a power-button long press to launch CTS / Gemini. While the watcher is on, a **resident (warm-up) helper** pre-binds `IVoiceInteractionManagerService` so a detected gesture is one pipe line away.
- **Hide from recents toggle (off by default)** — hides only this screen's task from recents, with no root or hooks.
- **Five selectable app icons (v0.2.1)** — Amber, Indigo, Aurora, Titanium, Violet via `<activity-alias>` with `DONT_KILL_APP`.
- **Six languages (v0.2.2)** — 한국어 · English · 中文 · 日本語 · Русский · ไทย; auto follows the device locale (`zh-CN`/`zh-TW` → Chinese) and falls back to English for any other language.
- **Interactive STATUS checklist (v0.2)** — `N/7 ready` badge, nine tappable rows with result callout and fix guidance.
- **Detailed in-app GUIDE + one-click ADB script (v0.2.9)** — the GUIDE card now has an overview, the Ember difference, 10 quick-link buttons, a 6-step beginner guide, FAQ and PC (ADB) PowerShell/CMD one-click commands with copy buttons. `tools/setup-windows.ps1` installs ADB (if missing) and the required APKs, checks the Google app, offers optional safe ADB settings and prints a PASS/FAIL/SKIP/UNKNOWN summary table.

- **Liquid Glass UI + 3 tabs (v1.0.0)** — translucent glass surfaces implemented with pure Android APIs (`LiquidGlassDrawable.java`: top→bottom sheen, 1dp specular gradient border, soft outer shadow, 200ms sliding selection indicator, zero allocations in `onDraw`, safe API 28–35 fallback). A floating capsule bottom navigation bar splits the screen into **Home (status · actions) / Settings / Guide**, and the page scrolls clear of the bar.
- **In-app updates (v1.0.0)** — checks GitHub's latest release once a day on launch and shows a Liquid Glass pop-up (`[Later]` / `[Update]`) when a newer version exists. It downloads the APK and SHA-256 (API `digest` or `.sha256` asset), verifies the hash before writing to the app-private `cache/updates/`, guides you to `Settings → Install unknown apps` when needed, and opens the install screen with `ACTION_VIEW`. A non-exported `UpdateProvider` serves only `cache/updates/PadCTS-*.apk` read-only.
- **Bridge rework + honest reconnect (v1.1.1)** — the Breeno log watcher never gives up now: a dropped `su logcat` bridge reconnects with a bounded 1s→60s backoff (60s forever), while the screen is off/locked it only rechecks every 60s and reconnects the moment the screen turns on or unlocks, a watchdog checks the reader thread and the resident helper, the notification/TRIGGERS/STATUS show "Reconnecting" with attempt and last reason, and a watch you turned on resumes after a reboot once root is back. Still `su -c logcat` — no READ_LOGS, no LogcatManager popup, 5 permissions, 0 hooks.
- **In-app update audit (v1.1.1)** — the app checks the signer of the downloaded APK against the installed app and explains a signing-key mismatch (App info → Uninstall) instead of failing in the system installer; [Later] is a 24h snooze (it no longer skips a version forever); a failed check retries after 15 min; stale pending APKs are cleared.
- **In-app icon + automatic theme (v1.1.1)** — the top-bar logo follows the chosen launcher icon (all 5 variants), and the theme card adds **Auto (system)** which follows `UI_MODE_NIGHT_MASK`; a system dark-mode switch re-colours the screen, dock and Liquid Glass right away (6 languages).
- **Watcher recovery + dock blur/auto-hide (v1.1)** — if Breeno log monitoring drops unexpectedly, PadCTS retries up to 5 times with a 1s→16s backoff and brings a pending retry forward when the screen turns on (a watcher you turned off yourself stays off). The bottom capsule dock blurs the strip behind it (API 31+) and hides on scroll down, returning on scroll up. v1.1 is signed with the same original key as v1.0.0/v0.3.x: v1.0.0 updates in place, while the re-signed v1.0 must be uninstalled first.
- **Stopped/frozen root logcat survived watch-stop (v1.2.4)** — `padcts.sh`'s `watch-stop`, `warm-stop` and `warm` (replacing an old helper) terminated a cmdline-validated watcher/warm pid with the default SIGTERM. A task stopped by SIGSTOP (state `T`) or parked by ColorOS Hans' cgroup freezer (`wchan` `do_freezer_trap`, `cgroup.events` `frozen 1`) never acts on TERM — it stays pending until SIGCONT — so the stalled root logcat survived `watch-stop` while `watch.pid` was already deleted (an unreachable orphan holding the app's pipe) and the reconnect started a new watcher beside it. Validated watcher/warm pids now go through `kill_hard` (SIGKILL, delivered even to stopped and frozen tasks; neither logcat nor the warm helper has anything to flush on exit). 8 new checks prove a SIGSTOPped (state T) watcher and warm helper really die — 4 of them failed on the pre-fix script.
- **Slider track painted at its 8 dp design thickness (v1.2.3)** — a platform SeekBar hands its progress drawable the whole content height, which `AbsSeekBar.onMeasure` keeps at least as tall as the 26 dp thumb, so the v1.2.1/v1.2.2 custom `SliderTrack` actually painted a 26 dp-tall two-tone pill (and a 26 dp fill stub at low percents) instead of the designed 8 dp rounded track. The new pure-Java `GlassSliderTrack` geometry paints the track 8 dp thick, vertically centred in the bounds, with a 4 dp radius and a one-thickness (8 dp) minimum fill stub.
- **Opaque pop-ups excluded from transparency sliders · clean neutral white/dark background · battery idle fixes (v1.2.2)** — every modal dialog (launch update pop-up, install-permission dialog, signer-mismatch dialog — all `STYLE_DIALOG`) is now fully excluded from both `dock_glass_pct` and `card_glass_pct`: it always renders as a high-contrast opaque solid (fill alpha 255 + fixed subtle gloss) in light and dark. The v1.2.1 coloured gradient and radial orbs are gone; the background is a clean neutral two-tone white (`#F7F8FA→#F5F6F8`) in light and deep neutral dark (`#101216→#0C0E12`) in dark. UI detail audit across light/dark × 6 languages × 360 dp–landscape: stronger unselected choice borders (≥3:1), readable selected-tab pill at 100 % clear dock, 26 dp slider thumb aligned with a 13 dp offset, a tidy BACKGROUND shortcut group, a full-width LANGUAGE Auto cell, and a 58 dp footer-to-dock gap. Battery: the dock backdrop now caches its snapshot and only re-blurs when the page actually redrew/animated/changed (dirty-only), and the 1 s reconnect countdown ticks only while the screen is resumed and the watcher is really reconnecting. Same original signing key, 5 permissions, 0 hooks.
- **Emergency fix: truly clear 100% glass, separate dock/card transparency sliders, light-mode contrast (v1.2.1)** — the 7-ring ambient shadow and contact shadow are now clipped OUTSIDE the glass path (v1.2 painted them under the glass, so a 100% surface looked like an opaque gray slab); at 100% the card/dock fill alpha, top sheen, bottom bounce and the dock backdrop blur all drop to zero, leaving only the crisp border/rim and soft outer shadow. Settings → LIQUID GLASS now has two independent 0–100% sliders — **Bottom bar (dock)** (capsule + selection pill + blur, default 50%) and **Card** (cards, default 20%, dialog capped at 50%) — each previewing and saving only its own surface. Choice cells (theme Dark/Light/Auto, language, icon) keep a visible fill + border when unselected in light mode, the sliders use a custom round accent thumb + 8 dp rounded track with a right-aligned % badge and 0%/100% captions that never clip, and a soft sky/lavender ambient gradient sits behind the glass. Old `glass_pct` migrates to the dock only; cards keep their readable default. Same original signing key, 5 permissions, 0 hooks.
- **Background settings shortcuts · launch update popup toggle · 0–100% Liquid Glass (v1.2)** — the HOME tab adds a BACKGROUND card that opens ColorOS's battery-optimisation exemption (`IGNORE_BATTERY_OPTIMIZATION_SETTINGS`, no extra permission), the ColorOS/OxygenOS auto-start & background activity screen (known OPlus candidates tried in order, every failure caught and falling back to App info with a toast) and App info; a `PowerManager` caption states the exemption honestly and the app still has exactly 5 permissions. Settings → UPDATE adds an **Update popup on app launch** switch (default ON): ON checks quietly on launch and pops the dialog right away when a newer version exists (2-minute duplicate cooldown, 15-minute failed retry, 24-hour same-version [Later] snooze, offline/403 silent); OFF leaves only the manual [Check for updates] button. Settings gains a **LIQUID GLASS** card with a 0–100% transparency slider (live % value, live repaint while dragging, auto-saved, legacy preset migration); the glass itself is rebuilt with ambient + contact shadows, a 3-stop tint, multi-stop top sheen, subtle bottom bounce, a 1 dp gradient specular border and an inner hairline rim, plus roomier card/button/dock/footer spacing. Same original signing key, 5 permissions, 0 hooks.
- **Narrow-window (360–480 dp) 6-language layout (v1.1.8)** — in a multi-window / split-screen window the 5-up icon cells (~54 dp at 360 dp vs Thai "ไทเทเนียม" 96 dp), the 3-up language grid (a selected "English"/"Русский" was ellipsized at 53 dp), the STATUS state pill (Thai "กำลังเชื่อมต่อใหม่" ~192 dp left the label ~58 dp), the Liquid Glass dialog buttons (half width 92 dp vs Russian "Открыть настройки" 154 dp) and the Thai Auto cell were clipped or squeezed. `NarrowLayout` gives 3 icon columns below 620 dp (3+2 with a spacer, labels up to 2 lines), 2 language columns below 410 dp, the STATUS pill under the label below 600 dp (up to 2 lines), full-width stacked dialog buttons below 600 dp (the signature-mismatch dialog always stacks) and an ellipsize guard on the tab labels (they already fit). Same original signing key, 5 permissions, 0 hooks.
- **Hand-over until the main-thread delivery · separate check/download queues (v1.1.7)** — `SingleFlight` keeps the download/check slot adoptable until the result is delivered on the main thread, so a screen recreated after the background work finished can still adopt the callback instead of the result going to the destroyed screen. Release checks (`CHECK_NET`) and downloads (`NET`) now use separate single-thread queues, so a check no longer waits behind a download.
- **Stale pending-APK cleanup, check recreation hand-over, direct install intent (v1.1.6)** — when the cached APK file is gone (OS cleared `cache/updates`, the file was deleted) or the stored name is unsafe, `UpdateCenter.pendingApk()` now forgets the `pending_apk`/`pending_sha` preferences instead of only returning empty (`AppUpdater.pendingState()` decides NONE/USE/CLEAR). A manual update check or check-then-install running while the screen is recreated keeps its busy row and guard and hands the result (dialog or error) to the recreated screen (`UpdateCenter.adoptCheck`, `MainActivity.handleAdoptedCheckResult`); the silent daily check (`checkQuiet`) is never adopted. `AppUpdater.storeVerifiedApk()` removes the `.part` file on a RuntimeException/Error too (not only IOException), and `UpdateCenter.downloadAndVerify()` wraps the whole background task in one try/catch (Throwable) with a single deliver(), so `downloadInFlight` can no longer stay stuck. `launchInstall()` no longer gates on `Intent.resolveActivity()` (filtered by Android 11+ package visibility, which could refuse a working install): it starts ACTION_VIEW directly and handles a real `ActivityNotFoundException`. A full-line WatcherService race/leak/NPE audit found nothing to change.
- **Update recreation hand-over, honest notification-off watcher, projection sanitizing (v1.1.5)** — a screen recreated while an update download runs (system recreation, "don't keep activities" in the background) now adopts the in-flight completion (`UpdateCenter.adoptDownload`), so the verified pending APK and install screen appear right away instead of waiting for a manual refresh; theme buttons refuse to recreate during an update check/download. With notifications off (POST_NOTIFICATIONS denied on Android 13+, or the app's notification switch off) the running watcher stays "running" but TRIGGERS and STATUS say the status notification and its [Stop] button are hidden and point to the in-app button. `UpdateProvider.query()` drops null/blank column names and returns unknown columns such as `_data` as null instead of building a null-named MatrixCursor.
- **Duplicate power-press tail, honest frozen-watcher status, atomic update store (v1.1.4)** — `LogLineMatcher.Gate` now refreshes the 1 s power-press tail on every fresh `POWER` line, including a duplicate `onLongPress` that debounce rejects (same rule as `OPD2515_CST`), so its Breeno tail can no longer fire HOME/Circle to Search >1 s after the first press. `padcts.sh status` / `watch-status` report a stopped (`T`), zombie (`Z`) or cgroup-frozen (`do_freezer_trap`, `cgroup.events frozen 1`) watcher as `watcher=stopped` (matching `watchAliveScript`); `watch-stop` still cleans up a frozen watcher. The verified update APK is written to `.part`, fsynced and renamed over the destination before older `PadCTS-*.apk` / `*.part` files are deleted, so a failed write keeps the previously verified pending APK. GUIDE FAQ 9 adds the ColorOS App Quick Freeze (`com.oplus.athena`) tip in six languages.
- **Install button, live reconnect countdown, watchAlive hardening (v1.1.3)** — the UPDATE card keeps a prominent [Install update (v…)] button whenever a newer release is already known, even after dismissing the pop-up with Later: tapping it re-checks the release and goes straight to download, SHA-256 verification and the install screen (no [Check for updates] → dialog → [Update] detour; PadFont v1.1.1+ parity). The reconnecting callout now ticks its remaining seconds down every second (it used to stay at "about 60s" for the whole backoff), and the screen-off reschedule broadcasts its new deadline. The root watcher probe reads the state letter after the last `)` of `/proc/<pid>/stat` (the old `cut -f3` mis-read a process name with spaces or parentheses) and also treats a cgroup-frozen watcher (`wchan do_freezer_trap` or `cgroup.events frozen 1`) as stalled. The signer check accepts a signing-key rotation lineage (the installed key is covered by the APK's history).
- **Update fallback + silent-stall watchdog (v1.1.2)** — when the GitHub API answers 403 (rate limit), the updater falls back to the `github.com/.../releases/latest` 302 tag and builds the asset URLs; when both the API `digest` and `.sha256` asset exist they must agree before installing; the signer check uses the rotation-aware `getSigningCertificateHistory()`; the install screen adds `ClipData`, persists the Install-unknown-apps round trip, and the stale "new version" flag clears right after updating. For the watcher: the historical line `-T 1` replays is no longer counted as session proof (only a fresh <5s line), and after 45s of silence while the screen is on a root liveness probe (`watch.pid` alive, cmdline still logcat, `/proc` state not T/Z) detects a frozen or zombie watcher and reconnects (`watch_reason_stalled`); a failing warm helper retries after 60s.
Version: **v1.2.4** (v1.2.4: stopped/frozen watcher really killed by SIGKILL · v1.2.3: slider track painted at its 8 dp design thickness · v1.2.2: opaque pop-ups excluded from sliders · neutral white/dark background · UI detail audit · idle battery fixes · v1.2.1 (v1.2.1: truly clear 100% glass · separate dock/card transparency · light-mode contrast · ambient background · same original key as v1.1.5 · v1.1.4 · v1.1.3 · v1.1.2 · v1.1.1 · v1.1 · v1.0.0 · v0.3.x · verified on a real OPD2515 · ColorOS 17 device · Liquid Glass UI + 3 tabs · in-app updates (pop-up · 403 fallback · SHA-256 cross-check · signer check · install · atomic store) · auto theme · in-app icon · stall-watchdog (incl. cgroup freeze) · live reconnect countdown · duplicate power-tail fix · honest frozen-watcher status)

---

## How is this different from Ember or OPD2515_CST?

| | **PadCTS (this app)** | Ember (+ Zygisk Next · Vector) | OPD2515_CST (non-root) |
|---|---|---|---|
| Temporary root needed | ✅ Shark-en + KernelSU v3.3.1 | ✅ Shark-en + KernelSU v3.3.1 | ❌ Not needed |
| system_server / launcher hooks | **❌ None (0 hooks)** | ✅ Zygisk Next · Vector · Ember launcher hooks | ❌ None (wireless debugging + accessibility) |
| Bottom-bar long press | Breeno log detection (Breeno must be disabled) | Intercepted directly by launcher hooks | Accessibility service |
| Power-button long press | Power log detection | Launcher hooks | Accessibility service |
| Crash risk | Low (`su` only, 0 hooks) | Caused `system_server DeadObjectException` soft-reboot crashes on this tablet | Low |
| CTS / Gemini call | `su` → direct `showSessionFromSession` + resident warm-up helper | Hooks + Vector | Wireless debugging + accessibility |
| Permissions | 5 (watch 3 + update `INTERNET` · `REQUEST_INSTALL_PACKAGES`) · 0 hooks | Many + modules | Accessibility, notifications, … |

> Ember injects Zygisk Next · Vector · Ember launcher hooks into `system_server` and the launcher to intercept the bottom-bar long press, but on this tablet that caused `system_server DeadObjectException (oplus.fg)` soft-reboot crashes. **PadCTS drops that whole family of code and calls CTS and Gemini directly with `su` (KernelSU) plus safe Breeno/power-button log detection**, so there is far less to worry about from launcher-hook crashes.
>
> **Zygisk Next · Vector · Ember hooks are never needed.** Skip those steps of the original DCInside guide for PadCTS.

---

## Requirements (official links)

| Item | Required | Download / link | Notes |
|---|---|---|---|
| Google app | ✅ | [Play Store](https://play.google.com/store/apps/details?id=com.google.android.googlequicksearchbox) | Install and sign in. CTS and Gemini are launched through it. |
| Shizuku | ✅ | [GitHub latest](https://github.com/RikkaApps/Shizuku/releases/latest) · [Play Store](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api) | Needed by Shark-en to gain root. |
| KernelSU | ✅ | [v3.3.1 pinned](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) | ⚠️ **Do not update to v3.3.2+** (kernel LKM mismatch can break Soft Reboot) |
| Shark-en (temporary root) | ✅ | [v2.6.1 pinned](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) | Version verified in the DCInside guide: **v2.6.1 (pinned)** — 2.6.10 stalls at the tablet install step |
| PadCTS | ✅ | [Latest release](https://github.com/WaraGe/PadCTS/releases/latest) | This app |
| PadFont (companion app) | Optional | [Latest](https://github.com/WaraGe/PadFont/releases/latest) | For changing the system font |
| OPD2515_CST | Optional | [GitHub](https://github.com/JngVedere/OPD2515_CST) | Non-root alternative |
| Reference guide | — | [Original DCInside guide](https://gall.dcinside.com/mgallery/board/view/?id=andtabcus&no=26504) | OPD2515 ColorOS 17.0.1.201 CN |
| Windows ADB | For PC setup | [Official Google platform-tools](https://dl.google.com/android/repository/platform-tools-latest-windows.zip) | The one-click script downloads it automatically. |

---

## Device-verified must-know tips (OPD2515 · ColorOS 17)

> On a real OPD2515 · ColorOS 17 device, both the **power-button long press (Gemini)** and the **bottom-bar long press (Circle to Search)** were confirmed working.

1. **Recovering Breeno (`com.heytap.speechassist`) when it shows "Absent (removed)"** — if Breeno was removed and bottom-bar detection does not work, run these two commands in order on a PC. The first restores the built-in app; the second only disables it (never uninstall it).

   ```sh
   adb shell cmd package install-existing com.heytap.speechassist
   adb shell pm disable-user --user 0 com.heytap.speechassist
   ```

2. **If the bottom bar does nothing, turn ON the gesture guide bar setting** — Tablet **Settings → System navigation → Gestures → "Touch and hold gesture guide bar to activate Breeno"**. If this is off, no log is written even when Breeno is disabled (`disabled-user`).

---

## One-minute setup: PC one-click ADB (Windows)

Connect the tablet to a PC **over USB**, turn on **USB debugging**, and run one of these one-liners.

**PowerShell 5.1+ (recommended)**

```powershell
irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1 | iex
```

**Windows Command Prompt (CMD)**

```cmd
powershell -NoProfile -Command "irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1 | iex"
```

What the script does:

1. If `adb` is missing, downloads Google's official `platform-tools-latest-windows.zip` and extracts it to `%LOCALAPPDATA%\PadTools\platform-tools`.
2. Waits for a device with `adb devices` and explains the [Allow USB debugging] popup when it sees `unauthorized`.
3. Checks the **Google app** (`com.google.android.googlequicksearchbox`); if missing, opens the Play Store on the tablet (`market://details?id=…`) automatically and waits for the install.
4. Uses the GitHub REST API to download and `adb install -r` **KernelSU v3.3.1** (pinned tag), **latest Shizuku**, **Shark-en v2.6.1** (pinned tag) and **latest PadCTS** (prereleases included via `/releases?per_page=10`). Right before installing it prints a one-line note to pass any ColorOS security warning or slide verification on the tablet screen. Add `-InstallPadFont` to also install PadFont.
5. **Optional ADB settings** (asked with Y/N): Google assistant role (`cmd role add-role-holder --user 0 android.app.role.ASSISTANT com.google.android.googlequicksearchbox`) + screen reading (`assist_structure_enabled`, `assist_screenshot_enabled`, `READ_SCREEN_CONTEXT`), **Breeno disable** (`pm disable-user --user 0 com.heytap.speechassist` — never uninstalled, only if you want it), PadCTS **notification permission** (`POST_NOTIFICATIONS`) and **battery whitelist** (`deviceidle whitelist`). It never changes ColorOS system-wide optimization (`safecenter_system_optimization`).
6. Prints a **PASS / FAIL / SKIP / UNKNOWN summary table**: `ADB · Device connection · Google app · KernelSU v3.3.1 · Shizuku · Shark-en v2.6.1 · PadCTS · Google assistant role · Breeno disabled · Notifications / battery`.
7. Removes the temporary folder and prints the **4 steps you must tap on the tablet** yourself.

**Output language**: auto-detects the PC display language (`(Get-UICulture).TwoLetterISOLanguageName`) and speaks **한국어 · English · 中文 · 日本語 · Русский · ไทย** (anything else falls back to English). To force a language:

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1))) -Lang en
```

**Options**: `-Lang ko|en|zh|ja|ru|th` · `-InstallPadFont` · `-SkipKernelSU` · `-SkipShizuku` · `-SkipShark` · `-Serial <id>` · `-ConfigureAssistant` (run the optional settings without the first question) · `-SkipConfigure` · `-Yes` · `-DryRun` (print the plan only)

> ⚠️ **For Android security, the USB debugging allow popup, starting Shizuku, Shark-en [One-click root] and allowing KernelSU superuser must be tapped on the tablet yourself.** The script only automates installing the apps and the safe ADB settings you confirm.
> If you hit a signature conflict (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`), uninstall the existing app (`adb uninstall <package>`) and run again. Its data will be removed.

### Simple Unix (macOS/Linux) script

`tools/setup-unix.sh` (needs curl, unzip and python3) runs the same flow from a terminal: `bash tools/setup-unix.sh --lang en` (or `curl -fsSL https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-unix.sh | bash -s -- --lang en`).

---

## Manual install — step by step on the tablet

> A first-time user can follow this in order. The same content is in the **GUIDE · Beginner's full guide** card in the app, and the quick-link buttons open the official pages in your browser.

### Step 1 · Prepare
Settings → About tablet → tap Build number 7 times to enable Developer options, then turn on USB debugging (or Wireless debugging). Install the Google app and sign in.

### Step 2 · Install the apps
Install Shizuku, KernelSU v3.3.1, Shark-en v2.6.1 and PadCTS. If a ColorOS security warning or slide verification appears, pass it on the tablet screen. **Do not install Zygisk Next · Vector · Ember.**

### Step 3 · Temporary root (Shark-en → KernelSU)
Start Shizuku, confirm Shark-en shows Shizuku connected (authorized), choose KernelSU as the Root manager and tap **[One-click root]**. When the log shows `DONE` and KernelSU manager is active, you are done. If it fails, **do not tap repeatedly in the same boot**: restart the tablet and try once more.

### Step 4 · Allow PadCTS as superuser
Allow PadCTS in the **[Superuser]** tab of the KernelSU manager. When the PadCTS STATUS card shows `Temporary root (su)` as **Allowed**, it is ready.

### Step 5 · PadCTS setup and test
In SETUP tap **[Set Google as default assistant]** and **[Turn on screen reading]**, and allow notifications. To use the bottom-bar and power-button long press, tap **[Disable Breeno]** and turn on the **Breeno log watcher** in TRIGGERS (optional). Check with **[Test Circle to Search]**, **[Test Gemini]** and the Quick Settings tiles ('Circle to Search (CTS)', 'Gemini').

### Step 6 · After a full reboot
Temporary root is lost on a full reboot. Apps and settings stay, so root again with Shark-en and allow PadCTS in KernelSU to use it right away. Use **Soft Reboot** instead of a normal reboot when applying settings.

---

## FAQ · Cautions

- **Do not update KernelSU to v3.3.2 or newer.** Keep v3.3.1.
- **Breeno being off is normal.** Disable it; do not uninstall it. If it is "Absent (removed)", restore it with the commands above and then disable it.
- **If the bottom bar does nothing**, check that **Settings → System navigation → Gestures → "Touch and hold gesture guide bar to activate Breeno"** is ON. If off, no log appears even with `disabled-user`.
- **A full reboot turns off root and the log watcher.** Root again with Shark-en and turn the Breeno log watcher back on.
- **Hide from recents** — toggle it in the RECENTS card on the Settings tab.
- **If an update install is blocked**, tap `[Open settings]` in the UPDATE card and allow "Install unknown apps" for PadCTS. A SHA-256 mismatch stops the install and keeps no file.
- **Prefer not to root?** See [OPD2515_CST](https://github.com/JngVedere/OPD2515_CST).
- **Another watcher app (OpdCTS etc.)** at the same time can trigger the action twice. Keep only one watcher on.
- **The watcher and tiles work only while the screen is on and unlocked.**
- **If the watcher stops in the background**, check battery optimization / auto-launch for PadCTS. If the watcher keeps dropping out, also turn off **App Quick Freeze** for PadCTS under Settings → Battery. On devices where ColorOS freezes apps through `com.oplus.athena`, `adb shell pm disable-user --user 0 com.oplus.athena` disables it (RAM expansion and the recents close-all button stop working; undo with `adb shell pm enable com.oplus.athena`).

---

## Permissions · Security

- Requests exactly **5 permissions**: three for the optional Breeno log watcher (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`) and two for in-app updates (`INTERNET`, `REQUEST_INSTALL_PACKAGES`).
- **`INTERNET` is used only to check for and download app updates.** GUIDE links still open the external browser with `Intent.ACTION_VIEW`; the app downloads only the GitHub latest-release JSON and the APK / SHA-256 files. No `READ_LOGS`, `WRITE_SECURE_SETTINGS`, external storage or accessibility permission.
- **An update file is written only after its SHA-256 is verified**, into app-private `cache/updates/`; the non-exported `UpdateProvider` serves only `cache/updates/PadCTS-*.apk` read-only. Without the install permission it guides to Settings → Install unknown apps, then opens `ACTION_VIEW` once allowed.
- **`su` only · 0 hooks.** No Xposed, Vector, Zygisk or launcher hooks. Root is used only for `su -c` commands.
- Raw log text is never stored or sent anywhere; only structured event kinds are handled.

---

## Use with PadFont

This app pairs with [PadFont](https://github.com/WaraGe/PadFont/releases/latest): fonts with PadFont, Circle to Search and Gemini with PadCTS, both on the same `su` (KernelSU v3.3.1). Add `-InstallPadFont` to the one-click script to install PadFont too.

---

## Honest limits

> **Without Vector hooks the OS blocks intercepting the bottom gesture bar and the hardware power button, so PadCTS safely replaces them with Quick Settings tiles, one-tap launch and the Breeno log watcher.**

- Real hook interception requires Vector/Zygisk inside `system_server` / `com.android.launcher`. PadCTS does not use that approach.
- Instead it offers three safe routes: (1) Quick Settings tiles, (2) in-app one-tap tests, (3) `su` log watching.
- ✅ **Verified on a real OPD2515 · ColorOS 17 device** — the power-button long press (Gemini) and the bottom-bar long press (Circle to Search) both worked. The direct call (`showSessionFromSession`) and log patterns are based on what [`JngVedere/OPD2515_CST`](https://github.com/JngVedere/OPD2515_CST) observed on OPD2515.
- The two device-verified tips are collected above and in the in-app GUIDE.

---

## Screen layout

A floating **Liquid Glass capsule navigation bar** switches three tabs (selection indicator slides over 200ms). Every tab page reserves the bar height as bottom padding.

| Tab | Card | Contents |
|---|---|---|
| Home | Header | `PadCTS` · dark/light theme toggle · refresh status |
| Home | STATUS · Current status | `N/7 ready` badge · tap to re-check + callout + fix · 9 items (temporary root, notification permission, Google app, default assistant, screen reading, Breeno, HeyTap App Market, Breeno log watcher, fast call) |
| Home | TRIGGERS · One-tap launch | Test Circle to Search · Test Gemini (**ms/route callout**) · Quick Settings tile help · **Breeno log watcher on/off** |
| Home | SETUP · One-tap setup & restore stock | Set Google as default assistant · screen reading on/off · enable Google app · **disable/re-enable Breeno** · restore stock |
| Settings | THEME | Dark / Light selection (applies immediately) |
| Settings | LANGUAGE · Language | Auto (device language) · 한국어 · English · 中文 · 日本語 · Русский · ไทย |
| Settings | ICON · App icon | Five previews (Amber·Indigo·Aurora·Titanium·Violet) |
| Settings | RECENTS · Hide from recents | Hide from recents toggle (off by default) |
| Settings | UPDATE · App updates | `[Check for updates]` · daily auto check · last-checked time · new-version pop-up (`[Later]`/`[Update]`) · SHA-256 verify · open install screen |
| Guide | GUIDE | Beginner's full guide · **two device-verified tips** · 10 quick-link buttons · 6-step guide · 8 FAQ items · PC (ADB) PowerShell/CMD commands + copy · honest limits |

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

- **Fast path (v0.1.12)**: while the watcher is on, the resident helper has already cached the `IVoiceInteractionManagerService` binder. One line (`gemini`/`cts`) on the pipe calls `showSessionFromSession` immediately. If the helper is missing or unresponsive it is restarted once and retried, then falls back to the one-shot `padcts.sh trigger` → `am start` chain.
- **Direct-call facts** (`flags=7`, `omni.entry_point=1`, handoff/voice-search/global-search intents) are grounded in OPD2515 observations by `JngVedere/OPD2515_CST`. Lens / Search Live deep links close themselves on this ROM and are left out.
- **Backup · restore stock**: before the first change the original values are saved to `backup.env` (0600, atomic `.tmp` → `mv -f`). `[Restore stock]` re-reads the status and removes `backup.env` only when every value matches; a partial restore keeps the backup so you can retry.

---

## Build & test

Android SDK (`platforms;android-35`, `build-tools;35.0.0`) and JDK 17 are all you need. No Gradle dependencies.

```bash
# 1) tests: JVM (AppUpdater, Liquid Glass, 6 languages) + padcts.sh + CI helper + script checks + setup-unix flow
sh tests/run-tests.sh

# 2) APK build → padcts-unsigned.apk (builds the helper dex and embeds it as assets/padcts/trigger-helper.dex)
export ANDROID_HOME=/path/to/android-sdk
bash build.sh

# 3) sign (keystore is kept outside the repository)
apksigner sign --ks /path/to/padcts-release.jks --ks-key-alias padcts \
  --out PadCTS-1.0.0.apk padcts-unsigned.apk
apksigner verify --verbose --print-certs PadCTS-1.0.0.apk
zipalign -c 4 PadCTS-1.0.0.apk
```

The emulator UI smoke test (`ci/emulator-smoke.sh`) runs on API 34, moves through the Home, Settings and Guide tabs and checks card text as **Korean|English** pairs.

---

## Changes (v1.1.1)

- **Bridge rework compared with JngVedere/OPD2515_CST** — the 5-attempt give-up cap is gone; WatchPolicy reconnects forever with a 1s→2s→4s→8s→16s→30s→60s backoff (reset after a healthy session), defers `su` while the screen is off or locked (slow 60s recheck + instant ACTION_SCREEN_ON / ACTION_USER_PRESENT wake), runs a watchdog for the reader thread and the resident warm helper, reports off/starting/running/reconnecting honestly in the notification, TRIGGERS and STATUS rows, and resumes a saved watch after a reboot once temporary root works again.
- **In-app update fixes** — signer-certificate comparison before the install screen (clear "different signing key" guidance + App info → Uninstall, no cryptic INSTALL_FAILED_UPDATE_INCOMPATIBLE), [Later] = 24h snooze, failed check retry after 15 min, stale pending APK cleanup, GitHub API version header.
- **In-app icon and Auto (system) theme** — the top-bar logo follows the chosen icon; theme choices are Dark / Light / Auto (system) in six languages, and a system dark-mode change re-renders frame, system bars, dock and glass without recreating the activity.
- Assets: `PadCTS-1.1.1.apk` + `PadCTS-1.1.1.apk.sha256` · versionName `1.1.1` · versionCode `32`.

## Changes (v1.1)

- **Signing key restored** — v1.1 is rebuilt and signed with the original PadCTS release key (certificate SHA-256 `baebebd3…66fdff`, CN=PadCTS Release) used for v1.0.0 and v0.3.x. v1.0.0 users can update in place (in-app update or `adb install -r`). Anyone on the re-signed v1.0 (2026-12-25 01:05 KST) must uninstall the app first; app data is erased.
- **Includes the v1.0 improvements** — Breeno monitoring retries up to 5 times (1s→16s backoff) and advances a pending retry when the screen turns on; the watcher recovers via `START_STICKY` and boot-count (`watch_boot`) checks and restarts when the app reopens; dock backdrop blur (API 31+ `RenderEffect`) and scroll auto-hide; cleaner dark/light palette.
- Assets: `PadCTS-1.1.apk` + `PadCTS-1.1.apk.sha256` · versionName `1.1` · versionCode `31`.

## Changes (v1.0.0)

- **🎉 PadCTS v1.0.0 stable** — on a real OPD2515 · ColorOS 17 device the power-button long press (Gemini) and bottom-bar long press (Circle to Search) both worked.
- **Liquid Glass UI + 3 tabs** — floating capsule bottom navigation (**Home · Settings · Guide**), 200ms sliding selection indicator, sheen · 1dp specular gradient border · soft outer shadow (`LiquidGlassDrawable.java`, zero allocations in `onDraw`, safe API 28–35 fallback). Cards and the update pop-up share the glass surface; all existing behavior is preserved.
- **In-app updates** — quiet daily check of GitHub's latest release → new-version Liquid Glass pop-up (`[Later]`/`[Update]`) → APK + SHA-256 (API `digest` or `.sha256`) verification → non-exported `UpdateProvider` → install screen (`ACTION_VIEW`).
- **Honest 5 permissions** — watch 3 (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`) + update 2 (`INTERNET`, `REQUEST_INSTALL_PACKAGES`) · no `READ_LOGS` · no `WRITE_SECURE_SETTINGS` · no external storage · 0 hooks.
- **Two device-verified tips** — Breeno recovery (`adb shell cmd package install-existing com.heytap.speechassist` → `adb shell pm disable-user --user 0 com.heytap.speechassist`) and **Settings → System navigation → Gestures → "Touch and hold gesture guide bar to activate Breeno" ON**.
- **Docs tidy-up** — the long history (`v0.1.0` ~ `v0.3.3`) moved to [`CHANGELOG.md`](../CHANGELOG.md).
- Assets: `PadCTS-1.0.0.apk` + `PadCTS-1.0.0.apk.sha256` · versionName `1.0.0` · versionCode `29`.

## License

GPL-3.0-only. See [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md) for third-party notices.
UI design system inspired by [`wolfdate25/ember`](https://github.com/wolfdate25/ember); trigger/log facts from [`JngVedere/OPD2515_CST`](https://github.com/JngVedere/OPD2515_CST) (its `scripts/adb_setup.ps1` inspired the optional-ADB/summary-table pattern).
