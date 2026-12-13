package org.watchtower.alert;

import android.util.Xml;
import java.time.*;
import java.time.format.DateTimeFormatter;
import org.json.*;
import org.xmlpull.v1.XmlPullParser;

/** Advisory publications are distinct from urgent local alerts and from editorial news. */
final class Bulletins {
    static final String WHO="WHO disease outbreaks", CPSC="US consumer recalls";
    static final String OUTBREAKS="https://www.who.int/api/emergencies/diseaseoutbreaknews?$orderby=PublicationDate%20desc&$top=15&$select=Title,PublicationDate,Summary,UrlName";
    static final String RECALLS="https://www.cpsc.gov/Newsroom/CPSC-RSS-Feed/Recalls-RSS";
    static JSONArray outbreaks()throws Exception{return readWho(NewsIntel.boundedGet(OUTBREAKS),Instant.now());}
    static JSONArray recalls()throws Exception{return readCpsc(NewsIntel.boundedGet(RECALLS),Instant.now());}

    static void add(JSONArray out,String source,String title,String detail,String link,Instant date,Instant now)throws Exception{
        if(title.isEmpty()||date.isAfter(now.plusSeconds(600))||!date.isAfter(now.minusSeconds(30L*86400)))return;
        String origin=source.equals(WHO)?"www.who.int":"www.cpsc.gov";
        if(!NewsIntel.validLink(link)||!origin.equalsIgnoreCase(new java.net.URI(link).getHost()))return;
        out.put(Engine.item(link,title,detail.isEmpty()?"See the issuing agency for details.":detail,date.plusSeconds(30L*86400).toString(),false)
          .put("source",source).put("advisory",true).put("observed",date.toString()).put("sourceUrl",link));
    }
    static JSONArray readWho(String raw,Instant now)throws Exception{
        JSONArray data=new JSONObject(raw).getJSONArray("value"),out=new JSONArray();
        for(int i=0;i<Math.min(20,data.length());i++){
            JSONObject x=data.getJSONObject(i);
            String slug=x.optString("UrlName");
            if(!slug.matches("[a-zA-Z0-9_-]+"))continue;
            Instant date;
            try{date=OffsetDateTime.parse(x.optString("PublicationDate")).toInstant();}catch(Exception e){continue;}
            add(out,WHO,NewsIntel.plain(x.optString("Title"),280),x.isNull("Summary")?"":NewsIntel.plain(x.optString("Summary"),550),
                "https://www.who.int/emergencies/disease-outbreak-news/item/"+slug,date,now);
        }
        return out;
    }
    static Instant recallTime(String raw){
        String value=raw.trim().replaceFirst("(?i) (?:EST)$"," -0500").replaceFirst("(?i) (?:EDT)$"," -0400");
        try{return ZonedDateTime.parse(value,DateTimeFormatter.RFC_1123_DATE_TIME).toInstant();}
        catch(Exception ignored){}
        try{return OffsetDateTime.parse(value).toInstant();}catch(Exception ignored){}
        try{return LocalDate.parse(value,DateTimeFormatter.ofPattern("MMMM d, uuuu",java.util.Locale.US)
             .withResolverStyle(java.time.format.ResolverStyle.STRICT)).atStartOfDay(ZoneId.of("America/New_York")).toInstant();}
        catch(Exception ignored){}
        for(String pattern:new String[]{"EEE, dd MMM yyyy HH:mm:ss z","EEE, d MMM yyyy HH:mm:ss Z","EEE, dd MMM yyyy HH:mm:ss XXX","uuuu-MM-dd HH:mm:ss","MM/dd/uuuu HH:mm:ss","MM/dd/uuuu h:mm:ss a"}){
            try{return ZonedDateTime.parse(value,DateTimeFormatter.ofPattern(pattern,java.util.Locale.US).withZone(ZoneId.of("America/New_York"))).toInstant();}catch(Exception ignored){}
        }
        return null;
    }
    static JSONArray readCpsc(String xml,Instant now)throws Exception{
        if(xml.toUpperCase(java.util.Locale.ROOT).matches("(?s).*<!(DOCTYPE|ENTITY).*"))throw new java.io.IOException("DTD");
        XmlPullParser p=Xml.newPullParser();
        p.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES,true);
        p.setInput(new java.io.StringReader(xml));
        JSONArray out=new JSONArray();
        int depth=-1,entries=0,parsed=0;boolean channel=false;String t="",d="",u="",when="";
        for(int e=p.getEventType();e!=XmlPullParser.END_DOCUMENT;e=p.next()){
            if(e==XmlPullParser.START_TAG){
                String tag=p.getName();
                if("channel".equals(tag))channel=true;
                if("item".equals(tag)){depth=p.getDepth();t=d=u=when="";}
                else if(depth>0&&depth+1==p.getDepth()){
                    if("title".equals(tag))t=NewsIntel.plain(p.nextText(),280);
                    if("description".equals(tag))d=NewsIntel.plain(p.nextText(),500);
                    if("link".equals(tag))u=p.nextText().trim();
                    if("pubDate".equals(tag)||"date".equals(tag))when=p.nextText().trim();
                    if("guid".equals(tag)&&u.isEmpty())u=p.nextText().trim();
                }
            }else if(e==XmlPullParser.END_TAG&&depth==p.getDepth()&&"item".equals(p.getName())){
                depth=-1;
                entries++;
                Instant date=recallTime(when);
                if(date==null)continue;
                if(u.startsWith("http://www.cpsc.gov/"))u="https://"+u.substring(7);
                if(u.startsWith("/")&&!u.startsWith("//"))u="https://www.cpsc.gov"+u;
                if(!u.startsWith("https://www.cpsc.gov/"))continue;
                parsed++;
                int count=out.length();
                add(out,CPSC,t,d,u,date,now);
                if(out.length()>count&&!when.contains(":"))out.getJSONObject(count).put("publicationDay",NewsIntel.plain(when,50));
                if(out.length()>=30)break;
            }
        }
        if(!channel||(entries>0&&parsed==0))throw new java.io.IOException("No recall channel");
        return out;
    }
}
