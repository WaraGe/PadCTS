<div align="center">

# PadCTS

[한국어](../README.md) | **English** | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [Русский](README.ru.md) | [ไทย](README.th.md)

<img src="icon.png" width="120" alt="PadCTS icon">

**Launch Circle to Search and Gemini on the OPPO Pad Mini (OPD2515 · ColorOS 17) with temporary root (`su`) only**

[**⬇ Download the latest release (PadCTS-2.0.1.apk)**](https://github.com/WaraGe/PadCTS/releases/latest) · [Changelog (Releases)](https://github.com/WaraGe/PadCTS/releases)

Current version **2.0.1** (versionCode 78) · package `dev.warage.padcts` · [Detailed install guide](../GUIDE-v1.0.md)

</div>

---

## Features

- **Two Quick Settings tiles** — `Circle to Search (CTS)` and `Gemini`. Tapping closes the panel and launches the chosen action.
- **Home one-tap buttons** — run and test Circle to Search and Gemini from the home page.
- **Long press (optional, default OFF)** — hold the bottom gesture bar for Circle to Search, hold the power button for Gemini. Only while enabled does the Breeno log watcher (a foreground service) run; raw logs are never stored or sent.
- **One-click setup and stock restore** — set Google as the default assistant, turn on screen reading, disable/restore Breeno. Values are backed up to `/data/adb/padcts/backup.env` and reverted by **Restore stock**.
- **Extras** — hide PadCTS from Recents (default OFF), five app icons, six languages (한국어·English·中文·日本語·Русский·ไทย), in-app updates (GitHub Releases, SHA-256 verified).
- **Minimal permissions · 0 hooks** — no Xposed, Vector, Zygisk or launcher hooks; root is used only for `su -c` commands.

## Requirements

| Item | Details |
|---|---|
| Device | OPPO Pad Mini **OPD2515** · ColorOS 17 CN01 (Chinese ROM) |
| Android | Android 9.0 or later (minSdk 28) |
| Preparation | Google app installed and signed in (required) · temporary root (Shizuku · Shark-en **v2.6.1** · KernelSU **v3.3.1**) |
| Permissions | 5 (see the fold below) |
| Global ROM | Basic features (two Quick Settings tiles, home one-tap, su call, in-app update) work without the Breeno log watcher · If a permission step fails, turn on 'Disable system optimization' (permission monitoring; global ColorOS 16+, may appear only in an English UI) in Developer options and run the script again |

## Install and use

1. Download `PadCTS-2.0.1.apk` from [Releases](https://github.com/WaraGe/PadCTS/releases/latest) and install it. Check integrity with `.sha256`.
2. Prepare temporary root: start Shizuku → in Shark-en choose **Root manager → KernelSU** and tap **[One-click root]** (wait for `DONE`) → allow PadCTS in KernelSU **Superuser** → tap **Check again** on the PadCTS home.
3. In the PadCTS **SETUP** card tap **Set Google as default assistant** and **Turn on screen reading**, then run Circle to Search and Gemini from the home page to check.
4. For long press: turn on **Settings → System navigation → Gestures → hold gesture guide bar to activate Breeno** → in PadCTS tap **Disable Breeno** → allow notifications and turn on the **Breeno log watcher**. Skip step 4 if you only use the Quick Settings tiles.

<details>
<summary><b>Requirements and first-time setup (step by step)</b></summary>

| Item | Purpose | Link |
|---|---|---|
| Google app (required) | Runs CTS and Gemini | [Play Store](https://play.google.com/store/apps/details?id=com.google.android.googlequicksearchbox) |
| [Shizuku](https://github.com/RikkaApps/Shizuku/releases/latest) | Prepares the Shark-en connection (wireless debugging or PC ADB) | [Play Store](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api) |
| [Shark-en v2.6.1](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) | Temporary root (**pinned v2.6.1** — 2.6.10 stalls at the tablet install step) | |
| [KernelSU v3.3.1](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) | Grants PadCTS superuser rights (**pinned v3.3.1** — never update to v3.3.2+) | |
| PadFont (optional) | System font changing | [Releases](https://github.com/WaraGe/PadFont/releases/latest) |

1. Enable Developer options (Settings → About tablet → tap Build number 7 times) and turn on **USB (or wireless) debugging**. Install and sign in to the Google app.
2. Install Shizuku, KernelSU v3.3.1, Shark-en v2.6.1 and PadCTS. Pass any ColorOS security warning or slide verification on the tablet screen. **Do not install Zygisk Next · Vector · Ember.**
3. Start Shizuku, confirm `authorized` in Shark-en, choose **KernelSU** as Root manager and tap **[One-click root]** → `DONE` in the log activates the KernelSU manager. If it fails, do not repeat in the same boot — reboot and try once more.
4. Allow PadCTS in KernelSU **[Superuser]**; when the PadCTS STATUS card shows temporary root (su) as **allowed**, it is ready.
5. In **SETUP** tap **Set Google as default assistant** → **Turn on screen reading** → allow notifications. For long press, tap **Disable Breeno** → turn on **Breeno log watcher** in TRIGGERS. Verify with **[Test Circle to Search]**, **[Test Gemini]** and the Quick Settings tiles.
6. After a full reboot temporary root is lost. Apps and settings stay — root again with Shark-en and allow PadCTS in KernelSU to use it right away.

To install several apps at once from a PC, see the Windows (and Linux) commands in [GUIDE-v1.0.md](../GUIDE-v1.0.md). The same guide is in the app's **GUIDE** card in six languages.

</details>

<details>
<summary><b>Adding the Quick Settings tiles · long-press setup</b></summary>

**Quick Settings tiles** — pull down Quick Settings, tap **Edit**, and move **Circle to Search (CTS)** and **Gemini** to where you want. Tapping a tile closes the panel and opens the chosen feature. With only the tiles you can leave Breeno untouched.

**Long press**

1. On the tablet turn on **Settings → System navigation → Gestures → hold gesture guide bar to activate Breeno**.
2. In PadCTS tap **Disable Breeno**. Keep the gesture setting on and disable only the Breeno app, so the call log PadCTS detects is still written.
3. Allow PadCTS notifications and turn on the **Breeno log watcher**. Check that the watcher notification appears.
4. Open another app and hold the bottom bar and the power button. To stop watching, tap **Off** in the app or notification.

While watching, the app keeps a helper process ready to cut the response time. Raw logs are never stored or sent.

</details>

<details>
<summary><b>Troubleshooting · restoring the original settings</b></summary>

| Symptom | What to check |
|---|---|
| Tiles work but the bottom bar does nothing | Check that the gesture option is ON and Breeno is "disabled". If it shows "absent", use the recovery below. |
| The watcher stops after a long sleep | Allow background activity and auto-start for PadCTS in ColorOS, and exclude it from App Quick Freeze under Settings → Battery. Reopen the app and check the watcher and root state. |
| Nothing runs after a power cycle | Re-enable temporary root, check KernelSU permission and turn the watcher on. No need to reinstall. |
| Update install is blocked | Tap `[Open settings]` in the UPDATE card and allow "Install unknown apps" for PadCTS. A SHA-256 mismatch stops the install and leaves no file. |

**Recovering when Breeno shows "absent"** — check the ADB connection on a PC and run these in order. The first restores the built-in Breeno, the second disables it for the main user.

```sh
adb shell cmd package install-existing com.heytap.speechassist
adb shell pm disable-user --user 0 com.heytap.speechassist
```

Then tap **Check again** in PadCTS and check the gesture option.

**Back to the original settings** — turn off the log watcher first, then tap **Restore stock**. Values from before the change are backed up in `/data/adb/padcts/backup.env`. Turning off only the watcher leaves the default assistant and Breeno settings as they are.

**Good to know**

- Keep KernelSU at **v3.3.1** (v3.3.2+ can break soft reboot). Breeno being "disabled" is normal — do not uninstall it.
- The watcher and tiles work while the screen is on and unlocked. Another watcher app (OpdCTS etc.) enabled at the same time can run the action twice — keep only one.
- Prefer not to root? See the non-root alternative [OPD2515_CST](https://github.com/JngVedere/OPD2515_CST).

</details>

<details>
<summary><b>Permissions and security</b></summary>

- It requests exactly **five permissions** — three for the optional Breeno log watcher (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`) and two for in-app updates (`INTERNET`, `REQUEST_INSTALL_PACKAGES`). No `READ_LOGS`, `WRITE_SECURE_SETTINGS`, external storage or accessibility permission.
- `INTERNET` is used only to check and download app updates. Guide links open the external browser; the app downloads only the GitHub latest-release JSON and the APK/SHA-256 files.
- An update file is written to the app-private `cache/updates/` only after its SHA-256 is verified, and the non-exported `UpdateProvider` serves only `cache/updates/PadCTS-*.apk` read-only.
- Only `su` is used and there are 0 hooks. Raw log text is never stored or sent anywhere; only structured event kinds are handled.

</details>

<details>
<summary><b>Docs · License</b></summary>

- [Detailed install guide (GUIDE-v1.0.md)](../GUIDE-v1.0.md) · [Third-party notices](../THIRD_PARTY_NOTICES.md)
- License: **GPL-3.0-only** ([LICENSE](../LICENSE))
- The final stabilization release for the Chinese-ROM OPD2515 (ColorOS 17); on the global ROM only the basic features have been reviewed. On global ColorOS 16+, if a permission step fails, turn on 'Disable system optimization' (may appear only in an English UI) in Developer options and run the script again.

</details>

## Changelog

The full changelog is on **[GitHub Releases](https://github.com/WaraGe/PadCTS/releases)**.
