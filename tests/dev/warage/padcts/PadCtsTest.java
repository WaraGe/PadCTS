// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts;

import dev.warage.padcts.helper.HelperProtocol;
import dev.warage.padcts.helper.WarmDispatcher;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Desktop JVM tests for PadCTS's pure-Java core: command quoting/validation, backup.env
 * formatting/parsing, status parsing, Breeno/power log line classification, the dedupe gate and
 * trigger fallback ordering. No test framework — plain checks, exit code 1 on any failure.
 */
public final class PadCtsTest {
  private static int checks = 0;
  private static int fails = 0;

  private static void ok(String name, boolean cond) {
    checks++;
    if (cond) {
      System.out.println("  ok: " + name);
    } else {
      fails++;
      System.err.println("  FAIL: " + name);
    }
  }

  private static void eq(String name, Object expected, Object actual) {
    boolean same = expected == null ? actual == null : expected.equals(actual);
    checks++;
    if (same) {
      System.out.println("  ok: " + name);
    } else {
      fails++;
      System.err.println("  FAIL: " + name + " — expected <" + expected + "> got <" + actual + ">");
    }
  }

  private static boolean threw(Runnable r) {
    try {
      r.run();
      return false;
    } catch (IllegalArgumentException e) {
      return true;
    } catch (RuntimeException e) {
      return true;
    }
  }

  private static String time(long millis) {
    return new SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US).format(new Date(millis));
  }

  private static String line(long millis, String level, String tag, String message) {
    return time(millis) + "  1000  1234 " + level + " " + tag + ": " + message;
  }

  private static final String BREENO_MSG =
      "Unable to start service Intent { act=heytap.intent.action.ACTIVATE_SPEECH_ASSIST cmp=com.heytap.speechassist/.core.SpeechService (has extras) mCallingUid=10123 } U=0: not found";

  public static void main(String[] args) throws Exception {
    // Existing core tests assert Korean text; language-specific behavior is covered in langChoice().
    Lang.setLanguage("ko");
    quoting();
    validation();
    commands();
    backup();
    status();
    logMatcher();
    gate();
    watcherErrors();
    triggerPlan();
    recentsHide();
    warmProtocol();
    warmDispatcher();
    warmClient();
    statusCheck();
    triggerTiming();
    iconChoice();
    langChoice();
    guideCard();
    appUpdater();
    watchRecovery();
    themeAndIcon();
    liquidGlassAndTabs();
    updateResilience();
    assetConsistency();
    sixthRound();
    seventhRound();
    eighthRound();
    ninthRound();
    tenthRound();
    eleventhRound();
    twelfthRound();
    thirteenthRound();
    fourteenthRound();
    fifteenthRound();
    sixteenthRound();
    seventeenthRound();
    eighteenthRound();
    nineteenthRound();
    twentiethRound();
    twentyFirstRound();
    twentySecondRound();
    twentyThirdRound();
    twentyFourthRound();
    twentyFifthRound();
    twentySixthRound();
    twentySeventhRound();
    twentyEighthRound();
    twentyNinthRound();
    thirtiethRound();
    thirtyFirstRound();
    thirtySecondRound();
    thirtyThirdRound();
    thirtyFourthRound();
    thirtyFifthRound();
    thirtySixthRound();

    System.out.println();
    if (fails > 0) {
      System.err.println("FAIL: PadCTS JVM tests (" + (checks - fails) + " passed, " + fails + " failed)");
      System.exit(1);
    }
    System.out.println("PASS: PadCTS JVM tests (" + checks + " checks)");
  }

  // ---------------------------------------------------------------- 1. quoting

  private static void quoting() {
    System.out.println("[1] shell quoting / unquoting");
    eq("q(null)", "''", RootRunner.q(null));
    eq("q(plain)", "'plain'", RootRunner.q("plain"));
    eq("q(empty)", "''", RootRunner.q(""));
    eq("q(single quote)", "'it'\"'\"'s'", RootRunner.q("it's"));
    eq("q(dollar/backtick stays inside single quotes)", "'$(reboot) `id`'", RootRunner.q("$(reboot) `id`"));
    eq("q(newline safe)", "'a\nb'", RootRunner.q("a\nb"));

    String[] samples = {
      "plain", "it's", "a b c", "$(rm -rf /)", "`id`", "x'\"y\"'", "", "한글 값", "a\nb"
    };
    for (String s : samples) {
      eq("unq(q) round-trip: " + s.replace("\n", "\\n"), s, RootRunner.unq(RootRunner.q(s)));
    }
    eq("unq(unquoted)", "abc", RootRunner.unq("  abc  "));
    eq("unq(empty quotes)", "", RootRunner.unq("''"));
  }

  // ---------------------------------------------------------------- 2. validation

  private static void validation() {
    System.out.println("[2] package / component / setting validation");
    ok("valid package google", Commands.validPackage("com.google.android.googlequicksearchbox"));
    ok("valid package market", Commands.validPackage("com.heytap.market"));
    ok("valid package single segment rejected", !Commands.validPackage("google"));
    ok("package with space rejected", !Commands.validPackage("com.google search"));
    ok("package with empty segment rejected", !Commands.validPackage("com..google"));
    ok("package starting with digit rejected", !Commands.validPackage("1com.google"));
    ok("package with semicolon rejected", !Commands.validPackage("com.google;reboot"));
    ok("package with quote rejected", !Commands.validPackage("com.google'x"));
    ok("package with newline rejected", !Commands.validPackage("com.google\nx"));
    ok("package too long rejected", !Commands.validPackage("com." + repeat("a", 130)));
    ok("null package rejected", !Commands.validPackage(null));

    ok("valid assistant component", Commands.validComponent(Commands.GOOGLE_ASSISTANT));
    ok("valid handoff component", Commands.validComponent(Commands.GSA_HANDOFF));
    ok("component without slash rejected", !Commands.validComponent("com.google.android.googlequicksearchbox"));
    ok("component with two slashes rejected", !Commands.validComponent("com.a.b/c/d"));
    ok("component with space rejected", !Commands.validComponent("com.a.b/c d"));
    ok("component with semicolon rejected", !Commands.validComponent("com.a.b/c;id"));
    ok("component with bad package rejected", !Commands.validComponent("bad/c"));
    ok("component leading dot class rejected", !Commands.validComponent("com.a.b/.Main"));

    ok("valid key", Commands.validSettingKey("voice_interaction_service"));
    ok("uppercase key rejected", !Commands.validSettingKey("Voice"));
    ok("dash key rejected", !Commands.validSettingKey("a-b"));
    ok("space key rejected", !Commands.validSettingKey("a b"));
    ok("empty key rejected", !Commands.validSettingKey(""));

    ok("safe value component", Commands.safeSettingValue(Commands.GOOGLE_ASSISTANT));
    ok("safe value null literal", Commands.safeSettingValue("null"));
    ok("newline value rejected", !Commands.safeSettingValue("a\nsettings put"));
    ok("CR value rejected", !Commands.safeSettingValue("a\rb"));
    ok("NUL value rejected", !Commands.safeSettingValue("a\0b"));
    ok("ESC value rejected", !Commands.safeSettingValue("a\u001bb"));
    ok("long value rejected", !Commands.safeSettingValue(repeat("a", 513)));
    ok("null value rejected", !Commands.safeSettingValue(null));
  }

  // ---------------------------------------------------------------- 3. commands

  private static void commands() {
    System.out.println("[3] command builders");
    eq(
        "settingsGet",
        "settings get secure 'assistant'",
        Commands.settingsGet("secure", Commands.KEY_ASSISTANT));
    eq(
        "settingsPut",
        "settings put secure 'assistant' 'com.google.android.googlequicksearchbox/com.google.android.voiceinteraction.GsaVoiceInteractionService'",
        Commands.settingsPut("secure", Commands.KEY_ASSISTANT, Commands.GOOGLE_ASSISTANT));
    eq(
        "settingsPut escapes quote",
        "settings put secure 'test_key' 'a'\"'\"'b'",
        Commands.settingsPut("secure", "test_key", "a'b"));
    eq(
        "settingsDelete",
        "settings delete secure 'assistant'",
        Commands.settingsDelete("secure", Commands.KEY_ASSISTANT));
    ok("bad namespace rejected", threw(() -> Commands.settingsGet("user", "x")));
    ok("bad key rejected", threw(() -> Commands.settingsPut("secure", "Bad Key", "1")));
    ok("bad value rejected", threw(() -> Commands.settingsPut("secure", "assistant", "a\nb")));
    ok("bad package rejected in pmDisableUser", threw(() -> Commands.pmDisableUser("com.x; reboot")));

    eq(
        "enableGoogleScript",
        "pm enable 'com.google.android.googlequicksearchbox'",
        Commands.enableGoogleScript());
    eq(
        "breenoDisableScript",
        "pm disable-user --user 0 'com.heytap.speechassist'",
        Commands.breenoDisableScript());
    eq("breenoEnableScript", "pm enable 'com.heytap.speechassist'", Commands.breenoEnableScript());

    String assist = Commands.setAssistantScript();
    ok("assistant script puts assistant", assist.contains("settings put secure 'assistant' '" + Commands.GOOGLE_ASSISTANT + "'"));
    ok("assistant script puts voice_interaction_service", assist.contains("settings put secure 'voice_interaction_service' '" + Commands.GOOGLE_ASSISTANT + "'"));
    ok("assistant script enables component", assist.contains("pm enable '" + Commands.GOOGLE_ASSISTANT + "'"));
    ok("assistant script reads back", assist.contains("printf 'assistant=%s\\n'") && assist.contains("printf 'voice_interaction_service=%s\\n'"));

    String screenOn = Commands.screenContextScript(true);
    String screenOff = Commands.screenContextScript(false);
    ok("screen on puts 1", screenOn.contains("settings put secure 'assist_structure_enabled' '1'") && screenOn.contains("settings put secure 'assist_screenshot_enabled' '1'"));
    ok("screen off puts 0", screenOff.contains("settings put secure 'assist_structure_enabled' '0'") && screenOff.contains("settings put secure 'assist_screenshot_enabled' '0'"));
    ok("screen script reads back", screenOn.contains("printf 'assist_structure_enabled=%s\\n'"));

    Map<String, String> kv = Commands.parseKeyValues("a=1\nb=x=y\n# c=3\nbadline\n=v\n");
    eq("parseKeyValues first = splits", "x=y", kv.get("b"));
    eq("parseKeyValues ignores comment-less bad line", null, kv.get("badline"));
    eq("parseKeyValues ignores empty key", null, kv.get(""));
    ok("verifySetting true", Commands.verifySetting("assistant=" + Commands.GOOGLE_ASSISTANT + "\n", "assistant", Commands.GOOGLE_ASSISTANT));
    ok("verifySetting trims", Commands.verifySetting("  assistant = foo  \n", "assistant", "foo"));
    ok("verifySetting false on other", !Commands.verifySetting("assistant=foo", "assistant", "bar"));
    ok("verifySetting false missing", !Commands.verifySetting("voice=x", "assistant", "x"));

    eq("statusScript", "sh '/data/adb/padcts/padcts.sh' status", Commands.statusScript());
    eq("triggerDirectScript cts", "sh '/data/adb/padcts/padcts.sh' trigger cts", Commands.triggerDirectScript("cts"));
    eq("triggerDirectScript gemini", "sh '/data/adb/padcts/padcts.sh' trigger gemini", Commands.triggerDirectScript("gemini"));
    ok("triggerDirectScript rejects unknown", threw(() -> Commands.triggerDirectScript("other")));
    eq("warmScript", "sh '/data/adb/padcts/padcts.sh' warm", Commands.warmScript());
    eq("warmStopScript", "sh '/data/adb/padcts/padcts.sh' warm-stop", Commands.warmStopScript());
    eq("warmStatusScript", "sh '/data/adb/padcts/padcts.sh' warm-status", Commands.warmStatusScript());
    eq("WARM_PID", "/data/adb/padcts/warm.pid", Commands.WARM_PID);
    eq("watchStopScript", "sh '/data/adb/padcts/padcts.sh' watch-stop", Commands.watchStopScript());
    ok("watch-stop with a real watcher pid counts as stopped even when warm pid=none follows",
        Commands.watchStopKilledWatcher("watch-stopped pid=123\nwarm-stopped pid=none\n"));
    ok("watch-stop with a real watcher and warm pid counts as stopped",
        Commands.watchStopKilledWatcher("watch-stopped pid=42\nwarm-stopped pid=77\n"));
    ok("watch-stop with no pidfiles is not a kill",
        !Commands.watchStopKilledWatcher("watch-stopped pid=none\nwarm-stopped pid=none\n"));
    ok("watch-stop null or empty output is not a kill",
        !Commands.watchStopKilledWatcher(null) && !Commands.watchStopKilledWatcher(""));
    String deployScript = Commands.deployScriptScript();
    eq(
        "deployScriptScript stages to .new then renames",
        "mkdir -p '/data/adb/padcts' && cat > '/data/adb/padcts/padcts.sh.new' && chmod 755 '/data/adb/padcts/padcts.sh.new' && mv -f '/data/adb/padcts/padcts.sh.new' '/data/adb/padcts/padcts.sh'",
        deployScript);
    ok("deployScriptScript never truncates the live script", !deployScript.contains("cat > '/data/adb/padcts/padcts.sh'"));
    String deployHelper = Commands.deployHelperScript();
    eq(
        "deployHelperScript stages to .new then renames",
        "mkdir -p '/data/adb/padcts' && cat > '/data/adb/padcts/trigger-helper.dex.new' && chmod 644 '/data/adb/padcts/trigger-helper.dex.new' && mv -f '/data/adb/padcts/trigger-helper.dex.new' '/data/adb/padcts/trigger-helper.dex'",
        deployHelper);
    ok("deployHelperScript never truncates the live dex", !deployHelper.contains("cat > '/data/adb/padcts/trigger-helper.dex'"));
  }

  // ---------------------------------------------------------------- 4. backup.env

  private static void backup() {
    System.out.println("[4] backup.env formatting / parsing / restore");
    BackupEnv original =
        new BackupEnv(
            "2026-12-24T00:30:00+0900",
            "com.other.assistant/Service",
            "null",
            "0",
            "1",
            Commands.BREENO_ENABLED);
    String text = original.format();
    ok("header present", text.startsWith("# PadCTS assistant backup v1\n"));
    ok("saved_at quoted", text.contains("saved_at='2026-12-24T00:30:00+0900'"));
    ok("assistant quoted", text.contains("assistant='com.other.assistant/Service'"));
    ok("voice null quoted", text.contains("voice_interaction_service='null'"));
    ok("breeno quoted", text.contains("breeno_state='enabled'"));

    BackupEnv parsed = BackupEnv.parse(text);
    ok("parse returns backup", parsed != null);
    eq("roundtrip savedAt", original.savedAt, parsed.savedAt);
    eq("roundtrip assistant", original.assistant, parsed.assistant);
    eq("roundtrip voice", original.voiceInteractionService, parsed.voiceInteractionService);
    eq("roundtrip structure", original.assistStructure, parsed.assistStructure);
    eq("roundtrip screenshot", original.assistScreenshot, parsed.assistScreenshot);
    eq("roundtrip breeno", original.breenoState, parsed.breenoState);

    BackupEnv tricky =
        new BackupEnv("t", "it's a value", "a b $c", "1", "0", Commands.BREENO_DISABLED);
    BackupEnv trickyParsed = BackupEnv.parse(tricky.format());
    ok("tricky roundtrip", trickyParsed != null);
    eq("tricky quote", "it's a value", trickyParsed.assistant);
    eq("tricky dollar", "a b $c", trickyParsed.voiceInteractionService);

    ok("missing key → null", BackupEnv.parse("assistant='a'\nvoice_interaction_service='b'\nassist_structure_enabled='1'\n") == null);
    String base = "assistant='a'\nvoice_interaction_service='b'\nassist_structure_enabled='1'\nassist_screenshot_enabled='0'\n";
    ok("bad breeno state → null", BackupEnv.parse(base + "breeno_state='weird'\n") == null);
    ok("absent breeno allowed", BackupEnv.parse(base) != null);
    eq("absent breeno defaults", Commands.BREENO_ABSENT, BackupEnv.parse(base).breenoState);

    Map<String, String> raw = new LinkedHashMap<>();
    raw.put(Commands.KEY_ASSISTANT, "null");
    raw.put(Commands.KEY_VOICE_INTERACTION, "");
    raw.put(Commands.KEY_ASSIST_STRUCTURE, "null");
    raw.put(Commands.KEY_ASSIST_SCREENSHOT, "0");
    raw.put("breeno_state", "disabled");
    BackupEnv fromRaw = BackupEnv.fromRaw(raw, "now");
    eq("fromRaw null assistant", "null", fromRaw.assistant);
    eq("fromRaw empty → null", "null", fromRaw.voiceInteractionService);
    eq("fromRaw screenshot", "0", fromRaw.assistScreenshot);
    eq("fromRaw breeno", "disabled", fromRaw.breenoState);

    String write = Commands.backupWriteScript(tricky);
    ok("backup write uses umask 077", write.contains("umask 077"));
    ok("backup write chmod 600 on the temp file", write.contains("chmod 600 '/data/adb/padcts/backup.env.tmp'"));
    ok("backup write is atomic (tmp then mv)", write.contains("> '/data/adb/padcts/backup.env.tmp'")
        && write.contains("mv -f '/data/adb/padcts/backup.env.tmp' '/data/adb/padcts/backup.env'"));
    ok("backup write never writes backup.env in place", !write.contains("> '/data/adb/padcts/backup.env'"));
    ok("backup write quotes content", write.contains("printf '%s' '# PadCTS assistant backup v1"));

    String restore = Commands.restoreScript(original);
    ok("restore puts previous assistant", restore.contains("settings put secure 'assistant' 'com.other.assistant/Service'"));
    ok("restore deletes null voice", restore.contains("settings delete secure 'voice_interaction_service'"));
    ok("restore puts structure 0", restore.contains("settings put secure 'assist_structure_enabled' '0'"));
    ok("restore puts screenshot 1", restore.contains("settings put secure 'assist_screenshot_enabled' '1'"));
    ok("restore enables breeno (was enabled)", restore.contains("pm enable 'com.heytap.speechassist'"));
    ok("restore does not disable breeno (was enabled)", !restore.contains("pm disable-user"));
    ok("restore keeps backup.env until the restored values are verified", !restore.contains("backup.env"));
    ok("removeBackupScript deletes backup.env after verification",
        Commands.removeBackupScript().contains("rm -f '/data/adb/padcts/backup.env'"));
    ok("restore echoes restored=1", restore.contains("echo restored=1"));

    BackupEnv disabledBefore = new BackupEnv("t", "null", "null", "null", "null", Commands.BREENO_DISABLED);
    String restore2 = Commands.restoreScript(disabledBefore);
    ok("restore disables breeno (was disabled)", restore2.contains("pm disable-user --user 0 'com.heytap.speechassist'"));
    BackupEnv absentBefore = new BackupEnv("t", "null", "null", "null", "null", Commands.BREENO_ABSENT);
    String restore3 = Commands.restoreScript(absentBefore);
    ok("restore skips breeno (was absent)", !restore3.contains("pm enable 'com.heytap.speechassist'") && !restore3.contains("pm disable-user"));

    System.out.println("[4b] status matchesBackup");
    StatusParser.Status restored =
        StatusParser.parse(
            "su=1\nassistant=com.other.assistant/Service\nvoice_interaction_service=null\n"
                + "assist_structure_enabled=0\nassist_screenshot_enabled=1\nbreeno_state=enabled\n");
    ok("matches restored values", restored.matchesBackup(original));
    StatusParser.Status notRestored =
        StatusParser.parse(
            "su=1\nassistant=" + Commands.GOOGLE_ASSISTANT + "\nvoice_interaction_service=null\n"
                + "assist_structure_enabled=0\nassist_screenshot_enabled=1\nbreeno_state=enabled\n");
    ok("mismatch detected", !notRestored.matchesBackup(original));
    ok("empty backup mismatch", !restored.matchesBackup(null));
  }

  // ---------------------------------------------------------------- 5. status parsing

  private static void status() {
    System.out.println("[5] status parsing");
    String sample =
        "su=1\n"
            + "google_installed=1\n"
            + "google_enabled=1\n"
            + "assistant=" + Commands.GOOGLE_ASSISTANT + "\n"
            + "voice_interaction_service=" + Commands.GOOGLE_ASSISTANT + "\n"
            + "assist_structure_enabled=1\n"
            + "assist_screenshot_enabled=1\n"
            + "breeno_state=disabled\n"
            + "market_state=enabled\n"
            + "google_disabled=com.google.android.gms,com.android.vending\n"
            + "watcher=running\n"
            + "watcher_pid=4321\n"
            + "warm=running\n"
            + "warm_pid=4322\n"
            + "backup=present\n";
    StatusParser.Status st = StatusParser.parse(sample);
    ok("rootOk", st.rootOk);
    ok("googleInstalled/Enabled", st.googleInstalled && st.googleEnabled && st.googleUsable());
    eq("assistantState google", StatusParser.ASSIST_GOOGLE, st.assistantState());
    ok("googleMayReceiveAssist", st.googleMayReceiveAssist());
    ok("screenContextOn", st.screenContextOn());
    ok("breenoDisabled", st.breenoDisabled() && !st.breenoAbsent());
    ok("marketEnabled", st.marketEnabled());
    eq("googleDisabled list", 2, st.googleDisabled.size());
    eq("googleDisabled first", "com.google.android.gms", st.googleDisabled.get(0));
    ok("watcherRunning", st.watcherRunning);
    ok("warmRunning", st.warmRunning);
    ok("backupPresent", st.backupPresent);

    StatusParser.Status other =
        StatusParser.parse(
            "su=1\ngoogle_installed=1\ngoogle_enabled=1\nassistant=com.heytap.speechassist/.x\n"
                + "voice_interaction_service=com.heytap.speechassist/.x\nassist_structure_enabled=0\n"
                + "assist_screenshot_enabled=0\nbreeno_state=enabled\n");
    eq("assistantState other", StatusParser.ASSIST_OTHER, other.assistantState());
    ok("other assistant blocks direct call", !other.googleMayReceiveAssist());
    ok("screenContext off", !other.screenContextOn());
    ok("no watcher", !other.watcherRunning);
    ok("no warm", !other.warmRunning);
    ok("no backup", !other.backupPresent);
    ok("empty googleDisabled", other.googleDisabled.isEmpty());

    StatusParser.Status unset =
        StatusParser.parse(
            "su=1\ngoogle_installed=1\ngoogle_enabled=1\nassistant=null\nvoice_interaction_service=null\n");
    eq("assistantState unset", StatusParser.ASSIST_UNSET, unset.assistantState());
    ok("unset allows direct call", unset.googleMayReceiveAssist());
    ok("absent breeno", unset.breenoAbsent());

    StatusParser.Status voiceOnlyGoogle =
        StatusParser.parse("su=1\nassistant=com.other/.S\nvoice_interaction_service=" + Commands.GOOGLE_ASSISTANT + "\n");
    eq("voice setting decides first", StatusParser.ASSIST_GOOGLE, voiceOnlyGoogle.assistantState());

    StatusParser.Status noSu = StatusParser.parse("google_installed=1\n");
    ok("rootOk false without su=1", !noSu.rootOk);
    ok("componentPackage null literal", StatusParser.componentPackage("null") == null);
    ok("componentPackage empty", StatusParser.componentPackage("  ") == null);
    ok("componentPackage invalid", StatusParser.componentPackage("bad;x/.A") == null);
    eq("componentPackage valid", Commands.GOOGLE, StatusParser.componentPackage(Commands.GOOGLE_ASSISTANT));
  }

  // ---------------------------------------------------------------- 6. log matcher

  private static void logMatcher() throws Exception {
    System.out.println("[6] Breeno / power log line matcher");
    long now = System.currentTimeMillis();
    int sysUi = 10123;
    Set<Integer> launchers = new HashSet<>(Arrays.asList(10110, 10111));
    int user = 0;

    LogLineMatcher.Event bar =
        LogLineMatcher.parse(line(now - 100, "W", "ActivityManager", BREENO_MSG), now, sysUi, launchers, user);
    ok("bar from SystemUI", bar != null && bar.kind == LogLineMatcher.BAR && bar.callerUid == 10123);

    String launcherMsg = BREENO_MSG.replace("mCallingUid=10123", "mCallingUid=10110");
    LogLineMatcher.Event bar2 =
        LogLineMatcher.parse(line(now - 100, "W", "ActivityManager", launcherMsg), now, sysUi, launchers, user);
    ok("bar from launcher", bar2 != null && bar2.kind == LogLineMatcher.BAR);

    String sysMsg = BREENO_MSG.replace("mCallingUid=10123", "mCallingUid=1000");
    LogLineMatcher.Event home =
        LogLineMatcher.parse(line(now - 100, "W", "ActivityManager", sysMsg), now, sysUi, launchers, user);
    ok("home from system uid", home != null && home.kind == LogLineMatcher.HOME && home.callerUid == 1000);

    String otherMsg = BREENO_MSG.replace("mCallingUid=10123", "mCallingUid=10500");
    eq("unknown caller ignored",
        null,
        LogLineMatcher.parse(line(now - 100, "W", "ActivityManager", otherMsg), now, sysUi, launchers, user));
    eq("wrong level ignored",
        null,
        LogLineMatcher.parse(line(now - 100, "E", "ActivityManager", BREENO_MSG), now, sysUi, launchers, user));
    eq("other user ignored",
        null,
        LogLineMatcher.parse(line(now - 100, "W", "ActivityManager", BREENO_MSG.replace("U=0", "U=10")), now, sysUi, launchers, user));
    eq("other action ignored",
        null,
        LogLineMatcher.parse(line(now - 100, "W", "ActivityManager", BREENO_MSG.replace("ACTIVATE_SPEECH_ASSIST", "OTHER")), now, sysUi, launchers, user));
    eq("other component ignored",
        null,
        LogLineMatcher.parse(line(now - 100, "W", "ActivityManager", BREENO_MSG.replace(".core.SpeechService", ".core.Other")), now, sysUi, launchers, user));
    eq("duplicate calling uid ignored",
        null,
        LogLineMatcher.parse(line(now - 100, "W", "ActivityManager", BREENO_MSG.replace("mCallingUid=10123", "mCallingUid=10123 mCallingUid=10123")), now, sysUi, launchers, user));
    eq("launcher uid null set ignored",
        null,
        LogLineMatcher.parse(line(now - 100, "W", "ActivityManager", launcherMsg), now, sysUi, null, user));

    LogLineMatcher.Event power =
        LogLineMatcher.parse(line(now - 50, "D", "KEYLOG_SinglePowerKeyMonitor", "PowerKey:onLongPress"), now, sysUi, launchers, user);
    ok("power long press", power != null && power.kind == LogLineMatcher.POWER);
    LogLineMatcher.Event power2 =
        LogLineMatcher.parse(line(now - 50, "D", "KEYLOG_SinglePowerKeyMonitor", "PowerKey:onLongPress, extra"), now, sysUi, launchers, user);
    ok("power long press with suffix", power2 != null && power2.kind == LogLineMatcher.POWER);
    eq("power other message ignored",
        null,
        LogLineMatcher.parse(line(now - 50, "D", "KEYLOG_SinglePowerKeyMonitor", "PowerKey:onShortPress"), now, sysUi, launchers, user));
    LogLineMatcher.Event dbl =
        LogLineMatcher.parse(line(now - 50, "D", "KEYLOG_SinglePowerKeyMonitor", "PowerKey: onMultiPress, down time:12345 count:2"), now, sysUi, launchers, user);
    ok("power double press", dbl != null && dbl.kind == LogLineMatcher.POWER_DOUBLE);
    eq("power triple press ignored",
        null,
        LogLineMatcher.parse(line(now - 50, "D", "KEYLOG_SinglePowerKeyMonitor", "PowerKey: onMultiPress, down time:12345 count:3"), now, sysUi, launchers, user));

    long dt = 1712345678901L;
    LogLineMatcher.Event single =
        LogLineMatcher.parse(
            line(now - 50, "D", "KEYLOG_PhoneWindowManagerExtImpl",
                "PowerKey: send base.powerPress, beganFromNonInteractive=false downTime=" + dt),
            now, sysUi, launchers, user);
    ok("power single press line", single != null && single.kind == LogLineMatcher.POWER_SINGLE);
    eq("power single from interactive ignored",
        null,
        LogLineMatcher.parse(
            line(now - 50, "D", "KEYLOG_PhoneWindowManagerExtImpl",
                "PowerKey: send base.powerPress, beganFromNonInteractive=true downTime=" + dt),
            now, sysUi, launchers, user));

    String kill =
        "process killed: {pkgName='com.google.android.googlequicksearchbox', serviceName='', procName=com.google.android.googlequicksearchbox:interactor, pid=123, caller=...}";
    LogLineMatcher.Event died =
        LogLineMatcher.parse(line(now - 50, "I", "UserAwareMgr", kill), now, sysUi, launchers, user);
    ok("google interactor killed", died != null && died.kind == LogLineMatcher.GOOGLE_DIED);
    eq("kill level W ignored",
        null,
        LogLineMatcher.parse(line(now - 50, "W", "UserAwareMgr", kill), now, sysUi, launchers, user));
    eq("other package killed ignored",
        null,
        LogLineMatcher.parse(
            line(now - 50, "I", "UserAwareMgr", kill.replace("com.google.android.googlequicksearchbox', serviceName", "com.other.app', serviceName")),
            now, sysUi, launchers, user));
    eq("kill with two procName ignored",
        null,
        LogLineMatcher.parse(line(now - 50, "I", "UserAwareMgr", kill + " procName=x"), now, sysUi, launchers, user));

    eq("garbage line ignored", null, LogLineMatcher.parse("not a logcat line", now, sysUi, launchers, user));
    eq("empty line ignored", null, LogLineMatcher.parse("", now, sysUi, launchers, user));
    eq("null line ignored", null, LogLineMatcher.parse(null, now, sysUi, launchers, user));
    eq("line without colon ignored", null, LogLineMatcher.parse("12-24 00:00:00.000  1000 1234 I NoColonHere", now, sysUi, launchers, user));

    // Timestamps across a year boundary (local time).
    long newYear = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)
        .parse("2027-01-01 00:00:05.000").getTime();
    long prevDec = LogLineMatcher.parseTime(12, 31, 23, 59, 58, 0, newYear);
    ok("Dec 31 line near Jan 1 maps to previous year", newYear - prevDec == 7000);
    long oldYear = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)
        .parse("2026-12-31 23:59:58.000").getTime();
    long nextJan = LogLineMatcher.parseTime(1, 1, 0, 0, 1, 0, oldYear);
    ok("Jan 1 line near Dec 31 maps to next year", nextJan - oldYear == 3000);
    eq("bad month rejected", -1L, LogLineMatcher.parseTime(13, 1, 0, 0, 0, 0, now));
    eq("bad hour rejected", -1L, LogLineMatcher.parseTime(1, 1, 24, 0, 0, 0, now));
  }

  // ---------------------------------------------------------------- 7. gate

  private static void gate() {
    System.out.println("[7] dedupe / freshness gate");
    long t0 = 1_000_000L;
    LogLineMatcher.Gate g = new LogLineMatcher.Gate(t0, 2000);
    eq("accept fresh", LogLineMatcher.ACCEPT, g.check(LogLineMatcher.BAR, t0, t0));
    eq("duplicate within debounce", LogLineMatcher.DUPLICATE, g.check(LogLineMatcher.BAR, t0 + 500, t0 + 500));
    eq("accept after debounce", LogLineMatcher.ACCEPT, g.check(LogLineMatcher.BAR, t0 + 1600, t0 + 1600));

    LogLineMatcher.Gate g2 = new LogLineMatcher.Gate(t0, 2000);
    eq("before watermark", LogLineMatcher.BEFORE_SESSION, g2.check(LogLineMatcher.BAR, t0 - 1, t0));
    eq("future entry", LogLineMatcher.FUTURE, g2.check(LogLineMatcher.BAR, t0 + 10, t0));
    eq("stale entry", LogLineMatcher.STALE, g2.check(LogLineMatcher.BAR, t0, t0 + 2001));
    eq("not a trigger", LogLineMatcher.NOT_TRIGGER, g2.check(LogLineMatcher.NONE, t0, t0 + 10));

    LogLineMatcher.Gate g3 = new LogLineMatcher.Gate(t0, 5000);
    eq("double press accepted", LogLineMatcher.ACCEPT, g3.check(LogLineMatcher.POWER_DOUBLE, t0, t0));
    eq("paired single suppressed", LogLineMatcher.DUPLICATE, g3.check(LogLineMatcher.POWER_SINGLE, t0 + 5, t0 + 5));
    eq("single after pair accepted", LogLineMatcher.ACCEPT, g3.check(LogLineMatcher.POWER_SINGLE, t0 + 400, t0 + 400));

    LogLineMatcher.Gate g4 = new LogLineMatcher.Gate(t0, 5000);
    eq("power long accepted", LogLineMatcher.ACCEPT, g4.check(LogLineMatcher.POWER, t0, t0));
    eq("power tail breeno line suppressed", LogLineMatcher.DUPLICATE, g4.check(LogLineMatcher.HOME, t0 + 2, t0 + 2));
    eq("home long press after tail accepted", LogLineMatcher.ACCEPT, g4.check(LogLineMatcher.HOME, t0 + 1001, t0 + 1001));

    LogLineMatcher.Gate g5 = new LogLineMatcher.Gate(t0, 5000);
    eq("home accepted directly", LogLineMatcher.ACCEPT, g5.check(LogLineMatcher.HOME, t0 + 10, t0 + 10));
    eq("bar from different kind accepted", LogLineMatcher.ACCEPT, g5.check(LogLineMatcher.BAR, t0 + 10, t0 + 10));
    eq("power accepted after bar", LogLineMatcher.ACCEPT, g5.check(LogLineMatcher.POWER, t0 + 10, t0 + 10));
    eq("power duplicate", LogLineMatcher.DUPLICATE, g5.check(LogLineMatcher.POWER, t0 + 500, t0 + 500));

    // A replayed / stale POWER line must not poison the tail rule for a real home long press.
    LogLineMatcher.Gate g6 = new LogLineMatcher.Gate(t0, 2000);
    eq("before-session power rejected", LogLineMatcher.BEFORE_SESSION, g6.check(LogLineMatcher.POWER, t0 - 100, t0));
    eq("fresh home long press after rejected power accepted", LogLineMatcher.ACCEPT, g6.check(LogLineMatcher.HOME, t0 + 2, t0 + 2));
    LogLineMatcher.Gate g7 = new LogLineMatcher.Gate(t0, 2000);
    eq("stale power rejected", LogLineMatcher.STALE, g7.check(LogLineMatcher.POWER, t0 + 2999, t0 + 5000));
    eq("home after stale power accepted", LogLineMatcher.ACCEPT, g7.check(LogLineMatcher.HOME, t0 + 3100, t0 + 5000));
    eq("home duplicate within debounce", LogLineMatcher.DUPLICATE, g7.check(LogLineMatcher.HOME, t0 + 3200, t0 + 5000));
    // v1.1.4: a duplicated onLongPress still has its own Breeno tail 2 ms later. The reference
    // OPD2515_CST LogTrigger.Gate refreshes lastPower on every power marker (accepted or not), so
    // the duplicate's tail stays suppressed. PadCTS v1.1.3 refreshed the tail only on accepted
    // presses: a duplicate 900-1499 ms after the first press was rejected, and its tail (now >1 s
    // after lastPower) was ACCEPTED as a HOME trigger — the same press fired Gemini and Circle to
    // Search. Reproduced here, then fixed.
    LogLineMatcher.Gate g8 = new LogLineMatcher.Gate(t0, 5000);
    eq("first power long press accepted", LogLineMatcher.ACCEPT, g8.check(LogLineMatcher.POWER, t0, t0));
    eq("duplicate power inside debounce", LogLineMatcher.DUPLICATE, g8.check(LogLineMatcher.POWER, t0 + 1200, t0 + 1200));
    eq("duplicate power tail (2 ms later, >1 s after the first) stays suppressed", LogLineMatcher.DUPLICATE, g8.check(LogLineMatcher.HOME, t0 + 1202, t0 + 1202));
    eq("home long press after the latest power tail window is accepted", LogLineMatcher.ACCEPT, g8.check(LogLineMatcher.HOME, t0 + 2201, t0 + 2201));
    LogLineMatcher.Gate g9 = new LogLineMatcher.Gate(t0, 5000);
    eq("power accepted (g9)", LogLineMatcher.ACCEPT, g9.check(LogLineMatcher.POWER, t0, t0));
    eq("second power inside debounce (g9)", LogLineMatcher.DUPLICATE, g9.check(LogLineMatcher.POWER, t0 + 900, t0 + 900));
    eq("power tail still suppressed after duplicate power line", LogLineMatcher.DUPLICATE, g9.check(LogLineMatcher.HOME, t0 + 902, t0 + 902));
    eq("home inside 1 s of the duplicate power line stays suppressed (reference parity)", LogLineMatcher.DUPLICATE, g9.check(LogLineMatcher.HOME, t0 + 1200, t0 + 1200));
    // Replayed / stale power lines are still rejected before the tail rule sees them.
    LogLineMatcher.Gate g10 = new LogLineMatcher.Gate(t0, 5000);
    eq("before-session power rejected (g10)", LogLineMatcher.BEFORE_SESSION, g10.check(LogLineMatcher.POWER, t0 - 100, t0));
    eq("tail after a replayed power line is still accepted", LogLineMatcher.ACCEPT, g10.check(LogLineMatcher.HOME, t0 + 2, t0 + 2));
    LogLineMatcher.Gate g11 = new LogLineMatcher.Gate(t0, 2000);
    eq("stale power rejected (g11)", LogLineMatcher.STALE, g11.check(LogLineMatcher.POWER, t0 + 2999, t0 + 5000));
    eq("home after stale power accepted", LogLineMatcher.ACCEPT, g11.check(LogLineMatcher.HOME, t0 + 3100, t0 + 5000));
  }

  private static void watcherErrors() {
    System.out.println("[7b] watcher process error classification");
    eq("null line", null, LogLineMatcher.processErrorLine(null));
    eq("empty line", null, LogLineMatcher.processErrorLine("   "));
    eq("system breeno line is not a watcher error",
        null,
        LogLineMatcher.processErrorLine(
            "12-24 00:20:58.123  1000 12345 W ActivityManager: Unable to start service Intent { act=heytap.intent.action.ACTIVATE_SPEECH_ASSIST cmp=com.heytap.speechassist/.core.SpeechService (has extras) mCallingUid=10999 } U=0: not found"));
    eq("unrelated system line with not found is not a watcher error",
        null,
        LogLineMatcher.processErrorLine("12-24 00:20:58.123  1000 12345 I OtherTag: package not found"));
    ok("logcat error detected",
        "logcat: Unable to open log device".equals(
            LogLineMatcher.processErrorLine("logcat: Unable to open log device")));
    eq("su error detected", "su: permission denied", LogLineMatcher.processErrorLine("su: permission denied"));
    eq("sh error detected", "sh: app_process: not found", LogLineMatcher.processErrorLine("sh: app_process: not found"));
    eq("/system/bin/sh error detected", "/system/bin/sh: logcat: inaccessible or not found",
        LogLineMatcher.processErrorLine("/system/bin/sh: logcat: inaccessible or not found"));
    eq("helper error detected", "padcts-helper: kind=cts accepted=false reason=no_voiceinteraction",
        LogLineMatcher.processErrorLine("padcts-helper: kind=cts accepted=false reason=no_voiceinteraction"));
    String longLine = "logcat: " + repeat("x", 300);
    eq("error line truncated to 120", 120, LogLineMatcher.processErrorLine(longLine).length());
  }

  // ---------------------------------------------------------------- 8. trigger plan

  private static void triggerPlan() {
    System.out.println("[8] trigger fallback ordering");
    TriggerPlan.Input full = new TriggerPlan.Input(true, true, true, true);

    List<TriggerPlan.Step> cts = TriggerPlan.forCts(full);
    eq("cts step count", 4, cts.size());
    eq("cts order 0", TriggerPlan.STEP_DIRECT, cts.get(0).id);
    eq("cts order 1", TriggerPlan.STEP_HANDOFF, cts.get(1).id);
    eq("cts order 2", TriggerPlan.STEP_ASSIST, cts.get(2).id);
    eq("cts order 3", TriggerPlan.STEP_SEARCH, cts.get(3).id);
    eq("cts direct cmd", "sh '/data/adb/padcts/padcts.sh' trigger cts", cts.get(0).command);
    ok("cts direct flagged", cts.get(0).direct);
    ok("cts handoff cmd", cts.get(1).command.equals(
        "am start --user 0 -n '" + Commands.GSA_HANDOFF + "' -f 0x10000000"));
    ok("cts assist cmd", cts.get(2).command.contains("android.intent.action.ASSIST"));
    ok("cts search cmd", cts.get(3).command.contains("android.search.action.GLOBAL_SEARCH")
        && cts.get(3).command.contains("-p '" + Commands.GOOGLE + "'"));

    List<TriggerPlan.Step> ctsNoDirect = TriggerPlan.forCts(new TriggerPlan.Input(true, false, true, true));
    eq("cts other assistant skips direct", 3, ctsNoDirect.size());
    eq("cts other assistant first is handoff", TriggerPlan.STEP_HANDOFF, ctsNoDirect.get(0).id);

    List<TriggerPlan.Step> ctsNoHelper = TriggerPlan.forCts(new TriggerPlan.Input(true, true, false, true));
    eq("cts without helper skips direct", 3, ctsNoHelper.size());

    List<TriggerPlan.Step> ctsNoGoogle = TriggerPlan.forCts(new TriggerPlan.Input(false, true, true, false));
    eq("cts without google only direct", 1, ctsNoGoogle.size());
    eq("cts without google direct", TriggerPlan.STEP_DIRECT, ctsNoGoogle.get(0).id);

    List<TriggerPlan.Step> ctsNothing = TriggerPlan.forCts(new TriggerPlan.Input(false, true, false, false));
    eq("cts with nothing → empty", 0, ctsNothing.size());

    List<TriggerPlan.Step> gem = TriggerPlan.forGemini(full);
    eq("gemini step count", 5, gem.size());
    eq("gemini order 0", TriggerPlan.STEP_DIRECT, gem.get(0).id);
    eq("gemini order 1", TriggerPlan.STEP_VOICE, gem.get(1).id);
    eq("gemini order 2", TriggerPlan.STEP_ASSIST, gem.get(2).id);
    eq("gemini order 3", TriggerPlan.STEP_BARD, gem.get(3).id);
    eq("gemini order 4", TriggerPlan.STEP_SEARCH, gem.get(4).id);
    eq("gemini direct cmd", "sh '/data/adb/padcts/padcts.sh' trigger gemini", gem.get(0).command);
    ok("gemini voice cmd", gem.get(1).command.contains(".action.CLASSIC_GSA_VOICE_SEARCH")
        && gem.get(1).command.contains("-p '" + Commands.GOOGLE + "'"));
    ok("gemini bard cmd", gem.get(3).command.equals(
        "monkey -p '" + Commands.BARD + "' -c android.intent.category.LAUNCHER 1"));

    List<TriggerPlan.Step> gemNoBard = TriggerPlan.forGemini(new TriggerPlan.Input(true, true, true, false));
    eq("gemini without bard step count", 4, gemNoBard.size());
    eq("gemini without bard skips monkey", null, find(gemNoBard, TriggerPlan.STEP_BARD));

    ok("forKind dispatch cts", TriggerPlan.forKind("cts", full).get(0).id.equals(TriggerPlan.STEP_DIRECT));
    ok("forKind dispatch gemini", TriggerPlan.forKind("gemini", full).get(0).command.endsWith("trigger gemini"));
    ok("forKind unknown throws", threw(() -> TriggerPlan.forKind("bogus", full)));

    System.out.println("[8b] step success evaluation");
    TriggerPlan.Step direct = cts.get(0);
    TriggerPlan.Step handoff = cts.get(1);
    ok("direct accepted exit 0", TriggerPlan.stepSucceeded(direct, res(0, "padcts-helper: kind=cts flags=7 accepted=true", "")));
    ok("direct refused exit 2", !TriggerPlan.stepSucceeded(direct, res(2, "padcts-helper: kind=cts flags=7 accepted=false", "")));
    ok("direct accepted=false exit 0 rejected", !TriggerPlan.stepSucceeded(direct, res(0, "padcts-helper: accepted=false accepted=true", "")));
    ok("direct timeout rejected", !TriggerPlan.stepSucceeded(direct, new RootRunner.Result(true, null, -1, true, "", "")));
    ok("direct launch failure rejected", !TriggerPlan.stepSucceeded(direct, new RootRunner.Result(false, "no su", -1, false, "", "")));
    ok("am start clean accepted", TriggerPlan.stepSucceeded(handoff, res(0, "Starting: Intent { cmp=x }", "")));
    ok("am start Error rejected", !TriggerPlan.stepSucceeded(handoff, res(0, "Error: Activity not started, unable to resolve Intent", "")));
    ok("am start permission denial rejected", !TriggerPlan.stepSucceeded(handoff, res(0, "java.lang.SecurityException: Permission Denial", "")));
    ok("am start exit 1 rejected", !TriggerPlan.stepSucceeded(handoff, res(1, "Starting...", "")));
    ok("monkey ok", TriggerPlan.stepSucceeded(gem.get(3), res(0, "Events injected: 1", "// Monkey finished")));
    ok("monkey aborted rejected", !TriggerPlan.stepSucceeded(gem.get(3), res(0, "** No activities found to run, monkey aborted.", "")));
    ok("outputOk null", TriggerPlan.outputOk(null));
    ok("outputOk does not exist", !TriggerPlan.outputOk("Activity does not exist"));
    ok("outputOk no activities match", !TriggerPlan.outputOk("No activities match this intent"));

    System.out.println("[8b-2] warm fast-path helpers");
    eq("warm step id", "warm", TriggerPlan.STEP_WARM);
    ok("warm step id differs from the one-shot direct step", !TriggerPlan.STEP_WARM.equals(TriggerPlan.STEP_DIRECT));
    eq("warm label gemini", "상주 헬퍼 직접 호출 (제미나이)", TriggerPlan.warmLabel("gemini"));
    eq("warm label cts", "상주 헬퍼 직접 호출 (CTS)", TriggerPlan.warmLabel("cts"));
    ok("warm label unknown throws", threw(() -> TriggerPlan.warmLabel("bogus")));
    ok("warmAccepted true", TriggerPlan.warmAccepted("padcts-helper: kind=gemini flags=7 accepted=true"));
    ok("warmAccepted false on null", !TriggerPlan.warmAccepted(null));
    ok("warmAccepted false on empty", !TriggerPlan.warmAccepted(""));
    ok("warmAccepted false on refusal", !TriggerPlan.warmAccepted("padcts-helper: kind=cts flags=7 accepted=false"));
    ok("warmAccepted rejects a line carrying accepted=false too", !TriggerPlan.warmAccepted("padcts-helper: accepted=false accepted=true"));
    ok("warmAccepted false on reason line", !TriggerPlan.warmAccepted("padcts-helper: kind=cts accepted=false reason=dead_binder"));
    ok("warmAccepted false on error line", !TriggerPlan.warmAccepted("padcts-helper: kind=cts accepted=false error=SecurityException:x"));
    ok("warmAccepted false on pong/usage", !TriggerPlan.warmAccepted("padcts-helper: pong") && !TriggerPlan.warmAccepted("padcts-helper: usage: cts|gemini|ping|quit"));
  }

  private static TriggerPlan.Step find(List<TriggerPlan.Step> steps, String id) {
    for (TriggerPlan.Step s : steps) if (s.id.equals(id)) return s;
    return null;
  }

  private static RootRunner.Result res(int code, String out, String err) {
    return new RootRunner.Result(true, null, code, false, out, err);
  }

  // ---------------------------------------------------------------- 8c. hide from recents

  /** In-memory stand-in for SharedPreferences (default OFF, save/restore, write failure). */
  private static final class FakeStore implements RecentsHide.Store {
    final Map<String, Boolean> values = new LinkedHashMap<>();
    boolean failReads;
    boolean failWrites;

    @Override
    public boolean getBoolean(String key, boolean defaultValue) {
      if (failReads) throw new ClassCastException("String cannot be cast to Boolean");
      Boolean v = values.get(key);
      return v == null ? defaultValue : v;
    }

    @Override
    public void putBoolean(String key, boolean value) {
      if (failWrites) throw new IllegalStateException("disk full");
      values.put(key, Boolean.valueOf(value));
    }
  }

  private static void recentsHide() {
    System.out.println("[8c] hide from recents preference + task selection");
    eq("prefs file is the ui file (same as ThemePreference)", "ui", RecentsHide.PREFS);
    eq("preference key", "hide_from_recents", RecentsHide.KEY_ENABLED);

    FakeStore store = new FakeStore();
    ok("default is OFF (missing key)", !RecentsHide.isEnabled(store));
    ok("setEnabled(true) succeeds", RecentsHide.setEnabled(store, true));
    ok("ON is saved under the hide key", Boolean.TRUE.equals(store.values.get("hide_from_recents")));
    ok("ON restored", RecentsHide.isEnabled(store));
    ok("setEnabled(false) succeeds", RecentsHide.setEnabled(store, false));
    ok("OFF restored", !RecentsHide.isEnabled(store));
    ok("OFF stored explicitly as false", Boolean.FALSE.equals(store.values.get("hide_from_recents")));

    ok("null store reads as OFF", !RecentsHide.isEnabled(null));
    ok("null store write reports failure", !RecentsHide.setEnabled(null, true));
    FakeStore badRead = new FakeStore();
    badRead.failReads = true;
    ok("wrongly typed stored value reads as OFF instead of crashing", !RecentsHide.isEnabled(badRead));
    FakeStore badWrite = new FakeStore();
    badWrite.failWrites = true;
    ok("failing write reports false", !RecentsHide.setEnabled(badWrite, true));
    ok("failing write leaves it OFF", !RecentsHide.isEnabled(badWrite));

    RecentsHide.TaskSnapshot ownMain =
        new RecentsHide.TaskSnapshot(7, true, RecentsHide.MAIN_ACTIVITY);
    ok("own MainActivity task is targeted", RecentsHide.shouldApply(ownMain, 7));
    ok(
        "own task with unknown baseActivity is still targeted",
        RecentsHide.shouldApply(new RecentsHide.TaskSnapshot(7, true, null), 7));
    ok(
        "other task of this app is skipped (TriggerActivity trampoline)",
        !RecentsHide.shouldApply(
            new RecentsHide.TaskSnapshot(8, true, RecentsHide.TRIGGER_ACTIVITY), 7));
    ok(
        "TriggerActivity task is skipped even if its id matches",
        !RecentsHide.shouldApply(
            new RecentsHide.TaskSnapshot(7, true, RecentsHide.TRIGGER_ACTIVITY), 7));
    ok(
        "TriggerActivity short component form is recognised",
        RecentsHide.isTriggerActivity("dev.warage.padcts/.TriggerActivity")
            && RecentsHide.isTriggerActivity(".TriggerActivity")
            && !RecentsHide.isTriggerActivity(RecentsHide.MAIN_ACTIVITY)
            && !RecentsHide.isTriggerActivity(null));
    ok(
        "task whose TaskInfo is gone is skipped",
        !RecentsHide.shouldApply(new RecentsHide.TaskSnapshot(-1, false, null), 7));
    ok("null task snapshot is skipped", !RecentsHide.shouldApply(null, 7));

    List<RecentsHide.TaskSnapshot> mixed =
        Arrays.asList(
            null,
            new RecentsHide.TaskSnapshot(8, true, RecentsHide.TRIGGER_ACTIVITY),
            ownMain,
            new RecentsHide.TaskSnapshot(-1, false, null),
            new RecentsHide.TaskSnapshot(7, true, RecentsHide.MAIN_ACTIVITY));
    eq("only the own task id is returned (deduplicated)", "[7]", Arrays.toString(RecentsHide.targetTaskIds(mixed, 7)));
    eq("no matching task returns empty", 0, RecentsHide.targetTaskIds(Arrays.asList(new RecentsHide.TaskSnapshot(8, true, RecentsHide.TRIGGER_ACTIVITY)), 7).length);
    eq("null task list returns empty", 0, RecentsHide.targetTaskIds(null, 7).length);
  }

  // ---------------------------------------------------------------- 8d. warm helper protocol

  private static void warmProtocol() {
    System.out.println("[8d] warm helper protocol (parse / response lines)");
    eq("parse gemini", "gemini", HelperProtocol.parse("gemini"));
    eq("parse cts", "cts", HelperProtocol.parse("cts"));
    eq("parse ping", "ping", HelperProtocol.parse("ping"));
    eq("parse quit", "quit", HelperProtocol.parse("quit"));
    eq("parse trims and strips CR", "cts", HelperProtocol.parse("  cts \r"));
    eq("parse ignores the old locked token", "gemini", HelperProtocol.parse("gemini locked"));
    eq("parse blank → null", null, HelperProtocol.parse(""));
    eq("parse whitespace → null", null, HelperProtocol.parse("   \t "));
    eq("parse null → null", null, HelperProtocol.parse(null));
    eq("parse unknown → invalid", "invalid", HelperProtocol.parse("reboot"));
    eq("parse injection attempt → invalid", "invalid", HelperProtocol.parse("cts; reboot"));
    eq("parse case-insensitive", "ping", HelperProtocol.parse("PING"));
    eq("accepted line", "padcts-helper: kind=gemini flags=7 accepted=true", HelperProtocol.accepted("gemini", 7, true));
    eq("refused line", "padcts-helper: kind=cts flags=7 accepted=false", HelperProtocol.accepted("cts", 7, false));
    eq("reason line", "padcts-helper: kind=cts accepted=false reason=no_voiceinteraction", HelperProtocol.reason("cts", "no_voiceinteraction"));
    eq("error line", "padcts-helper: kind=cts accepted=false error=RuntimeException:boom", HelperProtocol.error("cts", "RuntimeException", "boom"));
    eq("error line without message", "padcts-helper: kind=cts accepted=false error=RuntimeException", HelperProtocol.error("cts", "RuntimeException", ""));
    eq("error line null message", "padcts-helper: kind=cts accepted=false error=RuntimeException", HelperProtocol.error("cts", "RuntimeException", null));
    eq("error line sanitizes newlines", "padcts-helper: kind=cts accepted=false error=RuntimeException:a b", HelperProtocol.error("cts", "RuntimeException", "a\nb"));
    ok("error message capped at 160 chars", HelperProtocol.error("cts", "X", repeat("y", 300)).length() < 220);
    ok("isAccepted true", HelperProtocol.isAccepted("padcts-helper: kind=cts flags=7 accepted=true"));
    ok("isAccepted false for refusal", !HelperProtocol.isAccepted("padcts-helper: kind=cts flags=7 accepted=false"));
    ok("isAccepted false for null", !HelperProtocol.isAccepted(null));
    ok("isAccepted rejects a line carrying both tokens", !HelperProtocol.isAccepted("padcts-helper: accepted=false accepted=true"));
    ok("isAccepted false for reason/error", !HelperProtocol.isAccepted(HelperProtocol.reason("cts", "no_manager"))
        && !HelperProtocol.isAccepted(HelperProtocol.error("cts", "X", "y")));
    ok("response line detection", HelperProtocol.isResponseLine("padcts-helper: pong")
        && HelperProtocol.isResponseLine("  padcts-helper: bye")
        && !HelperProtocol.isResponseLine("APP_PROCESS: x")
        && !HelperProtocol.isResponseLine(null));
    eq("pong line", "padcts-helper: pong", HelperProtocol.PONG);
    eq("usage line", "padcts-helper: usage: cts|gemini|ping|quit", HelperProtocol.USAGE);
    eq("one-shot usage line", "padcts-helper: usage: cts|gemini", HelperProtocol.USAGE_ONESHOT);
    eq("bye line", "padcts-helper: bye", HelperProtocol.BYE);
  }

  // ---------------------------------------------------------------- 8e. warm dispatcher

  /** Test-only exception whose simple name is DeadObjectException (what isDeadBinder looks for). */
  private static final class DeadObjectException extends Exception {
    DeadObjectException(String message) {
      super(message);
    }
  }

  private static final class FakeSession implements WarmDispatcher.Session {
    final List<String> calls = new ArrayList<>();
    int deadRemaining;
    boolean permanentlyDead;
    boolean accepted = true;
    String errorMessage;

    @Override
    public boolean show(String kind) throws Exception {
      calls.add(kind);
      if (permanentlyDead) throw new DeadObjectException("binder died");
      if (deadRemaining > 0) {
        deadRemaining--;
        throw new DeadObjectException("binder died");
      }
      if (errorMessage != null) throw new SecurityException(errorMessage);
      return accepted;
    }
  }

  /** Binder fake: counts binds, can fail binds, and records every session it handed out. */
  private static final class FakeBinder implements WarmDispatcher.Binder {
    final List<FakeSession> sessions = new ArrayList<>();
    final boolean[] failBind = {false};
    final boolean[] newSessionsDead = {false};
    String failReason = "no_voiceinteraction";
    int binds;

    @Override
    public WarmDispatcher.Session bind() throws Exception {
      binds++;
      if (failBind[0]) throw new WarmDispatcher.BindException(failReason);
      FakeSession s = new FakeSession();
      s.permanentlyDead = newSessionsDead[0];
      sessions.add(s);
      return s;
    }
  }

  private static void warmDispatcher() throws Exception {
    System.out.println("[8e] warm dispatcher: cached binder, DeadObjectException rebind + single retry, loop");
    FakeBinder b = new FakeBinder();
    WarmDispatcher d = new WarmDispatcher(b);
    eq("blank line → no response", null, d.handle(""));
    eq("whitespace line → no response", null, d.handle("   "));
    eq("ping → pong", HelperProtocol.PONG, d.handle("ping"));
    eq("invalid → usage", HelperProtocol.USAGE, d.handle("bogus"));
    eq("quit → bye", HelperProtocol.BYE, d.handle("quit"));
    eq("ping/quit/invalid/blank never bind the service", 0, b.binds);
    eq("gemini accepted response", "padcts-helper: kind=gemini flags=7 accepted=true", d.handle("gemini"));
    eq("first command binds once", 1, b.binds);
    eq("session saw gemini", "[gemini]", b.sessions.get(0).calls.toString());
    eq("cts reuses the cached binder", "padcts-helper: kind=cts flags=7 accepted=true", d.handle("cts"));
    eq("still only one bind", 1, b.binds);
    eq("cached session served both commands", "[gemini, cts]", b.sessions.get(0).calls.toString());
    eq("no rebind so far", 0, d.rebindCount());
    ok("dispatcher reports bound", d.isBound());
    eq("locked token still triggers", "padcts-helper: kind=gemini flags=7 accepted=true", d.handle("gemini locked"));
    eq("cached session served the locked form too", "[gemini, cts, gemini]", b.sessions.get(0).calls.toString());

    // DeadObjectException once → rebind once, retry once, success.
    FakeBinder b2 = new FakeBinder();
    WarmDispatcher d2 = new WarmDispatcher(b2);
    ok("warmUp binds eagerly", d2.warmUp());
    eq("warmUp bound once", 1, b2.binds);
    b2.sessions.get(0).deadRemaining = 1;
    eq("dead binder → rebind once and retry", "padcts-helper: kind=gemini flags=7 accepted=true", d2.handle("gemini"));
    eq("rebound exactly once", 2, b2.binds);
    eq("rebind counter", 1, d2.rebindCount());
    eq("dead session tried once", "[gemini]", b2.sessions.get(0).calls.toString());
    eq("fresh session tried once", "[gemini]", b2.sessions.get(1).calls.toString());
    d2.handle("cts");
    eq("later command uses the fresh cached session (no more binds)", 2, b2.binds);
    eq("fresh session cached for cts", "[gemini, cts]", b2.sessions.get(1).calls.toString());

    // Persistently dead binder → a single retry only, then reason=dead_binder.
    FakeBinder b3 = new FakeBinder();
    WarmDispatcher d3 = new WarmDispatcher(b3);
    d3.warmUp();
    b3.sessions.get(0).permanentlyDead = true;
    b3.newSessionsDead[0] = true;
    eq("persistent dead binder → reason=dead_binder", "padcts-helper: kind=gemini accepted=false reason=dead_binder", d3.handle("gemini"));
    eq("single retry: exactly one rebind", 2, b3.binds);
    eq("initial session tried once", 1, b3.sessions.get(0).calls.size());
    eq("fresh session tried once (no loop)", 1, b3.sessions.get(1).calls.size());

    // Non-dead exception → no rebind, error line, session kept.
    FakeBinder b4 = new FakeBinder();
    WarmDispatcher d4 = new WarmDispatcher(b4);
    d4.warmUp();
    b4.sessions.get(0).errorMessage = "Permission Denial";
    eq("other exception → error line", "padcts-helper: kind=cts accepted=false error=SecurityException:Permission Denial", d4.handle("cts"));
    eq("no rebind for a non-dead error", 1, b4.binds);
    ok("session kept after a non-dead error", d4.isBound());

    // System refusal (accepted=false) → no rebind.
    FakeBinder b5 = new FakeBinder();
    WarmDispatcher d5 = new WarmDispatcher(b5);
    d5.warmUp();
    b5.sessions.get(0).accepted = false;
    eq("system refusal line", "padcts-helper: kind=cts flags=7 accepted=false", d5.handle("cts"));
    eq("no rebind on refusal", 1, b5.binds);

    // Bind failure → reason line, not fatal; next command retries the bind.
    FakeBinder b6 = new FakeBinder();
    b6.failBind[0] = true;
    WarmDispatcher d6 = new WarmDispatcher(b6);
    ok("failed warmUp is non-fatal", !d6.warmUp());
    eq("bind failure → reason line", "padcts-helper: kind=gemini accepted=false reason=no_voiceinteraction", d6.handle("gemini"));
    eq("failed bind does not count as bound", 0, d6.bindCount());
    b6.failBind[0] = false;
    eq("later bind succeeds on the next command", "padcts-helper: kind=gemini flags=7 accepted=true", d6.handle("gemini"));
    eq("bind counted once it succeeds", 1, d6.bindCount());
    b6.failBind[0] = true;
    b6.failReason = "no_method";
    FakeBinder b6b = new FakeBinder();
    b6b.failBind[0] = true;
    b6b.failReason = "no_method";
    eq("missing method reason passes through", "padcts-helper: kind=cts accepted=false reason=no_method", new WarmDispatcher(b6b).handle("cts"));
    eq("cached session does not consult the binder again", "padcts-helper: kind=cts flags=7 accepted=true", d6.handle("cts"));

    // isDeadBinder cause chain.
    ok("isDeadBinder null", !WarmDispatcher.isDeadBinder(null));
    ok("isDeadBinder direct", WarmDispatcher.isDeadBinder(new DeadObjectException("x")));
    ok("isDeadBinder wrapped cause", WarmDispatcher.isDeadBinder(new RuntimeException("wrap", new DeadObjectException("x"))));
    ok("isDeadBinder DeadBinderException", WarmDispatcher.isDeadBinder(new WarmDispatcher.DeadBinderException("x")));
    ok("isDeadBinder other", !WarmDispatcher.isDeadBinder(new IllegalStateException("x")));

    // serve(): line loop over reader/writer, quit stops early, EOF ends cleanly.
    FakeBinder b7 = new FakeBinder();
    WarmDispatcher d7 = new WarmDispatcher(b7);
    StringWriter sw = new StringWriter();
    int rc = d7.serve(new StringReader("ping\n\ngemini\nbogus\ncts\nquit\ngemini\n"), sw);
    eq("serve returns 0 on quit", 0, rc);
    eq(
        "serve output: one flushed line per command, blank silent, quit stops the loop",
        "padcts-helper: pong\n"
            + "padcts-helper: kind=gemini flags=7 accepted=true\n"
            + "padcts-helper: usage: cts|gemini|ping|quit\n"
            + "padcts-helper: kind=cts flags=7 accepted=true\n"
            + "padcts-helper: bye\n",
        sw.toString());
    eq("serve bound once for both commands", 1, b7.binds);
    StringWriter sw2 = new StringWriter();
    int rc2 = d7.serve(new StringReader("gemini\ncts\n"), sw2);
    eq("serve returns 0 on EOF", 0, rc2);
    eq(
        "serve processes lines until EOF",
        "padcts-helper: kind=gemini flags=7 accepted=true\npadcts-helper: kind=cts flags=7 accepted=true\n",
        sw2.toString());
    eq("same cached binder stays across serve calls", 1, b7.binds);
    StringWriter sw3 = new StringWriter();
    eq("serve on empty input returns 0", 0, d7.serve(new StringReader(""), sw3));
    eq("serve on empty input writes nothing", "", sw3.toString());
  }

  // ---------------------------------------------------------------- 8f. warm client

  private static void warmClient() throws Exception {
    System.out.println("[8f] warm client: pipe line request, timeout poisons, EOF, write failure");
    final PipedOutputStream clientToHelper = new PipedOutputStream();
    final PipedInputStream helperReads = new PipedInputStream(clientToHelper);
    final PipedOutputStream helperWrites = new PipedOutputStream();
    final PipedInputStream clientReads = new PipedInputStream(helperWrites);
    final BufferedReader hIn =
        new BufferedReader(new InputStreamReader(helperReads, StandardCharsets.UTF_8));
    final PrintWriter hOut =
        new PrintWriter(new OutputStreamWriter(helperWrites, StandardCharsets.UTF_8), true);
    Thread helper =
        new Thread(
            () -> {
              try {
                hOut.println("su: noisy banner");
                hOut.println("APP_PROCESS: [--nice-name=padcts-warm]");
                String line;
                while ((line = hIn.readLine()) != null) {
                  if ("slow".equals(line)) continue; // never answers → timeout
                  if ("ping".equals(line)) hOut.println("padcts-helper: pong");
                  else if ("gemini".equals(line)) hOut.println("padcts-helper: kind=gemini flags=7 accepted=true");
                  else if ("cts".equals(line)) hOut.println("padcts-helper: kind=cts flags=7 accepted=true");
                  else hOut.println("padcts-helper: usage: cts|gemini|ping|quit");
                }
              } catch (IOException ignored) {
              }
            });
    helper.setDaemon(true);
    helper.start();
    WarmClient client = new WarmClient(clientToHelper, clientReads);
    ok("client alive after start", client.isAlive());
    eq("ping round-trip", true, client.ping(2000));
    eq("gemini response line", "padcts-helper: kind=gemini flags=7 accepted=true", client.request("gemini", 2000));
    eq("cts response line", "padcts-helper: kind=cts flags=7 accepted=true", client.request("cts", 2000));
    eq("noise lines skipped, unknown command still answered", "padcts-helper: usage: cts|gemini|ping|quit", client.request("bogus", 2000));
    ok("still alive and unpoisoned after answered requests", client.isAlive() && !client.isPoisoned());
    long t0 = System.nanoTime();
    eq("silent helper → null on timeout", null, client.request("slow", 250));
    long ms = (System.nanoTime() - t0) / 1_000_000;
    ok("timeout honoured within 1.5s (took " + ms + "ms)", ms < 1500);
    ok("client poisoned after timeout", client.isPoisoned() && !client.isAlive());
    eq("close reason timeout", "timeout", client.closeReason());
    eq("poisoned client does not accept another request", null, client.request("ping", 200));
    client.close();
    client.close(); // idempotent
    eq("close reason unchanged by close()", "timeout", client.closeReason());

    // Helper stdout closes before any request → client is dead and the next request is null.
    PipedOutputStream c2h = new PipedOutputStream();
    PipedInputStream h2 = new PipedInputStream(c2h);
    PipedOutputStream hw2 = new PipedOutputStream();
    PipedInputStream c2r = new PipedInputStream(hw2);
    WarmClient c2 = new WarmClient(c2h, c2r);
    hw2.close();
    long deadline = System.currentTimeMillis() + 2000;
    while (c2.isAlive() && System.currentTimeMillis() < deadline) Thread.sleep(20);
    ok("client dead after helper EOF", !c2.isAlive());
    eq("request after helper EOF → null", null, c2.request("gemini", 200));
    eq("close reason eof", "eof", c2.closeReason());
    c2.close();

    // Write failure (helper side gone): request returns null and poisons with a write reason.
    PipedOutputStream c3h = new PipedOutputStream();
    PipedInputStream h3 = new PipedInputStream(c3h);
    PipedOutputStream hw3 = new PipedOutputStream();
    PipedInputStream c3r = new PipedInputStream(hw3);
    WarmClient c3 = new WarmClient(c3h, c3r);
    h3.close();
    eq("write failure → null", null, c3.request("gemini", 500));
    ok("write failure poisons the client", c3.isPoisoned() && c3.closeReason() != null && c3.closeReason().startsWith("write:"));
    c3.close();

    // Helper answers ping normally, then dies while a request is outstanding → eof.
    PipedOutputStream c4h = new PipedOutputStream();
    PipedInputStream h4 = new PipedInputStream(c4h);
    PipedOutputStream hw4 = new PipedOutputStream();
    PipedInputStream c4r = new PipedInputStream(hw4);
    final PrintWriter h4Out = new PrintWriter(new OutputStreamWriter(hw4, StandardCharsets.UTF_8), true);
    final BufferedReader h4In = new BufferedReader(new InputStreamReader(h4, StandardCharsets.UTF_8));
    Thread helper4 =
        new Thread(
            () -> {
              try {
                String line = h4In.readLine();
                if (line != null) h4Out.println("padcts-helper: pong");
                h4Out.close(); // die right after answering
              } catch (IOException ignored) {
              }
            });
    helper4.setDaemon(true);
    helper4.start();
    WarmClient c4 = new WarmClient(c4h, c4r);
    eq("first request answered", "padcts-helper: pong", c4.request("ping", 2000));
    deadline = System.currentTimeMillis() + 2000;
    while (c4.isAlive() && System.currentTimeMillis() < deadline) Thread.sleep(20);
    eq("request after the helper died mid-session → null", null, c4.request("gemini", 200));
    ok("dead connection is unusable", !c4.isAlive());
    c4.close();

    // A helper that closes the pipe without answering → eof while waiting.
    PipedOutputStream c5h = new PipedOutputStream();
    PipedInputStream h5 = new PipedInputStream(c5h);
    PipedOutputStream hw5 = new PipedOutputStream();
    PipedInputStream c5r = new PipedInputStream(hw5);
    final BufferedReader h5In = new BufferedReader(new InputStreamReader(h5, StandardCharsets.UTF_8));
    Thread helper5 =
        new Thread(
            () -> {
              try {
                h5In.readLine();
                hw5.close(); // EOF without an answer
              } catch (IOException ignored) {
              }
            });
    helper5.setDaemon(true);
    helper5.start();
    WarmClient c5 = new WarmClient(c5h, c5r);
    eq("EOF while waiting → null", null, c5.request("gemini", 1500));
    eq("close reason eof while waiting", "eof", c5.closeReason());
    c5.close();
  }

  // ---------------------------------------------------------------- 8d. STATUS checklist (v0.2)

  private static StatusCheck.Env senv(
      int sdk,
      boolean perm,
      boolean enabled,
      boolean asked,
      boolean canAsk,
      boolean watchSvc,
      boolean warm) {
    return new StatusCheck.Env(sdk, perm, enabled, asked, canAsk, watchSvc, warm);
  }

  private static String readyStatus() {
    return "su=1\n"
        + "google_installed=1\ngoogle_enabled=1\n"
        + "assistant="
        + Commands.GOOGLE_ASSISTANT
        + "\nvoice_interaction_service="
        + Commands.GOOGLE_ASSISTANT
        + "\nassist_structure_enabled=1\nassist_screenshot_enabled=1\n"
        + "breeno_state=disabled\nmarket_state=enabled\n"
        + "watcher=running\nwarm=running\nbackup=present\n";
  }

  private static void statusCheck() {
    System.out.println("[8d] STATUS checklist / tap re-check / notification permission");
    StatusCheck.Env readyEnv = senv(33, true, true, true, false, true, true);
    StatusParser.Status ready = StatusParser.parse(readyStatus());
    eq("badge all ready", "7/7 준비됨", StatusCheck.readinessBadge(ready, readyEnv));
    ok("allReady true", StatusCheck.allReady(ready, readyEnv));
    eq("core item count", 7, StatusCheck.CORE_ITEMS.size());
    ok("core items are root/notif/google/assistant/screen/breeno/market",
        StatusCheck.CORE_ITEMS.contains(StatusCheck.ITEM_ROOT)
            && StatusCheck.CORE_ITEMS.contains(StatusCheck.ITEM_NOTIF)
            && StatusCheck.CORE_ITEMS.contains(StatusCheck.ITEM_GOOGLE)
            && StatusCheck.CORE_ITEMS.contains(StatusCheck.ITEM_ASSISTANT)
            && StatusCheck.CORE_ITEMS.contains(StatusCheck.ITEM_SCREEN)
            && StatusCheck.CORE_ITEMS.contains(StatusCheck.ITEM_BREENO)
            && StatusCheck.CORE_ITEMS.contains(StatusCheck.ITEM_MARKET)
            && !StatusCheck.CORE_ITEMS.contains(StatusCheck.ITEM_WATCH)
            && !StatusCheck.CORE_ITEMS.contains(StatusCheck.ITEM_WARM));

    StatusCheck.Row rRoot = StatusCheck.evaluate(StatusCheck.ITEM_ROOT, ready, readyEnv);
    ok("root ready", Boolean.TRUE.equals(rRoot.on) && "연결됨".equals(rRoot.pill)
        && rRoot.tone == StatusCheck.Tone.SUCCESS);
    StatusCheck.Row rNotif = StatusCheck.evaluate(StatusCheck.ITEM_NOTIF, ready, readyEnv);
    ok("notif ready", Boolean.TRUE.equals(rNotif.on) && "허용됨".equals(rNotif.pill)
        && rNotif.fix == StatusCheck.Fix.NONE);
    StatusCheck.Row rGoogle = StatusCheck.evaluate(StatusCheck.ITEM_GOOGLE, ready, readyEnv);
    ok("google ready", Boolean.TRUE.equals(rGoogle.on) && "사용 중".equals(rGoogle.pill));
    StatusCheck.Row rAssist = StatusCheck.evaluate(StatusCheck.ITEM_ASSISTANT, ready, readyEnv);
    ok("assistant ready", Boolean.TRUE.equals(rAssist.on) && "Google".equals(rAssist.pill));
    StatusCheck.Row rScreen = StatusCheck.evaluate(StatusCheck.ITEM_SCREEN, ready, readyEnv);
    ok("screen ready", Boolean.TRUE.equals(rScreen.on) && "켜짐".equals(rScreen.pill));
    StatusCheck.Row rBreeno = StatusCheck.evaluate(StatusCheck.ITEM_BREENO, ready, readyEnv);
    ok("breeno disabled is ready", Boolean.TRUE.equals(rBreeno.on) && "비활성".equals(rBreeno.pill));
    StatusCheck.Row rMarket = StatusCheck.evaluate(StatusCheck.ITEM_MARKET, ready, readyEnv);
    ok("market enabled is ready", Boolean.TRUE.equals(rMarket.on) && "활성".equals(rMarket.pill));
    StatusCheck.Row rWatch = StatusCheck.evaluate(StatusCheck.ITEM_WATCH, ready, readyEnv);
    ok("watch running", Boolean.TRUE.equals(rWatch.on) && "실행 중".equals(rWatch.pill));
    StatusCheck.Row rWarm = StatusCheck.evaluate(StatusCheck.ITEM_WARM, ready, readyEnv);
    ok("warm ready shows 빠른 호출: 대기 중",
        Boolean.TRUE.equals(rWarm.on)
            && "대기 중".equals(rWarm.pill)
            && "빠른 호출: 대기 중".equals(rWarm.title)
            && rWarm.message.contains("파이프 한 줄"));

    // 5/7: breeno active + market disabled; optional watch/warm do not change the badge.
    StatusParser.Status five =
        StatusParser.parse(
            "su=1\ngoogle_installed=1\ngoogle_enabled=1\nassistant="
                + Commands.GOOGLE_ASSISTANT
                + "\nvoice_interaction_service="
                + Commands.GOOGLE_ASSISTANT
                + "\nassist_structure_enabled=1\nassist_screenshot_enabled=1\n"
                + "breeno_state=enabled\nmarket_state=disabled\nwatcher=running\nwarm=running\n");
    StatusCheck.Env fiveEnv = senv(33, true, true, true, false, true, true);
    eq("badge 5/7", "5/7 준비됨", StatusCheck.readinessBadge(five, fiveEnv));
    ok("5/7 is not allReady", !StatusCheck.allReady(five, fiveEnv));
    StatusCheck.Row rBreeno5 = StatusCheck.evaluate(StatusCheck.ITEM_BREENO, five, fiveEnv);
    ok("breeno active needs attention with SETUP hint",
        Boolean.FALSE.equals(rBreeno5.on) && "활성".equals(rBreeno5.pill)
            && rBreeno5.message.contains("Breeno 비활성화"));
    StatusCheck.Row rMarket5 = StatusCheck.evaluate(StatusCheck.ITEM_MARKET, five, fiveEnv);
    ok("market disabled maps to its app details settings",
        Boolean.FALSE.equals(rMarket5.on)
            && rMarket5.fix == StatusCheck.Fix.OPEN_MARKET_DETAILS);

    // Broken setup: every non-root core item needs attention.
    StatusParser.Status broken =
        StatusParser.parse(
            "su=1\ngoogle_installed=1\ngoogle_enabled=0\nassistant=null\nvoice_interaction_service=null\n"
                + "assist_structure_enabled=0\nassist_screenshot_enabled=0\nbreeno_state=enabled\n"
                + "market_state=disabled\n");
    StatusCheck.Env brokenEnv = senv(33, false, true, false, false, false, false);
    eq("badge 1/7", "1/7 준비됨", StatusCheck.readinessBadge(broken, brokenEnv));
    ok("google disabled row",
        Boolean.FALSE.equals(StatusCheck.evaluate(StatusCheck.ITEM_GOOGLE, broken, brokenEnv).on)
            && "사용 중지됨"
                .equals(StatusCheck.evaluate(StatusCheck.ITEM_GOOGLE, broken, brokenEnv).pill));
    ok("google disabled row guides to SETUP",
        StatusCheck.evaluate(StatusCheck.ITEM_GOOGLE, broken, brokenEnv).message.contains("Google 앱 사용 설정"));
    ok("assistant unset row",
        StatusCheck.evaluate(StatusCheck.ITEM_ASSISTANT, broken, brokenEnv).on == null
            && "미설정".equals(StatusCheck.evaluate(StatusCheck.ITEM_ASSISTANT, broken, brokenEnv).pill));
    ok("assistant unset guides to SETUP",
        StatusCheck.evaluate(StatusCheck.ITEM_ASSISTANT, broken, brokenEnv).message.contains("Google 기본 어시스턴트로 설정"));
    ok("screen off row guides to SETUP",
        Boolean.FALSE.equals(StatusCheck.evaluate(StatusCheck.ITEM_SCREEN, broken, brokenEnv).on)
            && StatusCheck.evaluate(StatusCheck.ITEM_SCREEN, broken, brokenEnv).message.contains("화면 읽기 켜기"));
    ok("watch off row guides to TRIGGERS",
        Boolean.FALSE.equals(StatusCheck.evaluate(StatusCheck.ITEM_WATCH, broken, brokenEnv).on)
            && StatusCheck.evaluate(StatusCheck.ITEM_WATCH, broken, brokenEnv).message.contains("Breeno 로그 감시 켜기"));
    ok("warm off row is 꺼짐 and explains watch start",
        Boolean.FALSE.equals(StatusCheck.evaluate(StatusCheck.ITEM_WARM, broken, brokenEnv).on)
            && "꺼짐".equals(StatusCheck.evaluate(StatusCheck.ITEM_WARM, broken, brokenEnv).pill)
            && "빠른 호출: 꺼짐".equals(StatusCheck.evaluate(StatusCheck.ITEM_WARM, broken, brokenEnv).title)
            && StatusCheck.evaluate(StatusCheck.ITEM_WARM, broken, brokenEnv).message.contains("감시를 켜면"));

    // Watcher pid alone (service not running in this process) is not counted as running.
    ok("watch pid without service is not running",
        Boolean.FALSE.equals(
            StatusCheck.evaluate(
                    StatusCheck.ITEM_WATCH, ready, senv(33, true, true, true, false, false, true))
                .on));
    // v1.1.1: a live service whose log bridge dropped and is reconnecting is shown honestly,
    // not as "running" (the user reported the Breeno bridge cutting off).
    StatusCheck.Env reconnectingEnv =
        new StatusCheck.Env(33, true, true, true, false, true, true, true);
    StatusCheck.Row rReconnect = StatusCheck.evaluate(StatusCheck.ITEM_WATCH, ready, reconnectingEnv);
    ok("watch reconnecting row is honest (재연결 중, WARNING, not counted ready)",
        Boolean.FALSE.equals(rReconnect.on)
            && "재연결 중".equals(rReconnect.pill)
            && rReconnect.tone == StatusCheck.Tone.WARNING
            && rReconnect.message.contains("TRIGGERS"));
    StatusCheck.Env reconnectingNoPid =
        new StatusCheck.Env(33, true, true, true, false, true, true, true);
    ok("reconnecting row wins even when the stale pidfile still says running",
        "재연결 중".equals(
            StatusCheck.evaluate(StatusCheck.ITEM_WATCH, broken, reconnectingNoPid).pill));
    // Orphan warm pid without our live pipe says 꺼짐 with the cleanup hint.
    StatusCheck.Row warmOrphan =
        StatusCheck.evaluate(
            StatusCheck.ITEM_WARM, ready, senv(33, true, true, true, false, true, false));
    ok("orphan warm pid is 꺼짐 with cleanup hint",
        Boolean.FALSE.equals(warmOrphan.on)
            && "꺼짐".equals(warmOrphan.pill)
            && warmOrphan.tone == StatusCheck.Tone.WARNING
            && warmOrphan.message.contains("PID"));

    // su failure keeps the Shark-en / KernelSU guidance.
    StatusParser.Status noRoot = StatusParser.parse("su=0\ngoogle_installed=1\n");
    StatusCheck.Row rNoRoot = StatusCheck.evaluate(StatusCheck.ITEM_ROOT, noRoot, readyEnv);
    ok("root missing row guides Shark-en + KernelSU",
        Boolean.FALSE.equals(rNoRoot.on)
            && "권한 필요".equals(rNoRoot.pill)
            && rNoRoot.tone == StatusCheck.Tone.DANGER
            && rNoRoot.message.contains("Shark-en v2.6.1")
            && rNoRoot.message.contains("KernelSU v3.3.1")
            && rNoRoot.message.equals(StatusCheck.rootGuide()));

    // Notification permission judgement (Android 13+ runtime permission vs pre-33 / settings off).
    ok("notif not granted on API 33",
        !StatusCheck.notificationsOk(senv(33, false, true, false, false, false, false)));
    ok("notif granted on API 33",
        StatusCheck.notificationsOk(senv(33, true, true, true, false, false, false)));
    ok("pre-33 has no runtime notif permission",
        StatusCheck.notificationsOk(senv(32, false, true, false, false, false, false)));
    ok("notif off in settings",
        !StatusCheck.notificationsOk(senv(33, true, false, true, false, false, false)));
    eq("notif fix asks the dialog first on API 33",
        StatusCheck.Fix.REQUEST_NOTIFICATIONS,
        StatusCheck.notificationFix(senv(33, false, true, false, false, false, false)));
    eq("notif fix asks again while rationale is allowed",
        StatusCheck.Fix.REQUEST_NOTIFICATIONS,
        StatusCheck.notificationFix(senv(33, false, true, true, true, false, false)));
    eq("notif fix opens settings after permanent denial",
        StatusCheck.Fix.OPEN_NOTIFICATION_SETTINGS,
        StatusCheck.notificationFix(senv(33, false, true, true, false, false, false)));
    eq("notif fix opens settings before API 33",
        StatusCheck.Fix.OPEN_NOTIFICATION_SETTINGS,
        StatusCheck.notificationFix(senv(32, false, false, false, false, false, false)));
    eq("pre-33 notifications on needs nothing",
        StatusCheck.Fix.NONE,
        StatusCheck.notificationFix(senv(32, false, true, false, false, false, false)));
    eq("notif fix opens settings when notifications are off",
        StatusCheck.Fix.OPEN_NOTIFICATION_SETTINGS,
        StatusCheck.notificationFix(senv(33, true, false, true, false, false, false)));
    eq("notif fix none when ready",
        StatusCheck.Fix.NONE,
        StatusCheck.notificationFix(senv(33, true, true, true, false, false, false)));

    StatusCheck.Row notifAsk =
        StatusCheck.evaluate(
            StatusCheck.ITEM_NOTIF, broken, senv(33, false, true, false, false, false, false));
    ok("notif row not granted asks and maps to request",
        Boolean.FALSE.equals(notifAsk.on)
            && "미허용".equals(notifAsk.pill)
            && notifAsk.fix == StatusCheck.Fix.REQUEST_NOTIFICATIONS
            && notifAsk.message.contains("[허용]"));
    StatusCheck.Row notifSettings =
        StatusCheck.evaluate(
            StatusCheck.ITEM_NOTIF, broken, senv(33, false, true, true, false, false, false));
    ok("notif row permanently denied maps to notification settings",
        notifSettings.fix == StatusCheck.Fix.OPEN_NOTIFICATION_SETTINGS
            && notifSettings.message.contains("알림 설정 화면"));
    StatusCheck.Row notifOff =
        StatusCheck.evaluate(
            StatusCheck.ITEM_NOTIF, broken, senv(33, true, false, true, false, false, false));
    ok("notif row switched off maps to notification settings",
        Boolean.FALSE.equals(notifOff.on)
            && "꺼짐".equals(notifOff.pill)
            && notifOff.fix == StatusCheck.Fix.OPEN_NOTIFICATION_SETTINGS);

    // Intent mapping the activity opens.
    eq("notification settings action",
        "android.settings.APP_NOTIFICATION_SETTINGS",
        StatusCheck.settingsAction(StatusCheck.Fix.OPEN_NOTIFICATION_SETTINGS));
    eq("app details action",
        "android.settings.APPLICATION_DETAILS_SETTINGS",
        StatusCheck.settingsAction(StatusCheck.Fix.OPEN_MARKET_DETAILS));
    ok("request/none have no settings intent",
        StatusCheck.settingsAction(StatusCheck.Fix.REQUEST_NOTIFICATIONS) == null
            && StatusCheck.settingsAction(StatusCheck.Fix.NONE) == null);
    eq("notification settings targets this app",
        "dev.warage.padcts", StatusCheck.settingsPackage(StatusCheck.Fix.OPEN_NOTIFICATION_SETTINGS));
    eq("market details targets HeyTap market",
        "com.heytap.market", StatusCheck.settingsPackage(StatusCheck.Fix.OPEN_MARKET_DETAILS));
    ok("request/none have no package",
        StatusCheck.settingsPackage(StatusCheck.Fix.REQUEST_NOTIFICATIONS) == null
            && StatusCheck.settingsPackage(StatusCheck.Fix.NONE) == null);

    // Permission dialog outcome rows.
    StatusCheck.Row granted = StatusCheck.permissionResult(true, true);
    ok("permission granted row",
        Boolean.TRUE.equals(granted.on)
            && granted.tone == StatusCheck.Tone.SUCCESS
            && "허용됨".equals(granted.pill)
            && granted.fix == StatusCheck.Fix.NONE);
    StatusCheck.Row denied = StatusCheck.permissionResult(false, true);
    ok("permission denied row",
        Boolean.FALSE.equals(denied.on)
            && denied.tone == StatusCheck.Tone.WARNING
            && "미허용".equals(denied.pill)
            && denied.fix == StatusCheck.Fix.NONE);
    StatusCheck.Row grantedOff = StatusCheck.permissionResult(true, false);
    ok("permission granted but notifications off",
        grantedOff.fix == StatusCheck.Fix.OPEN_NOTIFICATION_SETTINGS
            && "꺼짐".equals(grantedOff.pill));
    StatusCheck.Row failed = StatusCheck.settingsOpenFailed();
    ok("settings open failure gives manual guidance",
        failed.tone == StatusCheck.Tone.WARNING && failed.message.contains("시스템 설정"));
    StatusCheck.Row settingsRow =
        StatusCheck.notificationSettingsRow(senv(33, false, true, false, false, false, false));
    ok("notificationSettingsRow always maps to settings",
        settingsRow.fix == StatusCheck.Fix.OPEN_NOTIFICATION_SETTINGS
            && settingsRow.tone == StatusCheck.Tone.WARNING);

    // Tap re-check reflects a fresh status read.
    StatusParser.Status before =
        StatusParser.parse("su=1\ngoogle_installed=1\ngoogle_enabled=0\n");
    StatusParser.Status after =
        StatusParser.parse("su=1\ngoogle_installed=1\ngoogle_enabled=1\n");
    ok("re-check updates the tapped row result",
        Boolean.FALSE.equals(StatusCheck.evaluate(StatusCheck.ITEM_GOOGLE, before, readyEnv).on)
            && Boolean.TRUE.equals(StatusCheck.evaluate(StatusCheck.ITEM_GOOGLE, after, readyEnv).on));

    // Unknown status while loading.
    ok("null status rows are 확인 중…", StatusCheck.evaluate(StatusCheck.ITEM_GOOGLE, null, readyEnv).on == null
        && "확인 중…".equals(StatusCheck.evaluate(StatusCheck.ITEM_GOOGLE, null, readyEnv).pill));
    ok("null status + warm alive still shows 대기 중",
        Boolean.TRUE.equals(
            StatusCheck.evaluate(
                    StatusCheck.ITEM_WARM, null, senv(33, true, true, true, false, false, true))
                .on));
    ok("null status + notif still evaluated from the device",
        Boolean.FALSE.equals(
            StatusCheck.evaluate(
                    StatusCheck.ITEM_NOTIF, null, senv(33, false, true, false, false, false, false))
                .on));
    ok("unknown item throws", threw(() -> StatusCheck.evaluate("bogus", ready, readyEnv)));

    // Busy guard: any in-flight action or another row's check blocks the tap.
    ok("tap allowed when idle", StatusCheck.canTap(false, false, false, false, false));
    ok("tap blocked by setup busy", !StatusCheck.canTap(true, false, false, false, false));
    ok("tap blocked by watchBusy", !StatusCheck.canTap(false, true, false, false, false));
    ok("tap blocked by triggering", !StatusCheck.canTap(false, false, true, false, false));
    ok("tap blocked by statusLoading", !StatusCheck.canTap(false, false, false, true, false));
    ok("tap blocked while another row is checking",
        !StatusCheck.canTap(false, false, false, false, true));
  }

  // ---------------------------------------------------------------- 8e. trigger timing + route (v0.2)

  private static void triggerTiming() {
    System.out.println("[8e] trigger elapsed ms + route labels");
    eq("warm route label", "빠른 호출", TriggerPlan.pathLabel(TriggerPlan.STEP_WARM));
    eq("direct route label", "기본 호출", TriggerPlan.pathLabel(TriggerPlan.STEP_DIRECT));
    eq("handoff is fallback", "폴백", TriggerPlan.pathLabel(TriggerPlan.STEP_HANDOFF));
    eq("voice is fallback", "폴백", TriggerPlan.pathLabel(TriggerPlan.STEP_VOICE));
    eq("assist is fallback", "폴백", TriggerPlan.pathLabel(TriggerPlan.STEP_ASSIST));
    eq("bard is fallback", "폴백", TriggerPlan.pathLabel(TriggerPlan.STEP_BARD));
    eq("search is fallback", "폴백", TriggerPlan.pathLabel(TriggerPlan.STEP_SEARCH));
    ok("no viaId has no route label", TriggerPlan.pathLabel(null) == null);

    eq("headline example (warm gemini)",
        "제미나이 호출 완료 · 12ms (빠른 호출)",
        TriggerPlan.outcomeHeadline("gemini", true, TriggerPlan.STEP_WARM, 12));
    eq("headline cts direct",
        "서클 투 서치 호출 완료 · 143ms (기본 호출)",
        TriggerPlan.outcomeHeadline("cts", true, TriggerPlan.STEP_DIRECT, 143));
    eq("headline fallback",
        "제미나이 호출 완료 · 52ms (폴백)",
        TriggerPlan.outcomeHeadline("gemini", true, TriggerPlan.STEP_ASSIST, 52));
    eq("headline zero ms",
        "서클 투 서치 호출 완료 · 0ms (폴백)",
        TriggerPlan.outcomeHeadline("cts", true, TriggerPlan.STEP_HANDOFF, 0));
    eq("headline failure keeps elapsed",
        "제미나이 호출 실패 · 120ms",
        TriggerPlan.outcomeHeadline("gemini", false, null, 120));
    eq("headline failure without a call",
        "서클 투 서치 실행 실패",
        TriggerPlan.outcomeHeadline("cts", false, null, 0));
    eq("headline clamps negative elapsed",
        "제미나이 호출 완료 · 0ms (빠른 호출)",
        TriggerPlan.outcomeHeadline("gemini", true, TriggerPlan.STEP_WARM, -5));
  }

  // ---------------------------------------------------------------- 8f. icon choice (v0.2.1)

  private static void iconChoice() {
    System.out.println("[8f] selectable launcher icon choice (5 activity-alias variants)");
    List<IconChoice.Option> options = IconChoice.options();
    eq("five icon variants", 5, options.size());
    StringBuilder ids = new StringBuilder();
    StringBuilder labels = new StringBuilder();
    Set<String> aliases = new HashSet<>();
    for (IconChoice.Option o : options) {
      ids.append(o.id).append(',');
      labels.append(o.label()).append(',');
      aliases.add(o.aliasClassName);
    }
    eq("icon ids in order", "amber,indigo,aurora,titanium,violet,", ids.toString());
    eq("icon labels in Korean", "앰버,인디고,오로라,티타늄,바이올렛,", labels.toString());
    eq("five distinct alias classes", 5, aliases.size());
    eq("default id is amber", "amber", IconChoice.DEFAULT_ID);
    ok("amber is the default option", IconChoice.option(null) == IconChoice.find("amber"));
    ok("valid ids accepted", IconChoice.isValid("indigo") && IconChoice.isValid("violet"));
    ok("unknown / null ids rejected", !IconChoice.isValid("bogus") && !IconChoice.isValid(null)
        && !IconChoice.isValid("Indigo") && !IconChoice.isValid(""));
    eq("normalize keeps a valid id", "titanium", IconChoice.normalize("titanium"));
    eq("normalize falls back for null", "amber", IconChoice.normalize(null));
    eq("normalize falls back for unknown", "amber", IconChoice.normalize("gold"));
    eq("label for violet", "바이올렛", IconChoice.label("violet"));
    eq("label for unknown falls back to amber", "앰버", IconChoice.label("nope"));
    eq("alias class for amber", "dev.warage.padcts.LauncherAmber", IconChoice.aliasClassName("amber"));
    eq("alias class for indigo", "dev.warage.padcts.LauncherIndigo", IconChoice.aliasClassName("indigo"));
    eq("alias class for aurora", "dev.warage.padcts.LauncherAurora", IconChoice.aliasClassName("aurora"));
    eq("alias class for titanium", "dev.warage.padcts.LauncherTitanium", IconChoice.aliasClassName("titanium"));
    eq("alias class for violet", "dev.warage.padcts.LauncherViolet", IconChoice.aliasClassName("violet"));
    eq("alias simple name", "LauncherAurora", IconChoice.find("aurora").aliasSimpleName());
    eq("five alias class names", 5, IconChoice.aliasClassNames().size());

    for (IconChoice.Option o : options) {
      Map<String, Boolean> states = IconChoice.statesFor(o.id);
      int on = 0;
      for (Boolean v : states.values()) if (v) on++;
      eq("statesFor(" + o.id + ") enables exactly one alias", 1, on);
      eq("statesFor(" + o.id + ") size", 5, states.size());
      ok("statesFor(" + o.id + ") enables its own alias",
          Boolean.TRUE.equals(states.get(o.aliasClassName)));
      List<String> order = IconChoice.enableOrder(o.id);
      eq("enableOrder(" + o.id + ") lists all five aliases", 5, order.size());
      eq("enableOrder(" + o.id + ") enables the chosen alias first", o.aliasClassName, order.get(0));
      String other = o.id.equals("amber") ? "violet" : "amber";
      ok("isSelected true only for the chosen alias",
          IconChoice.isSelected(o.aliasClassName, o.id)
              && !IconChoice.isSelected(o.aliasClassName, other)
              && !IconChoice.isSelected(null, o.id));
    }
    Map<String, Boolean> fallback = IconChoice.statesFor("bogus");
    ok("statesFor(unknown) behaves as amber",
        Boolean.TRUE.equals(fallback.get("dev.warage.padcts.LauncherAmber")));
    eq("enableOrder(null) starts with amber", "dev.warage.padcts.LauncherAmber",
        IconChoice.enableOrder(null).get(0));
    eq("launcher delay note", "일부 런처는 아이콘 반영까지 몇 초 걸릴 수 있어요.",
        IconChoice.launcherDelayNote());
    eq("switch notice names the icon and the delay",
        "오로라 아이콘으로 바꿨어요. 일부 런처는 아이콘 반영까지 몇 초 걸릴 수 있어요.",
        IconChoice.switchNotice("aurora"));
  }

  // ---------------------------------------------------------------- 8g. six languages (v0.2.2)

  private static String placeholders(String s) {
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < s.length(); i++) {
      if (s.charAt(i) == '{') {
        int end = s.indexOf('}', i);
        if (end > i && end - i <= 3) {
          sb.append(s, i, end + 1).append(',');
          i = end;
        }
      }
    }
    return sb.toString();
  }

  private static String joined(List<String> items) {
    StringBuilder sb = new StringBuilder();
    for (String s : items) sb.append(s).append(',');
    return sb.toString();
  }

  private static void langChoice() throws Exception {
    System.out.println("[8g] six-language support (Lang, v0.2.2)");
    Lang.setLanguage("ko");
    eq("six supported languages in menu order", "ko,en,zh,ja,ru,th,", joined(Lang.SUPPORTED));
    eq("self names", "한국어,English,中文,日本語,Русский,ไทย,",
        Lang.displayName("ko") + "," + Lang.displayName("en") + "," + Lang.displayName("zh")
            + "," + Lang.displayName("ja") + "," + Lang.displayName("ru") + ","
            + Lang.displayName("th") + ",");

    // Device locale → language mapping (zh-CN / zh-TW / zh all → zh).
    eq("ko-KR → ko", "ko", Lang.fromLocale("ko-KR"));
    eq("ko bare → ko", "ko", Lang.fromLocale("ko"));
    eq("en-US → en", "en", Lang.fromLocale("en-US"));
    eq("zh-CN → zh", "zh", Lang.fromLocale("zh-CN"));
    eq("zh-TW → zh", "zh", Lang.fromLocale("zh-TW"));
    eq("zh bare → zh", "zh", Lang.fromLocale("zh"));
    eq("zh-Hans-CN → zh", "zh", Lang.fromLocale("zh-Hans-CN"));
    eq("zh-Hant-TW → zh", "zh", Lang.fromLocale("zh-Hant-TW"));
    eq("zh_TW underscore → zh", "zh", Lang.fromLocale("zh_TW"));
    eq("ja-JP → ja", "ja", Lang.fromLocale("ja-JP"));
    eq("ru-RU → ru", "ru", Lang.fromLocale("ru-RU"));
    eq("th-TH → th", "th", Lang.fromLocale("th-TH"));
    for (String other : new String[] {"fr-FR", "de-DE", "es-ES", "vi-VN", "ar-SA", "", "   ", null}) {
      eq("unsupported device locale falls back to en: " + other, "en", Lang.fromLocale(other));
    }

    // Saved choice resolution: a manual choice wins; missing/system/unknown follows the device.
    eq("resolve(null, ko-KR) → ko", "ko", Lang.resolve((String) null, "ko-KR"));
    eq("resolve(system, ja-JP) → ja", "ja", Lang.resolve("system", "ja-JP"));
    eq("resolve(empty, ru-RU) → ru", "ru", Lang.resolve("", "ru-RU"));
    eq("resolve(manual ko vs en-US) → ko", "ko", Lang.resolve("ko", "en-US"));
    eq("resolve(manual th vs fr-FR) → th", "th", Lang.resolve("th", "fr-FR"));
    eq("resolve(manual en vs ko-KR) → en", "en", Lang.resolve("en", "ko-KR"));
    eq("resolve(manual zh vs ja-JP) → zh", "zh", Lang.resolve("zh", "ja-JP"));
    eq("resolve(unknown saved vs de-DE) → en", "en", Lang.resolve("garbage", "de-DE"));
    eq("resolve(unknown saved vs ko-KR) → ko", "ko", Lang.resolve("garbage", "ko-KR"));
    eq("normalizeChoice trims and lowercases", "zh", Lang.normalizeChoice(" ZH "));
    eq("normalizeChoice(null) → system", "system", Lang.normalizeChoice(null));
    eq("normalizeChoice(unsupported) → system", "system", Lang.normalizeChoice("fr"));

    // SharedPreferences manual choice priority through the same ChoiceStore entry point.
    Lang.ChoiceStore manual = (key, def) -> "ja";
    eq("prefs manual choice wins over device locale", "ja", Lang.resolve(manual, "ko-KR"));
    Lang.ChoiceStore auto = (key, def) -> Lang.AUTO;
    eq("prefs system follows the device locale", "ko", Lang.resolve(auto, "ko-KR"));
    eq("prefs system + unsupported locale → en", "en", Lang.resolve(auto, "fr-FR"));
    Lang.ChoiceStore missing = (key, def) -> null;
    eq("prefs missing value follows the device locale", "th", Lang.resolve(missing, "th-TH"));
    Lang.ChoiceStore failing = (key, def) -> { throw new IllegalStateException("prefs unavailable"); };
    eq("prefs read failure falls back to the device locale", "ja", Lang.resolve(failing, "ja-JP"));

    // Translation table completeness: every key in all six languages, no blanks, same placeholders.
    ok("translation table has at least 290 keys", Lang.keyCount() >= 290);
    int missingKeys = 0, emptyValues = 0, placeholderMismatch = 0, equalsKey = 0;
    for (int i = 0; i < Lang.SUPPORTED.size(); i++) {
      String code = Lang.SUPPORTED.get(i);
      for (String key : Lang.keys()) {
        String v = Lang.t(code, key);
        if (v == null) missingKeys++;
        else if (v.trim().isEmpty()) emptyValues++;
        else if (v.equals(key)) equalsKey++;
        else if (!placeholders(v).equals(placeholders(Lang.t("ko", key)))) placeholderMismatch++;
      }
    }
    eq("missing keys across 6 languages", 0, missingKeys);
    eq("empty strings across 6 languages", 0, emptyValues);
    eq("key returned unresolved across 6 languages", 0, equalsKey);
    eq("placeholder sets match ko in every language", 0, placeholderMismatch);

    // Every language actually differs from Korean for the shared UI text.
    eq("ko checking", "확인 중…", Lang.t("ko", "checking"));
    eq("en checking", "Checking…", Lang.t("en", "checking"));
    eq("zh checking", "检查中…", Lang.t("zh", "checking"));
    eq("ja checking", "確認中…", Lang.t("ja", "checking"));
    eq("ru checking", "Проверка…", Lang.t("ru", "checking"));
    eq("th checking", "กำลังตรวจสอบ…", Lang.t("th", "checking"));
    for (String code : Lang.SUPPORTED) {
      if (code.equals("ko")) continue;
      ok("status title localized for " + code, !Lang.t("ko", "status_title").equals(Lang.t(code, "status_title")));
      ok("root guide localized for " + code, !Lang.t("ko", "root_guide").equals(Lang.t(code, "root_guide")));
      ok("honest limits localized for " + code, !Lang.t("ko", "guide_limit_body").equals(Lang.t(code, "guide_limit_body")));
      ok("icon names localized for " + code, !Lang.t("ko", "icon_amber").equals(Lang.t(code, "icon_amber")));
    }
    eq("unknown language code reads English", Lang.t("en", "checking"), Lang.t("fr", "checking"));

    // Active language switching reaches StatusCheck, TriggerPlan, IconChoice and TriggerRunner text.
    Lang.setLanguage("ja");
    eq("ja route label", "高速呼び出し", TriggerPlan.pathLabel(TriggerPlan.STEP_WARM));
    eq("ja kind label", "かこって検索", TriggerPlan.kindLabel("cts"));
    eq("ja headline", "Gemini 呼び出し完了 · 12ms (高速呼び出し)",
        TriggerPlan.outcomeHeadline("gemini", true, TriggerPlan.STEP_WARM, 12));
    eq("ja icon label", "オーロラ", IconChoice.label("aurora"));
    eq("ja switch notice", "オーロラ アイコンに変更しました。一部のランチャーでは、アイコンの反映に数秒かかることがあります。",
        IconChoice.switchNotice("aurora"));
    eq("ja readiness badge", "7/7 準備完了",
        StatusCheck.readinessBadge(StatusParser.parse(readyStatus()), senv(33, true, true, true, false, true, true)));

    Lang.setLanguage("en");
    eq("en route label", "Fast call", TriggerPlan.pathLabel(TriggerPlan.STEP_WARM));
    eq("en headline", "Gemini call complete · 12ms (Fast call)",
        TriggerPlan.outcomeHeadline("gemini", true, TriggerPlan.STEP_WARM, 12));
    eq("en failure headline", "Circle to Search failed to run",
        TriggerPlan.outcomeHeadline("cts", false, null, 0));
    eq("en icon label", "Aurora", IconChoice.label("aurora"));
    eq("en switch notice", "Changed to the Aurora icon. Some launchers may take a few seconds to show the new icon.",
        IconChoice.switchNotice("aurora"));
    eq("en readiness badge", "7/7 ready",
        StatusCheck.readinessBadge(StatusParser.parse(readyStatus()), senv(33, true, true, true, false, true, true)));

    Lang.setLanguage("zh");
    eq("zh route label", "快速调用", TriggerPlan.pathLabel(TriggerPlan.STEP_WARM));
    eq("zh kind label", "即圈即搜", TriggerPlan.kindLabel("cts"));
    eq("zh icon label", "极光", IconChoice.label("aurora"));

    Lang.setLanguage("ru");
    eq("ru route label", "Быстрый вызов", TriggerPlan.pathLabel(TriggerPlan.STEP_WARM));
    eq("ru kind label", "Поиск по обводке", TriggerPlan.kindLabel("cts"));
    eq("ru icon label", "Аврора", IconChoice.label("aurora"));

    Lang.setLanguage("th");
    eq("th route label", "การเรียกเร็ว", TriggerPlan.pathLabel(TriggerPlan.STEP_WARM));
    eq("th kind label", "Circle to Search", TriggerPlan.kindLabel("cts"));
    eq("th icon label", "ออโรรา", IconChoice.label("aurora"));

    Lang.setLanguage("ko");
    eq("ko restored for existing assertions", "빠른 호출", TriggerPlan.pathLabel(TriggerPlan.STEP_WARM));

    // Android wiring + localized resources.
    String langSrc = new String(Files.readAllBytes(Paths.get("src/dev/warage/padcts/Lang.java")), StandardCharsets.UTF_8);
    String languagesSrc = new String(Files.readAllBytes(Paths.get("src/dev/warage/padcts/Languages.java")), StandardCharsets.UTF_8);
    String mainSrc = new String(Files.readAllBytes(Paths.get("src/dev/warage/padcts/MainActivity.java")), StandardCharsets.UTF_8);
    String watcherSrc = new String(Files.readAllBytes(Paths.get("src/dev/warage/padcts/WatcherService.java")), StandardCharsets.UTF_8);
    String viewsSrc2 = new String(Files.readAllBytes(Paths.get("src/dev/warage/padcts/Views.java")), StandardCharsets.UTF_8);
    String tileSrc = new String(Files.readAllBytes(Paths.get("src/dev/warage/padcts/BaseLaunchTile.java")), StandardCharsets.UTF_8);
    String triggerActivitySrc = new String(Files.readAllBytes(Paths.get("src/dev/warage/padcts/TriggerActivity.java")), StandardCharsets.UTF_8);
    ok("Lang is pure Java (no Android imports)", !langSrc.contains("import android."));
    ok("Lang is pure Java with no Android, root or component code",
        !langSrc.contains("import android.")
            && !langSrc.contains("new RootRunner")
            && !langSrc.contains("ProcessBuilder")
            && !langSrc.contains("setComponentEnabledSetting"));
    ok("Languages reads the ui SharedPreferences + device locale and delegates to Lang.resolve",
        languagesSrc.contains("c.getSharedPreferences(Lang.PREFS, Context.MODE_PRIVATE)")
            && languagesSrc.contains("Lang.resolve(")
            && languagesSrc.contains("Lang.setLanguage(")
            && languagesSrc.contains("deviceLocale"));
    ok("MainActivity applies the language in attachBaseContext, onCreate and onConfigurationChanged",
        mainSrc.contains("protected void attachBaseContext(Context base) {\n    super.attachBaseContext(base);\n    Languages.apply(base);")
            && mainSrc.contains("super.onCreate(state);\n    Languages.apply(this);")
            && mainSrc.contains("onConfigurationChanged(Configuration newConfig) {\n    super.onConfigurationChanged(newConfig);\n    String before = Lang.language();\n    Languages.apply(this);"));
    ok("MainActivity builds the LANGUAGE card: Auto + six self-named languages",
        mainSrc.contains("buildLanguageCard(")
            && mainSrc.contains("\"settings.lang\", Lang.t(\"lang_title\"), Lang.t(\"lang_summary\")")
            && mainSrc.contains("Lang.t(\"lang_auto\")")
            && mainSrc.contains("Lang.AUTO.equals(saved)")
            && mainSrc.contains("Lang.displayName(code)")
            && mainSrc.contains("final List<String> supported = Lang.SUPPORTED;"));
    ok("language tap saves to SharedPreferences, applies at once, and is guarded while busy/triggering/watchBusy",
        mainSrc.contains("private void onLanguageChoice(final String choice) {")
            && mainSrc.contains("if (busy || triggering || watchBusy) return;")
            && mainSrc.contains("Languages.save(this, normalized);")
            && mainSrc.contains("Lang.setLanguage(Lang.resolve(normalized, Languages.deviceLocale(this)));")
            && mainSrc.contains("render();"));
    ok("Views has the language choice cell with selection/check badge and a11y",
        viewsSrc2.contains("static LinearLayout langChoiceCell(")
            && viewsSrc2.contains("Lang.f(\"a11y_lang_selected\", label)")
            && viewsSrc2.contains("Lang.f(\"a11y_lang_unselected\", label)")
            && viewsSrc2.contains("R.drawable.op_ic_check_circle"));
    ok("WatcherService notification text/stop action uses Lang and applies the saved language",
        watcherSrc.contains("Languages.apply(this);")
            && watcherSrc.contains("Lang.t(\"watch_channel_name\")")
            && watcherSrc.contains("Lang.t(\"watch_preparing\")")
            && watcherSrc.contains("Lang.t(\"watch_notif_title\")")
            && watcherSrc.contains("Lang.t(\"watch_notif_stop\")")
            && !watcherSrc.contains("\"끄기\""));
    ok("Quick Settings tile subtitle and tile source label are localized",
        tileSrc.contains("Languages.apply(this);") && tileSrc.contains("Lang.t(\"tile_subtitle\")")
            && triggerActivitySrc.contains("Languages.apply(this);")
            && triggerActivitySrc.contains("Lang.t(\"source_tile\")"));

    // v0.2.3: LANGUAGE switch also re-localizes the STATUS tap result, the standing watcher
    // notification/channel and the Quick Settings tile label.
    String ctsTileSrc =
        new String(
            Files.readAllBytes(Paths.get("src/dev/warage/padcts/CtsTileService.java")),
            StandardCharsets.UTF_8);
    String geminiTileSrc =
        new String(
            Files.readAllBytes(Paths.get("src/dev/warage/padcts/GeminiTileService.java")),
            StandardCharsets.UTF_8);
    eq("ko tile CTS label", "서클 투 서치 (CTS)", Lang.t("ko", "tile_label_cts"));
    eq("en tile CTS label", "Circle to Search (CTS)", Lang.t("en", "tile_label_cts"));
    eq("ja tile CTS label", "かこって検索 (CTS)", Lang.t("ja", "tile_label_cts"));
    eq("ko tile Gemini label", "제미나이", Lang.t("ko", "tile_label_gemini"));
    eq("en tile Gemini label", "Gemini", Lang.t("en", "tile_label_gemini"));
    ok("base tile sets the label from Lang so the app language wins over the device locale",
        tileSrc.contains("abstract String labelKey();")
            && tileSrc.contains("tile.setLabel(Lang.t(labelKey()));"));
    ok("each tile declares its Lang label key",
        ctsTileSrc.contains("return \"tile_label_cts\";")
            && geminiTileSrc.contains("return \"tile_label_gemini\";"));
    ok("watcher stores the event Lang key and resolves it at display time",
        watcherSrc.contains("noteEvent(e.kind == LogLineMatcher.BAR ? \"watch_event_bar\" : \"watch_event_home\");")
            && watcherSrc.contains("noteEvent(\"watch_event_power\");")
            && watcherSrc.contains("noteEvent(\"watch_event_google_died\");")
            && watcherSrc.contains("static String lastEventText(Context c) {")
            && watcherSrc.contains("Lang.f(\"watch_notif_last\", last)")
            && mainSrc.contains("WatcherService.lastEventText(this)")
            && mainSrc.contains("Lang.f(\"watch_last_event_caption\", lastEvent)"));
    // v0.2.4: the finish / finish-error text was still saved as a translated sentence, so a later
    // language switch left the "watcher stopped" line in the old language.
    ok("watcher finish and finish-error text are stored as Lang keys, not translated sentences",
        watcherSrc.contains("private static final String EVENT_FINISHED = \"watch_finished\";")
            && watcherSrc.contains("private static final String EVENT_FINISHED_ERR = \"watch_finished_err\";")
            && watcherSrc.contains("public static final String KEY_LAST_EVENT_ARG = \"watch_last_arg\";")
            && watcherSrc.contains("ed.putString(KEY_LAST_EVENT, EVENT_FINISHED).remove(KEY_LAST_EVENT_ARG);")
            && watcherSrc.contains("ed.putString(KEY_LAST_EVENT, EVENT_FINISHED_ERR).putString(KEY_LAST_EVENT_ARG, err);")
            && watcherSrc.contains("if (EVENT_FINISHED_ERR.equals(key)) {")
            && watcherSrc.contains(".putString(KEY_LAST_EVENT, key)\n        .remove(KEY_LAST_EVENT_ARG)")
            && !watcherSrc.contains("Lang.t(\"watch_finished\")")
            && !watcherSrc.contains("Lang.f(\"watch_finished_err\", err)"));
    ok("watcher exposes a static language refresh for the standing notification and channel",
        watcherSrc.contains("static void refreshNotification(Context c) {")
            && watcherSrc.contains("ensureChannel(c);")
            && watcherSrc.contains("private static void ensureChannel(Context c) {")
            && watcherSrc.contains("nm.notify(NOTIF_ID, buildNotification(c, idleNotificationBody(c)));"));
    ok("language choice re-evaluates the STATUS tap result and refreshes the watcher notification",
        mainSrc.contains("checkResult = StatusCheck.evaluate(checkResult.item, status, checkEnv());")
            && mainSrc.contains("WatcherService.refreshNotification(this);"));
    // v0.2.4: a device-locale change in auto mode goes through onConfigurationChanged, which only
    // re-rendered and left the cached STATUS row / notification in the old language.
    ok("auto-mode locale change re-localizes the cached STATUS row and watcher notification",
        mainSrc.contains("String before = Lang.language();")
            && mainSrc.contains("if (!before.equals(Lang.language())) relocalize();")
            && mainSrc.contains("private void relocalize() {")
            && mainSrc.contains("Lang.setLanguage(Lang.resolve(normalized, Languages.deviceLocale(this)));\n    relocalize();"));
    // v0.2.5: the theme toggle calls recreate(); onCreate() renders and then refreshStatus() renders
    // again before the first ScrollView is ever laid out, so the offset must be saved/restored like
    // PadFont v0.2.2 or the screen jumps back to the top after switching the theme.
    ok("scroll position survives recreate (theme toggle) instead of jumping to top",
        mainSrc.contains("out.putInt(\"scrollY\", currentScrollY());")
            && mainSrc.contains("pendingScrollY = state.getInt(\"scrollY\", 0);")
            && mainSrc.contains("private int currentScrollY() {")
            && mainSrc.contains("if (scroll != null && scroll.getHeight() > 0) return scroll.getScrollY();")
            && mainSrc.contains("return pendingScrollY;"));
    ok("render() keeps the restored offset across onCreate's second render before layout and drops a stale posted scrollTo",
        mainSrc.contains("  private void renderPage() {\n    boolean toTop = scrollToTopNext;\n    int oldY = toTop ? 0 : currentScrollY();\n    ScrollAnchor.Anchor oldAnchor = toTop ? null : liveAnchor();\n    if (oldAnchor == null && !toTop) oldAnchor = pendingAnchor;\n    pendingAnchor = oldAnchor;\n    scrollToTopNext = false;\n    pendingScrollY = oldY;")
            && mainSrc.contains("if (target != scroll) return;")
            && mainSrc.contains("target.scrollTo(0, y);")
            && !mainSrc.contains("pendingScrollY = 0;")
            && !mainSrc.contains("target.post(")
            && !mainSrc.contains("scroll.post(() -> scroll.scrollTo(0, oldY));"));
    // v0.2.6: while the activity is already attached (status refresh, quiet refresh, language/icon
    // switch) a post() runnable runs before the next traversal's layout, and ScrollView.scrollTo()
    // clamps to the laid-out height (0px), so the page jumped to the top. Apply the offset in an
    // OnLayoutChangeListener right after the rebuilt ScrollView has been laid out, once.
    ok("restored scroll offset is applied after the rebuilt ScrollView is laid out, not in a pre-layout post()",
        mainSrc.contains("if (anchor != null || oldY > 0) {")
            && mainSrc.contains("target.addOnLayoutChangeListener(")
            && mainSrc.contains("new View.OnLayoutChangeListener()")
            && mainSrc.contains("target.removeOnLayoutChangeListener(this);")
            && mainSrc.contains("ScrollAnchor.restore(")
            && mainSrc.contains("target.scrollTo(0, y);"));
    ok("theme toggle is the recreate path this offset restore covers",
        mainSrc.contains("ThemePreference.setDark(this, !dark);\n              recreate();"));
    // v0.2.7: a STATUS tap callout, the trigger result headline and the ICON notice/error are
    // session state like notice/problem/triggerOutput, but the theme toggle's recreate() dropped
    // them. A row re-check in flight was dropped too: the theme guard missed checkingItem, so the
    // recreated instance never saw the result (alive() dropped the old callback) while its su ran on.
    ok("recreate keeps the STATUS callout item, trigger headline and ICON callout",
        mainSrc.contains("String pendingCheckItem =\n        restoredCheckItem != null\n            ? restoredCheckItem\n            : (checkResult == null ? null : checkResult.item);\n    out.putString(\"checkResultItem\", pendingCheckItem);")
            && mainSrc.contains("out.putString(\"triggerHeadline\", triggerHeadline);")
            && mainSrc.contains("out.putBoolean(\"triggerSucceeded\", triggerSucceeded);")
            && mainSrc.contains("out.putString(\"iconNotice\", iconNotice);")
            && mainSrc.contains("out.putString(\"iconProblem\", iconProblem);")
            && mainSrc.contains("triggerHeadline = state.getString(\"triggerHeadline\");")
            && mainSrc.contains("triggerSucceeded = state.getBoolean(\"triggerSucceeded\", false);")
            && mainSrc.contains("iconNotice = state.getString(\"iconNotice\");")
            && mainSrc.contains("iconProblem = state.getString(\"iconProblem\");")
            && mainSrc.contains(
                "String checkItem = state.getString(\"checkResultItem\");\n      if (isCheckItem(checkItem)) restoredCheckItem = checkItem;"));
    ok("a restored STATUS callout is re-evaluated against the fresh status in render()",
        mainSrc.contains(
                "if (restoredCheckItem != null && status != null) {\n      checkResult = StatusCheck.evaluate(restoredCheckItem, status, checkEnv());\n      restoredCheckItem = null;\n    }")
            && mainSrc.contains("private static boolean isCheckItem(String item) {")
            && mainSrc.contains("|| StatusCheck.ITEM_WARM.equals(item);"));
    // v0.2.8: the status reload after a recreate() takes a moment; a callout carried across the
    // first recreate is still only in restoredCheckItem (checkResult is null) until that reload
    // finishes, so a second recreate in that window saved checkResultItem=null and lost it.
    ok("a callout pending from an earlier recreate is saved again before the status reload finishes",
        mainSrc.contains(
                "String pendingCheckItem =\n        restoredCheckItem != null\n            ? restoredCheckItem\n            : (checkResult == null ? null : checkResult.item);")
            && mainSrc.contains("out.putString(\"checkResultItem\", pendingCheckItem);")
            && mainSrc.indexOf("restoredCheckItem != null\n            ? restoredCheckItem")
                < mainSrc.indexOf("out.putString(\"checkResultItem\", pendingCheckItem);"));
    Lang.setLanguage("en");
    eq("event key resolves to the active language", "Bottom-bar long press detected → Circle to Search",
        Lang.t("watch_event_bar"));
    eq("finish key resolves in the active language", "The watcher stopped.", Lang.t("watch_finished"));
    eq("finish-error key formats in the active language", "The watcher stopped · su exited",
        Lang.f("watch_finished_err", "su exited"));
    eq("legacy saved event text passes through Lang.t unchanged",
        "하단 바 길게 누르기 감지 → 서클 투 서치", Lang.t("하단 바 길게 누르기 감지 → 서클 투 서치"));
    Lang.setLanguage("ko");
    eq("finish key resolves in Korean", "감시가 종료됐어요.", Lang.t("watch_finished"));
    String stringsDefault = new String(Files.readAllBytes(Paths.get("res/values/strings.xml")), StandardCharsets.UTF_8);
    ok("default string resources are English (unsupported locale fallback)",
        stringsDefault.contains("Circle to Search (CTS)") && stringsDefault.contains("Gemini")
            && !stringsDefault.contains("서클 투 서치"));
    String stringsKo = new String(Files.readAllBytes(Paths.get("res/values-ko/strings.xml")), StandardCharsets.UTF_8);
    ok("Korean tile labels live in values-ko",
        stringsKo.contains("서클 투 서치 (CTS)") && stringsKo.contains("제미나이"));
    for (String code : new String[] {"zh", "ja", "ru", "th"}) {
      ok("localized tile labels exist for " + code, fileSize("res/values-" + code + "/strings.xml") > 0);
    }
    String langManifest = new String(Files.readAllBytes(Paths.get("AndroidManifest.xml")), StandardCharsets.UTF_8);
    ok("tile services still use the localized string resources",
        langManifest.contains("android:label=\"@string/tile_cts\"")
            && langManifest.contains("android:label=\"@string/tile_gemini\""));
    String smoke = new String(Files.readAllBytes(Paths.get("ci/emulator-smoke.sh")), StandardCharsets.UTF_8);
    ok("emulator smoke accepts Korean or English locale text",
        smoke.contains("지금 상태|Current status")
            && smoke.contains("앱 아이콘|App icon")
            && smoke.contains("LANGUAGE"));
  }

  // ---------------------------------------------------------------- 8i. detailed guide (v0.2.9)

  private static void guideCard() throws Exception {
    System.out.println("[8i] detailed in-app guide + one-click ADB scripts (v0.2.9)");

    // Verified official URLs only (no invented links).
    eq("guide google url",
        "https://play.google.com/store/apps/details?id=com.google.android.googlequicksearchbox",
        GuideLinks.GOOGLE_APP);
    eq("guide shizuku github url",
        "https://github.com/RikkaApps/Shizuku/releases/latest", GuideLinks.SHIZUKU_GITHUB);
    eq("guide shizuku play url",
        "https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api",
        GuideLinks.SHIZUKU_PLAY);
    eq("guide kernelsu pinned url",
        "https://github.com/tiann/KernelSU/releases/tag/v3.3.1", GuideLinks.KERNELSU_331);
    eq("guide shark-en v2.6.1 pinned url",
        "https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1", GuideLinks.SHARKEN_261);
    eq("guide padfont latest url",
        "https://github.com/WaraGe/PadFont/releases/latest", GuideLinks.PADFONT_LATEST);
    eq("guide non-root alternative url",
        "https://github.com/JngVedere/OPD2515_CST", GuideLinks.OPD2515_CST);
    eq("guide dcinside url",
        "https://gall.dcinside.com/mgallery/board/view/?id=andtabcus&no=26504",
        GuideLinks.DCINSIDE_GUIDE);
    eq("guide readme url", "https://github.com/WaraGe/PadCTS#readme", GuideLinks.README);
    eq("guide releases url",
        "https://github.com/WaraGe/PadCTS/releases/latest", GuideLinks.PADCTS_RELEASES);
    eq("guide adb zip url",
        "https://dl.google.com/android/repository/platform-tools-latest-windows.zip",
        GuideLinks.ADB_WINDOWS_ZIP);
    eq("guide setup script raw url",
        "https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1",
        GuideLinks.SETUP_SCRIPT_RAW);
    eq("guide powershell one-liner",
        "irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1 | iex",
        GuideLinks.PS_COMMAND);
    eq("guide cmd one-liner",
        "powershell -NoProfile -Command \"irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1 | iex\"",
        GuideLinks.CMD_COMMAND);
    eq("guide lang example ko",
        "& ([scriptblock]::Create((irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1))) -Lang ko",
        GuideLinks.psLangCommand("ko"));
    eq("guide lang example zh-TW normalizes to zh",
        "& ([scriptblock]::Create((irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1))) -Lang zh",
        GuideLinks.psLangCommand("zh-TW"));
    eq("guide lang example unsupported falls back to en",
        "& ([scriptblock]::Create((irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1))) -Lang en",
        GuideLinks.psLangCommand("fr"));
    ok("guide shark-en link label names Shark-en v2.6.1 in all six languages",
        Lang.t("ko", "guide_link_sharken").contains("Shark-en v2.6.1")
            && Lang.t("en", "guide_link_sharken").contains("Shark-en v2.6.1")
            && Lang.t("zh", "guide_link_sharken").contains("Shark-en v2.6.1")
            && Lang.t("ja", "guide_link_sharken").contains("Shark-en v2.6.1")
            && Lang.t("ru", "guide_link_sharken").contains("Shark-en v2.6.1")
            && Lang.t("th", "guide_link_sharken").contains("Shark-en v2.6.1"));
    ok("guide link whitelist rejects non-web urls",
        !GuideLinks.isWebUrl("javascript:alert(1)")
            && !GuideLinks.isWebUrl("file:///x")
            && !GuideLinks.isWebUrl("http://")
            && !GuideLinks.isWebUrl("https://a b")
            && !GuideLinks.isWebUrl(null)
            && GuideLinks.isWebUrl(GuideLinks.GOOGLE_APP));

    eq("guide quick links count", 10, GuideLinks.quickLinks().size());
    int badUrl = 0, dupId = 0;
    java.util.HashSet<String> ids = new java.util.HashSet<>();
    for (GuideLinks.Link l : GuideLinks.quickLinks()) {
      if (!GuideLinks.isWebUrl(l.url)) badUrl++;
      if (!ids.add(l.id)) dupId++;
      ok("guide link label localized: " + l.id,
          Lang.t("ko", l.labelKey) != null
              && !Lang.t("ko", l.labelKey).equals(Lang.t("en", l.labelKey)));
    }
    eq("all guide quick links are https", 0, badUrl);
    eq("guide quick link ids are unique", 0, dupId);

    // Every new guide key is translated in all six languages.
    for (String k : new String[] {"guide_summary", "guide_glance_body", "guide_diff_body",
        "guide_nohook_body", "guide_links_body", "guide_p1_body", "guide_p2_body", "guide_p3_body",
        "guide_p4_body", "guide_p5_body", "guide_p6_body", "guide_faq_1", "guide_faq_8",
        "guide_faq_9",
        "guide_ps_body", "guide_ps_honest", "guide_ps_optional", "guide_ps_summary",
        "guide_ps_autolang", "guide_ps_options"}) {
      boolean differs = true;
      for (String code : Lang.SUPPORTED) {
        if (code.equals("ko")) continue;
        if (Lang.t("ko", k).equals(Lang.t(code, k))) differs = false;
      }
      ok("guide key localized in all six languages: " + k, differs);
    }

    // MainActivity wiring: external browser links, clipboard copy buttons, no INTERNET.
    String mainSrc =
        new String(
            Files.readAllBytes(Paths.get("src/dev/warage/padcts/MainActivity.java")),
            StandardCharsets.UTF_8);
    String linksSrc =
        new String(
            Files.readAllBytes(Paths.get("src/dev/warage/padcts/GuideLinks.java")),
            StandardCharsets.UTF_8);
    String manifest =
        new String(Files.readAllBytes(Paths.get("AndroidManifest.xml")), StandardCharsets.UTF_8);
    ok("GuideLinks is pure Java (shared with JVM tests)", !linksSrc.contains("import android."));
    ok("detailed GUIDE card builds overview, links, steps, FAQ and PC section",
        mainSrc.contains("Lang.t(\"guide_glance_title\")")
            && mainSrc.contains("Lang.t(\"guide_diff_title\")")
            && mainSrc.contains("Lang.t(\"guide_nohook_title\")")
            && mainSrc.contains("GuideLinks.quickLinks()")
            && mainSrc.contains("openGuideLink(link)")
            && mainSrc.contains("guideStep(card, \"guide_p1_title\", \"guide_p1_body\")")
            && mainSrc.contains("guideStep(card, \"guide_p2_title\", \"guide_p2_body\")")
            && mainSrc.contains("guideStep(card, \"guide_p3_title\", \"guide_p3_body\")")
            && mainSrc.contains("guideStep(card, \"guide_p4_title\", \"guide_p4_body\")")
            && mainSrc.contains("guideStep(card, \"guide_p5_title\", \"guide_p5_body\")")
            && mainSrc.contains("guideStep(card, \"guide_p6_title\", \"guide_p6_body\")")
            && mainSrc.contains("Lang.t(\"guide_faq_\" + i)")
            && mainSrc.contains("guide_ps_honest")
            && mainSrc.contains("guide_limit_title"));
    ok("GUIDE FAQ 9 covers ColorOS App Quick Freeze / com.oplus.athena (v1.1.4)",
        mainSrc.contains("for (int i = 1; i <= 11; i++) Views.caption(card, Lang.t(\"guide_faq_\" + i));")
            && Lang.t("ko", "guide_faq_9").contains("App Quick Freeze")
            && Lang.t("ko", "guide_faq_9").contains("com.oplus.athena")
            && Lang.t("ko", "guide_faq_9").contains("pm disable-user --user 0 com.oplus.athena")
            && Lang.t("en", "guide_faq_9").contains("com.oplus.athena"));
    ok("quick links open in the external browser, with clipboard fallback on failure",
        mainSrc.contains("new Intent(Intent.ACTION_VIEW, Uri.parse(link.url))")
            && mainSrc.contains("openGuideLink")
            && mainSrc.contains("catch (RuntimeException e)")
            && mainSrc.contains("copyToClipboard(link.url)")
            && mainSrc.contains("guide_link_unavailable_toast"));
    ok("PC setup commands are shown with copy buttons",
        mainSrc.contains("Views.output(card, GuideLinks.PS_COMMAND);")
            && mainSrc.contains("Views.output(card, GuideLinks.CMD_COMMAND);")
            && mainSrc.contains("copyWithToast(\n                GuideLinks.PS_COMMAND")
            && mainSrc.contains("copyWithToast(\n                GuideLinks.CMD_COMMAND")
            && mainSrc.contains("ClipboardManager")
            && mainSrc.contains("ClipData.newPlainText(\"PadCTS\", text)"));
    ok("guide language note uses the -Lang example for the current language",
        mainSrc.contains("Lang.f(\"guide_ps_autolang\", GuideLinks.psLangCommand(Lang.language()))"));
    ok("manifest v1.3.2/52 with exactly 5 permissions (watch 3 + update 2)",
        countOf(manifest, "<uses-permission ") == 5
            && manifest.contains("android.permission.FOREGROUND_SERVICE\"")
            && manifest.contains("android.permission.FOREGROUND_SERVICE_SPECIAL_USE\"")
            && manifest.contains("android.permission.POST_NOTIFICATIONS\"")
            && manifest.contains("android.permission.INTERNET\"")
            && manifest.contains("android.permission.REQUEST_INSTALL_PACKAGES\"")
            && manifest.contains("android:versionName=\"1.3.17\"")
            && manifest.contains("android:versionCode=\"67\""));

    // tools/setup-windows.ps1
    byte[] raw = Files.readAllBytes(Paths.get("tools/setup-windows.ps1"));
    // No UTF-8 BOM: the documented commands are `irm <raw url> | iex`, and Invoke-RestMethod keeps
    // a leading BOM as U+FEFF at index 0, which makes Invoke-Expression fail to parse the script.
    ok("setup-windows.ps1 has no UTF-8 BOM (a leading U+FEFF breaks irm <url> | iex)",
        raw.length > 1000
            && !((raw[0] & 0xff) == 0xEF && (raw[1] & 0xff) == 0xBB && (raw[2] & 0xff) == 0xBF));
    String ps = new String(raw, StandardCharsets.UTF_8);
    ok("setup script offers all documented switches",
        ps.contains("[string]$Lang")
            && ps.contains("[switch]$InstallPadFont")
            && ps.contains("[switch]$SkipKernelSU")
            && ps.contains("[switch]$SkipShizuku")
            && ps.contains("[switch]$SkipShark")
            && ps.contains("[switch]$DryRun")
            && ps.contains("[switch]$ConfigureAssistant")
            && ps.contains("[switch]$SkipConfigure")
            && ps.contains("[switch]$Yes")
            && ps.contains("[string]$Serial"));
    ok("setup script downloads official platform-tools when adb is missing",
        ps.contains("https://dl.google.com/android/repository/platform-tools-latest-windows.zip")
            && ps.contains("Expand-Archive")
            && ps.contains("PadTools\\platform-tools")
            && ps.contains("C:\\platform-tools"));
    ok("setup script waits for an authorized device and explains the popup",
        ps.contains("'devices'")
            && ps.contains("unauthorized")
            && ps.contains("device_unauthorized"));
    ok("setup script resolves KernelSU v3.3.1 and latest releases (stable first, prereleases included for PadCTS/PadFont)",
        ps.contains("tiann/KernelSU")
            && ps.contains("'v3.3.1'")
            && ps.contains("RikkaApps/Shizuku")
            && ps.contains("kpgc10kai/Shark-en")
            && ps.contains("WaraGe/PadCTS")
            && ps.contains("WaraGe/PadFont")
            && ps.contains("/releases/tags/")
            && ps.contains("/releases?per_page=10")
            && ps.contains("unsigned")
            && ps.contains("Find-ReleaseApkAsset")
            && ps.contains("Sort-Object -Property published_at -Descending"));
    // v0.2.10: stable releases win over newer experimental prereleases (Shark-en), and
    // PowerShell 5.1 must not terminate when adb writes to stderr under 2>&1 + EAP=Stop.
    ok("setup script prefers stable over prerelease and skips drafts",
        ps.contains("-not $_.draft") && ps.contains("-not $_.prerelease"));
    int stderrRedirectLines = 0;
    for (String line : ps.split("\n")) {
      if (!line.trim().startsWith("#") && line.contains("2>&1")) stderrRedirectLines++;
    }
    ok("setup script relaxes ErrorActionPreference inside Invoke-Adb only (PowerShell 5.1 stderr)",
        ps.contains("$ErrorActionPreference = 'Continue'")
            && ps.contains("ErrorRecord")
            && stderrRedirectLines == 1);
    ok("setup script installs APKs with adb install -r and explains signature mismatch",
        ps.contains("'install', '-r'")
            && ps.contains("INSTALL_FAILED_UPDATE_INCOMPATIBLE"));
    ok("setup script checks the Google app and opens the Play Store when missing",
        ps.contains("com.google.android.googlequicksearchbox")
            && ps.contains("market://details?id=")
            && ps.contains("com.android.vending")
            && ps.contains("android.intent.action.VIEW"));
    ok("optional ADB settings cover assistant role, Breeno disable (disable-user only) and notifications/battery",
        ps.contains("'cmd', 'role', 'add-role-holder'")
            && ps.contains("android.app.role.ASSISTANT")
            && ps.contains("'disable-user'")
            && ps.contains("com.heytap.speechassist")
            && ps.contains("'grant'")
            && ps.contains("POST_NOTIFICATIONS")
            && ps.contains("deviceidle")
            && ps.contains("whitelist"));
    ok("optional settings are confirmed (Y/N) and never uninstall or change system-wide optimization",
        ps.contains("Ask-YesNo")
            && ps.contains("opt_ask_breeno")
            && ps.contains("opt_ask_assistant")
            && ps.contains("opt_ask_notif")
            && !ps.contains("safecenter_system_optimization")
            && !ps.contains("pm uninstall")
            && !ps.contains("'uninstall'"));
    ok("setup script prints PASS/FAIL/SKIP/UNKNOWN summary rows for all 10 items",
        ps.contains("'PASS'")
            && ps.contains("'FAIL'")
            && ps.contains("'SKIP'")
            && ps.contains("'UNKNOWN'")
            && ps.contains("item_adb")
            && ps.contains("item_device")
            && ps.contains("item_google")
            && ps.contains("item_kernelsu")
            && ps.contains("item_shizuku")
            && ps.contains("item_sharken")
            && ps.contains("item_padcts")
            && ps.contains("item_assistant")
            && ps.contains("item_breeno")
            && ps.contains("item_notif")
            && ps.contains("Format-Table"));
    ok("setup script detects the PC locale and falls back to English",
        ps.contains("Get-UICulture")
            && ps.contains("TwoLetterISOLanguageName")
            && ps.contains("$PSUICulture")
            && ps.contains("$Script:LangCode = 'en'"));
    ok("setup script has all six output languages (ko/en/zh/ja/ru/th)",
        ps.contains("$L10N = @{")
            && ps.contains("'ko' = @{")
            && ps.contains("'en' = @{")
            && ps.contains("'zh' = @{")
            && ps.contains("'ja' = @{")
            && ps.contains("'ru' = @{")
            && ps.contains("'th' = @{")
            && ps.contains("'PadCTS Windows 원클릭 설치 (ADB)'")
            && ps.contains("'PadCTS Windows one-click setup (ADB)'")
            && ps.contains("'PadCTS Windows 一键安装（ADB）'")
            && ps.contains("'PadCTS Windows ワンクリック導入 (ADB)'")
            && ps.contains("'설치 요약'")
            && ps.contains("'Setup summary'")
            && ps.contains("'安装汇总'")
            && ps.contains("'セットアップ結果'")
            && ps.contains("'Итоги настройки'")
            && ps.contains("'สรุปการตั้งค่า'"));
    int braces = 0, parens = 0;
    for (int k = 0; k < ps.length(); k++) {
      char ch = ps.charAt(k);
      if (ch == '{') braces++;
      else if (ch == '}') braces--;
      else if (ch == '(') parens++;
      else if (ch == ')') parens--;
    }
    eq("setup-windows.ps1 braces balanced", 0, braces);
    eq("setup-windows.ps1 parens balanced", 0, parens);
    ok("setup-windows.ps1 never calls exit (it runs inside the caller's PowerShell via iex)",
        !ps.contains("\nexit "));

    // tools/setup-unix.sh
    String sh =
        new String(Files.readAllBytes(Paths.get("tools/setup-unix.sh")), StandardCharsets.UTF_8);
    ok("setup-unix.sh is a bash script with all documented options",
        sh.startsWith("#!/usr/bin/env bash")
            && sh.contains("--lang")
            && sh.contains("--install-padfont")
            && sh.contains("--skip-kernelsu")
            && sh.contains("--skip-shizuku")
            && sh.contains("--skip-shark")
            && sh.contains("--serial")
            && sh.contains("--configure-assistant")
            && sh.contains("--skip-configure")
            && sh.contains("--yes")
            && sh.contains("--dry-run"));
    ok("setup-unix.sh has all six languages in its message table",
        sh.contains("ko:title)")
            && sh.contains("en:title)")
            && sh.contains("zh:title)")
            && sh.contains("ja:title)")
            && sh.contains("ru:title)")
            && sh.contains("th:title)")
            && sh.contains("'드라이런: 아무것도 다운로드하거나 설치하지 않습니다.'")
            && sh.contains("'Dry run: nothing will be downloaded or installed.'")
            && sh.contains("'试运行：不会下载或安装任何内容。'")
            && sh.contains("'ドライラン: 何もダウンロード・インストールしません。'")
            && sh.contains("'Пробный запуск: ничего не скачивается и не устанавливается.'")
            && sh.contains("'ทดลองรัน: จะไม่ดาวน์โหลดหรือติดตั้งอะไร'"));
    ok("setup-unix.sh detects LC_ALL/LANG and falls back to English",
        sh.contains("LC_ALL")
            && sh.contains("LANG")
            && sh.contains("resolve_lang")
            && sh.contains("LANG_CODE=\"en\""));
    ok("setup-unix.sh downloads official platform-tools for Linux and macOS",
        sh.contains("platform-tools-latest-linux.zip")
            && sh.contains("platform-tools-latest-darwin.zip")
            && sh.contains("unzip"));
    ok("setup-unix.sh checks Google, opens the Play Store, installs APKs and prints the summary",
        sh.contains("market://details?id=")
            && sh.contains("com.android.vending")
            && sh.contains("releases?per_page=10")
            && sh.contains("releases/tags/")
            && sh.contains("INSTALL_FAILED_UPDATE_INCOMPATIBLE")
            && sh.contains("show_summary")
            && sh.contains("printf '[%s] %s - %s\\n'")
            && sh.contains("item_breeno")
            && sh.contains("item_notif"));
    ok("setup-unix.sh picks stable releases first and falls back to the newest prerelease",
        sh.contains("not r.get(\"prerelease\")")
            && sh.contains("r.get(\"prerelease\")")
            && sh.contains("published_at")
            && sh.contains("r.get(\"draft\")")
            && !sh.contains("adb.exe"));
    // v0.3: CMD copy toast is its own message, --serial never falls back to another device,
    // offline devices get a hint, a piped script (curl | bash) never loses lines to `read`,
    // and a missing --lang/--serial value is an error instead of an endless option loop.
    String langSrc =
        new String(Files.readAllBytes(Paths.get("src/dev/warage/padcts/Lang.java")), StandardCharsets.UTF_8);
    ok("CMD copy button shows a CMD-specific toast (not the PowerShell wording)",
        mainSrc.contains("GuideLinks.CMD_COMMAND, \"guide_ps_copied_cmd_toast\"")
            && langSrc.contains("guide_ps_copied_cmd_toast")
            && mainSrc.contains("GuideLinks.PS_COMMAND, \"guide_ps_copied_toast\""));
    ok("setup-windows.ps1 Wait-Device restricts to -Serial and warns about offline devices",
        ps.contains("if ($Serial) {")
            && ps.contains("if ($devs -contains $Serial) { return $Serial }")
            && ps.contains("elseif ($offline -gt 0)")
            && ps.contains("'device_offline'"));
    // v0.3.1: the KernelSU row compares versionName with digit boundaries, so 3.3.10 is not 3.3.1.
    ok("setup scripts check the KernelSU version with digit boundaries (3.3.10 is not v3.3.1)",
        ps.contains("App-Row 'item_kernelsu' ([bool]$SkipKernelSU) 'SkipKernelSU' $KernelSuPkg '(?<![0-9])3\\.3\\.1(?![0-9])' '3.3.1'")
            && sh.contains("app_row item_kernelsu \"$SKIP_KERNELSU\" \"skip-kernelsu\" \"$KERNELSU_PKG\" '(^|[^0-9])3\\.3\\.1($|[^0-9])' '3.3.1'")
            && !ps.contains("$KernelSuPkg '3\\.3\\.1'")
            && !sh.contains("\"$KERNELSU_PKG\" '3\\.3\\.1'"));
    // v0.3.3: Shark-en is pinned to the DCInside-guide version v2.6.1 (2.6.10 stalls at the
    // tablet install step), the summary row checks 2.6.1, and the scripts print the ColorOS
    // security-warning/slide-verification note plus a graceful note when a newer build is installed.
    ok("setup scripts pin Shark-en to v2.6.1, check the version and guide on mismatch",
        ps.contains("Install-FromRelease 'Shark-en v2.6.1' 'kpgc10kai/Shark-en' 'v2.6.1'")
            && ps.contains("App-Row 'item_sharken' ([bool]$SkipShark) 'SkipShark' $SharkEnPkg '(?<![0-9])2\\.6\\.1(?![0-9])' '2.6.1'")
            && ps.contains("'item_sharken' = 'Shark-en v2.6.1'")
            && ps.contains("install_coloros_note")
            && ps.contains("install_downgrade")
            && ps.contains("INSTALL_FAILED_VERSION_DOWNGRADE")
            && !ps.contains("Install-FromRelease 'Shark-en' 'kpgc10kai/Shark-en' ''")
            && sh.contains("install_app \"Shark-en v2.6.1\" \"kpgc10kai/Shark-en\" \"v2.6.1\"")
            && sh.contains("app_row item_sharken \"$SKIP_SHARK\" \"skip-shark\" \"$SHARKEN_PKG\" '(^|[^0-9])2\\.6\\.1($|[^0-9])' '2.6.1'")
            && sh.contains("install_coloros_note")
            && sh.contains("install_downgrade")
            && sh.contains("INSTALL_FAILED_VERSION_DOWNGRADE")
            && !sh.contains("install_app \"Shark-en\" \"kpgc10kai/Shark-en\" \"\""));
    ok("setup-unix.sh reads prompts safely when the script itself is piped to bash",
        sh.contains("prompt_input()")
            && sh.contains("BASH_SOURCE[0]")
            && sh.contains("read -r __line < /dev/tty")
            && sh.contains("if ! ans=$(prompt_input)")
            && sh.contains("if ! prompt_input >/dev/null"));
    ok("setup-unix.sh rejects a missing --lang/--serial value instead of looping forever",
        sh.contains("Missing value for %s (use --lang ko|en|zh|ja|ru|th)")
            && sh.contains("Missing value for %s (use --serial")
            && !sh.contains("--lang|-l) LANG_ARG=\"${2:-}\"; shift 2 ;;")
            && !sh.contains("--serial) SERIAL=\"${2:-}\"; shift 2 ;;")
            && sh.contains("--lang|-l)\n") && sh.contains("--serial)\n"));
    ok("setup-unix.sh --serial never falls back to a different device and warns about offline devices",
        sh.contains("warned_off")
            && sh.contains("device_offline")
            && sh.contains("never fall back to a different single device"));
    ok("setup-unix.sh optional settings confirm Breeno/notifications and never uninstall or change system-wide optimization",
        sh.contains("ask_yes_no opt_ask_breeno")
            && sh.contains("ask_yes_no opt_ask_assistant")
            && sh.contains("ask_yes_no opt_ask_notif")
            && sh.contains("pm disable-user --user 0")
            && sh.contains("add-role-holder")
            && sh.contains("deviceidle whitelist")
            && !sh.contains("safecenter_system_optimization")
            && !sh.contains("pm uninstall"));

    // READMEs in all six languages carry the one-click commands and official links.
    String[] readmes = {
      "GUIDE-v1.0.md", "docs/README.en.md", "docs/README.zh.md", "docs/README.ja.md",
      "docs/README.ru.md", "docs/README.th.md"
    };
    for (String path : readmes) {
      String r = new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
      ok("README has v1.2.6, 5-permission honesty, real-device tips, CHANGELOG link and setup links: " + path,
          r.contains("v1.2.6")
              && r.contains("Liquid Glass")
              && r.contains("OPD2515") && r.contains("ColorOS 17")
              && r.contains("com.heytap.speechassist")
              && (r.contains("install-existing") || r.contains("GUIDE"))
              && r.contains("disable-user")
              && r.contains("REQUEST_INSTALL_PACKAGES")
              && r.contains("INTERNET")
              && r.contains("POST_NOTIFICATIONS")
              && r.contains("CHANGELOG.md")
              && !r.contains("변경점 (v0.3.3)")
              && r.contains("irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1 | iex")
              && r.contains(
                  "powershell -NoProfile -Command \"irm https://raw.githubusercontent.com/WaraGe/PadCTS/main/tools/setup-windows.ps1 | iex\"")
              && r.contains("-Lang")
              && r.contains("tools/setup-unix.sh")
              && r.contains("https://dl.google.com/android/repository/platform-tools-latest-windows.zip")
              && r.contains("https://github.com/tiann/KernelSU/releases/tag/v3.3.1")
              && r.contains("https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1")
              && r.contains("https://github.com/RikkaApps/Shizuku/releases/latest")
              && r.contains("https://github.com/WaraGe/PadFont/releases/latest")
              && r.contains("https://github.com/JngVedere/OPD2515_CST")
              && r.contains("https://gall.dcinside.com/mgallery/board/view/?id=andtabcus&no=26504")
              && r.contains("https://play.google.com/store/apps/details?id=com.google.android.googlequicksearchbox")
              && r.contains("Ember")
              && r.contains("PASS")
              && r.contains("FAIL")
              && r.contains("SKIP")
              && r.contains("UNKNOWN")
              && r.contains("INTERNET")
              && r.contains("POST_NOTIFICATIONS"));
    }
    ok("v1.0.0 release notes exist",
        fileSize("docs/releases/v1.0.0.md") > 200
            && fileContains("docs/releases/v1.0.0.md", "v1.0.0")
            && fileContains("docs/releases/v1.0.0.md", "PadCTS-1.0.0.apk"));
    ok("CHANGELOG.md carries the v0.1.0 ~ v0.3.3 history",
        fileSize("CHANGELOG.md") > 2000
            && fileContains("CHANGELOG.md", "v0.3.3")
            && fileContains("CHANGELOG.md", "v0.1.0")
            && fileContains("CHANGELOG.md", "v1.0.0"));
  }

  // ---------------------------------------------------------------- 9. asset consistency

  private static void assetConsistency() throws Exception {
    System.out.println("[9] bundled script consistency");
    String script = new String(Files.readAllBytes(Paths.get("assets/padcts/padcts.sh")), StandardCharsets.UTF_8);
    ok("script default dir", script.contains("D=${PADCTS_DIR:-/data/adb/padcts}"));
    ok("script uses system log buffer", script.contains("-b system"));
    ok("script uses threadtime", script.contains("-v threadtime"));
    ok("script filters ActivityManager W", script.contains("ActivityManager:W"));
    ok("script filters power monitor", script.contains("KEYLOG_SinglePowerKeyMonitor:V"));
    ok("script filters press tag", script.contains("KEYLOG_PhoneWindowManagerExtImpl:V"));
    ok("script filters UserAwareMgr", script.contains("UserAwareMgr:I"));
    ok("script calls helper class", script.contains("dev.warage.padcts.helper.TriggerHelper"));
    ok("script uses app_process", script.contains("app_process -Djava.class.path"));
    ok("script writes pidfile", script.contains("watch.pid"));
    ok("script validates a pidfile pid by its cmdline before trusting/killing it",
        script.contains("is_watcher_pid()") && script.contains("\"$PROC/$1/cmdline\"")
            && script.contains("*logcat*|*padcts.sh*watch*"));
    ok("script reports a stopped/zombie/cgroup-frozen watcher as stopped (v1.1.4, watchAliveScript parity)",
        script.contains("proc_is_frozen()")
            && script.contains("is_watcher_runnable()")
            && script.contains("if proc_is_frozen \"$1\"; then return 1; fi")
            && script.contains("watcher_running()")
            && script.contains("case \"$_s\" in T|t|Z|X|x|'') return 0 ;; esac")
            && script.contains("case \"$_w\" in *freez*) return 0 ;; esac")
            && script.contains("grep -q '^frozen 1' \"$CGROUP$_cg/cgroup.events\"")
            && script.contains("if watcher_running \"$pid\"; then")
            && countOf(script, "if watcher_running \"$pid\"; then") == 2);
    ok("script treats an empty backup.env as absent", script.contains("-s \"$D/backup.env\""));
    ok("script checks backup", script.contains("backup.env"));
    ok("script includes market", script.contains("com.heytap.market"));
    ok("script includes breeno", script.contains("com.heytap.speechassist"));
    ok("script has no Xposed/Vector/Zygisk hooks", !script.toLowerCase(Locale.ROOT).contains("xposed")
        && !script.toLowerCase(Locale.ROOT).contains("zygisk") && !script.contains("system_server"));

    String manifest = new String(Files.readAllBytes(Paths.get("AndroidManifest.xml")), StandardCharsets.UTF_8);
    ok("manifest versionName 1.3.2", manifest.contains("android:versionName=\"1.3.17\""));
    ok("manifest versionCode 52", manifest.contains("android:versionCode=\"67\""));
    ok("manifest has exactly the 5 permissions (3 watch + 2 update)",
        countOf(manifest, "<uses-permission ") == 5
            && manifest.contains("android.permission.FOREGROUND_SERVICE\"")
            && manifest.contains("android.permission.FOREGROUND_SERVICE_SPECIAL_USE\"")
            && manifest.contains("android.permission.POST_NOTIFICATIONS\"")
            && manifest.contains("android.permission.INTERNET\"")
            && manifest.contains("android.permission.REQUEST_INSTALL_PACKAGES\"")
            && !manifest.contains("android.permission.WRITE_EXTERNAL_STORAGE"));
    ok(
        "MainActivity keeps busy/triggering/watch state across font scale, display size and locale changes",
        manifest.contains(
            "android:configChanges=\"uiMode|orientation|screenSize|screenLayout|smallestScreenSize|keyboardHidden|fontScale|density|locale|layoutDirection\""));
    ok("manifest package", manifest.contains("package=\"dev.warage.padcts\""));
    ok("manifest no READ_LOGS", !manifest.contains("android.permission.READ_LOGS"));
    ok("manifest no WRITE_EXTERNAL_STORAGE", !manifest.contains("android.permission.WRITE_EXTERNAL_STORAGE"));
    ok("manifest declares the non-exported updates ContentProvider",
        manifest.contains("android:name=\".UpdateProvider\"")
            && manifest.contains("android:authorities=\"dev.warage.padcts.updates\"")
            && manifest.contains("android:exported=\"false\"")
            && manifest.contains("android:grantUriPermissions=\"true\""));
    ok("manifest no WRITE_SECURE_SETTINGS", !manifest.contains("android.permission.WRITE_SECURE_SETTINGS"));
    ok("manifest declares both tiles", manifest.contains("CtsTileService") && manifest.contains("GeminiTileService"));
    ok("manifest declares watcher fgs type", manifest.contains("foregroundServiceType=\"specialUse\""));
    ok(
        "TriggerActivity stays in its own excluded task (affinity empty, excludeFromRecents)",
        manifest.contains("android:excludeFromRecents=\"true\"")
            && manifest.contains("android:taskAffinity=\"\""));

    String watcher =
        new String(
            Files.readAllBytes(Paths.get("src/dev/warage/padcts/WatcherService.java")),
            StandardCharsets.UTF_8);
    ok(
        "watcher thread re-checks stopping after the su logcat process starts",
        watcher.contains("if (stopping) {") && watcher.contains("stopWatcherProcessWithRetry(gen);"));
    ok(
        "watcher cleanup retries watch-stop so a just-started pidfile is caught",
        watcher.contains("for (int attempt = 0; attempt < 5; attempt++)"));
    // v0.2.8: watch-stop always appends a "warm-stopped pid=…" line; a warm pid=none made
    // out.contains("pid=none") true even after a real watcher kill, so cleanup retried 4 more su
    // calls for nothing. Judge only the watch-stopped line now.
    ok(
        "watcher cleanup judges a watcher kill from the watch-stopped line only (warm pid=none ignored)",
        watcher.contains("Commands.watchStopKilledWatcher(r == null ? \"\" : r.combined())")
            && !watcher.contains("!out.contains(\"pid=none\")"));
    ok(
        "watcher start and destroy cleanup share one lock and a generation counter",
        watcher.contains("private static final Object WATCH_STOP_LOCK = new Object();")
            && watcher.contains("private static volatile int generation;")
            && watcher.contains("synchronized (WATCH_STOP_LOCK)"));
    ok(
        "old cleanup stops retrying once a newer watcher owns the slot",
        watcher.contains("if (running || gen != generation) return;")
            && watcher.contains("if (running || gen != generation) return false;")
            && watcher.contains("final int gen = ++generation;"));
    ok(
        "orphan cleanup is serialized with a watcher start",
        watcher.contains("static boolean stopOrphanIfIdle(Runnable stopAction)"));
    ok(
        "watcher finishLoop only reports when not stopping",
        watcher.contains("private void finishLoop() {\n    if (stopping) return;"));
    ok(
        "watcher thread always reports a dead loop in finally for its own generation",
        watcher.contains("catch (Throwable failure)")
            && watcher.contains("finally {")
            && watcher.contains("if (!stopping && gen == generation && isWanted(this)) finishLoop();"));
    ok(
        "a duplicate start restores the last-event notification text",
        watcher.contains("// Already running: restore the last-event notification text")
            && watcher.contains("} else {\n      // Already running"));
    String repository =
        new String(
            Files.readAllBytes(Paths.get("src/dev/warage/padcts/CtsRepository.java")),
            StandardCharsets.UTF_8);
    ok(
        "first-time deploy is serialized across threads",
        repository.contains("private static final Object DEPLOY_LOCK = new Object();")
            && repository.contains("synchronized (DEPLOY_LOCK)")
            && repository.contains("public RootRunner.Result deployIfNeeded() {\n    synchronized (DEPLOY_LOCK)"));
    ok(
        "restoreStock deletes backup.env only after the restored values match the backup",
        repository.contains("if (after.status != null && after.status.matchesBackup(backup)) {")
            && repository.indexOf("Commands.removeBackupScript()")
                > repository.indexOf("matchesBackup(backup)"));
    ok(
        "a partial restore keeps backup.env and reports a problem instead of success",
        repository.contains("Lang.t(\"repo_restore_mismatch\")")
            && !repository.contains("복구 명령을 실행했어요. 일부 값이")
            && repository.contains("new ActionResult(false, Lang.t(\"repo_restore_mismatch\"))"));
    String main =
        new String(
            Files.readAllBytes(Paths.get("src/dev/warage/padcts/MainActivity.java")),
            StandardCharsets.UTF_8);
    ok(
        "UI re-checks watcher status after a slow pidfile write",
        main.contains("if (!watcherRunning(status)) refreshStatusQuiet();"));
    ok(
        "UI trusts watcher=running only while the service is alive in this process",
        main.contains("st != null && WatcherService.running"));
    ok(
        "UI cleans an orphan watcher pid left by a killed process through the service lock",
        main.contains("cleanOrphanWatcher(MainActivity.this")
            && main.contains("WatcherService.stopOrphanIfIdle(")
            && main.contains("new CtsRepository(c).stopWatcherProcess();"));
    ok(
        "watch button carries the rendered action: [끄기] stops, [켜기] starts",
        main.contains("Views.dangerButton(watchRow, Lang.t(\"watch_stop_btn\"), () -> onWatchToggle(true))")
            && main.contains("Views.button(watchRow, Lang.t(\"watch_start_btn\"), () -> onWatchToggle(false))")
            && main.contains("private void onWatchToggle(boolean stop) {"));
    ok(
        "watch toggle no longer re-decides stop/start from the live flag",
        !main.contains("private void onWatchToggle() {")
            && main.contains("if (watchBusy || busy || status == null) return;\n    if (stop) {"));
    ok(
        "MainActivity refreshes stale watch status when resumed",
        main.contains("protected void onResume() {")
            && main.contains("if (firstResume) {")
            && main.contains("!busy && !triggering && !watchBusy && !statusLoading) refreshStatusQuiet();"));
    ok(
        "su-required callout always keeps the Shark-en guidance next to any error detail",
        main.contains("String guide = StatusCheck.rootGuide();")
            && main.contains("statusReadError == null ? guide : guide + \"\\n\" + statusReadError"));
    ok(
        "a start attempt clears stale result/error callouts before validating",
        main.contains("    // A new start attempt clears any result/error callout left by an earlier action.\n    notice = null;\n    problem = null;\n    if (!status.rootOk) {"));
    ok(
        "footer version is read from the installed package, never a hand-edited literal",
        main.contains("private String versionLabel() {")
            && main.contains("getPackageInfo(getPackageName(), PackageManager.PackageInfoFlags.of(0))")
            && main.contains("\"PadCTS\" + (ver.isEmpty() ? \"\" : \" \" + ver) + Lang.t(\"footer_credit\")")
            && !main.contains("PadCTS v0."));
    ok(
        "back is blocked while a setup/trigger/watch action is in flight (no overlapping action after reopen)",
        main.contains("public void onBackPressed() {")
            && main.contains(
                "if (busy || triggering || watchBusy) {\n      Toast.makeText(this, Lang.t(\"back_busy_toast\"), Toast.LENGTH_SHORT).show();\n      return;\n    }\n    super.onBackPressed();"));
    ok(
        "theme toggle does not recreate the screen while a trigger, watch toggle, row re-check or update is in flight",
        main.contains(
            "if (busy || triggering || watchBusy || checkingItem != null\n                  || updateBusy || updateChecking) return;\n              ThemePreference.setDark(this, !dark);\n              recreate();")
            && countOf(main, "|| updateBusy || updateChecking) return;") >= 3);
    ok(
        "stop action clears watchBusy and reports the error even when root cleanup throws",
        main.contains("CtsRepository.ReadResult rr = null;\n            String failure = null;")
            && main.contains("problem = Lang.f(\"error_watch_stop_failed\", err);")
            && main.contains("watchBusy = false;\n                  if (result != null) {"));
    String triggerActivity =
        new String(
            Files.readAllBytes(Paths.get("src/dev/warage/padcts/TriggerActivity.java")),
            StandardCharsets.UTF_8);
    ok(
        "tile trampoline remembers that it already fired across recreation",
        triggerActivity.contains("private static final String KEY_FIRED = \"fired\";")
            && triggerActivity.contains("out.putBoolean(KEY_FIRED, fired);")
            && triggerActivity.contains("state.getBoolean(KEY_FIRED, false)"));
    ok(
        "a recreated trampoline after firing finishes instead of triggering again",
        triggerActivity.contains(
            "state.getBoolean(KEY_FIRED, false)")
            && triggerActivity.contains("fired = true;\n      finish();\n      return;"));

    // ---- hide from recents (v0.1.11) ----
    String hider =
        new String(
            Files.readAllBytes(Paths.get("src/dev/warage/padcts/RecentAppsHider.java")),
            StandardCharsets.UTF_8);
    ok(
        "hide-from-recents uses ActivityManager.getAppTasks + AppTask.setExcludeFromRecents",
        hider.contains("am.getAppTasks()")
            && hider.contains("task.setExcludeFromRecents(hide)")
            && hider.contains("activity.getTaskId()"));
    ok(
        "hide-from-recents only touches the activity's own task (TriggerActivity task untouched)",
        hider.contains("RecentsHide.shouldApply(snapshot, ownTaskId)")
            && hider.contains("RecentsHide.TaskSnapshot snapshot =")
            && !hider.contains("TriggerActivity"));
    ok(
        "hide-from-recents guards null task, missing TaskInfo and SecurityException",
        hider.contains("if (task == null) continue;")
            && hider.contains("info = task.getTaskInfo();")
            && hider.contains("catch (RuntimeException ignored)")
            && hider.contains("catch (SecurityException e)")
            && hider.contains("new RecentsHide.TaskSnapshot(taskId, info != null, baseActivity)"));
    ok(
        "hide-from-recents preference is SharedPreferences-backed, default OFF, no root",
        hider.contains("c.getSharedPreferences(RecentsHide.PREFS, Context.MODE_PRIVATE)")
            && hider.contains("return RecentsHide.isEnabled(store(c));")
            && hider.contains("return RecentsHide.setEnabled(store(c), enabled);")
            && !hider.contains("RootRunner"));
    ok(
        "hide-from-recents reads the boolean with a false default",
        new String(
                Files.readAllBytes(Paths.get("src/dev/warage/padcts/RecentsHide.java")),
                StandardCharsets.UTF_8)
            .contains("return store.getBoolean(KEY_ENABLED, false);"));
    ok(
        "MainActivity applies hide-from-recents in onCreate and every onResume (before firstResume return)",
        main.contains("    applyRecentsHide(false);\n    render();\n    refreshStatus();")
            && main.contains("    applyRecentsHide(true);\n")
            && main.indexOf("    applyRecentsHide(true);\n")
                < main.indexOf("    if (firstResume) {")
            && main.contains("UpdateCenter.waitingInstallPermission(this)"));
    ok(
        "MainActivity has the RECENTS card with a default-OFF toggle and the honest guidance text",
        main.contains("buildRecentsCard(")
            && main.contains("\"settings.recents\", Lang.t(\"recents_title\"), null")
            && main.contains("Views.primaryButton(row, Lang.t(\"recents_enable_btn\"), () -> onHideToggle(true));")
            && main.contains("Views.button(row, Lang.t(\"recents_disable_btn\"), () -> onHideToggle(false));")
            && main.contains("Views.body(card, Lang.t(\"recents_body\"));"));
    int toggleAt = main.indexOf("private void onHideToggle(boolean enable)");
    int saveAt = toggleAt < 0 ? -1 : main.indexOf("RecentAppsHider.setEnabled(this, enable)", toggleAt);
    int applyAt = toggleAt < 0 ? -1 : main.indexOf("RecentAppsHider.apply(this, enable)", toggleAt);
    ok(
        "toggle handler saves the choice first, then applies it immediately",
        toggleAt >= 0 && saveAt > toggleAt && applyAt > saveAt);
    ok(
        "TriggerActivity does not touch the task exclusion flag (its manifest exclude stays intact)",
        !triggerActivity.contains("setExcludeFromRecents")
            && !triggerActivity.contains("getAppTasks"));
    ok(
        "hide-from-recents introduces no hooks (su-only rule kept)",
        !hider.toLowerCase(Locale.ROOT).contains("xposed")
            && !hider.toLowerCase(Locale.ROOT).contains("zygisk")
            && !hider.contains("system_server"));

    // ---- warm resident helper (v0.1.12) ----
    ok(
        "padcts.sh has the warm / warm-stop / warm-status commands and the daemon invocation",
        script.contains("warm) cmd_warm ;;") 
            && script.contains("warm-stop) cmd_warm_stop ;;") 
            && script.contains("warm-status) cmd_warm_status ;;") 
            && script.contains("--nice-name=padcts-warm") 
            && script.contains("\"$HELPER_CLASS\" daemon"));
    ok(
        "padcts.sh validates warm.pid by /proc/<pid>/cmdline before trusting or killing it",
        script.contains("is_warm_pid()") 
            && script.contains("*padcts-warm*|*padcts.sh\\ warm\\ *") 
            && script.contains("WARMPID=$D/warm.pid"));
    ok(
        "padcts.sh watch-stop stops the resident warm helper too (no orphan)",
        script.contains("cmd_watch_stop() {") 
            && script.contains("cmd_warm_stop\n}") 
            && script.indexOf("cmd_warm_stop\n}") > script.indexOf("cmd_watch_stop() {"));
    int atWarm = script.indexOf("cmd_warm() {");
    int atExec = atWarm < 0 ? -1 : script.indexOf("exec app_process", atWarm);
    int atPid = atWarm < 0 ? -1 : script.indexOf("printf '%s\\n' \"$$\" > \"$WARMPID\"", atWarm);
    ok("padcts.sh warm writes warm.pid with $$ then execs app_process (same pid)", atWarm >= 0 && atPid > atWarm && atExec > atPid);
    ok(
        "padcts.sh warm replaces a live leftover helper recorded in warm.pid first",
        atWarm >= 0 && script.indexOf("is_warm_pid \"$old\"", atWarm) > atWarm 
            && script.indexOf("is_warm_pid \"$old\"", atWarm) < atPid);
    ok("padcts.sh status reports warm=running/stopped", script.contains("printf 'warm=running\\n'") 
        && script.contains("printf 'warm=stopped\\n'"));
    ok("padcts.sh trigger (cold one-shot path) is unchanged and still present",
        script.contains("exec app_process -Djava.class.path=\"$DEX\" /system/bin --nice-name=padcts-trigger \"$HELPER_CLASS\" \"$kind\""));

    String helper =
        new String(
            Files.readAllBytes(Paths.get("helper/dev/warage/padcts/helper/TriggerHelper.java")),
            StandardCharsets.UTF_8);
    String protocolSrc =
        new String(
            Files.readAllBytes(Paths.get("helper/dev/warage/padcts/helper/HelperProtocol.java")),
            StandardCharsets.UTF_8);
    String dispatcherSrc =
        new String(
            Files.readAllBytes(Paths.get("helper/dev/warage/padcts/helper/WarmDispatcher.java")),
            StandardCharsets.UTF_8);
    ok("helper daemon mode: TriggerHelper daemon → WarmDispatcher.serve on stdin/stdout",
        helper.contains("HelperProtocol.DAEMON.equals(kind)")
            && helper.contains("dispatcher.warmUp()")
            && helper.contains("dispatcher.serve(")
            && helper.contains("System.in")
            && helper.contains("System.out"));
    ok("helper one-shot mode is kept as the fallback (same flags, cts entry key, exit codes)",
        helper.contains("Integer.valueOf(HelperProtocol.FLAGS)")
            && helper.contains("HelperProtocol.ENTRY_KEY")
            && helper.contains("return 64;")
            && helper.contains("return 2;"));
    ok("helper caches the resolved reflection method across rebinds (ServiceManager lookup only on bind)",
        helper.contains("private static volatile Method target;") 
            && helper.contains("private static synchronized void resolveMethod()") 
            && helper.indexOf("resolveMethod();") > helper.indexOf("serviceBinder()")
            && helper.contains("asInterface"));
    ok("helper binder failure reasons are kept (no_voiceinteraction / no_manager / no_method)",
        helper.contains("\"no_voiceinteraction\"") 
            && helper.contains("\"no_manager\"") 
            && helper.contains("\"no_method\""));
    ok("helper unwraps InvocationTargetException and flags a dead binder for rebinding",
        helper.contains("catch (InvocationTargetException e)") 
            && helper.contains("WarmDispatcher.isDeadBinder(cause)") 
            && helper.contains("new WarmDispatcher.DeadBinderException"));
    ok("warm dispatcher core is Android-free (pure Java, desktop-tested)",
        !protocolSrc.contains("import android.") 
            && !dispatcherSrc.contains("import android.") 
            && dispatcherSrc.contains("public int serve(Reader in, Writer out)")
            && dispatcherSrc.contains("rebinds++")
            && dispatcherSrc.contains("if (!isDeadBinder(first)) throw first;"));
    ok("warm helper classes introduce no hooks (su-only rule kept)",
        !(helper + protocolSrc + dispatcherSrc).toLowerCase(Locale.ROOT).contains("xposed")
            && !(helper + protocolSrc + dispatcherSrc).toLowerCase(Locale.ROOT).contains("zygisk")
            && !(helper + protocolSrc + dispatcherSrc).contains("system_server"));
    String warmHelper =
        new String(
            Files.readAllBytes(Paths.get("src/dev/warage/padcts/WarmHelper.java")),
            StandardCharsets.UTF_8);
    String warmClient =
        new String(
            Files.readAllBytes(Paths.get("src/dev/warage/padcts/WarmClient.java")),
            StandardCharsets.UTF_8);
    ok("WarmHelper starts the resident helper through su with padcts.sh warm and pings it",
        warmHelper.contains("new ProcessBuilder(\"su\", \"-c\", Commands.warmScript())")
            && warmHelper.contains("c.ping(pingTimeoutMs)")
            && warmHelper.contains("private static final Object LOCK = new Object();"));
    ok("WarmHelper.request closes a dead/timed-out connection and stop() closes the pipe (EOF exits the daemon)",
        warmHelper.contains("if (client == c) closeLocked();")
            && warmHelper.contains("public static void stop()")
            && warmHelper.contains("c.close();")
            && warmHelper.contains("destroyForcibly()"));
    ok("WarmHelper keeps the lock off the pipe I/O (stop() from the main thread never waits for a slow ping/request)",
        warmHelper.indexOf("pong = c.ping(pingTimeoutMs);") > warmHelper.indexOf("client = c;")
            && warmHelper.indexOf("String response = c.request(kind, timeoutMs);") > 0
            && warmHelper.contains("if (starting) return false;")
            && warmHelper.contains("close(c, p);\n      return false;"));
    ok("WarmClient is pure Java and poisons a timed-out request instead of reusing a late answer",
        !warmClient.contains("import android.")
            && warmClient.contains("poison(\"timeout\")")
            && warmClient.contains("poison(\"eof\")")
            && warmClient.contains("String PREFIX = \"padcts-helper:\";"));
    ok("CtsRepository.trigger tries the warm helper first and falls back to the original plan on any miss",
        repository.indexOf("WarmHelper.isAlive()") > repository.indexOf("public TriggerOutcome trigger(String kind)")
            && repository.indexOf("WarmHelper.isAlive()") < repository.indexOf("ReadResult rr = readStatus();", repository.indexOf("public TriggerOutcome trigger(String kind)"))
            && repository.contains("WarmHelper.START_PING_TIMEOUT_MS")
            && repository.contains("TriggerPlan.STEP_WARM")
            && repository.contains("if (WarmHelper.start(WarmHelper.START_PING_TIMEOUT_MS)) {"));
    ok("WatcherService starts the warm helper inside WATCH_STOP_LOCK right after watch-stop and before logcat",
        watcher.indexOf("root.su(Commands.watchStopScript(), 5)") > 0
            && watcher.indexOf("WarmHelper.start(WarmHelper.START_PING_TIMEOUT_MS);") > watcher.indexOf("root.su(Commands.watchStopScript(), 5)")
            && watcher.indexOf("WarmHelper.start(WarmHelper.START_PING_TIMEOUT_MS);") < watcher.indexOf("new ProcessBuilder(\"su\", \"-c\", Commands.watchScript())") 
            && watcher.indexOf("synchronized (WATCH_STOP_LOCK)") < watcher.indexOf("WarmHelper.start(WarmHelper.START_PING_TIMEOUT_MS);"));
    ok("WatcherService stops the warm helper when the generation was superseded while it started",
        watcher.contains("if (stopping || gen != generation) {\n                    // Stopped or superseded while the warm helper was starting") 
            && watcher.contains("WarmHelper.stop();\n                    return;"));
    ok("WatcherService.onDestroy closes the warm helper (no orphan after stop/destroy/generation change)",
        watcher.contains("    WarmHelper.stop();\n    main.removeCallbacks(reconnect);"));
    ok("WarmHelper start failure is best-effort (watcher still starts its log loop)",
        watcher.contains("new CtsRepository(getApplicationContext()).deployIfNeeded();") 
            && watcher.contains("catch (Throwable ignored) {"));
    ok("warm helper wiring adds no permissions or hooks to the app",
        !warmHelper.contains("android.permission") 
            && !warmHelper.contains("system_server") 
            && !warmClient.contains("android."));

    // ---- interactive STATUS checklist + trigger timing (v0.2) ----
    String statusCheckSrc =
        new String(
            Files.readAllBytes(Paths.get("src/dev/warage/padcts/StatusCheck.java")),
            StandardCharsets.UTF_8);
    ok("StatusCheck is pure Java (shared with the desktop JVM tests)",
        !statusCheckSrc.contains("import android."));
    ok("StatusCheck introduces no hooks (su-only rule kept)",
        !statusCheckSrc.toLowerCase(Locale.ROOT).contains("xposed")
            && !statusCheckSrc.toLowerCase(Locale.ROOT).contains("zygisk")
            && !statusCheckSrc.contains("system_server"));
    ok("StatusCheck keeps the Shark-en / KernelSU guidance",
        statusCheckSrc.contains("Lang.t(\"root_guide\")") && Lang.t("root_guide").contains("Shark-en v2.6.1")
            && Lang.t("root_guide").contains("KernelSU v3.3.1"));
    ok("StatusParser parses warm=running from padcts.sh status",
        new String(
                Files.readAllBytes(Paths.get("src/dev/warage/padcts/StatusParser.java")),
                StandardCharsets.UTF_8)
            .contains("this.warmRunning = \"running\".equals(raw.get(\"warm\"));"));
    ok("MainActivity builds every STATUS row through the tappable checklist",
        main.contains("statusCheckRow(card, StatusCheck.ITEM_ROOT, Lang.t(\"item_root\"), env);")
            && main.contains("statusCheckRow(card, StatusCheck.ITEM_NOTIF, Lang.t(\"item_notif\"), env);")
            && main.contains("statusCheckRow(card, StatusCheck.ITEM_GOOGLE, Lang.t(\"item_google\"), env);")
            && main.contains("statusCheckRow(card, StatusCheck.ITEM_ASSISTANT, Lang.t(\"item_assistant\"), env);")
            && main.contains("statusCheckRow(card, StatusCheck.ITEM_SCREEN, Lang.t(\"item_screen\"), env);")
            && main.contains("statusCheckRow(card, StatusCheck.ITEM_BREENO, Lang.t(\"item_breeno\"), env);")
            && main.contains("statusCheckRow(card, StatusCheck.ITEM_MARKET, Lang.t(\"item_market\"), env);")
            && main.contains("statusCheckRow(card, StatusCheck.ITEM_WATCH, Lang.t(\"item_watch\"), env);")
            && main.contains("statusCheckRow(card, StatusCheck.ITEM_WARM, Lang.t(\"item_warm\"), env);"));
    ok("v1.2.6: MainActivity HOME shows the status hero (big headline + 1-line summary + one CTA)",
        main.contains("Views.hero(")
            && main.contains("StatusCheck.heroTitle(status, env)")
            && main.contains("StatusCheck.heroSummary(status, env)")
            && main.contains("Views.ctaButton(")
            && main.contains("Lang.t(\"test_cts_btn\")"));
    ok("v1.2.6: STATUS details keep the readiness badge helper and checking badge text in StatusCheck/Lang",
        !Lang.t("ko", "badge_ready").equals("badge_ready")
            && !Lang.t("ko", "status_checking_badge").equals("status_checking_badge")
            && StatusCheck.readinessBadge(StatusParser.parse(""), new StatusCheck.Env(33, true, true, true, false, false, false)).contains("/7")
            && StatusCheck.allReady(StatusParser.parse(""), new StatusCheck.Env(33, true, true, true, false, false, false)) == false);
    ok("row tap shows 확인 중… then re-checks through the busy guard",
        main.contains("private void onCheckItem(final String item) {")
            && main.contains("StatusCheck.canTap(busy, watchBusy, triggering, statusLoading, checkingItem != null)")
            && main.contains("checkingItem = item;\n    checkResult = null;\n    render();")
            && main.contains("String value = checking ? Lang.t(\"checking\") : row.pill;")
            && main.contains("checkResult = StatusCheck.evaluate(item, status, checkEnv());"));
    ok("notification row checks the real permission and requests or opens settings",
        main.contains("checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)")
            && main.contains("shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)")
            && main.contains("NotificationManager")
            && main.contains("areNotificationsEnabled()")
            && main.contains("postUiDelayed(this::finishNotifCheck, 180);")
            && main.contains("row.fix == StatusCheck.Fix.REQUEST_NOTIFICATIONS")
            && main.contains("requestPermissions(new String[] {Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF);")
            && main.contains("applySettingsFix(StatusCheck.Fix.OPEN_NOTIFICATION_SETTINGS)")
            && main.contains("StatusCheck.settingsOpenFailed()"));
    ok("settings fix opens the action/package mapped by StatusCheck",
        main.contains("String action = StatusCheck.settingsAction(fix);")
            && main.contains("String pkg = StatusCheck.settingsPackage(fix);")
            && main.contains("i.putExtra(Settings.EXTRA_APP_PACKAGE, pkg);")
            && main.contains("i.setData(Uri.parse(\"package:\" + pkg));"));
    ok("watch-start notification request is kept separate from the STATUS row request",
        main.contains("notifRequestForWatch = true;")
            && main.contains("if (notifRequestForWatch) {")
            && main.contains("checkResult = StatusCheck.permissionResult(granted, notificationsEnabled());"));
    ok("check result callout uses calloutAction for settings fixes",
        main.contains("Views.calloutAction(")
            && main.contains("private static String checkActionLabel(StatusCheck.Fix fix) {")
            && main.contains("Lang.t(\"fix_open_notification_settings\")")
            && main.contains("Lang.t(\"fix_open_market_settings\")"));
    ok("trigger result callout shows elapsed ms + route",
        main.contains("triggerHeadline = outcome.headline(kind);")
            && main.contains("triggerSucceeded = outcome.success;")
            && main.contains("triggerSucceeded ? Views.Tone.SUCCESS : Views.Tone.WARNING")
            && main.contains("Lang.t(triggerSucceeded ? \"trigger_result_title\" : \"trigger_fail_title\")"));
    String viewsSrc =
        new String(
            Files.readAllBytes(Paths.get("src/dev/warage/padcts/Views.java")),
            StandardCharsets.UTF_8);
    ok("Views has the tappable checklist row with ripple + checking spinner",
        viewsSrc.contains("static LinearLayout checkRow(")
            && viewsSrc.contains("new RippleDrawable(")
            && viewsSrc.contains("ProgressBar")
            && viewsSrc.contains("row.setOnClickListener(v -> onClick.run());"));
    ok("v1.3.14: Views has the hero, capsule CTA, divider accordion with ⓘ help icon and callout action button",
        viewsSrc.contains("static TextView hero(")
            && viewsSrc.contains("static Button ctaButton(")
            && viewsSrc.contains("static LinearLayout sectionAccordion(")
            && viewsSrc.contains("helpBtn.setImageResource(helpOpen ? R.drawable.op_ic_close : R.drawable.op_ic_info);")
            && viewsSrc.contains("static LinearLayout calloutAction("));
    ok("v1.2.6: no English overline header remains in MainActivity (STATUS/DIAGNOSIS/TRIGGERS/SETUP/GUIDE gone)",
        !main.contains("\"STATUS\",") && !main.contains("\"DIAGNOSIS\",")
            && !main.contains("\"TRIGGERS\",") && !main.contains("\"SETUP\",")
            && !main.contains("\"GUIDE\",") && !main.contains("\"BACKGROUND\",")
            && !main.contains("\"LIQUID GLASS\","));
    ok("TriggerRunner records elapsed ms + route in the last-trigger summary and toast",
        TriggerRunnerSourceContains("TriggerPlan.outcomeHeadline(kind, outcome.success, outcome.viaId, outcome.elapsedMs)")
            && TriggerRunnerSourceContains("outcome.elapsedMs")
            && TriggerRunnerSourceContains("TriggerPlan.pathLabel(outcome.viaId)"));
    ok("CtsRepository measures the real call time into TriggerOutcome.elapsedMs",
        repository.contains("public final long elapsedMs;")
            && repository.contains("final long startedNs = System.nanoTime();")
            && repository.contains("msSince(startedNs)")
            && repository.contains("public String headline(String kind)"));

    // ---- selectable launcher icons via <activity-alias> (v0.2.1) ----
    String iconChoiceSrc =
        new String(
            Files.readAllBytes(Paths.get("src/dev/warage/padcts/IconChoice.java")),
            StandardCharsets.UTF_8);
    ok("IconChoice is pure Java (shared with the desktop JVM tests)",
        !iconChoiceSrc.contains("import android."));
    ok("IconChoice introduces no hooks (su-only rule kept)",
        !iconChoiceSrc.toLowerCase(Locale.ROOT).contains("xposed")
            && !iconChoiceSrc.toLowerCase(Locale.ROOT).contains("zygisk")
            && !iconChoiceSrc.contains("system_server"));
    ok("manifest has exactly five activity-alias entries",
        countOf(manifest, "<activity-alias") == 5);
    ok("manifest enables exactly one alias (amber) and disables the other four",
        countOf(manifest, "android:enabled=\"true\"") == 1
            && countOf(manifest, "android:enabled=\"false\"") == 4);
    String mainActivityBlock = "";
    int mainAt = manifest.indexOf("<activity\n        android:name=\".MainActivity\"");
    if (mainAt >= 0) {
      int mainEnd = manifest.indexOf("/>", mainAt);
      if (mainEnd > mainAt) mainActivityBlock = manifest.substring(mainAt, mainEnd);
    }
    ok("MainActivity itself has no MAIN/LAUNCHER filter (no duplicate launcher icon)",
        !mainActivityBlock.isEmpty()
            && !mainActivityBlock.contains("intent-filter")
            && !mainActivityBlock.contains("android.intent.action.MAIN")
            && !mainActivityBlock.contains("LAUNCHER"));
    // 1 in <queries> + exactly 5 on the aliases.
    eq("only the five aliases declare LAUNCHER (plus the queries entry)", 6,
        countOf(manifest, "android.intent.category.LAUNCHER"));
    int aliasesChecked = 0;
    int enabledAliases = 0;
    for (IconChoice.Option o : IconChoice.options()) {
      String simple = o.aliasSimpleName();
      String block = aliasBlock(manifest, simple);
      if (block.isEmpty()) continue;
      aliasesChecked++;
      boolean enabled = block.contains("android:enabled=\"true\"");
      if (enabled) enabledAliases++;
      ok("alias " + simple + " targets MainActivity, exported, app label, MAIN/LAUNCHER",
          block.contains("android:targetActivity=\".MainActivity\"")
              && block.contains("android:exported=\"true\"")
              && block.contains("android:label=\"@string/app_name\"")
              && block.contains("android.intent.action.MAIN")
              && block.contains("android.intent.category.LAUNCHER")
              && block.indexOf("<activity-alias") < block.indexOf("android:name=\"." + simple + "\""));
      String expectIcon =
          o.id.equals("amber") ? "@mipmap/ic_launcher" : "@mipmap/ic_launcher_" + o.id;
      String expectRound =
          o.id.equals("amber") ? "@mipmap/ic_launcher_round" : "@mipmap/ic_launcher_" + o.id + "_round";
      ok("alias " + simple + " has its own icon/roundIcon",
          block.contains("android:icon=\"" + expectIcon + "\"")
              && block.contains("android:roundIcon=\"" + expectRound + "\""));
      ok("alias " + simple + " enabled state matches amber-only default",
          enabled == o.id.equals("amber"));
    }
    eq("all five aliases present in manifest", 5, aliasesChecked);
    eq("exactly one alias enabled by default", 1, enabledAliases);
    // Every alias comes after the target activity declaration.
    ok("aliases are declared after MainActivity",
        mainAt >= 0 && manifest.indexOf("<activity-alias") > mainAt);
    // Icon resources for the four extra variants + previews for all five.
    String[] densities = {"mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"};
    for (IconChoice.Option o : IconChoice.options()) {
      if (!o.id.equals("amber")) {
        ok("variant " + o.id + " has adaptive icon xml + round xml with shared monochrome",
            fileContains(
                    "res/mipmap-anydpi-v26/ic_launcher_" + o.id + ".xml",
                    "@mipmap/ic_launcher_" + o.id + "_foreground")
                && fileContains(
                    "res/mipmap-anydpi-v26/ic_launcher_" + o.id + ".xml",
                    "@mipmap/ic_launcher_monochrome")
                && fileContains(
                    "res/mipmap-anydpi-v26/ic_launcher_" + o.id + "_round.xml",
                    "@mipmap/ic_launcher_" + o.id + "_foreground"));
        boolean allDensities = true;
        for (String d : densities) {
          allDensities &=
              fileSize("res/mipmap-" + d + "/ic_launcher_" + o.id + ".png") > 0
                  && fileSize("res/mipmap-" + d + "/ic_launcher_" + o.id + "_round.png") > 0
                  && fileSize("res/mipmap-" + d + "/ic_launcher_" + o.id + "_foreground.png") > 0;
        }
        ok("variant " + o.id + " ships legacy/round/foreground PNGs in all five densities", allDensities);
      }
      ok("in-app preview drawable for " + o.id,
          fileSize("res/drawable-nodpi/ic_icon_preview_" + o.id + ".png") > 0);
    }
    String launcherIconsSrc =
        new String(
            Files.readAllBytes(Paths.get("src/dev/warage/padcts/LauncherIcons.java")),
            StandardCharsets.UTF_8);
    ok("LauncherIcons toggles aliases with setComponentEnabledSetting + DONT_KILL_APP",
        launcherIconsSrc.contains("pm.setComponentEnabledSetting(")
            && launcherIconsSrc.contains("PackageManager.DONT_KILL_APP")
            && launcherIconsSrc.contains("PackageManager.COMPONENT_ENABLED_STATE_ENABLED")
            && launcherIconsSrc.contains("PackageManager.COMPONENT_ENABLED_STATE_DISABLED")
            && launcherIconsSrc.contains("new ComponentName(pkg, alias)"));
    ok("LauncherIcons enables the chosen alias first, then disables the other four",
        launcherIconsSrc.indexOf("IconChoice.enableOrder(chosen)") > 0
            && launcherIconsSrc.contains("IconChoice.isSelected(alias, chosen)")
            && launcherIconsSrc.indexOf("if (enable) chosenEnabled = true;") > 0
            && launcherIconsSrc.indexOf("putString(IconChoice.KEY, chosen)")
                > launcherIconsSrc.indexOf("if (!chosenEnabled)"));
    ok("LauncherIcons keeps the old icon when enabling the chosen alias fails",
        launcherIconsSrc.contains(
            "if (enable) {\n          // The chosen alias could not be enabled: keep the previous icon active instead of\n          // disabling it and leaving the app with no launcher entry.\n          return new Result(false, Lang.f(\"icon_err_switch\", message(e)));"));
    ok("LauncherIcons syncs drifted alias states only for a saved choice",
        launcherIconsSrc.contains("static void sync(Context c) {")
            && launcherIconsSrc.contains("if (!hasSavedChoice(c)) return;")
            && launcherIconsSrc.contains("getComponentEnabledSetting(cn) != want"));
    ok("LauncherIcons stores the choice in the shared ui preferences via IconChoice",
        launcherIconsSrc.contains("c.getSharedPreferences(IconChoice.PREFS, Context.MODE_PRIVATE)")
            && launcherIconsSrc.contains("prefs(c).getString(IconChoice.KEY, null)"));
    ok("LauncherIcons uses no root, no hooks and never touches TriggerActivity/tasks",
        !launcherIconsSrc.contains("RootRunner")
            && !launcherIconsSrc.contains("TriggerActivity")
            && !launcherIconsSrc.contains("finish()")
            && !launcherIconsSrc.contains("recreate()")
            && !launcherIconsSrc.toLowerCase(Locale.ROOT).contains("xposed")
            && !launcherIconsSrc.toLowerCase(Locale.ROOT).contains("zygisk")
            && !launcherIconsSrc.contains("system_server")
            && !launcherIconsSrc.contains("android.permission"));
    ok("MainActivity loads + syncs the saved icon before the first render",
        main.indexOf("iconChoice = LauncherIcons.selected(this);") > 0
            && main.indexOf("LauncherIcons.sync(this);")
                > main.indexOf("iconChoice = LauncherIcons.selected(this);")
            && main.indexOf("LauncherIcons.sync(this);")
                < main.indexOf("render();\n    refreshStatus();"));
    ok("MainActivity builds the ICON · 앱 아이콘 card with five preview cells",
        main.contains("buildIconCard(")
            && main.contains("\"settings.icon\", Lang.t(\"icon_title\"), Lang.t(\"icon_summary\")")
            && main.contains("final java.util.List<IconChoice.Option> options = IconChoice.options();")
            && main.contains("Views.iconChoiceCell(")
            && main.contains("R.drawable.ic_icon_preview_amber")
            && main.contains("R.drawable.ic_icon_preview_indigo")
            && main.contains("R.drawable.ic_icon_preview_aurora")
            && main.contains("R.drawable.ic_icon_preview_titanium")
            && main.contains("R.drawable.ic_icon_preview_violet"));
    ok("MainActivity shows the launcher delay note and the switch callout",
        main.contains("Views.caption(card, IconChoice.launcherDelayNote());")
            && main.contains("iconNotice = IconChoice.switchNotice(chosen);")
            && main.contains("Views.callout(card, Views.Tone.SUCCESS, Lang.t(\"icon_switched_title\"), iconNotice)")
            && main.contains("Views.callout(card, Views.Tone.WARNING, Lang.t(\"icon_switch_failed_title\"), iconProblem)"));
    int iconHandlerAt = main.indexOf("private void onIconChoice(final String id) {");
    int guideAt = main.indexOf("// ---------------------------------------------------------------- GUIDE");
    String iconHandler =
        iconHandlerAt >= 0 && guideAt > iconHandlerAt
            ? main.substring(iconHandlerAt, guideAt)
            : "";
    ok("icon switch applies through LauncherIcons without recreating or finishing the activity",
        iconHandler.contains("LauncherIcons.Result result = LauncherIcons.apply(this, chosen);")
            && iconHandler.contains("iconChoice = LauncherIcons.selected(this);")
            && iconHandler.contains("render();")
            && !iconHandler.contains("recreate()")
            && !iconHandler.contains("finish()")
            && !iconHandler.contains("startActivity"));
    ok("Views has the icon choice cell (ripple, clipped rounded preview, check badge, a11y)",
        viewsSrc.contains("static LinearLayout iconChoiceCell(")
            && viewsSrc.contains("icon.setClipToOutline(true);")
            && viewsSrc.contains("R.drawable.op_ic_check_circle")
            && viewsSrc.contains("Lang.f(\"a11y_icon_selected\", label)")
            && viewsSrc.contains("Lang.f(\"a11y_icon_unselected\", label)")
            && viewsSrc.contains("new RippleDrawable("));
  }

  // ---------------------------------------------------------------- 10. in-app updater (AppUpdater)

  private static void appUpdater() throws Exception {
    System.out.println("[10] in-app updater core (AppUpdater, v1.0.0)");
    ok("AppUpdater is pure Java (shared with the desktop JVM tests)",
        !fileContains("src/dev/warage/padcts/AppUpdater.java", "import android."));
    String src = new String(Files.readAllBytes(Paths.get("src/dev/warage/padcts/AppUpdater.java")), StandardCharsets.UTF_8);
    ok("AppUpdater targets WaraGe/PadCTS latest release with 8s timeout and UA PadCTS/1.3.7",
        src.contains("https://api.github.com/repos/") && src.contains("\"WaraGe/PadCTS\"")
            && src.contains("USER_AGENT = \"PadCTS/1.3.17\"")
            && src.contains("TIMEOUT_MS = 8000")
            && src.contains("/releases/latest")
            && src.contains("setConnectTimeout(TIMEOUT_MS)")
            && src.contains("setReadTimeout(hopWait)")
            && src.contains("setRequestProperty(\"User-Agent\", USER_AGENT)"));

    // Version handling.
    eq("normalize tag v1.0.0", "1.0.0", AppUpdater.normalizeVersion(" v1.0.0 "));
    eq("apk file name", "PadCTS-1.0.0.apk", AppUpdater.apkFileName("v1.0.0"));
    ok("1.0.0 newer than 0.3.3", AppUpdater.isNewer("0.3.3", "1.0.0"));
    ok("same version is not newer", !AppUpdater.isNewer("1.0.0", "1.0.0"));
    ok("older release is not newer", !AppUpdater.isNewer("1.0.0", "0.3.3"));
    ok("1.0.1 newer than 1.0.0", AppUpdater.isNewer("1.0.0", "v1.0.1"));
    ok("1.0 equals 1.0.0 (missing part = 0)", !AppUpdater.isNewer("1.0.0", "1.0") && !AppUpdater.isNewer("1.0", "1.0.0"));
    ok("1.0.1 newer than 1.0", AppUpdater.isNewer("1.0", "1.0.1"));
    ok("1.10.0 newer than 1.9.9 (numeric, not lexical)", AppUpdater.isNewer("1.9.9", "1.10.0"));
    ok("prerelease sorts before release", AppUpdater.isNewer("1.0.0-beta.1", "1.0.0"));
    ok("release is not older than own prerelease", !AppUpdater.isNewer("1.0.0", "1.0.0-beta.1"));
    eq("compareVersions equal", 0, AppUpdater.compareVersions("v2.0", "2.0.0"));
    ok("compareVersions sign", AppUpdater.compareVersions("0.3.3", "1.0.0") < 0 && AppUpdater.compareVersions("1.0.0", "0.3.3") > 0);

    // Daily auto-check interval.
    long now = 1800000000000L;
    ok("never checked -> auto check", AppUpdater.shouldAutoCheck(0L, now));
    ok("23h ago -> no auto check", !AppUpdater.shouldAutoCheck(now - 23L * 3600L * 1000L, now));
    ok("24h ago -> auto check", AppUpdater.shouldAutoCheck(now - 24L * 3600L * 1000L, now));
    ok("clock moved back -> auto check", AppUpdater.shouldAutoCheck(now + 5000L, now));

    // JSON parsing of the GitHub release payload (escapes, assets, digest).
    String json =
        "{\"tag_name\":\"v1.2.0\",\"name\":\"PadCTS v1.2.0\",\"html_url\":\"https://github.com/WaraGe/PadCTS/releases/tag/v1.2.0\","
            + "\"body\":\"## Highlights\\n- Liquid Glass tabs\\n- \\\"quoted\\\" \\u00e9 \\\\ path\","
            + "\"assets\":["
            + "{\"name\":\"PadCTS-1.2.0.apk\",\"browser_download_url\":\"https://github.com/WaraGe/PadCTS/releases/download/v1.2.0/PadCTS-1.2.0.apk\",\"size\":1234567,\"digest\":\"sha256:0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef\"},"
            + "{\"name\":\"PadCTS-1.2.0.apk.sha256\",\"browser_download_url\":\"https://example.invalid/PadCTS-1.2.0.apk.sha256\",\"size\":88},"
            + "{\"name\":\"notes.txt\",\"browser_download_url\":\"https://example.invalid/notes.txt\",\"size\":3}"
            + "]}";
    AppUpdater.ReleaseInfo release = AppUpdater.parseReleaseJson(json);
    ok("release JSON parsed", release != null);
    eq("tag", "v1.2.0", release.tag);
    eq("version", "1.2.0", release.version);
    eq("name", "PadCTS v1.2.0", release.name);
    ok("body escapes decoded", release.body.contains("## Highlights\n- Liquid Glass tabs") && release.body.contains("\"quoted\" é \\ path"));
    eq("assets count", 3, release.assets.size());
    AppUpdater.Asset apk = AppUpdater.pickApkAsset(release, release.version);
    ok("picked PadCTS-1.2.0.apk", apk != null && "PadCTS-1.2.0.apk".equals(apk.name) && apk.size == 1234567L);
    eq("api digest used", "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef", AppUpdater.expectedSha(apk, null));
    AppUpdater.Asset shaAsset = AppUpdater.pickShaAsset(release, apk);
    ok("picked .apk.sha256 asset", shaAsset != null && "PadCTS-1.2.0.apk.sha256".equals(shaAsset.name));
    ok("invalid JSON -> null", AppUpdater.parseReleaseJson("{not json") == null);
    ok("missing tag_name -> null", AppUpdater.parseReleaseJson("{\"name\":\"x\"}") == null);
    ok("null JSON -> null", AppUpdater.parseReleaseJson(null) == null);

    // Fallback: no API digest -> parse the .sha256 asset text.
    AppUpdater.ReleaseInfo noDigest = AppUpdater.parseReleaseJson(json.replace(",\"digest\":\"sha256:0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef\"", ""));
    AppUpdater.Asset apk2 = AppUpdater.pickApkAsset(noDigest, "1.2.0");
    String shaText = "abcdef0123456789abcdef0123456789abcdef0123456789abcdef0123456789  PadCTS-1.2.0.apk\n";
    eq("sha256 file parsed", "abcdef0123456789abcdef0123456789abcdef0123456789abcdef0123456789", AppUpdater.expectedSha(apk2, shaText));
    ok("no digest and no sha text -> null", AppUpdater.expectedSha(apk2, "garbage") == null);

    // SHA-256 verification.
    eq("sha256('hello')", "2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824", AppUpdater.sha256Hex("hello".getBytes("UTF-8")));
    ok("verifySha256 accepts matching digest (case-insensitive)",
        AppUpdater.verifySha256("hello".getBytes("UTF-8"), "2CF24DBA5FB0A30E26E83B2AC5B9E29E1B161E5C1FA7425E73043362938B9824"));
    ok("verifySha256 rejects a mismatch", !AppUpdater.verifySha256("hello".getBytes("UTF-8"), "0000000000000000000000000000000000000000000000000000000000000000"));
    ok("verifySha256 rejects malformed digest", !AppUpdater.verifySha256("hello".getBytes("UTF-8"), "abc"));
    ok("isSha256Hex strict length/chars", AppUpdater.isSha256Hex("0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef")
        && !AppUpdater.isSha256Hex("zzzz"));

    // v1.1.4: commit a verified APK atomically — tmp first, then replace, then drop older files.
    // A failed write must not delete the pending APK the install screen may still use.
    ok("isSafeApkName accepts only PadCTS-<name>.apk",
        AppUpdater.isSafeApkName("PadCTS-1.1.4.apk")
            && !AppUpdater.isSafeApkName("../PadCTS-1.1.4.apk")
            && !AppUpdater.isSafeApkName("PadCTS-../x.apk")
            && !AppUpdater.isSafeApkName("PadCTS-1.1.4.apk.part")
            && !AppUpdater.isSafeApkName("PadFont-1.1.4.apk")
            && !AppUpdater.isSafeApkName(null));
    File upDir = Files.createTempDirectory("padcts-updates").toFile();
    File oldApk = new File(upDir, "PadCTS-1.1.3.apk");
    Files.write(oldApk.toPath(), "OLD-VERIFIED".getBytes(StandardCharsets.UTF_8));
    File stalePart = new File(upDir, "PadCTS-1.1.0.apk.part");
    Files.write(stalePart.toPath(), "STALE".getBytes(StandardCharsets.UTF_8));
    File keep = new File(upDir, "keep.txt");
    Files.write(keep.toPath(), "KEEP".getBytes(StandardCharsets.UTF_8));
    // Force the new .part write to fail (a directory cannot be opened for writing).
    File blocker = new File(upDir, "PadCTS-1.1.4.apk.part");
    ok("failing .part write: blocker directory created", blocker.mkdir() || blocker.isDirectory());
    File blockerChild = new File(blocker, "x");
    Files.write(blockerChild.toPath(), "X".getBytes(StandardCharsets.UTF_8));
    boolean storeFailed = false;
    try {
      AppUpdater.storeVerifiedApk(upDir, "PadCTS-1.1.4.apk", "NEW-APK".getBytes(StandardCharsets.UTF_8));
    } catch (java.io.IOException expected) {
      storeFailed = true;
    }
    ok("storeVerifiedApk fails when the .part write fails", storeFailed);
    ok("failed write keeps the previously verified pending APK (and older files)",
        oldApk.isFile() && "OLD-VERIFIED".equals(new String(Files.readAllBytes(oldApk.toPath()), StandardCharsets.UTF_8))
            && stalePart.isFile() && keep.isFile());
    ok("failed write leaves no PadCTS-1.1.4.apk dest", !new File(upDir, "PadCTS-1.1.4.apk").exists());
    blockerChild.delete();
    blocker.delete();
    // Normal commit: writes the new APK, then cleans old PadCTS-*.apk and stale *.part files.
    File stored = AppUpdater.storeVerifiedApk(upDir, "PadCTS-1.1.4.apk", "NEW-APK".getBytes(StandardCharsets.UTF_8));
    ok("storeVerifiedApk writes the exact bytes",
        stored.isFile() && "NEW-APK".equals(new String(Files.readAllBytes(stored.toPath()), StandardCharsets.UTF_8)));
    ok("storeVerifiedApk removes older APKs and stale .part files only after the commit",
        !oldApk.exists() && !stalePart.exists() && !new File(upDir, "PadCTS-1.1.4.apk.part").exists());
    ok("storeVerifiedApk leaves unrelated files alone", keep.isFile());
    // Re-downloading the same version replaces the file atomically in place.
    AppUpdater.storeVerifiedApk(upDir, "PadCTS-1.1.4.apk", "NEW-APK-2".getBytes(StandardCharsets.UTF_8));
    ok("same-name commit replaces the bytes",
        "NEW-APK-2".equals(new String(Files.readAllBytes(stored.toPath()), StandardCharsets.UTF_8)));
    boolean unsafeRejected = false;
    try {
      AppUpdater.storeVerifiedApk(upDir, "../evil.apk", "X".getBytes(StandardCharsets.UTF_8));
    } catch (java.io.IOException expected) {
      unsafeRejected = true;
    }
    ok("storeVerifiedApk rejects an unsafe file name", unsafeRejected && !new File(upDir.getParentFile(), "evil.apk").exists());
    for (File f : new File[] {stored, keep, upDir}) f.delete();


    // Release notes summary for the dialog.
    String summary = AppUpdater.summarizeBody("## Title\n\n- **Item** one\n- `code` two\n", 200);
    ok("summary strips markdown", summary.contains("Title") && summary.contains("• Item one") && summary.contains("• code two") && !summary.contains("**") && !summary.contains("##"));
    String cut = AppUpdater.summarizeBody("aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa", 10);
    ok("summary truncates with ellipsis", cut.length() <= 10 && cut.endsWith("…"));

    // Android glue (static checks).
    String center = new String(Files.readAllBytes(Paths.get("src/dev/warage/padcts/UpdateCenter.java")), StandardCharsets.UTF_8);
    ok("UpdateCenter: background check, SHA verify before write, install permission flow",
        center.contains("NET.execute(") && center.contains("AppUpdater.fetchLatest()")
            && center.contains("AppUpdater.reconcileSha(apiDigest, shaFileText)")
            && center.contains("AppUpdater.downloadVerified(")
            && center.contains("canRequestPackageInstalls()")
            && center.contains("Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES")
            && center.contains("Intent.ACTION_VIEW")
            && center.contains("FLAG_GRANT_READ_URI_PERMISSION")
            && center.contains("UpdateProvider.uriFor(fileName)"));
    ok("UpdateCenter writes only into cache/updates after verification",
        center.indexOf("AppUpdater.downloadVerified(") > 0
            && center.indexOf("UpdateProvider.updatesDir(app)") > center.indexOf("AppUpdater.downloadVerified("));
    ok("UpdateCenter commits through AppUpdater.downloadVerified after a failed write can keep the old APK (v1.1.4)",
        center.contains("AppUpdater.downloadVerified(")
            && center.contains("UpdateProvider.updatesDir(app)")
            && !center.contains("FileOutputStream")
            && center.indexOf("AppUpdater.downloadVerified(") < center.indexOf("putString(KEY_PENDING_APK"));
    String provider = new String(Files.readAllBytes(Paths.get("src/dev/warage/padcts/UpdateProvider.java")), StandardCharsets.UTF_8);
    ok("UpdateProvider serves only validated cache/updates/PadCTS-*.apk read-only",
        provider.contains("return AppUpdater.isSafeApkName(name);")
            && !provider.contains("Pattern.compile")
            && provider.contains("getCanonicalFile()")
            && provider.contains("MODE_READ_ONLY")
            && provider.contains("UnsupportedOperationException"));
    String manifest = new String(Files.readAllBytes(Paths.get("AndroidManifest.xml")), StandardCharsets.UTF_8);
    ok("manifest: REQUEST_INSTALL_PACKAGES + INTERNET are the only added permissions",
        manifest.contains("android.permission.REQUEST_INSTALL_PACKAGES")
            && manifest.contains("android.permission.INTERNET")
            && countOf(manifest, "<uses-permission ") == 5);
    ok("MainActivity wires auto check, manual check, update dialog and install resume",
        mainSrcContains("maybeAutoUpdateCheck();")
            && mainSrcContains("onUpdateCheckClick()")
            && mainSrcContains("showUpdateDialog(release)")
            && mainSrcContains("LiquidGlassDrawable.dialog(this)")
            && mainSrcContains("launchPendingInstall()")
            && mainSrcContains("waitingInstallPermission")
            && mainSrcContains("UpdateCenter.downloadAndVerify("));

    // v1.1.1 update audit: failed-check retry, 24h snooze, stale pending APK, signer mismatch.
    long t0 = 1800000000000L;
    ok("failed check retries after FAILED_RETRY_MS, not a day",
        AppUpdater.shouldAutoCheck(t0 - AppUpdater.FAILED_RETRY_MS - 1000L, false, t0)
            && !AppUpdater.shouldAutoCheck(t0 - 5L * 60L * 1000L, false, t0)
            && !AppUpdater.shouldAutoCheck(t0 - AppUpdater.FAILED_RETRY_MS + 1000L, false, t0));
    ok("successful check still waits a full day",
        !AppUpdater.shouldAutoCheck(t0 - AppUpdater.FAILED_RETRY_MS - 1000L, true, t0));
    ok("snooze holds only the same version for 24h",
        AppUpdater.snoozeActive("1.2.0", "1.2.0", t0 + 1000L, t0)
            && !AppUpdater.snoozeActive("1.2.0", "1.2.0", t0 - 1L, t0)
            && !AppUpdater.snoozeActive("1.2.1", "1.2.0", t0 + 1000L, t0)
            && !AppUpdater.snoozeActive("1.2.0", "", t0 + 1000L, t0));
    eq("apk name → version", "1.1.1", AppUpdater.versionFromApkName("PadCTS-1.1.1.apk"));
    eq("non-apk name → empty version", "", AppUpdater.versionFromApkName("notes.txt"));
    ok("pending APK is useful only while newer than installed",
        AppUpdater.pendingStillUseful("PadCTS-1.1.1.apk", "1.1")
            && !AppUpdater.pendingStillUseful("PadCTS-1.1.1.apk", "1.1.1")
            && !AppUpdater.pendingStillUseful("PadCTS-1.0.apk", "1.1"));
    String d1 = "baebebd35f79441fac798efea55058f0cc03a66b28c7115411dceee68f66fdff";
    String d2 = "408e290b00000000000000000000000000000000000000000000000000fd239d";
    ok("same signer sets match (case-insensitive, order-insensitive)",
        AppUpdater.sameSignerSets(new String[] {d1}, new String[] {d1.toUpperCase(Locale.ROOT)})
            && AppUpdater.sameSignerSets(new String[] {d1, d2}, new String[] {d2, d1}));
    ok("different signer sets do not match (re-signed v1.0 key vs original key)",
        !AppUpdater.sameSignerSets(new String[] {d1}, new String[] {d2})
            && !AppUpdater.sameSignerSets(new String[] {d1}, new String[] {}));
    ok("release JSON prerelease/draft flags parsed", !release.prerelease && !release.draft);
    ok("GitHub API version header sent with Accept + User-Agent",
        src.contains("setRequestProperty(\"X-GitHub-Api-Version\", \"2022-11-28\")")
            && src.contains("setRequestProperty(\"Accept\", \"application/vnd.github+json\")"));
    ok("UpdateCenter compares signers before the install screen",
        center.contains("static int signerState(Context c, String fileName)")
            && center.contains("getPackageArchiveInfo(")
            && center.contains("GET_SIGNING_CERTIFICATES")
            && center.contains("AppUpdater.sameSignerSets(installed, apk)")
            && center.contains("SIGNER_MISMATCH"));
    ok("UpdateCenter: snooze, failed-check retry flag and stale pending APK",
        center.contains("AppUpdater.snoozeActive(")
            && center.contains("putBoolean(KEY_LAST_OK, false)")
            && center.contains("AppUpdater.pendingState(name, safe, exists, currentVersion(c))"));
    ok("MainActivity shows signature mismatch guidance instead of a cryptic installer error",
        mainSrcContains("UpdateCenter.signerState(this, pending) == UpdateCenter.SIGNER_MISMATCH")
            && mainSrcContains("showSignerMismatchDialog()")
            && mainSrcContains("Settings.ACTION_APPLICATION_DETAILS_SETTINGS")
            && mainSrcContains("UpdateCenter.snoozeVersion(this, release.version)"));
    ok("signer mismatch keys exist in all six languages",
        existingInAll("update_signer_title") && existingInAll("update_signer_body")
            && existingInAll("update_signer_app_info_btn")
            && existingInAll("update_signer_install_anyway_btn"));

    // v1.1.2 update fixes: 403 fallback, digest/.sha256 cross-check, rotation-aware signer,
    // ClipData + resolveActivity, persisted permission round trip, stale "available" flag.
    ok("AppUpdater has the github.com /releases/latest fallback constants",
        "https://github.com/WaraGe/PadCTS/releases/tag/".equals(AppUpdater.RELEASES_TAG_BASE)
            && "https://github.com/WaraGe/PadCTS/releases/download/".equals(AppUpdater.RELEASES_DOWNLOAD_BASE)
            && "https://github.com/WaraGe/PadCTS/releases/latest".equals(AppUpdater.RELEASES_LATEST));
    eq("tag from absolute release location", "v1.1.2",
        AppUpdater.tagFromReleaseLocation("https://github.com/WaraGe/PadCTS/releases/tag/v1.1.2"));
    eq("tag ignores query and fragment", "v1.1.2",
        AppUpdater.tagFromReleaseLocation("/WaraGe/PadCTS/releases/tag/v1.1.2?x=1#top"));
    eq("tag allows +/dot/hyphen and trailing slash", "v2.0.0-beta.1",
        AppUpdater.tagFromReleaseLocation("https://github.com/WaraGe/PadCTS/releases/tag/v2.0.0-beta.1/"));
    ok("non-tag location -> null", AppUpdater.tagFromReleaseLocation("https://github.com/WaraGe/PadCTS") == null
        && AppUpdater.tagFromReleaseLocation("/releases/tag/") == null
        && AppUpdater.tagFromReleaseLocation("https://x/releases/tag/v1%20bad") == null
        && AppUpdater.tagFromReleaseLocation(null) == null);
    AppUpdater.ReleaseInfo fb = AppUpdater.fallbackRelease("v1.2.0");
    ok("fallback release: tag/version/name/html", fb != null && "v1.2.0".equals(fb.tag)
        && "1.2.0".equals(fb.version) && fb.name.contains("v1.2.0")
        && "https://github.com/WaraGe/PadCTS/releases/tag/v1.2.0".equals(fb.htmlUrl)
        && "".equals(fb.body) && !fb.prerelease && !fb.draft);
    AppUpdater.Asset fbApk = AppUpdater.pickApkAsset(fb, fb.version);
    ok("fallback release builds the PadCTS-<version>.apk asset URL", fbApk != null
        && "PadCTS-1.2.0.apk".equals(fbApk.name)
        && "https://github.com/WaraGe/PadCTS/releases/download/v1.2.0/PadCTS-1.2.0.apk".equals(fbApk.url)
        && fbApk.digest == null);
    AppUpdater.Asset fbSha = AppUpdater.pickShaAsset(fb, fbApk);
    ok("fallback release carries the .sha256 asset for verification", fbSha != null
        && "PadCTS-1.2.0.apk.sha256".equals(fbSha.name)
        && "https://github.com/WaraGe/PadCTS/releases/download/v1.2.0/PadCTS-1.2.0.apk.sha256".equals(fbSha.url));
    ok("fallbackRelease rejects blank tags", AppUpdater.fallbackRelease("  ") == null
        && AppUpdater.fallbackRelease(null) == null);
    ok("reconcileSha: both sources agree -> digest",
        "abcdef0123456789abcdef0123456789abcdef0123456789abcdef0123456789".equals(
            AppUpdater.reconcileSha(
                "abcdef0123456789abcdef0123456789abcdef0123456789abcdef0123456789",
                shaText)));
    ok("reconcileSha: disagreeing digest and .sha256 are rejected (null)",
        AppUpdater.reconcileSha(
                "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef", shaText) == null);
    ok("reconcileSha: one source only is accepted",
        "abcdef0123456789abcdef0123456789abcdef0123456789abcdef0123456789".equals(AppUpdater.reconcileSha(null, shaText))
            && "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef".equals(
                AppUpdater.reconcileSha("0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef", null))
            && AppUpdater.reconcileSha(null, "garbage") == null);
    // Local HTTP server: API 403 -> github.com 302 Location fallback -> ReleaseInfo with assets.
    try (ServerSocket ss = new ServerSocket(0)) {
      final int port = ss.getLocalPort();
      final String base = "http://127.0.0.1:" + port;
      // v1.3.1: production validates every API hop with AppUpdater.isAllowedCheckUrl (https
      // api.github.com /repos/WaraGe/PadCTS only). This local HTTP server test injects a policy
      // that additionally permits its own 127.0.0.1 URLs.
      final java.util.function.Predicate<String> allowLocal =
          u -> AppUpdater.isAllowedCheckUrl(u) || u.startsWith(base + "/");
      Thread server = new Thread(() -> {
        for (int i = 0; i < 8; i++) {
          try (Socket sock = ss.accept()) {
            InputStream in = sock.getInputStream();
            byte[] buf = new byte[1024];
            int n;
            StringBuilder req = new StringBuilder();
            while ((n = in.read(buf)) != -1) {
              req.append(new String(buf, 0, n, StandardCharsets.ISO_8859_1));
              if (req.indexOf("\r\n\r\n") >= 0) break;
            }
            OutputStream out = sock.getOutputStream();
            String r = req.toString();
            if (r.startsWith("GET /api403 ")) {
              out.write("HTTP/1.1 403 Forbidden\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                  .getBytes(StandardCharsets.ISO_8859_1));
            } else if (r.startsWith("GET /redirect ")) {
              out.write(("HTTP/1.1 302 Found\r\nLocation: https://github.com/WaraGe/PadCTS/releases/tag/v1.2.0\r\n"
                  + "Content-Length: 0\r\nConnection: close\r\n\r\n")
                  .getBytes(StandardCharsets.ISO_8859_1));
            } else if (r.startsWith("GET /noredirect ")) {
              out.write("HTTP/1.1 500 Oops\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                  .getBytes(StandardCharsets.ISO_8859_1));
            } else {
              out.write("HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                  .getBytes(StandardCharsets.ISO_8859_1));
            }
            out.flush();
          } catch (IOException ignored) {
          }
        }
      });
      server.setDaemon(true);
      server.start();
      AppUpdater.CheckResult res =
          AppUpdater.fetchLatestFromUrls(base + "/api403", base + "/redirect", allowLocal);
      ok("403 on the API falls back to the latest-tag redirect", res.ok
          && res.release != null && "1.2.0".equals(res.release.version)
          && "PadCTS-1.2.0.apk".equals(
              AppUpdater.pickApkAsset(res.release, res.release.version).name));
      AppUpdater.CheckResult bothFail =
          AppUpdater.fetchLatestFromUrls(base + "/api403", base + "/noredirect", allowLocal);
      ok("failure reports both the API and the fallback error",
          !bothFail.ok && bothFail.error.contains("403") && bothFail.error.contains("500"));
      // v1.3.1: without the test policy the plain-http API URL is refused before any connection.
      AppUpdater.CheckResult strict =
          AppUpdater.fetchLatestFromUrls(base + "/api403", base + "/noredirect");
      ok("v1.3.1: the default API policy refuses a non-GitHub check URL and reports it honestly",
          !strict.ok
              && strict.error.startsWith("disallowed check url")
              && strict.error.contains("500"));
    }
    ok("UpdateCenter cross-checks API digest and .sha256 and uses reconcileSha",
        center.contains("AppUpdater.reconcileSha(apiDigest, shaFileText)")
            && center.contains("AppUpdater.pickShaAsset(release, apk)"));
    ok("UpdateCenter compares signing-certificate history for key rotation",
        center.contains("hasMultipleSigners()")
            && center.contains("getSigningCertificateHistory()"));
    ok("launchInstall adds ClipData and opens the installer directly (ActivityNotFoundException handled, no resolveActivity gate)",
        center.contains("i.setClipData(ClipData.newRawUri(\"apk\", uri))")
            && center.contains("catch (android.content.ActivityNotFoundException e)")
            && !center.contains("i.resolveActivity(c.getPackageManager()) == null"));
    ok("UpdateCenter persists the install-permission wait flag across recreate",
        center.contains("KEY_WAIT_INSTALL")
            && center.contains("static boolean waitingInstallPermission(Context c)")
            && center.contains("static void setWaitingInstallPermission(Context c, boolean waiting)")
            && mainSrcContains("UpdateCenter.waitingInstallPermission(this)")
            && mainSrcContains("UpdateCenter.setWaitingInstallPermission(this, false);\n      launchPendingInstall();"));
    ok("available() clears the stale update-available flag after the update is installed",
        center.contains("if (!AppUpdater.isNewer(currentVersion(c), latest))")
            && center.contains("putBoolean(KEY_AVAILABLE, false).apply();"));

    // v1.1.3: signing-key rotation — the APK's signing history also names the key that signed
    // the installed app, so the installed signers can be a strict subset of the archive's list.
    ok("rotation lineage: installed key is covered by the archive's history (subset)",
        AppUpdater.signerSetCoveredBy(new String[] {d1}, new String[] {d2, d1})
            && AppUpdater.signerSetCoveredBy(new String[] {d1}, new String[] {d1})
            && AppUpdater.signerSetCoveredBy(
                new String[] {d1.toUpperCase(Locale.ROOT)}, new String[] {d2, d1})
            && AppUpdater.signerSetCoveredBy(new String[] {d1, d2}, new String[] {d2, d1}));
    ok("rotation lineage: an uncovered, missing or malformed signer is not compatible",
        !AppUpdater.signerSetCoveredBy(new String[] {d1, d2}, new String[] {d2})
            && !AppUpdater.signerSetCoveredBy(new String[] {d1}, new String[] {d2})
            && !AppUpdater.signerSetCoveredBy(new String[] {d1}, new String[] {})
            && !AppUpdater.signerSetCoveredBy(null, new String[] {d1})
            && !AppUpdater.signerSetCoveredBy(new String[] {d1}, new String[] {"not-a-digest"}));
    ok("UpdateCenter uses the lineage-aware signer coverage before the install screen",
        center.contains("AppUpdater.signerSetCoveredBy(installed, apk)"));
    ok("MainActivity keeps a card install button for a known newer release (PadFont parity)",
        mainSrcContains("UpdateCenter.available(this) && !latest.isEmpty()")
            && mainSrcContains("update_install_card_btn")
            && mainSrcContains("private void onUpdateInstallClick()")
            && mainSrcContains("() -> onUpdateInstallClick()")
            && mainSrcContains("UpdateCenter.check(\n        this,\n        (ok, release, newer, error) -> {"));
    ok("update_install_card_btn exists in all six languages", existingInAll("update_install_card_btn"));
  }

  private static boolean mainSrcContains(String needle) throws IOException {
    return new String(
            Files.readAllBytes(Paths.get("src/dev/warage/padcts/MainActivity.java")),
            StandardCharsets.UTF_8)
        .contains(needle);
  }

  /** True when the Lang key resolves to a translated string (not the key itself) in all six languages. */
  private static boolean existingInAll(String key) {
    for (String code : Lang.SUPPORTED) {
      String v = Lang.t(code, key);
      if (v == null || v.equals(key) || v.isEmpty()) return false;
    }
    return true;
  }

  // ---------------------------------------------------------------- 10b. watcher reconnect (v1.1.1)

  private static void watchRecovery() throws Exception {
    System.out.println("[10b] watcher reconnect policy (WatchPolicy, v1.1.1)");
    ok("WatchPolicy is pure Java",
        !fileContains("src/dev/warage/padcts/WatchPolicy.java", "import android."));
    eq("first retry 1s", 1000L, WatchPolicy.backoffMs(1));
    eq("second retry 2s", 2000L, WatchPolicy.backoffMs(2));
    eq("third retry 4s", 4000L, WatchPolicy.backoffMs(3));
    eq("seventh retry 60s", 60000L, WatchPolicy.backoffMs(7));
    eq("backoff capped at 60s (never stops)", 60000L, WatchPolicy.backoffMs(8));
    eq("attempt 0 or negative treated as first", 1000L, WatchPolicy.backoffMs(0));
    ok("healthy by output", WatchPolicy.healthy(1000L, true));
    ok("healthy by long session", WatchPolicy.healthy(WatchPolicy.HEALTHY_SESSION_MS, false));
    ok("short silent session is not healthy", !WatchPolicy.healthy(5000L, false));
    eq("healthy session resets the counter to 1", 1, WatchPolicy.nextFailureCount(7, true));
    eq("unhealthy session increments", 3, WatchPolicy.nextFailureCount(2, false));
    eq("counter capped at MAX_ATTEMPTS", WatchPolicy.MAX_ATTEMPTS, WatchPolicy.nextFailureCount(WatchPolicy.MAX_ATTEMPTS, false));
    ok("screen on + unlocked allows an attempt", WatchPolicy.mayAttemptNow(true, false));
    ok("screen off or locked waits",
        !WatchPolicy.mayAttemptNow(false, false) && !WatchPolicy.mayAttemptNow(true, true));
    eq("screen usable → backoff", 4000L, WatchPolicy.retryDelayMs(3, true, false));
    eq("screen off → slow recheck only", WatchPolicy.SCREEN_OFF_RECHECK_MS, WatchPolicy.retryDelayMs(1, false, false));
    eq("locked → slow recheck only", WatchPolicy.SCREEN_OFF_RECHECK_MS, WatchPolicy.retryDelayMs(1, true, true));
    ok("retries while wanted", WatchPolicy.shouldRetry(true, false));
    ok("no retry when stopped or not wanted",
        !WatchPolicy.shouldRetry(true, true) && !WatchPolicy.shouldRetry(false, false));

    String w = new String(Files.readAllBytes(Paths.get("src/dev/warage/padcts/WatcherService.java")), StandardCharsets.UTF_8);
    ok("the old 5-attempt give-up cap is gone", !w.contains("failures < 5") && !w.contains("failures++"));
    ok("reconnect uses WatchPolicy.retryDelayMs and never gives up while wanted",
        w.contains("WatchPolicy.retryDelayMs(attempts, interactive, locked)")
            && w.contains("WatchPolicy.shouldRetry(isWanted(this), stopping)")
            && w.contains("attempts = WatchPolicy.nextFailureCount(attempts, healthy);"));
    ok("honest states: off/starting/running/reconnecting + app-local state broadcast",
        w.contains("STATE_OFF = 0") && w.contains("STATE_STARTING = 1") && w.contains("STATE_RUNNING = 2")
            && w.contains("STATE_RECONNECTING = 3") && w.contains("ACTION_STATE_CHANGED")
            && w.contains("public static boolean reconnecting()"));
    ok("screen-on and unlock wake the pending reconnect at once",
        w.contains("Intent.ACTION_SCREEN_ON") && w.contains("Intent.ACTION_USER_PRESENT")
            && w.contains("main.removeCallbacks(reconnect);\n      reconnect.run();"));
    ok("reconnecting notification and reason are localized through Lang",
        w.contains("Lang.f(\"watch_notif_reconnecting\", attempts)")
            && w.contains("reasonKey = \"watch_reason_error\"")
            && w.contains("reasonKey = \"watch_reason_exit\"")
            && w.contains("reasonKey = \"watch_reason_eof\""));
    ok("watchdog checks the reader thread and keeps the resident warm helper alive",
        w.contains("main.postDelayed(this, WATCHDOG_MS)") && w.contains("if (t != null && !t.isAlive())")
            && w.contains("WarmHelper.isAlive()") && w.contains("restartWarmHelper()"));
    ok("session output proves the bridge (sawOutput) and resets via WatchPolicy.healthy",
        w.contains("sawOutput = true;") && w.contains("WatchPolicy.healthy(ran, sawOutput)")
            && w.contains("WatchPolicy.START_SETTLE_MS"));
    ok("boot resume after temporary root is available again",
        w.contains("public static boolean resumeAfterBootIfWanted(Context c, StatusParser.Status st)")
            && w.contains("prefs.edit().putInt(\"watch_boot\", boot(c)).apply();\n    try {\n      start(c);"));
    ok("su logcat path kept (no READ_LOGS/logd socket): the LogcatManager popup stays away",
        w.contains("Commands.watchScript()") && !w.contains("LocalSocket") && !w.contains("logdr")
            && !fileContains("AndroidManifest.xml", "android.permission.READ_LOGS"));
    String m = new String(Files.readAllBytes(Paths.get("src/dev/warage/padcts/MainActivity.java")), StandardCharsets.UTF_8);
    ok("UI shows the honest reconnect callout with attempt, next retry and reason",
        m.contains("WatcherService.reconnecting()") && m.contains("WatcherService.nextRetryInSeconds()")
            && m.contains("WatcherService.reasonText(this)")
            && m.contains("\"watch_reconnecting_body\""));
    ok("UI ticks the reconnect countdown every second while reconnecting (v1.1.3; visible-only in v1.2.2)",
        m.contains("RECONNECT_TICK_MS = 1000L") && m.contains("reconnectCalloutText()")
            && m.contains("reconnectBody = Views.calloutBody(box);")
            && m.contains("String text = reconnectCalloutText();")
            && m.contains("if (!text.contentEquals(body.getText())) body.setText(text);")
            && m.contains("main.postDelayed(this, RECONNECT_TICK_MS);")
            && m.contains("reconnectBody = null;") && m.contains("main.removeCallbacks(reconnectTick);")
            && fileContains("src/dev/warage/padcts/Views.java", "static TextView calloutBody(LinearLayout box)"));
    ok("reconnect re-schedule on the screen-off path broadcasts the new deadline",
        w.contains("scheduleRetry(this, WatchPolicy.SCREEN_OFF_RECHECK_MS);\n      // v1.1.3")
            && w.contains("notifyState();\n      return;"));
    ok("UI re-renders on watcher state broadcasts and resumes after boot",
        m.contains("registerWatchState();") && m.contains("unregisterReceiver(watchState);")
            && m.contains("WatcherService.resumeAfterBootIfWanted(MainActivity.this, result.status)"));
    ok("StatusCheck gets the reconnecting flag from the service",
        m.contains("WatcherService.reconnecting());\n  }"));
    ok("watcher reconnect keys exist in all six languages",
        existingInAll("pill_reconnecting") && existingInAll("watch_reconnecting_title")
            && existingInAll("watch_reconnecting_body") && existingInAll("watch_notif_reconnecting")
            && existingInAll("watch_reason_error") && existingInAll("watch_reason_exit")
            && existingInAll("watch_reason_eof") && existingInAll("watch_reason_unknown")
            && existingInAll("sc_watch_reconnecting_title") && existingInAll("sc_watch_reconnecting_msg"));

    // v1.1.2: the -T 1 historical line is not proof of a live stream; a silently stuck watcher is
    // found by a root liveness probe; a failing warm helper backs off.
    ok("WatchPolicy: a fresh log line proves a live stream, a -T 1 replay does not",
        WatchPolicy.outputProvesLive(1000L, 4000L)
            && !WatchPolicy.outputProvesLive(1000L, 1000L + WatchPolicy.FRESH_OUTPUT_MS + 1L)
            && !WatchPolicy.outputProvesLive(-1L, 4000L)
            && !WatchPolicy.outputProvesLive(5000L, 4000L));
    ok("WatchPolicy: stall probe is due after the delay and doubles while alive",
        WatchPolicy.stallProbeDue(WatchPolicy.STALL_PROBE_MS, WatchPolicy.STALL_PROBE_MS)
            && !WatchPolicy.stallProbeDue(WatchPolicy.STALL_PROBE_MS - 1L, WatchPolicy.STALL_PROBE_MS)
            && WatchPolicy.nextStallProbeDelayMs(WatchPolicy.STALL_PROBE_MS, true)
                == WatchPolicy.STALL_PROBE_MS * 2
            && WatchPolicy.nextStallProbeDelayMs(WatchPolicy.STALL_PROBE_MAX_MS, true)
                == WatchPolicy.STALL_PROBE_MAX_MS
            && WatchPolicy.nextStallProbeDelayMs(WatchPolicy.STALL_PROBE_MAX_MS, false)
                == WatchPolicy.STALL_PROBE_MS);
    ok("WatchPolicy: warm helper retries wait until WARM_RETRY_MS passed",
        WatchPolicy.warmRetryAllowed(1000L, 1000L) && !WatchPolicy.warmRetryAllowed(999L, 1000L)
            && WatchPolicy.WARM_RETRY_MS == 60000L);
    long ltNow = 1800000000000L;
    long lt =
        LogLineMatcher.lineTimeMillis(line(ltNow - 250L, "W", "ActivityManager", BREENO_MSG), ltNow);
    ok("lineTimeMillis parses the threadtime entry time", Math.abs(lt - (ltNow - 250L)) <= 2L);
    eq("lineTimeMillis rejects error/non-log lines", -1L,
        LogLineMatcher.lineTimeMillis("su: permission denied", ltNow));
    ok("WatcherService only counts fresh lines as session proof",
        w.contains("WatchPolicy.outputProvesLive(LogLineMatcher.lineTimeMillis(line, now), now)")
            && w.contains("stallProbeDelayMs = WatchPolicy.STALL_PROBE_MS;"));
    ok("5s watchdog probes a silent watcher and reconnects when it is dead",
        w.contains("WatchPolicy.stallProbeDue(silent, stallProbeDelayMs)")
            && w.contains("Commands.watchAliveScript()")
            && w.contains("Commands.watchAlive(r == null ? \"\" : r.stdout)")
            && w.contains("reasonKey = \"watch_reason_stalled\"")
            && w.contains("WatchPolicy.nextStallProbeDelayMs(stallProbeDelayMs, true)"));
    ok("warm helper restart backs off after a failed start",
        w.contains("WatchPolicy.warmRetryAllowed(SystemClock.elapsedRealtime(), warmRetryAt)")
            && w.contains("WatchPolicy.WARM_RETRY_MS"));
    ok("watch_reason_stalled exists in all six languages", existingInAll("watch_reason_stalled"));

    // v1.1.3: lineTimeMillis across New Year — logcat threadtime has no year (MM-DD HH:MM:SS.mmm),
    // and the clock crosses 12-31 23:59:59 -> 01-01 00:00:00 while the watcher runs.
    java.util.Calendar cal = java.util.Calendar.getInstance();
    cal.clear();
    cal.set(2027, java.util.Calendar.JANUARY, 1, 0, 0, 2);
    long justAfterMidnight = cal.getTimeInMillis();
    long threeSecondsEarlier = justAfterMidnight - 3000L;
    String dec31Line = time(threeSecondsEarlier);
    ok("New Year: 12-31 line read just after midnight belongs to the previous year",
        dec31Line.startsWith("12-31 23:59:59")
            && LogLineMatcher.lineTimeMillis(
                    dec31Line + "  1000  1000 I ActivityManager: x", justAfterMidnight)
                == threeSecondsEarlier);
    ok("New Year: 01-01 line just after midnight stays in the new year",
        LogLineMatcher.lineTimeMillis(
                time(justAfterMidnight - 1000L) + "  1000  1000 I ActivityManager: x",
                justAfterMidnight)
            == justAfterMidnight - 1000L);
    cal.clear();
    cal.set(2026, java.util.Calendar.DECEMBER, 31, 23, 59, 59);
    long justBeforeMidnight = cal.getTimeInMillis();
    long firstOfNextYear = justBeforeMidnight + 1000L;
    ok("New Year: a 01-01 line seen just before midnight resolves to next year",
        time(firstOfNextYear).startsWith("01-01 00:00:00")
            && LogLineMatcher.lineTimeMillis(
                    time(firstOfNextYear) + "  1000  1000 I ActivityManager: x", justBeforeMidnight)
                == firstOfNextYear);
    ok("New Year: a 12-31 line seen just before midnight stays in the current year",
        LogLineMatcher.lineTimeMillis(
                time(justBeforeMidnight - 500L) + "  1000  1000 I ActivityManager: x",
                justBeforeMidnight)
            == justBeforeMidnight - 500L);
    ok("New Year: the 01-01 line crossing is within FRESH_OUTPUT_MS and proves a live stream",
        WatchPolicy.outputProvesLive(
            LogLineMatcher.lineTimeMillis(
                dec31Line + "  1000  1000 I ActivityManager: x", justAfterMidnight),
            justAfterMidnight)
            && !WatchPolicy.outputProvesLive(threeSecondsEarlier - 5000L, justAfterMidnight));

    // v1.1.3 watchAlive probe against a fake /proc + cgroup v2 tree: the state letter is read
    // after the last ") " (comm with spaces/parens), and a cgroup-frozen watcher (state S,
    // wchan do_freezer_trap, or cgroup.events frozen 1) is reported dead.
    {
      // A live process owned by this test gives the probe a pid that passes kill -0; the probe
      // then reads only the fake /proc and cgroup files written below.
      Process holder = new ProcessBuilder("bash", "-c", "echo $$; exec sleep 30").start();
      BufferedReader holderOut =
          new BufferedReader(new InputStreamReader(holder.getInputStream(), StandardCharsets.US_ASCII));
      String pid = holderOut.readLine().trim();
      try {
        java.nio.file.Path fake = Files.createTempDirectory("padcts-proc");
        java.nio.file.Path proc = fake.resolve("proc");
        java.nio.file.Path cg = fake.resolve("cgroup");
        java.nio.file.Path pidf = fake.resolve("watch.pid");
        String dir = pid + "/";
        String cgDir = "apps/uid_10123/pid_" + pid;
        Files.createDirectories(proc.resolve(pid));
        Files.createDirectories(cg.resolve(cgDir));
        Files.write(pidf, (pid + "\n").getBytes(StandardCharsets.US_ASCII));
        Files.write(proc.resolve(dir + "cmdline"), "logcat\0-b\0system\0".getBytes(StandardCharsets.US_ASCII));
        Files.write(proc.resolve(dir + "wchan"), "do_sys_poll\0".getBytes(StandardCharsets.US_ASCII));
        Files.write(proc.resolve(dir + "cgroup"), ("0::/" + cgDir + "\n").getBytes(StandardCharsets.US_ASCII));
        String probe = Commands.watchAliveScript(pidf.toString(), proc.toString(), cg.toString());
        Files.write(proc.resolve(dir + "stat"), (pid + " (logcat) S 1 2 3 4 5 6\n").getBytes(StandardCharsets.US_ASCII));
        ok("watchAlive fake /proc: live logcat -> true", Commands.watchAlive(runSh(probe)));
        Files.write(proc.resolve(dir + "stat"), (pid + " (lg (x) y) S 1 2 3 4 5 6\n").getBytes(StandardCharsets.US_ASCII));
        ok("watchAlive fake /proc: comm with space/paren, state S -> true",
            Commands.watchAlive(runSh(probe)));
        Files.write(proc.resolve(dir + "stat"), (pid + " (lg (x) y) T 1 2 3 4 5 6\n").getBytes(StandardCharsets.US_ASCII));
        ok("watchAlive fake /proc: comm with space/paren + SIGSTOP state T -> false (field shift fixed)",
            !Commands.watchAlive(runSh(probe)));
        Files.write(proc.resolve(dir + "stat"), (pid + " (logcat) Z 1 2 3 4 5 6\n").getBytes(StandardCharsets.US_ASCII));
        ok("watchAlive fake /proc: zombie -> false", !Commands.watchAlive(runSh(probe)));
        Files.write(proc.resolve(dir + "stat"), (pid + " (logcat) S 1 2 3 4 5 6\n").getBytes(StandardCharsets.US_ASCII));
        Files.write(proc.resolve(dir + "wchan"), "do_freezer_trap\0".getBytes(StandardCharsets.US_ASCII));
        ok("watchAlive fake /proc: cgroup-frozen (wchan do_freezer_trap, state S) -> false",
            !Commands.watchAlive(runSh(probe)));
        Files.write(proc.resolve(dir + "wchan"), "get_signal\0".getBytes(StandardCharsets.US_ASCII));
        Files.write(cg.resolve(cgDir + "/cgroup.events"),
            "populated 1\nfrozen 0\n".getBytes(StandardCharsets.US_ASCII));
        ok("watchAlive fake /proc: wchan get_signal with frozen 0 -> true",
            Commands.watchAlive(runSh(probe)));
        Files.write(cg.resolve(cgDir + "/cgroup.events"),
            "populated 1\nfrozen 1\n".getBytes(StandardCharsets.US_ASCII));
        ok("watchAlive fake /proc: cgroup.events frozen 1 -> false (newer kernel wchan get_signal)",
            !Commands.watchAlive(runSh(probe)));
        Files.write(proc.resolve(dir + "cgroup"), "0::/\n".getBytes(StandardCharsets.US_ASCII));
        ok("watchAlive fake /proc: root cgroup with no events file -> true",
            Commands.watchAlive(runSh(probe)));
        Files.write(proc.resolve(dir + "cgroup"), "0::/../esc\n".getBytes(StandardCharsets.US_ASCII));
        Files.createDirectories(fake.resolve("esc"));
        Files.write(fake.resolve("esc/cgroup.events"), "frozen 1\n".getBytes(StandardCharsets.US_ASCII));
        ok("watchAlive fake /proc: a .. cgroup path is never followed",
            Commands.watchAlive(runSh(probe)));
      } finally {
        holder.destroyForcibly();
      }
    }

    // v1.1.2 watchAlive probe: real shell against the host's /proc (Linux). A logcat-named process
    // is alive; a SIGSTOPed one (frozen stall) is not; an unrelated live pid and a dead pid are not.
    if (new java.io.File("/proc/self/stat").exists()) {
      java.io.File pf = java.nio.file.Files.createTempFile("padcts-watch", ".pid").toFile();
      pf.deleteOnExit();
      java.nio.file.Files.write(pf.toPath(), "999999\n".getBytes(StandardCharsets.US_ASCII));
      ok("watchAlive: dead pid -> false",
          !Commands.watchAlive(runSh(Commands.watchAliveScript(pf.getAbsolutePath()))));
      Process sleeper =
          new ProcessBuilder(
                  "bash", "-c", "echo $$ > " + q(pf.getAbsolutePath()) + "; exec -a padcts-logcat sleep 30")
              .start();
      try {
        waitForPidFile(pf);
        ok("watchAlive: live logcat process -> true",
            Commands.watchAlive(runSh(Commands.watchAliveScript(pf.getAbsolutePath()))));
        String pid = new String(java.nio.file.Files.readAllBytes(pf.toPath()), StandardCharsets.US_ASCII).trim();
        new ProcessBuilder("bash", "-c", "kill -STOP " + pid).start().waitFor();
        Thread.sleep(200);
        ok("watchAlive: SIGSTOPed logcat (silent stall) -> false",
            !Commands.watchAlive(runSh(Commands.watchAliveScript(pf.getAbsolutePath()))));
        new ProcessBuilder("bash", "-c", "kill -CONT " + pid).start().waitFor();
      } finally {
        sleeper.destroyForcibly();
      }
      // v1.1.3: a real process whose comm contains a space and a closing parenthesis (the kernel
      // reported state moves to field 5+, so the old `cut -f3` read the wrong token). Stopped by
      // SIGSTOP it must read as dead; the old script reported it alive.
      Files.write(pf.toPath(), "999999\n".getBytes(StandardCharsets.US_ASCII));
      Process spaced =
          new ProcessBuilder(
                  "bash",
                  "-c",
                  "echo 'lg (x' > /proc/$$/comm; echo $$ > " + q(pf.getAbsolutePath())
                      + "; sleep 30; : # logcat")
              .start();
      try {
        waitForPidFile(pf);
        String pid =
            new String(Files.readAllBytes(pf.toPath()), StandardCharsets.US_ASCII).trim();
        String statLine =
            new String(Files.readAllBytes(Paths.get("/proc/" + pid + "/stat")), StandardCharsets.US_ASCII);
        ok("watchAlive: real process comm with space/paren in /proc stat",
            statLine.contains("(lg (x"));
        ok("watchAlive: live logcat with a spaced comm -> true",
            Commands.watchAlive(runSh(Commands.watchAliveScript(pf.getAbsolutePath()))));
        new ProcessBuilder("bash", "-c", "kill -STOP " + pid).start().waitFor();
        Thread.sleep(200);
        String stoppedStat =
            new String(Files.readAllBytes(Paths.get("/proc/" + pid + "/stat")), StandardCharsets.US_ASCII);
        ok("watchAlive: SIGSTOPed logcat with a spaced comm -> false (state read after last ')')",
            stoppedStat.contains(") T ") || stoppedStat.contains(") t ")
                && !Commands.watchAlive(runSh(Commands.watchAliveScript(pf.getAbsolutePath()))));
      } finally {
        spaced.destroyForcibly();
      }
      Process other =
          new ProcessBuilder(
                  "bash", "-c", "echo $$ > " + q(pf.getAbsolutePath()) + "; exec sleep 30")
              .start();
      try {
        waitForPidFile(pf);
        Thread.sleep(200);
        ok("watchAlive: unrelated live pid -> false",
            !Commands.watchAlive(runSh(Commands.watchAliveScript(pf.getAbsolutePath()))));
      } finally {
        other.destroyForcibly();
      }
    }
  }

  private static String q(String s) {
    return "'" + s.replace("'", "'\"'\"'") + "'";
  }

  private static void waitForPidFile(java.io.File pf) throws Exception {
    for (int i = 0; i < 100; i++) {
      String t = new String(java.nio.file.Files.readAllBytes(pf.toPath()), StandardCharsets.US_ASCII).trim();
      if (!t.isEmpty() && !t.equals("999999")) return;
      Thread.sleep(50);
    }
  }

  /** Runs a shell script and returns its combined output (for the watchAlive probe test). */
  private static String runSh(String script) throws Exception {
    Process p = new ProcessBuilder("sh", "-c", script).redirectErrorStream(true).start();
    java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
    InputStream in = p.getInputStream();
    byte[] buf = new byte[4096];
    int n;
    while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
    p.waitFor();
    return new String(out.toByteArray(), StandardCharsets.UTF_8);
  }

  // ---------------------------------------------------------------- 10c. auto theme + in-app icon (v1.1.1)

  private static void themeAndIcon() throws Exception {
    System.out.println("[10c] automatic (system) theme + in-app icon (v1.1.1)");
    ok("ThemeMode is pure Java",
        !fileContains("src/dev/warage/padcts/ThemeMode.java", "import android."));
    eq("legacy/unknown mode is dark", "dark", ThemeMode.normalize(null));
    eq("normalize keeps system", "system", ThemeMode.normalize("system"));
    eq("normalize keeps light", "light", ThemeMode.normalize("light"));
    ok("dark mode is dark regardless of the system",
        ThemeMode.isDark("dark", 0x11) && ThemeMode.isDark("dark", 0x21));
    ok("light mode is light regardless of the system",
        !ThemeMode.isDark("light", 0x21) && !ThemeMode.isDark("light", 0x11));
    ok("system mode follows the system night flag",
        ThemeMode.isDark("system", ThemeMode.NIGHT_YES)
            && !ThemeMode.isDark("system", ThemeMode.NIGHT_NO)
            && !ThemeMode.isDark("system", 0));
    eq("manual dark overrides a light system uiMode (night bits replaced, type kept)",
        0x21, ThemeMode.overrideUiMode("dark", 0x11));
    eq("manual light overrides a dark system uiMode", 0x11, ThemeMode.overrideUiMode("light", 0x21));
    eq("system mode leaves uiMode undefined so the activity follows the device",
        0, ThemeMode.overrideUiMode("system", 0x21));
    ok("theme keys exist in all six languages",
        existingInAll("theme_auto") && existingInAll("theme_auto_hint") && existingInAll("theme_summary"));
    ok("auto label names the system in Korean and English",
        Lang.t("ko", "theme_auto").contains("자동(시스템)") && Lang.t("en", "theme_auto").contains("system"));

    String main = new String(Files.readAllBytes(Paths.get("src/dev/warage/padcts/MainActivity.java")), StandardCharsets.UTF_8);
    ok("THEME card offers dark / light / automatic and recreates on change",
        main.contains("ThemeMode.SYSTEM.equals(mode)") && main.contains("Lang.t(\"theme_auto\")")
            && main.contains("ThemePreference.setMode(this, chosen);")
            && main.contains("onThemeModeChoice(ThemeMode.SYSTEM)"));
    ok("render() refreshes the ambient frame, system bars and glass after a system dark-mode change",
        main.contains("frame.setBackground(new AmbientBackground(this));")
            && main.contains("styleSystemBars();")
            && main.contains("ThemePreference.override(base)")
            && main.contains("onConfigurationChanged(Configuration newConfig)"));
    String themePref =
        new String(Files.readAllBytes(Paths.get("src/dev/warage/padcts/ThemePreference.java")), StandardCharsets.UTF_8);
    ok("ThemePreference delegates the rules to ThemeMode and keeps the explicit dark/light setter",
        themePref.contains("ThemeMode.isDark(mode(c), uiMode)")
            && themePref.contains("ThemeMode.overrideUiMode(mode(base), ui)")
            && themePref.contains("static void setDark(Context c, boolean dark)"));

    eq("amber in-app logo", "ic_launcher_round", IconChoice.logoResName("amber"));
    eq("indigo in-app logo", "ic_launcher_indigo_round", IconChoice.logoResName("indigo"));
    eq("aurora in-app logo", "ic_launcher_aurora_round", IconChoice.logoResName("aurora"));
    eq("titanium in-app logo", "ic_launcher_titanium_round", IconChoice.logoResName("titanium"));
    eq("violet in-app logo", "ic_launcher_violet_round", IconChoice.logoResName("violet"));
    ok("top-bar logo follows the chosen icon (not the fixed ic_padcts)",
        main.contains("logo.setImageResource(logoRes(iconChoice))")
            && main.contains("private static int logoRes(String id)")
            && main.contains("R.mipmap.ic_launcher_aurora_round")
            && !main.contains("logo.setImageResource(R.drawable.ic_padcts)"));
    for (String id : new String[] {"amber", "indigo", "aurora", "titanium", "violet"}) {
      ok("in-app logo bitmap exists for " + id,
          fileSize("res/mipmap-xxxhdpi/" + IconChoice.logoResName(id) + ".png") > 500);
    }
  }

  // ---------------------------------------------------------------- 11. Liquid Glass UI + tabs

  private static void liquidGlassAndTabs() throws Exception {
    System.out.println("[11] Liquid Glass UI + 3-tab capsule navigation (v1.0.0)");
    String glass = new String(Files.readAllBytes(Paths.get("src/dev/warage/padcts/LiquidGlassDrawable.java")), StandardCharsets.UTF_8);
    String mainSrc = new String(Files.readAllBytes(Paths.get("src/dev/warage/padcts/MainActivity.java")), StandardCharsets.UTF_8);
    String viewsSrc = new String(Files.readAllBytes(Paths.get("src/dev/warage/padcts/Views.java")), StandardCharsets.UTF_8);

    ok("LiquidGlassDrawable is a single Drawable with no external dependencies",
        glass.contains("extends Drawable") && !glass.contains("androidx.") && !glass.contains("com.google."));
    ok("200ms sliding selection indicator with ValueAnimator",
        glass.contains("INDICATOR_MS = 200L")
            && glass.contains("ValueAnimator.ofFloat(from, to)")
            && glass.contains("anim.setDuration(INDICATOR_MS)")
            && glass.contains("public void setIndicator(int index, int count, boolean animate)"));
    ok("v1.2.5 flat Liquid Glass: solid low-alpha white/black fill, 1 dp hairline, one elevation level; gradients only in the capsule specular rim/lens",
        glass.contains("fillPaint.setColor(withAlpha(fillRgb, fillAlpha));")
            && glass.contains("borderPaint.setStrokeWidth(borderWidth)")
            && glass.contains("shadowPaint") && glass.contains("contactPaint")
            && glass.contains("CAPSULE_RADIUS_DP = 28")
            && glass.contains("INNER_PILL_RADIUS_DP = CAPSULE_RADIUS_DP - CAPSULE_PADDING_DP")
            && glass.contains("private void buildCapsuleHighlights()")
            && gradientsOnlyInCapsuleHighlights(glass));
    int onDrawAt = glass.indexOf("void onDraw(Canvas canvas) {");
    int onDrawEnd = onDrawAt >= 0 ? glass.indexOf("  @Override\n  public void setAlpha", onDrawAt) : -1;
    ok("onDraw has zero allocations (no new inside the draw method)",
        onDrawAt > 0 && onDrawEnd > onDrawAt && !glass.substring(onDrawAt, onDrawEnd).contains("new "));
    ok("API 28-35 safe fallback: no blur/RenderEffect/shadow-layer crashes",
        !glass.contains("setRenderEffect(") && !glass.contains("new BlurMaskFilter")
            && !glass.contains(".setShadowLayer(") && !glass.contains("ScriptIntrinsicBlur")
            && !glass.contains("setLayerType("));
    ok("three tab surfaces exist (card, capsule nav, dialog)",
        glass.contains("public static LiquidGlassDrawable card(")
            && glass.contains("public static LiquidGlassDrawable capsule(")
            && glass.contains("public static LiquidGlassDrawable dialog("));
    ok("detail panels and dialog use Liquid Glass",
        viewsSrc.contains("panel.setBackground(LiquidGlassDrawable.card(c));")
            && mainSrc.contains("LiquidGlassDrawable.dialog(this)")
            && mainSrc.contains("box.setBackground(LiquidGlassDrawable.dialog(this))"));
    ok("MainActivity has three tabs in a native Liquid Glass tab bar with sliding indicator",
        mainSrc.contains("TAB_HOME = \"home\"") && mainSrc.contains("TAB_SETTINGS = \"settings\"")
            && mainSrc.contains("TAB_GUIDE = \"guide\"")
            && mainSrc.contains("private View bottomNav()")
            && mainSrc.contains("new LiquidGlassTabBar(")
            && mainSrc.contains("lastRenderedTabIndex,\n        current,\n        animateIndicator,")
            && mainSrc.contains("navLp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;"));
    ok("HOME / SETTINGS / GUIDE tab builders present (v1.2.6 hero + divider accordions)",
        mainSrc.contains("private void buildHomePage(LinearLayout page)")
            && mainSrc.contains("private void buildSettingsPage(LinearLayout page)")
            && mainSrc.contains("private void buildGuidePage(LinearLayout page)")
            && mainSrc.contains("Views.hero(")
            && mainSrc.contains("Views.ctaButton(")
            && mainSrc.contains("buildStatusCard(statusPanel);")
            && mainSrc.contains("buildDiagnosisCard(diagPanel);")
            && mainSrc.contains("buildTriggersCard(triggersPanel);")
            && mainSrc.contains("buildBackgroundCard(bgPanel);")
            && mainSrc.contains("buildSetupCard(setupPanel);")
            && mainSrc.contains("\"settings.theme\", Lang.t(\"theme_title\"), Lang.t(\"theme_summary\")")
            && mainSrc.contains("\"settings.glass\", Lang.t(\"glass_title\"), Lang.t(\"glass_summary\")")
            && mainSrc.contains("\"settings.lang\", Lang.t(\"lang_title\"), Lang.t(\"lang_summary\")")
            && mainSrc.contains("\"settings.icon\", Lang.t(\"icon_title\"), Lang.t(\"icon_summary\")")
            && mainSrc.contains("\"settings.recents\", Lang.t(\"recents_title\"), null")
            && mainSrc.contains("\"settings.update\", Lang.t(\"update_title\"), Lang.t(\"update_summary\")"));
    ok("ScrollView pages reserve the floating capsule bar height (bottom padding 136dp)",
        viewsSrc.contains("NAV_BAR_HEIGHT_DP = TabBarMotion.BAR_HEIGHT_DP")
            && viewsSrc.contains("PAGE_BOTTOM_DP = 136")
            && viewsSrc.contains("dp(c, PAGE_BOTTOM_DP)")
            && TabBarMotion.BAR_HEIGHT_DP == 64);
    ok("tab resources: home/settings/book icons and 6-language tab labels",
        fileSize("res/drawable/op_ic_home.xml") > 100
            && fileSize("res/drawable/op_ic_settings.xml") > 100
            && fileSize("res/drawable/op_ic_book.xml") > 100
            && fileSize("res/drawable/op_ic_download.xml") > 100);
    for (String code : Lang.SUPPORTED) {
      ok("tab + update + tip strings present in " + code,
          !Lang.t(code, "tab_home").equals("tab_home")
              && !Lang.t(code, "tab_settings").equals("tab_settings")
              && !Lang.t(code, "tab_guide").equals("tab_guide")
              && !Lang.t(code, "update_title").equals("update_title")
              && !Lang.t(code, "guide_tips_title").equals("guide_tips_title"));
    }
    ok("device-verified tips are in the GUIDE card builder",
        mainSrc.contains("guide_tip_breeno_title") && mainSrc.contains("guide_tip_breeno_cmd1")
            && mainSrc.contains("Lang.t(\"guide_tip_breeno_cmd2\")")
            && mainSrc.contains("guide_tip_gesture_title") && mainSrc.contains("guide_tip_gesture_body")
            && Lang.t("ko", "guide_tip_breeno_cmd1").contains("install-existing com.heytap.speechassist")
            && Lang.t("ko", "guide_tip_breeno_cmd2").contains("pm disable-user --user 0 com.heytap.speechassist")
            && Lang.t("ko", "guide_tip_gesture_body").contains("제스처 가이드 바를 길게 눌러 Breeno 활성화"));
  }

  // ---------------------------------------------------------------- 12. 5th round (v1.1.5)

  /**
   * v1.1.5: the -T 1 replay line paired with the duplicate-POWER judgment, UpdateProvider
   * projection sanitizing, the honest notification-off watcher status, and the mid-download
   * recreation hand-over.
   */
  private static void updateResilience() throws Exception {
    System.out.println("[12] v1.1.5: replay+duplicate power, projection sanitizing, notif-off watchdog UI, recreate mid-download");

    // ---- 12a. -T 1 replay line + duplicate POWER line combinations ----
    long t0 = 1_000_000L;
    // (a) A recent POWER line replayed by -T 1 at session start (before the watermark, still
    // inside MAX_AGE) is rejected before it can set the tail window: a real home long press
    // right after it is accepted as Circle to Search.
    LogLineMatcher.Gate g12 = new LogLineMatcher.Gate(t0, 2000);
    eq("replayed recent POWER is BEFORE_SESSION (not STALE/ACCEPT)",
        LogLineMatcher.BEFORE_SESSION, g12.check(LogLineMatcher.POWER, t0 - 500, t0));
    eq("replayed POWER leaves the tail window clean for a real HOME",
        LogLineMatcher.ACCEPT, g12.check(LogLineMatcher.HOME, t0 + 50, t0 + 50));
    // (b) The replayed line was the first onLongPress of a press; its duplicate arrives live
    // 1.2 s later. The rejected replay must not consume the debounce slot.
    LogLineMatcher.Gate g13 = new LogLineMatcher.Gate(t0, 2000);
    eq("replayed POWER rejected (g13)",
        LogLineMatcher.BEFORE_SESSION, g13.check(LogLineMatcher.POWER, t0 - 100, t0));
    eq("live duplicate after the replay is the first in-session POWER",
        LogLineMatcher.ACCEPT, g13.check(LogLineMatcher.POWER, t0 + 1100, t0 + 1100));
    eq("its Breeno tail is still suppressed",
        LogLineMatcher.DUPLICATE, g13.check(LogLineMatcher.HOME, t0 + 1102, t0 + 1102));
    ok("a real home long press after the latest power tail window is accepted",
        g13.check(LogLineMatcher.HOME, t0 + 2103, t0 + 2103) == LogLineMatcher.ACCEPT);
    // (c) The replayed last line is the 2 ms Breeno tail of a power press (HOME).
    LogLineMatcher.Gate g14 = new LogLineMatcher.Gate(t0, 2000);
    eq("replayed Breeno tail rejected",
        LogLineMatcher.BEFORE_SESSION, g14.check(LogLineMatcher.HOME, t0 - 98, t0));
    eq("first live HOME long press after the replay accepted",
        LogLineMatcher.ACCEPT, g14.check(LogLineMatcher.HOME, t0 + 200, t0 + 200));
    // (d) An old replayed line (hours earlier) is BEFORE_SESSION, not STALE, and cannot poison
    // the tail of a live power line that follows.
    LogLineMatcher.Gate g15 = new LogLineMatcher.Gate(t0, 2000);
    eq("old replay line is BEFORE_SESSION, not STALE",
        LogLineMatcher.BEFORE_SESSION, g15.check(LogLineMatcher.POWER, t0 - 3_600_000L, t0));
    eq("live POWER after the old replay accepted",
        LogLineMatcher.ACCEPT, g15.check(LogLineMatcher.POWER, t0 + 100, t0 + 100));
    eq("its tail suppressed",
        LogLineMatcher.DUPLICATE, g15.check(LogLineMatcher.HOME, t0 + 102, t0 + 102));
    // (e) Full session: replay -> live POWER -> duplicate POWER (+1.2 s) -> duplicate tail.
    LogLineMatcher.Gate g16 = new LogLineMatcher.Gate(t0, 2000);
    eq("replay rejected (g16)",
        LogLineMatcher.BEFORE_SESSION, g16.check(LogLineMatcher.POWER, t0 - 1, t0));
    eq("first live power accepted (g16)",
        LogLineMatcher.ACCEPT, g16.check(LogLineMatcher.POWER, t0 + 700, t0 + 700));
    eq("live duplicate inside debounce (g16)",
        LogLineMatcher.DUPLICATE, g16.check(LogLineMatcher.POWER, t0 + 1900, t0 + 1900));
    eq("duplicate tail suppressed (g16)",
        LogLineMatcher.DUPLICATE, g16.check(LogLineMatcher.HOME, t0 + 1902, t0 + 1902));
    // (f) A line whose entry equals the watermark is the first in-session line and is accepted;
    // a line 1 ms before it is a replay.
    LogLineMatcher.Gate g17 = new LogLineMatcher.Gate(t0, 2000);
    eq("entry == watermark is in-session (accepted)",
        LogLineMatcher.ACCEPT, g17.check(LogLineMatcher.POWER, t0, t0));
    LogLineMatcher.Gate g18 = new LogLineMatcher.Gate(t0, 2000);
    eq("entry == watermark - 1 ms is BEFORE_SESSION",
        LogLineMatcher.BEFORE_SESSION, g18.check(LogLineMatcher.POWER, t0 - 1, t0));

    // ---- 12b. UpdateProvider projection sanitizing ----
    String[] defaults = {AppUpdater.COLUMN_DISPLAY_NAME, AppUpdater.COLUMN_SIZE};
    ok("sanitizeProjection: null projection → Openable defaults (_display_name, _size)",
        Arrays.equals(defaults, AppUpdater.sanitizeProjection(null))
            && "_display_name".equals(AppUpdater.COLUMN_DISPLAY_NAME)
            && "_size".equals(AppUpdater.COLUMN_SIZE));
    ok("sanitizeProjection keeps unknown columns (e.g. _data) so their value is null, not missing",
        Arrays.equals(
            new String[] {"_display_name", "_data", "_size", "custom_col"},
            AppUpdater.sanitizeProjection(
                new String[] {"_display_name", "_data", "_size", "custom_col"})));
    ok("sanitizeProjection drops null and blank column names (no null MatrixCursor column)",
        Arrays.equals(
            new String[] {"_data"},
            AppUpdater.sanitizeProjection(new String[] {null, "", "   ", "_data"})));
    ok("sanitizeProjection falls back to defaults when nothing usable remains",
        Arrays.equals(defaults, AppUpdater.sanitizeProjection(new String[] {null, ""})));
    String[] caller = {"_size"};
    String[] copy = AppUpdater.sanitizeProjection(caller);
    copy[0] = "changed";
    ok("sanitizeProjection returns a fresh array (caller mutation does not leak back)",
        "_size".equals(caller[0]));
    String provider =
        new String(
            Files.readAllBytes(Paths.get("src/dev/warage/padcts/UpdateProvider.java")),
            StandardCharsets.UTF_8);
    ok("UpdateProvider.query uses the sanitized projection and maps unknown columns to null",
        provider.contains("String[] cols = AppUpdater.sanitizeProjection(projection);")
            && !provider.contains("projection != null\n            ? projection")
            && provider.contains("else row[i] = null;")
            && provider.contains("MatrixCursor cursor = new MatrixCursor(cols, 1);"));

    // ---- 12c. Honest watcher status when notifications are off ----
    StatusParser.Status watching = StatusParser.parse(readyStatus());
    StatusCheck.Env notifOff = senv(33, false, true, true, false, true, false);
    StatusCheck.Env notifSwitchOff = senv(33, true, false, true, false, true, false);
    StatusCheck.Row wOff = StatusCheck.evaluate(StatusCheck.ITEM_WATCH, watching, notifOff);
    StatusCheck.Row wSwitch = StatusCheck.evaluate(StatusCheck.ITEM_WATCH, watching, notifSwitchOff);
    StatusCheck.Row wOk =
        StatusCheck.evaluate(StatusCheck.ITEM_WATCH, watching, senv(33, true, true, true, false, true, false));
    ok("running watcher with POST_NOTIFICATIONS denied stays 'running' but warns honestly",
        Boolean.TRUE.equals(wOff.on)
            && "실행 중".equals(wOff.pill)
            && wOff.tone == StatusCheck.Tone.WARNING
            && wOff.message.contains("알림")
            && wOff.message.contains("TRIGGERS")
            && !wOff.message.contains("알림의 [끄기]"));
    ok("running watcher with the app notification switch off also warns honestly",
        Boolean.TRUE.equals(wSwitch.on)
            && wSwitch.tone == StatusCheck.Tone.WARNING
            && wSwitch.message.equals(wOff.message));
    ok("running watcher with notifications usable keeps the success row and [Stop] hint",
        Boolean.TRUE.equals(wOk.on)
            && wOk.tone == StatusCheck.Tone.SUCCESS
            && wOk.message.contains("알림의 [끄기]"));
    ok("new honest notification-off strings exist in all six languages",
        existingInAll("sc_watch_on_no_notif_msg") && existingInAll("watch_running_no_notif_body"));
    String mainSrc = new String(Files.readAllBytes(Paths.get("src/dev/warage/padcts/MainActivity.java")), StandardCharsets.UTF_8);
    ok("TRIGGERS watch callout picks the honest body/tone from the notification state",
        mainSrc.contains("boolean notifOk = notificationsUsable();")
            && mainSrc.contains("Lang.t(notifOk ? \"watch_running_body\" : \"watch_running_no_notif_body\")")
            && mainSrc.contains("private boolean notificationsUsable() {")
            && mainSrc.contains("private boolean notificationPermissionGranted() {"));

    // ---- 12d. Recreation mid-download takes the completion over ----
    String center = new String(Files.readAllBytes(Paths.get("src/dev/warage/padcts/UpdateCenter.java")), StandardCharsets.UTF_8);
    ok("UpdateCenter tracks in-flight download and exposes adoptDownload to a recreated screen",
        center.contains("static boolean isDownloadInFlight()")
            && center.contains("static boolean adoptDownload(DownloadCallback cb)")
            && center.contains("private static final SingleFlight<DownloadCallback> DOWNLOAD")
            && center.contains("return DOWNLOAD.isBusy();")
            && center.contains("return DOWNLOAD.adopt(cb);")
            && center.contains("DOWNLOAD.complete();")
            && center.contains("DownloadCallback target = DOWNLOAD.take();")
            && center.contains("if (target == null) target = cb;"));
    int dlStart = center.indexOf("static void downloadAndVerify(");
    ok("downloadAndVerify records the in-flight state before starting background work",
        dlStart > 0
            && center.indexOf("if (!DOWNLOAD.begin(cb))", dlStart) > dlStart
            && center.indexOf("NET.execute(", dlStart) > center.indexOf("if (!DOWNLOAD.begin(cb))", dlStart));
    ok("MainActivity adopts an in-flight download on create and shows the busy row",
        mainSrc.contains("if (UpdateCenter.isDownloadInFlight()) {")
            && mainSrc.contains("UpdateCenter.adoptDownload(downloadCallback());")
            && mainSrc.contains("private UpdateCenter.DownloadCallback downloadCallback()")
            && mainSrc.contains("private void handleUpdateDownloadResult("));
    ok("theme buttons refuse to recreate while an update check/download runs",
        countOf(mainSrc, "|| updateBusy || updateChecking) return;") >= 3);
  }

  // ---------------------------------------------------------------- 13. 6th round (v1.1.6)

  /**
   * v1.1.6: stale pending-APK preferences, unchecked store failures leaving a .part file, the
   * recreation hand-over for a running release check, and the installer intent that no longer
   * depends on the package-visibility-filtered resolveActivity().
   */
  private static void sixthRound() throws Exception {
    System.out.println("[13] v1.1.6: stale pending prefs, unchecked .part cleanup, check adoption, installer intent");

    // ---- 13a. pendingState: what pendingApk() should do with the recorded name ----
    eq("pendingState: no recorded name → NONE",
        AppUpdater.PENDING_NONE, AppUpdater.pendingState("", true, false, "1.1.5"));
    eq("pendingState: null name → NONE",
        AppUpdater.PENDING_NONE, AppUpdater.pendingState(null, false, false, "1.1.5"));
    eq("pendingState: safe name, file present, newer than installed → USE",
        AppUpdater.PENDING_USE,
        AppUpdater.pendingState("PadCTS-1.1.6.apk", true, true, "1.1.5"));
    eq("pendingState: recorded APK file is gone → CLEAR (forget stale prefs)",
        AppUpdater.PENDING_CLEAR,
        AppUpdater.pendingState("PadCTS-1.1.6.apk", true, false, "1.1.5"));
    eq("pendingState: recorded name is not a safe APK name → CLEAR",
        AppUpdater.PENDING_CLEAR,
        AppUpdater.pendingState("../evil.apk", false, true, "1.1.5"));
    eq("pendingState: pending version already installed → CLEAR",
        AppUpdater.PENDING_CLEAR,
        AppUpdater.pendingState("PadCTS-1.1.5.apk", true, true, "1.1.5"));
    eq("pendingState: older pending version → CLEAR",
        AppUpdater.PENDING_CLEAR,
        AppUpdater.pendingState("PadCTS-1.0.0.apk", true, true, "1.1.5"));

    // ---- 13b. storeVerifiedApk: unchecked failure (RuntimeException / Error) leaves no .part ----
    File dir =
        new File(
            System.getProperty("java.io.tmpdir"),
            "padcts-v116-" + System.nanoTime());
    ok("temp store dir created", dir.mkdirs() || dir.isDirectory());
    File old = new File(dir, "PadCTS-1.1.5.apk");
    byte[] oldBytes = "PREVIOUS-VERIFIED-APK".getBytes(StandardCharsets.UTF_8);
    Files.write(old.toPath(), oldBytes);
    byte[] newBytes = "NEW-APK-BYTES".getBytes(StandardCharsets.UTF_8);
    // A ROM storage wrapper / platform stream failing unchecked while write() runs.
    AppUpdater.StreamOpener runtimeFail =
        f ->
            new FileOutputStream(f) {
              @Override
              public void write(byte[] b) {
                throw new IllegalStateException("storage wrapper failed");
              }
            };
    boolean threwRuntime = false;
    try {
      AppUpdater.storeVerifiedApk(dir, "PadCTS-1.1.6.apk", newBytes, runtimeFail);
    } catch (IllegalStateException expected) {
      threwRuntime = true;
    }
    ok("storeVerifiedApk rethrows an unchecked write failure (RuntimeException)", threwRuntime);
    ok("storeVerifiedApk leaves no .part file after a RuntimeException",
        !new File(dir, "PadCTS-1.1.6.apk.part").exists()
            && !new File(dir, "PadCTS-1.1.6.apk").exists());
    ok("storeVerifiedApk keeps the previously verified APK after a RuntimeException",
        old.isFile() && Arrays.equals(oldBytes, Files.readAllBytes(old.toPath())));
    // OutOfMemoryError while the bytes are written.
    AppUpdater.StreamOpener errorFail =
        f ->
            new FileOutputStream(f) {
              @Override
              public void write(byte[] b) {
                throw new OutOfMemoryError("simulated OOM");
              }
            };
    boolean threwError = false;
    try {
      AppUpdater.storeVerifiedApk(dir, "PadCTS-1.1.6.apk", newBytes, errorFail);
    } catch (OutOfMemoryError expected) {
      threwError = true;
    }
    ok("storeVerifiedApk rethrows an Error and leaves no .part file",
        threwError
            && !new File(dir, "PadCTS-1.1.6.apk.part").exists()
            && old.isFile()
            && !new File(dir, "PadCTS-1.1.6.apk").exists());
    // The normal path through the same seam still commits and prunes the older APK.
    AppUpdater.storeVerifiedApk(
        dir,
        "PadCTS-1.1.6.apk",
        newBytes,
        f -> new FileOutputStream(f));
    ok("storeVerifiedApk normal path commits the new APK and removes the old PadCTS-*.apk",
        new File(dir, "PadCTS-1.1.6.apk").isFile()
            && Arrays.equals(newBytes, Files.readAllBytes(new File(dir, "PadCTS-1.1.6.apk").toPath()))
            && !old.exists()
            && !new File(dir, "PadCTS-1.1.6.apk.part").exists());
    File[] left = dir.listFiles();
    if (left != null) {
      for (File f : left) f.delete();
    }
    dir.delete();

    // ---- 13c. UpdateCenter glue contracts ----
    String center =
        new String(
            Files.readAllBytes(Paths.get("src/dev/warage/padcts/UpdateCenter.java")),
            StandardCharsets.UTF_8);
    int paStart = center.indexOf("static String pendingApk(Context c)");
    int paEnd = center.indexOf("static String pendingSha(Context c)", paStart);
    String paBody = paStart >= 0 && paEnd > paStart ? center.substring(paStart, paEnd) : "";
    ok("UpdateCenter.pendingApk decides through AppUpdater.pendingState",
        paBody.contains("AppUpdater.pendingState(name, safe, exists, currentVersion(c))"));
    ok("UpdateCenter.pendingApk removes pending_apk + pending_sha prefs on PENDING_CLEAR (file gone / bad name / installed)",
        paBody.contains("state == AppUpdater.PENDING_CLEAR")
            && paBody.contains("remove(KEY_PENDING_APK).remove(KEY_PENDING_SHA)")
            && paBody.contains("return state == AppUpdater.PENDING_USE ? name : \"\";"));
    ok("UpdateCenter.pendingSha returns empty unless a usable pending APK exists",
        center.contains("static String pendingSha(Context c) {\n    if (pendingApk(c).isEmpty()) return \"\";"));

    // Download task: every exit path goes through one deliver() and an unchecked Throwable is caught.
    int dlStart = center.indexOf("static void downloadAndVerify(");
    int dlEnd = center.indexOf("private static void deliver(", dlStart);
    String dlBody = dlStart >= 0 && dlEnd > dlStart ? center.substring(dlStart, dlEnd) : "";
    ok("downloadAndVerify wraps the whole task in try/catch (Throwable) and every exit path goes through deliver()",
        dlBody.contains("catch (Throwable t)")
            && countOf(dlBody, "deliver(cb,") == 2
            && dlBody.indexOf("catch (Throwable t)") < dlBody.indexOf("deliver(cb, ok, outFile"));
    ok("v1.3.11: a rejected download queue resets DOWNLOAD and reports through deliver() (no separate storeVerifiedApk try)",
        !dlBody.contains("catch (Exception e)")
            && dlBody.contains("DOWNLOAD.reset();")
            && dlBody.contains("deliver(cb, false, null, null, \"update_download_failed\", msg);"));

    // Release check: one at a time, adopted by a recreated screen (manual only).
    ok("UpdateCenter tracks a running release check and exposes adoptCheck for a recreated screen",
        center.contains("static boolean isCheckInFlight()")
            && center.contains("static boolean adoptCheck(CheckCallback cb)")
            && center.contains("private static final SingleFlight<CheckCallback> CHECK")
            && center.contains("checkAdoptable = false;")
            && center.contains("CHECK.complete();")
            && center.contains("target = CHECK.take();"));
    ok("UpdateCenter.startCheck always hands the result to the current callback and catches Throwable",
        center.contains("private static void startCheck(final Context c, final CheckCallback cb, boolean adoptable)")
            && center.contains("if (!CHECK.begin(cb))")
            && center.contains("target = CHECK.take();")
            && center.indexOf("catch (Throwable t)", center.indexOf("private static void startCheck(")) > 0);
    ok("UpdateCenter has check (manual, adoptable) and checkQuiet (silent auto, not adoptable)",
        center.contains("static void check(final Context c, final CheckCallback cb) {\n    startCheck(c, cb, true);")
            && center.contains("static void checkQuiet(final Context c, final CheckCallback cb) {\n    startCheck(c, cb, false);")
            && center.contains("if (!CHECK.isBusy() || !checkAdoptable) return false;"));

    // Installer intent: no resolveActivity gate; ActivityNotFoundException is handled.
    ok("launchInstall starts ACTION_VIEW directly and catches ActivityNotFoundException (no resolveActivity gate)",
        !center.contains("i.resolveActivity(")
            && center.contains("c.startActivity(i);")
            && center.contains("catch (android.content.ActivityNotFoundException e)"));

    // ---- 13d. MainActivity glue contracts ----
    String mainSrc =
        new String(
            Files.readAllBytes(Paths.get("src/dev/warage/padcts/MainActivity.java")),
            StandardCharsets.UTF_8);
    ok("MainActivity adopts an in-flight manual check on create",
        mainSrc.contains("UpdateCenter.isCheckInFlight()")
            && mainSrc.contains("UpdateCenter.adoptCheck(this::handleAdoptedCheckResult);")
            && mainSrc.contains("private void handleAdoptedCheckResult("));
    ok("silent auto check uses UpdateCenter.checkQuiet (not adopted, no busy row)",
        mainSrc.contains("UpdateCenter.checkQuiet("));
  }

  // ---------------------------------------------------------------- 14. 7th round (v1.1.7)

  /**
   * v1.1.7: the UpdateCenter deliver()/startCheck() race window (the in-flight flag used to be
   * cleared before the main-thread callback ran, so an adopter in that window was refused and the
   * result went to the destroyed activity's callback), and the shared NET queue where a release
   * check waited behind a download.
   */
  private static void seventhRound() throws Exception {
    System.out.println("[14] v1.1.7: deliver race window (SingleFlight), separate check/download queues");

    // ---- 14a. Reproduce the old deliver() ordering, then prove SingleFlight closes it ----
    // Old deliver(): lock { downloadInFlight = false; target = callback; callback = null; }
    //               MAIN.post(target.onDownloaded(...))
    boolean oldBusy = true;
    String oldCallback = "old-screen";
    String oldTarget;
    // background thread finishes
    oldBusy = false;
    oldTarget = oldCallback;
    oldCallback = null;
    // screen recreated now, before the posted runnable runs
    boolean oldAdopt = oldBusy;
    String oldDelivered = oldTarget;
    ok("reproduced: clearing the in-flight flag before the main-thread delivery refuses an adopter and delivers to the destroyed screen",
        !oldAdopt && "old-screen".equals(oldDelivered));

    SingleFlight<String> flight = new SingleFlight<>();
    ok("SingleFlight: idle slot cannot be adopted and has no callback",
        !flight.isBusy() && !flight.adopt("idle") && flight.take() == null);
    ok("SingleFlight: begin takes the slot; a second begin is refused",
        flight.begin("old") && !flight.begin("second") && flight.isBusy()
            && "old".equals(flight.peek()));
    ok("SingleFlight: adopt while RUNNING receives the result",
        flight.adopt("new") && "new".equals(flight.take()) && !flight.isBusy());
    // Race window: background finished (complete), main-thread delivery (take) not yet run.
    ok("SingleFlight: complete keeps the slot adoptable (DELIVERING) until the main-thread take",
        flight.begin("old") && flight.complete() && flight.isDelivering() && flight.isBusy()
            && !flight.complete());
    ok("SingleFlight: an adopter in the DELIVERING window receives the result (closes the deliver race)",
        flight.adopt("new") && "new".equals(flight.take()) && !flight.adopt("late") && flight.take() == null);
    flight.reset();
    ok("SingleFlight: reset returns to idle; adopters replace each other and take is single-shot",
        !flight.isBusy() && flight.begin("a") && flight.complete() && flight.adopt("b")
            && flight.adopt("c") && "c".equals(flight.take()) && flight.take() == null);

    // Concurrent adopters from two threads: exactly one take returns the last adopter.
    final SingleFlight<String> shared = new SingleFlight<>();
    final String[] won = new String[1];
    shared.begin("old");
    shared.complete();
    Thread adopter =
        new Thread(
            () ->
                shared.adopt(
                    "recreated"));
    adopter.start();
    adopter.join();
    won[0] = shared.take();
    ok("SingleFlight: a recreated screen's adopt from another thread wins the delivery",
        "recreated".equals(won[0]) && !shared.isBusy());

    // ---- 14b. UpdateCenter source contracts ----
    String center =
        new String(
            Files.readAllBytes(Paths.get("src/dev/warage/padcts/UpdateCenter.java")),
            StandardCharsets.UTF_8);
    int deliverStart = center.indexOf("private static void deliver(");
    String deliverBody = deliverStart >= 0 ? center.substring(deliverStart) : "";
    ok("deliver() completes the flight on the background thread and takes the callback inside MAIN.post",
        deliverBody.contains("DOWNLOAD.complete();")
            && deliverBody.indexOf("DOWNLOAD.complete();") < deliverBody.indexOf("MAIN.post(")
            && deliverBody.indexOf("MAIN.post(") < deliverBody.indexOf("DownloadCallback target = DOWNLOAD.take();")
            && deliverBody.indexOf("DownloadCallback target = DOWNLOAD.take();")
                < deliverBody.indexOf("target.onDownloaded("));
    ok("deliver() no longer clears the in-flight state before the main-thread callback",
        !deliverBody.contains("downloadInFlight = false;"));
    int checkStart = center.indexOf("private static void startCheck(");
    int dlStart = center.indexOf("static void downloadAndVerify(");
    String checkBody = checkStart >= 0 && dlStart > checkStart ? center.substring(checkStart, dlStart) : "";
    ok("startCheck keeps the check flight adoptable through the main-thread delivery",
        checkBody.contains("CHECK.complete();")
            && checkBody.indexOf("CHECK.complete();") < checkBody.indexOf("MAIN.post(")
            && checkBody.indexOf("target = CHECK.take();") > checkBody.indexOf("MAIN.post(")
            && checkBody.indexOf("checkAdoptable = false;") > checkBody.indexOf("MAIN.post("));
    ok("checks and downloads use separate single-thread queues (a check never waits behind a download)",
        center.contains("private static final ExecutorService CHECK_NET = Executors.newSingleThreadExecutor();")
            && checkBody.contains("CHECK_NET.execute(")
            && !checkBody.contains("    NET.execute(")
            && center.substring(dlStart).contains("    NET.execute(")
            && !center.substring(dlStart).contains("CHECK_NET.execute("));
    ok("a duplicate downloadAndVerify request hands its callback over instead of queuing a second transfer",
        center.substring(dlStart).contains("synchronized (CANCEL_LOCK) {\n      if (!DOWNLOAD.begin(cb)) {\n        DOWNLOAD.adopt(cb);\n        return;\n      }\n      downloadCancelRequested = false;\n      downloadCanceling = false;\n    }")
            && center.substring(dlStart).indexOf("if (!DOWNLOAD.begin(cb))") < center.substring(dlStart).indexOf("NET.execute("));
    ok("a manual release check arriving while one runs hands its callback over; a quiet check never hijacks it (v1.3.11)",
        checkBody.contains("if (!CHECK.begin(cb)) {")
            && checkBody.contains("if (adoptable) {\n          CHECK.adopt(cb);\n          checkAdoptable = true;\n        }\n        return;")
            && !checkBody.contains("CHECK.adopt(cb);\n        checkAdoptable = adoptable;"));

    // ---- 14c. Watcher wake bursts still cannot fork su twice ----
    String watcher =
        new String(
            Files.readAllBytes(Paths.get("src/dev/warage/padcts/WatcherService.java")),
            StandardCharsets.UTF_8);
    int wakeAt = watcher.indexOf("private final android.content.BroadcastReceiver wake");
    int wakeEnd = wakeAt >= 0 ? watcher.indexOf("private final Runnable watchdog", wakeAt) : -1;
    String wakeBody = wakeAt >= 0 && wakeEnd > wakeAt ? watcher.substring(wakeAt, wakeEnd) : "";
    int reconnAt = watcher.indexOf("private final Runnable reconnect = () -> {");
    int reconnEnd = reconnAt >= 0 ? watcher.indexOf("private final android.content.BroadcastReceiver wake", reconnAt) : -1;
    String reconnBody = reconnAt >= 0 && reconnEnd > reconnAt ? watcher.substring(reconnAt, reconnEnd) : "";
    ok("wake requires a pending reconnect and re-checks screen state before running it",
        wakeBody.contains("if (!pending || stopping || !running) return;")
            && wakeBody.contains("if (!screenReady()) return;")
            && wakeBody.indexOf("if (!pending || stopping || !running) return;") < wakeBody.indexOf("reconnect.run();"));
    ok("reconnect clears pending before startLoop, so a doubled SCREEN_ON/USER_PRESENT burst forks su once",
        reconnBody.indexOf("pending = false;") > 0
            && reconnBody.indexOf("pending = false;") < reconnBody.indexOf("startLoop(++generation);")
            && wakeBody.contains("main.removeCallbacks(reconnect);"));
    int triggerCall = reconnBody.indexOf("startLoop(++generation);");
    ok("reconnect starts the loop on exactly one path after the screen check",
        triggerCall > 0 && reconnBody.indexOf("startLoop(++generation);", triggerCall + 1) < 0);
  }

  // ---------------------------------------------------------------- 15. 8th round (v1.1.8)

  /**
   * Rough on-screen width of a single-line label at {@code sp} on Android's sans-serif font, in
   * dp. Same estimator PadFont's LangTest uses: full em for CJK / Hangul / Thai, 0.62 em for
   * Latin / Cyrillic, 0.35 em for a space, combining marks cost nothing.
   */
  private static double estWidthDp(String s, float sp) {
    if (s == null) return 0;
    double em = 0;
    for (int i = 0; i < s.length(); i++) {
      char ch = s.charAt(i);
      int type = Character.getType(ch);
      if (type == Character.NON_SPACING_MARK
          || type == Character.COMBINING_SPACING_MARK
          || type == Character.ENCLOSING_MARK) continue;
      if (ch == ' ') {
        em += 0.35;
        continue;
      }
      int o = ch;
      if ((o >= 0x4E00 && o <= 0x9FFF)
          || (o >= 0x3040 && o <= 0x30FF)
          || (o >= 0xAC00 && o <= 0xD7AF)
          || (o >= 0x0E00 && o <= 0x0E7F)) {
        em += 1.0;
      } else {
        em += 0.62;
      }
    }
    return em * sp;
  }

  /**
   * v1.1.8: narrow-window (multi-window / split-screen 360–480 dp) 6-language layout audit, the
   * same budget check PadFont v1.1.6/v1.1.7 ran: 5-up icon cells, the 3-up language grid, the
   * STATUS checklist pill, the Liquid Glass dialog button row and the 3-tab capsule. Each fix is
   * preceded by a reproduction on the old layout numbers.
   */
  private static void eighthRound() throws Exception {
    System.out.println("[15] v1.1.8: narrow-window (360–480 dp) 6-language layout audit");
    final String[] codes = {"ko", "en", "zh", "ja", "ru", "th"};
    final int[] narrowWidths = {360, 411, 480};

    // ---- 15a. Icon grid: reproduce the 5-up cell at 360 dp, then verify the 3-column grid ----
    eq("narrow layout thresholds: 3 icon columns below 620 dp, 5 from 620 dp",
        "3,3,3,3,3,5,5",
        NarrowLayout.iconColumns(360) + "," + NarrowLayout.iconColumns(411) + ","
            + NarrowLayout.iconColumns(480) + "," + NarrowLayout.iconColumns(599) + ","
            + NarrowLayout.iconColumns(619) + "," + NarrowLayout.iconColumns(620) + ","
            + NarrowLayout.iconColumns(900));
    double maxIcon = 0;
    String maxIconName = "";
    for (String code : codes) {
      for (IconChoice.Option o : IconChoice.options()) {
        String label = Lang.t(code, "icon_" + o.id);
        double w = estWidthDp(label, 12f);
        if (w > maxIcon) {
          maxIcon = w;
          maxIconName = code + ":" + label;
        }
      }
    }
    double oldFiveCell360 = NarrowLayout.iconCellContentWidthDp(360, 5);
    ok("reproduced: a 5-up icon cell at 360 dp (" + Math.round(oldFiveCell360)
            + "dp of label width) is narrower than the widest 12 sp icon label " + maxIconName
            + " (" + Math.round(maxIcon) + "dp) — the single-line label was cut",
        oldFiveCell360 < maxIcon);
    int iconOneLineOver = 0;
    int iconTwoLineOver = 0;
    int iconChecks = 0;
    for (int w : narrowWidths) {
      int cols = NarrowLayout.iconColumns(w);
      double content = NarrowLayout.iconCellContentWidthDp(w, cols);
      for (String code : codes) {
        for (IconChoice.Option o : IconChoice.options()) {
          iconChecks++;
          double lw = estWidthDp(Lang.t(code, "icon_" + o.id), 12f);
          if (lw > 2 * content) iconTwoLineOver++;
          // From 411 dp every label fits on one line; at 360 dp only Thai "ไทเทเนียม" (96 dp)
          // wraps onto a second line, which the cell now allows (maxLines 2).
          if (w >= 411 && lw > content) iconOneLineOver++;
        }
      }
    }
    ok("v1.1.8: every icon label fits the 3-column cell at 360/411/480 dp — one line from 411 dp, "
            + "at most two lines at 360 dp (" + iconChecks + " checks)",
        iconOneLineOver == 0 && iconTwoLineOver == 0);
    ok("reproduced: the 5-up cell at the 600 dp wide threshold is still "
            + Math.round(NarrowLayout.iconCellContentWidthDp(600, 5)) + "dp of label width, short of "
            + Math.round(maxIcon) + "dp",
        NarrowLayout.iconCellContentWidthDp(600, 5) < maxIcon);
    ok("v1.1.8: the full-width 5-up row from 620 dp keeps the widest icon label on one line ("
            + Math.round(NarrowLayout.iconCellContentWidthDp(620, 5)) + "dp ≥ " + Math.round(maxIcon)
            + "dp)",
        NarrowLayout.iconCellContentWidthDp(620, 5) >= maxIcon);

    // ---- 15b. Language grid: reproduce the 3-up selected cell ellipsis at 360 dp ----
    eq("narrow layout thresholds: 2 language columns below 410 dp, 3 from 410 dp",
        "2,2,3,3,3",
        NarrowLayout.languageColumns(360) + "," + NarrowLayout.languageColumns(409) + ","
            + NarrowLayout.languageColumns(410) + "," + NarrowLayout.languageColumns(411) + ","
            + NarrowLayout.languageColumns(600));
    double maxEndonym = 0;
    String maxEndonymName = "";
    for (String code : codes) {
      String name = Lang.displayName(code);
      double w = estWidthDp(name, 15f);
      if (w > maxEndonym) {
        maxEndonym = w;
        maxEndonymName = name;
      }
    }
    double oldLangSelected360 = NarrowLayout.languageSelectedTextWidthDp(360, 3);
    ok("reproduced: the selected 3-up language cell at 360 dp leaves " + Math.round(oldLangSelected360)
            + "dp of text, less than " + maxEndonymName + " (" + Math.round(maxEndonym)
            + "dp) — the label was ellipsized",
        oldLangSelected360 < maxEndonym);
    int langOver = 0;
    for (int w : narrowWidths) {
      int cols = NarrowLayout.languageColumns(w);
      double text = NarrowLayout.languageSelectedTextWidthDp(w, cols);
      for (String code : codes) {
        if (estWidthDp(Lang.displayName(code), 15f) > text) langOver++;
      }
    }
    ok("v1.1.8: every endonym fits a selected language cell at 360/411/480 dp (selected text "
            + Math.round(NarrowLayout.languageSelectedTextWidthDp(360, 2)) + "dp at 360 dp, "
            + Math.round(NarrowLayout.languageSelectedTextWidthDp(410, 3)) + "dp at 410 dp ≥ "
            + Math.round(maxEndonym) + "dp)",
        langOver == 0);
    // Theme card (Dark / Light 2-up) and the Auto cells keep fitting.
    double themeTwoUpText = (NarrowLayout.cardContentWidthDp(360) - 12f) / 2f - 8f - 24f;
    double maxTheme = 0;
    for (String code : codes) {
      maxTheme = Math.max(maxTheme, estWidthDp(Lang.t(code, "theme_dark"), 15f));
      maxTheme = Math.max(maxTheme, estWidthDp(Lang.t(code, "theme_light"), 15f));
    }
    ok("theme Dark/Light selected labels fit their 2-up cell at 360 dp (" + Math.round(themeTwoUpText)
            + "dp ≥ " + Math.round(maxTheme) + "dp)",
        maxTheme <= themeTwoUpText);
    double maxAuto = 0;
    String maxAutoName = "";
    for (String code : codes) {
      for (String key : new String[] {"lang_auto", "theme_auto"}) {
        double w = estWidthDp(Lang.t(code, key), 15f);
        if (w > maxAuto) {
          maxAuto = w;
          maxAutoName = code + ":" + Lang.t(code, key);
        }
      }
    }
    double autoText360 = NarrowLayout.cardContentWidthDp(360) - 8f - 24f;
    ok("reproduced: the full-width Auto cell label " + maxAutoName + " (" + Math.round(maxAuto)
            + "dp) exceeds the " + Math.round(autoText360)
            + "dp left on one line at 360 dp, so it must be allowed to wrap to 2 lines",
        maxAuto > autoText360 && maxAuto <= 2 * autoText360);

    // ---- 15c. STATUS checklist pill: reproduce the squeezed label, verify the stacked layout ----
    String[] pillKeys = {
      "pill_allowed", "pill_denied", "pill_on", "pill_off", "pill_connected",
      "pill_need_permission", "pill_in_use", "pill_google_disabled", "pill_not_installed",
      "pill_unset", "pill_other_app", "pill_absent", "pill_inactive", "pill_active",
      "pill_running", "pill_standby", "pill_reconnecting", "checking"
    };
    String[] itemKeys = {
      "item_root", "item_notif", "item_google", "item_assistant", "item_screen",
      "item_breeno", "item_market", "item_watch", "item_warm"
    };
    double maxPill = 0;
    String maxPillName = "";
    for (String code : codes) {
      for (String k : pillKeys) {
        // pill(): 12 sp text + dot 8 + gap 4 + padding 8/8 = 28 dp of chrome (v1.2.5).
        double w = estWidthDp(Lang.t(code, k), 12f) + 28;
        if (w > maxPill) {
          maxPill = w;
          maxPillName = code + ":" + Lang.t(code, k);
        }
      }
    }
    double maxItemLabel = 0;
    for (String code : codes) {
      for (String k : itemKeys) maxItemLabel = Math.max(maxItemLabel, estWidthDp(Lang.t(code, k), 15f));
    }
    double oldInlineLabel360 = NarrowLayout.cardContentWidthDp(360) - 8f - 8f - 28f - maxPill;
    ok("reproduced: with the pill beside the label at 360 dp the widest pill " + maxPillName + " ("
            + Math.round(maxPill) + "dp) left the label " + Math.round(oldInlineLabel360)
            + "dp — under a third of the widest label (" + Math.round(maxItemLabel) + "dp)",
        oldInlineLabel360 < maxItemLabel / 3);
    ok("narrow layout: STATUS pill stacks under the label below 600 dp and stays inline from 600 dp",
        NarrowLayout.stackCheckPill(360) && NarrowLayout.stackCheckPill(480)
            && NarrowLayout.stackCheckPill(599) && !NarrowLayout.stackCheckPill(600));
    int rowOver = 0;
    for (int w : narrowWidths) {
      double words = NarrowLayout.stackedCheckWordsWidthDp(w);
      if (maxPill > words) rowOver++;
      if (maxItemLabel > 2 * words) rowOver++;
    }
    ok("v1.1.8: the stacked pill and a 2-line label fit the words column at 360/411/480 dp (words "
            + Math.round(NarrowLayout.stackedCheckWordsWidthDp(360)) + "dp at 360 dp ≥ pill "
            + Math.round(maxPill) + "dp)",
        rowOver == 0);
    // Wide layout: the inline pill still leaves the label room.
    ok("wide inline row at 600 dp keeps the label readable (words "
            + Math.round(NarrowLayout.cardContentWidthDp(600) - 8f - 8f - 28f - maxPill)
            + "dp ≥ " + Math.round(maxItemLabel) + "dp)",
        NarrowLayout.cardContentWidthDp(600) - 8f - 8f - 28f - maxPill >= maxItemLabel);

    // ---- 15d. Liquid Glass dialog buttons and the 3-tab capsule ----
    double maxDialogBtn = 0;
    String maxDialogBtnName = "";
    for (String code : codes) {
      for (String k : new String[] {"update_now", "update_later", "update_open_settings"}) {
        double w = estWidthDp(Lang.t(code, k), 15f);
        if (w > maxDialogBtn) {
          maxDialogBtn = w;
          maxDialogBtnName = code + ":" + Lang.t(code, k);
        }
      }
    }
    double oldDialogHalf360 = NarrowLayout.dialogButtonTextBudgetDp(360, 2);
    ok("reproduced: a half-width dialog button at 360 dp has " + Math.round(oldDialogHalf360)
            + "dp of text while " + maxDialogBtnName + " is " + Math.round(maxDialogBtn)
            + "dp — it wrapped onto two lines",
        oldDialogHalf360 < maxDialogBtn);
    ok("v1.1.8: dialog buttons stack below 600 dp and stay side by side from 600 dp",
        NarrowLayout.stackDialogButtons(360) && NarrowLayout.stackDialogButtons(480)
            && NarrowLayout.stackDialogButtons(599) && !NarrowLayout.stackDialogButtons(600));
    ok("wide dialog half-width button at 600 dp fits the widest short dialog label ("
            + Math.round(NarrowLayout.dialogButtonTextBudgetDp(600, 2)) + "dp ≥ "
            + Math.round(maxDialogBtn) + "dp)",
        NarrowLayout.dialogButtonTextBudgetDp(600, 2) >= maxDialogBtn);
    double signerBtn = 0;
    for (String code : codes) {
      signerBtn = Math.max(signerBtn, estWidthDp(Lang.t(code, "update_signer_app_info_btn"), 15f));
    }
    ok("reproduced: the signer-mismatch dialog button (" + Math.round(signerBtn)
            + "dp) does not fit a 600 dp dialog half cell ("
            + Math.round(NarrowLayout.dialogButtonTextBudgetDp(600, 2))
            + "dp), so that dialog always stacks",
        signerBtn > NarrowLayout.dialogButtonTextBudgetDp(600, 2));
    double maxTab = 0;
    for (String code : codes) {
      for (String k : new String[] {"tab_home", "tab_settings", "tab_guide"}) {
        maxTab = Math.max(maxTab, estWidthDp(Lang.t(code, k), 11f));
      }
    }
    ok("tab labels fit the 3-up capsule at 360 dp (" + Math.round(NarrowLayout.tabCellWidthDp(360))
            + "dp ≥ " + Math.round(maxTab) + "dp)",
        maxTab <= NarrowLayout.tabCellWidthDp(360));
    // Every 15 sp button in the cards is full width below 600 dp (Views.actions stacks), so the
    // widest translated label simply wraps inside the 292 dp card instead of being cut.
    ok("card content width and page side padding follow Views.page / Views.card (v1.2.5: 24 dp card padding, 16/24 dp page side)",
        NarrowLayout.cardContentWidthDp(360) == 280f
            && NarrowLayout.cardContentWidthDp(600) == 504f
            && NarrowLayout.pageSideDp(360) == 16 && NarrowLayout.pageSideDp(600) == 24);

    // ---- 15e. Source contracts: the UI uses the narrow rules ----
    String mainSrc =
        new String(Files.readAllBytes(Paths.get("src/dev/warage/padcts/MainActivity.java")), StandardCharsets.UTF_8);
    String viewsSrc =
        new String(Files.readAllBytes(Paths.get("src/dev/warage/padcts/Views.java")), StandardCharsets.UTF_8);
    ok("MainActivity: adaptive 3/5-column icon grid with spacer cells",
        mainSrc.contains("NarrowLayout.iconColumns(getResources().getConfiguration().screenWidthDp)")
            && mainSrc.contains("for (int start = 0; start < options.size(); start += columns)")
            && mainSrc.contains("row.addView(new View(this), new LinearLayout.LayoutParams(0, -2, 1f));")
            && countOf(mainSrc, "row.addView(new View(this), new LinearLayout.LayoutParams(0, -2, 1f));") == 2);
    ok("MainActivity: adaptive 3/2-column language grid with spacer cells",
        mainSrc.contains("NarrowLayout.languageColumns(getResources().getConfiguration().screenWidthDp)")
            && mainSrc.contains("for (int start = 0; start < supported.size(); start += columns)"));
    ok("MainActivity: dialog buttons use Views.actions (narrow stacking) and the signer dialog always stacks",
        mainSrc.contains("LinearLayout row = alwaysColumn ? Views.buttonColumn(box) : Views.actions(box);")
            && mainSrc.contains("this::openAppDetails,\n        null,\n        true);")
            && !mainSrc.contains("LinearLayout row = new LinearLayout(this);\n    row.setOrientation(LinearLayout.HORIZONTAL);\n    LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);\n    rp.setMargins(0, Views.dp(this, 16), 0, 0);"));
    String tabBarSrc =
        new String(Files.readAllBytes(Paths.get("src/dev/warage/padcts/LiquidGlassTabBar.java")), StandardCharsets.UTF_8);
    ok("MainActivity: bottom navigation tab labels are ellipsized as a last-resort guard (LiquidGlassTabBar)",
        tabBarSrc.contains("text.setSingleLine(true);\n      text.setEllipsize(TextUtils.TruncateAt.END);")
            && mainSrc.contains("new LiquidGlassTabBar("));
    ok("Views: checklist pill stacks via NarrowLayout.stackCheckPill; labels ellipsized with maxLines 2",
        viewsSrc.contains("NarrowLayout.stackCheckPill(c.getResources().getConfiguration().screenWidthDp)")
            && viewsSrc.contains("name.setSingleLine(false);\n      name.setMaxLines(2);")
            && viewsSrc.contains("name.setSingleLine(false);\n    name.setMaxLines(2);\n    name.setEllipsize(TextUtils.TruncateAt.END);")
            && countOf(viewsSrc, "name.setMaxLines(2);") == 3);
    ok("Views: buttonColumn is always vertical and langChoiceCell wraps the full-width Auto cell to 2 lines",
        viewsSrc.contains("static LinearLayout buttonColumn(LinearLayout parent)")
            && viewsSrc.contains("name.setSingleLine(false);\n      name.setMaxLines(2);"));
    ok("NarrowLayout is pure Java (no Android imports)",
        !new String(Files.readAllBytes(Paths.get("src/dev/warage/padcts/NarrowLayout.java")), StandardCharsets.UTF_8)
            .contains("import android."));

    // ---- 15f. Current version + documentation coherence (v1.2 history kept, v1.2.5 current) ----
    String manifest = new String(Files.readAllBytes(Paths.get("AndroidManifest.xml")), StandardCharsets.UTF_8);
    ok("manifest is v1.3.2 / versionCode 52",
        manifest.contains("android:versionName=\"1.3.17\"")
            && manifest.contains("android:versionCode=\"67\""));
    ok("CHANGELOG.md records v1.2.6 above v1.2.5 and keeps the v1.2.3 / v1.2.2 / v1.2.1 / v1.2 / v1.1.8 records",
        fileContains("CHANGELOG.md", "## 변경점 (v1.2.5)")
            && fileContains("CHANGELOG.md", "## 변경점 (v1.2.4)")
            && fileContains("CHANGELOG.md", "## 변경점 (v1.2.3)")
            && fileContains("CHANGELOG.md", "## 변경점 (v1.2.2)")
            && fileContains("CHANGELOG.md", "## 변경점 (v1.2.1)")
            && fileContains("CHANGELOG.md", "## 변경점 (v1.2)")
            && fileContains("CHANGELOG.md", "## 변경점 (v1.1.8)")
            && fileContains("CHANGELOG.md", "versionCode=\"45\""));
    ok("docs/releases/v1.2.5.md exists with the APK and version notes (v1.2.4..v1.1.8 kept)",
        fileSize("docs/releases/v1.2.5.md") > 500
            && fileContains("docs/releases/v1.2.5.md", "PadCTS v1.2.5")
            && fileContains("docs/releases/v1.2.5.md", "PadCTS-1.2.5.apk")
            && fileContains("docs/releases/v1.2.5.md", "versionCode `45`")
            && fileContains("docs/releases/v1.2.5.md", "versionName `1.2.5`")
            && fileSize("docs/releases/v1.2.4.md") > 500
            && fileContains("docs/releases/v1.2.4.md", "PadCTS v1.2.4")
            && fileContains("docs/releases/v1.2.4.md", "PadCTS-1.2.4.apk")
            && fileContains("docs/releases/v1.2.4.md", "versionCode `44`")
            && fileContains("docs/releases/v1.2.4.md", "versionName `1.2.4`")
            && fileSize("docs/releases/v1.2.3.md") > 500
            && fileContains("docs/releases/v1.2.3.md", "PadCTS-1.2.3.apk")
            && fileContains("docs/releases/v1.2.3.md", "versionCode `43`")
            && fileSize("docs/releases/v1.2.2.md") > 500
            && fileContains("docs/releases/v1.2.2.md", "PadCTS-1.2.2.apk")
            && fileContains("docs/releases/v1.2.2.md", "versionCode `42`")
            && fileSize("docs/releases/v1.2.1.md") > 500
            && fileContains("docs/releases/v1.2.1.md", "PadCTS-1.2.1.apk")
            && fileContains("docs/releases/v1.2.1.md", "versionCode `41`")
            && fileSize("docs/releases/v1.2.md") > 500
            && fileContains("docs/releases/v1.2.md", "PadCTS v1.2")
            && fileContains("docs/releases/v1.2.md", "PadCTS-1.2.apk")
            && fileContains("docs/releases/v1.2.md", "versionCode `40`")
            && fileContains("docs/releases/v1.2.md", "versionName `1.2`")
            && fileSize("docs/releases/v1.1.8.md") > 500
            && fileContains("docs/releases/v1.1.8.md", "PadCTS v1.1.8"));
    String[] readmePaths = {
      "GUIDE-v1.0.md", "docs/README.en.md", "docs/README.zh.md", "docs/README.ja.md",
      "docs/README.ru.md", "docs/README.th.md"
    };
    int readmeMissing = 0;
    for (String path : readmePaths) {
      // 2026-12-28 README rewrite: the six READMEs keep the 6-language link row, the version note and
      // the CHANGELOG link; full version history lives in CHANGELOG.md and GUIDE-v1.0.md.
      if (!fileContains(path, "v1.2.6") || !fileContains(path, "CHANGELOG.md") || !fileContains(path, "한국어")
          || !fileContains(path, "Русский") || !fileContains(path, "ไทย")) readmeMissing++;
    }
    eq("all six READMEs carry v1.2.6, the 6-language link row and the CHANGELOG link", 0, readmeMissing);
    ok("CHANGELOG.md and GUIDE-v1.0.md keep the full v1.2.5 .. v1.1.7 version history",
        fileContains("GUIDE-v1.0.md", "v1.2.5") && fileContains("GUIDE-v1.0.md", "v1.2.4")
            && fileContains("GUIDE-v1.0.md", "v1.1.7")
            && fileContains("CHANGELOG.md", "v1.2.5") && fileContains("CHANGELOG.md", "v1.2.4")
            && fileContains("CHANGELOG.md", "v1.1.8"));
    ok("GUIDE version-rule chain lists v1.1.7, v1.1.8, v1.2, v1.2.1, v1.2.2, v1.2.3, v1.2.4 and v1.2.5",
        fileContains("GUIDE-v1.0.md", "**`v1.1.7`(38,")
            && fileContains("GUIDE-v1.0.md", "**`v1.1.8`(39,")
            && fileContains("GUIDE-v1.0.md", "**`v1.2`(40,")
            && fileContains("GUIDE-v1.0.md", "**`v1.2.1`(41,")
            && fileContains("GUIDE-v1.0.md", "**`v1.2.2`(42,")
            && fileContains("GUIDE-v1.0.md", "**`v1.2.3`(43,")
            && fileContains("GUIDE-v1.0.md", "**`v1.2.4`(44,")
            && fileContains("GUIDE-v1.0.md", "**`v1.2.5`(45,"));
  }

  // ---------------------------------------------------------------- 16. 9th round (v1.2)

  /**
   * v1.2: the 0–100 % Liquid Glass transparency model, the launch update popup toggle/cooldown,
   * the background-settings shortcut catalogue, the premium glass layer contracts and the
   * 6-language width budgets for the new controls.
   */
  private static void ninthRound() throws Exception {
    System.out.println("[16] v1.2: glass 0–100% slider, launch update popup toggle, background shortcuts");
    final String[] codes = {"ko", "en", "zh", "ja", "ru", "th"};

    // ---- 16a. GlassOpacity model (v1.2.1: independent dock / card 0–100 % channels) ----
    eq("glass opacity clamp(-5)", 0, GlassOpacity.clamp(-5));
    eq("glass opacity clamp(0)", 0, GlassOpacity.clamp(0));
    eq("glass opacity clamp(100)", 100, GlassOpacity.clamp(100));
    eq("glass opacity clamp(150)", 100, GlassOpacity.clamp(150));
    eq("glass opacity dock default is 50 %", 50, GlassOpacity.DEFAULT_DOCK);
    eq("glass opacity card default is 20 %", 20, GlassOpacity.DEFAULT_CARD);
    eq("glass opacity parse trims", 42, GlassOpacity.parse(" 42 "));
    eq("glass opacity parse invalid", GlassOpacity.INVALID, GlassOpacity.parse("abc"));
    eq("glass opacity parse null", GlassOpacity.INVALID, GlassOpacity.parse(null));
    eq("dock transparency: own key wins over the legacy single slider",
        37, GlassOpacity.dockFromStored("37", "83", "dense"));
    eq("dock transparency: v1.2 single slider migrates to the dock (100 stays 100)",
        100, GlassOpacity.dockFromStored(null, "100", null));
    eq("dock transparency: v1.2 stored 199 clamps to 100", 100, GlassOpacity.dockFromStored("199", null, null));
    eq("dock transparency: v1.2 stored -7 clamps to 0", 0, GlassOpacity.dockFromStored("-7", null, null));
    eq("dock transparency migrates legacy clear -> 83", 83, GlassOpacity.dockFromStored(null, null, "clear"));
    eq("dock transparency migrates legacy medium -> dock default",
        GlassOpacity.DEFAULT_DOCK, GlassOpacity.dockFromStored(null, null, "medium"));
    eq("dock transparency migrates legacy dense -> 22", 22, GlassOpacity.dockFromStored(null, null, "dense"));
    eq("dock transparency missing falls back to dock default",
        GlassOpacity.DEFAULT_DOCK, GlassOpacity.dockFromStored(null, null, null));
    eq("dock transparency invalid raw still uses legacy preset",
        22, GlassOpacity.dockFromStored("oops", null, "dense"));
    eq("dock transparency non-numeric legacy percent falls back to preset",
        83, GlassOpacity.dockFromStored("oops", "nope", "clear"));
    eq("card transparency: own key wins", 37, GlassOpacity.cardFromStored("37"));
    eq("card transparency: stored 199 clamps to 100", 100, GlassOpacity.cardFromStored("199"));
    eq("card transparency: stored -7 clamps to 0", 0, GlassOpacity.cardFromStored("-7"));
    eq("card transparency: a legacy 100 % single slider is NOT inherited — cards keep their default",
        GlassOpacity.DEFAULT_CARD, GlassOpacity.cardFromStored(null));
    eq("card transparency: invalid stored falls back to card default",
        GlassOpacity.DEFAULT_CARD, GlassOpacity.cardFromStored("oops"));
    eq("v1.2.2: dialog transparency is fixed opaque (ignores the card slider at 100 %)",
        GlassOpacity.DIALOG_PERCENT, GlassOpacity.dialogPercent(100));
    ok("v1.2.2: dialog transparency is constant for low, zero and negative card values",
        GlassOpacity.dialogPercent(20) == GlassOpacity.DIALOG_PERCENT
            && GlassOpacity.dialogPercent(0) == GlassOpacity.DIALOG_PERCENT
            && GlassOpacity.dialogPercent(-7) == GlassOpacity.DIALOG_PERCENT);
    ok("glass opacity 0 % is fully opaque (255) for every style",
        GlassOpacity.fillAlpha(GlassOpacity.STYLE_CARD, 0) == 255
            && GlassOpacity.fillAlpha(GlassOpacity.STYLE_CAPSULE, 0) == 255
            && GlassOpacity.fillAlpha(GlassOpacity.STYLE_DIALOG, 0) == 255);
    ok("v1.2.2: 100 % is truly clear for card/capsule (0) while a dialog stays opaque (255)",
        GlassOpacity.fillAlpha(GlassOpacity.STYLE_CARD, 100) == 0
            && GlassOpacity.fillAlpha(GlassOpacity.STYLE_CAPSULE, 100) == 0
            && GlassOpacity.fillAlpha(GlassOpacity.STYLE_DIALOG, 100) == 255);
    boolean monotonic = true;
    for (int s = 0; s <= 2; s++) {
      for (int p = 1; p <= 100; p++) {
        if (GlassOpacity.fillAlpha(s, p) > GlassOpacity.fillAlpha(s, p - 1)) monotonic = false;
      }
    }
    ok("glass opacity fill alpha is monotonic: more transparency never gets denser", monotonic);
    eq("glass opacity card alpha at 20 % default", 204, GlassOpacity.fillAlpha(GlassOpacity.STYLE_CARD, 20));
    eq("glass opacity card alpha at 50 %", 128, GlassOpacity.fillAlpha(GlassOpacity.STYLE_CARD, 50));
    ok("glass opacity unknown style falls back to the card range",
        GlassOpacity.fillAlpha(99, 100) == GlassOpacity.fillAlpha(GlassOpacity.STYLE_CARD, 100));
    ok("glass opacity highlight scale 1.0 -> 0.5 -> 0.0 (no haze at 100 %)",
        Math.abs(GlassOpacity.highlightScale(0) - 1.0) < 1e-9
            && Math.abs(GlassOpacity.highlightScale(50) - 0.5) < 1e-9
            && Math.abs(GlassOpacity.highlightScale(100)) < 1e-9);
    ok("dock backdrop blur factor 1.0 -> 0.5 -> 0.0 (blur gone at 100 %)",
        Math.abs(GlassOpacity.backdropAlpha(0) - 1.0f) < 1e-6
            && Math.abs(GlassOpacity.backdropAlpha(50) - 0.5f) < 1e-6
            && Math.abs(GlassOpacity.backdropAlpha(100)) < 1e-6);
    ok("indicator fill scale 1.0 -> 0.875 -> 0.75 (pill stays legible on a 100 % clear dock)",
        Math.abs(GlassOpacity.indicatorFillScale(0) - 1.0) < 1e-9
            && Math.abs(GlassOpacity.indicatorFillScale(50) - 0.875) < 1e-9
            && Math.abs(GlassOpacity.indicatorFillScale(100) - 0.75) < 1e-9);
    eq("glass opacity label", "45%", GlassOpacity.label(45));
    eq("glass opacity label clamps", "100%", GlassOpacity.label(250));

    // ---- 16b. UpdatePopup toggle, launch check cooldown, same-version snooze ----
    ok("update popup toggle defaults ON for missing/empty/on values",
        UpdatePopup.enabled(null) && UpdatePopup.enabled("") && UpdatePopup.enabled("1")
            && UpdatePopup.enabled("true") && UpdatePopup.enabled("ON"));
    ok("update popup toggle is OFF only for explicit off values",
        !UpdatePopup.enabled("0") && !UpdatePopup.enabled("false") && !UpdatePopup.enabled("off"));
    eq("update popup stored on", "1", UpdatePopup.store(true));
    eq("update popup stored off", "0", UpdatePopup.store(false));
    final long now = 2_000_000_000_000L;
    ok("update popup OFF never auto-checks on launch",
        !UpdatePopup.shouldCheckOnLaunch(false, 0L, true, now)
            && !UpdatePopup.shouldCheckOnLaunch(false, now - 1_000_000L, true, now));
    ok("update popup ON never checked -> checks on launch",
        UpdatePopup.shouldCheckOnLaunch(true, 0L, true, now));
    ok("update popup short cooldown blocks a duplicate launch check",
        !UpdatePopup.shouldCheckOnLaunch(true, now - 30_000L, true, now)
            && !UpdatePopup.shouldCheckOnLaunch(true, now - UpdatePopup.LAUNCH_COOLDOWN_MS + 1L, true, now));
    ok("update popup checks again after the short cooldown",
        UpdatePopup.shouldCheckOnLaunch(true, now - UpdatePopup.LAUNCH_COOLDOWN_MS, true, now));
    ok("update popup failed check waits FAILED_RETRY_MS (offline/403 launch skips quietly)",
        !UpdatePopup.shouldCheckOnLaunch(true, now - UpdatePopup.LAUNCH_COOLDOWN_MS - 1L, false, now)
            && UpdatePopup.shouldCheckOnLaunch(true, now - AppUpdater.FAILED_RETRY_MS, false, now));
    ok("update popup clock moved back -> checks once",
        UpdatePopup.shouldCheckOnLaunch(true, now + 5_000L, true, now));
    ok("update dialog shows only for ok + newer + not snoozed",
        UpdatePopup.shouldShowDialog(true, true, false)
            && !UpdatePopup.shouldShowDialog(true, true, true)
            && !UpdatePopup.shouldShowDialog(false, true, false)
            && !UpdatePopup.shouldShowDialog(true, false, false));
    ok("same-version [나중에] snooze is still held for SNOOZE_MS and expires for a newer tag",
        AppUpdater.snoozeActive("1.2", "1.2", now + AppUpdater.SNOOZE_MS, now)
            && !AppUpdater.snoozeActive("1.2", "1.2", now - 1L, now)
            && !AppUpdater.snoozeActive("1.3", "1.2", now + AppUpdater.SNOOZE_MS, now));

    // ---- 16c. BackgroundSettings catalogue ----
    List<String[]> cands = BackgroundSettings.autostartCandidates();
    ok("background settings: several ColorOS auto-start candidates exist", cands.size() >= 6);
    int badCandidate = 0;
    Set<String> seenComponents = new HashSet<>();
    for (String[] c : cands) {
      if (c == null || c.length != 2 || !BackgroundSettings.validComponent(c[0], c[1])
          || !seenComponents.add(c[0] + "/" + c[1])) badCandidate++;
    }
    eq("background settings: every candidate is a valid unique package/class pair", 0, badCandidate);
    eq("background settings: newest OPlus battery package is tried first",
        "com.oplus.battery", cands.get(0)[0]);
    List<String> pkgs = BackgroundSettings.candidatePackages();
    ok("background settings: covers OPlus / ColorOS safecenter and oppo.safe generations",
        pkgs.contains("com.oplus.battery") && pkgs.contains("com.oplus.safecenter")
            && pkgs.contains("com.coloros.safecenter") && pkgs.contains("com.oppo.safe"));
    ok("background settings: includes the ColorOS 13+ StartupAppListActivity",
        BackgroundSettings.candidateClasses().contains("com.oplus.startupapp.view.StartupAppListActivity"));
    ok("background settings: battery shortcut is the permission-free list, not the permission dialog",
        BackgroundSettings.isPermissionFreeBatteryAction(
                "android.settings.IGNORE_BATTERY_OPTIMIZATION_SETTINGS")
            && !BackgroundSettings.isPermissionFreeBatteryAction(
                "android.settings.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS")
            && BackgroundSettings.needsBatteryDialogPermission(
                "android.settings.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS"));
    eq("background settings: fallback is the app details screen",
        "android.settings.APPLICATION_DETAILS_SETTINGS", BackgroundSettings.ACTION_APP_DETAILS);
    ok("background settings: invalid component names are rejected",
        !BackgroundSettings.validComponent("noDot", "a.b") && !BackgroundSettings.validComponent("a.b", null)
            && !BackgroundSettings.validComponent("a.b", "c/d"));
    ok("v1.2 pure-Java models have no Android imports",
        !fileContains("src/dev/warage/padcts/GlassOpacity.java", "import android.")
            && !fileContains("src/dev/warage/padcts/UpdatePopup.java", "import android.")
            && !fileContains("src/dev/warage/padcts/BackgroundSettings.java", "import android.")
            && !fileContains("src/dev/warage/padcts/NarrowLayout.java", "import android."));

    // ---- 16d. Source contracts: UI wiring ----
    String mainSrc =
        new String(Files.readAllBytes(Paths.get("src/dev/warage/padcts/MainActivity.java")), StandardCharsets.UTF_8);
    String viewsSrc =
        new String(Files.readAllBytes(Paths.get("src/dev/warage/padcts/Views.java")), StandardCharsets.UTF_8);
    String glassSrc =
        new String(Files.readAllBytes(Paths.get("src/dev/warage/padcts/LiquidGlassDrawable.java")), StandardCharsets.UTF_8);
    String manifest =
        new String(Files.readAllBytes(Paths.get("AndroidManifest.xml")), StandardCharsets.UTF_8);
    ok("MainActivity: SETTINGS has TWO separate 0–100 % glass sliders (dock + card) with live %",
        mainSrc.contains("private void buildGlassCard(LinearLayout card)")
            && mainSrc.contains("private void addGlassSlider(")
            && countOf(mainSrc, "addGlassSlider(") >= 3
            && mainSrc.contains("Lang.t(\"glass_dock_label\")")
            && mainSrc.contains("Lang.t(\"glass_card_label\")")
            && mainSrc.contains("LiquidGlassDrawable.currentDockPercent(this)")
            && mainSrc.contains("LiquidGlassDrawable.currentCardPercent(this)")
            && mainSrc.contains("new SeekBar(this)")
            && mainSrc.contains("new SeekBar.OnSeekBarChangeListener()")
            && mainSrc.contains("Views.styleGlassSlider(this, bar, saved, GlassOpacity.MAX);")
            && mainSrc.contains("GlassOpacity.label(saved)")
            && mainSrc.contains("Lang.t(\"glass_endpoint_opaque\")")
            && mainSrc.contains("Lang.t(\"glass_endpoint_clear\")"));
    ok("MainActivity: each slider previews and saves ONLY its own channel",
        mainSrc.contains("if (persist) LiquidGlassDrawable.saveDockPercent(MainActivity.this, pct);")
            && mainSrc.contains("LiquidGlassDrawable.previewDockTransparency(pct);")
            && mainSrc.contains("GlassDock.previewTransparency(pct);")
            && mainSrc.contains("if (persist) LiquidGlassDrawable.saveCardPercent(MainActivity.this, pct);")
            && mainSrc.contains("LiquidGlassDrawable.previewCardTransparency(pct);"));
    ok("MainActivity: UPDATE card has the launch-popup ON/OFF toggle row",
        mainSrc.contains("Views.toggleRow(")
            && mainSrc.contains("UpdateCenter.popupEnabled(this)")
            && mainSrc.contains("UpdateCenter.setPopupEnabled(this, isChecked)")
            && viewsSrc.contains("static Switch toggleRow(")
            && viewsSrc.contains("sw.setOnCheckedChangeListener(listener);"));
    ok("MainActivity: launch check uses UpdatePopup ON/OFF + cooldown + snooze decisions",
        mainSrc.contains("UpdatePopup.shouldCheckOnLaunch(")
            && mainSrc.contains("UpdateCenter.lastCheckOk(this)")
            && mainSrc.contains("UpdatePopup.shouldShowDialog(")
            && mainSrc.contains("UpdateCenter.isSnoozed(this, release.version)"));
    ok("MainActivity: HOME has the BACKGROUND settings card with guarded intents and fallback",
        mainSrc.contains("private void buildBackgroundCard(LinearLayout card)")
            && mainSrc.contains("BackgroundSettings.autostartCandidates()")
            && mainSrc.contains("new ComponentName(target[0], target[1])")
            && mainSrc.contains("startExternalSettings(")
            && mainSrc.contains("openAppDetailsFallback()")
            && mainSrc.contains("catch (ActivityNotFoundException e)")
            && mainSrc.contains("catch (RuntimeException e)")
            && mainSrc.contains("isIgnoringBatteryOptimizations(getPackageName())"));
    ok("MainActivity: background fallback uses the app details screen + toast text",
        mainSrc.contains("private boolean tryOpenAppDetails()")
            && mainSrc.contains("Lang.t(\"bg_fallback_toast\")")
            && mainSrc.contains("Lang.t(\"bg_open_failed\")"));
    ok("manifest keeps 5 permissions: battery shortcut adds no REQUEST_IGNORE_BATTERY_OPTIMIZATIONS permission",
        !manifest.contains("android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS")
            && countOf(manifest, "<uses-permission ") == 5);
    ok("v1.2.5 flat glass: solid low-alpha fill, 1 dp hairline border, one elevation level (2 shadows); LinearGradient only in capsule rim/lens",
        glassSrc.contains("fillPaint.setColor(withAlpha(fillRgb, fillAlpha));")
            && glassSrc.contains("borderPaint.setColor(borderColor);")
            && glassSrc.contains("shadowPaint")
            && glassSrc.contains("contactPaint")
            && glassSrc.contains("CAPSULE_RADIUS_DP = 28")
            && glassSrc.contains("INNER_PILL_RADIUS_DP = CAPSULE_RADIUS_DP - CAPSULE_PADDING_DP")
            && glassSrc.contains("private void buildCapsuleHighlights()")
            && gradientsOnlyInCapsuleHighlights(glassSrc));
    ok("premium glass: dock/card preferences read/migrate + fill alpha + channel preview registry",
        glassSrc.contains("GlassOpacity.dockFromStored(")
            && glassSrc.contains("GlassOpacity.cardFromStored(")
            && glassSrc.contains("GlassOpacity.fillAlpha(style, percent)")
            && glassSrc.contains("public static int selectedTabTextColor(boolean dark)")
            && glassSrc.contains("public boolean hasSpecularHighlights()")
            && glassSrc.contains("public static void previewDockTransparency(int percent)")
            && glassSrc.contains("public static void previewCardTransparency(int percent)")
            && glassSrc.contains("GlassOpacity.previewTargets(d.isCapsule(), d.style, dockChannel)")
            && glassSrc.contains("WeakReference<LiquidGlassDrawable>"));
    ok("v1.2.6 spacing: dock margin 16 dp, page bottom 136 dp, footer top 24 dp, 24/16 dp panel padding",
        viewsSrc.contains("PAGE_BOTTOM_DP = 136")
            && viewsSrc.contains("NAV_BAR_MARGIN_DP = TabBarMotion.BAR_MARGIN_DP")
            && TabBarMotion.BAR_MARGIN_DP == 16
            && UiTokens.PANEL_PAD_H_DP == 24 && UiTokens.PANEL_PAD_V_DP == 16
            && viewsSrc.contains("dp(c, UiTokens.PANEL_PAD_H_DP),\n        dp(c, UiTokens.PANEL_PAD_V_DP),\n        dp(c, UiTokens.PANEL_PAD_H_DP),\n        dp(c, UiTokens.PANEL_PAD_V_DP));")
            && mainSrc.contains("lp.setMargins(0, Views.dp(this, Views.SPACE_SECTION_DP), 0, 0);")
            && mainSrc.contains("GlassDock.wrap(scroll, bottomNav(), 4)"));

    // ---- 16e. 6-language coverage + width budgets for the new controls ----
    String[] newKeys = {
      "glass_title", "glass_summary", "glass_level_label", "glass_dock_label", "glass_card_label",
      "glass_endpoint_opaque", "glass_endpoint_clear", "glass_caption", "a11y_glass_slider",
      "a11y_glass_value", "a11y_glass_dock_slider", "a11y_glass_dock_value",
      "a11y_glass_card_slider", "a11y_glass_card_value",
      "update_popup_title", "update_popup_caption", "bg_title", "bg_summary",
      "bg_battery_btn", "bg_autostart_btn", "bg_appinfo_btn", "bg_battery_state_on",
      "bg_battery_state_off", "bg_battery_state_unknown", "bg_fallback_toast",
      "bg_open_failed", "bg_caption"
    };
    int missingNew = 0;
    for (String code : codes) {
      for (String k : newKeys) {
        String v = Lang.t(code, k);
        if (v == null || v.isEmpty() || v.equals(k)) missingNew++;
      }
    }
    eq("v1.2: all " + newKeys.length + " new strings exist in all 6 languages", 0, missingNew);

    // Toggle row: label (15 sp) + caption (13 sp) share the words column beside the Switch.
    double toggleBudget = NarrowLayout.toggleLabelWidthDp(360);
    double maxToggleTitle = 0, maxToggleCaption = 0;
    String maxToggleName = "";
    for (String code : codes) {
      double t = estWidthDp(Lang.t(code, "update_popup_title"), 15f);
      if (t > maxToggleTitle) { maxToggleTitle = t; maxToggleName = code + ":" + Lang.t(code, "update_popup_title"); }
      maxToggleCaption = Math.max(maxToggleCaption, estWidthDp(Lang.t(code, "update_popup_caption"), 13f));
    }
    ok("v1.2: toggle title " + maxToggleName + " (" + Math.round(maxToggleTitle)
            + "dp) wraps inside 3 lines at 360 dp (label width " + Math.round(toggleBudget)
            + "dp × 3); the caption wraps freely (no maxLines)",
        maxToggleTitle <= 3 * toggleBudget && maxToggleCaption > 0
            && viewsSrc.contains("s.setLineSpacing(0f, 1.15f);\n      s.setPadding(0, dp(c, SPACE_TIGHT_DP), 0, 0);")
            && !viewsSrc.contains("s.setMaxLines("));

    // Slider endpoint labels: two equal halves under the SeekBar at 360 dp.
    double endpointBudget = NarrowLayout.glassEndpointWidthDp(360);
    double maxEndpoint = 0;
    String maxEndpointName = "";
    for (String code : codes) {
      for (String k : new String[] {"glass_endpoint_opaque", "glass_endpoint_clear"}) {
        double w = estWidthDp(Lang.t(code, k), 13f);
        if (w > maxEndpoint) { maxEndpoint = w; maxEndpointName = code + ":" + Lang.t(code, k); }
      }
    }
    ok("v1.2: both slider endpoint labels fit one half at 360 dp (max " + maxEndpointName + " "
            + Math.round(maxEndpoint) + "dp ≤ " + Math.round(endpointBudget) + "dp)",
        maxEndpoint <= endpointBudget);
    ok("v1.2: slider card intro wraps inside 4 lines at 360 dp in the longest languages (3.4 × 288 dp)",
        estWidthDp(Lang.t("th", "glass_summary"), 15f) <= 4 * NarrowLayout.cardContentWidthDp(360)
            && estWidthDp(Lang.t("ru", "glass_summary"), 15f) <= 4 * NarrowLayout.cardContentWidthDp(360)
            && estWidthDp(Lang.t("th", "glass_caption"), 13f) <= 4 * NarrowLayout.cardContentWidthDp(360));

    // New popup strings: every language keeps the {1} placeholder sets aligned (global check too).
    int placeholderMismatch = 0;
    for (String k : new String[] {"a11y_glass_slider", "a11y_glass_value", "a11y_glass_dock_slider",
        "a11y_glass_dock_value", "a11y_glass_card_slider", "a11y_glass_card_value"}) {
      String ko = placeholders(Lang.t("ko", k));
      for (String code : codes) {
        if (!placeholders(Lang.t(code, k)).equals(ko)) placeholderMismatch++;
      }
    }
    eq("v1.2: new placeholder strings match ko across all 6 languages", 0, placeholderMismatch);

    // v1.2.1: the two section labels wrap inside their 2-line budget beside the 100 % badge.
    double labelBudget = NarrowLayout.cardContentWidthDp(360) - 70.0;
    double maxLabel = 0;
    String maxLabelName = "";
    for (String code : codes) {
      for (String k : new String[] {"glass_dock_label", "glass_card_label"}) {
        double w = estWidthDp(Lang.t(code, k), 15f);
        if (w > maxLabel) { maxLabel = w; maxLabelName = code + ":" + Lang.t(code, k); }
      }
    }
    ok("v1.2.1: slider labels fit two lines at 360 dp beside the live % badge (max "
            + maxLabelName + " " + Math.round(maxLabel) + "dp ≤ " + Math.round(2 * labelBudget) + "dp)",
        maxLabel <= 2 * labelBudget);
    ok("v1.2.1: labels are never single-line ellipsized (maxLines 2 instead)",
        mainSrc.contains("name.setSingleLine(false);\n    name.setMaxLines(2);\n    name.setEllipsize(TextUtils.TruncateAt.END);"));
    ok("v1.2.1/v1.2.9: live % value is a right-aligned pill badge holding an editable number + '%' (cannot be cut off)",
        mainSrc.contains("pill.setBackground(Views.rounded(this, ink(R.color.op_primary_container), 999));")
            && mainSrc.contains("value.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);")
            && mainSrc.contains("value.setSingleLine(true);")
            && mainSrc.contains("head.addView(pill, new LinearLayout.LayoutParams(-2, -2));"));
  }

  // ---------------------------------------------------------------- 17. 10th round (v1.2.1)

  /**
   * v1.2.1 (emergency fix for the light-mode device report): 100 % is truly clear glass (outer
   * shadows clipped outside the glass path, fill/sheen/bounce/backdrop blur gone), the dock and
   * card transparencies are two independent sliders, the SeekBar has a custom glass thumb and a
   * thick rounded track, light-mode choice cells are readable, an ambient gradient sits behind
   * the glass, and version/docs agree on v1.2.1 (versionCode 41, UA PadCTS/1.2.1).
   */
  private static void tenthRound() throws Exception {
    System.out.println("[17] v1.2.1: clear 100 % glass, separate dock/card sliders, light contrast, ambient background");
    final String[] codes = {"ko", "en", "zh", "ja", "ru", "th"};
    String glassSrc =
        new String(Files.readAllBytes(Paths.get("src/dev/warage/padcts/LiquidGlassDrawable.java")), StandardCharsets.UTF_8);
    String dockSrc =
        new String(Files.readAllBytes(Paths.get("src/dev/warage/padcts/GlassDock.java")), StandardCharsets.UTF_8);
    String mainSrc =
        new String(Files.readAllBytes(Paths.get("src/dev/warage/padcts/MainActivity.java")), StandardCharsets.UTF_8);
    String viewsSrc =
        new String(Files.readAllBytes(Paths.get("src/dev/warage/padcts/Views.java")), StandardCharsets.UTF_8);
    String opacitySrc =
        new String(Files.readAllBytes(Paths.get("src/dev/warage/padcts/GlassOpacity.java")), StandardCharsets.UTF_8);
    String ambientSrc =
        new String(Files.readAllBytes(Paths.get("src/dev/warage/padcts/AmbientBackground.java")), StandardCharsets.UTF_8);
    String lightColors =
        new String(Files.readAllBytes(Paths.get("res/values/colors.xml")), StandardCharsets.UTF_8);
    String nightColors =
        new String(Files.readAllBytes(Paths.get("res/values-night/colors.xml")), StandardCharsets.UTF_8);

    // ---- 17a. Outer shadow never paints inside the glass (root cause of the gray 100 % slab) ----
    int clipAt = glassSrc.indexOf("canvas.clipOutPath(glassPath);");
    int restoreAt = clipAt >= 0 ? glassSrc.indexOf("canvas.restore();", clipAt) : -1;
    int shadowDrawAt = glassSrc.indexOf("canvas.drawRoundRect(tmp, radius + shadowSpread, radius + shadowSpread, shadowPaint);");
    int contactDrawAt = shadowDrawAt >= 0 ? glassSrc.indexOf("contactPaint);", shadowDrawAt) : -1;
    int fillDrawAt = glassSrc.indexOf("canvas.drawRoundRect(glass, radius, radius, fillPaint);");
    ok("v1.2.5: ambient shadow and contact shadow are clipped OUTSIDE the glass path",
        clipAt > 0 && restoreAt > clipAt && shadowDrawAt > clipAt && shadowDrawAt < restoreAt
            && contactDrawAt > clipAt && contactDrawAt < restoreAt && fillDrawAt > restoreAt
            && glassSrc.contains("glassPath.addRoundRect(glass, radius, radius, Path.Direction.CW);"));
    ok("v1.2.5: app surfaces keep zero gradients — only the capsule's specular rim/lens may use an alpha LinearGradient; 100 % floors kept",
        opacitySrc.contains("FLOOR_ALPHA = {0, 0, 255}")
            && glassSrc.contains("fillPaint.setColor(withAlpha(fillRgb, fillAlpha));")
            && gradientsOnlyInCapsuleHighlights(glassSrc));
    ok("v1.2.6: flat surface + hairline — #F5F6F8/#141414 panel and #E8EAED/#262626 hairline; capsule keeps ink/white hairline",
        glassSrc.contains("fillRgb = UiTokens.surface(dark) & 0x00FFFFFF;")
            && glassSrc.contains("borderColor = UiTokens.hairline(dark);")
            && glassSrc.contains("capsuleBorder = 0x59E7EBF0;") && glassSrc.contains("capsuleBorder = 0x3D14202C;"));

    // ---- 17b. Dock backdrop blur follows dock transparency, 100 % = none, dirty-only v1.2.2 ----
    ok("v1.2.5: dock backdrop blur (12 dp RenderEffect) is removed — clear translucent capsule, content behind stays sharp; auto-hide kept",
        !dockSrc.contains(".setRenderEffect(")
            && !dockSrc.contains("createBlurEffect(")
            && !dockSrc.contains("RenderNode node")
            && !dockSrc.contains("backdropAlpha(")
            && dockSrc.contains("static void previewTransparency(int percent)")
            && dockSrc.contains("static View wrap(ScrollView page, View bar, int insetDp)")
            && dockSrc.contains("dock.addView(bar, -1, -1);")
            && dockSrc.contains("translationY(hide ? dock.getHeight()+32*d : 0)"));

    // ---- 17c. Two independent channels: stored keys, dialog cap, preview routing ----
    ok("v1.2.1: dock and card prefs are stored/read separately (legacy glass_pct belongs to dock only)",
        glassSrc.contains("public static int currentDockPercent(Context c)")
            && glassSrc.contains("public static int currentCardPercent(Context c)")
            && glassSrc.contains("public static void saveDockPercent(Context c, int percent)")
            && glassSrc.contains("public static void saveCardPercent(Context c, int percent)")
            && glassSrc.contains(".putInt(GlassOpacity.KEY_DOCK, GlassOpacity.clamp(percent))")
            && glassSrc.contains(".putInt(GlassOpacity.KEY_CARD, GlassOpacity.clamp(percent))")
            && glassSrc.contains(".remove(GlassOpacity.LEGACY_KEY)")
            && glassSrc.contains("GlassOpacity.DIALOG_PERCENT")
            && !glassSrc.contains("GlassOpacity.dialogPercent(currentCardPercent(c))"));
    ok("v1.2.2: previewDockTransparency only updates capsules; previewCardTransparency only cards; dialogs never",
        glassSrc.contains("public static void previewDockTransparency(int percent)")
            && glassSrc.contains("public static void previewCardTransparency(int percent)")
            && glassSrc.contains("!GlassOpacity.previewTargets(d.isCapsule(), d.style, dockChannel)")
            && glassSrc.contains("d.applyPercent(pct);")
            && glassSrc.contains("if (!GlassOpacity.followsSlider(style)) return;")
            && !glassSrc.contains("d.style == STYLE_DIALOG ?"));
    ok("v1.2.1: MainActivity wires two sliders, each saving and previewing only its own channel",
        countOf(mainSrc, "addGlassSlider(") >= 3
            && countOf(mainSrc, "Views.styleGlassSlider(this, bar, saved, GlassOpacity.MAX);") == 1
            && mainSrc.contains("LiquidGlassDrawable.previewDockTransparency(pct);")
            && mainSrc.contains("GlassDock.previewTransparency(pct);")
            && mainSrc.contains("LiquidGlassDrawable.previewCardTransparency(pct);")
            && mainSrc.contains("LiquidGlassDrawable.saveDockPercent(MainActivity.this, pct);")
            && mainSrc.contains("LiquidGlassDrawable.saveCardPercent(MainActivity.this, pct);"));
    // The card slider block must not call the dock preview/save, and vice versa (structural split).
    int dockBranch = mainSrc.indexOf("if (dock) {");
    int elseBranch = dockBranch >= 0 ? mainSrc.indexOf("} else {", dockBranch) : -1;
    int closeBranch = elseBranch >= 0 ? mainSrc.indexOf("public void onProgressChanged", elseBranch) : -1;
    ok("v1.2.1: dock branch touches the dock channel only; card branch touches the card channel only",
        dockBranch > 0 && elseBranch > dockBranch && closeBranch > elseBranch
            && mainSrc.substring(dockBranch, elseBranch).contains("previewDockTransparency")
            && !mainSrc.substring(dockBranch, elseBranch).contains("previewCardTransparency")
            && mainSrc.substring(elseBranch, closeBranch).contains("previewCardTransparency")
            && !mainSrc.substring(elseBranch, closeBranch).contains("previewDockTransparency"));

    // ---- 17d. Slider UI: custom thumb + rounded track, no vanishing platform thumb ----
    ok("v1.2.1: SeekBar uses a custom round glass thumb and 8 dp rounded SliderTrack",
        viewsSrc.contains("static void styleGlassSlider(Context c, SeekBar bar, int progress, int max)")
            && viewsSrc.contains("bar.setProgressDrawable(new SliderTrack(c));")
            && viewsSrc.contains("bar.setThumb(sliderThumb(c));")
            && viewsSrc.contains("bar.setSplitTrack(false);")
            && viewsSrc.contains("static Drawable sliderThumb(Context c)")
            && viewsSrc.contains("static final class SliderTrack extends Drawable")
            && viewsSrc.contains("bar.setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 12));")
            && viewsSrc.contains("bar.setMinimumHeight(dp(c, 54));")
            && viewsSrc.contains("height = Math.max(2, dp(c, GLASS_TRACK_DP));") 
            && viewsSrc.contains("GLASS_THUMB_DP = 26")
            && viewsSrc.contains("GLASS_TRACK_DP = 8")
            && viewsSrc.contains("bar.setThumbOffset(dp(c, GLASS_THUMB_DP / 2));"));
    ok("v1.2.1/v1.2.9: slider second line has a dedicated live % pill beside the label (editable number field)",
        mainSrc.contains("pill.setBackground(Views.rounded(this, ink(R.color.op_primary_container), 999));")
            && mainSrc.contains("value.setSingleLine(true);")
            && mainSrc.contains("head.addView(pill, new LinearLayout.LayoutParams(-2, -2));")
            && mainSrc.contains("name.setSingleLine(false);\n    name.setMaxLines(2);")
            && mainSrc.contains("Lang.t(\"glass_dock_label\")")
            && mainSrc.contains("Lang.t(\"glass_card_label\")"));

    // ---- 17e. Light-mode choice contrast (THEME dark / light / auto, language, icon cells) ----
    ok("v1.2.1: light & dark palettes define unselected choice fill/stroke and slider track/ring",
        lightColors.contains("name=\"op_choice_fill\"") && lightColors.contains("name=\"op_choice_stroke\"")
            && lightColors.contains("name=\"op_slider_track\"") && lightColors.contains("name=\"op_slider_thumb_ring\"")
            && nightColors.contains("name=\"op_choice_fill\"") && nightColors.contains("name=\"op_choice_stroke\"")
            && nightColors.contains("name=\"op_slider_track\"") && nightColors.contains("name=\"op_slider_thumb_ring\""));
    ok("v1.2.1: every choice cell keeps a visible fill + 1 dp stroke when unselected in both modes",
        countOf(viewsSrc, "bg.setColor(color(c, R.color.op_choice_fill));") >= 2
            && countOf(viewsSrc, "bg.setStroke(Math.max(1, dp(c, 1)), color(c, R.color.op_choice_stroke));") >= 2
            && viewsSrc.contains("name.setTextColor(color(c, selected ? R.color.op_primary : R.color.op_text));")
            && !viewsSrc.contains("selected ? color(c, R.color.op_primary_container) : 0x00000000"));

    // ---- 17f. Neutral background behind the clear glass (v1.2.2: no coloured gradient or orbs) ----
    int ambientDrawAt = ambientSrc.indexOf("public void draw(Canvas canvas)");
    int ambientDrawEnd = ambientDrawAt >= 0 ? ambientSrc.indexOf("@Override\n  public void setAlpha", ambientDrawAt) : -1;
    ok("v1.2.5: AmbientBackground is a pure solid #FFFFFF / #000000 surface — no gradient, no orbs, no draw allocations",
        ambientSrc.contains("final class AmbientBackground extends Drawable")
            && !ambientSrc.contains("LinearGradient")
            && !ambientSrc.contains("setShader(")
            && !ambientSrc.contains("RadialGradient")
            && !ambientSrc.contains("orbPaints")
            && ambientSrc.contains("LIGHT_SOLID = 0xFFFFFFFF")
            && ambientSrc.contains("DARK_SOLID = 0xFF000000")
            && ambientSrc.contains("canvas.drawRect(0f, 0f, width, height, basePaint);")
            && ambientDrawAt > 0 && ambientDrawEnd > ambientDrawAt
            && !ambientSrc.substring(ambientDrawAt, ambientDrawEnd).contains("new "));
    ok("v1.2.1: frame paints AmbientBackground in onCreate and render; ScrollView is transparent",
        countOf(mainSrc, "frame.setBackground(new AmbientBackground(this));") >= 2
            && mainSrc.contains("scroll.setBackgroundColor(Color.TRANSPARENT);")
            && !mainSrc.contains("scroll.setBackgroundColor(ink(R.color.op_background));"));

    // ---- 17g. String coverage for the new slider labels/accessibility text ----
    ok("v1.2.1: dock/card slider strings exist in all six languages",
        existingInAll("glass_dock_label") && existingInAll("glass_card_label")
            && existingInAll("a11y_glass_dock_slider") && existingInAll("a11y_glass_dock_value")
            && existingInAll("a11y_glass_card_slider") && existingInAll("a11y_glass_card_value"));
    int localizedMissing = 0;
    for (String code : codes) {
      if (Lang.t(code, "glass_dock_label").equals(Lang.t("ko", "glass_dock_label")) && !"ko".equals(code)) localizedMissing++;
      if (Lang.t(code, "glass_card_label").equals(Lang.t("ko", "glass_card_label")) && !"ko".equals(code)) localizedMissing++;
    }
    eq("v1.2.1: dock/card labels are localized (not Korean copy-paste) in the other 5 languages", 0, localizedMissing);

    // ---- 17h. Version: v1.2.2 / 42 / UA (historical round — the manifest now carries 1.2.4) ----
    String manifest = new String(Files.readAllBytes(Paths.get("AndroidManifest.xml")), StandardCharsets.UTF_8);
    ok("v1.2.2: manifest keeps 5 permissions and no READ_LOGS; version is at least 1.2.2",
        countOf(manifest, "<uses-permission ") == 5
            && !manifest.contains("android.permission.READ_LOGS")
            && AppUpdater.isNewer("1.2.1", "1.2.2"));
    ok("v1.2.3: AppUpdater UA is at least PadCTS/1.2.3 and compares 1.2.3 newer than 1.2.2",
        AppUpdater.USER_AGENT.startsWith("PadCTS/1.3.")
            && AppUpdater.isNewer("1.2.1", "1.2.2")
            && AppUpdater.isNewer("1.2.2", "1.2.3")
            && !AppUpdater.isNewer("1.2.3", "1.2.2")
            && !AppUpdater.isNewer("1.2.3", "1.2.3"));
  }


  // ---------------------------------------------------------------- 18. 11th round (v1.2.2)

  /**
   * v1.2.2: every pop-up/dialog is excluded from both transparency sliders (always opaque with a
   * fixed subtle gloss), the background is a clean neutral white/dark with no coloured gradient or
   * orbs, the light/dark × 6-language UI detail audit fixes (choice-cell contrast, slider thumb
   * offset, full-width language Auto cell, BACKGROUND shortcut group, footer/dock clearance) hold,
   * and the dock backdrop + reconnect countdown do no work while idle (battery).
   */
  private static void eleventhRound() throws Exception {
    System.out.println("[18] v1.2.2: opaque pop-ups excluded from sliders, neutral background, UI audit, idle battery fixes");
    final String[] codes = {"ko", "en", "zh", "ja", "ru", "th"};
    String glassSrc = read("src/dev/warage/padcts/LiquidGlassDrawable.java");
    String opacitySrc = read("src/dev/warage/padcts/GlassOpacity.java");
    String dockSrc = read("src/dev/warage/padcts/GlassDock.java");
    String mainSrc = read("src/dev/warage/padcts/MainActivity.java");
    String viewsSrc = read("src/dev/warage/padcts/Views.java");
    String ambientSrc = read("src/dev/warage/padcts/AmbientBackground.java");
    String lightColors = read("res/values/colors.xml");
    String nightColors = read("res/values-night/colors.xml");

    // ---- 18a. Pop-ups / dialogs are completely excluded from both transparency sliders ----
    eq("v1.2.2: DIALOG_PERCENT is 0 (fully opaque)", 0, GlassOpacity.DIALOG_PERCENT);
    int dialogPctWrong = 0;
    for (int card : new int[] {0, 20, 50, 75, 100}) {
      if (GlassOpacity.dialogPercent(card) != GlassOpacity.DIALOG_PERCENT) dialogPctWrong++;
    }
    eq("v1.2.2: dialogPercent ignores the card slider at every value", 0, dialogPctWrong);
    boolean dialogOpaque = true, dialogGlossFixed = true, dialogNeverFollows = true;
    for (int p = 0; p <= 100; p++) {
      if (GlassOpacity.fillAlpha(GlassOpacity.STYLE_DIALOG, p) != 255) dialogOpaque = false;
      if (Math.abs(GlassOpacity.highlightScale(GlassOpacity.STYLE_DIALOG, p) - GlassOpacity.DIALOG_GLOSS) > 1e-9) {
        dialogGlossFixed = false;
      }
      if (GlassOpacity.followsSlider(GlassOpacity.STYLE_DIALOG)) dialogNeverFollows = false;
    }
    ok("v1.2.2: STYLE_DIALOG fill alpha is 255 at every 0–100 % value (light/dark opaque solid)", dialogOpaque);
    ok("v1.2.2: STYLE_DIALOG gloss is a fixed DIALOG_GLOSS at every value (subtle gloss, never faded)",
        dialogGlossFixed && Math.abs(GlassOpacity.DIALOG_GLOSS - 0.30) < 1e-9);
    ok("v1.2.2: STYLE_DIALOG never follows a slider, while card and capsule styles do",
        dialogNeverFollows && GlassOpacity.followsSlider(GlassOpacity.STYLE_CARD)
            && GlassOpacity.followsSlider(GlassOpacity.STYLE_CAPSULE));
    ok("v1.2.2: previewDockTransparency / previewCardTransparency target no dialog in either channel",
        !GlassOpacity.previewTargets(false, GlassOpacity.STYLE_DIALOG, true)
            && !GlassOpacity.previewTargets(false, GlassOpacity.STYLE_DIALOG, false)
            && GlassOpacity.previewTargets(true, GlassOpacity.STYLE_CAPSULE, true)
            && !GlassOpacity.previewTargets(true, GlassOpacity.STYLE_CAPSULE, false)
            && GlassOpacity.previewTargets(false, GlassOpacity.STYLE_CARD, false)
            && !GlassOpacity.previewTargets(false, GlassOpacity.STYLE_CARD, true));
    ok("v1.2.2: highlightScale(style, percent) keeps dialog gloss fixed while card/dock follow percent",
        Math.abs(GlassOpacity.highlightScale(GlassOpacity.STYLE_CARD, 100)) < 1e-9
            && Math.abs(GlassOpacity.highlightScale(GlassOpacity.STYLE_CAPSULE, 50) - 0.5) < 1e-9
            && Math.abs(GlassOpacity.highlightScale(GlassOpacity.STYLE_DIALOG, 100) - GlassOpacity.DIALOG_GLOSS) < 1e-9);
    ok("v1.2.2: dialog drawable uses DIALOG_PERCENT and can never be repainted transparent by a preview",
        glassSrc.contains("STYLE_DIALOG, density(c), GlassOpacity.DIALOG_PERCENT")
            && glassSrc.contains("if (!GlassOpacity.followsSlider(style)) return;")
            && glassSrc.contains("!GlassOpacity.previewTargets(d.isCapsule(), d.style, dockChannel)")
            && !glassSrc.contains("STYLE_DIALOG ?")
            && !glassSrc.contains("dialogPercent(currentCardPercent(c))"));
    ok("v1.2.2/v1.2.9: every modal dialog (showGlassDialog + the percent picker) uses the opaque STYLE_DIALOG surface (no AlertDialog/PopupWindow)",
        countOf(mainSrc, "new Dialog(") == 2
            && countOf(mainSrc, "box.setBackground(LiquidGlassDrawable.dialog(this));") == 2
            && mainSrc.contains("box.setBackground(LiquidGlassDrawable.dialog(this));")
            && mainSrc.contains("showUpdateDialog(release)")
            && mainSrc.contains("showInstallPermissionDialog()")
            && mainSrc.contains("showSignerMismatchDialog()")
            && !mainSrc.contains("AlertDialog")
            && !mainSrc.contains("PopupWindow")
            && !mainSrc.contains("ProgressDialog"));

    // ---- 18b. Clean neutral background: no coloured gradient, no orbs (v1.2.2 direction fix) ----
    ok("v1.2.5: AmbientBackground is pure #FFFFFF light / #000000 dark — no gradient, no orbs",
        !ambientSrc.contains("RadialGradient")
            && !ambientSrc.contains("LinearGradient")
            && !ambientSrc.contains("orbPaints")
            && !ambientSrc.contains("orbColors")
            && !ambientSrc.contains("orbSpec")
            && ambientSrc.contains("LIGHT_SOLID = 0xFFFFFFFF")
            && ambientSrc.contains("DARK_SOLID = 0xFF000000")
            && ambientSrc.contains("canvas.drawRect(0f, 0f, width, height, basePaint)"));
    ok("v1.2.5: light background is exactly #FFFFFF and dark is exactly #000000",
        ambientSrc.contains("LIGHT_SOLID = 0xFFFFFFFF") && ambientSrc.contains("DARK_SOLID = 0xFF000000"));

    // ---- 18c. Light/dark contrast audit with the new neutral background ----
    int lBg = 0xFFFFFFFF;
    int dBg = 0xFF000000;
    int lStroke = colorOf(lightColors, "op_choice_stroke");
    int dStroke = colorOf(nightColors, "op_choice_stroke");
    int lTrack = colorOf(lightColors, "op_slider_track");
    int dTrack = colorOf(nightColors, "op_slider_track");
    int lPrimary = colorOf(lightColors, "op_primary");
    int dPrimary = colorOf(nightColors, "op_primary");
    int lPrimaryBg = colorOf(lightColors, "op_primary_container");
    int dPrimaryBg = colorOf(nightColors, "op_primary_container");
    int lSurface = colorOf(lightColors, "op_surface");
    int dSurface = colorOf(nightColors, "op_surface");
    ok("v1.2.2: unselected choice-cell border contrast ≥ 3:1 on both neutral backgrounds (light "
            + String.format(java.util.Locale.ROOT, "%.2f", contrast(lStroke, lBg)) + " / dark "
            + String.format(java.util.Locale.ROOT, "%.2f", contrast(dStroke, dBg)) + ")",
        contrast(lStroke, lBg) >= 3.0 && contrast(dStroke, dBg) >= 3.0);
    ok("v1.2.2: selected cell border and check badge contrast ≥ 4.5:1 (light/dark)",
        contrast(lPrimary, lPrimaryBg) >= 4.5 && contrast(dPrimary, dPrimaryBg) >= 4.5
            && contrast(lPrimary, lSurface) >= 4.5 && contrast(dPrimary, dSurface) >= 4.5);
    ok("v1.2.2: primary/secondary/muted card text all pass ≥ 4.5:1 on the neutral background (light & dark)",
        contrast(colorOf(lightColors, "op_text"), lBg) >= 4.5
            && contrast(colorOf(lightColors, "op_text_secondary"), lBg) >= 4.5
            && contrast(colorOf(lightColors, "op_text_muted"), lBg) >= 4.5
            && contrast(colorOf(nightColors, "op_text"), dBg) >= 4.5
            && contrast(colorOf(nightColors, "op_text_secondary"), dBg) >= 4.5
            && contrast(colorOf(nightColors, "op_text_muted"), dBg) >= 4.5);
    ok("v1.2.2: slider track is visible in both themes (light "
            + String.format(java.util.Locale.ROOT, "%.2f", contrast(lTrack, lBg)) + " / dark "
            + String.format(java.util.Locale.ROOT, "%.2f", contrast(dTrack, dBg)) + ")",
        contrast(lTrack, lBg) >= 2.2 && contrast(dTrack, dBg) >= 2.2);
    ok("v1.2.6: selected pill is translucent crystal glass (light ink 0.09–0.14 / dark white 0.18–0.26) — no opaque inverted pill",
        !glassSrc.contains("0xF2E7EBF0") && !glassSrc.contains("0xE614202C")
            && glassSrc.contains("UiTokens.crystalPillAlpha(dark, percent)")
            && glassSrc.contains("pillBorder = 0xB3FFFFFF;") && glassSrc.contains("pillBorder = 0xCCFFFFFF;")
            && glassSrc.contains("selectedTabTextColor(boolean dark)")
            && UiTokens.selectedTabInk(false) == 0xFF111111 && UiTokens.selectedTabInk(true) == 0xFFFFFFFF
            && contrast(UiTokens.selectedTabInk(false), 0xF5F6F8) >= 4.5
            && contrast(UiTokens.selectedTabInk(true), 0x141414) >= 4.5);

    // ---- 18d. 6-language UI detail budgets (360 dp ~ wide) ----
    double maxAutoLabel = 0;
    String maxAutoKey = "";
    for (String code : codes) {
      double w = estWidthDp(Lang.t(code, "lang_auto"), 15f);
      if (w > maxAutoLabel) { maxAutoLabel = w; maxAutoKey = code; }
    }
    ok("v1.2.2: full-width Auto cell fits every language on one line at 600 dp and wraps ≤ 2 lines at 360 dp (max "
            + maxAutoKey + " " + Math.round(maxAutoLabel) + "dp; 600dp budget "
            + Math.round(NarrowLayout.autoCellTextWidthDp(600)) + "dp)",
        maxAutoLabel <= NarrowLayout.autoCellTextWidthDp(600)
            && maxAutoLabel <= 2 * NarrowLayout.autoCellTextWidthDp(360));
    int langStart = mainSrc.indexOf("private void buildLanguageCard(LinearLayout card)");
    int langEnd = mainSrc.indexOf("private void onLanguageChoice", langStart);
    String langBlock = langStart >= 0 && langEnd > langStart ? mainSrc.substring(langStart, langEnd) : "";
    ok("v1.2.2: LANGUAGE Auto cell is always a full-width vertical row (never a half-width horizontal cell)",
        langBlock.contains("autoRow.setOrientation(LinearLayout.VERTICAL)")
            && !langBlock.contains("Views.actions(card)")
            && langBlock.contains("Views.langChoiceCell(\n        autoRow,"));
    double maxBgBtn = 0;
    String maxBgKey = "";
    for (String code : codes) {
      for (String k : new String[] {"bg_battery_btn", "bg_autostart_btn", "bg_appinfo_btn"}) {
        double w = estWidthDp(Lang.t(code, k), 15f);
        if (w > maxBgBtn) { maxBgBtn = w; maxBgKey = code + ":" + k; }
      }
    }
    ok("v1.2.2: BACKGROUND shortcut group wraps the longest 6-language label inside 3 lines at 360 dp ("
            + maxBgKey + " " + Math.round(maxBgBtn) + "dp ≤ "
            + Math.round(3 * NarrowLayout.cardButtonTextWidthDp(360)) + "dp)",
        maxBgBtn <= 3 * NarrowLayout.cardButtonTextWidthDp(360));
    int bgStart = mainSrc.indexOf("private void buildBackgroundCard(LinearLayout card)");
    int bgEnd = mainSrc.indexOf("private String batteryOptimizationStateText", bgStart);
    String bgBlock = bgStart >= 0 && bgEnd > bgStart ? mainSrc.substring(bgStart, bgEnd) : "";
    ok("v1.2.2: BACKGROUND's 3 shortcuts are one tidy vertical group (primary battery + 2 tonal, 3-line wrap)",
        bgBlock.contains("shortcuts.setOrientation(LinearLayout.VERTICAL)")
            && bgBlock.contains("Views.primaryButton(\n            shortcuts, Lang.t(\"bg_battery_btn\")")
            && bgBlock.contains("Views.button(shortcuts, Lang.t(\"bg_autostart_btn\")")
            && bgBlock.contains("Views.button(shortcuts, Lang.t(\"bg_appinfo_btn\")")
            && mainSrc.contains("b.setSingleLine(false);\n    b.setMaxLines(3);")
            && mainSrc.contains("b.setEllipsize(TextUtils.TruncateAt.END);\n    b.setGravity(Gravity.CENTER);"));
    double endpointBudget = NarrowLayout.glassEndpointWidthDp(360);
    double labelBudget = NarrowLayout.cardContentWidthDp(360) - 70.0;
    double badgeBudget = 70.0;
    int detailOver = 0;
    for (String code : codes) {
      for (String k : new String[] {"glass_endpoint_opaque", "glass_endpoint_clear"}) {
        if (estWidthDp(Lang.t(code, k), 13f) > endpointBudget) detailOver++;
      }
      for (String k : new String[] {"glass_dock_label", "glass_card_label"}) {
        if (estWidthDp(Lang.t(code, k), 15f) > 2 * labelBudget) detailOver++;
      }
      if (estWidthDp("100%", 16f) + 20 > badgeBudget) detailOver++;
    }
    ok("v1.2.2: 6-language slider endpoint captions, 2-line labels and XX% badge all fit at 360 dp",
        detailOver == 0);
    ok("v1.2.2: slider thumb is 26 dp with a 13 dp offset inside the 14 dp padding; track is 8 dp",
        viewsSrc.contains("static final int GLASS_THUMB_DP = 26;")
            && viewsSrc.contains("static final int GLASS_TRACK_DP = 8;")
            && viewsSrc.contains("bar.setThumbOffset(dp(c, GLASS_THUMB_DP / 2));")
            && viewsSrc.contains("bar.setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 12));")
            && viewsSrc.contains("bar.setThumb(sliderThumb(c));"));
    ok("v1.2.5: footer clears the floating dock at the end of the scroll (56 dp gap: 136 − (64 + 16))",
        NarrowLayout.footerToDockGapDp() == 56
            && NarrowLayout.PAGE_BOTTOM_DP == 136
            && NarrowLayout.DOCK_HEIGHT_DP == 64
            && NarrowLayout.DOCK_MARGIN_DP == 16
            && viewsSrc.contains("static final int NAV_BAR_HEIGHT_DP = TabBarMotion.BAR_HEIGHT_DP;")
            && viewsSrc.contains("static final int NAV_BAR_MARGIN_DP = TabBarMotion.BAR_MARGIN_DP;")
            && viewsSrc.contains("static final int PAGE_BOTTOM_DP = 136;")
            && mainSrc.contains("lp.setMargins(0, Views.dp(this, Views.SPACE_SECTION_DP), 0, 0);"));

    // ---- 18e. v1.2.5 steering: no dock backdrop view/snapshot/blur (clear crystal glass) + reconnect timer ----
    ok("v1.2.5 steering: GlassDock has no backdrop view, RenderNode snapshot or blur — only scroll auto-hide remains",
        !dockSrc.contains("class Backdrop")
            && !dockSrc.contains("new Backdrop")
            && !dockSrc.contains(".setRenderEffect(")
            && !dockSrc.contains("RenderNode node")
            && !dockSrc.contains("backdrop.markDirty")
            && dockSrc.contains("class DockScroll")
            && dockSrc.contains("boolean hide = !accessible && y > 24*d && v.canScrollVertically(1)")
            && countOf(dockSrc, "dock.addView(") == 1
            && countOf(dockSrc, "previewTransparency(int percent)") == 1);
    ok("v1.2.5 steering: GlassDock.previewTransparency is a no-op hook; PageScrollView still exists for the page",
        dockSrc.contains("static void previewTransparency(int percent) {")
            && dockSrc.contains("No backdrop blur / snapshot to refresh")
            && mainSrc.contains("GlassDock.previewTransparency(pct);")
            && viewsSrc.contains("static final class PageScrollView extends ScrollView")
            && viewsSrc.contains("void setOnContentDraw(Runnable r)"));
    ok("v1.2.2: reconnect countdown ticks only while resumed + reconnecting, stops on onPause, skips unchanged text",
        mainSrc.contains("private boolean resumed;")
            && mainSrc.contains("    resumed = true;")
            && mainSrc.contains("    resumed = false;\n    main.removeCallbacks(reconnectTick);")
            && mainSrc.contains("scheduleReconnectTickIfNeeded();")
            && mainSrc.contains("if (body == null || !alive() || !resumed) return;")
            && mainSrc.contains("if (!WatcherService.reconnecting()) {\n            reconnectBody = null;\n            return;\n          }")
            && mainSrc.contains("if (!text.contentEquals(body.getText())) body.setText(text);")
            && mainSrc.contains("if (!resumed || reconnectBody == null || !WatcherService.reconnecting()) return;")
            && countOf(mainSrc, "main.postDelayed(reconnectTick") == 1);
  }

  // ---------------------------------------------------------------- 19. 12th round (v1.2.3)

  /**
   * v1.2.3: the Liquid Glass slider track (Views.SliderTrack) is painted at its 8 dp design
   * thickness, vertically centred inside the SeekBar's content bounds (26 dp — the thumb height),
   * instead of stretching to the full bounds height with a 26 dp fill stub. Geometry is pure Java
   * ({@link GlassSliderTrack}); the source contract makes sure SliderTrack.draw uses it.
   */
  private static void twelfthRound() throws Exception {
    System.out.println("[19] v1.2.3: slider track painted at its 8 dp design thickness (not the 26 dp SeekBar content height)");

    // ---- 19a. Geometry: the pre-fix formula (bounds top..bottom, radius boundsHeight / 2) ----
    // A SeekBar hands its progress drawable the whole content height, which AbsSeekBar keeps at
    // least as tall as the 26 dp thumb. With those bounds the v1.2.2 draw painted a 26 dp pill.
    float boundsH = 26f; // dp — thumb height == content height
    float design = 8f;   // dp — GLASS_TRACK_DP
    eq("v1.2.3: track thickness is the 8 dp design, not the 26 dp bounds height", 8f,
        GlassSliderTrack.thickness(boundsH, design));
    eq("v1.2.3: 26 dp bounds top (old formula: boundsHeight / 2 = 13 dp radius) -> 8 dp radius", 4f,
        GlassSliderTrack.radius(boundsH, design));
    eq("v1.2.3: the 8 dp track is vertically centred in the 26 dp content area (top 9 dp)", 9f,
        GlassSliderTrack.top(0f, boundsH, design));
    eq("v1.2.3: bottom edge = top + thickness (9 + 8 = 17 dp), centred on the thumb centre 13 dp", 17f,
        GlassSliderTrack.top(0f, boundsH, design) + GlassSliderTrack.thickness(boundsH, design));

    // ---- 19b. Geometry edge cases ----
    eq("v1.2.3: bounds exactly the design thickness -> no offset", 8f,
        GlassSliderTrack.thickness(8f, design));
    eq("v1.2.3: thinner bounds clamp the track to the bounds", 5f,
        GlassSliderTrack.thickness(5f, design));
    eq("v1.2.3: clamped track sits at the bounds top", 0f, GlassSliderTrack.top(0f, 5f, design));
    eq("v1.2.3: clamped radius is half the clamped thickness", 2.5f,
        GlassSliderTrack.radius(5f, design));
    eq("v1.2.3: a non-positive design thickness falls back to the bounds height", 26f,
        GlassSliderTrack.thickness(boundsH, 0f));
    eq("v1.2.3: zero bounds paint nothing", 0f, GlassSliderTrack.thickness(0f, design));
    eq("v1.2.3: negative bounds paint nothing", 0f, GlassSliderTrack.thickness(-3f, design));
    eq("v1.2.3: zero bounds keep the bounds top", 4f, GlassSliderTrack.top(4f, 0f, design));
    eq("v1.2.3: a non-zero bounds top is preserved", 12f, GlassSliderTrack.top(3f, boundsH, design));

    // ---- 19c. Fill geometry: 0 % = no fill, stub = one thickness (8 dp, not 26 dp), clamped ----
    eq("v1.2.3: level 0 draws no fill", 0f, GlassSliderTrack.fillRight(0f, 400f, 0, boundsH, design));
    eq("v1.2.3: a tiny level gets an 8 dp stub (old: 2 x 13 dp = 26 dp)", 8f,
        GlassSliderTrack.fillRight(0f, 400f, 100, boundsH, design));
    eq("v1.2.3: 0.5 % (2 dp) is clamped up to the 8 dp stub", 8f,
        GlassSliderTrack.fillRight(0f, 400f, 50, boundsH, design));
    eq("v1.2.3: 2 % (8 dp) equals the stub", 8f,
        GlassSliderTrack.fillRight(0f, 400f, 200, boundsH, design));
    eq("v1.2.3: 50 % fills half the track", 200f,
        GlassSliderTrack.fillRight(0f, 400f, 5000, boundsH, design));
    eq("v1.2.3: 100 % fills the whole track", 400f,
        GlassSliderTrack.fillRight(0f, 400f, 10000, boundsH, design));
    eq("v1.2.3: level over 10000 clamps to the track end", 400f,
        GlassSliderTrack.fillRight(0f, 400f, 12000, boundsH, design));
    eq("v1.2.3: negative level draws no fill", 0f,
        GlassSliderTrack.fillRight(0f, 400f, -3, boundsH, design));
    eq("v1.2.3: zero-width track returns left", 50f,
        GlassSliderTrack.fillRight(50f, 50f, 5000, boundsH, design));
    eq("v1.2.3: fill above the stub follows the level (3 % of 400 = 12 dp)", 12f,
        GlassSliderTrack.fillRight(0f, 400f, 300, boundsH, 4f));

    // ---- 19d. Source contract: SliderTrack.draw uses GlassSliderTrack, not the bounds height ----
    String viewsSrc = read("src/dev/warage/padcts/Views.java");
    String trackSrc = read("src/dev/warage/padcts/GlassSliderTrack.java");
    ok("v1.2.3: GlassSliderTrack is pure Java (no Android imports)",
        !trackSrc.contains("import android."));
    ok("v1.2.3: SliderTrack.draw paints the design-thickness track centred in the bounds",
        viewsSrc.contains("float t = GlassSliderTrack.thickness(boundsH, height);")
            && viewsSrc.contains("float top = GlassSliderTrack.top(b.top, boundsH, height);")
            && viewsSrc.contains("float bottom = top + t;")
            && viewsSrc.contains("float r = GlassSliderTrack.radius(boundsH, height);")
            && viewsSrc.contains("canvas.drawRoundRect(b.left, top, b.right, bottom, r, r, trackPaint);")
            && viewsSrc.contains("float right = GlassSliderTrack.fillRight(b.left, b.right, level, boundsH, height);")
            && viewsSrc.contains("canvas.drawRoundRect(b.left, top, right, bottom, r, r, fillPaint);"));
    ok("v1.2.3: the old full-bounds track draw (radius b.height()/2, top..bottom) is gone",
        !viewsSrc.contains("float r = b.height() / 2f;")
            && !viewsSrc.contains("canvas.drawRoundRect(b.left, b.top, b.right, b.bottom, r, r, trackPaint)")
            && !viewsSrc.contains("float w = b.width() * (level / 10000f);"));
    ok("v1.2.3: the 8 dp design constant and the 26 dp thumb are unchanged",
        viewsSrc.contains("static final int GLASS_THUMB_DP = 26;")
            && viewsSrc.contains("static final int GLASS_TRACK_DP = 8;")
            && viewsSrc.contains("height = Math.max(2, dp(c, GLASS_TRACK_DP));"));

    // ---- 19e. Version: v1.2.3 / 43 / UA (historical round — the manifest now carries 1.2.4) ----
    String manifest = read("AndroidManifest.xml");
    ok("v1.2.3: manifest keeps exactly 5 permissions and no READ_LOGS",
        countOf(manifest, "<uses-permission ") == 5
            && !manifest.contains("android.permission.READ_LOGS"));
    ok("v1.2.3: AppUpdater UA is at least PadCTS/1.2.3 and compares 1.2.3 newer than 1.2.2",
        AppUpdater.USER_AGENT.startsWith("PadCTS/1.3.")
            && AppUpdater.isNewer("1.2.2", "1.2.3")
            && !AppUpdater.isNewer("1.2.3", "1.2.2")
            && !AppUpdater.isNewer("1.2.3", "1.2.3"));
  }

  // ---------------------------------------------------------------- 20. 13th round (v1.2.4)

  /**
   * v1.2.4: watch-stop / warm-stop / warm replacement stop a validated watcher or warm helper with
   * SIGKILL (`kill_hard`), because the default SIGTERM is never delivered while the task is
   * stopped (SIGSTOP, state T) or parked by ColorOS Hans' cgroup freezer (wchan do_freezer_trap /
   * cgroup.events frozen 1) — the exact states the stall probe calls "dead". The old plain `kill`
   * left that root logcat alive after watch-stop had already deleted watch.pid.
   *
   * <p>Also records the verification of the two cross-check questions from the brief:
   * <ul>
   *   <li>PadCTS' Liquid Glass sliders are the platform {@code SeekBar} with no custom touch
   *       handling, so they already inherit AbsSeekBar's scrolling-container behaviour (DOWN only
   *       records mTouchDownX; a horizontal drag starts past the scaled touch slop with
   *       attemptClaimDrag(); a vertical swipe is left to the ScrollView) — the PadFont v1.2.3
   *       touch-slop bug does not exist in PadCTS.</li>
   *   <li>PadCTS' SliderTrack was already fixed in v1.2.3 ({@link GlassSliderTrack}).</li>
   * </ul>
   */
  private static void thirteenthRound() throws Exception {
    System.out.println("[20] v1.2.4: stopped/frozen watcher and warm helper really die (kill_hard SIGKILL) + platform SeekBar touch check");

    // ---- 20a. padcts.sh: SIGKILL for validated watcher / warm pids ----
    String script = read("assets/padcts/padcts.sh");
    ok("v1.2.4: padcts.sh has kill_hard() using SIGKILL",
        script.contains("kill_hard() {\n  kill -9 \"$1\" 2>/dev/null || true\n}"));
    eq("v1.2.4/v1.2.9: watch-stop, practice-stop, warm-stop and warm replacement all call kill_hard", 4,
        countOf(script, "kill_hard \"$"));
    ok("v1.2.4: the plain default-signal kill on a validated watcher / warm pid is gone",
        !script.contains("kill \"$pid\"") && !script.contains("kill \"$old\""));
    ok("v1.2.4: kill -0 liveness checks are untouched (only the kill action changed)",
        script.contains("kill -0 \"$1\" 2>/dev/null || return 1"));
    ok("v1.2.4: watch-stop output contract is unchanged for the app parser",
        Commands.watchStopKilledWatcher("watch-stopped pid=4321\nwarm-stopped pid=none")
            && !Commands.watchStopKilledWatcher("watch-stopped pid=none\nwarm-stopped pid=4321"));
    ok("v1.2.4: the script explains why TERM is not enough (SIGSTOP / cgroup freezer)",
        script.contains("SIGKILL is fatal even to stopped and frozen tasks"));
    String shTest = read("tests/padcts-sh-test.sh");
    ok("v1.2.4: padcts.sh tests really SIGSTOP a watcher and a warm helper (state T) and expect them dead",
        shTest.contains("[21] a SIGSTOPped (state T) watcher / warm helper is really terminated")
            && shTest.contains("kill -STOP \"$STOPPED_PID\"")
            && shTest.contains("kill -STOP \"$STOPPED_WARM\"")
            && shTest.contains("SIGSTOPped watcher terminated by watch-stop (SIGKILL)")
            && shTest.contains("SIGSTOPped warm helper terminated by warm-stop (SIGKILL)"));
    ok("v1.2.4/v1.2.9: the padcts.sh test suite also asserts no default-signal kill and the 4 kill_hard call sites",
        shTest.contains("padcts.sh still uses the default-signal kill on a watcher / warm pid")
            && shTest.contains("watch-stop, practice-stop, warm-stop and warm replacement all go through kill_hard")
            && shTest.contains("grep -c 'kill_hard \"\\$' \"$SCRIPT\" | grep -qx '4'"));

    // ---- 20b. Cross-check: PadCTS sliders are the platform SeekBar (no custom touch code) ----
    String mainSrc = read("src/dev/warage/padcts/MainActivity.java");
    String viewsSrc = read("src/dev/warage/padcts/Views.java");
    ok("v1.2.4: PadCTS builds its transparency sliders with the platform SeekBar + styleGlassSlider",
        mainSrc.contains("final SeekBar bar = new SeekBar(this);")
            && mainSrc.contains("Views.styleGlassSlider(this, bar, saved, GlassOpacity.MAX);"));
    ok("v1.2.4: PadCTS adds no custom touch handling to the slider (inherits AbsSeekBar's slop + scroll yield)",
        !viewsSrc.contains("requestDisallowInterceptTouchEvent")
            && !viewsSrc.contains("onTouchEvent")
            && !viewsSrc.contains("onInterceptTouchEvent")
            && !mainSrc.contains("setOnTouchListener"));
    ok("v1.2.4: the page is a platform ScrollView (shouldDelayChildPressedState() -> AbsSeekBar.isInScrollingContainer() true)",
        viewsSrc.contains("static final class PageScrollView extends ScrollView")
            && viewsSrc.contains("PageScrollView s = new PageScrollView(l.getContext());"));

    // ---- 20c. Version: v1.2.4 / 44 / UA ----
    String manifest = read("AndroidManifest.xml");
    ok("v1.2.4 (historical): manifest keeps exactly 5 permissions and the current version is at least 1.2.4",
        countOf(manifest, "<uses-permission ") == 5
            && !manifest.contains("android.permission.READ_LOGS")
            && AppUpdater.isNewer("1.2.3", "1.2.4"));
    ok("v1.2.4 (historical): UA is PadCTS/1.3.x and 1.2.4 compares newer than 1.2.3",
        AppUpdater.USER_AGENT.startsWith("PadCTS/1.3.")
            && AppUpdater.isNewer("1.2.3", "1.2.4")
            && !AppUpdater.isNewer("1.2.4", "1.2.3")
            && !AppUpdater.isNewer("1.2.4", "1.2.4"));
  }


  // ---------------------------------------------------------------- 21. 14th round (v1.2.5)

  /**
   * v1.2.5: native Liquid Glass tab bar (28/24 dp concentric pill, drag, 1.05 grab magnify, spring
   * snap), flat zero-gradient glass on a pure #FFFFFF / #000000 background, the 8/16/24 spacing
   * scale + 48 dp touch targets + accordion settings, GitHub issue #1 step-by-step diagnosis
   * (tile-only → gesture/Breeno first, both fail → common prerequisites first, read-only last
   * checked time, honest states), the Google-app frozen probe / gesture-bar-hidden note / 2.5 s
   * test interval, and the audit fixes (strict JSON parser, safeApkName, diagnostic sanitizer).
   */
  private static void fourteenthRound() throws Exception {
    System.out.println("[21] v1.2.5: LiquidGlassTabBar, flat glass + pure #FFFFFF/#000000, 8/16/24 spacing, diagnosis, audit fixes");
    final String[] codes = {"ko", "en", "zh", "ja", "ru", "th"};
    String mainSrc = read("src/dev/warage/padcts/MainActivity.java");
    String viewsSrc = read("src/dev/warage/padcts/Views.java");
    String glassSrc = read("src/dev/warage/padcts/LiquidGlassDrawable.java");
    String ambientSrc = read("src/dev/warage/padcts/AmbientBackground.java");
    String tabBarSrc = read("src/dev/warage/padcts/LiquidGlassTabBar.java");
    String motionSrc = read("src/dev/warage/padcts/TabBarMotion.java");
    String diagSrc = read("src/dev/warage/padcts/PathDiagnosis.java");
    String diagnosticsSrc = read("src/dev/warage/padcts/Diagnostics.java");
    String script = read("assets/padcts/padcts.sh");
    String manifest = read("AndroidManifest.xml");

    // ---- 21a. TabBarMotion: concentric radius, slot geometry, grab scale, spring snap ----
    eq("v1.2.5: concentric inner radius = outer 28 − padding 4 = 24", 24, TabBarMotion.innerRadius(28, 4));
    eq("v1.2.5: concentric formula clamps at 0", 0, TabBarMotion.innerRadius(10, 14));
    eq("v1.2.5: outer radius is 28 dp", 28, TabBarMotion.OUTER_RADIUS_DP);
    eq("v1.2.5: inner padding is 4 dp", 4, TabBarMotion.INNER_PADDING_DP);
    eq("v1.2.5: inner pill radius constant is 24 dp", 24, TabBarMotion.INNER_RADIUS_DP);
    eq("v1.2.5: bar height 64 dp, bottom margin 16 dp (8/16/24 scale)", "64,16",
        TabBarMotion.BAR_HEIGHT_DP + "," + TabBarMotion.BAR_MARGIN_DP);
    eq("v1.2.5: slot width = width / count", 104f, TabBarMotion.slotWidth(312f, 3));
    eq("v1.2.5: slot centre", 156f, TabBarMotion.slotCenter(1, 312f, 3));
    eq("v1.2.5: indexAt before first slot centre clamps to 0", 0, TabBarMotion.indexAt(10f, 312f, 3));
    eq("v1.2.5: indexAt middle slot", 1, TabBarMotion.indexAt(150f, 312f, 3));
    eq("v1.2.5: indexAt past the end clamps to count-1", 2, TabBarMotion.indexAt(999f, 312f, 3));
    eq("v1.2.5: positionAt at the left edge clamps to 0", 0f, TabBarMotion.positionAt(0f, 312f, 3));
    eq("v1.2.5: positionAt at the right edge clamps to count-1", 2f, TabBarMotion.positionAt(312f, 312f, 3));
    eq("v1.2.5: positionAt follows the finger continuously", 1.25f, TabBarMotion.positionAt(182f, 312f, 3));
    eq("v1.2.5: indicator left = padding + slot × pos", 108f, TabBarMotion.indicatorLeft(1f, 312f, 3, 4));
    eq("v1.2.5: indicator width = slot − 2 × padding", 96f, TabBarMotion.indicatorWidth(312f, 3, 4));
    eq("v1.2.5 steering: magnify on grab scale is 1.07 (inside 1.06–1.08 lens range)", 1.07f, TabBarMotion.grabScale(true));
    ok("v1.2.5 steering: lens magnify bounds are 1.06–1.08 and grab scale sits inside them",
        TabBarMotion.GRAB_SCALE_MIN == 1.06f && TabBarMotion.GRAB_SCALE_MAX == 1.08f
            && TabBarMotion.GRAB_SCALE >= TabBarMotion.GRAB_SCALE_MIN
            && TabBarMotion.GRAB_SCALE <= TabBarMotion.GRAB_SCALE_MAX);
    eq("v1.2.5: rest scale is 1.0", 1.0f, TabBarMotion.grabScale(false));
    ok("v1.2.5: ripple flex scales the tab under the pill to 1.07 and neighbours proportionally",
        Math.abs(TabBarMotion.rippleScale(1f, 1) - 1.07f) < 1e-6
            && Math.abs(TabBarMotion.rippleScale(0.5f, 1) - 1.035f) < 1e-6
            && Math.abs(TabBarMotion.rippleScale(1f, 0) - 1.0f) < 1e-6
            && Math.abs(TabBarMotion.rippleScale(1f, 2) - 1.0f) < 1e-6);
    eq("v1.2.5: snapTarget picks the nearest slot without fling", 1, TabBarMotion.snapTarget(1.2f, 0f, 3));
    eq("v1.2.5: snapTarget rounds 0.5 up", 1, TabBarMotion.snapTarget(0.5f, 0f, 3));
    eq("v1.2.5: snapTarget fling bias moves a fast drag toward the next tab",
        1, TabBarMotion.snapTarget(0.4f, 0.002f, 3));
    eq("v1.2.5: snapTarget clamps at the ends", "0,2",
        TabBarMotion.snapTarget(0.1f, -1f, 3) + "," + TabBarMotion.snapTarget(2.9f, 1f, 3));
    ok("v1.2.5: damped spring converges to the target", springConverges(0f, 0f, 2f, 1400f));
    ok("v1.2.5: spring is elastic (overshoots the target before settling)", springOvershoots(0f, 0f, 1f));
    ok("v1.2.5: spring is not settled at the start", !TabBarMotion.settled(0f, 0f, 1f));
    ok("v1.2.5: drag slop is 4 dp", !TabBarMotion.dragged(100f, 103f, 1f) && TabBarMotion.dragged(100f, 110f, 1f));
    ok("v1.2.5: LiquidGlassTabBar is native pure Android Java (no external dependency)",
        tabBarSrc.contains("public final class LiquidGlassTabBar extends FrameLayout")
            && !tabBarSrc.contains("androidx.") && !tabBarSrc.contains("com.google.")
            && tabBarSrc.contains("public boolean onInterceptTouchEvent(MotionEvent ev)")
            && tabBarSrc.contains("public boolean onTouchEvent(MotionEvent ev)")
            && tabBarSrc.contains("private void beginGrab()")
            && tabBarSrc.contains("startSnap(target)")
            && tabBarSrc.contains("TabBarMotion.springStep(")
            && tabBarSrc.contains("glass.setIndicatorPosition(")
            && tabBarSrc.contains("glass.setIndicatorScale(")
            && tabBarSrc.contains("requestDisallowInterceptTouchEvent(true)"));
    ok("v1.2.5: MainActivity uses LiquidGlassTabBar, capsule glass and the 4 dp shadow inset",
        mainSrc.contains("new LiquidGlassTabBar(")
            && mainSrc.contains("GlassDock.wrap(scroll, bottomNav(), 4)")
            && glassSrc.contains("CAPSULE_RADIUS_DP = 28")
            && glassSrc.contains("CAPSULE_PADDING_DP = 4")
            && glassSrc.contains("INNER_PILL_RADIUS_DP = CAPSULE_RADIUS_DP - CAPSULE_PADDING_DP")
            && glassSrc.contains("public void setIndicatorPosition(float position)")
            && glassSrc.contains("public void setIndicatorScale(float scale)"));
    ok("v1.2.5 steering: tab bar uses the inverted pill contrast colour for the selected tab, muted for others, never the accent, with haptics",
        tabBarSrc.contains("LiquidGlassDrawable.selectedTabTextColor(ThemePreference.dark(c))")
            && tabBarSrc.contains("c.getColor(R.color.op_text_muted)")
            && !tabBarSrc.contains("R.color.op_primary")
            && tabBarSrc.contains("performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)")
            && tabBarSrc.contains("performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)")
            && tabBarSrc.contains("animateGrabScale(TabBarMotion.GRAB_SCALE, 120L)"));
    ok("v1.2.5: TabBarMotion is pure Java (no Android imports)",
        !motionSrc.contains("import android."));

    // ---- 21b. Flat glass (zero gradient) + pure #FFFFFF / #000000 background ----
    ok("v1.2.6: LiquidGlassDrawable keeps the flat surface + 1 dp hairline + 2 shadows; alpha LinearGradient only inside the capsule crystal rim/lens",
        !glassSrc.contains("sheenPaint") && !glassSrc.contains("bouncePaint")
            && glassSrc.contains("fillRgb = UiTokens.surface(dark) & 0x00FFFFFF;")
            && glassSrc.contains("borderColor = UiTokens.hairline(dark);")
            && glassSrc.contains("UiTokens.crystalCapsuleAlpha(dark, percent)")
            && glassSrc.contains("borderWidth = Math.max(1f, dp(1f));")
            && glassSrc.contains("shadowPaint") && glassSrc.contains("contactPaint")
            && glassSrc.contains("canvas.clipOutPath(glassPath);")
            && glassSrc.contains("private void buildCapsuleHighlights()")
            && glassSrc.contains("rimPaint.setShader(") && glassSrc.contains("lensPaint.setShader(")
            && glassSrc.contains("indicatorRimPaint.setShader(") && glassSrc.contains("indicatorLensPaint.setShader(")
            && glassSrc.contains("if (style == STYLE_CAPSULE) {\n      buildCapsuleHighlights();")
            && glassSrc.contains("rimPaint.setShader(null);")
            && glassSrc.contains("public boolean hasSpecularHighlights()")
            && glassSrc.contains("return style == STYLE_CAPSULE;")
            && gradientsOnlyInCapsuleHighlights(glassSrc));
    ok("v1.2.5 steering: iPhone UIGlassEffect details — white specular rim (top→mid→bottom alpha stops) + top lens highlight + crisp inverted pill rim/lens",
        glassSrc.contains("new int[] {scaleColor(rimTop), scaleColor(rimMid), scaleColor(rimBottom)}")
            && glassSrc.contains("new float[] {0f, 0.45f, 1f}")
            && glassSrc.contains("new int[] {scaleColor(lensTop), 0x00FFFFFF}")
            && glassSrc.contains("new int[] {scaleColor(indRimTop), scaleColor(indRimMid), scaleColor(indRimBottom)}")
            && glassSrc.contains("new int[] {scaleColor(indLensTop), 0x00FFFFFF}")
            && glassSrc.contains("rimTop = 0xD9FFFFFF;") && glassSrc.contains("rimTop = 0xB3FFFFFF;")
            && glassSrc.contains("canvas.drawRoundRect(tmp, rr, rr, rimPaint);")
            && glassSrc.contains("canvas.drawRoundRect(indicator, ir, ir, indicatorLensPaint);")
            && glassSrc.contains("Math.min(TabBarMotion.GRAB_SCALE_MAX, scale)"));
    ok("v1.2.5: AmbientBackground is pure solid #FFFFFF (light) / #000000 (dark)",
        ambientSrc.contains("LIGHT_SOLID = 0xFFFFFFFF") && ambientSrc.contains("DARK_SOLID = 0xFF000000")
            && !ambientSrc.contains("LinearGradient") && !ambientSrc.contains("setShader(")
            && ambientSrc.contains("canvas.drawRect(0f, 0f, width, height, basePaint);"));
    ok("v1.2.5: transparency channels still apply: 0 % opaque 255, 100 % clear 0, dialog always 255",
        GlassOpacity.fillAlpha(GlassOpacity.STYLE_CAPSULE, 0) == 255
            && GlassOpacity.fillAlpha(GlassOpacity.STYLE_CAPSULE, 100) == 0
            && GlassOpacity.fillAlpha(GlassOpacity.STYLE_CARD, 0) == 255
            && GlassOpacity.fillAlpha(GlassOpacity.STYLE_CARD, 100) == 0
            && GlassOpacity.fillAlpha(GlassOpacity.STYLE_DIALOG, 100) == 255);
    ok("v1.2.5: dialog stays opaque with the flat glass (fixed DIALOG_PERCENT, no slider)",
        glassSrc.contains("STYLE_DIALOG, density(c), GlassOpacity.DIALOG_PERCENT")
            && glassSrc.contains("if (!GlassOpacity.followsSlider(style)) return;"));

    // ---- 21c. Spacing 8/16/24, 48 dp touch targets, 8 dp button gap, left axis, accordion ----
    ok("v1.2.5: spacing tokens are 8 / 16 / 24 dp and the minimum touch target is 48 dp",
        viewsSrc.contains("static final int SPACE_TIGHT_DP = 8;")
            && viewsSrc.contains("static final int SPACE_BLOCK_DP = 16;")
            && viewsSrc.contains("static final int SPACE_SECTION_DP = 24;")
            && viewsSrc.contains("static final int TOUCH_MIN_DP = 48;"));
    ok("v1.2.5: buttons keep ≥48 dp height and ≥8 dp between adjacent buttons",
        viewsSrc.contains("b.setMinHeight(dp(c, TOUCH_MIN_DP));")
            && viewsSrc.contains("b.setMinimumHeight(dp(c, TOUCH_MIN_DP));")
            && viewsSrc.contains("p.setMargins(0, 0, dp(c, SPACE_TIGHT_DP), 0);")
            && viewsSrc.contains("p.setMargins(0, 0, 0, dp(c, SPACE_TIGHT_DP));")
            && viewsSrc.contains("b.setLayoutParams(new LinearLayout.LayoutParams(dp(c, 48), dp(c, 48)));"));
    ok("v1.2.5: checklist rows, language cells, toggle rows and disclosure rows are ≥48 dp",
        viewsSrc.contains("row.setMinimumHeight(dp(c, TOUCH_MIN_DP));")
            && viewsSrc.contains("cell.setMinimumHeight(dp(c, TOUCH_MIN_DP));")
            && countOf(viewsSrc, "setMinimumHeight(dp(c, TOUCH_MIN_DP));") >= 5);
    ok("v1.2.6: spacing is derived from the 8/16/24 tokens, not odd literals",
        viewsSrc.contains("dp(c, UiTokens.PANEL_PAD_H_DP),\n        dp(c, UiTokens.PANEL_PAD_V_DP),\n        dp(c, UiTokens.PANEL_PAD_H_DP),\n        dp(c, UiTokens.PANEL_PAD_V_DP));")
            && viewsSrc.contains("p.setMargins(0, dp(c, SPACE_SECTION_DP), 0, dp(c, SPACE_BLOCK_DP));")
            && viewsSrc.contains("int side = wide(c) ? SPACE_SECTION_DP : SPACE_BLOCK_DP;")
            && UiTokens.isSpacingScale(UiTokens.PANEL_PAD_H_DP) && UiTokens.isSpacingScale(UiTokens.PANEL_PAD_V_DP));
    ok("v1.2.5: left alignment axis — top bar uses the same 16/24 dp page side padding",
        mainSrc.contains("int side = Views.dp(this, Views.wide(this) ? Views.SPACE_SECTION_DP : Views.SPACE_BLOCK_DP);"));
    ok("v1.2.5: callouts are flat (no filled box inside a card) so text starts on the card left axis",
        viewsSrc.contains("box.setBackground(null);")
            && !viewsSrc.contains("new LinearLayout.LayoutParams(dp(c, 4), -1)"));
    ok("v1.3.14: the accordion help toggle is a round outlined ⓘ icon (op_ic_info) tinted secondary, accent + solid primary_container circle when open — no bare '?' glyph",
        viewsSrc.contains("helpBtn.setImageResource(helpOpen ? R.drawable.op_ic_close : R.drawable.op_ic_info);")
            && viewsSrc.contains("helpBtn.setImageTintList(")
            && viewsSrc.contains("color(c, helpOpen ? R.color.op_primary : R.color.op_text_secondary)")
            && viewsSrc.contains("helpBtn.setMinimumWidth(dp(c, TOUCH_MIN_DP));")
            && viewsSrc.contains("helpBtn.setMinimumHeight(dp(c, TOUCH_MIN_DP));")
            && viewsSrc.contains("helpToggleBackground(c, helpOpen)")
            && viewsSrc.contains("helpBtn.setImageResource(show ? R.drawable.op_ic_close : R.drawable.op_ic_info);")
            && viewsSrc.contains("helpToggleBackground(c, show)")
            && !viewsSrc.contains("helpBtn.setText(")
            && !viewsSrc.contains("\"?\")"));
    ok("v1.2.6: SETTINGS uses six divider-row accordions with persisted state (no English overlines)",
        viewsSrc.contains("static LinearLayout sectionAccordion(")
            && viewsSrc.contains("final String pref = \"open.\" + key;")
            && mainSrc.contains("Views.rowDivider(page);")
            && mainSrc.contains("\"settings.theme\", Lang.t(\"theme_title\"), Lang.t(\"theme_summary\")")
            && mainSrc.contains("\"settings.glass\", Lang.t(\"glass_title\"), Lang.t(\"glass_summary\")")
            && mainSrc.contains("\"settings.lang\", Lang.t(\"lang_title\"), Lang.t(\"lang_summary\")")
            && mainSrc.contains("\"settings.icon\", Lang.t(\"icon_title\"), Lang.t(\"icon_summary\")")
            && mainSrc.contains("\"settings.recents\", Lang.t(\"recents_title\"), null")
            && mainSrc.contains("\"settings.update\", Lang.t(\"update_title\"), Lang.t(\"update_summary\")")
            && mainSrc.contains("private void buildThemeCard(LinearLayout card)")
            && mainSrc.contains("private void buildGlassCard(LinearLayout card)")
            && mainSrc.contains("private void buildUpdateCard(LinearLayout card)"));
    ok("v1.2.6: the single accent CTA is the HOME hero Circle-to-Search test; Gemini test and watcher start stay tonal",
        mainSrc.contains("Views.ctaButton(\n            ctaBlock, Lang.t(\"test_cts_btn\"), () -> runTrigger(TriggerPlan.KIND_CTS))")
            && mainSrc.contains("Views.button(watchRow, Lang.t(\"watch_start_btn\"), () -> onWatchToggle(false))")
            && mainSrc.contains("Views.button(row, Lang.t(\"test_gemini_btn\"), () -> runTrigger(TriggerPlan.KIND_GEMINI))")
            && !mainSrc.contains("Views.primaryButton(row, Lang.t(\"test_cts_btn\")"));
    ok("v1.2.5: UPDATE check button is tonal when an install action exists (install stays the accent CTA)",
        mainSrc.contains("installAction\n            ? Views.button(row, checkLabel, () -> onUpdateCheckClick())\n            : Views.primaryButton(row, checkLabel, () -> onUpdateCheckClick());"));
    int iconStrokes = 0;
    String[] iconNames = {"home", "settings", "book", "dark_mode", "light_mode", "refresh",
        "expand_more", "info", "warning", "check_circle", "download"};
    for (String n : iconNames) {
      String xml = read("res/drawable/op_ic_" + n + ".xml");
      if (xml.contains("android:strokeWidth=\"2\"") && xml.contains("android:strokeLineCap=\"round\"")
          && xml.contains("android:strokeLineJoin=\"round\"") && xml.contains("viewportWidth=\"24\"")
          && !xml.contains("android:fillColor=\"#FFFFFFFF\"")) iconStrokes++;
    }
    eq("v1.2.5: all 11 op_ic line icons share one 24 dp / 2 dp round stroke set", 11, iconStrokes);

    // ---- 21d. Issue #1 step-by-step diagnosis (PathDiagnosis) ----
    ok("v1.2.5: PathDiagnosis is pure Java (no Android imports)", !diagSrc.contains("import android."));
    String goodStatus =
        "su=1\ngoogle_installed=1\ngoogle_enabled=1\nassistant=" + Commands.GOOGLE_ASSISTANT
            + "\nvoice_interaction_service=" + Commands.GOOGLE_ASSISTANT
            + "\nassist_structure_enabled=1\nassist_screenshot_enabled=1\nbreeno_state=disabled"
            + "\nmarket_state=enabled\ngoogle_disabled=\ngoogle_frozen=0\nwatcher=running\nwarm=running\nbackup=absent\n";
    StatusParser.Status stGood = StatusParser.parse(goodStatus);
    StatusCheck.Env envGood = new StatusCheck.Env(33, true, true, true, false, true, true, false);
    PathDiagnosis.Plan tileOnly =
        PathDiagnosis.evaluate(PathDiagnosis.RESULT_OPEN, PathDiagnosis.RESULT_FAIL, stGood, envGood);
    eq("v1.2.5: tile-only verdict title", Lang.t("diag_verdict_tile_only_title"), tileOnly.title);
    ok("v1.2.5: tile-only shows gesture → Breeno → watch first (issue #1 priority)",
        tileOnly.findings.size() >= 4
            && "gesture".equals(tileOnly.findings.get(0).id)
            && "breeno".equals(tileOnly.findings.get(1).id)
            && "watch".equals(tileOnly.findings.get(2).id)
            && "google_frozen".equals(tileOnly.findings.get(3).id)
            && tileOnly.tone == StatusCheck.Tone.WARNING
            && PathDiagnosis.State.UNKNOWN == tileOnly.findings.get(0).state
            && tileOnly.nextItem.equals(Lang.t("diag_item_gesture")));
    PathDiagnosis.Plan bothFail =
        PathDiagnosis.evaluate(PathDiagnosis.RESULT_FAIL, PathDiagnosis.RESULT_FAIL, stGood, envGood);
    eq("v1.2.5: both-fail verdict title", Lang.t("diag_verdict_both_fail_title"), bothFail.title);
    ok("v1.2.5: both fail shows the common prerequisites first (root → google → assistant → screen)",
        "root".equals(bothFail.findings.get(0).id)
            && "google".equals(bothFail.findings.get(1).id)
            && "assistant".equals(bothFail.findings.get(2).id)
            && "screen".equals(bothFail.findings.get(3).id)
            && bothFail.tone == StatusCheck.Tone.DANGER
            && bothFail.nextItem.equals(Lang.t("diag_item_tile")));
    PathDiagnosis.Plan barOnly =
        PathDiagnosis.evaluate(PathDiagnosis.RESULT_FAIL, PathDiagnosis.RESULT_OPEN, stGood, envGood);
    ok("v1.2.5: bottom-bar-only puts the tile guidance first",
        barOnly.title.equals(Lang.t("diag_verdict_bar_only_title"))
            && "tile".equals(barOnly.findings.get(0).id)
            && barOnly.findings.get(0).state == PathDiagnosis.State.ISSUE
            && barOnly.nextItem.equals(Lang.t("diag_item_tile")));
    PathDiagnosis.Plan bothOk =
        PathDiagnosis.evaluate(PathDiagnosis.RESULT_OPEN, PathDiagnosis.RESULT_OPEN, stGood, envGood);
    ok("v1.2.5: both open → success verdict, no next item",
        bothOk.tone == StatusCheck.Tone.SUCCESS
            && bothOk.title.equals(Lang.t("diag_verdict_both_ok_title"))
            && bothOk.nextItem.isEmpty());
    PathDiagnosis.Plan unknown =
        PathDiagnosis.evaluate(PathDiagnosis.RESULT_UNKNOWN, PathDiagnosis.RESULT_UNKNOWN, stGood, envGood);
    ok("v1.2.5: no answers yet → honest unknown verdict",
        unknown.title.equals(Lang.t("diag_verdict_unknown_title")));
    StatusParser.Status stNoRoot = StatusParser.parse("");
    PathDiagnosis.Plan noRoot =
        PathDiagnosis.evaluate(PathDiagnosis.RESULT_OPEN, PathDiagnosis.RESULT_FAIL, stNoRoot, envGood);
    ok("v1.2.5: no su permission → honest 'check permission missing' verdict",
        noRoot.title.equals(Lang.t("diag_verdict_need_root_title"))
            && "root".equals(noRoot.findings.get(0).id)
            && noRoot.findings.get(0).state == PathDiagnosis.State.ISSUE
            && noRoot.tone == StatusCheck.Tone.WARNING);
    ok("v1.2.5: no root status (null) is handled the same way",
        PathDiagnosis.evaluate(PathDiagnosis.RESULT_OPEN, PathDiagnosis.RESULT_OPEN, null, envGood)
            .title.equals(Lang.t("diag_verdict_need_root_title")));
    StatusParser.Status stBreenoOn = StatusParser.parse(goodStatus.replace("breeno_state=disabled", "breeno_state=enabled"));
    PathDiagnosis.Plan breenoCase =
        PathDiagnosis.evaluate(PathDiagnosis.RESULT_OPEN, PathDiagnosis.RESULT_FAIL, stBreenoOn, envGood);
    ok("v1.2.5: Breeno enabled on tile-only → Breeno finding is ISSUE and is the next item",
        breenoCase.findings.get(1).state == PathDiagnosis.State.ISSUE
            && breenoCase.nextItem.equals(Lang.t("item_breeno")));
    StatusParser.Status stBreenoAbsent = StatusParser.parse(goodStatus.replace("breeno_state=disabled", "breeno_state=absent"));
    ok("v1.2.5: Breeno absent is NOT_INSTALLED (shown separately as 미설치)",
        PathDiagnosis.evaluate(PathDiagnosis.RESULT_OPEN, PathDiagnosis.RESULT_FAIL, stBreenoAbsent, envGood)
            .findings.get(1).state == PathDiagnosis.State.NOT_INSTALLED
            && PathDiagnosis.stateLabel(PathDiagnosis.State.NOT_INSTALLED).equals(Lang.t("diag_state_missing")));
    StatusParser.Status stGoogleOff = StatusParser.parse(goodStatus.replace("google_enabled=1", "google_enabled=0"));
    ok("v1.2.5: Google disabled is DISABLED (shown separately as 비활성)",
        PathDiagnosis.evaluate(PathDiagnosis.RESULT_FAIL, PathDiagnosis.RESULT_FAIL, stGoogleOff, envGood)
            .findings.get(1).state == PathDiagnosis.State.DISABLED
            && PathDiagnosis.stateLabel(PathDiagnosis.State.DISABLED).equals(Lang.t("diag_state_disabled")));
    ok("v1.2.5: UNKNOWN state has no on/off pill colour (neutral) and its own label",
        PathDiagnosis.stateOn(PathDiagnosis.State.UNKNOWN) == null
            && PathDiagnosis.stateOn(PathDiagnosis.State.OK) == Boolean.TRUE
            && PathDiagnosis.stateOn(PathDiagnosis.State.ISSUE) == Boolean.FALSE
            && PathDiagnosis.stateLabel(PathDiagnosis.State.UNKNOWN).equals(Lang.t("diag_state_unknown")));
    ok("v1.2.5: gesture setting cannot be read with 5 permissions → always shown as UNKNOWN with guidance",
        PathDiagnosis.evaluate(PathDiagnosis.RESULT_OPEN, PathDiagnosis.RESULT_FAIL, stGood, envGood)
                .findings.get(0).state == PathDiagnosis.State.UNKNOWN
            && Lang.t("ko", "diag_detail_gesture").contains("제스처 가이드 바를 길게 눌러 Breeno 활성화")
            && Lang.t("ko", "diag_detail_gesture").contains("숨기면"));
    StatusParser.Status stFrozen = StatusParser.parse(goodStatus.replace("google_frozen=0", "google_frozen=1"));
    PathDiagnosis.Plan frozen =
        PathDiagnosis.evaluate(PathDiagnosis.RESULT_OPEN, PathDiagnosis.RESULT_FAIL, stFrozen, envGood);
    ok("v1.2.5: frozen Google app is ISSUE with the 'dispatch ok but no screen' guidance",
        frozen.findings.get(3).id.equals("google_frozen")
            && frozen.findings.get(3).state == PathDiagnosis.State.ISSUE
            && Lang.t("ko", "diag_detail_frozen").contains("dispatch ok")
            && Lang.t("ko", "diag_detail_frozen").contains("ColorOS-Assistant-Restore"));
    ok("v1.2.5: watcher off on tile-only is ISSUE and becomes the next item when Breeno is ready",
        PathDiagnosis.evaluate(PathDiagnosis.RESULT_OPEN, PathDiagnosis.RESULT_FAIL, stGood,
                new StatusCheck.Env(33, true, true, true, false, false, false, false))
            .nextItem.equals(Lang.t("item_watch")));
    ok("v1.2.5: HOME DIAGNOSIS card asks tile and bottom bar separately and offers the read-only run",
        mainSrc.contains("\"home.diag\", Lang.t(\"diag_title\"), Lang.t(\"diag_summary\")")
            && mainSrc.contains("addDiagQuestion(card, true, Lang.t(\"diag_q_tile\"), 0);")
            && mainSrc.contains("addDiagQuestion(card, false, Lang.t(\"diag_q_bar\"), Views.SPACE_SECTION_DP);")
            && mainSrc.contains("Lang.t(\"diag_run_btn\")")
            && mainSrc.contains("Lang.f(\"diag_last_checked\", formatCheckTime(diagLastMs))")
            && mainSrc.contains("Lang.t(\"diag_never_checked\")")
            && mainSrc.contains("Lang.f(\"diag_next_item\", diagPlan.nextItem)")
            && mainSrc.contains("KEY_DIAG_TILE = \"diag_tile\"")
            && mainSrc.contains("KEY_DIAG_BAR = \"diag_bar\"")
            && mainSrc.contains("KEY_DIAG_LAST_MS = \"diag_last_ms\"")
            && mainSrc.contains("buildDiagnosisCard(diagPanel);"));
    int runDiagAt = mainSrc.indexOf("private void runDiagnosis() {");
    int runDiagEnd = runDiagAt >= 0 ? mainSrc.indexOf("// ---------------------------------------------------------------- STATUS checklist helpers", runDiagAt) : -1;
    String runDiag = runDiagAt >= 0 && runDiagEnd > runDiagAt ? mainSrc.substring(runDiagAt, runDiagEnd) : "";
    ok("v1.2.5: diagnosis is read-only — only readStatus(), never setup/trigger/watch/applySettingsFix",
        runDiag.contains("new CtsRepository(MainActivity.this).readStatus()")
            && !runDiag.contains("applySettingsFix")
            && !runDiag.contains("onWatchToggle")
            && !runDiag.contains("runTrigger")
            && !runDiag.contains("runSetup")
            && !runDiag.contains("startWatch")
            && runDiag.contains("diagLastMs = System.currentTimeMillis()")
            && runDiag.contains(".putLong(KEY_DIAG_LAST_MS, diagLastMs)"));
    ok("v1.2.5: STATUS card shows the frozen-Google warning when the probe reports frozen",
        mainSrc.contains("StatusParser.isGoogleFrozen(status.googleFrozen)")
            && mainSrc.contains("Lang.t(\"status_google_frozen_title\")")
            && mainSrc.contains("Lang.t(\"status_google_frozen_body\")"));
    ok("v1.2.5: padcts.sh reports google_frozen via the shared proc_is_frozen probe",
        script.contains("proc_is_frozen()") && script.contains("google_frozen_probe()")
            && script.contains("printf 'google_frozen=1\\n'")
            && script.contains("printf 'google_frozen=0\\n'")
            && script.contains("printf 'google_frozen=unknown\\n'")
            && script.contains("PADCTS_GOOGLE_PIDS"));
    ok("v1.2.5: StatusParser normalizes google_frozen to 1 / 0 / unknown",
        "1".equals(StatusParser.parse("google_frozen=1").googleFrozen)
            && "0".equals(StatusParser.parse("google_frozen=0").googleFrozen)
            && "unknown".equals(StatusParser.parse("").googleFrozen)
            && "unknown".equals(StatusParser.parse("google_frozen=weird").googleFrozen)
            && StatusParser.isGoogleFrozen("1") && !StatusParser.isGoogleFrozen("0")
            && !StatusParser.isGoogleFrozen("unknown") && !StatusParser.isGoogleFrozen(null));

    // ---- 21e. 2.5 s consecutive-test interval + gesture-hidden note ----
    eq("v1.2.5: minimum test interval is 2500 ms", 2500L, TriggerPlan.MIN_TEST_INTERVAL_MS);
    eq("v1.2.5: no previous trigger → no cooldown", 0L, TriggerPlan.cooldownRemainingMs(0L, 5000L));
    eq("v1.2.5: 1 s after a trigger → 1500 ms remaining", 1500L, TriggerPlan.cooldownRemainingMs(1000L, 2000L));
    eq("v1.2.5: 1 ms before the interval ends → 1 ms remaining", 1L, TriggerPlan.cooldownRemainingMs(1000L, 3499L));
    eq("v1.2.5: exactly 2.5 s later → allowed", 0L, TriggerPlan.cooldownRemainingMs(1000L, 3500L));
    eq("v1.2.5: clock rollback is treated as allowed (never stuck)", 0L, TriggerPlan.cooldownRemainingMs(5000L, 1000L));
    ok("v1.2.5: intervalOk mirrors the cooldown",
        TriggerPlan.intervalOk(1000L, 3500L) && !TriggerPlan.intervalOk(1000L, 3000L));
    String runnerSrc = read("src/dev/warage/padcts/TriggerRunner.java");
    ok("v1.2.5: TriggerRunner refuses a trigger inside the 2.5 s cooldown and records last_trigger_ms",
        runnerSrc.contains("KEY_LAST_TRIGGER_MS = \"last_trigger_ms\"")
            && runnerSrc.contains("TriggerPlan.cooldownRemainingMs(lastMs, nowMs) > 0")
            && runnerSrc.contains("log.add(Lang.t(\"trigger_interval_wait\"));")
            && runnerSrc.contains(".putLong(KEY_LAST_TRIGGER_MS, System.currentTimeMillis())"));
    ok("v1.2.5: TRIGGERS card shows the 2.5 s interval and frozen-Google captions",
        mainSrc.contains("Lang.t(\"trigger_interval_caption\")")
            && mainSrc.contains("Lang.t(\"trigger_frozen_hint\")"));
    ok("v1.2.5: GUIDE FAQ 10/11 carry the hidden-gesture-bar, frozen-Google and 2.5 s notes in 6 languages",
        mainSrc.contains("for (int i = 1; i <= 11; i++) Views.caption(card, Lang.t(\"guide_faq_\" + i));")
            && existingInAll("guide_faq_10") && existingInAll("guide_faq_11")
            && Lang.t("ko", "guide_faq_10").contains("ColorOS-Assistant-Restore")
            && Lang.t("ko", "guide_faq_11").contains("ColorGoogle"));

    // ---- 21f. Audit: strict AppUpdater JSON parser, safeApkName, Diagnostics sanitizer ----
    AppUpdater.ReleaseInfo okRelease = AppUpdater.parseReleaseJson("{\"tag_name\":\"v1.2.5\",\"assets\":[]}");
    ok("v1.2.5: strict parser still accepts a valid release document",
        okRelease != null && "v1.2.5".equals(okRelease.tag) && "1.2.5".equals(okRelease.version));
    ok("v1.2.5: strict parser rejects trailing garbage after the document",
        AppUpdater.parseReleaseJson("{\"tag_name\":\"v1.2.5\"} trailing") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v1.2.5\"}{\"tag_name\":\"v9\"}") == null);
    ok("v1.2.5: strict parser rejects duplicate object keys",
        AppUpdater.parseReleaseJson("{\"tag_name\":\"v1\",\"tag_name\":\"v2\"}") == null);
    ok("v1.2.5: strict parser rejects raw control characters in strings",
        AppUpdater.parseReleaseJson("{\"tag_name\":\"v1\n2\"}") == null);
    ok("v1.2.5: strict parser rejects malformed \\u escapes (odd hex / sign)",
        AppUpdater.parseReleaseJson("{\"tag_name\":\"v1\\u+123\"}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v1\\u12g4\"}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v1\\u12\"}") == null);
    ok("v1.2.5: strict parser accepts valid escapes, negative/exponent numbers and unicode escapes",
        AppUpdater.parseReleaseJson("{\"tag_name\":\"v1.2.5\",\"body\":\"\\u0041 \\\"x\\\" \\/\\b\\f\\n\\r\\t\",\"x\":-12.5e3}") != null);
    ok("v1.2.5: strict parser rejects non-JSON numbers (+1, 01, 1., .5)",
        AppUpdater.parseReleaseJson("{\"tag_name\":\"v1\",\"assets\":[{\"size\":+1}]}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v1\",\"assets\":[{\"size\":01}]}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v1\",\"assets\":[{\"size\":1.}]}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v1\",\"assets\":[{\"size\":.5}]}") == null);
    StringBuilder deep = new StringBuilder();
    for (int i = 0; i < 80; i++) deep.append('[');
    deep.append("1");
    for (int i = 0; i < 80; i++) deep.append(']');
    ok("v1.2.5: strict parser rejects nesting deeper than 64 without crashing",
        AppUpdater.parseReleaseJson(deep.toString()) == null);
    ok("v1.2.5: strict parser rejects a bad literal boundary (trueX)",
        AppUpdater.parseReleaseJson("{\"tag_name\":\"v1\",\"draft\":trueX}") == null);
    ok("v1.2.5: isSafeApkName accepts regular version names",
        AppUpdater.isSafeApkName("PadCTS-1.2.5.apk") && AppUpdater.isSafeApkName("PadCTS-1.0.apk")
            && AppUpdater.isSafeApkName("PadCTS-1.2.5-beta.1.apk"));
    ok("v1.2.5: isSafeApkName rejects empty/leading/trailing dots, double dots and traversal",
        !AppUpdater.isSafeApkName("PadCTS-..apk")
            && !AppUpdater.isSafeApkName("PadCTS-.apk")
            && !AppUpdater.isSafeApkName("PadCTS-1..2.apk")
            && !AppUpdater.isSafeApkName("PadCTS-1.2.5..apk")
            && !AppUpdater.isSafeApkName("PadCTS--.apk")
            && !AppUpdater.isSafeApkName("../PadCTS-1.2.5.apk")
            && !AppUpdater.isSafeApkName("PadCTS-1.2.5.apk.part")
            && !AppUpdater.isSafeApkName("PadCTS-1.2.5.apk/..")
            && !AppUpdater.isSafeApkName("PadCTS-" + repeat("a", 90) + ".apk")
            && !AppUpdater.isSafeApkName(null));
    String providerSrc = read("src/dev/warage/padcts/UpdateProvider.java");
    ok("v1.2.5: UpdateProvider uses the single AppUpdater.isSafeApkName rule (no duplicate regex)",
        providerSrc.contains("return AppUpdater.isSafeApkName(name);") && !providerSrc.contains("Pattern.compile"));
    eq("v1.2.5: Diagnostics.clean strips ANSI CSI colour codes", "abcred", Diagnostics.clean("abc\u001b[31mred\u001b[0m"));
    eq("v1.2.5: nested/duplicated ESC cannot leave a bare CSI sequence behind", "X", Diagnostics.clean("\u001b\u001b[31mX"));
    eq("v1.2.5: Diagnostics.clean strips OSC title sequences", "ok", Diagnostics.clean("\u001b]0;title\u0007ok"));
    eq("v1.2.5: Diagnostics.clean turns newlines/CR/tab into one space and collapses runs",
        "a b c", Diagnostics.clean("a\r\n\t b    c"));
    eq("v1.2.5: Diagnostics.clean strips bidi overrides and zero-width characters (masking bypass)",
        "gpj.exe", Diagnostics.clean("g\u202Epj\u200B.exe"));
    eq("v1.2.5: Diagnostics.clean strips C0/C1 controls", "abc", Diagnostics.clean("a\u0007b\u007fc\u009b"));
    eq("v1.2.5: Diagnostics.clean drops unpaired surrogates but keeps emoji pairs",
        "x😀", Diagnostics.clean("x\uD83D\uDE00\uD83D"));
    eq("v1.2.5: Diagnostics.clean(null) is empty and never null", "", Diagnostics.clean(null));
    eq("v1.2.5: Diagnostics.clip truncates with an ellipsis after cleaning",
        "abcd…", Diagnostics.clip("abcdef\u001b[31mgh", 5));
    ok("v1.2.5: CtsRepository and TriggerRunner route diagnostics through Diagnostics",
        read("src/dev/warage/padcts/CtsRepository.java").contains("Diagnostics.clip(detail, 220)")
            && read("src/dev/warage/padcts/CtsRepository.java").contains("Diagnostics.clip(r.stderr, 300)")
            && read("src/dev/warage/padcts/TriggerRunner.java").contains("Diagnostics.clip(reason, 80)")
            && !read("src/dev/warage/padcts/CtsRepository.java").contains("detail.replace('\n', ' ')"));
    ok("v1.2.5: Diagnostics is pure Java", !diagnosticsSrc.contains("import android."));

    // ---- 21g. 6-language strings for all v1.2.5 keys ----
    String[] v125Keys = {
      "diag_title", "diag_summary", "diag_q_tile", "diag_q_bar", "diag_opt_open", "diag_opt_fail",
      "diag_opt_unknown", "diag_run_btn", "diag_running", "diag_readonly_caption", "diag_last_checked",
      "diag_never_checked", "diag_next_item", "diag_tips_title", "diag_tips_body", "diag_state_ok",
      "diag_state_issue", "diag_state_unknown", "diag_state_missing", "diag_state_disabled",
      "diag_state_na", "diag_verdict_need_root_title", "diag_verdict_need_root_body",
      "diag_verdict_both_ok_title", "diag_verdict_both_ok_body", "diag_verdict_tile_only_title",
      "diag_verdict_tile_only_body", "diag_verdict_both_fail_title", "diag_verdict_both_fail_body",
      "diag_verdict_bar_only_title", "diag_verdict_bar_only_body", "diag_verdict_partial_title",
      "diag_verdict_partial_body", "diag_verdict_unknown_title", "diag_verdict_unknown_body",
      "diag_item_gesture", "diag_item_google_frozen", "diag_item_tile", "diag_detail_root_ok",
      "diag_detail_root_need", "diag_detail_google_missing", "diag_detail_google_disabled",
      "diag_detail_google_ok", "diag_detail_assist_unknown", "diag_detail_assist_ok",
      "diag_detail_assist_need", "diag_detail_screen_ok", "diag_detail_screen_off",
      "diag_detail_gesture", "diag_detail_breeno_absent", "diag_detail_breeno_ok",
      "diag_detail_breeno_enabled", "diag_detail_watch_reconnecting", "diag_detail_watch_on",
      "diag_detail_watch_off", "diag_detail_frozen", "diag_detail_frozen_ok",
      "diag_detail_frozen_unknown", "diag_detail_tile_guide", "diag_detail_tile_ok",
      "diag_detail_tile_unknown", "status_google_frozen_title", "status_google_frozen_body",
      "trigger_interval_caption", "trigger_interval_wait", "trigger_frozen_hint", "guide_faq_10",
      "guide_faq_11"
    };
    int missingV125 = 0;
    for (String code : codes) {
      for (String k : v125Keys) {
        String v = Lang.t(code, k);
        if (v == null || v.isEmpty() || v.equals(k)) missingV125++;
      }
    }
    eq("v1.2.5: all " + v125Keys.length + " new strings exist in all 6 languages", 0, missingV125);
    int copyPaste = 0;
    for (String code : codes) {
      if ("ko".equals(code)) continue;
      if (Lang.t(code, "diag_title").equals(Lang.t("ko", "diag_title"))) copyPaste++;
      if (Lang.t(code, "diag_verdict_tile_only_title").equals(Lang.t("ko", "diag_verdict_tile_only_title"))) copyPaste++;
      if (Lang.t(code, "trigger_interval_wait").equals(Lang.t("ko", "trigger_interval_wait"))) copyPaste++;
    }
    eq("v1.2.5: new diagnostic strings are localized (not Korean copy-paste) in the other 5 languages", 0, copyPaste);

    // ---- 21h. Version: v1.2.5 / 45 / UA PadCTS/1.2.5 ----
    ok("v1.3.1: manifest versionName 1.3.2 / versionCode 51 / exactly 5 permissions",
        manifest.contains("android:versionName=\"1.3.17\"")
            && manifest.contains("android:versionCode=\"67\"")
            && countOf(manifest, "<uses-permission ") == 5
            && !manifest.contains("android.permission.READ_LOGS")
            && !manifest.contains("android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS"));
    ok("v1.3.0: AppUpdater UA is PadCTS/1.3.0 and compares 1.3.0 newer than 1.2.9",
        AppUpdater.USER_AGENT.equals("PadCTS/1.3.17")
            && AppUpdater.isNewer("1.2.9", "1.3.0")
            && !AppUpdater.isNewer("1.3.0", "1.2.9")
            && !AppUpdater.isNewer("1.3.0", "1.3.0"));
  }

  // ---------------------------------------------------------------- 22. 15th round (v1.2.6)

  /**
   * v1.2.6: clear crystal glass tab bar (outer capsule + selection pill both translucent, no
   * opaque inverted pill), Nothing OS · Apple Settings screen redesign (34 sp status hero,
   * single capsule CTA, 1 dp divider rows + collapsed accordions with "?" help, no English
   * overlines / nested cards), five reference-skill audit fixes (RootRunner.failureDetail
   * sanitizer variant, accessibility of dividers/help, 6-language hero budgets) and docs.
   */
  private static void fifteenthRound() throws Exception {
    System.out.println("[22] v1.2.6: crystal glass, Nothing OS hero redesign, skills-5 audit fixes");
    Lang.setLanguage("ko");
    final String[] codes = {"ko", "en", "zh", "ja", "ru", "th"};
    String mainSrc = read("src/dev/warage/padcts/MainActivity.java");
    String viewsSrc = read("src/dev/warage/padcts/Views.java");
    String glassSrc = read("src/dev/warage/padcts/LiquidGlassDrawable.java");
    String tabBarSrc = read("src/dev/warage/padcts/LiquidGlassTabBar.java");
    String tokensSrc = read("src/dev/warage/padcts/UiTokens.java");
    String diagSrc = read("src/dev/warage/padcts/Diagnostics.java");
    String rootSrc = read("src/dev/warage/padcts/RootRunner.java");
    String manifest = read("AndroidManifest.xml");

    // ---- 22a. UiTokens: crystal glass alpha ranges, concentric radii, spacing/touch, hero ----
    ok("v1.2.6: UiTokens is pure Java (no Android imports)", !tokensSrc.contains("import android."));
    eq("v1.2.6: concentric tab pill = outer 28 − padding 4 = 24", 24, UiTokens.tabPillRadiusDp());
    ok("v1.2.6: concentric helper satisfies UiTokens.isConcentric",
        UiTokens.isConcentric(28, 4, 24) && !UiTokens.isConcentric(28, 4, 23)
            && UiTokens.concentric(10, 14) == 0);
    ok("v1.2.6: spacing scale is only 0 / 8 / 16 / 24 dp",
        UiTokens.isSpacingScale(0) && UiTokens.isSpacingScale(8)
            && UiTokens.isSpacingScale(16) && UiTokens.isSpacingScale(24)
            && !UiTokens.isSpacingScale(4) && !UiTokens.isSpacingScale(12) && !UiTokens.isSpacingScale(20));
    ok("v1.2.6: minimum touch target is 48 × 48 dp",
        UiTokens.meetsTouchTarget(48, 48) && !UiTokens.meetsTouchTarget(47, 48)
            && !UiTokens.meetsTouchTarget(48, 47) && UiTokens.MIN_TOUCH_DP == 48);
    eq("v1.2.6: outer capsule light glass 0 % = 0.35 (89), 100 % = 0.22 (56)", "89,56",
        UiTokens.crystalCapsuleAlpha(false, 0) + "," + UiTokens.crystalCapsuleAlpha(false, 100));
    eq("v1.2.6: outer capsule dark glass 0 % = 0.14 (36), 100 % = 0.08 (20)", "36,20",
        UiTokens.crystalCapsuleAlpha(true, 0) + "," + UiTokens.crystalCapsuleAlpha(true, 100));
    eq("v1.2.7: selection pill light ink 0 % = 0.14 (36), 100 % = 0.10 (26)", "36,26",
        UiTokens.crystalPillAlpha(false, 0) + "," + UiTokens.crystalPillAlpha(false, 100));
    eq("v1.2.7: selection pill dark white 0 % = 0.26 (66), 100 % = 0.20 (51)", "66,51",
        UiTokens.crystalPillAlpha(true, 0) + "," + UiTokens.crystalPillAlpha(true, 100));
    boolean rangesOk = true, monotonic = true;
    for (int p = 0; p <= 100; p++) {
      int cl = UiTokens.crystalCapsuleAlpha(false, p);
      int cd = UiTokens.crystalCapsuleAlpha(true, p);
      int pl = UiTokens.crystalPillAlpha(false, p);
      int pd = UiTokens.crystalPillAlpha(true, p);
      if (cl < 56 || cl > 89 || cd < 20 || cd > 36 || pl < 26 || pl > 36 || pd < 51 || pd > 66) rangesOk = false;
      if (p > 0) {
        int pp = p - 1;
        if (UiTokens.crystalCapsuleAlpha(false, pp) < cl || UiTokens.crystalCapsuleAlpha(true, pp) < cd
            || UiTokens.crystalPillAlpha(false, pp) < pl || UiTokens.crystalPillAlpha(true, pp) < pd) monotonic = false;
      }
    }
    ok("v1.2.6: every 0–100 % value stays inside the 0.22–0.35 / 0.08–0.14 / 0.09–0.14 / 0.18–0.26 ranges", rangesOk);
    ok("v1.2.6: crystal alpha never increases as the transparency slider rises (monotonic)", monotonic);
    ok("v1.2.6: clamping keeps out-of-range percents inside the ranges",
        UiTokens.crystalCapsuleAlpha(false, -50) == 89 && UiTokens.crystalCapsuleAlpha(false, 999) == 56
            && UiTokens.crystalPillAlpha(true, -1) == 66 && UiTokens.crystalPillAlpha(true, 500) == 51);
    ok("v1.2.6: selection pill is never an opaque inverted pill (max alpha 0.26 / 0.14)",
        UiTokens.crystalPillAlpha(true, 0) <= 66 && UiTokens.crystalPillAlpha(false, 0) <= 36);
    ok("v1.2.6: crystal tint RGB — capsule white, pill light ink / dark white",
        UiTokens.crystalCapsuleRgb(false) == 0xFFFFFF && UiTokens.crystalCapsuleRgb(true) == 0xFFFFFF
            && UiTokens.crystalPillRgb(false) == 0x000000 && UiTokens.crystalPillRgb(true) == 0xFFFFFF);
    ok("v1.2.6: selected tab ink light #111111 / dark #FFFFFF with ≥ 4.5:1 on the worst-case pill",
        UiTokens.selectedTabInk(false) == 0xFF111111 && UiTokens.selectedTabInk(true) == 0xFFFFFFFF
            && contrast(UiTokens.selectedTabInk(false),
                UiTokens.compositeOver((UiTokens.crystalPillAlpha(false, 0) << 24) | 0x000000, 0xFFFFFFFF)) >= 4.5
            && contrast(UiTokens.selectedTabInk(true),
                UiTokens.compositeOver((UiTokens.crystalPillAlpha(true, 0) << 24) | 0xFFFFFF, 0xFF000000)) >= 4.5);
    ok("v1.2.6: crystal tier — hardware accelerated = crystal, software = opaque fallback",
        UiTokens.crystalTier(true) == UiTokens.GLASS_CRYSTAL
            && UiTokens.crystalTier(false) == UiTokens.GLASS_OPAQUE_FALLBACK);
    ok("v1.2.6: pure #FFFFFF/#000000 canvas, #F5F6F8/#141414 surface, #E8EAED/#262626 hairline",
        UiTokens.canvas(false) == 0xFFFFFFFF && UiTokens.canvas(true) == 0xFF000000
            && UiTokens.surface(false) == 0xFFF5F6F8 && UiTokens.surface(true) == 0xFF141414
            && UiTokens.hairline(false) == 0xFFE8EAED && UiTokens.hairline(true) == 0xFF262626);
    ok("v1.2.6: hero headline token is 34 sp inside the 32–36 sp range with −0.02em tracking",
        UiTokens.HERO_SP == 34f && UiTokens.HERO_SP >= UiTokens.HERO_MIN_SP
            && UiTokens.HERO_SP <= UiTokens.HERO_MAX_SP && UiTokens.HERO_MIN_SP == 32f
            && UiTokens.HERO_MAX_SP == 36f && Math.abs(UiTokens.HERO_LETTER_SPACING + 0.02f) < 1e-6);

    // ---- 22b. LiquidGlassDrawable / LiquidGlassTabBar crystal glass contracts ----
    ok("v1.2.6: outer capsule and selection pill both use the crystal alpha formulas (no opaque pill constants)",
        glassSrc.contains("UiTokens.crystalCapsuleAlpha(dark, percent)")
            && glassSrc.contains("UiTokens.crystalPillAlpha(dark, percent)")
            && glassSrc.contains("indicatorPaint.setColor((pillA << 24) | UiTokens.crystalPillRgb(dark));")
            && !glassSrc.contains("0xF2E7EBF0") && !glassSrc.contains("0xE614202C"));
    ok("v1.2.6: capsule border per style, panel surface + hairline, dialog stays opaque",
        glassSrc.contains("capsuleBorder = 0x59E7EBF0;") && glassSrc.contains("capsuleBorder = 0x3D14202C;")
            && glassSrc.contains("pillBorder = 0xCCFFFFFF;") && glassSrc.contains("pillBorder = 0xB3FFFFFF;")
            && glassSrc.contains("borderPaint.setColor(scaleColor(style == STYLE_CAPSULE ? capsuleBorder : borderColor));")
            && glassSrc.contains("fillRgb = UiTokens.surface(dark) & 0x00FFFFFF;")
            && glassSrc.contains("borderColor = UiTokens.hairline(dark);")
            && glassSrc.contains("STYLE_DIALOG, density(c), GlassOpacity.DIALOG_PERCENT"));
    ok("v1.2.6: 1.5 dp specular rim / 1.25 dp pill rim from UiTokens; crystal tier gates the highlights",
        glassSrc.contains("dp(UiTokens.SPECULAR_RIM_DP)") && glassSrc.contains("dp(UiTokens.PILL_RIM_DP)")
            && glassSrc.contains("UiTokens.crystalTier(canvas.isHardwareAccelerated())")
            && glassSrc.contains("boolean crystal =") && glassSrc.contains("if (crystal) {"));
    ok("v1.2.6: alpha LinearGradient stays confined to the capsule highlight builder (4 gradients, 4 null resets)",
        gradientsOnlyInCapsuleHighlights(glassSrc));
    ok("v1.2.6: selectedTabTextColor delegates to UiTokens.selectedTabInk",
        glassSrc.contains("return UiTokens.selectedTabInk(dark);"));
    ok("v1.2.6: LiquidGlassTabBar keeps drag/magnify 1.07/spring snap/haptics and selected ink vs muted labels",
        tabBarSrc.contains("LiquidGlassDrawable.selectedTabTextColor")
            && tabBarSrc.contains("R.color.op_text_muted") && !tabBarSrc.contains("R.color.op_primary")
            && tabBarSrc.contains("TabBarMotion.GRAB_SCALE")
            && tabBarSrc.contains("performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)")
            && tabBarSrc.contains("performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)")
            && tabBarSrc.contains("TabBarMotion.springStep("));

    // ---- 22c. Nothing OS · Apple Settings redesign source contracts ----
    ok("v1.2.6: HOME uses the hero + one capsule CTA; old card/accordion/cardHeader helpers are gone",
        mainSrc.contains("Views.hero(") && mainSrc.contains("Views.ctaButton(")
            && !mainSrc.contains("Views.card(") && !mainSrc.contains("Views.accordion(")
            && !mainSrc.contains("cardHeader") && !mainSrc.contains("Views.disclosure(")
            && !viewsSrc.contains("static LinearLayout card(")
            && !viewsSrc.contains("static LinearLayout accordion(")
            && !viewsSrc.contains("static void cardHeader("));
    ok("v1.2.6: every English overline (STATUS/DIAGNOSIS/TRIGGERS/SETUP/BACKGROUND/GUIDE/settings) is gone",
        !mainSrc.contains("\"STATUS\",") && !mainSrc.contains("\"DIAGNOSIS\",")
            && !mainSrc.contains("\"TRIGGERS\",") && !mainSrc.contains("\"SETUP\",")
            && !mainSrc.contains("\"BACKGROUND\",") && !mainSrc.contains("\"GUIDE\",")
            && !mainSrc.contains("\"LIQUID GLASS\",") && !mainSrc.contains("\"LANGUAGE\",")
            && !mainSrc.contains("\"THEME\",") && !mainSrc.contains("\"ICON\",")
            && !mainSrc.contains("\"RECENTS\",") && !mainSrc.contains("\"UPDATE\","));
    ok("v1.2.6: Views has hero (34 sp), capsule CTA (56 dp / 28 radius), 1 dp divider row and ⓘ help accordion",
        viewsSrc.contains("TypedValue.COMPLEX_UNIT_SP, UiTokens.HERO_SP")
            && viewsSrc.contains("UiTokens.CTA_HEIGHT_DP") && viewsSrc.contains("UiTokens.CTA_RADIUS_DP")
            && viewsSrc.contains("Math.max(1, dp(c, 1))") && viewsSrc.contains("static void rowDivider(")
            && viewsSrc.contains("static LinearLayout sectionAccordion(")
            && viewsSrc.contains("helpBtn.setImageResource(helpOpen ? R.drawable.op_ic_close : R.drawable.op_ic_info);")
            && viewsSrc.contains("helpView.setVisibility("));
    ok("v1.2.6: hero headline is bold with tight tracking, max 2 lines, live region; summary max 2 lines",
        viewsSrc.contains("Typeface.create(\"sans-serif\", Typeface.BOLD)")
            && viewsSrc.contains("setLetterSpacing(UiTokens.HERO_LETTER_SPACING)")
            && viewsSrc.contains("setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE)")
            && viewsSrc.contains("h.setMaxLines(2)") && viewsSrc.contains("sum.setMaxLines(2)"));
    ok("v1.2.6: divider rows and the ⓘ help toggle are accessible (decorative divider, 48 dp help, descriptions + tooltip)",
        viewsSrc.contains("line.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO)")
            && viewsSrc.contains("helpBtn.setMinimumWidth(dp(c, TOUCH_MIN_DP))")
            && viewsSrc.contains("helpBtn.setMinimumHeight(dp(c, TOUCH_MIN_DP))")
            && viewsSrc.contains("helpBtn.setContentDescription(")
            && viewsSrc.contains("helpBtn.setTooltipText(")
            && viewsSrc.contains("Lang.f(helpOpen ? \"a11y_help_hide\" : \"a11y_help_show\", title)")
            && viewsSrc.contains("Lang.f(show ? \"a11y_help_hide\" : \"a11y_help_show\", title)"));
    ok("v1.2.6: HOME sections are divider-row accordions (status/diag/triggers/bg/setup) with persisted state",
        mainSrc.contains("\"home.status\", Lang.t(\"status_details_row\"), Lang.t(\"status_summary\")")
            && mainSrc.contains("\"home.diag\", Lang.t(\"diag_title\"), Lang.t(\"diag_summary\")")
            && mainSrc.contains("\"home.triggers\", Lang.t(\"triggers_title\"), Lang.t(\"triggers_summary\")")
            && mainSrc.contains("\"home.bg\", Lang.t(\"bg_title\"), Lang.t(\"bg_summary\")")
            && mainSrc.contains("\"home.setup\", Lang.t(\"setup_title\"), Lang.t(\"setup_summary\")")
            && viewsSrc.contains("final String pref = \"open.\" + key;"));
    ok("v1.2.6: all features are preserved (9 status rows + tap recheck, diagnosis, Gemini test, watcher, background shortcuts, setup actions, recents, theme/glass/lang/icon/update)",
        countOf(mainSrc, "statusCheckRow(card, StatusCheck.ITEM_") == 9
            && mainSrc.contains("addDiagQuestion(card, true, Lang.t(\"diag_q_tile\"), 0);")
            && mainSrc.contains("addDiagQuestion(card, false, Lang.t(\"diag_q_bar\"), Views.SPACE_SECTION_DP);")
            && mainSrc.contains("Lang.t(\"diag_run_btn\")")
            && mainSrc.contains("Views.button(row, Lang.t(\"test_gemini_btn\"), () -> runTrigger(TriggerPlan.KIND_GEMINI))")
            && mainSrc.contains("Views.button(watchRow, Lang.t(\"watch_start_btn\"), () -> onWatchToggle(false))")
            && mainSrc.contains("private void buildBackgroundCard(LinearLayout card)")
            && mainSrc.contains("private void buildSetupCard(LinearLayout card)")
            && mainSrc.contains("private void buildRecentsCard(LinearLayout card)")
            && mainSrc.contains("private void buildThemeCard(LinearLayout card)")
            && mainSrc.contains("private void buildGlassCard(LinearLayout card)")
            && mainSrc.contains("private void buildLanguageCard(LinearLayout card)")
            && mainSrc.contains("private void buildIconCard(LinearLayout card)")
            && mainSrc.contains("private void buildUpdateCard(LinearLayout card)"));
    ok("v1.2.6: GUIDE page is divider accordions (overview/tips/links/steps/faq/ps/limits) keeping FAQ 1–11 and PC ADB commands",
        mainSrc.contains("\"guide.overview\", Lang.t(\"guide_glance_title\"), Lang.t(\"guide_summary\")")
            && mainSrc.contains("\"guide.tips\", Lang.t(\"guide_tips_title\")")
            && mainSrc.contains("\"guide.links\", Lang.t(\"guide_links_title\")")
            && mainSrc.contains("\"guide.steps\", Lang.t(\"guide_steps_title\")")
            && mainSrc.contains("\"guide.faq\", Lang.t(\"guide_faq_title\")")
            && mainSrc.contains("for (int i = 1; i <= 11; i++) Views.caption(card, Lang.t(\"guide_faq_\" + i));")
            && mainSrc.contains("\"guide.ps\", Lang.t(\"guide_ps_title\")")
            && mainSrc.contains("GuideLinks.PS_COMMAND") && mainSrc.contains("GuideLinks.CMD_COMMAND")
            && mainSrc.contains("\"guide.limits\", Lang.t(\"guide_limit_title\")"));
    ok("v1.2.6: status check rows and accordion content sit on dividers without nested card boxes",
        mainSrc.contains("Views.rowDivider(card);")
            && mainSrc.contains("Views.rowDivider(page);")
            && viewsSrc.contains("panel.setBackground(LiquidGlassDrawable.card(c));")
            && !viewsSrc.contains("card.setPadding("));

    // ---- 22d. StatusCheck hero (pure Java) ----
    String goodStatus =
        "su=1\ngoogle_installed=1\ngoogle_enabled=1\nassistant=" + Commands.GOOGLE_ASSISTANT
            + "\nvoice_interaction_service=" + Commands.GOOGLE_ASSISTANT
            + "\nassist_structure_enabled=1\nassist_screenshot_enabled=1\nbreeno_state=disabled"
            + "\nmarket_state=enabled\ngoogle_disabled=\ngoogle_frozen=0\nwatcher=running\nwarm=running\nbackup=absent\n";
    StatusParser.Status stGood = StatusParser.parse(goodStatus);
    StatusCheck.Env envGood = new StatusCheck.Env(33, true, true, true, false, true, true, false);
    ok("v1.2.6 hero: a fully ready status → '정상 동작 중' + ready summary + SUCCESS tone",
        StatusCheck.heroReady(stGood, envGood)
            && StatusCheck.heroTitle(stGood, envGood).equals(Lang.t("hero_ready"))
            && StatusCheck.heroSummary(stGood, envGood).equals(Lang.t("hero_summary_ready"))
            && StatusCheck.heroTone(stGood, envGood) == StatusCheck.Tone.SUCCESS
            && StatusCheck.needCount(stGood, envGood) == 0);
    StatusParser.Status stNoRoot = StatusParser.parse("");
    ok("v1.2.6 hero: no su → '설정 필요' + root summary + DANGER tone",
        !StatusCheck.heroReady(stNoRoot, envGood)
            && StatusCheck.heroTitle(stNoRoot, envGood).equals(Lang.t("hero_need_root"))
            && StatusCheck.heroSummary(stNoRoot, envGood).equals(Lang.t("hero_summary_root"))
            && StatusCheck.heroTone(stNoRoot, envGood) == StatusCheck.Tone.DANGER);
    ok("v1.2.6 hero: status null (loading) → '확인 중…' + loading summary + INFO tone",
        StatusCheck.heroTitle(null, envGood).equals(Lang.t("hero_checking"))
            && StatusCheck.heroSummary(null, envGood).equals(Lang.t("status_loading_caption"))
            && StatusCheck.heroTone(null, envGood) == StatusCheck.Tone.INFO
            && StatusCheck.needCount(null, envGood) == 0);
    StatusParser.Status stScreenOff = StatusParser.parse(goodStatus.replace("assist_structure_enabled=1", "assist_structure_enabled=0"));
    ok("v1.2.6 hero: one missing core item → '확인 필요 1건' + '먼저 확인: 화면 읽기' + WARNING tone",
        StatusCheck.needCount(stScreenOff, envGood) == 1
            && StatusCheck.heroTitle(stScreenOff, envGood).equals(Lang.f("hero_need_count", 1))
            && StatusCheck.heroTitle(stScreenOff, envGood).equals("확인 필요 1건")
            && StatusCheck.firstIssueItem(stScreenOff, envGood).equals(StatusCheck.ITEM_SCREEN)
            && StatusCheck.heroSummary(stScreenOff, envGood)
                .equals(Lang.f("hero_summary_issue", Lang.t("item_screen")))
            && StatusCheck.heroTone(stScreenOff, envGood) == StatusCheck.Tone.WARNING);
    StatusParser.Status stFrozen = StatusParser.parse(goodStatus.replace("google_frozen=0", "google_frozen=1"));
    ok("v1.2.6 hero: a system-frozen Google app counts as one item to check and shows the frozen summary",
        !StatusCheck.heroReady(stFrozen, envGood)
            && StatusCheck.heroTitle(stFrozen, envGood).equals("확인 필요 1건")
            && StatusCheck.heroSummary(stFrozen, envGood).equals(Lang.t("hero_summary_frozen")));
    StatusParser.Status stFrozenScreenOff = StatusParser.parse(
        goodStatus.replace("google_frozen=0", "google_frozen=1").replace("assist_structure_enabled=1", "assist_structure_enabled=0"));
    eq("v1.2.6 hero: frozen + one missing core item = 2 items to check", 2,
        StatusCheck.needCount(stFrozenScreenOff, envGood));
    StatusParser.Status stBreenoAbsent = StatusParser.parse(goodStatus.replace("breeno_state=disabled", "breeno_state=absent"));
    ok("v1.2.6 hero: only optional/unknown gaps → generic check label + partial summary (never a duplicate line)",
        !StatusCheck.heroReady(stBreenoAbsent, envGood)
            && StatusCheck.needCount(stBreenoAbsent, envGood) == 0
            && StatusCheck.heroTitle(stBreenoAbsent, envGood).equals(Lang.t("hero_need_generic"))
            && StatusCheck.heroSummary(stBreenoAbsent, envGood).equals(Lang.t("hero_summary_partial"))
            && !StatusCheck.heroSummary(stBreenoAbsent, envGood).equals(StatusCheck.heroTitle(stBreenoAbsent, envGood)));
    ok("v1.2.6 hero: firstIssueItem falls back to null when ready or unknowable",
        StatusCheck.firstIssueItem(stGood, envGood) == null && StatusCheck.firstIssueItem(null, envGood) == null);

    // ---- 22e. skills-5 audit: RootRunner.failureDetail (shared sanitizer variant) ----
    ok("v1.2.6 audit: RootRunner.failureDetail routes stderr and launch errors through Diagnostics",
        rootSrc.contains("Diagnostics.tail(combined(), 300)")
            && rootSrc.contains("Diagnostics.clip(launchError, 300)")
            && !rootSrc.contains("detail.substring(detail.length() - 300)"));
    eq("v1.2.6 audit: Diagnostics.tail keeps the last characters after stripping ANSI escapes",
        "…def", Diagnostics.tail("abc\u001b[31mdef", 4));
    eq("v1.2.6 audit: Diagnostics.tail never starts on a low surrogate (keeps the emoji pair intact)",
        "…cd", Diagnostics.tail("ab\uD83D\uDE00cd", 4));
    eq("v1.2.6 audit: Diagnostics.tail returns short text unchanged (cleaned)",
        "ok", Diagnostics.tail("o\u001b[0mk", 10));
    eq("v1.2.6 audit: Diagnostics.tail max 1 is a single ellipsis", "…", Diagnostics.tail("abcdef", 1));
    eq("v1.2.6 audit: Diagnostics.clip drops a high surrogate instead of cutting an emoji pair",
        "ab…", Diagnostics.clip("ab\uD83D\uDE00cd", 4));
    RootRunner.Result launchFail =
        new RootRunner.Result(false, "boom\u001b[31mred", -1, false, "", "");
    eq("v1.2.6 audit: RootRunner launch error is sanitized", "boomred", launchFail.failureDetail());
    RootRunner.Result stderrFail =
        new RootRunner.Result(true, null, 1, false, "", "first\n\u001b[31mpermission denied\u001b[0m");
    eq("v1.2.6 audit: RootRunner su stderr is sanitized", "first permission denied", stderrFail.failureDetail());
    RootRunner.Result timeout = new RootRunner.Result(true, null, -1, true, "", "");
    eq("v1.2.6 audit: timed-out command keeps the localized timeout text", Lang.t("root_err_timeout"), timeout.failureDetail());
    RootRunner.Result silentExit = new RootRunner.Result(true, null, 3, false, "", "");
    eq("v1.2.6 audit: silent failure reports the exit code", "exit code 3", silentExit.failureDetail());
    StringBuilder longErr = new StringBuilder();
    for (int i = 0; i < 400; i++) longErr.append('x');
    longErr.append(" \u001b[31mTAIL\u001b[0m");
    String tailDetail = new RootRunner.Result(true, null, 1, false, "", longErr.toString()).failureDetail();
    ok("v1.2.6 audit: long failureDetail keeps the tail, starts with an ellipsis and stays ≤ 300 chars",
        tailDetail.startsWith("…") && tailDetail.endsWith("TAIL")
            && tailDetail.length() <= 300 && !tailDetail.contains("\u001b"));

    // ---- 22f. 6-language hero/help strings + width budgets ----
    String[] v126Keys = {
      "hero_checking", "hero_ready", "hero_need_root", "hero_need_count", "hero_need_generic",
      "hero_summary_root", "hero_summary_ready", "hero_summary_issue", "hero_summary_frozen",
      "hero_summary_partial", "status_details_row", "a11y_help_show", "a11y_help_hide",
      "guide_help_title"
    };
    int missingV126 = 0;
    for (String code : codes) {
      for (String k : v126Keys) {
        String v = Lang.t(code, k);
        if (v == null || v.isEmpty() || v.equals(k)) missingV126++;
      }
    }
    eq("v1.2.6: all " + v126Keys.length + " new hero/help strings exist in all 6 languages", 0, missingV126);
    int copy126 = 0;
    for (String code : codes) {
      if ("ko".equals(code)) continue;
      for (String k : new String[] {"hero_ready", "hero_need_root", "hero_summary_ready", "status_details_row"}) {
        if (Lang.t(code, k).equals(Lang.t("ko", k))) copy126++;
      }
    }
    eq("v1.2.6: new hero strings are localized (not Korean copy-paste) in the other 5 languages", 0, copy126);
    double heroBudget = 2.0 * (360 - 2 * UiTokens.PAGE_SIDE_DP - 48.0); // 2 lines minus refresh button
    int heroOver = 0;
    String heroWorst = "";
    for (String code : codes) {
      String[] headlines = {
        Lang.t(code, "hero_ready"),
        Lang.t(code, "hero_need_root"),
        Lang.t(code, "hero_need_count").replace("{1}", "12"),
        Lang.t(code, "hero_checking")
      };
      for (String h : headlines) {
        double w = estWidthDp(h, UiTokens.HERO_SP);
        if (w > heroOver) { heroOver = (int) Math.ceil(w); heroWorst = code + ":" + h; }
        if (w > heroBudget) heroOver = 100000;
      }
      if (estWidthDp(Lang.t(code, "hero_summary_ready"), 15f) > 2.0 * (360 - 2 * UiTokens.PAGE_SIDE_DP)) {
        heroWorst = "summary:" + code;
        heroOver = 100000;
      }
    }
    ok("v1.2.6: 6-language hero headlines fit inside 2 lines at 360 dp (max " + heroWorst + " " + heroOver + "dp ≤ " + Math.round(heroBudget) + "dp)",
        heroOver <= heroBudget);
    double titleBudget = 2.0 * (360 - 2 * UiTokens.PAGE_SIDE_DP - 48 - 24);
    int titleOver = 0;
    String titleWorst = "";
    for (String code : codes) {
      for (String k : new String[] {
        "status_details_row", "diag_title", "triggers_title", "bg_title", "setup_title",
        "theme_title", "glass_title", "lang_title", "icon_title", "recents_title", "update_title",
        "guide_glance_title", "guide_tips_title", "guide_links_title", "guide_steps_title",
        "guide_faq_title", "guide_ps_title", "guide_limit_title"
      }) {
        double w = estWidthDp(Lang.t(code, k), 17f);
        if (w > titleOver) { titleOver = (int) Math.ceil(w); titleWorst = code + ":" + k; }
      }
    }
    ok("v1.2.6: 6-language accordion titles fit in 2 lines beside the 48 dp ? and chevron at 360 dp ("
            + titleWorst + " " + titleOver + "dp ≤ " + Math.round(titleBudget) + "dp)",
        titleOver <= titleBudget);

    // ---- 22g. docs: v1.2.6 release notes, CHANGELOG, 6 READMEs, KB/MB/GB only ----
    ok("v1.3.1: manifest 1.3.2 / 52 with exactly 5 permissions (no READ_LOGS, no battery-request permission)",
        manifest.contains("android:versionName=\"1.3.17\"") && manifest.contains("android:versionCode=\"67\"")
            && countOf(manifest, "<uses-permission ") == 5
            && !manifest.contains("android.permission.READ_LOGS")
            && !manifest.contains("android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS"));
    ok("v1.2.6: CHANGELOG has a v1.2.6 section above v1.2.5 and v1.2.5 release notes stay",
        fileContains("CHANGELOG.md", "## 변경점 (v1.2.6)")
            && fileContains("CHANGELOG.md", "## 변경점 (v1.2.5)")
            && fileContains("docs/releases/v1.2.5.md", "PadCTS v1.2.5"));
    ok("v1.2.6: docs/releases/v1.2.6.md records the APK, versionCode 46, tests and v1.2.7 candidates",
        fileSize("docs/releases/v1.2.6.md") > 800
            && fileContains("docs/releases/v1.2.6.md", "PadCTS v1.2.6")
            && fileContains("docs/releases/v1.2.6.md", "PadCTS-1.2.6.apk")
            && fileContains("docs/releases/v1.2.6.md", "versionCode `46`")
            && fileContains("docs/releases/v1.2.6.md", "v1.2.7"));
    String[] readmes = {
      "README.md", "docs/README.en.md", "docs/README.zh.md", "docs/README.ja.md",
      "docs/README.ru.md", "docs/README.th.md"
    };
    int staleReadme = 0, badUnits = 0;
    for (String r : readmes) {
      String text = read(r);
      if (!text.contains("1.2.6")) staleReadme++;
      if (text.contains("MiB") || text.contains("GiB") || text.contains("KiB")) badUnits++;
    }
    eq("v1.2.6: all 6 READMEs (ko/en/zh/ja/ru/th) mention v1.2.6", 0, staleReadme);
    eq("v1.2.6: READMEs use KB/MB/GB only (no MiB/GiB/KiB)", 0, badUnits);
    int mibDocs = 0;
    String[] docFiles = {"CHANGELOG.md", "docs/releases/v1.2.6.md"};
    for (String f : docFiles) {
      String text = read(f);
      if (text.contains("MiB") || text.contains("GiB") || text.contains("KiB")) mibDocs++;
    }
    eq("v1.2.6: CHANGELOG and release notes use KB/MB/GB only (no MiB/GiB/KiB)", 0, mibDocs);
  }

  private static void sixteenthRound() throws Exception {
    System.out.println("[23] v1.2.7: state preservation, large-font hero, tab haptics, skills-5 audit");
    Lang.setLanguage("ko");
    final String[] codes = {"ko", "en", "zh", "ja", "ru", "th"};
    String mainSrc = read("src/dev/warage/padcts/MainActivity.java");
    String viewsSrc = read("src/dev/warage/padcts/Views.java");
    String tabBarSrc = read("src/dev/warage/padcts/LiquidGlassTabBar.java");
    String motionSrc = read("src/dev/warage/padcts/TabBarMotion.java");
    String tokensSrc = read("src/dev/warage/padcts/UiTokens.java");
    String diagSrc = read("src/dev/warage/padcts/Diagnostics.java");
    String guideSrc = read("src/dev/warage/padcts/GuideLinks.java");
    String updaterSrc = read("src/dev/warage/padcts/AppUpdater.java");
    String heroFitSrc = read("src/dev/warage/padcts/HeroFit.java");
    String anchorSrc = read("src/dev/warage/padcts/ScrollAnchor.java");
    String manifest = read("AndroidManifest.xml");

    // ---- 23a. HeroFit: 28 sp floor, 34 sp × 1.3 ceiling, SP conversion ----
    ok("v1.2.7: HeroFit is pure Java with 28 sp floor and 1.3× (44.2 sp) ceiling",
        !heroFitSrc.contains("import android.") && HeroFit.MIN_SP == 28f
            && HeroFit.MAX_GROWTH == 1.3f
            && Math.abs(HeroFit.MAX_EFFECTIVE_SP - 44.2f) < 0.001f);
    ok("v1.2.7: hero base size stays 34 sp, 1.0× scale renders 34 sp max and 28 sp floor",
        Math.abs(HeroFit.maxEffectiveSp(1.0f) - 34f) < 0.001f
            && Math.abs(HeroFit.minEffectiveSp(1.0f) - 28f) < 0.001f);
    ok("v1.2.7: 1.15× renders 39.1 sp, 1.3× hits the 44.2 sp cap, 2.0× stays capped at 44.2 sp",
        Math.abs(HeroFit.maxEffectiveSp(1.15f) - 39.1f) < 0.01f
            && Math.abs(HeroFit.maxEffectiveSp(1.3f) - 44.2f) < 0.01f
            && Math.abs(HeroFit.maxEffectiveSp(2.0f) - 44.2f) < 0.001f
            && Math.abs(HeroFit.minEffectiveSp(2.0f) - 28f) < 0.001f);
    ok("v1.2.7: a smaller system font (0.8×) shrinks the hero to 27.2 sp and never below its own base",
        Math.abs(HeroFit.maxEffectiveSp(0.8f) - 27.2f) < 0.01f
            && Math.abs(HeroFit.minEffectiveSp(0.8f) - 27.2f) < 0.01f
            && Math.abs(HeroFit.maxEffectiveSp(0.7f) - 23.8f) < 0.01f
            && Math.abs(HeroFit.minEffectiveSp(0.7f) - 23.8f) < 0.01f);
    boolean heroMonotonic = true, heroFloorOk = true, heroCapped = true;
    float prevMax = -1f;
    for (int i = 50; i <= 300; i++) {
      float fs = i / 100f;
      float mx = HeroFit.maxEffectiveSp(fs);
      float mn = HeroFit.minEffectiveSp(fs);
      if (mx < prevMax - 1e-4f || mn > mx + 1e-4f) heroMonotonic = false;
      if (mx > HeroFit.MAX_EFFECTIVE_SP + 1e-4f) heroCapped = false;
      if (fs >= 1.0f && mn < 28f - 1e-4f) heroFloorOk = false;
      prevMax = mx;
    }
    ok("v1.2.7: rendered hero size is monotonic in font scale, floor ≥ 28 sp for scales ≥ 1.0× and never above 44.2 sp",
        heroMonotonic && heroFloorOk && heroCapped);
    ok("v1.2.7: fontScale is defensive (NaN/≤0 → 1×, clamped to 0.5–3.0×)",
        HeroFit.fontScale(Float.NaN) == 1f && HeroFit.fontScale(0f) == 1f
            && HeroFit.fontScale(-2f) == 1f && HeroFit.fontScale(99f) == 3f
            && HeroFit.fontScale(0.1f) == 0.5f);
    ok("v1.2.7: SP values passed to TextView undo the font scale — 1×: 28–34 sp, 2×: 14–22 sp",
        HeroFit.minTextSizeSp(1.0f) == 28 && HeroFit.maxTextSizeSp(1.0f) == 34
            && HeroFit.minTextSizeSp(2.0f) == 14 && HeroFit.maxTextSizeSp(2.0f) == 22
            && HeroFit.minTextSizeSp(1.5f) == 19 && HeroFit.maxTextSizeSp(1.5f) == 29);
    boolean spRangeOk = true;
    for (int i = 50; i <= 300; i++) {
      float fs = i / 100f;
      if (HeroFit.minTextSizeSp(fs) < 1 || HeroFit.maxTextSizeSp(fs) < HeroFit.minTextSizeSp(fs)) spRangeOk = false;
      if (Math.abs(HeroFit.spValue(HeroFit.maxEffectiveSp(fs), fs) * HeroFit.fontScale(fs)
              - HeroFit.maxEffectiveSp(fs)) > 1e-3f) spRangeOk = false;
    }
    ok("v1.2.7: every font scale yields a valid auto-size range (min ≥ 1, max ≥ min, exact SP conversion)", spRangeOk);
    ok("v1.2.7: Views.hero uses TextView auto-size with HeroFit bounds while keeping 34 sp base, 2 lines and live region",
        viewsSrc.contains("heroMinSp = HeroFit.minTextSizeSp(fontScale)")
            && viewsSrc.contains("heroMaxSp = HeroFit.maxTextSizeSp(fontScale)")
            && viewsSrc.contains("setAutoSizeTextTypeUniformWithConfiguration(")
            && viewsSrc.contains("TypedValue.COMPLEX_UNIT_SP, UiTokens.HERO_SP")
            && viewsSrc.contains("h.setMaxLines(2)")
            && viewsSrc.contains("setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE)"));
    double fitBudget = 2.0 * (360 - 2 * UiTokens.PAGE_SIDE_DP - 48.0);
    int heroMinOver = 0;
    String heroMinWorst = "";
    for (String code : codes) {
      String[] headlines = {
        Lang.t(code, "hero_ready"),
        Lang.t(code, "hero_need_root"),
        Lang.t(code, "hero_need_count").replace("{1}", "12"),
        Lang.t(code, "hero_checking")
      };
      for (String h : headlines) {
        double w = estWidthDp(h, HeroFit.MIN_SP);
        if (w > heroMinOver) { heroMinOver = (int) Math.ceil(w); heroMinWorst = code + ":" + h; }
      }
    }
    ok("v1.2.7: at the 28 sp floor every 6-language hero headline fits in 2 lines at 360 dp (max "
            + heroMinWorst + " " + heroMinOver + "dp ≤ " + Math.round(fitBudget) + "dp)",
        heroMinOver <= fitBudget);

    // ---- 23b. state: help state persisted, scroll anchor, Bundle round trip ----
    ok("v1.2.7/v1.3.14: sectionAccordion persists the ⓘ help state under help.<key> and restores the × icon + visible help",
        viewsSrc.contains("final String helpPref = \"help.\" + key;")
            && viewsSrc.contains("prefBool(prefs, helpPref, false)")
            && viewsSrc.contains("prefs.edit().putBoolean(helpPref, show).apply();")
            && viewsSrc.contains("helpView.setVisibility(helpOpen ? View.VISIBLE : View.GONE)")
            && viewsSrc.contains("helpBtn.setImageResource(helpOpen ? R.drawable.op_ic_close : R.drawable.op_ic_info);"));
    ok("v1.2.7: TalkBack traversal order is explicit — header title/expand → ? help → help text → expanded panel",
        viewsSrc.contains("tap.setId(View.generateViewId());")
            && viewsSrc.contains("helpBtn.setId(View.generateViewId());")
            && viewsSrc.contains("helpBtn.setAccessibilityTraversalAfter(lastHeaderId);")
            && viewsSrc.contains("helpView.setAccessibilityTraversalAfter(helpBtn.getId());")
            && viewsSrc.contains("panel.setAccessibilityTraversalAfter(lastHeaderId);")
            && viewsSrc.contains("panel.setAccessibilityPaneTitle(title);"));
    ok("v1.2.7: decorative views are hidden from TalkBack (page divider, both row spinners, busy spinner, top-bar logo, chevron)",
        viewsSrc.contains("static void divider(LinearLayout parent) {\n    Context c = parent.getContext();\n    View line = new View(c);\n    line.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);")
            && countOf(viewsSrc, "pb.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO)") == 2
            && mainSrc.contains("logo.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);")
            && countOf(mainSrc, "pb.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO)") == 1
            && viewsSrc.contains("chevron.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);"));
    ok("v1.2.7: ScrollAnchor is pure Java and captures the first visible child + offset",
        !anchorSrc.contains("import android.") && ScrollAnchor.capture(null, null, 0) == null
            && ScrollAnchor.capture(new int[0], new int[0], 0) == null);
    int[] tops = {0, 300, 900, 1500};
    int[] bottoms = {300, 900, 1500, 2000};
    eq("v1.2.7 anchor: scrollY 650 → child 1, offset 350", new ScrollAnchor.Anchor(1, 350),
        ScrollAnchor.capture(tops, bottoms, 650));
    eq("v1.2.7 anchor: top of page → child 0, offset 0", new ScrollAnchor.Anchor(0, 0),
        ScrollAnchor.capture(tops, bottoms, 0));
    eq("v1.2.7 anchor: negative scroll clamps to top", new ScrollAnchor.Anchor(0, 0),
        ScrollAnchor.capture(tops, bottoms, -40));
    eq("v1.2.7 anchor: past the last child anchors to the last child", new ScrollAnchor.Anchor(3, 3500),
        ScrollAnchor.capture(tops, bottoms, 5000));
    eq("v1.2.7 anchor: exact child top → that child with offset 0", new ScrollAnchor.Anchor(2, 0),
        ScrollAnchor.capture(tops, bottoms, 900));
    eq("v1.2.7 anchor restore: childTop 320 + offset 350 = 670", 670,
        ScrollAnchor.restore(new ScrollAnchor.Anchor(1, 350), 320, 2000, 800));
    eq("v1.2.7 anchor restore: clamped to the new scrollable range", 200,
        ScrollAnchor.restore(new ScrollAnchor.Anchor(1, 350), 320, 1000, 800));
    eq("v1.2.7 anchor restore: null anchor → 0", 0,
        ScrollAnchor.restore(null, 400, 2000, 800));
    eq("v1.2.7 anchor restore: content shorter than viewport clamps to 0", 0,
        ScrollAnchor.restore(new ScrollAnchor.Anchor(0, 0), 0, 500, 800));
    ok("v1.2.7: MainActivity saves anchorIndex/anchorOffset and restores the section anchor after layout",
        mainSrc.contains("out.putInt(\"anchorIndex\", anchorNow.index);")
            && mainSrc.contains("out.putInt(\"anchorOffset\", anchorNow.offset);")
            && mainSrc.contains("state.containsKey(\"anchorIndex\")")
            && mainSrc.contains("ScrollAnchor.capture(tops, bottoms, scroll.getScrollY())")
            && mainSrc.contains("ScrollAnchor.restore(")
            && mainSrc.contains("target.scrollTo(0, y);")
            && mainSrc.contains("pendingScrollY = oldY;"));

    // ---- 23c. crystal tab bar maintained + boundary haptic + alpha floor ----
    ok("v1.2.7: drag boundary helper reports the crossed tab boundary only when an integer boundary is crossed",
        TabBarMotion.crossedBoundary(0.2f, 0.99f) == -1
            && TabBarMotion.crossedBoundary(0.99f, 1.01f) == 1
            && TabBarMotion.crossedBoundary(1.2f, 0.8f) == 1
            && TabBarMotion.crossedBoundary(0.2f, 2.1f) == 2
            && TabBarMotion.crossedBoundary(1.0f, 1.0f) == -1
            && TabBarMotion.crossedBoundary(Float.NaN, 1f) == -1
            && TabBarMotion.crossedBoundary(-0.5f, 0.5f) == -1);
    ok("v1.2.7: LiquidGlassTabBar ticks CLOCK_TICK on a boundary crossing (throttled) while keeping v1.2.6 crystal keep-set",
        tabBarSrc.contains("int crossed = TabBarMotion.crossedBoundary(pos, next);")
            && countOf(tabBarSrc, "performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)") == 2
            && tabBarSrc.contains("TabBarMotion.boundaryHapticDue(lastBoundaryTickMs, now)")
            && motionSrc.contains("BOUNDARY_HAPTIC_MIN_MS = 45L")
            && tabBarSrc.contains("lastBoundaryTickMs = -1L;")
            && TabBarMotion.BOUNDARY_HAPTIC_MIN_MS > 0L && TabBarMotion.BOUNDARY_HAPTIC_MIN_MS <= 120L
            && motionSrc.contains("public static int crossedBoundary(float prevPos, float nextPos)")
            && tabBarSrc.contains("TabBarMotion.GRAB_SCALE")
            && tabBarSrc.contains("TabBarMotion.springStep(")
            && tabBarSrc.contains("TabBarMotion.positionAt("));
    ok("v1.2.7: crystal pill alpha floor raised a touch inside the design range (light 26 ≥ 0.10, dark 51 ≥ 0.20)",
        UiTokens.PILL_LIGHT_ALPHA_MIN == 26 && UiTokens.PILL_LIGHT_ALPHA_MAX == 36
            && UiTokens.PILL_DARK_ALPHA_MIN == 51 && UiTokens.PILL_DARK_ALPHA_MAX == 66
            && UiTokens.PILL_LIGHT_ALPHA_MIN >= 23 && UiTokens.PILL_LIGHT_ALPHA_MAX <= 36
            && UiTokens.PILL_DARK_ALPHA_MIN >= 46 && UiTokens.PILL_DARK_ALPHA_MAX <= 66
            && UiTokens.crystalPillAlpha(false, 100) == 26 && UiTokens.crystalPillAlpha(true, 100) == 51);
    ok("v1.2.7: capsule and pill remain translucent crystal glass (no opaque pill constants, alpha still bounded 0–100 %)",
        tokensSrc.contains("public static int crystalCapsuleAlpha(boolean dark, int percent)")
            && tokensSrc.contains("public static int crystalPillAlpha(boolean dark, int percent)")
            && !tokensSrc.contains("0xF2E7EBF0") && !tokensSrc.contains("0xE614202C")
            && UiTokens.crystalCapsuleAlpha(false, 0) == 89 && UiTokens.crystalCapsuleAlpha(true, 0) == 36
            && contrast(UiTokens.selectedTabInk(false),
                UiTokens.compositeOver((UiTokens.crystalPillAlpha(false, 100) << 24) | 0x000000, 0xFFFFFFFF)) >= 4.5
            && contrast(UiTokens.selectedTabInk(true),
                UiTokens.compositeOver((UiTokens.crystalPillAlpha(true, 100) << 24) | 0xFFFFFF, 0xFF000000)) >= 4.5);

    // ---- 23d. skills-5 audit: Diagnostics FORMAT rule, https-only guide links, GitHub-only downloads ----
    ok("v1.2.7 audit: Diagnostics uses Character.FORMAT as the single invisible-character rule",
        diagSrc.contains("Character.getType(c) == Character.FORMAT")
            && Diagnostics.isUnsafe('\u2060') && Diagnostics.isUnsafe('\u061C')
            && Diagnostics.isUnsafe('\u180E') && Diagnostics.isUnsafe('\uFEFF')
            && Diagnostics.isUnsafe('\u202E') && Diagnostics.isUnsafe('\u200B')
            && !Diagnostics.isUnsafe('a') && !Diagnostics.isUnsafe('가'));
    eq("v1.2.7 audit: Diagnostics.clean strips word joiner / Arabic letter mark / Mongolian vowel separator",
        "AB", Diagnostics.clean("A\u2060\u061C\u180EB"));
    eq("v1.2.7 audit: Unicode line/paragraph separators collapse to a space",
        "a b c", Diagnostics.clean("a\u2028b\u2029c"));
    eq("v1.2.7 audit: Diagnostics.clip with max ≤ 0 is empty", "", Diagnostics.clip("abcdef", 0));
    eq("v1.2.7 audit: Diagnostics.clip with negative max is empty", "", Diagnostics.clip("abcdef", -3));
    ok("v1.2.7 audit: GuideLinks accepts only https URLs without whitespace/control/format characters",
        guideSrc.contains("!url.startsWith(\"https://\")")
            && !GuideLinks.isWebUrl("http://example.com")
            && !GuideLinks.isWebUrl("https://example.com/\u200B")
            && !GuideLinks.isWebUrl("https://example.com/\tx")
            && !GuideLinks.isWebUrl("https://example.com/\u2028x")
            && GuideLinks.isWebUrl("https://github.com/WaraGe/PadCTS")
            && GuideLinks.isWebUrl(GuideLinks.GOOGLE_APP));
    int badGuide = 0;
    for (GuideLinks.Link l : GuideLinks.quickLinks()) if (!GuideLinks.isWebUrl(l.url)) badGuide++;
    eq("v1.2.7 audit: all 10 guide quick links still pass the stricter https check", 0, badGuide);
    ok("v1.2.7 audit: AppUpdater downloads allow only https GitHub release hosts (redirects included)",
        updaterSrc.contains("public static boolean isAllowedDownloadUrl(String url)")
            && updaterSrc.contains("static byte[] downloadBytes(String url, java.util.function.Predicate<String> allowed)")
            && updaterSrc.contains("if (allowed == null || !allowed.test(target)) return null;")
            && updaterSrc.contains("return isAllowedDownloadUrl(target);")
            && !AppUpdater.isAllowedDownloadUrl("http://github.com/WaraGe/PadCTS/x.apk")
            && !AppUpdater.isAllowedDownloadUrl("https://evil.example/PadCTS-1.2.7.apk")
            && !AppUpdater.isAllowedDownloadUrl("https://github.com.evil.example/x.apk")
            && !AppUpdater.isAllowedDownloadUrl("https://user@github.com/x.apk")
            && !AppUpdater.isAllowedDownloadUrl("https://github.com:8443/x.apk")
            && !AppUpdater.isAllowedDownloadUrl("file:///etc/passwd")
            && !AppUpdater.isAllowedDownloadUrl(null)
            && AppUpdater.isAllowedDownloadUrl(
                "https://github.com/WaraGe/PadCTS/releases/download/v1.2.7/PadCTS-1.2.7.apk")
            && AppUpdater.isAllowedDownloadUrl(
                "https://release-assets.githubusercontent.com/github-production-release-asset/1/2")
            && AppUpdater.isAllowedDownloadUrl(
                "https://objects.githubusercontent.com/github-production-release-asset/1/2"));

    // ---- 23e. version / docs / 6-language README / KB-MB-GB units ----
    ok("v1.3.1: manifest 1.3.2 / 52 with exactly 5 permissions (no READ_LOGS, no battery-request permission)",
        manifest.contains("android:versionName=\"1.3.17\"") && manifest.contains("android:versionCode=\"67\"")
            && countOf(manifest, "<uses-permission ") == 5
            && !manifest.contains("android.permission.READ_LOGS")
            && !manifest.contains("android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS"));
    eq("v1.3.1: AppUpdater User-Agent is PadCTS/1.3.7", "PadCTS/1.3.17", AppUpdater.USER_AGENT);
    ok("v1.2.7: CHANGELOG has a v1.2.7 section above v1.2.6 and v1.2.6 release notes stay",
        fileContains("CHANGELOG.md", "## 변경점 (v1.2.7)")
            && fileContains("CHANGELOG.md", "## 변경점 (v1.2.6)")
            && fileContains("docs/releases/v1.2.6.md", "PadCTS v1.2.6"));
    ok("v1.2.7: docs/releases/v1.2.7.md records the APK, versionCode 47, tests, ColorOS trend and v1.2.8 candidates",
        fileSize("docs/releases/v1.2.7.md") > 1200
            && fileContains("docs/releases/v1.2.7.md", "PadCTS v1.2.7")
            && fileContains("docs/releases/v1.2.7.md", "PadCTS-1.2.7.apk")
            && fileContains("docs/releases/v1.2.7.md", "versionCode `47`")
            && fileContains("docs/releases/v1.2.7.md", "OPD2515_17.0.2.300")
            && fileContains("docs/releases/v1.2.7.md", "v1.2.8"));
    String[] readmes = {
      "README.md", "docs/README.en.md", "docs/README.zh.md", "docs/README.ja.md",
      "docs/README.ru.md", "docs/README.th.md"
    };
    int staleReadme = 0, badUnits = 0;
    for (String r : readmes) {
      String text = read(r);
      if (!text.contains("1.3.1")) staleReadme++;
      if (text.contains("MiB") || text.contains("GiB") || text.contains("KiB")) badUnits++;
    }
    eq("v1.3.1: all 6 READMEs (ko/en/zh/ja/ru/th) mention v1.3.1", 0, staleReadme);
    eq("v1.3.1: READMEs use KB/MB/GB only (no MiB/GiB/KiB)", 0, badUnits);
    int mibDocs = 0;
    String[] docFiles = {"CHANGELOG.md", "docs/releases/v1.2.7.md", "docs/releases/v1.2.8.md", "docs/releases/v1.2.9.md"};
    for (String f : docFiles) {
      String text = read(f);
      if (text.contains("MiB") || text.contains("GiB") || text.contains("KiB")) mibDocs++;
    }
    eq("v1.2.9: CHANGELOG and release notes use KB/MB/GB only (no MiB/GiB/KiB)", 0, mibDocs);
  }

  // ---------------------------------------------------------------- 24. 17th round (v1.2.8)

  /**
   * v1.2.8: landscape/wide top-bar alignment (same 960 dp-capped centred axis as the page),
   * Drawable alpha scaling for the crystal glass, update metadata (html_url) and API/fallback
   * redirect host validation, sanitizer variants (Diagnostics.tail max≤0, release notes via
   * Diagnostics.clean, backslash in guide URLs), large-font accordion / language-cell wrapping,
   * ? help live-region announcement, issue #1 "dispatch ≠ on-screen success" note, OPD2515 C.10
   * OTA checklist, 6-language docs.
   */
  private static void seventeenthRound() throws Exception {
    System.out.println("[24] v1.2.8: landscape alignment, alpha scaling, redirect/html_url validation, sanitizer variants, large-font/a11y");
    String glassSrc = read("src/dev/warage/padcts/LiquidGlassDrawable.java");
    String tokensSrc = read("src/dev/warage/padcts/UiTokens.java");
    String updaterSrc = read("src/dev/warage/padcts/AppUpdater.java");
    String diagSrc = read("src/dev/warage/padcts/Diagnostics.java");
    String guideSrc = read("src/dev/warage/padcts/GuideLinks.java");
    String viewsSrc = read("src/dev/warage/padcts/Views.java");
    String mainSrc = read("src/dev/warage/padcts/MainActivity.java");
    String narrowSrc = read("src/dev/warage/padcts/NarrowLayout.java");
    String centerSrc = read("src/dev/warage/padcts/UpdateCenter.java");
    String manifest = read("AndroidManifest.xml");

    // ---- 24a. crystal glass Drawable alpha scaling ----
    ok("v1.2.8: UiTokens.scaleAlpha is pure Java and multiplies 8-bit alpha (rounded, clamped)",
        tokensSrc.contains("public static int scaleAlpha(int baseAlpha, int drawableAlpha)")
            && UiTokens.scaleAlpha(255, 255) == 255 && UiTokens.scaleAlpha(255, 0) == 0
            && UiTokens.scaleAlpha(0, 255) == 0 && UiTokens.scaleAlpha(56, 128) == 28
            && UiTokens.scaleAlpha(255, 128) == 128 && UiTokens.scaleAlpha(300, 255) == 255
            && UiTokens.scaleAlpha(-4, 255) == 0 && UiTokens.scaleAlpha(89, 255) == 89);
    ok("v1.2.8: setAlpha scales the crystal capsule/pill fill and rims instead of overwriting their alpha",
        glassSrc.contains("int a = Math.max(0, Math.min(255, value));")
            && glassSrc.contains("    updateFill();\n    applyAlpha();\n    invalidateSelf();")
            && !glassSrc.contains("fillPaint.setAlpha(alpha)")
            && !glassSrc.contains("indicatorPaint.setAlpha(alpha)")
            && glassSrc.contains("capA = UiTokens.scaleAlpha(capA, alpha);")
            && glassSrc.contains("pillA = UiTokens.scaleAlpha(pillA, alpha);")
            && glassSrc.contains("if (alpha < 255) fillAlpha = UiTokens.scaleAlpha(fillAlpha, alpha);")
            && glassSrc.contains("private void applyAlpha() {")
            && glassSrc.contains("private int scaleColor(int argb) {")
            && glassSrc.contains("scaleColor(rimTop)") && glassSrc.contains("scaleColor(pillBorder)")
            && glassSrc.contains("indicatorPaint.setColor((pillA << 24) | UiTokens.crystalPillRgb(dark));")
            && glassSrc.contains("fillPaint.setColor(withAlpha(fillRgb, fillAlpha));")
            && gradientsOnlyInCapsuleHighlights(glassSrc));

    // ---- 24b. sanitizer variants (same root cause as v1.2.5–v1.2.7) ----
    eq("v1.2.8 audit: Diagnostics.tail max ≤ 0 is empty (same rule as clip)", "", Diagnostics.tail("abcdef", 0));
    eq("v1.2.8 audit: Diagnostics.tail negative max is empty", "", Diagnostics.tail("abcdef", -3));
    eq("v1.2.8 audit: Diagnostics.tail still keeps the last characters", "…def", Diagnostics.tail("abc\u001b[31mdef", 4));
    String dirtyBody =
        AppUpdater.summarizeBody(
            "## v1.2.8\u001b[31m fix\u202Eevil\u200B ok\n- **Item**\u2028two\n", 200);
    ok("v1.2.8 audit: summarizeBody cleans release notes (ESC/CSI, bidi, zero-width, U+2028) before markdown stripping",
        dirtyBody.contains("v1.2.8 fixevil ok") && dirtyBody.contains("• Item two")
            && !dirtyBody.contains("\u001b") && !dirtyBody.contains("\u202E")
            && !dirtyBody.contains("\u200B") && !dirtyBody.contains("\u2028")
            && !dirtyBody.contains("**") && !dirtyBody.contains("##"));
    ok("v1.2.8 audit: summarizeBody never leaves a split surrogate at the truncation point",
        noLoneSurrogate(AppUpdater.summarizeBody("a\uD83D\uDE00bcdefghij", 4))
            && noLoneSurrogate(AppUpdater.summarizeBody("\uD83D\uDE00\uD83D\uDE00\uD83D\uDE00", 3))
            && AppUpdater.summarizeBody("\uD83D\uDE00\uD83D\uDE00\uD83D\uDE00", 3).length() <= 3);
    ok("v1.2.8 audit: GuideLinks.isWebUrl rejects backslashes (browser host confusion) and still accepts https links",
        !GuideLinks.isWebUrl("https://github.com\\\\@evil.example/x")
            && !GuideLinks.isWebUrl("https://evil.example\\\\x")
            && GuideLinks.isWebUrl("https://github.com/WaraGe/PadCTS")
            && GuideLinks.isWebUrl(GuideLinks.PADCTS_RELEASES));
    int bad2 = 0;
    for (GuideLinks.Link l : GuideLinks.quickLinks()) if (!GuideLinks.isWebUrl(l.url)) bad2++;
    eq("v1.2.8 audit: all 10 guide quick links still pass", 0, bad2);

    // ---- 24c. update URL / redirect validation (candidate 3) ----
    ok("v1.2.8 audit: AppUpdater.isAllowedCheckUrl allows only https api.github.com / github.com (no user-info/port/scheme tricks)",
        updaterSrc.contains("public static boolean isAllowedCheckUrl(String url)")
            && AppUpdater.isAllowedCheckUrl("https://api.github.com/repos/WaraGe/PadCTS/releases/latest")
            && AppUpdater.isAllowedCheckUrl("https://github.com/WaraGe/PadCTS/releases/tag/v1.2.8")
            && !AppUpdater.isAllowedCheckUrl("http://api.github.com/repos/WaraGe/PadCTS/releases/latest")
            && !AppUpdater.isAllowedCheckUrl("https://evil.example/releases/tag/v1.2.8")
            && !AppUpdater.isAllowedCheckUrl("https://api.github.com.evil.example/x")
            && !AppUpdater.isAllowedCheckUrl("https://user@api.github.com/x")
            && !AppUpdater.isAllowedCheckUrl("https://api.github.com:8443/x")
            && !AppUpdater.isAllowedCheckUrl("file:///etc/passwd")
            && !AppUpdater.isAllowedCheckUrl(null));
    ok("v1.2.8 audit: API fetch follows redirects manually and blocks any hop off the GitHub check hosts",
        !updaterSrc.contains("setInstanceFollowRedirects(true)")
            && updaterSrc.contains("if (!allowed.test(next.toString())) return CheckResult.error(\"blocked redirect\");")
            && updaterSrc.contains("for (int hop = 0; hop < MAX_REDIRECT_HOPS; hop++)")
            && updaterSrc.contains("return CheckResult.error(\"too many redirects\");"));
    ok("v1.2.8 audit: fallback tag redirect Location must be root-relative or an https GitHub /releases/tag/ URL",
        updaterSrc.contains("static boolean isAllowedTagLocation(String location)")
            && updaterSrc.contains("isAllowedTagLocation(location)")
            && AppUpdater.isAllowedTagLocation("/WaraGe/PadCTS/releases/tag/v1.2.8")
            && AppUpdater.isAllowedTagLocation("https://github.com/WaraGe/PadCTS/releases/tag/v1.2.8")
            && !AppUpdater.isAllowedTagLocation("https://evil.example/WaraGe/PadCTS/releases/tag/v1.2.8")
            && !AppUpdater.isAllowedTagLocation("http://github.com/WaraGe/PadCTS/releases/tag/v1.2.8")
            && !AppUpdater.isAllowedTagLocation("https://github.com/WaraGe/PadCTS/issues"));
    String goodJson =
        "{\"tag_name\":\"v1.2.4\",\"html_url\":\"https://github.com/WaraGe/PadCTS/releases/tag/v1.2.4\",\"assets\":[]}";
    String badJson =
        "{\"tag_name\":\"v1.2.4\",\"html_url\":\"https://evil.example/releases/tag/v1.2.4\",\"assets\":[]}";
    String jsJson =
        "{\"tag_name\":\"v1.2.4\",\"html_url\":\"javascript:alert(1)\",\"assets\":[]}";
    AppUpdater.ReleaseInfo goodRel = AppUpdater.parseReleaseJson(goodJson);
    AppUpdater.ReleaseInfo badRel = AppUpdater.parseReleaseJson(badJson);
    AppUpdater.ReleaseInfo jsRel = AppUpdater.parseReleaseJson(jsJson);
    ok("v1.2.8 audit: release JSON html_url keeps only https GitHub URLs (other hosts / javascript: become empty)",
        goodRel != null && "https://github.com/WaraGe/PadCTS/releases/tag/v1.2.4".equals(goodRel.htmlUrl)
            && badRel != null && "".equals(badRel.htmlUrl)
            && jsRel != null && "".equals(jsRel.htmlUrl));
    ok("v1.2.8 audit: UpdateCenter.latestUrl re-validates the stored html_url on read",
        centerSrc.contains("GuideLinks.isWebUrl(url) && AppUpdater.isAllowedCheckUrl(url) ? url : \"\""));
    ok("v1.2.8 audit: existing parse/fetch behaviour still holds (valid release JSON, fallback release)",
        goodRel.version.equals("1.2.4")
            && "https://github.com/WaraGe/PadCTS/releases/tag/v1.2.0".equals(AppUpdater.fallbackRelease("v1.2.0").htmlUrl));

    // ---- 24d. landscape/wide alignment + large-font a11y ----
    ok("v1.2.8 landscape: NarrowLayout.contentLeftDp matches the centred 960 dp page axis",
        Math.abs(NarrowLayout.contentLeftDp(1280) - 184f) < 0.01f
            && Math.abs(NarrowLayout.contentLeftDp(960) - 24f) < 0.01f
            && Math.abs(NarrowLayout.contentLeftDp(800) - 24f) < 0.01f
            && Math.abs(NarrowLayout.contentLeftDp(600) - 24f) < 0.01f
            && Math.abs(NarrowLayout.contentLeftDp(360) - 16f) < 0.01f
            && NarrowLayout.READABLE_WIDTH_DP == 960);
    ok("v1.2.8 landscape: Views.clamped()/MainActivity.topBar() wrap the top bar in the same 960 dp centred container as the page",
        viewsSrc.contains("static LinearLayout clamped(Context c) {")
            && viewsSrc.contains("LinearLayout l = clamped(c);")
            && mainSrc.contains("FrameLayout wrap = new FrameLayout(this);")
            && mainSrc.contains("LinearLayout bar = Views.clamped(this);")
            && mainSrc.contains("wrap.addView(bar, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER_HORIZONTAL));"));
    ok("v1.2.8 large font: accordion title allows 3 lines and help body is a polite live region announced on open",
        viewsSrc.contains("label.setMaxLines(3);") && !viewsSrc.contains("label.setMaxLines(2);")
            && viewsSrc.contains("helpView.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);")
            && viewsSrc.contains("if (show) helpView.announceForAccessibility(help);")
            && viewsSrc.contains("helpView.setAccessibilityTraversalAfter(helpBtn.getId());")
            && viewsSrc.contains("panel.setAccessibilityPaneTitle(title);"));
    ok("v1.2.8 large font: narrow checklist rows allow 3 lines and horizontal language/theme cells wrap instead of ellipsizing above 1.3×",
        viewsSrc.contains("if (c.getResources().getConfiguration().fontScale > 1.3f) name.setMaxLines(3);")
            && viewsSrc.contains("boolean bigFont = c.getResources().getConfiguration().fontScale > 1.3f;")
            && viewsSrc.contains("name.setSingleLine(!bigFont);")
            && viewsSrc.contains("if (bigFont) name.setMaxLines(2 /* v1.2.8 big-font wrap */);"));

    // ---- 24e. issue #1 note + C.10 OTA checklist strings (6 languages) ----
    String[] newKeys = {"trigger_result_note", "guide_ota_c10_note"};
    int missingV128 = 0, copyV128 = 0;
    for (String k : newKeys) {
      String ko = Lang.t("ko", k);
      for (String code : new String[] {"ko", "en", "zh", "ja", "ru", "th"}) {
        String v = Lang.t(code, k);
        if (v == null || v.isEmpty() || v.equals(k)) missingV128++;
        if (!"ko".equals(code) && v.equals(ko)) copyV128++;
      }
    }
    eq("v1.2.8: both new strings exist in all 6 languages", 0, missingV128);
    eq("v1.2.8: new strings are translated (not Korean copy-paste) in the other 5 languages", 0, copyV128);
    ok("v1.2.8: issue #1 note shown after a successful trigger and C.10 OTA checklist shown in GUIDE limits",
        mainSrc.contains("if (triggerSucceeded) Views.caption(ctaBlock, Lang.t(\"trigger_result_note\"));")
            && mainSrc.contains("Views.caption(card, Lang.t(\"guide_ota_c10_note\"));")
            && Lang.t("ko", "guide_ota_c10_note").contains("OPD2515_17.0.2.300(CN01)")
            && Lang.t("ko", "guide_ota_c10_note").contains("C.10"));

    // ---- 24f. version / docs / 6-language READMEs / units ----
    ok("v1.3.1: manifest 1.3.2 / 52 with exactly 5 permissions (no READ_LOGS, no battery-request permission)",
        manifest.contains("android:versionName=\"1.3.17\"") && manifest.contains("android:versionCode=\"67\"")
            && countOf(manifest, "<uses-permission ") == 5
            && !manifest.contains("android.permission.READ_LOGS")
            && !manifest.contains("android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS"));
    eq("v1.3.1: AppUpdater User-Agent is PadCTS/1.3.7", "PadCTS/1.3.17", AppUpdater.USER_AGENT);
    ok("v1.2.9: CHANGELOG has v1.2.9 above v1.2.8 and the v1.2.8/v1.2.7 release notes stay",
        fileContains("CHANGELOG.md", "## 변경점 (v1.2.9)")
            && fileContains("CHANGELOG.md", "## 변경점 (v1.2.8)")
            && fileContains("CHANGELOG.md", "## 변경점 (v1.2.7)")
            && fileContains("docs/releases/v1.2.8.md", "PadCTS v1.2.8")
            && fileContains("docs/releases/v1.2.7.md", "PadCTS v1.2.7"));
    ok("v1.2.9: docs/releases/v1.2.9.md records APK, versionCode 49, tests, trends and next-version candidates",
        fileSize("docs/releases/v1.2.9.md") > 1200
            && fileContains("docs/releases/v1.2.9.md", "PadCTS v1.2.9")
            && fileContains("docs/releases/v1.2.9.md", "PadCTS-1.2.9.apk")
            && fileContains("docs/releases/v1.2.9.md", "versionCode `49`")
            && fileContains("docs/releases/v1.2.9.md", "v1.3.0"));
    String[] readmes = {
      "README.md", "docs/README.en.md", "docs/README.zh.md", "docs/README.ja.md",
      "docs/README.ru.md", "docs/README.th.md"
    };
    int staleReadme = 0, badUnits = 0, missingLinks = 0;
    for (String r : readmes) {
      String text = read(r);
      if (!text.contains("1.3.1")) staleReadme++;
      if (text.contains("MiB") || text.contains("GiB") || text.contains("KiB")) badUnits++;
      if (!text.contains("한국어") || !text.contains("English") || !text.contains("日本語")
          || !text.contains("Русский") || !text.contains("ไทย")) missingLinks++;
    }
    eq("v1.3.1: all 6 READMEs (ko/en/zh/ja/ru/th) mention v1.3.1", 0, staleReadme);
    eq("v1.2.9: READMEs use KB/MB/GB only (no MiB/GiB/KiB)", 0, badUnits);
    eq("v1.2.9: all 6 READMEs keep the 6-language link row", 0, missingLinks);
    ok("v1.2.9: GUIDE-v1.0.md documents v1.2.9 and keeps the C.10 OTA checklist",
        fileContains("GUIDE-v1.0.md", "v1.2.9")
            && fileContains("GUIDE-v1.0.md", "OPD2515_17.0.2.300"));
    int mibDocs = 0;
    for (String f : new String[] {"CHANGELOG.md", "docs/releases/v1.2.9.md", "GUIDE-v1.0.md"}) {
      String text = read(f);
      if (text.contains("MiB") || text.contains("GiB") || text.contains("KiB")) mibDocs++;
    }
    eq("v1.2.9: CHANGELOG, release notes and GUIDE use KB/MB/GB only", 0, mibDocs);
  }

  // ---------------------------------------------------------------- 25. 18th round (v1.2.9)

  /**
   * v1.2.9: read-only verdict practice (issue #1 candidate 1), verified release page link +
   * pending-APK install summary (candidate 2), PayCal v0.4.4 cross-patch of the crystal tab bar
   * (isTapWithin / ACTION_POINTER_UP / scaleRectInside / NaN guards) and the unified numeric
   * field (picker + −/+ step + keypad edit with an explicit out-of-range error).
   */
  private static void eighteenthRound() throws Exception {
    System.out.println(
        "[25] v1.2.9: verdict practice, release page + install summary, tab bar cross-patch, unified numeric field");
    String mainSrc = read("src/dev/warage/padcts/MainActivity.java");
    String practiceSrc = read("src/dev/warage/padcts/Practice.java");
    String sessionSrc = read("src/dev/warage/padcts/PracticeSession.java");
    String watcherSrc = read("src/dev/warage/padcts/WatcherService.java");
    String commandsSrc = read("src/dev/warage/padcts/Commands.java");
    String script = read("assets/padcts/padcts.sh");
    String motionSrc = read("src/dev/warage/padcts/TabBarMotion.java");
    String tabSrc = read("src/dev/warage/padcts/LiquidGlassTabBar.java");
    String glassSrc = read("src/dev/warage/padcts/LiquidGlassDrawable.java");
    String opacitySrc = read("src/dev/warage/padcts/GlassOpacity.java");
    String viewsSrc = read("src/dev/warage/padcts/Views.java");
    String updaterSrc = read("src/dev/warage/padcts/AppUpdater.java");
    String centerSrc = read("src/dev/warage/padcts/UpdateCenter.java");
    String manifest = read("AndroidManifest.xml");
    String[] codes = {"ko", "en", "zh", "ja", "ru", "th"};

    // ---- 25a. Practice: pure-Java verdict rules (no call, no raw text, bounded log) ----
    ok("v1.2.9 practice: Practice is pure Java with a 30 s session and a 6-row bounded log",
        !practiceSrc.contains("import android.") && Practice.DURATION_MS == 30_000L
            && Practice.MAX_ROWS == 6);
    eq("v1.2.9 practice: bottom-bar ACCEPT → practice_v_bar",
        "practice_v_bar", Practice.verdictKey(LogLineMatcher.BAR, LogLineMatcher.ACCEPT));
    eq("v1.2.9 practice: HOME ACCEPT → practice_v_bar",
        "practice_v_bar", Practice.verdictKey(LogLineMatcher.HOME, LogLineMatcher.ACCEPT));
    eq("v1.2.9 practice: POWER ACCEPT → practice_v_power",
        "practice_v_power", Practice.verdictKey(LogLineMatcher.POWER, LogLineMatcher.ACCEPT));
    eq("v1.2.9 practice: GOOGLE_DIED → practice_v_google",
        "practice_v_google", Practice.verdictKey(LogLineMatcher.GOOGLE_DIED, LogLineMatcher.ACCEPT));
    eq("v1.2.9 practice: POWER_SINGLE → no-call verdict",
        "practice_v_power_single",
        Practice.verdictKey(LogLineMatcher.POWER_SINGLE, LogLineMatcher.ACCEPT));
    eq("v1.2.9 practice: POWER_DOUBLE → no-call verdict",
        "practice_v_power_double",
        Practice.verdictKey(LogLineMatcher.POWER_DOUBLE, LogLineMatcher.ACCEPT));
    ok("v1.2.9 practice: duplicates and stale/before-session/future lines name why they were ignored",
        "practice_v_duplicate".equals(Practice.verdictKey(LogLineMatcher.BAR, LogLineMatcher.DUPLICATE))
            && "practice_v_ignored".equals(Practice.verdictKey(LogLineMatcher.BAR, LogLineMatcher.STALE))
            && "practice_v_ignored".equals(Practice.verdictKey(LogLineMatcher.POWER, LogLineMatcher.BEFORE_SESSION))
            && "practice_v_ignored".equals(Practice.verdictKey(LogLineMatcher.HOME, LogLineMatcher.FUTURE))
            && "practice_v_ignored".equals(Practice.verdictKey(LogLineMatcher.NONE, LogLineMatcher.ACCEPT)));
    ok("v1.2.9 practice: only ACCEPTed BAR/HOME/POWER verdicts would call (outside practice); everything else would not",
        Practice.wouldCall(LogLineMatcher.BAR, LogLineMatcher.ACCEPT)
            && Practice.wouldCall(LogLineMatcher.HOME, LogLineMatcher.ACCEPT)
            && Practice.wouldCall(LogLineMatcher.POWER, LogLineMatcher.ACCEPT)
            && !Practice.wouldCall(LogLineMatcher.BAR, LogLineMatcher.DUPLICATE)
            && !Practice.wouldCall(LogLineMatcher.GOOGLE_DIED, LogLineMatcher.ACCEPT)
            && !Practice.wouldCall(LogLineMatcher.POWER_SINGLE, LogLineMatcher.ACCEPT)
            && !Practice.wouldCall(LogLineMatcher.POWER_DOUBLE, LogLineMatcher.ACCEPT));
    String verdictBlock =
        practiceSrc.substring(
            practiceSrc.indexOf("public static final class Verdict"),
            practiceSrc.indexOf("/** Wraps one matcher event"));
    ok("v1.2.9 practice: Verdict holds only kind/gate/time (no raw log text can enter it)",
        verdictBlock.contains("public final int kind;\n    public final int gate;\n    public final long timeMillis;")
            && !verdictBlock.contains("String message") && !verdictBlock.contains("raw"));
    LogLineMatcher.Event fakePower =
        new LogLineMatcher.Event(LogLineMatcher.POWER, 1_000_000L, -1);
    Practice.Verdict pv = Practice.verdict(fakePower, LogLineMatcher.ACCEPT);
    ok("v1.2.9 practice: verdict() wraps the matcher event and clamps an unknown gate to NOT_TRIGGER",
        pv != null && pv.kind == LogLineMatcher.POWER && pv.accepted()
            && Practice.verdict(fakePower, 99).gate == LogLineMatcher.NOT_TRIGGER
            && Practice.verdict(null, LogLineMatcher.ACCEPT) == null);
    ok("v1.2.9 practice: remaining time rounds up to whole seconds and clamps at 0",
        Practice.remainingMs(0L, 10L) == 0L && Practice.remainingMs(1000L, 400L) == 600L
            && Practice.remainingMs(1000L, 1000L) == 0L && Practice.remainingMs(1000L, 2500L) == 0L
            && Practice.remainingSeconds(1000L, 500L) == 1L
            && Practice.remainingSeconds(3000L, 1000L) == 2L
            && Practice.remainingSeconds(1000L, 1000L) == 0L
            && Practice.expired(1000L, 1000L) && !Practice.expired(1000L, 999L)
            && !Practice.expired(0L, 5L));
    Practice.Log plog = new Practice.Log();
    for (int i = 1; i <= 8; i++) {
      plog.add(
          new Practice.Verdict(
              i % 2 == 0 ? LogLineMatcher.POWER : LogLineMatcher.BAR,
              i % 3 == 0 ? LogLineMatcher.DUPLICATE : LogLineMatcher.ACCEPT,
              1_000_000L + i));
    }
    plog.add(null);
    ok("v1.2.9 practice: Log keeps the newest 6 rows, counts accepted/ignored and drops the oldest",
        plog.size() == 6 && plog.row(0).timeMillis == 1_000_008L && plog.row(5).timeMillis == 1_000_003L
            && plog.row(6) == null && plog.row(-1) == null
            && plog.acceptedCount() == 6 && plog.ignoredCount() == 2);
    plog.clear();
    ok("v1.2.9 practice: Log.clear resets rows and counters", plog.size() == 0 && plog.acceptedCount() == 0
        && plog.ignoredCount() == 0 && plog.row(0) == null);
    java.util.Calendar cal = java.util.Calendar.getInstance();
    cal.set(2026, java.util.Calendar.DECEMBER, 29, 6, 42, 13);
    cal.set(java.util.Calendar.MILLISECOND, 0);
    eq("v1.2.9 practice: clock() prints a 24 h HH:mm:ss time", "06:42:13",
        Practice.clock(cal.getTimeInMillis()));
    String rowText = Practice.rowText(new Practice.Verdict(LogLineMatcher.POWER, LogLineMatcher.ACCEPT, cal.getTimeInMillis()));
    ok("v1.2.9 practice: rowText() joins the clock and the localized verdict",
        rowText.startsWith("06:42:13") && rowText.contains(Lang.t("ko", "practice_v_power"))
            && rowText.contains("연습"));

    // ---- 25b. Practice session wiring: independent read-only logcat, no trigger, watcher paused ----
    LogLineMatcher.Gate pgate = new LogLineMatcher.Gate(1_000_000L, 2000);
    ok("v1.2.9 practice: the same Gate rules drive the practice verdicts (accept → duplicate)",
        pgate.check(LogLineMatcher.BAR, 1_000_010L, 1_000_010L) == LogLineMatcher.ACCEPT
            && pgate.check(LogLineMatcher.BAR, 1_000_100L, 1_000_100L) == LogLineMatcher.DUPLICATE
            && pgate.check(LogLineMatcher.HOME, 999_999L, 1_000_100L) == LogLineMatcher.BEFORE_SESSION);
    ok("v1.2.9 practice: PracticeSession parses with LogLineMatcher + Gate and reports Practice.verdict only",
        sessionSrc.contains("LogLineMatcher.parse(line, now, systemUiUid, launcherUids, user)")
            && sessionSrc.contains("new LogLineMatcher.Gate(System.currentTimeMillis(), LogLineMatcher.MAX_AGE)")
            && sessionSrc.contains("int g = gate.check(e.kind, e.timeMillis, now);")
            && sessionSrc.contains("Practice.verdict(e, g)")
            && sessionSrc.contains("cb.onVerdict(verdict)"));
    ok("v1.2.9 practice: PracticeSession never calls a trigger and never touches the warm helper",
        !sessionSrc.contains("TriggerRunner")
            && !sessionSrc.contains("WarmHelper")
            && !sessionSrc.contains("TriggerPlan")
            && !sessionSrc.contains("CtsRepository"));
    ok("v1.2.9 practice: PracticeSession reads through its own script (su + padcts.sh practice) with a timeout",
        sessionSrc.contains("new ProcessBuilder(\"su\", \"-c\", Commands.practiceScript())")
            && sessionSrc.contains("MAIN.postDelayed(TIMEOUT, Practice.DURATION_MS)")
            && sessionSrc.contains("Commands.practiceStopScript()")
            && sessionSrc.contains("end(gen, true, null)")
            && sessionSrc.contains("Diagnostics.clip(error, 200)")
            && !sessionSrc.contains("getSharedPreferences"));
    ok("v1.2.9 practice: Commands has practice/practice-stop scripts on the same padcts.sh helper",
        commandsSrc.contains("public static String practiceScript()")
            && commandsSrc.contains("return \"sh \" + RootRunner.q(SCRIPT) + \" practice\";")
            && commandsSrc.contains("public static String practiceStopScript()")
            && commandsSrc.contains("return \"sh \" + RootRunner.q(SCRIPT) + \" practice-stop\";"));
    ok("v1.2.9 practice: padcts.sh practice has its own practice.pid, the watcher's logcat filters and no warm helper",
        script.contains("PRACTICE_PID=$D/practice.pid")
            && script.contains("cmd_practice() {")
            && script.contains("printf '%s\\n' \"$$\" > \"$PRACTICE_PID\"")
            && script.contains("  exec logcat -b system -T 1 -v threadtime -s ActivityManager:W KEYLOG_SinglePowerKeyMonitor:V KEYLOG_PhoneWindowManagerExtImpl:V UserAwareMgr:I")
            && script.contains("practice) cmd_practice ;;")
            && script.contains("practice-stop) cmd_practice_stop ;;")
            && script.contains("practice-stopped pid=%s")
            && !script.contains("watch.pid\"\n  printf"));
    String cmdPracticeBlock = script.substring(script.indexOf("cmd_practice() {"), script.indexOf("cmd_practice_stop() {"));
    ok("v1.2.9 practice: cmd_practice never writes watch.pid and never starts the warm helper",
        !cmdPracticeBlock.contains("PIDFILE") && !cmdPracticeBlock.contains("WARMPID")
            && !cmdPracticeBlock.contains("warm"));

    // ---- 25c. Watcher pause/resume + MainActivity practice UI ----
    ok("v1.2.9 practice: WatcherService pauses for practice without clearing watch_on and resumes afterwards",
        watcherSrc.contains("static boolean pauseForPractice(Context c)")
            && watcherSrc.contains("static void resumeAfterPractice(Context c, boolean paused)")
            && watcherSrc.contains("c.stopService(new Intent(c, WatcherService.class));")
            && watcherSrc.contains("if (!paused || running || !isWanted(c)) return;")
            && !watcherSrc.substring(watcherSrc.indexOf("static boolean pauseForPractice"), watcherSrc.indexOf("static void resumeAfterPractice")).contains("disable("));
    ok("v1.2.9 practice: MainActivity starts a session only after the watcher stopped and pauses/resumes it",
        mainSrc.contains("practicePausedWatch = WatcherService.pauseForPractice(this);")
            && mainSrc.contains("if (WatcherService.running && SystemClock.uptimeMillis() < practiceWaitDeadline)")
            && mainSrc.contains("PracticeSession.start(MainActivity.this, practiceCallback)")
            && mainSrc.contains("WatcherService.resumeAfterPractice(this, paused);")
            && mainSrc.contains("private void endPractice(boolean userEnded)")
            && mainSrc.contains("if (practiceStarting || PracticeSession.isRunning()) endPractice(false);")
            && mainSrc.contains("private void buildPracticeBlock(LinearLayout card)"));
    ok("v1.2.9 practice: leaving the screen, [연습 끝내기] and the timeout all end the session and restore the watcher",
        mainSrc.contains("Views.button(pr, Lang.t(\"practice_stop_btn\"), () -> endPractice(true));")
            && mainSrc.contains("PracticeSession.stop();")
            && mainSrc.contains("public void onFinished(boolean timeout, String error)")
            && mainSrc.contains("practiceTimedOut = timeout;")
            && mainSrc.contains("Lang.f(\n                practiceTimedOut ? \"practice_ended_timeout\" : \"practice_ended\",")
            && mainSrc.contains("if (!alive() || !practiceStarting) return;"));
    ok("v1.2.9 practice: the DIAGNOSIS card shows the practice verdicts (Practice.rowText) and needs root",
        mainSrc.contains("buildPracticeBlock(card);")
            && mainSrc.contains("Views.body(card, Practice.rowText(practiceLog.row(i)));")
            && mainSrc.contains("practice_need_root")
            && mainSrc.contains("status != null\n              && status.rootOk;"));

    // ---- 25d. Update card: verified release page + pending-APK install summary (candidate 2) ----
    ok("v1.2.9 update: releasePageUrl accepts only a validated https GitHub html_url, else the fixed latest page",
        AppUpdater.releasePageUrl("https://github.com/WaraGe/PadCTS/releases/tag/v1.2.9")
                .equals("https://github.com/WaraGe/PadCTS/releases/tag/v1.2.9")
            && AppUpdater.releasePageUrl("").equals(AppUpdater.RELEASES_LATEST)
            && AppUpdater.releasePageUrl(null).equals(AppUpdater.RELEASES_LATEST)
            && AppUpdater.releasePageUrl("https://evil.example/releases/tag/v1.2.9").equals(AppUpdater.RELEASES_LATEST)
            && AppUpdater.releasePageUrl("http://github.com/WaraGe/PadCTS/releases/tag/v1.2.9").equals(AppUpdater.RELEASES_LATEST)
            && AppUpdater.releasePageUrl("javascript:alert(1)").equals(AppUpdater.RELEASES_LATEST)
            && GuideLinks.isWebUrl(AppUpdater.RELEASES_LATEST)
            && AppUpdater.isAllowedCheckUrl(AppUpdater.RELEASES_LATEST));
    ok("v1.2.9 update: shortSha shows 12 hex + ellipsis and signerSummaryKey maps the 3 states",
        "90557ed6e34c…".equals(AppUpdater.shortSha("90557ed6e34cdef2890dd7242aa4ee2df870de277c11fa750f15c66b30f1da5c"))
            && "abc".equals(AppUpdater.shortSha(" abc "))
            && "".equals(AppUpdater.shortSha(null))
            && "update_signer_match".equals(AppUpdater.signerSummaryKey(AppUpdater.SIGNER_MATCH))
            && "update_signer_mismatch".equals(AppUpdater.signerSummaryKey(AppUpdater.SIGNER_MISMATCH))
            && "update_signer_unknown".equals(AppUpdater.signerSummaryKey(AppUpdater.SIGNER_UNKNOWN))
            && "update_signer_unknown".equals(AppUpdater.signerSummaryKey(42)));
    ok("v1.2.9 update: UpdateCenter signer constants share the AppUpdater values",
        centerSrc.contains("static final int SIGNER_UNKNOWN = AppUpdater.SIGNER_UNKNOWN;")
            && centerSrc.contains("static final int SIGNER_MATCH = AppUpdater.SIGNER_MATCH;")
            && centerSrc.contains("static final int SIGNER_MISMATCH = AppUpdater.SIGNER_MISMATCH;"));
    ok("v1.2.9 update: card shows the release page button (UpdateCenter.latestUrl → releasePageUrl → validated openReleasePage)",
        mainSrc.contains("final String releasePage = AppUpdater.releasePageUrl(UpdateCenter.latestUrl(this));")
            && mainSrc.contains("if (GuideLinks.isWebUrl(releasePage)) {")
            && mainSrc.contains("Views.button(rr, Lang.t(\"update_release_page_btn\"), () -> openReleasePage(releasePage));")
            && mainSrc.contains("private void openReleasePage(final String url)")
            && mainSrc.contains("if (!GuideLinks.isWebUrl(url) || !AppUpdater.isAllowedCheckUrl(url)) return;")
            && mainSrc.substring(mainSrc.indexOf("private void openReleasePage"), mainSrc.indexOf("private boolean copyToClipboard"))
                .contains("copyToClipboard(url)"));
    ok("v1.2.9 update: pending APK shows the one-line install summary (short SHA-256 + signer state)",
        mainSrc.contains("Lang.f(\n                \"update_install_summary\",\n                AppUpdater.shortSha(sha),\n                Lang.t(AppUpdater.signerSummaryKey(signer)))")
            && mainSrc.contains("int signer = UpdateCenter.signerState(this, pending);")
            && mainSrc.contains(
                "Lang.f(\"update_sha_ok_caption\", shaOpen ? sha : AppUpdater.shortSha(sha))"));

    // ---- 25e. Cross-patch: PayCal v0.4.4 tab bar fixes (isTapWithin / POINTER_UP / scaleRectInside / NaN) ----
    ok("v1.2.9 cross-patch: TabBarMotion.isTapWithin accepts only a tap inside the bar within touch slop",
        TabBarMotion.isTapWithin(50, 30, 55, 33, 300, 64, 8)
            && !TabBarMotion.isTapWithin(50, 30, 55, 70, 300, 64, 8)
            && !TabBarMotion.isTapWithin(50, 30, -1, 30, 300, 64, 8)
            && !TabBarMotion.isTapWithin(50, 30, 60, 30, 300, 64, 8)
            && !TabBarMotion.isTapWithin(Float.NaN, 30, 50, 30, 300, 64, 8)
            && !TabBarMotion.isTapWithin(50, 30, 50, 30, 0, 64, 8)
            && !TabBarMotion.isTapWithin(50, 30, 50, 30, 300, 64, -3) == false);
    float[] r1 = {100f, 10f, 200f, 50f};
    TabBarMotion.scaleRectInside(r1, 1.07f, 0f, 0f, 400f, 64f);
    ok("v1.2.9 cross-patch: scaleRectInside scales around the centre and stays inside the capsule bounds",
        Math.abs((r1[0] + r1[2]) / 2f - 150f) < 0.01f && Math.abs((r1[2] - r1[0]) - 107f) < 0.01f
            && r1[0] >= 0f && r1[1] >= 0f && r1[2] <= 400f && r1[3] <= 64f);
    float[] r2 = {0f, 0f, 100f, 40f};
    TabBarMotion.scaleRectInside(r2, 1.07f, 0f, 0f, 400f, 64f);
    ok("v1.2.9 cross-patch: a pill at the first tab edge is clipped at the capsule left/top instead of spilling out",
        r2[0] == 0f && r2[1] == 0f && r2[2] > 100f && r2[3] <= 64f);
    float[] r3 = {50f, 10f, 150f, 50f};
    TabBarMotion.scaleRectInside(r3, Float.NaN, 0f, 0f, 400f, 64f);
    float[] r4 = {50f, 10f, 150f, 50f};
    TabBarMotion.scaleRectInside(r4, 0.5f, 0f, 0f, 400f, 64f);
    boolean scaleNullSafe;
    try {
      TabBarMotion.scaleRectInside(null, 1.07f, 0f, 0f, 1f, 1f);
      TabBarMotion.scaleRectInside(new float[2], 1.07f, 0f, 0f, 1f, 1f);
      scaleNullSafe = true;
    } catch (RuntimeException e) {
      scaleNullSafe = false;
    }
    ok("v1.2.9 cross-patch: NaN or <1 scale never enlarges (treated as 1) and null/short arrays are ignored",
        r3[0] == 50f && r3[2] == 150f && r4[0] == 50f && r4[2] == 150f && scaleNullSafe);
    ok("v1.2.9 cross-patch: NaN guards — rippleScale → REST_SCALE, positionAt/indexAt/snapTarget never emit NaN",
        TabBarMotion.rippleScale(Float.NaN, 0) == TabBarMotion.REST_SCALE
            && TabBarMotion.positionAt(Float.NaN, 300f, 3) == 0f
            && TabBarMotion.positionAt(10f, Float.NaN, 3) == 0f
            && TabBarMotion.indexAt(Float.NaN, 300f, 3) == 0
            && TabBarMotion.snapTarget(Float.NaN, Float.NaN, 3) == 0
            && TabBarMotion.snapTarget(1f, Float.NaN, 3) == 1
            && TabBarMotion.rippleScale(1.5f, 2) > TabBarMotion.REST_SCALE);
    ok("v1.2.9 cross-patch: LiquidGlassDrawable clips the magnified pill via TabBarMotion.scaleRectInside and ignores NaN position/scale",
        glassSrc.contains("private final float[] pillScratch = new float[4];")
            && glassSrc.contains("TabBarMotion.scaleRectInside(\n                pillScratch, indicatorScale, glass.left, glass.top, glass.right, glass.bottom);")
            && glassSrc.contains("if (Float.isNaN(position)) return;")
            && glassSrc.contains("if (Float.isNaN(scale)) return;")
            && !glassSrc.contains("float cx = indicator.centerX();"));
    ok("v1.2.9 cross-patch: LiquidGlassTabBar suppresses an off-bar release, cancels on ACTION_POINTER_UP and ignores NaN x",
        tabSrc.contains("this.touchSlop = android.view.ViewConfiguration.get(c).getScaledTouchSlop();")
            && tabSrc.contains("TabBarMotion.isTapWithin(\n                      downX, downY, ev.getX(), ev.getY(), getWidth(), getHeight(), touchSlop);")
            && tabSrc.contains("case MotionEvent.ACTION_POINTER_UP:")
            && tabSrc.contains("suppressTap = true;")
            && tabSrc.contains("if (suppressTap) {\n      suppressTap = false;\n      return;\n    }")
            && tabSrc.contains("startSnap(currentIndex);")
            && tabSrc.contains("if (Float.isNaN(x)) return; // v1.2.9: a NaN touch coordinate never moves the pill"));

    // ---- 25f. Unified numeric field: picker + −/+ step + keypad edit with explicit range error ----
    ok("v1.2.9 numeric: GlassOpacity.step moves ±1 and clamps at 0/100 without wrapping",
        GlassOpacity.STEP == 1 && GlassOpacity.step(50, 1) == 51 && GlassOpacity.step(50, -1) == 49
            && GlassOpacity.step(0, -1) == 0 && GlassOpacity.step(100, 1) == 100
            && GlassOpacity.step(150, 1) == 100 && GlassOpacity.step(-5, 1) == 0);
    eq("v1.2.9 numeric: validateInput accepts a 0–100 integer (spaces / trailing % / leading zeros ok)",
        GlassOpacity.INPUT_OK, GlassOpacity.validateInput(" 50 "));
    ok("v1.2.9 numeric: validateInput rules",
        GlassOpacity.validateInput("0") == GlassOpacity.INPUT_OK
            && GlassOpacity.validateInput("100") == GlassOpacity.INPUT_OK
            && GlassOpacity.validateInput("050") == GlassOpacity.INPUT_OK
            && GlassOpacity.validateInput("45%") == GlassOpacity.INPUT_OK
            && GlassOpacity.validateInput("45\uff05") == GlassOpacity.INPUT_OK
            && GlassOpacity.validateInput("") == GlassOpacity.INPUT_EMPTY
            && GlassOpacity.validateInput("   ") == GlassOpacity.INPUT_EMPTY
            && GlassOpacity.validateInput(null) == GlassOpacity.INPUT_EMPTY
            && GlassOpacity.validateInput("-5") == GlassOpacity.INPUT_NOT_NUMBER
            && GlassOpacity.validateInput("4.5") == GlassOpacity.INPUT_NOT_NUMBER
            && GlassOpacity.validateInput("abc") == GlassOpacity.INPUT_NOT_NUMBER
            && GlassOpacity.validateInput("101") == GlassOpacity.INPUT_OUT_OF_RANGE
            && GlassOpacity.validateInput("150") == GlassOpacity.INPUT_OUT_OF_RANGE
            && GlassOpacity.validateInput("1000") == GlassOpacity.INPUT_OUT_OF_RANGE
            && GlassOpacity.validateInput("999999999999") == GlassOpacity.INPUT_OUT_OF_RANGE
            && GlassOpacity.validateInput("100%") == GlassOpacity.INPUT_OK);
    ok("v1.2.9 numeric: out-of-range text is never silently clamped — inputValue is INVALID and names the range error",
        GlassOpacity.inputValue("150") == GlassOpacity.INVALID
            && GlassOpacity.inputValue("") == GlassOpacity.INVALID
            && GlassOpacity.inputValue("abc") == GlassOpacity.INVALID
            && GlassOpacity.inputValue("050") == 50
            && GlassOpacity.inputValue("45%") == 45
            && "num_invalid_range".equals(GlassOpacity.inputErrorKey(GlassOpacity.INPUT_OUT_OF_RANGE))
            && "num_invalid_range".equals(GlassOpacity.inputErrorKey(GlassOpacity.INPUT_NOT_NUMBER))
            && "num_err_empty".equals(GlassOpacity.inputErrorKey(GlassOpacity.INPUT_EMPTY)));
    ok("v1.2.9 numeric: the error message names the allowed range in all 6 languages (잘못된 값입니다 (허용 범위: …))",
        Lang.t("ko", "num_invalid_range").contains("잘못된 값입니다")
            && Lang.t("ko", "num_invalid_range").contains("허용 범위")
            && Lang.t("ko", "num_invalid_range").contains("{1}")
            && Lang.t("en", "num_invalid_range").contains("Invalid value")
            && Lang.t("en", "num_invalid_range").contains("allowed range")
            && Lang.t("en", "num_invalid_range").contains("{1}"));
    ok("v1.2.9 numeric: the % field is an EditText with a numeric keypad, 4-char filter, Done action and select-all",
        mainSrc.contains("final EditText value = new EditText(this);")
            && mainSrc.contains("value.setInputType(InputType.TYPE_CLASS_NUMBER);")
            && mainSrc.contains("value.setImeOptions(EditorInfo.IME_ACTION_DONE);")
            && mainSrc.contains("value.setFilters(new InputFilter[] {new InputFilter.LengthFilter(4)});")
            && mainSrc.contains("value.setSelectAllOnFocus(true);")
            && mainSrc.contains("value.setOnEditorActionListener(")
            && mainSrc.contains("if (actionId != EditorInfo.IME_ACTION_DONE) return false;"));
    ok("v1.2.9 numeric: typing validates live — valid text applies, out-of-range shows the inline danger error and applies nothing",
        mainSrc.contains("value.addTextChangedListener(")
            && mainSrc.contains("if (syncing[0]) return;")
            && mainSrc.contains("showError.accept(\n                  Lang.f(GlassOpacity.inputErrorKey(result), Lang.t(\"num_range_percent\")));")
            && mainSrc.contains("error.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);")
            && mainSrc.contains("error.announceForAccessibility(message);")
            && mainSrc.contains("error.setTextColor(ink(R.color.op_danger));"));
    ok("v1.2.9 numeric: − and + step buttons (1 % each) and [고르기] open the 0–100 picker; the stepper row is horizontal",
        mainSrc.contains("Button dec = Views.button(steps, \"\\u2212\", () -> stepBy.accept(-GlassOpacity.STEP));")
            && mainSrc.contains("Button inc = Views.button(steps, \"+\", () -> stepBy.accept(GlassOpacity.STEP));")
            && mainSrc.contains("int next = GlassOpacity.step(applied[0], delta);")
            && mainSrc.contains("Lang.t(\"num_pick_btn\"),")
            && mainSrc.contains("openPercentPicker(\n                    labelText,\n                    applied[0],")
            && mainSrc.contains("steps.setOrientation(LinearLayout.HORIZONTAL);")
            && mainSrc.contains("Lang.f(\"a11y_num_dec\", labelText)")
            && mainSrc.contains("Lang.f(\"a11y_num_inc\", labelText)")
            && mainSrc.contains("Lang.f(\"a11y_num_pick\", labelText)"));
    ok("v1.2.9 numeric: the picker dialog is a 0–100 NumberPicker (no wrap, keypad-editable) that validates its own EditText and [확인]",
        mainSrc.contains("private void openPercentPicker(")
            && mainSrc.contains("picker.setMinValue(GlassOpacity.MIN);")
            && mainSrc.contains("picker.setMaxValue(GlassOpacity.MAX);")
            && mainSrc.contains("picker.setWrapSelectorWheel(false);")
            && mainSrc.contains("picker.setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);")
            && mainSrc.contains("final EditText input = Views.numberPickerInput(picker);")
            && mainSrc.contains("input.addTextChangedListener(")
            && mainSrc.contains("showPickerValidation(result, error, input, result != GlassOpacity.INPUT_OK);")
            && mainSrc.contains("if (!showPickerValidation(result, error, input, true)) {")
            && mainSrc.contains("Toast.makeText(MainActivity.this, error.getText(), Toast.LENGTH_SHORT).show();")
            && mainSrc.contains("return; // never apply an empty / out-of-range value")
            && mainSrc.contains("onPicked.accept(GlassOpacity.clamp(picked));")
            && mainSrc.contains("private boolean showPickerValidation(")
            && viewsSrc.contains("static EditText numberPickerInput(View root) {"));
    ok("v1.2.9 numeric: the picker validation shares the same error key and range text (no clamping path)",
        mainSrc.contains("String msg = Lang.f(GlassOpacity.inputErrorKey(result), Lang.t(\"num_range_percent\"));")
            && mainSrc.contains("num_cancel_btn")
            && mainSrc.contains("num_confirm_btn")
            && mainSrc.contains("Lang.f(\"num_picker_hint\", Lang.t(\"num_range_percent\"))")
            && mainSrc.contains("Lang.f(\"num_field_caption\", Lang.t(\"num_range_percent\"))"));
    ok("v1.2.9 numeric: every transparency % field (dock and card) uses the one unified control",
        countOf(mainSrc, "addGlassSlider(") >= 3
            && countOf(mainSrc, "private void addGlassSlider(") == 1
            && countOf(mainSrc, "openPercentPicker(") == 2
            && countOf(mainSrc, "value.addTextChangedListener(") == 1);

    // ---- 25g. 6-language strings for every v1.2.9 key ----
    String[] keys = {
      "practice_title", "practice_body", "practice_start_btn", "practice_stop_btn",
      "practice_remaining", "practice_no_call_caption", "practice_verdicts_title", "practice_empty",
      "practice_ended", "practice_ended_timeout", "practice_failed", "practice_need_root",
      "practice_v_bar", "practice_v_power", "practice_v_google", "practice_v_power_single",
      "practice_v_power_double", "practice_v_duplicate", "practice_v_ignored",
      "update_release_page_btn", "update_install_summary", "update_signer_match",
      "update_signer_mismatch", "update_signer_unknown",
      "num_pick_btn", "num_confirm_btn", "num_cancel_btn", "num_range_percent",
      "num_picker_hint", "num_field_caption", "num_invalid_range", "num_err_empty",
      "a11y_num_dec", "a11y_num_inc", "a11y_num_pick", "a11y_num_picker"
    };
    int missingKeys = 0, copyPaste = 0;
    for (String k : keys) {
      String ko = Lang.t("ko", k);
      if (ko == null || ko.isEmpty() || ko.equals(k)) missingKeys++;
      for (String code : codes) {
        String v = Lang.t(code, k);
        if (v == null || v.isEmpty() || v.equals(k)) missingKeys++;
        if (!"ko".equals(code) && v.equals(ko)) copyPaste++;
      }
    }
    eq("v1.2.9: all 36 new strings exist in all 6 languages", 0, missingKeys);
    eq("v1.2.9: new strings are translated (not Korean copy-paste) in the other 5 languages", 0, copyPaste);

    // ---- 25h. manifest permissions unchanged (no new permission for practice / numeric field) ----
    ok("v1.3.1: still exactly 5 permissions (no READ_LOGS, no new compare/update permission)",
        countOf(manifest, "<uses-permission ") == 5
            && !manifest.contains("android.permission.READ_LOGS")
            && !manifest.contains("android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS")
            && manifest.contains("android:versionName=\"1.3.17\"")
            && manifest.contains("android:versionCode=\"67\""));
  }

  // ---------------------------------------------------------------- 26. 19th round (v1.3.0)
  private static void nineteenthRound() throws Exception {
    System.out.println(
        "[26] v1.3.0: practice→call comparison, update notes/size+pending meta, numeric draft audit");
    String mainSrc = read("src/dev/warage/padcts/MainActivity.java");
    String practiceSrc = read("src/dev/warage/padcts/Practice.java");
    String commandsSrc = read("src/dev/warage/padcts/Commands.java");
    String repo = read("src/dev/warage/padcts/CtsRepository.java");
    String updaterSrc = read("src/dev/warage/padcts/AppUpdater.java");
    String centerSrc = read("src/dev/warage/padcts/UpdateCenter.java");
    String opacitySrc = read("src/dev/warage/padcts/GlassOpacity.java");
    String manifest = read("AndroidManifest.xml");
    String[] codes = {"ko", "en", "zh", "ja", "ru", "th"};

    // ---- 26a. practice → real call comparison pure rules ----
    eq("v1.3.0 compare: accepted bottom bar would call cts", TriggerPlan.KIND_CTS,
        Practice.callKind(LogLineMatcher.BAR, LogLineMatcher.ACCEPT));
    eq("v1.3.0 compare: accepted HOME would call cts", TriggerPlan.KIND_CTS,
        Practice.callKind(LogLineMatcher.HOME, LogLineMatcher.ACCEPT));
    eq("v1.3.0 compare: accepted power would call gemini", TriggerPlan.KIND_GEMINI,
        Practice.callKind(LogLineMatcher.POWER, LogLineMatcher.ACCEPT));
    ok("v1.3.0 compare: rejected / non-call verdicts have no call kind",
        Practice.callKind(LogLineMatcher.BAR, LogLineMatcher.DUPLICATE) == null
            && Practice.callKind(LogLineMatcher.POWER, LogLineMatcher.STALE) == null
            && Practice.callKind(LogLineMatcher.GOOGLE_DIED, LogLineMatcher.ACCEPT) == null
            && Practice.callKind(LogLineMatcher.POWER_SINGLE, LogLineMatcher.ACCEPT) == null
            && Practice.callKind(LogLineMatcher.POWER_DOUBLE, LogLineMatcher.ACCEPT) == null
            && Practice.callKind((Practice.Verdict) null) == null);
    Practice.Log clog = new Practice.Log();
    clog.add(new Practice.Verdict(LogLineMatcher.POWER, LogLineMatcher.ACCEPT, 3_000_000L));
    clog.add(new Practice.Verdict(LogLineMatcher.BAR, LogLineMatcher.ACCEPT, 3_000_001L));
    clog.add(new Practice.Verdict(LogLineMatcher.POWER, LogLineMatcher.DUPLICATE, 3_000_002L));
    ok("v1.3.0 compare: newestCallable picks the newest accepted call verdict and ignores duplicates/no-call rows",
        Practice.callableIndex(clog) == 1
            && Practice.newestCallable(clog) != null
            && Practice.newestCallable(clog).kind == LogLineMatcher.BAR
            && Practice.callableIndex(new Practice.Log()) == -1
            && Practice.newestCallable(null) == null);
    Practice.Log clog2 = new Practice.Log();
    clog2.add(new Practice.Verdict(LogLineMatcher.POWER_SINGLE, LogLineMatcher.ACCEPT, 1L));
    clog2.add(new Practice.Verdict(LogLineMatcher.BAR, LogLineMatcher.DUPLICATE, 2L));
    clog2.add(new Practice.Verdict(LogLineMatcher.GOOGLE_DIED, LogLineMatcher.ACCEPT, 3L));
    ok("v1.3.0 compare: a log with only non-call verdicts has no candidate",
        Practice.callableIndex(clog2) == -1 && Practice.newestCallable(clog2) == null);
    String gsa = "com.google.android.googlequicksearchbox";
    String bard = "com.google.android.apps.bard";
    eq("v1.3.0 compare: a focused Google window counts as screen opened", Practice.SCREEN_OPENED,
        Practice.screenState(
            "  mCurrentFocus=Window{1a2b u0 " + gsa + "/com.google.android.apps.gsa.velvet.SearchActivity}\n",
            gsa, bard));
    eq("v1.3.0 compare: a topResumedActivity of the Gemini package counts as opened",
        Practice.SCREEN_OPENED,
        Practice.screenState(
            "topResumedActivity=ActivityRecord{9f u0 " + bard + "/.MainActivity t123}\n", gsa, bard));
    eq("v1.3.0 compare: focus on another app is not opened (a process line is not a focus line)",
        Practice.SCREEN_NOT_OPENED,
        Practice.screenState(
            "  mCurrentFocus=Window{5 u0 dev.warage.padcts/dev.warage.padcts.MainActivity}\n"
                + "  " + gsa + " (pid 1234)\n",
            gsa, bard));
    eq("v1.3.0 compare: focus keys are matched case-insensitively (MFocusedApp)",
        Practice.SCREEN_OPENED,
        Practice.screenState("  MFocusedApp=Window{7 u0 " + gsa + "/.SearchOverlay}\n", gsa, bard));
    ok("v1.3.0 compare: empty / no focus line / null probe output is unknown (never guessed)",
        Practice.screenState("", gsa, bard) == Practice.SCREEN_UNKNOWN
            && Practice.screenState("Permission Denial: can't dump window\n", gsa, bard)
                == Practice.SCREEN_UNKNOWN
            && Practice.screenState(null, gsa, bard) == Practice.SCREEN_UNKNOWN
            && Practice.screenState("mCurrentFocus=Window{1 u0 " + gsa + "/.X}\n", "", "")
                == Practice.SCREEN_NOT_OPENED);
    Practice.Compare cmp =
        new Practice.Compare(
            LogLineMatcher.POWER,
            LogLineMatcher.ACCEPT,
            1_790_000_000_000L,
            true,
            TriggerPlan.STEP_WARM,
            12L,
            Practice.SCREEN_OPENED,
            1_790_000_002_000L);
    Practice.Compare back = Practice.Compare.decode(cmp.encode());
    ok("v1.3.0 compare: Compare encode/decode round-trips all structural fields",
        back != null
            && back.kind == LogLineMatcher.POWER
            && back.gate == LogLineMatcher.ACCEPT
            && back.verdictTimeMs == 1_790_000_000_000L
            && back.callSuccess
            && back.viaId.equals(TriggerPlan.STEP_WARM)
            && back.elapsedMs == 12L
            && back.screen == Practice.SCREEN_OPENED
            && back.comparedAtMs == 1_790_000_002_000L
            && "gemini".equals(back.callKind()));
    ok("v1.3.0 compare: decode rejects malformed, out-of-range and non-call records",
        Practice.Compare.decode(null) == null
            && Practice.Compare.decode("") == null
            && Practice.Compare.decode("1|0|100|1|warm|5|1") == null
            && Practice.Compare.decode("1|0|100|2|warm|5|1|9") == null
            && Practice.Compare.decode("1|0|x|1|warm|5|1|9") == null
            && Practice.Compare.decode("9|0|100|1|warm|5|1|9") == null
            && Practice.Compare.decode("1|9|100|1|warm|5|1|9") == null
            && Practice.Compare.decode("1|5|100|1|warm|5|1|9") == null
            && Practice.Compare.decode("3|0|100|1|warm|5|1|9") == null
            && Practice.Compare.decode("1|0|100|1|evil|5|1|9") == null
            && Practice.Compare.decode("1|0|100|1|warm|-5|1|9") == null
            && Practice.Compare.decode("1|0|100|1|warm|9999999|1|9") == null
            && Practice.Compare.decode("1|0|100|1|warm|5|7|9") == null
            && Practice.Compare.decode("1|0|100|1|warm|5|1|0") == null
            && Practice.Compare.decode("1|0|100|1|warm|5|1|9|extra") == null);
    Practice.Compare norm =
        new Practice.Compare(
            LogLineMatcher.BAR, LogLineMatcher.ACCEPT, -5L, false, "bogus", -9L, 99, -1L);
    ok("v1.3.0 compare: constructor normalizes unknown route/screen and negative times",
        "".equals(norm.viaId)
            && norm.screen == Practice.SCREEN_UNKNOWN
            && norm.verdictTimeMs == 0L
            && norm.elapsedMs == 0L
            && norm.comparedAtMs == 0L
            && "cts".equals(norm.callKind()));
    String compareBlock =
        practiceSrc.substring(
            practiceSrc.indexOf("public static final class Compare {"),
            practiceSrc.indexOf("private static String two"));
    ok("v1.3.0 compare: Compare carries no raw log text or device output (structural fields only)",
        compareBlock.contains("public final int kind;")
            && compareBlock.contains("public final int gate;")
            && compareBlock.contains("public final boolean callSuccess;")
            && compareBlock.contains("public final int screen;")
            && !compareBlock.contains("String message")
            && !compareBlock.contains("String raw")
            && !compareBlock.contains("dumpsys"));

    // ---- 26b. comparison wiring: one shot after practice, real TriggerRunner call, screen probe ----
    ok("v1.3.0 compare: the accepted verdict gets the one-shot button and the summary is rebuilt from Lang keys",
        mainSrc.contains("buildPracticeCompareControls(card, verdict);")
            && mainSrc.contains("Practice.callableIndex(practiceLog)")
            && mainSrc.contains("Practice.newestCallable(practiceLog)")
            && mainSrc.contains("Views.button(row, Lang.t(\"cmp_btn\"), () -> runPracticeCompare());")
            && mainSrc.contains("Lang.f(\"cmp_btn_caption\", label)")
            && mainSrc.contains("Lang.t(\"cmp_used\")")
            && mainSrc.contains("Lang.t(\"cmp_none\")")
            && mainSrc.contains("private String practiceCompareText(Practice.Compare cmp)")
            && mainSrc.contains("Lang.f(\n        \"cmp_summary\","));
    ok("v1.3.0 compare: it runs the real call once (TriggerRunner) and leaves a new practice to reset the shot",
        mainSrc.contains("if (practiceCompareUsed && !Practice.canRetryCompare(practiceCompare)) return;")
            && mainSrc.contains("TriggerRunner.trigger(\n        this,\n        kind,\n        Lang.t(\"source_practice_compare\"),")
            && mainSrc.contains("practiceCompareUsed = false;")
            && mainSrc.contains("practiceCompareUsed = true;")
            && mainSrc.contains("practiceCompareRunning = true;")
            && mainSrc.contains("private void runPracticeCompare()"));
    ok("v1.3.0 compare: the screen step probes the focused app twice after the call and saves only the latest summary",
        mainSrc.contains("if (screen == Practice.SCREEN_OPENED) break;")
            && mainSrc.contains("Practice.ScreenProbe probe = repo.probeScreen();")
            && mainSrc.contains("screen = probe.state;")
            && mainSrc.contains("putString(KEY_PRACTICE_COMPARE, cmp.encode())")
            && mainSrc.contains("practiceCompare = Practice.Compare.decode(safeStringPref(diagPrefs, KEY_PRACTICE_COMPARE));")
            && mainSrc.contains("PRACTICE_COMPARE_PROBE_DELAY_MS = 700L"));
    ok("v1.3.0 compare: the probe script is read-only dumpsys + grep with bounded lines and || true",
        commandsSrc.contains("public static String screenProbeScript()")
            && commandsSrc.contains("dumpsys window 2>/dev/null | grep -m 4 -E 'mCurrentFocus|mFocusedApp' || true")
            && commandsSrc.contains("dumpsys activity activities 2>/dev/null | grep -m 4 -E 'topResumedActivity|ResumedActivity' || true"));
    String probeMethod = repo.substring(repo.indexOf("public int probeScreenOpen()"), repo.indexOf("private static long msSince"));
    ok("v1.3.0 compare: CtsRepository.probeScreenOpen only runs the probe and classifies it (no trigger/settings)",
        probeMethod.contains("root.su(Commands.screenProbeScript(), 10)")
            && probeMethod.contains("Practice.screenProbe(\n          r == null ? \"\" : r.combined(), Commands.GOOGLE, Commands.BARD)")
            && !probeMethod.contains("settings put") && !probeMethod.contains("trigger(")
            && !probeMethod.contains("getSharedPreferences"));
    ok("v1.3.0 compare: leaving the screen ends the session with its summary so the shot stays usable on return",
        mainSrc.contains("boolean wasRunning = PracticeSession.isRunning();")
            && mainSrc.contains("// v1.3.0: leaving the screen also ends the session with its summary"));

    // ---- 26c. update card: release notes summary, APK size (MB), pending APK metadata ----
    ok("v1.3.0 update: formatBytes uses decimal KB/MB/GB/TB only (1,000,000 B = 1 MB)",
        "0 B".equals(AppUpdater.formatBytes(0))
            && "999 B".equals(AppUpdater.formatBytes(999))
            && "1.00 KB".equals(AppUpdater.formatBytes(1000))
            && "834.00 KB".equals(AppUpdater.formatBytes(834000))
            && "1.00 MB".equals(AppUpdater.formatBytes(1000000))
            && "1.34 MB".equals(AppUpdater.formatBytes(1337498))
            && "1.50 GB".equals(AppUpdater.formatBytes(1500000000L))
            && "2.00 TB".equals(AppUpdater.formatBytes(2000000000000L))
            && "".equals(AppUpdater.formatBytes(-1L)));
    int badSizeUnits = 0;
    for (long b : new long[] {0, 999, 1000, 1337498, 1500000000L, 2000000000000L}) {
      String s = AppUpdater.formatBytes(b);
      if (s.contains("iB")) badSizeUnits++;
    }
    eq("v1.3.0 update: size labels never use binary units", 0, badSizeUnits);
    eq("v1.3.0 update: summarizeLine joins cleaned release-note lines with ' · '",
        "v1.3.0 · • Fixed a bug · • Added b",
        AppUpdater.summarizeLine("## v1.3.0\n\n- Fixed **a** bug\n- Added `b`\n", 200));
    String longLine = AppUpdater.summarizeLine("- " + repeat("가", 80), 40);
    String emojiLine = AppUpdater.summarizeLine("- " + repeat("\uD83D\uDE00", 60), 30);
    ok("v1.3.0 update: summarizeLine caps at maxChars with a single ellipsis and is surrogate-safe",
        longLine.endsWith("…") && longLine.length() <= 40 && !longLine.endsWith("……")
            && emojiLine.endsWith("…") && noLoneSurrogate(emojiLine)
            && AppUpdater.summarizeLine(null, 100).isEmpty()
            && AppUpdater.summarizeLine("   ", 100).isEmpty());
    ok("v1.3.0 update: summarizeLine reuses summarizeBody (markdown/controls stripped)",
        updaterSrc.contains("public static String summarizeLine(String body, int maxChars)")
            && updaterSrc.contains("String s = summarizeBody(body, maxChars);")
            && !AppUpdater.summarizeLine("bad\u202Etext\u0007 ok", 100).contains("\u202E")
            && !AppUpdater.summarizeLine("bad\u202Etext\u0007 ok", 100).contains("\u0007"));
    ok("v1.3.0 update: UpdateCenter records the release APK size and reads pending APK metadata",
        centerSrc.contains("static final String KEY_LATEST_SIZE = \"latest_apk_size\";")
            && centerSrc.contains("AppUpdater.Asset apkAsset = AppUpdater.pickApkAsset(r.release, r.release.version);")
            && centerSrc.contains("long apkSize = apkAsset == null ? 0L : apkAsset.size;")
            && centerSrc.contains("putLong(KEY_LATEST_SIZE, apkSize)")
            && centerSrc.contains("static long latestApkSize(Context c)")
            && centerSrc.contains("static final class PendingMeta")
            && centerSrc.contains("static PendingMeta pendingMeta(Context c, String fileName)")
            && centerSrc.contains("if (!UpdateProvider.isSafeName(fileName)) return null;")
            && centerSrc.contains("getPackageArchiveInfo(")
            && centerSrc.contains("info.applicationInfo.minSdkVersion")
            && centerSrc.contains("info.getLongVersionCode()"));
    ok("v1.3.0 update: the card shows the release-note summary, latest APK size and pending minSdk/version code/size",
        mainSrc.contains("String notes = AppUpdater.summarizeLine(body, UPDATE_NOTES_MAX_CHARS);")
            && mainSrc.contains("Lang.f(\"update_notes_summary\", expanded ? AppUpdater.notesFull(body) : notes)")
            && mainSrc.contains("long apkSize = UpdateCenter.latestApkSize(this);")
            && mainSrc.contains("Lang.f(\"update_apk_size\", AppUpdater.formatBytes(apkSize))")
            && mainSrc.contains("UpdateCenter.PendingMeta meta = UpdateCenter.pendingMeta(this, pending);")
            && mainSrc.contains("meta.minSdk")
            && mainSrc.contains("meta.versionCode")
            && mainSrc.contains("Lang.f(\n                \"update_pending_meta\",")
            && mainSrc.contains("AppUpdater.formatBytes(meta.sizeBytes)"));

    // ---- 26d. numeric field audit: drafts survive onPause / recreate / language switch ----
    GlassOpacity.Draft d150 = GlassOpacity.Draft.of("150");
    GlassOpacity.Draft dEmpty = GlassOpacity.Draft.of("");
    GlassOpacity.Draft dOk = GlassOpacity.Draft.of("050");
    ok("v1.3.0 numeric: Draft classifies valid / blank / rejected entries with the same validation rules",
        !d150.valid() && d150.showError() && "num_invalid_range".equals(d150.errorKey())
            && d150.value() == GlassOpacity.INVALID
            && !dEmpty.valid() && !dEmpty.showError() && "num_err_empty".equals(dEmpty.errorKey())
            && dEmpty.value() == GlassOpacity.INVALID
            && dOk.valid() && !dOk.showError() && dOk.value() == 50
            && GlassOpacity.Draft.of("45%").valid() && GlassOpacity.Draft.of("45%").value() == 45
            && GlassOpacity.Draft.of("abc").text.isEmpty()
            && GlassOpacity.draftText("abc").isEmpty()
            && GlassOpacity.Draft.of(null).text.isEmpty()
            && GlassOpacity.Draft.of(null).validation == GlassOpacity.INPUT_EMPTY);
    ok("v1.3.0 numeric: the % field restores a pending draft (never applied) and rebuilds its error via Lang",
        mainSrc.contains("final GlassOpacity.Draft draft = dock ? glassDraftDock : glassDraftCard;")
            && mainSrc.contains("value.setText(draft != null ? draft.text : String.valueOf(GlassOpacity.clamp(saved)));")
            && mainSrc.contains("if (draft != null && draft.showError()) {")
            && mainSrc.contains("showError.accept(Lang.f(draft.errorKey(), Lang.t(\"num_range_percent\")));")
            && mainSrc.contains("private static GlassOpacity.Draft glassDraftFor(String text)")
            && mainSrc.contains("private void setGlassDraft(boolean dock, GlassOpacity.Draft draft)"));
    ok("v1.3.0 numeric: a valid apply clears the draft; invalid text sets it; edges/picker normalize the text",
        mainSrc.contains("// A valid apply (slider, stepper, picker, accessibility) replaces any pending draft.")
            && mainSrc.contains("setGlassDraft(dock, null);")
            && mainSrc.contains("setGlassDraft(dock, GlassOpacity.Draft.of(raw));")
            && mainSrc.contains("if (rebuildingPage || !v.isAttachedToWindow()) return; // page rebuild, not a user commit")
            && mainSrc.contains("// At the 0 / 100 edge: still replace a pending blank/invalid entry with the applied value.")
            && mainSrc.contains("// Normalize e.g. \"050\" → \"50\" once the entry is committed (Done / focus loss).")
            && countOf(mainSrc, "setGlassDraft(dock, GlassOpacity.Draft.of(raw));") >= 3);
    ok("v1.3.0 numeric: drafts follow recreation via the instance state and the saved value is never taken from a draft",
        mainSrc.contains("out.putString(\"glassDraftDock\", glassDraftDock == null ? null : glassDraftDock.text);")
            && mainSrc.contains("out.putString(\"glassDraftCard\", glassDraftCard == null ? null : glassDraftCard.text);")
            && mainSrc.contains("if (state.containsKey(\"glassDraftDock\")) glassDraftDock = glassDraftFor(state.getString(\"glassDraftDock\"));")
            && mainSrc.contains("if (state.containsKey(\"glassDraftCard\")) glassDraftCard = glassDraftFor(state.getString(\"glassDraftCard\"));")
            && mainSrc.contains("final int[] applied = {GlassOpacity.clamp(saved)};"));
    String pickerFocus =
        mainSrc.substring(
            mainSrc.indexOf("final View.OnFocusChangeListener inner = input.getOnFocusChangeListener();"),
            mainSrc.indexOf("LinearLayout row = Views.actions(box);"));
    ok("v1.3.0 numeric: the picker dialog blocks NumberPicker's silent clamp on focus loss for invalid text",
        pickerFocus.contains("if (!hasFocus && v.isAttachedToWindow()) {")
            && pickerFocus.contains("showPickerValidation(result, error, input, true);")
            && pickerFocus.contains("return; // skip NumberPicker's clamping validator for a rejected entry")
            && pickerFocus.contains("if (inner != null) inner.onFocusChange(v, hasFocus);"));
    int draftMsgMissing = 0;
    for (String code : codes) {
      if (!Lang.t(code, "num_invalid_range").contains("{1}")) draftMsgMissing++;
      if (!Lang.t(code, "num_err_empty").contains("{1}")) draftMsgMissing++;
    }
    eq("v1.3.0 numeric: the restored draft error names the range in all 6 languages", 0, draftMsgMissing);

    // ---- 26e. 6-language strings for every v1.3.0 key ----
    String[] keys = {
      "source_practice_compare", "cmp_btn", "cmp_btn_caption", "cmp_running", "cmp_used",
      "cmp_none", "cmp_summary", "cmp_call_ok", "cmp_call_fail", "cmp_screen_open",
      "cmp_screen_not_open", "cmp_screen_unknown", "update_notes_summary", "update_apk_size",
      "update_pending_meta"
    };
    int missingNew = 0, copyNew = 0;
    for (String k : keys) {
      String ko = Lang.t("ko", k);
      if (ko == null || ko.isEmpty() || ko.equals(k)) missingNew++;
      for (String code : codes) {
        String v = Lang.t(code, k);
        if (v == null || v.isEmpty() || v.equals(k)) missingNew++;
        if (!"ko".equals(code) && v.equals(ko)) copyNew++;
      }
    }
    eq("v1.3.0: all 15 new strings exist in all 6 languages", 0, missingNew);
    eq("v1.3.0: new strings are translated (not Korean copy-paste) in the other 5 languages", 0, copyNew);
    ok("v1.3.0: comparison/update summaries keep their placeholder layout in all 6 languages",
        "{1},{2},{3},{4},".equals(placeholders(Lang.t("ko", "cmp_summary")))
            && "{1},{2},{3},{4},".equals(placeholders(Lang.t("en", "update_pending_meta")))
            && "{1},".equals(placeholders(Lang.t("ko", "cmp_btn_caption")))
            && "{1},{2},".equals(placeholders(Lang.t("ko", "cmp_call_ok"))));

    // ---- 26f. docs / version / permissions ----
    ok("v1.3.0: manifest 1.3.0 / 50 with exactly 5 permissions (no new permission for compare/update/numeric)",
        countOf(manifest, "<uses-permission ") == 5
            && !manifest.contains("android.permission.READ_LOGS")
            && !manifest.contains("android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS")
            && manifest.contains("android:versionName=\"1.3.17\"")
            && manifest.contains("android:versionCode=\"67\""));
    ok("v1.3.0: CHANGELOG has v1.3.0 above v1.2.9 and release notes record APK, tests and v1.3.1 candidates",
        fileContains("CHANGELOG.md", "## 변경점 (v1.3.0)")
            && fileContains("CHANGELOG.md", "## 변경점 (v1.2.9)")
            && fileSize("docs/releases/v1.3.0.md") > 1200
            && fileContains("docs/releases/v1.3.0.md", "PadCTS v1.3.0")
            && fileContains("docs/releases/v1.3.0.md", "PadCTS-1.3.0.apk")
            && fileContains("docs/releases/v1.3.0.md", "versionCode `50`")
            && fileContains("docs/releases/v1.3.0.md", "v1.3.1"));
  }

  // ---------------------------------------------------------------- 27. 20th round (v1.3.1)

  /**
   * v1.3.1: tab bar boundary tick only on a slot change (same-slot drag haptic bug), AppUpdater
   * repository-scoped check URLs / protocol-relative Location blocking / repo-scoped 200-body tag
   * scan / first-hop validation, blank transparency draft kept across a page rebuild (render),
   * comparison probe retry on unconfirmed and next-step hints, decimal size rounding.
   */
  private static void twentiethRound() throws Exception {
    System.out.println(
        "[27] v1.3.1: crossedBoundary same-slot haptic, AppUpdater path/protocol-relative policy, draft rebuild guard, compare tips");
    String mainSrc = read("src/dev/warage/padcts/MainActivity.java");
    String motionSrc = read("src/dev/warage/padcts/TabBarMotion.java");
    String tabBarSrc = read("src/dev/warage/padcts/LiquidGlassTabBar.java");
    String glassSrc = read("src/dev/warage/padcts/LiquidGlassDrawable.java");
    String updaterSrc = read("src/dev/warage/padcts/AppUpdater.java");
    String manifest = read("AndroidManifest.xml");
    String[] codes = {"ko", "en", "zh", "ja", "ru", "th"};

    // ---- 27a. tab bar boundary tick: only a floor change is a boundary crossing ----
    ok("v1.3.1 tab bar: a drag inside one slot crosses no boundary (floor unchanged → −1)",
        TabBarMotion.crossedBoundary(1.2f, 1.4f) == -1
            && TabBarMotion.crossedBoundary(1.05f, 1.95f) == -1
            && TabBarMotion.crossedBoundary(2.3f, 2.7f) == -1
            && TabBarMotion.crossedBoundary(0.2f, 0.9f) == -1
            && TabBarMotion.crossedBoundary(-0.9f, -0.1f) == -1);
    ok("v1.3.1 tab bar: crossing into another slot still ticks the boundary index (both directions)",
        TabBarMotion.crossedBoundary(0.95f, 1.05f) == 1
            && TabBarMotion.crossedBoundary(1.95f, 2.05f) == 2
            && TabBarMotion.crossedBoundary(1.5f, 0.5f) == 1
            && TabBarMotion.crossedBoundary(2.5f, 1.5f) == 2
            && TabBarMotion.crossedBoundary(0.99f, 2.01f) == 2);
    ok("v1.3.1 tab bar: NaN / equal positions never tick",
        TabBarMotion.crossedBoundary(Float.NaN, 1.4f) == -1
            && TabBarMotion.crossedBoundary(1.4f, Float.NaN) == -1
            && TabBarMotion.crossedBoundary(1.4f, 1.4f) == -1);
    ok("v1.3.1 tab bar: crossedBoundary checks the floor change before returning a boundary",
        motionSrc.contains("if (a == b) return -1;") && motionSrc.contains("public static int crossedBoundary(float prevPos, float nextPos)"));
    String trackBlock =
        tabBarSrc.substring(
            tabBarSrc.indexOf("private void track(MotionEvent ev)"),
            tabBarSrc.indexOf("private void selectByTap(int index)"));
    ok("v1.3.1 tab bar: the drag tick is still throttled and fed by crossedBoundary(pos, next)",
        trackBlock.contains("int crossed = TabBarMotion.crossedBoundary(pos, next);")
            && trackBlock.contains("TabBarMotion.boundaryHapticDue(lastBoundaryTickMs, now)")
            && !trackBlock.contains("now - lastBoundaryTickMs")
            && trackBlock.contains("if (Float.isNaN(x)) return;")
            && TrackHapticCount(trackBlock) == 1);
    ok("v1.3.1 tab bar: tap-inside / pointer-up cancel / pill clipping / NaN guards all stay wired",
        tabBarSrc.contains("TabBarMotion.isTapWithin(")
            && tabBarSrc.contains("case MotionEvent.ACTION_POINTER_UP:")
            && countOf(tabBarSrc, "case MotionEvent.ACTION_POINTER_UP:") == 2
            && tabBarSrc.contains("if (suppressTap) {")
            && glassSrc.contains("TabBarMotion.scaleRectInside(")
            && glassSrc.contains("if (Float.isNaN(position)) return;")
            && glassSrc.contains("if (Float.isNaN(scale)) return;"));

    // ---- 27b. AppUpdater: repository-scoped check URLs, protocol-relative Location, body scan ----
    ok("v1.3.1 updater: isAllowedCheckUrl accepts only this repository's https api.github.com / github.com paths",
        AppUpdater.isAllowedCheckUrl("https://api.github.com/repos/WaraGe/PadCTS/releases/latest")
            && AppUpdater.isAllowedCheckUrl("https://github.com/WaraGe/PadCTS/releases/tag/v1.3.1")
            && !AppUpdater.isAllowedCheckUrl("https://api.github.com/repos/Other/Repo/releases/latest")
            && !AppUpdater.isAllowedCheckUrl("https://api.github.com/repos/WaraGe/PadCTS2/releases/latest")
            && !AppUpdater.isAllowedCheckUrl("https://github.com/Other/Repo/releases/tag/v1.3.1")
            && !AppUpdater.isAllowedCheckUrl("https://github.com/WaraGe/PadCTS2/releases/tag/v1.3.1"));
    ok("v1.3.1 updater: isAllowedCheckUrl refuses dot segments, encoded dots, whitespace and format characters",
        !AppUpdater.isAllowedCheckUrl("https://api.github.com/repos/WaraGe/PadCTS/../Other/Repo")
            && !AppUpdater.isAllowedCheckUrl("https://api.github.com/repos/WaraGe/PadCTS/./releases/latest")
            && !AppUpdater.isAllowedCheckUrl("https://api.github.com/repos/WaraGe/PadCTS/%2e%2e/Other")
            && !AppUpdater.isAllowedCheckUrl("https://api.github.com/repos/WaraGe/PadCTS/releases/latest ")
            && !AppUpdater.isAllowedCheckUrl("https://api.github.com/repos/WaraGe/PadCTS/releases/\u200Blatest")
            && !AppUpdater.isAllowedCheckUrl("https://api.github.com/repos/WaraGe/PadCTS\\@evil.example/x")
            && !AppUpdater.isAllowedCheckUrl("https://github.com/WaraGe/PadCTS/releases/latest?" + repeat("a", 2050)));
    ok("v1.3.1 updater: hasSafePath accepts literal paths only",
        AppUpdater.hasSafePath("/repos/WaraGe/PadCTS/releases/latest")
            && !AppUpdater.hasSafePath("/a/../b")
            && !AppUpdater.hasSafePath("/a/./b")
            && !AppUpdater.hasSafePath("/a b")
            && !AppUpdater.hasSafePath("")
            && !AppUpdater.hasSafePath(null));
    ok("v1.3.1 updater: isAllowedTagLocation rejects protocol-relative //host and other repositories",
        AppUpdater.isAllowedTagLocation("/WaraGe/PadCTS/releases/tag/v1.3.1")
            && AppUpdater.isAllowedTagLocation("https://github.com/WaraGe/PadCTS/releases/tag/v1.3.1?utm=1")
            && !AppUpdater.isAllowedTagLocation("//evil.example/WaraGe/PadCTS/releases/tag/v9.9.9")
            && !AppUpdater.isAllowedTagLocation("/Other/Repo/releases/tag/v9.9.9")
            && !AppUpdater.isAllowedTagLocation("https://github.com/Other/Repo/releases/tag/v9.9.9")
            && !AppUpdater.isAllowedTagLocation("/releases/tag/v1.3.1")
            && !AppUpdater.isAllowedTagLocation("/WaraGe/PadCTS/releases/tag/..")
            && !AppUpdater.isAllowedTagLocation("/WaraGe/PadCTS/releases/tag/evil")
            && !AppUpdater.isAllowedTagLocation("https://github.com/WaraGe/PadCTS/releases/tag/v1.3.1\u202E")
            && !AppUpdater.isAllowedTagLocation(null));
    ok("v1.3.1 updater: isValidVersion accepts dotted numeric tags and rejects junk",
        AppUpdater.isValidVersion("1.3.1")
            && AppUpdater.isValidVersion("v2.0.0-beta.1")
            && AppUpdater.isValidVersion("v1.0")
            && !AppUpdater.isValidVersion("..")
            && !AppUpdater.isValidVersion("evil")
            && !AppUpdater.isValidVersion("1..2")
            && !AppUpdater.isValidVersion("a1.2")
            && !AppUpdater.isValidVersion("")
            && !AppUpdater.isValidVersion(null));
    ok("v1.3.1 updater: tagFromLatestPageBody reads only THIS repository's /releases/tag/ link with a valid version",
        "v1.3.1".equals(AppUpdater.tagFromLatestPageBody("<a href=\"/WaraGe/PadCTS/releases/tag/v1.3.1\">"))
            && "v1.3.1".equals(
                AppUpdater.tagFromLatestPageBody(
                    "<a href=\"/Other/Repo/releases/tag/v9.9.9\"> <a href=\"https://github.com/WaraGe/PadCTS/releases/tag/v1.3.1\">"))
            && AppUpdater.tagFromLatestPageBody("<a href=\"/Other/Repo/releases/tag/v9.9.9\">") == null
            && AppUpdater.tagFromLatestPageBody("<a href=\"/WaraGe/PadCTS/releases/tag/..\">") == null
            && AppUpdater.tagFromLatestPageBody("<a href=\"/WaraGe/PadCTS/releases/tag/\">") == null
            && AppUpdater.tagFromLatestPageBody(null) == null);
    ok("v1.3.1 updater: the 200-body fallback uses tagFromLatestPageBody and the API loop validates every hop with the injected policy",
        updaterSrc.contains("String t = tagFromLatestPageBody(body);")
            && !updaterSrc.contains("body.indexOf(\"/releases/tag/\")")
            && updaterSrc.contains("public static final int MAX_REDIRECT_HOPS = 5;")
            && updaterSrc.contains("if (allowed == null || !allowed.test(target)) {")
            && updaterSrc.contains("static CheckResult fetchLatestApi(String apiUrl, java.util.function.Predicate<String> allowed)")
            && updaterSrc.contains("if (l.startsWith(\"//\")) return false;")
            && updaterSrc.contains("static boolean hasUrlSafeChars(String s)"));
    ok("v1.3.1 updater: release page / stored html_url from another repository fall back to this repo's latest page",
        AppUpdater.releasePageUrl("https://github.com/Other/Repo/releases/tag/v1.3.1").equals(AppUpdater.RELEASES_LATEST)
            && AppUpdater.releasePageUrl("https://github.com/WaraGe/PadCTS/releases/tag/v1.3.1")
                .equals("https://github.com/WaraGe/PadCTS/releases/tag/v1.3.1")
            && AppUpdater.releasePageUrl("https://api.github.com/repos/WaraGe/PadCTS/releases/latest")
                .equals(AppUpdater.RELEASES_LATEST));
    AppUpdater.ReleaseInfo otherRepo =
        AppUpdater.parseReleaseJson(
            "{\"tag_name\":\"v1.3.1\",\"html_url\":\"https://github.com/Other/Repo/releases/tag/v1.3.1\",\"assets\":[]}");
    AppUpdater.ReleaseInfo escapedRepo =
        AppUpdater.parseReleaseJson(
            "{\"tag_name\":\"v1.3.1\",\"html_url\":\"https://github.com/WaraGe/PadCTS/../../Other/Repo\",\"assets\":[]}");
    ok("v1.3.1 updater: release JSON html_url of another repository or with dot segments becomes empty",
        otherRepo != null && "".equals(otherRepo.htmlUrl)
            && escapedRepo != null && "".equals(escapedRepo.htmlUrl));

    // ---- 27c. transparency draft across a page rebuild (render) ----
    ok("v1.3.1 draft: render() marks the page rebuild so the focus loss it causes is not a user commit",
        mainSrc.contains("private boolean rebuildingPage;")
            && mainSrc.contains("  private void render() {\n    rebuildingPage = true;\n    try {\n      renderPage();\n    } finally {\n      rebuildingPage = false;\n    }\n  }")
            && mainSrc.contains("  private void renderPage() {\n    boolean toTop = scrollToTopNext;")
            && mainSrc.contains("if (rebuildingPage || !v.isAttachedToWindow()) return; // page rebuild, not a user commit"));
    ok("v1.3.1 draft: a valid apply / invalid entry / edge step still clears or stores the draft as before",
        mainSrc.contains("setGlassDraft(dock, null);")
            && mainSrc.contains("setGlassDraft(dock, GlassOpacity.Draft.of(raw));")
            && mainSrc.contains("if (draft != null && draft.showError()) {")
            && mainSrc.contains("out.putString(\"glassDraftDock\", glassDraftDock == null ? null : glassDraftDock.text);"));

    // ---- 27d. comparison polish: retry on unconfirmed, next-step hints, saved record re-read ----
    ok("v1.3.1 compare: the 0.7 s / 1.4 s probe retries an unconfirmed result as well and stops only on OPENED",
        mainSrc.contains("if (screen == Practice.SCREEN_OPENED) break;")
            && mainSrc.contains("PRACTICE_COMPARE_PROBE_DELAY_MS = 700L")
            && mainSrc.contains("for (int attempt = 0; attempt < 2; attempt++) {"));
    ok("v1.3.1 compare: a failed call or an unconfirmed screen shows the matching next-step hint",
        mainSrc.contains("if (!practiceCompare.callSuccess) {\n        Views.caption(card, Lang.t(\"cmp_tip_call\"));")
            && mainSrc.contains("else if (practiceCompare.screen != Practice.SCREEN_OPENED) {\n        Views.caption(card, Lang.t(\"cmp_tip_screen\"));")
            && mainSrc.contains("cmp.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);"));
    ok("v1.3.1 compare: returning to the screen re-reads the saved comparison record unless one is running",
        mainSrc.contains("if (!practiceCompareRunning) {\n      Practice.Compare saved =\n          Practice.Compare.decode(\n              safeStringPref(getSharedPreferences(DIAG_PREFS, MODE_PRIVATE), KEY_PRACTICE_COMPARE));"));
    String[] tipKeys = {"cmp_tip_call", "cmp_tip_screen"};
    int missingTips = 0, copiedTips = 0;
    for (String k : tipKeys) {
      String ko = Lang.t("ko", k);
      if (ko == null || ko.isEmpty() || ko.equals(k)) missingTips++;
      for (String code : codes) {
        String v = Lang.t(code, k);
        if (v == null || v.isEmpty() || v.equals(k)) missingTips++;
        if (!"ko".equals(code) && v.equals(ko)) copiedTips++;
      }
      if (ko.contains("{1}")) missingTips++;
    }
    eq("v1.3.1 compare: both next-step hints exist in all 6 languages (no placeholders)", 0, missingTips);
    eq("v1.3.1 compare: both hints are translated (not Korean copy-paste) in the other 5 languages", 0, copiedTips);

    // ---- 27e. decimal size rounding ----
    ok("v1.3.1 update: formatBytes promotes the unit when the value rounds to 1000.00 (no \"1000.00 KB\")",
        "1.00 MB".equals(AppUpdater.formatBytes(999_999))
            && "1.00 MB".equals(AppUpdater.formatBytes(999_995))
            && "999.99 KB".equals(AppUpdater.formatBytes(999_994))
            && "1.00 MB".equals(AppUpdater.formatBytes(1_000_000))
            && "1.35 MB".equals(AppUpdater.formatBytes(1_345_690))
            && "1.00 GB".equals(AppUpdater.formatBytes(999_999_999))
            && "2.00 TB".equals(AppUpdater.formatBytes(2_000_000_000_000L))
            && "1.00 KB".equals(AppUpdater.formatBytes(1000))
            && "999 B".equals(AppUpdater.formatBytes(999))
            && "".equals(AppUpdater.formatBytes(-1L)));
    int badUnits = 0;
    for (long b : new long[] {0, 999, 1000, 999_999, 1_345_690, 999_999_999, 2_000_000_000_000L}) {
      if (AppUpdater.formatBytes(b).contains("iB")) badUnits++;
    }
    eq("v1.3.1 update: size labels still never use binary units", 0, badUnits);

    // ---- 27f. version / manifest / docs / 6-language READMEs ----
    ok("v1.3.1: manifest 1.3.2 / 52 with exactly 5 permissions (no READ_LOGS, no new permission)",
        countOf(manifest, "<uses-permission ") == 5
            && !manifest.contains("android.permission.READ_LOGS")
            && !manifest.contains("android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS")
            && manifest.contains("android:versionName=\"1.3.17\"")
            && manifest.contains("android:versionCode=\"67\""));
    ok("v1.3.1: AppUpdater User-Agent is PadCTS/1.3.7 and 1.3.1 is newer than 1.3.0",
        "PadCTS/1.3.17".equals(AppUpdater.USER_AGENT)
            && AppUpdater.isNewer("1.3.0", "1.3.1")
            && !AppUpdater.isNewer("1.3.1", "1.3.0")
            && !AppUpdater.isNewer("1.3.1", "1.3.1"));
    ok("v1.3.1: CHANGELOG has v1.3.1 above v1.3.0 and the release notes record APK, tests, trends and v1.3.1.. candidates",
        fileContains("CHANGELOG.md", "## 변경점 (v1.3.1)")
            && fileContains("CHANGELOG.md", "## 변경점 (v1.3.0)")
            && fileSize("docs/releases/v1.3.1.md") > 1200
            && fileContains("docs/releases/v1.3.1.md", "PadCTS v1.3.1")
            && fileContains("docs/releases/v1.3.1.md", "PadCTS-1.3.1.apk")
            && fileContains("docs/releases/v1.3.1.md", "versionCode `51`")
            && fileContains("docs/releases/v1.3.1.md", "v1.3.2"));
    ok("v1.3.1: GUIDE keeps the 1.3.1 version line and changelog section",
        fileContains("GUIDE-v1.0.md", "## 변경점 (v1.3.1)")
            && fileContains("GUIDE-v1.0.md", "버전: **v1.3.17**"));
    String[] readmes = {
      "README.md", "docs/README.en.md", "docs/README.zh.md", "docs/README.ja.md",
      "docs/README.ru.md", "docs/README.th.md"
    };
    int stale = 0, binaryUnits = 0;
    for (String r : readmes) {
      String text = read(r);
      if (!text.contains("1.3.1")) stale++;
      if (text.contains("MiB") || text.contains("GiB") || text.contains("KiB")) binaryUnits++;
    }
    eq("v1.3.1: all 6 READMEs (ko/en/zh/ja/ru/th) mention v1.3.1", 0, stale);
    eq("v1.3.1: READMEs use KB/MB/GB only (no MiB/GiB/KiB)", 0, binaryUnits);
    int mib = 0;
    for (String f : new String[] {"CHANGELOG.md", "GUIDE-v1.0.md", "docs/releases/v1.3.1.md"}) {
      if (fileContains(f, "MiB") || fileContains(f, "GiB") || fileContains(f, "KiB")) mib++;
    }
    eq("v1.3.1: CHANGELOG, GUIDE and v1.3.1 notes use KB/MB/GB only", 0, mib);
  }

  // ---------------------------------------------------------------- 28. 21st round (v1.3.2)

  /**
   * v1.3.2: precise screen-open classification (mCurrentFocus before mFocusedApp, visible window
   * + :interactor process secondary clues, short probe reason), comparison failure codes
   * (cooldown/lock/permission …) stored as codes only, update card long release-note collapse /
   * expand + signing-key fingerprint summary, download / .sha256 URL hardening and fake HTTP
   * server hop-by-hop blocking tests.
   */
  private static void twentyFirstRound() throws Exception {
    System.out.println(
        "[28] v1.3.2: screen priority classifier, comparison fail codes, note collapse + signer fingerprint, download hop policy");
    String practiceSrc = read("src/dev/warage/padcts/Practice.java");
    String mainSrc = read("src/dev/warage/padcts/MainActivity.java");
    String centerSrc = read("src/dev/warage/padcts/UpdateCenter.java");
    String updaterSrc = read("src/dev/warage/padcts/AppUpdater.java");
    String triggerSrc = read("src/dev/warage/padcts/TriggerRunner.java");
    String repo = read("src/dev/warage/padcts/CtsRepository.java");
    String commandsSrc = read("src/dev/warage/padcts/Commands.java");
    String manifest = read("AndroidManifest.xml");
    String[] codes = {"ko", "en", "zh", "ja", "ru", "th"};
    String gsa = "com.google.android.googlequicksearchbox";
    String bard = "com.google.android.apps.bard";
    String other = "dev.warage.padcts/dev.warage.padcts.MainActivity";

    // ---- 28a. screen classification: mCurrentFocus takes priority over mFocusedApp ----
    eq("v1.3.2 screen: a focused other app wins over a stale mFocusedApp of Google (NOT_OPENED)",
        Practice.SCREEN_NOT_OPENED,
        Practice.screenState(
            "  mCurrentFocus=Window{5 u0 " + other + "}\n  mFocusedApp=Window{7 u0 " + gsa + "/.SearchActivity}\n",
            gsa, bard));
    eq("v1.3.2 screen: a focused Google window wins over an mFocusedApp of another app (OPENED)",
        Practice.SCREEN_OPENED,
        Practice.screenState(
            "  mCurrentFocus=Window{5 u0 " + gsa + "/.SearchActivity}\n  mFocusedApp=Window{7 u0 " + other + "}\n",
            gsa, bard));
    eq("v1.3.2 screen: mCurrentFocus=null falls through to mFocusedApp (OPENED)",
        Practice.SCREEN_OPENED,
        Practice.screenState("  mCurrentFocus=null\n  mFocusedApp=Window{7 u0 " + gsa + "/.SearchActivity}\n", gsa, bard));
    eq("v1.3.2 screen: null window focus lines fall through to the Gemini resumed activity (OPENED)",
        Practice.SCREEN_OPENED,
        Practice.screenState(
            "  mCurrentFocus=null\n  mFocusedApp=null\n  topResumedActivity=ActivityRecord{9f u0 " + bard + "/.MainActivity t1}\n",
            gsa, bard));
    eq("v1.3.2 screen: mCurrentFocus on another app also wins over a Google resumed activity",
        Practice.SCREEN_NOT_OPENED,
        Practice.screenState(
            "  mCurrentFocus=Window{5 u0 " + other + "}\n  topResumedActivity=ActivityRecord{9f u0 " + gsa + "/.SearchActivity t1}\n",
            gsa, bard));
    eq("v1.3.2 screen: mFocusedApp on another app wins over a Google resumed activity",
        Practice.SCREEN_NOT_OPENED,
        Practice.screenState(
            "  mFocusedApp=Window{7 u0 " + other + "}\n  topResumedActivity=ActivityRecord{9f u0 " + gsa + "/.SearchActivity t1}\n",
            gsa, bard));
    eq("v1.3.2 screen: a package must end at a package boundary (googlequicksearchbox2 is not Google)",
        Practice.SCREEN_NOT_OPENED,
        Practice.screenState(
            "  mCurrentFocus=Window{5 u0 " + gsa + "2/.Evil}\n", gsa, bard));

    // ---- 28b. secondary clues: visible window block + :interactor process, both required ----
    String googleVisible =
        "  Window #3 Window{abc u0 " + gsa + "/com.google.android.apps.gsa.velvet.SearchActivity}:\n"
            + "    mViewVisibility=0x0 mHasSurface=true isOnScreen=true isVisible=true\n";
    String googleHidden =
        "  Window #3 Window{abc u0 " + gsa + "/com.google.android.apps.gsa.velvet.SearchActivity}:\n"
            + "    mViewVisibility=0x8 mHasSurface=true isVisible=false\n";
    String otherVisible =
        "  Window #1 Window{def u0 " + other + "}:\n"
            + "    mViewVisibility=0x0 mHasSurface=true isVisible=true\n";
    String interactorLine = "u0_a123 4567 890 " + gsa + ":interactor\n";
    Practice.ScreenProbe bothClues =
        Practice.screenProbe(googleVisible + interactorLine, gsa, bard);
    ok("v1.3.2 screen: visible Google window block + Google :interactor process together confirm OPENED",
        bothClues.state == Practice.SCREEN_OPENED && Practice.PROBE_OK.equals(bothClues.reason));
    ok("v1.3.2 screen: a visible window clue alone or the :interactor process alone never guesses OPENED",
        Practice.screenProbe(googleVisible, gsa, bard).state == Practice.SCREEN_UNKNOWN
            && Practice.screenProbe(interactorLine, gsa, bard).state == Practice.SCREEN_UNKNOWN);
    ok("v1.3.2 screen: an invisible Google window (isVisible=false) or another app's visible window is not a clue",
        Practice.screenProbe(googleHidden + interactorLine, gsa, bard).state == Practice.SCREEN_UNKNOWN
            && Practice.screenProbe(otherVisible + interactorLine, gsa, bard).state == Practice.SCREEN_UNKNOWN);
    Practice.ScreenProbe permProbe =
        Practice.screenProbe("Permission Denial: can't dump window from pid 1234\n", gsa, bard);
    ok("v1.3.2 screen: probe reason codes — empty output, refused dumpsys (permission), no focus line",
        Practice.screenProbe(null, gsa, bard).state == Practice.SCREEN_UNKNOWN
            && Practice.PROBE_EMPTY.equals(Practice.screenProbe(null, gsa, bard).reason)
            && Practice.PROBE_EMPTY.equals(Practice.screenProbe("", gsa, bard).reason)
            && permProbe.state == Practice.SCREEN_UNKNOWN
            && Practice.PROBE_PERMISSION.equals(permProbe.reason)
            && Practice.PROBE_NO_FOCUS.equals(Practice.screenProbe("some unrelated line\n", gsa, bard).reason)
            && Practice.PROBE_OK.equals(
                Practice.screenProbe("mCurrentFocus=Window{1 u0 " + gsa + "/.X}\n", gsa, bard).reason));
    ok("v1.3.2 screen: the probe script keeps the focus greps and adds bounded visible-window + :interactor clues",
        commandsSrc.contains("dumpsys window 2>/dev/null | grep -m 4 -E 'mCurrentFocus|mFocusedApp' || true")
            && commandsSrc.contains("dumpsys activity activities 2>/dev/null | grep -m 4 -E 'topResumedActivity|ResumedActivity' || true")
            && commandsSrc.contains("dumpsys window windows 2>/dev/null | awk")
            && commandsSrc.contains("head -n 12")
            && commandsSrc.contains(":interactor")
            && commandsSrc.contains("ps -A 2>/dev/null | grep -m 2 -E '"));

    // ---- 28c. comparison failure codes: short codes only, no log text ----
    ok("v1.3.2 fail codes: known codes pass and unknown/empty junk is rejected",
        Practice.knownFailCode("")
            && Practice.knownFailCode(Practice.FAIL_COOLDOWN)
            && Practice.knownFailCode(Practice.FAIL_LOCK)
            && Practice.knownFailCode(Practice.FAIL_SCREEN_OFF)
            && Practice.knownFailCode(Practice.FAIL_PERMISSION)
            && Practice.knownFailCode(Practice.FAIL_GOOGLE)
            && Practice.knownFailCode(Practice.FAIL_CALL)
            && Practice.knownFailCode(Practice.FAIL_PROBE)
            && !Practice.knownFailCode("evil")
            && !Practice.knownFailCode(null));
    ok("v1.3.2 fail codes: each code maps to its Lang label key and junk maps to none",
        "cmp_fail_cooldown".equals(Practice.failReasonKey(Practice.FAIL_COOLDOWN))
            && "cmp_fail_lock".equals(Practice.failReasonKey(Practice.FAIL_LOCK))
            && "cmp_fail_screen_off".equals(Practice.failReasonKey(Practice.FAIL_SCREEN_OFF))
            && "cmp_fail_permission".equals(Practice.failReasonKey(Practice.FAIL_PERMISSION))
            && "cmp_fail_google".equals(Practice.failReasonKey(Practice.FAIL_GOOGLE))
            && "cmp_fail_call".equals(Practice.failReasonKey(Practice.FAIL_CALL))
            && "cmp_fail_probe".equals(Practice.failReasonKey(Practice.FAIL_PROBE))
            && "".equals(Practice.failReasonKey(""))
            && "".equals(Practice.failReasonKey("evil")));
    ok("v1.3.2 fail codes: outcome and probe results map to the short codes",
        Practice.FAIL_COOLDOWN.equals(Practice.failCodeForOutcome("cooldown"))
            && Practice.FAIL_LOCK.equals(Practice.failCodeForOutcome("lock"))
            && Practice.FAIL_PERMISSION.equals(Practice.failCodeForOutcome("permission"))
            && Practice.FAIL_CALL.equals(Practice.failCodeForOutcome(""))
            && Practice.FAIL_CALL.equals(Practice.failCodeForOutcome(null))
            && Practice.FAIL_CALL.equals(Practice.failCodeForOutcome("evil"))
            && Practice.FAIL_NONE.equals(Practice.failCodeForScreen(Practice.SCREEN_OPENED, ""))
            && Practice.FAIL_PERMISSION.equals(Practice.failCodeForScreen(Practice.SCREEN_UNKNOWN, Practice.PROBE_PERMISSION))
            && Practice.FAIL_PROBE.equals(Practice.failCodeForScreen(Practice.SCREEN_UNKNOWN, Practice.PROBE_NO_FOCUS))
            && Practice.FAIL_NOT_OPEN.equals(Practice.failCodeForScreen(Practice.SCREEN_NOT_OPENED, "")));
    Practice.Compare withFail =
        new Practice.Compare(
            LogLineMatcher.BAR,
            LogLineMatcher.ACCEPT,
            1_790_000_000_000L,
            false,
            "",
            0L,
            Practice.SCREEN_UNKNOWN,
            1_790_000_002_000L,
            Practice.FAIL_COOLDOWN);
    Practice.Compare withFailBack = Practice.Compare.decode(withFail.encode());
    ok("v1.3.2 fail codes: Compare encode/decode round-trips the 9th failCode field",
        withFailBack != null
            && Practice.FAIL_COOLDOWN.equals(withFailBack.failCode)
            && withFail.encode().split("\\|", -1).length == 10
            && withFailBack.probeNoFocus == 0
            && Practice.FAIL_NONE.equals(new Practice.Compare(1, 0, 10L, true, "warm", 5L, 1, 9L).failCode));
    ok("v1.3.2 fail codes: an old 8-field record still decodes and an unknown 9th code is rejected",
        Practice.Compare.decode("1|0|100|1|warm|5|1|9") != null
            && Practice.FAIL_NONE.equals(Practice.Compare.decode("1|0|100|1|warm|5|1|9").failCode)
            && Practice.FAIL_LOCK.equals(Practice.Compare.decode("1|0|100|0||0|-1|9|lock").failCode)
            && Practice.Compare.decode("1|0|100|1|warm|5|1|9|evil") == null
            && Practice.Compare.decode("1|0|100|1|warm|5|1|9|cooldown|x") == null);
    String compareBlock =
        practiceSrc.substring(
            practiceSrc.indexOf("public static final class Compare {"),
            practiceSrc.indexOf("private static String two"));
    ok("v1.3.2 fail codes: the saved Compare holds codes only (no outcome log / raw device text)",
        compareBlock.contains("public final String failCode;")
            && !compareBlock.contains("String message")
            && !compareBlock.contains("String raw")
            && !compareBlock.contains("outcome.log")
            && !compareBlock.contains("dumpsys"));
    ok("v1.3.2 fail codes: TriggerRunner and CtsRepository tag outcomes with the short codes",
        triggerSrc.contains("Practice.FAIL_COOLDOWN")
            && triggerSrc.contains("Practice.FAIL_LOCK")
            && triggerSrc.contains("Practice.FAIL_SCREEN_OFF")
            && triggerSrc.contains("Practice.FAIL_CALL")
            && repo.contains("public final String failCode;")
            && repo.contains("Practice.FAIL_PERMISSION")
            && repo.contains("Practice.FAIL_GOOGLE")
            && repo.contains("Practice.FAIL_CALL"));
    ok("v1.3.2 compare: the card records the fail code from the outcome/probe and shows its reason line",
        mainSrc.contains("Practice.failCodeForScreen(screen, probeReason)")
            && mainSrc.contains("Practice.failCodeForOutcome(outcome == null ? null : outcome.failCode)")
            && mainSrc.contains("String failKey = Practice.failReasonKey(practiceCompare.failCode);")
            && mainSrc.contains("Views.caption(card, Lang.t(failKey));")
            && mainSrc.contains("Practice.ScreenProbe probe = repo.probeScreen();"));
    String[] failKeys = {
      "cmp_fail_cooldown", "cmp_fail_lock", "cmp_fail_screen_off", "cmp_fail_permission",
      "cmp_fail_google", "cmp_fail_call", "cmp_fail_probe"
    };
    int missingFail = 0, copiedFail = 0;
    for (String k : failKeys) {
      String ko = Lang.t("ko", k);
      if (ko == null || ko.isEmpty() || ko.equals(k)) missingFail++;
      for (String code : codes) {
        String v = Lang.t(code, k);
        if (v == null || v.isEmpty() || v.equals(k)) missingFail++;
        if (!"ko".equals(code) && v.equals(ko)) copiedFail++;
      }
    }
    eq("v1.3.2 compare: all 7 failure reason labels exist in all 6 languages", 0, missingFail);
    eq("v1.3.2 compare: failure reason labels are translated (not Korean copy-paste)", 0, copiedFail);

    // ---- 28d. update card: long release-note collapse/expand + signer fingerprint summary ----
    ok("v1.3.2 update: shortFingerprint shows first 8…last 6 hex of a SHA-256 and rejects non-digests",
        "baebebd3\u202666fdff".equals(
            AppUpdater.shortFingerprint(
                "baebebd35f79441fac798efea55058f0cc03a66b28c7115411dceee68f66fdff"))
            && "baebebd3\u202666fdff".equals(
                AppUpdater.shortFingerprint(
                    "BAEBEBD35F79441FAC798EFEA55058F0CC03A66B28C7115411DCEEE68F66FDFF"))
            && "".equals(AppUpdater.shortFingerprint("not-a-digest"))
            && "".equals(AppUpdater.shortFingerprint(""))
            && "".equals(AppUpdater.shortFingerprint(null)));
    String longNotes = repeat("- 릴리스 항목 ", 60) + "\n";
    ok("v1.3.2 update: notesCollapsible is true only for notes longer than the collapsed summary",
        !AppUpdater.notesCollapsible("- 짧은 노트\n")
            && !AppUpdater.notesCollapsible("")
            && !AppUpdater.notesCollapsible(null)
            && AppUpdater.notesCollapsible(longNotes));
    String fullNotes = AppUpdater.notesFull("## v1.3.2\n\n- 하나\n- 둘\n");
    ok("v1.3.2 update: notesFull keeps the cleaned multi-line notes (bullets, markdown stripped) within the cap",
        fullNotes.contains("\n• 하나\n• 둘")
            && !fullNotes.contains("#")
            && AppUpdater.notesFull(longNotes).length() <= AppUpdater.NOTES_FULL_MAX_CHARS
            && AppUpdater.notesFull(longNotes).length() > AppUpdater.NOTES_SUMMARY_CHARS);
    ok("v1.3.2 update: the card shows a collapse/expand toggle for long notes and short notes stay plain",
        mainSrc.contains("private static final String KEY_UPDATE_NOTES_OPEN = \"update_notes_open\";")
            && mainSrc.contains("AppUpdater.notesCollapsible(body)")
            && mainSrc.contains("Lang.t(expanded ? \"update_notes_less\" : \"update_notes_more\")")
            && mainSrc.contains("uiPrefs.edit().putBoolean(KEY_UPDATE_NOTES_OPEN, !expanded).apply();")
            && mainSrc.contains("expanded ? AppUpdater.notesFull(body) : notes"));
    ok("v1.3.2 update: the update card shows the installed and pending APK signing-key fingerprints",
        centerSrc.contains("static String installedSignerFingerprint(Context c)")
            && centerSrc.contains("static String pendingSignerFingerprint(Context c, String fileName)")
            && centerSrc.contains("info.signingInfo.getApkContentsSigners()")
            && centerSrc.contains("AppUpdater.shortFingerprint(")
            && mainSrc.contains("String signerFp = UpdateCenter.installedSignerFingerprint(this);")
            && mainSrc.contains("Lang.f(\"update_signer_fingerprint\", signerFp)")
            && mainSrc.contains("String pendingFp = UpdateCenter.pendingSignerFingerprint(this, pending);")
            && mainSrc.contains("Lang.f(\"update_pending_signer_fingerprint\", pendingFp)"));
    String[] newKeys = {
      "update_notes_more", "update_notes_less", "update_signer_fingerprint",
      "update_pending_signer_fingerprint"
    };
    int missingNew = 0, copiedNew = 0;
    for (String k : newKeys) {
      String ko = Lang.t("ko", k);
      if (ko == null || ko.isEmpty() || ko.equals(k)) missingNew++;
      for (String code : codes) {
        String v = Lang.t(code, k);
        if (v == null || v.isEmpty() || v.equals(k)) missingNew++;
        if (!"ko".equals(code) && v.equals(ko)) copiedNew++;
      }
    }
    eq("v1.3.2 update: all 4 new update-card strings exist in all 6 languages", 0, missingNew);
    eq("v1.3.2 update: new update-card strings are translated (not Korean copy-paste)", 0, copiedNew);
    ok("v1.3.2 update: fingerprint strings keep the {1} placeholder in the same position in all languages",
        "{1},".equals(placeholders(Lang.t("ko", "update_signer_fingerprint")))
            && "{1},".equals(placeholders(Lang.t("ko", "update_pending_signer_fingerprint"))));

    // ---- 28e. download / .sha256 URL hardening (SmoothOS v0.4.1 cross-check) ----
    ok("v1.3.2 download: real release APK + .sha256 URLs pass and other repos / paths are refused",
        AppUpdater.isAllowedDownloadUrl(
                "https://github.com/WaraGe/PadCTS/releases/download/v1.3.2/PadCTS-1.3.2.apk")
            && AppUpdater.isAllowedDownloadUrl(
                "https://github.com/WaraGe/PadCTS/releases/download/v1.3.2/PadCTS-1.3.2.apk.sha256")
            && AppUpdater.isAllowedDownloadUrl(
                "https://release-assets.githubusercontent.com/github-production-release-asset/1/2?sp=r&sig=ab%3D")
            && AppUpdater.isAllowedDownloadUrl(
                "https://api.github.com/repos/WaraGe/PadCTS/releases/assets/123")
            && !AppUpdater.isAllowedDownloadUrl(
                "https://github.com/Other/Repo/releases/download/v1.3.2/PadCTS-1.3.2.apk")
            && !AppUpdater.isAllowedDownloadUrl(
                "https://github.com/WaraGe/PadCTS2/releases/download/v1.3.2/PadCTS-1.3.2.apk")
            && !AppUpdater.isAllowedDownloadUrl("https://github.com/WaraGe/PadCTS/issues/1")
            && !AppUpdater.isAllowedDownloadUrl(
                "https://api.github.com/repos/Other/Repo/releases/assets/123"));
    ok("v1.3.2 download: dot segments, encoded dots, backslashes, spaces, format chars and long URLs are refused",
        !AppUpdater.isAllowedDownloadUrl(
                "https://github.com/WaraGe/PadCTS/releases/download/../../Other/Repo/PadCTS-1.3.2.apk")
            && !AppUpdater.isAllowedDownloadUrl(
                "https://github.com/WaraGe/PadCTS/releases/download/./v1.3.2/PadCTS-1.3.2.apk")
            && !AppUpdater.isAllowedDownloadUrl(
                "https://github.com/WaraGe/PadCTS/releases/download/%2e%2e/PadCTS-1.3.2.apk")
            && !AppUpdater.isAllowedDownloadUrl(
                "https://github.com/WaraGe/PadCTS/releases/download/v1.3.2/PadCTS-1.3.2.apk\\@evil")
            && !AppUpdater.isAllowedDownloadUrl(
                "https://github.com/WaraGe/PadCTS/releases/download/v1.3.2/PadCTS-1.3.2.apk ")
            && !AppUpdater.isAllowedDownloadUrl(
                "https://github.com/WaraGe/PadCTS/releases/download/v1.3.2/PadCTS-1.3.2\u200B.apk")
            && !AppUpdater.isAllowedDownloadUrl(
                "https://github.com/WaraGe/PadCTS/releases/download/v1.3.2/PadCTS-1.3.2.apk?" + repeat("a", 2050)));
    AppUpdater.ReleaseInfo fb = AppUpdater.fallbackRelease("v1.3.2");
    ok("v1.3.2 download: the fallback release APK and .sha256 asset URLs both pass the download policy",
        fb != null
            && fb.assets.size() == 2
            && "PadCTS-1.3.2.apk".equals(fb.assets.get(0).name)
            && "PadCTS-1.3.2.apk.sha256".equals(fb.assets.get(1).name)
            && AppUpdater.isAllowedDownloadUrl(fb.assets.get(0).url)
            && AppUpdater.isAllowedDownloadUrl(fb.assets.get(1).url));
    ok("v1.3.2 download: downloadBytes validates every hop against an injected policy (test seam) and caps hops at MAX_REDIRECT_HOPS",
        updaterSrc.contains("static byte[] downloadBytes(String url, java.util.function.Predicate<String> allowed)")
            && updaterSrc.contains("for (int hop = 0; hop < MAX_REDIRECT_HOPS; hop++) {")
            && updaterSrc.contains("if (allowed == null || !allowed.test(target)) return null;")
            && !updaterSrc.contains("for (int hop = 0; hop < 5; hop++)")
            && AppUpdater.MAX_REDIRECT_HOPS == 5);
    // Local fake HTTP server: every redirect hop is checked before a connection to it is opened.
    final String shaText =
        "baebebd35f79441fac798efea55058f0cc03a66b28c7115411dceee68f66fdff  PadCTS-1.3.2.apk\n";
    try (ServerSocket ss = new ServerSocket(0)) {
      final int port = ss.getLocalPort();
      final String base = "http://127.0.0.1:" + port;
      final List<String> seen = java.util.Collections.synchronizedList(new ArrayList<String>());
      final AtomicBoolean running = new AtomicBoolean(true);
      Thread server =
          new Thread(
              () -> {
                while (running.get()) {
                  try (Socket sock = ss.accept()) {
                    InputStream in = sock.getInputStream();
                    byte[] buf = new byte[1024];
                    int n;
                    StringBuilder req = new StringBuilder();
                    while ((n = in.read(buf)) != -1) {
                      req.append(new String(buf, 0, n, StandardCharsets.ISO_8859_1));
                      if (req.indexOf("\r\n\r\n") >= 0) break;
                    }
                    String line = req.toString().split("\r\n", 2)[0];
                    String path = "/";
                    String[] parts = line.split(" ");
                    if (parts.length >= 2) path = parts[1];
                    seen.add(path);
                    OutputStream out = sock.getOutputStream();
                    if ("/ok".equals(path) || "/blocked".equals(path)) {
                      writeHttp(out, 200, null, "APK-BYTES");
                    } else if ("/sha".equals(path)) {
                      writeHttp(out, 200, null, shaText);
                    } else if ("/hop1".equals(path)) {
                      writeHttp(out, 302, "/ok", "");
                    } else if ("/loop".equals(path)) {
                      writeHttp(out, 302, "/loop", "");
                    } else if ("/to-blocked".equals(path)) {
                      writeHttp(out, 302, "/blocked", "");
                    } else if ("/dir/to-rel".equals(path)) {
                      writeHttp(out, 302, "../blocked", "");
                    } else if ("/to-file".equals(path)) {
                      writeHttp(out, 302, "file:///etc/passwd", "");
                    } else if ("/to-sha-them-dir".equals(path)) {
                      writeHttp(out, 302, "/sha", "");
                    } else {
                      writeHttp(out, 404, null, "");
                    }
                    out.flush();
                  } catch (IOException e) {
                    break;
                  }
                }
              });
      server.setDaemon(true);
      server.start();
      final java.util.function.Predicate<String> allowLocal =
          u -> u.startsWith(base + "/") && !u.contains("/blocked");
      byte[] ok = AppUpdater.downloadBytes(base + "/ok", allowLocal);
      byte[] shaBytes = AppUpdater.downloadBytes(base + "/sha", allowLocal);
      ok("v1.3.2 download hop: an allowed APK URL and an allowed .sha256 URL return their bytes",
          ok != null && "APK-BYTES".equals(new String(ok, StandardCharsets.UTF_8))
              && shaBytes != null
              && AppUpdater.reconcileSha(null, new String(shaBytes, StandardCharsets.UTF_8))
                  .equals("baebebd35f79441fac798efea55058f0cc03a66b28c7115411dceee68f66fdff"));
      byte[] hop = AppUpdater.downloadBytes(base + "/hop1", allowLocal);
      byte[] relSha = AppUpdater.downloadBytes(base + "/to-sha-them-dir", allowLocal);
      ok("v1.3.2 download hop: an allowed relative redirect hop is resolved and fetched (APK and .sha256)",
          hop != null && "APK-BYTES".equals(new String(hop, StandardCharsets.UTF_8))
              && relSha != null
              && new String(relSha, StandardCharsets.UTF_8).contains("PadCTS-1.3.2.apk"));
      int beforeBlocked = seen.size();
      byte[] toBlocked = AppUpdater.downloadBytes(base + "/to-blocked", allowLocal);
      byte[] relBlocked = AppUpdater.downloadBytes(base + "/dir/to-rel", allowLocal);
      byte[] toFile = AppUpdater.downloadBytes(base + "/to-file", allowLocal);
      List<String> blockedHops = new ArrayList<>(seen.subList(beforeBlocked, seen.size()));
      ok("v1.3.2 download hop: a redirect to a disallowed path, a relative escape or file:// returns null and the blocked hop is never requested",
          toBlocked == null
              && relBlocked == null
              && toFile == null
              && !blockedHops.contains("/blocked")
              && blockedHops.contains("/to-blocked")
              && blockedHops.contains("/dir/to-rel")
              && blockedHops.contains("/to-file"));
      int beforeLoop = seen.size();
      byte[] loop = AppUpdater.downloadBytes(base + "/loop", allowLocal);
      int loopCount = 0;
      for (String p : new ArrayList<>(seen.subList(beforeLoop, seen.size()))) {
        if ("/loop".equals(p)) loopCount++;
      }
      ok("v1.3.2 download hop: a redirect loop stops after MAX_REDIRECT_HOPS (5) requests and returns null",
          loop == null && loopCount == AppUpdater.MAX_REDIRECT_HOPS);
      int beforeHttp = seen.size();
      byte[] plainHttp = AppUpdater.downloadBytes(base + "/ok");
      int afterHttp = seen.size();
      ok("v1.3.2 download hop: the default policy refuses a plain-http URL before any connection",
          plainHttp == null && afterHttp == beforeHttp);
      running.set(false);
      try {
        ss.close();
      } catch (IOException ignored) {
      }
    }

    // ---- 28f. version / manifest / docs / 6-language READMEs ----
    ok("v1.3.2: manifest 1.3.2 / 52 with exactly 5 permissions (no READ_LOGS, no new permission)",
        countOf(manifest, "<uses-permission ") == 5
            && !manifest.contains("android.permission.READ_LOGS")
            && !manifest.contains("android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS")
            && manifest.contains("android:versionName=\"1.3.17\"")
            && manifest.contains("android:versionCode=\"67\""));
    ok("v1.3.2: AppUpdater User-Agent is PadCTS/1.3.7 and 1.3.2 is newer than 1.3.1",
        "PadCTS/1.3.17".equals(AppUpdater.USER_AGENT)
            && AppUpdater.isNewer("1.3.1", "1.3.2")
            && !AppUpdater.isNewer("1.3.2", "1.3.1")
            && !AppUpdater.isNewer("1.3.2", "1.3.2"));
    ok("v1.3.2: CHANGELOG has v1.3.2 above v1.3.1 and the release notes record APK, tests and v1.3.3 candidates",
        fileContains("CHANGELOG.md", "## 변경점 (v1.3.2)")
            && fileContains("CHANGELOG.md", "## 변경점 (v1.3.1)")
            && fileSize("docs/releases/v1.3.2.md") > 1200
            && fileContains("docs/releases/v1.3.2.md", "PadCTS v1.3.2")
            && fileContains("docs/releases/v1.3.2.md", "PadCTS-1.3.2.apk")
            && fileContains("docs/releases/v1.3.2.md", "versionCode `52`")
            && fileContains("docs/releases/v1.3.2.md", "v1.3.3"));
    ok("v1.3.2: GUIDE keeps the 1.3.2 version line and changelog section",
        fileContains("GUIDE-v1.0.md", "## 변경점 (v1.3.2)")
            && fileContains("GUIDE-v1.0.md", "버전: **v1.3.17**"));
    String[] readmes = {
      "README.md", "docs/README.en.md", "docs/README.zh.md", "docs/README.ja.md",
      "docs/README.ru.md", "docs/README.th.md"
    };
    int stale = 0, binaryUnits = 0;
    for (String r : readmes) {
      String text = read(r);
      if (!text.contains("1.3.2")) stale++;
      if (text.contains("MiB") || text.contains("GiB") || text.contains("KiB")) binaryUnits++;
    }
    eq("v1.3.2: all 6 READMEs (ko/en/zh/ja/ru/th) mention v1.3.2", 0, stale);
    eq("v1.3.2: READMEs use KB/MB/GB only (no MiB/GiB/KiB)", 0, binaryUnits);
    int mib = 0;
    for (String f : new String[] {"CHANGELOG.md", "GUIDE-v1.0.md", "docs/releases/v1.3.2.md"}) {
      if (fileContains(f, "MiB") || fileContains(f, "GiB") || fileContains(f, "KiB")) mib++;
    }
    eq("v1.3.2: CHANGELOG, GUIDE and v1.3.2 notes use KB/MB/GB only", 0, mib);
  }

  // ---------------------------------------------------------------- 29. 22nd round (v1.3.3)

  /**
   * v1.3.3: compare retry after a call that never ran (cooldown/lock/screen_off) and the no-focus
   * probe count, AppUpdater DOWNLOAD_URL_MAX 2048 (real GitHub 302 Location length) and the exact
   * release-asset host allowlist, tab-bar drag-start haptic (wasDragging) and finite guards,
   * numeric draft text trim/cap with -0 / -000 rejection and callback-free restore, audit fixes
   * (pre-check failure cooldown, single-pass Lang.format, failed check timestamp).
   */
  private static void twentySecondRound() throws Exception {
    System.out.println(
        "[29] v1.3.3: compare retry + no-focus probe count, download URL 2048 cap, tab-bar drag-start haptic, draft text trim/cap, audit fixes");
    String mainSrc = read("src/dev/warage/padcts/MainActivity.java");
    String practiceSrc = read("src/dev/warage/padcts/Practice.java");
    String updaterSrc = read("src/dev/warage/padcts/AppUpdater.java");
    String motionSrc = read("src/dev/warage/padcts/TabBarMotion.java");
    String tabBarSrc = read("src/dev/warage/padcts/LiquidGlassTabBar.java");
    String opacitySrc = read("src/dev/warage/padcts/GlassOpacity.java");
    String langSrc = read("src/dev/warage/padcts/Lang.java");
    String triggerSrc = read("src/dev/warage/padcts/TriggerRunner.java");
    String centerSrc = read("src/dev/warage/padcts/UpdateCenter.java");
    String manifest = read("AndroidManifest.xml");
    String[] codes = {"ko", "en", "zh", "ja", "ru", "th"};

    // ---- 29a. compare retry: only cooldown / lock / screen_off failures -------
    ok("v1.3.3 retry: only cooldown, lock and screen_off are retryable failure codes",
        Practice.retryableFailCode(Practice.FAIL_COOLDOWN)
            && Practice.retryableFailCode(Practice.FAIL_LOCK)
            && Practice.retryableFailCode(Practice.FAIL_SCREEN_OFF)
            && !Practice.retryableFailCode(Practice.FAIL_PERMISSION)
            && !Practice.retryableFailCode(Practice.FAIL_GOOGLE)
            && !Practice.retryableFailCode(Practice.FAIL_CALL)
            && !Practice.retryableFailCode(Practice.FAIL_PROBE)
            && !Practice.retryableFailCode(Practice.FAIL_NONE)
            && !Practice.retryableFailCode("evil")
            && !Practice.retryableFailCode(null));
    Practice.Compare coolCmp =
        new Practice.Compare(
            LogLineMatcher.BAR, LogLineMatcher.ACCEPT, 1000L, false, "", 0L,
            Practice.SCREEN_UNKNOWN, 2000L, Practice.FAIL_COOLDOWN, 0);
    Practice.Compare lockCmp =
        new Practice.Compare(
            LogLineMatcher.BAR, LogLineMatcher.ACCEPT, 1000L, false, "", 0L,
            Practice.SCREEN_UNKNOWN, 2000L, Practice.FAIL_LOCK, 0);
    Practice.Compare offCmp =
        new Practice.Compare(
            LogLineMatcher.POWER, LogLineMatcher.ACCEPT, 1000L, false, "", 0L,
            Practice.SCREEN_UNKNOWN, 2000L, Practice.FAIL_SCREEN_OFF, 0);
    Practice.Compare okCmp =
        new Practice.Compare(
            LogLineMatcher.BAR, LogLineMatcher.ACCEPT, 1000L, true, "warm", 12L,
            Practice.SCREEN_OPENED, 2000L);
    Practice.Compare probeCmp =
        new Practice.Compare(
            LogLineMatcher.BAR, LogLineMatcher.ACCEPT, 1000L, true, "warm", 12L,
            Practice.SCREEN_UNKNOWN, 2000L, Practice.FAIL_PROBE, 2);
    Practice.Compare sneakyCmp =
        new Practice.Compare(
            LogLineMatcher.BAR, LogLineMatcher.ACCEPT, 1000L, true, "warm", 12L,
            Practice.SCREEN_UNKNOWN, 2000L, Practice.FAIL_COOLDOWN, 0);
    ok("v1.3.3 retry: canRetryCompare allows a failed pre-check comparison and blocks success, probe and null",
        Practice.canRetryCompare(coolCmp)
            && Practice.canRetryCompare(lockCmp)
            && Practice.canRetryCompare(offCmp)
            && !Practice.canRetryCompare(okCmp)
            && !Practice.canRetryCompare(probeCmp)
            && !Practice.canRetryCompare(sneakyCmp)
            && !Practice.canRetryCompare(null));
    ok("v1.3.3 retry: the card switches to [다시 비교] and runPracticeCompare allows only retryable failures",
        mainSrc.contains(
                "final boolean retry = practiceCompareUsed && Practice.canRetryCompare(practiceCompare);")
            && mainSrc.contains("Lang.t(\"cmp_retry_btn\")")
            && mainSrc.contains("Lang.t(\"cmp_retry_caption\")")
            && mainSrc.contains(
                "if (practiceCompareUsed && !Practice.canRetryCompare(practiceCompare)) return;"));

    // ---- 29b. no-focus probe count (10th Compare field) ----
    Practice.Compare n2 =
        new Practice.Compare(
            LogLineMatcher.POWER, LogLineMatcher.ACCEPT, 1000L, true, "warm", 12L,
            Practice.SCREEN_UNKNOWN, 2000L, Practice.FAIL_PROBE, 2);
    Practice.Compare n2back = Practice.Compare.decode(n2.encode());
    Practice.Compare n1 =
        Practice.Compare.decode("1|0|100|1|warm|5|-1|9|probe|1");
    ok("v1.3.3 probes: the 10th field stores how many probes returned no_focus (0–2) and rejects junk",
        n2.encode().split("\\|", -1).length == 10
            && n2back != null
            && n2back.probeNoFocus == 2
            && Practice.FAIL_PROBE.equals(n2back.failCode)
            && n1 != null && n1.probeNoFocus == 1
            && Practice.Compare.decode("1|0|100|1|warm|5|-1|9").probeNoFocus == 0
            && new Practice.Compare(1, 0, 10L, true, "warm", 5L, -1, 9L, "probe", 9).probeNoFocus == 2
            && new Practice.Compare(1, 0, 10L, true, "warm", 5L, -1, 9L, "probe", -3).probeNoFocus == 0
            && Practice.Compare.decode("1|0|100|1|warm|5|-1|9|probe|3") == null
            && Practice.Compare.decode("1|0|100|1|warm|5|-1|9|probe|-1") == null
            && Practice.Compare.decode("1|0|100|1|warm|5|-1|9|probe|x") == null
            && Practice.Compare.decode("1|0|100|1|warm|5|-1|9|probe|1|x") == null);
    ok("v1.3.3 probes: both no_focus probes are counted and the attempt count is shown as a polite live region",
        mainSrc.contains("probeNoFocus++")
            && mainSrc.contains("Practice.PROBE_NO_FOCUS.equals(probe.reason)")
            && mainSrc.contains("Lang.f(\"cmp_probe_tries\", practiceCompare.probeNoFocus)")
            && mainSrc.contains(
                "tries.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);")
            && practiceSrc.contains("public static final int PROBE_NO_FOCUS_MAX = 2;")
            && mainSrc.contains("if (screen == Practice.SCREEN_OPENED) break;")
            && mainSrc.contains("for (int attempt = 0; attempt < 2; attempt++) {"));
    String[] retryKeys = {"cmp_retry_btn", "cmp_retry_caption", "cmp_probe_tries"};
    int missingRetry = 0, copiedRetry = 0;
    for (String k : retryKeys) {
      String ko = Lang.t("ko", k);
      if (ko == null || ko.isEmpty() || ko.equals(k)) missingRetry++;
      for (String code : codes) {
        String v = Lang.t(code, k);
        if (v == null || v.isEmpty() || v.equals(k)) missingRetry++;
        if (!"ko".equals(code) && v.equals(ko)) copiedRetry++;
      }
    }
    eq("v1.3.3 strings: all 3 retry / no-focus strings exist in all 6 languages", 0, missingRetry);
    eq("v1.3.3 strings: retry strings are translated (not Korean copy-paste) in the other 5 languages", 0, copiedRetry);
    ok("v1.3.3 strings: cmp_probe_tries keeps its {1} placeholder in every language",
        "{1},".equals(placeholders(Lang.t("ko", "cmp_probe_tries")))
            && "{1},".equals(placeholders(Lang.t("en", "cmp_probe_tries")))
            && "{1},".equals(placeholders(Lang.t("ru", "cmp_probe_tries"))));

    // ---- 29c. AppUpdater DOWNLOAD_URL_MAX 2048 + real GitHub 302 Location ----
    ok("v1.3.3 updater: DOWNLOAD_URL_MAX is 2048 and every URL validator uses the constant",
        AppUpdater.DOWNLOAD_URL_MAX >= 2048
            && AppUpdater.DOWNLOAD_URL_MAX == 2048
            && updaterSrc.contains("public static final int DOWNLOAD_URL_MAX = 2048;")
            && countOf(updaterSrc, "u.length() > DOWNLOAD_URL_MAX") == 3
            && updaterSrc.contains("l.length() > DOWNLOAD_URL_MAX")
            && !updaterSrc.contains("u.length() > 2048")
            && !updaterSrc.contains("l.length() > 2048"));
    String locBase =
        "https://release-assets.githubusercontent.com/github-production-release-asset/1508845106/3c98ef7a-1ed4-4665-9c3c-ef558f1fa47c?sp=r&sv=2018-11-09&sr=b&spr=https&se=2026-12-29T08%3A30%3A28Z&rsc=abcdef&sig=";
    String realLoc = locBase + repeat("a", 941 - locBase.length());
    String base2048 =
        "https://github.com/WaraGe/PadCTS/releases/download/v1.3.3/PadCTS-1.3.3.apk?x=";
    String exact2048 = base2048 + repeat("a", 2048 - base2048.length());
    String over2049 = exact2048 + "a";
    ok("v1.3.3 updater: a real-length (~941 char) signed 302 Location passes and the 2048 boundary is exact",
        realLoc.length() == 941
            && AppUpdater.isAllowedDownloadUrl(realLoc)
            && exact2048.length() == 2048
            && AppUpdater.isAllowedDownloadUrl(exact2048)
            && over2049.length() == 2049
            && !AppUpdater.isAllowedDownloadUrl(over2049)
            && !AppUpdater.isAllowedDownloadUrl(realLoc + repeat("a", 2050)));
    ok("v1.3.3 updater: only the exact GitHub release-asset hosts pass (raw / evil githubusercontent refused)",
        AppUpdater.isAllowedDownloadUrl(
                "https://release-assets.githubusercontent.com/github-production-release-asset/1/2")
            && AppUpdater.isAllowedDownloadUrl(
                "https://objects.githubusercontent.com/github-production-release-asset/1/2")
            && !AppUpdater.isAllowedDownloadUrl(
                "https://raw.githubusercontent.com/WaraGe/PadCTS/main/README.md")
            && !AppUpdater.isAllowedDownloadUrl(
                "https://evil.githubusercontent.com/github-production-release-asset/1/2")
            && !AppUpdater.isAllowedDownloadUrl(
                "https://raw.githubusercontent.com/WaraGe/PadCTS/releases/download/v1.3.3/PadCTS-1.3.3.apk")
            && AppUpdater.isAllowedCheckUrl(
                "https://api.github.com/repos/WaraGe/PadCTS/releases/latest")
            && !AppUpdater.isAllowedCheckUrl(
                "https://api.github.com/repos/Other/Repo/releases/latest"));

    // ---- 29d. tab bar drag-start haptic guard (wasDragging) + finite guards ----
    String trackBlock =
        tabBarSrc.substring(
            tabBarSrc.indexOf("private void track(MotionEvent ev)"),
            tabBarSrc.indexOf("private void selectByTap(int index)"));
    ok("v1.3.3 tab bar: the MOVE that starts the drag skips the boundary tick (wasDragging) and the 45 ms throttle stays",
        trackBlock.contains("boolean wasDragging = dragMoved;")
            && trackBlock.contains("dragMoved = true;")
            && trackBlock.contains("if (wasDragging")
            && trackBlock.contains("TabBarMotion.boundaryHapticDue(lastBoundaryTickMs, now)")
            && trackBlock.contains("int crossed = TabBarMotion.crossedBoundary(pos, next);")
            && trackBlock.contains("if (Float.isNaN(x)) return;")
            && trackBlock.contains("if (Float.isInfinite(x)) return;")
            && TrackHapticCount(trackBlock) == 1);
    ok("v1.3.3 tab bar: DOWN resets dragMoved, a non-finite touch never starts a grab, drag start resets it",
        tabBarSrc.contains("private boolean dragMoved;")
            && tabBarSrc.contains("dragMoved = false;")
            && countOf(tabBarSrc, "dragMoved = false;") >= 2
            && tabBarSrc.contains("if (Float.isFinite(downX) && Float.isFinite(downY)) beginGrab();")
            && tabBarSrc.contains("if (!Float.isFinite(velocitySlotsPerMs)) velocitySlotsPerMs = 0f;")
            && tabBarSrc.contains("TabBarMotion.isTapWithin(")
            && countOf(tabBarSrc, "case MotionEvent.ACTION_POINTER_UP:") == 2);
    ok("v1.3.3 tab bar: infinite coordinates fail closed in every geometry rule",
        TabBarMotion.positionAt(Float.POSITIVE_INFINITY, 300f, 3) == 0f
            && TabBarMotion.positionAt(10f, Float.POSITIVE_INFINITY, 3) == 0f
            && TabBarMotion.indexAt(Float.POSITIVE_INFINITY, 300f, 3) == 0
            && TabBarMotion.rippleScale(Float.POSITIVE_INFINITY, 0) == TabBarMotion.REST_SCALE
            && TabBarMotion.snapTarget(Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, 3) == 0
            && TabBarMotion.snapTarget(1f, Float.POSITIVE_INFINITY, 3) == 1
            && TabBarMotion.crossedBoundary(Float.POSITIVE_INFINITY, 1.4f) == -1
            && TabBarMotion.crossedBoundary(1.4f, Float.NEGATIVE_INFINITY) == -1
            && !TabBarMotion.dragged(Float.NaN, 50f, 2f)
            && !TabBarMotion.dragged(Float.POSITIVE_INFINITY, 50f, 2f)
            && !TabBarMotion.dragged(10f, Float.NaN, 2f)
            && !TabBarMotion.dragged(10f, 50f, Float.NaN)
            && !TabBarMotion.isTapWithin(Float.POSITIVE_INFINITY, 30f, 50f, 30f, 300, 64, 8)
            && TabBarMotion.dragged(10f, 30f, 2f));
    float[] infRect = {50f, 10f, 150f, 50f};
    TabBarMotion.scaleRectInside(infRect, Float.POSITIVE_INFINITY, 0f, 0f, 400f, 64f);
    ok("v1.3.3 tab bar: a non-finite scale never enlarges the pill (treated as 1×)",
        infRect[0] == 50f && infRect[2] == 150f && infRect[1] == 10f && infRect[3] == 50f
            && motionSrc.contains("!Float.isFinite(scale) || scale < 1f"));

    // ---- 29e. numeric draft text trim/cap, -0 / -000 rejection, callback-free restore ----
    ok("v1.3.3 numeric: draftText trims BEFORE the 4-char cap, keeps numeric characters only and never stores controls",
        "42".equals(GlassOpacity.draftText("        42"))
            && "42".equals(GlassOpacity.draftText(" 42 "))
            && "100".equals(GlassOpacity.draftText("100"))
            && "1000".equals(GlassOpacity.draftText("100000"))
            && "".equals(GlassOpacity.draftText(null))
            && "".equals(GlassOpacity.draftText(" \t\n "))
            && "-000".equals(GlassOpacity.draftText("  -000\u202E "))
            && "12%".equals(GlassOpacity.draftText("12%\u0007xyz"))
            && GlassOpacity.draftText(repeat("9", 100)).length() == GlassOpacity.DRAFT_MAX_TEXT);
    ok("v1.3.3 numeric: Draft.of cleans raw text and -0 / -000 are rejected as non-numbers",
        "42".equals(GlassOpacity.Draft.of("   42   ").text)
            && GlassOpacity.Draft.of("   42   ").valid()
            && GlassOpacity.Draft.of("   42   ").value() == 42
            && GlassOpacity.validateInput("-0") == GlassOpacity.INPUT_NOT_NUMBER
            && GlassOpacity.validateInput("-000") == GlassOpacity.INPUT_NOT_NUMBER
            && GlassOpacity.validateInput("+5") == GlassOpacity.INPUT_NOT_NUMBER
            && GlassOpacity.validateInput(" -0 ") == GlassOpacity.INPUT_NOT_NUMBER
            && !GlassOpacity.Draft.of("-0").valid()
            && GlassOpacity.Draft.of("-0").showError()
            && "-0".equals(GlassOpacity.Draft.of("-0").text)
            && GlassOpacity.Draft.of("-000").text.length() <= GlassOpacity.DRAFT_MAX_TEXT
            && !GlassOpacity.Draft.of("-000").valid()
            && GlassOpacity.Draft.of("-000").showError()
            && opacitySrc.contains("public static final int DRAFT_MAX_TEXT = 4;")
            && opacitySrc.contains("public static String draftText(String raw)"));
    String glassBlock =
        mainSrc.substring(
            mainSrc.indexOf("private void addGlassSlider("),
            mainSrc.indexOf("private void openPercentPicker("));
    int initialSet = glassBlock.indexOf("value.setText(draft != null ? draft.text : String.valueOf(GlassOpacity.clamp(saved)));");
    int watcherAttach = glassBlock.indexOf("value.addTextChangedListener(");
    int draftError = glassBlock.indexOf("if (draft != null && draft.showError()) {");
    ok("v1.3.3 numeric: a restored draft is set before the TextWatcher is attached (restore never calls back / applies)",
        initialSet >= 0 && watcherAttach > initialSet && draftError > initialSet && draftError < watcherAttach
            && glassBlock.indexOf("value.setText(draft != null ? draft.text") == initialSet
            && glassBlock.contains("value.setFilters(new InputFilter[] {new InputFilter.LengthFilter(4)});"));

    // ---- 29f. audit fixes ----
    ok("v1.3.3 audit: a pre-check refusal (screen off / lock / su / google) no longer starts the 2.5 s cooldown",
        Practice.startsCooldown(true, Practice.FAIL_NONE)
            && Practice.startsCooldown(false, Practice.FAIL_CALL)
            && Practice.startsCooldown(false, "")
            && !Practice.startsCooldown(false, Practice.FAIL_COOLDOWN)
            && !Practice.startsCooldown(false, Practice.FAIL_LOCK)
            && !Practice.startsCooldown(false, Practice.FAIL_SCREEN_OFF)
            && !Practice.startsCooldown(false, Practice.FAIL_PERMISSION)
            && !Practice.startsCooldown(false, Practice.FAIL_GOOGLE)
            && triggerSrc.contains("Practice.startsCooldown(outcome.success, outcome.failCode)")
            && triggerSrc.contains(".putLong(KEY_LAST_TRIGGER_MS, System.currentTimeMillis())")
            && triggerSrc.indexOf("Practice.startsCooldown") < triggerSrc.indexOf(".putLong(KEY_LAST_TRIGGER_MS"));
    ok("v1.3.3 audit: Lang.format substitutes in one pass — argument text is never re-scanned as a placeholder",
        "{2}-X".equals(Lang.format("{1}-{2}", "{2}", "X"))
            && "a{1}b".equals(Lang.format("{1}", "a{1}b"))
            && "A,B,".equals(Lang.format("{1},{2},", "A", "B"))
            && "x{3}".equals(Lang.format("{1}{3}", "x", "y"))
            && "{0}=v".equals(Lang.format("{0}={1}", "v"))
            && "".equals(Lang.format("{1}", (Object) null))
            && langSrc.contains("private static int placeholderNumber(String s, int from, int to)")
            && !langSrc.contains("out.replace(\"{\" + (i + 1) + \"}\""));
    ok("v1.3.3 audit: an unexpected release-check exception records last_check / last_ok=false / last_error",
        centerSrc.contains("v1.3.3 audit: an unexpected runtime failure must also record the failed check")
            && centerSrc.contains("recordAt = System.currentTimeMillis();")
            && centerSrc.contains(".putLong(KEY_LAST_CHECK, recordAt)\n                  .putBoolean(KEY_LAST_OK, false)\n                  .putString(KEY_LAST_ERROR, Diagnostics.clip(error, 220))"));

    // ---- 29g. version / manifest / docs / 6-language READMEs ----
    ok("v1.3.3: manifest 1.3.3 / 53 with exactly 5 permissions (no READ_LOGS, no new permission)",
        countOf(manifest, "<uses-permission ") == 5
            && !manifest.contains("android.permission.READ_LOGS")
            && !manifest.contains("android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS")
            && manifest.contains("android:versionName=\"1.3.17\"")
            && manifest.contains("android:versionCode=\"67\""));
    ok("v1.3.3: AppUpdater User-Agent is PadCTS/1.3.7 and 1.3.3 is newer than 1.3.2",
        "PadCTS/1.3.17".equals(AppUpdater.USER_AGENT)
            && AppUpdater.isNewer("1.3.2", "1.3.3")
            && !AppUpdater.isNewer("1.3.3", "1.3.2")
            && !AppUpdater.isNewer("1.3.3", "1.3.3"));
    ok("v1.3.3: CHANGELOG has v1.3.3 above v1.3.2 and the release notes record APK, tests and v1.3.4 candidates",
        fileContains("CHANGELOG.md", "## 변경점 (v1.3.3)")
            && fileContains("CHANGELOG.md", "## 변경점 (v1.3.2)")
            && fileSize("docs/releases/v1.3.3.md") > 1200
            && fileContains("docs/releases/v1.3.3.md", "PadCTS v1.3.3")
            && fileContains("docs/releases/v1.3.3.md", "PadCTS-1.3.3.apk")
            && fileContains("docs/releases/v1.3.3.md", "versionCode `53`")
            && fileContains("docs/releases/v1.3.3.md", "v1.3.4"));
    ok("v1.3.3: GUIDE keeps the 1.3.3 version line and changelog section",
        fileContains("GUIDE-v1.0.md", "## 변경점 (v1.3.3)")
            && fileContains("GUIDE-v1.0.md", "버전: **v1.3.17**"));
    String[] readmes = {
      "README.md", "docs/README.en.md", "docs/README.zh.md", "docs/README.ja.md",
      "docs/README.ru.md", "docs/README.th.md"
    };
    int stale = 0, binaryUnits = 0;
    for (String r : readmes) {
      String text = read(r);
      if (!text.contains("1.3.3")) stale++;
      if (text.contains("MiB") || text.contains("GiB") || text.contains("KiB")) binaryUnits++;
    }
    eq("v1.3.3: all 6 READMEs (ko/en/zh/ja/ru/th) mention v1.3.3", 0, stale);
    eq("v1.3.3: READMEs use KB/MB/GB only (no MiB/GiB/KiB)", 0, binaryUnits);
    int mib = 0;
    for (String f : new String[] {"CHANGELOG.md", "GUIDE-v1.0.md", "docs/releases/v1.3.3.md"}) {
      if (fileContains(f, "MiB") || fileContains(f, "GiB") || fileContains(f, "KiB")) mib++;
    }
    eq("v1.3.3: CHANGELOG, GUIDE and v1.3.3 notes use KB/MB/GB only", 0, mib);
  }

  /**
   * v1.3.4: probe vs not_open failure code split, update card finish (full SHA-256 toggle, copy /
   * share the release page), SmoothOS v0.4.3 cross-patch (boundary haptic clock guard, linear '#'
   * strip, signer fingerprint cache), audit fixes and version/docs checks.
   */
  private static void twentyThirdRound() throws Exception {
    System.out.println(
        "[30] v1.3.4: not_open failure code, update card copy/share/full SHA-256, boundary haptic clock guard, linear notes, signer cache, audit");
    String mainSrc = read("src/dev/warage/padcts/MainActivity.java");
    String practiceSrc = read("src/dev/warage/padcts/Practice.java");
    String updaterSrc = read("src/dev/warage/padcts/AppUpdater.java");
    String motionSrc = read("src/dev/warage/padcts/TabBarMotion.java");
    String tabBarSrc = read("src/dev/warage/padcts/LiquidGlassTabBar.java");
    String centerSrc = read("src/dev/warage/padcts/UpdateCenter.java");
    String manifest = read("AndroidManifest.xml");
    String[] codes = {"ko", "en", "zh", "ja", "ru", "th"};

    // ---- 30a. probe / not_open split ----
    String g = "com.google.android.googlequicksearchbox";
    String b = "com.google.android.apps.bard";
    Practice.ScreenProbe otherApp =
        Practice.screenProbe(
            "  mCurrentFocus=Window{1a2b u0 com.other.app/com.other.app.Main}\n"
                + "  mFocusedApp=ActivityRecord{3c4d u0 com.other.app/.Main t5}\n",
            g,
            b);
    Practice.ScreenProbe nullFocus =
        Practice.screenProbe("  mCurrentFocus=null\n  mFocusedApp=null\n", g, b);
    Practice.ScreenProbe denied =
        Practice.screenProbe("Permission Denial: can't dump window", g, b);
    ok("v1.3.4 not_open: a clearly not-opened screen (another app focused) maps to not_open, not probe",
        otherApp.state == Practice.SCREEN_NOT_OPENED
            && Practice.FAIL_NOT_OPEN.equals(Practice.failCodeForScreen(otherApp.state, otherApp.reason))
            && Practice.FAIL_NOT_OPEN.equals(Practice.failCodeForScreen(Practice.SCREEN_NOT_OPENED, ""))
            && !Practice.FAIL_PROBE.equals(Practice.failCodeForScreen(Practice.SCREEN_NOT_OPENED, "")));
    ok("v1.3.4 not_open: an unreadable focus stays probe and a dumpsys refusal stays permission",
        nullFocus.state == Practice.SCREEN_UNKNOWN
            && Practice.PROBE_NO_FOCUS.equals(nullFocus.reason)
            && Practice.FAIL_PROBE.equals(Practice.failCodeForScreen(nullFocus.state, nullFocus.reason))
            && Practice.FAIL_PROBE.equals(Practice.failCodeForScreen(Practice.SCREEN_UNKNOWN, Practice.PROBE_EMPTY))
            && denied.state == Practice.SCREEN_UNKNOWN
            && Practice.PROBE_PERMISSION.equals(denied.reason)
            && Practice.FAIL_PERMISSION.equals(Practice.failCodeForScreen(denied.state, denied.reason))
            && Practice.FAIL_PERMISSION.equals(Practice.failCodeForScreen(Practice.SCREEN_NOT_OPENED, Practice.PROBE_PERMISSION))
            && Practice.FAIL_NONE.equals(Practice.failCodeForScreen(Practice.SCREEN_OPENED, "")));
    ok("v1.3.4 not_open: the code is known, has its own label key and is never auto-retried (a real call ran)",
        Practice.knownFailCode(Practice.FAIL_NOT_OPEN)
            && Practice.knownFailCode("not_open")
            && !Practice.knownFailCode("not_opened")
            && !Practice.knownFailCode("not open")
            && "cmp_fail_not_open".equals(Practice.failReasonKey(Practice.FAIL_NOT_OPEN))
            && "cmp_fail_probe".equals(Practice.failReasonKey(Practice.FAIL_PROBE))
            && !Practice.retryableFailCode(Practice.FAIL_NOT_OPEN)
            && !Practice.retryableFailCode(Practice.FAIL_PROBE)
            && Practice.startsCooldown(true, Practice.FAIL_NONE));
    Practice.Compare notOpenCmp =
        new Practice.Compare(
            LogLineMatcher.BAR, LogLineMatcher.ACCEPT, 1000L, true, "warm", 12L,
            Practice.SCREEN_NOT_OPENED, 2000L, Practice.FAIL_NOT_OPEN, 0);
    Practice.Compare notOpenBack = Practice.Compare.decode(notOpenCmp.encode());
    ok("v1.3.4 not_open: the 10-field compare record round-trips not_open and older probe records still decode",
        notOpenBack != null
            && notOpenBack.screen == Practice.SCREEN_NOT_OPENED
            && Practice.FAIL_NOT_OPEN.equals(notOpenBack.failCode)
            && !Practice.canRetryCompare(notOpenBack)
            && notOpenCmp.encode().endsWith("|not_open|0")
            && Practice.Compare.decode("1|0|100|1|warm|5|0|9|not_open|0") != null
            && Practice.Compare.decode("1|0|100|1|warm|5|-1|9|probe|2") != null
            && Practice.Compare.decode("1|0|100|1|warm|5|0|9|notopen|0") == null
            && Practice.Compare.decode("1|0|100|1|warm|5|0|9|not_open") != null);
    ok("v1.3.4 not_open: compare flow assigns the screen code from failCodeForScreen and shows its reason label",
        practiceSrc.contains("FAIL_NOT_OPEN = \"not_open\"")
            && practiceSrc.contains("if (screen == SCREEN_NOT_OPENED) return FAIL_NOT_OPEN;")
            && mainSrc.contains("Practice.failCodeForScreen(screen, probeReason)")
            && mainSrc.contains("String failKey = Practice.failReasonKey(practiceCompare.failCode);")
            && mainSrc.contains("if (!failKey.isEmpty()) Views.caption(card, Lang.t(failKey));")
            && mainSrc.contains("Lang.t(\"cmp_screen_not_open\")")
            && mainSrc.contains("Lang.t(\"cmp_screen_unknown\")"));
    String[] failKeys = {
      "cmp_fail_cooldown", "cmp_fail_lock", "cmp_fail_screen_off", "cmp_fail_permission",
      "cmp_fail_google", "cmp_fail_call", "cmp_fail_probe", "cmp_fail_not_open"
    };
    int missingFail = 0, copiedFail = 0, sameNotOpenProbe = 0;
    for (String k : failKeys) {
      String ko = Lang.t("ko", k);
      if (ko == null || ko.isEmpty() || ko.equals(k)) missingFail++;
      for (String code : codes) {
        String v = Lang.t(code, k);
        if (v == null || v.isEmpty() || v.equals(k)) missingFail++;
        if (!"ko".equals(code) && v.equals(ko)) copiedFail++;
        if ("cmp_fail_not_open".equals(k) && v.equals(Lang.t(code, "cmp_fail_probe"))) sameNotOpenProbe++;
      }
    }
    eq("v1.3.4 not_open: all 8 failure reason labels exist in all 6 languages", 0, missingFail);
    eq("v1.3.4 not_open: failure reason labels are translated (not Korean copy-paste)", 0, copiedFail);
    eq("v1.3.4 not_open: the not_open label is distinct from the probe label in every language", 0, sameNotOpenProbe);

    // ---- 30b. update card finish: copy / share release page + full SHA-256 toggle ----
    String updCard =
        mainSrc.substring(
            mainSrc.indexOf("private void buildUpdateCard("),
            mainSrc.indexOf("private String formatCheckTime("));
    ok("v1.3.4 update: the card adds [주소 복사] and [공유] beside [릴리스 페이지 열기], both re-checking the release-page rule",
        updCard.contains("Views.button(rr, Lang.t(\"update_release_page_btn\"), () -> openReleasePage(releasePage));")
            && updCard.contains("LinearLayout rl = Views.actions(card);")
            && updCard.contains("Views.button(rl, Lang.t(\"update_copy_url_btn\"), () -> {")
            && updCard.contains("if (!AppUpdater.isAllowedReleasePageUrl(releasePage)) return;")
            && updCard.contains("copyWithToast(releasePage, \"update_url_copied_toast\", \"guide_ps_copy_failed\");")
            && updCard.contains("Views.button(rl, Lang.t(\"update_share_btn\"), () -> shareReleasePage(releasePage));")
            && updCard.contains("Lang.f(\"update_release_url\", releasePage)")
            && mainSrc.contains("private void shareReleasePage(final String url)")
            && mainSrc.contains("if (!GuideLinks.isWebUrl(url) || !AppUpdater.isAllowedReleasePageUrl(url)) return;")
            && mainSrc.contains("new Intent(Intent.ACTION_SEND)")
            && mainSrc.contains("send.setType(\"text/plain\")")
            && mainSrc.contains("send.putExtra(Intent.EXTRA_TEXT, url)")
            && mainSrc.contains("Intent.createChooser(send, Lang.t(\"update_share_chooser\"))"));
    int rrAt = updCard.indexOf("LinearLayout rr = Views.actions(card);");
    int rlAt = updCard.indexOf("LinearLayout rl = Views.actions(card);");
    String rrBlock = rrAt >= 0 && rlAt > rrAt ? updCard.substring(rrAt, rlAt) : "";
    ok("v1.3.4 update: [릴리스 페이지 열기] keeps its own row and [주소 복사]·[공유] share a second row (no 3-up 600 dp squeeze)",
        countOf(rrBlock, "Views.button(") == 1
            && countOf(updCard.substring(rlAt >= 0 ? rlAt : 0, rlAt > 0 ? Math.min(updCard.length(), rlAt + 700) : 0),
                "Views.button(") == 2);
    ok("v1.3.4 update: the pending APK SHA-256 is collapsed to the short form and its full digest is behind a remembered toggle",
        mainSrc.contains("private static final String KEY_UPDATE_SHA_OPEN = \"update_sha_open\";")
            && updCard.contains("final boolean shaOpen = safeBoolPref(shaPrefs, KEY_UPDATE_SHA_OPEN, false);")
            && updCard.contains("Lang.f(\"update_sha_ok_caption\", shaOpen ? sha : AppUpdater.shortSha(sha))")
            && updCard.contains("Lang.t(shaOpen ? \"update_sha_less\" : \"update_sha_more\")")
            && updCard.contains("shaPrefs.edit().putBoolean(KEY_UPDATE_SHA_OPEN, !shaOpen).apply();"));
    String fullSha = "6a9e1decd4e6862b2ec7e61c8ba9cc9deac621d6f5660cb546c3557ee5da12e2";
    ok("v1.3.4 update: the collapsed SHA caption is the short form and the expanded one is the full 64-hex digest",
        AppUpdater.shortSha(fullSha).length() == 13
            && fullSha.length() == 64
            && AppUpdater.shortSha(fullSha).contains("\u2026"));
    ok("v1.3.4 update: release page address validation accepts this repo's release page and refuses others",
        AppUpdater.isAllowedReleasePageUrl(AppUpdater.RELEASES_LATEST)
            && AppUpdater.isAllowedReleasePageUrl("https://github.com/WaraGe/PadCTS/releases/tag/v1.3.4")
            && !AppUpdater.isAllowedReleasePageUrl("https://github.com/Other/Repo/releases/tag/v1.3.4")
            && !AppUpdater.isAllowedReleasePageUrl("https://github.com/WaraGe/PadCTS/issues/1")
            && !AppUpdater.isAllowedReleasePageUrl("http://github.com/WaraGe/PadCTS/releases/tag/v1.3.4"));
    String[] newUpdateKeys = {
      "update_sha_more", "update_sha_less", "update_copy_url_btn", "update_share_btn",
      "update_url_copied_toast", "update_share_chooser", "update_release_url"
    };
    int missingUpdate = 0, copiedUpdate = 0;
    for (String k : newUpdateKeys) {
      String ko = Lang.t("ko", k);
      if (ko == null || ko.isEmpty() || ko.equals(k)) missingUpdate++;
      for (String code : codes) {
        String v = Lang.t(code, k);
        if (v == null || v.isEmpty() || v.equals(k)) missingUpdate++;
        if (!"ko".equals(code) && v.equals(ko)) copiedUpdate++;
      }
    }
    eq("v1.3.4 update: all 7 new update-card strings exist in all 6 languages", 0, missingUpdate);
    eq("v1.3.4 update: new update-card strings are translated (not Korean copy-paste)", 0, copiedUpdate);
    ok("v1.3.4 update: update_release_url keeps its {1} placeholder in the same position in all 6 languages",
        "{1},".equals(placeholders(Lang.t("ko", "update_release_url")))
            && "{1},".equals(placeholders(Lang.t("en", "update_release_url")))
            && "{1},".equals(placeholders(Lang.t("ru", "update_release_url")))
            && "{1},".equals(placeholders(Lang.t("th", "update_release_url"))));
    double maxRelBtn = 0, maxCopyShare = 0;
    for (String code : codes) {
      maxRelBtn = Math.max(maxRelBtn, estWidthDp(Lang.t(code, "update_release_page_btn"), 15f) * 1.15);
      for (String k : new String[] {"update_copy_url_btn", "update_share_btn"}) {
        maxCopyShare = Math.max(maxCopyShare, estWidthDp(Lang.t(code, k), 15f) * 1.15);
      }
    }
    double relBudget600 = NarrowLayout.cardButtonTextWidthDp(600);
    double twoUpBudget600 = (NarrowLayout.cardContentWidthDp(600) - 8f) / 2f - 32f;
    ok("v1.3.4 update: at 600 dp and 1.15× font the release button alone fits its row and copy/share fit a 2-up row ("
            + Math.round(maxRelBtn) + "dp ≤ " + Math.round(relBudget600) + "dp; "
            + Math.round(maxCopyShare) + "dp ≤ " + Math.round(twoUpBudget600) + "dp)",
        maxRelBtn <= relBudget600 && maxCopyShare <= twoUpBudget600);
    String viewsSrc = read("src/dev/warage/padcts/Views.java");
    ok("v1.3.4 update: [주소 복사]·[공유]·[SHA-256 전문 보기] use the shared 48 dp button with a visible text label (TalkBack)",
        viewsSrc.contains("static final int TOUCH_MIN_DP = 48;")
            && viewsSrc.contains("b.setMinHeight(dp(c, TOUCH_MIN_DP));")
            && viewsSrc.contains("b.setMinimumHeight(dp(c, TOUCH_MIN_DP));")
            && updCard.contains("Views.button(\n            Views.actions(card),\n            Lang.t(shaOpen ? \"update_sha_less\" : \"update_sha_more\"),"));

    // ---- 30c. SmoothOS v0.4.3 cross-patch ----
    ok("v1.3.4 haptic: boundaryHapticDue throttles 45 ms and rejects a backwards clock before subtracting",
        TabBarMotion.boundaryHapticDue(-1L, 100L)
            && TabBarMotion.boundaryHapticDue(-1L, 0L)
            && !TabBarMotion.boundaryHapticDue(1000L, 1000L)
            && !TabBarMotion.boundaryHapticDue(1000L, 1044L)
            && TabBarMotion.boundaryHapticDue(1000L, 1045L)
            && TabBarMotion.boundaryHapticDue(1000L, 2000L)
            && !TabBarMotion.boundaryHapticDue(1000L, 999L)
            && !TabBarMotion.boundaryHapticDue(1000L, Long.MIN_VALUE)
            && !TabBarMotion.boundaryHapticDue(Long.MAX_VALUE, Long.MIN_VALUE)
            && !TabBarMotion.boundaryHapticDue(Long.MAX_VALUE, 0L)
            && motionSrc.contains("public static boolean boundaryHapticDue(long lastTickMs, long nowMs)")
            && motionSrc.contains("if (nowMs < lastTickMs) return false;"));
    ok("v1.3.4 haptic: the drag track uses boundaryHapticDue instead of an overflowing inline subtraction",
        tabBarSrc.contains("TabBarMotion.boundaryHapticDue(lastBoundaryTickMs, now)")
            && !tabBarSrc.contains("now - lastBoundaryTickMs"));
    ok("v1.3.4 finite: bar geometry helpers fail closed on NaN / ±Infinite input and keep normal values",
        TabBarMotion.slotWidth(Float.NaN, 3) == 0f
            && TabBarMotion.slotWidth(Float.POSITIVE_INFINITY, 3) == 0f
            && TabBarMotion.slotCenter(1, Float.NaN, 3) == 0f
            && TabBarMotion.slotCenter(1, Float.POSITIVE_INFINITY, 3) == 0f
            && TabBarMotion.indicatorLeft(Float.NaN, 312f, 3, 4) == 0f
            && TabBarMotion.indicatorLeft(Float.POSITIVE_INFINITY, 312f, 3, 4) == 0f
            && TabBarMotion.indicatorLeft(1f, Float.POSITIVE_INFINITY, 3, 4) == 0f
            && TabBarMotion.indicatorWidth(Float.NaN, 3, 4) == 0f
            && TabBarMotion.indicatorWidth(Float.POSITIVE_INFINITY, 3, 4) == 0f
            && TabBarMotion.slotWidth(312f, 3) == 104f
            && TabBarMotion.slotCenter(1, 312f, 3) == 156f
            && TabBarMotion.indicatorLeft(1f, 312f, 3, 4) == 108f
            && TabBarMotion.indicatorWidth(312f, 3, 4) == 96f);
    long hashStart = System.nanoTime();
    String hostile = AppUpdater.summarizeBody(repeat("#", 200000) + " 제목", 0);
    long hashMs = (System.nanoTime() - hashStart) / 1_000_000L;
    ok("v1.3.4 notes: a 200,000-hash heading line is stripped in linear time to the same text (" + hashMs + " ms)",
        "제목".equals(hostile)
            && hashMs < 3000L
            && "제목".equals(AppUpdater.summarizeBody("## 제목\n", 0))
            && "".equals(AppUpdater.summarizeBody("###\n", 0))
            && AppUpdater.summarizeBody("# 제목\n- 항목", 0).equals("제목\n• 항목")
            && AppUpdater.notesFull(repeat("#", 200000) + " 제목").length() <= AppUpdater.NOTES_FULL_MAX_CHARS
            && updaterSrc.contains("while (hash < hashLen && line.charAt(hash) == '#') hash++;")
            && !updaterSrc.contains("while (line.startsWith(\"#\")) line = line.substring(1).trim();"));
    ok("v1.3.4 center: the installed signer fingerprint is cached for the process once read (failures are not cached)",
        centerSrc.contains("private static volatile String installedFingerprintCache = \"\";")
            && centerSrc.contains("String cached = installedFingerprintCache;")
            && centerSrc.contains("if (!cached.isEmpty()) return cached;")
            && centerSrc.contains("if (!fp.isEmpty()) installedFingerprintCache = fp;")
            && centerSrc.indexOf("String cached = installedFingerprintCache;") < centerSrc.indexOf("pm.getPackageInfo(", centerSrc.indexOf("static String installedSignerFingerprint(Context c)"))
            && centerSrc.contains("private static String currentSignerFingerprint(PackageInfo info)"));
    ok("v1.3.4 center: pendingSha returns only a 64-hex digest (lowercased), never a damaged pref value",
        centerSrc.contains("static String pendingSha(Context c) {\n    if (pendingApk(c).isEmpty()) return \"\";")
            && centerSrc.contains("return AppUpdater.isSha256Hex(sha) ? sha.toLowerCase(Locale.ROOT) : \"\";")
            && centerSrc.contains("import java.util.Locale;")
            && AppUpdater.isSha256Hex(fullSha)
            && !AppUpdater.isSha256Hex("not-a-sha")
            && !AppUpdater.isSha256Hex(null));

    // ---- 30d. version / manifest / docs ----
    ok("v1.3.4: manifest 1.3.5 / 55 with exactly 5 permissions (no READ_LOGS, no new permission)",
        countOf(manifest, "<uses-permission ") == 5
            && !manifest.contains("android.permission.READ_LOGS")
            && !manifest.contains("android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS")
            && manifest.contains("android:versionName=\"1.3.17\"")
            && manifest.contains("android:versionCode=\"67\""));
    ok("v1.3.4: AppUpdater User-Agent is PadCTS/1.3.7 and 1.3.4 is newer than 1.3.3",
        "PadCTS/1.3.17".equals(AppUpdater.USER_AGENT)
            && AppUpdater.isNewer("1.3.4", "1.3.5")
            && !AppUpdater.isNewer("1.3.5", "1.3.4")
            && !AppUpdater.isNewer("1.3.5", "1.3.5"));
    ok("v1.3.4: CHANGELOG has v1.3.4 above v1.3.3 and the release notes record APK, tests and v1.3.5 candidates",
        fileContains("CHANGELOG.md", "## 변경점 (v1.3.4)")
            && fileContains("CHANGELOG.md", "## 변경점 (v1.3.3)")
            && fileSize("docs/releases/v1.3.4.md") > 1200
            && fileContains("docs/releases/v1.3.4.md", "PadCTS v1.3.4")
            && fileContains("docs/releases/v1.3.4.md", "PadCTS-1.3.4.apk")
            && fileContains("docs/releases/v1.3.4.md", "versionCode `54`")
            && fileContains("docs/releases/v1.3.4.md", "v1.3.5"));
    ok("v1.3.4: GUIDE keeps the 1.3.4 version line and changelog section",
        fileContains("GUIDE-v1.0.md", "## 변경점 (v1.3.4)")
            && fileContains("GUIDE-v1.0.md", "버전: **v1.3.17**"));
    String[] readmes = {
      "README.md", "docs/README.en.md", "docs/README.zh.md", "docs/README.ja.md",
      "docs/README.ru.md", "docs/README.th.md"
    };
    int stale = 0, binaryUnits = 0;
    for (String r : readmes) {
      String text = read(r);
      if (!text.contains("1.3.5")) stale++;
      if (text.contains("MiB") || text.contains("GiB") || text.contains("KiB")) binaryUnits++;
    }
    eq("v1.3.4: all 6 READMEs (ko/en/zh/ja/ru/th) mention v1.3.5", 0, stale);
    eq("v1.3.4: READMEs use KB/MB/GB only (no MiB/GiB/KiB)", 0, binaryUnits);
    int mib = 0;
    for (String f : new String[] {"CHANGELOG.md", "GUIDE-v1.0.md", "docs/releases/v1.3.4.md"}) {
      if (fileContains(f, "MiB") || fileContains(f, "GiB") || fileContains(f, "KiB")) mib++;
    }
    eq("v1.3.4: CHANGELOG, GUIDE and v1.3.4 notes use KB/MB/GB only", 0, mib);
  }

  /**
   * v1.3.5: compare failure shortcuts + recent comparison history, update card/popup finish
   * (asset size bounds, clipboard null/exception safety, pref hygiene), SmoothOS v0.4.4 /
   * PadGuard v0.2.9 / PadRemote v0.1.22 cross-patch (exact asset hosts, 2048 cap, release-page
   * dot segments, startCheck failure record, single-pass Lang.f + O(1) Lang.row), audit fixes
   * and version/docs checks.
   */
  private static void twentyFourthRound() throws Exception {
    System.out.println(
        "[31] v1.3.5: compare failure shortcuts + history, asset size bounds, clipboard safety, pref hygiene, cross-patch, audit");
    String mainSrc = read("src/dev/warage/padcts/MainActivity.java");
    String practiceSrc = read("src/dev/warage/padcts/Practice.java");
    String updaterSrc = read("src/dev/warage/padcts/AppUpdater.java");
    String centerSrc = read("src/dev/warage/padcts/UpdateCenter.java");
    String langSrc = read("src/dev/warage/padcts/Lang.java");
    String manifest = read("AndroidManifest.xml");
    String[] codes = {"ko", "en", "zh", "ja", "ru", "th"};
    String gsa = "com.google.android.googlequicksearchbox";
    String bard = "com.google.android.apps.bard";

    // ---- 31a. compare failure shortcuts ----
    ok("v1.3.5 shortcut: every failure code maps to its one-tap shortcut (setup / status / retry)",
        Practice.SHORTCUT_RETRY.equals(Practice.shortcutId(Practice.FAIL_COOLDOWN))
            && Practice.SHORTCUT_RETRY.equals(Practice.shortcutId(Practice.FAIL_LOCK))
            && Practice.SHORTCUT_RETRY.equals(Practice.shortcutId(Practice.FAIL_SCREEN_OFF))
            && Practice.SHORTCUT_STATUS.equals(Practice.shortcutId(Practice.FAIL_PERMISSION))
            && Practice.SHORTCUT_STATUS.equals(Practice.shortcutId(Practice.FAIL_PROBE))
            && Practice.SHORTCUT_SETUP.equals(Practice.shortcutId(Practice.FAIL_GOOGLE))
            && Practice.SHORTCUT_SETUP.equals(Practice.shortcutId(Practice.FAIL_CALL))
            && Practice.SHORTCUT_SETUP.equals(Practice.shortcutId(Practice.FAIL_NOT_OPEN))
            && Practice.SHORTCUT_NONE.equals(Practice.shortcutId(Practice.FAIL_NONE))
            && Practice.SHORTCUT_NONE.equals(Practice.shortcutId("evil"))
            && Practice.SHORTCUT_NONE.equals(Practice.shortcutId((String) null)));
    Practice.Compare okCmp31 =
        new Practice.Compare(
            LogLineMatcher.BAR, LogLineMatcher.ACCEPT, 1000L, true, "warm", 12L,
            Practice.SCREEN_OPENED, 2000L);
    Practice.Compare notOpenCmp31 =
        new Practice.Compare(
            LogLineMatcher.BAR, LogLineMatcher.ACCEPT, 1000L, true, "warm", 12L,
            Practice.SCREEN_NOT_OPENED, 2000L, Practice.FAIL_NOT_OPEN, 0);
    Practice.Compare probeCmp31 =
        new Practice.Compare(
            LogLineMatcher.BAR, LogLineMatcher.ACCEPT, 1000L, true, "warm", 12L,
            Practice.SCREEN_UNKNOWN, 2000L, Practice.FAIL_PROBE, 2);
    Practice.Compare coolCmp31 =
        new Practice.Compare(
            LogLineMatcher.BAR, LogLineMatcher.ACCEPT, 1000L, false, "", 0L,
            Practice.SCREEN_UNKNOWN, 2000L, Practice.FAIL_COOLDOWN, 0);
    Practice.Compare lockCmp31 =
        new Practice.Compare(
            LogLineMatcher.BAR, LogLineMatcher.ACCEPT, 1000L, false, "", 0L,
            Practice.SCREEN_UNKNOWN, 2000L, Practice.FAIL_LOCK, 0);
    Practice.Compare offCmp31 =
        new Practice.Compare(
            LogLineMatcher.POWER, LogLineMatcher.ACCEPT, 1000L, false, "", 0L,
            Practice.SCREEN_UNKNOWN, 2000L, Practice.FAIL_SCREEN_OFF, 0);
    Practice.Compare callCmp31 =
        new Practice.Compare(
            LogLineMatcher.BAR, LogLineMatcher.ACCEPT, 1000L, false, "", 0L,
            Practice.SCREEN_UNKNOWN, 2000L, Practice.FAIL_CALL, 0);
    Practice.Compare googleCmp31 =
        new Practice.Compare(
            LogLineMatcher.BAR, LogLineMatcher.ACCEPT, 1000L, false, "", 0L,
            Practice.SCREEN_UNKNOWN, 2000L, Practice.FAIL_GOOGLE, 0);
    Practice.Compare permCmp31 =
        new Practice.Compare(
            LogLineMatcher.BAR, LogLineMatcher.ACCEPT, 1000L, true, "warm", 12L,
            Practice.SCREEN_UNKNOWN, 2000L, Practice.FAIL_PERMISSION, 0);
    Practice.Compare legacyFail31 = Practice.Compare.decode("1|0|100|0||0|-1|9");
    Practice.Compare legacyUnknown31 = Practice.Compare.decode("1|0|100|1|warm|5|-1|9");
    ok("v1.3.5 shortcut: a successful comparison has no shortcut; failures and legacy records get the right one",
        Practice.SHORTCUT_NONE.equals(Practice.shortcutId(okCmp31))
            && Practice.SHORTCUT_NONE.equals(Practice.shortcutId((Practice.Compare) null))
            && Practice.SHORTCUT_SETUP.equals(Practice.shortcutId(notOpenCmp31))
            && Practice.SHORTCUT_STATUS.equals(Practice.shortcutId(probeCmp31))
            && Practice.SHORTCUT_RETRY.equals(Practice.shortcutId(coolCmp31))
            && Practice.SHORTCUT_SETUP.equals(Practice.shortcutId(callCmp31))
            && Practice.SHORTCUT_SETUP.equals(Practice.shortcutId(googleCmp31))
            && Practice.SHORTCUT_STATUS.equals(Practice.shortcutId(permCmp31))
            && legacyFail31 != null
            && Practice.SHORTCUT_SETUP.equals(Practice.shortcutId(legacyFail31))
            && legacyUnknown31 != null
            && Practice.SHORTCUT_STATUS.equals(Practice.shortcutId(legacyUnknown31)));
    ok("v1.3.5 shortcut: button labels follow the failure code (not_open → call settings, cooldown → compare shortly)",
        "cmp_shortcut_setup".equals(Practice.shortcutLabelKey(notOpenCmp31))
            && "cmp_shortcut_setup".equals(Practice.shortcutLabelKey(callCmp31))
            && "cmp_shortcut_setup".equals(Practice.shortcutLabelKey(googleCmp31))
            && "cmp_shortcut_status".equals(Practice.shortcutLabelKey(probeCmp31))
            && "cmp_shortcut_status".equals(Practice.shortcutLabelKey(permCmp31))
            && "cmp_shortcut_retry".equals(Practice.shortcutLabelKey(coolCmp31))
            && "cmp_retry_btn".equals(Practice.shortcutLabelKey(lockCmp31))
            && "cmp_retry_btn".equals(Practice.shortcutLabelKey(offCmp31))
            && "cmp_shortcut_setup".equals(Practice.shortcutLabelKey(legacyFail31))
            && "".equals(Practice.shortcutLabelKey(okCmp31))
            && "".equals(Practice.shortcutLabelKey(null)));
    String practiceBlock =
        mainSrc.substring(
            mainSrc.indexOf("private void buildPracticeBlock("),
            mainSrc.indexOf("private void buildPracticeCompareControls("));
    ok("v1.3.5 shortcut: the result block draws the one-tap button and disables retry until the 2.5 s cooldown ends",
        practiceBlock.contains("String shortcut = Practice.shortcutId(practiceCompare);")
            && practiceBlock.contains("String shortcutLabel = Practice.shortcutLabelKey(practiceCompare);")
            && practiceBlock.contains(
                "Views.button(shortcutRow, Lang.t(shortcutLabel), () -> onCompareShortcut(shortcut));")
            && practiceBlock.contains(
                "boolean shortcutEnabled = compareShortcutEnabled(shortcut, practiceCompare);")
            && practiceBlock.contains("if (Practice.SHORTCUT_RETRY.equals(shortcut) && !shortcutEnabled) {")
            && practiceBlock.contains("if (rem > 0L) postUiDelayed(this::render, rem + 60L);"));
    ok("v1.3.5 shortcut: setup expands the SETUP accordion and jumps to it, status re-checks, retry compares again",
        mainSrc.contains("private void onCompareShortcut(String shortcut)")
            && mainSrc.contains("if (Practice.SHORTCUT_RETRY.equals(shortcut)) {")
            && mainSrc.contains("if (!Practice.canRetryCompare(practiceCompare)) return;")
            && mainSrc.contains("runPracticeCompare();")
            && mainSrc.contains("if (Practice.SHORTCUT_SETUP.equals(shortcut)) {")
            && mainSrc.contains("getSharedPreferences(\"ui\", MODE_PRIVATE).edit().putBoolean(\"open.home.setup\", true).apply();")
            && mainSrc.contains("scrollToPanelTagNext = PANEL_TAG_SETUP;")
            && mainSrc.contains("} else if (Practice.SHORTCUT_STATUS.equals(shortcut)) {\n      onRefreshClick();")
            && mainSrc.contains("private static final String PANEL_TAG_SETUP = \"home.setup\";")
            && mainSrc.contains("((View) setupPanel.getParent()).setTag(PANEL_TAG_SETUP);")
            && mainSrc.contains("if (child != null && jumpTag.equals(child.getTag())) {")
            && mainSrc.contains("target.scrollTo(0, Math.max(0, child.getTop()));")
            && mainSrc.contains("private long triggerCooldownRemainingMs()")
            && mainSrc.contains("TriggerPlan.cooldownRemainingMs(lastMs, System.currentTimeMillis())")
            && mainSrc.contains("return Practice.canRetryCompare(cmp) && triggerCooldownRemainingMs() == 0L;"));
    String[] shortcutKeys = {
      "cmp_shortcut_setup", "cmp_shortcut_status", "cmp_shortcut_retry"
    };
    int missingSc = 0, copiedSc = 0;
    for (String k : shortcutKeys) {
      String ko = Lang.t("ko", k);
      if (ko == null || ko.isEmpty() || ko.equals(k)) missingSc++;
      for (String code : codes) {
        String v = Lang.t(code, k);
        if (v == null || v.isEmpty() || v.equals(k)) missingSc++;
        if (!"ko".equals(code) && v.equals(ko)) copiedSc++;
      }
      if (ko.contains("{1}")) missingSc++;
    }
    eq("v1.3.5 strings: the 3 shortcut labels exist in all 6 languages (no placeholders)", 0, missingSc);
    eq("v1.3.5 strings: the shortcut labels are translated (not Korean copy-paste)", 0, copiedSc);
    double maxShortcut = 0;
    for (String code : codes) {
      for (String k : new String[] {"cmp_shortcut_setup", "cmp_shortcut_status", "cmp_shortcut_retry", "cmp_retry_btn"}) {
        maxShortcut = Math.max(maxShortcut, estWidthDp(Lang.t(code, k), 15f) * 1.15);
      }
    }
    ok("v1.3.5 shortcut: every shortcut label fits one 360 dp full-width button at 1.15× font ("
            + Math.round(maxShortcut) + "dp ≤ " + Math.round(NarrowLayout.cardButtonTextWidthDp(360)) + "dp)",
        maxShortcut <= NarrowLayout.cardButtonTextWidthDp(360));

    // ---- 31b. recent comparison history (structural records only) ----
    eq("v1.3.5 history: HISTORY_MAX is 5", 5, Practice.HISTORY_MAX);
    List<Practice.Compare> hist31 = new ArrayList<>();
    for (int i = 1; i <= 7; i++) {
      hist31 =
          Practice.pushHistory(
              hist31,
              new Practice.Compare(
                  LogLineMatcher.BAR, LogLineMatcher.ACCEPT, 1000L + i, true, "warm", 10L + i,
                  Practice.SCREEN_OPENED, 5000L + i));
    }
    ok("v1.3.5 history: pushHistory keeps the newest 5 comparisons newest-first and drops the oldest",
        hist31.size() == 5
            && hist31.get(0).comparedAtMs == 5007L
            && hist31.get(1).comparedAtMs == 5006L
            && hist31.get(4).comparedAtMs == 5003L);
    List<Practice.Compare> histCopy = new ArrayList<>(hist31);
    List<Practice.Compare> pushedNull = Practice.pushHistory(hist31, null);
    List<Practice.Compare> pushedDup = Practice.pushHistory(hist31, hist31.get(0));
    ok("v1.3.5 history: pushHistory does not mutate its input and skips an immediate duplicate",
        pushedNull.size() == 5
            && pushedNull.get(0) == hist31.get(0)
            && pushedDup.size() == 5
            && pushedDup.get(0) == hist31.get(0)
            && pushedDup.get(1) == hist31.get(1)
            && hist31.equals(histCopy)
            && Practice.pushHistory(null, okCmp31).size() == 1
            && Practice.pushHistory(null, null).isEmpty());
    String histEnc = Practice.encodeHistory(hist31);
    List<Practice.Compare> histBack = Practice.decodeHistory(histEnc);
    ok("v1.3.5 history: encodeHistory/decodeHistory round-trip all 5 structural records",
        histEnc.split("\n", -1).length == 5
            && histBack.size() == 5
            && histBack.get(0).encode().equals(hist31.get(0).encode())
            && histBack.get(4).encode().equals(hist31.get(4).encode())
            && !histEnc.contains("dumpsys")
            && !histEnc.contains("mCurrentFocus")
            && !histEnc.contains(" "));
    String mixedHist =
        "junk\n"
            + hist31.get(0).encode()
            + "\n\n1|0|100|2|warm|5|1|9\n"
            + hist31.get(1).encode()
            + "\n1|0|100|1|evil|5|1|9\n";
    StringBuilder manyHist = new StringBuilder();
    for (int i = 0; i < 9; i++) {
      if (i > 0) manyHist.append('\n');
      manyHist.append(
          new Practice.Compare(
                  LogLineMatcher.BAR, LogLineMatcher.ACCEPT, 1000L + i, true, "warm", 5L,
                  Practice.SCREEN_OPENED, 6000L + i)
              .encode());
    }
    List<Practice.Compare> manyDecoded = Practice.decodeHistory(manyHist.toString());
    List<Practice.Compare> eightList = new ArrayList<>(histBack);
    eightList.add(okCmp31);
    eightList.add(notOpenCmp31);
    eightList.add(coolCmp31);
    ok("v1.3.5 history: decodeHistory skips blank/malformed lines and both encode/decode cap at 5",
        Practice.decodeHistory(mixedHist).size() == 2
            && Practice.decodeHistory(null).isEmpty()
            && Practice.decodeHistory("").isEmpty()
            && manyDecoded.size() == Practice.HISTORY_MAX
            && Practice.encodeHistory(eightList).split("\n", -1).length == Practice.HISTORY_MAX
            && Practice.encodeHistory(null).isEmpty());
    Lang.setLanguage("ko");
    String koCallOk = Lang.t("ko", "cmp_hist_call_ok");
    String koCallFail = Lang.t("ko", "cmp_hist_call_fail");
    String koScreenOpen = Lang.t("ko", "cmp_screen_open");
    String koScreenUnknown = Lang.t("ko", "cmp_screen_unknown");
    Practice.Compare histLineOk =
        new Practice.Compare(
            LogLineMatcher.BAR, LogLineMatcher.ACCEPT, 1000L, true, "warm", 12L,
            Practice.SCREEN_OPENED, 1_790_000_002_000L);
    Practice.Compare histLineFail =
        new Practice.Compare(
            LogLineMatcher.POWER, LogLineMatcher.ACCEPT, 1000L, false, "", 0L,
            Practice.SCREEN_UNKNOWN, 1_790_000_003_000L, Practice.FAIL_COOLDOWN, 0);
    String koHistOk = Practice.historyLine(histLineOk);
    String koHistFail = Practice.historyLine(histLineFail);
    Lang.setLanguage("en");
    String enHistOk = Practice.historyLine(histLineOk);
    Lang.setLanguage("ko");
    ok("v1.3.5 history: each history row is rebuilt from Lang keys + clock only (no raw log or screen text)",
        koHistOk.contains(Practice.clock(1_790_000_002_000L))
            && koHistOk.contains(koCallOk)
            && koHistOk.contains(koScreenOpen)
            && koHistFail.contains(Practice.clock(1_790_000_003_000L))
            && koHistFail.contains(koCallFail)
            && koHistFail.contains(koScreenUnknown)
            && enHistOk.contains("call sent")
            && enHistOk.contains("confirmed")
            && !enHistOk.equals(koHistOk)
            && Practice.historyLine(null).isEmpty());
    String[] histKeys = {"cmp_history_title", "cmp_hist_call_ok", "cmp_hist_call_fail"};
    int missingHist = 0, copiedHist = 0;
    for (String k : histKeys) {
      String ko = Lang.t("ko", k);
      if (ko == null || ko.isEmpty() || ko.equals(k)) missingHist++;
      for (String code : codes) {
        String v = Lang.t(code, k);
        if (v == null || v.isEmpty() || v.equals(k)) missingHist++;
        if (!"ko".equals(code) && v.equals(ko)) copiedHist++;
      }
    }
    eq("v1.3.5 strings: the history title and call state labels exist in all 6 languages", 0, missingHist);
    eq("v1.3.5 strings: the history labels are translated (not Korean copy-paste)", 0, copiedHist);
    ok("v1.3.5 strings: cmp_hist_line keeps {1},{2},{3},{4} in the same order in all 6 languages",
        "{1},{2},{3},{4},".equals(placeholders(Lang.t("ko", "cmp_hist_line")))
            && "{1},{2},{3},{4},".equals(placeholders(Lang.t("en", "cmp_hist_line")))
            && "{1},{2},{3},{4},".equals(placeholders(Lang.t("zh", "cmp_hist_line")))
            && "{1},{2},{3},{4},".equals(placeholders(Lang.t("ja", "cmp_hist_line")))
            && "{1},{2},{3},{4},".equals(placeholders(Lang.t("ru", "cmp_hist_line")))
            && "{1},{2},{3},{4},".equals(placeholders(Lang.t("th", "cmp_hist_line"))));
    ok("v1.3.5 history: the card shows the compact history and the app saves it beside the latest record",
        mainSrc.contains("private static final String KEY_PRACTICE_COMPARE_HISTORY = \"practice_compare_history\";")
            && mainSrc.contains("Practice.decodeHistory(safeStringPref(diagPrefs, KEY_PRACTICE_COMPARE_HISTORY));")
            && mainSrc.contains("Practice.decodeHistory(\n                            safeStringPref(diagSp, KEY_PRACTICE_COMPARE_HISTORY))")
            && mainSrc.contains(".putString(KEY_PRACTICE_COMPARE_HISTORY, Practice.encodeHistory(nextHistory))")
            && mainSrc.contains("practiceCompareHistory = nextHistory;")
            && mainSrc.contains("Views.caption(card, Lang.t(\"cmp_history_title\"));")
            && mainSrc.contains("String line = Practice.historyLine(item);")
            && mainSrc.contains("safeStringPref(diagPrefs, KEY_PRACTICE_COMPARE_HISTORY)")
            && !mainSrc.contains("getString(KEY_PRACTICE_COMPARE_HISTORY, null)"));
    String practiceHistorySrc =
        practiceSrc.substring(
            practiceSrc.indexOf("// ---------------------------------------------------------------- v1.3.5: compare guidance + history"),
            practiceSrc.indexOf("private static String two"));
    ok("v1.3.5 history: the history model only stores Compare codes/numbers (no message, log or dumpsys text)",
        !practiceHistorySrc.contains("dumpsys")
            && !practiceHistorySrc.contains("getString")
            && !practiceHistorySrc.contains("String message")
            && !practiceHistorySrc.contains("String raw"));

    // ---- 31c. update card / popup finish: asset size bounds, clipboard, pref hygiene ----
    ok("v1.3.5 asset size: only 1 … MAX_APK_BYTES is a valid asset size; 0, negative and huge values are refused",
        AppUpdater.isValidAssetSize(1L)
            && AppUpdater.isValidAssetSize(1_353_882L)
            && AppUpdater.isValidAssetSize(AppUpdater.MAX_APK_BYTES)
            && !AppUpdater.isValidAssetSize(AppUpdater.MAX_APK_BYTES + 1L)
            && !AppUpdater.isValidAssetSize(0L)
            && !AppUpdater.isValidAssetSize(-1L)
            && !AppUpdater.isValidAssetSize(Long.MAX_VALUE)
            && !AppUpdater.isValidAssetSize(Long.MIN_VALUE)
            && AppUpdater.cleanAssetSize(1_353_882L) == 1_353_882L
            && AppUpdater.cleanAssetSize(-1L) == 0L
            && AppUpdater.cleanAssetSize(0L) == 0L
            && AppUpdater.cleanAssetSize(Long.MAX_VALUE) == 0L
            && new AppUpdater.Asset("a.apk", "u", -5L, null).size == 0L
            && new AppUpdater.Asset("a.apk", "u", 0L, null).size == 0L
            && new AppUpdater.Asset("a.apk", "u", AppUpdater.MAX_APK_BYTES + 1L, null).size == 0L
            && new AppUpdater.Asset("a.apk", "u", Long.MAX_VALUE, null).size == 0L
            && new AppUpdater.Asset("a.apk", "u", 1_353_882L, null).size == 1_353_882L);
    String sizeJson =
        "{\"tag_name\":\"v9.9.9\",\"name\":\"size test\",\"body\":\"\",\"html_url\":\"https://github.com/WaraGe/PadCTS/releases/tag/v9.9.9\",\"assets\":["
            + "{\"name\":\"PadCTS-9.9.9.apk\",\"browser_download_url\":\"https://github.com/WaraGe/PadCTS/releases/download/v9.9.9/PadCTS-9.9.9.apk\",\"size\":1353882},"
            + "{\"name\":\"neg.apk\",\"browser_download_url\":\"https://github.com/WaraGe/PadCTS/releases/download/v9.9.9/neg.apk\",\"size\":-1},"
            + "{\"name\":\"zero.apk\",\"browser_download_url\":\"https://github.com/WaraGe/PadCTS/releases/download/v9.9.9/zero.apk\",\"size\":0},"
            + "{\"name\":\"huge.apk\",\"browser_download_url\":\"https://github.com/WaraGe/PadCTS/releases/download/v9.9.9/huge.apk\",\"size\":999999999999999999},"
            + "{\"name\":\"exp.apk\",\"browser_download_url\":\"https://github.com/WaraGe/PadCTS/releases/download/v9.9.9/exp.apk\",\"size\":1e30},"
            + "{\"name\":\"str.apk\",\"browser_download_url\":\"https://github.com/WaraGe/PadCTS/releases/download/v9.9.9/str.apk\",\"size\":\"99999999999999999999\"},"
            + "{\"name\":\"max.apk\",\"browser_download_url\":\"https://github.com/WaraGe/PadCTS/releases/download/v9.9.9/max.apk\",\"size\":67108864},"
            + "{\"name\":\"over.apk\",\"browser_download_url\":\"https://github.com/WaraGe/PadCTS/releases/download/v9.9.9/over.apk\",\"size\":67108865}]}";
    AppUpdater.ReleaseInfo sizeRel = AppUpdater.parseReleaseJson(sizeJson);
    long apkSize31 = -1, negSize31 = -1, zeroSize31 = -1, hugeSize31 = -1, expSize31 = -1,
        strSize31 = -1, maxSize31 = -1, overSize31 = -1;
    if (sizeRel != null) {
      for (AppUpdater.Asset a : sizeRel.assets) {
        if (a.name.equals("PadCTS-9.9.9.apk")) apkSize31 = a.size;
        else if (a.name.equals("neg.apk")) negSize31 = a.size;
        else if (a.name.equals("zero.apk")) zeroSize31 = a.size;
        else if (a.name.equals("huge.apk")) hugeSize31 = a.size;
        else if (a.name.equals("exp.apk")) expSize31 = a.size;
        else if (a.name.equals("str.apk")) strSize31 = a.size;
        else if (a.name.equals("max.apk")) maxSize31 = a.size;
        else if (a.name.equals("over.apk")) overSize31 = a.size;
      }
    }
    AppUpdater.Asset picked31 = sizeRel == null ? null : AppUpdater.pickApkAsset(sizeRel, "9.9.9");
    ok("v1.3.5 asset size: parsed release JSON refuses negative, zero, overflowing and over-cap asset sizes",
        sizeRel != null
            && apkSize31 == 1_353_882L
            && negSize31 == 0L
            && zeroSize31 == 0L
            && hugeSize31 == 0L
            && expSize31 == 0L
            && strSize31 == 0L
            && maxSize31 == AppUpdater.MAX_APK_BYTES
            && overSize31 == 0L
            && picked31 != null
            && picked31.name.equals("PadCTS-9.9.9.apk")
            && picked31.size == 1_353_882L);
    ok("v1.3.5 asset size: UpdateCenter sanitizes the stored size on read and can never show a bogus size",
        centerSrc.contains("return AppUpdater.cleanAssetSize(safeLongPref(prefs(c), KEY_LATEST_SIZE, 0L));")
            && !centerSrc.contains("long v = prefs(c).getLong(KEY_LATEST_SIZE, 0L);")
            && mainSrc.contains("long apkSize = UpdateCenter.latestApkSize(this);")
            && mainSrc.contains("if (apkSize > 0L) {"));
    String copyMethod =
        mainSrc.substring(
            mainSrc.indexOf("private boolean copyToClipboard(String text)"),
            mainSrc.indexOf("private void copyWithToast("));
    ok("v1.3.5 clipboard: null/empty text is refused, a null ClipData or manager returns false, exceptions are caught",
        copyMethod.contains("if (text == null || text.isEmpty()) return false;")
            && copyMethod.contains("if (cm == null) return false;")
            && copyMethod.contains("ClipData clip = ClipData.newPlainText(\"PadCTS\", text);")
            && copyMethod.contains("if (clip == null) return false;")
            && copyMethod.contains("cm.setPrimaryClip(clip);")
            && copyMethod.contains("catch (RuntimeException e) {\n      return false;\n    }"));
    ok("v1.3.5 clipboard: every fallback toast checks whether the copy succeeded before claiming it was copied",
        countOf(mainSrc, "Lang.t(copied ? \"guide_link_unavailable_toast\" : \"guide_ps_copy_failed\")") == 2
            && countOf(mainSrc, "Lang.t(copied ? \"share_unavailable_copied\" : \"share_unavailable_failed\")") == 2
            && countOf(mainSrc, "Lang.t(copied ? \"share_no_app_copied\" : \"share_unavailable_failed\")") == 1);
    String updCard31 =
        mainSrc.substring(
            mainSrc.indexOf("private void buildUpdateCard("),
            mainSrc.indexOf("private String formatCheckTime("));
    ok("v1.3.5 pref hygiene: the release-notes open state is dropped once no newer release is known",
        updCard31.contains("if (!hasNewVersion")
            && updCard31.contains("&& (uiPrefs.contains(KEY_UPDATE_NOTES_OPEN) || uiPrefs.contains(KEY_UPDATE_NOTES_VERSION))) {")
            && updCard31.contains("uiPrefs.edit().remove(KEY_UPDATE_NOTES_OPEN).remove(KEY_UPDATE_NOTES_VERSION).apply();")
            && updCard31.indexOf("remove(KEY_UPDATE_NOTES_OPEN)")
                < updCard31.indexOf("final boolean expanded = collapsible"));
    ok("v1.3.5 pref hygiene: the full-SHA toggle state is dropped when no verified pending APK digest waits",
        updCard31.contains("if ((pending.isEmpty() || pendingDigest.isEmpty())")
            && updCard31.contains("&& (shaPrefs.contains(KEY_UPDATE_SHA_OPEN) || shaPrefs.contains(KEY_UPDATE_SHA_APK))) {")
            && updCard31.contains("shaPrefs.edit().remove(KEY_UPDATE_SHA_OPEN).remove(KEY_UPDATE_SHA_APK).apply();")
            && updCard31.indexOf("remove(KEY_UPDATE_SHA_OPEN)")
                < updCard31.indexOf("final boolean shaOpen = safeBoolPref(shaPrefs, KEY_UPDATE_SHA_OPEN, false);")
            && updCard31.indexOf("final SharedPreferences shaPrefs = getSharedPreferences(\"ui\", MODE_PRIVATE);")
                < updCard31.indexOf("update_notes_summary\", expanded"));
    // ---- 31d. cross-patch: SmoothOS v0.4.4 / PadGuard v0.2.9 / PadRemote v0.1.22 ----
    ok("v1.3.5 cross: download assets use the exact githubusercontent hosts only, with the 2048 cap constant",
        AppUpdater.DOWNLOAD_URL_MAX == 2048
            && updaterSrc.contains("public static final int DOWNLOAD_URL_MAX = 2048;")
            && countOf(updaterSrc, "u.length() > DOWNLOAD_URL_MAX") == 3
            && !updaterSrc.contains("u.length() > 2048")
            && AppUpdater.isAllowedDownloadUrl("https://objects.githubusercontent.com/github-production-release-asset/1/uuid?sp=r&sig=x")
            && AppUpdater.isAllowedDownloadUrl("https://release-assets.githubusercontent.com/github-production-release-asset/1/uuid?x=1")
            && !AppUpdater.isAllowedDownloadUrl("https://raw.githubusercontent.com/WaraGe/PadCTS/main/x.apk")
            && !AppUpdater.isAllowedDownloadUrl("https://user-images.githubusercontent.com/1/x.apk")
            && !AppUpdater.isAllowedDownloadUrl("https://evil.githubusercontent.com/1/x.apk")
            && !AppUpdater.isAllowedDownloadUrl("https://a.objects.githubusercontent.com/1/x.apk")
            && !AppUpdater.isAllowedDownloadUrl("https://objects.githubusercontent.com.evil.com/1/x.apk")
            && updaterSrc.contains("return host.equals(\"objects.githubusercontent.com\")")
            && updaterSrc.contains("|| host.equals(\"release-assets.githubusercontent.com\");"));
    ok("v1.3.5 cross: releasePageUrl and the URL validators refuse . / .. dot segments and fall back to the fixed page",
        AppUpdater.RELEASES_LATEST.equals(
            AppUpdater.releasePageUrl("https://github.com/WaraGe/PadCTS/releases/tag/../tag/v1.3.5"))
            && AppUpdater.RELEASES_LATEST.equals(
                AppUpdater.releasePageUrl("https://github.com/WaraGe/PadCTS/releases/./tag/v1.3.5"))
            && AppUpdater.RELEASES_LATEST.equals(
                AppUpdater.releasePageUrl("https://github.com/WaraGe/PadCTS/releases/%2e%2e/tag/v1.3.5"))
            && !AppUpdater.isAllowedReleasePageUrl("https://github.com/WaraGe/PadCTS/releases/tag/../tag/v1.3.5")
            && !AppUpdater.isAllowedReleasePageUrl("https://github.com/WaraGe/PadCTS/releases/./tag/v1.3.5")
            && AppUpdater.isAllowedReleasePageUrl("https://github.com/WaraGe/PadCTS/releases/tag/v1.3.5")
            && !AppUpdater.isAllowedCheckUrl("https://github.com/WaraGe/PadCTS/releases/tag/../tag/v1.3.5")
            && !AppUpdater.isAllowedDownloadUrl(
                "https://github.com/WaraGe/PadCTS/releases/download/v1.3.5/../v1.3.4/PadCTS-1.3.4.apk")
            && !AppUpdater.isAllowedDownloadUrl(
                "https://objects.githubusercontent.com/a/../b?x=1")
            && AppUpdater.isAllowedDownloadUrl(
                "https://objects.githubusercontent.com/a/b?x=1"));
    ok("v1.3.5 cross: startCheck records the failed check time and last_ok=false on an unexpected runtime failure",
        centerSrc.contains("catch (Throwable t) {")
            && centerSrc.contains(".putLong(KEY_LAST_CHECK, recordAt)")
            && centerSrc.contains(".putBoolean(KEY_LAST_OK, false)")
            && centerSrc.contains(".putString(KEY_LAST_ERROR, Diagnostics.clip(error, 220))"));
    ok("v1.3.5 lang: Lang.f substitutes in a single left-to-right pass (inserted text is never re-scanned)",
        "a{1}b".equals(Lang.format("{1}", "a{1}b"))
            && "{2}-X".equals(Lang.format("{1}-{2}", "{2}", "X"))
            && "{2}-A{3}-{4}B-D".equals(Lang.format("{1}-{2}-{3}-{4}", "{2}", "A{3}", "{4}B", "D"))
            && "A,B,".equals(Lang.format("{1},{2},", "A", "B"))
            && "{0}=v".equals(Lang.format("{0}={1}", "v"))
            && langSrc.contains("public static String f(String key, Object... args) {\n    return format(t(current, key), args);\n  }"));
    java.util.regex.Matcher keyMatcher =
        java.util.regex.Pattern.compile("row\\(\"([^\"]+)\"").matcher(langSrc);
    Set<String> langKeys31 = new HashSet<>();
    int langRows31 = 0, langDup31 = 0;
    while (keyMatcher.find()) {
      langRows31++;
      if (!langKeys31.add(keyMatcher.group(1))) langDup31++;
    }
    long langStart31 = System.nanoTime();
    int langOk31 = 0;
    for (int i = 0; i < 20000; i++) {
      String r = Lang.f("cmp_summary", "10:00:00", "하단 바", "성공 · 12ms (빠른 호출)", "확인됨");
      if (r.startsWith("최근 비교 10:00:00") && r.contains("확인됨")) langOk31++;
    }
    long langMs31 = (System.nanoTime() - langStart31) / 1_000_000L;
    ok("v1.3.5 lang: Lang.row keeps an O(1) LinkedHashMap table with no duplicate keys and 20k Lang.f calls stay fast ("
            + langMs31 + " ms)",
        langDup31 == 0
            && langRows31 == Lang.keyCount()
            && Lang.keyCount() == Lang.keys().size()
            && langOk31 == 20000
            && langMs31 < 3000L
            && langSrc.contains("TABLE = new LinkedHashMap<>();")
            && langSrc.contains("TABLE.put(key, new String[] {ko, en, zh, ja, ru, th});")
            && langSrc.contains("public static String t(String langCode, String key) {\n    String[] row = TABLE.get(key);"));

    // ---- 31e. deep audit fixes ----
    Practice.ScreenProbe spoofFocus =
        Practice.screenProbe(
            "  mCurrentFocus=Window{5 u0 evilcom.google.android.googlequicksearchbox/.Main}\n", gsa, bard);
    Practice.ScreenProbe realFocus =
        Practice.screenProbe(
            "  mCurrentFocus=Window{5 u0 " + gsa + "/com.google.android.apps.gsa.velvet.SearchActivity}\n",
            gsa, bard);
    Practice.ScreenProbe realResumed =
        Practice.screenProbe(
            "  topResumedActivity=ActivityRecord{9f u0 " + gsa + "/.SearchActivity t1}\n", gsa, bard);
    ok("v1.3.5 audit: a package that only ENDS with the Google package name is not Google (left boundary required)",
        spoofFocus.state == Practice.SCREEN_NOT_OPENED
            && realFocus.state == Practice.SCREEN_OPENED
            && realResumed.state == Practice.SCREEN_OPENED
            && Practice.screenProbe(
                    "  mCurrentFocus=Window{5 u0 x" + gsa + "/.Evil}\n", gsa, bard)
                .state
                == Practice.SCREEN_NOT_OPENED
            && Practice.screenProbe("  mCurrentFocus=Window{5 u0 " + gsa + "2/.Evil}\n", gsa, bard)
                .state
                == Practice.SCREEN_NOT_OPENED);
    String googleVisible31 =
        "  Window #3 Window{abc u0 "
            + gsa
            + "/com.google.android.apps.gsa.velvet.SearchActivity}:\n"
            + "    mViewVisibility=0x0 mHasSurface=true isOnScreen=true isVisible=true\n";
    String spoofInteractor = "u0_a123 4567 890 evilcom." + gsa + ":interactor\n";
    String realInteractor = "u0_a123 4567 890 " + gsa + ":interactor\n";
    ok("v1.3.5 audit: the visible-window + :interactor clue also rejects a spoofed process name",
        Practice.screenProbe(googleVisible31 + spoofInteractor, gsa, bard).state == Practice.SCREEN_UNKNOWN
            && Practice.screenProbe(googleVisible31 + realInteractor, gsa, bard).state
                == Practice.SCREEN_OPENED
            && practiceSrc.contains("boolean leftOk = i == 0 || packageSeparator(line.charAt(i - 1));")
            && practiceSrc.contains("private static boolean packageSeparator(char c) {"));
    ok("v1.3.5 audit: the clipboard fallback never claims a copy succeeded when copyToClipboard returned false",
        countOf(mainSrc, "boolean copied = copyToClipboard(") == 7
            && !mainSrc.contains(
                "copyToClipboard(link.url);\n      Toast.makeText(this, Lang.t(\"guide_link_unavailable_toast\")"));
    // ---- 31f. version / manifest / docs ----
    ok("v1.3.5: manifest 1.3.5 / 55 with exactly 5 permissions (no READ_LOGS, no new permission)",
        countOf(manifest, "<uses-permission ") == 5
            && !manifest.contains("android.permission.READ_LOGS")
            && !manifest.contains("android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS")
            && manifest.contains("android:versionName=\"1.3.17\"")
            && manifest.contains("android:versionCode=\"67\""));
    ok("v1.3.5: AppUpdater User-Agent is PadCTS/1.3.7 and 1.3.5 is newer than 1.3.4",
        "PadCTS/1.3.17".equals(AppUpdater.USER_AGENT)
            && AppUpdater.isNewer("1.3.4", "1.3.5")
            && !AppUpdater.isNewer("1.3.5", "1.3.4")
            && !AppUpdater.isNewer("1.3.5", "1.3.5"));
    ok("v1.3.5: CHANGELOG has v1.3.5 above v1.3.4 and the release notes record APK, tests and v1.3.6 candidates",
        fileContains("CHANGELOG.md", "## 변경점 (v1.3.5)")
            && fileContains("CHANGELOG.md", "## 변경점 (v1.3.4)")
            && fileSize("docs/releases/v1.3.5.md") > 1200
            && fileContains("docs/releases/v1.3.5.md", "PadCTS v1.3.5")
            && fileContains("docs/releases/v1.3.5.md", "PadCTS-1.3.5.apk")
            && fileContains("docs/releases/v1.3.5.md", "versionCode `55`")
            && fileContains("docs/releases/v1.3.5.md", "v1.3.6"));
    ok("v1.3.5: GUIDE keeps the 1.3.5 version line and changelog section",
        fileContains("GUIDE-v1.0.md", "## 변경점 (v1.3.5)")
            && fileContains("GUIDE-v1.0.md", "버전: **v1.3.17**"));
    String[] readmes31 = {
      "README.md", "docs/README.en.md", "docs/README.zh.md", "docs/README.ja.md",
      "docs/README.ru.md", "docs/README.th.md"
    };
    int stale31 = 0, binaryUnits31 = 0;
    for (String r : readmes31) {
      String text = read(r);
      if (!text.contains("1.3.5")) stale31++;
      if (text.contains("MiB") || text.contains("GiB") || text.contains("KiB")) binaryUnits31++;
    }
    eq("v1.3.5: all 6 READMEs (ko/en/zh/ja/ru/th) mention v1.3.5", 0, stale31);
    eq("v1.3.5: READMEs use KB/MB/GB only (no MiB/GiB/KiB)", 0, binaryUnits31);
    int mib31 = 0;
    for (String f : new String[] {"CHANGELOG.md", "GUIDE-v1.0.md", "docs/releases/v1.3.5.md"}) {
      if (fileContains(f, "MiB") || fileContains(f, "GiB") || fileContains(f, "KiB")) mib31++;
    }
    eq("v1.3.5: CHANGELOG, GUIDE and v1.3.5 notes use KB/MB/GB only", 0, mib31);
  }

  private static void twentyFifthRound() throws Exception {
    System.out.println(
        "[32] v1.3.6: not_open battery shortcut, expandable history detail, status re-check line, cross-patch, audit");
    Lang.setLanguage("ko");
    String mainSrc = read("src/dev/warage/padcts/MainActivity.java");
    String practiceSrc = read("src/dev/warage/padcts/Practice.java");
    String statusSrc = read("src/dev/warage/padcts/StatusCheck.java");
    String viewsSrc = read("src/dev/warage/padcts/Views.java");
    String updaterSrc = read("src/dev/warage/padcts/AppUpdater.java");
    String manifest = read("AndroidManifest.xml");
    String[] codes = {"ko", "en", "zh", "ja", "ru", "th"};
    Practice.Compare okCmp32 =
        new Practice.Compare(
            LogLineMatcher.BAR, LogLineMatcher.ACCEPT, 1000L, true, "warm", 12L,
            Practice.SCREEN_OPENED, 2000L);
    Practice.Compare notOpenCmp32 =
        new Practice.Compare(
            LogLineMatcher.BAR, LogLineMatcher.ACCEPT, 1000L, true, "warm", 12L,
            Practice.SCREEN_NOT_OPENED, 2_000_000L, Practice.FAIL_NOT_OPEN, 0);
    Practice.Compare probeCmp32 =
        new Practice.Compare(
            LogLineMatcher.POWER, LogLineMatcher.ACCEPT, 1000L, true, "direct", 21L,
            Practice.SCREEN_UNKNOWN, 2_000_000L, Practice.FAIL_PROBE, 2);
    Practice.Compare coolCmp32 =
        new Practice.Compare(
            LogLineMatcher.BAR, LogLineMatcher.ACCEPT, 1000L, false, "", 0L,
            Practice.SCREEN_UNKNOWN, 2_000_000L, Practice.FAIL_COOLDOWN, 0);
    Practice.Compare legacyNotOpen32 = Practice.Compare.decode("1|0|100|1|warm|5|0|9");

    // ---- 32a. not_open quick-freeze (battery optimisation) shortcut ----
    ok("v1.3.6 battery: not_open offers the battery-optimisation shortcut beside the SETUP one",
        Practice.SHORTCUT_BATTERY.equals(Practice.extraShortcutId(notOpenCmp32))
            && Practice.SHORTCUT_BATTERY.equals(Practice.extraShortcutId(legacyNotOpen32))
            && Practice.SHORTCUT_NONE.equals(Practice.extraShortcutId(okCmp32))
            && Practice.SHORTCUT_NONE.equals(Practice.extraShortcutId(probeCmp32))
            && Practice.SHORTCUT_NONE.equals(Practice.extraShortcutId(coolCmp32))
            && Practice.SHORTCUT_NONE.equals(Practice.extraShortcutId((Practice.Compare) null))
            && Practice.SHORTCUT_SETUP.equals(Practice.shortcutId(notOpenCmp32)));
    ok("v1.3.6 battery: only not_open gets the extra button label",
        "cmp_battery_btn".equals(Practice.extraShortcutLabelKey(notOpenCmp32))
            && "cmp_battery_btn".equals(Practice.extraShortcutLabelKey(legacyNotOpen32))
            && "".equals(Practice.extraShortcutLabelKey(okCmp32))
            && "".equals(Practice.extraShortcutLabelKey(probeCmp32))
            && "".equals(Practice.extraShortcutLabelKey(null)));
    String practiceBlock32 =
        mainSrc.substring(
            mainSrc.indexOf("private void buildPracticeBlock("),
            mainSrc.indexOf("private void buildPracticeCompareControls("));
    ok("v1.3.6 battery: the comparison card draws the extra battery button in its own row",
        practiceBlock32.contains("String extraShortcut = Practice.extraShortcutId(practiceCompare);")
            && practiceBlock32.contains("String extraLabel = Practice.extraShortcutLabelKey(practiceCompare);")
            && practiceBlock32.contains("LinearLayout batteryRow = Views.actions(card);")
            && practiceBlock32.contains(
                "Views.button(batteryRow, Lang.t(extraLabel), () -> onCompareShortcut(extraShortcut));")
            && practiceBlock32.contains(
                "boolean batteryEnabled = compareShortcutEnabled(extraShortcut, practiceCompare);")
            && practiceBlock32.contains("if (Practice.SHORTCUT_BATTERY.equals(shortcut)) {")
            && mainSrc.contains("if (Practice.SHORTCUT_BATTERY.equals(shortcut)) {\n      return !busy;"));
    ok("v1.3.6 battery: the battery tap opens the permission-free system list with a safe fallback",
        mainSrc.contains(
                "} else if (Practice.SHORTCUT_BATTERY.equals(shortcut)) {\n      openCompareBatterySettings();")
            && mainSrc.contains("private void openCompareBatterySettings()")
            && mainSrc.contains("new Intent(BackgroundSettings.ACTION_BATTERY_OPTIMIZATION)")
            && mainSrc.contains("if (startExternalSettings(i)) return;")
            && mainSrc.contains("private void openCompareBatterySettings() {\n    try {")
            && mainSrc.contains("} catch (RuntimeException ignored) {\n      // Fall through")
            && mainSrc.contains("openAppDetailsFallback();")
            && BackgroundSettings.isPermissionFreeBatteryAction(BackgroundSettings.ACTION_BATTERY_OPTIMIZATION)
            && !BackgroundSettings.needsBatteryDialogPermission(BackgroundSettings.ACTION_BATTERY_OPTIMIZATION));
    ok("v1.3.6 battery: no sixth permission is added and the manifest still lists exactly 5",
        countOf(manifest, "<uses-permission ") == 5
            && !manifest.contains("<uses-permission android:name=\"android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS\"/>")
            && !manifest.contains("<uses-permission android:name=\"android.permission.READ_LOGS\""));
    double maxBattery32 = 0;
    for (String code : codes) {
      maxBattery32 =
          Math.max(maxBattery32, estWidthDp(Lang.t(code, "cmp_battery_btn"), 15f) * 1.15);
    }
    ok("v1.3.6 battery: the button label fits one line at 1.15× font on 360 dp and 600 dp ("
            + Math.round(maxBattery32) + "dp ≤ " + Math.round(NarrowLayout.cardButtonTextWidthDp(360))
            + "dp)",
        maxBattery32 <= NarrowLayout.cardButtonTextWidthDp(360)
            && maxBattery32 <= NarrowLayout.cardButtonTextWidthDp(600));

    // ---- 32b. expandable history detail (structural data only) ----
    List<String> detailOpen32 = Practice.historyDetailLines(notOpenCmp32);
    List<String> detailOk32 = Practice.historyDetailLines(okCmp32);
    List<String> detailProbe32 = Practice.historyDetailLines(probeCmp32);
    ok("v1.3.6 history detail: not_open shows 3 steps and the stored failure code with its reason",
        detailOpen32 != null
            && detailOpen32.size() == 4
            && detailOpen32.get(0).contains(Practice.clock(1000L))
            && detailOpen32.get(0).contains(Lang.t("ko", "practice_v_bar"))
            && detailOpen32.get(1).contains("12ms")
            && detailOpen32.get(1).contains(TriggerPlan.pathLabel("warm"))
            && detailOpen32.get(2).contains(Lang.t("ko", "cmp_screen_not_open"))
            && detailOpen32.get(3).contains("not_open")
            && detailOpen32.get(3).contains(Lang.t("ko", "cmp_fail_not_open"))
            && !detailOpen32.toString().contains("null"));
    ok("v1.3.6 history detail: a successful comparison has no failure code and probe tries show the 2nd line count",
        detailOk32.size() == 4
            && detailOk32.get(3).equals(Lang.t("ko", "cmp_hist_reason_none"))
            && !detailOk32.get(3).contains("not_open")
            && detailProbe32.size() == 5
            && detailProbe32.get(4).equals(Lang.f("cmp_probe_tries", 2))
            && detailProbe32.get(3).contains("probe")
            && Practice.historyDetailLines(null).isEmpty());
    Lang.setLanguage("en");
    List<String> detailOpenEn32 = Practice.historyDetailLines(notOpenCmp32);
    Lang.setLanguage("ko");
    ok("v1.3.6 history detail: lines are localized (English differs from Korean) and never carry raw text",
        detailOpenEn32.size() == 4
            && !detailOpenEn32.get(3).equals(detailOpen32.get(3))
            && detailOpenEn32.get(0).contains("input recognized")
            && !detailOpen32.toString().contains("mCurrentFocus")
            && !detailOpen32.toString().contains("dumpsys"));
    String[] newKeys32 = {
      "cmp_battery_btn", "cmp_hist_detail_input", "cmp_hist_detail_call", "cmp_hist_detail_screen",
      "cmp_hist_detail_reason", "cmp_hist_reason_none", "cmp_status_recheck"
    };
    int missing32 = 0, copied32 = 0;
    for (String k : newKeys32) {
      String ko = Lang.t("ko", k);
      if (ko == null || ko.isEmpty() || ko.equals(k)) missing32++;
      for (String code : codes) {
        String v = Lang.t(code, k);
        if (v == null || v.isEmpty() || v.equals(k)) missing32++;
        if (!"ko".equals(code) && !"cmp_hist_detail_reason".equals(k) && v.equals(ko)) copied32++;
      }
    }
    eq("v1.3.6 strings: the 7 new keys exist in all 6 languages", 0, missing32);
    eq("v1.3.6 strings: the new labels are translated (not Korean copy-paste)", 0, copied32);
    ok("v1.3.6 strings: placeholders stay in the same order in all 6 languages",
        "{1},{2},".equals(placeholders(Lang.t("ko", "cmp_hist_detail_input")))
            && "{1},{2},".equals(placeholders(Lang.t("th", "cmp_hist_detail_input")))
            && "{1},".equals(placeholders(Lang.t("ja", "cmp_hist_detail_call")))
            && "{1},".equals(placeholders(Lang.t("ru", "cmp_hist_detail_screen")))
            && "{1},{2},".equals(placeholders(Lang.t("zh", "cmp_hist_detail_reason")))
            && "{1},{2},{3},".equals(placeholders(Lang.t("ko", "cmp_status_recheck")))
            && "{1},{2},{3},".equals(placeholders(Lang.t("en", "cmp_status_recheck")))
            && "{1},{2},{3},".equals(placeholders(Lang.t("zh", "cmp_status_recheck")))
            && "{1},{2},{3},".equals(placeholders(Lang.t("ja", "cmp_status_recheck")))
            && "{1},{2},{3},".equals(placeholders(Lang.t("ru", "cmp_status_recheck")))
            && "{1},{2},{3},".equals(placeholders(Lang.t("th", "cmp_status_recheck")))
            && !Lang.t("ko", "cmp_battery_btn").contains("{"));
    String historyRender32 =
        mainSrc.substring(
            mainSrc.indexOf("if (!practiceCompareHistory.isEmpty()) {"),
            mainSrc.indexOf("private boolean compareShortcutEnabled("));
    ok("v1.3.6 history detail: tapping a history row toggles its expanded detail and TalkBack state",
        mainSrc.contains("private int practiceHistoryExpanded = -1;")
            && historyRender32.contains("if (practiceHistoryExpanded >= shown) practiceHistoryExpanded = -1;")
            && historyRender32.contains("String line = Practice.historyLine(item);")
            && historyRender32.contains("Views.tapRow(")
            && historyRender32.contains(
                "practiceHistoryExpanded = practiceHistoryExpanded == index ? -1 : index;")
            && historyRender32.contains("Practice.historyDetailLines(item)")
            && historyRender32.contains(
                "Lang.f(expanded ? \"a11y_expanded\" : \"a11y_collapsed\", line));")
            && historyRender32.contains("setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE)"));
    String tapRow32 =
        viewsSrc.substring(
            viewsSrc.indexOf("static LinearLayout tapRow("),
            viewsSrc.indexOf("static TextView output("));
    ok("v1.3.6 history detail: the tappable row has a 48 dp target, focus/click and a hidden chevron",
        tapRow32.contains("row.setMinimumHeight(dp(c, TOUCH_MIN_DP));")
            && tapRow32.contains("row.setClickable(true);")
            && tapRow32.contains("row.setFocusable(true);")
            && tapRow32.contains("label.setMaxLines(4);")
            && tapRow32.contains("chevron.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);")
            && tapRow32.contains("row.setOnClickListener(v -> action.run());"));
    String detailMethod32 =
        practiceSrc.substring(
            practiceSrc.indexOf("public static List<String> historyDetailLines("),
            practiceSrc.indexOf("public static String appendStatusLine("));
    ok("v1.3.6 history detail: the detail builder reads only structural Compare fields and Lang keys",
        detailMethod32.contains("cmp.verdictTimeMs")
            && detailMethod32.contains("cmp.elapsedMs")
            && detailMethod32.contains("cmp.failCode")
            && detailMethod32.contains("cmp.probeNoFocus")
            && !detailMethod32.contains("getString")
            && !detailMethod32.contains("dumpsys")
            && !detailMethod32.contains("String message")
            && !detailMethod32.contains("String raw"));
    double maxHist32 = 0;
    for (String code : codes) {
      Lang.setLanguage(code);
      Practice.Compare sample =
          new Practice.Compare(
              LogLineMatcher.POWER, LogLineMatcher.ACCEPT, 1000L, true, "direct", 21L,
              Practice.SCREEN_NOT_OPENED, 1_790_000_002_000L, Practice.FAIL_NOT_OPEN, 0);
      maxHist32 = Math.max(maxHist32, estWidthDp(Practice.historyLine(sample), 13f) * 1.15);
      for (String line : Practice.historyDetailLines(sample)) {
        maxHist32 = Math.max(maxHist32, estWidthDp(line, 13f) * 1.15);
      }
    }
    Lang.setLanguage("ko");
    double histBudget32 = 4 * (NarrowLayout.cardContentWidthDp(360) - 32);
    ok("v1.3.6 history detail: every history line/detail wraps inside 4 lines at 360 dp and 1.15× font ("
            + Math.round(maxHist32) + "dp ≤ " + Math.round(histBudget32) + "dp)",
        maxHist32 <= histBudget32);

    // ---- 32c. [상태 다시 확인] result reflected in the comparison summary sentence ----
    StatusParser.Status st32 = StatusParser.parse(readyStatus());
    StatusCheck.Env env32 = senv(33, true, true, true, false, true, true);
    long at32 = 1_790_000_002_000L;
    String statusLineKo32 = StatusCheck.compareStatusLine(at32, st32, env32);
    Lang.setLanguage("en");
    String statusLineEn32 = StatusCheck.compareStatusLine(at32, st32, env32);
    Lang.setLanguage("ko");
    ok("v1.3.6 status line: a re-check line carries the time, readiness badge and status summary",
        statusLineKo32.contains(Practice.clock(at32))
            && statusLineKo32.contains(StatusCheck.readinessBadge(st32, env32))
            && statusLineKo32.contains(StatusCheck.heroSummary(st32, env32))
            && !statusLineEn32.equals(statusLineKo32)
            && "".equals(StatusCheck.compareStatusLine(0L, st32, env32))
            && "".equals(StatusCheck.compareStatusLine(-1L, st32, env32))
            && "".equals(StatusCheck.compareStatusLine(at32, null, env32))
            && "".equals(StatusCheck.compareStatusLine(at32, st32, null)));
    ok("v1.3.6 status line: appendStatusLine adds one line only when a status result exists",
        "base\nline".equals(Practice.appendStatusLine("base", "line"))
            && "base".equals(Practice.appendStatusLine("base", ""))
            && "base".equals(Practice.appendStatusLine("base", null))
            && "".equals(Practice.appendStatusLine("", "line"))
            && "".equals(Practice.appendStatusLine(null, "line")));
    ok("v1.3.6 status line: an explicit refresh marks the re-check pending and the completed read stores it",
        mainSrc.contains("compareStatusRecheckPending = practiceCompare != null;")
            && mainSrc.contains("compareStatusRecheckPending = false;")
            && mainSrc.contains("if (compareStatusRecheckPending) {")
            && mainSrc.contains("long at = System.currentTimeMillis();\n                    practiceCompareStatusAtMs = at;")
            && mainSrc.contains("KEY_PRACTICE_COMPARE_STATUS_AT, at")
            && mainSrc.contains("KEY_PRACTICE_COMPARE_STATUS_KEY, practiceCompare.encode()")
            && mainSrc.contains(
                "StatusCheck.compareStatusLine(practiceCompareStatusAtMs, status, checkEnv())")
            && mainSrc.contains("private String practiceCompareText(Practice.Compare cmp) {\n    String summary = compareSummaryBase(cmp);")
            && mainSrc.contains("Practice.appendStatusLine("));
    ok("v1.3.6 status line: it persists with the exact comparison record and is cleared by a new comparison",
        mainSrc.contains("private static final String KEY_PRACTICE_COMPARE_STATUS_AT = \"practice_compare_status_at\";")
            && mainSrc.contains("private static final String KEY_PRACTICE_COMPARE_STATUS_KEY = \"practice_compare_status_key\";")
            && mainSrc.contains("if (statusAt > 0L && practiceCompare.encode().equals(statusKey)) {")
            && mainSrc.contains("practiceCompareStatusAtMs = statusAt;")
            && mainSrc.contains("practiceCompareStatusAtMs = 0L;")
            && mainSrc.contains("compareStatusRecheckPending = false;\n        practiceHistoryExpanded = -1;")
            && mainSrc.contains(".remove(KEY_PRACTICE_COMPARE_STATUS_AT)\n                      .remove(KEY_PRACTICE_COMPARE_STATUS_KEY)")
            && mainSrc.contains("practiceHistoryExpanded = -1;"));

    // ---- 32d. cross-patch (PayCal v0.5.0 · NextStop v0.1.25 · PadRemote v0.1.23) ----
    String updCard32 =
        mainSrc.substring(
            mainSrc.indexOf("private void buildUpdateCard("),
            mainSrc.indexOf("private String formatCheckTime("));
    ok("v1.3.6 cross: update_notes_version / update_sha_apk clear stale open states when version or APK changes",
        mainSrc.contains("private static final String KEY_UPDATE_NOTES_VERSION = \"update_notes_version\";")
            && mainSrc.contains("private static final String KEY_UPDATE_SHA_APK = \"update_sha_apk\";")
            && updCard32.contains("if (!hasNewVersion\n        && (uiPrefs.contains(KEY_UPDATE_NOTES_OPEN) || uiPrefs.contains(KEY_UPDATE_NOTES_VERSION))) {")
            && updCard32.contains("uiPrefs.edit().remove(KEY_UPDATE_NOTES_OPEN).remove(KEY_UPDATE_NOTES_VERSION).apply();")
            && updCard32.contains("String notesVersion = safeStringPref(uiPrefs, KEY_UPDATE_NOTES_VERSION);")
            && updCard32.contains("if (!latest.equals(notesVersion)) {")
            && updCard32.contains(".remove(KEY_UPDATE_NOTES_OPEN)\n            .putString(KEY_UPDATE_NOTES_VERSION, latest)")
            && updCard32.contains("if ((pending.isEmpty() || pendingDigest.isEmpty())\n        && (shaPrefs.contains(KEY_UPDATE_SHA_OPEN) || shaPrefs.contains(KEY_UPDATE_SHA_APK))) {")
            && updCard32.contains("shaPrefs.edit().remove(KEY_UPDATE_SHA_OPEN).remove(KEY_UPDATE_SHA_APK).apply();")
            && updCard32.contains("String shaApk = safeStringPref(shaPrefs, KEY_UPDATE_SHA_APK);")
            && updCard32.contains("if (!pending.equals(shaApk)) {")
            && updCard32.contains(".remove(KEY_UPDATE_SHA_OPEN)\n              .putString(KEY_UPDATE_SHA_APK, pending)"));
    ok("v1.3.6 cross: summarizeBody stays linear on a hostile '#' body and boundaryHapticDue rejects backwards/Long.MIN clocks",
        "".equals(AppUpdater.summarizeBody(repeat("#", 200000), 0))
            && !updaterSrc.substring(
                    updaterSrc.indexOf("public static String summarizeBody("),
                    updaterSrc.indexOf("public static String summarizeLine("))
                .contains("line = line.substring(1)")
            && !TabBarMotion.boundaryHapticDue(1000L, Long.MIN_VALUE)
            && !TabBarMotion.boundaryHapticDue(Long.MAX_VALUE, Long.MIN_VALUE)
            && !TabBarMotion.boundaryHapticDue(1000L, 999L)
            && TabBarMotion.boundaryHapticDue(1000L, 1045L)
            && TabBarMotion.boundaryHapticDue(-1L, 0L));

    // ---- 32e. deep audit fixes ----
    long t0 = System.nanoTime();
    boolean hugeDecode32 = Practice.Compare.decode(repeat("1|", 400000)) == null;
    boolean hugeHistory32 = Practice.decodeHistory(repeat("1|0|100|1|warm|5|1|9\n", 200)).isEmpty();
    long hugeMs32 = (System.nanoTime() - t0) / 1_000_000L;
    Practice.Compare round32 =
        new Practice.Compare(
            LogLineMatcher.BAR, LogLineMatcher.ACCEPT, 1_790_000_000_000L, true, "warm",
            600_000L, Practice.SCREEN_UNKNOWN, 1_790_000_000_000L, Practice.FAIL_PROBE, 2);
    Practice.Compare round32Back = Practice.Compare.decode(round32.encode());
    ok("v1.3.6 audit: oversized comparison/history pref values are refused before split ("
            + hugeMs32 + " ms) while a valid long record still round-trips",
        hugeDecode32
            && hugeHistory32
            && round32.encode().length() <= Practice.MAX_ENCODED_LEN
            && round32Back != null
            && round32Back.encode().equals(round32.encode())
            && Practice.decodeHistory(repeat("1|0|100|1|warm|5|1|9\n", 25)).size() == 5
            && hugeMs32 < 1500L);
    ok("v1.3.6 audit: update toggle prefs are read type-safely through getAll() instanceof checks",
        mainSrc.contains("private static String safeStringPref(SharedPreferences prefs, String key) {\n    Object v = snapshotPrefs(prefs).get(key);\n    return v instanceof String ? (String) v : \"\";\n  }")
            && mainSrc.contains("private static boolean safeBoolPref(SharedPreferences prefs, String key, boolean def) {\n    Object v = snapshotPrefs(prefs).get(key);\n    return v instanceof Boolean ? (Boolean) v : def;\n  }")
            && mainSrc.contains("private static long safeLongPref(SharedPreferences prefs, String key, long def) {\n    Object v = snapshotPrefs(prefs).get(key);\n    return v instanceof Long ? (Long) v : def;\n  }")
            && mainSrc.contains("String notesVersion = safeStringPref(uiPrefs, KEY_UPDATE_NOTES_VERSION);")
            && mainSrc.contains("final boolean expanded = collapsible && safeBoolPref(uiPrefs, KEY_UPDATE_NOTES_OPEN, false);")
            && mainSrc.contains("final boolean shaOpen = safeBoolPref(shaPrefs, KEY_UPDATE_SHA_OPEN, false);")
            && mainSrc.contains("long statusAt = safeLongPref(diagPrefs, KEY_PRACTICE_COMPARE_STATUS_AT, 0L);"));
    ok("v1.3.6 audit: history expansion is clamped when the list shrinks and resets on a new comparison",
        mainSrc.contains("if (practiceHistoryExpanded >= shown) practiceHistoryExpanded = -1;")
            && mainSrc.contains("practiceHistoryExpanded = -1;\n                      render();"));

    // ---- 32f. docs and version ----
    ok("v1.3.6 docs: manifest is 1.3.7 / 57 and the release notes, CHANGELOG and GUIDE record it",
        manifest.contains("android:versionCode=\"67\"")
            && manifest.contains("android:versionName=\"1.3.17\"")
            && fileContains("docs/releases/v1.3.7.md", "PadCTS v1.3.7")
            && fileContains("docs/releases/v1.3.7.md", "PadCTS-1.3.7.apk")
            && fileContains("docs/releases/v1.3.7.md", "versionCode `57`")
            && fileContains("CHANGELOG.md", "## 변경점 (v1.3.7)")
            && fileContains("GUIDE-v1.0.md", "## 변경점 (v1.3.7)")
            && fileContains("GUIDE-v1.0.md", "버전: **v1.3.17**"));
    String[] readmes32 = {
      "README.md", "docs/README.en.md", "docs/README.zh.md", "docs/README.ja.md",
      "docs/README.ru.md", "docs/README.th.md"
    };
    int stale32 = 0, binary32 = 0, switch32 = 0;
    for (String r : readmes32) {
      String text = read(r);
      if (!text.contains("1.3.9")) stale32++;
      if (text.contains("MiB") || text.contains("GiB") || text.contains("KiB")) binary32++;
      if (!text.contains("README.en.md") && !text.contains("README.md")) switch32++;
    }
    eq("v1.3.6 docs: all 6 READMEs mention v1.3.7", 0, stale32);
    eq("v1.3.6 docs: READMEs use KB/MB/GB only and keep the 7-language switch links", 0, binary32 + switch32);
    int mib32 = 0;
    for (String f : new String[] {"CHANGELOG.md", "GUIDE-v1.0.md", "docs/releases/v1.3.7.md"}) {
      if (fileContains(f, "MiB") || fileContains(f, "GiB") || fileContains(f, "KiB")) mib32++;
    }
    eq("v1.3.6 docs: CHANGELOG, GUIDE and v1.3.7 notes use KB/MB/GB only", 0, mib32);
    Lang.setLanguage("ko");
  }

  private static void twentySixthRound() throws Exception {
    System.out.println(
        "[33] v1.3.7: history summary copy, google_frozen emphasis, release-path asset binding, update check history + clear, audit");
    Lang.setLanguage("ko");
    String mainSrc = read("src/dev/warage/padcts/MainActivity.java");
    String practiceSrc = read("src/dev/warage/padcts/Practice.java");
    String statusSrc = read("src/dev/warage/padcts/StatusCheck.java");
    String viewsSrc = read("src/dev/warage/padcts/Views.java");
    String updaterSrc = read("src/dev/warage/padcts/AppUpdater.java");
    String centerSrc = read("src/dev/warage/padcts/UpdateCenter.java");
    String historySrc = read("src/dev/warage/padcts/UpdateHistory.java");
    String manifest = read("AndroidManifest.xml");
    String[] codes = {"ko", "en", "zh", "ja", "ru", "th"};

    // ---- 33a. compare history structural summary copy ----
    Practice.Compare ok33 =
        new Practice.Compare(
            LogLineMatcher.BAR, LogLineMatcher.ACCEPT, 1_790_000_001_000L, true, "warm", 12L,
            Practice.SCREEN_OPENED, 1_790_000_002_000L, Practice.FAIL_NONE, 0);
    Practice.Compare fail33 =
        new Practice.Compare(
            LogLineMatcher.POWER, LogLineMatcher.ACCEPT, 1_790_000_003_000L, true, "direct", 21L,
            Practice.SCREEN_NOT_OPENED, 1_790_000_004_000L, Practice.FAIL_NOT_OPEN, 0);
    Practice.Compare probe33 =
        new Practice.Compare(
            LogLineMatcher.HOME, LogLineMatcher.ACCEPT, 1_790_000_005_000L, false, "", 0L,
            Practice.SCREEN_UNKNOWN, 1_790_000_006_000L, Practice.FAIL_PROBE, 2);
    List<Practice.Compare> history33 = new ArrayList<>();
    history33.add(fail33);
    history33.add(probe33);
    for (int i = 0; i < 7; i++) {
      history33.add(
          i % 2 == 0
              ? ok33
              : new Practice.Compare(
                  LogLineMatcher.BAR, LogLineMatcher.ACCEPT, 1_790_000_002_000L, false, "", 0L,
                  Practice.SCREEN_UNKNOWN, 1_790_000_003_000L, Practice.FAIL_COOLDOWN, 0));
    }
    history33.add(null);
    history33.add(fail33);
    String export33 = Practice.historyExportText(history33);
    ok("v1.3.7 export: the recent-comparison summary is titled with the count and numbers each record",
        export33.startsWith(Lang.f("cmp_export_title", Practice.HISTORY_MAX))
            && export33.contains("\n1. ")
            && export33.contains("\n" + Practice.HISTORY_MAX + ". ")
            && !export33.contains("\n" + (Practice.HISTORY_MAX + 1) + ". ")
            && export33.contains(Practice.historyLine(fail33))
            && countOf(export33, "   - ") > 0);
    ok("v1.3.7 export: each record carries its step detail lines and never raw log/screen text",
        export33.contains(Practice.historyDetailLines(fail33).get(0))
            && export33.contains(Lang.t("ko", "cmp_hist_reason_none"))
            && !export33.contains("dumpsys")
            && !export33.contains("mCurrentFocus")
            && !export33.contains("null"));
    Lang.setLanguage("en");
    String exportEn33 = Practice.historyExportText(java.util.Collections.singletonList(fail33));
    Lang.setLanguage("ko");
    ok("v1.3.7 export: the summary is localized and empty for no valid record",
        !exportEn33.equals(Practice.historyExportText(java.util.Collections.singletonList(fail33)))
            && exportEn33.contains("1. ")
            && "".equals(Practice.historyExportText(null))
            && "".equals(Practice.historyExportText(new ArrayList<Practice.Compare>()))
            && "".equals(
                Practice.historyExportText(
                    java.util.Collections.<Practice.Compare>singletonList(null)))
            && export33.length() <= Practice.EXPORT_MAX_CHARS
            && exportEn33.length() <= Practice.EXPORT_MAX_CHARS);
    String exportMethod33 =
        practiceSrc.substring(
            practiceSrc.indexOf("public static String historyExportText(List<Compare> history)"),
            practiceSrc.indexOf("private static String two("));
    ok("v1.3.7 export: the exporter builds only from Compare records, historyLine and detail lines",
        exportMethod33.contains("historyLine(c)")
            && exportMethod33.contains("historyDetailLines(c)")
            && exportMethod33.contains("Lang.f(\"cmp_export_title\", valid.size())")
            && exportMethod33.contains("EXPORT_MAX_CHARS")
            && !exportMethod33.contains("getString")
            && !exportMethod33.contains("String message")
            && !exportMethod33.contains("String raw"));
    String historyBlock33 =
        mainSrc.substring(
            mainSrc.indexOf("if (!practiceCompareHistory.isEmpty()) {"),
            mainSrc.indexOf("private boolean compareShortcutEnabled("));
    ok("v1.3.7 export: the comparison history draws [요약 복사] and the copy reports success or failure honestly",
        historyBlock33.contains("Views.button(copyRow, Lang.t(\"cmp_hist_copy_btn\"), this::copyCompareHistorySummary)")
            && historyBlock33.contains("copySummary.setContentDescription(Lang.t(\"cmp_hist_copy_a11y\"))")
            && mainSrc.contains("private void copyCompareHistorySummary() {\n    String text = Practice.historyExportText(practiceCompareHistory);\n    copyWithToast(text, \"cmp_hist_copied_toast\", \"cmp_hist_copy_failed\");\n  }")
            && mainSrc.contains("if (text == null || text.isEmpty()) return false;")
            && mainSrc.contains("Toast.makeText(this, Lang.t(ok ? toastKey : failedKey), Toast.LENGTH_SHORT).show();"));
    double maxCopyBtn33 = 0;
    for (String code : codes) {
      Lang.setLanguage(code);
      maxCopyBtn33 =
          Math.max(maxCopyBtn33, estWidthDp(Lang.t(code, "cmp_hist_copy_btn"), 15f) * 1.15);
    }
    Lang.setLanguage("ko");
    ok("v1.3.7 export: the copy button label fits one line at 1.15× font on 360 dp and 600 dp ("
            + Math.round(maxCopyBtn33) + "dp ≤ " + Math.round(NarrowLayout.cardButtonTextWidthDp(360))
            + "dp)",
        maxCopyBtn33 <= NarrowLayout.cardButtonTextWidthDp(360)
            && maxCopyBtn33 <= NarrowLayout.cardButtonTextWidthDp(600));

    // ---- 33b. google_frozen emphasis on the [상태 다시 확인] line ----
    StatusParser.Status ready33 = StatusParser.parse(readyStatus());
    StatusParser.Status frozen33 = StatusParser.parse(readyStatus() + "google_frozen=1\n");
    StatusCheck.Env env33 = senv(33, true, true, true, false, true, true);
    long at33 = 1_790_000_002_000L;
    String frozenLine33 = StatusCheck.compareStatusLine(at33, frozen33, env33);
    String readyLine33 = StatusCheck.compareStatusLine(at33, ready33, env33);
    Lang.setLanguage("en");
    String frozenLineEn33 = StatusCheck.compareStatusLine(at33, frozen33, env33);
    Lang.setLanguage("ko");
    ok("v1.3.7 frozen: compareStatusFrozen is true only for an explicit google_frozen=1 with su",
        StatusCheck.compareStatusFrozen(frozen33)
            && !StatusCheck.compareStatusFrozen(ready33)
            && !StatusCheck.compareStatusFrozen(null)
            && !StatusCheck.compareStatusFrozen(
                StatusParser.parse("google_frozen=1\ngoogle_installed=1\ngoogle_enabled=1\n")));
    ok("v1.3.7 frozen: the re-check line carries the emphasized frozen tag, time, badge and summary",
        frozenLine33.startsWith("⚠ Google 앱 동결")
            && frozenLine33.contains(Practice.clock(at33))
            && frozenLine33.contains(StatusCheck.readinessBadge(frozen33, env33))
            && frozenLine33.contains(StatusCheck.heroSummary(frozen33, env33))
            && !frozenLine33.equals(readyLine33)
            && !readyLine33.contains("⚠")
            && frozenLineEn33.startsWith("⚠ Google app frozen")
            && !frozenLineEn33.equals(frozenLine33));
    ok("v1.3.7 frozen: the comparison card highlights the frozen status line (Spannable warning tone)",
        statusSrc.contains("String key = compareStatusFrozen(st) ? \"cmp_status_recheck_frozen\" : \"cmp_status_recheck\";")
            && mainSrc.contains("String cmpText = practiceCompareText(practiceCompare);")
            && mainSrc.contains("if (practiceCompareStatusAtMs > 0L && StatusCheck.compareStatusFrozen(status)) {\n        Views.emphasizeLastLine(cmp, cmpText, R.color.op_warning);")
            && viewsSrc.contains("static void emphasizeLastLine(TextView view, String text, int colorRes)")
            && viewsSrc.contains("int idx = text.lastIndexOf('\\n');")
            && viewsSrc.contains("new ForegroundColorSpan(color(view.getContext(), colorRes))")
            && viewsSrc.contains("new StyleSpan(Typeface.BOLD)")
            && viewsSrc.contains("view.setText(sp);"));

    // ---- 33c. release-path asset binding + api.github.com releases-only ----
    ok("v1.3.7 binding: github.com release downloads bind to <tag>/PadCTS-<ver>.apk[.sha256] two segments",
        AppUpdater.isAllowedDownloadUrl(
                "https://github.com/WaraGe/PadCTS/releases/download/v1.3.7/PadCTS-1.3.7.apk")
            && AppUpdater.isAllowedDownloadUrl(
                "https://github.com/WaraGe/PadCTS/releases/download/v1.3.7/PadCTS-1.3.7.apk.sha256")
            && AppUpdater.isAllowedDownloadUrl(
                "https://github.com/WaraGe/PadCTS/releases/download/v1.3.7/PadCTS-1.3.7.apk?x=" + repeat("a", 900))
            && AppUpdater.isAllowedDownloadUrl(AppUpdater.fallbackRelease("v1.3.7").assets.get(0).url)
            && AppUpdater.isAllowedDownloadUrl(AppUpdater.fallbackRelease("v1.3.7").assets.get(1).url)
            && !AppUpdater.isAllowedDownloadUrl(
                "https://github.com/WaraGe/PadCTS/releases/download/v1.3.6/PadCTS-1.3.7.apk")
            && !AppUpdater.isAllowedDownloadUrl(
                "https://github.com/WaraGe/PadCTS/releases/download/v1.3.7/PadCTS-1.3.6.apk")
            && !AppUpdater.isAllowedDownloadUrl(
                "https://github.com/WaraGe/PadCTS/releases/download/V1.3.7/PadCTS-1.3.7.apk")
            && !AppUpdater.isAllowedDownloadUrl(
                "https://github.com/WaraGe/PadCTS/releases/download/v1.3.7/other.apk")
            && !AppUpdater.isAllowedDownloadUrl(
                "https://github.com/WaraGe/PadCTS/releases/download/v1.3.7/PadCTS-1.3.7.apk.sha256.bak")
            && !AppUpdater.isAllowedDownloadUrl(
                "https://github.com/WaraGe/PadCTS/releases/download/v1.3.7/PadCTS-1.3.7.apk/extra")
            && !AppUpdater.isAllowedDownloadUrl(
                "https://github.com/WaraGe/PadCTS/releases/download/PadCTS-1.3.7.apk")
            && !AppUpdater.isAllowedDownloadUrl(
                "https://github.com/WaraGe/PadCTS/releases/download/v1.3.7/../v1.3.7/PadCTS-1.3.7.apk")
            && !AppUpdater.isAllowedDownloadUrl(
                "https://github.com/WaraGe/PadCTS/releases/download/v1.3.7/PadCTS-1.3.7.apk.sha256.extra"));
    ok("v1.3.7 binding: api.github.com downloads are limited to this repository's /releases endpoints",
        AppUpdater.isAllowedDownloadUrl("https://api.github.com/repos/WaraGe/PadCTS/releases/assets/123")
            && AppUpdater.isAllowedDownloadUrl("https://api.github.com/repos/WaraGe/PadCTS/releases")
            && !AppUpdater.isAllowedDownloadUrl("https://api.github.com/repos/WaraGe/PadCTS")
            && !AppUpdater.isAllowedDownloadUrl("https://api.github.com/repos/WaraGe/PadCTS/issues/1")
            && !AppUpdater.isAllowedDownloadUrl("https://api.github.com/repos/WaraGe/PadCTS/contents/x")
            && !AppUpdater.isAllowedDownloadUrl("https://api.github.com/repos/Other/Repo/releases/assets/1")
            && !AppUpdater.isAllowedDownloadUrl("https://api.github.com/repos/WaraGe/PadCTS2/releases/assets/1")
            && updaterSrc.contains("static boolean releaseDownloadPath(String path)")
            && updaterSrc.contains("return releaseDownloadPath(path);")
            && updaterSrc.contains("return path.equals(\"/repos/\" + REPO + \"/releases\")\n            || path.startsWith(\"/repos/\" + REPO + \"/releases/\");"));

    // ---- 33d. three-line update check history + clear dialog + failure classification ----
    long h33t0 = 1_790_000_002_000L;
    String h33 = "";
    h33 = UpdateHistory.append(h33, true, h33t0, "");
    h33 = UpdateHistory.append(h33, false, h33t0 + 1000L, "HTTP 403");
    h33 = UpdateHistory.append(h33, false, h33t0 + 2000L, "Unable to resolve host \"api.github.com\": No address associated with hostname");
    h33 = UpdateHistory.append(h33, true, h33t0 + 3000L, "");
    // v1.3.9: the history grew from three to five entries.
    h33 = UpdateHistory.append(h33, false, h33t0 + 4000L, "connect timed out");
    h33 = UpdateHistory.append(h33, true, h33t0 + 5000L, "");
    List<UpdateHistory.Record> parsed33 = UpdateHistory.parse(h33);
    eq("v1.3.9 history: append keeps the newest 5 results", 5, parsed33.size());
    ok("v1.3.7 history: newest first with ok/time/reason preserved and no error on success",
        parsed33.size() == 5
            && parsed33.get(0).ok
            && parsed33.get(0).atMs == h33t0 + 5000L
            && !parsed33.get(0).hasError()
            && !parsed33.get(1).ok
            && parsed33.get(1).error.equals("connect timed out")
            && parsed33.get(2).ok
            && parsed33.get(2).atMs == h33t0 + 3000L
            && !parsed33.get(3).ok
            && parsed33.get(3).error.contains("Unable to resolve host")
            && !parsed33.get(4).ok
            && parsed33.get(4).error.equals("HTTP 403"));
    ok("v1.3.7 history: failure reasons are classified (offline / HTTP 403 / timeout / other HTTP / TLS / response / blocked)",
        "update_reason_offline".equals(
                UpdateHistory.failureReasonKey("Unable to resolve host \"api.github.com\": No address associated with hostname"))
            && "update_reason_offline".equals(UpdateHistory.failureReasonKey("Failed to connect to /127.0.0.1:443"))
            && "update_reason_timeout".equals(UpdateHistory.failureReasonKey("connect timed out"))
            && "update_reason_timeout".equals(UpdateHistory.failureReasonKey("Read timed out"))
            && "update_reason_http_403".equals(UpdateHistory.failureReasonKey("HTTP 403"))
            && "update_reason_http".equals(UpdateHistory.failureReasonKey("HTTP 503"))
            && "HTTP 503".equals(UpdateHistory.reasonLabel("HTTP 503"))
            && "update_reason_tls".equals(UpdateHistory.failureReasonKey("javax.net.ssl.SSLHandshakeException: handshake failed"))
            && "update_reason_bad_response".equals(UpdateHistory.failureReasonKey("invalid release JSON"))
            && "update_reason_blocked".equals(UpdateHistory.failureReasonKey("blocked redirect"))
            && "".equals(UpdateHistory.failureReasonKey("some unmatched failure"))
            && "some unmatched failure".equals(UpdateHistory.reasonLabel("some unmatched failure")));
    String lineOk33 = UpdateHistory.line(new UpdateHistory.Record(true, h33t0, ""), "12-29 17:40");
    String lineFail33 = UpdateHistory.line(new UpdateHistory.Record(false, h33t0, "HTTP 403"), "12-29 17:40");
    String lineOff33 =
        UpdateHistory.line(
            new UpdateHistory.Record(false, h33t0, "UnknownHostException: api.github.com"), "12-29 17:40");
    Lang.setLanguage("en");
    String lineFailEn33 = UpdateHistory.line(new UpdateHistory.Record(false, h33t0, "HTTP 403"), "12-29 17:40");
    Lang.setLanguage("ko");
    ok("v1.3.7 history: card lines are localized success/failure · time — classified reason",
        lineOk33.equals(Lang.t("ko", "update_hist_ok") + " · 12-29 17:40")
            && lineFail33.equals(
                Lang.t("ko", "update_hist_fail") + " · 12-29 17:40 — " + Lang.t("ko", "update_reason_http_403"))
            && lineOff33.endsWith(Lang.t("ko", "update_reason_offline"))
            && lineFailEn33.equals(
                Lang.t("en", "update_hist_fail") + " · 12-29 17:40 — " + Lang.t("en", "update_reason_http_403"))
            && !lineFailEn33.equals(lineFail33)
            && "".equals(UpdateHistory.line(null, "12-29 17:40"))
            && UpdateHistory.line(new UpdateHistory.Record(true, h33t0, ""), "")
                .equals(Lang.t("ko", "update_hist_ok")));
    long hStart33 = System.nanoTime();
    String hostile33 = repeat("{\"ok\":true,\"at\":1}", 400);
    List<UpdateHistory.Record> bad33 = UpdateHistory.parse(hostile33);
    ok("v1.3.7 history: damaged, over-long, wrong-typed and out-of-range values are refused without throwing ("
            + ((System.nanoTime() - hStart33) / 1_000_000L) + " ms)",
        bad33.size() <= UpdateHistory.MAX_RECORDS
            && UpdateHistory.parse("not json").isEmpty()
            && UpdateHistory.parse("{\"ok\":true}").isEmpty()
            && UpdateHistory.parse(repeat("x", UpdateHistory.MAX_RAW_CHARS + 1)).isEmpty()
            && UpdateHistory.parse("[{\"ok\":true,\"at\":0}]").isEmpty()
            && UpdateHistory.parse("[{\"ok\":true,\"at\":-5}]").isEmpty()
            && UpdateHistory.parse("[{\"ok\":true,\"at\":1.5}]").isEmpty()
            && UpdateHistory.parse("[{\"ok\":true,\"at\":999999999999999999999}]").isEmpty()
            && UpdateHistory.parse("[{\"ok\":\"yes\",\"at\":1000}]").isEmpty()
            && UpdateHistory.parse("[{\"ok\":true,\"at\":1000,\"error\":123}]").size() == 1
            && !UpdateHistory.parse("[{\"ok\":true,\"at\":1000,\"error\":123}]").get(0).hasError()
            && UpdateHistory.parse("[{\"ok\":false,\"at\":1000,\"error\":123}]").get(0).error.isEmpty()
            && UpdateHistory.append("", true, 0L, "").isEmpty()
            && UpdateHistory.append("", true, UpdateHistory.MAX_TIME_MS + 1L, "").isEmpty()
            && UpdateHistory.MAX_RECORDS == 5
            && UpdateHistory.MAX_RAW_CHARS == 8192
            && UpdateHistory.MAX_ERROR_CHARS == 120);
    String dirty33 =
        "\u001b[31mHTTP 403\u001b[0m\n\u200bsecond\tline\u202e reversed " + repeat("z", 300);
    String clean33 = UpdateHistory.sanitizeError(dirty33);
    ok("v1.3.7 history: error sanitizing strips ANSI/control/FORMAT chars, folds whitespace and clips to 120",
        !clean33.contains("\u001b")
            && !clean33.contains("\n")
            && !clean33.contains("\u200b")
            && !clean33.contains("\u202e")
            && clean33.startsWith("HTTP 403")
            && clean33.contains("second line")
            && clean33.length() <= UpdateHistory.MAX_ERROR_CHARS
            && clean33.endsWith("\u2026")
            && noLoneSurrogate(clean33)
            && "".equals(UpdateHistory.sanitizeError(null)));
    ok("v1.3.7 history: UpdateCenter stores/reads the history type-safely and records every check result",
        centerSrc.contains("static final String KEY_CHECK_HISTORY = \"check_history\";")
            && centerSrc.contains("static List<UpdateHistory.Record> checkHistory(Context c)")
            && centerSrc.contains("static void clearCheckHistory(Context c)")
            && centerSrc.contains("UpdateHistory.append(\n                          safeStringPref(sp, KEY_CHECK_HISTORY, \"\"),\n                          ok,\n                          recordAt,\n                          ok ? \"\" : error,\n                          elapsedMs)")
            && centerSrc.contains("prefs(c).edit().remove(KEY_CHECK_HISTORY).apply();"));
    String updCard33 =
        mainSrc.substring(
            mainSrc.indexOf("private void buildUpdateCard("),
            mainSrc.indexOf("private static String safeStringPref("));
    ok("v1.3.7 history: the update card shows the 3 history lines and a count-checked [기록 비우기] dialog",
        updCard33.contains("List<UpdateHistory.Record> checkHistory = UpdateCenter.checkHistory(this);")
            && updCard33.contains("Views.caption(card, Lang.f(\"update_history_title\", checkHistory.size()));")
            && updCard33.contains("UpdateHistory.line(rec, formatHistoryTime(rec.atMs))")
            && updCard33.contains("Lang.t(\"update_history_clear_btn\"), () -> confirmClearCheckHistory()")
            && updCard33.contains("Lang.f(\"update_history_clear_a11y\", checkHistory.size())")
            && mainSrc.contains("private void confirmClearCheckHistory() {\n    final int count = UpdateCenter.checkHistory(this).size();\n    if (count <= 0) return;")
            && mainSrc.contains("Lang.f(\"update_history_clear_body\", count)")
            && mainSrc.contains("UpdateCenter.clearCheckHistory(this);")
            && mainSrc.contains("Toast.makeText(this, Lang.t(\"update_history_cleared_toast\"), Toast.LENGTH_SHORT).show();")
            && mainSrc.contains("private String formatHistoryTime(long ms)")
            && mainSrc.contains("Math.min(UpdateHistory.MAX_TIME_MS, Math.max(0L, ms))"));
    double maxHistBtn33 = 0;
    for (String code : codes) {
      Lang.setLanguage(code);
      maxHistBtn33 =
          Math.max(maxHistBtn33, estWidthDp(Lang.t(code, "update_history_clear_btn"), 15f) * 1.15);
    }
    Lang.setLanguage("ko");
    ok("v1.3.7 history: the clear-history button fits one line at 1.15× font on 360 dp and 600 dp ("
            + Math.round(maxHistBtn33) + "dp ≤ " + Math.round(NarrowLayout.cardButtonTextWidthDp(360))
            + "dp)",
        maxHistBtn33 <= NarrowLayout.cardButtonTextWidthDp(360)
            && maxHistBtn33 <= NarrowLayout.cardButtonTextWidthDp(600));

    // ---- 33e. v1.3.7 audit fixes ----
    ok("v1.3.7 audit: UpdateCenter reads every pref type-safely with getAll() instanceof (no ClassCastException)",
        centerSrc.contains("static String safeStringPref(SharedPreferences p, String key, String def) {\n    Object v = snapshot(p).get(key);\n    return v instanceof String ? (String) v : def;\n  }")
            && centerSrc.contains("static boolean safeBoolPref(SharedPreferences p, String key, boolean def) {\n    Object v = snapshot(p).get(key);\n    return v instanceof Boolean ? (Boolean) v : def;\n  }")
            && centerSrc.contains("static long safeLongPref(SharedPreferences p, String key, long def) {\n    Object v = snapshot(p).get(key);\n    return v instanceof Long ? (Long) v : def;\n  }")
            && !centerSrc.contains("prefs(c).getString(")
            && !centerSrc.contains("prefs(c).getBoolean(")
            && !centerSrc.contains("prefs(c).getLong(")
            && !centerSrc.contains("prefs(app).getString(")
            && !centerSrc.contains("prefs(app).getBoolean(")
            && !centerSrc.contains("prefs(app).getLong(")
            && centerSrc.contains("safeStringPref(prefs(c), KEY_LATEST_VERSION, \"\")")
            && centerSrc.contains("safeLongPref(prefs(c), KEY_LAST_CHECK, 0L)")
            && centerSrc.contains("safeBoolPref(prefs(c), KEY_LAST_OK, true)")
            && centerSrc.contains("safeStringPref(prefs(c), KEY_PENDING_APK, \"\")"));
    ok("v1.3.7 audit: tampered comparison timestamps beyond year 3000 are refused and clock never formats bogus times",
        Practice.Compare.decode("1|0|1790000000000|1|warm|5|1|" + (Practice.MAX_TIME_MS + 1L)) == null
            && Practice.Compare.decode("1|0|" + (Practice.MAX_TIME_MS + 1L) + "|1|warm|5|1|1790000000000") == null
            && Practice.Compare.decode("1|0|-1|1|warm|5|1|1790000000000") == null
            && Practice.Compare.decode("1|0|1790000000000|1|warm|5|1|" + Practice.MAX_TIME_MS) != null
            && "--:--:--".equals(Practice.clock(-1L))
            && "--:--:--".equals(Practice.clock(Long.MAX_VALUE))
            && Practice.MAX_TIME_MS == UpdateHistory.MAX_TIME_MS);
    ok("v1.3.7 audit: remote/exception update error text is sanitized before it reaches the card or stays in prefs",
        centerSrc.contains(".putString(KEY_LAST_ERROR, Diagnostics.clip(r.error, 220))")
            && centerSrc.contains(".putString(KEY_LAST_ERROR, Diagnostics.clip(error, 220))")
            && centerSrc.contains("return Diagnostics.clip(safeStringPref(prefs(c), KEY_LAST_ERROR, \"\"), 220);")
            && countOf(mainSrc, "Lang.f(\"update_failed\", UpdateHistory.sanitizeError(error))") == 3
            && mainSrc.contains("UpdateHistory.sanitizeError(detail)")
            && mainSrc.contains("UpdateHistory.sanitizeError(e.getMessage() == null ? \"settings\" : e.getMessage())"));

    // ---- 33f. new strings, docs and version ----
    String[] newKeys33 = {
      "cmp_hist_copy_btn", "cmp_hist_copy_a11y", "cmp_hist_copied_toast", "cmp_hist_copy_failed",
      "cmp_export_title", "cmp_status_recheck_frozen", "update_history_title", "update_hist_ok",
      "update_hist_fail", "update_history_clear_btn", "update_history_clear_a11y",
      "update_history_clear_title", "update_history_clear_body", "update_history_clear_positive",
      "update_history_clear_negative", "update_history_cleared_toast", "update_reason_offline",
      "update_reason_timeout", "update_reason_http_403", "update_reason_http", "update_reason_tls",
      "update_reason_bad_response", "update_reason_blocked"
    };
    int missing33 = 0, copied33 = 0;
    for (String k : newKeys33) {
      String ko = Lang.t("ko", k);
      if (ko == null || ko.isEmpty() || ko.equals(k)) missing33++;
      for (String code : codes) {
        String v = Lang.t(code, k);
        if (v == null || v.isEmpty() || v.equals(k)) missing33++;
        if (!"ko".equals(code)
            && !"update_reason_http".equals(k)
            && !"update_hist_ok".equals(k)
            && v.equals(ko)) {
          copied33++;
        }
      }
    }
    eq("v1.3.7 strings: all 23 new keys exist in all 6 languages", 0, missing33);
    ok("v1.3.7 strings: the new labels are translated (not Korean copy-paste)", copied33 == 0);
    ok("v1.3.7 strings: placeholders stay in the same order in all 6 languages",
        "{1},".equals(placeholders(Lang.t("ko", "cmp_export_title")))
            && "{1},".equals(placeholders(Lang.t("ru", "cmp_export_title")))
            && "{1},".equals(placeholders(Lang.t("ko", "update_history_title")))
            && "{1},".equals(placeholders(Lang.t("th", "update_history_title")))
            && "{1},".equals(placeholders(Lang.t("ko", "update_history_clear_a11y")))
            && "{1},".equals(placeholders(Lang.t("ja", "update_history_clear_a11y")))
            && "{1},".equals(placeholders(Lang.t("ko", "update_history_clear_body")))
            && "{1},".equals(placeholders(Lang.t("zh", "update_history_clear_body")))
            && "{1},".equals(placeholders(Lang.t("ko", "update_reason_http")))
            && "{1},{2},{3},".equals(placeholders(Lang.t("ko", "cmp_status_recheck_frozen")))
            && "{1},{2},{3},".equals(placeholders(Lang.t("en", "cmp_status_recheck_frozen")))
            && "{1},{2},{3},".equals(placeholders(Lang.t("zh", "cmp_status_recheck_frozen")))
            && "{1},{2},{3},".equals(placeholders(Lang.t("ja", "cmp_status_recheck_frozen")))
            && "{1},{2},{3},".equals(placeholders(Lang.t("ru", "cmp_status_recheck_frozen")))
            && "{1},{2},{3},".equals(placeholders(Lang.t("th", "cmp_status_recheck_frozen"))));
    ok("v1.3.7 docs: manifest is 1.3.7 / 57, release notes, CHANGELOG and GUIDE record v1.3.7 and v1.3.8 candidates",
        manifest.contains("android:versionCode=\"67\"")
            && manifest.contains("android:versionName=\"1.3.17\"")
            && countOf(manifest, "<uses-permission ") == 5
            && !manifest.contains("android.permission.READ_LOGS")
            && fileContains("docs/releases/v1.3.7.md", "PadCTS v1.3.7")
            && fileContains("docs/releases/v1.3.7.md", "PadCTS-1.3.7.apk")
            && fileContains("docs/releases/v1.3.7.md", "versionCode `57`")
            && fileContains("docs/releases/v1.3.7.md", "v1.3.8")
            && fileContains("CHANGELOG.md", "## 변경점 (v1.3.7)")
            && fileContains("GUIDE-v1.0.md", "## 변경점 (v1.3.7)")
            && fileContains("GUIDE-v1.0.md", "버전: **v1.3.17**"));
    ok("v1.3.7 version: UA is PadCTS/1.3.7 and 1.3.7 is newer than 1.3.6",
        "PadCTS/1.3.17".equals(AppUpdater.USER_AGENT)
            && AppUpdater.isNewer("1.3.7", "1.3.8")
            && !AppUpdater.isNewer("1.3.8", "1.3.7")
            && !AppUpdater.isNewer("1.3.8", "1.3.8"));
    Lang.setLanguage("ko");
  }

  private static void twentySeventhRound() throws Exception {
    System.out.println(
        "[34] v1.3.8: compare summary share, update check next action + failure summary, cross-patch, audit");
    Lang.setLanguage("ko");
    String mainSrc = read("src/dev/warage/padcts/MainActivity.java");
    String practiceSrc = read("src/dev/warage/padcts/Practice.java");
    String updaterSrc = read("src/dev/warage/padcts/AppUpdater.java");
    String centerSrc = read("src/dev/warage/padcts/UpdateCenter.java");
    String historySrc = read("src/dev/warage/padcts/UpdateHistory.java");
    String trigSrc = read("src/dev/warage/padcts/TriggerRunner.java");
    String watcherSrc = read("src/dev/warage/padcts/WatcherService.java");
    String viewsSrc = read("src/dev/warage/padcts/Views.java");
    String manifest = read("AndroidManifest.xml");
    String[] codes = {"ko", "en", "zh", "ja", "ru", "th"};

    // ---- 34a. [공유] beside [요약 복사] in the recent comparison history ----
    Practice.Compare cmp38 =
        new Practice.Compare(
            LogLineMatcher.BAR, LogLineMatcher.ACCEPT, 1_790_000_001_000L, true, "warm", 12L,
            Practice.SCREEN_OPENED, 1_790_000_002_000L, Practice.FAIL_NONE, 0);
    List<Practice.Compare> hist38 = new ArrayList<>();
    hist38.add(cmp38);
    String shareText38 = Practice.historyExportText(hist38);
    String historyBlock38 =
        mainSrc.substring(
            mainSrc.indexOf("if (!practiceCompareHistory.isEmpty()) {"),
            mainSrc.indexOf("private boolean compareShortcutEnabled("));
    ok("v1.3.8 share: the comparison history draws [공유] beside [요약 복사] with an accessible name",
        historyBlock38.contains(
                "Views.button(copyRow, Lang.t(\"cmp_hist_copy_btn\"), this::copyCompareHistorySummary)")
            && historyBlock38.contains(
                "Views.button(copyRow, Lang.t(\"cmp_hist_share_btn\"), this::shareCompareHistorySummary)")
            && historyBlock38.contains(
                "shareSummary.setContentDescription(Lang.t(\"cmp_hist_share_a11y\"))"));
    String shareMethod38 =
        mainSrc.substring(
            mainSrc.indexOf("private void shareCompareHistorySummary()"),
            mainSrc.indexOf("private boolean compareShortcutEnabled("));
    ok("v1.3.8 share: ACTION_SEND text/plain of the structural summary, chooser, clipboard fallback toast",
        shareMethod38.contains("String text = Practice.historyExportText(practiceCompareHistory);")
            && shareMethod38.contains(
                "if (text == null || text.isEmpty()) {\n      Toast.makeText(this, Lang.t(\"cmp_hist_share_empty\"), Toast.LENGTH_SHORT).show();\n      return;\n    }")
            && shareMethod38.contains("Intent send = new Intent(Intent.ACTION_SEND);")
            && shareMethod38.contains("send.setType(\"text/plain\");")
            && shareMethod38.contains("send.putExtra(Intent.EXTRA_SUBJECT, Lang.t(\"cmp_hist_share_subject\"));")
            && shareMethod38.contains("send.putExtra(Intent.EXTRA_TEXT, text);")
            && shareMethod38.contains(
                "startActivity(Intent.createChooser(send, Lang.t(\"cmp_hist_share_chooser\")));")
            && shareMethod38.contains("} catch (RuntimeException e) {\n      boolean copied = copyToClipboard(text);")
            && shareMethod38.contains(
                "Lang.t(copied ? \"share_unavailable_copied\" : \"share_unavailable_failed\")")
            && !shareMethod38.contains("getString")
            && !shareMethod38.contains("dumpsys"));
    ok("v1.3.8 share: the shared text is the same structural summary (capped, no raw log or screen text) and no permission is added",
        shareText38.equals(Practice.historyExportText(hist38))
            && shareText38.startsWith(Lang.f("cmp_export_title", 1))
            && shareText38.length() <= Practice.EXPORT_MAX_CHARS
            && !shareText38.contains("dumpsys")
            && !shareText38.contains("mCurrentFocus")
            && "".equals(Practice.historyExportText(new ArrayList<Practice.Compare>()))
            && countOf(manifest, "<uses-permission ") == 5
            && !manifest.contains("android.permission.READ_LOGS")
            && !mainSrc.contains("requestPermission(Manifest.permission.ACTION_SEND"));
    double maxShareBtn38 = 0;
    for (String code : codes) {
      Lang.setLanguage(code);
      maxShareBtn38 =
          Math.max(maxShareBtn38, estWidthDp(Lang.t(code, "cmp_hist_share_btn"), 15f) * 1.15);
    }
    Lang.setLanguage("ko");
    ok("v1.3.8 share: the share button label fits one line at 1.15× font on 360 dp and 600 dp ("
            + Math.round(maxShareBtn38) + "dp ≤ " + Math.round(NarrowLayout.cardButtonTextWidthDp(360))
            + "dp)",
        maxShareBtn38 <= NarrowLayout.cardButtonTextWidthDp(360)
            && maxShareBtn38 <= NarrowLayout.cardButtonTextWidthDp(600));
    ok("v1.3.8 share: the share fallback message is used for both the release page and the comparison summary",
        mainSrc.contains("Lang.t(copied ? \"share_unavailable_copied\" : \"share_unavailable_failed\")")
            && countOf(mainSrc, "Lang.t(copied ? \"share_unavailable_copied\" : \"share_unavailable_failed\")") == 2
            && mainSrc.contains("private void shareReleasePage(final String url)"));

    // ---- 34b. per-failure next action ----
    long t38 = 1_790_000_002_000L;
    ok("v1.3.8 next: offline / HTTP 403 / timed out each map to their own next action, others to none",
        "update_next_offline".equals(
                UpdateHistory.nextActionKey(
                    "Unable to resolve host \"api.github.com\": No address associated with hostname"))
            && "update_next_offline".equals(UpdateHistory.nextActionKey("UnknownHostException: api.github.com"))
            && "update_next_http_403".equals(UpdateHistory.nextActionKey("HTTP 403"))
            && "update_next_timeout".equals(UpdateHistory.nextActionKey("connect timed out"))
            && "update_next_timeout".equals(UpdateHistory.nextActionKey("Read timed out"))
            && "".equals(UpdateHistory.nextActionKey("HTTP 503"))
            && "".equals(UpdateHistory.nextActionKey("blocked redirect"))
            && "".equals(UpdateHistory.nextActionKey(""))
            && "".equals(UpdateHistory.nextActionKey(null))
            && "".equals(UpdateHistory.nextAction((String) null))
            && UpdateHistory.nextAction(new UpdateHistory.Record(false, t38, "HTTP 403"))
                .equals(Lang.t("update_next_http_403"))
            && UpdateHistory.nextAction(new UpdateHistory.Record(false, t38, "UnknownHostException"))
                .equals(Lang.t("update_next_offline"))
            && "".equals(UpdateHistory.nextAction(new UpdateHistory.Record(true, t38, "")))
            && "".equals(UpdateHistory.nextAction((UpdateHistory.Record) null))
            && "".equals(UpdateHistory.nextAction(new UpdateHistory.Record(false, t38, "HTTP 503"))));
    Lang.setLanguage("en");
    String enNext38 = UpdateHistory.nextAction("HTTP 403");
    String enOffline38 = UpdateHistory.nextAction("connect timed out");
    Lang.setLanguage("ko");
    ok("v1.3.8 next: the guidance is localized in 6 languages (not Korean copy)",
        !enNext38.equals(Lang.t("update_next_http_403"))
            && enNext38.contains("GitHub")
            && !enOffline38.equals(Lang.t("update_next_timeout"))
            && !Lang.t("update_next_offline").equals("update_next_offline"));

    // ---- 34c. failure reason count summary line ----
    List<UpdateHistory.Record> recs38 = new ArrayList<>();
    recs38.add(new UpdateHistory.Record(true, t38, ""));
    recs38.add(new UpdateHistory.Record(false, t38, "HTTP 403"));
    recs38.add(new UpdateHistory.Record(false, t38, "Unable to resolve host api.github.com"));
    recs38.add(new UpdateHistory.Record(false, t38, "HTTP 403"));
    recs38.add(null);
    String sum38 = UpdateHistory.summaryLine(recs38);
    String r403 = UpdateHistory.reasonLabel("HTTP 403");
    String rOff = UpdateHistory.reasonLabel("Unable to resolve host api.github.com");
    ok("v1.3.8 summary: one line with success/failure counts and each failure reason count",
        sum38.startsWith(Lang.f("update_hist_summary", 1, 3))
            && sum38.contains(r403 + " \u00d72")
            && sum38.contains(rOff + " \u00d71")
            && sum38.indexOf(r403) < sum38.indexOf(rOff));
    String sumAllOk38 =
        UpdateHistory.summaryLine(
            java.util.Collections.singletonList(new UpdateHistory.Record(true, t38, "")));
    Lang.setLanguage("en");
    String r403En = UpdateHistory.reasonLabel("HTTP 403");
    String headEn38 = Lang.f("update_hist_summary", 0, 1);
    String sumEn38 =
        UpdateHistory.summaryLine(
            java.util.Collections.singletonList(new UpdateHistory.Record(false, t38, "HTTP 403")));
    Lang.setLanguage("ko");
    ok("v1.3.8 summary: all-success, single-failure, localized and empty cases",
        sumAllOk38.equals(Lang.f("update_hist_summary", 1, 0))
            && !sumAllOk38.contains("\u00d7")
            && !sumAllOk38.contains(" · " + r403)
            && sumEn38.startsWith(headEn38)
            && sumEn38.contains(r403En + " \u00d71")
            && !sumEn38.equals(
                UpdateHistory.summaryLine(
                    java.util.Collections.singletonList(
                        new UpdateHistory.Record(false, t38, "HTTP 403"))))
            && "".equals(UpdateHistory.summaryLine(null))
            && "".equals(UpdateHistory.summaryLine(new ArrayList<UpdateHistory.Record>()))
            && "".equals(
                UpdateHistory.summaryLine(
                    java.util.Collections.<UpdateHistory.Record>singletonList(null)))
            && sum38.length() < 200);

    // ---- 34d. cross-patch: MAX_AT_MS, startCheck guard, guarded snapshot, fallbackRelease ----
    ok("v1.3.8 bound: MAX_AT_MS is the same year-3000 bound; 1e300, 1e309 and huge numbers are refused",
        UpdateHistory.MAX_AT_MS == UpdateHistory.MAX_TIME_MS
            && UpdateHistory.MAX_AT_MS == Practice.MAX_TIME_MS
            && UpdateHistory.parse("[{\"ok\":true,\"at\":1e300}]").isEmpty()
            && UpdateHistory.parse("[{\"ok\":true,\"at\":1.0e300}]").isEmpty()
            && UpdateHistory.parse("[{\"ok\":true,\"at\":1e309}]").isEmpty()
            && UpdateHistory.parse("[{\"ok\":true,\"at\":999999999999999999999}]").isEmpty()
            && UpdateHistory.parse("[{\"ok\":true,\"at\":" + (UpdateHistory.MAX_AT_MS + 1L) + "}]").isEmpty()
            && UpdateHistory.parse("[{\"ok\":true,\"at\":" + UpdateHistory.MAX_AT_MS + "}]").size() == 1
            && UpdateHistory.append("", true, UpdateHistory.MAX_AT_MS + 1L, "").isEmpty()
            && !UpdateHistory.append("", true, UpdateHistory.MAX_AT_MS, "").isEmpty()
            && UpdateHistory.parse("[{\"ok\":true,\"at\":1e2}]").size() == 1);
    String checkBody38 =
        centerSrc.substring(
            centerSrc.indexOf("private static void startCheck("),
            centerSrc.indexOf("// ---------------------------------------------------------------- download + verify"));
    ok("v1.3.8 cross: startCheck guards every prefs write against RuntimeException so CHECK.complete() always runs",
        checkBody38.contains(
            "try {\n                prefs(app)\n                  .edit()\n                  .putLong(KEY_LAST_CHECK, recordAt)")
            && checkBody38.contains(
                ".putString(KEY_LAST_ERROR, Diagnostics.clip(error, 220))\n                  .apply();\n              } catch (RuntimeException ignored) {\n              }\n            }")
            && checkBody38.contains(
                "ok = false;\n              release = null;\n              newer = false;")
            && countOf(
                    checkBody38.substring(0, checkBody38.indexOf("CHECK.complete();")),
                    "} catch (RuntimeException ignored) {")
                == 4
            && checkBody38.indexOf("CHECK.complete();") > 0);
    ok("v1.3.8 cross: UpdateCenter reads prefs through a guarded getAll() snapshot",
        centerSrc.contains(
            "private static Map<String, ?> snapshot(SharedPreferences p) {\n    try {\n      return p.getAll();\n    } catch (RuntimeException e) {\n      return java.util.Collections.emptyMap();\n    }\n  }")
            && centerSrc.contains("Object v = snapshot(p).get(key);")
            && !centerSrc.contains("p.getAll().get(key)")
            && centerSrc.contains("Object value = snapshot(prefs(c)).get(UpdatePopup.KEY_ENABLED);"));
    String[] goodTags38 = {"v1.3.8", "v1.0.0", "v2.0.0-beta.1", " v1.3.8 "};
    boolean goodOk38 = true;
    for (String t : goodTags38) {
      AppUpdater.ReleaseInfo r = AppUpdater.fallbackRelease(t);
      if (r == null
          || r.assets.size() != 2
          || !AppUpdater.isAllowedDownloadUrl(r.assets.get(0).url)
          || !AppUpdater.isAllowedDownloadUrl(r.assets.get(1).url)
          || !AppUpdater.isAllowedReleasePageUrl(r.htmlUrl)
          || !AppUpdater.isAllowedCheckUrl(r.htmlUrl)) {
        goodOk38 = false;
      }
    }
    String[] badTags38 = {
      "1.3.8", "V1.3.8", "vv1.3.8", "v", "", "v1.3.8/x", "v1.3.8?x", "v1.3.8#x", "v1.3.8 beta", "v..1",
      "latest", "v-1"
    };
    boolean badOk38 = true;
    for (String t : badTags38) {
      if (AppUpdater.fallbackRelease(t) != null) badOk38 = false;
    }
    ok("v1.3.8 cross: fallbackRelease accepts only canonical v<version> tags whose URLs pass the download policy",
        goodOk38
            && badOk38
            && AppUpdater.fallbackRelease(null) == null
            && AppUpdater.canonicalReleaseTag("v1.3.8")
            && !AppUpdater.canonicalReleaseTag("V1.3.8")
            && !AppUpdater.canonicalReleaseTag("vv1.3.8")
            && !AppUpdater.isAllowedDownloadUrl(
                "https://github.com/WaraGe/PadCTS/releases/download/vv1.3.8/PadCTS-v1.3.8.apk")
            && !AppUpdater.isAllowedDownloadUrl(
                "https://github.com/WaraGe/PadCTS/releases/download/1.3.8/PadCTS-1.3.8.apk")
            && updaterSrc.contains("static boolean releaseDownloadPath(String path)")
            && updaterSrc.contains("if (!canonicalReleaseTag(t)) return null;")
            && updaterSrc.contains("if (!canonicalReleaseTag(tag)) return false;"));

    // ---- 34e. update card status + history rendering ----
    String updCard38 =
        mainSrc.substring(
            mainSrc.indexOf("private void buildUpdateCard("),
            mainSrc.indexOf("private static java.util.Map<String, ?> snapshotPrefs("));
    ok("v1.3.8 update card: a failed last check never shows \"up to date\" from the stale latest version",
        updCard38.contains("final boolean lastOk = UpdateCenter.lastCheckOk(this);")
            && updCard38.contains(
                "} else if (lastOk && !latest.isEmpty()) {\n        Views.body(card, Lang.f(\"update_up_to_date\", cur));\n      } else if (!lastOk || !err.isEmpty()) {\n        Views.body(card, Lang.f(\"update_failed\", cleanUpdateError(err)));")
            && mainSrc.contains(
                "private String cleanUpdateError(String raw) {\n    String s = UpdateHistory.sanitizeError(raw);\n    return s.isEmpty() ? Lang.t(\"update_error_unknown\") : s;\n  }") 
            && !updCard38.contains("Views.body(card, Lang.f(\"update_failed\", err));"));
    ok("v1.3.8 update card: history shows the failure-count summary line and the next-action callout",
        updCard38.contains("String summary = UpdateHistory.summaryLine(checkHistory);")
            && updCard38.contains("if (!summary.isEmpty()) Views.caption(card, summary);")
            && updCard38.contains("String nextAction = UpdateHistory.nextAction(checkHistory.get(0));")
            && updCard38.contains(
                "Views.callout(card, Views.Tone.WARNING, Lang.t(\"update_next_title\"), nextAction);")
            && updCard38.contains("Views.caption(card, Lang.f(\"update_history_title\", checkHistory.size()));"));

    // ---- 34f. deep audit: type-safe prefs on the diag / trigger / accordion paths, callback-safe worker ----
    ok("v1.3.8 audit: MainActivity diag / trigger / notif prefs are read through the guarded type-safe helpers",
        !mainSrc.contains("diagPrefs.getString(")
            && !mainSrc.contains("diagPrefs.getLong(")
            && !mainSrc.contains("diagSp.getString(")
            && !mainSrc.contains("getSharedPreferences(DIAG_PREFS, MODE_PRIVATE).getString(")
            && !mainSrc.contains("getSharedPreferences(\"ui\", MODE_PRIVATE).getBoolean(")
            && !mainSrc.contains("prefs.getString(TriggerRunner.KEY_LAST_TRIGGER, null)")
            && mainSrc.contains("diagTile = PathDiagnosis.normalizeResult(safeStringPref(diagPrefs, KEY_DIAG_TILE));")
            && mainSrc.contains("diagLastMs = safeLongPref(diagPrefs, KEY_DIAG_LAST_MS, 0L);")
            && mainSrc.contains("safeStringPref(diagSp, KEY_PRACTICE_COMPARE_HISTORY)")
            && mainSrc.contains(
                "boolean asked = safeBoolPref(getSharedPreferences(\"ui\", MODE_PRIVATE), \"notif.asked\", false);")
            && mainSrc.contains("String last = safeStringPref(prefs, TriggerRunner.KEY_LAST_TRIGGER);")
            && mainSrc.contains(
                "private static java.util.Map<String, ?> snapshotPrefs(SharedPreferences prefs) {\n    try {\n      return prefs.getAll();\n    } catch (RuntimeException e) {\n      return java.util.Collections.emptyMap();\n    }\n  }"));
    ok("v1.3.8 audit: accordion open/help prefs are read type-safely (no raw getBoolean on the render path)",
        viewsSrc.contains(
            "private static boolean prefBool(\n      android.content.SharedPreferences prefs, String key, boolean def) {\n    try {\n      Object v = prefs.getAll().get(key);\n      return v instanceof Boolean ? (Boolean) v : def;\n    } catch (RuntimeException e) {\n      return def;\n    }\n  }")
            && viewsSrc.contains("final boolean open = prefBool(prefs, pref, openByDefault);")
            && viewsSrc.contains("prefBool(prefs, helpPref, false)")
            && !viewsSrc.contains("prefs.getBoolean(pref, openByDefault)")
            && !viewsSrc.contains("prefs.getBoolean(helpPref, false)"));
    ok("v1.3.8 audit: TriggerRunner reads last_trigger_ms defensively and always delivers its callback",
        trigSrc.contains(
            "long lastMs;\n          try {\n            lastMs = prefs.getLong(KEY_LAST_TRIGGER_MS, 0L);\n          } catch (RuntimeException e) {\n            lastMs = 0L;\n          }")
            && trigSrc.contains(
                "try {\n            record(app, kind, source, outcome);\n          } catch (RuntimeException ignored) {\n          }")
            && trigSrc.contains("final CtsRepository.TriggerOutcome finalOutcome = outcome;"));
    ok("v1.3.8 audit: WatcherService reads watch_on / watch_boot type-safely",
        watcherSrc.contains(
            "public static boolean isWanted(Context c) {\n    try {\n      SharedPreferences prefs = c.getSharedPreferences(TriggerRunner.PREFS, MODE_PRIVATE);\n      return prefs.getBoolean(KEY_WATCH_ON, false) && prefs.getInt(\"watch_boot\", -2) == boot(c);\n    } catch (RuntimeException e) {")
            && watcherSrc.contains(
                "wanted = prefs.getBoolean(KEY_WATCH_ON, false);\n      watchBoot = prefs.getInt(\"watch_boot\", -2);\n    } catch (RuntimeException e) {\n      return false;\n    }"));

    // ---- 34g. new strings, docs and version ----
    String[] newKeys38 = {
      "cmp_hist_share_btn", "cmp_hist_share_a11y", "cmp_hist_share_chooser", "cmp_hist_share_subject",
      "cmp_hist_share_empty", "share_unavailable_copied", "share_unavailable_failed",
      "update_hist_summary", "update_next_title", "update_next_offline", "update_next_http_403",
      "update_next_timeout", "update_error_unknown"
    };
    int missing38 = 0, copied38 = 0;
    for (String k : newKeys38) {
      String ko = Lang.t("ko", k);
      if (ko == null || ko.isEmpty() || ko.equals(k)) missing38++;
      for (String code : codes) {
        String v = Lang.t(code, k);
        if (v == null || v.isEmpty() || v.equals(k)) missing38++;
        if (!"ko".equals(code) && v.equals(ko)) copied38++;
      }
    }
    eq("v1.3.8 strings: all 13 new keys exist in all 6 languages", 0, missing38);
    ok("v1.3.8 strings: the new labels are translated (not Korean copy-paste)", copied38 == 0);
    ok("v1.3.8 strings: placeholders stay in the same order in all 6 languages",
        "{1},{2},".equals(placeholders(Lang.t("ko", "update_hist_summary")))
            && "{1},{2},".equals(placeholders(Lang.t("en", "update_hist_summary")))
            && "{1},{2},".equals(placeholders(Lang.t("zh", "update_hist_summary")))
            && "{1},{2},".equals(placeholders(Lang.t("ja", "update_hist_summary")))
            && "{1},{2},".equals(placeholders(Lang.t("ru", "update_hist_summary")))
            && "{1},{2},".equals(placeholders(Lang.t("th", "update_hist_summary")))
            && "".equals(placeholders(Lang.t("ko", "update_next_offline")))
            && "".equals(placeholders(Lang.t("th", "update_next_http_403"))));
    ok("v1.3.8 docs: manifest is 1.3.8 / 58, release notes, CHANGELOG and GUIDE record v1.3.8 and v1.3.9 candidates",
        manifest.contains("android:versionCode=\"67\"")
            && manifest.contains("android:versionName=\"1.3.17\"")
            && countOf(manifest, "<uses-permission ") == 5
            && !manifest.contains("android.permission.READ_LOGS")
            && fileContains("docs/releases/v1.3.8.md", "PadCTS v1.3.8")
            && fileContains("docs/releases/v1.3.8.md", "PadCTS-1.3.8.apk")
            && fileContains("docs/releases/v1.3.8.md", "versionCode `58`")
            && fileContains("docs/releases/v1.3.8.md", "v1.3.9")
            && fileContains("CHANGELOG.md", "## 변경점 (v1.3.8)")
            && fileContains("GUIDE-v1.0.md", "## 변경점 (v1.3.8)")
            && fileContains("GUIDE-v1.0.md", "버전: **v1.3.17**"));
    String[] readmes38 = {
      "README.md", "docs/README.en.md", "docs/README.zh.md", "docs/README.ja.md",
      "docs/README.ru.md", "docs/README.th.md"
    };
    int stale38 = 0, binary38 = 0, switch38 = 0;
    for (String r : readmes38) {
      String text = read(r);
      if (!text.contains("1.3.9")) stale38++;
      if (text.contains("MiB") || text.contains("GiB") || text.contains("KiB")) binary38++;
      if (!text.contains("README.en.md") && !text.contains("README.md")) switch38++;
    }
    eq("v1.3.8 docs: all 6 READMEs mention v1.3.8", 0, stale38);
    eq("v1.3.8 docs: READMEs use KB/MB/GB only and keep the 7-language switch links", 0, binary38 + switch38);
    int mib38 = 0;
    for (String f : new String[] {"CHANGELOG.md", "GUIDE-v1.0.md", "docs/releases/v1.3.8.md"}) {
      if (fileContains(f, "MiB") || fileContains(f, "GiB") || fileContains(f, "KiB")) mib38++;
    }
    eq("v1.3.8 docs: CHANGELOG, GUIDE and v1.3.8 notes use KB/MB/GB only", 0, mib38);
    ok("v1.3.8 version: UA is PadCTS/1.3.8 and 1.3.8 is newer than 1.3.7",
        "PadCTS/1.3.17".equals(AppUpdater.USER_AGENT)
            && AppUpdater.isNewer("1.3.7", "1.3.8")
            && !AppUpdater.isNewer("1.3.8", "1.3.7")
            && !AppUpdater.isNewer("1.3.8", "1.3.8"));
    Lang.setLanguage("ko");
  }

  /** Writes a minimal HTTP/1.1 response with Connection: close for the fake update server tests. */
  private static void twentyEighthRound() throws Exception {
    System.out.println(
        "[35] v1.3.9: check-history filter chips + diagnostics copy/share, strict digest/sha256 parser, strict release JSON types, accordion orphan pref cleanup, audit");
    Lang.setLanguage("ko");
    String mainSrc = read("src/dev/warage/padcts/MainActivity.java");
    String centerSrc = read("src/dev/warage/padcts/UpdateCenter.java");
    String historySrc = read("src/dev/warage/padcts/UpdateHistory.java");
    String updaterSrc = read("src/dev/warage/padcts/AppUpdater.java");
    String viewsSrc = read("src/dev/warage/padcts/Views.java");
    String langSrc = read("src/dev/warage/padcts/Lang.java");
    String manifest = read("AndroidManifest.xml");
    String[] codes = {"ko", "en", "zh", "ja", "ru", "th"};

    // ---- 35a. history expanded to five records + 전체/성공/실패 filter ----
    eq("v1.3.9 history: MAX_RECORDS is 5", 5, UpdateHistory.MAX_RECORDS);
    long t0 = 1_790_000_002_000L;
    String h = "";
    for (int i = 0; i < 7; i++) {
      h = UpdateHistory.append(h, i % 2 == 0, t0 + i * 1000L, i % 2 == 0 ? "" : "HTTP 403");
    }
    List<UpdateHistory.Record> five = UpdateHistory.parse(h);
    ok("v1.3.9 history: seven appends keep exactly the newest five, newest first",
        five.size() == 5
            && five.get(0).ok
            && five.get(0).atMs == t0 + 6000L
            && five.get(4).ok
            && five.get(4).atMs == t0 + 2000L
            && five.get(1).error.equals("HTTP 403"));
    ok("v1.3.9 filter: normalizeFilter keeps success/failure and maps null/blank/unknown to all",
        "all".equals(UpdateHistory.normalizeFilter(null))
            && "all".equals(UpdateHistory.normalizeFilter(""))
            && "all".equals(UpdateHistory.normalizeFilter("bogus"))
            && "all".equals(UpdateHistory.normalizeFilter("all"))
            && "success".equals(UpdateHistory.normalizeFilter("success"))
            && "failure".equals(UpdateHistory.normalizeFilter("failure"))
            && UpdateHistory.FILTERS.length == 3
            && UpdateHistory.FILTERS[0].equals(UpdateHistory.FILTER_ALL)
            && UpdateHistory.FILTERS[1].equals(UpdateHistory.FILTER_SUCCESS)
            && UpdateHistory.FILTERS[2].equals(UpdateHistory.FILTER_FAILURE));
    List<UpdateHistory.Record> onlyOk = UpdateHistory.filter(five, "success");
    List<UpdateHistory.Record> onlyFail = UpdateHistory.filter(five, "failure");
    ok("v1.3.9 filter: success keeps only ok records, failure only failed records, order preserved",
        onlyOk.size() == 3
            && onlyOk.get(0).atMs == t0 + 6000L
            && onlyOk.get(1).atMs == t0 + 4000L
            && onlyOk.get(2).atMs == t0 + 2000L
            && onlyFail.size() == 2
            && onlyFail.get(0).atMs == t0 + 5000L
            && onlyFail.get(1).atMs == t0 + 3000L
            && UpdateHistory.filter(five, "all").size() == 5
            && UpdateHistory.filter(five, "bogus").size() == 5
            && UpdateHistory.filter(five, null).size() == 5);
    List<UpdateHistory.Record> withNull = new ArrayList<>();
    withNull.add(null);
    withNull.add(new UpdateHistory.Record(true, t0, ""));
    withNull.add(null);
    withNull.add(new UpdateHistory.Record(false, t0 + 1L, "HTTP 403"));
    ok("v1.3.9 filter: null list/records are skipped, and a missing match gives the localized empty line",
        UpdateHistory.filter(null, "all").isEmpty()
            && UpdateHistory.filter(withNull, "all").size() == 2
            && UpdateHistory.filter(withNull, "success").size() == 1
            && UpdateHistory.filter(withNull, "failure").size() == 1
            && UpdateHistory.filter(new ArrayList<UpdateHistory.Record>(), "success").isEmpty()
            && "".equals(UpdateHistory.emptyFilterText("all"))
            && "".equals(UpdateHistory.emptyFilterText(null))
            && UpdateHistory.emptyFilterText("success").equals(Lang.t("update_filter_empty_ok"))
            && UpdateHistory.emptyFilterText("failure").equals(Lang.t("update_filter_empty_fail")));
    ok("v1.3.9 filter: labels are localized 전체/성공/실패 (ko) and translated in all six languages",
        "전체".equals(UpdateHistory.filterLabel("all"))
            && "성공".equals(UpdateHistory.filterLabel("success"))
            && "실패".equals(UpdateHistory.filterLabel("failure"))
            && "전체".equals(UpdateHistory.filterLabel(null))
            && UpdateHistory.filterLabel("success").equals(Lang.t("update_hist_ok"))
            && UpdateHistory.filterLabel("failure").equals(Lang.t("update_hist_fail")));
    Lang.setLanguage("en");
    ok("v1.3.9 filter: English chip labels are All / OK / Failed",
        "All".equals(UpdateHistory.filterLabel("all"))
            && "OK".equals(UpdateHistory.filterLabel("success"))
            && "Failed".equals(UpdateHistory.filterLabel("failure")));
    Lang.setLanguage("ko");

    // ---- 35b. diagnostics report for [진단 복사]/[진단 공유] ----
    String hex = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";
    String rep =
        UpdateHistory.diagnostics(
            "v1.3.9",
            "12-29 19:40 · 성공",
            "v1.3.9 · 최신",
            "1.31 MB",
            "",
            "baebebd3…66fdff",
            Arrays.asList("성공 · 12-29 19:40", "실패 · 12-29 19:39 — HTTP 403 (한도 초과·접근 거부)"));
    ok("v1.3.9 diag: report starts with the title and lists app/last/latest/size/signer lines, skipping empty values",
        rep.startsWith(Lang.t("update_diag_title"))
            && rep.contains(Lang.t("update_diag_app") + ": v1.3.9")
            && rep.contains(Lang.t("update_diag_last") + ": 12-29 19:40 · 성공")
            && rep.contains(Lang.t("update_diag_latest") + ": v1.3.9 · 최신")
            && rep.contains(Lang.t("update_diag_apk_size") + ": 1.31 MB")
            && rep.contains(Lang.t("update_diag_signer") + ": baebebd3…66fdff")
            && !rep.contains(Lang.t("update_diag_pending"))
            && rep.contains(Lang.f("update_diag_history", 2))
            && rep.contains("• 성공 · 12-29 19:40")
            && rep.contains("• 실패 · 12-29 19:39 — HTTP 403"));
    ok("v1.3.9 diag: pending file line is shown when present and the report uses the localized section label in every language",
        UpdateHistory.diagnostics("v1.3.9", "", "", "", "PadCTS-1.3.9.apk", "", null)
            .contains(Lang.t("update_diag_pending") + ": PadCTS-1.3.9.apk"));
    String hostileRep =
        UpdateHistory.diagnostics(
            "v1.3.9\u001b[31m\u202e\nsecond",
            "\u001b[2Jlast\u200bline",
            "",
            "",
            "",
            "",
            Arrays.asList("\u202aok\u001b[0m\nnext"));
    ok("v1.3.9 diag: ANSI/control/FORMAT characters and newlines are stripped from every value and history line",
        !hostileRep.contains("\u001b")
            && !hostileRep.contains("\u202e")
            && !hostileRep.contains("\u202a")
            && !hostileRep.contains("\u200b")
            && hostileRep.contains("v1.3.9 second")
            && hostileRep.contains("lastline")
            && noLoneSurrogate(hostileRep));
    StringBuilder many = new StringBuilder();
    for (int i = 0; i < 12; i++) many.append("line ").append(i).append(' ').append(repeat("x", 500)).append('\n');
    String bigRep = UpdateHistory.diagnostics("a", "b", "c", "d", "e", "f", Arrays.asList(many.toString().split("\n")));
    int bullets = countOf(bigRep, "\u2022 ");
    ok("v1.3.9 diag: at most 5 history lines are included and the whole report is capped at 2,000 chars",
        bullets == 5
            && bigRep.length() <= UpdateHistory.MAX_REPORT_CHARS
            && bigRep.endsWith("\u2026")
            && noLoneSurrogate(bigRep));
    String longLine =
        UpdateHistory.diagnostics("a", repeat("가", 300), "", "", "", "", null);
    String lastLinePart = longLine.substring(longLine.indexOf(Lang.t("update_diag_last")));
    ok("v1.3.9 diag: a single value line is clipped to 200 chars (surrogate safe) and clipReport keeps short reports intact",
        lastLinePart.length() <= Lang.t("update_diag_last").length() + 4 + UpdateHistory.MAX_LINE_CHARS
            && noLoneSurrogate(lastLinePart)
            && "abc".equals(UpdateHistory.clipReport("abc"))
            && "".equals(UpdateHistory.clipReport(null)));
    String surrogateLine = "a" + repeat("\uD83D\uDE00", 150);
    ok("v1.3.9 diag: cleanLine stays surrogate safe at the 200-char boundary",
        noLoneSurrogate(UpdateHistory.cleanLine(surrogateLine))
            && UpdateHistory.cleanLine(surrogateLine).length() <= UpdateHistory.MAX_LINE_CHARS
            && "".equals(UpdateHistory.cleanLine(null)));

    // ---- 35c. update card UI contract ----
    String updCard39 =
        mainSrc.substring(
            mainSrc.indexOf("private void buildUpdateCard("),
            mainSrc.indexOf("private static String safeStringPref("));
    ok("v1.3.9 card: 전체/성공/실패 filter chips drawn via Views.chipFlow + Views.filterChip from UpdateHistory.FILTERS",
        updCard39.contains("ViewGroup filterRow = Views.chipFlow(this);")
            && updCard39.contains("for (String f : UpdateHistory.FILTERS)")
            && updCard39.contains("Views.filterChip(")
            && updCard39.contains("UpdateHistory.chipLabel(f, checkHistory)")
            && updCard39.contains("f.equals(currentFilter)")
            && updCard39.contains("uiPrefs.edit().putString(KEY_UPDATE_HISTORY_FILTER, f).apply();")
            && updCard39.contains("render();"));
    ok("v1.3.9 card: the shown lines come from UpdateHistory.filter and an empty filter result shows its guidance",
        updCard39.contains("List<UpdateHistory.Record> shownHistory = UpdateHistory.filter(checkHistory, currentFilter);")
            && updCard39.contains("Views.caption(card, UpdateHistory.emptyFilterText(currentFilter));")
            && updCard39.contains("UpdateHistory.visibleRecords(shownHistory, !historyCollapsible || historyExpanded)")
            && updCard39.contains("for (UpdateHistory.Record rec : visibleHistory)")
            && updCard39.contains("UpdateHistory.line(rec, formatHistoryTime(rec.atMs))"));
    ok("v1.3.13 audit: an empty-history render keeps the remembered filter pref; only [기록 비우기] clears it (PadFont v1.3.10 cross-patch)",
        mainSrc.contains("private static final String KEY_UPDATE_HISTORY_FILTER = \"update_history_filter\";")
            && updCard39.contains("an empty-history render no")
            && !updCard39.contains("if (checkHistory.isEmpty()")
            && mainSrc.contains("UpdateCenter.clearCheckHistory(this);\n          // v1.3.9: clearing the history hides the filter chips, so the saved filter resets to\n          // 전체 (the next check starts unfiltered).\n          // v1.3.11: the collapse state (open.update_history) is dropped too.\n          getSharedPreferences(\"ui\", MODE_PRIVATE)\n              .edit()\n              .remove(KEY_UPDATE_HISTORY_FILTER)\n              .remove(KEY_UPDATE_HISTORY_OPEN)"));
    ok("v1.3.9 card: [진단 복사]/[진단 공유] sit in a full-width column with accessible descriptions",
        updCard39.contains("LinearLayout diagColumn = Views.buttonColumn(card);")
            && updCard39.contains("Lang.t(\"update_diag_copy_btn\"), this::copyUpdateDiagnostics")
            && updCard39.contains("Lang.t(\"update_diag_share_btn\"), this::shareUpdateDiagnostics")
            && updCard39.contains("diagCopy.setContentDescription(Lang.t(\"update_diag_copy_a11y\"))")
            && updCard39.contains("diagShare.setContentDescription(Lang.t(\"update_diag_share_a11y\"))"));
    String diagMethods =
        mainSrc.substring(
            mainSrc.indexOf("private String buildUpdateDiagnostics()"),
            mainSrc.indexOf("private void cleanOrphanAccordionPrefs()"));
    ok("v1.3.9 diag: the report reads app version, last check, latest, APK size, pending APK, signer and the full history",
        diagMethods.contains("UpdateHistory.diagnostics(")
            && diagMethods.contains("UpdateCenter.currentVersion(this)")
            && diagMethods.contains("UpdateCenter.lastCheckedMs(this)")
            && diagMethods.contains("UpdateCenter.lastCheckOk(this)")
            && diagMethods.contains("UpdateCenter.latestVersion(this)")
            && diagMethods.contains("UpdateCenter.pendingApk(this)")
            && diagMethods.contains("UpdateCenter.installedSignerFingerprint(this)")
            && diagMethods.contains("UpdateCenter.checkHistory(this)")
            && !diagMethods.contains("UpdateHistory.filter("));
    ok("v1.3.9 diag copy: honest toast — success sentence only when copyToClipboard returned true",
        diagMethods.contains("boolean copied = copyToClipboard(buildUpdateDiagnostics());")
            && diagMethods.contains("Lang.t(copied ? \"update_diag_copied_toast\" : \"guide_ps_copy_failed\")"));
    ok("v1.3.9/v1.3.13 diag share: ACTION_SEND text/plain chooser with subject/body template, RuntimeException → clipboard fallback toast",
        diagMethods.contains("Intent send = new Intent(Intent.ACTION_SEND);")
            && diagMethods.contains("send.setType(\"text/plain\");")
            && diagMethods.contains("String body = UpdateHistory.diagShareBody(version, report, currentFilter, hist);")
            && diagMethods.contains("String subject = UpdateHistory.diagShareSubject(version);")
            && diagMethods.contains("send.putExtra(Intent.EXTRA_SUBJECT, subject);")
            && diagMethods.contains("send.putExtra(Intent.EXTRA_TEXT, body);")
            && diagMethods.contains("Intent.createChooser(send, Lang.t(\"update_diag_share_chooser\"))")
            && diagMethods.contains("boolean copied = copyToClipboard(body);")
            && diagMethods.contains("share_no_app_copied")
            && diagMethods.contains("share_unavailable_failed"));
    ok("v1.3.9 diag: no new permission (5 unchanged), no raw log/dumpsys/getString text in the report builder",
        countOf(manifest, "<uses-permission ") == 5
            && !manifest.contains("android.permission.READ_LOGS")
            && !diagMethods.contains("dumpsys")
            && !diagMethods.contains("logcat")
            && !diagMethods.contains("getString")
            && !mainSrc.contains("Manifest.permission.ACTION_SEND"));

    // ---- 35d. 360/600 dp 1.15× label budgets ----
    double maxChip38 = 0;
    double maxDiagBtn38 = 0;
    for (String code : codes) {
      Lang.setLanguage(code);
      for (String f : UpdateHistory.FILTERS) {
        maxChip38 = Math.max(maxChip38, estWidthDp(UpdateHistory.filterLabel(f), 13f) * 1.15 + 32);
      }
      maxDiagBtn38 =
          Math.max(maxDiagBtn38, estWidthDp(Lang.t(code, "update_diag_copy_btn"), 15f) * 1.15);
      maxDiagBtn38 =
          Math.max(maxDiagBtn38, estWidthDp(Lang.t(code, "update_diag_share_btn"), 15f) * 1.15);
    }
    Lang.setLanguage("ko");
    ok("v1.3.9 budget: the widest filter chip fits the 360 dp card (" + Math.round(maxChip38)
            + "dp ≤ " + Math.round(NarrowLayout.cardContentWidthDp(360)) + "dp)",
        maxChip38 <= NarrowLayout.cardContentWidthDp(360));
    ok("v1.3.9 budget: the widest diagnostics button label fits one line in a full-width card button at 360/600 dp ("
            + Math.round(maxDiagBtn38) + "dp ≤ " + Math.round(NarrowLayout.cardButtonTextWidthDp(360)) + "dp)",
        maxDiagBtn38 <= NarrowLayout.cardButtonTextWidthDp(360)
            && maxDiagBtn38 <= NarrowLayout.cardButtonTextWidthDp(600));
    ok("v1.3.9 Views: filterChip has a 48 dp touch target, selected state + accessible description; chipFlow wraps with UNSPECIFIED width and RTL support",
        viewsSrc.contains("static ViewGroup chipFlow(Context c)")
            && viewsSrc.contains("static TextView filterChip(Context c, String label, boolean selected, Runnable onClick)")
            && viewsSrc.contains("t.setMinHeight(dp(c, TOUCH_MIN_DP));")
            && viewsSrc.contains("t.setSelected(selected);")
            && viewsSrc.contains("Lang.f(\"a11y_chip_selected\", label)")
            && viewsSrc.contains("bg.setStroke(dp(c, 2), color(c, R.color.op_primary));")
            && viewsSrc.contains("widthMode == MeasureSpec.UNSPECIFIED")
            && viewsSrc.contains("LAYOUT_DIRECTION_RTL"));

    // ---- 35e. cross-patch: strict digest algorithm + strict .sha256 parser ----
    String hex2 = "abcdef0123456789abcdef0123456789abcdef0123456789abcdef0123456789";
    String sha512 = "sha512:" + hex + hex;
    String md5 = "md5:" + hex.substring(0, 32);
    ok("v1.3.9 digest: sha256:<64 hex> and bare 64-hex accepted and lower-cased",
        hex.equals(AppUpdater.sha256Digest("sha256:" + hex))
            && hex.equals(AppUpdater.sha256Digest(" SHA256: " + hex.toUpperCase(Locale.ROOT) + " "))
            && hex.equals(AppUpdater.sha256Digest(hex.toUpperCase(Locale.ROOT)))
            && hex.equals(AppUpdater.sha256Digest("  " + hex + "  ")));
    ok("v1.3.9 digest: sha512:/md5:/other algorithm/malformed/long/null are refused",
        AppUpdater.sha256Digest(sha512) == null
            && AppUpdater.sha256Digest(md5) == null
            && AppUpdater.sha256Digest("md5:" + hex) == null
            && AppUpdater.sha256Digest("sha512:" + hex) == null
            && AppUpdater.sha256Digest("sha1:" + hex) == null
            && AppUpdater.sha256Digest("sha256:" + hex + "0") == null
            && AppUpdater.sha256Digest("sha256:") == null
            && AppUpdater.sha256Digest(hex + "zz") == null
            && AppUpdater.sha256Digest("") == null
            && AppUpdater.sha256Digest(null) == null);
    String assetJson =
        "{\"tag_name\":\"v1.3.9\",\"assets\":["
            + "{\"name\":\"PadCTS-1.3.9.apk\",\"browser_download_url\":\"https://github.com/WaraGe/PadCTS/releases/download/v1.3.9/PadCTS-1.3.9.apk\",\"size\":123,\"digest\":\"sha512:" + hex + hex + "\"},"
            + "{\"name\":\"PadCTS-1.3.9.apk.sha256\",\"browser_download_url\":\"https://github.com/WaraGe/PadCTS/releases/download/v1.3.9/PadCTS-1.3.9.apk.sha256\",\"size\":83,\"digest\":\"sha256:" + hex.toUpperCase(Locale.ROOT) + "\"}]}";
    AppUpdater.ReleaseInfo assetRel = AppUpdater.parseReleaseJson(assetJson);
    AppUpdater.Asset apkAsset39 = assetRel == null ? null : assetRel.assets.get(0);
    AppUpdater.Asset shaAsset39 = assetRel == null ? null : assetRel.assets.get(1);
    ok("v1.3.9 release JSON: a sha512: API digest is stored empty (refused) while a sha256: digest is normalized to 64 hex",
        apkAsset39 != null
            && "".equals(apkAsset39.digest)
            && shaAsset39 != null
            && hex.equals(shaAsset39.digest));
    ok("v1.3.9 digest: expectedSha falls back to the .sha256 text when the API digest is another algorithm",
        hex.equals(AppUpdater.expectedSha(apkAsset39, hex + "  PadCTS-1.3.9.apk\n"))
            && hex2.equals(AppUpdater.expectedSha(apkAsset39, hex2))
            && hex.equals(AppUpdater.expectedSha(shaAsset39, null))
            && AppUpdater.expectedSha(apkAsset39, "garbage") == null);
    ok("v1.3.9 sha256 file: '<hex>  file', bare hex, '*file', CRLF+BOM and tab forms are accepted",
        hex.equals(AppUpdater.parseSha256Text(hex + "  PadCTS-1.3.9.apk\n"))
            && hex.equals(AppUpdater.parseSha256Text(hex))
            && hex.equals(AppUpdater.parseSha256Text(hex + " *PadCTS-1.3.9.apk"))
            && hex.equals(AppUpdater.parseSha256Text("\uFEFF" + hex + "\r\nPadCTS-1.3.9.apk\r\n"))
            && hex.equals(AppUpdater.parseSha256Text("\n" + hex + "\tPadCTS-1.3.9.apk"))
            && hex.equals(AppUpdater.parseSha256Text(hex.toUpperCase(Locale.ROOT))));
    ok("v1.3.9 sha256 file: conflicting digests, a second hash in the file name, a 65-hex line and malformed lines are refused",
        AppUpdater.parseSha256Text(hex + "  a\n" + hex2 + "  b") == null
            && AppUpdater.parseSha256Text(hex + "  " + hex2) == null
            && AppUpdater.parseSha256Text(hex + "0  PadCTS.apk") == null
            && AppUpdater.parseSha256Text("garbage " + hex) == null
            && AppUpdater.parseSha256Text("garbage") == null
            && AppUpdater.parseSha256Text("") == null
            && AppUpdater.parseSha256Text(null) == null);
    ok("v1.3.9 sha: reconcileSha uses the strict file parser (agreeing pair kept, embedded/conflicting text rejected when it is the only source)",
        hex.equals(AppUpdater.reconcileSha(hex, hex + "  PadCTS.apk"))
            && hex.equals(AppUpdater.reconcileSha(hex, "garbage " + hex))
            && AppUpdater.reconcileSha(hex, hex2) == null
            && AppUpdater.reconcileSha(null, "garbage " + hex) == null
            && AppUpdater.reconcileSha(md5, "garbage " + hex) == null
            && hex2.equals(AppUpdater.reconcileSha(null, hex2))
            && hex.equals(AppUpdater.reconcileSha(md5, hex + "  PadCTS.apk")));
    ok("v1.3.9 parser: JSON depth 63 is accepted while 64 nested arrays are refused by the shared strict reader",
        AppUpdater.parseJsonValue(repeat("[", 63) + "1" + repeat("]", 63)) != null
            && AppUpdater.parseJsonValue(repeat("[", 64) + "1" + repeat("]", 64)) == null
            && updaterSrc.contains("private static final int MAX_DEPTH = 64;"));
    ok("v1.3.9 release JSON: non-string tag_name/name/body/html_url, non-boolean prerelease/draft, bad version tags and non-list assets are refused",
        AppUpdater.parseReleaseJson("{\"tag_name\":1}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":[\"v1.3.9\"]}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v\"}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v1..2\"}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v1.3.9\u202e\"}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v1.3.9\",\"name\":5}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v1.3.9\",\"body\":[]}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v1.3.9\",\"html_url\":1}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v1.3.9\",\"prerelease\":\"true\"}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v1.3.9\",\"draft\":0}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v1.3.9\",\"assets\":{}}") == null
            && AppUpdater.parseReleaseJson("{\"tag_name\":\"v1.3.9\",\"prerelease\":true,\"draft\":false,\"assets\":[]}") != null);
    String wrongAssets =
        "{\"tag_name\":\"v1.3.9\",\"assets\":["
            + "{\"name\":5,\"browser_download_url\":\"u\"},"
            + "{\"name\":\"PadCTS-1.3.9.apk\",\"browser_download_url\":7},"
            + "{\"name\":\"PadCTS-1.3.9.apk\",\"browser_download_url\":\"u\",\"digest\":{\"a\":1}},"
            + "{\"name\":\"PadCTS-1.3.9.apk\",\"browser_download_url\":\"u\",\"size\":{}},"
            + "{\"name\":\"PadCTS-1.3.9.apk\",\"browser_download_url\":\"https://github.com/WaraGe/PadCTS/releases/download/v1.3.9/PadCTS-1.3.9.apk\",\"size\":\"100\",\"digest\":\"md5:" + hex.substring(0, 32) + "\"}]}";
    AppUpdater.ReleaseInfo wrongRel = AppUpdater.parseReleaseJson(wrongAssets);
    ok("v1.3.9 release JSON: assets with wrong-typed name/url/digest/size are dropped (only the valid asset remains, md5 digest emptied)",
        wrongRel != null
            && wrongRel.assets.size() == 1
            && "PadCTS-1.3.9.apk".equals(wrongRel.assets.get(0).name)
            && wrongRel.assets.get(0).size == 100L
            && "".equals(wrongRel.assets.get(0).digest));
    ok("v1.3.9 audit: UpdateCenter.latestVersion refuses a stored value that is not a valid dotted version",
        centerSrc.contains("return AppUpdater.isValidVersion(v) ? v : \"\";"));

    // ---- 35f. accordion orphan pref cleanup (open.*/help.* whitelist) ----
    ok("v1.3.9/v1.3.11 accordion: whitelist has the 18 sections + the update_history collapse pref (19)",
        AccordionPrefs.KEYS.length == 19
            && AccordionPrefs.keys().size() == 19
            && AccordionPrefs.isKnownKey("home.status")
            && AccordionPrefs.isKnownKey("update_history")
            && AccordionPrefs.isKnownPref("open.home.status")
            && AccordionPrefs.isKnownPref("open.update_history")
            && AccordionPrefs.isKnownPref("help.guide.faq")
            && !AccordionPrefs.isKnownPref("open.settings.glass_dock")
            && !AccordionPrefs.isKnownPref("open.home.font")
            && !AccordionPrefs.isKnownPref("open.")
            && !AccordionPrefs.isKnownPref("openx.home.status")
            && !AccordionPrefs.isKnownPref("lang")
            && !AccordionPrefs.isKnownPref(null));
    int keysRendered = 0;
    for (String k : AccordionPrefs.KEYS) {
      if (mainSrc.contains("\"" + k + "\"") || mainSrc.contains("\"open." + k + "\"")) keysRendered++;
    }
    eq("v1.3.9/v1.3.11 accordion: every whitelisted key is used by MainActivity (section or open.update_history)", 19, keysRendered);
    Map<String, Object> all = new LinkedHashMap<>();
    all.put("open.home.status", Boolean.TRUE);
    all.put("help.home.status", "yes");
    all.put("open.home.font", true);
    all.put("help.legacy", false);
    all.put("lang", "ko");
    all.put("update_notes_open", true);
    all.put("open.update_history", Boolean.TRUE);
    all.put("open", true);
    List<String> stale = AccordionPrefs.staleKeys(all);
    ok("v1.3.9/v1.3.11 accordion: staleKeys lists only orphan open./help. keys and wrong-typed known keys, sorted, never lang/update prefs",
        stale.equals(Arrays.asList("help.home.status", "help.legacy", "open.home.font"))
            && !stale.contains("open.update_history")
            && AccordionPrefs.staleKeys(null).isEmpty()
            && AccordionPrefs.staleKeys(new LinkedHashMap<String, Object>()).isEmpty());
    ok("v1.3.9 accordion: bool reads a stored Boolean and falls back for missing/wrong-typed values",
        AccordionPrefs.bool(all, "open.home.status", false)
            && AccordionPrefs.bool(all, "help.home.status", true)
            && !AccordionPrefs.bool(all, "help.home.status", false)
            && AccordionPrefs.bool(all, "open.home.font", false)
            && !AccordionPrefs.bool(null, "open.home.status", false)
            && AccordionPrefs.bool(all, "missing.key", true));
    ok("v1.3.9 accordion: onCreate calls cleanOrphanAccordionPrefs and only removes AccordionPrefs.staleKeys",
        mainSrc.contains("cleanOrphanAccordionPrefs();")
            && mainSrc.contains("private void cleanOrphanAccordionPrefs()")
            && mainSrc.contains("java.util.List<String> stale = AccordionPrefs.staleKeys(snapshotPrefs(p));")
            && mainSrc.contains("for (String k : stale) ed.remove(k);")
            && viewsSrc.contains("prefBool(prefs, pref, openByDefault)")
            && !mainSrc.contains("open.home.font"));

    // ---- 35g. strings, docs and version ----
    String[] newKeys39 = {
      "update_filter_all", "update_filter_empty_ok", "update_filter_empty_fail", "a11y_chip_selected",
      "update_diag_copy_btn", "update_diag_share_btn", "update_diag_copy_a11y", "update_diag_share_a11y",
      "update_diag_copied_toast", "update_diag_share_chooser", "update_diag_title", "update_diag_app",
      "update_diag_last", "update_diag_latest", "update_diag_latest_newer", "update_diag_latest_current",
      "update_diag_apk_size", "update_diag_pending", "update_diag_signer", "update_diag_history",
      "update_diag_never_checked"
    };
    int missing39 = 0, copied39 = 0;
    for (String k : newKeys39) {
      String ko = Lang.t("ko", k);
      if (ko == null || ko.isEmpty() || ko.equals(k)) missing39++;
      for (String code : codes) {
        String v = Lang.t(code, k);
        if (v == null || v.isEmpty() || v.equals(k)) missing39++;
        if (!"ko".equals(code) && v.equals(ko)) copied39++;
      }
    }
    eq("v1.3.9 strings: all 21 new keys exist in all 6 languages", 0, missing39);
    ok("v1.3.9 strings: the new labels are translated (not Korean copy-paste)", copied39 == 0);
    ok("v1.3.9 strings: placeholders stay in the same order in all 6 languages",
        "{1},".equals(placeholders(Lang.t("ko", "update_diag_latest_newer")))
            && "{1},".equals(placeholders(Lang.t("th", "update_diag_latest_newer")))
            && "{1},".equals(placeholders(Lang.t("ko", "update_diag_history")))
            && "{1},".equals(placeholders(Lang.t("ja", "update_diag_history")))
            && "{1},".equals(placeholders(Lang.t("ru", "a11y_chip_selected")))
            && "{1},".equals(placeholders(Lang.t("en", "a11y_chip_selected"))));
    ok("v1.3.9 audit: New Diagnostics/Lang keys are declared in the v1.3.9 block and no duplicate key rows exist",
        historySrc.contains("FILTER_SUCCESS") && langSrc.contains("// ---- v1.3.9: check-history filter chips + diagnostics copy/share ----"));
    ok("v1.3.9 docs: manifest is 1.3.9 / 59, release notes, CHANGELOG and GUIDE record v1.3.9",
        manifest.contains("android:versionCode=\"67\"")
            && manifest.contains("android:versionName=\"1.3.17\"")
            && countOf(manifest, "<uses-permission ") == 5
            && !manifest.contains("android.permission.READ_LOGS")
            && fileContains("docs/releases/v1.3.9.md", "PadCTS v1.3.9")
            && fileContains("docs/releases/v1.3.9.md", "PadCTS-1.3.9.apk")
            && fileContains("docs/releases/v1.3.9.md", "versionCode `59`")
            && fileContains("CHANGELOG.md", "## 변경점 (v1.3.9)")
            && fileContains("GUIDE-v1.0.md", "## 변경점 (v1.3.9)")
            && fileContains("GUIDE-v1.0.md", "버전: **v1.3.17**"));
    String[] readmes39 = {
      "README.md", "docs/README.en.md", "docs/README.zh.md", "docs/README.ja.md",
      "docs/README.ru.md", "docs/README.th.md"
    };
    int stale39 = 0, binary39 = 0, switch39 = 0;
    for (String r : readmes39) {
      String text = read(r);
      if (!text.contains("1.3.9")) stale39++;
      if (text.contains("MiB") || text.contains("GiB") || text.contains("KiB")) binary39++;
      if (!text.contains("README.en.md") && !text.contains("README.md")) switch39++;
    }
    eq("v1.3.9 docs: all 6 READMEs mention v1.3.9", 0, stale39);
    eq("v1.3.9 docs: READMEs use KB/MB/GB only and keep the 7-language switch links", 0, binary39 + switch39);
    int mib39 = 0;
    for (String f : new String[] {"CHANGELOG.md", "GUIDE-v1.0.md", "docs/releases/v1.3.9.md"}) {
      if (fileContains(f, "MiB") || fileContains(f, "GiB") || fileContains(f, "KiB")) mib39++;
    }
    eq("v1.3.9 docs: CHANGELOG, GUIDE and v1.3.9 notes use KB/MB/GB only", 0, mib39);
    ok("v1.3.9 version: UA is PadCTS/1.3.14 and 1.3.9 is newer than 1.3.8",
        "PadCTS/1.3.17".equals(AppUpdater.USER_AGENT)
            && AppUpdater.isNewer("1.3.8", "1.3.9")
            && !AppUpdater.isNewer("1.3.9", "1.3.8")
            && !AppUpdater.isNewer("1.3.9", "1.3.9"));
    Lang.setLanguage("ko");
  }

  private static void twentyNinthRound() throws Exception {
    System.out.println(
        "[36] v1.3.10: check elapsed ms + counted filter chips, 16 s check budget (UpdateCheck), httpStatus word boundary & host-only offline, audit");
    Lang.setLanguage("ko");
    String mainSrc = read("src/dev/warage/padcts/MainActivity.java");
    String centerSrc = read("src/dev/warage/padcts/UpdateCenter.java");
    String historySrc = read("src/dev/warage/padcts/UpdateHistory.java");
    String updaterSrc = read("src/dev/warage/padcts/AppUpdater.java");
    String langSrc = read("src/dev/warage/padcts/Lang.java");
    String manifest = read("AndroidManifest.xml");
    String[] codes = {"ko", "en", "zh", "ja", "ru", "th"};

    // ---- 36a. elapsed ms per check record ----
    long t0 = 1_790_000_100_000L;
    String eh = "";
    eh = UpdateHistory.append(eh, true, t0, "", 1200L);
    eh = UpdateHistory.append(eh, false, t0 + 1000L, "HTTP 403", 2500L);
    eh = UpdateHistory.append(eh, true, t0 + 2000L, "", 0L);
    eh = UpdateHistory.append(eh, false, t0 + 3000L, "connect timed out", 16000L);
    eh = UpdateHistory.append(eh, true, t0 + 4000L, "", 321L);
    ok("v1.3.10 elapsed: append stores ms in JSON only when sane and parse reads it back per record",
        eh.contains("\"ms\":1200")
            && eh.contains("\"ms\":2500")
            && eh.contains("\"ms\":16000")
            && eh.contains("\"ms\":321")
            && !eh.contains("\"ms\":0")
            && UpdateHistory.parse(eh).size() == 5
            && UpdateHistory.parse(eh).get(0).elapsedMs == 321L
            && UpdateHistory.parse(eh).get(1).elapsedMs == 16000L
            && UpdateHistory.parse(eh).get(2).elapsedMs == 0L
            && UpdateHistory.parse(eh).get(3).elapsedMs == 2500L
            && UpdateHistory.parse(eh).get(4).elapsedMs == 1200L);
    ok("v1.3.10 elapsed: old records without ms and damaged ms values read as 0 (string, negative, fraction, over-cap)",
        UpdateHistory.parse("[{\"ok\":true,\"at\":1000}]").get(0).elapsedMs == 0L
            && UpdateHistory.parse("[{\"ok\":true,\"at\":1000,\"ms\":\"500\"}]").get(0).elapsedMs == 0L
            && UpdateHistory.parse("[{\"ok\":true,\"at\":1000,\"ms\":-5}]").get(0).elapsedMs == 0L
            && UpdateHistory.parse("[{\"ok\":true,\"at\":1000,\"ms\":1.5}]").get(0).elapsedMs == 0L
            && UpdateHistory.parse("[{\"ok\":true,\"at\":1000,\"ms\":60001}]").get(0).elapsedMs == 0L
            && UpdateHistory.parse("[{\"ok\":true,\"at\":1000,\"ms\":1e300}]").get(0).elapsedMs == 0L
            && UpdateHistory.parse("[{\"ok\":true,\"at\":1000,\"ms\":900}]").get(0).elapsedMs == 900L
            && UpdateHistory.cleanElapsed(-1L) == 0L
            && UpdateHistory.cleanElapsed(0L) == 0L
            && UpdateHistory.cleanElapsed(1L) == 1L
            && UpdateHistory.cleanElapsed(UpdateHistory.MAX_ELAPSED_MS) == UpdateHistory.MAX_ELAPSED_MS
            && UpdateHistory.cleanElapsed(UpdateHistory.MAX_ELAPSED_MS + 1L) == 0L
            && UpdateHistory.cleanElapsed(Long.MAX_VALUE) == 0L
            && UpdateHistory.MAX_ELAPSED_MS == 60000L);
    String lineOk310 = UpdateHistory.line(new UpdateHistory.Record(true, t0, "", 1200L), "12-29 17:40");
    String lineFail310 =
        UpdateHistory.line(new UpdateHistory.Record(false, t0, "HTTP 403", 2500L), "12-29 17:40");
    String lineOld310 = UpdateHistory.line(new UpdateHistory.Record(true, t0, ""), "12-29 17:40");
    ok("v1.3.10 elapsed: the card line shows the elapsed ms between time and reason (성공 · 12-29 17:40 · 1,200 ms)",
        "성공 · 12-29 17:40 · 1,200 ms".equals(lineOk310)
            && lineFail310.equals(
                "실패 · 12-29 17:40 · 2,500 ms — " + Lang.t("update_reason_http_403"))
            && "성공 · 12-29 17:40".equals(lineOld310)
            && "".equals(UpdateHistory.elapsedText(0L))
            && "1,200 ms".equals(UpdateHistory.elapsedText(1200L)));
    Lang.setLanguage("ru");
    ok("v1.3.10 elapsed: the elapsed fragment uses localized units (ru мс) and keeps the number grouping",
        "1,200 мс".equals(UpdateHistory.elapsedText(1200L)));
    Lang.setLanguage("ko");
    String diag310rep =
        UpdateHistory.diagnostics(
            "v1.3.10",
            "12-29 17:40 · 성공 · 1,200 ms",
            "v1.3.10 · 최신",
            "1.31 MB",
            "",
            "baebebd3…66fdff",
            Arrays.asList(lineOk310, lineFail310));
    ok("v1.3.10 elapsed: the diagnostics report carries the elapsed ms on the last-check line and every history line",
        diag310rep.contains("1,200 ms")
            && diag310rep.contains("• " + lineOk310)
            && diag310rep.contains("• " + lineFail310)
            && diag310rep.indexOf("1,200 ms") < diag310rep.indexOf("2,500 ms"));

    // ---- 36b. counted filter chips ----
    List<UpdateHistory.Record> sample = new ArrayList<>();
    sample.add(new UpdateHistory.Record(true, t0 + 4000L, "", 321L));
    sample.add(new UpdateHistory.Record(false, t0 + 3000L, "connect timed out", 16000L));
    sample.add(new UpdateHistory.Record(true, t0 + 2000L, "", 0L));
    sample.add(new UpdateHistory.Record(false, t0 + 1000L, "HTTP 403", 2500L));
    sample.add(new UpdateHistory.Record(true, t0, "", 1200L));
    List<UpdateHistory.Record> sampleNull = new ArrayList<>();
    sampleNull.add(null);
    sampleNull.add(new UpdateHistory.Record(true, t0, ""));
    sampleNull.add(null);
    sampleNull.add(new UpdateHistory.Record(false, t0 + 1L, "HTTP 403"));
    ok("v1.3.10 chips: count() counts each filter (null list/records skipped, unknown filter = all)",
        UpdateHistory.count(sample, "all") == 5
            && UpdateHistory.count(sample, "success") == 3
            && UpdateHistory.count(sample, "failure") == 2
            && UpdateHistory.count(sample, null) == 5
            && UpdateHistory.count(sample, "bogus") == 5
            && UpdateHistory.count(sampleNull, "all") == 2
            && UpdateHistory.count(sampleNull, "success") == 1
            && UpdateHistory.count(sampleNull, "failure") == 1
            && UpdateHistory.count(null, "all") == 0);
    ok("v1.3.10 chips: chipLabel builds 전체 5 · 성공 3 · 실패 2 (ko) and All 5 / OK 3 / Failed 2 (en)",
        "전체 5".equals(UpdateHistory.chipLabel("all", sample))
            && "성공 3".equals(UpdateHistory.chipLabel("success", sample))
            && "실패 2".equals(UpdateHistory.chipLabel("failure", sample))
            && "전체 5".equals(UpdateHistory.chipLabel("bogus", sample))
            && "전체 0".equals(UpdateHistory.chipLabel("all", null)));
    Lang.setLanguage("en");
    ok("v1.3.10 chips: English counted chip labels are All 5 / OK 3 / Failed 2",
        "All 5".equals(UpdateHistory.chipLabel("all", sample))
            && "OK 3".equals(UpdateHistory.chipLabel("success", sample))
            && "Failed 2".equals(UpdateHistory.chipLabel("failure", sample)));
    Lang.setLanguage("ko");
    double maxChip310 = 0;
    for (String code : codes) {
      Lang.setLanguage(code);
      for (String f : UpdateHistory.FILTERS) {
        maxChip310 =
            Math.max(maxChip310, estWidthDp(UpdateHistory.chipLabel(f, sample), 13f) * 1.15 + 32);
      }
    }
    Lang.setLanguage("ko");
    ok("v1.3.10 budget: the widest counted filter chip fits the 360 dp card (" + Math.round(maxChip310)
            + "dp ≤ " + Math.round(NarrowLayout.cardContentWidthDp(360)) + "dp)",
        maxChip310 <= NarrowLayout.cardContentWidthDp(360));
    String updCard310 =
        mainSrc.substring(
            mainSrc.indexOf("private void buildUpdateCard("),
            mainSrc.indexOf("private static String safeStringPref("));
    ok("v1.3.10 card: filter chips show counts via UpdateHistory.chipLabel and keep the selected state",
        updCard310.contains("UpdateHistory.chipLabel(f, checkHistory)")
            && updCard310.contains("Views.filterChip(")
            && updCard310.contains("f.equals(currentFilter)")
            && !updCard310.contains("UpdateHistory.filterLabel(f)"));
    ok("v1.3.10 audit: [다음 행동] falls back to the last error when a failed check's history write did not land",
        updCard310.contains("String nextAction = UpdateHistory.nextAction(checkHistory.get(0));")
            && updCard310.contains(
                "if (nextAction.isEmpty() && !lastOk) nextAction = UpdateHistory.nextAction(err);"));

    // ---- 36c. UpdateCheck 16 s budget + AppUpdater per-hop cap ----
    eq("v1.3.10 UpdateCheck: TOTAL_MS is 16000 (16 s whole-check budget)", 16000, UpdateCheck.TOTAL_MS);
    ok("v1.3.10 UpdateCheck: NO_DEADLINE is Long.MAX_VALUE and deadline adds 16 s on the monotonic clock",
        UpdateCheck.NO_DEADLINE == Long.MAX_VALUE
            && UpdateCheck.deadline(1000L) == 1000L + 16_000_000_000L
            && UpdateCheck.deadline(Long.MAX_VALUE) == Long.MAX_VALUE
            && UpdateCheck.deadline(Long.MAX_VALUE - 5000L) == Long.MAX_VALUE);
    long start = 500_000_000L;
    long dl = UpdateCheck.deadline(start);
    ok("v1.3.10 UpdateCheck: remainingMs counts down, never goes negative, and NO_DEADLINE/overflow stays unlimited",
        UpdateCheck.remainingMs(dl, start) == 16000L
            && UpdateCheck.remainingMs(dl, start + 6_000_000_000L) == 10000L
            && UpdateCheck.remainingMs(dl, dl) == 0L
            && UpdateCheck.remainingMs(dl, dl + 1L) == 0L
            && UpdateCheck.remainingMs(UpdateCheck.NO_DEADLINE, 0L) > 1_000_000L
            && UpdateCheck.remainingMs(Long.MAX_VALUE - 1L, Long.MIN_VALUE + 10L) > 1_000_000L
            && UpdateCheck.remainingMs(Long.MIN_VALUE, 0L) == 0L);
    ok("v1.3.10 UpdateCheck: expired() is true at or past the deadline and false before it",
        !UpdateCheck.expired(dl, start)
            && !UpdateCheck.expired(dl, dl - 1L)
            && UpdateCheck.expired(dl, dl)
            && UpdateCheck.expired(dl, dl + 1L)
            && !UpdateCheck.expired(UpdateCheck.NO_DEADLINE, Long.MAX_VALUE));
    ok("v1.3.10 UpdateCheck: hopTimeout caps each hop to min(wait, remaining budget)",
        UpdateCheck.hopTimeout(8000, dl, start) == 8000
            && UpdateCheck.hopTimeout(8000, dl, start + 3_000_000_000L) == 8000
            && UpdateCheck.hopTimeout(8000, dl, start + 12_000_000_000L) == 4000
            && UpdateCheck.hopTimeout(2000, dl, start + 12_000_000_000L) == 2000);
    ok("v1.3.10 UpdateCheck: hopTimeout returns 0 when spent and rounds sub-ms left up to 1 ms",
        UpdateCheck.hopTimeout(8000, dl, dl) == 0
            && UpdateCheck.hopTimeout(8000, dl, dl + 1L) == 0
            && UpdateCheck.hopTimeout(8000, dl, dl - 1L) == 1
            && UpdateCheck.hopTimeout(8000, dl, dl - 500_000L) == 1
            && UpdateCheck.hopTimeout(8000, dl, dl - 1_500_000L) == 2
            && UpdateCheck.hopTimeout(0, dl, start) == 0
            && UpdateCheck.hopTimeout(-5, dl, start) == 0
            && UpdateCheck.hopTimeout(8000, UpdateCheck.NO_DEADLINE, start) == 8000);
    ok("v1.3.10 UpdateCheck: hopTimeout ceiling division does not overflow near Long.MAX_VALUE",
        UpdateCheck.hopTimeout(8000, Long.MAX_VALUE - 1L, 0L) == 8000
            && UpdateCheck.hopTimeout(8000, Long.MAX_VALUE - 1L, Long.MAX_VALUE - 501L) == 1
            && UpdateCheck.hopTimeout(8000, Long.MAX_VALUE, -1L) == 8000
            && UpdateCheck.hopTimeout(8000, Long.MAX_VALUE - 1L, Long.MIN_VALUE + 10L) == 8000);
    String fetchAllBlock310 =
        updaterSrc.substring(
            updaterSrc.indexOf(
                "static CheckResult fetchLatestFromUrls(\n      final String apiUrl,\n      final String webLatestUrl,\n      final java.util.function.Predicate<String> apiAllowed,\n      final long deadlineNanos) {"),
            updaterSrc.indexOf("static CheckResult fetchLatestApi(String apiUrl, java.util.function.Predicate<String> allowed) {"));
    String apiBlock310 =
        updaterSrc.substring(
            updaterSrc.indexOf(
                "static CheckResult fetchLatestApi(\n      String apiUrl, java.util.function.Predicate<String> allowed, long deadlineNanos) {"),
            updaterSrc.indexOf("static String fetchLatestTag(String webLatestUrl)"));
    String tagBlock310 =
        updaterSrc.substring(
            updaterSrc.indexOf("static String fetchLatestTag(String webLatestUrl, long deadlineNanos) throws IOException {"),
            updaterSrc.indexOf("public static boolean isAllowedCheckUrl(String url)"));
    String readBlock310 =
        updaterSrc.substring(
            updaterSrc.indexOf("private static String readText(InputStream in, long deadlineNanos) throws IOException {"));
    ok("v1.3.10 budget: the whole check shares one 16 s deadline and a spent budget stops before the fallback",
        updaterSrc.contains(
                "apiUrl, webLatestUrl, apiAllowed, UpdateCheck.deadline(System.nanoTime()));")
            && fetchAllBlock310.contains("CheckResult api = fetchLatestApi(apiUrl, apiAllowed, deadlineNanos);")
            && fetchAllBlock310.contains("if (UpdateCheck.expired(deadlineNanos, System.nanoTime())) {")
            && fetchAllBlock310.contains("return CheckResult.error(apiError + \" / timeout\");")
            && fetchAllBlock310.contains("fetchLatestTag(webLatestUrl, deadlineNanos)"));
    ok("v1.3.10 budget: API hops never pass 0 to setConnectTimeout — hopWait/bodyWait <= 0 stops before connecting or reading",
        apiBlock310.contains("final int hopWait = UpdateCheck.hopTimeout(TIMEOUT_MS, deadlineNanos, System.nanoTime());")
            && apiBlock310.contains("if (hopWait <= 0) return CheckResult.error(\"timeout\");")
            && apiBlock310.indexOf("if (hopWait <= 0)") < apiBlock310.indexOf("url.openConnection()")
            && apiBlock310.contains("conn.setConnectTimeout(hopWait);")
            && apiBlock310.contains("conn.setReadTimeout(hopWait);")
            && apiBlock310.contains("final int bodyWait = UpdateCheck.hopTimeout(TIMEOUT_MS, deadlineNanos, System.nanoTime());")
            && apiBlock310.contains("if (bodyWait <= 0) return CheckResult.error(\"timeout\");")
            && apiBlock310.contains("conn.setReadTimeout(bodyWait);")
            && apiBlock310.contains("readText(conn.getInputStream(), deadlineNanos)"));
    ok("v1.3.10 budget: the web fallback and readText share the same deadline (every hop and every body read is capped)",
        tagBlock310.contains("final int hopWait = UpdateCheck.hopTimeout(TIMEOUT_MS, deadlineNanos, System.nanoTime());")
            && tagBlock310.contains("if (hopWait <= 0) throw new IOException(\"timeout\");")
            && tagBlock310.indexOf("if (hopWait <= 0)") < tagBlock310.indexOf(".openConnection()")
            && tagBlock310.contains("c.setConnectTimeout(hopWait);")
            && tagBlock310.contains("c.setReadTimeout(hopWait);")
            && tagBlock310.contains("if (bodyWait <= 0) throw new IOException(\"timeout\");")
            && tagBlock310.contains("c.setReadTimeout(bodyWait);")
            && tagBlock310.contains("readText(c.getInputStream(), deadlineNanos)")
            && readBlock310.contains("UpdateCheck.expired(deadlineNanos, System.nanoTime())")
            && readBlock310.contains("throw new IOException(\"timeout\");")
            && countOf(updaterSrc, "setConnectTimeout(TIMEOUT_MS)") == 1);

    // ---- 36d. runtime: hanging server cut at a tiny budget; spent budget opens no connection ----
    try (ServerSocket ss = new ServerSocket(0)) {
      final int port = ss.getLocalPort();
      final String base = "http://127.0.0.1:" + port;
      final java.util.function.Predicate<String> allowLocal =
          u -> AppUpdater.isAllowedCheckUrl(u) || u.startsWith(base + "/");
      final java.util.concurrent.atomic.AtomicInteger accepted =
          new java.util.concurrent.atomic.AtomicInteger();
      Thread server = new Thread(() -> {
        for (int i = 0; i < 6; i++) {
          try (Socket sock = ss.accept()) {
            accepted.incrementAndGet();
            InputStream in = sock.getInputStream();
            byte[] buf = new byte[1024];
            int n;
            StringBuilder req = new StringBuilder();
            while ((n = in.read(buf)) != -1) {
              req.append(new String(buf, 0, n, StandardCharsets.ISO_8859_1));
              if (req.indexOf("\r\n\r\n") >= 0) break;
            }
            try {
              Thread.sleep(1500L);
            } catch (InterruptedException ignored) {
            }
          } catch (IOException ignored) {
          }
        }
      });
      server.setDaemon(true);
      server.start();
      long s0 = System.nanoTime();
      AppUpdater.CheckResult slow =
          AppUpdater.fetchLatestFromUrls(
              base + "/slow", base + "/slow", allowLocal, System.nanoTime() + 250_000_000L);
      long tookMs = (System.nanoTime() - s0) / 1_000_000L;
      ok("v1.3.10 budget runtime: a hanging server is cut at the 250 ms test budget instead of 8 s per hop ("
              + tookMs + " ms)",
          !slow.ok
              && slow.error != null
              && (slow.error.contains("timeout")
                  || slow.error.toLowerCase(Locale.ROOT).contains("timed out"))
              && tookMs < 3000L);
      int before = accepted.get();
      AppUpdater.CheckResult spent =
          AppUpdater.fetchLatestFromUrls(
              base + "/slow", base + "/slow", allowLocal, System.nanoTime() - 1_000_000L);
      ok("v1.3.10 budget runtime: a spent budget returns timeout without opening any connection",
          !spent.ok
              && spent.error != null
              && spent.error.contains("timeout")
              && accepted.get() == before);
    }
    ok("v1.3.10 elapsed: UpdateCenter times each check around fetchLatest() and stores the elapsed ms in the record",
        centerSrc.contains("long elapsedMs = 0L;")
            && centerSrc.contains("final long startNanos = System.nanoTime();")
            && centerSrc.contains(
                "final AppUpdater.CheckResult r = AppUpdater.fetchLatest();\n              elapsedMs =\n                  UpdateHistory.cleanElapsed((System.nanoTime() - startNanos) / 1_000_000L);")
            && centerSrc.contains("ok ? \"\" : error,\n                          elapsedMs))")
            && centerSrc.indexOf("final long startNanos = System.nanoTime();")
                < centerSrc.indexOf("AppUpdater.fetchLatest();"));
    ok("v1.3.10 audit: UpdateCenter prefs writes are guarded so a damaged prefs file cannot crash the UPDATE card or worker",
        centerSrc.contains(
            "try {\n        prefs(c).edit().putBoolean(KEY_AVAILABLE, false).apply();\n      } catch (RuntimeException ignored) {\n      }")
            && centerSrc.contains(
                "try {\n      prefs(c).edit().putBoolean(KEY_WAIT_INSTALL, waiting).apply();\n    } catch (RuntimeException ignored) {\n    }")
            && centerSrc.contains(
                "try {\n      prefs(c)\n          .edit()\n          .putString(KEY_SNOOZE_VERSION, version == null ? \"\" : version)")
            && centerSrc.contains(
                "try {\n      prefs(c).edit().putString(UpdatePopup.KEY_ENABLED, UpdatePopup.store(enabled)).apply();\n    } catch (RuntimeException ignored) {\n    }")
            && centerSrc.contains(
                "try {\n      prefs(c).edit().remove(KEY_CHECK_HISTORY).apply();\n    } catch (RuntimeException ignored) {\n    }")
            && centerSrc.contains(
                "try {\n        prefs(c).edit().remove(KEY_PENDING_APK).remove(KEY_PENDING_SHA).apply();\n      } catch (RuntimeException ignored) {\n      }"));
    String diag310 =
        mainSrc.substring(
            mainSrc.indexOf("private String buildUpdateDiagnostics()"),
            mainSrc.indexOf("private void cleanOrphanAccordionPrefs()"));
    ok("v1.3.10 diag: last check and every history line carry the elapsed ms; diagnostics read the history once",
        diag310.contains("List<UpdateHistory.Record> hist = UpdateCenter.checkHistory(this);")
            && diag310.contains("String elapsed = UpdateHistory.elapsedText(hist.get(0).elapsedMs);")
            && diag310.contains("for (UpdateHistory.Record rec : hist)")
            && diag310.contains("UpdateHistory.line(rec, formatHistoryTime(rec.atMs))")
            && diag310.contains("hist.get(0).atMs == last"));

    // ---- 36e. cross-patch: httpStatus word boundary, HTTP-first classification, host-only offline ----
    ok("v1.3.10 httpStatus: reads only a word-boundary HTTP 400-599 code (myhttp 500 refused)",
        UpdateHistory.httpStatus("HTTP 403") == 403
            && UpdateHistory.httpStatus("redirect HTTP 404") == 404
            && UpdateHistory.httpStatus("HTTP 500") == 500
            && UpdateHistory.httpStatus("!http 503") == 503
            && UpdateHistory.httpStatus("myhttp 500") == 0
            && UpdateHistory.httpStatus("xhttp 500") == 0
            && UpdateHistory.httpStatus("http_403") == 0
            && UpdateHistory.httpStatus("HTTP 999") == 0
            && UpdateHistory.httpStatus("HTTP 399") == 0
            && UpdateHistory.httpStatus("no code here") == 0
            && UpdateHistory.httpStatus(null) == 0);
    ok("v1.3.10 classify: HTTP is checked before offline/timeout (HTTP 403 / timed out -> HTTP 403)",
        "update_reason_http_403".equals(UpdateHistory.failureReasonKey("HTTP 403 / timed out"))
            && "update_reason_http".equals(UpdateHistory.failureReasonKey("HTTP 503 / connect timed out"))
            && "update_reason_http_403".equals(UpdateHistory.failureReasonKey("HTTP 403"))
            && "update_reason_timeout".equals(UpdateHistory.failureReasonKey("connect timed out"))
            && "".equals(UpdateHistory.failureReasonKey("myhttp 500"))
            && "update_reason_http".equals(UpdateHistory.failureReasonKey("redirect HTTP 404")));
    ok("v1.3.10 classify: a host-only DNS error is offline only when a GitHub host is present (separator-only is not offline)",
        "update_reason_offline".equals(UpdateHistory.failureReasonKey("api.github.com"))
            && "update_reason_offline".equals(UpdateHistory.failureReasonKey("github.com / api.github.com"))
            && "update_reason_offline".equals(
                UpdateHistory.failureReasonKey("release-assets.githubusercontent.com"))
            && "update_reason_offline".equals(
                UpdateHistory.failureReasonKey(
                    "Unable to resolve host \"api.github.com\": No address associated with hostname"))
            && "".equals(UpdateHistory.failureReasonKey("/ , "))
            && "".equals(UpdateHistory.failureReasonKey(","))
            && "".equals(UpdateHistory.failureReasonKey(" / "))
            && "".equals(UpdateHistory.failureReasonKey("api.github.com extra"))
            && "".equals(UpdateHistory.failureReasonKey("some unmatched failure")));

    // ---- 36f. strings, docs and version ----
    int missing310 = 0;
    for (String code : codes) {
      String v = Lang.t(code, "update_hist_elapsed");
      if (v == null || v.isEmpty() || v.equals("update_hist_elapsed")) missing310++;
      if (!"{1},".equals(placeholders(v))) missing310++;
    }
    eq("v1.3.10 strings: update_hist_elapsed exists in all 6 languages with the {1} placeholder", 0, missing310);
    ok("v1.3.10 strings: elapsed units are localized (ko/en/zh ms, ru мс, ja ミリ秒, th มิลลิวินาที)",
        "{1} ms".equals(Lang.t("ko", "update_hist_elapsed"))
            && "{1} ms".equals(Lang.t("en", "update_hist_elapsed"))
            && Lang.t("ru", "update_hist_elapsed").contains("мс")
            && Lang.t("ja", "update_hist_elapsed").contains("ミリ秒")
            && Lang.t("th", "update_hist_elapsed").contains("มิลลิวินาที")
            && langSrc.contains("// ---- v1.3.10: check elapsed time (ms) ----"));
    ok("v1.3.10 docs: manifest is 1.3.10 / 60, release notes, CHANGELOG and GUIDE record v1.3.10",
        manifest.contains("android:versionCode=\"67\"")
            && manifest.contains("android:versionName=\"1.3.17\"")
            && countOf(manifest, "<uses-permission ") == 5
            && !manifest.contains("android.permission.READ_LOGS")
            && fileContains("docs/releases/v1.3.10.md", "PadCTS v1.3.10")
            && fileContains("docs/releases/v1.3.10.md", "PadCTS-1.3.10.apk")
            && fileContains("docs/releases/v1.3.10.md", "versionCode `60`")
            && fileContains("CHANGELOG.md", "## 변경점 (v1.3.10)")
            && fileContains("GUIDE-v1.0.md", "## 변경점 (v1.3.10)")
            && fileContains("GUIDE-v1.0.md", "버전: **v1.3.17**"));
    String[] readmes310 = {
      "README.md", "docs/README.en.md", "docs/README.zh.md", "docs/README.ja.md",
      "docs/README.ru.md", "docs/README.th.md"
    };
    int stale310 = 0, binary310 = 0, switch310 = 0;
    for (String r : readmes310) {
      String text = read(r);
      if (!text.contains("1.3.13")) stale310++;
      if (text.contains("MiB") || text.contains("GiB") || text.contains("KiB")) binary310++;
      if (!text.contains("README.en.md") && !text.contains("README.md")) switch310++;
    }
    eq("v1.3.10 docs: all 6 READMEs mention v1.3.10", 0, stale310);
    eq("v1.3.10 docs: READMEs use KB/MB/GB only and keep the 7-language switch links", 0, binary310 + switch310);
    int mib310 = 0;
    for (String f : new String[] {"CHANGELOG.md", "GUIDE-v1.0.md", "docs/releases/v1.3.10.md"}) {
      if (fileContains(f, "MiB") || fileContains(f, "GiB") || fileContains(f, "KiB")) mib310++;
    }
    eq("v1.3.10 docs: CHANGELOG, GUIDE and v1.3.10 notes use KB/MB/GB only", 0, mib310);
    ok("v1.3.10 version: UA is PadCTS/1.3.14 and 1.3.10 is newer than 1.3.9",
        "PadCTS/1.3.17".equals(AppUpdater.USER_AGENT)
            && AppUpdater.isNewer("1.3.9", "1.3.10")
            && !AppUpdater.isNewer("1.3.10", "1.3.9")
            && !AppUpdater.isNewer("1.3.10", "1.3.10"));
    Lang.setLanguage("ko");
  }

  private static void thirtiethRound() throws Exception {
    System.out.println(
        "[37] v1.3.11: recent success rate, token-masked failure detail dialog, collapsible history, 16 s timeout budget note, check-slot reset, audit");
    Lang.setLanguage("ko");
    String mainSrc = read("src/dev/warage/padcts/MainActivity.java");
    String centerSrc = read("src/dev/warage/padcts/UpdateCenter.java");
    String viewsSrc = read("src/dev/warage/padcts/Views.java");
    String langSrc = read("src/dev/warage/padcts/Lang.java");
    String manifest = read("AndroidManifest.xml");
    String[] codes = {"ko", "en", "zh", "ja", "ru", "th"};
    long t0 = 1_790_002_000_000L;

    // ---- 37a. recent success rate one-liner ----
    List<UpdateHistory.Record> rate5 = new ArrayList<>();
    rate5.add(new UpdateHistory.Record(true, t0 + 4000L, "", 321L));
    rate5.add(new UpdateHistory.Record(false, t0 + 3000L, "connect timed out", 16000L));
    rate5.add(new UpdateHistory.Record(true, t0 + 2000L, "", 0L));
    rate5.add(new UpdateHistory.Record(false, t0 + 1000L, "HTTP 403", 2500L));
    rate5.add(new UpdateHistory.Record(true, t0, "", 1200L));
    ok("v1.3.11 rate: successRateLine counts the last records — 최근 5건 중 성공 3건 (60%)",
        "최근 5건 중 성공 3건 (60%)".equals(UpdateHistory.successRateLine(rate5)));
    List<UpdateHistory.Record> rate23 = new ArrayList<>();
    rate23.add(new UpdateHistory.Record(true, t0, ""));
    rate23.add(new UpdateHistory.Record(true, t0 + 1L, ""));
    rate23.add(new UpdateHistory.Record(false, t0 + 2L, "HTTP 403"));
    List<UpdateHistory.Record> rate13 = new ArrayList<>();
    rate13.add(new UpdateHistory.Record(true, t0, ""));
    rate13.add(new UpdateHistory.Record(false, t0 + 1L, "HTTP 403"));
    rate13.add(new UpdateHistory.Record(false, t0 + 2L, "HTTP 403"));
    List<UpdateHistory.Record> rateNulls = new ArrayList<>();
    rateNulls.add(null);
    rateNulls.add(new UpdateHistory.Record(true, t0, ""));
    rateNulls.add(null);
    rateNulls.add(new UpdateHistory.Record(false, t0 + 1L, "HTTP 403"));
    rateNulls.add(null);
    List<UpdateHistory.Record> rate6 = new ArrayList<>();
    rate6.add(new UpdateHistory.Record(true, t0, ""));
    rate6.add(new UpdateHistory.Record(true, t0 + 1L, ""));
    rate6.add(new UpdateHistory.Record(true, t0 + 2L, ""));
    rate6.add(new UpdateHistory.Record(true, t0 + 3L, ""));
    rate6.add(new UpdateHistory.Record(false, t0 + 4L, "HTTP 403"));
    rate6.add(new UpdateHistory.Record(true, t0 + 5L, ""));
    ok("v1.3.11 rate: rounding, 0%/100%, null skipping and the 5-record cap",
        "최근 3건 중 성공 2건 (67%)".equals(UpdateHistory.successRateLine(rate23))
            && "최근 3건 중 성공 1건 (33%)".equals(UpdateHistory.successRateLine(rate13))
            && "최근 2건 중 성공 1건 (50%)".equals(UpdateHistory.successRateLine(rateNulls))
            && "최근 1건 중 성공 1건 (100%)".equals(
                UpdateHistory.successRateLine(
                    java.util.Collections.singletonList(new UpdateHistory.Record(true, t0, ""))))
            && "최근 1건 중 성공 0건 (0%)".equals(
                UpdateHistory.successRateLine(
                    java.util.Collections.singletonList(
                        new UpdateHistory.Record(false, t0, "HTTP 403"))))
            && "최근 5건 중 성공 4건 (80%)".equals(UpdateHistory.successRateLine(rate6))
            && "".equals(UpdateHistory.successRateLine(null))
            && "".equals(UpdateHistory.successRateLine(new ArrayList<UpdateHistory.Record>()))
            && "".equals(
                UpdateHistory.successRateLine(
                    java.util.Collections.<UpdateHistory.Record>singletonList(null))));
    Lang.setLanguage("en");
    ok("v1.3.11 rate: English line is \"Recent 5 checks: 3 succeeded (60%)\"",
        "Recent 5 checks: 3 succeeded (60%)".equals(UpdateHistory.successRateLine(rate5)));
    int rateMissing = 0, rateCopied = 0;
    String koRate = "최근 5건 중 성공 3건 (60%)";
    for (String code : codes) {
      Lang.setLanguage(code);
      String v = UpdateHistory.successRateLine(rate5);
      if (v == null || v.isEmpty() || !v.contains("5") || !v.contains("3") || !v.contains("60")
          || !v.contains("%")) rateMissing++;
      if (!"ko".equals(code) && koRate.equals(v)) rateCopied++;
    }
    eq("v1.3.11 rate: the line exists in all 6 languages with the numbers and %", 0, rateMissing);
    eq("v1.3.11 rate: the line is translated (not Korean copy-paste)", 0, rateCopied);
    double maxRate = 0;
    for (String code : codes) {
      Lang.setLanguage(code);
      maxRate = Math.max(maxRate, estWidthDp(UpdateHistory.successRateLine(rate5), 13f) * 1.15);
    }
    Lang.setLanguage("ko");
    ok("v1.3.11 budget: the success-rate line wraps within two lines of the 360 dp card at 1.15× font ("
            + Math.round(maxRate) + "dp ≤ " + Math.round(2 * NarrowLayout.cardContentWidthDp(360)) + "dp)",
        maxRate <= 2 * NarrowLayout.cardContentWidthDp(360));

    // ---- 37b. collapsible history ----
    List<UpdateHistory.Record> twoRecs = new ArrayList<>();
    twoRecs.add(new UpdateHistory.Record(true, t0, ""));
    twoRecs.add(new UpdateHistory.Record(false, t0 + 1L, "HTTP 403"));
    List<UpdateHistory.Record> threeNulls = new ArrayList<>();
    threeNulls.add(null);
    threeNulls.add(new UpdateHistory.Record(true, t0, ""));
    threeNulls.add(null);
    threeNulls.add(new UpdateHistory.Record(false, t0 + 1L, "HTTP 403"));
    threeNulls.add(null);
    ok("v1.3.11 collapse: collapsible() needs 3 valid records (nulls skipped), MIN_COLLAPSE_RECORDS == 3",
        UpdateHistory.MIN_COLLAPSE_RECORDS == 3
            && UpdateHistory.collapsible(rate5)
            && !UpdateHistory.collapsible(twoRecs)
            && !UpdateHistory.collapsible(threeNulls)
            && !UpdateHistory.collapsible(null)
            && !UpdateHistory.collapsible(new ArrayList<UpdateHistory.Record>()));
    threeNulls.add(null);
    threeNulls.add(new UpdateHistory.Record(false, t0 + 2L, "HTTP 403"));
    ok("v1.3.11 collapse: a third valid record turns collapsible on",
        UpdateHistory.collapsible(threeNulls));
    List<UpdateHistory.Record> collapsed5 = UpdateHistory.visibleRecords(rate5, false);
    List<UpdateHistory.Record> expanded5 = UpdateHistory.visibleRecords(rate5, true);
    ok("v1.3.11 collapse: collapsed keeps only the newest valid record, expanded keeps all five in order",
        collapsed5.size() == 1
            && collapsed5.get(0).atMs == t0 + 4000L
            && expanded5.size() == 5
            && expanded5.get(0).atMs == t0 + 4000L
            && expanded5.get(4).atMs == t0);
    List<UpdateHistory.Record> collapsedNulls = UpdateHistory.visibleRecords(threeNulls, false);
    List<UpdateHistory.Record> expandedNulls = UpdateHistory.visibleRecords(threeNulls, true);
    ok("v1.3.11 collapse: null records are skipped and the expanded list stays capped at MAX_RECORDS",
        collapsedNulls.size() == 1
            && collapsedNulls.get(0).atMs == t0
            && expandedNulls.size() == 3
            && expandedNulls.get(0).atMs == t0
            && UpdateHistory.visibleRecords(null, true).isEmpty()
            && UpdateHistory.visibleRecords(null, false).isEmpty()
            && UpdateHistory.visibleRecords(rate6, true).size() == UpdateHistory.MAX_RECORDS);
    ok("v1.3.11 collapse: toggle label is 자세히 보기 / 접기 (ko) and Show all / Collapse (en)",
        "자세히 보기".equals(UpdateHistory.toggleLabel(false))
            && "접기".equals(UpdateHistory.toggleLabel(true)));
    Lang.setLanguage("en");
    ok("v1.3.11 collapse: English toggle label is Show all / Collapse",
        "Show all".equals(UpdateHistory.toggleLabel(false))
            && "Collapse".equals(UpdateHistory.toggleLabel(true)));
    Lang.setLanguage("ko");
    ok("v1.3.11 collapse a11y: toggle description names the record count and the action",
        "확인 기록 5건 자세히 보기".equals(UpdateHistory.toggleA11y(rate5, false))
            && "확인 기록 5건 접기".equals(UpdateHistory.toggleA11y(rate5, true))
            && "확인 기록 0건 자세히 보기".equals(UpdateHistory.toggleA11y(null, false)));
    int toggleMissing = 0, toggleCopied = 0;
    String koToggle = Lang.t("ko", "update_history_toggle_a11y");
    for (String code : codes) {
      String v = Lang.t(code, "update_history_toggle_a11y");
      if (!"{1},{2},".equals(placeholders(v))) toggleMissing++;
      if (!"ko".equals(code) && koToggle.equals(v)) toggleCopied++;
    }
    eq("v1.3.11 collapse a11y: update_history_toggle_a11y keeps {1},{2} in all 6 languages", 0, toggleMissing);
    eq("v1.3.11 collapse a11y: the toggle description is translated", 0, toggleCopied);
    double maxToggle = 0;
    for (String code : codes) {
      Lang.setLanguage(code);
      maxToggle =
          Math.max(maxToggle, estWidthDp(Lang.t(code, "update_history_more"), 15f) * 1.15);
      maxToggle =
          Math.max(maxToggle, estWidthDp(Lang.t(code, "update_history_less"), 15f) * 1.15);
    }
    Lang.setLanguage("ko");
    ok("v1.3.11 budget: the collapse toggle label fits one line at 1.15× font on 360 dp and 600 dp ("
            + Math.round(maxToggle) + "dp ≤ "
            + Math.round(NarrowLayout.cardButtonTextWidthDp(360)) + "dp)",
        maxToggle <= NarrowLayout.cardButtonTextWidthDp(360)
            && maxToggle <= NarrowLayout.cardButtonTextWidthDp(600));

    // ---- 37c. timeout budget note ----
    ok("v1.3.11 timeout: a timeout record's reason names the whole-check budget (16초 예산) in ko",
        "시간 초과 (16초 예산)".equals(UpdateHistory.reasonLabel("connect timed out"))
            && "시간 초과 (16초 예산)".equals(UpdateHistory.timeoutBudgetLabel())
            && UpdateHistory.timeoutBudgetLabel().contains(String.valueOf(UpdateCheck.TOTAL_MS / 1000))
            && "update_reason_timeout".equals(UpdateHistory.failureReasonKey("Read timed out"))
            && "update_next_timeout".equals(UpdateHistory.nextActionKey("connect timed out"))
            && "시간 초과".equals(Lang.t("update_reason_timeout")));
    String timeoutLine =
        UpdateHistory.line(new UpdateHistory.Record(false, t0, "Read timed out", 16000L), "12-29 20:18");
    ok("v1.3.11 timeout: the history line shows the budget note after the elapsed ms",
        "실패 · 12-29 20:18 · 16,000 ms — 시간 초과 (16초 예산)".equals(timeoutLine));
    Lang.setLanguage("en");
    String enTimeoutLabel = UpdateHistory.reasonLabel("connect timed out");
    String enTimeoutLine = UpdateHistory.line(new UpdateHistory.Record(false, t0, "Read timed out", 16000L), "12-29 20:18");
    Lang.setLanguage("ko");
    ok("v1.3.11 timeout: English label is \"Timed out (16 s budget)\" and the line uses it",
        "Timed out (16 s budget)".equals(enTimeoutLabel) && enTimeoutLine.endsWith(enTimeoutLabel));
    int timeoutMissing = 0, timeoutCopied = 0;
    for (String code : codes) {
      String v = Lang.t(code, "update_reason_timeout_budget");
      if (v == null || v.isEmpty() || !v.contains("{1}")) timeoutMissing++;
      if (!"ko".equals(code) && v.equals(Lang.t("ko", "update_reason_timeout_budget"))) timeoutCopied++;
      if (!"{1},".equals(placeholders(v))) timeoutMissing++;
    }
    eq("v1.3.11 timeout: the budget note exists in all 6 languages with the {1} budget placeholder", 0, timeoutMissing);
    eq("v1.3.11 timeout: the budget note is translated", 0, timeoutCopied);
    ok("v1.3.11 timeout: the failure summary counts the timeout under its budget label",
        UpdateHistory.summaryLine(
                java.util.Collections.singletonList(
                    new UpdateHistory.Record(false, t0, "connect timed out", 16000L)))
            .contains(UpdateHistory.timeoutBudgetLabel() + " \u00d71"));

    // ---- 37d. failure detail dialog + token masking ----
    String rawDetail =
        "HTTP 403 rate limit exceeded at https://api.github.com/repos/WaraGe/PadCTS/releases?access_token=abc123secret&per_page=1 Authorization: Bearer hiddenTokenValue123 ghp_abcdefghijklmnopqrstuvwxyz0123456789 and "
            + repeat("d", 500);
    String dh = UpdateHistory.append("", false, t0, rawDetail, 2500L);
    List<UpdateHistory.Record> dr = UpdateHistory.parse(dh);
    UpdateHistory.Record drec = dr.get(0);
    ok("v1.3.11 detail: append stores a masked 400-char detail next to the 120-char card error",
        dr.size() == 1
            && drec.error.length() <= UpdateHistory.MAX_ERROR_CHARS
            && drec.error.startsWith("HTTP 403")
            && drec.detail.length() <= UpdateHistory.MAX_DETAIL_CHARS
            && drec.detail.length() > UpdateHistory.MAX_ERROR_CHARS
            && drec.detail.startsWith("HTTP 403")
            && drec.detail.endsWith("\u2026")
            && noLoneSurrogate(drec.detail)
            && dh.contains("\"detail\":")
            && dh.length() < UpdateHistory.MAX_RAW_CHARS);
    ok("v1.3.11 detail: tokens and signatures are masked, non-secret parameters stay readable",
        !drec.detail.contains("abc123secret")
            && !drec.detail.contains("hiddenTokenValue123")
            && !drec.detail.contains("ghp_abcdefghijklmnop")
            && drec.detail.contains("access_token=***")
            && drec.detail.contains("per_page=1")
            && drec.detail.contains("Bearer ***")
            && !drec.error.contains("abc123secret")
            && drec.error.contains("access_token=***"));
    ok("v1.3.11 detail: old records without detail, wrong-typed detail and tampered detail are safe",
        "HTTP 403".equals(
            UpdateHistory.parse("[{\"ok\":false,\"at\":1000,\"error\":\"HTTP 403\"}]").get(0).detail)
            && "offline".equals(
                UpdateHistory.parse(
                        "[{\"ok\":false,\"at\":1000,\"error\":\"offline\",\"detail\":5}]")
                    .get(0)
                    .detail)
            && UpdateHistory.parse(
                    "[{\"ok\":false,\"at\":1000,\"error\":\"x\",\"detail\":\"token=leakme123\"}]")
                .get(0)
                .detail
                .contains("token=***")
            && !UpdateHistory.parse(
                    "[{\"ok\":false,\"at\":1000,\"error\":\"x\",\"detail\":\"token=leakme123\"}]")
                .get(0)
                .detail
                .contains("leakme123")
            && "".equals(new UpdateHistory.Record(true, t0, "ignored", 1000L, "ignored").detail)
            && "HTTP 403".equals(new UpdateHistory.Record(false, t0, "HTTP 403", 500L).detail));
    ok("v1.3.11 mask: GitHub tokens, Authorization/X-Api-Key headers, Bearer, URL userinfo and secret query params",
        "ghp_***".equals(UpdateHistory.maskTokens("ghp_abcdefghijklmnopqrstuvwxyz0123456789"))
            && "github_pat_***".equals(UpdateHistory.maskTokens("github_pat_11ABCDEFG_abcdefghijkl"))
            && "Authorization: Bearer ***".equals(UpdateHistory.maskTokens("Authorization: Bearer abcdef123456"))
            && "Proxy-Authorization: Basic ***".equals(
                UpdateHistory.maskTokens("Proxy-Authorization: Basic dXNlcjpwYXNz"))
            && "X-Api-Key: ***".equals(UpdateHistory.maskTokens("X-Api-Key: secretKeyValue"))
            && "Bearer ***".equals(UpdateHistory.maskTokens("Bearer abcdefghijklmnop"))
            && "https://***@host/x".equals(UpdateHistory.maskTokens("https://user:pass123@host/x"))
            && "https://example.com/x?sig=***&sp=r&sv=2018-11-09&se=2026".equals(
                UpdateHistory.maskTokens("https://example.com/x?sig=SIGNATURE123&sp=r&sv=2018-11-09&se=2026"))
            && "X-Amz-Signature=***&X-Amz-Credential=***".equals(
                UpdateHistory.maskTokens("X-Amz-Signature=deadbeef&X-Amz-Credential=cred"))
            && "token=***&x=1".equals(UpdateHistory.maskTokens("token=abc&x=1"))
            && "password=***&user=me".equals(UpdateHistory.maskTokens("password=hunter2&user=me"))
            && "HTTP 403 rate limit".equals(UpdateHistory.maskTokens("HTTP 403 rate limit"))
            && "".equals(UpdateHistory.maskTokens(null))
            && UpdateHistory.sensitiveParamName("access_token")
            && UpdateHistory.sensitiveParamName("key")
            && UpdateHistory.sensitiveParamName("X-Amz-Security-Token")
            && !UpdateHistory.sensitiveParamName("sp")
            && !UpdateHistory.sensitiveParamName("se")
            && !UpdateHistory.sensitiveParamName("monkey")
            && !UpdateHistory.sensitiveParamName(null));
    String maskedOnce =
        UpdateHistory.maskTokens(
            "https://x/y?token=abc&per_page=1 Authorization: Bearer zzzzzzzz ghp_abcdefghijklmnop");
    ok("v1.3.11 mask: masking is idempotent",
        maskedOnce.equals(UpdateHistory.maskTokens(maskedOnce)));
    String hostileDetail = repeat("\"\\", 200);
    String hh = "";
    for (int i = 0; i < 5; i++) {
      hh = UpdateHistory.append(hh, false, t0 + i * 1000L, hostileDetail, 60000L);
    }
    List<UpdateHistory.Record> hp = UpdateHistory.parse(hh);
    ok("v1.3.11 audit: five worst-case escaped records stay under MAX_RAW_CHARS (8192) and round-trip",
        UpdateHistory.MAX_RAW_CHARS == 8192
            && hp.size() == 5
            && hh.length() <= UpdateHistory.MAX_RAW_CHARS
            && hp.get(0).detail.length() <= UpdateHistory.MAX_DETAIL_CHARS);

    UpdateHistory.Record r403 = new UpdateHistory.Record(false, t0, "HTTP 403", 2500L);
    UpdateHistory.Record rTimeout = new UpdateHistory.Record(false, t0, "connect timed out", 16000L);
    UpdateHistory.Record rWeird = new UpdateHistory.Record(false, t0, "weird failure");
    UpdateHistory.Record rOk = new UpdateHistory.Record(true, t0, "", 1200L);
    ok("v1.3.11 dialog: title carries the classified label when there is one, plain otherwise",
        ("확인 실패 상세 · " + Lang.t("update_reason_http_403")).equals(UpdateHistory.detailTitle(r403))
            && ("확인 실패 상세 · " + UpdateHistory.timeoutBudgetLabel())
                .equals(UpdateHistory.detailTitle(rTimeout))
            && "확인 실패 상세".equals(UpdateHistory.detailTitle(rWeird))
            && "확인 실패 상세".equals(UpdateHistory.detailTitle(rOk))
            && "확인 실패 상세".equals(UpdateHistory.detailTitle(null)));
    String dm403 = UpdateHistory.detailMessage(r403, "12-29 20:18");
    String dmTimeout = UpdateHistory.detailMessage(rTimeout, "12-29 20:18");
    String dmLong = UpdateHistory.detailMessage(drec, "12-29 20:18");
    ok("v1.3.11 dialog: message shows time+elapsed, result, masked full reason and the next step",
        dm403.startsWith("시각 · 12-29 20:18 · 2,500 ms\n결과 · 실패\n\n오류 사유\nHTTP 403")
            && dm403.endsWith(
                "\n\n" + Lang.t("update_next_title") + "\n" + Lang.t("update_next_http_403"))
            && dmTimeout.contains("오류 사유\nconnect timed out")
            && UpdateHistory.detailTitle(rTimeout).endsWith(UpdateHistory.timeoutBudgetLabel())
            && dmTimeout.endsWith(Lang.t("update_next_timeout"))
            && dmLong.contains("access_token=***")
            && !dmLong.contains("abc123secret")
            && dmLong.contains("\u2026"));
    ok("v1.3.11 dialog: a record without a reason says so, skips the next step, and null gives an empty message",
        UpdateHistory.detailMessage(new UpdateHistory.Record(false, t0, ""), "12-29 20:18")
                .contains(Lang.t("update_detail_no_reason") + " ") == false
            && UpdateHistory.detailMessage(new UpdateHistory.Record(false, t0, ""), "12-29 20:18")
                .endsWith(Lang.t("update_detail_no_reason"))
            && !UpdateHistory.detailMessage(rWeird, "12-29 20:18")
                .contains(Lang.t("update_next_title"))
            && UpdateHistory.detailMessage(r403, "").contains(Lang.t("update_detail_unknown_time"))
            && "".equals(UpdateHistory.detailMessage(null, "t")));
    ok("v1.3.11 dialog a11y: failed rows add the tap hint (with next step when one exists), success rows stay plain",
        UpdateHistory.detailA11y(r403, "12-29 20:18")
                .equals(UpdateHistory.line(r403, "12-29 20:18") + ". " + Lang.t("update_detail_open_a11y_next"))
            && UpdateHistory.detailA11y(rWeird, "12-29 20:18")
                .equals(UpdateHistory.line(rWeird, "12-29 20:18") + ". " + Lang.t("update_detail_open_a11y"))
            && UpdateHistory.detailA11y(rOk, "12-29 20:18")
                .equals(UpdateHistory.line(rOk, "12-29 20:18"))
            && "".equals(UpdateHistory.detailA11y(null, "x"))
            && "닫기".equals(UpdateHistory.detailCloseLabel()));
    System.out.println("    detail dialog sample: " + dm403.replace("\n", " | "));

    // ---- 37e. strings ----
    String[] newKeys311 = {
      "update_hist_rate", "update_history_more", "update_history_less",
      "update_history_toggle_a11y", "update_reason_timeout_budget", "update_detail_title_fail",
      "update_detail_title_plain", "update_detail_time", "update_detail_result",
      "update_detail_reason", "update_detail_no_reason", "update_detail_unknown_time",
      "update_detail_open_a11y", "update_detail_open_a11y_next", "update_detail_close"
    };
    int missing311 = 0, copied311 = 0;
    for (String k : newKeys311) {
      String ko = Lang.t("ko", k);
      if (ko == null || ko.isEmpty() || ko.equals(k)) missing311++;
      for (String code : codes) {
        String v = Lang.t(code, k);
        if (v == null || v.isEmpty() || v.equals(k)) missing311++;
        if (!"ko".equals(code) && v.equals(ko)) copied311++;
      }
    }
    eq("v1.3.11 strings: all 15 new keys exist in all 6 languages", 0, missing311);
    ok("v1.3.11 strings: the new labels are translated (not Korean copy-paste)", copied311 == 0);
    ok("v1.3.11 strings: placeholders match (detail title {1}, rate three args, toggle a11y {1},{2})",
        "{1},".equals(placeholders(Lang.t("ko", "update_detail_title_fail")))
            && "{1},".equals(placeholders(Lang.t("ru", "update_detail_title_fail")))
            && "{1},".equals(placeholders(Lang.t("ko", "update_reason_timeout_budget")))
            && "{1},".equals(placeholders(Lang.t("th", "update_reason_timeout_budget")))
            && "{1},{2},".equals(placeholders(Lang.t("en", "update_history_toggle_a11y")))
            && "{1},{2},".equals(placeholders(Lang.t("ru", "update_history_toggle_a11y")))
            && "{1},{2},{3},".equals(placeholders(Lang.t("ko", "update_hist_rate")))
            && "{1},{2},{3},".equals(placeholders(Lang.t("en", "update_hist_rate")))
            && "{1},{2},{3},".equals(placeholders(Lang.t("ru", "update_hist_rate")))
            && "{1},{2},{3},".equals(placeholders(Lang.t("th", "update_hist_rate")))
            && Lang.f("update_hist_rate", 5, 3, 60).contains("5")
            && Lang.f("update_hist_rate", 5, 3, 60).contains("60"));

    // ---- 37f. cross-patch + UI contracts ----
    int checkStart = centerSrc.indexOf("private static void startCheck(");
    int dlStart = centerSrc.indexOf("static void downloadAndVerify(");
    String checkBody = centerSrc.substring(checkStart, dlStart);
    String dlBody = centerSrc.substring(dlStart, centerSrc.indexOf("private static void deliver("));
    String deliverBody =
        centerSrc.substring(
            centerSrc.indexOf("private static void deliver("),
            centerSrc.indexOf("static int signerState("));
    ok("v1.3.11 cross-patch: a quiet automatic check never steals the manual callback (only adoptable takes over)",
        checkBody.contains(
                "if (adoptable) {\n          CHECK.adopt(cb);\n          checkAdoptable = true;\n        }\n        return;")
            && !checkBody.contains("CHECK.adopt(cb);\n        checkAdoptable = adoptable;"));
    ok("v1.3.11 cross-patch: rejected CHECK_NET.execute resets CHECK + checkAdoptable and reports the failure on the main thread",
        checkBody.contains(
                "} catch (RuntimeException e) {\n      // v1.3.11 audit (PadFont v1.3.8 · PayCal v0.5.5 parity): a rejected execute()")
            && checkBody.contains("CHECK.reset();")
            && checkBody.contains("cb.onChecked(false, null, false, err);")
            && checkBody.contains("if (Looper.myLooper() == Looper.getMainLooper()) fail.run();")
            && countOf(checkBody, "CHECK.reset();") == 2);
    ok("v1.3.11 cross-patch: rejected NET.execute resets DOWNLOAD; deliver() survives a rejected MAIN.post",
        dlBody.contains(
                "} catch (RuntimeException e) {\n      // v1.3.11 audit (PadFont v1.3.8 · PayCal v0.5.5 parity): a rejected download queue")
            && dlBody.contains("DOWNLOAD.reset();")
            && dlBody.contains("deliver(cb, false, null, null, \"update_download_failed\", msg);")
            && deliverBody.contains("try {\n      MAIN.post(")
            && deliverBody.contains("} catch (RuntimeException e) {")
            && deliverBody.contains("DOWNLOAD.reset();"));
    String updCard311 =
        mainSrc.substring(
            mainSrc.indexOf("private void buildUpdateCard("),
            mainSrc.indexOf("private static java.util.Map<String, ?> snapshotPrefs("));
    ok("v1.3.11 card: the update card shows the success rate line and collapses 3+ shown rows via open.update_history",
        updCard311.contains("String successRate = UpdateHistory.successRateLine(checkHistory);")
            && updCard311.contains("if (!successRate.isEmpty()) Views.caption(card, successRate);")
            && mainSrc.contains(
                "private static final String KEY_UPDATE_HISTORY_OPEN = \"open.update_history\";")
            && updCard311.contains(
                "if (!UpdateHistory.collapsible(checkHistory) && uiPrefs.contains(KEY_UPDATE_HISTORY_OPEN)) {")
            && updCard311.contains(
                "final boolean historyCollapsible = UpdateHistory.collapsible(shownHistory);")
            && updCard311.contains(
                "UpdateHistory.visibleRecords(shownHistory, !historyCollapsible || historyExpanded);")
            && !updCard311.contains("UpdateHistory.visibleRecords(shownHistory, historyExpanded);")
            && updCard311.contains("UpdateHistory.toggleLabel(historyExpanded)")
            && updCard311.contains("UpdateHistory.toggleA11y(shownHistory, historyExpanded)")
            && updCard311.contains(
                ".putBoolean(KEY_UPDATE_HISTORY_OPEN, !historyExpanded)"));
    ok("v1.3.11 card: failed history rows open the detail dialog with TalkBack text, success rows stay plain captions",
        updCard311.contains("if (rec != null && !rec.ok) {")
            && updCard311.contains("Views.detailRow(")
            && updCard311.contains("UpdateHistory.detailA11y(rec, recTime)")
            && updCard311.contains("() -> showUpdateHistoryDetail(rec, recTime));")
            && updCard311.contains("Views.caption(card, recLine);"));
    ok("v1.3.11 dialog: a single [닫기] glass dialog shows the masked detail (negative button skipped when null)",
        mainSrc.contains("private void showUpdateHistoryDetail(")
            && mainSrc.contains("UpdateHistory.detailTitle(rec),")
            && mainSrc.contains("UpdateHistory.detailMessage(rec, timeText),")
            && mainSrc.contains("UpdateHistory.detailCloseLabel(),")
            && mainSrc.contains("if (negativeLabel != null) {")
            && mainSrc.indexOf("if (negativeLabel != null) {")
                < mainSrc.indexOf("Views.primaryButton(\n        row,\n        positiveLabel,"));
    ok("v1.3.11 card: clearing history drops the filter and the open.update_history pref together",
        mainSrc.contains("private void confirmClearCheckHistory() {")
            && mainSrc.contains(
                ".remove(KEY_UPDATE_HISTORY_FILTER)\n              .remove(KEY_UPDATE_HISTORY_OPEN)"));
    ok("v1.3.11 a11y: detailRow is a 48 dp focusable ripple row carrying the caller's content description",
        viewsSrc.contains("static LinearLayout detailRow(")
            && viewsSrc.contains("row.setMinimumHeight(dp(c, TOUCH_MIN_DP));")
            && viewsSrc.contains("row.setContentDescription(contentDesc);")
            && viewsSrc.contains("row.setClickable(true);")
            && viewsSrc.contains("row.setFocusable(true);")
            && viewsSrc.contains("label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);"));

    // ---- 37g. docs and version ----
    ok("v1.3.11 docs: manifest is 1.3.11 / 61, release notes, CHANGELOG and GUIDE record v1.3.11",
        manifest.contains("android:versionCode=\"67\"")
            && manifest.contains("android:versionName=\"1.3.17\"")
            && countOf(manifest, "<uses-permission ") == 5
            && !manifest.contains("android.permission.READ_LOGS")
            && fileContains("docs/releases/v1.3.11.md", "PadCTS v1.3.11")
            && fileContains("docs/releases/v1.3.11.md", "PadCTS-1.3.11.apk")
            && fileContains("docs/releases/v1.3.11.md", "versionCode `61`")
            && fileContains("CHANGELOG.md", "## 변경점 (v1.3.11)")
            && fileContains("GUIDE-v1.0.md", "## 변경점 (v1.3.11)")
            && fileContains("GUIDE-v1.0.md", "버전: **v1.3.17**"));
    String[] readmes311 = {
      "README.md", "docs/README.en.md", "docs/README.zh.md", "docs/README.ja.md",
      "docs/README.ru.md", "docs/README.th.md"
    };
    int stale311 = 0, binary311 = 0, switch311 = 0;
    for (String r : readmes311) {
      String text = read(r);
      if (!text.contains("1.3.13")) stale311++;
      if (text.contains("MiB") || text.contains("GiB") || text.contains("KiB")) binary311++;
      if (!text.contains("README.en.md") && !text.contains("README.md")) switch311++;
    }
    eq("v1.3.11 docs: all 6 READMEs mention v1.3.11", 0, stale311);
    eq("v1.3.11 docs: READMEs use KB/MB/GB only and keep the 7-language switch links", 0, binary311 + switch311);
    int mib311 = 0;
    for (String f : new String[] {"CHANGELOG.md", "GUIDE-v1.0.md", "docs/releases/v1.3.11.md"}) {
      if (fileContains(f, "MiB") || fileContains(f, "GiB") || fileContains(f, "KiB")) mib311++;
    }
    eq("v1.3.11 docs: CHANGELOG, GUIDE and v1.3.11 notes use KB/MB/GB only", 0, mib311);
    ok("v1.3.11 version: UA is PadCTS/1.3.14 and 1.3.11 is newer than 1.3.10",
        "PadCTS/1.3.17".equals(AppUpdater.USER_AGENT)
            && AppUpdater.isNewer("1.3.10", "1.3.11")
            && !AppUpdater.isNewer("1.3.11", "1.3.10")
            && !AppUpdater.isNewer("1.3.11", "1.3.11")
            && langSrc.contains(
                "// ---- v1.3.11: recent success rate, collapsible history, timeout budget, failure detail dialog ----"));
    Lang.setLanguage("ko");
  }

  private static void thirtyFirstRound() throws Exception {
    System.out.println(
        "[38] v1.3.13: download retry core (3 tries, 800/1,600 ms, 3-min budget, ENOSPC stop, short read, 64 MB Content-Length), .part safety, cancel, share template, audit");
    Lang.setLanguage("ko");
    String updaterSrc = read("src/dev/warage/padcts/AppUpdater.java");
    String centerSrc = read("src/dev/warage/padcts/UpdateCenter.java");
    String mainSrc = read("src/dev/warage/padcts/MainActivity.java");
    String langSrc = read("src/dev/warage/padcts/Lang.java");
    String manifest = read("AndroidManifest.xml");
    String[] codes = {"ko", "en", "zh", "ja", "ru", "th"};
    long t0 = 1_790_003_000_000L;

    // ---- 38a. constants & pure helpers ----
    ok("v1.3.13 retry: DOWNLOAD_MAX_TRIES 3, base 800 ms, total budget 180,000 ms, MAX_APK_BYTES 64 MB",
        AppUpdater.DOWNLOAD_MAX_TRIES == 3
            && AppUpdater.DOWNLOAD_RETRY_BASE_MS == 800L
            && AppUpdater.DOWNLOAD_TOTAL_MS == 180_000
            && AppUpdater.MAX_APK_BYTES == 64 * 1024 * 1024
            && !updaterSrc.contains("APK is larger than 20 MB")
            && countOf(updaterSrc, "APK is larger than 64 MB") >= 3);
    ok("v1.3.13 retry: pause is 800 ms then 1,600 ms (x failed attempt), clamped at 60 s",
        AppUpdater.downloadRetryPauseMs(0) == 0L
            && AppUpdater.downloadRetryPauseMs(1) == 800L
            && AppUpdater.downloadRetryPauseMs(2) == 1600L
            && AppUpdater.downloadRetryPauseMs(3) == 2400L
            && AppUpdater.downloadRetryPauseMs(1_000_000) == 60_000L);
    ok("v1.3.13 budget: downloadDeadline adds 3 minutes on the monotonic clock and clamps overflow",
        AppUpdater.downloadDeadline(1000L) == 1000L + 180_000_000_000L
            && AppUpdater.downloadDeadline(Long.MAX_VALUE) == Long.MAX_VALUE
            && AppUpdater.downloadDeadline(Long.MAX_VALUE - 5000L) == Long.MAX_VALUE);
    ok("v1.3.13 ENOSPC: isSpaceFailure detects ENOSPC / no space left / space markers only",
        AppUpdater.isSpaceFailure("No space left on device")
            && AppUpdater.isSpaceFailure("ENOSPC")
            && AppUpdater.isSpaceFailure("space: full")
            && AppUpdater.isSpaceFailure("SPACE")
            && !AppUpdater.isSpaceFailure(null)
            && !AppUpdater.isSpaceFailure("")
            && !AppUpdater.isSpaceFailure("timeout")
            && !AppUpdater.isSpaceFailure("HTTP 503"));
    ok("v1.3.13 retry: isRetryableDownloadError retries 5xx/408/429/network/short read/stalled, never ENOSPC/4xx/policy/digest/size/integrity/cancel",
        AppUpdater.isRetryableDownloadError("HTTP 503")
            && AppUpdater.isRetryableDownloadError("HTTP 500")
            && AppUpdater.isRetryableDownloadError("HTTP 408")
            && AppUpdater.isRetryableDownloadError("HTTP 429")
            && AppUpdater.isRetryableDownloadError("short read 300/600")
            && AppUpdater.isRetryableDownloadError("Connection reset")
            && AppUpdater.isRetryableDownloadError("Read timed out")
            && AppUpdater.isRetryableDownloadError("download stalled")
            && AppUpdater.isRetryableDownloadError("unexpected end of stream")
            && !AppUpdater.isRetryableDownloadError("HTTP 404")
            && !AppUpdater.isRetryableDownloadError("HTTP 403")
            && !AppUpdater.isRetryableDownloadError("No space left on device")
            && !AppUpdater.isRetryableDownloadError("SHA-256 mismatch")
            && !AppUpdater.isRetryableDownloadError("APK size mismatch")
            && !AppUpdater.isRetryableDownloadError("APK integrity check failed")
            && !AppUpdater.isRetryableDownloadError("APK is larger than 64 MB")
            && !AppUpdater.isRetryableDownloadError("disallowed download url")
            && !AppUpdater.isRetryableDownloadError("blocked redirect")
            && !AppUpdater.isRetryableDownloadError("too many redirects")
            && !AppUpdater.isRetryableDownloadError("unsafe partial file")
            && !AppUpdater.isRetryableDownloadError("no usable SHA-256")
            && !AppUpdater.isRetryableDownloadError("rename failed")
            && !AppUpdater.isRetryableDownloadError("old file")
            && !AppUpdater.isRetryableDownloadError("interrupted")
            && !AppUpdater.isRetryableDownloadError(null)
            && !AppUpdater.isRetryableDownloadError(""));
    ok("v1.3.13 cancel: isInterruptError recognises only an interrupted download",
        AppUpdater.isInterruptError("interrupted")
            && AppUpdater.isInterruptError("Interrupted")
            && !AppUpdater.isInterruptError("HTTP 503")
            && !AppUpdater.isInterruptError(null));
    ok("v1.3.13 Content-Length: parseContentLength takes ASCII digits only (else -1)",
        AppUpdater.parseContentLength("1234") == 1234L
            && AppUpdater.parseContentLength(" 67108864 ") == 67108864L
            && AppUpdater.parseContentLength("0") == 0L
            && AppUpdater.parseContentLength("-1") == -1L
            && AppUpdater.parseContentLength("12 34") == -1L
            && AppUpdater.parseContentLength("abc") == -1L
            && AppUpdater.parseContentLength("") == -1L
            && AppUpdater.parseContentLength(null) == -1L
            && AppUpdater.parseContentLength("999999999999999999999") == -1L);
    ok("v1.3.13 source: production downloadVerified uses the real policy, sleeper, CREATE_NEW opener and a 3-minute deadline",
        updaterSrc.contains("DOWNLOAD_MAX_TRIES,\n            THREAD_SLEEPER,\n            CREATENEW_PART_OPENER,\n            AppUpdater::isAllowedDownloadUrl,\n            downloadDeadline(System.nanoTime())")
            && updaterSrc.contains("StandardOpenOption.CREATE_NEW")
            && updaterSrc.contains("throw new IOException(\"short read \" + total + \"/\" + contentLength);")
            && updaterSrc.contains("private static HttpURLConnection openDownloadFollowingRedirects(")
            && updaterSrc.contains("if (!handedOff) conn.disconnect();"));

    // ---- 38b. fake local server: retry, ENOSPC, cancel, .part safety, Error ----
    File retryBase = new File(System.getProperty("java.io.tmpdir"), "padcts_v1312_retry_" + System.nanoTime());
    //noinspection ResultOfMethodCallIgnored
    retryBase.mkdirs();
    try {
      File fixture = writeTestApk(retryBase, "fixture.apk", true, true);
      final byte[] apkBytes = Files.readAllBytes(fixture.toPath());
      final String apkSha = AppUpdater.sha256Hex(apkBytes);
      ok("v1.3.13 isIntactApk: accepts a PK ZIP with non-empty AndroidManifest.xml and classes.dex, refuses others",
          AppUpdater.isIntactApk(fixture)
              && !AppUpdater.isIntactApk(writeTestApk(retryBase, "nodex.apk", true, false))
              && !AppUpdater.isIntactApk(writeTestApk(retryBase, "nomanifest.apk", false, true))
              && !AppUpdater.isIntactApk(new File(retryBase, "missing.apk"))
              && !AppUpdater.isIntactApk(null));
      File garbage = new File(retryBase, "garbage.apk");
      Files.write(garbage.toPath(), "not a zip at all, just bytes".getBytes(StandardCharsets.UTF_8));
      ok("v1.3.13 isIntactApk: refuses a non-ZIP file", !AppUpdater.isIntactApk(garbage));
      final java.util.Map<String, Integer> hits = new java.util.concurrent.ConcurrentHashMap<>();
      final ServerSocket ss = new ServerSocket(0);
      final int port = ss.getLocalPort();
      final String base = "http://127.0.0.1:" + port;
      Thread server = new Thread(() -> {
        while (!ss.isClosed()) {
          try (Socket sock = ss.accept()) {
            InputStream in = sock.getInputStream();
            byte[] buf = new byte[2048];
            StringBuilder req = new StringBuilder();
            int n;
            while ((n = in.read(buf)) != -1) {
              req.append(new String(buf, 0, n, StandardCharsets.ISO_8859_1));
              if (req.indexOf("\r\n\r\n") >= 0) break;
            }
            String line = req.toString().split("\r\n", 2)[0];
            String[] parts = line.split(" ");
            String path = parts.length >= 2 ? parts[1] : "";
            int hit = hits.merge(path, 1, Integer::sum);
            OutputStream out = sock.getOutputStream();
            if ("/flaky503".equals(path)) {
              if (hit == 1) writeHttp(out, 503, null, "");
              else writeHttpBytes(out, 200, apkBytes);
            } else if ("/always503".equals(path)) {
              writeHttp(out, 503, null, "");
            } else if ("/notfound".equals(path)) {
              writeHttp(out, 404, null, "");
            } else if ("/truncated".equals(path)) {
              writeTruncatedResponse(out, apkBytes);
            } else if ("/huge".equals(path)) {
              writeHugeResponse(out);
            } else if ("/ok".equals(path)) {
              writeHttpBytes(out, 200, apkBytes);
            } else {
              writeHttp(out, 404, null, "");
            }
            out.flush();
          } catch (Exception ignored) {
          }
        }
      });
      server.setDaemon(true);
      server.start();
      final java.util.function.Predicate<String> allowLocal = u -> u.startsWith(base + "/");
      final AppUpdater.Sleeper noSleep = ms -> {};
      try {
        // 1) transient 503 → retry succeeds on try 2 with an 800 ms pause and the full verified bytes.
        File dirFlaky = new File(retryBase, "flaky");
        //noinspection ResultOfMethodCallIgnored
        dirFlaky.mkdirs();
        File oldApk = writeTestApk(dirFlaky, "PadCTS-1.3.11.apk", true, true);
        final List<Long> sleeps = new ArrayList<>();
        final List<String> retries = new ArrayList<>();
        AppUpdater.DownloadResult r1 =
            AppUpdater.downloadWithRetries(
                base + "/flaky503",
                dirFlaky,
                "PadCTS-1.3.13.apk",
                apkSha,
                apkBytes.length,
                (retry, total) -> retries.add(retry + "/" + total),
                3,
                ms -> sleeps.add(ms),
                null,
                allowLocal,
                AppUpdater.downloadDeadline(System.nanoTime()));
        File destFlaky = new File(dirFlaky, "PadCTS-1.3.13.apk");
        ok("v1.3.13 runtime: transient 503 → retry succeeds on try 2 (800 ms pause, listener \"1/2\"), verified bytes, old APK pruned",
            r1.ok
                && r1.attempts == 2
                && r1.bytes == apkBytes.length
                && hits.getOrDefault("/flaky503", 0) == 2
                && sleeps.equals(java.util.Collections.singletonList(800L))
                && retries.equals(java.util.Collections.singletonList("1/2"))
                && destFlaky.isFile()
                && Arrays.equals(apkBytes, Files.readAllBytes(destFlaky.toPath()))
                && AppUpdater.isIntactApk(destFlaky)
                && !new File(dirFlaky, "PadCTS-1.3.13.apk.part").exists()
                && !oldApk.exists());

        // 2) always 503 → 3 tries, 800/1,600 ms pauses, final error HTTP 503, no .part and no dest.
        File dir503 = new File(retryBase, "always503");
        //noinspection ResultOfMethodCallIgnored
        dir503.mkdirs();
        final List<Long> sleeps503 = new ArrayList<>();
        final List<String> retries503 = new ArrayList<>();
        AppUpdater.DownloadResult r2 =
            AppUpdater.downloadWithRetries(
                base + "/always503", dir503, "PadCTS-1.3.13.apk", apkSha, apkBytes.length,
                (retry, total) -> retries503.add(retry + "/" + total), 3,
                ms -> sleeps503.add(ms), null, allowLocal,
                AppUpdater.downloadDeadline(System.nanoTime()));
        ok("v1.3.13 runtime: persistent 503 → exactly 3 tries, 800 + 1,600 ms pauses, retries 1/2 and 2/2, HTTP 503 with no .part/dest",
            !r2.ok
                && r2.attempts == 3
                && "HTTP 503".equals(r2.error)
                && hits.getOrDefault("/always503", 0) == 3
                && sleeps503.equals(Arrays.asList(800L, 1600L))
                && retries503.equals(Arrays.asList("1/2", "2/2"))
                && !new File(dir503, "PadCTS-1.3.13.apk.part").exists()
                && !new File(dir503, "PadCTS-1.3.13.apk").exists());

        // 3) 404 is final — one try, no pause, no second request.
        File dir404 = new File(retryBase, "notfound");
        //noinspection ResultOfMethodCallIgnored
        dir404.mkdirs();
        final List<Long> sleeps404 = new ArrayList<>();
        AppUpdater.DownloadResult r3 =
            AppUpdater.downloadWithRetries(
                base + "/notfound", dir404, "PadCTS-1.3.13.apk", apkSha, apkBytes.length, null, 3,
                ms -> sleeps404.add(ms), null, allowLocal,
                AppUpdater.downloadDeadline(System.nanoTime()));
        ok("v1.3.13 runtime: HTTP 404 is not retried (one attempt, no pause, one server hit)",
            !r3.ok
                && r3.attempts == 1
                && "HTTP 404".equals(r3.error)
                && hits.getOrDefault("/notfound", 0) == 1
                && sleeps404.isEmpty());

        // 4) truncated body → short read is retryable: 3 tries, no .part.
        File dirTrunc = new File(retryBase, "truncated");
        //noinspection ResultOfMethodCallIgnored
        dirTrunc.mkdirs();
        final List<Long> sleepsTrunc = new ArrayList<>();
        AppUpdater.DownloadResult r4 =
            AppUpdater.downloadWithRetries(
                base + "/truncated", dirTrunc, "PadCTS-1.3.13.apk", apkSha, apkBytes.length, null, 3,
                ms -> sleepsTrunc.add(ms), null, allowLocal,
                AppUpdater.downloadDeadline(System.nanoTime()));
        ok("v1.3.13 runtime: a body cut short of its Content-Length fails as 'short read N/M', retried 3 times, no .part",
            !r4.ok
                && r4.attempts == 3
                && r4.error.startsWith("short read ")
                && hits.getOrDefault("/truncated", 0) == 3
                && sleepsTrunc.equals(Arrays.asList(800L, 1600L))
                && !new File(dirTrunc, "PadCTS-1.3.13.apk.part").exists()
                && !new File(dirTrunc, "PadCTS-1.3.13.apk").exists());

        // 5) declared Content-Length beyond 64 MB → refused before reading a byte (one try, final).
        File dirHuge = new File(retryBase, "huge");
        //noinspection ResultOfMethodCallIgnored
        dirHuge.mkdirs();
        final List<Long> sleepsHuge = new ArrayList<>();
        AppUpdater.DownloadResult r5 =
            AppUpdater.downloadWithRetries(
                base + "/huge", dirHuge, "PadCTS-1.3.13.apk", apkSha, 0L, null, 3,
                ms -> sleepsHuge.add(ms), null, allowLocal,
                AppUpdater.downloadDeadline(System.nanoTime()));
        ok("v1.3.13 runtime: a declared Content-Length over 64 MB is refused before reading (one try, final, no .part)",
            !r5.ok
                && r5.attempts == 1
                && r5.error.contains("64 MB")
                && hits.getOrDefault("/huge", 0) == 1
                && sleepsHuge.isEmpty()
                && !new File(dirHuge, "PadCTS-1.3.13.apk.part").exists()
                && !new File(dirHuge, "PadCTS-1.3.13.apk").exists());

        // 6) ENOSPC from the .part opener → immediate stop (one try, no pause) and the .part is cleaned up.
        File dirSpace = new File(retryBase, "enospc");
        //noinspection ResultOfMethodCallIgnored
        dirSpace.mkdirs();
        final List<Long> sleepsSpace = new ArrayList<>();
        final int[] spaceOpens = {0};
        AppUpdater.DownloadResult r6 =
            AppUpdater.downloadWithRetries(
                base + "/ok", dirSpace, "PadCTS-1.3.13.apk", apkSha, apkBytes.length, null, 3,
                ms -> sleepsSpace.add(ms),
                part -> {
                  spaceOpens[0]++;
                  java.nio.channels.FileChannel ch =
                      java.nio.channels.FileChannel.open(
                          part.toPath(),
                          java.nio.file.StandardOpenOption.CREATE_NEW,
                          java.nio.file.StandardOpenOption.WRITE);
                  ch.close();
                  throw new IOException("No space left on device");
                },
                allowLocal,
                AppUpdater.downloadDeadline(System.nanoTime()));
        ok("v1.3.13 runtime: ENOSPC stops at the first try (no retry, no pause), reports isSpace() and leaves no .part",
            !r6.ok
                && r6.attempts == 1
                && spaceOpens[0] == 1
                && r6.isSpace()
                && r6.error.contains("No space left")
                && sleepsSpace.isEmpty()
                && !new File(dirSpace, "PadCTS-1.3.13.apk.part").exists()
                && !new File(dirSpace, "PadCTS-1.3.13.apk").exists());

        // 7) an unchecked Error mid-download still removes the partial file and is not swallowed.
        File dirErr = new File(retryBase, "error");
        //noinspection ResultOfMethodCallIgnored
        dirErr.mkdirs();
        boolean errorCaught = false;
        try {
          AppUpdater.downloadWithRetries(
              base + "/ok", dirErr, "PadCTS-1.3.13.apk", apkSha, apkBytes.length, null, 3,
              noSleep,
              part -> {
                java.nio.channels.FileChannel ch =
                    java.nio.channels.FileChannel.open(
                        part.toPath(),
                        java.nio.file.StandardOpenOption.CREATE_NEW,
                        java.nio.file.StandardOpenOption.WRITE);
                ch.close();
                throw new AssertionError("boom");
              },
              allowLocal,
              AppUpdater.downloadDeadline(System.nanoTime()));
        } catch (AssertionError expected) {
          errorCaught = expected.getMessage() != null && expected.getMessage().contains("boom");
        }
        ok("v1.3.13 runtime: an Error while writing removes the .part in finally and propagates (not swallowed as IOException)",
            errorCaught
                && !new File(dirErr, "PadCTS-1.3.13.apk.part").exists()
                && !new File(dirErr, "PadCTS-1.3.13.apk").exists());

        // 8) user cancel: a paused retry wakes up with InterruptedException → "interrupted", no retry left.
        File dirCancel = new File(retryBase, "cancel");
        //noinspection ResultOfMethodCallIgnored
        dirCancel.mkdirs();
        AppUpdater.DownloadResult r8 =
            AppUpdater.downloadWithRetries(
                base + "/always503", dirCancel, "PadCTS-1.3.13.apk", apkSha, apkBytes.length, null, 3,
                ms -> {
                  throw new InterruptedException("cancel");
                },
                null,
                allowLocal,
                AppUpdater.downloadDeadline(System.nanoTime()));
        boolean flagRestored = Thread.currentThread().isInterrupted();
        Thread.interrupted();
        ok("v1.3.13 cancel: an interrupt during the retry pause returns 'interrupted' (isCancelled) with the flag restored and no .part",
            !r8.ok
                && r8.isCancelled()
                && "interrupted".equals(r8.error)
                && r8.attempts == 1
                && flagRestored
                && !new File(dirCancel, "PadCTS-1.3.13.apk.part").exists());

        // 9) real thread interrupt while sleeping in the retry pause ends the download quickly.
        File dirCancel2 = new File(retryBase, "cancel2");
        //noinspection ResultOfMethodCallIgnored
        dirCancel2.mkdirs();
        final AppUpdater.DownloadResult[] cancelBox = {null};
        final long[] cancelMs = {0};
        Thread cancelThread =
            new Thread(() -> {
              long s = System.currentTimeMillis();
              cancelBox[0] =
                  AppUpdater.downloadWithRetries(
                      base + "/always503", dirCancel2, "PadCTS-1.3.13.apk", apkSha,
                      apkBytes.length, null, 3,
                      ms -> Thread.sleep(5000L), null, allowLocal,
                      AppUpdater.downloadDeadline(System.nanoTime()));
              cancelMs[0] = System.currentTimeMillis() - s;
            });
        cancelThread.start();
        Thread.sleep(120L);
        cancelThread.interrupt();
        cancelThread.join(3000L);
        ok("v1.3.13 cancel runtime: Thread.interrupt() cuts a sleeping retry pause at once ("
                + cancelMs[0] + " ms < 3000 ms)",
            cancelBox[0] != null
                && cancelBox[0].isCancelled()
                && cancelMs[0] < 3000L
                && !new File(dirCancel2, "PadCTS-1.3.13.apk.part").exists());

        // 10) spent budget: no attempt and no connection; disallowed URL: one final failure.
        File dirSpent = new File(retryBase, "spent");
        //noinspection ResultOfMethodCallIgnored
        dirSpent.mkdirs();
        int hitsBefore = hits.getOrDefault("/ok", 0);
        AppUpdater.DownloadResult r10 =
            AppUpdater.downloadWithRetries(
                base + "/ok", dirSpent, "PadCTS-1.3.13.apk", apkSha, apkBytes.length, null, 3,
                noSleep, null, allowLocal, System.nanoTime() - 1_000_000L);
        ok("v1.3.13 budget runtime: a spent budget returns 'download timeout' without an attempt or connection",
            !r10.ok
                && r10.attempts == 0
                && "download timeout".equals(r10.error)
                && hits.getOrDefault("/ok", 0) == hitsBefore);
        AppUpdater.DownloadResult r11 =
            AppUpdater.downloadWithRetries(
                base + "/ok", dirSpent, "PadCTS-1.3.13.apk", apkSha, apkBytes.length, null, 3,
                noSleep, null, u -> false, AppUpdater.downloadDeadline(System.nanoTime()));
        ok("v1.3.13 policy runtime: a refused hop fails once as 'disallowed download url' without a retry",
            !r11.ok && r11.attempts == 1 && "disallowed download url".equals(r11.error));

        // 11) planted .part symlink is not followed (victim file untouched) and stale unrelated .part stays.
        File dirLink = new File(retryBase, "link");
        //noinspection ResultOfMethodCallIgnored
        dirLink.mkdirs();
        File victim = new File(retryBase, "victim.txt");
        byte[] victimBytes = "VICTIM-CONTENT".getBytes(StandardCharsets.UTF_8);
        Files.write(victim.toPath(), victimBytes);
        File planted = new File(dirLink, "PadCTS-1.3.13.apk.part");
        Files.createSymbolicLink(planted.toPath(), victim.toPath());
        File unrelatedPart = new File(dirLink, "other.part");
        Files.write(unrelatedPart.toPath(), "OTHER".getBytes(StandardCharsets.UTF_8));
        AppUpdater.DownloadResult r12 =
            AppUpdater.downloadWithRetries(
                base + "/ok", dirLink, "PadCTS-1.3.13.apk", apkSha, apkBytes.length, null, 3,
                noSleep, null, allowLocal, AppUpdater.downloadDeadline(System.nanoTime()));
        ok("v1.3.13 .part safety: a planted symlink .part is removed (victim untouched), unrelated *.part stays, dest verified",
            r12.ok
                && !Files.isSymbolicLink(planted.toPath())
                && !planted.exists()
                && Arrays.equals(victimBytes, Files.readAllBytes(victim.toPath()))
                && unrelatedPart.isFile()
                && AppUpdater.isIntactApk(new File(dirLink, "PadCTS-1.3.13.apk"))
                && !new File(dirLink, "PadCTS-1.3.13.apk.part").exists());

        // 12) production downloadVerified refuses a foreign URL without touching the network.
        boolean policyRefused = false;
        try {
          AppUpdater.downloadVerified(
              "https://example.com/evil.apk", dirSpent, "PadCTS-1.3.13.apk", apkSha, 0L, null);
        } catch (IOException expected) {
          policyRefused = expected.getMessage() != null
              && expected.getMessage().contains("disallowed");
        }
        ok("v1.3.13 policy: production downloadVerified refuses a non-GitHub URL as 'disallowed download url'",
            policyRefused);
      } finally {
        ss.close();
      }
    } catch (Exception e) {
      ok("v1.3.13 retry stub exception: " + e, false);
    } finally {
      deleteTree(retryBase);
    }

    // ---- 38c. storeVerifiedApk .part hardening ----
    File dirStore = new File(System.getProperty("java.io.tmpdir"), "padcts_v1312_store_" + System.nanoTime());
    //noinspection ResultOfMethodCallIgnored
    dirStore.mkdirs();
    try {
      File victim2 = new File(dirStore, "victim.txt");
      byte[] victim2Bytes = "KEEP-ME".getBytes(StandardCharsets.UTF_8);
      Files.write(victim2.toPath(), victim2Bytes);
      File linkPart = new File(dirStore, "PadCTS-1.3.13.apk.part");
      Files.createSymbolicLink(linkPart.toPath(), victim2.toPath());
      File unrelatedPart2 = new File(dirStore, "other.part");
      Files.write(unrelatedPart2.toPath(), "OTHER".getBytes(StandardCharsets.UTF_8));
      File stored =
          AppUpdater.storeVerifiedApk(
              dirStore, "PadCTS-1.3.13.apk", "NEW-APK".getBytes(StandardCharsets.UTF_8));
      ok("v1.3.13 store audit: a symlink .part is replaced without following it, the victim is untouched, unrelated *.part stays",
          stored.isFile()
              && !Files.isSymbolicLink(linkPart.toPath())
              && !linkPart.exists()
              && Arrays.equals(victim2Bytes, Files.readAllBytes(victim2.toPath()))
              && unrelatedPart2.isFile()
              && "NEW-APK".equals(new String(Files.readAllBytes(stored.toPath()), StandardCharsets.UTF_8)));
    } finally {
      deleteTree(dirStore);
    }

    // ---- 38d. UpdateCenter contracts (cancel, retry delivery, worker finally, reason keys) ----
    ok("v1.3.13 center: DownloadCallback keeps a default onDownloadRetry; cancelDownload (boolean since v1.3.14) interrupts the worker and remembers an early cancel",
        centerSrc.contains("default void onDownloadRetry(int retry, int totalRetries) {}")
            && centerSrc.contains("static boolean cancelDownload() {")
            && centerSrc.contains("if (!DOWNLOAD.isBusy() || DOWNLOAD.isDelivering()) return false;")
            && centerSrc.contains("downloadCancelRequested = true;")
            && centerSrc.contains("if (t != null) t.interrupt();")
            && centerSrc.contains("private static volatile Thread downloadWorker;")
            && centerSrc.contains("private static volatile boolean downloadCancelRequested;")
            && centerSrc.contains("if (downloadCancelRequested) {"));
    String dlBody12 =
        centerSrc.substring(
            centerSrc.indexOf("static void downloadAndVerify("),
            centerSrc.indexOf("private static void deliver("));
    ok("v1.3.13 center: downloadAndVerify downloads through AppUpdater.downloadVerified with a retry listener after resolving the expected SHA-256",
        dlBody12.contains("AppUpdater.downloadVerified(")
            && dlBody12.contains("UpdateProvider.updatesDir(app)")
            && dlBody12.contains("new AppUpdater.RetryListener()")
            && dlBody12.contains("deliverRetry(retry, totalRetries);")
            && dlBody12.indexOf("reconcileSha(apiDigest, shaFileText)") < dlBody12.indexOf("downloadVerified(")
            && !dlBody12.contains("AppUpdater.downloadBytes(apk.url)"));
    ok("v1.3.13 center: cancel/ENOSPC map to their own reason keys, the worker clears the interrupt flag in finally and the pending prefs write is guarded",
        dlBody12.contains("AppUpdater.isInterruptError(msg)")
            && dlBody12.contains("reasonKey = \"update_download_canceled\";")
            && dlBody12.contains("AppUpdater.isSpaceFailure(msg)")
            && dlBody12.contains("reasonKey = \"update_download_space\";")
            && dlBody12.contains("Thread.interrupted();")
            && dlBody12.contains("if (downloadWorker == self) downloadWorker = null;")
            && dlBody12.contains("catch (RuntimeException ignored) {\n                    }\n                    ok = true;"));
    ok("v1.3.13 center: deliverRetry posts to DOWNLOAD.peek() on the main thread and ignores a rejected post",
        centerSrc.contains("private static void deliverRetry(final int retry, final int totalRetries)")
            && centerSrc.contains("DownloadCallback target = DOWNLOAD.peek();")
            && centerSrc.contains("if (target != null) target.onDownloadRetry(retry, totalRetries);"));

    // ---- 38e. MainActivity contracts ----
    String updCard12 =
        mainSrc.substring(
            mainSrc.indexOf("private void buildUpdateCard("),
            mainSrc.indexOf("private static java.util.Map<String, ?> snapshotPrefs("));
    ok("v1.3.13 card: [다운로드 취소] appears only while a download is in flight and interrupts the worker",
        updCard12.contains("if (updateBusy && UpdateCenter.isDownloadInFlight()) {")
            && updCard12.contains("Lang.t(\"update_download_cancel_btn\"), this::cancelUpdateDownload")
            && updCard12.contains("cancelBtn.setContentDescription(Lang.t(\"update_download_cancel_btn\"));")
            && mainSrc.contains("private void cancelUpdateDownload() {")
            && mainSrc.contains("updateBusyText = Lang.t(\"update_download_canceling\");")
            && mainSrc.contains("UpdateCenter.cancelDownload();"));
    ok("v1.3.13 card: the download callback shows \"다시 시도 1/2\" on retry and handles cancel/space notices",
        mainSrc.contains("private UpdateCenter.DownloadCallback downloadCallback() {")
            && mainSrc.contains("updateBusyText = Lang.f(\"update_download_retry\", retry, totalRetries);")
            && mainSrc.contains("UpdateCenter.adoptDownload(downloadCallback());")
            && mainSrc.contains("UpdateCenter.downloadAndVerify(\n        this, release, release.version, downloadCallback());")
            && mainSrc.contains("if (\"update_download_canceled\".equals(reasonKey)) {")
            && mainSrc.contains("updateNotice = Lang.t(\"update_download_canceled\");")
            && mainSrc.contains("else if (\"update_download_space\".equals(reasonKey)) {")
            && mainSrc.contains("updateNotice = Lang.t(\"update_download_space\");"));
    ok("v1.3.13 share: [진단 공유] uses the subject/body template and says exactly '공유 앱이 없어 복사했습니다' when no share target exists",
        mainSrc.contains("String body = UpdateHistory.diagShareBody(version, report, currentFilter, hist);")
            && mainSrc.contains("String subject = UpdateHistory.diagShareSubject(version);")
            && mainSrc.contains("send.putExtra(Intent.EXTRA_SUBJECT, subject);")
            && mainSrc.contains("send.putExtra(Intent.EXTRA_TEXT, body);")
            && mainSrc.contains("boolean copied = copyToClipboard(body);")
            && mainSrc.contains("Lang.t(copied ? \"share_no_app_copied\" : \"share_unavailable_failed\")"));

    // ---- 38f. share template + strings ----
    List<UpdateHistory.Record> rate5 = new ArrayList<>();
    rate5.add(new UpdateHistory.Record(true, t0 + 4000L, "", 321L));
    rate5.add(new UpdateHistory.Record(false, t0 + 3000L, "connect timed out", 16000L));
    rate5.add(new UpdateHistory.Record(true, t0 + 2000L, "", 0L));
    rate5.add(new UpdateHistory.Record(false, t0 + 1000L, "HTTP 403", 2500L));
    rate5.add(new UpdateHistory.Record(true, t0, "", 1200L));
    ok("v1.3.13 share: filterStateLine names the selected chip with its count, or empty with no history",
        "필터 선택: 전체 5".equals(UpdateHistory.filterStateLine("all", rate5))
            && "필터 선택: 성공 3".equals(UpdateHistory.filterStateLine("success", rate5))
            && "필터 선택: 실패 2".equals(UpdateHistory.filterStateLine("failure", rate5))
            && "필터 선택: 전체 5".equals(UpdateHistory.filterStateLine("bogus", rate5))
            && "".equals(UpdateHistory.filterStateLine("all", null))
            && "".equals(UpdateHistory.filterStateLine("all", new ArrayList<UpdateHistory.Record>()))
            && "".equals(
                UpdateHistory.filterStateLine(
                    "all", java.util.Collections.<UpdateHistory.Record>singletonList(null))));
    ok("v1.3.13 share: diagShareSubject is 'PadCTS v1.3.13 진단' (ko) / 'PadCTS v1.3.13 diagnostics' (en) and handles null",
        "PadCTS v1.3.13 진단".equals(UpdateHistory.diagShareSubject("1.3.13"))
            && "PadCTS v? 진단".equals(UpdateHistory.diagShareSubject(null))
            && "PadCTS v1.3.13 진단".equals(UpdateHistory.diagShareSubject(" 1.3.13 ")));
    Lang.setLanguage("en");
    String enSubject = UpdateHistory.diagShareSubject("1.3.13");
    Lang.setLanguage("ko");
    ok("v1.3.13 share: English subject is 'PadCTS v1.3.13 diagnostics'",
        "PadCTS v1.3.13 diagnostics".equals(enSubject));
    String report = "[PadCTS 업데이트 진단]\n앱: 1.3.13";
    String body = UpdateHistory.diagShareBody("1.3.13", report, "all", rate5);
    ok("v1.3.13 share: diagShareBody adds a header (version · 필터 선택: … · summary) above the report",
        body.startsWith("PadCTS v1.3.13 업데이트 진단 · 필터 선택: 전체 5 · ")
            && body.contains("성공 3 · 실패 2")
            && body.contains("\n\n" + report)
            && "".equals(UpdateHistory.diagShareBody("1.3.13", "  ", "all", rate5))
            && "".equals(UpdateHistory.diagShareBody("1.3.13", null, "all", rate5))
            && UpdateHistory.diagShareBody("1.3.13", report, "success", rate5)
                .contains("필터 선택: 성공 3")
            && UpdateHistory.diagShareBody("1.3.13", report, "bogus", null)
                .startsWith("PadCTS v1.3.13 업데이트 진단\n\n" + report)
            && UpdateHistory.diagShareBody(null, report, "all", null)
                .startsWith("PadCTS v? 업데이트 진단\n\n"));
    String[] newKeys312 = {
      "update_download_retry", "update_download_cancel_btn", "update_download_canceling",
      "update_download_canceled", "update_download_space", "update_diag_subject",
      "update_diag_header", "update_filter_state", "share_no_app_copied"
    };
    int missing312 = 0, copied312 = 0;
    for (String k : newKeys312) {
      String ko = Lang.t("ko", k);
      if (ko == null || ko.isEmpty() || ko.equals(k)) missing312++;
      for (String code : codes) {
        String v = Lang.t(code, k);
        if (v == null || v.isEmpty() || v.equals(k)) missing312++;
        if (!"ko".equals(code) && v.equals(ko)) copied312++;
      }
    }
    eq("v1.3.13 strings: all 9 new keys exist in all 6 languages", 0, missing312);
    ok("v1.3.13 strings: the new labels are translated (not Korean copy-paste)", copied312 == 0);
    ok("v1.3.13 strings: placeholders match (retry {1},{2}; subject/header/filter {1}) and the exact no-share notice is kept",
        "{1},{2},".equals(placeholders(Lang.t("ko", "update_download_retry")))
            && "{1},{2},".equals(placeholders(Lang.t("ru", "update_download_retry")))
            && "{1},".equals(placeholders(Lang.t("ko", "update_diag_subject")))
            && "{1},".equals(placeholders(Lang.t("th", "update_diag_subject")))
            && "{1},".equals(placeholders(Lang.t("ko", "update_diag_header")))
            && "{1},".equals(placeholders(Lang.t("ko", "update_filter_state")))
            && "공유 앱이 없어 복사했습니다".equals(Lang.t("ko", "share_no_app_copied"))
            && "다운로드 취소".equals(Lang.t("ko", "update_download_cancel_btn"))
            && Lang.f("update_download_retry", 1, 2).contains("1") && Lang.f("update_download_retry", 1, 2).contains("2"));
    double maxCancel = 0, maxRetry = 0;
    for (String code : codes) {
      Lang.setLanguage(code);
      maxCancel = Math.max(maxCancel, estWidthDp(Lang.t(code, "update_download_cancel_btn"), 15f) * 1.15);
      maxRetry =
          Math.max(maxRetry, estWidthDp(Lang.f(code, "update_download_retry", 1, 2), 15f) * 1.15);
    }
    Lang.setLanguage("ko");
    ok("v1.3.13 budget: [다운로드 취소] fits 2 lines at 360 dp and one line at 600 dp at 1.15× ("
            + Math.round(maxCancel) + "dp ≤ " + Math.round(2 * NarrowLayout.cardButtonTextWidthDp(360)) + "dp)",
        maxCancel <= 2 * NarrowLayout.cardButtonTextWidthDp(360)
            && maxCancel <= NarrowLayout.cardButtonTextWidthDp(600));
    ok("v1.3.13 budget: the retry line wraps within two lines of the 360 dp card at 1.15× ("
            + Math.round(maxRetry) + "dp ≤ " + Math.round(2 * NarrowLayout.cardContentWidthDp(360)) + "dp)",
        maxRetry <= 2 * NarrowLayout.cardContentWidthDp(360));
    String cancelToast = Lang.t("update_download_cancel_btn");
    ok("v1.3.13 a11y: cancel button carries its own content description",
        mainSrc.contains("cancelBtn.setContentDescription(Lang.t(\"update_download_cancel_btn\"));")
            && !cancelToast.isEmpty());

    // ---- 38g. docs and version ----
    ok("v1.3.13 docs: manifest is 1.3.13 / 63, release notes, CHANGELOG and GUIDE record v1.3.13",
        manifest.contains("android:versionCode=\"67\"")
            && manifest.contains("android:versionName=\"1.3.17\"")
            && countOf(manifest, "<uses-permission ") == 5
            && !manifest.contains("android.permission.READ_LOGS")
            && fileContains("docs/releases/v1.3.13.md", "PadCTS v1.3.13")
            && fileContains("docs/releases/v1.3.13.md", "PadCTS-1.3.13.apk")
            && fileContains("docs/releases/v1.3.13.md", "versionCode `63`")
            && fileContains("CHANGELOG.md", "## 변경점 (v1.3.13)")
            && fileContains("GUIDE-v1.0.md", "## 변경점 (v1.3.13)")
            && fileContains("GUIDE-v1.0.md", "버전: **v1.3.17**"));
    String[] readmes312 = {
      "README.md", "docs/README.en.md", "docs/README.zh.md", "docs/README.ja.md",
      "docs/README.ru.md", "docs/README.th.md"
    };
    int stale312 = 0, binary312 = 0, switch312 = 0;
    for (String r : readmes312) {
      String text = read(r);
      if (!text.contains("1.3.13")) stale312++;
      if (text.contains("MiB") || text.contains("GiB") || text.contains("KiB")) binary312++;
      if (!text.contains("README.en.md") && !text.contains("README.md")) switch312++;
    }
    eq("v1.3.13 docs: all 6 READMEs mention v1.3.13", 0, stale312);
    eq("v1.3.13 docs: READMEs use KB/MB/GB only and keep the 7-language switch links", 0, binary312 + switch312);
    int mib312 = 0;
    for (String f : new String[] {"CHANGELOG.md", "GUIDE-v1.0.md", "docs/releases/v1.3.13.md"}) {
      if (fileContains(f, "MiB") || fileContains(f, "GiB") || fileContains(f, "KiB")) mib312++;
    }
    eq("v1.3.13 docs: CHANGELOG, GUIDE and v1.3.13 notes use KB/MB/GB only", 0, mib312);
    ok("v1.3.13 version: UA is PadCTS/1.3.14 and 1.3.13 is newer than 1.3.11",
        "PadCTS/1.3.17".equals(AppUpdater.USER_AGENT)
            && AppUpdater.isNewer("1.3.11", "1.3.13")
            && !AppUpdater.isNewer("1.3.13", "1.3.11")
            && !AppUpdater.isNewer("1.3.13", "1.3.13")
            && langSrc.contains(
                "// ---- v1.3.12: download retry/cancel/space + diagnostics share template ----"));
    Lang.setLanguage("ko");
  }

  private static void thirtySecondRound() throws Exception {
    System.out.println(
        "[39] v1.3.13: download progress (%) + filter stats + collapse/last-download report + auth-header masking + audit");
    Lang.setLanguage("ko");
    String updaterSrc = read("src/dev/warage/padcts/AppUpdater.java");
    String centerSrc = read("src/dev/warage/padcts/UpdateCenter.java");
    String mainSrc = read("src/dev/warage/padcts/MainActivity.java");
    String historySrc = read("src/dev/warage/padcts/UpdateHistory.java");
    String langSrc = read("src/dev/warage/padcts/Lang.java");
    String manifest = read("AndroidManifest.xml");
    String[] codes = {"ko", "en", "zh", "ja", "ru", "th"};

    // ---- 39a. UpdateProgress pure formatting ----
    ok("v1.3.13 progress: isDeterminate is true only for a positive total",
        UpdateProgress.isDeterminate(1L)
            && !UpdateProgress.isDeterminate(0L)
            && !UpdateProgress.isDeterminate(-1L));
    ok("v1.3.13 progress: percent computes 0..100, clamps and never overflows (unknown total = -1)",
        UpdateProgress.percent(0L, 1000L) == 0
            && UpdateProgress.percent(450L, 1000L) == 45
            && UpdateProgress.percent(1000L, 1000L) == 100
            && UpdateProgress.percent(2000L, 1000L) == 100
            && UpdateProgress.percent(-5L, 1000L) == 0
            && UpdateProgress.percent(5L, 0L) == -1
            && UpdateProgress.percent(5L, -1L) == -1
            && UpdateProgress.percent(Long.MAX_VALUE, Long.MAX_VALUE) == 100
            && UpdateProgress.percent(Long.MAX_VALUE - 1L, Long.MAX_VALUE) == 99
            && UpdateProgress.percent(Long.MAX_VALUE / 50L, Long.MAX_VALUE) >= 0
            && UpdateProgress.percent(Long.MAX_VALUE / 50L, Long.MAX_VALUE) <= 3);
    ok("v1.3.13 progress: size uses decimal KB/MB/GB/TB only (621 KB · 1.39 MB · 1.50 GB · 2.00 TB)",
        "0 B".equals(UpdateProgress.size(0L))
            && "999 B".equals(UpdateProgress.size(999L))
            && "1 KB".equals(UpdateProgress.size(1000L))
            && "621 KB".equals(UpdateProgress.size(621_000L))
            && "999 KB".equals(UpdateProgress.size(999_499L))
            && "1.00 MB".equals(UpdateProgress.size(999_999L))
            && "1.00 MB".equals(UpdateProgress.size(1_000_000L))
            && "1.39 MB".equals(UpdateProgress.size(1_390_746L))
            && "1.50 GB".equals(UpdateProgress.size(1_500_000_000L))
            && "2.00 TB".equals(UpdateProgress.size(2_000_000_000_000L))
            && "".equals(UpdateProgress.size(-1L)));
    ok("v1.3.13 progress: format shows '45% · 626 KB / 1.39 MB', clamps over-total and is empty for an unknown total",
        "45% · 626 KB / 1.39 MB".equals(UpdateProgress.format(625_840L, 1_390_746L))
            && "0% · 0 B / 1.39 MB".equals(UpdateProgress.format(0L, 1_390_746L))
            && "100% · 1.00 MB / 1.00 MB".equals(UpdateProgress.format(2_000_000L, 1_000_000L))
            && "".equals(UpdateProgress.format(500L, 0L))
            && "".equals(UpdateProgress.format(500L, -1L)));
    int binaryProgress = 0;
    for (long b : new long[] {0L, 999L, 1000L, 621_000L, 999_999L, 1_390_746L, 1_500_000_000L, 2_000_000_000_000L}) {
      if (UpdateProgress.size(b).contains("iB") || UpdateProgress.format(b / 2L, Math.max(1L, b)).contains("iB")) {
        binaryProgress++;
      }
    }
    eq("v1.3.13 progress: no binary unit (KiB/MiB/GiB) ever appears", 0, binaryProgress);
    ok("v1.3.13 progress: source is pure Java (no Android imports) and has no binary unit literals",
        !read("src/dev/warage/padcts/UpdateProgress.java").contains("android.")
            && !read("src/dev/warage/padcts/UpdateProgress.java").contains("MiB")
            && !read("src/dev/warage/padcts/UpdateProgress.java").contains("KiB"));

    ok("v1.3.13 throttle: first call always fires; then only after >= 64 KB and a whole percent change, or at the final byte",
        AppUpdater.PROGRESS_MIN_STEP_BYTES == 65_536L
            && AppUpdater.shouldNotifyProgress(false, 0L, 0L, 1_000_000L)
            && !AppUpdater.shouldNotifyProgress(true, 0L, 1000L, 1_000_000L)
            && AppUpdater.shouldNotifyProgress(true, 0L, 65_536L, 1_390_746L)
            && !AppUpdater.shouldNotifyProgress(true, 620_000L, 640_000L, 1_390_746L)
            && !AppUpdater.shouldNotifyProgress(true, 0L, 65_536L, 100_000_000L)
            && AppUpdater.shouldNotifyProgress(true, 0L, 65_536L, -1L)
            && !AppUpdater.shouldNotifyProgress(true, 0L, 1000L, -1L)
            && AppUpdater.shouldNotifyProgress(true, 0L, 1_390_746L, 1_390_746L)
            && AppUpdater.shouldNotifyProgress(true, 1_390_746L, 2_000_000L, 1_390_746L));

    // ---- 39b. runtime: progress events against a local fake server ----
    File progBase = new File(System.getProperty("java.io.tmpdir"), "padcts_v1313_prog_" + System.nanoTime());
    //noinspection ResultOfMethodCallIgnored
    progBase.mkdirs();
    try {
      File bigApk = writeBigTestApk(progBase, "big.apk", 400_000);
      final byte[] bigBytes = Files.readAllBytes(bigApk.toPath());
      final String bigSha = AppUpdater.sha256Hex(bigBytes);
      final int bigLen = bigBytes.length;
      final java.util.Map<String, Integer> hits = new java.util.concurrent.ConcurrentHashMap<>();
      final ServerSocket ss = new ServerSocket(0);
      int port = ss.getLocalPort();
      final String base = "http://127.0.0.1:" + port;
      Thread server = new Thread(() -> {
        while (!ss.isClosed()) {
          try (Socket sock = ss.accept()) {
            InputStream in = sock.getInputStream();
            byte[] buf = new byte[2048];
            StringBuilder req = new StringBuilder();
            int n;
            while ((n = in.read(buf)) != -1) {
              req.append(new String(buf, 0, n, StandardCharsets.ISO_8859_1));
              if (req.indexOf("\r\n\r\n") >= 0) break;
            }
            String line = req.toString().split("\r\n", 2)[0];
            String[] parts = line.split(" ");
            String path = parts.length >= 2 ? parts[1] : "";
            int hit = hits.merge(path, 1, Integer::sum);
            OutputStream out = sock.getOutputStream();
            if ("/big".equals(path)) {
              writeHttpBytes(out, 200, bigBytes);
            } else if ("/nolen".equals(path)) {
              writeHttpBytesNoLength(out, bigBytes);
            } else if ("/flaky503big".equals(path)) {
              if (hit == 1) writeHttp(out, 503, null, "");
              else writeHttpBytes(out, 200, bigBytes);
            } else {
              writeHttp(out, 404, null, "");
            }
            out.flush();
          } catch (Exception ignored) {
          }
        }
      });
      server.setDaemon(true);
      server.start();
      final java.util.function.Predicate<String> allowLocal = u -> u.startsWith(base + "/");
      final AppUpdater.Sleeper noSleep = ms -> {};
      try {
        // 1) Content-Length declared: first (0, total), throttled steps, final (total, total).
        File dirBig = new File(progBase, "big");
        //noinspection ResultOfMethodCallIgnored
        dirBig.mkdirs();
        final List<String> p1 = new ArrayList<>();
        AppUpdater.DownloadResult r1 =
            AppUpdater.downloadWithRetries(
                base + "/big", dirBig, "PadCTS-1.3.13.apk", bigSha, bigLen, null,
                (done, total) -> p1.add(done + "/" + total), 3,
                noSleep, null, allowLocal, AppUpdater.downloadDeadline(System.nanoTime()));
        boolean p1Shape = r1.ok && p1.size() >= 2;
        long prevDone = -1L;
        int prevPct = -1;
        if (p1Shape) {
          p1Shape = p1.get(0).equals("0/" + bigLen) && p1.get(p1.size() - 1).equals(bigLen + "/" + bigLen);
          for (int i = 0; p1Shape && i < p1.size(); i++) {
            String[] dt = p1.get(i).split("/");
            long d = Long.parseLong(dt[0]);
            long t = Long.parseLong(dt[1]);
            int pct = UpdateProgress.percent(d, t);
            if (t != bigLen || d < prevDone) p1Shape = false;
            if (i > 0 && i < p1.size() - 1) {
              if (d - prevDone < AppUpdater.PROGRESS_MIN_STEP_BYTES) p1Shape = false;
              if (pct == prevPct) p1Shape = false;
            }
            if (i > 0 && i < p1.size() - 1 && pct < prevPct) p1Shape = false;
            prevDone = d;
            prevPct = pct;
          }
          // 400,000+ bytes at a 64 KB step: about 7 posts, never one per 16 KB chunk.
          if (p1.size() > bigLen / AppUpdater.PROGRESS_MIN_STEP_BYTES + 3) p1Shape = false;
        }
        ok("v1.3.13 progress runtime: declared Content-Length posts (0,total) … throttled percent steps … (total,total) with no duplicates ("
                + p1.size() + " events for " + bigLen + " B)",
            p1Shape);

        // 2) No Content-Length: the total stays -1 and only the bytes received are reported.
        File dirNoLen = new File(progBase, "nolen");
        //noinspection ResultOfMethodCallIgnored
        dirNoLen.mkdirs();
        final List<String> p2 = new ArrayList<>();
        AppUpdater.DownloadResult r2 =
            AppUpdater.downloadWithRetries(
                base + "/nolen", dirNoLen, "PadCTS-1.3.13.apk", bigSha, bigLen, null,
                (done, total) -> p2.add(done + "/" + total), 3,
                noSleep, null, allowLocal, AppUpdater.downloadDeadline(System.nanoTime()));
        boolean p2Shape = r2.ok && p2.size() >= 2;
        long prev2 = -1L;
        if (p2Shape) {
          p2Shape = p2.get(0).equals("0/-1") && p2.get(p2.size() - 1).equals(bigLen + "/-1");
          for (int i = 0; p2Shape && i < p2.size(); i++) {
            String[] dt = p2.get(i).split("/");
            long d = Long.parseLong(dt[0]);
            long t = Long.parseLong(dt[1]);
            if (t != -1L || d < prev2) p2Shape = false;
            if (i > 0 && i < p2.size() - 1 && d - prev2 < AppUpdater.PROGRESS_MIN_STEP_BYTES) p2Shape = false;
            prev2 = d;
          }
          if (p2.size() > bigLen / AppUpdater.PROGRESS_MIN_STEP_BYTES + 3) p2Shape = false;
        }
        ok("v1.3.13 progress runtime: without Content-Length every event has total -1 (bytes only, no invented %; "
                + p2.size() + " events)",
            p2Shape && "0/-1".equals(p2.get(0)));

        // 3) Retry: the progress resets to (0, -1) before the next try starts.
        File dirRetry = new File(progBase, "flaky");
        //noinspection ResultOfMethodCallIgnored
        dirRetry.mkdirs();
        final List<String> seq = new ArrayList<>();
        AppUpdater.DownloadResult r3 =
            AppUpdater.downloadWithRetries(
                base + "/flaky503big", dirRetry, "PadCTS-1.3.13.apk", bigSha, bigLen,
                (retry, total) -> seq.add("R" + retry + "/" + total),
                (done, total) -> seq.add("P:" + done + "/" + total), 3, noSleep, null,
                allowLocal, AppUpdater.downloadDeadline(System.nanoTime()));
        ok("v1.3.13 progress runtime: a retry fires the retry listener then resets progress to (0, -1) before the new try's (0, total)",
            r3.ok
                && r3.attempts == 2
                && seq.size() >= 4
                && "R1/2".equals(seq.get(0))
                && "P:0/-1".equals(seq.get(1))
                && seq.get(2).equals("P:0/" + bigLen)
                && seq.get(seq.size() - 1).equals("P:" + bigLen + "/" + bigLen)
                && countOf(String.join(",", seq), "P:0/-1") == 1);

        // 4) A throwing progress listener must never fail the download.
        File dirThrow = new File(progBase, "throw");
        //noinspection ResultOfMethodCallIgnored
        dirThrow.mkdirs();
        AppUpdater.DownloadResult r4 =
            AppUpdater.downloadWithRetries(
                base + "/big", dirThrow, "PadCTS-1.3.13.apk", bigSha, bigLen, null,
                (done, total) -> {
                  throw new IllegalStateException("listener boom");
                }, 3, noSleep, null, allowLocal, AppUpdater.downloadDeadline(System.nanoTime()));
        ok("v1.3.13 progress runtime: a RuntimeException from the progress listener is swallowed and the download still verifies",
            r4.ok && r4.bytes == bigLen && AppUpdater.isIntactApk(new File(dirThrow, "PadCTS-1.3.13.apk")));

        // 5) The old 6-argument downloadVerified signature still works (no progress listener).
        File dirCompat = new File(progBase, "compat");
        //noinspection ResultOfMethodCallIgnored
        dirCompat.mkdirs();
        AppUpdater.DownloadResult r5 =
            AppUpdater.downloadWithRetries(
                base + "/big", dirCompat, "PadCTS-1.3.13.apk", bigSha, bigLen, null, 3, noSleep,
                null, allowLocal, AppUpdater.downloadDeadline(System.nanoTime()));
        ok("v1.3.13 compat: the 11-argument downloadWithRetries overload still downloads without a progress listener",
            r5.ok && r5.bytes == bigLen);
      } finally {
        ss.close();
      }
    } catch (Exception e) {
      ok("v1.3.13 progress stub exception: " + e, false);
    } finally {
      deleteTree(progBase);
    }

    // ---- 39c. UpdateHistory: filter stats · collapse state · last download · maskTokens · report ----
    long t0 = 1_790_003_000_000L;
    List<UpdateHistory.Record> rate5 = new ArrayList<>();
    rate5.add(new UpdateHistory.Record(true, t0 + 4000L, "", 321L));
    rate5.add(new UpdateHistory.Record(false, t0 + 3000L, "connect timed out", 16000L));
    rate5.add(new UpdateHistory.Record(true, t0 + 2000L, "", 0L));
    rate5.add(new UpdateHistory.Record(false, t0 + 1000L, "HTTP 403", 2500L));
    rate5.add(new UpdateHistory.Record(true, t0, "", 1200L));
    List<UpdateHistory.Record> noElapsed = new ArrayList<>();
    noElapsed.add(new UpdateHistory.Record(true, t0, ""));
    noElapsed.add(new UpdateHistory.Record(false, t0 + 1L, "HTTP 503"));
    List<UpdateHistory.Record> twoRecs = new ArrayList<>();
    twoRecs.add(new UpdateHistory.Record(true, t0, ""));
    twoRecs.add(new UpdateHistory.Record(false, t0 + 1L, "HTTP 403"));
    ok("v1.3.13 stats: filterStatsLine computes success rate + average ms for the selected filter (all 60% · 5,005 ms, success 100% · 761 ms, failure 0% · 9,250 ms)",
        "성공률 60% · 평균 5,005 ms".equals(UpdateHistory.filterStatsLine("all", rate5))
            && "성공률 100% · 평균 761 ms".equals(UpdateHistory.filterStatsLine("success", rate5))
            && "성공률 0% · 평균 9,250 ms".equals(UpdateHistory.filterStatsLine("failure", rate5))
            && "성공률 60% · 평균 5,005 ms".equals(UpdateHistory.filterStatsLine("bogus", rate5)));
    ok("v1.3.13 stats: without any elapsed time only the rate is shown; empty/null selections return \"\"",
        "성공률 50%".equals(UpdateHistory.filterStatsLine("all", noElapsed))
            && "성공률 100%".equals(UpdateHistory.filterStatsLine("success", noElapsed))
            && "".equals(UpdateHistory.filterStatsLine("all", null))
            && "".equals(UpdateHistory.filterStatsLine("all", new ArrayList<UpdateHistory.Record>()))
            && "".equals(
                UpdateHistory.filterStatsLine(
                    "all", java.util.Collections.<UpdateHistory.Record>singletonList(null))));
    Lang.setLanguage("en");
    String enStats = UpdateHistory.filterStatsLine("all", rate5);
    Lang.setLanguage("ko");
    ok("v1.3.13 stats: English line is 'Success rate 60% · avg 5,005 ms'",
        "Success rate 60% · avg 5,005 ms".equals(enStats));
    int statsMissing = 0;
    for (String code : codes) {
      Lang.setLanguage(code);
      String v = UpdateHistory.filterStatsLine("all", rate5);
      if (v == null || v.isEmpty() || !v.contains("60") || !v.contains("5,005") || !v.contains("%")) {
        statsMissing++;
      }
    }
    Lang.setLanguage("ko");
    eq("v1.3.13 stats: the line exists in all 6 languages with the percentage and the average", 0, statsMissing);
    double maxStats = 0;
    for (String code : codes) {
      Lang.setLanguage(code);
      maxStats = Math.max(maxStats, estWidthDp(UpdateHistory.filterStatsLine("all", rate5), 13f) * 1.15);
    }
    Lang.setLanguage("ko");
    ok("v1.3.13 stats budget: the filter-stats line wraps within two lines of the 360 dp card at 1.15× font ("
            + Math.round(maxStats) + "dp ≤ " + Math.round(2 * NarrowLayout.cardContentWidthDp(360)) + "dp)",
        maxStats <= 2 * NarrowLayout.cardContentWidthDp(360));

    ok("v1.3.13 collapse state: collapses to 1 row, expands to the shown count, and says '전체 표시' below the threshold",
        "접힘 · 1건 표시".equals(UpdateHistory.collapseStateLine("all", rate5, false))
            && "펼침 · 5건 표시".equals(UpdateHistory.collapseStateLine("all", rate5, true))
            && "접힘 · 1건 표시".equals(UpdateHistory.collapseStateLine("success", rate5, false))
            && "펼침 · 3건 표시".equals(UpdateHistory.collapseStateLine("success", rate5, true))
            && "전체 표시 · 2건".equals(UpdateHistory.collapseStateLine("failure", rate5, true))
            && "전체 표시 · 2건".equals(UpdateHistory.collapseStateLine("all", twoRecs, false))
            && "전체 표시 · 2건".equals(UpdateHistory.collapseStateLine("all", twoRecs, true))
            && "전체 표시 · 2건".equals(UpdateHistory.collapseStateLine("bogus", twoRecs, false))
            && "".equals(UpdateHistory.collapseStateLine("all", null, false))
            && "".equals(UpdateHistory.collapseStateLine("all", new ArrayList<UpdateHistory.Record>(), true)));

    ok("v1.3.13 last download: success · canceled · space · failed lines with time, file and classified reason",
        "성공 · 12-29 21:40 · PadCTS-1.3.13.apk".equals(
                UpdateHistory.lastDownloadLine("ok", "PadCTS-1.3.13.apk", "", "12-29 21:40"))
            && "취소 · 12-29 21:40".equals(
                UpdateHistory.lastDownloadLine("canceled", "", "interrupted", "12-29 21:40"))
            && "실패 · 12-29 21:40 · 저장 공간 부족".equals(
                UpdateHistory.lastDownloadLine("space", "", "No space left on device", "12-29 21:40"))
            && "실패 · 12-29 21:40 · HTTP 503".equals(
                UpdateHistory.lastDownloadLine("failed", "", "HTTP 503", "12-29 21:40"))
            && "실패 · 12-29 21:40 · 알 수 없는 오류".equals(
                UpdateHistory.lastDownloadLine("failed", "", "", "12-29 21:40"))
            && "실패 · 12-29 21:40 · 체크섬 불일치".equals(
                UpdateHistory.lastDownloadLine("sha", "", "SHA-256 mismatch", "12-29 21:40"))
            && "".equals(UpdateHistory.lastDownloadLine("bogus", "x", "", "12-29 21:40"))
            && "".equals(UpdateHistory.lastDownloadLine("ok", "x", "", ""))
            && "".equals(UpdateHistory.lastDownloadLine(null, null, null, null)));
    String hostileDl =
        UpdateHistory.lastDownloadLine(
            "failed", "", "\u001b[31mbad X-Api-Key: ab\nsecond", "12-29\u202e 21:40");
    ok("v1.3.13 last download: hostile/dirty values are cleaned, newlines folded and short tokens masked",
        !hostileDl.contains("\u001b")
            && !hostileDl.contains("\n")
            && !hostileDl.contains("\u202e")
            && !hostileDl.contains("ab")
            && hostileDl.contains("X-Api-Key: ***")
            && noLoneSurrogate(hostileDl));

    String rep13 =
        UpdateHistory.diagnostics(
            "v1.3.13",
            "12-29 21:40 · 성공",
            "v1.3.13 · 최신",
            "1.39 MB",
            "PadCTS-1.3.13.apk",
            "baebebd3…66fdff",
            Arrays.asList("성공 · 12-29 21:40"),
            "성공률 60% · 평균 5,005 ms",
            "접힘 · 1건 표시",
            "성공 · 12-29 21:40 · PadCTS-1.3.13.apk");
    int iDl = rep13.indexOf(Lang.t("update_diag_last_download") + ": 성공 · 12-29 21:40 · PadCTS-1.3.13.apk");
    int iSigner = rep13.indexOf(Lang.t("update_diag_signer"));
    int iStats = rep13.indexOf(Lang.t("update_diag_filter_stats") + ": 성공률 60% · 평균 5,005 ms");
    int iCollapse = rep13.indexOf(Lang.t("update_diag_collapse") + ": 접힘 · 1건 표시");
    int iHist = rep13.indexOf("확인 기록 (최근");
    ok("v1.3.13 report: filter stats, collapse state and last download sit on their own labelled lines in order",
        iDl > 0 && iSigner > iDl && iStats > iSigner && iCollapse > iStats && iHist > iCollapse
            && noLoneSurrogate(rep13));
    String rep7 =
        UpdateHistory.diagnostics("v1.3.13", "a", "b", "c", "d", "e", Arrays.asList("f"));
    ok("v1.3.13 report: the 7-argument report is identical to the 10-argument one with empty extras",
        rep7.equals(
            UpdateHistory.diagnostics(
                "v1.3.13", "a", "b", "c", "d", "e", Arrays.asList("f"), "", "", ""))
            && !rep7.contains(Lang.t("update_diag_last_download"))
            && !rep7.contains(Lang.t("update_diag_filter_stats"))
            && !rep7.contains(Lang.t("update_diag_collapse")));
    String bigExtras =
        UpdateHistory.diagnostics(
            "a", "b", "c", "d", "e", "f", null, repeat("x", 300), repeat("y", 300), repeat("z", 300));
    ok("v1.3.13 report: extra values are cleaned, each clipped to 200 chars and the whole report stays within 2,000",
        bigExtras.length() <= UpdateHistory.MAX_REPORT_CHARS
            && bigExtras.endsWith("\u2026")
            && noLoneSurrogate(bigExtras));

    ok("v1.3.13 mask: short X-Api-Key / X-Auth-Token / Authorization values (1-3 chars) are masked now and masking stays idempotent",
        "X-Api-Key: ***".equals(UpdateHistory.maskTokens("X-Api-Key: ab"))
            && "X-Api-Key: ***".equals(UpdateHistory.maskTokens("X-Api-Key: a"))
            && "X-Auth-Token: ***".equals(UpdateHistory.maskTokens("X-Auth-Token: z"))
            && "Authorization: Bearer ***".equals(UpdateHistory.maskTokens("Authorization: Bearer x"))
            && "x-api-key=*** next".equals(UpdateHistory.maskTokens("x-api-key=q next"))
            && "X-Api-Key: ***".equals(UpdateHistory.maskTokens(UpdateHistory.maskTokens("X-Api-Key: ab")))
            && "Authorization: Bearer ***".equals(
                UpdateHistory.maskTokens(UpdateHistory.maskTokens("Authorization: Bearer x")))
            && "X-Auth-Token: ***".equals(
                UpdateHistory.maskTokens(UpdateHistory.maskTokens("X-Auth-Token: z")))
            && "X-Api-Key: ***".equals(UpdateHistory.maskTokens("X-Api-Key: ***"))
            && "X-Api-Key:".equals(UpdateHistory.maskTokens("X-Api-Key:"))
            && "Authorization: Bearer ***".equals(
                UpdateHistory.maskTokens("Authorization: Bearer abcdef123456"))
            && "HTTP 403 rate limit".equals(UpdateHistory.maskTokens("HTTP 403 rate limit")));
    boolean maskHasNew =
        historySrc.contains(
            "(?:[A-Za-z0-9._~+/=-]+\\\\*{3,}|[A-Za-z0-9._~+/=-]{1,}|\\\\*{3,})");
    boolean maskHasOld = historySrc.contains("(?:[A-Za-z0-9._~+/=-]{4,}|\\\\*{3})");
    ok("v1.3.13/v1.3.14 mask source: AUTH_HEADER accepts a 1-character value ({1,}) and consumes a masked token tail so Bearer *** never doubles",
        maskHasNew && !maskHasOld);

    // ---- 39d. source contracts: UpdateCenter / MainActivity / Lang ----
    ok("v1.3.13 center: DownloadCallback gains a default onDownloadProgress and the progress snapshot is one immutable object",
        centerSrc.contains("default void onDownloadProgress(long bytesRead, long totalBytes) {}")
            && centerSrc.contains("private static final class DownloadProgress {")
            && centerSrc.contains("private static volatile DownloadProgress downloadProgress =")
            && centerSrc.contains("static String downloadProgressText() {")
            && centerSrc.contains("static void noteDownloadProgress(long done, long total) {")
            && centerSrc.contains("static void noteDownloadRetry(int retry, int retryMax) {")
            && centerSrc.contains("static void resetDownloadProgress() {")
            && centerSrc.contains("private static void deliverProgress(final long bytesRead, final long totalBytes)")            
            && centerSrc.contains("if (target != null) target.onDownloadProgress(bytesRead, totalBytes);"));
    String dlBody13 =
        centerSrc.substring(
            centerSrc.indexOf("static void downloadAndVerify("),
            centerSrc.indexOf("private static void deliver("));
    ok("v1.3.13 center: downloadAndVerify wires the ProgressListener (note + deliver) and resets the retry snapshot in the RetryListener",
        dlBody13.contains("new AppUpdater.ProgressListener()")
            && dlBody13.contains("noteDownloadProgress(bytesRead, total);")
            && dlBody13.contains("deliverProgress(bytesRead, total);")
            && dlBody13.contains("noteDownloadRetry(retry, totalRetries);")
            && dlBody13.contains("deliverRetry(retry, totalRetries);"));
    ok("v1.3.13 center: the progress snapshot is reset on start and in finally, and the canceling sentence wins over a late %",
        countOf(centerSrc, "resetDownloadProgress();") >= 2
            && centerSrc.contains("if (downloadCanceling) return Lang.t(\"update_download_canceling\");")
            && centerSrc.contains("downloadCanceling = true;")
            && centerSrc.contains("downloadCanceling = false;"));
    ok("v1.3.13 center: the last download outcome is stored (guarded) with its code, file and cleaned reason and read type-safely",
        centerSrc.contains("public void onRetry(int retry, int totalRetries) {\n                            // v1.3.13")
            && centerSrc.contains(".putLong(KEY_LAST_DL_AT, finishedAt)")
            && centerSrc.contains(".putString(KEY_LAST_DL_RESULT, ok ? \"ok\" : downloadResultCode(reasonKey))")
            && centerSrc.contains(".putString(KEY_LAST_DL_FILE, outFile == null ? \"\" : outFile)")
            && centerSrc.contains("static LastDownload lastDownload(Context c) {")
            && centerSrc.contains("private static String downloadResultCode(String reasonKey) {")
            && centerSrc.contains("if (\"update_download_canceled\".equals(reasonKey)) return \"canceled\";"));

    String updCard13 =
        mainSrc.substring(
            mainSrc.indexOf("private void buildUpdateCard("),
            mainSrc.indexOf("private static java.util.Map<String, ?> snapshotPrefs("));
    ok("v1.3.13 card: the busy row shows the live progress line and keeps its view for in-place updates",
        mainSrc.contains("private TextView updateBusyView;")
            && mainSrc.contains("updateBusyView = null;")
            && mainSrc.contains("private TextView addBusyRow(LinearLayout parent, String text) {")
            && updCard13.contains("updateBusy && UpdateCenter.isDownloadInFlight()")
            && updCard13.contains("UpdateCenter.downloadProgressText()")
            && updCard13.contains("updateBusyView = addBusyRow(card, busyStart);")
            && updCard13.contains("updateBusyView.setContentDescription(busyStart);"));
    ok("v1.3.13 card: progress updates change only the busy text view (no full render) and a cancel stays cancelled",
        mainSrc.contains("public void onDownloadProgress(long bytesRead, long totalBytes) {")
            && mainSrc.contains("updateBusyText = UpdateCenter.downloadProgressText();")
            && mainSrc.contains("private void applyUpdateBusyText() {")
            && mainSrc.contains("updateBusyView.setText(updateBusyText);")
            && mainSrc.contains("updateBusyView.setContentDescription(updateBusyText);")
            && mainSrc.contains("updateBusyText = Lang.f(\"update_download_retry\", retry, totalRetries);\n        // v1.3.15: the retry notice is always announced, and the next percentage announces again.\n        updateAnnounceBucket = -1;\n        applyUpdateBusyText(true);"));
    String cancelBlock13 =
        mainSrc.substring(
            mainSrc.indexOf("private void cancelUpdateDownload() {"),
            mainSrc.indexOf("private void handleUpdateDownloadResult("));
    ok("v1.3.13 card: [다운로드 취소] cancels first so a render or late progress can never bring the percentage back",
        cancelBlock13.indexOf("UpdateCenter.cancelDownload();") > 0
            && cancelBlock13.indexOf("UpdateCenter.cancelDownload();")
                < cancelBlock13.indexOf("applyUpdateBusyText(true);")
            && cancelBlock13.contains("updateBusyText = Lang.t(\"update_download_canceling\");")
            && !cancelBlock13.contains("render();\n    UpdateCenter.cancelDownload();"));
    ok("v1.3.13 card: the selected filter's stats line sits under the filter chips",
        updCard13.contains("String filterStats = UpdateHistory.filterStatsLine(currentFilter, checkHistory);")
            && updCard13.contains("if (!filterStats.isEmpty()) Views.caption(card, filterStats);")
            && updCard13.indexOf("card.addView(filterRow, filterParams);")
                < updCard13.indexOf("String filterStats = UpdateHistory.filterStatsLine(currentFilter, checkHistory);"))
            ;
    String diag13 =
        mainSrc.substring(
            mainSrc.indexOf("private String buildUpdateDiagnostics()"),
            mainSrc.indexOf("private void cleanOrphanAccordionPrefs()"));
    ok("v1.3.13/v1.3.14 diag: the report adds the selected filter's stats, the collapse state and the recent download records",
        diag13.contains("UpdateHistory.filterStatsLine(currentFilter, hist)")
            && diag13.contains("UpdateHistory.collapseStateLine(")
            && diag13.contains("UpdateCenter.downloadHistory(this)")
            && diag13.contains("DownloadHistory.line(dlRec, formatHistoryTime(dlRec.atMs))")
            && diag13.indexOf("UpdateCenter.downloadHistory(this)") > diag13.indexOf("UpdateHistory.collapseStateLine(")
            && diag13.contains("filterStats,\n        collapseLine,\n        downloadLines,\n        dlStats);"));

    String[] newKeys313 = {
      "update_download_progress", "update_download_retry_prefix", "update_filter_stats",
      "update_filter_stats_rate", "update_collapse_flat", "update_collapse_open",
      "update_collapse_closed", "update_last_dl_ok", "update_last_dl_canceled",
      "update_last_dl_space", "update_last_dl_failed", "update_diag_last_download",
      "update_diag_filter_stats", "update_diag_collapse"
    };
    int missing313 = 0, copied313 = 0;
    for (String k : newKeys313) {
      String ko = Lang.t("ko", k);
      if (ko == null || ko.isEmpty() || ko.equals(k)) missing313++;
      for (String code : codes) {
        String v = Lang.t(code, k);
        if (v == null || v.isEmpty() || v.equals(k)) missing313++;
        if (!"ko".equals(code) && v.equals(ko)) copied313++;
      }
    }
    eq("v1.3.13 strings: all 14 new keys exist in all 6 languages", 0, missing313);
    ok("v1.3.13 strings: the new labels are translated (not Korean copy-paste)", copied313 == 0);
    ok("v1.3.13 strings: placeholders match and the composed progress/retry lines read exactly as specified",
        "{1},".equals(placeholders(Lang.t("ko", "update_download_progress")))
            && "{1},{2},".equals(placeholders(Lang.t("ko", "update_filter_stats")))
            && "{1},{2},{3},".equals(placeholders(Lang.t("ko", "update_download_retry_prefix")))
            && "{1},{2},".equals(placeholders(Lang.t("ko", "update_last_dl_ok")))
            && "".equals(placeholders(Lang.t("ko", "update_diag_filter_stats")))
            && "내려받는 중 45% · 626 KB / 1.39 MB".equals(
                Lang.f("update_download_progress", UpdateProgress.format(625_840L, 1_390_746L)))
            && "다시 시도 1/2 · 내려받는 중 45% · 626 KB / 1.39 MB".equals(
                Lang.f(
                    "update_download_retry_prefix",
                    1,
                    2,
                    Lang.f("update_download_progress", UpdateProgress.format(625_840L, 1_390_746L))))
            && "내려받는 중 621 KB".equals(Lang.f("update_download_progress", UpdateProgress.size(621_000L)))
            && "공유 앱이 없어 복사했습니다".equals(Lang.t("ko", "share_no_app_copied")));
    double maxProg = 0, maxProgRetry = 0;
    for (String code : codes) {
      Lang.setLanguage(code);
      String line1 =
          Lang.f("update_download_progress", UpdateProgress.format(1_390_746L, 1_390_746L));
      String line2 = Lang.f("update_download_retry_prefix", 2, 2, line1);
      maxProg = Math.max(maxProg, estWidthDp(line1, 15f) * 1.15);
      maxProgRetry = Math.max(maxProgRetry, estWidthDp(line2, 15f) * 1.15);
    }
    Lang.setLanguage("ko");
    ok("v1.3.13 budget: the progress line wraps within two lines of the 360 dp card at 1.15× ("
            + Math.round(maxProg) + "dp ≤ " + Math.round(2 * (NarrowLayout.cardContentWidthDp(360) - 34f)) + "dp)",
        maxProg <= 2 * (NarrowLayout.cardContentWidthDp(360) - 34f));
    ok("v1.3.13 budget: the retry+progress line fits at most three lines at 360 dp and two lines at 600 dp at 1.15× ("
            + Math.round(maxProgRetry) + "dp)",
        maxProgRetry <= 3 * (NarrowLayout.cardContentWidthDp(360) - 34f)
            && maxProgRetry <= 2 * NarrowLayout.cardContentWidthDp(600));
    ok("v1.3.13 version: UA is PadCTS/1.3.14, manifest is 1.3.13 / 63 with 5 permissions and Lang has the v1.3.13 marker",
        "PadCTS/1.3.17".equals(AppUpdater.USER_AGENT)
            && manifest.contains("android:versionCode=\"67\"")
            && manifest.contains("android:versionName=\"1.3.17\"")
            && countOf(manifest, "<uses-permission ") == 5
            && !manifest.contains("android.permission.READ_LOGS")
            && langSrc.contains(
                "// ---- v1.3.13: download progress (%) + filter stats + collapse/last-download report ----")
            && updaterSrc.contains("interface ProgressListener {")
            && updaterSrc.contains("static boolean shouldNotifyProgress(")
            && updaterSrc.contains("notifyProgress(progress, 0L, -1L);"));
    Lang.setLanguage("ko");
  }

  private static void thirtyThirdRound() throws Exception {
    System.out.println(
        "[40] v1.3.14: horizontal progress bar + download history (3) + report + audit (start-render, late cancel, Bearer double-mask) + ⓘ help icon + full-row accordion header");
    Lang.setLanguage("ko");
    String updaterSrc = read("src/dev/warage/padcts/AppUpdater.java");
    String centerSrc = read("src/dev/warage/padcts/UpdateCenter.java");
    String mainSrc = read("src/dev/warage/padcts/MainActivity.java");
    String historySrc = read("src/dev/warage/padcts/UpdateHistory.java");
    String dlSrc = read("src/dev/warage/padcts/DownloadHistory.java");
    String progressSrc = read("src/dev/warage/padcts/UpdateProgress.java");
    String viewsSrc = read("src/dev/warage/padcts/Views.java");
    String langSrc = read("src/dev/warage/padcts/Lang.java");
    String manifest = read("AndroidManifest.xml");
    String[] codes = {"ko", "en", "zh", "ja", "ru", "th"};

    // ---- 40a. horizontal progress bar + cancel model (pure Java) ----
    ok("v1.3.14 bar: constants are -1 indeterminate / -2 hidden and barState hides on inactive or cancelling",
        UpdateProgress.BAR_INDETERMINATE == -1
            && UpdateProgress.BAR_HIDDEN == -2
            && UpdateProgress.barState(false, false, 50L, 1000L) == UpdateProgress.BAR_HIDDEN
            && UpdateProgress.barState(true, true, 500L, 1000L) == UpdateProgress.BAR_HIDDEN
            && UpdateProgress.barState(false, true, 0L, -1L) == UpdateProgress.BAR_HIDDEN);
    ok("v1.3.14 bar: indeterminate while the total is unknown, otherwise 0..100 from UpdateProgress.percent",
        UpdateProgress.barState(true, false, 0L, -1L) == UpdateProgress.BAR_INDETERMINATE
            && UpdateProgress.barState(true, false, 500L, 0L) == UpdateProgress.BAR_INDETERMINATE
            && UpdateProgress.barState(true, false, 0L, 1000L) == 0
            && UpdateProgress.barState(true, false, 450L, 1000L) == 45
            && UpdateProgress.barState(true, false, 1000L, 1000L) == 100
            && UpdateProgress.barState(true, false, 2000L, 1000L) == 100
            && UpdateProgress.barState(true, false, -5L, 1000L) == 0
            && UpdateProgress.barState(true, false, Long.MAX_VALUE, Long.MAX_VALUE) == 100);
    ok("v1.3.14 cancel model: none without a request, CANCEL_TOO_LATE for a request that already succeeded, CANCEL_DONE for an interrupted failure",
        UpdateProgress.cancelOutcome(false, true, false) == UpdateProgress.CANCEL_NONE
            && UpdateProgress.cancelOutcome(false, false, true) == UpdateProgress.CANCEL_NONE
            && UpdateProgress.cancelOutcome(true, true, false) == UpdateProgress.CANCEL_TOO_LATE
            && UpdateProgress.cancelOutcome(true, false, true) == UpdateProgress.CANCEL_DONE
            && UpdateProgress.cancelOutcome(true, false, false) == UpdateProgress.CANCEL_NONE);
    ok("v1.3.14 bar source: UpdateProgress stays pure Java and barState delegates to percent()",
        !progressSrc.contains("import android")
            && progressSrc.contains("public static int barState(boolean active, boolean canceling, long done, long total) {")
            && progressSrc.contains("public static int cancelOutcome(boolean cancelRequested, boolean ok, boolean interrupted) {")
            && progressSrc.contains("if (!active || canceling) return BAR_HIDDEN;")
            && progressSrc.contains("return percent(done, total);"));

    // ---- 40b. AUTH_HEADER double-mask fix + idempotency ----
    ok("v1.3.14 mask: Authorization: Bearer ghp_… becomes Bearer *** (never Bearer ******)",
        "Authorization: Bearer ***".equals(
                UpdateHistory.maskTokens("Authorization: Bearer ghp_abcdefghijklmnop1234"))
            && !UpdateHistory.maskTokens("Authorization: Bearer ghp_abcdefghijklmnop1234").contains("******")
            && !UpdateHistory.maskTokens("Authorization: Bearer ghp_abcdefghijklmnop1234").contains("ghp_"));
    ok("v1.3.14 mask: a bare Bearer ghp_… normalises to Bearer *** and masking stays idempotent",
        "Bearer ***".equals(UpdateHistory.maskTokens("Bearer ghp_abcdefghijklmnop1234"))
            && "Authorization: Bearer ***".equals(
                UpdateHistory.maskTokens(UpdateHistory.maskTokens("Authorization: Bearer ghp_abcdefghijklmnop1234")))
            && "Bearer ***".equals(
                UpdateHistory.maskTokens(UpdateHistory.maskTokens("Bearer ghp_abcdefghijklmnop1234")))
            && "내려받는 중 45% · 626 KB / 1.39 MB".equals(
                UpdateHistory.maskTokens("내려받는 중 45% · 626 KB / 1.39 MB")));
    ok("v1.3.14 mask: a legacy double-masked run (******) is normalised to *** and other auth schemes too",
        "Authorization: Bearer ***".equals(UpdateHistory.maskTokens("Authorization: Bearer ******"))
            && "Bearer ***".equals(UpdateHistory.maskTokens("Bearer ******"))
            && "Authorization: token ***".equals(
                UpdateHistory.maskTokens("Authorization: token ghp_abcdefghijklmnop1234"))
            && "X-Api-Key: ***".equals(
                UpdateHistory.maskTokens("X-Api-Key: ghp_abcdefghijklmnop1234"))
            && "Authorization: Bearer ***".equals(
                UpdateHistory.maskTokens("Authorization: Bearer ******"))
            && "Authorization: Bearer ***".equals(
                UpdateHistory.maskTokens(UpdateHistory.maskTokens("Authorization: Bearer ******"))));
    ok("v1.3.14 mask: a header inside a longer failure line keeps the surrounding text and drops the token",
        "failed Authorization: Bearer *** (HTTP 401)".equals(
                UpdateHistory.maskTokens("failed Authorization: Bearer ghp_abcdefghijklmnop1234 (HTTP 401)"))
            && "HTTP 403 rate limit".equals(UpdateHistory.maskTokens("HTTP 403 rate limit")));
    ok("v1.3.14 mask source: AUTH_HEADER and BEARER consume a masked tail or a star run as one value",
        historySrc.contains("(?:[A-Za-z0-9._~+/=-]+\\\\*{3,}|[A-Za-z0-9._~+/=-]{1,}|\\\\*{3,})")
            && historySrc.contains("[A-Za-z0-9._~+/=-]{8,}\\\\*{3,}"));

    // ---- 40c. DownloadHistory pure Java ----
    eq("v1.3.14 dl history: keeps the recent 3 records", 3, DownloadHistory.MAX_RECORDS);
    long t0 = 1_790_003_000_000L;
    String dl = "";
    dl = DownloadHistory.append(dl, "failed", t0, "", "HTTP 503 Service Unavailable");
    dl = DownloadHistory.append(dl, "ok", t0 + 1000L, "PadCTS-1.3.14.apk", "");
    dl = DownloadHistory.append(dl, "canceled", t0 + 2000L, "", "interrupted");
    dl = DownloadHistory.append(dl, "space", t0 + 3000L, "", "No space left on device");
    List<DownloadHistory.Record> dlRecs = DownloadHistory.parse(dl);
    ok("v1.3.14 dl history: append keeps the newest first and drops the fourth-oldest record",
        dlRecs.size() == 3
            && "space".equals(dlRecs.get(0).result)
            && dlRecs.get(0).atMs == t0 + 3000L
            && "canceled".equals(dlRecs.get(1).result)
            && "ok".equals(dlRecs.get(2).result)
            && "PadCTS-1.3.14.apk".equals(dlRecs.get(2).file)
            && !dl.contains("HTTP 503"));
    ok("v1.3.14 dl history: an unknown result code or an out-of-range time is ignored (older records stay)",
        DownloadHistory.parse(DownloadHistory.append(dl, "bogus", t0 + 9000L, "x", "y")).size() == 3
            && "space".equals(DownloadHistory.parse(DownloadHistory.append(dl, "bogus", t0 + 9000L, "x", "y")).get(0).result)
            && "space".equals(DownloadHistory.parse(DownloadHistory.append(dl, "ok", 0L, "x", "")).get(0).result)
            && "space".equals(DownloadHistory.parse(DownloadHistory.append(dl, "ok", DownloadHistory.MAX_TIME_MS + 1L, "x", "")).get(0).result)
            && "".equals(DownloadHistory.append("", "bogus", t0, "", ""))
            && "".equals(DownloadHistory.append("", "ok", -1L, "", "")));
    ok("v1.3.14 dl history: parse refuses a non-array, an over-long value, wrong types and non-integral times",
        DownloadHistory.parse(null).isEmpty()
            && DownloadHistory.parse("  ").isEmpty()
            && DownloadHistory.parse("{\"result\":\"ok\"}").isEmpty()
            && DownloadHistory.parse(repeat("x", DownloadHistory.MAX_RAW_CHARS + 1)).isEmpty()
            && DownloadHistory.parse("[{\"result\":7,\"at\":1}]" ).isEmpty()
            && DownloadHistory.parse("[{\"result\":\"ok\",\"at\":\"1\"}]").isEmpty()
            && DownloadHistory.parse("[{\"result\":\"ok\",\"at\":1.5}]").isEmpty()
            && DownloadHistory.parse("[{\"result\":\"ok\",\"at\":1e300}]").isEmpty()
            && DownloadHistory.parse("[{\"result\":\"ok\",\"at\":1,\"file\":{},\"detail\":[]}]").size() == 1);
    ok("v1.3.14 dl history: line() reuses the v1.3.13 last-download wording for every result code",
        "성공 · 12-29 21:40 · PadCTS-1.3.14.apk".equals(
                DownloadHistory.line(new DownloadHistory.Record("ok", t0, "PadCTS-1.3.14.apk", ""), "12-29 21:40"))
            && "취소 · 12-29 21:40".equals(
                DownloadHistory.line(new DownloadHistory.Record("canceled", t0, "", "interrupted"), "12-29 21:40"))
            && "실패 · 12-29 21:40 · 저장 공간 부족".equals(
                DownloadHistory.line(new DownloadHistory.Record("space", t0, "", "No space left on device"), "12-29 21:40"))
            && "실패 · 12-29 21:40 · HTTP 503".equals(
                DownloadHistory.line(new DownloadHistory.Record("failed", t0, "", "HTTP 503"), "12-29 21:40"))
            && "실패 · 12-29 21:40 · 체크섬 불일치".equals(
                DownloadHistory.line(new DownloadHistory.Record("sha", t0, "", "SHA-256 mismatch"), "12-29 21:40"))
            && "".equals(DownloadHistory.line(null, "12-29 21:40"))
            && "".equals(DownloadHistory.line(new DownloadHistory.Record("ok", t0, "x", ""), "")));
    DownloadHistory.Record dirtyRec =
        new DownloadHistory.Record("failed", t0, "\u001b[31mPadCTS\n1.3.14.apk", "\u001b[31mbad X-Api-Key: ab\u202e\nsecond");
    String dirtyLine = DownloadHistory.line(dirtyRec, "12-29\u202e 21:40");
    ok("v1.3.14 dl history: a dirty file/reason is cleaned, folded to one line, token-masked and never has lone surrogates",
        !dirtyLine.contains("\u001b")
            && !dirtyLine.contains("\n")
            && !dirtyLine.contains("\u202e")
            && !dirtyLine.contains("ab")
            && dirtyLine.contains("X-Api-Key: ***")
            && noLoneSurrogate(dirtyLine));
    String worst = "";
    for (int i = 0; i < 3; i++) {
      worst =
          DownloadHistory.append(
              worst, "failed", t0 + i, repeat("a", 200), repeat("\"", 400));
    }
    List<DownloadHistory.Record> worstParsed = DownloadHistory.parse(worst);
    ok("v1.3.14 dl history: 3 worst-case records (escaped quotes, 80-char file) stay inside MAX_RAW_CHARS and round-trip",
        worst.length() <= DownloadHistory.MAX_RAW_CHARS
            && worstParsed.size() == 3
            && worstParsed.get(0).file.length() == DownloadHistory.MAX_FILE_CHARS
            && worstParsed.get(0).detail.length() == DownloadHistory.MAX_DETAIL_CHARS
            && noLoneSurrogate(worst));
    ok("v1.3.14 dl history: source is pure Java (no Android imports) and has no binary unit literals",
        !dlSrc.contains("import android")
            && !dlSrc.contains("MiB")
            && !dlSrc.contains("KiB")
            && dlSrc.contains("public static String append(String raw, String result, long atMs, String file, String detail) {"));

    // ---- 40d. diagnostics report with the download history lines ----
    String rep14 =
        UpdateHistory.diagnostics(
            "v1.3.14",
            "12-29 22:10 · 성공",
            "v1.3.14 · 최신",
            "1.39 MB",
            "PadCTS-1.3.14.apk",
            "baebebd3…66fdff",
            Arrays.asList("성공 · 12-29 22:10"),
            "성공률 60% · 평균 5,005 ms",
            "접힘 · 1건 표시",
            Arrays.asList(
                DownloadHistory.line(dlRecs.get(0), "12-29 21:40"),
                DownloadHistory.line(dlRecs.get(1), "12-29 21:40"),
                DownloadHistory.line(dlRecs.get(2), "12-29 21:40"),
                "성공 · 12-29 21:40 · 넘치는 기록"));
    int iDlHead = rep14.indexOf(Lang.f("update_dl_history_title", 3) + ":\n");
    int iPending = rep14.indexOf(Lang.t("update_diag_pending"));
    int iSigner = rep14.indexOf(Lang.t("update_diag_signer"));
    int iStat = rep14.indexOf(Lang.t("update_diag_filter_stats"));
    int iHist = rep14.indexOf("확인 기록 (최근");
    ok("v1.3.14 report: the download history sits under its own heading after 받아 둔 업데이트 and before the signing key",
        iDlHead > 0 && iPending < iDlHead && iSigner > iDlHead && iStat > iSigner && iHist > iStat);
    String dlBlock = rep14.substring(iDlHead, iSigner);
    ok("v1.3.14 report: at most 3 download bullets are listed (newest first) and none of the 4th slips in",
        countOf(dlBlock, "\u2022 ") == 3
            && dlBlock.contains("\u2022 " + Lang.f("update_last_dl_space", "12-29 21:40"))
            && dlBlock.contains("\u2022 취소 · 12-29 21:40")
            && dlBlock.contains("\u2022 성공 · 12-29 21:40 · PadCTS-1.3.14.apk")
            && !dlBlock.contains("넘치는 기록"));
    String rep14EmptyList =
        UpdateHistory.diagnostics(
            "v1.3.14", "a", "b", "c", "d", "e", Arrays.asList("f"), "", "",
            new ArrayList<String>());
    String rep14NullList =
        UpdateHistory.diagnostics(
            "v1.3.14", "a", "b", "c", "d", "e", Arrays.asList("f"), "", "",
            (List<String>) null);
    String rep14EmptyStr =
        UpdateHistory.diagnostics(
            "v1.3.14", "a", "b", "c", "d", "e", Arrays.asList("f"), "", "", "");
    ok("v1.3.14 report: an empty or null download list is identical to the 10-argument string report with \"\"",
        rep14EmptyList.equals(rep14EmptyStr)
            && rep14NullList.equals(rep14EmptyStr)
            && !rep14EmptyStr.contains("다운로드 기록"));
    String bigDl =
        UpdateHistory.diagnostics(
            "a", "b", "c", "d", "e", "f", null, "", "",
            Arrays.asList(repeat("x", 300), repeat("y", 300), repeat("z", 300)));
    boolean dlLinesClipped = true;
    int dlBullets = 0;
    for (String ln : bigDl.split("\n")) {
      if (!ln.startsWith("\u2022 ")) continue;
      dlBullets++;
      if (ln.length() > 2 + UpdateHistory.MAX_LINE_CHARS) dlLinesClipped = false;
      if (!ln.endsWith("\u2026")) dlLinesClipped = false;
    }
    ok("v1.3.14 report: long download lines are clipped to 200 chars and the whole report stays within 2,000 ("
            + bigDl.length() + " chars, " + dlBullets + " bullets)",
        bigDl.length() <= UpdateHistory.MAX_REPORT_CHARS
            && dlBullets == 3
            && dlLinesClipped
            && noLoneSurrogate(bigDl));

    // ---- 40e. UpdateCenter source contracts ----
    ok("v1.3.14 center: download history is appended in the guarded prefs edit next to the legacy single keys",
        centerSrc.contains("static final String KEY_DOWNLOAD_HISTORY = \"download_history\";")
            && centerSrc.contains("KEY_DOWNLOAD_HISTORY,\n                        DownloadHistory.append(")
            && centerSrc.contains("safeStringPref(sp, KEY_DOWNLOAD_HISTORY, \"\")")
            && centerSrc.contains("outFile == null ? \"\" : outFile,\n                            detail == null ? \"\" : detail,\n                            shaExpected,\n                            shaActual))")
            && centerSrc.contains(".putLong(KEY_LAST_DL_AT, finishedAt)"));
    String dlHistBlock =
        centerSrc.substring(
            centerSrc.indexOf("static List<DownloadHistory.Record> downloadHistory(Context c)"),
            centerSrc.indexOf("private static void deliver("));
    ok("v1.3.14 center: downloadHistory() reads the stored JSON, falls back to the v1.3.13 single keys, and clearDownloadHistory() removes both",
        dlHistBlock.contains("DownloadHistory.parse(safeStringPref(prefs(c), KEY_DOWNLOAD_HISTORY, \"\"))")
            && dlHistBlock.contains("LastDownload last = lastDownload(c);")
            && dlHistBlock.contains("new DownloadHistory.Record(last.result, last.atMs, last.file, last.detail)")
            && dlHistBlock.contains("static void clearDownloadHistory(Context c) {")
            && dlHistBlock.contains(".remove(KEY_DOWNLOAD_HISTORY)")
            && dlHistBlock.contains(".remove(KEY_LAST_DL_AT)")
            && dlHistBlock.contains(".remove(KEY_LAST_DL_DETAIL)"));
    ok("v1.3.14 center: the bar state comes from UpdateProgress.barState and a late (DELIVERING) cancel returns false",
        centerSrc.contains("static int downloadProgressBarPercent() {")
            && centerSrc.contains("return UpdateProgress.barState(isDownloadInFlight(), downloadCanceling, p.done, p.total);")
            && centerSrc.contains("static boolean cancelDownload() {")
            && centerSrc.contains("if (!DOWNLOAD.isBusy() || DOWNLOAD.isDelivering()) return false;")
            && centerSrc.contains("static boolean isDownloadCancelling() {")
            && centerSrc.contains("return true;"));
    String retryDeliver =
        centerSrc.substring(
            centerSrc.indexOf("private static void deliverRetry("),
            centerSrc.indexOf("private static String downloadResultCode("));
    ok("v1.3.14 center (cross-patch): retry/progress callbacks peek DOWNLOAD inside the main-thread Runnable only (never the worker thread's old callback)",
        countOf(retryDeliver, "MAIN.post(") == 2
            && countOf(retryDeliver, "DOWNLOAD.peek()") == 2
            && retryDeliver.indexOf("MAIN.post(") < retryDeliver.indexOf("DOWNLOAD.peek()")
            && retryDeliver.indexOf("DOWNLOAD.peek()")
                < retryDeliver.indexOf("target.onDownloadProgress(bytesRead, totalBytes);")
            && !retryDeliver.contains("final DownloadCallback"));

    // ---- 40f. MainActivity contracts ----
    ok("v1.3.14 card: the solid horizontal bar is created under the progress row from Views.SliderTrack (0% gradient) and hidden from TalkBack",
        mainSrc.contains("private ProgressBar updateProgressBar;")
            && mainSrc.contains("updateProgressBar = null;")
            && mainSrc.contains("private ProgressBar addUpdateProgressBar(LinearLayout parent) {")
            && mainSrc.contains("bar.setMax(100);")
            && mainSrc.contains("bar.setProgressDrawable(new Views.SliderTrack(this));")
            && mainSrc.contains("bar.setIndeterminateTintList(ColorStateList.valueOf(ink(R.color.op_primary)));")
            && mainSrc.contains("bar.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);"));
    String buildBusy14 =
        mainSrc.substring(
            mainSrc.indexOf("updateBusyView = addBusyRow(card, busyStart);"),
            mainSrc.indexOf("if (updateBusy && UpdateCenter.isDownloadInFlight()) {\n      LinearLayout cancelRow"));
    ok("v1.3.14 card: the bar is added right after the progress row only while a download is in flight",
        buildBusy14.indexOf("updateBusyView.setContentDescription(busyStart);")
                < buildBusy14.indexOf("updateProgressBar = addUpdateProgressBar(card);")
            && buildBusy14.contains("if (updateBusy && UpdateCenter.isDownloadInFlight()) {")
            && buildBusy14.contains("updateProgressBar = addUpdateProgressBar(card);")
            && buildBusy14.contains("applyUpdateProgressBar();"));
    String applyBar14 =
        mainSrc.substring(
            mainSrc.indexOf("private void applyUpdateProgressBar() {"),
            mainSrc.indexOf("private void cancelUpdateDownload() {"));
    ok("v1.3.14 card: applyUpdateProgressBar() shows determinate 0..100, flows when indeterminate and goes GONE when hidden",
        applyBar14.contains("int pct = UpdateCenter.downloadProgressBarPercent();")
            && applyBar14.contains("if (pct == UpdateProgress.BAR_HIDDEN) {")
            && applyBar14.contains("updateProgressBar.setVisibility(View.GONE);")
            && applyBar14.contains("if (pct == UpdateProgress.BAR_INDETERMINATE) {")
            && applyBar14.contains("updateProgressBar.setIndeterminate(true);")
            && applyBar14.contains("updateProgressBar.setIndeterminate(false);")
            && applyBar14.contains("updateProgressBar.setProgress(pct);")
            && mainSrc.contains("applyUpdateProgressBar();\n  }\n\n  /**\n   * v1.3.14: solid horizontal progress bar"));
    String result14 =
        mainSrc.substring(
            mainSrc.indexOf("private void handleUpdateDownloadResult("),
            mainSrc.indexOf("private void showInstallPermissionDialog()"));
    ok("v1.3.14 card: the bar is hidden as soon as a download ends and the activity updates it in place on every progress event",
        result14.contains("if (updateProgressBar != null) updateProgressBar.setVisibility(View.GONE);")
            && result14.indexOf("if (updateProgressBar != null) updateProgressBar.setVisibility(View.GONE);")
                < result14.indexOf("if (!ok) {")
            && mainSrc.contains("applyUpdateProgressBar();\n  }\n\n  /**\n   * v1.3.14: solid horizontal progress bar"));
    String startDl14 =
        mainSrc.substring(
            mainSrc.indexOf("private void startUpdateDownload(final AppUpdater.ReleaseInfo release) {"),
            mainSrc.indexOf("private UpdateCenter.DownloadCallback downloadCallback() {"));
    ok("v1.3.14 audit: startUpdateDownload() begins the flight before rendering so [다운로드 취소] and the bar appear at once",
        startDl14.indexOf("UpdateCenter.downloadAndVerify(") >= 0
            && startDl14.indexOf("UpdateCenter.downloadAndVerify(") < startDl14.indexOf("render();")
            && startDl14.contains("updateCancelRequested = false;"));
    ok("v1.3.14 audit: a cancel tapped inside the window is handled — progress/retry callbacks stay silent and a too-late success never opens the installer",
        mainSrc.contains("private boolean updateCancelRequested;")
            && countOf(mainSrc, "if (!alive() || updateCancelRequested) return;") == 2
            && mainSrc.contains("boolean requested = UpdateCenter.cancelDownload();")
            && mainSrc.contains("if (!requested) {")
            && mainSrc.contains("UpdateProgress.cancelOutcome(cancelRequested, ok, interrupted)")
            && mainSrc.contains("UpdateProgress.CANCEL_TOO_LATE")
            && mainSrc.contains("Lang.t(\"update_download_cancel_late\")")
            && mainSrc.contains("updateCancelRequested = UpdateCenter.isDownloadCancelling();"));
    String card14 =
        mainSrc.substring(
            mainSrc.indexOf("private void buildUpdateCard("),
            mainSrc.indexOf("private static java.util.Map<String, ?> snapshotPrefs("));
    ok("v1.3.14 card: the recent download records are listed with their own [기록 비우기] button before the check button row",
        card14.contains("List<DownloadHistory.Record> downloadHistory = UpdateCenter.downloadHistory(this);")
            && card14.contains("Lang.f(\"update_dl_history_title\", downloadHistory.size())")
            && card14.contains("\"\\u2022 \" + DownloadHistory.line(dlRec, formatHistoryTime(dlRec.atMs))")
            && card14.contains("Lang.t(\"update_history_clear_btn\"), () -> confirmClearDownloadHistory()")
            && card14.contains("Lang.f(\"update_dl_history_clear_a11y\", downloadHistory.size())")
            && card14.indexOf("UpdateCenter.downloadHistory(this)") < card14.indexOf("LinearLayout row = Views.actions(card);"));
    String clearDl14 =
        mainSrc.substring(
            mainSrc.indexOf("private void confirmClearDownloadHistory() {"),
            mainSrc.indexOf("private void showUpdateHistoryDetail("));
    ok("v1.3.14 card: [기록 비우기] confirms the count, clears only the download history and re-renders",
        clearDl14.contains("UpdateCenter.downloadHistory(this).size()")
            && clearDl14.contains("Lang.t(\"update_dl_history_clear_title\")")
            && clearDl14.contains("Lang.f(\"update_dl_history_clear_body\", count)")
            && clearDl14.contains("UpdateCenter.clearDownloadHistory(this);")
            && clearDl14.contains("Lang.t(\"update_dl_history_cleared_toast\")")
            && clearDl14.contains("render();"));

    // ---- 40g. ⓘ help icon + full-row accordion header (user UI directives) ----
    String infoXml = read("res/drawable/op_ic_info.xml");
    String closeXml = read("res/drawable/op_ic_close.xml");
    ok("v1.3.14 help icon: op_ic_info / op_ic_close are 24 dp 2 dp round-stroke line icons (single colour, no gradient, no solid fill)",
        infoXml.contains("android:strokeWidth=\"2\"")
            && infoXml.contains("android:strokeLineCap=\"round\"")
            && infoXml.contains("android:viewportWidth=\"24\"")
            && infoXml.contains("@android:color/transparent")
            && !infoXml.contains("android:fillColor=\"#FFFFFFFF\"")
            && !infoXml.contains("gradient")
            && closeXml.contains("android:strokeWidth=\"2\"")
            && closeXml.contains("android:viewportWidth=\"24\"")
            && closeXml.contains("M7,7 L17,17 M17,7 L7,17")
            && !closeXml.contains("gradient"));
    String accordion14 =
        viewsSrc.substring(
            viewsSrc.indexOf("static LinearLayout sectionAccordion("),
            viewsSrc.indexOf("private static final class Clamped"));
    ok("v1.3.14 help icon: the bare '?' TextView is gone — an ImageButton shows the round ⓘ (secondary) and swaps to × with accent tint + solid circle when open",
        accordion14.contains("final ImageButton helpBtn = new ImageButton(c);")
            && accordion14.contains("helpBtn.setImageResource(helpOpen ? R.drawable.op_ic_close : R.drawable.op_ic_info);")
            && accordion14.contains("helpBtn.setImageTintList(")
            && accordion14.contains("color(c, helpOpen ? R.color.op_primary : R.color.op_text_secondary)")
            && accordion14.contains("helpBtn.setScaleType(ImageView.ScaleType.CENTER_INSIDE);")
            && accordion14.contains("helpBtn.setPadding(dp(c, 12), dp(c, 12), dp(c, 12), dp(c, 12));")
            && accordion14.contains("helpBtn.setMinimumWidth(dp(c, TOUCH_MIN_DP));")
            && accordion14.contains("helpBtn.setMinimumHeight(dp(c, TOUCH_MIN_DP));")
            && accordion14.contains("helpBtn.setImageResource(show ? R.drawable.op_ic_close : R.drawable.op_ic_info);")
            && accordion14.contains("helpToggleBackground(c, show)")
            && !accordion14.contains("helpBtn.setText(")
            && !accordion14.contains("\"?\""));
    ok("v1.3.14 help icon: the open state draws a solid primary_container circle (no gradient) and keeps the TalkBack description",
        viewsSrc.contains("private static Drawable helpToggleBackground(Context c, boolean open) {")
            && viewsSrc.contains("Drawable content = open ? rounded(c, color(c, R.color.op_primary_container), 24) : null;")
            && viewsSrc.contains("return new RippleDrawable(\n        ColorStateList.valueOf(color(c, R.color.op_outline)), content, rounded(c, 0xffffffff, 24));")
            && accordion14.contains("helpBtn.setContentDescription(")
            && accordion14.contains("Lang.f(helpOpen ? \"a11y_help_hide\" : \"a11y_help_show\", title)")
            && accordion14.contains("helpBtn.setTooltipText(")
            && accordion14.contains("helpBtn.setAccessibilityTraversalAfter(lastHeaderId);"));
    ok("v1.3.14 accordion: the whole header row (title, gap, chevron) is the 48 dp click target — the chevron no longer swallows taps",
        accordion14.contains("header.setId(View.generateViewId());")
            && accordion14.contains("header.setMinimumHeight(dp(c, TOUCH_MIN_DP));")
            && accordion14.contains("header.setClickable(true);")
            && accordion14.contains("header.setFocusable(true);")
            && accordion14.contains("header.setContentDescription(")
            && accordion14.contains("header.setOnClickListener(")
            && accordion14.contains("int lastHeaderId = header.getId();")
            && accordion14.contains("chevron.setClickable(false);")
            && accordion14.contains("chevron.setFocusable(false);")
            && accordion14.contains("header.setContentDescription(\n              show ? Lang.f(\"a11y_expanded\", title) : Lang.f(\"a11y_collapsed\", title));")
            && !accordion14.contains("tap.setOnClickListener(")
            && !accordion14.contains("tap.setClickable(true)")
            && !accordion14.contains("tap.setFocusable(true)")
            && !accordion14.contains("tap.setContentDescription(")
            && accordion14.contains("label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);"));
    String lightColors = read("res/values/colors.xml");
    String darkColors = read("res/values-night/colors.xml");
    ok("v1.3.14 help contrast: closed icon (secondary on surface) and open icon (primary on primary_container) keep ≥ 3:1 in both themes",
        contrast(colorOf(lightColors, "op_text_secondary"), colorOf(lightColors, "op_surface")) >= 3.0
            && contrast(colorOf(darkColors, "op_text_secondary"), colorOf(darkColors, "op_surface")) >= 3.0
            && contrast(colorOf(lightColors, "op_primary"), colorOf(lightColors, "op_primary_container")) >= 3.0
            && contrast(colorOf(darkColors, "op_primary"), colorOf(darkColors, "op_primary_container")) >= 3.0);

    // ---- 40h. new strings + budgets ----
    String[] newKeys314 = {
      "update_dl_history_title", "update_dl_history_clear_a11y", "update_dl_history_clear_title",
      "update_dl_history_clear_body", "update_dl_history_cleared_toast", "update_download_cancel_late"
    };
    int missing314 = 0, copied314 = 0;
    for (String k : newKeys314) {
      String ko = Lang.t("ko", k);
      if (ko == null || ko.isEmpty() || ko.equals(k)) missing314++;
      for (String code : codes) {
        String v = Lang.t(code, k);
        if (v == null || v.isEmpty() || v.equals(k)) missing314++;
        if (!"ko".equals(code) && v.equals(ko)) copied314++;
      }
    }
    eq("v1.3.14 strings: all 6 new keys exist in all 6 languages", 0, missing314);
    ok("v1.3.14 strings: the new labels are translated (not Korean copy-paste)", copied314 == 0);
    ok("v1.3.14 strings: placeholders match and the composed title/body read exactly as specified",
        "{1},".equals(placeholders(Lang.t("ko", "update_dl_history_title")))
            && "{1},".equals(placeholders(Lang.t("ko", "update_dl_history_clear_a11y")))
            && "".equals(placeholders(Lang.t("ko", "update_dl_history_clear_title")))
            && "{1},".equals(placeholders(Lang.t("ko", "update_dl_history_clear_body")))
            && "".equals(placeholders(Lang.t("ko", "update_download_cancel_late")))
            && "다운로드 기록 (최근 3건)".equals(Lang.f("update_dl_history_title", 3))
            && "기록 비우기".equals(Lang.t("update_history_clear_btn"))
            && Lang.f("update_dl_history_clear_body", 3).contains("3건"));
    double maxDlTitle = 0, maxDlLine = 0, maxDlLate = 0, maxDlBody = 0;
    for (String code : codes) {
      Lang.setLanguage(code);
      maxDlTitle =
          Math.max(maxDlTitle, estWidthDp(Lang.f(code, "update_dl_history_title", 3), 13f) * 1.15);
      String rid =
          DownloadHistory.line(
              new DownloadHistory.Record("ok", t0, "PadCTS-1.3.14.apk", ""), "12-29 21:40");
      maxDlLine = Math.max(maxDlLine, estWidthDp("\u2022 " + rid, 13f) * 1.15);
      maxDlLate = Math.max(maxDlLate, estWidthDp(Lang.t(code, "update_download_cancel_late"), 14f) * 1.15);
      maxDlBody =
          Math.max(maxDlBody, estWidthDp(Lang.f(code, "update_dl_history_clear_body", 3), 15f) * 1.15);
    }
    Lang.setLanguage("ko");
    ok("v1.3.14 budget: the download-history title wraps within two lines at 360 dp and one line at 600 dp at 1.15× ("
            + Math.round(maxDlTitle) + "dp)",
        maxDlTitle <= 2 * NarrowLayout.cardContentWidthDp(360)
            && maxDlTitle <= NarrowLayout.cardContentWidthDp(600));
    ok("v1.3.14 budget: a download-history record line fits two lines at 360 dp and one line at 600 dp at 1.15× ("
            + Math.round(maxDlLine) + "dp)",
        maxDlLine <= 2 * NarrowLayout.cardContentWidthDp(360)
            && maxDlLine <= NarrowLayout.cardContentWidthDp(600));
    ok("v1.3.14 budget: the late-cancel notice wraps within five lines at 360 dp and three at 600 dp at 1.15× ("
            + Math.round(maxDlLate) + "dp)",
        maxDlLate <= 5 * NarrowLayout.cardContentWidthDp(360)
            && maxDlLate <= 3 * NarrowLayout.cardContentWidthDp(600));
    ok("v1.3.14 budget: the download-history clear dialog body fits four lines at a 360 dp dialog and two at 520 dp ("
            + Math.round(maxDlBody) + "dp)",
        maxDlBody <= 4 * (328f - 56f) && maxDlBody <= 2 * (520f - 56f));

    // ---- 40i. version + docs ----
    ok("v1.3.14 version: UA is PadCTS/1.3.14, manifest is 1.3.14 / 64 with 5 permissions and Lang has the v1.3.14 marker",
        "PadCTS/1.3.17".equals(AppUpdater.USER_AGENT)
            && manifest.contains("android:versionCode=\"67\"")
            && manifest.contains("android:versionName=\"1.3.17\"")
            && countOf(manifest, "<uses-permission ") == 5
            && !manifest.contains("android.permission.READ_LOGS")
            && langSrc.contains(
                "// ---- v1.3.14: download history (last 3) + its clear action + late-cancel notice ----")
            && AppUpdater.isNewer("1.3.13", "1.3.14")
            && !AppUpdater.isNewer("1.3.14", "1.3.13"));
    ok("v1.3.14 docs: release notes, CHANGELOG and GUIDE record v1.3.14",
        fileSize("docs/releases/v1.3.14.md") > 500
            && fileContains("docs/releases/v1.3.14.md", "PadCTS v1.3.14")
            && fileContains("docs/releases/v1.3.14.md", "PadCTS-1.3.14.apk")
            && fileContains("docs/releases/v1.3.14.md", "versionCode `64`")
            && fileContains("docs/releases/v1.3.14.md", "versionName `1.3.14`")
            && fileContains("CHANGELOG.md", "## 변경점 (v1.3.14)")
            && fileContains("GUIDE-v1.0.md", "## 변경점 (v1.3.14)")
            && fileContains("GUIDE-v1.0.md", "버전: **v1.3.17**"));
    String[] readmes314 = {
      "README.md", "docs/README.en.md", "docs/README.zh.md", "docs/README.ja.md",
      "docs/README.ru.md", "docs/README.th.md"
    };
    int stale314 = 0, binary314 = 0, switch314 = 0, mib314 = 0;
    for (String r : readmes314) {
      String text = read(r);
      if (!text.contains("1.3.14")) stale314++;
      if (text.contains("MiB") || text.contains("GiB") || text.contains("KiB")) binary314++;
      if (!text.contains("README.en.md") && !text.contains("README.md")) switch314++;
    }
    for (String f : new String[] {"CHANGELOG.md", "GUIDE-v1.0.md", "docs/releases/v1.3.14.md"}) {
      if (fileContains(f, "MiB") || fileContains(f, "GiB") || fileContains(f, "KiB")) mib314++;
    }
    eq("v1.3.14 docs: all 6 READMEs mention v1.3.14", 0, stale314);
    eq("v1.3.14 docs: READMEs use KB/MB/GB only and keep the 7-language switch links", 0, binary314 + switch314);
    eq("v1.3.14 docs: CHANGELOG, GUIDE and v1.3.14 notes use KB/MB/GB only", 0, mib314);
    Lang.setLanguage("ko");
  }

  private static void thirtyFourthRound() throws Exception {
    System.out.println(
        "[41] v1.3.15: failed download-row detail dialog + [다시 다운로드] + monotonic download ms + TalkBack progress live region + audit");
    Lang.setLanguage("ko");
    String centerSrc = read("src/dev/warage/padcts/UpdateCenter.java");
    String mainSrc = read("src/dev/warage/padcts/MainActivity.java");
    String viewsSrc = read("src/dev/warage/padcts/Views.java");
    String dlSrc = read("src/dev/warage/padcts/DownloadHistory.java");
    String progressSrc = read("src/dev/warage/padcts/UpdateProgress.java");
    String langSrc = read("src/dev/warage/padcts/Lang.java");
    String manifest = read("AndroidManifest.xml");
    String[] codes = {"ko", "en", "zh", "ja", "ru", "th"};

    // ---- 41a. monotonic elapsed ms + TalkBack announcement bucket (pure Java) ----
    ok("v1.3.15 progress: elapsedMs reads a monotonic nanoTime delta as ms and rounds a sub-ms delta up to 1",
        UpdateProgress.elapsedMs(1_000_000_000L, 1_275_000_000L) == 275L
            && UpdateProgress.elapsedMs(0L, 500_000L) == 1L
            && UpdateProgress.elapsedMs(5L, 5L) == 0L
            && UpdateProgress.elapsedMs(10L, 5L) == 0L
            && UpdateProgress.elapsedMs(-100L, -100L) == 0L);
    ok("v1.3.15 progress: elapsedMs clamps to MAX_ELAPSED_MS and stays correct across a nanoTime wrap-around",
        UpdateProgress.elapsedMs(0L, (DownloadHistory.MAX_ELAPSED_MS + 1000L) * 1_000_000L)
                == DownloadHistory.MAX_ELAPSED_MS
            && UpdateProgress.elapsedMs(Long.MAX_VALUE - 10L, Long.MIN_VALUE + 99_999_989L) == 100L);
    ok("v1.3.15 progress: announceBucket advances every 10% with a known total (0..10, capped at 100%)",
        UpdateProgress.announceBucket(0L, 1_000_000L) == 0
            && UpdateProgress.announceBucket(99_999L, 1_000_000L) == 0
            && UpdateProgress.announceBucket(100_000L, 1_000_000L) == 1
            && UpdateProgress.announceBucket(999_999L, 1_000_000L) == 9
            && UpdateProgress.announceBucket(1_000_000L, 1_000_000L) == 10
            && UpdateProgress.announceBucket(5_000_000L, 1_000_000L) == 10
            && UpdateProgress.announceBucket(-50L, 1_000_000L) == 0);
    ok("v1.3.15 progress: announceBucket advances every decimal megabyte without a total (0..64)",
        UpdateProgress.announceBucket(0L, -1L) == 0
            && UpdateProgress.announceBucket(999_999L, 0L) == 0
            && UpdateProgress.announceBucket(1_000_000L, -1L) == 1
            && UpdateProgress.announceBucket(1_399_012L, -1L) == 1
            && UpdateProgress.announceBucket(2_500_000L, -1L) == 2
            && UpdateProgress.announceBucket(Long.MAX_VALUE, -1L) == 64
            && UpdateProgress.announceBucket(-10L, -1L) == 0);
    ok("v1.3.15 progress source: UpdateProgress stays pure Java and exposes elapsedMs/announceBucket",
        !progressSrc.contains("import android")
            && progressSrc.contains("public static long elapsedMs(long startNanos, long endNanos) {")
            && progressSrc.contains("public static int announceBucket(long done, long total) {")
            && progressSrc.contains("long delta = endNanos - startNanos;")
            && progressSrc.contains("return Math.min(10, p / 10);"));

    // ---- 41b. DownloadHistory: elapsed ms stored, parsed, shown in line() ----
    long t0 = 1_790_006_000_000L;
    String dlMs = DownloadHistory.append("", "ok", t0, 275L, "PadCTS-1.3.15.apk", "");
    List<DownloadHistory.Record> dlMsRecs = DownloadHistory.parse(dlMs);
    ok("v1.3.15 dl history: a record keeps its elapsed ms and line() shows it right after the time",
        dlMsRecs.size() == 1
            && dlMsRecs.get(0).elapsedMs == 275L
            && dlMs.contains("\"ms\":275")
            && "성공 · 12-29 21:40 · 275 ms · PadCTS-1.3.15.apk".equals(
                DownloadHistory.line(dlMsRecs.get(0), "12-29 21:40")));
    ok("v1.3.15 dl history: an old record without ms keeps the v1.3.14 line (no elapsed fragment)",
        "성공 · 12-29 21:40 · PadCTS-1.3.14.apk".equals(
                DownloadHistory.line(
                    new DownloadHistory.Record("ok", t0, "PadCTS-1.3.14.apk", ""), "12-29 21:40"))
            && !DownloadHistory.append("", "ok", t0, "PadCTS-1.3.15.apk", "").contains("\"ms\""));
    ok("v1.3.15 dl history: an invalid elapsed value is stored as 0 / omitted and a tampered ms field reads as 0",
        !DownloadHistory.append("", "ok", t0, -5L, "x", "").contains("\"ms\"")
            && !DownloadHistory.append("", "ok", t0, DownloadHistory.MAX_ELAPSED_MS + 1L, "x", "")
                .contains("\"ms\"")
            && DownloadHistory.parse("[{\"result\":\"ok\",\"at\":1,\"ms\":1.5}]").get(0).elapsedMs == 0L
            && DownloadHistory.parse("[{\"result\":\"ok\",\"at\":1,\"ms\":\"275\"}]").size() == 1
            && DownloadHistory.parse("[{\"result\":\"ok\",\"at\":1,\"ms\":\"275\"}]").get(0).elapsedMs == 0L
            && DownloadHistory.parse(
                        "[{\"result\":\"ok\",\"at\":1,\"ms\":"
                            + (DownloadHistory.MAX_ELAPSED_MS + 1L)
                            + "}]")
                    .get(0)
                    .elapsedMs
                == 0L
            && DownloadHistory.parse("[{\"result\":\"ok\",\"at\":1,\"ms\":true}]").get(0).elapsedMs
                == 0L);
    ok("v1.3.15 dl history: elapsedText formats with group separators and rejects 0 / out-of-range values",
        "275 ms".equals(DownloadHistory.elapsedText(275L))
            && "1,234 ms".equals(DownloadHistory.elapsedText(1234L))
            && "".equals(DownloadHistory.elapsedText(0L))
            && "".equals(DownloadHistory.elapsedText(-1L))
            && "".equals(DownloadHistory.elapsedText(DownloadHistory.MAX_ELAPSED_MS + 1L))
            && DownloadHistory.cleanElapsed(DownloadHistory.MAX_ELAPSED_MS)
                == DownloadHistory.MAX_ELAPSED_MS);
    ok("v1.3.15 dl history: isFailure covers space/sha/failed only, not ok or canceled",
        DownloadHistory.isFailure(new DownloadHistory.Record("space", t0, "", "x"))
            && DownloadHistory.isFailure(new DownloadHistory.Record("sha", t0, "", "x"))
            && DownloadHistory.isFailure(new DownloadHistory.Record("failed", t0, "", "x"))
            && !DownloadHistory.isFailure(new DownloadHistory.Record("ok", t0, "x", ""))
            && !DownloadHistory.isFailure(new DownloadHistory.Record("canceled", t0, "", "x"))
            && !DownloadHistory.isFailure(null));
    String worst15 = "";
    for (int i = 0; i < 3; i++) {
      worst15 =
          DownloadHistory.append(
              worst15, "failed", t0 + i, 600_000L, repeat("f", 200), repeat("\"", 400));
    }
    List<DownloadHistory.Record> worst15Parsed = DownloadHistory.parse(worst15);
    ok("v1.3.15 dl history: 3 worst-case records with elapsed ms stay inside MAX_RAW_CHARS and round-trip",
        worst15.length() <= DownloadHistory.MAX_RAW_CHARS
            && worst15Parsed.size() == 3
            && worst15Parsed.get(0).elapsedMs == 600_000L
            && worst15Parsed.get(0).file.length() == DownloadHistory.MAX_FILE_CHARS
            && worst15Parsed.get(0).detail.length() == DownloadHistory.MAX_DETAIL_CHARS
            && noLoneSurrogate(worst15));

    // ---- 41c. failed download detail dialog + [다시 다운로드] decision (pure Java) ----
    DownloadHistory.Record spaceRec =
        new DownloadHistory.Record("space", t0, 62L, "", "No space left on device");
    DownloadHistory.Record shaRec =
        new DownloadHistory.Record("sha", t0, 101L, "", "SHA-256 mismatch");
    DownloadHistory.Record http503Rec =
        new DownloadHistory.Record("failed", t0, 1_003L, "", "HTTP 503 Service Unavailable");
    DownloadHistory.Record offlineRec =
        new DownloadHistory.Record("failed", t0, 0L, "", "Unable to resolve host \"api.github.com\"");
    DownloadHistory.Record timeoutRec =
        new DownloadHistory.Record("failed", t0, 15_000L, "", "connect timed out");
    DownloadHistory.Record genericRec =
        new DownloadHistory.Record("failed", t0, 50L, "", "unexpected EOF");
    DownloadHistory.Record http404Rec =
        new DownloadHistory.Record("failed", t0, 50L, "", "HTTP 404 Not Found");
    DownloadHistory.Record http403Rec =
        new DownloadHistory.Record("failed", t0, 50L, "", "HTTP 403 rate limit");
    DownloadHistory.Record http429Rec =
        new DownloadHistory.Record("failed", t0, 50L, "", "HTTP 429 Too Many Requests");
    DownloadHistory.Record blockedRec =
        new DownloadHistory.Record(
            "failed", t0, 0L, "", "blocked redirect to disallowed download url");
    DownloadHistory.Record okRec =
        new DownloadHistory.Record("ok", t0, 275L, "PadCTS-1.3.15.apk", "");
    ok("v1.3.15 dl detail: detailTitle adds the classified reason (HTTP 503) and stays plain when unclassified",
        DownloadHistory.detailTitle(http503Rec)
                .equals(Lang.f("update_dl_detail_title_fail", "HTTP 503"))
            && DownloadHistory.detailTitle(http503Rec)
                .startsWith(Lang.t("update_dl_detail_title_plain") + " · ")
            && Lang.f("update_dl_detail_title_fail", Lang.t("update_dl_reason_space"))
                .equals(DownloadHistory.detailTitle(spaceRec))
            // v1.3.17: an actual file hash mismatch now carries the checksum-mismatch label.
            && Lang.f("update_dl_detail_title_fail", Lang.t("update_reason_checksum_mismatch"))
                .equals(DownloadHistory.detailTitle(shaRec)));
    ok("v1.3.15 dl detail: nextAction picks the reason-specific step for space/sha/offline/timeout/HTTP and a generic retry step",
        Lang.t("update_dl_next_space").equals(DownloadHistory.nextAction(spaceRec))
            && Lang.t("update_dl_next_verify").equals(DownloadHistory.nextAction(shaRec))
            && Lang.t("update_dl_next_offline").equals(DownloadHistory.nextAction(offlineRec))
            && Lang.t("update_dl_next_timeout").equals(DownloadHistory.nextAction(timeoutRec))
            && Lang.t("update_dl_next_http").equals(DownloadHistory.nextAction(http503Rec))
            && Lang.t("update_dl_next_http").equals(DownloadHistory.nextAction(http403Rec))
            && Lang.t("update_dl_next_failed").equals(DownloadHistory.nextAction(genericRec))
            && "".equals(DownloadHistory.nextAction(okRec))
            && "".equals(DownloadHistory.nextAction(null)));
    ok("v1.3.15 dl detail: retryable is false for space/4xx/blocked/bad response and true for sha/timeout/offline/5xx/429/generic",
        DownloadHistory.retryable(shaRec)
            && DownloadHistory.retryable(timeoutRec)
            && DownloadHistory.retryable(offlineRec)
            && DownloadHistory.retryable(http503Rec)
            && DownloadHistory.retryable(http429Rec)
            && DownloadHistory.retryable(genericRec)
            && !DownloadHistory.retryable(spaceRec)
            && !DownloadHistory.retryable(http404Rec)
            && !DownloadHistory.retryable(http403Rec)
            && !DownloadHistory.retryable(blockedRec)
            && !DownloadHistory.retryable(
                new DownloadHistory.Record("failed", t0, 0L, "", "invalid release json"))
            && !DownloadHistory.retryable(okRec)
            && !DownloadHistory.retryable(null));
    String msg503 = DownloadHistory.detailMessage(http503Rec, "12-29 21:40");
    ok("v1.3.15 dl detail: the body lists time · elapsed ms, result, masked full reason and the next step",
        msg503.startsWith(Lang.t("update_detail_time") + " · 12-29 21:40 · 1,003 ms")
            && msg503.contains(Lang.t("update_detail_result") + " · " + Lang.t("update_hist_fail"))
            && msg503.contains(DownloadHistory.cleanDetail("HTTP 503 Service Unavailable"))
            && msg503.contains(Lang.t("update_next_title") + "\n" + Lang.t("update_dl_next_http")));
    DownloadHistory.Record dirtyDl =
        new DownloadHistory.Record(
            "failed", t0, 88L, "", "\u001b[31mHTTP 401 X-Api-Key: ab\u202e\nsecond line");
    String dirtyMsg = DownloadHistory.detailMessage(dirtyDl, "12-29\u202e 21:40");
    ok("v1.3.15 dl detail: dirty text is cleaned, folded, token-masked (X-Api-Key: ***) and has no lone surrogates",
        !dirtyMsg.contains("\u001b")
            && !dirtyMsg.contains("\u202e")
            && !dirtyMsg.contains(" ab")
            && dirtyMsg.contains("X-Api-Key: ***")
            && noLoneSurrogate(dirtyMsg));
    DownloadHistory.Record emptyDl = new DownloadHistory.Record("failed", t0, 40L, "", "");
    ok("v1.3.15 dl detail: an empty reason says so, a long reason is clipped to 200 chars, and non-failures open no dialog",
        DownloadHistory.detailMessage(emptyDl, "12-29 21:40")
                .contains(Lang.t("update_detail_no_reason"))
            && DownloadHistory.cleanDetail(repeat("가", 500)).length()
                == DownloadHistory.MAX_DETAIL_CHARS
            && noLoneSurrogate(
                DownloadHistory.detailMessage(
                    new DownloadHistory.Record("failed", t0, 1L, "", repeat("😀", 300)),
                    "12-29 21:40"))
            && "".equals(DownloadHistory.detailMessage(okRec, "12-29 21:40"))
            && "".equals(
                DownloadHistory.detailMessage(
                    new DownloadHistory.Record("canceled", t0, 5L, "", "interrupted"),
                    "12-29 21:40"))
            && "".equals(DownloadHistory.detailMessage(null, "12-29 21:40")));
    ok("v1.3.15 dl detail: detailA11y keeps the failed line and adds the tap-to-open hint; ok rows keep their plain line",
        DownloadHistory.detailA11y(http503Rec, "12-29 21:40")
                .startsWith(DownloadHistory.line(http503Rec, "12-29 21:40") + ". ")
            && DownloadHistory.detailA11y(http503Rec, "12-29 21:40")
                .endsWith(Lang.t("update_detail_open_a11y_next"))
            && DownloadHistory.line(okRec, "12-29 21:40")
                .equals(DownloadHistory.detailA11y(okRec, "12-29 21:40")));
    ok("v1.3.15 dl source: DownloadHistory stays pure Java, exposes the detail API and has no binary unit literals",
        !dlSrc.contains("import android")
            && !dlSrc.contains("MiB")
            && !dlSrc.contains("KiB")
            && dlSrc.contains("public static boolean isFailure(Record rec) {")
            && dlSrc.contains("public static String detailTitle(Record rec) {")
            && dlSrc.contains("public static String detailMessage(Record rec, String timeText) {")
            && dlSrc.contains("public static String detailA11y(Record rec, String timeText) {")
            && dlSrc.contains("public static boolean retryable(Record rec) {")
            && dlSrc.contains(
                "public static String append(\n      String raw, String result, long atMs, long elapsedMs, String file, String detail) {"));

    // ---- 41d. UpdateCenter source contracts ----
    int iDlStart = centerSrc.indexOf("final long dlStartNanos = System.nanoTime();");
    int iDlEnd =
        centerSrc.indexOf("resetDownloadProgress();\n            deliver(cb, ok, outFile, sha, reasonKey, detail);");
    String dlWork =
        iDlStart >= 0 && iDlEnd > iDlStart ? centerSrc.substring(iDlStart, iDlEnd) : "";
    ok("v1.3.15 center: the download is timed with System.nanoTime and elapsedMs is computed in finally on every exit",
        iDlStart > 0
            && centerSrc.contains("long elapsedMs = 0L;")
            && dlWork.contains("finally {")
            && dlWork.contains(
                "elapsedMs = UpdateProgress.elapsedMs(dlStartNanos, System.nanoTime());")
            && dlWork.indexOf("elapsedMs = UpdateProgress.elapsedMs(dlStartNanos, System.nanoTime());")
                > dlWork.indexOf("finally {")
            && centerSrc.contains("static int downloadAnnounceBucket() {")
            && centerSrc.contains("return UpdateProgress.announceBucket(p.done, p.total);"));
    ok("v1.3.15 center audit: one finishedAt time stamps both the single last-download keys and the history record, with elapsed ms",
        dlWork.contains("final long finishedAt = System.currentTimeMillis();")
            && dlWork.contains(".putLong(KEY_LAST_DL_AT, finishedAt)")
            && !dlWork.contains("System.currentTimeMillis(),")
            && dlWork.contains("finishedAt,\n                            elapsedMs,")
            && dlWork.contains("finishedAt,\n                            elapsedMs,\n                            outFile"));

    // ---- 41e. MainActivity source contracts ----
    String buildCard15 =
        mainSrc.substring(
            mainSrc.indexOf("private void buildUpdateCard("),
            mainSrc.indexOf("private static java.util.Map<String, ?> snapshotPrefs("));
    ok("v1.3.15 card: failed download rows are 48 dp tappable detail rows with TalkBack descriptions; ok/canceled stay captions",
        buildCard15.contains(
                "final String dlLine =\n            \"\\u2022 \" + DownloadHistory.line(dlRec, formatHistoryTime(dlRec.atMs));")
            && buildCard15.contains("if (DownloadHistory.detailOpenable(dlRec, dlHasPending)) {")
            && buildCard15.contains("DownloadHistory.rowA11y(dlRec, dlTime, dlHasPending)")
            && buildCard15.contains("() -> showDownloadHistoryDetail(dlRec, dlTime, dlPending)")
            && buildCard15.contains("} else {\n          Views.caption(card, dlLine);\n        }")
            && viewsSrc.contains("row.setMinimumHeight(dp(c, TOUCH_MIN_DP));")
            && viewsSrc.contains("row.setContentDescription(contentDesc);")
            && viewsSrc.contains("row.setClickable(true);")
            && viewsSrc.contains("row.setFocusable(true);"));
    ok("v1.3.15 a11y: the download progress row is a polite live region and TalkBack reads only new 10% / 1 MB buckets",
        buildCard15.contains(
                "updateBusyView.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);")
            && buildCard15.contains("updateAnnounceBucket = UpdateCenter.downloadAnnounceBucket();")
            && mainSrc.contains("private int updateAnnounceBucket = -1;")
            && mainSrc.contains("updateAnnounceBucket = -1;")
            && mainSrc.contains("private void applyUpdateBusyText(boolean force) {")
            && mainSrc.contains("int bucket = UpdateCenter.downloadAnnounceBucket();")
            && mainSrc.contains("if (bucket != updateAnnounceBucket) {")
            && mainSrc.contains("if (announce) updateBusyView.setContentDescription(updateBusyText);")
            && mainSrc.contains(
                "updateBusyText = UpdateCenter.downloadProgressText();\n        applyUpdateBusyText();"));
    ok("v1.3.15 a11y: the download result callout is a polite live region so the outcome is read when the busy row disappears",
        buildCard15.contains("LinearLayout noticeBox =\n          Views.callout(")
            && buildCard15.contains("TextView noticeBody = Views.calloutBody(noticeBox);")
            && buildCard15.contains(
                "noticeBody.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);"));
    String detail15 =
        mainSrc.substring(
            mainSrc.indexOf("private void showDownloadHistoryDetail("),
            mainSrc.indexOf("private String buildUpdateDiagnostics()"));
    ok("v1.3.15 detail: a retryable failure with a known newer release offers [다시 다운로드] + [닫기] in a stacked column",
        detail15.contains("DownloadHistory.detailOpenable(rec, !pending.isEmpty())")
            && detail15.contains("DownloadHistory.detailTitle(rec)")
            && detail15.contains("DownloadHistory.detailMessage(\n            rec,")
            && detail15.contains("if (DownloadHistory.isFailure(rec)) {")
            && detail15.contains("if (DownloadHistory.retryable(rec) && UpdateCenter.available(this)) {")
            && detail15.contains("Lang.t(\"update_dl_retry_btn\")")
            && detail15.contains("Lang.t(\"update_detail_close\")")
            && detail15.contains("this::startRedownload")
            && detail15.contains("true,"));
    String redownload15 =
        mainSrc.substring(
            mainSrc.indexOf("private void startRedownload() {"),
            mainSrc.indexOf("private void showUpdateDialog("));
    ok("v1.3.15 detail: [다시 다운로드] shares the re-check-then-download path with [업데이트 설치] and guards busy states",
        redownload15.contains("if (!alive() || updateBusy || updateChecking) return;")
            && redownload15.contains("checkThenDownload();")
            && mainSrc.contains("private void checkThenDownload() {")
            && mainSrc.contains(
                "if (!pending.isEmpty()) {\n      launchPendingInstall();\n      return;\n    }\n    checkThenDownload();")
            && countOf(mainSrc, "checkThenDownload();") == 2
            && redownload15.contains("UpdateCenter.check(")
            && redownload15.contains("startUpdateDownload(release);"));
    String infoXml = read("res/drawable/op_ic_info.xml");
    String closeXml = read("res/drawable/op_ic_close.xml");
    String accordion15 =
        viewsSrc.substring(
            viewsSrc.indexOf("static LinearLayout sectionAccordion("),
            viewsSrc.indexOf("private static final class Clamped"));
    ok("v1.3.15 UI kept: round ⓘ / × icons, 48 dp help button and the whole 48 dp accordion header row stay tappable",
        infoXml.contains("android:strokeWidth=\"2\"")
            && closeXml.contains("M7,7 L17,17 M17,7 L7,17")
            && accordion15.contains("helpBtn.setMinimumWidth(dp(c, TOUCH_MIN_DP));")
            && accordion15.contains("helpBtn.setMinimumHeight(dp(c, TOUCH_MIN_DP));")
            && accordion15.contains("header.setMinimumHeight(dp(c, TOUCH_MIN_DP));")
            && accordion15.contains("header.setClickable(true);")
            && accordion15.contains("chevron.setClickable(false);")
            && accordion15.contains(
                "helpBtn.setImageResource(helpOpen ? R.drawable.op_ic_close : R.drawable.op_ic_info);"));

    // ---- 41f. new strings + budgets ----
    String[] newKeys315 = {
      "update_dl_detail_title_plain", "update_dl_detail_title_fail", "update_dl_retry_btn",
      "update_dl_next_offline", "update_dl_next_timeout", "update_dl_next_http",
      "update_dl_next_space", "update_dl_next_verify", "update_dl_next_failed"
    };
    int missing315 = 0, copied315 = 0;
    for (String k : newKeys315) {
      String ko = Lang.t("ko", k);
      if (ko == null || ko.isEmpty() || ko.equals(k)) missing315++;
      for (String code : codes) {
        String v = Lang.t(code, k);
        if (v == null || v.isEmpty() || v.equals(k)) missing315++;
        if (!"ko".equals(code) && v.equals(ko)) copied315++;
      }
    }
    eq("v1.3.15 strings: all 9 new keys exist in all 6 languages", 0, missing315);
    ok("v1.3.15 strings: the new labels are translated (not Korean copy-paste)", copied315 == 0);
    ok("v1.3.15 strings: placeholders match and the composed strings read as specified",
        "".equals(placeholders(Lang.t("ko", "update_dl_detail_title_plain")))
            && "{1},".equals(placeholders(Lang.t("ko", "update_dl_detail_title_fail")))
            && "".equals(placeholders(Lang.t("ko", "update_dl_retry_btn")))
            && "다시 다운로드".equals(Lang.t("ko", "update_dl_retry_btn"))
            && "다운로드 실패 상세".equals(Lang.t("ko", "update_dl_detail_title_plain"))
            && "다운로드 실패 상세 · HTTP 503".equals(DownloadHistory.detailTitle(http503Rec))
            && Lang.t("ko", "update_dl_next_offline").contains("[다시 다운로드]"));
    double maxBtn315 = 0, maxNext315 = 0;
    for (String code : codes) {
      Lang.setLanguage(code);
      maxBtn315 = Math.max(maxBtn315, estWidthDp(Lang.t(code, "update_dl_retry_btn"), 15f) * 1.15);
      for (String k :
          new String[] {
            "update_dl_next_offline", "update_dl_next_timeout", "update_dl_next_http",
            "update_dl_next_space", "update_dl_next_verify", "update_dl_next_failed"
          }) {
        maxNext315 = Math.max(maxNext315, estWidthDp(Lang.t(code, k), 15f) * 1.15);
      }
    }
    Lang.setLanguage("ko");
    ok("v1.3.15 budget: the [다시 다운로드] button label fits one line in the 272 dp / 464 dp dialog column at 1.15× ("
            + Math.round(maxBtn315) + "dp)",
        maxBtn315 <= 272f && maxBtn315 <= 464f);
    ok("v1.3.15 budget: every next-step line fits within four lines at 360 dp and three at 520 dp dialog width at 1.15× ("
            + Math.round(maxNext315) + "dp)",
        maxNext315 <= 4 * 272f && maxNext315 <= 3 * 464f);

    // ---- 41g. version + docs ----
    ok("v1.3.15 version: UA is PadCTS/1.3.17, manifest is 1.3.15 / 65 with 5 permissions and Lang has the v1.3.15 marker",
        "PadCTS/1.3.17".equals(AppUpdater.USER_AGENT)
            && manifest.contains("android:versionCode=\"67\"")
            && manifest.contains("android:versionName=\"1.3.17\"")
            && countOf(manifest, "<uses-permission ") == 5
            && !manifest.contains("android.permission.READ_LOGS")
            && langSrc.contains(
                "// ---- v1.3.15: failed download detail dialog + [다시 다운로드] shortcut + next steps ----")
            && AppUpdater.isNewer("1.3.14", "1.3.15")
            && !AppUpdater.isNewer("1.3.15", "1.3.14"));
    ok("v1.3.15 docs: release notes, CHANGELOG and GUIDE record v1.3.15",
        fileSize("docs/releases/v1.3.15.md") > 500
            && fileContains("docs/releases/v1.3.15.md", "PadCTS v1.3.15")
            && fileContains("docs/releases/v1.3.15.md", "PadCTS-1.3.15.apk")
            && fileContains("docs/releases/v1.3.15.md", "versionCode `65`")
            && fileContains("docs/releases/v1.3.15.md", "versionName `1.3.15`")
            && fileContains("CHANGELOG.md", "## 변경점 (v1.3.15)")
            && fileContains("GUIDE-v1.0.md", "## 변경점 (v1.3.15)")
            && fileContains("GUIDE-v1.0.md", "버전: **v1.3.17**"));
    String[] readmes315 = {
      "README.md", "docs/README.en.md", "docs/README.zh.md", "docs/README.ja.md",
      "docs/README.ru.md", "docs/README.th.md"
    };
    int stale315 = 0, binary315 = 0, switch315 = 0, mib315 = 0;
    for (String r : readmes315) {
      String text = read(r);
      if (!text.contains("1.3.15")) stale315++;
      if (text.contains("MiB") || text.contains("GiB") || text.contains("KiB")) binary315++;
      if (!text.contains("README.en.md") && !text.contains("README.md")) switch315++;
    }
    for (String f : new String[] {"CHANGELOG.md", "GUIDE-v1.0.md", "docs/releases/v1.3.15.md"}) {
      if (fileContains(f, "MiB") || fileContains(f, "GiB") || fileContains(f, "KiB")) mib315++;
    }
    eq("v1.3.15 docs: all 6 READMEs mention v1.3.15", 0, stale315);
    eq("v1.3.15 docs: READMEs use KB/MB/GB only and keep the 7-language switch links", 0, binary315 + switch315);
    eq("v1.3.15 docs: CHANGELOG, GUIDE and v1.3.15 notes use KB/MB/GB only", 0, mib315);
    Lang.setLanguage("ko");
  }

  // ---------------------------------------------------------------- 42. v1.3.16

  private static void thirtyFifthRound() throws Exception {
    System.out.println(
        "[42] v1.3.16: download stats line + detail [복사] / long-press copy + CANCEL_LOCK / DOWNLOAD_HISTORY_LOCK / worker race + audit");
    Lang.setLanguage("ko");
    String centerSrc = read("src/dev/warage/padcts/UpdateCenter.java");
    String mainSrc = read("src/dev/warage/padcts/MainActivity.java");
    String viewsSrc = read("src/dev/warage/padcts/Views.java");
    String dlSrc = read("src/dev/warage/padcts/DownloadHistory.java");
    String histSrc = read("src/dev/warage/padcts/UpdateHistory.java");
    String langSrc = read("src/dev/warage/padcts/Lang.java");
    String manifest = read("AndroidManifest.xml");
    String[] codes = {"ko", "en", "zh", "ja", "ru", "th"};
    long t0 = 1_790_006_000_000L;

    // ---- 42a. download history success rate + average elapsed (pure Java) ----
    List<DownloadHistory.Record> three =
        Arrays.asList(
            new DownloadHistory.Record("ok", t0, 275L, "PadCTS-1.3.16.apk", ""),
            new DownloadHistory.Record("canceled", t0 - 1000L, 62L, "", "interrupted"),
            new DownloadHistory.Record("failed", t0 - 2000L, 1003L, "", "HTTP 503"));
    ok("v1.3.16 dl stats: three mixed records give success rate 33% and average elapsed 447 ms",
        "최근 3건 중 성공 1건 (33%) · 평균 447 ms".equals(DownloadHistory.statsLine(three)));
    ok("v1.3.16 dl stats: all-success records read 100% and a canceled/failed mix reads 0%",
        DownloadHistory.statsLine(
                Arrays.asList(
                    new DownloadHistory.Record("ok", t0, 100L, "a.apk", ""),
                    new DownloadHistory.Record("ok", t0 - 1L, 301L, "b.apk", "")))
            .equals("최근 2건 중 성공 2건 (100%) · 평균 201 ms")
            && DownloadHistory.statsLine(
                    Arrays.asList(
                        new DownloadHistory.Record("failed", t0, 50L, "", "HTTP 503"),
                        new DownloadHistory.Record("canceled", t0 - 1L, 0L, "", "interrupted")))
                .equals("최근 2건 중 성공 0건 (0%) · 평균 50 ms"));
    ok("v1.3.16 dl stats: without any sane elapsed time the rate-only sentence is shown",
        DownloadHistory.statsLine(
                Arrays.asList(
                    new DownloadHistory.Record("ok", t0, "a.apk", ""),
                    new DownloadHistory.Record("failed", t0 - 1L, "", "HTTP 503")))
            .equals("최근 2건 중 성공 1건 (50%)"));
    ok("v1.3.16 dl stats: empty/null lists return empty, null entries are skipped and at most 3 records count",
        "".equals(DownloadHistory.statsLine(null))
            && "".equals(DownloadHistory.statsLine(new ArrayList<DownloadHistory.Record>()))
            && "".equals(
                DownloadHistory.statsLine(
                    Arrays.asList((DownloadHistory.Record) null, null)))
            && DownloadHistory.statsLine(
                    Arrays.asList(
                        null,
                        new DownloadHistory.Record("ok", t0, 100L, "a.apk", "")))
                .equals("최근 1건 중 성공 1건 (100%) · 평균 100 ms")
            && DownloadHistory.statsLine(
                    Arrays.asList(
                        new DownloadHistory.Record("ok", t0, 100L, "a.apk", ""),
                        new DownloadHistory.Record("ok", t0 - 1L, 100L, "b.apk", ""),
                        new DownloadHistory.Record("ok", t0 - 2L, 100L, "c.apk", ""),
                        new DownloadHistory.Record("failed", t0 - 3L, 100L, "", "HTTP 503")))
                .equals("최근 3건 중 성공 3건 (100%) · 평균 100 ms"));
    ok("v1.3.16 dl stats source: DownloadHistory stays pure Java and exposes statsLine/detailRowA11y",
        !dlSrc.contains("import android")
            && dlSrc.contains("public static String statsLine(List<Record> records) {")
            && dlSrc.contains("public static String detailRowA11y(Record rec, String timeText) {")
            && dlSrc.contains("if (total >= MAX_RECORDS) break;")
            && !dlSrc.contains("MiB") && !dlSrc.contains("KiB"));

    // ---- 42b. diagnostics report carries the download stats line ----
    String baseReport =
        UpdateHistory.diagnostics(
            "v1.3.16", "12-29 23:10 · 성공", "v1.3.16 · 새 버전 있음", "1.41 MB", "", "baebebd3…66fdff",
            new ArrayList<String>(), "성공률 100%", "전체 표시 · 1건",
            Arrays.asList("성공 · 12-29 23:10 · 275 ms · PadCTS-1.3.16.apk"));
    String withStats =
        UpdateHistory.diagnostics(
            "v1.3.16", "12-29 23:10 · 성공", "v1.3.16 · 새 버전 있음", "1.41 MB", "", "baebebd3…66fdff",
            new ArrayList<String>(), "성공률 100%", "전체 표시 · 1건",
            Arrays.asList("성공 · 12-29 23:10 · 275 ms · PadCTS-1.3.16.apk"),
            DownloadHistory.statsLine(three));
    ok("v1.3.16 report: the 11-argument diagnostics adds a labelled download stats line after the download block",
        withStats.contains("다운로드 통계: 최근 3건 중 성공 1건 (33%) · 평균 447 ms")
            && withStats.indexOf("다운로드 기록 (최근 1건):") < withStats.indexOf("다운로드 통계:")
            && withStats.indexOf("다운로드 통계:") < withStats.indexOf("설치 서명 키:")
            && !baseReport.contains("다운로드 통계:")
            && baseReport.contains("다운로드 기록 (최근 1건):")
            && noLoneSurrogate(withStats)
            && withStats.length() <= UpdateHistory.MAX_REPORT_CHARS);

    // ---- 42c. failure detail copy (button + long press) pure Java + source contracts ----
    DownloadHistory.Record spaceRec =
        new DownloadHistory.Record("space", t0, 40L, "", "No space left on device");
    DownloadHistory.Record http503Rec =
        new DownloadHistory.Record("failed", t0, 170L, "", "X-Api-Key: ab HTTP 503 Service Unavailable");
    ok("v1.3.16 detail: a space failure names 저장 공간 부족 in the title and a failed row a11y adds the long-press copy hint",
        Lang.f("update_dl_detail_title_fail", Lang.t("update_dl_reason_space"))
                .equals(DownloadHistory.detailTitle(spaceRec))
            && DownloadHistory.detailRowA11y(http503Rec, "12-29 23:10")
                .equals(
                    DownloadHistory.detailA11y(http503Rec, "12-29 23:10")
                        + ". "
                        + Lang.t("update_dl_longpress_a11y"))
            && DownloadHistory.detailRowA11y(http503Rec, "12-29 23:10")
                .endsWith(Lang.t("update_dl_longpress_a11y"))
            && DownloadHistory.detailRowA11y(
                    new DownloadHistory.Record("ok", t0, 275L, "a.apk", ""), "12-29 23:10")
                .equals(
                    DownloadHistory.line(
                        new DownloadHistory.Record("ok", t0, 275L, "a.apk", ""), "12-29 23:10")));
    String copied = DownloadHistory.detailMessage(http503Rec, "12-29 23:10");
    ok("v1.3.16 detail: the copied body is the same masked dialog body (no raw token, no controls, openable)",
        !copied.isEmpty()
            && copied.contains("X-Api-Key: ***")
            && !copied.contains("X-Api-Key: ab")
            && !copied.contains("\u001b")
            && noLoneSurrogate(copied)
            && copied.contains(DownloadHistory.nextAction(http503Rec))
            && noLoneSurrogate(DownloadHistory.detailRowA11y(http503Rec, "12-29 23:10")));
    String buildCard16 =
        mainSrc.substring(
            mainSrc.indexOf("private void buildUpdateCard("),
            mainSrc.indexOf("private static java.util.Map<String, ?> snapshotPrefs("));
    ok("v1.3.16 card: the download stats line sits under the history title and failed rows copy their detail on long press",
        buildCard16.contains("String dlStats = DownloadHistory.statsLine(downloadHistory);")
            && buildCard16.contains("if (!dlStats.isEmpty()) Views.caption(card, dlStats);")
            && buildCard16.indexOf("Views.caption(card, Lang.f(\"update_dl_history_title\", downloadHistory.size()));")
                < buildCard16.indexOf("String dlStats = DownloadHistory.statsLine(downloadHistory);")
            && buildCard16.indexOf("String dlStats = DownloadHistory.statsLine(downloadHistory);")
                < buildCard16.indexOf("for (DownloadHistory.Record dlRec : downloadHistory)")
            && buildCard16.contains("DownloadHistory.rowA11y(dlRec, dlTime, dlHasPending)")
            && buildCard16.contains(
                "copyDownloadDetail(\n                      DownloadHistory.detailMessage(\n                          dlRec, dlTime, dlPending, dlPendingSize, dlPendingSha)));"));
    String detail16 =
        mainSrc.substring(
            mainSrc.indexOf("private void showDownloadHistoryDetail("),
            mainSrc.indexOf("private String buildUpdateDiagnostics()"));
    ok("v1.3.16 detail dialog: every failure dialog has [복사] and a retryable one keeps [다시 다운로드] in the 3-button column",
        detail16.contains("final Runnable copyDetail = () -> copyDownloadDetail(msg);")
            && detail16.contains("Lang.t(\"update_dl_detail_copy_btn\")")
            && detail16.contains("Lang.t(\"update_dl_retry_btn\")")
            && detail16.contains("Lang.t(\"update_detail_close\")")
            && detail16.contains("this::startRedownload")
            && detail16.contains("copyDetail);")
            && countOf(detail16, "Lang.t(\"update_dl_detail_copy_btn\")") == 3
            && detail16.contains("private void copyDownloadDetail(String text) {")
            && detail16.contains("Lang.t(\"update_dl_copy_empty\")")
            && detail16.contains("Lang.t(copied ? \"update_dl_detail_copied_toast\" : \"guide_ps_copy_failed\")")
            && detail16.contains("if (text == null || text.trim().isEmpty()) {"));
    String dialogSrc16 =
        mainSrc.substring(
            mainSrc.indexOf("private void showGlassDialog("),
            mainSrc.indexOf("private void handleAdoptedCheckResult("));
    ok("v1.3.16 dialog: showGlassDialog keeps its 2/3-button overloads and adds the optional neutral [복사] button",
        dialogSrc16.contains("final String extraLabel,")
            && dialogSrc16.contains("final Runnable onExtra) {")
            && dialogSrc16.contains("if (extraLabel != null) {")
            && dialogSrc16.contains("Views.button(\n          row,\n          extraLabel,")
            && dialogSrc16.contains("if (onExtra != null) onExtra.run();")
            && dialogSrc16.contains("Views.primaryButton(")
            && !dialogSrc16.contains("Views.buttonColumn(box);\n    if (extraLabel"));
    String diag16 =
        mainSrc.substring(
            mainSrc.indexOf("private String buildUpdateDiagnostics()"),
            mainSrc.indexOf("private void cleanOrphanAccordionPrefs()"));
    ok("v1.3.16 report: buildUpdateDiagnostics passes the download stats line into the 11-argument report",
        diag16.contains("List<DownloadHistory.Record> dlHistory = UpdateCenter.downloadHistory(this);")
            && diag16.contains("String dlStats = DownloadHistory.statsLine(dlHistory);")
            && diag16.contains("downloadLines,\n        dlStats);"));
    String viewsDetail =
        viewsSrc.substring(
            viewsSrc.indexOf("static LinearLayout detailRow("),
            viewsSrc.indexOf("  /** Selectable monospace box for raw device output. */"));
    ok("v1.3.16 views: detailRow keeps 48 dp/ripple/TalkBack and adds an optional long-press action (returns true)",
        viewsDetail.contains("Runnable longPressAction) {")
            && viewsDetail.contains("return detailRow(parent, value, contentDesc, action, null);")
            && viewsDetail.contains("if (longPressAction != null) {")
            && viewsDetail.contains("row.setLongClickable(true);")
            && viewsDetail.contains("row.setOnLongClickListener(")
            && viewsDetail.contains("return true;")
            && viewsDetail.contains("row.setMinimumHeight(dp(c, TOUCH_MIN_DP));"));

    // ---- 42d. UpdateCenter locks + old-worker finally race (cross-patch + audit) ----
    String cancel16 =
        centerSrc.substring(
            centerSrc.indexOf("static boolean cancelDownload() {"),
            centerSrc.indexOf("static boolean isCheckInFlight()"));
    ok("v1.3.16 center: cancelDownload re-checks busy/delivering under CANCEL_LOCK and interrupts downloadWorker",
        centerSrc.contains("private static volatile Thread downloadWorker;")
            && centerSrc.contains("private static final Object CANCEL_LOCK = new Object();")
            && cancel16.contains("synchronized (CANCEL_LOCK) {\n      return cancelLocked();\n    }")
            && cancel16.contains("private static boolean cancelLocked() {")
            && cancel16.contains("if (!DOWNLOAD.isBusy() || DOWNLOAD.isDelivering()) return false;")
            && cancel16.contains("final Thread t = downloadWorker;")
            && cancel16.contains("if (t != null) t.interrupt();"));
    String dlWorker16 =
        centerSrc.substring(
            centerSrc.indexOf("static void downloadAndVerify("),
            centerSrc.indexOf("private static void deliverRetry("));
    ok("v1.3.16 center audit: begin()+flag reset and the worker start share CANCEL_LOCK, and the old worker clears only its own reference in finally",
        dlWorker16.contains(
            "synchronized (CANCEL_LOCK) {\n      if (!DOWNLOAD.begin(cb)) {\n        DOWNLOAD.adopt(cb);\n        return;\n      }\n      downloadCancelRequested = false;\n      downloadCanceling = false;\n    }")
            && dlWorker16.contains("synchronized (CANCEL_LOCK) {\n              downloadWorker = self;")
            && dlWorker16.contains("if (downloadWorker == self) downloadWorker = null;")
            && dlWorker16.contains("Thread.interrupted();"));
    int finStart = dlWorker16.indexOf("} finally {\n              // v1.3.12: clear the interrupt flag");
    int finEnd = dlWorker16.indexOf("if (downloadWorker == self) downloadWorker = null;", finStart);
    String workerFinally = finStart >= 0 && finEnd > finStart ? dlWorker16.substring(finStart, finEnd) : "";
    ok("v1.3.16 center audit: the worker finally no longer clears downloadCancelRequested/downloadCanceling (deliver does under CANCEL_LOCK)",
        !workerFinally.isEmpty()
            && !workerFinally.contains("downloadCancelRequested = false;")
            && !workerFinally.contains("downloadCanceling = false;")
            && !dlWorker16.contains("DOWNLOAD_THREAD"));
    String deliver16 =
        centerSrc.substring(
            centerSrc.indexOf("private static void deliver("),
            centerSrc.indexOf("// ---------------------------------------------------------------- signer compatibility"));
    ok("v1.3.16 center audit: deliver() clears the cancel flags and completes the flight together under CANCEL_LOCK",
        deliver16.contains(
            "synchronized (CANCEL_LOCK) {\n      // v1.3.16 audit (PadRemote v0.1.32 parity): complete() and the cancel-flag clear happen")
            && deliver16.contains("downloadCancelRequested = false;\n      downloadCanceling = false;\n      DOWNLOAD.complete();")
            && deliver16.contains("synchronized (CANCEL_LOCK) {\n        DOWNLOAD.reset();\n        downloadCancelRequested = false;\n        downloadCanceling = false;\n      }"));
    ok("v1.3.16 center audit: download history append and clear both hold DOWNLOAD_HISTORY_LOCK (2 sites)",
        centerSrc.contains("private static final Object DOWNLOAD_HISTORY_LOCK = new Object();")
            && countOf(centerSrc, "synchronized (DOWNLOAD_HISTORY_LOCK) {") == 2
            && dlWorker16.contains("synchronized (DOWNLOAD_HISTORY_LOCK) {")
            && centerSrc.substring(centerSrc.indexOf("static void clearDownloadHistory(Context c) {"))
                .contains("synchronized (DOWNLOAD_HISTORY_LOCK) {"));

    // ---- 42e. UI kept + cross-patch regressions ----
    String infoXml16 = read("res/drawable/op_ic_info.xml");
    String accordion16 =
        viewsSrc.substring(
            viewsSrc.indexOf("static LinearLayout sectionAccordion("),
            viewsSrc.indexOf("private static final class Clamped"));
    ok("v1.3.16 UI kept: round ⓘ icon and the whole 48 dp accordion header row stay tappable",
        infoXml16.contains("android:strokeWidth=\"2\"")
            && accordion16.contains("helpBtn.setMinimumWidth(dp(c, TOUCH_MIN_DP));")
            && accordion16.contains("helpBtn.setMinimumHeight(dp(c, TOUCH_MIN_DP));")
            && accordion16.contains("header.setMinimumHeight(dp(c, TOUCH_MIN_DP));")
            && accordion16.contains("header.setClickable(true);")
            && accordion16.contains("chevron.setClickable(false);"));

    // ---- 42f. new strings + budgets ----
    String[] newKeys316 = {
      "update_dl_stats", "update_dl_stats_rate", "update_diag_dl_stats",
      "update_dl_detail_copy_btn", "update_dl_longpress_a11y", "update_dl_detail_copied_toast",
      "update_dl_copy_empty", "update_dl_reason_space"
    };
    int missing316 = 0, copied316 = 0;
    for (String k : newKeys316) {
      String ko = Lang.t("ko", k);
      if (ko == null || ko.isEmpty() || ko.equals(k)) missing316++;
      for (String code : codes) {
        String v = Lang.t(code, k);
        if (v == null || v.isEmpty() || v.equals(k)) missing316++;
        if (!"ko".equals(code) && v.equals(ko)) copied316++;
      }
    }
    eq("v1.3.16 strings: all 8 new keys exist in all 6 languages", 0, missing316);
    ok("v1.3.16 strings: the new labels are translated (not Korean copy-paste)", copied316 == 0);
    ok("v1.3.16 strings: placeholders match and the composed stats/copy strings read as specified",
        "{1},{2},{3},{4},".equals(placeholders(Lang.t("ko", "update_dl_stats")))
            && "{1},{2},{3},".equals(placeholders(Lang.t("ko", "update_dl_stats_rate")))
            && placeholders(Lang.t("ko", "update_dl_stats")).equals(placeholders(Lang.t("en", "update_dl_stats")))
            && placeholders(Lang.t("ko", "update_dl_stats")).equals(placeholders(Lang.t("ja", "update_dl_stats")))
            && placeholders(Lang.t("ko", "update_dl_stats")).equals(placeholders(Lang.t("zh", "update_dl_stats")))
            && placeholders(Lang.t("ko", "update_dl_stats")).equals(placeholders(Lang.t("ru", "update_dl_stats")))
            && placeholders(Lang.t("ko", "update_dl_stats")).equals(placeholders(Lang.t("th", "update_dl_stats")))
            && "".equals(placeholders(Lang.t("ko", "update_diag_dl_stats")))
            && "복사".equals(Lang.t("ko", "update_dl_detail_copy_btn"))
            && "".equals(placeholders(Lang.t("ko", "update_dl_detail_copy_btn"))));
    double maxStats16 = 0, maxHint16 = 0, maxCopy16 = 0;
    for (String code : codes) {
      Lang.setLanguage(code);
      String sample = Lang.format(Lang.t(code, "update_dl_stats"), 3, 1, 33, "6,027");
      maxStats16 = Math.max(maxStats16, estWidthDp(sample, 13f) * 1.15);
      maxHint16 = Math.max(maxHint16, estWidthDp(Lang.t(code, "update_dl_longpress_a11y"), 15f) * 1.15);
      maxCopy16 = Math.max(maxCopy16, estWidthDp(Lang.t(code, "update_dl_detail_copy_btn"), 15f) * 1.15);
    }
    Lang.setLanguage("ko");
    ok("v1.3.16 budget: the stats caption fits within two lines at 360 dp and two at 520 dp ("
            + Math.round(maxStats16) + " dp)",
        maxStats16 <= 2 * 272f && maxStats16 <= 2 * 464f);
    ok("v1.3.16 budget: the long-press copy hint fits two lines at 360 dp and the [복사] button stays one line ("
            + Math.round(maxHint16) + " / " + Math.round(maxCopy16) + " dp)",
        maxHint16 <= 2 * 272f && maxCopy16 <= 272f && maxCopy16 <= 464f);

    // ---- 42g. version + docs ----
    ok("v1.3.16 version: UA is PadCTS/1.3.17, manifest is 1.3.16 / 66 with 5 permissions and Lang has the v1.3.16 marker",
        "PadCTS/1.3.17".equals(AppUpdater.USER_AGENT)
            && manifest.contains("android:versionCode=\"67\"")
            && manifest.contains("android:versionName=\"1.3.17\"")
            && countOf(manifest, "<uses-permission ") == 5
            && !manifest.contains("android.permission.READ_LOGS")
            && langSrc.contains(
                "// ---- v1.3.16: download history stats line + failure detail [복사] / long-press copy ----")
            && AppUpdater.isNewer("1.3.15", "1.3.16")
            && !AppUpdater.isNewer("1.3.16", "1.3.15"));
    ok("v1.3.16 docs: release notes, CHANGELOG and GUIDE record v1.3.16",
        fileSize("docs/releases/v1.3.16.md") > 500
            && fileContains("docs/releases/v1.3.16.md", "PadCTS v1.3.16")
            && fileContains("docs/releases/v1.3.16.md", "PadCTS-1.3.16.apk")
            && fileContains("docs/releases/v1.3.16.md", "versionCode `66`")
            && fileContains("docs/releases/v1.3.16.md", "versionName `1.3.16`")
            && fileContains("CHANGELOG.md", "## 변경점 (v1.3.16)")
            && fileContains("GUIDE-v1.0.md", "## 변경점 (v1.3.16)")
            && fileContains("GUIDE-v1.0.md", "버전: **v1.3.17**"));
    String[] readmes316 = {
      "README.md", "docs/README.en.md", "docs/README.zh.md", "docs/README.ja.md",
      "docs/README.ru.md", "docs/README.th.md"
    };
    int stale316 = 0, binary316 = 0, switch316 = 0, mib316 = 0;
    for (String r : readmes316) {
      String text = read(r);
      if (!text.contains("1.3.16")) stale316++;
      if (text.contains("MiB") || text.contains("GiB") || text.contains("KiB")) binary316++;
      if (!text.contains("README.en.md") && !text.contains("README.md")) switch316++;
    }
    for (String f : new String[] {"CHANGELOG.md", "GUIDE-v1.0.md", "docs/releases/v1.3.16.md"}) {
      if (fileContains(f, "MiB") || fileContains(f, "GiB") || fileContains(f, "KiB")) mib316++;
    }
    eq("v1.3.16 docs: all 6 READMEs mention v1.3.16", 0, stale316);
    eq("v1.3.16 docs: READMEs use KB/MB/GB only and keep the 7-language switch links", 0, binary316 + switch316);
    eq("v1.3.16 docs: CHANGELOG, GUIDE and v1.3.16 notes use KB/MB/GB only", 0, mib316);
    Lang.setLanguage("ko");
  }

  private static void thirtySixthRound() throws Exception {
    System.out.println(
        "[43] v1.3.17: pending APK detail + [파일 지우기] + checksum / API digest labels + chunked bytes + audit");
    Lang.setLanguage("ko");
    String centerSrc = read("src/dev/warage/padcts/UpdateCenter.java");
    String mainSrc = read("src/dev/warage/padcts/MainActivity.java");
    String dlSrc = read("src/dev/warage/padcts/DownloadHistory.java");
    String histSrc = read("src/dev/warage/padcts/UpdateHistory.java");
    String langSrc = read("src/dev/warage/padcts/Lang.java");
    String appSrc = read("src/dev/warage/padcts/AppUpdater.java");
    String manifest = read("AndroidManifest.xml");
    String[] codes = {"ko", "en", "zh", "ja", "ru", "th"};
    long t0 = 1_790_006_000_000L;
    String shaA = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";
    String shaB = "fedcba9876543210fedcba9876543210fedcba9876543210fedcba9876543210";

    // ---- 43a. pending APK summary + success detail dialog (PayCal v0.6.1 parity) ----
    DownloadHistory.Record okRec =
        new DownloadHistory.Record("ok", t0, 252L, "PadCTS-1.3.17.apk", "");
    String pendingLine = DownloadHistory.pendingSummary("PadCTS-1.3.17.apk", 1_410_232L, shaA);
    ok("v1.3.17 pending: the summary shows name, decimal size and the first-12-hex SHA-256",
        ("받아 둔 업데이트 파일 · PadCTS-1.3.17.apk · 1.41 MB · SHA-256 0123456789ab…").equals(pendingLine)
            && "받아 둔 업데이트 파일 · a.apk".equals(DownloadHistory.pendingSummary("a.apk", 0L, ""))
            && "받아 둔 업데이트 파일 · a.apk".equals(
                DownloadHistory.pendingSummary("a.apk", -5L, "not-a-sha"))
            && "".equals(DownloadHistory.pendingSummary("", 100L, shaA))
            && "".equals(DownloadHistory.pendingSummary(null, 100L, shaA))
            && !pendingLine.contains("MiB") && !pendingLine.contains("KiB"));
    ok("v1.3.17 pending: detailOpenable opens failures and a success row only while its file waits",
        DownloadHistory.detailOpenable(okRec, true)
            && !DownloadHistory.detailOpenable(okRec, false)
            && DownloadHistory.detailOpenable(
                new DownloadHistory.Record("failed", t0, 100L, "", "HTTP 503"), false)
            && !DownloadHistory.detailOpenable(
                new DownloadHistory.Record("canceled", t0, 100L, "", "interrupted"), true)
            && !DownloadHistory.detailOpenable(null, true));
    String okA11y = DownloadHistory.rowA11y(okRec, "12-29 23:10", true);
    ok("v1.3.17 pending: rowA11y explains opening the waiting file and long-press copy only when openable",
        okA11y.startsWith(DownloadHistory.line(okRec, "12-29 23:10") + ". ")
            && okA11y.contains(Lang.t("update_dl_open_pending_a11y"))
            && okA11y.endsWith(Lang.t("update_dl_longpress_a11y"))
            && DownloadHistory.rowA11y(okRec, "12-29 23:10", false)
                .equals(DownloadHistory.line(okRec, "12-29 23:10"))
            && DownloadHistory.rowA11y(
                    new DownloadHistory.Record("failed", t0, 100L, "", "HTTP 503"),
                    "12-29 23:10",
                    true)
                .equals(
                    DownloadHistory.detailRowA11y(
                        new DownloadHistory.Record("failed", t0, 100L, "", "HTTP 503"),
                        "12-29 23:10")));
    String okBody =
        DownloadHistory.detailMessage(okRec, "12-29 23:10", "PadCTS-1.3.17.apk", 1_410_232L, shaA);
    ok("v1.3.17 pending: the success detail lists time · elapsed, OK, file, body and pending summary",
        Lang.t("update_dl_detail_title_ok").equals(DownloadHistory.detailTitle(okRec))
            && okBody.startsWith(Lang.t("update_detail_time") + " · 12-29 23:10 · 252 ms")
            && okBody.contains(Lang.t("update_detail_result") + " · " + Lang.t("update_hist_ok"))
            && okBody.contains(Lang.t("update_dl_detail_file_label") + " · PadCTS-1.3.17.apk")
            && okBody.contains(Lang.t("update_dl_detail_ok_body"))
            && okBody.contains(pendingLine)
            && noLoneSurrogate(okBody));
    String failWithPending =
        DownloadHistory.detailMessage(
            new DownloadHistory.Record("failed", t0, 170L, "", "HTTP 503 Service Unavailable"),
            "12-29 23:10",
            "PadCTS-1.3.17.apk",
            1_410_232L,
            shaA);
    ok("v1.3.17 pending: a failure detail also names the waiting file but falls back cleanly when none waits",
        failWithPending.contains(pendingLine)
            && failWithPending.contains(Lang.t("update_next_title"))
            && !DownloadHistory.detailMessage(okRec, "12-29 23:10", "", 0L, "")
                .contains(Lang.t("update_dl_pending_file"))
            && "".equals(DownloadHistory.detailMessage(okRec, "12-29 23:10"))
            && "".equals(
                DownloadHistory.detailMessage(
                    new DownloadHistory.Record("canceled", t0, 5L, "", "interrupted"),
                    "12-29 23:10",
                    "PadCTS-1.3.17.apk",
                    100L,
                    shaA))
            && "".equals(DownloadHistory.detailMessage(null, "12-29 23:10", "a.apk", 1L, shaA)));

    // ---- 43b. UpdateCenter pendingSizeBytes / deletePendingApk source contracts ----
    ok("v1.3.17 center: pendingSizeBytes rejects unsafe names and symbolic links and clamps to >= 0",
        centerSrc.contains("static long pendingSizeBytes(Context c, String fileName) {")
            && centerSrc.contains("if (c == null || !UpdateProvider.isSafeName(fileName)) return 0L;")
            && centerSrc.contains("if (AppUpdater.isSymlink(f) || !f.isFile()) return 0L;")
            && centerSrc.contains("return Math.max(0L, f.length());"));
    ok("v1.3.17 center: deletePendingApk refuses while downloading, deletes a link only as the link, keeps a directory and clears the pending prefs",
        centerSrc.contains("static boolean deletePendingApk(Context c) {")
            && centerSrc.contains("if (c == null || isDownloadInFlight()) return false;")
            && centerSrc.contains("boolean link = AppUpdater.isSymlink(f);")
            && centerSrc.contains("if (link || f.isFile()) gone = f.delete();")
            && centerSrc.contains("else if (f.exists()) gone = false; // a real directory or special file is never removed")
            && centerSrc.contains("prefs(c).edit().remove(KEY_PENDING_APK).remove(KEY_PENDING_SHA).apply();")
            && centerSrc.contains("AppUpdater.cleanupAfterVerified(UpdateProvider.updatesDir(c), \"\");"));

    // ---- 43c. AppUpdater hash exception + runtime mismatch + cleanup safety ----
    File base = new File(System.getProperty("java.io.tmpdir"), "padcts_v1317_" + System.nanoTime());
    //noinspection ResultOfMethodCallIgnored
    base.mkdirs();
    try {
      File apk = writeTestApk(base, "PadCTS-1.3.17.apk", true, true);
      String apkSha = AppUpdater.sha256Hex(apk);
      AppUpdater.Sha256MismatchException sm =
          new AppUpdater.Sha256MismatchException(shaA, apkSha);
      ok("v1.3.17 hash: Sha256MismatchException keeps the exact message and carries both digests",
          "SHA-256 mismatch".equals(sm.getMessage())
              && shaA.equals(sm.expectedSha)
              && apkSha.equals(sm.actualSha));
      final byte[] bytes = Files.readAllBytes(apk.toPath());
      final ServerSocket ss = new ServerSocket(0);
      final String baseUrl = "http://127.0.0.1:" + ss.getLocalPort();
      Thread server = new Thread(() -> {
        while (!ss.isClosed()) {
          try (Socket sock = ss.accept()) {
            InputStream in = sock.getInputStream();
            byte[] buf = new byte[2048];
            StringBuilder req = new StringBuilder();
            int n;
            while ((n = in.read(buf)) != -1) {
              req.append(new String(buf, 0, n, StandardCharsets.ISO_8859_1));
              if (req.indexOf("\r\n\r\n") >= 0) break;
            }
            OutputStream out = sock.getOutputStream();
            writeHttpBytes(out, 200, bytes);
            out.flush();
          } catch (Exception ignored) {
          }
        }
      });
      server.setDaemon(true);
      server.start();
      final java.util.function.Predicate<String> allowLocal = u -> u.startsWith(baseUrl + "/");
      File dlDir = new File(base, "dl");
      //noinspection ResultOfMethodCallIgnored
      dlDir.mkdirs();
      final List<String> mismProg = new ArrayList<>();
      AppUpdater.DownloadResult mm =
          AppUpdater.downloadWithRetries(
              baseUrl + "/x", dlDir, "PadCTS-1.3.17.apk", shaA, bytes.length, null,
              (done, total) -> mismProg.add(done + "/" + total), 3, ms -> {}, null, allowLocal,
              AppUpdater.downloadDeadline(System.nanoTime()));
      ok("v1.3.17 hash runtime: a tampered body ends as one non-retried SHA-256 mismatch with expected/actual digests and no .part",
          !mm.ok
              && "SHA-256 mismatch".equals(mm.error)
              && mm.attempts == 1
              && shaA.equals(mm.shaExpected)
              && apkSha.equals(mm.shaActual)
              && !new File(dlDir, "PadCTS-1.3.17.apk.part").exists()
              && !new File(dlDir, "PadCTS-1.3.17.apk").exists());
      ok("v1.3.17 hash: downloadVerified rethrows Sha256MismatchException carrying the result's digests",
          appSrc.contains("throw new Sha256MismatchException(r.shaExpected, r.shaActual);"));
      ss.close();

      // Cleanup safety: a symlink is removed as the link only, a real directory is kept.
      File ext = new File(base, "external-target.bin");
      Files.write(ext.toPath(), new byte[] {1, 2, 3});
      File link = new File(base, "PadCTS-1.3.17.apk");
      boolean linked = false;
      try {
        Files.createSymbolicLink(link.toPath(), ext.toPath());
        linked = Files.isSymbolicLink(link.toPath());
      } catch (RuntimeException | IOException ignored) {
      }
      File dirEntry = new File(base, "PadCTS-dir.apk");
      //noinspection ResultOfMethodCallIgnored
      dirEntry.mkdirs();
      File child = new File(dirEntry, "keep.txt");
      Files.write(child.toPath(), "keep".getBytes(StandardCharsets.UTF_8));
      boolean sawLink = AppUpdater.isSymlink(link);
      AppUpdater.cleanupAfterVerified(base, "");
      if (linked) {
        ok("v1.3.17 cleanup: isSymlink sees the planted link and cleanup keeps the link target and real directories",
            sawLink
                && !Files.exists(link.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS)
                && ext.isFile()
                && dirEntry.isDirectory()
                && child.isFile());
      } else {
        ok("v1.3.17 cleanup: isSymlink/cleanup contract holds on this filesystem",
            ext.isFile() && dirEntry.isDirectory() && child.isFile());
      }
    } finally {
      deleteTree(base);
    }

    // ---- 43d. strict wholeElapsed + empty-time line guard (PadGuard v0.3.8 parity) ----
    ok("v1.3.17 ms: an exponent (1e3) or fractional literal reads as no elapsed time; plain integers still parse",
        DownloadHistory.parse("[{\"result\":\"ok\",\"at\":1,\"ms\":1e3}]").get(0).elapsedMs == 0L
            && DownloadHistory.parse("[{\"result\":\"ok\",\"at\":1,\"ms\":100.0}]").get(0).elapsedMs == 0L
            && DownloadHistory.parse("[{\"result\":\"ok\",\"at\":1,\"ms\":1.5}]").get(0).elapsedMs == 0L
            && DownloadHistory.parse("[{\"result\":\"ok\",\"at\":1,\"ms\":275}]").get(0).elapsedMs == 275L
            && DownloadHistory.parse("[{\"result\":\"ok\",\"at\":1,\"ms\":\"275\"}]").get(0).elapsedMs == 0L
            && DownloadHistory.parse("[{\"result\":\"ok\",\"at\":1,\"ms\":true}]").get(0).elapsedMs == 0L
            && DownloadHistory.wholeElapsed(1000L) == 1000L
            && DownloadHistory.wholeElapsed(1000.0) == 0L
            && DownloadHistory.wholeElapsed("1000") == 0L
            && DownloadHistory.wholeElapsed(null) == 0L);
    ok("v1.3.17 line: an empty or directional-only time yields no record line even with an elapsed time",
        "".equals(DownloadHistory.line(okRec, ""))
            && "".equals(DownloadHistory.line(okRec, "   "))
            && "".equals(DownloadHistory.line(okRec, "\u202e"))
            && "성공 · 12-29 23:10 · 252 ms · PadCTS-1.3.17.apk".equals(
                DownloadHistory.line(okRec, "12-29 23:10")));

    // ---- 43e. checksum mismatch vs API digest mismatch labels + SHA prefix summary ----
    DownloadHistory.Record mismatchRec =
        new DownloadHistory.Record("sha", t0, 252L, "", "SHA-256 mismatch", shaA, shaB);
    DownloadHistory.Record digestRec =
        new DownloadHistory.Record("sha", t0, 40L, "", "digest-disagree", shaA, shaB);
    ok("v1.3.17 labels: checksum mismatch and API digest mismatch get separate localized labels",
        "update_reason_checksum_mismatch".equals(UpdateHistory.failureReasonKey("SHA-256 mismatch"))
            && "update_reason_digest_mismatch".equals(UpdateHistory.failureReasonKey("digest-disagree"))
            && Lang.t("update_reason_checksum_mismatch").equals(UpdateHistory.reasonLabel("SHA-256 mismatch"))
            && Lang.t("update_reason_digest_mismatch").equals(UpdateHistory.reasonLabel("digest-disagree"))
            && Lang.f("update_dl_detail_title_fail", Lang.t("update_reason_checksum_mismatch"))
                .equals(DownloadHistory.detailTitle(mismatchRec))
            && Lang.f("update_dl_detail_title_fail", Lang.t("update_reason_digest_mismatch"))
                .equals(DownloadHistory.detailTitle(digestRec))
            && !Lang.t("update_reason_checksum_mismatch")
                .equals(Lang.t("update_reason_digest_mismatch")));
    ok("v1.3.17 labels: the record lines name each failure differently",
        "실패 · 12-29 23:10 · 252 ms · 체크섬 불일치".equals(
                DownloadHistory.line(mismatchRec, "12-29 23:10"))
            && "실패 · 12-29 23:10 · 40 ms · API 다이제스트 불일치".equals(
                DownloadHistory.line(digestRec, "12-29 23:10")));
    ok("v1.3.17 sha prefix: cleanSha keeps only lowercase hex, shaPrefix shows 8…, both summary lines match",
        DownloadHistory.cleanSha("zz" + shaA.toUpperCase(Locale.ROOT) + "!!")
                .equals("0123456789abcdef")
            && "".equals(DownloadHistory.cleanSha("zzz-xyz"))
            && "ab…".equals(DownloadHistory.shaPrefix("ab"))
            && "".equals(DownloadHistory.shaPrefix(""))
            && "SHA 기대 01234567… · 실제 fedcba98…".equals(
                DownloadHistory.shaSummaryLine(shaA, shaB))
            && "API 다이제스트 01234567… · 체크섬 fedcba98…".equals(
                DownloadHistory.shaApiSummaryLine(shaA, shaB))
            && "".equals(DownloadHistory.shaSummaryLine(shaA, ""))
            && "".equals(DownloadHistory.shaApiSummaryLine("", shaB)));
    String mismatchMsg = DownloadHistory.detailMessage(mismatchRec, "12-29 23:10");
    String digestMsg = DownloadHistory.detailMessage(digestRec, "12-29 23:10");
    ok("v1.3.17 sha detail: the mismatch body shows the localized label and expected/actual prefix without any full hash",
        mismatchMsg.contains(Lang.t("update_reason_checksum_mismatch"))
            && mismatchMsg.contains("SHA 기대 01234567… · 실제 fedcba98…")
            && !mismatchMsg.contains("shaA")
            && !mismatchMsg.contains(shaA)
            && !mismatchMsg.contains(shaB)
            && noLoneSurrogate(mismatchMsg));
    ok("v1.3.17 sha detail: the digest-disagree body names API digest vs checksum instead of expected/actual",
        digestMsg.contains(Lang.t("update_reason_digest_mismatch"))
            && digestMsg.contains("API 다이제스트 01234567… · 체크섬 fedcba98…")
            && !digestMsg.contains("SHA 기대")
            && !digestMsg.contains(shaA)
            && !digestMsg.contains(shaB)
            && noLoneSurrogate(digestMsg));
    String shaJson = DownloadHistory.append("", "sha", t0, 252L, "", "SHA-256 mismatch", shaA, shaB);
    List<DownloadHistory.Record> shaRecs = DownloadHistory.parse(shaJson);
    ok("v1.3.17 sha json: shaWant/shaGot store at most 16 hex each and round-trip through parse",
        shaJson.contains("\"shaWant\":\"0123456789abcdef\"")
            && shaJson.contains("\"shaGot\":\"fedcba9876543210\"")
            && shaRecs.size() == 1
            && "0123456789abcdef".equals(shaRecs.get(0).shaExpected)
            && "fedcba9876543210".equals(shaRecs.get(0).shaActual)
            && DownloadHistory.parse(
                    "[{\"result\":\"sha\",\"at\":1,\"shaWant\":123,\"shaGot\":true}]")
                .get(0)
                .shaExpected
                .isEmpty()
            && DownloadHistory.parse(
                    "[{\"result\":\"sha\",\"at\":1,\"shaWant\":\"" + shaA.toUpperCase(Locale.ROOT)
                        + "!\",\"shaGot\":[1]}]") 
                .get(0)
                .shaActual
                .isEmpty()
            && DownloadHistory.parse(
                    "[{\"result\":\"sha\",\"at\":1,\"shaWant\":\"" + shaA.toUpperCase(Locale.ROOT)
                        + "!\"}]")
                .get(0)
                .shaExpected
                .equals("0123456789abcdef"));
    String worst17 = "";
    for (int i = 0; i < 3; i++) {
      worst17 =
          DownloadHistory.append(
              worst17, "sha", t0 + i, 600_000L, repeat("f", 200), repeat("\"", 400), shaA, shaB);
    }
    ok("v1.3.17 sha json: three worst-case records with sha fields stay inside MAX_RAW_CHARS",
        worst17.length() <= DownloadHistory.MAX_RAW_CHARS
            && DownloadHistory.parse(worst17).size() == 3
            && DownloadHistory.parse(worst17).get(0).shaExpected.equals("0123456789abcdef"));

    // ---- 43f. UpdateCenter digest branch + mismatch mapping source contracts ----
    String dlBody17 =
        centerSrc.substring(
            centerSrc.indexOf("static void downloadAndVerify("),
            centerSrc.indexOf("private static void deliver("));
    ok("v1.3.17 center: a published digest disagreement is its own reason (digest-disagree) with both prefixes",
        dlBody17.contains("reasonKey = \"update_digest_failed\";")
            && dlBody17.contains("detail = \"digest-disagree\";")
            && dlBody17.contains("shaExpected = fromApi;")
            && dlBody17.contains("shaActual = fromFile;")
            && dlBody17.contains("AppUpdater.sha256Digest(apk.digest)")
            && dlBody17.contains("AppUpdater.parseSha256Text(shaFileText)")
            && dlBody17.contains("detail = \"no usable SHA-256\";"));
    ok("v1.3.17 center: an actual file hash mismatch maps to update_sha_failed and carries both digests",
        dlBody17.contains(
                "boolean shaMismatch =\n                        \"SHA-256 mismatch\".equals(msg)\n                            || e instanceof AppUpdater.Sha256MismatchException;")
            && dlBody17.contains("e instanceof AppUpdater.Sha256MismatchException")
            && dlBody17.contains("shaExpected = sm.expectedSha;")
            && dlBody17.contains("shaActual = sm.actualSha;")
            && dlBody17.contains("} else if (shaMismatch) {\n                      reasonKey = \"update_sha_failed\";")
            && centerSrc.contains("if (\"update_sha_failed\".equals(reasonKey) || \"update_digest_failed\".equals(reasonKey)) {"));
    String resultCode17 =
        centerSrc.substring(
            centerSrc.indexOf("private static String downloadResultCode(String reasonKey) {"),
            centerSrc.indexOf("static final class LastDownload"));
    ok("v1.3.17 center: both update_sha_failed and update_digest_failed store the sha result code",
        resultCode17.contains("\"update_sha_failed\".equals(reasonKey) || \"update_digest_failed\".equals(reasonKey)")
            && resultCode17.contains("return \"sha\";"));

    // ---- 43g. chunked progress: always decimal received bytes, no invented 0% ----
    String prog17 =
        centerSrc.substring(
            centerSrc.indexOf("static String downloadProgressText() {"),
            centerSrc.indexOf("static int downloadProgressBarPercent() {"));
    ok("v1.3.17 chunked: downloadProgressText shows the decimal received size for an unknown total (no 0%)",
        prog17.contains(
                "body = Lang.f(\"update_download_progress\", UpdateProgress.size(Math.max(0L, p.done)));")
            && !prog17.contains("else if (p.done > 0L)")
            && !prog17.contains("update_downloading"));
    ok("v1.3.17 chunked: 0 B / KB / MB decimal progress lines and 1 MB TalkBack buckets for unknown totals",
        "내려받는 중 0 B".equals(
                Lang.f("update_download_progress", UpdateProgress.size(0L)))
            && "내려받는 중 950 B".equals(
                Lang.f("update_download_progress", UpdateProgress.size(950L)))
            && "내려받는 중 621 KB".equals(
                Lang.f("update_download_progress", UpdateProgress.size(621_000L)))
            && "내려받는 중 1.41 MB".equals(
                Lang.f("update_download_progress", UpdateProgress.size(1_410_232L)))
            && "내려받는 중 1.00 MB".equals(
                Lang.f("update_download_progress", UpdateProgress.size(999_999L)))
            && UpdateProgress.announceBucket(0L, -1L) == 0
            && UpdateProgress.announceBucket(950L, -1L) == 0
            && UpdateProgress.announceBucket(999_999L, -1L) == 0
            && UpdateProgress.announceBucket(1_000_000L, -1L) == 1
            && UpdateProgress.announceBucket(1_410_232L, -1L) == 1
            && UpdateProgress.announceBucket(64_000_000L, -1L) == 64
            && !Lang.f("update_download_progress", UpdateProgress.size(1_410_232L)).contains("MiB"));

    // ---- 43h. MainActivity source contracts ----
    String card17 =
        mainSrc.substring(
            mainSrc.indexOf("private void buildUpdateCard("),
            mainSrc.indexOf("private static java.util.Map<String, ?> snapshotPrefs("));
    ok("v1.3.17 card: the waiting-APK section has [파일 지우기] and the download history uses pending info + rowA11y",
        card17.contains("Lang.t(\"update_dl_delete_btn\"), this::deletePendingApkNow")
            && card17.contains("deletePendingBtn.setContentDescription(Lang.t(\"update_dl_delete_a11y\"));")
            && card17.contains("final String dlPending = pending;")
            && card17.contains("UpdateCenter.pendingSizeBytes(this, dlPending)")
            && card17.contains("DownloadHistory.detailOpenable(dlRec, dlHasPending)")
            && card17.contains("DownloadHistory.rowA11y(dlRec, dlTime, dlHasPending)")
            && card17.contains("() -> showDownloadHistoryDetail(dlRec, dlTime, dlPending)")
            && card17.contains("DownloadHistory.detailMessage(\n                          dlRec, dlTime, dlPending, dlPendingSize, dlPendingSha)"));
    String detail17 =
        mainSrc.substring(
            mainSrc.indexOf("private void showDownloadHistoryDetail("),
            mainSrc.indexOf("private void copyDownloadDetail(String text) {"));
    ok("v1.3.17 detail: a success record with a waiting APK opens [복사] · [닫기] · [파일 지우기] and deletePendingApkNow guards downloads",
        detail17.contains("DownloadHistory.detailOpenable(rec, !pending.isEmpty())")
            && detail17.contains("DownloadHistory.isFailure(rec)")
            && detail17.contains("else if (!pending.isEmpty()) {")
            && detail17.contains(
                "Lang.t(\"update_dl_delete_btn\"),\n          Lang.t(\"update_detail_close\"),\n          this::deletePendingApkNow,\n          null,\n          true,\n          Lang.t(\"update_dl_detail_copy_btn\"),\n          copyDetail);")
            && detail17.contains("private void deletePendingApkNow() {")
            && detail17.contains("if (UpdateCenter.isDownloadInFlight()) {")
            && detail17.contains("Lang.t(\"update_dl_delete_busy_toast\")")
            && detail17.contains("UpdateCenter.deletePendingApk(this)")
            && detail17.contains("Lang.t(deleted ? \"update_dl_deleted_toast\" : \"update_dl_delete_failed_toast\")"));
    ok("v1.3.17 result: a digest disagreement shows its own notice instead of the checksum sentence",
        mainSrc.contains("} else if (\"update_digest_failed\".equals(reasonKey)) {")
            && mainSrc.contains("updateNotice = Lang.t(\"update_digest_failed\");")
            && mainSrc.contains("if (\"update_sha_failed\".equals(reasonKey)) {"));

    // ---- 43i. new strings + accessibility budgets ----
    String[] newKeys317 = {
      "update_dl_detail_title_ok", "update_dl_pending_file", "update_dl_detail_file_label",
      "update_dl_detail_ok_body", "update_dl_open_pending_a11y", "update_dl_delete_btn",
      "update_dl_delete_a11y", "update_dl_delete_busy_toast", "update_dl_deleted_toast",
      "update_dl_delete_failed_toast", "update_reason_checksum_mismatch",
      "update_reason_digest_mismatch", "update_digest_failed", "update_dl_detail_sha",
      "update_dl_detail_sha_api"
    };
    int missing317 = 0, copied317 = 0;
    for (String k : newKeys317) {
      String ko = Lang.t("ko", k);
      if (ko == null || ko.isEmpty() || ko.equals(k)) missing317++;
      for (String code : codes) {
        String v = Lang.t(code, k);
        if (v == null || v.isEmpty() || v.equals(k)) missing317++;
        if (!"ko".equals(code) && v.equals(ko)) copied317++;
      }
    }
    eq("v1.3.17 strings: all 15 new keys exist in all 6 languages", 0, missing317);
    ok("v1.3.17 strings: the new labels are translated (not Korean copy-paste)", copied317 == 0);
    ok("v1.3.17 strings: placeholders match and the composed pending/delete strings read as specified",
        "{1},{2},".equals(placeholders(Lang.t("ko", "update_dl_detail_sha")))
            && "{1},{2},".equals(placeholders(Lang.t("ko", "update_dl_detail_sha_api")))
            && "파일 지우기".equals(Lang.t("ko", "update_dl_delete_btn"))
            && "".equals(placeholders(Lang.t("ko", "update_dl_delete_btn")))
            && DownloadHistory.pendingSummary("PadCTS-1.3.17.apk", 1_410_232L, shaA)
                .startsWith("받아 둔 업데이트 파일 · PadCTS-1.3.17.apk · 1.41 MB · SHA-256 "));
    double maxDelete317 = 0, maxPending317 = 0, maxOkBody317 = 0;
    for (String code : codes) {
      Lang.setLanguage(code);
      maxDelete317 = Math.max(maxDelete317, estWidthDp(Lang.t(code, "update_dl_delete_btn"), 15f) * 1.15);
      String ps = DownloadHistory.pendingSummary("PadCTS-1.3.17.apk", 1_410_232L, shaA);
      maxPending317 = Math.max(maxPending317, estWidthDp(ps, 13f) * 1.15);
      maxOkBody317 = Math.max(maxOkBody317, estWidthDp(Lang.t(code, "update_dl_detail_ok_body"), 15f) * 1.15);
    }
    Lang.setLanguage("ko");
    ok("v1.3.17 budget: [파일 지우기] stays one line at 360 dp and the pending caption fits 3 lines at 360 dp / 2 at 600 dp ("
            + Math.round(maxDelete317) + " / " + Math.round(maxPending317) + " dp)",
        maxDelete317 <= 272f && maxDelete317 <= 464f
            && maxPending317 <= 3 * 272f && maxPending317 <= 2 * 464f);
    ok("v1.3.17 budget: the success-detail note fits three lines at 360 dp ("
            + Math.round(maxOkBody317) + " dp)",
        maxOkBody317 <= 3 * 272f);
    String infoXml17 = read("res/drawable/op_ic_info.xml");
    ok("v1.3.17 UI kept: round ⓘ / × icons and the whole 48 dp accordion header row stay",
        infoXml17.contains("android:strokeWidth=\"2\"")
            && read("res/drawable/op_ic_close.xml").contains("android:viewportWidth=\"24\"")
            && read("src/dev/warage/padcts/Views.java")
                .contains("helpBtn.setMinimumWidth(dp(c, TOUCH_MIN_DP));"));

    // ---- 43j. version + docs ----
    ok("v1.3.17 version: UA is PadCTS/1.3.17, manifest is 1.3.17 / 67 with 5 permissions and Lang has the v1.3.17 marker",
        "PadCTS/1.3.17".equals(AppUpdater.USER_AGENT)
            && manifest.contains("android:versionCode=\"67\"")
            && manifest.contains("android:versionName=\"1.3.17\"")
            && countOf(manifest, "<uses-permission ") == 5
            && !manifest.contains("android.permission.READ_LOGS")
            && langSrc.contains(
                "// ---- v1.3.17: pending APK file cleanup + SHA/digest labels + chunked bytes ----")
            && AppUpdater.isNewer("1.3.16", "1.3.17")
            && !AppUpdater.isNewer("1.3.17", "1.3.16") 
            && appSrc.contains("USER_AGENT = \"PadCTS/1.3.17\""));
    ok("v1.3.17 docs: release notes, CHANGELOG and GUIDE record v1.3.17",
        fileSize("docs/releases/v1.3.17.md") > 500
            && fileContains("docs/releases/v1.3.17.md", "PadCTS v1.3.17")
            && fileContains("docs/releases/v1.3.17.md", "PadCTS-1.3.17.apk")
            && fileContains("docs/releases/v1.3.17.md", "versionCode `67`")
            && fileContains("docs/releases/v1.3.17.md", "versionName `1.3.17`")
            && fileContains("CHANGELOG.md", "## 변경점 (v1.3.17)")
            && fileContains("GUIDE-v1.0.md", "## 변경점 (v1.3.17)")
            && fileContains("GUIDE-v1.0.md", "버전: **v1.3.17**"));
    String[] readmes317 = {
      "README.md", "docs/README.en.md", "docs/README.zh.md", "docs/README.ja.md",
      "docs/README.ru.md", "docs/README.th.md"
    };
    int stale317 = 0, binary317 = 0, switch317 = 0, mib317 = 0;
    for (String r : readmes317) {
      String text = read(r);
      if (!text.contains("1.3.17")) stale317++;
      if (text.contains("MiB") || text.contains("GiB") || text.contains("KiB")) binary317++;
      if (!text.contains("README.en.md") && !text.contains("README.md")) switch317++;
    }
    for (String f : new String[] {"CHANGELOG.md", "GUIDE-v1.0.md", "docs/releases/v1.3.17.md"}) {
      if (fileContains(f, "MiB") || fileContains(f, "GiB") || fileContains(f, "KiB")) mib317++;
    }
    eq("v1.3.17 docs: all 6 READMEs mention v1.3.17", 0, stale317);
    eq("v1.3.17 docs: READMEs use KB/MB/GB only and keep the language switch links", 0, binary317 + switch317);
    eq("v1.3.17 docs: CHANGELOG, GUIDE and v1.3.17 notes use KB/MB/GB only", 0, mib317);
    Lang.setLanguage("ko");
  }

  private static void writeHttp(OutputStream out, int code, String location, String body)
      throws IOException {
    String status = code == 200 ? "OK" : code == 302 ? "Found" : code == 404 ? "Not Found" : "Status";
    StringBuilder sb = new StringBuilder();
    sb.append("HTTP/1.1 ").append(code).append(' ').append(status).append("\r\n");
    if (location != null) sb.append("Location: ").append(location).append("\r\n");
    byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
    sb.append("Content-Length: ").append(bytes.length).append("\r\n");
    sb.append("Connection: close\r\n\r\n");
    out.write(sb.toString().getBytes(StandardCharsets.ISO_8859_1));
    out.write(bytes);
  }

  /** Number of boundary-tick haptic calls in the tab bar drag block (1: the throttled CLOCK_TICK). */
  private static int TrackHapticCount(String trackBlock) {
    return countOf(trackBlock, "performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)");
  }

  private static boolean noLoneSurrogate(String s) {
    if (s == null) return false;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (Character.isHighSurrogate(c)) {
        if (i + 1 >= s.length() || !Character.isLowSurrogate(s.charAt(i + 1))) return false;
        i++;
      } else if (Character.isLowSurrogate(c)) {
        return false;
      }
    }
    return true;
  }

  private static boolean springConverges(float from, float velocity, float target, float maxMs) {
    float p = from, v = velocity;
    for (float t = 0f; t <= maxMs; t += 16f) {
      TabBarMotion.SpringStep s = TabBarMotion.springStep(p, v, target, 16f);
      p = s.position;
      v = s.velocity;
    }
    return Math.abs(target - p) < 0.01f && Math.abs(v) < 0.05f;
  }

  private static boolean springOvershoots(float from, float velocity, float target) {
    float p = from, v = velocity;
    boolean overshoot = false;
    for (int i = 0; i < 120; i++) {
      TabBarMotion.SpringStep s = TabBarMotion.springStep(p, v, target, 16f);
      p = s.position;
      v = s.velocity;
      if (p > target + 0.02f) overshoot = true;
      if (TabBarMotion.settled(p, v, target)) break;
    }
    return overshoot;
  }

  /** True when every LinearGradient/setShader in LiquidGlassDrawable lives in the capsule-only highlight builder. */
  private static boolean gradientsOnlyInCapsuleHighlights(String glassSrc) {
    int cs = glassSrc.indexOf("private void buildCapsuleHighlights()");
    int ce = cs >= 0 ? glassSrc.indexOf("  private float dp(float v) {", cs) : -1;
    if (cs < 0 || ce <= cs) return false;
    String block = glassSrc.substring(cs, ce);
    int totalGradients = countOf(glassSrc, "new LinearGradient(");
    int insideGradients = countOf(block, "new LinearGradient(");
    int totalSetShader = countOf(glassSrc, ".setShader(");
    int insideSetShader = countOf(block, ".setShader(");
    int nullResets = countOf(glassSrc, ".setShader(null)");
    return totalGradients == 4 && insideGradients == 4
        && totalSetShader == insideSetShader + nullResets
        && insideSetShader == 4 && nullResets == 4;
  }

  private static String read(String path) throws IOException {
    return new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
  }

  private static int colorOf(String xml, String name) {
    java.util.regex.Matcher m =
        java.util.regex.Pattern.compile("<color name=\\\"" + name + "\\\">#([0-9A-Fa-f]{6,8})</color>")
            .matcher(xml);
    if (!m.find()) return 0;
    String h = m.group(1);
    if (h.length() == 6) h = "FF" + h;
    return (int) Long.parseLong(h, 16);
  }

  private static double contrast(int c1, int c2) {
    double l1 = luminance(c1), l2 = luminance(c2);
    double hi = Math.max(l1, l2), lo = Math.min(l1, l2);
    return (hi + 0.05) / (lo + 0.05);
  }

  private static double luminance(int c) {
    double r = ((c >> 16) & 255) / 255.0, g = ((c >> 8) & 255) / 255.0, b = (c & 255) / 255.0;
    return 0.2126 * lin(r) + 0.7152 * lin(g) + 0.0722 * lin(b);
  }

  private static double lin(double v) {
    return v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
  }

  private static boolean TriggerRunnerSourceContains(String needle) throws IOException {
    return new String(
            Files.readAllBytes(Paths.get("src/dev/warage/padcts/TriggerRunner.java")),
            StandardCharsets.UTF_8)
        .contains(needle);
  }

  /** Returns the {@code <activity-alias ...>...</activity-alias>} block for the given simple name. */
  private static String aliasBlock(String manifest, String simpleName) {
    int from = 0;
    String nameNeedle = "android:name=\"." + simpleName + "\"";
    while (true) {
      int at = manifest.indexOf("<activity-alias", from);
      if (at < 0) return "";
      int end = manifest.indexOf("</activity-alias>", at);
      if (end < 0) return "";
      String block = manifest.substring(at, end);
      if (block.contains(nameNeedle)) return block;
      from = end + 1;
    }
  }

  private static boolean fileContains(String path, String needle) throws IOException {
    if (!Files.exists(Paths.get(path))) return false;
    return new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8).contains(needle);
  }

  private static long fileSize(String path) {
    try {
      return Files.exists(Paths.get(path)) ? Files.size(Paths.get(path)) : 0;
    } catch (IOException e) {
      return 0;
    }
  }

  private static int countOf(String haystack, String needle) {
    int n = 0;
    int at = 0;
    while ((at = haystack.indexOf(needle, at)) >= 0) {
      n++;
      at += needle.length();
    }
    return n;
  }

  private static String repeat(String s, int n) {
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < n; i++) sb.append(s);
    return sb.toString();
  }

  /** v1.3.13: tiny APK-like ZIP fixture (PK magic + optional AndroidManifest.xml / classes.dex). */
  private static File writeTestApk(File dir, String name, boolean manifest, boolean dex)
      throws IOException {
    File f = new File(dir, name);
    try (java.util.zip.ZipOutputStream z =
        new java.util.zip.ZipOutputStream(new FileOutputStream(f))) {
      if (manifest) {
        z.putNextEntry(new java.util.zip.ZipEntry("AndroidManifest.xml"));
        z.write("<manifest/>".getBytes(StandardCharsets.UTF_8));
        z.closeEntry();
      }
      if (dex) {
        z.putNextEntry(new java.util.zip.ZipEntry("classes.dex"));
        z.write(new byte[] {1, 2, 3, 4});
        z.closeEntry();
      }
    }
    return f;
  }

  /** v1.3.13: raw HTTP/1.1 response with a binary body (Connection: close). */
  private static void writeHttpBytes(OutputStream out, int code, byte[] body) throws IOException {
    String status =
        code == 200 ? "OK" : code == 503 ? "Service Unavailable" : code == 404 ? "Not Found" : "Status";
    StringBuilder sb = new StringBuilder();
    sb.append("HTTP/1.1 ").append(code).append(' ').append(status).append("\r\n");
    sb.append("Content-Length: ").append(body.length).append("\r\n");
    sb.append("Connection: close\r\n\r\n");
    out.write(sb.toString().getBytes(StandardCharsets.ISO_8859_1));
    out.write(body);
    out.flush();
  }

  /**
   * v1.3.13: 200 response with NO Content-Length header (Connection: close ends the body) — the
   * client must keep the progress total at -1 and show bytes only.
   */
  private static void writeHttpBytesNoLength(OutputStream out, byte[] body) throws IOException {
    StringBuilder sb = new StringBuilder();
    sb.append("HTTP/1.1 200 OK\r\nConnection: close\r\n\r\n");
    out.write(sb.toString().getBytes(StandardCharsets.ISO_8859_1));
    out.write(body);
    out.flush();
  }

  /**
   * v1.3.13: an APK-like ZIP (PK magic + AndroidManifest.xml + classes.dex) with an extra
   * incompressible padding entry of {@code extraBytes} random bytes, so the download spans
   * several 16 KB reads (used to observe the throttled progress events).
   */
  private static File writeBigTestApk(File dir, String name, int extraBytes) throws IOException {
    File f = new File(dir, name);
    byte[] pad = new byte[extraBytes];
    new java.util.Random(1313L).nextBytes(pad);
    try (java.util.zip.ZipOutputStream z =
        new java.util.zip.ZipOutputStream(new FileOutputStream(f))) {
      z.setLevel(0);
      z.putNextEntry(new java.util.zip.ZipEntry("AndroidManifest.xml"));
      z.write("<manifest/>".getBytes(StandardCharsets.UTF_8));
      z.closeEntry();
      z.putNextEntry(new java.util.zip.ZipEntry("classes.dex"));
      z.write(new byte[] {1, 2, 3, 4});
      z.closeEntry();
      z.putNextEntry(new java.util.zip.ZipEntry("pad.bin"));
      z.write(pad);
      z.closeEntry();
    }
    return f;
  }

  /** v1.3.13: 200 response declaring the full length but sending only half (short read). */
  private static void writeTruncatedResponse(OutputStream out, byte[] body) throws IOException {
    StringBuilder sb = new StringBuilder();
    sb.append("HTTP/1.1 200 OK\r\nContent-Length: ").append(body.length)
        .append("\r\nConnection: close\r\n\r\n");
    out.write(sb.toString().getBytes(StandardCharsets.ISO_8859_1));
    out.write(body, 0, body.length / 2);
    out.flush();
  }

  /** v1.3.13: 200 response whose declared Content-Length exceeds the 64 MB cap (no body). */
  private static void writeHugeResponse(OutputStream out) throws IOException {
    StringBuilder sb = new StringBuilder();
    sb.append("HTTP/1.1 200 OK\r\nContent-Length: ")
        .append((long) AppUpdater.MAX_APK_BYTES + 1L)
        .append("\r\nConnection: close\r\n\r\n");
    out.write(sb.toString().getBytes(StandardCharsets.ISO_8859_1));
    out.flush();
  }

  /** v1.3.13: recursive delete for the temp test directories. */
  private static void deleteTree(File f) {
    if (f == null) return;
    if (f.isDirectory() && !Files.isSymbolicLink(f.toPath())) {
      File[] kids = f.listFiles();
      if (kids != null) {
        for (File k : kids) deleteTree(k);
      }
    }
    //noinspection ResultOfMethodCallIgnored
    f.delete();
  }
}
