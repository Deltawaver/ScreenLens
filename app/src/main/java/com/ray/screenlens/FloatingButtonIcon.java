package com.ray.screenlens;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

final class FloatingButtonIcon extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final boolean preview;
    private int opacity;

    FloatingButtonIcon(Context context, boolean preview) {
        super(context);
        this.preview = preview;
        setContentDescription("Кнопка захвата Screen Lens");
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }

    void setOpacity(int value) {
        opacity = Math.max(0, Math.min(100, value));
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float side = Math.min(getWidth(), getHeight());
        if (side <= 0) return;
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        if (opacity > 0) {
            int layer = canvas.saveLayerAlpha(0, 0, getWidth(), getHeight(), Math.round(opacity * 2.55f));
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFF171717);
            canvas.drawCircle(cx, cy, side * 0.465f, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1f, side * 0.035f));
            paint.setColor(Color.WHITE);
            canvas.drawCircle(cx, cy, side * 0.45f, paint);

            float radius = side * 0.23f;
            float arm = side * 0.115f;
            paint.setStrokeCap(Paint.Cap.ROUND);
            for (int x : new int[]{-1, 1}) {
                for (int y : new int[]{-1, 1}) {
                    float cornerX = cx + x * radius;
                    float cornerY = cy + y * radius;
                    canvas.drawLine(cornerX, cornerY, cornerX - x * arm, cornerY, paint);
                    canvas.drawLine(cornerX, cornerY, cornerX, cornerY - y * arm, paint);
                }
            }
            canvas.drawCircle(cx, cy, side * 0.08f, paint);
            canvas.restoreToCount(layer);
        }
        if (preview) {
            paint.setColor(Ui.ACCENTмяу);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Ui.dp(getContext(), 1));
            paint.setPathEffect(new DashPathEffect(new float[]{Ui.dp(getContext(), 3), Ui.dp(getContext(), 3)}, 0));
            float inset = Ui.dp(getContext(), 1);
            canvas.drawRoundRect(new RectF(inset, inset, getWidth() - inset, getHeight() - inset),
                Ui.dp(getContext(), 5), Ui.dp(getContext(), 5), paint);
            paint.setPathEffect(null);
        }
    }
}
