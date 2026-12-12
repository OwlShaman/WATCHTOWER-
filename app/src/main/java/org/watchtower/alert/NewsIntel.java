package org.watchtower.alert;
import android.content.Context;
import org.json.*;
import java.net.*;
import java.time.*;
import java.time.format.*;
import java.util.*;
final class NewsIntel {
 static final String SOURCE="World news / GDELT";
 static final String QUERY="(\"earthquake\" OR \"wildfire\" OR \"flooding\" OR \"tsunami\" OR \"hurricane\" OR \"cyclone\" OR \"volcanic eruption\" OR \"power outage\" OR \"chemical spill\" OR \"industrial explosion\" OR \"disease outbreak\" OR \"terrorist attack\" OR \"mass shooting\" OR \"evacuation\" OR \"armed conflict\" OR \"cyberattack\")";
 static synchronized void refresh(Context c,JSONObject state)throws JSONException{
  long now=System.currentTimeMillis(),last=Engine.prefs(c).getLong("news_attempt",0);
  JSONObject cache=Engine.load(c,"world_news_cache");if(cache.has("items"))state.put(SOURCE,cache);
  if(now>=last&&now-last<900000L){if(cache.has("items"))Engine.save(c,"state",state);return;}
  Engine.prefs(c).edit().putLong("news_attempt",now).apply();
  Engine.source(c,state,SOURCE,NewsIntel::fetch);
  JSONObject result=state.optJSONObject(SOURCE);if(result!=null)Engine.save(c,"world_news_cache",result);
 }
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
