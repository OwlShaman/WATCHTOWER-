"""Recover historical photo credits from indexed YFCC100M archive.

Only reads public metadata. No photos or frozen training inputs are modified.
Requires APSW. Refuses unindexed table scans and caps HTTP range reads.
"""
import argparse, collections, json, re, urllib.request
from pathlib import Path
import apsw

URL = "https://multimedia-commons.s3.us-west-2.amazonaws.com/tools/etc/yfcc100m_dataset.sql"
CAP = 64 * 1024 * 1024
BLOCK = 65536
ALLOWED = {"https://creativecommons.org/licenses/by/2.0",
           "https://creativecommons.org/licenses/by-sa/2.0",
           "https://creativecommons.org/licenses/by/4.0",
           "https://creativecommons.org/licenses/by-sa/4.0"}
def norm(s):
    return (s or "").replace("http://", "https://").rstrip("/")
class RangeFile:
    def __init__(self):
        req = urllib.request.Request(URL, method="HEAD")
        with urllib.request.urlopen(req, timeout=15) as response:
            self.size = int(response.headers["Content-Length"])
            self.etag = response.headers.get("ETag")
        self.cache = collections.OrderedDict()
        self.total = 0
    def block(self, offset):
        if offset in self.cache:
            self.cache.move_to_end(offset)
            return self.cache[offset]
        end = min(self.size, offset+BLOCK)-1
        length = end-offset+1
        if length <= 0 or self.total+length > CAP:
            raise RuntimeError("Archive range budget exhausted")
        headers = {"Range": f"bytes={offset}-{end}", "Accept-Encoding":"identity"}
        if self.etag:
            headers["If-Match"] = self.etag
        with urllib.request.urlopen(urllib.request.Request(URL,headers=headers),timeout=15) as response:
            if response.status != 206 or response.headers.get("Content-Range") != f"bytes {offset}-{end}/{self.size}":
                raise RuntimeError("Archive does not support verified range reads")
            data = response.read(length+1)
        if len(data)!=length:
            raise RuntimeError("Incomplete archive range")
        self.total+=length
        self.cache[offset]=data
        if len(self.cache)>256:
            self.cache.popitem(last=False)
        return data
    def xRead(self, amount, offset):
        result=bytearray()
        while len(result)<amount and offset<self.size:
            start=offset//BLOCK*BLOCK
            data=self.block(start)
            chunk=data[offset-start:offset-start+amount-len(result)]
            if not chunk: break
            result.extend(chunk)
            offset+=len(chunk)
        return bytes(result).ljust(amount,b"\0")
    def xFileSize(self): return self.size
    def xClose(self): pass
    def xLock(self, flags): pass
    def xUnlock(self, flags): pass
    def xCheckReservedLock(self): return False
    def xFileControl(self, op, ptr): return False
    def xSectorSize(self): return 4096
    def xDeviceCharacteristics(self): return apsw.SQLITE_IOCAP_IMMUTABLE

class ArchiveVFS(apsw.VFS):
    def __init__(self):
        super().__init__("yfcc_http_readonly","")
        self.file=RangeFile()
    def xOpen(self, name, flags):
        if not flags[0] & apsw.SQLITE_OPEN_MAIN_DB:
            raise RuntimeError("Only the immutable main database is allowed")
        flags[1]=apsw.SQLITE_OPEN_READONLY
        return self.file
    def xAccess(self,name,flags): return False

def get_archive():
    vfs=ArchiveVFS()
    if vfs.file.xRead(16,0)!=b"SQLite format 3\0":
        raise RuntimeError("Historical archive is not SQLite")
    conn=apsw.Connection("file:yfcc-archive?immutable=1", flags=apsw.SQLITE_OPEN_READONLY|apsw.SQLITE_OPEN_URI, vfs="yfcc_http_readonly")
    conn.execute("PRAGMA query_only=ON")
    conn.execute("PRAGMA temp_store=MEMORY")
    needed={"photoid","unickname","uid","title","pageurl","downloadurl","licenseurl"}
    for (table,) in conn.execute("SELECT name FROM sqlite_master WHERE type='table'"):
        q='"'+table.replace('"','""')+'"'
        cols={x[1].lower() for x in conn.execute(f"PRAGMA table_info({q})")}
        if not needed<=cols: continue
        sql=f"SELECT photoid,unickname,uid,title,pageurl,downloadurl,licenseurl FROM {q} WHERE photoid=? LIMIT 2"
        plan=list(conn.execute("EXPLAIN QUERY PLAN "+sql,(123,)))
        if not any("SEARCH" in str(x[-1]).upper() and ("INDEX" in str(x[-1]).upper() or "PRIMARY KEY" in str(x[-1]).upper()) for x in plan):
            continue
        return vfs,conn,sql
    raise RuntimeError("No indexed Flickr photo-ID lookup found")

def verify_prior(base,previous):
    old={r["coco_id"]:r for r in base}
    if len(old)!=200 or len(previous)!=200 or {r["coco_id"] for r in previous}!=set(old):
        raise ValueError("Prior records do not match frozen photo manifest")
    for r in previous:
        original=old[r["coco_id"]]
        if any(r[k]!=original[k] for k in ("image","source","original_image_url","license_url")):
            raise ValueError("Prior provenance mismatch")

def main():
    p=argparse.ArgumentParser()
    p.add_argument("--prior",type=Path,required=True)
    p.add_argument("--base",type=Path,required=True)
    p.add_argument("--output",type=Path,required=True)
    a=p.parse_args()
    load=lambda path:[json.loads(l) for l in path.read_text().splitlines() if l.strip()]
    rows=load(a.prior); verify_prior(load(a.base),rows)
    pending=[]
    for r in rows:
        current=norm(r.get("observed_license_url"))
        r["title_status"]="source title recorded" if r.get("title") else "no title returned by source"
        if r.get("creator") and current in ALLOWED:
            r["review_status"]="current permissive license and creator evidence recorded"
            r["redistribution_license"]=current
        else:
            r["review_status"]="historical evidence needed"
            r["redistribution_license"]=None
            pending.append(r)
    archive_error=None
    try:
        vfs,conn,sql=get_archive()
        for r in pending:
            pid=str(r["flickr_photo_id"])
            found=list(conn.execute(sql,(int(pid),)))
            if len(found)!=1: continue
            photoid,creator,uid,title,page,download,license_url=found[0]
            # Match both original numeric Flickr ID and image secret, not merely a similar title.
            expected=re.search(r"/"+pid+r"_([a-f0-9]+)",r["original_image_url"])
            actual=re.search(r"/"+pid+r"_([a-f0-9]+)",str(download))
            if not expected or not actual or expected.group(1)!=actual.group(1): continue
            historical=norm(license_url)
            r["historical_metadata"]={"archive":URL,"flickr_photo_id":str(photoid),"creator":creator,"creator_id":uid,
                                       "title":title,"page_url":page,"license_url":historical}
            if historical in ALLOWED and creator:
                r["creator"]=r.get("creator") or creator
                r["creator_url"]=r.get("creator_url") or ("https://www.flickr.com/photos/"+str(uid))
                r["title"]=r.get("title") or title or ""
                r["redistribution_license"]=historical
                r["review_status"]="historical permissive grant and creator evidence recorded"
                r["title_status"]="source title recorded" if r["title"] else "no title returned by source"
        conn.close()
    except Exception as e:
        archive_error=type(e).__name__+": "+str(e)[:200]
    a.output.mkdir(parents=True,exist_ok=True)
    (a.output/"photo-attribution-reviewed.jsonl").write_text("".join(json.dumps(r,ensure_ascii=False)+"\n" for r in rows))
    counts=dict(collections.Counter(r["review_status"] for r in rows))
    summary={"counts":counts,"archive_error":archive_error,"unresolved_ids":[r["coco_id"] for r in rows if not r["redistribution_license"]]}
    (a.output/"summary.json").write_text(json.dumps(summary,indent=2)+"\n")
    print(json.dumps(summary),flush=True)
    if summary["unresolved_ids"]: raise SystemExit(1)
if __name__=="__main__":
    main()
