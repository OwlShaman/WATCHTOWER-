"""Rasterize the offline world map in Web Mercator at build time.
Amber light is a static cartographic city symbol. It never represents an incident.
"""
import math
import json
import pathlib
import random
from PIL import Image, ImageDraw, ImageChops, ImageFilter, ImageOps

def render(assets):
    n=3072
    def xy(lon,lat):
        latitude=math.radians(min(85.051,max(-85.051,lat)))
        return (lon+180)*n/360, n*(1-math.asinh(math.tan(latitude))/math.pi)/2
    def read(name):
        return json.loads((assets/name).read_text())
    mask=Image.new("L",(n,n))
    draw=ImageDraw.Draw(mask)
    for feature in read("world.json"):
        polys=feature["coordinates"]
        if feature["type"]=="Polygon": polys=[polys]
        for poly in polys:
            for i,ring in enumerate(poly):
                if len(ring)>2: draw.polygon([xy(*p[:2]) for p in ring],255 if not i else 0)
    def blur(im,sigma):return im.filter(ImageFilter.GaussianBlur(sigma))
    def tone(im,dark,mid,light,pivot):
        return ImageOps.colorize(im,dark,light,mid=mid,midpoint=pivot)
    # Preserve the georeferenced topographic shading. Don't paint borders into the relief.
    base=Image.open(assets/"earth_relief.jpg").convert("L").resize((n,n),Image.Resampling.LANCZOS)
    contrast=base.filter(ImageFilter.UnsharpMask(4,195,1))
    land=tone(contrast,"#041726","#146066","#4b95a0",130)
    ocean=tone(base,"#010a14","#051829","#0a2534",35)
    coast=ImageChops.difference(mask,blur(mask,4))
    glow=ImageChops.difference(mask,blur(mask,24))
    base=Image.composite(land,ocean,blur(mask,.42))
    base=ImageChops.add(base,tone(glow,"black","#043239","#197988",124))
    base=ImageChops.add(base,tone(coast,"black","#228484","#99ffff",112))
    # Natural Earth city locations, scaled by the published display rank.
    lights=Image.new("L",(n,n))
    pen=ImageDraw.Draw(lights)
    for name,lat,lon,rank,*_ in sorted(read("cities.json"),key=lambda c:-c[3]):
        x,y=xy(lon,lat)
        v=max(70,255-rank*18)
        r=max(.5,1.58-rank*.13)
        pen.ellipse((x-r,y-r,x+r,y+r),fill=v)
    strength=ImageChops.add(lights,blur(lights,1.6).point(lambda v:min(255,3*v)))
    strength=ImageChops.add(strength,blur(lights,5).point(lambda v:min(130,7*v)))
    towns=tone(strength,"black","#b45b1e","#ffdd91",165)
    base=ImageChops.add(base,towns)
    base.save(assets/"night.jpg",quality=94,subsampling=0)
    horizon(base,assets)

def horizon(map_image,assets):
    # A separate orthographic projection for the masthead. Decorative lighting only.
    w,h=1600,340
    scene=Image.new("RGB",(w,h),(3,12,23))
    buf=scene.load()
    land=map_image.load()
    n=map_image.width
    randomizer=random.Random(12017)
    cx,cy,r=1630,1200,1158
    sunx=1150
    suny=cy-math.sqrt(r**2-(cx-sunx)**2)
    for y in range(h):
        for x in range(w):
            dx,dy=x-cx,cy-y
            dist=math.hypot(dx,dy)
            alt=dist-r
            t=math.hypot(x-sunx,y-suny)
            ice=math.exp(-abs(alt)/7)
            air=math.exp(-abs(alt)/40)
            light=math.exp(-t/93)
            if alt<0:
                z=math.sqrt(max(0,1-(dist/r)**2))
                lon=math.degrees(math.atan2(dx/r,z))+69
                lat=math.asin(dy/r)-.39
                sx,sy=int((lon+180)*n/360)%n,int((1-math.asinh(math.tan(lat))/math.pi)*n/2)
                a,b,c=land[sx,sy]
                a,b,c=a*.74,b*.81,c*.94
            else:
                f=randomizer.uniform(15,180) if randomizer.random()<.004 else 0
                a,b,c=3+f,12+f,23+f
            spot=math.exp(-t/16)
            k=min(1,max(0,(x/w-.34)*2.8))
            line=math.exp(-abs(y-suny)/1.65-abs(x-sunx)/210)
            rgb=(a+113*ice+230*light+240*spot+140*line,
                 b+200*ice+65*air+174*light+160*spot+110*line,
                 c+198*ice+92*air+121*light+122*spot+55*line)
            buf[x,y]=tuple(min(255,int(k*value+(1-k)*bg)) for value,bg in zip(rgb,(3,12,23)))
    scene.save(assets/"orbit.jpg",quality=96,subsampling=0)

if __name__=="__main__":
    render(pathlib.Path("assets"))

def regional(assets,fetch):
    """Bundle extra static reference detail for the Pacific Northwest.
    One fixed region for every build. This does not send any user's location.
    """
    import io,concurrent.futures
    # Google-compatible Mercator level 7, columns 17..23, rows 42..49 inclusive.
    base="https://gibs.earthdata.nasa.gov/wmts/epsg3857/best/BlueMarble_NextGeneration/default/GoogleMapsCompatible_Level8/7"
    def tile(pair):
        x,y=pair
        data=fetch(f"{base}/{y}/{x}.jpeg",1_500_000)
        im=Image.open(io.BytesIO(data)).convert("RGB")
        if im.size!=(256,256): raise ValueError("Unexpected map tile dimension")
        return x,y,im
    canvas=Image.new("RGB",(256*7,256*8))
    with concurrent.futures.ThreadPoolExecutor(max_workers=4) as pool:
        for x,y,im in pool.map(tile,[(x,y) for y in range(42,50) for x in range(17,24)]):
            canvas.paste(im,((x-17)*256,(y-42)*256))
    shaded=canvas.filter(ImageFilter.UnsharpMask(1.7,155,2))
    lum=shaded.convert("L")
    terrain=ImageOps.colorize(lum,"#021424","#95b7c4",mid="#2a7775",midpoint=95)
    Image.blend(terrain,shaded,.24).save(assets/"northwest.jpg",quality=94,subsampling=0)
    print("Bundled Northwest relief",canvas.size)
