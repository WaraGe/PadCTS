// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts;

import android.view.View;
import android.widget.FrameLayout;
import android.widget.ScrollView;

/**
 * Floating dock host for the capsule tab bar.
 *
 * <p>v1.2.1–v1.2.4 captured the page behind the dock into a RenderNode and applied a 12 dp
 * {@code RenderEffect} blur. v1.2.5 steering (iPhone UIGlassEffect feedback: "블러 빼고 선명한
 * 반투명 유리") removed that backdrop blur completely:
 * <ul>
 *   <li>no RenderEffect / RenderNode snapshot — content behind the dock stays sharp and readable
 *       through the clear translucent capsule;</li>
 *   <li>the capsule's glass look comes from {@link LiquidGlassDrawable} alone: low-alpha pure
 *       white/black fill, 1 dp hairline, white specular rim + top lens highlight (tab bar only)
 *       and the two shadows drawn outside the glass;</li>
 *   <li>the auto-hide travel on scroll (hide when scrolling down, come back on scroll up) is
 *       unchanged.</li>
 * </ul>
 */
final class GlassDock {

  /**
   * Wraps the page and the floating tab bar in a full-size FrameLayout host. {@code insetDp} is
   * kept for the caller's layout contract (4 dp shadow inset circle); no backdrop view is added.
   */
  static View wrap(ScrollView page, View bar, int insetDp) {
    FrameLayout dock = new FrameLayout(page.getContext());
    float d = page.getResources().getDisplayMetrics().density;
    dock.addView(bar, -1, -1);
    page.setOnScrollChangeListener(new DockScroll(dock, d));
    return dock;
  }

  /**
   * Live preview hook while dragging the dock transparency slider. The capsule itself reads the
   * new percent through {@link LiquidGlassDrawable#previewDockTransparency(int)}; there is no
   * backdrop layer left to update, so this is intentionally a no-op (keep the call site for API
   * stability).
   */
  static void previewTransparency(int percent) {
    // No backdrop blur / snapshot to refresh (v1.2.5 steering: blur removed).
  }

  /**
   * Scroll listener for the floating dock: runs the auto-hide travel logic only (no backdrop
   * dirty tracking any more — the backdrop blur was removed in v1.2.5).
   */
  private static final class DockScroll implements View.OnScrollChangeListener {
    final FrameLayout dock;
    final float d;
    int travel;
    boolean hidden;

    DockScroll(FrameLayout dock, float d) {
      this.dock = dock;
      this.d = d;
    }

    @Override
    public void onScrollChange(View v, int x, int y, int oldX, int oldY) {
      int delta = y - oldY;
      if (Integer.signum(delta) != Integer.signum(travel)) travel = 0;
      travel += delta;
      boolean accessible = v.getContext().getSystemService(
          android.view.accessibility.AccessibilityManager.class).isTouchExplorationEnabled();
      boolean hide = !accessible && y > 24*d && v.canScrollVertically(1)
          && (hidden ? travel > -6*d : travel > 14*d);
      if (hide == hidden || dock.getHeight() == 0) return;
      hidden = hide;
      travel = 0;
      dock.animate().translationY(hide ? dock.getHeight()+32*d : 0)
          .setDuration(hide ? 170 : 215)
          .setInterpolator(new android.view.animation.DecelerateInterpolator())
          .start();
    }
  }
}
