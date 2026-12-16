"""Read-only, bounded audit of historical Android release/preview ZIPs.
Never execute APK contents or print credentials, screenshots, or raw file text.
"""
import base64, concurrent.futures, hashlib, io, json, os, pathlib, re, stat, subprocess, tempfile, zipfile
from PIL import Image
REPO=os.environ["GITHUB_REPOSITORY"]
SCANNER=pathlib.Path(os.environ["RUNNER_TEMP"])/"gitleaks"
KINDS={"WATCHTOWER-debug","WATCHTOWER-screen-previews","WATCHTOWER-STRIX-Advanced-test"}
CREDENTIAL=re.compile(rb'(?:github_pat_[A-Za-z0-9_]{40,}|gh[pousr]_[A-Za-z0-9]{30,}|AKIA[0-9A-Z]{16}|AIza[0-9A-Za-z_-]{35}|-----BEGIN (?:RSA |EC |OPENSSH |DSA |ENCRYPTED )?PRIVATE KEY-----|sk-(?:proj-)?[A-Za-z0-9_-]{32,}|xox[baprs]-[0-9A-Za-z-]{15,})')
PRIVATE_PATH=re.compile(r'(?:^|/)(?:\.env(?:\..*)?|[^/]+\.(?:jks|keystore|p12|pfx|pem|key)|id_rsa|id_ed25519|credentials\.json|service-account[^/]*\.json|photo-intake|conflict-campaign|compiled-prompts\.jsonl|draft-2000\.jsonl|evidence|training|evaluation)(?:/|$)',re.I)
TEXT_EXT={".txt",".json",".js",".html",".css",".xml",".properties",".yaml",".yml",".csv",".ini",".toml",".md",".jsonl",".ts",".cfg"}
ALLOWED_APK_TEXT={"APK-SIGNATURE.txt","SHA256SUMS.txt","TESTING.txt","INSTALLER-INTERRUPT.txt","INSTALLER-SAVED.txt","INSTALLER-RESUME.txt"}
def api(endpoint):
    return json.loads(subprocess.check_output(["gh","api","repos/"+REPO+"/"+endpoint],stderr=subprocess.DEVNULL))
def inventory():
    out=[]
    for page in range(1,101):
        batch=api(f"actions/artifacts?per_page=100&page={page}")["artifacts"]
        out.extend(a for a in batch if not a["expired"])
        if len(batch)<100: return out
    raise RuntimeError("Artifact pagination limit reached")
def digest(path):
    h=hashlib.sha256()
    with path.open("rb") as f:
        for data in iter(lambda:f.read(1024*1024),b""): h.update(data)
    return "sha256:"+h.hexdigest()
def safe_entries(z,limit):
    total=0; seen=set()
    for e in z.infolist():
        path=pathlib.PurePosixPath(e.filename)
        if path.is_absolute() or ".." in path.parts or "\\" in e.filename or str(path) in seen or stat.S_ISLNK(e.external_attr>>16):
            raise ValueError("unsafe ZIP member")
        seen.add(str(path)); total+=e.file_size
        if total>limit: raise ValueError("ZIP expansion limit")
        if not e.is_dir(): yield e
class CredentialShape(ValueError):
    def __init__(self, data, member):
        self.member=member if re.fullmatch(r'classes[0-9]*\.dex|lib/[A-Za-z0-9_-]+/[A-Za-z0-9_.-]+\.so|assets/[A-Za-z0-9_./-]+|[A-Za-z0-9_.-]+\.txt',member) else "other"
        self.matches=[]
        for m in CREDENTIAL.finditer(data):
            value=m.group()
            if value.startswith(b'-----BEGIN '):
                family="PEM header"
                # A label or parser constant is not itself a private key.
                tail=data[m.end():m.end()+16384]
                payload=bool(re.match(rb'\r?\n(?:[A-Za-z0-9+/=]{16,}\r?\n){1,}',tail))
            else:
                family=next((n for p,n in [(b'github_pat_', 'GitHub fine-grained'),(b'gh','GitHub'),(b'AKIA','AWS'),(b'AIza','Google'),(b'sk-','API key'),(b'xox','Slack')] if value.startswith(p)),'unknown')
                payload=None
            self.matches.append({"family":family,"length":len(value),"pem_payload":payload})
            if len(self.matches)>=12: break
        super().__init__("credential-shaped bytes require review")
def check_bytes(data,member="text"):
    if CREDENTIAL.search(data): raise CredentialShape(data,member)
def normalize_text(data):
    # Remove exact public signing digests, never entire secret rules.
    return re.sub(rb'(?m)^Signer #[1-9][0-9]* (?:public key|certificate) (?:SHA-256 digest: [0-9a-fA-F]{64}|SHA-1 digest: [0-9a-fA-F]{40}|MD5 digest: [0-9a-fA-F]{32})\r?$',b'[public signing fingerprint]',data)
def region_payload(data, scan_text):
    # The generated regional map asset stores a Census TIGER/Line roads ZIP in JSON.
    # Inspect decoded data, not accidental credential-shaped compressed/base64 bytes.
    # This is a narrow format-aware transformation; all other text remains scanned.
    prefix=b"window.REGION="
    if not data.startswith(prefix): raise ValueError("unexpected regional map format")
    obj=json.loads(data[len(prefix):].strip().removesuffix(b";"))
    roads=obj.get("roads")
    if not isinstance(roads,str) or not roads or len(roads)>64*1024*1024:
        raise ValueError("unexpected regional road archive")
    decoded=base64.b64decode(roads,validate=True)
    if base64.b64encode(decoded).decode()!=roads:
        raise ValueError("noncanonical road archive encoding")
    allowed=re.compile(r'tl_[0-9]{4}_[0-9]{5}_roads\.(?:cpg|dbf|prj|shp|shx|shp\.ea\.iso\.xml|shp\.iso\.xml)')
    with zipfile.ZipFile(io.BytesIO(decoded)) as roads_zip:
        count=0
        for entry in safe_entries(roads_zip,256*1024*1024):
            if not allowed.fullmatch(entry.filename): raise ValueError("unexpected road archive member")
            body=roads_zip.read(entry)
            check_bytes(body,entry.filename)
            if pathlib.PurePosixPath(entry.filename).suffix in {".xml",".prj",".cpg"}:
                scan_text(body)
            count+=1
        if not count or not any(n.endswith(".shp") for n in roads_zip.namelist()):
            raise ValueError("missing road shapefile")
    obj["roads"]="[decoded TIGER roads archive independently scanned]"
    return prefix+json.dumps(obj,ensure_ascii=True,separators=(",",":")).encode()+b";"
def check_image(data,preview=False):
    with Image.open(io.BytesIO(data)) as image:
        if image.width*image.height>50_000_000: raise ValueError("oversized image")
        if preview and image.format!="PNG": raise ValueError("preview is not PNG")
        if preview and (image.getexif() or any(k in image.info for k in ("exif","XML:com.adobe.xmp","Description","Comment","GPSInfo","parameters"))):
            raise ValueError("preview metadata requires review")
    # PNG metadata access can load pixels and invalidate verify() on the same object.
    with Image.open(io.BytesIO(data)) as image:
        image.verify()
def inspect(row):
    aid=row["id"]; kind=row["name"]
    try:
        if kind not in KINDS: raise ValueError("unexpected artifact category")
        if not row.get("digest") or row["size_in_bytes"]>300*1024*1024: raise ValueError("missing digest or artifact size limit")
        with tempfile.TemporaryDirectory() as tmp:
            root=pathlib.Path(tmp); path=root/"artifact.zip"; scan=root/"scan"; scan.mkdir()
            with path.open("wb") as out:
                subprocess.run(["gh","api",f"repos/{REPO}/actions/artifacts/{aid}/zip"],stdout=out,stderr=subprocess.DEVNULL,check=True,timeout=180)
            if path.stat().st_size!=row["size_in_bytes"] or digest(path)!=row["digest"]: raise ValueError("artifact digest or size mismatch")
            image_count=0; apk_count=0; text_count=0; entries=0; checksum=None; apk_digest=None
            def scan_text(data):
                nonlocal text_count
                check_bytes(data)
                (scan/f"{text_count}.txt").write_bytes(normalize_text(data))
                text_count+=1
            with zipfile.ZipFile(path) as archive:
                for e in safe_entries(archive,512*1024*1024):
                    entries+=1; name=pathlib.PurePosixPath(e.filename).name; suffix=pathlib.PurePosixPath(name).suffix.lower()
                    if PRIVATE_PATH.search(e.filename): raise ValueError("private-looking artifact path")
                    data=archive.read(e)
                    if kind=="WATCHTOWER-screen-previews":
                        if suffix!=".png": raise ValueError("unexpected preview member")
                        check_image(data,True); image_count+=1
                    elif suffix==".apk":
                        apk_count+=1; apk_digest=hashlib.sha256(data).hexdigest()
                        with zipfile.ZipFile(io.BytesIO(data)) as apk:
                            for member in safe_entries(apk,768*1024*1024):
                                if PRIVATE_PATH.search(member.filename): raise ValueError("private-looking APK member")
                                content=apk.read(member)
                                if member.filename=="assets/reserve/region.js":
                                    content=region_payload(content,scan_text)
                                check_bytes(content,member.filename)
                                ext=pathlib.PurePosixPath(member.filename).suffix.lower()
                                if ext in TEXT_EXT and len(content)<=32*1024*1024 and b'\x00' not in content[:4096]:
                                    scan_text(content)
                                if ext==".jsonl": raise ValueError("unexpected JSONL inside APK")
                    elif name in ALLOWED_APK_TEXT:
                        scan_text(data)
                        if name=="SHA256SUMS.txt":
                            m=re.fullmatch(rb'([a-fA-F0-9]{64})[ \t]+\*?[^ \r\n]+\r?\n?',data)
                            if not m: raise ValueError("unexpected checksum format")
                            checksum=m[1].decode().lower()
                    else: raise ValueError("unexpected build archive member")
            if not entries or (kind=="WATCHTOWER-screen-previews" and not image_count) or (kind!="WATCHTOWER-screen-previews" and apk_count!=1):
                raise ValueError("missing required archive members")
            if checksum and checksum!=apk_digest: raise ValueError("embedded APK checksum mismatch")
            if text_count:
                report=root/"findings.json"
                result=subprocess.run([str(SCANNER),"dir",str(scan),"--redact=100","--no-banner","--report-format","json","--report-path",str(report),"--exit-code","10"],stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL,timeout=90)
                if result.returncode not in (0,10): raise ValueError("scanner error")
                if result.returncode==10:
                    findings=json.loads(report.read_text())
                    return {"id":aid,"category":kind,"status":"review","reason":"text scanner findings","rules":sorted({f.get("RuleID","unknown") for f in findings})}
            return {"id":aid,"category":kind,"status":"checked","members":entries,"previews":image_count,"apk":apk_count,"text_members":text_count,"embedded_checksum":bool(checksum)}
    except CredentialShape as e:
        return {"id":aid,"category":kind,"status":"review","reason":"credential-shaped bytes require review","member":e.member,"matches":e.matches}
    except ValueError as e:
        # Only our constant diagnostic strings; do not print file contents.
        msg=str(e)
        allowed={"unexpected artifact category","missing digest or artifact size limit","artifact digest or size mismatch","unsafe ZIP member","ZIP expansion limit","credential-shaped bytes require review","oversized image","preview is not PNG","preview metadata requires review","private-looking artifact path","unexpected preview member","private-looking APK member","unexpected JSONL inside APK","unexpected checksum format","unexpected build archive member","missing required archive members","embedded APK checksum mismatch","scanner error"}
        return {"id":aid,"category":kind,"status":"review","reason":msg if msg in allowed else "archive or image validation error"}
    except Exception as e:
        return {"id":aid,"category":kind,"status":"review","reason":"download or inspection error","exception":type(e).__name__}
def main():
    if REPO!="OwlShaman/WATCHTOWER-" or json.loads(subprocess.check_output(["gh","api","repos/"+REPO],stderr=subprocess.DEVNULL))["private"] is not True: raise RuntimeError("Expected private source repository")
    rows=inventory()
    if not rows or len(rows)>350: raise RuntimeError("Unexpected artifact inventory")
    print("Artifact inventory:",len(rows),"bytes:",sum(a["size_in_bytes"] for a in rows),flush=True)
    results=[]
    with concurrent.futures.ThreadPoolExecutor(max_workers=4) as pool:
        for result in pool.map(inspect,rows):
            results.append(result); print(json.dumps(result,separators=(",",":")),flush=True)
    remaining=inventory()
    if {(r["id"],r["digest"]) for r in rows}!={(r["id"],r["digest"]) for r in remaining}: raise RuntimeError("Artifact inventory changed during audit")
    cleared=sum(r["status"]=="checked" for r in results)
    print("Artifact audit:",json.dumps({"checked":cleared,"review":len(results)-cleared,"total":len(results),"preview_images":sum(r.get("previews",0) for r in results),"apks":sum(r.get("apk",0) for r in results)}),flush=True)
    print("Scope: byte integrity, expected archive layout, credential signatures, extracted text scan, preview format and metadata. Not a visual privacy or licensing certification.",flush=True)
    if cleared!=len(rows): raise SystemExit(1)
if __name__=="__main__": main()
