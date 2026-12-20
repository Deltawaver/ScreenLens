package com.ray.screenlens;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Rect;
import android.text.TextUtils;
import android.view.Gravity;
import android.widget.TextView;

final class GhostText {
    private GhostText() {}

    static TextView create(Context context, String message, int size) {
        TextView text = Ui.text(context, message == null ? "Нет ответа" : message, size, Color.WHITE, true);
        text.setGravity(Gravity.CENTER);
        text.setMaxLines(6);
        text.setEllipsize(TextUtils.TruncateAt.END);
        text.setIncludeFontPadding(false);
        text.setPadding(Ui.dp(context, 4), Ui.dp(context, 3), Ui.dp(context, 4), Ui.dp(context, 3));
        return text;
    }

    static int foreground(int background) {
        return Color.luminance(background) < 0.179f ? Color.WHITE : Color.BLACK;
    }

    static void applyColor(TextView text, int foreground) {
        text.setTextColor(foreground);
        int shadow = foreground == Color.WHITE ? 0xC0000000 : 0xC0FFFFFF;
        text.setShadowLayer(Ui.dp(text.getContext(), 1), 0, 0, shadow);
    }

    static int sample(Bitmap image, Rect region) {
        if (image == null || image.isRecycled()) return Color.WHITE;
        Rect bounds = new Rect(region);
        if (!bounds.intersect(0, 0, image.getWidth(), image.getHeight())) return Color.WHITE;
        // Weight the background across the actual text bounds, including mixed-color screens.
        int step = Math.max(1, Math.min(bounds.width(), bounds.height()) / 18);
        double luminance = 0;
        int count = 0;
        for (int y = bounds.top; y < bounds.bottom; y += step) {
            for (int x = bounds.left; x < bounds.right; x += step) {
                luminance += Color.luminance(image.getPixel(x, y));
                count++;
            }
        }
        return count == 0 || luminance / count < 0.179 ? Color.WHITE : Color.BLACK;
    }
}
