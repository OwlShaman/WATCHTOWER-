"""Build one offline HTML file from the same assets as Android, without external requests."""
from pathlib import Path
import argparse, re, zipfile
def package(get, dest):
    html=get('index.html')
    html=html.replace('<link rel="stylesheet" href="kit.css">','<style>'+get('kit.css')+'</style>')
    html=re.sub(r'<script src="([a-z]+.js)"></script>',lambda m:'<script>'+get(m[1]).replace('</script',r'<\/script')+'</script>',html)
    Path(dest).write_text(html)
if __name__=='__main__':
    parser=argparse.ArgumentParser()
    parser.add_argument('output')
    parser.add_argument('--apk')
    parser.add_argument('--region')
    opts=parser.parse_args()
    if opts.apk:
        with zipfile.ZipFile(opts.apk) as apk:
            package(lambda name:apk.read("assets/reserve/"+name).decode(),opts.output)
    else:
        def get(name):
            if name=='region.js' and opts.region:return Path(opts.region).read_text()
            return (Path("app/src/main/assets/reserve")/name).read_text()
        package(get,opts.output)
