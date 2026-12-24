// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts.helper;

import android.os.Bundle;
import android.os.IBinder;
import android.os.SystemClock;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;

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
 * <p>Two modes:
 *
 * <ul>
 *   <li><b>One-shot</b> ({@code TriggerHelper cts|gemini [locked]}): looks the service up, calls
 *       it, prints one line and exits (exit codes: 0 accepted, 2 refused, 3 helper error, 64
 *       usage). This is the cold fallback path used by {@code padcts.sh trigger}.
 *   <li><b>Resident daemon</b> ({@code TriggerHelper daemon}): binds once up front, then reads
 *       one-line commands ({@code cts}/{@code gemini}/{@code ping}/{@code quit}) from stdin and
 *       answers each with one flushed line on stdout, reusing the cached binder and the resolved
 *       reflection method. The app keeps its stdin pipe open and writes one line per press; if the
 *       binder dies it rebinds once and retries once, and when the app closes the pipe (EOF) the
 *       daemon exits on its own so no orphan can survive.
 * </ul>
 */
public final class TriggerHelper {
  private static final String SERVICE = "voiceinteraction";

  private TriggerHelper() {}

  public static void main(String[] args) {
    String kind = args != null && args.length > 0 ? args[0] : "";
    if (HelperProtocol.DAEMON.equals(kind)) {
      System.exit(runDaemon());
      return;
    }
    System.exit(run(kind));
  }

  /** One-shot mode: same output lines and exit codes as before the resident daemon existed. */
  static int run(String kind) {
    if (!HelperProtocol.CMD_CTS.equals(kind) && !HelperProtocol.CMD_GEMINI.equals(kind)) {
      System.out.println(HelperProtocol.USAGE_ONESHOT);
      return 64;
    }
    WarmDispatcher dispatcher = new WarmDispatcher(new AndroidBinder());
    String response = dispatcher.handle(kind);
    System.out.println(response);
    if (HelperProtocol.isAccepted(response)) return 0;
    // "accepted=false" as the last token is the system's refusal (exit 2); every reason=/error=
    // line is a helper error (exit 3), matching the pre-daemon contract.
    if (response != null && response.endsWith("accepted=false")) return 2;
    return 3;
  }

  /** Resident mode: one-line protocol on stdin/stdout until quit or stdin EOF. */
  static int runDaemon() {
    WarmDispatcher dispatcher = new WarmDispatcher(new AndroidBinder());
    dispatcher.warmUp(); // bind once now so the first press does not pay the service lookup
    try {
      return dispatcher.serve(
          new InputStreamReader(System.in, StandardCharsets.UTF_8),
          new OutputStreamWriter(System.out, StandardCharsets.UTF_8));
    } catch (IOException e) {
      return 3;
    }
  }

  /**
   * Android side of {@link WarmDispatcher.Binder}. The reflection Method (and whether this ROM's
   * stub takes the trailing result receiver) is resolved once per process and kept static, so a
   * rebind only re-fetches the voiceinteraction binder through ServiceManager and re-wraps it with
   * {@code Stub.asInterface}.
   */
  private static final class AndroidBinder implements WarmDispatcher.Binder {
    private static volatile Method target;
    private static volatile boolean withReceiver;
    private static volatile boolean resolved;

    @Override
    public WarmDispatcher.Session bind() throws Exception {
      Object binder = serviceBinder();
      if (!(binder instanceof IBinder)) throw new WarmDispatcher.BindException("no_voiceinteraction");
      Object manager;
      try {
        Class<?> stub = Class.forName("com.android.internal.app.IVoiceInteractionManagerService$Stub");
        manager = stub.getMethod("asInterface", IBinder.class).invoke(null, binder);
      } catch (Throwable t) {
        manager = null;
      }
      if (manager == null) throw new WarmDispatcher.BindException("no_manager");
      resolveMethod();
      Method m = target;
      if (m == null) throw new WarmDispatcher.BindException("no_method");
      return new AndroidSession(manager, m, withReceiver);
    }

    private static synchronized void resolveMethod() throws Exception {
      if (resolved) return;
      Class<?> type = Class.forName("com.android.internal.app.IVoiceInteractionManagerService");
      Method four = null;
      Method three = null;
      for (Method m : type.getMethods()) {
        if (!"showSessionFromSession".equals(m.getName())) continue;
        Class<?>[] p = m.getParameterTypes();
        if (p.length == 4
            && IBinder.class.isAssignableFrom(p[0])
            && p[1] == Bundle.class
            && p[2] == int.class) {
          four = m;
          break;
        }
        if (p.length == 3
            && IBinder.class.isAssignableFrom(p[0])
            && p[1] == Bundle.class
            && p[2] == int.class) {
          three = m;
        }
      }
      if (four != null) {
        target = four;
        withReceiver = true;
      } else if (three != null) {
        target = three;
        withReceiver = false;
      }
      resolved = true;
    }
  }

  private static final class AndroidSession implements WarmDispatcher.Session {
    private final Object manager;
    private final Method method;
    private final boolean withReceiver;

    AndroidSession(Object manager, Method method, boolean withReceiver) {
      this.manager = manager;
      this.method = method;
      this.withReceiver = withReceiver;
    }

    @Override
    public boolean show(String kind) throws Exception {
      Bundle args = new Bundle();
      args.putLong("invocation_time_ms", SystemClock.elapsedRealtime());
      if (HelperProtocol.CMD_CTS.equals(kind)) args.putInt(HelperProtocol.ENTRY_KEY, 1);
      Object result;
      try {
        result =
            withReceiver
                ? method.invoke(manager, null, args, Integer.valueOf(HelperProtocol.FLAGS), null)
                : method.invoke(manager, null, args, Integer.valueOf(HelperProtocol.FLAGS));
      } catch (InvocationTargetException e) {
        Throwable cause = e.getCause() == null ? e : e.getCause();
        if (WarmDispatcher.isDeadBinder(cause)) {
          throw new WarmDispatcher.DeadBinderException(String.valueOf(cause), cause);
        }
        if (cause instanceof Exception) throw (Exception) cause;
        throw new RuntimeException(cause);
      }
      return Boolean.TRUE.equals(result);
    }
  }

  /** android.os.ServiceManager is hidden; reach it reflectively so javac only needs android.jar. */
  private static Object serviceBinder() throws Exception {
    Class<?> serviceManager = Class.forName("android.os.ServiceManager");
    Method getService = serviceManager.getMethod("getService", String.class);
    try {
      return getService.invoke(null, SERVICE);
    } catch (InvocationTargetException e) {
      Throwable cause = e.getCause() == null ? e : e.getCause();
      if (cause instanceof Exception) throw (Exception) cause;
      throw new RuntimeException(cause);
    }
  }
}
