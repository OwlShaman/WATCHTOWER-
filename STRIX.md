# STRIX · Android engineering preview

**Survival, Tactical Reasoning, Intelligence & eXecution**  
Powered by WATCHTOWER

Open **Home → Ask STRIX**. Try the multiple-risks example before keeping any observations. When an emergency is real, contact local emergency services from safety. STRIX cannot dispatch help, validate a route or examine a patient.

## 0.11.3 · Contact and location updates

When a caller reports reaching dispatch, STRIX updates caregiver roles and keeps the connection in the plan. An interrupted call changes the available contact options again. Observations about a building or an outdoor event are separated from the caller’s own reported location. Run `node tests/family_dialogues.cjs` for 288 two-turn combinations of 12 reports, 6 household descriptions and 4 follow-ups. These tests check the first visible response after the update. They share underlying scenarios and are not independent clinical or field validation.

## 0.11.2 · Household and incident scope

The household reducer separates bystander casualties from the reported group. Direct reports, nearby threats, negation and harm to a specific person contribute different evidence. An injured person takes precedence over routine planning. A blocked exit, smoke at the door or a new threat indoors can change earlier shelter advice. The family step precedes extended communication options when no urgent access or care issue overrides it.

The automated checks in `tests/household.cjs` and `tests/emergency.cjs` are development regressions. Their results cannot substitute for independent review. The current English parser has limited coverage of location, pronouns, time, hearsay, ambiguous negative statements and observations about several people. Check every protective plan against conditions at the scene and current emergency instructions.

## 0.11.1 · Emergency recognition before retrieval

The conversation handler extracts the reported threat, affected people, location and goal before asking a model for topics. It checks clause-level actions, affected people and physical observations, with bounded spelling recovery. A rejected or unavailable planner cannot clear recognized violence. The restricted fallback retains civilian protection, communication and supervision while withholding unverified details. It cannot determine a safe path, guarantee unseen travel, send help or verify a report.

Run `node tests/emergency.cjs` to replay the second phone report, alternative language and benign uses of similar words. The 142 checks include repeated inputs under five configurations, with guide removal, topic inference failure, unrelated rankings and plan rejection. These are developer tests. Android instrumentation submits both phone reports, follows up and checks the rendered content. Household tests also distinguish a lost connection from an answered call and one person's escape from everyone's escape.

The safety notes reference the [FBI civilian quick reference](https://www.fbi.gov/how-we-can-help-you/active-shooter-safety-resources/active-shooter-event-quick-reference-guide) and [US Fire Administration](https://www.usfa.fema.gov/downloads/pdf/publications/lets_have_fun_with_fire_safety.pdf). No guide expansion. This preview is blocked from production pending independent evaluation including a medical review and physical-device retest.

## 0.11.0 · Household conversations

Send an initial message, then reply in the same chat. Submitted observations carry forward in memory. Use **Tools & references** to save a chat on the device or remove an update. New chat deletes these observations after confirmation. Anyone with access to the app can read saved messages. The working limit is 12,000 characters. Reconfirm old reports. No external service or responder receives the conversation.

The household model tracks numbers, age ranges, caregiver availability, communication channels, reported facilities, basic supplies, transport, location, and changes by turn. It does not fill in missing ages, assume the other members are available adults, or infer a dispatch outage from a building incident. A short yes or no can resolve the preceding targeted question. The planner uses these facts with the emergency checks and existing hazard controls. It cannot independently verify route safety, agency availability, an all-clear or successful dispatch. This remains a constrained offline system with incomplete language and medical coverage.

Run `node tests/household.cjs` for the device report, variations, short replies, contradictions, resource changes, hazard interactions and reset behavior. Android instrumentation also sends three messages without manual saving and checks the first rendered reply and subsequent changes. The status-bar and display-cutout correction from 0.10.1 remains in the native container.

References include [CDC infant feeding in emergencies](https://www.cdc.gov/infant-feeding-emergencies-toolkit/php/faqs.html), [911.gov](https://www.911.gov/calling-911/frequently-asked-questions/) and [Ready.gov family planning](https://www.ready.gov/plan). The production gate and independent medical review remain outstanding.

## 0.10.1 · Fall and limb injury reports

The incident reducer records the mechanism, reported height context, body sites and symptoms by turn. It combines these observations before retrieval, including a possible transcription error only when an elevated setting and an injured limb support that reading. The planner separates suspected significant falls from isolated limb complaints. Reports of new circulation changes can raise urgency. Recognition remains heuristic. Neither an injury diagnosis nor a medical clearance is possible here.

Run `node tests/fall.cjs` to check the visible responses, negative controls, changing symptoms, signal loss and concurrent emergencies. The Android test submits both field reports through Check. Clinical review and independent validation remain outstanding.

- [American Red Cross guidance on head, neck and spinal injuries](https://www.redcross.org/take-a-class/resources/learn-first-aid/head-neck-spinal-injury)
- [American Red Cross guidance on muscle, bone and joint injuries](https://www.redcross.org/take-a-class/resources/learn-first-aid/fractures)

## Phase 3 · 0.10.0 engineering evaluation

**Do not use this preview as an emergency authority.** A human reviewer has not cleared the medical content. The independent signed offline Android review required for a production build remains outstanding.

### What changed

- The incident reducer reconstructs people, condition history, resources, location uncertainty and reported instructions from the user's retained notes plus the current draft. It does not store a second copy of the record. Removing an observation removes its evidence on the next computation. Confirm which person is affected. The parser can confuse similar family roles, pronouns and reports about different locations.
- Emergency checks run without a guide search. Protective constraints have priority over estimates and retrieval. Interactions include electrical contact with floodwater, hazardous exits, and a fire during an external chemical incident. The app can reconsider breathing after reported recovery, a renewed emergency, lost water, measured replacements, and updated orders. It cannot verify a sender or certify an all-clear.
- The bundled topic classifier scores 12 topics using words, adjacent pairs and character fragments. It can ask for clarification when a direct answer is unavailable. The Android text encoder can narrow a question only on agreement with the classifier. Search requires supporting evidence, and photo/text retrieval also requires a minimum similarity. Scores are heuristics. A classifier cannot rule out danger, issue a diagnosis or authorize a dose.
- A separate check validates card order, references and selected incompatibilities. New reference-backed actions have an offline text and source check. A link and a structural check do not prove medical correctness. Group water use is distinct from per-person consumption. Full days from a measured group rate are checked using integer inequalities. Report losses before using an old estimate.

### Sources and reproducibility

The compact topic weights are adapted from Robert Munro (2012), [Processing short message communications in low-resource languages](https://purl.stanford.edu/cg721hb0673), Stanford University, [Disaster Response Messages](https://github.com/rmunro/disaster_response_messages), [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Changes include English tokenization, vocabulary selection, multi-label linear fitting and quantization. No original messages ship in the app. Use the public CSV directory with Python 3.12 and scikit-learn 1.8.0. Run `python3 tools/train_topics.py /path/to/corpus` and `python3 tools/evaluate_topics.py /path/to/corpus`. Training uses only the training split, with thresholds chosen on validation. The held-out evaluation excludes blank, flagged and normalized duplicate texts. Do not tune on the public test labels.

The initial 2,373-message test scored 835 matching topic labels, 340 extra and 651 missed. Micro precision was 71.1% and recall 56.2%. Medical help recall was 56/210 and electricity recall was 8/28. This measures a topic classifier, not protective actions. The full application retains independent deterministic emergency checks. Additional medical review and new externally authored scenarios are required.

Run `node tests/phase2/replay.cjs` for 56 response checks, `node tests/phase3.cjs` for incident and source constraints, and `node tests/evolving.cjs` for 5,000 generated conversations. The latter prints a replayable STRIX_DIALOGUE_SEED. The frozen Phase 2 set is now regression material. Do not reuse any of these cases as an independent release test. Run `STRIX_MATRIX=1 python3 tests/resources.py` for the million combinations. See RELEASE_READINESS.md for signed review requirements.

## A continuing situation

1. Describe the most urgent problem first. Use **Check** to bring the plan into view. The answer comes from the phone's bundled rules and guides.
2. **Keep in session** stores the observation, selected conditions and time on the phone. Conflicting elevations suppress timed water-treatment advice until corrected. State a second problem to reassess both together. Some explicit updates revise the plan. Unresolved hazards remain active. Remove obsolete notes explicitly. Do not put names or contact information into this record unless necessary.
3. **Clear** resets the current question and temporary condition fields. **Remove** deletes one retained observation. **Delete session** clears all kept observations, discards the current photo and resets the working question. Household inventory, check-ins and other WATCHTOWER records remain separate.
4. **Related guides** or **Photo + text** compares the wording of your question with saved guide titles and keywords using the shared text and photo model. These suggestions are separate from the decision rules. Open **Sources & assumptions** to see the local reference notes. Only external links require a browser connection.
5. **Local conditions** checks the last available GPS fix if fine location is already authorized. A fix older than two minutes or with estimated error above 75 m is flagged. These thresholds are display conventions. Even a newer reading can be wrong. Cached weather is tied to the configured point. It is marked stale after 30 minutes from retrieval, which can be later than the original observation. Compass and terrain tools open separately. Enter confirmed conditions manually.

## How choices are made

Multiple categories can apply at once. STRIX considers civilian safety during conflict, political instability and unrest, natural disasters, radiation, public health and chemical incidents, loss of infrastructure or communications, shortages, wilderness hazards, exposure and displacement. It interprets the user's report without authenticating events, authorities or orders.

Scene hazards appear before care, contact and planning. The order is a display aid. Several people may need help simultaneously. This engine does not perform clinical triage or distinguish every casualty in free text. It can misread negations, unclear timing, slang, an infant's age, multiple locations or a question about a hypothetical event. Enter separate dated observations. Keep an independent emergency plan and written contacts.

The guide inventory includes 56 entries, including 24 added to the original 32. First-aid summaries cover major bleeding, trained bleeding-control methods, the MARCH reporting aid, signs after a blast or head injury, fracture and crush injury, shock, dehydration and reassessment. The program cannot diagnose, authorize advanced procedures or prescribe medication. The medical content awaits independent clinical review.

## Resource planning

**Resources** offers 13 separate calculations using entered rates. A decimal parser represents each quantity as an integer fraction. A second numerical expression checks each result. The test harness compares displayed values against Python fractions. Existing Supplies and question-based water estimates retain their own checks. These safeguards do not verify that a person's consumption estimate is appropriate.

- For different ages and needs use **Supplies → Edit plan** and enter separate group targets. Energy counts do not establish nutritional adequacy. Climate, illness, activity, extra hygiene, pets and individual needs may require additional resources. The app asks for allowances instead of guessing a medical dose.
- For the water planner, enter the daily human storage baseline plus any additional household amounts, in US gallons. The [CDC](https://www.cdc.gov/water-emergency/about/how-to-create-and-store-an-emergency-water-supply.html) describes an emergency minimum. Longer horizons are arithmetic projections. For four people over 90 days at one gallon each, 56 gallons covers 14 complete days. The remaining gap is 304 gallons.
- A treatment flow calculation never determines whether water is safe. Transport range assumes the entered consumption and cannot account for closures. A medical inventory count never authorizes rationing.
- Calculator outputs are independent what-if comparisons. Do not add several estimates that count the same water twice. Daily replenishment assumes consistent delivery. A delayed delivery may cause an earlier shortfall.

## Local photographs

Use **Photo & site** to request a camera preview or choose a local photo. The camera app and document provider are system components with their own policies. STRIX does not upload images, write a gallery copy or retain photos across app restarts. A scaled frame is held in memory while you review it. Discard it explicitly on a shared device. Survey inputs and checked hazards stay in memory across navigation. Discard photo removes the image and pins while retaining the checklist. New survey clears both. The top photo matches prompt field checks, and only user observations can confirm them. Android memory reclamation is not a secure erase.

The model is a general image classifier. It scores the entire frame. It cannot locate a branch, measure distance, diagnose building damage or certify a campsite. Mark candidate points yourself. Confirm terrain, wind, drainage, footing, overhead conditions, sanitation and accessible exits. Hazard flags can suppress the conceptual layout. A layout is a planning sketch, never a survey. No image establishes water quality, radiation, soil stability or absence of hidden danger. Ground checks are essential.

## Engineering and model selection

- One [TinyCLIP model](https://huggingface.co/onnx-community/TinyCLIP-ViT-8M-16-Text-3M-YFCC15M-ONNX) runs through ONNX Runtime on the CPU. The quantized graph is 24.3 MB. It takes text and a 224 × 224 frame together. Text-only matching uses a neutral frame. The single joint model replaces the two provisional networks. Their unrelated weights were not averaged.
- The app compares text embeddings for reference titles with the query. If an image is available the score weights query similarity at 80% and image similarity at 20%. This heuristic is only for browsing. Scores for a small set of scene phrases can be incorrect and are not probabilities. Inspect the labels and mark all hazards yourself. No generative language model is included. The app runs one inference at a time in a background executor, then closes the session.
- The model digest is pinned in tests/strix_models.py. Downloads happen at build time. No AI server, account, advertising, subscription or telemetry service is required for STRIX. The host app retains its network features. A network-traffic and licensing audit remains outstanding.
- Potential Android extensions include a small constrained [FunctionGemma](https://ai.google.dev/gemma/docs/functiongemma) model for proposing structured inputs subject to user confirmation and deterministic checks. A laptop evaluation could compare a quantized GGUF model via [llama.cpp](https://github.com/ggml-org/llama.cpp/tree/master/tools/quantize) against the same checks. Test quantization against new cases before making a choice. No laptop build or physical hardware benchmark is claimed.
- The APK signature covers bundled knowledge and software. This debug signer is temporary. There is no production signing identity, separate knowledge-update service or trusted automatic updater. Do not install unverified updates. Never turn off Android installation protection. Keep exported backups private.

## Validation boundaries

Run `bash tests/run.sh`. The numbered batches exercise 10,500 fixed simulations including 82 cold and lost regression cases (81 unique prompts), 3,000 randomized mixed emergencies, 2,000 inventory cases, 13,000 distinct resource inputs, 25,000 distinct multi-observation combinations, 1,000 medical routing and wording assertions, and 1,024 site-rule combinations. Some tests repeat underlying patterns. The last group uses synthetic flags and a simulated label. It is not a photographic validation set. Exact numbers and the replay seed are logged in the Android workflow.

The offline Android 35 emulator checks model calls, a known photograph, guide ranking, local context, calculator UI and the existing navigation checks. Timing and memory readings from an emulator are diagnostics. Before release measure cold and warm latency, peak memory, thermal throttling, battery drain, camera permissions, missing sensors, accessibility, offline restarts and privacy on actual devices. Use blind cases and independently reviewed scene photographs with adverse lighting, obscured hazards and false-positive controls. See RELEASE_READINESS.md for the signed evidence gate.

*When civilization goes silent, intelligence survives.*

### Mixed-context stress check

Use `python3 tools/evaluate_topics.py /path/to/corpus --transfer` for an offline interface check. This reuses external test messages as background in separate sessions with two scripted follow-ups each. It exercises the retained notes and rendered action cards in a simulated UI. Only the follow-up constraints are scored. Long backgrounds over the saved-note limit are recorded as omitted. No original messages are included in the output. This is an engineering test with six scripted transitions. Do not count it as independent human assessment or a second external language sample.
