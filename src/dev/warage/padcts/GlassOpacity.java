// SPDX-License-Identifier: GPL-3.0-only
// PadCTS — pure-Java model of the Liquid Glass transparency preferences (no Android imports).
package dev.warage.padcts;

/**
 * Liquid Glass transparency preferences for PadCTS v1.2.1: <b>two independent 0–100 % values</b>.
 *
 * <ul>
 *   <li><b>Dock</b> ({@link #KEY_DOCK}) — the floating bottom capsule bar, its sliding selection
 *       pill and the blur backdrop behind it. Dragging the dock slider never touches the cards.
 *   <li><b>Card</b> ({@link #KEY_CARD}) — the Liquid Glass card surfaces. The dialog glass follows
 *       the card value but is capped at {@link #DIALOG_MAX} % so a pop-up over a dimmed screen
 *       always stays legible.
 * </ul>
 *
 * <p><b>0 %</b> is fully opaque (fill alpha 255). <b>100 %</b> is truly clear glass: the card and
 * dock fill alpha, top sheen, bottom bounce and the dock blur backdrop all drop to 0, so what is
 * behind (the ambient gradient, scrolled cards, text) shows through sharp and unclouded. Only
 * the crisp 1 dp specular border, the inner rim hairline and the soft outer shadow remain.
 *
 * <p>Migration: the v1.2 single slider ({@link #LEGACY_KEY}, {@code glass_pct}) and the v1.1
 * preset string ({@link #LEGACY_PRESET_KEY}, {@code glass} = clear/medium/dense) belong to the
 * dock channel only. A user who left the old single slider at 100 % gets a crystal-clear dock
 * but keeps the readable {@link #DEFAULT_CARD} card transparency — the card value never inherits
 * the old single slider.
 *
 * <p>Kept pure Java so clamping, migration and the per-percent alpha helpers are covered by the
 * desktop JVM tests ({@code PadCtsTest.tenthRound}).
 */
public final class GlassOpacity {
  public static final String PREFS = "ui";
  /** Integer key: bottom dock transparency 0–100 %. */
  public static final String KEY_DOCK = "dock_glass_pct";
  /** Integer key: card surface transparency 0–100 %. */
  public static final String KEY_CARD = "card_glass_pct";
  /** v1.2 single-slider key; read once as the dock value when {@link #KEY_DOCK} is missing. */
  public static final String LEGACY_KEY = "glass_pct";
  /** v1.1 preset string key ("clear" / "medium" / "dense"). */
  public static final String LEGACY_PRESET_KEY = "glass";

  public static final int MIN = 0;
  public static final int MAX = 100;
  /** Returned by {@link #parse(String)} for missing / non-numeric text. */
  public static final int INVALID = Integer.MIN_VALUE;

  /** Dock default: half transparent — visibly glassy yet comfortable to read tabs over content. */
  public static final int DEFAULT_DOCK = 50;
  /** Card default: 20 % transparency — crisp text on the ambient gradient, clearly glass. */
  public static final int DEFAULT_CARD = 20;
  /** Dialogs never exceed this much transparency (they sit over a dimmed screen). */
  public static final int DIALOG_MAX = 50;

  /** Surface style indices, matching {@code LiquidGlassDrawable.STYLE_*}. */
  public static final int STYLE_CARD = 0;
  public static final int STYLE_CAPSULE = 1;
  public static final int STYLE_DIALOG = 2;

  /**
   * Fill alpha (0..255) at 100 % transparency: cards and the dock reach 0 (true clear glass — the
   * border, rim and outer shadow still read as glass), while a dialog keeps a light tint. The
   * dialog percentage is already capped at {@link #DIALOG_MAX} by {@link #dialogPercent(int)}.
   */
  private static final int[] FLOOR_ALPHA = {0, 0, 100};

  private GlassOpacity() {}

  /** Clamps any progress value to the valid 0–100 % range. */
  public static int clamp(int percent) {
    return percent < MIN ? MIN : Math.min(percent, MAX);
  }

  /**
   * Parses a stored percentage; returns {@link #INVALID} when the text is missing or not a number.
   * Any number (including -7 or 199) is returned as-is so the callers can clamp it.
   */
  public static int parse(String raw) {
    if (raw == null) return INVALID;
    String s = raw.trim();
    if (s.isEmpty()) return INVALID;
    try {
      return Integer.parseInt(s);
    } catch (NumberFormatException e) {
      return INVALID;
    }
  }

  /**
   * Maps a legacy three-step preset to a natural percentage: "clear" was the most see-through
   * (83 %), "medium" matches the dock default, "dense" was the most opaque (22 %). Unknown or
   * null names return -1.
   */
  public static int legacyPercent(String preset) {
    if (preset == null) return -1;
    String s = preset.trim().toLowerCase(java.util.Locale.ROOT);
    if ("clear".equals(s)) return 83;
    if ("medium".equals(s)) return DEFAULT_DOCK;
    if ("dense".equals(s)) return 22;
    return -1;
  }

  /**
   * Dock transparency from the stored values: the dock key wins when valid, otherwise the v1.2
   * single slider ({@code legacyPercent}) is migrated, otherwise the v1.1 preset string, otherwise
   * {@link #DEFAULT_DOCK}.
   */
  public static int dockFromStored(String rawDock, String legacyPercent, String legacyPreset) {
    int own = parse(rawDock);
    if (own != INVALID) return clamp(own);
    int legacy = parse(legacyPercent);
    if (legacy != INVALID) return clamp(legacy);
    int migrated = legacyPercent(legacyPreset);
    return migrated >= 0 ? clamp(migrated) : DEFAULT_DOCK;
  }

  /**
   * Card transparency from the stored card key only; missing / invalid falls back to
   * {@link #DEFAULT_CARD}. The v1.2 single-slider value is deliberately NOT inherited, so a
   * 100 % old slider never wipes out the card surfaces after the update.
   */
  public static int cardFromStored(String rawCard) {
    int own = parse(rawCard);
    return own != INVALID ? clamp(own) : DEFAULT_CARD;
  }

  /** Transparency used for the dialog glass: follows the card slider, capped at {@link #DIALOG_MAX}. */
  public static int dialogPercent(int cardPercent) {
    return Math.min(clamp(cardPercent), DIALOG_MAX);
  }

  /**
   * Fill alpha (0..255) of the glass tint at {@code percent}: 255 (fully opaque) at 0 % down to
   * the style's floor at 100 %. Monotonic: a higher transparency never makes the fill denser.
   */
  public static int fillAlpha(int style, int percent) {
    int s = style < STYLE_CARD || style > STYLE_DIALOG ? STYLE_CARD : style;
    int p = clamp(percent);
    int floor = FLOOR_ALPHA[s];
    int alpha = floor + (int) Math.round((255 - floor) * (1.0 - p / 100.0));
    return Math.max(floor, Math.min(255, alpha));
  }

  /**
   * Multiplier for the decorative sheen and bottom bounce: 1.0 at 0 %, 0.0 at 100 %. At full
   * transparency the highlights vanish completely so the glass is not clouded by white haze.
   */
  public static double highlightScale(int percent) {
    return 1.0 - (clamp(percent) / 100.0);
  }

  /**
   * Backdrop blur strength for the floating dock: 1.0 at 0 %, 0.0 at 100 %. At 100 % the blur
   * layer is skipped entirely, so scrolled cards and text behind the dock stay sharp.
   */
  public static float backdropAlpha(int dockPercent) {
    return (float) (1.0 - (clamp(dockPercent) / 100.0));
  }

  /**
   * Fill multiplier of the selected-tab pill: 1.0 at 0 % down to 0.45 at 100 %, so the indicator
   * stays a clear tinted glass pill with a crisp border at every dock transparency.
   */
  public static double indicatorFillScale(int dockPercent) {
    return 0.45 + 0.55 * (1.0 - (clamp(dockPercent) / 100.0));
  }

  /** Display string for a live percentage value, e.g. "45%". */
  public static String label(int percent) {
    return clamp(percent) + "%";
  }
}
