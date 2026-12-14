package org.watchtower.alert;
import android.content.Context;
import org.json.*;
import java.net.*;
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.util.concurrent.*;
final class NewsIntel {
 static final String SOURCE="World news intelligence";
 static final String[] RSS={"https://news.un.org/feed/subscribe/en/news/all/rss.xml","https://www.ungeneva.org/news-media/press-items-list/rss.xml","https://feeds.bbci.co.uk/news/world/rss.xml","https://www.aljazeera.com/xml/rss/all.xml","https://www.opb.org/arc/outboundfeeds/rss/?outputType=xml","https://feeds.npr.org/1003/rss.xml","https://feeds.bbci.co.uk/news/health/rss.xml","https://feeds.bbci.co.uk/news/technology/rss.xml","https://www.bleepingcomputer.com/feed/","https://therecord.media/feed/","https://feeds.bbci.co.uk/news/world/europe/rss.xml","https://feeds.bbci.co.uk/news/world/asia/rss.xml","https://feeds.bbci.co.uk/news/business/rss.xml","https://feeds.bbci.co.uk/news/world/africa/rss.xml","https://feeds.bbci.co.uk/news/world/middle_east/rss.xml","https://feeds.bbci.co.uk/news/world/latin_america/rss.xml","https://www.france24.com/en/rss"};
 static final String[] RSS_NAMES={"UN News","UN Geneva","BBC World","Al Jazeera","OPB","NPR US","BBC Health","BBC Technology","BleepingComputer","The Record","BBC Europe","BBC Asia","BBC Business","BBC Africa","BBC Middle East","BBC Latin America","France 24 English"};
 static final String QUERY="(earthquake OR wildfire OR flooding OR tsunami OR hurricane OR cyclone OR typhoon OR tornado OR landslide OR \"volcanic eruption\" OR \"power outage\" OR \"chemical spill\" OR \"boil water\" OR \"disease outbreak\" OR \"terrorist attack\" OR \"mass shooting\" OR evacuation OR \"armed conflict\" OR cyberattack OR \"airport closure\" OR \"flight restrictions\" OR \"drone attack\" OR \"cybersecurity incident\" OR \"data breach\" OR \"military coup\" OR famine OR ransomware OR \"active shooter\" OR \"gas leak\" OR \"factory explosion\" OR \"train derailment\" OR \"shelter in place\" OR \"civil unrest\" OR \"water contamination\")";
 static final String[] FOCUS_QUERIES={
  "(cyberattack OR ransomware OR \"data breach\" OR \"cybersecurity incident\" OR \"data theft\" OR \"internet outage\" OR \"power outage\" OR \"banking outage\")",
  "(\"flight restrictions\" OR \"airport closure\" OR \"flights suspended\" OR \"airspace closure\" OR \"transport disruption\" OR evacuation OR \"civil unrest\" OR \"military coup\")",
  QUERY
 };
 static int nextLane(int lane){return Math.floorMod(lane+1,FOCUS_QUERIES.length);}
 static long retryDelay(String value,long now,int failures){
  long base=Math.min(21600000L,3600000L*(1L<<Math.min(3,Math.max(0,failures-1))));
  if(value!=null){try{long seconds=Long.parseLong(value.trim());if(seconds>0)base=Math.max(base,Math.multiplyExact(seconds,1000L));}catch(Exception ex){try{long until=ZonedDateTime.parse(value,DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli();base=Math.max(base,until-now);}catch(Exception ignored){}}}
  return Math.min(base,Long.MAX_VALUE-now);
 }
 static final String CACHE="world_news_cache";
 static final int MAX_STORIES=160, MAX_PER_TOPIC=20;
 static final long REVIEW_AGE=7*86400L;
 static boolean extended(int topic){return topic==5||topic==8||topic==9||topic==3;}
 static String providerName(int i){return i==0?"GDELT":RSS_NAMES[i-1];}
 static String providerCache(int i){return "intel_provider_v2:"+providerName(i);}
 static String retryKey(int i){return "intel_retry:"+providerName(i);}
 static long publisherRetry(String header,long now,int failures){
  long delay=Math.min(21600000L,900000L*(1L<<Math.min(5,Math.max(0,failures-1))));
  if(header!=null&&!header.trim().isEmpty()){
   try{long seconds=Long.parseLong(header.trim());if(seconds>0)delay=Math.max(delay,Math.multiplyExact(seconds,1000L));}
   catch(Exception ex){try{delay=Math.max(delay,ZonedDateTime.parse(header,DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli()-now);}catch(Exception ignored){}}
  }
  return Math.min(delay,Long.MAX_VALUE-now);
 }
 private static FutureTask<Void> active;
 static synchronized Future<?> start(Context ctx){
  if(active!=null&&!active.isDone())return active;
  Context c=ctx.getApplicationContext();
  long now=System.currentTimeMillis();
  if(!WatchPolicy.due(now,Engine.prefs(c).getLong("news_attempt",0),900000L)||!NetMode.bulk(c))return null;
  active=new FutureTask<>(()->{refresh(c);return null;});
  new Thread(active,"watchtower-news").start();
  return active;
 }
 static void refresh(Context c)throws JSONException{
  long now=System.currentTimeMillis();android.content.SharedPreferences prefs=Engine.prefs(c);
  JSONObject cache=Engine.load(c,"world_news_cache");

  long last=prefs.getLong("news_attempt",0);
  if(!WatchPolicy.due(now,last,900000L))return;
  if(!NetMode.bulk(c))return;
  prefs.edit().putLong("news_attempt",now).apply();
  final int total=RSS.length+1;
  ExecutorService pool=Executors.newFixedThreadPool(Math.min(total,10));
  List<Callable<JSONArray>> jobs=new ArrayList<>();
  boolean cooling=now<prefs.getLong("gdelt_next",0);
  final int lane=Math.floorMod(prefs.getInt("gdelt_lane",0),FOCUS_QUERIES.length);
  jobs.add(()->cooling?null:fetch(FOCUS_QUERIES[lane]));
  boolean[] deferred=new boolean[total];
  deferred[0]=cooling;
  for(int i=0;i<RSS.length;i++){
   final int n=i;
   deferred[i+1]=now<prefs.getLong(retryKey(i+1),0);
   jobs.add(()->!deferred[n+1]&&NetMode.bulk(c)?parseRss(boundedGet(RSS[n]),RSS_NAMES[n],Instant.now(),true):null);
  }
  // Publish the first provider with results while slower services are still being checked.
  // Synchronization prevents a timed-out worker from overwriting the completed scan.
  final class FirstResult{
   boolean open=cache.optJSONArray("items")==null||cache.optJSONArray("items").length()==0;
   synchronized void publish(JSONArray hits)throws JSONException{
    if(!open||hits==null||hits.length()==0||Thread.currentThread().isInterrupted())return;
    open=false;
    Engine.save(c,CACHE,new JSONObject().put("items",hits).put("checked",Instant.now().toString())
       .put("coverage","Checking remaining feeds"));
   }
   synchronized void close(){open=false;}
  }
  FirstResult first=new FirstResult();
  List<Callable<JSONArray>> streaming=new ArrayList<>();
  for(Callable<JSONArray> job:jobs)streaming.add(()->{JSONArray items=job.call();first.publish(items);return items;});
  List<Future<JSONArray>> replies;
  try{replies=pool.invokeAll(streaming,40,TimeUnit.SECONDS);}
  catch(InterruptedException e){Thread.currentThread().interrupt();return;}
  finally{first.close();pool.shutdownNow();}
  List<JSONArray> feeds=new ArrayList<>();
  JSONObject providers=new JSONObject(),health=new JSONObject();int responded=0;
  for(int i=0;i<total;i++){
   String name=providerName(i);
   String status=deferred[i]?"Retry pending":"Unavailable";
   JSONArray data=null;
   Engine.HttpFailure http=null;
   try{data=replies.get(i).get();}
   catch(InterruptedException ex){Thread.currentThread().interrupt();return;}
   catch(CancellationException ex){status="Timed out";}
   catch(ExecutionException ex){
    if(ex.getCause() instanceof Engine.HttpFailure){
     http=(Engine.HttpFailure)ex.getCause();status="HTTP "+http.code;
    }
   }
   if(data!=null){responded++;JSONArray retained=retain(data,Engine.load(c,providerCache(i)).optJSONArray("items"),Instant.now());feeds.add(retained);Engine.save(c,providerCache(i),new JSONObject().put("items",retained).put("checked",Instant.now().toString()));status="Received · "+data.length()+" current matches";}else{JSONObject prior=Engine.load(c,providerCache(i));JSONArray saved=retain(null,prior.optJSONArray("items"),Instant.now());if(saved.length()>0){for(int j=0;j<saved.length();j++)saved.getJSONObject(j).put("providerSaved",true);feeds.add(saved);status+=" · "+saved.length()+" saved";}}
   if(i==0&&!cooling){
    int failures=data==null?Math.min(10,prefs.getInt("gdelt_failures",0)+1):0;
    long delay=failures==0?900000L:retryDelay(http==null?null:http.retryAfter,now,failures);
    prefs.edit().putInt("gdelt_failures",failures).putLong("gdelt_next",now+delay).putInt("gdelt_lane",data==null?lane:nextLane(lane)).apply();
   }
   if(i>0&&!deferred[i]){
    String failureKey="intel_failures:"+name;
    if(data!=null)prefs.edit().remove(failureKey).remove(retryKey(i)).apply();
    else{
     int failures=Math.min(10,prefs.getInt(failureKey,0)+1);
     long retry=publisherRetry(http==null?null:http.retryAfter,now,failures);
     prefs.edit().putInt(failureKey,failures).putLong(retryKey(i),now+retry).apply();
    }
   }
   JSONObject saved=Engine.load(c,providerCache(i));
   long next=i==0?prefs.getLong("gdelt_next",0):prefs.getLong(retryKey(i),0);
   JSONObject report=new JSONObject().put("status",status).put("lastSuccess",saved.optString("checked"))
      .put("received",data==null?0:data.length()).put("responded",data!=null).put("retryAt",next>now?Instant.ofEpochMilli(next).toString():"");
   health.put(name,report);
   providers.put(name,status);
  }
  JSONObject result;
  if(responded>0){
   result=new JSONObject().put("items",merge(feeds)).put("checked",Instant.now().toString());
  }else{
   result=cache.has("items")?cache:new JSONObject().put("items",new JSONArray());
   if(!feeds.isEmpty())result.put("items",merge(feeds));
   result.put("error","No news feed responded. Showing saved reports.");
  }
  result.put("coverage",responded+"/"+total+" feeds received").put("providers",providers)
        .put("gdeltStatus",providers.optString("GDELT")).put("providerHealth",health).put("attempted",Instant.now().toString());
  Engine.save(c,CACHE,result);
 }
 // Keep the direct publisher entry in preference to an index entry. Reprints are not verification.
 static JSONArray merge(List<JSONArray> feeds)throws JSONException {
  ArrayList<JSONObject> rows=new ArrayList<>();
  for(JSONArray feed:feeds)for(int i=0;i<feed.length();i++)rows.add(feed.getJSONObject(i));
  rows.sort(Comparator.comparing((JSONObject x)->x.optBoolean("providerSaved")).thenComparing(x->x.optBoolean("indexed")));
  Map<String,JSONObject> titles=new HashMap<>(),links=new HashMap<>();
  ArrayList<JSONObject> unique=new ArrayList<>();
  for(JSONObject original:rows){
   String key=SafetySignals.clean(original.optString("title")),url=canonical(original.optString("sourceUrl"));
   if(key.isEmpty()||url.isEmpty())continue;
   JSONObject byLink=links.get(url),byTitle=titles.get(key);
   JSONObject existing=byLink!=null?byLink:byTitle;
   if(existing!=null&&(byLink!=null||closeInTime(existing,original))){
    preserveLinks(existing,original);
    links.put(url,existing);
    continue;
   }
   JSONObject x=new JSONObject(original.toString());
   // Revalidate saved alternatives; don't trust persisted provenance blindly.
   x.remove("alternateReports");
   preserveLinks(x,original);
   titles.put(key,x);links.put(url,x);unique.add(x);
  }
  unique.sort(Comparator.comparingInt((JSONObject x)->x.optInt("readRank"))
      .thenComparing(x->x.optString("observed")).reversed());
  JSONArray out=new JSONArray();
  // Reserve space for every topic before filling remaining slots from the ranked list.
  int[] counts=new int[SafetySignals.TOPICS.length];
  HashSet<String> added=new HashSet<>();
  for(JSONObject x:unique){int k=Arrays.asList(SafetySignals.TOPICS).indexOf(x.optString("newsCategory"));if(k<1||counts[k]>=12||out.length()>=MAX_STORIES)continue;out.put(x);counts[k]++;added.add(x.optString("id"));}
  for(JSONObject x:unique){if(out.length()>=MAX_STORIES)break;int k=Arrays.asList(SafetySignals.TOPICS).indexOf(x.optString("newsCategory"));if(k<1||counts[k]>=MAX_PER_TOPIC||!added.add(x.optString("id")))continue;out.put(x);counts[k]++;}
  return out;
 }
 static String canonical(String address){
  if(!validLink(address))return "";
  try{
   URI u=new URI(address);
   String path=u.getRawPath();if(path==null||path.isEmpty())path="/";
   StringBuilder out=new StringBuilder("https://").append(u.getHost().toLowerCase(Locale.ROOT));
   if(u.getPort()!=-1&&u.getPort()!=443)out.append(':').append(u.getPort());
   out.append(path);
   String q=u.getRawQuery();
   if(q!=null){boolean first=true;for(String part:q.split("&")){
    String name=part.split("=",2)[0].toLowerCase(Locale.ROOT);
    if(name.startsWith("utm_")||name.equals("fbclid")||name.equals("gclid")||name.equals("mc_cid")||name.equals("mc_eid"))continue;
    if(!part.isEmpty()){out.append(first?'?':'&').append(part);first=false;}
   }}
   return out.toString();
  }catch(Exception ex){return "";}
 }
 static boolean closeInTime(JSONObject a,JSONObject b){
  try{return Duration.between(Instant.parse(a.getString("observed")),Instant.parse(b.getString("observed"))).abs().compareTo(Duration.ofHours(24))<=0;}catch(Exception ex){return false;}
 }
 static void preserveLinks(JSONObject primary,JSONObject incoming)throws JSONException{
  JSONArray links=primary.optJSONArray("alternateReports");
  if(links==null)links=new JSONArray();
  Set<String> seen=new HashSet<>();seen.add(canonical(primary.optString("sourceUrl")));
  for(int j=0;j<links.length();j++){JSONObject x=links.optJSONObject(j);if(x!=null)seen.add(canonical(x.optString("sourceUrl")));}
  JSONArray prior=incoming.optJSONArray("alternateReports");
  for(int j=-1;j<(prior==null?0:prior.length())&&links.length()<6;j++){
   JSONObject x=j<0?incoming:prior.optJSONObject(j);if(x==null)continue;
   String url=canonical(x.optString("sourceUrl"));
   if(url.isEmpty()||seen.contains(url)||!closeInTime(primary,x))continue;
   if(!SafetySignals.clean(primary.optString("title")).equals(SafetySignals.clean(x.optString("title"))))continue;
   // Matching wording is not corroboration: syndicated reports may share the same source.
   JSONObject copy=new JSONObject().put("sourceUrl",x.optString("sourceUrl")).put("title",plain(x.optString("title"),500))
       .put("source",plain(x.optString("source"),100)).put("observed",x.optString("observed"))
       .put("indexed",x.optBoolean("indexed"));
   links.put(copy);seen.add(url);
  }
  if(links.length()>0)primary.put("alternateReports",links);
 }
 // Keep unexpired prior reports even when a publisher rotates its front page.
 static JSONArray retain(JSONArray fresh,JSONArray previous,Instant now)throws JSONException{
  JSONArray rows=new JSONArray();
  for(JSONArray list:new JSONArray[]{fresh,previous})if(list!=null)for(int i=0;i<list.length();i++){
    JSONObject old=list.optJSONObject(i);if(old==null)continue;
    try{if(!Instant.parse(old.getString("expiry")).isAfter(now))continue;}catch(Exception ex){continue;}
    JSONObject row=new JSONObject(old.toString());row.remove("providerSaved");
    if(list==previous)row.put("providerSaved",true);
    rows.put(row);
  }
  return merge(Collections.singletonList(rows));
 }
 static String boundedGet(String url)throws Exception{
  Integer old=Engine.LIMIT.get(),oldTimeout=Engine.NEWS_TIMEOUT.get();
  try{Engine.LIMIT.set(2500000);Engine.NEWS_TIMEOUT.set(8000);return Engine.get(url);}
  finally{if(old==null)Engine.LIMIT.remove();else Engine.LIMIT.set(old);if(oldTimeout==null)Engine.NEWS_TIMEOUT.remove();else Engine.NEWS_TIMEOUT.set(oldTimeout);}
 }
 static String plain(String text,int cap){
  String s=text.substring(0,Math.min(cap*4,text.length())).replaceAll("<[^>]{0,400}>"," ")
    .replaceAll("[\\p{Cf}\\p{Cc}\\s]+"," ").trim();
  return s.substring(0,Math.min(s.length(),cap));
 }
 static JSONObject article(String title,String summary,String link,String publisher,Instant time,boolean indexed)throws JSONException{
  SafetySignals signal=SafetySignals.read(title,summary);
  if(signal==null)return null;
  String category=SafetySignals.TOPICS[signal.topic];
  String detail=category+"  /  "+signal.reason+"\n"+publisher;
  return Engine.item(link,title,detail,time.plusSeconds(indexed?86400:172800).toString(),false)
    .put("source",publisher).put("observed",time.toString()).put("indexed",indexed)
    .put("observedType",indexed?"Indexed by GDELT":"Published")
    .put("sourceUrl",link).put("newsCategory",category).put("mediaReport",true)
    .put("excerpt",plain(summary,320)).put("match",signal.match).put("fromSummary",signal.fromSummary)
    .put("background",signal.reason.equals("Background")).put("reason",signal.reason).put("readRank",signal.rank)
    .put("relatedTopics",new JSONArray(SafetySignals.additional(title,summary,category).keySet()));
 }
 static JSONArray parseRss(String xml,String publisher,Instant now)throws Exception{return parseRss(xml,publisher,now,false);}
 static String elementText(org.xmlpull.v1.XmlPullParser p,int limit)throws Exception{
  int depth=p.getDepth();StringBuilder b=new StringBuilder();
  for(int ev=p.next();ev!=org.xmlpull.v1.XmlPullParser.END_DOCUMENT;ev=p.next()){
   if(ev==org.xmlpull.v1.XmlPullParser.END_TAG&&p.getDepth()==depth)return b.toString();
   if(ev==org.xmlpull.v1.XmlPullParser.TEXT&&b.length()<limit){
    String v=p.getText();if(v!=null)b.append(v,0,Math.min(v.length(),limit-b.length()));
   }else if((ev==org.xmlpull.v1.XmlPullParser.START_TAG||ev==org.xmlpull.v1.XmlPullParser.END_TAG)&&b.length()<limit)b.append(' ');
  }
  throw new java.io.IOException("Incomplete XML element");
 }
 static Instant publication(String date){
  try{return ZonedDateTime.parse(date,DateTimeFormatter.RFC_1123_DATE_TIME).toInstant();}
  catch(Exception ex){try{return Instant.parse(date);}catch(Exception ignored){try{return OffsetDateTime.parse(date).toInstant();}catch(Exception bad){return null;}}}
 }
 static JSONArray parseRss(String xml,String publisher,Instant now,boolean review)throws Exception{
  xml=xml.replaceFirst("^\\ufeff","").trim();
  if(xml.toUpperCase(Locale.ROOT).contains("<!DOCTYPE")||xml.toUpperCase(Locale.ROOT).contains("<!ENTITY"))throw new java.io.IOException("Unsafe feed");
  org.xmlpull.v1.XmlPullParser p=android.util.Xml.newPullParser();
  p.setFeature(org.xmlpull.v1.XmlPullParser.FEATURE_PROCESS_NAMESPACES,true);
  p.setInput(new java.io.StringReader(xml));
  JSONArray out=new JSONArray();boolean rss=false,atom=false,channel=false;int depth=-1,visited=0;
  String title="",url="",date="",updated="",summary="";
  for(int ev=p.getEventType();ev!=org.xmlpull.v1.XmlPullParser.END_DOCUMENT;ev=p.next()){
   if(ev==org.xmlpull.v1.XmlPullParser.START_TAG){
    String tag=p.getName();
    if(p.getDepth()==1){rss="rss".equals(tag);atom="feed".equals(tag)&&"http://www.w3.org/2005/Atom".equals(p.getNamespace());if(!rss&&!atom)throw new java.io.IOException("Unexpected news document");}
    if(rss&&"channel".equals(tag)&&p.getDepth()==2)channel=true;
    if((rss&&channel&&"item".equals(tag)&&p.getDepth()==3)||(atom&&"entry".equals(tag)&&p.getDepth()==2)){
     depth=p.getDepth();title=url=date=updated=summary="";
    }else if(depth>0&&p.getDepth()==depth+1){
     if("title".equals(tag))title=plain(elementText(p,2004),501);
     else if("link".equals(tag)){
      if(atom){String rel=p.getAttributeValue(null,"rel"),href=p.getAttributeValue(null,"href");if((rel==null||rel.equals("alternate"))&&href!=null&&validLink(href)&&url.isEmpty())url=href;}
      else if(p.getNamespace()==null||p.getNamespace().isEmpty())url=elementText(p,3000).trim();
     }else if("pubDate".equals(tag)||"date".equals(tag)||"published".equals(tag))date=elementText(p,160).trim();
     else if(atom&&"updated".equals(tag))updated=elementText(p,160).trim();
     else if("description".equals(tag)||"summary".equals(tag)){summary=plain(elementText(p,1680),420);}
     else if(atom&&"content".equals(tag)){String value=plain(elementText(p,1680),420);if(summary.isEmpty())summary=value;}
    }
   }else if(ev==org.xmlpull.v1.XmlPullParser.END_TAG&&depth==p.getDepth()&&(rss&&"item".equals(p.getName())||atom&&"entry".equals(p.getName()))){
    depth=-1;
    if(++visited>500)break;
    if(title.isEmpty()||title.length()>500||!validLink(url))continue;
    // An Atom update timestamp cannot be relabeled as an original publication.
    boolean updateOnly=date.isEmpty()&&!updated.isEmpty();
    Instant when=publication(updateOnly?updated:date);
    if(when==null||when.isBefore(now.minusSeconds(review?REVIEW_AGE:172800))||when.isAfter(now.plusSeconds(600)))continue;
    JSONObject row=article(title,summary,url,publisher,when,false);
    if(row!=null){
     int topic=Arrays.asList(SafetySignals.TOPICS).indexOf(row.optString("newsCategory"));
     if(review&&extended(topic))row.put("expiry",when.plusSeconds(REVIEW_AGE).toString());
     else if(when.isBefore(now.minusSeconds(172800)))continue;
     if(updateOnly)row.put("observedType","Updated by publisher");
     out.put(row);
    }
    if(out.length()>=160)break;
   }
  }
  if(!(rss&&channel)&&!atom)throw new java.io.IOException("Unexpected news document");
  return merge(Collections.singletonList(out));
 }
 static JSONArray fetch()throws Exception{return fetch(QUERY);}
 static JSONArray fetch(String query)throws Exception{
  String url="https://api.gdeltproject.org/api/v2/doc/doc?query="+URLEncoder.encode(query,"UTF-8")+"&mode=ArtList&format=json&maxrecords=150&timespan=24h&sort=DateDesc";
  return parse(new JSONObject(boundedGet(url)),Instant.now());
 }
 static JSONArray parse(JSONObject root,Instant now)throws Exception{
  JSONArray articles=root.optJSONArray("articles");
  if(articles==null)throw new java.io.IOException("News index unavailable");
  JSONArray out=new JSONArray();
  DateTimeFormatter parser=DateTimeFormatter.ofPattern("uuuuMMdd'T'HHmmss'Z'",Locale.ROOT).withResolverStyle(ResolverStyle.STRICT);
  for(int i=0;i<Math.min(articles.length(),150);i++){
   JSONObject a=articles.optJSONObject(i);if(a==null||a.isNull("title"))continue;
   String title=plain(a.optString("title"),501),link=a.optString("url");
   if(title.isEmpty()||title.length()>500||!validLink(link))continue;
   Instant time;
   try{time=LocalDateTime.parse(a.optString("seendate"),parser).toInstant(ZoneOffset.UTC);}catch(Exception ex){continue;}
   if(time.isAfter(now.plusSeconds(600))||time.isBefore(now.minusSeconds(86400)))continue;
   JSONObject row=article(title,"",link,new URI(link).getHost(),time,true);
   if(row!=null)out.put(row);
  }
  return merge(Collections.singletonList(out));
 }
 static boolean validLink(String s){
  try{
   if(s.length()>2999)return false;
   URI u=new URI(s);
   return "https".equals(u.getScheme())&&u.getRawUserInfo()==null&&u.getHost()!=null&&u.getHost().contains(".");
  }catch(Exception e){return false;}
 }
}
