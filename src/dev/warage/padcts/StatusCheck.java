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
 * <p>No Android imports so the desktop JVM tests drive exactly the same decisions the screen uses.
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

  /** The seven core readiness items counted in the "N/7 준비됨" badge (watch/warm are optional). */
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

  /** The Shark-en / KernelSU guidance kept next to every su failure. */
  public static final String ROOT_GUIDE =
      "Shark-en v2.6.1로 임시 루팅하고 KernelSU v3.3.1에서 PadCTS의 su 요청을 허용하세요.";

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
    /** Open HeyTap 앱스토어's application details screen. */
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

    public Env(
        int sdkInt,
        boolean notifPermissionGranted,
        boolean notificationsEnabled,
        boolean askedNotifBefore,
        boolean canAskNotifAgain,
        boolean watcherServiceRunning,
        boolean warmAlive) {
      this.sdkInt = sdkInt;
      this.notifPermissionGranted = notifPermissionGranted;
      this.notificationsEnabled = notificationsEnabled;
      this.askedNotifBefore = askedNotifBefore;
      this.canAskNotifAgain = canAskNotifAgain;
      this.watcherServiceRunning = watcherServiceRunning;
      this.warmAlive = warmAlive;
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
   * What tapping the 알림 권한 row should do when it is not ready: ask for the permission while the
   * system still lets us show the dialog, otherwise open this app's notification settings screen.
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
          "허용됨",
          Tone.SUCCESS,
          "알림 권한이 허용됐어요",
          "감시 알림과 결과 알림을 표시할 수 있어요.",
          Fix.NONE);
    }
    if (granted) {
      return new Row(
          ITEM_NOTIF,
          false,
          "꺼짐",
          Tone.WARNING,
          "권한은 허용됐지만 알림이 꺼져 있어요",
          "알림 설정 화면에서 PadCTS 알림을 켜 주세요.",
          Fix.OPEN_NOTIFICATION_SETTINGS);
    }
    return new Row(
        ITEM_NOTIF,
        false,
        "미허용",
        Tone.WARNING,
        "알림 권한이 허용되지 않았어요",
        "알림 없이도 감시는 동작해요. 행을 다시 누르면 권한을 다시 요청하거나 알림 설정 화면을 열게요.",
        Fix.NONE);
  }

  /** Callout when the notification settings screen could not be opened at all. */
  public static Row settingsOpenFailed() {
    return new Row(
        ITEM_NOTIF,
        false,
        "미허용",
        Tone.WARNING,
        "설정 화면을 열지 못했어요",
        "시스템 설정 > 앱 > PadCTS > 알림에서 직접 허용해 주세요.",
        Fix.NONE);
  }

  /** Guidance row when opening this app's notification settings screen is the remaining fix. */
  public static Row notificationSettingsRow(Env env) {
    if (notificationPermissionGranted(env)) {
      return new Row(
          ITEM_NOTIF,
          false,
          "꺼짐",
          Tone.WARNING,
          "알림이 꺼져 있어요",
          "시스템 알림 설정에서 PadCTS 알림을 켜 주세요. (감시 자체는 계속 동작해요.)",
          Fix.OPEN_NOTIFICATION_SETTINGS);
    }
    return new Row(
        ITEM_NOTIF,
        false,
        "미허용",
        Tone.WARNING,
        "알림 권한이 필요해요",
        "알림 설정 화면에서 PadCTS 알림을 허용으로 바꿔 주세요.",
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
          "확인 중…",
          Tone.INFO,
          "상태를 읽는 중이에요",
          "잠시 후 항목을 다시 눌러 확인하세요.",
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
          "연결됨",
          Tone.SUCCESS,
          "임시 루팅 (su) 연결됨",
          "su 명령이 정상 동작해요. SETUP과 TRIGGERS를 쓸 수 있어요.",
          Fix.NONE);
    }
    return new Row(
        ITEM_ROOT, false, "권한 필요", Tone.DANGER, "임시 루팅(su)이 필요해요", ROOT_GUIDE, Fix.NONE);
  }

  private static Row evaluateNotif(StatusParser.Status st, Env env) {
    boolean granted = notificationPermissionGranted(env);
    if (granted && env.notificationsEnabled) {
      return new Row(
          ITEM_NOTIF,
          true,
          "허용됨",
          Tone.SUCCESS,
          "알림 권한 허용됨",
          env.sdkInt < 33
              ? "알림이 켜져 있어요. 감시 알림과 결과 알림을 표시할 수 있어요."
              : "알림 권한이 허용되어 있어요. 감시 알림과 결과 알림을 표시할 수 있어요.",
          Fix.NONE);
    }
    Fix fix = notificationFix(env);
    if (!granted) {
      if (fix == Fix.REQUEST_NOTIFICATIONS) {
        return new Row(
            ITEM_NOTIF,
            false,
            "미허용",
            Tone.WARNING,
            "알림 권한이 필요해요",
            "알림 권한 요청 창에서 [허용]을 눌러 주세요.",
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
          "설치 안 됨",
          Tone.WARNING,
          "Google 앱이 설치되어 있지 않아요",
          "com.google.android.googlequicksearchbox 패키지가 필요해요. Play 스토어에서 Google 앱을 설치하세요.",
          Fix.NONE);
    }
    if (!st.googleEnabled) {
      return new Row(
          ITEM_GOOGLE,
          false,
          "사용 중지됨",
          Tone.DANGER,
          "Google 앱이 사용 중지되어 있어요",
          "SETUP의 [Google 앱 사용 설정]을 누르세요.",
          Fix.NONE);
    }
    return new Row(
        ITEM_GOOGLE,
        true,
        "사용 중",
        Tone.SUCCESS,
        "Google 앱 사용 중",
        "서클 투 서치·제미나이가 Google 앱을 통해 호출돼요.",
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
          "기본 어시스턴트: Google",
          "Google이 기본 디지털 어시스턴트로 지정되어 있어요.",
          Fix.NONE);
    }
    if (a == StatusParser.ASSIST_UNSET) {
      return new Row(
          ITEM_ASSISTANT,
          null,
          "미설정",
          Tone.WARNING,
          "기본 어시스턴트가 미설정이에요",
          "SETUP의 [Google 기본 어시스턴트로 설정]을 누르세요.",
          Fix.NONE);
    }
    return new Row(
        ITEM_ASSISTANT,
        false,
        "다른 앱",
        Tone.WARNING,
        "다른 앱이 기본 어시스턴트예요",
        "SETUP의 [Google 기본 어시스턴트로 설정]을 누르세요.",
        Fix.NONE);
  }

  private static Row evaluateScreen(StatusParser.Status st) {
    if (st.screenContextOn()) {
      return new Row(
          ITEM_SCREEN,
          true,
          "켜짐",
          Tone.SUCCESS,
          "화면 읽기 켜짐",
          "Assistant can see the screen(화면 텍스트·스크린샷)이 켜져 있어요.",
          Fix.NONE);
    }
    return new Row(
        ITEM_SCREEN,
        false,
        "꺼짐",
        Tone.WARNING,
        "화면 읽기가 꺼져 있어요",
        "SETUP의 [화면 읽기 켜기 (Assistant can see the screen)]를 누르세요.",
        Fix.NONE);
  }

  private static Row evaluateBreeno(StatusParser.Status st) {
    if (st.breenoAbsent()) {
      return new Row(
          ITEM_BREENO,
          null,
          "없음",
          Tone.INFO,
          "Breeno 앱이 없어요",
          "하단 바 감지는 불가능하고 전원 버튼 길게 누르기 감지만 동작해요.",
          Fix.NONE);
    }
    if (st.breenoDisabled()) {
      return new Row(
          ITEM_BREENO,
          true,
          "비활성",
          Tone.SUCCESS,
          "Breeno 비활성 (원하는 상태)",
          "하단 바 길게 누르기 감지가 동작할 수 있어요.",
          Fix.NONE);
    }
    return new Row(
        ITEM_BREENO,
        false,
        "활성",
        Tone.WARNING,
        "Breeno가 활성 상태예요",
        "하단 바 감지를 쓰려면 SETUP의 [Breeno 비활성화]를 누르세요. 전원 버튼 감지는 Breeno 상태와 무관해요.",
        Fix.NONE);
  }

  private static Row evaluateMarket(StatusParser.Status st) {
    if ("absent".equals(st.marketState)) {
      return new Row(
          ITEM_MARKET,
          null,
          "없음",
          Tone.INFO,
          "HeyTap 앱스토어가 없어요",
          "Google 앱을 다시 끄는 감시 대상이 없어요.",
          Fix.NONE);
    }
    if (st.marketEnabled()) {
      return new Row(
          ITEM_MARKET,
          true,
          "활성",
          Tone.SUCCESS,
          "HeyTap 앱스토어 활성",
          "Google 앱을 비활성화하지 않았는지 읽기 전용으로 점검해요.",
          Fix.NONE);
    }
    return new Row(
        ITEM_MARKET,
        false,
        "비활성",
        Tone.WARNING,
        "HeyTap 앱스토어가 비활성 상태예요",
        "Google 앱을 다시 켜 두세요. 필요하면 앱 설정 화면에서 HeyTap 앱스토어를 사용으로 바꿀 수 있어요.",
        Fix.OPEN_MARKET_DETAILS);
  }

  private static Row evaluateWatch(StatusParser.Status st, Env env) {
    boolean on = st.watcherRunning && env.watcherServiceRunning;
    if (on) {
      return new Row(
          ITEM_WATCH,
          true,
          "실행 중",
          Tone.SUCCESS,
          "Breeno 로그 감시 실행 중",
          "알림의 [끄기] 또는 TRIGGERS 버튼으로 한 번에 끌 수 있어요.",
          Fix.NONE);
    }
    return new Row(
        ITEM_WATCH,
        false,
        "꺼짐",
        Tone.WARNING,
        "Breeno 로그 감시가 꺼져 있어요",
        "TRIGGERS의 [Breeno 로그 감시 켜기]를 누르면 하단 바·전원 버튼 길게 누르기를 감지해요.",
        Fix.NONE);
  }

  private static Row evaluateWarm(StatusParser.Status st, Env env) {
    if (env.warmAlive) {
      return new Row(
          ITEM_WARM,
          true,
          "대기 중",
          Tone.SUCCESS,
          "빠른 호출: 대기 중",
          "상주 워밍업 헬퍼가 바인더를 잡아 두어 감지 즉시 파이프 한 줄로 호출해요.",
          Fix.NONE);
    }
    if (st == null) {
      return new Row(
          ITEM_WARM,
          null,
          "확인 중…",
          Tone.INFO,
          "빠른 호출 상태를 읽는 중이에요",
          "잠시 후 항목을 다시 눌러 확인하세요.",
          Fix.NONE);
    }
    if (st.warmRunning) {
      return new Row(
          ITEM_WARM,
          false,
          "꺼짐",
          Tone.WARNING,
          "빠른 호출: 꺼짐",
          "상주 헬퍼 PID가 남아 있지만 이 앱이 연결하고 있지 않아요. 감시를 껐다 켜면 정리돼요.",
          Fix.NONE);
    }
    return new Row(
        ITEM_WARM,
        false,
        "꺼짐",
        Tone.INFO,
        "빠른 호출: 꺼짐",
        "Breeno 로그 감시를 켜면 상주 헬퍼가 함께 대기해요. 감시 없이 원탭·타일은 원샷 호출로 동작해요.",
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

  /** Badge text at the top of STATUS, e.g. "5/7 준비됨". */
  public static String readinessBadge(StatusParser.Status st, Env env) {
    return readyCount(st, env) + "/" + CORE_ITEMS.size() + " 준비됨";
  }

  /** True when every core readiness item is ready (badge uses the success colors). */
  public static boolean allReady(StatusParser.Status st, Env env) {
    return st != null && readyCount(st, env) == CORE_ITEMS.size();
  }
}
