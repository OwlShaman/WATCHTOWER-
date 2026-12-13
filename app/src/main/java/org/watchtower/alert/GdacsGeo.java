package org.watchtower.alert;
import android.util.Xml;
import org.json.*;
import org.xmlpull.v1.XmlPullParser;
import java.io.*;
import java.time.*;
import java.time.format.*;
import java.util.*;
final class GdacsGeo {
 static final String URL="https://www.gdacs.org/xml/rss_24h.xml";
 static JSONArray fetch()throws Exception{return parse(Engine.get(URL));}
 // Some advisories wrap their country or title in child elements. Consume
 // only text inside this field and never advance past the next sibling.
 static String field(XmlPullParser p)throws Exception{
  int level=p.getDepth();
  StringBuilder value=new StringBuilder();
  for(int event=p.next();event!=XmlPullParser.END_DOCUMENT;event=p.next()){
   if(event==XmlPullParser.END_TAG&&p.getDepth()==level)break;
   if(event==XmlPullParser.TEXT&&value.length()<3000)value.append(p.getText());
  }
  return value.toString().trim();
 }
 static JSONArray parse(String xml)throws Exception{
  xml=xml.replaceFirst("^\ufeff","").trim();
  if(xml.toUpperCase(Locale.ROOT).contains("<!DOCTYPE")||xml.toUpperCase(Locale.ROOT).contains("<!ENTITY"))throw new IOException("Unsafe feed");
  XmlPullParser p=Xml.newPullParser();p.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES,true);p.setInput(new StringReader(xml));
  JSONArray out=new JSONArray();HashSet<String> seen=new HashSet<>();int depth=-1;boolean channel=false;Map<String,String> fields=new HashMap<>();
  for(int ev=p.getEventType();ev!=XmlPullParser.END_DOCUMENT;ev=p.next()){
   if(ev==XmlPullParser.START_TAG){String tag=p.getName();if("channel".equals(tag))channel=true;if("item".equals(tag)){depth=p.getDepth();fields.clear();}
    else if(depth>0&&p.getDepth()==depth+1){
     String ns=p.getNamespace();if(Arrays.asList("title","link","pubDate","guid").contains(tag)&&(ns==null||ns.isEmpty()))fields.put(tag,field(p));
     else if(("http://www.georss.org/georss".equals(ns)||"https://www.georss.org/georss".equals(ns))&&"point".equals(tag))fields.put("point",field(p));
     else if("http://www.w3.org/2003/01/geo/wgs84_pos#".equals(ns)&&("lat".equals(tag)||"long".equals(tag)))fields.put(tag,field(p));
     else if(ns!=null&&ns.contains("gdacs.org")&&Arrays.asList("alertlevel","eventtype","eventid","country","iscurrent").contains(tag))fields.put(tag,field(p));
    }
   }else if(ev==XmlPullParser.END_TAG&&"item".equals(p.getName())&&depth==p.getDepth()){
    depth=-1;String title=fields.getOrDefault("title",""),type=fields.getOrDefault("eventtype",""),id=fields.getOrDefault("eventid",fields.getOrDefault("guid",title)),level=fields.getOrDefault("alertlevel",""),date=fields.getOrDefault("pubDate","");
    if(out.length()>=100||title.isEmpty()||"false".equalsIgnoreCase(fields.getOrDefault("iscurrent",""))||!seen.add(type+":"+id))continue;
    String category;switch(type){case "EQ":category="Earthquakes";break;case "WF":category="Fires";break;case "VO":category="Volcanoes";break;case "TC":category="Storms";break;case "FL":case "TS":category="Floods / tsunami";break;default:category="Other hazards";}
    String when="";try{when=ZonedDateTime.parse(date,DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toString();}catch(Exception ignored){}
    JSONObject row=Engine.item("gdacs:"+type+":"+id,title,"GDACS humanitarian impact advisory • "+level.toUpperCase(Locale.ROOT)+"\n"+fields.getOrDefault("country","")+"\nSource-reported disaster assessment, not a local evacuation order.","",false).put("category",category).put("source","GDACS").put("gdacsLevel",level).put("observed",when).put("place",fields.getOrDefault("country",""));
    String link=fields.getOrDefault("link","");try{java.net.URL u=new java.net.URL(link);if(("www.gdacs.org".equals(u.getHost())||"gdacs.org".equals(u.getHost()))&&u.getPath().equalsIgnoreCase("/report.aspx"))row.put("sourceUrl",link.replaceFirst("^http:","https:"));}catch(Exception ignored){}
    if(!fields.containsKey("point")&&fields.containsKey("lat")&&fields.containsKey("long"))
        fields.put("point",fields.get("lat")+" "+fields.get("long"));
    try{String[] xy=fields.getOrDefault("point","").split("\\s+");if(xy.length==2){double a=Double.parseDouble(xy[0]),b=Double.parseDouble(xy[1]);if(Double.isFinite(a)&&Double.isFinite(b)&&Math.abs(a)<=90&&Math.abs(b)<=180)row.put("lat",a).put("lon",b);}}catch(Exception ignored){}
    out.put(row);
   }
  }if(!channel)throw new IOException("Unexpected GDACS RSS");return out;
 }
}
