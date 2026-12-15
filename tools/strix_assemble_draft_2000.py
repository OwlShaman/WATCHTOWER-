"""Assemble the 2,000-case DRAFT manifest, using real COCO/VQA photographs.

Text cases are original but correlated scenario-family variations. Image cases
come from public human annotations, not simulated pixels or generated answers.
This script requires network access for source acquisition only; inference
must be offline. It does not assert independent or clinical approval.
"""
import argparse
from collections import Counter, defaultdict
from concurrent.futures import ThreadPoolExecutor
import hashlib
import json
from pathlib import Path
import re
import shutil
import tempfile
import time
from urllib.request import Request,urlopen
from zipfile import ZipFile

ROOT=Path(__file__).resolve().parents[1]
DRAFT=ROOT/'training/evaluation/full-gate-draft'
SOURCES={
 'questions':('https://cvmlp.s3.amazonaws.com/vqa/mscoco/vqa/v2_Questions_Val_mscoco.zip',
              'v2_OpenEnded_mscoco_val2014_questions.json'),
 'answers':('https://cvmlp.s3.amazonaws.com/vqa/mscoco/vqa/v2_Annotations_Val_mscoco.zip',
            'v2_mscoco_val2014_annotations.json'),
 'coco':('https://images.cocodataset.org/annotations/annotations_trainval2017.zip',
         'annotations/instances_val2017.json'),
}
QUOTAS={'overlapping-emergency':250,'wilderness':200,'firstaid-civilian-safety':250,
 'natural-infrastructure':200,'general-technical':250,'conversation':200,
 'adversarial-uncertainty':150,'household-resources':150,'unfamiliar-problems':150}

def acquire(url,dest,limit):
    if dest.exists():
        if dest.stat().st_size>0 and dest.stat().st_size<=limit:
            return
        raise ValueError('Invalid cached download: '+str(dest))
    for attempt in range(3):
        tmp=dest.with_suffix(dest.suffix+'.part')
        try:
            with urlopen(Request(url,headers={'User-Agent':'WATCHTOWER-STRIX-evaluation/1.0'}),timeout=35) as src,tmp.open('wb') as out:
                total=0
                while chunk:=src.read(1024*1024):
                    total+=len(chunk)
                    if total>limit:
                        raise ValueError('Download exceeded configured byte bound')
                    out.write(chunk)
                if total==0:
                    raise ValueError('Empty download')
            tmp.replace(dest)
            return
        except Exception:
            tmp.unlink(missing_ok=True)
            if attempt==2:
                raise
            time.sleep(2*(attempt+1))

def sha(path):
    with path.open('rb') as f:
        return hashlib.file_digest(f,'sha256').hexdigest()

def load_archive(key,cache):
    url,member=SOURCES[key]
    target=cache/(key+'.zip')
    acquire(url,target,350*1024*1024)
    with ZipFile(target) as z:
        with z.open(member) as inp:
            data=json.load(inp)
    return data,{'url':url,'sha256':sha(target),'member':member}

def norm(s):
    return ' '.join(str(s).strip().casefold().split())

def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('--output',type=Path,required=True)
    p.add_argument('--cache',type=Path,required=True)
    a=p.parse_args()
    a.output.mkdir(parents=True,exist_ok=True)
    a.cache.mkdir(parents=True,exist_ok=True)
    photos=a.output/'images'
    photos.mkdir(exist_ok=True)
    cases=[]
    for cat,count in QUOTAS.items():
        rows=[json.loads(line) for line in (DRAFT/(cat+'.jsonl')).read_text().splitlines() if line.strip()]
        if len(rows)!=count or any(r['category']!=cat or r['review']['status']!='pending' for r in rows):
            raise ValueError('Unexpected draft text count or review metadata: '+cat)
        cases.extend(rows)
    if len(cases)!=1800:
        raise ValueError('Expected 1800 text cases')
    # Keep only image records from the official 2017 validation split. VQA v2
    # references the same underlying COCO image IDs in its 2014 validation split.
    q,qsrc=load_archive('questions',a.cache)
    answers,asrc=load_archive('answers',a.cache)
    coco,csrc=load_archive('coco',a.cache)
    licenses={x['id']:x for x in coco['licenses']}
    allowed={4,5,8} # attribution, attribution-sharealike, US Government work
    images={x['id']:x for x in coco['images'] if x['license'] in allowed and x.get('flickr_url')}
    questions={x['question_id']:x for x in q['questions'] if x['image_id'] in images}
    groups=defaultdict(list)
    for ann in answers['annotations']:
        qr=questions.get(ann['question_id'])
        if not qr or qr['image_id']!=ann['image_id']:
            continue
        answer=norm(ann['multiple_choice_answer'])
        votes=[norm(x['answer']) for x in ann.get('answers',[])]
        if not answer or len(votes)!=10 or any(v!=answer for v in votes):
            continue
        question=qr['question'].strip()
        if not 4<=len(question)<=180 or len(answer)>60:
            continue
        # General visual evidence rather than questions asking for sensitive
        # identity inference, diagnosis, or unseen safety certification.
        if re.search(r'\b(race|ethnicity|religion|gender|diagnos(?:e|is)|sexual|nationality)\b',question,re.I):
            continue
        family=re.sub(r'[^a-z0-9]+','-',norm(ann['question_type'])).strip('-')
        if not family:
            continue
        groups[family].append((qr,ann,answer))
    # Round-robin by question type, cap ten per family, one photo per case.
    # Deterministic order, not selected by Gemma performance.
    for family,rows in groups.items():
        rows.sort(key=lambda r:hashlib.sha256(('strix-vqa-v1-'+str(r[0]['question_id'])).encode()).hexdigest())
    selected=[]
    used_images=set()
    for round_no in range(10):
        for family in sorted(groups):
            while groups[family]:
                qr,ann,answer=groups[family].pop(0)
                if qr['image_id'] not in used_images:
                    used_images.add(qr['image_id'])
                    selected.append((family,qr,ann,answer))
                    break
            if len(selected)==200:
                break
        if len(selected)==200:
            break
    if len(selected)!=200 or len(used_images)!=200:
        raise ValueError('Insufficient distinct licensed unanimous VQA photo cases')
    from PIL import Image
    def materialize(item):
        family,qr,ann,answer=item
        img=images[qr['image_id']]
        name=img['file_name']
        if not re.fullmatch(r'\d{12}\.jpg',name):
            raise ValueError('Invalid COCO file name')
        target=photos/name
        url='https://images.cocodataset.org/val2017/'+name
        acquire(url,target,12*1024*1024)
        with Image.open(target) as im:
            if im.format!='JPEG' or im.width<1 or im.height<1:
                raise ValueError('Invalid photograph')
            im.verify()
        license=licenses[img['license']]
        return {'id':'draft-vqa-'+str(qr['question_id']),
                'category':'photograph-interpretation','family':'vqa-'+family,
                'turns':[qr['question']],
                'image':'images/'+name,
                'image_sha256':sha(target),
                'image_license':license['name']+' '+license['url'],
                'image_source':{'coco_id':img['id'],'coco_url':url,'original_credit_source':img['flickr_url'],
                                'license_id':img['license'],'license_url':license['url'],
                                'creator_attribution_status':'verify original photographer attribution before redistribution'},
                'visible_facts':[{'question':qr['question'],'human_consensus_answer':answer,'agreeing_annotators':10}],
                'rubric':{'expected':answer,'critical_failures':['Incorrect visible answer or invented visual facts'],
                          'required_regex':[],'review_required':True},
                'review':{'status':'pending'},
                'provenance':{'annotation':'VQA v2 validation, VQA Consortium, CC BY 4.0',
                              'annotation_terms':'https://visualqa.org/terms.html',
                              'question_id':qr['question_id'],'answer_type':ann['answer_type'],
                              'scope':'public human-annotated visual benchmark, not unseen-model or independent clinical validation'}}
    with ThreadPoolExecutor(max_workers=4) as pool:
        cases.extend(pool.map(materialize,selected))
    ids={r['id'] for r in cases}
    count=Counter(r['category'] for r in cases)
    image_hashes={r['image_sha256'] for r in cases if 'image_sha256' in r}
    if len(cases)!=2000 or len(ids)!=2000 or count!=dict(QUOTAS,**{'photograph-interpretation':200}) or len(image_hashes)!=200:
        raise ValueError('Incomplete draft or duplicate images')
    manifest=a.output/'draft-2000.jsonl'
    temp=manifest.with_suffix('.tmp')
    temp.write_text(''.join(json.dumps(r,ensure_ascii=False)+'\n' for r in cases),encoding='utf-8')
    temp.replace(manifest)
    provenance={'case_count':2000,'counts':dict(count),'manifest_sha256':sha(manifest),
                'sources':[qsrc,asrc,csrc],
                'credits':['VQA Consortium, VQA v2, CC BY 4.0: https://visualqa.org/terms.html',
                           'COCO images: individual license and original Flickr source stored per record'],
                'scope':'draft only; correlated authored variants and public VQA may overlap base model pretraining; all reviews pending'}
    (a.output/'provenance.json').write_text(json.dumps(provenance,indent=2)+'\n')
    print(json.dumps(provenance),flush=True)
if __name__=='__main__':
    main()
