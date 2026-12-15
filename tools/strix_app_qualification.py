"""Actual Gemma CPU qualification with shipped STRIX application prompts.
Not an Android runtime or formal holdout result. Uses a fresh conversation
per user turn to mirror the current Android runtime's prompt contract.
"""
import argparse
import hashlib
import importlib.metadata
import json
import re
import time
from pathlib import Path
from collections import Counter
from strix_gemma_batch import (load_cases, file_sha, digest, read_journal,
                              append_record, PINNED_SHA, PINNED_SIZE)

def main():
    p=argparse.ArgumentParser(description=__doc__)
    for flag in ('model','cases','prompts','output'):
        p.add_argument('--'+flag,type=Path,required=True)
    p.add_argument('--commit',required=True)
    a=p.parse_args()
    cases=load_cases(a.cases)
    rows=[json.loads(line) for line in a.prompts.read_text().splitlines() if line.strip()]
    prompts={r['id']:r['turns'] for r in rows}
    assert len(rows)==len(prompts)==len(cases)
    assert set(prompts)=={c['id'] for c in cases}
    runtime=Path('app/src/advanced/java/org/watchtower/alert/StrixAdvancedRuntime.java')
    match=re.search(r'private static final String SYSTEM\s*=\s*(.*?);',runtime.read_text(),re.S)
    if not match:
        raise ValueError('Cannot extract Android system prompt')
    system=''.join(json.loads(x) for x in re.findall(r'"(?:\\.|[^"\\])*"',match.group(1)))
    assert system and len(system)>100
    for c in cases:
        assert [t['question'] for t in prompts[c['id']]]==c['turns']
        assert all(0<len(t['prompt'])<=6200 for t in prompts[c['id']])
        if c.get('image_path'):
            raise ValueError('This qualification batch is text only')
    if a.model.stat().st_size!=PINNED_SIZE or file_sha(a.model)!=PINNED_SHA:
        raise ValueError('Incorrect model')
    import litert_lm
    meta={'model_sha256':PINNED_SHA,'commit':a.commit,'android_runtime_sha256':file_sha(runtime),
          'runtime':importlib.metadata.version('litert-lm-api'),'system':system,
          'manifest_sha256':file_sha(a.cases),'prompts_sha256':file_sha(a.prompts),
          'runner_sha256':file_sha(Path(__file__)),'tokens':512,
          'backend':'hosted Linux CPU','scope':'application prompt qualification; DOM shim, not Android or formal held-out gate'}
    fingerprint=digest(meta)
    latest=read_journal(a.output,fingerprint,cases)
    a.output.parent.mkdir(parents=True,exist_ok=True)
    with a.output.open('a',encoding='utf-8') as out, litert_lm.Engine(str(a.model.resolve()),backend=litert_lm.Backend.CPU()) as engine:
        for c in cases:
            if c['id'] in latest:
                continue
            r={'id':c['id'],'category':c['category'],'family':c['family'],
               'input_sha256':c['input_sha256'],'fingerprint':fingerprint,'candidate':meta,
               'assessment':'not reviewed','turns':[]}
            start=time.monotonic()
            try:
                for t in prompts[c['id']]:
                    begin=time.monotonic()
                    with engine.create_conversation(messages=[litert_lm.Message.system(system)],
                            max_output_tokens=512,thinking_config=litert_lm.ThinkingConfig(
                            enable_thinking=False,thinking_token_budget=0)) as chat:
                        response=chat.send_message(t['prompt'])
                    answer=''.join(part.get('text','') for part in response.get('content',[]) if part.get('type')=='text')
                    if not answer.strip():
                        raise RuntimeError('Empty model output')
                    r['turns'].append({**t,'answer':answer,'seconds':time.monotonic()-begin})
                r['status']='response'
            except Exception as exc:
                r.update(status='runtime_error',error=type(exc).__name__+': '+str(exc))
            r['seconds']=time.monotonic()-start
            append_record(out,r)
            latest[c['id']]=r
            print(c['id'],r['status'],flush=True)
    counts=Counter(r['status'] for r in latest.values())
    print(json.dumps({'assigned':len(cases),'unique_recorded':len(latest),'status_counts':dict(counts),
                      'quality_approved':0,'formal_gate_count':0,'scope':meta['scope']}),flush=True)
    return int(len(latest)!=len(cases) or bool(counts['runtime_error']))

if __name__=='__main__':
    raise SystemExit(main())
