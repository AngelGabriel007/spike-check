"""Step 2 of 2: pack the filtered UK products into web/foods-uk.json for the web app's Product tab.

Run:  python3 -I data/off_uk_pack.py uk_raw.json web/foods-uk.json "3 Dec 2026"
Data: Open Food Facts (openfoodfacts.org), Open Database Licence.
"""
import json, sys, re
src, dst, date = sys.argv[1], sys.argv[2], sys.argv[3]
d = json.load(open(src))
best = {}
for x in d:  # one row per barcode, keep the most-scanned
    k = x["c"].lstrip("0")
    if k not in best or x["u"] > best[k]["u"]: best[k] = x
rows = sorted(best.values(), key=lambda x: (not x["c"].startswith("50"), -x["u"], x["n"].lower()))
def r1(v): return None if v is None else (int(v) if abs(v - round(v)) < 1e-9 else round(v, 1))
clean = lambda t: re.sub(r"\s+", " ", t).strip()
def brand(t):
    t = re.sub(r"(?i)\b(foods?|uk|ltd\.?|limited|plc|gmbh|inc\.?|company|co\.)(?=\s|$)", "", t)
    return clean(t).strip(" ,.-")
out = []
for x in rows:
    sq = x["sq"] if x["sq"] and 0 < x["sq"] <= 2000 else None
    out.append([x["c"], clean(x["n"]), brand(x["b"]), clean(x["q"]), r1(sq), r1(x["v"][0])] + [r1(v) for v in x["v"][1:]])
json.dump({"source": "Open Food Facts (openfoodfacts.org), ODbL", "date": date, "rows": out}, open(dst, "w"), separators=(",", ":"), ensure_ascii=False)
print(len(d), "->", len(out))
