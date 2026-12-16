"""Separate gate for newly acquired STRIX photographs; never edits the frozen corpus."""
import argparse, hashlib, json, re, tempfile
from pathlib import Path
from urllib.parse import urlparse
LICENSES = {"https://creativecommons.org/"+x+"/" for x in (
    "publicdomain/zero/1.0","publicdomain/mark/1.0",
    "licenses/by/2.0","licenses/by/4.0","licenses/by-sa/2.0","licenses/by-sa/4.0")}
CATEGORIES = {"wilderness","weather","natural-hazard","infrastructure","first-aid","civilian-safety","shelter","navigation","resource-assessment","ordinary-scene"}
def check(ok,msg):
    if not ok: raise ValueError(msg)
def validate(rows, root):
    from PIL import Image
    root = root.resolve()
    seen, ids = set(), set()
    for r in rows:
        ident = str(r.get("id",""))
        check(re.fullmatch(r"[A-Za-z0-9_-]{1,100}",ident) and ident not in ids,"Invalid or duplicate ID")
        ids.add(ident)
        check(r.get("category") in CATEGORIES,ident+": category")
        check(r.get("license_url") in LICENSES,ident+": rights unresolved")
        for k in ("source_url","rights_evidence_url"):
            u=urlparse(str(r.get(k,"")))
            check(u.scheme=="https" and u.hostname and not u.username and not u.password,ident+": source URL")
        for k in ("creator","title_or_untitled","attribution_text","rights_evidence_reference","reviewer","review_date","visible_facts","expected_answer","limitations"):
            check(isinstance(r.get(k),str) and r[k].strip(),ident+": missing "+k)
        check(r.get("review_status")=="approved",ident+": approval required")
        for k in ("privacy_review","content_safety_review","provenance_review","metadata_review"):
            check(r.get(k)=="passed",ident+": "+k)
        check(r.get("person_rights_review") in ("not-applicable","documented"),ident+": person rights")
        check(r.get("origin")=="real-photograph",ident+": origin")
        check(r.get("modification_status") in ("original","documented"),ident+": alterations")
        if r["modification_status"]=="documented":
            check(bool(str(r.get("modification_notes","")).strip()),ident+": modification notes")
            if "/by-sa/" in r["license_url"]:
                check(r.get("adaptation_license_url")==r["license_url"],ident+": share-alike")
        p=(root/str(r.get("image",""))).resolve()
        check(p.is_relative_to(root) and p.is_file(),ident+": invalid image path")
        check(p.suffix.lower() in (".jpg",".jpeg",".png",".webp") and 0<p.stat().st_size<=20*1024*1024,ident+": format or size")
        with Image.open(p) as im:
            check(im.format in ("JPEG","PNG","WEBP") and im.width*im.height<=40_000_000,ident+": image decoding")
            check(not im.getexif() and not im.info.get("exif"),ident+": EXIF present")
            im.verify()
        sha=hashlib.sha256(p.read_bytes()).hexdigest()
        check(sha==r.get("sha256") and sha not in seen,ident+": wrong or duplicate SHA-256")
        seen.add(sha)
    return len(rows)
def selftest():
    from PIL import Image
    with tempfile.TemporaryDirectory() as d:
        p=Path(d); f=p/"test.png"; Image.new("RGB",(4,4)).save(f)
        row=dict(id="test",category="ordinary-scene",license_url="https://creativecommons.org/licenses/by/4.0/",source_url="https://example.com/photo",rights_evidence_url="https://example.com/rights",review_status="approved",person_rights_review="not-applicable",origin="real-photograph",modification_status="original",image="test.png",sha256=hashlib.sha256(f.read_bytes()).hexdigest())
        for k in ("creator","title_or_untitled","attribution_text","rights_evidence_reference","reviewer","review_date","visible_facts","expected_answer","limitations"): row[k]="synthetic unit test only"
        for k in ("privacy_review","content_safety_review","provenance_review","metadata_review"): row[k]="passed"
        assert validate([row],p)==1
        for k,v in (("license_url","unknown"),("review_status","pending"),("sha256","wrong"),("privacy_review","pending"),("image","../test.png"),("origin","unknown")):
            try: validate([dict(row,**{k:v})],p)
            except ValueError: continue
            raise AssertionError("Unrejected invalid "+k)
        print("Photo gate self-test passed (synthetic fixture, not training data)")
def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument("manifest",type=Path,nargs="?"); p.add_argument("--root",type=Path); p.add_argument("--self-test",action="store_true")
    a=p.parse_args()
    if a.self_test: selftest(); return
    if not a.manifest or not a.root: p.error("manifest and --root required")
    rows=[json.loads(l) for l in a.manifest.read_text().splitlines() if l.strip()]
    print(json.dumps({"approved_new_photo_records":validate(rows,a.root),"scope":"structural validation of declared human reviews and exact image bytes only"}))
if __name__=="__main__": main()
