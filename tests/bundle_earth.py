"""Build a static, georeferenced Mercator basemap and offline gazetteer."""
import concurrent.futures
import io
import json
import pathlib
import time
import urllib.request
from PIL import Image, ImageFilter

assets = pathlib.Path("app/src/main/assets")
assets.mkdir(parents=True,exist_ok=True)
def fetch(url,limit):
    for attempt in range(3):
        try:
            req=urllib.request.Request(url,headers={"User-Agent":"WATCHTOWER build basemap"})
            with urllib.request.urlopen(req,timeout=20) as r: data=r.read(limit+1)
            if len(data)>limit: raise ValueError("asset too large")
            return data
        except Exception:
            if attempt==2: raise
            time.sleep(1+attempt)

def earth(z):
    base="https://gibs.earthdata.nasa.gov/wmts/epsg3857/best/BlueMarble_NextGeneration/default/GoogleMapsCompatible_Level8"
    def tile(pair):
        x,y=pair
        data=fetch(f"{base}/{z}/{y}/{x}.jpeg",1_500_000)
        im=Image.open(io.BytesIO(data)).convert("RGB")
        assert im.size==(256,256)
        return x,y,im
    n=1<<z
    canvas=Image.new("RGB",(256*n,256*n))
    with concurrent.futures.ThreadPoolExecutor(max_workers=4) as pool:
        for x,y,im in pool.map(tile,[(x,y) for y in range(n) for x in range(n)]):
            canvas.paste(im,(x*256,y*256))
    canvas.filter(ImageFilter.UnsharpMask(1.25,115,3)).save(assets/"earth_relief.jpg",quality=93)
    print("Bundled NASA Blue Marble",canvas.size)
try:
    earth(3)
except Exception as exc:
    print("High detail unavailable, using overview",exc)
    earth(2)

def features(layer, scale="50m"):
    url=f"https://raw.githubusercontent.com/nvkelso/natural-earth-vector/v5.1.2/geojson/ne_{scale}_{layer}.geojson"
    return json.loads(fetch(url,32_000_000))["features"]

def save(name,rows):
    (assets/name).write_text(json.dumps(rows,separators=(",",":"),ensure_ascii=False))

places=[]
for f in features("populated_places_simple","10m"):
    props={k.lower():v for k,v in f["properties"].items()}
    if f["geometry"]["type"]!="Point" or not props.get("name"): continue
    lon,lat=f["geometry"]["coordinates"][:2]
    region=" · ".join(dict.fromkeys(v for v in [props.get("adm1name"),props.get("adm0name")] if v))
    places.append([props["name"],lat,lon,int(props.get("scalerank") or 0),region])
assert len(places)>7000
save("cities.json",places)
countries=[]
for f in features("admin_0_countries"):
    p=f["properties"]
    x,y=p.get("LABEL_X"),p.get("LABEL_Y")
    if not p.get("NAME") or x is None or y is None or abs(x)>180 or abs(y)>85: continue
    countries.append([p["NAME"],y,x,int(p.get("LABELRANK") or 6),"Country"])
assert len(countries)>150
save("countries.json",countries)
for layer,file in [("rivers_lake_centerlines","rivers.json"),("lakes","lakes.json"),("admin_1_states_provinces_lines","regions.json")]:
    try:
        paths=[]
        for f in features(layer):
            g=f["geometry"]
            if not g: continue
            kind=g["type"]
            coords=g["coordinates"]
            if kind=="LineString": coords=[coords]
            if kind=="MultiPolygon": coords=[poly[0] for poly in coords]
            if kind=="Polygon": coords=coords[:1]
            if kind not in ("Polygon","MultiPolygon","LineString","MultiLineString"): continue
            for line in coords:
                if len(line)>1:
                    paths.append([round(v,4) for pt in line for v in pt[:2]])
        if len(paths)>0: save(file,paths)
        print(layer,len(paths))
    except Exception as exc:
        print("Optional cartography unavailable",layer,exc)

from night_atlas import render
render(assets)
from night_atlas import regional
try:
    regional(assets,fetch)
except Exception as exc:
    print("Optional additional regional basemap unavailable",exc)

# Offline county roads, forest boundaries and service listings.
from field_maps import bundle
bundle()
from strix_models import prepare
prepare(fetch, assets)
