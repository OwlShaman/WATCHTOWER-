package org.watchtower.alert;
import android.app.*;
import android.content.*;
import android.os.Build;
import org.json.*;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
final class Engine {
    static final String NWS="https://api.weather.gov/alerts/active", EQ="https://earthquake.usgs.gov/earthquakes/feed/v1.0/summary/2.5_day.geojson", NASA="https://eonet.gsfc.nasa.gov/api/v3/events?status=open&days=30", KP="https://services.swpc.noaa.gov/products/noaa-planetary-k-index.json";
    static final String FIELDS="temperature_2m_max,temperature_2m_min,precipitation_sum,wind_speed_10m_max";
    static android.content.SharedPreferences prefs(Context c){return c.getSharedPreferences("watchtower",Context.MODE_PRIVATE);}
    static final ThreadLocal<Integer> LIMIT=new ThreadLocal<>();
    static final ThreadLocal<Integer> NEWS_TIMEOUT=new ThreadLocal<>();
    static String get(String address) throws Exception {
        HttpsURLConnectionGuard guard=new HttpsURLConnectionGuard(address);
        return guard.read();
    }
    static final class HttpFailure extends IOException {
        final int code; final String retryAfter;
        HttpFailure(int c,String h){super("HTTP "+c);code=c;retryAfter=h;}
    }
    static final class HttpsURLConnectionGuard {
        final String address; HttpsURLConnectionGuard(String address){this.address=address;}
        String read() throws Exception {return read(0);}
        String read(int hops) throws Exception {
            URL u=new URL(address); if(!u.getProtocol().equals("https")) throw new IOException("HTTPS required");
            javax.net.ssl.HttpsURLConnection c=(javax.net.ssl.HttpsURLConnection)u.openConnection();
            c.setInstanceFollowRedirects(false);c.setConnectTimeout(NEWS_TIMEOUT.get()==null?15000:NEWS_TIMEOUT.get());c.setReadTimeout(NEWS_TIMEOUT.get()==null?20000:NEWS_TIMEOUT.get());c.setRequestProperty("User-Agent","WATCHTOWER-Android/0.9.1 (prototype)");c.setRequestProperty("Accept","application/json, application/geo+json, */*");
            try { int code=c.getResponseCode();
                if((code==301||code==302||code==307||code==308)&&hops<2&&"www.ungeneva.org".equals(u.getHost())){
                    String target=c.getHeaderField("Location");
                    if(target!=null){
                        URL next=new URL(u,target);
                        if("https".equals(next.getProtocol())&&u.getHost().equals(next.getHost())&&next.getUserInfo()==null&&next.getPort()==u.getPort())
                            return new HttpsURLConnectionGuard(next.toString()).read(hops+1);
                    }
                }
                if(code!=200) throw new HttpFailure(code,c.getHeaderField("Retry-After"));
                try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1){if(out.size()+n>(LIMIT.get()==null?24000000:LIMIT.get()))throw new IOException("Feed too large");out.write(buf,0,n);}return out.toString(StandardCharsets.UTF_8.name());}
            }finally{c.disconnect();}
        }
    }
    static JSONObject load(Context c,String key){try{return new JSONObject(prefs(c).getString(key,"{}"));}catch(Exception e){return new JSONObject();}}
    static void save(Context c,String key,JSONObject value){prefs(c).edit().putString(key,value.toString()).apply();}
    static String point(Context c){return prefs(c).getString("point","44.0521,-123.0868");}
    static JSONObject item(String id,String title,String description,String expiry,boolean notify) throws JSONException{return new JSONObject().put("id",id).put("title",title).put("description",description).put("expiry",expiry).put("notify",notify);}
    static JSONArray nws(String point) throws Exception {
        return readNws(new JSONObject(get(NWS+"?point="+point)),Instant.now());
    }
    static JSONArray readNws(JSONObject doc,Instant now)throws Exception{
        JSONArray out=new JSONArray(),fs=doc.getJSONArray("features");
        for(int i=0;i<fs.length();i++) {JSONObject f=fs.getJSONObject(i),p=f.getJSONObject("properties");String exp=p.optString("expires"),name=p.optString("event","Official alert");
            if(!Rules.validAlert(p.optString("status"),p.optString("messageType"),exp,now))continue;
            boolean sec=Rules.security(name),urgent=sec||Arrays.asList("Severe","Extreme").contains(p.optString("severity"));
            String instruction=p.isNull("instruction")?"":p.optString("instruction");
            String detail=p.optString("severity")+" • "+p.optString("areaDesc")+(instruction.isEmpty()?"":"\n"+instruction);
            JSONObject report=item(f.optString("id")+p.optString("sent"),name,detail,exp,urgent).put("severity",p.optString("severity")).put("observed",p.optString("sent")).put("certainty",p.optString("certainty")).put("urgency",p.optString("urgency")).put("issuer",p.optString("senderName"));report.put("eventDescription",p.optString("description")).put("area",p.optString("areaDesc")).put("instruction",instruction);out.put(report);
        }return out;
    }
    static JSONArray quake(String point) throws Exception {return quakeData(point,get(EQ));}
    static JSONArray quakeData(String point,String raw) throws Exception {
        String[] xy=point.split(",");double lat=Double.parseDouble(xy[0]),lon=Double.parseDouble(xy[1]);JSONArray fs=new JSONObject(raw).getJSONArray("features"),out=new JSONArray();
        for(int i=0;i<fs.length();i++){JSONObject f=fs.getJSONObject(i),p=f.getJSONObject("properties");if(!p.optString("type").equals("earthquake"))continue;double m=p.optDouble("mag",0);JSONArray co=f.getJSONObject("geometry").getJSONArray("coordinates");double km=Rules.km(lat,lon,co.getDouble(1),co.getDouble(0));if(km>250&&m<5)continue;Instant expiry=Instant.ofEpochMilli(p.getLong("time")).plus(Duration.ofDays(1));if(expiry.isBefore(Instant.now()))continue;
            out.put(item(f.getString("id"),"M "+m+" earthquake",p.optString("place")+" • Recorded by USGS",expiry.toString(),km<=250&&m>=4.5).put("lat",co.getDouble(1)).put("lon",co.getDouble(0)).put("category","Earthquakes").put("observed",Instant.ofEpochMilli(p.getLong("time")).toString()).put("depthKm",co.opt(2)).put("magnitude",m).put("place",p.optString("place")).put("felt",p.opt("felt")).put("mmi",p.opt("mmi")).put("cdi",p.opt("cdi")).put("tsunami",p.opt("tsunami")).put("review",p.optString("status")).put("alert",p.optString("alert")).put("sourceUrl",p.optString("url")).put("detailUrl",p.optString("detail")).put("updated",Instant.ofEpochMilli(p.optLong("updated",p.getLong("time"))).toString()));}
        return out;
    }
    static JSONArray nasa()throws Exception{return nasaData(get(NASA));}
    static JSONArray nasaData(String raw)throws Exception{
        JSONArray fs=new JSONObject(raw).getJSONArray("events"),out=new JSONArray();
        for(int i=0;i<fs.length();i++){
            JSONObject f=fs.getJSONObject(i); String title=android.text.Html.fromHtml(f.getString("title"),0).toString();
            if(title.toLowerCase(Locale.ROOT).contains("prescribed fire"))continue;
            JSONArray cats=f.optJSONArray("categories");String cat="";
            if(cats!=null)for(int j=0;j<cats.length();j++){JSONObject c=cats.optJSONObject(j);if(c==null)continue;String id=c.optString("id");if(id.equals("wildfires"))cat="Fires";else if(id.equals("volcanoes"))cat="Volcanoes";else if(id.equals("severeStorms"))cat="Storms";else if(id.equals("floods"))cat="Floods / tsunami";else if(id.equals("landslides")||id.equals("dustHaze"))cat="Other hazards";}
            if(cat.isEmpty())continue;
            JSONObject x=item(f.getString("id"),title,"NASA EONET observation; not an official warning or evacuation order.","",false).put("category",cat).put("eventDescription",f.optString("description")).put("observations",f.optJSONArray("geometry")==null?0:f.optJSONArray("geometry").length()).put("detailUrl","https://eonet.gsfc.nasa.gov/api/v3/events/"+UriSafe.segment(f.getString("id"))).put("sourceUrl",f.optString("link"));
            JSONArray geometry=f.optJSONArray("geometry");JSONObject latest=null;
            if(geometry!=null)for(int j=0;j<geometry.length();j++){JSONObject g=geometry.optJSONObject(j);if(g!=null&&(latest==null||g.optString("date").compareTo(latest.optString("date"))>0))latest=g;}
            if(latest!=null){x.put("observed",latest.optString("date"));if(!latest.isNull("magnitudeValue"))x.put("measurement",latest.optString("magnitudeValue")+" "+latest.optString("magnitudeUnit"));x.put("geometryType",latest.optString("type"));JSONArray coords=latest.optJSONArray("coordinates");if(latest.optString("type").equals("Point")&&coords!=null&&coords.length()>=2){double lon=coords.optDouble(0),lat=coords.optDouble(1);if(Double.isFinite(lat)&&Double.isFinite(lon)&&Math.abs(lat)<=90&&Math.abs(lon)<=180)x.put("lat",lat).put("lon",lon);}}
            out.put(x);
        }return out;
    }
    static JSONArray solar()throws Exception{JSONArray rows=new JSONArray(get(KP));for(int i=rows.length()-1;i>=0;i--){Object row=rows.get(i);String time;double value;if(row instanceof JSONObject){JSONObject o=(JSONObject)row;time=o.optString("time_tag");value=o.optDouble("Kp",o.optDouble("kp"));}else if(row instanceof JSONArray){JSONArray a=(JSONArray)row;time=a.optString(0);value=a.optDouble(1);}else continue;if(time.isEmpty()||!Double.isFinite(value)||value<0||value>9)continue;return new JSONArray().put(item("kp","Planetary Kp: "+value,"Observation time (UTC): "+time+". Global measurement, not a point on the map.","",false));}throw new IOException("No valid Kp observation");}
    interface Fetch {JSONArray run()throws Exception;}
    static void poll(Context c)throws Exception{
        java.util.concurrent.Future<?> news=NewsIntel.start(c);
        agencyPoll(c);
        LocalScanner.poll(c.getApplicationContext());
        if(news!=null&&!Thread.currentThread().isInterrupted()){
            try{news.get(45,java.util.concurrent.TimeUnit.SECONDS);}
            catch(java.util.concurrent.ExecutionException|java.util.concurrent.TimeoutException ignored){}
        }
    }
    static synchronized void agencyPoll(Context c)throws Exception{
        JSONObject state=load(c,"state");state.remove(NewsIntel.SOURCE);state.remove("World news / GDELT");String point=point(c);if(!point.equals(state.optString("point"))){state=new JSONObject().put("point",point);}
        if(Thread.currentThread().isInterrupted()||!NetMode.online(c))return;if(NetMode.limited(c)){if(!prefs(c).getBoolean("satellite_opt",false))return;LIMIT.set(262144);try{source(c,state,"NWS local alerts",()->nws(point));}finally{LIMIT.remove();}return;}source(c,state,"NWS local alerts",()->nws(point));source(c,state,"USGS global earthquakes",()->quake(point));source(c,state,"NASA global natural events",Engine::nasa);source(c,state,"NOAA space weather",Engine::solar); weather(c,point); source(c,state,Bulletins.WHO,Bulletins::outbreaks);source(c,state,Bulletins.CPSC,Bulletins::recalls); source(c,state,"GDACS global disaster advisories",GdacsGeo::fetch);source(c,state,"CDC travel health notices",()->AgencyFeeds.rss("https://wwwnc.cdc.gov/travel/rss/notices.xml","CDC travel health notice"));source(c,state,"CISA cyber advisories",AgencyFeeds::cyber);source(c,state,"State Department travel security",()->AgencyFeeds.rss("https://travel.state.gov/_res/rss/TAsTWs.xml","State Department travel advisory"));
    }
    static void weather(Context c,String point)throws JSONException {if(Thread.currentThread().isInterrupted()||!NetMode.bulk(c))return;long now=System.currentTimeMillis();String weatherKey="attempt:weather:"+point;if(!WatchPolicy.due(now,prefs(c).getLong(weatherKey,0),300000L))return;prefs(c).edit().putLong(weatherKey,now).apply();
        JSONObject cached=load(c,"weather");if(!point.equals(cached.optString("point")))cached=new JSONObject().put("point",point);
        try{String[] xy=point.split(",");String uri="https://api.open-meteo.com/v1/forecast?latitude="+xy[0]+"&longitude="+xy[1]+"&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,wind_speed_10m,wind_direction_10m,wind_gusts_10m&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_sum,snowfall_sum&precipitation_unit=inch&temperature_unit=fahrenheit&wind_speed_unit=mph&timezone=auto&forecast_days=7";
            JSONObject d=new JSONObject(get(uri));d.getJSONObject("current");d.getJSONObject("daily");d.put("point",point).put("checked",Instant.now().toString());cached=d;
            double lat=Double.parseDouble(xy[0]), lon=Double.parseDouble(xy[1]);
            if(lat>=42 && lat<49.1 && lon>=-125 && lon<=-120 && NetMode.bulk(c)){
                boolean wa=lat>=46.3;
                String pass=wa?"Snoqualmie Pass":lat<43.8?"Willamette Pass":"Santiam Pass";
                String coords=wa?"47.42&longitude=-121.41":lat<43.8?"43.60&longitude=-122.04":"44.42&longitude=-121.85";
                d.put("passName",pass);
                try{
                    JSONObject mountain=new JSONObject(get("https://api.open-meteo.com/v1/forecast?latitude="+coords+"&daily=snowfall_sum&precipitation_unit=inch&timezone=America%2FLos_Angeles&forecast_days=7"));
                    d.put("passWeather",mountain);
                }catch(Exception unavailable){ /* keep local forecast */ }
                if(!Thread.currentThread().isInterrupted() && NetMode.bulk(c))try{
                    String office=wa?"SEW":lat<43.5?"MFR":"PQR";
                    String api="https://api.weather.gov/products/";
                    JSONObject latest=new JSONObject(get(api+"types/AFD/locations/"+office)).getJSONArray("@graph").getJSONObject(0);
                    String id=latest.getString("id");
                    if(!id.matches("[a-fA-F0-9-]{36}"))throw new IOException();
                    JSONObject product=new JSONObject(get(api+id));
                    Instant issued=OffsetDateTime.parse(product.getString("issuanceTime")).toInstant();
                    if(issued.isAfter(Instant.now().minus(Duration.ofHours(12))) && !issued.isAfter(Instant.now())){
                        String body=product.getString("productText").replaceAll("\\s+"," ");
                        java.util.regex.Matcher match=java.util.regex.Pattern.compile("(?i)atmospheric river|landslides?|debris flows?|flooding|heavy rain|heavy snow").matcher(body);
                        if(match.find()){
                            int start=Math.max(0,body.lastIndexOf(". ",match.start())+1);
                            int end=body.indexOf(". ",match.end());
                            if((end<0?body.length():end)-start<700)d.put("regionalText",body.substring(start,end<0?body.length():end+1).trim());
                            d.put("regionalOffice",office).put("regionalIssued",issued.toString()).put("regionalLink",api+id);
                        }
                    }
                }catch(Exception unavailable){ /* optional regional forecast */ }
            }
        }catch(Exception e){cached.put("error","Weather refresh failed");}
        if(point.equals(point(c)))save(c,"weather",cached);
    }
    static void source(Context c,JSONObject state,String name,Fetch f)throws JSONException{if(Thread.currentThread().isInterrupted()||!NetMode.online(c)||(NetMode.limited(c)&&LIMIT.get()==null))return;
        long now=System.currentTimeMillis();String key="attempt:"+name+(name.equals("NWS local alerts")||name.equals("USGS global earthquakes")?":"+state.optString("point"):"");if(!WatchPolicy.due(now,prefs(c).getLong(key,0),WatchPolicy.interval(name)))return;prefs(c).edit().putLong(key,now).apply();
        JSONObject old=state.optJSONObject(name);if(old==null)old=new JSONObject().put("items",new JSONArray());
        try{JSONArray a=f.run();old=new JSONObject().put("items",a).put("checked",Instant.now().toString());for(int i=0;i<a.length();i++){JSONObject x=a.getJSONObject(i);if(point(c).equals(state.optString("point"))&&WatchPolicy.nearby(x,name,state.optString("point"),Instant.now()))notifyOnce(c,name,x);}}
        catch(Exception e){old.put("error","Refresh failed; cached data may be outdated.");}
        state.put(name,old);save(c,"state",state);
    }
    static void notifyOnce(Context c,String source,JSONObject item){try{if(!prefs(c).contains("point")||!prefs(c).getBoolean("notify:"+source,true))return;
        android.content.SharedPreferences p=prefs(c);String key="seen:"+source+item.getString("id");if(p.contains(key))return;
        NotificationManager nm=c.getSystemService(NotificationManager.class);if(!nm.areNotificationsEnabled())return;
        nm.createNotificationChannel(new NotificationChannel("alerts","Disaster alerts",NotificationManager.IMPORTANCE_HIGH));
        Intent open=new Intent(c,MainActivity.class).putExtra("open_alerts",true).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);PendingIntent pi=PendingIntent.getActivity(c,key.hashCode(),open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        nm.notify(key.hashCode(),new Notification.Builder(c,"alerts").setSmallIcon(android.R.drawable.ic_dialog_alert).setContentTitle(item.getString("title")).setContentText(source+" • near saved monitoring point").setStyle(new Notification.BigTextStyle().bigText(source+" • Report near saved monitoring point. Open WATCHTOWER for source details. Follow official instructions.")).setCategory(Notification.CATEGORY_EVENT).setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(pi).setAutoCancel(true).build());p.edit().putLong(key,System.currentTimeMillis()).apply();
    }catch(Exception ignored){}}
    static synchronized String history(Context c)throws Exception{if(!NetMode.bulk(c))throw new IOException("Ordinary data connection required");
        String point=point(c);String[] xy=point.split(",");LocalDate today=LocalDate.now(ZoneOffset.UTC),start=today.minusYears(10),end=today.minusDays(7);
        String base="latitude="+xy[0]+"&longitude="+xy[1]+"&daily="+FIELDS+"&timezone=UTC";
        JSONObject daily=new JSONObject(get("https://archive-api.open-meteo.com/v1/archive?"+base+"&start_date="+start+"&end_date="+end)).getJSONObject("daily");
        if(!point.equals(point(c)))throw new IOException("Location changed; retry");
        save(c,"baseline",new JSONObject().put("point",point).put("start",start.toString()).put("end",end.toString()).put("daily",daily));
        return compare(c);
    }
    static String compare(Context c)throws Exception{if(!NetMode.bulk(c))return "Historical forecast comparison paused on limited network";
        JSONObject b=load(c,"baseline");String point=point(c);if(!point.equals(b.optString("point")))return "Historical baseline not loaded for this point.";String[] xy=point.split(",");
        String base="latitude="+xy[0]+"&longitude="+xy[1]+"&daily="+FIELDS+"&timezone=UTC";
        JSONObject daily=b.getJSONObject("daily"), forecast=new JSONObject(get("https://api.open-meteo.com/v1/forecast?"+base+"&forecast_days=1")).getJSONObject("daily");
        JSONArray dates=daily.getJSONArray("time");LocalDate today=LocalDate.now(ZoneOffset.UTC);StringBuilder s=new StringBuilder("Archive: "+b.optString("start")+" to "+b.optString("end")+"\nForecast vs seasonal 5th–95th percentiles (not a warning).\n");
        for(String field:FIELDS.split(",")){ArrayList<Double> values=new ArrayList<>();JSONArray a=daily.getJSONArray(field);for(int i=0;i<dates.length();i++)if(!a.isNull(i)&&Rules.seasonalDistance(LocalDate.parse(dates.getString(i)),today)<=15)values.add(a.getDouble(i));if(values.size()<200)continue;double v=forecast.getJSONArray(field).getDouble(0),lo=Rules.percentile(values,.05),hi=Rules.percentile(values,.95);s.append(String.format(Locale.US,"%s: %.1f (%.1f–%.1f) %s\n",field,v,lo,hi,(v<lo||v>hi)?"outside range":"within range"));}
        if(!point.equals(point(c)))throw new IOException("Location changed; retry");prefs(c).edit().putString("comparison",s.toString()).apply();return s.toString();
    }
}
