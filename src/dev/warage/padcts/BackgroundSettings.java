// SPDX-License-Identifier: GPL-3.0-only
// PadCTS — pure-Java catalogue of the background-running settings shortcuts (no Android imports).
package dev.warage.padcts;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * v1.2 — background settings shortcuts for the HOME tab. The Breeno log watcher runs in a
 * foreground service under temporary root, and ColorOS can still freeze or stop it unless PadCTS
 * is exempt from battery optimisation and allowed to auto-start / run in the background.
 *
 * <p>The generic Android screen is opened with {@link #ACTION_BATTERY_OPTIMIZATION} (the list of
 * apps exempt from battery optimisation — no extra permission is needed; the per-app
 * {@code ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS} dialog would require adding a sixth
 * permission and is deliberately NOT used). ColorOS / OxygenOS auto-start screens are internal
 * activities with no public contract, so they are tried in order (newest OPlus package first,
 * older ColorOS packages after) and every failure falls back to this app's system App info screen.
 *
 * <p>Pure Java so the candidate order and validity are unit-tested on the desktop JVM.
 */
public final class BackgroundSettings {
  /** Android's "Battery optimisation" list (Settings → Battery → Battery optimisation). */
  public static final String ACTION_BATTERY_OPTIMIZATION =
      "android.settings.IGNORE_BATTERY_OPTIMIZATION_SETTINGS";
  /** This app's system App info screen — the always-available fallback. */
  public static final String ACTION_APP_DETAILS = "android.settings.APPLICATION_DETAILS_SETTINGS";

  /**
   * Known ColorOS / OxygenOS / OPlus auto-start ("Auto launch") activities, newest packages first.
   * Sourced from real-device reports: com.oplus.battery (ColorOS 13+ / OxygenOS 13+), then the
   * ColorOS 7–11 safecenter/oppo.safe screens. None is guaranteed on a given ROM, so the caller
   * walks the list and keeps the first one that actually starts.
   */
  private static final String[][] AUTOSTART = {
    {"com.oplus.battery", "com.oplus.startupapp.view.StartupAppListActivity"},
    {"com.oplus.safecenter", "com.oplus.safecenter.permission.startup.StartupAppListActivity"},
    {"com.oplus.safecenter", "com.oplus.safecenter.startupapp.view.StartupAppListActivity"},
    {"com.oplus.safecenter", "com.oplus.safecenter.startupapp.StartupAppListActivity"},
    {"com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"},
    {"com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity"},
    {"com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity"},
    {"com.oneplus.security", "com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity"},
    {"com.oplus.battery", "com.oplus.battery.startup.StartupManagerActivity"},
    {"com.coloros.oppoguardelf", "com.coloros.powermanager.fuelgaue.PowerUsageModelActivity"},
  };

  private BackgroundSettings() {}

  /** Auto-start candidates as {package, class} pairs, in the order they should be attempted. */
  public static List<String[]> autostartCandidates() {
    List<String[]> out = new ArrayList<>();
    for (String[] pair : AUTOSTART) out.add(new String[] {pair[0], pair[1]});
    return Collections.unmodifiableList(out);
  }

  /** True when a package / class pair is a well-formed explicit component name. */
  public static boolean validComponent(String pkg, String cls) {
    if (pkg == null || cls == null) return false;
    if (pkg.contains("/") || cls.contains("/") || pkg.contains(" ") || cls.contains(" ")) return false;
    if (pkg.indexOf('.') <= 0 || cls.indexOf('.') <= 0) return false;
    if (pkg.startsWith(".") || pkg.endsWith(".") || cls.startsWith(".") || cls.endsWith(".")) return false;
    return true;
  }

  /** True when the manifest would need {@code REQUEST_IGNORE_BATTERY_OPTIMIZATIONS} for an action. */
  public static boolean needsBatteryDialogPermission(String action) {
    return "android.settings.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS".equals(action);
  }

  /** Guard against someone pasting the wrong constant: our battery shortcut never needs a permission. */
  public static boolean isPermissionFreeBatteryAction(String action) {
    return ACTION_BATTERY_OPTIMIZATION.equals(action) && !needsBatteryDialogPermission(action);
  }

  /** Labels used by the JVM tests to keep the generation coverage honest. */
  public static List<String> candidatePackages() {
    List<String> out = new ArrayList<>();
    for (String[] pair : AUTOSTART) {
      if (!out.contains(pair[0])) out.add(pair[0]);
    }
    return out;
  }

  /** All class names in attempt order (test helper). */
  public static List<String> candidateClasses() {
    List<String> out = new ArrayList<>();
    for (String[] pair : AUTOSTART) out.add(pair[1]);
    return out;
  }

  /** The ordered generation list is documented in one place for the tests. */
  public static List<String> expectedGenerations() {
    return Arrays.asList("com.oplus.battery", "com.oplus.safecenter", "com.coloros.safecenter", "com.oppo.safe");
  }
}
