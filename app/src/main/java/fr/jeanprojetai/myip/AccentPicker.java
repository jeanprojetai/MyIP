package fr.jeanprojetai.myip;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import java.util.Locale;

/** Native HSV picker. Touch palette and accessible sliders edit the same pending color. */
final class AccentPicker extends LinearLayout {
    private final float[] hsv = new float[3];
    private final Plane plane;
    private final View swatch;
    private final TextView hex, error;
    final SeekBar hue, saturation, brightness;
    private boolean updating;

    AccentPicker(Context context, int initial, int foreground) {
        super(context); setOrientation(VERTICAL); setPadding(dp(16), dp(8), dp(16), dp(8));
        Color.colorToHSV(initial, hsv);
        LinearLayout preview = new LinearLayout(context); preview.setGravity(android.view.Gravity.CENTER_VERTICAL);
        swatch = new View(context); swatch.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO); preview.addView(swatch, new LayoutParams(dp(48), dp(32)));
        hex = new TextView(context); hex.setTextSize(16); hex.setTypeface(android.graphics.Typeface.MONOSPACE); hex.setTextColor(foreground); hex.setPadding(dp(12), 0, 0, 0); preview.addView(hex); addView(preview);
        plane = new Plane(context); LayoutParams area = new LayoutParams(-1, dp(156)); area.setMargins(0, dp(12), 0, dp(6)); addView(plane, area);
        hue = slider(context.getString(R.string.hue), 360, foreground); hue.setTag("picker-hue");
        saturation = slider(context.getString(R.string.saturation), 100, foreground); saturation.setTag("picker-saturation");
        brightness = slider(context.getString(R.string.brightness), 100, foreground); brightness.setTag("picker-brightness");
        error = new TextView(context); error.setTextColor(foreground); error.setTextSize(13); error.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE); error.setVisibility(GONE); addView(error);
        hue.setOnSeekBarChangeListener(listener(0)); saturation.setOnSeekBarChangeListener(listener(1)); brightness.setOnSeekBarChangeListener(listener(2));
        refresh();
    }
    private int dp(float value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    private SeekBar slider(String name, int max, int foreground) {
        LinearLayout row = new LinearLayout(getContext()); row.setGravity(android.view.Gravity.CENTER_VERTICAL); row.setMinimumHeight(dp(48));
        TextView label = new TextView(getContext()); label.setText(name); label.setTextSize(13); label.setTextColor(foreground); row.addView(label, new LayoutParams(dp(88), -2));
        SeekBar bar = new SeekBar(getContext()); bar.setMax(max); bar.setContentDescription(name); row.addView(bar, new LayoutParams(0, dp(48), 1)); addView(row); return bar;
    }
    private SeekBar.OnSeekBarChangeListener listener(int axis) {
        return new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                if (!updating) { hsv[axis] = axis == 0 ? progress : progress / 100f; refresh(); }
            }
            @Override public void onStartTrackingTouch(SeekBar bar) { }
            @Override public void onStopTrackingTouch(SeekBar bar) { }
        };
    }
    int color() { return Color.HSVToColor(hsv); }
    String hex() { return String.format(Locale.US, "#%06X", color() & 0xFFFFFF); }
    void setColor(int color) { Color.colorToHSV(color, hsv); refresh(); }
    void setError(String message) { error.setText(message); error.setVisibility(VISIBLE); }
    private void track(SeekBar bar, int... colors) {
        GradientDrawable gradient = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, colors); gradient.setCornerRadius(dp(4)); bar.setProgressDrawable(gradient);
    }
    private void refresh() {
        updating = true;
        hue.setProgress(Math.round(hsv[0])); saturation.setProgress(Math.round(hsv[1] * 100)); brightness.setProgress(Math.round(hsv[2] * 100));
        track(hue, Color.RED, Color.YELLOW, Color.GREEN, Color.CYAN, Color.BLUE, Color.MAGENTA, Color.RED);
        track(saturation, Color.WHITE, Color.HSVToColor(new float[]{hsv[0], 1, 1}));
        track(brightness, Color.BLACK, Color.HSVToColor(new float[]{hsv[0], hsv[1], 1}));
        swatch.setBackgroundColor(color()); hex.setText(hex()); error.setVisibility(GONE); plane.invalidate(); updating = false;
    }
    private final class Plane extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float inset = dp(8);
        Plane(Context context) { super(context); setTag("picker-plane"); setContentDescription(context.getString(R.string.palette_description)); setFocusable(true); }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas); float w = getWidth() - inset, h = getHeight() - inset;
            paint.setStyle(Paint.Style.FILL); paint.setShader(new LinearGradient(inset, 0, w, 0, Color.WHITE, Color.HSVToColor(new float[]{hsv[0], 1, 1}), Shader.TileMode.CLAMP)); canvas.drawRect(inset, inset, w, h, paint);
            paint.setShader(new LinearGradient(0, inset, 0, h, Color.TRANSPARENT, Color.BLACK, Shader.TileMode.CLAMP)); canvas.drawRect(inset, inset, w, h, paint); paint.setShader(null);
            float x = inset + hsv[1] * (w - inset), y = inset + (1 - hsv[2]) * (h - inset);
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(dp(4)); paint.setColor(Color.BLACK); canvas.drawCircle(x, y, dp(6), paint);
            paint.setStrokeWidth(dp(2)); paint.setColor(Color.WHITE); canvas.drawCircle(x, y, dp(6), paint); paint.setStyle(Paint.Style.FILL);
        }
        @Override public boolean onTouchEvent(MotionEvent event) {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE || action == MotionEvent.ACTION_UP) {
                getParent().requestDisallowInterceptTouchEvent(action != MotionEvent.ACTION_UP);
                hsv[1] = Math.max(0, Math.min(1, (event.getX() - inset) / Math.max(1, getWidth() - 2 * inset)));
                hsv[2] = 1 - Math.max(0, Math.min(1, (event.getY() - inset) / Math.max(1, getHeight() - 2 * inset)));
                refresh(); if (action == MotionEvent.ACTION_UP) performClick(); return true;
            }
            if (action == MotionEvent.ACTION_CANCEL) { getParent().requestDisallowInterceptTouchEvent(false); return true; }
            return super.onTouchEvent(event);
        }
        @Override public boolean performClick() { super.performClick(); return true; }
        @Override public boolean onKeyDown(int key, KeyEvent event) {
            if (key == KeyEvent.KEYCODE_DPAD_LEFT) hsv[1] = Math.max(0, hsv[1] - .02f);
            else if (key == KeyEvent.KEYCODE_DPAD_RIGHT) hsv[1] = Math.min(1, hsv[1] + .02f);
            else if (key == KeyEvent.KEYCODE_DPAD_UP) hsv[2] = Math.min(1, hsv[2] + .02f);
            else if (key == KeyEvent.KEYCODE_DPAD_DOWN) hsv[2] = Math.max(0, hsv[2] - .02f);
            else return super.onKeyDown(key, event);
            refresh(); return true;
        }
    }
}
