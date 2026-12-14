"""Block production unless an independent tester has signed evidence for these exact inputs."""
import hashlib
import json
import os
from pathlib import Path
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0,str(ROOT/'validation'/'field'))
from attestation import audit,clinical_signature
KEY = ROOT / 'review/independent.pem'
CATEGORIES = ('critical', 'resources', 'compound', 'conflicts', 'priorities', 'medical', 'context', 'vision')

def candidate():
    files = [ROOT / name for name in ('build.gradle', 'app/build.gradle', 'settings.gradle', 'gradle.properties', 'audit/field/android.py', 'audit/field/test_trial.py')]
    for folder in ('app/src', 'tests', '.github/workflows', 'validation/field'):
        files.extend(p for p in (ROOT / folder).rglob('*') if p.is_file() and '__pycache__' not in p.parts)
    manifest = [[str(p.relative_to(ROOT)), hashlib.sha256(p.read_bytes()).hexdigest()] for p in sorted(files)]
    return hashlib.sha256(json.dumps(manifest, separators=(',', ':')).encode()).hexdigest()

def check(report, digest):
    if report['candidate'] != digest or not str(report['reviewer']).strip():
        raise ValueError('Wrong candidate or missing reviewer')
    if any(report[k] is not True for k in ('independent', 'previously_unseen', 'android_offline', 'qualified_medical_review')):
        raise ValueError('Missing independent offline Android testing')
    seen = set()
    covered = set()
    for row in report['results']:
        h = row['case_sha256']
        if len(h)!=64 or any(c not in '0123456789abcdef' for c in h) or h in seen:
            raise ValueError('Missing or duplicate case identifier')
        seen.add(h)
        if row['passed'] is not True or row['category'] not in CATEGORIES:
            raise ValueError('Unresolved failure or unknown category')
        covered.add(row['category'])
    if covered != set(CATEGORIES):
        raise ValueError('Incomplete test coverage')

def self_test():
    test = dict(qualified_medical_review=True, independent=True, previously_unseen=True, android_offline=True, reviewer='fixture',
                candidate='fixture', results=[dict(case_sha256=hashlib.sha256(k.encode()).hexdigest(),category=k,passed=True) for k in CATEGORIES])
    check(test,'fixture')
    bad = [dict(test, candidate='old'), dict(test, results=[]), dict(test, results=test['results'][:-1]),
           dict(test, results=test['results']*2), dict(test, independent=False), dict(test, previously_unseen=False),
           dict(test, android_offline=False),dict(test, qualified_medical_review=False)]
    for category in CATEGORIES:
        bad.append(dict(test, results=[dict(r,passed=r['category']!=category) for r in test['results']]))
    for report in bad:
        try:
            check(report,'fixture')
        except ValueError:
            continue
        raise RuntimeError('Invalid report passed')
    print('STRIX gate rejected',len(bad),'invalid reports')

def release():
    subprocess.run(['bash','tests/run.sh'],cwd=ROOT,check=True)
    digest = candidate()
    if not KEY.is_file() or not os.environ.get('STRIX_REVIEW'):
        sys.exit('STRIX RELEASE BLOCKED. Independent signed Android holdout review missing. Candidate '+digest)
    report = Path(os.environ['STRIX_REVIEW']).resolve()
    data = report.read_bytes()
    subprocess.run(['openssl','dgst','-sha256','-verify',str(KEY),'-signature',str(report)+'.sig'],input=data,check=True)
    report_data=json.loads(data)
    check(report_data,digest)
    audit(report_data)
    clinical_signature(ROOT,report,data)
    if candidate()!=digest:
        sys.exit('STRIX RELEASE BLOCKED. Candidate changed during review check.')
    print('Independent STRIX review verified for',digest)

if __name__ == '__main__':
    if sys.argv[1:] == ['--self-test']:
        self_test()
    elif sys.argv[1:] == ['--digest']:
        print(candidate())
    elif sys.argv[1:]:
        sys.exit('Unexpected arguments')
    else:
        release()
