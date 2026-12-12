package org.watchtower.alert;
import org.json.JSONObject;
import java.time.Instant;
final class WatchPolicy {
 static long interval(String name){if(name.equals("NWS local alerts")||name.equals("USGS global earthquakes"))return 60000L;if(name.equals("NASA global natural events")||name.equals("GDACS global disaster advisories")||name.equals("NOAA space weather"))return 300000L;return 900000L;}
 static boolean due(long now,long last,long interval){return now<last||now-last>=interval;}
 static boolean nearby(JSONObject x,String source,String point,Instant now){
  if(x.optBoolean("mediaReport"))return false;
  try{
   String expiry=x.optString("expiry");if(!expiry.isEmpty()&&!Instant.parse(expiry).isAfter(now))return false;
   if(source.equals("NWS local alerts"))return x.optBoolean("notify");
   if(source.equals("USGS global earthquakes"))return x.optBoolean("notify")&&Instant.parse(x.optString("observed")).isAfter(now.minusSeconds(3600));
   if(!source.equals("NASA global natural events")&&!source.equals("GDACS global disaster advisories"))return false;
   String cat=x.optString("category");boolean fire=cat.equals("Fires");
   if(source.startsWith("NASA")&&!fire)return false;
   if(source.startsWith("GDACS")&&ThreatPriority.level(x,false)<3)return false;
   Instant time=Instant.parse(x.optString("observed"));if(time.isBefore(now.minusSeconds(21600))||time.isAfter(now.plusSeconds(600)))return false;
   double lat=x.optDouble("lat"),lon=x.optDouble("lon");String[] a=point.split(",");double pl=Double.parseDouble(a[0]),pn=Double.parseDouble(a[1]);
   return Double.isFinite(lat)&&Double.isFinite(lon)&&Math.abs(lat)<=90&&Math.abs(lon)<=180&&Rules.km(pl,pn,lat,lon)<=(fire?25:100);
  }catch(Exception ex){return false;}
 }
}
