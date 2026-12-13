package org.watchtower.alert;
import android.graphics.*;
import android.os.*;
import java.util.*;
import java.util.concurrent.*;
final class RadarOverlay {
 final WorldMap map;final Handler h=new Handler(Looper.getMainLooper());final ExecutorService io=Executors.newSingleThreadExecutor();final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG);boolean enabled=false,closed=false,busy=false,scheduled=false;Bitmap image;String requested="",loaded="";long fetched=0,lastAttempt=0;float lon,y,unit;int width,height;
 RadarOverlay(WorldMap m){map=m;paint.setAlpha(170);}
 String key(){return String.format(Locale.US,"%.3f/%.3f/%.3f/%d/%d",map.centerLon,map.centerY,map.unit(),map.getWidth(),map.getHeight());}
 String label(){return image!=null&&loaded.equals(key())&&FlowMath.recent(fetched,System.currentTimeMillis(),600000L)?"NOAA radar • retrieved "+new java.text.SimpleDateFormat("HH:mm",Locale.US).format(new Date(fetched)):"NOAA radar • loading / unavailable";}
 void draw(Canvas c){if(!enabled||closed||(map.air!=null&&map.air.visible()&&(map.air.offset>0||map.air.historyMode))){h.removeCallbacks(request);scheduled=false;return;}String k=key();if(image!=null&&loaded.equals(k)&&FlowMath.recent(fetched,System.currentTimeMillis(),600000L))c.drawBitmap(image,null,new RectF(0,0,map.getWidth(),map.getHeight()),paint);if(!k.equals(requested)||(!scheduled&&!busy&&System.currentTimeMillis()-lastAttempt>300000)){requested=k;scheduled=true;h.removeCallbacks(request);h.postDelayed(request,450);}}
 final Runnable request=()->{scheduled=false;fetch();};
 void fetch(){if(closed||!enabled||busy||!map.isAttachedToWindow()||!NetMode.bulk(map.getContext()))return;final String k=key();final int wi=map.getWidth(),he=map.getHeight();if(wi<32||he<32)return;double left=map.centerLon-wi/2.0/map.unit(),right=map.centerLon+wi/2.0/map.unit(),top=map.centerY-he/2.0/map.unit(),bottom=map.centerY+he/2.0/map.unit();if(left< -180||right>180||top< -180||bottom>180||right-left>140){lastAttempt=System.currentTimeMillis();return;}double m=20037508.342789244/180;int w=Math.min(1280,wi),hgt=Math.max(1,Math.round(w*(float)he/wi));if(hgt>1600){w=Math.max(1,Math.round(w*1600f/hgt));hgt=1600;}
 String url=String.format(Locale.US,"https://mapservices.weather.noaa.gov/eventdriven/rest/services/radar/radar_base_reflectivity/MapServer/export?bbox=%.2f,%.2f,%.2f,%.2f&bboxSR=3857&imageSR=3857&size=%d,%d&format=png32&transparent=true&f=image",left*m,-bottom*m,right*m,-top*m,w,hgt);lastAttempt=System.currentTimeMillis();busy=true;
 io.execute(()->{Bitmap b=null;try{byte[] raw=FieldData.bytes(url,4000000);b=BitmapFactory.decodeByteArray(raw,0,raw.length);}catch(Exception ignored){}Bitmap result=b;h.post(()->{busy=false;if(closed){if(result!=null)result.recycle();return;}if(result!=null){if(image!=null)image.recycle();image=result;loaded=k;fetched=System.currentTimeMillis();}if(!key().equals(k)&&enabled)h.postDelayed(request,450);map.invalidate();});});}
 void pause(){h.removeCallbacks(request);scheduled=false;requested="";}
 void close(){closed=true;pause();io.shutdownNow();if(image!=null){image.recycle();image=null;}}
}
