package tz.zamcan.gphone;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Paints the keypad materials at the native control size. */
final class DialerMaterial extends Drawable {
    static final int[][] THEMES = {
        {0xff030507, 0xff334351, 0xff91c4ec, 0xff25e857},
        {0xff140421, 0xff592186, 0xffd581ff, 0xffa52cf0},
        {0xff141a24, 0xff576472, 0xffe4efff, 0xff2de55b},
        {0xff2a0500, 0xff802305, 0xffffa143, 0xff30e953}
    };
    static final String[] NAMES = {"Glossy Dark","Amethyst Crystal","Titanium","Glossy Sunset"};
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int[] colors;
    private final boolean background, call;
    private final float radius;

    DialerMaterial(int[] colors, boolean background, boolean call, float radius) {
        this.colors=colors;
        this.background=background;
        this.call=call;
        this.radius=radius;
    }

    @Override public void draw(Canvas canvas) {
        RectF bounds=new RectF(getBounds());
        float w=bounds.width(), h=bounds.height();
        if(w<=0 || h<=0)return;
        canvas.save();
        canvas.translate(bounds.left,bounds.top);
        if(background)drawBackdrop(canvas,w,h);
        else drawKey(canvas,w,h);
        canvas.restore();
    }

    private void drawBackdrop(Canvas canvas,float w,float h) {
        paint.setShader(new LinearGradient(0,0,w,h,colors[1],colors[0],Shader.TileMode.CLAMP));
        canvas.drawRect(0,0,w,h,paint);
        Path sweep=new Path();
        sweep.moveTo(0,h*.28f);
        sweep.cubicTo(w*.18f,h*.07f,w*.63f,h*.24f,w,0);
        sweep.lineTo(w,h*.19f);
        sweep.cubicTo(w*.62f,h*.35f,w*.24f,h*.14f,0,h*.45f);
        sweep.close();
        paint.setShader(new LinearGradient(0,h*.08f,w,h*.35f,
            new int[]{colors[2],colors[0],colors[1]},null,Shader.TileMode.CLAMP));
        canvas.drawPath(sweep,paint);
        if(colors==THEMES[1] || colors[3]==THEMES[1][3]) {
            drawCrystal(canvas,w*.11f,h*.29f,w*.23f);
            drawCrystal(canvas,w*.92f,h*.32f,w*.28f);
            drawCrystal(canvas,w*.06f,h*.73f,w*.14f);
            drawCrystal(canvas,w*.95f,h*.81f,w*.16f);
        } else if(colors==THEMES[3] || colors[3]==THEMES[3][3]) {
            float sunX=w*.77f,sunY=h*.13f,sunRadius=w*.11f;
            paint.setShader(new RadialGradient(sunX,sunY,sunRadius*2,
                new int[]{0xffffcf59,0xffff7633,0x00ff4100},null,Shader.TileMode.CLAMP));
            canvas.drawCircle(sunX,sunY,sunRadius*2,paint);
            paint.setShader(new LinearGradient(0,sunY-sunRadius,0,sunY+sunRadius,
                0xffffea85,0xffff7500,Shader.TileMode.CLAMP));
            canvas.drawCircle(sunX,sunY,sunRadius,paint);
        }
        paint.setShader(new RadialGradient(w*.5f,h*.9f,w*.74f,
            new int[]{Surface.mix(colors[1],colors[2],.38f),0x00000000},null,Shader.TileMode.CLAMP));
        canvas.drawRect(0,0,w,h,paint);
        paint.setShader(null);
    }

    private void drawCrystal(Canvas canvas,float x,float y,float size) {
        Path crystal=new Path();
        crystal.moveTo(x-size*.46f,y);
        crystal.lineTo(x-size*.34f,y-size*.74f);
        crystal.lineTo(x+size*.13f,y-size);
        crystal.lineTo(x+size*.50f,y-size*.53f);
        crystal.lineTo(x+size*.32f,y+size*.35f);
        crystal.close();
        paint.setShader(new LinearGradient(x-size*.5f,y-size,x+size*.5f,y+size*.35f,
            new int[]{0xff4d1677,0xffae56e3,0xff29103e},null,Shader.TileMode.CLAMP));
        canvas.drawPath(crystal,paint);
        Path facet=new Path();
        facet.moveTo(x-size*.34f,y-size*.74f);
        facet.lineTo(x+size*.05f,y-size*.56f);
        facet.lineTo(x+size*.32f,y+size*.35f);
        facet.lineTo(x-size*.46f,y);
        facet.close();
        paint.setShader(new LinearGradient(x,y-size,x,y+size*.35f,0xff8c43cb,0xff1c082b,Shader.TileMode.CLAMP));
        canvas.drawPath(facet,paint);
    }

    private void drawKey(Canvas canvas,float w,float h) {
        int light=call?colors[3]:colors[2];
        int mid=call?Surface.mix(light,colors[0],.50f):colors[1];
        float round=Math.min(radius,Math.min(w,h)*.5f);
        RectF face=new RectF(1,1,w-1,h-1);
        paint.setShader(new LinearGradient(0,0,w,h,new int[]{light,Surface.mix(mid,colors[0],.7f),light},new float[]{0,.53f,1},Shader.TileMode.CLAMP));
        canvas.drawRoundRect(face,round,round,paint);
        float inset=Math.max(2,h*.045f);
        face.inset(inset,inset);
        float inner=Math.max(0,round-inset);
        paint.setShader(new LinearGradient(0,0,0,h,
            new int[]{Surface.mix(mid,light,.55f),mid,Surface.mix(mid,colors[0],.58f),colors[0],Surface.mix(mid,light,.3f)},
            new float[]{0,.19f,.45f,.81f,1},Shader.TileMode.CLAMP));
        canvas.drawRoundRect(face,inner,inner,paint);
        canvas.save();
        Path clip=new Path();clip.addRoundRect(face,inner,inner,Path.Direction.CW);canvas.clipPath(clip);
        paint.setShader(new RadialGradient(w*.28f,h*.04f,w*.74f,new int[]{0x55ffffff,0x12ffffff,0x00ffffff},new float[]{0,.35f,1},Shader.TileMode.CLAMP));
        canvas.drawRect(face,paint);
        paint.setShader(new LinearGradient(0,h*.72f,0,h,new int[]{0x00000000,0x66000000},null,Shader.TileMode.CLAMP));
        canvas.drawRect(face,paint);
        canvas.restore();
        paint.setShader(null);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(Math.max(1,h*.012f));
        paint.setColor(0x35ffffff);canvas.drawRoundRect(face,inner,inner,paint);paint.setStyle(Paint.Style.FILL);paint.setColor(Color.WHITE);
    }

    @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); }
    @Override public void setColorFilter(ColorFilter filter) { paint.setColorFilter(filter); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
