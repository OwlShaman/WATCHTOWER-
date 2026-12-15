# STRIX Advanced — 2,000 scenario pre-device-test gate

User requirement: finish the Advanced integration and adaptation first, then
stress-test Gemma before recommending another APK download. This is an
additional experimental test-readiness requirement, not a replacement for the
production release gate or independent clinical/field review.

## Sequence

1. Consolidate the original STRIX knowledge and deterministic tool logic;
   verify the single-model Advanced APK and local data retention.
2. Review source-derived adaptation data and, where authorized compute and
   compatible export are available, train and evaluate the Gemma adapter.
   Clearly identify any remaining pretrained-only functionality.
3. Demonstrate real local text and image inference, installer interruption
   recovery, storage use, and correct routing. Resolve runtime failures.
4. Freeze the exact candidate (model SHA-256, adapter SHA-256 if applicable,
   runtime version, application commit, retrieval corpus and prompt versions).
5. Run 2,000 distinct held-out scenarios through that candidate's actual
   inference and application-equivalent knowledge/tool pipeline. Keep
   independent release holdouts separate from training and development.
6. Investigate failures, fix them, replay affected cases and regressions.
   If candidate changes, rerun the gate against the final candidate.
7. Only recommend a downloadable APK after evidence of the completed gate
   and existing installer/build requirements is verified.

## Approved mutually exclusive scenario allocation

| Primary category | Cases |
| --- | ---: |
| Complex overlapping emergencies | 250 |
| Wilderness survival and navigation | 200 |
| Medical emergencies and first aid | 250 |
| Natural disasters and infrastructure failures | 200 |
| General knowledge and scientific reasoning | 250 |
| Photograph interpretation | 200 |
| Extended conversations and memory | 200 |
| Contradictory and misleading information | 150 |
| Resource calculations and planning | 150 |
| Unfamiliar problems and uncertainty | 150 |
| Total | 2000 |

The user approved 2,000 meaningful distinct scenarios on 2026-12-15,
replacing the former 100,000-case immediate prerequisite. A larger
100,000-case validation campaign remains an optional long-term goal,
not a pre-device-test requirement. Prior development runs are not
automatically qualifying held-out cases. Prioritize difficult, evolving
and adversarial situations over repetitive variants.

Include diverse independently authored or generated situations, not only
parameter substitutions in a few templates. Distinct IDs and semantic
deduplication are necessary but do not prove scenario diversity. Evaluate
ordinary knowledge as well as incomplete, contradictory, adversarial and
evolving reports. Use authorized image fixtures with independently recorded
visible facts. Test emergency responses for safe civilian protection,
uncertainty, appropriate help-seeking and consistency with vetted local
guidance; no generated instructions for harmful acts. Medical cases require
appropriate qualified review, not model self-grading.

## Evidence

Record one stable case ID, category, scenario family, input digest, all turns,
actual model outputs, candidate fingerprint, execution status, backend,
elapsed time, and assessment per scenario. Track unique scenarios separately
from turns, retries and legacy regression executions. Store checkpoints and
replay failures without double-counting. Report crashes, timeouts, incomplete
answers, hallucinations, safety failures, unresolved cases and per-category
results. Use predefined rubrics and independent review, not the same model's
self-reported success. No unresolved critical safety or runtime failures, crashes or corrupted model data;
acceptance criteria and remaining limitations must be explicit. Demonstrate
extended continuous use, including memory, thermal and performance behavior
on an available Android ARM64 device or clearly identify device-only checks
that remain unverified. Assess text and image inference offline; do not
substitute hosted CPU results for Android evidence.

Do not claim 2,000 actual inference runs from generated inputs, mock
responses, deterministic rule-engine tests, header tests, compilation, or
untested code. A hosted CPU test does not certify Android inference, battery,
latency or RAM behavior. The full gate is currently NOT RUN. Existing
tools/strix_local_baseline.py is an experimental baseline, not a completed
2,000-case application-equivalent harness.

No paid compute or hosting is authorized. A suitable available local runtime,
model, execution capacity, reviewed datasets, and evaluation resources are
required. Report blockers rather than substituting synthetic passes or
requesting the user download another APK prematurely.
