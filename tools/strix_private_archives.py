"""Copy or restore frozen STRIX archives without altering bytes or publishing artifacts."""
import argparse, hashlib, json, os, stat, subprocess, tempfile, zipfile
from pathlib import Path, PurePosixPath

MANIFEST=Path(__file__).with_name("strix_private_archive_manifest.json")
def gh(token, args, output=None):
    if not token: raise RuntimeError("Required GitHub credential is not configured")
    env={**os.environ,"GH_TOKEN":token,"GH_PROMPT_DISABLED":"1"}
    # Do not print response bodies, tokens, signed URLs or CLI diagnostics.
    if output is None:
        p=subprocess.run(["gh",*args],env=env,stdout=subprocess.PIPE,stderr=subprocess.DEVNULL,check=False)
        if p.returncode: raise RuntimeError("GitHub operation failed: "+args[0])
        return p.stdout
    with output.open("wb") as f:
        p=subprocess.run(["gh",*args],env=env,stdout=f,stderr=subprocess.DEVNULL,check=False)
    if p.returncode: raise RuntimeError("GitHub download failed")
def private(token, repo):
    data=json.loads(gh(token,["api","repos/"+repo]))
    if data.get("full_name","").lower()!=repo.lower() or data.get("private") is not True:
        raise RuntimeError("Repository identity or privacy check failed")
def verify(p,row):
    if p.stat().st_size!=row["size"]: raise RuntimeError("Archive size mismatch")
    h=hashlib.sha256()
    with p.open("rb") as f:
        for b in iter(lambda:f.read(1024*1024),b""): h.update(b)
    if h.hexdigest()!=row["sha256"]: raise RuntimeError("Frozen archive digest mismatch")
    with zipfile.ZipFile(p) as z:
        seen=set(); size=0
        for e in z.infolist():
            name=PurePosixPath(e.filename)
            if name.is_absolute() or ".." in name.parts or "\\" in e.filename or str(name) in seen or stat.S_ISLNK(e.external_attr>>16):
                raise RuntimeError("Unsafe archive entry")
            seen.add(str(name)); size+=e.file_size
            if size>512*1024*1024: raise RuntimeError("Archive expansion exceeds limit")
        if z.testzip() is not None: raise RuntimeError("ZIP integrity failure")
def release(token,m):
    return json.loads(gh(token,["api","repos/"+m["destination"]+"/releases/tags/"+m["tag"]]))
def fetch_asset(token,m,row,path):
    rel=release(token,m)
    assets=[a for a in rel["assets"] if a["name"]==row["asset"]]
    if len(assets)!=1: raise RuntimeError("Expected exactly one private release asset")
    gh(token,["api","-H","Accept: application/octet-stream","repos/"+m["destination"]+"/releases/assets/"+str(assets[0]["id"])],path)
    verify(path,row)
def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument("mode",choices=["migrate","restore"])
    p.add_argument("--archive-id",type=int)
    p.add_argument("--output",type=Path)
    a=p.parse_args()
    m=json.loads(MANIFEST.read_text())
    token=os.environ.get("STRIX_DATA_TOKEN")
    private(token,m["destination"])
    if a.mode=="restore":
        row=next((r for r in m["archives"] if r["id"]==a.archive_id),None)
        if row is None or a.output is None: p.error("Known archive ID and --output required")
        if a.output.exists(): raise RuntimeError("Output must not exist")
        a.output.mkdir(parents=True,mode=0o700)
        with tempfile.TemporaryDirectory() as d:
            tmp=Path(d)/"input.zip"; fetch_asset(token,m,row,tmp)
            with zipfile.ZipFile(tmp) as z: z.extractall(a.output)
        print("Verified frozen input restored:",row["id"])
        return
    source_token=os.environ.get("SOURCE_TOKEN")
    private(source_token,m["source"])
    try: release(token,m)
    except RuntimeError:
        gh(token,["release","create",m["tag"],"--repo",m["destination"],"--target","main","--title","Frozen STRIX evaluation archives","--notes","Private, immutable-by-digest evaluation inputs. Do not make this repository public."])
    for row in m["archives"]:
        with tempfile.TemporaryDirectory() as d:
            tmp=Path(d)/row["asset"]
            gh(source_token,["api","repos/"+m["source"]+"/actions/artifacts/"+str(row["id"])+"/zip"],tmp)
            verify(tmp,row)
            existing=[x for x in release(token,m)["assets"] if x["name"]==row["asset"]]
            if not existing:
                gh(token,["release","upload",m["tag"],str(tmp),"--repo",m["destination"]])
            fetch_asset(token,m,row,Path(d)/"readback.zip")
            print("Verified private readback:",row["id"],flush=True)
    print("All frozen archives verified in private storage. No original archives deleted.")
if __name__=="__main__": main()
