// SPDX-License-Identifier: GPL-3.0-only
// PadCTS v1.3.14 → v1.3.17 — last three update-download outcomes (result · time · elapsed ms ·
// file · reason · expected/actual SHA-256 prefix) with failed/success detail dialogs, the
// [다시 다운로드] shortcut, pending-APK cleanup and separate checksum / API digest labels, pure Java.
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

  /** Records kept for the card and the diagnostics report (최근 10건 — v1.3.14~v1.3.20은 3건). */
  public static final int MAX_RECORDS = 10;
  /** Result code of a verified download (the newest pending APK is on disk). */
  public static final String RESULT_OK = "ok";
  /**
   * Longest stored JSON text read back (v1.3.21: 4,096 → 16,384 so ten worst-case records
   * round-trip comfortably; anything longer is treated as damaged by {@link #parse(String)}).
   */
  public static final int MAX_RAW_CHARS = 16384;
  /** Longest file name kept in one record. */
  public static final int MAX_FILE_CHARS = 80;
  /** Longest failure/cancel reason kept in one record. */
  public static final int MAX_DETAIL_CHARS = 200;
  /** v1.3.17: longest stored expected/actual SHA-256 hex kept in one record. */
  public static final int MAX_SHA_STORE_CHARS = 16;
  /** v1.3.17: hex digits shown in the expected/actual SHA-256 prefix summary. */
  public static final int SHA_PREFIX_CHARS = 8;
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

  // ---------------------------------------------------------------- v1.3.19 filters

  /** v1.3.19: every stored record (newest first, at most {@link #MAX_RECORDS}). */
  public static final String FILTER_ALL = "all";
  /** v1.3.19: only verified downloads ({@code ok}). */
  public static final String FILTER_OK = "ok";
  /** v1.3.19: only failures classified as HTTP 403. */
  public static final String FILTER_HTTP_403 = "http403";
  /** v1.3.20: only failures classified as HTTP 5xx (500–599). */
  public static final String FILTER_HTTP_5XX = "http5xx";
  /** v1.3.19: only failures classified as a timeout. */
  public static final String FILTER_TIMEOUT = "timeout";
  /** v1.3.19: only checksum / digest verification mismatches. */
  public static final String FILTER_CHECKSUM = "checksum";
  /** v1.3.19: only damaged published checksum files ({@code sha-asset:*}). */
  public static final String FILTER_SHA_ASSET = "shaasset";
  /** v1.3.19: only storage-space failures. */
  public static final String FILTER_SPACE = "space";
  /**
   * v1.3.25 (PayCal v0.6.9 · SmoothOS v0.6.4 parity): only TLS (secure connection) failures —
   * they leave 그 밖의 실패 for their own chip and count.
   */
  public static final String FILTER_TLS = "tls";
  /** v1.3.20: every remaining failure that is not in the named classes (offline · 4xx · …). */
  public static final String FILTER_OTHER = "other";
  private static final String[] FILTER_KEYS = {
    FILTER_ALL, FILTER_OK, FILTER_HTTP_403, FILTER_HTTP_5XX, FILTER_TIMEOUT, FILTER_CHECKSUM,
    FILTER_SHA_ASSET, FILTER_SPACE, FILTER_TLS, FILTER_OTHER
  };
  /**
   * v1.3.23 (PadGuard v0.3.12 parity): ui pref key holding the selected download filter — a valid
   * key survives restarts ({@link #sanitizeStoredFilter(String)}) and a damaged / unknown /
   * over-long value is removed once at start-up.
   */
  public static final String PREF_FILTER = "download_history_filter";
  /** v1.3.23: longest stored filter value accepted (the longest real key is "checksum" = 8). */
  public static final int MAX_FILTER_CHARS = 16;

  /**
   * v1.3.19 · v1.3.20: the failure class of one failed record — {@link #FILTER_HTTP_403} ·
   * {@link #FILTER_HTTP_5XX} · {@link #FILTER_TIMEOUT} · {@link #FILTER_CHECKSUM} ·
   * {@link #FILTER_SHA_ASSET} · {@link #FILTER_SPACE} · {@link #FILTER_OTHER} — or "" for a
   * success or a cancel. Every failure lands in exactly one class: a failure whose reason is not
   * one of the named classes (offline · TLS · HTTP 4xx other than 403 · blocked · unknown) is
   * {@link #FILTER_OTHER} so no failure is left out of the filter chips.
   */
  public static String failureClassOf(Record rec) {
    if (rec == null) return "";
    String res = normalizeResult(rec.result);
    if (res.isEmpty() || RESULT_OK.equals(res) || "canceled".equals(res)) return "";
    if ("space".equals(res) || AppUpdater.isSpaceFailure(rec.detail)) return FILTER_SPACE;
    String key = UpdateHistory.failureReasonKey(rec.detail);
    if ("update_reason_sha_asset".equals(key)) return FILTER_SHA_ASSET;
    if ("update_reason_checksum_mismatch".equals(key)
        || "update_reason_digest_mismatch".equals(key)) {
      return FILTER_CHECKSUM;
    }
    if ("sha".equals(res)) return FILTER_CHECKSUM;
    if ("update_reason_http_403".equals(key)) return FILTER_HTTP_403;
    int status = UpdateHistory.httpStatus(rec.detail);
    if ("update_reason_http".equals(key) && status == 403) {
      return FILTER_HTTP_403;
    }
    if ("update_reason_timeout".equals(key)) return FILTER_TIMEOUT;
    // v1.3.25 (PayCal v0.6.9 · SmoothOS v0.6.4 parity): TLS failures leave 그 밖의 실패 for their
    // own chip and count.
    if ("update_reason_tls".equals(key)) return FILTER_TLS;
    // v1.3.20: a server-side HTTP 5xx gets its own filter before the catch-all 그 밖의 실패.
    if ("update_reason_http".equals(key) && status >= 500 && status <= 599) {
      return FILTER_HTTP_5XX;
    }
    return FILTER_OTHER;
  }

  /**
   * v1.3.25 (SmoothOS v0.6.4 · PadRemote v0.1.41 parity): true only for one of the failure-class
   * chip keys (전체 · 성공 are false).
   */
  public static boolean isClassFilter(String filter) {
    if (filter == null) return false;
    String v = filter.trim();
    if (v.isEmpty() || FILTER_ALL.equals(v) || FILTER_OK.equals(v)) return false;
    for (String k : FILTER_KEYS) if (k.equals(v)) return true;
    return false;
  }

  /**
   * v1.3.25 (SmoothOS v0.6.4 · PadRemote v0.1.41 parity): the filter to select after a tap —
   * tapping the already-selected download failure-class chip clears it back to 전체, any other
   * tap selects the tapped chip as it is (전체 · 성공 keep their plain selection).
   */
  public static String toggleSelection(String current, String tapped) {
    String cur = normalizeFilter(current);
    String t = normalizeFilter(tapped);
    if (isClassFilter(t) && t.equals(cur)) return FILTER_ALL;
    return t;
  }

  /** v1.3.20: number of filter chip keys (전체·성공·HTTP 403·HTTP 5xx·시간 초과·체크섬 불일치·체크섬 파일 손상·저장 공간 부족·TLS·그 밖의 실패). */
  public static int filterCount() {
    return FILTER_KEYS.length;
  }

  /** v1.3.19: the filter key at {@code index}, or "" out of range. */
  public static String filterKeyAt(int index) {
    return index < 0 || index >= FILTER_KEYS.length ? "" : FILTER_KEYS[index];
  }

  /** v1.3.19: an unknown filter value (null included) is treated as 전체. */
  public static String normalizeFilter(String raw) {
    if (raw == null) return FILTER_ALL;
    String v = raw.trim();
    // v1.3.26 audit (PadFont v1.3.21 parity): like UpdateHistory.normalizeFilter, reject an
    // over-long value before comparing it against the filter keys instead of scanning a huge
    // trimmed string on every render.
    if (v.isEmpty() || v.length() > MAX_FILTER_CHARS) return FILTER_ALL;
    for (String k : FILTER_KEYS) {
      if (k.equals(v)) return k;
    }
    return FILTER_ALL;
  }

  /**
   * v1.3.23 (PadFont v1.3.19 · PadGuard v0.3.12 parity): true when {@code raw} is exactly one of
   * the nine download-filter keys within the length cap.
   */
  public static boolean isValidFilter(String raw) {
    if (raw == null || raw.isEmpty() || raw.length() > MAX_FILTER_CHARS) return false;
    for (String k : FILTER_KEYS) {
      if (k.equals(raw)) return true;
    }
    return false;
  }

  /**
   * v1.3.23: a filter value read back from prefs — the key itself when valid, or "" for a damaged /
   * unknown / over-long value so the caller removes it instead of keeping garbage.
   */
  public static String sanitizeStoredFilter(String raw) {
    return isValidFilter(raw) ? raw : "";
  }

  /**
   * v1.3.23: start-up hygiene decision for one stored download-filter value from SharedPreferences
   * — the exact valid key stays, a padded value whose trimmed text is a valid key (" http5xx ")
   * is migrated to the trimmed key once, and anything else returns "" so the caller removes it.
   */
  public static String migrateStoredFilter(Object raw) {
    if (!(raw instanceof String)) return "";
    String text = (String) raw;
    if (isValidFilter(text)) return text;
    String trimmed = text.trim();
    return isValidFilter(trimmed) ? trimmed : "";
  }

  /** v1.3.19: localized filter chip label — 전체 · 성공 · HTTP 403 · 시간 초과 · 체크섬 불일치 · 체크섬 파일 손상 · 저장 공간 부족. */
  public static String filterLabel(String filter) {
    String f = normalizeFilter(filter);
    if (FILTER_OK.equals(f)) return Lang.t("update_hist_ok");
    if (FILTER_HTTP_403.equals(f)) return Lang.t("update_dl_class_http_403");
    if (FILTER_HTTP_5XX.equals(f)) return Lang.t("update_dl_class_http_5xx");
    if (FILTER_TIMEOUT.equals(f)) return Lang.t("update_dl_class_timeout");
    if (FILTER_CHECKSUM.equals(f)) return Lang.t("update_dl_class_checksum");
    if (FILTER_SHA_ASSET.equals(f)) return Lang.t("update_dl_class_sha_asset");
    if (FILTER_SPACE.equals(f)) return Lang.t("update_dl_class_space");
    if (FILTER_TLS.equals(f)) return Lang.t("update_dl_class_tls");
    if (FILTER_OTHER.equals(f)) return Lang.t("update_dl_class_other");
    return Lang.t("update_filter_all");
  }

  /**
   * v1.3.24 (PayCal v0.6.7 · PadGuard v0.3.14 parity): [기록 요약] failure-class shortcut button
   * label — {@code 다운로드 · HTTP 5xx 1}. Uses the same class name and count badge as the
   * download chip. "" for a non-class key (전체 · 성공 · unknown).
   */
  public static String filterShortcutLabel(String filter, List<Record> records) {
    String f = normalizeFilter(filter);
    if (FILTER_ALL.equals(f) || FILTER_OK.equals(f)) return "";
    return Lang.f("update_summary_dl_shortcut", filterLabel(f), countFilter(records, f));
  }

  /**
   * v1.3.19: the records matching the selected filter in their newest-first order (at most
   * {@link #MAX_RECORDS}); null entries, unknown results and records past the cap are skipped.
   */
  public static List<Record> filter(List<Record> records, String filter) {
    List<Record> out = new ArrayList<>();
    if (records == null) return out;
    String f = normalizeFilter(filter);
    int n = 0;
    for (Record r : records) {
      if (r == null) continue;
      String res = normalizeResult(r.result);
      if (res.isEmpty()) continue;
      if (n >= MAX_RECORDS) break;
      n++;
      if (FILTER_OK.equals(f)) {
        if (!RESULT_OK.equals(res)) continue;
      } else if (!FILTER_ALL.equals(f)) {
        if (!f.equals(failureClassOf(r))) continue;
      }
      out.add(r);
    }
    return out;
  }

  /** v1.3.19: how many of the stored records match the filter (chip badge). */
  public static int countFilter(List<Record> records, String filter) {
    return filter(records, filter).size();
  }

  /** v1.3.19: filter chip text with its count — {@code 전체 3} · {@code 성공 1} · {@code HTTP 403 1}. */
  public static String chipLabel(String filter, List<Record> records) {
    String f = normalizeFilter(filter);
    return filterLabel(f) + " " + countFilter(records, f);
  }

  /**
   * v1.3.19: the chips the card draws — 전체 and 성공 always, then each failure class that has at
   * least one matching record (a zero-count class badge never clutters the card).
   * v1.3.22 (PadFont v1.3.19 · PayCal v0.6.6 parity): the selected class is no longer forced into
   * the row — a class that lost its records is already returned to 전체 by {@link
   * #effectiveFilter(String, List)}, so no zero-count orphan chip is ever drawn (not even on an
   * empty restored filter until the first matching record arrives).
   */
  public static List<String> visibleFilters(List<Record> records, String selected) {
    List<String> out = new ArrayList<>();
    out.add(FILTER_ALL);
    out.add(FILTER_OK);
    for (int i = 2; i < FILTER_KEYS.length; i++) {
      String k = FILTER_KEYS[i];
      if (countFilter(records, k) > 0) out.add(k);
    }
    return out;
  }

  /**
   * v1.3.24 (PayCal v0.6.7 parity): the failure-class filters with at least one matching record
   * in the newest {@link #MAX_RECORDS} window, in chip order — the [기록 요약] shortcut candidates.
   * Zero-count classes are never offered, so a shortcut never opens an empty filter.
   */
  public static List<String> visibleCategoryFilters(List<Record> records, String selected) {
    List<String> out = new ArrayList<>();
    for (int i = 2; i < FILTER_KEYS.length; i++) {
      String k = FILTER_KEYS[i];
      if (countFilter(records, k) > 0) out.add(k);
    }
    return out;
  }

  /**
   * v1.3.19 audit · v1.3.20 (PadFont v1.3.17 parity): the filter that is actually shown — a
   * remembered failure-class filter whose records have all rotated out falls back to 전체 so new
   * records are never hidden behind a chip the user picked for an older list. The always-shown
   * 전체 / 성공 chips keep the user's own choice (성공 may honestly show its empty caption), and
   * with no stored record at all there is nothing to judge against, so a restored filter survives
   * until the first record arrives. Only a failure-class filter returns to 전체.
   */
  public static String effectiveFilter(String saved, List<Record> records) {
    String f = normalizeFilter(saved);
    if (FILTER_ALL.equals(f) || FILTER_OK.equals(f)) return f;
    if (validCount(records) == 0) return f;
    if (countFilter(records, f) > 0) return f;
    return FILTER_ALL;
  }

  /**
   * v1.3.19: the short label of the newest failure (not success or cancel) in the stored records,
   * or "" when every record succeeded / was canceled / the list is empty.
   */
  public static String newestFailureLabel(List<Record> records) {
    Record fail = newestFailure(records);
    if (fail == null) return "";
    return failureReasonLabel(fail);
  }

  /** v1.3.19: the newest failed record (first failure in newest-first order), or null. */
  public static Record newestFailure(List<Record> records) {
    if (records == null) return null;
    int n = 0;
    for (Record r : records) {
      if (r == null) continue;
      if (normalizeResult(r.result).isEmpty()) continue;
      if (n >= MAX_RECORDS) break;
      n++;
      if (isFailure(r)) return r;
    }
    return null;
  }

  /**
   * v1.3.19: true when {@code rec} is the newest failed record among the stored download records
   * — only that one is offered the [다시 다운로드] shortcut, older failures stay read-only.
   */
  public static boolean isNewestFailure(Record rec, List<Record> records) {
    if (rec == null) return false;
    Record newest = newestFailure(records);
    return newest != null
        && newest.result.equals(rec.result)
        && newest.atMs == rec.atMs
        && newest.elapsedMs == rec.elapsedMs
        && newest.file.equals(rec.file)
        && newest.detail.equals(rec.detail)
        && newest.shaExpected.equals(rec.shaExpected)
        && newest.shaActual.equals(rec.shaActual);
  }

  /** v1.3.19: empty-filter caption — {@code • HTTP 403 기록이 없어요.}; "" for 전체. */
  public static String emptyFilterText(String filter) {
    String f = normalizeFilter(filter);
    if (FILTER_ALL.equals(f)) return "";
    return "\u2022 " + Lang.f("update_dl_filter_empty", filterLabel(f));
  }

  /**
   * v1.3.19: filtered download-history caption — {@code 다운로드 기록 · HTTP 403 1건 / 전체 3건}.
   */
  public static String filteredTitle(String filter, List<Record> records) {
    String f = normalizeFilter(filter);
    if (FILTER_ALL.equals(f)) return Lang.f("update_dl_history_title", validCount(records));
    return Lang.f(
        "update_dl_history_filtered",
        filterLabel(f),
        countFilter(records, f),
        validCount(records));
  }

  /** One download outcome. */
  public static final class Record {
    public final String result;
    public final long atMs;
    /** v1.3.15: download duration in ms from the monotonic clock, 0 when not recorded. */
    public final long elapsedMs;
    public final String file;
    public final String detail;
    /**
     * v1.3.17 (SmoothOS v0.5.5 · PayCal v0.6.1 parity): the expected and received SHA-256 hex
     * prefixes (at most {@link #MAX_SHA_STORE_CHARS} hex digits) of a checksum / API digest
     * mismatch, otherwise "". Never exposes a full hash or a non-hex character.
     */
    public final String shaExpected;
    public final String shaActual;

    /** v1.3.14 compatible constructor (no elapsed time). */
    public Record(String result, long atMs, String file, String detail) {
      this(result, atMs, 0L, file, detail);
    }

    public Record(String result, long atMs, long elapsedMs, String file, String detail) {
      this(result, atMs, elapsedMs, file, detail, "", "");
    }

    /** v1.3.17: a record with the expected / actual SHA-256 hex of a hash failure. */
    Record(
        String result,
        long atMs,
        long elapsedMs,
        String file,
        String detail,
        String shaExpected,
        String shaActual) {
      this.result = normalizeResult(result);
      this.atMs = atMs;
      this.elapsedMs = cleanElapsed(elapsedMs);
      this.file = cleanFile(file);
      this.detail = cleanDetail(detail);
      this.shaExpected = cleanSha(shaExpected);
      this.shaActual = cleanSha(shaActual);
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

  /**
   * v1.3.17: cleans one expected or received SHA-256 — only hex digits are kept (lower-cased)
   * and at most {@link #MAX_SHA_STORE_CHARS} of them, so a tampered or foreign string can never
   * smuggle anything else into the failure detail or the stored history. "" when there is no
   * hex digit at all.
   */
  public static String cleanSha(String raw) {
    if (raw == null) return "";
    StringBuilder b = new StringBuilder(MAX_SHA_STORE_CHARS);
    for (int i = 0; i < raw.length() && b.length() < MAX_SHA_STORE_CHARS; i++) {
      char c = Character.toLowerCase(raw.charAt(i));
      if ((c >= '0' && c <= '9') || (c >= 'a' && c <= 'f')) b.append(c);
    }
    return b.toString();
  }

  /** v1.3.17: the short front summary of one SHA-256 — first 8 hex digits plus one ellipsis, or "". */
  public static String shaPrefix(String raw) {
    String hex = cleanSha(raw);
    if (hex.isEmpty()) return "";
    return hex.substring(0, Math.min(SHA_PREFIX_CHARS, hex.length())) + "\u2026";
  }

  /**
   * v1.3.17 (SmoothOS v0.5.5 parity): {@code SHA 기대 a1b2c3d4… · 실제 9f8e7d6c…} — the expected
   * and received file SHA-256 prefixes. "" when either side is missing (no half line).
   */
  public static String shaSummaryLine(String expected, String actual) {
    String e = shaPrefix(expected);
    String a = shaPrefix(actual);
    if (e.isEmpty() || a.isEmpty()) return "";
    return Lang.f("update_dl_detail_sha", e, a);
  }

  /**
   * v1.3.17 (SmoothOS v0.5.6 parity): {@code API 다이제스트 a1b2c3d4… · 체크섬 9f8e7d6c…} — the
   * separate wording for a digest-disagree failure (two published values, not a file hash). ""
   * when either side is missing.
   */
  public static String shaApiSummaryLine(String apiDigest, String checksumAsset) {
    String e = shaPrefix(apiDigest);
    String a = shaPrefix(checksumAsset);
    if (e.isEmpty() || a.isEmpty()) return "";
    return Lang.f("update_dl_detail_sha_api", e, a);
  }

  /**
   * v1.3.18 (SmoothOS v0.5.7 parity): the localized cause of a damaged .sha256 asset whose detail
   * token is {@code sha-asset:<cause>} ({@code len65} · {@code name} · {@code two} · {@code empty} ·
   * {@code format}), or "" for any other detail. An unknown cause reads as the format error.
   */
  public static String shaAssetCause(String detail) {
    String d = cleanDetail(detail).toLowerCase(Locale.ROOT);
    if (!d.startsWith(AppUpdater.SHA_ASSET + ":")) return "";
    String cause = d.substring(AppUpdater.SHA_ASSET.length() + 1).trim();
    if (AppUpdater.ASSET_LEN65.equals(cause)) return Lang.t("update_dl_sha_asset_len65");
    if (AppUpdater.ASSET_TWO.equals(cause)) return Lang.t("update_dl_sha_asset_two");
    if (AppUpdater.ASSET_NAME.equals(cause)) return Lang.t("update_dl_sha_asset_name");
    if (AppUpdater.ASSET_EMPTY.equals(cause)) return Lang.t("update_dl_sha_asset_empty");
    return Lang.t("update_dl_sha_asset_format");
  }

  /**
   * v1.3.18 (SmoothOS v0.5.7 parity): {@code 체크섬 파일 손상 · 원인: 65자 해시} — the summary line of
   * a damaged checksum file in the failure detail, separate from {@link #shaSummaryLine} and
   * {@link #shaApiSummaryLine}. "" when the detail is not a sha-asset token.
   */
  public static String shaAssetSummaryLine(String detail) {
    String cause = shaAssetCause(detail);
    if (cause.isEmpty()) return "";
    return Lang.f("update_dl_detail_sha_asset", cause);
  }

  /** v1.3.18 (PadGuard v0.3.9 parity): number of valid download records (bounded by MAX_RECORDS).
   * v1.3.22 audit (PadFont v1.3.19 parity): a record whose result code is unknown (normalized to
   * "") is not a stored outcome — {@link #parse} and {@link #filter} already skip it, so it is
   * not counted here either. */
  public static int validCount(List<Record> records) {
    int n = 0;
    if (records != null) {
      for (Record r : records) {
        if (r == null) continue;
        if (normalizeResult(r.result).isEmpty()) continue;
        if (++n >= MAX_RECORDS) break;
      }
    }
    return n;
  }

  /** v1.3.22 (PayCal v0.6.6 parity): failed download records (성공·취소 제외) in the newest window. */
  public static int failureCount(List<Record> records) {
    if (records == null) return 0;
    int n = 0;
    int fail = 0;
    for (Record r : records) {
      if (r == null) continue;
      if (normalizeResult(r.result).isEmpty()) continue;
      if (n >= MAX_RECORDS) break;
      n++;
      if (isFailure(r)) fail++;
    }
    return fail;
  }

  /**
   * v1.3.22: one line of the selected download filter and its count — {@code 필터 선택: HTTP 5xx 2}.
   * "" when there is no valid record (same rule as the check-history filter state line).
   */
  public static String filterStateLine(String filter, List<Record> records) {
    if (filter(records, FILTER_ALL).isEmpty()) return "";
    return Lang.f("update_filter_state", chipLabel(normalizeFilter(filter), records));
  }

  // ---------------------------------------------------------------- v1.3.22 block collapse (10-record window)

  /** v1.3.22: rows kept visible while the download block is collapsed (newest five). */
  public static final int COLLAPSED_VISIBLE_RECORDS = 5;

  /**
   * v1.3.22: the download block collapses once the shown list holds more than
   * {@link #COLLAPSED_VISIBLE_RECORDS} (5) valid records — the newest 5 stay visible and
   * [자세히 보기] reveals the rest up to {@link #MAX_RECORDS} (10). Up to five rows always show in
   * full so a three- or four-record history is never hidden.
   */
  public static final int MIN_COLLAPSE_RECORDS = COLLAPSED_VISIBLE_RECORDS + 1;

  /** v1.3.22: true when the shown download rows fold (more than five valid records). */
  public static boolean collapsible(List<Record> shown) {
    return validCount(shown) >= MIN_COLLAPSE_RECORDS;
  }

  /**
   * v1.3.22: the download rows to draw — collapsed keeps the newest
   * {@link #COLLAPSED_VISIBLE_RECORDS} (5) valid records, expanded returns every valid record
   * (at most {@link #MAX_RECORDS} = 10). Null lists and null records are skipped.
   */
  public static List<Record> visibleRecords(List<Record> shown, boolean expanded) {
    List<Record> out = new ArrayList<>();
    if (shown == null) return java.util.Collections.unmodifiableList(out);
    int limit = expanded ? MAX_RECORDS : COLLAPSED_VISIBLE_RECORDS;
    for (Record r : shown) {
      if (r == null) continue;
      if (normalizeResult(r.result).isEmpty()) continue;
      out.add(r);
      if (out.size() >= limit) break;
    }
    return java.util.Collections.unmodifiableList(out);
  }

  /** v1.3.22: the block toggle label — 자세히 보기 when collapsed, 접기 when expanded. */
  public static String toggleLabel(boolean expanded) {
    return Lang.t(expanded ? "update_history_less" : "update_history_more");
  }

  /** v1.3.22: TalkBack description of the toggle — 다운로드 기록 10건 자세히 보기. */
  public static String toggleA11y(List<Record> shown, boolean expanded) {
    int n = 0;
    if (shown != null) {
      for (Record r : shown) {
        if (r == null) continue;
        if (normalizeResult(r.result).isEmpty()) continue;
        if (++n >= MAX_RECORDS) break;
      }
    }
    return Lang.f("update_dl_history_toggle_a11y", n, toggleLabel(expanded));
  }

  // ---------------------------------------------------------------- v1.3.22 undo-once messages

  /** v1.3.22 (PayCal v0.6.6 parity): title of the one-shot undo dialog after clearing the download history. */
  public static String clearUndoTitle() {
    return Lang.t("update_dl_undo_title");
  }

  /** v1.3.22: body of the one-shot undo dialog — the cleared count and the one-time promise ("" for 0). */
  public static String clearUndoBody(int count) {
    if (count <= 0) return "";
    return Lang.f("update_dl_undo_body", count);
  }

  /**
   * v1.3.24 (PadGuard v0.3.14 parity): true when a recreated screen may re-show the [되돌리기]
   * confirmation for the remembered download stash — the stash still holds records, its count is
   * positive, and no new download record filled the stored history in between.
   */
  public static boolean canUndo(String stashRaw, int count, String storedRaw) {
    if (stashRaw == null || stashRaw.isEmpty() || count <= 0) return false;
    // Same condition the undo itself enforces: the stored history parses to no records.
    return storedRaw == null || parse(storedRaw).isEmpty();
  }

  /**
   * v1.3.18 (v1.3.17 next candidate 2): the per-outcome counts of the stored download records —
   * {@code 성공 1 · 취소 1 · 실패 1} plus each failure reason with its count in first-seen order
   * ({@code · 체크섬 불일치 ×1, 저장 공간 부족 ×1}). Success is {@code ok}; canceled is
   * {@code canceled}; every other result (space · sha · failed) counts as a failure. Empty list → "".
   */
  public static String countsLine(List<Record> records) {
    if (records == null) return "";
    int total = 0;
    int ok = 0;
    int canceled = 0;
    int failed = 0;
    Map<String, Integer> reasons = new java.util.LinkedHashMap<>();
    for (Record r : records) {
      if (r == null) continue;
      if (normalizeResult(r.result).isEmpty()) continue;
      if (total >= MAX_RECORDS) break;
      total++;
      if (RESULT_OK.equals(r.result)) {
        ok++;
      } else if ("canceled".equals(r.result)) {
        canceled++;
      } else {
        failed++;
        String why = failureReasonLabel(r);
        if (!why.isEmpty()) {
          Integer prev = reasons.get(why);
          reasons.put(why, prev == null ? 1 : prev + 1);
        }
      }
    }
    if (total == 0) return "";
    StringBuilder sb = new StringBuilder(Lang.f("update_dl_counts", ok, canceled, failed));
    if (!reasons.isEmpty()) {
      sb.append(" \u00b7 ");
      boolean first = true;
      for (Map.Entry<String, Integer> e : reasons.entrySet()) {
        if (!first) sb.append(", ");
        first = false;
        sb.append(e.getKey()).append(" \u00d7").append(e.getValue());
      }
    }
    return sb.toString();
  }

  /** Localized short label of one failed record's reason (space · checksum · digest · damaged asset · classified text). */
  private static String failureReasonLabel(Record rec) {
    if (rec == null) return "";
    if ("space".equals(rec.result)) return Lang.t("update_dl_reason_space");
    String why = UpdateHistory.reasonLabel(rec.detail);
    if (why.isEmpty()) why = Lang.t("update_error_unknown");
    return why;
  }

  /**
   * v1.3.17 (PayCal v0.6.1 parity): one line of the waiting update file —
   * {@code 받아 둔 업데이트 파일 · PadCTS-1.3.17.apk · 1.41 MB · SHA-256 fb8d71f71ef9…}. The
   * decimal size (KB/MB/GB/TB) and the first-12-hex digest are omitted when unknown; "" when the
   * file name is empty.
   */
  public static String pendingSummary(String name, long sizeBytes, String sha256) {
    String file = cleanFile(name);
    if (file.isEmpty()) return "";
    StringBuilder sb = new StringBuilder(Lang.t("update_dl_pending_file"));
    sb.append(" \u00b7 ").append(file);
    if (sizeBytes > 0L) sb.append(" \u00b7 ").append(AppUpdater.formatBytes(sizeBytes));
    String sha =
        AppUpdater.isSha256Hex(sha256)
            ? AppUpdater.shortSha(sha256.trim().toLowerCase(Locale.ROOT))
            : "";
    if (!sha.isEmpty()) sb.append(" \u00b7 SHA-256 ").append(sha);
    return sb.toString();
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
    // v1.3.17 (PadGuard v0.3.8 parity): an empty time never turns into a line that starts with
    // " · 275 ms" — the record has no readable time, so there is nothing to show.
    if (time.isEmpty()) return "";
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
    // v1.3.17 (PayCal v0.6.1 parity): a successful record with a waiting APK has its own detail.
    if (rec != null && RESULT_OK.equals(normalizeResult(rec.result))) {
      return Lang.t("update_dl_detail_title_ok");
    }
    if (!isFailure(rec)) return Lang.t("update_dl_detail_title_plain");
    // v1.3.16 audit: a space failure is known from its result code even when the raw OS text
    // ("No space left on device") is not classified by failureReasonKey — name it in the title.
    if ("space".equals(rec.result)) {
      return Lang.f("update_dl_detail_title_fail", Lang.t("update_dl_reason_space"));
    }
    // v1.3.23 (PayCal v0.6.7 · PadGuard v0.3.13 · PadFont v1.3.20 parity): an HTTP 5xx failure is
    // titled with its class name (HTTP 5xx) instead of the single status code.
    if (FILTER_HTTP_5XX.equals(failureClassOf(rec))) {
      return Lang.f("update_dl_detail_title_fail", filterLabel(FILTER_HTTP_5XX));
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
    // v1.3.18 (SmoothOS v0.5.7 parity): a damaged published checksum file gets its own next step.
    if ("update_reason_sha_asset".equals(UpdateHistory.failureReasonKey(rec.detail))) {
      return Lang.t("update_dl_next_sha_asset");
    }
    if ("space".equals(rec.result)) return Lang.t("update_dl_next_space");
    if ("sha".equals(rec.result)) return Lang.t("update_dl_next_verify");
    String key = UpdateHistory.failureReasonKey(rec.detail);
    if ("update_reason_offline".equals(key)) return Lang.t("update_dl_next_offline");
    if ("update_reason_timeout".equals(key)) return Lang.t("update_dl_next_timeout");
    // v1.3.23 (PayCal v0.6.7 · PadGuard v0.3.13 · PadFont v1.3.20 parity): HTTP 5xx and TLS
    // failures get their own next steps.
    if (UpdateHistory.isHttp5xx(rec.detail)) return Lang.t("update_dl_next_5xx");
    if ("update_reason_tls".equals(key)) return Lang.t("update_dl_next_tls");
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
    // v1.3.17: the two hash-failure tokens read as their localized labels instead of the raw
    // technical token; any other reason keeps its cleaned text.
    // v1.3.18: a damaged .sha256 asset token reads as its own sentence as well.
    if ("digest-disagree".equals(reason)) {
      reason = Lang.t("update_reason_digest_mismatch");
    } else if ("SHA-256 mismatch".equalsIgnoreCase(reason)) {
      reason = Lang.t("update_reason_checksum_mismatch");
    } else if (reason.toLowerCase(Locale.ROOT).startsWith(AppUpdater.SHA_ASSET + ":")) {
      reason = Lang.t("update_sha_asset_failed");
    }
    sb.append("\n\n")
        .append(Lang.t("update_detail_reason"))
        .append('\n')
        .append(reason.isEmpty() ? Lang.t("update_detail_no_reason") : reason);
    // v1.3.17 (SmoothOS v0.5.6 parity): a hash failure adds one short prefix line — the API
    // digest vs the published checksum for digest-disagree, or expected vs actual for a file hash
    // mismatch. No full digest or non-hex text ever enters the dialog.
    String shaShown =
        "update_reason_digest_mismatch".equals(UpdateHistory.failureReasonKey(rec.detail))
            ? shaApiSummaryLine(rec.shaExpected, rec.shaActual)
            : shaSummaryLine(rec.shaExpected, rec.shaActual);
    if (!shaShown.isEmpty()) sb.append("\n\n").append(shaShown);
    // v1.3.18 (SmoothOS v0.5.7 parity): a damaged checksum file names its cause instead.
    String assetShown = shaAssetSummaryLine(rec.detail);
    if (!assetShown.isEmpty()) sb.append("\n\n").append(assetShown);
    String next = nextAction(rec);
    if (!next.isEmpty()) {
      sb.append("\n\n").append(Lang.t("update_next_title")).append('\n').append(next);
    }
    return sb.toString();
  }

  /**
   * v1.3.19 (PayCal v0.6.3 parity): {@code 대기 APK 서명 키 · baebebd3…66fdff · 서명 일치} — the
   * waiting APK's signing key fingerprint and whether it matches the installed app, shown in the
   * success detail before installing. "" when the fingerprint is not the 8…6 hex shape.
   */
  public static String signerLine(String fingerprint, int signerState) {
    if (fingerprint == null) return "";
    String fp = fingerprint.trim().toLowerCase(Locale.ROOT);
    if (fp.length() != 15 || fp.charAt(8) != '\u2026') return "";
    for (int i = 0; i < fp.length(); i++) {
      if (i == 8) continue;
      char c = fp.charAt(i);
      if (!((c >= '0' && c <= '9') || (c >= 'a' && c <= 'f'))) return "";
    }
    return Lang.f(
        "update_dl_signer_line", fp, Lang.t(AppUpdater.signerSummaryKey(signerState)));
  }

  /**
   * v1.3.19 (PayCal v0.6.3 parity): the detail body with the waiting APK summary and the signing
   * key line appended. Missing fingerprint keeps the 5-argument body unchanged.
   */
  public static String detailMessage(
      Record rec,
      String timeText,
      String pendingName,
      long pendingSizeBytes,
      String pendingSha256,
      String pendingFingerprint,
      int signerState) {
    String base =
        detailMessage(rec, timeText, pendingName, pendingSizeBytes, pendingSha256);
    if (base.isEmpty()) return "";
    String pending = pendingSummary(pendingName, pendingSizeBytes, pendingSha256);
    if (pending.isEmpty()) return base;
    String signer = signerLine(pendingFingerprint, signerState);
    return signer.isEmpty() ? base : base + "\n" + signer;
  }

  /**
   * v1.3.17 (PayCal v0.6.1 parity): true when a record's detail dialog can be opened — a failed
   * (or canceled) record, or a successful record while its verified APK is still waiting on disk.
   */
  public static boolean detailOpenable(Record rec, boolean hasPendingApk) {
    if (rec == null) return false;
    if (isFailure(rec)) return true;
    return hasPendingApk && RESULT_OK.equals(normalizeResult(rec.result));
  }

  /** v1.3.17: detail body of a successful download record (time · elapsed, result, file, note). */
  private static String successDetailMessage(Record rec, String timeText) {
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
        .append(Lang.t("update_hist_ok"));
    if (!rec.file.isEmpty()) {
      sb.append('\n')
          .append(Lang.t("update_dl_detail_file_label"))
          .append(" \u00b7 ")
          .append(rec.file);
    }
    sb.append("\n\n").append(Lang.t("update_dl_detail_ok_body"));
    return sb.toString();
  }

  /**
   * v1.3.17 (PayCal v0.6.1 parity): the detail body with the waiting APK summary (name · decimal
   * size · SHA-256 first 12 hex) appended as its own block. Works for a failed record and for a
   * successful record (when the verified file is still waiting); the 2-argument
   * {@link #detailMessage(Record, String)} stays failure-only.
   */
  public static String detailMessage(
      Record rec, String timeText, String pendingName, long pendingSizeBytes, String pendingSha256) {
    if (rec == null) return "";
    String base = detailMessage(rec, timeText);
    if (base.isEmpty()) {
      if (!RESULT_OK.equals(normalizeResult(rec.result))) return "";
      base = successDetailMessage(rec, timeText);
    }
    String pending = pendingSummary(pendingName, pendingSizeBytes, pendingSha256);
    if (pending.isEmpty()) return base;
    return base + "\n\n" + pending;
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
    // v1.3.18 audit: an empty time leaves no visible line — never start the TalkBack text with ". ".
    return line.isEmpty() ? tail : line + ". " + tail;
  }

  /**
   * v1.3.16 (SmoothOS v0.5.4 parity): TalkBack text of a failed download row — the detail hint
   * above plus the long-press copy hint. Non-failure rows keep their plain line.
   */
  public static String detailRowA11y(Record rec, String timeText) {
    String base = detailA11y(rec, timeText);
    if (!isFailure(rec)) return base;
    String press = Lang.t("update_dl_longpress_a11y");
    // v1.3.18 audit: same empty-line guard for the long-press hint.
    return base.isEmpty() ? press : base + ". " + press;
  }

  /**
   * v1.3.17 (PayCal v0.6.1 parity): TalkBack description of a download row that can be opened —
   * a failed row keeps its tap-to-open-reason hint, a successful row with a waiting APK says it
   * opens the waiting file details, and both add the long-press copy hint. Rows that cannot be
   * opened keep their plain line.
   */
  public static String rowA11y(Record rec, String timeText, boolean hasPendingApk) {
    if (rec == null) return "";
    if (!detailOpenable(rec, hasPendingApk)) return line(rec, timeText);
    String press = Lang.t("update_dl_longpress_a11y");
    if (isFailure(rec)) {
      String base = detailA11y(rec, timeText);
      return base.isEmpty() ? press : base + ". " + press;
    }
    String line = line(rec, timeText);
    String open = Lang.t("update_dl_open_pending_a11y");
    // v1.3.18 audit: an empty line never turns into ". 탭하여 …".
    String base = line.isEmpty() ? open : line + ". " + open;
    return base + ". " + press;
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
      if (normalizeResult(r.result).isEmpty()) continue;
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
   * v1.3.20 (PayCal v0.6.4 parity): the success-rate trend within the stored window (at most
   * {@link #MAX_RECORDS}) — how the newest record compares with the older ones, e.g.
   * {@code 성공률 추세 · 이전 2건 50% → 최신 1건 100% (상승)}. A success is the {@code ok} result;
   * canceled and failed records count as non-success. Empty when fewer than two valid records.
   */
  public static String trendLine(List<Record> records) {
    List<Record> valid = new ArrayList<>();
    if (records != null) {
      for (Record r : records) {
        if (r == null) continue;
        if (normalizeResult(r.result).isEmpty()) continue;
        valid.add(r);
        if (valid.size() >= MAX_RECORDS) break;
      }
    }
    if (valid.size() < 2) return "";
    int newestPct = RESULT_OK.equals(normalizeResult(valid.get(0).result)) ? 100 : 0;
    int olderOk = 0;
    for (int i = 1; i < valid.size(); i++) {
      if (RESULT_OK.equals(normalizeResult(valid.get(i).result))) olderOk++;
    }
    int olderTotal = valid.size() - 1;
    int olderPct = (int) Math.round(olderOk * 100.0 / olderTotal);
    if (olderPct < 0) olderPct = 0;
    if (olderPct > 100) olderPct = 100;
    String dir =
        newestPct > olderPct
            ? Lang.t("update_trend_up")
            : (newestPct < olderPct ? Lang.t("update_trend_down") : Lang.t("update_trend_same"));
    return Lang.f("update_dl_trend", olderTotal, olderPct, newestPct, dir);
  }

  /**
   * v1.3.22 (PayCal v0.6.6 parity): the compact [기록 요약] failure-class line — only the classes
   * with records in chip order (e.g. {@code 체크섬 파일 손상 1}). "" when there is no failure. The
   * full zero-padded {@link #categoryCountsLine(List)} stays for the [진단 공유] header.
   */
  public static String summaryCategoryLine(List<Record> records) {
    if (failureCount(records) == 0) return "";
    StringBuilder sb = new StringBuilder();
    for (int i = 2; i < FILTER_KEYS.length; i++) {
      int n = countFilter(records, FILTER_KEYS[i]);
      if (n <= 0) continue;
      if (sb.length() > 0) sb.append(" \u00b7 ");
      sb.append(filterLabel(FILTER_KEYS[i])).append(' ').append(n);
    }
    return sb.toString();
  }

  /**
   * v1.3.21 (PayCal v0.6.5 parity): failure-class counts over the stored window for the
   * [진단 공유] header — {@code HTTP 403 1 · HTTP 5xx 0 · 시간 초과 1 · 체크섬 불일치 0 · 체크섬 파일
   * 손상 0 · 저장 공간 부족 0 · 그 밖의 실패 0} in chip order (six languages). A list without any
   * failure reads {@code 실패 없음}; an empty list (or only null entries) returns "".
   */
  public static String categoryCountsLine(List<Record> records) {
    // v1.3.21 audit: only records with a known result count — a list of malformed entries is ""
    // (not a misleading 실패 없음).
    if (filter(records, FILTER_ALL).isEmpty()) return "";
    int failures = 0;
    for (int i = 2; i < FILTER_KEYS.length; i++) {
      failures += countFilter(records, FILTER_KEYS[i]);
    }
    if (failures == 0) return Lang.t("update_dl_no_failures");
    StringBuilder sb = new StringBuilder();
    for (int i = 2; i < FILTER_KEYS.length; i++) {
      if (sb.length() > 0) sb.append(" \u00b7 ");
      sb.append(filterLabel(FILTER_KEYS[i]))
          .append(' ')
          .append(countFilter(records, FILTER_KEYS[i]));
    }
    return sb.toString();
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

  /** Reads the stored download records (newest first, at most {@link #MAX_RECORDS} = 10). A damaged value is an empty list. */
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
      long elapsed = wholeElapsed(m.get("ms"));
      Object fileVal = m.get("file");
      Object detailVal = m.get("detail");
      Object shaWantVal = m.get("shaWant");
      Object shaGotVal = m.get("shaGot");
      out.add(
          new Record(
              result,
              at,
              elapsed,
              fileVal instanceof String ? (String) fileVal : "",
              detailVal instanceof String ? (String) detailVal : "",
              shaWantVal instanceof String ? (String) shaWantVal : "",
              shaGotVal instanceof String ? (String) shaGotVal : ""));
    }
    return out;
  }

  /** An integral JSON number inside the sane time range, or -1 (booleans, NaN/Infinity refused). */
  private static long wholeTime(Object v) {
    long n = UpdateHistory.wholeNumber(v);
    return n <= 0L || n > MAX_TIME_MS ? -1L : n;
  }

  /**
   * v1.3.17 (PadGuard v0.3.8 parity): the stored {@code ms} must be a true JSON integer literal
   * (Long/Integer/Short/Byte) in 1..{@link #MAX_ELAPSED_MS} — a fractional ({@code 1.9}), exponent
   * ({@code 1e3} / {@code 1e300}), NaN/Infinity, string or boolean reads as 0 (no elapsed time).
   */
  public static long wholeElapsed(Object v) {
    if (v instanceof Long || v instanceof Integer || v instanceof Short || v instanceof Byte) {
      return cleanElapsed(((Number) v).longValue());
    }
    return 0L;
  }

  /**
   * Puts one new download outcome in front of the stored records and serialises the newest
   * {@link #MAX_RECORDS} as compact JSON. An unknown result code or an out-of-range time is not
   * stored (the older records are kept); a damaged previous value is ignored.
   */
  public static String append(String raw, String result, long atMs, String file, String detail) {
    return append(raw, result, atMs, 0L, file, detail, "", "");
  }

  /**
   * v1.3.15: the same append with the download's monotonic elapsed time in ms (stored as
   * {@code "ms"} only when sane and positive; an invalid value is stored as 0 / omitted).
   */
  public static String append(
      String raw, String result, long atMs, long elapsedMs, String file, String detail) {
    return append(raw, result, atMs, elapsedMs, file, detail, "", "");
  }

  /**
   * v1.3.17 (SmoothOS v0.5.5 · PayCal v0.6.1 parity): the same append carrying the expected /
   * actual SHA-256 hex of a hash failure (stored as {@code shaWant}/{@code shaGot} only when a
   * hex digit exists; cleaned to at most {@link #MAX_SHA_STORE_CHARS} hex digits).
   */
  public static String append(
      String raw,
      String result,
      long atMs,
      long elapsedMs,
      String file,
      String detail,
      String shaExpected,
      String shaActual) {
    List<Record> prev = parse(raw);
    List<Record> all = new ArrayList<>(MAX_RECORDS);
    String res = normalizeResult(result);
    if (!res.isEmpty() && atMs > 0L && atMs <= MAX_TIME_MS) {
      all.add(new Record(res, atMs, elapsedMs, file, detail, shaExpected, shaActual));
    }
    for (Record r : prev) {
      if (all.size() >= MAX_RECORDS) break;
      if (r != null) all.add(r);
    }
    if (all.isEmpty()) return "";
    String json = toJson(all);
    // v1.3.21: cleaned records fit MAX_RAW_CHARS (16,384) ten times over, but if a hostile
    // record ever pushed the JSON over the cap, drop the oldest records one at a time instead
    // of letting parse() reject the whole stored value as damaged.
    while (json.length() > MAX_RAW_CHARS && all.size() > 1) {
      all.remove(all.size() - 1);
      json = toJson(all);
    }
    return json.length() <= MAX_RAW_CHARS ? json : "";
  }

  /** v1.3.21: serialises the record list to the compact JSON array in one place. */
  private static String toJson(List<Record> all) {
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
      if (!r.shaExpected.isEmpty()) {
        b.append(",\"shaWant\":").append(UpdateHistory.jsonString(r.shaExpected));
      }
      if (!r.shaActual.isEmpty()) {
        b.append(",\"shaGot\":").append(UpdateHistory.jsonString(r.shaActual));
      }
      b.append('}');
    }
    return b.append(']').toString();
  }
}
