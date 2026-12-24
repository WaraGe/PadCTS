// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.Interpolator;

/**
 * Liquid Glass surface for PadCTS v1.0.0 (inspired by Morphe 2.8.0-dev.4's Liquid Glass look,
 * implemented from scratch with pure Android APIs — no external dependencies, no blur code that
 * can crash older ROMs).
 *
 * <p>One Drawable draws everything in a single pass with <b>zero allocations in {@link #onDraw}</b>:
 * a translucent tint (vertical gradient), a top-to-bottom sheen highlight, a 1dp specular gradient
 * border, a soft outer shadow made of pre-allocated rings, and an optional sliding selection
 * indicator (200ms animation) for the three-tab capsule navigation bar.
 *
 * <p>Safe fallback on API 28–35: no RenderEffect / BlurMaskFilter / hardware-only shadow layer is
 * used, so it renders identically from Android 9 to Android 15 in dark and light themes with
 * crisp text contrast.
 */
public final class LiquidGlassDrawable extends Drawable {

  /** Duration of the sliding tab selection indicator. */
  public static final long INDICATOR_MS = 200L;

  /** Surface styles. */
  public static final int STYLE_CARD = 0;
  public static final int STYLE_CAPSULE = 1;
  public static final int STYLE_DIALOG = 2;

  private static final int SHADOW_RINGS = 6;
  private static final Interpolator EASE = new AccelerateDecelerateInterpolator();

  private final float density;
  private final int style;
  private final float inset;
  private final float shadowStep;
  private final float shadowDy;
  private final float borderWidth;
  private final float indicatorPad;
  private final float indicatorGap;

  private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint sheenPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint indicatorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint indicatorBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint[] shadowPaints = new Paint[SHADOW_RINGS];

  private final RectF glass = new RectF();
  private final RectF tmp = new RectF();
  private final RectF indicator = new RectF();

  private final int fillTop;
  private final int fillBottom;
  private final int sheenTop;
  private final int sheenBottom;
  private final int borderTop;
  private final int borderBottom;
  private final int indicatorFill;
  private final int indicatorBorder;

  private float radius;
  private int indicatorIndex;
  private int indicatorCount;
  private float indicatorPos;
  private ValueAnimator indicatorAnim;
  private int alpha = 255;
  private ColorFilter colorFilter;

  private LiquidGlassDrawable(boolean dark, int style, float density) {
    this.density = density;
    this.style = style;
    this.inset = dp(style == STYLE_CARD ? 4f : style == STYLE_CAPSULE ? 5f : 6f);
    this.shadowStep = inset * 0.17f;
    this.shadowDy = Math.max(1f, dp(1.2f));
    this.borderWidth = Math.max(1f, dp(1f));
    this.indicatorPad = dp(4f);
    this.indicatorGap = dp(3f);

    if (dark) {
      fillTop = style == STYLE_CAPSULE ? 0xA6101010 : 0xF0101010;
      fillBottom = fillTop;
      sheenTop = 0x16FFFFFF;
      sheenBottom = 0x00FFFFFF;
      borderTop = 0x66FFFFFF;
      borderBottom = 0x14FFFFFF;
      indicatorFill = 0x338AB4F8;
      indicatorBorder = 0x998AB4F8;
    } else {
      fillTop = style == STYLE_CAPSULE ? 0xBCFFFFFF : 0xFAFFFFFF;
      fillBottom = fillTop;
      sheenTop = 0x66FFFFFF;
      sheenBottom = 0x00FFFFFF;
      borderTop = 0xFFFFFFFF;
      borderBottom = 0x33777777;
      indicatorFill = 0x331B5FA8;
      indicatorBorder = 0x991B5FA8;
    }
    int shadowColor = dark ? 0x66000000 : 0x2E0B2540;

    fillPaint.setStyle(Paint.Style.FILL);
    sheenPaint.setStyle(Paint.Style.FILL);
    borderPaint.setStyle(Paint.Style.STROKE);
    borderPaint.setStrokeWidth(borderWidth);
    indicatorPaint.setStyle(Paint.Style.FILL);
    indicatorPaint.setColor(indicatorFill);
    indicatorBorderPaint.setStyle(Paint.Style.STROKE);
    indicatorBorderPaint.setStrokeWidth(Math.max(1f, dp(1f)));
    indicatorBorderPaint.setColor(indicatorBorder);

    int baseAlpha = Color.alpha(shadowColor);
    int rgb = shadowColor & 0x00FFFFFF;
    for (int i = 0; i < SHADOW_RINGS; i++) {
      // Innermost ring gets the largest weight, outermost the smallest -> soft falloff.
      int weight = SHADOW_RINGS - i;
      int a = baseAlpha * weight / (SHADOW_RINGS * (SHADOW_RINGS + 1) / 2);
      Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
      p.setStyle(Paint.Style.FILL);
      p.setColor((a << 24) | rgb);
      shadowPaints[i] = p;
    }
    indicatorPos = -1f;
  }

  /** Card surface: translucent glass with a soft shadow, 20dp corners. */
  public static LiquidGlassDrawable card(Context c) {
    return new LiquidGlassDrawable(ThemePreference.dark(c), STYLE_CARD, density(c));
  }

  /** Floating bottom navigation capsule (fully rounded) with a sliding selection indicator. */
  public static LiquidGlassDrawable capsule(Context c, int initialIndex, int count) {
    LiquidGlassDrawable d =
        new LiquidGlassDrawable(ThemePreference.dark(c), STYLE_CAPSULE, density(c));
    d.indicatorCount = Math.max(0, count);
    d.indicatorIndex = initialIndex;
    d.indicatorPos = initialIndex;
    return d;
  }

  /** Pop-up dialog surface (stronger tint and shadow for legibility over the dimmed screen). */
  public static LiquidGlassDrawable dialog(Context c) {
    return new LiquidGlassDrawable(ThemePreference.dark(c), STYLE_DIALOG, density(c));
  }

  private float dp(float v) {
    return v * density;
  }

  private static float density(Context c) {
    return c.getResources().getDisplayMetrics().density;
  }

  /** True when this surface is the floating capsule navigation bar. */
  public boolean isCapsule() {
    return style == STYLE_CAPSULE;
  }

  // ---------------------------------------------------------------- sliding indicator

  /**
   * Moves the selection indicator to {@code index} of {@code count} slots. With {@code animate}
   * the pill glides from its current position over {@link #INDICATOR_MS} ms (200ms).
   */
  public void setIndicator(int index, int count, boolean animate) {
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
    ValueAnimator anim = ValueAnimator.ofFloat(from, to);
    anim.setDuration(INDICATOR_MS);
    anim.setInterpolator(EASE);
    anim.addUpdateListener(
        new ValueAnimator.AnimatorUpdateListener() {
          @Override
          public void onAnimationUpdate(ValueAnimator a) {
            indicatorPos = ((Float) a.getAnimatedValue()).floatValue();
            invalidateSelf();
          }
        });
    indicatorAnim = anim;
    anim.start();
  }

  /** Current indicator slot index (target while animating). */
  public int indicatorIndex() {
    return indicatorIndex;
  }

  /** Current (possibly mid-animation) indicator position in slot units. */
  public float indicatorPosition() {
    return indicatorPos;
  }

  @Override
  protected void onBoundsChange(android.graphics.Rect bounds) {
    super.onBoundsChange(bounds);
    // Reserve a small inset inside the View bounds for the soft outer shadow, so the shadow is
    // never clipped by the parent (clipChildren) on any API level.
    glass.set(
        bounds.left + inset, bounds.top + inset, bounds.right - inset, bounds.bottom - inset);
    float r = style == STYLE_CAPSULE ? glass.height() / 2f : dp(style == STYLE_CARD ? 20f : 28f);
    float maxR = Math.min(glass.width(), glass.height()) / 2f;
    if (r > maxR) r = maxR;
    radius = Math.max(0f, r);

    if (glass.width() <= 0f || glass.height() <= 0f) return;
    fillPaint.setShader(
        new LinearGradient(0f, glass.top, 0f, glass.bottom, fillTop, fillBottom, Shader.TileMode.CLAMP));
    sheenPaint.setShader(
        new LinearGradient(
            0f,
            glass.top,
            0f,
            glass.top + glass.height() * 0.22f,
            sheenTop,
            sheenBottom,
            Shader.TileMode.CLAMP));
    borderPaint.setShader(
        new LinearGradient(
            glass.left, glass.top, glass.right, glass.bottom, borderTop, borderBottom, Shader.TileMode.CLAMP));
  }

  @Override
  public void draw(Canvas canvas) {
    onDraw(canvas);
  }

  // No allocations here: every Paint, shader and RectF is created in the constructor or
  // onBoundsChange, and the indicator uses the pre-allocated RectF.
  void onDraw(Canvas canvas) {
    if (glass.width() <= 0f || glass.height() <= 0f) return;

    // 1) Soft outer shadow: concentric translucent rounded rects, outermost first.
    for (int i = SHADOW_RINGS - 1; i >= 0; i--) {
      float spread = shadowStep * (i + 1);
      tmp.set(
          glass.left - spread,
          glass.top - spread + shadowDy,
          glass.right + spread,
          glass.bottom + spread + shadowDy);
      canvas.drawRoundRect(tmp, radius + spread, radius + spread, shadowPaints[i]);
    }

    // 2) Translucent tinted glass fill.
    canvas.drawRoundRect(glass, radius, radius, fillPaint);
    // 3) Top -> bottom sheen highlight.
    canvas.drawRoundRect(glass, radius, radius, sheenPaint);
    // 4) 1dp specular gradient border (inset by half a stroke so it stays inside the glass).
    float half = borderWidth / 2f;
    tmp.set(glass.left + half, glass.top + half, glass.right - half, glass.bottom - half);
    canvas.drawRoundRect(tmp, Math.max(0f, radius - half), Math.max(0f, radius - half), borderPaint);

    // 5) Sliding selection indicator (nav capsule only).
    if (indicatorCount > 1 && indicatorPos >= 0f) {
      float usable = glass.width() - indicatorPad * 2f;
      if (usable > 0f) {
        float slotW = usable / indicatorCount;
        float left = glass.left + indicatorPad + indicatorPos * slotW + indicatorGap;
        float right = glass.left + indicatorPad + (indicatorPos + 1f) * slotW - indicatorGap;
        if (right > left) {
          indicator.set(left, glass.top + indicatorPad, right, glass.bottom - indicatorPad);
          float ir = Math.min(indicator.height() / 2f, dp(18f));
          canvas.drawRoundRect(indicator, ir, ir, indicatorPaint);
          float ih = indicatorBorderPaint.getStrokeWidth() / 2f;
          tmp.set(
              indicator.left + ih,
              indicator.top + ih,
              indicator.right - ih,
              indicator.bottom - ih);
          canvas.drawRoundRect(
              tmp, Math.max(0f, ir - ih), Math.max(0f, ir - ih), indicatorBorderPaint);
        }
      }
    }
  }

  @Override
  public void setAlpha(int value) {
    alpha = Math.max(0, Math.min(255, value));
    fillPaint.setAlpha(alpha);
    sheenPaint.setAlpha(alpha);
    borderPaint.setAlpha(alpha);
    indicatorPaint.setAlpha(alpha);
    indicatorBorderPaint.setAlpha(alpha);
    for (int i = 0; i < SHADOW_RINGS; i++) shadowPaints[i].setAlpha(alpha);
    invalidateSelf();
  }

  @Override
  public int getAlpha() {
    return alpha;
  }

  @Override
  public void setColorFilter(ColorFilter cf) {
    colorFilter = cf;
    fillPaint.setColorFilter(cf);
    sheenPaint.setColorFilter(cf);
    borderPaint.setColorFilter(cf);
    indicatorPaint.setColorFilter(cf);
    indicatorBorderPaint.setColorFilter(cf);
    for (int i = 0; i < SHADOW_RINGS; i++) shadowPaints[i].setColorFilter(cf);
    invalidateSelf();
  }

  @Override
  public ColorFilter getColorFilter() {
    return colorFilter;
  }

  @Override
  public int getOpacity() {
    return PixelFormat.TRANSLUCENT;
  }
}
