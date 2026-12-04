package tz.zamcan.gphone;

import android.graphics.drawable.*;
import android.content.res.ColorStateList;
import android.view.*;
import android.widget.*;

final class CallActions {
    static void add(Surface app,LinearLayout body,boolean ringing,Runnable answer,Runnable end){
        int style=Style.get(app,"controlStyle",3);
        boolean circles=ringing&&style==0;
        LinearLayout group=circles?app.row(body):app.column();
        if(!circles){body.addView(group,-1,-2);group.setGravity(Gravity.CENTER_HORIZONTAL);}
        if(ringing)addAction(app,group,style,"Answer",true,answer);
        addAction(app,group,style,ringing?"Decline":"End call",false,end);
    }
    static void addAction(Surface app,LinearLayout group,int style,String name,boolean positive,Runnable action){
        int color=positive?0xff13884d:0xffba263a;
        if(style==2){
            group.addView(app.label("Slide to "+name.toLowerCase(java.util.Locale.ROOT),15));
            SeekBar slider=new SeekBar(app);slider.setMax(100);slider.setProgressTintList(ColorStateList.valueOf(color));slider.setThumbTintList(ColorStateList.valueOf(color));
            slider.setContentDescription("Slide to "+name);group.addView(slider,-1,app.dp(48));
            slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
                public void onStartTrackingTouch(SeekBar s){}
                public void onStopTrackingTouch(SeekBar s){s.setProgress(0);}
                public void onProgressChanged(SeekBar s,int p,boolean user){if(user&&p>=92&&s.isEnabled()){s.setEnabled(false);action.run();}}
            });return;
        }
        Button b=app.button(group,name,action,true);
        int[] material={app.mix(color,0xff000000,.72f),color,app.mix(color,0xffffffff,.44f),color};
        b.setBackground(new DialerMaterial(material,false,true,app.dp(48)));
        b.setTextColor(app.white);
        b.getLayoutParams().height=app.dp(58);
        app.icon(b,positive?android.R.drawable.ic_menu_call:R.drawable.call_end,app.white,24);
        if(style==0){LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(app.dp(84),app.dp(84));params.setMargins(app.dp(12),app.dp(8),app.dp(12),app.dp(6));b.setLayoutParams(params);group.setGravity(Gravity.CENTER);}
    }
}
