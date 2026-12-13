"""Bounded checks for the map providers and reproducible offline Android inputs."""
import concurrent.futures
import datetime
import io
import json
import math
import time
import urllib.parse

SMOKE="https://mapservices.weather.noaa.gov/raster/rest/services/air_quality/ndgd_smoke_sfc_1hr_avg_time/ImageServer"
FIRE="https://services3.arcgis.com/T4QMspbfLg3qTGWY/ArcGIS/rest/services/WFIGS_Interagency_Perimeters_Current/FeatureServer/0/query"
STATIONS="https://aviationweather.gov/api/data/metar"
WIND="https://api.open-meteo.com/v1/forecast"

def parameters():
    lat,lon=[],[]
    for j in range(7):
        for i in range(7):
            lon.append(f"{-129+i*2:.4f}")
            lat.append(f"{math.degrees(math.atan(math.sinh(math.radians(55-j*2)))):.4f}")
    return ",".join(lat),",".join(lon)

def check(fetch,stage):
    def get(key,url,args):
        name,raw=fetch((key,url+"?"+urllib.parse.urlencode(args,safe=",")))
        if not raw:raise ValueError("No response")
        return raw
    def wind():
        lat,lon=parameters()
        raw=get("wind",WIND,dict(latitude=lat,longitude=lon,hourly="wind_speed_10m,wind_direction_10m,wind_gusts_10m",forecast_hours=9,past_hours=1,wind_speed_unit="mph",timeformat="unixtime",timezone="GMT"))
        obj=json.loads(raw)
        print("Flow check wind",len(obj),obj[0]["hourly"]["time"][:3],obj[0]["hourly_units"])
        stage("wind",raw)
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
        args=dict(f="json",where="1=1",outFields="objectid,idp_validtime,idp_validendtime,idp_issueddate,idp_filedate,idp_fcst_hour",returnGeometry="false")
        raw=get("smoketimes",SMOKE+"/query",args)
        obj=json.loads(raw)
        if "error" in obj:raise ValueError(obj["error"])
        rows=[f["attributes"] for f in obj["features"]]
        now=time.time()*1000
        rows.sort(key=lambda r: abs(r["idp_validtime"]-now))
        print("Flow check smoke catalog",len(rows),rows[:2])
        stage("smoketimes",raw)
        q=20037508.342789244/180
        for fmt in ["tiff","png32"]:
            rule=json.dumps(dict(mosaicMethod="esriMosaicLockRaster",lockRasterIds=[rows[0]["objectid"]]),separators=(",",":"))
            args=dict(f="image",bbox=",".join("%.2f"%(v*q) for v in [-130,24,-66,88]),bboxSR=3857,imageSR=3857,size="384,384",format=fmt,mosaicRule=rule,adjustAspectRatio="false")
            if fmt=="tiff":args.update(pixelType="F32",compression="None")
            try:
                raw=get("smoke"+fmt,SMOKE+"/exportImage",args)
                from PIL import Image
                im=Image.open(io.BytesIO(raw))
                print("Flow check",fmt,im.size,im.mode,len(raw),str(getattr(im,"tag_v2",{}))[:430],im.getextrema(),im.getbbox())
                stage("smoke"+fmt,raw)
            except Exception as e:print("Flow check",fmt,"error",e,str(raw[:150]))
    def hms():
        dt=datetime.datetime.now(datetime.timezone.utc)-datetime.timedelta(days=1)
        url=dt.strftime("https://satepsanone.nesdis.noaa.gov/pub/FIRE/web/HMS/Smoke_Polygons/KML/%Y/%m/hms_smoke%Y%m%d.kml")
        _,raw=fetch(("plumes",url))
        if not raw:raise ValueError("No KML")
        import xml.etree.ElementTree as ET
        placemarks=ET.fromstring(raw).findall(".//{*}Placemark")
        print("Flow check HMS",len(placemarks),ET.tostring(placemarks[0])[:620])
        stage("plumes",raw)
    with concurrent.futures.ThreadPoolExecutor(max_workers=4) as pool:
        work={pool.submit(f):f.__name__ for f in (wind,stations,fires,smoke,hms)}
        for task in concurrent.futures.as_completed(work):
            try:task.result()
            except Exception as e:print("Flow check",work[task],"unavailable",str(e)[:300])
