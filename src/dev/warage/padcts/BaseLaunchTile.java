// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts;

import android.app.PendingIntent;
import android.content.Intent;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

/**
 * Stateless launch-style Quick Settings tile. Tapping opens {@link TriggerActivity} through
 * startActivityAndCollapse so the shade collapses first (and, on a locked screen, the system asks
 * for the unlock itself before the activity runs).
 */
public abstract class BaseLaunchTile extends TileService {
  abstract String kind();

  abstract int requestCode();

  /** Lang key of the tile label shown in the Quick Settings panel (follows the app language). */
  abstract String labelKey();

  @Override
  public void onStartListening() {
    Languages.apply(this);
    Tile tile = getQsTile();
    if (tile == null) return;
    tile.setState(Tile.STATE_INACTIVE);
    if (Build.VERSION.SDK_INT >= 29) {
      // The manifest label resource only follows the device locale; set the label from Lang too so
      // a language picked in the app (v0.2.2) is reflected in the panel on the next open.
      tile.setLabel(Lang.t(labelKey()));
      tile.setSubtitle(Lang.t("tile_subtitle"));
    }
    tile.updateTile();
  }

  @Override
  public void onClick() {
    Intent intent =
        new Intent(this, TriggerActivity.class)
            .putExtra(TriggerRunner.EXTRA_KIND, kind())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION);
    if (Build.VERSION.SDK_INT >= 34) {
      PendingIntent pending =
          PendingIntent.getActivity(
              this,
              requestCode(),
              intent,
              PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
      startActivityAndCollapse(pending);
    } else {
      startActivityAndCollapse(intent);
    }
  }
}
