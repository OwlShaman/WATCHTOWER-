"""Private STRIX workflow exchange. Never upload raw data to public Actions artifacts.
All data stays in owner-controlled private releases; original frozen ZIP digests are pinned.
"""
import argparse, hashlib, json, os, re, tempfile, zipfile
from pathlib import Path
from strix_private_archives import gh, private, verify, fetch_asset, MANIFEST

REPO="OwlShaman/STRIX-private-data"
def tag_for(rid): return "workflow-evidence-"+rid
def safe_name(name):
    if not re.fullmatch(r"[A-Za-z0-9_-]{1,110}",name):
        raise RuntimeError("Invalid exchange name")
    return name
def run_id(value):
    if not re.fullmatch(r"[0-9]{1,20}",str(value)):
        raise RuntimeError("Invalid run ID")
    return str(value)
def release(token,tag):
    return json.loads(gh(token,["api","repos/"+REPO+"/releases/tags/"+tag]))
def ensure_release(token,tag):
    try: return release(token,tag)
    except RuntimeError:
        try: gh(token,["release","create",tag,"--repo",REPO,"--target","main","--title","Private STRIX workflow evidence","--notes","Private workflow data. Never publish this repository."])
        except RuntimeError: pass
        return release(token,tag)
def digest(p):
    h=hashlib.sha256()
    with p.open("rb") as f:
        for chunk in iter(lambda:f.read(1024*1024),b""): h.update(chunk)
    return h.hexdigest()
def read_asset(token,a,p):
    sha=str(a.get("digest") or "")
    if not re.fullmatch(r"sha256:[0-9a-f]{64}",sha):
        raise RuntimeError("Missing private release asset digest")
    gh(token,["api","-H","Accept: application/octet-stream","repos/"+REPO+"/releases/assets/"+str(a["id"])],p)
    verify(p,{"size":a["size"],"sha256":sha[7:]})
def restore(token,rid,name,out):
    m=json.loads(MANIFEST.read_text())
    old_names={49615074394:"STRIX-draft-2000-prepared",49639102260:"STRIX-draft-2000-prepared",49691937630:"STRIX-conflict-300-prepared",49704866548:"STRIX-conflict-200-prepared",49713533097:"STRIX-conflict-200-replay-prepared",49722805504:"STRIX-conflict-200-replay2-prepared",49745347246:"STRIX-conflict-200-replay3-prepared"}
    if out.exists(): raise RuntimeError("Restore destination already exists")
    with tempfile.TemporaryDirectory() as d:
        p=Path(d)/"restore.zip"
        frozen=[r for r in m["archives"] if str(r["run"])==rid and old_names.get(r["run"])==name]
        if frozen:
            fetch_asset(token,m,frozen[0],p)
        else:
            assets=release(token,tag_for(rid))["assets"]
            pattern=re.compile(r"run-"+re.escape(rid)+r"-attempt-([0-9]+)-"+re.escape(name)+r"\.zip$")
            matches=[(int(pattern.fullmatch(a["name"])[1]),a) for a in assets if pattern.fullmatch(a["name"])]
            if not matches: raise RuntimeError("No verified private archive for requested run/name")
            read_asset(token,max(matches,key=lambda x:x[0])[1],p)
        out.mkdir(parents=True,mode=0o700)
        with zipfile.ZipFile(p) as z: z.extractall(out)
    print("Private archive restored and verified",flush=True)
def save(token,rid,attempt,name,root):
    if not root.is_dir(): raise RuntimeError("No private output directory")
    root=root.resolve()
    asset="run-"+rid+"-attempt-"+attempt+"-"+name+".zip"
    with tempfile.TemporaryDirectory() as d:
        p=Path(d)/asset
        count=0; total=0
        with zipfile.ZipFile(p,"w",compression=zipfile.ZIP_DEFLATED,compresslevel=6) as z:
            for f in sorted(root.rglob("*")):
                if f.is_symlink(): raise RuntimeError("Symlink in private output")
                if not f.is_file(): continue
                total+=f.stat().st_size; count+=1
                if total>512*1024*1024: raise RuntimeError("Private archive exceeds limit")
                z.write(f,f.relative_to(root).as_posix())
        if not count: raise RuntimeError("No private output files")
        expected=digest(p)
        rel=ensure_release(token,tag_for(rid))
        exists=[a for a in rel["assets"] if a["name"]==asset]
        if not exists:
            gh(token,["release","upload",tag_for(rid),str(p),"--repo",REPO])
        assets=[a for a in release(token,tag_for(rid))["assets"] if a["name"]==asset]
        if len(assets)!=1: raise RuntimeError("Private archive upload not uniquely confirmed")
        read_asset(token,assets[0],Path(d)/"readback.zip")
        if assets[0]["digest"]!="sha256:"+expected: raise RuntimeError("Private readback differs from generated archive")
    print("Private output saved and verified",flush=True)
def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument("mode",choices=["restore","save"]); p.add_argument("--run-id",required=True)
    p.add_argument("--attempt",default="1"); p.add_argument("--name",required=True); p.add_argument("--directory",type=Path,required=True)
    a=p.parse_args()
    token=os.environ.get("STRIX_DATA_TOKEN")
    private(token,REPO)
    rid=run_id(a.run_id); attempt=run_id(a.attempt); name=safe_name(a.name)
    if a.mode=="restore": restore(token,rid,name,a.directory)
    else: save(token,rid,attempt,name,a.directory)
if __name__=="__main__": main()
