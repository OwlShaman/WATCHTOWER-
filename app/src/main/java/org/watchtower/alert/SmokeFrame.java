package org.watchtower.alert;

import android.graphics.*;
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.util.regex.*;
import java.io.*;
import org.xmlpull.v1.XmlPullParser;
import static org.watchtower.alert.FlowMath.*;

/** ECCC model images and NOAA analysis areas have different times and are never blended. */
final class SmokeFrame {
    static final String ROOT="https://geo.weather.gc.ca/geomet?SERVICE=WMS&VERSION=1.3.0&REQUEST=";
    static final String LAYER="RAQDPS.Sfc_PM2.5-WildfireSmokePlume";
    static final String META=ROOT+"GetCapabilities&LAYER="+LAYER;
    static final String LEGEND=ROOT+"GetLegendGraphic&SLD_VERSION=1.1.0&LAYER="+LAYER+"&FORMAT=image%2Fpng";
    final long time,issue;
    final Bitmap image;
    // Shaded area counts are used only for navigating to map data, never to estimate exposure.
    final int[] cells=new int[32*32];
    SmokeFrame(long t,long run,byte[] raw)throws IOException{
        time=t;issue=run;
        BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;
        BitmapFactory.decodeByteArray(raw,0,raw.length,o);
        if(o.outWidth!=512||o.outHeight!=512||!"image/png".equals(o.outMimeType))throw new IOException("Unexpected smoke raster");
        image=BitmapFactory.decodeByteArray(raw,0,raw.length);
        if(image==null)throw new IOException("Smoke unavailable");
        int[] row=new int[512];
        for(int y=0;y<512;y++){
            image.getPixels(row,0,512,0,y,512,1);
            for(int x=0;x<512;x++)if(Color.alpha(row[x])>24)cells[(y/16)*32+x/16]++;
        }
    }
    static String url(Box box,long time)throws Exception{
        return ROOT+"GetMap&LAYERS="+LAYER+"&STYLES=&FORMAT=image%2Fpng&TRANSPARENT=TRUE&CRS=EPSG%3A3857&WIDTH=512&HEIGHT=512&BBOX="+box.meters()+"&TIME="+FieldData.enc(Instant.ofEpochMilli(time).toString());
    }
    static final class Catalog{
        final Set<Long> times=new TreeSet<>();
        long issue;
        boolean available(long time){return times.contains(time);}
    }
    static Catalog catalog(String xml)throws Exception{
        XmlPullParser p=reader(xml);Catalog out=new Catalog();
        boolean found=false;
        for(int ev=p.getEventType();ev!=XmlPullParser.END_DOCUMENT;ev=p.next()){
            if(ev!=XmlPullParser.START_TAG)continue;
            if("Name".equals(p.getName())){if(LAYER.equals(p.nextText().trim()))found=true;continue;}
            if(!"Dimension".equals(p.getName()))continue;
            String dim=p.getAttributeValue(null,"name");
            if("reference_time".equalsIgnoreCase(dim)){
                String def=p.getAttributeValue(null,"default");
                try{out.issue=Instant.parse(def).toEpochMilli();}catch(Exception ignored){}
            }
            if("time".equalsIgnoreCase(dim)){
                for(String token:p.nextText().trim().split(",")){
                    String[] bounds=token.trim().split("/");
                    try{
                        long begin=Instant.parse(bounds[0]).toEpochMilli();
                        if(bounds.length==1)out.times.add(begin);
                        if(bounds.length!=3)continue;
                        long end=Instant.parse(bounds[1]).toEpochMilli(),step=Duration.parse(bounds[2]).toMillis();
                        if(step<HOUR/4||end<begin||end-begin>10*24L*HOUR)continue;
                        for(long t=begin;t<=end;t+=step)out.times.add(t);
                    }catch(Exception ignored){}
                }
            }
        }
        if(!found||out.times.isEmpty())throw new IOException("No forecast coverage");
        return out;
    }
    static String hmsUrl(LocalDate date){
        return "https://satepsanone.nesdis.noaa.gov/pub/FIRE/web/HMS/Smoke_Polygons/KML/"+date.format(DateTimeFormatter.ofPattern("yyyy/MM/'hms_smoke'yyyyMMdd'.kml'",Locale.ROOT));
    }
    static XmlPullParser reader(String xml)throws Exception{
        if(xml.toUpperCase(Locale.ROOT).contains("<!ENTITY")||xml.toUpperCase(Locale.ROOT).contains("<!DOCTYPE"))throw new IOException("Unsafe document");
        XmlPullParser p=android.util.Xml.newPullParser();
        p.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES,true);
        p.setInput(new StringReader(xml));return p;
    }
    static final class Plume {
        final long start,end;
        final int density;
        final FlowFeeds.Area shape;
        Plume(long start,long end,int level,FlowFeeds.Area shape){this.start=start;this.end=end;density=level;this.shape=shape;}
        boolean covers(long time){return start<time+HOUR&&end>=time;}
    }
    static final Pattern STAMP=Pattern.compile("(Start|End) Time: *([0-9]{7}) +([0-9]{4}) *UTC",Pattern.CASE_INSENSITIVE);
    static final Pattern DENSITY=Pattern.compile("Density: *(Light|Medium|Heavy)",Pattern.CASE_INSENSITIVE);
    static long parseDate(Matcher match){
        LocalDate date=LocalDate.parse(match.group(2),DateTimeFormatter.ofPattern("uuuuDDD",Locale.US).withResolverStyle(ResolverStyle.STRICT));
        String h=match.group(3);if("2400".equals(h))return date.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli();
        return date.atTime(Integer.parseInt(h.substring(0,2)),Integer.parseInt(h.substring(2))).toInstant(ZoneOffset.UTC).toEpochMilli();
    }
    static List<Plume> plumes(String xml,long now)throws Exception{
        XmlPullParser p=reader(xml);List<Plume> out=new ArrayList<>();
        FlowFeeds.Area shape=null;String description="";
        boolean root=false,valid=true;int budget=200000;
        for(int ev=p.getEventType();ev!=XmlPullParser.END_DOCUMENT;ev=p.next()){
            String tag=p.getName();
            if(ev==XmlPullParser.START_TAG){
                if("kml".equals(tag))root=true;
                if("Placemark".equals(tag)){description="";valid=true;shape=new FlowFeeds.Area("Smoke",0,0);}
                else if(shape!=null&&"description".equals(tag))description=p.nextText();
                else if(shape!=null&&"coordinates".equals(tag)){
                    int k=0;float prev=0;
                    for(String pair:p.nextText().trim().split("\\s+")){
                        if(--budget<0)throw new IOException("Oversize smoke geometry");
                        String[] parts=pair.split(",");
                        if(parts.length<2){valid=false;break;}
                        try{
                            float lon=Float.parseFloat(parts[0]),lat=Float.parseFloat(parts[1]);
                            if(!(Math.abs(lon)<=180&&Math.abs(lat)<=85)||(k!=0&&Math.abs(prev-lon)>180)){valid=false;break;}
                            if(k++==0)shape.outline.moveTo(lon,WorldMap.merc(lat));else shape.outline.lineTo(lon,WorldMap.merc(lat));
                            prev=lon;
                        }catch(Exception ex){valid=false;break;}
                    }
                    if(k<4)valid=false;
                    shape.outline.close();
                }
            }else if(ev==XmlPullParser.END_TAG&&"Placemark".equals(tag)&&shape!=null){
                FlowFeeds.Area area=shape;shape=null;area.finish();
                if(!valid||area.bounds.isEmpty())continue;
                Matcher stamp=STAMP.matcher(description),density=DENSITY.matcher(description);
                long from=0,to=0;
                try{while(stamp.find()){if(stamp.group(1).equalsIgnoreCase("start"))from=parseDate(stamp);else to=parseDate(stamp);}}catch(Exception ignored){continue;}
                if(!density.find()||from<=0||to<from||to-from>24*HOUR||!recent(to,now,48*HOUR))continue;
                String level=density.group(1);
                out.add(new Plume(from,to,"Light".equalsIgnoreCase(level)?1:"Medium".equalsIgnoreCase(level)?2:3,area));
            }
        }
        if(!root)throw new IOException("Expected NOAA KML");
        out.sort(Comparator.comparingInt(x->x.density));return out;
    }
}
