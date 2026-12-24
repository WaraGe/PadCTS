// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts.helper;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.Reader;
import java.io.Writer;

/**
 * Pure-Java request loop of the resident helper. It keeps one bound voice-interaction session
 * (the Android side caches the service binder and the resolved reflection method) and turns one
 * protocol line into one response line:
 *
 * <ul>
 *   <li>the cached binder is reused for every later command (no {@code ServiceManager.getService}
 *       lookup per press);
 *   <li>when the cached binder dies ({@code DeadObjectException}, detected by class name so this
 *       class stays Android-free), it rebinds once and retries the call exactly once;
 *   <li>any other failure is reported as one response line and the loop keeps serving.
 * </ul>
 */
public final class WarmDispatcher {
  /** One bound voice-interaction session. {@code show} returns true when the system accepted it. */
  public interface Session {
    boolean show(String kind) throws Exception;
  }

  /** Creates a fresh session: service lookup + asInterface + method resolve. */
  public interface Binder {
    Session bind() throws Exception;
  }

  /** The cached binder is gone; the dispatcher rebinds once and retries once. */
  public static class DeadBinderException extends Exception {
    public DeadBinderException(String message) {
      super(message);
    }

    public DeadBinderException(String message, Throwable cause) {
      super(message, cause);
    }
  }

  /** The service/manager/method could not be resolved; {@code reason} is the response token. */
  public static class BindException extends Exception {
    public final String reason;

    public BindException(String reason) {
      super(reason);
      this.reason = reason;
    }
  }

  private final Binder binder;
  private Session session;
  private int binds;
  private int rebinds;

  public WarmDispatcher(Binder binder) {
    this.binder = binder;
  }

  /** Number of successful binds (initial + rebinds). */
  public int bindCount() {
    return binds;
  }

  /** Number of rebinds caused by a dead cached binder. */
  public int rebindCount() {
    return rebinds;
  }

  public boolean isBound() {
    return session != null;
  }

  /** Binds eagerly so the first real request does not pay the lookup cost. Never throws. */
  public boolean warmUp() {
    try {
      ensureSession();
      return true;
    } catch (Throwable ignored) {
      return false;
    }
  }

  private Session ensureSession() throws Exception {
    if (session == null) {
      session = binder.bind();
      binds++;
    }
    return session;
  }

  /** Dead-binder detection by class name, walking the cause chain (wrapped reflection errors too). */
  public static boolean isDeadBinder(Throwable t) {
    int depth = 0;
    while (t != null && depth++ < 8) {
      if (t instanceof DeadBinderException) return true;
      String name = t.getClass().getSimpleName();
      if ("DeadObjectException".equals(name) || "DeadSystemException".equals(name)) return true;
      t = t.getCause();
    }
    return false;
  }

  /** Handles one protocol line and returns the response line (null for a blank line). */
  public String handle(String line) {
    String cmd = HelperProtocol.parse(line);
    if (cmd == null) return null;
    if (HelperProtocol.CMD_PING.equals(cmd)) return HelperProtocol.PONG;
    if (HelperProtocol.CMD_QUIT.equals(cmd)) return HelperProtocol.BYE;
    if (HelperProtocol.CMD_INVALID.equals(cmd)) return HelperProtocol.USAGE;
    try {
      return invoke(cmd);
    } catch (BindException e) {
      return HelperProtocol.reason(cmd, e.reason);
    } catch (Throwable t) {
      // A dead binder that survived the rebind + single retry (or a wrapped DeadObjectException):
      // report it as a reason token so the caller falls back to the one-shot plan cleanly.
      if (isDeadBinder(t)) return HelperProtocol.reason(cmd, "dead_binder");
      return HelperProtocol.error(cmd, t.getClass().getSimpleName(), t.getMessage());
    }
  }

  private String invoke(String kind) throws Exception {
    try {
      return call(ensureSession(), kind);
    } catch (Exception first) {
      if (!isDeadBinder(first)) throw first;
      // Cached binder died: drop it, rebind once, retry the call once.
      session = null;
      rebinds++;
      return call(ensureSession(), kind);
    }
  }

  private static String call(Session s, String kind) throws Exception {
    boolean accepted = s.show(kind);
    return HelperProtocol.accepted(kind, HelperProtocol.FLAGS, accepted);
  }

  /**
   * Serves protocol lines from {@code in} to {@code out} until {@code quit} or EOF (returns 0).
   * Every response line is flushed immediately so the client wakes up without buffering delay.
   */
  public int serve(Reader in, Writer out) throws IOException {
    BufferedReader br = in instanceof BufferedReader ? (BufferedReader) in : new BufferedReader(in);
    PrintWriter pw = new PrintWriter(out, false);
    String line;
    while ((line = br.readLine()) != null) {
      if (HelperProtocol.CMD_QUIT.equals(HelperProtocol.parse(line))) {
        pw.println(HelperProtocol.BYE);
        pw.flush();
        return 0;
      }
      String response = handle(line);
      if (response == null) continue;
      pw.println(response);
      pw.flush();
    }
    return 0; // stdin EOF: the app closed the pipe → the daemon exits, no orphan
  }
}
