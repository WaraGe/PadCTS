// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * App-side line client for the resident root helper (pure Java, no Android imports, so the
 * desktop JVM tests drive it over real pipes). One call writes one command line and waits for one
 * {@code padcts-helper:} response line with a deadline.
 *
 * <p>A timed-out request poisons the client: the late answer of an abandoned request must never
 * be read as the answer to the next press, so the caller has to drop and restart the helper
 * instead (first {@link #closeReason()} says why the connection is unusable). Lines that are not
 * helper responses (su banners, {@code app_process} noise) are ignored.
 */
public final class WarmClient {
  public static final String PREFIX = "padcts-helper:";
  private static final String EOF = "\u0000eof";

  private final OutputStream toHelper;
  private final BlockingQueue<String> lines = new ArrayBlockingQueue<>(16);
  private final Thread reader;
  private final AtomicBoolean closed = new AtomicBoolean(false);
  private volatile boolean poisoned;
  private volatile String closeReason;

  public WarmClient(OutputStream toHelper, InputStream fromHelper) {
    this.toHelper = toHelper;
    this.reader = new Thread(() -> readLoop(fromHelper), "PadCtsWarmReader");
    this.reader.setDaemon(true);
    this.reader.start();
  }

  private void readLoop(InputStream from) {
    try (BufferedReader br =
        new BufferedReader(new InputStreamReader(from, StandardCharsets.UTF_8))) {
      String line;
      while ((line = br.readLine()) != null) {
        String t = line.trim();
        if (!t.startsWith(PREFIX)) continue; // su / app_process noise is not a response
        lines.offer(t);
      }
    } catch (IOException ignored) {
    }
    lines.offer(EOF);
  }

  /** True while the helper stream is open, a reader thread is alive and nothing poisoned it. */
  public boolean isAlive() {
    return !closed.get() && !poisoned && reader.isAlive();
  }

  public boolean isPoisoned() {
    return poisoned;
  }

  /** Why the client stopped being usable: "timeout", "eof", "write:…", or null. */
  public String closeReason() {
    return closeReason;
  }

  /**
   * Sends {@code kind} (one line) and waits up to {@code timeoutMs} for the response line.
   * Returns null on timeout, EOF, write failure or when the client was already unusable; in every
   * null case the client is poisoned and should be closed.
   */
  public synchronized String request(String kind, long timeoutMs) {
    if (!isAlive()) {
      if (!poisoned) poison(closed.get() ? "closed" : "eof");
      return null;
    }
    try {
      toHelper.write((kind + "\n").getBytes(StandardCharsets.UTF_8));
      toHelper.flush();
    } catch (IOException e) {
      poison("write:" + e.getMessage());
      return null;
    }
    long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(Math.max(1, timeoutMs));
    while (true) {
      long remaining = deadline - System.nanoTime();
      if (remaining <= 0) {
        poison("timeout");
        return null;
      }
      String line;
      try {
        line = lines.poll(remaining, TimeUnit.NANOSECONDS);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        poison("interrupted");
        return null;
      }
      if (line == null) {
        poison("timeout");
        return null;
      }
      if (EOF.equals(line)) {
        poison("eof");
        return null;
      }
      return line;
    }
  }

  /** Round-trip liveness check used when the helper process is first started. */
  public boolean ping(long timeoutMs) {
    String r = request("ping", timeoutMs);
    return r != null && r.contains("pong");
  }

  private void poison(String reason) {
    poisoned = true;
    closeReason = reason;
  }

  /** Closes our write end of the helper's stdin (the daemon exits on that EOF). Idempotent. */
  public void close() {
    if (!closed.compareAndSet(false, true)) return;
    try {
      toHelper.close();
    } catch (IOException ignored) {
    }
  }
}
