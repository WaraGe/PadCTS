// SPDX-License-Identifier: GPL-3.0-only
// PadCTS — pure-Java diagnostic text sanitizer (v1.2.5).
package dev.warage.padcts;

/**
 * Sanitizes untrusted device output before any of it reaches the screen, a toast or a stored
 * log line (v1.2.5 audit).
 *
 * <p>The old code only replaced {@code '\n'} after clipping the text, which let other control
 * characters through: carriage returns could overwrite earlier text, C0/C1 controls and ANSI
 * escape sequences (from {@code am}/{@code pm}/{@code settings} or ROM wrappers) could spoil the
 * layout or hide part of the message, and bidirectional override characters could visually
 * reorder a diagnostic line so that it reads as something else (a masking bypass). Every
 * diagnostic string now goes through {@link #clean(String)}, which removes escape sequences in
 * a fixed-point loop (so nested or malformed escapes cannot slip through) and discards all
 * remaining control, format, bidi and zero-width characters before collapsing whitespace.
 *
 * <p>v1.2.7 audit: the unsafe-character list now uses {@link Character#FORMAT} as its single
 * rule for invisible format characters (bidi overrides/isolates, zero-width space/joiners, word
 * joiner, soft hyphen, BOM, Mongolian vowel separator…) instead of enumerating a subset, and
 * Unicode line/paragraph separators (U+2028/U+2029) are collapsed to a space like newlines.
 */
public final class Diagnostics {
  /** Default maximum length of a diagnostic line. */
  public static final int DEFAULT_CLIP = 220;

  private Diagnostics() {}

  /** True for characters that must never be shown from device output. */
  public static boolean isUnsafe(char c) {
    if (c < 0x20 || c == 0x7f) return true; // C0 controls incl. ESC, \r, \n, \t, NUL
    if (c >= 0x80 && c <= 0x9f) return true; // C1 controls
    // Every Unicode FORMAT character (Cf): bidi overrides/isolates, zero-width space/joiners,
    // word joiner, soft hyphen, BOM, Mongolian vowel separator, etc. — one rule instead of a
    // partial list (Trojan Source style masking).
    return Character.getType(c) == Character.FORMAT;
  }

  /**
   * Removes ANSI/VT escape sequences and unsafe characters, maps tab/newline/CR to a single
   * space and collapses whitespace runs. Result has no leading/trailing space. Never null.
   */
  public static String clean(String raw) {
    if (raw == null) return "";
    String s = raw;
    // Fixed-point removal: a nested escape such as ESC ESC [ 3 1 m must not leave ESC [ 3 1 m.
    String prev;
    int guard = 0;
    do {
      prev = s;
      s = stripEscapes(s);
      if (++guard > 8) break;
    } while (!s.equals(prev));
    StringBuilder out = new StringBuilder(s.length());
    boolean pendingSpace = false;
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c == '\n'
          || c == '\r'
          || c == '\t'
          || c == ' '
          || c == 0x00A0
          || c == 0x3000
          || c == 0x2028
          || c == 0x2029) {
        if (out.length() > 0) pendingSpace = true;
        continue;
      }
      if (isUnsafe(c)) continue;
      if (Character.isSurrogate(c)) {
        // Keep well-formed surrogate pairs, drop unpaired halves.
        if (Character.isHighSurrogate(c)
            && i + 1 < s.length()
            && Character.isLowSurrogate(s.charAt(i + 1))) {
          if (pendingSpace) {
            out.append(' ');
            pendingSpace = false;
          }
          out.append(c).append(s.charAt(++i));
        }
        continue;
      }
      if (pendingSpace) {
        out.append(' ');
        pendingSpace = false;
      }
      out.append(c);
    }
    return out.toString();
  }

  /** Cleans then clips to {@code max} characters (appending an ellipsis when cut). */
  public static String clip(String raw, int max) {
    String s = clean(raw);
    if (max <= 0) return "";
    if (s.length() <= max) return s;
    if (max == 1) return "…";
    int end = max - 1;
    // Never split a surrogate pair at the cut point (drop the high half instead).
    if (end > 0 && Character.isHighSurrogate(s.charAt(end - 1))) end--;
    return s.substring(0, end).trim() + "…";
  }

  /**
   * v1.2.6 audit: cleans then keeps the LAST {@code max} characters (ellipsis at the front).
   * Shell/su errors usually put the real reason at the end of stderr; cutting the raw tail
   * before cleaning could also leave half of an ANSI escape sequence on screen.
   */
  public static String tail(String raw, int max) {
    String s = clean(raw);
    // v1.2.8 audit: same root cause as clip(raw, max <= 0) — a non-positive budget means empty,
    // never the whole untruncated diagnostic line.
    if (max <= 0) return "";
    if (s.length() <= max) return s;
    if (max == 1) return "…";
    int start = s.length() - (max - 1);
    // Never start on a low surrogate half.
    if (start > 0 && Character.isLowSurrogate(s.charAt(start))) start++;
    return "…" + s.substring(start);
  }

  /** Removes ESC-introduced sequences (CSI, OSC, two-char escapes) in one pass. */
  private static String stripEscapes(String s) {
    int n = s.length();
    if (s.indexOf('\u001b') < 0) return s;
    StringBuilder b = new StringBuilder(n);
    for (int i = 0; i < n; i++) {
      char c = s.charAt(i);
      if (c != '\u001b') {
        b.append(c);
        continue;
      }
      if (i + 1 >= n) break;
      char next = s.charAt(i + 1);
      if (next == '[') {
        // CSI: parameters 0x30–0x3F, intermediates 0x20–0x2F, final 0x40–0x7E.
        int j = i + 2;
        while (j < n && s.charAt(j) >= 0x20 && s.charAt(j) <= 0x3F) j++;
        if (j < n && s.charAt(j) >= 0x40 && s.charAt(j) <= 0x7E) j++;
        i = j - 1;
      } else if (next == ']') {
        // OSC: terminated by BEL or ST (ESC \); bounded to avoid swallowing the whole line.
        int j = i + 2;
        int limit = Math.min(n, i + 256);
        while (j < limit) {
          char cj = s.charAt(j);
          if (cj == '\u0007') {
            j++;
            break;
          }
          if (cj == '\u001b' && j + 1 < n && s.charAt(j + 1) == '\\') {
            j += 2;
            break;
          }
          j++;
        }
        i = j - 1;
      } else if (next == '\u001b') {
        // Nested ESC (ESC ESC [ 3 1 m): drop only this ESC and let the next pass handle the rest
        // so a doubled escape cannot leave a bare "[31m" behind.
        continue;
      } else {
        i++; // two-character escape: drop ESC and the following char
      }
    }
    return b.toString();
  }
}
