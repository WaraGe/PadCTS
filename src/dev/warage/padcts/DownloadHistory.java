// SPDX-License-Identifier: GPL-3.0-only
// PadCTS v1.3.14 → v1.3.15 — last three update-download outcomes (result · time · elapsed ms ·
// file · reason) with a failed-row detail dialog and [다시 다운로드] shortcut, pure Java.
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
 *   <li>{@link Record#elapsedMs} — v1.3.15: how long the download took in ms, measured with the
 *       monotonic {@link System#nanoTime()} clock (0 when not recorded / an old v1.3.14 record);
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
 * like the v1.3.13 {@code 마지막 다운로드 결과} line — {@code 성공 · 12-29 21:40 · 275 ms ·
 * PadCTS-1.3.15.apk}, {@code 취소 · 12-29 21:40 · 62 ms}, {@code 실패 · 12-29 21:40 · 1,003 ms ·
 * 저장 공간 부족}. The elapsed fragment is omitted when the record has none (old records).
 *
 * <p>v1.3.15 (SmoothOS v0.5.4 parity): a failed record ({@code space} / {@code sha} /
 * {@code failed}) opens a detail dialog — {@link #detailTitle(Record)}, {@link
 * #detailMessage(Record, String)}, {@link #detailA11y(Record, String)} — with the token-masked
 * full reason (up to {@link #MAX_DETAIL_CHARS} = 200 chars), the elapsed time, the time, a next
 * step ({@link #nextAction(Record)}) and a {@code [다시 다운로드]} shortcut when {@link
 * #retryable(Record)} says trying the same release again can succeed.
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
  /**
   * v1.3.15: sane upper bound for a stored download duration (10 minutes). The download core's
   * own budget is {@link AppUpdater#DOWNLOAD_TOTAL_MS} (3 minutes); a value above this is
   * treated as damaged and shown as no elapsed time.
   */
  public static final long MAX_ELAPSED_MS = 600_000L;
  /** Raw failure text inspected before cleaning (guards against huge exception text). */
  static final int MAX_RAW_DETAIL_CHARS = 2048;

  /** One download outcome. */
  public static final class Record {
    public final String result;
    public final long atMs;
    /** v1.3.15: download duration in ms from the monotonic clock, 0 when not recorded. */
    public final long elapsedMs;
    public final String file;
    public final String detail;

    /** v1.3.14 compatible constructor (no elapsed time). */
    public Record(String result, long atMs, String file, String detail) {
      this(result, atMs, 0L, file, detail);
    }

    Record(String result, long atMs, long elapsedMs, String file, String detail) {
      this.result = normalizeResult(result);
      this.atMs = atMs;
      this.elapsedMs = cleanElapsed(elapsedMs);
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

  /** v1.3.15: true for a failed download record (space · sha · failed) — not ok or canceled. */
  public static boolean isFailure(Record rec) {
    if (rec == null) return false;
    return "space".equals(rec.result) || "sha".equals(rec.result) || "failed".equals(rec.result);
  }

  /** v1.3.15: a plausible elapsed time — strictly positive and at most {@link #MAX_ELAPSED_MS}. */
  public static long cleanElapsed(long elapsedMs) {
    return elapsedMs > 0L && elapsedMs <= MAX_ELAPSED_MS ? elapsedMs : 0L;
  }

  /**
   * v1.3.15: localized elapsed-time fragment — {@code 275 ms} (group separators, six languages),
   * or "" when the record has no sane elapsed time (old v1.3.14 records, damaged values).
   */
  public static String elapsedText(long elapsedMs) {
    long ms = cleanElapsed(elapsedMs);
    if (ms <= 0L) return "";
    return Lang.f("update_hist_elapsed", String.format(Locale.ROOT, "%,d", ms));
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
   * v1.3.15: when the record carries an elapsed time it sits right after the time —
   * {@code 성공 · 12-29 21:40 · 275 ms · PadCTS-1.3.15.apk}. Never null; "" for null or an
   * unusable record/time.
   */
  public static String line(Record rec, String timeText) {
    if (rec == null) return "";
    String time = UpdateHistory.cleanLine(timeText);
    String elapsed = elapsedText(rec.elapsedMs);
    String timePart = elapsed.isEmpty() ? time : time + " \u00b7 " + elapsed;
    return UpdateHistory.lastDownloadLine(rec.result, rec.file, rec.detail, timePart);
  }

  /**
   * v1.3.15: the detail dialog title of a failed download — {@code 다운로드 실패 상세 · HTTP 503}
   * when the reason is classified (offline · HTTP · timeout · TLS …), otherwise the plain {@code
   * 다운로드 실패 상세}. Never null.
   */
  public static String detailTitle(Record rec) {
    if (!isFailure(rec)) return Lang.t("update_dl_detail_title_plain");
    // v1.3.16 audit: a space failure is known from its result code even when the raw OS text
    // ("No space left on device") is not classified by failureReasonKey — name it in the title.
    if ("space".equals(rec.result)) {
      return Lang.f("update_dl_detail_title_fail", Lang.t("update_dl_reason_space"));
    }
    String key = UpdateHistory.failureReasonKey(rec.detail);
    if (key.isEmpty()) return Lang.t("update_dl_detail_title_plain");
    return Lang.f("update_dl_detail_title_fail", UpdateHistory.reasonLabel(rec.detail));
  }

  /**
   * v1.3.15: the concrete next step of one failed download (six languages), or "" for a null or
   * non-failure record. Space and hash failures get their own sentence; an offline / timeout /
   * HTTP failure reuses the download-specific hint; any other failure points at [다시 다운로드].
   */
  public static String nextAction(Record rec) {
    if (!isFailure(rec)) return "";
    if ("space".equals(rec.result)) return Lang.t("update_dl_next_space");
    if ("sha".equals(rec.result)) return Lang.t("update_dl_next_verify");
    String key = UpdateHistory.failureReasonKey(rec.detail);
    if ("update_reason_offline".equals(key)) return Lang.t("update_dl_next_offline");
    if ("update_reason_timeout".equals(key)) return Lang.t("update_dl_next_timeout");
    if ("update_reason_http_403".equals(key) || "update_reason_http".equals(key)) {
      return Lang.t("update_dl_next_http");
    }
    return Lang.t("update_dl_next_failed");
  }

  /**
   * v1.3.15: the token-masked detail dialog body of one failed download — time · elapsed ms, the
   * result, the full masked reason (up to 200 chars from the stored detail) and the next step.
   * Empty for null or non-failure records (successful and canceled rows never open a dialog).
   */
  public static String detailMessage(Record rec, String timeText) {
    if (!isFailure(rec)) return "";
    String t = UpdateHistory.cleanLine(timeText);
    StringBuilder sb = new StringBuilder();
    sb.append(Lang.t("update_detail_time"))
        .append(" \u00b7 ")
        .append(t.isEmpty() ? Lang.t("update_detail_unknown_time") : t);
    String elapsed = elapsedText(rec.elapsedMs);
    if (!elapsed.isEmpty()) sb.append(" \u00b7 ").append(elapsed);
    sb.append('\n')
        .append(Lang.t("update_detail_result"))
        .append(" \u00b7 ")
        .append(Lang.t("update_hist_fail"));
    String reason = cleanDetail(rec.detail);
    sb.append("\n\n")
        .append(Lang.t("update_detail_reason"))
        .append('\n')
        .append(reason.isEmpty() ? Lang.t("update_detail_no_reason") : reason);
    String next = nextAction(rec);
    if (!next.isEmpty()) {
      sb.append("\n\n").append(Lang.t("update_next_title")).append('\n').append(next);
    }
    return sb.toString();
  }

  /**
   * v1.3.15: TalkBack description of a failed download row — the visible line plus "tap to see
   * the full error reason (and next step)". Non-failure rows keep their plain line.
   */
  public static String detailA11y(Record rec, String timeText) {
    String line = line(rec, timeText);
    if (!isFailure(rec)) return line;
    String tail =
        nextAction(rec).isEmpty()
            ? Lang.t("update_detail_open_a11y")
            : Lang.t("update_detail_open_a11y_next");
    return line + ". " + tail;
  }

  /**
   * v1.3.16 (SmoothOS v0.5.4 parity): TalkBack text of a failed download row — the detail hint
   * above plus the long-press copy hint. Non-failure rows keep their plain line.
   */
  public static String detailRowA11y(Record rec, String timeText) {
    String base = detailA11y(rec, timeText);
    if (!isFailure(rec)) return base;
    return base + ". " + Lang.t("update_dl_longpress_a11y");
  }

  /**
   * v1.3.16: one line of recent download statistics over the stored records (at most
   * {@link #MAX_RECORDS}): {@code 최근 3건 중 성공 1건 (33%) · 평균 447 ms} (six languages). A
   * success is the {@code ok} result; canceled and failed outcomes count in the total but not as
   * successes. The average covers only records with a sane elapsed time and is omitted when none
   * has one (the rate-only sentence is shown). An empty or all-null list returns "".
   */
  public static String statsLine(List<Record> records) {
    if (records == null) return "";
    int total = 0;
    int ok = 0;
    int timed = 0;
    long sum = 0L;
    for (Record r : records) {
      if (r == null) continue;
      if (total >= MAX_RECORDS) break;
      total++;
      if (RESULT_OK.equals(r.result)) ok++;
      long e = cleanElapsed(r.elapsedMs);
      if (e > 0L) {
        sum += e;
        timed++;
      }
    }
    if (total == 0) return "";
    int pct = (int) Math.round(ok * 100.0 / total);
    if (pct < 0) pct = 0;
    if (pct > 100) pct = 100;
    if (timed == 0) return Lang.f("update_dl_stats_rate", total, ok, pct);
    long avg = Math.round((double) sum / timed);
    if (avg < 0L) avg = 0L;
    return Lang.f("update_dl_stats", total, ok, pct, String.format(Locale.ROOT, "%,d", avg));
  }

  /**
   * v1.3.15: true when the detail dialog may offer the {@code [다시 다운로드]} shortcut — a hash
   * (sha) failure, or a failed record where downloading the same release again can succeed
   * (offline · timeout · HTTP 5xx · 408/429 · generic). A full volume (free space first), a 4xx
   * refusal (e.g. 403 rate limit handing out a new request immediately would only fail again 403),
   * a blocked address or a bad release response returns false. Canceled/ok rows are not failures.
   */
  public static boolean retryable(Record rec) {
    if (!isFailure(rec)) return false;
    if ("sha".equals(rec.result)) return true;
    if ("space".equals(rec.result)) return false;
    String key = UpdateHistory.failureReasonKey(rec.detail);
    if ("update_reason_blocked".equals(key)
        || "update_reason_bad_response".equals(key)
        || "update_reason_http_403".equals(key)) {
      return false;
    }
    if ("update_reason_http".equals(key)) {
      int code = UpdateHistory.httpStatus(rec.detail);
      return code >= 500 || code == 408 || code == 429;
    }
    return true;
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
      long elapsed = cleanElapsed(UpdateHistory.wholeNumber(m.get("ms")));
      Object fileVal = m.get("file");
      Object detailVal = m.get("detail");
      out.add(
          new Record(
              result,
              at,
              elapsed,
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
    return append(raw, result, atMs, 0L, file, detail);
  }

  /**
   * v1.3.15: the same append with the download's monotonic elapsed time in ms (stored as
   * {@code "ms"} only when sane and positive; an invalid value is stored as 0 / omitted).
   */
  public static String append(
      String raw, String result, long atMs, long elapsedMs, String file, String detail) {
    List<Record> prev = parse(raw);
    List<Record> all = new ArrayList<>(MAX_RECORDS);
    String res = normalizeResult(result);
    if (!res.isEmpty() && atMs > 0L && atMs <= MAX_TIME_MS) {
      all.add(new Record(res, atMs, elapsedMs, file, detail));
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
          .append(",\"at\":").append(r.atMs);
      if (r.elapsedMs > 0L) {
        b.append(",\"ms\":").append(r.elapsedMs);
      }
      b.append(",\"file\":").append(UpdateHistory.jsonString(r.file));
      if (!r.detail.isEmpty()) {
        b.append(",\"detail\":").append(UpdateHistory.jsonString(r.detail));
      }
      b.append('}');
    }
    return b.append(']').toString();
  }
}
