// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts.helper;

import java.util.Locale;

/**
 * Pure-Java one-line protocol of the root-side helper. No Android imports so the desktop JVM tests
 * can exercise the exact parser and response formats the resident daemon and the app's
 * {@code WarmClient} speak:
 *
 * <pre>
 *   stdin (one command per line)   stdout (one response line per command, flushed)
 *   ping                        →  padcts-helper: pong
 *   gemini [locked]             →  padcts-helper: kind=gemini flags=7 accepted=true|false
 *   cts [locked]                →  padcts-helper: kind=cts flags=7 accepted=true|false
 *   quit                        →  padcts-helper: bye            (then the daemon exits 0)
 *   (blank line)                →  (nothing)
 *   (anything else)             →  padcts-helper: usage: cts|gemini|ping|quit
 *   (stdin EOF)                 →  the daemon exits 0
 * </pre>
 */
public final class HelperProtocol {
  public static final String PREFIX = "padcts-helper:";
  public static final String CMD_CTS = "cts";
  public static final String CMD_GEMINI = "gemini";
  public static final String CMD_PING = "ping";
  public static final String CMD_QUIT = "quit";
  public static final String CMD_INVALID = "invalid";
  /** First argument that starts the resident daemon ({@code TriggerHelper daemon}). */
  public static final String DAEMON = "daemon";

  public static final int FLAGS = 7;
  public static final String ENTRY_KEY = "omni.entry_point";

  public static final String PONG = PREFIX + " pong";
  public static final String BYE = PREFIX + " bye";
  public static final String USAGE = PREFIX + " usage: cts|gemini|ping|quit";
  public static final String USAGE_ONESHOT = PREFIX + " usage: cts|gemini";

  private HelperProtocol() {}

  /**
   * Normalizes one stdin line to a command constant. Returns {@code null} for a blank line (the
   * caller writes no response) and {@link #CMD_INVALID} for anything unrecognized. Extra tokens
   * after the command (the old one-shot {@code locked} argument) are ignored.
   */
  public static String parse(String line) {
    if (line == null) return null;
    String t = line.trim();
    if (t.isEmpty()) return null;
    int sp = 0;
    while (sp < t.length() && !Character.isWhitespace(t.charAt(sp))) sp++;
    String cmd = t.substring(0, sp).toLowerCase(Locale.ROOT);
    if (CMD_CTS.equals(cmd)
        || CMD_GEMINI.equals(cmd)
        || CMD_PING.equals(cmd)
        || CMD_QUIT.equals(cmd)) {
      return cmd;
    }
    return CMD_INVALID;
  }

  /** {@code padcts-helper: kind=cts flags=7 accepted=true}. */
  public static String accepted(String kind, int flags, boolean accepted) {
    return PREFIX + " kind=" + kind + " flags=" + flags + " accepted=" + accepted;
  }

  /** {@code padcts-helper: kind=cts accepted=false reason=no_voiceinteraction}. */
  public static String reason(String kind, String reason) {
    return PREFIX + " kind=" + kind + " accepted=false reason=" + reason;
  }

  /** {@code padcts-helper: kind=cts accepted=false error=RuntimeException:detail} (≤160 chars). */
  public static String error(String kind, String simpleName, String message) {
    String name = simpleName == null || simpleName.isEmpty() ? "Throwable" : simpleName;
    String msg = message == null ? "" : message;
    msg = msg.replace('\n', ' ').replace('\r', ' ');
    if (msg.length() > 160) msg = msg.substring(0, 160);
    return PREFIX + " kind=" + kind + " accepted=false error=" + name + (msg.isEmpty() ? "" : ":" + msg);
  }

  /** True when a response line (or null) reports the system accepted the session request. */
  public static boolean isAccepted(String response) {
    return response != null
        && response.contains("accepted=true")
        && !response.contains("accepted=false");
  }

  /** True for a line the helper itself wrote (the app ignores su/app_process noise on the pipe). */
  public static boolean isResponseLine(String line) {
    return line != null && line.trim().startsWith(PREFIX);
  }
}
