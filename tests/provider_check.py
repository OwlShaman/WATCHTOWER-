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
    for i,feed in enumerate(feeds):
        try:
            raw=get(feed,2_500_000)
            assert b"<!DOCTYPE" not in raw.upper() and b"<!ENTITY" not in raw.upper()
            root=ET.fromstring(raw)
            assert (root.tag=="rss" and root.find("channel") is not None) or root.tag=="{http://www.w3.org/2005/Atom}feed","expected RSS or Atom"
            print("RSS response: "+feed,flush=True)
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
