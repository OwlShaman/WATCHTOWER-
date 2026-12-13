package org.watchtower.alert;

import android.graphics.Path;
import android.graphics.RectF;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;
import static org.watchtower.alert.FlowMath.*;

final class FlowFeeds {
    static final String WIND="https://api.open-meteo.com/v1/forecast";
    static final String STATIONS="https://aviationweather.gov/api/data/metar";
    static final String FIRE="https://services3.arcgis.com/T4QMspbfLg3qTGWY/ArcGIS/rest/services/WFIGS_Interagency_Perimeters_Current/FeatureServer/0/query";

    static String get(String url)throws Exception{return new String(FieldData.bytes(url,2500000),StandardCharsets.UTF_8);}
    interface WindReader {String read(int n)throws Exception;}
    static Map<Long,Grid> loadWind(WindReader reader,long hour)throws Exception{
        try{return wind(reader.read(Grid.FULL),Grid.FULL,hour);}
        catch(IOException e){
            String message=String.valueOf(e.getMessage());
            if(message.startsWith("HTTP ")&&!message.equals("HTTP 400")&&!message.equals("HTTP 414")&&!message.startsWith("HTTP 5"))throw e;
            if(Thread.currentThread().isInterrupted())throw e;
            return wind(reader.read(Grid.COARSE),Grid.COARSE,hour);
        }
    }
    static String windUrl(Box b,int n){
        StringBuilder lon=new StringBuilder(),lat=new StringBuilder();
        for(int y=0;y<n;y++)for(int x=0;x<n;x++){
            if(lat.length()!=0){lat.append(",");lon.append(",");}
            lat.append(String.format(Locale.US,"%.4f",latitude(b.cy+b.span*(y/(n-1.0)-.5))));
            lon.append(String.format(Locale.US,"%.4f",wrap(b.cx+b.span*(x/(n-1.0)-.5))));
        }
        return WIND+"?latitude="+lat+"&longitude="+lon+"&hourly=wind_speed_10m,wind_direction_10m,wind_gusts_10m&forecast_hours=9&past_hours=1&wind_speed_unit=mph&timeformat=unixtime&timezone=GMT";
    }
    static Map<Long,Grid> wind(String raw,int n,long hour)throws Exception{
        JSONArray cells=new JSONArray(raw);
        if(cells.length()!=n*n)throw new IOException("Incomplete wind grid");
        Map<Long,Grid> fields=new TreeMap<>();
        for(int i=0;i<cells.length();i++){
            JSONObject cell=cells.getJSONObject(i),data=cell.getJSONObject("hourly"),units=cell.getJSONObject("hourly_units");
            if(!"mph".equals(units.optString("wind_speed_10m").replace("/",""))||!"mph".equals(units.optString("wind_gusts_10m").replace("/",""))||cell.optLong("utc_offset_seconds",0)!=0)throw new IOException("Unexpected wind units");
            JSONArray times=data.getJSONArray("time"),speed=data.getJSONArray("wind_speed_10m"),from=data.getJSONArray("wind_direction_10m"),gust=data.getJSONArray("wind_gusts_10m");
            for(int k=0;k<Math.min(12,times.length());k++){
                long time=times.getLong(k)*1000;
                if(time!=hour(time)||time<=0)continue;
                Grid g=fields.get(time);
                if(g==null){g=new Grid(time,n);fields.put(time,g);}
                g.put(i,speed.optDouble(k),from.optDouble(k),gust.optDouble(k));
            }
        }
        if(!fields.containsKey(hour))throw new IOException("Current wind hour missing");
        return fields;
    }
    static class Station {
        final String id;final double lat,lon,speed,gust,direction;final long time;
        Station(JSONObject row){
            lat=row.optDouble("lat");lon=row.optDouble("lon");id=row.optString("icaoId");
            time=row.optLong("obsTime")*1000;speed=row.optDouble("wspd")*1.15077945;
            direction=row.optDouble("wdir");gust=row.optDouble("wgst")*1.15077945;
        }
    }
    static String stationUrl(Box box){
        String[] bounds=box.geo().split(",");
        return STATIONS+"?format=json&bbox="+bounds[1]+","+bounds[0]+","+bounds[3]+","+bounds[2];
    }
    static List<Station> stations(String raw,long now)throws Exception{
        JSONArray a=new JSONArray(raw);Map<String,Station> data=new LinkedHashMap<>();
        for(int i=0;i<Math.min(a.length(),600);i++){
            Station s=new Station(a.getJSONObject(i));
            if(!(Math.abs(s.lat)<=85&&Math.abs(s.lon)<=180&&s.speed>=0&&s.speed<=300)||!recent(s.time,now,90*60000L)||s.id.isEmpty())continue;
            Station old=data.get(s.id);
            if(old==null||s.time>old.time)data.put(s.id,s);
        }
        ArrayList<Station> out=new ArrayList<>(data.values());
        out.sort((a1,a2)->Long.compare(a2.time,a1.time));
        return out;
    }
    static String fireUrl(Box b){
        return FIRE+"?f=json&where=attr_IncidentTypeCategory%3D%27WF%27&outFields=poly_IncidentName,poly_DateCurrent,poly_PolygonDateTime,poly_GISAcres&geometry="+b.geo()+"&geometryType=esriGeometryEnvelope&inSR=4326&outSR=4326&returnGeometry=true&spatialRel=esriSpatialRelIntersects&maxAllowableOffset="+String.format(Locale.US,"%.6f",Math.min(.002,b.span/3200))+"&geometryPrecision=5&resultRecordCount=100&orderByFields=poly_DateCurrent%20DESC";
    }
    static class Area {
        final String name;final long time;final double acres;
        final Path outline=new Path();final RectF bounds=new RectF();
        Area(String title,long stamp,double size){name=title;time=stamp;acres=size;outline.setFillType(Path.FillType.EVEN_ODD);}
        void finish(){outline.computeBounds(bounds,true);}
    }
    static class Perimeters {
        final List<Area> areas=new ArrayList<>();boolean partial;
    }
    static Perimeters fires(String raw)throws Exception{
        JSONObject root=new JSONObject(raw);
        JSONArray a=root.getJSONArray("features");Perimeters data=new Perimeters();
        data.partial=root.optBoolean("exceededTransferLimit")||a.length()>=100;
        int budget=100000;
        for(int i=0;i<Math.min(a.length(),100);i++){
            JSONObject f=a.getJSONObject(i),p=f.getJSONObject("attributes");
            long time=p.optLong("poly_PolygonDateTime",0);
            if(time<=0)time=p.optLong("poly_DateCurrent",0);
            Area polygon=new Area(p.optString("poly_IncidentName","Wildfire"),time,p.optDouble("poly_GISAcres"));
            JSONObject geom=f.optJSONObject("geometry");
            JSONArray rings=geom==null?null:geom.optJSONArray("rings");
            if(rings==null||rings.length()==0){data.partial=true;continue;}
            boolean valid=true;
            for(int k=0;k<rings.length()&&valid;k++){
                JSONArray ring=rings.getJSONArray(k);
                if(ring.length()<4){valid=false;break;}
                for(int j=0;j<ring.length();j++){
                    if(--budget<0){data.partial=true;return data;}
                    JSONArray pair=ring.getJSONArray(j);
                    float x=(float)pair.optDouble(0),lat=(float)pair.optDouble(1);
                    if(!(Math.abs(x)<=180&&Math.abs(lat)<85)){valid=false;break;}
                    if(j==0)polygon.outline.moveTo(x,WorldMap.merc(lat));else polygon.outline.lineTo(x,WorldMap.merc(lat));
                }
                polygon.outline.close();
            }
            polygon.finish();
            if(valid&&!polygon.bounds.isEmpty()&&polygon.bounds.width()<180)data.areas.add(polygon);else data.partial=true;
        }
        return data;
    }
}
