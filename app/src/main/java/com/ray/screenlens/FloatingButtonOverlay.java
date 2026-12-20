package com.ray.screenlens;

import android.content.Context;
import android.graphics.Insets;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.WindowMetrics;

final class FloatingButtonOverlay {
    private final Context context;
    private final Config config;
    private final WindowManager windows;
    private final Runnable capture;
    private FloatingButtonIcon icon;
    private WindowManager.LayoutParams params;
    private final Rect positionRange = new Rect();
    private float startingX, startingY;
    private int originalX, originalY;
    private boolean dragging;

    FloatingButtonOverlay(Context context, Config config, WindowManager windows, Runnable capture) {
        this.context = context;
        this.config = config;
        this.windows = windows;
        this.capture = capture;
    }

    void show() {
        int size = Ui.dp(context, config.floatingSize());
        if (icon == null) {
            icon = new FloatingButtonIcon(context, false);
            icon.setClickable(true);
            icon.setOnClickListener(v -> capture.run());
            icon.setOnTouchListener((view, event) -> handleTouch(event));
            params = new WindowManager.LayoutParams(size, size,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE |
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL |
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
            params.setTitle("Screen Lens action button");
            params.gravity = Gravity.TOP | Gravity.LEFT;
            params.setFitInsetsTypes(0);
            setPosition(size, config.floatingX(), config.floatingY());
            icon.setOpacity(config.floatingOpacity());
            try {
                windows.addView(icon, params);
            } catch (RuntimeException e) {
                icon = null;
                params = null;
            }
        } else {
            icon.setOpacity(config.floatingOpacity());
            if (!dragging) {
                setPosition(size, config.floatingX(), config.floatingY());
                updateLayout();
            }
        }
    }

    private void setPosition(int size, float x, float y) {
        WindowMetrics metrics = windows.getCurrentWindowMetrics();
        Rect display = metrics.getBounds();
        Insets insets = metrics.getWindowInsets().getInsetsIgnoringVisibility(
            WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
        int margin = Ui.dp(context, 4);
        int left = insets.left + margin, top = insets.top + margin;
        int right = Math.max(left, display.width() - insets.right - margin - size);
        int bottom = Math.max(top, display.height() - insets.bottom - margin - size);
        positionRange.set(left, top, right, bottom);
        params.width = size;
        params.height = size;
        params.x = left + Math.round((right - left) * x);
        params.y = top + Math.round((bottom - top) * y);
    }

    private boolean handleTouch(MotionEvent event) {
        if (icon == null || params == null) return false;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                startingX = event.getRawX();
                startingY = event.getRawY();
                originalX = params.x;
                originalY = params.y;
                dragging = false;
                return true;
            case MotionEvent.ACTION_MOVE:
                float dx = event.getRawX() - startingX;
                float dy = event.getRawY() - startingY;
                float slop = ViewConfiguration.get(context).getScaledTouchSlop();
                if (!dragging && Math.hypot(dx, dy) > slop) dragging = true;
                if (dragging) {
                    params.x = clamp(originalX + Math.round(dx), positionRange.left, positionRange.right);
                    params.y = clamp(originalY + Math.round(dy), positionRange.top, positionRange.bottom);
                    updateLayout();
                }
                return true;
            case MotionEvent.ACTION_UP:
                if (dragging) savePosition();
                else icon.performClick();
                dragging = false;
                return true;
            case MotionEvent.ACTION_CANCEL:
                if (dragging) savePosition();
                dragging = false;
                return true;
            default:
                return true;
        }
    }

    private void savePosition() {
        float x = (params.x - positionRange.left) / (float)Math.max(1, positionRange.width());
        float y = (params.y - positionRange.top) / (float)Math.max(1, positionRange.height());
        config.setFloatingPosition(x, y);
    }

    private void updateLayout() {
        try {
            if (icon != null && params != null) windows.updateViewLayout(icon, params);
        } catch (RuntimeException e) {
            hide();
        }
    }

    void hide() {
        if (icon == null) return;
        try { windows.removeViewImmediate(icon); }
        catch (RuntimeException ignored) {}
        icon = null;
        params = null;
        dragging = false;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
