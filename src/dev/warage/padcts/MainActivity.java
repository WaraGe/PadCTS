// SPDX-License-Identifier: GPL-3.0-only
// PadCTS — UI built on the Ember-inspired design system (Views.java), GPL-3.0-only.
package dev.warage.padcts;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationManager;
import android.content.ClipData;
import android.content.ClipboardManager;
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
  /**
   * Scroll offset to carry into the next laid-out ScrollView (recreate(), and renders that run
   * before the rebuilt ScrollView has been measured). Kept until a live ScrollView replaces it:
   * onCreate() renders, then refreshStatus() renders again before that first ScrollView is ever
   * attached, so reading scroll.getScrollY() (always 0 before layout) would drop the offset.
   */
  private int pendingScrollY;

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
  /** Item of a STATUS callout carried across recreate(); re-evaluated once the fresh status arrives. */
  private String restoredCheckItem;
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
    Languages.apply(base);
    applyOverrideConfiguration(ThemePreference.override(base));
  }

  @Override
  protected void onCreate(Bundle state) {
    super.onCreate(state);
    Languages.apply(this);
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
      triggerHeadline = state.getString("triggerHeadline");
      triggerSucceeded = state.getBoolean("triggerSucceeded", false);
      iconNotice = state.getString("iconNotice");
      iconProblem = state.getString("iconProblem");
      String checkItem = state.getString("checkResultItem");
      if (isCheckItem(checkItem)) restoredCheckItem = checkItem;
      pendingScrollY = state.getInt("scrollY", 0);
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
    out.putString("triggerHeadline", triggerHeadline);
    out.putBoolean("triggerSucceeded", triggerSucceeded);
    out.putString("iconNotice", iconNotice);
    out.putString("iconProblem", iconProblem);
    // The status reload after a recreate() takes a moment; a callout carried across the previous
    // recreate lives in restoredCheckItem (not checkResult) until it is re-evaluated. Save it too
    // so toggling the theme again in that window does not drop the callout.
    String pendingCheckItem =
        restoredCheckItem != null
            ? restoredCheckItem
            : (checkResult == null ? null : checkResult.item);
    out.putString("checkResultItem", pendingCheckItem);
    out.putInt("scrollY", currentScrollY());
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
      Toast.makeText(this, Lang.t("back_busy_toast"), Toast.LENGTH_SHORT).show();
      return;
    }
    super.onBackPressed();
  }

  @Override
  public void onConfigurationChanged(Configuration newConfig) {
    super.onConfigurationChanged(newConfig);
    String before = Lang.language();
    Languages.apply(this);
    // In auto mode a device-locale change also re-localizes the cached STATUS tap callout and the
    // standing watcher notification, not only the strings rebuilt by render().
    if (!before.equals(Lang.language())) relocalize();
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

  /** Live ScrollView offset once it is laid out, otherwise the offset still waiting to be applied. */
  private int currentScrollY() {
    if (scroll != null && scroll.getHeight() > 0) return scroll.getScrollY();
    return pendingScrollY;
  }

  private void render() {
    int oldY = currentScrollY();
    pendingScrollY = oldY;
    // A STATUS tap callout carried across recreate() (theme toggle): re-evaluate its item against
    // the fresh status in the current language/env instead of leaving the callout missing.
    if (restoredCheckItem != null && status != null) {
      checkResult = StatusCheck.evaluate(restoredCheckItem, status, checkEnv());
      restoredCheckItem = null;
    }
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
    final ScrollView target = scroll;
    if (oldY > 0) {
      // ScrollView.scrollTo() clamps to the laid-out height of the view and its child. When this
      // render() runs on an already attached screen (status refresh, quiet refresh, language/icon
      // switch), View.post() executes before the next traversal's measure/layout pass: the
      // rebuilt ScrollView is still 0px tall, so scrollTo() is clamped to 0 and the page jumps to
      // the top. Apply the offset once, right after the new ScrollView's first layout instead —
      // the listener also covers the onCreate()/recreate() path, where it fires at that first
      // traversal after layout.
      target.addOnLayoutChangeListener(
          new View.OnLayoutChangeListener() {
            @Override
            public void onLayoutChange(
                View v,
                int left,
                int top,
                int right,
                int bottom,
                int oldLeft,
                int oldTop,
                int oldRight,
                int oldBottom) {
              target.removeOnLayoutChangeListener(this);
              // A newer render may have replaced this ScrollView before it was laid out; that
              // render registers its own listener, so a stale one must not move the current one.
              if (target == scroll) target.scrollTo(0, oldY);
            }
          });
    }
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
            dark ? Lang.t("theme_to_light") : Lang.t("theme_to_dark"),
            () -> {
              // Recreating mid-trigger, mid-watch-toggle or mid-row-check destroys this instance,
              // whose worker result is then dropped (alive()): the recreated screen starts with
              // triggering/watchBusy=false and checkingItem=null, and the in-flight check is lost
              // while its su command keeps running. Block until it finishes.
              if (busy || triggering || watchBusy || checkingItem != null) return;
              ThemePreference.setDark(this, !dark);
              recreate();
            }));
    return bar;
  }

  private void buildPage(LinearLayout page) {
    Views.header(
        page,
        Lang.t("app_tagline"),
        Lang.t("app_summary"),
        this::onRefreshClick);

    buildStatusCard(page);
    buildSetupCard(page);
    buildTriggersCard(page);
    buildRecentsCard(page);
    buildIconCard(page);
    buildLanguageCard(page);
    buildGuideCard(page);

    String ver = versionLabel();
    Views.caption(
        page,
        "PadCTS" + (ver.isEmpty() ? "" : " " + ver) + Lang.t("footer_credit"));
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
    String badgeText = loading ? Lang.t("status_checking_badge") : StatusCheck.readinessBadge(status, env);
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
        Lang.t("status_title"),
        Lang.t("status_summary"));

    statusCheckRow(card, StatusCheck.ITEM_ROOT, Lang.t("item_root"), env);
    statusCheckRow(card, StatusCheck.ITEM_NOTIF, Lang.t("item_notif"), env);
    statusCheckRow(card, StatusCheck.ITEM_GOOGLE, Lang.t("item_google"), env);
    statusCheckRow(card, StatusCheck.ITEM_ASSISTANT, Lang.t("item_assistant"), env);
    statusCheckRow(card, StatusCheck.ITEM_SCREEN, Lang.t("item_screen"), env);
    statusCheckRow(card, StatusCheck.ITEM_BREENO, Lang.t("item_breeno"), env);
    statusCheckRow(card, StatusCheck.ITEM_MARKET, Lang.t("item_market"), env);
    statusCheckRow(card, StatusCheck.ITEM_WATCH, Lang.t("item_watch"), env);
    statusCheckRow(card, StatusCheck.ITEM_WARM, Lang.t("item_warm"), env);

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

    if (statusLoading) Views.caption(card, Lang.t("status_loading_caption"));

    if (status != null && !status.rootOk) {
      // Keep the Shark-en guidance visible even when the su failure has a raw detail (e.g. the
      // Java "Cannot run program \"su\"" message before Shark-en is enabled).
      String guide = StatusCheck.rootGuide();
      Views.callout(
          card,
          Views.Tone.DANGER,
          Lang.t("status_root_needed_title"),
          statusReadError == null ? guide : guide + "\n" + statusReadError);
    } else if (statusReadError != null) {
      Views.callout(card, Views.Tone.DANGER, Lang.t("status_read_failed_title"), statusReadError);
    }

    if (status != null && !status.googleDisabled.isEmpty()) {
      Views.callout(
          card,
          Views.Tone.DANGER,
          Lang.t("status_google_disabled_title"),
          Lang.f(
              "status_google_disabled_body", TextUtils.join(", ", status.googleDisabled)));
    }
    Views.caption(card, Lang.t("status_market_caption"));
    Views.caption(card, Lang.t("status_refresh_caption"));
  }

  // ---------------------------------------------------------------- STATUS checklist helpers

  /** True for one of the nine STATUS checklist item ids (guards values restored from a Bundle). */
  private static boolean isCheckItem(String item) {
    return StatusCheck.ITEM_ROOT.equals(item)
        || StatusCheck.ITEM_NOTIF.equals(item)
        || StatusCheck.ITEM_GOOGLE.equals(item)
        || StatusCheck.ITEM_ASSISTANT.equals(item)
        || StatusCheck.ITEM_SCREEN.equals(item)
        || StatusCheck.ITEM_BREENO.equals(item)
        || StatusCheck.ITEM_MARKET.equals(item)
        || StatusCheck.ITEM_WATCH.equals(item)
        || StatusCheck.ITEM_WARM.equals(item);
  }

  /** One tappable STATUS row built from the shared pure-Java rules in {@link StatusCheck}. */
  private void statusCheckRow(
      LinearLayout card, String item, String label, StatusCheck.Env env) {
    boolean checking = item.equals(checkingItem);
    StatusCheck.Row row = StatusCheck.evaluate(item, status, env);
    Boolean on = checking ? null : row.on;
    String value = checking ? Lang.t("checking") : row.pill;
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
    if (fix == StatusCheck.Fix.OPEN_NOTIFICATION_SETTINGS) return Lang.t("fix_open_notification_settings");
    if (fix == StatusCheck.Fix.OPEN_MARKET_DETAILS) return Lang.t("fix_open_market_settings");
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
        Lang.t("setup_title"),
        Lang.t("setup_summary"));
    if (busy) addBusyRow(card, busyText);
    if (notice != null) Views.callout(card, Views.Tone.SUCCESS, Lang.t("done_title"), notice);
    if (problem != null) Views.callout(card, Views.Tone.DANGER, Lang.t("problem_title"), problem);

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
            assistantIsGoogle ? Lang.t("setup_assistant_done") : Lang.t("setup_assistant_btn"),
            () ->
                runSetup(
                    Lang.t("setup_assistant_busy"), (repo, st) -> repo.applyAssistant(st)));
    assistBtn.setEnabled(!locked && googleUsable && !assistantIsGoogle);
    assistBtn.setAlpha(assistBtn.isEnabled() ? 1f : 0.45f);
    if (!googleUsable && status != null) {
      Views.caption(card, Lang.t("setup_assistant_need_google"));
    }

    // 2) screen context toggle
    LinearLayout row2 = Views.actions(card);
    boolean screenOn = status != null && status.screenContextOn();
    Button screenBtn =
        Views.button(
            row2,
            screenOn ? Lang.t("setup_screen_off_btn") : Lang.t("setup_screen_on_btn"),
            () ->
                runSetup(
                    screenOn ? Lang.t("setup_screen_off_busy") : Lang.t("setup_screen_on_busy"),
                    (repo, st) -> repo.applyScreenContext(st, !screenOn)));
    screenBtn.setEnabled(!locked);
    screenBtn.setAlpha(!locked ? 1f : 0.45f);

    // 3) Google enable (only when installed but disabled)
    if (status != null && status.googleInstalled && !status.googleEnabled) {
      LinearLayout rowG = Views.actions(card);
      Button gBtn =
          Views.primaryButton(
              rowG,
              Lang.t("setup_google_enable_btn"),
              () -> runSetup(Lang.t("setup_google_enable_busy"), CtsRepository::enableGoogle));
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
            breenoDisabled ? Lang.t("setup_breeno_enable_btn") : Lang.t("setup_breeno_disable_btn"),
            () ->
                runSetup(
                    breenoDisabled
                        ? Lang.t("setup_breeno_enable_busy")
                        : Lang.t("setup_breeno_disable_busy"),
                    (repo, st) ->
                        breenoDisabled ? repo.enableBreeno(st) : repo.disableBreeno(st)));
    breenoBtn.setEnabled(!locked && !breenoAbsent);
    breenoBtn.setAlpha(breenoBtn.isEnabled() ? 1f : 0.45f);
    if (breenoAbsent && status != null) {
      Views.caption(card, Lang.t("setup_breeno_absent_caption"));
    }

    // 5) restore
    boolean hasBackup = status != null && status.backupPresent;
    LinearLayout row4 = Views.actions(card);
    Button restoreBtn =
        Views.dangerButton(
            row4,
            Lang.t("setup_restore_btn"),
            () -> runSetup(Lang.t("setup_restore_busy"), CtsRepository::restoreStock));
    restoreBtn.setEnabled(!locked && hasBackup);
    restoreBtn.setAlpha(restoreBtn.isEnabled() ? 1f : 0.45f);
    Views.caption(
        card,
        hasBackup ? Lang.t("setup_backup_present") : Lang.t("setup_backup_absent"));
  }

  // ---------------------------------------------------------------- TRIGGERS

  private void buildTriggersCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    Views.cardHeader(
        card,
        "TRIGGERS",
        Lang.t("triggers_title"),
        Lang.t("triggers_summary"));

    boolean rooted = status != null && status.rootOk;
    boolean googleUsable = status != null && status.googleUsable();
    boolean canTrigger = !busy && !triggering && rooted && googleUsable;

    if (triggering) {
      addBusyRow(card, Lang.f("trigger_running", TriggerRunner.kindLabel(triggeringKind)));
    }
    if (triggerHeadline != null && !triggerHeadline.isEmpty()) {
      Views.callout(
          card,
          triggerSucceeded ? Views.Tone.SUCCESS : Views.Tone.WARNING,
          Lang.t(triggerSucceeded ? "trigger_result_title" : "trigger_fail_title"),
          triggerHeadline);
    }
    if (triggerOutput != null && !triggerOutput.isEmpty()) {
      Views.output(card, triggerOutput);
    }
    SharedPreferences prefs = getSharedPreferences(TriggerRunner.PREFS, Context.MODE_PRIVATE);
    String last = prefs.getString(TriggerRunner.KEY_LAST_TRIGGER, null);
    if (last != null) Views.caption(card, Lang.f("last_trigger_caption", last));

    LinearLayout row = Views.actions(card);
    Button ctsBtn =
        Views.primaryButton(row, Lang.t("test_cts_btn"), () -> runTrigger(TriggerPlan.KIND_CTS));
    ctsBtn.setEnabled(canTrigger);
    ctsBtn.setAlpha(canTrigger ? 1f : 0.45f);
    Button gemBtn =
        Views.button(row, Lang.t("test_gemini_btn"), () -> runTrigger(TriggerPlan.KIND_GEMINI));
    gemBtn.setEnabled(canTrigger);
    gemBtn.setAlpha(canTrigger ? 1f : 0.45f);
    if (!rooted) {
      Views.caption(card, Lang.t("trigger_need_root"));
    } else if (!googleUsable) {
      Views.caption(card, Lang.t("trigger_need_google"));
    } else {
      Views.caption(card, Lang.t("trigger_hint"));
    }

    Views.divider(card);
    Views.heading(card, Lang.t("tile_add_heading"));
    Views.body(card, Lang.t("tile_add_body"));
    Views.caption(card, Lang.t("tile_add_caption"));

    Views.divider(card);
    Views.heading(card, Lang.t("watch_heading"));
    Views.body(card, Lang.t("watch_body"));
    if (status != null && Commands.BREENO_ENABLED.equals(status.breenoState)) {
      Views.callout(
          card,
          Views.Tone.WARNING,
          Lang.t("watch_breeno_active_title"),
          Lang.t("watch_breeno_active_body"));
    } else if (status != null && status.breenoAbsent()) {
      Views.callout(
          card,
          Views.Tone.WARNING,
          Lang.t("watch_breeno_absent_title"),
          Lang.t("watch_breeno_absent_body"));
    }
    if (status != null && watcherRunning(status)) {
      Views.callout(
          card,
          Views.Tone.SUCCESS,
          Lang.t("watch_running_title"),
          Lang.t("watch_running_body"));
    }
    String lastEvent = WatcherService.lastEventText(this);
    if (lastEvent != null) Views.caption(card, Lang.f("watch_last_event_caption", lastEvent));

    LinearLayout watchRow = Views.actions(card);
    final boolean watching = watcherRunning(status);
    Button watchBtn =
        watching
            ? Views.dangerButton(watchRow, Lang.t("watch_stop_btn"), () -> onWatchToggle(true))
            : Views.primaryButton(watchRow, Lang.t("watch_start_btn"), () -> onWatchToggle(false));
    boolean watchEnabled = !busy && !watchBusy && status != null && status.rootOk;
    watchBtn.setEnabled(watchEnabled);
    watchBtn.setAlpha(watchEnabled ? 1f : 0.45f);
    Views.caption(card, Lang.t("watch_caption"));
  }

  // ---------------------------------------------------------------- RECENTS

  private void buildRecentsCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    Views.cardHeader(card, "RECENTS", Lang.t("recents_title"), null);

    final boolean hide = RecentAppsHider.isEnabled(this);
    Views.statusRow(
        card,
        Lang.t("recents_row_label"),
        hide,
        hide ? Lang.t("pill_on") : Lang.t("pill_off"));
    if (recentsProblem != null) {
      Views.callout(
          card, Views.Tone.WARNING, Lang.t("recents_apply_failed_title"), recentsProblem);
    }

    LinearLayout row = Views.actions(card);
    if (hide) {
      Views.button(row, Lang.t("recents_disable_btn"), () -> onHideToggle(false));
    } else {
      Views.primaryButton(row, Lang.t("recents_enable_btn"), () -> onHideToggle(true));
    }

    Views.body(card, Lang.t("recents_body"));
    Views.caption(card, Lang.t("recents_caption"));
  }

  /** Applies the saved "최근 앱에서 숨기기" choice to this screen's task and records any error. */
  private void applyRecentsHide(boolean rerenderOnChange) {
    RecentAppsHider.Result result = RecentAppsHider.apply(this);
    String next = result.error;
    if (next == null && result.applied == 0 && RecentAppsHider.isEnabled(this)) {
      next = Lang.t("recents_task_not_found_apply");
    }
    boolean changed = !TextUtils.equals(next, recentsProblem);
    recentsProblem = next;
    if (rerenderOnChange && changed) render();
  }

  private void onHideToggle(boolean enable) {
    if (!RecentAppsHider.setEnabled(this, enable)) {
      recentsProblem = Lang.t("recents_save_failed");
      render();
      return;
    }
    RecentAppsHider.Result result = RecentAppsHider.apply(this, enable);
    String err = result.error;
    if (err == null && result.applied == 0) {
      err =
          enable
              ? Lang.t("recents_task_not_found_apply")
              : Lang.t("recents_task_not_found_disable");
    }
    recentsProblem = err;
    render();
  }

  // ---------------------------------------------------------------- ICON (v0.2.1)

  private void buildIconCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    Views.cardHeader(card, "ICON", Lang.t("icon_title"), Lang.t("icon_summary"));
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
          option.label(),
          selected,
          () -> onIconChoice(option.id));
    }
    if (iconProblem != null) {
      Views.callout(card, Views.Tone.WARNING, Lang.t("icon_switch_failed_title"), iconProblem);
    } else if (iconNotice != null) {
      Views.callout(card, Views.Tone.SUCCESS, Lang.t("icon_switched_title"), iconNotice);
    }
    Views.caption(card, Lang.f("icon_current_caption", IconChoice.label(iconChoice)));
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
      iconProblem = result.error == null ? Lang.t("icon_err_switch_generic") : result.error;
    }
    render();
  }

  // ---------------------------------------------------------------- LANGUAGE (v0.2.2)

  /**
   * "LANGUAGE · language" card: Auto (device language) plus the six supported languages, each
   * shown by its own endonym. Tapping saves the choice in the shared ui preferences and applies it
   * immediately through a plain re-render (no activity recreation). Guarded while a setup script,
   * trigger plan or watch toggle is in flight, like the theme and icon switches.
   */
  private void buildLanguageCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    Views.cardHeader(card, "LANGUAGE", Lang.t("lang_title"), Lang.t("lang_summary"));
    final String saved = Languages.saved(this);
    LinearLayout autoRow = Views.actions(card);
    Views.langChoiceCell(
        autoRow,
        Lang.t("lang_auto"),
        Lang.AUTO.equals(saved),
        () -> onLanguageChoice(Lang.AUTO));
    for (int start = 0; start < Lang.SUPPORTED.size(); start += 3) {
      LinearLayout row = new LinearLayout(this);
      row.setOrientation(LinearLayout.HORIZONTAL);
      LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
      rp.setMargins(0, Views.dp(this, 12), 0, 0);
      card.addView(row, rp);
      for (int i = start; i < start + 3 && i < Lang.SUPPORTED.size(); i++) {
        final String code = Lang.SUPPORTED.get(i);
        Views.langChoiceCell(
            row, Lang.displayName(code), code.equals(saved), () -> onLanguageChoice(code));
      }
    }
    Views.caption(card, Lang.t("lang_saved_caption"));
  }

  private void onLanguageChoice(final String choice) {
    // Language switch is a plain re-render, but never while a su action/trigger/watch toggle is
    // in flight (their callbacks would be lost or shown in the old language).
    if (busy || triggering || watchBusy) return;
    final String normalized = Lang.normalizeChoice(choice);
    Languages.save(this, normalized);
    Lang.setLanguage(Lang.resolve(normalized, Languages.deviceLocale(this)));
    relocalize();
    render();
  }

  /**
   * Re-localizes state that was translated when it was produced: the STATUS tap result is a
   * pre-localized {@link StatusCheck.Row}, and the standing watcher notification (and its channel
   * name) was built in the old language. Called whenever the active language changes.
   */
  private void relocalize() {
    if (checkResult != null && checkResult.item != null) {
      checkResult = StatusCheck.evaluate(checkResult.item, status, checkEnv());
    }
    WatcherService.refreshNotification(this);
  }

  // ---------------------------------------------------------------- GUIDE

  /**
   * Detailed beginner guide (v0.2.9): overview and the Ember difference, quick links to every
   * required app (opened in the external browser — PadCTS keeps its 3 permissions and no INTERNET),
   * a 6-step guide, FAQ, the PC (ADB) one-click PowerShell/CMD commands with copy buttons, and the
   * honest limits.
   */
  private void buildGuideCard(LinearLayout page) {
    LinearLayout card = Views.card(page);
    Views.cardHeader(card, "GUIDE", Lang.t("guide_title"), Lang.t("guide_summary"));

    Views.heading(card, Lang.t("guide_glance_title"));
    Views.body(card, Lang.t("guide_glance_body"));
    Views.heading(card, Lang.t("guide_diff_title"));
    Views.body(card, Lang.t("guide_diff_body"));
    Views.callout(
        card, Views.Tone.SUCCESS, Lang.t("guide_nohook_title"), Lang.t("guide_nohook_body"));

    Views.divider(card);
    Views.heading(card, Lang.t("guide_links_title"));
    Views.body(card, Lang.t("guide_links_body"));
    java.util.List<GuideLinks.Link> links = GuideLinks.quickLinks();
    for (int i = 0; i < links.size(); i += 2) {
      LinearLayout linkRow = Views.actions(card);
      for (int j = i; j < i + 2 && j < links.size(); j++) {
        final GuideLinks.Link link = links.get(j);
        Views.button(linkRow, Lang.t(link.labelKey), () -> openGuideLink(link));
      }
    }

    Views.divider(card);
    Views.heading(card, Lang.t("guide_steps_title"));
    guideStep(card, "guide_p1_title", "guide_p1_body");
    guideStep(card, "guide_p2_title", "guide_p2_body");
    guideStep(card, "guide_p3_title", "guide_p3_body");
    guideStep(card, "guide_p4_title", "guide_p4_body");
    guideStep(card, "guide_p5_title", "guide_p5_body");
    guideStep(card, "guide_p6_title", "guide_p6_body");

    Views.divider(card);
    Views.heading(card, Lang.t("guide_faq_title"));
    for (int i = 1; i <= 8; i++) Views.caption(card, Lang.t("guide_faq_" + i));

    Views.divider(card);
    Views.heading(card, Lang.t("guide_ps_title"));
    Views.body(card, Lang.t("guide_ps_body"));
    Views.caption(card, Lang.t("guide_ps_cmd_ps"));
    Views.output(card, GuideLinks.PS_COMMAND);
    LinearLayout psCopyRow = Views.actions(card);
    Views.button(
        psCopyRow,
        Lang.t("guide_ps_copy_btn"),
        () ->
            copyWithToast(
                GuideLinks.PS_COMMAND, "guide_ps_copied_toast", "guide_ps_copy_failed"));
    Views.caption(card, Lang.t("guide_ps_cmd_cmd"));
    Views.output(card, GuideLinks.CMD_COMMAND);
    LinearLayout cmdCopyRow = Views.actions(card);
    Views.button(
        cmdCopyRow,
        Lang.t("guide_ps_copy_btn"),
        () ->
            copyWithToast(
                GuideLinks.CMD_COMMAND, "guide_ps_copied_cmd_toast", "guide_ps_copy_failed"));
    Views.caption(
        card, Lang.f("guide_ps_autolang", GuideLinks.psLangCommand(Lang.language())));
    Views.body(card, Lang.t("guide_ps_optional"));
    Views.body(card, Lang.t("guide_ps_summary"));
    Views.body(card, Lang.t("guide_ps_options"));
    Views.callout(card, Views.Tone.WARNING, null, Lang.t("guide_ps_honest"));

    Views.callout(
        card, Views.Tone.WARNING, Lang.t("guide_limit_title"), Lang.t("guide_limit_body"));

    Views.callout(
        card,
        Views.Tone.INFO,
        Lang.t("guide_preverify_title"),
        Lang.t("guide_preverify_body"));

    LinearLayout more = Views.disclosure(card, Lang.t("guide_notes_title"), "guide.notes", false);
    Views.caption(more, Lang.t("guide_notes_1"));
    Views.caption(more, Lang.t("guide_notes_2"));
    Views.caption(more, Lang.t("guide_notes_3"));
    Views.caption(more, Lang.t("guide_notes_4"));
    Views.caption(more, Lang.t("guide_notes_5"));
    Views.caption(more, Lang.t("guide_notes_6"));
  }

  /** One numbered step of the detailed guide: a bold heading followed by its explanation. */
  private void guideStep(LinearLayout card, String titleKey, String bodyKey) {
    Views.heading(card, Lang.t(titleKey));
    Views.body(card, Lang.t(bodyKey));
  }

  /**
   * Opens one quick-link URL in the external browser (Intent.ACTION_VIEW). PadCTS keeps its three
   * permissions and has no INTERNET, so nothing is downloaded inside the app. If no browser can
   * handle the URL, the address is copied to the clipboard and a toast explains it.
   */
  private void openGuideLink(final GuideLinks.Link link) {
    if (!GuideLinks.isWebUrl(link.url)) return;
    try {
      Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(link.url));
      i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      startActivity(i);
    } catch (RuntimeException e) {
      // ActivityNotFoundException (no browser) or a SecurityException on some ROMs.
      copyToClipboard(link.url);
      Toast.makeText(this, Lang.t("guide_link_unavailable_toast"), Toast.LENGTH_LONG).show();
    }
  }

  /** Copies plain text (a guide URL or the PowerShell command) to the system clipboard. */
  private boolean copyToClipboard(String text) {
    try {
      ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
      if (cm == null) return false;
      cm.setPrimaryClip(ClipData.newPlainText("PadCTS", text));
      return true;
    } catch (RuntimeException e) {
      return false;
    }
  }

  /** Copy button action: copies the text and shows the matching localized toast (or failure). */
  private void copyWithToast(String text, String toastKey, String failedKey) {
    boolean ok = copyToClipboard(text);
    Toast.makeText(this, Lang.t(ok ? toastKey : failedKey), Toast.LENGTH_SHORT).show();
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
                  Lang.t("error_need_root")
                      + (rr.error == null ? "" : " (" + rr.error + ")");
            } else {
              CtsRepository.ActionResult r = action.run(repo, rr.status);
              if (r.ok) n = r.detail;
              else p = r.detail;
            }
          } catch (Throwable t) {
            p = Lang.f("error_run_failed", t.getMessage() == null ? t.toString() : t.getMessage());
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
        Lang.t("source_app"),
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
                  if (err != null) problem = Lang.f("error_watch_stop_failed", err);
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
      problem = Lang.t("error_watch_need_root");
      render();
      return;
    }
    if (!status.googleUsable()) {
      problem = Lang.t("error_watch_need_google");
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
        problem = Lang.t("notif_missing_watch_warning");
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
      problem = Lang.f("error_watch_start_failed", msg);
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
