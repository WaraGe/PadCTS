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
