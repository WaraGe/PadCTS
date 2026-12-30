// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.File;
import java.io.FileNotFoundException;

/**
 * App-private ContentProvider for the in-app updater (v1.0.0).
 *
 * <p>Not exported and grants nothing globally: it can only serve a single validated file
 * directly inside the app's own {@code cache/updates/} directory whose name matches
 * {@code PadCTS-<version>.apk}. The install screen gets a temporary read grant through the
 * {@code ACTION_VIEW} intent ({@code FLAG_GRANT_READ_URI_PERMISSION}). No external storage,
 * no user files, no directory traversal.
 */
public final class UpdateProvider extends ContentProvider {

  /** Directory that holds downloaded update APKs (app cache only). */
  static File updatesDir(Context c) {
    return new File(c.getCacheDir(), "updates");
  }

  /** content://dev.warage.padcts.updates/<file name> for a validated APK in cache/updates. */
  static Uri uriFor(String fileName) {
    return new Uri.Builder()
        .scheme("content")
        .authority(AppUpdater.PROVIDER_AUTHORITY)
        .appendPath(fileName)
        .build();
  }

  /** True for a plain "PadCTS-….apk" file name (v1.2.5: the same single rule as AppUpdater). */
  static boolean isSafeName(String name) {
    return AppUpdater.isSafeApkName(name);
  }

  /**
   * Resolves the requested Uri to a real file inside {@code cache/updates/}, or null. The
   * canonical path check guarantees nothing outside that single directory can ever be served.
   */
  static File resolveApk(Context c, Uri uri) {
    if (c == null || uri == null) return null;
    String path = uri.getPath();
    if (path == null) return null;
    while (path.startsWith("/")) path = path.substring(1);
    if (path.isEmpty() || path.indexOf('/') >= 0) return null;
    if (!isSafeName(path)) return null;
    try {
      File dir = updatesDir(c).getCanonicalFile();
      File f = new File(dir, path).getCanonicalFile();
      if (!dir.equals(f.getParentFile())) return null;
      // v1.3.19 (PayCal v0.6.3 parity): never serve a symbolic link or special file planted in
      // cache/updates under an update APK name (getCanonicalFile already resolves a link's target,
      // so re-check the un-resolved entry itself with NOFOLLOW).
      File raw = new File(dir, path);
      if (AppUpdater.isSymlink(raw) || !AppUpdater.isRegularNoFollow(raw)) return null;
      if (!f.isFile()) return null;
      return f;
    } catch (Exception e) {
      return null;
    }
  }

  @Override
  public boolean onCreate() {
    return true;
  }

  @Override
  public Cursor query(
      Uri uri,
      String[] projection,
      String selection,
      String[] selectionArgs,
      String sortOrder) {
    Context c = getContext();
    File f = resolveApk(c, uri);
    if (f == null) return null;
    // v1.1.5: sanitize the caller's projection (drop null/blank column names, default to
    // _display_name + _size). Unknown columns such as _data stay in the cursor with a null value,
    // so a caller that asks for more columns than this provider serves still gets a valid rows
    // cursor instead of a MatrixCursor crash.
    String[] cols = AppUpdater.sanitizeProjection(projection);
    MatrixCursor cursor = new MatrixCursor(cols, 1);
    Object[] row = new Object[cols.length];
    for (int i = 0; i < cols.length; i++) {
      String col = cols[i];
      if (OpenableColumns.DISPLAY_NAME.equals(col)) row[i] = f.getName();
      else if (OpenableColumns.SIZE.equals(col)) row[i] = f.length();
      else row[i] = null;
    }
    cursor.addRow(row);
    return cursor;
  }

  @Override
  public String getType(Uri uri) {
    return resolveApk(getContext(), uri) == null ? null : AppUpdater.APK_MIME;
  }

  @Override
  public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
    File f = resolveApk(getContext(), uri);
    if (f == null) throw new FileNotFoundException("not an update APK");
    if (mode != null && mode.contains("w")) throw new SecurityException("read-only");
    return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
  }

  @Override
  public Uri insert(Uri uri, ContentValues values) {
    throw new UnsupportedOperationException("read-only provider");
  }

  @Override
  public int delete(Uri uri, String selection, String[] selectionArgs) {
    throw new UnsupportedOperationException("read-only provider");
  }

  @Override
  public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
    throw new UnsupportedOperationException("read-only provider");
  }
}
