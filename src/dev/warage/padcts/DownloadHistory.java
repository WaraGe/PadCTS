// SPDX-License-Identifier: GPL-3.0-only
// PadCTS v1.3.14 — last three update-download outcomes (result · time · file · reason), pure Java.
package dev.warage.padcts;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * PadCTS v1.3.14: the last {@link #MAX_RECORDS} (3) update-download outcomes, shown on the UPDATE
 * card as {@code 다운로드 기록 (최근 3건)} with their own {@code [기록 비우기]} and in the
 * diagnostics report. Each record is structured:
 *
 * <ul>
 *   <li>{@link Record#result} — one of {@link #RESULT_OK} ({@code ok}), {@code canceled},
 *       {@code space}, {@code sha} or {@code failed} (the same codes v1.3.13 stored for the
 *       single last-download keys);
 *   <li>{@link Record#atMs} — when the download ended (sane range only, like {@link
 *       UpdateHistory#MAX_TIME_MS});
 *   <li>{@link Record#file} — the verified APK file name for a success (cleaned, token-masked,
 *       clipped to {@link #MAX_FILE_CHARS});
 *   <li>{@link Record#detail} — the cleaned, token-masked failure/cancel reason (clipped to
 *       {@link #MAX_DETAIL_CHARS}).
 * </ul>
 *
 * <p>{@link #append(String, String, long, String, String)} puts the newest record in front and
 * keeps at most three as compact JSON; an unknown result code, a zero/out-of-range time or a
 * damaged previous value never throws (the bad record is ignored / the old list is rewritten).
 * {@link #parse(String)} refuses a non-array, an over-long (over {@link #MAX_RAW_CHARS}) or
 * tampered value and every entry with a wrong-typed field. {@link #line(Record, String)} reuses
 * {@link UpdateHistory#lastDownloadLine(String, String, String, String)} so a record reads exactly
 * like the v1.3.13 {@code 마지막 다운로드 결과} line — {@code 성공 · 12-29 21:40 ·
 * PadCTS-1.3.14.apk}, {@code 취소 · 12-29 21:40}, {@code 실패 · 12-29 21:40 · 저장 공간 부족}.
 */
public final class DownloadHistory {
  private DownloadHistory() {}

  /** Records kept for the card and the diagnostics report (최근 3건). */
  public static final int MAX_RECORDS = 3;
  /** Result code of a verified download (the newest pending APK is on disk). */
  public static final String RESULT_OK = "ok";
  /** Longest stored JSON text read back ({@code 3} worst-case records round-trip comfortably). */
  public static final int MAX_RAW_CHARS = 4096;
  /** Longest file name kept in one record. */
  public static final int MAX_FILE_CHARS = 80;
  /** Longest failure/cancel reason kept in one record. */
  public static final int MAX_DETAIL_CHARS = 200;
  /** Sane upper bound for a stored time (year 3000), same as {@link UpdateHistory#MAX_TIME_MS}. */
  public static final long MAX_TIME_MS = UpdateHistory.MAX_TIME_MS;
  /** Raw failure text inspected before cleaning (guards against huge exception text). */
  static final int MAX_RAW_DETAIL_CHARS = 2048;

  /** One download outcome. */
  public static final class Record {
    public final String result;
    public final long atMs;
    public final String file;
    public final String detail;

    Record(String result, long atMs, String file, String detail) {
      this.result = normalizeResult(result);
      this.atMs = atMs;
      this.file = cleanFile(file);
      this.detail = cleanDetail(detail);
    }
  }

  /** Lower-case result code when it is one of the five known codes, else "". */
  public static String normalizeResult(String raw) {
    if (raw == null) return "";
    String r = raw.trim().toLowerCase(Locale.ROOT);
    if (RESULT_OK.equals(r)
        || "canceled".equals(r)
        || "space".equals(r)
        || "sha".equals(r)
        || "failed".equals(r)) {
      return r;
    }
    return "";
  }

  /** v1.3.14: a safe single-line file name — cleaned, token-masked, clipped to 80 chars. */
  public static String cleanFile(String raw) {
    if (raw == null) return "";
    return Diagnostics.clip(UpdateHistory.sanitizeError(raw), MAX_FILE_CHARS);
  }

  /** v1.3.14: a safe single-line reason — cleaned, token-masked, clipped to 200 chars. */
  public static String cleanDetail(String raw) {
    if (raw == null) return "";
    String bounded =
        raw.length() > MAX_RAW_DETAIL_CHARS ? raw.substring(0, MAX_RAW_DETAIL_CHARS) : raw;
    return Diagnostics.clip(UpdateHistory.sanitizeDetail(bounded), MAX_DETAIL_CHARS);
  }

  /**
   * v1.3.14: one localized download-record line (same shape as the v1.3.13 last-download line):
   * {@code 성공 · 12-29 21:40 · PadCTS-1.3.14.apk}, {@code 취소 · 12-29 21:40},
   * {@code 실패 · 12-29 21:40 · 저장 공간 부족} or {@code 실패 · 12-29 21:40 · HTTP 503}.
   * Never null; "" for null or an unusable record/time.
   */
  public static String line(Record rec, String timeText) {
    if (rec == null) return "";
    return UpdateHistory.lastDownloadLine(rec.result, rec.file, rec.detail, timeText);
  }

  /** Reads the stored download records (newest first, at most 3). A damaged value is an empty list. */
  public static List<Record> parse(String raw) {
    List<Record> out = new ArrayList<>();
    if (raw == null) return out;
    String text = raw.trim();
    if (text.isEmpty() || text.length() > MAX_RAW_CHARS) return out;
    Object root = AppUpdater.parseJsonValue(text);
    if (!(root instanceof List)) return out;
    for (Object o : (List<?>) root) {
      if (out.size() >= MAX_RECORDS) break;
      if (!(o instanceof Map)) continue;
      Map<?, ?> m = (Map<?, ?>) o;
      Object resultVal = m.get("result");
      if (!(resultVal instanceof String)) continue;
      String result = normalizeResult((String) resultVal);
      if (result.isEmpty()) continue;
      long at = wholeTime(m.get("at"));
      if (at <= 0L || at > MAX_TIME_MS) continue;
      Object fileVal = m.get("file");
      Object detailVal = m.get("detail");
      out.add(
          new Record(
              result,
              at,
              fileVal instanceof String ? (String) fileVal : "",
              detailVal instanceof String ? (String) detailVal : ""));
    }
    return out;
  }

  /** An integral JSON number inside the sane time range, or -1 (booleans, NaN/Infinity refused). */
  private static long wholeTime(Object v) {
    long n = UpdateHistory.wholeNumber(v);
    return n <= 0L || n > MAX_TIME_MS ? -1L : n;
  }

  /**
   * Puts one new download outcome in front of the stored records and serialises the newest
   * {@link #MAX_RECORDS} as compact JSON. An unknown result code or an out-of-range time is not
   * stored (the older records are kept); a damaged previous value is ignored.
   */
  public static String append(String raw, String result, long atMs, String file, String detail) {
    List<Record> prev = parse(raw);
    List<Record> all = new ArrayList<>(MAX_RECORDS);
    String res = normalizeResult(result);
    if (!res.isEmpty() && atMs > 0L && atMs <= MAX_TIME_MS) {
      all.add(new Record(res, atMs, file, detail));
    }
    for (Record r : prev) {
      if (all.size() >= MAX_RECORDS) break;
      if (r != null) all.add(r);
    }
    if (all.isEmpty()) return "";
    StringBuilder b = new StringBuilder("[");
    for (int i = 0; i < all.size(); i++) {
      Record r = all.get(i);
      if (i > 0) b.append(',');
      b.append("{\"result\":").append(UpdateHistory.jsonString(r.result))
          .append(",\"at\":").append(r.atMs)
          .append(",\"file\":").append(UpdateHistory.jsonString(r.file));
      if (!r.detail.isEmpty()) {
        b.append(",\"detail\":").append(UpdateHistory.jsonString(r.detail));
      }
      b.append('}');
    }
    return b.append(']').toString();
  }
}
