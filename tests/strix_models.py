"""Build-time downloads only. Output goes inside the signed APK."""
from pathlib import Path
import hashlib

base='https://storage.googleapis.com/mediapipe-models/'
def prepare(fetch, assets):
    for path,urls in [
        (assets/'scene.tflite',[base+'image_classifier/efficientnet_lite0/int8/1/efficientnet_lite0.tflite',
            base+'image_classifier/efficientnet_lite0/float32/1/efficientnet_lite0.tflite']),
        (assets/'language.tflite',[base+'text_embedder/universal_sentence_encoder/tflite/1/universal_sentence_encoder.tflite',
            'https://huggingface.co/litert-community/MediaPipe-TextEmbedder-Universal-Sentence-Encoder/resolve/main/universal_sentence_encoder.tflite']),
        (Path('app/src/androidTest/assets/sample.jpg'),['https://storage.googleapis.com/mediapipe-assets/burger.jpg',
            'https://storage.googleapis.com/mediapipe-assets/cats_and_dogs.jpg'])]:
        for url in urls:
            try:
                value=fetch(url,40*1024*1024)
                if not (value[4:8]==b'TFL3' if path.suffix=='.tflite' else value[:2]==bytes([255,216])):
                    raise ValueError('unexpected file')
                print('STRIX asset',path.name,hashlib.sha256(value).hexdigest(),len(value),url,flush=True)
                path.parent.mkdir(parents=True,exist_ok=True)
                path.write_bytes(value)
                break
            except Exception as exc:
                print('asset fetch failed',url,exc)
        else:
            raise RuntimeError('Missing STRIX asset '+str(path))
