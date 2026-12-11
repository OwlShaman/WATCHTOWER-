package org.watchtower.alert;
import org.json.*;
import org.xmlpull.v1.*;
import android.util.Xml;
import java.io.*;
import java.time.*;
import java.time.format.*;
import java.util.*;
final class AgencyFeeds {
 static JSONArray rss(String url,String source)throws Exception {
  String xml=Engine.get(url);if(xml.toUpperCase(Locale.ROOT).contains("<!DOCTYPE"))throw new IOException("DTD rejected");
  XmlPullParser p=Xml.newPullParser();p.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES,true);p.setInput(new StringReader(xml));
  JSONArray out=new JSONArray();boolean channel=false;String title="",date="",id="";int depth=-1;
  for(int ev=p.getEventType();ev!=XmlPullParser.END_DOCUMENT;ev=p.next()){
   if(ev==XmlPullParser.START_TAG){String tag=p.getName();if(tag.equals("channel"))channel=true;if(tag.equals("item")){depth=p.getDepth();title=date=id="";}
    else if(depth>0&&p.getDepth()==depth+1){if(tag.equals("title"))title=p.nextText();else if(tag.equals("pubDate"))date=p.nextText();else if(tag.equals("guid"))id=p.nextText();}
   }else if(ev==XmlPullParser.END_TAG&&p.getName().equals("item")&&depth==p.getDepth()){
    if(!title.trim().isEmpty()&&out.length()<60){String observed="";try{observed=ZonedDateTime.parse(date,DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toString();}catch(Exception e){}
      out.put(Engine.item(id.isEmpty()?title:id,title,source+" • Publication: "+(observed.isEmpty()?"date unavailable":observed)+". Published advisory, not a verified local emergency. Consult issuing agency.","",false).put("source",source).put("observed",observed));}
    depth=-1;
   }
  }if(!channel)throw new IOException("Unexpected RSS response");return out;
 }
 static JSONArray cyber()throws Exception{
  JSONObject catalog=new JSONObject(Engine.get("https://www.cisa.gov/sites/default/files/feeds/known_exploited_vulnerabilities.json"));JSONArray a=catalog.getJSONArray("vulnerabilities"),out=new JSONArray();
  ArrayList<JSONObject> entries=new ArrayList<>();for(int i=0;i<a.length();i++)entries.add(a.getJSONObject(i));entries.sort((x,y)->y.optString("dateAdded").compareTo(x.optString("dateAdded")));
  for(int i=0;i<Math.min(25,entries.size());i++){JSONObject x=entries.get(i);String title=x.optString("vendorProject")+" "+x.optString("product")+" • "+x.optString("cveID");out.put(Engine.item(x.optString("cveID"),title,"CISA known exploited vulnerability catalog. Added "+x.optString("dateAdded")+". This is not evidence of a current local outage. Follow vendor security guidance.","",false).put("source","CISA vulnerability advisory").put("observed",x.optString("dateAdded")));}return out;
 }
}
