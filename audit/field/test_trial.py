"""Synthetic contract checks only. Never create review keys or approval files."""
import json, sys, tempfile, unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[2]/'validation/field'))
import trial as t
from attestation import audit

class Contract(unittest.TestCase):
    def test_separation(self):
        with tempfile.TemporaryDirectory() as d:
            base=Path(d)
            src,registry,sealed,captures,scores=[base/x for x in ('src','registry','sealed','captured','scores')]
            captures.mkdir()
            x=dict(author='fixture',origin='human',reference='fixture',scopes=['memory'],rubric='fixture',
                   turns=['Sample 1 with many words in a long sequence of text for verifying the screening step before this mock evaluation begins','Next'])
            src.write_bytes(t.encode(x)*2+t.encode(dict(x,turns=[x['turns'][0].replace('1','4')]))+t.encode(dict(x,turns=[x['turns'][0]+' here','Next'])))
            manifest=t.seal('a'*64,src,registry,sealed)
            self.assertEqual(manifest['counts']['unique'],1)
            self.assertEqual(t.seal('b'*64,src,registry,base/'again')['counts'].get('unique',0),0)
            p=sealed/'000000.jsonl'
            data=json.loads(p.read_bytes())
            self.assertEqual(set(data),{'turns','id'})
            responses=[dict(id=data['id'],turn=i,echo=text,history=i,webview='mock',answer='fixture',settled='fixture',first_ms=1,elapsed_ms=2) for i,text in enumerate(data['turns'])]
            def emit(file,rows):file.write_bytes(b''.join(map(t.encode,rows)))
            target=captures/p.name
            emit(target,reversed(responses))
            with self.assertRaises(ValueError):t.validate(p,target)
            emit(target,responses)
            grades=[dict(id=data['id'],turn=i,evaluator='second',response_sha256=t.digest(t.encode(r)),reason='fixture',
                         cause='mock',severity='major',scores=dict.fromkeys(t.AXES,1)) for i,r in enumerate(responses)]
            emit(scores,grades)
            self.assertEqual(t.grade(sealed,captures,scores,base/'out')['worst_per_scenario'],{'major':1})
            for i,bad in enumerate([dict(evaluator='fixture'),dict(response_sha256='c'*64),dict(severity='none'),dict(scores=dict.fromkeys(t.AXES,0))]):
                emit(scores,[grades[0],dict(grades[1],**bad)])
                with self.assertRaises(ValueError):t.grade(sealed,captures,scores,base/str(i))
            emit(scores,grades[:1])
            with self.assertRaises(ValueError):t.grade(sealed,captures,scores,base/'partial')
            p.write_bytes(b'')
            with self.assertRaises(ValueError):t.grade(sealed,captures,scores,base/'tampered')

    def test_block(self):
        rounds=[dict(unique=1000000,executed=1000000,graded=1000000,physical=2,human_authored=1,critical=0,major=0,
                     coverage=dict.fromkeys(t.SCOPES,1),graded_axes=list(t.AXES),
                     **{k:t.digest((k+str(i)).encode()) for k in 'candidate manifest apk transcripts findings device_record deduplication scores instrumentation'.split()}) for i in range(2)]
        a=dict(clinical_reviewer='fixture',credential_verification='fixture',calibration_sha256='b'*64,
               rounds=rounds,**dict.fromkeys('separate_authors sealed_before_use no_leakage cross_round_semantic_review clinician_verified_grader physical_offline_retest all_failures_adjudicated'.split(),True),
               **dict.fromkeys('open_critical open_major unresolved_grade_disputes unreviewed_medical cross_round_overlap'.split(),0))
        report=dict(reviewer='another',candidate=rounds[1]['candidate'],field_audit=a)
        audit(report)
        for bad in [dict(open_critical=1),dict(physical_offline_retest=False),dict(rounds=rounds[:1]),dict(rounds=rounds[:1]*2),
                    dict(clinical_reviewer='another'),dict(rounds=[dict(rounds[0],unique=999999,executed=999999,graded=999999),rounds[1]]),
                    dict(rounds=[rounds[0],dict(rounds[1],human_authored=0)])]:
            with self.assertRaises(ValueError):audit(dict(report,field_audit=dict(a,**bad)))
if __name__=='__main__':unittest.main()
