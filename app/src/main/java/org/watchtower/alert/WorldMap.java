package org.watchtower.alert;
import android.content.*;
import android.graphics.*;
import android.view.*;
import org.json.*;
import java.util.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
final class WorldMap extends View {
    static final int WATER=0xff04121e,LAND=0xff24464c,BORDER=0xff4b9aa9,GRID=0xff193747;
    static final class Pin {
        final double lat,lon; final int color; final String category,title,detail;final int priority;final boolean stale;final String key;
        Pin(double a,double b,int c,String cat,String t,String d){this(a,b,c,cat,t,d,0,false,cat+":"+t);} Pin(double a,double b,int c,String cat,String t,String d,int p,boolean s,String k){lat=a;lon=b;color=c;category=cat;title=t;detail=d;priority=p;stale=s;key=k;}
    }
    static final class Shape {final Path path;final RectF bounds=new RectF();final int color;Shape(Path p,int c){path=p;color=c;p.computeBounds(bounds,true);}}
    static final class City {final String name,region,search;final double lat,lon;final int rank;City(String n,double a,double b,int r,String region){name=n;this.region=region;search=Atlas.key(n);lat=a;lon=b;rank=r;}}
    static final class Group {final List<Pin> items=new ArrayList<>();float x,y; Group(Pin p,float a,float b){items.add(p);x=a;y=b;}void add(Pin p,float a,float b){int n=items.size();x=(x*n+a)/(n+1);y=(y*n+b)/(n+1);items.add(p);}}
    interface Select {void pick(List<Pin> pins);}
    interface AreaPick { void choose(double lat,double lon); } AreaPick areaPick; final List<Shape> shapes=new ArrayList<>();final List<City> cities=new ArrayList<>();final List<Pin> pins=new ArrayList<>();final List<Group> displayed=new ArrayList<>();
    final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);final Paint terrainPaint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);Bitmap terrain,northwest; boolean triedRegion;boolean animated=false;final Map<String,Long> firstSeen=new HashMap<>();final Map<String,String> fingerprints=new HashMap<>();long phase=0;final ScaleGestureDetector pinch;final GestureDetector gesture;final Select select;
    final Atlas atlas;final DetailTiles detail; final RadarOverlay radar;AirLayers air; android.location.Location deviceFix;boolean gpsWanted=false; float zoom=1,centerLon=0,centerY=-23;boolean fitted=false;String filter="All";boolean mapLoaded=false,cityLoaded=false;
    WorldMap(Context c,Select callback){super(c);select=callback;setContentDescription("Interactive map. Drag, pinch or use zoom controls. Select a marker for event details.");setLayerType(View.LAYER_TYPE_SOFTWARE,null);loadMap();atlas=new Atlas(this);try(InputStream in=c.getAssets().open("night.jpg")){terrain=BitmapFactory.decodeStream(in);}catch(Exception ignored){}terrainPaint.setDither(true);detail=new DetailTiles(this);radar=new RadarOverlay(this);detail.setMode(Engine.prefs(c).getBoolean("online_detail",true)?1:0);
        pinch=new ScaleGestureDetector(c,new ScaleGestureDetector.SimpleOnScaleGestureListener(){@Override public boolean onScale(ScaleGestureDetector d){scale(d.getScaleFactor(),d.getFocusX(),d.getFocusY());return true;}});
        gesture=new GestureDetector(c,new GestureDetector.SimpleOnGestureListener(){@Override public boolean onDown(MotionEvent m){return true;}@Override public boolean onScroll(MotionEvent a,MotionEvent b,float dx,float dy){if(!pinch.isInProgress()&&b.getPointerCount()==1){centerLon+=dx/unit();centerY+=dy/unit();clamp();invalidate();}return true;}@Override public boolean onDoubleTap(MotionEvent m){scale(1.7f,m.getX(),m.getY());performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);return true;}@Override public boolean onSingleTapConfirmed(MotionEvent m){if(areaPick!=null){double lon=wrap(centerLon+(m.getX()-getWidth()/2f)/unit()),lat=inverse(centerY+(m.getY()-getHeight()/2f)/unit());performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);areaPick.choose(lat,lon);return true;}if(air!=null&&air.inspect(m.getX(),m.getY(),false))return true;Group closest=null;double best=dp(26);for(Group g:displayed){double d=Math.hypot(g.x-m.getX(),g.y-m.getY());if(d<best){best=d;closest=g;}}if(closest!=null){closest.items.sort((a,b)->Integer.compare(b.priority,a.priority));performClick();performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);select.pick(new ArrayList<>(closest.items));}else if(air!=null)air.inspect(m.getX(),m.getY(),true);return true;}});
    }
    @Override public boolean performClick(){super.performClick();return true;}
    float dp(float n){return n*getResources().getDisplayMetrics().density;}
    JSONArray asset(String name)throws Exception{try(InputStream in=getContext().getAssets().open(name);ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)out.write(b,0,n);return new JSONArray(out.toString(StandardCharsets.UTF_8.name()));}}
    static float merc(double lat){double a=Math.max(-85.05112878,Math.min(85.05112878,lat));return (float)(-Math.toDegrees(Math.log(Math.tan(Math.PI/4+Math.toRadians(a)/2))));}
    static float inverse(float y){return (float)Math.toDegrees(Math.atan(Math.sinh(Math.toRadians(-y))));}
    static float wrap(float x){return (float)(((x+180.0)%360+360)%360-180);}
    void loadMap(){try{JSONArray geoms=asset("world.json");for(int i=0;i<geoms.length();i++){JSONObject g=geoms.getJSONObject(i);JSONArray co=g.getJSONArray("coordinates");int shade=new int[]{0xff153542,0xff173845,0xff1a3d47,0xff16333f}[i%4];if(g.getString("type").equals("Polygon"))polygon(co,shade);else if(g.getString("type").equals("MultiPolygon"))for(int j=0;j<co.length();j++)polygon(co.getJSONArray(j),shade);}mapLoaded=!shapes.isEmpty();}catch(Exception e){shapes.clear();}
        try{JSONArray a=asset("cities.json");for(int i=0;i<a.length();i++){JSONArray c=a.getJSONArray(i);cities.add(new City(c.getString(0),c.getDouble(1),c.getDouble(2),c.getInt(3),c.optString(4,"City")));}cities.sort(Comparator.comparingInt(c->c.rank));cityLoaded=!cities.isEmpty();}catch(Exception e){cities.clear();}}
    void polygon(JSONArray rings,int shade)throws JSONException{Path p=new Path();p.setFillType(Path.FillType.EVEN_ODD);for(int r=0;r<rings.length();r++){JSONArray ring=rings.getJSONArray(r);for(int i=0;i<ring.length();i++){JSONArray pt=ring.getJSONArray(i);float x=(float)pt.getDouble(0),y=merc(pt.getDouble(1));if(i==0)p.moveTo(x,y);else p.lineTo(x,y);}p.close();}shapes.add(new Shape(p,shade));}
    float minZoom(){float w=Math.max(1,getWidth()),h=Math.max(1,getHeight());return Math.max(1,h/w);}
    float unit(){return Math.max(.01f,getWidth()/360f)*zoom;}
    float x(double lon){return getWidth()/2f+wrap((float)lon-centerLon)*unit();}
    float y(double lat){return getHeight()/2f+(merc(lat)-centerY)*unit();}
    void clamp(){centerLon=wrap(centerLon);float half=getHeight()/2f/unit(),max=Math.max(0,180-half);centerY=Math.max(-max,Math.min(max,centerY));}
    void scale(float factor,float sx,float sy){float before=unit(),lon=centerLon+(sx-getWidth()/2f)/before,yy=centerY+(sy-getHeight()/2f)/before;zoom=Math.max(1,Math.min(detail.mode>=3?Math.max(1,256f*256/Math.max(1,getWidth())):detail.mode!=0?Math.max(48,262144f*256/Math.max(1,getWidth())):48,zoom*factor));centerLon=lon-(sx-getWidth()/2f)/unit();centerY=yy-(sy-getHeight()/2f)/unit();clamp();invalidate();}
    void world(){atlas.target=null;zoom=1;centerLon=0;centerY=-23;clamp();invalidate();}
    void local(double lat,double lon){atlas.target=null;zoom=(!NetMode.bulk(getContext())||lat<24||lat>50||lon< -125||lon> -66)&&detail.mode<3?32:detail.mode==0?14:detail.mode>=3?Math.max(1,128f*256/Math.max(1,getWidth())):Math.max(14,4096f*256/Math.max(1,getWidth()));centerLon=(float)lon;centerY=merc(lat);clamp();invalidate();}
    void filter(String f){filter=f;invalidate();}
    void setDetail(int mode){detail.setMode(mode);if(mode>=3){zoom=Math.min(zoom,Math.max(1,256f*256/Math.max(1,getWidth())));clamp();invalidate();}if(mode==0&&zoom>48){zoom=48;clamp();invalidate();}}
    void closeDetail(){releaseBase();detail.close();radar.close();if(terrain!=null){terrain.recycle();terrain=null;}if(northwest!=null){northwest.recycle();northwest=null;}}
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();detail.resume();}
    @Override protected void onDetachedFromWindow(){detail.pause();radar.pause();super.onDetachedFromWindow();}
    void update(List<Pin> p){long now=android.os.SystemClock.elapsedRealtime();HashSet<String> retained=new HashSet<>();for(Pin pin:p){retained.add(pin.key);String f=pin.detail+"|"+pin.priority+"|"+pin.stale;String old=fingerprints.put(pin.key,f);if(old==null||!old.equals(f))firstSeen.put(pin.key,now);}firstSeen.keySet().retainAll(retained);fingerprints.keySet().retainAll(retained);pins.clear();pins.addAll(p);invalidate();}
    boolean visible(Pin p){
        if(p.category.equals("Home"))return true;
        if(air!=null&&air.visible()&&(air.historyMode||air.offset>0))return false;
        return filter.equals("All")||p.category.equals(filter);
    }
    @Override protected void onSizeChanged(int a,int b,int c,int d){super.onSizeChanged(a,b,c,d);if(!fitted){zoom=1;fitted=true;}clamp();}
    @Override public boolean onTouchEvent(MotionEvent event){if(event.getActionMasked()==MotionEvent.ACTION_DOWN&&getParent()!=null)getParent().requestDisallowInterceptTouchEvent(true);pinch.onTouchEvent(event);gesture.onTouchEvent(event);if((event.getActionMasked()==MotionEvent.ACTION_UP||event.getActionMasked()==MotionEvent.ACTION_CANCEL)&&getParent()!=null)getParent().requestDisallowInterceptTouchEvent(false);return true;}
    void label(Canvas c,String s,float x,float y,int color,float size,boolean bold){paint.setStyle(Paint.Style.FILL);paint.setTypeface(bold?Typeface.create("sans-serif-medium",Typeface.NORMAL):Typeface.create("sans-serif",Typeface.NORMAL));paint.setTextSize(dp(size));paint.setColor(color);c.drawText(s,x,y,paint);}
    private Bitmap backdrop;
    private float lastLon,lastY,lastZoom;
    // Reuse the static overview under moving incident rings. Detail, labels and overlays
    // still draw from the current viewport and current observation set on every frame.
    void drawBase(Canvas c){
        int w=getWidth(),h=getHeight();
        if(zoom>=3||w<=0||h<=0||(long)w*h>3600000L){
            releaseBase();base(c,false);return;
        }
        boolean resize=backdrop==null||backdrop.getWidth()!=w||backdrop.getHeight()!=h;
        if(resize){
            releaseBase();backdrop=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        }
        if(resize||centerLon!=lastLon||centerY!=lastY||zoom!=lastZoom){
            base(new Canvas(backdrop),false);lastLon=centerLon;lastY=centerY;lastZoom=zoom;
        }
        c.drawBitmap(backdrop,0,0,null);
    }
    void releaseBase(){if(backdrop!=null){backdrop.recycle();backdrop=null;}}
    final RectF regionBox=new RectF(17*360f/128-180,42*360f/128-180,24*360f/128-180,50*360f/128-180);
    void region(Canvas c,RectF viewport){
        if(zoom<12||!RectF.intersects(regionBox,viewport))return;
        if(!triedRegion){
            triedRegion=true;
            // Local bundled reference only. Keep detail memory bounded on older phones.
            try(InputStream in=getContext().getAssets().open("northwest.jpg")){
                BitmapFactory.Options options=new BitmapFactory.Options();
                options.inPreferredConfig=Bitmap.Config.RGB_565;
                northwest=BitmapFactory.decodeStream(in,null,options);
            }catch(Exception ignored){}
        }
        if(northwest!=null)c.drawBitmap(northwest,null,regionBox,terrainPaint);
    }
    void base(Canvas c,boolean outlinesOnly){float u=unit(),ox=getWidth()/2f-centerLon*u,oy=getHeight()/2f-centerY*u;
        if(!outlinesOnly){paint.setShader(new LinearGradient(0,0,0,getHeight(),new int[]{0xff0d2534,WATER,0xff0b202e},null,Shader.TileMode.CLAMP));c.drawPaint(paint);paint.setShader(null);}
        c.save();c.translate(ox,oy);c.scale(u,u);float left=-ox/u,right=(getWidth()-ox)/u,top=-oy/u,bottom=(getHeight()-oy)/u;
        for(int world=-1;world<=1;world++){float shift=world*360; c.save();c.translate(shift,0);RectF viewport=new RectF(left-shift,top,right-shift,bottom);
            if(!outlinesOnly&&terrain!=null&&zoom<16){c.drawBitmap(terrain,null,new RectF(-180,-180,180,180),terrainPaint);}else if(!outlinesOnly){paint.setStyle(Paint.Style.FILL);for(Shape s:shapes)if(RectF.intersects(viewport,s.bounds)){paint.setColor(s.color);c.drawPath(s.path,paint);}}
            if(!outlinesOnly)region(c,viewport);
            atlas.draw(c,viewport,u);
            paint.setStyle(Paint.Style.STROKE);
            if(zoom<4&&terrain==null){
                paint.setStrokeWidth(dp(2.3f)/u);
                paint.setColor(0x2615e3ed);
                for(Shape s:shapes)if(RectF.intersects(viewport,s.bounds))c.drawPath(s.path,paint);
            }
            paint.setColor(zoom<4?0x524fd4d9:0xb94fddd9);paint.setStrokeWidth(dp(zoom>6?.65f:.45f)/u);for(Shape s:shapes)if(RectF.intersects(viewport,s.bounds))c.drawPath(s.path,paint);
            paint.setColor(0x2250b1c3);paint.setStrokeWidth(dp(.55f)/u);int step=zoom>=24?2:zoom>12?5:zoom>4?15:30;for(int i=-180;i<=180;i+=step)c.drawLine(i,-180,i,180,paint);for(int i=-80;i<=80;i+=step)c.drawLine(-180,merc(i),180,merc(i),paint);
            c.restore();
        }c.restore();paint.setStyle(Paint.Style.FILL);
    }
    void clusters(){displayed.clear();for(Pin p:pins){if(!visible(p))continue;float x=x(p.lon),y=y(p.lat);if(x<-dp(16)||x>getWidth()+dp(16)||y<-dp(16)||y>getHeight()+dp(16))continue;Group found=null;if(!p.category.equals("Home"))for(Group g:displayed)if(!g.items.get(0).category.equals("Home")&&Math.hypot(g.x-x,g.y-y)<dp(20)){found=g;break;}if(found==null)displayed.add(new Group(p,x,y));else found.add(p,x,y);}}
    void marker(Canvas c,Group g){Pin p=g.items.get(0);boolean multi=g.items.size()>1,home=p.category.equals("Home");int color=p.color;if(multi){for(Pin other:g.items)if(other.color!=color){color=0xff8fc8ff;break;}}float x=g.x,y=g.y,r=dp(multi?10:home?7:7.5f);int severity=0;boolean recent=false;for(Pin item:g.items){severity=Math.max(severity,item.priority);Long seen=firstSeen.get(item.key);if(!item.stale&&!item.category.equals("Home")&&seen!=null&&phase-seen<12000)recent=true;}if(Engine.prefs(getContext()).getBoolean("animate_threats",true)&&!home&&(recent||severity>=3)&&severity>0){animated=true;float t=(phase%2000)/2000f;paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(1.4f));paint.setColor(ThreatPriority.color(severity));paint.setAlpha((int)(150*(1-t)));c.drawCircle(x,y,r+dp(2)+t*dp(10),paint);paint.setAlpha(255);paint.setStyle(Paint.Style.FILL);}
        paint.setStyle(Paint.Style.FILL);paint.setColor(color);paint.setShader(new RadialGradient(x,y,r*2.1f,new int[]{color,(color&0xffffff)|0x66000000,(color&0xffffff)},new float[]{0,.40f,1},Shader.TileMode.CLAMP));c.drawCircle(x,y,r*2.1f,paint);paint.setShader(null);paint.setAlpha(255);
        if(severity>=3){
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(1.5f));paint.setColor(ThreatPriority.color(severity));
            c.drawCircle(x,y,r+dp(4),paint);paint.setStyle(Paint.Style.FILL);
        }
        paint.setColor(0xff08131c);c.drawCircle(x,y,r,paint);paint.setColor(color);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(1.15f));c.drawCircle(x,y,r,paint);paint.setStyle(Paint.Style.FILL);
        if(multi){String s=String.valueOf(g.items.size());paint.setTextSize(dp(11));paint.setTypeface(Typeface.DEFAULT_BOLD);c.drawText(s,x-paint.measureText(s)/2,y+dp(4),paint);return;}
        if(home){c.drawCircle(x,y,dp(3.5f),paint);return;}
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(1.5f));paint.setStrokeJoin(Paint.Join.ROUND);paint.setStrokeCap(Paint.Cap.ROUND);Path path=new Path();
        if(p.category.equals("Earthquakes")){path.moveTo(x-r*.65f,y);path.lineTo(x-r*.35f,y);path.lineTo(x-r*.13f,y-r*.5f);path.lineTo(x+r*.13f,y+r*.45f);path.lineTo(x+r*.35f,y);path.lineTo(x+r*.65f,y);}
        else if(p.category.equals("Volcanoes")){path.moveTo(x-r*.62f,y+r*.45f);path.lineTo(x,y-r*.55f);path.lineTo(x+r*.62f,y+r*.45f);path.close();}
        else if(p.category.equals("Storms")){for(int i=0;i<23;i++){double a=i*.35;float rr=r*i/32f;float xx=x+(float)Math.cos(a)*rr,yy=y+(float)Math.sin(a)*rr;if(i==0)path.moveTo(xx,yy);else path.lineTo(xx,yy);}}else if(p.category.equals("Floods / tsunami")){path.moveTo(x-r*.7f,y);path.quadTo(x-r*.35f,y-r*.5f,x,y);path.quadTo(x+r*.35f,y+r*.5f,x+r*.7f,y);}else if(p.category.equals("Fires")){path.moveTo(x,y-r*.65f);path.cubicTo(x+r*.1f,y-r*.12f,x+r*.75f,y-r*.08f,x+r*.48f,y+r*.35f);path.cubicTo(x+r*.1f,y+r*.78f,x-r*.63f,y+r*.48f,x-r*.44f,y);path.close();}
        else {path.moveTo(x,y-r*.6f);path.lineTo(x+r*.55f,y+r*.48f);path.lineTo(x-r*.55f,y+r*.48f);path.close();}
        if(p.category.equals("Fires")||p.category.equals("Floods / tsunami")){
            int side=Math.round(r*1.45f);
            FieldArt symbol=new FieldArt(p.category,color,side);
            symbol.setBounds((int)x-side/2,(int)y-side/2,(int)x-side/2+side,(int)y-side/2+side);
            symbol.draw(c);
        }else c.drawPath(path,paint);paint.setStyle(Paint.Style.FILL);
    }
    void drawTelemetry(Canvas c){if(!gpsWanted)return;android.location.Location f=deviceFix;boolean fresh=f!=null&&android.os.SystemClock.elapsedRealtimeNanos()-f.getElapsedRealtimeNanos()<15000000000L;String s="GPS • waiting for fresh fix";if(fresh){float x=x(f.getLongitude()),y=y(f.getLatitude());float metresPerPx=(float)(111320*Math.cos(Math.toRadians(f.getLatitude()))/unit());if(metresPerPx>0&&f.hasAccuracy()){paint.setStyle(Paint.Style.FILL);paint.setColor(0x3347f4e6);c.drawCircle(x,y,Math.min(dp(200),f.getAccuracy()/metresPerPx),paint);}paint.setColor(0xff45f4e6);c.drawCircle(x,y,dp(6),paint);paint.setColor(Color.WHITE);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(1.6f));c.drawCircle(x,y,dp(6),paint);paint.setStyle(Paint.Style.FILL);s=String.format(Locale.US,"GPS ±%.0f m%s",f.hasAccuracy()?f.getAccuracy():0,f.hasSpeed()?String.format(Locale.US," • %.1f km/h",f.getSpeed()*3.6):"");}float left=dp(9),top=dp(42);paint.setColor(0xe6091923);c.drawRoundRect(left,top,left+dp(220),top+dp(25),dp(7),dp(7),paint);label(c,s,left+dp(6),top+dp(17),0xff82f2e9,11,true);}
    @Override protected void onDraw(Canvas c){super.onDraw(c);phase=android.os.SystemClock.elapsedRealtime();animated=false;drawBase(c);boolean complete=detail.draw(c);if(detail.mode==4&&detail.loaded>0)base(c,true);radar.draw(c);if(air!=null)air.surface(c);clusters();if(!complete||detail.mode>=3)atlas.labels(c);for(Group g:displayed)marker(c,g);
        float margin=dp(10),bottom=getHeight()-dp(31);paint.setColor(0xdc091923);c.drawRoundRect(margin,dp(9),margin+dp(76),dp(32),dp(6),dp(6),paint);label(c,"N  ↑  /  "+(detail.eligible()?"Z"+detail.level:String.format(Locale.US,"%.1f×",zoom)),margin+dp(8),dp(25),0xffa9e7df,11,true);
        double kmPerPx=111.32*Math.cos(Math.toRadians(inverse(centerY)))/unit();double maxKm=Math.max(.001,kmPerPx*dp(86)),pow=Math.pow(10,Math.floor(Math.log10(maxKm))),length=Math.max(pow,Math.floor(maxKm/pow)*pow);float w=(float)(length/kmPerPx);
        paint.setColor(0xc704111f);c.drawRoundRect(margin-dp(5),bottom-dp(21),margin+w+dp(5),bottom+dp(5),dp(4),dp(4),paint);
        paint.setColor(0xffdaeef4);paint.setStrokeWidth(dp(1.5f));c.drawLine(margin,bottom,margin+w,bottom,paint);c.drawLine(margin,bottom-dp(4),margin,bottom,paint);c.drawLine(margin+w,bottom-dp(4),margin+w,bottom,paint);label(c,length<1?String.format(Locale.US,"%.0f m",length*1000):String.format(Locale.US,"%.0f km",length),margin,bottom-dp(7),0xff9ebac5,10,false);
        paint.setColor(0xee06131e);c.drawRect(0,getHeight()-dp(21),getWidth(),getHeight(),paint);
        String source=air!=null&&air.visible()&&air.smoke?(air.historyMode?"NOAA HMS  ·  Historical plume analysis":"ECCC GeoMet  ·  Wildfire smoke forecast"):radar.enabled?(air!=null&&air.visible()&&(air.offset>0||air.historyMode)?"Current radar hidden during playback":radar.label()):detail.label();
        paint.setTextSize(dp(10));
        label(c,android.text.TextUtils.ellipsize(source,new android.text.TextPaint(paint),getWidth()-margin*2,android.text.TextUtils.TruncateAt.END).toString(),margin,getHeight()-dp(7),0xffc6e0ea,10,false);
        drawTelemetry(c);if(animated&&isShown()&&isAttachedToWindow()&&Engine.prefs(getContext()).getBoolean("animate_threats",true))postInvalidateDelayed(100);
    }
}
