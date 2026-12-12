import pathlib, urllib.request, concurrent.futures, io
from PIL import Image
out=pathlib.Path("app/src/main/assets/earth_relief.jpg")
base="https://gibs.earthdata.nasa.gov/wmts/epsg3857/best/BlueMarble_NextGeneration/default/GoogleMapsCompatible_Level8/2"
def tile(pair):
    x,y=pair
    req=urllib.request.Request(f"{base}/{y}/{x}.jpeg",headers={"User-Agent":"WATCHTOWER build basemap"})
    with urllib.request.urlopen(req,timeout=30) as r: data=r.read(1_500_001)
    assert len(data)<=1_500_000
    im=Image.open(io.BytesIO(data)).convert("RGB")
    assert im.size==(256,256)
    return x,y,im
canvas=Image.new("RGB",(1024,1024))
with concurrent.futures.ThreadPoolExecutor(max_workers=2) as pool:
    for x,y,im in pool.map(tile,[(x,y) for y in range(4) for x in range(4)]):
        canvas.paste(im,(x*256,y*256))
out.parent.mkdir(parents=True,exist_ok=True)
canvas.save(out,quality=91)
print("Bundled NASA Blue Marble global reference imagery (static, not live)")
