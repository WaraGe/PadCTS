// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts;

import android.content.Context;
import android.content.pm.PackageManager;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Everything PadCTS does through {@code su}: deploying the root-side script + helper dex, reading
 * status, the one-tap setup/restore actions and running the trigger fallback plan. All command
 * text comes from the pure-Java {@link Commands}/{@link TriggerPlan} builders.
 */
public final class CtsRepository {
  private static volatile boolean deployedOnce;
  /** Serializes first-time deployment so a tile trigger and a status refresh cannot race. */
  private static final Object DEPLOY_LOCK = new Object();

  public static final class ReadResult {
    public final StatusParser.Status status;
    public final String error;

    ReadResult(StatusParser.Status status, String error) {
      this.status = status;
      this.error = error;
    }
  }

  public static final class ActionResult {
    public final boolean ok;
    public final String detail;

    ActionResult(boolean ok, String detail) {
      this.ok = ok;
      this.detail = detail;
    }
  }

  public static final class TriggerOutcome {
    public final boolean success;
    public final String viaId;
    public final String viaLabel;
    public final List<String> log;
    /** Wall time from the start of trigger() to the returned outcome (v0.2). */
    public final long elapsedMs;
    /**
     * v1.3.2: short code when the call did not run or failed (Practice.FAIL_COOLDOWN / FAIL_LOCK /
     * FAIL_SCREEN_OFF / FAIL_PERMISSION / FAIL_GOOGLE / FAIL_CALL), "" when it succeeded. A code
     * only — the localized log stays in this object and is never copied into the comparison record.
     */
    public final String failCode;

    TriggerOutcome(boolean success, String viaId, String viaLabel, List<String> log) {
      this(success, viaId, viaLabel, log, 0L, "");
    }

    TriggerOutcome(boolean success, String viaId, String viaLabel, List<String> log, long elapsedMs) {
      this(success, viaId, viaLabel, log, elapsedMs, "");
    }

    TriggerOutcome(
        boolean success,
        String viaId,
        String viaLabel,
        List<String> log,
        long elapsedMs,
        String failCode) {
      this.success = success;
      this.viaId = viaId;
      this.viaLabel = viaLabel;
      this.log = log;
      this.elapsedMs = elapsedMs;
      this.failCode = Practice.knownFailCode(failCode) ? failCode : "";
    }

    /** e.g. "제미나이 호출 완료 · 12ms (빠른 호출)" — pure-Java formatting in TriggerPlan. */
    public String headline(String kind) {
      return TriggerPlan.outcomeHeadline(kind, success, viaId, elapsedMs);
    }

    /** "빠른 호출" / "기본 호출" / "폴백", or null when nothing succeeded. */
    public String pathLabel() {
      return TriggerPlan.pathLabel(viaId);
    }
  }

  private final Context app;
  private final RootRunner root;

  public CtsRepository(Context context) {
    this(context.getApplicationContext(), new RootRunner());
  }

  public CtsRepository(Context app, RootRunner root) {
    this.app = app;
    this.root = root;
  }

  // ---------------------------------------------------------------- deployment

  /** Deploys padcts.sh and trigger-helper.dex from APK assets to /data/adb/padcts. */
  public RootRunner.Result deploy() {
    synchronized (DEPLOY_LOCK) {
      byte[] script = readAsset("padcts/padcts.sh");
      if (script == null) {
        return new RootRunner.Result(false, Lang.t("repo_err_no_script"), -1, false, "", "");
      }
      RootRunner.Result r1 = root.suWithInput(Commands.deployScriptScript(), script, 15);
      if (!r1.ok()) return r1;
      byte[] dex = readAsset("padcts/trigger-helper.dex");
      if (dex == null) {
        return new RootRunner.Result(false, Lang.t("repo_err_no_dex"), -1, false, "", "");
      }
      RootRunner.Result r2 = root.suWithInput(Commands.deployHelperScript(), dex, 15);
      if (!r2.ok()) return r2;
      deployedOnce = true;
      return r2;
    }
  }

  public RootRunner.Result deployIfNeeded() {
    synchronized (DEPLOY_LOCK) {
      if (deployedOnce) {
        return new RootRunner.Result(true, null, 0, false, "deployed", "");
      }
      return deploy();
    }
  }

  private byte[] readAsset(String path) {
    try (InputStream in = app.getAssets().open(path)) {
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      byte[] buf = new byte[8192];
      int n;
      while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
      return out.toByteArray();
    } catch (IOException e) {
      return null;
    }
  }

  // ---------------------------------------------------------------- status

  public ReadResult readStatus() {
    RootRunner.Result d = deployIfNeeded();
    if (!d.ok()) {
      return new ReadResult(StatusParser.parse(""), Lang.f("repo_err_deploy", d.failureDetail()));
    }
    RootRunner.Result r = root.su(Commands.statusScript(), 20);
    StatusParser.Status st = StatusParser.parse(r.stdout);
    if (!r.launched) {
      return new ReadResult(st, r.failureDetail());
    }
    if (!st.rootOk) {
      String detail = Diagnostics.clip(r.stderr, 300);
      return new ReadResult(st, detail.isEmpty() ? Lang.t("repo_su_read_hint") : detail);
    }
    return new ReadResult(st, null);
  }

  private static String nowIso() {
    return new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US).format(new Date());
  }

  /** Saves stock values once; never overwrites an existing backup. */
  private ActionResult ensureBackup(StatusParser.Status st) {
    if (st.backupPresent) return new ActionResult(true, Lang.t("repo_backup_kept"));
    BackupEnv backup = BackupEnv.fromRaw(st.raw, nowIso());
    RootRunner.Result r = root.su(Commands.backupWriteScript(backup), 15);
    if (!r.ok()) {
      return new ActionResult(false, Lang.f("repo_backup_failed", r.failureDetail()));
    }
    return new ActionResult(true, Lang.t("repo_backup_saved"));
  }

  // ---------------------------------------------------------------- one-tap setup

  public ActionResult enableGoogle(StatusParser.Status st) {
    if (!st.googleInstalled) {
      return new ActionResult(false, Lang.t("repo_google_missing"));
    }
    RootRunner.Result r = root.su(Commands.enableGoogleScript(), 15);
    if (!r.ok()) return new ActionResult(false, Lang.f("repo_google_enable_failed", r.failureDetail()));
    ReadResult after = readStatus();
    if (after.status == null || !after.status.googleUsable()) {
      return new ActionResult(false, Lang.t("repo_google_enable_verify_failed"));
    }
    return new ActionResult(true, Lang.t("repo_google_enabled"));
  }

  public ActionResult applyAssistant(StatusParser.Status st) {
    if (!st.googleUsable()) {
      return new ActionResult(false, Lang.t("repo_google_not_usable"));
    }
    ActionResult b = ensureBackup(st);
    if (!b.ok) return b;
    RootRunner.Result r = root.su(Commands.setAssistantScript(), 20);
    if (!r.ok()) return new ActionResult(false, Lang.f("repo_setting_failed", r.failureDetail()));
    boolean readback =
        Commands.verifySetting(r.stdout, Commands.KEY_ASSISTANT, Commands.GOOGLE_ASSISTANT)
            && Commands.verifySetting(
                r.stdout, Commands.KEY_VOICE_INTERACTION, Commands.GOOGLE_ASSISTANT);
    ReadResult after = readStatus();
    if (!readback || after.status.assistantState() != StatusParser.ASSIST_GOOGLE) {
      return new ActionResult(false, Lang.t("repo_assistant_verify_failed"));
    }
    return new ActionResult(true, Lang.t("repo_assistant_set"));
  }

  public ActionResult applyScreenContext(StatusParser.Status st, boolean on) {
    ActionResult b = ensureBackup(st);
    if (!b.ok) return b;
    String expected = on ? "1" : "0";
    RootRunner.Result r = root.su(Commands.screenContextScript(on), 20);
    if (!r.ok()) return new ActionResult(false, Lang.f("repo_setting_failed", r.failureDetail()));
    boolean readback =
        Commands.verifySetting(r.stdout, Commands.KEY_ASSIST_STRUCTURE, expected)
            && Commands.verifySetting(r.stdout, Commands.KEY_ASSIST_SCREENSHOT, expected);
    ReadResult after = readStatus();
    if (!readback || after.status.screenContextOn() != on) {
      return new ActionResult(false, Lang.t("repo_setting_mismatch"));
    }
    return new ActionResult(true, on ? Lang.t("repo_screen_on") : Lang.t("repo_screen_off"));
  }

  public ActionResult disableBreeno(StatusParser.Status st) {
    if (st.breenoAbsent()) {
      return new ActionResult(false, Lang.t("repo_breeno_missing"));
    }
    if (st.breenoDisabled()) return new ActionResult(true, Lang.t("repo_breeno_already_disabled"));
    ActionResult b = ensureBackup(st);
    if (!b.ok) return b;
    RootRunner.Result r = root.su(Commands.breenoDisableScript(), 20);
    if (!r.ok()) return new ActionResult(false, Lang.f("repo_breeno_disable_failed", r.failureDetail()));
    ReadResult after = readStatus();
    if (!after.status.breenoDisabled()) {
      return new ActionResult(false, Lang.t("repo_breeno_still_active"));
    }
    return new ActionResult(true, Lang.t("repo_breeno_disabled"));
  }

  public ActionResult enableBreeno(StatusParser.Status st) {
    if (st.breenoAbsent()) {
      return new ActionResult(false, Lang.t("repo_breeno_cannot_restore"));
    }
    if (!st.breenoDisabled()) return new ActionResult(true, Lang.t("repo_breeno_already_enabled"));
    RootRunner.Result r = root.su(Commands.breenoEnableScript(), 20);
    if (!r.ok()) return new ActionResult(false, Lang.f("repo_breeno_restore_failed", r.failureDetail()));
    ReadResult after = readStatus();
    if (!Commands.BREENO_ENABLED.equals(after.status.breenoState)) {
      return new ActionResult(false, Lang.t("repo_breeno_restore_verify_failed"));
    }
    return new ActionResult(true, Lang.t("repo_breeno_restored"));
  }

  public ActionResult restoreStock(StatusParser.Status st) {
    if (!st.backupPresent) {
      return new ActionResult(false, Lang.t("repo_restore_no_backup"));
    }
    RootRunner.Result cat = root.su("cat " + RootRunner.q(Commands.BACKUP), 15);
    BackupEnv backup = BackupEnv.parse(cat.stdout);
    if (backup == null) {
      return new ActionResult(false, Lang.t("repo_restore_parse_failed"));
    }
    RootRunner.Result r = root.su(Commands.restoreScript(backup), 25);
    if (!r.ok()) return new ActionResult(false, Lang.f("repo_restore_failed", r.failureDetail()));
    ReadResult after = readStatus();
    if (after.status != null && after.status.matchesBackup(backup)) {
      // Only drop the saved stock values once they read back identical, so a partial restore
      // (failed settings put / pm command, or a timeout) can be retried from backup.env.
      RootRunner.Result rm = root.su(Commands.removeBackupScript(), 10);
      if (!rm.ok()) {
        return new ActionResult(true, Lang.t("repo_restore_cleanup_failed"));
      }
      return new ActionResult(true, Lang.t("repo_restored"));
    }
    return new ActionResult(false, Lang.t("repo_restore_mismatch"));
  }

  // ---------------------------------------------------------------- triggers

  /** Kills a leftover watcher process recorded in /data/adb/padcts/watch.pid. */
  public boolean stopWatcherProcess() {
    RootRunner.Result r = root.su(Commands.watchStopScript(), 8);
    return r.ok();
  }

  private boolean hasPackage(String pkg) {
    try {
      app.getPackageManager().getPackageInfo(pkg, 0);
      return true;
    } catch (PackageManager.NameNotFoundException e) {
      return false;
    } catch (RuntimeException e) {
      return false;
    }
  }

  /**
   * Runs the ordered fallback plan for {@code cts} or {@code gemini}. Uses su for every step.
   * Caller must already have checked screen state (interactive + unlocked).
   *
   * <p>Fast path first: while the warm resident helper is alive (started with the watcher, or by
   * an earlier retry here) one line on its stdin reaches the cached
   * {@code IVoiceInteractionManagerService} binder — no su fork, no app_process cold start, no
   * status script, no binder lookup. A dead/unresponsive helper is restarted once and the line is
   * sent once more; on any miss the original one-shot plan below runs unchanged.
   */
  public TriggerOutcome trigger(String kind) {
    final long startedNs = System.nanoTime();
    List<String> log = new ArrayList<>();
    RootRunner.Result d = deployIfNeeded();
    if (!d.ok()) {
      log.add(Lang.f("tr_log_prepare_failed", d.failureDetail()));
      return new TriggerOutcome(
          false, null, null, log, msSince(startedNs), Practice.FAIL_PERMISSION);
    }
    if (WarmHelper.isAlive()) {
      String label = TriggerPlan.warmLabel(kind);
      String response = WarmHelper.request(kind, WarmHelper.REQUEST_TIMEOUT_MS);
      if (response == null) {
        log.add(Lang.f("tr_log_no_response_retry", label));
        if (WarmHelper.start(WarmHelper.START_PING_TIMEOUT_MS)) {
          response = WarmHelper.request(kind, WarmHelper.REQUEST_TIMEOUT_MS);
        }
      }
      if (TriggerPlan.warmAccepted(response)) {
        log.add("✓ " + label + " · " + clip(response, 220));
        return new TriggerOutcome(true, TriggerPlan.STEP_WARM, label, log, msSince(startedNs));
      }
      log.add(
          response == null
              ? Lang.f("tr_log_no_response_fallback", label)
              : Lang.f("tr_log_response_fallback", label, clip(response, 220)));
    }
    ReadResult rr = readStatus();
    StatusParser.Status st = rr.status;
    if (!st.rootOk) {
      log.add(Lang.f("tr_log_su_needed", rr.error == null ? "" : rr.error));
      return new TriggerOutcome(
          false, null, null, log, msSince(startedNs), Practice.FAIL_PERMISSION);
    }
    if (!st.googleUsable()) {
      log.add(Lang.t("tr_log_google_unusable"));
      return new TriggerOutcome(false, null, null, log, msSince(startedNs), Practice.FAIL_GOOGLE);
    }
    TriggerPlan.Input in =
        new TriggerPlan.Input(
            st.googleInstalled, st.googleMayReceiveAssist(), true, hasPackage(Commands.BARD));
    List<TriggerPlan.Step> steps = TriggerPlan.forKind(kind, in);
    for (TriggerPlan.Step step : steps) {
      RootRunner.Result r = root.su(step.command, step.direct ? 20 : 12);
      boolean ok = TriggerPlan.stepSucceeded(step, r);
      String detail = r.ok() ? r.combined() : r.failureDetail();
      detail = Diagnostics.clip(detail, 220);
      log.add((ok ? "✓ " : "✗ ") + step.label + (detail.isEmpty() ? "" : " · " + detail));
      if (ok) {
        return new TriggerOutcome(true, step.id, step.label, log, msSince(startedNs));
      }
    }
    return new TriggerOutcome(false, null, null, log, msSince(startedNs), Practice.FAIL_CALL);
  }

  /**
   * v1.3.0 (issue #1 step 3): read-only screen probe for the practice comparison — is the Google
   * app / Gemini the focused or resumed app right now? Returns {@link Practice#SCREEN_OPENED},
   * {@link Practice#SCREEN_NOT_OPENED} or {@link Practice#SCREEN_UNKNOWN}; never throws and never
   * changes anything.
   */
  public int probeScreenOpen() {
    return probeScreen().state;
  }

  /**
   * v1.3.2: the same read-only screen probe with its short reason code (empty / permission /
   * no_focus) so the comparison can record why the screen was not confirmed. Never throws,
   * never changes anything, stores no output text.
   */
  public Practice.ScreenProbe probeScreen() {
    try {
      RootRunner.Result r = root.su(Commands.screenProbeScript(), 10);
      return Practice.screenProbe(
          r == null ? "" : r.combined(), Commands.GOOGLE, Commands.BARD);
    } catch (Throwable ignored) {
      return Practice.screenProbe(null, Commands.GOOGLE, Commands.BARD);
    }
  }

  private static long msSince(long startedNs) {
    return Math.max(0L, (System.nanoTime() - startedNs) / 1_000_000L);
  }

  private static String clip(String s, int max) {
    return Diagnostics.clip(s, max);
  }
}
