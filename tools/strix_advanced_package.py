"""Prepare the exact official STRIX Advanced mobile model for a local pilot.

Developer-only; no publishing, account, cloud inference or paid service.
Downloads resume through curl; a verified file is activated by atomic rename.
Optional split packaging is suitable for transporting files under 2 GiB each.
The manifest is development metadata, not a signed production release manifest.
"""
import argparse
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import tempfile

REVISION = "6a0bf3fab41647c7c22732fcef5755942d1ebc88"
NAME = "gemma-4-E4B-it.litertlm"
SIZE = 3654467584
SHA = "f335f2bfd1b758dc6476db16c0f41854bd6237e2658d604cbe566bcefd00a7bc"
URL = ("https://huggingface.co/litert-community/gemma-4-E4B-it-litert-lm/resolve/"
       + REVISION + "/" + NAME)
CHUNK = 4 * 1024 * 1024
PART_SIZE = 1024 * 1024 * 1024


def verify(path, size=SIZE, digest=SHA):
    if path.is_symlink() or not path.is_file() or path.stat().st_size != size:
        raise ValueError("Missing, unsafe or wrong-size file: " + str(path))
    h = hashlib.sha256()
    with path.open("rb") as f:
        while block := f.read(CHUNK):
            h.update(block)
    if h.hexdigest() != digest:
        raise ValueError("SHA-256 mismatch: " + str(path))


def download(root):
    root.mkdir(parents=True, exist_ok=True)
    target = root / NAME
    partial = root / (NAME + ".partial")
    if target.exists():
        verify(target)
        return target
    if partial.is_symlink() or target.is_symlink():
        raise ValueError("Unsafe path")
    present = partial.stat().st_size if partial.exists() else 0
    if present > SIZE:
        raise ValueError("Oversized partial file; inspect or remove it")
    if shutil.disk_usage(root).free < SIZE - present + 256 * 1024 * 1024:
        raise ValueError("Insufficient local storage")
    if present != SIZE:
        subprocess.run(["curl", "--fail", "--location", "--proto", "=https",
                        "--proto-redir", "=https", "--retry", "3",
                        "--continue-at", "-", "--max-filesize", str(SIZE),
                        "--output", str(partial), URL], check=True)
    verify(partial)
    os.replace(partial, target)
    return target


def split_file(source, root, size=SIZE, digest=SHA, part_size=PART_SIZE):
    verify(source, size, digest)
    if part_size <= 0 or part_size >= 2**31:
        raise ValueError("Invalid part size")
    if root.exists():
        raise ValueError("Choose a new output directory")
    if shutil.disk_usage(root.parent).free < size:
        raise ValueError("Insufficient storage for transport parts")
    root.mkdir()
    entries = []
    try:
        with source.open("rb") as inp:
            remaining = size
            while remaining:
                name = f"advanced.part{len(entries)+1:03}"
                count = min(part_size, remaining)
                h = hashlib.sha256()
                with (root / name).open("xb") as out:
                    left = count
                    while left:
                        block = inp.read(min(left, CHUNK))
                        if not block:
                            raise ValueError("Source truncated during split")
                        out.write(block)
                        h.update(block)
                        left -= len(block)
                entries.append({"name": name, "bytes": count, "sha256": h.hexdigest()})
                remaining -= count
            if inp.read(1):
                raise ValueError("Source grew during split")
        manifest = {"schema": 1, "model": "gemma4-e4b", "revision": REVISION,
                    "asset": NAME, "bytes": size, "sha256": digest, "parts": entries,
                    "development_only": True}
        (root / "manifest.json").write_text(json.dumps(manifest, indent=2) + "\n")
        return manifest
    except Exception:
        shutil.rmtree(root)
        raise


def assemble(root, target, size=SIZE, digest=SHA):
    if target.exists() or target.is_symlink():
        raise ValueError("Do not replace an existing model")
    manifest = json.loads((root / "manifest.json").read_text())
    if (manifest.get("schema"), manifest.get("model"), manifest.get("revision"),
        manifest.get("asset"), manifest.get("bytes"), manifest.get("sha256")) != (
        1, "gemma4-e4b", REVISION, NAME, size, digest):
        raise ValueError("Manifest does not match pinned model")
    parts = manifest["parts"]
    if not isinstance(parts, list) or not 1 <= len(parts) <= 100:
        raise ValueError("Invalid part count")
    total = 0
    for i, part in enumerate(parts, 1):
        if part["name"] != f"advanced.part{i:03}" or not 0 < part["bytes"] < 2**31:
            raise ValueError("Unsafe or invalid part")
        total += part["bytes"]
        if total > size:
            raise ValueError("Parts exceed pinned size")
        verify(root / part["name"], part["bytes"], part["sha256"])
    if total != size:
        raise ValueError("Parts incomplete")
    if shutil.disk_usage(target.parent).free < size:
        raise ValueError("Insufficient storage for assembly")
    tmp = target.with_name(target.name + ".partial")
    try:
        with tmp.open("xb") as out:
            for part in parts:
                with (root / part["name"]).open("rb") as inp:
                    shutil.copyfileobj(inp, out, CHUNK)
        verify(tmp, size, digest)
        # Link fails if target appears concurrently. Never overwrite it.
        os.link(tmp, target)
        tmp.unlink()
    except Exception:
        # Do not delete a pre-existing partial owned by another process.
        # A failed assembly may leave a partial for explicit cleanup.
        raise


def self_test():
    with tempfile.TemporaryDirectory() as folder:
        root = Path(folder)
        data = b"synthetic model fixture" * 8
        digest = hashlib.sha256(data).hexdigest()
        source = root / "original"
        source.write_bytes(data)
        parts = root / "parts"
        split_file(source, parts, len(data), digest, 31)
        out = root / "assembled"
        assemble(parts, out, len(data), digest)
        assert out.read_bytes() == data
        p = parts / "advanced.part002"
        p.write_bytes(b"corrupt")
        try:
            assemble(parts, root / "rejected", len(data), digest)
        except ValueError:
            pass
        else:
            raise AssertionError("Corruption accepted")
        assert not (root / "rejected").exists()
    print("STRIX Advanced split/assembly: synthetic tests passed")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest="command", required=True)
    sub.add_parser("self-test")
    p = sub.add_parser("download")
    p.add_argument("directory", type=Path)
    p = sub.add_parser("split")
    p.add_argument("source", type=Path)
    p.add_argument("directory", type=Path)
    p = sub.add_parser("assemble")
    p.add_argument("directory", type=Path)
    p.add_argument("target", type=Path)
    args = parser.parse_args()
    if args.command == "self-test":
        self_test()
    elif args.command == "download":
        print(download(args.directory))
    elif args.command == "split":
        split_file(args.source, args.directory)
    else:
        assemble(args.directory, args.target)
