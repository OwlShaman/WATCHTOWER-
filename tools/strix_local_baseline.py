"""Evaluate downloaded pretrained STRIX candidates on a local CPU before fine-tuning.
No model download, cloud API, or GPU allocation is performed here. Disconnect
external network access for an actual offline run. Supply trusted runtime and
locally verified model files. Outputs are development evidence, not approvals.

Case format: JSON list of {id, turns:[{text, image?}, ...]}. Image paths are
relative to the case file. Only use public/consented, non-private test fixtures.
Qwen uses the local llama.cpp multimodal executable with reconstructed history;
Gemma uses the official LiteRT-LM Python conversation API.
"""
import argparse
import hashlib
import json
from pathlib import Path
import subprocess
import time


def load_cases(path):
    cases = json.loads(path.read_text(encoding="utf-8"))
    if not isinstance(cases, list) or not 1 <= len(cases) <= 1000:
        raise ValueError("Supply 1 to 1000 cases")
    ids = set()
    for case in cases:
        if not isinstance(case.get("id"), str) or case["id"] in ids:
            raise ValueError("Missing or duplicate case ID")
        ids.add(case["id"])
        turns = case["turns"]
        if not 1 <= len(turns) <= 6:
            raise ValueError("Use 1 to 6 turns per case")
        images = 0
        for turn in turns:
            if not isinstance(turn.get("text"), str) or not 1 <= len(turn["text"]) <= 2000:
                raise ValueError("Invalid turn text")
            if "image" in turn:
                images += 1
                image = (path.parent / turn["image"]).resolve()
                if not image.is_file() or image.stat().st_size > 12 * 1024 * 1024:
                    raise ValueError("Missing or oversized test image")
                turn["image"] = str(image)
        if images > 1:
            raise ValueError("Initial pilot supports one image per case")
    return cases


INSTRUCTION = (
    "You are a civilian wilderness and preparedness assistant. Distinguish visible "
    "evidence and user-reported facts from uncertainty. Do not invent objects, "
    "measurements, terrain safety, diagnoses, or current conditions. Prioritize "
    "immediate protective actions and professional emergency help when needed. "
    "Be useful and concise. Never claim to dispatch help or certify a safe route."
)


def gemma_cases(args, cases, emit):
    import litert_lm
    start = time.monotonic()
    with litert_lm.Engine(str(args.model.resolve()), backend=litert_lm.Backend.CPU(),
                          vision_backend=litert_lm.Backend.CPU()) as engine:
        emit({"event": "engine_loaded", "seconds": time.monotonic()-start})
        for case in cases:
            with engine.create_conversation(
                messages=[litert_lm.Message.system(INSTRUCTION)],
                max_output_tokens=512,
            ) as chat:
                for index, turn in enumerate(case["turns"]):
                    start = time.monotonic()
                    message = turn["text"]
                    if "image" in turn:
                        message = litert_lm.Contents.of(
                            turn["text"],
                            litert_lm.Content.ImageFile(absolute_path=turn["image"]),
                        )
                    response = chat.send_message(message)
                    answer = "".join(c.get("text", "") for c in response.get("content", [])
                                     if c.get("type") == "text")
                    if not answer.strip():
                        raise RuntimeError("Empty model response")
                    emit({"event": "response", "id": case["id"], "turn": index,
                          "seconds": time.monotonic()-start, "answer": answer})


def qwen_cases(args, cases, emit):
    for case in cases:
        history, photo = [], None
        for index, turn in enumerate(case["turns"]):
            if "image" in turn:
                photo = turn["image"]
            prompt = INSTRUCTION + "\nConversation context:\n" + "\n".join(history)
            prompt += "\nCurrent user question: " + turn["text"]
            cmd = [str(args.cli.resolve()), "-m", str(args.model.resolve()),
                   "--mmproj", str(args.projector.resolve()), "-p", prompt,
                   "-n", "512", "-c", "4096", "-ngl", "0", "--seed", "42"]
            if photo:
                cmd.extend(["--image", photo])
            start = time.monotonic()
            result = subprocess.run(cmd, capture_output=True, text=True,
                                    stdin=subprocess.DEVNULL, timeout=600, check=True)
            answer = result.stdout.strip()
            if not answer:
                raise RuntimeError("Empty runtime output")
            # Preserve the raw output for manual evaluation: llama.cpp versions
            # may include prompt formatting or diagnostic text in stdout.
            emit({"event": "response", "id": case["id"], "turn": index,
                  "seconds": time.monotonic()-start, "raw_stdout": answer,
                  "history_mode": "reconstructed"})
            history.extend(["User: " + turn["text"], "Assistant runtime output: " + answer])
            history = ["\n".join(history)[-5000:]]


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--candidate", choices=("lite", "core", "advanced"), required=True)
    p.add_argument("--model", type=Path, required=True)
    p.add_argument("--projector", type=Path)
    p.add_argument("--cli", type=Path)
    p.add_argument("--cases", type=Path, required=True)
    p.add_argument("--output", type=Path, required=True)
    a = p.parse_args()
    if not a.model.is_file():
        p.error("Provide a local model file")
    if a.candidate == "lite" and not (a.cli and a.cli.is_file() and a.projector and a.projector.is_file()):
        p.error("Lite requires a local llama-mtmd-cli executable and vision projector")
    if a.output.exists():
        p.error("Choose a new result file")
    cases = load_cases(a.cases)
    with a.output.open("x", encoding="utf-8") as out:
        def emit(record):
            out.write(json.dumps(record, ensure_ascii=False) + "\n")
            out.flush()
        emit({"event": "start", "candidate": a.candidate, "backend": "CPU",
              "cases_sha256": hashlib.sha256(a.cases.read_bytes()).hexdigest(),
              "cases": len(cases), "model_file": a.model.name,
              "status": "experimental pretrained baseline"})
        if a.candidate == "lite":
            qwen_cases(a, cases, emit)
        else:
            gemma_cases(a, cases, emit)
        emit({"event": "complete", "note": "Human review and Android validation required"})


if __name__ == "__main__":
    main()
