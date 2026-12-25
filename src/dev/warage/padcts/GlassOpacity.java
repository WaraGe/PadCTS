// SPDX-License-Identifier: GPL-3.0-only
// PadCTS — pure-Java model of the Liquid Glass transparency preference (no Android imports).
package dev.warage.padcts;

/**
 * Liquid Glass transparency preference for PadCTS v1.2: one fine 0–100 % value that replaces the
 * old preset buttons on the sister app.
 *
 * <p><b>0 %</b> is the most opaque glass (the fill is fully solid, the page behind never shows
 * through). <b>100 %</b> is the most transparent (the fill drops to a faint tint, while the
 * specular rim, sheen and shadow stay so the surface still reads as glass). Values are stored in
 * {@code SharedPreferences("ui")} as {@code glass_pct}; a legacy string preset stored under
 * {@code glass} ("clear" / "medium" / "dense") is migrated naturally instead of being discarded.
 *
 * <p>Kept pure Java so the boundary clamping, the migration and the per-percent surface alpha are
 * covered by the desktop JVM tests ({@code AppUpdater}-style).
 */
public final class GlassOpacity {
  public static final String PREFS = "ui";
  /** Integer key holding the 0–100 transparency percentage. */
  public static final String KEY = "glass_pct";
  /** Legacy preset key (string "clear" / "medium" / "dense") read only when {@link #KEY} is absent. */
  public static final String LEGACY_KEY = "glass";

  public static final int MIN = 0;
  public static final int MAX = 100;
  /** Returned by {@link #parse(String)} for missing / non-numeric text. */
  public static final int INVALID = Integer.MIN_VALUE;
  /** Balanced default: a visibly glassier surface than the v1.1 look, still comfortable to read. */
  public static final int DEFAULT = 50;

  /** Surface style indices, matching {@code LiquidGlassDrawable.STYLE_*}. */
  public static final int STYLE_CARD = 0;
  public static final int STYLE_CAPSULE = 1;
  public static final int STYLE_DIALOG = 2;

  /**
   * Fill alpha (0..255) at 100 % transparency: a faint tint is kept so a 100 % glass surface still
   * reads as a pane of glass instead of vanishing. The dialog keeps more tint than a card because
   * its text sits directly over the dimmed screen.
   */
  private static final int[] FLOOR_ALPHA = {12, 16, 48};

  private GlassOpacity() {}

  /** Clamps any progress value to the valid 0–100 % range. */
  public static int clamp(int percent) {
    return percent < MIN ? MIN : Math.min(percent, MAX);
  }

  /**
   * Parses a stored percentage; returns {@link #INVALID} when the text is missing or not a number.
   * Any number (including -7 or 199) is returned as-is so {@link #fromStored} can clamp it.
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
   * (83 %), "medium" matches the default, "dense" was the most opaque (22 %). Unknown or null
   * names return -1.
   */
  public static int legacyPercent(String preset) {
    if (preset == null) return -1;
    String s = preset.trim().toLowerCase(java.util.Locale.ROOT);
    if ("clear".equals(s)) return 83;
    if ("medium".equals(s)) return DEFAULT;
    if ("dense".equals(s)) return 22;
    return -1;
  }

  /**
   * Resolves the effective percentage from the stored values: the numbered key wins when valid
   * (clamped to 0–100), otherwise a legacy preset is migrated, otherwise {@link #DEFAULT}.
   */
  public static int fromStored(String rawPercent, String legacyPreset) {
    int parsed = parse(rawPercent);
    if (parsed != INVALID) return clamp(parsed);
    int migrated = legacyPercent(legacyPreset);
    if (migrated >= 0) return clamp(migrated);
    return DEFAULT;
  }

  /**
   * Fill alpha (0..255) of the glass tint at {@code percent}: 255 (fully opaque) at 0 % down to
   * the style's faint floor at 100 %. Monotonic: a higher transparency never makes the fill denser.
   */
  public static int fillAlpha(int style, int percent) {
    int s = style < STYLE_CARD || style > STYLE_DIALOG ? STYLE_CARD : style;
    int p = clamp(percent);
    int floor = FLOOR_ALPHA[s];
    int alpha = 255 - (int) Math.round((255 - floor) * (p / 100.0));
    return Math.max(floor, Math.min(255, alpha));
  }

  /**
   * Multiplier for the decorative sheen and bottom bounce (1.0 at 0 %, 0.55 at 100 %): the
   * highlights soften as the glass becomes clearer, but stay visible so the edge still shines.
   */
  public static double highlightScale(int percent) {
    return 1.0 - 0.45 * (clamp(percent) / 100.0);
  }

  /** Display string for the live percentage value, e.g. "45%". */
  public static String label(int percent) {
    return clamp(percent) + "%";
  }
}
