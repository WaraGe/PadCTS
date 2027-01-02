<div align="center">

# PadCTS

[한국어](../README.md) | **English** | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [Русский](README.ru.md) | [ไทย](README.th.md)

<img src="icon.png" width="120" alt="PadCTS icon">

**Launch Circle to Search and Gemini on the OPPO Pad Mini (OPD2515 · ColorOS 17) with temporary root (`su`) only**

[![Latest release](https://img.shields.io/github/v/release/WaraGe/PadCTS?label=release&color=4F46E5)](https://github.com/WaraGe/PadCTS/releases/latest) [![License](https://img.shields.io/badge/license-GPL--3.0--only-blue)](../LICENSE) ![Android](https://img.shields.io/badge/Android-9%2B-3DDC84) ![Device](https://img.shields.io/badge/OPPO%20Pad%20Mini-OPD2515-4F46E5) ![Languages](https://img.shields.io/badge/languages-7-555)

[**⬇ Download the latest release (PadCTS-2.0.1.apk)**](https://github.com/WaraGe/PadCTS/releases/latest) · [Changelog (Releases)](https://github.com/WaraGe/PadCTS/releases) · [Detailed install guide (GUIDE-v1.0.md)](../GUIDE-v1.0.md)

Current version **2.0.1** (versionCode 78) · package `dev.warage.padcts` · [detailed install guide](../GUIDE-v1.0.md)

</div>

---

<div align="center">

### Five app icons

Launcher icons you can pick in the app settings (default **Amber** — tapping one applies it to the launcher right away).

<table>
  <tr>
    <td align="center"><img src="../res/drawable-nodpi/ic_icon_preview_amber.png" width="84" alt="Amber icon"><br><sub><b>Amber</b> (default)</sub></td>
    <td align="center"><img src="../res/drawable-nodpi/ic_icon_preview_indigo.png" width="84" alt="Indigo icon"><br><sub><b>Indigo</b></sub></td>
    <td align="center"><img src="../res/drawable-nodpi/ic_icon_preview_aurora.png" width="84" alt="Aurora icon"><br><sub><b>Aurora</b></sub></td>
    <td align="center"><img src="../res/drawable-nodpi/ic_icon_preview_titanium.png" width="84" alt="Titanium icon"><br><sub><b>Titanium</b></sub></td>
    <td align="center"><img src="../res/drawable-nodpi/ic_icon_preview_violet.png" width="84" alt="Violet icon"><br><sub><b>Violet</b></sub></td>
  </tr>
</table>

</div>

---

## Features

| Feature | What it does |
|---|---|
| **Two Quick Settings tiles** | `Circle to Search (CTS)`, `Gemini`. Tapping closes the notification panel and launches right away. |
| **One-tap home buttons** | Test and launch Circle to Search and Gemini separately from the home buttons. |
| **Long press (optional, off by default)** | Long-press the bottom gesture bar for Circle to Search, or the power button for Gemini. Only then does the Breeno log watcher (foreground service) run, and raw logs are never stored or sent. |
| **One-click setup and stock restore** | Set Google as the default assistant, turn on screen reading, disable/restore Breeno. Previous values are backed up to `/data/adb/padcts/backup.env` and reverted by **Restore stock**. |
| **Convenience** | Hide PadCTS from recents toggle (off by default), 5 app icons (Amber·Indigo·Aurora·Titanium·Violet), themes (auto/light/dark), Liquid Glass UI, 6 languages (한국어·English·中文·日本語·Русский·ไทย), in-app updates (GitHub Releases, SHA-256 verified). |
| **Minimal permissions · 0 hooks** | Uses only `su -c` commands — no Xposed, Vector, Zygisk or launcher hooks. |

## Requirements

| Item | Details |
|---|---|
| Device | OPPO Pad Mini **OPD2515** · ColorOS 17 CN01 (Chinese ROM) baseline |
| Android | Android 9.0 or later (minSdk 28) |
| Prerequisites | Google app installed and signed in (required) · temporary root (Shizuku · Shark-en **v2.6.1** · KernelSU **v3.3.1**) |
| Permissions | 5 (see the fold below) |
| Global ROM | Basic features (two tiles · home buttons · su calls · in-app updates) work without the Breeno log watcher · if granting permissions fails, turn on Developer options 'Disable permission monitoring' (ColorOS 16+ global ROM: 'Disable system optimization', may appear only in the English UI) and run again |

## Install and use

1. Download `PadCTS-2.0.1.apk` from [Releases](https://github.com/WaraGe/PadCTS/releases/latest) and install it. Check integrity with `.sha256`.
2. Prepare temporary root: start Shizuku → in Shark-en choose **Root manager → KernelSU** and tap **[One-click root]** (wait for `DONE`) → allow PadCTS under KernelSU **Superuser** → tap **Re-check** on PadCTS home.
3. In **SETUP** tap **Set as Google default assistant** and **Turn on screen reading** in order, then try Circle to Search and Gemini from the home screen.
4. For long press: in tablet **Settings → System navigation → Gestures** turn on ‘Long-press the gesture guide bar to activate Breeno’ → in PadCTS tap **Disable Breeno** → allow notifications and turn on **Breeno log watcher**. If you only use the Quick Settings tiles, step 4 is not needed.

<details>
<summary><b>Prerequisites and first install (step by step)</b></summary>

| Item | Role | Link |
|---|---|---|
| Google app (required) | Runs CTS and Gemini | [Play Store](https://play.google.com/store/apps/details?id=com.google.android.googlequicksearchbox) |
| [Shizuku](https://github.com/RikkaApps/Shizuku/releases/latest) | Prepares the Shark-en connection (wireless debugging or PC ADB) | [Play Store](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api) |
| [Shark-en v2.6.1](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) | Temporary root (**pin v2.6.1** — 2.6.10 stalls at the tablet install step) | [Release](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) |
| [KernelSU v3.3.1](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) | Grants superuser to PadCTS (**pin v3.3.1** — v3.3.2+ must not be used) | [Release](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) |
| PadFont (optional) | Change the system font | [Releases](https://github.com/WaraGe/PadFont/releases/latest) |

1. Turn on developer options (**Settings → About tablet → tap Build number 7 times**) and **USB (or wireless) debugging**. Install and sign in to the Google app.
2. Install Shizuku · KernelSU v3.3.1 · Shark-en v2.6.1 · PadCTS. Pass any ColorOS security warning or swipe-to-verify on the tablet screen. **Do not install Zygisk Next · Vector · Ember.**
3. Start Shizuku, confirm `authorized` in Shark-en, choose **KernelSU** as Root manager and tap **[One-click root]** — `DONE` means the KernelSU manager is active. If it fails, reboot and try once again.
4. Allow PadCTS under KernelSU **[Superuser]**; when ‘Temporary root (su)’ in the PadCTS STATUS card shows **allowed**, setup is complete.
5. In **SETUP**: **Set as Google default assistant** → **Turn on screen reading** → allow notifications. For long press: **Disable Breeno** → turn on **Breeno log watcher** under TRIGGERS. Verify with **[Circle to Search test]**, **[Gemini test]** and the Quick Settings tiles.
6. After a full reboot temporary root is cleared. Apps and settings remain — root again with Shark-en and allow PadCTS in KernelSU to use it immediately.

To install several apps at once from a PC, see the Windows (and Linux) commands in [GUIDE-v1.0.md](../GUIDE-v1.0.md). The same content is in the in-app **GUIDE** card in 6 languages.

</details>

<details>
<summary><b>Adding the Quick Settings tiles · long-press setup</b></summary>

**Quick Settings tiles** — swipe down to open Quick Settings, tap **Edit**, move **Circle to Search (CTS)** and **Gemini** to the wanted position and save. Tapping a tile closes the panel and opens the feature. Up to here, Breeno can stay as it is.

**Long press**

1. In tablet **Settings → System navigation → Gestures** turn on **Long-press the gesture guide bar to activate Breeno**.
2. Tap **Disable Breeno** in PadCTS. Keep the gesture option on and disable only the Breeno app so PadCTS can see the call record.
3. Allow PadCTS notifications and turn on **Breeno log watcher**; check that the watcher notification appears.
4. Open another app and long-press the bottom bar and the power button. To stop watching, tap **Turn off** in the app or notification.

Turning the watcher on pre-starts the helper that handles calls to cut latency. Raw logs are never stored or sent.

</details>

<details>
<summary><b>When it does not work · returning to the original settings</b></summary>

| Symptom | What to check |
|---|---|
| Tiles work but the bottom bar does nothing | Check that the gesture option is on and Breeno status is ‘disabled’. If it is ‘none’, follow the recovery below. |
| Watching stops after a long lock | Allow background activity and auto-start for PadCTS in ColorOS, and remove it from Settings → Battery App Quick Freeze. Reopen the app and check watcher status and root permission. |
| Does not work after a power cycle | Enable temporary root again, check KernelSU permission and turn the watcher on. No need to reinstall the app. |
| Update install is blocked | In the UPDATE card `[Open settings]`, allow ‘Install unknown apps’ for PadCTS. If the SHA-256 differs, the install stops and no file is left behind. |

**Recovering when Breeno shows ‘none’** — with ADB connected from a PC, run these commands in order. The first restores the built-in Breeno, the second disables it for user 0.

```sh
adb shell cmd package install-existing com.heytap.speechassist
adb shell pm disable-user --user 0 com.heytap.speechassist
```

Then tap **Re-check** in PadCTS and check the gesture option.

**Returning to the original settings** — turn off the log watcher first, then tap **Restore stock**. Previous values are backed up in `/data/adb/padcts/backup.env`. Turning off only the watcher keeps the Google default assistant and Breeno settings.

**Good to know**

- Keep **v3.3.1** of KernelSU (v3.3.2+ can break the soft reboot). Breeno being ‘disabled’ is normal — do not delete it.
- The watcher and tiles work while the screen is on and unlocked. If another watcher app (OpdCTS etc.) is on too, actions may run twice — use only one.
- For a no-root alternative see [OPD2515_CST](https://github.com/JngVedere/OPD2515_CST).

</details>

<details>
<summary><b>FAQ</b></summary>

- **If I only use the tiles, do I need to disable Breeno?** No. Tiles and home buttons work with Breeno untouched. Only long press needs Breeno disabled plus the log watcher.
- **Does it work on the global ROM?** Basic features (two tiles · home buttons · su calls · in-app updates) work on the global ROM too. If granting permissions fails, turn on Developer options 'Disable permission monitoring'. On ColorOS 16.0.7+ global ROM it is renamed 'Disable system optimization' and may only appear in the English UI — switch the system language to English, find and turn it on ('Turn on anyway'), then switch back.
- **What if I turn the gesture option off?** PadCTS cannot see the call record and long press stops working. Keep the gesture option on and disable only the Breeno app.
- **Can I delete Breeno?** No. ‘disabled’ is the normal state — do not delete it. If it shows ‘none’, restore it with the recovery commands above.
- **It stopped working after a power cycle.** Temporary root was cleared. Root again with Shark-en and allow PadCTS in KernelSU — no reinstall needed.
- **Can it run together with another Circle to Search app?** Another watcher app such as OpdCTS may make actions run twice — use only one.
- **I want to use it without root.** See the no-root alternative [OPD2515_CST](https://github.com/JngVedere/OPD2515_CST).

</details>

<details>
<summary><b>Permissions and security</b></summary>

- Exactly **5** permissions requested — 3 for the optional Breeno log watcher (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`) and 2 for in-app updates (`INTERNET`, `REQUEST_INSTALL_PACKAGES`). No `READ_LOGS`, `WRITE_SECURE_SETTINGS`, external storage or accessibility permissions.
- `INTERNET` is used only to check and download app updates. Guide links open in the external browser and the app downloads only the GitHub latest-release JSON plus the APK and SHA-256 files.
- Update files are stored in the app-private `cache/updates/` only after SHA-256 verification, and the private `UpdateProvider` serves only `cache/updates/PadCTS-*.apk` read-only.
- Uses only `su` with 0 hooks. Raw log text is never stored or sent anywhere; only structured event types are handled.

</details>

<details>
<summary><b>Docs · License</b></summary>

- [Detailed install guide (GUIDE-v1.0.md)](../GUIDE-v1.0.md) · [Third-party notices (THIRD_PARTY_NOTICES.md)](../THIRD_PARTY_NOTICES.md)
- License: **GPL-3.0-only** ([LICENSE](../LICENSE))
- Based on the Chinese ROM OPD2515 (ColorOS 17); on the global ROM only the basic features are confirmed. If granting permissions fails on ColorOS 16+ global ROM, turn on Developer options 'Disable system optimization' (disable permission monitoring, may appear only in the English UI) and run again.

</details>

## Changelog

The full changelog is on **[GitHub Releases](https://github.com/WaraGe/PadCTS/releases)**. Per-version notes are in `docs/releases/`.

## License

**GPL-3.0-only** · [LICENSE](../LICENSE) · third-party notices [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md)

Android, OPPO, OPPO Pad Mini and ColorOS are trademarks of their respective owners; this project is not affiliated with them.
