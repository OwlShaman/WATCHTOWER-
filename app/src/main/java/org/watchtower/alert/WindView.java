package org.watchtower.alert;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
import java.util.Locale;
import static org.watchtower.alert.FlowMath.*;

/** Only this transparent view animates. A trail depicts a local vector, never a smoke trajectory. */
final class WindView extends View {
    final AirLayers air;
    final WorldMap map;
    final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    final FlowMath.Vector value=new FlowMath.Vector();
    final Path glyph=new Path();
    final float[] seed=new float[1600];
    WindView(AirLayers layers){
        super(layers.a);air=layers;map=air.map;
        java.util.Random random=new java.util.Random(49);
        for(int i=0;i<seed.length;i++)seed[i]=random.nextFloat();
        pen.setStrokeCap(Paint.Cap.ROUND);pen.setStrokeJoin(Paint.Join.ROUND);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    static int ink(double mph){return mph<8?0xff75d9ff:mph<16?0xff6effd3:mph<25?0xffe2fa76:mph<40?0xffffba52:0xffff6c82;}
    boolean sample(FlowMath.Grid grid,float x,float y){
        Box b=air.box;
        return b!=null&&grid!=null&&grid.sample(b.u(map.centerLon+(x-getWidth()*.5)/map.unit()),b.v(map.centerY+(y-getHeight()*.5)/map.unit()),value);
    }
    @Override protected void onDraw(Canvas c){
        boolean animate=air.moving&&android.animation.ValueAnimator.areAnimatorsEnabled();
        drawField(c,SystemClock.elapsedRealtime(),animate);
        if(animate&&air.wind&&!air.historyMode&&air.visible()&&air.covered()&&air.grid()!=null)postInvalidateDelayed(50);
    }
    void drawField(Canvas c,long elapsed,boolean animate){
        if(!air.visible()||air.historyMode||!air.wind||!air.covered())return;
        int w=getWidth(),h=getHeight();float d=map.dp(1);
        if(w<1||h<1)return;
        FlowMath.Grid grid=air.grid();
        c.save();c.clipRect(0,0,w,h-21*d);
        if(grid!=null){
            double seconds=(elapsed%86400000L)*.001;
            int count=Math.min(seed.length/3,(int)(w*h/(d*d*360)));
            for(int i=0;animate&&i<count;i++){
                float x=seed[3*i]*w,y=seed[3*i+1]*h;
                if(!sample(grid,x,y))continue;
                double speed=value.speed();if(speed<.5)continue;
                float u=(float)(value.x/speed),v=(float)(value.y/speed);
                float phase=(float)((seconds*(.29+Math.min(45,speed)*.023)+seed[3*i+2])%1);
                float travel=(phase-.5f)*d*56;
                float px=x+u*travel,py=y+v*travel;
                float len=(float)Math.min(21,3+speed*.56)*d;
                int alpha=(int)(210*Math.sin(Math.PI*phase));
                pen.setColor(ink(speed));pen.setStyle(Paint.Style.STROKE);
                pen.setStrokeWidth(d*1.5f);pen.setAlpha(alpha/4);
                c.drawLine(px-u*len,py-v*len,px,py,pen);
                pen.setStrokeWidth(d*.98f);pen.setAlpha(alpha);
                c.drawLine(px-u*len*.53f,py-v*len*.53f,px,py,pen);
            }
            float pitch=Math.max(54*d,w/10f);
            for(float y=47*d;y<h-38*d;y+=pitch)for(float x=pitch*.47f;x<w-6*d;x+=pitch){
                if(!sample(grid,x,y))continue;
                double speed=value.speed();
                if(speed<.5)continue;
                arrow(c,x,y,(float)(value.x/speed),(float)(value.y/speed),d*(float)Math.min(25,11+speed*.6),ink(speed));
            }
        }
        if(air.offset==0)stations(c,d);
        c.restore();

    }
    void arrow(Canvas c,float x,float y,float u,float v,float len,int color){
        float d=map.dp(1);
        float fx=x+u*len*.5f,fy=y+v*len*.5f;
        glyph.reset();glyph.moveTo(x-u*len*.5f,y-v*len*.5f);glyph.lineTo(fx,fy);
        glyph.lineTo(fx-d*(4*u+3*v),fy-d*(4*v-3*u));glyph.moveTo(fx,fy);
        glyph.lineTo(fx-d*(4*u-3*v),fy-d*(4*v+3*u));
        pen.setStyle(Paint.Style.STROKE);pen.setColor(0xc902101b);pen.setStrokeWidth(3.45f*d);c.drawPath(glyph,pen);
        pen.setColor(color);pen.setStrokeWidth(1.65f*d);c.drawPath(glyph,pen);
    }
    final FlowFeeds.Station[] shown=new FlowFeeds.Station[6];
    int stationCount;
    void stations(Canvas c,float d){
        stationCount=0;long now=System.currentTimeMillis();
        outer:for(FlowFeeds.Station s:air.stations){
            if(!recent(s.time,now,5400000L))continue;
            float x=map.x(s.lon),y=map.y(s.lat);
            if(x<23*d||x>getWidth()-23*d||y<36*d||y>getHeight()-48*d)continue;
            if(x<110*d&&y>getHeight()-80*d)continue;
            for(WorldMap.Group g:map.displayed)if(Math.abs(g.x-x)<34*d&&Math.abs(g.y-y)<26*d)continue outer;
            for(int j=0;j<stationCount;j++)if(Math.hypot(map.x(shown[j].lon)-x,map.y(shown[j].lat)-y)<85*d)continue outer;
            shown[stationCount++]=s;
            pen.setStyle(Paint.Style.FILL);pen.setColor(0xe5031223);
            c.drawRoundRect(x-20*d,y-19*d,x+20*d,y-2*d,5*d,5*d,pen);
            pen.setColor(0xfff2fcff);pen.setTypeface(Typeface.DEFAULT_BOLD);pen.setTextSize(d*10);
            String name=String.format(Locale.US,"%.0f",s.speed);
            c.drawText(name,x-pen.measureText(name)/2,y-7*d,pen);
            c.drawCircle(x,y,3*d,pen);pen.setColor(0xff07637b);c.drawCircle(x,y,1.6f*d,pen);
            if(stationCount==shown.length)break;
        }
    }
    FlowFeeds.Station hit(float x,float y){
        if(air.historyMode||!air.wind||air.offset!=0||!air.covered())return null;
        for(int i=0;i<stationCount;i++){
            FlowFeeds.Station s=shown[i];
            if(Math.abs(x-map.x(s.lon))<map.dp(23)&&Math.abs(y-map.y(s.lat)+map.dp(9))<map.dp(14)&&
               recent(s.time,System.currentTimeMillis(),5400000L))return s;
        }
        return null;
    }
}
