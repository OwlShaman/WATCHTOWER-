package org.watchtower.alert;

import android.app.Activity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.webkit.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import org.json.*;
import android.graphics.*;
import android.util.Base64;

/** A single packaged origin. No navigation to imported files, remote pages or user-provided HTML. */
public final class ReserveActivity extends GateActivity {
    static final String BASE="https://kit.watchtower.invalid/";
    static final int OPEN=401, SAVE=402, ADVANCED_IMPORT=403;
    WebView browser;
    boolean ready;
    ValueCallback<Uri[]> chooser;
    String backup;
    androidx.activity.result.ActivityResultLauncher<com.journeyapps.barcodescanner.ScanOptions> scanner;
    private final java.util.concurrent.ExecutorService inference=java.util.concurrent.Executors.newSingleThreadExecutor();
    private static final java.util.concurrent.atomic.AtomicBoolean busy=new java.util.concurrent.atomic.AtomicBoolean();
    private final androidx.activity.result.ActivityResultLauncher<Void> camera=registerForActivityResult(
        new androidx.activity.result.contract.ActivityResultContracts.TakePicturePreview(),b->{
            if(b==null||!ready)return;
            ByteArrayOutputStream out=new ByteArrayOutputStream();
            b.compress(Bitmap.CompressFormat.JPEG,90,out);
            browser.evaluateJavascript("cameraPreview('data:image/jpeg;base64,"+Base64.encodeToString(out.toByteArray(),Base64.NO_WRAP)+"')",null);
            b.recycle();
        });
    private void captureSite(){
        try{camera.launch(null);}catch(Exception e){notice("Camera unavailable. Choose a saved photo instead.");}
    }
    private final androidx.activity.result.ActivityResultLauncher<String> permit=registerForActivityResult(
        new androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),ok->{
            if(ok)captureSite();else notice("Camera permission off. Choose a saved photo instead.");
        });
    private void infer(boolean photo,String value)throws Exception{
        if(value.length()>550000){notice("Input too large.");return;}
        JSONObject request=new JSONObject(value);
        int n=request.getInt("ticket");
        String call=(photo?"imageResult(":"relatedResult(")+n+",";
        // Advanced is the only learned model in this build. Never acquire the\n        // inference worker or load ONNX for legacy classifier requests.\n        if(advancedEnabled()){browser.evaluateJavascript(call+"null)",null);return;}\n        if(!busy.compareAndSet(false,true)){browser.evaluateJavascript(call+"null)",null);notice("Model busy. Try again.");return;}
        inference.execute(()->{
            JSONObject answer=null;
            try{
                if(request.has("data")){
                    byte[] bytes=Base64.decode(request.getString("data"),Base64.NO_WRAP);
                    BitmapFactory.Options opts=new BitmapFactory.Options();opts.inJustDecodeBounds=true;
                    BitmapFactory.decodeByteArray(bytes,0,bytes.length,opts);
                    if(opts.outWidth!=224||opts.outHeight!=224)throw new IllegalArgumentException();
                    Bitmap b=BitmapFactory.decodeByteArray(bytes,0,bytes.length);
                    try{answer=StrixModels.infer(getApplicationContext(),request.optString("q"),request.getJSONArray("docs"),b);}finally{if(b!=null)b.recycle();}
                }else answer=StrixModels.infer(getApplicationContext(),request.getString("q"),request.getJSONArray("docs"),null);
            }catch(Exception|LinkageError e){/* keep local manual and rule-based answers usable */}
            finally{busy.set(false);}
            String js=call+(answer==null?"null":answer.toString())+")";
            runOnUiThread(()->{if(!isDestroyed()&&!isFinishing()&&ready)browser.evaluateJavascript(js,null);});
        });
    }
    // The runtime class exists only in the opt-in debug build.
    private boolean advancedEnabled(){
        try{
            Class.forName("org.watchtower.alert.StrixAdvancedRuntime",false,getClassLoader());
            return WatchtowerApp.development(this);
        }catch(ClassNotFoundException|LinkageError e){return false;}
    }
    // Presence is not proof of working inference. Actual SHA-256 verification
    // still runs inside the native adapter before it loads the model.
    private boolean advancedModelPresent(){
        if(!advancedEnabled())return false;
        try{
            java.nio.file.Path file=getFilesDir().toPath().resolve("strix-advanced").resolve(ADVANCED_FILE);
            return java.nio.file.Files.isRegularFile(file,java.nio.file.LinkOption.NOFOLLOW_LINKS)
                &&java.nio.file.Files.size(file)==ADVANCED_SIZE;
        }catch(IOException|RuntimeException e){return false;}
    }
    private void advancedStatus(){
        if(ready&&advancedEnabled()&&!isDestroyed()&&!isFinishing())
            browser.evaluateJavascript("enableAdvancedPilot("+advancedModelPresent()+")",null);
    }
    private void advancedReply(int ticket,int photoTicket,String message,boolean ok){
        String js="advancedResult("+ticket+","+photoTicket+","+ok+","+JSONObject.quote(message)+")";
        runOnUiThread(()->{if(!isDestroyed()&&!isFinishing()&&ready)browser.evaluateJavascript(js,null);});
    }
    private void advancedAsk(String value)throws Exception{
        if(!advancedEnabled()||value.length()>1500000)return;
        JSONObject request=new JSONObject(value);
        int ticket=request.getInt("ticket"), photoTicket=request.getInt("photoTicket");
        String question=request.getString("q");
        if(question.length()>8000||question.trim().isEmpty()){
            advancedReply(ticket,photoTicket,"Question exceeds the pilot context limit.",false);return;
        }
        if(!busy.compareAndSet(false,true)){
            advancedReply(ticket,photoTicket,"Model is busy. Try again after the current operation.",false);return;
        }
        inference.execute(()->{
            try{
                byte[] jpeg=request.has("data")?Base64.decode(request.getString("data"),Base64.NO_WRAP):null;
                if(jpeg!=null){
                    if(jpeg.length>1000000)throw new IllegalArgumentException();
                    BitmapFactory.Options opts=new BitmapFactory.Options();opts.inJustDecodeBounds=true;
                    BitmapFactory.decodeByteArray(jpeg,0,jpeg.length,opts);
                    if(opts.outWidth<1||opts.outHeight<1||opts.outWidth>768||opts.outHeight>768||!"image/jpeg".equals(opts.outMimeType))
                        throw new IllegalArgumentException();
                }
                Class<?> runtime=Class.forName("org.watchtower.alert.StrixAdvancedRuntime");
                String answer=(String)runtime.getMethod("answer",Context.class,String.class,byte[].class)
                        .invoke(null,getApplicationContext(),question,jpeg);
                advancedReply(ticket,photoTicket,answer,true);
            }catch(Exception|LinkageError|OutOfMemoryError e){
                Throwable cause=e instanceof java.lang.reflect.InvocationTargetException && e.getCause()!=null?e.getCause():e;
                String detail;
                if(cause.getClass().getName().equals("org.watchtower.alert.StrixAdvancedRuntime$PilotFailure")&&cause.getMessage()!=null)
                    detail=cause.getMessage();
                else detail="Advanced request failed before a response ("+cause.getClass().getSimpleName()+").";
                advancedReply(ticket,photoTicket,detail+"\n\nStandard offline guidance remains available. Do not redownload the model just because inference failed.",false);
            }finally{busy.set(false);}
        });
    }
    private void advancedImportReport(String title,String message){
        runOnUiThread(()->{
            if(!isDestroyed()&&!isFinishing()){
                advancedStatus();
                new android.app.AlertDialog.Builder(this).setTitle(title).setMessage(message)
                    .setPositiveButton("OK",null).show();
            }
        });
    }
    private static final String ADVANCED_FILE="gemma-4-E4B-it.litertlm";
    private static final long ADVANCED_SIZE=3654467584L;
    private static final String ADVANCED_SHA="f335f2bfd1b758dc6476db16c0f41854bd6237e2658d604cbe566bcefd00a7bc";
    private static final String ADVANCED_URL="https://huggingface.co/litert-community/gemma-4-E4B-it-litert-lm/resolve/6a0bf3fab41647c7c22732fcef5755942d1ebc88/gemma-4-E4B-it.litertlm";
    private java.nio.file.Path advancedDirectory() throws IOException {
        java.nio.file.Path root=getFilesDir().toPath().resolve("strix-advanced");
        java.nio.file.Files.createDirectories(root);
        if(!java.nio.file.Files.isDirectory(root,java.nio.file.LinkOption.NOFOLLOW_LINKS))
            throw new IOException("Unsafe model directory");
        return root;
    }
    private java.net.HttpURLConnection openAdvancedDownload(long offset) throws IOException {
        java.net.URL url=new java.net.URL(ADVANCED_URL);
        for(int redirects=0;redirects<10;redirects++){
            if(!"https".equalsIgnoreCase(url.getProtocol()))throw new IOException("Insecure download redirect refused");
            java.net.HttpURLConnection conn=(java.net.HttpURLConnection)url.openConnection();
            conn.setInstanceFollowRedirects(false);
            conn.setConnectTimeout(30000);
            conn.setReadTimeout(30000);
            conn.setRequestProperty("Accept-Encoding","identity");
            if(offset>0)conn.setRequestProperty("Range","bytes="+offset+"-");
            try{
                int status=conn.getResponseCode();
                if(status==200||status==206){
                    StrixDownloadRange.validate(offset,ADVANCED_SIZE,status,conn.getHeaderField("Content-Range"),conn.getContentLengthLong(),conn.getHeaderField("Content-Encoding"));
                    return conn;
                }
                if(status==301||status==302||status==303||status==307||status==308){
                    String location=conn.getHeaderField("Location");
                    if(location==null)throw new IOException("Missing redirect destination");
                    url=new java.net.URL(url,location);
                }else throw new IOException("Model server returned HTTP "+status);
            }catch(IOException|RuntimeException e){conn.disconnect();throw e;}
            conn.disconnect();
        }
        throw new IOException("Too many download redirects");
    }
    private void downloadAdvanced(){
        if(!advancedEnabled())return;
        if(!busy.compareAndSet(false,true)){notice("Model is busy. Try again.");return;}
        final java.util.concurrent.atomic.AtomicBoolean cancelled=new java.util.concurrent.atomic.AtomicBoolean();
        final android.app.ProgressDialog progress=new android.app.ProgressDialog(this);
        progress.setTitle("Download STRIX Advanced");
        progress.setMessage("Checking saved download progress…");
        progress.setProgressStyle(android.app.ProgressDialog.STYLE_HORIZONTAL);
        progress.setMax(100);
        progress.setCancelable(false);
        progress.setButton(android.content.DialogInterface.BUTTON_NEGATIVE,"Pause",(d,w)->cancelled.set(true));
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        progress.show();
        progress.getButton(android.content.DialogInterface.BUTTON_NEGATIVE).setOnClickListener(v->{
            cancelled.set(true);v.setEnabled(false);progress.setMessage("Pausing and saving progress…");
        });
        inference.execute(()->{
            java.nio.file.Path partial=null;
            java.net.HttpURLConnection conn=null;
            String title="Advanced download paused",message="Unknown failure";
            boolean discardPartial=false;
            try{
                java.nio.file.Path root=advancedDirectory();
                java.nio.file.Path target=root.resolve(ADVANCED_FILE);
                partial=root.resolve(ADVANCED_FILE+".partial");
                if(java.nio.file.Files.exists(partial,java.nio.file.LinkOption.NOFOLLOW_LINKS)
                    && !java.nio.file.Files.isRegularFile(partial,java.nio.file.LinkOption.NOFOLLOW_LINKS))
                    throw new IOException("Unsafe partial model file");
                if(java.nio.file.Files.exists(target,java.nio.file.LinkOption.NOFOLLOW_LINKS)){
                    StrixPackage.verifyAssets(root,java.util.Collections.singletonList(new StrixPackage.Asset(ADVANCED_FILE,ADVANCED_SIZE,ADVANCED_SHA)));
                    discardPartial=true;
                    title="Advanced already installed";message="The local model passed verification. Use Advanced preview.";
                }else{
                    long count=java.nio.file.Files.exists(partial)?java.nio.file.Files.size(partial):0;
                    if(count>ADVANCED_SIZE){discardPartial=true;throw new IOException("Invalid oversized partial file");}
                    long free=new android.os.StatFs(root.toString()).getAvailableBytes();
                    if(free<ADVANCED_SIZE-count+268435456L)throw new IOException("Not enough free storage for the remaining model. Available: "+free+" bytes.");
                    if(cancelled.get()||Thread.currentThread().isInterrupted())throw new InterruptedIOException("Paused");
                    final int initial=(int)(100L*count/ADVANCED_SIZE);
                    runOnUiThread(()->{if(!isDestroyed()&&!isFinishing()&&progress.isShowing()){
                        progress.setProgress(initial);progress.setMessage(initial>0?"Resuming saved model download…":"Downloading directly to WATCHTOWER…");
                    }});
                    if(count<ADVANCED_SIZE){
                        conn=openAdvancedDownload(count);
                        int previous=initial;
                        try(InputStream in=conn.getInputStream();
                            FileOutputStream out=new FileOutputStream(partial.toFile(),true)){
                            byte[] buf=new byte[1024*1024];
                            for(int n;(n=in.read(buf))!=-1;){
                                if(cancelled.get()||Thread.currentThread().isInterrupted())throw new InterruptedIOException("Paused");
                                if(n>ADVANCED_SIZE-count){discardPartial=true;throw new IOException("Server returned too many bytes");}
                                out.write(buf,0,n);count+=n;
                                // Persist checkpoints periodically so process death retains completed bytes.
                                if(count/(16L*1024*1024)!=(count-n)/(16L*1024*1024))out.getFD().sync();
                                final int percent=(int)(100L*count/ADVANCED_SIZE);
                                if(percent!=previous){
                                    previous=percent;
                                    runOnUiThread(()->{if(!isDestroyed()&&!isFinishing()&&progress.isShowing()&&!cancelled.get()){progress.setMessage("Downloading directly to WATCHTOWER…");progress.setProgress(percent);}});
                                }
                            }
                        }
                    }
                    if(cancelled.get()||Thread.currentThread().isInterrupted())throw new InterruptedIOException("Paused");
                    if(count!=ADVANCED_SIZE)throw new IOException("Incomplete model: "+count+" of "+ADVANCED_SIZE+" bytes.");
                    runOnUiThread(()->{if(!isDestroyed()&&!isFinishing()&&progress.isShowing())progress.setMessage("Verifying complete model…");});
                    java.security.MessageDigest hash=java.security.MessageDigest.getInstance("SHA-256");
                    try(InputStream in=java.nio.file.Files.newInputStream(partial,java.nio.file.LinkOption.NOFOLLOW_LINKS)){
                        byte[] buf=new byte[1024*1024];
                        for(int n;(n=in.read(buf))!=-1;){
                            if(cancelled.get()||Thread.currentThread().isInterrupted())throw new InterruptedIOException("Paused");
                            hash.update(buf,0,n);
                        }
                    }
                    if(!ADVANCED_SHA.equals(StrixPackage.hex(hash.digest()))){discardPartial=true;throw new IOException("Model checksum mismatch; corrupt data discarded");}
                    // Flush the verified file before publishing it under its final name.
                    try(java.io.RandomAccessFile file=new java.io.RandomAccessFile(partial.toFile(),"rw")){file.getFD().sync();}
                    if(cancelled.get()||Thread.currentThread().isInterrupted())throw new InterruptedIOException("Cancelled");
                    if(java.nio.file.Files.exists(target,java.nio.file.LinkOption.NOFOLLOW_LINKS))throw new IOException("Model already exists; refusing to overwrite.");
                    android.system.Os.rename(partial.toString(),target.toString());
                    title="Advanced model installed";
                    message="The model passed size and checksum verification. One local copy is stored. Disconnect the network and try Advanced preview; inference remains experimental.";
                }
            }catch(Exception e){
                if(cancelled.get()||Thread.currentThread().isInterrupted()){
                    title="Download paused";message="Saved bytes are retained. Select Download Advanced to resume.";
                }else{
                    String detail=e.getMessage();
                    message=detail==null||detail.contains("https://")||detail.contains("/")?e.getClass().getSimpleName():detail;
                    message+=discardPartial?"\n\nInvalid model data will be removed.":"\n\nSaved progress is retained. Select Download Advanced to resume. Remove model discards saved bytes.";
                }
            }finally{
                if(conn!=null)conn.disconnect();
                if(discardPartial&&partial!=null)try{java.nio.file.Files.deleteIfExists(partial);}catch(IOException e){message+="\nCleanup failed. Use Remove model to reclaim storage.";}
                busy.set(false);
                final String resultTitle=title,resultMessage=message;
                runOnUiThread(()->{if(!isDestroyed()&&!isFinishing()){getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);progress.dismiss();advancedImportReport(resultTitle,resultMessage);}});
            }
        });
    }
    private void removeAdvanced(){
        if(!advancedEnabled())return;
        if(!busy.compareAndSet(false,true)){notice("Model is busy. Try again.");return;}
        inference.execute(()->{
            try{
                java.nio.file.Path root=advancedDirectory();
                java.nio.file.Files.deleteIfExists(root.resolve(ADVANCED_FILE));
                java.nio.file.Files.deleteIfExists(root.resolve(ADVANCED_FILE+".partial"));
                // Remove only recognized abandoned import staging files, never unrelated data.
                try(java.nio.file.DirectoryStream<java.nio.file.Path> dirs=java.nio.file.Files.newDirectoryStream(root,"import-*")){
                    for(java.nio.file.Path dir:dirs)if(java.nio.file.Files.isDirectory(dir,java.nio.file.LinkOption.NOFOLLOW_LINKS)){
                        java.nio.file.Files.deleteIfExists(dir.resolve(ADVANCED_FILE));
                        java.nio.file.Files.deleteIfExists(dir);
                    }
                }
                advancedImportReport("Advanced model removed","Model files removed. Existing offline guides and saved notes are unchanged.");
            }catch(Exception e){advancedImportReport("Removal incomplete","Some model files could not be removed. Try again.");}
            finally{busy.set(false);}
        });
    }
    private void importAdvanced(Uri uri){
        if(!advancedEnabled()||uri==null)return;
        if(!busy.compareAndSet(false,true)){notice("Model is busy. Try again.");return;}
        notice("Copying and verifying the 3.65 GB model. Keep WATCHTOWER open.");
        inference.execute(()->{
            java.nio.file.Path staged=null;
            String stage="Prepare private storage";
            try{
                java.nio.file.Path root=getFilesDir().toPath().resolve("strix-advanced");
                java.nio.file.Files.createDirectories(root);
                if(java.nio.file.Files.isSymbolicLink(root))throw new IOException("Unsafe directory");
                final long size=3654467584L;
                final String name="gemma-4-E4B-it.litertlm";
                final String sha="f335f2bfd1b758dc6476db16c0f41854bd6237e2658d604cbe566bcefd00a7bc";
                StrixPackage.Asset asset=new StrixPackage.Asset(name,size,sha);
                java.nio.file.Path target=root.resolve(name);
                if(java.nio.file.Files.exists(target)){
                    stage="Verify existing installed model";
                    StrixPackage.verifyAssets(root,java.util.Collections.singletonList(asset));
                    advancedImportReport("Advanced model installed","The existing model passed verification. Send a camping question and select Advanced preview.");return;
                }
                stage="Read selected file metadata";
                long reported=-1;
                try(android.database.Cursor cursor=getContentResolver().query(uri,
                        new String[]{android.provider.OpenableColumns.SIZE},null,null,null)){
                    if(cursor!=null&&cursor.moveToFirst()&&!cursor.isNull(0))reported=cursor.getLong(0);
                }catch(Exception ignored){/* Some providers do not supply file size. Verify streamed bytes instead. */}
                if(reported>=0&&reported!=size)throw new IOException("Selected file is "+reported+" bytes; expected "+size+" bytes. Check that the download completed and is the pinned model, not another revision.");
                stage="Check available storage";
                long free=new android.os.StatFs(root.toString()).getAvailableBytes();
                if(free<size+268435456L)throw new IOException("Available private storage: "+free+" bytes. Need at least "+(size+268435456L)+" additional free bytes after downloading the model.");
                stage="Copy selected model";
                staged=java.nio.file.Files.createTempDirectory(root,"import-");
                java.nio.file.Path partial=staged.resolve(name);
                long count=0,lastProgress=0;
                java.security.MessageDigest digest=java.security.MessageDigest.getInstance("SHA-256");
                try(InputStream in=getContentResolver().openInputStream(uri);
                    FileOutputStream out=new FileOutputStream(partial.toFile())){
                    if(in==null)throw new IOException("Android could not open the selected file");
                    byte[] buf=new byte[1024*1024];
                    for(int n;(n=in.read(buf))!=-1;){
                        if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("Import interrupted");
                        count+=n;if(count>size)throw new IOException("Selected file exceeds expected "+size+" bytes.");
                        out.write(buf,0,n);digest.update(buf,0,n);
                        if(count-lastProgress>=512L*1024*1024){
                            lastProgress=count;final int percent=(int)(100L*count/size);
                            runOnUiThread(()->{if(!isDestroyed()&&!isFinishing())notice("Importing Advanced: "+percent+"%");});
                        }
                    }
                    out.getFD().sync();
                }
                stage="Verify model size and checksum";
                if(count!=size)throw new IOException("Read "+count+" bytes; expected "+size+" bytes. Download may be incomplete.");
                if(!sha.equals(StrixPackage.hex(digest.digest())))throw new IOException("SHA-256 checksum mismatch. The selected file is not the pinned model or is damaged.");
                stage="Activate verified local file";
                // Both files are in the private app directory on the same filesystem.
                // Android's rename syscall is atomic; no copying or public path involved.
                if(java.nio.file.Files.exists(target,java.nio.file.LinkOption.NOFOLLOW_LINKS))throw new IOException("A model already exists; refusing to overwrite.");
                android.system.Os.rename(partial.toString(),target.toString());
                advancedImportReport("Advanced model installed","Model verified and saved locally. Send a camping question and select Advanced preview. Actual inference has not yet been tested.");
            }catch(Exception e){
                String detail=e.getMessage();
                // Avoid exposing provider paths or document identifiers.
                if(detail==null||detail.contains("content://")||detail.contains("/"))detail=e.getClass().getSimpleName();
                advancedImportReport("Advanced import failed",stage+"\n\n"+detail+"\n\nKeep the downloaded file. Report this message before downloading it again.");
            }finally{
                if(staged!=null)try{
                    java.nio.file.Files.deleteIfExists(staged.resolve("gemma-4-E4B-it.litertlm"));
                    java.nio.file.Files.deleteIfExists(staged);
                }catch(IOException ignored){}
                busy.set(false);
            }
        });
    }
    private void snapshot(){
        try{
            JSONObject out=new JSONObject().put("network",NetMode.label(this));
            if(checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==android.content.pm.PackageManager.PERMISSION_GRANTED){
                try{
                    var gps=getSystemService(android.location.LocationManager.class).getLastKnownLocation(android.location.LocationManager.GPS_PROVIDER);
                    if(gps!=null){
                        JSONObject fix=new JSONObject().put("age",(android.os.SystemClock.elapsedRealtimeNanos()-gps.getElapsedRealtimeNanos())/1e9)
                         .put("point",gps.getLatitude()+", "+gps.getLongitude()).put("error",gps.hasAccuracy()?gps.getAccuracy():-1);
                        if(gps.hasAltitude())fix.put("alt",gps.getAltitude());
                        out.put("gps",fix);
                    }
                }catch(Exception ignored){}
            }
            JSONObject weather=Engine.load(this,"weather"),now=weather.optJSONObject("current");
            if(now!=null&&Engine.point(this).equals(weather.optString("point")))
                out.put("weather",new JSONObject().put("checked",weather.optString("checked")).put("point",weather.optString("point"))
                  .put("temp",now.opt("temperature_2m")).put("wind",now.opt("wind_speed_10m")).put("direction",now.opt("wind_direction_10m")));
            browser.evaluateJavascript("displaySnapshot("+out+")",null);
        }catch(Exception e){notice("No usable local readings.");}
    }
    void showCode(String message){
        if(message.isEmpty()||message.getBytes(StandardCharsets.UTF_8).length>600){notice("Use 600 bytes or fewer for a QR message.");return;}
        try{
            com.google.zxing.common.BitMatrix bits=new com.google.zxing.qrcode.QRCodeWriter().encode(
                "WT-CHECKIN-1\n"+message,com.google.zxing.BarcodeFormat.QR_CODE,650,650,
                java.util.Collections.singletonMap(com.google.zxing.EncodeHintType.CHARACTER_SET,"UTF-8"));
            android.graphics.Bitmap bitmap=new com.journeyapps.barcodescanner.BarcodeEncoder().createBitmap(bits);
            ImageView image=new ImageView(this);image.setAdjustViewBounds(true);
            image.setImageBitmap(bitmap);image.setContentDescription("Plain text check-in QR code");
            new android.app.AlertDialog.Builder(this).setTitle("Show to the recipient")
                .setMessage("Anyone who scans this code can read the message.").setView(image)
                .setPositiveButton("Done",null).show();
        }catch(Exception e){notice("Unable to create the code.");}
    }
    void readMessage(String value){
        String prefix="WT-CHECKIN-1\n";
        if(value==null)return;
        if(!value.startsWith(prefix)||value.length()>640){notice("This is not a WATCHTOWER check-in.");return;}
        String text=value.substring(prefix.length()).trim();
        if(text.isEmpty())return;
        new android.app.AlertDialog.Builder(this).setTitle("Unverified check-in")
            .setMessage(text).setNegativeButton("Discard",null)
            .setPositiveButton("Save locally",(d,w)->browser.evaluateJavascript(
                "acceptMessage("+org.json.JSONObject.quote(text)+")",null)).show();
    }
    static final Set<String> FILES=new java.util.HashSet<>(java.util.Arrays.asList(
        "topics.js","incident.js","household.js","fieldbook.js","sentinel.js","capacity.js","survey.js","reason.js","index.html","kit.css","region.js","manual.js","kit.js","garden.js","journal.js","library.js","routes.js","stores.js"));
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        scanner=registerForActivityResult(new com.journeyapps.barcodescanner.ScanContract(),r->readMessage(r.getContents()));
        browser=new WebView(this);
        browser.setBackgroundColor(0xff071117);
        // Inset the actual viewport. WebView padding alone does not move
        // fixed HTML headers or the bottom navigation outside system bars.
        FrameLayout frame=new FrameLayout(this);
        frame.setBackgroundColor(0xff071117);
        frame.addView(browser,FrameLayout.LayoutParams.MATCH_PARENT,FrameLayout.LayoutParams.MATCH_PARENT);
        ViewCompat.setOnApplyWindowInsetsListener(frame,(v,insets)->{
            androidx.core.graphics.Insets safe=insets.getInsets(WindowInsetsCompat.Type.systemBars()
                |WindowInsetsCompat.Type.displayCutout()|WindowInsetsCompat.Type.ime());
            v.setPadding(safe.left,safe.top,safe.right,safe.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
        WebSettings s=browser.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setAllowFileAccessFromFileURLs(false);
        s.setAllowUniversalAccessFromFileURLs(false);
        s.setGeolocationEnabled(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setCacheMode(WebSettings.LOAD_NO_CACHE);
        browser.setWebViewClient(new WebViewClient(){
            @Override public WebResourceResponse shouldInterceptRequest(WebView w,WebResourceRequest r){
                String url=r.getUrl().toString();
                if(url.startsWith(BASE)){
                    String file=url.substring(BASE.length());
                    if(FILES.contains(file)){
                        String mime=file.endsWith(".js")?"application/javascript":file.endsWith(".css")?"text/css":"text/html";
                        try{return new WebResourceResponse(mime,"UTF-8",getAssets().open("reserve/"+file));}
                        catch(IOException ignored){}
                    }
                }
                return new WebResourceResponse("text/plain","UTF-8",404,"Missing",null,new ByteArrayInputStream(new byte[0]));
            }
            @Override public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){
                Uri u=r.getUrl();
                // Permit reloading only the packaged entry point. Other local
                // paths, query strings and subframes stay blocked.
                if(r.isForMainFrame() && "GET".equals(r.getMethod()) && (BASE+"index.html").equals(u.toString()))return false;
                if(r.hasGesture()&&r.isForMainFrame()&&"https".equals(u.getScheme())&&!"kit.watchtower.invalid".equals(u.getHost())){
                    try{startActivity(new Intent(Intent.ACTION_VIEW,u).addCategory(Intent.CATEGORY_BROWSABLE));}
                    catch(Exception e){notice("No browser available.");}
                }
                return true;
            }
            @Override public void onPageFinished(WebView w,String url){ready=(BASE+"index.html").equals(url);
                if(ready&&advancedEnabled())advancedStatus();
                if(ready && getIntent().getBooleanExtra("strix",false)){
                    getIntent().removeExtra("strix");
                    w.evaluateJavascript("go('ask')",null);
                }}
        });
        browser.setWebChromeClient(new WebChromeClient(){
            @Override public boolean onShowFileChooser(WebView w,ValueCallback<Uri[]> callback,FileChooserParams params){
                if(chooser!=null)chooser.onReceiveValue(null);
                chooser=callback;
                try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*").putExtra(Intent.EXTRA_LOCAL_ONLY,true),OPEN);}
                catch(Exception e){chooser=null;callback.onReceiveValue(null);notice("File picker unavailable.");}
                return true;
            }
            @Override public boolean onJsPrompt(WebView w,String url,String message,String value,JsPromptResult result){
                if(!(BASE+"index.html").equals(url)||!message.startsWith("kit:"))return false;
                result.confirm("");
                if(value==null)return true;
                try{
                    if(message.equals("kit:related")||message.equals("kit:classify"))infer(message.equals("kit:classify"),value);
                    else if(message.equals("kit:advanced"))advancedAsk(value);
                    else if(message.equals("kit:save")&&value.length()<=5500000){
                        backup=value;
                        startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                            .setType("application/json").putExtra(Intent.EXTRA_TITLE,"WATCHTOWER-"+java.time.LocalDate.now()+".json"),SAVE);
                    }else if(message.equals("kit:qr"))showCode(value);
                    else if(message.equals("kit:open"))open(value);
                    else if(message.equals("kit:copy")&&value.length()<12000){
                        getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Field kit",value));
                    }else if(message.equals("kit:share")&&value.length()<12000){
                        Intent send=new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,value);
                        startActivity(Intent.createChooser(send,"Share check-in"));
                    }
                }catch(Exception e){backup=null;notice("Unable to open this tool.");}
                return true;
            }
            @Override public boolean onConsoleMessage(ConsoleMessage m){
                if(m.messageLevel()==ConsoleMessage.MessageLevel.ERROR&&WatchtowerApp.development(ReserveActivity.this))
                    android.util.Log.w("PreviewFeeds","Reserve script error at "+m.sourceId()+" line "+m.lineNumber());
                return true;
            }
        });
        setContentView(frame);
        ViewCompat.requestApplyInsets(frame);
        browser.loadUrl(BASE+"index.html");
    }
    void notice(String text){Toast.makeText(this,text,Toast.LENGTH_LONG).show();}
    void open(String key){
        switch(key){
            case "advancedDownload":
                if(advancedEnabled())new android.app.AlertDialog.Builder(this)
                    .setTitle("Download STRIX Advanced")
                    .setMessage("Download 3.65 GB directly into private app storage. Wi-Fi recommended. The screen stays awake while this dialog is open. Pause or reopen STRIX to resume saved progress; Remove model discards it. No second copy is required.")
                    .setNegativeButton("Cancel",null).setPositiveButton("Download",(d,w)->downloadAdvanced()).show();
                break;
            case "advancedRemove":
                if(advancedEnabled())new android.app.AlertDialog.Builder(this)
                    .setTitle("Remove Advanced model?")
                    .setMessage("This removes the downloaded AI model and incomplete model files, not your saved notes or offline guides.")
                    .setNegativeButton("Cancel",null).setPositiveButton("Remove",(d,w)->removeAdvanced()).show();
                break;
            case "advancedImport":
                if(advancedEnabled())new android.app.AlertDialog.Builder(this)
                    .setTitle("Import STRIX Advanced (experimental)")
                    .setMessage("Select the exact 3.65 GB Gemma 4 E4B model already saved on this device. The app verifies it before use. This preview does not replace emergency guidance.")
                    .setNegativeButton("Cancel",null)
                    .setPositiveButton("Choose file",(d,w)->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
                        .addCategory(Intent.CATEGORY_OPENABLE).setType("*/*").putExtra(Intent.EXTRA_LOCAL_ONLY,true),ADVANCED_IMPORT)).show();
                break;
            case "snapshot":snapshot();break;
            case "compass":startActivity(new Intent(this,CompassActivity.class));break;
            case "sitephoto":permit.launch(android.Manifest.permission.CAMERA);break;
            case "scan":scanner.launch(new com.journeyapps.barcodescanner.ScanOptions()
                .setDesiredBarcodeFormats("QR_CODE")
                .setPrompt("Scan a WATCHTOWER check-in").setBeepEnabled(false)
                .setBarcodeImageEnabled(false).setOrientationLocked(false));break;
            case "exit":finish();break;
            case "sos":startActivity(new Intent(this,CommsActivity.class).putExtra("sos",true));break;
            case "radio":startActivity(new Intent(this,RadioActivity.class));break;
            case "field":startActivity(new Intent(this,FieldActivity.class));break;
            case "manual":startActivity(new Intent(this,ManualActivity.class));break;
        }
    }
    @Override protected void onActivityResult(int request,int status,Intent reply){
        super.onActivityResult(request,status,reply);
        Uri u=status==Activity.RESULT_OK&&reply!=null?reply.getData():null;
        if(u!=null&&!"content".equals(u.getScheme()))u=null;
        if(request==ADVANCED_IMPORT){importAdvanced(u);return;}
        if(request==OPEN&&chooser!=null){chooser.onReceiveValue(u==null?null:new Uri[]{u});chooser=null;}
        if(request==SAVE){
            String value=backup;backup=null;final Uri target=u;
            if(target==null||value==null)return;
            new Thread(()->{
                try(OutputStream o=getContentResolver().openOutputStream(target,"wt")){
                    if(o==null)throw new IOException();
                    o.write(value.getBytes(StandardCharsets.UTF_8));
                }catch(Exception e){runOnUiThread(()->notice("Unable to write backup."));return;}
                runOnUiThread(()->notice("Backup written."));
            }).start();
        }
    }
    @Override public void onBackPressed(){
        if(browser==null||!ready){finish();return;}
        browser.evaluateJavascript("back()",r->{if(!"true".equals(r))finish();});
    }
    @Override protected void onDestroy(){ready=false;inference.shutdownNow();if(chooser!=null)chooser.onReceiveValue(null);chooser=null;backup=null;if(browser!=null)browser.destroy();super.onDestroy();}
}

/** Strict HTTP resume validation: never append an ignored or mismatched Range response. */
final class StrixDownloadRange {
    static void validate(long offset,long total,int status,String range,long length,String encoding)throws IOException{
        if(offset<0||total<=0||offset>=total)throw new IOException("Invalid download offset");
        if(encoding!=null&&!encoding.equalsIgnoreCase("identity"))throw new IOException("Unexpected transfer encoding");
        if(offset>0){
            String expected="bytes "+offset+"-"+(total-1)+"/"+total;
            if(status!=206||!expected.equals(range))throw new IOException("Server did not honor the saved byte range; progress retained");
        }else if(status!=200&&(status!=206||!("bytes 0-"+(total-1)+"/"+total).equals(range))){
            throw new IOException("Unexpected model response range");
        }
        if(length>=0&&length!=total-offset)throw new IOException("Unexpected remaining download size");
    }
    private StrixDownloadRange(){}
}
