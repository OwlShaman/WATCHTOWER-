"""Bounded checks for the map providers and reproducible offline Android inputs."""
import concurrent.futures
import datetime
import io
import json
import math
import time
import urllib.parse

SMOKE="https://geo.weather.gc.ca/geomet"
LAYER="RAQDPS.Sfc_PM2.5-WildfireSmokePlume"
FIRE="https://services3.arcgis.com/T4QMspbfLg3qTGWY/ArcGIS/rest/services/WFIGS_Interagency_Perimeters_Current/FeatureServer/0/query"
STATIONS="https://aviationweather.gov/api/data/metar"
WIND="https://api.open-meteo.com/v1/forecast"

def parameters(n):
    lat,lon=[],[]
    for j in range(n):
        for i in range(n):
            lon.append(f"{-129+i*12/(n-1):.4f}")
            lat.append(f"{math.degrees(math.atan(math.sinh(math.radians(55-j*12/(n-1))))):.4f}")
    assert len(lat)==len(lon)==n*n
    return ",".join(lat),",".join(lon)

def check(fetch,stage):
    def get(key,url,args):
        name,raw=fetch((key,url+"?"+urllib.parse.urlencode(args,safe=",")))
        if not raw:raise ValueError("No response")
        return raw
    def grid(n):
        lat,lon=parameters(n)
        raw=get("wind",WIND,dict(latitude=lat,longitude=lon,hourly="wind_speed_10m,wind_direction_10m,wind_gusts_10m",forecast_hours=9,past_hours=1,wind_speed_unit="mph",timeformat="unixtime",timezone="GMT"))
        obj=json.loads(raw)
        print("Flow check wind",len(obj),obj[0]["hourly"]["time"][:3],obj[0]["hourly_units"])
        stage("wind",raw)
    def wind():
        try:grid(7)
        except ValueError as exc:
            if "429" in str(exc):raise
            grid(3)
    def stations():
        raw=get("stations",STATIONS,dict(format="json",bbox="39,-129,50,-117"))
        obj=json.loads(raw)
        print("Flow check stations",len(obj),{k:obj[0].get(k) for k in ("icaoId","obsTime","lat","lon","wdir","wspd","wgst")})
        stage("stations",raw)
    def fires():
        args=dict(f="json",where="attr_IncidentTypeCategory='WF'",outFields="poly_IncidentName,poly_DateCurrent,poly_PolygonDateTime,poly_GISAcres",geometry="-125,24,-66,50",geometryType="esriGeometryEnvelope",inSR=4326,outSR=4326,returnGeometry="true",spatialRel="esriSpatialRelIntersects",maxAllowableOffset=0.002,geometryPrecision=5,resultRecordCount=100,orderByFields="poly_DateCurrent DESC")
        raw=get("perimeters",FIRE,args)
        obj=json.loads(raw)
        if "error" in obj:raise ValueError(obj["error"])
        print("Flow check fire polygons",len(obj["features"]),str(obj.get("exceededTransferLimit")),str([f["attributes"] for f in obj["features"][:1]])[:250])
        stage("perimeters",raw)
    def smoke():
        from PIL import Image
        import xml.etree.ElementTree as ET
        xml=get("smoketimes",SMOKE,dict(SERVICE="WMS",VERSION="1.3.0",REQUEST="GetCapabilities",LAYER=LAYER))
        doc=ET.fromstring(xml)
        for d in doc.findall(".//{*}Dimension"):
            print("Flow check smoke dimension",d.attrib,(d.text or "")[:150])
        stage("smoketimes",xml)
        q=20037508.342789244/180
        now=datetime.datetime.now(datetime.timezone.utc).replace(minute=0,second=0,microsecond=0)
        # Locate a region with actual provider coloration for playback. No synthetic weather.
        area=[-134,12,-62,84]
        initial=dict(SERVICE="WMS",VERSION="1.3.0",REQUEST="GetMap",LAYERS=LAYER,STYLES="",FORMAT="image/png",TRANSPARENT="TRUE",CRS="EPSG:3857",WIDTH=512,HEIGHT=512,BBOX=",".join("%.2f"%(v*q) for v in area),TIME=now.strftime("%Y-%m-%dT%H:00:00Z"))
        scan=get("overview",SMOKE,initial)
        im=Image.open(io.BytesIO(scan)).convert("RGBA")
        boxes=[0]*1024
        for y in range(512):
            for x in range(512):
                if im.getpixel((x,y))[3]>24:boxes[(y//16)*32+x//16]+=1
        if max(boxes)>0:
            i=boxes.index(max(boxes))
            lon=-134+72*((i%32+.5)/32)
            merc=84-72*((i//32+.5)/32)
            area=[lon-6,merc-6,lon+6,merc+6]
        print("Flow check regional smoke extent",area)
        stage("forecastArea",json.dumps(area).encode())
        def hour(i):
            t=(now+datetime.timedelta(hours=i)).strftime("%Y-%m-%dT%H:00:00Z")
            args=dict(SERVICE="WMS",VERSION="1.3.0",REQUEST="GetMap",LAYERS=LAYER,STYLES="",FORMAT="image/png",TRANSPARENT="TRUE",CRS="EPSG:3857",WIDTH=512,HEIGHT=512,BBOX=",".join("%.2f"%(v*q) for v in area),TIME=t)
            raw=get("smoke"+str(i),SMOKE,args)
            if raw[:4]!=b"\x89PNG":raise ValueError(raw[:330])
            im=Image.open(io.BytesIO(raw)).convert("RGBA")
            print("Flow check smoke",t,im.size,len(raw),im.getextrema(),im.getbbox())
            stage("smoke"+str(i),raw)
            stage("forecast"+str(i),t.encode())
        remaining=list(range(7))
        for attempt in range(2):
            retry=[]
            if attempt:time.sleep(2)
            for i in remaining:
                try:hour(i)
                except (ValueError, OSError) as exc:
                    print("Flow check frame",i,"unavailable",str(exc)[:90])
                    retry.append(i)
                time.sleep(.35)
            remaining=retry
            if not remaining:break
        print("Flow check forecast hours",7-len(remaining),"missing",remaining)
        try:
            key=SMOKE+"?SERVICE=WMS&VERSION=1.3.0&REQUEST=GetLegendGraphic&SLD_VERSION=1.1.0&LAYER="+LAYER+"&FORMAT=image%2Fpng"
            _,graphic=fetch(("smokelegend",key))
            print("Flow check legend",graphic[:12])
        except Exception as e:print("Flow check legend",e)
    def hms():
        dt=datetime.datetime.now(datetime.timezone.utc)-datetime.timedelta(days=1)
        url=dt.strftime("https://satepsanone.nesdis.noaa.gov/pub/FIRE/web/HMS/Smoke_Polygons/KML/%Y/%m/hms_smoke%Y%m%d.kml")
        _,raw=fetch(("plumes",url))
        if not raw:raise ValueError("No KML")
        import xml.etree.ElementTree as ET
        placemarks=ET.fromstring(raw).findall(".//{*}Placemark")
        print("Flow check HMS",len(placemarks))
        stage("plumes",raw)
    with concurrent.futures.ThreadPoolExecutor(max_workers=4) as pool:
        work={pool.submit(f):f.__name__ for f in (wind,stations,fires,smoke,hms)}
        for task in concurrent.futures.as_completed(work):
            try:task.result()
            except Exception as e:print("Flow check",work[task],"unavailable",str(e)[:300])
