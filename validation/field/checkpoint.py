from pathlib import Path
import hashlib,json
files=[Path("app/build.gradle")]+[p for p in Path("app/src/main").rglob("*") if p.suffix in (".js",".java",".html",".css") and p.name!="region.js"]
print(json.dumps({str(p):hashlib.sha256(p.read_bytes()).hexdigest() for p in sorted(files)},indent=2))
