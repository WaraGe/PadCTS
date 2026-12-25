// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts;

import java.util.Calendar;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pure-Java classifier for {@code logcat -b system -v threadtime} lines. The tags, message shapes
 * and UID rules follow the OPD2515 (ColorOS 17) device observations documented in
 * JngVedere/OPD2515_CST's LogTrigger.java (GPL-3.0-only; see THIRD_PARTY_NOTICES.md). Only a
 * structural trigger kind, the calling UID and the entry time leave this class — raw messages are
 * never stored or sent anywhere.
 */
public final class LogLineMatcher {
  public static final int NONE = 0, BAR = 1, POWER = 2, GOOGLE_DIED = 3, POWER_SINGLE = 4,
      POWER_DOUBLE = 5, HOME = 6;

  public static final int ACCEPT = 0, NOT_TRIGGER = 1, BEFORE_SESSION = 2, FUTURE = 3, STALE = 4,
      DUPLICATE = 5;

  public static final int SYSTEM_UID = 1000;
  /** The power long press logs onLongPress, then its caller-1000 Breeno line 2 ms later. */
  public static final long POWER_TAIL = 1000;
  /** The double press's own "send base.powerPress" line follows its onMultiPress line. */
  public static final long DOUBLE_PAIR = 300;
  public static final long DEBOUNCE = 1500;
  /** logcat text pipe latency is small; older lines are backlog or replayed. */
  public static final long MAX_AGE = 2000;

  public static final class Event {
    public final int kind;
    public final long timeMillis;
    public final int callerUid;

    Event(int kind, long timeMillis, int callerUid) {
      this.kind = kind;
      this.timeMillis = timeMillis;
      this.callerUid = callerUid;
    }
  }

  private static final Pattern LINE =
      Pattern.compile(
          "^(\\d{2})-(\\d{2})\\s+(\\d{2}):(\\d{2}):(\\d{2})\\.(\\d{3})\\s+(\\d+)\\s+(\\d+)\\s+([VDIWEFA])\\s+(.*)$");
  private static final Pattern POWER_ON_LONG_PATTERN =
      Pattern.compile("^PowerKey:onLongPress(?:,.*)?$");
  private static final Pattern POWER_DOUBLE_PATTERN =
      Pattern.compile("^PowerKey: onMultiPress, down time:\\d{1,19} count:2$");
  private static final Pattern POWER_SINGLE_PATTERN =
      Pattern.compile("^PowerKey: send base\\.powerPress, beganFromNonInteractive=false downTime=\\d{1,19}$");
  private static final Pattern ORIGIN =
      Pattern.compile("\\s+mCallingUid=(\\d+)\\s+\\}\\s+U=(\\d+): not found\\s*$");

  private static final String POWER_TAG = "KEYLOG_SinglePowerKeyMonitor";
  private static final String PRESS_TAG = "KEYLOG_PhoneWindowManagerExtImpl";
  private static final String KILL_TAG = "UserAwareMgr";
  private static final String BAR_TAG = "ActivityManager";
  private static final String BAR_ACTION = "act=heytap.intent.action.ACTIVATE_SPEECH_ASSIST ";
  private static final String BAR_COMPONENT = "cmp=com.heytap.speechassist/.core.SpeechService ";
  private static final String KILL_PREFIX =
      "process killed: {pkgName='com.google.android.googlequicksearchbox', ";
  private static final String KILL_PROC =
      ", procName=com.google.android.googlequicksearchbox:interactor, ";

  private LogLineMatcher() {}

  /**
   * The entry time of one threadtime log line, or -1 when the line is not a timestamped log line
   * (e.g. a {@code su:} / {@code logcat:} error printed on the same merged stream). Used by the
   * watcher since v1.1.2 to tell a live log line from the historical line {@code -T 1} replays at
   * the start of every session.
   */
  public static long lineTimeMillis(String line, long nowMillis) {
    if (line == null || line.isEmpty()) return -1;
    Matcher m = LINE.matcher(line);
    if (!m.matches()) return -1;
    return parseTime(
        parseInt(m.group(1)),
        parseInt(m.group(2)),
        parseInt(m.group(3)),
        parseInt(m.group(4)),
        parseInt(m.group(5)),
        parseInt(m.group(6)),
        nowMillis);
  }

  /**
   * Parses one threadtime line. Returns null for non-matching lines (most lines are filtered on
   * the device already). When the line is a Breeno start failure, the caller UID decides BAR/HOME.
   */
  public static Event parse(
      String line, long nowMillis, int systemUiUid, Set<Integer> launcherUids, int user) {
    if (line == null || line.isEmpty()) return null;
    Matcher m = LINE.matcher(line);
    if (!m.matches()) return null;
    int month = parseInt(m.group(1));
    int day = parseInt(m.group(2));
    int hour = parseInt(m.group(3));
    int minute = parseInt(m.group(4));
    int second = parseInt(m.group(5));
    int milli = parseInt(m.group(6));
    char level = m.group(9).charAt(0);
    String rest = m.group(10);
    int colon = rest.indexOf(':');
    if (colon <= 0) return null;
    String tag = rest.substring(0, colon).trim();
    String message = rest.substring(colon + 1);
    if (message.startsWith(" ")) message = message.substring(1);
    long time = parseTime(month, day, hour, minute, second, milli, nowMillis);
    if (time < 0) return null;

    int kind = NONE;
    int callerUid = -1;
    if (POWER_TAG.equals(tag)) {
      if (POWER_ON_LONG_PATTERN.matcher(message).matches()) kind = POWER;
      else if (message.length() <= 128 && POWER_DOUBLE_PATTERN.matcher(message).matches()) kind = POWER_DOUBLE;
    } else if (PRESS_TAG.equals(tag)) {
      if (message.length() <= 128 && POWER_SINGLE_PATTERN.matcher(message).matches()) kind = POWER_SINGLE;
    } else if (KILL_TAG.equals(tag)) {
      if (level == 'I' && message.length() <= 4096 && googleDied(message)) kind = GOOGLE_DIED;
    } else if (BAR_TAG.equals(tag) && level == 'W') {
      int caller = barCaller(message, user);
      if (caller == SYSTEM_UID) {
        kind = HOME;
        callerUid = caller;
      } else if (caller > SYSTEM_UID
          && (caller == systemUiUid || (launcherUids != null && launcherUids.contains(caller)))) {
        kind = BAR;
        callerUid = caller;
      }
    }
    if (kind == NONE) return null;
    return new Event(kind, time, callerUid);
  }

  /** The calling UID of an exact Breeno start failure for this user, else -1. */
  public static int barCaller(String message, int user) {
    if (message == null || message.length() > 4096 || user < 0) return -1;
    if (!message.startsWith("Unable to start service Intent { ")
        || !message.contains(BAR_ACTION)
        || !message.contains(BAR_COMPONENT)) {
      return -1;
    }
    if (message.indexOf("mCallingUid=") != message.lastIndexOf("mCallingUid=")
        || message.indexOf(" U=") != message.lastIndexOf(" U=")) {
      return -1;
    }
    Matcher origin = ORIGIN.matcher(message);
    try {
      if (!origin.find() || Integer.parseInt(origin.group(2)) != user) return -1;
      return Integer.parseInt(origin.group(1));
    } catch (NumberFormatException invalid) {
      return -1;
    }
  }

  /** Exactly the Google package's :interactor process (the small Gemini session host), named once. */
  public static boolean googleDied(String message) {
    return message != null
        && message.startsWith(KILL_PREFIX)
        && message.indexOf(KILL_PROC) > 0
        && message.indexOf(KILL_PROC) == message.lastIndexOf(KILL_PROC)
        && message.indexOf("procName=") == message.lastIndexOf("procName=");
  }

  /** Converts a threadtime month/day clock to epoch millis, picking the year nearest to now. */
  public static long parseTime(
      int month, int day, int hour, int minute, int second, int milli, long nowMillis) {
    if (month < 1 || month > 12 || day < 1 || day > 31 || hour > 23 || minute > 59 || second > 59) {
      return -1;
    }
    Calendar c = Calendar.getInstance();
    c.setTimeInMillis(nowMillis);
    c.set(Calendar.MONTH, month - 1);
    c.set(Calendar.DAY_OF_MONTH, day);
    c.set(Calendar.HOUR_OF_DAY, hour);
    c.set(Calendar.MINUTE, minute);
    c.set(Calendar.SECOND, second);
    c.set(Calendar.MILLISECOND, milli);
    long t = c.getTimeInMillis();
    // Defensive: Calendar is lenient (day 31 in a 30-day month rolls over), keep that as-is.
    if (t > nowMillis + 24L * 3600L * 1000L) {
      c.add(Calendar.YEAR, -1);
      t = c.getTimeInMillis();
    } else if (t < nowMillis - 180L * 24L * 3600L * 1000L) {
      c.add(Calendar.YEAR, 1);
      t = c.getTimeInMillis();
    }
    return t;
  }

  /**
   * Returns a short error hint when {@code line} is an error printed by the watcher's own
   * {@code su} / {@code logcat} / helper process (stderr is merged into the same stream), else
   * null. Ordinary system log lines are never treated as watcher errors even when they contain
   * words like "not found" (the Breeno start failure line itself does).
   */
  public static String processErrorLine(String line) {
    if (line == null) return null;
    String t = line.trim();
    if (t.isEmpty()) return null;
    String l = t.toLowerCase(java.util.Locale.ROOT);
    boolean own =
        l.startsWith("logcat:")
            || l.startsWith("su:")
            || l.startsWith("sh:")
            || l.startsWith("/system/bin/sh:")
            || l.startsWith("app_process:")
            || l.startsWith("app_process32:")
            || l.startsWith("app_process64:")
            || l.startsWith("padcts-helper:");
    if (!own) return null;
    return t.length() > 120 ? t.substring(0, 120) : t;
  }

  private static int parseInt(String s) {
    try {
      return Integer.parseInt(s);
    } catch (NumberFormatException e) {
      return -1;
    }
  }

  /**
   * Freshness, replay and duplicate-marker gate for one watcher session (reader thread only).
   * Ported from OPD2515_CST's LogTrigger.Gate device rules with a small, pure-Java shape.
   */
  public static final class Gate {
    private final long watermark;
    private final long maxAge;
    private final long[] last = new long[7];
    private final boolean[] seen = new boolean[7];
    private long lastPower;
    private boolean powerSeen;

    public Gate(long watermark) {
      this(watermark, MAX_AGE);
    }

    public Gate(long watermark, long maxAge) {
      this.watermark = watermark;
      this.maxAge = maxAge;
    }

    public boolean accept(int kind, long entry, long now) {
      return check(kind, entry, now) == ACCEPT;
    }

    public int check(int kind, long entry, long now) {
      if (kind < BAR || kind > HOME) return NOT_TRIGGER;
      if (entry < watermark) return BEFORE_SESSION;
      if (now < entry) return FUTURE;
      if (now - entry > maxAge) return STALE;
      // v1.1.4: remember every fresh power marker, including one the debounce below rejects.
      // A duplicated onLongPress still has its own caller-1000 Breeno tail 2 ms later
      // (OPD2515_CST's LogTrigger.Gate does the same); refreshing the tail only on accepted
      // presses left the duplicate's tail outside the 1 s window of the first press, so it was
      // accepted as a HOME (Circle to Search) trigger on top of the Gemini launch. Freshness is
      // still checked first, so a replayed or stale POWER line can never poison a real home
      // long press that follows it.
      if (kind == POWER) {
        powerSeen = true;
        if (entry > lastPower || lastPower == 0) lastPower = entry;
      }
      if (seen[kind] && entry - last[kind] < DEBOUNCE) return DUPLICATE;
      // A double press also emits the single-press line; it is part of the double, never a screen-off request.
      if (kind == POWER_SINGLE
          && seen[POWER_DOUBLE]
          && entry >= last[POWER_DOUBLE]
          && entry - last[POWER_DOUBLE] < DOUBLE_PAIR) {
        return DUPLICATE;
      }
      // The power long press's own caller-1000 Breeno line is part of that press, never a home long press.
      if (kind == HOME && powerSeen && entry >= lastPower && entry - lastPower < POWER_TAIL) {
        return DUPLICATE;
      }
      seen[kind] = true;
      last[kind] = entry;
      return ACCEPT;
    }
  }
}
