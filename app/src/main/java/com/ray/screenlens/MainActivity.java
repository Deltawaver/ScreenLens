package com.ray.screenlens;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.InputType;
import android.view.View;
import android.view.WindowInsets;
import android.widget.*;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

import static com.ray.screenlens.Ui.*;

public final class MainActivity extends SettingsPage {
    private Row provider, appearance, floating, keys;
    private TextView status;
    private Button test;
    private boolean ready;
    private final Handler timer=new Handler(Looper.getMainLooper());
    private final Runnable check=new Runnable(){
        public void run(){
            if(ready!=LensService.connected()) refreshAccess();
            timer.postDelayed(this,900);
        }
    };
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout brand=horizontal();
        brand.addView(new AppTitle(this),new LinearLayout.LayoutParams(0,-2,1));
        ImageView lens=new ImageView(this);
        lens.setImageResource(getResources().getIdentifier("lens_mark","drawable",getPackageName()));
        brand.addView(lens,d(59),d(59));
        add(page,brand,16);
        status=text(this,"",15,TEXTмяу,false);
        status.setMinHeight(d(44));
        status.setGravity(android.view.Gravity.CENTER_VERTICAL);
        status.setOnClickListener(v->access());
        add(page,status,0);
        test=button(this,"",true);
        test.setOnClickListener(v->{if(LensService.connected()) open(PracticeActivity.class);else access();});
        add(page,test,12);
        section(page,"Анализ и ответ");
        provider=row(page,"Обработка снимка","","model",()->open(ProviderActivity.class));
        rule(page);
        appearance=row(page,"Вид ответа","","answer",()->open(AppearanceSettings.class));
        rule(page);
        row(page,"Инструкция для ИИ","Язык, длина и формат ответа","prompt",()->open(PromptActivity.class));
        section(page,"Быстрый запуск");
        floating=row(page,"Экранная кнопка","","button",()->open(FloatingButtonActivity.class));
        rule(page);
        keys=row(page,"Кнопки и жесты","","key",()->open(ShortcutActivity.class));
        rule(page);
        row(page,"О приложении","0.1.1 alpha","info",this::showAbout);
    }
    private void access(){startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));}
    private void refreshAccess(){
        ready=LensService.connected();
        status.setText(ready?"●   Захват разрешён    ›":"Нужен доступ в специальных возможностях Android");
        status.setTextColor(ready?0xffbcdcc0:0xffff7272);
        test.setText(ready?"Пробный запуск":"Открыть настройки доступа");
    }
    @Override protected void onResume(){
        super.onResume();
        refreshAccess();check.run();
        provider.describe(ProviderActivity.summary(config));
        appearance.describe(config.ghostMode()?"Ghost  ·  "+config.ghostFontSize()+" sp":"Карточка");
        floating.describe(config.floatingEnabled()?"Включена  ·  Видимость "+config.floatingOpacity()+"%":"Выключена");
        keys.describe("Key Mapper  ·  "+(config.armed()?"Запуск разрешён":"Запуск выключен"));

    }
    @Override protected void onPause(){timer.removeCallbacks(check);super.onPause();}
    private void showAbout() {
        new AlertDialog.Builder(this).setTitle("Screen Lens · 0.1.1 alpha")
            .setMessage("Захват экрана выполняется по запросу. В автоматических режимах снимок передаётся выбранному сервису для анализа. Снимок может содержать личные данные.")
            .setNeutralButton("Лицензия шрифта", (dialog, index) -> showFontLicense())
            .setPositiveButton("Закрыть", null).show();
    }

    private void showFontLicense() {
        int resource = getResources().getIdentifier("old_standard_tt_license", "raw", getPackageName());
        if (resource == 0) return;
        try (InputStream input = getResources().openRawResource(resource)) {
            String license = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            new AlertDialog.Builder(this).setTitle("Old Standard TT · SIL Open Font License").setMessage(license)
                .setPositiveButton("Закрыть", null).show();
        } catch (Exception e) { toast("Не удалось открыть лицензию."); }
    }

}
