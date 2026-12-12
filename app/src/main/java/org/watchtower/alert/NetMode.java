package org.watchtower.alert;
import android.content.*;
import android.net.*;
import android.os.Build;
final class NetMode{
 static NetworkCapabilities caps(Context c){try{ConnectivityManager m=c.getSystemService(ConnectivityManager.class);return m.getNetworkCapabilities(m.getActiveNetwork());}catch(Exception e){return null;}}
 static boolean limited(Context c){NetworkCapabilities n=caps(c);if(n==null)return false;try{int transport=NetworkCapabilities.class.getField("TRANSPORT_SATELLITE").getInt(null);if(n.hasTransport(transport))return true;}catch(Exception ignored){}try{int capability=NetworkCapabilities.class.getField("NET_CAPABILITY_NOT_BANDWIDTH_CONSTRAINED").getInt(null);return !n.hasCapability(capability);}catch(Exception ignored){return false;}}
 static boolean online(Context c){NetworkCapabilities n=caps(c);return n!=null&&n.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);}
 static boolean bulk(Context c){return online(c)&&!limited(c);}
 static String label(Context c){if(!online(c))return "OFFLINE • stored data only";if(limited(c))return "LIMITED NETWORK • "+(Engine.prefs(c).getBoolean("satellite_opt",false)?"small local alerts only":"refresh paused");return "CONNECTED • periodic source updates";}
}
