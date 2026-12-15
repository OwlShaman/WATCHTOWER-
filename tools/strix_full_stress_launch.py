"""Launch all 2,000 held-out cases on already provisioned local CPU hardware.

No cloud resources, downloads, subprocess detachment, or paid compute.
Runs a fixed number of resumable shards in a single foreground invocation.
Each worker writes a separate journal. Resume with identical arguments and
candidate. An execution summary is not independent response-quality approval.
"""
import argparse
from concurrent.futures import ThreadPoolExecutor, as_completed
from collections import Counter
import importlib.metadata
import json
import os
from pathlib import Path
import subprocess
import sys
from strix_full_gate_manifest import validate
from strix_gemma_batch import PINNED_SIZE,PINNED_SHA,file_sha,digest

ROOT=Path(__file__).resolve().parents[1]
RUNNER=ROOT/'tools/strix_full_stress_run.py'

def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('--manifest',type=Path,required=True)
    p.add_argument('--model',type=Path,required=True)
    p.add_argument('--output-dir',type=Path,required=True)
    p.add_argument('--shards',type=int,default=80)
    p.add_argument('--draft-campaign',action='store_true')
    p.add_argument('--prepared-prompts',type=Path)
    p.add_argument('--start-shard',type=int,default=0)
    p.add_argument('--shard-count',type=int)
    p.add_argument('--workers',type=int,default=1)
    a=p.parse_args()
    if not 1<=a.workers<=a.shards<=2000:
        raise ValueError('Invalid worker/shard count')
    count=a.shards-a.start_shard if a.shard_count is None else a.shard_count
    if not 0<=a.start_shard<a.shards or not 1<=count<=a.shards-a.start_shard:
        raise ValueError('Invalid shard wave')
    cases,summary=validate(a.manifest.resolve(),ROOT/'training/evaluation',draft=a.draft_campaign)
    print(json.dumps(summary),flush=True)
    if a.model.stat().st_size!=PINNED_SIZE or file_sha(a.model)!=PINNED_SHA:
        raise ValueError('Installed model integrity check failed')
    if importlib.metadata.version('litert-lm-api')!='0.20.1':
        raise ValueError('Install the pinned runtime before running')
    a.output_dir.mkdir(parents=True,exist_ok=True)
    out=a.output_dir.resolve()
    # Workers are explicit so the operator can account for actual RAM capacity.
    # Fixed shards, independent journals, and a single candidate fingerprint
    # prevent partial executions or retries from being counted twice.
    def launch(i):
        cmd=[sys.executable,str(RUNNER),'--manifest',str(a.manifest.resolve()),
             '--model',str(a.model.resolve()),'--output-dir',str(out),
             '--shards',str(a.shards),'--shard',str(i),'--retry-errors']
        if a.draft_campaign:
            cmd.append('--draft-campaign')
        if a.prepared_prompts:
            cmd.extend(['--prepared-prompts',str(a.prepared_prompts.resolve())])
        with (out/('shard-%04d.log'%i)).open('a',encoding='utf-8') as log:
            return subprocess.run(cmd,cwd=ROOT,stdout=log,stderr=subprocess.STDOUT,
                                  env={**os.environ,'HF_HUB_OFFLINE':'1'}).returncode
    exits={}
    with ThreadPoolExecutor(max_workers=a.workers) as pool:
        futures={pool.submit(launch,i):i for i in range(a.start_shard,a.start_shard+count)}
        for f in as_completed(futures):
            i=futures[f]
            exits[i]=f.result()
            print(json.dumps({'shard':i,'exit':exits[i]}),flush=True)
    all_results={}
    fingerprints=set()
    for i in range(a.shards):
        journal=out/('shard-%04d.jsonl'%i)
        if not journal.exists():
            continue
        expected={c['id']:c for c in cases[i::a.shards]}
        latest={}
        for line in journal.read_text(encoding='utf-8').splitlines():
            r=json.loads(line)
            c=expected.get(r['id'])
            if not c or r['input_sha256']!=c['input_sha256']:
                raise ValueError('Unexpected result identity/input')
            if r['candidate']['manifest_sha256']!=summary['manifest_sha256']:
                raise ValueError('Manifest changed')
            if r['fingerprint']!=digest(r['candidate']):
                raise ValueError('Invalid candidate fingerprint')
            fingerprints.add(r['fingerprint'])
            if r['status']=='response':
                if [t['question'] for t in r['turns']]!=c['turns'] or any(
                    not isinstance(t.get('answer'),str) or not t['answer'].strip() for t in r['turns']):
                    raise ValueError('Incomplete actual response record')
            elif r['status']!='runtime_error':
                raise ValueError('Invalid execution status')
            latest[r['id']]=r
        if set(all_results)&set(latest):
            raise ValueError('Duplicate case across shards')
        all_results.update(latest)
    if len(fingerprints)>1:
        raise ValueError('Mixed candidate fingerprints; cannot combine results')
    counts=Counter(r['status'] for r in all_results.values())
    result={'target':2000,'unique_recorded':len(all_results),
            'actual_response_count':counts['response'],'runtime_errors':counts['runtime_error'],
            'missing':2000-len(all_results),'worker_exit_codes':exits,
            'fingerprint':next(iter(fingerprints),None),'quality_approved':0,
            'formal_gate_passed':False,'android_verified':False,'draft_campaign':a.draft_campaign,
            'wave_start':a.start_shard,'wave_shards':count}
    (out/'execution-summary.json').write_text(json.dumps(result,indent=2)+'\n',encoding='utf-8')
    print(json.dumps(result,indent=2),flush=True)
    assigned_wave={c['id'] for i in range(a.start_shard,a.start_shard+count) for c in cases[i::a.shards]}
    wave_ok=all(all_results.get(i,{}).get('status')=='response' for i in assigned_wave)
    return int(not wave_ok or any(exits.values()))

if __name__=='__main__':
    raise SystemExit(main())
