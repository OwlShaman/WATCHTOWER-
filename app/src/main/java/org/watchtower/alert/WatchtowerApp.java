package org.watchtower.alert;
import android.app.*;
import android.os.Bundle;
import android.view.WindowManager;
public final class WatchtowerApp extends Application implements Application.ActivityLifecycleCallbacks {
 private static boolean unlocked=false;
 private int started=0;
 static boolean unlocked(){return unlocked;}
 static void unlock(){unlocked=true;}
 static void lock(){unlocked=false;}
 @Override public void onCreate(){super.onCreate();registerActivityLifecycleCallbacks(this);}
 static boolean development(Activity a){return (a.getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE)!=0;}
 static void screenPolicy(Activity a){
 boolean protect=Engine.prefs(a).getBoolean("protect_screens",false)||(!development(a)&&(a instanceof LockActivity||a instanceof CommsActivity));
 if(protect)a.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);else a.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
 if(android.os.Build.VERSION.SDK_INT>=33)a.setRecentsScreenshotEnabled(false);
 }
 @Override public void onActivityCreated(Activity a,Bundle b){screenPolicy(a);}

 @Override public void onActivityStarted(Activity a){started++;}
 @Override public void onActivityStopped(Activity a){started=Math.max(0,started-1);if(started==0)lock();}
 @Override public void onActivityResumed(Activity a){}
 @Override public void onActivityPaused(Activity a){}
 @Override public void onActivitySaveInstanceState(Activity a,Bundle b){}
 @Override public void onActivityDestroyed(Activity a){}
}
