package org.watchtower.alert;
import android.content.*;
import android.net.*;
import android.os.*;
import java.io.*;
import java.net.*;
import java.time.Instant;
import java.util.concurrent.*;
import javax.net.ssl.HttpsURLConnection;

final class SatelliteCheck {
 final Context context; final ConnectivityManager cm; final Handler ui=new Handler(Looper.getMainLooper());final ExecutorService io=Executors.newSingleThreadExecutor();
 interface Reporter {void update(String text);}
 final Reporter reporter; boolean registered=false,closed=false,busy=false; long lastAttempt=-60000; volatile Network satellite; volatile HttpsURLConnection probe;
 SatelliteCheck(Context c,Reporter r){context=c;reporter=r;cm=c.getSystemService(ConnectivityManager.class);}
 final ConnectivityManager.NetworkCallback callback=new ConnectivityManager.NetworkCallback(){
  @Override public void onCapabilitiesChanged(Network n,NetworkCapabilities caps){if(NetMode.isSatellite(caps)&&caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)&&caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_RESTRICTED))satellite=n;else if(n.equals(satellite))satellite=null;ui.post(()->refresh());}
  @Override public void onLost(Network n){if(n.equals(satellite))satellite=null;ui.post(()->refresh());}
 };
 void start(){if(closed||registered||cm==null)return;try{NetworkRequest.Builder b=new NetworkRequest.Builder().addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);int cap=NetMode.constant("NET_CAPABILITY_NOT_BANDWIDTH_CONSTRAINED",37);try{b.removeCapability(cap);}catch(Exception ignored){}cm.registerNetworkCallback(b.build(),callback);registered=true;}catch(Exception ignored){}refresh();}
 void stop(){if(registered)try{cm.unregisterNetworkCallback(callback);}catch(Exception ignored){}registered=false;satellite=null;HttpsURLConnection p=probe;if(p!=null)p.disconnect();}
 void close(){stop();closed=true;io.shutdownNow();}
 Network currentSatellite(){if(cm==null)return null;try{Network n=satellite;if(n==null)n=cm.getActiveNetwork();NetworkCapabilities caps=cm.getNetworkCapabilities(n);return NetMode.isSatellite(caps)&&caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)&&caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_RESTRICTED)?n:null;}catch(Exception e){return null;}}
 void refresh(){if(closed||busy)return;NetworkCapabilities active=NetMode.caps(context);String transport=active==null?"No default network":NetMode.isSatellite(active)?"Satellite":active.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)?"Wi-Fi":active.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)?"Cellular":"Other network";String last=Engine.prefs(context).getString("satellite_probe","No test completed.");reporter.update("Default: "+transport+"\nSatellite app-data network: "+(currentSatellite()!=null?"Detected (not yet proof of internet access)":"Not detected")+"\n"+last);}
 void test(){if(closed||busy)return;if(!Engine.prefs(context).getBoolean("satellite_opt",false)){reporter.update("Enable the experimental satellite-data option first.");return;}Network n=currentSatellite();if(n==null){reporter.update("No accessible satellite-data network. No test sent. Keep mobile service enabled; a compatible carrier and coverage are required.");return;}long now=SystemClock.elapsedRealtime();if(now-lastAttempt<60000){reporter.update("Wait at least one minute between manual tests to conserve satellite bandwidth.");return;}lastAttempt=now;busy=true;reporter.update("Testing a small HTTPS request on the detected satellite network only…");io.submit(()->{String result;long begin=SystemClock.elapsedRealtime();HttpsURLConnection connection=null;try{NetworkCapabilities caps=cm.getNetworkCapabilities(n);if(!NetMode.isSatellite(caps))throw new IOException("Satellite transport lost");connection=(HttpsURLConnection)n.openConnection(new URL("https://api.weather.gov/"));probe=connection;connection.setInstanceFollowRedirects(false);connection.setConnectTimeout(30000);connection.setReadTimeout(30000);connection.setRequestProperty("User-Agent","WATCHTOWER-Android satellite connectivity test");connection.setRequestProperty("Accept-Encoding","identity");int code=connection.getResponseCode();if(code!=200)throw new IOException("HTTP "+code);int bytes=0;try(InputStream in=connection.getInputStream()){byte[] b=new byte[256];int count;while((count=in.read(b,0,Math.min(b.length,4097-bytes)))!=-1){bytes+=count;if(bytes>4096)throw new IOException("Response exceeded 4 KiB budget");if(SystemClock.elapsedRealtime()-begin>60000)throw new IOException("Time budget exceeded");}}if(bytes==0||!NetMode.isSatellite(cm.getNetworkCapabilities(n)))throw new IOException("Satellite transport not confirmed at completion");result="SATELLITE HTTPS TEST PASSED • "+bytes+" response bytes • "+(SystemClock.elapsedRealtime()-begin)+" ms";
 }catch(Exception e){result="Satellite test not confirmed: "+e.getClass().getSimpleName()+" • "+(e.getMessage()==null?"connection unavailable":e.getMessage());}finally{probe=null;if(connection!=null)connection.disconnect();}final String report=result+"\n"+Instant.now();ui.post(()->{if(closed)return;busy=false;Engine.prefs(context).edit().putString("satellite_probe",report).apply();refresh();});});}
}
