"""Execute a complete, pre-reviewed 2,000-case STRIX host inference campaign.

No downloads or cloud provisioning. Supply an already installed exact model,
reviewed manifest with local images, and an authorized local CPU environment.
Each shard writes a durable journal and shares one candidate fingerprint.
This harness evaluates application-generated prompts on a host, not Android.
It never marks response quality, clinical safety, or Android readiness approved.
"""
import argparse
from collections import Counter
import importlib.metadata
import json
import os
from pathlib import Path
import re
import subprocess
import time
from strix_full_gate_manifest import validate
from strix_gemma_batch import (PINNED_SHA,PINNED_SIZE,digest,file_sha,read_journal,append_record)

ROOT=Path(__file__).resolve().parents[1]
RUNTIME=ROOT/'app/src/advanced/java/org/watchtower/alert/StrixAdvancedRuntime.java'
PROMPT_COMPILER=ROOT/'tools/strix_app_prompts.cjs'

def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('--manifest',type=Path,required=True)
    p.add_argument('--model',type=Path)
    p.add_argument('--draft-campaign',action='store_true')
    p.add_argument('--prepare-only',action='store_true')
    p.add_argument('--prepared-prompts',type=Path)
    p.add_argument('--output-dir',type=Path,required=True)
    p.add_argument('--shards',type=int,default=1)
    p.add_argument('--shard',type=int,default=0)
    p.add_argument('--retry-errors',action='store_true')
    p.add_argument('--preflight-only',action='store_true')
    a=p.parse_args()
    if not 1<=a.shards<=2000 or not 0<=a.shard<a.shards:
        raise ValueError('Invalid shard')
    cases, summary=validate(a.manifest.resolve(),ROOT/'training/evaluation',draft=a.draft_campaign)
    print(json.dumps(summary),flush=True)
    if a.preflight_only:
        return 0
    def git(*args):
        return subprocess.check_output(['git',*args],cwd=ROOT,text=True).strip()
    if git('status','--porcelain','--untracked-files=no'):
        raise ValueError('Tracked candidate files have uncommitted changes')
    commit=git('rev-parse','HEAD')
    match=re.search(r'private static final String SYSTEM\s*=\s*(.*?);',RUNTIME.read_text(),re.S)
    if not match:
        raise ValueError('Cannot extract Android system prompt')
    system=''.join(json.loads(x) for x in re.findall(r'"(?:\\.|[^"\\])*"',match.group(1)))
    # Compile every case against the same candidate, so shards share a fingerprint.
    # This produces application prompts only, never fabricated model answers.
    prep_identity={'commit':commit,'manifest_sha256':summary['manifest_sha256'],
                   'compiler_sha256':file_sha(PROMPT_COMPILER),'draft_campaign':a.draft_campaign}
    if a.prepared_prompts:
        prepared=a.prepared_prompts.resolve()
        if json.loads(prepared.with_suffix('.identity.json').read_text())!={
                **prep_identity,'file_sha256':file_sha(prepared)}:
            raise ValueError('Prepared prompts do not match current candidate and manifest')
        data=prepared.read_text(encoding='utf-8')
    else:
        data=subprocess.check_output(['node',str(PROMPT_COMPILER),str(a.manifest.resolve())],cwd=ROOT,text=True)
    rows=[json.loads(line) for line in data.splitlines() if line.strip()]
    prompts={r['id']:r['turns'] for r in rows}
    if len(rows)!=2000 or len(prompts)!=2000 or set(prompts)!={c['id'] for c in cases}:
        raise ValueError('Incomplete or duplicate compiled prompts')
    for c in cases:
        turns=prompts[c['id']]
        if [t['question'] for t in turns]!=c['turns'] or any(not 0<len(t['prompt'])<=6200 for t in turns):
            raise ValueError('Invalid compiled prompt: '+c['id'])
    if a.prepare_only:
        a.output_dir.mkdir(parents=True,exist_ok=True)
        prepared=a.output_dir/'compiled-prompts.jsonl'
        prepared.write_text(data,encoding='utf-8')
        prepared.with_suffix('.identity.json').write_text(json.dumps({
            **prep_identity,'file_sha256':file_sha(prepared)},indent=2)+'\n',encoding='utf-8')
        print(json.dumps({'prepared':len(rows),'scope':'prompts only, no inference'}),flush=True)
        return 0
    if a.model is None:
        p.error('--model is required for actual inference')
    model=a.model.resolve()
    if model.stat().st_size!=PINNED_SIZE or file_sha(model)!=PINNED_SHA:
        raise ValueError('Incorrect installed model')
    import litert_lm
    runtime_version=importlib.metadata.version('litert-lm-api')
    if runtime_version!='0.20.1':
        raise ValueError('Expected pinned host runtime 0.20.1')
    metadata={
        'commit':commit,'model_sha256':PINNED_SHA,'adapter':'none (pretrained model)',
        'runtime':runtime_version,'system':system,'android_runtime_sha256':file_sha(RUNTIME),
        'manifest_sha256':summary['manifest_sha256'],'inputs_sha256':summary['inputs_sha256'],
        'prompts_sha256':digest(rows),'compiler_sha256':file_sha(PROMPT_COMPILER),
        'runner_sha256':file_sha(Path(__file__)),'backend':'host Linux CPU',
        'tokens':512,'draft_campaign':a.draft_campaign,
        'scope':'host 2000-case draft' if a.draft_campaign else 'host 2000-case reviewed manifest',
        'limitation':'DOM shim; no Android certification or quality approval',
        'shards':a.shards
    }
    fingerprint=digest(metadata)
    selected=cases[a.shard::a.shards]
    a.output_dir.mkdir(parents=True,exist_ok=True)
    journal=a.output_dir/('shard-%04d.jsonl'%a.shard)
    latest=read_journal(journal,fingerprint,selected)
    todo=[c for c in selected if c['id'] not in latest or
          (a.retry_errors and latest[c['id']]['status']=='runtime_error')]
    os.environ['HF_HUB_OFFLINE']='1'
    with journal.open('a',encoding='utf-8') as out:
        for visual in (False,True):
            subset=[c for c in todo if bool(c.get('image_path'))==visual]
            if not subset:
                continue
            kwargs={'backend':litert_lm.Backend.CPU()}
            if visual:
                kwargs['vision_backend']=litert_lm.Backend.CPU()
            with litert_lm.Engine(str(model),**kwargs) as engine:
                for c in subset:
                    r={'id':c['id'],'category':c['category'],'family':c['family'],
                       'input_sha256':c['input_sha256'],'fingerprint':fingerprint,
                       'candidate':metadata,'assessment':'pending independent review','turns':[]}
                    started=time.monotonic()
                    try:
                        for i,t in enumerate(prompts[c['id']]):
                            begin=time.monotonic()
                            message=t['prompt']
                            if visual and i==len(c['turns'])-1:
                                message=litert_lm.Contents.of(message,litert_lm.Content.ImageFile(absolute_path=c['image_path']))
                            with engine.create_conversation(messages=[litert_lm.Message.system(system)],
                                max_output_tokens=512,thinking_config=litert_lm.ThinkingConfig(
                                    enable_thinking=False,thinking_token_budget=0)) as chat:
                                response=chat.send_message(message)
                            answer=''.join(part.get('text','') for part in response.get('content',[]) if part.get('type')=='text')
                            if not answer.strip():
                                raise RuntimeError('Empty model output')
                            r['turns'].append({**t,'answer':answer,'seconds':time.monotonic()-begin,
                                               'possible_incomplete_ending':not answer.rstrip().rstrip('*"').endswith(('.','!','?'))})
                        r['status']='response'
                    except Exception as exc:
                        r.update(status='runtime_error',error=type(exc).__name__+': '+str(exc))
                    r['seconds']=time.monotonic()-started
                    append_record(out,r)
                    latest[c['id']]=r
                    print(c['id'],r['status'],flush=True)
    counts=Counter(r['status'] for r in latest.values())
    print(json.dumps({'fingerprint':fingerprint,'shard':a.shard,'assigned':len(selected),
                      'unique_recorded':len(latest),'status_counts':dict(counts),
                      'quality_approved':0,'formal_gate_passed':False,'android_verified':False,'draft_campaign':a.draft_campaign}),flush=True)
    return int(len(latest)!=len(selected) or bool(counts['runtime_error']))

if __name__=='__main__':
    raise SystemExit(main())
