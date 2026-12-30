// SPDX-License-Identifier: GPL-3.0-only
// PadCTS v1.3.26 — cache/updates 저장 공간 정리 안내(받아 둔 업데이트 파일 + 오래된 .idsig/.part 잔존 용량을
// 십진 KB·MB로 보여 주고 원탭 정리) — NOFOLLOW·디렉터리 안전 — 순수 Java(Android 의존 없음).
// NextStop v0.1.42 · PadFont v1.3.23 · PadGuard v0.3.15 패리티.
package dev.warage.padcts;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * v1.3.26 (NextStop v0.1.42 · PadFont v1.3.23 · PadGuard v0.3.15 parity): finds leftover
 * {@code .idsig}/{@code .part} files in the app's {@code cache/updates} directory, reports their
 * size in decimal KB/MB and cleans them in one tap.
 *
 * <ul>
 *   <li>{@link #scan(File, String, long)} — returns the leftovers ordered by name. Only
 *       {@code PadCTS-*.apk.idsig} and {@code PadCTS-*.apk.part} are targets. The companions of
 *       the waiting APK ({@code <pending>.idsig} · {@code <pending>.part}) and a recent (younger
 *       than six hours, {@link AppUpdater#STALE_PART_AGE_MS}) {@code .part} are left alone so a
 *       running download never races the cleanup.</li>
 *   <li>Symbolic links are never followed (NOFOLLOW) — a link counts as 0 bytes and only the link
 *       itself is removed. Real directories and special files are neither counted nor deleted
 *       (directory safe). A directory that is itself a link or not a directory is never touched.</li>
 *   <li>{@link #clean(File, String, long)} — removes only what a fresh {@link #scan} still finds,
 *       and only when the entry is a link or a regular file (NOFOLLOW): the link/file itself is
 *       unlinked. Returns the removed count, freed bytes and failure count.</li>
 *   <li>{@link #spaceLine(boolean, long, int, long)} — the one caption line on the card,
 *       {@code 저장 공간 정리 · 받아 둔 업데이트 파일 695.45 KB · 오래된 .idsig/.part 2건 3.15 KB}.
 *       Decimal units only ({@link AppUpdater#formatBytes(long)}).</li>
 * </ul>
 */
public final class UpdateStorage {
  private UpdateStorage() {}

  /** Upper bound of directory entries inspected in one scan — a huge directory never stalls a render. */
  public static final int MAX_SCAN_FILES = 512;

  /** One leftover entry. {@code symlink} means the link itself (size 0); {@code part} marks `.part`. */
  public static final class Leftover {
    public final String name;
    public final long sizeBytes;
    public final boolean symlink;
    public final boolean part;

    Leftover(String name, long sizeBytes, boolean symlink, boolean part) {
      this.name = name;
      this.sizeBytes = sizeBytes;
      this.symlink = symlink;
      this.part = part;
    }
  }

  /** Result of a one-tap cleanup — removed count · freed bytes · failed count. */
  public static final class CleanResult {
    public final int removedCount;
    public final long freedBytes;
    public final int failedCount;

    public CleanResult(int removedCount, long freedBytes, int failedCount) {
      this.removedCount = Math.max(0, removedCount);
      this.freedBytes = Math.max(0L, freedBytes);
      this.failedCount = Math.max(0, failedCount);
    }
  }

  /**
   * Leftover {@code .idsig}/{@code .part} entries (ordered by name). A directory that is a link or
   * not a directory gives an empty list. Only an unsafe-name-safe {@code pendingFileName} protects
   * its companions.
   */
  public static List<Leftover> scan(File dir, String pendingFileName, long nowMs) {
    List<Leftover> out = new ArrayList<>();
    if (dir == null || AppUpdater.isSymlink(dir) || !dir.isDirectory()) {
      return Collections.unmodifiableList(out);
    }
    File[] files = dir.listFiles();
    if (files == null) return Collections.unmodifiableList(out);
    String keep = pendingFileName == null ? "" : pendingFileName;
    if (!keep.isEmpty() && !AppUpdater.isSafeApkName(keep)) keep = "";
    int seen = 0;
    for (File f : files) {
      if (f == null) continue;
      if (++seen > MAX_SCAN_FILES) break;
      boolean link = AppUpdater.isSymlink(f);
      // Directories and special files (FIFO etc.) are neither counted nor deleted. A link is seen
      // only as the link itself (NOFOLLOW).
      if (!link && !AppUpdater.isRegularNoFollow(f)) continue;
      String n = f.getName();
      if (!n.startsWith(AppUpdater.APK_PREFIX)) continue;
      boolean idsig = n.endsWith(AppUpdater.APK_SUFFIX + ".idsig");
      boolean part = n.endsWith(AppUpdater.APK_SUFFIX + ".part");
      if (!idsig && !part) continue;
      // A waiting APK's companion may be used by the pending install right now — keep it.
      if (!keep.isEmpty() && (n.equals(keep + ".idsig") || n.equals(keep + ".part"))) continue;
      if (part && !link) {
        // Leave a recent .part alone so the cleanup never races an in-flight download.
        long modified = f.lastModified();
        if (modified <= 0L || nowMs - modified < AppUpdater.STALE_PART_AGE_MS) continue;
      }
      long size = link ? 0L : AppUpdater.regularFileSizeNoFollow(f);
      out.add(new Leftover(n, Math.max(0L, size), link, part));
    }
    Collections.sort(out, new Comparator<Leftover>() {
      @Override
      public int compare(Leftover a, Leftover b) {
        return a.name.compareTo(b.name);
      }
    });
    return Collections.unmodifiableList(out);
  }

  /** Total bytes of the leftover list (for the decimal size label). Null counts as 0. */
  public static long totalBytes(List<Leftover> leftovers) {
    if (leftovers == null) return 0L;
    long sum = 0L;
    for (Leftover l : leftovers) {
      if (l == null) continue;
      sum += Math.max(0L, l.sizeBytes);
    }
    return sum;
  }

  /**
   * One-tap cleanup — deletes only what a fresh scan still finds. A directory that is a link or
   * not a directory is untouched and returns 0 removed. A link is unlinked alone, a regular file
   * (NOFOLLOW) is deleted, and anything that became a directory/special file after the scan counts
   * as a failure.
   */
  public static CleanResult clean(File dir, String pendingFileName, long nowMs) {
    if (dir == null || AppUpdater.isSymlink(dir) || !dir.isDirectory()) {
      return new CleanResult(0, 0L, 0);
    }
    List<Leftover> found = scan(dir, pendingFileName, nowMs);
    int removed = 0;
    int failed = 0;
    long freed = 0L;
    for (Leftover l : found) {
      if (l == null) continue;
      File f = new File(dir, l.name);
      boolean link = AppUpdater.isSymlink(f);
      if (!link && !AppUpdater.isRegularNoFollow(f)) {
        failed++;
        continue;
      }
      if (deleteEntry(f)) {
        removed++;
        freed += Math.max(0L, l.sizeBytes);
      } else {
        failed++;
      }
    }
    return new CleanResult(removed, freed, failed);
  }

  /** Deletes the link itself or a regular file without ever following a symbolic link. */
  private static boolean deleteEntry(File f) {
    try {
      if (AppUpdater.isSymlink(f)) return f.delete();
      if (AppUpdater.isRegularNoFollow(f)) return f.delete();
      return false;
    } catch (RuntimeException e) {
      return false;
    }
  }

  /**
   * The storage cleanup caption line — {@code 저장 공간 정리 · 받아 둔 업데이트 파일 695.45 KB ·
   * 오래된 .idsig/.part 2건 3.15 KB}. Empty when neither a waiting file nor a leftover exists.
   * With only a waiting file it ends with {@code · 오래된 .idsig/.part 없음}; with only leftovers it
   * omits the waiting-file part.
   */
  public static String spaceLine(
      boolean hasPending, long pendingBytes, int leftoverCount, long leftoverBytes) {
    if (!hasPending && leftoverCount <= 0) return "";
    StringBuilder sb = new StringBuilder(Lang.t("update_storage_title"));
    if (hasPending) {
      sb.append(" \u00b7 ")
          .append(
              Lang.f(
                  "update_storage_pending",
                  pendingBytes > 0L ? AppUpdater.formatBytes(pendingBytes) : "0 B"));
    }
    if (leftoverCount > 0) {
      sb.append(" \u00b7 ")
          .append(
              Lang.f(
                  "update_storage_leftovers",
                  leftoverCount,
                  AppUpdater.formatBytes(Math.max(0L, leftoverBytes))));
    } else if (hasPending) {
      sb.append(" \u00b7 ").append(Lang.t("update_storage_none_left"));
    }
    return sb.toString();
  }

  /** TalkBack description of the cleanup button — {@code 오래된 .idsig·.part 파일 2건 (3.15 KB) 정리}. */
  public static String cleanButtonA11y(int leftoverCount, long leftoverBytes) {
    if (leftoverCount <= 0) return "";
    return Lang.f(
        "update_storage_clean_a11y",
        leftoverCount,
        AppUpdater.formatBytes(Math.max(0L, leftoverBytes)));
  }

  /** Toast after a one-tap cleanup — honest nothing-to-clean · all cleaned · partial failure. */
  public static String cleanToast(int removedCount, long freedBytes, int failedCount) {
    if (removedCount <= 0 && failedCount <= 0) return Lang.t("update_storage_toast_none");
    if (removedCount <= 0) return Lang.t("update_storage_toast_failed");
    if (failedCount > 0) {
      return Lang.f("update_storage_toast_partial", removedCount, failedCount);
    }
    return Lang.f(
        "update_storage_toast_cleaned",
        removedCount,
        AppUpdater.formatBytes(Math.max(0L, freedBytes)));
  }
}
