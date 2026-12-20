package org.watchtower.alert;

import android.app.*;
import android.content.*;
import android.os.*;
import java.io.*;
import java.net.URL;
import java.util.*;
import javax.net.ssl.HttpsURLConnection;
import javazoom.jl.decoder.*;
import org.json.JSONObject;
import org.vosk.Model;
import org.vosk.Recognizer;

public final class ScannerService extends Service {
    static final String CHANNEL="scanner_monitor", REPORT="scanner_unverified";
    static final int ID=6548;
    static volatile String state="Stopped", transcript="";
    private volatile Thread worker;
    private NotificationManager nm;
    private final Map<String,Long> last=new HashMap<>();

    @Override public IBinder onBind(Intent i){return null;}
    private Notification ongoing(String status){
        PendingIntent stop=PendingIntent.getService(this,ID,new Intent(this,ScannerService.class).setAction("stop"),PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("WATCHTOWER • scanner").setContentText(status).setOngoing(true)
            .addAction(new Notification.Action.Builder(android.R.drawable.ic_delete,"Stop",stop).build()).build();
    }
    private void status(String s){
        if(Thread.currentThread()!=worker)return;
        state=s;
        nm.notify(ID,ongoing(s));
    }
    @Override public int onStartCommand(Intent i,int flags,int id){
        if(i==null||"stop".equals(i.getAction())){stopSelf();return START_NOT_STICKY;}
        if(worker!=null)return START_NOT_STICKY;
        nm=getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(CHANNEL,"Scanner status",NotificationManager.IMPORTANCE_LOW));
        nm.createNotificationChannel(new NotificationChannel(REPORT,"Unverified scanner mentions",NotificationManager.IMPORTANCE_DEFAULT));
        state="Preparing English speech model";
        try{startForeground(ID,ongoing(state));}
        catch(RuntimeException ex){state="Android blocked background monitoring";stopSelf();return START_NOT_STICKY;}
        String source=Engine.prefs(this).getString("audio_stream","");
        worker=new Thread(()->monitor(source),"scanner-asr");
        worker.start();
        return START_NOT_STICKY;
    }
    private void monitor(String source){
        String end="Model unavailable • check network and storage";
        try {
            if(!NetMode.bulk(this)){end="Internet unavailable or restricted";return;}
            File dir=ScannerModel.install(getNoBackupFilesDir());
            try(Model model=new Model(dir.getAbsolutePath())){
                end="Stream unavailable • check direct MP3 URL";
                for(int attempt=0;attempt<4&&worker==Thread.currentThread();attempt++){
                    if(attempt>0){
                        status("Audio interrupted • retry "+attempt+"/3");
                        Thread.sleep(5000L*attempt);
                    }
                    if(!NetMode.bulk(this)){end="Network restricted • stopped";return;}
                    status("Connecting to MP3 stream");
                    try{listen(source,model);}catch(Exception failure){
                        if(Thread.currentThread().isInterrupted())return;
                    }
                }
            }
        }catch(LinkageError e){end="Speech engine unavailable on this device";}
        catch(Exception e){/* End state describes failed stage. */}
        finally{
            if(worker==Thread.currentThread()){
                state=end;
                stopSelf();
            }
        }
    }
    private void listen(String source,Model model)throws Exception{
        URL url=new URL(source);
        if(!"https".equals(url.getProtocol())||url.getUserInfo()!=null)throw new IOException();
        HttpsURLConnection conn=(HttpsURLConnection)url.openConnection();
        conn.setConnectTimeout(12000);
        conn.setReadTimeout(18000);
        conn.setRequestProperty("Icy-MetaData","0");
        conn.setRequestProperty("Accept","audio/mpeg");
        conn.setUseCaches(false);
        try(InputStream in=conn.getInputStream();Recognizer recognizer=new Recognizer(model,16000f)){
            Bitstream bits=new Bitstream(in);
            Decoder decoder=new Decoder();
            ScannerAudio audio=new ScannerAudio();
            short[] mono=new short[4608];
            int frames=0;
            while(worker==Thread.currentThread()){
                Header header=bits.readFrame();
                if(header==null)break;
                SampleBuffer decoded=(SampleBuffer)decoder.decodeFrame(header,bits);
                bits.closeFrame();
                int n=audio.convert(decoded.getBuffer(),decoded.getBufferLength(),decoded.getChannelCount(),decoded.getSampleFrequency(),mono);
                if(frames++==0)status("Transcribing • unverified radio");
                if(frames%200==0&&!NetMode.bulk(this))break;
                if(recognizer.acceptWaveForm(mono,n)){
                    String text=new JSONObject(recognizer.getResult()).optString("text").trim();
                    if(!text.isEmpty()&&worker==Thread.currentThread()){
                        transcript=text;
                        report(ScannerAudio.classify(text));
                    }
                }
            }
        }finally{conn.disconnect();}
    }
    private void report(String type){
        long now=SystemClock.elapsedRealtime();
        if(type.isEmpty()||now-last.getOrDefault(type,-120000L)<120000L)return;
        last.put(type,now);
        nm.notify(type,ID+1,new Notification.Builder(this,REPORT)
            .setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("Unverified radio mention • "+type)
            .setContentText("Automated transcript • location and timing unknown")
            .setTimeoutAfter(120000L).setVisibility(Notification.VISIBILITY_PRIVATE).build());
    }
    @Override public void onTimeout(int id,int type){stopSelf();}
    @Override public void onDestroy(){
        Thread t=worker;
        worker=null;
        if(t!=null&&t.isAlive()){t.interrupt();if(!state.startsWith("Stream unavailable")&&!state.startsWith("Model unavailable"))state="Stopped";}
        transcript="";
        stopForeground(STOP_FOREGROUND_REMOVE);
        super.onDestroy();
    }
}
