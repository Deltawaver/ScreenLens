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

public final class ProviderActivity extends SettingsPage {
    private static final String[] MODES={Config.CHATGPT, Config.APIмяу, Config.SHAREмяу, Config.DEMOмяу};
    private static final String[] NAMES={"ChatGPT","Свой API","Поделиться","Тест без сети"};
    private static final String[] DESC={
        "Снимок отправляется в ChatGPT. Ответ появится поверх приложения.",
        "Анализ через другой сервис по адресу и ключу API.",
        "Меню Android для ручной отправки снимка в приложение.",
        "Проверка захвата и показа ответа. Снимок остаётся на устройстве."
    };
    private final Row[] modes=new Row[4];
    private ChatGptClient chatgpt;
    private LinearLayout apiPanel,accountPanel,effort;
    private Row account,modelRow;
    private EditText endpoint,apiModel,apiKey;
    private Button clear;
    private TextView keyStatus,signInStatus,lastReasoning;
    private final Handler handler=new Handler(Looper.getMainLooper());

    static String summary(Config c){
        String mode=c.mode();
        if(mode.equals(Config.CHATGPT)){
            String model=c.prefsмяу.getString("chatgpt_model","");
            return model.isEmpty()?"ChatGPT":"ChatGPT  ·  "+model;
        }
        for(int i=1;i<4;i++) if(mode.equals(MODES[i]))return NAMES[i];
        return NAMES[3];
    }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        chatgpt=new ChatGptClient(config);
        header("Обработка снимка");
        section(page,"Куда отправлять снимок");
        for(int i=0;i<4;i++){
            final int index=i;
            if(i>0)rule(page);
            modes[i]=row(page,NAMES[i],DESC[i],null,()->{
                config.prefsмяу.edit().putString("mode",MODES[index]).apply();
                updateMode();
                if(index<2) scroll.post(()->scroll.smoothScrollTo(0,modes[index].getTop()));
            });
        }
        accountPanel=column(this);
        add(page,accountPanel,0);
        section(accountPanel,"ChatGPT");
        account=row(accountPanel,"Аккаунт","",null,this::manageAccount);
        signInStatus=hint(accountPanel,"");
        rule(accountPanel);
        modelRow=row(accountPanel,"Модель","",null,this::chooseModel);
        effort=column(this);
        add(accountPanel,effort,0);
        lastReasoning=hint(accountPanel,"");
        apiPanel = Ui.column(this);
        Ui.add(page, apiPanel, 0); section(apiPanel,"Подключение");
        Ui.add(apiPanel, Ui.text(this, "HTTPS-адрес API", 14, Ui.TEXTмяу, false), 16);
        endpoint = Ui.field(this, "https://…/v1/chat/completions", config.endpoint());
        endpoint.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        Ui.add(apiPanel, endpoint, 5);
        Ui.add(apiPanel, Ui.text(this, "Модель с поддержкой изображений", 14, Ui.TEXTмяу, false), 12);
        apiModel = Ui.field(this, "Название модели", config.model());
        Ui.add(apiPanel, apiModel, 5);
        keyStatus = Ui.text(this, "", 13, Ui.MUTEDмяу, false);
        Ui.add(apiPanel, keyStatus, 12);
        apiKey = Ui.field(this, "Новый API-ключ", "");
        apiKey.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        Ui.add(apiPanel, apiKey, 5);
        Button save = Ui.button(this, "Сохранить подключение", true);
        save.setOnClickListener(v -> { if (saveApi()) toast("Подключение сохранено"); });
        Ui.add(apiPanel, save, 8);
        clear = Ui.button(this, "Удалить API-ключ", false);
        clear.setOnClickListener(v -> {
            try {
                config.saveKey("");
                apiKey.setText("");
                refreshKeyStatus();
            } catch (Exception e) { toast("Не удалось удалить ключ."); }
        });
        Ui.add(apiPanel, clear, 8);
        refreshKeyStatus();
        updateMode();
    }


    private void updateMode(){
        for(int i=0;i<4;i++)modes[i].select(MODES[i].equals(config.mode()));
        accountPanel.setVisibility(Config.CHATGPT.equals(config.mode())?View.VISIBLE:View.GONE);
        apiPanel.setVisibility(Config.APIмяу.equals(config.mode())?View.VISIBLE:View.GONE);
    }

    private boolean saveApi() {
        String address = endpoint.getText().toString().trim();
        String model = apiModel.getText().toString().trim();
        if (!address.startsWith("https://") || model.isEmpty()) {
            toast("Нужны HTTPS-адрес и название модели.");
            return false;
        }
        try {
            String key = apiKey.getText().toString().trim();
            if (!key.isEmpty()) {
                config.saveKey(key);
                apiKey.setText("");
            }
            config.prefsмяу.edit().putString("endpoint", address).putString("model", model).apply();
            refreshKeyStatus();
            return true;
        } catch (Exception e) {
            toast("Не удалось сохранить подключение.");
            return false;
        }
    }

    private void refreshKeyStatus() {
        clear.setVisibility(config.prefsмяу.contains("key") ? View.VISIBLE : View.GONE);
        keyStatus.setText(config.prefsмяу.contains("key") ? "API-ключ сохранён" : "API-ключ не настроен");
    }


    private void refreshChatGpt(){
        boolean linked=!chatgpt.currentAccountId().isEmpty();
        account.title.setText(linked?"Аккаунт":"Войти в ChatGPT");
        account.describe(linked?chatgpt.accountLabel():"Вход через браузер");
        account.setEnabled(!ChatGptClient.signingIn);
        signInStatus.setText(ChatGptClient.signInStatus);
        signInStatus.setVisibility(ChatGptClient.signInStatus.isEmpty()?View.GONE:View.VISIBLE);
        modelRow.setVisibility(linked?View.VISIBLE:View.GONE);
        effort.setVisibility(linked?View.VISIBLE:View.GONE);
        refreshReasoning();
    }
    private void refreshReasoning() {
        String model=config.prefsмяу.getString("chatgpt_model","");
        modelRow.describe(model.isEmpty()?"Выбрать модель":model);
        effort.removeAllViews();
        ArrayList<String> levels=new ArrayList<>();
        levels.add("");
        levels.addAll(chatgpt.availableEfforts(model));
        if(levels.size()>1){
            slider(effort,"Мощность",0,levels.size()-1,levels.indexOf(chatgpt.effort(model)),
                n->n==0?"Авто":ChatGptClient.effortLabel(levels.get(n)).split(" · ")[0],
                n->chatgpt.setEffort(model,levels.get(n)));
            hint(effort,"Чем выше уровень, тем дольше может занять ответ. В режиме «Авто» уровень выбирает сервис.");
        }else if(!model.isEmpty()) hint(effort,"Для этой модели доступен только автоматический уровень рассуждения.");
        String last=config.prefsмяу.getString("chatgpt_last_reasoning","");
        lastReasoning.setVisibility(last.isEmpty()||chatgpt.currentAccountId().isEmpty()?View.GONE:View.VISIBLE);
        lastReasoning.setText("Последний ответ · "+last);
    }
    private void manageAccount() {
        if (chatgpt.currentAccountId().isEmpty()) {
            chatgpt.signIn(this, "");
            return;
        }
        String[] actions = {"Войти снова", "Выбрать или добавить аккаунт", "Лимиты ChatGPT", "Выйти из аккаунта"};
        new AlertDialog.Builder(this).setTitle("Аккаунт ChatGPT").setItems(actions, (dialog, index) -> {
            switch (index) {
                case 0: chatgpt.signIn(this, chatgpt.currentAccountId()); break;
                case 1: chooseAccount(); break;
                case 2: startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://chatgpt.com/#settings/Usage"))); break;
                case 3: new AlertDialog.Builder(this).setTitle("Выйти из ChatGPT?")
                    .setMessage("Для последующих запросов потребуется подключить аккаунт снова.")
                    .setPositiveButton("Выйти", (d, w) -> signOut())
                    .setNegativeButton("Отмена", null).show(); break;
            }
        }).show();
    }

    private void signOut() {
        new Thread(() -> {
            String message = chatgpt.signOut();
            runOnUiThread(() -> { toast(message); refreshChatGpt(); });
        }, "chatgpt-signout").start();
    }

    private void chooseAccount() {
        try {
            String[] ids = chatgpt.accountIds();
            String[] labels = new String[ids.length + 1];
            for (int i = 0; i < ids.length; i++) labels[i] = chatgpt.accountLabel(ids[i]);
            labels[ids.length] = "Добавить аккаунт";
            new AlertDialog.Builder(this).setTitle("Аккаунты ChatGPT").setItems(labels, (dialog, index) -> {
                if (index == ids.length) chatgpt.signIn(this, "");
                else chatgpt.selectAccount(ids[index]);
                refreshChatGpt();
            }).show();
        } catch (Exception e) { toast("Не удалось прочитать аккаунты."); }
    }

    private void chooseModel() {
        toast("Загрузка моделей…");
        new Thread(() -> {
            try {
                String[][] models = chatgpt.models();
                String[] labels = new String[models.length];
                for (int i = 0; i < models.length; i++) labels[i] = models[i][1];
                runOnUiThread(() -> new AlertDialog.Builder(this).setTitle("Модель ChatGPT")
                    .setItems(labels, (dialog, index) -> {
                        config.prefsмяу.edit().putString("chatgpt_model", models[index][0]).apply();
                        refreshReasoning();
                    }).show());
            } catch (Exception e) {
                runOnUiThread(() -> toast(e instanceof IllegalStateException ? e.getMessage() : "Не удалось получить список моделей."));
            }
        }, "chatgpt-models").start();
    }


    private final Runnable refresh=new Runnable(){
        public void run(){
            if(!ChatGptClient.signInStatus.contentEquals(signInStatus.getText()) ||
               account.isEnabled()==ChatGptClient.signingIn) refreshChatGpt();
            handler.postDelayed(this,700);
        }
    };
    @Override protected void onResume(){super.onResume();refreshChatGpt();refresh.run();}
    @Override protected void onPause(){handler.removeCallbacks(refresh);super.onPause();}
}
