"""External Munro test split, scored once through the actual JS feature extractor.
Print aggregate label counts only. Do not publish messages or intervention claims.
"""
from pathlib import Path
import csv,json,re,sys,hashlib,subprocess
def rows(part):
    return csv.DictReader((Path(sys.argv[1])/('disaster_response_'+part+'.csv')).open(encoding='utf-8-sig'))
def key(t):
    return re.sub('[^a-z0-9]','',t.lower())
known={key(r['message']) for part in ('training','validation') for r in rows(part)}
raw=(Path(sys.argv[1])/'disaster_response_test.csv').read_bytes()
assert hashlib.sha1(b'blob %d\0'%len(raw)+raw).hexdigest()=='53da32006d6ad04a793e5bcf82acbd34b2102aa3'
unique=[];total=0
for row in rows('test'):
    total+=1
    k=key(row['message'])
    if not k or k in known or row['PII']!='0':continue
    known.add(k);unique.append(row)
if sys.argv[2:]==['--transfer']:
    result=subprocess.run(['node','tools/transfer_dialogues.cjs'],input=json.dumps([r['message'] for r in unique]),text=True)
    sys.exit(result.returncode)
js="""
const fs=require('fs'),vm=require('vm');
const dir='app/src/main/assets/reserve/';
const code=['topics','incident'].map(n=>fs.readFileSync(dir+n+'.js','utf8')).join('\\n');
const data=JSON.parse(fs.readFileSync(0,'utf8'));
const out=vm.runInNewContext(code+'\\n;[topicModel.labels,data.map(x=>inferTopics(x).map(o=>o.name))]',{data,refs:{},guardIDs:new Set(),tiers:Array.from({length:6},()=>['',[]])});
console.log(JSON.stringify(out))
"""
result=subprocess.run(['node','-e',js],input=json.dumps([r['message'] for r in unique]),capture_output=True,text=True,check=True)
labels,outputs=json.loads(result.stdout)
assert len(outputs)==len(unique)
summary={}
for lab in labels:
    pairs=[(int(r[lab])==1,lab in out) for r,out in zip(unique,outputs)]
    summary[lab]=[sum(a and b for a,b in pairs),sum(not a and b for a,b in pairs),sum(a and not b for a,b in pairs)]
summary['micro']=list(map(sum,zip(*summary.values())))
print('Rows',total,'Unique unseen nonempty',len(unique),'without predictions',sum(not o for o in outputs))
print('topic,tp,fp,fn,precision,recall,F1')
for lab,(tp,fp,fn) in summary.items():
    print(f'{lab},{tp},{fp},{fn},{tp/max(1,tp+fp):.4f},{tp/max(1,tp+fn):.4f},{2*tp/max(1,2*tp+fp+fn):.4f}')
