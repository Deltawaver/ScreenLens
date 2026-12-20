package com.ray.screenlens;

import android.graphics.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import static com.ray.screenlens.Ui.*;

public final class PositionActivity extends SettingsPage {
    private float x,y;
    private int side,margin;
    private FloatingButtonIcon icon;
    private LinearLayout actions;
    private FrameLayout field;
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        root.removeAllViews();
        x=state==null?config.floatingX():state.getFloat("x");
        y=state==null?config.floatingY():state.getFloat("y");
        side=d(config.floatingSize());margin=d(4);
        field=new FrameLayout(this){
            final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas c){
                ink.setColor(0xff343434);
                for(int i=getWidth()/2%d(22);i<getWidth();i+=d(22))
                    for(int j=getHeight()/2%d(22);j<getHeight();j+=d(22)) c.drawCircle(i,j,d(1),ink);
            }
        };
        field.setWillNotDraw(false);
        root.addView(field);
        actions=column(this);
        int p=d(18);
        actions.setPadding(p,p,p,p);
        actions.setBackground(bg(this,0xff151515,24));
        add(actions,text(this,"Положение кнопки",22,TEXTмяу,true),0);
        hint(actions,"Касание выбирает место. Пунктир можно перетащить.");
        LinearLayout line=horizontal();
        Button cancel=button(this,"Отмена",false),save=button(this,"Готово",true);
        cancel.setOnClickListener(v->finish());
        save.setOnClickListener(v->{config.setFloatingPosition(x,y);finish();});
        line.addView(cancel,new LinearLayout.LayoutParams(0,-2,1));
        line.addView(new View(this),d(10),1);
        line.addView(save,new LinearLayout.LayoutParams(0,-2,1));
        add(actions,line,14);
        field.addView(actions,new FrameLayout.LayoutParams(-2,-2));
        icon=new FloatingButtonIcon(this,true);
        icon.setOpacity(config.floatingOpacity());
        field.addView(icon,side,side);
        field.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->place(true));
        field.setOnTouchListener(new View.OnTouchListener(){
            float dx,dy;
            public boolean onTouch(View v,MotionEvent e){
                float px=e.getX(),py=e.getY();
                if(e.getActionMasked()==MotionEvent.ACTION_DOWN){
                    dx=px-icon.getX();dy=py-icon.getY();
                    if(dx<0||dy<0||dx>side||dy>side)dx=dy=side/2f;
                }
                x=clamp((px-dx-margin)/range(field.getWidth()));
                y=clamp((py-dy-margin)/range(field.getHeight()));
                place(e.getActionMasked()!=MotionEvent.ACTION_MOVE);
                return true;
            }
        });
    }
    private int range(int length){return Math.max(1,length-side-2*margin);}
    private float clamp(float n){return Math.min(1,Math.max(0,n));}
    private void place(boolean dock){
        icon.setX(margin+Math.round(x*range(field.getWidth())));
        icon.setY(margin+Math.round(y*range(field.getHeight())));
        if(!dock)return;
        FrameLayout.LayoutParams lp=(FrameLayout.LayoutParams)actions.getLayoutParams();
        boolean wide=field.getWidth()>field.getHeight();
        int gravity=wide?(Gravity.CENTER_VERTICAL|(x>.5f?Gravity.LEFT:Gravity.RIGHT)):
            Gravity.CENTER_HORIZONTAL|(y>.5f?Gravity.TOP:Gravity.BOTTOM);
        int width=Math.min(d(350),wide?field.getWidth()/2-d(20):field.getWidth()-d(36));
        if(lp.gravity==gravity&&lp.width==width)return;
        lp.gravity=gravity;lp.width=width;
        lp.setMargins(d(10),d(14),d(10),d(14));
        actions.setLayoutParams(lp);
    }
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putFloat("x",x);b.putFloat("y",y);}
}
