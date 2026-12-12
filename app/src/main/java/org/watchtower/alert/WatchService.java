package org.watchtower.alert;
import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.os.*;
import java.util.concurrent.*;
public final class WatchService extends Service {
 static volatile boolean active=false;
 static final String CHANNEL="watch_mode";
 static final int ID=2417;
 static final String STOP="org.watchtower.alert.STOP_WATCH";
 final Handler ui=new Handler(Looper.getMainLooper());
 final ExecutorService worker=Executors.newSingleThreadExecutor();
 volatile boolean running=false;boolean polling=false;
 final Runnable tick=()->scan();
 static boolean enable(Activity a){try{a.startForegroundService(new Intent(a,WatchService.class));return true;}catch(Exception e){return false;}}
 static void disable(Context c){c.stopService(new Intent(c,WatchService.class));}
 @Override public IBinder onBind(Intent i){return null;}
 @Override public int onStartCommand(Intent i,int flags,int id){
  if(i!=null&&STOP.equals(i.getAction())){stopSelf();return START_NOT_STICKY;}
  if(running)return START_NOT_STICKY;
  try{NotificationManager nm=getSystemService(NotificationManager.class);nm.createNotificationChannel(new NotificationChannel(CHANNEL,"Active WATCHTOWER monitoring",NotificationManager.IMPORTANCE_LOW));
   Intent open=new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP|Intent.FLAG_ACTIVITY_CLEAR_TOP);
   PendingIntent content=PendingIntent.getActivity(this,ID,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
   PendingIntent stop=PendingIntent.getService(this,ID,new Intent(this,WatchService.class).setAction(STOP),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
   Notification n=new Notification.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.ic_menu_compass).setContentTitle("WATCHTOWER • rapid scan").setContentText("Checking local warnings and global sources at supported intervals").setContentIntent(content).addAction(new Notification.Action.Builder(null,"Stop rapid scan",stop).build()).setOngoing(true).setOnlyAlertOnce(true).setShowWhen(false).build();
   if(Build.VERSION.SDK_INT>=29)startForeground(ID,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);else startForeground(ID,n);
   running=true;active=true;Engine.prefs(this).edit().putBoolean("background_watch",true).apply();MonitorJob.schedule(this);ui.post(tick);
  }catch(Exception e){stopSelf();}
  return START_NOT_STICKY;
 }
 void scan(){if(!running||polling)return;if(!NetMode.online(this)){ui.postDelayed(tick,30000);return;}polling=true;worker.submit(()->{try{Engine.poll(this);}catch(Exception ignored){}finally{ui.post(()->{polling=false;if(running)ui.postDelayed(tick,30000);});}});}
 @Override public void onTimeout(int startId,int fgsType){stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();}
 @Override public void onDestroy(){running=false;active=false;ui.removeCallbacksAndMessages(null);worker.shutdownNow();stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy();}
}
