# Third-party notices

PadCTS is licensed under **GPL-3.0-only** (see `LICENSE`). It reuses and adapts work from the
projects below.

## wolfdate25/ember (GPL-3.0-only)

- Source: <https://github.com/wolfdate25/ember>
- License: GNU General Public License v3.0 only
- What PadCTS adapts:
  - `src/dev/warage/padcts/Views.java`, `ThemePreference.java`, `res/values*/colors.xml`,
    `res/values*/styles.xml`, `res/drawable/op_dialog_background.xml` and the `op_ic_*` icon
    layout — PadCTS's UI follows Ember's design system (semantic `op_*` palette, dark default
    with light toggle, rounded cards, status pills, callouts), via the PadFont twin app.
  - The observation that true gesture-bar long-press and power-key intercept hooks need
    Vector/Zygisk inside `system_server`/the launcher (causing `oplus.fg` `DeadObjectException`
    soft-reboot crashes) — PadCTS therefore includes **no** Xposed, Vector, Zygisk or launcher
    hook code and uses temporary root (`su`) only.

## JngVedere/OPD2515_CST (GPL-3.0-only)

- Source: <https://github.com/JngVedere/OPD2515_CST>
- License: GNU General Public License v3.0 only
- What PadCTS adapts from its OPD2515 (ColorOS 17) device observations:
  - The direct voice-session call: `IVoiceInteractionManagerService.showSessionFromSession(null,
    args, 7)` with `omni.entry_point = 1` selecting Circle to Search and no CTS argument opening
    Gemini (`CtsSession.java`, `GeminiSession.java`). PadCTS performs the same call from a small
    root-side helper dex run through `su` + `app_process` (`helper/dev/warage/padcts/helper/TriggerHelper.java`).
  - The verified Google entry points used as fallbacks: `AssistantHandoffActivity`,
    `com.google.android.googlequicksearchbox.action.CLASSIC_GSA_VOICE_SEARCH`, and
    `android.search.action.GLOBAL_SEARCH` (`GoogleAction.java`, `MainActivity.java`), plus the
    note that Lens / Search Live deep links close themselves on this ROM.
  - The `logcat` system-buffer tags, message shapes, UID rules and dedupe/freshness gate for the
    Breeno bottom-bar, home long-press, power long-press/double/single and Google `:interactor`
    kill events (`LogTrigger.java`), ported to pure Java in `src/dev/warage/padcts/LogLineMatcher.java`.
  - Launching through a transparent trampoline after `startActivityAndCollapse` so the shade
    collapses before the request (`LaunchTile.java`, `MainActivity.java`).
- PadCTS keeps its own isolated paths (`/data/adb/padcts/`) and does not include OpdCTS's
  accessibility service, `READ_LOGS` permission, Shizuku integration or debloat features.

## LiquidDroid (Apache License 2.0)

- Source: <https://github.com/NiladriHazra/LiquidDroid>
- License: Apache License 2.0 (Copyright the LiquidDroid authors; see the upstream `LICENSE`)
- What PadCTS adapts (v2.0.2, via the GuardWire crystal glass port):
  - The rounded-box crystal lens optics from `library/glass/src/lens.wgsl` and
    `launcher/Optics.kt` `LENS_SOURCE` (rounded-box distance field, circular sag lip
    `u = 1 − clamp(d / min(14dp, r·0.84))`, directional light ray `(−0.49, −0.87)`, specular
    `pow(|n·l|, 4)`, focus/rim falloff, mist and glow weights) are ported line-for-line to Android
    AGSL (`RuntimeShader`, API 33+) in `src/dev/warage/padcts/AgslLens.java`. PadCTS feeds the
    model a monochrome uniform glass base colour instead of a wallpaper bitmap; no LiquidDroid
    binary, Rust library or Jetpack Compose code is embedded.
  - The critically damped spring response convention (LiquidDroid `BoundedSpring` / Free lens
    responses 0.155 s lift, 0.225 s release) is reimplemented in pure Java in
    `src/dev/warage/padcts/Spring.java`, and the compact centred dock geometry conventions in
    `src/dev/warage/padcts/TabBarMath.java`.
  - API 28–32 and software canvases use the pure Canvas crystal fallback in
    `src/dev/warage/padcts/CrystalGlass.java` (translucent solid fill + hairline + alpha-gradient
    specular rim + top lens sheen + bottom glint); no RenderEffect/blur is used.
  - Ported from GuardWire v0.0.1–v0.0.3 (Copyright 2026 이성욱, Apache-2.0) and integrated into
    PadCTS's GPL-3.0-only source tree; the Apache-2.0 licensed files keep their
    `SPDX-License-Identifier: Apache-2.0` header.

## Material Design icons (Apache License 2.0)

- Source: <https://fonts.google.com/icons>
- Icons used as vector drawables (`res/drawable/op_ic_*.xml`): `refresh`, `light_mode`,
  `dark_mode`, `warning`, `check_circle`, `info`, `expand_more`.
- PadCTS's own mark (`ic_padcts.xml`, `ic_tile_cts.xml`, `ic_tile_gemini.xml`,
  `ic_stat_padcts.xml`) and launcher icons are generated from `downloads/padcts-icon.png`
  (matching the PadFont twin icon).
