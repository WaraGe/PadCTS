// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Native crystal liquid-glass floating bottom tab bar (PadCTS v2.0.2, pure Android Java).
 *
 * <p>v2.0.2 replaces the former Canvas-only capsule with GuardWire's {@link CrystalGlass}
 * renderer: on API 33+ the LiquidDroid-adapted AGSL lens ({@link AgslLens}) draws the rounded-box
 * refraction lip, specular return, focus ring and glow (no blur — content behind stays sharp);
 * API 28–32 and software canvases use the pure Canvas crystal fallback (translucent fill +
 * alpha-gradient specular rim + top lens sheen + bottom glint). The dock is a compact centred
 * falling capsule (default {@link TabBarMath#DOCK_WIDTH_DEFAULT_DP} 320 dp, 56 dp tall inside the
 * 64 dp view, 28 dp outer radius, 4 dp inner padding → 24 dp concentric selection pill).
 *
 * <p>Motion is critically damped ({@link Spring}, no overshoot — the bouncy under-damped
 * {@code springStep} snap is gone): the pill follows the finger and snaps to the nearest tab in
 * {@link Spring#SNAP_MS} 140 ms; pressing lifts the glass energy and pill scale to 1.07
 * (LiquidDroid 0.155 s lift) and releases in 0.225 s, feeding the AGSL touch highlight.
 *
 * <p>Interaction details kept from v1.2.5–v1.3.4: drag-to-select across tabs, magnify-on-grab
 * haptic, boundary {@code CLOCK_TICK} ticks (45 ms throttled), tap-inside-the-bar tap check,
 * multi-touch cancel, NaN/Infinite touch guards, and the dock transparency slider live preview
 * ({@link CrystalGlassDrawable#previewDockPercent}).
 */
public final class LiquidGlassTabBar extends FrameLayout {

  /** Selection changes (tap on a cell or a completed drag release). */
  public interface Listener {
    void onTabSelected(int index);
  }

  private final String[] tabs;
  private final LinearLayout row;
  private final CrystalGlassDrawable glass;
  private final Listener listener;
  private final float density;
  private final int count;
  /** v1.2.9 (PayCal v0.4.4 parity): platform touch slop for the tap-inside-the-bar check. */
  private final int touchSlop;
  /**
   * v1.2.9: set on ACTION_UP/CANCEL when a plain press ended outside the bar or past the touch
   * slop (or another finger lifted) — the cell's click listener fires right after, and
   * selectByTap() consumes this flag to ignore it.
   */
  private boolean suppressTap;
  private int currentIndex;

  // Drag state.
  private float downX;
  private float downY;
  private float pos;
  private float lastX;
  private long lastT;
  private float velocitySlotsPerMs;
  private boolean dragging;
  private boolean grabbed;
  /** v1.2.7: event time of the last drag boundary tick (throttle for CLOCK_TICK haptics). */
  private long lastBoundaryTickMs = -1L;
  /**
   * v1.3.3 (PadFont v1.3.1 wasDragging parity): true after the first MOVE of the current drag
   * was consumed. The MOVE that starts the drag follows the grab tick on ACTION_DOWN, so it must
   * not fire a second CLOCK_TICK in the same gesture start.
   */
  private boolean dragMoved;

  // Critically damped snap loop (v2.0.2: Spring, 140 ms, no overshoot).
  private float snapPos;
  private float snapFrom;
  private float snapVel;
  private int snapTarget;
  private long snapStartNs;
  private boolean snapping;
  private ValueAnimator grabAnim;
  private ValueAnimator energyAnim;
  private float grabFrom = 1f;

  private final Runnable snapFrame =
      new Runnable() {
        @Override
        public void run() {
          if (!snapping) return;
          long now = System.nanoTime();
          float elapsedMs = Math.max(0f, (now - snapStartNs) / 1_000_000f);
          float duration = Spring.SNAP_MS;
          float response = Spring.responseForMs(Spring.SNAP_MS);
          float p = Spring.value(snapFrom, snapTarget, response, elapsedMs / 1000f);
          if (!Float.isFinite(p)) p = snapTarget;
          snapPos = p;
          glass.setIndicatorPosition(snapPos);
          applyRipple(snapPos);
          if (elapsedMs >= duration || Math.abs(snapTarget - snapPos) < 0.002f) {
            finishSnap();
          } else {
            postOnAnimation(this);
          }
        }
      };

  public LiquidGlassTabBar(
      Context c,
      String[] tabs,
      int[] icons,
      String[] labels,
      int startIndex,
      int selectedIndex,
      boolean animateIndicator,
      Listener listener) {
    super(c);
    this.tabs = tabs;
    this.listener = listener;
    this.count = tabs.length;
    this.density = getResources().getDisplayMetrics().density;
    this.touchSlop = android.view.ViewConfiguration.get(c).getScaledTouchSlop();
    this.currentIndex = Math.max(0, Math.min(count - 1, selectedIndex));
    this.pos = currentIndex;

    // v2.0.2 crystal glass: the dock capsule + sliding pill are drawn by CrystalGlass (LiquidDroid
    // AGSL lens on API 33+, Canvas crystal fallback below) via the background drawable.
    int start = Math.max(0, Math.min(count - 1, startIndex));
    glass = CrystalGlassDrawable.capsule(c, start, count);
    glass.setIndicator(currentIndex, count, animateIndicator);
    setBackground(glass);
    setClipToPadding(false);
    setClipChildren(false);

    row = new LinearLayout(c);
    row.setOrientation(LinearLayout.HORIZONTAL);
    // 4 dp shadow inset + 4 dp concentric inner padding on every side → the 48 dp tall pill and
    // the 48 dp tall tab cells line up exactly inside the 56 dp capsule glass.
    int pad = Views.dp(c, 8);
    row.setPadding(pad, pad, pad, pad);
    addView(row, new LayoutParams(-1, -1));

    for (int i = 0; i < count; i++) {
      final int index = i;
      final boolean selected = i == currentIndex;
      final String label = labels[i];
      LinearLayout cell = new LinearLayout(c);
      cell.setOrientation(LinearLayout.VERTICAL);
      cell.setGravity(Gravity.CENTER);
      cell.setClickable(true);
      cell.setFocusable(true);
      cell.setContentDescription(
          Lang.f(selected ? "a11y_tab_selected" : "a11y_tab_unselected", label));
      cell.setForeground(
          new RippleDrawable(
              ColorStateList.valueOf(c.getColor(R.color.op_outline)),
              null,
              Views.rounded(c, 0xffffffff, LiquidGlassDrawable.INNER_PILL_RADIUS_DP)));
      cell.setOnClickListener(v -> selectByTap(index));
      int selectedColor = LiquidGlassDrawable.selectedTabTextColor(ThemePreference.dark(c));
      int tabColor = selected ? selectedColor : c.getColor(R.color.op_text_muted);
      ImageView icon = new ImageView(c);
      icon.setImageResource(icons[i]);
      icon.setImageTintList(ColorStateList.valueOf(tabColor));
      icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
      cell.addView(icon, new LinearLayout.LayoutParams(Views.dp(c, 22), Views.dp(c, 22)));
      TextView text = new TextView(c);
      text.setText(label);
      text.setTextSize(11);
      text.setTypeface(Views.medium());
      text.setSingleLine(true);
      text.setEllipsize(TextUtils.TruncateAt.END);
      text.setGravity(Gravity.CENTER);
      text.setTextColor(tabColor);
      LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-2, -2);
      tp.setMargins(0, Views.dp(c, 2), 0, 0);
      cell.addView(text, tp);
      row.addView(cell, new LinearLayout.LayoutParams(0, -1, 1f));
    }
  }

  @Override
  public boolean onInterceptTouchEvent(MotionEvent ev) {
    switch (ev.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        downX = ev.getX();
        downY = ev.getY();
        lastX = downX;
        lastT = ev.getEventTime();
        velocitySlotsPerMs = 0f;
        dragging = false;
        dragMoved = false;
        suppressTap = false;
        snapping = false;
        lastBoundaryTickMs = -1L;
        removeCallbacks(snapFrame);
        // v1.3.3: a non-finite touch sample never starts a grab, haptic or drag.
        if (Float.isFinite(downX) && Float.isFinite(downY)) beginGrab();
        return false; // let the cell receive DOWN so a plain tap still clicks it
      case MotionEvent.ACTION_MOVE:
        if (!dragging
            && TabBarMotion.dragged(downX, ev.getX(), density)
            && Math.abs(ev.getX() - downX) >= Math.abs(ev.getY() - downY)) {
          dragging = true;
          dragMoved = false;
          if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
          lastX = ev.getX();
          lastT = ev.getEventTime();
          return true; // intercept the rest of the gesture for drag-to-select
        }
        return false;
      case MotionEvent.ACTION_UP:
      case MotionEvent.ACTION_CANCEL:
        // A plain tap: the child cell's click listener fires; just release the grab scale.
        // v1.2.9 (PayCal v0.4.4 isTapWithin parity): a press released outside the bar or moved
        // past the touch slop without becoming a horizontal drag is not a tap — suppress the
        // cell click that the child is about to perform for this UP.
        if (!dragging) {
          suppressTap =
              ev.getActionMasked() != MotionEvent.ACTION_UP
                  || !TabBarMotion.isTapWithin(
                      downX, downY, ev.getX(), ev.getY(), getWidth(), getHeight(), touchSlop);
          endGrab();
        }
        return false;
      case MotionEvent.ACTION_POINTER_UP:
        // v1.2.9 (PayCal v0.4.4 parity): a second finger lifting must not turn the remaining
        // finger into a tap on a cell.
        if (!dragging) {
          suppressTap = true;
          endGrab();
        }
        return false;
      default:
        return false;
    }
  }

  @Override
  public boolean onTouchEvent(MotionEvent ev) {
    switch (ev.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        return true;
      case MotionEvent.ACTION_MOVE:
        if (!dragging) return true;
        track(ev);
        return true;
      case MotionEvent.ACTION_UP:
      case MotionEvent.ACTION_CANCEL:
        if (dragging) {
          dragging = false;
          track(ev);
          if (ev.getActionMasked() == MotionEvent.ACTION_CANCEL) velocitySlotsPerMs = 0f;
          int target = TabBarMotion.snapTarget(pos, velocitySlotsPerMs, count);
          startSnap(target);
        } else {
          endGrab();
        }
        return true;
      case MotionEvent.ACTION_POINTER_UP:
        // v1.2.9 (PayCal v0.4.4 parity): another finger lifting during a drag cancels the drag
        // and snaps back to the current tab instead of jumping to the remaining pointer's x.
        if (dragging) {
          dragging = false;
          velocitySlotsPerMs = 0f;
          startSnap(currentIndex);
        }
        return true;
      default:
        return super.onTouchEvent(ev);
    }
  }

  /** Converts a touch x to a continuous slot position and updates the pill + ripple. */
  private void track(MotionEvent ev) {
    float x = ev.getX();
    if (Float.isNaN(x)) return; // v1.2.9: a NaN touch coordinate never moves the pill
    if (Float.isInfinite(x)) return; // v1.3.3: an infinite coordinate never moves it either
    float innerX = x - Views.dp(getContext(), 8);
    float innerW = Math.max(1f, getWidth() - Views.dp(getContext(), 16));
    float next = TabBarMotion.positionAt(innerX, innerW, count);
    if (!Float.isFinite(next)) return;
    long now = ev.getEventTime();
    long dt = now - lastT;
    if (dt > 0) {
      float v = (next - pos) / (float) dt;
      velocitySlotsPerMs = velocitySlotsPerMs * 0.4f + v * 0.6f;
      if (!Float.isFinite(velocitySlotsPerMs)) velocitySlotsPerMs = 0f;
    }
    lastX = x;
    lastT = now;
    glass.setPointer(x, ev.getY());
    // v1.3.3 (PadFont v1.3.1 wasDragging parity): the MOVE that starts the drag follows the
    // grab CLOCK_TICK on DOWN, so it never adds a second boundary tick in the same start.
    boolean wasDragging = dragMoved;
    dragMoved = true;
    // v1.2.7: a light boundary tick haptic when the dragged pill passes into the next tab slot.
    // v1.3.4 (SmoothOS v0.4.3 cross-patch): the 45 ms throttle is TabBarMotion.boundaryHapticDue,
    // which rejects a backwards event clock before subtracting so the difference cannot overflow.
    int crossed = TabBarMotion.crossedBoundary(pos, next);
    if (wasDragging
        && crossed >= 0
        && TabBarMotion.boundaryHapticDue(lastBoundaryTickMs, now)) {
      performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
      lastBoundaryTickMs = now;
    }
    pos = next;
    glass.setIndicatorPosition(pos);
    applyRipple(pos);
  }

  private void selectByTap(int index) {
    endGrab();
    // v1.2.9: the press ended outside the bar / past the touch slop / with another finger up.
    if (suppressTap) {
      suppressTap = false;
      return;
    }
    if (index == currentIndex) return;
    performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
    if (listener != null) listener.onTabSelected(index);
  }

  /**
   * Magnify on grab: the pill and the tab under it grow to 1.07 (lens) with a haptic tick and the
   * glass press energy rises (LiquidDroid 0.155 s lift), feeding the AGSL touch highlight.
   */
  private void beginGrab() {
    if (grabbed) return;
    grabbed = true;
    glass.setPointer(downX, downY);
    performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
    animateGrabScale(TabBarMotion.GRAB_SCALE, Spring.PRESS_MS);
    animateEnergy(1f, Spring.PRESS_MS);
    applyRipple(pos);
  }

  private void endGrab() {
    if (!grabbed) return;
    grabbed = false;
    animateGrabScale(TabBarMotion.REST_SCALE, Spring.RELEASE_MS);
    animateEnergy(0f, Spring.RELEASE_MS);
    resetCellScales();
  }

  /** v2.0.2: critically damped scale lift (Spring, no overshoot) instead of a decelerate curve. */
  private void animateGrabScale(float target, long duration) {
    if (grabAnim != null) grabAnim.cancel();
    grabFrom = glass.indicatorScale();
    if (Math.abs(grabFrom - target) < 0.0005f) {
      glass.setIndicatorScale(target);
      return;
    }
    if (duration <= 0L) {
      glass.setIndicatorScale(target);
      return;
    }
    final float from = grabFrom;
    final float response = Spring.responseForMs(duration);
    grabAnim = ValueAnimator.ofFloat(0f, 1f);
    grabAnim.setDuration(duration);
    grabAnim.setInterpolator(new LinearInterpolator());
    grabAnim.addUpdateListener(
        a -> {
          float elapsedMs = ((Float) a.getAnimatedValue()) * duration;
          glass.setIndicatorScale(Spring.value(from, target, response, elapsedMs / 1000f));
        });
    grabAnim.start();
  }

  /** v2.0.2: press-lift spring energy 0..1 for the AGSL touch highlight. */
  private void animateEnergy(float target, long duration) {
    if (energyAnim != null) energyAnim.cancel();
    final float from = glass.energy();
    if (Math.abs(from - target) < 0.0005f) {
      glass.setEnergy(target);
      return;
    }
    if (duration <= 0L) {
      glass.setEnergy(target);
      return;
    }
    final float response = Spring.responseForMs(duration);
    energyAnim = ValueAnimator.ofFloat(0f, 1f);
    energyAnim.setDuration(duration);
    energyAnim.setInterpolator(new LinearInterpolator());
    energyAnim.addUpdateListener(
        a -> {
          float elapsedMs = ((Float) a.getAnimatedValue()) * duration;
          glass.setEnergy(Spring.value(from, target, response, elapsedMs / 1000f));
        });
    energyAnim.start();
  }

  /** Ripple/flex: tabs near the passing pill scale toward 1.07, far tabs stay at rest. */
  private void applyRipple(float indicatorPos) {
    if (!grabbed) {
      resetCellScales();
      return;
    }
    for (int i = 0; i < row.getChildCount(); i++) {
      float s = TabBarMotion.rippleScale(indicatorPos, i);
      View cell = row.getChildAt(i);
      cell.setScaleX(s);
      cell.setScaleY(s);
    }
  }

  private void resetCellScales() {
    for (int i = 0; i < row.getChildCount(); i++) {
      View cell = row.getChildAt(i);
      cell.setScaleX(1f);
      cell.setScaleY(1f);
    }
  }

  /** Starts the critically damped snap (Spring, 140 ms) to the destination tab. */
  private void startSnap(int target) {
    if (grabAnim != null) grabAnim.cancel();
    snapping = true;
    snapTarget = Math.max(0, Math.min(count - 1, target));
    snapPos = pos;
    snapFrom = pos;
    // Fling velocity (slots per second) is kept on the field for diagnostics; the critically
    // damped curve itself never overshoots and always settles on the chosen tab.
    snapVel = Math.max(-4f, Math.min(4f, velocitySlotsPerMs * 1000f));
    snapStartNs = System.nanoTime();
    removeCallbacks(snapFrame);
    postOnAnimation(snapFrame);
  }

  private void finishSnap() {
    snapping = false;
    pos = snapTarget;
    glass.setIndicatorPosition(snapTarget);
    endGrab();
    if (snapTarget != currentIndex) {
      currentIndex = snapTarget;
      performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
      if (listener != null) listener.onTabSelected(snapTarget);
    } else {
      glass.setIndicator(snapTarget, count, false);
    }
  }

  @Override
  protected void onDetachedFromWindow() {
    super.onDetachedFromWindow();
    snapping = false;
    removeCallbacks(snapFrame);
    if (grabAnim != null) {
      grabAnim.cancel();
      grabAnim = null;
    }
    if (energyAnim != null) {
      energyAnim.cancel();
      energyAnim = null;
    }
  }

  /** Tab ids in order (for accessibility / tests). */
  public String[] tabIds() {
    return tabs;
  }

  /** Current pill index. */
  public int currentIndex() {
    return currentIndex;
  }

  /** Current continuous pill position. */
  public float currentPosition() {
    return pos;
  }

  /** True while the pill is grabbed/pressed (magnify-on-grab active). */
  public boolean isGrabbed() {
    return grabbed;
  }
}
