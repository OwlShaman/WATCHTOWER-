package org.watchtower.alert;
import android.graphics.*;
import android.os.*;
import android.util.LruCache;
import java.util.*;
import java.util.concurrent.*;

final class DetailTiles {
    final WorldMap map;
    final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG);
    final LruCache<String,Bitmap> cache=new LruCache<String,Bitmap>(24*1024*1024){
        @Override protected int sizeOf(String k,Bitmap b){return b.getAllocationByteCount();}
    };
    final ThreadPoolExecutor worker=new ThreadPoolExecutor(2,2,15,TimeUnit.SECONDS,new LinkedBlockingQueue<Runnable>(32));
    final Set<String> pending=new HashSet<>(); final LinkedHashMap<String,Long> failures=new LinkedHashMap<>();
    final Handler ui=new Handler(Looper.getMainLooper());
    boolean closed=false; int mode=1, loaded=0,total=0,level=0; String signature=""; List<Cell> cells=new ArrayList<>();
    static final class Cell {final String key;final int z,x,y,mode;final RectF rect;
      Cell(int z,int x,int y,int mode,RectF rect){this.z=z;this.x=x;this.y=y;this.mode=mode;this.rect=rect;key=mode+"/"+(mode==3?satelliteDate()+"/":"")+z+"/"+y+"/"+x;}
    }
    DetailTiles(WorldMap m){map=m;worker.allowCoreThreadTimeOut(true);}
    boolean eligible(){double lat=WorldMap.inverse(map.centerY);double lon=map.centerLon;if(mode==4)return map.unit()*360>2048;return mode==3||mode!=0&&map.zoom>=2&&lat>=24&&lat<=50&&lon>=-125&&lon<=-66;}
    void setMode(int m){mode=m;signature="";map.invalidate();}
    String label(){
        if(mode==4)return "NASA Blue Marble  ·  Static  /  "+(!eligible()?"Zoom in for HD":loaded+"/"+total+" HD tiles"+(loaded<total?"  ·  base visible":""));
        if(mode==3)return "NASA GIBS • "+satelliteDate()+" • "+loaded+"/"+total+" usable tiles"+(loaded<total?" • base visible":"");if((mode==0||!eligible())&&map.zoom>=12&&map.northwest!=null&&map.regionBox.contains(map.centerLon,map.centerY))return "NASA Blue Marble  ·  Northwest  /  Offline";if(mode==0||!eligible())return (map.zoom>=16?"Natural Earth  ·  Vector":"NASA  /  Natural Earth  ·  Amber = cities")+(mode==0?"  ·  Offline":"  ·  Overview");if(total==0)return "USGS detail • unavailable";return (mode==2?"USGS aerial snapshot":"USGS The National Map")+" • "+loaded+"/"+total+" tiles"+(loaded<total?" • incomplete":"")+(NetMode.bulk(map.getContext())?"":" • offline / limited");}
    boolean draw(Canvas c){loaded=total=0;if(!eligible()||closed){cancelVisible();return false;}
      double unit=map.unit();int width=map.getWidth(),height=map.getHeight();int z=Math.max(0,Math.min(mode>=3?8:18,(int)Math.round(Math.log(unit*360/256)/Math.log(2))));if(mode==4)z=Math.max(4,z);level=z;
      int n=1<<z;double degrees=360.0/n,px=degrees*unit,ox=width/2.0-(map.centerLon+180)*unit,oy=height/2.0-(map.centerY+180)*unit;
      int x0=(int)Math.floor(-ox/px),x1=(int)Math.floor((width-ox)/px),y0=Math.max(0,(int)Math.floor(-oy/px)),y1=Math.min(n-1,(int)Math.floor((height-oy)/px));
      ArrayList<Cell> next=new ArrayList<>();StringBuilder keys=new StringBuilder();
      for(int y=y0;y<=y1;y++)for(int x=x0;x<=x1;x++){int tx=Math.floorMod(x,n);RectF rect=new RectF((float)(ox+x*px),(float)(oy+y*px),(float)(ox+(x+1)*px),(float)(oy+(y+1)*px));Cell cell=new Cell(z,tx,y,mode,rect);next.add(cell);keys.append(cell.key).append(';');Bitmap b=cache.get(cell.key);total++;if(b!=null){c.drawBitmap(b,null,rect,mode==4?map.terrainPaint:paint);loaded++;}}
      cells=next;String sig=keys.toString();
      if(!sig.equals(signature)){signature=sig;ui.removeCallbacks(request);ui.postDelayed(request,250);}
      return loaded==total&&total>0;
    }
    void cancelVisible(){if(!signature.isEmpty()){signature="";cells.clear();ui.removeCallbacks(request);}}
    final Runnable request=this::requestVisible;
    void requestVisible(){
      if(closed||!map.isAttachedToWindow()||!eligible()||!NetMode.bulk(map.getContext()))return;
      long now=SystemClock.elapsedRealtime();
      ArrayList<Cell> sorted=new ArrayList<>(cells);sorted.sort(Comparator.comparingDouble(t->Math.hypot(t.rect.centerX()-map.getWidth()/2f,t.rect.centerY()-map.getHeight()/2f)));
      for(Cell cell:sorted){
        if(cache.get(cell.key)!=null||pending.contains(cell.key)||failures.getOrDefault(cell.key,0L)>now)continue;
        if(pending.size()>=12)break;pending.add(cell.key);
        try{worker.execute(()->{
          Bitmap bitmap=null;
          try{if(NetMode.bulk(map.getContext())){byte[] raw=FieldData.bytes(cell.mode==4?atlasUrl(cell.z,cell.x,cell.y):cell.mode==3?satelliteUrl(cell.z,cell.x,cell.y):FieldData.tileUrl(cell.mode==2,cell.z,cell.x,cell.y),1500000);BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(raw,0,raw.length,o);if(o.outWidth==256&&o.outHeight==256){bitmap=BitmapFactory.decodeByteArray(raw,0,raw.length);if(bitmap!=null&&cell.mode==3){Bitmap cleaned=usableSatellite(bitmap);bitmap.recycle();bitmap=cleaned;}}}}catch(Exception ignored){}
          final Bitmap result=bitmap;ui.post(()->{pending.remove(cell.key);if(closed){if(result!=null)result.recycle();return;}if(result!=null){cache.put(cell.key,result);failures.remove(cell.key);}else{failures.put(cell.key,SystemClock.elapsedRealtime()+60000);while(failures.size()>256)failures.remove(failures.keySet().iterator().next());}map.invalidate();ui.removeCallbacks(request);ui.postDelayed(request,200);});
        });}catch(RejectedExecutionException ex){pending.remove(cell.key);break;}
      }
      if(!cells.isEmpty()) {ui.removeCallbacks(request);ui.postDelayed(request,2000);}
    }
    // MODIS gaps can be transparent or returned as opaque black; neither should obscure the reference Earth.
    static Bitmap usableSatellite(Bitmap b){
      int w=b.getWidth(),h=b.getHeight();int[] pixels=new int[w*h];b.getPixels(pixels,0,w,0,0,w,h);
      int meaningful=0;for(int i=0;i<pixels.length;i++){int v=pixels[i];if(Color.alpha(v)<8||(Color.red(v)<=5&&Color.green(v)<=5&&Color.blue(v)<=5))pixels[i]=0;else meaningful++;}
      if(meaningful<Math.max(8,pixels.length/200))return null;
      Bitmap out=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);out.setPixels(pixels,0,w,0,0,w,h);return out;
    }
    static String atlasUrl(int z,int x,int y){
        return "https://gibs.earthdata.nasa.gov/wmts/epsg3857/best/BlueMarble_NextGeneration/default/GoogleMapsCompatible_Level8/"+z+"/"+y+"/"+x+".jpeg";
    }
    static String satelliteDate(){return java.time.LocalDate.now(java.time.ZoneOffset.UTC).minusDays(1).toString();}
    static String satelliteUrl(int z,int x,int y){double w=20037508.342789244,step=2*w/(1<<z);return String.format(Locale.US,"https://gibs.earthdata.nasa.gov/wms/epsg3857/best/wms.cgi?SERVICE=WMS&VERSION=1.1.1&REQUEST=GetMap&LAYERS=MODIS_Terra_CorrectedReflectance_TrueColor&STYLES=&SRS=EPSG:3857&BBOX=%.3f,%.3f,%.3f,%.3f&WIDTH=256&HEIGHT=256&FORMAT=image/png&TRANSPARENT=TRUE&TIME=%s",-w+x*step,w-(y+1)*step,-w+(x+1)*step,w-y*step,satelliteDate());}
    void resume(){if(!closed){signature="";map.invalidate();}}
    void pause(){ui.removeCallbacks(request);signature="";}
    void close(){closed=true;ui.removeCallbacks(request);worker.shutdownNow();cache.evictAll();cells.clear();}
}
