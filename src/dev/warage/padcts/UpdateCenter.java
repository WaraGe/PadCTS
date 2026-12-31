// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts;

import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import java.io.File;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Android glue for the in-app updater (v1.0.0): SharedPreferences state, the background check
 * and download (delegated to the pure-Java {@link AppUpdater}), writing the verified APK into
 * {@code cache/updates/}, and opening the system install screen through {@link UpdateProvider}.
 *
 * <p>Release checks ({@code CHECK_NET}) and downloads ({@code NET}) each run on their own single
 * background thread (v1.1.7: separate queues, so a check never waits behind a download); every
 * callback is posted back
 * to the main thread.
 */
final class UpdateCenter {
  private UpdateCenter() {}

  static final String PREFS = "update";
  static final String KEY_LAST_CHECK = "last_check_ms";
  static final String KEY_LATEST_VERSION = "latest_version";
  static final String KEY_LATEST_NAME = "latest_name";
  static final String KEY_LATEST_BODY = "latest_body";
  static final String KEY_LATEST_URL = "latest_html_url";
  /** v1.3.0: byte size of the release's APK asset from the last successful check (0 when unknown). */
  static final String KEY_LATEST_SIZE = "latest_apk_size";
  static final String KEY_AVAILABLE = "available";
  static final String KEY_LAST_ERROR = "last_error";
  /** Whether the last check succeeded: a failed check retries after FAILED_RETRY_MS, not a day. */
  static final String KEY_LAST_OK = "last_ok";
  /** [나중에] snoozes the automatic prompt for the same version for SNOOZE_MS (not forever). */
  static final String KEY_SNOOZE_VERSION = "snooze_version";
  static final String KEY_SNOOZE_UNTIL = "snooze_until_ms";
  static final String KEY_PENDING_APK = "pending_apk";
  static final String KEY_PENDING_SHA = "pending_sha";
  /** v1.3.7: last check results (UpdateHistory JSON, up to five since v1.3.9) — success/failure, time, reason code. */
  static final String KEY_CHECK_HISTORY = "check_history";
  /** True while the user is in the "Install unknown apps" settings screen for the pending APK. */
  static final String KEY_WAIT_INSTALL = "waiting_install_permission";
  /** v1.3.13: the last download outcome (time, result code, file, cleaned reason) for the report. */
  static final String KEY_LAST_DL_AT = "last_download_at";
  static final String KEY_LAST_DL_RESULT = "last_download_result";
  static final String KEY_LAST_DL_FILE = "last_download_file";
  static final String KEY_LAST_DL_DETAIL = "last_download_detail";
  /** v1.3.14: the recent three download outcomes (DownloadHistory JSON, newest first). */
  static final String KEY_DOWNLOAD_HISTORY = "download_history";

  /** Result of comparing the installed app's signer with a downloaded APK (v1.1.1). */
  static final int SIGNER_UNKNOWN = AppUpdater.SIGNER_UNKNOWN;
  static final int SIGNER_MATCH = AppUpdater.SIGNER_MATCH;
  static final int SIGNER_MISMATCH = AppUpdater.SIGNER_MISMATCH;

  private static final ExecutorService NET = Executors.newSingleThreadExecutor();
  /**
   * v1.1.7: release checks get their own single thread. Checks and downloads used to share
   * {@link #NET}, so a release check submitted while a download was queued/running waited behind
   * the whole APK transfer (and vice versa).
   */
  private static final ExecutorService CHECK_NET = Executors.newSingleThreadExecutor();
  private static final Handler MAIN = new Handler(Looper.getMainLooper());

  /**
   * v1.1.5/v1.1.7: one download at a time can be in flight. A screen recreated while it runs (system
   * recreation, "don't keep activities" in the background, low-memory recreate) takes the
   * completion callback over with {@link #adoptDownload}, so the finished pending APK shows on
   * the recreated screen right away instead of waiting for its next manual refresh. The slot
   * stays adoptable until the result is delivered on the main thread (SingleFlight DELIVERING),
   * so an adoption in the window between the end of the background work and that delivery is no
   * longer lost to the destroyed activity's callback.
   */
  private static final SingleFlight<DownloadCallback> DOWNLOAD = new SingleFlight<>();
  /**
   * v1.3.12: the worker thread running the in-flight update download; [다운로드 취소] interrupts it.
   * v1.3.16 audit (PayCal v0.6.0 · SmoothOS v0.5.4 parity): an old worker clears this reference
   * only when it is still its own thread ({@code downloadWorker == Thread.currentThread()}).
   */
  private static volatile Thread downloadWorker;
  /**
   * v1.3.16 audit (PadRemote v0.1.32 parity): serialises [다운로드 취소] against the worker's
   * completion so a cancel that loses the race to a finished download never leaves
   * {@code downloadCanceling} stuck true, and a cancel landing right after a new download began
   * can never be wiped by the new download's flag reset.
   */
  private static final Object CANCEL_LOCK = new Object();
  /**
   * v1.3.16 audit (PadRemote v0.1.32 · NextStop v0.1.34 parity): guards the download-history pref
   * read-modify-write (worker append vs. main-thread clear) so a clear can never be undone by a
   * concurrent append or lose a record.
   */
  private static final Object DOWNLOAD_HISTORY_LOCK = new Object();
  /**
   * v1.3.22 audit (PadGuard v0.3.12 · PayCal v0.6.5 parity): serialises the check-history pref
   * read-modify-write (worker append vs. main-thread clear / undo) so a clear can never be
   * undone by a concurrent append, and an undo right after a new check never mixes lists.
   */
  private static final Object CHECK_HISTORY_LOCK = new Object();
  /**
   * v1.3.22 (PayCal v0.6.6 parity): one-shot in-memory snapshot of the check history just cleared
   * — the raw stored JSON and its record count. Written by clearCheckHistory, consumed once by
   * undoClearCheckHistory and dropped when a new check landed in between.
   */
  private static String clearedCheckSnapshot = "";
  private static int clearedCheckCount = 0;
  /** v1.3.22: the same one-shot snapshot for the cleared download history. */
  private static String clearedDownloadSnapshot = "";
  private static int clearedDownloadCount = 0;
  /**
   * v1.3.19 (PayCal v0.6.3 parity): remembers the pending APK's SHA-256 verification result keyed
   * by path · size · modified time · expected digest — redrawing the UPDATE card does not hash
   * the 1.4 MB APK again while the file is unchanged.
   */
  private static final AppUpdater.ShaMatchCache pendingShaCache = new AppUpdater.ShaMatchCache();
  /**
   * v1.3.20 (PadFont v1.3.17 · PayCal v0.6.4 parity): remembers the pending APK's signer match
   * state and short signing-key fingerprint keyed by path · size · modified time so a card redraw
   * or reopening the detail dialog does not read the archive through PackageManager again.
   */
  private static final AppUpdater.SignerCache pendingSignerCache = new AppUpdater.SignerCache();
  /**
   * v1.3.21 (PadFont v1.3.18 parity): remembers the waiting APK's manifest metadata keyed by
   * path · size · modified time so the UPDATE card, the diagnostics report and the update popup
   * reuse the remembered version · minSdk · size instead of reading the archive on every render.
   * Filled by the same single archive read that refreshes {@link #pendingSignerCache}.
   */
  private static final AppUpdater.PendingMetaCache pendingMetaCache =
      new AppUpdater.PendingMetaCache();
  /**
   * v1.3.22 (PadFont v1.3.19 parity): install-compatibility fields (package name · signing
   * history fingerprints · version code) read from the same single archive read and cached by
   * path · size · modified time, so the pre-install check reuses what the card already read.
   */
  private static final AppUpdater.InstallArchiveCache pendingInstallCache =
      new AppUpdater.InstallArchiveCache();
  /** v1.3.12: set by cancelDownload() before the worker starts so an early cancel is never lost. */
  private static volatile boolean downloadCancelRequested;
  /**
   * v1.3.13 audit: true from [다운로드 취소] until the worker finishes. The progress line shows
   * the "취소하는 중…" sentence instead of the last percentage, even after a re-render.
   */
  private static volatile boolean downloadCanceling;
  /**
   * v1.3.13: immutable download-progress snapshot (the worker replaces it, the UI reads it). One
   * volatile reference means the screen never sees a mixed state like retry=1 with the previous
   * try's byte count — retry, bytes and total always change together.
   */
  private static final class DownloadProgress {
    final long done;
    final long total;
    final int retry;
    final int retryMax;

    DownloadProgress(long done, long total, int retry, int retryMax) {
      this.done = done;
      this.total = total;
      this.retry = retry;
      this.retryMax = retryMax;
    }
  }

  private static volatile DownloadProgress downloadProgress =
      new DownloadProgress(0L, -1L, 0, 0);
  /**
   * v1.3.18 (PayCal v0.6.2 parity): monotonic start of the current transfer for the remaining-time
   * estimate. Reset when a download starts and whenever progress restarts from 0 (retry), so the
   * retry pause is never counted as transfer time.
   */
  private static volatile long downloadStartedNanos = 0L;
  /**
   * v1.3.21 (PadFont v1.3.18 parity): the recent 4-second sliding window of (elapsed, bytes)
   * samples behind the remaining-time estimate — the average since the transfer started (v1.3.18)
   * let one stalled or bursty second distort every later estimate. Reset whenever a download or a
   * retry attempt starts.
   */
  private static final UpdateProgress.EtaWindow downloadEtaWindow =
      new UpdateProgress.EtaWindow();
  /**
   * v1.1.6/v1.1.7: one release check at a time, with the same callback handover as the download. A
   * screen recreated while a manual check ran used to lose the busy state, the guard and the
   * result (dialog / error) because the result was posted to the destroyed activity's callback.
   */
  private static final Object CHECK_LOCK = new Object();

  private static final SingleFlight<CheckCallback> CHECK = new SingleFlight<>();
  /** True when the in-flight check came from a screen that showed the busy state (manual). */
  private static boolean checkAdoptable;

  interface CheckCallback {
    /** Called on the main thread. {@code release} is null when the check failed. */
    void onChecked(boolean ok, AppUpdater.ReleaseInfo release, boolean newer, String error);
  }

  interface DownloadCallback {
    /** Called on the main thread; {@code ok} false means failure with a localized reason key. */
    void onDownloaded(
        boolean ok, String fileName, String sha256, String reasonKey, String detail);

    /**
     * v1.3.12: called on the main thread before a retry pause — retry 1..totalRetries
     * ("다시 시도 1/2"). Screens that show no retry progress keep the empty default.
     */
    default void onDownloadRetry(int retry, int totalRetries) {}

    /**
     * v1.3.13: called on the main thread with throttled download progress — bytes written so far
     * and the Content-Length total (-1 when the response declared none). Screens that show no
     * progress keep the empty default.
     */
    default void onDownloadProgress(long bytesRead, long totalBytes) {}
  }

  /** v1.3.13: clears the progress snapshot (a new download starts from 0 of unknown size). */
  static void resetDownloadProgress() {
    downloadProgress = new DownloadProgress(0L, -1L, 0, 0);
    downloadStartedNanos = System.nanoTime();
    // v1.3.21: a new download starts with an empty recent-window (last 4 s) sample set.
    downloadEtaWindow.reset();
  }

  /**
   * v1.3.13: records the bytes received so far; keeps the current retry counters. v1.3.21: each
   * progress event also feeds the recent-window estimate ({@link UpdateProgress.EtaWindow}) with
   * (done, elapsed since the attempt started); a restart from 0 resets the clock and the window.
   */
  static void noteDownloadProgress(long done, long total) {
    DownloadProgress p = downloadProgress;
    long d = Math.max(0L, done);
    long t = total > 0L ? total : -1L;
    // v1.3.18: a progress restart (first bytes of a try, retry reset) restarts the ETA clock.
    if (d <= 0L || downloadStartedNanos == 0L) {
      downloadStartedNanos = System.nanoTime();
      downloadEtaWindow.reset();
    }
    long elapsed = UpdateProgress.elapsedMs(downloadStartedNanos, System.nanoTime());
    downloadEtaWindow.add(d, elapsed);
    downloadProgress = new DownloadProgress(d, t, p.retry, p.retryMax);
  }

  /**
   * v1.3.13: starts a retry attempt — zeroes the byte progress and remembers retry/max. v1.3.21:
   * the retry pause is not transfer time — restart the estimate clock and give the attempt a
   * fresh recent window (no ETA until 1 s of its own transfer, PadFont v1.3.18 parity).
   */
  static void noteDownloadRetry(int retry, int retryMax) {
    downloadProgress = new DownloadProgress(0L, -1L, retry, retryMax);
    downloadStartedNanos = System.nanoTime();
    downloadEtaWindow.reset();
  }

  /**
   * v1.3.13: the UPDATE card's progress line: {@code 내려받는 중 45% · 621 KB / 1.39 MB} when the
   * Content-Length was declared, {@code 내려받는 중 621 KB} (bytes only) without one, and the
   * retry sentence while a retry is about to start (with the progress after its first bytes).
   * v1.3.18: with a known total, a retry-free transfer past one second appends the remaining
   * time — {@code 내려받는 중 45% · 621 KB / 1.39 MB · 남은 시간 약 2초}.
   * v1.3.21 (PadFont v1.3.18 parity): the estimate comes from the recent 4-second window
   * ({@link UpdateProgress.EtaWindow}) with the attempt's current elapsed time — a stalled
   * transfer grows its estimate instead of freezing at the last sample's value.
   */
  static String downloadProgressText() {
    // v1.3.13 audit: once the user asked to cancel, the row says so instead of the last %
    // (a re-render after [다운로드 취소] must not bring the percentage back).
    if (downloadCanceling) return Lang.t("update_download_canceling");
    DownloadProgress p = downloadProgress;
    long start = downloadStartedNanos;
    long elapsedNow = start == 0L ? 0L : UpdateProgress.elapsedMs(start, System.nanoTime());
    String body =
        Lang.f(
            "update_download_progress",
            UpdateProgress.progressBody(p.done, p.total, downloadEtaWindow, elapsedNow));
    if (p.retry > 0) {
      body = Lang.f("update_download_retry_prefix", p.retry, p.retryMax, body);
    }
    return body;
  }

  /**
   * v1.3.14: state of the solid horizontal progress bar under the progress row — 0..100 when the
   * download is active and the Content-Length is known, -1 ({@link UpdateProgress#BAR_INDETERMINATE})
   * when the total is unknown, and -2 ({@link UpdateProgress#BAR_HIDDEN}) when there is no active
   * download or the user asked to cancel (the bar hides on cancel/complete/failure).
   */
  static int downloadProgressBarPercent() {
    DownloadProgress p = downloadProgress;
    return UpdateProgress.barState(isDownloadInFlight(), downloadCanceling, p.done, p.total);
  }

  /**
   * v1.3.15: TalkBack announcement bucket of the current progress snapshot — 10% steps with a
   * known total, 1 MB steps without one ({@link UpdateProgress#announceBucket}). The progress row
   * updates its contentDescription only when this number changes, so TalkBack does not read out
   * every 64 KB step while the visible line keeps updating.
   */
  static int downloadAnnounceBucket() {
    DownloadProgress p = downloadProgress;
    return UpdateProgress.announceBucket(p.done, p.total);
  }

  /** v1.3.14: true while a [다운로드 취소] request is in progress for the in-flight download. */
  static boolean isDownloadCancelling() {
    return downloadCanceling;
  }

  /** True while a download+verify is running in this process (v1.1.5). */
  static boolean isDownloadInFlight() {
    return DOWNLOAD.isBusy();
  }

  /**
   * A recreated screen takes over the completion callback of the in-flight download (v1.1.5).
   * Returns false when no download is running, so the caller leaves its busy state alone.
   */
  static boolean adoptDownload(DownloadCallback cb) {
    return DOWNLOAD.adopt(cb);
  }

  /**
   * v1.3.12: [다운로드 취소] — interrupts the download worker. The retry pause wakes up with
   * InterruptedException and the body/redirect loops notice the flag at the next read, so the
   * download ends as "interrupted" with its .part removed and any earlier verified APK untouched.
   * A cancel arriving before the worker thread started is remembered and applied at its start.
   *
   * <p>v1.3.14 audit (PayCal v0.5.8 parity): returns false when the background work already
   * finished and its result is on the way to the main thread ({@link SingleFlight#isDelivering})
   * — there is no worker left to interrupt, and the screen must not pretend it was cancelled.
   */
  static boolean cancelDownload() {
    // v1.3.16 audit (PadRemote v0.1.32 parity): re-check under the cancel lock — deliver()
    // clears the flags and completes the flight under the same lock, so a cancel arriving right
    // as the worker finishes either wins (the result is handled as CANCEL_TOO_LATE) or is
    // refused without a stale flag.
    synchronized (CANCEL_LOCK) {
      return cancelLocked();
    }
  }

  /** v1.3.16: the [다운로드 취소] check and flag set happen under {@link #CANCEL_LOCK}. */
  private static boolean cancelLocked() {
    if (!DOWNLOAD.isBusy() || DOWNLOAD.isDelivering()) return false;
    downloadCancelRequested = true;
    downloadCanceling = true;
    final Thread t = downloadWorker;
    if (t != null) t.interrupt();
    return true;
  }

  /** True while a manual release check is running in this process (v1.1.6). */
  static boolean isCheckInFlight() {
    synchronized (CHECK_LOCK) {
      return CHECK.isBusy() && checkAdoptable;
    }
  }

  /**
   * A recreated screen takes over the completion callback of the in-flight manual check
   * (v1.1.6). Returns false when no adoptable check is running, so the caller leaves its busy
   * state alone. A quiet automatic check keeps its original callback (it showed no busy state).
   */
  static boolean adoptCheck(CheckCallback cb) {
    synchronized (CHECK_LOCK) {
      if (!CHECK.isBusy() || !checkAdoptable) return false;
      return CHECK.adopt(cb);
    }
  }

  private static SharedPreferences prefs(Context c) {
    return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
  }

  /**
   * v1.3.7 audit: type-safe preference reads. A value of another type (older build or a damaged
   * XML file) must never throw ClassCastException on the UI thread (the update card reads these
   * on every render) — wrong types read as the default, the same rule MainActivity's update
   * toggles already follow.
   *
   * <p>v1.3.8 cross-patch (NextStop v0.1.27 · PayCal v0.5.2 · PadRemote v0.1.25): the {@code
   * getAll()} snapshot itself is taken inside try/catch too — a damaged prefs file that makes
   * getAll() throw must not crash the update card or a background check; reads fall back to an
   * empty snapshot (the default value).
   */
  private static Map<String, ?> snapshot(SharedPreferences p) {
    try {
      return p.getAll();
    } catch (RuntimeException e) {
      return java.util.Collections.emptyMap();
    }
  }

  static String safeStringPref(SharedPreferences p, String key, String def) {
    Object v = snapshot(p).get(key);
    return v instanceof String ? (String) v : def;
  }

  static boolean safeBoolPref(SharedPreferences p, String key, boolean def) {
    Object v = snapshot(p).get(key);
    return v instanceof Boolean ? (Boolean) v : def;
  }

  static long safeLongPref(SharedPreferences p, String key, long def) {
    Object v = snapshot(p).get(key);
    return v instanceof Long ? (Long) v : def;
  }

  // ---------------------------------------------------------------- state

  static long lastCheckedMs(Context c) {
    return safeLongPref(prefs(c), KEY_LAST_CHECK, 0L);
  }

  static String latestVersion(Context c) {
    // v1.3.9 audit: a damaged or tampered pref value must be a real dotted version (the same
    // rule parseReleaseJson/fallbackRelease enforce) — otherwise a value like "9.9.9\u202e…"
    // compared as newer and was printed raw on the update card.
    String v = safeStringPref(prefs(c), KEY_LATEST_VERSION, "");
    return AppUpdater.isValidVersion(v) ? v : "";
  }

  static String latestName(Context c) {
    return safeStringPref(prefs(c), KEY_LATEST_NAME, "");
  }

  static String latestBody(Context c) {
    return safeStringPref(prefs(c), KEY_LATEST_BODY, "");
  }

  /** v1.3.0: APK asset size recorded by the last successful check, or 0 when unknown. */
  static long latestApkSize(Context c) {
    // v1.3.5 audit: a value stored by an older build (or a damaged pref) is held to the same
    // bounds as the parsed asset — 0, negative, overflowing and over-cap sizes read as 0 so the
    // update card never shows a bogus size.
    return AppUpdater.cleanAssetSize(safeLongPref(prefs(c), KEY_LATEST_SIZE, 0L));
  }

  /** One archive read result shared by the signer cache, the metadata cache and the install cache (v1.3.21 · v1.3.22). */
  private static final class PendingArchive {
    final String fingerprint;
    final int signerState;
    final AppUpdater.PendingMeta meta;
    /** v1.3.22: package name · signing history · version code from the same single read. */
    final AppUpdater.InstallArchive install;

    PendingArchive(
        String fingerprint,
        int signerState,
        AppUpdater.PendingMeta meta,
        AppUpdater.InstallArchive install) {
      this.fingerprint = fingerprint == null ? "" : fingerprint;
      this.signerState = signerState;
      this.meta = meta;
      this.install = install;
    }
  }

  /**
   * v1.3.21 (PadFont v1.3.18 parity): ONE {@code PackageManager.getPackageArchiveInfo} read with
   * {@code GET_SIGNING_CERTIFICATES} that yields the short signer fingerprint, the signer match
   * state and the manifest metadata ({@link AppUpdater.PendingMeta}) together — the update card
   * no longer reads the archive twice per render (once for the signer, once for the metadata).
   */
  private static PendingArchive readPendingArchive(Context c, File f) {
    PackageInfo info = archiveSignerInfo(c, f);
    String[] installed = installedSignerDigests(c);
    String[] apk = signerDigests(info);
    int state = SIGNER_UNKNOWN;
    if (installed != null && apk != null) {
      boolean compatible =
          AppUpdater.sameSignerSets(installed, apk)
              || AppUpdater.signerSetCoveredBy(installed, apk);
      state = compatible ? SIGNER_MATCH : SIGNER_MISMATCH;
    }
    String fp = currentSignerFingerprint(info);
    int minSdk = 0;
    long code = 0L;
    String versionName = "";
    String packageName = "";
    if (info != null) {
      if (info.applicationInfo != null) minSdk = info.applicationInfo.minSdkVersion;
      if (Build.VERSION.SDK_INT >= 28) code = info.getLongVersionCode();
      else code = info.versionCode;
      versionName = info.versionName == null ? "" : info.versionName.trim();
      packageName = info.packageName == null ? "" : info.packageName;
    }
    long size = 0L;
    try {
      size = Math.max(0L, f.length());
    } catch (RuntimeException ignored) {
    }
    // v1.3.22 (PadFont v1.3.19 parity): the same single read also yields the install-compatibility
    // fields (package name · canonical signing history fingerprints · version code).
    AppUpdater.InstallArchive install =
        new AppUpdater.InstallArchive(
            packageName, InstallCheck.normalizeFingerprints(apk), code);
    return new PendingArchive(
        fp, state, new AppUpdater.PendingMeta(minSdk, code, versionName, size), install);
  }

  /**
   * v1.3.0 · v1.3.21: reads the pending APK's manifest metadata (minSdk, version code and name)
   * plus its byte size. The result is remembered in {@link #pendingMetaCache} (path · size ·
   * modified time keyed) and a cache miss shares ONE archive read with {@link
   * #pendingSignerCache} — PadFont v1.3.18 parity. Returns null when the name is not a safe file
   * in the updates folder or the file is missing / a symbolic link / not a regular file; fields
   * the platform could not parse stay 0 / "" instead of being guessed.
   */
  static AppUpdater.PendingMeta pendingMeta(Context c, String fileName) {
    if (c == null || !UpdateProvider.isSafeName(fileName)) return null;
    File f = new File(UpdateProvider.updatesDir(c), fileName);
    if (pendingMetaCache.matches(f) && pendingMetaCache.meta() != null) {
      return pendingMetaCache.meta();
    }
    if (AppUpdater.isSymlink(f) || !AppUpdater.isRegularNoFollow(f)) {
      pendingSignerCache.clear();
      pendingMetaCache.clear();
      pendingInstallCache.clear();
      return null;
    }
    PendingArchive archive = readPendingArchive(c, f);
    if (!pendingSignerCache.matches(f)) {
      pendingSignerCache.store(f, archive.fingerprint, archive.signerState);
    }
    pendingMetaCache.store(f, archive.meta);
    if (!pendingInstallCache.matches(f)) {
      pendingInstallCache.store(f, archive.install);
    }
    return archive.meta;
  }

  /**
   * v1.3.22 (PadFont v1.3.19 parity): the waiting APK's install-compatibility fields (package name
   * · signing history fingerprints · version code). Reuses {@link #pendingInstallCache} while the
   * file is unchanged; on a miss the SAME single archive read fills the signer, metadata and
   * install caches instead of calling {@code getPackageArchiveInfo} again right before the
   * installer opens. Returns null for an unsafe name or a missing / link / non-regular file.
   */
  static AppUpdater.InstallArchive pendingInstallArchive(Context c, String fileName) {
    if (c == null || !UpdateProvider.isSafeName(fileName)) return null;
    File f = new File(UpdateProvider.updatesDir(c), fileName);
    if (pendingInstallCache.matches(f) && pendingInstallCache.value() != null) {
      return pendingInstallCache.value();
    }
    if (AppUpdater.isSymlink(f) || !AppUpdater.isRegularNoFollow(f)) {
      pendingSignerCache.clear();
      pendingMetaCache.clear();
      pendingInstallCache.clear();
      return null;
    }
    PendingArchive archive = readPendingArchive(c, f);
    if (!pendingSignerCache.matches(f)) {
      pendingSignerCache.store(f, archive.fingerprint, archive.signerState);
    }
    if (!pendingMetaCache.matches(f) || pendingMetaCache.meta() == null) {
      pendingMetaCache.store(f, archive.meta);
    }
    pendingInstallCache.store(f, archive.install);
    return archive.install;
  }

  static String latestUrl(Context c) {
    String url = safeStringPref(prefs(c), KEY_LATEST_URL, "");
    // v1.2.8 audit: older builds stored html_url without validation; re-check on read so only an
    // https GitHub release page URL is ever returned.
    return GuideLinks.isWebUrl(url) && AppUpdater.isAllowedCheckUrl(url) ? url : "";
  }

  /**
   * True when the latest known release is still newer than the installed version. v1.1.2: once
   * the update has been installed the stale flag is cleared here, instead of the card claiming
   * "new version v1.1.2 available (current v1.1.2)" until the next daily check (up to 24h).
   */
  static boolean available(Context c) {
    if (!safeBoolPref(prefs(c), KEY_AVAILABLE, false)) return false;
    String latest = latestVersion(c);
    if (latest.isEmpty()) return false;
    if (!AppUpdater.isNewer(currentVersion(c), latest)) {
      // v1.3.10 audit (NextStop v0.1.29 · PadRemote v0.1.26 cross-patch): this runs on every card
      // render, so a damaged prefs file that throws on edit() must not crash the UPDATE card.
      try {
        prefs(c).edit().putBoolean(KEY_AVAILABLE, false).apply();
      } catch (RuntimeException ignored) {
      }
      return false;
    }
    return true;
  }

  /** True while the user went to the install-permission settings and the install continues on return. */
  static boolean waitingInstallPermission(Context c) {
    return safeBoolPref(prefs(c), KEY_WAIT_INSTALL, false);
  }

  /** Persisted so returning from Settings still continues the install after the activity was recreated. */
  static void setWaitingInstallPermission(Context c, boolean waiting) {
    try {
      prefs(c).edit().putBoolean(KEY_WAIT_INSTALL, waiting).apply();
    } catch (RuntimeException ignored) {
    }
  }

  static String lastError(Context c) {
    // v1.3.7 audit: stored error text may carry remote or exception text — cleaned and clipped
    // on every read as well as on write, so it can never spoil the card layout.
    return Diagnostics.clip(safeStringPref(prefs(c), KEY_LAST_ERROR, ""), 220);
  }

  static String snoozedVersion(Context c) {
    return safeStringPref(prefs(c), KEY_SNOOZE_VERSION, "");
  }

  /** [나중에]: holds back the automatic prompt for this version for 24 hours. */
  static void snoozeVersion(Context c, String version) {
    try {
      prefs(c)
          .edit()
          .putString(KEY_SNOOZE_VERSION, version == null ? "" : version)
          .putLong(KEY_SNOOZE_UNTIL, System.currentTimeMillis() + AppUpdater.SNOOZE_MS)
          .apply();
    } catch (RuntimeException ignored) {
    }
  }

  static boolean isSnoozed(Context c, String version) {
    return AppUpdater.snoozeActive(
        version,
        safeStringPref(prefs(c), KEY_SNOOZE_VERSION, ""),
        safeLongPref(prefs(c), KEY_SNOOZE_UNTIL, 0L),
        System.currentTimeMillis());
  }

  static boolean shouldAutoCheck(Context c) {
    return AppUpdater.shouldAutoCheck(
        lastCheckedMs(c),
        safeBoolPref(prefs(c), KEY_LAST_OK, true),
        System.currentTimeMillis());
  }

  /** Whether the last recorded release check succeeded (defaults to true before any check). */
  static boolean lastCheckOk(Context c) {
    return safeBoolPref(prefs(c), KEY_LAST_OK, true);
  }

  /**
   * v1.3.7/v1.3.9: the last update-check results (newest first, up to five). A damaged or
   * wrong-typed pref value reads as an empty history.
   */
  static List<UpdateHistory.Record> checkHistory(Context c) {
    return UpdateHistory.parse(safeStringPref(prefs(c), KEY_CHECK_HISTORY, ""));
  }

  /** v1.3.7: [기록 비우기] — removes only the check history, keeping the last result and pending APK.
   * v1.3.22 (PayCal v0.6.6 parity): holds CHECK_HISTORY_LOCK with the worker append and keeps a
   * one-shot snapshot (raw JSON + count) so undoClearCheckHistory can restore it once. */
  static void clearCheckHistory(Context c) {
    synchronized (CHECK_HISTORY_LOCK) {
      try {
        SharedPreferences sp = prefs(c);
        String raw = safeStringPref(sp, KEY_CHECK_HISTORY, "");
        List<UpdateHistory.Record> list = UpdateHistory.parse(raw);
        clearedCheckSnapshot = list.isEmpty() ? "" : raw;
        clearedCheckCount = list.size();
      } catch (RuntimeException ignored) {
      }
      try {
        prefs(c).edit().remove(KEY_CHECK_HISTORY).apply();
      } catch (RuntimeException ignored) {
      }
    }
  }

  /**
   * v1.3.22 (PayCal v0.6.6 parity): restores the check history cleared just now — exactly once.
   * The snapshot is consumed on the first call whether it succeeds or not. If a new check landed
   * in between (the stored history is no longer empty) nothing is overwritten and 0 is returned;
   * otherwise the cleared raw JSON goes back as it was and the restored record count is returned.
   */
  static int undoClearCheckHistory(Context c) {
    synchronized (CHECK_HISTORY_LOCK) {
      String snapshot = clearedCheckSnapshot;
      int count = clearedCheckCount;
      clearedCheckSnapshot = "";
      clearedCheckCount = 0;
      if (snapshot.isEmpty() || count <= 0) return 0;
      try {
        SharedPreferences sp = prefs(c);
        if (!UpdateHistory.parse(safeStringPref(sp, KEY_CHECK_HISTORY, "")).isEmpty()) {
          return 0;
        }
        sp.edit().putString(KEY_CHECK_HISTORY, snapshot).apply();
        return UpdateHistory.parse(snapshot).size();
      } catch (RuntimeException ignored) {
        return 0;
      }
    }
  }

  /**
   * v1.3.24 (PadGuard v0.3.14 parity): the one-shot check-history undo still applies — the stash
   * holds records, its count is positive and no new check filled the stored history in between.
   * Returns the restored count to show in the [되돌리기] confirmation, or 0 when there is nothing
   * to offer. Checked under {@code CHECK_HISTORY_LOCK} like the clear and undo themselves.
   */
  static int undoableCheckHistoryCount(Context c) {
    synchronized (CHECK_HISTORY_LOCK) {
      try {
        SharedPreferences sp = prefs(c);
        if (!UpdateHistory.canUndo(
            clearedCheckSnapshot,
            clearedCheckCount,
            safeStringPref(sp, KEY_CHECK_HISTORY, ""))) {
          return 0;
        }
        return clearedCheckCount;
      } catch (RuntimeException e) {
        return 0;
      }
    }
  }

  /** v1.2: the "update popup on launch" toggle (stored under UpdatePopup.KEY_ENABLED, default ON). */
  static boolean popupEnabled(Context c) {
    // getAll() is type-safe: a stray non-string value can never throw ClassCastException here.
    // v1.3.8 cross-patch: a getAll() snapshot that throws falls back to the default (ON).
    Object value = snapshot(prefs(c)).get(UpdatePopup.KEY_ENABLED);
    return UpdatePopup.enabled(value == null ? null : String.valueOf(value));
  }

  static void setPopupEnabled(Context c, boolean enabled) {
    try {
      prefs(c).edit().putString(UpdatePopup.KEY_ENABLED, UpdatePopup.store(enabled)).apply();
    } catch (RuntimeException ignored) {
    }
  }

  /** Installed app versionName, e.g. "1.0.0" (never null; "" when unreadable). */
  static String currentVersion(Context c) {
    try {
      PackageManager pm = c.getPackageManager();
      String v =
          Build.VERSION.SDK_INT >= 33
              ? pm.getPackageInfo(c.getPackageName(), PackageManager.PackageInfoFlags.of(0))
                  .versionName
              : pm.getPackageInfo(c.getPackageName(), 0).versionName;
      return v == null ? "" : v.trim();
    } catch (PackageManager.NameNotFoundException | RuntimeException e) {
      return "";
    }
  }

  /** True when a verified APK is waiting in cache/updates to be installed. */
  static String pendingApk(Context c) {
    String name = safeStringPref(prefs(c), KEY_PENDING_APK, "");
    boolean safe = UpdateProvider.isSafeName(name);
    // v1.3.18 audit (SmoothOS v0.5.7 parity): only a regular file counts — a planted symbolic link
    // named like the waiting APK is never followed by the meta / signer / installer reads.
    File pendingFile = safe ? new File(UpdateProvider.updatesDir(c), name) : null;
    boolean exists =
        pendingFile != null
            && !AppUpdater.isSymlink(pendingFile)
            && AppUpdater.isRegularNoFollow(pendingFile);
    // v1.1.6: a recorded name whose file is gone (cache cleared, file deleted) or that is not a
    // safe name is forgotten together with its SHA key — not only the stale installed version.
    int state = AppUpdater.pendingState(name, safe, exists, currentVersion(c));
    if (state == AppUpdater.PENDING_CLEAR) {
      // v2.0.0 audit: a recorded name that can no longer be used (the update was installed,
      // the file is gone, the name is unsafe) used to be forgotten without touching the file,
      // so the ~1.4 MB verified APK of the version that was just installed stayed in
      // cache/updates forever — invisible to the storage line (no pending) and to [파일 지우기].
      // Remove the stale entry itself (NOFOLLOW: a regular file or the link alone; a directory
      // or special file is left alone) before the pending prefs are dropped.
      if (safe && exists) {
        File stale = new File(UpdateProvider.updatesDir(c), name);
        try {
          if (AppUpdater.isSymlink(stale) || AppUpdater.isRegularNoFollow(stale)) {
            //noinspection ResultOfMethodCallIgnored
            stale.delete();
          }
        } catch (RuntimeException ignored) {
        }
      }
      try {
        prefs(c).edit().remove(KEY_PENDING_APK).remove(KEY_PENDING_SHA).apply();
      } catch (RuntimeException ignored) {
      }
      // v1.3.19: a forgotten pending record also invalidates the SHA cache.
      pendingSignerCache.clear();
      pendingMetaCache.clear();
      pendingInstallCache.clear();
      pendingShaCache.clear();
      return "";
    }
    if (state == AppUpdater.PENDING_USE) {
      // v1.3.19 (PayCal v0.6.3 parity): the cache file may have been corrupted or swapped after it
      // was verified. Check its SHA-256 against the digest recorded at download time (cached by
      // path · size · mtime · digest so the 1.4 MB file is hashed only when it changes) and drop a
      // corrupt APK instead of offering an install that would fail in the system installer.
      String sha = safeStringPref(prefs(c), KEY_PENDING_SHA, "");
      File pending = new File(UpdateProvider.updatesDir(c), name);
      if (!AppUpdater.isSha256Hex(sha) || !pendingShaCache.matches(pending, sha)) {
        if (!AppUpdater.isSymlink(pending) && AppUpdater.isRegularNoFollow(pending)) {
          //noinspection ResultOfMethodCallIgnored
          pending.delete();
        }
        pendingSignerCache.clear();
        pendingMetaCache.clear();
        pendingInstallCache.clear();
        pendingShaCache.clear();
        try {
          prefs(c).edit().remove(KEY_PENDING_APK).remove(KEY_PENDING_SHA).apply();
        } catch (RuntimeException ignored) {
        }
        return "";
      }
    }
    return state == AppUpdater.PENDING_USE ? name : "";
  }

  static String pendingSha(Context c) {
    if (pendingApk(c).isEmpty()) return "";
    String sha = safeStringPref(prefs(c), KEY_PENDING_SHA, "");
    // v1.3.4 audit: only a 64-hex digest is a verified SHA-256. A missing, old-format or damaged
    // pref value must never be printed as "SHA-256 일치" on the update card.
    return AppUpdater.isSha256Hex(sha) ? sha.toLowerCase(Locale.ROOT) : "";
  }

  /**
   * v1.3.17 (PayCal v0.6.1 parity): byte size of the waiting APK file (0 when the file is
   * missing, the name is not a safe update name, or it is a symbolic link). Used by the download
   * detail dialog's pending-file summary (name · decimal size · SHA-256 prefix).
   */
  static long pendingSizeBytes(Context c, String fileName) {
    if (c == null || !UpdateProvider.isSafeName(fileName)) return 0L;
    try {
      File f = new File(UpdateProvider.updatesDir(c), fileName);
      // v1.3.26 audit: read the size through the NOFOLLOW attribute helper like UpdateStorage so a
      // swapped link between the check and f.length() can never report a target's size.
      return AppUpdater.regularFileSizeNoFollow(f);
    } catch (RuntimeException e) {
      return 0L;
    }
  }

  /**
   * v1.3.26 (NextStop v0.1.42 · PadFont v1.3.23 · PadGuard v0.3.15 parity): leftover {@code .idsig} /
   * {@code .part} files in cache/updates (name order). A directory that is a link or not a
   * directory gives an empty list; symbolic links are seen as the link itself (NOFOLLOW) and
   * directories/special files are never counted ({@link UpdateStorage#scan}).
   */
  static List<UpdateStorage.Leftover> staleUpdateLeftovers(Context c, String pendingFileName) {
    if (c == null) return java.util.Collections.emptyList();
    File dir = UpdateProvider.updatesDir(c);
    return UpdateStorage.scan(dir, pendingFileName, System.currentTimeMillis());
  }

  /**
   * v1.3.26 (NextStop v0.1.42 · PadFont v1.3.23 · PadGuard v0.3.15 parity): one-tap cleanup of the
   * stale {@code .idsig}/{@code .part} leftovers only. Refuses while a download runs (returns null) so
   * a start/delete race cannot happen; a directory that is a link or not a directory is untouched
   * (NOFOLLOW · directory safe).
   */
  static UpdateStorage.CleanResult cleanStaleUpdateFiles(Context c, String pendingFileName) {
    if (c == null) return new UpdateStorage.CleanResult(0, 0L, 0);
    File dir = UpdateProvider.updatesDir(c);
    if (isDownloadInFlight()) return null;
    return UpdateStorage.clean(dir, pendingFileName, System.currentTimeMillis());
  }

  /**
   * v1.3.17 (PayCal v0.6.1 parity): [파일 지우기] — deletes the waiting update APK and its pending
   * prefs, then removes older PadCTS-* leftovers. Refuses while a download is in flight (false).
   * A symbolic link is deleted as the link itself (its target is never followed), a real
   * directory or special file is left untouched (false), and a missing or unsafe name still
   * clears the pending record (true).
   */
  static boolean deletePendingApk(Context c) {
    if (c == null || isDownloadInFlight()) return false;
    try {
      String name = safeStringPref(prefs(c), KEY_PENDING_APK, "");
      boolean gone = true;
      if (UpdateProvider.isSafeName(name)) {
        File f = new File(UpdateProvider.updatesDir(c), name);
        try {
          boolean link = AppUpdater.isSymlink(f);
          if (link || f.isFile()) gone = f.delete();
          else if (f.exists()) gone = false; // a real directory or special file is never removed
        } catch (RuntimeException ignored) {
          gone = false;
        }
      }
      try {
        prefs(c).edit().remove(KEY_PENDING_APK).remove(KEY_PENDING_SHA).apply();
      } catch (RuntimeException ignored) {
      }
      // v1.3.19: the waiting file is gone — drop the remembered SHA-256 result as well.
      // v1.3.20: …and the remembered signer fingerprint/state.
      // v1.3.21: …and the remembered manifest metadata.
      // v1.3.22: …and the remembered install-compatibility fields.
      pendingSignerCache.clear();
      pendingMetaCache.clear();
      pendingInstallCache.clear();
      pendingShaCache.clear();
      try {
        AppUpdater.cleanupAfterVerified(UpdateProvider.updatesDir(c), "");
      } catch (RuntimeException ignored) {
      }
      return gone;
    } catch (RuntimeException e) {
      return false;
    }
  }

  // ---------------------------------------------------------------- check

  /**
   * Checks GitHub's latest release on a background thread and posts {@link CheckCallback} to the
   * main thread. A failed automatic check (offline / 403) is recorded quietly and returns ok=false.
   *
   * <p>v1.1.6: only one check runs at a time; a caller arriving while one is in flight takes over
   * the completion callback (same handover as {@link #adoptDownload}), so a recreated screen gets
   * the result instead of the destroyed one. Any unchecked failure is reported as a failed check
   * and always clears the in-flight state.
   */
  static void check(final Context c, final CheckCallback cb) {
    startCheck(c, cb, true);
  }

  /**
   * Silent automatic check (daily launch check): shows no busy state, so a recreated screen does
   * not adopt it (v1.1.6). Shares the one-check-at-a-time slot with {@link #check}.
   */
  static void checkQuiet(final Context c, final CheckCallback cb) {
    startCheck(c, cb, false);
  }

  private static void startCheck(final Context c, final CheckCallback cb, boolean adoptable) {
    final Context app = c.getApplicationContext();
    synchronized (CHECK_LOCK) {
      if (!CHECK.begin(cb)) {
        // v1.3.11 cross-patch (PadFont v1.3.8 · PayCal v0.5.5): a quiet automatic check
        // (adoptable=false) arriving while a manual check runs must not steal the manual
        // callback — the screen would stay "확인 중…" forever. Only an adoptable caller (a manual
        // check or a recreated screen) takes the running flight over; a quiet check just skips.
        if (adoptable) {
          CHECK.adopt(cb);
          checkAdoptable = true;
        }
        return;
      }
      checkAdoptable = adoptable;
    }
    try {
      CHECK_NET.execute(
        new Runnable() {
          @Override
          public void run() {
            boolean ok = false;
            AppUpdater.ReleaseInfo release = null;
            boolean newer = false;
            String error = null;
            long recordAt = 0L;
            // v1.3.10: how long this check took (monotonic clock) — stored with the record and
            // shown on the card line and in the diagnostics report.
            long elapsedMs = 0L;
            final long startNanos = System.nanoTime();
            try {
              final AppUpdater.CheckResult r = AppUpdater.fetchLatest();
              elapsedMs =
                  UpdateHistory.cleanElapsed((System.nanoTime() - startNanos) / 1_000_000L);
              final long now = System.currentTimeMillis();
              recordAt = now;
              if (!r.ok) {
                error = r.error;
                // v1.3.8 cross-patch (PadRemote v0.1.25 · NextStop v0.1.27): every prefs write in
                // this worker is guarded — a throwing SharedPreferences edit must never skip
                // CHECK.complete() below, which would lock the one-check-at-a-time slot until the
                // process dies.
                try {
                  prefs(app)
                      .edit()
                      .putLong(KEY_LAST_CHECK, now)
                      .putBoolean(KEY_LAST_OK, false)
                      // v1.3.7 audit: remote/exception error text is cleaned and clipped before it
                      // is stored or shown on the card.
                      .putString(KEY_LAST_ERROR, Diagnostics.clip(r.error, 220))
                      .apply();
                } catch (RuntimeException ignored) {
                }
              } else {
                final String current = currentVersion(app);
                newer = AppUpdater.isNewer(current, r.release.version);
                ok = true;
                release = r.release;
                AppUpdater.Asset apkAsset = AppUpdater.pickApkAsset(r.release, r.release.version);
                long apkSize = apkAsset == null ? 0L : apkAsset.size;
                try {
                  prefs(app)
                      .edit()
                      .putLong(KEY_LAST_CHECK, now)
                      .putString(KEY_LATEST_VERSION, r.release.version)
                      .putString(KEY_LATEST_NAME, r.release.name)
                      .putString(KEY_LATEST_BODY, r.release.body)
                      .putString(KEY_LATEST_URL, r.release.htmlUrl)
                      .putLong(KEY_LATEST_SIZE, apkSize)
                      .putBoolean(KEY_AVAILABLE, newer)
                      .putBoolean(KEY_LAST_OK, true)
                      .putString(KEY_LAST_ERROR, "")
                      .apply();
                } catch (RuntimeException ignored) {
                }
              }
            } catch (Throwable t) {
              // v1.3.8 audit: a failure inside the success branch must not leave ok=true with a
              // release/error mix — reset the delivered outcome to a plain failed check.
              elapsedMs =
                  UpdateHistory.cleanElapsed((System.nanoTime() - startNanos) / 1_000_000L);
              ok = false;
              release = null;
              newer = false;
              error = t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage();
              recordAt = System.currentTimeMillis();
              // v1.3.3 audit: an unexpected runtime failure must also record the failed check
              // time/ok flag, otherwise the retry interval never starts and every launch would
              // immediately re-run the check.
              try {
                prefs(app)
                  .edit()
                  .putLong(KEY_LAST_CHECK, recordAt)
                  .putBoolean(KEY_LAST_OK, false)
                  .putString(KEY_LAST_ERROR, Diagnostics.clip(error, 220))
                  .apply();
              } catch (RuntimeException ignored) {
              }
            }
            // v1.3.7: every result (manual, launch popup, silent daily, check-then-install and
            // runtime failure) is appended to the five-line UpdateHistory in the same worker,
            // before delivery. The stored string is re-read (bounded JSON, damaged = empty).
            // v1.3.10: the check's elapsed ms is stored in the same record.
            try {
              synchronized (CHECK_HISTORY_LOCK) {
              SharedPreferences sp = prefs(app);
              sp.edit()
                  .putString(
                      KEY_CHECK_HISTORY,
                      UpdateHistory.append(
                          safeStringPref(sp, KEY_CHECK_HISTORY, ""),
                          ok,
                          recordAt,
                          ok ? "" : error,
                          elapsedMs))
                  .apply();
              }
            } catch (RuntimeException ignored) {
            }
            // v1.1.7: the flight stays adoptable (DELIVERING) until the main-thread take, so a
            // screen recreated between the end of the fetch and this delivery still gets it.
            CHECK.complete();
            final boolean fOk = ok;
            final AppUpdater.ReleaseInfo fRelease = release;
            final boolean fNewer = newer;
            final String fError = error;
            try {
              MAIN.post(
                new Runnable() {
                  @Override
                  public void run() {
                    final CheckCallback target;
                    synchronized (CHECK_LOCK) {
                      target = CHECK.take();
                      checkAdoptable = false;
                    }
                    if (target != null) target.onChecked(fOk, fRelease, fNewer, fError);
                  }
                });
            } catch (RuntimeException e) {
              // v1.3.11 audit (PayCal v0.5.5 parity): if the main looper rejects the delivery,
              // release the slot instead of leaving it DELIVERING forever (no take() ever runs).
              synchronized (CHECK_LOCK) {
                CHECK.reset();
                checkAdoptable = false;
              }
            }
          }
        });
    } catch (RuntimeException e) {
      // v1.3.11 audit (PadFont v1.3.8 · PayCal v0.5.5 parity): a rejected execute() (shutdown or
      // exhausted queue) used to leave CHECK RUNNING and every screen stuck in "확인 중…".
      // Release the slot and report a failed check on the main thread.
      synchronized (CHECK_LOCK) {
        CHECK.reset();
        checkAdoptable = false;
      }
      final String err = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
      Runnable fail =
          new Runnable() {
            @Override
            public void run() {
              try {
                cb.onChecked(false, null, false, err);
              } catch (RuntimeException ignored) {
              }
            }
          };
      try {
        if (Looper.myLooper() == Looper.getMainLooper()) fail.run();
        else MAIN.post(fail);
      } catch (RuntimeException ignored) {
      }
    }
  }

  // ---------------------------------------------------------------- download + verify

  /**
   * Downloads the release APK, resolves the expected SHA-256 (API digest or the .sha256 asset),
   * verifies it, and writes the verified bytes to {@code cache/updates/PadCTS-<version>.apk}.
   * Nothing is written before the SHA-256 matches.
   *
   * <p>v1.3.12: the APK goes through {@link AppUpdater#downloadVerified} — up to 3 tries
   * (800/1,600 ms), a 3-minute budget, Content-Length pre-check (64 MB), short-read retry, ENOSPC
   * immediate stop, SHA-256 + APK structure verification on the {@code .part} and an atomic
   * rename. Retry progress reaches the screen owning the callback and [다운로드 취소] interrupts
   * the worker ({@link #cancelDownload}); the worker clears the interrupt flag in its finally.
   */
  static void downloadAndVerify(
      final Context c, final AppUpdater.ReleaseInfo release, final String version, final DownloadCallback cb) {
    final Context app = c.getApplicationContext();
    // v1.1.5: record the in-flight download before the background work starts, so a screen
    // recreated while it runs can adopt the completion callback (see adoptDownload).
    // v1.1.7: one download at a time — a duplicate request hands its callback over instead of
    // queuing a second transfer that would deliver its result to the wrong callback.
    // v1.3.16 audit: begin() and the flag reset share CANCEL_LOCK with cancelDownload(), so a
    // cancel landing right after begin() can never be wiped by this reset.
    synchronized (CANCEL_LOCK) {
      if (!DOWNLOAD.begin(cb)) {
        DOWNLOAD.adopt(cb);
        return;
      }
      downloadCancelRequested = false;
      downloadCanceling = false;
    }
    // v1.3.13: a new download starts from zero bytes (no stale 100% from the previous one).
    resetDownloadProgress();
    try {
      NET.execute(
        new Runnable() {
          @Override
          public void run() {
            final Thread self = Thread.currentThread();
            synchronized (CANCEL_LOCK) {
              downloadWorker = self;
              if (downloadCancelRequested) {
                // v1.3.12: a cancel that landed before this worker started is honoured here.
                downloadCancelRequested = false;
                self.interrupt();
              }
            }
            // v1.1.6: the whole task is wrapped so EVERY exit path — including an unchecked
            // failure in asset selection, the SHA downloads or the store step — goes through
            // deliver() once. Before, a Throwable outside the inner try never called back and
            // left the download slot busy forever (a recreated screen showed "downloading…" and
            // every button stayed disabled until the app was restarted).
            boolean ok = false;
            String outFile = null;
            String sha = null;
            String reasonKey = null;
            String detail = null;
            // v1.3.15: monotonic download duration in ms (System.nanoTime around the retry core).
            long elapsedMs = 0L;
            // v1.3.17 (SmoothOS v0.5.5 · PayCal v0.6.1 parity): expected / received SHA-256 hex of a
            // digest disagreement or file hash mismatch, for the failure detail's prefix line.
            String shaExpected = "";
            String shaActual = "";
            try {
              final AppUpdater.Asset apk = AppUpdater.pickApkAsset(release, version);
              if (apk == null || apk.url.isEmpty()) {
                reasonKey = "update_download_failed";
                detail = "APK asset not found";
              } else {
                // v1.3.12: resolve the expected SHA-256 BEFORE downloading the APK — the API
                // digest and the release's .sha256 asset are independent and, when both exist,
                // they must agree before a byte of the APK is fetched (the fallback path has no
                // API digest, so the .sha256 asset is its only source).
                String apiDigest = AppUpdater.expectedSha(apk, null);
                String shaFileText = null;
                AppUpdater.Asset shaAsset = AppUpdater.pickShaAsset(release, apk);
                if (shaAsset != null && !shaAsset.url.isEmpty()) {
                  byte[] shaBytes = AppUpdater.downloadBytes(shaAsset.url);
                  if (shaBytes != null) {
                    shaFileText =
                        new String(shaBytes, java.nio.charset.Charset.forName("UTF-8"));
                  }
                }
                String expected = AppUpdater.reconcileSha(apiDigest, shaFileText);
                if (expected == null) {
                  // v1.3.17 (SmoothOS v0.5.6 parity): the API digest and the published .sha256 asset
                  // disagreeing is its own failure (digest-disagree) with both published prefixes,
                  // separate from a downloaded file whose actual SHA-256 did not match.
                  String fromApi = AppUpdater.sha256Digest(apk.digest);
                  // v1.3.18 (SmoothOS v0.5.7 parity): a fetched .sha256 asset whose own content is
                  // damaged keeps its cause (len65 · name · two · empty · format) in the token
                  // "sha-asset:<cause>" — the checksum file is damaged, not the downloaded APK.
                  AppUpdater.ShaAsset parsedSha = AppUpdater.parseSha256Asset(shaFileText);
                  String fromFile = parsedSha.digest;
                  if (fromApi != null && fromFile != null && !fromApi.equals(fromFile)) {
                    reasonKey = "update_digest_failed";
                    detail = "digest-disagree";
                    shaExpected = fromApi;
                    shaActual = fromFile;
                  } else if (fromApi == null
                      && shaFileText != null
                      && !parsedSha.ok()
                      && !parsedSha.cause.isEmpty()) {
                    reasonKey = "update_sha_asset_failed";
                    detail = AppUpdater.SHA_ASSET + ":" + parsedSha.cause;
                  } else {
                    reasonKey = "update_sha_failed";
                    detail = "no usable SHA-256";
                  }
                } else {
                  final String fileName =
                      AppUpdater.apkFileName(version.isEmpty() ? release.version : version);
                  // v1.3.15: measure the download with the monotonic clock — includes retries and
                  // their pauses, unaffected by a wall-clock change.
                  final long dlStartNanos = System.nanoTime();
                  try {
                    // v1.3.12: file-based retry core — up to 3 tries (800/1,600 ms), 3-minute
                    // budget, .part SHA-256 + APK check and an atomic rename. A failed try leaves
                    // no .part and keeps the previously verified pending APK untouched.
                    AppUpdater.downloadVerified(
                        apk.url,
                        UpdateProvider.updatesDir(app),
                        fileName,
                        expected,
                        apk.size,
                        new AppUpdater.RetryListener() {
                          @Override
                          public void onRetry(int retry, int totalRetries) {
                            // v1.3.13: the retry number and the zeroed byte progress change in
                            // one snapshot before the UI hears about it.
                            noteDownloadRetry(retry, totalRetries);
                            deliverRetry(retry, totalRetries);
                          }
                        },
                        new AppUpdater.ProgressListener() {
                          @Override
                          public void onProgress(long bytesRead, long total) {
                            noteDownloadProgress(bytesRead, total);
                            deliverProgress(bytesRead, total);
                          }
                        });
                    // v1.3.12 audit: a damaged prefs file throwing on edit() must not turn a
                    // verified download into a failure — the APK is already committed.
                    try {
                      prefs(app)
                          .edit()
                          .putString(KEY_PENDING_APK, fileName)
                          .putString(KEY_PENDING_SHA, expected)
                          .apply();
                    } catch (RuntimeException ignored) {
                    }
                    ok = true;
                    outFile = fileName;
                    sha = expected;
                    // v1.3.19: a freshly verified pending APK invalidates the old SHA cache entry.
                    // v1.3.20: …and the old signer fingerprint/state cache entry.
                    // v1.3.21: …and the old manifest metadata cache entry.
                    // v1.3.22: …and the old install-compatibility cache entry.
                    pendingSignerCache.clear();
                    pendingMetaCache.clear();
                    pendingInstallCache.clear();
                    pendingShaCache.clear();
                  } catch (java.io.IOException e) {
                    final String msg =
                        e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                    // v1.3.17 (SmoothOS v0.5.6 parity): a downloaded file whose actual SHA-256 did
                    // not match is the checksum failure (result code sha), not a generic failure,
                    // and carries both digests for the detail dialog.
                    boolean shaMismatch =
                        "SHA-256 mismatch".equals(msg)
                            || e instanceof AppUpdater.Sha256MismatchException;
                    if (e instanceof AppUpdater.Sha256MismatchException) {
                      AppUpdater.Sha256MismatchException sm =
                          (AppUpdater.Sha256MismatchException) e;
                      shaExpected = sm.expectedSha;
                      shaActual = sm.actualSha;
                    }
                    // v1.3.12: a user cancel is not an error, and a full cache volume gets its
                    // own storage sentence instead of the raw OS text.
                    if (AppUpdater.isInterruptError(msg)) {
                      reasonKey = "update_download_canceled";
                      detail = msg;
                    } else if (AppUpdater.isSpaceFailure(msg)) {
                      reasonKey = "update_download_space";
                      detail = msg;
                    } else if (shaMismatch) {
                      reasonKey = "update_sha_failed";
                      detail = msg;
                    } else {
                      reasonKey = "update_download_failed";
                      detail = msg;
                    }
                  } finally {
                    // v1.3.15: record the monotonic duration on every exit (success, failure, cancel).
                    elapsedMs = UpdateProgress.elapsedMs(dlStartNanos, System.nanoTime());
                  }
                }
              }
            } catch (Throwable t) {
              ok = false;
              outFile = null;
              sha = null;
              shaExpected = "";
              shaActual = "";
              reasonKey = "update_download_failed";
              detail = t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage();
            } finally {
              // v1.3.12: clear the interrupt flag so the pooled worker thread stays reusable.
              // v1.3.16 audit (PayCal v0.6.0 · SmoothOS v0.5.4 parity): only this worker clears
              // its own thread reference; the cancel flags are cleared in deliver() under
              // CANCEL_LOCK so an old worker can never wipe a newer download's cancel request,
              // and a screen recreated just before delivery still sees CANCEL_TOO_LATE.
              Thread.interrupted();
              if (downloadWorker == self) downloadWorker = null;
            }
            // v1.3.13: remember the last download outcome for the diagnostics report (time,
            // result code, file, cleaned reason). A damaged prefs file must not turn the
            // already-decided result into a failure — the write is guarded like the pending one.
            // v1.3.14: the same edit appends the outcome to the structured three-record download
            // history (result · time · file · reason) shown on the card and in the report.
            // v1.3.15 audit: one finish timestamp for both the single keys and the history record
            // (two System.currentTimeMillis() calls could differ by a millisecond).
            // v1.3.16 audit: the history read-modify-write and clearDownloadHistory() hold
            // DOWNLOAD_HISTORY_LOCK so a clear can never be undone by a concurrent append.
            try {
              synchronized (DOWNLOAD_HISTORY_LOCK) {
                SharedPreferences sp = prefs(app);
                final long finishedAt = System.currentTimeMillis();
                sp.edit()
                    .putLong(KEY_LAST_DL_AT, finishedAt)
                    .putString(KEY_LAST_DL_RESULT, ok ? "ok" : downloadResultCode(reasonKey))
                    .putString(KEY_LAST_DL_FILE, outFile == null ? "" : outFile)
                    .putString(
                        KEY_LAST_DL_DETAIL,
                        detail == null ? "" : Diagnostics.clip(detail, 200))
                    .putString(
                        KEY_DOWNLOAD_HISTORY,
                        DownloadHistory.append(
                            safeStringPref(sp, KEY_DOWNLOAD_HISTORY, ""),
                            ok ? "ok" : downloadResultCode(reasonKey),
                            finishedAt,
                            elapsedMs,
                            outFile == null ? "" : outFile,
                            detail == null ? "" : detail,
                            shaExpected,
                            shaActual))
                    .apply();
              }
            } catch (RuntimeException ignored) {
            }
            resetDownloadProgress();
            deliver(cb, ok, outFile, sha, reasonKey, detail);
          }
        });
    } catch (RuntimeException e) {
      // v1.3.11 audit (PadFont v1.3.8 · PayCal v0.5.5 parity): a rejected download queue must not
      // leave DOWNLOAD busy forever (every later tap ignored) — reset the slot and report it.
      synchronized (CANCEL_LOCK) {
        DOWNLOAD.reset();
        downloadCancelRequested = false;
        downloadCanceling = false;
        downloadWorker = null;
      }
      final String msg = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
      deliver(cb, false, null, null, "update_download_failed", msg);
    }
  }

  /**
   * v1.3.12: posts a retry-progress update ("다시 시도 1/2") to whichever screen owns the download
   * callback right now. A rejected main-thread post is ignored — it must not affect the download.
   */
  private static void deliverRetry(final int retry, final int totalRetries) {
    try {
      MAIN.post(
          new Runnable() {
            @Override
            public void run() {
              DownloadCallback target = DOWNLOAD.peek();
              if (target != null) target.onDownloadRetry(retry, totalRetries);
            }
          });
    } catch (RuntimeException ignored) {
    }
  }

  /**
   * v1.3.13: posts a throttled progress update to whichever screen owns the download callback
   * right now (a recreated screen adopted it). A rejected main-thread post is ignored.
   */
  private static void deliverProgress(final long bytesRead, final long totalBytes) {
    try {
      MAIN.post(
          new Runnable() {
            @Override
            public void run() {
              DownloadCallback target = DOWNLOAD.peek();
              if (target != null) target.onDownloadProgress(bytesRead, totalBytes);
            }
          });
    } catch (RuntimeException ignored) {
    }
  }

  /** v1.3.13: short result code stored for the diagnostics report (ok · canceled · space · sha · failed). */
  private static String downloadResultCode(String reasonKey) {
    if ("update_download_canceled".equals(reasonKey)) return "canceled";
    if ("update_download_space".equals(reasonKey)) return "space";
    if ("update_sha_failed".equals(reasonKey)
        || "update_digest_failed".equals(reasonKey)
        || "update_sha_asset_failed".equals(reasonKey)) {
      return "sha";
    }
    return "failed";
  }

  /** v1.3.13: the stored last-download outcome (time, result code, file, cleaned reason). */
  static final class LastDownload {
    final long atMs;
    final String result;
    final String file;
    final String detail;

    LastDownload(long atMs, String result, String file, String detail) {
      this.atMs = atMs;
      this.result = result == null ? "" : result;
      this.file = file == null ? "" : file;
      this.detail = detail == null ? "" : detail;
    }
  }

  /**
   * v1.3.13: the last download outcome from the prefs, or null when none was recorded yet (or
   * the stored value is damaged: time 0, unknown code). Type-safe reads only.
   */
  static LastDownload lastDownload(Context c) {
    SharedPreferences p = prefs(c);
    long at = safeLongPref(p, KEY_LAST_DL_AT, 0L);
    String result = safeStringPref(p, KEY_LAST_DL_RESULT, "");
    if (at <= 0L || at > UpdateHistory.MAX_TIME_MS) return null;
    if (!"ok".equals(result)
        && !"canceled".equals(result)
        && !"space".equals(result)
        && !"sha".equals(result)
        && !"failed".equals(result)) {
      return null;
    }
    return new LastDownload(
        at,
        result,
        safeStringPref(p, KEY_LAST_DL_FILE, ""),
        safeStringPref(p, KEY_LAST_DL_DETAIL, ""));
  }

  /**
   * v1.3.14: the recent download records (newest first, at most 3) for the UPDATE card and the
   * diagnostics report. An install upgraded from v1.3.13 has only the single last-download keys,
   * so those seed the first record until the next download writes the structured history. A
   * damaged history pref reads as empty.
   */
  static List<DownloadHistory.Record> downloadHistory(Context c) {
    List<DownloadHistory.Record> list =
        DownloadHistory.parse(safeStringPref(prefs(c), KEY_DOWNLOAD_HISTORY, ""));
    if (!list.isEmpty()) return list;
    LastDownload last = lastDownload(c);
    if (last == null) return list;
    List<DownloadHistory.Record> one = new java.util.ArrayList<>();
    one.add(new DownloadHistory.Record(last.result, last.atMs, last.file, last.detail));
    return one;
  }

  /**
   * v1.3.14: [기록 비우기] for the download history — clears the stored records and the legacy
   * v1.3.13 single keys (otherwise the last record would come back through the migration
   * fallback). The pending APK and the check history stay untouched; a damaged prefs file is
   * guarded like every other update pref write.
   */
  static void clearDownloadHistory(Context c) {
    synchronized (DOWNLOAD_HISTORY_LOCK) {
      try {
        SharedPreferences sp = prefs(c);
        String raw = safeStringPref(sp, KEY_DOWNLOAD_HISTORY, "");
        String snapshot = "";
        int n = 0;
        List<DownloadHistory.Record> hist = DownloadHistory.parse(raw);
        if (!hist.isEmpty()) {
          snapshot = raw;
          n = hist.size();
        } else {
          // v1.3.22: a v1.3.13 install whose only record comes from the legacy single keys —
          // serialize that record so undo restores it through the structured history.
          LastDownload last = lastDownload(c);
          if (last != null) {
            snapshot =
                DownloadHistory.append("", last.result, last.atMs, last.file, last.detail);
            n = DownloadHistory.parse(snapshot).size();
          }
        }
        clearedDownloadSnapshot = snapshot;
        clearedDownloadCount = n;
      } catch (RuntimeException ignored) {
      }
      try {
        prefs(c)
            .edit()
            .remove(KEY_DOWNLOAD_HISTORY)
            .remove(KEY_LAST_DL_AT)
            .remove(KEY_LAST_DL_RESULT)
            .remove(KEY_LAST_DL_FILE)
            .remove(KEY_LAST_DL_DETAIL)
            .apply();
      } catch (RuntimeException ignored) {
      }
    }
  }

  /**
   * v1.3.22 (PayCal v0.6.6 parity): restores the download history cleared just now — exactly
   * once. The snapshot is consumed on the first call. If a new download record arrived in
   * between (the current history is no longer empty) nothing is overwritten and 0 is returned;
   * otherwise the cleared raw JSON is stored back and the restored count is returned.
   */
  static int undoClearDownloadHistory(Context c) {
    synchronized (DOWNLOAD_HISTORY_LOCK) {
      String snapshot = clearedDownloadSnapshot;
      int count = clearedDownloadCount;
      clearedDownloadSnapshot = "";
      clearedDownloadCount = 0;
      if (snapshot.isEmpty() || count <= 0) return 0;
      try {
        if (!downloadHistory(c).isEmpty()) return 0;
        prefs(c).edit().putString(KEY_DOWNLOAD_HISTORY, snapshot).apply();
        return DownloadHistory.parse(snapshot).size();
      } catch (RuntimeException ignored) {
        return 0;
      }
    }
  }

  /**
   * v1.3.24 (PadGuard v0.3.14 parity): the one-shot download-history undo still applies — the
   * stash holds records, its count is positive and no new download record filled the stored
   * history in between. Returns the restored count for the [되돌리기] confirmation, or 0.
   * Checked under {@code DOWNLOAD_HISTORY_LOCK} like the clear and undo themselves.
   */
  static int undoableDownloadHistoryCount(Context c) {
    synchronized (DOWNLOAD_HISTORY_LOCK) {
      try {
        SharedPreferences sp = prefs(c);
        if (!DownloadHistory.canUndo(
            clearedDownloadSnapshot,
            clearedDownloadCount,
            safeStringPref(sp, KEY_DOWNLOAD_HISTORY, ""))) {
          return 0;
        }
        if (!downloadHistory(c).isEmpty()) return 0;
        return clearedDownloadCount;
      } catch (RuntimeException e) {
        return 0;
      }
    }
  }

  private static void deliver(
      final DownloadCallback cb,
      final boolean ok,
      final String fileName,
      final String sha,
      final String reasonKey,
      final String detail) {
    // v1.1.7: the background work is done but the flight stays busy (DELIVERING) until the
    // main-thread delivery runs, so a screen recreated in that window can still adopt it and
    // the result reaches the current screen instead of the destroyed activity's callback.
    synchronized (CANCEL_LOCK) {
      // v1.3.16 audit (PadRemote v0.1.32 parity): complete() and the cancel-flag clear happen
      // together under the cancel lock, so a [다운로드 취소] racing the completion either wins
      // (handled as CANCEL_TOO_LATE) or is refused — downloadCanceling can never stay stuck
      // true after the result is delivered.
      downloadCancelRequested = false;
      downloadCanceling = false;
      DOWNLOAD.complete();
    }
    try {
      MAIN.post(
          new Runnable() {
            @Override
            public void run() {
              DownloadCallback target = DOWNLOAD.take();
              if (target == null) target = cb;
              if (target != null) target.onDownloaded(ok, fileName, sha, reasonKey, detail);
            }
          });
    } catch (RuntimeException e) {
      // v1.3.11 audit (PayCal v0.5.5 parity): a rejected main-thread post clears the slot so a
      // later download is not refused with "이미 다운로드 중".
      synchronized (CANCEL_LOCK) {
        DOWNLOAD.reset();
        downloadCancelRequested = false;
        downloadCanceling = false;
      }
    }
  }

  // ---------------------------------------------------------------- signer compatibility

  /**
   * Compares the signing certificates of the installed app with a downloaded update APK
   * (v1.1.1). A different key means Android refuses the overwrite
   * (INSTALL_FAILED_UPDATE_INCOMPATIBLE), e.g. when a re-signed build was installed; the screen
   * then explains that the app must be uninstalled and installed fresh instead of failing in the
   * system installer with a cryptic error.
   */
  /**
   * v1.3.20 (PadFont v1.3.17 · PayCal v0.6.4 parity): the pending APK's signer match state and
   * short signing-key fingerprint from {@link AppUpdater.SignerCache} — path · size · modified
   * time keyed, so redrawing the card reuses the remembered result instead of reading the archive
   * through PackageManager again. A missing, unsafe or non-regular file is never cached and
   * returns an unknown state with an empty fingerprint. Both values come from one archive read on
   * a cache miss.
   */
  static AppUpdater.SignerCache.Entry pendingSignerInfo(Context c, String fileName) {
    if (c == null || !UpdateProvider.isSafeName(fileName)) {
      return new AppUpdater.SignerCache.Entry("", SIGNER_UNKNOWN);
    }
    File f = new File(UpdateProvider.updatesDir(c), fileName);
    if (pendingSignerCache.matches(f)) {
      return new AppUpdater.SignerCache.Entry(
          pendingSignerCache.fingerprint(), pendingSignerCache.state());
    }
    if (AppUpdater.isSymlink(f) || !AppUpdater.isRegularNoFollow(f)) {
      pendingSignerCache.clear();
      pendingMetaCache.clear();
      pendingInstallCache.clear();
      return new AppUpdater.SignerCache.Entry("", SIGNER_UNKNOWN);
    }
    // v1.3.21: one archive read refreshes the signer cache and, when it was missing, the
    // metadata cache too — a pendingMeta() call right after this is a cache hit, not a second
    // PackageManager archive read (PadFont v1.3.18 parity).
    PendingArchive archive = readPendingArchive(c, f);
    pendingSignerCache.store(f, archive.fingerprint, archive.signerState);
    if (!pendingMetaCache.matches(f) || pendingMetaCache.meta() == null) {
      pendingMetaCache.store(f, archive.meta);
    }
    if (!pendingInstallCache.matches(f)) {
      pendingInstallCache.store(f, archive.install);
    }
    return new AppUpdater.SignerCache.Entry(
        pendingSignerCache.fingerprint(), pendingSignerCache.state());
  }

  static int signerState(Context c, String fileName) {
    return pendingSignerInfo(c, fileName).state;
  }

  private static String[] installedSignerDigests(Context c) {
    try {
      PackageManager pm = c.getPackageManager();
      PackageInfo info =
          Build.VERSION.SDK_INT >= 33
              ? pm.getPackageInfo(
                  c.getPackageName(),
                  PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES))
              : pm.getPackageInfo(c.getPackageName(), PackageManager.GET_SIGNING_CERTIFICATES);
      return signerDigests(info);
    } catch (PackageManager.NameNotFoundException | RuntimeException e) {
      return null;
    }
  }

  private static PackageInfo archiveSignerInfo(Context c, File apk) {
    try {
      PackageManager pm = c.getPackageManager();
      return Build.VERSION.SDK_INT >= 33
          ? pm.getPackageArchiveInfo(
              apk.getAbsolutePath(),
              PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES))
          : pm.getPackageArchiveInfo(apk.getAbsolutePath(), PackageManager.GET_SIGNING_CERTIFICATES);
    } catch (RuntimeException e) {
      return null;
    }
  }

  private static String[] signerDigests(PackageInfo info) {
    if (info == null || info.signingInfo == null) return null;
    // v1.1.2: a rotated signing key keeps its lineage in getSigningCertificateHistory(); a
    // multi-signer APK has no single history and uses getApkContentsSigners(). Same rule as
    // PadFont's InstallCheck, and since v1.1.3 both apps compare the history as a set the
    // installed signers must be covered by (a rotation lineage keeps the previous key).
    Signature[] signers =
        info.signingInfo.hasMultipleSigners()
            ? info.signingInfo.getApkContentsSigners()
            : info.signingInfo.getSigningCertificateHistory();
    if (signers == null || signers.length == 0) {
      signers = info.signingInfo.getApkContentsSigners();
    }
    if (signers == null || signers.length == 0) return null;
    String[] out = new String[signers.length];
    for (int i = 0; i < signers.length; i++) {
      out[i] = AppUpdater.sha256Hex(signers[i].toByteArray());
    }
    return out;
  }

  /**
   * v1.3.4 (SmoothOS v0.4.3 cross-patch): the installed app's signer cannot change while this
   * process lives (reinstalling kills the process), so a successful non-empty fingerprint is
   * cached for the process lifetime instead of re-querying PackageManager on every re-render.
   * Failures and empty reads are NOT cached, so a transient failure is retried next time.
   */
  private static volatile String installedFingerprintCache = "";

  /**
   * v1.3.2: short fingerprint (first 8…last 6 hex) of the installed app's signing certificate —
   * the release key future updates must match to overwrite in place. "" when unknown.
   */
  static String installedSignerFingerprint(Context c) {
    String cached = installedFingerprintCache;
    if (!cached.isEmpty()) return cached;
    try {
      PackageManager pm = c.getPackageManager();
      PackageInfo info =
          Build.VERSION.SDK_INT >= 33
              ? pm.getPackageInfo(
                  c.getPackageName(),
                  PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES))
              : pm.getPackageInfo(c.getPackageName(), PackageManager.GET_SIGNING_CERTIFICATES);
      String fp = currentSignerFingerprint(info);
      if (!fp.isEmpty()) installedFingerprintCache = fp;
      return fp;
    } catch (PackageManager.NameNotFoundException | RuntimeException e) {
      return "";
    }
  }

  /** v1.3.2: short fingerprint of a verified pending APK's signing certificate, or "". */
  static String pendingSignerFingerprint(Context c, String fileName) {
    return pendingSignerInfo(c, fileName).fingerprint;
  }

  /**
   * v1.3.22 (PadFont v1.3.19 parity): the installed app's canonical signing-certificate
   * fingerprints (the comma-joined form {@link InstallCheck} compares), read once per process.
   */
  private static volatile String installedSignerFingerprintsCache = "";

  static String installedSignerFingerprints(Context c) {
    String cached = installedSignerFingerprintsCache;
    if (!cached.isEmpty()) return cached;
    String[] d = installedSignerDigests(c);
    if (d == null) return "";
    String fps = InstallCheck.normalizeFingerprints(d);
    if (!fps.isEmpty()) installedSignerFingerprintsCache = fps;
    return fps;
  }

  /**
   * v1.3.22: the installed app's versionCode (0 when unreadable) for the downgrade check.
   * v1.3.25 audit (PadRemote v0.1.41 parity): remembered for the process lifetime — the value can
   * change only after an update is installed (which ends the process), and the waiting-APK
   * compatibility notice now reads it on every card render.
   */
  private static volatile long installedVersionCodeCache = 0L;

  static long installedVersionCode(Context c) {
    long cached = installedVersionCodeCache;
    if (cached > 0L) return cached;
    try {
      PackageManager pm = c.getPackageManager();
      PackageInfo info =
          Build.VERSION.SDK_INT >= 33
              ? pm.getPackageInfo(c.getPackageName(), PackageManager.PackageInfoFlags.of(0))
              : pm.getPackageInfo(c.getPackageName(), 0);
      long code = Build.VERSION.SDK_INT >= 28 ? info.getLongVersionCode() : info.versionCode;
      if (code > 0L) installedVersionCodeCache = code;
      return code;
    } catch (PackageManager.NameNotFoundException | RuntimeException e) {
      return 0L;
    }
  }

  /** The certificate that signed the APK contents (current signer), short fingerprint or "". */
  private static String currentSignerFingerprint(PackageInfo info) {
    if (info == null || info.signingInfo == null) return "";
    Signature[] signers = info.signingInfo.getApkContentsSigners();
    if (signers == null || signers.length == 0) {
      signers = info.signingInfo.getSigningCertificateHistory();
    }
    if (signers == null || signers.length == 0) return "";
    return AppUpdater.shortFingerprint(AppUpdater.sha256Hex(signers[0].toByteArray()));
  }

  // ---------------------------------------------------------------- install

  /** True when the user already allowed PadCTS to open APK install screens. */
  static boolean canInstall(Context c) {
    if (Build.VERSION.SDK_INT < 26) return true;
    try {
      return c.getPackageManager().canRequestPackageInstalls();
    } catch (RuntimeException e) {
      return false;
    }
  }

  /** Opens Settings → Install unknown apps → PadCTS (falls back to app details). */
  static boolean openInstallPermissionSettings(Context c) {
    String pkg = c.getPackageName();
    try {
      Intent i = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES);
      i.setData(Uri.parse("package:" + pkg));
      i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      c.startActivity(i);
      return true;
    } catch (RuntimeException e) {
      try {
        Intent fallback = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        fallback.setData(Uri.parse("package:" + pkg));
        fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        c.startActivity(fallback);
        return true;
      } catch (RuntimeException ignored) {
        return false;
      }
    }
  }

  /**
   * Opens the system APK install screen for the verified APK via ACTION_VIEW with a temporary
   * read grant on the app-private ContentProvider Uri. Returns false when no handler exists.
   */
  static boolean launchInstall(Context c, String fileName) {
    if (!UpdateProvider.isSafeName(fileName)) return false;
    File f = new File(UpdateProvider.updatesDir(c), fileName);
    if (AppUpdater.isSymlink(f) || !AppUpdater.isRegularNoFollow(f)) return false;
    try {
      Uri uri = UpdateProvider.uriFor(fileName);
      Intent i = new Intent(Intent.ACTION_VIEW);
      i.setDataAndType(uri, AppUpdater.APK_MIME);
      i.addFlags(
          Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
      // v1.1.2: the same URI in ClipData keeps the read grant with OEM installers that copy the
      // clip.
      i.setClipData(ClipData.newRawUri("apk", uri));
      // v1.1.6: start the install screen directly and catch ActivityNotFoundException. Since
      // Android 11 (targetSdk 35 here) Intent.resolveActivity() is filtered by package
      // visibility, so it can return null for the system installer even though startActivity()
      // opens it fine (Android's own guidance: invoke the intent and handle the exception). The
      // old resolveActivity gate could refuse a working install with "no installer".
      c.startActivity(i);
      // Keep the pending entry (and the verified file) so the Settings card can reopen the
      // install screen if the user backs out of it.
      return true;
    } catch (android.content.ActivityNotFoundException e) {
      return false;
    } catch (RuntimeException e) {
      return false;
    }
  }
}
