"""Verify migrated archives and optionally remove only their source duplicates.
The destination repository is never changed. All 121 copies are checked before any deletion.
"""
import argparse, concurrent.futures, json, os, tempfile
from pathlib import Path
from strix_private_archives import MANIFEST, fetch_asset, private, gh
from strix_private_exchange import REPO, release, read_asset, tag_for
SOURCE="OwlShaman/WATCHTOWER-"
def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument("--delete-confirmed-source-copies",action="store_true")
    a=p.parse_args()
    src=os.environ["SOURCE_TOKEN"]; dst=os.environ["STRIX_DATA_TOKEN"]
    private(src,SOURCE); private(dst,REPO)
    m=json.loads(MANIFEST.read_text())
    rows=json.loads(Path(__file__).with_name("strix_historical_evidence_manifest.json").read_text())
    frozen=m["archives"]
    assert len(frozen)==7 and len(rows)==114 and len({r["id"] for r in frozen+rows})==121
    def check(item):
        kind,row=item
        with tempfile.TemporaryDirectory() as tmp:
            out=Path(tmp)/"readback.zip"
            if kind=="frozen":
                fetch_asset(dst,m,row,out)
            else:
                rid=str(row["run"])
                name="run-"+rid+"-attempt-0-"+row["name"]+".zip"
                assets=[x for x in release(dst,tag_for(rid))["assets"] if x["name"]==name]
                if len(assets)!=1 or assets[0]["size"]!=row["size"] or assets[0]["digest"]!="sha256:"+row["sha256"]:
                    raise RuntimeError("Private historical archive mismatch")
                read_asset(dst,assets[0],out)
            original=json.loads(gh(src,["api","repos/"+SOURCE+"/actions/artifacts/"+str(row["id"])]))
            if original["id"]!=row["id"] or original["size_in_bytes"]!=row["size"] or original["digest"]!="sha256:"+row["sha256"] or original["expired"]:
                raise RuntimeError("Original artifact identity or digest changed")
        print("Verified both private and original archive",row["id"],flush=True)
        return row["id"]
    with concurrent.futures.ThreadPoolExecutor(max_workers=4) as pool:
        ids=list(pool.map(check,[("frozen",r) for r in frozen]+[("historical",r) for r in rows]))
    if len(ids)!=121 or len(set(ids))!=121: raise RuntimeError("Verification incomplete")
    print("Verified 121 exact private copies before source cleanup",flush=True)
    if not a.delete_confirmed_source_copies:
        print("Read-only check: no deletion requested; originals unchanged")
        return
    private(src,SOURCE); private(dst,REPO)
    for aid in ids:
        gh(src,["api","--method","DELETE","repos/"+SOURCE+"/actions/artifacts/"+str(aid)])
        print("Removed verified source duplicate",aid,flush=True)
    print("Removed only 121 verified source duplicates. Private archives and Git history unchanged.")
if __name__=="__main__": main()
