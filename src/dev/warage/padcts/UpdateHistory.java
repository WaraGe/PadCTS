// SPDX-License-Identifier: GPL-3.0-only
// PadCTS v1.3.7 → v1.3.14 — last five update-check results (success/failure, time, classified reason,
// elapsed ms, full token-masked failure detail), per-failure next-step guidance, failure-reason count
// summary, recent success rate, collapsible history, 전체/성공/실패 filter chips with counts, the
// 16 s timeout-budget note, the failure-detail dialog, the diagnostics report (including the recent
// download history lines since v1.3.14), pure Java.
package dev.warage.padcts;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * v1.3.7 (SmoothOS v0.4.6 · PadRemote v0.1.24 · PadFont v1.3.5 · NextStop v0.1.26 cross-patch):
 * the last three update-check results shown as three lines on the update card — success or
 * failure, the check time and a short classified failure reason. Pure Java (only the strict
 * {@link AppUpdater#parseJsonValue(String)} reader and the pure-Java {@link Lang} table), so the
 * desktop JVM tests pin every boundary:
 *
 * <ul>
 *   <li>{@link #append(String, boolean, long, String)} puts the newest result first and keeps at
 *       most {@link #MAX_RECORDS} (5 since v1.3.9) entries; a time of 0 or below (or beyond the
 *       sane clock range) is not stored, and a damaged previous value starts an empty history
 *       instead of throwing;</li>
 *   <li>{@link #parse(String)} ignores a non-array, an over-long (over {@link #MAX_RAW_CHARS}) or
 *       tampered value and every entry whose ok/at has the wrong shape, never throws;</li>
 *   <li>a failure reason goes through {@link #sanitizeError(String)}: ANSI escapes, control and
 *       FORMAT characters are dropped, newlines fold to one space and the text is clipped to
 *       {@link #MAX_ERROR_CHARS} (surrogate safe) — remote or device text never reaches the card
 *       or TalkBack raw;</li>
 *   <li>{@link #failureReasonKey(String)} classifies the reason (offline · timed out · HTTP 403 ·
 *       other HTTP code · TLS · unexpected response · blocked request) and {@link #line(Record,
 *       String)} builds one localized card line: {@code 성공 · 12-29 17:40} or
 *       {@code 실패 · 12-29 17:40 — HTTP 403 (한도 초과·접근 거부)}.</li>
 *   <li>v1.3.8: {@link #nextActionKey(String)} / {@link #nextAction(Record)} give the one-line next
 *       step for the three common failures (offline · HTTP 403 · timed out); {@link
 *       #summaryLine(java.util.List)} summarises the stored records as one line with the
 *       success/failure counts and how many times each failure reason occurred.</li>
 *   <li>v1.3.9: the card's 전체/성공/실패 filter chips — {@link #FILTERS}, {@link
 *       #normalizeFilter(String)}, {@link #filterLabel(String)}, {@link #filter(java.util.List,
 *       String)} and {@link #emptyFilterText(String)} — plus the [진단 복사]/[진단 공유]
 *       report builder {@link #diagnostics(String, String, String, String, String, String,
 *       java.util.List)}.</li>
 *   <li>v1.3.10: each record stores how long the check took in milliseconds ({@link
 *       Record#elapsedMs}, JSON {@code "ms"}, {@link #MAX_ELAPSED_MS}, {@link #cleanElapsed(long)},
 *       {@link #elapsedText(long)}) shown on the card line and in the diagnostics report;
 *       {@link #count(java.util.List, String)} / {@link #chipLabel(String, java.util.List)} put the
 *       counts on the filter chips ({@code 전체 5} · {@code 성공 3} · {@code 실패 2}).</li>
 *   <li>v1.3.10 (SmoothOS v0.4.8 · PayCal v0.5.4 · NextStop v0.1.29 · PadRemote v0.1.26
 *       cross-patch): {@link #httpStatus(String)} reads only a word-boundary {@code HTTP 400–599}
 *       ({@code myhttp 500} is refused) and HTTP is checked before offline/timeout ({@code HTTP 403 /
 *       timed out} → HTTP 403); {@link #failureReasonKey(String)} also treats a host-only DNS error
 *       ({@code api.github.com}) as offline only when a GitHub host is really present (a
 *       separator-only string is not offline).</li>
 *   <li>v1.3.11: {@link #successRateLine(List)} — the one-line recent success rate
 *       ({@code 최근 5건 중 성공 3건 (60%)}, six languages); {@link Record#detail} keeps the
 *       full failure reason (JSON {@code "detail"}, up to {@link #MAX_DETAIL_CHARS} 400 chars,
 *       tokens masked by {@link #maskTokens(String)}) for the failure-detail dialog
 *       ({@link #detailTitle(Record)}, {@link #detailMessage(Record, String)}, {@link
 *       #detailA11y(Record, String)}); {@link #collapsible(List)} / {@link #visibleRecords(List,
 *       boolean)} / {@link #toggleLabel(boolean)} collapse three or more history rows to the
 *       newest one; a timeout record's reason carries the 16 s budget note
 *       ({@code 시간 초과 (16초 예산)}).</li>
 *   <li>v1.3.14 (PadFont v1.3.11 · PayCal v0.5.8 cross-patch): {@link #maskTokens(String)} no
 *       longer double-masks an {@code Authorization: Bearer ghp_…} header ({@code Bearer ******} →
 *       {@code Bearer ***}); {@link #diagnostics(String, String, String, String, String, String,
 *       java.util.List, String, String, java.util.List)} lists the recent three download records
 *       ({@link DownloadHistory}) under their own heading.</li>
 * </ul>
 */
public final class UpdateHistory {
  private UpdateHistory() {}

  /** Entries kept for the card (v1.3.21: 10 lines — five lines v1.3.9~v1.3.20). */
  public static final int MAX_RECORDS = 10;
  /** Update-check history filter values (전체 · 성공 · 실패). */
  public static final String FILTER_ALL = "all";
  public static final String FILTER_SUCCESS = "success";
  public static final String FILTER_FAILURE = "failure";
  /** The three always-shown filter chips in display order. */
  public static final String[] FILTERS = {FILTER_ALL, FILTER_SUCCESS, FILTER_FAILURE};
  /**
   * v1.3.22 (PayCal v0.6.6 parity): check-history failure-class filter keys — HTTP 403 · HTTP 5xx ·
   * 시간 초과 · 오프라인 · 그 밖의 실패. Every failed check lands in exactly one class.
   */
  public static final String FILTER_HTTP_403 = "403";
  public static final String FILTER_HTTP_5XX = "5xx";
  public static final String FILTER_TIMEOUT = "timeout";
  public static final String FILTER_OFFLINE = "offline";
  /**
   * v1.3.25 (PayCal v0.6.9 · SmoothOS v0.6.4 parity): TLS (secure connection) failures get their
   * own class chip instead of hiding inside 그 밖의 실패.
   */
  public static final String FILTER_TLS = "tls";
  public static final String FILTER_OTHER = "other";
  private static final String[] CATEGORY_FILTER_KEYS = {
    FILTER_HTTP_403, FILTER_HTTP_5XX, FILTER_TIMEOUT, FILTER_OFFLINE, FILTER_TLS, FILTER_OTHER
  };
  /** v1.3.22: longest saved filter key accepted by {@link #normalizeFilter(String)}. */
  public static final int MAX_FILTER_CHARS = 16;
  /**
   * v1.3.23 (PadFont v1.3.19 · PadGuard v0.3.12 parity): ui pref key holding the selected check
   * filter — a valid key survives restarts ({@link #sanitizeStoredFilter(String)}) and a damaged /
   * unknown / over-long value is removed once at start-up.
   */
  public static final String PREF_FILTER = "update_history_filter";
  /**
   * v1.3.23 (PadFont v1.3.20 · PadGuard v0.3.13 parity): longest failure text inspected when
   * classifying a reason — the stored detail cap (400 chars) instead of the 120-char card label,
   * so an HTTP status or timeout wording past 120 characters still lands in the right class.
   */
  static final int MAX_CLASSIFY_CHARS = 400;
  /** Longest single line of the diagnostics report (surrogate-safe clip with an ellipsis). */
  public static final int MAX_LINE_CHARS = 200;
  /** Longest whole diagnostics report shared or copied (surrogate-safe clip with an ellipsis). */
  public static final int MAX_REPORT_CHARS = 2000;
  /** Longest failure reason on one line (surrogate-safe clip with an ellipsis). */
  public static final int MAX_ERROR_CHARS = 120;
  /** v1.3.11: longest failure reason shown in the detail dialog (stored as JSON "detail"). */
  public static final int MAX_DETAIL_CHARS = 400;
  /**
   * v1.3.24 (PayCal v0.6.8 · PadRemote v0.1.40 · SmoothOS v0.6.2 parity): rows kept visible while
   * the check history is collapsed (the newest five) — the same fold the download block has had
   * since v1.3.22.
   */
  public static final int COLLAPSED_VISIBLE_RECORDS = 5;
  /**
   * v1.3.24: the check history collapses once the shown list holds more than
   * {@link #COLLAPSED_VISIBLE_RECORDS} (5) valid records — up to five rows always show in full and
   * [자세히 보기] reveals the rest up to {@link #MAX_RECORDS} (10). Before v1.3.24 it folded three
   * or more rows down to the single newest one.
   */
  public static final int MIN_COLLAPSE_RECORDS = COLLAPSED_VISIBLE_RECORDS + 1;
  /**
   * v1.3.10: sane upper bound for a stored check elapsed time — the check itself is budgeted at
   * {@link UpdateCheck#TOTAL_MS} (16 s), so anything past 60 s is a damaged value and is not shown.
   */
  public static final long MAX_ELAPSED_MS = 60000L;
  /**
   * Stored history text longer than this is treated as damaged and not read.
   *
   * <p>v1.3.11: raised from 4,096 to 8,192 so five worst-case records (120-char error + 400-char
   * detail, each character JSON-escaped to two) still round-trip; at 4,096 a hostile failure
   * text could push the stored JSON over the limit and the next check would silently drop the
   * four older records. v1.3.21: raised to 16,384 for the ten-record window.
   */
  public static final int MAX_RAW_CHARS = 16384;
  /** Longest raw failure text inspected before cleaning (guards against huge exception text). */
  static final int MAX_RAW_ERROR_CHARS = 4096;
  /** Sane upper bound for a stored check time (year 3000) — anything beyond is a damaged value. */
  public static final long MAX_TIME_MS = 32503680000000L;
  /**
   * v1.3.8 cross-patch (PayCal v0.5.2 · NextStop v0.1.27 naming): the same upper bound as {@link
   * #MAX_TIME_MS}, so a JSON number like {@code 1e300} (or {@code 999999999999999999999}) is
   * refused by {@link #parse(String)} and {@link #append(String, boolean, long, String)} instead
   * of being printed as a bogus timestamp.
   */
  public static final long MAX_AT_MS = MAX_TIME_MS;

  /** One check result. */
  public static final class Record {
    public final boolean ok;
    public final long atMs;
    public final String error;
    /** v1.3.10: how long the check took in milliseconds (0 = not recorded / damaged). */
    public final long elapsedMs;
    /**
     * v1.3.11: the full, token-masked failure reason for the detail dialog (up to {@link
     * #MAX_DETAIL_CHARS}); equals {@link #error} for old records and direct constructions and ""
     * for a successful check.
     */
    public final String detail;

    public Record(boolean ok, long atMs, String error) {
      this(ok, atMs, error, 0L);
    }

    /** v1.3.10: a record with the check's elapsed time in milliseconds. */
    public Record(boolean ok, long atMs, String error, long elapsedMs) {
      this(ok, atMs, error, elapsedMs, null);
    }

    /** v1.3.11: a record with the check's elapsed time and the full failure detail. */
    public Record(boolean ok, long atMs, String error, long elapsedMs, String detail) {
      this.ok = ok;
      this.atMs = atMs;
      this.error = error == null ? "" : error;
      this.elapsedMs = cleanElapsed(elapsedMs);
      String d = detail == null ? "" : detail;
      this.detail = ok ? "" : (d.isEmpty() ? this.error : d);
    }

    /** True only for a failed check with a reason. */
    public boolean hasError() {
      return !ok && !error.isEmpty();
    }
  }

  /** v1.3.10: a plausible elapsed time — strictly positive and at most {@link #MAX_ELAPSED_MS}, else 0. */
  public static long cleanElapsed(long elapsedMs) {
    return elapsedMs > 0L && elapsedMs <= MAX_ELAPSED_MS ? elapsedMs : 0L;
  }

  /**
   * v1.3.10: localized elapsed-time fragment — {@code 1,234 ms} (ko/en/…, group separators), or ""
   * when the record has no sane elapsed time (old records, damaged values).
   */
  public static String elapsedText(long elapsedMs) {
    long ms = cleanElapsed(elapsedMs);
    if (ms <= 0L) return "";
    return Lang.f("update_hist_elapsed", String.format(Locale.ROOT, "%,d", ms));
  }

  /**
   * One safe line of a failure reason: the input is capped first, then {@link Diagnostics#clean}
   * drops ANSI escapes, control/FORMAT characters and lone surrogates and folds whitespace runs
   * into single spaces; the result is clipped to {@link #MAX_ERROR_CHARS} (surrogate safe, with
   * an ellipsis). Never null.
   */
  public static String sanitizeError(String raw) {
    return clipClean(sanitizeDetailBase(raw), MAX_ERROR_CHARS);
  }

  /**
   * v1.3.11: the full failure reason for the detail dialog — the same cleaning as {@link
   * #sanitizeError(String)} (ANSI/control/FORMAT removed, whitespace folded, lone surrogates
   * dropped) and the same token masking ({@link #maskTokens(String)}), capped at {@link
   * #MAX_DETAIL_CHARS} (400, surrogate safe). Never null.
   */
  public static String sanitizeDetail(String raw) {
    return clipClean(sanitizeDetailBase(raw), MAX_DETAIL_CHARS);
  }

  /** Cleaned + token-masked text capped at the raw-inspection limit; not yet clipped to a field. */
  private static String sanitizeDetailBase(String raw) {
    if (raw == null) return "";
    String bounded =
        raw.length() > MAX_RAW_ERROR_CHARS ? raw.substring(0, MAX_RAW_ERROR_CHARS) : raw;
    return maskTokens(Diagnostics.clean(bounded));
  }

  /** Surrogate-safe clip to {@code maxChars} with a trailing ellipsis. */
  private static String clipClean(String clean, int maxChars) {
    if (clean == null) return "";
    if (clean.length() > maxChars) {
      int end = maxChars - 1;
      if (end > 0 && Character.isHighSurrogate(clean.charAt(end - 1))) end--;
      clean = clean.substring(0, end).trim() + "\u2026";
    }
    return clean;
  }

  // ---- v1.3.11: token masking for failure details

  /** GitHub tokens (ghp_/gho_/ghu_/ghs_/ghr_/github_pat_) — the whole token after the prefix is masked. */
  private static final Pattern GITHUB_TOKEN =
      Pattern.compile("(?i)\\b(gh[pousr]_|github_pat_)[A-Za-z0-9_]{8,}");
  /**
   * "Authorization: Bearer x" / "authorization=token x" / "X-Api-Key: x" header values.
   * v1.3.13 (PadFont v1.3.10 · SmoothOS v0.5.2 cross-patch): the value may be a single character
   * ({1,}) — a short {@code X-Api-Key: ab} or {@code X-Auth-Token: z} used to slip past the old
   * {4,} minimum and stay readable. An already-masked "***" stays "***" (idempotent).
   * v1.3.14 (PadFont v1.3.11 · PayCal v0.5.8 cross-patch): a value that already ends in a masked
   * token ({@code ghp_***}, produced by the GitHub-token rule above) or a longer run of stars
   * ({@code ******}, stored by v1.3.13) is consumed as ONE value, so the header reads
   * {@code Bearer ***} instead of the double-masked {@code Bearer ******}.
   */
  private static final Pattern AUTH_HEADER =
      Pattern.compile(
          "(?i)\\b((?:proxy-)?authorization\\s*[:=]\\s*|(?:x-api-key|x-auth-token)\\s*[:=]\\s*)"
              + "(?:(bearer|token|basic)\\s+)?"
              + "(?:[A-Za-z0-9._~+/=-]+\\*{3,}|[A-Za-z0-9._~+/=-]{1,}|\\*{3,})");
  /**
   * A bare "Bearer <token>" anywhere in the text (an already-masked "Bearer ***" is left as is).
   * v1.3.14: a masked token tail ({@code ghp_***}) and a legacy run of stars ({@code ******}) also
   * normalise to the single {@code Bearer ***}.
   */
  private static final Pattern BEARER =
      Pattern.compile(
          "(?i)\\b(bearer)\\s+"
              + "(?:[A-Za-z0-9._~+/=-]{8,}\\*{3,}|[A-Za-z0-9._~+/=-]{8,}"
              + "|[A-Za-z0-9._~+/=-]+\\*{3,}|\\*{3,})");
  /** Credentials inside a URL: https://user:pass@host → https://***@host. */
  private static final Pattern URL_USERINFO =
      Pattern.compile("(?i)\\b(https?://)[^/\\s:@]+:[^/\\s@]+@");
  /** Query / form parameter name=value pairs (the value is masked only for a secret-looking name). */
  private static final Pattern QUERY_PARAM =
      Pattern.compile("(?i)([?&;,\\s]|^)([A-Za-z0-9_.-]+)=([^&#\\s\"'<>]+)");

  /** v1.3.11: true for parameter names that carry a secret (token, signature, key, credential…). */
  static boolean sensitiveParamName(String name) {
    if (name == null) return false;
    String n = name.toLowerCase(Locale.ROOT);
    if (n.equals("key") || n.equals("sig") || n.equals("pwd") || n.equals("sas") || n.equals("sid")) {
      return true;
    }
    return n.contains("token")
        || n.contains("secret")
        || n.contains("signature")
        || n.contains("credential")
        || n.contains("password")
        || n.contains("passwd")
        || n.contains("auth")
        || n.contains("apikey")
        || n.contains("api_key")
        || n.endsWith("_key")
        || n.endsWith("_sig");
  }

  /**
   * v1.3.11: masks tokens and signatures in a (already cleaned) failure reason so the detail
   * dialog never shows a credential: GitHub tokens, Authorization / X-Api-Key header values, a
   * bare Bearer token, URL user:pass credentials and secret-looking query/form parameter values
   * (token, access_token, sig, signature, X-Amz-Signature, X-Amz-Credential, key, api_key,
   * password…). Non-secret parameters (sp, sv, se, sr…) stay readable. Idempotent, never null.
   */
  public static String maskTokens(String raw) {
    if (raw == null || raw.isEmpty()) return "";
    String s = raw;
    s = GITHUB_TOKEN.matcher(s).replaceAll("$1***");
    s = replaceAuthHeader(s);
    s = BEARER.matcher(s).replaceAll("$1 ***");
    s = URL_USERINFO.matcher(s).replaceAll("$1***@");
    s = maskQueryParams(s);
    return s;
  }

  private static String replaceAuthHeader(String s) {
    Matcher m = AUTH_HEADER.matcher(s);
    StringBuffer sb = new StringBuffer();
    while (m.find()) {
      String scheme = m.group(2);
      String masked = m.group(1) + (scheme == null ? "" : scheme + " ") + "***";
      m.appendReplacement(sb, Matcher.quoteReplacement(masked));
    }
    m.appendTail(sb);
    return sb.toString();
  }

  private static String maskQueryParams(String s) {
    Matcher m = QUERY_PARAM.matcher(s);
    StringBuffer sb = new StringBuffer();
    boolean changed = false;
    while (m.find()) {
      String name = m.group(2);
      if (sensitiveParamName(name)) {
        m.appendReplacement(sb, Matcher.quoteReplacement(m.group(1) + name + "=***"));
        changed = true;
      }
    }
    if (!changed) return s;
    m.appendTail(sb);
    return sb.toString();
  }

  /** One safe value line for the diagnostics report (capped first, cleaned, clipped to 200). */
  public static String cleanLine(String raw) {
    if (raw == null) return "";
    String bounded =
        raw.length() > MAX_RAW_ERROR_CHARS ? raw.substring(0, MAX_RAW_ERROR_CHARS) : raw;
    return Diagnostics.clip(bounded, MAX_LINE_CHARS);
  }

  /**
   * Lang key of the short failure classification, or "" when the text matches none. HTTP codes
   * other than 403 return {@code update_reason_http} (formatted with the code by {@link
   * #reasonLabel(String)}).
   */
  public static String failureReasonKey(String rawError) {
    // v1.3.23 (PadFont v1.3.20 · PadGuard v0.3.13 audit parity): classification inspects the full
    // 400-char classify text (the detail cap) instead of the 120-char card label, so a status cue
    // or timeout wording past 120 characters is still classified and counted in the right chip.
    String error = classifyText(rawError);
    if (error.isEmpty()) return "";
    String lower = error.toLowerCase(Locale.ROOT);
    // v1.3.10 cross-patch (NextStop v0.1.29 · PadRemote v0.1.26 · PadFont v1.3.7): the HTTP status
    // is checked before every other rule. The checker joins the API error and the web-fallback
    // error with " / ", so "HTTP 403 / timed out" is a rate-limited API first (and HTTP 503 keeps
    // its status instead of being classified as a timeout).
    int code = httpCode(lower);
    if (code == 403) return "update_reason_http_403";
    if (code > 0) return "update_reason_http";
    if (containsAny(lower, "unable to resolve host", "unknownhost", "no address associated",
        "failed to connect", "network is unreachable", "network unreachable", "no route to host",
        "enetcunnreach", "enetunreach", "errname not resolved", "could not resolve host")
        || isHostOnlyOffline(lower)) {
      return "update_reason_offline";
    }
    if (containsAny(lower, "timed out", "timeout", "time out")) return "update_reason_timeout";
    if (containsAny(lower, "ssl", "handshake", "certificate", "trust anchor")) {
      return "update_reason_tls";
    }
    if (containsAny(lower, "invalid release json", "bad release tag", "not found in page",
        "invalid json", "draft release", "prerelease release")) {
      return "update_reason_bad_response";
    }
    if (containsAny(lower, "blocked redirect", "disallowed download url", "disallowed check url",
        "bad redirect", "redirect without location", "too many redirects")) {
      return "update_reason_blocked";
    }
    // v1.3.17 (SmoothOS v0.5.6 parity): a downloaded file whose actual SHA-256 did not match
    // (checksum mismatch) and the API digest disagreeing with the published .sha256 asset are
    // two different failures with their own labels.
    // v1.3.18 (SmoothOS v0.5.7 parity): a fetched .sha256 asset whose own content is damaged
    // (sha-asset:len65 · name · two · empty · format) is its own failure — checksum file damaged.
    if (lower.contains("sha-asset:") || lower.contains("checksum file damaged")) {
      return "update_reason_sha_asset";
    }
    if (containsAny(lower, "sha-256 mismatch", "sha256 mismatch", "checksum mismatch")) {
      return "update_reason_checksum_mismatch";
    }
    if (lower.contains("digest-disagree") || lower.contains("api digest mismatch")) {
      return "update_reason_digest_mismatch";
    }
    return "";
  }

  /**
   * Localized short reason for the card: the classified label when one matches, otherwise the
   * cleaned error text itself (already bounded and single-line). Never null.
   */
  public static String reasonLabel(String rawError) {
    String key = failureReasonKey(rawError);
    if (key.isEmpty()) return sanitizeError(rawError);
    if ("update_reason_http".equals(key)) {
      int code = httpStatus(rawError);
      // v1.3.26 (PadFont v1.3.21 · SmoothOS v0.6.2 parity): an HTTP 5xx failure pairs its status
      // code with the class name — HTTP 503 (HTTP 5xx) — on check/download rows, summaries and
      // the last-download line alike; other codes (HTTP 404 · myhttp 500) stay unpaired.
      if (code >= 500 && code <= 599) {
        return Lang.f(key, code + " (" + Lang.t("update_dl_class_http_5xx") + ")");
      }
      return Lang.f(key, code);
    }
    // v1.3.11: a timeout record names the whole-check time budget (16 s) as its cause.
    if ("update_reason_timeout".equals(key)) return timeoutBudgetLabel();
    return Lang.t(key);
  }

  /** v1.3.11: localized timeout reason with the check's time budget — 시간 초과 (16초 예산). */
  public static String timeoutBudgetLabel() {
    return Lang.f("update_reason_timeout_budget", UpdateCheck.TOTAL_MS / 1000);
  }

  /** v1.3.10: GitHub hosts whose bare host name is a desktop-JVM UnknownHostException message. */
  private static final String[] GITHUB_HOSTS = {
    "api.github.com", "github.com", "objects.githubusercontent.com",
    "release-assets.githubusercontent.com"
  };

  /**
   * v1.3.10 (NextStop v0.1.29 · PadRemote v0.1.26 cross-patch): true only when the cleaned error
   * is made of GitHub host names plus separators — {@code api.github.com} or
   * {@code github.com / api.github.com}. At least one GitHub host must really be present: a
   * separator-only string ({@code "/ , "}) used to leave {@code rest} empty and was misreported
   * as offline.
   */
  private static boolean isHostOnlyOffline(String lower) {
    boolean anyHost = false;
    String rest = lower;
    for (String host : GITHUB_HOSTS) {
      if (rest.contains(host)) {
        anyHost = true;
        rest = rest.replace(host, " ");
      }
    }
    if (!anyHost) return false;
    rest = rest.replace("/", " ").replace(",", " ").replace(" ", "");
    return rest.isEmpty();
  }

  private static boolean isWordChar(char c) {
    return (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_';
  }

  private static boolean containsAny(String text, String... needles) {
    for (String n : needles) {
      if (n != null && !n.isEmpty() && text.contains(n)) return true;
    }
    return false;
  }

  /**
   * v1.3.10: the first word-boundary {@code HTTP <3-digit>} status code (400–599) in the cleaned
   * reason — also matches the checker's {@code redirect HTTP 404} wording — or 0. {@code myhttp
   * 500} or {@code http_403} (inside a longer word) is not an HTTP status.
   */
  public static int httpStatus(String rawError) {
    return httpCode(classifyText(rawError).toLowerCase(Locale.ROOT));
  }

  /**
   * v1.3.23 (PadFont v1.3.20 · PadGuard v0.3.13 parity): cleaned + token-masked failure text up to
   * {@link #MAX_CLASSIFY_CHARS} (400) used only for classification — the card label
   * ({@link #sanitizeError(String)}) stays 120 chars. Never null.
   */
  static String classifyText(String raw) {
    return clipClean(sanitizeDetailBase(raw), MAX_CLASSIFY_CHARS);
  }

  /** First "HTTP <3 digits>" status code (400–599, at a word start) in the lower-cased text, or 0. */
  private static int httpCode(String lower) {
    int from = 0;
    while (from < lower.length()) {
      int i = lower.indexOf("http ", from);
      if (i < 0) return 0;
      // v1.3.10 audit: "http " inside a longer word ("myhttp 500") is not an HTTP status.
      boolean wordStart = i == 0 || !isWordChar(lower.charAt(i - 1));
      if (!wordStart) {
        from = i + 5;
        continue;
      }
      int p = i + 5;
      if (p + 3 <= lower.length()) {
        char a = lower.charAt(p);
        char b = lower.charAt(p + 1);
        char c = lower.charAt(p + 2);
        boolean digits = a >= '0' && a <= '9' && b >= '0' && b <= '9' && c >= '0' && c <= '9';
        boolean end = p + 3 == lower.length() || lower.charAt(p + 3) < '0' || lower.charAt(p + 3) > '9';
        if (digits && end) {
          int code = (a - '0') * 100 + (b - '0') * 10 + (c - '0');
          if (code >= 400 && code <= 599) return code;
        }
      }
      from = i + 5;
    }
    return 0;
  }

  /**
   * One localized card line: {@code 성공 · 12-29 17:40} or {@code 실패 · 12-29 17:40 — 오프라인}.
   * A reason that matches no classification is shown as the cleaned text. When {@code timeText}
   * is empty the time is omitted.
   */
  public static String line(Record rec, String timeText) {
    if (rec == null) return "";
    String t = timeText == null ? "" : timeText.trim();
    StringBuilder sb = new StringBuilder();
    sb.append(Lang.t(rec.ok ? "update_hist_ok" : "update_hist_fail"));
    if (!t.isEmpty()) sb.append(" \u00b7 ").append(t);
    // v1.3.10: the check's elapsed time (ms) sits between the time and a failure reason.
    String elapsed = elapsedText(rec.elapsedMs);
    if (!elapsed.isEmpty()) sb.append(" \u00b7 ").append(elapsed);
    // v1.3.24 audit (PadGuard v0.3.14 parity): the row reason classifies from the stored detail
    // (400 chars) first, exactly like detailTitle · nextAction · failureCategory · summaryLine —
    // before this a status or timeout cue past the 120-char card clip printed the clipped text,
    // and a failed record that kept only a detail (empty card error) printed no reason at all.
    if (!rec.ok) {
      String why = reasonLabel(classifySource(rec));
      if (!why.isEmpty()) sb.append(" \u2014 ").append(why);
    }
    return sb.toString();
  }

  /**
   * v1.3.8: Lang key of the one-line next step for a failure reason — offline · HTTP 403 · timed
   * out only (the three failures a user can act on), or "" for any other reason.
   */
  public static String nextActionKey(String rawError) {
    String key = failureReasonKey(rawError);
    if ("update_reason_offline".equals(key)) return "update_next_offline";
    if ("update_reason_http_403".equals(key)) return "update_next_http_403";
    if ("update_reason_timeout".equals(key)) return "update_next_timeout";
    // v1.3.23 (PayCal v0.6.7 · PadGuard v0.3.13 · PadFont v1.3.20 parity): an HTTP 5xx server error
    // and a TLS failure get their own next steps instead of none.
    if (isHttp5xx(rawError)) return "update_next_5xx";
    if ("update_reason_tls".equals(key)) return "update_next_tls";
    // v1.3.25 (PadGuard v0.3.14 · PayCal v0.6.9 parity): every remaining non-blank failure
    // (response format · blocked request · HTTP 4xx other than 403 · unknown) gets the other-class
    // guidance; only a blank reason returns "" so the card never guesses without one.
    if (classifyText(rawError).isEmpty()) return "";
    return "update_next_other";
  }

  /**
   * v1.3.25 (PadGuard v0.3.14 · PayCal v0.6.9 parity): Lang key of the next step for one check
   * failure-class filter (HTTP 403 · HTTP 5xx · 시간 초과 · 오프라인 · TLS · 그 밖의 실패), or ""
   * for any other value (전체 · 성공 · 실패 · unknown).
   */
  public static String categoryNextActionKey(String category) {
    if (category == null) return "";
    String c = category.trim();
    if (FILTER_HTTP_403.equals(c)) return "update_next_http_403";
    if (FILTER_HTTP_5XX.equals(c)) return "update_next_5xx";
    if (FILTER_TIMEOUT.equals(c)) return "update_next_timeout";
    if (FILTER_OFFLINE.equals(c)) return "update_next_offline";
    if (FILTER_TLS.equals(c)) return "update_next_tls";
    if (FILTER_OTHER.equals(c)) return "update_next_other";
    return "";
  }

  /** v1.3.25: localized next step of one check failure class, or "" for a non-class value. */
  public static String categoryNextAction(String category) {
    String key = categoryNextActionKey(category);
    return key.isEmpty() ? "" : Lang.t(key);
  }

  /** v1.3.8: localized one-line next step for a raw failure reason, or "" when none applies. */
  public static String nextAction(String rawError) {
    String key = nextActionKey(rawError);
    return key.isEmpty() ? "" : Lang.t(key);
  }

  /**
   * v1.3.8: next step for a failed record only (null / successful records give "").
   * v1.3.23: a record classifies from its stored detail (up to 400 chars) first, so a status or
   * TLS cue past the 120-char card error still gets the right next step.
   */
  public static String nextAction(Record rec) {
    if (rec == null || rec.ok) return "";
    // v1.3.25 (PadGuard v0.3.14 · PadFont v1.3.22 parity): a failed record with no reason at all
    // still gets the other-class guidance instead of no sentence.
    String action = nextAction(classifySource(rec));
    return action.isEmpty() ? Lang.t("update_next_other") : action;
  }

  /**
   * v1.3.25 (SmoothOS v0.6.3 · PadRemote v0.1.41 parity): the advance notice for the waiting APK
   * when its manifest metadata says the install cannot help or cannot run on this device — the
   * APK's minSdk is higher than the device SDK, or its versionCode equals the installed app's
   * (installing changes nothing). "" when both are fine or unknown (0), so a missing value never
   * raises a false alarm. The minSdk notice wins when both apply.
   */
  public static String pendingCompatNotice(
      int minSdk, long versionCode, int deviceSdk, long installedVersionCode) {
    if (minSdk > 0 && deviceSdk > 0 && minSdk > deviceSdk) {
      return Lang.f("update_pending_warn_minsdk", Math.min(minSdk, 999), Math.min(deviceSdk, 999));
    }
    if (versionCode > 0L && installedVersionCode > 0L && versionCode == installedVersionCode) {
      return Lang.f("update_pending_warn_same", Math.min(versionCode, 9_999_999_999L));
    }
    return "";
  }

  /**
   * v1.3.23: the failure text a record is classified by — the stored detail (up to 400 chars)
   * when present, otherwise the card error. "" for null / successful records.
   */
  private static String classifySource(Record rec) {
    if (rec == null || rec.ok) return "";
    String detail = rec.detail == null ? "" : rec.detail.trim();
    return detail.isEmpty() ? rec.error : detail;
  }

  // ---------------------------------------------------------------- v1.3.11 rate · collapse · detail

  /**
   * v1.3.11: one localized line with the recent success rate — {@code 최근 5건 중 성공 3건 (60%)}
   * (6 languages). Counts the non-null records (at most {@link #MAX_RECORDS}) and rounds the
   * percentage to a whole number ({@code 1/3 → 33%}, {@code 2/3 → 67%}). Empty for no record.
   */
  public static String successRateLine(List<Record> history) {
    if (history == null) return "";
    int total = 0;
    int ok = 0;
    for (Record r : history) {
      if (r == null) continue;
      if (total >= MAX_RECORDS) break;
      total++;
      if (r.ok) ok++;
    }
    if (total == 0) return "";
    int pct = (int) Math.round(ok * 100.0 / total);
    if (pct < 0) pct = 0;
    if (pct > 100) pct = 100;
    return Lang.f("update_hist_rate", total, ok, pct);
  }

  /**
   * v1.3.11 · v1.3.24: true when the shown history has at least {@link #MIN_COLLAPSE_RECORDS} (6)
   * valid records (null entries skipped, newest {@link #MAX_RECORDS} window only) and folds to
   * the newest {@link #COLLAPSED_VISIBLE_RECORDS} (5) rows.
   */
  public static boolean collapsible(List<Record> shown) {
    return validCount(shown) >= MIN_COLLAPSE_RECORDS;
  }

  /**
   * v1.3.11 · v1.3.24: the rows to draw — collapsed ({@code expanded=false}) keeps the newest
   * {@link #COLLAPSED_VISIBLE_RECORDS} (5) valid records, expanded returns every valid record
   * (at most {@link #MAX_RECORDS} = 10). Null lists and null records are skipped.
   */
  public static List<Record> visibleRecords(List<Record> shown, boolean expanded) {
    List<Record> out = new ArrayList<>();
    if (shown == null) return java.util.Collections.unmodifiableList(out);
    int limit = expanded ? MAX_RECORDS : COLLAPSED_VISIBLE_RECORDS;
    for (Record r : shown) {
      if (r == null) continue;
      out.add(r);
      if (out.size() >= limit) break;
    }
    return java.util.Collections.unmodifiableList(out);
  }

  /** v1.3.11: the collapse toggle label — 자세히 보기 when collapsed, 접기 when expanded. */
  public static String toggleLabel(boolean expanded) {
    return Lang.t(expanded ? "update_history_less" : "update_history_more");
  }

  /** v1.3.11: TalkBack description of the collapse toggle — 확인 기록 5건 자세히 보기. */
  public static String toggleA11y(List<Record> shown, boolean expanded) {
    int n = 0;
    if (shown != null) {
      for (Record r : shown) {
        if (r == null) continue;
        if (++n >= MAX_RECORDS) break;
      }
    }
    return Lang.f("update_history_toggle_a11y", n, toggleLabel(expanded));
  }

  /**
   * v1.3.11: failure-detail dialog title — {@code 확인 실패 상세 · HTTP 403 (한도 초과·접근 거부)}
   * when the reason is classified, otherwise the plain {@code 확인 실패 상세}. Never null.
   */
  public static String detailTitle(Record rec) {
    if (rec == null || rec.ok) return Lang.t("update_detail_title_plain");
    // v1.3.23 (PadGuard v0.3.13 · PadFont v1.3.20 parity): classify from the stored detail first
    // and name an HTTP 5xx failure with its class label (HTTP 5xx) instead of one status code.
    String raw = classifySource(rec);
    if (isHttp5xx(raw)) {
      return Lang.f("update_detail_title_fail", Lang.t("update_dl_class_http_5xx"));
    }
    String key = failureReasonKey(raw);
    if (key.isEmpty()) return Lang.t("update_detail_title_plain");
    return Lang.f("update_detail_title_fail", reasonLabel(raw));
  }

  /**
   * v1.3.11: the failure-detail dialog body — time (+ elapsed ms), result, the token-masked full
   * failure reason ({@link Record#detail}, fallback {@link Record#error}, up to 400 chars) and the
   * classified next step (offline · HTTP 403 · timeout only). Never null.
   */
  public static String detailMessage(Record rec, String timeText) {
    if (rec == null) return "";
    String t = cleanLine(timeText);
    StringBuilder sb = new StringBuilder();
    sb.append(Lang.t("update_detail_time"))
        .append(" \u00b7 ")
        .append(t.isEmpty() ? Lang.t("update_detail_unknown_time") : t);
    String elapsed = elapsedText(rec.elapsedMs);
    if (!elapsed.isEmpty()) sb.append(" \u00b7 ").append(elapsed);
    sb.append('\n')
        .append(Lang.t("update_detail_result"))
        .append(" \u00b7 ")
        .append(Lang.t(rec.ok ? "update_hist_ok" : "update_hist_fail"));
    if (!rec.ok) {
      String reason = sanitizeDetail(rec.detail);
      if (reason.isEmpty()) reason = sanitizeDetail(rec.error);
      sb.append("\n\n")
          .append(Lang.t("update_detail_reason"))
          .append('\n')
          .append(reason.isEmpty() ? Lang.t("update_detail_no_reason") : reason);
      String next = nextAction(rec);
      if (!next.isEmpty()) {
        sb.append("\n\n").append(Lang.t("update_next_title")).append('\n').append(next);
      }
    }
    return sb.toString();
  }

  /**
   * v1.3.11: TalkBack description of a failed history row — the visible line plus "tap to see the
   * full error reason (and next step)". Empty for null; successful rows keep their plain line.
   */
  public static String detailA11y(Record rec, String timeText) {
    if (rec == null) return "";
    String line = line(rec, timeText);
    if (rec.ok) return line;
    String tail =
        nextAction(rec).isEmpty()
            ? Lang.t("update_detail_open_a11y")
            : Lang.t("update_detail_open_a11y_next");
    return line + ". " + tail;
  }

  /** v1.3.11: the detail dialog's single close button label. */
  public static String detailCloseLabel() {
    return Lang.t("update_detail_close");
  }

  /**
   * v1.3.8: one localized summary line of the stored records (newest-first list, null entries
   * skipped): success/failure counts plus how many times each classified failure reason occurred,
   * e.g. {@code 성공 1 · 실패 2 · HTTP 403 (한도 초과·접근 거부) ×1, 오프라인 ×1}. Reasons keep
   * their first-seen order and are counted by their localized label (already cleaned and bounded
   * by {@link #reasonLabel(String)}). Empty when there is no valid record.
   */
  public static String summaryLine(List<Record> records) {
    if (records == null || records.isEmpty()) return "";
    int ok = 0;
    int fail = 0;
    Map<String, Integer> reasons = new java.util.LinkedHashMap<>();
    for (Record r : records) {
      if (r == null) continue;
      // v1.3.21 audit: count only the newest MAX_RECORDS records (10) so the summary always
      // matches successRateLine / checkStatsLine / checkTrendLine when a longer list is passed.
      if (ok + fail >= MAX_RECORDS) break;
      if (r.ok) {
        ok++;
        continue;
      }
      fail++;
      // v1.3.23 audit: count the reason from the stored detail first (400 chars) so the counted
      // label matches the failure-class chips and filter, and a record that kept a detail but no
      // card error still gets its reason counted.
      String raw = classifySource(r);
      if (raw.isEmpty()) continue;
      String why = reasonLabel(raw);
      if (why.isEmpty()) continue;
      Integer prev = reasons.get(why);
      reasons.put(why, prev == null ? 1 : prev + 1);
    }
    if (ok + fail == 0) return "";
    StringBuilder sb = new StringBuilder(Lang.f("update_hist_summary", ok, fail));
    if (!reasons.isEmpty()) {
      sb.append(" · ");
      boolean first = true;
      for (Map.Entry<String, Integer> e : reasons.entrySet()) {
        if (!first) sb.append(", ");
        first = false;
        sb.append(e.getKey()).append(" \u00d7").append(e.getValue());
      }
    }
    return sb.toString();
  }

  // ---------------------------------------------------------------- v1.3.9 filter chips

  /**
   * v1.3.9: an unknown filter value (null included) is treated as 전체.
   * v1.3.22 (PayCal v0.6.6 parity): the five failure-class keys are accepted too (trimmed, at most
   * {@link #MAX_FILTER_CHARS} chars); anything else falls back to 전체.
   */
  public static String normalizeFilter(String filter) {
    if (filter == null) return FILTER_ALL;
    String v = filter.trim();
    if (v.isEmpty() || v.length() > MAX_FILTER_CHARS) return FILTER_ALL;
    for (String k : FILTERS) if (k.equals(v)) return k;
    for (String k : CATEGORY_FILTER_KEYS) if (k.equals(v)) return k;
    return FILTER_ALL;
  }

  /**
   * v1.3.23 (PadFont v1.3.19 · PadGuard v0.3.12 parity): true when {@code raw} is exactly one of
   * the check-filter keys (전체 · 성공 · 실패 · the five failure classes) within the length cap.
   */
  public static boolean isValidFilter(String raw) {
    if (raw == null || raw.isEmpty() || raw.length() > MAX_FILTER_CHARS) return false;
    for (String k : FILTERS) if (k.equals(raw)) return true;
    for (String k : CATEGORY_FILTER_KEYS) if (k.equals(raw)) return true;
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
   * v1.3.23: start-up hygiene decision for one stored filter value from SharedPreferences — the
   * exact valid key stays as it is, a padded value whose trimmed text is a valid key (" 5xx ") is
   * migrated to the trimmed key once, and anything else (non-String, unknown, over-long) returns
   * "" so the caller removes the pref instead of keeping garbage.
   */
  public static String migrateStoredFilter(Object raw) {
    if (!(raw instanceof String)) return "";
    String text = (String) raw;
    if (isValidFilter(text)) return text;
    String trimmed = text.trim();
    return isValidFilter(trimmed) ? trimmed : "";
  }

  /** v1.3.9: localized filter chip label — 전체 · 성공 · 실패 (v1.3.22: 실패 분류 다섯 이름). */
  public static String filterLabel(String filter) {
    String f = normalizeFilter(filter);
    if (FILTER_SUCCESS.equals(f)) return Lang.t("update_hist_ok");
    if (FILTER_FAILURE.equals(f)) return Lang.t("update_hist_fail");
    if (isCategoryFilter(f)) return categoryLabel(f);
    return Lang.t("update_filter_all");
  }

  /** v1.3.22: true for one of the five failure-class filter keys (the three basic chips are false). */
  public static boolean isCategoryFilter(String filter) {
    if (filter == null) return false;
    String v = filter.trim();
    for (String k : CATEGORY_FILTER_KEYS) if (k.equals(v)) return true;
    return false;
  }

  /** v1.3.22 · v1.3.25: number of failure-class filter chips (6 — HTTP 403 · HTTP 5xx · 시간 초과 · 오프라인 · TLS · 그 밖의 실패). */
  public static int categoryFilterCount() {
    return CATEGORY_FILTER_KEYS.length;
  }

  /** v1.3.22: failure-class filter key at {@code index}, or "" out of range. */
  public static String categoryFilterKeyAt(int index) {
    return index < 0 || index >= CATEGORY_FILTER_KEYS.length ? "" : CATEGORY_FILTER_KEYS[index];
  }

  /** v1.3.22: localized chip name of one failure class (HTTP 403 · HTTP 5xx · 시간 초과 · 오프라인 · 그 밖의 실패), or "". */
  public static String categoryLabel(String category) {
    if (category == null) return "";
    String v = category.trim();
    if (FILTER_HTTP_403.equals(v)) return Lang.t("update_dl_class_http_403");
    if (FILTER_HTTP_5XX.equals(v)) return Lang.t("update_dl_class_http_5xx");
    if (FILTER_TIMEOUT.equals(v)) return Lang.t("update_dl_class_timeout");
    if (FILTER_OFFLINE.equals(v)) return Lang.t("update_reason_offline");
    if (FILTER_TLS.equals(v)) return Lang.t("update_dl_class_tls");
    if (FILTER_OTHER.equals(v)) return Lang.t("update_dl_class_other");
    return "";
  }

  /**
   * v1.3.25 (SmoothOS v0.6.4 · PadRemote v0.1.41 parity): true only for one of the six
   * failure-class chip keys (the three basic chips 전체 · 성공 · 실패 are false).
   */
  public static boolean isClassFilter(String filter) {
    if (filter == null) return false;
    String v = filter.trim();
    for (String k : CATEGORY_FILTER_KEYS) if (k.equals(v)) return true;
    return false;
  }

  /**
   * v1.3.25 (SmoothOS v0.6.4 · PadRemote v0.1.41 parity): the filter to select after a tap —
   * tapping the already-selected failure-class chip clears it back to 전체, any other tap selects
   * the tapped chip as it is (전체 · 성공 · 실패 keep their plain selection).
   */
  public static String toggleSelection(String current, String tapped) {
    String cur = normalizeFilter(current);
    String t = normalizeFilter(tapped);
    if (isClassFilter(t) && t.equals(cur)) return FILTER_ALL;
    return t;
  }

  /**
   * v1.3.22 (PayCal v0.6.6 parity): true when the failure reason is a server-side HTTP 5xx
   * (500–599, word-boundary HTTP checked by {@link #httpStatus(String)}; "myhttp 500" stays false).
   */
  public static boolean isHttp5xx(String rawError) {
    int code = httpStatus(rawError);
    return code >= 500 && code <= 599;
  }

  /**
   * v1.3.22: the failure class of a failed check reason — HTTP 403 · HTTP 5xx · 시간 초과 · 오프라인 ·
   * 그 밖의 실패. Every failure lands in exactly one class (an empty or unrecognized reason is
   * 그 밖의 실패).
   */
  public static String failureCategory(String rawError) {
    String key = failureReasonKey(rawError);
    if ("update_reason_http_403".equals(key)) return FILTER_HTTP_403;
    if (isHttp5xx(rawError)) return FILTER_HTTP_5XX;
    if ("update_reason_timeout".equals(key)) return FILTER_TIMEOUT;
    if ("update_reason_offline".equals(key)) return FILTER_OFFLINE;
    // v1.3.25 (PayCal v0.6.9 · SmoothOS v0.6.4 parity): TLS failures leave 그 밖의 실패 for their
    // own chip and count.
    if ("update_reason_tls".equals(key)) return FILTER_TLS;
    return FILTER_OTHER;
  }

  /** v1.3.22: the failure class of one record — "" for a success or null, else {@link #failureCategory(String)}. */
  public static String failureCategory(Record rec) {
    if (rec == null || rec.ok) return "";
    // v1.3.23 audit (PadGuard v0.3.13 parity): the stored 400-char detail is inspected first (the
    // card error is clipped to 120), so a failure whose classifying status sits past the clip is
    // still placed in the right class.
    return failureCategory(classifySource(rec));
  }

  /** v1.3.22: failed records inside the newest {@link #MAX_RECORDS} window (null entries skipped). */
  public static int failureCount(List<Record> records) {
    if (records == null) return 0;
    int n = 0;
    int fail = 0;
    for (Record r : records) {
      if (r == null) continue;
      if (n >= MAX_RECORDS) break;
      n++;
      if (!r.ok) fail++;
    }
    return fail;
  }

  /**
   * v1.3.22 (PayCal v0.6.6 parity): one line of failure-class counts in chip order —
   * {@code HTTP 403 1 · HTTP 5xx 0 · 시간 초과 1 · 오프라인 0 · 그 밖의 실패 0}. "" when there is no
   * check record; {@code 실패 없음} when every stored check succeeded.
   */
  public static String categoryCountsLine(List<Record> records) {
    if (validCount(records) == 0) return "";
    if (failureCount(records) == 0) return Lang.t("update_dl_no_failures");
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < CATEGORY_FILTER_KEYS.length; i++) {
      if (i > 0) sb.append(" \u00b7 ");
      sb.append(categoryLabel(CATEGORY_FILTER_KEYS[i]))
          .append(' ')
          .append(count(records, CATEGORY_FILTER_KEYS[i]));
    }
    return sb.toString();
  }

  /**
   * v1.3.24 (PayCal v0.6.7 · PadGuard v0.3.14 parity): [기록 요약] failure-class shortcut button
   * label — {@code 확인 · HTTP 5xx 1}. "" for a non-class key. Uses the same class name and count
   * badge as the card's chip.
   */
  public static String filterShortcutLabel(String filter, List<Record> records) {
    if (!isCategoryFilter(filter)) return "";
    return Lang.f("update_summary_check_shortcut", categoryLabel(filter), count(records, filter));
  }

  /**
   * v1.3.26 (PadGuard v0.3.15 · NextStop v0.1.42 · PadFont v1.3.23 · PadRemote v0.1.42 parity):
   * one [기록 요약] failure-class shortcut. {@code downloads} tells which side the filter belongs
   * to; {@code filter} is a class key.
   */
  public static final class SummaryShortcut {
    public final boolean downloads;
    public final String filter;

    public SummaryShortcut(boolean downloads, String filter) {
      this.downloads = downloads;
      this.filter = filter;
    }
  }

  /**
   * v1.3.26 (PadGuard v0.3.15 · NextStop v0.1.42 · PadFont v1.3.23 · PadRemote v0.1.42 parity):
   * the [기록 요약] failure-class shortcut buttons within the remaining button budget ({@code max}).
   * Only classes with at least one matching record are offered (chip order). When the budget
   * leaves one slot and both sides have a failure class, the side whose newest failure is more
   * recent goes first (a tie gives the slot to check); with two or more slots both sides get one
   * first, alternating check → download → check …, so a download shortcut is reachable whenever
   * the download history has a failure class (v1.3.25 gave the single slot to the check side
   * first and starved the download shortcut). Null/empty histories and max <= 0 give an empty
   * list.
   */
  public static List<SummaryShortcut> summaryFilterShortcuts(
      List<Record> checks,
      List<DownloadHistory.Record> downloads,
      String checkFilter,
      String downloadFilter,
      int max) {
    List<SummaryShortcut> out = new ArrayList<>();
    if (max <= 0) return out;
    List<String> c = new ArrayList<>();
    for (String k : visibleCategoryFilters(checks, effectiveFilter(checkFilter, checks))) {
      if (isCategoryFilter(k) && count(checks, k) > 0) c.add(k);
    }
    List<String> d = new ArrayList<>();
    for (String k : DownloadHistory.visibleCategoryFilters(downloads, downloadFilter)) {
      if (DownloadHistory.isClassFilter(k) && DownloadHistory.countFilter(downloads, k) > 0) {
        d.add(k);
      }
    }
    boolean dlFirst =
        !c.isEmpty()
            && !d.isEmpty()
            && max == 1
            && newestDownloadFailureAt(downloads) > newestCheckFailureAt(checks);
    int ci = 0;
    int di = 0;
    while (out.size() < max && (ci < c.size() || di < d.size())) {
      if (dlFirst) {
        if (di < d.size()) out.add(new SummaryShortcut(true, d.get(di++)));
        else if (ci < c.size()) out.add(new SummaryShortcut(false, c.get(ci++)));
      } else {
        if (ci < c.size()) out.add(new SummaryShortcut(false, c.get(ci++)));
        else if (di < d.size()) out.add(new SummaryShortcut(true, d.get(di++)));
      }
      dlFirst = !dlFirst;
    }
    return out;
  }

  /** v1.3.26: newest failed check record's time, or 0 when there is none. */
  private static long newestCheckFailureAt(List<Record> checks) {
    Record r = newestFailure(checks);
    return r == null ? 0L : r.atMs;
  }

  /** v1.3.26: newest failed (not canceled) download record's time, or 0 when there is none. */
  private static long newestDownloadFailureAt(List<DownloadHistory.Record> downloads) {
    DownloadHistory.Record r = DownloadHistory.newestFailure(downloads);
    return r == null ? 0L : r.atMs;
  }

  /**
   * v1.3.22 (PayCal v0.6.6 parity): the compact [기록 요약] failure-class line — only the classes
   * that actually have records, in chip order (e.g. {@code 시간 초과 1}). "" when there is no
   * failure. The full zero-padded list stays in {@link #categoryCountsLine(List)} for the
   * [진단 공유] header so the dialog body stays short at 360 dp · 1.15×.
   */
  public static String summaryCategoryLine(List<Record> records) {
    if (failureCount(records) == 0) return "";
    StringBuilder sb = new StringBuilder();
    for (String k : CATEGORY_FILTER_KEYS) {
      int n = count(records, k);
      if (n <= 0) continue;
      if (sb.length() > 0) sb.append(" \u00b7 ");
      sb.append(categoryLabel(k)).append(' ').append(n);
    }
    return sb.toString();
  }

  /**
   * v1.3.22 (PayCal v0.6.6 parity): the check failure-class line of the [진단 공유] header —
   * {@code 확인 실패 분류: HTTP 403 0 · HTTP 5xx 1 · …} (six languages). "" when there is no check
   * record.
   */
  public static String diagShareCheckLine(List<Record> records) {
    String counts = categoryCountsLine(records);
    if (counts.isEmpty()) return "";
    return Lang.f("update_diag_check_classes", counts);
  }

  /**
   * v1.3.22 (PayCal v0.6.6 · PadFont v1.3.19 effectiveFilter parity): the filter actually shown —
   * 전체 · 성공 · 실패 stay as chosen, and with no stored record a restored failure-class filter
   * survives until the first record arrives. Only a failure-class filter whose records have
   * rotated out of the newest window falls back to 전체 so new records are never hidden.
   */
  public static String effectiveFilter(String saved, List<Record> records) {
    String f = normalizeFilter(saved);
    if (FILTER_ALL.equals(f) || FILTER_SUCCESS.equals(f) || FILTER_FAILURE.equals(f)) return f;
    if (validCount(records) == 0) return f;
    if (count(records, f) > 0) return f;
    return FILTER_ALL;
  }

  /**
   * v1.3.22: the failure-class chips the card draws — only when at least one check failed, and only
   * classes with one or more records in the newest {@link #MAX_RECORDS} window, in chip order.
   * Zero-count classes are hidden (a lost selection is already returned to 전체 by {@link
   * #effectiveFilter}), so no orphan chip is ever drawn.
   */
  public static List<String> visibleCategoryFilters(List<Record> records, String selected) {
    List<String> out = new ArrayList<>();
    if (failureCount(records) == 0) return out;
    for (String k : CATEGORY_FILTER_KEYS) {
      if (count(records, k) > 0) out.add(k);
    }
    return out;
  }

  /**
   * v1.3.9: the records matching the selected filter in their original newest-first order.
   * Null lists and null records are skipped, and an unknown filter is treated as 전체.
   * v1.3.22: a failure-class filter keeps only failed records of that class (success records
   * belong to no class); every filter reads the newest {@link #MAX_RECORDS} window only.
   */
  public static List<Record> filter(List<Record> source, String filter) {
    List<Record> out = new ArrayList<>();
    if (source == null) return java.util.Collections.unmodifiableList(out);
    String f = normalizeFilter(filter);
    boolean category = isCategoryFilter(f);
    int seen = 0;
    for (Record r : source) {
      if (r == null) continue;
      // v1.3.21 audit: chips, stats and the shown list all stop at the newest MAX_RECORDS (10)
      // records, so a longer direct list can never show counts beyond the window.
      if (seen >= MAX_RECORDS) break;
      seen++;
      if (FILTER_SUCCESS.equals(f) && !r.ok) continue;
      if (FILTER_FAILURE.equals(f) && r.ok) continue;
      if (category && !f.equals(failureCategory(r))) continue;
      out.add(r);
    }
    return java.util.Collections.unmodifiableList(out);
  }

  /**
   * v1.3.9: one localized line shown when the selected filter has no matching record (성공/실패);
   * 전체 returns "" because the card draws nothing extra for an empty history.
   * v1.3.22: a failure-class filter reads {@code HTTP 403 기록이 없어요.}.
   */
  public static String emptyFilterText(String filter) {
    String f = normalizeFilter(filter);
    if (FILTER_SUCCESS.equals(f)) return Lang.t("update_filter_empty_ok");
    if (FILTER_FAILURE.equals(f)) return Lang.t("update_filter_empty_fail");
    if (isCategoryFilter(f)) return Lang.f("update_hist_filter_empty_cat", filterLabel(f));
    return "";
  }

  // ---------------------------------------------------------------- v1.3.10 chip counts + elapsed

  /**
   * v1.3.10: number of stored records matching the filter (null lists and null records are
   * skipped, an unknown filter counts everything).
   */
  public static int count(List<Record> source, String filter) {
    return filter(source, filter).size();
  }

  /** v1.3.10: filter chip label with its count — {@code 전체 5} · {@code 성공 3} · {@code 실패 2}. */
  public static String chipLabel(String filter, List<Record> history) {
    String f = normalizeFilter(filter);
    return filterLabel(f) + " " + count(history, f);
  }

  // ---------------------------------------------------------------- v1.3.13 filter stats · collapse · last download

  /**
   * v1.3.13: one localized line for the selected filter — the success rate of the matching
   * records and their average check time in ms: {@code 성공률 67% · 평균 412 ms}. Only records
   * with a sane elapsed time (> 0) count toward the average; when none carry one the line keeps
   * the rate only ({@code 성공률 67%}). Null lists, null records and an unknown filter (treated as
   * 전체) are safe; an empty selection returns "". At most MAX_RECORDS records are counted.
   */
  public static String filterStatsLine(String filter, List<Record> records) {
    List<Record> picked = filter(records, filter);
    int total = 0;
    int ok = 0;
    long elapsedSum = 0L;
    int elapsedCount = 0;
    for (Record r : picked) {
      if (r == null) continue;
      if (total >= MAX_RECORDS) break;
      total++;
      if (r.ok) ok++;
      long e = cleanElapsed(r.elapsedMs);
      if (e > 0L) {
        elapsedSum += e;
        elapsedCount++;
      }
    }
    if (total == 0) return "";
    int pct = (int) Math.round(ok * 100.0 / total);
    if (pct < 0) pct = 0;
    if (pct > 100) pct = 100;
    if (elapsedCount == 0) return Lang.f("update_filter_stats_rate", pct);
    long avg = Math.round((double) elapsedSum / elapsedCount);
    if (avg < 0L) avg = 0L;
    return Lang.f("update_filter_stats", pct, String.format(Locale.ROOT, "%,d", avg));
  }

  /**
   * v1.3.13: collapse state of the shown (filtered) history for the diagnostics report —
   * {@code 접힘 · 1건 표시} or {@code 펼침 · 5건 표시} when the shown list can collapse (3+ valid
   * records), or {@code 전체 표시 · 2건} when it is too short to collapse. An unknown filter is
   * treated as 전체; a filter that matches nothing returns "".
   */
  public static String collapseStateLine(String filter, List<Record> records, boolean open) {
    List<Record> shown = filter(records, filter);
    int n = 0;
    for (Record r : shown) {
      if (r != null) n++;
    }
    if (n == 0) return "";
    if (!collapsible(shown)) return Lang.f("update_collapse_flat", n);
    if (open) return Lang.f("update_collapse_open", visibleRecords(shown, true).size());
    return Lang.f("update_collapse_closed", visibleRecords(shown, false).size());
  }

  /**
   * v1.3.13: one localized line of the last download outcome for the diagnostics report —
   * {@code 성공 · 12-29 21:40 · PadCTS-1.3.13.apk}, {@code 취소 · 12-29 21:40},
   * {@code 실패 · 12-29 21:40 · HTTP 503} or {@code 실패 · 12-29 21:40 · 저장 공간 부족}. An unknown
   * result code or an empty time returns "". Every value is cleaned and clipped before it is
   * formatted; a failure reason is classified through {@link #reasonLabel(String)}.
   */
  public static String lastDownloadLine(
      String result, String fileName, String detail, String timeText) {
    String r = result == null ? "" : result.trim().toLowerCase(Locale.ROOT);
    String time = cleanLine(timeText);
    if (r.isEmpty() || time.isEmpty()) return "";
    if ("ok".equals(r)) {
      String file = sanitizeError(fileName);
      return Lang.f("update_last_dl_ok", time, file.isEmpty() ? "?" : file);
    }
    if ("canceled".equals(r)) return Lang.f("update_last_dl_canceled", time);
    if ("space".equals(r)) return Lang.f("update_last_dl_space", time);
    if (!"sha".equals(r) && !"failed".equals(r)) return "";
    String why = reasonLabel(sanitizeDetail(detail));
    if (why.isEmpty()) why = Lang.t("update_error_unknown");
    return Lang.f("update_last_dl_failed", time, why);
  }

  // ------------------------------------------------- v1.3.18 record-area compression

  /**
   * v1.3.18 (PadGuard v0.3.9 parity): the update card's two record blocks (check history and
   * download history) compress into one summary line + [기록 펼치기]/[기록 접기] toggle once BOTH
   * hold at least this many valid records. Below the threshold either side keeps its normal block
   * (the check history still has its own row collapse).
   */
  public static final int MIN_COMPRESS_RECORDS = 3;

  /** Number of non-null check-history records counted (bounded by {@link #MAX_RECORDS}). */
  public static int validCount(List<Record> shown) {
    int n = 0;
    if (shown != null) {
      for (Record r : shown) {
        if (r == null) continue;
        if (++n >= MAX_RECORDS) break;
      }
    }
    return n;
  }

  /**
   * v1.3.18: true when the check history and the download history BOTH have at least
   * {@link #MIN_COMPRESS_RECORDS} valid records, so the record area can collapse to one line.
   * Null lists / null entries are skipped.
   */
  public static boolean recordsCompressible(
      List<Record> checks, List<DownloadHistory.Record> downloads) {
    return validCount(checks) >= MIN_COMPRESS_RECORDS
        && DownloadHistory.validCount(downloads) >= MIN_COMPRESS_RECORDS;
  }

  /**
   * v1.3.18: the one-line summary of the compressed record area —
   * {@code 확인 5건(성공률 60%) · 다운로드 3건(성공률 33%)} (six languages). Success means an ok
   * check / an {@code ok} download result; canceled and failed downloads count in the total only.
   * Both sides are counted over the newest stored records only and null entries are skipped; an
   * empty result is "" so the card draws nothing.
   */
  public static String recordsSummary(
      List<Record> checks, List<DownloadHistory.Record> downloads) {
    int checkTotal = 0;
    int checkOk = 0;
    if (checks != null) {
      for (Record r : checks) {
        if (r == null) continue;
        if (checkTotal >= MAX_RECORDS) break;
        checkTotal++;
        if (r.ok) checkOk++;
      }
    }
    int dlTotal = 0;
    int dlOk = 0;
    if (downloads != null) {
      for (DownloadHistory.Record r : downloads) {
        if (r == null) continue;
        // v1.3.22 audit (PadFont v1.3.19 parity): a record whose result code is unknown is not
        // a stored outcome and is not counted here either.
        if (DownloadHistory.normalizeResult(r.result).isEmpty()) continue;
        if (dlTotal >= DownloadHistory.MAX_RECORDS) break;
        dlTotal++;
        if (DownloadHistory.RESULT_OK.equals(r.result)) dlOk++;
      }
    }
    if (checkTotal == 0 && dlTotal == 0) return "";
    return Lang.f(
        "update_records_summary",
        checkTotal,
        percentOf(checkOk, checkTotal),
        dlTotal,
        percentOf(dlOk, dlTotal));
  }

  /** Rounded 0..100 percentage; 0 for an empty side. */
  private static int percentOf(int part, int total) {
    if (total <= 0) return 0;
    int pct = (int) Math.round(part * 100.0 / total);
    if (pct < 0) pct = 0;
    if (pct > 100) pct = 100;
    return pct;
  }

  /** v1.3.18: the compressed record area's toggle label — 기록 펼치기 when collapsed, 기록 접기 when open. */
  public static String recordsToggleLabel(boolean expanded) {
    return Lang.t(expanded ? "update_records_less" : "update_records_more");
  }
  /**
   * v1.3.18: TalkBack description of the record-area toggle —
   * {@code 기록 요약, 확인 5건 · 다운로드 3건, 기록 펼치기} (six languages), carrying both counts.
   */
  public static String recordsToggleA11y(
      List<Record> checks, List<DownloadHistory.Record> downloads, boolean expanded) {
    return Lang.f(
        "update_records_toggle_a11y",
        validCount(checks),
        DownloadHistory.validCount(downloads),
        recordsToggleLabel(expanded));
  }

  // ---------------------------------------------------------------- v1.3.19 unified summary dialog

  /**
   * v1.3.19: one line of check statistics for the summary dialog —
   * {@code 최근 5건 중 성공 3건 (60%) · 평균 1,200 ms}, or the rate only when no record carries a
   * sane elapsed time. "" for no record.
   */
  public static String checkStatsLine(List<Record> records) {
    if (records == null) return "";
    int total = 0;
    int ok = 0;
    long sum = 0L;
    int timed = 0;
    for (Record r : records) {
      if (r == null) continue;
      if (total >= MAX_RECORDS) break;
      total++;
      if (r.ok) ok++;
      long e = cleanElapsed(r.elapsedMs);
      if (e > 0L) {
        sum += e;
        timed++;
      }
    }
    if (total == 0) return "";
    int pct = percentOf(ok, total);
    if (timed == 0) return Lang.f("update_hist_rate", total, ok, pct);
    long avg = Math.round((double) sum / timed);
    if (avg < 0L) avg = 0L;
    return Lang.f(
        "update_summary_check_stats", total, ok, pct, String.format(Locale.ROOT, "%,d", avg));
  }

  /**
   * v1.3.26 (PadFont v1.3.23 · PadGuard v0.3.15 parity): the newest failed check record (first
   * failed record in newest-first order inside the newest {@link #MAX_RECORDS} window), or null
   * when every stored check succeeded / the list is empty. Shared by {@link #newestFailureLabel}
   * and the [기록 요약] shortcut allocation so the two can never disagree on "newest failure".
   */
  public static Record newestFailure(List<Record> records) {
    if (records == null) return null;
    int n = 0;
    for (Record r : records) {
      if (r == null) continue;
      if (n >= MAX_RECORDS) break;
      n++;
      if (!r.ok) return r;
    }
    return null;
  }

  /**
   * v1.3.19: the short label of the newest failed check (first failed record in newest-first
   * order) — its classified reason, or "" when every stored check succeeded / the list is empty.
   */
  public static String newestFailureLabel(List<Record> records) {
    Record r = newestFailure(records);
    if (r == null) return "";
    String raw = sanitizeDetail(r.detail);
    if (raw.isEmpty()) raw = sanitizeDetail(r.error);
    String why = reasonLabel(raw);
    return why.isEmpty() ? Lang.t("update_error_unknown") : why;
  }

  /**
   * v1.3.20 (PayCal v0.6.4 parity): the success-rate trend within the check-history window (at
   * most {@link #MAX_RECORDS}) — how the newest check compares with the older ones, e.g.
   * {@code 확인 성공률 추세 · 이전 2건 50% → 최신 1건 100% (상승)}. Empty when fewer than two records.
   */
  public static String checkTrendLine(List<Record> records) {
    List<Record> valid = new ArrayList<>();
    if (records != null) {
      for (Record r : records) {
        if (r == null) continue;
        valid.add(r);
        if (valid.size() >= MAX_RECORDS) break;
      }
    }
    if (valid.size() < 2) return "";
    int newestPct = valid.get(0).ok ? 100 : 0;
    int olderOk = 0;
    for (int i = 1; i < valid.size(); i++) {
      if (valid.get(i).ok) olderOk++;
    }
    int olderTotal = valid.size() - 1;
    int olderPct = percentOf(olderOk, olderTotal);
    String dir =
        newestPct > olderPct
            ? Lang.t("update_trend_up")
            : (newestPct < olderPct ? Lang.t("update_trend_down") : Lang.t("update_trend_same"));
    return Lang.f("update_check_trend", olderTotal, olderPct, newestPct, dir);
  }

  /**
   * v1.3.19 ([기록 요약] dialog): both record blocks in one screen — recent success rate · average
   * ms, outcome counts and the newest failure class of the check history and of the download
   * history, each side shown as 없음 when it has no record. v1.3.20: each side with two or more
   * records also carries its success-rate trend line right under the stats line. Pure Java; every
   * value is cleaned to one line. Always returns a non-empty body.
   */
  public static String summaryDialogBody(
      List<Record> checks, List<DownloadHistory.Record> downloads) {
    return summaryDialogBody(checks, downloads, null, null);
  }

  /**
   * v1.3.22: the same body with the selected filters stated and the failure-class counts of each
   * side (PayCal v0.6.6 parity). A null filter omits that side's filter line (the 2-argument
   * result keeps its original lines). Each side with failures adds {@code 확인 실패 분류 · …} /
   * {@code 다운로드 실패 분류 · …} under its newest-failure line; zero-failure sides add nothing.
   */
  public static String summaryDialogBody(
      List<Record> checks,
      List<DownloadHistory.Record> downloads,
      String checkFilter,
      String downloadFilter) {
    String none = Lang.t("update_summary_none");
    StringBuilder sb = new StringBuilder();
    String checkStats = checkStatsLine(checks);
    sb.append(Lang.f("update_summary_check_head", checkStats.isEmpty() ? none : checkStats));
    if (!checkStats.isEmpty()) {
      String checkTrend = cleanLine(checkTrendLine(checks));
      if (!checkTrend.isEmpty()) sb.append('\n').append(checkTrend);
      if (checkFilter != null) {
        String fs = cleanLine(filterStateLine(checkFilter, checks));
        if (!fs.isEmpty()) sb.append('\n').append(fs);
      }
      String counts = cleanLine(summaryLine(checks));
      if (!counts.isEmpty()) {
        sb.append('\n').append(Lang.f("update_summary_counts", counts));
      }
      String fail = cleanLine(newestFailureLabel(checks));
      sb.append('\n')
          .append(Lang.f("update_summary_newest_check_fail", fail.isEmpty() ? none : fail));
      if (failureCount(checks) > 0) {
        String classes = cleanLine(summaryCategoryLine(checks));
        if (!classes.isEmpty()) {
          sb.append('\n').append(Lang.f("update_summary_check_classes", classes));
        }
      }
    }
    sb.append("\n\n");
    String dlStats = DownloadHistory.statsLine(downloads);
    sb.append(Lang.f("update_summary_dl_head", dlStats.isEmpty() ? none : dlStats));
    if (!dlStats.isEmpty()) {
      String dlTrend = cleanLine(DownloadHistory.trendLine(downloads));
      if (!dlTrend.isEmpty()) sb.append('\n').append(dlTrend);
      if (downloadFilter != null) {
        String dfs = cleanLine(DownloadHistory.filterStateLine(downloadFilter, downloads));
        if (!dfs.isEmpty()) sb.append('\n').append(dfs);
      }
      String counts = cleanLine(DownloadHistory.countsLine(downloads));
      if (!counts.isEmpty()) {
        sb.append('\n').append(Lang.f("update_summary_counts", counts));
      }
      String fail = cleanLine(DownloadHistory.newestFailureLabel(downloads));
      sb.append('\n')
          .append(Lang.f("update_summary_newest_dl_fail", fail.isEmpty() ? none : fail));
      if (DownloadHistory.failureCount(downloads) > 0) {
        String dlClasses = cleanLine(DownloadHistory.summaryCategoryLine(downloads));
        if (!dlClasses.isEmpty()) {
          sb.append('\n').append(Lang.f("update_summary_dl_classes", dlClasses));
        }
      }
    }
    return sb.toString();
  }

  // ---------------------------------------------------------------- v1.3.9 diagnostics report

  /**
   * The [진단 복사]/[진단 공유] report: a title line plus app version, last check result, latest
   * version, APK size, downloaded update, installed signing key and the latest check lines (each
   * already built with {@link #line(Record, String)}, at most {@link #MAX_RECORDS}). Empty
   * values are skipped, every value is cleaned to one line with {@link #cleanLine(String)} and
   * the whole report is capped at {@link #MAX_REPORT_CHARS}. Never null.
   */
  public static String diagnostics(
      String appVersion,
      String lastLine,
      String latestLine,
      String apkSizeLine,
      String pendingLine,
      String installedFp,
      List<String> historyLines) {
    return diagnostics(
        appVersion,
        lastLine,
        latestLine,
        apkSizeLine,
        pendingLine,
        installedFp,
        historyLines,
        "",
        "",
        "");
  }

  /**
   * v1.3.13: the same report with the selected-filter statistics (success rate · average ms),
   * the history collapse state and the last download result. Each extra value is appended as its
   * own labelled line (after "받아 둔 업데이트" for the download result, before the history for
   * the filter stats and collapse state) and skipped when empty, so the 7-argument report used
   * by older callers is unchanged. Every value is cleaned to one line and the whole report stays
   * capped at {@link #MAX_REPORT_CHARS}.
   */
  public static String diagnostics(
      String appVersion,
      String lastLine,
      String latestLine,
      String apkSizeLine,
      String pendingLine,
      String installedFp,
      List<String> historyLines,
      String filterStatsLine,
      String collapseLine,
      String lastDownloadLine) {
    return buildDiagnostics(
        appVersion,
        lastLine,
        latestLine,
        apkSizeLine,
        pendingLine,
        installedFp,
        historyLines,
        filterStatsLine,
        collapseLine,
        lastDownloadLine,
        null,
        "",
        "");
  }

  /**
   * v1.3.14: the same report with the recent structured download records (at most
   * {@link DownloadHistory#MAX_RECORDS} = 3 lines) instead of the single last-download line. They
   * sit under their own heading ({@code 다운로드 기록 (최근 3건):}, the same heading the card uses)
   * after "받아 둔 업데이트" and before the signing-key line; each line is cleaned, clipped to
   * 200 chars and the whole report stays capped at {@link #MAX_REPORT_CHARS}. A null or empty
   * list adds nothing (identical to the 10-argument string overload with "").
   */
  public static String diagnostics(
      String appVersion,
      String lastLine,
      String latestLine,
      String apkSizeLine,
      String pendingLine,
      String installedFp,
      List<String> historyLines,
      String filterStatsLine,
      String collapseLine,
      List<String> downloadLines) {
    return diagnostics(
        appVersion,
        lastLine,
        latestLine,
        apkSizeLine,
        pendingLine,
        installedFp,
        historyLines,
        filterStatsLine,
        collapseLine,
        downloadLines,
        "");
  }

  /**
   * v1.3.16: the same report with the one-line download statistics ({@code 최근 3건 중 성공 1건
   * (33%) · 평균 447 ms}, {@link DownloadHistory#statsLine(List)}) added as its own labelled
   * line right after the download-record block. An empty value adds nothing (identical to the
   * 10-argument overload).
   */
  public static String diagnostics(
      String appVersion,
      String lastLine,
      String latestLine,
      String apkSizeLine,
      String pendingLine,
      String installedFp,
      List<String> historyLines,
      String filterStatsLine,
      String collapseLine,
      List<String> downloadLines,
      String downloadStatsLine) {
    return diagnostics(
        appVersion,
        lastLine,
        latestLine,
        apkSizeLine,
        pendingLine,
        installedFp,
        historyLines,
        filterStatsLine,
        collapseLine,
        downloadLines,
        downloadStatsLine,
        "");
  }

  /**
   * v1.3.18: the same report with the per-outcome download counts line ({@code 성공 1 · 취소 1 ·
   * 실패 1 · 체크섬 불일치 ×1}, {@link DownloadHistory#countsLine(List)}) added as its own labelled
   * line right after the download statistics. An empty value adds nothing (identical to the
   * 11-argument overload).
   */
  public static String diagnostics(
      String appVersion,
      String lastLine,
      String latestLine,
      String apkSizeLine,
      String pendingLine,
      String installedFp,
      List<String> historyLines,
      String filterStatsLine,
      String collapseLine,
      List<String> downloadLines,
      String downloadStatsLine,
      String downloadCountsLine) {
    return buildDiagnostics(
        appVersion,
        lastLine,
        latestLine,
        apkSizeLine,
        pendingLine,
        installedFp,
        historyLines,
        filterStatsLine,
        collapseLine,
        "",
        downloadLines,
        downloadStatsLine,
        downloadCountsLine);
  }

  private static String buildDiagnostics(
      String appVersion,
      String lastLine,
      String latestLine,
      String apkSizeLine,
      String pendingLine,
      String installedFp,
      List<String> historyLines,
      String filterStatsLine,
      String collapseLine,
      String lastDownloadLine,
      List<String> downloadLines,
      String downloadStatsLine,
      String downloadCountsLine) {
    StringBuilder sb = new StringBuilder();
    sb.append(Lang.t("update_diag_title"));
    appendReportLine(sb, "update_diag_app", appVersion);
    appendReportLine(sb, "update_diag_last", lastLine);
    appendReportLine(sb, "update_diag_latest", latestLine);
    appendReportLine(sb, "update_diag_apk_size", apkSizeLine);
    appendReportLine(sb, "update_diag_pending", pendingLine);
    appendReportLine(sb, "update_diag_last_download", lastDownloadLine);
    appendDownloadLines(sb, downloadLines);
    appendReportLine(sb, "update_diag_dl_stats", downloadStatsLine);
    appendReportLine(sb, "update_diag_dl_counts", downloadCountsLine);
    appendReportLine(sb, "update_diag_signer", installedFp);
    appendReportLine(sb, "update_diag_filter_stats", filterStatsLine);
    appendReportLine(sb, "update_diag_collapse", collapseLine);
    if (historyLines != null && !historyLines.isEmpty()) {
      int shown = 0;
      StringBuilder hist = new StringBuilder();
      for (String h : historyLines) {
        if (shown >= MAX_RECORDS) break;
        String clean = cleanLine(h);
        if (clean.isEmpty()) continue;
        if (hist.length() > 0) hist.append('\n');
        hist.append("\u2022 ").append(clean);
        shown++;
      }
      if (shown > 0) {
        sb.append('\n').append(Lang.f("update_diag_history", shown)).append(":\n").append(hist);
      }
    }
    return clipReport(sb.toString());
  }

  /** v1.3.14: the recent download record lines under their own heading (at most 3, cleaned). */
  private static void appendDownloadLines(StringBuilder sb, List<String> downloadLines) {
    if (downloadLines == null || downloadLines.isEmpty()) return;
    int shown = 0;
    StringBuilder dl = new StringBuilder();
    for (String h : downloadLines) {
      if (shown >= DownloadHistory.MAX_RECORDS) break;
      String clean = cleanLine(h);
      if (clean.isEmpty()) continue;
      if (dl.length() > 0) dl.append('\n');
      dl.append("\u2022 ").append(clean);
      shown++;
    }
    if (shown > 0) {
      sb.append('\n').append(Lang.f("update_dl_history_title", shown)).append(":\n").append(dl);
    }
  }

  private static void appendReportLine(StringBuilder sb, String labelKey, String value) {
    String clean = cleanLine(value);
    if (clean.isEmpty()) return;
    sb.append('\n').append(Lang.t(labelKey)).append(": ").append(clean);
  }

  /** Surrogate-safe length cap of the whole diagnostics report ({@link #MAX_REPORT_CHARS}). */
  public static String clipReport(String raw) {
    if (raw == null) return "";
    if (raw.length() <= MAX_REPORT_CHARS) return raw;
    int end = MAX_REPORT_CHARS - 1;
    if (end > 0 && Character.isHighSurrogate(raw.charAt(end - 1))) end--;
    return raw.substring(0, end) + "\u2026";
  }

  // ---------------------------------------------------------------- v1.3.12 share template

  /**
   * v1.3.12 (SmoothOS v0.5.1 · PayCal v0.5.6 · PadFont v1.3.9 cross-patch): one report line of
   * the filter chip currently selected, with its count — {@code 필터 선택: 전체 5} — or "" when
   * there is no valid record. Every record is still listed in the report whatever chip is chosen;
   * the line only states which chip is selected.
   */
  public static String filterStateLine(String filter, List<Record> records) {
    if (records == null) return "";
    int valid = 0;
    for (Record r : records) {
      if (r == null) continue;
      if (++valid >= MAX_RECORDS) break;
    }
    if (valid == 0) return "";
    String f = normalizeFilter(filter);
    return Lang.f("update_filter_state", chipLabel(f, records));
  }

  /** v1.3.12: the share subject of the update-card diagnostic report (EXTRA_SUBJECT) — {@code PadCTS v1.3.12 진단}. */
  public static String diagShareSubject(String version) {
    String v = safeShareVersion(version);
    return Lang.f("update_diag_subject", v.isEmpty() ? "?" : v);
  }

  /**
   * v1.3.12: the share body of the update-card diagnostic report — a header line (app version ·
   * 필터 선택: … · summary) above the masked report. "" when the report itself is empty (no
   * empty share). Never null.
   */
  public static String diagShareBody(
      String version, String report, String filter, List<Record> records) {
    return diagShareBody(version, report, filter, records, null);
  }

  /**
   * v1.3.21 (PayCal v0.6.5 parity): the same share body with one extra header line for the
   * download records — failure-class counts and the success-rate trend
   * ({@link #diagShareDownloadLine}) sit under the version · filter · summary header and above
   * the report. No download records (or null) keeps the 4-argument result unchanged.
   */
  public static String diagShareBody(
      String version,
      String report,
      String filter,
      List<Record> records,
      List<DownloadHistory.Record> downloads) {
    String rep = report == null ? "" : report.trim();
    if (rep.isEmpty()) return "";
    String v = safeShareVersion(version);
    StringBuilder header =
        new StringBuilder(cleanLine(Lang.f("update_diag_header", v.isEmpty() ? "?" : v)));
    if (records != null) {
      boolean any = false;
      for (Record r : records) {
        if (r != null) {
          any = true;
          break;
        }
      }
      if (any) {
        String fs = filterStateLine(filter, records);
        if (!fs.isEmpty()) header.append(" \u00b7 ").append(cleanLine(fs));
        String sum = summaryLine(records);
        if (!sum.isEmpty()) header.append(" \u00b7 ").append(cleanLine(sum));
      }
    }
    // v1.3.22 (PayCal v0.6.6 parity): the check failure-class counts line sits above the
    // download summary line in the header (both skipped when there are no records of that side).
    String checkLine = diagShareCheckLine(records);
    if (!checkLine.isEmpty()) header.append('\n').append(cleanLine(checkLine));
    String dlLine = diagShareDownloadLine(downloads);
    if (!dlLine.isEmpty()) header.append('\n').append(cleanLine(dlLine));
    return header + "\n\n" + rep;
  }

  /**
   * v1.3.21 (PayCal v0.6.5 parity): the download summary line of the [진단 공유] header —
   * {@code 다운로드 실패 분류: HTTP 403 1 · HTTP 5xx 0 · … · 성공률 추세 · 이전 2건 50% → 최신 1건 100% (상승)}
   * (six languages). "" when there is no download record; the trend is omitted with fewer than
   * two records and a list without failures reads {@code 실패 없음}.
   */
  public static String diagShareDownloadLine(List<DownloadHistory.Record> downloads) {
    String counts = DownloadHistory.categoryCountsLine(downloads);
    if (counts.isEmpty()) return "";
    String line = Lang.f("update_diag_dl_classes", counts);
    String trend = DownloadHistory.trendLine(downloads);
    if (!trend.isEmpty()) line += " \u00b7 " + trend;
    return line;
  }

  /** A clean, short version string for the share subject/header (never raw stored text). */
  private static String safeShareVersion(String version) {
    if (version == null) return "";
    String v = cleanLine(version.trim());
    if (v.length() > 24) {
      int end = 23;
      if (end > 0 && Character.isHighSurrogate(v.charAt(end - 1))) end--;
      v = v.substring(0, end).trim();
    }
    return v;
  }

  /** Reads the stored history (newest first, at most MAX_RECORDS). A damaged value is an empty list. */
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
      Object okVal = m.get("ok");
      Object atVal = m.get("at");
      if (!(okVal instanceof Boolean)) continue;
      long at = wholeNumber(atVal);
      if (at <= 0L || at > MAX_AT_MS) continue;
      boolean ok = (Boolean) okVal;
      Object errVal = m.get("error");
      String err = !ok && errVal instanceof String ? sanitizeError((String) errVal) : "";
      // v1.3.10: the optional elapsed ms — wrong types, non-positive, fractional or over-cap
      // values read as 0 (no elapsed shown); old records without "ms" stay valid.
      long elapsedMs = cleanElapsed(wholeNumber(m.get("ms")));
      // v1.3.11: the optional full failure detail (string only, cleaned + token-masked); an old
      // record without "detail" or with a wrong-typed value falls back to the card error.
      Object detailVal = m.get("detail");
      String detail = !ok && detailVal instanceof String ? sanitizeDetail((String) detailVal) : "";
      out.add(new Record(ok, at, err, elapsedMs, ok ? "" : detail));
    }
    return out;
  }

  /**
   * An integral JSON number inside the sane time range, or -1.
   *
   * <p>v1.3.22 audit (PadFont v1.3.19 parity): only true JSON integer literals (Long/Integer/
   * Short/Byte) are accepted. A Double that happens to be integral ({@code 1e12},
   * {@code 1798600000000.0}, NaN/Infinity) is rejected like any other damaged value — the strict
   * JSON reader yields Long for an integer literal and Double for an exponent/fraction literal.
   */
  static long wholeNumber(Object v) {
    if (v instanceof Long || v instanceof Integer || v instanceof Short || v instanceof Byte) {
      return ((Number) v).longValue();
    }
    return -1L;
  }

  // ---------------------------------------------------------------- v1.3.22 undo-once messages

  /** v1.3.22 (PayCal v0.6.6 parity): title of the one-shot undo dialog after clearing the check history. */
  public static String clearUndoTitle() {
    return Lang.t("update_check_undo_title");
  }

  /** v1.3.22: body of the one-shot undo dialog — the cleared count and the one-time promise ("" for 0). */
  public static String clearUndoBody(int count) {
    if (count <= 0) return "";
    return Lang.f("update_check_undo_body", count);
  }

  /** v1.3.22: toast after a successful undo — {@code 3건을 되돌렸습니다}. */
  public static String undoDoneToast(int count) {
    return count > 0 ? Lang.f("update_undo_done", count) : Lang.t("update_undo_none");
  }

  /** v1.3.22: toast when there was nothing to restore (new records arrived or already undone). */
  public static String undoNoneToast() {
    return Lang.t("update_undo_none");
  }

  /**
   * v1.3.24 (PadGuard v0.3.14 parity): true when a recreated screen may re-show the [되돌리기]
   * confirmation for the remembered check stash — the stash still holds records, its count is
   * positive, and no new record has filled the stored history in between.
   */
  public static boolean canUndo(String stashRaw, int count, String storedRaw) {
    if (stashRaw == null || stashRaw.isEmpty() || count <= 0) return false;
    // Same condition the undo itself enforces: the stored history parses to no records.
    return storedRaw == null || parse(storedRaw).isEmpty();
  }

  /** v1.3.10: the same append with no elapsed time (0 ms). */
  public static String append(String raw, boolean ok, long atMs, String error) {
    return append(raw, ok, atMs, error, 0L);
  }

  /**
   * Puts one new result in front of the stored history and serialises the newest MAX_RECORDS
   * entries as compact JSON. A time of 0 or below (or beyond the sane clock range) is not stored;
   * a damaged old value is ignored.
   *
   * <p>v1.3.21: cleaned records fit {@link #MAX_RAW_CHARS} (16,384) ten times over, but if a
   * hostile failure text ever pushed the JSON over the cap, the oldest records are dropped one
   * at a time so {@link #parse(String)} never rejects the whole stored value as damaged.
   */
  public static String append(
      String raw, boolean ok, long atMs, String error, long elapsedMs) {
    List<Record> prev = parse(raw);
    List<Record> all = new ArrayList<>(MAX_RECORDS);
    if (atMs > 0L && atMs <= MAX_AT_MS) {
      all.add(
          new Record(
              ok, atMs, ok ? "" : sanitizeError(error), elapsedMs, ok ? "" : sanitizeDetail(error)));
    }
    for (Record r : prev) {
      if (all.size() >= MAX_RECORDS) break;
      if (r != null) all.add(r);
    }
    if (all.isEmpty()) return "";
    String json = toJson(all);
    while (json.length() > MAX_RAW_CHARS && all.size() > 1) {
      all.remove(all.size() - 1);
      json = toJson(all);
    }
    return json.length() <= MAX_RAW_CHARS ? json : "";
  }

  /** v1.3.21: serialises the check-history list to compact JSON in one place. */
  private static String toJson(List<Record> all) {
    StringBuilder b = new StringBuilder("[");
    for (int i = 0; i < all.size(); i++) {
      Record r = all.get(i);
      if (i > 0) b.append(',');
      b.append("{\"ok\":").append(r.ok)
          .append(",\"at\":").append(r.atMs)
          .append(",\"error\":").append(jsonString(r.error));
      if (r.elapsedMs > 0L) b.append(",\"ms\":").append(r.elapsedMs);
      // v1.3.11: the full detail is stored only when it adds something over the card error.
      if (!r.detail.isEmpty() && !r.detail.equals(r.error)) {
        b.append(",\"detail\":").append(jsonString(r.detail));
      }
      b.append('}');
    }
    return b.append(']').toString();
  }

  /** Minimal JSON string literal (only control / quote / backslash need escaping after sanitizeError). */
  static String jsonString(String s) {
    if (s == null) return "\"\"";
    StringBuilder b = new StringBuilder("\"");
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c == '"' || c == '\\') {
        b.append('\\').append(c);
      } else if (c < 0x20 || c == 0x7F) {
        b.append(String.format(Locale.ROOT, "\\u%04x", (int) c));
      } else {
        b.append(c);
      }
    }
    return b.append('"').toString();
  }
}
