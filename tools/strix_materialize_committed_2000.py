"""Materialize the committed 2,000-case development dataset, without a new
annotation search or cloud-compute job. Photo records reference original,
unmodified COCO images. Use network access only to acquire those images.
No external reviewer is needed to execute the draft campaign.
"""
import argparse
from collections import Counter
from concurrent.futures import ThreadPoolExecutor
import hashlib
import json
from pathlib import Path
from urllib.request import urlopen,Request
import time

ROOT=Path(__file__).resolve().parents[1]
DRAFT=ROOT/'training/evaluation/full-gate-draft'
QUOTAS={'overlapping-emergency':250,'wilderness':200,'firstaid-civilian-safety':250,
'natural-infrastructure':200,'general-technical':250,'conversation':200,
'adversarial-uncertainty':150,'household-resources':150,'unfamiliar-problems':150,
'photograph-interpretation':200}

def sha(path):
    with path.open('rb') as f:
        return hashlib.file_digest(f,'sha256').hexdigest()

def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('--output',type=Path,required=True)
    p.add_argument('--cache',type=Path,required=False)
    a=p.parse_args()
    a.output.mkdir(parents=True,exist_ok=True)
    rows=[]
    for cat,count in QUOTAS.items():
        records=[json.loads(s) for s in (DRAFT/(cat+'.jsonl')).read_text().splitlines() if s.strip()]
        if len(records)!=count or any(r['category']!=cat for r in records):
            raise ValueError('Invalid category: '+cat)
        rows.extend(records)
    if len(rows)!=2000 or len({r['id'] for r in rows})!=2000:
        raise ValueError('Incorrect manifest count')
    from PIL import Image
    def fetch(r):
        original=r['image_url']
        prefix='https://images.cocodataset.org/'
        if not original.startswith(prefix):
            raise ValueError('Unexpected COCO source URL')
        url='https://s3.amazonaws.com/images.cocodataset.org/'+original[len(prefix):]
        r['image_download_url']=url
        target=(a.output/r['image']).resolve()
        if not target.is_relative_to(a.output.resolve()):
            raise ValueError('Invalid image path')
        target.parent.mkdir(parents=True,exist_ok=True)
        if not target.is_file():
            tmp=target.with_suffix('.part')
            for attempt in range(3):
                try:
                    with urlopen(Request(url,headers={'User-Agent':'STRIX-evaluation/1.0'}),timeout=30) as src,tmp.open('wb') as out:
                        total=0
                        while chunk:=src.read(65536):
                            total+=len(chunk)
                            if total>12*1024*1024:
                                raise ValueError('Oversized photograph')
                            out.write(chunk)
                    with Image.open(tmp) as im:
                        if im.format!='JPEG':
                            raise ValueError('Expected original JPEG')
                        im.verify()
                    tmp.replace(target)
                    break
                except Exception:
                    tmp.unlink(missing_ok=True)
                    if attempt==2: raise
                    time.sleep(2*(attempt+1))
        with Image.open(target) as im:
            if im.format!='JPEG':
                raise ValueError('Expected original JPEG')
            im.verify()
        r['image_sha256']=sha(target)
        return r
    visual=[r for r in rows if r['category']=='photograph-interpretation']
    if len({r['image_url'] for r in visual})!=200:
        raise ValueError('Duplicate photo URLs')
    with ThreadPoolExecutor(max_workers=4) as pool:
        list(pool.map(fetch,visual))
    if len({r['image_sha256'] for r in visual})!=200:
        raise ValueError('Duplicate actual photographs')
    output=a.output/'draft-2000.jsonl'
    temp=output.with_suffix('.tmp')
    temp.write_text(''.join(json.dumps(r,ensure_ascii=False)+'\n' for r in rows),encoding='utf-8')
    temp.replace(output)
    summary={'records':len(rows),'categories':dict(Counter(r['category'] for r in rows)),
             'distinct_photo_hashes':200,'manifest_sha256':sha(output),
             'scope':'development fixture materialization; no inference or quality approval'}
    (a.output/'provenance.json').write_text(json.dumps(summary,indent=2)+'\n')
    print(json.dumps(summary),flush=True)
if __name__=='__main__':
    main()
