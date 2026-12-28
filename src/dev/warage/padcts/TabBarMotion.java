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
    if (count <= 0 || width <= 0f) return 0f;
    return width / count;
  }

  /** Center x of a slot in the bar's own coordinate space. */
  public static float slotCenter(int index, float width, int count) {
    if (count <= 0 || width <= 0f) return 0f;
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
    float slot = slotWidth(width, count);
    float pos = (x - slot / 2f) / slot;
    return Math.max(0f, Math.min(count - 1, pos));
  }

  /** Tab index under a touch x (clamped to 0 … count−1). */
  public static int indexAt(float x, float width, int count) {
    if (count <= 0 || width <= 0f) return 0;
    int i = (int) Math.floor(x / slotWidth(width, count));
    return Math.max(0, Math.min(count - 1, i));
  }

  /** Indicator left/right edges for a continuous position, inside the bar padding. */
  public static float indicatorLeft(float pos, float width, int count, int padding) {
    if (count <= 0) return 0f;
    float slot = slotWidth(width, count);
    return padding + slot * pos;
  }

  /** Indicator width: one slot minus the same 4 dp padding on both sides. */
  public static float indicatorWidth(float width, int count, int padding) {
    if (count <= 0) return 0f;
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
   */
  public static int crossedBoundary(float prevPos, float nextPos) {
    if (Float.isNaN(prevPos) || Float.isNaN(nextPos) || prevPos == nextPos) return -1;
    int a = (int) Math.floor(prevPos);
    int b = (int) Math.floor(nextPos);
    int boundary = Math.max(a, b);
    return boundary >= 1 ? boundary : -1;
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
    return Math.abs(x - downX) > DRAG_SLOP_DP * Math.max(0.1f, density);
  }
}
