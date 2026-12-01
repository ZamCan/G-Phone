package tz.zamcan.gphone;

import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;

abstract class Surface extends Activity {
    int ink=0xfff5f9f8, muted=0xffb4c5c7, teal=0xff56efa1, pale=0xff202e31, white=-1;
    LinearLayout root;
    int dp(float n){return (int)(getResources().getDisplayMetrics().density*n+.5f);}
    void page(){
        int palette=Style.get(this,"dialTheme",Style.themes.length);teal=highlight(palette);
        root=column();root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{mix(0xff081417,teal,.16f),0xff0d1517,0xff071112}));setContentView(root);
        getWindow().getDecorView().setSystemUiVisibility(0);
        if(Build.VERSION.SDK_INT>=35) root.setOnApplyWindowInsetsListener((v,i)->{
            android.graphics.Insets b=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
            v.setPadding(dp(16)+b.left,b.top+dp(8),dp(16)+b.right,b.bottom+dp(6));return i;});
        else root.setPadding(dp(16),dp(8),dp(16),dp(6));
        getWindow().setStatusBarColor(0xff0d1517);getWindow().setNavigationBarColor(0xff0d1517);
    }
    LinearLayout column(){LinearLayout x=new LinearLayout(this);x.setOrientation(1);return x;}
    LinearLayout row(LinearLayout parent){LinearLayout x=new LinearLayout(this);x.setGravity(Gravity.CENTER_VERTICAL);parent.addView(x,-1,-2);return x;}
    TextView label(String s,int size){TextView x=new TextView(this);x.setText(s);x.setTextColor(ink);x.setTextSize(size);x.setGravity(19);x.setPadding(dp(6),dp(4),dp(6),dp(4));return x;}
    void title(String s){TextView t=label(s,30);t.setTypeface(Typeface.DEFAULT,1);root.addView(t);}
    Button button(LinearLayout parent,String name,Runnable tap,boolean fill){
        Button b=new Button(this);b.setAllCaps(false);b.setText(name);b.setTextSize(15);b.setTextColor(fill?0xff041911:ink);b.setMinWidth(0);b.setMinimumWidth(0);b.setPadding(dp(3),0,dp(3),0);
        b.setBackground(tile(fill?teal:pale,16));
        b.setElevation(dp(3));
        animatePress(b);
        boolean horiz=parent.getOrientation()==0;
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(horiz?0:-1,dp(48),horiz?1:0);p.setMargins(dp(2),dp(2),dp(2),dp(2));parent.addView(b,p);b.setOnClickListener(v->tap.run());return b;
    }
    int highlight(int palette){
        return palette==0?0xff54f398:mix(Style.accent[palette],white,.57f);
    }
    Drawable tile(int color,int radius){
        GradientDrawable shape=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{mix(color,white,.11f),color,mix(color,0xff000000,.30f)});
        shape.setCornerRadius(dp(radius));
        shape.setStroke(dp(1),mix(color,white,.24f));
        return new RippleDrawable(android.content.res.ColorStateList.valueOf(0x44ffffff),shape,null);
    }
    void animatePress(View view){
        android.animation.StateListAnimator states=new android.animation.StateListAnimator();
        states.addState(new int[]{android.R.attr.state_pressed},pressScale(view,.95f,85));
        states.addState(new int[]{},pressScale(view,1f,140));
        view.setStateListAnimator(states);
    }
    private android.animation.ObjectAnimator pressScale(View view,float scale,long duration){
        return android.animation.ObjectAnimator.ofPropertyValuesHolder(view,
            android.animation.PropertyValuesHolder.ofFloat(View.SCALE_X,scale),
            android.animation.PropertyValuesHolder.ofFloat(View.SCALE_Y,scale)).setDuration(duration);
    }
    void input(EditText field){
        field.setTextColor(ink);
        field.setHintTextColor(muted);
        field.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff526467));
    }
    void icon(TextView view,int id,int tint,int size){
        Drawable graphic=getDrawable(id).mutate();
        graphic.setTint(tint);
        graphic.setBounds(0,0,dp(size),dp(size));
        view.setCompoundDrawables(null,graphic,null,null);
        view.setCompoundDrawablePadding(dp(4));
    }
    static int mix(int a,int b,float t){return android.graphics.Color.rgb((int)(((a>>16)&255)*(1-t)+((b>>16)&255)*t),(int)(((a>>8)&255)*(1-t)+((b>>8)&255)*t),(int)((a&255)*(1-t)+(b&255)*t));}
    void toast(String s){Toast.makeText(this,s,0).show();}
}
