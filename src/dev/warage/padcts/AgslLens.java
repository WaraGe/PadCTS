// Copyright 2026 이성욱 (PadCTS) — SPDX-License-Identifier: Apache-2.0
// Crystal lens shader adapted from LiquidDroid (https://github.com/NiladriHazra/LiquidDroid,
// Apache-2.0): launcher/Optics.kt LENS_SOURCE and library/glass/src/lens.wgsl. The rounded-box
// distance field, circular sag lip, directional light ray (−0.49, −0.87), specular pow(·,4),
// focus/rim falloff, mist and glow weights are kept 1:1; PadCTS feeds the model a uniform glass
// base colour instead of a wallpaper bitmap (AGSL port, no Rust/Compose binary embedded).
package dev.warage.padcts;

import android.annotation.TargetApi;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RuntimeShader;
import android.graphics.Shader;

/** API 33+ hardware-accelerated crystal lens (Android RuntimeShader / AGSL). */
@TargetApi(33)
final class AgslLens {
  private static final String LENS_SOURCE =
      "uniform shader wall;\n"
          + "uniform float2 pixel, origin, extent, tilt;\n"
          + "uniform float4 lens;\n"
          + "uniform float3 pointer;\n"
          + "half4 main(float2 uv) {\n"
          + "    float r = lens.x;\n"
          + "    float power = lens.y;\n"
          + "    float dp = lens.z;\n"
          + "    float depth = lens.w;\n"
          + "    float2 p = uv - extent;\n"
          + "    float2 q = abs(p) - extent + r;\n"
          + "    float2 e = max(q, float2(0.0));\n"
          + "    float d = r - (length(e) + min(max(q.x,q.y),0.0));\n"
          + "    float2 n = sign(p) * e / max(length(e),0.001);\n"
          + "    // Circular sag profile, with maximum curvature around the outer edge.\n"
          + "    float u = 1.0 - clamp(d / min(14.0 * dp, r * 0.84), 0.0, 1.0);\n"
          + "    float lip = u * u / (1.0 + sqrt(max(0.0, 1.0 - u * u)));\n"
          + "    float2 rel = (pointer.xy - uv) / dp;\n"
          + "    float touch = pointer.z * (1.0 - smoothstep(0.0,135.0,length(rel)));\n"
          + "    float2 ray = float2(-0.49, -0.87) + tilt * 0.75 + rel * (touch * 0.022);\n"
          + "    float2 light = ray / max(length(ray), 0.001);\n"
          + "    float reflected = dot(n,light);\n"
          + "    float spec = pow(abs(reflected), 4.0);\n"
          + "    float focus = max(0.0, 1.0 - abs(d / dp - 0.67) * 1.34);\n"
          + "    float rim = exp(-max(d,0.0) / (dp * 1.48));\n"
          + "    float2 bend = n * (lip * (4.5 + 7.6 * power) * dp + touch * dp);\n"
          + "    float2 sampleAt = (origin + uv - bend - p * 0.045) * pixel;\n"
          + "    float2 b = pixel * dp * (1.25 + 1.65 * depth);\n"
          + "    // One sample across the flat face. Reserve the four neighboring samples and spectral\n"
          + "    // pair for the curved lip. Most of the dock and player stay on the cheap path.\n"
          + "    float3 c = wall.eval(sampleAt).rgb;\n"
          + "    if (u > 0.0) {\n"
          + "        c = c * 0.36 + 0.16 * (wall.eval(sampleAt + b).rgb + wall.eval(sampleAt - b).rgb +\n"
          + "            wall.eval(sampleAt + float2(b.x,-b.y)).rgb + wall.eval(sampleAt + float2(-b.x,b.y)).rgb);\n"
          + "        float2 split = n * lip * dp * 0.72 * pixel;\n"
          + "        c.r = mix(c.r, wall.eval(sampleAt + split).r, lip);\n"
          + "        c.b = mix(c.b, wall.eval(sampleAt - split).b, lip);\n"
          + "    }\n"
          + "    float y = dot(c,float3(0.213,0.715,0.072));\n"
          + "    float v = clamp(uv.y / (2.0 * extent.y), 0.0, 1.0);\n"
          + "    float mist = (0.033 + 0.084 * power + 0.16 * (1.0 - v) * (1.0 - v)) * (1.0 - 0.40 * depth);\n"
          + "    c = mix(c, float3(1.0), mist) * (1.0 - depth * 0.19 - (0.29 + depth * 0.70) * max(0.0, y - 0.44));\n"
          + "    float shade = (0.06 + 0.046 * power) * lip * (1.0 - spec);\n"
          + "    float glow = (0.15 * lip + 0.32 * rim + 0.60 * focus) *\n"
          + "        (0.11 + spec * 0.74 + 0.19 * abs(n.y)) * (0.48 + power * 0.86);\n"
          + "    float inner = (0.05 + 0.11 * power) * lip * max(-reflected, 0.0);\n"
          + "    float shine = glow + inner + 0.13 * touch + rim * touch * 0.37;\n"
          + "    c = mix(c * (1.0 - shade), float3(1.0), clamp(shine, 0.0, 0.96));\n"
          + "    float alpha = smoothstep(-0.5,0.5,d);\n"
          + "    return half4(c * alpha, alpha);\n"
          + "}\n";

  private final RuntimeShader shader;
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

  AgslLens(int baseColor) {
    shader = new RuntimeShader(LENS_SOURCE);
    int opaque = baseColor | 0xFF000000;
    shader.setInputShader(
        "wall", new LinearGradient(0f, 0f, 1f, 1f, opaque, opaque, Shader.TileMode.CLAMP));
    shader.setFloatUniform("pixel", 1f, 1f);
    shader.setFloatUniform("origin", 0f, 0f);
    shader.setFloatUniform("tilt", 0f, 0f);
  }

  /**
   * Draws one crystal piece into the rect [left, top, right, bottom]. {@code pointerX/Y} are
   * touch coordinates relative to the piece (px) and {@code energy} 0..1 is the press-lift spring.
   */
  void draw(
      Canvas canvas,
      float left,
      float top,
      float right,
      float bottom,
      float radiusPx,
      float power,
      float depth,
      float density,
      float pointerX,
      float pointerY,
      float energy,
      int alpha) {
    float w = right - left, h = bottom - top;
    if (w <= 0f || h <= 0f) return;
    shader.setFloatUniform("extent", w / 2f, h / 2f);
    shader.setFloatUniform("lens", radiusPx, power, density, depth);
    shader.setFloatUniform("pointer", pointerX, pointerY, energy);
    paint.setShader(shader);
    paint.setAlpha(Math.max(0, Math.min(255, alpha)));
    canvas.save();
    canvas.translate(left, top);
    canvas.drawRect(0f, 0f, w, h, paint);
    canvas.restore();
  }
}
