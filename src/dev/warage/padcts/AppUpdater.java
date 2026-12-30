// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Pure-Java update core for PadCTS v1.2 (no Android imports, so the desktop JVM tests cover
 * every decision the app makes: GitHub release JSON parsing, semver comparison, SHA-256
 * verification and the daily check interval).
 *
 * <p>The app side ({@link UpdateCenter}) only adds Android glue: SharedPreferences, the download
 * cache, the glass pop-up dialog and the install intent.
 */
public final class AppUpdater {
  private AppUpdater() {}

  /** GitHub repository the in-app updater checks. */
  public static final String REPO = "WaraGe/PadCTS";
  /** Latest published (non-prerelease) release API endpoint. */
  public static final String API_LATEST = "https://api.github.com/repos/" + REPO + "/releases/latest";
  /** Human-readable release page (also used for the manual link). */
  public static final String RELEASES_LATEST = "https://github.com/" + REPO + "/releases/latest";
  /**
   * Release page of one tag. Used when the REST API is unavailable (v1.1.2): the
   * {@code /releases/latest} redirect gives the tag, the download URLs follow the repository's
   * {@code PadCTS-<version>.apk} naming rule.
   */
  public static final String RELEASES_TAG_BASE = "https://github.com/" + REPO + "/releases/tag/";
  /** Tagged asset download base (fallback path). */
  public static final String RELEASES_DOWNLOAD_BASE =
      "https://github.com/" + REPO + "/releases/download/";
  /** User-Agent sent with every update request. */
  public static final String USER_AGENT = "PadCTS/1.3.26";
  /**
   * v1.3.3 (SmoothOS v0.4.2 cross-patch): maximum length of any update URL (check, release
   * page, tag Location, download and redirect hops). GitHub's real release-asset 302 Location
   * carries a signed query of about 941 characters, so the cap must stay at 2048 (an older 500
   * character cap in the sibling app refused the real redirect).
   */
  public static final int DOWNLOAD_URL_MAX = 2048;
  /** Connect/read timeout for the release check. */
  public static final int TIMEOUT_MS = 8000;
  /**
   * v1.3.1: maximum redirect hops followed by the release API check (every hop, including the
   * first URL, is re-validated with {@link #isAllowedCheckUrl(String)}).
   */
  public static final int MAX_REDIRECT_HOPS = 5;
  /** Download timeout for the APK (bytes can be slower than the JSON check). */
  public static final int DOWNLOAD_TIMEOUT_MS = 20000;
  /**
   * Maximum APK size accepted from the update asset (sanity cap).
   * v1.3.12: 20 MB → 64 MB (PadFont v1.3.8 · PayCal v0.5.6 · NextStop v0.1.30 parity) — the
   * declared Content-Length is refused above this before a single byte is read.
   */
  public static final int MAX_APK_BYTES = 64 * 1024 * 1024;
  /** v1.3.12: total tries of one update-APK download (first try + 2 retries). */
  public static final int DOWNLOAD_MAX_TRIES = 3;
  /** v1.3.12: pause after failed try 1 → 800 ms, after failed try 2 → 1,600 ms (×failedAttempt). */
  public static final long DOWNLOAD_RETRY_BASE_MS = 800L;
  /** v1.3.12: whole-download wall-clock budget (3 minutes) shared by every try and retry pause. */
  public static final int DOWNLOAD_TOTAL_MS = 180_000;
  /** v1.3.12: consecutive zero-byte reads tolerated before a stream is called stalled. */
  static final int ZERO_READ_LIMIT = 64;
  /**
   * v1.3.13: progress throttle — after the first (0, total) call, the next update is posted only
   * once at least this many bytes arrived AND (with a known total) the whole percent changed, or
   * on the final byte (100%). A 1.39 MB file therefore reports about 20 times instead of once
   * per 16 KB chunk.
   */
  public static final long PROGRESS_MIN_STEP_BYTES = 64L * 1024L;

  /**
   * v1.3.5: true for a plausible APK asset size — strictly positive and within {@link
   * #MAX_APK_BYTES}. 0 (unknown / API-less fallback), negative values and huge or overflowing
   * numbers from remote release JSON are all rejected.
   */
  public static boolean isValidAssetSize(long size) {
    return size > 0L && size <= MAX_APK_BYTES;
  }

  /** v1.3.5: returns {@code size} when {@link #isValidAssetSize(long)} accepts it, else 0 (unknown). */
  public static long cleanAssetSize(long size) {
    return isValidAssetSize(size) ? size : 0L;
  }
  /** Automatic check interval: once a day after a successful check. */
  public static final long CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L;
  /** After a failed check (offline / 403), try again quietly this much sooner than a full day. */
  public static final long FAILED_RETRY_MS = 15L * 60L * 1000L;
  /** How long [나중에] (later) holds back the automatic prompt for the same version. */
  public static final long SNOOZE_MS = 24L * 60L * 60L * 1000L;

  public static final String APK_PREFIX = "PadCTS-";
  public static final String APK_SUFFIX = ".apk";
  public static final String SHA_SUFFIX = ".apk.sha256";
  /**
   * v1.3.26 (NextStop v0.1.42 · PadFont v1.3.23 · PadGuard v0.3.15 parity): a {@code .part} file
   * younger than six hours may belong to a download that is still running, so {@link UpdateStorage}
   * leaves it alone — the same rule the stale-file cleanup uses.
   */
  public static final long STALE_PART_AGE_MS = 6L * 60L * 60L * 1000L;
  /** Authority of the app-private ContentProvider that serves only cache/updates/*.apk. */
  public static final String PROVIDER_AUTHORITY = "dev.warage.padcts.updates";
  public static final String APK_MIME = "application/vnd.android.package-archive";

  // ---------------------------------------------------------------- v1.2.9 update card helpers

  /** Signer comparison states (same values as UpdateCenter.SIGNER_* and the install summary). */
  public static final int SIGNER_UNKNOWN = 0, SIGNER_MATCH = 1, SIGNER_MISMATCH = 2;

  /**
   * Short display form of a verified SHA-256 for the one-line install summary: the first 12 hex
   * characters plus an ellipsis. Anything shorter (or null) comes back trimmed and unchanged.
   */
  public static String shortSha(String sha) {
    if (sha == null) return "";
    String s = sha.trim();
    if (s.length() <= 16) return s;
    return s.substring(0, 12) + "\u2026";
  }

  /**
   * v1.3.2: short signing-certificate fingerprint for the update card — the first 8 hex
   * characters, an ellipsis and the last 6 hex characters of a SHA-256
   * (e.g. "baebebd3\u202666fdff"). Anything that is not a 64-hex digest returns "".
   */
  public static String shortFingerprint(String sha256) {
    if (!isSha256Hex(sha256)) return "";
    String s = sha256.toLowerCase(Locale.ROOT);
    return s.substring(0, 8) + "\u2026" + s.substring(s.length() - 6);
  }

  /**
   * v1.3.20 (PadFont v1.3.17 parity): true only for the short fingerprint shape produced by
   * {@link #shortFingerprint(String)} — 8 hex digits, one ellipsis, 6 hex digits (15 chars). Used by
   * {@link SignerCache} so a foreign or malformed value never enters the cache.
   */
  public static boolean isShortFingerprint(String s) {
    if (s == null) return false;
    String fp = s.trim();
    if (fp.length() != 15 || fp.charAt(8) != '\u2026') return false;
    for (int i = 0; i < fp.length(); i++) {
      if (i == 8) continue;
      if (!isHexDigit(fp.charAt(i))) return false;
    }
    return true;
  }

  /** Lang key of the signer part of the pending-APK install summary (v1.2.9). */
  public static String signerSummaryKey(int signerState) {
    if (signerState == SIGNER_MATCH) return "update_signer_match";
    if (signerState == SIGNER_MISMATCH) return "update_signer_mismatch";
    return "update_signer_unknown";
  }

  /**
   * v1.2.9: the release page the update card opens. The checked release's {@code html_url} is
   * used only when it passes the same validation as the update metadata ({@link
   * GuideLinks#isWebUrl} + {@link #isAllowedCheckUrl}); otherwise the fixed https latest-releases
   * page of this repository. Never returns a non-https or off-GitHub URL.
   *
   * <p>v1.3.5 cross-patch confirmation: {@link #isAllowedReleasePageUrl(String)} delegates to
   * {@link #isAllowedCheckUrl(String)} → {@link #hasSafePath(String)}, so a {@code .} / {@code
   * ..} dot segment (e.g. {@code .../releases/tag/../tag/v9}) is refused and the fixed latest
   * page is returned instead.
   */
  public static String releasePageUrl(String checkedHtmlUrl) {
    if (checkedHtmlUrl != null
        && GuideLinks.isWebUrl(checkedHtmlUrl)
        && isAllowedReleasePageUrl(checkedHtmlUrl)) {
      return checkedHtmlUrl;
    }
    return RELEASES_LATEST;
  }

  /**
   * v1.3.1 (PadFont v1.2.9 parity): the release page the update card opens must be an https
   * github.com page of THIS repository's releases ({@code /WaraGe/PadCTS/releases/...}) — not
   * an API URL, another repository or a path with dot segments.
   */
  public static boolean isAllowedReleasePageUrl(String url) {
    if (url == null) return false;
    String u = url.trim();
    if (u.isEmpty() || u.length() > DOWNLOAD_URL_MAX || !u.equals(url)) return false;
    if (!hasUrlSafeChars(u)) return false;
    if (!u.startsWith("https://github.com/" + REPO + "/releases/")) return false;
    return isAllowedCheckUrl(u);
  }

  // ---------------------------------------------------------------- data

  /** One release asset from the GitHub API. */
  public static final class Asset {
    public final String name;
    public final String url;
    public final long size;
    /** API "digest" field, e.g. "sha256:ab12…"; may be null on older GitHub responses. */
    public final String digest;

    public Asset(String name, String url, long size, String digest) {
      this.name = name == null ? "" : name;
      this.url = url == null ? "" : url;
      // v1.3.5 (SmoothOS v0.4.4 cross-patch): remote release JSON is untrusted. A 0, negative
      // or overflowing/over-cap size (for example 1e30 parses to Long.MAX_VALUE) is refused and
      // stored as 0 (unknown), so the update card can never print a bogus "TB" size.
      this.size = cleanAssetSize(size);
      this.digest = digest;
    }
  }

  /** Parsed subset of GitHub's /releases/latest response. */
  public static final class ReleaseInfo {
    public final String tag;
    public final String version;
    public final String name;
    public final String body;
    public final String htmlUrl;
    public final List<Asset> assets;
    public final boolean prerelease;
    public final boolean draft;

    public ReleaseInfo(
        String tag,
        String version,
        String name,
        String body,
        String htmlUrl,
        List<Asset> assets) {
      this(tag, version, name, body, htmlUrl, assets, false, false);
    }

    public ReleaseInfo(
        String tag,
        String version,
        String name,
        String body,
        String htmlUrl,
        List<Asset> assets,
        boolean prerelease,
        boolean draft) {
      this.tag = tag == null ? "" : tag;
      this.version = version == null ? "" : version;
      this.name = name == null ? "" : name;
      this.body = body == null ? "" : body;
      this.htmlUrl = htmlUrl == null ? "" : htmlUrl;
      this.assets = assets == null ? Collections.<Asset>emptyList() : assets;
      this.prerelease = prerelease;
      this.draft = draft;
    }

    /** First line of the release notes, for compact status text. */
    public String title() {
      if (!name.isEmpty()) return name;
      return version.isEmpty() ? tag : "v" + version;
    }
  }

  /** Result of checking the latest release: either ok with a release, or an error message. */
  public static final class CheckResult {
    public final boolean ok;
    public final ReleaseInfo release;
    public final String error;

    private CheckResult(boolean ok, ReleaseInfo release, String error) {
      this.ok = ok;
      this.release = release;
      this.error = error;
    }

    public static CheckResult ok(ReleaseInfo release) {
      return new CheckResult(true, release, null);
    }

    public static CheckResult error(String error) {
      return new CheckResult(false, null, error == null ? "" : error);
    }
  }

  // ---------------------------------------------------------------- versions

  /** Strips a leading "v"/"V" and whitespace from a release tag ("v1.0.0" → "1.0.0"). */
  public static String normalizeVersion(String tag) {
    if (tag == null) return "";
    String v = tag.trim();
    if (v.startsWith("v") || v.startsWith("V")) v = v.substring(1);
    return v.trim();
  }

  /** Builds the APK file name for a version ("1.0.0" → "PadCTS-1.0.0.apk"). */
  public static String apkFileName(String version) {
    return APK_PREFIX + normalizeVersion(version) + APK_SUFFIX;
  }

  /**
   * Compares two dotted versions numerically: negative when {@code a < b}, zero when equal,
   * positive when {@code a > b}. A pre-release suffix ("-beta.2" / "+build") sorts before the
   * plain release of the same core version; missing numeric parts count as 0.
   */
  public static int compareVersions(String a, String b) {
    String va = normalizeVersion(a);
    String vb = normalizeVersion(b);
    String coreA = core(va);
    String coreB = core(vb);
    String[] pa = coreA.isEmpty() ? new String[0] : coreA.split("\\.");
    String[] pb = coreB.isEmpty() ? new String[0] : coreB.split("\\.");
    int n = Math.max(pa.length, pb.length);
    for (int i = 0; i < n; i++) {
      int na = i < pa.length ? leadingInt(pa[i]) : 0;
      int nb = i < pb.length ? leadingInt(pb[i]) : 0;
      if (na != nb) return na < nb ? -1 : 1;
    }
    boolean preA = hasPrerelease(va);
    boolean preB = hasPrerelease(vb);
    if (preA != preB) return preA ? -1 : 1;
    if (preA) return preSuffix(va).compareTo(preSuffix(vb));
    return 0;
  }

  /** True when {@code latest} is strictly newer than {@code current}. */
  public static boolean isNewer(String current, String latest) {
    return compareVersions(latest, current) > 0;
  }

  private static String core(String v) {
    int cut = v.length();
    int dash = v.indexOf('-');
    if (dash >= 0 && dash < cut) cut = dash;
    int plus = v.indexOf('+');
    if (plus >= 0 && plus < cut) cut = plus;
    return v.substring(0, cut).trim();
  }

  private static boolean hasPrerelease(String v) {
    int cut = v.indexOf('+');
    String noBuild = cut >= 0 ? v.substring(0, cut) : v;
    return noBuild.indexOf('-') >= 0;
  }

  private static String preSuffix(String v) {
    int cut = v.indexOf('+');
    String noBuild = cut >= 0 ? v.substring(0, cut) : v;
    int dash = noBuild.indexOf('-');
    return dash >= 0 ? noBuild.substring(dash + 1) : "";
  }

  private static int leadingInt(String part) {
    int i = 0;
    while (i < part.length() && Character.isDigit(part.charAt(i))) i++;
    if (i == 0) return 0;
    try {
      return Integer.parseInt(part.substring(0, i));
    } catch (NumberFormatException e) {
      return 0;
    }
  }

  /** True when the automatic daily check should run now. */
  public static boolean shouldAutoCheck(long lastCheckMs, long nowMs) {
    return shouldAutoCheck(lastCheckMs, true, nowMs);
  }

  /**
   * True when the automatic check should run now: a full day after a successful check, but only
   * {@link #FAILED_RETRY_MS} after a failed one (offline / 403) so one transient error no longer
   * hides a new release for 24 hours.
   */
  public static boolean shouldAutoCheck(long lastCheckMs, boolean lastCheckOk, long nowMs) {
    if (lastCheckMs <= 0L) return true;
    if (nowMs < lastCheckMs) return true; // clock moved back: check rather than wait forever
    return nowMs - lastCheckMs >= (lastCheckOk ? CHECK_INTERVAL_MS : FAILED_RETRY_MS);
  }

  /** True while [나중에] (later) holds back the automatic prompt for the same version. */
  public static boolean snoozeActive(
      String version, String snoozedVersion, long snoozedUntilMs, long nowMs) {
    if (version == null || version.isEmpty() || snoozedVersion == null) return false;
    if (!version.equals(snoozedVersion)) return false;
    return snoozedUntilMs > 0L && nowMs < snoozedUntilMs && nowMs >= snoozedUntilMs - SNOOZE_MS;
  }

  /** Version inside a release APK file name ("PadCTS-1.1.1.apk" → "1.1.1"), or "". */
  public static String versionFromApkName(String name) {
    if (name == null) return "";
    String n = name.trim();
    if (!n.startsWith(APK_PREFIX) || !n.endsWith(APK_SUFFIX)) return "";
    String v = n.substring(APK_PREFIX.length(), n.length() - APK_SUFFIX.length());
    return v.trim();
  }

  /**
   * True when a downloaded pending APK is still newer than the installed version. Once the user
   * has installed it (same or older), the cached file is stale and the card must stop offering it.
   */
  public static boolean pendingStillUseful(String pendingFileName, String currentVersion) {
    String pendingVersion = versionFromApkName(pendingFileName);
    if (pendingVersion.isEmpty()) return false;
    return isNewer(currentVersion, pendingVersion);
  }

  /** No pending APK was ever recorded (nothing to show, nothing to forget). */
  public static final int PENDING_NONE = 0;
  /** The recorded APK is a safe name, exists on disk and is still newer: offer it. */
  public static final int PENDING_USE = 1;
  /** A pending name is recorded but cannot be used (file gone, bad name, already installed): forget it. */
  public static final int PENDING_CLEAR = 2;

  /**
   * Decides what UpdateCenter.pendingApk() should do with the recorded pending APK name (v1.1.6).
   *
   * <p>v1.1.5 cleared the {@code pending_apk}/{@code pending_sha} preferences only when the APK was
   * stale (already installed). When the file was missing (the OS cleared {@code cache/updates},
   * the user removed it) or the stored name was not a safe file name, the method returned "" but
   * left both keys behind, so the stale name/SHA stayed in preferences forever. PENDING_CLEAR
   * tells the caller to remove both keys in every one of those cases.
   */
  public static int pendingState(
      String pendingFileName, boolean validName, boolean fileExists, String currentVersion) {
    if (pendingFileName == null || pendingFileName.isEmpty()) return PENDING_NONE;
    if (!validName || !fileExists) return PENDING_CLEAR;
    if (!pendingStillUseful(pendingFileName, currentVersion)) return PENDING_CLEAR;
    return PENDING_USE;
  }

  /**
   * Compares the signing-certificate SHA-256 digests of the installed app and a downloaded APK
   * (order-insensitive, case-insensitive). Android refuses to overwrite an app when the signer
   * differs (INSTALL_FAILED_UPDATE_INCOMPATIBLE); the app checks first so it can say so plainly.
   * This is the exact-set test; {@link #signerSetCoveredBy} additionally accepts a rotated APK
   * whose signing lineage still names the installed signer.
   */
  public static boolean sameSignerSets(String[] installed, String[] apk) {
    if (installed == null || apk == null || installed.length == 0 || apk.length == 0) return false;
    List<String> a = normalizedDigests(installed);
    List<String> b = normalizedDigests(apk);
    if (a.isEmpty() || b.isEmpty() || a.size() != b.size()) return false;
    Collections.sort(a);
    Collections.sort(b);
    return a.equals(b);
  }

  private static List<String> normalizedDigests(String[] digests) {
    List<String> out = new ArrayList<>();
    for (String d : digests) {
      if (d == null) continue;
      String t = d.trim().toLowerCase(Locale.ROOT);
      if (isSha256Hex(t)) out.add(t);
    }
    return out;
  }

  /**
   * True when every signer digest of the installed app is also in the APK's signer list
   * (v1.1.3). For an ordinary re-sign the two sets are equal and {@link #sameSignerSets} already
   * says so. With Android's APK Signature Scheme v3 key rotation, the new APK's
   * {@code getSigningCertificateHistory()} lists its new key first and the previous key that
   * signed the installed app after it — the installed set is then a strict subset, and Android
   * accepts the update through the lineage proof. Demanding equality there raised a false
   * "different signing key — uninstall first" warning. The archive's multiple-signer set never
   * grows in practice; if it did, this check only says "same key family", never blocks.
   */
  public static boolean signerSetCoveredBy(String[] installed, String[] apk) {
    if (installed == null || apk == null || installed.length == 0 || apk.length == 0) return false;
    List<String> a = normalizedDigests(installed);
    List<String> b = normalizedDigests(apk);
    if (a.isEmpty() || b.isEmpty()) return false;
    return b.containsAll(a);
  }

  // ---------------------------------------------------------------- JSON parsing

  /**
   * v1.3.7: strict JSON reader shared with {@link UpdateHistory} (one complete JSON value, no
   * trailing garbage, nesting capped at 64). Returns null on any parse error — never throws.
   */
  static Object parseJsonValue(String json) {
    if (json == null) return null;
    try {
      return new JsonParser(json).parseDocument();
    } catch (RuntimeException e) {
      return null;
    } catch (StackOverflowError e) {
      return null;
    }
  }

  /** Parses GitHub's /releases/latest JSON. Returns null when the payload is not usable. */
  public static ReleaseInfo parseReleaseJson(String json) {
    if (json == null) return null;
    Object root;
    try {
      // v1.2.5 strict parser: the whole document must be one JSON value (no trailing garbage),
      // literals/numbers/escapes/strings/duplicate keys are validated strictly, nesting is capped.
      root = new JsonParser(json).parseDocument();
    } catch (RuntimeException e) {
      return null;
    } catch (StackOverflowError e) {
      return null;
    }
    if (!(root instanceof Map)) return null;
    Map<?, ?> map = (Map<?, ?>) root;
    // v1.3.9 audit (PayCal v0.5.3 · NextStop v0.1.28 strict JSON types): tag_name must be a plain
    // string whose normalized value is a real dotted version — before, numbers/arrays/objects
    // were coerced with String.valueOf and a tag like "v\u202e…" or "v" reached the update card
    // and prefs raw. Optional name/body/html_url must be string-or-null, prerelease/draft must be
    // a real JSON boolean (absent = false, any other type rejects the payload).
    Object tagRaw = map.get("tag_name");
    if (!(tagRaw instanceof String)) return null;
    String tag = ((String) tagRaw).trim();
    if (tag.isEmpty()) return null;
    String version = normalizeVersion(tag);
    if (!isValidVersion(version)) return null;
    if (!isStringOrNull(map.get("name"))
        || !isStringOrNull(map.get("body"))
        || !isStringOrNull(map.get("html_url"))) return null;
    String name = str(map.get("name"));
    String body = str(map.get("body"));
    // v1.2.8 audit: the release page URL comes from remote JSON and is persisted for display /
    // future opening, so it must satisfy the same https GitHub-host rule as guide and download
    // links (no javascript:/http hosts, whitespace or invisible characters). Invalid -> "".
    String htmlUrl = str(map.get("html_url"));
    if (!GuideLinks.isWebUrl(htmlUrl) || !isAllowedCheckUrl(htmlUrl)) htmlUrl = "";
    Boolean preFlag = strictBool(map, "prerelease");
    Boolean draftFlag = strictBool(map, "draft");
    if (preFlag == null || draftFlag == null) return null;
    boolean prerelease = preFlag;
    boolean draft = draftFlag;
    List<Asset> assets = new ArrayList<>();
    Object rawAssets = map.get("assets");
    if (rawAssets != null && !(rawAssets instanceof List)) return null;
    if (rawAssets instanceof List) {
      for (Object o : (List<?>) rawAssets) {
        if (!(o instanceof Map)) continue;
        Map<?, ?> m = (Map<?, ?>) o;
        // v1.3.9 audit: asset name/url/digest must be string-or-null and size must be a JSON
        // number or an ASCII integer string — a wrong-typed field drops that asset instead of
        // being coerced into a bogus name/URL/digest text.
        if (!isStringOrNull(m.get("name"))
            || !isStringOrNull(m.get("browser_download_url"))
            || !isStringOrNull(m.get("digest"))
            || !isSizeValue(m.get("size"))) continue;
        String assetName = str(m.get("name"));
        if (assetName.isEmpty()) continue;
        String url = str(m.get("browser_download_url"));
        long size = num(m.get("size"));
        // v1.3.9 cross-patch (PadFont v1.3.7 · PayCal v0.5.3 · NextStop v0.1.28): only a
        // SHA-256 digest is kept — "sha256:<64 hex>" or a bare 64-hex value, lower-cased.
        // Another algorithm ("sha512:…", "md5:…") or a malformed value is refused (empty →
        // the release's .sha256 asset remains the only source).
        String digest = sha256Digest(str(m.get("digest")));
        assets.add(new Asset(assetName, url, size, digest == null ? "" : digest));
      }
    }
    return new ReleaseInfo(
        tag,
        version,
        name,
        body,
        htmlUrl,
        Collections.unmodifiableList(assets),
        prerelease,
        draft);
  }

  private static boolean isStringOrNull(Object o) {
    return o == null || o instanceof String;
  }

  /** Strict JSON boolean: absent → false, a real Boolean → its value, any other type → null (refuse). */
  private static Boolean strictBool(Map<?, ?> map, String key) {
    if (map == null || !map.containsKey(key)) return Boolean.FALSE;
    Object o = map.get(key);
    if (o instanceof Boolean) return (Boolean) o;
    return null;
  }

  /** Asset size must be absent/null, a JSON number, or an ASCII integer string. */
  private static boolean isSizeValue(Object o) {
    if (o == null) return true;
    if (o instanceof Number) return true;
    if (o instanceof String) {
      String s = ((String) o).trim();
      if (s.isEmpty()) return false;
      int i = (s.charAt(0) == '+' || s.charAt(0) == '-') ? 1 : 0;
      if (i == s.length()) return false;
      for (; i < s.length(); i++) {
        char c = s.charAt(i);
        if (c < '0' || c > '9') return false;
      }
      return true;
    }
    return false;
  }

  private static String str(Object o) {
    return o == null ? "" : String.valueOf(o);
  }

  private static long num(Object o) {
    if (o instanceof Number) return ((Number) o).longValue();
    if (o instanceof String) {
      try {
        return Long.parseLong(((String) o).trim());
      } catch (NumberFormatException ignored) {
      }
    }
    return 0L;
  }

  /** Minimal strict recursive-descent JSON reader (objects → LinkedHashMap, arrays → ArrayList). */
  private static final class JsonParser {
    private static final int MAX_DEPTH = 64;
    private final String s;
    private int i;
    private int depth;

    JsonParser(String s) {
      this.s = s;
    }

    /** Parses exactly one JSON value and rejects any trailing non-whitespace token. */
    Object parseDocument() {
      Object v = parseValue();
      ws();
      if (i != s.length()) throw new IllegalArgumentException("trailing data at " + i);
      return v;
    }

    Object parseValue() {
      ws();
      if (i >= s.length()) throw new IllegalArgumentException("empty JSON");
      if (++depth > MAX_DEPTH) throw new IllegalArgumentException("nesting too deep");
      try {
        char c = s.charAt(i);
        switch (c) {
          case '{':
            return object();
          case '[':
            return array();
          case '"':
            return string();
          case 't':
            expectWord("true");
            return Boolean.TRUE;
          case 'f':
            expectWord("false");
            return Boolean.FALSE;
          case 'n':
            expectWord("null");
            return null;
          default:
            return number();
        }
      } finally {
        depth--;
      }
    }

    private void ws() {
      while (i < s.length()) {
        char c = s.charAt(i);
        if (c == ' ' || c == '\n' || c == '\r' || c == '\t') i++;
        else break;
      }
    }

    /** A literal must be followed by a JSON delimiter (or end) — "trueX" is not true. */
    private void expectWord(String word) {
      if (!s.startsWith(word, i)) throw new IllegalArgumentException("bad literal at " + i);
      int end = i + word.length();
      if (end < s.length()) {
        char c = s.charAt(end);
        if (!(c == ' ' || c == '\n' || c == '\r' || c == '\t' || c == ',' || c == ']' || c == '}')) {
          throw new IllegalArgumentException("bad literal at " + i);
        }
      }
      i = end;
    }

    private Map<String, Object> object() {
      Map<String, Object> map = new LinkedHashMap<>();
      i++; // {
      ws();
      if (i < s.length() && s.charAt(i) == '}') {
        i++;
        return map;
      }
      while (true) {
        ws();
        if (i >= s.length() || s.charAt(i) != '"')
          throw new IllegalArgumentException("expected key at " + i);
        String key = string();
        if (map.containsKey(key)) throw new IllegalArgumentException("duplicate key " + key);
        ws();
        if (i >= s.length() || s.charAt(i) != ':')
          throw new IllegalArgumentException("expected : at " + i);
        i++;
        map.put(key, parseValue());
        ws();
        if (i >= s.length()) throw new IllegalArgumentException("unterminated object");
        char c = s.charAt(i++);
        if (c == '}') return map;
        if (c != ',') throw new IllegalArgumentException("expected , or } at " + (i - 1));
      }
    }

    private List<Object> array() {
      List<Object> list = new ArrayList<>();
      i++; // [
      ws();
      if (i < s.length() && s.charAt(i) == ']') {
        i++;
        return list;
      }
      while (true) {
        list.add(parseValue());
        ws();
        if (i >= s.length()) throw new IllegalArgumentException("unterminated array");
        char c = s.charAt(i++);
        if (c == ']') return list;
        if (c != ',') throw new IllegalArgumentException("expected , or ] at " + (i - 1));
      }
    }

    private String string() {
      StringBuilder sb = new StringBuilder();
      i++; // opening quote
      while (i < s.length()) {
        char c = s.charAt(i++);
        if (c == '"') return sb.toString();
        if (c < 0x20) throw new IllegalArgumentException("raw control char in string at " + (i - 1));
        if (c != '\\') {
          sb.append(c);
          continue;
        }
        if (i >= s.length()) throw new IllegalArgumentException("bad escape");
        char e = s.charAt(i++);
        switch (e) {
          case '"':
            sb.append('"');
            break;
          case '\\':
            sb.append('\\');
            break;
          case '/':
            sb.append('/');
            break;
          case 'b':
            sb.append('\b');
            break;
          case 'f':
            sb.append('\f');
            break;
          case 'n':
            sb.append('\n');
            break;
          case 'r':
            sb.append('\r');
            break;
          case 't':
            sb.append('\t');
            break;
          case 'u':
            if (i + 4 > s.length()) throw new IllegalArgumentException("bad \\u escape");
            int code = 0;
            for (int k = 0; k < 4; k++) {
              int d = Character.digit(s.charAt(i + k), 16);
              if (d < 0) throw new IllegalArgumentException("bad \\u escape");
              code = (code << 4) | d;
            }
            sb.append((char) code);
            i += 4;
            break;
          default:
            throw new IllegalArgumentException("bad escape \\" + e);
        }
      }
      throw new IllegalArgumentException("unterminated string");
    }

    /** Strict JSON number grammar: -?(0|[1-9][0-9]*)(\.[0-9]+)?([eE][+-]?[0-9]+)? */
    private Object number() {
      int start = i;
      if (i < s.length() && s.charAt(i) == '-') i++;
      if (i >= s.length()) throw new IllegalArgumentException("bad number at " + start);
      char c = s.charAt(i);
      if (c == '0') {
        i++;
        if (i < s.length() && s.charAt(i) >= '0' && s.charAt(i) <= '9') {
          throw new IllegalArgumentException("leading zero at " + start);
        }
      } else if (c >= '1' && c <= '9') {
        while (i < s.length() && s.charAt(i) >= '0' && s.charAt(i) <= '9') i++;
      } else {
        throw new IllegalArgumentException("unexpected char at " + start);
      }
      boolean real = false;
      if (i < s.length() && s.charAt(i) == '.') {
        real = true;
        i++;
        int fracStart = i;
        while (i < s.length() && s.charAt(i) >= '0' && s.charAt(i) <= '9') i++;
        if (i == fracStart) throw new IllegalArgumentException("bad fraction at " + start);
      }
      if (i < s.length() && (s.charAt(i) == 'e' || s.charAt(i) == 'E')) {
        real = true;
        i++;
        if (i < s.length() && (s.charAt(i) == '+' || s.charAt(i) == '-')) i++;
        int expStart = i;
        while (i < s.length() && s.charAt(i) >= '0' && s.charAt(i) <= '9') i++;
        if (i == expStart) throw new IllegalArgumentException("bad exponent at " + start);
      }
      String n = s.substring(start, i);
      try {
        if (!real) return Long.valueOf(Long.parseLong(n));
        return Double.valueOf(Double.parseDouble(n));
      } catch (NumberFormatException e) {
        throw new IllegalArgumentException("bad number " + n);
      }
    }
  }

  // ---------------------------------------------------------------- assets

  /** Picks the PadCTS APK asset for a release, preferring the exact "PadCTS-<version>.apk". */
  public static Asset pickApkAsset(ReleaseInfo release, String version) {
    if (release == null) return null;
    String expected = apkFileName(version == null || version.isEmpty() ? release.version : version);
    Asset fallback = null;
    for (Asset a : release.assets) {
      if (a.name.equals(expected)) return a;
      if (fallback == null
          && a.name.startsWith(APK_PREFIX)
          && a.name.endsWith(APK_SUFFIX)
          && !a.url.isEmpty()) {
        fallback = a;
      }
    }
    return fallback != null && !fallback.url.isEmpty() ? fallback : null;
  }

  /** Picks the ".apk.sha256" companion asset, if the release includes one. */
  public static Asset pickShaAsset(ReleaseInfo release, Asset apk) {
    if (release == null || apk == null) return null;
    String want = apk.name + ".sha256";
    for (Asset a : release.assets) {
      if (a.name.equals(want) || a.name.equals(apk.name.replace(APK_SUFFIX, SHA_SUFFIX))) {
        return a;
      }
    }
    return null;
  }

  /**
   * Resolves the expected SHA-256 hex digest: the API {@code digest} field ("sha256:…") when
   * present, otherwise the first 64-hex token from the downloaded {@code .sha256} file.
   */
  public static String expectedSha(Asset apk, String shaFileText) {
    if (apk != null) {
      String d = sha256Digest(apk.digest);
      if (d != null) return d;
    }
    return parseSha256Text(shaFileText);
  }

  /**
   * v1.3.9 cross-patch (PadFont v1.3.7 · PayCal v0.5.3 · NextStop v0.1.28): strict SHA-256
   * digest parsing for the GitHub API {@code digest} field. Only {@code sha256:<64 hex>}
   * (case-insensitive prefix) or a bare 64-hex value is accepted and returned lower-cased;
   * another algorithm ({@code sha512:<128 hex>}, {@code md5:<32 hex>}) or anything malformed
   * returns null. Before, only a leading {@code sha256:} was stripped and any other value was
   * length-checked without an algorithm check (so {@code md5:<64 hex>} slipped through).
   */
  public static String sha256Digest(String digest) {
    if (digest == null) return null;
    String d = digest.trim();
    if (d.isEmpty() || d.length() > 128) return null;
    int colon = d.indexOf(':');
    if (colon >= 0) {
      if (!"sha256".equalsIgnoreCase(d.substring(0, colon).trim())) return null;
      d = d.substring(colon + 1).trim();
    }
    return isSha256Hex(d) ? d.toLowerCase(Locale.ROOT) : null;
  }

  /**
   * v1.3.9 audit: strict parser for the downloaded {@code .sha256} asset text. Each non-empty
   * line must start with a 64-hex digest followed by end, whitespace or '*' (the usual
   * "<hex>  <file>" form); CR/LF/U+2028/U+2029 line breaks and stray BOMs are handled. A line
   * that embeds another 64-hex run, two conflicting digests or any malformed hash line rejects
   * the whole file (null). Before, the first 64-hex token anywhere in the text was taken, so a
   * crafted line could select a different digest than the one the file is about.
   */
  public static String parseSha256Text(String text) {
    return parseSha256Asset(text).digest;
  }

  /**
   * v1.3.18 (SmoothOS v0.5.7 parity): failure token of a published .sha256 asset whose own content
   * is damaged — distinct from a downloaded file that does not match (SHA-256 mismatch) and from
   * the API digest disagreeing with the checksum asset (digest-disagree).
   */
  public static final String SHA_ASSET = "sha-asset";
  /** v1.3.18: the cause codes of a damaged .sha256 asset. */
  public static final String ASSET_LEN65 = "len65";
  public static final String ASSET_NAME = "name";
  public static final String ASSET_TWO = "two";
  public static final String ASSET_EMPTY = "empty";
  public static final String ASSET_FORMAT = "format";

  /**
   * v1.3.18 (SmoothOS v0.5.7 parity): what {@link #parseSha256Asset(String)} found — the strict
   * lower-case 64-hex digest when the file is valid (otherwise null) and an empty cause on success
   * or one of {@link #ASSET_LEN65}·{@link #ASSET_NAME}·{@link #ASSET_TWO}·{@link #ASSET_EMPTY}·
   * {@link #ASSET_FORMAT} when it is not.
   */
  public static final class ShaAsset {
    public final String digest;
    public final String cause;

    ShaAsset(String digest, String cause) {
      this.digest = digest == null || digest.isEmpty() ? null : digest;
      this.cause = cause == null ? "" : cause;
    }

    public boolean ok() {
      return digest != null && cause.isEmpty();
    }
  }

  /**
   * v1.3.18: the same strict line parser as v1.3.9 ({@link #parseSha256Text(String)}) and the
   * reason a damaged asset was refused: every non-empty line must start with a 64-hex digest
   * followed by the end of the line or one of space, tab, '*'. The cause is chosen in a fixed
   * order — a 65+-hex run (len65), a digest inside a file name or elsewhere in a line (name), two
   * different valid digests on separate lines (two), an empty/blank file (empty), otherwise
   * another bad line (format). A valid file ignores plain lines without any digest, as before.
   */
  public static ShaAsset parseSha256Asset(String text) {
    if (text == null || text.isEmpty()) return new ShaAsset(null, ASSET_EMPTY);
    String body = text.replace("\uFEFF", "");
    String normalized =
        body.replace("\r\n", "\n")
            .replace('\r', '\n')
            .replace('\u2028', '\n')
            .replace('\u2029', '\n');
    String found = null;
    boolean any = false;
    boolean bad = false;
    boolean len65 = false;
    boolean name = false;
    boolean two = false;
    boolean format = false;
    for (String raw : normalized.split("\n", -1)) {
      String line = raw.trim();
      if (line.isEmpty()) continue;
      any = true;
      boolean startsHex64 = line.length() >= 64 && isSha256Hex(line.substring(0, 64));
      boolean validLine =
          startsHex64
              && (line.length() == 64
                  || line.charAt(64) == ' '
                  || line.charAt(64) == '\t'
                  || line.charAt(64) == '*');
      if (!validLine) {
        if (startsHex64) {
          bad = true;
          if (isHexDigit(line.charAt(64))) len65 = true;
          else format = true;
        } else if (containsSha256HexRun(line)) {
          bad = true;
          if (containsHexRun(line, 65)) len65 = true;
          else name = true;
        }
        continue;
      }
      String rest = line.length() > 64 ? line.substring(65) : "";
      if (containsSha256HexRun(rest)) {
        bad = true;
        if (containsHexRun(rest, 65)) len65 = true;
        else name = true;
        continue;
      }
      String hex = line.substring(0, 64).toLowerCase(Locale.ROOT);
      if (found != null && !found.equals(hex)) {
        two = true;
        bad = true;
      } else if (found == null) {
        found = hex;
      }
    }
    if (!any) return new ShaAsset(null, ASSET_EMPTY);
    if (!bad && found != null) return new ShaAsset(found, "");
    String cause =
        len65 ? ASSET_LEN65
            : name ? ASSET_NAME
                : two ? ASSET_TWO
                    : format ? ASSET_FORMAT : ASSET_FORMAT;
    return new ShaAsset(null, cause);
  }

  /** v1.3.18: true for one hexadecimal character (0-9, a-f, A-F). */
  private static boolean isHexDigit(char c) {
    return (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F');
  }

  /** True when a run of 64 consecutive hex characters appears anywhere in {@code s}. */
  private static boolean containsSha256HexRun(String s) {
    return containsHexRun(s, 64);
  }

  /** v1.3.18: true when a run of at least {@code min} consecutive hex characters appears in {@code s}. */
  private static boolean containsHexRun(String s, int min) {
    if (s == null || s.length() < min) return false;
    int run = 0;
    for (int i = 0; i < s.length(); i++) {
      run = isHexDigit(s.charAt(i)) ? run + 1 : 0;
      if (run >= min) return true;
    }
    return false;
  }

  /**
   * Reconciles the two independent SHA-256 sources: the API asset {@code digest} (64-hex, or
   * null) and the text of the release's {@code .sha256} asset. Returns the digest to verify
   * against, or null when neither source has a usable digest OR when both are present and
   * disagree (a swapped asset must never pass). v1.1.2 pairs this with the 403 fallback.
   */
  public static String reconcileSha(String apiDigestHex, String shaFileText) {
    String fromApi = isSha256Hex(apiDigestHex) ? apiDigestHex.toLowerCase(Locale.ROOT) : null;
    String fromFile = parseSha256Text(shaFileText);
    if (fromApi != null && fromFile != null) {
      return fromApi.equals(fromFile) ? fromApi : null;
    }
    return fromApi != null ? fromApi : fromFile;
  }

  /**
   * Extracts the tag (e.g. "v1.1.2") from a github.com {@code /releases/tag/<tag>} location.
   * Returns null when the location is not a release-tag URL. Query, fragment and extra path
   * parts are ignored.
   */
  public static String tagFromReleaseLocation(String location) {
    if (location == null) return null;
    String l = location.trim();
    int i = l.indexOf("/releases/tag/");
    if (i < 0) return null;
    String t = l.substring(i + "/releases/tag/".length());
    int cut = t.length();
    for (char stop : new char[] {'?', '#', '/'}) {
      int k = t.indexOf(stop);
      if (k >= 0 && k < cut) cut = k;
    }
    t = t.substring(0, cut).trim();
    if (t.isEmpty()) return null;
    for (int k = 0; k < t.length(); k++) {
      char ch = t.charAt(k);
      boolean ok =
          (ch >= 'a' && ch <= 'z')
              || (ch >= 'A' && ch <= 'Z')
              || (ch >= '0' && ch <= '9')
              || ch == '.'
              || ch == '_'
              || ch == '-'
              || ch == '+';
      if (!ok) return null;
    }
    return t;
  }

  /**
   * Builds a {@link ReleaseInfo} from just a tag using the repository's asset naming rule:
   * {@code .../releases/download/<tag>/PadCTS-<version>.apk} plus its {@code .sha256}. Release
   * notes and the API digest are unavailable on this path (empty / null); the .sha256 asset is
   * still downloaded and checked before installing.
   */
  public static ReleaseInfo fallbackRelease(String tag) {
    if (tag == null) return null;
    String t = tag.trim();
    if (t.isEmpty()) return null;
    // v1.3.8 cross-patch (NextStop v0.1.27 · PayCal v0.5.2 · PadRemote v0.1.25): the fallback
    // release must produce exactly the URLs the download policy accepts. Before, a tag such as
    // "1.3.8" (no v) or "V1.3.8" (uppercase) still built a release whose asset URL
    // (.../releases/download/<tag>/PadCTS-<ver>.apk) releaseDownloadPath then refused, so the
    // check "succeeded" and the download failed with "disallowed download url". Only the
    // canonical lowercase v<version> tag ("v" + normalizeVersion(tag) == tag, valid version)
    // is accepted now — the same rule releaseDownloadPath and the release page URL follow.
    if (!canonicalReleaseTag(t)) return null;
    String version = normalizeVersion(t);
    String apkName = apkFileName(version);
    String base = RELEASES_DOWNLOAD_BASE + t + "/";
    List<Asset> assets = new ArrayList<>();
    assets.add(new Asset(apkName, base + apkName, 0L, null));
    assets.add(new Asset(apkName + ".sha256", base + apkName + ".sha256", 0L, null));
    return new ReleaseInfo(
        t,
        version,
        "PadCTS " + t,
        "",
        RELEASES_TAG_BASE + t,
        Collections.unmodifiableList(assets),
        false,
        false);
  }

  /**
   * v1.3.8 cross-patch: true only for a canonical release tag — lower-case {@code v} followed by
   * the exact normalized version ({@code "v" + normalizeVersion(tag) == tag}) that {@link
   * #isValidVersion(String)} accepts. {@link #fallbackRelease(String)} and {@link
   * #releaseDownloadPath(String)} share this one rule, so every URL a fallback release builds
   * passes {@link #isAllowedDownloadUrl(String)}.
   */
  public static boolean canonicalReleaseTag(String tag) {
    if (tag == null) return false;
    if (!tag.startsWith("v")) return false;
    String version = normalizeVersion(tag);
    if (version.startsWith("v") || version.startsWith("V")) return false;
    if (!isValidVersion(version)) return false;
    return ("v" + version).equals(tag);
  }

  public static boolean isSha256Hex(String s) {
    if (s == null || s.length() != 64) return false;
    for (int i = 0; i < 64; i++) {
      char c = s.charAt(i);
      boolean hex = (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F');
      if (!hex) return false;
    }
    return true;
  }

  /** Lowercase hex SHA-256 of the given bytes. */
  public static String sha256Hex(byte[] data) {
    try {
      MessageDigest md = MessageDigest.getInstance("SHA-256");
      byte[] digest = md.digest(data == null ? new byte[0] : data);
      StringBuilder sb = new StringBuilder(digest.length * 2);
      for (byte b : digest) {
        sb.append(Character.forDigit((b >> 4) & 0xf, 16));
        sb.append(Character.forDigit(b & 0xf, 16));
      }
      return sb.toString();
    } catch (Exception e) {
      return "";
    }
  }

  /** True only when the data's SHA-256 matches a 64-hex expected digest. */
  public static boolean verifySha256(byte[] data, String expectedHex) {
    if (!isSha256Hex(expectedHex)) return false;
    String actual = sha256Hex(data);
    return actual.equalsIgnoreCase(expectedHex);
  }

  private static final Pattern SAFE_APK_NAME =
      Pattern.compile("PadCTS-[0-9A-Za-z](?:[0-9A-Za-z._-]{0,80}[0-9A-Za-z])?\\.apk");

  /**
   * True for a plain "PadCTS-<version>.apk" file name with no path parts (same rule as
   * UpdateProvider, which delegates here). v1.2.5 audit: the version part must start and end with
   * an ASCII letter/digit, may not contain "..", and the name must be its own base name — so
   * "PadCTS-..apk", "PadCTS-.apk", "PadCTS-1..2.apk" and any path separator are rejected.
   */
  public static boolean isSafeApkName(String name) {
    if (name == null || name.length() > 96) return false;
    if (name.indexOf("..") >= 0) return false;
    if (!SAFE_APK_NAME.matcher(name).matches()) return false;
    return new File(name).getName().equals(name);
  }

  /**
   * Writes SHA-256-verified update bytes into {@code dir} atomically (v1.1.4).
   *
   * <p>The bytes go to {@code <name>.part} first and are renamed over the destination only once
   * the write and fsync finished, so the replacement is a single same-filesystem rename. Older
   * {@code PadCTS-*.apk} files and stale {@code *.part} files are removed only <em>after</em> the
   * new APK is in place: a failed write (storage full, I/O error) leaves the previously verified
   * pending APK untouched and removes only the new partial file, instead of first deleting the
   * old APK and then failing. UpdateCenter used to delete old downloads before writing, so a
   * failed write lost the pending APK the install screen was about to use.
   */
  /** Opener of the {@code .part} file; the desktop tests inject a stream that fails unchecked. */
  interface StreamOpener {
    FileOutputStream open(File f) throws IOException;
  }

  public static File storeVerifiedApk(File dir, String fileName, byte[] bytes) throws IOException {
    return storeVerifiedApk(
        dir,
        fileName,
        bytes,
        new StreamOpener() {
          @Override
          public FileOutputStream open(File f) throws IOException {
            return new FileOutputStream(f);
          }
        });
  }

  static File storeVerifiedApk(File dir, String fileName, byte[] bytes, StreamOpener opener)
      throws IOException {
    if (dir == null || !isSafeApkName(fileName)) throw new IOException("unsafe update file name");
    if (bytes == null || bytes.length == 0) throw new IOException("empty update");
    if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("cache dir");
    // v1.3.12 audit: a symlinked cache dir would put the APK somewhere else — refuse it.
    if (isSymlink(dir)) throw new IOException("cache dir");
    File tmp = new File(dir, fileName + ".part");
    File dest = new File(dir, fileName);
    // v1.3.12 audit (NextStop v0.1.3/v0.1.6 parity): a planted .part link must not be followed.
    // Remove whatever sits at .part (the link itself, or a stale regular file left by an aborted
    // write) without following it; refuse when an undeletable entry (directory/special) remains.
    try {
      if (java.nio.file.Files.exists(tmp.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
        java.nio.file.Files.delete(tmp.toPath());
      }
      if (java.nio.file.Files.exists(tmp.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
        throw new IOException("unsafe partial file");
      }
    } catch (IOException | RuntimeException deleteFailed) {
      throw new IOException("unsafe partial file");
    }
    try {
      try (FileOutputStream out = opener.open(tmp)) {
        if (isSymlink(tmp) || !isRegularNoFollow(tmp)) throw new IOException("unsafe partial file");
        out.write(bytes);
        out.getFD().sync();
      }
    } catch (IOException e) {
      deletePart(tmp);
      throw e;
    } catch (RuntimeException | Error e) {
      // v1.1.6: an unchecked failure while writing/syncing/closing (e.g. an OOM or a ROM storage
      // wrapper throwing RuntimeException) also leaves no partial file behind.
      deletePart(tmp);
      throw e;
    }
    if (!tmp.renameTo(dest)) {
      // rename(2) replaces dest atomically on Android; fall back only if the rename refused.
      if (dest.exists() && !dest.delete()) {
        deletePart(tmp);
        throw new IOException("old file");
      }
      if (!tmp.renameTo(dest)) {
        deletePart(tmp);
        throw new IOException("rename failed");
      }
    }
    if (isSymlink(dest) || !isRegularNoFollow(dest)) {
      try {
        java.nio.file.Files.deleteIfExists(dest.toPath());
      } catch (IOException | RuntimeException ignored) {
      }
      throw new IOException("rename failed");
    }
    cleanupAfterVerified(dir, fileName);
    return dest;
  }

  /**
   * v1.3.12: deletes only a regular, non-symlink {@code .part} (never follows a planted link and
   * never touches a directory or special file).
   */
  private static void deletePart(File part) {
    if (part != null && !isSymlink(part) && isRegularNoFollow(part)) {
      //noinspection ResultOfMethodCallIgnored
      part.delete();
    }
  }

  /** True when {@code f} itself is a symbolic link (the link is not followed). */
  static boolean isSymlink(File f) {
    try {
      return f != null && java.nio.file.Files.isSymbolicLink(f.toPath());
    } catch (RuntimeException e) {
      return true;
    }
  }

  /** True when {@code f} is a regular file without following links. */
  static boolean isRegularNoFollow(File f) {
    try {
      return f != null
          && java.nio.file.Files.isRegularFile(f.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS);
    } catch (RuntimeException e) {
      return false;
    }
  }

  /**
   * v1.3.26 (NextStop v0.1.42 · PadFont v1.3.23 · PadGuard v0.3.15 parity): byte size of a regular
   * file without following symbolic links — 0 for a link, directory, special file, missing file
   * or error.
   */
  public static long regularFileSizeNoFollow(File f) {
    try {
      if (f == null || isSymlink(f) || !isRegularNoFollow(f)) return 0L;
      Object size =
          java.nio.file.Files.getAttribute(
              f.toPath(), "size", java.nio.file.LinkOption.NOFOLLOW_LINKS);
      return size instanceof Number ? Math.max(0L, ((Number) size).longValue()) : 0L;
    } catch (java.io.IOException | RuntimeException e) {
      return 0L;
    }
  }

  /**
   * v1.3.12: removes older PadCTS-* downloads (APK · .apk.part · .apk.idsig) from {@code dir}
   * after a new verified file is in place, keeping {@code fileName} and its .idsig. Only entries
   * of this app's naming prefix are touched (before, every "*.part" was deleted), and
   * directories/special files are skipped — a symbolic link is removed as the link itself.
   */
  static void cleanupAfterVerified(File dir, String fileName) {
    if (dir == null) return;
    final String keep = fileName == null ? "" : fileName;
    File[] old = dir.listFiles();
    if (old == null) return;
    for (File f : old) {
      String n = f.getName();
      if (n.equals(keep) || n.equals(keep + ".idsig")) continue;
      boolean link = isSymlink(f);
      if (!link && !isRegularNoFollow(f)) continue;
      boolean own = n.startsWith(APK_PREFIX);
      boolean oldApk = own && n.endsWith(APK_SUFFIX);
      boolean stalePart = own && n.endsWith(APK_SUFFIX + ".part");
      boolean staleIdsig = own && n.endsWith(APK_SUFFIX + ".idsig");
      if (oldApk || stalePart || staleIdsig) {
        //noinspection ResultOfMethodCallIgnored
        f.delete();
      }
    }
  }

  // ---------------------------------------------------------------- update provider projection

  /** Column names of {@link android.provider.OpenableColumns} used by UpdateProvider.query(). */
  public static final String COLUMN_DISPLAY_NAME = "_display_name";

  public static final String COLUMN_SIZE = "_size";

  /**
   * Sanitizes the projection a ContentResolver caller passed to UpdateProvider.query()
   * (v1.1.5). Unknown columns (for example {@code _data}) are kept so the caller sees the column
   * with a null value, but a null or blank column name is dropped: MatrixCursor would otherwise
   * be built with a null column name, which crashes callers that scan the cursor with
   * columnName.equals(...) and can break the window bridge when the cursor crosses a process.
   *
   * <p>A null projection (all columns) or one with no usable name falls back to
   * [_display_name, _size], the same two columns AndroidX FileProvider reports. The returned
   * array is always a fresh copy.
   */
  public static String[] sanitizeProjection(String[] projection) {
    String[] defaults = {COLUMN_DISPLAY_NAME, COLUMN_SIZE};
    if (projection == null) return defaults;
    String[] out = new String[projection.length];
    int n = 0;
    for (String col : projection) {
      if (col == null || col.trim().isEmpty()) continue;
      out[n++] = col;
    }
    if (n == 0) return defaults;
    return n == out.length ? out : java.util.Arrays.copyOf(out, n);
  }

  // ---------------------------------------------------------------- release notes summary

  /**
   * Turns the markdown release body into a short plain-text summary for the update dialog:
   * markdown markers are removed, blank lines collapsed, and the text cut at {@code maxChars}.
   */
  public static String summarizeBody(String body, int maxChars) {
    if (body == null) return "";
    StringBuilder sb = new StringBuilder();
    String[] lines = body.replace("\r\n", "\n").replace('\r', '\n').split("\n");
    for (String raw : lines) {
      // v1.2.8 audit: release notes are remote text shown in the update dialog. Clean every line
      // with the same Diagnostics rule as device output (ANSII/VT escapes, C0/C1 controls,
      // bidi/zero-width FORMAT characters, Unicode line separators) before markdown stripping.
      String line = Diagnostics.clean(raw);
      if (line.isEmpty()) continue;
      // v1.3.4 audit (SmoothOS v0.4.3 cross-patch): strip a run of heading '#' with one index
      // scan — the repeated substring(1).trim() was quadratic on a hostile release note made of
      // hundreds of thousands of '#' and ran on the UI thread when the update card rendered.
      int hash = 0;
      int hashLen = line.length();
      while (hash < hashLen && line.charAt(hash) == '#') hash++;
      if (hash > 0) line = line.substring(hash).trim();
      if (line.startsWith("- ") || line.startsWith("* ")) line = "• " + line.substring(2).trim();
      line = line.replace("**", "").replace("`", "").replace("__", "");
      if (line.isEmpty()) continue;
      if (sb.length() > 0) sb.append('\n');
      sb.append(line);
      if (maxChars > 0 && sb.length() >= maxChars) break;
    }
    String out = sb.toString();
    if (maxChars > 0 && out.length() > maxChars) {
      int end = Math.max(0, maxChars - 1);
      // Never split a surrogate pair at the cut point (same rule as Diagnostics.clip).
      if (end > 0 && Character.isHighSurrogate(out.charAt(end - 1))) end--;
      out = out.substring(0, end).trim() + "…";
    }
    return out;
  }

  /**
   * v1.3.0: compact one-line form of {@link #summarizeBody} for the update card: the cleaned
   * lines are joined with " · " and the result is capped at {@code maxChars} (surrogate-safe,
   * never a doubled ellipsis). Empty input returns "".
   */
  public static String summarizeLine(String body, int maxChars) {
    String s = summarizeBody(body, maxChars);
    if (s.isEmpty()) return "";
    StringBuilder sb = new StringBuilder();
    for (String raw : s.split("\n")) {
      String line = raw.trim();
      if (line.isEmpty()) continue;
      if (sb.length() > 0) sb.append(" \u00b7 ");
      sb.append(line);
    }
    String out = sb.toString();
    if (maxChars > 0 && out.length() > maxChars) {
      int end = Math.max(0, maxChars - 1);
      if (end > 0 && Character.isHighSurrogate(out.charAt(end - 1))) end--;
      out = out.substring(0, end).trim();
      if (!out.endsWith("\u2026")) out = out + "\u2026";
    }
    return out;
  }

  /** v1.3.2: collapsed one-line release-note summary length on the update card. */
  public static final int NOTES_SUMMARY_CHARS = 220;
  /** v1.3.2: safety cap of the expanded release notes shown on the update card. */
  public static final int NOTES_FULL_MAX_CHARS = 4000;

  /**
   * v1.3.2: true when the cleaned release notes are longer than the collapsed summary, so the
   * update card offers the 접기/펼치기 control. Short notes never show a toggle.
   */
  public static boolean notesCollapsible(String body) {
    String full = summarizeBody(body, 0);
    return !full.isEmpty() && full.length() > NOTES_SUMMARY_CHARS;
  }

  /**
   * v1.3.2: the expanded release notes for the update card — the same cleaned, markdown-stripped
   * multi-line text as the dialog, capped at {@link #NOTES_FULL_MAX_CHARS} (surrogate-safe).
   */
  public static String notesFull(String body) {
    return summarizeBody(body, NOTES_FULL_MAX_CHARS);
  }

  /**
   * v1.3.0: decimal size label using only KB/MB/GB/TB (1,000 B = 1 KB, 1,000,000 B = 1 MB).
   * Negative input returns "". Never emits binary units (KiB/MiB/GiB).
   */
  public static String formatBytes(long bytes) {
    if (bytes < 0L) return "";
    if (bytes < 1000L) return bytes + " B";
    // v1.3.1 audit: promote the unit when the value ROUNDS to 1000.00 (999,999 B used to print
    // "1000.00 KB" instead of "1.00 MB"). Decimal units only — never KiB/MiB/GiB.
    double v = bytes / 1000.0;
    String[] units = {"KB", "MB", "GB", "TB"};
    int u = 0;
    while (u < units.length - 1 && Math.round(v * 100.0) >= 100000L) {
      v /= 1000.0;
      u++;
    }
    return String.format(Locale.ROOT, "%.2f %s", v, units[u]);
  }

  // ---------------------------------------------------------------- network

  /**
   * Fetches and parses the latest published GitHub release (8 s timeout). Never throws.
   *
   * <p>v1.1.2 — when the REST API fails (HTTP 403 rate-limit on a shared carrier IP, 5xx,
   * timeout), falls back to the plain github.com {@code /releases/latest} redirect to read the
   * tag and builds the download URLs from the {@code PadCTS-<version>.apk} naming rule (parity
   * with PadFont v1.1.1).
   */
  public static CheckResult fetchLatest() {
    return fetchLatestFromUrls(API_LATEST, RELEASES_LATEST);
  }

  /** Test seam for {@link #fetchLatest()}: the API URL and web redirect URL are injectable. */
  static CheckResult fetchLatestFromUrls(final String apiUrl, final String webLatestUrl) {
    return fetchLatestFromUrls(apiUrl, webLatestUrl, AppUpdater::isAllowedCheckUrl);
  }

  /**
   * Test seam that also injects the API-hop URL policy: production passes {@link
   * #isAllowedCheckUrl(String)} (https api.github.com /repos/WaraGe/PadCTS only); the local HTTP
   * server tests pass a policy that additionally permits their own 127.0.0.1 URL.
   *
   * <p>v1.3.10 (SmoothOS v0.4.8 · PayCal v0.5.4 · NextStop v0.1.29 cross-patch): one monotonic
   * deadline ({@link UpdateCheck#TOTAL_MS} = 16 s) bounds the whole check — the API attempt and
   * the web fallback together.
   */
  static CheckResult fetchLatestFromUrls(
      final String apiUrl,
      final String webLatestUrl,
      final java.util.function.Predicate<String> apiAllowed) {
    return fetchLatestFromUrls(
        apiUrl, webLatestUrl, apiAllowed, UpdateCheck.deadline(System.nanoTime()));
  }

  /** v1.3.10: the same check under an explicit deadline (tests pass a tiny budget to prove the cap). */
  static CheckResult fetchLatestFromUrls(
      final String apiUrl,
      final String webLatestUrl,
      final java.util.function.Predicate<String> apiAllowed,
      final long deadlineNanos) {
    CheckResult api = fetchLatestApi(apiUrl, apiAllowed, deadlineNanos);
    if (api.ok && api.release != null && !api.release.version.isEmpty()) return api;
    String apiError = api.error == null || api.error.isEmpty() ? "API failed" : api.error;
    // v1.3.10: a spent 16 s budget stops here — no further connection is opened, so a black-holed
    // network cannot stretch the check past the budget (before, API 5 hops × 8 s + fallback 8 s).
    if (UpdateCheck.expired(deadlineNanos, System.nanoTime())) {
      return CheckResult.error(apiError + " / timeout");
    }
    try {
      String tag = fetchLatestTag(webLatestUrl, deadlineNanos);
      ReleaseInfo rel = fallbackRelease(tag);
      if (rel == null) throw new IOException("bad release tag");
      return CheckResult.ok(rel);
    } catch (Exception e) {
      String fallbackError = e.getMessage();
      if (fallbackError == null || fallbackError.isEmpty()) {
        fallbackError = e.getClass().getSimpleName();
      }
      return CheckResult.error(apiError + " / " + fallbackError);
    }
  }

  /**
   * v1.3.1 (PadFont v1.3.0 / PadRemote v0.1.20 parity): manually follows at most {@link
   * #MAX_REDIRECT_HOPS} redirects and validates EVERY hop — the first URL as well as each
   * Location — with {@code allowed}. HttpURLConnection's built-in follower would silently chase
   * a tampered Location to any server/scheme, and the old loop only checked redirect targets,
   * so a caller-supplied non-GitHub URL was fetched without validation.
   */
  static CheckResult fetchLatestApi(String apiUrl, java.util.function.Predicate<String> allowed) {
    return fetchLatestApi(apiUrl, allowed, UpdateCheck.deadline(System.nanoTime()));
  }

  /**
   * v1.3.10: per-hop timeout capped by the check deadline ({@link UpdateCheck#hopTimeout}) — a
   * 5-hop redirect chain or a slow body can no longer spend TIMEOUT_MS on every hop.
   */
  static CheckResult fetchLatestApi(
      String apiUrl, java.util.function.Predicate<String> allowed, long deadlineNanos) {
    HttpURLConnection conn = null;
    try {
      String target = apiUrl;
      for (int hop = 0; hop < MAX_REDIRECT_HOPS; hop++) {
        if (allowed == null || !allowed.test(target)) {
          return CheckResult.error("disallowed check url");
        }
        // v1.3.10: when the budget is spent hopTimeout is 0 — never pass 0 to
        // setConnectTimeout (that means an infinite wait); stop before opening a connection.
        final int hopWait = UpdateCheck.hopTimeout(TIMEOUT_MS, deadlineNanos, System.nanoTime());
        if (hopWait <= 0) return CheckResult.error("timeout");
        URL url = new URL(target);
        conn = (HttpURLConnection) url.openConnection();
        conn.setConnectTimeout(hopWait);
        conn.setReadTimeout(hopWait);
        conn.setRequestMethod("GET");
        conn.setRequestProperty("User-Agent", USER_AGENT);
        conn.setRequestProperty("Accept", "application/vnd.github+json");
        conn.setRequestProperty("X-GitHub-Api-Version", "2022-11-28");
        conn.setInstanceFollowRedirects(false);
        int code = conn.getResponseCode();
        if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
          String loc = conn.getHeaderField("Location");
          if (loc == null) loc = conn.getHeaderField("location");
          conn.disconnect();
          conn = null;
          if (loc == null || loc.isEmpty()) return CheckResult.error("HTTP " + code);
          URL next = new URL(url, loc);
          if (!allowed.test(next.toString())) return CheckResult.error("blocked redirect");
          target = next.toString();
          continue;
        }
        if (code != HttpURLConnection.HTTP_OK) {
          return CheckResult.error("HTTP " + code);
        }
        // v1.3.10: re-fit the read timeout to the budget left after the headers arrived, and
        // check the deadline between reads (readText).
        final int bodyWait = UpdateCheck.hopTimeout(TIMEOUT_MS, deadlineNanos, System.nanoTime());
        if (bodyWait <= 0) return CheckResult.error("timeout");
        conn.setReadTimeout(bodyWait);
        String body = readText(conn.getInputStream(), deadlineNanos);
        ReleaseInfo info = parseReleaseJson(body);
        if (info == null || info.version.isEmpty()) return CheckResult.error("invalid release JSON");
        return CheckResult.ok(info);
      }
      return CheckResult.error("too many redirects");
    } catch (Exception e) {
      String msg = e.getMessage();
      return CheckResult.error(msg == null ? e.getClass().getSimpleName() : msg);
    } finally {
      if (conn != null) conn.disconnect();
    }
  }

  /**
   * Reads the latest release tag from the {@code /releases/latest} redirect without following
   * it. GitHub answers 302 with {@code Location: https://github.com/WaraGe/PadCTS/releases/tag/v1.1.2}.
   */
  static String fetchLatestTag(String webLatestUrl) throws IOException {
    return fetchLatestTag(webLatestUrl, UpdateCheck.deadline(System.nanoTime()));
  }

  /**
   * v1.3.10: the same web fallback under the check deadline — its connect/read timeouts and the
   * HTML body read are all capped by the budget left ({@link UpdateCheck#hopTimeout}).
   */
  static String fetchLatestTag(String webLatestUrl, long deadlineNanos) throws IOException {
    HttpURLConnection c = null;
    try {
      final int hopWait = UpdateCheck.hopTimeout(TIMEOUT_MS, deadlineNanos, System.nanoTime());
      if (hopWait <= 0) throw new IOException("timeout");
      c = (HttpURLConnection) new URL(webLatestUrl).openConnection();
      c.setConnectTimeout(hopWait);
      c.setReadTimeout(hopWait);
      c.setRequestMethod("GET");
      c.setInstanceFollowRedirects(false);
      c.setRequestProperty("User-Agent", USER_AGENT);
      int code = c.getResponseCode();
      String location = c.getHeaderField("Location");
      if (location == null) location = c.getHeaderField("location");
      // v1.2.8 audit: a redirect to another host/scheme is not a GitHub release tag location.
      String tag =
          location != null && isAllowedTagLocation(location)
              ? tagFromReleaseLocation(location)
              : null;
      if (tag != null && (code == 301 || code == 302 || code == 303 || code == 307 || code == 308)) {
        return tag;
      }
      if (code == HttpURLConnection.HTTP_OK) {
        // Some networks/proxies already resolve the redirect: look for THIS repository's
        // /WaraGe/PadCTS/releases/tag/<tag> link in the body.
        // v1.3.1 audit: the old scan took the first "/releases/tag/" anywhere in the HTML and
        // prefixed https://github.com, so a link of another repository (or a bogus tag) could
        // be trusted as this app's latest release. tagFromLatestPageBody only accepts this
        // repository's path with a dotted numeric version.
        final int bodyWait = UpdateCheck.hopTimeout(TIMEOUT_MS, deadlineNanos, System.nanoTime());
        if (bodyWait <= 0) throw new IOException("timeout");
        c.setReadTimeout(bodyWait);
        String body = readText(c.getInputStream(), deadlineNanos);
        String t = tagFromLatestPageBody(body);
        if (t != null) return t;
        throw new IOException("latest release tag not found in page");
      }
      throw new IOException("redirect HTTP " + code);
    } finally {
      if (c != null) c.disconnect();
    }
  }

  /**
   * v1.2.8 audit: release metadata and API redirects may only use https on GitHub's two API/web
   * hosts (api.github.com, github.com) — no user-info, unusual port or other host/scheme.
   *
   * <p>v1.3.1 (PadFont v1.3.0 / PadRemote v0.1.20 parity): the path must also belong to THIS
   * repository — {@code /repos/WaraGe/PadCTS/...} on api.github.com and
   * {@code /WaraGe/PadCTS/...} on github.com — with no dot segments and only plain path
   * characters. Before, an API redirect or a stored html_url could point at any other
   * repository on GitHub (or escape the repository with {@code ..}). Also refuses whitespace,
   * control and invisible format characters and caps the length at 2048.
   */
  public static boolean isAllowedCheckUrl(String url) {
    if (url == null) return false;
    String u = url.trim();
    if (u.isEmpty() || u.length() > DOWNLOAD_URL_MAX || !u.equals(url)) return false;
    if (!hasUrlSafeChars(u)) return false;
    try {
      URL parsed = new URL(u);
      if (!"https".equalsIgnoreCase(parsed.getProtocol())) return false;
      if (parsed.getUserInfo() != null) return false;
      int port = parsed.getPort();
      if (port != -1 && port != 443) return false;
      String host = parsed.getHost();
      if (host == null || host.isEmpty()) return false;
      host = host.toLowerCase(Locale.ROOT);
      String path = parsed.getPath();
      if (!hasSafePath(path)) return false;
      if (host.equals("api.github.com")) {
        return path.equals("/repos/" + REPO) || path.startsWith("/repos/" + REPO + "/");
      }
      if (host.equals("github.com")) {
        return path.equals("/" + REPO) || path.startsWith("/" + REPO + "/");
      }
      return false;
    } catch (Exception e) {
      return false;
    }
  }

  /**
   * v1.3.1: path segments must stay literal — no "." or ".." dot segments, and only plain URL
   * path characters (letters, digits, '-', '_', '.', '~', '/'). A path like
   * {@code /repos/WaraGe/PadCTS/../../Other/Repo} would escape the allowed prefix once a server
   * normalises it.
   */
  static boolean hasSafePath(String path) {
    if (path == null || path.isEmpty() || !path.startsWith("/")) return false;
    for (int i = 0; i < path.length(); i++) {
      char ch = path.charAt(i);
      boolean ok =
          (ch >= 'a' && ch <= 'z')
              || (ch >= 'A' && ch <= 'Z')
              || (ch >= '0' && ch <= '9')
              || ch == '/'
              || ch == '-'
              || ch == '_'
              || ch == '.'
              || ch == '~';
      if (!ok) return false;
    }
    for (String seg : path.split("/", -1)) {
      if (seg.equals(".") || seg.equals("..")) return false;
    }
    return true;
  }

  /** v1.3.1: no whitespace, control or invisible format (bidi/zero-width) characters. */
  static boolean hasUrlSafeChars(String s) {
    if (s == null) return false;
    for (int i = 0; i < s.length(); i++) {
      char ch = s.charAt(i);
      if (ch <= 0x20 || ch >= 0x7f || Character.getType(ch) == Character.FORMAT) return false;
    }
    return true;
  }

  /**
   * v1.3.1 (PadFont v1.2.9 parity): true for a plain dotted numeric version tag — optional
   * leading "v"/"V", numeric core parts separated by '.', optional {@code -pre} suffix of
   * letters/digits/'.'/'-'. "..", "evil", "v1..2" and empty strings are rejected.
   */
  public static boolean isValidVersion(String version) {
    if (version == null) return false;
    String t = normalizeVersion(version);
    if (t.isEmpty() || t.length() > 40) return false;
    String core = t;
    int dash = t.indexOf('-');
    if (dash >= 0) {
      core = t.substring(0, dash);
      String pre = t.substring(dash + 1);
      if (pre.isEmpty()) return false;
      for (int i = 0; i < pre.length(); i++) {
        char ch = pre.charAt(i);
        boolean ok =
            (ch >= '0' && ch <= '9')
                || (ch >= 'a' && ch <= 'z')
                || (ch >= 'A' && ch <= 'Z')
                || ch == '.'
                || ch == '-'
                || ch == '+';
        if (!ok) return false;
      }
    }
    if (core.isEmpty()) return false;
    String[] parts = core.split("\\.", -1);
    for (String p : parts) {
      if (p.isEmpty() || p.length() > 6) return false;
      for (int i = 0; i < p.length(); i++) {
        char ch = p.charAt(i);
        if (ch < '0' || ch > '9') return false;
      }
    }
    return true;
  }

  /**
   * v1.3.1 (PadFont v1.2.9 parity): extracts the latest tag from a 200 {@code /releases/latest}
   * HTML body. Only links of THIS repository's {@code /WaraGe/PadCTS/releases/tag/<tag>} path are
   * accepted, the tag is read up to the first character that cannot be part of a tag and must be
   * a dotted numeric version ({@link #isValidVersion(String)}). Pages of other repositories or
   * bogus tags are rejected (null).
   */
  public static String tagFromLatestPageBody(String body) {
    if (body == null) return null;
    String marker = "/" + REPO + "/releases/tag/";
    int from = 0;
    while (true) {
      int i = body.indexOf(marker, from);
      if (i < 0) return null;
      int start = i + marker.length();
      int end = start;
      while (end < body.length()) {
        char ch = body.charAt(end);
        boolean ok =
            (ch >= 'a' && ch <= 'z')
                || (ch >= 'A' && ch <= 'Z')
                || (ch >= '0' && ch <= '9')
                || ch == '.'
                || ch == '_'
                || ch == '-'
                || ch == '+';
        if (!ok) break;
        end++;
      }
      String t = body.substring(start, end);
      if (!t.isEmpty() && isValidVersion(t)) return t;
      from = i + marker.length();
    }
  }

  /**
   * v1.2.8 audit: a {@code /releases/latest} redirect Location must be a root-relative path or an
   * https GitHub URL, and it must really point at {@code /releases/tag/<tag>}.
   *
   * <p>v1.3.1 audit (PadFont v1.3.0 / PadRemote v0.1.20 parity): a root-relative Location must
   * be THIS repository's tag path. Before, any string starting with "/" passed — so a
   * protocol-relative {@code //evil.example/WaraGe/PadCTS/releases/tag/v9.9.9} or
   * {@code /Other/Repo/releases/tag/v1} was accepted and its tag trusted as the latest release.
   */
  static boolean isAllowedTagLocation(String location) {
    if (location == null) return false;
    String l = location.trim();
    if (l.isEmpty() || l.length() > DOWNLOAD_URL_MAX || !l.equals(location)) return false;
    if (!hasUrlSafeChars(l)) return false;
    String prefix = "/" + REPO + "/releases/tag/";
    if (l.startsWith("/")) {
      if (l.startsWith("//")) return false;
      String path = l;
      int cut = path.length();
      for (char stop : new char[] {'?', '#'}) {
        int k = path.indexOf(stop);
        if (k >= 0 && k < cut) cut = k;
      }
      path = path.substring(0, cut);
      return hasSafePath(path)
          && path.startsWith(prefix)
          && isValidVersion(tagFromReleaseLocation(path));
    }
    try {
      URL u = new URL(l);
      if (!"https".equalsIgnoreCase(u.getProtocol())) return false;
      if (u.getUserInfo() != null) return false;
      int port = u.getPort();
      if (port != -1 && port != 443) return false;
      String host = u.getHost();
      if (host == null) return false;
      if (!host.toLowerCase(Locale.ROOT).equals("github.com")) return false;
      String path = u.getPath();
      return path != null
          && hasSafePath(path)
          && path.startsWith(prefix)
          && isValidVersion(tagFromReleaseLocation(path));
    } catch (Exception e) {
      return false;
    }
  }

  /**
   * v1.2.7 audit, hardened in v1.3.2: update downloads (and every redirect hop) must be https on
   * GitHub's release hosts only — the asset URL comes from GitHub's API JSON / release naming
   * rule and redirects to {@code release-assets.githubusercontent.com}.
   *
   * <p>v1.3.2 (SmoothOS v0.4.1 cross-check): the URL is also held to the same literal-path and
   * character rules as the check API — {@link #hasUrlSafeChars}, a 2048-character cap and
   * {@link #hasSafePath} (no dot segments, no percent/backslash/space escapes) — and the
   * github.com / api.github.com paths must belong to THIS repository
   * ({@code /WaraGe/PadCTS/releases/download/...}, {@code /repos/WaraGe/PadCTS/...}). The
   * {@code .apk.sha256} companion asset goes through the same check. Signed githubusercontent
   * asset URLs keep their query string (not part of the path) and literal path only.
   *
   * <p>v1.3.7 (SmoothOS v0.4.6 · PadRemote v0.1.24 · PadFont v1.3.5 · NextStop v0.1.26
   * cross-patch): the github.com release path is bound to exactly two segments —
   * {@code <tag>/<asset>} with the canonical {@code v<version>} tag and only this release's own
   * {@code PadCTS-<version>.apk} or {@code PadCTS-<version>.apk.sha256} asset. The old
   * prefix-only rule admitted any file of any release. api.github.com downloads are limited to
   * this repository's {@code /releases...} endpoints (no other API path).
   */
  public static boolean isAllowedDownloadUrl(String url) {
    if (url == null) return false;
    String u = url.trim();
    if (u.isEmpty() || u.length() > DOWNLOAD_URL_MAX || !u.equals(url)) return false;
    if (!hasUrlSafeChars(u)) return false;
    try {
      URL parsed = new URL(u);
      if (!"https".equalsIgnoreCase(parsed.getProtocol())) return false;
      if (parsed.getUserInfo() != null) return false;
      int port = parsed.getPort();
      if (port != -1 && port != 443) return false;
      String path = parsed.getPath();
      if (!hasSafePath(path)) return false;
      String host = parsed.getHost();
      if (host == null || host.isEmpty()) return false;
      host = host.toLowerCase(Locale.ROOT);
      if (host.equals("github.com")) {
        return releaseDownloadPath(path);
      }
      if (host.equals("api.github.com")) {
        // v1.3.7: only this repository's releases endpoints (e.g. releases/assets/<id>) —
        // issues / other API paths are not update downloads.
        return path.equals("/repos/" + REPO + "/releases")
            || path.startsWith("/repos/" + REPO + "/releases/");
      }
      // v1.3.3 audit: exact GitHub release-asset hosts only — the old wildcard
      // "*.githubusercontent.com" also admitted raw/user-images hosts.
      return host.equals("objects.githubusercontent.com")
          || host.equals("release-assets.githubusercontent.com");
    } catch (Exception e) {
      return false;
    }
  }

  /**
   * v1.3.7 (SmoothOS v0.4.6 · PadRemote v0.1.24 · PadFont v1.3.5 cross-patch): binds a github.com
   * release download path to exactly {@code /WaraGe/PadCTS/releases/download/<tag>/<asset>} where
   * the tag is the canonical lowercase {@code v<version>} and the asset is this version's own
   * {@code PadCTS-<version>.apk} or {@code PadCTS-<version>.apk.sha256}. Any other tag, asset
   * name, extra path segment, uppercase {@code V} or dot-segment escape is refused.
   */
  static boolean releaseDownloadPath(String path) {
    String prefix = "/" + REPO + "/releases/download/";
    if (path == null || !path.startsWith(prefix)) return false;
    String rest = path.substring(prefix.length());
    int slash = rest.indexOf('/');
    if (slash <= 0 || slash == rest.length() - 1 || rest.indexOf('/', slash + 1) >= 0) return false;
    String tag = rest.substring(0, slash);
    String asset = rest.substring(slash + 1);
    // v1.3.8 cross-patch: one shared canonical-tag rule (fallbackRelease builds with the same).
    if (!canonicalReleaseTag(tag)) return false;
    String ver = normalizeVersion(tag);
    return asset.equals(APK_PREFIX + ver + APK_SUFFIX)
        || asset.equals(APK_PREFIX + ver + APK_SUFFIX + ".sha256");
  }

  // ---------------------------------------------------------------- v1.3.12 download retry core

  /** v1.3.12: result of one update-APK download (up to {@link #DOWNLOAD_MAX_TRIES} tries). */
  public static final class DownloadResult {
    public final boolean ok;
    public final long bytes;
    public final int attempts;
    public final String error;
    /**
     * v1.3.17 (SmoothOS v0.5.5 · PayCal v0.6.1 parity): the expected and received SHA-256 hex of a
     * final {@code SHA-256 mismatch} try (empty for every other result), for the failure detail's
     * short prefix line.
     */
    public final String shaExpected;
    public final String shaActual;

    DownloadResult(boolean ok, long bytes, int attempts, String error) {
      this(ok, bytes, attempts, error, "", "");
    }

    DownloadResult(
        boolean ok, long bytes, int attempts, String error, String shaExpected, String shaActual) {
      this.ok = ok;
      this.bytes = bytes;
      this.attempts = attempts;
      this.error = error == null ? "" : error;
      this.shaExpected = shaExpected == null ? "" : shaExpected;
      this.shaActual = shaActual == null ? "" : shaActual;
    }

    /** True when the failure was a full cache volume (ENOSPC / "No space left on device"). */
    public boolean isSpace() {
      return !ok && isSpaceFailure(error);
    }

    /** v1.3.12: true when the user cancelled the download (thread interrupt) — not a network failure. */
    public boolean isCancelled() {
      return !ok && isInterruptError(error);
    }
  }

  /**
   * v1.3.17 (SmoothOS v0.5.5 · PayCal v0.6.1 parity): a finished download whose SHA-256 did not
   * match the expected value — the message stays exactly {@code SHA-256 mismatch} while the
   * expected and received 64-hex digests travel with the exception for the failure detail.
   */
  public static final class Sha256MismatchException extends IOException {
    public final String expectedSha;
    public final String actualSha;

    Sha256MismatchException(String expectedSha, String actualSha) {
      super("SHA-256 mismatch");
      this.expectedSha = expectedSha == null ? "" : expectedSha;
      this.actualSha = actualSha == null ? "" : actualSha;
    }
  }

  /** v1.3.12: the pause between download tries (tests record the pauses). */
  interface Sleeper {
    void sleep(long ms) throws InterruptedException;
  }

  /** v1.3.12: opens the .part file exclusively (tests inject an ENOSPC / Error failure). */
  interface PartOpener {
    java.nio.channels.FileChannel open(File part) throws IOException;
  }

  /**
   * v1.3.12: retry progress — called before each retry pause with the retry number (1..totalRetries)
   * and the number of retries (DOWNLOAD_MAX_TRIES - 1 = 2), so the card can show "다시 시도 1/2".
   */
  interface RetryListener {
    void onRetry(int retry, int totalRetries);
  }

  /**
   * v1.3.13: download progress — called on the worker thread with the bytes written to the
   * {@code .part} so far and the total declared by {@code Content-Length} (-1 when the response
   * did not declare one, so the UI shows bytes only and never invents a percentage). Throttled by
   * {@link AppUpdater#shouldNotifyProgress}: the first call is (0, total), then only when the
   * whole percent changes and at least {@link #PROGRESS_MIN_STEP_BYTES} arrived, or on the final
   * byte. A listener exception is ignored (it must never fail the download).
   */
  interface ProgressListener {
    void onProgress(long bytesRead, long totalBytes);
  }

  private static final Sleeper THREAD_SLEEPER =
      new Sleeper() {
        @Override
        public void sleep(long ms) throws InterruptedException {
          Thread.sleep(ms);
        }
      };

  /** v1.3.12: the production .part opener — CREATE_NEW (exclusive) so a planted link is not followed. */
  private static final PartOpener CREATENEW_PART_OPENER =
      new PartOpener() {
        @Override
        public java.nio.channels.FileChannel open(File part) throws IOException {
          return java.nio.channels.FileChannel.open(
              part.toPath(),
              java.nio.file.StandardOpenOption.CREATE_NEW,
              java.nio.file.StandardOpenOption.WRITE);
        }
      };

  /** v1.3.12: pause after failed attempt 1 → 800 ms, after failed attempt 2 → 1,600 ms (clamped at 60 s). */
  public static long downloadRetryPauseMs(int failedAttempt) {
    if (failedAttempt < 1) return 0L;
    long pause = DOWNLOAD_RETRY_BASE_MS * failedAttempt;
    return pause > 60_000L ? 60_000L : pause;
  }

  /**
   * v1.3.13: progress throttle — true when a new progress value is worth posting. The first call
   * is always sent; after that a post needs at least {@link #PROGRESS_MIN_STEP_BYTES} new bytes
   * and, when the total is known (positive), a changed whole percent. The final byte (done reached
   * the total) always goes out so 100% is never skipped. Values are clamped to >= 0.
   */
  static boolean shouldNotifyProgress(
      boolean hasLast, long lastDone, long done, long total) {
    if (!hasLast) return true;
    long d = Math.max(0L, done);
    long prev = Math.max(0L, lastDone);
    if (total > 0L && d >= total) return true;
    if (d - prev < PROGRESS_MIN_STEP_BYTES) return false;
    if (total > 0L) return UpdateProgress.percent(d, total) != UpdateProgress.percent(prev, total);
    return true;
  }

  /** v1.3.13: calls the progress listener, swallowing any RuntimeException it throws. */
  private static void notifyProgress(ProgressListener listener, long done, long total) {
    if (listener == null) return;
    try {
      listener.onProgress(done, total);
    } catch (RuntimeException ignored) {
    }
  }

  /**
   * v1.3.12: the monotonic deadline of a download that started at {@code startNanos} —
   * {@link #DOWNLOAD_TOTAL_MS} (3 minutes) later, clamped at Long.MAX_VALUE so the addition can
   * never wrap into the past.
   */
  public static long downloadDeadline(long startNanos) {
    final long add = DOWNLOAD_TOTAL_MS * 1_000_000L;
    return startNanos > Long.MAX_VALUE - add ? Long.MAX_VALUE : startNanos + add;
  }

  /** v1.3.12: true for a full cache volume (ENOSPC / "No space left on device"). */
  public static boolean isSpaceFailure(String error) {
    if (error == null) return false;
    String lower = error.toLowerCase(Locale.ROOT);
    return lower.contains("enospc")
        || lower.contains("no space left")
        || lower.equals("space")
        || lower.startsWith("space:");
  }

  /** v1.3.12: true when a download failure is an interrupted (user-cancelled) download. */
  public static boolean isInterruptError(String error) {
    if (error == null) return false;
    return error.toLowerCase(Locale.ROOT).contains("interrupted");
  }

  /**
   * v1.3.12 (PadFont v1.3.8 · PayCal v0.5.6 · NextStop v0.1.30 parity): whether a failed download
   * try is worth repeating. A full volume (ENOSPC), a refused URL or redirect, an oversized asset,
   * a size/SHA-256 mismatch, an APK integrity failure, a local cache/rename failure, a user
   * cancel and a 4xx response other than 408/429 are final; network errors, HTTP 5xx / 408 / 429,
   * short reads, stalled streams and timeouts are retried after the pause.
   */
  public static boolean isRetryableDownloadError(String error) {
    if (error == null || error.isEmpty()) return false;
    if (isSpaceFailure(error)) return false;
    String lower = error.toLowerCase(Locale.ROOT);
    if (lower.contains("disallowed")
        || lower.contains("redirect")
        || lower.contains("too many redirects")
        || lower.contains("64 mb")
        || lower.contains("unsafe")
        || lower.contains("cache dir")
        || lower.contains("no usable sha")
        || lower.contains("sha-256 mismatch")
        || lower.contains("size mismatch")
        || lower.contains("integrity")
        || lower.contains("rename failed")
        || lower.contains("old file")
        || lower.contains("mkdirs failed")
        || lower.contains("no url")
        || lower.contains("interrupted")) {
      return false;
    }
    if (lower.startsWith("http ")) {
      if (lower.startsWith("http 408") || lower.startsWith("http 429")) return true;
      return !lower.startsWith("http 4") && !lower.startsWith("http 3");
    }
    return lower.contains("timed out")
        || lower.contains("timeout")
        || lower.contains("connect")
        || lower.contains("reset")
        || lower.contains("broken pipe")
        || lower.contains("short read")
        || lower.contains("socket")
        || lower.contains("stream")
        || lower.contains("unexpected end")
        || lower.contains("eof")
        || lower.contains("network")
        || lower.contains("unreachable")
        || lower.contains("unknownhost")
        || lower.contains("host")
        || lower.contains("incomplete")
        || lower.contains("stalled")
        || lower.contains("refused");
  }

  /**
   * v1.3.12: streaming SHA-256 (lower-case 64-hex) of a regular file, opened without following
   * links; "" when the file is missing, a link or unreadable. Used to verify the finished .part.
   * v1.3.19 (PayCal v0.6.3 parity): a symbolic link or special file is refused before and after
   * the NOFOLLOW open (same guard as {@link #isIntactApk}), so a link planted at the path can
   * never be hashed as its target.
   */
  public static String sha256Hex(File file) {
    if (file == null || isSymlink(file) || !isRegularNoFollow(file)) return "";
    InputStream in = null;
    try {
      in =
          java.nio.file.Files.newInputStream(
              file.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS);
      if (!isRegularNoFollow(file)) return "";
      MessageDigest md = MessageDigest.getInstance("SHA-256");
      byte[] buf = new byte[16 * 1024];
      int n;
      while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
      byte[] digest = md.digest();
      StringBuilder sb = new StringBuilder(digest.length * 2);
      for (byte b : digest) {
        sb.append(Character.forDigit((b >> 4) & 0xf, 16));
        sb.append(Character.forDigit(b & 0xf, 16));
      }
      return sb.toString();
    } catch (Exception e) {
      return "";
    } finally {
      if (in != null) {
        try {
          in.close();
        } catch (IOException ignored) {
        }
      }
    }
  }

  /**
   * v1.3.19 (PayCal v0.6.3 parity): checks a cached pending APK on disk against the SHA-256
   * recorded when it was verified. A missing file, a link, a special file, an empty file, a file
   * above {@link #MAX_APK_BYTES} or one whose bytes no longer match returns false so
   * {@code UpdateCenter.pendingApk} can drop the corrupt file instead of offering an install.
   */
  public static boolean fileMatchesSha256(File file, String expectedHex) {
    if (file == null || isSymlink(file) || !isRegularNoFollow(file) || !isSha256Hex(expectedHex)) {
      return false;
    }
    long len = file.length();
    if (len <= 0L || len > MAX_APK_BYTES) return false;
    String actual = sha256Hex(file);
    return !actual.isEmpty() && actual.equalsIgnoreCase(expectedHex);
  }

  /**
   * v1.3.19 (PayCal v0.6.3 parity): remembers the pending APK's SHA-256 verification result keyed
   * by path · size · modified time · expected digest, so redrawing the UPDATE card does not hash
   * the 1.4 MB APK again on every render. A link, a special file or a bad digest is never cached
   * and returns false. {@link #hits}/{@link #misses} count reused results and real hashes.
   */
  public static final class ShaMatchCache {
    private String key = "";
    private boolean matched;
    /** Times a stored result was reused without hashing the file again. */
    public int hits;
    /** Times the file was actually hashed (or refused before hashing). */
    public int misses;

    public synchronized boolean matches(File file, String expectedHex) {
      String k = cacheKey(file, expectedHex);
      if (k.isEmpty()) {
        key = "";
        matched = false;
        if (file == null || !isSha256Hex(expectedHex) || isSymlink(file) || !isRegularNoFollow(file)) {
          return false;
        }
        misses++;
        return fileMatchesSha256(file, expectedHex);
      }
      if (k.equals(key)) {
        hits++;
        return matched;
      }
      boolean ok = fileMatchesSha256(file, expectedHex);
      key = k;
      matched = ok;
      misses++;
      return ok;
    }

    /** Drops the remembered result (after a download completes or the pending file is deleted). */
    public synchronized void clear() {
      key = "";
      matched = false;
    }

    /** Cache key — path · size · modified time · expected digest; "" for links / bad files. */
    static String cacheKey(File file, String expectedHex) {
      if (file == null || !isSha256Hex(expectedHex)) return "";
      try {
        if (isSymlink(file) || !isRegularNoFollow(file)) return "";
        long len = file.length();
        long mtime = file.lastModified();
        if (len <= 0L || len > MAX_APK_BYTES || mtime <= 0L) return "";
        return file.getAbsolutePath()
            + "|" + len + "|" + mtime + "|" + expectedHex.toLowerCase(Locale.ROOT);
      } catch (RuntimeException e) {
        return "";
      }
    }
  }

  /**
   * v1.3.20 (PadFont v1.3.17 · PayCal v0.6.4 parity): caches the waiting APK's short signing-key
   * fingerprint and signer match state ({@link #SIGNER_UNKNOWN} · {@link #SIGNER_MATCH} ·
   * {@link #SIGNER_MISMATCH}) keyed by path · byte size · last-modified millis. Redrawing the
   * card, returning from the install-permission screen or reopening the success detail reuses
   * the remembered result instead of reading the archive through PackageManager again. A symbolic
   * link, directory or special file is never cached (and clears the remembered entry), and a
   * fingerprint that is not the 8…6 hex shape is stored as "". {@link #hits} counts reused
   * results, {@link #misses} counts fresh stores.
   */
  public static final class SignerCache {
    /** One remembered lookup result — short fingerprint ("" when unknown) and signer state. */
    public static final class Entry {
      public final String fingerprint;
      public final int state;

      public Entry(String fingerprint, int state) {
        this.fingerprint = fingerprint == null ? "" : fingerprint;
        this.state = state;
      }
    }

    private String key = "";
    private String fingerprint = "";
    private int state = SIGNER_UNKNOWN;

    /** How many times the remembered fingerprint/state was reused without reading the archive. */
    public int hits;
    /** How many times a freshly read fingerprint/state was stored. */
    public int misses;

    /**
     * True when the remembered fingerprint/state still describe this file. A different file
     * (another path, size or modified time) and an invalid path (null, link, directory, missing,
     * zero bytes) clear the remembered entry and return false — a false answer never leaves an
     * old fingerprint readable through {@link #fingerprint()}.
     */
    public synchronized boolean matches(File file) {
      String k = cacheKey(file);
      if (k.isEmpty()) {
        key = "";
        fingerprint = "";
        state = SIGNER_UNKNOWN;
        return false;
      }
      if (k.equals(key)) {
        hits++;
        return true;
      }
      key = "";
      fingerprint = "";
      state = SIGNER_UNKNOWN;
      return false;
    }

    /** The remembered short fingerprint (8…6 hex) — "" when none matches the current file. */
    public synchronized String fingerprint() {
      return fingerprint;
    }

    /** The remembered signer state ({@link #SIGNER_UNKNOWN} · {@link #SIGNER_MATCH} · {@link #SIGNER_MISMATCH}). */
    public synchronized int state() {
      return state;
    }

    /**
     * Stores a freshly read fingerprint and signer state for {@code file}. A bad state becomes
     * {@link #SIGNER_UNKNOWN}; a fingerprint that is not the 8…6 hex shape becomes "". An invalid
     * file clears the cache instead of storing anything.
     */
    public synchronized void store(File file, String fp, int signerState) {
      String k = cacheKey(file);
      if (k.isEmpty()) {
        key = "";
        fingerprint = "";
        state = SIGNER_UNKNOWN;
        return;
      }
      misses++;
      key = k;
      fingerprint = isShortFingerprint(fp) ? fp.trim().toLowerCase(Locale.ROOT) : "";
      state =
          signerState == SIGNER_MATCH || signerState == SIGNER_MISMATCH
              ? signerState
              : SIGNER_UNKNOWN;
    }

    /** Drops the remembered result (no waiting APK, after [파일 지우기], a new download or install). */
    public synchronized void clear() {
      key = "";
      fingerprint = "";
      state = SIGNER_UNKNOWN;
    }

    /** Cache key — path · size · modified time; "" for links, directories, special or missing files. */
    static String cacheKey(File file) {
      if (file == null) return "";
      try {
        if (isSymlink(file) || !isRegularNoFollow(file)) return "";
        long len = file.length();
        long mtime = file.lastModified();
        if (len <= 0L || len > MAX_APK_BYTES || mtime <= 0L) return "";
        return file.getAbsolutePath() + "|" + len + "|" + mtime;
      } catch (RuntimeException e) {
        return "";
      }
    }
  }

  /**
   * v1.3.21 (PadFont v1.3.18 parity): manifest metadata read from the waiting APK archive —
   * version name, version code, minSdk and byte size. Fields the platform could not parse stay
   * 0 / "" instead of being guessed (same values UpdateCenter.PendingMeta held before).
   */
  public static final class PendingMeta {
    public final int minSdk;
    public final long versionCode;
    public final String versionName;
    public final long sizeBytes;

    public PendingMeta(int minSdk, long versionCode, String versionName, long sizeBytes) {
      this.minSdk = Math.max(0, minSdk);
      this.versionCode = Math.max(0L, versionCode);
      String v = versionName == null ? "" : versionName.trim();
      this.versionName = v;
      this.sizeBytes = Math.max(0L, sizeBytes);
    }
  }

  /**
   * v1.3.21 (PadFont v1.3.18 PendingMetaCache parity): caches the waiting APK's manifest metadata
   * ({@link PendingMeta}) keyed by path · byte size · last-modified millis so a card re-render,
   * the diagnostics report or the update popup reuses the remembered version · minSdk · size
   * instead of parsing the archive through PackageManager again. A symbolic link, directory or
   * special file is never cached (and clears the remembered entry); a changed file misses at
   * once. {@link #hits} counts reused results, {@link #misses} counts fresh stores.
   */
  public static final class PendingMetaCache {
    private String key = "";
    private PendingMeta meta;
    /** How many times the remembered metadata was reused without reading the archive. */
    public int hits;
    /** How many times freshly read metadata was stored. */
    public int misses;

    /**
     * True when the remembered metadata still describes this file. A different file (another path,
     * size or modified time) and an invalid path (null, link, directory, missing, zero bytes) clear
     * the remembered entry and return false — a false answer never leaves old metadata readable
     * through {@link #meta()}.
     */
    public synchronized boolean matches(File file) {
      String k = SignerCache.cacheKey(file);
      if (k.isEmpty()) {
        key = "";
        meta = null;
        return false;
      }
      if (k.equals(key)) {
        hits++;
        return true;
      }
      key = "";
      meta = null;
      return false;
    }

    /** The remembered metadata — null when none matches the current file. */
    public synchronized PendingMeta meta() {
      return meta;
    }

    /**
     * Stores freshly read metadata for {@code file}. A null value or an invalid file (null, link,
     * directory, missing, zero bytes) clears the cache instead of storing anything.
     */
    public synchronized void store(File file, PendingMeta value) {
      String k = SignerCache.cacheKey(file);
      if (k.isEmpty() || value == null) {
        key = "";
        meta = null;
        return;
      }
      misses++;
      key = k;
      meta = value;
    }

    /** Drops the remembered metadata (no waiting APK, after [파일 지우기], a new download or install). */
    public synchronized void clear() {
      key = "";
      meta = null;
    }
  }

  /**
   * v1.3.22 (PadFont v1.3.19 parity): install-compatibility fields read from the waiting APK
   * archive in the same single {@code PackageManager.getPackageArchiveInfo} read that yields the
   * signing-key fingerprint and the manifest metadata — package name, canonical signing-history
   * fingerprints (comma-joined, lower-cased, sorted, de-duplicated) and version code. Fields the
   * platform could not parse stay "" / 0 and never block the install ({@link InstallCheck}).
   */
  public static final class InstallArchive {
    public final String packageName;
    public final String signers;
    public final long versionCode;

    public InstallArchive(String packageName, String signers, long versionCode) {
      String p = packageName == null ? "" : packageName.trim();
      this.packageName = p.length() > 255 ? p.substring(0, 255) : p;
      this.signers = signers == null ? "" : signers.trim().toLowerCase(Locale.ROOT);
      this.versionCode = Math.max(0L, versionCode);
    }
  }

  /**
   * v1.3.22 (PadFont v1.3.19 · SignerCache/PendingMetaCache parity): caches the waiting APK's
   * install-compatibility fields ({@link InstallArchive}) keyed by path · byte size · last-modified
   * millis so the pre-install check reuses the archive read the card already did instead of
   * calling {@code getPackageArchiveInfo} again. A symbolic link, directory or special file is
   * never cached (and clears the remembered entry); a changed file misses at once. {@link #hits}
   * counts reused results, {@link #misses} counts fresh stores.
   */
  public static final class InstallArchiveCache {
    private String key = "";
    private InstallArchive value;
    /** How many times the remembered install fields were reused without reading the archive. */
    public int hits;
    /** How many times freshly read install fields were stored. */
    public int misses;

    /**
     * True when the remembered install fields still describe this file. A different file (another
     * path, size or modified time) and an invalid path (null, link, directory, missing, zero
     * bytes) clear the remembered entry and return false — a false answer never leaves old fields
     * readable through {@link #value()}.
     */
    public synchronized boolean matches(File file) {
      String k = SignerCache.cacheKey(file);
      if (k.isEmpty()) {
        key = "";
        value = null;
        return false;
      }
      if (k.equals(key)) {
        hits++;
        return true;
      }
      key = "";
      value = null;
      return false;
    }

    /** The remembered install fields — null when none matches the current file. */
    public synchronized InstallArchive value() {
      return value;
    }

    /**
     * Stores freshly read install fields for {@code file}. A null value or an invalid file (null,
     * link, directory, missing, zero bytes) clears the cache instead of storing anything.
     */
    public synchronized void store(File file, InstallArchive v) {
      String k = SignerCache.cacheKey(file);
      if (k.isEmpty() || v == null) {
        key = "";
        value = null;
        return;
      }
      misses++;
      key = k;
      value = v;
    }

    /** Drops the remembered install fields (no waiting APK, after [파일 지우기], a new download or install). */
    public synchronized void clear() {
      key = "";
      value = null;
    }
  }

  /**
   * v1.3.12 (PadFont v1.3.8 · PayCal v0.5.6 · NextStop v0.1.30 parity): lightweight APK structure
   * check on the finished .part — regular file opened without following links, PK\u0003\u0004 magic,
   * non-empty AndroidManifest.xml and classes.dex entries. The file is read through one NOFOLLOW
   * stream so a file swapped for a link between the check and the open cannot pass.
   */
  public static boolean isIntactApk(File file) {
    if (file == null || !isRegularNoFollow(file)) return false;
    try {
      java.nio.file.Path path = file.toPath();
      if (java.nio.file.Files.size(path) < 22L) return false;
      try (InputStream raw =
              java.nio.file.Files.newInputStream(path, java.nio.file.LinkOption.NOFOLLOW_LINKS);
          java.io.BufferedInputStream in = new java.io.BufferedInputStream(raw)) {
        in.mark(4);
        byte[] magic = new byte[4];
        int read = 0;
        while (read < 4) {
          int k = in.read(magic, read, 4 - read);
          if (k < 0) return false;
          read += k;
        }
        in.reset();
        if (magic[0] != 'P' || magic[1] != 'K' || magic[2] != 3 || magic[3] != 4) return false;
        boolean manifest = false;
        boolean dex = false;
        try (java.util.zip.ZipInputStream zip = new java.util.zip.ZipInputStream(in)) {
          java.util.zip.ZipEntry e;
          while ((!manifest || !dex) && (e = zip.getNextEntry()) != null) {
            String name = e.getName();
            boolean isManifest = "AndroidManifest.xml".equals(name);
            boolean isDex = "classes.dex".equals(name);
            if (!isManifest && !isDex) continue;
            if ((isManifest && manifest) || (isDex && dex)) continue;
            if (e.getSize() == 0L) return false;
            if (zip.read() < 0) return false;
            if (isManifest) manifest = true;
            else dex = true;
          }
        }
        return manifest && dex;
      }
    } catch (IOException | RuntimeException e) {
      return false;
    }
  }

  /** v1.3.12: parses a Content-Length header — ASCII digits only, else -1 (unknown). */
  static long parseContentLength(String header) {
    if (header == null) return -1L;
    String s = header.trim();
    if (s.isEmpty() || s.length() > 18) return -1L;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c < '0' || c > '9') return -1L;
    }
    try {
      return Long.parseLong(s);
    } catch (NumberFormatException e) {
      return -1L;
    }
  }

  /**
   * v1.3.12: downloads the release APK to {@code dir/fileName} with up to
   * {@link #DOWNLOAD_MAX_TRIES} tries (800 ms / 1,600 ms pause), a fresh {@code .part} per try,
   * an overall {@link #DOWNLOAD_TOTAL_MS} (3 min) budget, Content-Length pre-check (64 MB),
   * short-read detection, SHA-256 and APK-structure verification and an atomic rename. Never
   * leaves a {@code .part} behind (even on an unchecked Error) and keeps an older verified APK
   * untouched until the new file passed every check. Returns the byte count.
   */
  public static long downloadVerified(
      String url,
      File dir,
      String fileName,
      String expectedSha256,
      long expectedSize,
      RetryListener listener)
      throws IOException {
    return downloadVerified(
        url, dir, fileName, expectedSha256, expectedSize, listener, (ProgressListener) null);
  }

  /**
   * v1.3.13: the production download with throttled progress (bytes read · Content-Length total,
   * -1 when the response declared none). See {@link #downloadVerified(String, File, String,
   * String, long, RetryListener)}.
   */
  public static long downloadVerified(
      String url,
      File dir,
      String fileName,
      String expectedSha256,
      long expectedSize,
      RetryListener listener,
      ProgressListener progress)
      throws IOException {
    DownloadResult r =
        downloadWithRetries(
            url,
            dir,
            fileName,
            expectedSha256,
            expectedSize,
            listener,
            progress,
            DOWNLOAD_MAX_TRIES,
            THREAD_SLEEPER,
            CREATENEW_PART_OPENER,
            AppUpdater::isAllowedDownloadUrl,
            downloadDeadline(System.nanoTime()));
    if (r.ok) return r.bytes;
    // v1.3.17: a final hash mismatch carries both digests for the failure detail summary.
    if (!r.shaExpected.isEmpty() || !r.shaActual.isEmpty()) {
      throw new Sha256MismatchException(r.shaExpected, r.shaActual);
    }
    throw new IOException(r.error);
  }

  /** v1.3.12: production retry core — GitHub release hosts, the real sleeper and the 3-minute budget. */
  static DownloadResult downloadWithRetries(
      String url,
      File dir,
      String fileName,
      String expectedSha256,
      long expectedSize,
      RetryListener listener,
      int maxTries,
      Sleeper sleeper,
      PartOpener opener) {
    return downloadWithRetries(
        url,
        dir,
        fileName,
        expectedSha256,
        expectedSize,
        listener,
        (ProgressListener) null,
        maxTries,
        sleeper,
        opener,
        AppUpdater::isAllowedDownloadUrl,
        downloadDeadline(System.nanoTime()));
  }

  /**
   * v1.3.12: the pure-Java retry core. Each try runs {@link #downloadAttempt} on a fresh
   * {@code .part}; the loop stops at once on ENOSPC, on a user cancel (thread interrupt, never
   * retried) or on any non-retryable failure, and no further try starts once the 3-minute budget
   * is spent. Package-private test seam: the hop policy, sleeper, .part opener and deadline are
   * injectable (null opener = the production CREATE_NEW opener; null allowed = production policy).
   *
   * <p>v1.3.13: {@code progress} (optional) receives throttled byte progress. Before a retry
   * starts the progress is reset to (0, -1) so the row never keeps the failed try's percentage.
   */
  static DownloadResult downloadWithRetries(
      String url,
      File dir,
      String fileName,
      String expectedSha256,
      long expectedSize,
      RetryListener listener,
      int maxTries,
      Sleeper sleeper,
      PartOpener opener,
      java.util.function.Predicate<String> allowed,
      long deadlineNanos) {
    return downloadWithRetries(
        url,
        dir,
        fileName,
        expectedSha256,
        expectedSize,
        listener,
        (ProgressListener) null,
        maxTries,
        sleeper,
        opener,
        allowed,
        deadlineNanos);
  }

  /** v1.3.13: the retry core with the optional progress listener (see the 11-argument overload). */
  static DownloadResult downloadWithRetries(
      String url,
      File dir,
      String fileName,
      String expectedSha256,
      long expectedSize,
      RetryListener listener,
      ProgressListener progress,
      int maxTries,
      Sleeper sleeper,
      PartOpener opener,
      java.util.function.Predicate<String> allowed,
      long deadlineNanos) {
    final int tries = Math.max(1, maxTries);
    final int totalRetries = Math.max(0, tries - 1);
    final java.util.function.Predicate<String> policy =
        allowed == null ? AppUpdater::isAllowedDownloadUrl : allowed;
    String lastError = "";
    // v1.3.17: expected / received SHA-256 of a final hash mismatch (empty otherwise).
    String shaExpected = "";
    String shaActual = "";
    for (int attempt = 1; attempt <= tries; attempt++) {
      if (Thread.currentThread().isInterrupted()) {
        return new DownloadResult(false, 0L, attempt - 1, "interrupted");
      }
      if (UpdateCheck.expired(deadlineNanos, System.nanoTime())) {
        return new DownloadResult(
            false, 0L, attempt - 1, lastError.isEmpty() ? "download timeout" : lastError);
      }
      try {
        long bytes =
            downloadAttempt(
                url,
                dir,
                fileName,
                expectedSha256,
                expectedSize,
                opener,
                policy,
                deadlineNanos,
                progress);
        return new DownloadResult(true, bytes, attempt, "");
      } catch (IOException e) {
        lastError = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
        if (e instanceof Sha256MismatchException) {
          Sha256MismatchException sm = (Sha256MismatchException) e;
          shaExpected = sm.expectedSha;
          shaActual = sm.actualSha;
        }
      } catch (RuntimeException e) {
        lastError = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
      }
      if (isSpaceFailure(lastError) || !isRetryableDownloadError(lastError) || attempt >= tries) {
        return new DownloadResult(false, 0L, attempt, lastError, shaExpected, shaActual);
      }
      final long pause = downloadRetryPauseMs(attempt);
      if (UpdateCheck.remainingMs(deadlineNanos, System.nanoTime()) <= pause) {
        return new DownloadResult(
            false, 0L, attempt, lastError.isEmpty() ? "download timeout" : lastError);
      }
      // v1.3.12: tell the UI which retry is about to run ("다시 시도 1/2") before the pause.
      if (listener != null) {
        try {
          listener.onRetry(attempt, totalRetries);
        } catch (RuntimeException ignored) {
        }
      }
      // v1.3.13: reset the progress row to (0, -1) — the failed try's percentage must not stay.
      notifyProgress(progress, 0L, -1L);
      try {
        if (sleeper != null) sleeper.sleep(pause);
      } catch (InterruptedException ie) {
        Thread.currentThread().interrupt();
        return new DownloadResult(false, 0L, attempt, "interrupted");
      }
      if (UpdateCheck.expired(deadlineNanos, System.nanoTime())) {
        return new DownloadResult(
            false, 0L, attempt, lastError.isEmpty() ? "download timeout" : lastError);
      }
    }
    return new DownloadResult(false, 0L, tries, lastError);
  }

  /**
   * v1.3.12: one download try — checks the arguments, deletes any stale/planted .part without
   * following links, follows at most {@link #MAX_REDIRECT_HOPS} redirects (every hop validated
   * against {@code allowed}), refuses a declared Content-Length over 64 MB before reading, streams
   * the body into a fresh .part (CREATE_NEW, budget/interrupt/size checked per read), fails a body
   * cut short of its declared length with {@code short read N/M}, verifies size, SHA-256 and the
   * APK structure and renames over the destination only after all pass. On every failure —
   * including an unchecked Error (OOM) — the .part is removed in {@code finally}.
   */
  static long downloadAttempt(
      String url,
      File dir,
      String fileName,
      String expectedSha256,
      long expectedSize,
      PartOpener opener,
      java.util.function.Predicate<String> allowed,
      long deadlineNanos,
      ProgressListener progress)
      throws IOException {
    if (url == null || url.trim().isEmpty()) throw new IOException("no url");
    if (Thread.currentThread().isInterrupted()) throw new IOException("interrupted");
    if (UpdateCheck.expired(deadlineNanos, System.nanoTime())) {
      throw new IOException("download timeout");
    }
    if (dir == null || !isSafeApkName(fileName)) throw new IOException("unsafe update file name");
    if (isSymlink(dir)) throw new IOException("cache dir");
    if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("cache dir");
    String expected = expectedSha256 == null ? "" : expectedSha256.trim().toLowerCase(Locale.ROOT);
    if (!isSha256Hex(expected)) throw new IOException("no usable SHA-256");
    if (expectedSize > MAX_APK_BYTES) throw new IOException("APK is larger than 64 MB");
    File part = new File(dir, fileName + ".part");
    File dest = new File(dir, fileName);
    // v1.3.12: a planted symlink/hard-link .part must not be followed — remove whatever is there
    // (the link itself or a stale regular file) and refuse when an undeletable entry remains.
    try {
      if (java.nio.file.Files.exists(part.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
        java.nio.file.Files.delete(part.toPath());
      }
      if (java.nio.file.Files.exists(part.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
        throw new IOException("unsafe partial file");
      }
    } catch (IOException | RuntimeException deleteFailed) {
      throw new IOException("unsafe partial file");
    }
    HttpURLConnection conn = null;
    long total = 0L;
    boolean stored = false;
    try {
      conn = openDownloadFollowingRedirects(url, allowed, deadlineNanos);
      int code = conn.getResponseCode();
      if (code != HttpURLConnection.HTTP_OK) throw new IOException("HTTP " + code);
      long contentLength = parseContentLength(conn.getHeaderField("Content-Length"));
      // v1.3.12: a declared Content-Length beyond the 64 MB cap is refused before reading a byte.
      if (contentLength > MAX_APK_BYTES) throw new IOException("APK is larger than 64 MB");
      if (expectedSize > 0 && contentLength > 0 && contentLength != expectedSize) {
        throw new IOException("APK size mismatch");
      }
      final int bodyWait =
          UpdateCheck.hopTimeout(DOWNLOAD_TIMEOUT_MS, deadlineNanos, System.nanoTime());
      if (bodyWait <= 0) throw new IOException("download timeout");
      conn.setReadTimeout(bodyWait);
      // v1.3.13: progress total comes from the declared Content-Length only; when the response
      // declares none, the total stays -1 so the UI shows bytes only (never an invented %).
      final long progressTotal = contentLength > 0L ? contentLength : -1L;
      notifyProgress(progress, 0L, progressTotal);
      long lastNotifiedDone = 0L;
      boolean notified = true;
      try (InputStream in = conn.getInputStream()) {
        // v1.3.12 audit: .part is opened CREATE_NEW (exclusive) so a link swapped in after the
        // delete cannot be followed and truncated (FileOutputStream would follow it).
        java.nio.channels.FileChannel out;
        try {
          out = opener == null ? CREATENEW_PART_OPENER.open(part) : opener.open(part);
        } catch (java.nio.file.FileAlreadyExistsException exists) {
          throw new IOException("unsafe partial file");
        }
        if (isSymlink(part) || !isRegularNoFollow(part)) {
          try {
            out.close();
          } catch (IOException ignored) {
          }
          throw new IOException("unsafe partial file");
        }
        try {
          byte[] buf = new byte[16 * 1024];
          int n;
          int zeros = 0;
          while ((n = in.read(buf)) >= 0) {
            if (Thread.currentThread().isInterrupted()) throw new IOException("interrupted");
            if (UpdateCheck.expired(deadlineNanos, System.nanoTime())) {
              throw new IOException("download timeout");
            }
            if (n == 0) {
              if (++zeros > ZERO_READ_LIMIT) throw new IOException("download stalled");
              continue;
            }
            zeros = 0;
            total += n;
            if (total > MAX_APK_BYTES) throw new IOException("APK is larger than 64 MB");
            java.nio.ByteBuffer bb = java.nio.ByteBuffer.wrap(buf, 0, n);
            while (bb.hasRemaining()) out.write(bb);
            // v1.3.13: throttled progress (first 0 bytes, whole percent changes of >= 64 KB,
            // and the final byte). A slow listener cannot stall the transfer — exceptions are
            // swallowed by notifyProgress.
            if (shouldNotifyProgress(notified, lastNotifiedDone, total, progressTotal)) {
              lastNotifiedDone = total;
              notified = true;
              notifyProgress(progress, total, progressTotal);
            }
          }
          // v1.3.13 audit: with an unknown total the last bytes may be shorter than the step,
          // so the stream's end is reported once more — the row ends on the final byte count
          // instead of stopping at the last throttled step.
          if (lastNotifiedDone != total) {
            notifyProgress(progress, total, progressTotal);
          }
          out.force(true);
        } finally {
          out.close();
        }
      }
      if (contentLength >= 0 && total != contentLength) {
        throw new IOException("short read " + total + "/" + contentLength);
      }
      if (expectedSize > 0 && total != expectedSize) throw new IOException("APK size mismatch");
      String got = sha256Hex(part);
      if (!expected.equals(got)) throw new Sha256MismatchException(expected, got);
      if (!isIntactApk(part)) throw new IOException("APK integrity check failed");
      if (!part.renameTo(dest)) {
        if (dest.exists() && !dest.delete()) throw new IOException("old file");
        if (!part.renameTo(dest)) throw new IOException("rename failed");
      }
      if (isSymlink(dest) || !isRegularNoFollow(dest)) {
        try {
          java.nio.file.Files.deleteIfExists(dest.toPath());
        } catch (IOException | RuntimeException ignored) {
        }
        throw new IOException("rename failed");
      }
      cleanupAfterVerified(dir, fileName);
      stored = true;
      return total;
    } catch (IOException e) {
      throw e;
    } catch (RuntimeException e) {
      throw new IOException(
          e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
    } finally {
      if (conn != null) conn.disconnect();
      // v1.3.12 audit: also clean a partial file left by an Error (e.g. OOM) — before, only
      // IOException/RuntimeException removed it.
      if (!stored) deletePart(part);
    }
  }

  /**
   * v1.3.12: opens the download connection, following at most {@link #MAX_REDIRECT_HOPS}
   * redirects. Every hop (the first URL included) is validated against {@code allowed} before a
   * connection to it is opened, each connect/read wait is capped by the 3-minute budget, and the
   * connection is disconnected on every non-return path (no socket leak per retry).
   */
  private static HttpURLConnection openDownloadFollowingRedirects(
      String url, java.util.function.Predicate<String> allowed, long deadlineNanos)
      throws IOException {
    String target = url;
    for (int hop = 0; hop < MAX_REDIRECT_HOPS; hop++) {
      if (allowed == null || target == null || !allowed.test(target)) {
        throw new IOException("disallowed download url");
      }
      if (UpdateCheck.expired(deadlineNanos, System.nanoTime())) {
        throw new IOException("download timeout");
      }
      final int readWait =
          UpdateCheck.hopTimeout(DOWNLOAD_TIMEOUT_MS, deadlineNanos, System.nanoTime());
      if (readWait <= 0) throw new IOException("download timeout");
      URL u = new URL(target);
      HttpURLConnection conn = (HttpURLConnection) u.openConnection();
      boolean handedOff = false;
      try {
        conn.setConnectTimeout(Math.min(TIMEOUT_MS, readWait));
        conn.setReadTimeout(readWait);
        conn.setRequestMethod("GET");
        conn.setRequestProperty("User-Agent", USER_AGENT);
        conn.setRequestProperty("Cache-Control", "no-cache");
        conn.setUseCaches(false);
        conn.setInstanceFollowRedirects(false);
        int code = conn.getResponseCode();
        if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
          String loc = conn.getHeaderField("Location");
          if (loc == null) loc = conn.getHeaderField("location");
          if (loc == null || loc.isEmpty()) throw new IOException("redirect without location");
          String rawLoc = loc.trim();
          if (!hasUrlSafeChars(rawLoc)) throw new IOException("blocked redirect");
          String next;
          try {
            next = new URL(u, rawLoc).toString();
          } catch (Exception e) {
            throw new IOException("bad redirect location");
          }
          if (allowed == null || !allowed.test(next)) throw new IOException("blocked redirect");
          target = next;
          continue;
        }
        if (code != HttpURLConnection.HTTP_OK) throw new IOException("HTTP " + code);
        handedOff = true;
        return conn;
      } finally {
        if (!handedOff) conn.disconnect();
      }
    }
    throw new IOException("too many redirects");
  }

  /**
   * Downloads a URL into memory (manual redirects up to {@link #MAX_REDIRECT_HOPS}, timeout,
   * size cap), validating the default GitHub release-host policy on every hop. Never throws.
   */
  public static byte[] downloadBytes(String url) {
    return downloadBytes(url, new java.util.function.Predicate<String>() {
      @Override
      public boolean test(String target) {
        return isAllowedDownloadUrl(target);
      }
    });
  }

  /**
   * v1.3.2 test seam: {@link #downloadBytes(String)} with an injectable hop policy (the desktop
   * tests run a local HTTP server and permit only their own 127.0.0.1 URLs, so every blocked
   * hop can be observed). The policy is checked for the first URL and for every resolved
   * Location before any connection to that hop is opened.
   */
  static byte[] downloadBytes(String url, java.util.function.Predicate<String> allowed) {
    HttpURLConnection conn = null;
    try {
      String target = url;
      for (int hop = 0; hop < MAX_REDIRECT_HOPS; hop++) {
        if (allowed == null || !allowed.test(target)) return null;
        URL u = new URL(target);
        conn = (HttpURLConnection) u.openConnection();
        conn.setConnectTimeout(TIMEOUT_MS);
        conn.setReadTimeout(DOWNLOAD_TIMEOUT_MS);
        conn.setRequestMethod("GET");
        conn.setRequestProperty("User-Agent", USER_AGENT);
        conn.setInstanceFollowRedirects(false);
        int code = conn.getResponseCode();
        if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
          String loc = conn.getHeaderField("Location");
          if (loc == null) loc = conn.getHeaderField("location");
          conn.disconnect();
          conn = null;
          if (loc == null || loc.isEmpty()) return null;
          target = new URL(u, loc).toString();
          continue;
        }
        if (code != HttpURLConnection.HTTP_OK) return null;
        InputStream in = conn.getInputStream();
        try {
          ByteArrayOutputStream out = new ByteArrayOutputStream();
          byte[] buf = new byte[16 * 1024];
          int n;
          while ((n = in.read(buf)) > 0) {
            out.write(buf, 0, n);
            if (out.size() > MAX_APK_BYTES) return null;
          }
          return out.toByteArray();
        } finally {
          in.close();
        }
      }
      return null;
    } catch (Exception e) {
      return null;
    } finally {
      if (conn != null) conn.disconnect();
    }
  }

  /**
   * v1.3.10: reads a response body — between reads the whole-check deadline is checked so a slow
   * drip of bytes cannot stretch the fallback past the 16 s budget (IOException "timeout").
   */
  private static String readText(InputStream in, long deadlineNanos) throws IOException {
    try {
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      byte[] buf = new byte[8 * 1024];
      int n;
      while (true) {
        if (UpdateCheck.expired(deadlineNanos, System.nanoTime())) {
          throw new IOException("timeout");
        }
        n = in.read(buf);
        if (n <= 0) break;
        out.write(buf, 0, n);
        if (out.size() > 2 * 1024 * 1024) break;
      }
      return new String(out.toByteArray(), "UTF-8");
    } finally {
      in.close();
    }
  }
}
