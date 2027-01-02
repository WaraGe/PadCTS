// SPDX-License-Identifier: GPL-3.0-only
// PadCTS — UI built on the Ember-inspired design system (Views.java), GPL-3.0-only.
package dev.warage.padcts;

import android.Manifest;
import android.app.Activity;
import android.app.Dialog;
import android.app.NotificationManager;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * PadCTS v1.2.9 — Nothing OS · Apple Settings redesign with three tabs in a floating clear
 * crystal glass capsule navigation bar (blur 0 %, translucent capsule + translucent selection
 * pill). v1.2.7 keeps the accordion (`open.*`) and "?" help (`help.*`) state, restores the
 * reading position with a section anchor (ScrollAnchor, anchorIndex/anchorOffset in the saved
 * instance state) across rotation / dark-mode recreation / row re-checks, and auto-sizes the
 * large-font status hero (HeroFit):
 * HOME (34 sp status hero + one-line summary + the single Circle to Search test CTA; status
 * details, diagnosis, triggers/watcher, background shortcuts and setup inside 1 dp divider rows +
 * collapsed accordions with "?" help), SETTINGS (theme, Liquid Glass 0–100 % transparency,
 * language, icon, recents hiding, in-app update as plain divider rows) and GUIDE (beginner guide,
 * tips, links, steps, FAQ, PC ADB one-click and honest limits).
 * No Xposed, Vector, Zygisk or launcher hooks — only temporary root (su).
 */
public final class MainActivity extends Activity {
  private static final int REQ_NOTIF = 4201;
  private static final String DIAG_PREFS = "ui";
  private static final String KEY_DIAG_TILE = "diag_tile";
  private static final String KEY_DIAG_BAR = "diag_bar";
  private static final String KEY_DIAG_LAST_MS = "diag_last_ms";

  // v1.0.0 — bottom capsule tabs.
  private static final String TAB_HOME = "home";
  private static final String TAB_SETTINGS = "settings";
  private static final String TAB_GUIDE = "guide";
  private static final String[] TABS = {TAB_HOME, TAB_SETTINGS, TAB_GUIDE};
  private static final int[] TAB_ICONS = {
    R.drawable.op_ic_home, R.drawable.op_ic_settings, R.drawable.op_ic_book
  };

  private String tab = TAB_HOME;
  private int lastRenderedTabIndex = 0;
  private boolean animateIndicator;
  private boolean scrollToTopNext;

  // v1.0.0 — in-app update (check / download / SHA-256 verify / install screen).
  private boolean updateBusy;
  private boolean updateChecking;
  private String updateBusyText = "";
  /**
   * v1.3.13: the UPDATE card's busy row text view while it is drawn — throttled download progress
   * updates its text in place instead of rebuilding the whole page. Cleared on every render.
   */
  private TextView updateBusyView;
  /**
   * v1.3.14: the solid horizontal progress bar under the UPDATE card's progress row. Determinate
   * 0..100 from UpdateProgress.percent, indeterminate while the total is unknown, GONE on cancel /
   * completion / failure. Cleared on every render like {@link #updateBusyView}.
   */
  private ProgressBar updateProgressBar;
  /**
   * v1.3.15: last TalkBack announcement bucket of the streaming progress row (10% steps with a
   * known total, 1 MB steps without one). The progress row updates its contentDescription only
   * when the bucket changes, so the polite live region reads at most ~11 times per download
   * instead of every 64 KB step.
   */
  private int updateAnnounceBucket = -1;
  /**
   * v1.3.14 audit (PayCal v0.5.8 parity): the user tapped [다운로드 취소] for this download —
   * progress/retry callbacks no longer overwrite the canceling sentence, and if the worker had
   * already produced a verified APK the installer must not open behind their back. Reset on a
   * new download and on every delivered result.
   */
  private boolean updateCancelRequested;
  private String updateNotice;
  private boolean updateNoticeError;
  // v1.1.2: the "returning from Install unknown apps settings" intent is persisted in
  // UpdateCenter preferences (UpdateCenter.waitingInstallPermission) so it survives the activity
  // being recreated while the settings screen is open.

  private final RootRunner root = new RootRunner();
  private final ExecutorService worker = Executors.newSingleThreadExecutor();
  private final Handler main = new Handler(Looper.getMainLooper());

  private FrameLayout frame;
  private ScrollView scroll;
  /**
   * v2.0.2 crash guard (#18129): true only after {@code setContentView(frame)} has installed the
   * DecorView. Window insets/system-bar calls before that threw NullPointerException inside
   * PhoneWindow.getInsetsController() on vendor ROMs (GuardWire v0.0.2 launch crash).
   */
  private boolean contentReady;
  /**
   * Scroll offset to carry into the next laid-out ScrollView (recreate(), and renders that run
   * before the rebuilt ScrollView has been measured). Kept until a live ScrollView replaces it:
   * onCreate() renders, then refreshStatus() renders again before that first ScrollView is ever
   * attached, so reading scroll.getScrollY() (always 0 before layout) would drop the offset.
   */
  private int pendingScrollY;
  /**
   * v1.2.7: section anchor (child index + offset) that survives rotation, dark-mode recreation and
   * re-renders whose line wrapping changes the pixel offset. Captured from the live page in
   * onSaveInstanceState() and at the start of render().
   */
  private ScrollAnchor.Anchor pendingAnchor;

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
  /** True between onResume and onPause (v1.2.2: gates the 1 s reconnect countdown timer). */
  private boolean resumed;

  // v0.2 — interactive STATUS checklist: which row is re-checking, the result callout of the
  // last tap, and whether a POST_NOTIFICATIONS dialog belongs to the watch-start flow.
  private String checkingItem;
  private StatusCheck.Row checkResult;
  /** Item of a STATUS callout carried across recreate(); re-evaluated once the fresh status arrives. */
  private String restoredCheckItem;
  private boolean notifRequestForWatch;
  // v1.2.5 — step-by-step diagnosis (issue #1): the two answers (tile / bottom bar) and the
  // read-only check result (last checked time + plan). Answers and time persist in "ui" prefs.
  private String diagTile = PathDiagnosis.RESULT_UNKNOWN;
  private String diagBar = PathDiagnosis.RESULT_UNKNOWN;
  private boolean diagRunning;
  private PathDiagnosis.Plan diagPlan;
  private long diagLastMs;
  // v1.2.9 (issue #1 candidate 1): read-only verdict practice — verdicts only, actual calls
  // skipped. practicePausedWatch remembers whether the watcher was paused for the session.
  private final Practice.Log practiceLog = new Practice.Log();
  private boolean practiceStarting;
  private boolean practicePausedWatch;
  private boolean practiceFinished;
  private boolean practiceTimedOut;
  private String practiceError;
  private TextView practiceRemainingView;
  private long practiceWaitDeadline;
  private static final long PRACTICE_PAUSE_WAIT_MS = 1500L;
  private static final long PRACTICE_PAUSE_POLL_MS = 60L;
  private static final long PRACTICE_TICK_MS = 1000L;
  // v1.3.0 (issue #1 step 3): practice verdict → real call comparison. One shot per practice;
  // the latest summary is saved as a compact numeric record (no raw log text).
  private static final String KEY_PRACTICE_COMPARE = "practice_compare";
  /** v1.3.5: compact history of the last few comparisons (structural Compare records only). */
  private static final String KEY_PRACTICE_COMPARE_HISTORY = "practice_compare_history";
  /** v1.3.6: status re-check timestamp and the comparison record it belongs to. */
  private static final String KEY_PRACTICE_COMPARE_STATUS_AT = "practice_compare_status_at";
  private static final String KEY_PRACTICE_COMPARE_STATUS_KEY = "practice_compare_status_key";
  private static final long PRACTICE_COMPARE_PROBE_DELAY_MS = 700L;
  private static final int UPDATE_NOTES_MAX_CHARS = AppUpdater.NOTES_SUMMARY_CHARS;
  /** v1.3.2: ui pref holding whether the long release notes on the update card are expanded. */
  private static final String KEY_UPDATE_NOTES_OPEN = "update_notes_open";
  /** v1.3.4: ui pref holding whether the pending APK's full SHA-256 is shown on the update card. */
  private static final String KEY_UPDATE_SHA_OPEN = "update_sha_open";
  /** v1.3.6 (PayCal v0.5.0 cross-patch): which release version the notes toggle belongs to. */
  private static final String KEY_UPDATE_NOTES_VERSION = "update_notes_version";
  /** v1.3.6 (PayCal v0.5.0 cross-patch): which pending APK the FULL SHA-256 toggle belongs to. */
  private static final String KEY_UPDATE_SHA_APK = "update_sha_apk";
  /** v1.3.9: ui pref holding the selected check-history filter chip (all/success/failure). */
  private static final String KEY_UPDATE_HISTORY_FILTER = "update_history_filter";
  /**
   * v1.3.19: ui pref holding the selected download-history filter chip (all/ok/http403/timeout/
   * checksum/shaasset/space). Reset to 전체 when the download history is cleared.
   */
  private static final String KEY_DOWNLOAD_HISTORY_FILTER = "download_history_filter";
  /**
   * v1.3.11: ui pref holding the check-history collapse state (accordion space — inside the
   * AccordionPrefs whitelist as {@code update_history}, so orphan cleanup keeps it).
   */
  private static final String KEY_UPDATE_HISTORY_OPEN = "open.update_history";
  /**
   * v1.3.18 (PadGuard v0.3.9 parity): ui pref holding whether the compressed record area (check +
   * download history, both 3+ records) is expanded. Plain key (not open.*) like the notes/SHA
   * toggles, so the accordion orphan cleanup never touches it.
   */
  private static final String KEY_UPDATE_RECORDS_OPEN = "update_records_open";
  /**
   * v1.3.22: ui pref holding whether the download-history block (folded to its newest 5 rows once
   * more than 5 match in the 10-record window) is expanded. Plain key like the notes/SHA toggles,
   * so the accordion orphan cleanup never touches it.
   */
  private static final String KEY_DOWNLOAD_HISTORY_OPEN = "update_dl_history_open";
  /**
   * v1.3.24 (PadGuard v0.3.14 parity): which one-shot [되돌리기] confirmation is on screen —
   * "check", "download" or "" — saved with the instance state so a recreated screen (theme /
   * language recreate(), system recreation) shows the same confirmation again while the stash
   * still applies. Any dismissal clears it through {@link #dialogDismissHook}.
   */
  private String undoDialogKind = "";
  /** v1.3.24: one-shot hook run when the dialog being shown now closes for any reason. */
  private Runnable dialogDismissHook;
  /**
   * v1.3.25 (SmoothOS v0.6.4 parity): view tag of the filter chip to focus after the next page
   * rebuild ("check-chip:<filter>" / "dl-chip:<filter>") — a chip tap or [기록 요약] shortcut
   * rebuilds the card and TalkBack focus follows the rebuilt chip (전체 when a class chip was
   * cleared back to 전체).
   */
  private String pendingChipFocusTag = "";
  /** v1.3.5: view tag of the HOME SETUP accordion panel (scroll target of the compare shortcut). */
  private static final String PANEL_TAG_SETUP = "home.setup";
  private Practice.Compare practiceCompare;
  /** v1.3.5: recent comparisons, newest first (bounded by Practice.HISTORY_MAX). */
  private List<Practice.Compare> practiceCompareHistory = new java.util.ArrayList<>();
  /** v1.3.6: index of the expanded recent-comparison row (-1 = all collapsed). */
  private int practiceHistoryExpanded = -1;
  /** v1.3.6: when the status re-check ran for the current comparison (0 = not yet). */
  private long practiceCompareStatusAtMs;
  /** v1.3.6: true while an explicit [상태 다시 확인] read is in flight. */
  private boolean compareStatusRecheckPending;
  private boolean practiceCompareUsed;
  private boolean practiceCompareRunning;
  /** v1.3.5: panel tag to scroll to right after the next layout (one-shot, null when unused). */
  private String scrollToPanelTagNext;
  // v1.3.0 numeric audit: uncommitted text typed into the two transparency fields (dock / card).
  // null = show the saved value; a draft (blank or rejected) is restored on rebuild so onPause,
  // recreation and a language switch keep the text and its inline range error without applying it.
  private GlassOpacity.Draft glassDraftDock;
  private GlassOpacity.Draft glassDraftCard;
  /**
   * v1.3.1 audit: true while {@link #renderPage()} tears down and rebuilds the page. Removing a
   * focused transparency field fires its focus listener while the view is still attached, so
   * the listener must not mistake that clearFocus() for a user commit (it used to reset a
   * blank mid-edit field to the applied number and drop the blank draft on every re-render).
   */
  private boolean rebuildingPage;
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
    // v1.3.9: drop accordion state left over from removed sections (open.*/help.* whitelist) and
    // wrong-typed values under a real key — lang, theme, update and other prefs are untouched.
    cleanOrphanAccordionPrefs();
    // v1.3.23 (PadFont v1.3.19 · PadGuard v0.3.12 parity): a damaged / unknown / over-long stored
    // filter value (update_history_filter · download_history_filter) is removed once at start-up.
    cleanUpdateFilterPrefs();
    frame = new FrameLayout(this);
    // v1.2.1: soft ambient gradient + orbs behind the clear glass (light: sky/lavender/silver).
    frame.setBackground(new AmbientBackground(this));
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
    contentReady = true;
    // v2.0.2 crash guard: edge-to-edge after setContentView (DecorView exists), every platform
    // call guarded so a vendor ROM window quirk can never stop the app from opening.
    if (Build.VERSION.SDK_INT >= 30) {
      try {
        getWindow().setDecorFitsSystemWindows(false);
      } catch (Throwable ignored) {
      }
    }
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
      if (state.containsKey("anchorIndex")) {
        pendingAnchor =
            new ScrollAnchor.Anchor(
                state.getInt("anchorIndex", 0), state.getInt("anchorOffset", 0));
      }
      tab = normalizeTab(state.getString("tab"));
      lastRenderedTabIndex = tabIndex(tab);
      updateNotice = state.getString("updateNotice");
      updateNoticeError = state.getBoolean("updateNoticeError", false);
      // v1.3.24 (PadGuard v0.3.14 parity): remember which [되돌리기] confirmation was showing so
      // the recreated screen can show it again (only "check" / "download" are accepted).
      String undoKind = state.getString("undoDialog", "");
      undoDialogKind = "check".equals(undoKind) || "download".equals(undoKind) ? undoKind : "";
      // v2.0.0 audit: a background notification-permission request is answered on the recreated
      // instance (rotation / theme / low memory while the system dialog is up); without the
      // remembered source the grant fell into the STATUS-row branch and the watch never started.
      notifRequestForWatch = state.getBoolean("notifRequestForWatch", false);
      // v1.3.0 numeric audit: pending (blank or rejected) transparency entries follow recreation.
      if (state.containsKey("glassDraftDock")) glassDraftDock = glassDraftFor(state.getString("glassDraftDock"));
      if (state.containsKey("glassDraftCard")) glassDraftCard = glassDraftFor(state.getString("glassDraftCard"));
    }
    // v0.2.1: load the saved icon choice and repair drifted alias states (fresh install: no-op).
    iconChoice = LauncherIcons.selected(this);
    LauncherIcons.sync(this);
    // v1.2.5: restore the diagnosis answers + last read-only check time.
    // v1.3.8 audit: every diag pref read is type-safe (getAll() + instanceof, guarded snapshot) —
    // a wrong-typed or damaged value can no longer throw ClassCastException during onCreate.
    SharedPreferences diagPrefs = getSharedPreferences(DIAG_PREFS, MODE_PRIVATE);
    diagTile = PathDiagnosis.normalizeResult(safeStringPref(diagPrefs, KEY_DIAG_TILE));
    diagBar = PathDiagnosis.normalizeResult(safeStringPref(diagPrefs, KEY_DIAG_BAR));
    diagLastMs = safeLongPref(diagPrefs, KEY_DIAG_LAST_MS, 0L);
    // v1.3.0: the latest practice → real call comparison summary (one only, numeric record).
    practiceCompare = Practice.Compare.decode(safeStringPref(diagPrefs, KEY_PRACTICE_COMPARE));
    // v1.3.6: restore the status re-check line only when it was recorded for this exact record.
    if (practiceCompare != null) {
      long statusAt = safeLongPref(diagPrefs, KEY_PRACTICE_COMPARE_STATUS_AT, 0L);
      String statusKey = safeStringPref(diagPrefs, KEY_PRACTICE_COMPARE_STATUS_KEY);
      if (statusAt > 0L && practiceCompare.encode().equals(statusKey)) {
        practiceCompareStatusAtMs = statusAt;
      }
    }
    // v1.3.5: the compact history of recent comparisons (structural records only).
    practiceCompareHistory =
        Practice.decodeHistory(safeStringPref(diagPrefs, KEY_PRACTICE_COMPARE_HISTORY));
    // v1.1.5: a download that was running when this screen was recreated (system recreation,
    // "don't keep activities" while the user waited in another app, low memory) is still running
    // in this process. Take its completion callback over so the finished pending APK appears on
    // this screen right away, and show the honest "downloading…" busy row meanwhile.
    if (UpdateCenter.isDownloadInFlight()) {
      updateBusy = true;
      updateBusyText = Lang.t("update_downloading");
      // v1.3.14: a [다운로드 취소] tapped before the recreation stays in effect on the new screen.
      updateCancelRequested = UpdateCenter.isDownloadCancelling();
      UpdateCenter.adoptDownload(downloadCallback());
    } else if (UpdateCenter.isCheckInFlight()) {
      // v1.1.6: a manual/auto release check was running when this screen was recreated. Keep
      // the busy state and the guard, and take the result over so the dialog or error is shown
      // here instead of on the destroyed activity.
      updateChecking = true;
      updateBusy = true;
      updateBusyText = Lang.t("update_checking");
      UpdateCenter.adoptCheck(this::handleAdoptedCheckResult);
    }
    applyRecentsHide(false);
    render();
    refreshStatus();
    // v1.3.24 (PadGuard v0.3.14 parity): a recreated screen shows the one-shot [되돌리기] confirmation
    // again while its stash still applies (no new record filled the history in between).
    restoreUndoDialogAfterRecreate();
    maybeAutoUpdateCheck();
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
    ScrollAnchor.Anchor anchorNow = liveAnchor();
    if (anchorNow == null) anchorNow = pendingAnchor;
    if (anchorNow != null) {
      out.putInt("anchorIndex", anchorNow.index);
      out.putInt("anchorOffset", anchorNow.offset);
    }
    out.putString("tab", tab);
    out.putString("updateNotice", updateNotice);
    out.putBoolean("updateNoticeError", updateNoticeError);
    // v1.3.24 (PadGuard v0.3.14 parity): remember which [되돌리기] confirmation is showing.
    out.putString("undoDialog", undoDialogKind);
    // v2.0.0 audit: remember that the pending POST_NOTIFICATIONS dialog belongs to the watch
    // toggle so the recreated screen still starts the watcher when the permission is granted.
    out.putBoolean("notifRequestForWatch", notifRequestForWatch);
    // v1.3.0 numeric audit: carry an uncommitted transparency entry across recreation.
    out.putString("glassDraftDock", glassDraftDock == null ? null : glassDraftDock.text);
    out.putString("glassDraftCard", glassDraftCard == null ? null : glassDraftCard.text);
  }

  @Override
  protected void onResume() {
    super.onResume();
    resumed = true;
    registerWatchState();
    if (!WatcherService.running && WatcherService.isWanted(this)) {
      try { WatcherService.start(this); }
      catch (RuntimeException e) { problem = Lang.f("error_watch_start_failed", e.toString()); }
    }
    applyRecentsHide(true);
    // v1.1.2: checked before the first-resume guard too. The permission round trip (Settings →
    // back) can recreate this activity; the waiting flag is persisted, so the install screen
    // still continues on the recreated instance instead of silently stopping at the card.
    if (UpdateCenter.waitingInstallPermission(this)
        && UpdateCenter.canInstall(this)
        && !UpdateCenter.pendingApk(this).isEmpty()) {
      UpdateCenter.setWaitingInstallPermission(this, false);
      launchPendingInstall();
    }
    // v1.2.2: the reconnect countdown only runs while this screen is visible. On the first resume
    // the page was already rendered in onCreate (while resumed was false), so (re)start it here.
    scheduleReconnectTickIfNeeded();
    // v1.3.1: a comparison that finished while this screen was away or being recreated is
    // picked up from the saved record (it is written off the main thread), unless one is in flight.
    if (!practiceCompareRunning) {
      Practice.Compare saved =
          Practice.Compare.decode(
              safeStringPref(getSharedPreferences(DIAG_PREFS, MODE_PRIVATE), KEY_PRACTICE_COMPARE));
      if (saved != null
          && (practiceCompare == null || !saved.encode().equals(practiceCompare.encode()))) {
        practiceCompare = saved;
        // v1.3.6: a different comparison means its status re-check line and expanded history
        // row from the previous record no longer apply.
        practiceCompareStatusAtMs = 0L;
        compareStatusRecheckPending = false;
        practiceHistoryExpanded = -1;
        practiceCompareHistory =
            Practice.decodeHistory(
                safeStringPref(
                    getSharedPreferences(DIAG_PREFS, MODE_PRIVATE), KEY_PRACTICE_COMPARE_HISTORY));
        render();
      }
    }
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
  protected void onPause() {
    super.onPause();
    // v1.2.2: no UI timer runs while the screen is not visible (battery). The countdown restarts
    // from onResume's scheduleReconnectTickIfNeeded / the next render if the watcher is still
    // waiting to reconnect.
    resumed = false;
    main.removeCallbacks(reconnectTick);
    // v1.2.9: leaving the screen ends a verdict practice session and resumes the paused watcher.
    if (practiceStarting || PracticeSession.isRunning()) endPractice(false);
    if (!watchStateRegistered) return;
    watchStateRegistered = false;
    try {
      unregisterReceiver(watchState);
    } catch (RuntimeException ignored) {
    }
  }

  /**
   * WatcherService broadcasts every state change (starting / running / reconnecting) so an open
   * screen shows the honest state right away instead of waiting for a manual refresh.
   */
  private void registerWatchState() {
    if (watchStateRegistered) return;
    try {
      android.content.IntentFilter filter =
          new android.content.IntentFilter(WatcherService.ACTION_STATE_CHANGED);
      if (Build.VERSION.SDK_INT >= 33) registerReceiver(watchState, filter, Context.RECEIVER_NOT_EXPORTED);
      else registerReceiver(watchState, filter);
      watchStateRegistered = true;
    } catch (RuntimeException ignored) {
    }
  }

  private boolean watchStateRegistered;

  // v1.1.3 — live countdown of the watcher's pending reconnect (TRIGGERS callout body).
  private static final long RECONNECT_TICK_MS = 1000L;
  private TextView reconnectBody;

  private String reconnectCalloutText() {
    String reason = WatcherService.reasonText(this);
    if (reason.isEmpty()) reason = Lang.t("watch_reason_unknown");
    return Lang.f(
        "watch_reconnecting_body",
        WatcherService.attemptCount(),
        WatcherService.nextRetryInSeconds(),
        reason);
  }

  private final Runnable reconnectTick =
      new Runnable() {
        @Override
        public void run() {
          TextView body = reconnectBody;
          // v1.2.2: only tick while this screen is visible (onResume…onPause), the callout is
          // attached and the watcher is really waiting to reconnect. Nothing is rescheduled when
          // any of those is false, so an idle/backgrounded screen does zero timer work.
          if (body == null || !alive() || !resumed) return;
          if (!WatcherService.reconnecting()) {
            reconnectBody = null;
            return;
          }
          String text = reconnectCalloutText();
          // Only touch the TextView when the countdown text actually changed (avoids a redundant
          // layout/draw pass when the same second is rendered twice).
          if (!text.contentEquals(body.getText())) body.setText(text);
          main.postDelayed(this, RECONNECT_TICK_MS);
        }
      };

  /**
   * Posts the 1 s reconnect countdown tick only when it is actually needed (v1.2.2): the screen
   * is resumed, the reconnect callout is on screen and the watcher is in its reconnect wait.
   */
  private void scheduleReconnectTickIfNeeded() {
    main.removeCallbacks(reconnectTick);
    if (!resumed || reconnectBody == null || !WatcherService.reconnecting()) return;
    main.postDelayed(reconnectTick, RECONNECT_TICK_MS);
  }

  private final android.content.BroadcastReceiver watchState =
      new android.content.BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
          if (status != null && !busy && !triggering && !watchBusy) render();
        }
      };

  @Override
  protected void onDestroy() {
    super.onDestroy();
    reconnectBody = null;
    practiceRemainingView = null;
    main.removeCallbacks(reconnectTick);
    main.removeCallbacks(practiceTick);
    main.removeCallbacks(startPracticeWhenWatcherStopped);
    if (PracticeSession.isRunning()) {
      PracticeSession.stop();
      resumeWatcherAfterPractice();
    }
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

  /**
   * v2.0.2 crash guard (#18129): applies the system-bar icon contrast only AFTER
   * {@code setContentView()} has created the DecorView, always through
   * {@code window.getDecorView() → decor.post(...)} with null and try/catch guards. Calling
   * {@code window.getInsetsController()} before setContentView() threw a NullPointerException
   * inside PhoneWindow (GuardWire v0.0.2 launch crash on the vendor ROM).
   */
  private void styleSystemBars() {
    if (!contentReady) return;
    try {
      Window w = getWindow();
      if (w == null) return;
      final View decor = w.getDecorView();
      if (decor == null) return;
      final boolean dark = ThemePreference.dark(this);
      decor.post(() -> applySystemBars(decor, dark));
    } catch (Throwable ignored) {
      // A window/insets quirk on a vendor ROM must never crash the screen.
    }
  }

  /** Applies light/dark system-bar appearance on the posted DecorView (all calls guarded). */
  private void applySystemBars(View decor, boolean dark) {
    if (decor == null) return;
    try {
      if (isFinishing() || isDestroyed()) return;
      boolean applied = false;
      if (Build.VERSION.SDK_INT >= 30) {
        WindowInsetsController c = decor.getWindowInsetsController();
        if (c != null) {
          int mask =
              WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                  | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
          c.setSystemBarsAppearance(dark ? 0 : mask, mask);
          applied = true;
        }
      }
      if (!applied) {
        if (Build.VERSION.SDK_INT < 30) {
          try {
            Window w = getWindow();
            if (w != null) {
              w.setStatusBarColor(ink(R.color.op_background));
              w.setNavigationBarColor(ink(R.color.op_background));
            }
          } catch (Throwable ignored) {
          }
        }
        int flags =
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        int cur = decor.getSystemUiVisibility();
        decor.setSystemUiVisibility(dark ? (cur & ~flags) : (cur | flags));
      }
    } catch (Throwable ignored) {
      // Never let a system-bar problem stop rendering.
    }
  }

  /** Live ScrollView offset once it is laid out, otherwise the offset still waiting to be applied. */
  private int currentScrollY() {
    if (scroll != null && scroll.getHeight() > 0) return scroll.getScrollY();
    return pendingScrollY;
  }

  /**
   * v1.2.7: anchor of the top visible section in the currently laid-out page (null before the
   * first layout). Used instead of a raw pixel offset so a re-render keeps the same section in
   * view when the page width or a row's height changes.
   */
  private ScrollAnchor.Anchor liveAnchor() {
    if (scroll == null || scroll.getHeight() <= 0 || scroll.getChildCount() == 0) return null;
    View child = scroll.getChildAt(0);
    if (!(child instanceof ViewGroup)) return null;
    ViewGroup page = (ViewGroup) child;
    int n = page.getChildCount();
    if (n == 0) return null;
    int[] tops = new int[n];
    int[] bottoms = new int[n];
    for (int i = 0; i < n; i++) {
      View v = page.getChildAt(i);
      tops[i] = v.getTop();
      bottoms[i] = v.getBottom();
    }
    return ScrollAnchor.capture(tops, bottoms, scroll.getScrollY());
  }

  private void render() {
    rebuildingPage = true;
    try {
      renderPage();
    } finally {
      rebuildingPage = false;
    }
  }

  /** Builds the whole page from scratch; called only through {@link #render()}. */
  private void renderPage() {
    boolean toTop = scrollToTopNext;
    int oldY = toTop ? 0 : currentScrollY();
    ScrollAnchor.Anchor oldAnchor = toTop ? null : liveAnchor();
    if (oldAnchor == null && !toTop) oldAnchor = pendingAnchor;
    pendingAnchor = oldAnchor;
    scrollToTopNext = false;
    pendingScrollY = oldY;
    // A STATUS tap callout carried across recreate() (theme toggle): re-evaluate its item against
    // the fresh status in the current language/env instead of leaving the callout missing.
    if (restoredCheckItem != null && status != null) {
      checkResult = StatusCheck.evaluate(restoredCheckItem, status, checkEnv());
      restoredCheckItem = null;
    }
    styleSystemBars();
    // v1.1.1: in automatic theme mode a system dark-mode switch arrives via onConfigurationChanged
    // (no recreate), so every surface re-reads its palette here — ambient background, cards, dock
    // and glass. v1.2.1: the frame paints a fresh AmbientBackground for the current theme.
    frame.setBackground(new AmbientBackground(this));
    frame.removeAllViews();
    // The page is rebuilt from scratch: any previous callout view (and its countdown) is gone.
    reconnectBody = null;
    updateBusyView = null;
    updateProgressBar = null;
    updateAnnounceBucket = -1;
    main.removeCallbacks(reconnectTick);

    LinearLayout shell = new LinearLayout(this);
    shell.setOrientation(LinearLayout.VERTICAL);
    shell.addView(topBar());

    LinearLayout page = Views.page(this);
    buildPage(page);

    scroll = (ScrollView) Views.scroll(page);
    // Transparent page so the ambient gradient shows through clear cards and behind the dock.
    scroll.setBackgroundColor(Color.TRANSPARENT);
    shell.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
    frame.addView(shell, new FrameLayout.LayoutParams(-1, -1));

    // v1.2.5: floating flat Liquid Glass tab bar (native LiquidGlassTabBar: drag-to-select,
    // magnify-on-grab, spring snap, outer radius 28 dp − 4 dp padding = 24 dp inner pill).
    // v2.0.2: compact centred floating dock (default 320 dp, GuardWire parity; was 520 dp).
    int navWidth =
        TabBarMath.dockWidthPx(
            getResources().getDisplayMetrics().widthPixels,
            getResources().getDisplayMetrics().density);
    FrameLayout.LayoutParams navLp =
        new FrameLayout.LayoutParams(navWidth, Views.dp(this, Views.NAV_BAR_HEIGHT_DP));
    navLp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
    // Bottom margin 16 dp + the window's navigation-bar inset (frame padding above) = the
    // floating gap from the gesture bar.
    navLp.bottomMargin = Views.dp(this, Views.NAV_BAR_MARGIN_DP);
    frame.addView(GlassDock.wrap(scroll, bottomNav(), 4), navLp);
    lastRenderedTabIndex = tabIndex(tab);
    animateIndicator = false;
    // v1.3.25 (SmoothOS v0.6.4 parity): move TalkBack focus to the rebuilt filter chip the user
    // just chose (or back to 전체 when a class chip was cleared) and bring it on screen.
    final String chipFocusTag = pendingChipFocusTag;
    pendingChipFocusTag = "";
    if (!chipFocusTag.isEmpty()) {
      final ScrollView chipHost = scroll;
      chipHost.post(
          () -> {
            if (chipHost != scroll) return;
            View chip = chipHost.findViewWithTag(chipFocusTag);
            if (chip != null) focusChipView(chip);
          });
    }

    final ScrollView target = scroll;
    final ScrollAnchor.Anchor anchor = oldAnchor;
    final String jumpTag = scrollToPanelTagNext;
    scrollToPanelTagNext = null;
    if (jumpTag != null) {
      // v1.3.5: a compare shortcut asked to land on a panel (SETUP call settings). Scroll to its
      // top right after the rebuilt ScrollView's first layout, where the child tops are known.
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
              if (target != scroll) return;
              View pageView = target.getChildAt(0);
              if (!(pageView instanceof ViewGroup)) return;
              ViewGroup pageGroup = (ViewGroup) pageView;
              for (int i = 0; i < pageGroup.getChildCount(); i++) {
                View child = pageGroup.getChildAt(i);
                if (child != null && jumpTag.equals(child.getTag())) {
                  target.scrollTo(0, Math.max(0, child.getTop()));
                  return;
                }
              }
            }
          });
    } else if (anchor != null || oldY > 0) {
      // ScrollView.scrollTo() clamps to the laid-out height of the view and its child. When this
      // render() runs on an already attached screen (status refresh, quiet refresh, language/icon
      // switch), View.post() executes before the next traversal's measure/layout pass: the
      // rebuilt ScrollView is still 0px tall, so scrollTo() is clamped to 0 and the page jumps to
      // the top. Apply the offset once, right after the new ScrollView's first layout instead —
      // the listener also covers the onCreate()/recreate() path, where it fires at that first
      // traversal after layout.
      // v1.2.7: prefer the section anchor (child index + offset) over the raw pixel offset so a
      // rotation (different line wrapping) or a re-checked row whose height changed keeps the
      // same section at the top; fall back to oldY when there is no anchor.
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
              if (target != scroll) return;
              int y = oldY;
              View pageView = target.getChildAt(0);
              if (anchor != null && pageView instanceof ViewGroup) {
                ViewGroup pageGroup = (ViewGroup) pageView;
                if (pageGroup.getChildCount() > 0) {
                  int idx = Math.min(anchor.index, pageGroup.getChildCount() - 1);
                  y =
                      ScrollAnchor.restore(
                          anchor,
                          pageGroup.getChildAt(idx).getTop(),
                          pageGroup.getHeight(),
                          target.getHeight());
                }
              }
              target.scrollTo(0, y);
            }
          });
    }
  }

  private View topBar() {
    // v1.2.8 landscape/wide audit: the page is width-capped (960 dp) and centred, so the top bar
    // uses the same clamped, centred container to keep the single left alignment axis.
    FrameLayout wrap = new FrameLayout(this);
    LinearLayout bar = Views.clamped(this);
    bar.setGravity(Gravity.CENTER_VERTICAL);
    // Left alignment axis: the brand starts on the same 16/24 dp axis as the page header.
    int side = Views.dp(this, Views.wide(this) ? Views.SPACE_SECTION_DP : Views.SPACE_BLOCK_DP);
    bar.setPadding(side, Views.dp(this, Views.SPACE_TIGHT_DP), Views.dp(this, Views.SPACE_TIGHT_DP), 0);
    ImageView logo = new ImageView(this);
    // v1.1.1: the in-app logo follows the chosen launcher icon (same artwork as the alias).
    logo.setImageResource(logoRes(iconChoice));
    logo.setContentDescription("PadCTS");
    // v1.2.7: decorative — the brand TextView beside it already reads "PadCTS" to TalkBack.
    logo.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    LinearLayout.LayoutParams lp =
        new LinearLayout.LayoutParams(Views.dp(this, 28), Views.dp(this, 28));
    lp.setMargins(0, 0, Views.dp(this, Views.SPACE_TIGHT_DP), 0);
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
              // v1.1.5: also never recreate while an in-app update check/download is in flight.
              if (busy || triggering || watchBusy || checkingItem != null
                  || updateBusy || updateChecking) return;
              ThemePreference.setDark(this, !dark);
              recreate();
            }));
    wrap.addView(bar, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER_HORIZONTAL));
    return wrap;
  }

  // ---------------------------------------------------------------- tabs (v1.0.0)

  /** In-app top-bar logo for the chosen icon id: the same round launcher artwork as its alias. */
  private static int logoRes(String id) {
    switch (IconChoice.normalize(id)) {
      case "indigo":
        return R.mipmap.ic_launcher_indigo_round;
      case "aurora":
        return R.mipmap.ic_launcher_aurora_round;
      case "titanium":
        return R.mipmap.ic_launcher_titanium_round;
      case "violet":
        return R.mipmap.ic_launcher_violet_round;
      default:
        return R.mipmap.ic_launcher_round;
    }
  }

  private static String normalizeTab(String value) {
    return TAB_SETTINGS.equals(value) || TAB_GUIDE.equals(value) ? value : TAB_HOME;
  }

  private static int tabIndex(String value) {
    for (int i = 0; i < TABS.length; i++) {
      if (TABS[i].equals(value)) return i;
    }
    return 0;
  }

  /** Switches tab without recreating the activity; the capsule indicator glides over 200ms. */
  private void selectTab(String next) {
    String target = normalizeTab(next);
    if (target.equals(tab)) return;
    tab = target;
    scrollToTopNext = true;
    animateIndicator = true;
    render();
  }

  /**
   * Floating Liquid Glass tab bar (v1.2.5): native {@link LiquidGlassTabBar} — drag-to-select,
   * magnify-on-grab, spring snap, flat low-alpha glass + 1 dp hairline, 28/24 dp concentric radii.
   */
  private View bottomNav() {
    final int current = tabIndex(tab);
    String[] labels = new String[TABS.length];
    for (int i = 0; i < TABS.length; i++) labels[i] = Lang.t("tab_" + TABS[i]);
    return new LiquidGlassTabBar(
        this,
        TABS,
        TAB_ICONS,
        labels,
        lastRenderedTabIndex,
        current,
        animateIndicator,
        index -> selectTab(TABS[index]));
  }

  private void buildPage(LinearLayout page) {
    if (TAB_SETTINGS.equals(tab)) {
      buildSettingsPage(page);
      return;
    }
    if (TAB_GUIDE.equals(tab)) {
      buildGuidePage(page);
      return;
    }
    buildHomePage(page);
  }

  /**
   * HOME tab (v1.2.6 Nothing OS · Apple Settings redesign): a pure-background status hero
   * (34 sp bold headline + one-line summary) and ONE core one-tap action (Circle to Search test).
   * Status details, diagnosis, triggers/watcher, background shortcuts and setup actions sit inside
   * 1 dp divider rows + collapsed accordions ("자세히 보기") / "?" help — every feature is kept.
   */
  private void buildHomePage(LinearLayout page) {
    StatusCheck.Env env = checkEnv();
    Views.hero(
        page, StatusCheck.heroTitle(status, env), StatusCheck.heroSummary(status, env), this::onRefreshClick);

    boolean rooted = status != null && status.rootOk;
    boolean googleUsable = status != null && status.googleUsable();
    boolean canTrigger =
        !busy && !triggering && !practiceCompareRunning && rooted && googleUsable;

    LinearLayout ctaBlock = new LinearLayout(this);
    ctaBlock.setOrientation(LinearLayout.VERTICAL);
    page.addView(ctaBlock, new LinearLayout.LayoutParams(-1, -2));
    Button cta =
        Views.ctaButton(
            ctaBlock, Lang.t("test_cts_btn"), () -> runTrigger(TriggerPlan.KIND_CTS));
    cta.setEnabled(canTrigger);
    cta.setAlpha(canTrigger ? 1f : 0.45f);
    if (!rooted) {
      Views.caption(ctaBlock, Lang.t("trigger_need_root"));
    } else if (!googleUsable) {
      Views.caption(ctaBlock, Lang.t("trigger_need_google"));
    }
    // Live trigger feedback stays right under the hero CTA.
    if (triggering) {
      addBusyRow(ctaBlock, Lang.f("trigger_running", TriggerRunner.kindLabel(triggeringKind)));
    }
    if (triggerHeadline != null && !triggerHeadline.isEmpty()) {
      Views.callout(
          ctaBlock,
          triggerSucceeded ? Views.Tone.SUCCESS : Views.Tone.WARNING,
          Lang.t(triggerSucceeded ? "trigger_result_title" : "trigger_fail_title"),
          triggerHeadline);
      // v1.2.8 (issue #1 review): a successful dispatch is a call request, not proof that the
      // search UI actually appeared — say so right under the result.
      if (triggerSucceeded) Views.caption(ctaBlock, Lang.t("trigger_result_note"));
    }
    if (triggerOutput != null && !triggerOutput.isEmpty()) {
      Views.output(ctaBlock, triggerOutput);
    }

    Views.divider(page);

    LinearLayout statusPanel =
        Views.sectionAccordion(
            page, "home.status", Lang.t("status_details_row"), Lang.t("status_summary"), false);
    buildStatusCard(statusPanel);
    Views.rowDivider(page);

    LinearLayout diagPanel =
        Views.sectionAccordion(
            page, "home.diag", Lang.t("diag_title"), Lang.t("diag_summary"), false);
    buildDiagnosisCard(diagPanel);
    Views.rowDivider(page);

    LinearLayout triggersPanel =
        Views.sectionAccordion(
            page, "home.triggers", Lang.t("triggers_title"), Lang.t("triggers_summary"), false);
    buildTriggersCard(triggersPanel);
    Views.rowDivider(page);

    LinearLayout bgPanel =
        Views.sectionAccordion(
            page, "home.bg", Lang.t("bg_title"), Lang.t("bg_summary"), false);
    buildBackgroundCard(bgPanel);
    Views.rowDivider(page);

    LinearLayout setupPanel =
        Views.sectionAccordion(
            page, "home.setup", Lang.t("setup_title"), Lang.t("setup_summary"), false);
    // v1.3.5: tag the accordion block (the page child that holds header + panel) so the compare
    // shortcut can scroll straight to the SETUP call settings after expanding it.
    if (setupPanel.getParent() instanceof View) {
      ((View) setupPanel.getParent()).setTag(PANEL_TAG_SETUP);
    }
    buildSetupCard(setupPanel);
    footer(page);
  }

  /**
   * SETTINGS tab (v1.2.6): plain list rows separated by 1 dp dividers (no English overlines, no
   * nested card boxes). Each section is a collapsed accordion with a "?" help toggle whose state
   * is remembered under "open.settings.<key>".
   */
  private void buildSettingsPage(LinearLayout page) {
    Views.header(page, Lang.t("settings_title"), null, null);
    buildThemeCard(
        Views.sectionAccordion(
            page, "settings.theme", Lang.t("theme_title"), Lang.t("theme_summary"), false));
    Views.rowDivider(page);
    buildGlassCard(
        Views.sectionAccordion(
            page, "settings.glass", Lang.t("glass_title"), Lang.t("glass_summary"), false));
    Views.rowDivider(page);
    buildLanguageCard(
        Views.sectionAccordion(
            page, "settings.lang", Lang.t("lang_title"), Lang.t("lang_summary"), false));
    Views.rowDivider(page);
    buildIconCard(
        Views.sectionAccordion(
            page, "settings.icon", Lang.t("icon_title"), Lang.t("icon_summary"), false));
    Views.rowDivider(page);
    buildRecentsCard(
        Views.sectionAccordion(
            page, "settings.recents", Lang.t("recents_title"), null, false));
    Views.rowDivider(page);
    buildUpdateCard(
        Views.sectionAccordion(
            page, "settings.update", Lang.t("update_title"), Lang.t("update_summary"), false));
    footer(page);
  }

  /**
   * GUIDE tab (v1.2.6): the same detailed guide, reorganised into 1 dp divider rows + collapsed
   * accordions with "?" help — no English overline, no nested card boxes. Every link, tip, step,
   * FAQ, PC ADB command and honest limit is preserved.
   */
  private void buildGuidePage(LinearLayout page) {
    Views.header(page, Lang.t("guide_title"), null, null);
    Views.divider(page);

    LinearLayout overview =
        Views.sectionAccordion(
            page, "guide.overview", Lang.t("guide_glance_title"), Lang.t("guide_summary"), false);
    Views.body(overview, Lang.t("guide_glance_body"));
    Views.heading(overview, Lang.t("guide_diff_title"));
    Views.body(overview, Lang.t("guide_diff_body"));
    Views.callout(
        overview, Views.Tone.SUCCESS, Lang.t("guide_nohook_title"), Lang.t("guide_nohook_body"));
    Views.rowDivider(page);

    // v1.0.0: the two must-know tips verified on the OPD2515 · ColorOS 17 device.
    LinearLayout card =
        Views.sectionAccordion(
            page, "guide.tips", Lang.t("guide_tips_title"), null, false);
    guideStep(card, "guide_tip_breeno_title", "guide_tip_breeno_body");
    Views.output(card, Lang.t("guide_tip_breeno_cmd1"));
    Views.output(card, Lang.t("guide_tip_breeno_cmd2"));
    LinearLayout tipCopyRow = Views.actions(card);
    Views.button(
        tipCopyRow,
        Lang.t("guide_tip_copy_btn"),
        () ->
            copyWithToast(
                Lang.t("guide_tip_breeno_cmd1") + "\n" + Lang.t("guide_tip_breeno_cmd2"),
                "guide_tip_copied_toast",
                "guide_tip_copy_failed"));
    guideStep(card, "guide_tip_gesture_title", "guide_tip_gesture_body");
    Views.rowDivider(page);

    card = Views.sectionAccordion(page, "guide.links", Lang.t("guide_links_title"), null, false);
    Views.body(card, Lang.t("guide_links_body"));
    java.util.List<GuideLinks.Link> links = GuideLinks.quickLinks();
    for (int i = 0; i < links.size(); i += 2) {
      LinearLayout linkRow = Views.actions(card);
      for (int j = i; j < i + 2 && j < links.size(); j++) {
        final GuideLinks.Link link = links.get(j);
        Views.button(linkRow, Lang.t(link.labelKey), () -> openGuideLink(link));
      }
    }
    Views.rowDivider(page);

    card = Views.sectionAccordion(page, "guide.steps", Lang.t("guide_steps_title"), null, false);
    guideStep(card, "guide_p1_title", "guide_p1_body");
    guideStep(card, "guide_p2_title", "guide_p2_body");
    guideStep(card, "guide_p3_title", "guide_p3_body");
    guideStep(card, "guide_p4_title", "guide_p4_body");
    guideStep(card, "guide_p5_title", "guide_p5_body");
    guideStep(card, "guide_p6_title", "guide_p6_body");
    Views.rowDivider(page);

    card = Views.sectionAccordion(page, "guide.faq", Lang.t("guide_faq_title"), null, false);
    for (int i = 1; i <= 11; i++) Views.caption(card, Lang.t("guide_faq_" + i));
    Views.rowDivider(page);

    card = Views.sectionAccordion(page, "guide.ps", Lang.t("guide_ps_title"), null, false);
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
    Views.rowDivider(page);

    card = Views.sectionAccordion(page, "guide.limits", Lang.t("guide_limit_title"), null, false);
    Views.body(card, Lang.t("guide_limit_body"));
    Views.callout(
        card,
        Views.Tone.INFO,
        Lang.t("guide_preverify_title"),
        Lang.t("guide_preverify_body"));
    Views.heading(card, Lang.t("guide_notes_title"));
    Views.caption(card, Lang.t("guide_notes_1"));
    Views.caption(card, Lang.t("guide_notes_2"));
    Views.caption(card, Lang.t("guide_notes_3"));
    Views.caption(card, Lang.t("guide_notes_4"));
    Views.caption(card, Lang.t("guide_notes_5"));
    Views.caption(card, Lang.t("guide_notes_6"));
    // v1.2.8 (candidate 3): OPD2515 C.10 OTA re-check checklist, 6 languages.
    Views.caption(card, Lang.t("guide_ota_c10_note"));
    footer(page);
  }

  private void footer(LinearLayout page) {
    String ver = versionLabel();
    TextView f =
        Views.caption(
            page,
            "PadCTS" + (ver.isEmpty() ? "" : " " + ver) + Lang.t("footer_credit"));
    // v1.2.5 spacing: 24 dp above the footer (section gap); PAGE_BOTTOM_DP reserves the dock.
    f.setGravity(Gravity.CENTER_HORIZONTAL);
    LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) f.getLayoutParams();
    lp.setMargins(0, Views.dp(this, Views.SPACE_SECTION_DP), 0, 0);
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

  /** STATUS details inside the "상태 자세히 보기" accordion panel (hero shows the headline). */
  private void buildStatusCard(LinearLayout card) {
    StatusCheck.Env env = checkEnv();

    statusCheckRow(card, StatusCheck.ITEM_ROOT, Lang.t("item_root"), env);
    Views.rowDivider(card);
    statusCheckRow(card, StatusCheck.ITEM_NOTIF, Lang.t("item_notif"), env);
    Views.rowDivider(card);
    statusCheckRow(card, StatusCheck.ITEM_GOOGLE, Lang.t("item_google"), env);
    Views.rowDivider(card);
    statusCheckRow(card, StatusCheck.ITEM_ASSISTANT, Lang.t("item_assistant"), env);
    Views.rowDivider(card);
    statusCheckRow(card, StatusCheck.ITEM_SCREEN, Lang.t("item_screen"), env);
    Views.rowDivider(card);
    statusCheckRow(card, StatusCheck.ITEM_BREENO, Lang.t("item_breeno"), env);
    Views.rowDivider(card);
    statusCheckRow(card, StatusCheck.ITEM_MARKET, Lang.t("item_market"), env);
    Views.rowDivider(card);
    statusCheckRow(card, StatusCheck.ITEM_WATCH, Lang.t("item_watch"), env);
    Views.rowDivider(card);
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
    if (status != null && StatusParser.isGoogleFrozen(status.googleFrozen)) {
      // v1.2.5: a system-frozen Google app answers "dispatch ok" yet shows nothing.
      Views.callout(
          card,
          Views.Tone.WARNING,
          Lang.t("status_google_frozen_title"),
          Lang.t("status_google_frozen_body"));
    }
    Views.caption(card, Lang.t("status_market_caption"));
    Views.caption(card, Lang.t("status_refresh_caption"));
  }

  // ---------------------------------------------------------------- DIAGNOSIS (v1.2.5, issue #1)

  /**
   * Step-by-step diagnosis card: asks separately whether the tile and the bottom bar opened
   * Circle to Search, then runs a read-only check (no setting is changed, no trigger fired) and
   * shows the last checked time plus ordered findings (tile-only → gesture/Breeno first; both
   * fail → common prerequisites first).
   */
  private void buildDiagnosisCard(LinearLayout card) {

    addDiagQuestion(card, true, Lang.t("diag_q_tile"), 0);
    addDiagQuestion(card, false, Lang.t("diag_q_bar"), Views.SPACE_SECTION_DP);

    LinearLayout row = Views.actions(card);
    Button run =
        Views.primaryButton(
            row,
            diagRunning ? Lang.t("diag_running") : Lang.t("diag_run_btn"),
            () -> runDiagnosis());
    boolean runEnabled = !diagRunning && !statusLoading && !busy && !triggering && !watchBusy;
    run.setEnabled(runEnabled);
    run.setAlpha(runEnabled ? 1f : 0.45f);
    Views.caption(card, Lang.t("diag_readonly_caption"));

    if (diagRunning) addBusyRow(card, Lang.t("diag_running"));

    // After recreate / language switch the plan is rebuilt from the persisted answers and time.
    if (diagPlan == null && diagLastMs > 0L && status != null) {
      diagPlan = PathDiagnosis.evaluate(diagTile, diagBar, status, checkEnv());
    }
    if (diagPlan != null) {
      Views.callout(card, viewsTone(diagPlan.tone), diagPlan.title, diagPlan.body);
      Views.caption(card, Lang.f("diag_last_checked", formatCheckTime(diagLastMs)));
      for (PathDiagnosis.Finding f : diagPlan.findings) {
        Views.statusRow(
            card, f.title, PathDiagnosis.stateOn(f.state), PathDiagnosis.stateLabel(f.state));
        if (f.state != PathDiagnosis.State.OK) Views.caption(card, f.detail);
      }
      if (!diagPlan.nextItem.isEmpty()) {
        Views.caption(card, Lang.f("diag_next_item", diagPlan.nextItem));
      }
    } else if (diagLastMs > 0L) {
      Views.caption(card, Lang.f("diag_last_checked", formatCheckTime(diagLastMs)));
    } else {
      Views.caption(card, Lang.t("diag_never_checked"));
    }

    Views.callout(card, Views.Tone.INFO, Lang.t("diag_tips_title"), Lang.t("diag_tips_body"));

    // v1.2.9 (issue #1 candidate 1): read-only verdict practice below the diagnosis results.
    Views.divider(card);
    buildPracticeBlock(card);
  }

  /**
   * Verdict practice block inside the DIAGNOSIS card (v1.2.9): [판정 연습 시작] opens a 30 s
   * read-only logcat session that shows only LogLineMatcher verdicts (bottom bar / power /
   * duplicates ignored) — no Circle to Search or Gemini call, no raw log stored. Ending, leaving
   * the screen or the 30 s timeout resumes the watcher that was paused for the session.
   */
  private void buildPracticeBlock(LinearLayout card) {
    Views.heading(card, Lang.t("practice_title"));
    Views.body(card, Lang.t("practice_body"));
    boolean practicing = practiceStarting || PracticeSession.isRunning();
    if (practicing) {
      practiceRemainingView =
          Views.caption(card, Lang.f("practice_remaining", practiceRemainingSeconds()));
      LinearLayout pr = Views.actions(card);
      Views.button(pr, Lang.t("practice_stop_btn"), () -> endPractice(true));
      Views.caption(card, Lang.t("practice_no_call_caption"));
    } else {
      practiceRemainingView = null;
      boolean practiceEnabled =
          !diagRunning
              && !statusLoading
              && !busy
              && !triggering
              && !watchBusy
              && !practiceCompareRunning
              && status != null
              && status.rootOk;
      LinearLayout sr = Views.actions(card);
      Button practiceBtn = Views.button(sr, Lang.t("practice_start_btn"), () -> startPractice());
      practiceBtn.setEnabled(practiceEnabled);
      practiceBtn.setAlpha(practiceEnabled ? 1f : 0.45f);
      Views.caption(
          card,
          Lang.t(
              status != null && status.rootOk ? "practice_no_call_caption" : "practice_need_root"));
    }
    // v1.3.0 (issue #1 step 3): after practice ends, the newest accepted callable verdict gets
    // the one-shot [이 판정으로 실제 호출해 보기] button right beside it.
    final int callable =
        !practicing && practiceFinished ? Practice.callableIndex(practiceLog) : -1;
    if (practiceLog.size() > 0) {
      Views.caption(card, Lang.t("practice_verdicts_title"));
      for (int i = 0; i < practiceLog.size(); i++) {
        Practice.Verdict verdict = practiceLog.row(i);
        Views.body(card, Practice.rowText(practiceLog.row(i)));
        if (i == callable) buildPracticeCompareControls(card, verdict);
      }
    } else if (practiceFinished && (practiceError == null || practiceError.isEmpty())) {
      Views.caption(card, Lang.t("practice_empty"));
    }
    if (practiceFinished) {
      if (practiceError != null && !practiceError.isEmpty()) {
        Views.callout(
            card,
            Views.Tone.WARNING,
            Lang.t("problem_title"),
            Lang.f("practice_failed", practiceError));
      } else {
        Views.caption(
            card,
            Lang.f(
                practiceTimedOut ? "practice_ended_timeout" : "practice_ended",
                practiceLog.size(),
                practiceLog.acceptedCount(),
                practiceLog.ignoredCount()));
      }
    }
    if (!practicing
        && practiceFinished
        && callable < 0
        && practiceLog.size() > 0
        && (practiceError == null || practiceError.isEmpty())) {
      Views.caption(card, Lang.t("cmp_none"));
    }
    // v1.3.0: the latest saved comparison (one only), rebuilt from Lang keys in the active
    // language — input recognized → call request → screen opened on one line.
    if (practiceCompare != null) {
      String cmpText = practiceCompareText(practiceCompare);
      TextView cmp = Views.body(card, cmpText);
      cmp.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
      // v1.3.7: when the status re-check reports the Google app system-frozen (google_frozen=1),
      // the appended status line carries the emphasized frozen tag and is highlighted here.
      if (practiceCompareStatusAtMs > 0L && StatusCheck.compareStatusFrozen(status)) {
        Views.emphasizeLastLine(cmp, cmpText, R.color.op_warning);
      }
      // v1.3.1: short next-step hint when the real call failed or the screen was not confirmed
      // — the three states say what to check (2.5 s interval/root/Google, frozen Google,
      // default assistant, gesture guide bar) in the active language.
      if (!practiceCompare.callSuccess) {
        Views.caption(card, Lang.t("cmp_tip_call"));
      } else if (practiceCompare.screen != Practice.SCREEN_OPENED) {
        Views.caption(card, Lang.t("cmp_tip_screen"));
      }
      // v1.3.2: short localized failure reason from the saved code (cooldown/lock/permission …).
      String failKey = Practice.failReasonKey(practiceCompare.failCode);
      if (!failKey.isEmpty()) Views.caption(card, Lang.t(failKey));
      // v1.3.3: both probes (0.7 s / 1.4 s) returned no_focus — show the attempt count.
      if (practiceCompare.screen != Practice.SCREEN_OPENED
          && practiceCompare.probeNoFocus >= Practice.PROBE_NO_FOCUS_MAX) {
        TextView tries =
            Views.caption(card, Lang.f("cmp_probe_tries", practiceCompare.probeNoFocus));
        tries.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
      }
      // v1.3.5: one-tap shortcut for the failure reason — not_open/call/google → SETUP call
      // settings, permission/probe → re-check status, cooldown/lock/screen_off → compare again.
      String shortcut = Practice.shortcutId(practiceCompare);
      String shortcutLabel = Practice.shortcutLabelKey(practiceCompare);
      if (!shortcut.isEmpty() && !shortcutLabel.isEmpty() && !practiceCompareRunning) {
        LinearLayout shortcutRow = Views.actions(card);
        Button shortcutBtn =
            Views.button(shortcutRow, Lang.t(shortcutLabel), () -> onCompareShortcut(shortcut));
        boolean shortcutEnabled = compareShortcutEnabled(shortcut, practiceCompare);
        shortcutBtn.setEnabled(shortcutEnabled);
        shortcutBtn.setAlpha(shortcutEnabled ? 1f : 0.45f);
        if (Practice.SHORTCUT_RETRY.equals(shortcut) && !shortcutEnabled) {
          long rem = triggerCooldownRemainingMs();
          if (rem > 0L) postUiDelayed(this::render, rem + 60L);
        }
      }
      // v1.3.6: when the Google UI did not open (not_open), offer the system battery-optimisation
      // list (ColorOS App quick freeze exception) in one tap, beside the SETUP shortcut above.
      String extraShortcut = Practice.extraShortcutId(practiceCompare);
      String extraLabel = Practice.extraShortcutLabelKey(practiceCompare);
      if (!extraShortcut.isEmpty() && !extraLabel.isEmpty() && !practiceCompareRunning) {
        LinearLayout batteryRow = Views.actions(card);
        Button batteryBtn =
            Views.button(batteryRow, Lang.t(extraLabel), () -> onCompareShortcut(extraShortcut));
        boolean batteryEnabled = compareShortcutEnabled(extraShortcut, practiceCompare);
        batteryBtn.setEnabled(batteryEnabled);
        batteryBtn.setAlpha(batteryEnabled ? 1f : 0.45f);
      }
    }
    // v1.3.5: compact history of the recent comparisons (structural records only — no raw log
    // or screen text is stored or shown). Newest first, bounded by Practice.HISTORY_MAX.
    // v1.3.6: each row is tappable — it expands the stored failure reason code and the
    // step-by-step verdict summary (input → call request → screen opened) right under the row.
    if (!practiceCompareHistory.isEmpty()) {
      Views.caption(card, Lang.t("cmp_history_title"));
      int shown = Math.min(Practice.HISTORY_MAX, practiceCompareHistory.size());
      if (practiceHistoryExpanded >= shown) practiceHistoryExpanded = -1;
      for (int i = 0; i < shown; i++) {
        final int index = i;
        final Practice.Compare item = practiceCompareHistory.get(i);
        final boolean expanded = i == practiceHistoryExpanded;
        String line = Practice.historyLine(item);
        LinearLayout historyRow =
            Views.tapRow(
                card,
                line,
                expanded,
                () -> {
                  practiceHistoryExpanded = practiceHistoryExpanded == index ? -1 : index;
                  render();
                });
        historyRow.setContentDescription(
            Lang.f(expanded ? "a11y_expanded" : "a11y_collapsed", line));
        if (expanded) {
          for (String detail : Practice.historyDetailLines(item)) {
            TextView detailView = Views.caption(card, detail);
            detailView.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
          }
        }
      }
      // v1.3.7: copy a plain-text structural summary of the recent comparisons (Compare fields and
      // Lang keys only — no raw log or screen text) with distinct success/failure toasts.
      // v1.3.8: [공유] beside it hands the same structural summary to another app through the OS
      // share sheet (ACTION_SEND text/plain, no new permission); when the share sheet cannot be
      // opened the summary is copied to the clipboard instead and the toast says so.
      LinearLayout copyRow = Views.actions(card);
      Button copySummary =
          Views.button(copyRow, Lang.t("cmp_hist_copy_btn"), this::copyCompareHistorySummary);
      copySummary.setContentDescription(Lang.t("cmp_hist_copy_a11y"));
      Button shareSummary =
          Views.button(copyRow, Lang.t("cmp_hist_share_btn"), this::shareCompareHistorySummary);
      shareSummary.setContentDescription(Lang.t("cmp_hist_share_a11y"));
    }
  }

  /**
   * v1.3.7: copies the structural summary of the recent comparisons (newest first, at most 5) to
   * the clipboard. Only Compare fields and Lang keys — never raw log or screen text — and the
   * toast reports whether the clipboard really received it.
   */
  private void copyCompareHistorySummary() {
    String text = Practice.historyExportText(practiceCompareHistory);
    copyWithToast(text, "cmp_hist_copied_toast", "cmp_hist_copy_failed");
  }

  /**
   * v1.3.8: [공유] — sends the same structural summary (Practice.historyExportText: Compare fields
   * and Lang keys only, capped at EXPORT_MAX_CHARS) to another app with ACTION_SEND text/plain.
   * No new permission is needed and no raw log, device output or screen text is ever included.
   * With nothing valid to share the empty-text toast is shown; if the share sheet cannot be
   * opened (no handler, SecurityException, runtime failure) the summary is copied to the
   * clipboard as a fallback and the toast reports whether that copy succeeded.
   */
  private void shareCompareHistorySummary() {
    String text = Practice.historyExportText(practiceCompareHistory);
    if (text == null || text.isEmpty()) {
      Toast.makeText(this, Lang.t("cmp_hist_share_empty"), Toast.LENGTH_SHORT).show();
      return;
    }
    try {
      Intent send = new Intent(Intent.ACTION_SEND);
      send.setType("text/plain");
      send.putExtra(Intent.EXTRA_SUBJECT, Lang.t("cmp_hist_share_subject"));
      send.putExtra(Intent.EXTRA_TEXT, text);
      startActivity(Intent.createChooser(send, Lang.t("cmp_hist_share_chooser")));
    } catch (RuntimeException e) {
      boolean copied = copyToClipboard(text);
      Toast.makeText(
              this,
              Lang.t(copied ? "share_unavailable_copied" : "share_unavailable_failed"),
              Toast.LENGTH_LONG)
          .show();
    }
  }

  /** v1.3.5: whether a failed-comparison shortcut button can run right now. */
  private boolean compareShortcutEnabled(String shortcut, Practice.Compare cmp) {
    if (practiceCompareRunning) return false;
    if (Practice.SHORTCUT_RETRY.equals(shortcut)) {
      return Practice.canRetryCompare(cmp) && triggerCooldownRemainingMs() == 0L;
    }
    if (Practice.SHORTCUT_STATUS.equals(shortcut)) {
      return !busy && !statusLoading && checkingItem == null && !triggering && !watchBusy;
    }
    if (Practice.SHORTCUT_SETUP.equals(shortcut)) {
      return !busy;
    }
    if (Practice.SHORTCUT_BATTERY.equals(shortcut)) {
      return !busy;
    }
    return false;
  }

  /** v1.3.5: remaining 2.5 s trigger spacing from the last accepted call (0 when none). */
  private long triggerCooldownRemainingMs() {
    try {
      long lastMs =
          getSharedPreferences(TriggerRunner.PREFS, MODE_PRIVATE)
              .getLong(TriggerRunner.KEY_LAST_TRIGGER_MS, 0L);
      return TriggerPlan.cooldownRemainingMs(lastMs, System.currentTimeMillis());
    } catch (RuntimeException e) {
      return 0L;
    }
  }

  /** v1.3.5: one-tap shortcut from a failed comparison result (setup / status / retry). */
  private void onCompareShortcut(String shortcut) {
    if (practiceCompareRunning) return;
    if (Practice.SHORTCUT_RETRY.equals(shortcut)) {
      if (!Practice.canRetryCompare(practiceCompare)) return;
      runPracticeCompare();
    } else if (Practice.SHORTCUT_SETUP.equals(shortcut)) {
      // Open the SETUP accordion (call settings: default assistant, screen reading, Google app)
      // and scroll straight to it on the HOME tab.
      if (busy) return;
      tab = TAB_HOME;
      getSharedPreferences("ui", MODE_PRIVATE).edit().putBoolean("open.home.setup", true).apply();
      scrollToPanelTagNext = PANEL_TAG_SETUP;
      render();
    } else if (Practice.SHORTCUT_BATTERY.equals(shortcut)) {
      openCompareBatterySettings();
    } else if (Practice.SHORTCUT_STATUS.equals(shortcut)) {
      onRefreshClick();
    }
  }

  /**
   * v1.3.6: opens the system battery-optimisation list (no extra permission; see
   * BackgroundSettings) for the not_open shortcut. Every intent failure — missing activity,
   * security refusal or any runtime exception — falls back to this app's App info screen (or an
   * explanatory toast when even that fails), so the tap can never crash the screen.
   */
  private void openCompareBatterySettings() {
    try {
      Intent i = new Intent(BackgroundSettings.ACTION_BATTERY_OPTIMIZATION);
      if (startExternalSettings(i)) return;
    } catch (RuntimeException ignored) {
      // Fall through to the App info fallback.
    }
    openAppDetailsFallback();
  }

  /**
   * v1.3.0 (issue #1 step 3): beside the accepted verdict, the one-shot [이 판정으로 실제 호출해
   * 보기] control shown after practice ends. It runs the real TriggerRunner call once and probes
   * which app is focused, so "input recognized → call request → screen opened" can be compared
   * on one screen. A new practice resets the shot.
   */
  private void buildPracticeCompareControls(LinearLayout card, Practice.Verdict verdict) {
    String kind = Practice.callKind(verdict);
    if (kind == null) return;
    String label = TriggerPlan.kindLabel(kind);
    if (practiceCompareRunning) {
      addBusyRow(card, Lang.f("cmp_running", label));
      return;
    }
    // v1.3.3: a comparison that failed only because the call never ran (cooldown/lock/screen_off)
    // may be retried from the same practice with [다시 비교]; every other outcome stays one-shot.
    final boolean retry = practiceCompareUsed && Practice.canRetryCompare(practiceCompare);
    if (practiceCompareUsed && !retry) {
      Views.caption(card, Lang.t("cmp_used"));
      return;
    }
    boolean canCompare =
        !busy
            && !triggering
            && !watchBusy
            && !diagRunning
            && !statusLoading
            && status != null
            && status.rootOk;
    LinearLayout row = Views.actions(card);
    Button btn;
    if (retry) {
      btn = Views.button(row, Lang.t("cmp_retry_btn"), () -> runPracticeCompare());
    } else {
      btn = Views.button(row, Lang.t("cmp_btn"), () -> runPracticeCompare());
    }
    btn.setEnabled(canCompare);
    btn.setAlpha(canCompare ? 1f : 0.45f);
    btn.setContentDescription(
        Lang.t(retry ? "cmp_retry_btn" : "cmp_btn") + ", " + Practice.rowText(verdict));
    if (retry) {
      Views.caption(card, Lang.t("cmp_retry_caption"));
    } else {
      Views.caption(card, Lang.f("cmp_btn_caption", label));
    }
  }

  /** v1.3.0: one-line comparison text — input recognized → call request → screen opened. */
  private String practiceCompareText(Practice.Compare cmp) {
    String summary = compareSummaryBase(cmp);
    // v1.3.6: the result of an explicit [상태 다시 확인] is appended to the comparison summary
    // sentence automatically (structural status values only — never raw device output).
    if (cmp == practiceCompare) {
      return Practice.appendStatusLine(
          summary,
          StatusCheck.compareStatusLine(practiceCompareStatusAtMs, status, checkEnv()));
    }
    return summary;
  }

  /** v1.3.0: one-line comparison text — input recognized → call request → screen opened. */
  private String compareSummaryBase(Practice.Compare cmp) {
    String call;
    if (cmp.callSuccess) {
      String path = cmp.viaId.isEmpty() ? null : TriggerPlan.pathLabel(cmp.viaId);
      String route = path != null ? path : "-";
      call = Lang.f("cmp_call_ok", cmp.elapsedMs, route);
    } else {
      call = Lang.t("cmp_call_fail");
    }
    String screen =
        cmp.screen == Practice.SCREEN_OPENED
            ? Lang.t("cmp_screen_open")
            : cmp.screen == Practice.SCREEN_NOT_OPENED
                ? Lang.t("cmp_screen_not_open")
                : Lang.t("cmp_screen_unknown");
    return Lang.f(
        "cmp_summary",
        Practice.clock(cmp.verdictTimeMs),
        Lang.t(Practice.verdictKey(cmp.kind, cmp.gate)),
        call,
        screen);
  }

  /**
   * v1.3.0 (issue #1 step 3): runs the real call for the newest accepted practice verdict (one
   * shot per practice), then probes the focused app twice (0.7 s / 1.4 s later) to tell whether
   * the Google UI really opened. Only the structural comparison summary is saved (latest one, in
   * "ui" prefs) — no raw log line or dumpsys text; no new permission (su only).
   */
  private void runPracticeCompare() {
    if (practiceCompareRunning) return;
    if (practiceCompareUsed && !Practice.canRetryCompare(practiceCompare)) return;
    if (busy || triggering || watchBusy || diagRunning || statusLoading) return;
    if (status == null || !status.rootOk) return;
    final Practice.Verdict candidate = Practice.newestCallable(practiceLog);
    final String kind = Practice.callKind(candidate);
    if (candidate == null || kind == null) return;
    practiceCompareRunning = true;
    render();
    TriggerRunner.trigger(
        this,
        kind,
        Lang.t("source_practice_compare"),
        outcome -> {
          final boolean callOk = outcome != null && outcome.success;
          final String via = outcome == null || outcome.viaId == null ? "" : outcome.viaId;
          final long elapsed = outcome == null ? 0L : Math.max(0L, outcome.elapsedMs);
          submitTask(
              () -> {
                int screen = Practice.SCREEN_UNKNOWN;
                String probeReason = "";
                int probeNoFocus = 0;
                if (callOk) {
                  CtsRepository repo = new CtsRepository(MainActivity.this);
                  // v1.3.1: probe at 0.7 s and again at 1.4 s unless the Google UI is confirmed;
                  // SCREEN_UNKNOWN (focus line not readable yet / dumpsys busy) is retried too —
                  // the old loop stopped on the first UNKNOWN and never took the second sample.
                  // v1.3.2: probeScreen() also returns the short reason code (empty / permission /
                  // no_focus) and the classifier now prefers mCurrentFocus over mFocusedApp.
                  // v1.3.3: count the probes that came back no_focus so both (2) can be shown.
                  for (int attempt = 0; attempt < 2; attempt++) {
                    try {
                      Thread.sleep(PRACTICE_COMPARE_PROBE_DELAY_MS);
                    } catch (InterruptedException ignored) {
                      Thread.currentThread().interrupt();
                      break;
                    }
                    Practice.ScreenProbe probe = repo.probeScreen();
                    screen = probe.state;
                    probeReason = probe.reason;
                    if (screen == Practice.SCREEN_UNKNOWN
                        && Practice.PROBE_NO_FOCUS.equals(probe.reason)) {
                      probeNoFocus++;
                    }
                    if (screen == Practice.SCREEN_OPENED) break;
                  }
                }
                // v1.3.2: short failure code only (cooldown/lock/permission …) — the localized
                // outcome log stays out of the saved comparison record.
                final String failCode =
                    callOk
                        ? Practice.failCodeForScreen(screen, probeReason)
                        : Practice.failCodeForOutcome(outcome == null ? null : outcome.failCode);
                final Practice.Compare cmp =
                    new Practice.Compare(
                        candidate.kind,
                        candidate.gate,
                        candidate.timeMillis,
                        callOk,
                        via,
                        elapsed,
                        screen,
                        System.currentTimeMillis(),
                        failCode,
                        probeNoFocus);
                // Saved on the app context off the main thread so the one summary survives a
                // screen that closes while the probe is still running. v1.3.5: the compact
                // history (newest first, structural records only) is updated in the same write;
                // it is rebuilt from the stored string instead of the UI list to avoid sharing
                // the list across threads.
                final SharedPreferences diagSp =
                    getApplicationContext().getSharedPreferences(DIAG_PREFS, MODE_PRIVATE);
                final List<Practice.Compare> nextHistory =
                    Practice.pushHistory(
                        Practice.decodeHistory(
                            safeStringPref(diagSp, KEY_PRACTICE_COMPARE_HISTORY)),
                        cmp);
                try {
                  diagSp
                      .edit()
                      .putString(KEY_PRACTICE_COMPARE, cmp.encode())
                      .putString(KEY_PRACTICE_COMPARE_HISTORY, Practice.encodeHistory(nextHistory))
                      .remove(KEY_PRACTICE_COMPARE_STATUS_AT)
                      .remove(KEY_PRACTICE_COMPARE_STATUS_KEY)
                      .apply();
                } catch (RuntimeException ignored) {
                }
                postUi(
                    () -> {
                      practiceCompareRunning = false;
                      practiceCompareUsed = true;
                      practiceCompare = cmp;
                      practiceCompareHistory = nextHistory;
                      // v1.3.6: a brand-new comparison starts without the previous status line or
                      // an expanded history row.
                      practiceCompareStatusAtMs = 0L;
                      compareStatusRecheckPending = false;
                      practiceHistoryExpanded = -1;
                      render();
                    });
              });
        });
  }

  /** One diagnosis question (tile or bottom bar) with three explicit answers. */
  private void addDiagQuestion(
      LinearLayout card, boolean tile, String question, int topMarginDp) {
    LinearLayout block = new LinearLayout(this);
    block.setOrientation(LinearLayout.VERTICAL);
    LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2);
    bp.setMargins(0, Views.dp(this, topMarginDp), 0, 0);
    card.addView(block, bp);
    Views.heading(block, question);
    LinearLayout row = new LinearLayout(this);
    row.setOrientation(Views.wide(this) ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
    LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
    rp.setMargins(0, Views.dp(this, Views.SPACE_TIGHT_DP), 0, 0);
    block.addView(row, rp);
    final String selected = tile ? diagTile : diagBar;
    final String[] values = {
      PathDiagnosis.RESULT_OPEN, PathDiagnosis.RESULT_FAIL, PathDiagnosis.RESULT_UNKNOWN
    };
    final String[] labels = {
      Lang.t("diag_opt_open"), Lang.t("diag_opt_fail"), Lang.t("diag_opt_unknown")
    };
    for (int i = 0; i < values.length; i++) {
      final String value = values[i];
      Views.langChoiceCell(
          row, labels[i], value.equals(selected), () -> setDiagAnswer(tile, value));
    }
  }

  /** Saves one answer; re-evaluates the last read-only plan when a status snapshot exists. */
  private void setDiagAnswer(boolean tile, String value) {
    String v = PathDiagnosis.normalizeResult(value);
    if (tile) diagTile = v;
    else diagBar = v;
    getSharedPreferences(DIAG_PREFS, MODE_PRIVATE)
        .edit()
        .putString(tile ? KEY_DIAG_TILE : KEY_DIAG_BAR, v)
        .apply();
    diagPlan =
        diagLastMs > 0L && status != null
            ? PathDiagnosis.evaluate(diagTile, diagBar, status, checkEnv())
            : null;
    render();
  }

  /**
   * Read-only diagnosis: re-reads the status only. It never writes a system setting, never
   * starts/stops the watcher and never fires a trigger — the only side effect is the saved
   * "last checked" time.
   */
  private void runDiagnosis() {
    if (diagRunning || busy || triggering || watchBusy || statusLoading) return;
    diagRunning = true;
    render();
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
          final String errFinal = errNow == null ? failure : errNow;
          final String failFinal = failure;
          postUi(
              () -> {
                diagRunning = false;
                if (stFinal != null) {
                  status = stFinal;
                  statusReadError = errFinal;
                } else if (failFinal != null) {
                  statusReadError = failFinal;
                }
                diagLastMs = System.currentTimeMillis();
                getSharedPreferences(DIAG_PREFS, MODE_PRIVATE)
                    .edit()
                    .putLong(KEY_DIAG_LAST_MS, diagLastMs)
                    .apply();
                diagPlan = PathDiagnosis.evaluate(diagTile, diagBar, stFinal, checkEnv());
                render();
              });
        });
  }

  // ---------------------------------------------------------------- verdict practice (v1.2.9)

  /** Whole seconds left in the running practice session (0 when none). */
  private long practiceRemainingSeconds() {
    if (practiceStarting) return (Practice.DURATION_MS + 999L) / 1000L;
    return Practice.remainingSeconds(
        PracticeSession.deadlineElapsedMs(), SystemClock.elapsedRealtime());
  }

  /** One-second countdown tick for the practice caption (only while the screen is visible). */
  private final Runnable practiceTick =
      new Runnable() {
        @Override
        public void run() {
          if (!alive() || !resumed || !PracticeSession.isRunning()) return;
          TextView v = practiceRemainingView;
          if (v != null) v.setText(Lang.f("practice_remaining", practiceRemainingSeconds()));
          main.postDelayed(this, PRACTICE_TICK_MS);
        }
      };

  /** Verdicts and the end of a practice session arrive here on the main thread. */
  private final PracticeSession.Callback practiceCallback =
      new PracticeSession.Callback() {
        @Override
        public void onVerdict(Practice.Verdict verdict) {
          if (!alive()) return;
          practiceLog.add(verdict);
          render();
        }

        @Override
        public void onFinished(boolean timeout, String error) {
          if (!alive()) return;
          practiceFinished = true;
          practiceTimedOut = timeout;
          practiceError = error;
          main.removeCallbacks(practiceTick);
          resumeWatcherAfterPractice();
          render();
        }
      };

  /**
   * Starts one read-only verdict practice session (v1.2.9): the watcher is paused without losing
   * the user's ON choice, then PracticeSession reads the log and shows verdicts only — no
   * Circle to Search / Gemini call, no raw log stored, no new permission.
   */
  private void startPractice() {
    if (practiceStarting || PracticeSession.isRunning() || practiceCompareRunning) return;
    if (status == null || !status.rootOk) return;
    practiceLog.clear();
    practiceFinished = false;
    practiceTimedOut = false;
    practiceError = null;
    // v1.3.0: a new practice resets the one-shot compare (the last comparison summary stays).
    practiceCompareUsed = false;
    practiceCompareRunning = false;
    practiceStarting = true;
    practicePausedWatch = WatcherService.pauseForPractice(this);
    practiceWaitDeadline = SystemClock.uptimeMillis() + PRACTICE_PAUSE_WAIT_MS;
    render();
    main.postDelayed(startPracticeWhenWatcherStopped, PRACTICE_PAUSE_POLL_MS);
  }

  /**
   * Waits (bounded by PRACTICE_PAUSE_WAIT_MS) for the paused watcher to stop, so no real trigger
   * can fire during practice, then opens the read-only practice reader.
   */
  private final Runnable startPracticeWhenWatcherStopped =
      new Runnable() {
        @Override
        public void run() {
          if (!alive() || !practiceStarting) return;
          if (WatcherService.running && SystemClock.uptimeMillis() < practiceWaitDeadline) {
            main.postDelayed(this, PRACTICE_PAUSE_POLL_MS);
            return;
          }
          practiceStarting = false;
          if (!resumed) {
            resumeWatcherAfterPractice();
            render();
            return;
          }
          boolean started = PracticeSession.start(MainActivity.this, practiceCallback);
          if (!started) resumeWatcherAfterPractice();
          main.removeCallbacks(practiceTick);
          main.postDelayed(practiceTick, PRACTICE_TICK_MS);
          render();
        }
      };

  /**
   * Ends the practice session now: the user's [연습 끝내기] (userEnded) or leaving the screen.
   * PracticeSession reports nothing after stop(), and the watcher paused for practice returns.
   */
  private void endPractice(boolean userEnded) {
    boolean wasActive = practiceStarting || PracticeSession.isRunning();
    boolean wasRunning = PracticeSession.isRunning();
    main.removeCallbacks(startPracticeWhenWatcherStopped);
    main.removeCallbacks(practiceTick);
    practiceStarting = false;
    if (wasRunning) {
      PracticeSession.stop();
      // v1.3.0: leaving the screen also ends the session with its summary — the accepted
      // verdicts and the one-shot compare control stay on return (nothing is applied).
      practiceFinished = true;
      practiceTimedOut = false;
      practiceError = null;
    }
    resumeWatcherAfterPractice();
    if (wasActive) render();
  }

  /** Starts the watcher again only when it was paused for practice and is still wanted. */
  private void resumeWatcherAfterPractice() {
    boolean paused = practicePausedWatch;
    practicePausedWatch = false;
    WatcherService.resumeAfterPractice(this, paused);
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
    boolean perm = notificationPermissionGranted();
    boolean enabled = notificationsEnabled();
    boolean asked = safeBoolPref(getSharedPreferences("ui", MODE_PRIVATE), "notif.asked", false);
    boolean canAsk = false;
    if (sdk >= 33) {
      try {
        canAsk = shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS);
      } catch (RuntimeException ignored) {
      }
    }
    return new StatusCheck.Env(
        sdk,
        perm,
        enabled,
        asked,
        canAsk,
        WatcherService.running,
        WarmHelper.isAlive(),
        WatcherService.reconnecting());
  }

  private boolean notificationPermissionGranted() {
    try {
      return Build.VERSION.SDK_INT < 33
          || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
              == PackageManager.PERMISSION_GRANTED;
    } catch (RuntimeException e) {
      return false;
    }
  }

  /** True only when both the runtime permission (33+) and this app's notification switch allow it. */
  private boolean notificationsUsable() {
    return notificationPermissionGranted() && notificationsEnabled();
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

  private void buildSetupCard(LinearLayout card) {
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

  private void buildTriggersCard(LinearLayout card) {
    boolean rooted = status != null && status.rootOk;
    boolean googleUsable = status != null && status.googleUsable();
    boolean canTrigger =
        !busy && !triggering && !practiceCompareRunning && rooted && googleUsable;
    SharedPreferences prefs = getSharedPreferences(TriggerRunner.PREFS, Context.MODE_PRIVATE);
    // v1.3.8 audit: type-safe read — a wrong-typed value previously threw on every render.
    String last = safeStringPref(prefs, TriggerRunner.KEY_LAST_TRIGGER);
    if (!last.isEmpty()) Views.caption(card, Lang.f("last_trigger_caption", last));

    LinearLayout row = Views.actions(card);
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
    // v1.2.5: consecutive tests need at least 2.5 s (joeyandu/ColorGoogle) and a system-frozen
    // Google app answers "dispatch ok" without showing anything (Andrea-lyz/ColorOS-Assistant-Restore).
    Views.caption(card, Lang.t("trigger_interval_caption"));
    Views.caption(card, Lang.t("trigger_frozen_hint"));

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
    if (WatcherService.reconnecting()) {
      // v1.1.1 honest state: the service is alive, the log bridge dropped and WatchPolicy is
      // reconnecting automatically (never gives up). Show attempt, next retry and last reason.
      LinearLayout box =
          Views.callout(
              card,
              Views.Tone.WARNING,
              Lang.t("watch_reconnecting_title"),
              reconnectCalloutText());
      // v1.1.3: the seconds until the next retry tick down live. The service only broadcasts
      // when its state changes, so between a 60s backoff and the attempt the static text stayed
      // at "about 60s" for the whole minute.
      reconnectBody = Views.calloutBody(box);
      scheduleReconnectTickIfNeeded();
    } else {
      reconnectBody = null;
      main.removeCallbacks(reconnectTick);
      if (status != null && watcherRunning(status)) {
        // v1.1.5 honest state: with notifications off the foreground service still runs, but the
        // status notification (and its [끄기] action) is not shown in the drawer. Say so instead
        // of pointing at a notification button the user cannot see.
        boolean notifOk = notificationsUsable();
        Views.callout(
            card,
            notifOk ? Views.Tone.SUCCESS : Views.Tone.WARNING,
            Lang.t("watch_running_title"),
            Lang.t(notifOk ? "watch_running_body" : "watch_running_no_notif_body"));
      }
    }
    String lastEvent = WatcherService.lastEventText(this);
    if (lastEvent != null) Views.caption(card, Lang.f("watch_last_event_caption", lastEvent));

    LinearLayout watchRow = Views.actions(card);
    final boolean watching = watcherRunning(status);
    // Accent colour is reserved for the one core CTA in this card (the CTS test); the optional
    // watcher toggle is tonal (or danger when stopping).
    Button watchBtn =
        watching
            ? Views.dangerButton(watchRow, Lang.t("watch_stop_btn"), () -> onWatchToggle(true))
            : Views.button(watchRow, Lang.t("watch_start_btn"), () -> onWatchToggle(false));
    boolean watchEnabled = !busy && !watchBusy && status != null && status.rootOk;
    watchBtn.setEnabled(watchEnabled);
    watchBtn.setAlpha(watchEnabled ? 1f : 0.45f);
    Views.caption(card, Lang.t("watch_caption"));
  }

  // ---------------------------------------------------------------- RECENTS

  private void buildRecentsCard(LinearLayout card) {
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

  // ---------------------------------------------------------------- THEME (v1.0.0 settings tab)

  /** THEME accordion body: dark / light / automatic (system) choice with an immediate re-create. */
  private void buildThemeCard(LinearLayout card) {
    final String mode = ThemePreference.mode(this);
    LinearLayout row = new LinearLayout(this);
    row.setOrientation(LinearLayout.HORIZONTAL);
    LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
    rp.setMargins(0, Views.dp(this, 8), 0, 0);
    card.addView(row, rp);
    Views.langChoiceCell(
        row,
        Lang.t("theme_dark"),
        ThemeMode.DARK.equals(mode),
        () -> onThemeModeChoice(ThemeMode.DARK));
    Views.langChoiceCell(
        row,
        Lang.t("theme_light"),
        ThemeMode.LIGHT.equals(mode),
        () -> onThemeModeChoice(ThemeMode.LIGHT));
    LinearLayout autoRow = new LinearLayout(this);
    autoRow.setOrientation(LinearLayout.VERTICAL);
    autoRow.setPadding(Views.dp(this, 3), 0, Views.dp(this, 3), 0);
    card.addView(autoRow, new LinearLayout.LayoutParams(-1, -2));
    Views.langChoiceCell(
        autoRow,
        Lang.t("theme_auto"),
        ThemeMode.SYSTEM.equals(mode),
        () -> onThemeModeChoice(ThemeMode.SYSTEM));
    Views.caption(card, Lang.t("theme_auto_hint"));
  }

  private void onThemeModeChoice(String mode) {
    // Same guard as the top-bar theme button: never recreate while an action is in flight.
    // v1.1.5: the in-app update check/download is an action too.
    if (busy || triggering || watchBusy || checkingItem != null
        || updateBusy || updateChecking) return;
    final String chosen = ThemeMode.normalize(mode);
    if (ThemePreference.mode(this).equals(chosen)) return;
    ThemePreference.setMode(this, chosen);
    recreate();
  }

  private void onThemeChoice(boolean dark) {
    // Same guard as the top-bar theme button: never recreate while an action is in flight.
    // v1.1.5: the in-app update check/download is an action too.
    if (busy || triggering || watchBusy || checkingItem != null
        || updateBusy || updateChecking) return;
    if (ThemePreference.dark(this) == dark) return;
    ThemePreference.setDark(this, dark);
    recreate();
  }

  // ---------------------------------------------------------------- LIQUID GLASS TRANSPARENCY (v1.2)

  /** v1.3.0 numeric audit: a pending (blank / rejected) text draft, or null when it is valid. */
  private static GlassOpacity.Draft glassDraftFor(String text) {
    if (text == null) return null;
    GlassOpacity.Draft d = GlassOpacity.Draft.of(text);
    return d.valid() ? null : d;
  }

  /** v1.3.0 numeric audit: stores or clears the pending text of one transparency field. */
  private void setGlassDraft(boolean dock, GlassOpacity.Draft draft) {
    if (dock) glassDraftDock = draft;
    else glassDraftCard = draft;
  }

  /**
   * LIQUID GLASS card (v1.2.1): two independent 0–100 % SeekBars — bottom dock (capsule bar +
   * selection pill + blur backdrop) and cards. Each value is shown live in a pill badge next to
   * the label, dragging repaints only that surface channel at once, and each change is saved
   * immediately (dock_glass_pct / card_glass_pct) so leaving the screen keeps it. The slider
   * uses a custom round glass thumb and a thicker rounded track so it never vanishes in light
   * mode, and its layout keeps label/badge/endpoints inside the card at 360 dp and landscape.
   */
  private void buildGlassCard(LinearLayout card) {
    addGlassSlider(
        card,
        Lang.t("glass_dock_label"),
        LiquidGlassDrawable.currentDockPercent(this),
        true,
        "a11y_glass_dock_slider",
        "a11y_glass_dock_value",
        true);
    Views.divider(card);
    addGlassSlider(
        card,
        Lang.t("glass_card_label"),
        LiquidGlassDrawable.currentCardPercent(this),
        false,
        "a11y_glass_card_slider",
        "a11y_glass_card_value",
        false);
    Views.caption(card, Lang.t("glass_caption"));
    // v1.2.9: one shared caption for the unified numeric controls (stepper · keypad · picker).
    Views.caption(card, Lang.f("num_field_caption", Lang.t("num_range_percent")));
  }

  /**
   * One transparency field inside the LIQUID GLASS card (v1.2.9 unified numeric field): the
   * top-left label and a pill badge whose number is an editable field (tap → numeric keypad), a
   * full-width glass SeekBar, the 0 % / 100 % endpoint captions, then a stepper row: [−] 1 % down,
   * [고르기] opens a 0–100 wheel picker, [+] 1 % up. Every control uses the same
   * GlassOpacity validation — a value outside 0–100 (e.g. 150) shows "잘못된 값입니다 (허용 범위:
   * 0~100%)." and is never applied or saved until it is corrected.
   */
  private void addGlassSlider(
      LinearLayout card,
      String labelText,
      int saved,
      final boolean dock,
      final String a11ySliderKey,
      final String a11yValueKey,
      boolean first) {
    LinearLayout head = new LinearLayout(this);
    head.setOrientation(LinearLayout.HORIZONTAL);
    head.setGravity(Gravity.CENTER_VERTICAL);
    TextView name = new TextView(this);
    name.setText(labelText);
    name.setTextSize(Views.BODY);
    name.setTypeface(Views.medium());
    name.setTextColor(ink(R.color.op_text));
    // Long translations (ru/th) may wrap onto a second line instead of pushing the badge out.
    name.setSingleLine(false);
    name.setMaxLines(2);
    name.setEllipsize(TextUtils.TruncateAt.END);
    LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(0, -2, 1f);
    np.setMargins(0, 0, Views.dp(this, 10), 0);
    head.addView(name, np);

    // v1.2.9: the live % badge is a pill with an editable number field + "%" (tap → keypad).
    LinearLayout pill = new LinearLayout(this);
    pill.setOrientation(LinearLayout.HORIZONTAL);
    pill.setGravity(Gravity.CENTER_VERTICAL);
    pill.setBackground(Views.rounded(this, ink(R.color.op_primary_container), 999));
    pill.setPadding(Views.dp(this, 4), 0, Views.dp(this, 10), 0);
    // v1.3.0 numeric audit: a pending draft (blank mid-edit or rejected out of range) survives
    // onPause, recreate() and a language switch — the field shows it again instead of the saved
    // value, and its range error is rebuilt in the active language.
    final GlassOpacity.Draft draft = dock ? glassDraftDock : glassDraftCard;
    final EditText value = new EditText(this);
    value.setText(draft != null ? draft.text : String.valueOf(GlassOpacity.clamp(saved)));
    value.setInputType(InputType.TYPE_CLASS_NUMBER);
    value.setImeOptions(EditorInfo.IME_ACTION_DONE);
    value.setFilters(new InputFilter[] {new InputFilter.LengthFilter(4)});
    value.setTextSize(Views.BODY + 1);
    value.setTypeface(Views.medium());
    value.setTextColor(ink(R.color.op_primary));
    value.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
    value.setSingleLine(true);
    value.setSelectAllOnFocus(true);
    value.setBackground(null);
    value.setIncludeFontPadding(false);
    value.setPadding(Views.dp(this, 8), Views.dp(this, 6), Views.dp(this, 2), Views.dp(this, 6));
    value.setMinWidth(Views.dp(this, 44));
    value.setContentDescription(Lang.f(a11yValueKey, GlassOpacity.label(saved)));
    pill.addView(value, new LinearLayout.LayoutParams(-2, -2));
    TextView unit = new TextView(this);
    unit.setText("%");
    unit.setTextSize(Views.BODY + 1);
    unit.setTypeface(Views.medium());
    unit.setTextColor(ink(R.color.op_primary));
    unit.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    pill.addView(unit, new LinearLayout.LayoutParams(-2, -2));
    head.addView(pill, new LinearLayout.LayoutParams(-2, -2));
    LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
    hp.setMargins(0, Views.dp(this, first ? 10 : 0), 0, Views.dp(this, 2));
    card.addView(head, hp);

    final SeekBar bar = new SeekBar(this);
    Views.styleGlassSlider(this, bar, saved, GlassOpacity.MAX);
    bar.setContentDescription(Lang.f(a11ySliderKey, GlassOpacity.label(saved)));
    LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2);
    bp.setMargins(0, 0, 0, 0);
    card.addView(bar, bp);

    LinearLayout ends = new LinearLayout(this);
    ends.setOrientation(LinearLayout.HORIZONTAL);
    TextView opaque = new TextView(this);
    opaque.setText(Lang.t("glass_endpoint_opaque"));
    opaque.setTextSize(Views.CAPTION);
    opaque.setTextColor(ink(R.color.op_text_muted));
    ends.addView(opaque, new LinearLayout.LayoutParams(0, -2, 1f));
    TextView clear = new TextView(this);
    clear.setText(Lang.t("glass_endpoint_clear"));
    clear.setTextSize(Views.CAPTION);
    clear.setTextColor(ink(R.color.op_text_muted));
    clear.setGravity(Gravity.END);
    ends.addView(clear, new LinearLayout.LayoutParams(0, -2, 1f));
    LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(-1, -2);
    ep.setMargins(0, 0, 0, Views.dp(this, 2));
    card.addView(ends, ep);

    // v1.2.9: the last value applied by any control (slider, stepper, keypad, picker) and a
    // re-entry guard so writing the field text from a value does not trigger validation again.
    final int[] applied = {GlassOpacity.clamp(saved)};
    final boolean[] syncing = {false};

    // Inline range error under the stepper row (polite live region so TalkBack reads it).
    final TextView error = new TextView(this);
    error.setTextSize(Views.CAPTION);
    error.setTextColor(ink(R.color.op_danger));
    error.setVisibility(View.GONE);
    error.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);

    bar.setOnSeekBarChangeListener(
        new SeekBar.OnSeekBarChangeListener() {
          private void apply(int progress, boolean persist) {
            int pct = GlassOpacity.clamp(progress);
            applied[0] = pct;
            // A valid apply (slider, stepper, picker, accessibility) replaces any pending draft.
            setGlassDraft(dock, null);
            syncing[0] = true;
            String text = String.valueOf(pct);
            if (!value.getText().toString().equals(text)) value.setText(text);
            syncing[0] = false;
            error.setVisibility(View.GONE);
            value.setTextColor(ink(R.color.op_primary));
            value.setContentDescription(Lang.f(a11yValueKey, GlassOpacity.label(pct)));
            bar.setContentDescription(Lang.f(a11ySliderKey, GlassOpacity.label(pct)));
            if (dock) {
              if (persist) LiquidGlassDrawable.saveDockPercent(MainActivity.this, pct);
              // Dock channel only: capsule bar + selection pill + blur backdrop. Cards untouched.
              LiquidGlassDrawable.previewDockTransparency(pct);
              GlassDock.previewTransparency(pct);
            } else {
              if (persist) LiquidGlassDrawable.saveCardPercent(MainActivity.this, pct);
              // Card channel only: card surfaces. Dock and dialogs untouched.
              LiquidGlassDrawable.previewCardTransparency(pct);
            }
          }

          @Override
          public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
            // Real-time preview + save while dragging (and when the system restores accessibility
            // adjustments, which arrive with fromUser=false).
            apply(progress, true);
          }

          @Override
          public void onStartTrackingTouch(SeekBar seekBar) {}

          @Override
          public void onStopTrackingTouch(SeekBar seekBar) {
            apply(seekBar.getProgress(), true);
          }
        });

    // One place that shows the inline range error ("잘못된 값입니다 (허용 범위: 0~100%).").
    final java.util.function.Consumer<String> showError =
        message -> {
          error.setText(message);
          error.setVisibility(View.VISIBLE);
          value.setTextColor(ink(R.color.op_danger));
          error.announceForAccessibility(message);
        };
    final Runnable clearError =
        () -> {
          error.setVisibility(View.GONE);
          value.setTextColor(ink(R.color.op_primary));
        };
    // v1.3.0: rebuild the inline range error for a restored draft (same rule, active language);
    // the draft is shown but never applied because only INPUT_OK values reach the slider/save.
    if (draft != null && draft.showError()) {
      showError.accept(Lang.f(draft.errorKey(), Lang.t("num_range_percent")));
    }
    final java.util.function.Consumer<Boolean> commitText =
        announceEmpty -> {
          String raw = value.getText().toString();
          int result = GlassOpacity.validateInput(raw);
          if (result == GlassOpacity.INPUT_OK) {
            clearError.run();
            setGlassDraft(dock, null);
            int pct = GlassOpacity.inputValue(raw);
            if (pct != applied[0]) bar.setProgress(pct);
            // Normalize e.g. "050" → "50" once the entry is committed (Done / focus loss).
            syncing[0] = true;
            String canon = String.valueOf(applied[0]);
            if (!value.getText().toString().equals(canon)) value.setText(canon);
            syncing[0] = false;
          } else if (result == GlassOpacity.INPUT_EMPTY && !announceEmpty) {
            clearError.run();
          } else {
            setGlassDraft(dock, GlassOpacity.Draft.of(raw));
            showError.accept(
                Lang.f(GlassOpacity.inputErrorKey(result), Lang.t("num_range_percent")));
          }
        };

    value.addTextChangedListener(
        new TextWatcher() {
          @Override
          public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

          @Override
          public void onTextChanged(CharSequence s, int start, int before, int count) {}

          @Override
          public void afterTextChanged(Editable s) {
            if (syncing[0]) return;
            String raw = s == null ? "" : s.toString();
            int result = GlassOpacity.validateInput(raw);
            if (result == GlassOpacity.INPUT_OK) {
              clearError.run();
              setGlassDraft(dock, null);
              int pct = GlassOpacity.inputValue(raw);
              if (pct != applied[0]) bar.setProgress(pct);
            } else if (result == GlassOpacity.INPUT_EMPTY) {
              // Mid-edit: no error while the field is momentarily empty; the blank draft is kept.
              clearError.run();
              setGlassDraft(dock, GlassOpacity.Draft.of(raw));
            } else {
              // Out of range (e.g. 150) or not a number: show the range error, apply nothing.
              setGlassDraft(dock, GlassOpacity.Draft.of(raw));
              showError.accept(
                  Lang.f(GlassOpacity.inputErrorKey(result), Lang.t("num_range_percent")));
            }
          }
        });
    value.setOnEditorActionListener(
        (v, actionId, event) -> {
          if (actionId != EditorInfo.IME_ACTION_DONE) return false;
          commitText.accept(true);
          InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
          if (imm != null) imm.hideSoftInputFromWindow(value.getWindowToken(), 0);
          return true;
        });
    value.setOnFocusChangeListener(
        (v, hasFocus) -> {
          if (hasFocus) return;
          // v1.3.1 audit: page rebuild (render) clears focus while still attached; never commit
          // or reset the draft for that, only for a real user focus change.
          if (rebuildingPage || !v.isAttachedToWindow()) return; // page rebuild, not a user commit
          String raw = value.getText().toString();
          int result = GlassOpacity.validateInput(raw);
          if (result == GlassOpacity.INPUT_OK) {
            commitText.accept(false);
          } else if (result == GlassOpacity.INPUT_EMPTY) {
            // Empty on leave: restore the last applied number instead of keeping a blank field.
            setGlassDraft(dock, null);
            syncing[0] = true;
            value.setText(String.valueOf(applied[0]));
            syncing[0] = false;
            clearError.run();
          } else {
            // Invalid text stays visible with its error (not applied) so it can be corrected.
            setGlassDraft(dock, GlassOpacity.Draft.of(raw));
            showError.accept(
                Lang.f(GlassOpacity.inputErrorKey(result), Lang.t("num_range_percent")));
          }
        });

    // v1.2.9: [−] / [고르기] / [+] stepper row — one horizontal row even in a narrow window.
    LinearLayout steps = new LinearLayout(this);
    steps.setOrientation(LinearLayout.HORIZONTAL);
    LinearLayout.LayoutParams stp = new LinearLayout.LayoutParams(-1, -2);
    stp.setMargins(0, Views.dp(this, 6), 0, 0);
    card.addView(steps, stp);
    final java.util.function.IntConsumer stepBy =
        delta -> {
          int next = GlassOpacity.step(applied[0], delta);
          if (next != applied[0]) {
            bar.setProgress(next);
          } else {
            // At the 0 / 100 edge: still replace a pending blank/invalid entry with the applied value.
            setGlassDraft(dock, null);
            clearError.run();
            syncing[0] = true;
            String canon = String.valueOf(applied[0]);
            if (!value.getText().toString().equals(canon)) value.setText(canon);
            syncing[0] = false;
          }
        };
    Button dec = Views.button(steps, "\u2212", () -> stepBy.accept(-GlassOpacity.STEP));
    dec.setContentDescription(Lang.f("a11y_num_dec", labelText));
    Button pick =
        Views.button(
            steps,
            Lang.t("num_pick_btn"),
            () ->
                openPercentPicker(
                    labelText,
                    applied[0],
                    picked -> {
                      setGlassDraft(dock, null);
                      clearError.run();
                      if (picked != applied[0]) {
                        bar.setProgress(picked);
                      } else {
                        syncing[0] = true;
                        String canon = String.valueOf(applied[0]);
                        if (!value.getText().toString().equals(canon)) value.setText(canon);
                        syncing[0] = false;
                      }
                    }));
    pick.setContentDescription(Lang.f("a11y_num_pick", labelText));
    Button inc = Views.button(steps, "+", () -> stepBy.accept(GlassOpacity.STEP));
    inc.setContentDescription(Lang.f("a11y_num_inc", labelText));

    card.addView(error, new LinearLayout.LayoutParams(-1, -2));
  }

  /**
   * v1.2.9 (unified numeric field): 0–100 % wheel picker for one transparency field. The wheel's
   * number can be tapped and typed on the keypad (NumberPicker's own editable text); both that
   * field and [확인] use GlassOpacity.validateInput, so an out-of-range entry (e.g. 150) shows
   * "잘못된 값입니다 (허용 범위: 0~100%)." at once and [확인] never applies it until it is fixed.
   */
  private void openPercentPicker(
      String titleText, int current, java.util.function.IntConsumer onPicked) {
    if (!alive()) return;
    final Dialog dialog = new Dialog(this);
    dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
    LinearLayout box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    box.setBackground(LiquidGlassDrawable.dialog(this));
    int pad = Views.dp(this, 28);
    box.setPadding(pad, pad, pad, pad);

    TextView title = new TextView(this);
    title.setText(titleText);
    title.setTextSize(Views.TITLE);
    title.setTypeface(Views.medium());
    title.setTextColor(ink(R.color.op_text));
    box.addView(title);

    final NumberPicker picker = new NumberPicker(this);
    picker.setMinValue(GlassOpacity.MIN);
    picker.setMaxValue(GlassOpacity.MAX);
    picker.setValue(GlassOpacity.clamp(current));
    picker.setWrapSelectorWheel(false);
    picker.setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);
    picker.setContentDescription(Lang.f("a11y_num_picker", titleText, GlassOpacity.label(current)));
    LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-1, Views.dp(this, 168));
    pp.setMargins(0, Views.dp(this, 10), 0, 0);
    box.addView(picker, pp);

    Views.caption(box, Lang.f("num_picker_hint", Lang.t("num_range_percent")));

    final TextView error = new TextView(this);
    error.setTextSize(Views.CAPTION);
    error.setTextColor(ink(R.color.op_danger));
    error.setVisibility(View.GONE);
    error.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
    box.addView(error, new LinearLayout.LayoutParams(-1, -2));

    // The NumberPicker's own editable number field (platform internal EditText). Typing there is
    // validated live with the same rule, so "150" shows the range error instead of being clamped.
    final EditText input = Views.numberPickerInput(picker);
    if (input != null) {
      input.addTextChangedListener(
          new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
              String raw = s == null ? "" : s.toString();
              int result = GlassOpacity.validateInput(raw);
              if (result == GlassOpacity.INPUT_EMPTY) {
                error.setVisibility(View.GONE);
                input.setTextColor(ink(R.color.op_primary));
                return;
              }
              showPickerValidation(result, error, input, result != GlassOpacity.INPUT_OK);
            }
          });
      // v1.3.0 numeric audit: NumberPicker's own focus listener silently clamps an invalid entry
      // (e.g. 150 → 100) when the field loses focus (screen off, app switch). Keep the invalid
      // text and its range error instead — a rejected value is never applied or clamped.
      final View.OnFocusChangeListener inner = input.getOnFocusChangeListener();
      input.setOnFocusChangeListener(
          (v, hasFocus) -> {
            if (!hasFocus && v.isAttachedToWindow()) {
              String raw = input.getText().toString();
              int result = GlassOpacity.validateInput(raw);
              if (result != GlassOpacity.INPUT_OK && result != GlassOpacity.INPUT_EMPTY) {
                showPickerValidation(result, error, input, true);
                return; // skip NumberPicker's clamping validator for a rejected entry
              }
            }
            if (inner != null) inner.onFocusChange(v, hasFocus);
          });
    }

    LinearLayout row = Views.actions(box);
    Views.button(row, Lang.t("num_cancel_btn"), dialog::dismiss);
    Button ok = Views.primaryButton(row, Lang.t("num_confirm_btn"), () -> {});
    ok.setOnClickListener(
        v -> {
          int result;
          int picked;
          if (input != null) {
            String raw = input.getText().toString();
            result = GlassOpacity.validateInput(raw);
            picked = GlassOpacity.inputValue(raw);
          } else {
            result = GlassOpacity.INPUT_OK;
            picked = picker.getValue();
          }
          if (!showPickerValidation(result, error, input, true)) {
            Toast.makeText(MainActivity.this, error.getText(), Toast.LENGTH_SHORT).show();
            return; // never apply an empty / out-of-range value
          }
          onPicked.accept(GlassOpacity.clamp(picked));
          dialog.dismiss();
        });

    dialog.setContentView(box);
    Window w = dialog.getWindow();
    if (w != null) {
      w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
      int width =
          Math.min(
              Views.dp(this, 520),
              getResources().getDisplayMetrics().widthPixels - Views.dp(this, 32));
      w.setLayout(Math.max(1, width), WindowManager.LayoutParams.WRAP_CONTENT);
    }
    dialog.show();
  }

  /**
   * Shows or clears the picker dialog's range error; returns true when {@code result} is valid.
   * Out-of-range / non-numeric text shows "잘못된 값입니다 (허용 범위: 0~100%)." (inline, danger
   * tone) and is never applied; an empty field asks for a value.
   */
  private boolean showPickerValidation(
      int result, TextView error, EditText input, boolean announce) {
    if (result == GlassOpacity.INPUT_OK) {
      error.setVisibility(View.GONE);
      if (input != null) input.setTextColor(ink(R.color.op_primary));
      return true;
    }
    String msg = Lang.f(GlassOpacity.inputErrorKey(result), Lang.t("num_range_percent"));
    error.setText(msg);
    error.setVisibility(View.VISIBLE);
    if (input != null) input.setTextColor(ink(R.color.op_danger));
    if (announce) error.announceForAccessibility(msg);
    return false;
  }

  // ---------------------------------------------------------------- ICON (v0.2.1)

  private void buildIconCard(LinearLayout card) {
    // v1.1.8: 5 icon cells are ~54 dp wide at 360 dp (2 dp row margin + 2 dp padding per side),
    // narrower than the widest 12 sp icon label (Thai "ไทเทเนียม" ≈ 96 dp, Russian "Фиолетовый"
    // ≈ 74 dp, Japanese "バイオレット" ≈ 72 dp), which cut the single-line label. Narrow windows
    // below 620 dp (a 5-up cell at 600 dp is still 93.6 dp) use 3 columns per row (3 + 2 with
    // an empty spacer so all cells keep the same width); full-width screens keep the 5-up row.
    final int columns =
        NarrowLayout.iconColumns(getResources().getConfiguration().screenWidthDp);
    final java.util.List<IconChoice.Option> options = IconChoice.options();
    for (int start = 0; start < options.size(); start += columns) {
      LinearLayout row = new LinearLayout(this);
      row.setOrientation(LinearLayout.HORIZONTAL);
      LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
      rp.setMargins(0, Views.dp(this, start == 0 ? 6 : 4), 0, 0);
      card.addView(row, rp);
      int end = Math.min(start + columns, options.size());
      for (int i = start; i < end; i++) {
        final IconChoice.Option option = options.get(i);
        final boolean selected = option.id.equals(iconChoice);
        Views.iconChoiceCell(
            row,
            iconPreviewRes(option.id),
            option.label(),
            selected,
            () -> onIconChoice(option.id));
      }
      // Keep the last row's cells the same width as the full rows.
      for (int i = end - start; i < columns; i++) {
        row.addView(new View(this), new LinearLayout.LayoutParams(0, -2, 1f));
      }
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
  private void buildLanguageCard(LinearLayout card) {
    final String saved = Languages.saved(this);
    // v1.2.2: Auto always gets its own full-width vertical row (like THEME's Auto), so a long
    // label such as Thai "อัตโนมัติ (ภาษาของอุปกรณ์)" wraps to 2 lines on narrow AND wide screens
    // instead of being ellipsized in a half-width Views.actions cell at ≥600 dp.
    LinearLayout autoRow = new LinearLayout(this);
    autoRow.setOrientation(LinearLayout.VERTICAL);
    autoRow.setPadding(Views.dp(this, 3), 0, Views.dp(this, 3), 0);
    LinearLayout.LayoutParams arp = new LinearLayout.LayoutParams(-1, -2);
    arp.setMargins(0, Views.dp(this, 8), 0, 0);
    card.addView(autoRow, arp);
    Views.langChoiceCell(
        autoRow,
        Lang.t("lang_auto"),
        Lang.AUTO.equals(saved),
        () -> onLanguageChoice(Lang.AUTO));
    final List<String> supported = Lang.SUPPORTED;
    final int columns =
        NarrowLayout.languageColumns(getResources().getConfiguration().screenWidthDp);
    for (int start = 0; start < supported.size(); start += columns) {
      LinearLayout row = new LinearLayout(this);
      row.setOrientation(LinearLayout.HORIZONTAL);
      LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
      rp.setMargins(0, Views.dp(this, 12), 0, 0);
      card.addView(row, rp);
      for (int i = start; i < start + columns && i < supported.size(); i++) {
        final String code = supported.get(i);
        Views.langChoiceCell(
            row, Lang.displayName(code), code.equals(saved), () -> onLanguageChoice(code));
      }
      // Keep the last row's cells the same width as the full rows.
      for (int i = Math.min(start + columns, supported.size()) - start; i < columns; i++) {
        row.addView(new View(this), new LinearLayout.LayoutParams(0, -2, 1f));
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
    if (diagLastMs > 0L && status != null) {
      diagPlan = PathDiagnosis.evaluate(diagTile, diagBar, status, checkEnv());
    }
    WatcherService.refreshNotification(this);
  }

  // ---------------------------------------------------------------- GUIDE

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
      boolean copied = copyToClipboard(link.url);
      Toast.makeText(
              this,
              Lang.t(copied ? "guide_link_unavailable_toast" : "guide_ps_copy_failed"),
              Toast.LENGTH_LONG)
          .show();
    }
  }

  /**
   * v1.2.9 (candidate 2): opens the update card's release page in the external browser. Only an
   * https GitHub URL that passed GuideLinks.isWebUrl + AppUpdater.isAllowedCheckUrl is opened;
   * if no browser handles it, the address is copied to the clipboard with the guide-link toast.
   */
  private void openReleasePage(final String url) {
    if (!GuideLinks.isWebUrl(url) || !AppUpdater.isAllowedCheckUrl(url)) return;
    try {
      Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
      i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      startActivity(i);
    } catch (RuntimeException e) {
      boolean copied = copyToClipboard(url);
      Toast.makeText(
              this,
              Lang.t(copied ? "guide_link_unavailable_toast" : "guide_ps_copy_failed"),
              Toast.LENGTH_LONG)
          .show();
    }
  }

  /**
   * v1.3.4: shares the verified release page address with another app (ACTION_SEND chooser).
   * Only an https GitHub release page of this repository (the same rule as [릴리스 페이지 열기])
   * is shared; when no share target can be opened, the address is copied to the clipboard.
   */
  private void shareReleasePage(final String url) {
    if (!GuideLinks.isWebUrl(url) || !AppUpdater.isAllowedReleasePageUrl(url)) return;
    try {
      Intent send = new Intent(Intent.ACTION_SEND);
      send.setType("text/plain");
      send.putExtra(Intent.EXTRA_TEXT, url);
      startActivity(Intent.createChooser(send, Lang.t("update_share_chooser")));
    } catch (RuntimeException e) {
      // v1.3.8 audit: the old fallback said a browser could not be opened — it is the share
      // sheet that failed, so the shared share-fallback text is used instead.
      boolean copied = copyToClipboard(url);
      Toast.makeText(
              this,
              Lang.t(copied ? "share_unavailable_copied" : "share_unavailable_failed"),
              Toast.LENGTH_LONG)
          .show();
    }
  }

  /**
   * Copies plain text (a guide URL or the PowerShell command) to the system clipboard.
   *
   * <p>v1.3.5 audit: a null or empty text is refused before touching the clipboard (the old
   * code still returned true after setting an empty clip, so the caller showed a "copied"
   * toast even though nothing usable was copied). A missing ClipboardManager, a null ClipData
   * or any RuntimeException (e.g. SecurityException on a restricted ROM) returns false.
   */
  private boolean copyToClipboard(String text) {
    if (text == null || text.isEmpty()) return false;
    try {
      ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
      if (cm == null) return false;
      ClipData clip = ClipData.newPlainText("PadCTS", text);
      if (clip == null) return false;
      cm.setPrimaryClip(clip);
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

  // ---------------------------------------------------------------- BACKGROUND SETTINGS (v1.2)

  /**
   * BACKGROUND card (v1.2): one-tap shortcuts to the ColorOS settings that keep the watcher alive
   * — battery optimisation exemption, auto-start / background activity management and this app's
   * system App info screen. Every intent is started defensively and falls back to App info, so a
   * missing or permission-guarded ColorOS activity can never crash the screen.
   */
  private void buildBackgroundCard(LinearLayout card) {
    Views.caption(card, batteryOptimizationStateText());
    // v1.2.2: the three shortcuts share one tidy full-width button group with even spacing and
    // a clear hierarchy — battery-optimisation exemption (the main action) is filled primary,
    // auto-start and App info are tonal. Long 6-language labels wrap inside the group.
    LinearLayout shortcuts = new LinearLayout(this);
    shortcuts.setOrientation(LinearLayout.VERTICAL);
    LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
    sp.setMargins(0, Views.dp(this, 6), 0, Views.dp(this, 2));
    card.addView(shortcuts, sp);
    Button batteryBtn =
        Views.primaryButton(
            shortcuts, Lang.t("bg_battery_btn"), () -> openBatteryOptimizationSettings());
    styleShortcutButton(batteryBtn);
    Button autostartBtn =
        Views.button(shortcuts, Lang.t("bg_autostart_btn"), () -> openAutoStartSettings());
    styleShortcutButton(autostartBtn);
    Button appInfoBtn = Views.button(shortcuts, Lang.t("bg_appinfo_btn"), () -> openAppDetails());
    styleShortcutButton(appInfoBtn);
    Views.caption(card, Lang.t("bg_caption"));
  }

  /** Consistent multi-line label handling for the BACKGROUND card's long shortcut buttons. */
  private void styleShortcutButton(Button b) {
    b.setSingleLine(false);
    b.setMaxLines(3);
    b.setEllipsize(TextUtils.TruncateAt.END);
    b.setGravity(Gravity.CENTER);
  }

  /** Reads PowerManager (no permission needed) to state whether PadCTS is exempt; honest on failure. */
  private String batteryOptimizationStateText() {
    try {
      PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
      if (pm != null) {
        boolean ignoring = pm.isIgnoringBatteryOptimizations(getPackageName());
        return Lang.t(ignoring ? "bg_battery_state_on" : "bg_battery_state_off");
      }
    } catch (RuntimeException ignored) {
      // Fall through to the honest unknown message.
    }
    return Lang.t("bg_battery_state_unknown");
  }

  /**
   * Opens the system battery-optimisation list (no extra permission; see BackgroundSettings).
   * On failure it falls back to this app's App info screen with a clear toast.
   */
  private void openBatteryOptimizationSettings() {
    try {
      Intent i = new Intent(BackgroundSettings.ACTION_BATTERY_OPTIMIZATION);
      if (!startExternalSettings(i)) openAppDetailsFallback();
    } catch (RuntimeException e) {
      openAppDetailsFallback();
    }
  }

  /**
   * Walks the known ColorOS / OxygenOS auto-start activities in order and opens the first one the
   * system lets us start. ActivityNotFoundException and SecurityException (ColorOS guards some
   * OPlus components with a signature permission) are caught per candidate; when none opens, the
   * App info screen is shown with a toast explaining where to allow battery / auto-start.
   */
  private void openAutoStartSettings() {
    for (String[] target : BackgroundSettings.autostartCandidates()) {
      try {
        Intent i = new Intent();
        i.setComponent(new ComponentName(target[0], target[1]));
        if (startExternalSettings(i)) return;
      } catch (RuntimeException ignored) {
        // Malformed / refused component: try the next candidate.
      }
    }
    openAppDetailsFallback();
  }

  /** Starts an external settings intent safely; never throws to the caller. */
  private boolean startExternalSettings(Intent i) {
    try {
      i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      startActivity(i);
      return true;
    } catch (ActivityNotFoundException e) {
      return false;
    } catch (RuntimeException e) {
      return false;
    }
  }

  /** Fallback after a background settings screen could not be opened: App info + explanatory toast. */
  private void openAppDetailsFallback() {
    if (tryOpenAppDetails()) {
      Toast.makeText(this, Lang.t("bg_fallback_toast"), Toast.LENGTH_LONG).show();
    } else {
      Toast.makeText(this, Lang.t("bg_open_failed"), Toast.LENGTH_LONG).show();
    }
  }

  /** Opens this app's system App info screen; returns false when no handler exists. */
  private boolean tryOpenAppDetails() {
    try {
      Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
      i.setData(Uri.parse("package:" + getPackageName()));
      i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      startActivity(i);
      return true;
    } catch (RuntimeException e) {
      return false;
    }
  }

  // ---------------------------------------------------------------- UPDATE (v1.0.0)

  /** UPDATE accordion body: auto/manual check status, verified download and the install screen entry. */
  private void buildUpdateCard(LinearLayout card) {
    // v1.2: ON/OFF for the launch popup (default ON). OFF keeps the manual [업데이트 확인] button.
    Views.toggleRow(
        card,
        Lang.t("update_popup_title"),
        Lang.t("update_popup_caption"),
        UpdateCenter.popupEnabled(this),
        (buttonView, isChecked) -> UpdateCenter.setPopupEnabled(this, isChecked));

    if (updateChecking || updateBusy) {
      // v1.3.13: while downloading, the row shows the live progress line (45% · 621 KB / 1.39 MB)
      // even after a recreate — UpdateCenter keeps the progress snapshot in memory.
      final String busyStart =
          updateBusy && UpdateCenter.isDownloadInFlight()
              ? UpdateCenter.downloadProgressText()
              : (updateBusyText == null || updateBusyText.isEmpty()
                  ? Lang.t("update_checking")
                  : updateBusyText);
      updateBusyView = addBusyRow(card, busyStart);
      updateBusyView.setContentDescription(busyStart);
      // v1.3.14: the horizontal progress bar sits right under the progress row — determinate
      // 0..100 from UpdateProgress.percent, indeterminate while the total is unknown, hidden
      // while there is no in-flight download or it is being cancelled.
      if (updateBusy && UpdateCenter.isDownloadInFlight()) {
        // v1.3.15: polite live region on the progress row; the initial contentDescription above
        // already states the current progress, so the first announcement waits for a new bucket.
        updateBusyView.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        updateAnnounceBucket = UpdateCenter.downloadAnnounceBucket();
        updateProgressBar = addUpdateProgressBar(card);
        applyUpdateProgressBar();
      }
    }
    // v1.3.12: while a download (or its retry pause) runs, [다운로드 취소] interrupts the worker.
    // The download stops at once (InterruptedException in the retry pause), removes its .part
    // and leaves any earlier verified APK untouched.
    if (updateBusy && UpdateCenter.isDownloadInFlight()) {
      LinearLayout cancelRow = Views.actions(card);
      Button cancelBtn =
          Views.button(
              cancelRow, Lang.t("update_download_cancel_btn"), this::cancelUpdateDownload);
      cancelBtn.setContentDescription(Lang.t("update_download_cancel_btn"));
    }
    if (updateNotice != null && !updateNotice.isEmpty()) {
      LinearLayout noticeBox =
          Views.callout(
              card,
              updateNoticeError ? Views.Tone.WARNING : Views.Tone.SUCCESS,
              Lang.t(updateNoticeError ? "problem_title" : "done_title"),
              updateNotice);
      // v1.3.15: the result callout is a polite live region so TalkBack reads the download
      // outcome (installed / canceled / failed) when the busy row disappears.
      TextView noticeBody = Views.calloutBody(noticeBox);
      if (noticeBody != null) {
        noticeBody.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
      }
    }

    String cur = "v" + UpdateCenter.currentVersion(this);
    long last = UpdateCenter.lastCheckedMs(this);
    String latest = UpdateCenter.latestVersion(this);
    String err = UpdateCenter.lastError(this);
    final SharedPreferences uiPrefs = getSharedPreferences("ui", MODE_PRIVATE);
    final SharedPreferences shaPrefs = getSharedPreferences("ui", MODE_PRIVATE);
    final boolean hasNewVersion = UpdateCenter.available(this) && !latest.isEmpty();
    // v1.3.18 (PadGuard v0.3.9 parity): record-area compression — when BOTH the check history and
    // the download history hold 3+ records the two blocks fold into one summary line and a
    // [기록 펼치기] toggle so the update card stays short on 360 dp / 600 dp. The open state lives
    // in the "ui" prefs (update_records_open) and is dropped once a side falls below 3 records.
    final List<UpdateHistory.Record> checkHistoryAll = UpdateCenter.checkHistory(this);
    final List<DownloadHistory.Record> downloadHistoryAll = UpdateCenter.downloadHistory(this);
    final boolean recordsCompressible =
        UpdateHistory.recordsCompressible(checkHistoryAll, downloadHistoryAll);
    if (!recordsCompressible && uiPrefs.contains(KEY_UPDATE_RECORDS_OPEN)) {
      uiPrefs.edit().remove(KEY_UPDATE_RECORDS_OPEN).apply();
    }
    final boolean recordsExpanded =
        recordsCompressible && safeBoolPref(uiPrefs, KEY_UPDATE_RECORDS_OPEN, false);
    final boolean recordsCompressed = recordsCompressible && !recordsExpanded;
    // v1.3.5 audit + v1.3.6 (PayCal v0.5.0 cross-patch): pref hygiene — the remembered
    // release-notes toggle and its version marker only mean something while a newer release is
    // known. Once that release is installed (no newer version), both are dropped so the next
    // release starts collapsed again. contains() cleans any stale value regardless of its type.
    if (!hasNewVersion
        && (uiPrefs.contains(KEY_UPDATE_NOTES_OPEN) || uiPrefs.contains(KEY_UPDATE_NOTES_VERSION))) {
      uiPrefs.edit().remove(KEY_UPDATE_NOTES_OPEN).remove(KEY_UPDATE_NOTES_VERSION).apply();
    }
    if (last <= 0L) {
      Views.body(card, Lang.t("update_never_checked"));
    } else {
      // v1.3.8 audit (NextStop v0.1.27 parity): when the last check failed, never print "you're on
      // the latest version" from a latest version left over by an earlier successful check — the
      // failure and its cleaned reason come first.
      final boolean lastOk = UpdateCenter.lastCheckOk(this);
      if (UpdateCenter.available(this) && !latest.isEmpty()) {
        Views.body(card, Lang.f("update_available", "v" + latest, cur));
      } else if (lastOk && !latest.isEmpty()) {
        Views.body(card, Lang.f("update_up_to_date", cur));
      } else if (!lastOk || !err.isEmpty()) {
        Views.body(card, Lang.f("update_failed", cleanUpdateError(err)));
      } else if (!latest.isEmpty()) {
        Views.body(card, Lang.f("update_up_to_date", cur));
      }
      Views.caption(card, Lang.f("update_last_checked", formatCheckTime(last)));
      // v1.3.7 (SmoothOS v0.4.6 · PadRemote v0.1.24 · PadFont v1.3.5 · NextStop v0.1.26
      // cross-patch): the last three check results — success/failure · time · classified reason
      // (HTTP 403 · offline · timed out …), with a count-checked [기록 비우기] button.
      // v1.3.8: one summary line with the success/failure counts and each failure reason count
      // (next action for the newest failure beside it), plus the [기록 비우기] button.
      List<UpdateHistory.Record> checkHistory = checkHistoryAll;
      // v1.3.13 audit (PadFont v1.3.10 · SmoothOS v0.5.2 cross-patch): an empty-history render no
      // longer deletes the remembered filter chip — the saved selection must survive until the
      // next check fills the history. Only the explicit [기록 비우기] clears the filter pref.
      // No chips are drawn while the history is empty (the block below is skipped).
      // v1.3.18: while the record area is compressed (both histories 3+), the summary + toggle
      // replace both blocks.
      if (recordsCompressed) {
        String recordsSummary = UpdateHistory.recordsSummary(checkHistoryAll, downloadHistoryAll);
        if (!recordsSummary.isEmpty()) Views.caption(card, recordsSummary);
        Button recordsToggle =
            Views.button(
                Views.actions(card),
                UpdateHistory.recordsToggleLabel(false),
                () -> {
                  uiPrefs.edit().putBoolean(KEY_UPDATE_RECORDS_OPEN, true).apply();
                  render();
                });
        recordsToggle.setContentDescription(
            UpdateHistory.recordsToggleA11y(checkHistoryAll, downloadHistoryAll, false));
      }
      if (!recordsCompressed && !checkHistory.isEmpty()) {
        Views.caption(card, Lang.f("update_history_title", checkHistory.size()));
        // v1.3.11: one-line recent success rate — 최근 5건 중 성공 3건 (60%).
        String successRate = UpdateHistory.successRateLine(checkHistory);
        if (!successRate.isEmpty()) Views.caption(card, successRate);
        String summary = UpdateHistory.summaryLine(checkHistory);
        if (!summary.isEmpty()) Views.caption(card, summary);
        // v1.3.9 (v1.3.8 next candidate 2): 전체/성공/실패 filter chips — shown only when there is
        // history, kept in the ui prefs across rotation/theme/language changes and reset to 전체
        // when the history is cleared. They flow onto a second line in a 360 dp window.
        // v1.3.10: each chip also shows its count (전체 5 · 성공 3 · 실패 2) via UpdateHistory.chipLabel.
        // v1.3.22 (PayCal v0.6.6 parity): effectiveFilter keeps 전체·성공·실패 as chosen and returns
        // a failure-class filter whose records rotated out to 전체 (no orphan chip); the five
        // failure-class chips follow the three basic ones for classes with records in the window.
        final String savedCheckFilter = safeStringPref(uiPrefs, KEY_UPDATE_HISTORY_FILTER);
        final String currentFilter = UpdateHistory.effectiveFilter(savedCheckFilter, checkHistory);
        if (!currentFilter.equals(UpdateHistory.normalizeFilter(savedCheckFilter))) {
          uiPrefs.edit().putString(KEY_UPDATE_HISTORY_FILTER, UpdateHistory.FILTER_ALL).apply();
        }
        ViewGroup filterRow = Views.chipFlow(this);
        for (String f : UpdateHistory.FILTERS) {
          TextView chip =
              Views.filterChip(
                  this,
                  UpdateHistory.chipLabel(f, checkHistory),
                  f.equals(currentFilter),
                  () -> {
                    if (f.equals(
                        UpdateHistory.normalizeFilter(
                            safeStringPref(uiPrefs, KEY_UPDATE_HISTORY_FILTER)))) return;
                    uiPrefs.edit().putString(KEY_UPDATE_HISTORY_FILTER, f).apply();
                    pendingChipFocusTag = "check-chip:" + f;
                    render();
                  });
          chip.setTag("check-chip:" + f);
          filterRow.addView(chip);
        }
        for (String f : UpdateHistory.visibleCategoryFilters(checkHistory, currentFilter)) {
          // v1.3.25 (SmoothOS v0.6.4 · PadRemote v0.1.41 parity): tapping the selected failure-class
          // chip again clears it back to 전체 (toggleSelection); the three basic chips keep plain
          // selection. The rebuilt chip receives focus so TalkBack stays on the row.
          TextView chip =
              Views.filterChip(
                  this,
                  UpdateHistory.chipLabel(f, checkHistory),
                  f.equals(currentFilter),
                  () -> {
                    String now =
                        UpdateHistory.normalizeFilter(
                            safeStringPref(uiPrefs, KEY_UPDATE_HISTORY_FILTER));
                    String next = UpdateHistory.toggleSelection(now, f);
                    if (next.equals(now)) return;
                    uiPrefs.edit().putString(KEY_UPDATE_HISTORY_FILTER, next).apply();
                    pendingChipFocusTag = "check-chip:" + next;
                    render();
                  });
          chip.setTag("check-chip:" + f);
          filterRow.addView(chip);
        }
        LinearLayout.LayoutParams filterParams = new LinearLayout.LayoutParams(-1, -2);
        filterParams.setMargins(0, Views.dp(this, Views.SPACE_TIGHT_DP), 0, 0);
        card.addView(filterRow, filterParams);
        // v1.3.13: one line of the selected filter's own statistics — success rate and average
        // check time in ms (성공률 67% · 평균 412 ms).
        String filterStats = UpdateHistory.filterStatsLine(currentFilter, checkHistory);
        if (!filterStats.isEmpty()) Views.caption(card, filterStats);
        List<UpdateHistory.Record> shownHistory = UpdateHistory.filter(checkHistory, currentFilter);
        if (shownHistory.isEmpty()) {
          Views.caption(card, UpdateHistory.emptyFilterText(currentFilter));
        }
        // v1.3.11: collapsible history — three or more shown rows collapse to the newest one and
        // expand on request. The open state lives in ui prefs open.update_history (whitelisted in
        // AccordionPrefs) and is dropped as soon as the full history can no longer collapse, so
        // the next history starts collapsed again.
        if (!UpdateHistory.collapsible(checkHistory) && uiPrefs.contains(KEY_UPDATE_HISTORY_OPEN)) {
          uiPrefs.edit().remove(KEY_UPDATE_HISTORY_OPEN).apply();
        }
        final boolean historyCollapsible = UpdateHistory.collapsible(shownHistory);
        final boolean historyExpanded =
            historyCollapsible && safeBoolPref(uiPrefs, KEY_UPDATE_HISTORY_OPEN, false);
        // v1.3.11 audit: a list shorter than the collapse threshold (e.g. a filter with 2 hits) is
        // always shown in full — passing the collapsed flag there would hide the second row with
        // no toggle to bring it back.
        List<UpdateHistory.Record> visibleHistory =
            UpdateHistory.visibleRecords(shownHistory, !historyCollapsible || historyExpanded);
        for (UpdateHistory.Record rec : visibleHistory) {
          final String recLine =
              "\u2022 " + UpdateHistory.line(rec, formatHistoryTime(rec.atMs));
          if (rec != null && !rec.ok) {
            // v1.3.11: tapping a failed line opens the token-masked failure-detail dialog.
            final String recTime = formatHistoryTime(rec.atMs);
            Views.detailRow(
                card,
                recLine,
                UpdateHistory.detailA11y(rec, recTime),
                () -> showUpdateHistoryDetail(rec, recTime));
          } else {
            Views.caption(card, recLine);
          }
        }
        // v1.3.8: a one-line next step for the newest failure (offline · HTTP 403 · timed out);
        // other reasons and successful checks show nothing extra.
        String nextAction = UpdateHistory.nextAction(checkHistory.get(0));
        // v1.3.25 (PadFont v1.3.22 · PadGuard v0.3.14 parity): when a failure-class filter is
        // chosen the callout shows that class's next step instead of the newest record's.
        String categoryNext = UpdateHistory.categoryNextAction(currentFilter);
        if (!categoryNext.isEmpty()) nextAction = categoryNext;
        // v1.3.10 audit: when the last check failed but its history write did not land, the
        // newest stored record can still be an older success — fall back to the last error so
        // the [다음 행동] callout is not lost.
        if (nextAction.isEmpty() && !lastOk) nextAction = UpdateHistory.nextAction(err);
        if (!nextAction.isEmpty()) {
          Views.callout(card, Views.Tone.WARNING, Lang.t("update_next_title"), nextAction);
        }
        LinearLayout historyRow = Views.actions(card);
        if (historyCollapsible) {
          Button historyToggle =
              Views.button(
                  historyRow,
                  UpdateHistory.toggleLabel(historyExpanded),
                  () -> {
                    uiPrefs
                        .edit()
                        .putBoolean(KEY_UPDATE_HISTORY_OPEN, !historyExpanded)
                        .apply();
                    render();
                  });
          historyToggle.setContentDescription(
              UpdateHistory.toggleA11y(shownHistory, historyExpanded));
        }
        Button clearHistory =
            Views.button(
                historyRow, Lang.t("update_history_clear_btn"), () -> confirmClearCheckHistory());
        clearHistory.setContentDescription(
            Lang.f("update_history_clear_a11y", checkHistory.size()));
      }
      // v1.3.9: [진단 복사] / [진단 공유] — one full-width column so the long Russian/Thai
      // labels never wrap inside a half-width cell at 360 dp and 600 dp (PadFont v1.3.6 rule).
      // v1.3.18: drawn outside the record-area compression gate so diagnostics stay reachable
      // while the two record blocks are folded into the summary line.
      // v1.3.19: [기록 요약] (PayCal v0.6.3 parity) opens one dialog with both record blocks' success
      // rate · average ms · counts · newest failure class and [복사]/[공유]; shown whenever either
      // history holds a record (even with no check history yet).
      if (!checkHistory.isEmpty() || !downloadHistoryAll.isEmpty()) {
        LinearLayout diagColumn = Views.buttonColumn(card);
        Button summaryBtn =
            Views.button(diagColumn, Lang.t("update_summary_btn"), this::showUpdateSummaryDialog);
        summaryBtn.setContentDescription(Lang.t("update_summary_btn_a11y"));
        if (!checkHistory.isEmpty()) {
          Button diagCopy =
              Views.button(diagColumn, Lang.t("update_diag_copy_btn"), this::copyUpdateDiagnostics);
          diagCopy.setContentDescription(Lang.t("update_diag_copy_a11y"));
          Button diagShare =
              Views.button(diagColumn, Lang.t("update_diag_share_btn"), this::shareUpdateDiagnostics);
          diagShare.setContentDescription(Lang.t("update_diag_share_a11y"));
        }
      }
    }

    // v1.3.0: latest release notes summary (AppUpdater.summarizeBody via summarizeLine) and the
    // APK asset size in decimal KB/MB/GB units — only when a newer release is actually known.
    if (hasNewVersion) {
      // v1.3.6 (PayCal v0.5.0 cross-patch): remember which release the toggle belongs to; a
      // different version always starts collapsed even if the previous notes were expanded.
      // Done before the notes text check so a release with empty notes still records its version.
      String notesVersion = safeStringPref(uiPrefs, KEY_UPDATE_NOTES_VERSION);
      if (!latest.equals(notesVersion)) {
        uiPrefs
            .edit()
            .remove(KEY_UPDATE_NOTES_OPEN)
            .putString(KEY_UPDATE_NOTES_VERSION, latest)
            .apply();
      }
      String body = UpdateCenter.latestBody(this);
      String notes = AppUpdater.summarizeLine(body, UPDATE_NOTES_MAX_CHARS);
      if (!notes.isEmpty()) {
        // v1.3.2: long release notes collapse to the one-line summary and expand on request;
        // the open state is kept in the ui prefs so a re-render or language switch keeps it.
        final boolean collapsible = AppUpdater.notesCollapsible(body);
        if (!collapsible) uiPrefs.edit().remove(KEY_UPDATE_NOTES_OPEN).apply();
        final boolean expanded = collapsible && safeBoolPref(uiPrefs, KEY_UPDATE_NOTES_OPEN, false);
        Views.body(
            card,
            Lang.f("update_notes_summary", expanded ? AppUpdater.notesFull(body) : notes));
        if (collapsible) {
          Views.button(
              Views.actions(card),
              Lang.t(expanded ? "update_notes_less" : "update_notes_more"),
              () -> {
                uiPrefs.edit().putBoolean(KEY_UPDATE_NOTES_OPEN, !expanded).apply();
                render();
              });
        }
      }
      long apkSize = UpdateCenter.latestApkSize(this);
      if (apkSize > 0L) {
        Views.caption(card, Lang.f("update_apk_size", AppUpdater.formatBytes(apkSize)));
      }
      // v1.3.2: short signing-key fingerprint summary (first 8…last 6 hex of the certificate).
      String signerFp = UpdateCenter.installedSignerFingerprint(this);
      if (!signerFp.isEmpty()) {
        Views.caption(card, Lang.f("update_signer_fingerprint", signerFp));
      }
    }

    String pending = UpdateCenter.pendingApk(this);
    String pendingDigest = UpdateCenter.pendingSha(this);
    // v1.3.5 audit + v1.3.6 (PayCal v0.5.0 cross-patch): pref hygiene — with no verified pending
    // APK (or no 64-hex digest) there is no SHA-256 toggle on the card, so both the open state
    // and the APK marker are removed. When the pending APK file changes, the previous file's
    // open state is cleared before the toggle is drawn.
    if ((pending.isEmpty() || pendingDigest.isEmpty())
        && (shaPrefs.contains(KEY_UPDATE_SHA_OPEN) || shaPrefs.contains(KEY_UPDATE_SHA_APK))) {
      shaPrefs.edit().remove(KEY_UPDATE_SHA_OPEN).remove(KEY_UPDATE_SHA_APK).apply();
    }
    // v1.3.19 audit: the pending APK's signer state and short fingerprint each cost one
    // PackageManager archive read — compute them once for both the waiting-file block and the
    // download-history detail/copy instead of reading the archive twice per render.
    // v1.3.20 (PadFont v1.3.17 parity): one cached lookup — path · size · modified time keyed
    // (UpdateCenter.pendingSignerInfo) — so redrawing the card reuses the remembered signer
    // state and fingerprint instead of reading the archive through PackageManager again.
    final AppUpdater.SignerCache.Entry pendingSigner =
        pending.isEmpty()
            ? new AppUpdater.SignerCache.Entry("", UpdateCenter.SIGNER_UNKNOWN)
            : UpdateCenter.pendingSignerInfo(this, pending);
    final int pendingSignerState = pendingSigner.state;
    final String pendingSignerFp = pendingSigner.fingerprint;
    boolean installAction = false;
    if (!pending.isEmpty()) {
      installAction = true;
      Views.caption(card, Lang.f("update_ready_caption", pending));
      String sha = pendingDigest;
      int signer = pendingSignerState;
      if (sha != null && !sha.isEmpty()) {
        // v1.2.9 (candidate 2): one-line install summary — short SHA-256 + signer comparison.
        Views.caption(
            card,
            Lang.f(
                "update_install_summary",
                AppUpdater.shortSha(sha),
                Lang.t(AppUpdater.signerSummaryKey(signer))));
        // v1.3.4 (PayCal v0.4.8 parity): the 64-hex SHA-256 is long, so the caption shows the
        // short form by default and the full digest sits behind [SHA-256 전문 보기]; the open
        // state lives in the ui prefs so a re-render or language switch keeps it.
        String shaApk = safeStringPref(shaPrefs, KEY_UPDATE_SHA_APK);
        if (!pending.equals(shaApk)) {
          shaPrefs
              .edit()
              .remove(KEY_UPDATE_SHA_OPEN)
              .putString(KEY_UPDATE_SHA_APK, pending)
              .apply();
        }
        final boolean shaOpen = safeBoolPref(shaPrefs, KEY_UPDATE_SHA_OPEN, false);
        Views.caption(
            card, Lang.f("update_sha_ok_caption", shaOpen ? sha : AppUpdater.shortSha(sha)));
        Views.button(
            Views.actions(card),
            Lang.t(shaOpen ? "update_sha_less" : "update_sha_more"),
            () -> {
              shaPrefs.edit().putBoolean(KEY_UPDATE_SHA_OPEN, !shaOpen).apply();
              render();
            });
      }
      // v1.3.0: pending APK metadata read from the verified file itself — version, version code,
      // minSdk and decimal size (KB/MB/GB). Fields the platform could not parse show "?".
      // v1.3.21 (PadFont v1.3.18 parity): metadata comes from the same cached archive read as
      // the signer lookup above (UpdateCenter.pendingMeta → AppUpdater.PendingMetaCache).
      AppUpdater.PendingMeta meta = UpdateCenter.pendingMeta(this, pending);
      if (meta != null) {
        String vName = meta.versionName.isEmpty() ? "?" : "v" + meta.versionName;
        String codeText = meta.versionCode > 0L ? String.valueOf(meta.versionCode) : "?";
        String minText = meta.minSdk > 0 ? String.valueOf(meta.minSdk) : "?";
        Views.caption(
            card,
            Lang.f(
                "update_pending_meta",
                vName,
                codeText,
                minText,
                AppUpdater.formatBytes(meta.sizeBytes)));
      }
      // v1.3.2: short signer fingerprint of the verified pending APK (when it can be read).
      String pendingFp = pendingSignerFp;
      if (!pendingFp.isEmpty()) {
        Views.caption(card, Lang.f("update_pending_signer_fingerprint", pendingFp));
      }
      // v1.3.25 (SmoothOS v0.6.4 · PadRemote v0.1.41 parity): the waiting APK's manifest metadata
      // warns beforehand when its minSdk is newer than this device or its versionCode equals the
      // installed app (installing changes nothing). Unknown values never raise a false alarm.
      final String pendingCompat =
          meta == null
              ? ""
              : UpdateHistory.pendingCompatNotice(
                  meta.minSdk,
                  meta.versionCode,
                  Build.VERSION.SDK_INT,
                  UpdateCenter.installedVersionCode(this));
      if (!pendingCompat.isEmpty()) Views.caption(card, pendingCompat);
      // v1.3.25 (SmoothOS v0.6.4 parity): one block decision for the card's [설치] button — the
      // install check (signer · downgrade · package), a minSdk newer than this device, or a
      // versionCode equal to the installed app. A blocked file keeps [설치] disabled and tells
      // the user to delete it with [파일 지우기].
      final String pendingBlock = installCompatibility(pending);
      final boolean pendingBlocked = InstallCheck.isBlocked(pendingBlock);
      if (signer == UpdateCenter.SIGNER_MISMATCH) {
        // v1.1.1: Android cannot overwrite an app signed with another key (e.g. the re-signed
        // v1.0). Say so plainly and point to App info → Uninstall instead of letting the system
        // installer fail with a cryptic error.
        Views.callout(
            card,
            Views.Tone.WARNING,
            Lang.t("update_signer_title"),
            Lang.t("update_signer_body"));
        LinearLayout sr = Views.actions(card);
        Views.primaryButton(
            sr, Lang.t("update_signer_app_info_btn"), () -> openAppDetails());
        Views.button(
            sr, Lang.t("update_signer_install_anyway_btn"), () -> launchPendingInstallForce());
      } else if (pendingBlocked) {
        // v1.3.25 (SmoothOS v0.6.4 parity): blocked — explain the reason, keep [설치] disabled and
        // point the user at the [파일 지우기] button that sits right below.
        String blockWhy =
            InstallCheck.MIN_SDK.equals(pendingBlock)
                    || InstallCheck.SAME_VERSION.equals(pendingBlock)
                ? pendingCompat
                : Lang.t(InstallCheck.messageKey(pendingBlock));
        if (blockWhy.isEmpty()) blockWhy = Lang.t("update_blocked_title");
        Views.callout(
            card,
            Views.Tone.WARNING,
            Lang.t("update_blocked_title"),
            blockWhy + "\n" + Lang.t("update_pending_delete_hint"));
        LinearLayout pr = Views.actions(card);
        Button blockedBtn =
            Views.primaryButton(pr, Lang.t("update_install_blocked_btn"), () -> {});
        blockedBtn.setEnabled(false);
        blockedBtn.setAlpha(0.45f);
      } else if (!UpdateCenter.canInstall(this)) {
        Views.callout(
            card,
            Views.Tone.WARNING,
            Lang.t("update_permission_title"),
            Lang.t("update_permission_caption"));
        LinearLayout pr = Views.actions(card);
        Views.primaryButton(pr, Lang.t("update_open_settings"), () -> openInstallPermission());
      } else {
        LinearLayout pr = Views.actions(card);
        Views.primaryButton(pr, Lang.t("update_install_btn"), () -> launchPendingInstall());
      }
      // v1.3.17 (PayCal v0.6.1 parity): remove the waiting update file right from the card —
      // refuses while a download is in flight, deletes only the link for a symbolic entry and
      // clears the pending prefs. v1.3.18: asks first with the file's name·size·SHA-256 prefix.
      LinearLayout delRow = Views.actions(card);
      Button deletePendingBtn =
          Views.button(delRow, Lang.t("update_dl_delete_btn"), this::confirmDeletePendingApk);
      deletePendingBtn.setContentDescription(Lang.t("update_dl_delete_a11y"));
    } else if (UpdateCenter.available(this) && !latest.isEmpty()) {
      // v1.1.3 (PadFont v1.1.1+ parity): a newer release is already known but no APK waits on
      // disk — e.g. the user dismissed the popup with [나중에]. Keep a prominent install action
      // on the card so updating never needs the [업데이트 확인] → dialog → [업데이트] detour.
      installAction = true;
      LinearLayout ir = Views.actions(card);
      Button installBtn =
          Views.primaryButton(
              ir,
              Lang.f("update_install_card_btn", "v" + latest),
              () -> onUpdateInstallClick());
      boolean installEnabled = !updateBusy && !updateChecking;
      installBtn.setEnabled(installEnabled);
      installBtn.setAlpha(installEnabled ? 1f : 0.45f);
    }

    // v1.3.26 (NextStop v0.1.42 · PadFont v1.3.23 · PadGuard v0.3.15 parity): storage cleanup —
    // the waiting update file and the stale .idsig/.part leftovers in cache/updates in decimal
    // KB/MB, with a one-tap cleanup (NOFOLLOW · directory safe) that refuses while a download runs.
    final String storagePending = pending.isEmpty() ? "" : pending;
    final long storagePendingBytes =
        storagePending.isEmpty() ? 0L : UpdateCenter.pendingSizeBytes(this, storagePending);
    final java.util.List<UpdateStorage.Leftover> storageLeftovers =
        UpdateCenter.staleUpdateLeftovers(this, storagePending);
    final int storageLeftoverCount = storageLeftovers.size();
    final long storageLeftoverBytes = UpdateStorage.totalBytes(storageLeftovers);
    String storageLine =
        UpdateStorage.spaceLine(
            !storagePending.isEmpty(),
            storagePendingBytes,
            storageLeftoverCount,
            storageLeftoverBytes);
    if (!storageLine.isEmpty()) Views.caption(card, storageLine);
    if (storageLeftoverCount > 0) {
      Button cleanStorageBtn =
          Views.button(
              Views.actions(card),
              Lang.t("update_storage_clean_btn"),
              this::cleanStaleUpdateFiles);
      cleanStorageBtn.setContentDescription(
          UpdateStorage.cleanButtonA11y(storageLeftoverCount, storageLeftoverBytes));
      boolean storageBusy =
          updateBusy || updateChecking || UpdateCenter.isDownloadInFlight();
      cleanStorageBtn.setEnabled(!storageBusy);
      cleanStorageBtn.setAlpha(storageBusy ? 0.45f : 1f);
    }

    // v1.3.14: the recent three download outcomes (result · time · file · reason) with their own
    // [기록 비우기] — independent of the check history, so they stay visible when the last check
    // failed or the check history was cleared. The same lines go into the diagnostics report.
    List<DownloadHistory.Record> downloadHistory = downloadHistoryAll;
    if (!recordsCompressed && !downloadHistory.isEmpty()) {
      // v1.3.17 (PayCal v0.6.1 parity): the waiting APK's name, decimal size and SHA-256 prefix
      // are shown in the download detail dialog, and a success row becomes tappable while its
      // verified file is still waiting on disk.
      final String dlPending = pending;
      final long dlPendingSize = dlPending.isEmpty() ? 0L : UpdateCenter.pendingSizeBytes(this, dlPending);
      final String dlPendingSha = dlPending.isEmpty() ? "" : pendingDigest;
      final boolean dlHasPending = !dlPending.isEmpty();
      // v1.3.19 (PayCal v0.6.3 parity): the success detail also names the waiting APK's signing
      // key fingerprint and whether it matches the installed app.
      final String dlPendingFp = pendingSignerFp;
      final int dlSignerState = pendingSignerState;
      // v1.3.19: failure-class filter chips with count badges (전체 · 성공 · HTTP 403 · 시간 초과 ·
      // 체크섬 불일치 · 체크섬 파일 손상 · 저장 공간 부족). A remembered class filter whose records
      // have all rotated out falls back to 전체 so new records are never hidden (audit).
      final String savedDlFilter = safeStringPref(uiPrefs, KEY_DOWNLOAD_HISTORY_FILTER);
      final String dlFilter = DownloadHistory.effectiveFilter(savedDlFilter, downloadHistory);
      if (!dlFilter.equals(DownloadHistory.normalizeFilter(savedDlFilter))) {
        uiPrefs.edit().putString(KEY_DOWNLOAD_HISTORY_FILTER, DownloadHistory.FILTER_ALL).apply();
      }
      Views.caption(card, DownloadHistory.filteredTitle(dlFilter, downloadHistory));
      ViewGroup dlFilterRow = Views.chipFlow(this);
      for (String f : DownloadHistory.visibleFilters(downloadHistory, dlFilter)) {
        // v1.3.25 (SmoothOS v0.6.4 · PadRemote v0.1.41 parity): tapping the selected download
        // failure-class chip again clears it back to 전체 (전체 · 성공 keep their plain selection).
        TextView chip =
            Views.filterChip(
                this,
                DownloadHistory.chipLabel(f, downloadHistory),
                f.equals(dlFilter),
                () -> {
                  String now =
                      DownloadHistory.normalizeFilter(
                          safeStringPref(uiPrefs, KEY_DOWNLOAD_HISTORY_FILTER));
                  String next = DownloadHistory.toggleSelection(now, f);
                  if (next.equals(now)) return;
                  uiPrefs.edit().putString(KEY_DOWNLOAD_HISTORY_FILTER, next).apply();
                  pendingChipFocusTag = "dl-chip:" + next;
                  render();
                });
        chip.setTag("dl-chip:" + f);
        dlFilterRow.addView(chip);
      }
      LinearLayout.LayoutParams dlFilterParams = new LinearLayout.LayoutParams(-1, -2);
      dlFilterParams.setMargins(0, Views.dp(this, Views.SPACE_TIGHT_DP), 0, 0);
      card.addView(dlFilterRow, dlFilterParams);
      List<DownloadHistory.Record> shownDownloads = DownloadHistory.filter(downloadHistory, dlFilter);
      if (shownDownloads.isEmpty()) {
        String emptyDl = DownloadHistory.emptyFilterText(dlFilter);
        if (!emptyDl.isEmpty()) Views.caption(card, emptyDl);
      }
      // v1.3.22: the 10-record window folds the download block to the newest 5 rows by default
      // once more than 5 match ([자세히 보기] reveals the rest up to 10). The open state lives in
      // the ui prefs (update_dl_history_open) and is dropped when the block can no longer fold.
      if (!DownloadHistory.collapsible(shownDownloads)
          && uiPrefs.contains(KEY_DOWNLOAD_HISTORY_OPEN)) {
        uiPrefs.edit().remove(KEY_DOWNLOAD_HISTORY_OPEN).apply();
      }
      final boolean dlCollapsible = DownloadHistory.collapsible(shownDownloads);
      final boolean dlExpanded =
          dlCollapsible && safeBoolPref(uiPrefs, KEY_DOWNLOAD_HISTORY_OPEN, false);
      List<DownloadHistory.Record> visibleDownloads =
          DownloadHistory.visibleRecords(shownDownloads, !dlCollapsible || dlExpanded);
      // v1.3.16: one line of recent download statistics right under the history title — recalculated
      // for the selected filter (v1.3.19).
      String dlStats = DownloadHistory.statsLine(shownDownloads);
      if (!dlStats.isEmpty()) Views.caption(card, dlStats);
      // v1.3.18: per-outcome counts — 성공 1 · 취소 1 · 실패 1 · 체크섬 불일치 ×1.
      String dlCounts = DownloadHistory.countsLine(shownDownloads);
      if (!dlCounts.isEmpty()) Views.caption(card, dlCounts);
      for (DownloadHistory.Record dlRec : visibleDownloads) {
        final String dlTime = formatHistoryTime(dlRec.atMs);
        final String dlLine =
            "\u2022 " + DownloadHistory.line(dlRec, formatHistoryTime(dlRec.atMs));
        if (DownloadHistory.detailOpenable(dlRec, dlHasPending)) {
          // v1.3.15: tapping a failed download row (48 dp, TalkBack) opens the detail dialog with
          // the masked full reason, elapsed ms and the [다시 다운로드] shortcut.
          // v1.3.16 (SmoothOS v0.5.4 parity): long-pressing the same row copies the masked
          // detail body.
          // v1.3.17 (PayCal v0.6.1 parity): a success row with a waiting APK opens the pending
          // file info (name · decimal size · SHA-256 prefix) with [파일 지우기].
          // v1.3.19: both carry the waiting APK signing-key line (7-argument detailMessage).
          Views.detailRow(
              card,
              dlLine,
              DownloadHistory.rowA11y(dlRec, dlTime, dlHasPending),
              () -> showDownloadHistoryDetail(dlRec, dlTime, dlPending),
              () ->
                  copyDownloadDetail(
                      DownloadHistory.detailMessage(
                          dlRec,
                          dlTime,
                          dlPending,
                          dlPendingSize,
                          dlPendingSha,
                          dlPendingFp,
                          dlSignerState)));
        } else {
          Views.caption(card, dlLine);
        }
      }
      LinearLayout dlRow = Views.actions(card);
      if (dlCollapsible) {
        Button dlToggle =
            Views.button(
                dlRow,
                DownloadHistory.toggleLabel(dlExpanded),
                () -> {
                  uiPrefs
                      .edit()
                      .putBoolean(KEY_DOWNLOAD_HISTORY_OPEN, !dlExpanded)
                      .apply();
                  render();
                });
        dlToggle.setContentDescription(
            DownloadHistory.toggleA11y(shownDownloads, dlExpanded));
      }
      Button clearDownloads =
          Views.button(
              dlRow, Lang.t("update_history_clear_btn"), () -> confirmClearDownloadHistory());
      clearDownloads.setContentDescription(
          Lang.f("update_dl_history_clear_a11y", downloadHistory.size()));
    }
    if (recordsCompressible && recordsExpanded) {
      // v1.3.18: the expanded record area folds back into the one-line summary.
      Button recordsCollapse =
          Views.button(
              Views.actions(card),
              UpdateHistory.recordsToggleLabel(true),
              () -> {
                uiPrefs.edit().putBoolean(KEY_UPDATE_RECORDS_OPEN, false).apply();
                render();
              });
      recordsCollapse.setContentDescription(
          UpdateHistory.recordsToggleA11y(checkHistoryAll, downloadHistoryAll, true));
    }

    LinearLayout row = Views.actions(card);
    // Only the card's core CTA keeps the accent colour: install when an update waits, otherwise
    // the manual check button. The other stays tonal.
    String checkLabel =
        (updateChecking || updateBusy) ? Lang.t("update_checking") : Lang.t("update_check_btn");
    Button checkBtn =
        installAction
            ? Views.button(row, checkLabel, () -> onUpdateCheckClick())
            : Views.primaryButton(row, checkLabel, () -> onUpdateCheckClick());
    boolean enabled = !updateBusy && !updateChecking;
    checkBtn.setEnabled(enabled);
    checkBtn.setAlpha(enabled ? 1f : 0.45f);

    // v1.2.9 (candidate 2): the verified release page — the checked release's html_url when it
    // passes the update-metadata validation, else the fixed https latest-releases page.
    final String releasePage = AppUpdater.releasePageUrl(UpdateCenter.latestUrl(this));
    if (GuideLinks.isWebUrl(releasePage)) {
      LinearLayout rr = Views.actions(card);
      Views.button(rr, Lang.t("update_release_page_btn"), () -> openReleasePage(releasePage));
      // v1.3.4 (PayCal v0.4.8 parity): copy the verified page address or hand it to another app.
      // [주소 복사] · [공유] sit in their own actions row: three buttons in one 600 dp tablet row
      // left ~130 dp of text per button and cut the Russian label at 1.15× font, while two-up
      // keeps ~216 dp. Both re-check the release-page rule before touching the clipboard / share
      // sheet, the same rule [릴리스 페이지 열기] already passed.
      LinearLayout rl = Views.actions(card);
      Views.button(rl, Lang.t("update_copy_url_btn"), () -> {
        if (!AppUpdater.isAllowedReleasePageUrl(releasePage)) return;
        copyWithToast(releasePage, "update_url_copied_toast", "guide_ps_copy_failed");
      });
      Views.button(rl, Lang.t("update_share_btn"), () -> shareReleasePage(releasePage));
      Views.caption(card, Lang.f("update_release_url", releasePage));
    }
    Views.caption(card, Lang.t("update_auto_caption"));
    Views.caption(card, Lang.t("update_perm_caption"));
  }

  /**
   * v1.3.8 audit: guarded getAll() snapshot — a damaged prefs file that makes getAll() throw falls
   * back to an empty snapshot (every read returns its default) instead of crashing the screen.
   */
  private static java.util.Map<String, ?> snapshotPrefs(SharedPreferences prefs) {
    try {
      return prefs.getAll();
    } catch (RuntimeException e) {
      return java.util.Collections.emptyMap();
    }
  }

  /**
   * v1.3.6 audit: type-safe preference reads for the update-card toggle keys. A stray value of
   * another type (old build, damaged file) must not throw ClassCastException on the UI thread.
   */
  private static String safeStringPref(SharedPreferences prefs, String key) {
    Object v = snapshotPrefs(prefs).get(key);
    return v instanceof String ? (String) v : "";
  }

  private static boolean safeBoolPref(SharedPreferences prefs, String key, boolean def) {
    Object v = snapshotPrefs(prefs).get(key);
    return v instanceof Boolean ? (Boolean) v : def;
  }

  private static long safeLongPref(SharedPreferences prefs, String key, long def) {
    Object v = snapshotPrefs(prefs).get(key);
    return v instanceof Long ? (Long) v : def;
  }

  private String formatCheckTime(long ms) {
    try {
      return DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(new Date(ms));
    } catch (RuntimeException e) {
      return String.valueOf(ms);
    }
  }

  /**
   * v1.3.7: [기록 비우기] — clears only the stored update check history (UpdateHistory) after a
   * count confirmation dialog; the last check result and any pending update stay as they are.
   */
  private void confirmClearCheckHistory() {
    final int count = UpdateCenter.checkHistory(this).size();
    if (count <= 0) return;
    showGlassDialog(
        Lang.t("update_history_clear_title"),
        Lang.f("update_history_clear_body", count),
        Lang.t("update_history_clear_positive"),
        Lang.t("update_history_clear_negative"),
        () -> {
          UpdateCenter.clearCheckHistory(this);
          // v1.3.9: clearing the history hides the filter chips, so the saved filter resets to
          // 전체 (the next check starts unfiltered).
          // v1.3.11: the collapse state (open.update_history) is dropped too.
          getSharedPreferences("ui", MODE_PRIVATE)
              .edit()
              .remove(KEY_UPDATE_HISTORY_FILTER)
              .remove(KEY_UPDATE_HISTORY_OPEN)
              .apply();
          Toast.makeText(this, Lang.t("update_history_cleared_toast"), Toast.LENGTH_SHORT).show();
          render();
          // v1.3.22 (PayCal v0.6.6 parity): one-shot [되돌리기] right after clearing.
          showCheckHistoryUndoDialog(count);
        },
        null);
  }

  /**
   * v1.3.22 (PayCal v0.6.6 parity): the one-shot undo confirmation shown right after the check
   * history was cleared — [되돌리기] restores exactly what was deleted once; [닫기] drops it.
   */
  private void showCheckHistoryUndoDialog(final int cleared) {
    if (!alive() || cleared <= 0) return;
    // v1.3.24 (PadGuard v0.3.14 parity): a recreated screen shows this confirmation again; any
    // dismissal (button, back key, outside tap) clears the remembered kind through the hook.
    dialogDismissHook = () -> undoDialogKind = "";
    showGlassDialog(
        UpdateHistory.clearUndoTitle(),
        UpdateHistory.clearUndoBody(cleared),
        Lang.t("update_undo_btn"),
        Lang.t("update_detail_close"),
        () -> {
          int restored = UpdateCenter.undoClearCheckHistory(this);
          Toast.makeText(
                  this,
                  restored > 0
                      ? UpdateHistory.undoDoneToast(restored)
                      : UpdateHistory.undoNoneToast(),
                  Toast.LENGTH_SHORT)
              .show();
          render();
        },
        null);
    undoDialogKind = "check";
  }

  /**
   * v1.3.14: [기록 비우기] for the download history — clears only the stored download records
   * after a count confirmation dialog; the pending APK and the update-check history stay as they
   * are.
   */
  private void confirmClearDownloadHistory() {
    final int count = UpdateCenter.downloadHistory(this).size();
    if (count <= 0) return;
    showGlassDialog(
        Lang.t("update_dl_history_clear_title"),
        Lang.f("update_dl_history_clear_body", count),
        Lang.t("update_history_clear_positive"),
        Lang.t("update_history_clear_negative"),
        () -> {
          UpdateCenter.clearDownloadHistory(this);
          // v1.3.19 audit (PayCal v0.6.3 parity): clearing while a failure-class filter (or 성공)
          // is selected resets the chip to 전체, so the next download record is never hidden.
          getSharedPreferences("ui", MODE_PRIVATE)
              .edit()
              .putString(KEY_DOWNLOAD_HISTORY_FILTER, DownloadHistory.FILTER_ALL)
              .remove(KEY_DOWNLOAD_HISTORY_OPEN)
              .apply();
          Toast.makeText(this, Lang.t("update_dl_history_cleared_toast"), Toast.LENGTH_SHORT)
              .show();
          render();
          // v1.3.22 (PayCal v0.6.6 parity): one-shot [되돌리기] right after clearing.
          showDownloadHistoryUndoDialog(count);
        },
        null);
  }

  /**
   * v1.3.22 (PayCal v0.6.6 parity): the one-shot undo confirmation shown right after the download
   * history was cleared — [되돌리기] restores exactly what was deleted once; [닫기] drops it.
   */
  private void showDownloadHistoryUndoDialog(final int cleared) {
    if (!alive() || cleared <= 0) return;
    // v1.3.24 (PadGuard v0.3.14 parity): a recreated screen shows this confirmation again; any
    // dismissal clears the remembered kind through the hook.
    dialogDismissHook = () -> undoDialogKind = "";
    showGlassDialog(
        DownloadHistory.clearUndoTitle(),
        DownloadHistory.clearUndoBody(cleared),
        Lang.t("update_undo_btn"),
        Lang.t("update_detail_close"),
        () -> {
          int restored = UpdateCenter.undoClearDownloadHistory(this);
          Toast.makeText(
                  this,
                  restored > 0
                      ? UpdateHistory.undoDoneToast(restored)
                      : UpdateHistory.undoNoneToast(),
                  Toast.LENGTH_SHORT)
              .show();
          render();
        },
        null);
    undoDialogKind = "download";
  }

  /**
   * v1.3.24 (PadGuard v0.3.14 parity): re-shows the [되돌리기] confirmation after the activity
   * was recreated (theme / language recreate(), system recreation). Shown only when the one-shot
   * stash still applies — the remembered kind plus {@code canUndo} under each history lock
   * (stash holds records, count is positive, no new record filled the history in between).
   */
  private void restoreUndoDialogAfterRecreate() {
    String kind = undoDialogKind;
    undoDialogKind = "";
    if ("check".equals(kind)) {
      int count = UpdateCenter.undoableCheckHistoryCount(this);
      if (count > 0) showCheckHistoryUndoDialog(count);
    } else if ("download".equals(kind)) {
      int count = UpdateCenter.undoableDownloadHistoryCount(this);
      if (count > 0) showDownloadHistoryUndoDialog(count);
    }
  }

  /**
   * v1.3.11: failure-detail dialog for one failed check-history row — the time, elapsed ms,
   * result, the token-masked full failure reason (up to 400 chars) and the classified next step
   * (offline · HTTP 403 · timeout). Single [닫기] button; successful rows never open a dialog.
   */
  private void showUpdateHistoryDetail(
      final UpdateHistory.Record rec, final String timeText) {
    if (!alive() || rec == null || rec.ok) return;
    showGlassDialog(
        UpdateHistory.detailTitle(rec),
        UpdateHistory.detailMessage(rec, timeText),
        UpdateHistory.detailCloseLabel(),
        null,
        null,
        null,
        false);
  }

  /**
   * v1.3.15 (SmoothOS v0.5.4 parity): failure-detail dialog for one failed download-history row —
   * time · elapsed ms, result, the token-masked full reason (up to 200 chars) and the next step.
   * v1.3.16: every failure dialog also offers [복사] (copies the same masked body with an honest
   * toast); a retryable failure with a known newer release additionally offers [다시 다운로드]
   * (stacked column so the labels never wrap at 360 dp / 1.15×).
   */
  private void showDownloadHistoryDetail(
      final DownloadHistory.Record rec, final String timeText, final String pendingName) {
    final String pending = pendingName == null ? "" : pendingName;
    if (!alive() || rec == null || !DownloadHistory.detailOpenable(rec, !pending.isEmpty())) return;
    // v1.3.17 (PayCal v0.6.1 parity): the body carries the waiting APK info (name · decimal size
    // · SHA-256 first 12 hex) as its own block — for a failed record and for a success record.
    // v1.3.19 (PayCal v0.6.3 parity): the waiting APK's signing key fingerprint and match state
    // follow in the same block (7-argument detailMessage).
    // v1.3.20: the signer lookup goes through the pending signer cache (one archive read at most).
    AppUpdater.SignerCache.Entry pendingSigner =
        pending.isEmpty()
            ? new AppUpdater.SignerCache.Entry("", UpdateCenter.SIGNER_UNKNOWN)
            : UpdateCenter.pendingSignerInfo(this, pending);
    String msg =
        DownloadHistory.detailMessage(
            rec,
            timeText,
            pending,
            pending.isEmpty() ? 0L : UpdateCenter.pendingSizeBytes(this, pending),
            pending.isEmpty() ? "" : UpdateCenter.pendingSha(this),
            pendingSigner.fingerprint,
            pendingSigner.state);
    if (msg.isEmpty()) return;
    final Runnable copyDetail = () -> copyDownloadDetail(msg);
    final String deleteLabel = pending.isEmpty() ? null : Lang.t("update_dl_delete_btn");
    final Runnable deleteAction = pending.isEmpty() ? null : this::confirmDeletePendingApk;
    if (DownloadHistory.isFailure(rec)) {
      // v1.3.19: [다시 다운로드] is offered only on the newest failed record (older failures stay
      // read-only) and only when trying the same release again can succeed.
      if (DownloadHistory.retryable(rec)
          && DownloadHistory.isNewestFailure(rec, UpdateCenter.downloadHistory(this))
          && UpdateCenter.available(this)) {
        // v1.3.18: four actions stay in one stacked column — [다시 다운로드] · [닫기] · [복사] ·
        // [파일 지우기] (only when a waiting file exists), never a cramped row.
        showGlassDialog(
            DownloadHistory.detailTitle(rec),
            msg,
            Lang.t("update_dl_retry_btn"),
            Lang.t("update_detail_close"),
            this::startRedownload,
            null,
            true,
            Lang.t("update_dl_detail_copy_btn"),
            copyDetail,
            deleteLabel,
            deleteAction,
            true);
      } else if (!pending.isEmpty()) {
        // v1.3.18: non-retryable failure + waiting file — [복사] · [닫기] · [파일 지우기].
        showGlassDialog(
            DownloadHistory.detailTitle(rec),
            msg,
            Lang.t("update_dl_detail_copy_btn"),
            Lang.t("update_detail_close"),
            copyDetail,
            null,
            false,
            Lang.t("update_dl_delete_btn"),
            this::confirmDeletePendingApk,
            null,
            null,
            true);
      } else {
        showGlassDialog(
            DownloadHistory.detailTitle(rec),
            msg,
            Lang.t("update_dl_detail_copy_btn"),
            Lang.t("update_detail_close"),
            copyDetail,
            null,
            false,
            null,
            null,
            null,
            null,
            true);
      }
    } else if (!pending.isEmpty()) {
      // v1.3.17: success + waiting APK — [복사] · [닫기] · [파일 지우기] stacked in one column.
      showGlassDialog(
          DownloadHistory.detailTitle(rec),
          msg,
          Lang.t("update_dl_delete_btn"),
          Lang.t("update_detail_close"),
          this::confirmDeletePendingApk,
          null,
          true,
          Lang.t("update_dl_detail_copy_btn"),
          copyDetail,
          null,
          null,
          true);
    } else {
      showGlassDialog(
          DownloadHistory.detailTitle(rec),
          msg,
          Lang.t("update_detail_close"),
          null,
          null,
          null,
          false,
          null,
          null,
          null,
          null,
          true);
    }
  }

  /**
   * v1.3.24 (PayCal v0.6.7 · PadGuard v0.3.14 parity): cap on [기록 요약] failure-class shortcut
   * buttons — at most 2, so the whole button column never exceeds 6 buttons and a short screen /
   * large font never pushes the last button off the dialog.
   */
  private static final int SUMMARY_MAX_FILTER_SHORTCUTS = 2;

  /**
   * v1.3.19 (PayCal v0.6.3 parity): [기록 요약] — the check history and the download history in one
   * dialog: recent success rate · average ms · outcome counts · newest failure class for both,
   * with [복사] · [공유] · [닫기] in one stacked column (body selectable, same as download detail).
   * v1.3.20 (PayCal v0.6.4 parity): the same column also offers [확인 기록 지우기] / [다운로드 기록
   * 지우기] shortcuts for the sides that hold records (each opens its own count confirmation), and
   * the body carries the success-rate trend line of each side (UpdateHistory.summaryDialogBody).
   */
  private void showUpdateSummaryDialog() {
    if (!alive()) return;
    final List<UpdateHistory.Record> checks = UpdateCenter.checkHistory(this);
    final List<DownloadHistory.Record> downloads = UpdateCenter.downloadHistory(this);
    // v1.3.22: the body states each side's selected filter (effectiveFilter) and adds the
    // failure-class counts of each side (PayCal v0.6.6 parity).
    SharedPreferences uiPrefs = getSharedPreferences("ui", MODE_PRIVATE);
    final String checkFilter =
        UpdateHistory.effectiveFilter(
            safeStringPref(uiPrefs, KEY_UPDATE_HISTORY_FILTER), checks);
    final String dlFilterSummary =
        DownloadHistory.effectiveFilter(
            safeStringPref(uiPrefs, KEY_DOWNLOAD_HISTORY_FILTER), downloads);
    final String body =
        UpdateHistory.summaryDialogBody(checks, downloads, checkFilter, dlFilterSummary);
    String cur = UpdateCenter.currentVersion(this);
    final String version = cur.isEmpty() ? "?" : cur;
    final String subject = Lang.f("update_summary_share_subject", version);
    List<String> extraLabels = new ArrayList<>();
    List<Runnable> extraActions = new ArrayList<>();
    // v1.3.25 (SmoothOS v0.6.4 parity): per-button TalkBack text — the filter shortcut buttons
    // say they apply a filter and keep their count badge ("필터 적용: 확인 · TLS 1").
    List<String> extraDescs = new ArrayList<>();
    extraLabels.add(Lang.t("update_summary_copy_btn"));
    extraActions.add(
        () -> {
          boolean copied = copyToClipboard(body);
          Toast.makeText(
                  this,
                  Lang.t(copied ? "update_summary_copied_toast" : "guide_ps_copy_failed"),
                  Toast.LENGTH_SHORT)
              .show();
        });
    extraDescs.add(null);
    if (!checks.isEmpty()) {
      extraLabels.add(Lang.t("update_summary_clear_checks"));
      extraActions.add(this::confirmClearCheckHistory);
      extraDescs.add(null);
    }
    if (!downloads.isEmpty()) {
      extraLabels.add(Lang.t("update_summary_clear_downloads"));
      extraActions.add(this::confirmClearDownloadHistory);
      extraDescs.add(null);
    }
    // v1.3.24 (PayCal v0.6.7 · PadGuard v0.3.14 parity): shortcut buttons jump from the failure-
    // class counts to the card filter — at most two, keeping the whole button column at six or
    // fewer (copy · clear shortcuts · shortcuts · share · close) so a short screen or large font
    // never pushes the close button off. Tapping one toggles that filter on, expands the record
    // area and the side's own fold so the card shows the filtered rows right away.
    // v1.3.26 (PadGuard v0.3.15 · NextStop v0.1.42 · PadFont v1.3.23 · PadRemote v0.1.42 parity):
    // check and download classes share the budget — one free slot goes to the side whose newest
    // failure is more recent, two alternate check → download (UpdateHistory.summaryFilterShortcuts).
    final int maxShortcuts =
        Math.min(SUMMARY_MAX_FILTER_SHORTCUTS, Math.max(0, 6 - (extraLabels.size() + 2)));
    for (UpdateHistory.SummaryShortcut sc :
        UpdateHistory.summaryFilterShortcuts(
            checks, downloads, checkFilter, dlFilterSummary, maxShortcuts)) {
      final String shortcutKey = sc.filter;
      if (sc.downloads) {
        String shortcutLabel = DownloadHistory.filterShortcutLabel(shortcutKey, downloads);
        extraLabels.add(shortcutLabel);
        extraDescs.add(Lang.f("update_summary_shortcut_a11y", shortcutLabel));
        extraActions.add(
            () -> {
              uiPrefs
                  .edit()
                  .putString(KEY_DOWNLOAD_HISTORY_FILTER, shortcutKey)
                  .putBoolean(KEY_UPDATE_RECORDS_OPEN, true)
                  .putBoolean(KEY_DOWNLOAD_HISTORY_OPEN, true)
                  .apply();
              pendingChipFocusTag = "dl-chip:" + shortcutKey;
              render();
            });
      } else {
        String shortcutLabel = UpdateHistory.filterShortcutLabel(shortcutKey, checks);
        extraLabels.add(shortcutLabel);
        extraDescs.add(Lang.f("update_summary_shortcut_a11y", shortcutLabel));
        extraActions.add(
            () -> {
              uiPrefs
                  .edit()
                  .putString(KEY_UPDATE_HISTORY_FILTER, shortcutKey)
                  .putBoolean(KEY_UPDATE_RECORDS_OPEN, true)
                  .putBoolean(KEY_UPDATE_HISTORY_OPEN, true)
                  .apply();
              pendingChipFocusTag = "check-chip:" + shortcutKey;
              render();
            });
      }
    }
    extraLabels.add(Lang.t("update_share_btn"));
    extraActions.add(() -> shareSummaryText(subject, body));
    extraDescs.add(null);
    showGlassDialog(
        Lang.t("update_summary_title"),
        body,
        Lang.t("update_detail_close"),
        null,
        null,
        null,
        true,
        extraLabels.toArray(new String[0]),
        extraActions.toArray(new Runnable[0]),
        extraDescs.toArray(new String[0]),
        true);
  }

  /**
   * v1.3.19: [공유] of the records summary — ACTION_SEND text/plain (no new permission); when no
   * share sheet opens, the same body is copied to the clipboard with an honest toast.
   */
  private void shareSummaryText(String subject, String body) {
    if (body == null || body.isEmpty()) return;
    try {
      Intent send = new Intent(Intent.ACTION_SEND);
      send.setType("text/plain");
      send.putExtra(Intent.EXTRA_SUBJECT, subject);
      send.putExtra(Intent.EXTRA_TEXT, body);
      startActivity(Intent.createChooser(send, Lang.t("update_summary_share_chooser")));
    } catch (RuntimeException e) {
      boolean copied = copyToClipboard(body);
      Toast.makeText(
              this,
              Lang.t(copied ? "share_no_app_copied" : "share_unavailable_failed"),
              Toast.LENGTH_LONG)
          .show();
    }
  }

  /**
   * v1.3.18: [파일 지우기] asks first — the confirmation repeats the waiting file's name, decimal
   * size and SHA-256 prefix (the same pending summary as the card) so a wrong tap can never
   * delete the verified update file. A running download is refused before any dialog.
   */
  private void confirmDeletePendingApk() {
    if (!alive()) return;
    if (UpdateCenter.isDownloadInFlight()) {
      Toast.makeText(this, Lang.t("update_dl_delete_busy_toast"), Toast.LENGTH_SHORT).show();
      return;
    }
    String pending = UpdateCenter.pendingApk(this);
    if (pending.isEmpty()) {
      deletePendingApkNow();
      return;
    }
    String summary =
        DownloadHistory.pendingSummary(
            pending,
            UpdateCenter.pendingSizeBytes(this, pending),
            UpdateCenter.pendingSha(this));
    showGlassDialog(
        Lang.t("update_dl_delete_title"),
        Lang.f("update_dl_delete_body", summary),
        Lang.t("update_dl_delete_btn"),
        Lang.t("update_history_clear_negative"),
        this::deletePendingApkNow,
        null,
        true);
  }

  /**
   * v1.3.17 (PayCal v0.6.1 parity): [파일 지우기] after the v1.3.18 confirmation — refuses while a
   * download runs, then deletes the verified file (a symbolic link as the link only) and clears
   * the pending prefs, with an honest toast and a re-render.
   */
  private void deletePendingApkNow() {
    if (!alive()) return;
    if (UpdateCenter.isDownloadInFlight()) {
      Toast.makeText(this, Lang.t("update_dl_delete_busy_toast"), Toast.LENGTH_SHORT).show();
      return;
    }
    boolean deleted = UpdateCenter.deletePendingApk(this);
    Toast.makeText(
            this,
            Lang.t(deleted ? "update_dl_deleted_toast" : "update_dl_delete_failed_toast"),
            Toast.LENGTH_SHORT)
        .show();
    render();
  }

  /**
   * v1.3.26 (NextStop v0.1.42 · PadFont v1.3.23 · PadGuard v0.3.15 parity): [오래된 파일 정리] —
   * deletes the stale .idsig/.part leftovers under cache/updates (NOFOLLOW · directory safe) and
   * reports the honest removed count / decimal size in a toast. Refuses while a download runs.
   */
  private void cleanStaleUpdateFiles() {
    if (!alive()) return;
    if (updateChecking || updateBusy || UpdateCenter.isDownloadInFlight()) {
      Toast.makeText(this, Lang.t("update_storage_toast_failed"), Toast.LENGTH_SHORT).show();
      return;
    }
    String pendingNow = UpdateCenter.pendingApk(this);
    UpdateStorage.CleanResult res = UpdateCenter.cleanStaleUpdateFiles(this, pendingNow);
    if (res == null) {
      Toast.makeText(this, Lang.t("update_storage_toast_failed"), Toast.LENGTH_SHORT).show();
      return;
    }
    Toast.makeText(
            this,
            UpdateStorage.cleanToast(res.removedCount, res.freedBytes, res.failedCount),
            Toast.LENGTH_LONG)
        .show();
    render();
  }

  /**
   * v1.3.16 (SmoothOS v0.5.4 parity): copies the masked failure-detail body of a failed download
   * (from the dialog's [복사] or a long press on the failed row). Empty text says there is nothing
   * to copy instead of reporting a fake success; a missing or refusing clipboard says the copy
   * failed.
   */
  private void copyDownloadDetail(String text) {
    if (text == null || text.trim().isEmpty()) {
      Toast.makeText(this, Lang.t("update_dl_copy_empty"), Toast.LENGTH_SHORT).show();
      return;
    }
    boolean copied = copyToClipboard(text);
    Toast.makeText(
            this,
            Lang.t(copied ? "update_dl_detail_copied_toast" : "guide_ps_copy_failed"),
            Toast.LENGTH_SHORT)
        .show();
  }

  /**
   * v1.3.9: [진단 복사]·[진단 공유] share one report built by the pure-Java
   * {@link UpdateHistory#diagnostics}: app version, last check result, latest version, APK size,
   * downloaded update, installed signing key and the stored check history lines (classified
   * reasons, never raw log or screen text). Every value is cleaned to one line and the report
   * is capped at 2,000 characters. The filter chips only affect the card; diagnostics always
   * include the full stored history.
   */
  private String buildUpdateDiagnostics() {
    String cur = UpdateCenter.currentVersion(this);
    String appVersion = cur.isEmpty() ? "?" : "v" + cur;
    long last = UpdateCenter.lastCheckedMs(this);
    // v1.3.10: the same stored history feeds the last-check elapsed time and the history lines.
    List<UpdateHistory.Record> hist = UpdateCenter.checkHistory(this);
    String lastLine;
    if (last <= 0L) {
      lastLine = Lang.t("update_diag_never_checked");
    } else {
      StringBuilder sb = new StringBuilder(formatCheckTime(last));
      boolean lastOk = UpdateCenter.lastCheckOk(this);
      sb.append(" \u00b7 ").append(Lang.t(lastOk ? "update_hist_ok" : "update_hist_fail"));
      // v1.3.10: the elapsed ms of the newest record when it is the last check.
      if (!hist.isEmpty() && hist.get(0) != null && hist.get(0).atMs == last) {
        String elapsed = UpdateHistory.elapsedText(hist.get(0).elapsedMs);
        if (!elapsed.isEmpty()) sb.append(" \u00b7 ").append(elapsed);
      }
      if (!lastOk) {
        String err = UpdateCenter.lastError(this);
        if (!err.isEmpty()) sb.append(" \u2014 ").append(UpdateHistory.reasonLabel(err));
      }
      lastLine = sb.toString();
    }
    String latest = UpdateCenter.latestVersion(this);
    String latestLine = "";
    if (!latest.isEmpty()) {
      latestLine =
          Lang.f(
              UpdateCenter.available(this)
                  ? "update_diag_latest_newer"
                  : "update_diag_latest_current",
              "v" + latest);
    }
    String pending = UpdateCenter.pendingApk(this);
    String pendingLine = "";
    long apkSize = UpdateCenter.latestApkSize(this);
    if (!pending.isEmpty()) {
      pendingLine = pending;
      AppUpdater.PendingMeta meta = UpdateCenter.pendingMeta(this, pending);
      if (meta != null && meta.sizeBytes > 0L) apkSize = meta.sizeBytes;
    }
    String apkSizeLine = apkSize > 0L ? AppUpdater.formatBytes(apkSize) : "";
    String installedFp = UpdateCenter.installedSignerFingerprint(this);
    // v1.3.13: the selected filter's statistics (success rate · average ms), the collapse state
    // of the shown history and the last download result are added to the report.
    SharedPreferences uiPrefs = getSharedPreferences("ui", MODE_PRIVATE);
    String currentFilter =
        UpdateHistory.effectiveFilter(safeStringPref(uiPrefs, KEY_UPDATE_HISTORY_FILTER), hist);
    String filterStats = UpdateHistory.filterStatsLine(currentFilter, hist);
    String collapseLine =
        UpdateHistory.collapseStateLine(
            currentFilter, hist, safeBoolPref(uiPrefs, KEY_UPDATE_HISTORY_OPEN, false));
    // v1.3.14: the single v1.3.13 last-download line becomes the recent structured download
    // records — the same lines the UPDATE card shows — listed under their own heading in the report.
    List<DownloadHistory.Record> dlHistory = UpdateCenter.downloadHistory(this);
    List<String> downloadLines = new java.util.ArrayList<>();
    for (DownloadHistory.Record dlRec : dlHistory) {
      if (downloadLines.size() >= DownloadHistory.MAX_RECORDS) break;
      downloadLines.add(DownloadHistory.line(dlRec, formatHistoryTime(dlRec.atMs)));
    }
    // v1.3.16: the one-line download statistics go into the report too.
    String dlStats = DownloadHistory.statsLine(dlHistory);
    // v1.3.18: per-outcome counts and failure reason counts go into the report too.
    String dlCounts = DownloadHistory.countsLine(dlHistory);
    List<String> histLines = new java.util.ArrayList<>();
    for (UpdateHistory.Record rec : hist) {
      histLines.add(UpdateHistory.line(rec, formatHistoryTime(rec.atMs)));
    }
    return UpdateHistory.diagnostics(
        appVersion,
        lastLine,
        latestLine,
        apkSizeLine,
        pendingLine,
        installedFp,
        histLines,
        filterStats,
        collapseLine,
        downloadLines,
        dlStats,
        dlCounts);
  }

  /** v1.3.9: [진단 복사] — honest toast: the copied sentence only when the clipboard took it. */
  private void copyUpdateDiagnostics() {
    boolean copied = copyToClipboard(buildUpdateDiagnostics());
    Toast.makeText(
            this,
            Lang.t(copied ? "update_diag_copied_toast" : "guide_ps_copy_failed"),
            Toast.LENGTH_SHORT)
        .show();
  }

  /**
   * v1.3.9: [진단 공유] — sends the diagnostics report through the OS share sheet
   * (ACTION_SEND text/plain, no new permission). When the share sheet cannot be opened the
   * report is copied to the clipboard instead and a toast says which outcome happened.
   */
  private void shareUpdateDiagnostics() {
    String report = buildUpdateDiagnostics();
    if (report == null || report.isEmpty()) return;
    // v1.3.12 (SmoothOS v0.5.1 · PayCal v0.5.6 · PadFont v1.3.9 cross-patch): the share carries
    // a subject (EXTRA_SUBJECT: "PadCTS v1.3.12 진단") and a body header (version · 필터 선택: … ·
    // summary) above the same report; the [진단 복사] clipboard copy stays the plain report.
    String cur = UpdateCenter.currentVersion(this);
    String version = cur.isEmpty() ? "?" : cur;
    List<UpdateHistory.Record> hist = UpdateCenter.checkHistory(this);
    // v1.3.23 audit (PayCal v0.6.7 · NextStop v0.1.39 parity): the header states the filter the
    // card actually shows (effectiveFilter) — the stored filter could name a vanished class the
    // card already returned to 전체, so the share used to send a ghost selection like HTTP 403 0.
    String currentFilter =
        UpdateHistory.effectiveFilter(
            safeStringPref(getSharedPreferences("ui", MODE_PRIVATE), KEY_UPDATE_HISTORY_FILTER), hist);
    // v1.3.21 (PayCal v0.6.5 parity): the header also carries the download failure-class counts
    // and the success-rate trend of the stored download records (diagShareBody 5인자).
    List<DownloadHistory.Record> dlHistory = UpdateCenter.downloadHistory(this);
    String body = UpdateHistory.diagShareBody(version, report, currentFilter, hist, dlHistory);
    if (body.isEmpty()) return;
    String subject = UpdateHistory.diagShareSubject(version);
    try {
      Intent send = new Intent(Intent.ACTION_SEND);
      send.setType("text/plain");
      send.putExtra(Intent.EXTRA_SUBJECT, subject);
      send.putExtra(Intent.EXTRA_TEXT, body);
      startActivity(Intent.createChooser(send, Lang.t("update_diag_share_chooser")));
    } catch (RuntimeException e) {
      boolean copied = copyToClipboard(body);
      Toast.makeText(
              this,
              Lang.t(copied ? "share_no_app_copied" : "share_unavailable_failed"),
              Toast.LENGTH_LONG)
          .show();
    }
  }

  /**
   * v1.3.9: removes accordion state left over from removed sections (or a damaged non-Boolean
   * value under a real key) — only {@code open.*}/{@code help.*} keys outside the
   * {@link AccordionPrefs#KEYS} whitelist; lang, theme, update and other prefs are untouched.
   */
  private void cleanOrphanAccordionPrefs() {
    try {
      SharedPreferences p = getSharedPreferences("ui", MODE_PRIVATE);
      java.util.List<String> stale = AccordionPrefs.staleKeys(snapshotPrefs(p));
      if (stale.isEmpty()) return;
      SharedPreferences.Editor ed = p.edit();
      for (String k : stale) ed.remove(k);
      ed.apply();
    } catch (RuntimeException ignored) {
    }
  }

  /**
   * v1.3.23 (PadFont v1.3.19 · PadGuard v0.3.12 · PadRemote v0.1.39 parity): start-up hygiene for
   * the remembered check and download filters ({@code update_history_filter} /
   * {@code download_history_filter}). A value that is not a String, is not one of the filter keys
   * or is longer than the cap is removed so a damaged / unknown value is never kept; a padded
   * value whose trimmed text is a valid key ({@code " 5xx "}) is migrated to the exact key once.
   * A valid choice survives restarts (정리 only, the selection itself stays).
   */
  private void cleanUpdateFilterPrefs() {
    try {
      SharedPreferences p = getSharedPreferences("ui", MODE_PRIVATE);
      java.util.Map<String, ?> all = snapshotPrefs(p);
      SharedPreferences.Editor ed = p.edit();
      boolean write = false;
      if (all.containsKey(KEY_UPDATE_HISTORY_FILTER)) {
        Object raw = all.get(KEY_UPDATE_HISTORY_FILTER);
        String valid = UpdateHistory.migrateStoredFilter(raw);
        if (valid.isEmpty()) {
          ed.remove(KEY_UPDATE_HISTORY_FILTER);
          write = true;
        } else if (!valid.equals(raw)) {
          ed.putString(KEY_UPDATE_HISTORY_FILTER, valid);
          write = true;
        }
      }
      if (all.containsKey(KEY_DOWNLOAD_HISTORY_FILTER)) {
        Object raw = all.get(KEY_DOWNLOAD_HISTORY_FILTER);
        String valid = DownloadHistory.migrateStoredFilter(raw);
        if (valid.isEmpty()) {
          ed.remove(KEY_DOWNLOAD_HISTORY_FILTER);
          write = true;
        } else if (!valid.equals(raw)) {
          ed.putString(KEY_DOWNLOAD_HISTORY_FILTER, valid);
          write = true;
        }
      }
      if (write) ed.apply();
    } catch (RuntimeException ignored) {
    }
  }

  /** v1.3.7: short check-history time (MM-dd HH:mm) so a line stays compact at 360 dp · 1.15×. */
  private String formatHistoryTime(long ms) {
    try {
      long t = Math.min(UpdateHistory.MAX_TIME_MS, Math.max(0L, ms));
      return new java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.getDefault())
          .format(new Date(t));
    } catch (RuntimeException e) {
      return String.valueOf(ms);
    }
  }

  /**
   * v1.3.25 (SmoothOS v0.6.4 parity): focuses one filter chip in the freshly rebuilt card and asks
   * its scrolling ancestors to bring it on screen, so TalkBack follows the chip the user tapped
   * (or overall 전체 after a class chip was cleared).
   */
  private static void focusChipView(View chip) {
    chip.setFocusableInTouchMode(true);
    chip.requestFocus();
    android.graphics.Rect r = new android.graphics.Rect();
    chip.getDrawingRect(r);
    chip.requestRectangleOnScreen(r, false);
  }

  /**
   * v1.3.8 audit: cleaned update error text for the card status line — ANSI/control/FORMAT
   * characters removed, whitespace folded and clipped to 120 chars (surrogate safe); an empty
   * value becomes the localized "unknown error" instead of a blank bracket.
   */
  private String cleanUpdateError(String raw) {
    String s = UpdateHistory.sanitizeError(raw);
    return s.isEmpty() ? Lang.t("update_error_unknown") : s;
  }

  /**
   * v1.2: on app launch, check GitHub quietly and pop the update dialog straight away when a newer
   * release exists. Controlled by the Settings ON/OFF toggle (default ON) and guarded by a short
   * duplicate-protection cooldown; offline / 403 responses stay silent and the same-version
   * "나중에" snooze still holds the prompt back for its window. With the toggle OFF nothing runs
   * automatically — the manual [업데이트 확인] button always works.
   */
  private void maybeAutoUpdateCheck() {
    if (updateBusy || updateChecking) return;
    if (!UpdatePopup.shouldCheckOnLaunch(
        UpdateCenter.popupEnabled(this),
        UpdateCenter.lastCheckedMs(this),
        UpdateCenter.lastCheckOk(this),
        System.currentTimeMillis())) return;
    // v1.1.6: checkQuiet — a silent check shows no busy row, so a recreated screen does not adopt it.
    UpdateCenter.checkQuiet(
        this,
        (ok, release, newer, error) -> {
          if (!alive()) return;
          if (!ok || release == null) return; // offline / 403: quiet skip
          if (TAB_SETTINGS.equals(tab)) render();
          // Respect a toggle the user turned OFF while this launch check was in flight.
          if (UpdateCenter.popupEnabled(this)
              && UpdatePopup.shouldShowDialog(
                  ok, newer, UpdateCenter.isSnoozed(this, release.version))) {
            showUpdateDialog(release);
          }
        });
  }

  /** Manual [업데이트 확인]: always immediate; shows the dialog or the status message. */
  private void onUpdateCheckClick() {
    if (updateBusy || updateChecking) return;
    updateChecking = true;
    updateBusy = true;
    updateBusyText = Lang.t("update_checking");
    updateNotice = null;
    render();
    UpdateCenter.check(
        this,
        (ok, release, newer, error) -> {
          if (!alive()) return;
          updateChecking = false;
          updateBusy = false;
          updateBusyText = "";
          if (!ok) {
            updateNotice = Lang.f("update_failed", UpdateHistory.sanitizeError(error));
            updateNoticeError = true;
            render();
          } else if (newer && release != null) {
            render();
            showUpdateDialog(release);
          } else {
            updateNotice = Lang.f("update_up_to_date", "v" + UpdateCenter.currentVersion(this));
            updateNoticeError = false;
            render();
          }
        });
  }

  /**
   * Card [업데이트 설치] (v1.1.3): installs the release the card already knows about. A verified
   * APK on disk opens the install screen directly; otherwise the latest release is re-checked
   * (the cached state has no asset URLs) and, when it is still newer, downloaded, SHA-256
   * verified and handed to the installer — same outcome as the dialog's [업데이트], one tap.
   */
  private void onUpdateInstallClick() {
    if (updateBusy || updateChecking) return;
    String pending = UpdateCenter.pendingApk(this);
    if (!pending.isEmpty()) {
      launchPendingInstall();
      return;
    }
    checkThenDownload();
  }

  /**
   * v1.3.15: [다시 다운로드] from a failed download-history detail dialog. Always re-checks the
   * latest release (the cached state has no asset URLs) and downloads it again when it is still
   * newer than the installed app — the same path as the card's [업데이트 설치] without the
   * pending-APK shortcut, so a failed attempt is retried for real.
   */
  private void startRedownload() {
    if (!alive() || updateBusy || updateChecking) return;
    checkThenDownload();
  }

  /**
   * v1.3.15: one-tap re-check then download (shared by [업데이트 설치] and [다시 다운로드]): shows
   * the busy/checking row, re-checks the latest release and downloads it when it is newer.
   */
  private void checkThenDownload() {
    updateChecking = true;
    updateBusy = true;
    updateBusyText = Lang.t("update_checking");
    updateNotice = null;
    render();
    UpdateCenter.check(
        this,
        (ok, release, newer, error) -> {
          if (!alive()) return;
          updateChecking = false;
          updateBusy = false;
          updateBusyText = "";
          if (!ok || release == null) {
            updateNotice = Lang.f("update_failed", UpdateHistory.sanitizeError(error));
            updateNoticeError = true;
            render();
          } else if (newer) {
            startUpdateDownload(release);
          } else {
            updateNotice = Lang.f("update_up_to_date", "v" + UpdateCenter.currentVersion(this));
            updateNoticeError = false;
            render();
          }
        });
  }

  /** Liquid Glass pop-up: title, message, [나중에] and [업데이트]. */
  private void showUpdateDialog(final AppUpdater.ReleaseInfo release) {
    if (!alive() || release == null) return;
    String cur = "v" + UpdateCenter.currentVersion(this);
    String newer = "v" + release.version;
    String msg = Lang.f("update_dialog_current", cur, newer);
    String summary = AppUpdater.summarizeBody(release.body, 700);
    if (!summary.isEmpty()) msg = msg + "\n\n" + summary;
    showGlassDialog(
        Lang.f("update_dialog_title", newer),
        msg,
        Lang.t("update_now"),
        Lang.t("update_later"),
        () -> startUpdateDownload(release),
        () -> UpdateCenter.snoozeVersion(this, release.version));
  }

  /** Liquid Glass dialog: translucent tint, sheen, 1dp specular border and soft shadow. */
  private void showGlassDialog(
      String title,
      String message,
      String positiveLabel,
      String negativeLabel,
      final Runnable onPositive,
      final Runnable onNegative) {
    showGlassDialog(
        title, message, positiveLabel, negativeLabel, onPositive, onNegative, false, null, null);
  }

  /**
   * Liquid Glass dialog. v1.1.8: the two buttons sit side by side only on full-width screens and
   * when the labels are short ({@code alwaysColumn} false); in a narrow window (360–480 dp) the
   * half-width button leaves ~92–152 dp of text while Russian "Открыть настройки" is 154 dp, so
   * {@link Views#actions(LinearLayout)} stacks them full width. The signature-mismatch dialog's
   * "open app settings" button is 134–346 dp in every language and always stacks.
   */
  private void showGlassDialog(
      String title,
      String message,
      String positiveLabel,
      String negativeLabel,
      final Runnable onPositive,
      final Runnable onNegative,
      final boolean alwaysColumn) {
    showGlassDialog(
        title, message, positiveLabel, negativeLabel, onPositive, onNegative, alwaysColumn, null,
        null);
  }

  /**
   * v1.3.16 (SmoothOS v0.5.4 parity): the same dialog with one optional neutral action
   * ({@code extraLabel}) beside the positive and negative ones — the failed-download detail
   * dialog's [복사]. In a button column it sits on top (neutral · negative · positive), on a wide
   * row it comes first; a null extraLabel keeps the two-button dialogs unchanged.
   */
  private void showGlassDialog(
      String title,
      String message,
      String positiveLabel,
      String negativeLabel,
      final Runnable onPositive,
      final Runnable onNegative,
      final boolean alwaysColumn,
      final String extraLabel,
      final Runnable onExtra) {
    showGlassDialogImpl(
        title, message, positiveLabel, negativeLabel, onPositive, onNegative, alwaysColumn,
        extraLabel == null ? null : new String[] {extraLabel},
        extraLabel == null ? null : new Runnable[] {onExtra},
        null,
        false);
  }

  /**
   * v1.3.18: the same dialog with a second optional neutral action and an optional selectable body
   * — the failed-download detail with a waiting APK needs [다시 다운로드] · [닫기] · [복사] ·
   * [파일 지우기] (four actions in one stacked column, never a cramped row), and its body can be
   * partially selected and copied. A null second label keeps the three-button dialogs unchanged.
   */
  private void showGlassDialog(
      String title,
      String message,
      String positiveLabel,
      String negativeLabel,
      final Runnable onPositive,
      final Runnable onNegative,
      final boolean alwaysColumn,
      final String extraLabel,
      final Runnable onExtra,
      final String extraLabel2,
      final Runnable onExtra2,
      final boolean selectableBody) {
    String[] labels = new String[] {extraLabel2, extraLabel};
    Runnable[] actions = new Runnable[] {onExtra2, onExtra};
    showGlassDialogImpl(
        title, message, positiveLabel, negativeLabel, onPositive, onNegative, alwaysColumn,
        labels, actions, null, selectableBody);
  }

  /**
   * v1.3.20 (PayCal v0.6.4 parity): the same Liquid Glass dialog with any number of neutral
   * actions stacked in one column — the [기록 요약] dialog's [복사] · [확인 기록 지우기] ·
   * [다운로드 기록 지우기] · [공유]. A null or empty extraLabels behaves like the plain 2-button
   * dialog; a null entry is skipped.
   */
  private void showGlassDialog(
      String title,
      String message,
      String positiveLabel,
      String negativeLabel,
      final Runnable onPositive,
      final Runnable onNegative,
      final boolean alwaysColumn,
      final String[] extraLabels,
      final Runnable[] extraActions,
      final boolean selectableBody) {
    showGlassDialogImpl(
        title, message, positiveLabel, negativeLabel, onPositive, onNegative, alwaysColumn,
        extraLabels, extraActions, null, selectableBody);
  }

  /**
   * v1.3.25 (SmoothOS v0.6.4 parity): the same dialog with optional per-button TalkBack
   * descriptions ({@code extraDescriptions[i]} for {@code extraLabels[i]}; null · empty keeps the
   * button's visible label) — the [기록 요약] filter shortcut buttons name their action.
   */
  private void showGlassDialog(
      String title,
      String message,
      String positiveLabel,
      String negativeLabel,
      final Runnable onPositive,
      final Runnable onNegative,
      final boolean alwaysColumn,
      final String[] extraLabels,
      final Runnable[] extraActions,
      final String[] extraDescriptions,
      final boolean selectableBody) {
    showGlassDialogImpl(
        title, message, positiveLabel, negativeLabel, onPositive, onNegative, alwaysColumn,
        extraLabels, extraActions, extraDescriptions, selectableBody);
  }

  private void showGlassDialogImpl(
      String title,
      String message,
      String positiveLabel,
      String negativeLabel,
      final Runnable onPositive,
      final Runnable onNegative,
      final boolean alwaysColumn,
      final String[] extraLabels,
      final Runnable[] extraActions,
      final String[] extraDescriptions,
      final boolean selectableBody) {
    final Dialog dialog = new Dialog(this);
    dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
    // v1.3.21 (PayCal v0.2.5 dialog height budget parity): the box is capped at 85 % of the
    // screen height and the body scrolls inside a CappedScrollView, so five or more stacked
    // buttons (the [기록 요약] dialog) never push the buttons off a short screen / large font.
    int maxHeightPx =
        NarrowLayout.dialogMaxHeightPx(getResources().getDisplayMetrics().heightPixels);
    GlassDialogBox box = new GlassDialogBox(this, maxHeightPx);
    box.setOrientation(LinearLayout.VERTICAL);
    box.setBackground(LiquidGlassDrawable.dialog(this));
    int pad = Views.dp(this, 28);
    box.setPadding(pad, pad, pad, pad);

    TextView t = new TextView(this);
    t.setText(title);
    t.setTextSize(Views.TITLE);
    t.setTypeface(Views.medium());
    t.setTextColor(ink(R.color.op_text));
    box.addView(t);

    TextView m = new TextView(this);
    m.setText(message);
    m.setTextSize(Views.BODY);
    m.setTextColor(ink(R.color.op_text_secondary));
    m.setLineSpacing(0f, 1.18f);
    // v1.3.18: a download detail body can be partially selected and copied from the text.
    if (selectableBody) m.setTextIsSelectable(true);
    CappedScrollView sv = new CappedScrollView(this);
    sv.addView(m, new FrameLayout.LayoutParams(-1, -2));
    LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(-1, -2);
    mp.setMargins(0, Views.dp(this, 10), 0, 0);
    box.addView(sv, mp);

    LinearLayout row = alwaysColumn ? Views.buttonColumn(box) : Views.actions(box);
    // v1.3.20 (PayCal v0.6.4 parity): neutral actions are a list — the [기록 요약] dialog stacks
    // [복사] · [확인 기록 지우기] · [다운로드 기록 지우기] · [공유] above [닫기]; earlier callers pass
    // at most two (the second-listed action sits on top, as before).
    if (extraLabels != null) {
      for (int i = 0; i < extraLabels.length; i++) {
        final String label = extraLabels[i];
        if (label == null) continue;
        final Runnable action =
            extraActions != null && i < extraActions.length ? extraActions[i] : null;
        Button extraBtn =
            Views.button(
                row,
                label,
                () -> {
                  dialog.dismiss();
                  if (action != null) action.run();
                });
        // v1.3.25 (SmoothOS v0.6.4 parity): a button's TalkBack text can name its action (the
        // [기록 요약] filter shortcuts read "필터 적용: 확인 · TLS 1") while keeping the label.
        if (extraDescriptions != null
            && i < extraDescriptions.length
            && extraDescriptions[i] != null
            && !extraDescriptions[i].isEmpty()) {
          extraBtn.setContentDescription(extraDescriptions[i]);
        }
      }
    }
    if (negativeLabel != null) {
      Views.button(
          row,
          negativeLabel,
          () -> {
            dialog.dismiss();
            if (onNegative != null) onNegative.run();
            if (alive()) render();
          });
    }
    Views.primaryButton(
        row,
        positiveLabel,
        () -> {
          dialog.dismiss();
          if (onPositive != null) onPositive.run();
        });

    dialog.setContentView(box);
    Window w = dialog.getWindow();
    if (w != null) {
      w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
      int width =
          Math.min(
              Views.dp(this, 520),
              getResources().getDisplayMetrics().widthPixels - Views.dp(this, 32));
      w.setLayout(Math.max(1, width), WindowManager.LayoutParams.WRAP_CONTENT);
    }
    // v1.3.24 (PadGuard v0.3.14 parity): one-shot hook that runs once this dialog closes for any
    // reason (button, back key, outside tap) — the [되돌리기] confirmation clears its kind here.
    final Runnable onDismissed = dialogDismissHook;
    dialogDismissHook = null;
    dialog.setOnDismissListener(
        d -> {
          if (onDismissed != null) onDismissed.run();
        });
    dialog.show();
  }

  /**
   * v1.3.21 (PayCal v0.2.5 CappedScrollView parity): a ScrollView that measures its content up
   * to a maximum height (px) and scrolls beyond it — short content keeps its own height. Its
   * LayoutParams stay (MATCH_PARENT, WRAP_CONTENT) and are never changed while measuring.
   */
  static final class CappedScrollView extends ScrollView {
    private int maxHeightPx;

    CappedScrollView(Context c) {
      super(c);
      setFillViewport(false);
      setVerticalScrollBarEnabled(true);
    }

    void setMaxHeight(int px) {
      int next = Math.max(0, px);
      if (next != maxHeightPx) {
        maxHeightPx = next;
        requestLayout();
      }
    }

    int getMaxHeight() {
      return maxHeightPx;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
      int mode = MeasureSpec.getMode(heightMeasureSpec);
      int size = MeasureSpec.getSize(heightMeasureSpec);
      int cap = maxHeightPx;
      if (mode == MeasureSpec.AT_MOST || mode == MeasureSpec.EXACTLY) {
        if (cap <= 0 || size <= 0) cap = size;
        else cap = Math.min(cap, size);
      }
      super.onMeasure(
          widthMeasureSpec, MeasureSpec.makeMeasureSpec(Math.max(0, cap), MeasureSpec.AT_MOST));
    }
  }

  /**
   * v1.3.21 (PayCal v0.2.5 FormDialogBox parity): the Liquid Glass dialog box. Its height is
   * capped at maxHeightPx (85 % of the screen from NarrowLayout.dialogMaxHeightPx); before the
   * scroll child is measured, the chrome outside it (padding · title · buttons) is measured and
   * the scroll area gets the rest of the budget (at least 72 dp) through
   * NarrowLayout.dialogScrollMaxPx.
   */
  static final class GlassDialogBox extends LinearLayout {
    private final int maxHeightPx;
    private final int minScrollPx;

    GlassDialogBox(Context c, int maxHeightPx) {
      super(c);
      this.maxHeightPx = Math.max(0, maxHeightPx);
      this.minScrollPx =
          Math.round(
              c.getResources().getDisplayMetrics().density * NarrowLayout.DIALOG_MIN_SCROLL_DP);
      setOrientation(VERTICAL);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
      int mode = MeasureSpec.getMode(heightMeasureSpec);
      int size = MeasureSpec.getSize(heightMeasureSpec);
      boolean windowBounded = mode == MeasureSpec.AT_MOST || mode == MeasureSpec.EXACTLY;
      int cap = maxHeightPx;
      if (windowBounded && size > 0) cap = cap <= 0 ? size : Math.min(cap, size);
      CappedScrollView scroll = null;
      int chrome = getPaddingTop() + getPaddingBottom();
      for (int i = 0; i < getChildCount(); i++) {
        View child = getChildAt(i);
        if (child.getVisibility() == GONE) continue;
        if (child instanceof CappedScrollView) {
          scroll = (CappedScrollView) child;
          LinearLayout.LayoutParams slp = (LinearLayout.LayoutParams) child.getLayoutParams();
          chrome += slp.topMargin + slp.bottomMargin;
          continue;
        }
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) child.getLayoutParams();
        int ml = lp.leftMargin, mr = lp.rightMargin, mt = lp.topMargin, mb = lp.bottomMargin;
        int childWSpec =
            getChildMeasureSpec(
                widthMeasureSpec, getPaddingLeft() + getPaddingRight() + ml + mr, lp.width);
        int childHSpec =
            getChildMeasureSpec(
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED), 0, lp.height);
        child.measure(childWSpec, childHSpec);
        chrome += child.getMeasuredHeight() + mt + mb;
      }
      if (scroll != null) {
        int scrollMax = NarrowLayout.dialogScrollMaxPx(cap, chrome, minScrollPx);
        scroll.setMaxHeight(scrollMax);
        // v1.3.23 (PadFont v1.3.20 · PadRemote v0.1.39 ScreenFit.dialogBoxCapPx parity): if the
        // fixed chrome plus the 72 dp scroll floor is taller than the 85 % budget (a short
        // window with a vertical button column), grow the box to chrome + scroll so the bottom
        // buttons stay on screen and only the body scrolls.
        cap = NarrowLayout.dialogBoxCapPx(cap, chrome, scrollMax);
      }
      super.onMeasure(
          widthMeasureSpec, MeasureSpec.makeMeasureSpec(Math.max(0, cap), MeasureSpec.AT_MOST));
    }
  }

  /**
   * Result of an in-flight release check that was adopted after a screen recreation (v1.1.6).
   * Same outcome as the manual [업데이트 확인] callback: clear the busy row, say why it failed,
   * open the update dialog when a newer release exists, or report that the app is up to date.
   */
  private void handleAdoptedCheckResult(
      boolean ok, AppUpdater.ReleaseInfo release, boolean newer, String error) {
    if (!alive()) return;
    updateChecking = false;
    updateBusy = false;
    updateBusyText = "";
    if (!ok) {
      updateNotice = Lang.f("update_failed", UpdateHistory.sanitizeError(error));
      updateNoticeError = true;
      render();
    } else if (newer && release != null) {
      render();
      showUpdateDialog(release);
    } else {
      updateNotice = Lang.f("update_up_to_date", "v" + UpdateCenter.currentVersion(this));
      updateNoticeError = false;
      render();
    }
  }

  /** Downloads + SHA-256 verification on a background thread, then opens the install screen. */
  private void startUpdateDownload(final AppUpdater.ReleaseInfo release) {
    if (updateBusy) return;
    updateBusy = true;
    updateBusyText = Lang.t("update_downloading");
    updateNotice = null;
    updateCancelRequested = false;
    // v1.3.14 audit: start the flight BEFORE the render. UpdateCenter.downloadAndVerify marks the
    // download in flight synchronously (before its worker is queued), so the render that follows
    // now sees isDownloadInFlight() == true and draws [다운로드 취소] and the progress bar right
    // away. Before, the render ran first, the flight began afterwards, and the cancel button (and
    // any bar) stayed missing until the next unrelated re-render (rotation, tab switch, theme).
    UpdateCenter.downloadAndVerify(
        this, release, release.version, downloadCallback());
    render();
  }

  /**
   * v1.3.12: the download callback for this screen — retry progress ("다시 시도 1/2") updates the
   * busy row and the completion goes to {@link #handleUpdateDownloadResult}. A recreated screen
   * adopts the same callback through UpdateCenter.adoptDownload.
   */
  private UpdateCenter.DownloadCallback downloadCallback() {
    return new UpdateCenter.DownloadCallback() {
      @Override
      public void onDownloadRetry(int retry, int totalRetries) {
        // v1.3.14 audit: once the user asked to cancel, retry/progress callbacks no longer
        // overwrite the canceling sentence (PayCal v0.5.8 parity).
        if (!alive() || updateCancelRequested) return;
        updateBusyText = Lang.f("update_download_retry", retry, totalRetries);
        // v1.3.15: the retry notice is always announced, and the next percentage announces again.
        updateAnnounceBucket = -1;
        applyUpdateBusyText(true);
      }

      @Override
      public void onDownloadProgress(long bytesRead, long totalBytes) {
        if (!alive() || updateCancelRequested) return;
        // v1.3.13: the throttled progress line (45% · 621 KB / 1.39 MB) — only the busy row's
        // text changes, no whole-page rebuild.
        updateBusyText = UpdateCenter.downloadProgressText();
        applyUpdateBusyText();
      }

      @Override
      public void onDownloaded(
          boolean ok, String fileName, String sha, String reasonKey, String detail) {
        handleUpdateDownloadResult(ok, fileName, sha, reasonKey, detail);
      }
    };
  }

  /**
   * v1.3.13: writes {@link #updateBusyText} into the UPDATE card's busy row without re-rendering
   * the page (a render would rebuild every card for each progress update). When the card is not
   * on screen (another tab, before the first render) the text is picked up on the next render
   * from {@link UpdateCenter#downloadProgressText()}.
   * v1.3.14: the horizontal progress bar is updated in the same pass.
   */
  private void applyUpdateBusyText() {
    applyUpdateBusyText(false);
  }

  /**
   * v1.3.15: writes the busy text without a rebuild and updates the contentDescription only at
   * announcement boundaries ({@link UpdateCenter#downloadAnnounceBucket} — 10% steps with a known
   * total, 1 MB steps without one) or when {@code force} is true (retry notice, canceling). The
   * view's polite live region then reads the progress at most ~11 times per download instead of
   * every 64 KB step, while the visible text still updates on every event.
   */
  private void applyUpdateBusyText(boolean force) {
    if (!alive() || updateBusyView == null) return;
    updateBusyView.setText(updateBusyText);
    boolean announce = force;
    if (!announce) {
      int bucket = UpdateCenter.downloadAnnounceBucket();
      if (bucket != updateAnnounceBucket) {
        updateAnnounceBucket = bucket;
        announce = true;
      }
    }
    if (announce) updateBusyView.setContentDescription(updateBusyText);
    applyUpdateProgressBar();
  }

  /**
   * v1.3.14: solid horizontal progress bar under the UPDATE card's progress row — a 6 dp rounded
   * track drawn by the existing single-colour SliderTrack (primary fill on the slider track,
   * 0% gradient). Hidden from TalkBack because the progress row beside it already carries the
   * same state as its contentDescription.
   */
  private ProgressBar addUpdateProgressBar(LinearLayout parent) {
    ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
    bar.setMax(100);
    bar.setProgressDrawable(new Views.SliderTrack(this));
    bar.setIndeterminateTintList(ColorStateList.valueOf(ink(R.color.op_primary)));
    bar.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    LinearLayout.LayoutParams lp =
        new LinearLayout.LayoutParams(-1, Views.dp(this, Views.GLASS_TRACK_DP));
    lp.setMargins(0, Views.dp(this, Views.SPACE_TIGHT_DP), 0, Views.dp(this, 4));
    parent.addView(bar, lp);
    return bar;
  }

  /**
   * v1.3.14: applies {@link UpdateCenter#downloadProgressBarPercent()} to the bar without a
   * rebuild — determinate 0..100 from UpdateProgress.percent, indeterminate while the total is
   * unknown, and GONE (hidden) when there is no active download or it is being cancelled.
   */
  private void applyUpdateProgressBar() {
    if (!alive() || updateProgressBar == null) return;
    int pct = UpdateCenter.downloadProgressBarPercent();
    if (pct == UpdateProgress.BAR_HIDDEN) {
      updateProgressBar.setVisibility(View.GONE);
      return;
    }
    if (updateProgressBar.getVisibility() != View.VISIBLE) {
      updateProgressBar.setVisibility(View.VISIBLE);
    }
    if (pct == UpdateProgress.BAR_INDETERMINATE) {
      if (!updateProgressBar.isIndeterminate()) updateProgressBar.setIndeterminate(true);
      return;
    }
    if (updateProgressBar.isIndeterminate()) updateProgressBar.setIndeterminate(false);
    if (updateProgressBar.getProgress() != pct) updateProgressBar.setProgress(pct);
  }

  /**
   * v1.3.12: [다운로드 취소] — interrupts the download worker. The retry pause wakes up with
   * InterruptedException and the body loop notices the flag at the next read, so the download
   * ends as cancelled with its .part removed and any earlier verified APK untouched.
   * v1.3.14 audit (PayCal v0.5.8 parity): when the background work already finished and only the
   * main-thread delivery is pending, cancelDownload() returns false — the cancel mark is undone
   * and the screen is rebuilt so the button never stays stuck on 취소하는 중….
   */
  private void cancelUpdateDownload() {
    if (!updateBusy || !UpdateCenter.isDownloadInFlight()) return;
    if (updateCancelRequested) return;
    updateCancelRequested = true;
    updateBusyText = Lang.t("update_download_canceling");
    // v1.3.13 audit: cancel first so UpdateCenter.downloadProgressText() reports the canceling
    // sentence — a render or a late progress callback can then never bring the % back.
    boolean requested = UpdateCenter.cancelDownload();
    if (!requested) {
      // v1.3.14 audit: the result is already being delivered — nothing left to interrupt.
      updateCancelRequested = false;
      updateBusyText = UpdateCenter.downloadProgressText();
      render();
      return;
    }
    if (updateBusyView != null) {
      applyUpdateBusyText(true);
    } else {
      render();
    }
  }

  /**
   * Result of the update download (v1.1.5: also called by a screen recreated mid-download via
   * UpdateCenter.adoptDownload). Runs on the main thread; clears the busy row, shows the honest
   * outcome and continues to the install screen when the verified APK is ready.
   */
  private void handleUpdateDownloadResult(
      boolean ok, String fileName, String sha, String reasonKey, String detail) {
    if (!alive()) return;
    final boolean cancelRequested = updateCancelRequested;
    updateBusy = false;
    updateBusyText = "";
    updateCancelRequested = false;
    // v1.3.14: the progress bar is hidden as soon as the download ends (complete, cancel, fail).
    if (updateProgressBar != null) updateProgressBar.setVisibility(View.GONE);
    // v1.3.14 audit (PayCal v0.5.8 parity): a cancel tapped after the worker already verified
    // the APK must not open the installer behind the user's back — say it was too late and leave
    // the verified pending APK for the [업데이트 설치] button.
    final boolean interrupted = !ok && AppUpdater.isInterruptError(detail);
    if (UpdateProgress.cancelOutcome(cancelRequested, ok, interrupted)
        == UpdateProgress.CANCEL_TOO_LATE) {
      updateNotice = Lang.t("update_download_cancel_late");
      updateNoticeError = false;
      render();
      return;
    }
    if (!ok) {
      if ("update_download_canceled".equals(reasonKey)) {
        // v1.3.12: a user cancel is not an error — say so plainly instead of a failure sentence.
        updateNotice = Lang.t("update_download_canceled");
        updateNoticeError = false;
        render();
        return;
      }
      if ("update_sha_failed".equals(reasonKey)) {
        updateNotice = Lang.t("update_sha_failed");
      } else if ("update_digest_failed".equals(reasonKey)) {
        // v1.3.17: the API digest and the published .sha256 asset disagree (no file was fetched).
        updateNotice = Lang.t("update_digest_failed");
      } else if ("update_sha_asset_failed".equals(reasonKey)) {
        // v1.3.18: the published .sha256 asset itself is damaged (len65 · name · two · empty · format).
        updateNotice = Lang.t("update_sha_asset_failed");
      } else if ("update_download_space".equals(reasonKey)) {
        updateNotice = Lang.t("update_download_space");
      } else {
        updateNotice =
            Lang.f(
                reasonKey == null ? "update_download_failed" : reasonKey,
                UpdateHistory.sanitizeError(detail));
      }
      updateNoticeError = true;
      render();
      return;
    }
    updateNotice = Lang.t("update_install_ready");
    updateNoticeError = false;
    render();
    if (!UpdateCenter.canInstall(this)) {
      UpdateCenter.setWaitingInstallPermission(this, true);
      showInstallPermissionDialog();
    } else {
      launchPendingInstall();
    }
  }

  private void showInstallPermissionDialog() {
    if (!alive()) return;
    showGlassDialog(
        Lang.t("update_permission_title"),
        Lang.t("update_permission_body"),
        Lang.t("update_open_settings"),
        Lang.t("update_later"),
        this::openInstallPermission,
        () -> {
          UpdateCenter.setWaitingInstallPermission(this, false);
          render();
        });
  }

  /** Opens Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES for PadCTS; returning resumes the install. */
  private void openInstallPermission() {
    UpdateCenter.setWaitingInstallPermission(this, true);
    if (UpdateCenter.openInstallPermissionSettings(this)) {
      updateNotice = Lang.t("update_permission_caption");
      updateNoticeError = false;
    } else {
      updateNotice = Lang.t("sc_settings_open_failed_msg");
      updateNoticeError = true;
    }
    render();
  }

  /** ACTION_VIEW on the verified APK via UpdateProvider (temporary read grant). */
  private void launchPendingInstall() {
    String pending = UpdateCenter.pendingApk(this);
    if (pending.isEmpty()) {
      updateNotice = Lang.t("update_no_apk");
      updateNoticeError = true;
      render();
      return;
    }
    if (UpdateCenter.signerState(this, pending) == UpdateCenter.SIGNER_MISMATCH) {
      updateNotice = Lang.t("update_signer_body");
      updateNoticeError = true;
      showSignerMismatchDialog();
      return;
    }
    // v1.3.22 (PadFont v1.3.19 parity): the pre-install compatibility check reuses the archive
    // read cached by the card (InstallArchiveCache) instead of calling getPackageArchiveInfo
    // again — package mismatch and downgrade block here with a clear explanation.
    final String blocked = installCompatibility(pending);
    if (!InstallCheck.OK.equals(blocked)) {
      // v1.3.26 audit (PadFont v1.3.23 parity): a minSdk / same-versionCode block names the
      // waiting APK's own compat notice in the card notice too instead of only the vague title.
      String blockedWhy = Lang.t(InstallCheck.statusKey(blocked));
      if (blockedWhy.isEmpty()
          || InstallCheck.MIN_SDK.equals(blocked)
          || InstallCheck.SAME_VERSION.equals(blocked)) {
        blockedWhy = blockedCompatNotice(pending);
      }
      if (blockedWhy.isEmpty()) blockedWhy = Lang.t("update_blocked_title");
      updateNotice = blockedWhy;
      updateNoticeError = true;
      showInstallBlockedDialog(blocked, pending);
      return;
    }
    launchPendingInstallForce();
  }

  /**
   * v1.3.22 (PadFont v1.3.19 parity): pre-install compatibility check between the running app and
   * the waiting APK — package name, signing history and version code. The archive fields come from
   * UpdateCenter.pendingInstallArchive (path · size · mtime cache shared with the card's single
   * archive read); unknown archive fields never block, the system installer stays final.
   */
  private String installCompatibility(String fileName) {
    AppUpdater.InstallArchive install = UpdateCenter.pendingInstallArchive(this, fileName);
    String archivePkg = install == null ? "" : install.packageName;
    String archiveSigners = install == null ? "" : install.signers;
    long archiveCode = install == null ? 0L : install.versionCode;
    String base =
        InstallCheck.check(
            getPackageName(),
            archivePkg,
            UpdateCenter.installedSignerFingerprints(this),
            archiveSigners,
            UpdateCenter.installedVersionCode(this),
            archiveCode);
    // v1.3.25 (SmoothOS v0.6.4 parity): the same decision also blocks an APK whose minSdk is newer
    // than this device or whose versionCode equals the installed app's (installing changes
    // nothing). Unknown archive values never block.
    AppUpdater.PendingMeta meta = UpdateCenter.pendingMeta(this, fileName);
    int minSdk = meta == null ? 0 : meta.minSdk;
    long code = archiveCode > 0L ? archiveCode : (meta == null ? 0L : meta.versionCode);
    return InstallCheck.pendingBlock(
        base, minSdk, code, Build.VERSION.SDK_INT, UpdateCenter.installedVersionCode(this));
  }

  /**
   * v1.3.26 audit (PadFont v1.3.23 parity): the compat notice of the exact file that was checked
   * ({@code fileName}), or "" when its metadata is unknown or the device/version are fine.
   */
  private String blockedCompatNotice(String fileName) {
    AppUpdater.PendingMeta meta =
        fileName == null || fileName.isEmpty() ? null : UpdateCenter.pendingMeta(this, fileName);
    if (meta == null) return "";
    return UpdateHistory.pendingCompatNotice(
        meta.minSdk,
        meta.versionCode,
        Build.VERSION.SDK_INT,
        UpdateCenter.installedVersionCode(this));
  }

  /** v1.3.22: explains why the waiting APK cannot be installed over this app (downgrade · package). */
  private void showInstallBlockedDialog(final String reason, final String fileName) {
    if (!alive()) return;
    // v1.3.25 (SmoothOS v0.6.4 parity): a minSdk / same-versionCode block is explained with the
    // waiting APK's own metadata notice, and every blocked dialog points at [파일 지우기].
    // v1.3.26 audit (PadFont v1.3.23 parity): read the metadata of the file that was actually
    // checked (fileName) instead of re-reading whatever pendingApk() returns at dialog time — a
    // pending record cleared in between used to drop the compat sentence to the generic title.
    String body = Lang.t(InstallCheck.messageKey(reason));
    if (body.isEmpty()
        || InstallCheck.MIN_SDK.equals(reason)
        || InstallCheck.SAME_VERSION.equals(reason)) {
      String compat = blockedCompatNotice(fileName);
      body = compat.isEmpty() ? Lang.t("update_blocked_title") : compat;
    }
    String hint = Lang.t("update_pending_delete_hint");
    if (!hint.isEmpty()) body = body + "\n\n" + hint;
    showGlassDialog(
        Lang.t("update_blocked_title"),
        body,
        Lang.t("update_detail_close"),
        null,
        null,
        null);
  }

  /** Opens the system install screen for the verified pending APK (no signer pre-check). */
  private void launchPendingInstallForce() {
    String pending = UpdateCenter.pendingApk(this);
    if (pending.isEmpty()) {
      updateNotice = Lang.t("update_no_apk");
      updateNoticeError = true;
      render();
      return;
    }
    if (!UpdateCenter.launchInstall(this, pending)) {
      updateNotice = Lang.f("update_install_failed", pending);
      updateNoticeError = true;
      render();
      return;
    }
    updateNotice = Lang.t("update_install_ready");
    updateNoticeError = false;
    render();
  }

  /** Explains the signature mismatch (different signing key) and offers App info → Uninstall. */
  private void showSignerMismatchDialog() {
    if (!alive()) return;
    showGlassDialog(
        Lang.t("update_signer_title"),
        Lang.t("update_signer_body"),
        Lang.t("update_signer_app_info_btn"),
        Lang.t("update_later"),
        this::openAppDetails,
        null,
        true);
  }

  /** Opens this app's system App info screen, where the user can uninstall it before a fresh install. */
  private void openAppDetails() {
    try {
      Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
      i.setData(Uri.parse("package:" + getPackageName()));
      i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      startActivity(i);
    } catch (RuntimeException e) {
      updateNotice = Lang.f("update_install_failed", UpdateHistory.sanitizeError(e.getMessage() == null ? "settings" : e.getMessage()));
      updateNoticeError = true;
      render();
    }
  }

  // ---------------------------------------------------------------- actions

  private TextView addBusyRow(LinearLayout parent, String text) {
    LinearLayout busyRow = new LinearLayout(this);
    busyRow.setGravity(Gravity.CENTER_VERTICAL);
    busyRow.setPadding(0, Views.dp(this, 4), 0, Views.dp(this, 4));
    ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleSmall);
    pb.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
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
    return bt;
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
    // v1.3.6: an explicit [상태 다시 확인] (or the hero refresh) refreshes the comparison
    // summary's status line as soon as the read completes.
    compareStatusRecheckPending = practiceCompare != null;
    refreshStatus();
  }

  /**
   * True only while this app's watcher service is actually alive in this process. padcts.sh
   * reports watcher=running from watch.pid alone, which would also be true for a leftover root
   * logcat process after the app process was killed.
   */
  private boolean watcherRunning(StatusParser.Status st) {
    return st != null && WatcherService.running;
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
                  compareStatusRecheckPending = false;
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
                // v1.3.6: reflect the completed re-check in the comparison summary sentence and
                // persist it with the comparison record so it survives recreation.
                if (compareStatusRecheckPending) {
                  compareStatusRecheckPending = false;
                  if (practiceCompare != null && result.status != null) {
                    long at = System.currentTimeMillis();
                    practiceCompareStatusAtMs = at;
                    try {
                      getSharedPreferences(DIAG_PREFS, MODE_PRIVATE)
                          .edit()
                          .putLong(KEY_PRACTICE_COMPARE_STATUS_AT, at)
                          .putString(KEY_PRACTICE_COMPARE_STATUS_KEY, practiceCompare.encode())
                          .apply();
                    } catch (RuntimeException ignored) {
                    }
                  }
                }
                // v1.1.1: after a reboot, resume a watch the user had turned on once temporary
                // root and Google are working again (the saved choice survives the reboot).
                if (WatcherService.resumeAfterBootIfWanted(MainActivity.this, result.status)) {
                  postUiDelayed(this::refreshStatusQuiet, 900);
                }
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
                if (WatcherService.resumeAfterBootIfWanted(MainActivity.this, rr.status)) {
                  postUiDelayed(this::refreshStatusQuiet, 900);
                }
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
    if (busy || triggering || practiceCompareRunning) return;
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
