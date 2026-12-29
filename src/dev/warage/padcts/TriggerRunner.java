// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts;

import android.app.KeyguardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Shared entry point for the in-app test buttons, the Quick Settings tiles and the Breeno log
 * watcher. Checks screen state, runs the su trigger plan off the main thread, records the result
 * for the UI and reports back on the main thread.
 */
public final class TriggerRunner {
  public static final String PREFS = "padcts";
  public static final String KEY_LAST_TRIGGER = "last_trigger";
  public static final String KEY_LAST_TRIGGER_LOG = "last_trigger_log";
  /** v1.2.5: wall-clock time of the last accepted trigger, for the 2.5 s spacing rule. */
  public static final String KEY_LAST_TRIGGER_MS = "last_trigger_ms";
  public static final String EXTRA_KIND = "kind";

  public interface Callback {
    void done(CtsRepository.TriggerOutcome outcome);
  }

  private static final ExecutorService WORKER = Executors.newSingleThreadExecutor();
  private static final Handler MAIN = new Handler(Looper.getMainLooper());

  private TriggerRunner() {}

  public static String kindLabel(String kind) {
    return TriggerPlan.kindLabel(kind);
  }

  public static void trigger(
      final Context context, final String kind, final String source, final Callback callback) {
    final Context app = context.getApplicationContext();
    Languages.apply(app);
    WORKER.execute(
        () -> {
          PowerManager power = app.getSystemService(PowerManager.class);
          KeyguardManager keyguard = app.getSystemService(KeyguardManager.class);
          boolean interactive = power == null || power.isInteractive();
          boolean locked = keyguard != null && keyguard.isKeyguardLocked();
          CtsRepository.TriggerOutcome outcome;
          List<String> log = new ArrayList<>();
          // v1.2.5: distinct tests must be at least 2.5 s apart (joeyandu/ColorGoogle guide:
          // duplicate power markers are suppressed without shortening that interval). A tap that
          // arrives inside the cooldown is refused honestly instead of firing a second overlay.
          SharedPreferences prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
          long nowMs = System.currentTimeMillis();
          // v1.3.8 audit: a wrong-typed/damaged last_trigger_ms pref used to throw
          // ClassCastException on this worker before MAIN.post — the callback never fired and the
          // screen stayed "triggering" with every button disabled. Read it defensively (no cooldown
          // when unknown).
          long lastMs;
          try {
            lastMs = prefs.getLong(KEY_LAST_TRIGGER_MS, 0L);
          } catch (RuntimeException e) {
            lastMs = 0L;
          }
          if (TriggerPlan.cooldownRemainingMs(lastMs, nowMs) > 0) {
            log.add(Lang.t("trigger_interval_wait"));
            outcome =
                new CtsRepository.TriggerOutcome(
                    false, null, null, log, 0L, Practice.FAIL_COOLDOWN);
            final CtsRepository.TriggerOutcome cooldownOutcome = outcome;
            MAIN.post(
                () -> {
                  if (callback != null) callback.done(cooldownOutcome);
                });
            return;
          }
          if (!interactive) {
            log.add(Lang.t("tr_screen_off"));
            outcome =
                new CtsRepository.TriggerOutcome(
                    false, null, null, log, 0L, Practice.FAIL_SCREEN_OFF);
          } else if (locked) {
            log.add(Lang.t("tr_locked"));
            outcome =
                new CtsRepository.TriggerOutcome(
                    false, null, null, log, 0L, Practice.FAIL_LOCK);
          } else {
            try {
              outcome = new CtsRepository(app).trigger(kind);
            } catch (Throwable t) {
              String msg = t.getMessage() == null ? t.toString() : t.getMessage();
              log.add(Lang.f("error_run_failed", msg));
              outcome =
                  new CtsRepository.TriggerOutcome(
                      false, null, null, log, 0L, Practice.FAIL_CALL);
            }
          }
          // v1.3.8 audit: recording the result must not swallow the callback either — a failing
          // prefs write is ignored and the outcome is still delivered to the screen.
          try {
            record(app, kind, source, outcome);
          } catch (RuntimeException ignored) {
          }
          final CtsRepository.TriggerOutcome finalOutcome = outcome;
          MAIN.post(
              () -> {
                if (callback != null) callback.done(finalOutcome);
              });
        });
  }

  private static void record(
      Context app, String kind, String source, CtsRepository.TriggerOutcome outcome) {
    String time = new SimpleDateFormat("HH:mm", Locale.US).format(new Date());
    // v0.2: keep the elapsed time and route family in the last-trigger summary, e.g.
    // "제미나이 호출 완료 · 12ms (빠른 호출) · 14:31 (앱)".
    String summary =
        TriggerPlan.outcomeHeadline(kind, outcome.success, outcome.viaId, outcome.elapsedMs)
            + " · "
            + time
            + (source == null ? "" : " (" + source + ")");
    SharedPreferences prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    SharedPreferences.Editor editor =
        prefs
            .edit()
            .putString(KEY_LAST_TRIGGER, summary)
            .putString(KEY_LAST_TRIGGER_LOG, String.join("\n", outcome.log));
    // v1.3.3 audit: only a call that actually ran starts the 2.5 s cooldown. A pre-check
    // refusal (screen off / locked / no su / Google unusable) made no call, so stamping
    // last_trigger_ms there blocked the next try — e.g. [다시 비교] right after unlocking.
    if (Practice.startsCooldown(outcome.success, outcome.failCode)) {
      editor
          .putLong(KEY_LAST_TRIGGER_MS, System.currentTimeMillis());
    }
    editor.apply();
  }

  public static String toastText(String kind, CtsRepository.TriggerOutcome outcome) {
    String name = kindLabel(kind);
    if (outcome.success) {
      String path = TriggerPlan.pathLabel(outcome.viaId);
      String via = outcome.viaLabel == null ? "" : outcome.viaLabel;
      long ms = Math.max(0L, outcome.elapsedMs);
      return path == null
          ? Lang.f("toast_ok", name, via, ms)
          : Lang.f("toast_ok_path", name, via, ms, path);
    }
    String reason = outcome.log.isEmpty() ? Lang.t("tr_not_run") : outcome.log.get(0);
    reason = Diagnostics.clip(reason, 80);
    return Lang.f("toast_fail", name, reason);
  }
}
