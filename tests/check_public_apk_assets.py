"""Fail closed on new packaged assets before attaching a public test APK."""
import hashlib
import sys
from pathlib import PurePosixPath
from zipfile import ZipFile

ASSETS = set("""
STRIX-NOTICES.txt THIRD-PARTY-NOTICES.md LICENSES/Apache-2.0.txt
world.json cities.json countries.json rivers.json lakes.json regions.json
earth_relief.jpg night.jpg orbit.jpg northwest.jpg strix.onnx strix.tokens
reserve/survey.js reserve/routes.js reserve/index.html reserve/household.js
reserve/kit.js reserve/capacity.js reserve/kit.css reserve/fieldbook.js
reserve/library.js reserve/sentinel.js reserve/journal.js reserve/manual.js
reserve/stores.js reserve/incident.js reserve/reason.js reserve/garden.js
reserve/topics.js reserve/region.js
""".split())

def check(path):
    with ZipFile(path) as archive:
        files = [e.filename for e in archive.infolist() if not e.is_dir()]
        if len(files) != len(set(files)):
            raise ValueError("Duplicate APK archive paths")
        if any(n.startswith("/") or "\\" in n or ".." in PurePosixPath(n).parts for n in files):
            raise ValueError("Invalid APK archive paths")
        assets = {n.removeprefix("assets/") for n in files if n.startswith("assets/")}
        unexpected = assets - ASSETS
        # JourneyApps ZXing 4.3.0 packages its QR confirmation sound.
        raw = {n for n in files if n.startswith("res/raw")}
        beep = "res/raw/zxing_beep.ogg"
        if beep in raw and archive.read(beep).startswith(b"OggS"):
            raw.remove(beep)
        if unexpected or raw:
            raise ValueError(f"Unreviewed assets={sorted(unexpected)!a}, raw={sorted(raw)!a}")
        if not {"world.json", "cities.json", "reserve/index.html"} <= assets or "AndroidManifest.xml" not in files:
            raise ValueError("Expected Android or offline map files are missing")
        if "strix.onnx" in assets:
            actual = hashlib.sha256(archive.read("assets/strix.onnx")).hexdigest()
            if actual != "10921310ddef06557ec1598d1260470a0a4db53f70ffe0deb60b946dcad6d27a":
                raise ValueError("Unexpected bundled reference model")
    print("APK asset inventory passed; not a security scan or release certification")

if __name__ == "__main__":
    check(sys.argv[1])
