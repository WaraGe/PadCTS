// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts;

import java.util.Calendar;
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

  /**
   * v1.3.0: reads the read-only foreground probe output (mCurrentFocus / mFocusedApp /
   * topResumedActivity lines). {@link #SCREEN_OPENED} when a focus line names the Google app or
   * Gemini package, {@link #SCREEN_NOT_OPENED} when focus lines exist but name another package,
   * {@link #SCREEN_UNKNOWN} when the probe printed no focus line at all (dumpsys refused or
   * empty). Only the three-state result is kept; no output text is stored.
   */
  public static int screenState(String output, String googlePackage, String bardPackage) {
    if (output == null) return SCREEN_UNKNOWN;
    boolean sawFocus = false;
    for (String raw : output.split("\\r?\\n")) {
      String line = raw.trim();
      if (line.isEmpty()) continue;
      String low = line.toLowerCase(Locale.ROOT);
      if (!low.contains("mcurrentfocus")
          && !low.contains("mfocusedapp")
          && !low.contains("topresumedactivity")
          && !low.contains("mresumedactivity")
          && !low.contains("resumedactivity")) {
        continue;
      }
      sawFocus = true;
      if ((googlePackage != null && !googlePackage.isEmpty() && line.contains(googlePackage))
          || (bardPackage != null && !bardPackage.isEmpty() && line.contains(bardPackage))) {
        return SCREEN_OPENED;
      }
    }
    return sawFocus ? SCREEN_NOT_OPENED : SCREEN_UNKNOWN;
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

    public Compare(
        int kind,
        int gate,
        long verdictTimeMs,
        boolean callSuccess,
        String viaId,
        long elapsedMs,
        int screen,
        long comparedAtMs) {
      this.kind = kind;
      this.gate = gate;
      this.verdictTimeMs = Math.max(0L, verdictTimeMs);
      this.callSuccess = callSuccess;
      this.viaId = viaId != null && knownViaId(viaId) ? viaId : "";
      this.elapsedMs = Math.max(0L, elapsedMs);
      this.screen = screen < SCREEN_UNKNOWN || screen > SCREEN_OPENED ? SCREEN_UNKNOWN : screen;
      this.comparedAtMs = Math.max(0L, comparedAtMs);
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
          + comparedAtMs;
    }

    /** Parses {@link #encode()}; any malformed or out-of-range value returns null. */
    public static Compare decode(String encoded) {
      if (encoded == null) return null;
      String[] p = encoded.split("\\|", -1);
      if (p.length != 8) return null;
      try {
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
        if (verdictTime < 0L || elapsed < 0L || elapsed > 600_000L) return null;
        if (screen < SCREEN_UNKNOWN || screen > SCREEN_OPENED) return null;
        if (at <= 0L) return null;
        return new Compare(kind, gate, verdictTime, ok, via, elapsed, screen, at);
      } catch (NumberFormatException e) {
        return null;
      }
    }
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
