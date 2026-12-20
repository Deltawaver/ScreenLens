package com.ray.screenlens;

import android.os.Bundle;
import android.view.*;
import android.widget.*;
import static com.ray.screenlens.Ui.*;

public final class AppearanceSettings extends SettingsPage {
    private static final String SAMPLE="Венера — самая горячая планета Солнечной системы. Её плотная атмосфера удерживает тепло.";
    private LinearLayout options, controls;
    private TextView description,gesture;
    private View example;
    private boolean light;
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        header("Вид ответа");
        options=horizontal();
        options.setBackground(bg(this,0xff303030,26));
        options.setPadding(d(4),d(4),d(4),d(4));
        for(String label:new String[]{"Карточка","Ghost"}){
            TextView item=text(this,label,16,TEXTмяу,true);
            item.setGravity(Gravity.CENTER);
            item.setOnClickListener(v->{config.setGhostMode(label.equals("Ghost"));showMode();});
            options.addView(item,new LinearLayout.LayoutParams(0,d(44),1));
        }
        add(page,options,26);
        description=hint(page,"");
        controls=column(this);
        add(page,controls,0);
        slider(controls,"Размер текста",Config.GHOST_MIN_SP,Config.GHOST_MAX_SP,config.ghostFontSize(),
            n->n+" sp",n->{config.setGhostFontSize(n);preview();});
        toggle("Светлый фон примера",false,on->{
            light=on;
            root.setBackgroundColor(on?0xfff5f4ef:BGмяу);
            recolor(page);
            int lightBars=WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            getWindow().getInsetsController().setSystemBarsAppearance(on?lightBars:0,lightBars);
            preview();
        });
        gesture=hint(page,"");
        TextView again=text(this,"Показать пример ещё раз  ↘",16,0xffff6165,true);
        again.setMinHeight(d(50));again.setGravity(Gravity.CENTER_VERTICAL);
        again.setOnClickListener(v->preview());
        add(page,again,8);
        showMode();
    }
    private void recolor(View v){
        if(v==options || v instanceof ToggleButton)return;
        if(v instanceof SeekBar){
            SeekBar bar=(SeekBar)v;
            bar.setThumbTintList(android.content.res.ColorStateList.valueOf(light?0xff191919:0xffffffff));
            bar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(light?0xffb8b8b8:0xff454545));
        }
        if(v instanceof TextView) ((TextView)v).setTextColor(light?0xff181818:TEXTмяу);
        if(v instanceof ViewGroup){
            ViewGroup group=(ViewGroup)v;
            for(int i=0;i<group.getChildCount();i++)recolor(group.getChildAt(i));
        }
    }
    private void showMode(){
        boolean ghost=config.ghostMode();
        for(int i=0;i<2;i++){
            TextView item=(TextView)options.getChildAt(i);
            boolean selected=(i==1)==ghost;
            item.setSelected(selected);
            item.setBackground(selected?bg(this,TEXTмяу,23):null);
            item.setTextColor(selected?BGмяу:TEXTмяу);
        }
        description.setText(ghost?"Только текст у нижнего края. Цвет подстраивается под фон приложения.":"Ответ в тёмной карточке поверх приложения.");
        gesture.setText(ghost?"Нажатие на текст или свайп для закрытия.":"Свайп или крестик для закрытия.");
        controls.setVisibility(ghost?View.VISIBLE:View.GONE);
        preview();
    }
    private void dismiss(){ if(example!=null) root.removeView(example); example=null; }
    private void preview(){
        dismiss();
        boolean ghost=config.ghostMode();
        if(ghost){
            TextView t=GhostText.create(this,SAMPLE,config.ghostFontSize());
            GhostText.applyColor(t,GhostText.foreground(light?0xfff5f4ef:BGмяу));
            t.setOnClickListener(v->dismiss());
            t.setOnTouchListener(new View.OnTouchListener(){
                float x,y;
                public boolean onTouch(View v,MotionEvent e){
                    if(e.getActionMasked()==0){x=e.getX();y=e.getY();}
                    if(e.getActionMasked()==1 && Math.hypot(e.getX()-x,e.getY()-y)>d(28)){dismiss();return true;}
                    return false;
                }
            });
            example=t;
        }else example=ResponseCard.create(this,SAMPLE,false,false,this::dismiss);
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(ghost?-2:-1,-2,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
        lp.setMargins(d(12),0,d(12),d(ghost?6:44));
        root.addView(example,lp);
        example.setTranslationY(d(8));
        example.animate().translationY(0).setDuration(140).start();
        example.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->page.setPadding(d(23),d(10),d(23),b-t+d(65)));
    }
}
