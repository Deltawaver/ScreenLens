package com.ray.screenlens;

import android.os.Bundle;
import android.view.*;
import android.widget.*;
import static com.ray.screenlens.Ui.*;

public final class FloatingButtonActivity extends SettingsPage {
    private FloatingButtonIcon sample;
    private Row location;
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        header("Экранная кнопка");
        toggle("Поверх приложений",config.floatingEnabled(),config::setFloatingEnabled);
        hint(page,"Нажатие запускает захват. Перетаскивание меняет положение. В настройках и на снимке кнопка скрыта.");
        if(!LensService.connected())row(page,"Разрешить захват","Специальные возможности Android",null,
            ()->startActivity(new android.content.Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        section(page,"Расположение");
        location=row(page,"Выбрать место на экране","",null,()->open(PositionActivity.class));
        rule(page);
        section(page,"Внешний вид");
        FrameLayout space=new FrameLayout(this);
        sample=new FloatingButtonIcon(this,true);
        space.addView(sample,new FrameLayout.LayoutParams(1,1,Gravity.CENTER));
        space.setOnClickListener(v->open(PositionActivity.class));
        page.addView(space,-1,d(92));
        slider(page,"Размер",Config.FLOATING_MIN_DP,Config.FLOATING_MAX_DP,config.floatingSize(),
            n->n+" dp",n->{config.setFloatingSize(n);update();});
        slider(page,"Видимость",0,100,config.floatingOpacity(),n->n+"%",n->{config.setFloatingOpacity(n);update();});
        hint(page,"При 0% кнопка невидима и по-прежнему реагирует на нажатия. Пунктир виден только в настройках.");
    }
    @Override protected void onResume(){super.onResume();update();}
    private void update(){
        int side=d(config.floatingSize());
        sample.setLayoutParams(new FrameLayout.LayoutParams(side,side,Gravity.CENTER));
        sample.setOpacity(config.floatingOpacity());
        location.describe("По горизонтали "+Math.round(config.floatingX()*100)+"%  ·  По вертикали "+Math.round(config.floatingY()*100)+"%");
    }
}
