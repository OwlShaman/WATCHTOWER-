package org.watchtower.alert;
import android.content.*;
import android.graphics.*;
import android.view.*;
final class SkyGraphic extends View{
 final int code;final boolean day,moon;final double phase;final Paint p=new Paint(3);
 SkyGraphic(Context c,int code,boolean day,boolean moon,double phase){super(c);this.code=code;this.day=day;this.moon=moon;this.phase=phase;setContentDescription(moon?Atmosphere.phaseName(phase):Atmosphere.weatherName(code));}
 void color(int c){p.setColor(c);p.setStyle(Paint.Style.FILL);}
 @Override protected void onDraw(Canvas c){super.onDraw(c);c.save();c.translate(getWidth()/2f,getHeight()/2f);float k=Math.min(getWidth()/80f,getHeight()/60f);c.scale(k,k);
 if(moon){float r=25;color(0xff203340);c.drawCircle(0,0,r,p);color(0xffdae5e6);double angle=2*Math.PI*phase;boolean waxing=phase<=.5;Path disk=new Path();disk.moveTo(0,-r);for(int i=0;i<=60;i++){double t=Math.PI*i/60;float y=(float)(-r*Math.cos(t)),x=(float)(r*Math.sin(t)*(waxing?1:-1));disk.lineTo(x,y);}for(int i=60;i>=0;i--){double t=Math.PI*i/60;float y=(float)(-r*Math.cos(t)),x=(float)(r*Math.sin(t)*Math.cos(angle)*(waxing?1:-1));disk.lineTo(x,y);}disk.close();c.drawPath(disk,p);c.restore();return;}
 if(code<0){color(0xff708797);p.setTextSize(20);c.drawText("—",-10,6,p);c.restore();return;}
 if(code<=2){color(day?0xffffcc68:0xffb3cde9);c.drawCircle(-8,-5,16,p);if(day){p.setStrokeWidth(2);for(int i=0;i<8;i++){double a=i*Math.PI/4;c.drawLine(-8+(float)Math.cos(a)*20,-5+(float)Math.sin(a)*20,-8+(float)Math.cos(a)*25,-5+(float)Math.sin(a)*25,p);}}else{color(0xff102b3a);c.drawCircle(-1,-10,15,p);}}
 if(code>=1){color(0xffd1e6ee);c.drawCircle(-16,7,11,p);c.drawCircle(1,2,16,p);c.drawCircle(18,8,10,p);c.drawRoundRect(-27,5,28,17,8,8,p);}
 if(code>=51){color(code>=71&&code<=77?0xffe0f7ff:0xff58c8fa);p.setStrokeWidth(2.7f);for(int i=-14;i<=14;i+=14)c.drawLine(i,21,i-4,29,p);}
 c.restore();}
}
