// SPDX-License-Identifier: GPL-3.0-only
// PadCTS — pure-Java hero headline size bounds for large-font / narrow-window screens (v1.2.7).
package dev.warage.padcts;

/**
 * Pure-Java size bounds for the 34 sp status hero (v1.2.7 accessibility).
 *
 * <p>With a large system font scale (1.3×–2.0×) a fixed 34 sp headline becomes 44–68 sp physical
 * and gets clipped or wraps past two lines on a 360 dp window. The hero therefore fits itself
 * between a floor and a capped ceiling with TextView auto-size:
 * <ul>
 *   <li><b>ceiling</b>: system font growth is honoured up to {@link #MAX_GROWTH} 1.3×, so the
 *       rendered headline never exceeds {@link #MAX_EFFECTIVE_SP} (44.2 sp) even at 2.0×;</li>
 *   <li><b>floor</b>: on narrow widths the auto-size may shrink the rendered size down to
 *       {@link #MIN_SP} 28 sp (and not below the capped base when the user set a smaller
 *       font scale);</li>
 *   <li><b>balancing</b>: {@link #minTextSizeSp(float)} / {@link #maxTextSizeSp(float)} return the
 *       SP values to hand to {@code TextView.setAutoSizeTextTypeUniformWithConfiguration} so the
 *       layout engine picks the largest size in this range that fits in two lines.</li>
 * </ul>
 * No Android imports: the desktop JVM tests cover the bounds, monotonicity and SP conversion.
 */
public final class HeroFit {
  private HeroFit() {}

  /** Lowest rendered size (sp) the hero may shrink to on a narrow window. */
  public static final float MIN_SP = 28f;
  /** Ceiling on system font-scale growth for the hero headline (1.3× of 34 sp = 44.2 sp). */
  public static final float MAX_GROWTH = 1.3f;
  /** Highest rendered hero size (sp); 44.2 = 34 × 1.3. */
  public static final float MAX_EFFECTIVE_SP = UiTokens.HERO_SP * MAX_GROWTH;
  /** Font scales outside this range are treated as the nearest bound (defensive, avoids /0). */
  public static final float FONT_SCALE_MIN = 0.5f;
  public static final float FONT_SCALE_MAX = 3.0f;

  /** Clamps a system font scale to a sane finite range (NaN / ≤0 → 1.0). */
  public static float fontScale(float raw) {
    if (Float.isNaN(raw) || raw <= 0f) return 1f;
    if (raw < FONT_SCALE_MIN) return FONT_SCALE_MIN;
    if (raw > FONT_SCALE_MAX) return FONT_SCALE_MAX;
    return raw;
  }

  /** Largest rendered hero size (sp) for this font scale: min(34 × scale, 44.2). */
  public static float maxEffectiveSp(float fontScale) {
    float fs = fontScale(fontScale);
    return Math.min(UiTokens.HERO_SP * fs, MAX_EFFECTIVE_SP);
  }

  /** Smallest rendered hero size (sp) after auto-shrink: min(28, maxEffectiveSp(scale)). */
  public static float minEffectiveSp(float fontScale) {
    return Math.min(MIN_SP, maxEffectiveSp(fontScale));
  }

  /**
   * SP value to pass to TextView so that it renders at {@code effectiveSp} physical sp on this
   * font scale (TextView multiplies SP by the font scale internally).
   */
  public static float spValue(float effectiveSp, float fontScale) {
    return effectiveSp / fontScale(fontScale);
  }

  /** Auto-size upper bound in SP units (rounded, at least 1). */
  public static int maxTextSizeSp(float fontScale) {
    return Math.max(1, Math.round(spValue(maxEffectiveSp(fontScale), fontScale)));
  }

  /** Auto-size lower bound in SP units (rounded, at least 1). */
  public static int minTextSizeSp(float fontScale) {
    return Math.max(1, Math.round(spValue(minEffectiveSp(fontScale), fontScale)));
  }
}
