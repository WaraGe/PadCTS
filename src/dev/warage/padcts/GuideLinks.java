// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Pure-Java list of the verified official links shown in the in-app GUIDE card (v0.2.9) and the
 * one-line Windows PowerShell setup command. No Android imports, so the desktop JVM tests can
 * check every URL and the command without an emulator.
 *
 * <p>PadCTS keeps its three permissions and never adds INTERNET: these links are opened in the
 * external browser with {@code Intent.ACTION_VIEW} (and copied to the clipboard when no browser
 * is available) instead of downloading anything inside the app.
 */
public final class GuideLinks {

  private GuideLinks() {}

  /** Project page / full documentation. */
  public static final String README = "https://github.com/WaraGe/PadCTS#readme";
  /** Latest PadCTS release page (APK download happens in the browser). */
  public static final String PADCTS_RELEASES = "https://github.com/WaraGe/PadCTS/releases/latest";
  /** Original DCInside guide (OPD2515 ColorOS 17.0.1.201 temporary root). */
  public static final String DCINSIDE_GUIDE =
      "https://gall.dcinside.com/mgallery/board/view/?id=andtabcus&no=26504";

  /** Required Google app (Circle to Search / Gemini run through it). */
  public static final String GOOGLE_APP =
      "https://play.google.com/store/apps/details?id=com.google.android.googlequicksearchbox";
  /** Shizuku (GitHub latest release). */
  public static final String SHIZUKU_GITHUB = "https://github.com/RikkaApps/Shizuku/releases/latest";
  /** Shizuku (Play Store). */
  public static final String SHIZUKU_PLAY =
      "https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api";
  /** KernelSU manager pinned to v3.3.1 (v3.3.2+ can break soft reboot with an LKM mismatch). */
  public static final String KERNELSU_331 = "https://github.com/tiann/KernelSU/releases/tag/v3.3.1";
  /** Shark-en temporary root pinned to v2.6.1 (the version verified in the DCInside guide; 2.6.10 stalls on install). */
  public static final String SHARKEN_261 = "https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1";
  /** Companion PadFont app. */
  public static final String PADFONT_LATEST = "https://github.com/WaraGe/PadFont/releases/latest";
  /** Non-root alternative observed on OPD2515. */
  public static final String OPD2515_CST = "https://github.com/JngVedere/OPD2515_CST";

  /** Official Google Platform Tools (ADB) for Windows. */
  public static final String ADB_WINDOWS_ZIP =
      "https://dl.google.com/android/repository/platform-tools-latest-windows.zip";
  /** Raw URL of the one-click Windows setup script in the repository's main branch. */
  public static final String SETUP_SCRIPT_RAW =
      "https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1";
  /** One-line PowerShell command that runs the Windows setup script. */
  public static final String PS_COMMAND = "irm " + SETUP_SCRIPT_RAW + " | iex";
  /** One-line Windows Command Prompt (CMD) command that runs the Windows setup script. */
  public static final String CMD_COMMAND =
      "powershell -NoProfile -Command \"irm " + SETUP_SCRIPT_RAW + " | iex\"";
  /** Languages the setup script's own messages support; anything else falls back to English. */
  public static final List<String> SCRIPT_LANGUAGES =
      Collections.unmodifiableList(Arrays.asList("ko", "en", "zh", "ja", "ru", "th"));

  /**
   * PowerShell command that forces one output language for the setup script (normalized to the
   * six supported codes, English otherwise). Used in the in-app guide and READMEs.
   */
  public static String psLangCommand(String languageCode) {
    String lang = "en";
    if (languageCode != null) {
      String v = languageCode.trim().toLowerCase(java.util.Locale.ROOT).replace('_', '-');
      int dash = v.indexOf('-');
      String base = dash < 0 ? v : v.substring(0, dash);
      if (SCRIPT_LANGUAGES.contains(base)) lang = base;
    }
    return "& ([scriptblock]::Create((irm " + SETUP_SCRIPT_RAW + "))) -Lang " + lang;
  }

  /** One quick-link button: translation key for its label plus the URL to open. */
  public static final class Link {
    public final String id;
    public final String labelKey;
    public final String url;

    Link(String id, String labelKey, String url) {
      this.id = id;
      this.labelKey = labelKey;
      this.url = url;
    }
  }

  private static final List<Link> QUICK_LINKS =
      Collections.unmodifiableList(
          Arrays.asList(
              new Link("google", "guide_link_google", GOOGLE_APP),
              new Link("shizuku_github", "guide_link_shizuku_github", SHIZUKU_GITHUB),
              new Link("shizuku_play", "guide_link_shizuku_play", SHIZUKU_PLAY),
              new Link("kernelsu", "guide_link_kernelsu", KERNELSU_331),
              new Link("sharken", "guide_link_sharken", SHARKEN_261),
              new Link("padfont", "guide_link_padfont", PADFONT_LATEST),
              new Link("opd2515", "guide_link_opd2515", OPD2515_CST),
              new Link("dcinside", "guide_link_dcinside", DCINSIDE_GUIDE),
              new Link("readme", "guide_link_readme", README),
              new Link("padcts", "guide_link_padcts", PADCTS_RELEASES)));

  public static List<Link> quickLinks() {
    return QUICK_LINKS;
  }

  /**
   * True for an https URL that is safe to hand to the system browser (v1.2.7 audit: https only —
   * no cleartext http — and rejects whitespace, control characters and invisible format
   * characters that could smuggle a second line or mask the real destination).
   */
  public static boolean isWebUrl(String url) {
    if (url == null || !url.startsWith("https://") || url.length() <= "https://".length()) {
      return false;
    }
    for (int i = 0; i < url.length(); i++) {
      char c = url.charAt(i);
      if (c <= 0x20 || c == 0x7f || Character.isWhitespace(c) || Character.isSpaceChar(c)) {
        return false;
      }
      // v1.2.8: browsers treat a backslash as a slash, so "https://a\@b" can parse as another
      // host; no official guide URL contains one, so reject it outright.
      if (c == '\\') return false;
      if (Character.getType(c) == Character.FORMAT) return false;
    }
    return true;
  }
}
