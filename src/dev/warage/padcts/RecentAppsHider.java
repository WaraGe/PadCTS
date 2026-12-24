// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.TaskInfo;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import java.util.List;

/**
 * "최근 앱(작업 전환)에서 숨기기" toggle: persists the choice in SharedPreferences and applies it
 * to this screen's task through ActivityManager.getAppTasks() / AppTask.setExcludeFromRecents().
 * No root, no hooks: only the standard per-app task API, wrapped in null/SecurityException guards.
 */
final class RecentAppsHider {
  /** Outcome of one apply pass: {@code applied} tasks updated, {@code error} null on success. */
  static final class Result {
    final int applied;
    final String error;

    Result(int applied, String error) {
      this.applied = applied;
      this.error = error;
    }
  }

  private RecentAppsHider() {}

  private static RecentsHide.Store store(final Context c) {
    final SharedPreferences prefs =
        c.getSharedPreferences(RecentsHide.PREFS, Context.MODE_PRIVATE);
    return new RecentsHide.Store() {
      @Override
      public boolean getBoolean(String key, boolean defaultValue) {
        return prefs.getBoolean(key, defaultValue);
      }

      @Override
      public void putBoolean(String key, boolean value) {
        prefs.edit().putBoolean(key, value).apply();
      }
    };
  }

  /** The saved toggle; OFF by default. */
  static boolean isEnabled(Context c) {
    return RecentsHide.isEnabled(store(c));
  }

  /** Saves the toggle; false if SharedPreferences could not be written. */
  static boolean setEnabled(Context c, boolean enabled) {
    return RecentsHide.setEnabled(store(c), enabled);
  }

  /** Applies the saved toggle to the task this activity lives in. */
  static Result apply(Activity activity) {
    return apply(activity, activity != null && isEnabled(activity));
  }

  /** Applies {@code hide} to this activity's own task, leaving the app's other tasks alone. */
  static Result apply(Activity activity, boolean hide) {
    if (activity == null) return new Result(0, null);
    final ActivityManager am;
    try {
      am = activity.getSystemService(ActivityManager.class);
    } catch (RuntimeException e) {
      return new Result(0, Lang.f("recents_err_no_am", message(e)));
    }
    if (am == null) return new Result(0, Lang.t("recents_err_no_am_generic"));
    final List<ActivityManager.AppTask> tasks;
    try {
      tasks = am.getAppTasks();
    } catch (RuntimeException e) {
      return new Result(0, Lang.f("recents_err_read_failed", message(e)));
    }
    if (tasks == null) return new Result(0, null);
    final int ownTaskId = activity.getTaskId();
    int applied = 0;
    String error = null;
    for (ActivityManager.AppTask task : tasks) {
      if (task == null) continue;
      TaskInfo info = null;
      try {
        info = task.getTaskInfo();
      } catch (RuntimeException ignored) {
        // A task that vanished between getAppTasks() and getTaskInfo() has no TaskInfo.
      }
      String baseActivity = null;
      int taskId = -1;
      if (info != null) {
        taskId = info.taskId;
        baseActivity = className(info.baseActivity);
        if (baseActivity == null && info.baseIntent != null) {
          baseActivity = className(info.baseIntent.getComponent());
        }
      }
      RecentsHide.TaskSnapshot snapshot =
          new RecentsHide.TaskSnapshot(taskId, info != null, baseActivity);
      if (!RecentsHide.shouldApply(snapshot, ownTaskId)) continue;
      try {
        task.setExcludeFromRecents(hide);
        applied++;
      } catch (SecurityException e) {
        error = Lang.f("recents_err_no_permission", message(e));
      } catch (RuntimeException e) {
        error = Lang.f("recents_err_change_failed", message(e));
      }
    }
    return new Result(applied, error);
  }

  private static String className(ComponentName name) {
    return name == null ? null : name.getClassName();
  }

  private static String message(Throwable t) {
    return t.getMessage() == null ? t.toString() : t.getMessage();
  }
}
