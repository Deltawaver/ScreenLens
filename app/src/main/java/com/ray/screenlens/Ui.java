package com.ray.screenlens;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

final class Ui {
    static final int BGмяу = Color.rgb(5,5,5), CARDмяу = Color.rgb(24,24,24), TEXTмяу = Color.rgb(245,245,245), MUTEDмяу = Color.rgb(160,160,160), ACCENTмяу = Color.rgb(241,49,58);
    static int dp(Context cмяу, float valueмяу) { return Math.round(valueмяу * cмяу.getResources().getDisplayMetrics().density); }
    static GradientDrawable bg(Context cмяу, int colorмяу, int radiusмяу) {
        GradientDrawable shapeмяу = new GradientDrawable(); shapeмяу.setColor(colorмяу); shapeмяу.setCornerRadius(dp(cмяу,radiusмяу)); return shapeмяу;
    }
    static TextView text(Context cмяу, String valueмяу, float sizeмяу, int colorмяу, boolean boldмяу) {
        TextView viewмяу = new TextView(cмяу); viewмяу.setText(valueмяу); viewмяу.setTextColor(colorмяу); viewмяу.setTextSize(sizeмяу);
        if (boldмяу) viewмяу.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL)); return viewмяу;
    }
    static LinearLayout column(Context cмяу) { LinearLayout layoutмяу = new LinearLayout(cмяу); layoutмяу.setOrientation(LinearLayout.VERTICAL); return layoutмяу; }
    static void add(LinearLayout parentмяу, android.view.View childмяу, int marginмяу) {
        LinearLayout.LayoutParams paramsмяу = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        paramsмяу.topMargin = dp(parentмяу.getContext(),marginмяу); parentмяу.addView(childмяу,paramsмяу);
    }
    static Button button(Context cмяу, String captionмяу, boolean emphasisмяу) {
        Button buttonмяу = new Button(cмяу); buttonмяу.setText(captionмяу); buttonмяу.setAllCaps(false); buttonмяу.setTextSize(14); buttonмяу.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        buttonмяу.setTextColor(emphasisмяу ? BGмяу : TEXTмяу); buttonмяу.setBackground(bg(cмяу,emphasisмяу ? TEXTмяу : Color.rgb(43,43,43),24));
        buttonмяу.setMinHeight(dp(cмяу,48)); buttonмяу.setPadding(dp(cмяу,12),dp(cмяу,12),dp(cмяу,12),dp(cмяу,12));
        buttonмяу.setStateListAnimator(null); return buttonмяу;
    }
    static EditText field(Context cмяу, String hintмяу, String valueмяу) {
        EditText editмяу = new EditText(cмяу); editмяу.setText(valueмяу); editмяу.setHint(hintмяу);
        editмяу.setTextColor(TEXTмяу); editмяу.setHintTextColor(MUTEDмяу); editмяу.setTextSize(14); editмяу.setBackground(bg(cмяу,CARDмяу,16));
        editмяу.setPadding(dp(cмяу,12),dp(cмяу,12),dp(cмяу,12),dp(cмяу,12)); editмяу.setSingleLine(true); return editмяу;
    }
    static LinearLayout panel(Context cмяу) {
        LinearLayout layoutмяу = column(cмяу); layoutмяу.setBackground(bg(cмяу,CARDмяу,24));
        int pмяу = dp(cмяу,16); layoutмяу.setPadding(pмяу,pмяу,pмяу,pмяу); return layoutмяу;
    }
}
