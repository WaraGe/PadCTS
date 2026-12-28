// SPDX-License-Identifier: GPL-3.0-only
// PadCTS — pure-Java step-by-step diagnosis for "the tile works but the bottom bar does not" (v1.2.5).
package dev.warage.padcts;

import java.util.ArrayList;
import java.util.List;

/**
 * Step-by-step diagnosis (v1.2.5, GitHub issue #1). The user says separately whether the Quick
 * Settings tile opened Circle to Search and whether holding the bottom bar opened it; the
 * diagnosis then connects those two answers to the existing read-only status checks
 * ({@link StatusCheck}, {@link StatusParser.Status}, {@link StatusCheck.Env}).
 *
 * <ul>
 *   <li><b>Tile works, bottom bar does not</b> → the gesture guide bar long-press setting, Breeno
 *       state and the log watcher are shown first (the bottom bar route depends on them).</li>
 *   <li><b>Both fail</b> → the common prerequisites (root, Google app, default assistant, screen
 *       reading) come first, because both routes share them.</li>
 *   <li><b>Only the bottom bar works</b> → the tile setup (edit panel / collapsed shade) is
 *       first.</li>
 *   <li><b>Both work</b> → confirmed; nothing else is asked.</li>
 *   <li><b>No answer yet</b> → says so honestly instead of guessing.</li>
 * </ul>
 *
 * <p>Read-only: nothing here (or in the caller) changes a system setting, toggles the watcher or
 * fires a trigger. Each item is reported as confirmed / issue / unknown / not installed /
 * disabled / not applicable — never collapsed into one vague "failed".
 *
 * <p>Self-found device notes are included from public sources:
 * <ul>
 *   <li>{@code Andrea-lyz/ColorOS-Assistant-Restore}: a system-frozen Google app is the common
 *       cause of "dispatch succeeded but the screen shows nothing", and ColorOS disables the
 *       long-press on the gesture bar when the bar is hidden.</li>
 *   <li>{@code joeyandu/ColorGoogle}: leave at least 2.5 seconds between distinct tests.</li>
 * </ul>
 */
public final class PathDiagnosis {
  private PathDiagnosis() {}

  /** Answer to "did this route open Circle to Search?" */
  public static final String RESULT_OPEN = "open";
  public static final String RESULT_FAIL = "fail";
  public static final String RESULT_UNKNOWN = "unknown";

  /** State of one finding. */
  public enum State {
    OK,
    ISSUE,
    UNKNOWN,
    NOT_INSTALLED,
    DISABLED,
    NOT_APPLICABLE
  }

  /** One diagnosis line, already localized for the active language. */
  public static final class Finding {
    public final String id;
    public final State state;
    public final String title;
    public final String detail;

    Finding(String id, State state, String title, String detail) {
      this.id = id;
      this.state = state;
      this.title = title;
      this.detail = detail;
    }
  }

  /** The ordered diagnosis: verdict callout, findings (highest priority first) and next item. */
  public static final class Plan {
    public final StatusCheck.Tone tone;
    public final String title;
    public final String body;
    public final List<Finding> findings;
    /** Title of the single next item to look at, or "" when everything is confirmed. */
    public final String nextItem;

    Plan(
        StatusCheck.Tone tone,
        String title,
        String body,
        List<Finding> findings,
        String nextItem) {
      this.tone = tone;
      this.title = title;
      this.body = body;
      this.findings = findings;
      this.nextItem = nextItem;
    }
  }

  /** Normalizes a stored answer to open / fail / unknown. */
  public static String normalizeResult(String value) {
    if (RESULT_OPEN.equals(value)) return RESULT_OPEN;
    if (RESULT_FAIL.equals(value)) return RESULT_FAIL;
    return RESULT_UNKNOWN;
  }

  /** Pill label for a finding state, localized, with 미확인/미설치/비활성 shown separately. */
  public static String stateLabel(State state) {
    if (state == null) return Lang.t("diag_state_unknown");
    switch (state) {
      case OK:
        return Lang.t("diag_state_ok");
      case ISSUE:
        return Lang.t("diag_state_issue");
      case NOT_INSTALLED:
        return Lang.t("diag_state_missing");
      case DISABLED:
        return Lang.t("diag_state_disabled");
      case NOT_APPLICABLE:
        return Lang.t("diag_state_na");
      default:
        return Lang.t("diag_state_unknown");
    }
  }

  /**
   * True when the state should use the success colour (ON) — only a confirmed OK state is
   * green; unknown/missing/disabled are neutral, issues are warnings.
   */
  public static Boolean stateOn(State state) {
    if (state == State.OK) return Boolean.TRUE;
    if (state == State.ISSUE) return Boolean.FALSE;
    return null;
  }

  /**
   * Builds the read-only diagnosis plan.
   *
   * @param tileResult answer for the Quick Settings tile (open / fail / unknown)
   * @param barResult answer for the bottom gesture bar (open / fail / unknown)
   * @param st last root status snapshot, or null when it could not be read (no root / no permission)
   * @param env local device facts (notifications, watcher, warm helper)
   */
  public static Plan evaluate(
      String tileResult, String barResult, StatusParser.Status st, StatusCheck.Env env) {
    String tile = normalizeResult(tileResult);
    String bar = normalizeResult(barResult);
    boolean tileOpen = RESULT_OPEN.equals(tile);
    boolean tileFail = RESULT_FAIL.equals(tile);
    boolean barOpen = RESULT_OPEN.equals(bar);
    boolean barFail = RESULT_FAIL.equals(bar);

    if (st == null || !st.rootOk) {
      // Honest "no check permission" case: we cannot verify anything that needs su.
      List<Finding> findings = new ArrayList<>();
      findings.add(rootFinding(st));
      findings.add(googleFinding(st));
      findings.add(gestureFinding());
      return new Plan(
          StatusCheck.Tone.WARNING,
          Lang.t("diag_verdict_need_root_title"),
          Lang.t("diag_verdict_need_root_body"),
          findings,
          rootFinding(st).title);
    }

    // Order the findings by which route works.
    boolean barOnlyProblem = tileOpen && !barOpen; // tile works, bar failed or unanswered
    boolean bothFail = tileFail && barFail;
    boolean barOnlyWorks = barOpen && tileFail;

    List<Finding> common = new ArrayList<>();
    common.add(rootFinding(st));
    common.add(googleFinding(st));
    common.add(assistantFinding(st));
    common.add(screenFinding(st));

    List<Finding> barRoute = new ArrayList<>();
    barRoute.add(gestureFinding());
    barRoute.add(breenoFinding(st));
    barRoute.add(watchFinding(env));
    barRoute.add(googleFrozenFinding(st));

    List<Finding> tileRoute = new ArrayList<>();
    tileRoute.add(tileFinding(tile));

    List<Finding> ordered = new ArrayList<>();
    StatusCheck.Tone tone;
    String title;
    String body;
    if (tileOpen && barOpen) {
      tone = StatusCheck.Tone.SUCCESS;
      title = Lang.t("diag_verdict_both_ok_title");
      body = Lang.t("diag_verdict_both_ok_body");
      // Both routes confirmed: keep the common checks visible but nothing is "next".
      ordered.addAll(common);
      ordered.addAll(barRoute);
    } else if (barOnlyProblem) {
      // Tile works → gesture + Breeno first (issue #1 priority rule).
      tone = StatusCheck.Tone.WARNING;
      title = Lang.t("diag_verdict_tile_only_title");
      body = Lang.t("diag_verdict_tile_only_body");
      ordered.addAll(barRoute);
      ordered.addAll(common);
      ordered.addAll(tileRoute);
    } else if (bothFail) {
      // Both fail → common prerequisites first (issue #1 priority rule).
      tone = StatusCheck.Tone.DANGER;
      title = Lang.t("diag_verdict_both_fail_title");
      body = Lang.t("diag_verdict_both_fail_body");
      ordered.addAll(common);
      ordered.addAll(barRoute);
      ordered.addAll(tileRoute);
    } else if (barOnlyWorks) {
      tone = StatusCheck.Tone.WARNING;
      title = Lang.t("diag_verdict_bar_only_title");
      body = Lang.t("diag_verdict_bar_only_body");
      ordered.addAll(tileRoute);
      ordered.addAll(common);
      ordered.addAll(barRoute);
    } else if (tileOpen || barOpen) {
      tone = StatusCheck.Tone.INFO;
      title = Lang.t("diag_verdict_partial_title");
      body = Lang.t("diag_verdict_partial_body");
      ordered.addAll(common);
      ordered.addAll(barRoute);
      ordered.addAll(tileRoute);
    } else {
      tone = StatusCheck.Tone.INFO;
      title = Lang.t("diag_verdict_unknown_title");
      body = Lang.t("diag_verdict_unknown_body");
      ordered.addAll(common);
      ordered.addAll(barRoute);
      ordered.addAll(tileRoute);
    }

    String next = "";
    if (!(tileOpen && barOpen)) {
      for (Finding f : ordered) {
        if (f.state == State.ISSUE || f.state == State.NOT_INSTALLED || f.state == State.DISABLED) {
          next = f.title;
          break;
        }
      }
      if (next.isEmpty()) {
        for (Finding f : ordered) {
          if (f.state == State.UNKNOWN) {
            next = f.title;
            break;
          }
        }
      }
    }
    return new Plan(tone, title, body, ordered, next);
  }

  private static Finding rootFinding(StatusParser.Status st) {
    if (st != null && st.rootOk) {
      return new Finding(
          "root", State.OK, Lang.t("item_root"), Lang.t("diag_detail_root_ok"));
    }
    return new Finding(
        "root",
        State.ISSUE,
        Lang.t("item_root"),
        Lang.t("diag_detail_root_need") + "\n" + StatusCheck.rootGuide());
  }

  private static Finding googleFinding(StatusParser.Status st) {
    if (st == null || !st.googleInstalled) {
      return new Finding(
          "google",
          State.NOT_INSTALLED,
          Lang.t("item_google"),
          Lang.t("diag_detail_google_missing"));
    }
    if (!st.googleEnabled) {
      return new Finding(
          "google",
          State.DISABLED,
          Lang.t("item_google"),
          Lang.t("diag_detail_google_disabled"));
    }
    return new Finding("google", State.OK, Lang.t("item_google"), Lang.t("diag_detail_google_ok"));
  }

  private static Finding assistantFinding(StatusParser.Status st) {
    if (st == null) {
      return new Finding(
          "assistant", State.UNKNOWN, Lang.t("item_assistant"), Lang.t("diag_detail_assist_unknown"));
    }
    int a = st.assistantState();
    if (a == StatusParser.ASSIST_GOOGLE) {
      return new Finding(
          "assistant", State.OK, Lang.t("item_assistant"), Lang.t("diag_detail_assist_ok"));
    }
    if (a == StatusParser.ASSIST_UNSET) {
      return new Finding(
          "assistant",
          State.UNKNOWN,
          Lang.t("item_assistant"),
          Lang.t("diag_detail_assist_need"));
    }
    return new Finding(
        "assistant", State.ISSUE, Lang.t("item_assistant"), Lang.t("diag_detail_assist_need"));
  }

  private static Finding screenFinding(StatusParser.Status st) {
    if (st == null) {
      return new Finding(
          "screen", State.UNKNOWN, Lang.t("item_screen"), Lang.t("diag_detail_screen_off"));
    }
    if (st.screenContextOn()) {
      return new Finding("screen", State.OK, Lang.t("item_screen"), Lang.t("diag_detail_screen_ok"));
    }
    return new Finding("screen", State.ISSUE, Lang.t("item_screen"), Lang.t("diag_detail_screen_off"));
  }

  /** The gesture guide-bar long-press setting cannot be read with PadCTS' 5 permissions. */
  private static Finding gestureFinding() {
    return new Finding(
        "gesture",
        State.UNKNOWN,
        Lang.t("diag_item_gesture"),
        Lang.t("diag_detail_gesture"));
  }

  private static Finding breenoFinding(StatusParser.Status st) {
    if (st.breenoAbsent()) {
      return new Finding(
          "breeno",
          State.NOT_INSTALLED,
          Lang.t("item_breeno"),
          Lang.t("diag_detail_breeno_absent"));
    }
    if (st.breenoDisabled()) {
      return new Finding(
          "breeno", State.OK, Lang.t("item_breeno"), Lang.t("diag_detail_breeno_ok"));
    }
    return new Finding(
        "breeno", State.ISSUE, Lang.t("item_breeno"), Lang.t("diag_detail_breeno_enabled"));
  }

  private static Finding watchFinding(StatusCheck.Env env) {
    boolean running = env != null && env.watcherServiceRunning;
    boolean reconnecting = running && env.watcherReconnecting;
    if (reconnecting) {
      return new Finding(
          "watch",
          State.ISSUE,
          Lang.t("item_watch"),
          Lang.t("diag_detail_watch_reconnecting"));
    }
    if (running) {
      return new Finding("watch", State.OK, Lang.t("item_watch"), Lang.t("diag_detail_watch_on"));
    }
    return new Finding(
        "watch", State.ISSUE, Lang.t("item_watch"), Lang.t("diag_detail_watch_off"));
  }

  private static Finding googleFrozenFinding(StatusParser.Status st) {
    if ("1".equals(st.googleFrozen)) {
      return new Finding(
          "google_frozen",
          State.ISSUE,
          Lang.t("diag_item_google_frozen"),
          Lang.t("diag_detail_frozen"));
    }
    if ("0".equals(st.googleFrozen)) {
      return new Finding(
          "google_frozen",
          State.OK,
          Lang.t("diag_item_google_frozen"),
          Lang.t("diag_detail_frozen_ok"));
    }
    return new Finding(
        "google_frozen",
        State.UNKNOWN,
        Lang.t("diag_item_google_frozen"),
        Lang.t("diag_detail_frozen_unknown"));
  }

  private static Finding tileFinding(String tile) {
    if (RESULT_FAIL.equals(tile)) {
      return new Finding(
          "tile", State.ISSUE, Lang.t("diag_item_tile"), Lang.t("diag_detail_tile_guide"));
    }
    if (RESULT_OPEN.equals(tile)) {
      return new Finding("tile", State.OK, Lang.t("diag_item_tile"), Lang.t("diag_detail_tile_ok"));
    }
    return new Finding(
        "tile", State.UNKNOWN, Lang.t("diag_item_tile"), Lang.t("diag_detail_tile_unknown"));
  }
}
