// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The five selectable launcher icon variants (v0.2.1). Pure Java so the desktop JVM tests can
 * verify the same rules the UI uses: valid ids, labels, the <activity-alias> class names declared
 * in AndroidManifest.xml, which alias should be enabled for a chosen icon, and the order used when
 * switching (enable the new alias first, then disable the other four, so the app never disappears
 * from the launcher mid-switch).
 */
final class IconChoice {
  static final String PREFS = "ui";
  static final String KEY = "icon";
  static final String DEFAULT_ID = "amber";

  /** One selectable icon: id (saved in preferences), short Korean label and its alias class. */
  static final class Option {
    final String id;
    final String label;
    final String aliasClassName;

    Option(String id, String label, String aliasClassName) {
      this.id = id;
      this.label = label;
      this.aliasClassName = aliasClassName;
    }

    String aliasSimpleName() {
      return aliasClassName.substring(aliasClassName.lastIndexOf('.') + 1);
    }
  }

  private static final Option[] OPTIONS = {
    new Option("amber", "앰버", "dev.warage.padcts.LauncherAmber"),
    new Option("indigo", "인디고", "dev.warage.padcts.LauncherIndigo"),
    new Option("aurora", "오로라", "dev.warage.padcts.LauncherAurora"),
    new Option("titanium", "티타늄", "dev.warage.padcts.LauncherTitanium"),
    new Option("violet", "바이올렛", "dev.warage.padcts.LauncherViolet"),
  };

  private static final String LAUNCHER_DELAY_NOTE =
      "일부 런처는 아이콘 반영까지 몇 초 걸릴 수 있어요.";

  private IconChoice() {}

  static List<Option> options() {
    return Collections.unmodifiableList(Arrays.asList(OPTIONS));
  }

  static boolean isValid(String id) {
    return find(id) != null;
  }

  /** Returns the option for {@code id}, or null when it is null/unknown. */
  static Option find(String id) {
    if (id == null) return null;
    for (Option o : OPTIONS) {
      if (o.id.equals(id)) return o;
    }
    return null;
  }

  /** Unknown or missing saved values fall back to the default (amber) icon. */
  static String normalize(String id) {
    return isValid(id) ? id : DEFAULT_ID;
  }

  static Option option(String id) {
    return find(normalize(id));
  }

  static String label(String id) {
    return option(id).label;
  }

  static String aliasClassName(String id) {
    return option(id).aliasClassName;
  }

  static List<String> aliasClassNames() {
    List<String> names = new ArrayList<>();
    for (Option o : OPTIONS) names.add(o.aliasClassName);
    return names;
  }

  /** True when {@code aliasClassName} is the alias that should be enabled for {@code selectedId}. */
  static boolean isSelected(String aliasClassName, String selectedId) {
    return aliasClassName != null && aliasClassName.equals(aliasClassName(selectedId));
  }

  /**
   * Desired enabled state of every alias for the chosen icon: exactly one alias enabled (the
   * chosen one) and the other four disabled.
   */
  static Map<String, Boolean> statesFor(String selectedId) {
    String chosen = aliasClassName(selectedId);
    Map<String, Boolean> states = new LinkedHashMap<>();
    for (Option o : OPTIONS) states.put(o.aliasClassName, o.aliasClassName.equals(chosen));
    return states;
  }

  /**
   * Safe switching order: the chosen alias first (enabled), then the other four (disabled). The
   * app therefore has an enabled launcher entry at every step of the switch.
   */
  static List<String> enableOrder(String selectedId) {
    String chosen = aliasClassName(selectedId);
    List<String> order = new ArrayList<>();
    order.add(chosen);
    for (Option o : OPTIONS) {
      if (!o.aliasClassName.equals(chosen)) order.add(o.aliasClassName);
    }
    return order;
  }

  /** Caption shown under the ICON card (launcher refresh can take a few seconds). */
  static String launcherDelayNote() {
    return LAUNCHER_DELAY_NOTE;
  }

  /** Success callout after a switch. */
  static String switchNotice(String id) {
    return label(id) + " 아이콘으로 바꿨어요. " + LAUNCHER_DELAY_NOTE;
  }
}
