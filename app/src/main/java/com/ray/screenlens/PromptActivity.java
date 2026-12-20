package com.ray.screenlens;

import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.widget.*;
import static com.ray.screenlens.Ui.*;

public final class PromptActivity extends SettingsPage {
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        header("Инструкция для ИИ");
        hint(page,"Этот текст отправляется вместе со снимком в ChatGPT или свой API. Здесь можно задать язык, длину и формат ответа.");
        EditText input=field(this,"Текст инструкции",state==null?config.prompt():state.getString("draft"));
        input.setId(android.R.id.edit);
        input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        input.setGravity(Gravity.TOP);
        input.setTextSize(17);
        input.setLineSpacing(d(3),1);
        input.setMinLines(7);
        add(page,input,22);
        Button save=button(this,"Сохранить",true);
        save.setOnClickListener(v->{
            String value=input.getText().toString().trim();
            if(value.isEmpty()){input.setError("Нужен текст инструкции");return;}
            config.prefsмяу.edit().putString("prompt",value).apply();
            finish();
        });
        add(page,save,18);
        row(page,"Копировать текст","",null,()->copy("Инструкция",input.getText().toString())).end.setText("⧉");
        rule(page);
        row(page,"Вернуть исходный текст","До сохранения можно отменить выходом назад",null,()->input.setText(Config.DEFAULT_PROMPTмяу)).end.setText("↺");
    }
    @Override protected void onSaveInstanceState(Bundle state){
        super.onSaveInstanceState(state);
        state.putString("draft",((EditText)findViewById(android.R.id.edit)).getText().toString());
    }
}
