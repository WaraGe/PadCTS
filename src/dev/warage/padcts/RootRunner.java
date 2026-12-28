// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

/**
 * Runs shell commands through {@code su} (temporary root from Shark-en + KernelSU) and captures
 * exit code, stdout and stderr with a timeout. Also supports feeding stdin bytes (used to deploy
 * the root-side helper script and helper dex without touching app-private files).
 */
public final class RootRunner {
  private static final int MAX_CAPTURE_BYTES = 2 * 1024 * 1024;

  public static final class Result {
    public final boolean launched;
    public final String launchError;
    public final int exitCode;
    public final boolean timedOut;
    public final String stdout;
    public final String stderr;

    public Result(
        boolean launched,
        String launchError,
        int exitCode,
        boolean timedOut,
        String stdout,
        String stderr) {
      this.launched = launched;
      this.launchError = launchError;
      this.exitCode = exitCode;
      this.timedOut = timedOut;
      this.stdout = stdout == null ? "" : stdout;
      this.stderr = stderr == null ? "" : stderr;
    }

    public boolean ok() {
      return launched && !timedOut && exitCode == 0;
    }

    public String combined() {
      String o = stdout.trim();
      String e = stderr.trim();
      if (o.isEmpty()) return e;
      if (e.isEmpty()) return o;
      return o + "\n" + e;
    }

    /**
     * Short, user-presentable reason the command failed. v1.2.6 audit: su / shell stderr is
     * untrusted device output and goes through the shared Diagnostics sanitizer before it reaches
     * a callout, a toast or a stored log line (same root cause as the v1.2.5 CtsRepository fix —
     * this shared helper was the remaining unsanitized entry point).
     */
    public String failureDetail() {
      if (!launched) {
        return launchError == null
            ? Lang.t("root_err_no_launch")
            : Diagnostics.clip(launchError, 300);
      }
      if (timedOut) return Lang.t("root_err_timeout");
      String detail = Diagnostics.tail(combined(), 300);
      return detail.isEmpty() ? ("exit code " + exitCode) : detail;
    }
  }

  public Result su(String script, long timeoutSec) {
    return exec(new String[] {"su", "-c", script}, null, timeoutSec);
  }

  public Result suWithInput(String script, byte[] input, long timeoutSec) {
    return exec(new String[] {"su", "-c", script}, input, timeoutSec);
  }

  public Result sh(String script, long timeoutSec) {
    return exec(new String[] {"sh", "-c", script}, null, timeoutSec);
  }

  private static Result exec(String[] cmd, final byte[] input, long timeoutSec) {
    Process p;
    try {
      p = new ProcessBuilder(cmd).redirectErrorStream(false).start();
    } catch (IOException e) {
      String msg = e.getMessage() == null ? e.toString() : e.getMessage();
      return new Result(false, msg, -1, false, "", "");
    }
    final ByteArrayOutputStream out = new ByteArrayOutputStream();
    final ByteArrayOutputStream err = new ByteArrayOutputStream();
    Thread tOut = drain(p.getInputStream(), out);
    Thread tErr = drain(p.getErrorStream(), err);

    Thread tIn = null;
    if (input != null) {
      tIn =
          new Thread(
              () -> {
                try (OutputStream os = p.getOutputStream()) {
                  os.write(input);
                  os.flush();
                } catch (IOException ignored) {
                }
              });
      tIn.setDaemon(true);
      tIn.start();
    }

    boolean finished;
    try {
      finished = p.waitFor(timeoutSec, TimeUnit.SECONDS);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      p.destroyForcibly();
      return new Result(true, null, -1, true, "", "");
    }
    boolean timedOut = !finished;
    if (timedOut) {
      p.destroyForcibly();
      try {
        p.waitFor(2, TimeUnit.SECONDS);
      } catch (InterruptedException ignored) {
        Thread.currentThread().interrupt();
      }
    }
    joinQuietly(tOut);
    joinQuietly(tErr);
    int code = timedOut ? -1 : p.exitValue();
    return new Result(
        true,
        null,
        code,
        timedOut,
        new String(out.toByteArray(), StandardCharsets.UTF_8),
        new String(err.toByteArray(), StandardCharsets.UTF_8));
  }

  private static Thread drain(final InputStream in, final ByteArrayOutputStream sink) {
    Thread t =
        new Thread(
            () -> {
              byte[] buf = new byte[8192];
              try (InputStream s = in) {
                int n;
                while ((n = s.read(buf)) != -1) {
                  synchronized (sink) {
                    if (sink.size() < MAX_CAPTURE_BYTES) {
                      sink.write(buf, 0, Math.min(n, MAX_CAPTURE_BYTES - sink.size()));
                    }
                  }
                }
              } catch (IOException ignored) {
              }
            });
    t.setDaemon(true);
    t.start();
    return t;
  }

  private static void joinQuietly(Thread t) {
    if (t == null) return;
    try {
      t.join(3000);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }

  /** Single-quotes a string for POSIX sh. */
  public static String q(String s) {
    if (s == null) return "''";
    return "'" + s.replace("'", "'\"'\"'") + "'";
  }

  /** Reverses {@link #q(String)} for the single-quote form; returns the input unchanged if unquoted. */
  public static String unq(String s) {
    if (s == null) return "";
    String t = s.trim();
    if (t.length() < 2 || t.charAt(0) != '\'' || t.charAt(t.length() - 1) != '\'') {
      return t;
    }
    String body = t.substring(1, t.length() - 1);
    return body.replace("'\"'\"'", "'");
  }
}
