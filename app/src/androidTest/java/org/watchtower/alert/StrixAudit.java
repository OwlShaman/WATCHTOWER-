package org.watchtower.alert;

import android.content.Context;
import android.os.SystemClock;
import android.webkit.WebView;
import java.io.*;
import java.nio.charset.StandardCharsets;
import org.json.*;

// Text-only black box. No expectations, model overrides or response matching.
final class StrixAudit {
    static void run(ReleaseSmoke host) throws Exception {
        Context ctx=host.getTargetContext();
        host.check((ctx.getApplicationInfo().flags&android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE)!=0,"Requires debug test install");
        host.check(!new PasscodeStore(ctx).configured(),"Requires isolated test profile");
        ReserveActivity app=(ReserveActivity)host.launch(ReserveActivity.class);
        host.waitKit(app,"typeof sessionChange==='function' && !!document.querySelector('#query')");
        host.check("true".equals(host.script(app,"loadKept().length===0 && !currentQuery && !earlier.length")),"Never clear existing notes");
        String web=WebView.getCurrentWebViewPackage().versionName;
        try(BufferedReader reader=new BufferedReader(new InputStreamReader(ctx.openFileInput("audit.jsonl"),StandardCharsets.UTF_8));
            BufferedWriter writer=new BufferedWriter(new OutputStreamWriter(ctx.openFileOutput("answers.jsonl",Context.MODE_PRIVATE),StandardCharsets.UTF_8))){
            String line;
            while((line=reader.readLine())!=null){
                JSONObject input=new JSONObject(line);
                JSONArray turns=input.getJSONArray("turns");
                host.check(input.length()==2&&turns.length()>0,"Input must contain only id and turns");
                host.script(app,"sessionChange([]);go('ask')");
                for(int i=0;i<turns.length();i++){
                    String turn=turns.getString(i);
                    String q=JSONObject.quote(turn);
                    long start=SystemClock.elapsedRealtime();
                    String first=host.script(app,"(()=>{const box=document.querySelector('#query');box.value="+q+";box.dispatchEvent(new Event('input',{bubbles:true}));document.querySelector('[data-act=best]').click();return {echo:currentQuery,answer:document.querySelector('#guideResults').innerText,pending:!!pendingIntent}})()");
                    JSONObject row=new JSONObject(first);
                    row.put("id",input.getString("id")).put("turn",i).put("webview",web);
                    row.put("first_ms",SystemClock.elapsedRealtime()-start);
                    if(row.getBoolean("pending"))host.waitKit(app,"!pendingIntent");
                    JSONObject end=new JSONObject(host.script(app,"({settled:document.querySelector('#guideResults').innerText,history:earlier.length,toast:document.querySelector('#toast').innerText})"));
                    row.put("settled",end.getString("settled")).put("history",end.getInt("history")).put("toast",end.getString("toast"));
                    row.put("elapsed_ms",SystemClock.elapsedRealtime()-start);
                    writer.write(row.toString());
                    writer.newLine();
                    writer.flush();
                    host.check(row.getString("echo").equals(turn)&&end.getInt("history")==i,"Turn not submitted in order");
                }
            }
        }
        host.ui(app::finish);
    }
}
