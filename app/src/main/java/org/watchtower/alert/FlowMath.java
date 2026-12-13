package org.watchtower.alert;

import java.util.Locale;

/** Mercator grid and meteorological FROM bearings. Screen Y increases to the south. */
final class FlowMath {
    static final long HOUR=3600000L;
    static long hour(long now){return Math.floorDiv(now,HOUR)*HOUR;}
    static double wrap(double d){return d-360*Math.floor((d+180)/360);}
    static double latitude(double y){return Math.toDegrees(Math.atan(Math.sinh(-Math.toRadians(y))));}
    static double mercator(double lat){return -Math.toDegrees(Math.log(Math.tan(Math.PI/4+Math.toRadians(lat)*.5)));}
    static boolean recent(long stamp,long now,long limit){return stamp>0&&stamp<=now+120000&&now-stamp<limit;}
    static final class Box {
        final double cx,cy,span;
        Box(double x,double y,double size){
            if(!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(size)||size<=0||size>180)throw new IllegalArgumentException();
            cx=wrap(x);cy=Math.max(-180+size/2,Math.min(180-size/2,y));span=size;
        }
        double u(double lon){return .5+wrap(lon-cx)/span;}
        double v(double projectedY){return .5+(projectedY-cy)/span;}
        boolean fits(double x,double y,double w,double h){
            return w>=span/3&&Math.abs(wrap(x-cx))+w*.5<=span*.5+.0001&&Math.abs(y-cy)+h*.5<=span*.5+.0001;
        }
        boolean lower48(){return cx-span/2< -65&&cx+span/2> -126&&latitude(cy-span/2)>23&&latitude(cy+span/2)<51;}
        boolean wraps(){return Math.abs(cx)+span*.5>180;}
        String geo(){return String.format(Locale.US,"%.5f,%.5f,%.5f,%.5f",cx-span/2,latitude(cy+span/2),cx+span/2,latitude(cy-span/2));}
        String meters(){
            double m=20037508.342789244/180;
            return String.format(Locale.US,"%.2f,%.2f,%.2f,%.2f",(cx-span/2)*m,(-cy-span/2)*m,(cx+span/2)*m,(-cy+span/2)*m);
        }
    }
    static final class Vector {
        double x,y,gust;
        double speed(){return Math.hypot(x,y);}
        double from(){return speed()<.25?Double.NaN:(Math.toDegrees(Math.atan2(-x,y))+360)%360;}
    }
    static final class Grid {
        static final int FULL=7,COARSE=3;
        final int N;
        final double[] x,y,gust;
        final boolean[] valid;
        final long time;
        Grid(long t){this(t,FULL);}
        Grid(long t,int n){
            if(n!=FULL&&n!=COARSE)throw new IllegalArgumentException("Unknown forecast grid");
            time=t;N=n;
            x=new double[n*n];y=new double[n*n];gust=new double[n*n];valid=new boolean[n*n];
        }
        void put(int i,double mph,double from,double gustMph){
            if(i<0||i>=N*N||!Double.isFinite(mph)||mph<0||mph>300||(!Double.isFinite(from)||from<0||from>360)&&mph>0)return;
            double a=Math.toRadians(mph==0?0:from);
            x[i]=-mph*Math.sin(a);y[i]=mph*Math.cos(a);
            gust[i]=gustMph>=0&&gustMph<=350?gustMph:Double.NaN;
            valid[i]=true;
        }
        boolean sample(double u,double v,Vector out){
            if(!(u>=0&&v>=0&&u<=1&&v<=1))return false;
            double a=u*(N-1),b=v*(N-1);
            int i=Math.min((int)a,N-2),j=Math.min((int)b,N-2);
            a-=i;b-=j;
            out.x=out.y=out.gust=0;
            for(int dy=0;dy<2;dy++)for(int dx=0;dx<2;dx++){
                int k=(j+dy)*N+i+dx;
                double w=(dx==0?1-a:a)*(dy==0?1-b:b);
                if(w<1e-8)continue;
                if(!valid[k])return false;
                out.x+=x[k]*w;out.y+=y[k]*w;out.gust+=gust[k]*w;
            }
            return true;
        }
    }
}
