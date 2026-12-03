"""Step 1 of 2: stream the Open Food Facts CSV export and keep UK products with label nutrition.

Run:  curl -sL https://static.openfoodfacts.org/data/en.openfoodfacts.org.products.csv.gz | gunzip | python3 -I data/off_uk_filter.py uk_raw.json
"""
import csv, sys, json
csv.field_size_limit(10**9)
sys.stdin.reconfigure(errors="replace")
r = csv.reader((l.replace("\0", "") for l in sys.stdin), delimiter="\t", quoting=csv.QUOTE_NONE)
hdr = next(r); ix = {k: i for i, k in enumerate(hdr)}
NUM = ["energy-kcal_100g","carbohydrates_100g","sugars_100g","fiber_100g","proteins_100g","fat_100g","saturated-fat_100g","salt_100g"]
need = ["code","product_name","brands","countries_tags","serving_size","serving_quantity","unique_scans_n","quantity"] + NUM
missing = [k for k in need if k not in ix]
if missing: sys.exit("missing columns: %s" % missing)
def num(v):
    try:
        f = float(v); return f if f == f else None
    except Exception: return None
out = []; n = 0
for row in r:
    n += 1
    if len(row) < len(hdr): continue
    g = lambda k: row[ix[k]]
    if "en:united-kingdom" not in g("countries_tags"): continue
    name = g("product_name").strip(); code = g("code").strip()
    if not name or not code.isdigit(): continue
    v = [num(g(k)) for k in NUM]
    kcal, carb = v[0], v[1]
    if kcal is None or carb is None or not (0 <= kcal <= 950) or not (0 <= carb <= 100): continue
    if any(x is not None and (x < 0 or x > 100) for x in v[1:]): continue
    out.append({"c": code, "n": name[:80], "b": g("brands").split(",")[0].strip()[:40], "q": g("quantity").strip()[:20],
                "s": g("serving_size").strip()[:30], "sq": num(g("serving_quantity")), "u": int(num(g("unique_scans_n")) or 0), "v": v})
json.dump(out, open(sys.argv[1], "w"))
print("rows read", n, "kept", len(out), file=sys.stderr)
