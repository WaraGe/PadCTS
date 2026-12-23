// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts;

import java.util.Map;

/**
 * Snapshot of the stock assistant-related settings saved to /data/adb/padcts/backup.env before
 * PadCTS changes anything. The file is plain {@code key='single-quoted value'} lines so it can be
 * read with the same quoting rules the root scripts use.
 */
public final class BackupEnv {
  private static final String HEADER = "# PadCTS assistant backup v1";
  private static final String KEY_SAVED_AT = "saved_at";

  public final String savedAt;
  public final String assistant;
  public final String voiceInteractionService;
  public final String assistStructure;
  public final String assistScreenshot;
  public final String breenoState;

  public BackupEnv(
      String savedAt,
      String assistant,
      String voiceInteractionService,
      String assistStructure,
      String assistScreenshot,
      String breenoState) {
    this.savedAt = savedAt == null ? "" : savedAt;
    this.assistant = normalize(assistant);
    this.voiceInteractionService = normalize(voiceInteractionService);
    this.assistStructure = normalize(assistStructure);
    this.assistScreenshot = normalize(assistScreenshot);
    this.breenoState = normalizeBreeno(breenoState);
  }

  private static String normalize(String v) {
    if (v == null) return "null";
    String t = v.trim();
    return t.isEmpty() ? "null" : t;
  }

  private static String normalizeBreeno(String v) {
    String t = normalize(v);
    if (Commands.BREENO_ENABLED.equals(t)
        || Commands.BREENO_DISABLED.equals(t)
        || Commands.BREENO_ABSENT.equals(t)) {
      return t;
    }
    return Commands.BREENO_ABSENT;
  }

  public String[] secureValues() {
    return new String[] {assistant, voiceInteractionService, assistStructure, assistScreenshot};
  }

  /** Builds a backup snapshot from the raw values read by the status script. */
  public static BackupEnv fromRaw(Map<String, String> raw, String savedAt) {
    if (raw == null) throw new IllegalArgumentException("missing raw status values");
    return new BackupEnv(
        savedAt,
        raw.get(Commands.KEY_ASSISTANT),
        raw.get(Commands.KEY_VOICE_INTERACTION),
        raw.get(Commands.KEY_ASSIST_STRUCTURE),
        raw.get(Commands.KEY_ASSIST_SCREENSHOT),
        raw.get("breeno_state"));
  }

  public String format() {
    StringBuilder sb = new StringBuilder();
    sb.append(HEADER).append('\n');
    sb.append(KEY_SAVED_AT).append('=').append(RootRunner.q(savedAt)).append('\n');
    sb.append(Commands.KEY_ASSISTANT).append('=').append(RootRunner.q(assistant)).append('\n');
    sb.append(Commands.KEY_VOICE_INTERACTION)
        .append('=')
        .append(RootRunner.q(voiceInteractionService))
        .append('\n');
    sb.append(Commands.KEY_ASSIST_STRUCTURE)
        .append('=')
        .append(RootRunner.q(assistStructure))
        .append('\n');
    sb.append(Commands.KEY_ASSIST_SCREENSHOT)
        .append('=')
        .append(RootRunner.q(assistScreenshot))
        .append('\n');
    sb.append("breeno_state").append('=').append(RootRunner.q(breenoState)).append('\n');
    return sb.toString();
  }

  /** Parses backup.env text; returns null when a required key is missing or malformed. */
  public static BackupEnv parse(String text) {
    if (text == null) return null;
    Map<String, String> kv = Commands.parseKeyValues(text);
    String assistant = kv.get(Commands.KEY_ASSISTANT);
    String voice = kv.get(Commands.KEY_VOICE_INTERACTION);
    String structure = kv.get(Commands.KEY_ASSIST_STRUCTURE);
    String screenshot = kv.get(Commands.KEY_ASSIST_SCREENSHOT);
    if (assistant == null || voice == null || structure == null || screenshot == null) {
      return null;
    }
    String breeno = kv.get("breeno_state");
    if (breeno != null) breeno = RootRunner.unq(breeno);
    if (breeno != null
        && !Commands.BREENO_ENABLED.equals(breeno)
        && !Commands.BREENO_DISABLED.equals(breeno)
        && !Commands.BREENO_ABSENT.equals(breeno)) {
      return null;
    }
    for (String value : new String[] {assistant, voice, structure, screenshot}) {
      String u = RootRunner.unq(value);
      if (!Commands.safeSettingValue(u)) return null;
    }
    BackupEnv env =
        new BackupEnv(
            RootRunner.unq(valueOrEmpty(kv.get(KEY_SAVED_AT))),
            RootRunner.unq(assistant),
            RootRunner.unq(voice),
            RootRunner.unq(structure),
            RootRunner.unq(screenshot),
            breeno == null ? Commands.BREENO_ABSENT : breeno);
    return env;
  }

  private static String valueOrEmpty(String v) {
    return v == null ? "" : v;
  }
}
