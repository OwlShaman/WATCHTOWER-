# STRIX standalone multimodal evaluation

Status: evaluation only. No replacement model has been integrated or executed by this project. Keep the existing offline assistant and deterministic emergency checks working until a replacement has been validated.

## Required installation behavior

A complete STRIX installation must include the model, tokenizer, vision components, runtime, and offline knowledge. Airplane mode at first launch must not trigger a download, login, AI Core dependency, remote API, or external app. Optional online synchronization is not part of this requirement.

Investigate a single signed APK first; verify actual Android packaging and installation limits rather than inferring feasibility from the model size. If that fails, evaluate one complete offline installation set with signed splits/assets; it must not require a network connection or a subsequent model download. Play install-time assets are a possible distribution mechanism, not proof that a sideloaded package works. Keep sufficient storage for install/update and preserve a working version on failure.

## Candidates

- Gemma 4 E2B: upstream LiteRT-LM model approximately 2.59 GB. Native Kotlin/Android integration, image and text inference. First choice for runtime evaluation because it has a supported mobile API. Full asset may need a split installation.
  - https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm
  - https://github.com/google-ai-edge/LiteRT-LM/blob/main/docs/api/kotlin/getting_started.md
- Qwen3.5-2B: Unsloth Q4_K_M decoder approximately 1.28 GB plus BF16 visual projector approximately 671 MB. Evaluate native llama.cpp multimodal runtime; the combined model is approximately 1.95 GB before app and runtime overhead. No claim that it fits one APK. Both files are mandatory.
  - https://huggingface.co/Qwen/Qwen3.5-2B
  - https://huggingface.co/unsloth/Qwen3.5-2B-GGUF
  - https://github.com/ggml-org/llama.cpp
- Gemma 4 E4B: higher-capacity candidate after E2B feasibility and battery tests. Do not bundle multiple large models in the first experiment.

The source file pages list Apache 2.0 licensing for the two pinned candidates. Verify full redistribution obligations and include license notices for all bundled components before publishing. Pin model and runtime revisions, verify model content digests, and do not silently accept changes from a moving upstream branch. Use tests/strix_multimodal.py --candidate NAME --directory PATH for the offline SHA-256 preflight; --self-test checks synthetic missing/corrupt asset handling. Passing integrity checks does not establish inference compatibility or safety.

Android distribution references:
- https://developer.android.com/guide/app-bundle/
- https://developer.android.com/guide/playcore/asset-delivery

## Runtime boundary

Use a native model adapter, one request at a time, with cancellation and bounded context. Model output is a proposal, not confirmed scene facts. Keep the deterministic emergency engine available during startup, errors, low memory and unsupported hardware. Never let generated text override its safety constraints or claim verified conditions. Retain user-confirmed facts separately from model guesses. Use photos directly in chat, preserve the question and relevant follow-up context, and distinguish visible evidence from uncertainty.

## Evaluation gates

1. Clean install, no previous model cache; disable Wi-Fi and cellular before first launch. Ask a text question, attach an image and ask a campsite question, then ask a follow-up without reattaching the image. Confirm no remote access.
2. Compare distinct photographs with the identical question; require meaningful evidence-sensitive differences without fabricated objects, measurements or site safety claims. Use varied lighting, confusing scenes and blank or unrelated images. Record raw answers and reviewer judgments, not just keyword scores.
3. Check interruption, cancellation, corrupted or missing model, low storage, repeated calls, thermal throttling and background/resume behavior. Emergency rules must remain available.
4. Measure cold load, first-token latency, output speed, peak RAM, battery, installation size and storage during updates on real arm64 Android hardware. Report actual device and settings. Compare E2B and Qwen under the same constraints.
5. Require independent previously unseen safety cases and qualified medical review; retain the existing production release gate. Synthetic and developer-authored checks are not substitutes.

## Adaptation

Local personalization comes first: opt-in confirmed equipment, preferences and household facts stored locally with inspect/edit/delete controls, encryption and no implicit upload. Keep raw photos and private emergency conversations local by default. Online shared improvement is a future opt-in service: separately consent to minimal feedback, remove identifying details, quarantine untrusted submissions, review sources, evaluate on fresh holdouts, sign versioned updates and support rollback. Do not directly train production weights from incoming prompts or self-modify emergency rules. Server infrastructure, security, privacy review, model fine-tuning and distribution remain unimplemented.
