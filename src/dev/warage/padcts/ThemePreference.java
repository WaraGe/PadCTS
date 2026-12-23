// SPDX-License-Identifier: GPL-3.0-only
// Adapted from wolfdate25/ember ThemePreference.java (GPL-3.0-only).
package dev.warage.padcts;

import android.content.Context;
import android.content.res.Configuration;

/** Dark is the default; light is an explicit choice remembered on this device. */
final class ThemePreference {
  private static final String PREFS = "ui";
  private static final String KEY = "theme";

  private ThemePreference() {}

  static boolean dark(Context c) {
    return !"light".equals(c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, ""));
  }

  static void setDark(Context c, boolean dark) {
    c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY, dark ? "dark" : "light")
        .apply();
  }

  /** Override for Activity.applyOverrideConfiguration, so night resources follow the choice. */
  static Configuration override(Context base) {
    Configuration override = new Configuration();
    int ui = base.getResources().getConfiguration().uiMode;
    override.uiMode =
        (ui & ~Configuration.UI_MODE_NIGHT_MASK)
            | (dark(base) ? Configuration.UI_MODE_NIGHT_YES : Configuration.UI_MODE_NIGHT_NO);
    return override;
  }
}
