package com.ray.screenlens;

import android.app.Activity;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.util.function.*;
import static com.ray.screenlens.Ui.*;

abstract class SettingsPage extends Activity {
    Config config;
    FrameLayout root;
    LinearLayout page;
    ScrollView scroll;
    int d(float n) { return dp(this,n); }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        config = new Config(this);
        getWindow().setDecorFitsSystemWindows(false);
        root = new FrameLayout(this);
        root.setBackgroundColor(BGмяу);
        scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        page = column(this);
        page.setPadding(d(23),d(10),d(23),d(30));
        scroll.addView(page);
        root.addView(scroll);
        root.setOnApplyWindowInsetsListener((v,i)->{
            Insets b=i.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
            v.setPadding(b.left,b.top,b.right,b.bottom);
            return i;
        });
        setContentView(root);
    }

    @Override protected void onResume() { super.onResume(); ChatGptClient.signInNetwork.resumed(); LensService.setFloatingSettingsOpen(true); }
    @Override protected void onPause() { ChatGptClient.signInNetwork.paused(); LensService.setFloatingSettingsOpen(false); super.onPause(); }

    void open(Class<?> screen) { startActivity(new Intent(this,screen)); }
    void toast(String message) { Toast.makeText(this,message,Toast.LENGTH_SHORT).show(); }
    void copy(String name,String value) {
        getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText(name,value));
        toast("Скопировано");
    }
    void header(String title) {
        TextView back=text(this,"←   Назад",16,TEXTмяу,false);
        back.setGravity(Gravity.CENTER_VERTICAL);
        back.setMinHeight(d(48));
        back.setOnClickListener(v->finish());
        add(page,back,0);
        TextView h=text(this,title,32,TEXTмяу,false);
        h.setLetterSpacing(-.035f);
        add(page,h,12);
    }
    void section(LinearLayout p,String label) {
        TextView t=text(this,label.toUpperCase(java.util.Locale.ROOT),12,0xfff96062,true);
        t.setLetterSpacing(.12f);
        add(p,t,26);
    }
    TextView hint(LinearLayout p,String message) {
        TextView t=text(this,message,15,0xffbcbcbc,false);
        t.setLineSpacing(d(2),1);
        add(p,t,9);
        return t;
    }
    void rule(LinearLayout p) {
        View line=new View(this);
        line.setBackgroundColor(0xff292929);
        p.addView(line,-1,Math.max(1,d(.55f)));
    }
    LinearLayout horizontal() {
        LinearLayout row=new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        return row;
    }
    class Row extends LinearLayout {
        TextView title, detail, end;
        Row(String label,String desc,String symbol,Runnable click) {
            super(SettingsPage.this);
            setGravity(Gravity.CENTER_VERTICAL);
            setMinimumHeight(d(64));
            setPadding(0,d(14),0,d(14));
            if(symbol!=null) {
                View icon=new Glyph(symbol);
                LayoutParams lp=new LayoutParams(d(26),d(26));
                lp.rightMargin=d(17);
                addView(icon,lp);
            }
            LinearLayout labels=column(getContext());
            addView(labels,new LayoutParams(0,-2,1));
            title=text(getContext(),label,18,TEXTмяу,true);
            add(labels,title,0);
            detail=text(getContext(),"",14,0xffb8b8b8,false);
            add(labels,detail,3);
            describe(desc);
            end=text(getContext(),"›",25,MUTEDмяу,false);
            end.setGravity(Gravity.CENTER);
            addView(end,d(30),-2);
            setBackground(new RippleDrawable(ColorStateList.valueOf(0x33ffffff),null,bg(getContext(),Color.WHITE,12)));
            setOnClickListener(v->click.run());
        }
        void describe(String desc) {
            detail.setText(desc);
            detail.setVisibility(desc.isEmpty()?GONE:VISIBLE);
        }
        void select(boolean yes) {
            end.setText(yes?"✓":"○");
            end.setTextColor(yes?0xffff5458:0xff707070);
            setSelected(yes);
        }
    }
    Row row(LinearLayout p,String title,String desc,String symbol,Runnable click) {
        Row r=new Row(title,desc,symbol,click);
        add(p,r,0);
        return r;
    }
    void toggle(String name,boolean initial,Consumer<Boolean> change) {
        // A real checkable control keeps TalkBack and keyboard support.
        ToggleButton t=new ToggleButton(this) {
            float fraction=initial?1:0;
            android.animation.ValueAnimator animator;
            final android.animation.ArgbEvaluator colors=new android.animation.ArgbEvaluator();
            Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas c) {
                float y=getHeight()/2f;
                brush.setColor((int)colors.evaluate(fraction,0xff414144,ACCENTмяу));
                c.drawRoundRect(0,y-d(15.5f),getWidth(),y+d(15.5f),d(16),d(16),brush);
                brush.setColor(Color.WHITE);
                c.drawCircle(d(15.5f)+(getWidth()-d(31))*fraction,y,d(13),brush);
            }
            @Override public void setChecked(boolean checked) {
                super.setChecked(checked);
                if(!isLaidOut()){fraction=checked?1:0;return;}
                if(animator!=null) animator.cancel();
                animator=android.animation.ValueAnimator.ofFloat(fraction,checked?1:0);
                animator.setDuration(180);
                animator.addUpdateListener(a->{fraction=(float)a.getAnimatedValue();invalidate();});
                animator.start();
            }
        };
        t.setBackground(null); t.setStateListAnimator(null);
        t.setTextOn(""); t.setTextOff(""); t.setContentDescription(name);
        t.setChecked(initial);
        t.setOnCheckedChangeListener((v,b)->change.accept(b));
        LinearLayout line=horizontal();
        line.addView(text(this,name,18,TEXTмяу,true),new LinearLayout.LayoutParams(0,-2,1));
        line.addView(t,d(51),d(48));
        line.setOnClickListener(v->t.performClick());
        add(page,line,24);
    }
    SeekBar slider(LinearLayout p,String title,int min,int max,int value,IntFunction<String> format,IntConsumer change) {
        LinearLayout line=horizontal();
        TextView label=text(this,format.apply(value),16,TEXTмяу,true);
        line.addView(text(this,title,17,TEXTмяу,false),new LinearLayout.LayoutParams(0,-2,1));
        line.addView(label);
        add(p,line,24);
        SeekBar bar=new SeekBar(this);
        bar.setMin(min); bar.setMax(max); bar.setProgress(value);
        bar.setContentDescription(title);
        bar.setMinimumHeight(d(48));
        bar.setThumbTintList(ColorStateList.valueOf(Color.WHITE));
        bar.setProgressTintList(ColorStateList.valueOf(ACCENTмяу));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar b,int n,boolean user) {
                label.setText(format.apply(n));
                if(user) change.accept(n);
            }
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){}
        });
        add(p,bar,3);
        return bar;
    }

    class Glyph extends View {
        final String kind;
        final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
        Glyph(String kind){super(SettingsPage.this);this.kind=kind;}
        @Override protected void onDraw(Canvas c) {
            c.scale(getWidth()/26f,getHeight()/26f);
            pen.setColor(0xffeeeeee); pen.setStyle(Paint.Style.STROKE);
            pen.setStrokeWidth(1.65f); pen.setStrokeCap(Paint.Cap.ROUND);
            switch(kind) {
                case "answer":
                    c.drawRoundRect(2,4,24,22,5,5,pen);
                    c.drawLines(new float[]{7,11,19,11,7,15,15,15},pen);break;
                case "model":
                    for(int i=0;i<3;i++){c.drawOval(2,8,24,18,pen);c.rotate(60,13,13);}break;
                case "key":
                    c.drawRoundRect(5,2,21,24,4,4,pen);
                    c.drawLines(new float[]{2,8,2,13,11,20,15,20},pen);break;
                case "button":
                    c.drawCircle(13,13,10,pen); c.drawCircle(13,13,4,pen);break;
                case "prompt":
                    c.drawLines(new float[]{3,6,23,6,3,13,19,13,3,20,13,20},pen);break;
                case "info":
                    c.drawCircle(13,13,10,pen);c.drawLine(13,12,13,18,pen);c.drawPoint(13,8,pen);break;
            }
        }
    }
}
