// SPDX-License-Identifier: GPL-3.0-only
// PadCTS — pure-Java geometry, drag and spring rules for the native Liquid Glass tab bar (v1.2.5).
package dev.warage.padcts;

/**
 * Pure-Java rules behind the native Liquid Glass floating tab bar ({@code LiquidGlassTabBar},
 * v1.2.5), adapted from the core ideas of {@code Kashifstar151/rn-liquid-glass-bottom-tabs}
 * (draggable droplet pill, ripple/flex of the tabs under the passing pill, magnify on grab,
 * spring snap) without any React Native or external dependency.
 *
 * <p>Concentric corner formula ({@code @leem0gi} UI/UX rule): the outer capsule radius is
 * {@link #OUTER_RADIUS_DP} 28 dp, the bar's inner padding is {@link #INNER_PADDING_DP} 4 dp, so
 * the inner selection pill radius is {@code 28 − 4 = 24 dp} ({@link #INNER_RADIUS_DP}). Every
 * radius in the tab bar is derived with {@link #innerRadius(int, int)} instead of typed twice.
 *
 * <p>All motion is deterministic so the desktop JVM tests can drive the exact same numbers the
 * view uses (no Android imports).
 */
public final class TabBarMotion {
  private TabBarMotion() {}

  /** Floating capsule height and bottom margin, in dp (nav bar inset is applied by the window). */
  public static final int BAR_HEIGHT_DP = 64;
  /** Bottom margin on the 8/16/24 spacing scale (v1.2.5: 14 → 16 dp). */
  public static final int BAR_MARGIN_DP = 16;
  /** Outer capsule corner radius (dp). */
  public static final int OUTER_RADIUS_DP = 28;
  /** Padding between the outer capsule and the inner selection pill (dp). */
  public static final int INNER_PADDING_DP = 4;
  /** Inner selection pill radius: outer 28 − padding 4 = 24 dp (concentric). */
  public static final int INNER_RADIUS_DP = OUTER_RADIUS_DP - INNER_PADDING_DP;

  /** Magnify-on-grab scale (v1.2.5 steering: lens magnify 1.06–1.08). */
  public static final float GRAB_SCALE = 1.07f;
  /** Lower / upper bounds of the magnify-on-grab lens range. */
  public static final float GRAB_SCALE_MIN = 1.06f;
  public static final float GRAB_SCALE_MAX = 1.08f;
  /** Rest scale of the selection pill and the active tab. */
  public static final float REST_SCALE = 1.0f;
  /** Ripple/flex amplitude of a tab as the droplet passes over it. */
  public static final float RIPPLE_SCALE = 0.06f;
  /** Horizontal touch slop before a press turns into a drag, in dp (4 dp grid). */
  public static final float DRAG_SLOP_DP = 4f;
  /** Spring snap duration cap (ms). */
  public static final long SNAP_MS = 260L;
  /** Spring parameters (same family as the reference: damping 16, stiffness 220, mass 0.8). */
  public static final float SPRING_DAMPING = 16f;
  public static final float SPRING_STIFFNESS = 220f;
  public static final float SPRING_MASS = 0.8f;
  /** A release fling faster than this (tab slots per ms) snaps to the next tab in that direction. */
  public static final float FLING_SLOTS_PER_MS = 0.0012f;
  /** v1.2.7: minimum gap between drag boundary tick haptics (ms) so fast drags stay light. */
  public static final long BOUNDARY_HAPTIC_MIN_MS = 45L;

  /** Concentric corner formula: inner radius = outer radius − padding, clamped at 0. */
  public static int innerRadius(int outerRadius, int padding) {
    return Math.max(0, outerRadius - padding);
  }

  /** Width of one tab slot for the given bar width. */
  public static float slotWidth(float width, int count) {
    if (count <= 0 || !Float.isFinite(width) || width <= 0f) return 0f;
    return width / count;
  }

  /** Center x of a slot in the bar's own coordinate space. */
  public static float slotCenter(int index, float width, int count) {
    if (count <= 0 || !Float.isFinite(width) || width <= 0f) return 0f;
    float slot = slotWidth(width, count);
    int clamped = Math.max(0, Math.min(count - 1, index));
    return slot * clamped + slot / 2f;
  }

  /**
   * Continuous indicator position (0 … count−1) for a touch x. The pill center follows the finger
   * and is clamped to the first/last tab center so it never leaves the capsule.
   */
  public static float positionAt(float x, float width, int count) {
    if (count <= 1 || width <= 0f) return 0f;
    // v1.2.9 (PayCal v0.4.4 parity): a NaN touch position must never become a NaN indicator.
    // v1.3.3: an infinite touch coordinate is treated the same way (fail closed to slot 0).
    if (!Float.isFinite(x) || !Float.isFinite(width)) return 0f;
    float slot = slotWidth(width, count);
    float pos = (x - slot / 2f) / slot;
    return Math.max(0f, Math.min(count - 1, pos));
  }

  /** Tab index under a touch x (clamped to 0 … count−1). */
  public static int indexAt(float x, float width, int count) {
    if (count <= 0 || width <= 0f) return 0;
    if (!Float.isFinite(x) || !Float.isFinite(width)) return 0;
    int i = (int) Math.floor(x / slotWidth(width, count));
    return Math.max(0, Math.min(count - 1, i));
  }

  /**
   * v1.2.9 (PayCal v0.4.4 parity): true only for a tap that ends inside the bar and within the
   * touch slop of where it started. A press dragged off the bar and released is not a tap and
   * must not select a tab; NaN coordinates fail closed.
   */
  public static boolean isTapWithin(
      float downX, float downY, float upX, float upY, int widthPx, int heightPx, float touchSlopPx) {
    if (widthPx <= 0 || heightPx <= 0) return false;
    if (!Float.isFinite(downX)
        || !Float.isFinite(downY)
        || !Float.isFinite(upX)
        || !Float.isFinite(upY)) {
      return false;
    }
    if (upX < 0f || upX > widthPx || upY < 0f || upY > heightPx) return false;
    float slop = Math.max(0f, touchSlopPx);
    return Math.abs(upX - downX) <= slop && Math.abs(upY - downY) <= slop;
  }

  /**
   * v1.2.9 (PayCal v0.4.4 parity): scales the rect {@code [left, top, right, bottom]} stored in
   * {@code rect[0..3]} around its centre by {@code scale} and clips it inside {@code [minLeft,
   * minTop, maxRight, maxBottom]} in place (no allocation). Keeps the 1.07× magnified selection
   * pill inside the capsule glass on wide screens and at the first/last tab. A NaN scale below 1
   * is treated as 1; a NaN or negative scale never enlarges the rect.
   */
  public static void scaleRectInside(
      float[] rect, float scale, float minLeft, float minTop, float maxRight, float maxBottom) {
    if (rect == null || rect.length < 4) return;
    float s = (!Float.isFinite(scale) || scale < 1f) ? 1f : scale;
    float cx = (rect[0] + rect[2]) / 2f;
    float cy = (rect[1] + rect[3]) / 2f;
    float hw = Math.max(0f, rect[2] - rect[0]) * s / 2f;
    float hh = Math.max(0f, rect[3] - rect[1]) * s / 2f;
    float l = cx - hw, r = cx + hw, t = cy - hh, b = cy + hh;
    if (l < minLeft) l = minLeft;
    if (r > maxRight) r = maxRight;
    if (t < minTop) t = minTop;
    if (b > maxBottom) b = maxBottom;
    rect[0] = l;
    rect[1] = t;
    rect[2] = Math.max(l, r);
    rect[3] = Math.max(t, b);
  }

  /** Indicator left/right edges for a continuous position, inside the bar padding. */
  public static float indicatorLeft(float pos, float width, int count, int padding) {
    // v1.3.4 audit: a NaN or ±Infinite position/width must never become a NaN indicator rect.
    if (count <= 0 || !Float.isFinite(pos) || !Float.isFinite(width) || width <= 0f) return 0f;
    float slot = slotWidth(width, count);
    return padding + slot * pos;
  }

  /** Indicator width: one slot minus the same 4 dp padding on both sides. */
  public static float indicatorWidth(float width, int count, int padding) {
    if (count <= 0 || !Float.isFinite(width) || width <= 0f) return 0f;
    return Math.max(0f, slotWidth(width, count) - 2f * padding);
  }

  /**
   * Destination tab for a release: the nearest slot, with a velocity bias — a fast fling in one
   * direction snaps to the next slot even if the pill has not crossed the midpoint yet. The
   * reference uses a spring snap; the view animates to this target with an elastically damped
   * spring.
   */
  public static int snapTarget(float pos, float velocitySlotsPerMs, int count) {
    if (count <= 0) return 0;
    // v1.2.9 (PayCal v0.4.4 parity): NaN position/velocity falls back instead of riding through
    // Math.round(NaN) == 0 and silently snapping to the first tab. v1.3.3: infinite values too.
    if (!Float.isFinite(pos)) pos = 0f;
    if (!Float.isFinite(velocitySlotsPerMs)) velocitySlotsPerMs = 0f;
    float biased = pos;
    if (Math.abs(velocitySlotsPerMs) >= FLING_SLOTS_PER_MS) {
      biased += Math.signum(velocitySlotsPerMs) * 0.5f;
    }
    int target = Math.round(biased);
    return Math.max(0, Math.min(count - 1, target));
  }

  /**
   * v1.2.7: the tab boundary crossed when the dragged pill moves from {@code prevPos} to
   * {@code nextPos} (a continuous 0 … count−1 slot position). Returns the boundary index k
   * (between slot k−1 and k, 1 … count−1), or −1 when no integer boundary was crossed.
   *
   * <p>v1.3.1 audit (PadFont v1.3.0 / PadRemote v0.1.20 parity): a drag that stays inside one
   * slot (same floor for both positions, e.g. 1.2 → 1.4) crosses no boundary. The old code
   * returned Math.max(a, b) = 1 for it, so every move within a slot fired the boundary tick
   * haptic. Only a change of floor counts.
   */
  public static int crossedBoundary(float prevPos, float nextPos) {
    if (!Float.isFinite(prevPos) || !Float.isFinite(nextPos) || prevPos == nextPos) return -1;
    int a = (int) Math.floor(prevPos);
    int b = (int) Math.floor(nextPos);
    if (a == b) return -1;
    int boundary = Math.max(a, b);
    return boundary >= 1 ? boundary : -1;
  }

  /**
   * v1.3.4 (SmoothOS v0.4.3 / PadFont cross-patch): true when the drag event at {@code nowMs}
   * may fire a boundary tick haptic. {@code lastTickMs < 0} means no tick yet. The clock is
   * compared BEFORE subtracting: an event time that moved backwards (now < last) — including an
   * extreme value such as {@code Long.MIN_VALUE}, where {@code now - last} overflows to a positive
   * number — is never "due". The same {@link #BOUNDARY_HAPTIC_MIN_MS} 45 ms throttle applies.
   */
  public static boolean boundaryHapticDue(long lastTickMs, long nowMs) {
    if (lastTickMs < 0L) return true;
    if (nowMs < lastTickMs) return false;
    return nowMs - lastTickMs >= BOUNDARY_HAPTIC_MIN_MS;
  }

  /** Scale applied the moment the pill is grabbed (1.07, inside the 1.06–1.08 lens range). */
  public static float grabScale(boolean grabbed) {
    return grabbed ? GRAB_SCALE : REST_SCALE;
  }

  /**
   * Ripple/flex scale of a tab while the droplet pill passes over it: the tab directly under the
   * pill is at {@link #GRAB_SCALE} (1.07), its immediate neighbours flex proportionally and far tabs
   * stay at rest.
   */
  public static float rippleScale(float indicatorPos, int index) {
    // v1.2.9 (PayCal v0.4.4 elasticScale NaN parity): a NaN position means no elastic reaction.
    if (!Float.isFinite(indicatorPos)) return REST_SCALE;
    float d = Math.min(1f, Math.abs(indicatorPos - index));
    return REST_SCALE + (GRAB_SCALE - REST_SCALE) * (1f - d);
  }

  /** Immutable result of one spring integration step. */
  public static final class SpringStep {
    public final float position;
    public final float velocity;

    public SpringStep(float position, float velocity) {
      this.position = position;
      this.velocity = velocity;
    }
  }

  /**
   * Advances a damped spring (mass/stiffness/damping constants above) by {@code dtMs}.
   * Sub-stepped at ≤ 8 ms for stability so the same result holds at any frame rate. The
   * slightly under-damped constants give the elastic overshoot the reference describes.
   */
  public static SpringStep springStep(float pos, float velocity, float target, float dtMs) {
    float remaining = Math.max(0f, dtMs);
    float p = pos;
    float v = velocity;
    while (remaining > 0f) {
      float dt = Math.min(remaining, 8f) / 1000f;
      float accel = (SPRING_STIFFNESS * (target - p) - SPRING_DAMPING * v) / SPRING_MASS;
      v += accel * dt;
      p += v * dt;
      remaining -= dt * 1000f;
    }
    return new SpringStep(p, v);
  }

  /** True once the spring is visually at rest around its target. */
  public static boolean settled(float pos, float velocity, float target) {
    return Math.abs(target - pos) < 0.002f && Math.abs(velocity) < 0.01f;
  }

  /** True when a touch moved beyond the 4 dp drag slop. */
  public static boolean dragged(float downX, float x, float density) {
    if (!Float.isFinite(downX) || !Float.isFinite(x) || !Float.isFinite(density)) return false;
    return Math.abs(x - downX) > DRAG_SLOP_DP * Math.max(0.1f, density);
  }
}
