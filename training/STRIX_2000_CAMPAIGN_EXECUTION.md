# STRIX 2,000-case campaign execution plan

This is a development stress campaign, not an independently certified release gate.
All 1,800 text cases are draft, derived from 180 scenario families with structured
challenge variants. 200 distinct COCO photo question/reference-caption records are committed.
The original image bytes are downloaded and verified by the materialization script. Public benchmarks may overlap base-model pretraining.
No external reviewer is required to execute this development stress test. Clinical safety certification and final Android verification are not inferred from automated execution.

## Compute partition

- 80 fixed shards, exactly 25 cases per shard.
- 10 batches of eight shards (200 cases per batch).
- Four jobs per batch, at most two jobs concurrently. Each job handles two shards (50 cases).
- 50-minute hard job cap per worker; inference stops at 38 minutes to preserve journals.
- No automatic next-wave trigger. Check included minutes, billing limit, artifacts,
  missing IDs, candidate fingerprint and failure evidence before the next wave.
- Same pinned checkout, source manifest, compiled prompts, Gemma SHA, runtime and
  shard count for every wave. Completed IDs are skipped on resume.
- Prior 90-case application prompt campaign took 3,289.818 aggregate inference
  seconds, 36.55 seconds per case, or approximately 20.3 aggregate CPU hours for
  2,000 at that historical average. Longer dialogue, photo inference, model
  initialization, download, independent scoring and retries add time. Two workers
  reduce elapsed time, not the aggregate billed minutes.
- Worst-case hosted cap: 203 runner-minutes per 200-case batch including plan job.
  Actual usage may be lower. Private GitHub repository free quota is unverified.

## Local assembly (no cloud compute)

```sh
python -m pip install pillow==11.3.0
python tools/strix_materialize_committed_2000.py --output campaign --cache source-downloads
python tools/strix_full_stress_run.py --draft-campaign --manifest campaign/draft-2000.jsonl --output-dir campaign --prepare-only
```

On an already authorized local machine, with the exact pinned Gemma installed
and `litert-lm-api==0.20.1`:

```sh
python tools/strix_full_stress_launch.py --draft-campaign --manifest campaign/draft-2000.jsonl --prepared-prompts campaign/compiled-prompts.jsonl --model /path/to/gemma-4-E4B-it.litertlm --output-dir evidence --shards 80 --workers 1 --start-shard 0 --shard-count 8
```

Subsequent batch starts: 8, 16, 24, ... 72. Use the same manifest, checkout and
evidence directory. Set workers=2 only if there is sufficient RAM. No cloud
resources are required for this local route.

## Hosted preparation and waves (owner-verified free minutes only)

Verify a zero-spend GitHub Actions budget and remaining included minutes. The
private-repository workflows are guarded by Actions repository variable
`STRIX_FREE_RUNNER_CONFIRMED=true`; do not set it without verification. Then
trigger preparation by committing a request file at
`training/evaluation/full-draft-prepare-request.json` (or use manual dispatch if
the workflow is available on the default branch). Preparation job cap: 20 minutes.
Download/save the prepared artifact and preserve its source commit.

After preparation succeeds, each wave uses a committed
`training/evaluation/full-draft-wave-control.json` with keys:
`candidate` (exact 40-character preparation commit), `dataset_run_id` (numeric
preparation run ID), `first_shard` (0, 8, ... 72), `shard_count` (8),
`free_minutes_verified` (actual current verified included-minute allowance),
and optional `resume_run_ids` (map block start to previous run ID). Never invent
a run ID or free-quota value. The same source commit is checked out for all waves,
even though dispatch files change on the branch. Preserve previous artifacts
before the retention deadline; do not rerun completed IDs unnecessarily.

The formal reviewed holdout validator remains strict when `--draft-campaign`
is not supplied. No generated fixture, preflight, or compiler result counts as
actual inference or independent quality approval. No APK readiness claims.
