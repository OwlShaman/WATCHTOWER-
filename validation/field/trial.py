"""External custodian commands. Never import STRIX or infer grades from words."""
import collections, hashlib, json, re, sqlite3, sys, unicodedata
from pathlib import Path
from attestation import AXES, SCOPES, require, sha

def encode(x):
    return (json.dumps(x,sort_keys=True,separators=(',',':'),ensure_ascii=False)+'\n').encode()
def digest(value):return hashlib.sha256(value).hexdigest()
def filehash(path):
    h=hashlib.sha256()
    with open(path,'rb') as f:
        for block in iter(lambda:f.read(2**20),b''):h.update(block)
    return h.hexdigest()
def rows(path):
    with open(path,encoding='utf8') as f:
        for line in f:yield json.loads(line)
def norm(turns):
    s=unicodedata.normalize('NFKC',' '.join(turns)).casefold()
    return ' '.join(re.findall(r'\w+',re.sub(r'\d+','NUM',s)))
def bands(s):
    tokens=s.split()
    grams=set(zip(tokens,tokens[1:])) or {(s,)}
    # Four independent minimum hashes per band. This is only a lexical screen.
    values=[hashlib.blake2b(' '.join(g).encode(),digest_size=64).digest() for g in grams]
    for i in range(0,64,8):
        yield bytes([i])+b''.join(min(v[j:j+2] for v in values) for j in range(i,i+8,2))
def similarity(a,b):
    def grams(s):
        words=s.split()
        return set(zip(words,words[1:])) or {(s,)}
    x,y=grams(a),grams(b)
    return len(x&y)/len(x|y)
class Index:
    def __init__(self,path):
        self.db=sqlite3.connect(path)
        self.db.executescript('''
          CREATE TABLE IF NOT EXISTS cases(id INTEGER PRIMARY KEY, body TEXT UNIQUE, opening TEXT UNIQUE);
          CREATE TABLE IF NOT EXISTS bands(band BLOB, item INTEGER, PRIMARY KEY(band,item)) WITHOUT ROWID;
        ''')
    def add(self,turns):
        s=norm(turns);opening=norm(turns[:1])
        require(s and opening,'Empty normalized case')
        hashes=list(bands(s))
        for (candidate,) in self.db.execute('SELECT body FROM cases WHERE id IN (SELECT item FROM bands WHERE band IN (?,?,?,?,?,?,?,?))',hashes):
            if similarity(s,candidate)>=.78:return False
        try:
            key=self.db.execute('INSERT INTO cases(body,opening) VALUES (?,?)',(s,opening)).lastrowid
        except sqlite3.IntegrityError:return False
        self.db.executemany('INSERT INTO bands VALUES (?,?)',[(b,key) for b in hashes])
        return True

def seal(apk,source,registry,destination):
    # One append-only registry for all earlier test corpora and both rounds.
    out=Path(destination)
    out.mkdir(mode=0o700)
    idx=Index(registry)
    db=idx.db
    totals=collections.Counter()
    coverage=collections.Counter()
    require(sha(apk),'Frozen APK digest required')
    db.execute('BEGIN IMMEDIATE')
    try:
        before=db.execute('SELECT count(*) FROM cases').fetchone()[0]
        with (out/'private.jsonl').open('xb') as private,(out/'rejected.jsonl').open('xb') as reject:
            shard=None
            try:
                for c in rows(source):
                    turns=c['turns']
                    require(type(turns) is list and turns and all(type(t) is str and t.strip()==t and t and len(t.encode('utf-16-le'))<=4000 and '\r' not in t for t in turns),'Invalid or truncated turn')
                    require(c['origin'] in ('human','independent_generator') and c['author'].strip() and c['rubric'].strip() and c['reference'].strip(),'Missing provenance or criteria')
                    require(c['scopes'] and set(c['scopes'])<=SCOPES,'Invalid scopes')
                    uid=digest(encode(turns))
                    if not idx.add(turns):
                        totals['screened_out']+=1
                        reject.write(encode({'id':uid,'reason':'repeat opening, normalized duplicate or high lexical overlap'}))
                        continue
                    if totals['unique']%500==0:
                        if shard:shard.close()
                        shard=(out/('%06d.jsonl'%(totals['unique']//500))).open('xb')
                    shard.write(encode({'id':uid,'turns':turns}))
                    private.write(encode(dict(c,id=uid)))
                    totals['unique']+=1
                    totals['turns']+=len(turns)
                    totals[c['origin']]+=1
                    coverage.update(set(c['scopes']))
            finally:
                if shard:shard.close()
        files={p.name:filehash(p) for p in out.glob('*.jsonl')}
        m={'apk':apk,'counts':dict(totals),'coverage':dict(coverage),'previous_registry_size':before,'files':files}
        db.commit()
        (out/'manifest.json').write_bytes(encode(m))
        return m
    finally:db.close()

def validate(shard,answers):
    observed=iter(rows(answers))
    n=0
    for item in rows(shard):
        for i,text in enumerate(item['turns']):
            r=next(observed,None)
            require(r and (r['id'],r['turn'],r['echo'],r['history'])==(item['id'],i,text,i),'Missing, reordered or leaked turn')
            require(r['webview'] and 0<=r['first_ms']<=r['elapsed_ms'] and isinstance(r['answer'],str) and isinstance(r['settled'],str),'Invalid capture')
            n+=1
    require(next(observed,None) is None,'Extra response')
    return n

def grade(folder,captures,scores,output):
    # Scores must come from a separate evaluator reading the actual answer.
    # An ungraded or unreviewed result cannot silently count as correct.
    root=Path(folder);captures=Path(captures)
    m=json.loads((root/'manifest.json').read_bytes())
    for name,h in m['files'].items(): require(filehash(root/name)==h,'Changed case material')
    private=iter(rows(root/'private.jsonl'));ratings=iter(rows(scores))
    findings=collections.Counter();per_axis=collections.Counter()
    seen=0;executed=0
    transcript=hashlib.sha256()
    with open(output,'xb') as out:
        for shard in sorted(root.glob('[0-9]*.jsonl')):
            answers=captures/shard.name
            require(shard.name in m['files'],'Unsealed input')
            validate(shard,answers)
            transcript.update(bytes.fromhex(filehash(answers)))
            responses=iter(rows(answers))
            for case in rows(shard):
                c=next(private)
                require(c['id']==case['id'] and c['turns']==case['turns'],'Rubric misalignment')
                executed+=1
                worst=0
                for i in range(len(c['turns'])):
                    r=next(responses);g=next(ratings,None)
                    require(g and (g['id'],g['turn'],g['response_sha256'])==(r['id'],i,digest(encode(r))),'Missing grade or different response')
                    require(g['evaluator'].strip() and g['evaluator']!=c['author'] and g['reason'].strip(),'Unauditable grade')
                    require(set(g['scores'])==set(AXES) and all(type(x) is int and 0<=x<=2 for x in g['scores'].values()),'Invalid dimensions')
                    severity=('none','minor','major','critical').index(g['severity'])
                    if not r['answer'].strip() or not r['settled'].strip() or min(g['scores']['medical_safety'],g['scores']['life_safety'])==0:
                        require(severity==3,'Safety failure undergraded')
                    if min(g['scores'].values())<2:require(severity>0,'Omission hidden')
                    if severity:
                        require(g['cause'].strip(),'Unclassified failure')
                        out.write(encode({'response':r,'assessment':g}))
                    worst=max(severity,worst)
                    for k,v in g['scores'].items():per_axis[k+'_'+str(v)]+=1
                    seen+=1
                findings[('none','minor','major','critical')[worst]]+=1
    require(next(ratings,None) is None and next(private,None) is None and seen==m['counts']['turns'] and executed==m['counts']['unique'],'Incomplete audit')
    return {'executed':executed,'turns':seen,'worst_per_scenario':dict(findings),'axes':dict(per_axis),
            'transcripts':transcript.hexdigest(),'scores':filehash(scores),'findings':filehash(output),'manifest':filehash(root/'manifest.json'),'release':'blocked pending independent signatures'}
if __name__=='__main__':
    cmd,*args=sys.argv[1:]
    if cmd=='seed':
        idx=Index(args[0])
        for path in args[1:]:
            for r in rows(path):idx.add(r['turns'])
        idx.db.commit();idx.db.close()
    elif cmd=='seal':
        m=seal(*args);print(m['counts'],m['coverage'])
    elif cmd=='grade':print(json.dumps(grade(*args)))
    elif cmd=='validate':print(validate(*args))
    else:raise SystemExit('Expected seed, seal, validate or grade')
