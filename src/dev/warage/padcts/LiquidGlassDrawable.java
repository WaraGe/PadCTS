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
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.Interpolator;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Map;

/**
 * PadCTS v1.2.6 clear Liquid Glass surface (blur 0 %).
 *
 * <p><b>Cards / dialogs (background layer, 0 % gradient):</b> one flat solid neutral surface
 * ({@code #F5F6F8} light / {@code #141414} dark, {@link UiTokens#surface(boolean)}) with a 1 dp
 * solid hairline ({@code #E8EAED} / {@code #262626}) and one elevation level drawn outside the
 * glass path. Panel and dialog fills follow the card transparency slider (0 % opaque → 100 %
 * clear); dialogs are always opaque ({@link GlassOpacity#DIALOG_PERCENT}). No shader is ever
 * created for these surfaces.
 *
 * <p><b>Floating tab capsule ({@link #STYLE_CAPSULE}) — v1.2.6 clear crystal glass:</b>
 * <ul>
 *   <li>no {@code RenderEffect} / backdrop blur — content behind the bar stays sharp;</li>
 *   <li>outer capsule: low-alpha clear glass ({@link UiTokens#crystalCapsuleAlpha(boolean, int)}:
 *       light white 0.22–0.35 / dark white 0.08–0.14) with a {@code 1.5 dp} white <b>specular
 *       rim</b> and a top <b>lens highlight</b> — the only place in the app that uses an alpha
 *       {@link LinearGradient}, confined to the rim/lens paints;</li>
 *   <li>sliding selection pill (radius 24 dp = outer 28 − padding 4): <b>translucent glass</b>,
 *       never an opaque inverted pill — light = ink glass {@code rgba(0,0,0,0.10~0.14)}, dark =
 *       white glass {@code rgba(255,255,255,0.20~0.26)} + {@code 1.25 dp} specular rim + top
 *       lens;</li>
 *   <li>selected tab icon/label ink: light {@code #111111} / dark {@code #FFFFFF}
 *       ({@link UiTokens#selectedTabInk(boolean)}); unselected labels use the muted text tone;</li>
 *   <li>magnify-on-grab via {@link #setIndicatorScale(float)} (1.07× in 1.06–1.08).</li>
 * </ul>
 *
 * <p>Safe on API 28–35: no RenderEffect / BlurMaskFilter / shadow layer. {@link #onDraw}
 * allocates nothing: every Paint, RectF and the glass Path is created in the constructor /
 * onBoundsChange.
 */
public final class LiquidGlassDrawable extends Drawable {

  /** Duration of the sliding tab selection indicator. */
  public static final long INDICATOR_MS = 200L;

  /** Surface styles. */
  public static final int STYLE_CARD = 0;
  public static final int STYLE_CAPSULE = 1;
  public static final int STYLE_DIALOG = 2;

  /** Concentric corner radii (dp) and padding. */
  public static final int CAPSULE_RADIUS_DP = 28;
  public static final int CAPSULE_PADDING_DP = 4;
  public static final int INNER_PILL_RADIUS_DP = CAPSULE_RADIUS_DP - CAPSULE_PADDING_DP;
  public static final int CARD_RADIUS_DP = 24;
  public static final int DIALOG_RADIUS_DP = 28;

  private static final Interpolator EASE = new AccelerateDecelerateInterpolator();

  /** Live surfaces so the Settings transparency sliders can repaint every visible glass layer. */
  private static final ArrayList<WeakReference<LiquidGlassDrawable>> LIVE = new ArrayList<>();

  private final float density;
  private final int style;
  private final boolean dark;
  private final float inset;
  private final float shadowSpread;
  private final float shadowDy;
  private final float contactSpread;
  private final float contactDy;
  private final float borderWidth;
  private final float indicatorPad;

  private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint contactPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint indicatorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint indicatorBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  // v1.2.5 steering (iPhone UIGlassEffect): specular rim + top lens highlight, capsule only.
  private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint lensPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint indicatorRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint indicatorLensPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

  private final RectF glass = new RectF();
  private final RectF tmp = new RectF();
  private final RectF indicator = new RectF();
  /** v1.2.9: scratch [left, top, right, bottom] for the magnified pill clip (no allocation). */
  private final float[] pillScratch = new float[4];
  private final Path glassPath = new Path();
  private final Path pillPath = new Path();

  // Palette (v1.2.5: flat pure white / black tint + one hairline; capsule only adds the UIGlass
  // specular rim + lens highlight — the background, card and dialog stay gradient-free).
  private final int fillRgb;
  private final int borderColor;
  private final int capsuleBorder;
  private final int pillBorder;
  private final int rimTop;
  private final int rimMid;
  private final int rimBottom;
  private final int lensTop;
  private final int indRimTop;
  private final int indRimMid;
  private final int indRimBottom;
  private final int indLensTop;
  private final float rimWidth;
  private final float indRimWidth;
  private final int shadowColor;
  private final int contactColor;

  private int percent;
  private float radius;
  private int indicatorIndex;
  private int indicatorCount;
  private float indicatorPos;
  private float indicatorScale = 1f;
  private ValueAnimator indicatorAnim;
  private int alpha = 255;
  private ColorFilter colorFilter;

  private LiquidGlassDrawable(boolean dark, int style, float density, int percent) {
    this.density = density;
    this.style = style;
    this.dark = dark;
    this.percent = GlassOpacity.clamp(percent);
    // 4 dp shadow room on every side; the capsule glass is therefore 56 dp tall inside the 64 dp
    // bar view, with a 28 dp radius (a perfect pill) and a 4 dp inner padding → 24 dp pill radius.
    this.inset = dp(4f);
    this.shadowSpread = dp(4f);
    this.shadowDy = dp(2f);
    this.contactSpread = dp(1f);
    this.contactDy = dp(1f);
    this.borderWidth = Math.max(1f, dp(1f));
    this.indicatorPad = dp(CAPSULE_PADDING_DP);
    this.rimWidth = Math.max(1f, dp(UiTokens.SPECULAR_RIM_DP));
    this.indRimWidth = Math.max(1f, dp(UiTokens.PILL_RIM_DP));

    // v1.2.6: one flat neutral surface step (#F5F6F8 / #141414) + hairline; no gradient.
    fillRgb = UiTokens.surface(dark) & 0x00FFFFFF;
    borderColor = UiTokens.hairline(dark);

    if (dark) {
      // White glass tint over the pure #000000 canvas; the white rim/lens carry the shape.
      capsuleBorder = 0x59E7EBF0;
      pillBorder = 0xCCFFFFFF;
      rimTop = 0xB3FFFFFF;
      rimMid = 0x1FFFFFFF;
      rimBottom = 0x59FFFFFF;
      lensTop = 0x40FFFFFF;
      indRimTop = 0xFFFFFFFF;
      indRimMid = 0x40FFFFFF;
      indRimBottom = 0xCCFFFFFF;
      indLensTop = 0x80FFFFFF;
      shadowColor = 0x66000000;
      contactColor = 0x40000000;
    } else {
      // White glass tint over the pure #FFFFFF canvas; the crisp border + rim + ink glass pill read.
      capsuleBorder = 0x3D14202C;
      pillBorder = 0xB3FFFFFF;
      rimTop = 0xD9FFFFFF;
      rimMid = 0x1AFFFFFF;
      rimBottom = 0x80FFFFFF;
      lensTop = 0x59FFFFFF;
      indRimTop = 0xCCFFFFFF;
      indRimMid = 0x22FFFFFF;
      indRimBottom = 0x99FFFFFF;
      indLensTop = 0x66FFFFFF;
      shadowColor = 0x1F0B2540;
      contactColor = 0x1A0B2540;
    }
    shadowPaint.setColor(shadowColor);
    contactPaint.setColor(contactColor);

    fillPaint.setStyle(Paint.Style.FILL);
    borderPaint.setStyle(Paint.Style.STROKE);
    borderPaint.setStrokeWidth(borderWidth);
    borderPaint.setColor(borderColor);
    shadowPaint.setStyle(Paint.Style.FILL);
    contactPaint.setStyle(Paint.Style.FILL);
    indicatorPaint.setStyle(Paint.Style.FILL);
    indicatorBorderPaint.setStyle(Paint.Style.STROKE);
    indicatorBorderPaint.setStrokeWidth(borderWidth);
    indicatorBorderPaint.setColor(pillBorder);
    rimPaint.setStyle(Paint.Style.STROKE);
    rimPaint.setStrokeWidth(rimWidth);
    lensPaint.setStyle(Paint.Style.FILL);
    indicatorRimPaint.setStyle(Paint.Style.STROKE);
    indicatorRimPaint.setStrokeWidth(indRimWidth);
    indicatorLensPaint.setStyle(Paint.Style.FILL);

    indicatorPos = -1f;
    updateFill();
    LIVE.add(new WeakReference<>(this));
    if (LIVE.size() > 96) pruneLive();
  }

  /** Card surface: flat translucent glass with a 24 dp radius and a 1 dp hairline. */
  public static LiquidGlassDrawable card(Context c) {
    return new LiquidGlassDrawable(
        ThemePreference.dark(c), STYLE_CARD, density(c), currentCardPercent(c));
  }

  /** Floating bottom tab capsule (28 dp radius) with a sliding 24 dp selection pill (dock channel). */
  public static LiquidGlassDrawable capsule(Context c, int initialIndex, int count) {
    LiquidGlassDrawable d =
        new LiquidGlassDrawable(
            ThemePreference.dark(c), STYLE_CAPSULE, density(c), currentDockPercent(c));
    d.indicatorCount = Math.max(0, count);
    d.indicatorIndex = initialIndex;
    d.indicatorPos = initialIndex;
    return d;
  }

  /** Pop-up dialog surface: always a solid opaque high-contrast surface (never slider-driven). */
  public static LiquidGlassDrawable dialog(Context c) {
    return new LiquidGlassDrawable(
        ThemePreference.dark(c), STYLE_DIALOG, density(c), GlassOpacity.DIALOG_PERCENT);
  }

  // ---------------------------------------------------------------- transparency preferences

  private static Map<String, ?> uiPrefs(Context c) {
    // v2.0.0 audit: the same guarded getAll() snapshot as UpdateCenter / Views / MainActivity —
    // a damaged prefs file that makes getAll() throw must fall back to the default transparency
    // instead of crashing every glass draw (card, capsule and dialog surfaces all read this).
    try {
      SharedPreferences p =
          c.getApplicationContext().getSharedPreferences(GlassOpacity.PREFS, Context.MODE_PRIVATE);
      return p.getAll();
    } catch (RuntimeException e) {
      return java.util.Collections.emptyMap();
    }
  }

  private static String text(Map<String, ?> all, String key) {
    if (all == null) return null;
    Object v = all.get(key);
    return v == null ? null : String.valueOf(v);
  }

  private static String preset(Map<String, ?> all, String key) {
    if (all == null) return null;
    Object v = all.get(key);
    return v instanceof String ? (String) v : null;
  }

  /** Reads the saved dock transparency 0–100 % (migrating the v1.2 single slider / v1.1 preset). */
  public static int currentDockPercent(Context c) {
    Map<String, ?> all = uiPrefs(c);
    return GlassOpacity.dockFromStored(
        text(all, GlassOpacity.KEY_DOCK),
        text(all, GlassOpacity.LEGACY_KEY),
        preset(all, GlassOpacity.LEGACY_PRESET_KEY));
  }

  /** Reads the saved card transparency 0–100 % (defaults to the readable card value). */
  public static int currentCardPercent(Context c) {
    return GlassOpacity.cardFromStored(text(uiPrefs(c), GlassOpacity.KEY_CARD));
  }

  /** Saves the dock transparency 0–100 % and drops the superseded v1.2 single-slider key. */
  public static void saveDockPercent(Context c, int percent) {
    c.getApplicationContext()
        .getSharedPreferences(GlassOpacity.PREFS, Context.MODE_PRIVATE)
        .edit()
        .putInt(GlassOpacity.KEY_DOCK, GlassOpacity.clamp(percent))
        .remove(GlassOpacity.LEGACY_KEY)
        .apply();
  }

  /** Saves the card transparency 0–100 %. */
  public static void saveCardPercent(Context c, int percent) {
    c.getApplicationContext()
        .getSharedPreferences(GlassOpacity.PREFS, Context.MODE_PRIVATE)
        .edit()
        .putInt(GlassOpacity.KEY_CARD, GlassOpacity.clamp(percent))
        .apply();
  }

  /** Repaints only the dock surfaces at {@code percent} immediately while the dock slider moves. */
  public static void previewDockTransparency(int percent) {
    previewTransparency(percent, true);
    // v2.0.2: the bottom tab dock is now drawn by CrystalGlassDrawable (LiquidDroid crystal glass)
    // — repaint its live crystal docks with the same dock-channel percentage.
    CrystalGlassDrawable.previewDockPercent(percent);
  }

  /** Repaints only the card surfaces at {@code percent} immediately while the card slider moves. */
  public static void previewCardTransparency(int percent) {
    previewTransparency(percent, false);
  }

  private static void previewTransparency(int percent, boolean dockChannel) {
    int pct = GlassOpacity.clamp(percent);
    pruneLive();
    for (int i = 0; i < LIVE.size(); i++) {
      LiquidGlassDrawable d = LIVE.get(i).get();
      if (d == null || !GlassOpacity.previewTargets(d.isCapsule(), d.style, dockChannel)) continue;
      d.applyPercent(pct);
    }
  }

  /** True when this surface is the floating capsule tab bar (dock channel). */
  public boolean isCapsule() {
    return style == STYLE_CAPSULE;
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
    if (!GlassOpacity.followsSlider(style)) return;
    int p = GlassOpacity.clamp(pct);
    if (p == percent) return;
    percent = p;
    updateFill();
    invalidateSelf();
  }

  /**
   * Recomputes the fill colours for the current transparency — no allocation, no shader here.
   * Cards/dialogs keep the flat GlassOpacity fill; the capsule uses the crystal glass alpha
   * range ({@link UiTokens#crystalCapsuleAlpha}, {@link UiTokens#crystalPillAlpha}).
   */
  private void updateFill() {
    if (style == STYLE_CAPSULE) {
      int capA = UiTokens.crystalCapsuleAlpha(dark, percent);
      int pillA = UiTokens.crystalPillAlpha(dark, percent);
      // v1.2.8: a Drawable alpha scales the crystal tint instead of replacing its per-percent alpha.
      if (alpha < 255) {
        capA = UiTokens.scaleAlpha(capA, alpha);
        pillA = UiTokens.scaleAlpha(pillA, alpha);
      }
      fillPaint.setColor((capA << 24) | UiTokens.crystalCapsuleRgb(dark));
      indicatorPaint.setColor((pillA << 24) | UiTokens.crystalPillRgb(dark));
    } else {
      int fillAlpha = GlassOpacity.fillAlpha(style, percent);
      if (alpha < 255) fillAlpha = UiTokens.scaleAlpha(fillAlpha, alpha);
      fillPaint.setColor(withAlpha(fillRgb, fillAlpha));
      indicatorPaint.setColor(withAlpha(fillRgb, UiTokens.scaleAlpha(255, alpha)));
    }
  }

  /** v1.2.8: scales a base ARGB colour's own alpha by the current Drawable alpha. */
  private int scaleColor(int argb) {
    return (UiTokens.scaleAlpha((argb >>> 24) & 0xFF, alpha) << 24) | (argb & 0x00FFFFFF);
  }

  /**
   * v1.2.8: applies {@link #alpha} as a multiplier to the border, shadow and (capsule) gradient
   * colours. The old setAlpha() called Paint.setAlpha(alpha) on every paint, which replaced the
   * translucent fill/pill alpha with 255 and turned the crystal glass opaque whenever the
   * framework applied a Drawable alpha.
   */
  private void applyAlpha() {
    borderPaint.setColor(scaleColor(style == STYLE_CAPSULE ? capsuleBorder : borderColor));
    indicatorBorderPaint.setColor(scaleColor(pillBorder));
    shadowPaint.setColor(scaleColor(shadowColor));
    contactPaint.setColor(scaleColor(contactColor));
    if (style == STYLE_CAPSULE) buildCapsuleHighlights();
  }

  /** Selected tab label/icon ink on the translucent crystal pill (light #111111 / dark #FFFFFF). */
  public static int selectedTabTextColor(boolean dark) {
    return UiTokens.selectedTabInk(dark);
  }

  /** True only for the floating capsule tab bar surface that carries the specular rim/lens. */
  public boolean hasSpecularHighlights() {
    return style == STYLE_CAPSULE;
  }

  /**
   * Builds the two alpha LinearGradients of the capsule's iPhone UIGlassEffect highlight (specular
   * rim around the outer edge + top lens sheen). Called only for {@link #STYLE_CAPSULE} from
   * onBoundsChange — the background, cards and dialogs never create a shader.
   */
  private void buildCapsuleHighlights() {
    float l = glass.left, t = glass.top, r = glass.right, b = glass.bottom;
    rimPaint.setShader(
        new LinearGradient(
            l, t, r, b,
            new int[] {scaleColor(rimTop), scaleColor(rimMid), scaleColor(rimBottom)},
            new float[] {0f, 0.45f, 1f},
            Shader.TileMode.CLAMP));
    float lensBottom = t + glass.height() * 0.45f;
    lensPaint.setShader(
        new LinearGradient(
            0f, t, 0f, lensBottom,
            new int[] {scaleColor(lensTop), 0x00FFFFFF},
            null,
            Shader.TileMode.CLAMP));
    float pt = t + indicatorPad;
    float pb = b - indicatorPad;
    indicatorRimPaint.setShader(
        new LinearGradient(
            l, pt, r, pb,
            new int[] {scaleColor(indRimTop), scaleColor(indRimMid), scaleColor(indRimBottom)},
            new float[] {0f, 0.45f, 1f},
            Shader.TileMode.CLAMP));
    float pillLensBottom = pt + (pb - pt) * 0.48f;
    indicatorLensPaint.setShader(
        new LinearGradient(
            0f, pt, 0f, pillLensBottom,
            new int[] {scaleColor(indLensTop), 0x00FFFFFF},
            null,
            Shader.TileMode.CLAMP));
  }

  private float dp(float v) {
    return v * density;
  }

  private static float density(Context c) {
    return c.getResources().getDisplayMetrics().density;
  }

  private static int withAlpha(int rgb, int alpha) {
    return (Math.max(0, Math.min(255, alpha)) << 24) | (rgb & 0x00FFFFFF);
  }

  // ---------------------------------------------------------------- sliding indicator

  /**
   * Moves the selection indicator to {@code index} of {@code count} slots. With {@code animate}
   * the pill glides from its current position over {@link #INDICATOR_MS} ms.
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

  /** Live float indicator position (slot units 0 … count−1) while drag-to-select is moving. */
  public void setIndicatorPosition(float position) {
    if (indicatorCount <= 0) return;
    // v1.2.9 (PayCal v0.4.4 parity): a NaN position is ignored instead of replacing the pill
    // position with NaN (which would stop drawing the pill / poison the ripple scales).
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
  public void setIndicatorScale(float scale) {
    // v1.2.9 (PayCal v0.4.4 parity): NaN is ignored (Math.min/max would keep NaN).
    if (Float.isNaN(scale)) return;
    float s = Math.max(1f, Math.min(TabBarMotion.GRAB_SCALE_MAX, scale));
    if (Math.abs(s - indicatorScale) < 0.0005f) return;
    indicatorScale = s;
    invalidateSelf();
  }

  /** Current scale applied to the selection pill (for tests / callers). */
  public float indicatorScale() {
    return indicatorScale;
  }

  /** Current indicator slot index (target while animating). */
  public int indicatorIndex() {
    return indicatorIndex;
  }

  /** Current (possibly mid-animation or mid-drag) indicator position in slot units. */
  public float indicatorPosition() {
    return indicatorPos;
  }

  @Override
  protected void onBoundsChange(android.graphics.Rect bounds) {
    super.onBoundsChange(bounds);
    glass.set(
        bounds.left + inset, bounds.top + inset, bounds.right - inset, bounds.bottom - inset);
    float r;
    if (style == STYLE_CAPSULE) {
      r = dp(CAPSULE_RADIUS_DP);
    } else if (style == STYLE_CARD) {
      r = dp(CARD_RADIUS_DP);
    } else {
      r = dp(DIALOG_RADIUS_DP);
    }
    float maxR = Math.min(glass.width(), glass.height()) / 2f;
    if (r > maxR) r = maxR;
    radius = Math.max(0f, r);
    glassPath.reset();
    glassPath.addRoundRect(glass, radius, radius, Path.Direction.CW);
    if (style == STYLE_CAPSULE) {
      buildCapsuleHighlights();
    } else {
      // Cards, dialogs (and therefore the whole app background layer) stay gradient-free.
      rimPaint.setShader(null);
      lensPaint.setShader(null);
      indicatorRimPaint.setShader(null);
      indicatorLensPaint.setShader(null);
    }
    updateFill();
  }

  @Override
  public void draw(Canvas canvas) {
    onDraw(canvas);
  }

  // No allocations here: every Paint, RectF and the glass Path is created in the constructor /
  // onBoundsChange; the flat fill and hairline need no shaders at all.
  void onDraw(Canvas canvas) {
    if (glass.width() <= 0f || glass.height() <= 0f) return;
    boolean crystal =
        style == STYLE_CAPSULE
            && UiTokens.crystalTier(canvas.isHardwareAccelerated()) == UiTokens.GLASS_CRYSTAL;

    // 1) One elevation level: soft ambient shadow + tight contact shadow, clipped OUTSIDE the
    // glass path so the interior stays clean at every transparency.
    canvas.save();
    canvas.clipOutPath(glassPath);
    tmp.set(
        glass.left - shadowSpread,
        glass.top - shadowSpread + shadowDy,
        glass.right + shadowSpread,
        glass.bottom + shadowSpread + shadowDy);
    canvas.drawRoundRect(tmp, radius + shadowSpread, radius + shadowSpread, shadowPaint);
    tmp.set(
        glass.left - contactSpread,
        glass.top - contactSpread + contactDy,
        glass.right + contactSpread,
        glass.bottom + contactSpread + contactDy);
    canvas.drawRoundRect(tmp, radius + contactSpread, radius + contactSpread, contactPaint);
    canvas.restore();

    // 2) Solid low-alpha glass fill (0 at 100 % → truly clear).
    canvas.drawRoundRect(glass, radius, radius, fillPaint);

    // 3) 1 dp solid glass hairline border, inset by half a stroke so it stays inside the glass.
    float half = borderWidth / 2f;
    tmp.set(glass.left + half, glass.top + half, glass.right - half, glass.bottom - half);
    float br = Math.max(0f, radius - half);
    borderPaint.setColor(scaleColor(style == STYLE_CAPSULE ? capsuleBorder : borderColor));
    canvas.drawRoundRect(tmp, br, br, borderPaint);

    // 3b) Floating capsule only — iPhone UIGlassEffect: crisp white specular rim around the
    //     outer edge and a subtle top lens highlight inside the glass (alpha gradients confined
    //     to the rim/lens paints of the tab bar; cards, dialogs and the background have none).
    if (crystal) {
      float rh = rimWidth / 2f;
      tmp.set(glass.left + rh, glass.top + rh, glass.right - rh, glass.bottom - rh);
      float rr = Math.max(0f, radius - rh);
      canvas.drawRoundRect(tmp, rr, rr, rimPaint);
      canvas.save();
      canvas.clipPath(glassPath);
      canvas.drawRoundRect(glass, radius, radius, lensPaint);
      canvas.restore();
    }

    // 4) Sliding selection pill (nav capsule only): solid translucent tint + 1 dp hairline.
    //    Inner radius = outer 28 − padding 4 = 24 dp (concentric), scaled around its centre by
    //    the magnify-on-grab factor.
    if (indicatorCount > 1 && indicatorPos >= 0f) {
      float usable = glass.width() - indicatorPad * 2f;
      if (usable > 0f) {
        float slotW = usable / indicatorCount;
        float left = glass.left + indicatorPad + indicatorPos * slotW;
        float right = left + slotW;
        if (right > left) {
          indicator.set(left, glass.top + indicatorPad, right, glass.bottom - indicatorPad);
          if (indicatorScale != 1f) {
            // v1.2.9 (PayCal v0.4.4 parity): the 1.07× magnified pill is scaled around its centre
            // and clipped inside the capsule glass so it never spills past the outer edge at
            // the first/last tab or on a wide bar.
            pillScratch[0] = indicator.left;
            pillScratch[1] = indicator.top;
            pillScratch[2] = indicator.right;
            pillScratch[3] = indicator.bottom;
            TabBarMotion.scaleRectInside(
                pillScratch, indicatorScale, glass.left, glass.top, glass.right, glass.bottom);
            indicator.set(pillScratch[0], pillScratch[1], pillScratch[2], pillScratch[3]);
          }
          float ir =
              Math.min(indicator.height() / 2f, dp(INNER_PILL_RADIUS_DP * indicatorScale));
          // Translucent crystal glass pill + 1 dp edge + specular rim + top lens highlight.
          canvas.drawRoundRect(indicator, ir, ir, indicatorPaint);
          float ih = indicatorBorderPaint.getStrokeWidth() / 2f;
          tmp.set(
              indicator.left + ih,
              indicator.top + ih,
              indicator.right - ih,
              indicator.bottom - ih);
          canvas.drawRoundRect(
              tmp, Math.max(0f, ir - ih), Math.max(0f, ir - ih), indicatorBorderPaint);
          if (crystal) {
            float prh = indRimWidth / 2f;
            tmp.set(
                indicator.left + prh,
                indicator.top + prh,
                indicator.right - prh,
                indicator.bottom - prh);
            float prr = Math.max(0f, ir - prh);
            canvas.drawRoundRect(tmp, prr, prr, indicatorRimPaint);
            pillPath.reset();
            pillPath.addRoundRect(indicator, ir, ir, Path.Direction.CW);
            canvas.save();
            canvas.clipPath(pillPath);
            canvas.drawRoundRect(indicator, ir, ir, indicatorLensPaint);
            canvas.restore();
          }
        }
      }
    }
  }

  @Override
  public void setAlpha(int value) {
    int a = Math.max(0, Math.min(255, value));
    if (a == alpha) return;
    alpha = a;
    updateFill();
    applyAlpha();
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
    borderPaint.setColorFilter(cf);
    shadowPaint.setColorFilter(cf);
    contactPaint.setColorFilter(cf);
    indicatorPaint.setColorFilter(cf);
    indicatorBorderPaint.setColorFilter(cf);
    rimPaint.setColorFilter(cf);
    lensPaint.setColorFilter(cf);
    indicatorRimPaint.setColorFilter(cf);
    indicatorLensPaint.setColorFilter(cf);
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
