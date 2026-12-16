"""Resolve public creator credits for the 200 frozen COCO image records.

Does not change, download or publish any image or alter test inputs.
An unresolved lookup is not a license clearance.
"""
import argparse, collections, concurrent.futures, json, re, time
from pathlib import Path
from urllib.parse import urlencode, urlparse, parse_qs
from urllib.request import Request, urlopen

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "training/evaluation/full-gate-draft/photo-attribution.jsonl"
ALPHABET = "123456789abcdefghijkmnopqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ"

def short_id(n):
    result = ""
    while n:
        n, digit = divmod(n, 58)
        result = ALPHABET[digit] + result
    return result

def lookup(row):
    out = dict(row)
    photo_id = parse_qs(urlparse(row["source"]).query)["id"][0]
    if not re.fullmatch(r"[0-9]+", photo_id):
        raise ValueError("Invalid Flickr photo ID")
    out["flickr_photo_id"] = photo_id
    out["credit_status"] = "pending original source verification"
    for source in ("https://flic.kr/p/" + short_id(int(photo_id)), row["source"]):
        try:
            endpoint = "https://www.flickr.com/services/oembed/?" + urlencode({"url":source, "format":"json"})
            with urlopen(Request(endpoint, headers={"User-Agent":"WATCHTOWER attribution review/1.0","Accept":"application/json"}), timeout=12) as response:
                meta = json.loads(response.read(256 * 1024))
            if meta.get("type") != "photo" or not meta.get("author_name") or not meta.get("author_url"):
                continue
            image_url = str(meta.get("url") or meta.get("thumbnail_url") or "")
            if not re.search(r"/" + photo_id + r"_", urlparse(image_url).path):
                continue
            author_url = str(meta["author_url"])
            if urlparse(author_url).hostname not in ("www.flickr.com", "flickr.com"):
                continue
            out.update(creator=str(meta["author_name"]), creator_url=author_url,
                       title=str(meta.get("title") or ""), creator_evidence=endpoint,
                       credit_status="creator verified via Flickr oEmbed; historical license from COCO")
            if meta.get("license_url"):
                observed = str(meta["license_url"]).replace("http:","https:").rstrip("/")
                out["observed_license_url"] = observed
                if observed != row["license_url"].rstrip("/"):
                    out["credit_status"] = "license discrepancy requires review"
                else:
                    out["credit_status"] = "creator and license matched"
            return out
        except Exception as e:
            out["lookup_error"] = type(e).__name__
            time.sleep(1)
    return out

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    rows = [json.loads(line) for line in SOURCE.read_text().splitlines() if line.strip()]
    if len(rows) != 200 or len({row["coco_id"] for row in rows}) != 200:
        raise ValueError("Expected 200 distinct photo records")
    with concurrent.futures.ThreadPoolExecutor(max_workers=3) as pool:
        results = list(pool.map(lookup, rows))
    args.output.mkdir(parents=True, exist_ok=True)
    (args.output / "photo-attribution.jsonl").write_text("".join(json.dumps(r, ensure_ascii=False)+"\n" for r in results))
    counts = dict(collections.Counter(r["credit_status"] for r in results))
    (args.output / "summary.json").write_text(json.dumps(counts, indent=2)+"\n")
    print(json.dumps(counts, sort_keys=True), flush=True)
    # Creator identification alone is not an independent rights certification.
    if any(not r.get("creator") or not r.get("title") or r["credit_status"] == "license discrepancy requires review" for r in results):
        raise SystemExit(1)
if __name__ == "__main__":
    main()
