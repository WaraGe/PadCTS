// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts;

import java.io.IOException;

/**
 * Owns the single resident (warm) root helper of this app process.
 *
 * <p>The helper is a long-lived {@code app_process} started through {@code su -c "sh padcts.sh
 * warm"} (same dex, same {@code showSessionFromSession} call) whose stdin/stdout are pipes held by
 * this class. It binds {@code IVoiceInteractionManagerService} once at startup, so a trigger is
 * one line on the pipe instead of su fork + sh parse + app_process cold start + status script +
 * binder lookup.
 *
 * <p>Lifecycle: {@link WatcherService} starts it together with the log watcher (inside
 * {@code WATCH_STOP_LOCK}, generation-checked) and stops it on stop/destroy. When the app process
 * dies, our write end of the pipe closes and the helper sees stdin EOF and exits by itself, so it
 * cannot be left as an orphan; {@code padcts.sh watch-stop} also kills the pid recorded in
 * warm.pid (validated by /proc/&lt;pid&gt;/cmdline) as a backstop.
 *
 * <p>{@link #LOCK} only guards the client/process fields; the ping and the request round-trips run
 * outside it (WarmClient serializes requests itself), so {@link #stop()} from the main thread
 * never waits for a slow pipe.
 */
public final class WarmHelper {
  /** Per-request deadline on the pipe. A healthy helper answers in milliseconds. */
  public static final long REQUEST_TIMEOUT_MS = 900;
  /** Startup deadline: covers su fork + app_process cold start + first bind + ping answer. */
  public static final long START_PING_TIMEOUT_MS = 2500;

  private static final Object LOCK = new Object();
  private static Process proc;
  private static WarmClient client;
  private static boolean starting;

  private WarmHelper() {}

  /** True while a warm helper connection exists and has not been poisoned/closed. */
  public static boolean isAlive() {
    synchronized (LOCK) {
      return client != null && client.isAlive();
    }
  }

  /**
   * Sends one {@code cts}/{@code gemini} line to the resident helper. Returns the response line,
   * or null when there is no helper, it stopped answering, timed out or died. Any null drops the
   * connection so the caller can restart once and then fall back to the original plan.
   */
  public static String request(String kind, long timeoutMs) {
    WarmClient c;
    synchronized (LOCK) {
      c = client;
    }
    if (c == null || !c.isAlive()) return null;
    String response = c.request(kind, timeoutMs);
    if (response == null) {
      synchronized (LOCK) {
        if (client == c) closeLocked();
      }
    }
    return response;
  }

  /**
   * Starts the resident helper through su (replacing any dead local handle first) and waits for
   * its ping answer. Best effort: returns false when su, the dex or the service lookup failed, or
   * when another start is already in flight, and triggers simply use the original one-shot path.
   */
  public static boolean start(long pingTimeoutMs) {
    final Process p;
    final WarmClient c;
    synchronized (LOCK) {
      if (client != null && client.isAlive()) return true;
      if (starting) return false;
      starting = true;
      closeLocked();
      try {
        p =
            new ProcessBuilder("su", "-c", Commands.warmScript())
                .redirectErrorStream(true)
                .start();
      } catch (IOException e) {
        starting = false;
        return false;
      }
      c = new WarmClient(p.getOutputStream(), p.getInputStream());
      proc = p;
      client = c;
    }
    boolean pong = false;
    try {
      pong = c.ping(pingTimeoutMs);
    } catch (Throwable ignored) {
    }
    synchronized (LOCK) {
      starting = false;
      if (client == c) {
        if (pong) return true;
        closeLocked();
        return false;
      }
      // stop() ran while we were pinging: never resurrect a helper this process already dropped.
      close(c, p);
      return false;
    }
  }

  /**
   * Stops the resident helper: closing the pipe makes the daemon read stdin EOF and exit, and the
   * local su handle is destroyed. The root-side {@code watch-stop} cleans warm.pid as a backstop.
   */
  public static void stop() {
    final WarmClient c;
    final Process p;
    synchronized (LOCK) {
      c = client;
      p = proc;
      client = null;
      proc = null;
    }
    close(c, p);
  }

  private static void closeLocked() {
    WarmClient c = client;
    Process p = proc;
    client = null;
    proc = null;
    close(c, p);
  }

  private static void close(WarmClient c, Process p) {
    if (c != null) c.close();
    if (p != null) {
      try {
        p.destroy();
      } catch (Throwable ignored) {
      }
      try {
        if (p.isAlive()) p.destroyForcibly();
      } catch (Throwable ignored) {
      }
    }
  }
}
