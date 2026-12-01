package tz.zamcan.gphone;

import android.graphics.drawable.*;
import android.content.res.ColorStateList;
import android.view.*;
import android.widget.*;

final class CallActions {
    static void add(Surface app,LinearLayout body,boolean ringing,Runnable answer,Runnable end){
        int style=Style.get(app,"controlStyle",3);
        LinearLayout group=style==0?app.row(body):app.column();
        if(style!=0)body.addView(group);
        if(ringing)addAction(app,group,style,"Answer",true,answer);
        addAction(app,group,style,ringing?"Decline":"End call",false,end);
    }
    static void addAction(Surface app,LinearLayout group,int style,String name,boolean positive,Runnable action){
        int color=positive?0xff167348:0xffae3038;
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
        GradientDrawable bg=new GradientDrawable();bg.setColor(color);bg.setCornerRadius(app.dp(style==0?48:12));
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x66ffffff),bg,null));
        if(style==0){LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(app.dp(84),app.dp(84));params.setMargins(app.dp(8),app.dp(6),app.dp(8),app.dp(6));b.setLayoutParams(params);group.setGravity(Gravity.CENTER);}
    }
}
