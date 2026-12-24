// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts;

/** Quick Settings tile: 서클 투 서치 (CTS). */
public final class CtsTileService extends BaseLaunchTile {
  @Override
  String kind() {
    return TriggerPlan.KIND_CTS;
  }

  @Override
  int requestCode() {
    return 4101;
  }

  @Override
  String labelKey() {
    return "tile_label_cts";
  }
}
