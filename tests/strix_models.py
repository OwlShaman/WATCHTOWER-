"""Pin one joint text/image graph. Build a compact CLIP token table for Android."""
from pathlib import Path
import hashlib, json, struct

BASE='https://huggingface.co/onnx-community/TinyCLIP-ViT-8M-16-Text-3M-YFCC15M-ONNX/resolve/main/'
def prepare(fetch, assets):
    def get(url, sha):
        data=fetch(url,32*1024*1024)
        digest=hashlib.sha256(data).hexdigest()
        print('STRIX asset',url.split('/')[-1],digest,len(data),flush=True)
        if sha and digest!=sha:raise ValueError('Digest mismatch')
        return data
    (assets/'strix.onnx').write_bytes(get(BASE+'onnx/model_quantized.onnx','10921310ddef06557ec1598d1260470a0a4db53f70ffe0deb60b946dcad6d27a'))
    tokenizer=json.loads(get(BASE+'tokenizer.json','6d9109cc838977f3ca94a379eec36aecc7c807e1785cd729660ca2fc0171fb35'))
    model=tokenizer['model']
    vocab=model['vocab']
    rules=model['merges']
    def string(f,s):
        raw=s.encode()
        f.write(struct.pack('>H',len(raw)))
        f.write(raw)
    with (assets/'strix.tokens').open('wb') as f:
        f.write(struct.pack('>II',len(vocab),len(rules)))
        for k,i in vocab.items():
            string(f,k)
            f.write(struct.pack('>I',i))
        for pair in rules:string(f,pair if isinstance(pair,str) else ' '.join(pair))
    sample=Path('app/src/androidTest/assets/sample.jpg')
    sample.parent.mkdir(parents=True,exist_ok=True)
    sample.write_bytes(get('https://storage.googleapis.com/mediapipe-assets/burger.jpg','97c15bbbf3cf3615063b1031c85d669de55839f59262bbe145d15ca75b36ecbf'))
    print('STRIX model setup',len(vocab),len(rules),flush=True)
