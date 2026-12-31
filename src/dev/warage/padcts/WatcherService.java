// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts;

import android.app.KeyguardManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;
import android.os.SystemClock;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Optional, OFF-by-default foreground service that watches ColorOS system log lines through
 * {@code su logcat -b system} (no READ_LOGS permission, no ADB re-grant after reboot, no hook).
 *
 * <p>v1.1.1 — bridge rework compared line by line with JngVedere/OPD2515_CST's LogSession:
 *
 * <ul>
 *   <li><b>never gives up</b>: an unexpected drop (ColorOS game-mode/doze kill of logcat, a su
 *       hiccup, a logd reset) schedules a reconnect with {@link WatchPolicy}'s bounded backoff
 *       (1s → 60s, then 60s forever). The v1.1 loop stopped for good after 5 drops, which is why
 *       the Breeno bridge kept ending up off;
 *   <li><b>fast, honest reconnect</b>: state is exposed as off / starting / running /
 *       reconnecting; the notification, the TRIGGERS card and the STATUS row say "재연결 중" with
 *       the attempt number and last reason instead of claiming to run;
 *   <li><b>screen-aware</b>: a drop while the screen is off or locked only leaves a slow 60s
 *       recheck pending (no su while dozing); ACTION_SCREEN_ON / ACTION_USER_PRESENT reconnect at
 *       once, and the log session itself stays open across screen changes;
 *   <li><b>zombie cleanup</b>: every attempt runs watch-stop first (validated by
 *       /proc/&lt;pid&gt;/cmdline) and restarts the resident warm helper, and a watchdog re-checks
 *       the reader thread, the su process and the warm helper while running;
 *   <li><b>boot resume</b>: a watch the user had turned on is resumed when the app is opened after
 *       a reboot once temporary root is available again.
 * </ul>
 *
 * <p>The log is still read with {@code su -c logcat}, so ColorOS's one-time LogcatManager consent
 * popup never appears and READ_LOGS stays out of the manifest. Lines and UIDs are classified in
 * the pure-Java {@link LogLineMatcher}; raw log text is never stored or sent anywhere.
 */
public final class WatcherService extends Service {
  public static final String ACTION_START = "dev.warage.padcts.action.WATCH_START";
  public static final String ACTION_STOP = "dev.warage.padcts.action.WATCH_STOP";
  /** App-local broadcast on every state change so an open screen re-renders honestly. */
  static final String ACTION_STATE_CHANGED = "dev.warage.padcts.action.WATCH_STATE_CHANGED";
  public static final String KEY_WATCH_ON = "watch_on";
  public static final String KEY_LAST_EVENT = "watch_last";
  /** Detail stored next to KEY_LAST_EVENT when the value is EVENT_FINISHED_ERR. */
  public static final String KEY_LAST_EVENT_ARG = "watch_last_arg";
  /**
   * Values stored in KEY_LAST_EVENT for the end of the watcher loop. They are Lang keys rather
   * than translated text so the caption and notification follow the app language.
   */
  private static final String EVENT_FINISHED = "watch_finished";

  private static final String EVENT_FINISHED_ERR = "watch_finished_err";

  private static final String CHANNEL = "padcts_watch";
  private static final int NOTIF_ID = 4701;

  /** Honest watcher state shown by the notification and the UI. */
  public static final int STATE_OFF = 0;
  public static final int STATE_STARTING = 1;
  public static final int STATE_RUNNING = 2;
  public static final int STATE_RECONNECTING = 3;

  /** True from onStartCommand until the service is destroyed or gives up (never on a drop). */
  static volatile boolean running;
  static volatile int state = STATE_OFF;
  /** Consecutive failed sessions (WatchPolicy counter); 0 while healthy. */
  static volatile int attempts;
  /** elapsedRealtime of the next scheduled reconnect, or 0 when none is pending. */
  static volatile long nextRetryAt;
  /** Lang key + argument describing why the last session ended (localized when displayed). */
  static volatile String reasonKey;
  static volatile String reasonArg;

  /**
   * Serializes watcher start, destroy cleanup and orphan cleanup. An old instance's retrying
   * watch-stop must never overlap the start of a new watcher, otherwise a quick stop→start
   * sequence lets the old cleanup kill the freshly started root logcat.
   */
  private static final Object WATCH_STOP_LOCK = new Object();

  /**
   * Bumped on every watcher start and service destroy. Cleanup work is bound to the generation
   * it owns and stops as soon as a newer watcher service takes over the pidfile.
   */
  private static volatile int generation;

  private volatile Process proc;
  private volatile Thread readerThread;
  /** The current session delivered at least one line: the bridge is proven to work. */
  private volatile boolean sawOutput;
  private volatile long attemptStart;
  /** elapsedRealtime when the current session last delivered a line (v1.1.2 stall detection). */
  private volatile long lastOutputAt;
  /** True when the last session ended because the root liveness probe found the watcher dead. */
  private volatile boolean stalled;
  private volatile int lastExitCode = -2;
  /** Generation of the loop that currently owns the session (main-thread finishLoop guard). */
  private volatile int loopGen = -1;
  private int finishedGen = -1;
  private final android.os.Handler main = new android.os.Handler(android.os.Looper.getMainLooper());
  private boolean pending;
  private volatile boolean stopping;
  private volatile String lastError;
  private int systemUiUid = -1;
  private final Set<Integer> launcherUids = new HashSet<>();
  private int user;
  private volatile boolean warmRestarting;
  /** Current silent-stall probe delay (doubles while a quiet watcher keeps answering alive). */
  private volatile long stallProbeDelayMs = WatchPolicy.STALL_PROBE_MS;
  private volatile boolean stallProbing;
  /** elapsedRealtime before which the warm helper is not retried after a failed start. */
  private volatile long warmRetryAt;

  /** Reconnect runnable (main thread): starts a new su session when the screen allows it. */
  private final Runnable reconnect = () -> {
    if (!pending || stopping || !running) return;
    if (!isWanted(this)) {
      // The saved choice is gone (e.g. the user turned the watch off another way): stop cleanly.
      pending = false;
      nextRetryAt = 0;
      running = false;
      state = STATE_OFF;
      notifyState();
      stopSelf();
      return;
    }
    pending = false;
    nextRetryAt = 0;
    if (!screenReady()) {
      // Screen off / locked: do not fork su while dozing. The wake receiver reconnects at once
      // on ACTION_SCREEN_ON / ACTION_USER_PRESENT; this slow recheck covers a missed broadcast.
      scheduleRetry(this, WatchPolicy.SCREEN_OFF_RECHECK_MS);
      // v1.1.3: nextRetryAt moved to the screen-off recheck; tell an open screen so its
      // countdown restarts from the new deadline instead of showing 0s.
      notifyState();
      return;
    }
    state = STATE_STARTING;
    sawOutput = false;
    updateNotification(Lang.t("watch_preparing"));
    notifyState();
    startLoop(++generation);
  };

  /** Wake immediately when the screen turns on or the lock screen is dismissed. */
  private final android.content.BroadcastReceiver wake = new android.content.BroadcastReceiver() {
    @Override public void onReceive(Context c, Intent intent) {
      String action = intent == null ? null : intent.getAction();
      if (!Intent.ACTION_SCREEN_ON.equals(action) && !Intent.ACTION_USER_PRESENT.equals(action)) return;
      if (!pending || stopping || !running) return;
      if (!screenReady()) return;
      main.removeCallbacks(reconnect);
      reconnect.run();
    }
  };

  /**
   * Main-thread watchdog while the service runs: a backstop for a reader thread that stopped
   * without its finally running, and keeps the resident warm helper alive so the fast path does
   * not silently degrade to the cold one-shot plan.
   */
  private final Runnable watchdog = new Runnable() {
    @Override public void run() {
      if (stopping || !running) return;
      main.postDelayed(this, WATCHDOG_MS);
      if (state == STATE_STARTING || state == STATE_RUNNING) {
        Thread t = readerThread;
        Process p = proc;
        if (t != null && !t.isAlive()) {
          finishLoop();
          return;
        }
        if (p != null && !p.isAlive() && state == STATE_RUNNING) {
          // The process exited but the reader has not reported yet: give it one more tick, then
          // finish the session (finishLoop is idempotent per generation).
          if (readerDeadTicks++ >= 2) finishLoop();
        } else {
          readerDeadTicks = 0;
        }
      } else if (state == STATE_RECONNECTING && !pending && !stopping && running) {
        // Safety net: a reconnecting state must always have a pending retry.
        scheduleRetry(WatcherService.this, WatchPolicy.SCREEN_OFF_RECHECK_MS);
        return;
      }
      // v1.1.2: a session can stay "alive" (thread + process) and still be silently stuck — a
      // frozen/SIGSTOPed or zombie logcat never emits EOF or output, so the checks above never
      // fire. After a long silence while the screen is interactive, ask root whether watch.pid
      // still names a live, runnable watcher; a dead one ends the session and reconnects.
      if ((state == STATE_RUNNING || state == STATE_STARTING) && !stallProbing && screenReady()) {
        long silent = SystemClock.elapsedRealtime() - lastOutputAt;
        if (WatchPolicy.stallProbeDue(silent, stallProbeDelayMs)) runStallProbe();
      }
      if (running && (state == STATE_RUNNING || state == STATE_STARTING)
          && !WarmHelper.isAlive() && !warmRestarting
          && WatchPolicy.warmRetryAllowed(SystemClock.elapsedRealtime(), warmRetryAt)) {
        restartWarmHelper();
      }
    }
  };
  private int readerDeadTicks;
  private static final long WATCHDOG_MS = 5000L;

  private static int boot(Context c) {
    return android.provider.Settings.Global.getInt(
        c.getContentResolver(), android.provider.Settings.Global.BOOT_COUNT, -1);
  }

  private static void disable(Context c) {
    c.getSharedPreferences(TriggerRunner.PREFS, MODE_PRIVATE)
        .edit()
        .putBoolean(KEY_WATCH_ON, false)
        .apply();
  }

  public static boolean isWanted(Context c) {
    try {
      SharedPreferences prefs = c.getSharedPreferences(TriggerRunner.PREFS, MODE_PRIVATE);
      return prefs.getBoolean(KEY_WATCH_ON, false) && prefs.getInt("watch_boot", -2) == boot(c);
    } catch (RuntimeException e) {
      // v1.3.8 audit: a wrong-typed or damaged pref reads as "not wanted" instead of throwing from
      // the watcher loop / Activity resume.
      return false;
    }
  }

  public static void start(Context c) {
    Intent i = new Intent(c, WatcherService.class).setAction(ACTION_START);
    if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i);
    else c.startService(i);
  }

  public static void stop(Context c) {
    disable(c);
    c.stopService(new Intent(c, WatcherService.class));
  }

  // ---------------------------------------------------------------- practice pause (v1.2.9)

  /**
   * v1.2.9 practice: asks the running watcher to stop for a read-only verdict practice session
   * WITHOUT clearing the user's ON choice ({@code watch_on} stays true and {@code watch_boot}
   * stays this boot), so {@link #resumeAfterPractice} starts it again right after. Returns true
   * when a watcher service was alive (starting, running or reconnecting) and was asked to stop.
   * The caller waits until {@link #running} is false before opening the practice reader so no
   * real trigger fires during practice.
   */
  static boolean pauseForPractice(Context c) {
    boolean active = running || state != STATE_OFF;
    if (active) {
      try {
        c.stopService(new Intent(c, WatcherService.class));
      } catch (RuntimeException ignored) {
      }
    }
    return active;
  }

  /**
   * v1.2.9 practice: starts the watcher again after a practice session when it was paused for
   * practice and the user's ON choice is still in force (and the root logcat was not simply
   * replaced by a newer start in the meantime).
   */
  static void resumeAfterPractice(Context c, boolean paused) {
    if (!paused || running || !isWanted(c)) return;
    try {
      start(c);
    } catch (RuntimeException ignored) {
    }
  }

  // ---------------------------------------------------------------- honest state for the UI

  /** True while the service is alive but the bridge dropped and a reconnect is scheduled/running. */
  public static boolean reconnecting() {
    return state == STATE_RECONNECTING;
  }

  public static int attemptCount() {
    return attempts;
  }

  /** Seconds until the pending reconnect, rounded up (0 when none is pending). */
  public static long nextRetryInSeconds() {
    long at = nextRetryAt;
    if (at <= 0) return 0L;
    long left = at - SystemClock.elapsedRealtime();
    return left <= 0 ? 0L : (left + 999L) / 1000L;
  }

  /** Localized reason the last session ended, or "" when nothing was recorded. */
  public static String reasonText(Context c) {
    String key = reasonKey;
    if (key == null || key.isEmpty()) return "";
    String arg = reasonArg == null ? "" : reasonArg;
    return arg.isEmpty() ? Lang.t(key) : Lang.f(key, arg);
  }

  /**
   * After a reboot the user's "watch on" choice survives, but temporary root is gone until
   * Shark-en is run again. Once the app reads a status with working root and Google, the saved
   * choice is resumed for the current boot (OPD2515_CST restores its log session the same way).
   */
  public static boolean resumeAfterBootIfWanted(Context c, StatusParser.Status st) {
    if (st == null || !st.rootOk || !st.googleUsable()) return false;
    SharedPreferences prefs = c.getSharedPreferences(TriggerRunner.PREFS, MODE_PRIVATE);
    boolean wanted;
    int watchBoot;
    try {
      // v1.3.8 audit: type-safe reads — a damaged watch_on / watch_boot pref must not crash the
      // status handler that offers to resume watching after a reboot.
      wanted = prefs.getBoolean(KEY_WATCH_ON, false);
      watchBoot = prefs.getInt("watch_boot", -2);
    } catch (RuntimeException e) {
      return false;
    }
    if (!wanted || watchBoot == boot(c) || running) return false;
    prefs.edit().putInt("watch_boot", boot(c)).apply();
    try {
      start(c);
    } catch (RuntimeException e) {
      return false;
    }
    return true;
  }

  private static boolean screenReady(Context c) {
    PowerManager power = c.getSystemService(PowerManager.class);
    KeyguardManager keyguard = c.getSystemService(KeyguardManager.class);
    boolean interactive = power == null || power.isInteractive();
    boolean locked = keyguard != null && keyguard.isKeyguardLocked();
    return WatchPolicy.mayAttemptNow(interactive, locked);
  }

  private boolean screenReady() {
    return screenReady(this);
  }

  private void scheduleRetry(Context c, long delayMs) {
    pending = true;
    nextRetryAt = SystemClock.elapsedRealtime() + delayMs;
    main.removeCallbacks(reconnect);
    main.postDelayed(reconnect, delayMs);
    updateNotification(reconnectingText(c));
  }

  private static String reconnectingText(Context c) {
    return Lang.f("watch_notif_reconnecting", attempts);
  }

  private void notifyState() {
    try {
      sendBroadcast(new Intent(ACTION_STATE_CHANGED).setPackage(getPackageName()));
    } catch (RuntimeException ignored) {
    }
  }

  @Override
  public void onCreate() {
    super.onCreate();
    Languages.apply(this);
    ensureChannel(this);
    android.content.IntentFilter filter = new android.content.IntentFilter();
    filter.addAction(Intent.ACTION_SCREEN_ON);
    filter.addAction(Intent.ACTION_USER_PRESENT);
    if (Build.VERSION.SDK_INT >= 33) registerReceiver(wake, filter, Context.RECEIVER_NOT_EXPORTED);
    else registerReceiver(wake, filter);
  }

  /**
   * Creates the notification channel, or refreshes its name/description when it already exists.
   * Re-posting the same channel id only updates name and description on Android (importance and
   * other user-controlled settings stay untouched), which the platform documents for locale
   * changes — so the channel shown in system settings follows the app's selected language too.
   */
  private static void ensureChannel(Context c) {
    NotificationManager nm = c.getSystemService(NotificationManager.class);
    if (nm == null) return;
    NotificationChannel ch =
        new NotificationChannel(
            CHANNEL, Lang.t("watch_channel_name"), NotificationManager.IMPORTANCE_LOW);
    ch.setDescription(Lang.t("watch_channel_desc"));
    ch.setShowBadge(false);
    nm.createNotificationChannel(ch);
  }

  /**
   * Re-posts the standing notification (and the channel name/description) in the current language.
   * Called from the LANGUAGE card: the running service does not otherwise rebuild its notification
   * until the next watcher event. No-op while the watcher is not running.
   */
  static void refreshNotification(Context c) {
    if (!running) return;
    Languages.apply(c);
    ensureChannel(c);
    NotificationManager nm = c.getSystemService(NotificationManager.class);
    if (nm == null) return;
    nm.notify(NOTIF_ID, buildNotification(c, idleNotificationBody(c)));
  }

  @Override
  public int onStartCommand(Intent intent, int flags, int startId) {
    String action = intent == null ? ACTION_START : intent.getAction();
    if (ACTION_STOP.equals(action) || (intent == null && !isWanted(this))) {
      disable(this);
      stopping = true;
      stopSelf();
      return START_NOT_STICKY;
    }
    startForegroundCompat(Lang.t("watch_preparing"));
    if (!running) {
      running = true;
      state = STATE_STARTING;
      attempts = 0;
      nextRetryAt = 0;
      reasonKey = null;
      reasonArg = null;
      pending = false;
      final int gen = ++generation;
      getSharedPreferences(TriggerRunner.PREFS, MODE_PRIVATE)
          .edit()
          .putInt("watch_boot", boot(this))
          .putBoolean(KEY_WATCH_ON, true)
          .apply();
      main.removeCallbacks(watchdog);
      main.postDelayed(watchdog, WATCHDOG_MS);
      notifyState();
      startLoop(gen);
    } else {
      // Already running: restore the last-event notification text instead of leaving it on the
      // "준비 중…" text that startForegroundCompat() just posted (or the reconnect text).
      if (state == STATE_RECONNECTING) updateNotification(reconnectingText(this));
      else updateNotification(null);
    }
    return START_STICKY;
  }

  @Override
  public IBinder onBind(Intent intent) {
    return null;
  }

  private void startForegroundCompat(String text) {
    Notification n = buildNotification(this, text);
    if (Build.VERSION.SDK_INT >= 34) {
      startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
    } else {
      startForeground(NOTIF_ID, n);
    }
  }

  private void startLoop(final int gen) {
    attemptStart = SystemClock.elapsedRealtime();
    lastOutputAt = attemptStart;
    loopGen = gen;
    stopping = false;
    lastError = null;
    lastExitCode = -2;
    sawOutput = false;
    stalled = false;
    stallProbing = false;
    stallProbeDelayMs = WatchPolicy.STALL_PROBE_MS;
    readerDeadTicks = 0;
    Thread t =
        new Thread(
            () -> {
              try {
                resolveIds();
                RootRunner root = new RootRunner();
                synchronized (WATCH_STOP_LOCK) {
                  if (stopping || gen != generation) return;
                  root.su(Commands.watchStopScript(), 5); // clear a stale watcher (and its warm helper)
                  if (stopping || gen != generation) return; // destroyed while the pre-flight su ran
                  // Warm the resident helper together with the watcher so the first detected
                  // gesture is one pipe line to a bound voice-interaction service instead of a
                  // cold su + app_process start. Best effort: a failed start just leaves every
                  // trigger on the original one-shot plan.
                  try {
                    new CtsRepository(getApplicationContext()).deployIfNeeded();
                  } catch (Throwable ignored) {
                  }
                  if (stopping || gen != generation) return;
                  boolean warmOk = WarmHelper.start(WarmHelper.START_PING_TIMEOUT_MS);
                  if (!warmOk) {
                    // v1.1.2: a warm helper that cannot start is retried only after WARM_RETRY_MS
                    // by the watchdog, not every 5s (which forked su + app_process in a loop).
                    warmRetryAt = SystemClock.elapsedRealtime() + WatchPolicy.WARM_RETRY_MS;
                  } else {
                    warmRetryAt = 0;
                  }
                  if (stopping || gen != generation) {
                    // Stopped or superseded while the warm helper was starting: do not leave it
                    // behind for a generation that no longer owns the watcher slot.
                    WarmHelper.stop();
                    return;
                  }
                  try {
                    proc =
                        new ProcessBuilder("su", "-c", Commands.watchScript())
                            .redirectErrorStream(true)
                            .start();
                  } catch (IOException e) {
                    lastError = Lang.f("watch_err_su", e.getMessage());
                    return;
                  }
                }
                if (stopping) {
                  // The service was destroyed right after this watcher started: kill it instead of
                  // leaving an orphan root logcat behind. The destroy cleanup thread owns the kill
                  // (this generation is already stale), this only stops the local process handle.
                  final Process started = proc;
                  proc = null;
                  try {
                    if (started != null) started.destroyForcibly();
                  } catch (Throwable ignored) {
                  }
                  stopWatcherProcessWithRetry(gen);
                  return;
                }
                // A logcat still alive after the settle window is the running bridge. When it
                // exits earlier the read loop's finally reports the drop instead.
                main.postDelayed(() -> markRunning(gen), WatchPolicy.START_SETTLE_MS);
                readLoop(gen);
              } catch (Throwable failure) {
                // A crash in this thread must never leave running=true with a dead reader:
                // onStartCommand would then ignore every later start until the process dies.
                if (!stopping) {
                  String msg = failure.getMessage() == null ? failure.toString() : failure.getMessage();
                  lastError = Lang.f("watch_err_process", msg);
                }
              } finally {
                // Report the stop once (finishLoop is a no-op after onDestroy, and a newer watcher
                // generation owns the slot when generation moved on).
                main.post(() -> {
                  if (!stopping && gen == generation && isWanted(this)) finishLoop();
                });
              }
            },
            "PadCtsWatch");
    t.setDaemon(true);
    readerThread = t;
    t.start();
  }

  /** STARTING → RUNNING once the su/logcat process is still alive after the settle window. */
  private void markRunning(int gen) {
    if (stopping || gen != generation || state != STATE_STARTING) return;
    Process p = proc;
    if (p == null || !p.isAlive()) return;
    state = STATE_RUNNING;
    lastExitCode = -2;
    updateNotification(null);
    notifyState();
  }

  private void readLoop(int gen) {
    final Process p = proc;
    if (p == null) return;
    long started = System.currentTimeMillis();
    LogLineMatcher.Gate gate = new LogLineMatcher.Gate(started, LogLineMatcher.MAX_AGE);
    int code = -2;
    try (BufferedReader br =
        new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
      String line;
      while (!stopping && (line = br.readLine()) != null) {
        long now = System.currentTimeMillis();
        lastOutputAt = SystemClock.elapsedRealtime();
        // v1.1.2: only a line that really arrived from the live stream proves the bridge. The
        // historical line replayed by -T 1 at session start has the old timestamp and is not
        // proof: counting it made every instant drop look "healthy" and held the backoff at 1s.
        if (!sawOutput
            && WatchPolicy.outputProvesLive(LogLineMatcher.lineTimeMillis(line, now), now)) {
          sawOutput = true;
          stallProbeDelayMs = WatchPolicy.STALL_PROBE_MS;
          main.post(() -> markRunning(gen));
        }
        LogLineMatcher.Event e =
            LogLineMatcher.parse(line, now, systemUiUid, launcherUids, user);
        if (e == null) {
          notePotentialError(line);
          continue;
        }
        if (gate.check(e.kind, e.timeMillis, now) != LogLineMatcher.ACCEPT) continue;
        handleEvent(e);
      }
      try {
        code = p.exitValue();
      } catch (IllegalThreadStateException stillRunning) {
        code = -1;
      }
    } catch (IOException ignored) {
    }
    lastExitCode = code;
  }

  private void notePotentialError(String line) {
    if (lastError != null) return;
    lastError = LogLineMatcher.processErrorLine(line);
  }

  private void handleEvent(LogLineMatcher.Event e) {
    if (e.kind == LogLineMatcher.BAR || e.kind == LogLineMatcher.HOME) {
      // Store the Lang key, not the translated text: the notification and the TRIGGERS caption
      // resolve it in whatever language is active, so switching the app language also switches
      // the "last event" line. (A value saved by an older build is plain text, which Lang.t returns
      // unchanged because it is not a key.)
      noteEvent(e.kind == LogLineMatcher.BAR ? "watch_event_bar" : "watch_event_home");
      TriggerRunner.trigger(
          this,
          TriggerPlan.KIND_CTS,
          Lang.t("source_watch"),
          outcome -> updateNotification(TriggerRunner.toastText(TriggerPlan.KIND_CTS, outcome)));
    } else if (e.kind == LogLineMatcher.POWER) {
      noteEvent("watch_event_power");
      TriggerRunner.trigger(
          this,
          TriggerPlan.KIND_GEMINI,
          Lang.t("source_watch"),
          outcome -> updateNotification(TriggerRunner.toastText(TriggerPlan.KIND_GEMINI, outcome)));
    } else if (e.kind == LogLineMatcher.GOOGLE_DIED) {
      noteEvent("watch_event_google_died");
      updateNotification(null);
    }
  }

  private void noteEvent(String key) {
    getSharedPreferences(TriggerRunner.PREFS, MODE_PRIVATE)
        .edit()
        .putString(KEY_LAST_EVENT, key)
        .remove(KEY_LAST_EVENT_ARG)
        .apply();
  }

  /**
   * The recorded last event resolved in the active language, or null when nothing was recorded yet.
   * New builds store a Lang key in {@link #KEY_LAST_EVENT} (plus {@link #KEY_LAST_EVENT_ARG} for
   * the finish-error detail); plain text saved by older builds passes through Lang.t unchanged.
   */
  static String lastEventText(Context c) {
    SharedPreferences p = c.getSharedPreferences(TriggerRunner.PREFS, Context.MODE_PRIVATE);
    // v2.0.0 audit: type-safe reads — the TRIGGERS card renders this on every draw and the
    // standing notification resolves it after each trigger, so a wrong-typed or damaged
    // watch_last / watch_last_arg value must read as "no event" instead of throwing
    // ClassCastException on the main thread (same rule as isWanted / resumeAfterBootIfWanted).
    String key = safePrefString(p, KEY_LAST_EVENT, null);
    if (key == null) return null;
    if (EVENT_FINISHED_ERR.equals(key)) {
      String arg = safePrefString(p, KEY_LAST_EVENT_ARG, "");
      return Lang.f("watch_finished_err", arg == null ? "" : arg);
    }
    return Lang.t(key);
  }

  /**
   * v2.0.0 audit: guarded, type-safe string read — one getAll() snapshot inside try/catch with an
   * instanceof check, so a damaged prefs file or a value of another type returns {@code def}.
   */
  private static String safePrefString(SharedPreferences p, String key, String def) {
    try {
      Object v = p.getAll().get(key);
      return v instanceof String ? (String) v : def;
    } catch (RuntimeException e) {
      return def;
    }
  }

  /** Body for the idle / last-event state, localized at display time. */
  private static String idleNotificationBody(Context c) {
    String last = lastEventText(c);
    return last == null || last.isEmpty()
        ? Lang.t("watch_notif_idle")
        : Lang.f("watch_notif_last", last);
  }

  private void updateNotification(String text) {
    if (stopping) return;
    String body =
        (text != null && !text.trim().isEmpty()) ? text : idleNotificationBody(this);
    NotificationManager nm = getSystemService(NotificationManager.class);
    if (nm != null) nm.notify(NOTIF_ID, buildNotification(this, body));
  }

  private static Notification buildNotification(Context c, String text) {
    Intent open = new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    PendingIntent content =
        PendingIntent.getActivity(
            c, 1, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    Intent stop = new Intent(c, WatcherService.class).setAction(ACTION_STOP);
    PendingIntent stopPi =
        PendingIntent.getService(
            c, 2, stop, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    String t = text == null ? "" : text;
    if (t.length() > 110) t = t.substring(0, 110) + "…";
    return new Notification.Builder(c, CHANNEL)
        .setSmallIcon(R.drawable.ic_stat_padcts)
        .setContentTitle(Lang.t("watch_notif_title"))
        .setContentText(t)
        .setStyle(new Notification.BigTextStyle().bigText(t))
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setCategory(Notification.CATEGORY_SERVICE)
        .setContentIntent(content)
        .addAction(new Notification.Action.Builder(null, Lang.t("watch_notif_stop"), stopPi).build())
        .build();
  }

  private void resolveIds() {
    user = android.os.Process.myUid() / 100000;
    launcherUids.clear();
    systemUiUid = resolveSystemIds(this, launcherUids);
  }

  /**
   * v1.2.9: shared with {@link PracticeSession} — fills {@code launcherUids} (system launcher /
   * home UIDs above the system UID) and returns the com.android.systemui UID, or -1.
   */
  static int resolveSystemIds(Context c, Set<Integer> launcherUids) {
    int systemUi = -1;
    PackageManager pm = c.getPackageManager();
    try {
      systemUi = pm.getApplicationInfo("com.android.systemui", 0).uid;
    } catch (PackageManager.NameNotFoundException | RuntimeException ignored) {
    }
    addSystemLauncherUids(pm, new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), launcherUids);
    addSystemLauncherUids(pm, new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), launcherUids);
    return systemUi;
  }

  private static void addSystemLauncherUids(
      PackageManager pm, Intent intent, Set<Integer> launcherUids) {
    try {
      List<ResolveInfo> list = pm.queryIntentActivities(intent, 0);
      for (ResolveInfo ri : list) {
        ApplicationInfo ai = ri.activityInfo == null ? null : ri.activityInfo.applicationInfo;
        if (ai == null) continue;
        boolean system = (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
        if (system && ai.uid > LogLineMatcher.SYSTEM_UID) launcherUids.add(ai.uid);
      }
    } catch (RuntimeException ignored) {
    }
  }

  /**
   * Kills the root-side watcher recorded in watch.pid, retrying briefly so a watcher shell that
   * was just started has time to write its pidfile. Called whenever the service is destroyed so
   * no orphan root logcat can survive and keep reporting watcher=running.
   *
   * <p>The retries belong to {@code gen}: as soon as a newer watcher service starts
   * (running=true or a newer generation), the loop stops. Without this, a stop→start sequence
   * within a couple of seconds let the old instance's retrying watch-stop kill the watcher that
   * the new instance had just started.
   */
  private static void stopWatcherProcessWithRetry(int gen) {
    for (int attempt = 0; attempt < 5; attempt++) {
      try {
        Thread.sleep(200);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        return;
      }
      if (running || gen != generation) return;
      if (stopWatcherIfOwner(gen)) return;
    }
  }

  /** Runs watch-stop under the shared lock, only while {@code gen} still owns the watcher slot. */
  private static boolean stopWatcherIfOwner(int gen) {
    synchronized (WATCH_STOP_LOCK) {
      if (running || gen != generation) return false;
      RootRunner.Result r;
      try {
        r = new RootRunner().su(Commands.watchStopScript(), 5);
      } catch (Throwable ignored) {
        return false;
      }
      // Only the watch-stopped line says whether a watcher existed: watch-stop always appends a
      // "warm-stopped pid=…" line, whose pid=none must not look like "nothing was stopped".
      return Commands.watchStopKilledWatcher(r == null ? "" : r.combined());
    }
  }

  /**
   * Runs a root watch-stop for an orphaned pidfile only while no watcher service is alive in this
   * process. Serialized with startLoop()/onDestroy() so an orphan cleanup can never kill a watcher
   * that a new onStartCommand just started. Returns true when the stop action ran.
   */
  static boolean stopOrphanIfIdle(Runnable stopAction) {
    synchronized (WATCH_STOP_LOCK) {
      if (running) return false;
      stopAction.run();
      return true;
    }
  }

  /**
   * Session end (main thread). Adopts OPD2515_CST's reconnect loop: a drop is never final while
   * the user still wants the watcher — the failure counter only shapes the backoff (1s → 60s,
   * reset after a healthy session) and the honest "재연결 중" state shown to the user.
   */
  private void finishLoop() {
    if (stopping) return;
    final int gen = loopGen;
    if (gen < 0 || gen != generation) return;
    if (finishedGen == gen) return;
    finishedGen = gen;
    Process old = proc;
    proc = null;
    if (old != null && old.isAlive()) old.destroyForcibly();
    WarmHelper.stop();
    warmRetryAt = 0;
    stallProbing = false;
    long ran = SystemClock.elapsedRealtime() - attemptStart;
    boolean healthy = WatchPolicy.healthy(ran, sawOutput);
    String err = lastError;
    // v1.1.2: a stall-probe failure is its own reason (the session was silent, not EOF/exit).
    final boolean wasStalled = stalled;
    if (!WatchPolicy.shouldRetry(isWanted(this), stopping)) {
      // Nothing left to keep alive (the user's choice is gone): stop for good and record why.
      running = false;
      state = STATE_OFF;
      pending = false;
      nextRetryAt = 0;
      main.removeCallbacks(reconnect);
      main.removeCallbacks(watchdog);
      notifyState();
      SharedPreferences.Editor ed =
          getSharedPreferences(TriggerRunner.PREFS, MODE_PRIVATE)
              .edit()
              .putBoolean(KEY_WATCH_ON, false);
      if (err == null) {
        ed.putString(KEY_LAST_EVENT, EVENT_FINISHED).remove(KEY_LAST_EVENT_ARG);
      } else {
        ed.putString(KEY_LAST_EVENT, EVENT_FINISHED_ERR).putString(KEY_LAST_EVENT_ARG, err);
      }
      ed.apply();
      stopSelf();
      return;
    }
    attempts = WatchPolicy.nextFailureCount(attempts, healthy);
    if (wasStalled) {
      reasonKey = "watch_reason_stalled";
      reasonArg = "";
    } else if (err != null && !err.isEmpty()) {
      reasonKey = "watch_reason_error";
      reasonArg = err;
    } else if (lastExitCode >= 0) {
      reasonKey = "watch_reason_exit";
      reasonArg = String.valueOf(lastExitCode);
    } else {
      reasonKey = "watch_reason_eof";
      reasonArg = "";
    }
    state = STATE_RECONNECTING;
    boolean interactive;
    boolean locked;
    try {
      PowerManager power = getSystemService(PowerManager.class);
      KeyguardManager keyguard = getSystemService(KeyguardManager.class);
      interactive = power == null || power.isInteractive();
      locked = keyguard != null && keyguard.isKeyguardLocked();
    } catch (RuntimeException e) {
      interactive = true;
      locked = false;
    }
    long delay = WatchPolicy.retryDelayMs(attempts, interactive, locked);
    scheduleRetry(this, delay);
    notifyState();
  }

  /**
   * Runs the root liveness probe off the main thread (v1.1.2). When the probe says watch.pid no
   * longer names a live, runnable watcher (dead, zombie or stopped/frozen), the silent session is
   * ended through the normal finishLoop() reconnect path; a healthy quiet watcher just doubles
   * the next probe delay.
   */
  private void runStallProbe() {
    stallProbing = true;
    final int gen = loopGen;
    Thread t =
        new Thread(
            () -> {
              boolean alive = false;
              try {
                RootRunner.Result r = new RootRunner().su(Commands.watchAliveScript(), 8);
                alive = Commands.watchAlive(r == null ? "" : r.stdout);
              } catch (Throwable ignored) {
              }
              final boolean ok = alive;
              main.post(
                  () -> {
                    stallProbing = false;
                    if (stopping || !running) return;
                    // The session may have ended and a newer one started while this probe ran:
                    // its answer belongs to the old pid and must never end the new session.
                    if (gen != loopGen) return;
                    if (state != STATE_RUNNING && state != STATE_STARTING) return;
                    if (ok) {
                      stallProbeDelayMs = WatchPolicy.nextStallProbeDelayMs(stallProbeDelayMs, true);
                    } else {
                      stalled = true;
                      finishLoop();
                    }
                  });
            },
            "PadCtsWatchProbe");
    t.setDaemon(true);
    t.start();
  }

  /** Keeps the resident warm helper alive while the watcher runs (watchdog helper thread). */
  private void restartWarmHelper() {
    warmRestarting = true;
    Thread t =
        new Thread(
            () -> {
              boolean ok = false;
              try {
                ok = WarmHelper.start(WarmHelper.START_PING_TIMEOUT_MS);
              } catch (Throwable ignored) {
              } finally {
                // v1.1.2: back off after a failed start instead of retrying every watchdog tick.
                warmRetryAt =
                    ok ? 0L : SystemClock.elapsedRealtime() + WatchPolicy.WARM_RETRY_MS;
                warmRestarting = false;
              }
            },
            "PadCtsWarmCheck");
    t.setDaemon(true);
    t.start();
  }

  @Override
  public void onDestroy() {
    stopping = true;
    running = false;
    state = STATE_OFF;
    pending = false;
    nextRetryAt = 0;
    final int gen = ++generation;
    final Process p = proc;
    proc = null;
    // The watcher owns the resident warm helper: closing its pipe makes the daemon exit on stdin
    // EOF immediately (no orphan), and the root-side watch-stop below kills warm.pid as a
    // backstop only while this generation still owns the slot.
    WarmHelper.stop();
    main.removeCallbacks(reconnect);
    main.removeCallbacks(watchdog);
    unregisterReceiver(wake);
    notifyState();
    Thread cleanup =
        new Thread(
            () -> {
              try {
                stopWatcherProcessWithRetry(gen);
              } catch (Throwable ignored) {
              }
              if (p != null) p.destroyForcibly();
            },
            "PadCtsWatchStop");
    cleanup.setDaemon(true);
    cleanup.start();
    if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE);
    else stopForeground(true);
    super.onDestroy();
  }
}
