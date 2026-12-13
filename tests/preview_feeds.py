"""Copy public feed responses to the disposable emulator only, never into the APK."""
import concurrent.futures
import json
import hashlib
import tempfile
from pathlib import Path
import re
import subprocess
import urllib.request
import urllib.error

src = Path('app/src/main/java/org/watchtower/alert')
news = (src/'NewsIntel.java').read_text()
feeds = json.loads('['+re.search(r'static final String\[\] RSS=\{(.*?)\};',news).group(1)+']')
urls = {'rss'+str(i):url for i,url in enumerate(feeds)}
urls['gdacs']=re.search(r'URL="([^"]+)"',(src/'GdacsGeo.java').read_text()).group(1)

for key in ("OUTBREAKS","RECALLS"):
    urls[key]=re.search(key+r'="([^"]+)"',(src/"Bulletins.java").read_text()).group(1)
for key in ("EQ","NASA"):
    urls[key]=re.search(key+r'="([^"]+)"',(src/"Engine.java").read_text()).group(1)
def fetch(item):
    name,url=item
    try:
        req=urllib.request.Request(url,headers={'User-Agent':'WATCHTOWER-Android/0.8.0 (prototype)'})
        with urllib.request.urlopen(req,timeout=10) as r:
            if r.url!=url and not (url.startswith("https://www.ungeneva.org/") and r.url.startswith("https://www.ungeneva.org/")): raise ValueError('redirect to '+r.url.split('?')[0])
            limit=24_000_000 if name=="NASA" else 2_500_000
            import gzip
            stream=gzip.GzipFile(fileobj=r) if r.headers.get("Content-Encoding")=="gzip" else r
            data=stream.read(limit+1)
            if len(data)>limit or not data: raise ValueError('length')
        if name=="RECALLS":
            import xml.etree.ElementTree as ET
            item=ET.fromstring(data).find("channel/item")
            if item is not None: print("Public recall date and link",item.findtext("pubDate"),(item.findtext("link") or "")[:30])
        return name,data
    except (ValueError,OSError,urllib.error.URLError) as e:
        if name=="wind" and isinstance(e,urllib.error.HTTPError):
            print("Wind response",e.code,e.read(220))
            if e.code==429:raise ValueError("HTTP 429")
        print(name,"preview unavailable",str(e)[:120])
        return name,None

def stage(name,data):
    # adb shell stdin can truncate larger streams. Use the sync service for
    # the public feed, pipe it locally on the emulator, then verify the copy.
    dest="files/"+name+".xml"
    temp="/data/local/tmp/watchtower-"+name+".xml"
    package="org.watchtower.alert.reserve"
    expected=hashlib.sha256(data).hexdigest()
    with tempfile.NamedTemporaryFile() as f:
        f.write(data)
        f.flush()
        try:
            subprocess.run(["adb","push",f.name,temp],check=True,timeout=40)
            command=f"cat {temp} | run-as {package} tee {dest} > /dev/null"
            subprocess.run(["adb","shell",command],check=True,timeout=40)
            result=subprocess.check_output(["adb","shell","run-as",package,"sha256sum",dest],timeout=20)
            if result.decode().split()[0]!=expected:
                raise ValueError("Emulator snapshot mismatch: "+name)
        finally:
            subprocess.run(["adb","shell","rm","-f",temp],timeout=10)
    print(name,"preview bytes verified",len(data))

with concurrent.futures.ThreadPoolExecutor(max_workers=4) as pool:
    for name,data in pool.map(fetch,urls.items()):
        if data:
            stage(name,data)

import atmosphere_feeds
atmosphere_feeds.check(fetch,stage)
