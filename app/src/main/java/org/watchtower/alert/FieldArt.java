package org.watchtower.alert;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Offline vector artwork, drawn at device resolution. No remote assets or fabricated telemetry. */
final class FieldArt extends Drawable {
    final String kind; final int color, size; final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    FieldArt(String kind,int color,int size){this.kind=kind;this.color=color;this.size=size;}
    @Override public int getIntrinsicWidth(){return size;}
    @Override public int getIntrinsicHeight(){return size;}
    @Override public void setAlpha(int a){p.setAlpha(a);invalidateSelf();}
    @Override public void setColorFilter(ColorFilter f){p.setColorFilter(f);invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    void line(Canvas c,float a,float b,float d,float e){c.drawLine(a,b,d,e,p);}
    void path(Canvas c,float... xy){Path t=new Path();t.moveTo(xy[0],xy[1]);for(int i=2;i<xy.length;i+=2)t.lineTo(xy[i],xy[i+1]);c.drawPath(t,p);}
    @Override public void draw(Canvas c){
        Rect b=getBounds();c.save();c.translate(b.left,b.top);c.scale(b.width()/32f,b.height()/32f);
        p.setStyle(Paint.Style.FILL);p.setShader(new RadialGradient(16,16,16,new int[]{(color&0xffffff)|0x38000000,color&0xffffff},null,Shader.TileMode.CLAMP));c.drawCircle(16,16,16,p);p.setShader(null);
        p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.8f);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
        switch(kind){
        case "Safety":path(c,16,3,27,7,26,18,23,24,16,29,9,24,6,18,5,7,16,3);line(c,16,10,16,17);c.drawCircle(16,21,.75f,p);break;
        case "Factory":path(c,3,27,4,6,9,6,10,17,19,11,19,17,28,11,28,27,3,27);for(int x=9;x<25;x+=6)line(c,x,22,x+2,22);break;
        case "Conflict":path(c,16,3,29,27,3,27,16,3);line(c,16,11,16,18);c.drawCircle(16,22,.7f,p);break;
        case "People":c.drawCircle(15,10,5,p);c.drawArc(5,18,25,36,180,180,false,p);c.drawArc(18,6,26,14,-90,180,false,p);c.drawArc(17,18,30,33,-90,90,false,p);break;
        case "Transport":c.drawRoundRect(6,4,26,25,5,5,p);line(c,6,15,26,15);line(c,11,25,7,29);line(c,21,25,25,29);c.drawCircle(11,20,1,p);c.drawCircle(21,20,1,p);break;
        case "Recalls":path(c,3,10,16,4,29,10,16,16,3,10,3,23,16,29,29,23,29,10);line(c,16,16,16,29);break;
        case "Home":path(c,4,14,16,4,28,14);path(c,8,12,8,27,24,27,24,12);path(c,13,27,13,19,19,19,19,27);break;
        case "Map":path(c,4,7,12,4,20,7,28,4,28,25,20,28,12,25,4,28,4,7);line(c,12,4,12,25);line(c,20,7,20,28);break;
        case "Alerts":path(c,6,23,9,19,9,12,11,7,16,5,21,7,23,12,23,19,26,23,6,23);c.drawArc(12,23,20,29,0,180,false,p);break;
        case "History":case "Cyber":path(c,4,11,16,4,28,11,16,18,4,11);path(c,4,17,16,24,28,17);path(c,4,23,16,30,28,23);break;
        case "Settings":c.drawCircle(16,16,9,p);c.drawCircle(16,16,3.5f,p);for(int i=0;i<8;i++){double a=i*Math.PI/4;line(c,16+10*(float)Math.cos(a),16+10*(float)Math.sin(a),16+14*(float)Math.cos(a),16+14*(float)Math.sin(a));}break;
        case "Fire":case "Fires":path(c,16,3,20,11,24,9,27,17,26,24,21,28,11,28,6,23,6,17,12,8,13,16,16,3);path(c,11,26,12,21,17,16,21,24,19,28);break;
        case "Blackout":path(c,18,3,7,18,15,18,13,29,25,13,17,13,18,3);break;
        case "First aid":case "Health":path(c,12,5,20,5,20,12,27,12,27,20,20,20,20,27,12,27,12,20,5,20,5,12,12,12,12,5);break;
        case "Water":case "Floods / tsunami":path(c,16,3,7,16,6,21,9,26,16,29,23,26,26,21,25,16,16,3);c.drawArc(10,17,22,25,30,110,false,p);break;
        case "Shelter":case "Volcanoes":path(c,3,27,16,5,29,27,3,27);path(c,11,27,16,18,21,27);break;
        case "Earthquakes":path(c,2,16,8,16,11,9,15,25,19,5,23,16,30,16);break;
        case "Storms":c.drawArc(4,4,28,28,15,290,false,p);c.drawArc(9,9,23,23,195,285,false,p);c.drawCircle(16,16,2,p);break;
        case "SOS":c.drawCircle(16,11,2,p);path(c,7,28,16,13,25,28,7,28);c.drawArc(8,3,24,19,205,130,false,p);c.drawArc(2,-3,30,25,205,130,false,p);break;
        case "Manual":path(c,16,8,9,4,3,5,3,25,9,24,16,28,23,24,29,25,29,5,23,4,16,8,16,28);break;
        case "Compass":c.drawCircle(16,16,13,p);path(c,21,7,18,18,11,25,14,14,21,7);break;
        default:c.drawCircle(16,16,12,p);line(c,16,8,16,17);c.drawCircle(16,23,1,p);
        }
        p.setStyle(Paint.Style.FILL);c.restore();
    }
}
