// Copyright 2026 이성욱 (PadCTS) — SPDX-License-Identifier: Apache-2.0
// Crystal glass drawable ported from GuardWire v0.0.1–v0.0.3 (Apache-2.0), extended with the
// PadCTS v2.0.2 crystal dock capsule + sliding selection pill (LiquidDroid lens optics, AGSL on
// API 33+ and a pure Canvas crystal fallback below).
package dev.warage.padcts;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.view.animation.LinearInterpolator;
import java.lang.ref.WeakReference;
import java.util.ArrayList;

/**
 * {@link Drawable} wrapper for the PadCTS v2.0.2 crystal glass (GuardWire port).
 *
 * <ul>
 *   <li>{@link #capsule(Context, int, int)} — the floating bottom dock: an outer crystal capsule
 *       (56 dp tall inside the 64 dp bar view, 28 dp radius) plus a concentric sliding selection
 *       pill (24 dp radius = 28 − 4) drawn by {@link CrystalGlass} (LiquidDroid AGSL lens on
 *       API 33+, Canvas crystal fallback below). Opacity follows the existing dock transparency
 *       slider ({@link UiTokens#crystalDockCapsuleAlpha}); the pill glides with a critically
 *       damped {@link Spring} over {@link Spring#SNAP_MS} (140 ms) — no bounce.</li>
 *   <li>{@link #button(Context, int)} · {@link #chip(Context, boolean)} — neutral monochrome
 *       crystal surfaces for other controls.</li>
 * </ul>
 */
final class CrystalGlassDrawable extends Drawable {
  static final int KIND_SURFACE = 0;
  /** Monochrome primary CTA: #111111 on light, #FFFFFF on dark. */
  static final int KIND_ACCENT = 1;
  static final int KIND_DANGER = 2;

  /** Duration (ms) of the sliding pill glide — critically damped, 140 ms fast motion. */
  public static final long INDICATOR_MS = Spring.SNAP_MS;
  /** Shadow room around the 56 dp capsule inside the 64 dp bar view (dp). */
  static final int DOCK_INSET_DP = 4;

  private static final ArrayList<WeakReference<CrystalGlassDrawable>> LIVE = new ArrayList<>();

  private final boolean dark;
  private final boolean dock;
  private final float density;
  private final float radiusPx;
  private final int baseColor;
  private final int fallbackKind;
  private final int glassAlpha;
  private final float power;
  private final float depth;

  // Crystal dock state.
  private int dockPercent = GlassOpacity.DEFAULT_DOCK;
  private int indicatorIndex;
  private int indicatorCount;
  private float indicatorPos = -1f;
  private float indicatorScale = 1f;
  private float energy;
  private float pointerX = -1f;
  private float pointerY = -1f;
  private ValueAnimator indicatorAnim;
  private final float[] pillBox = new float[4];

  private int drawableAlpha = 255;

  private CrystalGlassDrawable(
      boolean dark,
      boolean dock,
      float density,
      float radiusPx,
      int baseColor,
      int fallbackKind,
      int glassAlpha,
      float power,
      float depth) {
    this.dark = dark;
    this.dock = dock;
    this.density = density;
    this.radiusPx = radiusPx;
    this.baseColor = baseColor;
    this.fallbackKind = fallbackKind;
    this.glassAlpha = glassAlpha;
    this.power = power;
    this.depth = depth;
  }

  /** Floating bottom tab dock: outer crystal capsule + sliding pill (dock transparency slider). */
  static CrystalGlassDrawable capsule(Context context, int initialIndex, int count) {
    float d = context.getResources().getDisplayMetrics().density;
    boolean dark = ThemePreference.dark(context);
    CrystalGlassDrawable drawable =
        new CrystalGlassDrawable(
            dark,
            true,
            d,
            UiTokens.TAB_OUTER_RADIUS_DP * d,
            UiTokens.crystalCapsuleBase(dark),
            -1,
            UiTokens.crystalDockCapsuleAlpha(dark, GlassOpacity.DEFAULT_DOCK),
            UiTokens.GLASS_POWER_CAPSULE,
            UiTokens.GLASS_DEPTH_CAPSULE);
    drawable.dockPercent = LiquidGlassDrawable.currentDockPercent(context);
    drawable.indicatorCount = Math.max(0, count);
    drawable.indicatorIndex = Math.max(0, initialIndex);
    drawable.indicatorPos = drawable.indicatorIndex;
    LIVE.add(new WeakReference<>(drawable));
    if (LIVE.size() > 64) pruneLive();
    return drawable;
  }

  /** Standalone crystal pill (selection indicator outside the dock). */
  static CrystalGlassDrawable pill(Context context) {
    float d = context.getResources().getDisplayMetrics().density;
    boolean dark = ThemePreference.dark(context);
    return new CrystalGlassDrawable(
        dark,
        false,
        d,
        UiTokens.TAB_PILL_RADIUS_DP * d,
        UiTokens.crystalPillBase(dark),
        1,
        UiTokens.GLASS_ALPHA_PILL_LIGHT,
        UiTokens.GLASS_POWER_PILL,
        UiTokens.GLASS_DEPTH_PILL);
  }

  /** Button glass: surface (neutral) or primary (monochrome black/white CTA). */
  static CrystalGlassDrawable button(Context context, int kind) {
    float d = context.getResources().getDisplayMetrics().density;
    boolean dark = ThemePreference.dark(context);
    int base;
    int fallbackKind;
    int alpha;
    if (kind == KIND_ACCENT) {
      base = UiTokens.selectedTabInk(dark);
      fallbackKind = 3;
      alpha = 0xF4;
    } else if (kind == KIND_DANGER) {
      base = UiTokens.GLASS_BASE_DANGER;
      fallbackKind = 4;
      alpha = 0xF4;
    } else {
      base = UiTokens.crystalSurfaceBase(dark);
      fallbackKind = 2;
      alpha = dark ? 0xE0 : 0xE8;
    }
    return new CrystalGlassDrawable(
        dark,
        false,
        d,
        UiTokens.BUTTON_RADIUS_DP * d,
        base,
        fallbackKind,
        alpha,
        UiTokens.GLASS_POWER_BUTTON,
        UiTokens.GLASS_DEPTH_BUTTON);
  }

  /** Chip glass: monochrome primary crystal when selected, neutral crystal otherwise. */
  static CrystalGlassDrawable chip(Context context, boolean selected) {
    float d = context.getResources().getDisplayMetrics().density;
    boolean dark = ThemePreference.dark(context);
    int base = selected ? UiTokens.selectedTabInk(dark) : UiTokens.crystalSurfaceBase(dark);
    int fallbackKind = selected ? 3 : 2;
    int alpha = selected ? 0xF2 : (dark ? 0xDC : 0xE4);
    return new CrystalGlassDrawable(
        dark,
        false,
        d,
        UiTokens.TAB_PILL_RADIUS_DP * d,
        base,
        fallbackKind,
        alpha,
        UiTokens.GLASS_POWER_CHIP,
        UiTokens.GLASS_DEPTH_CHIP);
  }

  // ---------------------------------------------------------------- dock indicator API

  /**
   * Moves the selection pill to {@code index} of {@code count} slots. With {@code animate} the
   * pill glides from its current position with a critically damped {@link Spring} over
   * {@link #INDICATOR_MS} ms.
   */
  void setIndicator(int index, int count, boolean animate) {
    if (count <= 0) {
      indicatorCount = 0;
      indicatorPos = -1f;
      return;
    }
    int target = Math.max(0, Math.min(count - 1, index));
    indicatorCount = count;
    indicatorIndex = target;
    if (indicatorAnim != null) {
      indicatorAnim.cancel();
      indicatorAnim = null;
    }
    if (!animate || indicatorPos < 0f || indicatorPos == target) {
      indicatorPos = target;
      invalidateSelf();
      return;
    }
    final float from = indicatorPos;
    final float to = target;
    final float response = Spring.responseForMs(INDICATOR_MS);
    ValueAnimator anim = ValueAnimator.ofFloat(0f, 1f);
    anim.setDuration(INDICATOR_MS);
    anim.setInterpolator(new LinearInterpolator());
    anim.addUpdateListener(
        a -> {
          float elapsedMs = ((Float) a.getAnimatedValue()) * INDICATOR_MS;
          indicatorPos = Spring.value(from, to, response, elapsedMs / 1000f);
          invalidateSelf();
        });
    indicatorAnim = anim;
    anim.start();
  }

  /** Live float indicator position (slot units 0 … count−1) while drag-to-select is moving. */
  void setIndicatorPosition(float position) {
    if (indicatorCount <= 0) return;
    if (Float.isNaN(position)) return;
    if (indicatorAnim != null) {
      indicatorAnim.cancel();
      indicatorAnim = null;
    }
    float clamped = Math.max(0f, Math.min(indicatorCount - 1, position));
    if (clamped == indicatorPos) return;
    indicatorPos = clamped;
    invalidateSelf();
  }

  /** Magnify-on-grab scale of the selection pill (1.0 at rest, 1.06–1.08 while grabbed). */
  void setIndicatorScale(float scale) {
    if (Float.isNaN(scale)) return;
    float s = Math.max(1f, Math.min(TabBarMotion.GRAB_SCALE_MAX, scale));
    if (Math.abs(s - indicatorScale) < 0.0005f) return;
    indicatorScale = s;
    invalidateSelf();
  }

  /** Current scale applied to the selection pill (for tests / callers). */
  float indicatorScale() {
    return indicatorScale;
  }

  /** Current indicator slot index (target while animating). */
  int indicatorIndex() {
    return indicatorIndex;
  }

  /** Current (possibly mid-animation or mid-drag) indicator position in slot units. */
  float indicatorPosition() {
    return indicatorPos;
  }

  /** Press-lift spring energy 0..1 fed to the AGSL touch highlight. */
  void setEnergy(float value) {
    float e = Float.isNaN(value) ? 0f : Math.max(0f, Math.min(1f, value));
    if (Math.abs(e - energy) < 0.0005f) return;
    energy = e;
    invalidateSelf();
  }

  float energy() {
    return energy;
  }

  /** Touch position in view coordinates (px) for the AGSL touch highlight. */
  void setPointer(float x, float y) {
    if (Float.isNaN(x) || Float.isNaN(y) || Float.isInfinite(x) || Float.isInfinite(y)) return;
    pointerX = x;
    pointerY = y;
    invalidateSelf();
  }

  /** Sets the dock transparency for this surface (0–100 %) without saving. */
  void setDockPercent(int percent) {
    int p = GlassOpacity.clamp(percent);
    if (p == dockPercent) return;
    dockPercent = p;
    invalidateSelf();
  }

  int dockPercent() {
    return dockPercent;
  }

  /** Repaints every live crystal dock at {@code percent} while the dock slider moves. */
  static void previewDockPercent(int percent) {
    int p = GlassOpacity.clamp(percent);
    pruneLive();
    for (int i = 0; i < LIVE.size(); i++) {
      CrystalGlassDrawable d = LIVE.get(i).get();
      if (d == null || !d.dock) continue;
      d.setDockPercent(p);
    }
  }

  private static void pruneLive() {
    for (int i = LIVE.size() - 1; i >= 0; i--) {
      if (LIVE.get(i).get() == null) LIVE.remove(i);
    }
  }

  // ---------------------------------------------------------------- drawing

  @Override
  public void draw(Canvas canvas) {
    android.graphics.Rect b = getBounds();
    float w = b.width(), h = b.height();
    if (w <= 0f || h <= 0f) return;
    int alpha = UiTokens.scaleAlpha(glassAlpha, drawableAlpha);
    if (!dock) {
      CrystalGlass.draw(
          canvas,
          b.left,
          b.top,
          b.right,
          b.bottom,
          radiusPx,
          baseColor,
          CrystalGlass.fallbackFill(dark, fallbackKind),
          power,
          depth,
          alpha,
          0f,
          0f,
          0f,
          dark);
      return;
    }

    // Crystal dock: 4 dp shadow room inside the 64 dp bar view → 56 dp capsule, 28 dp radius.
    float inset = DOCK_INSET_DP * density;
    float l = b.left + inset, t = b.top + inset, r = b.right - inset, bot = b.bottom - inset;
    int capAlpha = UiTokens.crystalDockCapsuleAlpha(dark, dockPercent);
    capAlpha = UiTokens.scaleAlpha(capAlpha, drawableAlpha);
    float ptx = pointerX >= 0f ? pointerX - l : 0f;
    float pty = pointerY >= 0f ? pointerY - t : 0f;
    CrystalGlass.draw(
        canvas,
        l,
        t,
        r,
        bot,
        radiusPx,
        UiTokens.crystalCapsuleBase(dark),
        CrystalGlass.fallbackFill(dark, 0),
        UiTokens.GLASS_POWER_CAPSULE,
        UiTokens.GLASS_DEPTH_CAPSULE,
        capAlpha,
        ptx,
        pty,
        energy,
        dark);

    if (indicatorCount > 1 && indicatorPos >= 0f) {
      float pad = UiTokens.TAB_PADDING_DP * density;
      float usable = (r - l) - 2f * pad;
      if (usable > 0f) {
        float slotW = usable / indicatorCount;
        float left = l + pad + indicatorPos * slotW;
        float right = left + slotW;
        if (right > left) {
          float top = t + pad, bottom = bot - pad;
          float scale = Float.isNaN(indicatorScale) || indicatorScale < 1f ? 1f : indicatorScale;
          pillBox[0] = left;
          pillBox[1] = top;
          pillBox[2] = right;
          pillBox[3] = bottom;
          if (scale != 1f) TabBarMath.scaleRectInside(pillBox, scale, l, t, r, bot);
          float halfW = (pillBox[2] - pillBox[0]) / 2f;
          float halfH = (pillBox[3] - pillBox[1]) / 2f;
          float basePr = UiTokens.TAB_PILL_RADIUS_DP * density;
          float pr = Math.min(basePr * scale, Math.min(halfW, halfH));
          int pillAlpha = UiTokens.crystalDockPillAlpha(dark, dockPercent);
          pillAlpha = UiTokens.scaleAlpha(pillAlpha, drawableAlpha);
          float pillPointerX = pointerX >= 0f ? pointerX - pillBox[0] : 0f;
          float pillPointerY = pointerY >= 0f ? pointerY - pillBox[1] : 0f;
          CrystalGlass.draw(
              canvas,
              pillBox[0],
              pillBox[1],
              pillBox[2],
              pillBox[3],
              pr,
              UiTokens.crystalPillBase(dark),
              CrystalGlass.fallbackFill(dark, 1),
              UiTokens.GLASS_POWER_PILL,
              UiTokens.GLASS_DEPTH_PILL,
              pillAlpha,
              pillPointerX,
              pillPointerY,
              energy,
              dark);
        }
      }
    }
  }

  @Override
  public void setAlpha(int alpha) {
    int a = Math.max(0, Math.min(255, alpha));
    if (a == drawableAlpha) return;
    drawableAlpha = a;
    invalidateSelf();
  }

  @Override
  public int getAlpha() {
    return drawableAlpha;
  }

  @Override
  public void setColorFilter(ColorFilter cf) {}

  @Override
  public int getOpacity() {
    return PixelFormat.TRANSLUCENT;
  }
}
