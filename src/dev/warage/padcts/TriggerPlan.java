// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts;

import java.util.ArrayList;
import java.util.List;

/**
 * Ordered trigger routes for Circle to Search (CTS) and Gemini, all executed through {@code su}.
 *
 * <p>Route facts are grounded in OPD2515 device observations from JngVedere/OPD2515_CST: the
 * direct {@code IVoiceInteractionManagerService.showSessionFromSession} call with
 * {@code omni.entry_point=1} opens CTS and without it opens Gemini; the exported Google handoff
 * activity, the {@code CLASSIC_GSA_VOICE_SEARCH} action and {@code GLOBAL_SEARCH} are its verified
 * Google entry points. The Lens / Search Live deep links close themselves on this ROM (noted in
 * its GoogleAction.java), so they are intentionally not used as fallbacks.
 */
public final class TriggerPlan {
  public static final String KIND_CTS = "cts", KIND_GEMINI = "gemini";
  public static final String STEP_WARM = "warm", STEP_DIRECT = "direct", STEP_HANDOFF = "handoff",
      STEP_VOICE = "voice", STEP_ASSIST = "assist", STEP_BARD = "bard", STEP_SEARCH = "search";

  public static final class Step {
    public final String id;
    public final String label;
    public final String command;
    public final boolean direct;

    Step(String id, String label, String command, boolean direct) {
      this.id = id;
      this.label = label;
      this.command = command;
      this.direct = direct;
    }

    @Override
    public String toString() {
      return id + ": " + command;
    }
  }

  public static final class Input {
    public final boolean googleInstalled;
    public final boolean googleMayReceiveAssist;
    public final boolean helperPresent;
    public final boolean hasBard;

    public Input(
        boolean googleInstalled,
        boolean googleMayReceiveAssist,
        boolean helperPresent,
        boolean hasBard) {
      this.googleInstalled = googleInstalled;
      this.googleMayReceiveAssist = googleMayReceiveAssist;
      this.helperPresent = helperPresent;
      this.hasBard = hasBard;
    }
  }

  private static final String NEW_TASK = " -f 0x10000000";

  private TriggerPlan() {}

  public static List<Step> forKind(String kind, Input in) {
    if (KIND_CTS.equals(kind)) return forCts(in);
    if (KIND_GEMINI.equals(kind)) return forGemini(in);
    throw new IllegalArgumentException("unknown trigger kind: " + kind);
  }

  public static List<Step> forCts(Input in) {
    List<Step> steps = new ArrayList<>();
    if (in.helperPresent && in.googleMayReceiveAssist) {
      steps.add(direct(KIND_CTS, "Google 음성 세션 직접 호출 (CTS)"));
    }
    if (in.googleInstalled) {
      steps.add(
          new Step(
              STEP_HANDOFF,
              "Google 핸드오프 액티비티",
              "am start --user 0 -n " + RootRunner.q(Commands.GSA_HANDOFF) + NEW_TASK,
              false));
      steps.add(
          new Step(
              STEP_ASSIST,
              "시스템 어시스턴트(ASSIST)",
              "am start --user 0 -a " + RootRunner.q("android.intent.action.ASSIST") + NEW_TASK,
              false));
      steps.add(searchStep());
    }
    return steps;
  }

  public static List<Step> forGemini(Input in) {
    List<Step> steps = new ArrayList<>();
    if (in.helperPresent && in.googleMayReceiveAssist) {
      steps.add(direct(KIND_GEMINI, "Google 음성 세션 직접 호출 (제미나이)"));
    }
    if (in.googleInstalled) {
      steps.add(
          new Step(
              STEP_VOICE,
              "Google 음성 검색",
              "am start --user 0 -a "
                  + RootRunner.q(Commands.GOOGLE + ".action.CLASSIC_GSA_VOICE_SEARCH")
                  + " -p "
                  + RootRunner.q(Commands.GOOGLE)
                  + NEW_TASK,
              false));
      steps.add(
          new Step(
              STEP_ASSIST,
              "시스템 어시스턴트(ASSIST)",
              "am start --user 0 -a " + RootRunner.q("android.intent.action.ASSIST") + NEW_TASK,
              false));
    }
    if (in.hasBard) {
      steps.add(
          new Step(
              STEP_BARD,
              "Gemini 앱",
              "monkey -p " + RootRunner.q(Commands.BARD) + " -c android.intent.category.LAUNCHER 1",
              false));
    }
    if (in.googleInstalled) {
      steps.add(searchStep());
    }
    return steps;
  }

  private static Step direct(String kind, String label) {
    return new Step(STEP_DIRECT, label, Commands.triggerDirectScript(kind), true);
  }

  private static Step searchStep() {
    return new Step(
        STEP_SEARCH,
        "Google 검색",
        "am start --user 0 -a "
            + RootRunner.q("android.search.action.GLOBAL_SEARCH")
            + " -p "
            + RootRunner.q(Commands.GOOGLE)
            + NEW_TASK,
        false);
  }

  /**
   * Whether a line from the resident (warm) helper means the system accepted the session request.
   * The same strict check as a one-shot direct step: {@code accepted=true} without any
   * {@code accepted=false} anywhere on the line.
   */
  public static boolean warmAccepted(String response) {
    return response != null
        && response.contains("accepted=true")
        && !response.contains("accepted=false");
  }

  /**
   * Route family shown next to the elapsed time (v0.2): the resident warm helper ("빠른 호출"),
   * the one-shot direct call ("기본 호출") or any am start / monkey fallback ("폴백").
   */
  public static String pathLabel(String viaId) {
    if (viaId == null) return null;
    if (STEP_WARM.equals(viaId)) return "빠른 호출";
    if (STEP_DIRECT.equals(viaId)) return "기본 호출";
    return "폴백";
  }

  /**
   * One-line result for the trigger callout and the last-trigger summary, e.g.
   * "제미나이 호출 완료 · 12ms (빠른 호출)". Failures keep the elapsed time when a call was tried.
   */
  public static String outcomeHeadline(
      String kind, boolean success, String viaId, long elapsedMs) {
    String name = KIND_GEMINI.equals(kind) ? "제미나이" : "서클 투 서치";
    long ms = Math.max(0L, elapsedMs);
    if (!success) {
      return elapsedMs > 0 ? name + " 호출 실패 · " + ms + "ms" : name + " 실행 실패";
    }
    String path = pathLabel(viaId);
    String head = name + " 호출 완료 · " + ms + "ms";
    return path == null ? head : head + " (" + path + ")";
  }

  /** Label of the warm fast-path step for toasts, logs and the last-trigger summary. */
  public static String warmLabel(String kind) {
    if (KIND_GEMINI.equals(kind)) return "상주 헬퍼 직접 호출 (제미나이)";
    if (KIND_CTS.equals(kind)) return "상주 헬퍼 직접 호출 (CTS)";
    throw new IllegalArgumentException("unknown trigger kind: " + kind);
  }

  /** Whether a finished step's shell result means the platform accepted the request. */
  public static boolean stepSucceeded(Step step, RootRunner.Result r) {
    if (r == null || !r.ok()) return false;
    if (step.direct) {
      String out = r.combined();
      return out.contains("accepted=true") && !out.contains("accepted=false");
    }
    return outputOk(r.combined());
  }

  /** am start / monkey often exits 0 even when it printed an error; reject those outputs. */
  public static boolean outputOk(String output) {
    if (output == null) return true;
    String o = output.toLowerCase(java.util.Locale.ROOT);
    String[] markers = {
      "error:",
      "exception",
      "permission denial",
      "does not exist",
      "no activities found",
      "aborted",
      "usage: am",
      "no activities match",
      "unable to resolve intent"
    };
    for (String marker : markers) {
      if (o.contains(marker)) return false;
    }
    return true;
  }
}
