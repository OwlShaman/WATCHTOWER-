"""Compare sequential and concurrent range transfers for the pinned Advanced model.

Downloads a bounded sample to memory, never stores model files. Run on the
network of interest, not CI, since runner throughput is not phone throughput.
This is a transport benchmark, not an installer or a model integrity test.
"""
import argparse
from concurrent.futures import ThreadPoolExecutor
import hashlib
import time
import urllib.request

from strix_advanced_package import URL, SIZE

class HTTPSOnly(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        if not newurl.startswith("https://"):
            raise ValueError("Refusing non-HTTPS redirect")
        return super().redirect_request(req, fp, code, msg, headers, newurl)

def fetch(start, length):
    end = start + length - 1
    request = urllib.request.Request(URL, headers={
        "Range": f"bytes={start}-{end}", "Accept-Encoding": "identity",
        "User-Agent": "STRIX-transport-benchmark/1"
    })
    opener = urllib.request.build_opener(HTTPSOnly())
    expected = f"bytes {start}-{end}/{SIZE}"
    h = hashlib.sha256()
    count = 0
    with opener.open(request, timeout=30) as response:
        if response.status != 206 or response.headers.get("Content-Range") != expected:
            raise ValueError("Server did not honor exact range; stopped without downloading full model")
        if response.headers.get("Content-Encoding", "identity").lower() != "identity":
            raise ValueError("Unexpected response encoding")
        declared = response.headers.get("Content-Length")
        if declared is not None and int(declared) != length:
            raise ValueError("Unexpected Content-Length")
        while block := response.read(min(1024 * 1024, length-count+1)):
            count += len(block)
            if count > length:
                raise ValueError("Oversized range response")
            h.update(block)
    if count != length:
        raise ValueError("Incomplete range")
    return h.hexdigest()

def run(streams, chunk, start):
    started = time.monotonic()
    with ThreadPoolExecutor(max_workers=streams) as pool:
        futures = [pool.submit(fetch, start+i*chunk, chunk) for i in range(4)]
        digests = [f.result() for f in futures]
    elapsed = time.monotonic() - started
    mbps = 4*chunk*8/elapsed/1e6
    print(f"{streams} stream(s): {mbps:.1f} Mbps, {elapsed:.2f} seconds; "
          f"idealized full-model transfer {SIZE*8/mbps/1e6/60:.1f} minutes")
    return digests, mbps

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--chunk-mib", type=int, choices=[4, 8, 16, 32], default=8,
                        help="size of each of four sample ranges, default 8 MiB")
    args = parser.parse_args()
    chunk = args.chunk_mib * 1024 * 1024
    print(f"Network use: {8*args.chunk_mib} MiB total if both samples complete.")
    a, rate1 = run(1, chunk, 0)
    b, rate4 = run(4, chunk, 0)
    if a != b:
        raise SystemExit("Repeated range data differed; do not use parallel transport.")
    print(f"Observed parallel/sequential ratio: {rate4/rate1:.2f}x. "
          "Sample order/cache and network variability affect results; repeat on target network.")
