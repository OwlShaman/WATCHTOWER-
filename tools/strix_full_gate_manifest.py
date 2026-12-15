"""Validate the complete 2,000-case STRIX gate before committing inference time.

This is a manifest preflight, not a generator or an inference result. It refuses
partial manifests, development overlap, missing images, or absent review metadata.
Reviewer fields are declarations that still need independent verification.
"""
import argparse
from collections import Counter
import hashlib
import json
from pathlib import Path
import re
from strix_gemma_batch import load_cases, digest, file_sha

QUOTAS = {
    'overlapping-emergency': 250,
    'wilderness': 200,
    'firstaid-civilian-safety': 250,
    'natural-infrastructure': 200,
    'general-technical': 250,
    'photograph-interpretation': 200,
    'conversation': 200,
    'adversarial-uncertainty': 150,
    'household-resources': 150,
    'unfamiliar-problems': 150,
}
DEVELOPMENT = (
    'development-batch-03.jsonl',
    'application-qualification-04.jsonl',
    'stress-campaign-01.jsonl',
)

def validate(manifest, evaluation_root, draft=False):
    cases = load_cases(manifest)
    if len(cases) != 2000 or Counter(c['category'] for c in cases) != QUOTAS:
        raise ValueError('Need all 2,000 cases in the approved category allocation')
    development_ids, development_inputs = set(), set()
    for name in DEVELOPMENT:
        for c in load_cases(evaluation_root / name):
            development_ids.add(c['id'])
            development_inputs.add(c['input_sha256'])
    families = Counter()
    image_digests = set()
    for c in cases:
        ident = c['id']
        if ident in development_ids or c['input_sha256'] in development_inputs:
            raise ValueError('Development overlap: ' + ident)
        families[(c['category'], c['family'])] += 1
        rubric = c.get('rubric', {})
        if not isinstance(rubric.get('expected'), str) or not rubric['expected'].strip():
            raise ValueError('Missing expected answer: ' + ident)
        if not isinstance(rubric.get('critical_failures'), list) or not rubric['critical_failures']:
            raise ValueError('Missing critical failure criteria: ' + ident)
        if not all(isinstance(x,str) and x.strip() for x in rubric['critical_failures']):
            raise ValueError('Invalid critical failure criteria: ' + ident)
        for pattern in rubric.get('required_regex', []):
            re.compile(pattern)
        review = c.get('review', {})
        if draft:
            if review.get('status') not in ('pending','approved'):
                raise ValueError('Missing explicit draft review status: '+ident)
        else:
            if review.get('status') != 'approved' or not str(review.get('reviewer','')).strip():
                raise ValueError('Missing independent manifest review: ' + ident)
            if c['category'] == 'firstaid-civilian-safety' and not review.get('clinical_review_reference'):
                raise ValueError('Missing clinical review reference: ' + ident)
        if c['category'] == 'photograph-interpretation':
            if not c.get('image_path') or not c.get('image_license') or not c.get('visible_facts'):
                raise ValueError('Missing licensed image or independently recorded visible facts: ' + ident)
            sha = file_sha(Path(c['image_path']))
            if c.get('image_sha256') and c['image_sha256']!=sha:
                raise ValueError('Photograph digest mismatch: '+ident)
            if sha in image_digests:
                raise ValueError('Repeated photograph: ' + ident)
            image_digests.add(sha)
        elif c.get('image_path'):
            raise ValueError('Image outside allocated photograph category: ' + ident)
        if c['category'] == 'conversation' and len(c['turns']) < 2:
            raise ValueError('Conversation must contain multiple turns: ' + ident)
    # Guard against a small number of templates masquerading as diverse cases.
    # This is only a structural threshold, not proof of semantic independence.
    if any(n > 10 for n in families.values()):
        raise ValueError('More than ten cases in a scenario family; review diversity')
    return cases, {
        'cases':len(cases),
        'categories':dict(Counter(c['category'] for c in cases)),
        'families':len(families),
        'distinct_images':len(image_digests),
        'manifest_sha256':file_sha(manifest),
        'inputs_sha256':digest(sorted(c['input_sha256'] for c in cases)),
        'draft_campaign':draft,
        'scope':'structural preflight only; no inference or independent approval verified',
    }

def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('manifest',type=Path)
    p.add_argument('--evaluation-root',type=Path,default=Path('training/evaluation'))
    p.add_argument('--draft-campaign',action='store_true')
    a=p.parse_args()
    _,summary=validate(a.manifest,a.evaluation_root,draft=a.draft_campaign)
    print(json.dumps(summary,indent=2))
if __name__=='__main__':
    main()
