// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.SharedPreferences;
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
import java.lang.ref.WeakReference;
import java.util.ArrayList;

/**
 * Liquid Glass surface for PadCTS (v1.2 high-end edition, inspired by Morphe's Liquid Glass look
 * and implemented from scratch with pure Android APIs — no external dependencies, no blur code
 * that can crash older ROMs).
 *
 * <p>One Drawable draws every layer in a single pass with <b>zero allocations in
 * {@link #onDraw}</b>:
 * <ul>
 *   <li>a wide ambient shadow made of pre-allocated rings plus a tighter contact shadow for depth;
 *   <li>a translucent 3-stop tinted glass fill whose opacity follows the user's 0–100 %
 *       transparency ({@link GlassOpacity}: 0 % opaque → 100 % nearly clear);
 *   <li>a multi-stop specular top sheen and a subtle bottom bounce highlight;
 *   <li>a 1 dp gradient specular border and a finer inner rim hairline inset just inside it;
 *   <li>an optional sliding selection indicator (200 ms animation) for the three-tab capsule bar.
 * </ul>
 *
 * <p>Safe fallback on API 28–35: no RenderEffect / BlurMaskFilter / hardware-only shadow layer is
 * used, so it renders identically from Android 9 to Android 15 in dark and light themes with
 * crisp text contrast. (The floating dock's backdrop blur is a separate API 31+ view in
 * {@link GlassDock}; the glass layers themselves never ask for it.)
 */
public final class LiquidGlassDrawable extends Drawable {

  /** Duration of the sliding tab selection indicator. */
  public static final long INDICATOR_MS = 200L;

  /** Surface styles. */
  public static final int STYLE_CARD = 0;
  public static final int STYLE_CAPSULE = 1;
  public static final int STYLE_DIALOG = 2;

  private static final int SHADOW_RINGS = 7;
  private static final Interpolator EASE = new AccelerateDecelerateInterpolator();

  /**
   * Live surfaces so the Settings transparency slider can repaint every visible glass layer in
   * real time while dragging. Weak references only: a discarded screen's drawables are collected.
   */
  private static final ArrayList<WeakReference<LiquidGlassDrawable>> LIVE = new ArrayList<>();
  private static int previewPercent = -1;

  private final float density;
  private final int style;
  private final boolean dark;
  private final float inset;
  private final float shadowStep;
  private final float shadowDy;
  private final float contactSpread;
  private final float contactDy;
  private final float borderWidth;
  private final float rimWidth;
  private final float rimInset;
  private final float indicatorPad;
  private final float indicatorGap;

  private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint sheenPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint bouncePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint contactPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint indicatorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint indicatorBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint[] shadowPaints = new Paint[SHADOW_RINGS];

  private final RectF glass = new RectF();
  private final RectF tmp = new RectF();
  private final RectF indicator = new RectF();
  private final RectF contactRect = new RectF();

  // Palette (RGB carries the hue; alpha is applied from GlassOpacity at draw-shader build time).
  private final int fillRgb;
  private final int fillTopRgb;
  private final int fillBottomRgb;
  private final int sheenTop;
  private final int sheenMid;
  private final int bounceBottom;
  private final int borderTop;
  private final int borderMid;
  private final int borderBottom;
  private final int rimTop;
  private final int rimBottom;
  private final int indicatorFill;
  private final int indicatorBorder;

  private int percent;
  private float radius;
  private int indicatorIndex;
  private int indicatorCount;
  private float indicatorPos;
  private ValueAnimator indicatorAnim;
  private int alpha = 255;
  private ColorFilter colorFilter;

  private LiquidGlassDrawable(boolean dark, int style, float density, int percent) {
    this.density = density;
    this.style = style;
    this.dark = dark;
    this.percent = GlassOpacity.clamp(percent);
    this.inset = dp(style == STYLE_CARD ? 6f : style == STYLE_CAPSULE ? 7f : 8f);
    this.shadowStep = inset / (SHADOW_RINGS + 1f);
    this.shadowDy = Math.max(1f, dp(2f));
    this.contactSpread = dp(1.5f);
    this.contactDy = Math.max(1f, dp(2.5f));
    this.borderWidth = Math.max(1f, dp(1f));
    this.rimWidth = Math.max(1f, dp(0.75f));
    this.rimInset = dp(1.5f);
    this.indicatorPad = dp(4f);
    this.indicatorGap = dp(3f);

    if (dark) {
      fillRgb = 0x101010;
      fillTopRgb = 0x1E2024;
      fillBottomRgb = 0x0A0B0D;
      sheenTop = 0x42FFFFFF;
      sheenMid = 0x12FFFFFF;
      bounceBottom = 0x1CBFD8FF;
      borderTop = 0x8CFFFFFF;
      borderMid = 0x24FFFFFF;
      borderBottom = 0x47FFFFFF;
      rimTop = 0x4DFFFFFF;
      rimBottom = 0x0FFFFFFF;
      indicatorFill = 0x338AB4F8;
      indicatorBorder = 0x998AB4F8;
    } else {
      fillRgb = 0xFFFFFF;
      fillTopRgb = 0xFFFFFF;
      fillBottomRgb = 0xEEF2F7;
      sheenTop = 0x99FFFFFF;
      sheenMid = 0x1AFFFFFF;
      bounceBottom = 0x2EFFFFFF;
      borderTop = 0xFFFFFFFF;
      borderMid = 0x2E5C7088;
      borderBottom = 0x59708A9E;
      rimTop = 0xE6FFFFFF;
      rimBottom = 0x1A7A8B9E;
      indicatorFill = 0x331B5FA8;
      indicatorBorder = 0x991B5FA8;
    }
    int shadowColor = dark ? 0x66000000 : 0x260B2540;
    contactPaint.setStyle(Paint.Style.FILL);
    contactPaint.setColor(dark ? 0x52000000 : 0x2B0B2540);

    fillPaint.setStyle(Paint.Style.FILL);
    sheenPaint.setStyle(Paint.Style.FILL);
    bouncePaint.setStyle(Paint.Style.FILL);
    borderPaint.setStyle(Paint.Style.STROKE);
    borderPaint.setStrokeWidth(borderWidth);
    rimPaint.setStyle(Paint.Style.STROKE);
    rimPaint.setStrokeWidth(rimWidth);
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
    LIVE.add(new WeakReference<>(this));
    if (LIVE.size() > 96) pruneLive();
  }

  /** Card surface: translucent glass with a soft shadow, 22dp corners. */
  public static LiquidGlassDrawable card(Context c) {
    return new LiquidGlassDrawable(ThemePreference.dark(c), STYLE_CARD, density(c), currentPercent(c));
  }

  /** Floating bottom navigation capsule (fully rounded) with a sliding selection indicator. */
  public static LiquidGlassDrawable capsule(Context c, int initialIndex, int count) {
    LiquidGlassDrawable d =
        new LiquidGlassDrawable(
            ThemePreference.dark(c), STYLE_CAPSULE, density(c), currentPercent(c));
    d.indicatorCount = Math.max(0, count);
    d.indicatorIndex = initialIndex;
    d.indicatorPos = initialIndex;
    return d;
  }

  /** Pop-up dialog surface (stronger tint and shadow for legibility over the dimmed screen). */
  public static LiquidGlassDrawable dialog(Context c) {
    return new LiquidGlassDrawable(ThemePreference.dark(c), STYLE_DIALOG, density(c), currentPercent(c));
  }

  // ---------------------------------------------------------------- transparency preference

  /** Reads the saved 0–100 % transparency (migrating a legacy preset when present). */
  public static int currentPercent(Context c) {
    SharedPreferences p =
        c.getApplicationContext().getSharedPreferences(GlassOpacity.PREFS, Context.MODE_PRIVATE);
    // getAll() is type-safe: a value stored under the wrong type never throws ClassCastException.
    java.util.Map<String, ?> all = p.getAll();
    Object rawValue = all == null ? null : all.get(GlassOpacity.KEY);
    Object legacyValue = all == null ? null : all.get(GlassOpacity.LEGACY_KEY);
    String raw = rawValue == null ? null : String.valueOf(rawValue);
    String legacy = legacyValue instanceof String ? (String) legacyValue : null;
    return GlassOpacity.fromStored(raw, legacy);
  }

  /** Saves the 0–100 % transparency and drops any legacy preset key. */
  public static void savePercent(Context c, int percent) {
    c.getApplicationContext()
        .getSharedPreferences(GlassOpacity.PREFS, Context.MODE_PRIVATE)
        .edit()
        .putInt(GlassOpacity.KEY, GlassOpacity.clamp(percent))
        .remove(GlassOpacity.LEGACY_KEY)
        .apply();
  }

  /**
   * Repaints every live glass surface at {@code percent} immediately (slider drag preview). The
   * caller persists the same value with {@link #savePercent}.
   */
  public static void previewTransparency(int percent) {
    previewPercent = GlassOpacity.clamp(percent);
    pruneLive();
    for (int i = 0; i < LIVE.size(); i++) {
      LiquidGlassDrawable d = LIVE.get(i).get();
      if (d != null) d.applyPercent(previewPercent);
    }
  }

  /** Ends slider preview mode; surfaces created next read the saved preference again. */
  public static void clearTransparencyPreview() {
    previewPercent = -1;
  }

  private static void pruneLive() {
    for (int i = LIVE.size() - 1; i >= 0; i--) {
      if (LIVE.get(i).get() == null) LIVE.remove(i);
    }
  }

  /** Current transparency in percent (0..100). */
  public int transparencyPercent() {
    return percent;
  }

  private void applyPercent(int pct) {
    int p = GlassOpacity.clamp(pct);
    if (p == percent) return;
    percent = p;
    buildShaders();
    invalidateSelf();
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

  private static int withAlpha(int rgb, int alpha) {
    return (Math.max(0, Math.min(255, alpha)) << 24) | (rgb & 0x00FFFFFF);
  }

  private static int scaleAlpha(int color, double scale) {
    int a = (int) Math.round(Color.alpha(color) * scale);
    return (Math.max(0, Math.min(255, a)) << 24) | (color & 0x00FFFFFF);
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
    float r = style == STYLE_CAPSULE ? glass.height() / 2f : dp(style == STYLE_CARD ? 22f : 30f);
    float maxR = Math.min(glass.width(), glass.height()) / 2f;
    if (r > maxR) r = maxR;
    radius = Math.max(0f, r);
    buildShaders();
  }

  /** Builds every gradient shader for the current bounds and transparency (no draw-time work). */
  private void buildShaders() {
    if (glass.width() <= 0f || glass.height() <= 0f) return;
    final float h = glass.height();
    final int fillAlpha = GlassOpacity.fillAlpha(style, percent);
    final int cTop = withAlpha(fillTopRgb, fillAlpha);
    final int cMid = withAlpha(fillRgb, fillAlpha);
    final int cBottom = withAlpha(fillBottomRgb, fillAlpha);
    fillPaint.setShader(
        new LinearGradient(
            0f,
            glass.top,
            0f,
            glass.bottom,
            new int[] {cTop, cMid, cBottom},
            new float[] {0f, 0.42f, 1f},
            Shader.TileMode.CLAMP));

    final double hs = GlassOpacity.highlightScale(percent);
    sheenPaint.setShader(
        new LinearGradient(
            0f,
            glass.top,
            0f,
            glass.top + h * 0.32f,
            new int[] {scaleAlpha(sheenTop, hs), scaleAlpha(sheenMid, hs), 0x00FFFFFF},
            new float[] {0f, 0.5f, 1f},
            Shader.TileMode.CLAMP));

    final int bounceLow = scaleAlpha(bounceBottom, hs);
    bouncePaint.setShader(
        new LinearGradient(
            0f,
            glass.bottom - h * 0.24f,
            0f,
            glass.bottom,
            new int[] {withAlpha(bounceBottom & 0x00FFFFFF, 0), bounceLow},
            null,
            Shader.TileMode.CLAMP));

    borderPaint.setShader(
        new LinearGradient(
            glass.left,
            glass.top,
            glass.right,
            glass.bottom,
            new int[] {borderTop, borderMid, borderBottom},
            new float[] {0f, 0.48f, 1f},
            Shader.TileMode.CLAMP));

    rimPaint.setShader(
        new LinearGradient(
            0f,
            glass.top,
            0f,
            glass.bottom,
            new int[] {rimTop, rimBottom},
            new float[] {0f, 1f},
            Shader.TileMode.CLAMP));
  }

  @Override
  public void draw(Canvas canvas) {
    onDraw(canvas);
  }

  // No allocations here: every Paint, shader and RectF is created in the constructor,
  // onBoundsChange / buildShaders, and the indicator uses the pre-allocated RectF.
  void onDraw(Canvas canvas) {
    if (glass.width() <= 0f || glass.height() <= 0f) return;

    // 1) Wide ambient shadow: concentric translucent rounded rects, outermost first.
    for (int i = SHADOW_RINGS - 1; i >= 0; i--) {
      float spread = shadowStep * (i + 1);
      tmp.set(
          glass.left - spread,
          glass.top - spread + shadowDy,
          glass.right + spread,
          glass.bottom + spread + shadowDy);
      canvas.drawRoundRect(tmp, radius + spread, radius + spread, shadowPaints[i]);
    }
    // 2) Tight contact shadow directly under the surface (depth).
    contactRect.set(
        glass.left - contactSpread,
        glass.top - contactSpread + contactDy,
        glass.right + contactSpread,
        glass.bottom + contactSpread + contactDy);
    canvas.drawRoundRect(
        contactRect, radius + contactSpread, radius + contactSpread, contactPaint);

    // 3) Translucent tinted glass fill (3-stop vertical gradient, alpha from the 0-100% slider).
    canvas.drawRoundRect(glass, radius, radius, fillPaint);
    // 4) Top specular sheen.
    canvas.drawRoundRect(glass, radius, radius, sheenPaint);
    // 5) Subtle bottom bounce highlight.
    canvas.drawRoundRect(glass, radius, radius, bouncePaint);
    // 6) Fine inner rim hairline.
    tmp.set(
        glass.left + rimInset,
        glass.top + rimInset,
        glass.right - rimInset,
        glass.bottom - rimInset);
    float rimR = Math.max(0f, radius - rimInset);
    canvas.drawRoundRect(tmp, rimR, rimR, rimPaint);
    // 7) 1dp specular gradient border (inset by half a stroke so it stays inside the glass).
    float half = borderWidth / 2f;
    tmp.set(glass.left + half, glass.top + half, glass.right - half, glass.bottom - half);
    canvas.drawRoundRect(tmp, Math.max(0f, radius - half), Math.max(0f, radius - half), borderPaint);

    // 8) Sliding selection indicator (nav capsule only).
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
    bouncePaint.setAlpha(alpha);
    borderPaint.setAlpha(alpha);
    rimPaint.setAlpha(alpha);
    contactPaint.setAlpha(alpha);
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
    bouncePaint.setColorFilter(cf);
    borderPaint.setColorFilter(cf);
    rimPaint.setColorFilter(cf);
    contactPaint.setColorFilter(cf);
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
