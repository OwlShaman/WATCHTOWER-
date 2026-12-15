"""Build a compact national reference layer from public 2025 Census data.

Only display geometry is produced; do not use the simplified lines for routing.
The caller supplies the bounded build-time fetch function. Nothing is fetched
from a user's device.
"""
import io
import math
import struct
import zipfile

STATES = set("01 02 04 05 06 08 09 10 12 13 15 16 17 18 19 20 21 22 23 24 25 26 27 28 29 30 31 32 33 34 35 36 37 38 39 40 41 42 44 45 46 47 48 49 50 51 53 54 55 56".split())
STATE_URL = "https://www2.census.gov/geo/tiger/GENZ2025/shp/cb_2025_us_state_20m.zip"
ROAD_URL = "https://www2.census.gov/geo/tiger/TIGER2025/PRIMARYROADS/tl_2025_us_primaryroads.zip"


def member(z, ext, cap):
    matches = [i for i in z.infolist() if i.filename.lower().endswith(ext)]
    if len(matches) != 1 or matches[0].file_size > cap:
        raise ValueError("Unexpected shapefile component " + ext)
    return z.read(matches[0])


def shape_parts(data, kind):
    if len(data) < 100 or struct.unpack_from(">i", data)[0] != 9994:
        raise ValueError("Invalid shapefile")
    if struct.unpack_from("<i", data, 32)[0] != kind:
        raise ValueError("Unexpected shape type")
    off = 100
    while off < len(data):
        if off + 8 > len(data):
            raise ValueError("Truncated record")
        _, words = struct.unpack_from(">ii", data, off)
        start = off + 8
        end = start + words * 2
        if words < 2 or end > len(data):
            raise ValueError("Invalid record length")
        typ = struct.unpack_from("<i", data, start)[0]
        if typ == 0:
            yield []
        else:
            if typ != kind or start + 44 > end:
                raise ValueError("Invalid geometry")
            parts, points = struct.unpack_from("<ii", data, start + 36)
            base = start + 44 + 4 * parts
            if not 1 <= parts <= points or base + 16 * points > end:
                raise ValueError("Invalid point table")
            indices = list(struct.unpack_from("<" + "i" * parts, data, start + 44)) + [points]
            if indices[0] != 0 or any(a >= b for a, b in zip(indices, indices[1:])):
                raise ValueError("Invalid part indices")
            coords = [struct.unpack_from("<dd", data, base + 16 * j) for j in range(points)]
            if any(not (-180 <= x <= 180 and -90 <= y <= 90) for x, y in coords):
                raise ValueError("Invalid coordinates")
            yield [coords[a:b] for a, b in zip(indices, indices[1:])]
        off = end


def dbf_rows(data):
    if len(data) < 33:
        raise ValueError("Invalid DBF")
    count, head, step = struct.unpack_from("<IHH", data, 4)
    if head < 33 or step < 2 or head + count * step > len(data):
        raise ValueError("Invalid DBF dimensions")
    fields = {}
    pos = 1
    for i in range(32, head - 1, 32):
        if data[i] == 13:
            break
        name = data[i:i+11].split(b"\0")[0].decode("ascii")
        size = data[i+16]
        fields[name] = (pos, size)
        pos += size
    if pos > step:
        raise ValueError("Invalid DBF fields")
    for i in range(count):
        row = data[head+i*step:head+(i+1)*step]
        yield {k: row[a:a+n].decode("latin1").strip() for k, (a,n) in fields.items()}


def compact(line, tolerance):
    # Keep endpoints and reduce short successive movements for display only.
    result = []
    for x, y in line:
        p = [round(x, 4), round(y, 4)]
        if not result or math.hypot(p[0]-result[-1][0], p[1]-result[-1][1]) >= tolerance:
            result.append(p)
    end = [round(line[-1][0], 4), round(line[-1][1], 4)]
    if result[-1] != end:
        result.append(end)
    return result if len(result) >= 2 else []


def national_reference(fetch):
    with zipfile.ZipFile(io.BytesIO(fetch(STATE_URL, 5_000_000))) as z:
        geometries = list(shape_parts(member(z, ".shp", 20_000_000), 5))
        records = list(dbf_rows(member(z, ".dbf", 2_000_000)))
    if len(geometries) != len(records):
        raise ValueError("State geometry/record mismatch")
    states = []
    for row, rings in zip(records, geometries):
        code = row.get("STATEFP")
        if code in STATES or code == "11":
            if not rings or not row.get("NAME"):
                raise ValueError("Missing state geometry")
            states.append([code, row["NAME"], [p for r in rings if (p := compact(r, 0.002))]])
    if len(states) != 51 or {s[0] for s in states} != STATES | {"11"}:
        raise ValueError("Incomplete state coverage")
    with zipfile.ZipFile(io.BytesIO(fetch(ROAD_URL, 65_000_000))) as z:
        shp = member(z, ".shp", 200_000_000)
    roads = []
    for parts in shape_parts(shp, 3):
        for line in parts:
            if (p := compact(line, 0.01)):
                roads.append(p)
    if len(roads) < 1000:
        raise ValueError("Incomplete national primary roads")
    return {"vintage": "2025", "states": states, "primaryRoads": roads,
            "detail": "Simplified national overview; not a routing graph"}


if __name__ == "__main__":
    assert len(STATES) == 50
    assert compact([(1, 2), (1.001, 2), (2, 3)], .01) == [[1, 2], [2, 3]]
    print("National reference: synthetic checks passed")
