package org.watchtower.alert;
import android.app.AlertDialog;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;
import static org.watchtower.alert.FlowMath.*;

/** Map-only weather supervisor. Coordinates supplied to providers describe the visible region. */
final class AirLayers {
    final MainActivity a;
    final WorldMap map;
    final WindView windView;
    final LinearLayout panel,timeline;
    final Button windButton,smokeButton,fireButton,play,info;
    final TextView status,when;
    final SeekBar slider;
    final Handler ui=new Handler(Looper.getMainLooper());
    final ExecutorService io=Executors.newFixedThreadPool(4);
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    final Matrix matrix=new Matrix();
    boolean wind,smoke,fire,playing,moving=true,expanded,resumed,closed;
    int offset;
    long base=hour(System.currentTimeMillis());
    Box box;
    Map<Long,FlowMath.Grid> grids=Collections.emptyMap();
    List<FlowFeeds.Station> stations=Collections.emptyList();
    FlowFeeds.Perimeters borders=new FlowFeeds.Perimeters();
    Map<Long,SmokeFrame> images=new HashMap<>();
    static final int WIND=0,OBS=1,SMOKE=2,FIRE=3;
    final long[] intervals={900000,120000,600000,300000,900000};
    final long[] attempts=new long[5],success=new long[5];
    final String[] states=new String[5];
    final Future<?>[] tasks=new Future<?>[5];
    volatile int generation;
    final int[] serial=new int[5];
    boolean running(int k){return tasks[k]!=null;}
    boolean active(){return wind||smoke||fire;}
    boolean visible(){return !closed&&expanded&&resumed&&active()&&map.isAttachedToWindow()&&map.isShown();}
    long valid(){return base+offset*HOUR;}
    FlowMath.Grid grid(){return wind&&!historyMode&&recent(success[WIND],System.currentTimeMillis(),30*60000L)?grids.get(valid()):null;}
    boolean covered(){return map.zoom>=4&&box!=null&&box.fits(map.centerLon,map.centerY,map.getWidth()/map.unit(),map.getHeight()/map.unit());}
    static String clock(long ms){return ms<=0?"—":DateTimeFormatter.ofPattern("HH:mm",Locale.US).withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(ms));}
    static String stamp(long ms){return ms<=0?"unavailable":DateTimeFormatter.ofPattern("MMM d, HH:mm z",Locale.US).withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(ms));}
    static String age(long ms){
        if(ms<=0)return "unknown age";
        long mins=(System.currentTimeMillis()-ms)/60000;
        if(mins< -2)return "future time";
        return mins<1?"just now":mins<60?mins+" min ago":mins<1440?mins/60+" h ago":mins/1440+" d ago";
    }
    AirLayers(MainActivity host,WorldMap m,FrameLayout frame,LinearLayout parent){
        a=host;map=m;map.air=this;
        windView=new WindView(this);frame.addView(windView,new FrameLayout.LayoutParams(-1,-1));
        panel=a.vertical();parent.addView(panel);
        LinearLayout row=a.row();panel.addView(row);
        windButton=control(row,"Wind",()->toggle(WIND));
        smokeButton=control(row,"Smoke",()->toggle(SMOKE));
        fireButton=control(row,"Fire edge",()->toggle(FIRE));
        info=control(row,"Sources",this::details);
        sourceRow=a.row();panel.addView(sourceRow);
        forecast=control(sourceRow,"Forecast",()->changeMode(false));
        observed=control(sourceRow,"Satellite history",()->changeMode(true));
        control(sourceRow,"Plume  ↗",this::findPlume);
        timeline=a.row();timeline.setGravity(Gravity.CENTER_VERTICAL);panel.addView(timeline);
        play=a.button("▶ Play");play.setPadding(0,0,0,0);play.setOnClickListener(v->play(!playing));
        timeline.addView(play,new LinearLayout.LayoutParams(a.dp(69),a.dp(43)));
        slider=new SeekBar(a);slider.setMax(6);slider.setContentDescription("Forecast hours ahead");
        slider.setProgressTintList(android.content.res.ColorStateList.valueOf(MainActivity.TEAL));
        slider.setThumbTintList(android.content.res.ColorStateList.valueOf(MainActivity.TEAL));
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar bar,int value,boolean user){if(user){play(false);seek(value);}}
            public void onStartTrackingTouch(SeekBar bar){play(false);}
            public void onStopTrackingTouch(SeekBar bar){}
        });
        timeline.addView(slider,new LinearLayout.LayoutParams(0,a.dp(44),1));
        when=a.value("",13,0xffe2fafa);timeline.addView(when);
        status=a.text("",12,0xffc8e2eb);status.setPadding(a.dp(8),a.dp(5),a.dp(7),a.dp(6));
        status.setBackground(a.panel(0xff091c2a,0xff244453,8));status.setOnClickListener(v->details());panel.addView(status);
        panel.setVisibility(View.GONE);
        update();
    }
    Button control(LinearLayout row,String title,Runnable fn){
        Button b=a.button(title);b.setPadding(0,0,0,0);row.addView(b,a.weighted());
        b.setOnClickListener(v->{a.feedback(v);fn.run();});return b;
    }
    void toggle(int id){
        if(id==WIND)wind=!wind;
        if(id==SMOKE)smoke=!smoke;
        if(id==FIRE)fire=!fire;
        boolean on=id==WIND?wind:id==SMOKE?smoke:fire;
        if(on&&map.zoom<4){
            double lat=44.0521,lon=-123.0868;
            boolean saved=Engine.prefs(a).contains("point");
            if(saved){
                String[] point=Engine.point(a).split(",");
                lat=Double.parseDouble(point[0]);lon=Double.parseDouble(point[1]);
            }
            boolean us=lat>=24&&lat<=50&&lon>=-125&&lon<=-66;
            if(id!=WIND&&(!saved||!us))region(38,-97,5.1f);
            else region(lat,lon,36);
        }
        if(!smoke){historyMode=false;play(false);}
        if(id==WIND&&on&&historyMode)historyMode=false;
        if(!wind&&!smoke){play(false);offset=0;}
        cancelUnused();
        if(!active())pause();
        update();kick();map.invalidate();
    }
    void region(double lat,double lon,float zoom){
        map.atlas.target=null;map.centerLon=(float)lon;map.centerY=WorldMap.merc(lat);
        map.zoom=zoom;map.clamp();map.invalidate();
    }
    void setExpanded(boolean yes){
        expanded=yes;panel.setVisibility(yes?View.VISIBLE:View.GONE);
        windView.setVisibility(yes?View.VISIBLE:View.GONE);
        if(!yes)pause();else{update();kick();}
    }
    void resume(){resumed=true;kick();}
    void stop(){resumed=false;pause();}
    void pause(){
        ui.removeCallbacks(refresh);play(false);generation++;
        for(int i=0;i<5;i++)cancel(i);
    }
    void close(){closed=true;pause();io.shutdownNow();images.clear();}
    void cancel(int i){serial[i]++;
        if(tasks[i]!=null){tasks[i].cancel(true);tasks[i]=null;states[i]=null;}
    }
    boolean enabled(int i){return i==WIND||i==OBS?wind&&!historyMode:i==SMOKE?smoke&&!historyMode:i==HMS?smoke&&historyMode:fire;}
    void cancelUnused(){for(int i=0;i<5;i++)if(!enabled(i))cancel(i);}
    void play(boolean yes){
        playing=yes&&(wind||smoke);play.setText(playing?"Ⅱ Pause":"▶ Play");
        ui.removeCallbacks(step);if(playing)ui.postDelayed(step,1700);
    }
    final Runnable step=new Runnable(){public void run(){
        if(!playing||!visible()){play(false);return;}
        if(historyMode){if(hours.isEmpty()){play(false);return;}seek((selected+1)%hours.size());}else seek((offset+1)%7);ui.postDelayed(this,1700);
    }};
    void seek(int h){if(historyMode)selected=Math.max(0,Math.min(h,hours.size()-1));else offset=Math.max(0,Math.min(h,6));update();map.invalidate();}
    void kick(){ui.removeCallbacks(refresh);if(expanded&&resumed&&active()&&!closed)ui.postDelayed(refresh,120);}
    float oldLon=Float.NaN,oldY,oldUnit;int ow,oh;
    void viewport(){
        if(!visible())return;
        if(oldLon!=map.centerLon||oldY!=map.centerY||oldUnit!=map.unit()||ow!=map.getWidth()||oh!=map.getHeight()){
            oldLon=map.centerLon;oldY=map.centerY;oldUnit=map.unit();ow=map.getWidth();oh=map.getHeight();
            ui.removeCallbacks(refresh);ui.postDelayed(refresh,650);
            windView.invalidate();
        }
    }
    final Runnable refresh=()->check();
    void check(){
        if(!visible()||map.getWidth()==0)return;
        ui.removeCallbacks(refresh);ui.postDelayed(refresh,10000);
        long now=System.currentTimeMillis();base=hour(now);
        if(map.zoom<4){if(playing)play(false);update();map.invalidate();return;}
        if(!covered()){
            generation++;
            cancel(HMS);for(int k=0;k<4;k++){cancel(k);success[k]=0;states[k]=null;}
            grids=Collections.emptyMap();stations=Collections.emptyList();borders=new FlowFeeds.Perimeters();images.clear();
            double size=Math.max(.005,Math.max(map.getWidth(),map.getHeight())/map.unit()*1.28);
            box=new Box(map.centerLon,map.centerY,Math.min(165,size));
        }
        if(NetMode.bulk(a)){
            for(int i=0;i<5;i++){
                if(!enabled(i)||running(i))continue;
                if(i!=WIND&&box.wraps()){states[i]="crosses date line";continue;}
                if(i==FIRE&&!box.lower48()){states[i]="contiguous US only";continue;}
                if(i==SMOKE&&(box.cx+box.span/2< -170||box.cx-box.span/2> -45||latitude(box.cy-box.span/2)<20)){states[i]="outside North America";continue;}
                if(i==OBS&&box.span>35){states[i]="zoom in";continue;}
                long since=SystemClock.elapsedRealtime()-attempts[i];
                long wait=i==WIND?12000:i==OBS?10000:5000;
                if(success[i]>0&&recent(success[i],now,intervals[i])&&!gridsMissing(i))continue;
                if(attempts[i]>0&&since<(states[i]!=null?60000:wait))continue;
                request(i);
            }
        }
        update();map.invalidate();
    }
    boolean gridsMissing(int k){return k==WIND&&!grids.containsKey(base)||k==SMOKE&&!images.containsKey(base);}
    private <T> void run(int id,Callable<T> action,java.util.function.Consumer<T> accept){
        int token=generation,sequence=++serial[id];attempts[id]=SystemClock.elapsedRealtime();states[id]=null;
        FutureTask<Void> task=new FutureTask<Void>(()->{
            T payload=null;
            try{if(NetMode.bulk(a))payload=action.call();}catch(Exception ignored){}
            final T result=payload;
            ui.post(()->{
                if(token!=generation||closed||sequence!=serial[id])return;
                tasks[id]=null;
                if(!enabled(id))return;
                if(result==null)states[id]="unavailable";
                else{accept.accept(result);success[id]=System.currentTimeMillis();states[id]=null;}
                update();map.invalidate();
            });
            return null;
        });
        tasks[id]=task;io.execute(task);
    }
    void request(int id){
        Box b=box;long t=base;
        switch(id){
            case WIND:run(id,()->FlowFeeds.loadWind(n->{
                if(Thread.currentThread().isInterrupted()||!NetMode.bulk(a))throw new InterruptedException();
                return FlowFeeds.get(FlowFeeds.windUrl(b,n));
            },t),r->grids=r);break;
            case OBS:run(id,()->FlowFeeds.stations(FlowFeeds.get(FlowFeeds.stationUrl(b)),System.currentTimeMillis()),r->stations=r);break;
            case FIRE:run(id,()->FlowFeeds.fires(FlowFeeds.get(FlowFeeds.fireUrl(b))),r->borders=r);break;
            case SMOKE:requestSmoke(b,t);break;
            case HMS:requestHms();break;
        }
    }
    String state(int id){
        if(map.zoom<4)return "zoom in";
        if(!covered())return "reframing";
        if(running(id))return "updating…";
        if(states[id]!=null)return states[id];
        if(!NetMode.bulk(a))return "offline or limited";
        return success[id]==0?"waiting…":"checked "+clock(success[id]);
    }
    static String describe(FlowMath.Vector v){
        if(v.speed()<.5)return "Calm";
        return String.format(Locale.US,"%s %.0f mph",Atmosphere.direction(v.from()),v.speed());
    }
    static String measured(FlowFeeds.Station s){
        String direction=Double.isFinite(s.direction)?Atmosphere.direction(s.direction):"Variable";
        return String.format(Locale.US,"%s   ·   %s %.0f mph",s.id,direction,s.speed)+(s.gust>0?String.format(Locale.US,"  gust %.0f",s.gust):"");
    }
    void findPlume(){
        if(!covered()||map.zoom<4){Toast.makeText(a,"Zoom in and wait for the selected layer.",Toast.LENGTH_SHORT).show();return;}
        play(false);
        double best=0,x=0,y=0;
        if(historyMode){
            for(SmokeFrame.Plume plume:plumes){
                if(!plume.covers(historyTime()))continue;
                RectF b=plume.shape.bounds;
                if(Math.abs(box.u(b.centerX())-.5)>.5||Math.abs(box.v(b.centerY())-.5)>.5)continue;
                double weight=b.width()*b.height();
                if(weight>best){best=weight;x=b.centerX();y=b.centerY();}
            }
        }else{
            SmokeFrame frame=currentSmoke();
            if(frame!=null)for(int i=0;i<frame.cells.length;i++){
                if(frame.cells[i]>best){
                    best=frame.cells[i];x=box.cx+box.span*((i%32+.5)/32-.5);
                    y=box.cy+box.span*((i/32+.5)/32-.5);
                }
            }
        }
        if(best==0){Toast.makeText(a,"No mapped plume found in the loaded region for this hour. Check coverage.",Toast.LENGTH_LONG).show();return;}
        region(latitude(y),x,Math.min(map.detail.mode==0?48:map.detail.mode>=3?Math.max(1,65536f/map.getWidth()):160,map.zoom*2.4f));
    }
    void update(){
        for(Button b:new Button[]{windButton,smokeButton,fireButton}){
            boolean enabled=b==windButton?wind:b==smokeButton?smoke:fire;
            a.style(b,enabled);b.setSelected(enabled);
            b.setContentDescription(b.getText()+(enabled?", on":", off"));
        }
        if(expanded){
            a.summary.setVisibility(active()?View.GONE:View.VISIBLE);
            View frame=(View)map.getParent();
            int height=a.getResources().getDisplayMetrics().heightPixels,width=a.getResources().getDisplayMetrics().widthPixels;
            int room=smoke?(wind||fire?486:462):wind?410:360;
            int target=Math.max(a.dp(224),Math.min(height-a.dp(room),width*82/100));
            if(frame.getLayoutParams().height!=target){frame.getLayoutParams().height=target;frame.requestLayout();}
        }
        sourceRow.setVisibility(smoke?View.VISIBLE:View.GONE);
        a.style(observed,historyMode);a.style(forecast,!historyMode);
        timeline.setVisibility(wind||smoke?View.VISIBLE:View.GONE);
        status.setVisibility(active()?View.VISIBLE:View.GONE);
        slider.setMax(historyMode?Math.max(1,hours.size()-1):6);slider.setProgress(historyMode?selected:offset);
        slider.setContentDescription(historyMode?"Smoke observation hour":"Forecast hours ahead");
        play.setEnabled(historyMode?hours.size()>1:(wind&&grids.size()>1)||(smoke&&images.size()>1));
        when.setText(historyMode?(hours.isEmpty()?"NOAA HMS":stamp(historyTime()).replaceFirst(" [A-Z]+$","")):clock(valid())+"  ·  +"+offset+"h");
        if(!active()){windView.invalidate();return;}
        StringBuilder msg=new StringBuilder();
        if(wind&&!historyMode){
            FlowMath.Grid g=grid();FlowMath.Vector mid=new FlowMath.Vector();
            boolean ready=covered()&&g!=null&&g.sample(box.u(map.centerLon),box.v(map.centerY),mid);
            msg.append("10 m wind   /   ");
            if(ready){
                msg.append(mid.speed()<.5?"":"From ").append(describe(mid));
                if(Double.isFinite(mid.gust))msg.append(String.format(Locale.US,"   ·   Gust %.0f",mid.gust));
                if(g.N==FlowMath.Grid.COARSE)msg.append("  ·  coarse");
                if(states[WIND]!=null||!NetMode.bulk(a))msg.append("  ·  saved");
            }else msg.append(state(WIND));
            if(offset==0){
                FlowFeeds.Station near=closest();
                msg.append("\n").append(near==null?"Stations   /   "+state(OBS):measured(near)+"   ·   "+age(near.time));
            }
        }
        if(historyMode&&smoke){
            msg.append("NOAA satellite   /   ");
            if(hours.isEmpty())msg.append(state(HMS));
            else msg.append("Light yellow · Medium orange · Heavy pink\nObserved hour, ").append(age(historyTime())).append(wind?" · Wind paused":"");
        }else if(smoke){
            if(msg.length()>0)msg.append("\n");
            SmokeFrame f=currentSmoke();
            msg.append("Surface smoke   /   ").append(f==null?(running(SMOKE)||images.isEmpty()?state(SMOKE):"frame unavailable"):"ECCC model   ·   "+clock(f.time));
        }
        if(fire){
            if(msg.length()>0)msg.append("\n");
            msg.append("US fire edges   /   ");
            if(edgesReady())msg.append(borders.areas.size()).append(borders.partial?"+ partial":" in region").append("   ·   checked ").append(age(success[FIRE]));
            else if(success[FIRE]>0&&covered())msg.append("stale, outlines hidden");
            else msg.append(state(FIRE));
        }
        status.setText(msg);windView.invalidate();
    }
    FlowFeeds.Station closest(){
        if(!covered()||!wind)return null;
        FlowFeeds.Station best=null;double distance=Double.MAX_VALUE;
        for(FlowFeeds.Station s:stations){
            float x=map.x(s.lon),y=map.y(s.lat);
            if(!recent(s.time,System.currentTimeMillis(),5400000)||x<0||x>map.getWidth()||y<0||y>map.getHeight())continue;
            double d=Math.hypot(x-map.getWidth()/2f,y-map.getHeight()/2f);
            if(d<distance){best=s;distance=d;}
        }
        return best;
    }
    boolean edgesReady(){return fire&&covered()&&recent(success[FIRE],System.currentTimeMillis(),1800000L);}
    void transform(){
        float u=map.unit();
        matrix.setScale(u,u);matrix.postTranslate(map.getWidth()/2f-map.centerLon*u,map.getHeight()/2f-map.centerY*u);
    }
    void surface(Canvas c){
        viewport();if(!visible()||!covered()||map.zoom<4)return;
        if(smoke)c.drawColor(0xa6000b17);
        else if(wind&&!historyMode&&grid()!=null)c.drawColor(0x47010c1c);
        SmokeFrame f=currentSmoke();
        if(f!=null){
            float size=(float)(box.span*map.unit());
            float x=map.x(box.cx)-size/2,y=map.getHeight()/2f+(float)(box.cy-map.centerY)*map.unit()-size/2;
            p.setAlpha(250);c.drawBitmap(f.image,null,new RectF(x,y,x+size,y+size),p);p.setAlpha(255);
        }
        drawPlumes(c);
        if(edgesReady()){
            transform();c.save();c.concat(matrix);
            for(FlowFeeds.Area area:borders.areas){
                boolean fresh=recent(area.time,System.currentTimeMillis(),24*HOUR);
                p.setStyle(Paint.Style.FILL);p.setColor(fresh?0x89f56222:0x699a7768);c.drawPath(area.outline,p);
                p.setStyle(Paint.Style.STROKE);p.setColor(fresh?0xffffab5c:0xffe1c2a6);
                p.setStrokeWidth(map.dp(1.5f)/map.unit());p.setStrokeJoin(Paint.Join.ROUND);
                c.drawPath(area.outline,p);
                if(area.bounds.width()*map.unit()<map.dp(6)&&area.bounds.height()*map.unit()<map.dp(6)){
                    c.drawCircle(area.bounds.centerX(),area.bounds.centerY(),map.dp(3.5f)/map.unit(),p);
                }
            }
            c.restore();p.setStyle(Paint.Style.FILL);
        }
    }
    void details(){
        StringBuilder text=new StringBuilder();
        text.append(historyMode?"Satellite hour ":"Forecast valid ").append(stamp(historyMode?historyTime():valid())).append(". The slider changes wind and smoke together. +0h starts at the current clock hour.\n\n");
        text.append("WIND   ·   Open-Meteo\nThe center estimate uses a 7 × 7 regional grid of model winds 10 m above ground. Coarse means a 3 × 3 backup grid is in use. The bearing is where wind comes from. Arrows travel downwind. Streak speed is illustrative. Tap a point for its interpolated forecast.\n");
        text.append("Blue under 8 mph, mint 8–15, yellow 16–24, orange 25–39, pink 40+.\n");
        text.append("White labels show measured station speeds in mph. NOAA METAR observations up to 90 minutes old appear only at +0h. Stations can differ from local conditions.\n");
        if(wind)text.append("Wind checked ").append(stamp(success[WIND])).append(" · Stations ").append(stamp(success[OBS])).append("\n");
        text.append("\nSMOKE FORECAST   ·   ECCC GeoMet\nRAQDPS model of surface PM2.5 associated with wildfire smoke in Canada and the US. Tap Plume to zoom toward an area with shading. This selects coverage, not the highest concentration. Each frame is an hourly forecast. Smoke can move differently from surface wind. Empty shading is not an air quality reading. Check local advisories.\n\nSATELLITE HISTORY   ·   NOAA HMS\nPlumes are shown for the hours their reported observation windows overlap. The same shape may persist over multiple hours. Daylight imagery can miss smoke under clouds. Densities describe the atmospheric column, not exposure at ground level. Wind and current radar are hidden during history.\n");
        if(smoke){
            if(historyMode)text.append("Satellite feed checked ").append(stamp(success[HMS])).append("\n");
            SmokeFrame f=currentSmoke();
            if(f!=null)text.append("Forecast reference ").append(stamp(f.issue)).append("\n");
            text.append(images.size()).append(" forecast frames available. Checked ").append(stamp(success[SMOKE])).append("\n");
        }
        text.append("\nWILDFIRES   ·   NIFC WFIGS\nLatest reported outlines stay fixed during playback. Tan means the geometry is over 24 hours old or undated. A small circle marks an outline too small to see. Map edges can lag the fire and do not define evacuation zones.\n");
        if(fire)text.append("Checked ").append(stamp(success[FIRE])).append(borders.partial?" · partial results":"").append("\n");
        text.append("\nWhile open, the map checks stations every 2 minutes, fire edges every 5, smoke every 10 and model winds every 15. Providers can update less often. Map requests send the region in view. Times use this device’s clock.");
        AlertDialog.Builder d=new AlertDialog.Builder(a).setTitle("Map sources & timing").setMessage(text)
            .setPositiveButton("Close",null).setNeutralButton(moving?"Pause streaks":"Animate streaks",(dialog,i)->{moving=!moving;windView.invalidate();});
        if(smoke&&!historyMode&&!fire)d.setNegativeButton("Forecast legend",(dialog,i)->a.external(SmokeFrame.LEGEND));
        else if(edgesReady()&&!borders.areas.isEmpty())d.setNegativeButton("Fire list",(dialog,i)->list());
        d.show();
    }
    void list(){
        List<FlowFeeds.Area> rows=new ArrayList<>(borders.areas);String[] labels=new String[rows.size()];
        for(int i=0;i<labels.length;i++)labels[i]=rows.get(i).name+"   ·   "+age(rows.get(i).time);
        new AlertDialog.Builder(a).setTitle("Mapped fire perimeters").setItems(labels,(d,i)->showFire(rows.get(i))).setNegativeButton("Close",null).show();
    }
    void showFire(FlowFeeds.Area area){
        String title=area.name;
        String detail="WFIGS   /   Mapped "+stamp(area.time)+"\n"+(Double.isFinite(area.acres)?String.format(Locale.US,"%,.0f mapped acres\n",area.acres):"")+"\nReported extent only. The actual fire can extend beyond this line. Follow current official evacuation information.";
        new AlertDialog.Builder(a).setTitle(title).setMessage(detail).setPositiveButton("Close",null).setNeutralButton("Center",(d,i)->{
            map.centerLon=area.bounds.centerX();map.centerY=area.bounds.centerY();map.atlas.target=null;
            map.zoom=Math.min(map.detail.mode==0?48:300,Math.max(map.zoom,200f/Math.max(.001f,Math.max(area.bounds.width(),area.bounds.height()))));map.clamp();map.invalidate();
        }).show();
    }
    boolean inspect(float x,float y,boolean includeWind){
        if(!visible()||!covered())return false;
        FlowFeeds.Station s=windView.hit(x,y);
        if(s!=null){
            new AlertDialog.Builder(a).setTitle("Measured station wind").setMessage(measured(s)+"\nObserved "+stamp(s.time)+"\n"+age(s.time)+"  ·  NOAA Aviation Weather Center\n\nThe direction is where the wind came from at the station.").setPositiveButton("Close",null).show();return true;
        }
        if(edgesReady()){
            transform();
            for(FlowFeeds.Area area:borders.areas){
                RectF screen=new RectF();matrix.mapRect(screen,area.bounds);screen.inset(-map.dp(10),-map.dp(10));
                if(!screen.contains(x,y))continue;
                Path actual=new Path();area.outline.transform(matrix,actual);
                Region region=new Region();region.setPath(actual,new Region(0,0,map.getWidth(),map.getHeight()));
                if(region.contains((int)x,(int)y)||Math.hypot(x-screen.centerX(),y-screen.centerY())<map.dp(10)){showFire(area);return true;}
            }
        }
        if(includeWind&&wind&&!historyMode&&windView.sample(grid(),x,y)){
            FlowMath.Vector v=windView.value;
            double lon=wrap(map.centerLon+(x-map.getWidth()/2f)/map.unit()),lat=latitude(map.centerY+(y-map.getHeight()/2f)/map.unit());
            String detail=String.format(Locale.US,"%.3f°, %.3f°\n",lat,lon)+stamp(valid())+"\n\n"+(v.speed()<.5?"Calm":"From "+describe(v)+" toward "+Atmosphere.direction(v.from()+180))+(Double.isFinite(v.gust)?String.format(Locale.US,"\nGusts %.0f mph",v.gust):"")+"\n\nOpen-Meteo 10 m model estimate interpolated from the map grid. Checked "+stamp(success[WIND])+".";
            new AlertDialog.Builder(a).setTitle("Wind at this point").setMessage(detail).setPositiveButton("Close",null).show();return true;
        }
        return false;
    }
    void requestSmoke(Box b,long start){
        int token=generation,seq=++serial[SMOKE];
        attempts[SMOKE]=SystemClock.elapsedRealtime();states[SMOKE]=null;
        tasks[SMOKE]=io.submit(()->{
            int count=0;
            try{
                SmokeFrame.Catalog catalog=SmokeFrame.catalog(FlowFeeds.get(SmokeFrame.META));
                if(catalog.issue!=0&&!recent(catalog.issue,System.currentTimeMillis(),30*HOUR))throw new java.io.IOException();
                // Show the earliest frames first. Retry each transient failure once,
                // after the other hours, without ever substituting a nearby hour.
                List<Long> queue=new ArrayList<>();
                for(int k=0;k<=6;k++)if(catalog.available(start+k*HOUR))queue.add(start+k*HOUR);
                int initial=queue.size();
                for(int k=0;k<queue.size();k++){
                    if(k>0)Thread.sleep(k==initial?2000:350);
                    if(token!=generation||Thread.currentThread().isInterrupted()||!NetMode.bulk(a))break;
                    long t=queue.get(k);
                    try{
                        SmokeFrame frame=new SmokeFrame(t,catalog.issue,FieldData.bytes(SmokeFrame.url(b,t),1300000));
                        boolean first=count++==0;
                        ui.post(()->{
                            if(token!=generation||seq!=serial[SMOKE]||!smoke||closed)return;
                            if(first)images.clear();images.put(t,frame);success[SMOKE]=System.currentTimeMillis();
                            update();map.invalidate();
                        });
                    }catch(java.io.IOException ex){
                        String message=String.valueOf(ex.getMessage());
                        if(message.equals("HTTP 429"))break;
                        if(k<initial&&(!message.startsWith("HTTP ")||message.startsWith("HTTP 5")))queue.add(t);
                    }catch(Exception ignored){}
                }
            }catch(Exception ignored){}
            int total=count;
            ui.post(()->{
                if(token!=generation||seq!=serial[SMOKE]||closed)return;
                tasks[SMOKE]=null;
                states[SMOKE]=total==0?"forecast unavailable":total<7?"partial forecast":null;
                update();map.invalidate();
            });
        });
    }
    SmokeFrame currentSmoke(){
        return !historyMode&&smoke&&covered()&&recent(success[SMOKE],System.currentTimeMillis(),1800000)?images.get(valid()):null;
    }
    List<SmokeFrame.Plume> plumes=Collections.emptyList();
    final List<Long> hours=new ArrayList<>();
    int selected;
    boolean historyMode;
    final static int HMS=4;
    Button observed,forecast;
    LinearLayout sourceRow;
    long historyTime(){return hours.isEmpty()?0:hours.get(selected);}
    void changeMode(boolean past){
        play(false);historyMode=past;cancelUnused();offset=0;selected=Math.max(0,hours.size()-1);
        update();kick();map.invalidate();
    }
    void requestHms(){
        run(HMS,()->{
            LocalDate today=LocalDate.now(ZoneOffset.UTC);List<SmokeFrame.Plume> rows=new ArrayList<>();
            boolean returned=false;
            for(LocalDate date:new LocalDate[]{today,today.minusDays(1)}){
                if(Thread.currentThread().isInterrupted()||!NetMode.bulk(a))break;
                try{
                    String text=new String(FieldData.bytes(SmokeFrame.hmsUrl(date),5500000),java.nio.charset.StandardCharsets.UTF_8);
                    rows.addAll(SmokeFrame.plumes(text,System.currentTimeMillis()));returned=true;
                }catch(Exception ignored){}
            }
            if(!returned)throw new java.io.IOException();
            return rows;
        },this::setPlumes);
    }
    void setPlumes(List<SmokeFrame.Plume> data){
        plumes=data;SortedSet<Long> dates=new TreeSet<>();
        for(SmokeFrame.Plume plume:data)for(long t=hour(plume.start);t<=hour(plume.end);t+=HOUR)dates.add(t);
        hours.clear();hours.addAll(dates);selected=Math.max(0,hours.size()-1);
    }
    void drawPlumes(Canvas c){
        if(!historyMode||!smoke||hours.isEmpty()||!recent(historyTime(),System.currentTimeMillis(),49*HOUR))return;
        transform();c.save();c.concat(matrix);
        for(SmokeFrame.Plume plume:plumes){
            if(!plume.covers(historyTime()))continue;
            int color=plume.density==3?0xffff6082:plume.density==2?0xffff973e:0xffffdc7b;
            p.setStyle(Paint.Style.FILL);p.setColor(color);p.setAlpha(65+plume.density*20);c.drawPath(plume.shape.outline,p);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(map.dp(1.15f)/map.unit());p.setColor(color);c.drawPath(plume.shape.outline,p);
        }
        c.restore();p.setStyle(Paint.Style.FILL);
    }
}
