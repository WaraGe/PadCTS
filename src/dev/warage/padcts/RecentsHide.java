// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure-Java rules for the "최근 앱(작업 전환)에서 숨기기" toggle. The Android side
 * ({@link RecentAppsHider}) supplies SharedPreferences and ActivityManager.AppTask snapshots;
 * keeping the default/save/restore and task-selection rules here lets the desktop JVM tests cover
 * them without an Android runtime.
 */
final class RecentsHide {
  /** Same preference file as ThemePreference ("ui"), with its own boolean key. */
  static final String PREFS = "ui";

  static final String KEY_ENABLED = "hide_from_recents";
  static final String MAIN_ACTIVITY = "dev.warage.padcts.MainActivity";
  static final String TRIGGER_ACTIVITY = "dev.warage.padcts.TriggerActivity";

  /** Minimal preference store so the default/save/restore path is testable without Android. */
  interface Store {
    boolean getBoolean(String key, boolean defaultValue);

    void putBoolean(String key, boolean value);
  }

  private RecentsHide() {}

  /** Default OFF. A missing, null or wrongly typed value counts as OFF. */
  static boolean isEnabled(Store store) {
    if (store == null) return false;
    try {
      return store.getBoolean(KEY_ENABLED, false);
    } catch (RuntimeException e) {
      return false;
    }
  }

  /** Saves the toggle; false when the write fails. */
  static boolean setEnabled(Store store, boolean enabled) {
    if (store == null) return false;
    try {
      store.putBoolean(KEY_ENABLED, enabled);
      return true;
    } catch (RuntimeException e) {
      return false;
    }
  }

  /** One ActivityManager.AppTask as read defensively (a gone task has no TaskInfo). */
  static final class TaskSnapshot {
    final int taskId;
    final boolean infoPresent;
    final String baseActivity;

    TaskSnapshot(int taskId, boolean infoPresent, String baseActivity) {
      this.taskId = taskId;
      this.infoPresent = infoPresent;
      this.baseActivity = baseActivity;
    }
  }

  /**
   * Only the task this screen lives in may be toggled. getAppTasks() also lists the invisible
   * TriggerActivity tile trampoline, whose own task has android:excludeFromRecents="true" and
   * taskAffinity="" in the manifest; clearing its exclusion when the user turns the toggle OFF
   * would put that translucent trampoline into recents. A task with no TaskInfo is already gone
   * from the stack, so it is skipped too.
   */
  static boolean shouldApply(TaskSnapshot task, int ownTaskId) {
    if (task == null || !task.infoPresent) return false;
    if (task.taskId != ownTaskId) return false;
    return !isTriggerActivity(task.baseActivity);
  }

  /** Matches the full class name and both ComponentName short-string forms. */
  static boolean isTriggerActivity(String component) {
    if (component == null) return false;
    return component.equals(TRIGGER_ACTIVITY)
        || component.equals("dev.warage.padcts/.TriggerActivity")
        || component.equals(".TriggerActivity");
  }

  /** Task ids that should receive setExcludeFromRecents(hide), in list order without duplicates. */
  static int[] targetTaskIds(List<TaskSnapshot> tasks, int ownTaskId) {
    if (tasks == null) return new int[0];
    List<Integer> ids = new ArrayList<>();
    for (TaskSnapshot task : tasks) {
      if (!shouldApply(task, ownTaskId)) continue;
      Integer id = Integer.valueOf(task.taskId);
      if (!ids.contains(id)) ids.add(id);
    }
    int[] out = new int[ids.size()];
    for (int i = 0; i < out.length; i++) out[i] = ids.get(i);
    return out;
  }
}
