// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts;

/** Quick Settings tile: 제미나이 (Gemini). */
public final class GeminiTileService extends BaseLaunchTile {
  @Override
  String kind() {
    return TriggerPlan.KIND_GEMINI;
  }

  @Override
  int requestCode() {
    return 4102;
  }

  @Override
  String labelKey() {
    return "tile_label_gemini";
  }
}
