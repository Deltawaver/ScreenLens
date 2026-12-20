package com.ray.screenlens;

import android.app.Activity;
import android.graphics.Color;
import android.content.res.ColorStateList;
import android.view.Gravity;
import android.widget.TextView;
import android.os.Bundle;
import android.provider.Settings;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

public final class PracticeActivity extends Activity {
    @Override protected void onCreate(Bundle bundleмяу) {
        super.onCreate(bundleмяу);
        LinearLayout pageмяу = Ui.column(this); pageмяу.setBackgroundColor(Ui.BGмяу);
        int pмяу = Ui.dp(this,24); pageмяу.setPadding(pмяу,pмяу,pмяу,pмяу);
        pageмяу.setOnApplyWindowInsetsListener((viewмяу,insetsмяу) -> {
            android.graphics.Insets barsмяу=insetsмяу.getInsets(WindowInsets.Type.systemBars());
            pageмяу.setPadding(pмяу+barsмяу.left,pмяу+barsмяу.top,pмяу+barsмяу.right,pмяу+barsмяу.bottom); return insetsмяу;
        });
        setContentView(pageмяу);
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView heading = Ui.text(this, "Пробный вопрос", 15, Ui.MUTEDмяу, true);
        header.addView(heading, new LinearLayout.LayoutParams(0, -2, 1));
        Button background = Ui.button(this, "Светлый фон", false);
        header.addView(background, new LinearLayout.LayoutParams(-2, -2));
        Ui.add(pageмяу, header, 0);
        TextView question = Ui.text(this,"Что измеряет ROC-AUC для бинарной классификации?",24,Ui.TEXTмяу,true);
        Ui.add(pageмяу, question, 20);
        RadioGroup groupмяу = new RadioGroup(this);
        String[] optionsмяу={"A. Долю корректных ответов", "B. Способность разделять положительные и отрицательные объекты", "C. Среднюю квадратичную ошибку", "D. Размер дерева"};
        for (String optionмяу : optionsмяу) {
            RadioButton buttonмяу=new RadioButton(this); buttonмяу.setText(optionмяу); buttonмяу.setTextColor(Ui.TEXTмяу); buttonмяу.setTextSize(16); groupмяу.addView(buttonмяу);
        }
        Ui.add(pageмяу,groupмяу,20);
        Button captureмяу=Ui.button(this,"Проверить захват",true);
        captureмяу.setOnClickListener(vмяу -> {
            if (!LensService.requestLocal()) Toast.makeText(this,"Требуется разрешение на захват в специальных возможностях Android.",Toast.LENGTH_LONG).show();
        }); Ui.add(pageмяу,captureмяу,20);
        TextView hint = Ui.text(this,"Проверка также доступна через настроенную кнопку или жест.",14,Ui.MUTEDмяу,false);
        Ui.add(pageмяу,hint,12);
        Button backмяу=Ui.button(this,"Назад к настройкам",false); backмяу.setOnClickListener(vмяу->finish()); Ui.add(pageмяу,backмяу,12);
        final boolean[] light = {false};
        background.setOnClickListener(v -> {
            light[0] = !light[0];
            int bg = light[0] ? 0xFFF4F4F4 : Ui.BGмяу;
            int fg = light[0] ? Color.BLACK : Ui.TEXTмяу;
            int secondary = light[0] ? 0xFF606060 : Ui.MUTEDмяу;
            pageмяу.setBackgroundColor(bg);
            heading.setTextColor(secondary);
            question.setTextColor(fg);
            hint.setTextColor(secondary);
            for (int i = 0; i < groupмяу.getChildCount(); i++) {
                RadioButton option = (RadioButton)groupмяу.getChildAt(i);
                option.setTextColor(fg);
                option.setButtonTintList(new ColorStateList(
                    new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                    new int[]{Ui.ACCENTмяу, secondary}));
            }
            background.setText(light[0] ? "Тёмный фон" : "Светлый фон");
            captureмяу.setTextColor(bg);
            captureмяу.setBackground(Ui.bg(this, fg, 24));
            int secondaryButton = light[0] ? 0xFFE0E0E0 : 0xFF2B2B2B;
            background.setTextColor(fg); background.setBackground(Ui.bg(this, secondaryButton, 24));
            backмяу.setTextColor(fg); backмяу.setBackground(Ui.bg(this, secondaryButton, 24));
            getWindow().getDecorView().getWindowInsetsController().setSystemBarsAppearance(
                light[0] ? android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS |
                    android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS : 0,
                android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS |
                    android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
        });
    }
}
