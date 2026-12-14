"""Bounded public API checks; do not confuse a successful response with live event validation."""
import concurrent.futures, datetime, json, pathlib, re, time, urllib.error, urllib.parse, urllib.request
root = pathlib.Path(__file__).resolve().parents[1]
src = root / "app/src/main/java/org/watchtower/alert"
def get(url,limit=4_000_000):
    request=urllib.request.Request(url,headers={"User-Agent":"WATCHTOWER-CI/0.4.15 (public API smoke test)","Accept":"*/*"})
    with urllib.request.urlopen(request,timeout=35) as r:
        import gzip
        stream=gzip.GzipFile(fileobj=r) if r.headers.get("Content-Encoding")=="gzip" else r
        data=stream.read(limit+1)
        if len(data)>limit: raise ValueError("response limit")
        return data
def check_json(url,key):
    value=json.loads(get(url))
    assert key in value,key
def check_image(url):
    data=get(url)
    assert data.startswith(b"\x89PNG\r\n\x1a\n") or data.startswith(b"\xff\xd8\xff"),"expected raster image"

# Independent, dated reference sample. These are NOT injected into the provider data.
# Audit the public RSS snapshot, not Android delivery or population-wide incident recall.
NEWS_REFERENCE = [
    ("changi-data", "2026-12-10", 7, "Digital services",
     "https://www.caas.gov.sg/resources/media-and-publication/newsroom/statement-on-recent-cybersecurity-incident-in-aviation-sector/",
     (("changi",), ("data", "cybersecurity", "cyberattack", "breach", "hack"))),
    ("moscow-aviation", "2026-12-13", 7, "Transport",
     "https://www.petra.gov.jo/en/news/russia-imposes-temporary-restrictions-on-flights-at-3-moscow-airports",
     (("moscow",), ("airport", "airports", "flights"), ("restrictions", "restricted", "halted", "suspended", "closed", "closure"))),
    ("southeast-us-flood-risk", "2026-12-13", 2, "Hazards",
     "https://abcnews.com/US/rain-flash-floods-strong-winds-slamming-south-heading/story?id=138884232",
     (("florida", "southeast", "texas", "south", "gulf"), ("flood", "floods", "flooding"), ("storm", "rain", "threat", "risk"))),
    ("ituri-health-post", "2026-12-14", 2, "Health",
     "https://kffhealthnews.org/morning-breakout/first-edition-monday-dec-14-2026/",
     (("ituri", "congo"), ("ebola",), ("health post", "clinic", "medical", "hospital"), ("attack", "attacked", "fighting"))),
]
def audit_text(value, cap):
    value=re.sub(r"<[^>]{0,400}>", " ", value[:cap*4])
    return " ".join(value.split())[:cap]

def rss_candidates(root, publisher):
    # Independent XML extraction, deliberately not a claim of Android parser parity.
    from email.utils import parsedate_to_datetime
    import xml.etree.ElementTree as ET
    atom=root.tag=="{http://www.w3.org/2005/Atom}feed"
    def local(tag):
        return tag.rsplit("}",1)[-1]
    def field(entry, names):
        for name in names:
            for child in entry:
                if local(child.tag)==name:
                    value="".join(child.itertext()).strip()
                    if value: return value
        return ""
    def date(value):
        for parser in (parsedate_to_datetime, lambda s: datetime.datetime.fromisoformat(s.replace("Z","+00:00"))):
            try:
                d=parser(value)
                if d.tzinfo is not None: return d.astimezone(datetime.timezone.utc)
            except (ValueError, TypeError, OverflowError): pass
        return None
    entries=root.findall("{http://www.w3.org/2005/Atom}entry") if atom else root.findall("channel/item")
    result=[]
    for entry in entries[:500]:
        title=audit_text(field(entry,("title",)),501)
        summary=audit_text(field(entry,("description","summary","content")),420)
        stamp=field(entry,("pubDate","date","published"))
        updated=not stamp and atom
        when=date(stamp or (field(entry,("updated",)) if atom else ""))
        if atom:
            link=next((x.get("href","") for x in entry if local(x.tag)=="link" and x.get("rel","alternate")=="alternate"),"")
        else:
            link=entry.findtext("link",default="").strip()
        try:
            u=urllib.parse.urlsplit(link)
            safe=u.scheme=="https" and bool(u.hostname) and u.username is None and u.password is None
        except ValueError:
            safe=False
        result.append((publisher,title,summary,when,updated,safe))
    return result

def reference_match(groups, title, summary):
    value=" ".join(re.findall(r"[^\W_]+", (title+" "+summary).lower()))
    return all(any(" "+term+" " in " "+value+" " for term in group) for group in groups)

def classifier_results(rows):
    # Compile the actual production Java classifier, not a reimplemented regex list.
    import base64, subprocess, tempfile
    bridge=r"""
package org.watchtower.alert;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
public class NewsRecallProbe {
    public static void main(String[] args) throws Exception {
        BufferedReader r=new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        for(String line;(line=r.readLine())!=null;){
            String[] parts=line.split("\\t",-1);
            String title=new String(Base64.getDecoder().decode(parts[0]),StandardCharsets.UTF_8);
            String summary=new String(Base64.getDecoder().decode(parts[1]),StandardCharsets.UTF_8);
            SafetySignals s=SafetySignals.read(title,summary);
            if(s==null){System.out.println("-");continue;}
            String topic=SafetySignals.TOPICS[s.topic];
            System.out.println(topic+"\t"+s.rank+"\t"+String.join("|",SafetySignals.additional(title,summary,topic).keySet()));
        }
    }
}
"""
    with tempfile.TemporaryDirectory() as tmp:
        p=pathlib.Path(tmp)/"NewsRecallProbe.java"
        p.write_text(bridge,encoding="utf-8")
        subprocess.run(["javac","-encoding","UTF-8","-d",tmp,str(src/"SafetySignals.java"),str(p)],check=True,timeout=30)
        def enc(v): return base64.b64encode(v.encode("utf-8")).decode("ascii")
        payload="".join(enc(row[1])+"\t"+enc(row[2])+"\n" for row in rows)
        output=subprocess.run(["java","-cp",tmp,"org.watchtower.alert.NewsRecallProbe"],input=payload,text=True,capture_output=True,check=True,timeout=30).stdout.splitlines()
        assert len(output)==len(rows),"classifier output count"
        return output

def news_recall_audit(rows, responding, total):
    now=datetime.datetime.now(datetime.timezone.utc)
    # Fixed sample ages out, rather than silently treating expired events as misses.
    sample=[]
    for case in NEWS_REFERENCE:
        published=datetime.date.fromisoformat(case[1])
        age=(now.date()-published).days
        if 0<=age<case[2]: sample.append(case)
    assert reference_match((("changi",),("breach",)), "Changi data breach", "")
    assert not reference_match((("changi",),("breach",)), "Unrelated breach", "")
    if not sample:
        print("NEWS RECALL AUDIT: reference sample expired; supply new dated independent cases",flush=True)
        return
    candidates=[row for row in rows if any(reference_match(case[5],row[1],row[2]) for case in sample)]
    classified=classifier_results(candidates)
    found=accepted=0
    print(f"NEWS RECALL AUDIT: {responding}/{total} RSS responses, {len(sample)} independently sourced cases, {now.isoformat()}",flush=True)
    for key,day,window,expected,url,groups in sample:
        matches=[(row,classification) for row,classification in zip(candidates,classified) if reference_match(groups,row[1],row[2])]
        if matches: found+=1
        eligible=[]
        for row,classification in matches:
            publisher,title,summary,when,updated,safe=row
            if classification=="-" or when is None or not safe or not title or len(title)>500: continue
            if when.date()<datetime.date.fromisoformat(day)-datetime.timedelta(days=1): continue
            topic,rank,related=classification.split("\t")
            if expected not in [topic,*related.split("|")]: continue
            age=(now-when).total_seconds()
            maxage=7*86400 if topic in ("Transport","Digital services","Conflict","Utilities") else 2*86400
            if -600<=age<=maxage: eligible.append((publisher,round(max(0,age)/60),updated))
        if eligible: accepted+=1
        state="candidate passed classifier/window" if eligible else ("matched feed text, filtered or outside window" if matches else "not observed in responding RSS snapshot")
        print(f"  {key}: {state}; raw matches={len(matches)}, eligible={len(eligible)}; reference={url}",flush=True)
        for publisher,minutes,updated in eligible[:6]:
            print(f"    {publisher}: {'update' if updated else 'publication'} age at CI observation {minutes} min (not detection latency)",flush=True)
    print(f"NEWS RECALL AUDIT: raw candidate cases {found}/{len(sample)}; classifier/window candidate cases {accepted}/{len(sample)}",flush=True)
    print("NEWS RECALL AUDIT: heuristic match candidates require human event confirmation; excludes GDELT, Android fetch/cache/merge, background scheduling, UI and historical publisher snapshots; not an end-to-end recall or latency score.",flush=True)

def news_check():
    source=(src/"NewsIntel.java").read_text()
    match=re.search(r'static final String QUERY=(".*?");',source)
    assert match,"news query"
    q=json.loads(match.group(1))
    url="https://api.gdeltproject.org/api/v2/doc/doc?"+urllib.parse.urlencode({"query":q,"mode":"ArtList","format":"json","maxrecords":150,"timespan":"24h","sort":"DateDesc"})
    successes=0
    try:
        check_json(url,"articles")
        print("Global index available",flush=True)
        successes+=1
    except Exception as exc:
        print("GDELT unavailable; checking independent RSS fallback: "+str(exc),flush=True)
    import xml.etree.ElementTree as ET
    fallback=re.search(r'static final String\[\] RSS=\{(.*?)\};',source)
    assert fallback,"RSS configuration"
    feeds=json.loads("["+fallback.group(1)+"]")
    coverage={"digital":0,"regional":0}
    audit_rows=[]
    rss_responded=0
    for i,feed in enumerate(feeds):
        try:
            raw=get(feed,2_500_000)
            assert b"<!DOCTYPE" not in raw.upper() and b"<!ENTITY" not in raw.upper()
            root=ET.fromstring(raw)
            assert (root.tag=="rss" and root.find("channel") is not None) or root.tag=="{http://www.w3.org/2005/Atom}feed","expected RSS or Atom"
            print("RSS response: "+feed,flush=True)
            audit_rows.extend(rss_candidates(root,feed))
            rss_responded+=1
            successes+=1
            if i in (7,8,9): coverage["digital"]+=1
            if i in (2,3,10,11,12,13,14,15,16): coverage["regional"]+=1
        except Exception as exc:
            print("RSS unavailable: "+feed+" "+str(exc),flush=True)
    print(f"News provider availability {successes}/{len(feeds)+1}",flush=True)
    assert successes>0,"No functioning news provider"
    print("Dedicated lane availability: "+str(coverage),flush=True)
    assert coverage["digital"]>0,"No functioning dedicated cyber/technology source"
    assert coverage["regional"]>0,"No functioning regional news source"
    news_recall_audit(audit_rows,rss_responded,len(feeds))

def satellite():
    day=(datetime.datetime.now(datetime.timezone.utc).date()-datetime.timedelta(days=1)).isoformat()
    q={"SERVICE":"WMS","VERSION":"1.1.1","REQUEST":"GetMap","LAYERS":"MODIS_Terra_CorrectedReflectance_TrueColor","STYLES":"","SRS":"EPSG:3857","BBOX":"-13700000,5500000,-13600000,5600000","WIDTH":256,"HEIGHT":256,"FORMAT":"image/jpeg","TIME":day}
    check_image("https://gibs.earthdata.nasa.gov/wms/epsg3857/best/wms.cgi?"+urllib.parse.urlencode(q))
def radar():
    q={"bbox":"-13800000,5500000,-13600000,5700000","bboxSR":3857,"imageSR":3857,"size":"256,256","format":"png32","transparent":"true","f":"image"}
    check_image("https://mapservices.weather.noaa.gov/eventdriven/rest/services/radar/radar_base_reflectivity/MapServer/export?"+urllib.parse.urlencode(q))
def gdacs():
    import xml.etree.ElementTree as ET
    root=ET.fromstring(get("https://www.gdacs.org/xml/rss_24h.xml"))
    assert root.tag=="rss" and root.find("channel") is not None
checks={"NASA Atlas HD":lambda:check_image("https://gibs.earthdata.nasa.gov/wmts/epsg3857/best/BlueMarble_NextGeneration/default/GoogleMapsCompatible_Level8/6/25/56.jpeg"),"GDACS GeoRSS":gdacs,"World news":news_check,"NASA GIBS":satellite,"NOAA radar":radar,"USGS topo":lambda:check_image("https://basemap.nationalmap.gov/arcgis/rest/services/USGSTopo/MapServer/tile/12/1488/647"),"NWS alerts":lambda:check_json("https://api.weather.gov/alerts/active?point=44.0521,-123.0868","features")}
failed=[]
with concurrent.futures.ThreadPoolExecutor(max_workers=3) as pool:
    futures={pool.submit(fn):name for name,fn in checks.items()}
    for f in concurrent.futures.as_completed(futures):
        name=futures[f]
        try: f.result(); print(name+": response check passed",flush=True)
        except Exception as e: failed.append(name); print(name+": FAILED "+str(e),flush=True)
if failed: raise SystemExit("Provider verification failed: "+", ".join(failed))
