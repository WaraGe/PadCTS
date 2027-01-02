// Copyright 2026 이성욱 (PadCTS) — SPDX-License-Identifier: Apache-2.0
// Crystal glass spring response ported from LiquidDroid (https://github.com/NiladriHazra/LiquidDroid,
// Apache-2.0). The response-time convention (reach the target in roughly one response time,
// settle without overshoot) matches LiquidDroid's BoundedSpring / Free lens responses
// (0.155s lift, 0.225s release). Pure Java so the desktop JVM tests cover the curve.
package dev.warage.padcts;

/**
 * PadCTS v2.0.2 critically damped spring curve (no overshoot) for the crystal glass tab bar pill
 * snap and the touch lift on glass.
 *
 * <p>The previous under-damped {@code TabBarMotion.springStep} bounced past the target
 * ("팅팅거리는" motion). This port keeps every transition critically damped:
 * {@code 1 − (1 + u)e^(−u)} with {@code u = elapsedSec / responseSec} — it approaches the target
 * monotonically and never overshoots.
 */
public final class Spring {
  private Spring() {}

  /** v2.0.2 fast motion baseline: 140 ms for a pill snap (matches GuardWire's 140 ms default). */
  public static final int ANIM_DEFAULT_MS = 140;
  /** Pill snap duration (ms): seven response times at {@link #ANIM_DEFAULT_MS}. */
  public static final long SNAP_MS = ANIM_DEFAULT_MS;
  /** Press lift duration (ms) scaled from LiquidDroid's 0.155 s lift at the 140 ms baseline. */
  public static final long PRESS_MS = 155L;
  /** Release duration (ms) scaled from LiquidDroid's 0.225 s release at the 140 ms baseline. */
  public static final long RELEASE_MS = 225L;
  /** LiquidDroid reference responses (seconds). */
  public static final float PRESS_RESPONSE_S = 0.155f;
  public static final float RELEASE_RESPONSE_S = 0.225f;

  /**
   * Response time (seconds) whose seven-response animation length equals {@code durationMs}:
   * {@link #durationMs(float)} is {@code response × 7000}, so an animator running for
   * {@code durationMs} follows the same critically damped curve shape at every duration.
   */
  public static float responseForMs(long durationMs) {
    if (durationMs <= 0L) return 0f;
    return durationMs / 7000f;
  }

  /** Normalised critically damped step response 0→1 for {@code elapsedSec} at {@code responseSec}. */
  public static float fraction(float responseSec, float elapsedSec) {
    if (responseSec <= 0f) return 1f;
    if (elapsedSec <= 0f) return 0f;
    float u = elapsedSec / responseSec;
    return 1f - (1f + u) * (float) Math.exp(-u);
  }

  /** Value of a critically damped spring that started at {@code from} and aims at {@code to}. */
  public static float value(float from, float to, float responseSec, float elapsedSec) {
    return from + (to - from) * fraction(responseSec, elapsedSec);
  }

  /** Animation length: seven response times leaves under 0.6% of the travel. */
  public static long durationMs(float responseSec) {
    return Math.max(1L, Math.round(Math.max(0.01f, responseSec) * 7000f));
  }
}
