// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;

/**
 * Pure solid app background behind the glass (v1.2.5).
 *
 * <p>Standing rule: no colour gradients, no decorative orbs — light mode is pure {@code #FFFFFF}
 * and dark mode is pure {@code #000000}. v1.2.2 had already removed the coloured gradient and
 * orbs but kept a near-white/near-black two-stop gradient; v1.2.5 makes it one flat colour so the
 * low-alpha Liquid Glass surfaces and their 1 dp hairlines sit on the cleanest possible base.
 *
 * <p>{@link #draw(Canvas)} allocates nothing (one solid Paint, no shader). Safe on API 28–35.
 */
final class AmbientBackground extends Drawable {
  /** Light mode: pure white (#FFFFFF). */
  public static final int LIGHT_SOLID = 0xFFFFFFFF;
  /** Dark mode: pure black (#000000). */
  public static final int DARK_SOLID = 0xFF000000;

  private final Paint basePaint = new Paint();
  private final int color;
  private int width;
  private int height;

  AmbientBackground(Context c) {
    color = ThemePreference.dark(c) ? DARK_SOLID : LIGHT_SOLID;
    basePaint.setStyle(Paint.Style.FILL);
    basePaint.setColor(color);
  }

  /** The solid colour this background paints. */
  int color() {
    return color;
  }

  @Override
  public void setBounds(int left, int top, int right, int bottom) {
    super.setBounds(left, top, right, bottom);
    width = Math.max(1, right - left);
    height = Math.max(1, bottom - top);
  }

  @Override
  public void draw(Canvas canvas) {
    if (width <= 0 || height <= 0) return;
    canvas.drawRect(0f, 0f, width, height, basePaint);
  }

  @Override
  public void setAlpha(int alpha) {
    basePaint.setAlpha(alpha);
    invalidateSelf();
  }

  @Override
  public int getAlpha() {
    return basePaint.getAlpha();
  }

  @Override
  public void setColorFilter(ColorFilter cf) {
    basePaint.setColorFilter(cf);
    invalidateSelf();
  }

  @Override
  public int getOpacity() {
    return PixelFormat.OPAQUE;
  }
}
