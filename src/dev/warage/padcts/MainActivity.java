// SPDX-License-Identifier: GPL-3.0-only
// PadCTS — UI built on the Ember-inspired design system (Views.java), GPL-3.0-only.
package dev.warage.padcts;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Single-screen PadCTS UI: STATUS, SETUP (one-tap setup + stock restore), TRIGGERS (CTS/Gemini
 * test buttons, Quick Settings tile help, optional Breeno log watcher) and GUIDE.
 * No Xposed, Vector, Zygisk or launcher hooks — only temporary root (su).
 */
public final class MainActivity extends Activity {
  private static final int REQ_NOTIF = 4201;

  private final RootRunner root = new RootRunner();
  private final ExecutorService worker = Executors.newSingleThreadExecutor();
  private final Handler main = new Handler(Looper.getMainLooper());

  private FrameLayout frame;
  private ScrollView scroll;

  private StatusParser.Status status;
  private boolean statusLoading;
  private String statusReadError;

  private boolean busy;
  private String busyText = "";
  private String notice;
  private String problem;
  private String recentsProblem;

  private boolean triggering;
  private String triggeringKind;
  private String triggerOutput;

  private boolean watchBusy;
  private boolean firstResume = true;

  // v0.2 — interactive STATUS checklist: which row is re-checking, the result callout of the
  // last tap, and whether a POST_NOTIFICATIONS dialog belongs to the watch-start flow.
  private String checkingItem;
  private StatusCheck.Row checkResult;
  private boolean notifRequestForWatch;
  // v0.2 — last in-screen trigger result: headline shows elapsed ms + route (빠른 호출/기본 호출/폴백).
  private String triggerHeadline;
  private boolean triggerSucceeded;

  // v0.2.1 — selectable launcher icon (five <activity-alias> entries toggled with DONT_KILL_APP).
  private String iconChoice = IconChoice.DEFAULT_ID;
  private String iconNotice;
  private String iconProblem;

  // ---------------------------------------------------------------- lifecycle

  @Override
  protected void attachBaseContext(Context base) {
    super.attachBaseContext(base);
    applyOverrideConfiguration(ThemePreference.override(base));
  }

  @Override
  protected void onCreate(Bundle state) {
    super.onCreate(state);
    if (Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);
    frame = new FrameLayout(this);
    frame.setBackgroundColor(ink(R.color.op_background));
    if (Build.VERSION.SDK_INT >= 30) {
      frame.setOnApplyWindowInsetsListener(
          (v, insets) -> {
            android.graphics.Insets b =
                insets.getInsets(
                    WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(b.left, b.top, b.right, b.bottom);
            return insets;
          });
    }
    setContentView(frame);
    if (state != null) {
      notice = state.getString("notice");
      problem = state.getString("problem");
      triggerOutput = state.getString("triggerOutput");
    }
    // v0.2.1: load the saved icon choice and repair drifted alias states (fresh install: no-op).
    iconChoice = LauncherIcons.selected(this);
    LauncherIcons.sync(this);
    applyRecentsHide(false);
    render();
    refreshStatus();
  }

  @Override
  protected void onSaveInstanceState(Bundle out) {
    super.onSaveInstanceState(out);
    out.putString("notice", notice);
    out.putString("problem", problem);
    out.putString("triggerOutput", triggerOutput);
  }

  @Override
  protected void onResume() {
    super.onResume();
    applyRecentsHide(true);
    if (firstResume) {
      firstResume = false;
      return;
    }
    // The watcher can also stop outside this screen (notification [끄기], a dead root logcat loop,
    // process cleanup). Re-read status on return so the button, callout and status card are not
    // left showing the state from before.
    if (!busy && !triggering && !watchBusy && !statusLoading) refreshStatusQuiet();
  }

  @Override
  protected void onDestroy() {
    super.onDestroy();
    worker.shutdown();
  }

  /**
   * Leaving while a setup/restore su script, a trigger plan or a watch toggle is still running
   * would destroy this activity while the worker keeps going: the result is dropped by the
   * postUi alive() guard and reopening PadCTS starts a new instance with busy/triggering/
   * watchBusy=false, so a second action can overlap the first (or a second trigger can queue
   * behind the running one). Stay on the screen until it finishes; Home still works.
   */
  @Override
  public void onBackPressed() {
    if (busy || triggering || watchBusy) {
      Toast.makeText(this, "작업이 진행 중이에요. 끝날 때까지 기다려 주세요.", Toast.LENGTH_SHORT).show();
      return;
    }
    super.onBackPressed();
  }

  @Override
  public void onConfigurationChanged(Configuration newConfig) {
    super.onConfigurationChanged(newConfig);
    render();
  }

  // ---------------------------------------------------------------- rendering

  private int ink(int res) {
    return getColor(res);
  }

  private void styleSystemBars() {
    boolean dark = ThemePreference.dark(this);
    Window w = getWindow();
    if (Build.VERSION.SDK_INT >= 30) {
      WindowInsetsController c = w.getInsetsController();
      if (c != null) {
        int mask =
            WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
        c.setSystemBarsAppearance(dark ? 0 : mask, mask);
      }
    } else {
      w.setStatusBarColor(ink(R.color.op_background));
      w.setNavigationBarColor(ink(R.color.op_background));
      View d = w.getDecorView();
      int flags =
          View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
      int cur = d.getSystemUiVisibility();
      d.setSystemUiVisibility(dark ? (cur & ~flags) : (cur | flags));
    }
  }

  private void render() {
    int oldY = scroll == null ? 0 : scroll.getScrollY();
    styleSystemBars();
    frame.removeAllViews();

    LinearLayout shell = new LinearLayout(this);
    shell.setOrientation(LinearLayout.VERTICAL);
    shell.addView(topBar());

    LinearLayout page = Views.page(this);
    buildPage(page);

    scroll = (ScrollView) Views.scroll(page);
    scroll.setBackgroundColor(ink(R.color.op_background));
    shell.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
    frame.addView(shell, new FrameLayout.LayoutParams(-1, -1));
    scroll.post(() -> scroll.scrollTo(0, oldY));
  }

  private View topBar() {
    LinearLayout bar = new LinearLayout(this);
    bar.setGravity(Gravity.CENTER_VERTICAL);
    bar.setPadding(Views.dp(this, 16), Views.dp(this, 6), Views.dp(this, 4), 0);
    ImageView logo = new ImageView(this);
    logo.setImageResource(R.drawable.ic_padcts);
    logo.setContentDescription("PadCTS");
    LinearLayout.LayoutParams lp =
        new LinearLayout.LayoutParams(Views.dp(this, 28), Views.dp(this, 28));
    lp.setMargins(0, 0, Views.dp(this, 10), 0);
    bar.addView(logo, lp);
    TextView brand = new TextView(this);
    brand.setText("PadCTS");
    brand.setTextSize(Views.TITLE);
    brand.setTypeface(Views.medium());
    brand.setTextColor(ink(R.color.op_text));
    bar.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
    final boolean dark = ThemePreference.dark(this);
    bar.addView(
        Views.iconButton(
            this,
            dark ? R.drawable.op_ic_light_mode : R.drawable.op_ic_dark_mode,
            dark ? "라이트 테마로 전환" : "다크 테마로 전환",
            () -> {
              // Recreating mid-trigger or mid-watch-toggle destroys this instance, whose result
              // callback is then dropped (alive()); the recreated screen starts with
              // triggering/watchBusy=false and could show stale state or start a second action.
              if (busy || triggering || watchBusy) return;
              ThemePreference.setDark(this, !dark);
              recreate();
            }));
    return bar;
  }

  private void buildPage(LinearLayout page) {
    Views.header(
        page,
        "서클 투 서치 · 제미나이",
        "임시 루팅(su)만으로 빠른 설정 타일과 원탭 실행을 켜요. Vector·Zygisk·Xposed·런처 훅 없음.",
        this::onRefreshClick);

    buildStatusCard(page);
    buildSetupCard(page);
    buildTriggersCard(page);
    buildRecentsCard(page);
    buildIconCard(page);
    buildGuideCard(page);

    String ver = versionLabel();
    Views.caption(
        page,
        "PadCTS"
            + (ver.isEmpty() ? "" : " " + ver)
            + " · GPL-3.0-only · UI 참고: wolfdate25/ember · 로그·호출 사실 참고: JngVedere/OPD2515_CST");
  }

  /**
   * "v0.1.6" taken from the installed APK's versionName. The footer used to be a hand-edited literal
   * and the v0.1.5 bump missed it, so the app still showed the previous version; read it from the
   * package so the footer can never drift from the manifest version again.
   */
  private String versionLabel() {
    try {
      String v =
          Build.VERSION.SDK_INT >= 33
              ? getPackageManager()
                  .getPackageInfo(getPackageName(), PackageManager.PackageInfoFlags.of(0))
                  .versionName
              : getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
      return v == null || v.trim().isEmpty() ? "" : "v" + v.trim();
    } catch (PackageManager.NameNotFoundException | RuntimeException e) {
      return "";
    }
  }

  // ---------------------------------------------------------------- STATUS

  private void buildStatusCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    StatusCheck.Env env = checkEnv();
    boolean loading = status == null;
    boolean allReady = !loading && StatusCheck.allReady(status, env);
    String badgeText = loading ? "점검 중…" : StatusCheck.readinessBadge(status, env);
    TextView badge =
        Views.chip(
            this,
            badgeText,
            allReady ? R.color.op_success : R.color.op_primary,
            allReady ? R.color.op_success_container : R.color.op_primary_container);
    Views.cardHeaderBadge(
        card,
        "STATUS",
        badge,
        "지금 상태",
        "항목을 누르면 그 항목을 바로 다시 확인하고, 부족하면 고치는 방법을 안내해요.");

    statusCheckRow(card, StatusCheck.ITEM_ROOT, "임시 루팅 (su)", env);
    statusCheckRow(card, StatusCheck.ITEM_NOTIF, "알림 권한", env);
    statusCheckRow(card, StatusCheck.ITEM_GOOGLE, "Google 앱", env);
    statusCheckRow(card, StatusCheck.ITEM_ASSISTANT, "기본 어시스턴트", env);
    statusCheckRow(card, StatusCheck.ITEM_SCREEN, "화면 읽기", env);
    statusCheckRow(card, StatusCheck.ITEM_BREENO, "Breeno", env);
    statusCheckRow(card, StatusCheck.ITEM_MARKET, "HeyTap 앱스토어", env);
    statusCheckRow(card, StatusCheck.ITEM_WATCH, "Breeno 로그 감시", env);
    statusCheckRow(card, StatusCheck.ITEM_WARM, "빠른 호출", env);

    if (checkResult != null) {
      Views.Tone tone = viewsTone(checkResult.tone);
      String actionLabel = checkActionLabel(checkResult.fix);
      if (actionLabel != null) {
        final StatusCheck.Fix fix = checkResult.fix;
        Views.calloutAction(
            card,
            tone,
            checkResult.title,
            checkResult.message,
            actionLabel,
            () -> applySettingsFix(fix));
      } else {
        Views.callout(card, tone, checkResult.title, checkResult.message);
      }
    }

    if (statusLoading) Views.caption(card, "상태를 확인하는 중…");

    if (status != null && !status.rootOk) {
      // Keep the Shark-en guidance visible even when the su failure has a raw detail (e.g. the
      // Java "Cannot run program \"su\"" message before Shark-en is enabled).
      String guide = "Shark-en v2.6.1로 임시 루팅하고 KernelSU v3.3.1에서 PadCTS의 su 요청을 허용하세요.";
      Views.callout(
          card,
          Views.Tone.DANGER,
          "임시 루팅(su)이 필요해요",
          statusReadError == null ? guide : guide + "\n" + statusReadError);
    } else if (statusReadError != null) {
      Views.callout(card, Views.Tone.DANGER, "상태 확인 실패", statusReadError);
    }

    if (status != null && !status.googleDisabled.isEmpty()) {
      Views.callout(
          card,
          Views.Tone.DANGER,
          "HeyTap 앱스토어가 Google 앱을 비활성화했을 수 있어요",
          "사용 중지된 Google 패키지: "
              + TextUtils.join(", ", status.googleDisabled)
              + "\nSETUP의 [Google 앱 사용 설정] 또는 [순정 복구] 뒤 다시 확인하세요.");
    }
    Views.caption(card, "HeyTap 앱스토어 점검은 읽기 전용이에요. 백그라운드에서 다른 앱을 강제로 끄지 않아요.");
    Views.caption(card, "각 항목을 누르면 그 항목만 다시 확인해요. 오른쪽 위 새로고침은 전체를 다시 읽어요.");
  }

  // ---------------------------------------------------------------- STATUS checklist helpers

  /** One tappable STATUS row built from the shared pure-Java rules in {@link StatusCheck}. */
  private void statusCheckRow(
      LinearLayout card, String item, String label, StatusCheck.Env env) {
    boolean checking = item.equals(checkingItem);
    StatusCheck.Row row = StatusCheck.evaluate(item, status, env);
    Boolean on = checking ? null : row.on;
    String value = checking ? "확인 중…" : row.pill;
    Views.checkRow(card, label, on, value, checking, () -> onCheckItem(item));
  }

  private StatusCheck.Env checkEnv() {
    int sdk = Build.VERSION.SDK_INT;
    boolean perm =
        sdk < 33
            || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    boolean enabled = notificationsEnabled();
    boolean asked = getSharedPreferences("ui", MODE_PRIVATE).getBoolean("notif.asked", false);
    boolean canAsk = false;
    if (sdk >= 33) {
      try {
        canAsk = shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS);
      } catch (RuntimeException ignored) {
      }
    }
    return new StatusCheck.Env(
        sdk, perm, enabled, asked, canAsk, WatcherService.running, WarmHelper.isAlive());
  }

  private boolean notificationsEnabled() {
    try {
      NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
      return nm == null || nm.areNotificationsEnabled();
    } catch (RuntimeException e) {
      return true;
    }
  }

  private static Views.Tone viewsTone(StatusCheck.Tone tone) {
    switch (tone) {
      case SUCCESS:
        return Views.Tone.SUCCESS;
      case WARNING:
        return Views.Tone.WARNING;
      case DANGER:
        return Views.Tone.DANGER;
      default:
        return Views.Tone.INFO;
    }
  }

  private static String checkActionLabel(StatusCheck.Fix fix) {
    if (fix == StatusCheck.Fix.OPEN_NOTIFICATION_SETTINGS) return "알림 설정 열기";
    if (fix == StatusCheck.Fix.OPEN_MARKET_DETAILS) return "HeyTap 앱스토어 설정 열기";
    return null;
  }

  /** Opens the settings screen a fix maps to (pure-Java action/package mapping in StatusCheck). */
  private boolean applySettingsFix(StatusCheck.Fix fix) {
    String action = StatusCheck.settingsAction(fix);
    String pkg = StatusCheck.settingsPackage(fix);
    if (action == null || pkg == null) return false;
    try {
      Intent i = new Intent(action);
      if (fix == StatusCheck.Fix.OPEN_NOTIFICATION_SETTINGS) {
        i.putExtra(Settings.EXTRA_APP_PACKAGE, pkg);
      } else {
        i.setData(Uri.parse("package:" + pkg));
      }
      i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      startActivity(i);
      return true;
    } catch (RuntimeException e) {
      if (fix == StatusCheck.Fix.OPEN_NOTIFICATION_SETTINGS) {
        try {
          Intent fallback = new Intent(StatusCheck.ACTION_APPLICATION_DETAILS);
          fallback.setData(Uri.parse("package:" + pkg));
          fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
          startActivity(fallback);
          return true;
        } catch (RuntimeException ignored) {
        }
      }
      return false;
    }
  }

  // ---------------------------------------------------------------- SETUP

  private void buildSetupCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    Views.cardHeader(
        card,
        "SETUP",
        "원클릭 설정 & 순정 복구",
        "바꾸기 전에 현재 값을 /data/adb/padcts/backup.env에 저장하고, [순정 복구]로 그대로 되돌려요.");
    if (busy) addBusyRow(card, busyText);
    if (notice != null) Views.callout(card, Views.Tone.SUCCESS, "완료", notice);
    if (problem != null) Views.callout(card, Views.Tone.DANGER, "문제가 생겼어요", problem);

    boolean rooted = status != null && status.rootOk;
    boolean locked = busy || !rooted;

    // 1) Google assistant
    boolean assistantIsGoogle =
        status != null && status.assistantState() == StatusParser.ASSIST_GOOGLE;
    boolean googleUsable = status != null && status.googleUsable();
    LinearLayout row1 = Views.actions(card);
    Button assistBtn =
        Views.primaryButton(
            row1,
            assistantIsGoogle ? "✓ Google이 기본 어시스턴트" : "Google 기본 어시스턴트로 설정",
            () -> runSetup("Google 기본 어시스턴트로 설정 중…", (repo, st) -> repo.applyAssistant(st)));
    assistBtn.setEnabled(!locked && googleUsable && !assistantIsGoogle);
    assistBtn.setAlpha(assistBtn.isEnabled() ? 1f : 0.45f);
    if (!googleUsable && status != null) {
      Views.caption(card, "Google 앱을 먼저 설치·사용 설정해야 어시스턴트로 지정할 수 있어요.");
    }

    // 2) screen context toggle
    LinearLayout row2 = Views.actions(card);
    boolean screenOn = status != null && status.screenContextOn();
    Button screenBtn =
        Views.button(
            row2,
            screenOn ? "화면 읽기 끄기" : "화면 읽기 켜기 (Assistant can see the screen)",
            () ->
                runSetup(
                    screenOn ? "화면 읽기 끄는 중…" : "화면 읽기 켜는 중…",
                    (repo, st) -> repo.applyScreenContext(st, !screenOn)));
    screenBtn.setEnabled(!locked);
    screenBtn.setAlpha(!locked ? 1f : 0.45f);

    // 3) Google enable (only when installed but disabled)
    if (status != null && status.googleInstalled && !status.googleEnabled) {
      LinearLayout rowG = Views.actions(card);
      Button gBtn =
          Views.primaryButton(
              rowG, "Google 앱 사용 설정", () -> runSetup("Google 앱 사용 설정 중…", CtsRepository::enableGoogle));
      gBtn.setEnabled(!locked);
      gBtn.setAlpha(!locked ? 1f : 0.45f);
    }

    // 4) Breeno disable / enable
    LinearLayout row3 = Views.actions(card);
    boolean breenoDisabled = status != null && status.breenoDisabled();
    boolean breenoAbsent = status == null || status.breenoAbsent();
    Button breenoBtn =
        Views.button(
            row3,
            breenoDisabled ? "Breeno 다시 활성화" : "Breeno 비활성화",
            () ->
                runSetup(
                    breenoDisabled ? "Breeno 다시 활성화 중…" : "Breeno 비활성화 중…",
                    (repo, st) ->
                        breenoDisabled ? repo.enableBreeno(st) : repo.disableBreeno(st)));
    breenoBtn.setEnabled(!locked && !breenoAbsent);
    breenoBtn.setAlpha(breenoBtn.isEnabled() ? 1f : 0.45f);
    if (breenoAbsent && status != null) {
      Views.caption(card, "Breeno 앱(com.heytap.speechassist)이 없어 비활성화할 대상이 없어요. 삭제된 경우 하단 바 감지는 동작하지 않아요.");
    }

    // 5) restore
    boolean hasBackup = status != null && status.backupPresent;
    LinearLayout row4 = Views.actions(card);
    Button restoreBtn =
        Views.dangerButton(
            row4, "순정 복구 (저장된 초기값으로 되돌리기)", () -> runSetup("순정 복구 중…", CtsRepository::restoreStock));
    restoreBtn.setEnabled(!locked && hasBackup);
    restoreBtn.setAlpha(restoreBtn.isEnabled() ? 1f : 0.45f);
    Views.caption(
        card,
        hasBackup
            ? "backup.env가 있어요. 어시스턴트·화면 읽기·Breeno 상태를 저장해 둔 값으로 되돌려요."
            : "아직 저장된 초기값이 없어요. 위 설정을 바꾸면 자동으로 backup.env를 만들어요.");
  }

  // ---------------------------------------------------------------- TRIGGERS

  private void buildTriggersCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    Views.cardHeader(
        card,
        "TRIGGERS",
        "원탭 실행 · 빠른 설정 타일",
        "su로 직접 호출하고, 거부되면 Google 핸드오프 → ASSIST → 검색 순서로 자동 대체해요.");

    boolean rooted = status != null && status.rootOk;
    boolean googleUsable = status != null && status.googleUsable();
    boolean canTrigger = !busy && !triggering && rooted && googleUsable;

    if (triggering) addBusyRow(card, TriggerRunner.kindLabel(triggeringKind) + " 실행 중…");
    if (triggerHeadline != null && !triggerHeadline.isEmpty()) {
      Views.callout(
          card,
          triggerSucceeded ? Views.Tone.SUCCESS : Views.Tone.WARNING,
          triggerSucceeded ? "호출 결과" : "호출 실패",
          triggerHeadline);
    }
    if (triggerOutput != null && !triggerOutput.isEmpty()) {
      Views.output(card, triggerOutput);
    }
    SharedPreferences prefs = getSharedPreferences(TriggerRunner.PREFS, Context.MODE_PRIVATE);
    String last = prefs.getString(TriggerRunner.KEY_LAST_TRIGGER, null);
    if (last != null) Views.caption(card, "마지막 실행: " + last);

    LinearLayout row = Views.actions(card);
    Button ctsBtn =
        Views.primaryButton(row, "서클 투 서치 테스트", () -> runTrigger(TriggerPlan.KIND_CTS));
    ctsBtn.setEnabled(canTrigger);
    ctsBtn.setAlpha(canTrigger ? 1f : 0.45f);
    Button gemBtn =
        Views.button(row, "제미나이 테스트", () -> runTrigger(TriggerPlan.KIND_GEMINI));
    gemBtn.setEnabled(canTrigger);
    gemBtn.setAlpha(canTrigger ? 1f : 0.45f);
    if (!rooted) {
      Views.caption(card, "임시 루팅(su)을 허용하면 테스트할 수 있어요.");
    } else if (!googleUsable) {
      Views.caption(card, "Google 앱을 사용 설정해야 실행할 수 있어요.");
    } else {
      Views.caption(card, "화면이 켜져 있고 잠금이 해제된 상태에서 실행하세요. 결과는 '요청 전달됨'이며 실제 화면 표시는 기기에서 확인해야 해요.");
    }

    Views.divider(card);
    Views.heading(card, "빠른 설정 타일 추가");
    Views.body(
        card,
        "알림 패널을 내리고 편집(연필) → '서클 투 서치 (CTS)'와 '제미나이' 타일을 끌어다 놓으세요. 타일을 누르면 알림 패널이 접힌 뒤 실행돼요.");
    Views.caption(card, "타일은 알림 패널을 내리는 시스템 동작(startActivityAndCollapse)을 거쳐 잠금 화면에서는 해제를 먼저 요청해요.");

    Views.divider(card);
    Views.heading(card, "Breeno 로그 감시 (선택 · 기본 꺼짐)");
    Views.body(
        card,
        "su로 `logcat -b system`을 읽어 하단 바 길게 누르기(Breeno 비활성 상태)와 전원 버튼 길게 누르기를 감지하면 각각 서클 투 서치와 제미나이를 실행해요. ADB READ_LOGS 재승인도, system_server 훅도 없어요.");
    if (status != null && Commands.BREENO_ENABLED.equals(status.breenoState)) {
      Views.callout(
          card,
          Views.Tone.WARNING,
          "하단 바 감지는 Breeno가 비활성일 때만 동작해요",
          "Breeno가 활성 상태면 실패 로그가 남지 않아요. 전원 버튼 길게 누르기 감지는 Breeno 상태와 무관하게 동작합니다. [Breeno 비활성화]를 누른 뒤 감시를 켜세요.");
    } else if (status != null && status.breenoAbsent()) {
      Views.callout(
          card,
          Views.Tone.WARNING,
          "Breeno가 삭제되어 있어요",
          "하단 바 길게 누르기 감지는 불가능하고 전원 버튼 길게 누르기 감지만 동작해요.");
    }
    if (status != null && watcherRunning(status)) {
      Views.callout(
          card,
          Views.Tone.SUCCESS,
          "감시가 실행 중이에요",
          "알림의 [끄기] 또는 아래 버튼으로 한 번에 끌 수 있어요.");
    }
    String lastEvent = prefs.getString(WatcherService.KEY_LAST_EVENT, null);
    if (lastEvent != null) Views.caption(card, "감시 기록: " + lastEvent);

    LinearLayout watchRow = Views.actions(card);
    final boolean watching = watcherRunning(status);
    Button watchBtn =
        watching
            ? Views.dangerButton(watchRow, "Breeno 로그 감시 끄기", () -> onWatchToggle(true))
            : Views.primaryButton(watchRow, "Breeno 로그 감시 켜기", () -> onWatchToggle(false));
    boolean watchEnabled = !busy && !watchBusy && status != null && status.rootOk;
    watchBtn.setEnabled(watchEnabled);
    watchBtn.setAlpha(watchEnabled ? 1f : 0.45f);
    Views.caption(
        card,
        "감시는 화면이 켜져 있고 잠금이 해제됐을 때만 실행해요. 최근 앱 '모두 닫기'로 Google이 종료되면 첫 호출이 비어 보일 수 있어요.");
  }

  // ---------------------------------------------------------------- RECENTS

  private void buildRecentsCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    Views.cardHeader(card, "RECENTS", "최근 앱에서 숨기기 (기본 꺼짐)", null);

    final boolean hide = RecentAppsHider.isEnabled(this);
    Views.statusRow(card, "최근 앱 숨기기", hide, hide ? "켜짐" : "꺼짐");
    if (recentsProblem != null) {
      Views.callout(card, Views.Tone.WARNING, "최근 앱 설정을 적용하지 못했어요", recentsProblem);
    }

    LinearLayout row = Views.actions(card);
    if (hide) {
      Views.button(row, "최근 앱 숨기기 끄기", () -> onHideToggle(false));
    } else {
      Views.primaryButton(row, "최근 앱 숨기기 켜기", () -> onHideToggle(true));
    }

    Views.body(
        card,
        "최근 앱(작업 전환) 화면에서 숨겨 실수로 밀어 끄는 걸 줄여 줍니다. 일부 기기는 백그라운드 유지를 위해 배터리 최적화 제외·자동 실행 허용을 함께 권장합니다.");
    Views.caption(
        card,
        "켜면 이 화면(PadCTS)의 작업이 최근 앱 목록에서 빠지고, 끄면 다시 나타나요. 최근 앱 표시만 바꾸는 설정이며 백그라운드 종료를 막아 주지는 않아요.");
  }

  /** Applies the saved "최근 앱에서 숨기기" choice to this screen's task and records any error. */
  private void applyRecentsHide(boolean rerenderOnChange) {
    RecentAppsHider.Result result = RecentAppsHider.apply(this);
    String next = result.error;
    if (next == null && result.applied == 0 && RecentAppsHider.isEnabled(this)) {
      next = "이 화면의 작업을 찾지 못해 최근 앱 숨기기를 적용하지 못했어요.";
    }
    boolean changed = !TextUtils.equals(next, recentsProblem);
    recentsProblem = next;
    if (rerenderOnChange && changed) render();
  }

  private void onHideToggle(boolean enable) {
    if (!RecentAppsHider.setEnabled(this, enable)) {
      recentsProblem = "최근 앱 숨기기 설정을 저장하지 못했어요.";
      render();
      return;
    }
    RecentAppsHider.Result result = RecentAppsHider.apply(this, enable);
    String err = result.error;
    if (err == null && result.applied == 0) {
      err =
          enable
              ? "이 화면의 작업을 찾지 못해 최근 앱 숨기기를 적용하지 못했어요."
              : "이 화면의 작업을 찾지 못해 최근 앱 숨기기를 해제하지 못했어요.";
    }
    recentsProblem = err;
    render();
  }

  // ---------------------------------------------------------------- ICON (v0.2.1)

  private void buildIconCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    Views.cardHeader(
        card,
        "ICON",
        "앱 아이콘",
        "마음에 드는 아이콘을 누르면 런처에 바로 반영돼요.");
    LinearLayout row = new LinearLayout(this);
    row.setOrientation(LinearLayout.HORIZONTAL);
    LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
    rp.setMargins(0, Views.dp(this, 6), 0, 0);
    card.addView(row, rp);
    for (final IconChoice.Option option : IconChoice.options()) {
      final boolean selected = option.id.equals(iconChoice);
      Views.iconChoiceCell(
          row,
          iconPreviewRes(option.id),
          option.label,
          selected,
          () -> onIconChoice(option.id));
    }
    if (iconProblem != null) {
      Views.callout(card, Views.Tone.WARNING, "아이콘을 바꾸지 못했어요", iconProblem);
    } else if (iconNotice != null) {
      Views.callout(card, Views.Tone.SUCCESS, "앱 아이콘을 바꿨어요", iconNotice);
    }
    Views.caption(
        card,
        "지금은 " + IconChoice.label(iconChoice) + " 아이콘을 쓰고 있어요. 선택은 이 기기에 저장돼요.");
    Views.caption(card, IconChoice.launcherDelayNote());
  }

  /** In-app preview artwork for each icon id (drawable-nodpi/ic_icon_preview_*.png). */
  private static int iconPreviewRes(String id) {
    switch (IconChoice.normalize(id)) {
      case "indigo":
        return R.drawable.ic_icon_preview_indigo;
      case "aurora":
        return R.drawable.ic_icon_preview_aurora;
      case "titanium":
        return R.drawable.ic_icon_preview_titanium;
      case "violet":
        return R.drawable.ic_icon_preview_violet;
      default:
        return R.drawable.ic_icon_preview_amber;
    }
  }

  /**
   * Tap on an icon cell: toggles the five <activity-alias> entries through LauncherIcons with
   * DONT_KILL_APP and saves the choice. No recreate()/finish() here, so this screen's task id (used
   * by 최근 앱 숨기기), TriggerActivity, the tiles and the watcher service stay untouched.
   */
  private void onIconChoice(final String id) {
    final String chosen = IconChoice.normalize(id);
    if (chosen.equals(iconChoice) && iconProblem == null) return;
    LauncherIcons.Result result = LauncherIcons.apply(this, chosen);
    if (result.ok) {
      iconChoice = chosen;
      iconProblem = null;
      iconNotice = IconChoice.switchNotice(chosen);
    } else {
      // Re-read what the system actually has saved instead of guessing after a partial failure.
      iconChoice = LauncherIcons.selected(this);
      iconNotice = null;
      iconProblem = result.error == null ? "아이콘을 바꾸지 못했어요." : result.error;
    }
    render();
  }

  // ---------------------------------------------------------------- GUIDE

  private void buildGuideCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    Views.cardHeader(card, "GUIDE", "Shark-en 임시 루팅 3단계", null);
    Views.body(
        card,
        "1  Shark-en v2.6.1로 임시 루팅(KernelSU v3.3.1)하고, KernelSU 알림에서 PadCTS의 su 요청을 허용하세요.");
    Views.body(
        card,
        "2  SETUP에서 [Google 기본 어시스턴트로 설정]과 [화면 읽기 켜기]를 누르세요. 감시를 쓸 거면 [Breeno 비활성화]도 누릅니다(초기값은 자동 백업).");
    Views.body(
        card,
        "3  TRIGGERS에서 두 버튼을 테스트하고, 알림 패널 편집에서 '서클 투 서치 (CTS)'·'제미나이' 타일을 추가하세요.");

    Views.callout(
        card,
        Views.Tone.WARNING,
        "정직한 한계",
        "하단 제스처 바 길게 누르기·전원 버튼 하드웨어 가로채기는 Vector 훅 없이는 OS가 막아 두었으며, 빠른 설정 타일·원탭·Breeno 로그 감시로 안전하게 대체합니다.");

    Views.callout(
        card,
        Views.Tone.INFO,
        "실기기 검증 전 빌드예요",
        "OPD2515 · ColorOS 17 실기기에서 아직 확인하지 않았어요. 직접 호출(showSessionFromSession)과 로그 패턴은 JngVedere/OPD2515_CST가 OPD2515에서 관찰한 방식을 근거로 하며, 이 앱에서의 동작은 기기에서 확인이 필요해요.");

    LinearLayout more = Views.disclosure(card, "알아두면 좋은 점", "guide.notes", false);
    Views.caption(
        more,
        "• 직접 호출은 su로 app_process(helper dex)를 실행해 시스템 voiceinteraction 서비스에 showSessionFromSession을 요청해요. Xposed·Vector·Zygisk·런처 훅은 전혀 쓰지 않아요.");
    Views.caption(
        more,
        "• 직접 호출이 거부되면 CTS는 Google 핸드오프 → ASSIST → Google 검색, 제미나이는 Google 음성 검색 → ASSIST → Gemini 앱 → Google 검색 순서로 대체해요.");
    Views.caption(
        more,
        "• Lens·Search Live 딥링크는 이 ROM에서 스스로 닫혀 대체 경로에서 뺐어요(참고 앱 실기기 관찰).");
    Views.caption(
        more,
        "• 작업 파일은 /data/adb/padcts/ 에만 저장돼요: padcts.sh, trigger-helper.dex, backup.env, watch.pid.");
    Views.caption(
        more,
        "• OpdCTS 등 다른 감시 앱과 동시에 켜면 같은 동작이 두 번 실행될 수 있어요.");
    Views.caption(
        more,
        "• /system 파티션은 수정하지 않아요. 완전 재부팅하면 임시 루팅과 함께 su 기능이 모두 풀려요.");
  }

  // ---------------------------------------------------------------- actions

  private void addBusyRow(LinearLayout parent, String text) {
    LinearLayout busyRow = new LinearLayout(this);
    busyRow.setGravity(Gravity.CENTER_VERTICAL);
    busyRow.setPadding(0, Views.dp(this, 4), 0, Views.dp(this, 4));
    ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleSmall);
    pb.setIndeterminateTintList(ColorStateList.valueOf(ink(R.color.op_primary)));
    busyRow.addView(pb, new LinearLayout.LayoutParams(Views.dp(this, 24), Views.dp(this, 24)));
    TextView bt = new TextView(this);
    bt.setText(text);
    bt.setTextSize(Views.BODY);
    bt.setTypeface(Views.medium());
    bt.setTextColor(ink(R.color.op_primary));
    LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, -2);
    bp.setMargins(Views.dp(this, 10), 0, 0, 0);
    busyRow.addView(bt, bp);
    parent.addView(busyRow);
  }

  /**
   * True while the activity can still touch its views. Worker results and delayed refreshes are
   * dropped after onDestroy(): the single-thread worker is shut down there, so submitting to it
   * later (e.g. a trigger result or the 900 ms watch-start refresh arriving after the user left)
   * would throw RejectedExecutionException on the main thread.
   */
  private boolean alive() {
    return !isDestroyed() && !isFinishing();
  }

  private void postUi(Runnable r) {
    main.post(
        () -> {
          if (alive()) r.run();
        });
  }

  private void postUiDelayed(Runnable r, long delayMs) {
    main.postDelayed(
        () -> {
          if (alive()) r.run();
        },
        delayMs);
  }

  private void submitTask(Runnable r) {
    if (worker.isShutdown()) return;
    try {
      worker.submit(r);
    } catch (java.util.concurrent.RejectedExecutionException ignored) {
    }
  }

  private void onRefreshClick() {
    if (busy || statusLoading || checkingItem != null) return;
    checkResult = null;
    refreshStatus();
  }

  /**
   * True only while this app's watcher service is actually alive in this process. padcts.sh
   * reports watcher=running from watch.pid alone, which would also be true for a leftover root
   * logcat process after the app process was killed.
   */
  private boolean watcherRunning(StatusParser.Status st) {
    return st != null && st.watcherRunning && WatcherService.running;
  }

  /**
   * A watch.pid watcher counts as running in padcts.sh while our service is not running in this
   * process: that is an orphan from a killed app process. Kill it so the next start is clean.
   * The stop goes through {@link WatcherService#stopOrphanIfIdle} so it is serialized with a
   * watcher service that may be starting at the same moment and can never kill that new watcher.
   */
  private static void cleanOrphanWatcher(Context c, StatusParser.Status st) {
    if (st == null || !st.watcherRunning || WatcherService.running) return;
    boolean stopped = false;
    try {
      stopped =
          WatcherService.stopOrphanIfIdle(
              () -> {
                new CtsRepository(c).stopWatcherProcess();
              });
    } catch (Throwable ignored) {
    }
    if (!stopped) return;
    c.getSharedPreferences(TriggerRunner.PREFS, Context.MODE_PRIVATE)
        .edit()
        .putBoolean(WatcherService.KEY_WATCH_ON, false)
        .apply();
  }

  private void refreshStatus() {
    statusLoading = true;
    render();
    submitTask(
        () -> {
          CtsRepository.ReadResult rr;
          try {
            rr = new CtsRepository(MainActivity.this).readStatus();
          } catch (Throwable t) {
            final String msg = t.getMessage() == null ? t.toString() : t.getMessage();
            postUi(
                () -> {
                  statusLoading = false;
                  statusReadError = msg;
                  render();
                });
            return;
          }
          cleanOrphanWatcher(MainActivity.this, rr.status);
          final CtsRepository.ReadResult result = rr;
          postUi(
              () -> {
                status = result.status;
                statusReadError = result.error;
                statusLoading = false;
                render();
              });
        });
  }

  private void refreshStatusQuiet() {
    submitTask(
        () -> {
          final CtsRepository.ReadResult rr;
          try {
            rr = new CtsRepository(MainActivity.this).readStatus();
          } catch (Throwable t) {
            return;
          }
          cleanOrphanWatcher(MainActivity.this, rr.status);
          postUi(
              () -> {
                status = rr.status;
                statusReadError = rr.error;
                render();
              });
        });
  }

  private interface SetupAction {
    CtsRepository.ActionResult run(CtsRepository repo, StatusParser.Status st);
  }

  private void runSetup(final String busyLabel, final SetupAction action) {
    if (busy) return;
    busy = true;
    busyText = busyLabel;
    notice = null;
    problem = null;
    checkResult = null;
    render();
    submitTask(
        () -> {
          CtsRepository repo = new CtsRepository(MainActivity.this);
          String n = null, p = null;
          try {
            CtsRepository.ReadResult rr = repo.readStatus();
            if (!rr.status.rootOk) {
              p =
                  "임시 루팅(su)을 허용해야 실행할 수 있어요."
                      + (rr.error == null ? "" : " (" + rr.error + ")");
            } else {
              CtsRepository.ActionResult r = action.run(repo, rr.status);
              if (r.ok) n = r.detail;
              else p = r.detail;
            }
          } catch (Throwable t) {
            p = "실행 중 오류: " + (t.getMessage() == null ? t.toString() : t.getMessage());
          }
          CtsRepository.ReadResult after = null;
          try {
            after = repo.readStatus();
            cleanOrphanWatcher(MainActivity.this, after == null ? null : after.status);
          } catch (Throwable ignored) {
          }
          final String fn = n, fp = p;
          final StatusParser.Status stAfter = after == null ? null : after.status;
          final String errAfter = after == null ? null : after.error;
          postUi(
              () -> {
                busy = false;
                busyText = "";
                notice = fn;
                problem = fp;
                if (stAfter != null) status = stAfter;
                statusReadError = errAfter;
                render();
              });
        });
  }

  private void runTrigger(final String kind) {
    if (busy || triggering) return;
    triggering = true;
    triggeringKind = kind;
    triggerOutput = null;
    triggerHeadline = null;
    triggerSucceeded = false;
    checkResult = null;
    render();
    TriggerRunner.trigger(
        this,
        kind,
        "앱",
        outcome -> {
          if (!alive()) return;
          triggering = false;
          triggeringKind = null;
          triggerOutput = String.join("\n", outcome.log);
          // v0.2: elapsed ms + route family (빠른 호출 / 기본 호출 / 폴백) in the result callout.
          triggerHeadline = outcome.headline(kind);
          triggerSucceeded = outcome.success;
          render();
          refreshStatusQuiet();
        });
  }

  /**
   * {@code stop} comes from the button label that was on screen when the user tapped it ({@link
   * #watcherRunning}). Re-deciding stop vs start from the live flag here made a visible [끄기]
   * button start the watcher again when the service had already stopped meanwhile (the notification
   * [끄기] action, or a dead root logcat loop) while this screen still held the old status.
   */
  private void onWatchToggle(boolean stop) {
    if (watchBusy || busy || status == null) return;
    if (stop) {
      watchBusy = true;
      notice = null;
      problem = null;
      checkResult = null;
      render();
      WatcherService.stop(this);
      submitTask(
          () -> {
            // Whatever happens in the su cleanup/status read, watchBusy must be cleared again:
            // the watch button stays disabled while watchBusy is true.
            CtsRepository.ReadResult rr = null;
            String failure = null;
            try {
              CtsRepository repo = new CtsRepository(MainActivity.this);
              repo.stopWatcherProcess();
              try {
                Thread.sleep(400);
              } catch (InterruptedException ignored) {
              }
              rr = repo.readStatus();
            } catch (Throwable t) {
              failure = t.getMessage() == null ? t.toString() : t.getMessage();
            }
            final CtsRepository.ReadResult result = rr;
            final String err = failure;
            postUi(
                () -> {
                  watchBusy = false;
                  if (result != null) {
                    status = result.status;
                    statusReadError = result.error;
                  }
                  if (err != null) problem = "감시를 끄는 중 오류: " + err;
                  render();
                });
          });
      return;
    }
    // A tap-check result from the STATUS card is stale once the watch state changes.
    checkResult = null;
    // A new start attempt clears any result/error callout left by an earlier action.
    notice = null;
    problem = null;
    if (!status.rootOk) {
      problem = "임시 루팅(su)을 허용해야 감시를 켤 수 있어요.";
      render();
      return;
    }
    if (!status.googleUsable()) {
      problem = "Google 앱을 먼저 사용 설정해야 감시를 켤 수 있어요.";
      render();
      return;
    }
    if (Build.VERSION.SDK_INT >= 33
        && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED) {
      notifRequestForWatch = true;
      requestPermissions(new String[] {Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF);
      return;
    }
    startWatch();
  }

  /**
   * Tap on one STATUS row (v0.2): shows "확인 중…" on that row, re-reads the real state and leaves
   * a result callout. The notification row is a local permission read; every other row goes through
   * the same single-thread worker as the full refresh. The {@link StatusCheck#canTap} guard keeps a
   * tap from overlapping a setup/restore script, a trigger plan, a watch toggle, the first status
   * read or another row's re-check.
   */
  private void onCheckItem(final String item) {
    if (!StatusCheck.canTap(busy, watchBusy, triggering, statusLoading, checkingItem != null)) {
      return;
    }
    checkingItem = item;
    checkResult = null;
    render();
    if (StatusCheck.ITEM_NOTIF.equals(item)) {
      // Local permission read: hold "확인 중…" for one ripple frame, then request/open settings.
      postUiDelayed(this::finishNotifCheck, 180);
      return;
    }
    submitTask(
        () -> {
          StatusParser.Status stNow = null;
          String errNow = null;
          String failure = null;
          try {
            CtsRepository.ReadResult rr = new CtsRepository(MainActivity.this).readStatus();
            stNow = rr.status;
            errNow = rr.error;
            cleanOrphanWatcher(MainActivity.this, stNow);
          } catch (Throwable t) {
            failure = t.getMessage() == null ? t.toString() : t.getMessage();
          }
          final StatusParser.Status stFinal = stNow;
          final String errFinal = errNow;
          final String failFinal = failure;
          postUi(
              () -> {
                if (!item.equals(checkingItem)) return;
                if (stFinal != null) {
                  status = stFinal;
                  statusReadError = errFinal;
                } else if (failFinal != null) {
                  statusReadError = failFinal;
                }
                checkingItem = null;
                checkResult = StatusCheck.evaluate(item, status, checkEnv());
                render();
              });
        });
  }

  /**
   * Result of tapping the 알림 권한 row: if the runtime permission can still be requested, show the
   * system dialog; otherwise open this app's notification settings screen (ACTION_APP_NOTIFICATION
   * _SETTINGS, falling back to application details).
   */
  private void finishNotifCheck() {
    if (!StatusCheck.ITEM_NOTIF.equals(checkingItem)) return;
    StatusCheck.Env env = checkEnv();
    StatusCheck.Row row = StatusCheck.evaluate(StatusCheck.ITEM_NOTIF, status, env);
    if (row.fix == StatusCheck.Fix.REQUEST_NOTIFICATIONS) {
      getSharedPreferences("ui", MODE_PRIVATE).edit().putBoolean("notif.asked", true).apply();
      try {
        requestPermissions(new String[] {Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF);
        checkingItem = null;
        checkResult = row;
        render();
        return;
      } catch (RuntimeException e) {
        // Dialog unavailable: open the notification settings screen instead.
        row = StatusCheck.notificationSettingsRow(env);
      }
    }
    checkingItem = null;
    if (row.fix == StatusCheck.Fix.OPEN_NOTIFICATION_SETTINGS) {
      boolean opened = applySettingsFix(StatusCheck.Fix.OPEN_NOTIFICATION_SETTINGS);
      checkResult = opened ? row : StatusCheck.settingsOpenFailed();
    } else {
      checkResult = row;
    }
    render();
  }

  @Override
  public void onRequestPermissionsResult(
      int requestCode, String[] permissions, int[] grantResults) {
    super.onRequestPermissionsResult(requestCode, permissions, grantResults);
    if (requestCode != REQ_NOTIF) return;
    boolean granted =
        grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
    if (notifRequestForWatch) {
      notifRequestForWatch = false;
      if (!granted) {
        problem = "알림 권한이 없으면 감시 알림이 보이지 않을 수 있어요. 감시는 계속 실행할 수 있습니다.";
      }
      startWatch();
      return;
    }
    // Requested from the STATUS checklist row: show the outcome there, do not start the watch.
    checkingItem = null;
    checkResult = StatusCheck.permissionResult(granted, notificationsEnabled());
    render();
  }

  private void startWatch() {
    watchBusy = true;
    notice = null;
    render();
    try {
      WatcherService.start(this);
    } catch (Throwable t) {
      // Android 12+ can refuse a foreground-service start (e.g. the app was pushed to the
      // background in the same moment); report it instead of crashing.
      watchBusy = false;
      String msg = t.getMessage() == null ? t.toString() : t.getMessage();
      problem = "감시 서비스를 시작하지 못했어요: " + msg;
      render();
      return;
    }
    postUiDelayed(this::refreshStatusQuiet, 900);
    // The root watcher writes watch.pid only after two su round trips; if the first read at 900 ms
    // ran before that, check once more so the UI does not stay on "꺼짐 / 켜기".
    postUiDelayed(
        () -> {
          if (!watcherRunning(status)) refreshStatusQuiet();
        },
        2500);
    postUiDelayed(
        () -> {
          watchBusy = false;
          render();
        },
        1000);
  }
}
