package org.watchtower.alert;
import android.Manifest;
import android.content.pm.PackageManager;
import android.location.*;
import android.os.*;
import android.widget.Button;
final class LiveTelemetry implements LocationListener {
 final MainActivity activity;final WorldMap map;final Button button;final LocationManager manager;boolean wanted=false,registered=false;
 final Handler ui=new Handler(Looper.getMainLooper());final Runnable tick=new Runnable(){public void run(){map.invalidate();if(wanted)ui.postDelayed(this,1000);}};
 LiveTelemetry(MainActivity a,WorldMap m,Button b){activity=a;map=m;button=b;manager=a.getSystemService(LocationManager.class);}
 void toggle(){if(wanted){wanted=false;pause();update();return;}wanted=true;if(activity.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){activity.requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},83);}else resume();update();}
 void permissionResult(){if(activity.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){wanted=false;update();return;}resume();}
 void resume(){if(!wanted||registered||manager==null)return;try{manager.requestLocationUpdates(LocationManager.GPS_PROVIDER,1000,0,this,Looper.getMainLooper());registered=true;}catch(Exception ignored){}ui.removeCallbacks(tick);ui.post(tick);update();}
 void pause(){if(manager!=null&&registered)try{manager.removeUpdates(this);}catch(Exception ignored){}registered=false;ui.removeCallbacks(tick);map.deviceFix=null;map.gpsWanted=wanted;map.invalidate();}
 void close(){wanted=false;pause();}
 void update(){map.gpsWanted=wanted;button.setText(wanted?"Live GPS: on":"Live GPS: off");map.invalidate();}
 @Override public void onLocationChanged(Location l){if(wanted){map.deviceFix=new Location(l);map.invalidate();}}
 @Override public void onProviderDisabled(String p){map.deviceFix=null;map.invalidate();}
 @Override public void onProviderEnabled(String p){}
 @Override public void onStatusChanged(String p,int s,Bundle e){}
}
