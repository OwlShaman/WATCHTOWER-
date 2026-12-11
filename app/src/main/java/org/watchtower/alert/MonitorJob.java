package org.watchtower.alert;
import android.app.job.*;
import android.content.*;
import java.util.concurrent.*;
public final class MonitorJob extends JobService {
    private final ExecutorService executor=Executors.newSingleThreadExecutor();
    private Future<?> running;
    static void schedule(Context c){JobScheduler js=c.getSystemService(JobScheduler.class);if(js.getPendingJob(81)==null)js.schedule(new JobInfo.Builder(81,new ComponentName(c,MonitorJob.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(15*60*1000L).setPersisted(true).build());}
    @Override public boolean onStartJob(JobParameters p){running=executor.submit(()->{try{Engine.poll(this);Engine.compare(this);}catch(Exception ignored){}finally{if(!Thread.currentThread().isInterrupted())jobFinished(p,false);}});return true;}
    @Override public boolean onStopJob(JobParameters p){if(running!=null)running.cancel(true);return true;}
    @Override public void onDestroy(){executor.shutdownNow();super.onDestroy();}
}
