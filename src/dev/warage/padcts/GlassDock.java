package dev.warage.padcts;

import android.graphics.*;
import android.os.Build;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ScrollView;
import java.lang.ref.WeakReference;
import java.util.ArrayList;

/**
 * Blur only the strip behind the dock. Never capture the dock itself.
 *
 * <p>v1.2.1: the backdrop blur belongs to the dock transparency channel only. Its strength follows
 * {@link GlassOpacity#backdropAlpha(int)} — 12 dp at 0 % down to 0 at 100 %, where the blur layer
 * is skipped entirely so scrolled cards and text behind the dock stay sharp and unclouded.
 */
final class GlassDock {
  private static final ArrayList<WeakReference<Backdrop>> LIVE = new ArrayList<>();

  static View wrap(ScrollView page, View bar, int insetDp) {
    FrameLayout dock = new FrameLayout(page.getContext());
    float d = page.getResources().getDisplayMetrics().density;
    if (Build.VERSION.SDK_INT >= 31) {
      dock.addView(new Backdrop(page, d * insetDp), -1, -1);
    }
    dock.addView(bar, -1, -1);
    page.setOnScrollChangeListener(new View.OnScrollChangeListener() {
      int travel;
      boolean hidden;
      public void onScrollChange(View v, int x, int y, int oldX, int oldY) {
        if (!hidden) invalidateBackdrop(dock);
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
        invalidateBackdrop(dock);
        dock.animate().translationY(hide ? dock.getHeight()+32*d : 0)
            .setDuration(hide ? 170 : 215)
            .setInterpolator(new android.view.animation.DecelerateInterpolator())
            .setUpdateListener(a -> invalidateBackdrop(dock)).start();
      }
    });
    return dock;
  }

  /**
   * Child 0 is the backdrop only on API 31+ (below that the dock has just the bar). Invalidate
   * only that backdrop child when it exists so the scroll/animation path stays allocation free.
   */
  private static void invalidateBackdrop(FrameLayout dock) {
    if (dock.getChildCount() >= 2) dock.getChildAt(0).invalidate();
  }

  /** Live preview while dragging the dock transparency slider; card surfaces are untouched. */
  static void previewTransparency(int percent) {
    pruneLive();
    for (int i = 0; i < LIVE.size(); i++) {
      Backdrop b = LIVE.get(i).get();
      if (b != null) b.setDockPercent(percent);
    }
  }

  private static void pruneLive() {
    for (int i = LIVE.size() - 1; i >= 0; i--) {
      if (LIVE.get(i).get() == null) LIVE.remove(i);
    }
  }

  private static final class Backdrop extends View {
    final ScrollView page;
    final float inset;
    final float density;
    final int[] src = new int[2], dst = new int[2];
    final Path mask = new Path();
    final RenderNode node = new RenderNode("Dock backdrop");
    int dockPercent;

    Backdrop(ScrollView page, float inset) {
      super(page.getContext());
      this.page = page;
      this.inset = inset;
      this.density = getResources().getDisplayMetrics().density;
      this.dockPercent = LiquidGlassDrawable.currentDockPercent(page.getContext());
      applyBlur();
      setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
      LIVE.add(new WeakReference<>(this));
      if (LIVE.size() > 24) pruneLive();
    }

    /** Applies the dock transparency to the blur strength: 12 dp at 0 %, none at 100 %. */
    private void applyBlur() {
      float factor = GlassOpacity.backdropAlpha(dockPercent);
      float blur = 12f * density * factor;
      if (factor <= 0.001f || blur < 0.5f) {
        node.setRenderEffect(null);
      } else {
        node.setRenderEffect(RenderEffect.createBlurEffect(blur, blur, Shader.TileMode.CLAMP));
      }
    }

    void setDockPercent(int percent) {
      int p = GlassOpacity.clamp(percent);
      if (p == dockPercent) return;
      dockPercent = p;
      applyBlur();
      invalidate();
    }

    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
      mask.reset();
      // v1.2: match the Liquid Glass capsule's inner glass rect (inset 7dp, radius = glass height / 2).
      float r = Math.max(0f, (h - 2 * inset) / 2f);
      mask.addRoundRect(inset, inset, w-inset, h-inset, r, r, Path.Direction.CW);
      node.setPosition(0,0,w,h);
    }
    protected void onDraw(Canvas c) {
      // 100 % dock transparency = truly clear glass: no blur, no snapshot at all.
      if (dockPercent >= GlassOpacity.MAX) return;
      if (!c.isHardwareAccelerated() || !page.isLaidOut()) return;
      page.getLocationInWindow(src);
      getLocationInWindow(dst);
      Canvas layer = node.beginRecording();
      try {
        layer.translate(src[0]-dst[0], src[1]-dst[1]-page.getScrollY());
        page.draw(layer);
      } finally {
        node.endRecording();
      }
      c.save();
      c.clipPath(mask);
      c.drawRenderNode(node);
      c.restore();
    }
  }
}
