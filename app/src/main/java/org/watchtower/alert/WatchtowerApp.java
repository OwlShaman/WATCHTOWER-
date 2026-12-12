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
 @Override public void onActivityCreated(Activity a,Bundle b){if(android.os.Build.VERSION.SDK_INT>=33)a.setRecentsScreenshotEnabled(false);if(a instanceof LockActivity || a instanceof CommsActivity || Engine.prefs(a).getBoolean("protect_screens",false))a.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE); }
 @Override public void onActivityStarted(Activity a){started++;}
 @Override public void onActivityStopped(Activity a){started=Math.max(0,started-1);if(started==0)lock();}
 @Override public void onActivityResumed(Activity a){}
 @Override public void onActivityPaused(Activity a){}
 @Override public void onActivitySaveInstanceState(Activity a,Bundle b){}
 @Override public void onActivityDestroyed(Activity a){}
}
