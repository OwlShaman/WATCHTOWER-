"""Copy public feed responses to the disposable emulator only, never into the APK."""
import concurrent.futures
import json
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

def fetch(item):
    name,url=item
    try:
        req=urllib.request.Request(url,headers={'User-Agent':'WATCHTOWER-Android/0.5.0 (prototype)'})
        with urllib.request.urlopen(req,timeout=10) as r:
            if r.url!=url: raise ValueError('redirect')
            data=r.read(2_500_001)
            if len(data)>2_500_000 or not data: raise ValueError('length')
        return name,data
    except (ValueError,OSError,urllib.error.URLError) as e:
        print(name,"preview unavailable",str(e)[:120])
        return name,None
with concurrent.futures.ThreadPoolExecutor(max_workers=4) as pool:
    for name,data in pool.map(fetch,urls.items()):
        if data:
            subprocess.run(['adb','shell','-T','run-as','org.watchtower.alert.atlas','tee','files/'+name+'.xml'],
                           input=data,stdout=subprocess.DEVNULL,check=True,timeout=12)
            print(name,"preview bytes",len(data))
