"""Build-time downloads only. Output goes inside the signed APK."""
from pathlib import Path
import hashlib

base='https://storage.googleapis.com/mediapipe-models/'
def prepare(fetch, assets):
    pinned={'scene.tflite':'bc2ffe19c1118de0c0c2a9088992da5589722656e0fba81421385300a4a34b16',
            'language.tflite':'89ad3c74175dd8caa398cc22b657296d94302d20c525c12b58b29420f7249749',
            'sample.jpg':'97c15bbbf3cf3615063b1031c85d669de55839f59262bbe145d15ca75b36ecbf'}
    for path,urls in [
        (assets/'scene.tflite',[base+'image_classifier/efficientnet_lite0/int8/1/efficientnet_lite0.tflite']),
        (assets/'language.tflite',['https://huggingface.co/litert-community/MediaPipe-TextEmbedder-Universal-Sentence-Encoder/resolve/main/universal_sentence_encoder.tflite']),
        (Path('app/src/androidTest/assets/sample.jpg'),['https://storage.googleapis.com/mediapipe-assets/burger.jpg'])]:
        for url in urls:
            try:
                value=fetch(url,40*1024*1024)
                if not (value[4:8]==b'TFL3' if path.suffix=='.tflite' else value[:2]==bytes([255,216])):
                    raise ValueError('unexpected file')
                if hashlib.sha256(value).hexdigest()!=pinned[path.name]:
                    raise ValueError('asset signature digest changed')
                print('STRIX asset',path.name,hashlib.sha256(value).hexdigest(),len(value),url,flush=True)
                path.parent.mkdir(parents=True,exist_ok=True)
                path.write_bytes(value)
                break
            except Exception as exc:
                print('asset fetch failed',url,exc)
        else:
            raise RuntimeError('Missing STRIX asset '+str(path))
