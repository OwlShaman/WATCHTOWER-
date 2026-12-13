package org.watchtower.alert;

import android.content.Context;
import android.os.SystemClock;
import android.util.Log;
import android.graphics.RectF;
import java.io.*;
import java.time.*;
import java.util.*;
import static org.watchtower.alert.FlowMath.*;

/** Only reads checksummed snapshots staged on the disposable emulator. */
final class FlowPreview {
    Map<Long,FlowMath.Grid> fields=Collections.emptyMap();
    List<FlowFeeds.Station> observations=Collections.emptyList();
    FlowFeeds.Perimeters fireData=new FlowFeeds.Perimeters();
    List<SmokeFrame.Plume> plumes=Collections.emptyList();
    Box region=new Box(-98,-48,72);
    Map<Long,SmokeFrame> forecast=new HashMap<>();
    final long now=System.currentTimeMillis();
    static void assertThat(boolean condition,String message){if(!condition)throw new AssertionError(message);}
    FlowPreview(Context c)throws Exception{
        String synthetic="<kml><Placemark><description>Start Time: 2026346 1300UTC End Time: 2026346 1600UTC Density: Medium</description><Polygon><outerBoundaryIs><LinearRing><coordinates>-120,44,0 -121,44,0 -121,45,0 -120,44,0</coordinates></LinearRing></outerBoundaryIs></Polygon></Placemark></kml>";
        long then=Instant.parse("2026-12-12T19:00:00Z").toEpochMilli();
        List<SmokeFrame.Plume> fixture=SmokeFrame.plumes(synthetic,then);
        assertThat(fixture.size()==1&&fixture.get(0).density==2&&fixture.get(0).covers(then-5*HOUR)&&!fixture.get(0).covers(then),"HMS observation interval");
        assertThat(SmokeFrame.plumes(synthetic,then+50*HOUR).isEmpty(),"Expired smoke must disappear");
        assertThat(SmokeFrame.plumes(synthetic.replace("-121,45","-121,145"),then).isEmpty(),"Reject invalid plume coordinates");
        assertThat(SmokeFrame.hmsUrl(LocalDate.of(2026,12,12)).endsWith("2026/12/hms_smoke20261212.kml"),"HMS date path");
        String sample="<Layer><Name>"+SmokeFrame.LAYER+"</Name><Dimension name='time'>2026-12-12T19:00:00Z/2026-12-12T21:00:00Z/PT1H</Dimension></Layer>";
        assertThat(SmokeFrame.catalog(sample).available(then+HOUR)&&!SmokeFrame.catalog(sample).available(then+4*HOUR),"Forecast validity");
        String wind=PreviewFeeds.read(c,"wind"),obs=PreviewFeeds.read(c,"stations"),fires=PreviewFeeds.read(c,"perimeters"),hms=PreviewFeeds.read(c,"plumes"),meta=PreviewFeeds.read(c,"smoketimes");
        if(wind!=null){
            org.json.JSONArray all=new org.json.JSONArray(wind);
            int side=all.length()==9?3:7;
            long valid=all.getJSONObject(0).getJSONObject("hourly").getJSONArray("time").getLong(1)*1000L;
            fields=FlowFeeds.wind(wind,side,valid);assertThat(fields.size()>=7,"Forecast horizon");
            org.json.JSONArray smaller=new org.json.JSONArray();
            for(int y=0;y<side;y+=(side-1)/2)for(int x=0;x<side;x+=(side-1)/2)smaller.put(all.get(y*side+x));
            Map<Long,Grid> coarse=FlowFeeds.loadWind(n->{
                if(n==7)throw new IOException("HTTP 400");
                return smaller.toString();
            },valid);
            assertThat(coarse.get(valid).N==3,"Recover from large request rejection");
            try{
                FlowFeeds.loadWind(n->{assertThat(n==7,"No fallback on throttling");throw new IOException("HTTP 429");},valid);
                throw new AssertionError("Rate limit must stop");
            }catch(IOException expected){}
            Log.i("PreviewFeeds","FlowTest wind fallback passed");
            Log.i("PreviewFeeds","FlowTest wind "+fields.size());
        }
        if(obs!=null){observations=FlowFeeds.stations(obs,now);Log.i("PreviewFeeds","FlowTest stations "+observations.size());}
        if(fires!=null){fireData=FlowFeeds.fires(fires);Log.i("PreviewFeeds","FlowTest fires "+fireData.areas.size());}
        if(hms!=null){plumes=SmokeFrame.plumes(hms,now);Log.i("PreviewFeeds","FlowTest satellite plumes "+plumes.size());}
        if(meta!=null){
            try{
                SmokeFrame.Catalog cat=SmokeFrame.catalog(meta);
                Log.i("PreviewFeeds","FlowTest catalog "+cat.times.size()+" reference "+cat.issue);
                String bounds=PreviewFeeds.read(c,"forecastArea");
                if(bounds!=null){
                    org.json.JSONArray edges=new org.json.JSONArray(bounds);
                    region=new Box((edges.getDouble(0)+edges.getDouble(2))/2,-(edges.getDouble(1)+edges.getDouble(3))/2,edges.getDouble(2)-edges.getDouble(0));
                }
                for(int k=0;k<7;k++){
                    String reference=PreviewFeeds.read(c,"forecast"+k);
                    if(reference==null)continue;
                    long time=Instant.parse(reference).toEpochMilli();
                    File f=new File(c.getFilesDir(),"smoke"+k+".xml");
                    byte[] raw=java.nio.file.Files.readAllBytes(f.toPath());f.delete();
                    if(cat.available(time))forecast.put(time,new SmokeFrame(time,cat.issue,raw));
                }
            }catch(Exception ex){Log.w("PreviewFeeds","FlowTest forecast unavailable",ex);}
            Log.i("PreviewFeeds","FlowTest forecast frames "+forecast.size());
        }
    }
    void frame(AirLayers air,Box b){
        air.region(latitude(b.cy),b.cx,(float)(360*1.15/b.span));
        air.box=b;
        Arrays.fill(air.attempts,SystemClock.elapsedRealtime());
        air.update();air.map.invalidate();
    }
    void winds(AirLayers air){
        air.map.setDetail(0);air.windButton.performClick();
        assertThat(air.wind,"Wind toggle");
        air.grids=fields;air.stations=observations;
        if(!fields.isEmpty())air.success[AirLayers.WIND]=now;
        if(!observations.isEmpty())air.success[AirLayers.OBS]=now;
        frame(air,new Box(-123,-49,12));
    }
    // Deterministic frame times use the same native vector renderer as the device.
    void movement(AirLayers air,int sheet){
        if(air.grid()==null||!air.visible()||!air.covered())return;
        int w=640,h=(int)(air.map.getHeight()*(double)w/air.map.getWidth())&~1;
        android.graphics.Bitmap film=android.graphics.Bitmap.createBitmap(w*4,h*4,android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas c=new android.graphics.Canvas(film);
        float scale=(float)w/air.map.getWidth();
        android.graphics.Bitmap under=android.graphics.Bitmap.createBitmap(w,h,android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas back=new android.graphics.Canvas(under);back.scale(scale,scale);air.map.draw(back);
        for(int f=0;f<16;f++){
            c.save();c.translate((f%4)*w,(f/4)*h);c.clipRect(0,0,w,h);c.drawBitmap(under,0,0,null);
            c.scale(scale,scale);air.windView.drawField(c,100000L+(sheet*16+f)*80L,true);c.restore();
        }
        under.recycle();
        try(FileOutputStream out=air.a.openFileOutput("preview-flow"+sheet+".png",Context.MODE_PRIVATE)){
            film.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out);
        }catch(IOException e){throw new AssertionError(e);}finally{film.recycle();}
    }
    void smoke(AirLayers air){
        air.windButton.performClick();air.smokeButton.performClick();
        air.images.putAll(forecast);
        if(!forecast.isEmpty())air.success[AirLayers.SMOKE]=now;
        frame(air,region);
        air.seek(3);assertThat(air.offset==3,"Seek specific forecast time");
        if(air.images.size()>=2){
            SmokeFrame held=air.images.remove(air.valid());
            air.update();
            assertThat(air.currentSmoke()==null&&air.status.getText().toString().contains("frame unavailable"),"Missing hour must be labeled and never substituted");
            if(held!=null)air.images.put(held.time,held);
        }
        air.seek(0);
    }
    void satellite(AirLayers air){
        air.setPlumes(plumes);
        air.observed.performClick();
        assertThat(air.historyMode&&air.grid()==null,"Historical imagery does not carry a current wind grid");
        if(!plumes.isEmpty()){
            air.success[AirLayers.HMS]=now;
            int best=0,index=0;
            for(int j=0;j<air.hours.size();j++){
                int count=0;
                for(SmokeFrame.Plume plume:plumes)if(plume.covers(air.hours.get(j)))count++;
                if(count>=best){index=j;best=count;}
            }
            air.seek(index);
        }
        frame(air,new Box(-93,-39,72));
        if(!air.hours.isEmpty()){
            SmokeFrame.Plume best=null;
            for(SmokeFrame.Plume candidate:plumes){
                RectF b=candidate.shape.bounds;
                if(!candidate.covers(air.historyTime())||b.centerX()< -123||b.centerX()> -69||b.centerY()< -58||b.centerY()> -16)continue;
                if(best==null||b.width()*b.height()>best.shape.bounds.width()*best.shape.bounds.height())best=candidate;
            }
            if(best!=null){
                RectF b=best.shape.bounds;
                frame(air,new Box(b.centerX(),b.centerY(),Math.min(60,Math.max(13,2.1*Math.max(b.width(),b.height())))));
            }
        }
    }
    void fires(AirLayers air){
        air.smokeButton.performClick();air.fireButton.performClick();air.borders=fireData;
        air.success[AirLayers.FIRE]=now;
        FlowFeeds.Area featured=null;
        for(FlowFeeds.Area area:fireData.areas)if(featured==null||area.acres>featured.acres)featured=area;
        if(featured==null){frame(air,new Box(-95,-43,72));return;}
        RectF bounds=featured.bounds;
        Box b=new Box(bounds.centerX(),bounds.centerY(),Math.max(1,Math.max(bounds.width(),bounds.height())*2.4));
        frame(air,b);
    }
}
