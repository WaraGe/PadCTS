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

  /**
   * v1.1.2 — {@code logcat -T 1} replays the last buffered matching line as soon as a session
   * starts, even before (or although) the live stream delivers anything. That historical line is
   * NOT proof that the bridge works: counting it as "output" made every dying session look
   * healthy and reset the backoff to 1s (a su fork every second). Only a line whose own log
   * timestamp is within this window of "now" proves a live stream.
   */
  public static final long FRESH_OUTPUT_MS = 5000L;

  /**
   * v1.1.2 — silent-stall detection. When the session has produced no line for this long while
   * the screen is interactive, the watchdog runs a root liveness probe (watch.pid alive, cmdline
   * is still logcat, /proc state is not stopped/zombie). A healthy quiet stream doubles the next
   * probe delay up to {@link #STALL_PROBE_MAX_MS}, so an idle device is not probed often.
   */
  public static final long STALL_PROBE_MS = 45_000L;
  public static final long STALL_PROBE_MAX_MS = 300_000L;

  /** After a failed warm-helper start, wait this long before the watchdog retries it again. */
  public static final long WARM_RETRY_MS = 60_000L;

  /** Upper bound of the displayed consecutive-failure counter (the retries themselves never stop). */
  public static final int MAX_ATTEMPTS = 99;

  private WatchPolicy() {}

  /** True when the ended session proved a working bridge (fresh output seen) or lived long enough. */
  public static boolean healthy(long attemptDurationMs, boolean sawOutput) {
    return sawOutput || attemptDurationMs >= HEALTHY_SESSION_MS;
  }

  /**
   * True when a log line really arrived from the live stream now (its own entry time is within
   * {@link #FRESH_OUTPUT_MS} of {@code nowMillis}). Non-log lines (-1) and lines replayed from the
   * buffer by {@code -T 1} are not proof.
   */
  public static boolean outputProvesLive(long lineTimeMillis, long nowMillis) {
    if (lineTimeMillis <= 0L) return false;
    if (nowMillis < lineTimeMillis) return false;
    return nowMillis - lineTimeMillis <= FRESH_OUTPUT_MS;
  }

  /** True when the stall probe should run: no line for at least the current probe delay. */
  public static boolean stallProbeDue(long silentMs, long probeDelayMs) {
    long delay = probeDelayMs > 0L ? probeDelayMs : STALL_PROBE_MS;
    return silentMs >= delay;
  }

  /**
   * Next stall-probe delay: a healthy (alive) probe doubles the delay up to the maximum; a probe
   * that found the watcher dead (or a fresh delay start) returns to the initial delay.
   */
  public static long nextStallProbeDelayMs(long currentMs, boolean alive) {
    if (!alive) return STALL_PROBE_MS;
    if (currentMs <= 0L) return STALL_PROBE_MS;
    long next = currentMs > STALL_PROBE_MAX_MS / 2 ? STALL_PROBE_MAX_MS : currentMs * 2L;
    return Math.min(next, STALL_PROBE_MAX_MS);
  }

  /** True when the warm-helper watchdog may try starting the helper again. */
  public static boolean warmRetryAllowed(long nowElapsedMs, long retryAtElapsedMs) {
    return nowElapsedMs >= retryAtElapsedMs;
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
