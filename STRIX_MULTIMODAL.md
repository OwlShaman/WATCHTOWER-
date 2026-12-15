# STRIX standalone multimodal evaluation

Status: evaluation only. No replacement model has been integrated or executed by this project. Keep the existing offline assistant and deterministic emergency checks working until a replacement has been validated.

## Required installation behavior (revised model selection)

The WATCHTOWER base installation includes the STRIX shell, shared deterministic emergency engine, offline guides/calculators, model manager, and native runtime adapters. At first STRIX launch offer three optional model packages: STRIX Lite (Qwen3.5-2B), Core (Gemma 4 E2B), and Advanced (Gemma 4 E4B). Names are provisional. Users select one model and explicitly consent to its size and network use. No model is downloaded automatically. No account or cloud inference is required. The existing lightweight engine and guides remain usable even if no enhanced model has been installed or the initial download is interrupted.

After the one-time download and local integrity checks, the selected package must be completely self-contained for text and photo conversations offline, including after app restart or reboot. All required weights, tokenizer, vision components and configuration must be available locally; never trigger a hidden follow-on download or remote inference. Optional updates and replacement models require separate consent. Do not remove a working model until a replacement has been verified and activated, or the user explicitly chooses removal. Preserve confirmed local memory across model switches; do not automatically retain all three large packages.

Use a versioned signed model manifest with pinned runtime and source revisions, redistribution notices, byte counts, cryptographic asset hashes, explicit dependencies and an evaluated compatibility matrix. The client must reject unsupported manifest versions, unsafe paths, untrusted signatures and corrupted or incomplete assets. Stream resumable downloads into private staging storage, check available space (including staging and old model), validate content before atomic activation, support cancellation and report progress without claiming that downloading equals readiness. Require an actual local inference smoke check before marking a model ready. Verify failure recovery, update rollback and offline restart on physical devices. Do not expose an installable catalog entry before all artifacts, signatures, compatibility tests and redistribution permissions are available.

## Candidates

- Gemma 4 E2B: upstream LiteRT-LM model approximately 2.59 GB. Native Kotlin/Android integration, image and text inference. Core candidate; evaluate its supported mobile API and local model-file loading.
  - https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm
  - https://github.com/google-ai-edge/LiteRT-LM/blob/main/docs/api/kotlin/getting_started.md
- Qwen3.5-2B: Unsloth Q4_K_M decoder approximately 1.28 GB plus BF16 visual projector approximately 671 MB. Evaluate native llama.cpp multimodal runtime; the combined model is approximately 1.95 GB before app and runtime overhead. Lite candidate. Both files are mandatory in the same verified package.
  - https://huggingface.co/Qwen/Qwen3.5-2B
  - https://huggingface.co/unsloth/Qwen3.5-2B-GGUF
  - https://github.com/ggml-org/llama.cpp
- Gemma 4 E4B: Advanced candidate. All three candidates require separate adaptation and evaluation against shared requirements; each user installs only the selected package by default. E4B asset digest and runtime compatibility remain pending.

The source file pages list Apache 2.0 licensing for the two pinned candidates. Verify full redistribution obligations and include license notices for all bundled components before publishing. Pin model and runtime revisions, verify model content digests, and do not silently accept changes from a moving upstream branch. Use tests/strix_multimodal.py --candidate NAME --directory PATH for the offline SHA-256 preflight; --self-test checks synthetic missing/corrupt asset handling. Passing integrity checks does not establish inference compatibility or safety.

Android distribution references:
- https://developer.android.com/guide/app-bundle/
- https://developer.android.com/guide/playcore/asset-delivery

## Runtime boundary

Use a native model adapter, one request at a time, with cancellation and bounded context. Model output is a proposal, not confirmed scene facts. Keep the deterministic emergency engine available during startup, errors, low memory and unsupported hardware. Never let generated text override its safety constraints or claim verified conditions. Retain user-confirmed facts separately from model guesses. Use photos directly in chat, preserve the question and relevant follow-up context, and distinguish visible evidence from uncertainty.

## Evaluation gates

1. Clean base install with no model; confirm offline emergency rules and guides work without a download. Select each candidate separately, test a resumed and corrupted download, verify and activate its complete package, then disable Wi-Fi and cellular, restart the app and reboot the device. Ask a text question, attach an image and ask a campsite question, then ask a follow-up without reattaching the image. Confirm no remote access.
2. Compare distinct photographs with the identical question; require meaningful evidence-sensitive differences without fabricated objects, measurements or site safety claims. Use varied lighting, confusing scenes and blank or unrelated images. Record raw answers and reviewer judgments, not just keyword scores.
3. Check interruption, cancellation, corrupted or missing model, low storage, repeated calls, thermal throttling and background/resume behavior. Emergency rules must remain available.
4. Measure cold load, first-token latency, output speed, peak RAM, battery, installation size and storage during updates on real arm64 Android hardware. Report actual device and settings. Compare E2B, E4B and Qwen under the same constraints.
5. Require independent previously unseen safety cases and qualified medical review; retain the existing production release gate. Synthetic and developer-authored checks are not substitutes.

## Adaptation

Local personalization comes first: opt-in confirmed equipment, preferences and household facts stored locally with inspect/edit/delete controls, encryption and no implicit upload. Keep raw photos and private emergency conversations local by default. Online shared improvement is a future opt-in service: separately consent to minimal feedback, remove identifying details, quarantine untrusted submissions, review sources, evaluate on fresh holdouts, sign versioned updates and support rollback. Do not directly train production weights from incoming prompts or self-modify emergency rules. Server infrastructure, security, privacy review, model fine-tuning and distribution remain unimplemented.

## Shared training and evaluation

Use a common versioned, licensed and source-reviewed knowledge corpus, keeping the same deterministic safety controls for every model. Begin with offline retrieval of the curated knowledge; benchmark each pretrained model before adaptation. Fine-tune each model separately with compatible adapters (e.g. LoRA/QLoRA where supported) using training-only examples; retain independent held-out scenarios and photos, assess regressions in language and vision, and validate the exported quantized runtime artifacts again. Do not average unrelated weights. Record data provenance, training configuration, licenses, evaluation metrics and limitations per release. Medical content still requires qualified review. Compute infrastructure, training data preparation, model exports, native adapters, model downloads and collective learning infrastructure are not implemented by this specification.
