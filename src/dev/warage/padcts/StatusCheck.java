// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Pure-Java rules behind the interactive STATUS checklist (v0.2): what each row shows, what a tap
 * re-checks, which fix (permission request / system settings screen) a missing item maps to, the
 * readiness count badge and the guard that keeps a tap from colliding with a running action.
 *
 * <p>All user-visible text goes through {@link Lang} (v0.2.2, six languages). No Android imports
 * so the desktop JVM tests drive exactly the same decisions the screen uses.
 */
public final class StatusCheck {
  public static final String ITEM_ROOT = "root";
  public static final String ITEM_NOTIF = "notif";
  public static final String ITEM_GOOGLE = "google";
  public static final String ITEM_ASSISTANT = "assistant";
  public static final String ITEM_SCREEN = "screen";
  public static final String ITEM_BREENO = "breeno";
  public static final String ITEM_MARKET = "market";
  public static final String ITEM_WATCH = "watch";
  public static final String ITEM_WARM = "warm";

  /** The seven core readiness items counted in the "N/7 ready" badge (watch/warm are optional). */
  public static final List<String> CORE_ITEMS =
      Collections.unmodifiableList(
          Arrays.asList(
              ITEM_ROOT,
              ITEM_NOTIF,
              ITEM_GOOGLE,
              ITEM_ASSISTANT,
              ITEM_SCREEN,
              ITEM_BREENO,
              ITEM_MARKET));

  public static final String APP_PACKAGE = "dev.warage.padcts";
  public static final String MARKET_PACKAGE = Commands.MARKET;

  /** System settings intent actions a fix opens (pure strings, matched by the activity). */
  public static final String ACTION_NOTIFICATION_SETTINGS =
      "android.settings.APP_NOTIFICATION_SETTINGS";
  public static final String ACTION_APPLICATION_DETAILS =
      "android.settings.APPLICATION_DETAILS_SETTINGS";

  /** The Shark-en / KernelSU guidance kept next to every su failure (localized). */
  public static String rootGuide() {
    return Lang.t("root_guide");
  }

  public enum Tone {
    SUCCESS,
    WARNING,
    DANGER,
    INFO
  }

  /** What a tap should do besides re-reading the state. */
  public enum Fix {
    NONE,
    /** Ask the system POST_NOTIFICATIONS permission dialog (Android 13+). */
    REQUEST_NOTIFICATIONS,
    /** Open this app's notification settings screen. */
    OPEN_NOTIFICATION_SETTINGS,
    /** Open HeyTap App Market's application details screen. */
    OPEN_MARKET_DETAILS
  }

  /** Device facts outside the root status script: notification permission, watcher/warm process. */
  public static final class Env {
    public final int sdkInt;
    public final boolean notifPermissionGranted;
    public final boolean notificationsEnabled;
    public final boolean askedNotifBefore;
    public final boolean canAskNotifAgain;
    public final boolean watcherServiceRunning;
    public final boolean warmAlive;
    /** v1.1.1: the watcher is alive but its log bridge dropped and it is reconnecting. */
    public final boolean watcherReconnecting;

    public Env(
        int sdkInt,
        boolean notifPermissionGranted,
        boolean notificationsEnabled,
        boolean askedNotifBefore,
        boolean canAskNotifAgain,
        boolean watcherServiceRunning,
        boolean warmAlive) {
      this(
          sdkInt,
          notifPermissionGranted,
          notificationsEnabled,
          askedNotifBefore,
          canAskNotifAgain,
          watcherServiceRunning,
          warmAlive,
          false);
    }

    public Env(
        int sdkInt,
        boolean notifPermissionGranted,
        boolean notificationsEnabled,
        boolean askedNotifBefore,
        boolean canAskNotifAgain,
        boolean watcherServiceRunning,
        boolean warmAlive,
        boolean watcherReconnecting) {
      this.sdkInt = sdkInt;
      this.notifPermissionGranted = notifPermissionGranted;
      this.notificationsEnabled = notificationsEnabled;
      this.askedNotifBefore = askedNotifBefore;
      this.canAskNotifAgain = canAskNotifAgain;
      this.watcherServiceRunning = watcherServiceRunning;
      this.warmAlive = warmAlive;
      this.watcherReconnecting = watcherReconnecting;
    }
  }

  /** A computed checklist row: pill state plus the callout shown after a tap. */
  public static final class Row {
    public final String item;
    /** true = ready, false = needs attention, null = unknown / not applicable. */
    public final Boolean on;

    public final String pill;
    public final Tone tone;
    public final String title;
    public final String message;
    public final Fix fix;

    Row(String item, Boolean on, String pill, Tone tone, String title, String message, Fix fix) {
      this.item = item;
      this.on = on;
      this.pill = pill;
      this.tone = tone;
      this.title = title;
      this.message = message;
      this.fix = fix;
    }
  }

  private StatusCheck() {}

  // ---------------------------------------------------------------- notification permission

  /** POST_NOTIFICATIONS is a runtime permission only from Android 13 (API 33). */
  public static boolean notificationPermissionGranted(Env env) {
    return env.sdkInt < 33 || env.notifPermissionGranted;
  }

  /** Notifications are usable when the runtime permission (if any) is granted and the app is on. */
  public static boolean notificationsOk(Env env) {
    return notificationPermissionGranted(env) && env.notificationsEnabled;
  }

  /**
   * What tapping the notification-permission row should do when it is not ready: ask for the
   * permission while the system still lets us show the dialog, otherwise open this app's
   * notification settings screen.
   */
  public static Fix notificationFix(Env env) {
    boolean granted = notificationPermissionGranted(env);
    if (granted && env.notificationsEnabled) return Fix.NONE;
    if (!granted) {
      if (env.sdkInt >= 33 && (!env.askedNotifBefore || env.canAskNotifAgain)) {
        return Fix.REQUEST_NOTIFICATIONS;
      }
      return Fix.OPEN_NOTIFICATION_SETTINGS;
    }
    // Permission is granted but the user (or the system) switched this app's notifications off.
    return Fix.OPEN_NOTIFICATION_SETTINGS;
  }

  /** Intent action a fix opens, or null when the activity handles it itself (none / in-app request). */
  public static String settingsAction(Fix fix) {
    if (fix == Fix.OPEN_NOTIFICATION_SETTINGS) return ACTION_NOTIFICATION_SETTINGS;
    if (fix == Fix.OPEN_MARKET_DETAILS) return ACTION_APPLICATION_DETAILS;
    return null;
  }

  /** Package the settings screen targets (EXTRA_APP_PACKAGE / package: Uri). */
  public static String settingsPackage(Fix fix) {
    if (fix == Fix.OPEN_NOTIFICATION_SETTINGS) return APP_PACKAGE;
    if (fix == Fix.OPEN_MARKET_DETAILS) return MARKET_PACKAGE;
    return null;
  }

  /** Callout after the system permission dialog for POST_NOTIFICATIONS was answered. */
  public static Row permissionResult(boolean granted, boolean notificationsEnabled) {
    if (granted && notificationsEnabled) {
      return new Row(
          ITEM_NOTIF,
          true,
          Lang.t("pill_allowed"),
          Tone.SUCCESS,
          Lang.t("sc_notif_granted_title"),
          Lang.t("sc_notif_granted_msg"),
          Fix.NONE);
    }
    if (granted) {
      return new Row(
          ITEM_NOTIF,
          false,
          Lang.t("pill_off"),
          Tone.WARNING,
          Lang.t("sc_notif_perm_ok_off_title"),
          Lang.t("sc_notif_perm_ok_off_msg"),
          Fix.OPEN_NOTIFICATION_SETTINGS);
    }
    return new Row(
        ITEM_NOTIF,
        false,
        Lang.t("pill_denied"),
        Tone.WARNING,
        Lang.t("sc_notif_denied_title"),
        Lang.t("sc_notif_denied_msg"),
        Fix.NONE);
  }

  /** Callout when the notification settings screen could not be opened at all. */
  public static Row settingsOpenFailed() {
    return new Row(
        ITEM_NOTIF,
        false,
        Lang.t("pill_denied"),
        Tone.WARNING,
        Lang.t("sc_settings_open_failed_title"),
        Lang.t("sc_settings_open_failed_msg"),
        Fix.NONE);
  }

  /** Guidance row when opening this app's notification settings screen is the remaining fix. */
  public static Row notificationSettingsRow(Env env) {
    if (notificationPermissionGranted(env)) {
      return new Row(
          ITEM_NOTIF,
          false,
          Lang.t("pill_off"),
          Tone.WARNING,
          Lang.t("sc_notif_off_title"),
          Lang.t("sc_notif_off_msg"),
          Fix.OPEN_NOTIFICATION_SETTINGS);
    }
    return new Row(
        ITEM_NOTIF,
        false,
        Lang.t("pill_denied"),
        Tone.WARNING,
        Lang.t("sc_notif_need_title"),
        Lang.t("sc_notif_settings_msg"),
        Fix.OPEN_NOTIFICATION_SETTINGS);
  }

  // ---------------------------------------------------------------- tap guard

  /**
   * A row tap re-reads the status on the same single-thread worker the screen already uses, so it
   * must not overlap a setup/restore script, a trigger plan, a watch toggle, the first status read
   * or another row's re-check.
   */
  public static boolean canTap(
      boolean busy, boolean watchBusy, boolean triggering, boolean statusLoading, boolean checking) {
    return !(busy || watchBusy || triggering || statusLoading || checking);
  }

  // ---------------------------------------------------------------- checklist rows

  /** Computes one checklist row from the last root status and the local device facts. */
  public static Row evaluate(String item, StatusParser.Status st, Env env) {
    if (ITEM_NOTIF.equals(item)) return evaluateNotif(st, env);
    if (ITEM_WARM.equals(item)) return evaluateWarm(st, env);
    if (st == null) {
      return new Row(
          item,
          null,
          Lang.t("checking"),
          Tone.INFO,
          Lang.t("sc_loading_title"),
          Lang.t("sc_loading_msg"),
          Fix.NONE);
    }
    if (ITEM_ROOT.equals(item)) return evaluateRoot(st);
    if (ITEM_GOOGLE.equals(item)) return evaluateGoogle(st);
    if (ITEM_ASSISTANT.equals(item)) return evaluateAssistant(st);
    if (ITEM_SCREEN.equals(item)) return evaluateScreen(st);
    if (ITEM_BREENO.equals(item)) return evaluateBreeno(st);
    if (ITEM_MARKET.equals(item)) return evaluateMarket(st);
    if (ITEM_WATCH.equals(item)) return evaluateWatch(st, env);
    throw new IllegalArgumentException("unknown checklist item: " + item);
  }

  private static Row evaluateRoot(StatusParser.Status st) {
    if (st.rootOk) {
      return new Row(
          ITEM_ROOT,
          true,
          Lang.t("pill_connected"),
          Tone.SUCCESS,
          Lang.t("sc_root_ok_title"),
          Lang.t("sc_root_ok_msg"),
          Fix.NONE);
    }
    return new Row(
        ITEM_ROOT,
        false,
        Lang.t("pill_need_permission"),
        Tone.DANGER,
        Lang.t("status_root_needed_title"),
        rootGuide(),
        Fix.NONE);
  }

  private static Row evaluateNotif(StatusParser.Status st, Env env) {
    boolean granted = notificationPermissionGranted(env);
    if (granted && env.notificationsEnabled) {
      return new Row(
          ITEM_NOTIF,
          true,
          Lang.t("pill_allowed"),
          Tone.SUCCESS,
          Lang.t("sc_notif_ready_title"),
          env.sdkInt < 33
              ? Lang.t("sc_notif_ready_msg_pre33")
              : Lang.t("sc_notif_ready_msg"),
          Fix.NONE);
    }
    Fix fix = notificationFix(env);
    if (!granted) {
      if (fix == Fix.REQUEST_NOTIFICATIONS) {
        return new Row(
            ITEM_NOTIF,
            false,
            Lang.t("pill_denied"),
            Tone.WARNING,
            Lang.t("sc_notif_need_title"),
            Lang.t("sc_notif_request_msg"),
            fix);
      }
      return notificationSettingsRow(env);
    }
    return notificationSettingsRow(env);
  }

  private static Row evaluateGoogle(StatusParser.Status st) {
    if (!st.googleInstalled) {
      return new Row(
          ITEM_GOOGLE,
          false,
          Lang.t("pill_not_installed"),
          Tone.WARNING,
          Lang.t("sc_google_missing_title"),
          Lang.t("sc_google_missing_msg"),
          Fix.NONE);
    }
    if (!st.googleEnabled) {
      return new Row(
          ITEM_GOOGLE,
          false,
          Lang.t("pill_google_disabled"),
          Tone.DANGER,
          Lang.t("sc_google_disabled_title"),
          Lang.t("sc_google_disabled_msg"),
          Fix.NONE);
    }
    return new Row(
        ITEM_GOOGLE,
        true,
        Lang.t("pill_in_use"),
        Tone.SUCCESS,
        Lang.t("sc_google_ok_title"),
        Lang.t("sc_google_ok_msg"),
        Fix.NONE);
  }

  private static Row evaluateAssistant(StatusParser.Status st) {
    int a = st.assistantState();
    if (a == StatusParser.ASSIST_GOOGLE) {
      return new Row(
          ITEM_ASSISTANT,
          true,
          "Google",
          Tone.SUCCESS,
          Lang.t("sc_assist_google_title"),
          Lang.t("sc_assist_google_msg"),
          Fix.NONE);
    }
    if (a == StatusParser.ASSIST_UNSET) {
      return new Row(
          ITEM_ASSISTANT,
          null,
          Lang.t("pill_unset"),
          Tone.WARNING,
          Lang.t("sc_assist_unset_title"),
          Lang.t("sc_assist_need_google_msg"),
          Fix.NONE);
    }
    return new Row(
        ITEM_ASSISTANT,
        false,
        Lang.t("pill_other_app"),
        Tone.WARNING,
        Lang.t("sc_assist_other_title"),
        Lang.t("sc_assist_need_google_msg"),
        Fix.NONE);
  }

  private static Row evaluateScreen(StatusParser.Status st) {
    if (st.screenContextOn()) {
      return new Row(
          ITEM_SCREEN,
          true,
          Lang.t("pill_on"),
          Tone.SUCCESS,
          Lang.t("sc_screen_on_title"),
          Lang.t("sc_screen_on_msg"),
          Fix.NONE);
    }
    return new Row(
        ITEM_SCREEN,
        false,
        Lang.t("pill_off"),
        Tone.WARNING,
        Lang.t("sc_screen_off_title"),
        Lang.t("sc_screen_off_msg"),
        Fix.NONE);
  }

  private static Row evaluateBreeno(StatusParser.Status st) {
    if (st.breenoAbsent()) {
      return new Row(
          ITEM_BREENO,
          null,
          Lang.t("pill_absent"),
          Tone.INFO,
          Lang.t("sc_breeno_absent_title"),
          Lang.t("sc_breeno_absent_msg"),
          Fix.NONE);
    }
    if (st.breenoDisabled()) {
      return new Row(
          ITEM_BREENO,
          true,
          Lang.t("pill_inactive"),
          Tone.SUCCESS,
          Lang.t("sc_breeno_disabled_title"),
          Lang.t("sc_breeno_disabled_msg"),
          Fix.NONE);
    }
    return new Row(
        ITEM_BREENO,
        false,
        Lang.t("pill_active"),
        Tone.WARNING,
        Lang.t("sc_breeno_enabled_title"),
        Lang.t("sc_breeno_enabled_msg"),
        Fix.NONE);
  }

  private static Row evaluateMarket(StatusParser.Status st) {
    if ("absent".equals(st.marketState)) {
      return new Row(
          ITEM_MARKET,
          null,
          Lang.t("pill_absent"),
          Tone.INFO,
          Lang.t("sc_market_absent_title"),
          Lang.t("sc_market_absent_msg"),
          Fix.NONE);
    }
    if (st.marketEnabled()) {
      return new Row(
          ITEM_MARKET,
          true,
          Lang.t("pill_active"),
          Tone.SUCCESS,
          Lang.t("sc_market_ok_title"),
          Lang.t("sc_market_ok_msg"),
          Fix.NONE);
    }
    return new Row(
        ITEM_MARKET,
        false,
        Lang.t("pill_inactive"),
        Tone.WARNING,
        Lang.t("sc_market_disabled_title"),
        Lang.t("sc_market_disabled_msg"),
        Fix.OPEN_MARKET_DETAILS);
  }

  private static Row evaluateWatch(StatusParser.Status st, Env env) {
    // v1.1.1 honest state: the service is alive but the bridge dropped and WatchPolicy is
    // reconnecting. Saying "실행 중" here would hide exactly the problem the user reported.
    if (env.watcherServiceRunning && env.watcherReconnecting) {
      return new Row(
          ITEM_WATCH,
          false,
          Lang.t("pill_reconnecting"),
          Tone.WARNING,
          Lang.t("sc_watch_reconnecting_title"),
          Lang.t("sc_watch_reconnecting_msg"),
          Fix.NONE);
    }
    boolean on = st.watcherRunning && env.watcherServiceRunning;
    if (on) {
      // v1.1.5 honest state: with notifications off (POST_NOTIFICATIONS denied on Android 13+,
      // or this app's notification switch off) the running foreground service stays alive, but
      // its notification — and the [Stop] action in it — is not shown in the drawer. Point the
      // user to the in-app TRIGGERS button instead of an action they cannot see.
      boolean notifOk = notificationsOk(env);
      return new Row(
          ITEM_WATCH,
          true,
          Lang.t("pill_running"),
          notifOk ? Tone.SUCCESS : Tone.WARNING,
          Lang.t("sc_watch_on_title"),
          Lang.t(notifOk ? "sc_watch_on_msg" : "sc_watch_on_no_notif_msg"),
          Fix.NONE);
    }
    return new Row(
        ITEM_WATCH,
        false,
        Lang.t("pill_off"),
        Tone.WARNING,
        Lang.t("sc_watch_off_title"),
        Lang.t("sc_watch_off_msg"),
        Fix.NONE);
  }

  private static Row evaluateWarm(StatusParser.Status st, Env env) {
    if (env.warmAlive) {
      return new Row(
          ITEM_WARM,
          true,
          Lang.t("pill_standby"),
          Tone.SUCCESS,
          Lang.t("sc_warm_ready_title"),
          Lang.t("sc_warm_ready_msg"),
          Fix.NONE);
    }
    if (st == null) {
      return new Row(
          ITEM_WARM,
          null,
          Lang.t("checking"),
          Tone.INFO,
          Lang.t("sc_warm_loading_title"),
          Lang.t("sc_loading_msg"),
          Fix.NONE);
    }
    if (st.warmRunning) {
      return new Row(
          ITEM_WARM,
          false,
          Lang.t("pill_off"),
          Tone.WARNING,
          Lang.t("sc_warm_off_title"),
          Lang.t("sc_warm_orphan_msg"),
          Fix.NONE);
    }
    return new Row(
        ITEM_WARM,
        false,
        Lang.t("pill_off"),
        Tone.INFO,
        Lang.t("sc_warm_off_title"),
        Lang.t("sc_warm_off_msg"),
        Fix.NONE);
  }

  // ---------------------------------------------------------------- readiness badge

  /** How many of the seven core readiness items are ready right now. */
  public static int readyCount(StatusParser.Status st, Env env) {
    if (st == null) return 0;
    int n = 0;
    for (String item : CORE_ITEMS) {
      if (Boolean.TRUE.equals(evaluate(item, st, env).on)) n++;
    }
    return n;
  }

  /** Badge text at the top of STATUS, e.g. "5/7 ready" (localized). */
  public static String readinessBadge(StatusParser.Status st, Env env) {
    return Lang.f("badge_ready", readyCount(st, env), CORE_ITEMS.size());
  }

  /** True when every core readiness item is ready (badge uses the success colors). */
  public static boolean allReady(StatusParser.Status st, Env env) {
    return st != null && readyCount(st, env) == CORE_ITEMS.size();
  }

  // ---------------------------------------------------------------- v1.2.6 status hero

  /** Localized checklist label key for one core item id. */
  static String itemLabelKey(String item) {
    if (ITEM_ROOT.equals(item)) return "item_root";
    if (ITEM_NOTIF.equals(item)) return "item_notif";
    if (ITEM_GOOGLE.equals(item)) return "item_google";
    if (ITEM_ASSISTANT.equals(item)) return "item_assistant";
    if (ITEM_SCREEN.equals(item)) return "item_screen";
    if (ITEM_BREENO.equals(item)) return "item_breeno";
    if (ITEM_MARKET.equals(item)) return "item_market";
    if (ITEM_WATCH.equals(item)) return "item_watch";
    if (ITEM_WARM.equals(item)) return "item_warm";
    return item;
  }

  /** First core item that needs attention (on == false), or null when none does. */
  public static String firstIssueItem(StatusParser.Status st, Env env) {
    if (st == null) return null;
    for (String item : CORE_ITEMS) {
      if (Boolean.FALSE.equals(evaluate(item, st, env).on)) return item;
    }
    return null;
  }

  /**
   * How many things need the user's attention right now: every core item marked not-ready
   * ({@code on == false}) plus one when the Google app is system-frozen (dispatch ok but no
   * screen). Unknown / not-applicable rows (on == null) are not counted.
   */
  public static int needCount(StatusParser.Status st, Env env) {
    if (st == null) return 0;
    int n = 0;
    for (String item : CORE_ITEMS) {
      if (Boolean.FALSE.equals(evaluate(item, st, env).on)) n++;
    }
    if (st.rootOk && StatusParser.isGoogleFrozen(st.googleFrozen)) n++;
    return n;
  }

  /** True when the status snapshot is fully ready and the Google app is not frozen. */
  public static boolean heroReady(StatusParser.Status st, Env env) {
    return allReady(st, env) && !StatusParser.isGoogleFrozen(st.googleFrozen);
  }

  /**
   * v1.3.7: true when the status snapshot is readable (su) and explicitly reports the Google app
   * as system-frozen ({@code google_frozen=1}) — the comparison status line then carries the
   * emphasized frozen tag and the screen highlights it.
   */
  public static boolean compareStatusFrozen(StatusParser.Status st) {
    return st != null && st.rootOk && StatusParser.isGoogleFrozen(st.googleFrozen);
  }

  /**
   * v1.3.6: one line reflecting an explicit status re-check in the comparison summary sentence —
   * e.g. "상태 다시 확인 18:02:11: 5/7 준비됨 · …". Empty when no re-check ran yet or there is no
   * snapshot. Built only from structural status values through the localized Lang keys.
   *
   * <p>v1.3.7: when the Google app is system-frozen the line uses the emphasized
   * {@code cmp_status_recheck_frozen} form ("⚠ Google 앱 동결 · 상태 다시 확인 …") so the cause
   * stands out instead of being buried in the generic summary.
   */
  public static String compareStatusLine(long checkedAtMs, StatusParser.Status st, Env env) {
    if (checkedAtMs <= 0L || st == null || env == null) return "";
    String key = compareStatusFrozen(st) ? "cmp_status_recheck_frozen" : "cmp_status_recheck";
    return Lang.f(
        key,
        Practice.clock(checkedAtMs),
        readinessBadge(st, env),
        heroSummary(st, env));
  }

  /**
   * v1.2.6 status hero headline: "Checking…" while loading, "Setup needed" without su,
   * "Working normally" when ready, otherwise "N to check" (or the generic check-needed text when
   * the only gaps are optional/unknown items).
   */
  public static String heroTitle(StatusParser.Status st, Env env) {
    if (st == null) return Lang.t("hero_checking");
    if (!st.rootOk) return Lang.t("hero_need_root");
    if (heroReady(st, env)) return Lang.t("hero_ready");
    int n = needCount(st, env);
    return n > 0 ? Lang.f("hero_need_count", n) : Lang.t("hero_need_generic");
  }

  /** v1.2.6 one-line summary under the hero headline. */
  public static String heroSummary(StatusParser.Status st, Env env) {
    if (st == null) return Lang.t("status_loading_caption");
    if (!st.rootOk) return Lang.t("hero_summary_root");
    if (heroReady(st, env)) return Lang.t("hero_summary_ready");
    if (StatusParser.isGoogleFrozen(st.googleFrozen)) return Lang.t("hero_summary_frozen");
    String issue = firstIssueItem(st, env);
    if (issue != null) return Lang.f("hero_summary_issue", Lang.t(itemLabelKey(issue)));
    return Lang.t("hero_summary_partial");
  }

  /** Tone for the hero: SUCCESS when ready, DANGER without su, WARNING when something needs work. */
  public static Tone heroTone(StatusParser.Status st, Env env) {
    if (st == null) return Tone.INFO;
    if (!st.rootOk) return Tone.DANGER;
    if (heroReady(st, env)) return Tone.SUCCESS;
    return Tone.WARNING;
  }
}
