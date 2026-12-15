"""Experimental STRIX text-adaptation runner; executes on a user-authorized CUDA host.
Requires reviewed JSONL via tools/strix_training.py. No uploads or paid provisioning.
This is a candidate training path, not a production export or safety approval.
"""
import argparse
import hashlib
import importlib.metadata
import json
from pathlib import Path
import re

from strix_training import load

MODELS = {
    "lite": "Qwen/Qwen3.5-2B",
    "core": "google/gemma-4-E2B-it",
    "advanced": "google/gemma-4-E4B-it",
}


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--model", choices=MODELS, required=True)
    p.add_argument("--revision", required=True, help="Exact upstream commit SHA")
    p.add_argument("--data", type=Path, required=True, help="Reviewed source JSONL")
    p.add_argument("--output", type=Path, required=True)
    p.add_argument("--steps", type=int, default=10, help="Bounded initial pilot")
    p.add_argument("--max-length", type=int, default=512)
    args = p.parse_args()
    if not re.fullmatch(r"[0-9a-f]{40}", args.revision):
        p.error("Use a pinned 40-character upstream revision")
    if not 1 <= args.steps <= 10000 or not 128 <= args.max_length <= 2048:
        p.error("Invalid pilot bounds")
    if args.output.exists():
        p.error("Choose a new output directory")
    rows = load(args.data)
    import torch
    if not torch.cuda.is_available():
        raise SystemExit("CUDA is unavailable; no training started.")
    import transformers
    from transformers import AutoProcessor, AutoModelForMultimodalLM, BitsAndBytesConfig
    from peft import LoraConfig, get_peft_model, prepare_model_for_kbit_training
    from datasets import Dataset
    from trl import SFTConfig, SFTTrainer

    dtype = torch.bfloat16 if torch.cuda.is_bf16_supported() else torch.float16
    torch.manual_seed(42)
    model_id = MODELS[args.model]
    quant = BitsAndBytesConfig(load_in_4bit=True, bnb_4bit_quant_type="nf4",
                               bnb_4bit_use_double_quant=True,
                               bnb_4bit_compute_dtype=dtype)
    processor = AutoProcessor.from_pretrained(model_id, revision=args.revision,
                                              trust_remote_code=False)
    tokenizer = processor.tokenizer
    model = AutoModelForMultimodalLM.from_pretrained(
        model_id, revision=args.revision, trust_remote_code=False,
        quantization_config=quant, device_map={"": 0}, dtype=dtype)
    model.config.use_cache = False
    model = prepare_model_for_kbit_training(model)
    # Select exact language-decoder projection names, excluding any vision,
    # audio or multimodal connector parameters. Fail if architecture differs.
    names = [name for name, module in model.named_modules()
             if name.endswith((".q_proj", ".k_proj", ".v_proj", ".o_proj",
                               ".gate_proj", ".up_proj", ".down_proj"))
             and (".language_model." in "." + name + ".")
             and not any(k in name.lower() for k in
                         ("vision", "audio", "visual", "projector", "connector"))]
    if not names:
        raise RuntimeError("Unrecognized language decoder layout; inspect before training")
    model = get_peft_model(model, LoraConfig(r=16, lora_alpha=32,
                           target_modules=names, bias="none", task_type="CAUSAL_LM"))
    model.print_trainable_parameters()

    def dataset(split):
        return Dataset.from_list([{
            "prompt": [{"role": "user", "content": r["question"]}],
            "completion": [{"role": "assistant", "content": r["answer"]}],
            "chat_template_kwargs": {"enable_thinking": False},
        } for r in rows if r["split"] == split])

    train, validation = dataset("train"), dataset("validation")
    args.output.mkdir(parents=True)
    config = SFTConfig(output_dir=str(args.output), max_length=args.max_length,
                       max_steps=args.steps, per_device_train_batch_size=1,
                       per_device_eval_batch_size=1, gradient_accumulation_steps=4,
                       learning_rate=1e-4, logging_steps=1,
                       eval_strategy="steps", eval_steps=max(1, args.steps),
                       save_strategy="steps", save_steps=max(1, args.steps),
                       completion_only_loss=True, bf16=dtype == torch.bfloat16,
                       fp16=dtype == torch.float16, gradient_checkpointing=True,
                       optim="paged_adamw_8bit", report_to="none", push_to_hub=False,
                       seed=42)
    trainer = SFTTrainer(model=model, args=config, train_dataset=train,
                         eval_dataset=validation, processing_class=tokenizer)
    metadata = {
        "model": model_id, "revision": args.revision, "scope": "text-only adapter pilot",
        "dataset_sha256": hashlib.sha256(args.data.read_bytes()).hexdigest(),
        "gpu": torch.cuda.get_device_name(0), "vram": torch.cuda.get_device_properties(0).total_memory,
        "versions": {p: importlib.metadata.version(p) for p in
                     ("torch", "transformers", "peft", "trl", "bitsandbytes", "datasets")},
        "max_steps": args.steps, "max_length": args.max_length, "status": "started",
    }
    record = args.output / "pilot.json"
    record.write_text(json.dumps(metadata, indent=2))
    baseline = trainer.evaluate()
    result = trainer.train()
    validation_metrics = trainer.evaluate()
    trainer.save_model(str(args.output / "adapter"))
    metadata.update(status="adapter saved; independent evaluation outstanding",
                    baseline=baseline, train=result.metrics,
                    validation=validation_metrics,
                    peak_cuda_bytes=torch.cuda.max_memory_allocated())
    record.write_text(json.dumps(metadata, indent=2))
    print(json.dumps(metadata, indent=2))


if __name__ == "__main__":
    main()
