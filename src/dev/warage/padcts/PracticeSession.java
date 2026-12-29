// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * v1.2.9 (issue #1, candidate 1): read-only verdict practice session.
 *
 * <p>A short, separate logcat reader — independent of {@link WatcherService} — that runs the
 * same {@link LogLineMatcher#parse} + {@link LogLineMatcher.Gate} verdicts as the watcher
 * (bottom bar / power / Google exit, duplicates ignored) and reports ONLY that verdict: it never
 * starts a trigger call, never touches the warm helper and never stores a raw log line (a
 * {@link Practice.Verdict} keeps just the trigger kind, the gate result and the entry time).
 *
 * <p>The root-side reader is {@code padcts.sh practice}: the same {@code logcat -b system}
 * filters with its own {@code practice.pid}, so it never overwrites {@code watch.pid} and is
 * killed (SIGKILL, cmdline-checked) by {@code padcts.sh practice-stop}. No new permission is
 * used. The session ends by itself after {@link Practice#DURATION_MS} (timeout), when the user
 * stops it ({@link #stop}) or when the screen goes away — MainActivity always ends it in onPause
 * and resumes the paused watcher ({@link WatcherService#pauseForPractice} /
 * {@link WatcherService#resumeAfterPractice}).
 */
final class PracticeSession {
  private PracticeSession() {}

  interface Callback {
    /** Main thread: one verdict. Never fired after {@link #stop()} or {@link Callback#onFinished}. */
    void onVerdict(Practice.Verdict verdict);

    /** Main thread: the session ran out of time ({@code timeout}) or its root reader ended/failed. */
    void onFinished(boolean timeout, String error);
  }

  private static final Handler MAIN = new Handler(Looper.getMainLooper());
  /**
   * Serializes the root reader start/stop: the pre-start orphan cleanup, the launch and the
   * post-end {@code practice-stop} run one after another, so a stale stop can never kill the
   * {@code practice.pid} of a session that was just started.
   */
  private static final ExecutorService ROOT =
      Executors.newSingleThreadExecutor(
          r -> {
            Thread t = new Thread(r, "PadCtsPracticeRoot");
            t.setDaemon(true);
            return t;
          });

  private static final Object LOCK = new Object();
  private static volatile boolean running;
  private static int generation;
  private static Process proc;
  private static Callback callback;
  private static volatile long deadlineElapsedMs;

  private static final Runnable TIMEOUT =
      new Runnable() {
        @Override
        public void run() {
          int gen;
          synchronized (LOCK) {
            gen = generation;
          }
          end(gen, true, null);
        }
      };

  /** True while a practice session is alive (from start until stop / timeout / reader end). */
  static boolean isRunning() {
    return running;
  }

  /** elapsedRealtime deadline of the running session, or 0 when none is running. */
  static long deadlineElapsedMs() {
    return deadlineElapsedMs;
  }

  /**
   * Starts one practice session. Returns false when a session is already running. The callback
   * is called on the main thread only.
   */
  static boolean start(Context c, Callback cb) {
    final Context app = c.getApplicationContext();
    final int gen;
    synchronized (LOCK) {
      if (running) return false;
      running = true;
      generation++;
      gen = generation;
      callback = cb;
      proc = null;
      deadlineElapsedMs = SystemClock.elapsedRealtime() + Practice.DURATION_MS;
    }
    MAIN.postDelayed(TIMEOUT, Practice.DURATION_MS);
    ROOT.execute(() -> launch(app, gen));
    return true;
  }

  /** User stop or leaving the screen: ends at once and fires no callbacks. */
  static void stop() {
    Process p;
    synchronized (LOCK) {
      if (!running) return;
      running = false;
      generation++;
      p = proc;
      proc = null;
      callback = null;
      deadlineElapsedMs = 0L;
    }
    MAIN.removeCallbacks(TIMEOUT);
    if (p != null) {
      try {
        p.destroyForcibly();
      } catch (Throwable ignored) {
      }
    }
    ROOT.execute(
        () -> {
          try {
            new RootRunner().su(Commands.practiceStopScript(), 5);
          } catch (Throwable ignored) {
          }
        });
  }

  /** Ends one generation exactly once; safe to call from the reader thread, main or ROOT. */
  private static void end(int gen, boolean timedOut, String error) {
    Process p;
    Callback cb;
    synchronized (LOCK) {
      if (gen != generation || !running) return;
      running = false;
      generation++;
      p = proc;
      proc = null;
      cb = callback;
      callback = null;
      deadlineElapsedMs = 0L;
    }
    MAIN.removeCallbacks(TIMEOUT);
    if (p != null) {
      try {
        p.destroyForcibly();
      } catch (Throwable ignored) {
      }
    }
    final String detail = error == null ? null : Diagnostics.clip(error, 200);
    if (cb != null) MAIN.post(() -> cb.onFinished(timedOut, detail));
    ROOT.execute(
        () -> {
          try {
            new RootRunner().su(Commands.practiceStopScript(), 5);
          } catch (Throwable ignored) {
          }
        });
  }

  /** Root thread: clears an orphan practice reader, starts {@code padcts.sh practice}, reads. */
  private static void launch(Context app, int gen) {
    try {
      new RootRunner().su(Commands.practiceStopScript(), 5);
    } catch (Throwable ignored) {
    }
    synchronized (LOCK) {
      if (gen != generation || !running) return;
    }
    final Process p;
    try {
      p = new ProcessBuilder("su", "-c", Commands.practiceScript()).redirectErrorStream(true).start();
    } catch (Throwable failure) {
      String msg = failure.getMessage() == null ? failure.toString() : failure.getMessage();
      end(gen, false, msg);
      return;
    }
    synchronized (LOCK) {
      if (gen != generation || !running) {
        try {
          p.destroyForcibly();
        } catch (Throwable ignored) {
        }
        return;
      }
      proc = p;
    }
    final Set<Integer> launcherUids = new HashSet<>();
    final int user = android.os.Process.myUid() / 100000;
    final int systemUiUid = WatcherService.resolveSystemIds(app, launcherUids);
    // Same freshness / replay / duplicate rules as the watcher's readLoop — only the action
    // differs: a verdict is reported, nothing is called.
    final LogLineMatcher.Gate gate =
        new LogLineMatcher.Gate(System.currentTimeMillis(), LogLineMatcher.MAX_AGE);
    String error = null;
    try (BufferedReader br =
        new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
      String line;
      while (true) {
        synchronized (LOCK) {
          if (gen != generation || !running) break;
        }
        line = br.readLine();
        if (line == null) break;
        long now = System.currentTimeMillis();
        LogLineMatcher.Event e = LogLineMatcher.parse(line, now, systemUiUid, launcherUids, user);
        if (e == null) {
          if (error == null) error = LogLineMatcher.processErrorLine(line);
          continue;
        }
        int g = gate.check(e.kind, e.timeMillis, now);
        final Practice.Verdict verdict = Practice.verdict(e, g);
        MAIN.post(
            () -> {
              synchronized (LOCK) {
                if (gen != generation || !running) return;
                Callback cb = callback;
                if (cb != null) cb.onVerdict(verdict);
              }
            });
      }
    } catch (Throwable ignored) {
    }
    end(gen, false, error);
  }
}
