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

    TriggerOutcome(boolean success, String viaId, String viaLabel, List<String> log) {
      this(success, viaId, viaLabel, log, 0L);
    }

    TriggerOutcome(boolean success, String viaId, String viaLabel, List<String> log, long elapsedMs) {
      this.success = success;
      this.viaId = viaId;
      this.viaLabel = viaLabel;
      this.log = log;
      this.elapsedMs = elapsedMs;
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
        return new RootRunner.Result(false, "APK에 padcts.sh가 없어요.", -1, false, "", "");
      }
      RootRunner.Result r1 = root.suWithInput(Commands.deployScriptScript(), script, 15);
      if (!r1.ok()) return r1;
      byte[] dex = readAsset("padcts/trigger-helper.dex");
      if (dex == null) {
        return new RootRunner.Result(false, "APK에 trigger-helper.dex가 없어요.", -1, false, "", "");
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
      return new ReadResult(StatusParser.parse(""), "준비 파일 배포 실패: " + d.failureDetail());
    }
    RootRunner.Result r = root.su(Commands.statusScript(), 20);
    StatusParser.Status st = StatusParser.parse(r.stdout);
    if (!r.launched) {
      return new ReadResult(st, r.failureDetail());
    }
    if (!st.rootOk) {
      String detail = r.stderr.trim();
      if (detail.length() > 300) detail = detail.substring(detail.length() - 300);
      return new ReadResult(st, detail.isEmpty() ? "su 권한을 허용하면 상태를 읽을 수 있어요." : detail);
    }
    return new ReadResult(st, null);
  }

  private static String nowIso() {
    return new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US).format(new Date());
  }

  /** Saves stock values once; never overwrites an existing backup. */
  private ActionResult ensureBackup(StatusParser.Status st) {
    if (st.backupPresent) return new ActionResult(true, "기존 백업 유지");
    BackupEnv backup = BackupEnv.fromRaw(st.raw, nowIso());
    RootRunner.Result r = root.su(Commands.backupWriteScript(backup), 15);
    if (!r.ok()) {
      return new ActionResult(false, "초기값 백업에 실패했어요: " + r.failureDetail());
    }
    return new ActionResult(true, "초기값 백업 저장");
  }

  // ---------------------------------------------------------------- one-tap setup

  public ActionResult enableGoogle(StatusParser.Status st) {
    if (!st.googleInstalled) {
      return new ActionResult(false, "Google 앱(com.google.android.googlequicksearchbox)이 설치되어 있지 않아요.");
    }
    RootRunner.Result r = root.su(Commands.enableGoogleScript(), 15);
    if (!r.ok()) return new ActionResult(false, "Google 앱 사용 설정 실패: " + r.failureDetail());
    ReadResult after = readStatus();
    if (after.status == null || !after.status.googleUsable()) {
      return new ActionResult(false, "Google 앱을 사용 설정했지만 상태 확인에 실패했어요.");
    }
    return new ActionResult(true, "Google 앱을 사용 설정했어요.");
  }

  public ActionResult applyAssistant(StatusParser.Status st) {
    if (!st.googleUsable()) {
      return new ActionResult(false, "Google 앱이 설치되어 있지 않거나 사용 중지 상태예요.");
    }
    ActionResult b = ensureBackup(st);
    if (!b.ok) return b;
    RootRunner.Result r = root.su(Commands.setAssistantScript(), 20);
    if (!r.ok()) return new ActionResult(false, "설정 실패: " + r.failureDetail());
    boolean readback =
        Commands.verifySetting(r.stdout, Commands.KEY_ASSISTANT, Commands.GOOGLE_ASSISTANT)
            && Commands.verifySetting(
                r.stdout, Commands.KEY_VOICE_INTERACTION, Commands.GOOGLE_ASSISTANT);
    ReadResult after = readStatus();
    if (!readback || after.status.assistantState() != StatusParser.ASSIST_GOOGLE) {
      return new ActionResult(false, "설정을 썼지만 다시 읽은 값이 Google이 아니에요. 다시 시도해 주세요.");
    }
    return new ActionResult(true, "Google을 기본 디지털 어시스턴트로 설정했어요.");
  }

  public ActionResult applyScreenContext(StatusParser.Status st, boolean on) {
    ActionResult b = ensureBackup(st);
    if (!b.ok) return b;
    String expected = on ? "1" : "0";
    RootRunner.Result r = root.su(Commands.screenContextScript(on), 20);
    if (!r.ok()) return new ActionResult(false, "설정 실패: " + r.failureDetail());
    boolean readback =
        Commands.verifySetting(r.stdout, Commands.KEY_ASSIST_STRUCTURE, expected)
            && Commands.verifySetting(r.stdout, Commands.KEY_ASSIST_SCREENSHOT, expected);
    ReadResult after = readStatus();
    if (!readback || after.status.screenContextOn() != on) {
      return new ActionResult(false, "설정을 썼지만 다시 읽은 값이 기대와 달라요. 다시 시도해 주세요.");
    }
    return new ActionResult(
        true, on ? "화면 읽기(화면 텍스트·스크린샷 사용)를 켰어요." : "화면 읽기를 껐어요.");
  }

  public ActionResult disableBreeno(StatusParser.Status st) {
    if (st.breenoAbsent()) {
      return new ActionResult(false, "Breeno 앱(com.heytap.speechassist)이 없어요.");
    }
    if (st.breenoDisabled()) return new ActionResult(true, "Breeno는 이미 비활성 상태예요.");
    ActionResult b = ensureBackup(st);
    if (!b.ok) return b;
    RootRunner.Result r = root.su(Commands.breenoDisableScript(), 20);
    if (!r.ok()) return new ActionResult(false, "Breeno 비활성화 실패: " + r.failureDetail());
    ReadResult after = readStatus();
    if (!after.status.breenoDisabled()) {
      return new ActionResult(false, "명령은 실행됐지만 Breeno가 아직 활성 상태로 보여요.");
    }
    return new ActionResult(true, "Breeno를 비활성화했어요. (삭제하지 않아야 하단 바 감지 로그가 남아요.)");
  }

  public ActionResult enableBreeno(StatusParser.Status st) {
    if (st.breenoAbsent()) {
      return new ActionResult(false, "Breeno 앱이 없어 복원할 수 없어요.");
    }
    if (!st.breenoDisabled()) return new ActionResult(true, "Breeno는 이미 활성 상태예요.");
    RootRunner.Result r = root.su(Commands.breenoEnableScript(), 20);
    if (!r.ok()) return new ActionResult(false, "Breeno 복원 실패: " + r.failureDetail());
    ReadResult after = readStatus();
    if (!Commands.BREENO_ENABLED.equals(after.status.breenoState)) {
      return new ActionResult(false, "명령은 실행됐지만 Breeno 상태 확인에 실패했어요.");
    }
    return new ActionResult(true, "Breeno를 다시 활성화했어요.");
  }

  public ActionResult restoreStock(StatusParser.Status st) {
    if (!st.backupPresent) {
      return new ActionResult(false, "저장된 초기값(backup.env)이 없어 순정 복구를 할 수 없어요.");
    }
    RootRunner.Result cat = root.su("cat " + RootRunner.q(Commands.BACKUP), 15);
    BackupEnv backup = BackupEnv.parse(cat.stdout);
    if (backup == null) {
      return new ActionResult(false, "backup.env를 해석하지 못했어요.");
    }
    RootRunner.Result r = root.su(Commands.restoreScript(backup), 25);
    if (!r.ok()) return new ActionResult(false, "순정 복구 실패: " + r.failureDetail());
    ReadResult after = readStatus();
    if (after.status != null && after.status.matchesBackup(backup)) {
      // Only drop the saved stock values once they read back identical, so a partial restore
      // (failed settings put / pm command, or a timeout) can be retried from backup.env.
      RootRunner.Result rm = root.su(Commands.removeBackupScript(), 10);
      if (!rm.ok()) {
        return new ActionResult(
            true, "저장해 둔 순정 값으로 되돌렸어요. (backup.env 정리는 실패했지만 값은 복구됐어요)");
      }
      return new ActionResult(true, "저장해 둔 순정 값으로 되돌렸어요.");
    }
    return new ActionResult(
        false,
        "복구 명령은 실행됐지만 일부 값이 저장된 초기값과 달라요. backup.env는 그대로 남겨 뒀으니 "
            + "[순정 복구]를 다시 시도하거나 상태 카드를 확인해 주세요.");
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
      log.add("준비 실패 · " + d.failureDetail());
      return new TriggerOutcome(false, null, null, log, msSince(startedNs));
    }
    if (WarmHelper.isAlive()) {
      String label = TriggerPlan.warmLabel(kind);
      String response = WarmHelper.request(kind, WarmHelper.REQUEST_TIMEOUT_MS);
      if (response == null) {
        log.add("✗ " + label + " · 무응답 → 1회 재시작 후 재시도");
        if (WarmHelper.start(WarmHelper.START_PING_TIMEOUT_MS)) {
          response = WarmHelper.request(kind, WarmHelper.REQUEST_TIMEOUT_MS);
        }
      }
      if (TriggerPlan.warmAccepted(response)) {
        log.add("✓ " + label + " · " + clip(response, 220));
        return new TriggerOutcome(true, TriggerPlan.STEP_WARM, label, log, msSince(startedNs));
      }
      log.add(
          "✗ "
              + label
              + (response == null
                  ? " · 응답 없음 → 기존 경로"
                  : " · " + clip(response, 220) + " → 기존 경로"));
    }
    ReadResult rr = readStatus();
    StatusParser.Status st = rr.status;
    if (!st.rootOk) {
      log.add("su 권한이 필요해요 · " + (rr.error == null ? "" : rr.error));
      return new TriggerOutcome(false, null, null, log, msSince(startedNs));
    }
    if (!st.googleUsable()) {
      log.add("Google 앱이 설치되어 있지 않거나 사용 중지 상태예요.");
      return new TriggerOutcome(false, null, null, log, msSince(startedNs));
    }
    TriggerPlan.Input in =
        new TriggerPlan.Input(
            st.googleInstalled, st.googleMayReceiveAssist(), true, hasPackage(Commands.BARD));
    List<TriggerPlan.Step> steps = TriggerPlan.forKind(kind, in);
    for (TriggerPlan.Step step : steps) {
      RootRunner.Result r = root.su(step.command, step.direct ? 20 : 12);
      boolean ok = TriggerPlan.stepSucceeded(step, r);
      String detail = r.ok() ? r.combined().trim() : r.failureDetail();
      if (detail.length() > 220) detail = detail.substring(0, 220);
      detail = detail.replace('\n', ' ');
      log.add((ok ? "✓ " : "✗ ") + step.label + (detail.isEmpty() ? "" : " · " + detail));
      if (ok) {
        return new TriggerOutcome(true, step.id, step.label, log, msSince(startedNs));
      }
    }
    return new TriggerOutcome(false, null, null, log, msSince(startedNs));
  }

  private static long msSince(long startedNs) {
    return Math.max(0L, (System.nanoTime() - startedNs) / 1_000_000L);
  }

  private static String clip(String s, int max) {
    if (s == null) return "";
    String t = s.replace('\n', ' ').trim();
    return t.length() > max ? t.substring(0, max) : t;
  }
}
