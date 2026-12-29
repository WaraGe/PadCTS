// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * Pure-Java rules for the read-only verdict practice session (v1.2.9, issue #1 candidate 1).
 *
 * <p>A practice session is a short, separate logcat reader that runs exactly the watcher's
 * {@link LogLineMatcher#parse} + {@link LogLineMatcher.Gate} verdicts (bottom bar, power, Google
 * process exit, duplicates ignored, stale/replayed lines ignored) and shows ONLY that verdict.
 * It never starts a trigger: {@link #wouldCall} exists only to explain the verdict in the list.
 *
 * <p>No raw log text is ever kept: a {@link Verdict} carries the structural trigger kind, the
 * gate result and the entry time — the same three values the matcher already exposes to the
 * watcher — and nothing else. The session is bounded in time ({@link #DURATION_MS}) and in rows
 * ({@link #MAX_ROWS}, newest first) and lives in memory only.
 */
public final class Practice {
  private Practice() {}

  /** One short practice session: long enough to press the bar and the power button a few times. */
  public static final long DURATION_MS = 30_000L;
  /** Verdicts kept for the diagnosis card list (newest first). */
  public static final int MAX_ROWS = 6;

  /**
   * One practice verdict: the structural trigger kind ({@link LogLineMatcher#NONE} …
   * {@link LogLineMatcher#HOME}), the gate result ({@link LogLineMatcher#ACCEPT} … {@link
   * LogLineMatcher#DUPLICATE}) and the log line's entry time. No message text.
   */
  public static final class Verdict {
    public final int kind;
    public final int gate;
    public final long timeMillis;

    public Verdict(int kind, int gate, long timeMillis) {
      this.kind = kind;
      this.gate = gate;
      this.timeMillis = timeMillis;
    }

    /** True when the gate accepted the line (outside practice that is when a call would follow). */
    public boolean accepted() {
      return gate == LogLineMatcher.ACCEPT;
    }

    /** Lang key describing this verdict in the active language. */
    public String labelKey() {
      return verdictKey(kind, gate);
    }
  }

  /** Wraps one matcher event + gate result into a practice verdict (null event → null). */
  public static Verdict verdict(LogLineMatcher.Event event, int gate) {
    if (event == null) return null;
    int g =
        gate < LogLineMatcher.ACCEPT || gate > LogLineMatcher.DUPLICATE
            ? LogLineMatcher.NOT_TRIGGER
            : gate;
    return new Verdict(event.kind, g, event.timeMillis);
  }

  /**
   * Lang key of a (kind, gate) verdict: rejected lines say why they were ignored (duplicate /
   * stale) and accepted lines name the structural trigger the watcher would have acted on.
   */
  public static String verdictKey(int kind, int gate) {
    if (gate == LogLineMatcher.DUPLICATE) return "practice_v_duplicate";
    if (gate != LogLineMatcher.ACCEPT) return "practice_v_ignored";
    switch (kind) {
      case LogLineMatcher.BAR:
      case LogLineMatcher.HOME:
        return "practice_v_bar";
      case LogLineMatcher.POWER:
        return "practice_v_power";
      case LogLineMatcher.GOOGLE_DIED:
        return "practice_v_google";
      case LogLineMatcher.POWER_SINGLE:
        return "practice_v_power_single";
      case LogLineMatcher.POWER_DOUBLE:
        return "practice_v_power_double";
      default:
        return "practice_v_ignored";
    }
  }

  /**
   * True when the verdict would start an actual call outside practice (bottom bar / home long
   * press → Circle to Search, power long press → Gemini). A practice session never calls this
   * path: it only explains the verdict to the user.
   */
  public static boolean wouldCall(int kind, int gate) {
    return gate == LogLineMatcher.ACCEPT
        && (kind == LogLineMatcher.BAR
            || kind == LogLineMatcher.HOME
            || kind == LogLineMatcher.POWER);
  }

  /** "HH:mm:ss" wall-clock text of a verdict's entry time (locale independent, 24 h). */
  public static String clock(long timeMillis) {
    // v1.3.7 audit: a damaged or tampered record outside the sane clock range (before 1970 or
    // after year 3000) is not turned into a bogus clock time.
    if (timeMillis < 0L || timeMillis > MAX_TIME_MS) return "--:--:--";
    Calendar c = Calendar.getInstance();
    c.setTimeInMillis(timeMillis);
    return two(c.get(Calendar.HOUR_OF_DAY))
        + ":"
        + two(c.get(Calendar.MINUTE))
        + ":"
        + two(c.get(Calendar.SECOND));
  }

  /** One list row: "06:42:13 · 전원 길게 → 제미나이로 판정 (연습 — 호출 생략)". */
  public static String rowText(Verdict verdict) {
    if (verdict == null) return "";
    return clock(verdict.timeMillis) + " \u00b7 " + Lang.t(verdictKey(verdict.kind, verdict.gate));
  }

  /** Milliseconds left in the session (0 once the deadline passed or no session is set). */
  public static long remainingMs(long deadlineElapsedMs, long nowElapsedMs) {
    if (deadlineElapsedMs <= 0L) return 0L;
    long left = deadlineElapsedMs - nowElapsedMs;
    return left <= 0L ? 0L : left;
  }

  /** Whole seconds left, rounded up (0 when expired) — the countdown shown on the card. */
  public static long remainingSeconds(long deadlineElapsedMs, long nowElapsedMs) {
    long ms = remainingMs(deadlineElapsedMs, nowElapsedMs);
    return ms <= 0L ? 0L : (ms + 999L) / 1000L;
  }

  /** True once the session deadline has passed (false when no deadline is set). */
  public static boolean expired(long deadlineElapsedMs, long nowElapsedMs) {
    return deadlineElapsedMs > 0L && nowElapsedMs >= deadlineElapsedMs;
  }

  // ---------------------------------------------------------------- v1.3.0: practice → real call compare

  /** Trigger kind an accepted verdict would call ({@code cts} for bar/home, {@code gemini} for power), or null. */
  public static String callKind(int kind, int gate) {
    if (!wouldCall(kind, gate)) return null;
    return kind == LogLineMatcher.POWER ? TriggerPlan.KIND_GEMINI : TriggerPlan.KIND_CTS;
  }

  /** Trigger kind of a verdict that would have called, or null when it would not call. */
  public static String callKind(Verdict verdict) {
    return verdict == null ? null : callKind(verdict.kind, verdict.gate);
  }

  /** Index (0 = newest) of the newest verdict in the log that would have called, or -1. */
  public static int callableIndex(Log log) {
    if (log == null) return -1;
    for (int i = 0; i < log.size(); i++) {
      if (callKind(log.row(i)) != null) return i;
    }
    return -1;
  }

  /** Newest verdict in the log that would have called, or null. */
  public static Verdict newestCallable(Log log) {
    int i = callableIndex(log);
    return i < 0 ? null : log.row(i);
  }

  /** Screen probe results for the comparison's third step (was the Google UI really opened?). */
  public static final int SCREEN_UNKNOWN = -1, SCREEN_NOT_OPENED = 0, SCREEN_OPENED = 1;

  /** v1.3.2: short screen-probe reason codes (stored as a code only — never device output text). */
  public static final String PROBE_OK = "",
      PROBE_EMPTY = "empty",
      PROBE_PERMISSION = "permission",
      PROBE_NO_FOCUS = "no_focus";

  /** v1.3.2: the three-state screen result plus a short reason code (only when UNKNOWN). */
  public static final class ScreenProbe {
    public final int state;
    public final String reason;

    ScreenProbe(int state, String reason) {
      this.state = state;
      this.reason = reason == null ? PROBE_OK : reason;
    }
  }

  /**
   * v1.3.0: reads the read-only foreground probe output (mCurrentFocus / mFocusedApp /
   * topResumedActivity lines). {@link #SCREEN_OPENED} when a focus line names the Google app or
   * Gemini package, {@link #SCREEN_NOT_OPENED} when focus lines exist but name another package,
   * {@link #SCREEN_UNKNOWN} when the probe printed no focus line at all (dumpsys refused or
   * empty). Only the three-state result is kept; no output text is stored.
   *
   * <p>v1.3.2: delegates to {@link #screenProbe(String, String, String)} — mCurrentFocus now takes
   * priority over mFocusedApp so a stale mFocusedApp does not report the Google UI as open while
   * another window really has focus.
   */
  public static int screenState(String output, String googlePackage, String bardPackage) {
    return screenProbe(output, googlePackage, bardPackage).state;
  }

  /**
   * v1.3.2: precise screen-open classification. Priority order of the primary focus signals:
   *
   * <ol>
   *   <li>{@code mCurrentFocus} — the window that really has input focus. When it is readable its
   *       answer decides; {@code mFocusedApp} (which lags behind transitions and can still name
   *       the Google app after the user left it) cannot override it.
   *   <li>{@code mFocusedApp} — only when mCurrentFocus is absent or {@code null}.
   *   <li>resumed activity lines ({@code topResumedActivity}/{@code ResumedActivity}) — only when
   *       both window focus lines are absent or {@code null}.
   * </ol>
   *
   * <p>Secondary clues, used only when the primary focus signals are all unusable: a Google/Bard
   * window block reported visible ({@code isVisible=true}/{@code reportedVisible=true} or
   * {@code mViewVisibility=0x0}) <em>and</em> the Google {@code :interactor} process line. Both
   * clues must agree — either one alone stays {@link #SCREEN_UNKNOWN} (never guessed). The
   * reason code is {@link #PROBE_EMPTY} (no output), {@link #PROBE_PERMISSION} (dumpsys refused)
   * or {@link #PROBE_NO_FOCUS} otherwise.
   */
  public static ScreenProbe screenProbe(String output, String googlePackage, String bardPackage) {
    if (output == null) return new ScreenProbe(SCREEN_UNKNOWN, PROBE_EMPTY);
    String g = googlePackage == null ? "" : googlePackage.trim();
    String b = bardPackage == null ? "" : bardPackage.trim();
    boolean sawLine = false;
    // 1 = names Google/Bard, 0 = names another window/app, -1 = no usable answer (=null).
    int cur = -1, app = -1, resumed = -1;
    boolean googleWindowOpen = false;
    boolean googleWindowVisible = false;
    boolean sawVisibleWindow = false;
    boolean sawInteractor = false;
    String lowerAll = output.toLowerCase(Locale.ROOT);
    for (String raw : output.split("\\r?\\n")) {
      String line = raw.trim();
      if (line.isEmpty()) continue;
      sawLine = true;
      String low = line.toLowerCase(Locale.ROOT);
      boolean focusLine =
          low.contains("mcurrentfocus")
              || low.contains("mfocusedapp")
              || low.contains("topresumedactivity")
              || low.contains("mresumedactivity")
              || low.contains("resumedactivity");
      if (focusLine) {
        // Finalize a Google window block that a focus line interrupted.
        if (googleWindowOpen && googleWindowVisible) sawVisibleWindow = true;
        googleWindowOpen = false;
        googleWindowVisible = false;
        boolean nullFocus = low.contains("=null") || low.endsWith("null");
        int v = namesTarget(line, g, b) ? 1 : (nullFocus ? -1 : 0);
        if (low.contains("mcurrentfocus")) {
          if (v > cur) cur = v;
        } else if (low.contains("mfocusedapp")) {
          if (v > app) app = v;
        } else {
          if (v > resumed) resumed = v;
        }
        continue;
      }
      // Secondary clue 1: a Google/Bard window block (header + its visibility lines).
      if (low.contains("window{")) {
        if (googleWindowOpen && googleWindowVisible) sawVisibleWindow = true;
        googleWindowOpen = namesTarget(line, g, b);
        googleWindowVisible = googleWindowOpen && visibleMarker(low);
        continue;
      }
      if (googleWindowOpen) {
        if (visibleMarker(low)) googleWindowVisible = true;
        if (low.contains(":interactor") && namesTarget(line, g, b)) sawInteractor = true;
        continue;
      }
      // Secondary clue 2: the Google :interactor process line (ps -A output).
      if (low.contains(":interactor") && namesTarget(line, g, b)) sawInteractor = true;
    }
    if (googleWindowOpen && googleWindowVisible) sawVisibleWindow = true;

    int state;
    if (cur >= 0) state = cur == 1 ? SCREEN_OPENED : SCREEN_NOT_OPENED;
    else if (app >= 0) state = app == 1 ? SCREEN_OPENED : SCREEN_NOT_OPENED;
    else if (resumed >= 0) state = resumed == 1 ? SCREEN_OPENED : SCREEN_NOT_OPENED;
    else if (sawVisibleWindow && sawInteractor) state = SCREEN_OPENED;
    else state = SCREEN_UNKNOWN;

    String reason = PROBE_OK;
    if (state == SCREEN_UNKNOWN) {
      if (!sawLine) reason = PROBE_EMPTY;
      else if (permissionDenial(lowerAll)) reason = PROBE_PERMISSION;
      else reason = PROBE_NO_FOCUS;
    }
    return new ScreenProbe(state, reason);
  }

  /** True when the line names the Google or Gemini package at a package boundary. */
  static boolean namesTarget(String line, String googlePackage, String bardPackage) {
    return packageNamed(line, googlePackage) || packageNamed(line, bardPackage);
  }

  private static boolean packageNamed(String line, String pkg) {
    if (line == null || pkg == null || pkg.isEmpty()) return false;
    int from = 0;
    while (true) {
      int i = line.indexOf(pkg, from);
      if (i < 0) return false;
      int end = i + pkg.length();
      // v1.3.5 audit: the match must also start at a package boundary. The v1.3.2 check
      // looked only at the character after the package, so a window of a different app whose
      // package merely ENDS with the Google package name (a valid package name such as
      // "evilcom.google.android.googlequicksearchbox/.Main") was accepted as Google OPENED.
      boolean leftOk = i == 0 || packageSeparator(line.charAt(i - 1));
      if (leftOk) {
        if (end >= line.length()) return true;
        char next = line.charAt(end);
        if (next == '/' || next == ':' || next == '}' || next == ' ' || next == '\t' || next == ',') {
          return true;
        }
      }
      from = i + 1;
    }
  }

  /** A character that may precede a package name in dumpsys / ps output (not [a-z0-9._]). */
  private static boolean packageSeparator(char c) {
    return c == ' '
        || c == '\t'
        || c == '{'
        || c == '/'
        || c == ':'
        || c == '='
        || c == '('
        || c == '"'
        || c == '\''
        || c == ','
        || c == '}'
        || c == ';'
        || c == '[';
  }

  /** Window visibility markers printed by dumpsys window windows. */
  private static boolean visibleMarker(String lowLine) {
    return lowLine.contains("isvisible=true")
        || lowLine.contains("reportedvisible=true")
        || lowLine.contains("mviewvisibility=0x0");
  }

  private static boolean permissionDenial(String lowerOutput) {
    return lowerOutput.contains("permission denial")
        || lowerOutput.contains("permission denied")
        || lowerOutput.contains("securityexception")
        || lowerOutput.contains("can't dump")
        || lowerOutput.contains("cannot dump")
        || lowerOutput.contains("not allowed to dump");
  }

  // ---------------------------------------------------------------- v1.3.2: comparison failure codes

  /** v1.3.3: maximum number of screen probes one comparison runs (0.7 s / 1.4 s). */
  public static final int PROBE_NO_FOCUS_MAX = 2;

  /** Short codes for why a practice comparison did not confirm the Google screen (no log text). */
  public static final String FAIL_NONE = "",
      FAIL_COOLDOWN = "cooldown",
      FAIL_LOCK = "lock",
      FAIL_SCREEN_OFF = "screen_off",
      FAIL_PERMISSION = "permission",
      FAIL_GOOGLE = "google",
      FAIL_CALL = "call",
      FAIL_PROBE = "probe",
      /** v1.3.4: the call ran but the focused window was clearly another app — the Google UI did
       * not open. Separate from {@link #FAIL_PROBE} (the focus could not be read at all). */
      FAIL_NOT_OPEN = "not_open";

  /** v1.3.6 audit: longest corrupted/synthetic record accepted by {@link Compare#decode} — a real
   * record is under 70 characters, so a huge pref value with thousands of separators is refused
   * before split() allocates an array for it. */
  public static final int MAX_ENCODED_LEN = 128;

  /** v1.3.7 audit: sane upper bound for a stored comparison time (year 3000) — a tampered record
   * beyond this is refused by {@link Compare#decode} and shows no clock time in {@link #clock}.
   * Same bound as {@link UpdateHistory#MAX_TIME_MS}. */
  public static final long MAX_TIME_MS = UpdateHistory.MAX_TIME_MS;

  /** True for one of the known short failure codes (empty = no failure). */
  public static boolean knownFailCode(String code) {
    if (code == null) return false;
    return code.isEmpty()
        || FAIL_COOLDOWN.equals(code)
        || FAIL_LOCK.equals(code)
        || FAIL_SCREEN_OFF.equals(code)
        || FAIL_PERMISSION.equals(code)
        || FAIL_GOOGLE.equals(code)
        || FAIL_CALL.equals(code)
        || FAIL_PROBE.equals(code)
        || FAIL_NOT_OPEN.equals(code);
  }

  /** Lang key of a failure code label, or "" when no label is needed. */
  public static String failReasonKey(String code) {
    if (FAIL_COOLDOWN.equals(code)) return "cmp_fail_cooldown";
    if (FAIL_LOCK.equals(code)) return "cmp_fail_lock";
    if (FAIL_SCREEN_OFF.equals(code)) return "cmp_fail_screen_off";
    if (FAIL_PERMISSION.equals(code)) return "cmp_fail_permission";
    if (FAIL_GOOGLE.equals(code)) return "cmp_fail_google";
    if (FAIL_CALL.equals(code)) return "cmp_fail_call";
    if (FAIL_PROBE.equals(code)) return "cmp_fail_probe";
    if (FAIL_NOT_OPEN.equals(code)) return "cmp_fail_not_open";
    return "";
  }

  /**
   * v1.3.3: true when a comparison that failed with this code may run again from the same
   * practice — the call never started because of a temporary condition (2.5 s cooldown, screen
   * locked, screen off), so fixing the condition and pressing [다시 비교] is safe. Every other
   * code (permission/google/call/probe/not_open or success) keeps the one-shot rule.
   */
  public static boolean retryableFailCode(String code) {
    return FAIL_COOLDOWN.equals(code) || FAIL_LOCK.equals(code) || FAIL_SCREEN_OFF.equals(code);
  }

  /** v1.3.3: true when the saved comparison failed for a retryable reason (its call never ran). */
  public static boolean canRetryCompare(Compare cmp) {
    return cmp != null && !cmp.callSuccess && retryableFailCode(cmp.failCode);
  }

  /**
   * v1.3.3 audit: only a call that actually ran starts the 2.5 s cooldown — a success or a call
   * step that was attempted and failed ({@link #FAIL_CALL}). A pre-check refusal (screen off,
   * locked, no su, Google unusable) made no call, so it must not block the next try (otherwise
   * the [다시 비교] retry right after turning the screen on would fail with cooldown).
   */
  public static boolean startsCooldown(boolean success, String failCode) {
    if (success) return true;
    // An unknown/empty failure code is treated as a call failure (conservative).
    return failCode == null || failCode.isEmpty() || FAIL_CALL.equals(failCode);
  }

  /** Maps the trigger outcome's own short code to a comparison failure code. */
  public static String failCodeForOutcome(String outcomeCode) {
    if (outcomeCode == null || outcomeCode.isEmpty() || FAIL_NONE.equals(outcomeCode)) {
      return FAIL_CALL;
    }
    return knownFailCode(outcomeCode) ? outcomeCode : FAIL_CALL;
  }

  /**
   * Maps the screen probe result to a comparison failure code ("" when the screen opened).
   *
   * <p>v1.3.4: a clearly-not-opened screen ({@link #SCREEN_NOT_OPENED} — focus lines existed and
   * named another app) is {@link #FAIL_NOT_OPEN}, no longer lumped with {@link #FAIL_PROBE}
   * ("screen focus unconfirmed"), which is now only for {@link #SCREEN_UNKNOWN} where the focus
   * line could not be read. A dumpsys permission refusal stays {@link #FAIL_PERMISSION}.
   */
  public static String failCodeForScreen(int screen, String probeReason) {
    if (screen == SCREEN_OPENED) return FAIL_NONE;
    if (PROBE_PERMISSION.equals(probeReason)) return FAIL_PERMISSION;
    if (screen == SCREEN_NOT_OPENED) return FAIL_NOT_OPEN;
    return FAIL_PROBE;
  }

  /** True for a TriggerPlan step id that a Compare may hold (warm/direct/handoff/voice/assist/bard/search). */
  static boolean knownViaId(String viaId) {
    return TriggerPlan.STEP_WARM.equals(viaId)
        || TriggerPlan.STEP_DIRECT.equals(viaId)
        || TriggerPlan.STEP_HANDOFF.equals(viaId)
        || TriggerPlan.STEP_VOICE.equals(viaId)
        || TriggerPlan.STEP_ASSIST.equals(viaId)
        || TriggerPlan.STEP_BARD.equals(viaId)
        || TriggerPlan.STEP_SEARCH.equals(viaId);
  }

  /**
   * v1.3.0 (issue #1 step 3): one saved practice → real call comparison. It holds only the
   * verdict (kind/gate/time), whether the call request succeeded (plus route id + elapsed ms)
   * and the three-state screen result — the same structural values the verdict and the
   * TriggerRunner outcome already expose. No raw log line, no device output text.
   */
  public static final class Compare {
    public final int kind;
    public final int gate;
    public final long verdictTimeMs;
    public final boolean callSuccess;
    public final String viaId;
    public final long elapsedMs;
    public final int screen;
    public final long comparedAtMs;
    /** v1.3.2: short failure code ("" when the screen opened); a code only, never log text. */
    public final String failCode;
    /** v1.3.3: how many of the two screen probes returned SCREEN_UNKNOWN with PROBE_NO_FOCUS. */
    public final int probeNoFocus;

    public Compare(
        int kind,
        int gate,
        long verdictTimeMs,
        boolean callSuccess,
        String viaId,
        long elapsedMs,
        int screen,
        long comparedAtMs) {
      this(
          kind,
          gate,
          verdictTimeMs,
          callSuccess,
          viaId,
          elapsedMs,
          screen,
          comparedAtMs,
          FAIL_NONE,
          0);
    }

    public Compare(
        int kind,
        int gate,
        long verdictTimeMs,
        boolean callSuccess,
        String viaId,
        long elapsedMs,
        int screen,
        long comparedAtMs,
        String failCode) {
      this(
          kind,
          gate,
          verdictTimeMs,
          callSuccess,
          viaId,
          elapsedMs,
          screen,
          comparedAtMs,
          failCode,
          0);
    }

    public Compare(
        int kind,
        int gate,
        long verdictTimeMs,
        boolean callSuccess,
        String viaId,
        long elapsedMs,
        int screen,
        long comparedAtMs,
        String failCode,
        int probeNoFocus) {
      this.kind = kind;
      this.gate = gate;
      this.verdictTimeMs = Math.max(0L, verdictTimeMs);
      this.callSuccess = callSuccess;
      this.viaId = viaId != null && knownViaId(viaId) ? viaId : "";
      this.elapsedMs = Math.max(0L, elapsedMs);
      this.screen = screen < SCREEN_UNKNOWN || screen > SCREEN_OPENED ? SCREEN_UNKNOWN : screen;
      this.comparedAtMs = Math.max(0L, comparedAtMs);
      this.failCode = knownFailCode(failCode) ? failCode : FAIL_NONE;
      this.probeNoFocus = Math.max(0, Math.min(PROBE_NO_FOCUS_MAX, probeNoFocus));
    }

    /** Trigger kind this comparison actually called ({@code cts} or {@code gemini}), or null. */
    public String callKind() {
      return Practice.callKind(kind, gate);
    }

    /** Compact single-line encoding for the one saved summary (no whitespace, no raw text). */
    public String encode() {
      return kind
          + "|"
          + gate
          + "|"
          + verdictTimeMs
          + "|"
          + (callSuccess ? "1" : "0")
          + "|"
          + viaId
          + "|"
          + elapsedMs
          + "|"
          + screen
          + "|"
          + comparedAtMs
          + "|"
          + failCode
          + "|"
          + probeNoFocus;
    }

    /**
     * Parses {@link #encode()}; any malformed or out-of-range value returns null. v1.3.2 accepts
     * the older 8-field record (no failure code) and the 9-field record with a trailing code;
     * v1.3.3 adds the optional 10th field (no-focus probe count 0–2).
     */
    public static Compare decode(String encoded) {
      if (encoded == null || encoded.length() > MAX_ENCODED_LEN) return null;
      String[] p = encoded.split("\\|", -1);
      if (p.length != 8 && p.length != 9 && p.length != 10) return null;
      try {
        String fail = p.length >= 9 ? p[8] : FAIL_NONE;
        if (!knownFailCode(fail)) return null;
        int noFocus = p.length == 10 ? Integer.parseInt(p[9]) : 0;
        if (noFocus < 0 || noFocus > PROBE_NO_FOCUS_MAX) return null;
        int kind = Integer.parseInt(p[0]);
        int gate = Integer.parseInt(p[1]);
        long verdictTime = Long.parseLong(p[2]);
        if (!"0".equals(p[3]) && !"1".equals(p[3])) return null;
        boolean ok = "1".equals(p[3]);
        String via = p[4];
        if (!via.isEmpty() && !knownViaId(via)) return null;
        long elapsed = Long.parseLong(p[5]);
        int screen = Integer.parseInt(p[6]);
        long at = Long.parseLong(p[7]);
        if (kind < LogLineMatcher.NONE || kind > LogLineMatcher.HOME) return null;
        if (gate < LogLineMatcher.ACCEPT || gate > LogLineMatcher.DUPLICATE) return null;
        if (Practice.callKind(kind, gate) == null) return null;
        if (verdictTime < 0L || verdictTime > MAX_TIME_MS || elapsed < 0L || elapsed > 600_000L) return null;
        if (screen < SCREEN_UNKNOWN || screen > SCREEN_OPENED) return null;
        if (at <= 0L || at > MAX_TIME_MS) return null;
        return new Compare(kind, gate, verdictTime, ok, via, elapsed, screen, at, fail, noFocus);
      } catch (NumberFormatException e) {
        return null;
      }
    }
  }

  // ---------------------------------------------------------------- v1.3.5: compare guidance + history

  /** One-tap shortcut ids offered under a failed comparison result. */
  public static final String SHORTCUT_NONE = "",
      SHORTCUT_SETUP = "setup",
      SHORTCUT_STATUS = "status",
      SHORTCUT_RETRY = "retry",
      /** v1.3.6: direct system battery-optimisation (App quick freeze exception) list. */
      SHORTCUT_BATTERY = "battery";

  /**
   * v1.3.5: one-tap shortcut for a comparison failure reason code. A real call that did not
   * open the Google UI ({@code not_open}) or a failed call / Google step points at the SETUP
   * card's call settings; a screen-focus probe or su permission problem re-checks the read-only
   * status; a temporary pre-check refusal (cooldown, lock, screen off — the call never ran)
   * offers to compare again.
   */
  public static String shortcutId(String failCode) {
    if (FAIL_COOLDOWN.equals(failCode)
        || FAIL_LOCK.equals(failCode)
        || FAIL_SCREEN_OFF.equals(failCode)) {
      return SHORTCUT_RETRY;
    }
    if (FAIL_PERMISSION.equals(failCode) || FAIL_PROBE.equals(failCode)) return SHORTCUT_STATUS;
    if (FAIL_GOOGLE.equals(failCode)
        || FAIL_CALL.equals(failCode)
        || FAIL_NOT_OPEN.equals(failCode)) {
      return SHORTCUT_SETUP;
    }
    return SHORTCUT_NONE;
  }

  /** Shortcut id for a saved comparison (empty when the screen opened and nothing failed). */
  public static String shortcutId(Compare cmp) {
    if (cmp == null) return SHORTCUT_NONE;
    if (cmp.callSuccess && cmp.screen == SCREEN_OPENED) return SHORTCUT_NONE;
    String id = shortcutId(cmp.failCode);
    if (!id.isEmpty()) return id;
    // v1.3.0–v1.3.1 records have no failure code: a failed call points at the call settings, a
    // call that ran but an unconfirmed screen points at the status re-check.
    return cmp.callSuccess ? SHORTCUT_STATUS : SHORTCUT_SETUP;
  }

  /**
   * v1.3.6: an extra shortcut shown beside the main one. When the Google UI did not open
   * ({@code not_open}) the usual SETUP shortcut stays, and this offers the system battery
   * optimisation list (ColorOS App quick freeze exception) in one tap. Every other result has
   * none.
   */
  public static String extraShortcutId(Compare cmp) {
    if (cmp == null) return SHORTCUT_NONE;
    if (FAIL_NOT_OPEN.equals(cmp.failCode)) return SHORTCUT_BATTERY;
    // v1.3.0–v1.3.1 records carry no failure code: a real call that left another app focused
    // is the same not_open situation, so the battery list is offered for them as well.
    if (cmp.callSuccess && cmp.screen == SCREEN_NOT_OPENED && cmp.failCode.isEmpty()) {
      return SHORTCUT_BATTERY;
    }
    return SHORTCUT_NONE;
  }

  /** Lang key of the extra shortcut label, or "" when there is none. */
  public static String extraShortcutLabelKey(Compare cmp) {
    return SHORTCUT_BATTERY.equals(extraShortcutId(cmp)) ? "cmp_battery_btn" : "";
  }

  /** Lang key of the shortcut button label for a comparison, or "" when there is none. */
  public static String shortcutLabelKey(Compare cmp) {
    if (cmp == null) return "";
    if (FAIL_COOLDOWN.equals(cmp.failCode)) return "cmp_shortcut_retry";
    if (FAIL_LOCK.equals(cmp.failCode) || FAIL_SCREEN_OFF.equals(cmp.failCode)) {
      return "cmp_retry_btn";
    }
    String id = shortcutId(cmp);
    if (SHORTCUT_SETUP.equals(id)) return "cmp_shortcut_setup";
    if (SHORTCUT_STATUS.equals(id)) return "cmp_shortcut_status";
    if (SHORTCUT_RETRY.equals(id)) return "cmp_shortcut_retry";
    return "";
  }

  /** Maximum number of recent comparisons kept in the compact history (newest first). */
  public static final int HISTORY_MAX = 5;

  /**
   * v1.3.5: adds a comparison to a bounded newest-first history (at most {@link #HISTORY_MAX}).
   * Only structural {@link Compare} records go in — a raw log line or screen text never can.
   * Returns a new list; the input list is left untouched.
   */
  public static List<Compare> pushHistory(List<Compare> history, Compare cmp) {
    List<Compare> out = new ArrayList<>();
    if (cmp != null) out.add(cmp);
    if (history != null) {
      for (Compare c : history) {
        if (c == null) continue;
        if (cmp != null && c.encode().equals(cmp.encode())) continue;
        if (out.size() >= HISTORY_MAX) break;
        out.add(c);
      }
    }
    return out;
  }

  /** Encodes a history list into one preference string (one Compare record per line). */
  public static String encodeHistory(List<Compare> history) {
    if (history == null) return "";
    StringBuilder sb = new StringBuilder();
    int n = 0;
    for (Compare c : history) {
      if (c == null) continue;
      if (n >= HISTORY_MAX) break;
      if (n > 0) sb.append('\n');
      sb.append(c.encode());
      n++;
    }
    return sb.toString();
  }

  /**
   * Decodes a stored history: blank lines and malformed or out-of-range records are skipped,
   * and at most {@link #HISTORY_MAX} records are returned (never null).
   */
  public static List<Compare> decodeHistory(String encoded) {
    List<Compare> out = new ArrayList<>();
    if (encoded == null) return out;
    // v1.3.6 audit: bounded pref value — a valid history is 5 records of at most
    // MAX_ENCODED_LEN plus 4 newlines; anything larger is corrupt and never split.
    if (encoded.length() > HISTORY_MAX * (MAX_ENCODED_LEN + 1)) return out;
    for (String line : encoded.split("\n")) {
      String s = line.trim();
      if (s.isEmpty()) continue;
      Compare c = Compare.decode(s);
      if (c != null) {
        out.add(c);
        if (out.size() >= HISTORY_MAX) break;
      }
    }
    return out;
  }

  /**
   * v1.3.5: one compact history row built only from structural fields and Lang keys —
   * "17:04:22 · 하단 바 → 서클 투 서치로 판정 · 호출 성공 → 확인됨".
   */
  public static String historyLine(Compare cmp) {
    if (cmp == null) return "";
    String call = Lang.t(cmp.callSuccess ? "cmp_hist_call_ok" : "cmp_hist_call_fail");
    String screen =
        cmp.screen == SCREEN_OPENED
            ? Lang.t("cmp_screen_open")
            : cmp.screen == SCREEN_NOT_OPENED
                ? Lang.t("cmp_screen_not_open")
                : Lang.t("cmp_screen_unknown");
    return Lang.f(
        "cmp_hist_line",
        clock(cmp.comparedAtMs),
        Lang.t(verdictKey(cmp.kind, cmp.gate)),
        call,
        screen);
  }

  /**
   * v1.3.6: step-by-step detail lines of one saved comparison for the expandable history row —
   * input verdict (verdict time + kind), call request (elapsed ms + route), screen result, the
   * stored failure reason code and, when both probes came back no_focus, the attempt count.
   * Built only from structural Compare fields and Lang keys — no raw log or screen text.
   */
  public static List<String> historyDetailLines(Compare cmp) {
    List<String> out = new ArrayList<>();
    if (cmp == null) return out;
    String call;
    if (cmp.callSuccess) {
      String path = cmp.viaId.isEmpty() ? null : TriggerPlan.pathLabel(cmp.viaId);
      String route = path != null ? path : "-";
      call = Lang.f("cmp_call_ok", cmp.elapsedMs, route);
    } else {
      call = Lang.t("cmp_call_fail");
    }
    String screen =
        cmp.screen == SCREEN_OPENED
            ? Lang.t("cmp_screen_open")
            : cmp.screen == SCREEN_NOT_OPENED
                ? Lang.t("cmp_screen_not_open")
                : Lang.t("cmp_screen_unknown");
    out.add(
        Lang.f(
            "cmp_hist_detail_input",
            clock(cmp.verdictTimeMs),
            Lang.t(verdictKey(cmp.kind, cmp.gate))));
    out.add(Lang.f("cmp_hist_detail_call", call));
    out.add(Lang.f("cmp_hist_detail_screen", screen));
    if (cmp.failCode.isEmpty()) {
      out.add(Lang.t("cmp_hist_reason_none"));
    } else {
      String reasonKey = failReasonKey(cmp.failCode);
      String reason = reasonKey.isEmpty() ? cmp.failCode : Lang.t(reasonKey);
      out.add(Lang.f("cmp_hist_detail_reason", reason, cmp.failCode));
    }
    if (cmp.screen != SCREEN_OPENED && cmp.probeNoFocus >= PROBE_NO_FOCUS_MAX) {
      out.add(Lang.f("cmp_probe_tries", cmp.probeNoFocus));
    }
    return out;
  }

  /**
   * v1.3.6: appends the status re-check result line to the comparison summary sentence. When there
   * is no status result yet (empty line) the summary stays exactly as it was.
   */
  public static String appendStatusLine(String summary, String statusLine) {
    if (summary == null || summary.isEmpty()) return "";
    if (statusLine == null || statusLine.isEmpty()) return summary;
    return summary + "\n" + statusLine;
  }

  // ---------------------------------------------------------------- v1.3.7: history export

  /** v1.3.7: longest exported history summary (surrogate-safe clip). */
  public static final int EXPORT_MAX_CHARS = 2000;

  /**
   * v1.3.7: plain-text structural summary of the recent comparisons for the clipboard — a title
   * line (count) and, for each of the newest {@link #HISTORY_MAX} records, the one-line summary
   * plus its step detail lines, numbered. Built ONLY from the structural {@link Compare} fields
   * and Lang keys (the same builders the card uses): no raw log line, device output or screen
   * text can ever enter it. Empty when there is no valid record.
   */
  public static String historyExportText(List<Compare> history) {
    if (history == null || history.isEmpty()) return "";
    List<Compare> valid = new ArrayList<>();
    for (Compare c : history) {
      if (c == null) continue;
      if (valid.size() >= HISTORY_MAX) break;
      valid.add(c);
    }
    if (valid.isEmpty()) return "";
    StringBuilder sb = new StringBuilder();
    sb.append(Lang.f("cmp_export_title", valid.size()));
    for (int i = 0; i < valid.size(); i++) {
      Compare c = valid.get(i);
      sb.append('\n').append(i + 1).append(". ").append(historyLine(c));
      for (String detail : historyDetailLines(c)) {
        sb.append("\n   - ").append(detail);
      }
    }
    if (sb.length() > EXPORT_MAX_CHARS) {
      int end = EXPORT_MAX_CHARS - 1;
      if (end > 0 && Character.isHighSurrogate(sb.charAt(end - 1))) end--;
      return sb.substring(0, end).trim() + "\u2026";
    }
    return sb.toString();
  }

  private static String two(int n) {
    return String.format(Locale.ROOT, "%02d", n);
  }

  /**
   * Bounded, newest-first, in-memory list of practice verdicts with accepted / ignored totals.
   * Adding beyond {@link #MAX_ROWS} drops the oldest row; no raw log line can enter it because
   * the only input is a {@link Verdict}.
   */
  public static final class Log {
    private final Verdict[] rows = new Verdict[MAX_ROWS];
    private int count;
    private int accepted;
    private int ignored;

    public void add(Verdict verdict) {
      if (verdict == null) return;
      int last = Math.min(count, MAX_ROWS - 1);
      for (int i = last; i > 0; i--) rows[i] = rows[i - 1];
      rows[0] = verdict;
      if (count < MAX_ROWS) count++;
      if (verdict.accepted()) accepted++;
      else ignored++;
    }

    public int size() {
      return count;
    }

    /** Row i with 0 = newest, or null outside 0 … size−1. */
    public Verdict row(int i) {
      return i >= 0 && i < count ? rows[i] : null;
    }

    /** Verdicts the gate accepted (outside practice, the lines a call would follow). */
    public int acceptedCount() {
      return accepted;
    }

    /** Verdicts the gate rejected (duplicate, stale or before session). */
    public int ignoredCount() {
      return ignored;
    }

    public void clear() {
      for (int i = 0; i < rows.length; i++) rows[i] = null;
      count = 0;
      accepted = 0;
      ignored = 0;
    }
  }
}
