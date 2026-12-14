"""Hash the executable artifact and the offline inference bundle separately."""
import hashlib,json,sys,zipfile
from pathlib import Path
def digest(data):return hashlib.sha256(data).hexdigest()
def freeze(path,commit):
    with zipfile.ZipFile(path) as f:
        files={name:digest(f.read(name)) for name in sorted(f.namelist()) if name.startswith(('assets/reserve/','assets/strix.')) and not name.endswith('/')}
    assert {'assets/strix.onnx','assets/strix.tokens','assets/reserve/index.html','assets/reserve/topics.js'}<=files.keys()
    return {'commit':commit,'apk':digest(Path(path).read_bytes()),'inference_assets':files}
if __name__=='__main__': print(json.dumps(freeze(*sys.argv[1:]),indent=2))
