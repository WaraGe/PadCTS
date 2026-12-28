// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Pure-Java parser for the structured {@code padcts.sh status} output. */
public final class StatusParser {
  public static final int ASSIST_UNSET = 0, ASSIST_GOOGLE = 1, ASSIST_OTHER = 2;

  public static final class Status {
    public final boolean rootOk;
    public final boolean googleInstalled;
    public final boolean googleEnabled;
    public final String assistant;
    public final String voiceInteractionService;
    public final String assistStructure;
    public final String assistScreenshot;
    public final String breenoState;
    public final String marketState;
    public final List<String> googleDisabled;
    /**
     * v1.2.5: Google app process freeze probe from padcts.sh — "1" frozen (stopped or frozen by
     * the ColorOS cgroup freezer), "0" running and not frozen, "unknown" when no Google process
     * was found or /proc could not be read.
     */
    public final String googleFrozen;
    public final boolean watcherRunning;
    /** padcts.sh warm.pid points at a live padcts-warm helper (v0.1.12+). */
    public final boolean warmRunning;
    public final boolean backupPresent;
    public final Map<String, String> raw;

    Status(Map<String, String> raw, boolean rootOk) {
      this.raw = raw;
      this.rootOk = rootOk;
      this.googleInstalled = "1".equals(raw.get("google_installed"));
      this.googleEnabled = "1".equals(raw.get("google_enabled"));
      this.assistant = valueOr(raw.get(Commands.KEY_ASSISTANT), "null");
      this.voiceInteractionService =
          valueOr(raw.get(Commands.KEY_VOICE_INTERACTION), "null");
      this.assistStructure = valueOr(raw.get(Commands.KEY_ASSIST_STRUCTURE), "null");
      this.assistScreenshot = valueOr(raw.get(Commands.KEY_ASSIST_SCREENSHOT), "null");
      this.breenoState = valueOr(raw.get("breeno_state"), Commands.BREENO_ABSENT);
      this.marketState = valueOr(raw.get("market_state"), "absent");
      this.googleDisabled = splitCsv(raw.get("google_disabled"));
      this.googleFrozen = normalizeFrozen(raw.get("google_frozen"));
      this.watcherRunning = "running".equals(raw.get("watcher"));
      this.warmRunning = "running".equals(raw.get("warm"));
      this.backupPresent = "present".equals(raw.get("backup"));
    }

    public boolean googleUsable() {
      return googleInstalled && googleEnabled;
    }

    /** Google / another assistant / not set, from voice_interaction_service then assistant. */
    public int assistantState() {
      String voicePkg = componentPackage(voiceInteractionService);
      String assistPkg = componentPackage(assistant);
      String chosen = voicePkg != null ? voicePkg : assistPkg;
      if (chosen == null) return ASSIST_UNSET;
      return Commands.GOOGLE.equals(chosen) ? ASSIST_GOOGLE : ASSIST_OTHER;
    }

    /** The direct system call is attempted for Google or an unset assistant (system refuses itself). */
    public boolean googleMayReceiveAssist() {
      return assistantState() != ASSIST_OTHER;
    }

    public boolean screenContextOn() {
      return "1".equals(assistStructure.trim()) && "1".equals(assistScreenshot.trim());
    }

    public boolean breenoDisabled() {
      return Commands.BREENO_DISABLED.equals(breenoState);
    }

    public boolean breenoAbsent() {
      return Commands.BREENO_ABSENT.equals(breenoState);
    }

    public boolean marketEnabled() {
      return "enabled".equals(marketState);
    }

    /** True when every stock value saved in the backup is back in place. */
    public boolean matchesBackup(BackupEnv backup) {
      return backup != null
          && norm(assistant).equals(norm(backup.assistant))
          && norm(voiceInteractionService).equals(norm(backup.voiceInteractionService))
          && norm(assistStructure).equals(norm(backup.assistStructure))
          && norm(assistScreenshot).equals(norm(backup.assistScreenshot))
          && norm(breenoState).equals(norm(backup.breenoState));
    }

    private static String norm(String v) {
      if (v == null) return "null";
      String t = v.trim();
      return t.isEmpty() ? "null" : t;
    }
  }

  private StatusParser() {}

  public static Status parse(String output) {
    Map<String, String> raw = Commands.parseKeyValues(output);
    return new Status(raw, "1".equals(raw.get("su")));
  }

  /** "1" frozen / "0" running normally / "unknown" for missing or unexpected values. */
  static String normalizeFrozen(String v) {
    if (v == null) return "unknown";
    String t = v.trim();
    if ("1".equals(t) || "0".equals(t)) return t;
    return "unknown";
  }

  /** True only when the status explicitly reports the Google app as frozen by the system. */
  public static boolean isGoogleFrozen(String probe) {
    return "1".equals(normalizeFrozen(probe));
  }

  private static String valueOr(String v, String fallback) {
    if (v == null) return fallback;
    String t = v.trim();
    return t.isEmpty() ? fallback : t;
  }

  /** Package part of a flattened settings component, or null for null/empty/invalid. */
  public static String componentPackage(String value) {
    if (value == null) return null;
    String t = value.trim();
    if (t.isEmpty() || "null".equals(t)) return null;
    int slash = t.indexOf('/');
    String pkg = slash < 0 ? t : t.substring(0, slash);
    return Commands.validPackage(pkg) ? pkg : null;
  }

  private static List<String> splitCsv(String csv) {
    if (csv == null || csv.trim().isEmpty()) return Collections.emptyList();
    List<String> out = new ArrayList<>();
    for (String part : csv.split(",")) {
      String p = part.trim();
      if (!p.isEmpty()) out.add(p);
    }
    return out;
  }
}
