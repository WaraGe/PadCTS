// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.padcts;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

/**
 * Invisible trampoline for the Quick Settings tiles. The tile opens this activity with
 * {@code startActivityAndCollapse}; it waits until the shade has collapsed and the window has
 * focus (so Circle to Search does not capture the shade), then runs the su trigger plan.
 */
public final class TriggerActivity extends Activity {
  private static final long FOCUS_TIMEOUT_MS = 900;
  private static final String KEY_FIRED = "fired";

  private final Handler handler = new Handler(Looper.getMainLooper());
  private String kind;
  private boolean fired;
  private final Runnable fire =
      () -> {
        if (fired) return;
        fired = true;
        runTrigger();
      };

  @Override
  protected void onCreate(Bundle state) {
    super.onCreate(state);
    Languages.apply(this);
    if (state != null && state.getBoolean(KEY_FIRED, false)) {
      // A configuration change (rotation, night mode, font scale) recreated the trampoline after
      // this launch had already started its trigger. The worker keeps running in the old
      // instance, which finishes and shows the toast; firing again here would run the whole su
      // plan (Circle to Search / Gemini) a second time for one tile tap.
      fired = true;
      finish();
      return;
    }
    if (!readKind(getIntent())) {
      finish();
      return;
    }
    handler.postDelayed(fire, FOCUS_TIMEOUT_MS);
  }

  @Override
  protected void onSaveInstanceState(Bundle out) {
    super.onSaveInstanceState(out);
    out.putBoolean(KEY_FIRED, fired);
  }

  @Override
  protected void onNewIntent(Intent intent) {
    super.onNewIntent(intent);
    setIntent(intent);
    if (!fired && readKind(intent)) {
      handler.removeCallbacks(fire);
      handler.postDelayed(fire, FOCUS_TIMEOUT_MS);
    }
  }

  private boolean readKind(Intent intent) {
    String k = intent == null ? null : intent.getStringExtra(TriggerRunner.EXTRA_KIND);
    if (!TriggerPlan.KIND_CTS.equals(k) && !TriggerPlan.KIND_GEMINI.equals(k)) return false;
    kind = k;
    return true;
  }

  @Override
  public void onWindowFocusChanged(boolean hasFocus) {
    super.onWindowFocusChanged(hasFocus);
    if (hasFocus && !fired) {
      handler.removeCallbacks(fire);
      fired = true;
      runTrigger();
    }
  }

  private void runTrigger() {
    final String k = kind;
    TriggerRunner.trigger(
        this,
        k,
        Lang.t("source_tile"),
        outcome -> {
          Toast.makeText(
                  getApplicationContext(),
                  TriggerRunner.toastText(k, outcome),
                  Toast.LENGTH_SHORT)
              .show();
          finish();
        });
  }

  @Override
  protected void onDestroy() {
    handler.removeCallbacks(fire);
    super.onDestroy();
  }
}
