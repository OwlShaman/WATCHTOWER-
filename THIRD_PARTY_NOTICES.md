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

## Geographic data and historical build provenance

- **NASA Blue Marble Next Generation:** credit NASA Earth Observatory, Reto Stöckli (NASA Goddard Space Flight Center). Source: https://science.nasa.gov/earth/earth-observatory/blue-marble-next-generation/ ; tiles from NASA Earthdata GIBS. WATCHTOWER mosaics, resamples, sharpens and renders source imagery; these are static geographic references, not live observations. No NASA endorsement.
- **U.S. Census Bureau TIGER/Line:** 2025 Lane County roads, `tl_2025_41039_roads.zip`, and Census gazetteer reference data where packaged. Source: https://www.census.gov/geographies/mapping-files/time-series/geo/tiger-line-file.html ; https://www.census.gov/geographies/reference-files/time-series/geo/gazetteer-files.html . The Census Bureau and United States Government do not warrant the accuracy of TIGER/Line data or assume liability for its positional or attribute accuracy. The derived navigation display is not a surveyed or authoritative route.
- **OpenStreetMap service listings:** © OpenStreetMap contributors, distributed under ODbL 1.0; https://www.openstreetmap.org/copyright and https://opendatacommons.org/licenses/odbl/1-0/ . Source extract: https://download.geofabrik.de/north-america/us/oregon.html . Where present, the exact reusable fixed snapshot is `tests/eugene-services.json` (556 selected regional records, snapshot date recorded in the file); the packaged copy is the `services` array in `assets/reserve/region.js`. The snapshot and derived OSM database are offered on ODbL 1.0 terms, not the proprietary project terms. Extraction, selection, approximate building centers and coordinate rounding are described in `tests/field_maps.py`. Preserve attribution and applicable database-access and share-alike obligations for distributed copies.
- **USDA Forest Service:** administrative boundary data, simplified for map rendering, from the agency's Enterprise Data Warehouse, https://data.fs.usda.gov/geodata/ . Boundaries do not establish access rights, trail conditions or safety.
- **Emulator screenshots and external feeds:** historical CI sometimes stages contemporaneous third-party news, weather and agency feed snapshots into a disposable emulator. This is not proof that unrestricted republication of those screenshots or underlying feed content is permitted. The public-source status of a feed does not by itself establish its redistribution rights. Keep those historical screenshots private pending separate clearance. The MediaPipe burger test photograph is fetched for instrumentation, not a general redistribution grant.

These notices supplement the existing third-party inventory. They do not retroactively amend old APK archives, certify third-party licensing for every historical build, or clear identifiable people or personal information in imagery. Preserve the frozen STRIX evaluation inputs, but do not publish their raw images or unresolved photo rights.
