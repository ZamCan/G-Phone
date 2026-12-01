package tz.zamcan.gphone;

import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;

abstract class Surface extends Activity {
    int ink=0xff102d32, muted=0xff53696e, teal=0xff00685e, pale=0xffe9f3f0, white=-1;
    LinearLayout root;
    int dp(float n){return (int)(getResources().getDisplayMetrics().density*n+.5f);}
    void page(){
        int palette=Style.get(this,"dialTheme",Style.themes.length);teal=Style.accent[palette];pale=Style.light[palette];
        root=column();root.setBackgroundColor(0xfff9fcfb);setContentView(root);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        if(Build.VERSION.SDK_INT>=35) root.setOnApplyWindowInsetsListener((v,i)->{
            android.graphics.Insets b=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
            v.setPadding(dp(16)+b.left,b.top+dp(8),dp(16)+b.right,b.bottom+dp(6));return i;});
        else root.setPadding(dp(16),dp(8),dp(16),dp(6));
        getWindow().setStatusBarColor(0xfff9fcfb);getWindow().setNavigationBarColor(0xfff9fcfb);
    }
    LinearLayout column(){LinearLayout x=new LinearLayout(this);x.setOrientation(1);return x;}
    LinearLayout row(LinearLayout parent){LinearLayout x=new LinearLayout(this);x.setGravity(Gravity.CENTER_VERTICAL);parent.addView(x,-1,-2);return x;}
    TextView label(String s,int size){TextView x=new TextView(this);x.setText(s);x.setTextColor(ink);x.setTextSize(size);x.setGravity(19);x.setPadding(dp(6),dp(4),dp(6),dp(4));return x;}
    void title(String s){TextView t=label(s,30);t.setTypeface(Typeface.DEFAULT,1);root.addView(t);}
    Button button(LinearLayout parent,String name,Runnable tap,boolean fill){
        Button b=new Button(this);b.setAllCaps(false);b.setText(name);b.setTextSize(15);b.setTextColor(fill?white:ink);b.setMinWidth(0);b.setMinimumWidth(0);b.setPadding(dp(3),0,dp(3),0);
        GradientDrawable g=new GradientDrawable();g.setCornerRadius(dp(15));g.setColors(new int[]{mix(fill?teal:pale,white,fill?.13f:.45f),fill?teal:pale,mix(fill?teal:pale,ink,.09f)});
        g.setOrientation(GradientDrawable.Orientation.TOP_BOTTOM);g.setStroke(dp(1),mix(fill?teal:pale,ink,.12f));b.setElevation(dp(2));
        b.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x33558888),g,null));
        boolean horiz=parent.getOrientation()==0;
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(horiz?0:-1,dp(48),horiz?1:0);p.setMargins(dp(2),dp(2),dp(2),dp(2));parent.addView(b,p);b.setOnClickListener(v->tap.run());return b;
    }
    static int mix(int a,int b,float t){return android.graphics.Color.rgb((int)(((a>>16)&255)*(1-t)+((b>>16)&255)*t),(int)(((a>>8)&255)*(1-t)+((b>>8)&255)*t),(int)((a&255)*(1-t)+(b&255)*t));}
    void toast(String s){Toast.makeText(this,s,0).show();}
}
