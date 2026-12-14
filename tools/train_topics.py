"""Train only on Munro training.csv, set cutoffs on validation. No test access.
Run from repository root using scikit-learn 1.8, numpy, scipy, Python 3.12.
"""
from pathlib import Path
import json,csv,re,sys,hashlib
import numpy as np
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.svm import LinearSVC
from sklearn.metrics import precision_recall_curve
from sklearn.preprocessing import normalize
SOURCE='https://github.com/rmunro/disaster_response_messages'
LABELS='medical_help search_and_rescue floods fire earthquake storm water shelter electricity buildings transport cold'.split()
def data(split):
    p=Path(sys.argv[1])/('disaster_response_'+split+'.csv')
    raw=p.read_bytes()
    assert hashlib.sha1(b'blob %d\0'%len(raw)+raw).hexdigest()==dict(training='a201855f62d71ac60aa23486e0891adcb8ae4798',validation='3e89d841d14d5bcf856250abb131f679162a22f6')[split]
    rows=[r for r in csv.DictReader(p.open(encoding='utf-8-sig')) if r['PII']=='0']
    return [r['message'] for r in rows],np.array([[int(r[k]) for k in LABELS] for r in rows])
def features(text):
    words=re.findall('[a-z]+',text.lower())[:200]
    for i,w in enumerate(words):
        if len(w)<2: continue
        yield w
        if i: yield words[i-1]+' '+w
        if len(w)>4:
            v='^'+w+'$'
            for j in range(len(v)-3): yield '#'+v[j:j+4]
train,y=data('training')
dev,yd=data('validation')
v=TfidfVectorizer(analyzer=features,binary=True,min_df=6,max_df=.55)
x=v.fit_transform(train)
# Learn topic directions, prune the vocabulary, then refit on the mobile representation.
def fit(x):
    return [LinearSVC(C=1.25,class_weight='balanced',dual='auto',random_state=17,max_iter=4000).fit(x,target) for target in y.T]
keep=np.unique(np.concatenate([np.argsort(abs(m.coef_[0]))[-270:] for m in fit(x)]))
def transform(text):
    a=v.transform(text)[:,keep]
    a.data[:]=1
    return normalize(a.multiply(np.round(v.idf_[keep],3)))
x=transform(train); z=transform(dev)
weights=[]; cutoffs=[]; bias=[]
for name,target,m in zip(LABELS,yd.T,fit(x)):
    unit=max(abs(m.coef_[0]))/127
    w=np.round(m.coef_[0]/unit).astype(int)
    scores=z@w
    p,r,ts=precision_recall_curve(target,scores)
    # Prefer precision. Scores are margins, never probabilities or severity.
    f=1.49*p[:-1]*r[:-1]/(.49*p[:-1]+r[:-1]+1e-10)
    k=np.argmax(f)
    cutoffs.append(float(ts[k])-1e-7)
    weights.append(w)
    print(name,round(p[k],3),round(r[k],3))
names=v.get_feature_names_out()[keep]
model=dict(labels=LABELS,cut=cutoffs,terms={s:[round(float(idf),3),*w.tolist()] for s,idf,w in zip(names,v.idf_[keep],np.array(weights).T)})
dest=Path('app/src/main/assets/reserve/topics.js')
dest.write_text('// Quantized topic classifier. Robert Munro (2012), Disaster Response Messages, CC BY 4.0.\n// '+SOURCE+' — derived weights, see STRIX.md and tools/train_topics.py.\nconst topicModel='+json.dumps(model,separators=(',',':'))+';\n')
print(len(names),dest.stat().st_size)
