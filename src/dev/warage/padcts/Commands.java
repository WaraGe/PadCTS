// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Pure-Java builders and validators for every root shell command PadCTS runs. Kept free of Android
 * imports so the JVM tests can verify quoting, validation and readback parsing on a desktop.
 */
public final class Commands {
  public static final String DIR = "/data/adb/padcts";
  public static final String SCRIPT = DIR + "/padcts.sh";
  public static final String HELPER_DEX = DIR + "/trigger-helper.dex";
  public static final String BACKUP = DIR + "/backup.env";
  public static final String WATCH_PID = DIR + "/watch.pid";
  public static final String WARM_PID = DIR + "/warm.pid";
  /** cgroup v2 mount root: the probe reads &lt;root&gt;&lt;cgroup path&gt;/cgroup.events (frozen). */
  public static final String CGROUP_ROOT = "/sys/fs/cgroup";

  public static final String GOOGLE = "com.google.android.googlequicksearchbox";
  public static final String GOOGLE_VOICE_SERVICE =
      "com.google.android.voiceinteraction.GsaVoiceInteractionService";
  public static final String GOOGLE_ASSISTANT = GOOGLE + "/" + GOOGLE_VOICE_SERVICE;
  public static final String GSA_HANDOFF =
      GOOGLE + "/com.google.android.apps.gsa.assistant.handoff.AssistantHandoffActivity";
  public static final String BREENO = "com.heytap.speechassist";
  public static final String MARKET = "com.heytap.market";
  public static final String BARD = "com.google.android.apps.bard";

  public static final String SECURE = "secure";
  public static final String KEY_ASSISTANT = "assistant";
  public static final String KEY_VOICE_INTERACTION = "voice_interaction_service";
  public static final String KEY_ASSIST_STRUCTURE = "assist_structure_enabled";
  public static final String KEY_ASSIST_SCREENSHOT = "assist_screenshot_enabled";

  public static final String[] BACKUP_SECURE_KEYS = {
    KEY_ASSISTANT, KEY_VOICE_INTERACTION, KEY_ASSIST_STRUCTURE, KEY_ASSIST_SCREENSHOT
  };

  public static final String BREENO_ENABLED = "enabled";
  public static final String BREENO_DISABLED = "disabled";
  public static final String BREENO_ABSENT = "absent";

  private static final Pattern PACKAGE =
      Pattern.compile("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+$");
  private static final Pattern CLASS_NAME = Pattern.compile("^[A-Za-z_$][A-Za-z0-9_.$]*$");
  private static final Pattern SETTING_KEY = Pattern.compile("^[a-z0-9_]{1,64}$");

  private Commands() {}

  // ---------------------------------------------------------------- validation

  public static boolean validPackage(String pkg) {
    return pkg != null && pkg.length() <= 128 && PACKAGE.matcher(pkg).matches();
  }

  public static boolean validComponent(String component) {
    if (component == null || component.length() > 256) return false;
    int slash = component.indexOf('/');
    if (slash <= 0 || slash != component.lastIndexOf('/')) return false;
    String pkg = component.substring(0, slash);
    String cls = component.substring(slash + 1);
    return validPackage(pkg) && cls.length() <= 200 && CLASS_NAME.matcher(cls).matches();
  }

  public static boolean validSettingKey(String key) {
    return key != null && SETTING_KEY.matcher(key).matches();
  }

  /** A settings value must be one line, bounded, with no control characters that break sh. */
  public static boolean safeSettingValue(String value) {
    if (value == null || value.length() > 512) return false;
    for (int i = 0; i < value.length(); i++) {
      char c = value.charAt(i);
      if (c == '\n' || c == '\r' || c == '\0' || c == 0x1b) return false;
    }
    return true;
  }

  private static String requirePackage(String pkg) {
    if (!validPackage(pkg)) throw new IllegalArgumentException("invalid package: " + pkg);
    return pkg;
  }

  private static String requireComponent(String component) {
    if (!validComponent(component)) {
      throw new IllegalArgumentException("invalid component: " + component);
    }
    return component;
  }

  private static String requireKey(String namespace, String key) {
    if (!SECURE.equals(namespace) && !"system".equals(namespace) && !"global".equals(namespace)) {
      throw new IllegalArgumentException("invalid settings namespace: " + namespace);
    }
    if (!validSettingKey(key)) throw new IllegalArgumentException("invalid setting key: " + key);
    return key;
  }

  private static String requireValue(String value) {
    if (!safeSettingValue(value)) throw new IllegalArgumentException("unsafe setting value");
    return value;
  }

  // ---------------------------------------------------------------- primitives

  public static String settingsGet(String namespace, String key) {
    requireKey(namespace, key);
    return "settings get " + namespace + " " + RootRunner.q(key);
  }

  public static String settingsPut(String namespace, String key, String value) {
    requireKey(namespace, key);
    requireValue(value);
    return "settings put " + namespace + " " + RootRunner.q(key) + " " + RootRunner.q(value);
  }

  public static String settingsDelete(String namespace, String key) {
    requireKey(namespace, key);
    return "settings delete " + namespace + " " + RootRunner.q(key);
  }

  public static String pmEnable(String pkgOrComponent) {
    if (!validPackage(pkgOrComponent) && !validComponent(pkgOrComponent)) {
      throw new IllegalArgumentException("invalid package/component: " + pkgOrComponent);
    }
    return "pm enable " + RootRunner.q(pkgOrComponent);
  }

  public static String pmDisableUser(String pkg) {
    return "pm disable-user --user 0 " + RootRunner.q(requirePackage(pkg));
  }

  // ---------------------------------------------------------------- setup scripts

  public static String enableGoogleScript() {
    return pmEnable(GOOGLE);
  }

  /** Backs up nothing itself: the caller writes backup.env first. */
  public static String setAssistantScript() {
    String component = requireComponent(GOOGLE_ASSISTANT);
    return pmEnable(component)
        + " >/dev/null 2>&1 || true\n"
        + settingsPut(SECURE, KEY_ASSISTANT, component)
        + "\n"
        + settingsPut(SECURE, KEY_VOICE_INTERACTION, component)
        + "\n"
        + "printf 'assistant=%s\\n' \"$("
        + settingsGet(SECURE, KEY_ASSISTANT)
        + ")\"\n"
        + "printf 'voice_interaction_service=%s\\n' \"$("
        + settingsGet(SECURE, KEY_VOICE_INTERACTION)
        + ")\"\n";
  }

  public static String screenContextScript(boolean on) {
    String v = on ? "1" : "0";
    return settingsPut(SECURE, KEY_ASSIST_STRUCTURE, v)
        + "\n"
        + settingsPut(SECURE, KEY_ASSIST_SCREENSHOT, v)
        + "\n"
        + "printf 'assist_structure_enabled=%s\\n' \"$("
        + settingsGet(SECURE, KEY_ASSIST_STRUCTURE)
        + ")\"\n"
        + "printf 'assist_screenshot_enabled=%s\\n' \"$("
        + settingsGet(SECURE, KEY_ASSIST_SCREENSHOT)
        + ")\"\n";
  }

  public static String breenoDisableScript() {
    return pmDisableUser(BREENO);
  }

  public static String breenoEnableScript() {
    return pmEnable(BREENO);
  }

  /**
   * Writes backup.env atomically: 0600 temp file in the same directory, then {@code mv -f}. An
   * interrupted su command can therefore never leave a truncated backup that still looks
   * "present" and blocks the next backup (ensureBackup never overwrites an existing one).
   */
  public static String backupWriteScript(BackupEnv backup) {
    String content = backup.format();
    return "(umask 077; printf '%s' "
        + RootRunner.q(content)
        + " > "
        + RootRunner.q(BACKUP + ".tmp")
        + " && chmod 600 "
        + RootRunner.q(BACKUP + ".tmp")
        + " && mv -f "
        + RootRunner.q(BACKUP + ".tmp")
        + " "
        + RootRunner.q(BACKUP)
        + ")\n";
  }

  /**
   * Restores every saved stock value. The backup file is intentionally kept: the app deletes it
   * with {@link #removeBackupScript()} only after the restored settings read back identical to the
   * backup, so a partial restore (a failed put/pm or a timeout) can be retried with the stock
   * values still on disk.
   */
  public static String restoreScript(BackupEnv backup) {
    StringBuilder sb = new StringBuilder();
    String[] keys = BACKUP_SECURE_KEYS;
    String[] values = backup.secureValues();
    for (int i = 0; i < keys.length; i++) {
      String value = values[i];
      if (value == null || "null".equals(value)) {
        sb.append(settingsDelete(SECURE, keys[i])).append('\n');
      } else {
        sb.append(settingsPut(SECURE, keys[i], value)).append('\n');
      }
    }
    if (BREENO_ENABLED.equals(backup.breenoState)) {
      sb.append(breenoEnableScript()).append('\n');
    } else if (BREENO_DISABLED.equals(backup.breenoState)) {
      sb.append(breenoDisableScript()).append('\n');
    }
    sb.append("echo restored=1\n");
    return sb.toString();
  }

  public static String removeBackupScript() {
    return "rm -f " + RootRunner.q(BACKUP);
  }

  // ---------------------------------------------------------------- root helper script invocations

  public static String deployScriptScript() {
    return deployScript(SCRIPT, "755");
  }

  public static String deployHelperScript() {
    return deployScript(HELPER_DEX, "644");
  }

  /**
   * Writes the new file next to its final path and renames it into place. A concurrent reader
   * (another thread running {@code sh padcts.sh} or {@code app_process}) therefore never sees a
   * truncated script or dex while a deploy is in progress.
   */
  private static String deployScript(String path, String mode) {
    String tmp = path + ".new";
    return "mkdir -p "
        + RootRunner.q(DIR)
        + " && cat > "
        + RootRunner.q(tmp)
        + " && chmod "
        + mode
        + " "
        + RootRunner.q(tmp)
        + " && mv -f "
        + RootRunner.q(tmp)
        + " "
        + RootRunner.q(path);
  }

  public static String statusScript() {
    return "sh " + RootRunner.q(SCRIPT) + " status";
  }

  public static String triggerDirectScript(String kind) {
    if (!TriggerPlan.KIND_CTS.equals(kind) && !TriggerPlan.KIND_GEMINI.equals(kind)) {
      throw new IllegalArgumentException("unknown trigger kind: " + kind);
    }
    return "sh " + RootRunner.q(SCRIPT) + " trigger " + kind;
  }

  public static String watchScript() {
    return "sh " + RootRunner.q(SCRIPT) + " watch";
  }

  public static String watchStopScript() {
    return "sh " + RootRunner.q(SCRIPT) + " watch-stop";
  }

  /**
   * v1.2.9 practice: a read-only logcat session with the same system-buffer filters as the
   * watcher but its own {@code practice.pid} — it never touches {@code watch.pid}, never starts
   * the warm helper and never triggers anything. Stopped with {@link #practiceStopScript()}.
   */
  public static String practiceScript() {
    return "sh " + RootRunner.q(SCRIPT) + " practice";
  }

  /** Stops the practice logcat named by {@code practice.pid} (validated by cmdline, SIGKILL). */
  public static String practiceStopScript() {
    return "sh " + RootRunner.q(SCRIPT) + " practice-stop";
  }

  /**
   * v1.3.0 (issue #1 step 3): read-only foreground probe for the practice comparison's third
   * step. Prints at most four focus lines from WindowManager and four resumed-activity lines;
   * {@code || true} keeps a refused or empty dumpsys from failing the probe. The printed lines
   * are classified in pure-Java {@link Practice#screenState} and never stored.
   */
  public static String screenProbeScript() {
    return "dumpsys window 2>/dev/null | grep -m 4 -E 'mCurrentFocus|mFocusedApp' || true\n"
        + "dumpsys activity activities 2>/dev/null | grep -m 4 -E 'topResumedActivity|ResumedActivity' || true\n"
        // v1.3.2 secondary clues: a Google/Bard window block plus its visibility lines (bounded
        // to 12 lines) and the Google :interactor process line. Classified in
        // Practice.screenProbe only when the focus lines are unusable; still read-only.
        + "dumpsys window windows 2>/dev/null | awk '/Window\\{/ {show = ($0 ~ /"
        + GOOGLE
        + "|"
        + BARD
        + "/)} show && (/Window\\{/ || /isVisible=/ || /reportedVisible=/ || /mViewVisibility=/) {print}' | head -n 12 || true\n"
        + "ps -A 2>/dev/null | grep -m 2 -E '"
        + GOOGLE
        + ":interactor|"
        + BARD
        + ":interactor' || true\n";
  }

  /**
   * Root liveness probe for a silent watcher (v1.1.2, hardened in v1.1.3). Prints
   * {@code watch-alive=1} only when the pid recorded in watch.pid is still live, its cmdline is
   * still the watcher (logcat after the script's exec, or the padcts.sh watch shell just before
   * it) and the process is neither stopped, zombie, dead nor frozen by a cgroup freezer.
   *
   * <p>v1.1.3: the state letter is read after the last {@code ") "} of /proc/&lt;pid&gt;/stat. The
   * old {@code cut -d' ' -f3} broke whenever the process name (comm) contained a space or a
   * closing parenthesis ({@code 123 (lg (x)) T ...}), because the fields after it shift right and
   * a stopped process read back as alive. A process frozen by the Android cached-app / ColorOS
   * Hans cgroup freezer (or SIGSTOP) still answers kill -0 and its /proc state is {@code S}, not
   * {@code T}, so the probe also treats a {@code do_freezer_trap} wchan or a cgroup.events
   * {@code frozen 1} for the process's cgroup as dead: a frozen logcat never delivers log lines,
   * and the 5s watchdog runs this probe after a long silence to reconnect honestly instead of
   * looking "running" forever.
   */
  public static String watchAliveScript() {
    return watchAliveScript(WATCH_PID, "/proc", CGROUP_ROOT);
  }

  /** Test seam for {@link #watchAliveScript()}: the pidfile path is injectable. */
  static String watchAliveScript(String pidFile) {
    return watchAliveScript(pidFile, "/proc", CGROUP_ROOT);
  }

  /** Test seam: pidfile, /proc root and cgroup v2 root are injectable for the desktop tests. */
  static String watchAliveScript(String pidFile, String procRoot, String cgroupRoot) {
    String proc = trimSlash(procRoot);
    String cgRoot = trimSlash(cgroupRoot);
    return "p=$(cat "
        + RootRunner.q(pidFile)
        + " 2>/dev/null || true)\n"
        + "if [ -n \"$p\" ] && kill -0 \"$p\" 2>/dev/null; then\n"
        + "  c=$(tr '\\000' ' ' < "
        + proc
        + "/$p/cmdline 2>/dev/null || true)\n"
        + "  st=$(cat "
        + proc
        + "/$p/stat 2>/dev/null || true)\n"
        + "  st=${st##*) }; s=${st%% *}\n"
        + "  w=$(cat "
        + proc
        + "/$p/wchan 2>/dev/null || true)\n"
        + "  cg=$(sed -n 's/^0:://p' "
        + proc
        + "/$p/cgroup 2>/dev/null | head -n 1)\n"
        + "  f=0\n"
        + "  case \"$cg\" in /*) ;; *) cg= ;; esac\n"
        + "  case \"$cg\" in *..*|*' '*) cg= ;; esac\n"
        + "  if [ -n \"$cg\" ] && grep -q '^frozen 1' \""
        + cgRoot
        + "$cg/cgroup.events\" 2>/dev/null; then f=1; fi\n"
        + "  case \"$c\" in *logcat*|*padcts.sh*watch*) m=1 ;; *) m=0 ;; esac\n"
        + "  case \"$s\" in T|t|Z|X|x|'') m=0 ;; esac\n"
        + "  case \"$w\" in *freez*) m=0 ;; esac\n"
        + "  if [ \"$f\" = 1 ]; then m=0; fi\n"
        + "  if [ \"$m\" = 1 ]; then echo 'watch-alive=1'; else echo 'watch-alive=0'; fi\n"
        + "else\n"
        + "  echo 'watch-alive=0'\n"
        + "fi\n";
  }

  private static String trimSlash(String root) {
    if (root == null || root.isEmpty()) return "";
    String r = root;
    while (r.length() > 1 && r.endsWith("/")) r = r.substring(0, r.length() - 1);
    return r;
  }

  /** True only when the liveness probe output says {@code watch-alive=1}. */
  public static boolean watchAlive(String output) {
    if (output == null) return false;
    for (String line : output.split("\\r?\\n")) {
      String t = line.trim();
      if ("watch-alive=1".equals(t)) return true;
      if ("watch-alive=0".equals(t)) return false;
    }
    return false;
  }

  /**
   * True when {@code padcts.sh watch-stop} output reports killing a real watcher pid. The script
   * always prints a following {@code warm-stopped pid=…} line, so a warm {@code pid=none} must
   * not hide a real watcher kill from {@code WatcherService} cleanup (which would then retry the
   * stop a few more times for nothing).
   */
  public static boolean watchStopKilledWatcher(String output) {
    if (output == null) return false;
    for (String line : output.split("\\r?\\n")) {
      String t = line.trim();
      if (t.startsWith("watch-stopped pid=") && !t.endsWith("pid=none")) return true;
    }
    return false;
  }

  /**
   * Starts the resident (warm) root helper daemon. The app holds its stdin/stdout pipes: one line
   * per press ({@code cts}/{@code gemini}) reaches the cached voice-interaction binder directly.
   */
  public static String warmScript() {
    return "sh " + RootRunner.q(SCRIPT) + " warm";
  }

  public static String warmStopScript() {
    return "sh " + RootRunner.q(SCRIPT) + " warm-stop";
  }

  public static String warmStatusScript() {
    return "sh " + RootRunner.q(SCRIPT) + " warm-status";
  }

  // ---------------------------------------------------------------- output parsing

  /** Parses {@code key=value} lines (first '=' splits). Unknown lines are ignored. */
  public static Map<String, String> parseKeyValues(String output) {
    Map<String, String> map = new LinkedHashMap<>();
    if (output == null) return map;
    String[] lines = output.split("\\r?\\n");
    for (String line : lines) {
      int eq = line.indexOf('=');
      if (eq <= 0) continue;
      String key = line.substring(0, eq).trim();
      String value = line.substring(eq + 1).trim();
      if (!key.isEmpty()) map.put(key, value);
    }
    return map;
  }

  public static boolean verifySetting(String output, String key, String expected) {
    String got = parseKeyValues(output).get(key);
    return got != null && got.equals(expected);
  }
}
