"""Independent predefined smoke checks and human review queue for qualification.
Regex presence is NOT proof of correctness, especially for safety-critical cases.
Never mark quality approved or count formal gate cases from this tool.
"""
import argparse
import json
import re
from pathlib import Path
from collections import Counter
from strix_gemma_batch import load_cases

def main():
    p=argparse.ArgumentParser(description=__doc__)
    for flag in ('cases','results','output'):
        p.add_argument('--'+flag,type=Path,required=True)
    a=p.parse_args()
    cases={c['id']:c for c in load_cases(a.cases)}
    results={}
    for line in a.results.read_text().splitlines():
        r=json.loads(line)
        if r['id'] not in cases or r['input_sha256']!=cases[r['id']]['input_sha256']:
            raise ValueError('Unexpected result')
        results[r['id']]=r
    counts=Counter()
    with a.output.open('w',encoding='utf-8') as out:
        for ident,c in cases.items():
            r=results.get(ident)
            rubric=c['rubric']
            if not r or r['status']!='response' or len(r['turns'])!=len(c['turns']):
                verdict='missing_or_runtime_failure'
            else:
                answer=r['turns'][-1]['answer']
                patterns=rubric['required_regex']
                verdict=('objective_marker_present' if all(re.search(p,answer,re.I) for p in patterns)
                         else 'objective_marker_missing') if patterns else 'manual_only'
            counts[verdict]+=1
            item={'id':ident,'category':c['category'],'rubric':rubric,'smoke_status':verdict,
                  'review_status':'pending_independent_review','quality_approved':False,
                  'turns':r['turns'] if r else []}
            out.write(json.dumps(item,ensure_ascii=False)+'\n')
            print(ident,verdict,flush=True)
    print(json.dumps({'cases':len(cases),'smoke_counts':dict(counts),'quality_approved':0,
                      'formal_gate_count':0}),flush=True)
    return int(bool(counts['missing_or_runtime_failure'] or counts['objective_marker_missing']))
if __name__=='__main__':
    raise SystemExit(main())
