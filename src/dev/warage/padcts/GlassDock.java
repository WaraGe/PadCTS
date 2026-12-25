package dev.warage.padcts;

import android.graphics.*;
import android.os.Build;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ScrollView;

/** Blur only the strip behind the controls. Never capture the dock itself. */
final class GlassDock {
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
        if (!hidden) dock.getChildAt(0).invalidate();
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
        dock.getChildAt(0).invalidate();
        dock.animate().translationY(hide ? dock.getHeight()+32*d : 0)
            .setDuration(hide ? 170 : 215)
            .setInterpolator(new android.view.animation.DecelerateInterpolator())
            .setUpdateListener(a -> dock.getChildAt(0).invalidate()).start();
      }
    });
    return dock;
  }

  private static final class Backdrop extends View {
    final ScrollView page;
    final float inset;
    final int[] src = new int[2], dst = new int[2];
    final Path mask = new Path();
    final RenderNode node = new RenderNode("Dock backdrop");
    Backdrop(ScrollView page, float inset) {
      super(page.getContext());
      this.page = page;
      this.inset = inset;
      float blur = 12 * getResources().getDisplayMetrics().density;
      node.setRenderEffect(RenderEffect.createBlurEffect(blur, blur, Shader.TileMode.CLAMP));
      setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
      mask.reset();
      // v1.2: match the Liquid Glass capsule's inner glass rect (inset 7dp, radius = glass height / 2).
      float r = Math.max(0f, (h - 2 * inset) / 2f);
      mask.addRoundRect(inset, inset, w-inset, h-inset, r, r, Path.Direction.CW);
      node.setPosition(0,0,w,h);
    }
    protected void onDraw(Canvas c) {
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
