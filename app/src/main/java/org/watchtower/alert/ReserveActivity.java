package org.watchtower.alert;

import android.app.Activity;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.webkit.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Set;

/** A single packaged origin. No navigation to imported files, remote pages or user-provided HTML. */
public final class ReserveActivity extends GateActivity {
    static final String BASE="https://kit.watchtower.invalid/";
    static final int OPEN=401, SAVE=402;
    WebView browser;
    boolean ready;
    ValueCallback<Uri[]> chooser;
    String backup;
    androidx.activity.result.ActivityResultLauncher<com.journeyapps.barcodescanner.ScanOptions> scanner;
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
        "reason.js","index.html","kit.css","region.js","manual.js","kit.js","garden.js","journal.js","library.js","routes.js","stores.js"));
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        scanner=registerForActivityResult(new com.journeyapps.barcodescanner.ScanContract(),r->readMessage(r.getContents()));
        browser=new WebView(this);
        browser.setBackgroundColor(0xff071117);
        browser.setOnApplyWindowInsetsListener((v,i)->{
            v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());
            return i;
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
                if(r.hasGesture()&&r.isForMainFrame()&&"https".equals(u.getScheme())&&!"kit.watchtower.invalid".equals(u.getHost())){
                    try{startActivity(new Intent(Intent.ACTION_VIEW,u).addCategory(Intent.CATEGORY_BROWSABLE));}
                    catch(Exception e){notice("No browser available.");}
                }
                return true;
            }
            @Override public void onPageFinished(WebView w,String url){ready=(BASE+"index.html").equals(url);
                if(ready && getIntent().getBooleanExtra("strix",false)){
                    getIntent().removeExtra("strix");
                    w.evaluateJavascript("go('ask')",null);
                }}
        });
        browser.setWebChromeClient(new WebChromeClient(){
            @Override public boolean onShowFileChooser(WebView w,ValueCallback<Uri[]> callback,FileChooserParams params){
                if(chooser!=null)chooser.onReceiveValue(null);
                chooser=callback;
                try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),OPEN);}
                catch(Exception e){chooser=null;callback.onReceiveValue(null);notice("File picker unavailable.");}
                return true;
            }
            @Override public boolean onJsPrompt(WebView w,String url,String message,String value,JsPromptResult result){
                if(!(BASE+"index.html").equals(url)||!message.startsWith("kit:"))return false;
                result.confirm("");
                if(value==null)return true;
                try{
                    if(message.equals("kit:save")&&value.length()<=5500000){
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
        setContentView(browser);
        browser.loadUrl(BASE+"index.html");
    }
    void notice(String text){Toast.makeText(this,text,Toast.LENGTH_LONG).show();}
    void open(String key){
        switch(key){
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
    @Override protected void onDestroy(){if(chooser!=null)chooser.onReceiveValue(null);chooser=null;backup=null;if(browser!=null)browser.destroy();super.onDestroy();}
}
