"""Prepare a common, reviewed text training dataset for STRIX candidates.

Input: JSON Lines with id, family, split (train/validation/test), question,
answer, source, license, reviewer, reviewed=true. Family identifies the same
underlying scenario or source-derived example, including all paraphrases.
This tool does not train a model, verify a reviewer's qualifications or confer
redistribution rights. Keep independent release holdouts outside this pipeline.
"""
import argparse
import hashlib
import json
from pathlib import Path
import re
import tempfile


def normalized(text):
    return " ".join(text.casefold().split())


def load(source):
    rows, ids, families, questions = [], set(), {}, set()
    with source.open(encoding="utf-8") as f:
        for line_no, line in enumerate(f, 1):
            if not line.strip():
                continue
            row = json.loads(line)
            keys = ("id", "family", "split", "question", "answer", "source",
                    "license", "reviewer")
            if not isinstance(row, dict) or any(
                not isinstance(row.get(k), str) or not row[k].strip() for k in keys
            ) or row.get("reviewed") is not True:
                raise ValueError(f"Line {line_no}: missing review or provenance")
            if row["split"] not in ("train", "validation", "test"):
                raise ValueError(f"Line {line_no}: invalid split")
            if not re.fullmatch(r"[a-zA-Z0-9_-]{1,100}", row["id"]):
                raise ValueError(f"Line {line_no}: invalid ID")
            if row["id"] in ids or normalized(row["question"]) in questions:
                raise ValueError(f"Line {line_no}: duplicate ID or question")
            if families.setdefault(row["family"], row["split"]) != row["split"]:
                raise ValueError(f"Line {line_no}: scenario family crosses splits")
            ids.add(row["id"])
            questions.add(normalized(row["question"]))
            rows.append(row)
    if {r["split"] for r in rows} != {"train", "validation", "test"}:
        raise ValueError("All three internal splits must be populated")
    return rows


def export(source, destination):
    rows = load(source)
    destination.mkdir(parents=True, exist_ok=False)
    counts = {}
    for split in ("train", "validation", "test"):
        subset = [r for r in rows if r["split"] == split]
        with (destination / (split + ".jsonl")).open("w", encoding="utf-8") as out:
            for r in subset:
                # Generic message format; model-specific chat templates are applied
                # by the actual training runner, not embedded into shared data.
                out.write(json.dumps({
                    "id": r["id"],
                    "messages": [
                        {"role": "user", "content": r["question"]},
                        {"role": "assistant", "content": r["answer"]},
                    ],
                }, ensure_ascii=False) + "\n")
        counts[split] = len(subset)
    (destination / "provenance.json").write_text(
        json.dumps({"sha256": hashlib.sha256(source.read_bytes()).hexdigest(),
                    "counts": counts, "rows": [
                        {k: r[k] for k in ("id", "family", "split", "source",
                                           "license", "reviewer", "reviewed")}
                        for r in rows]}, indent=2), encoding="utf-8")
    return counts


def self_test():
    with tempfile.TemporaryDirectory() as tmp:
        root = Path(tmp)
        path = root / "input.jsonl"
        rows = [
            dict(id=f"fixture-{i}", family=f"fixture-{i}", split=split,
                 question=f"synthetic question {i}", answer="synthetic answer",
                 source="synthetic fixture", license="synthetic fixture",
                 reviewer="test fixture", reviewed=True)
            for i, split in enumerate(("train", "validation", "test"))
        ]

        def write():
            path.write_text("".join(json.dumps(r) + "\n" for r in rows),
                            encoding="utf-8")

        def rejected():
            write()
            try:
                load(path)
            except ValueError:
                return
            raise AssertionError("Invalid dataset was accepted")

        write()
        assert export(path, root / "out") == dict(train=1, validation=1, test=1)
        rows[1]["family"] = rows[0]["family"]
        rejected()
        rows[1]["family"] = "fixture-1"
        rows[1]["reviewed"] = False
        rejected()
        rows[1]["reviewed"] = True
        rows[1]["question"] = "  SYNTHETIC QUESTION 0 "
        rejected()
    print("STRIX shared dataset validation: synthetic tests passed")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--self-test", action="store_true")
    parser.add_argument("--input", type=Path)
    parser.add_argument("--output", type=Path)
    args = parser.parse_args()
    if args.self_test:
        self_test()
    elif args.input and args.output:
        print(json.dumps(export(args.input, args.output)))
    else:
        parser.error("use --self-test or --input and --output")
