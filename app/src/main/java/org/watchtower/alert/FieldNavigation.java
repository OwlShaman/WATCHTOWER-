package org.watchtower.alert;
import android.Manifest;
import android.app.*;
import android.content.pm.PackageManager;
import android.location.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.io.File;
import java.util.*;

final class FieldNavigation {
 static final class Point {final double lat,lon;final boolean start;Point(double a,double b,boolean s){lat=a;lon=b;start=s;}}
 final FieldActivity activity;final FieldMap map;final String key;final TextView status,guidance;Button gpsButton,recordButton,waypointButton;
 final Handler handler=new Handler(Looper.getMainLooper());final ArrayList<Point> trail=new ArrayList<>(); LocationManager manager;Location fix;Point target;boolean wanted=false,registered=false,recording=false,segment=true,closed=false;int returnIndex=-1;
 FieldNavigation(FieldActivity a,File dir,FieldMap m){activity=a;map=m;key="navigation:"+dir.getName();status=a.text("GPS not started",12,0xff64e7ed);guidance=a.text("Choose a waypoint or record a trail.",12,0xffb4c7d3);map.destination=this::target;restore();}
 final Runnable tick=new Runnable(){public void run(){if(!closed){render();handler.postDelayed(this,1000);}}};
 boolean fresh(){return registered&&fix!=null&&SystemClock.elapsedRealtimeNanos()-fix.getElapsedRealtimeNanos()<=15000000000L;}
 boolean accurate(){return fresh()&&fix.hasAccuracy()&&fix.getAccuracy()<=30;}
 boolean inArea(){return fresh()&&map.contains(fix.getLatitude(),fix.getLongitude());}
 boolean hasPermission(){return activity.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED;}
 void start(){if(closed)return;if(!hasPermission()){activity.requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},31);return;}wanted=true;resume();}
 void permissionResult(){if(hasPermission())start();else{wanted=false;render();status.setText("Precise location permission required. Offline map still available.");}}
 void toggleGps(){if(wanted){wanted=false;pause();}else start();render();}
 void resume(){if(closed)return;handler.removeCallbacks(tick);handler.post(tick);if(!wanted||registered||!hasPermission())return;try{manager=activity.getSystemService(LocationManager.class);if(manager==null||!manager.isProviderEnabled(LocationManager.GPS_PROVIDER)){wanted=false;render();status.setText("Enable device location services. Internet is not required.");return;}manager.requestLocationUpdates(LocationManager.GPS_PROVIDER,1500,0,listener,Looper.getMainLooper());registered=true;segment=true;activity.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);}catch(Exception e){wanted=false;registered=false;}render();}
 void pause(){handler.removeCallbacks(tick);if(manager!=null)try{manager.removeUpdates(listener);}catch(Exception ignored){}registered=false;fix=null;recording=false;segment=true;activity.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);save();render();}
 void close(){pause();closed=true;handler.removeCallbacks(tick);}
 final LocationListener listener=new LocationListener(){@Override public void onLocationChanged(Location l){if(!registered||closed)return;boolean gap=!fresh();fix=new Location(l);if(gap||!accurate()||!inArea())segment=true;
  if(recording&&accurate()&&inArea()){Point last=trail.isEmpty()?null:trail.get(trail.size()-1);if(trail.size()>=5000){recording=false;message("Trail limit reached; saved points retained.");}else if(segment||last==null||Rules.km(last.lat,last.lon,l.getLatitude(),l.getLongitude())*1000>=Math.max(12,l.getAccuracy())){trail.add(new Point(l.getLatitude(),l.getLongitude(),segment||last==null));segment=false;save();}}render();}
 @Override public void onProviderEnabled(String p){render();}@Override public void onProviderDisabled(String p){fix=null;segment=true;render();}@Override public void onStatusChanged(String p,int s,Bundle b){}};
 void message(String s){Toast.makeText(activity,s,Toast.LENGTH_LONG).show();}
 void center(){if(!fresh()){message("Waiting for GPS fix.");return;}if(!inArea()){message("Outside downloaded map. Select a different saved map.");return;}map.center(fix.getLatitude(),fix.getLongitude());}
 void choose(){map.choosing=!map.choosing;render();if(map.choosing)message("Tap your destination on the saved map.");}
 void target(double lat,double lon){target=new Point(lat,lon,false);returnIndex=-1;map.choosing=false;save();render();}
 void toggleRecord(){if(recording){recording=false;segment=true;save();}else if(!accurate()||!inArea()){message("Wait for GPS accuracy within 30 m and enter the map area.");}else if(trail.size()>=5000){message("Trail full. Clear only when no longer needed.");}else{recording=true;segment=true;trail.add(new Point(fix.getLatitude(),fix.getLongitude(),true));segment=false;save();}render();}
 void retrace(){if(trail.isEmpty()){message("No trail recorded.");return;}recording=false;segment=true;returnIndex=trail.size()-1;target=trail.get(returnIndex);save();render();}
 void next(){if(returnIndex<0||target==null){message("Select Retrace first.");return;}if(!accurate()||Rules.km(fix.getLatitude(),fix.getLongitude(),target.lat,target.lon)*1000>Math.max(25,fix.getAccuracy())){message("Reach the selected breadcrumb with a reliable GPS fix first.");return;}if(returnIndex==0||trail.get(returnIndex).start){message(returnIndex==0?"First recorded point reached.":"Recording gap. No continuous return trail beyond this point.");returnIndex=-1;target=null;}else target=trail.get(--returnIndex);save();render();}
 void clear(){new AlertDialog.Builder(activity).setTitle("Clear navigation data?").setMessage("Remove this map's saved waypoint and breadcrumbs. The downloaded map is retained.").setNegativeButton("Cancel",null).setPositiveButton("Clear",(d,i)->{recording=false;segment=true;trail.clear();target=null;returnIndex=-1;save();render();}).show();}
 void save(){try{JSONArray pts=new JSONArray();for(Point p:trail)pts.put(new JSONArray().put(p.lat).put(p.lon).put(p.start));JSONObject d=new JSONObject().put("trail",pts);if(target!=null)d.put("target",new JSONArray().put(target.lat).put(target.lon));Engine.prefs(activity).edit().putString(key,d.toString()).apply();}catch(Exception ignored){}}
 void restore(){try{JSONObject d=new JSONObject(Engine.prefs(activity).getString(key,"{}"));JSONArray pts=d.optJSONArray("trail");if(pts!=null)for(int i=0;i<Math.min(5000,pts.length());i++){JSONArray p=pts.getJSONArray(i);trail.add(new Point(p.getDouble(0),p.getDouble(1),p.optBoolean(2)));}JSONArray p=d.optJSONArray("target");if(p!=null)target=new Point(p.getDouble(0),p.getDouble(1),false);}catch(Exception ignored){}}
 void render(){if(closed)return;boolean live=fresh();if(live){String accuracy=fix.hasAccuracy()?String.format(Locale.US,"±%.0f m",fix.getAccuracy()):"accuracy unknown";String elevation=fix.hasAltitude()?String.format(Locale.US," • elev %.0f m",fix.getAltitude()):"";status.setText(String.format(Locale.US,"GPS • %.5f, %.5f • %s%s%s",fix.getLatitude(),fix.getLongitude(),accuracy,elevation,inArea()?"":" • OUTSIDE MAP"));}else status.setText(wanted?"GPS • waiting for fresh satellite fix":"GPS off • saved map available");
 if(map.choosing)guidance.setText("Tap a destination on the map.");else if(target!=null&&live){float[] v=new float[2];Location.distanceBetween(fix.getLatitude(),fix.getLongitude(),target.lat,target.lon,v);float bearing=(v[1]+360)%360;guidance.setText(String.format(Locale.US,"%s • %.0f m • %03.0f° true • %s%s",returnIndex>=0?"Retrace "+(returnIndex+1)+"/"+trail.size():"Waypoint",v[0],bearing,Atmosphere.direction(bearing),accurate()?"":" • LOW ACCURACY"));}else guidance.setText((target!=null?"Waypoint saved • awaiting GPS":"No waypoint")+" • "+trail.size()+" breadcrumbs"+(recording?" • RECORDING":""));
 map.fix=live?fix:null;map.target=target;map.track.clear();map.track.addAll(trail);map.invalidate();if(gpsButton!=null)gpsButton.setText(wanted?"Stop GPS":"Start GPS");if(recordButton!=null)recordButton.setText(recording?"Stop rec.":"Record");if(waypointButton!=null)waypointButton.setText(map.choosing?"Cancel":"Waypoint");}
}
