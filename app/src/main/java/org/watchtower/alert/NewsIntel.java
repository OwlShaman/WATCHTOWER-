package org.watchtower.alert;
import android.content.Context;
import org.json.*;
import java.net.*;
import java.time.*;
import java.time.format.*;
import java.util.*;
final class NewsIntel {
 static final String SOURCE="World news intelligence";
 static final String[] RSS={"https://news.un.org/feed/subscribe/en/news/all/rss.xml","https://www.ungeneva.org/news-media/press-items-list/rss.xml"};
 static final String[] RSS_NAMES={"UN News","UN Geneva"};
 static final String QUERY="(\"earthquake\" OR \"wildfire\" OR \"flooding\" OR \"tsunami\" OR \"hurricane\" OR \"cyclone\" OR \"volcanic eruption\" OR \"power outage\" OR \"chemical spill\" OR \"industrial explosion\" OR \"disease outbreak\" OR \"terrorist attack\" OR \"mass shooting\" OR \"evacuation\" OR \"armed conflict\" OR \"cyberattack\")";
 static long retryDelay(String value,long now,int failures){
  long base=Math.min(21600000L,3600000L*(1L<<Math.min(3,Math.max(0,failures-1))));
  if(value!=null){try{long seconds=Long.parseLong(value.trim());if(seconds>0)base=Math.max(base,Math.multiplyExact(seconds,1000L));}catch(Exception ex){try{long until=ZonedDateTime.parse(value,DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli();base=Math.max(base,until-now);}catch(Exception ignored){}}}
  return Math.min(base,Long.MAX_VALUE-now);
 }
 static synchronized void refresh(Context c,JSONObject state)throws JSONException{
  long now=System.currentTimeMillis();android.content.SharedPreferences prefs=Engine.prefs(c);
  JSONObject cache=Engine.load(c,"world_news_cache");
  if(cache.has("items"))state.put(SOURCE,cache);
  long last=prefs.getLong("news_attempt",0);
  if(now>=last&&now-last<900000L){if(cache.has("items"))Engine.save(c,"state",state);return;}
  prefs.edit().putLong("news_attempt",now).apply();
  JSONArray gdelt=null;String gdeltStatus="Cooling down after provider failure";
  if(now>=prefs.getLong("gdelt_next",0)){
   try{gdelt=fetch();gdeltStatus="Available";prefs.edit().putInt("gdelt_failures",0).putLong("gdelt_next",now+900000L).apply();}
   catch(Exception ex){int failures=Math.min(10,prefs.getInt("gdelt_failures",0)+1);String header=ex instanceof Engine.HttpFailure?((Engine.HttpFailure)ex).retryAfter:null;gdeltStatus=ex instanceof Engine.HttpFailure?"HTTP "+((Engine.HttpFailure)ex).code:"Unavailable";prefs.edit().putInt("gdelt_failures",failures).putLong("gdelt_next",now+retryDelay(header,now,failures)).apply();}
  }
  JSONArray results=gdelt;String coverage="GDELT global media index";
  if(results==null){
   JSONArray combined=new JSONArray();int available=0;ArrayList<String> names=new ArrayList<>();HashSet<String> seen=new HashSet<>();
   for(int i=0;i<RSS.length;i++){try{JSONArray items=parseRss(boundedGet(RSS[i]),RSS_NAMES[i],Instant.now());available++;names.add(RSS_NAMES[i]);for(int j=0;j<items.length()&&combined.length()<40;j++){JSONObject row=items.getJSONObject(j);String key=row.optString("title").toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+"," ").trim();if(seen.add(key))combined.put(row);}}catch(Exception ignored){}}
   if(available>0){results=combined;coverage="Fallback: "+String.join(" + ",names)+" • reduced global coverage";}
  }
  JSONObject result;
  if(results!=null)result=new JSONObject().put("items",results).put("checked",Instant.now().toString()).put("coverage",coverage).put("gdeltStatus",gdeltStatus);
  else {result=cache.has("items")?cache:new JSONObject().put("items",new JSONArray());result.put("error","All news providers unavailable; cached reports only").put("gdeltStatus",gdeltStatus);}
  state.remove("World news / GDELT");state.put(SOURCE,result);Engine.save(c,"world_news_cache",result);Engine.save(c,"state",state);
 }
 static String boundedGet(String url)throws Exception{Integer old=Engine.LIMIT.get();try{Engine.LIMIT.set(2500000);return Engine.get(url);}finally{if(old==null)Engine.LIMIT.remove();else Engine.LIMIT.set(old);}}
 static JSONArray parseRss(String xml,String publisher,Instant now)throws Exception{
  if(xml.toUpperCase(Locale.ROOT).contains("<!DOCTYPE")||xml.toUpperCase(Locale.ROOT).contains("<!ENTITY"))throw new java.io.IOException("Unsafe feed");
  org.xmlpull.v1.XmlPullParser p=android.util.Xml.newPullParser();p.setFeature(org.xmlpull.v1.XmlPullParser.FEATURE_PROCESS_NAMESPACES,true);p.setInput(new java.io.StringReader(xml));
  JSONArray out=new JSONArray();boolean channel=false;int depth=-1;String title="",url="",date="";HashSet<String> seen=new HashSet<>();
  for(int ev=p.getEventType();ev!=org.xmlpull.v1.XmlPullParser.END_DOCUMENT;ev=p.next()){
   if(ev==org.xmlpull.v1.XmlPullParser.START_TAG){String tag=p.getName();if("channel".equals(tag))channel=true;if("item".equals(tag)){depth=p.getDepth();title=url=date="";}else if(depth>0&&p.getDepth()==depth+1){if("title".equals(tag))title=p.nextText().trim().replaceAll("\\s+"," ");else if("link".equals(tag))url=p.nextText().trim();else if("pubDate".equals(tag))date=p.nextText().trim();}}
   else if(ev==org.xmlpull.v1.XmlPullParser.END_TAG&&"item".equals(p.getName())&&depth==p.getDepth()){
    depth=-1;if(out.length()>=40||title.isEmpty()||title.length()>500||!validLink(url)||!threatRelevant(title)||!seen.add(url))continue;
    Instant when;try{when=ZonedDateTime.parse(date,DateTimeFormatter.RFC_1123_DATE_TIME).toInstant();}catch(Exception ex){try{when=Instant.parse(date);}catch(Exception ignored){continue;}}
    if(when.isBefore(now.minusSeconds(172800))||when.isAfter(now.plusSeconds(600)))continue;
    String type=category(title);out.put(Engine.item(url,title,"MEDIA REPORT • "+type+"\nPublisher: "+publisher+"\nFallback news coverage; not an independently verified emergency warning. Consult the original source.",when.plusSeconds(172800).toString(),false).put("source",publisher).put("observed",when.toString()).put("observedType","Published (not event time)").put("sourceUrl",url).put("newsCategory",type).put("mediaReport",true));
   }
  }if(!channel)throw new java.io.IOException("Unexpected RSS document");return out;
 }
 static boolean threatRelevant(String s){return s.toLowerCase(Locale.ROOT).matches(".*(earthquake|wildfire|flood|tsunami|hurricane|cyclone|typhoon|volcan|storm|drought|famine|food insecurity|outage|chemical spill|explosion|outbreak|disease|cholera|ebola|terror|shooting|evacuat|conflict|violence|attack|humanitarian|displac|war\\b|cyber|emergency|disaster|crisis).*");}
 static JSONArray fetch()throws Exception{
  String url="https://api.gdeltproject.org/api/v2/doc/doc?query="+URLEncoder.encode(QUERY,"UTF-8")+"&mode=ArtList&format=json&maxrecords=75&timespan=24h&sort=DateDesc";
  JSONObject root;Integer old=Engine.LIMIT.get();try{Engine.LIMIT.set(2500000);root=new JSONObject(Engine.get(url));}finally{if(old==null)Engine.LIMIT.remove();else Engine.LIMIT.set(old);}
  return parse(root,Instant.now());
 }
 static JSONArray parse(JSONObject root,Instant now)throws Exception{
  JSONArray articles=root.optJSONArray("articles");if(articles==null)throw new java.io.IOException("News index unavailable");
  JSONArray out=new JSONArray();HashSet<String> seen=new HashSet<>();HashSet<String> urls=new HashSet<>();DateTimeFormatter parser=DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'",Locale.ROOT);
  for(int i=0;i<articles.length()&&out.length()<40;i++){JSONObject a=articles.optJSONObject(i);if(a==null)continue;
   String title=a.optString("title").trim().replaceAll("\\s+"," "),link=a.optString("url"),domain=a.optString("domain"),country=a.optString("sourcecountry"),lang=a.optString("language");
   if(title.isEmpty()||title.length()>500||!validLink(link))continue;
   String key=title.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+"," ").trim();if(seen.contains(key)||urls.contains(link))continue;
   Instant time;try{time=LocalDateTime.parse(a.optString("seendate"),parser).toInstant(ZoneOffset.UTC);}catch(Exception ex){continue;}
   if(time.isAfter(now.plusSeconds(600))||time.isBefore(now.minusSeconds(86400)))continue;
   seen.add(key);urls.add(link);String category=category(title);
   // GDELT records article discovery time and publisher country, not confirmed incident time/location.
   JSONObject item=Engine.item(link,title,"MEDIA REPORT • "+category+"\nPublisher: "+domain+(country.isEmpty()?"":" • publisher country: "+country)+"\nNot independently verified. Do not treat headlines as official alerts. Open the source and check issuing authorities.",time.plusSeconds(86400).toString(),false);
   item.put("source","GDELT / "+domain).put("observed",time.toString()).put("observedType","Indexed by GDELT (not event time)").put("sourceUrl",link).put("newsCategory",category).put("language",lang).put("mediaReport",true);out.put(item);
  }return out;
 }
 static boolean validLink(String s){try{URL u=new URL(s);return "https".equals(u.getProtocol())&&u.getUserInfo()==null&&u.getHost().contains(".")&&s.length()<3000;}catch(Exception e){return false;}}
 static String category(String s){s=s.toLowerCase(Locale.ROOT);if(s.matches(".*(terror|shooting|armed conflict).*"))return "Public safety / conflict";if(s.matches(".*(outage|cyberattack|chemical spill|explosion).*"))return "Infrastructure / technology";if(s.matches(".*(disease|outbreak).*"))return "Public health";if(s.matches(".*(earthquake|wildfire|flood|tsunami|hurricane|cyclone|volcanic).*"))return "Natural hazards";return "Emerging situation";}
}
