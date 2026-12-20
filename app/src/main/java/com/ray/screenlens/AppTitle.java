package com.ray.screenlens;

import android.content.Context;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.widget.TextView;
import java.io.File;

final class AppTitle extends TextView {
    AppTitle(Context context) {
        super(context);
        setText("Screen Lens");
        setTextColor(Ui.TEXTмяу);
        setTextSize(42);
        setSingleLine(true);
        setIncludeFontPadding(false);
        setAutoSizeTextTypeUniformWithConfiguration(26, 42, 1, TypedValue.COMPLEX_UNIT_SP);
        setTypeface(titleFont(context));
    }

    private static Typeface titleFont(Context context) {
        // Use the preinstalled Nothing OS font. The APK contains only the open-source fallback.
        for (String path : new String[]{"/system/fonts/NType82-Headline.otf", "/system/fonts/NType82-Regular.otf"}) {
            try {
                if (new File(path).canRead()) return Typeface.createFromFile(path);
            } catch (RuntimeException ignored) {}
        }
        try {
            int resource = context.getResources().getIdentifier("old_standard_tt", "font", context.getPackageName());
            if (resource != 0) return context.getResources().getFont(resource);
        } catch (RuntimeException ignored) {}
        return Typeface.create("serif", Typeface.NORMAL);
    }
}
