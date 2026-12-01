package tz.zamcan.gphone;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
import java.io.File;
import java.util.concurrent.*;

final class CallPortrait extends View {
    static final ExecutorService photos=Executors.newSingleThreadExecutor();
    static final android.util.LruCache<String,Bitmap> cache=new android.util.LruCache<>(3);
    final Paint paint=new Paint(3);
    final int tone,effect;
    final boolean moving, ringing;
    final String initial;
    Bitmap photo;
    CallPortrait(Context c,String number,String display,boolean ring,boolean animate){
        super(c);ringing=ring;
        int palette=Style.get(c,ring?"ringTheme":"callTheme",Style.themes.length);
        tone=palette==0?0xff54f398:Surface.mix(Style.accent[palette],-1,.57f);
        effect=Style.get(c,ring?"ringMotion":"callMotion",4);moving=animate;
        initial=display==null||display.isEmpty()||display.matches("[+0-9 ()-]+")?"":display.substring(0,display.offsetByCodePoints(0,1)).toUpperCase(java.util.Locale.ROOT);
        File f=Style.lookup(c,number);
        if(f.isFile()){
            String key=f.getAbsolutePath()+"/"+f.lastModified();photo=cache.get(key);
            if(photo==null)photos.execute(()->{Bitmap b=BitmapFactory.decodeFile(f.getPath());if(b!=null){cache.put(key,b);post(()->{photo=b;invalidate();});}});
        }
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    protected void onDraw(Canvas c){
        float w=getWidth(),h=getHeight(),x=w/2,y=h/2,r=Math.min(w,h)*(ringing?.31f:.30f);
        float t=moving&&ValueAnimator.areAnimatorsEnabled()?(SystemClock.uptimeMillis()%2400)/2400f:0;
        paint.setStyle(Paint.Style.FILL);
        float glow=r*1.62f;
        paint.setShader(new RadialGradient(x,y,glow,new int[]{Surface.mix(tone,0xff071415,.70f),0x00000000},null,Shader.TileMode.CLAMP));
        c.drawCircle(x,y,glow,paint);paint.setShader(null);
        paint.setColor(tone);paint.setStrokeWidth(3);paint.setStyle(Paint.Style.STROKE);
        if(effect==0){for(int i=0;i<3;i++){float phase=(t+i/3f)%1;paint.setAlpha((int)(100*(1-phase)));c.drawCircle(x,y,r*(1.12f+phase*.45f),paint);}}
        if(effect==1){for(int i=-9;i<=9;i++){float px=x+i*r*.34f;float length=r*(.25f+.7f*(float)Math.abs(Math.sin(6.28*t+i*.68)));c.drawLine(px,y-length,px,y+length,paint);}}
        if(effect==2){c.drawCircle(x,y,r*1.48f,paint);paint.setStyle(Paint.Style.FILL);double a=6.283*t;c.drawCircle(x+(float)Math.cos(a)*r*1.48f,y+(float)Math.sin(a)*r*1.48f,r*.13f,paint);}
        paint.setAlpha(255);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(2);
        c.drawCircle(x,y,r+4,paint);
        paint.setStyle(Paint.Style.FILL);paint.setColor(0xff254043);c.drawCircle(x,y,r,paint);
        if(photo!=null){Path path=new Path();path.addCircle(x,y,r,Path.Direction.CW);c.save();c.clipPath(path);int side=Math.min(photo.getWidth(),photo.getHeight()),l=(photo.getWidth()-side)/2,top=(photo.getHeight()-side)/2;
            c.drawBitmap(photo,new Rect(l,top,l+side,top+side),new RectF(x-r,y-r,x+r,y+r),paint);c.restore();}
        else{paint.setColor(tone);if(initial.isEmpty()){c.drawCircle(x,y-r*.26f,r*.28f,paint);c.drawRoundRect(x-r*.53f,y+r*.1f,x+r*.53f,y+r*.55f,r*.22f,r*.22f,paint);}else{paint.setTextAlign(Paint.Align.CENTER);paint.setTextSize(r);paint.setTypeface(Typeface.DEFAULT_BOLD);c.drawText(initial,x,y-(paint.ascent()+paint.descent())/2,paint);}}
        if(moving&&effect!=3&&ValueAnimator.areAnimatorsEnabled()&&isShown())postInvalidateDelayed(40);
    }
}
