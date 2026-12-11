package org.watchtower.alert;
import android.content.*;
import android.graphics.*;
import android.view.*;
import org.json.*;
import java.util.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
final class WorldMap extends View {
    static final int WATER=0xff09151f, LAND=0xff203b40, BORDER=0xff54716f, GRID=0xff21313c;
    static final class Pin {
        final double lat,lon;final int color;final String category,title,detail;
        Pin(double a,double b,int c,String cat,String t,String d){lat=a;lon=b;color=c;category=cat;title=t;detail=d;}
    }
    interface Select {void pick(List<Pin> pins);}
    final List<Path> shapes=new ArrayList<>();final List<Pin> pins=new ArrayList<>();
    final Paint paint=new Paint(3);final ScaleGestureDetector pinch;final GestureDetector gesture;final Select select;
    float zoom=1,centerLon=0,centerLat=0;String filter="All";boolean mapLoaded=false;
    WorldMap(Context c,Select callback){super(c);select=callback;setContentDescription("Interactive world hazard map. Drag to pan, pinch to zoom, tap markers for details.");
        loadMap();
        pinch=new ScaleGestureDetector(c,new ScaleGestureDetector.SimpleOnScaleGestureListener(){@Override public boolean onScale(ScaleGestureDetector d){scale(d.getScaleFactor(),d.getFocusX(),d.getFocusY());return true;}});
        gesture=new GestureDetector(c,new GestureDetector.SimpleOnGestureListener(){@Override public boolean onDown(android.view.MotionEvent m){return true;}@Override public boolean onScroll(android.view.MotionEvent a,android.view.MotionEvent b,float dx,float dy){if(!pinch.isInProgress()&&b.getPointerCount()==1){centerLon+=dx/unit();centerLat-=dy/unit();clamp();invalidate();}return true;}@Override public boolean onDoubleTap(android.view.MotionEvent m){scale(1.7f,m.getX(),m.getY());return true;}@Override public boolean onSingleTapConfirmed(android.view.MotionEvent m){ArrayList<Pin> hits=new ArrayList<>();for(Pin p:pins)if(visible(p)&&Math.hypot(x(p.lon)-m.getX(),y(p.lat)-m.getY())<dp(22))hits.add(p);if(!hits.isEmpty()){performClick();select.pick(hits);}return true;}});
    }
    @Override public boolean performClick(){super.performClick();return true;}
    float dp(float n){return n*getResources().getDisplayMetrics().density;}
    void loadMap(){try(InputStream in=getContext().getAssets().open("world.json");ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)out.write(b,0,n);JSONArray geoms=new JSONArray(out.toString(StandardCharsets.UTF_8.name()));for(int i=0;i<geoms.length();i++){JSONObject g=geoms.getJSONObject(i);JSONArray co=g.getJSONArray("coordinates");if(g.getString("type").equals("Polygon"))polygon(co);else if(g.getString("type").equals("MultiPolygon"))for(int j=0;j<co.length();j++)polygon(co.getJSONArray(j));}mapLoaded=!shapes.isEmpty();}catch(Exception ex){shapes.clear();}}
    void polygon(JSONArray rings)throws JSONException{Path p=new Path();p.setFillType(Path.FillType.EVEN_ODD);for(int r=0;r<rings.length();r++){JSONArray ring=rings.getJSONArray(r);for(int i=0;i<ring.length();i++){JSONArray pt=ring.getJSONArray(i);float x=(float)pt.getDouble(0),y=-(float)pt.getDouble(1);if(i==0)p.moveTo(x,y);else p.lineTo(x,y);}p.close();}shapes.add(p);}
    float unit(){return Math.max(.01f,Math.min(getWidth()/360f,getHeight()/180f))*zoom;}
    float x(double lon){return getWidth()/2f+((float)lon-centerLon)*unit();}
    float y(double lat){return getHeight()/2f-((float)lat-centerLat)*unit();}
    void clamp(){float hx=getWidth()/2f/unit(),hy=getHeight()/2f/unit();centerLon=Math.max(-Math.max(0,180-hx),Math.min(Math.max(0,180-hx),centerLon));centerLat=Math.max(-Math.max(0,90-hy),Math.min(Math.max(0,90-hy),centerLat));}
    void scale(float factor,float sx,float sy){float before=unit(),lon=centerLon+(sx-getWidth()/2f)/before,lat=centerLat-(sy-getHeight()/2f)/before;zoom=Math.max(1,Math.min(24,zoom*factor));centerLon=lon-(sx-getWidth()/2f)/unit();centerLat=lat+(sy-getHeight()/2f)/unit();clamp();invalidate();}
    void world(){zoom=1;centerLon=0;centerLat=0;invalidate();}
    void local(double lat,double lon){zoom=12;centerLon=(float)lon;centerLat=(float)lat;clamp();invalidate();}
    void filter(String f){filter=f;invalidate();}
    void update(List<Pin> p){pins.clear();pins.addAll(p);invalidate();}
    boolean visible(Pin p){return p.category.equals("Home")||filter.equals("All")||p.category.equals(filter);}
    @Override protected void onSizeChanged(int a,int b,int c,int d){super.onSizeChanged(a,b,c,d);clamp();}
    @Override public boolean onTouchEvent(android.view.MotionEvent event){pinch.onTouchEvent(event);gesture.onTouchEvent(event);return true;}
    @Override protected void onDraw(Canvas canvas){super.onDraw(canvas);canvas.drawColor(WATER);float u=unit();canvas.save();canvas.translate(x(0),y(0));canvas.scale(u,u);
        paint.setStyle(Paint.Style.FILL);paint.setColor(LAND);for(Path p:shapes)canvas.drawPath(p,paint);paint.setColor(BORDER);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(.65f)/u);for(Path p:shapes)canvas.drawPath(p,paint);
        paint.setColor(GRID);paint.setStrokeWidth(dp(.5f)/u);for(int i=-180;i<=180;i+=30)canvas.drawLine(i,-90,i,90,paint);for(int i=-90;i<=90;i+=30)canvas.drawLine(-180,i,180,i,paint);canvas.restore();
        paint.setStyle(Paint.Style.FILL);paint.setTextSize(dp(10));paint.setColor(0xff7c969d);String[] labels={"PACIFIC","ATLANTIC","INDIAN"};double[] lons={-145,-35,75},lats={0,5,-20};if(zoom<3)for(int i=0;i<labels.length;i++)canvas.drawText(labels[i],x(lons[i]),y(lats[i]),paint);
        for(Pin p:pins){if(!visible(p))continue;float x=x(p.lon),y=y(p.lat);if(x<0||x>getWidth()||y<0||y>getHeight())continue;float r=dp(p.category.equals("Home")?6:5);paint.setColor(p.color);paint.setAlpha(65);canvas.drawCircle(x,y,r*1.8f,paint);paint.setAlpha(255);canvas.drawCircle(x,y,r,paint);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(1));paint.setColor(0xffe7f1f1);canvas.drawCircle(x,y,r,paint);paint.setStyle(Paint.Style.FILL);}
        paint.setColor(0xffa9bbc1);paint.setTextSize(dp(10));canvas.drawText(mapLoaded?"Natural Earth • overview map, not for navigation":"Basemap unavailable; plotted coordinates only",dp(8),getHeight()-dp(8),paint);
    }
}
