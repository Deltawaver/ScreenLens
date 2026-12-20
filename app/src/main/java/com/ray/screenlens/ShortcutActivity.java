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

public final class ShortcutActivity extends SettingsPage {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        header("Кнопки и жесты");
        hint(page,"Для запуска физической кнопкой или жестом понадобится приложение Key Mapper. На CMF и Nothing подойдёт Essential Key.");
        toggle("Запуск через Key Mapper",config.armed(),on->config.prefsмяу.edit().putBoolean("armed",on).apply());
        section(page,"Настройка в Key Mapper");
        hint(page,"1. Новое правило → выбор кнопки или жеста.");
        hint(page,"2. Действие → Send intent → Broadcast receiver.");
        hint(page,"3. Заполнение двух полей и сохранение правила. Нажатие на строку копирует значение.");
        row(page,"Package",getPackageName(),null,()->copy("Пакет",getPackageName())).end.setText("⧉");
        rule(page);
        row(page,"Action","Команда захвата для этой установки",null,()->copy("Команда",config.action())).end.setText("⧉");
    }
}
