// SPDX-License-Identifier: GPL-3.0-only
// Adapted from wolfdate25/ember's core Views.java design system (GPL-3.0-only).
// See THIRD_PARTY_NOTICES.md.
package dev.warage.padcts;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.CompoundButton;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

/**
 * Shared design system (same visual language as Ember): theme-aware colors from
 * res/values[-night]/colors.xml, a small type scale, and the components every card is built from.
 */
final class Views {
  private Views() {}

  /** Type scale, in sp. v1.2.6: HERO 34sp (32–36 range) status headline; DISPLAY 26sp page title. */
  static final int DISPLAY = 26, TITLE = 20, HEADING = 17, BODY = 15, CAPTION = 13, LABEL = 12;
  static final int HERO_SP = Math.round(UiTokens.HERO_SP);

  /**
   * Spacing scale (v1.2.5, @leem0gi "여백 5대 공식"): spacing uses only 8 / 16 / 24 dp —
   * {@link #SPACE_TIGHT_DP} inside one group (label + value, title + description), 16 dp for a
   * block, {@link #SPACE_SECTION_DP} between different groups/sections. 4 dp is kept only for
   * micro padding inside capsules/chips, grid gutters and hairlines.
   */
  static final int SPACE_TIGHT_DP = 8;
  static final int SPACE_BLOCK_DP = 16;
  static final int SPACE_SECTION_DP = 24;
  /** Minimum touch target for every button/cell (Material accessibility). */
  static final int TOUCH_MIN_DP = 48;
  static final int GRID_DP = 4;

  private static final int READABLE_WIDTH = 960;

  /** Floating Liquid Glass capsule tab bar metrics (v1.2.5: mirrors TabBarMotion). */
  static final int NAV_BAR_HEIGHT_DP = TabBarMotion.BAR_HEIGHT_DP;
  static final int NAV_BAR_MARGIN_DP = TabBarMotion.BAR_MARGIN_DP;
  /** Outer capsule radius 28 dp − inner padding 4 dp = concentric 24 dp selection pill. */
  static final int NAV_OUTER_RADIUS_DP = TabBarMotion.OUTER_RADIUS_DP;
  static final int NAV_INNER_PADDING_DP = TabBarMotion.INNER_PADDING_DP;
  static final int NAV_INNER_RADIUS_DP = TabBarMotion.INNER_RADIUS_DP;
  /**
   * Bottom padding of every tab page so content scrolls clear of the floating capsule bar with
   * generous breathing room under the footer (64 bar + 16 margin = 80 dp dock + 56 dp gap = 136 dp).
   */
  static final int PAGE_BOTTOM_DP = 136;

  enum Tone {
    INFO,
    WARNING,
    DANGER,
    SUCCESS
  }

  static int dp(Context c, int n) {
    return Math.round(c.getResources().getDisplayMetrics().density * n);
  }

  static int color(Context c, int res) {
    return c.getColor(res);
  }

  static Typeface medium() {
    return Typeface.create("sans-serif-medium", Typeface.NORMAL);
  }

  static boolean wide(Context c) {
    return c.getResources().getConfiguration().screenWidthDp >= 600;
  }

  static GradientDrawable rounded(Context c, int fill, int radiusDp) {
    GradientDrawable d = new GradientDrawable();
    d.setColor(fill);
    d.setCornerRadius(dp(c, radiusDp));
    return d;
  }

  // ---- Layout ----

  /**
   * v1.2.8: host container whose width is capped at {@link #READABLE_WIDTH} dp (960) so the top
   * bar lines up with the centred page on wide/landscape tablets (before, the page was clamped
   * and centred while the top bar stayed at the far left edge).
   */
  static LinearLayout clamped(Context c) {
    return new Clamped(c, dp(c, READABLE_WIDTH));
  }

  /** A page body whose width is capped for readable line lengths on large screens. */
  static LinearLayout page(Context c) {
    LinearLayout l = clamped(c);
    l.setOrientation(LinearLayout.VERTICAL);
    // Left alignment axis (v1.2.5): 16 dp narrow / 24 dp wide — the same axis top bar and cards use.
    int side = wide(c) ? SPACE_SECTION_DP : SPACE_BLOCK_DP;
    // v1.0.0: reserve the height of the floating Liquid Glass capsule navigation bar.
    l.setPadding(dp(c, side), dp(c, SPACE_TIGHT_DP), dp(c, side), dp(c, PAGE_BOTTOM_DP));
    return l;
  }

  static ScrollView scroll(LinearLayout l) {
    PageScrollView s = new PageScrollView(l.getContext());
    s.setFillViewport(true);
    s.setClipToPadding(false);
    s.setVerticalScrollBarEnabled(false);
    s.addView(l, new android.widget.FrameLayout.LayoutParams(-1, -2, Gravity.CENTER_HORIZONTAL));
    return s;
  }

  /**
   * ScrollView that notifies when its own display list is drawn/re-recorded (v1.2.2). The dock
   * backdrop ({@link GlassDock}) uses this dirty signal so it only re-snapshots and blurs the page
   * when the content behind the dock actually changed — never while the screen sits idle, and
   * never because the backdrop itself invalidated (the hook is on the page, not the dock).
   */
  static final class PageScrollView extends ScrollView {
    private Runnable onContentDraw;

    PageScrollView(Context c) {
      super(c);
    }

    void setOnContentDraw(Runnable r) {
      onContentDraw = r;
    }

    @Override
    public void draw(Canvas canvas) {
      super.draw(canvas);
      Runnable r = onContentDraw;
      if (r != null) r.run();
    }
  }

  /** Buttons side by side on wide screens, stacked on phones (16 dp above the group). */
  static LinearLayout actions(LinearLayout parent) {
    Context c = parent.getContext();
    LinearLayout row = new LinearLayout(c);
    row.setOrientation(wide(c) ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.setMargins(0, dp(c, SPACE_BLOCK_DP), 0, 0);
    parent.addView(row, p);
    return row;
  }

  /**
   * Always-vertical button column (v1.1.8): for a dialog whose buttons carry long labels in every
   * language (the signature-mismatch dialog's "open app settings" button is 134–346 dp at 15 sp),
   * so they never wrap inside a half-width cell even on full width.
   */
  static LinearLayout buttonColumn(LinearLayout parent) {
    Context c = parent.getContext();
    LinearLayout column = new LinearLayout(c);
    column.setOrientation(LinearLayout.VERTICAL);
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.setMargins(0, dp(c, SPACE_BLOCK_DP), 0, 0);
    parent.addView(column, p);
    return column;
  }

  /** 1 dp thin horizontal divider row between accordion rows (Nothing OS · Apple Settings). */
  static void rowDivider(LinearLayout parent) {
    Context c = parent.getContext();
    View line = new View(c);
    line.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    line.setBackgroundColor(color(c, R.color.op_outline));
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, Math.max(1, dp(c, 1)));
    p.setMargins(0, 0, 0, 0);
    parent.addView(line, p);
  }

  /**
   * v1.2.6 status hero on the pure #FFFFFF/#000000 background: one 34 sp bold headline
   * (32–36 sp range, −0.02em) + optional refresh button (48 × 48 dp) and a 1–2 line summary.
   * v1.2.7: auto-sizes between {@link HeroFit#minEffectiveSp(float)} and
   * {@link HeroFit#maxEffectiveSp(float)} so a large system font (1.3–2.0×) or a narrow window
   * never clips or over-wraps the headline beyond two lines.
   */
  static TextView hero(LinearLayout page, String headline, String summary, Runnable refresh) {
    Context c = page.getContext();
    LinearLayout block = new LinearLayout(c);
    block.setOrientation(LinearLayout.VERTICAL);
    LinearLayout top = new LinearLayout(c);
    top.setGravity(Gravity.CENTER_VERTICAL);
    TextView h = new TextView(c);
    h.setText(headline);
    float fontScale = c.getResources().getConfiguration().fontScale;
    h.setTextSize(TypedValue.COMPLEX_UNIT_SP, UiTokens.HERO_SP);
    // v1.2.7: 34 sp capped at 1.3× font growth (44.2 sp) and auto-shrunk to 28 sp to fit 2 lines.
    int heroMinSp = HeroFit.minTextSizeSp(fontScale);
    int heroMaxSp = HeroFit.maxTextSizeSp(fontScale);
    if (heroMaxSp > heroMinSp) {
      h.setAutoSizeTextTypeUniformWithConfiguration(
          heroMinSp, heroMaxSp, 1, TypedValue.COMPLEX_UNIT_SP);
    } else {
      h.setTextSize(TypedValue.COMPLEX_UNIT_SP, heroMaxSp);
    }
    h.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
    h.setLetterSpacing(UiTokens.HERO_LETTER_SPACING);
    h.setTextColor(color(c, R.color.op_text));
    h.setSingleLine(false);
    h.setMaxLines(2);
    h.setEllipsize(TextUtils.TruncateAt.END);
    h.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
    top.addView(h, new LinearLayout.LayoutParams(0, -2, 1f));
    if (refresh != null) {
      LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(dp(c, 48), dp(c, 48));
      rp.setMargins(dp(c, SPACE_TIGHT_DP), 0, 0, 0);
      top.addView(iconButton(c, R.drawable.op_ic_refresh, Lang.t("a11y_refresh"), refresh), rp);
    }
    block.addView(top, new LinearLayout.LayoutParams(-1, -2));
    if (summary != null && !summary.isEmpty()) {
      TextView sum = new TextView(c);
      sum.setText(summary);
      sum.setTextSize(BODY);
      sum.setTextColor(color(c, R.color.op_text_secondary));
      sum.setLineSpacing(0, 1.18f);
      sum.setSingleLine(false);
      sum.setMaxLines(2);
      sum.setEllipsize(TextUtils.TruncateAt.END);
      LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
      sp.setMargins(0, dp(c, SPACE_TIGHT_DP), 0, 0);
      block.addView(sum, sp);
    }
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.setMargins(0, dp(c, SPACE_TIGHT_DP), 0, dp(c, SPACE_BLOCK_DP));
    page.addView(block, p);
    return h;
  }

  /** v1.2.6 single-color capsule CTA (56 dp tall, radius 28, full width) — one core action. */
  static Button ctaButton(LinearLayout parent, String title, Runnable action) {
    Context c = parent.getContext();
    Button b = new Button(c);
    b.setText(title);
    b.setAllCaps(false);
    b.setTextSize(BODY + 1);
    b.setTypeface(medium());
    b.setTextColor(color(c, R.color.op_on_primary));
    b.setStateListAnimator(null);
    b.setBackgroundTintList(null);
    int radius = UiTokens.CTA_RADIUS_DP;
    b.setBackground(
        new RippleDrawable(
            ColorStateList.valueOf((color(c, R.color.op_on_primary) & 0x00ffffff) | 0x33000000),
            rounded(c, color(c, R.color.op_primary), radius),
            rounded(c, 0xffffffff, UiTokens.concentric(radius, 4))));
    b.setMinHeight(dp(c, UiTokens.CTA_HEIGHT_DP));
    b.setMinimumHeight(dp(c, UiTokens.CTA_HEIGHT_DP));
    b.setPadding(dp(c, SPACE_BLOCK_DP), dp(c, 12), dp(c, SPACE_BLOCK_DP), dp(c, 12));
    b.setSingleLine(true);
    b.setEllipsize(TextUtils.TruncateAt.END);
    b.setGravity(Gravity.CENTER);
    b.setOnClickListener(v -> action.run());
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.setMargins(0, 0, 0, dp(c, SPACE_TIGHT_DP));
    parent.addView(b, p);
    return b;
  }

  static void divider(LinearLayout parent) {
    Context c = parent.getContext();
    View line = new View(c);
    line.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    line.setBackgroundColor(color(c, R.color.op_outline));
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, Math.max(1, dp(c, 1)));
    p.setMargins(0, dp(c, SPACE_SECTION_DP), 0, dp(c, SPACE_BLOCK_DP));
    parent.addView(line, p);
  }

  // ---- Text ----

  private static TextView styled(
      LinearLayout parent, String value, int size, int colorRes, boolean emphasis) {
    Context c = parent.getContext();
    TextView t = new TextView(c);
    t.setText(value);
    t.setTextSize(size);
    t.setTextColor(color(c, colorRes));
    if (emphasis) t.setTypeface(medium());
    t.setLineSpacing(0, 1.18f);
    parent.addView(t);
    return t;
  }

  static TextView title(LinearLayout parent, String value) {
    TextView t = styled(parent, value, TITLE, R.color.op_text, true);
    t.setPadding(0, 0, 0, dp(parent.getContext(), SPACE_TIGHT_DP));
    return t;
  }

  static TextView heading(LinearLayout parent, String value) {
    TextView t = styled(parent, value, HEADING, R.color.op_text, true);
    t.setPadding(0, 0, 0, dp(parent.getContext(), SPACE_TIGHT_DP));
    return t;
  }

  static TextView body(LinearLayout parent, String value) {
    TextView t = styled(parent, value, BODY, R.color.op_text_secondary, false);
    t.setPadding(0, 0, 0, dp(parent.getContext(), SPACE_TIGHT_DP));
    return t;
  }

  static TextView caption(LinearLayout parent, String value) {
    TextView t = styled(parent, value, CAPTION, R.color.op_text_muted, false);
    t.setPadding(0, 0, 0, dp(parent.getContext(), SPACE_TIGHT_DP / 2));
    return t;
  }

  /**
   * v1.3.7: visually emphasizes the LAST line of a multi-line text view (the status re-check line
   * appended to the comparison summary) with the warning tone and a bold weight. Only the part
   * after the last newline is styled; a single-line value or null text leaves the view as is.
   */
  static void emphasizeLastLine(TextView view, String text, int colorRes) {
    if (view == null || text == null) return;
    int idx = text.lastIndexOf('\n');
    if (idx < 0 || idx + 1 >= text.length()) return;
    SpannableString sp = new SpannableString(text);
    sp.setSpan(
        new ForegroundColorSpan(color(view.getContext(), colorRes)),
        idx + 1,
        text.length(),
        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    sp.setSpan(
        new StyleSpan(Typeface.BOLD), idx + 1, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    view.setText(sp);
  }

  /**
   * v1.3.6: a full-width tappable row for the expandable compact history items. At least 48 dp
   * tall, focusable and clickable with a ripple, wraps up to 4 lines at large fonts, and carries
   * a decorative chevron (rotated when expanded) hidden from TalkBack. The caller sets the
   * expanded/collapsed content description.
   */
  static LinearLayout tapRow(LinearLayout parent, String value, boolean expanded, Runnable action) {
    Context c = parent.getContext();
    LinearLayout row = new LinearLayout(c);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setMinimumHeight(dp(c, TOUCH_MIN_DP));
    row.setClickable(true);
    row.setFocusable(true);
    row.setBackground(
        new RippleDrawable(
            ColorStateList.valueOf(color(c, R.color.op_outline)),
            null,
            rounded(c, 0xffffffff, 12)));
    TextView label = new TextView(c);
    label.setText(value);
    label.setTextSize(CAPTION);
    label.setTextColor(color(c, R.color.op_text_secondary));
    label.setLineSpacing(0, 1.18f);
    label.setSingleLine(false);
    label.setMaxLines(4);
    label.setEllipsize(TextUtils.TruncateAt.END);
    row.addView(label, new LinearLayout.LayoutParams(0, -2, 1f));
    ImageView chevron = icon(c, R.drawable.op_ic_expand_more, color(c, R.color.op_text_muted), 24);
    chevron.setRotation(expanded ? 180f : 0f);
    chevron.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(dp(c, 24), dp(c, 24));
    cp.setMargins(dp(c, SPACE_TIGHT_DP), 0, 0, 0);
    row.addView(chevron, cp);
    row.setOnClickListener(v -> action.run());
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.setMargins(0, dp(c, SPACE_TIGHT_DP), 0, 0);
    parent.addView(row, p);
    return row;
  }

  /**
   * v1.3.11: a full-width tappable caption row for a failed update-check history line — opens
   * the failure-detail dialog. 48 dp minimum touch target, focusable and clickable with a ripple,
   * wraps up to 4 lines at large fonts, no decorative icon. TalkBack reads {@code contentDesc}
   * (the visible line plus "tap to see the error reason"), set by the caller.
   */
  static LinearLayout detailRow(
      LinearLayout parent, String value, String contentDesc, Runnable action) {
    return detailRow(parent, value, contentDesc, action, null);
  }

  /**
   * v1.3.16 (SmoothOS v0.5.4 parity): the same 48 dp detail row with an optional long-press
   * action — a failed download row long-pressed copies its masked detail (TalkBack exposes the
   * long click as a standard action).
   */
  static LinearLayout detailRow(
      LinearLayout parent,
      String value,
      String contentDesc,
      Runnable action,
      Runnable longPressAction) {
    Context c = parent.getContext();
    LinearLayout row = new LinearLayout(c);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setMinimumHeight(dp(c, TOUCH_MIN_DP));
    row.setClickable(true);
    row.setFocusable(true);
    row.setBackground(
        new RippleDrawable(
            ColorStateList.valueOf(color(c, R.color.op_outline)),
            null,
            rounded(c, 0xffffffff, 12)));
    row.setContentDescription(contentDesc);
    TextView label = new TextView(c);
    label.setText(value);
    label.setTextSize(CAPTION);
    label.setTextColor(color(c, R.color.op_text_secondary));
    label.setLineSpacing(0, 1.18f);
    label.setSingleLine(false);
    label.setMaxLines(4);
    label.setEllipsize(TextUtils.TruncateAt.END);
    label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    row.addView(label, new LinearLayout.LayoutParams(-1, -2));
    row.setOnClickListener(v -> action.run());
    if (longPressAction != null) {
      row.setLongClickable(true);
      row.setOnLongClickListener(
          v -> {
            longPressAction.run();
            return true;
          });
    }
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.setMargins(0, 0, 0, dp(c, SPACE_TIGHT_DP / 2));
    parent.addView(row, p);
    return row;
  }

  /** Selectable monospace box for raw device output. */
  static TextView output(LinearLayout parent, String value) {
    Context c = parent.getContext();
    TextView t = new TextView(c);
    t.setText(value);
    t.setTextSize(CAPTION);
    t.setTypeface(Typeface.MONOSPACE);
    t.setTextColor(color(c, R.color.op_text_secondary));
    t.setTextIsSelectable(true);
    t.setBackground(rounded(c, color(c, R.color.op_surface_high), 12));
    t.setPadding(dp(c, SPACE_BLOCK_DP), dp(c, SPACE_TIGHT_DP), dp(c, SPACE_BLOCK_DP), dp(c, SPACE_TIGHT_DP));
    t.setLineSpacing(0, 1.15f);
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.setMargins(0, dp(c, SPACE_TIGHT_DP), 0, dp(c, SPACE_TIGHT_DP));
    parent.addView(t, p);
    return t;
  }

  /** Page title with a one-line summary and an optional refresh action. */
  static void header(LinearLayout page, String title, String summary, Runnable refresh) {
    Context c = page.getContext();
    LinearLayout row = new LinearLayout(c);
    row.setGravity(Gravity.CENTER_VERTICAL);
    LinearLayout words = new LinearLayout(c);
    words.setOrientation(LinearLayout.VERTICAL);
    TextView t = styled(words, title, DISPLAY, R.color.op_text, false);
    t.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
    if (summary != null) {
      TextView s = styled(words, summary, BODY, R.color.op_text_secondary, false);
      s.setPadding(0, dp(c, SPACE_TIGHT_DP), 0, 0);
    }
    row.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
    if (refresh != null) row.addView(iconButton(c, R.drawable.op_ic_refresh, Lang.t("a11y_refresh"), refresh));
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.setMargins(0, 0, 0, dp(c, SPACE_SECTION_DP));
    page.addView(row, p);
  }

  // ---- Buttons ----

  /** Tonal button for ordinary actions. */
  static Button button(LinearLayout l, String title, Runnable action) {
    Context c = l.getContext();
    return styledButton(
        l,
        title,
        action,
        color(c, R.color.op_primary_container),
        color(c, R.color.op_on_primary_container));
  }

  /** Filled button for the one recommended action in a section. */
  static Button primaryButton(LinearLayout l, String title, Runnable action) {
    Context c = l.getContext();
    return styledButton(
        l, title, action, color(c, R.color.op_primary), color(c, R.color.op_on_primary));
  }

  /** Button for removal, restore-to-stock and other actions that undo work. */
  static Button dangerButton(LinearLayout l, String title, Runnable action) {
    Context c = l.getContext();
    return styledButton(
        l, title, action, color(c, R.color.op_danger_container), color(c, R.color.op_danger));
  }

  private static Button styledButton(
      LinearLayout l, String title, Runnable action, int fill, int textColor) {
    Context c = l.getContext();
    Button b = new Button(c);
    b.setText(title);
    b.setAllCaps(false);
    b.setTextSize(BODY);
    b.setTypeface(medium());
    b.setTextColor(textColor);
    b.setStateListAnimator(null);
    b.setBackgroundTintList(null);
    b.setBackground(
        new RippleDrawable(
            ColorStateList.valueOf((textColor & 0x00ffffff) | 0x33000000),
            rounded(c, fill, 16),
            null));
    b.setMinHeight(dp(c, TOUCH_MIN_DP));
    b.setMinimumHeight(dp(c, TOUCH_MIN_DP));
    b.setPadding(dp(c, 16), dp(c, 12), dp(c, 16), dp(c, 12));
    b.setOnClickListener(v -> action.run());
    LinearLayout.LayoutParams p;
    if (l.getOrientation() == LinearLayout.HORIZONTAL) {
      // Adjacent buttons keep at least 8 dp between them (v1.2.5 spacing rule).
      p = new LinearLayout.LayoutParams(0, -2, 1);
      p.setMargins(0, 0, dp(c, SPACE_TIGHT_DP), 0);
    } else {
      p = new LinearLayout.LayoutParams(-1, -2);
      p.setMargins(0, 0, 0, dp(c, SPACE_TIGHT_DP));
    }
    l.addView(b, p);
    return b;
  }

  static ImageView icon(Context c, int res, int tint, int sizeDp) {
    ImageView i = new ImageView(c);
    i.setImageResource(res);
    i.setImageTintList(ColorStateList.valueOf(tint));
    i.setLayoutParams(new LinearLayout.LayoutParams(dp(c, sizeDp), dp(c, sizeDp)));
    return i;
  }

  static ImageButton iconButton(Context c, int res, String description, Runnable action) {
    ImageButton b = new ImageButton(c);
    b.setImageResource(res);
    b.setImageTintList(ColorStateList.valueOf(color(c, R.color.op_text_secondary)));
    b.setBackground(
        new RippleDrawable(ColorStateList.valueOf(color(c, R.color.op_outline)), null, null));
    b.setContentDescription(description);
    b.setTooltipText(description);
    b.setOnClickListener(v -> action.run());
    b.setLayoutParams(new LinearLayout.LayoutParams(dp(c, 48), dp(c, 48)));
    return b;
  }

  /**
   * Labelled ON/OFF switch row (v1.2), used by the update popup toggle: the label (up to 3 lines)
   * takes the remaining width and the Switch stays on the right so it stays reachable at 360 dp.
   * Returns the Switch so callers/tests can inspect or update its state.
   */
  static Switch toggleRow(
      LinearLayout parent,
      String label,
      String caption,
      boolean checked,
      CompoundButton.OnCheckedChangeListener listener) {
    Context c = parent.getContext();
    LinearLayout row = new LinearLayout(c);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setMinimumHeight(dp(c, TOUCH_MIN_DP));
    LinearLayout words = new LinearLayout(c);
    words.setOrientation(LinearLayout.VERTICAL);
    TextView name = new TextView(c);
    name.setText(label);
    name.setTextSize(BODY);
    name.setTypeface(medium());
    name.setTextColor(color(c, R.color.op_text));
    name.setSingleLine(false);
    name.setMaxLines(3);
    words.addView(name, new LinearLayout.LayoutParams(-1, -2));
    if (caption != null && !caption.isEmpty()) {
      TextView s = new TextView(c);
      s.setText(caption);
      s.setTextSize(CAPTION);
      s.setTextColor(color(c, R.color.op_text_secondary));
      s.setLineSpacing(0f, 1.15f);
      s.setPadding(0, dp(c, SPACE_TIGHT_DP), 0, 0);
      words.addView(s, new LinearLayout.LayoutParams(-1, -2));
    }
    LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(0, -2, 1f);
    wp.setMargins(0, 0, dp(c, SPACE_BLOCK_DP), 0);
    row.addView(words, wp);
    Switch sw = new Switch(c);
    sw.setChecked(checked);
    sw.setText("");
    sw.setMinHeight(dp(c, TOUCH_MIN_DP));
    sw.setMinimumHeight(dp(c, TOUCH_MIN_DP));
    sw.setContentDescription(label);
    sw.setOnCheckedChangeListener(listener);
    row.addView(sw, new LinearLayout.LayoutParams(-2, -2));
    LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
    rp.setMargins(0, dp(c, SPACE_TIGHT_DP), 0, dp(c, SPACE_TIGHT_DP));
    parent.addView(row, rp);
    return sw;
  }

  // ---- Status ----

  /** Colored, text-labeled state: green ON, red OFF, gray for unknown or not applicable. */
  static TextView pill(Context c, Boolean on, String label) {
    int fg =
        color(
            c,
            on == null
                ? R.color.op_text_secondary
                : on ? R.color.op_success : R.color.op_danger);
    int bg =
        color(
            c,
            on == null
                ? R.color.op_surface_high
                : on ? R.color.op_success_container : R.color.op_danger_container);
    TextView t = new TextView(c);
    t.setText(label);
    t.setTextSize(LABEL);
    t.setTypeface(medium());
    t.setLetterSpacing(0.04f);
    t.setTextColor(fg);
    t.setSingleLine(true);
    t.setEllipsize(TextUtils.TruncateAt.END);
    t.setGravity(Gravity.CENTER_VERTICAL);
    t.setBackground(rounded(c, bg, 999));
    t.setPadding(dp(c, 8), dp(c, 4), dp(c, 8), dp(c, 4));
    GradientDrawable dot = new GradientDrawable();
    dot.setShape(GradientDrawable.OVAL);
    dot.setColor(fg);
    dot.setSize(dp(c, 8), dp(c, 8));
    t.setCompoundDrawablesRelativeWithIntrinsicBounds(dot, null, null, null);
    t.setCompoundDrawablePadding(dp(c, 4));
    return t;
  }

  /** "Label ........ [● value]" row. */
  static TextView statusRow(LinearLayout parent, String label, Boolean on, String value) {
    Context c = parent.getContext();
    LinearLayout row = new LinearLayout(c);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setMinimumHeight(dp(c, TOUCH_MIN_DP));
    TextView name = new TextView(c);
    name.setText(label);
    name.setTextSize(BODY);
    name.setTextColor(color(c, R.color.op_text));
    LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(0, -2, 1);
    np.setMargins(0, 0, dp(c, SPACE_BLOCK_DP), 0);
    row.addView(name, np);
    TextView state = pill(c, on, value);
    row.addView(state, new LinearLayout.LayoutParams(-2, -2));
    parent.addView(row, new LinearLayout.LayoutParams(-1, -2));
    return state;
  }

  /**
   * Tappable checklist row (v0.2): ripple feedback, a small spinner while that row is re-checking,
   * the state pill and a refresh cue so it reads as "tap to check again".
   */
  static LinearLayout checkRow(
      LinearLayout parent, String label, Boolean on, String value, boolean checking, Runnable onClick) {
    Context c = parent.getContext();
    // v1.1.8: in a narrow window (multi-window / split-screen, 360–480 dp) a long pill such as
    // Thai "กำลังเชื่อมต่อใหม่" (~192 dp incl. dot and padding) beside the label left the label
    // only ~58 dp at 360 dp. Below 600 dp the pill moves under the label instead, and the label
    // gets the full row width (up to two lines).
    final boolean stacked =
        NarrowLayout.stackCheckPill(c.getResources().getConfiguration().screenWidthDp);
    LinearLayout row = new LinearLayout(c);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setMinimumHeight(dp(c, 48));
    row.setPadding(dp(c, 4), dp(c, stacked ? 8 : 0), dp(c, 4), dp(c, stacked ? 8 : 0));
    row.setBackground(
        new RippleDrawable(
            ColorStateList.valueOf(color(c, R.color.op_outline)),
            null,
            rounded(c, 0xffffffff, 12)));
    row.setClickable(true);
    row.setFocusable(true);
    row.setOnClickListener(v -> onClick.run());
    row.setContentDescription(Lang.f("a11y_check_row", label, value));
    TextView name = new TextView(c);
    name.setText(label);
    name.setTextSize(BODY);
    name.setTextColor(color(c, R.color.op_text));
    name.setEllipsize(TextUtils.TruncateAt.END);
    if (checking) name.setAlpha(0.6f);
    TextView statePill = pill(c, on, value);
    if (stacked) {
      LinearLayout words = new LinearLayout(c);
      words.setOrientation(LinearLayout.VERTICAL);
      name.setSingleLine(false);
      name.setMaxLines(2);
      if (c.getResources().getConfiguration().fontScale > 1.3f) name.setMaxLines(3);
      words.addView(name, new LinearLayout.LayoutParams(-1, -2));
      LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-2, -2);
      pp.setMargins(0, dp(c, SPACE_TIGHT_DP), 0, 0);
      words.addView(statePill, pp);
      LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(0, -2, 1);
      wp.setMargins(0, 0, dp(c, 8), 0);
      row.addView(words, wp);
      if (checking) {
        ProgressBar pb = new ProgressBar(c, null, android.R.attr.progressBarStyleSmall);
        pb.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        pb.setIndeterminateTintList(ColorStateList.valueOf(color(c, R.color.op_primary)));
        LinearLayout.LayoutParams ppb = new LinearLayout.LayoutParams(dp(c, 18), dp(c, 18));
        ppb.setMargins(0, 0, dp(c, 8), 0);
        row.addView(pb, ppb);
      } else {
        row.addView(refreshCue(c));
      }
    } else {
      name.setSingleLine(true);
      LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(0, -2, 1);
      np.setMargins(0, 0, dp(c, 8), 0);
      row.addView(name, np);
      if (checking) {
        ProgressBar pb = new ProgressBar(c, null, android.R.attr.progressBarStyleSmall);
        pb.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        pb.setIndeterminateTintList(ColorStateList.valueOf(color(c, R.color.op_primary)));
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(dp(c, 18), dp(c, 18));
        pp.setMargins(0, 0, dp(c, 8), 0);
        row.addView(pb, pp);
      }
      row.addView(statePill, new LinearLayout.LayoutParams(-2, -2));
      row.addView(refreshCue(c));
    }
    LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
    rp.setMargins(0, 0, 0, 0);
    parent.addView(row, rp);
    return row;
  }

  /** Small muted refresh icon at the right of a checklist row (16 dp, 8 dp left margin). */
  private static ImageView refreshCue(Context c) {
    ImageView cue = icon(c, R.drawable.op_ic_refresh, color(c, R.color.op_text_muted), 16);
    LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(dp(c, 16), dp(c, 16));
    cp.setMargins(dp(c, SPACE_TIGHT_DP), 0, dp(c, 4), 0);
    cue.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    cue.setLayoutParams(cp);
    return cue;
  }

  /**
   * One selectable launcher icon cell (v0.2.1): rounded, clipped preview, short label and a check
   * badge when selected. The whole cell is one tap target with ripple feedback.
   */
  static LinearLayout iconChoiceCell(
      LinearLayout row, int previewRes, String label, boolean selected, Runnable onClick) {
    Context c = row.getContext();
    LinearLayout cell = new LinearLayout(c);
    cell.setOrientation(LinearLayout.VERTICAL);
    cell.setGravity(Gravity.CENTER_HORIZONTAL);
    cell.setMinimumHeight(dp(c, 88));
    cell.setPadding(0, dp(c, 8), 0, dp(c, 8));
    // v1.2.1: an unselected choice is still clearly a button — visible soft fill + 1dp outline in
    // both themes (light mode used to leave it as invisible floating text).
    GradientDrawable bg = new GradientDrawable();
    bg.setCornerRadius(dp(c, 16));
    if (selected) {
      bg.setColor(color(c, R.color.op_primary_container));
      bg.setStroke(dp(c, 2), color(c, R.color.op_primary));
    } else {
      bg.setColor(color(c, R.color.op_choice_fill));
      bg.setStroke(Math.max(1, dp(c, 1)), color(c, R.color.op_choice_stroke));
    }
    cell.setBackground(
        new RippleDrawable(
            ColorStateList.valueOf(color(c, R.color.op_outline)),
            bg,
            rounded(c, 0xffffffff, 16)));
    cell.setClickable(true);
    cell.setFocusable(true);
    cell.setOnClickListener(v -> onClick.run());
    cell.setContentDescription(
        selected
            ? Lang.f("a11y_icon_selected", label)
            : Lang.f("a11y_icon_unselected", label));

    int px = dp(c, 48);
    FrameLayout box = new FrameLayout(c);
    ImageView icon = new ImageView(c);
    icon.setImageResource(previewRes);
    icon.setScaleType(ImageView.ScaleType.CENTER_CROP);
    icon.setBackground(rounded(c, 0xffffffff, 12));
    icon.setClipToOutline(true);
    icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    box.addView(icon, new FrameLayout.LayoutParams(px, px));
    if (selected) {
      ImageView check = new ImageView(c);
      check.setImageResource(R.drawable.op_ic_check_circle);
      check.setImageTintList(ColorStateList.valueOf(color(c, R.color.op_primary)));
      check.setBackground(rounded(c, color(c, R.color.op_surface), 999));
      check.setPadding(dp(c, 1), dp(c, 1), dp(c, 1), dp(c, 1));
      check.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
      box.addView(
          check,
          new FrameLayout.LayoutParams(dp(c, 20), dp(c, 20), Gravity.TOP | Gravity.END));
    }
    cell.addView(box, new LinearLayout.LayoutParams(px, px));

    TextView name = new TextView(c);
    name.setText(label);
    name.setTextSize(LABEL);
    name.setTypeface(medium());
    // v1.1.8: a narrow 3-column cell leaves ~89 dp of label width at 360 dp, 7 dp short of Thai
    // "ไทเทเนียม" (96 dp). The label may wrap to two lines in that window; on full width it stays
    // on one line. Ellipsize is the last-resort guard against a hard cut.
    name.setSingleLine(false);
    name.setMaxLines(2);
    name.setEllipsize(TextUtils.TruncateAt.END);
    name.setGravity(Gravity.CENTER);
    name.setTextColor(color(c, selected ? R.color.op_primary : R.color.op_text_secondary));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.setMargins(0, dp(c, SPACE_TIGHT_DP), 0, 0);
    cell.addView(name, lp);

    // Grid gutter: 4 dp per side = 8 dp between adjacent cells (v1.2.5 spacing rule).
    LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(0, -2, 1f);
    rp.setMargins(dp(c, 4), 0, dp(c, 4), 0);
    row.addView(cell, rp);
    return cell;
  }

  /**
   * One selectable language cell (v0.2.2): rounded ripple target with a check badge when active.
   * Labels are self-names (한국어 / English / 中文 / 日本語 / Русский / ไทย) or the localized Auto label.
   */
  static LinearLayout langChoiceCell(
      LinearLayout row, String label, boolean selected, Runnable onClick) {
    Context c = row.getContext();
    LinearLayout cell = new LinearLayout(c);
    cell.setOrientation(LinearLayout.HORIZONTAL);
    cell.setGravity(Gravity.CENTER);
    cell.setMinimumHeight(dp(c, TOUCH_MIN_DP));
    // 8 dp top/bottom, 4 dp side padding (micro padding); the grid gutter adds 4 dp per side.
    cell.setPadding(dp(c, 4), dp(c, 8), dp(c, 4), dp(c, 8));
    // v1.2.1: every choice cell (theme dark/light/auto, language, auto) keeps a visible fill and
    // border when unselected, so light mode's second THEME button ("라이트") never looks gone.
    GradientDrawable bg = new GradientDrawable();
    bg.setCornerRadius(dp(c, 14));
    if (selected) {
      bg.setColor(color(c, R.color.op_primary_container));
      bg.setStroke(dp(c, 2), color(c, R.color.op_primary));
    } else {
      bg.setColor(color(c, R.color.op_choice_fill));
      bg.setStroke(Math.max(1, dp(c, 1)), color(c, R.color.op_choice_stroke));
    }
    cell.setBackground(
        new RippleDrawable(
            ColorStateList.valueOf(color(c, R.color.op_outline)),
            bg,
            rounded(c, 0xffffffff, 14)));
    cell.setClickable(true);
    cell.setFocusable(true);
    cell.setOnClickListener(v -> onClick.run());
    cell.setContentDescription(
        selected
            ? Lang.f("a11y_lang_selected", label)
            : Lang.f("a11y_lang_unselected", label));
    if (selected) {
      ImageView check = new ImageView(c);
      check.setImageResource(R.drawable.op_ic_check_circle);
      check.setImageTintList(ColorStateList.valueOf(color(c, R.color.op_primary)));
      check.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
      LinearLayout.LayoutParams cp =
          new LinearLayout.LayoutParams(dp(c, 16), dp(c, 16));
      cp.setMargins(0, 0, dp(c, SPACE_TIGHT_DP), 0);
      cell.addView(check, cp);
    }
    TextView name = new TextView(c);
    name.setText(label);
    name.setTextSize(BODY);
    name.setTypeface(medium());
    name.setEllipsize(TextUtils.TruncateAt.END);
    name.setGravity(Gravity.CENTER);
    name.setTextColor(color(c, selected ? R.color.op_primary : R.color.op_text));
    cell.addView(name, new LinearLayout.LayoutParams(-2, -2));
    LinearLayout.LayoutParams lp;
    boolean bigFont = c.getResources().getConfiguration().fontScale > 1.3f;
    if (row.getOrientation() == LinearLayout.HORIZONTAL) {
      // v1.2.8 large-font audit: in a horizontal cell (theme/language grid) a 2× font scale
      // ellipsized "English"/"Русский"; wrap to two lines instead when the font is large.
      name.setSingleLine(!bigFont);
      if (bigFont) name.setMaxLines(2 /* v1.2.8 big-font wrap */);
      lp = new LinearLayout.LayoutParams(0, -2, 1f);
      // Grid gutter 4 dp per side = 8 dp between adjacent cells.
      lp.setMargins(dp(c, 4), dp(c, 4), dp(c, 4), dp(c, 4));
    } else {
      // v1.1.8: a full-width cell (Auto in a narrow Views.actions row, Theme's Auto row). Thai
      // "อัตโนมัติ (ภาษาของอุปกรณ์)" is 294 dp at 15 sp and does not fit the ~254 dp left at 360 dp
      // beside the check badge, so the single-line label was ellipsized. Let it wrap to 2 lines.
      name.setSingleLine(false);
      name.setMaxLines(2);
      lp = new LinearLayout.LayoutParams(-1, -2);
      lp.setMargins(0, dp(c, SPACE_TIGHT_DP), 0, 0);
    }
    row.addView(cell, lp);
    return cell;
  }

  // ---- Liquid Glass transparency sliders (v1.2.1) ----

  /** Round slider thumb diameter in dp (v1.2.2: also aligns the SeekBar thumb offset to it). */
  static final int GLASS_THUMB_DP = 26;
  /** Rounded slider track thickness in dp. */
  static final int GLASS_TRACK_DP = 8;

  /**
   * Styles a SeekBar as a crisp glass slider in both themes: a round accent-glass thumb with a
   * contrast ring and a top-left gloss dot, a thicker rounded track (8 dp) with an accent fill,
   * and 14 dp side padding so the thumb is never clipped at 0 % / 100 %. Everything is drawn with
   * plain Drawables — no theme-dependent platform thumb that can vanish in light mode.
   * v1.2.2: the thumb offset is set to half the 26 dp thumb so the platform SeekBar cannot push
   * the thumb past the padded track ends (the old default offset left it clipped at 100 %).
   */
  static void styleGlassSlider(Context c, SeekBar bar, int progress, int max) {
    // Drawables first, then max/progress so the SeekBar pushes the level to the custom track.
    bar.setProgressDrawable(new SliderTrack(c));
    bar.setThumb(sliderThumb(c));
    bar.setThumbOffset(dp(c, GLASS_THUMB_DP / 2));
    bar.setSplitTrack(false);
    bar.setMax(max);
    bar.setProgress(progress);
    bar.setBackground(null);
    bar.setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 12));
    bar.setMinimumHeight(dp(c, 54));
    bar.setMinimumWidth(dp(c, 120));
  }

  /** Round glass knob: accent fill, contrast ring, small gloss highlight (26 dp). */
  static Drawable sliderThumb(Context c) {
    int size = dp(c, GLASS_THUMB_DP);
    int dot = dp(c, 10);
    GradientDrawable body = new GradientDrawable();
    body.setShape(GradientDrawable.OVAL);
    body.setColor(color(c, R.color.op_primary));
    body.setStroke(Math.max(2, dp(c, 2)), color(c, R.color.op_slider_thumb_ring));
    body.setSize(size, size);
    GradientDrawable gloss = new GradientDrawable();
    gloss.setShape(GradientDrawable.OVAL);
    gloss.setColor(0x80FFFFFF);
    gloss.setSize(dot, dot);
    LayerDrawable layers = new LayerDrawable(new Drawable[] {body, gloss});
    int lr = (size - dot) / 2;
    int top = Math.max(0, lr - dp(c, 2));
    layers.setLayerInset(1, lr, top, lr, size - top - dot);
    return layers;
  }

  /**
   * Rounded 8 dp track: muted full track + accent progress, drawn from the SeekBar level.
   * v1.2.3: the track is painted at the 8 dp design thickness, vertically centred inside the
   * drawable bounds (the SeekBar hands it the full 26 dp thumb-height content area), with a
   * fill stub of one thickness at low percents — see {@link GlassSliderTrack}.
   */
  static final class SliderTrack extends Drawable {
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int height;
    private int level;

    SliderTrack(Context c) {
      height = Math.max(2, dp(c, GLASS_TRACK_DP));
      trackPaint.setColor(color(c, R.color.op_slider_track));
      fillPaint.setColor(color(c, R.color.op_primary));
    }

    @Override
    public int getIntrinsicHeight() {
      return height;
    }

    @Override
    public int getIntrinsicWidth() {
      return -1;
    }

    @Override
    protected boolean onLevelChange(int lv) {
      if (lv != level) {
        level = lv;
        invalidateSelf();
        return true;
      }
      return false;
    }

    @Override
    public void draw(Canvas canvas) {
      Rect b = getBounds();
      if (b.width() <= 0 || b.height() <= 0) return;
      // v1.2.3: a SeekBar gives this drawable the whole content height (26 dp — the thumb height),
      // so the track is painted at its design thickness (8 dp) centred in the bounds instead of
      // filling them. See GlassSliderTrack.
      float boundsH = b.height();
      float t = GlassSliderTrack.thickness(boundsH, height);
      float top = GlassSliderTrack.top(b.top, boundsH, height);
      float bottom = top + t;
      float r = GlassSliderTrack.radius(boundsH, height);
      canvas.drawRoundRect(b.left, top, b.right, bottom, r, r, trackPaint);
      float right = GlassSliderTrack.fillRight(b.left, b.right, level, boundsH, height);
      if (right > b.left) {
        canvas.drawRoundRect(b.left, top, right, bottom, r, r, fillPaint);
      }
    }

    @Override
    public void setAlpha(int alpha) {
      trackPaint.setAlpha(alpha);
      fillPaint.setAlpha(alpha);
      invalidateSelf();
    }

    @Override
    public int getAlpha() {
      return fillPaint.getAlpha();
    }

    @Override
    public void setColorFilter(ColorFilter cf) {
      trackPaint.setColorFilter(cf);
      fillPaint.setColorFilter(cf);
      invalidateSelf();
    }

    @Override
    public int getOpacity() {
      return PixelFormat.TRANSLUCENT;
    }
  }

  /** Neutral capsule chip for font facts (format, axes, size). */
  static TextView chip(Context c, String label, int fgRes, int bgRes) {
    TextView t = new TextView(c);
    t.setText(label);
    t.setTextSize(LABEL);
    t.setTypeface(medium());
    t.setTextColor(color(c, fgRes));
    t.setBackground(rounded(c, color(c, bgRes), 999));
    t.setPadding(dp(c, 8), dp(c, 4), dp(c, 8), dp(c, 4));
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
    p.setMargins(0, dp(c, 4), dp(c, 8), 0);
    t.setLayoutParams(p);
    return t;
  }

  /**
   * v1.3.9: row of selectable filter chips (전체/성공/실패) that wraps onto extra lines when the
   * labels do not fit the card width — in a 360–480 dp window the Russian/Thai chip set flows to
   * a second row instead of being clipped at the right edge. Same FlowLayout as PadFont v1.3.6.
   */
  static ViewGroup chipFlow(Context c) {
    return new FlowLayout(c);
  }

  /**
   * v1.3.9: selectable capsule filter chip — 48 dp touch target, 8 dp gap, visible fill + border
   * when unselected and a 2 dp primary border + primary_container fill when selected (the same
   * choice colour rule as langChoiceCell). TalkBack hears the label plus ", 선택됨" when selected.
   */
  static TextView filterChip(Context c, String label, boolean selected, Runnable onClick) {
    TextView t = new TextView(c);
    t.setText(label);
    t.setTextSize(CAPTION);
    t.setTypeface(medium());
    t.setTextColor(color(c, selected ? R.color.op_primary : R.color.op_text));
    GradientDrawable bg = new GradientDrawable();
    bg.setCornerRadius(dp(c, 999));
    if (selected) {
      bg.setColor(color(c, R.color.op_primary_container));
      bg.setStroke(dp(c, 2), color(c, R.color.op_primary));
    } else {
      bg.setColor(color(c, R.color.op_choice_fill));
      bg.setStroke(Math.max(1, dp(c, 1)), color(c, R.color.op_choice_stroke));
    }
    t.setBackground(
        new RippleDrawable(
            ColorStateList.valueOf(color(c, R.color.op_outline)),
            bg,
            rounded(c, 0xffffffff, 999)));
    t.setPadding(dp(c, 16), dp(c, 8), dp(c, 16), dp(c, 8));
    t.setMinHeight(dp(c, TOUCH_MIN_DP));
    t.setMinimumHeight(dp(c, TOUCH_MIN_DP));
    t.setMinWidth(dp(c, TOUCH_MIN_DP));
    t.setGravity(Gravity.CENTER);
    t.setClickable(true);
    t.setFocusable(true);
    t.setSelected(selected);
    t.setContentDescription(
        selected ? Lang.f("a11y_chip_selected", label) : label);
    t.setOnClickListener(v -> onClick.run());
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
    p.setMargins(0, dp(c, 4), dp(c, 8), 0);
    t.setLayoutParams(p);
    return t;
  }

  /** Minimal wrap layout for chips (rows of children broken at the available width). */
  private static final class FlowLayout extends ViewGroup {
    FlowLayout(Context c) {
      super(c);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
      int widthMode = MeasureSpec.getMode(widthMeasureSpec);
      int widthSize = MeasureSpec.getSize(widthMeasureSpec);
      int available =
          widthMode == MeasureSpec.UNSPECIFIED
              ? Integer.MAX_VALUE
              : Math.max(0, widthSize - getPaddingLeft() - getPaddingRight());
      int x = 0;
      int y = 0;
      int rowHeight = 0;
      int maxRow = 0;
      for (int i = 0; i < getChildCount(); i++) {
        View child = getChildAt(i);
        if (child.getVisibility() == GONE) continue;
        measureChildWithMargins(child, widthMeasureSpec, 0, heightMeasureSpec, 0);
        MarginLayoutParams lp = (MarginLayoutParams) child.getLayoutParams();
        int cw = child.getMeasuredWidth() + lp.leftMargin + lp.rightMargin;
        int ch = child.getMeasuredHeight() + lp.topMargin + lp.bottomMargin;
        if (x > 0 && x + cw > available) {
          maxRow = Math.max(maxRow, x);
          x = 0;
          y += rowHeight;
          rowHeight = 0;
        }
        x += cw;
        rowHeight = Math.max(rowHeight, ch);
      }
      maxRow = Math.max(maxRow, x);
      int height = getPaddingTop() + y + rowHeight + getPaddingBottom();
      // v1.3.9: UNSPECIFIED width reports the natural row width instead of clamping to size 0.
      int natural = maxRow + getPaddingLeft() + getPaddingRight();
      int measuredWidth =
          widthMode == MeasureSpec.EXACTLY
              ? widthSize
              : (widthMode == MeasureSpec.UNSPECIFIED
                  ? natural
                  : Math.min(natural, widthSize));
      setMeasuredDimension(measuredWidth, resolveSize(height, heightMeasureSpec));
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
      int available = Math.max(0, getWidth() - getPaddingLeft() - getPaddingRight());
      boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
      int x = 0;
      int y = 0;
      int rowHeight = 0;
      for (int i = 0; i < getChildCount(); i++) {
        View child = getChildAt(i);
        if (child.getVisibility() == GONE) continue;
        MarginLayoutParams lp = (MarginLayoutParams) child.getLayoutParams();
        int cw = child.getMeasuredWidth() + lp.leftMargin + lp.rightMargin;
        int ch = child.getMeasuredHeight() + lp.topMargin + lp.bottomMargin;
        if (x > 0 && x + cw > available) {
          x = 0;
          y += rowHeight;
          rowHeight = 0;
        }
        int left =
            rtl
                ? getWidth() - getPaddingRight() - x - lp.rightMargin - child.getMeasuredWidth()
                : getPaddingLeft() + x + lp.leftMargin;
        int top = getPaddingTop() + y + lp.topMargin;
        child.layout(left, top, left + child.getMeasuredWidth(), top + child.getMeasuredHeight());
        x += cw;
        rowHeight = Math.max(rowHeight, ch);
      }
    }

    @Override
    protected LayoutParams generateDefaultLayoutParams() {
      return new MarginLayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
    }

    @Override
    public LayoutParams generateLayoutParams(android.util.AttributeSet attrs) {
      return new MarginLayoutParams(getContext(), attrs);
    }

    @Override
    protected LayoutParams generateLayoutParams(LayoutParams p) {
      return p instanceof MarginLayoutParams ? p : new MarginLayoutParams(p);
    }

    @Override
    protected boolean checkLayoutParams(LayoutParams p) {
      return p instanceof MarginLayoutParams;
    }
  }

  // ---- Explanations ----

  /**
   * Highlighted note with a tone-coloured title. v1.2.5: flat inline notice — no filled box and
   * no icon inset, so its text starts on the card's single left alignment axis and there are no
   * nested boxes inside a card. Child order: one vertical words view [title, body] — see
   * {@link #calloutBody}.
   */
  static LinearLayout callout(LinearLayout parent, Tone tone, String title, String text) {
    Context c = parent.getContext();
    int fg;
    switch (tone) {
      case WARNING:
        fg = R.color.op_warning;
        break;
      case DANGER:
        fg = R.color.op_danger;
        break;
      case SUCCESS:
        fg = R.color.op_success;
        break;
      default:
        fg = R.color.op_primary;
    }
    LinearLayout box = new LinearLayout(c);
    box.setOrientation(LinearLayout.VERTICAL);
    box.setBackground(null);
    box.setPadding(0, dp(c, 0), 0, 0);
    LinearLayout words = new LinearLayout(c);
    words.setOrientation(LinearLayout.VERTICAL);
    if (title != null) {
      TextView t = styled(words, title, BODY, fg, true);
      t.setPadding(0, 0, 0, dp(c, 4));
    }
    styled(words, text, CAPTION + 1, R.color.op_text, false);
    box.addView(words, new LinearLayout.LayoutParams(-1, -2));
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.setMargins(0, dp(c, SPACE_TIGHT_DP), 0, dp(c, SPACE_TIGHT_DP));
    parent.addView(box, p);
    return box;
  }

  /**
   * The body text view inside a box returned by {@link #callout} (the second line under its
   * title), so a screen can refresh just that text in place — e.g. the per-second reconnect
   * countdown — without rebuilding the page. Null when the box does not have that shape.
   */
  static TextView calloutBody(LinearLayout box) {
    if (box == null || box.getChildCount() < 1) return null;
    View words = box.getChildAt(0);
    if (!(words instanceof ViewGroup)) return null;
    ViewGroup group = (ViewGroup) words;
    if (group.getChildCount() >= 2) {
      View body = group.getChildAt(1);
      return body instanceof TextView ? (TextView) body : null;
    }
    if (group.getChildCount() == 1) {
      View body = group.getChildAt(0);
      return body instanceof TextView ? (TextView) body : null;
    }
    return null;
  }

  /** Callout with a tonal action button under its text (e.g. "알림 설정 열기"). */
  static LinearLayout calloutAction(
      LinearLayout parent,
      Tone tone,
      String title,
      String text,
      String actionLabel,
      Runnable action) {
    LinearLayout box = callout(parent, tone, title, text);
    if (actionLabel != null && action != null && box.getChildCount() > 0) {
      LinearLayout words = (LinearLayout) box.getChildAt(0);
      Button b = button(words, actionLabel, action);
      b.setMinHeight(dp(parent.getContext(), 40));
      b.setMinimumHeight(dp(parent.getContext(), 40));
    }
    return box;
  }

  /**
   * v1.2.6 divider-row accordion (Nothing OS · Apple Settings): a 48 dp header row with the
   * section title, an optional round ⓘ help toggle (48 × 48 dp) and a chevron. The whole header
   * row is the expand/collapse tap target (v1.3.14). The expanded content
   * sits on one flat surface panel ({@link LiquidGlassDrawable#card}, 24 dp radius,
   * 24/16/24/16 padding — the single left alignment axis). Open state persists under
   * "open." + key in the "ui" preferences.
   */
  /**
   * v1.3.8 audit: type-safe boolean read for the UI prefs (guarded getAll() snapshot + instanceof).
   * A value of another type or a snapshot that throws reads as {@code def}.
   */
  private static boolean prefBool(
      android.content.SharedPreferences prefs, String key, boolean def) {
    try {
      Object v = prefs.getAll().get(key);
      return v instanceof Boolean ? (Boolean) v : def;
    } catch (RuntimeException e) {
      return def;
    }
  }

  /**
   * v1.3.14: 48 dp round background of the accordion help toggle — ripple only when the help is
   * closed, and a solid primary_container circle under the ripple when it is open (selected
   * state; a single solid fill, no gradient).
   */
  private static Drawable helpToggleBackground(Context c, boolean open) {
    Drawable content = open ? rounded(c, color(c, R.color.op_primary_container), 24) : null;
    return new RippleDrawable(
        ColorStateList.valueOf(color(c, R.color.op_outline)), content, rounded(c, 0xffffffff, 24));
  }

  static LinearLayout sectionAccordion(
      LinearLayout parent, String key, String title, String help, boolean openByDefault) {
    Context c = parent.getContext();
    android.content.SharedPreferences prefs =
        c.getSharedPreferences("ui", Context.MODE_PRIVATE);
    final String pref = "open." + key;
    // v1.3.8 audit: every accordion reads two booleans from the "ui" prefs on each render — a
    // wrong-typed or damaged value previously threw ClassCastException and blanked the page.
    final boolean open = prefBool(prefs, pref, openByDefault);
    // v1.2.7: the ⓘ help open state persists too, so a re-render (rotation, dark-mode switch,
    // row re-check, language change, process recreation) no longer closes an open help text.
    final String helpPref = "help." + key;
    final boolean helpOpen = help != null && !help.isEmpty() && prefBool(prefs, helpPref, false);

    LinearLayout block = new LinearLayout(c);
    block.setOrientation(LinearLayout.VERTICAL);
    block.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
    parent.addView(block);

    LinearLayout header = new LinearLayout(c);
    header.setOrientation(LinearLayout.HORIZONTAL);
    header.setGravity(Gravity.CENTER_VERTICAL);
    // v1.3.14 (user UI directive): the whole header row — title, empty space and the chevron —
    // is one 48 dp tap target that expands/collapses the section. Before, the click listener sat
    // on the title-only child, so tapping the chevron (or the area below it) did nothing.
    header.setId(View.generateViewId());
    header.setMinimumHeight(dp(c, TOUCH_MIN_DP));
    header.setClickable(true);
    header.setFocusable(true);
    header.setBackground(
        new RippleDrawable(
            ColorStateList.valueOf(color(c, R.color.op_outline)),
            null,
            rounded(c, 0xffffffff, 12)));
    header.setContentDescription(
        open ? Lang.f("a11y_expanded", title) : Lang.f("a11y_collapsed", title));

    LinearLayout tap = new LinearLayout(c);
    tap.setOrientation(LinearLayout.HORIZONTAL);
    tap.setGravity(Gravity.CENTER_VERTICAL);
    // v1.2.7 TalkBack: explicit traversal order — accordion header (title/expand) → ⓘ help →
    // help text → the expanded panel — instead of relying on the default tree order.
    // v1.3.14: tap is only the title container now (not clickable/focusable) — the header row
    // handles the tap and carries the expanded/collapsed description.
    tap.setId(View.generateViewId());
    tap.setMinimumHeight(dp(c, TOUCH_MIN_DP));
    TextView label = new TextView(c);
    label.setText(title);
    label.setTextSize(HEADING);
    label.setTypeface(medium());
    label.setTextColor(color(c, R.color.op_text));
    label.setSingleLine(false);
    // v1.2.8 large-font audit: 17 sp × 2.0 = 34 sp can need a third line; allow 3 so long
    // 6-language section titles are not ellipsized at big system fonts.
    label.setMaxLines(3);
    label.setEllipsize(TextUtils.TruncateAt.END);
    // v1.3.14 TalkBack: the header row's contentDescription already names the section and its
    // expanded/collapsed state, so the title child is not read a second time.
    label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    tap.addView(label, new LinearLayout.LayoutParams(0, -2, 1f));
    header.addView(tap, new LinearLayout.LayoutParams(0, -2, 1f));

    int lastHeaderId = header.getId();
    final TextView helpView;
    if (help != null && !help.isEmpty()) {
      // v1.3.14 (user UI directive): the bare question-mark glyph is replaced by a round
      // outlined ⓘ line icon (op_ic_info, 24 dp, single solid colour, 0% gradient) inside the
      // same 48 dp touch target. An open help swaps to a × (op_ic_close) with the accent tint
      // and a solid primary_container circle behind it, so open and closed are unmistakable.
      final ImageButton helpBtn = new ImageButton(c);
      helpBtn.setId(View.generateViewId());
      helpBtn.setAccessibilityTraversalAfter(lastHeaderId);
      lastHeaderId = helpBtn.getId();
      helpBtn.setImageResource(helpOpen ? R.drawable.op_ic_close : R.drawable.op_ic_info);
      helpBtn.setImageTintList(
          ColorStateList.valueOf(
              color(c, helpOpen ? R.color.op_primary : R.color.op_text_secondary)));
      helpBtn.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
      helpBtn.setPadding(dp(c, 12), dp(c, 12), dp(c, 12), dp(c, 12));
      helpBtn.setMinimumWidth(dp(c, TOUCH_MIN_DP));
      helpBtn.setMinimumHeight(dp(c, TOUCH_MIN_DP));
      helpBtn.setClickable(true);
      helpBtn.setFocusable(true);
      helpBtn.setBackground(helpToggleBackground(c, helpOpen));
      helpBtn.setContentDescription(
          Lang.f(helpOpen ? "a11y_help_hide" : "a11y_help_show", title));
      helpBtn.setTooltipText(
          Lang.f(helpOpen ? "a11y_help_hide" : "a11y_help_show", title));
      helpView = new TextView(c);
      helpView.setId(View.generateViewId());
      helpView.setAccessibilityTraversalAfter(helpBtn.getId());
      helpView.setText(help);
      helpView.setTextSize(CAPTION);
      helpView.setTextColor(color(c, R.color.op_text_secondary));
      helpView.setLineSpacing(0, 1.15f);
      // v1.2.8 TalkBack: the help body is a polite live region, and opening it announces the
      // text right away (focus stays on the ⓘ button, whose description switches to hide).
      helpView.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
      helpView.setVisibility(helpOpen ? View.VISIBLE : View.GONE);
      helpBtn.setOnClickListener(
          v -> {
            boolean show = helpView.getVisibility() != View.VISIBLE;
            helpView.setVisibility(show ? View.VISIBLE : View.GONE);
            helpBtn.setImageResource(show ? R.drawable.op_ic_close : R.drawable.op_ic_info);
            helpBtn.setImageTintList(
                ColorStateList.valueOf(
                    color(c, show ? R.color.op_primary : R.color.op_text_secondary)));
            helpBtn.setBackground(helpToggleBackground(c, show));
            helpBtn.setContentDescription(
                Lang.f(show ? "a11y_help_hide" : "a11y_help_show", title));
            helpBtn.setTooltipText(Lang.f(show ? "a11y_help_hide" : "a11y_help_show", title));
            if (show) helpView.announceForAccessibility(help);
            prefs.edit().putBoolean(helpPref, show).apply();
          });
      header.addView(
          helpBtn, new LinearLayout.LayoutParams(dp(c, TOUCH_MIN_DP), dp(c, TOUCH_MIN_DP)));
    } else {
      helpView = null;
    }

    ImageView chevron =
        icon(c, R.drawable.op_ic_expand_more, color(c, R.color.op_text_muted), 24);
    chevron.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    // v1.3.14: the chevron is decoration only — it must never take the tap away from the header
    // row, so every point of the row (title, gap, chevron and its lower area) toggles alike.
    chevron.setClickable(false);
    chevron.setFocusable(false);
    header.addView(chevron, new LinearLayout.LayoutParams(dp(c, 24), dp(c, 24)));
    block.addView(header, new LinearLayout.LayoutParams(-1, -2));

    if (helpView != null) {
      LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
      hp.setMargins(0, dp(c, SPACE_TIGHT_DP), 0, 0);
      block.addView(helpView, hp);
      lastHeaderId = helpView.getId();
    }

    LinearLayout panel = new LinearLayout(c);
    panel.setId(View.generateViewId());
    panel.setAccessibilityTraversalAfter(lastHeaderId);
    panel.setAccessibilityPaneTitle(title);
    panel.setOrientation(LinearLayout.VERTICAL);
    panel.setBackground(LiquidGlassDrawable.card(c));
    panel.setPadding(
        dp(c, UiTokens.PANEL_PAD_H_DP),
        dp(c, UiTokens.PANEL_PAD_V_DP),
        dp(c, UiTokens.PANEL_PAD_H_DP),
        dp(c, UiTokens.PANEL_PAD_V_DP));
    panel.setVisibility(open ? View.VISIBLE : View.GONE);
    LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-1, -2);
    pp.setMargins(0, dp(c, SPACE_BLOCK_DP), 0, 0);
    block.addView(panel, pp);
    chevron.setRotation(open ? 180 : 0);
    header.setOnClickListener(
        v -> {
          boolean show = panel.getVisibility() != View.VISIBLE;
          panel.setVisibility(show ? View.VISIBLE : View.GONE);
          chevron.animate().rotation(show ? 180 : 0).setDuration(150).start();
          header.setContentDescription(
              show ? Lang.f("a11y_expanded", title) : Lang.f("a11y_collapsed", title));
          prefs.edit().putBoolean(pref, show).apply();
        });
    return panel;
  }

  /** LinearLayout capped at a maximum width, centered by its parent. */
  private static final class Clamped extends LinearLayout {
    private final int max;

    Clamped(Context c, int max) {
      super(c);
      this.max = max;
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
      int size = MeasureSpec.getSize(widthSpec);
      if (size > max) widthSpec = MeasureSpec.makeMeasureSpec(max, MeasureSpec.EXACTLY);
      super.onMeasure(widthSpec, heightSpec);
    }
  }

  /**
   * v1.2.9: the EditText inside a platform NumberPicker (its editable number field), or null
   * when the platform build has none. Used to validate direct keypad entry on the wheel with
   * the same rule as the number field: an out-of-range text must show an error instead of being
   * clamped silently.
   */
  static EditText numberPickerInput(View root) {
    if (root instanceof EditText) return (EditText) root;
    if (root instanceof ViewGroup) {
      ViewGroup group = (ViewGroup) root;
      for (int i = 0; i < group.getChildCount(); i++) {
        EditText found = numberPickerInput(group.getChildAt(i));
        if (found != null) return found;
      }
    }
    return null;
  }
}
