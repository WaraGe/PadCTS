// Copyright 2026 이성욱 (PadCTS) — SPDX-License-Identifier: Apache-2.0
// Adapted from LiquidDroid's rounded-box lens / compact dock geometry conventions
// (https://github.com/NiladriHazra/LiquidDroid, Apache-2.0), ported to PadCTS as pure Java.
package dev.warage.padcts;

/**
 * PadCTS v2.0.2 pure geometry for the crystal glass tab dock (host JVM testable, no Android
 * imports). Ported from GuardWire's {@code TabBarMath} and extended with the compact centred
 * dock width rules (default 320 dp, 16 dp side margin, 240–720 dp clamp).
 */
public final class TabBarMath {
  private TabBarMath() {}

  /** Compact centred floating dock width (dp) — same default as GuardWire v0.0.2. */
  public static final int DOCK_WIDTH_DEFAULT_DP = 320;
  /** Lower bound of the dock width (dp). */
  public static final int DOCK_WIDTH_MIN_DP = 240;
  /** Upper bound of the dock width (dp). */
  public static final int DOCK_WIDTH_MAX_DP = 720;
  /** Minimum gap on both sides of the screen (dp). */
  public static final int DOCK_SIDE_MARGIN_DP = 16;

  /** Largest dock width that still leaves 16 dp on both sides of the screen. */
  public static int dockWidthMaxDp(int screenWidthDp) {
    int fit = screenWidthDp - 2 * DOCK_SIDE_MARGIN_DP;
    return Math.max(DOCK_WIDTH_MIN_DP, Math.min(DOCK_WIDTH_MAX_DP, fit));
  }

  /** Clamps a requested dock width (dp) to [240 dp, min(720 dp, screen − 32 dp)]. */
  public static int clampDockWidthDp(int widthDp, int screenWidthDp) {
    int max = dockWidthMaxDp(screenWidthDp);
    int min = Math.min(DOCK_WIDTH_MIN_DP, max);
    return Math.max(min, Math.min(max, widthDp));
  }

  /** Compact centred dock width in dp for the screen: 320 dp by default, clamped to fit. */
  public static int dockWidthDp(int screenWidthDp) {
    return clampDockWidthDp(DOCK_WIDTH_DEFAULT_DP, screenWidthDp);
  }

  /** Compact centred dock width in pixels for a screen width given in pixels. */
  public static int dockWidthPx(int screenWidthPx, float density) {
    if (screenWidthPx <= 0 || !Float.isFinite(density) || density <= 0f) return 0;
    int screenDp = Math.round(screenWidthPx / density);
    return Math.round(dockWidthDp(screenDp) * density);
  }

  /** Grows {@code box} (left, top, right, bottom) around its centre without leaving the capsule. */
  public static void scaleRectInside(
      float[] box, float scale, float minX, float minY, float maxX, float maxY) {
    if (box == null || box.length < 4) return;
    float s = Float.isNaN(scale) || scale < 1f ? 1f : scale;
    float cx = (box[0] + box[2]) / 2f, cy = (box[1] + box[3]) / 2f;
    float hw = (box[2] - box[0]) / 2f * s, hh = (box[3] - box[1]) / 2f * s;
    box[0] = Math.max(minX, cx - hw);
    box[1] = Math.max(minY, cy - hh);
    box[2] = Math.min(maxX, cx + hw);
    box[3] = Math.min(maxY, cy + hh);
  }

  /** Fractional pill position under a finger x inside a bar of width w with side padding pad. */
  public static float dragPosition(float x, int width, int count, int pad) {
    if (count <= 0) return 0f;
    float cell = (width - 2f * pad) / count;
    if (cell <= 0f) return 0f;
    float pos = (x - pad) / cell - 0.5f;
    return Math.max(0f, Math.min(count - 1, pos));
  }

  /** Tab slot index at x. */
  public static int indexAtX(float x, int width, int count, int pad) {
    if (count <= 0) return 0;
    float cell = (width - 2f * pad) / count;
    if (cell <= 0f) return 0;
    return Math.max(0, Math.min(count - 1, (int) ((x - pad) / cell)));
  }

  /** Pill left edge for fractional position. */
  public static float pillLeft(float pos, int width, int count, int pad) {
    if (count <= 0) return pad;
    float cell = (width - 2f * pad) / count;
    return pad + pos * cell;
  }

  /** Nearest slot for a released drag. */
  public static int nearestIndex(float pos, int count) {
    if (count <= 0) return 0;
    return Math.max(0, Math.min(count - 1, Math.round(pos)));
  }
}
