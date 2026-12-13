package org.watchtower.alert;
import android.content.*;
import android.net.*;
import android.os.Build;
final class NetMode{
 static int constant(String name,int fallback){try{return NetworkCapabilities.class.getField(name).getInt(null);}catch(Exception e){return fallback;}}
 static boolean isSatellite(NetworkCapabilities n){if(n==null)return false;try{return n.hasTransport(constant("TRANSPORT_SATELLITE",10));}catch(Exception e){return false;}}
 static boolean constrained(NetworkCapabilities n){if(n==null)return false;if(isSatellite(n))return true;try{int id=constant("NET_CAPABILITY_NOT_BANDWIDTH_CONSTRAINED",-1);if(id<0&&Build.VERSION.SDK_INT>=35)id=37;return id>=0&&!n.hasCapability(id);}catch(Exception e){return false;}}
 static NetworkCapabilities caps(Context c){try{ConnectivityManager m=c.getSystemService(ConnectivityManager.class);return m.getNetworkCapabilities(m.getActiveNetwork());}catch(Exception e){return null;}}
 static boolean limited(Context c){return constrained(caps(c));}
 static boolean online(Context c){NetworkCapabilities n=caps(c);return n!=null&&n.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);}
 static boolean bulk(Context c){return online(c)&&!limited(c);}
 static String label(Context c){if(!online(c))return "OFFLINE • stored data only";if(limited(c))return (isSatellite(caps(c))?"SATELLITE":"LIMITED NETWORK")+" • "+(Engine.prefs(c).getBoolean("satellite_opt",false)?"small local alerts only":"refresh paused");NetworkCapabilities active=caps(c);return active!=null&&active.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)?"Connected · periodic updates":"Internet unconfirmed";}
}
