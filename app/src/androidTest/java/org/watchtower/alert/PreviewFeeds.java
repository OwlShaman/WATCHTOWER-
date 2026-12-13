package org.watchtower.alert;

import android.content.Context;
import org.json.*;
import java.io.*;
import java.time.Instant;
import java.util.*;

/** Exercise the production parsers with host-fetched public data in the offline emulator. */
final class PreviewFeeds {
    static String read(Context ctx,String name)throws Exception{
        File file=new File(ctx.getFilesDir(),name+".xml");
        if(!file.exists())return null;
        try(FileInputStream stream=new FileInputStream(file)){
            ByteArrayOutputStream out=new ByteArrayOutputStream();
            byte[] buffer=new byte[8192];
            for(int n;(n=stream.read(buffer))!=-1;)out.write(buffer,0,n);
            return out.toString("UTF-8");
        }finally{file.delete();}
    }
    static void load(Context ctx)throws Exception{
        Instant now=Instant.now();
        JSONObject state=new JSONObject().put("point",Engine.point(ctx));
        for(String key:new String[]{"EQ","NASA"}){
            String raw=read(ctx,key);
            if(raw==null)continue;
            boolean usgs=key.equals("EQ");
            try{
                JSONArray rows=usgs?Engine.quakeData(Engine.point(ctx),raw):Engine.nasaData(raw);
                state.put(MainActivity.SOURCES[usgs?1:2],new JSONObject().put("checked",now.toString()).put("items",rows));
                android.util.Log.i("PreviewFeeds",key+" "+rows.length());
            }catch(Exception ex){android.util.Log.w("PreviewFeeds","No "+key+" preview",ex);}
        }
        String gdacs=read(ctx,"gdacs");
        if(gdacs!=null){
            try{
                JSONArray rows=GdacsGeo.parse(gdacs);
                state.put(MainActivity.SOURCES[4],new JSONObject().put("checked",now.toString()).put("items",rows));
                android.util.Log.i("PreviewFeeds","GDACS "+rows.length());
            }catch(Exception ex){android.util.Log.w("PreviewFeeds","No GDACS preview",ex);}
        }
        for(String key:new String[]{"OUTBREAKS","RECALLS"}){
            String raw=read(ctx,key);
            if(raw==null)continue;
            boolean who=key.equals("OUTBREAKS");
            try{
                JSONArray rows=who?Bulletins.readWho(raw,now):Bulletins.readCpsc(raw,now);
                state.put(who?Bulletins.WHO:Bulletins.CPSC,new JSONObject().put("checked",now.toString()).put("items",rows));
                android.util.Log.i("PreviewFeeds",key+" "+rows.length());
            }catch(Exception e){android.util.Log.w("PreviewFeeds","No "+key+" preview",e);}
        }
        List<JSONArray> feeds=new ArrayList<>();
        JSONObject status=new JSONObject();
        for(int i=0;i<NewsIntel.RSS.length;i++){
            String raw=read(ctx,"rss"+i);
            if(raw==null)continue;
            String source=NewsIntel.RSS_NAMES[i];
            JSONArray matches;
            try{matches=NewsIntel.parseRss(raw,source,now);}
            catch(Exception ex){android.util.Log.w("PreviewFeeds","No "+source+" preview",ex);continue;}
            for(int n=0;n<matches.length();n++){
                JSONObject item=matches.getJSONObject(n);
                if(item.optBoolean("notify")||item.has("lat")||item.has("lon")||
                  !NewsIntel.validLink(item.getString("sourceUrl")))throw new AssertionError("Unsafe news item");
            }
            android.util.Log.i("PreviewFeeds",source+" "+matches.length());status.put(source,matches.length()+" matches");feeds.add(matches);
        }
        if(!feeds.isEmpty())Engine.save(ctx,NewsIntel.CACHE,new JSONObject()
                .put("checked",now.toString()).put("items",NewsIntel.merge(feeds))
                .put("providers",status).put("coverage",feeds.size()+" RSS snapshots"));
        Engine.save(ctx,"state",state);
    }
}
