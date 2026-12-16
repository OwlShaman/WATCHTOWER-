# STRIX Advanced — Android development preview

**Survival, Tactical Reasoning, Intelligence & eXecution**  
Powered by WATCHTOWER

Current development-branch app version: **0.11.11**. This guide describes the experimental, opt-in Advanced build; standard Android builds do not automatically include the Advanced runtime.

## Purpose

STRIX Advanced provides offline AI-assisted preparedness, civilian emergency decision support and resource planning. The Advanced build uses an on-device generative language model (Gemma 4 E4B) alongside offline reference material and safety and arithmetic checks. It can interpret natural-language questions and attached photographs, retain reported context within a conversation, and help reconsider plans as conditions change.

STRIX is intended to support life preservation, civilian protection and informed decisions, not to replace emergency responders, clinical professionals or independently verified information.

## Getting started

1. Open **Home → Ask STRIX** in a compatible Advanced development build.
2. Select **Download Advanced** to install the model once (approximately 3.65 GB). The download requires connectivity; local AI inference does not require a network connection after installation.
3. Describe your situation, who is affected, what you observe and what resources are available. Continue the conversation when circumstances change.
4. Attach a photograph when useful and safe. Do not take photographs if doing so would expose you to danger.
5. Use **Tools & references** to access offline guidance or save observations locally. Use **New chat** to clear the current conversation.

The experimental runtime requires compatible 64-bit ARM Android hardware and sufficient free storage and available memory. Performance and compatibility vary by device. Do not install unverified APKs or disable device security protections.

## Current capabilities

- Natural-language questions and on-device text generation.
- Context-aware civilian preparedness and multi-hazard assistance, including infrastructure disruption, displacement, natural hazards and conflict-related emergencies.
- Household needs, supply estimates and checked resource calculations based on supplied quantities.
- Offline emergency reference guidance and first-aid decision support.
- Local image-and-text assistance, with explicit limitations on visual interpretation.

Capabilities are under development. An answer may be incomplete, incorrect, delayed or based on misunderstood circumstances. A checked calculation does not verify the accuracy or appropriateness of its inputs.

## Privacy and offline operation

The Advanced runtime processes questions and attached photographs locally rather than sending them to an AI server. Saved observations are accessible to anyone with access to the app; avoid storing unnecessary personal information. Local storage is not a guarantee of encryption or secure deletion. Downloads, external source links and other WATCHTOWER network services may require connectivity. See the application privacy and safety information before use.

## Safety and validation

STRIX cannot confirm medical diagnoses, prescribe treatment, verify incident reports, determine whether an unfamiliar person is hostile, certify a route or location as safe, or dispatch assistance. Photographs cannot prove current conditions, unseen hazards or intent. Follow qualified emergency guidance and seek medical assistance when available.

Development evaluations are ongoing. Automated regression and model-inference results are not equivalent to independent clinical review, real-world safety validation or production approval. Physical-device testing and the production release gate remain outstanding. No production-ready emergency AI or independently certified medical capability is claimed.

## Attribution

See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md), [LICENSE](LICENSE) and the applicable upstream notices for Gemma, LiteRT-LM, other dependencies and reference material. Legacy implementation documentation remains in repository history; it does not describe the current Advanced runtime.

*When civilization goes silent, intelligence survives.*
