package com.ray.screenlens;

import android.content.Context;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

final class ResponseCard {
    private ResponseCard() {}

    static LinearLayout create(Context context, String message, boolean error, boolean loading, Runnable dismiss) {
        LinearLayout box = Ui.column(context);
        box.setBackground(Ui.bg(context, Ui.CARDмяу, 24));
        int padding = Ui.dp(context, 16);
        box.setPadding(padding, Ui.dp(context, 12), padding, padding);
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        String heading = loading ? "SCREEN LENS · ОБРАБОТКА" : error ? "SCREEN LENS · ОШИБКА" : "SCREEN LENS";
        TextView title = Ui.text(context, heading, 12, error ? Ui.ACCENTмяу : Ui.TEXTмяу, true);
        row.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        TextView close = Ui.text(context, "×", 26, Ui.TEXTмяу, false);
        close.setGravity(Gravity.CENTER);
        close.setContentDescription("Закрыть карточку");
        row.addView(close, new LinearLayout.LayoutParams(Ui.dp(context, 48), Ui.dp(context, 38)));
        Ui.add(box, row, 0);
        TextView answer = Ui.text(context, message == null ? "Нет ответа" : message, 18, Ui.TEXTмяу, false);
        answer.setMaxLines(9);
        answer.setEllipsize(android.text.TextUtils.TruncateAt.END);
        Ui.add(box, answer, 4);
        box.setContentDescription("Screen Lens: " + message);
        if (dismiss != null) {
            close.setOnClickListener(v -> dismiss.run());
            final float[] start = {0f, 0f};
            View.OnTouchListener swipe = (view, event) -> {
                if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                    start[0] = event.getRawX();
                    start[1] = event.getRawY();
                } else if (event.getActionMasked() == MotionEvent.ACTION_UP) {
                    if (Math.abs(event.getRawX() - start[0]) > Ui.dp(context, 55) ||
                        Math.abs(event.getRawY() - start[1]) > Ui.dp(context, 55)) dismiss.run();
                }
                return true;
            };
            box.setOnTouchListener(swipe);
            answer.setOnTouchListener(swipe);
        }
        return box;
    }
}
