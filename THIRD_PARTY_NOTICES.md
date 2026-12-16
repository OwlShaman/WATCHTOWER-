# Third-party materials and notices

The repository's proprietary terms cover only rights held by the WATCHTOWER
project rights holder. They do not replace any upstream license. Preserve
applicable attribution, license texts, notices, and any source or data-sharing
obligations. This is a preliminary inventory, not a complete dependency or
redistribution clearance.

| Component (where present or fetched by a build) | Upstream terms / attribution |
|---|---|
| Gemma 4 E4B, Google; LiteRT Community conversion | Apache License 2.0 as declared by the [exact pinned model card](https://huggingface.co/litert-community/gemma-4-E4B-it-litert-lm/blob/6a0bf3fab41647c7c22732fcef5755942d1ebc88/README.md), revision `6a0bf3fab41647c7c22732fcef5755942d1ebc88`; [base model](https://huggingface.co/google/gemma-4-E4B-it); retain upstream notices and license |
| LiteRT-LM | Apache License 2.0; [upstream](https://github.com/google-ai-edge/LiteRT-LM); preserve exact dependency notices for distributed binaries |
| AndroidX Activity 1.9.3, ZXing Android Embedded 4.3.0, Kotlin BOM 1.8.22 (where used) | Apache License 2.0 upstream projects: [AndroidX](https://github.com/androidx/androidx), [ZXing Android Embedded](https://github.com/journeyapps/zxing-android-embedded), [Kotlin](https://github.com/JetBrains/kotlin); resolve exact packaged transitive dependencies and preserve their notices separately |
| ONNX Runtime, TinyCLIP, CLIP (legacy builds where applicable) | See existing `app/src/main/assets/STRIX-NOTICES.txt` where present; [ONNX Runtime](https://github.com/microsoft/onnxruntime), [Microsoft Cream](https://github.com/microsoft/Cream), [OpenAI CLIP](https://github.com/openai/CLIP) |
| Disaster Response Messages (legacy topic model) | Robert Munro; [dataset](https://github.com/rmunro/disaster_response_messages); CC BY 4.0 attribution and changes in existing STRIX notices |
| Natural Earth | [Terms of use](https://www.naturalearthdata.com/about/terms-of-use/); public-domain geographic data |
| OpenStreetMap extracts (where present) | © OpenStreetMap contributors; [ODbL and attribution](https://www.openstreetmap.org/copyright); [Geofabrik](https://download.geofabrik.de/); comply with applicable database sharing obligations |
| COCO evaluation photographs and annotations (where present) | [COCO terms](https://cocodataset.org/dataset/termsofuse.htm); annotations: COCO Consortium, CC BY 4.0; photographs: retain and verify individual license, creator attribution and original source before redistribution |
| VQA v2 validation questions and annotations (where present) | VQA Consortium, CC BY 4.0, [VQA terms](https://visualqa.org/terms.html), [license](https://creativecommons.org/licenses/by/4.0/). Selected and adapted into evaluation prompts and rubrics; no endorsement implied. |
| Government and external feeds, maps and reference material | See source-specific attributions in the README and app; independently verify provider-specific terms, including material not in the public domain |

The pinned Gemma 4 E4B conversion is Apache-2.0. A copy of the Apache License 2.0 is provided at `LICENSES/Apache-2.0.txt`. Other Gemma variants, if fetched or distributed, require verification of their own exact upstream revisions and licenses. For any variant actually governed by the Gemma Terms of Use, retain the required notice: Gemma is provided under and subject to the Gemma Terms of Use found at ai.google.dev/gemma/terms.

This notice does not grant permission to redistribute model weights or
photographs. Before any public release, verify exact upstream licenses,
required notices (including model notices), redistribution rights, generated
assets and full transitive dependency inventory. Retain existing notices;
do not apply the project license to separately licensed files.
