"""Offline, streaming integrity check for candidate multimodal model assets.
This is a developer preflight, not an Android runtime or release approval.
No downloads, third-party Python packages, or network access are needed.
"""
import argparse
import hashlib
from pathlib import Path
import tempfile

# SHA-256 from the upstream file pages, checked 2026-12-14.
CANDIDATES = {
    # Revision 6a0bf3fab41647c7c22732fcef5755942d1ebc88; Android/desktop variant.
    "gemma4-e4b": {
        "gemma-4-E4B-it.litertlm": "f335f2bfd1b758dc6476db16c0f41854bd6237e2658d604cbe566bcefd00a7bc",
    },
    "gemma4-e2b": {
        "gemma-4-E2B-it.litertlm": "181938105e0eefd105961417e8da75903eacda102c4fce9ce90f50b97139a63c",
    },
    "qwen35-2b": {
        "Qwen3.5-2B-Q4_K_M.gguf": "aaf42c8b7c3cab2bf3d69c355048d4a0ee9973d48f16c731c0520ee914699223",
        "mmproj-BF16.gguf": "f17196c0d8fc756bc65be60075bd4a359917eee8a438505639511727c585d3c2",
    },
}


def verify(root, expected):
    total = 0
    for name, digest in expected.items():
        path = root / name
        if not path.is_file() or path.is_symlink():
            raise ValueError("Missing regular asset: " + name)
        h = hashlib.sha256()
        size = 0
        with path.open("rb") as f:
            while chunk := f.read(4 * 1024 * 1024):
                size += len(chunk)
                h.update(chunk)
        if size == 0 or h.hexdigest() != digest:
            raise ValueError("Integrity mismatch: " + name)
        total += size
    return total


def self_test():
    with tempfile.TemporaryDirectory() as directory:
        root = Path(directory)
        fixture = b"synthetic test data"
        expected = {"text.gguf": hashlib.sha256(fixture).hexdigest(),
                    "vision.gguf": hashlib.sha256(fixture).hexdigest()}
        for name in expected:
            (root / name).write_bytes(fixture)
        if verify(root, expected) != 2 * len(fixture):
            raise RuntimeError("Unexpected size")
        (root / "vision.gguf").unlink()
        try:
            verify(root, expected)
        except ValueError:
            pass
        else:
            raise RuntimeError("Missing vision asset accepted")
        (root / "vision.gguf").write_bytes(b"corrupt")
        try:
            verify(root, expected)
        except ValueError:
            pass
        else:
            raise RuntimeError("Corrupt vision asset accepted")
    print("STRIX multimodal preflight: synthetic integrity tests passed")


if __name__ == "__main__":
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--self-test", action="store_true")
    p.add_argument("--candidate", choices=CANDIDATES)
    p.add_argument("--directory", type=Path)
    args = p.parse_args()
    if args.self_test:
        self_test()
    elif args.candidate and args.directory:
        try:
            size = verify(args.directory, CANDIDATES[args.candidate])
        except (ValueError, OSError) as e:
            p.exit(1, str(e) + "\n")
        print(f"{args.candidate}: {size} verified model bytes; inference not tested")
    else:
        p.error("use --self-test or specify --candidate and --directory")
