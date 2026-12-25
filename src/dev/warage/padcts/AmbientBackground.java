// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

/**
 * Soft ambient background behind the app (v1.2.1): a gentle vertical gradient plus three large,
 * very soft coloured orbs (sky blue / lavender / silver in light mode; deep blue / violet / teal
 * in dark mode). It gives the clear Liquid Glass cards and the transparent bottom dock something
 * to refract, so 100 % transparency reads as glass instead of a flat gray plane — while staying
 * bright and calm enough for dark text in light mode and light text in dark mode.
 *
 * <p>Shaders are built once per bounds change; {@link #draw(Canvas)} allocates nothing. Pure
 * gradient/radial drawing — no blur filter, no RenderEffect, safe on API 28–35.
 */
final class AmbientBackground extends Drawable {
  private final float density;
  private final Paint basePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint[] orbPaints = new Paint[3];
  private final int[] baseColors;
  private final int[][] orbColors;
  private final float[][] orbSpec; // {cx, cy, radius} as fractions of width/height/ max dimension
  private int width;
  private int height;

  AmbientBackground(Context c) {
    density = c.getResources().getDisplayMetrics().density;
    boolean dark = ThemePreference.dark(c);
    for (int i = 0; i < orbPaints.length; i++) {
      orbPaints[i] = new Paint(Paint.ANTI_ALIAS_FLAG);
      orbPaints[i].setStyle(Paint.Style.FILL);
      orbPaints[i].setDither(true);
    }
    if (dark) {
      baseColors = new int[] {0xFF070A12, 0xFF05070D, 0xFF0C0A17};
      orbColors =
          new int[][] {
            {0x38406FD8, 0x1C3558B0, 0x003558B0},
            {0x336B4BD6, 0x185A3DC0, 0x005A3DC0},
            {0x28408AC8, 0x143A7AB8, 0x003A7AB8}
          };
    } else {
      baseColors = new int[] {0xFFF2F8FF, 0xFFEBF1FB, 0xFFF5F0FD};
      orbColors =
          new int[][] {
            {0x66A8C8FF, 0x33C9C0F8, 0x00C9C0F8},
            {0x59C4B5F5, 0x2BD8C8FA, 0x00D8C8FA},
            {0x4DB7E0F5, 0x22CFE8FA, 0x00CFE8FA}
          };
    }
    // Centre x, centre y, radius — all as fractions (radius of the larger dimension).
    orbSpec =
        new float[][] {
          {0.86f, 0.10f, 0.62f},
          {0.08f, 0.56f, 0.52f},
          {0.72f, 0.94f, 0.48f}
        };
    basePaint.setStyle(Paint.Style.FILL);
  }

  @Override
  public void setBounds(int left, int top, int right, int bottom) {
    super.setBounds(left, top, right, bottom);
    width = Math.max(1, right - left);
    height = Math.max(1, bottom - top);
    rebuild();
  }

  private void rebuild() {
    basePaint.setShader(
        new LinearGradient(
            0f,
            0f,
            0f,
            height,
            baseColors,
            new float[] {0f, 0.48f, 1f},
            Shader.TileMode.CLAMP));
    float maxDim = Math.max(width, height);
    for (int i = 0; i < orbPaints.length; i++) {
      float cx = width * orbSpec[i][0];
      float cy = height * orbSpec[i][1];
      float radius = Math.max(1f, maxDim * orbSpec[i][2]);
      orbPaints[i].setShader(
          new RadialGradient(
              cx,
              cy,
              radius,
              orbColors[i],
              new float[] {0f, 0.52f, 1f},
              Shader.TileMode.CLAMP));
    }
  }

  @Override
  public void draw(Canvas canvas) {
    if (width <= 0 || height <= 0) return;
    canvas.drawRect(0f, 0f, width, height, basePaint);
    for (int i = 0; i < orbPaints.length; i++) {
      // Each orb is a full-rect radial gradient whose outer colour is transparent.
      canvas.drawRect(0f, 0f, width, height, orbPaints[i]);
    }
  }

  @Override
  public void setAlpha(int alpha) {
    basePaint.setAlpha(alpha);
    for (Paint p : orbPaints) p.setAlpha(alpha);
    invalidateSelf();
  }

  @Override
  public int getAlpha() {
    return basePaint.getAlpha();
  }

  @Override
  public void setColorFilter(ColorFilter cf) {
    basePaint.setColorFilter(cf);
    for (Paint p : orbPaints) p.setColorFilter(cf);
    invalidateSelf();
  }

  @Override
  public int getOpacity() {
    return PixelFormat.OPAQUE;
  }
}
