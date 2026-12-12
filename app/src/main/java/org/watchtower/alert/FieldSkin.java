package org.watchtower.alert;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Native textured panel, deliberately low contrast behind readable text. */
final class FieldSkin extends Drawable {
    final int accent;final boolean terrain;final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    FieldSkin(int accent,boolean terrain){this.accent=accent;this.terrain=terrain;}
    @Override public void setAlpha(int a){p.setAlpha(a);}
    @Override public void setColorFilter(ColorFilter f){p.setColorFilter(f);}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    @Override public void draw(Canvas c){
        Rect b=getBounds();float w=b.width(),h=b.height();if(w<=0||h<=0)return;c.save();c.translate(b.left,b.top);
        float r=Math.min(18,Math.min(w,h)/5);RectF rect=new RectF(1,1,w-1,h-1);Path clip=new Path();clip.addRoundRect(rect,r,r,Path.Direction.CW);c.clipPath(clip);
        p.setStyle(Paint.Style.FILL);p.setShader(new LinearGradient(0,0,w,h,new int[]{0xff12313c,0xff091b25,0xff050e18},null,Shader.TileMode.CLAMP));c.drawRect(0,0,w,h,p);
        p.setShader(new RadialGradient(w*.92f,h*.18f,Math.max(w,h)*.65f,new int[]{(accent&0xffffff)|0x30000000,accent&0xffffff},null,Shader.TileMode.CLAMP));c.drawRect(0,0,w,h,p);p.setShader(null);
        if(terrain){
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1);p.setColor(0x245aadb1);
            for(int i=0;i<8;i++){float yy=h*(.32f+i*.09f);Path t=new Path();t.moveTo(w*.35f,yy+h*.12f);t.cubicTo(w*.58f,yy-h*.2f,w*.72f,yy+h*.19f,w,yy-h*.16f);c.drawPath(t,p);}
            p.setStyle(Paint.Style.FILL);
        }
        p.setShader(new LinearGradient(0,0,w,0,new int[]{accent,(accent&0xffffff)|0x10000000},null,Shader.TileMode.CLAMP));c.drawRect(0,0,w*.68f,2,p);p.setShader(null);c.restore();
        p.setColor((accent&0xffffff)|0x90000000);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.5f);c.drawRoundRect(b.left+1,b.top+1,b.right-1,b.bottom-1,r,r,p);p.setStyle(Paint.Style.FILL);
    }
}
