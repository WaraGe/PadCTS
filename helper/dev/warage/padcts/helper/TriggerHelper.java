// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts.helper;

import android.os.Bundle;
import android.os.IBinder;
import android.os.SystemClock;
import java.lang.reflect.Method;

/**
 * Tiny root-side helper run with {@code app_process} (deployed to
 * /data/adb/padcts/trigger-helper.dex). It asks the system's voice interaction service to open
 * Google's selected assistant session directly:
 *
 * <pre>
 *   IVoiceInteractionManagerService.showSessionFromSession(null, args, flags)
 *   flags = SHOW_WITH_ASSIST | SHOW_WITH_SCREENSHOT | SHOW_SOURCE_ASSIST_GESTURE (7)
 *   cts    : args.omni.entry_point = 1  (OPD2515 device fact: the entry key selects Circle to Search)
 *   gemini : no CTS argument (ordinary selected assistant session)
 * </pre>
 *
 * <p>Exit codes: 0 accepted, 2 refused by the system, 3 helper error, 64 usage.
 */
public final class TriggerHelper {
  private static final int FLAGS = 7;
  private static final String ENTRY_KEY = "omni.entry_point";

  private TriggerHelper() {}

  public static void main(String[] args) {
    String kind = args != null && args.length > 0 ? args[0] : "";
    int code = run(kind);
    System.exit(code);
  }

  static int run(String kind) {
    boolean cts = "cts".equals(kind);
    if (!cts && !"gemini".equals(kind)) {
      System.out.println("padcts-helper: usage: cts|gemini");
      return 64;
    }
    try {
      Bundle args = new Bundle();
      args.putLong("invocation_time_ms", SystemClock.elapsedRealtime());
      if (cts) args.putInt(ENTRY_KEY, 1);

      Object binder = getService("voiceinteraction");
      if (!(binder instanceof IBinder)) {
        System.out.println("padcts-helper: kind=" + kind + " accepted=false reason=no_voiceinteraction");
        return 3;
      }
      Class<?> stub = Class.forName("com.android.internal.app.IVoiceInteractionManagerService$Stub");
      Object manager = stub.getMethod("asInterface", IBinder.class).invoke(null, binder);
      if (manager == null) {
        System.out.println("padcts-helper: kind=" + kind + " accepted=false reason=no_manager");
        return 3;
      }
      Class<?> type = Class.forName("com.android.internal.app.IVoiceInteractionManagerService");
      Method target = null;
      boolean withReceiver = false;
      for (Method m : type.getMethods()) {
        if (!"showSessionFromSession".equals(m.getName())) continue;
        Class<?>[] p = m.getParameterTypes();
        if (p.length == 4
            && IBinder.class.isAssignableFrom(p[0])
            && p[1] == Bundle.class
            && p[2] == int.class) {
          target = m;
          withReceiver = true;
          break;
        }
        if (p.length == 3
            && IBinder.class.isAssignableFrom(p[0])
            && p[1] == Bundle.class
            && p[2] == int.class) {
          target = m;
          withReceiver = false;
        }
      }
      if (target == null) {
        System.out.println("padcts-helper: kind=" + kind + " accepted=false reason=no_method");
        return 3;
      }
      Object result =
          withReceiver
              ? target.invoke(manager, null, args, Integer.valueOf(FLAGS), null)
              : target.invoke(manager, null, args, Integer.valueOf(FLAGS));
      boolean accepted = Boolean.TRUE.equals(result);
      System.out.println(
          "padcts-helper: kind=" + kind + " flags=" + FLAGS + " accepted=" + accepted);
      return accepted ? 0 : 2;
    } catch (Throwable t) {
      Throwable cause = t.getCause() == null ? t : t.getCause();
      String msg = cause.getMessage() == null ? "" : cause.getMessage();
      if (msg.length() > 160) msg = msg.substring(0, 160);
      System.out.println(
          "padcts-helper: kind="
              + kind
              + " accepted=false error="
              + cause.getClass().getSimpleName()
              + (msg.isEmpty() ? "" : ":" + msg));
      return 3;
    }
  }

  /** android.os.ServiceManager is hidden; reach it reflectively so javac only needs android.jar. */
  private static Object getService(String name) throws Exception {
    Class<?> serviceManager = Class.forName("android.os.ServiceManager");
    Method getService = serviceManager.getMethod("getService", String.class);
    return getService.invoke(null, name);
  }
}
