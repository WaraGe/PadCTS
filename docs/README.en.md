# PadCTS

[한국어](../README.md) | **English** | [中文](README.zh.md) | [日本語](README.ja.md) | [Русский](README.ru.md) | [ไทย](README.th.md)

<img src="icon.png" width="108" align="right" alt="PadCTS icon" style="border-radius:24px;">

A lightweight Android app that launches **Circle to Search and Gemini on the OPPO Pad Mini (OPD2515 · ColorOS 17) using only temporary root (`su`)**.

- **No Xposed, Vector, Zygisk or launcher hooks** — hooks inside `system_server` (Vector/Zygisk) caused `oplus.fg` `DeadObjectException` soft-reboot crashes on this tablet. PadCTS excludes that whole family of code.
- **Minimal permissions** — no `INTERNET`, `READ_LOGS`, `WRITE_SECURE_SETTINGS` or accessibility permission. Only the three permissions for the optional Breeno log watcher: `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`. Root is used only to run `su -c` commands.
- **Two Quick Settings tiles** — `Circle to Search (CTS)` and `Gemini`. Tapping collapses the shade first, then launches.
- **One-tap setup & restore stock** — set Google as the default assistant, turn screen reading (Assistant can see the screen) on/off, disable/re-enable Breeno, read-only check of HeyTap App Market. Values are backed up to `/data/adb/padcts/backup.env` before the first change.
- **Optional Breeno log watcher (off by default)** — reads `logcat -b system` through `su` and detects a bottom-bar long press (with Breeno disabled) and a power-button long press to launch CTS / Gemini. While the watcher is on, a **resident (warm-up) helper** pre-binds `IVoiceInteractionManagerService` so a detected gesture is one pipe line away.
- **Hide from recents toggle (off by default)** — hides only this screen's task from recents, with no root or hooks.
- **Five selectable app icons (v0.2.1)** — Amber, Indigo, Aurora, Titanium, Violet via `<activity-alias>` with `DONT_KILL_APP`.
- **Six languages (v0.2.2)** — 한국어 · English · 中文 · 日本語 · Русский · ไทย; auto follows the device locale (`zh-CN`/`zh-TW` → Chinese) and falls back to English for any other language.
- **Interactive STATUS checklist (v0.2)** — `N/7 ready` badge, nine tappable rows with result callout and fix guidance.
- **Detailed in-app GUIDE + one-click ADB script (v0.2.9)** — the GUIDE card now has an overview, the Ember difference, 10 quick-link buttons, a 6-step beginner guide, FAQ and PC (ADB) PowerShell/CMD one-click commands with copy buttons. `tools/setup-windows.ps1` installs ADB (if missing) and the required APKs, checks the Google app, offers optional safe ADB settings and prints a PASS/FAIL/SKIP/UNKNOWN summary table.

Version: **v0.3.3** (pre-release before on-device verification · Shark-en pinned to the DCInside-guide version v2.6.1 · ColorOS security-warning/slide-verification note)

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
| Permissions | 3 (notifications / foreground service) · no `INTERNET` | Many + modules | Accessibility, notifications, … |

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

- **Do not update KernelSU to v3.3.2 or newer.** A kernel LKM mismatch can break Soft Reboot, so keep v3.3.1.
- **Breeno being off is normal.** Bottom-bar long-press detection needs Breeno disabled so its log line appears. Disable it; do not uninstall it.
- **A full reboot turns off both root and the log watcher.** Root again with Shark-en, open PadCTS and turn the Breeno log watcher back on.
- **Hide from recents** — turn on the toggle in the RECENTS card. It applies only to this screen's task and tiles keep working.
- **Prefer not to root?** See the non-root alternative [OPD2515_CST](https://github.com/JngVedere/OPD2515_CST).
- **Another watcher app (such as OpdCTS)** running at the same time can trigger the same action twice. Keep only one watcher on.
- **The watcher and tiles work only while the screen is on and unlocked.**
- **If the watcher stops in the background**, check battery optimization / auto-launch for PadCTS on the tablet. The one-click script never changes ColorOS system-wide optimization settings.

---

## Permissions · Security

- Requests only **3 permissions**: `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`.
- **No `INTERNET` permission.** GUIDE links and download buttons only open the external browser with `Intent.ACTION_VIEW`; the app never downloads anything itself. No `READ_LOGS`, `WRITE_SECURE_SETTINGS` or accessibility permission either.
- **`su` only · 0 hooks.** No Xposed, Vector, Zygisk or launcher hooks. Root is used only to run `su -c` commands.
- Raw log text is never stored or sent anywhere; only structured event kinds are handled.

---

## Use with PadFont

This app pairs with [PadFont](https://github.com/WaraGe/PadFont/releases/latest): fonts with PadFont, Circle to Search and Gemini with PadCTS, both on the same `su` (KernelSU v3.3.1). Add `-InstallPadFont` to the one-click script to install PadFont too.

---

## Honest limits

> **Without Vector hooks the OS blocks intercepting the bottom gesture bar and the hardware power button, so PadCTS safely replaces them with Quick Settings tiles, one-tap launch and the Breeno log watcher.**

- Real "gesture bar long press" / "power button hardware intercept" hooks require Vector/Zygisk inside `system_server` / `com.android.launcher`. PadCTS does not use that approach.
- Instead it offers three safe routes: (1) Quick Settings tiles, (2) in-app one-tap test buttons, (3) `su` log watching (system log patterns left while Breeno is disabled).
- 🔴 **This build has not been verified on a real OPD2515 · ColorOS 17 device.** The direct call (`showSessionFromSession`) and log patterns are based on what [`JngVedere/OPD2515_CST`](https://github.com/JngVedere/OPD2515_CST) observed on OPD2515; actual behavior in this app needs on-device checking.

---

## Screen layout

| Card | Contents |
|---|---|
| Header | `PadCTS` · dark/light theme toggle · refresh status |
| STATUS · Current status | `N/7 ready` badge · tap to re-check an item + callout + fix · temporary root (su) · notification permission · Google app · default assistant · screen reading · Breeno · HeyTap App Market · Breeno log watcher · fast call |
| SETUP · One-tap setup & restore stock | Set Google as default assistant · screen reading on/off · enable Google app (when needed) · disable/re-enable Breeno · restore stock |
| TRIGGERS · One-tap launch | Test Circle to Search · Test Gemini (per-step log + **ms/route callout**) · Quick Settings tile help · Breeno log watcher on/off |
| RECENTS · Hide from recents | Hide from recents toggle (off by default) · guidance |
| ICON · App icon | Five previews (Amber·Indigo·Aurora·Titanium·Violet) · selected border/check badge · launcher delay note |
| LANGUAGE · Language | Auto (device language) · 한국어 · English · 中文 · 日本語 · Русский · ไทย — tap to save and apply immediately |
| GUIDE · Beginner's full guide | At a glance · key difference from Ember · 10 quick-link buttons (open in browser) · 6-step guide · 8 FAQ items · PC (ADB) PowerShell/CMD one-click commands + copy buttons · honest limits · pre-verification notice · collapsible "Good to know" |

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
# 1) tests: JVM checks + padcts.sh 80 checks + CI helper 38 checks
sh tests/run-tests.sh

# 2) APK build → padcts-unsigned.apk (builds the helper dex and embeds it as assets/padcts/trigger-helper.dex)
export ANDROID_HOME=/path/to/android-sdk
bash build.sh

# 3) sign (keystore is kept outside the repository)
apksigner sign --ks /path/to/padcts-release.jks --ks-key-alias padcts \
  --out PadCTS-0.2.10.apk padcts-unsigned.apk
apksigner verify --verbose --print-certs PadCTS-0.2.10.apk
zipalign -c 4 PadCTS-0.2.10.apk
```

The emulator UI smoke test (`ci/emulator-smoke.sh`) runs on API 34 and checks card text as **Korean|English** pairs, including the new guide sections.

---

## Changes (v0.3)

- **One-liner `irm ... | iex` BOM fix (`tools/setup-windows.ps1` is now UTF-8 without BOM)**: `Invoke-RestMethod` keeps a leading UTF-8 BOM as `U+FEFF` at the start of the string, so `Invoke-Expression` fails to parse the script. `raw.githubusercontent.com` serves `text/plain; charset=utf-8`, so the six languages decode correctly without the BOM.
- **CMD copy toast is CMD-specific (6 languages)**: the CMD copy button no longer says "PowerShell command copied…"; it uses the new key `guide_ps_copied_cmd_toast`.
- **`setup-unix.sh` fixes**: a missing `--lang`/`--serial` value now exits with an error instead of looping forever; prompts read from `/dev/tty` when the script itself is piped to bash (`curl | bash -s -- …`) so `read` no longer swallows script lines; `--serial`/`-Serial` no longer fall back to another single device; offline devices get a hint (`device_offline`).

## Changes (v0.2.10)

- **Windows setup script no longer aborts on PowerShell 5.1 (`tools/setup-windows.ps1`)**: under `$ErrorActionPreference = 'Stop'`, redirecting stderr with `adb ... 2>&1` turns each stderr line into an ErrorRecord and terminates the script on Windows PowerShell 5.1 (`adb` writes daemon-start and install-failure messages to stderr). `Invoke-Adb` now relaxes `$ErrorActionPreference` to `'Continue'` only around the adb call (function scope) and flattens each `ErrorRecord` back to its plain text. PowerShell 7.2+ was never affected.
- **Stable Shark-en instead of an experimental prerelease (`setup-windows.ps1`·`setup-unix.sh`)**: the `/releases?per_page=10` list skips `draft` and **prefers stable releases (`prerelease = false`), newest `published_at` first**; repositories that publish only prereleases (PadCTS · PadFont) fall back to the newest prerelease. Before this, the first list entry — an experimental `Shark-en_2.6.10-op15-…-preview` build — was installed.
- **Unix script cleanup (`tools/setup-unix.sh`)**: messages say `adb` (not `adb.exe`) on macOS/Linux, and `curl`/`python3` are checked before starting.
- Tests: JVM 916 → **919 checks** (stable-first release pick and draft skip, local `Continue` + `ErrorRecord` in `Invoke-Adb`, Unix stable preference), `setup-scripts-test.sh` 25 → **26 checks** (fixture release JSON: Shark-en stable pick, PadCTS prerelease fallback, pinned tag, draft, unsigned).
- Known unverified: an actual run on OPD2515 · Windows is still pending (v1.0.0 remains on hold).

## Changes (v0.2.9)

- Detailed beginner guide + one-click ADB build: `dev.warage.padcts` v0.2.9 (versionCode 23), minSdk 28, targetSdk 35, same 3 permissions · `su` only · 0 hooks · no `INTERNET`.
- **GUIDE card rebuilt** (`MainActivity.buildGuideCard`, localized in all 6 languages): at a glance · key difference from Ember · "Zygisk Next · Vector · Ember hooks are not needed" callout · **10 quick-link buttons** (Google app, Shizuku GitHub/Play, KernelSU v3.3.1, Shark-en, PadFont, OPD2515_CST, DCInside guide, GitHub README, latest PadCTS release) · **6-step beginner guide** · **8 FAQ/cautions** · **PC (ADB) PowerShell one-liner + Windows CMD one-liner + 2 copy buttons** · auto-language note with a `-Lang` example · honest limits.
- **Links open in the external browser** (`GuideLinks.java`, pure Java): `Intent.ACTION_VIEW`, and on `ActivityNotFoundException` etc. the URL is copied to the clipboard with a toast. **No `INTERNET` permission added.**
- **`tools/setup-windows.ps1`** (UTF-8 with BOM, PowerShell 5.1+): official platform-tools download when `adb` is missing · authorized device wait · **Google app check + Play Store auto-open** (`market://details?id=…`) · GitHub REST API installs KernelSU v3.3.1 (pinned), latest Shizuku, latest Shark-en and latest PadCTS (prereleases included) · `INSTALL_FAILED_UPDATE_INCOMPATIBLE` guidance · **optional Y/N-confirmed ADB settings** (assistant role, screen reading, Breeno disable via `pm disable-user`, PadCTS `POST_NOTIFICATIONS` + battery whitelist; never uninstalls Breeno, never changes system-wide optimization) · **PASS/FAIL/SKIP/UNKNOWN summary table** for 10 items · **6-language output** (`-Lang` or PC locale auto-detect, fallback English) · `-InstallPadFont`, `-SkipKernelSU`, `-SkipShizuku`, `-SkipShark`, `-Serial`, `-ConfigureAssistant`, `-SkipConfigure`, `-Yes`, `-DryRun`.
- **`tools/setup-unix.sh`**: the same flow for macOS/Linux terminals with 6-language output.
- **READMEs rewritten in 6 languages** with the Ember/OPD2515_CST comparison, requirements table, PowerShell/CMD one-liners, manual steps, FAQ, PadFont and permission/security notes.
- Tests: JVM 832 → **916 checks** (guide keys in 6 languages, `GuideLinks` URLs/commands, `MainActivity` wiring, `setup-windows.ps1` BOM/options/URLs/6 languages/bracket balance, `setup-unix.sh`, all six READMEs, manifest 0.2.9/23), `padcts.sh` 80, CI helper 38, setup script checks 25.

### Known unverified items

- On a real OPD2515 · Windows PC: GUIDE quick-link buttons and browser opening, clipboard copy, and an actual `setup-windows.ps1` run (ADB install, APK installs, optional settings, summary table) are still pending verification.
- The emulator UI smoke cannot run locally here (no `/dev/kvm`); only shell/static checks were run.

---

## License

GPL-3.0-only. See [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md) for third-party notices.
UI design system inspired by [`wolfdate25/ember`](https://github.com/wolfdate25/ember); trigger/log facts from [`JngVedere/OPD2515_CST`](https://github.com/JngVedere/OPD2515_CST) (its `scripts/adb_setup.ps1` inspired the optional-ADB/summary-table pattern).
