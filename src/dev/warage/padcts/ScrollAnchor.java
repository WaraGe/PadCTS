// SPDX-License-Identifier: GPL-3.0-only
// PadCTS — pure-Java scroll anchor capture/restore for page re-renders (v1.2.7).
package dev.warage.padcts;

/**
 * Pure-Java scroll anchor (v1.2.7 state preservation).
 *
 * <p>The page is rebuilt from scratch on every render (status refresh, a status-row re-check,
 * rotation, dark-mode switch, language change). Restoring only a raw pixel offset jumps to the
 * wrong place when the layout width or the rows above change height (rotation changes the line
 * wrapping; a re-checked row changes its pill text). The anchor remembers the first child section
 * that is visible at the top of the viewport and how far into it the user had scrolled, then maps
 * that to the rebuilt page's pixel offset (clamped to the new scrollable range).
 */
public final class ScrollAnchor {
  private ScrollAnchor() {}

  /** Immutable viewport anchor: child index + pixel offset inside that child. */
  public static final class Anchor {
    public final int index;
    public final int offset;

    public Anchor(int index, int offset) {
      this.index = Math.max(0, index);
      this.offset = Math.max(0, offset);
    }

    @Override
    public boolean equals(Object o) {
      if (!(o instanceof Anchor)) return false;
      Anchor a = (Anchor) o;
      return a.index == index && a.offset == offset;
    }

    @Override
    public int hashCode() {
      return index * 31 + offset;
    }

    @Override
    public String toString() {
      return "Anchor(" + index + ", " + offset + ")";
    }
  }

  /**
   * Captures the anchor for {@code scrollY} from the page children's vertical bounds (tops and
   * bottoms relative to the page). The top visible child is the first one whose bottom is below
   * {@code scrollY}; returns null when there are no children. Scrolling past the last child is
   * anchored to that last child with the offset clamped to its top.
   */
  public static Anchor capture(int[] tops, int[] bottoms, int scrollY) {
    if (tops == null || bottoms == null || tops.length == 0 || tops.length != bottoms.length) {
      return null;
    }
    int y = Math.max(0, scrollY);
    for (int i = 0; i < tops.length; i++) {
      if (bottoms[i] > y) {
        return new Anchor(i, Math.max(0, y - tops[i]));
      }
    }
    int last = tops.length - 1;
    return new Anchor(last, Math.max(0, y - tops[last]));
  }

  /**
   * Maps an anchor to a pixel offset in the rebuilt page: {@code childTop + anchor.offset},
   * clamped to {@code [0, max(0, contentHeight - viewportHeight)]}.
   */
  public static int restore(Anchor anchor, int childTop, int contentHeight, int viewportHeight) {
    if (anchor == null) return 0;
    long y = (long) childTop + Math.max(0, anchor.offset);
    long max = Math.max(0L, (long) contentHeight - Math.max(0, viewportHeight));
    if (y < 0L) y = 0L;
    if (y > max) y = max;
    return (int) y;
  }
}
