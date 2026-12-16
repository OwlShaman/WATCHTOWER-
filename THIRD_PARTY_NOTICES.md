# Third-party materials and notices

The repository's proprietary terms cover only rights held by the WATCHTOWER
project rights holder. They do not replace any upstream license. Preserve
applicable attribution, license texts, notices, and any source or data-sharing
obligations. This is a preliminary inventory, not a complete dependency or
redistribution clearance.

| Component (where present or fetched by a build) | Upstream terms / attribution |
|---|---|
| Gemma 4 E4B and LiteRT-LM model conversion | [Gemma Terms of Use](https://ai.google.dev/gemma/terms); [model repository](https://huggingface.co/litert-community/gemma-4-E4B-it-litert-lm); confirm terms of exact pinned revision |
| LiteRT-LM | [Upstream repository and license](https://github.com/google-ai-edge/LiteRT-LM) |
| AndroidX Activity, ZXing Android Embedded, Kotlin | [AndroidX](https://github.com/androidx/androidx), [ZXing Android Embedded](https://github.com/journeyapps/zxing-android-embedded), [Kotlin](https://github.com/JetBrains/kotlin); consult exact versions and transitive dependencies |
| ONNX Runtime, TinyCLIP, CLIP (legacy builds where applicable) | See existing `app/src/main/assets/STRIX-NOTICES.txt` where present; [ONNX Runtime](https://github.com/microsoft/onnxruntime), [Microsoft Cream](https://github.com/microsoft/Cream), [OpenAI CLIP](https://github.com/openai/CLIP) |
| Disaster Response Messages (legacy topic model) | Robert Munro; [dataset](https://github.com/rmunro/disaster_response_messages); CC BY 4.0 attribution and changes in existing STRIX notices |
| Natural Earth | [Terms of use](https://www.naturalearthdata.com/about/terms-of-use/); public-domain geographic data |
| OpenStreetMap extracts (where present) | © OpenStreetMap contributors; [ODbL and attribution](https://www.openstreetmap.org/copyright); [Geofabrik](https://download.geofabrik.de/); comply with applicable database sharing obligations |
| COCO evaluation photographs (where present in generated artifacts) | [COCO terms](https://cocodataset.org/#termsofuse); individual image licenses and provenance must be retained and verified before redistribution |
| Government and external feeds, maps and reference material | See source-specific attributions in the README and app; independently verify provider-specific terms, including material not in the public domain |

Gemma is provided under and subject to the Gemma Terms of Use found at ai.google.dev/gemma/terms.

This notice does not grant permission to redistribute model weights or
photographs. Before any public release, verify exact upstream licenses,
required notices (including model notices), redistribution rights, generated
assets and full transitive dependency inventory. Retain existing notices;
do not apply the project license to separately licensed files.
