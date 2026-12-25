// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts;

/**
 * Pure-Java reconnect and recovery policy of the Breeno log watcher (v1.1.1).
 *
 * <p>PadCTS keeps its own advantage over JngVedere/OPD2515_CST: the log is read through
 * {@code su -c logcat -b system}, so ColorOS's one-time LogcatManager consent popup never appears
 * and READ_LOGS is not needed. What it adopts from OpdCTS is its reconnect discipline:
 *
 * <ul>
 *   <li><b>never give up</b> while the user still wants the watcher — the v1.1 loop stopped for
 *       good after 5 drops (a few dozes, game-mode kills or su hiccups) and silently switched the
 *       feature off;
 *   <li><b>bounded exponential backoff</b> 1s → 2s → 4s → 8s → 16s → 30s → 60s, then 60s forever;
 *   <li><b>healthy session resets the backoff</b> — a session that delivered log output or stayed
 *       up for {@link #HEALTHY_SESSION_MS} starts the next reconnect at 1s again;
 *   <li><b>screen-aware retries</b> — while the screen is off or locked no {@code su} is forked
 *       (main changes the policy; OpdCTS waits for unlock before prompting); a slow recheck stays
 *       pending and ACTION_SCREEN_ON / ACTION_USER_PRESENT reconnects at once.
 * </ul>
 *
 * <p>No Android imports: the desktop JVM tests drive exactly the same rules the service uses.
 */
public final class WatchPolicy {
  /** Delay before retry number 1, 2, ... (the last value repeats while drops continue). */
  public static final long[] BACKOFF_MS = {1000L, 2000L, 4000L, 8000L, 16000L, 30000L, 60000L};

  /** A session that delivered output or lived at least this long is healthy. */
  public static final long HEALTHY_SESSION_MS = 30_000L;

  /** While the screen is off or locked: no su; recheck slowly and wake at once on screen-on/unlock. */
  public static final long SCREEN_OFF_RECHECK_MS = 60_000L;

  /** A logcat that is still alive after this settle window is reported as the running bridge. */
  public static final long START_SETTLE_MS = 800L;

  /** Upper bound of the displayed consecutive-failure counter (the retries themselves never stop). */
  public static final int MAX_ATTEMPTS = 99;

  private WatchPolicy() {}

  /** True when the ended session proved a working bridge (output seen) or lived long enough. */
  public static boolean healthy(long attemptDurationMs, boolean sawOutput) {
    return sawOutput || attemptDurationMs >= HEALTHY_SESSION_MS;
  }

  /**
   * Consecutive-failure counter after a session ended: a healthy session restarts the count at
   * 1, otherwise the previous count + 1, capped at {@link #MAX_ATTEMPTS}.
   */
  public static int nextFailureCount(int previous, boolean healthy) {
    int n = healthy ? 1 : Math.max(0, previous) + 1;
    return Math.min(n, MAX_ATTEMPTS);
  }

  /** Backoff delay for the 1-based attempt number (capped at the last entry). */
  public static long backoffMs(int attempt) {
    int index = Math.max(1, attempt) - 1;
    return BACKOFF_MS[Math.min(index, BACKOFF_MS.length - 1)];
  }

  /** True when a new su session may start now: the screen is interactive and unlocked. */
  public static boolean mayAttemptNow(boolean interactive, boolean locked) {
    return interactive && !locked;
  }

  /**
   * Delay before the next attempt: the backoff while the screen is usable, otherwise only the
   * slow screen-off recheck (the wake receiver reconnects instantly on screen-on / unlock).
   */
  public static long retryDelayMs(int attempt, boolean interactive, boolean locked) {
    return mayAttemptNow(interactive, locked) ? backoffMs(attempt) : SCREEN_OFF_RECHECK_MS;
  }

  /** The watcher never gives up while the user still wants it and the service was not stopped. */
  public static boolean shouldRetry(boolean wanted, boolean stopping) {
    return wanted && !stopping;
  }
}
