// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts;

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
 * <p>When Breeno is disabled, a bottom gesture-bar long press leaves a failed Breeno service start
 * line that SystemUI writes; a three-button home long press leaves the same line from UID 1000;
 * the power button long press leaves KEYLOG lines. Accepted events run the same su trigger plan
 * as the tiles. Lines and UIDs are classified in the pure-Java {@link LogLineMatcher}; raw log
 * text is never stored or sent anywhere.
 */
public final class WatcherService extends Service {
  public static final String ACTION_START = "dev.warage.padcts.action.WATCH_START";
  public static final String ACTION_STOP = "dev.warage.padcts.action.WATCH_STOP";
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

  static volatile boolean running;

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
  private final android.os.Handler main = new android.os.Handler(android.os.Looper.getMainLooper());
  private int failures;
  private boolean pending;
  private long attemptStart;
  private final Runnable reconnect = () -> {
    if (!pending || this.stopping || !running || !isWanted(this)) return;
    pending = false;
    startLoop(++generation);
  };
  private final android.content.BroadcastReceiver wake = new android.content.BroadcastReceiver() {
    @Override public void onReceive(Context c, Intent intent) {
      if (Intent.ACTION_SCREEN_ON.equals(intent.getAction()) && pending) {
        main.removeCallbacks(reconnect);
        reconnect.run();
      }
    }
  };

  private static int boot(Context c) {
    return android.provider.Settings.Global.getInt(c.getContentResolver(),
        android.provider.Settings.Global.BOOT_COUNT, -1);
  }

  private static void disable(Context c) {
    c.getSharedPreferences(TriggerRunner.PREFS, MODE_PRIVATE).edit()
        .putBoolean(KEY_WATCH_ON, false).apply();
  }
  private volatile boolean stopping;
  private volatile String lastError;
  private int systemUiUid = -1;
  private final Set<Integer> launcherUids = new HashSet<>();
  private int user;

  public static boolean isWanted(Context c) {
    SharedPreferences prefs = c.getSharedPreferences(TriggerRunner.PREFS, MODE_PRIVATE);
    return prefs.getBoolean(KEY_WATCH_ON, false) && prefs.getInt("watch_boot", -2) == boot(c);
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

  @Override
  public void onCreate() {
    super.onCreate();
    Languages.apply(this);
    ensureChannel(this);
    android.content.IntentFilter filter = new android.content.IntentFilter(Intent.ACTION_SCREEN_ON);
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
      final int gen = ++generation;
      getSharedPreferences(TriggerRunner.PREFS, MODE_PRIVATE)
          .edit()
          .putInt("watch_boot", boot(this))
          .putBoolean(KEY_WATCH_ON, true)
          .apply();
      startLoop(gen);
    } else {
      // Already running: restore the last-event notification text instead of leaving it on the
      // "준비 중…" text that startForegroundCompat() just posted.
      updateNotification(null);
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
    attemptStart = android.os.SystemClock.elapsedRealtime();
    stopping = false;
    lastError = null;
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
                  WarmHelper.start(WarmHelper.START_PING_TIMEOUT_MS);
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
                readLoop();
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

    t.start();
  }

  private void readLoop() {
    final Process p = proc;
    if (p == null) return;
    long started = System.currentTimeMillis();
    LogLineMatcher.Gate gate = new LogLineMatcher.Gate(started, LogLineMatcher.MAX_AGE);
    try (BufferedReader br =
        new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
      String line;
      while (!stopping && (line = br.readLine()) != null) {
        long now = System.currentTimeMillis();
        LogLineMatcher.Event e =
            LogLineMatcher.parse(line, now, systemUiUid, launcherUids, user);
        if (e == null) {
          notePotentialError(line);
          continue;
        }
        if (gate.check(e.kind, e.timeMillis, now) != LogLineMatcher.ACCEPT) continue;
        handleEvent(e);
      }
    } catch (IOException ignored) {
    }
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
    String key = p.getString(KEY_LAST_EVENT, null);
    if (key == null) return null;
    if (EVENT_FINISHED_ERR.equals(key)) {
      String arg = p.getString(KEY_LAST_EVENT_ARG, "");
      return Lang.f("watch_finished_err", arg == null ? "" : arg);
    }
    return Lang.t(key);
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
    systemUiUid = -1;
    launcherUids.clear();
    PackageManager pm = getPackageManager();
    try {
      systemUiUid = pm.getApplicationInfo("com.android.systemui", 0).uid;
    } catch (PackageManager.NameNotFoundException | RuntimeException ignored) {
    }
    addLauncherUids(pm, new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER));
    addLauncherUids(pm, new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME));
  }

  private void addLauncherUids(PackageManager pm, Intent intent) {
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

  private void finishLoop() {
    if (stopping) return;
    Process old = proc;
    proc = null;
    if (old != null && old.isAlive()) old.destroyForcibly();
    WarmHelper.stop();
    if (android.os.SystemClock.elapsedRealtime() - attemptStart >= 60000L) failures = 0;
    // Avoid repeated authorization prompts if temporary root has gone away.
    if ((lastError == null || lastError.startsWith("logcat:")) && failures < 5) {
      pending = true;
      updateNotification(Lang.t("watch_preparing"));
      main.postDelayed(reconnect, 1000L << failures++);
      return;
    }
    running = false;
    String err = lastError;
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
  }

  @Override
  public void onDestroy() {
    stopping = true;
    running = false;
    final int gen = ++generation;
    final Process p = proc;
    proc = null;
    // The watcher owns the resident warm helper: closing its pipe makes the daemon exit on stdin
    // EOF immediately (no orphan), and the root-side watch-stop below kills warm.pid as a
    // backstop only while this generation still owns the slot.
    WarmHelper.stop();
    main.removeCallbacks(reconnect);
    unregisterReceiver(wake);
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
