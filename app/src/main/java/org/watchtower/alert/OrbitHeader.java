package org.watchtower.alert;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Atmospheric horizon behind the wordmark. Decorative only, no data markers. */
final class OrbitHeader extends Drawable {
    Bitmap orbit;
    OrbitHeader(android.content.Context c){
        try(java.io.InputStream stream=c.getAssets().open("orbit.jpg")){orbit=BitmapFactory.decodeStream(stream);}
        catch(Exception ignored){}
    }
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    @Override public void setAlpha(int alpha){p.setAlpha(alpha);}
    @Override public void setColorFilter(ColorFilter f){p.setColorFilter(f);}
    @Override public int getOpacity(){return PixelFormat.OPAQUE;}
    @Override public void draw(Canvas c){
        float w=getBounds().width(),h=getBounds().height();
        if(w<1||h<1)return;
        if(orbit!=null){
            p.setFilterBitmap(true);
            c.drawBitmap(orbit,null,getBounds(),p);return;
        }
        c.save();c.clipRect(0,0,w,h);c.drawColor(0xff040e1b);
        java.util.Random random=new java.util.Random(321);
        p.setStyle(Paint.Style.FILL);
        for(int i=0;i<110;i++){
            p.setColor(Color.argb(30+random.nextInt(135),166,229,255));
            c.drawCircle(w*(.4f+.6f*random.nextFloat()),h*random.nextFloat(),h*(.002f+random.nextFloat()*.006f),p);
        }
        float x=w*1.04f,y=h*3.7f,r=h*3.42f;
        p.setShader(new RadialGradient(x,y,r*1.16f,new int[]{0xff041423,0xff0d3654,0xff137c9d,
                0xff8afff4,0xb11abedd,0x331682d2,0x00093544},
                new float[]{0,.74f,.847f,.862f,.87f,.913f,1},Shader.TileMode.CLAMP));
        c.drawCircle(x,y,r*1.16f,p);p.setShader(null);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(h*.006f);
        for(int j=1;j<13;j++){
            p.setColor(0x4449cede);
            c.drawCircle(x,y,r-j*h*.066f,p);
            c.drawLine(x,y,x-r*(float)Math.sin(j*.075),y-r*(float)Math.cos(j*.075),p);
        }
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0,0,w,0,new int[]{0xff040e1b,0xcc040e1b,0x00040e1b},new float[]{0,.49f,.89f},Shader.TileMode.CLAMP));
        c.drawRect(0,0,w,h,p);p.setShader(null);c.restore();
    }
}
