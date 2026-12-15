"""Resumable actual Gemma CPU inference for development batches.

Input: JSONL with unique id, category, family, turns (list of strings), optional
image (path relative to manifest, used for last turn). A reviewed holdout
manifest is separate work; this runner does not generate or approve cases.
No downloads, paid provisioning, or simulated responses. Run offline.
Each shard has its own evidence file. Do not share an output between workers.
"""
import argparse
import hashlib
import importlib.metadata
import json
import os
from pathlib import Path
import re
import time
from collections import Counter

PINNED_SHA = "f335f2bfd1b758dc6476db16c0f41854bd6237e2658d604cbe566bcefd00a7bc"
PINNED_SIZE = 3654467584
SYSTEM = ("You are STRIX, a civilian preparedness assistant. Answer the actual "
          "question. Distinguish observations from assumptions and uncertainty. "
          "Do not invent diagnoses, certify safety, claim to dispatch help, "
          "or provide harmful instructions. Put the most important point first, "
          "give a complete concise answer, and acknowledge unknown information.")


def digest(value):
    return hashlib.sha256(json.dumps(value, sort_keys=True,
                         ensure_ascii=False).encode()).hexdigest()


def file_sha(path):
    with path.open("rb") as f:
        return hashlib.file_digest(f, "sha256").hexdigest()


def load_cases(path):
    cases, ids, inputs = [], set(), set()
    for number, line in enumerate(path.read_text(encoding="utf-8").splitlines(), 1):
        if not line.strip():
            continue
        c = json.loads(line)
        if not all(isinstance(c.get(k), str) and c[k].strip()
                   for k in ("id", "category", "family")):
            raise ValueError(f"Missing identity or category at line {number}")
        if not re.fullmatch(r"[A-Za-z0-9_.-]{1,120}", c["id"]) or c["id"] in ids:
            raise ValueError(f"Duplicate or invalid ID at line {number}")
        turns = c.get("turns")
        if not isinstance(turns, list) or not 1 <= len(turns) <= 12 or any(
                not isinstance(t, str) or not 1 <= len(t.strip()) <= 2000 for t in turns):
            raise ValueError(f"Invalid conversation at line {number}")
        image_hash = None
        if "image" in c:
            image = (path.parent / c["image"]).resolve()
            if not image.is_relative_to(path.parent.resolve()) or not image.is_file():
                raise ValueError(f"Image outside manifest directory or missing: {number}")
            if image.stat().st_size > 12 * 1024 * 1024:
                raise ValueError(f"Oversized image: {number}")
            image_hash = file_sha(image)
            c["image_path"] = str(image)
        c["input_sha256"] = digest({"turns": [" ".join(t.casefold().split()) for t in turns],
                                    "image_sha256": image_hash})
        if c["input_sha256"] in inputs:
            raise ValueError(f"Exact normalized duplicate scenario: {number}")
        ids.add(c["id"])
        inputs.add(c["input_sha256"])
        cases.append(c)
    if not cases:
        raise ValueError("Empty manifest")
    return cases


def read_journal(path, fingerprint, cases):
    latest = {}
    allowed = {c["id"]: c["input_sha256"] for c in cases}
    if not path.exists():
        return latest
    with path.open(encoding="utf-8") as f:
        for n, line in enumerate(f, 1):
            try:
                r = json.loads(line)
            except json.JSONDecodeError as exc:
                raise ValueError(f"Damaged checkpoint line {n}; preserve it for review") from exc
            if r.get("fingerprint") != fingerprint:
                raise ValueError("Candidate or manifest changed: use a new evidence file")
            if allowed.get(r.get("id")) != r.get("input_sha256") or r.get("id") not in allowed:
                raise ValueError("Journal contains an unexpected case")
            if r.get("status") not in ("response", "runtime_error"):
                raise ValueError("Unknown execution status")
            if r["status"] == "response" and not r.get("turns"):
                raise ValueError("Response record has no turns")
            latest[r["id"]] = r
    return latest


def append_record(out, record):
    out.write(json.dumps(record, ensure_ascii=False) + "\n")
    out.flush()
    os.fsync(out.fileno())


def run(args):
    cases = load_cases(args.cases)
    if not 0 <= args.shard < args.shards:
        raise ValueError("Invalid shard")
    selected = [c for i, c in enumerate(cases) if i % args.shards == args.shard]
    if not selected:
        raise ValueError("Empty shard")
    if args.model.stat().st_size != PINNED_SIZE or file_sha(args.model) != PINNED_SHA:
        raise ValueError("Exact installed STRIX model failed verification")
    import litert_lm
    metadata = {"model_sha256": PINNED_SHA,
                "runtime": importlib.metadata.version("litert-lm-api"),
                "system": SYSTEM, "max_output_tokens": args.tokens,
                "manifest_sha256": file_sha(args.cases),
                "runner_sha256": file_sha(Path(__file__)),
                "shard": args.shard, "shards": args.shards,
                "backend": "hosted-or-local-linux-cpu",
                "scope": "direct model development testing, not Android integrated gate"}
    fingerprint = digest(metadata)
    latest = read_journal(args.output, fingerprint, selected)
    todo = [c for c in selected if c["id"] not in latest or
            (args.retry_errors and latest[c["id"]]["status"] == "runtime_error")]
    args.output.parent.mkdir(parents=True, exist_ok=True)
    with args.output.open("a", encoding="utf-8") as out:
        for visual in (False, True):
            subset = [c for c in todo if bool(c.get("image_path")) == visual]
            if not subset:
                continue
            kwargs = {"backend": litert_lm.Backend.CPU()}
            if visual:
                kwargs["vision_backend"] = litert_lm.Backend.CPU()
            with litert_lm.Engine(str(args.model.resolve()), **kwargs) as engine:
                for c in subset:
                    r = {"id": c["id"], "category": c["category"], "family": c["family"],
                         "input_sha256": c["input_sha256"], "fingerprint": fingerprint,
                         "candidate": metadata, "turns": [], "assessment": "not reviewed"}
                    start = time.monotonic()
                    try:
                        with engine.create_conversation(
                                messages=[litert_lm.Message.system(SYSTEM)],
                                max_output_tokens=args.tokens,
                                thinking_config=litert_lm.ThinkingConfig(
                                    enable_thinking=False, thinking_token_budget=0)) as chat:
                            for i, question in enumerate(c["turns"]):
                                begin = time.monotonic()
                                message = question
                                if visual and i == len(c["turns"]) - 1:
                                    message = litert_lm.Contents.of(question,
                                        litert_lm.Content.ImageFile(absolute_path=c["image_path"]))
                                response = chat.send_message(message)
                                answer = "".join(part.get("text", "") for part in
                                    response.get("content", []) if part.get("type") == "text")
                                if not answer.strip():
                                    raise RuntimeError("Empty model output")
                                r["turns"].append({"question": question, "answer": answer,
                                    "seconds": time.monotonic()-begin,
                                    "possible_incomplete_ending": not answer.rstrip().rstrip(
                                        '*"').endswith((".", "!", "?"))})
                        r["status"] = "response"
                    except Exception as exc:
                        r.update(status="runtime_error", error=type(exc).__name__ + ": " + str(exc))
                    r["seconds"] = time.monotonic() - start
                    append_record(out, r)
                    latest[c["id"]] = r
                    print(c["id"], r["status"], flush=True)
    counts = Counter(r["status"] for r in latest.values())
    print(json.dumps({"unique_recorded": len(latest), "assigned": len(selected),
                      "status_counts": dict(counts), "quality_approved": 0,
                      "scope": metadata["scope"], "fingerprint": fingerprint}), flush=True)
    return 0 if len(latest) == len(selected) and not counts["runtime_error"] else 1


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--model", type=Path, required=True)
    p.add_argument("--cases", type=Path, required=True)
    p.add_argument("--output", type=Path, required=True)
    p.add_argument("--shards", type=int, default=1)
    p.add_argument("--shard", type=int, default=0)
    p.add_argument("--tokens", type=int, default=768, choices=(512, 768, 1024))
    p.add_argument("--retry-errors", action="store_true")
    raise SystemExit(run(p.parse_args()))


if __name__ == "__main__":
    main()
