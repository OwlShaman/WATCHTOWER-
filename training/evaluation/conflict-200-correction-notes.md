# STRIX supplemental test correction cycle

Candidate before correction: 38229dcbaea81dcfd1d86185845ff7f23cf61c4c. Supplemental runs 49691937630 (300) and 49704866548 (200). Keep original 2,000-case campaign candidate and input fingerprint separate. This change addresses the unconditional numerical-result instruction, missed choking/seizure/anaphylaxis guidance, communication availability, simple resource arithmetic, and photo-vs-report distinction. The model weights are unchanged. Fixed checks are conditional, not diagnosis. These are limited development checks, not general medical coverage.

Sources consulted 2026-12-15:
- American Red Cross foreign body airway obstruction: https://guidelines.redcross.org/guidelines-database/foreign-body-airway-obstruction/
- American Red Cross adult/child choking: https://www.redcross.org/take-a-class/resources/learn-first-aid/adult-child-choking
- CDC seizure first aid: https://www.cdc.gov/epilepsy/first-aid-for-seizures/
- MedlinePlus anaphylaxis: https://medlineplus.gov/anaphylaxis.html

Regression workflow reuses the exact prior 200 inputs and photos, recompiles the prompts for the changed candidate, and records fresh journals. Compare responses as well as runtime; do not claim improvement solely from successful jobs. Do not merge results from different candidates or treat these cases as new unique tests. Correct material failures after each completed batch, run focused regressions, and continue the previously frozen campaign only on its own pinned candidate. No unrelated features or paid resources.
