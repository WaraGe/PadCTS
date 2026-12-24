// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import java.io.File;
import java.io.FileOutputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Android glue for the in-app updater (v1.0.0): SharedPreferences state, the background check
 * and download (delegated to the pure-Java {@link AppUpdater}), writing the verified APK into
 * {@code cache/updates/}, and opening the system install screen through {@link UpdateProvider}.
 *
 * <p>The update check runs on its own single background thread; every callback is posted back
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
  static final String KEY_AVAILABLE = "available";
  static final String KEY_SKIPPED_VERSION = "skipped_version";
  static final String KEY_LAST_ERROR = "last_error";
  static final String KEY_PENDING_APK = "pending_apk";
  static final String KEY_PENDING_SHA = "pending_sha";

  private static final ExecutorService NET = Executors.newSingleThreadExecutor();
  private static final Handler MAIN = new Handler(Looper.getMainLooper());

  interface CheckCallback {
    /** Called on the main thread. {@code release} is null when the check failed. */
    void onChecked(boolean ok, AppUpdater.ReleaseInfo release, boolean newer, String error);
  }

  interface DownloadCallback {
    /** Called on the main thread; {@code ok} false means failure with a localized reason key. */
    void onDownloaded(
        boolean ok, String fileName, String sha256, String reasonKey, String detail);
  }

  private static SharedPreferences prefs(Context c) {
    return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
  }

  // ---------------------------------------------------------------- state

  static long lastCheckedMs(Context c) {
    return prefs(c).getLong(KEY_LAST_CHECK, 0L);
  }

  static String latestVersion(Context c) {
    return prefs(c).getString(KEY_LATEST_VERSION, "");
  }

  static String latestName(Context c) {
    return prefs(c).getString(KEY_LATEST_NAME, "");
  }

  static String latestBody(Context c) {
    return prefs(c).getString(KEY_LATEST_BODY, "");
  }

  static String latestUrl(Context c) {
    return prefs(c).getString(KEY_LATEST_URL, "");
  }

  static boolean available(Context c) {
    return prefs(c).getBoolean(KEY_AVAILABLE, false);
  }

  static String lastError(Context c) {
    return prefs(c).getString(KEY_LAST_ERROR, "");
  }

  static String skippedVersion(Context c) {
    return prefs(c).getString(KEY_SKIPPED_VERSION, "");
  }

  static void skipVersion(Context c, String version) {
    prefs(c).edit().putString(KEY_SKIPPED_VERSION, version == null ? "" : version).apply();
  }

  static boolean shouldAutoCheck(Context c) {
    return AppUpdater.shouldAutoCheck(lastCheckedMs(c), System.currentTimeMillis());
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
    String name = prefs(c).getString(KEY_PENDING_APK, "");
    if (name.isEmpty() || !UpdateProvider.isSafeName(name)) return "";
    File f = new File(UpdateProvider.updatesDir(c), name);
    return f.isFile() ? name : "";
  }

  static String pendingSha(Context c) {
    return prefs(c).getString(KEY_PENDING_SHA, "");
  }

  // ---------------------------------------------------------------- check

  /**
   * Checks GitHub's latest release on a background thread and posts {@link CheckCallback} to the
   * main thread. A failed automatic check (offline / 403) is recorded quietly and returns ok=false.
   */
  static void check(final Context c, final CheckCallback cb) {
    final Context app = c.getApplicationContext();
    NET.execute(
        new Runnable() {
          @Override
          public void run() {
            final AppUpdater.CheckResult r = AppUpdater.fetchLatest();
            final long now = System.currentTimeMillis();
            if (!r.ok) {
              prefs(app)
                  .edit()
                  .putLong(KEY_LAST_CHECK, now)
                  .putString(KEY_LAST_ERROR, r.error)
                  .apply();
              MAIN.post(
                  new Runnable() {
                    @Override
                    public void run() {
                      if (cb != null) cb.onChecked(false, null, false, r.error);
                    }
                  });
              return;
            }
            final String current = currentVersion(app);
            final boolean newer = AppUpdater.isNewer(current, r.release.version);
            prefs(app)
                .edit()
                .putLong(KEY_LAST_CHECK, now)
                .putString(KEY_LATEST_VERSION, r.release.version)
                .putString(KEY_LATEST_NAME, r.release.name)
                .putString(KEY_LATEST_BODY, r.release.body)
                .putString(KEY_LATEST_URL, r.release.htmlUrl)
                .putBoolean(KEY_AVAILABLE, newer)
                .putString(KEY_LAST_ERROR, "")
                .apply();
            MAIN.post(
                new Runnable() {
                  @Override
                  public void run() {
                    if (cb != null) cb.onChecked(true, r.release, newer, null);
                  }
                });
          }
        });
  }

  // ---------------------------------------------------------------- download + verify

  /**
   * Downloads the release APK, resolves the expected SHA-256 (API digest or the .sha256 asset),
   * verifies it, and writes the verified bytes to {@code cache/updates/PadCTS-<version>.apk}.
   * Nothing is written before the SHA-256 matches.
   */
  static void downloadAndVerify(
      final Context c, final AppUpdater.ReleaseInfo release, final String version, final DownloadCallback cb) {
    final Context app = c.getApplicationContext();
    NET.execute(
        new Runnable() {
          @Override
          public void run() {
            final AppUpdater.Asset apk = AppUpdater.pickApkAsset(release, version);
            if (apk == null || apk.url.isEmpty()) {
              deliver(cb, false, null, null, "update_download_failed", "APK asset not found");
              return;
            }
            final byte[] bytes = AppUpdater.downloadBytes(apk.url);
            if (bytes == null || bytes.length == 0) {
              deliver(cb, false, null, null, "update_download_failed", "download failed");
              return;
            }
            String expected = AppUpdater.expectedSha(apk, null);
            if (expected == null) {
              AppUpdater.Asset shaAsset = AppUpdater.pickShaAsset(release, apk);
              if (shaAsset != null && !shaAsset.url.isEmpty()) {
                byte[] shaBytes = AppUpdater.downloadBytes(shaAsset.url);
                if (shaBytes != null) {
                  expected = AppUpdater.expectedSha(null, new String(shaBytes, java.nio.charset.Charset.forName("UTF-8")));
                }
              }
            }
            if (expected == null) {
              deliver(cb, false, null, null, "update_sha_failed", "no SHA-256 available");
              return;
            }
            if (!AppUpdater.verifySha256(bytes, expected)) {
              deliver(cb, false, null, null, "update_sha_failed", "SHA-256 mismatch");
              return;
            }
            final String fileName = AppUpdater.apkFileName(version.isEmpty() ? release.version : version);
            try {
              File dir = UpdateProvider.updatesDir(app);
              if (!dir.isDirectory() && !dir.mkdirs()) throw new java.io.IOException("cache dir");
              // Clean older downloads so only the current verified APK stays in cache/updates.
              File[] old = dir.listFiles();
              if (old != null) {
                for (File f : old) {
                  String n = f.getName();
                  if (!n.equals(fileName) && n.startsWith("PadCTS-") && n.endsWith(".apk")) {
                    //noinspection ResultOfMethodCallIgnored
                    f.delete();
                  }
                }
              }
              File tmp = new File(dir, fileName + ".part");
              FileOutputStream out = new FileOutputStream(tmp);
              try {
                out.write(bytes);
                out.getFD().sync();
              } finally {
                out.close();
              }
              File dest = new File(dir, fileName);
              if (dest.exists() && !dest.delete()) throw new java.io.IOException("old file");
              if (!tmp.renameTo(dest)) throw new java.io.IOException("rename failed");
              prefs(app)
                  .edit()
                  .putString(KEY_PENDING_APK, fileName)
                  .putString(KEY_PENDING_SHA, expected)
                  .apply();
              deliver(cb, true, fileName, expected, null, null);
            } catch (Exception e) {
              String msg = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
              deliver(cb, false, null, null, "update_download_failed", msg);
            }
          }
        });
  }

  private static void deliver(
      final DownloadCallback cb,
      final boolean ok,
      final String fileName,
      final String sha,
      final String reasonKey,
      final String detail) {
    MAIN.post(
        new Runnable() {
          @Override
          public void run() {
            if (cb != null) cb.onDownloaded(ok, fileName, sha, reasonKey, detail);
          }
        });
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
    if (!f.isFile()) return false;
    try {
      Uri uri = UpdateProvider.uriFor(fileName);
      Intent i = new Intent(Intent.ACTION_VIEW);
      i.setDataAndType(uri, AppUpdater.APK_MIME);
      i.addFlags(
          Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
      c.startActivity(i);
      // Keep the pending entry (and the verified file) so the Settings card can reopen the
      // install screen if the user backs out of it.
      return true;
    } catch (RuntimeException e) {
      return false;
    }
  }
}
