"""Prepare public map data for offline use. Never send a user's location to a map service."""
import base64,io,json,zipfile,urllib.request,urllib.parse,datetime,concurrent.futures,pathlib
out=pathlib.Path("app/src/main/assets/reserve")
out.mkdir(parents=True,exist_ok=True)
def read(url,limit=20000000):
    req=urllib.request.Request(url,headers={"User-Agent":"WATCHTOWER Offline Reference (Android build)"})
    with urllib.request.urlopen(req,timeout=36) as f:
        b=f.read(limit+1)
        if len(b)>limit:raise ValueError("size")
        return b
def roads():
    b=read('https://www2.census.gov/geo/tiger/TIGER2025/ROADS/tl_2025_41039_roads.zip')
    with zipfile.ZipFile(io.BytesIO(b)) as z:
        assert z.testzip() is None and any(s.endswith('.shp') for s in z.namelist())
    return base64.b64encode(b).decode()
def counties():
    for yr in [2025,2024,2023]:
        try:
            b=read(f"https://www2.census.gov/geo/docs/maps-data/data/gazetteer/{yr}_Gazetteer/{yr}_Gaz_counties_national.zip")
            z=zipfile.ZipFile(io.BytesIO(b))
            lines=z.read(z.namelist()[0]).decode("latin1").splitlines()[1:]
            data=[]
            for line in lines:
                f=line.strip().split('\t')
                if len(f)>=6 and len(f[1])==5 and f[1].isdigit():data.append([f[1],f[0]+" · "+f[3],float(f[-2]),float(f[-1])])
            if len(data)>3000:return sorted(data,key=lambda x:x[1])
        except Exception as e:print("Field kit gazetteer",yr,str(e)[:100])
    raise ValueError("No gazetteer")
def forests():
    for service in ["arcx/rest/services/EDW","fsgisx05/rest/services/wo_nfs_gtac"]:
        try:
            url="https://apps.fs.usda.gov/"+service+"/EDW_ForestSystemBoundaries_01/MapServer/0/query?"
            args=dict(where="1=1",outFields="FORESTNAME",f="json",returnGeometry="true",geometryPrecision=4,outSR=4326,maxAllowableOffset=0.003)
            info=json.loads(read(url+urllib.parse.urlencode(args)))
            if "error" in info:raise ValueError(info["error"])
            print("Field kit forest fields",info["features"][0]["attributes"])
            features=[]
            for i in info["features"]:
                if not i.get("geometry"):continue
                attrs={k.upper():v for k,v in i["attributes"].items()}
                name=next((v for k,v in attrs.items() if "FORESTNAME" in k),None)
                features.append([name or "National forest",i["geometry"]["rings"]])
            if len(features)>50:return features
        except Exception as e:print("Field kit forest service",str(e)[:140])
    raise ValueError("No forest data")
def services():
    # Filter a public regional snapshot locally. No queries based on user coordinates.
    import os
    # Fixed regional ODbL extract from the tested Reserve snapshot. Refresh deliberately.
    snapshot=pathlib.Path(__file__).with_name('eugene-services.json')
    if snapshot.exists() and os.environ.get('REFRESH_SERVICES')!='yes':
        return json.loads(snapshot.read_text())['services']
    import tempfile,subprocess,sys
    subprocess.run([sys.executable,"-m","pip","install","--quiet","--only-binary=:all:","osmium>=4.0,<5"],timeout=80,check=True)
    import osmium
    types="pharmacy clinic hospital doctors drinking_water fuel shelter fire_station library community_centre".split()
    pairs=[("amenity",t) for t in types]+[("shop",t) for t in ("supermarket","hardware","convenience")]
    with tempfile.TemporaryDirectory() as folder:
        file=pathlib.Path(folder)/"oregon.osm.pbf"
        subprocess.run(["curl","-fsSL","--max-time","430","--max-filesize","480000000","https://download.geofabrik.de/north-america/us/oregon-latest.osm.pbf","-o",str(file)],check=True,timeout=435)
        items=osmium.FileProcessor(str(file)).with_locations().with_filter(osmium.filter.TagFilter(*pairs))
        data=[]
        for p in items:
            if p.is_node():lat,lon=p.location.lat,p.location.lon
            elif p.is_way():
                pts=[(n.location.lat,n.location.lon) for n in p.nodes if n.location.valid()]
                if not pts:continue
                lat,lon=[sum(a)/len(a) for a in zip(*pts)]
            else:continue
            if not (43.935<lat<44.154 and -123.25<lon<-122.90):continue
            kind=next(v for k,v in pairs if p.tags.get(k)==v)
            data.append([kind,p.tags.get("name","")[:100],round(lat,6),round(lon,6),("node" if p.is_node() else "way")+str(p.id)])
        if not data:raise ValueError("No services found")
        return data
from national_maps import national_reference

def nationwide():
    return national_reference(read)

def bundle():
    data=dict(servicesDate='2026-12-13',date=str(datetime.date.today()),roads="",counties=[],forests=[],services=[],nationwide=None)
    with concurrent.futures.ThreadPoolExecutor(5) as pool:
        jobs={f.__name__:pool.submit(f) for f in (roads,forests,counties,services,nationwide)}
        for k,t in jobs.items():
            try:data[k]=t.result()
            except Exception as e:print("Field kit unavailable",k,str(e)[:130])
            print("Field kit",k,len(data[k]) if data[k] is not None else 0)
    blob=json.dumps(data,ensure_ascii=True,separators=(',',':')).replace("<",r"\u003c")
    (out/"region.js").write_text("window.REGION="+blob+";\n")
if __name__=="__main__":bundle()
