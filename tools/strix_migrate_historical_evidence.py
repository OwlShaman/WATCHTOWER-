"""Migrate historical STRIX evidence ZIPs byte for byte. Never delete originals."""
import json, os, tempfile, concurrent.futures
from pathlib import Path
from strix_private_exchange import REPO, gh, private, verify, ensure_release, release, read_asset, tag_for, safe_name, run_id
SOURCE="OwlShaman/WATCHTOWER-"
def main():
    src=os.environ.get("SOURCE_TOKEN"); dst=os.environ.get("STRIX_DATA_TOKEN")
    private(src,SOURCE); private(dst,REPO)
    rows=json.loads(Path(__file__).with_name("strix_historical_evidence_manifest.json").read_text())
    groups={}
    for row in rows: groups.setdefault(run_id(row["run"]),[]).append(row)
    def group(item):
        rid,records=item; tag=tag_for(rid); ensure_release(dst,tag)
        for row in records:
            name="run-"+rid+"-attempt-0-"+safe_name(row["name"])+".zip"
            with tempfile.TemporaryDirectory() as d:
                p=Path(d)/name
                gh(src,["api","repos/"+SOURCE+"/actions/artifacts/"+str(row["id"])+"/zip"],p)
                verify(p,row)
                assets=[a for a in release(dst,tag)["assets"] if a["name"]==name]
                if not assets: gh(dst,["release","upload",tag,str(p),"--repo",REPO])
                assets=[a for a in release(dst,tag)["assets"] if a["name"]==name]
                if len(assets)!=1 or assets[0]["digest"]!="sha256:"+row["sha256"]:
                    raise RuntimeError("Private historical archive mismatch")
                read_asset(dst,assets[0],Path(d)/"readback.zip")
                print("Verified historical evidence archive",row["id"],flush=True)
        return len(records)
    with concurrent.futures.ThreadPoolExecutor(max_workers=4) as pool:
        count=sum(pool.map(group,groups.items()))
    if count!=len(rows): raise RuntimeError("Migration incomplete")
    print("All historical STRIX evidence copied and verified:",count)
if __name__=="__main__": main()
