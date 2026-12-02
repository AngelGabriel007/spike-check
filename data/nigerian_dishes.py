"""Nigerian dish calories, calculated from the West African Food Composition Table (FAO/INFOODS 2019).

Method: each dish is a typical home recipe for one portion, built from WAFCT ingredient values
(per 100 g edible portion). Calories are given as a range:
  - dishes with oil: low = light-handed oil, high = generous oil (the main reason dishes vary);
  - swallows and plain staples: +/-15% for portion size.
Blood-sugar ratings are not in WAFCT; they stay as judged from published glycaemic-index research
and the carbohydrate, fibre, fat and protein computed here.

Run:  python3 -I data/nigerian_dishes.py  ->  prints a JSON array used by web/spike-check.html
"""
import json

# WAFCT 2019 code: (name, kcal, protein, fat, available carbohydrate, fibre) per 100 g
W = {
    "02_039": ("Gari (toasted fermented cassava)", 351, 1.2, 0.5, 82.9, 5.0),
    "02_020": ("Yam, boiled", 132, 2.4, 0.4, 26.8, 5.9),
    "02_036": ("Yam flour (elubo)", 327, 6.8, 0.6, 66.3, 14.4),
    "02_041": ("Cassava fermented paste (wet fufu)", 165, 1.0, 0.4, 38.7, 1.7),
    "01_043": ("Wheat flour, white", 352, 10.4, 1.8, 72.2, 2.8),
    "01_101": ("Oats, rolled", 377, 11.9, 7.8, 59.7, 10.2),
    "06_013": ("Melon seed (egusi), dried", 574, 27.6, 45.0, 11.6, 6.0),
    "06_008": ("Dika nut (ogbono), dried", 650, 7.6, 62.6, 5.5, 17.3),
    "11_004": ("Palm oil, red", 898, 0.0, 99.8, 0.0, 0.0),
    "11_010": ("Vegetable oil", 900, 0.0, 100.0, 0.0, 0.0),
    "04_116": ("Pumpkin leaves, boiled", 34, 4.3, 0.2, 2.5, 2.4),
    "04_086": ("Amaranth leaves, boiled", 42, 4.4, 0.5, 3.2, 4.1),
    "04_120": ("Waterleaf, boiled", 43, 2.5, 0.7, 4.6, 4.1),
    "04_111": ("Okra, boiled", 34, 1.7, 0.2, 4.2, 4.1),
    "07_085": ("Beef, lean, stewed", 185, 31.7, 6.4, 0.0, 0.0),
    "07_011": ("Beef, lean, grilled", 182, 31.3, 6.3, 0.0, 0.0),
    "07_134": ("Beef, minced, stewed", 242, 28.1, 14.3, 0.0, 0.0),
    "07_113": ("Goat, lean, boiled", 172, 28.6, 6.4, 0.0, 0.0),
    "07_047": ("Goat, moderately fat, boiled", 208, 26.3, 11.4, 0.0, 0.0),
    "09_053": ("Fish, whole, dried", 316, 60.4, 8.2, 0.0, 0.0),
    "09_057": ("Crayfish, dried", 322, 63.1, 4.2, 7.9, 0.0),
    "03_042": ("Locust bean, fermented (iru)", 375, 33.1, 15.6, 18.4, 14.5),
    "04_021": ("Tomato, raw", 22, 1.1, 0.2, 3.4, 1.4),
    "04_066": ("Tomato paste", 80, 3.2, 0.5, 13.6, 4.1),
    "04_047": ("Pepper, sweet red (tatashe)", 48, 2.0, 0.8, 7.1, 2.5),
    "04_049": ("Pepper, green", 34, 0.9, 0.4, 5.6, 2.4),
    "04_018": ("Onion, raw", 37, 1.1, 0.1, 7.1, 1.8),
    "01_134": ("Rice, white, boiled", 118, 2.3, 0.2, 26.4, 0.6),
    "01_136": ("Rice, red native (ofada), boiled", 141, 3.0, 0.9, 29.4, 1.6),
    "06_006": ("Coconut milk", 201, 0.1, 20.3, 3.9, 1.3),
    "03_007": ("Cowpea (beans), boiled", 122, 8.5, 0.5, 18.3, 4.7),
    "03_004": ("Cowpea (beans), dry", 325, 22.6, 1.5, 49.0, 12.6),
    "08_002": ("Egg, boiled", 150, 13.5, 10.6, 0.2, 0.0),
    "02_042": ("Plantain, ripe, raw", 143, 1.4, 0.2, 32.9, 2.3),
    "02_084": ("Plantain, deep fried", 375, 2.1, 16.9, 51.7, 3.7),
    "02_064": ("Plantain, unripe, boiled", 151, 1.8, 1.1, 30.3, 6.2),
    "13_002": ("Sugar", 400, 0.0, 0.0, 100.0, 0.0),
    "11_006": ("Margarine", 728, 0.4, 80.4, 0.8, 0.0),
    "06_027": ("Groundnut flour, full fat (for yaji)", 579, 25.9, 46.4, 9.6, 9.9),
    "01_046": ("Bread, white", 249, 7.5, 1.3, 50.5, 2.9),
    "01_045": ("Bread rolls, white", 271, 9.5, 2.7, 51.0, 2.5),
    "01_100": ("Ogi (fermented maize porridge)", 52, 1.1, 1.0, 8.8, 1.4),
    "10_016": ("Evaporated milk", 157, 7.4, 8.6, 12.6, 0.0),
    "10_002": ("Milk powder, whole", 493, 25.8, 26.8, 37.3, 0.0),
    "02_019": ("Yam, raw (for frying weight)", 126, 2.3, 0.4, 25.5, 5.6),
}

# Each dish: name, portion, ingredients [(code, grams)], oil (code, low_g, high_g) or None,
# impact, impactWhy, quality, qualityWhy, watch [(name, reason)].
# For dishes without oil, the range is +/-15% of the portion.
PALM = "Palm oil"
DISHES = [
    ("Eba (garri)", "1 fist-sized wrap, about 250g", [("02_039", 110)], None, "HIGH",
     "Cassava starch with almost no fibre, so it digests very fast.", "LIMIT",
     "Very high in fast carbs and low in protein. Eat a smaller wrap with more soup.",
     [("Garri (cassava)", "Very high glycaemic load per portion.")]),
    ("Pounded yam", "1 fist-sized wrap, about 250g", [("02_020", 250)], None, "HIGH",
     "Pounding breaks down the yam starch, making it quick to absorb.", "LIMIT",
     "Large starch portion. Pair it with a leafy soup and protein.", []),
    ("Amala (yam flour)", "1 wrap, about 250g", [("02_036", 75)], None, "MEDIUM",
     "Dried yam flour keeps more fibre than pounded yam.", "OK",
     "Lighter than eba or pounded yam, but still mostly starch.", []),
    ("Fufu (cassava)", "1 wrap, about 250g", [("02_041", 250)], None, "HIGH",
     "Fermented cassava is almost pure starch.", "LIMIT", "Low in fibre and protein.", []),
    ("Semovita", "1 wrap, about 250g", [("01_043", 75)], None, "HIGH",
     "Made from refined wheat semolina.", "LIMIT", "Refined starch, low fibre.",
     [("Refined wheat", "Refined starch digests fast and spikes blood sugar.")]),
    ("Wheat swallow", "1 wrap, about 250g", [("01_043", 75)], None, "MEDIUM",
     "Wholewheat flour has more fibre than semovita or garri.", "OK",
     "One of the better swallow choices.", []),
    ("Oat swallow", "1 wrap, about 250g", [("01_101", 75)], None, "LOW",
     "Oats are high in soluble fibre, which slows sugar release.", "GOOD",
     "A good swap for garri or pounded yam.", []),

    ("Egusi soup", "1 bowl, about 300g",
     [("06_013", 40), ("04_116", 60), ("07_085", 60), ("09_053", 10), ("09_057", 5), ("04_018", 15)],
     ("11_004", 15, 35), "LOW", "Melon seeds, leaves and protein: very little starch.", "OK",
     "Nutritious, but rich: the melon seeds and palm oil make it calorie-dense.",
     [(PALM, "Most of the calories here. Ask for less oil.")]),
    ("Efo riro", "1 bowl, about 300g",
     [("04_086", 150), ("07_085", 60), ("09_053", 10), ("09_057", 5), ("03_042", 5), ("04_047", 40), ("04_018", 15)],
     ("11_004", 15, 30), "LOW", "Mostly leafy greens and protein.", "GOOD",
     "Plenty of vegetables. Watch the oil.", [(PALM, "Most of the calories here. Ask for less oil.")]),
    ("Okra soup", "1 bowl, about 300g",
     [("04_111", 150), ("07_085", 50), ("09_053", 10), ("09_057", 5), ("04_116", 30)],
     ("11_004", 5, 15), "LOW", "Okra is high in soluble fibre, which slows digestion.", "GOOD",
     "Light and fibre-rich.", []),
    ("Ogbono soup", "1 bowl, about 300g",
     [("06_008", 25), ("07_085", 60), ("09_053", 10), ("09_057", 5), ("04_116", 30)],
     ("11_004", 15, 30), "LOW", "Seed-based, very low in starch.", "OK",
     "Filling, but ogbono and palm oil are both high in fat.", [(PALM, "Adds a lot of calories. Ask for less oil.")]),
    ("Banga soup", "1 bowl, about 300g",
     [("07_085", 50), ("09_053", 15), ("09_057", 5), ("04_018", 15)],
     ("11_004", 30, 45), "LOW", "Palm-fruit base with very little starch.", "LIMIT",
     "Very high in fat from the palm fruit.", [("Palm fruit", "Very high in fat and calories.")]),
    ("Pepper soup (goat)", "1 bowl, about 350g",
     [("07_113", 120), ("04_018", 15), ("04_049", 15)], None, "LOW",
     "Broth and protein, almost no carbs.", "GOOD", "Lean, high-protein choice.", []),
    ("Afang soup", "1 bowl, about 300g",
     [("04_120", 100), ("04_116", 60), ("07_085", 60), ("09_053", 10), ("09_057", 5)],
     ("11_004", 15, 30), "LOW", "Leafy greens and protein.", "GOOD",
     "Vegetable-rich.", [(PALM, "Most of the calories here. Ask for less oil.")]),
    ("Tomato stew", "1 ladle, about 150g",
     [("04_021", 100), ("04_047", 30), ("04_018", 15), ("04_066", 10)],
     ("11_010", 10, 25), "LOW", "Tomatoes and peppers are low in starch.", "OK",
     "Calories depend mostly on how much oil is used.",
     [("Vegetable oil", "Stews often use a lot. Skim the oil off the top.")]),

    ("Jollof rice", "1 plate, about 300g",
     [("01_134", 230), ("04_021", 40), ("04_047", 20), ("04_018", 10), ("04_066", 10)],
     ("11_010", 8, 25), "HIGH", "White rice digests quickly. Oil slows it slightly.", "OK",
     "Halve the rice and add salad or protein.", [("White rice", "High glycaemic index.")]),
    ("Fried rice", "1 plate, about 300g",
     [("01_134", 230), ("04_047", 25), ("04_049", 25), ("04_018", 10)],
     ("11_010", 12, 25), "HIGH", "White rice base.", "OK", "Has some vegetables, but oily.", []),
    ("Ofada rice and ayamase", "1 plate with stew, about 350g",
     [("01_136", 250), ("04_049", 60), ("07_085", 60), ("03_042", 5)],
     ("11_004", 25, 50), "MEDIUM", "Unpolished local rice has more fibre than white rice.", "LIMIT",
     "The ayamase stew is very oily.", [(PALM, "Ayamase uses a lot of oil.")]),
    ("Coconut rice", "1 plate, about 300g",
     [("01_134", 230), ("06_006", 60), ("04_047", 15), ("04_018", 15)],
     ("11_010", 5, 15), "HIGH", "White rice with coconut fat.", "OK", "Rich and calorie-dense.", []),

    ("Beans porridge (ewa)", "1 bowl, about 300g",
     [("03_007", 220), ("04_047", 25), ("04_018", 15), ("09_057", 5)],
     ("11_004", 10, 25), "LOW", "Beans are high in fibre and protein: a slow, steady rise.", "GOOD",
     "One of the best everyday choices.", [(PALM, "Adds calories. Go easy.")]),
    ("Moi moi", "1 wrap, about 150g",
     [("03_004", 45), ("08_002", 20), ("09_057", 5), ("04_047", 25), ("04_018", 5)],
     ("11_010", 8, 15), "LOW", "Steamed bean pudding: fibre and protein.", "GOOD", "Excellent choice.", []),
    ("Akara", "5 balls, about 120g",
     [("03_004", 50), ("04_018", 10), ("04_047", 5)],
     ("11_010", 15, 25), "LOW", "Bean-based, but deep-fried.", "OK", "Good protein, but fried.",
     [("Deep frying", "Absorbs oil, which raises calories sharply.")]),

    ("Boiled yam", "3 slices, about 250g", [("02_020", 250)], None, "MEDIUM",
     "Whole boiled yam releases sugar more slowly than pounded yam.", "OK",
     "Pair it with egg sauce or vegetables.", []),
    ("Yam porridge (asaro)", "1 bowl, about 350g",
     [("02_020", 250), ("04_021", 30), ("04_047", 20), ("09_057", 5), ("04_018", 10)],
     ("11_004", 10, 25), "HIGH", "Mashed yam cooked soft digests quickly.", "OK", "Starchy and oily.",
     [(PALM, "Adds calories. Go easy.")]),
    ("Fried plantain (dodo)", "1 plantain, about 150g", [("02_042", 150)],
     ("11_010", 12, 36), "MEDIUM", "Ripe plantain is sweet; frying adds fat, which slows it slightly.", "LIMIT",
     "Grill or boil it instead.", [("Deep frying", "Absorbs oil, which raises calories sharply.")]),
    ("Boiled unripe plantain", "1 plantain, about 150g", [("02_064", 150)], None, "LOW",
     "Unripe plantain is rich in resistant starch.", "GOOD", "A good swap for ripe or fried plantain.", []),

    ("Puff-puff", "5 pieces, about 100g", [("01_043", 45), ("13_002", 8)],
     ("11_010", 12, 20), "HIGH", "Sweet fried dough made with white flour and sugar.", "LIMIT", "A treat food.",
     [("White flour", "Refined starch digests fast and spikes blood sugar."), ("Added sugar", "Raises blood sugar quickly."),
      ("Deep frying", "Absorbs oil, which raises calories sharply.")]),
    ("Chin chin", "1 handful, about 50g", [("01_043", 30), ("13_002", 6), ("11_006", 4), ("10_002", 3)],
     ("11_010", 5, 9), "HIGH", "Fried, sweetened flour.", "LIMIT", "Easy to overeat.",
     [("White flour", "Refined starch digests fast and spikes blood sugar."), ("Added sugar", "Raises blood sugar quickly.")]),
    ("Meat pie", "1 pie, about 120g", [("01_043", 50), ("07_134", 25), ("02_019", 20)],
     ("11_006", 20, 28), "MEDIUM", "Pastry is refined flour and fat.", "LIMIT", "High in fat.",
     [("White flour", "Refined starch digests fast and spikes blood sugar.")]),
    ("Suya (beef)", "1 stick, about 100g", [("07_011", 85), ("06_027", 12)],
     ("11_010", 2, 5), "LOW", "Grilled meat with a peanut spice mix.", "GOOD", "High protein.", []),
    ("Agege bread", "2 slices, about 100g", [("01_046", 100)], None, "HIGH",
     "Soft white bread with added sugar.", "LIMIT", "Refined and sweetened.",
     [("White flour", "Refined starch digests fast and spikes blood sugar."), ("Added sugar", "Raises blood sugar quickly.")]),
    ("Pap (ogi/akamu) with milk and sugar", "1 bowl, about 300ml", [("01_100", 300), ("10_016", 30), ("13_002", 10)],
     None, "HIGH", "Fermented maize starch plus sugar.", "OK",
     "Skip the sugar or add groundnuts to slow it down.", [("Added sugar", "Raises blood sugar quickly.")]),
]


def totals(items):
    t = [0.0] * 5
    for code, g in items:
        _, kcal, p, f, cho, fib = W[code]
        for i, v in enumerate((kcal, p, f, cho, fib)):
            t[i] += v * g / 100
    return t


out = []
for name, portion, ings, oil, impact, iwhy, quality, qwhy, watch in DISHES:
    base = totals(ings)
    if oil:
        lo = totals(ings + [(oil[0], oil[1])])
        hi = totals(ings + [(oil[0], oil[2])])
    else:
        lo = [v * 0.85 for v in base]
        hi = [v * 1.15 for v in base]
    mid = [(a + b) / 2 for a, b in zip(lo, hi)]
    def r10(x): return int(round(x / 10.0) * 10)
    out.append({
        "name": name, "portion": portion,
        "low": r10(lo[0]), "high": r10(hi[0]),
        "carbs": round(mid[3]), "fibre": round(mid[4]), "protein": round(mid[1]), "fat": round(mid[2]),
        "impact": impact, "impactWhy": iwhy, "quality": quality, "qualityWhy": qwhy,
        "watch": [{"name": a, "reason": b} for a, b in watch],
        "recipe": [str(g) + " g " + W[c][0][0].lower() + W[c][0][1:] for c, g in ings] + ([str(oil[1]) + "–" + str(oil[2]) + " g " + W[oil[0]][0].lower()] if oil else []),
    })

print(json.dumps(out, ensure_ascii=False))
