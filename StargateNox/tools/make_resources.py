#!/usr/bin/env python3
"""Makes the resources for the gate row added in Stargate Nox 1.3.0, and the
Tollan and Infinity gates added in 1.4.0.

Run from the project folder:  python3 tools/make_resources.py
It writes textures, block states, models, loot tables, recipes and names
under src/main/resources. The DHD textures are recoloured from the
SGCraft DHD textures already in the mod (MIT, see LICENSE-SGCraft.txt).
"""
import json
import math
import os
import random
from collections import deque

from PIL import Image, ImageFilter

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources")
ASSETS = os.path.join(ROOT, "assets", "stargatenox")
DATA = os.path.join(ROOT, "data", "stargatenox")
TEX = os.path.join(ASSETS, "textures")

GATES = {
    # id: (name, ring colour, chevron colour, horizon centre, horizon edge, recipe block[, icon options])
    "milky_way": ("Milky Way", (150, 152, 160), (255, 132, 40), (150, 196, 255), (40, 86, 196), "minecraft:polished_deepslate"),
    "movie": ("Movie", (128, 110, 90), (255, 180, 80), (150, 196, 255), (40, 86, 196), "minecraft:smooth_sandstone"),
    "pegasus": ("Pegasus", (150, 170, 196), (100, 196, 255), (170, 224, 255), (36, 120, 210), "minecraft:prismarine_bricks"),
    "ori": ("Ori", (56, 54, 62), (214, 232, 255), (236, 240, 255), (140, 156, 214), "minecraft:crying_obsidian"),
    "universe": ("Universe", (86, 88, 94), (255, 255, 255), (176, 200, 240), (60, 82, 150), "minecraft:black_concrete"),
    "tollan": ("Tollan", (208, 214, 224), (143, 214, 255), (196, 228, 255), (52, 120, 214), "minecraft:smooth_quartz",
               {"slim": True}),
    "infinity": ("Infinity", (186, 196, 214), (214, 242, 60), (246, 249, 253), (170, 202, 236), "minecraft:calcite",
                 {"ink": (20, 22, 30)}),
}

DHDS = {
    # id: (name, top dark/light, side dark/light, block dark/light, dome dark/light, speckle, recipe extras[, steps])
    # steps: shades of colour, for a flat cartoon look
    "movie_dhd": ("Movie DHD", ((52, 34, 18), (220, 166, 96)), ((60, 40, 22), (176, 124, 72)), ((92, 76, 58), (196, 172, 140)),
                  ((120, 10, 6), (255, 86, 64)), False, ["minecraft:copper_ingot", "minecraft:red_dye"]),
    "pegasus_dhd": ("Pegasus DHD", ((22, 32, 50), (156, 192, 226)), ((30, 42, 58), (122, 152, 184)), ((70, 80, 96), (172, 182, 198)),
                    ((10, 40, 140), (130, 208, 255)), False, ["minecraft:prismarine_crystals", "minecraft:blue_dye"]),
    "ori_dhd": ("Ori DHD", ((12, 10, 14), (236, 196, 96)), ((10, 10, 12), (74, 68, 78)), ((20, 20, 24), (92, 92, 102)),
                ((150, 150, 172), (255, 255, 255)), False, ["minecraft:gold_ingot", "minecraft:glowstone_dust"]),
    "universe_dhd": ("Universe DHD", ((22, 22, 24), (176, 176, 176)), ((24, 24, 26), (112, 112, 114)), ((40, 40, 42), (132, 132, 134)),
                     ((10, 90, 20), (150, 255, 128)), True, ["minecraft:black_dye", "minecraft:lime_dye"]),
    "tollan_dhd": ("Tollan DHD", ((64, 74, 90), (238, 242, 248)), ((80, 88, 102), (216, 222, 232)), ((108, 116, 130), (228, 232, 240)),
                   ((16, 84, 168), (176, 232, 255)), False, ["minecraft:quartz", "minecraft:light_blue_dye"]),
    # pale where the SGCraft DHD is dark and ink where it is light, like the cartoon
    "infinity_dhd": ("Infinity DHD", ((226, 232, 242), (24, 26, 34)), ((206, 214, 228), (30, 32, 42)), ((216, 222, 234), (30, 34, 44)),
                     ((70, 100, 8), (238, 255, 128)), False, ["minecraft:lime_dye", "minecraft:ink_sac"], 4),
}


def write_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2)
        f.write("\n")


def lum(c):
    return (0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]) / 255.0


def lerp(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


def recolour(src, dark, light, speckle=False, seed=0, stretch=True, steps=0):
    """Maps an image's brightness onto a dark-to-light colour ramp (in steps shades, if steps)."""
    im = Image.open(src).convert("RGBA")
    px = im.load()
    ls = [lum(px[x, y]) for y in range(im.height) for x in range(im.width) if px[x, y][3] > 0]
    lo, hi = (min(ls), max(ls)) if stretch and ls else (0.0, 1.0)
    rng = random.Random(seed)
    out = Image.new("RGBA", im.size)
    op = out.load()
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = px[x, y]
            t = (lum((r, g, b)) - lo) / max(1e-6, hi - lo)
            if speckle:
                t += rng.choice((-0.16, -0.08, 0, 0, 0, 0.08, 0.2))
            t = max(0.0, min(1.0, t))
            if steps:
                t = round(t * (steps - 1)) / (steps - 1)
            op[x, y] = lerp(dark, light, t) + (a,)
    return out


def demossed_band():
    band = Image.open(os.path.join(TEX, "entity", "gate_nox_outer.png")).convert("RGBA")
    stone = Image.open(os.path.join(TEX, "block", "gate_stone.png")).convert("RGBA")
    bp, sp = band.load(), stone.load()
    for y in range(band.height):
        for x in range(band.width):
            r, g, b, a = bp[x, y]
            if g > r + 8 and g > b + 8:
                sr, sg, sb, _ = sp[x % stone.width, y % stone.height]
                bp[x, y] = (sr, sg, sb, a)
    band.save(os.path.join(TEX, "entity", "gate_band.png"))


def gate_icon(ring, chevron, centre, edge, universe=False, slim=False, ink=None):
    size = 32
    im = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = im.load()
    rng = random.Random(hash(ring) & 0xFFFF)
    c = 15.5
    outline = ink or tuple(max(0, v // 3) for v in ring)
    # the slim Tollan ring leaves a wider opening
    hole = 11.6 if slim else 10.6
    for y in range(size):
        for x in range(size):
            dx, dy = x - c, y - c
            d = math.hypot(dx, dy)
            if d > 15.6:
                continue
            if d > 14.6 or hole - 1.0 < d <= hole:
                px[x, y] = outline + (255,)
            elif d > hole:
                shade = 1.0 + rng.choice((-0.08, 0, 0, 0.06)) - 0.12 * (dy / 15.0)
                if ink or slim:
                    shade = 1.0 - 0.06 * (dy / 15.0)
                px[x, y] = tuple(max(0, min(255, int(v * shade))) for v in ring) + (255,)
            else:
                t = d / (hole - 1.0)
                col = lerp(centre, edge, t)
                swirl = math.sin(math.atan2(dy, dx) * 3 + d * 0.9)
                if swirl > 0.82 and d < hole - 2.1:
                    # Infinity's whirlpool has ink lines; the others white streaks
                    col = ink if ink else lerp(col, (255, 255, 255), 0.55)
                px[x, y] = col + (255,)
    for k in range(9):
        a = math.radians(90 - 40 * k)
        cx, cy = c + 12.6 * math.cos(a), c - 12.6 * math.sin(a)
        for y in range(size):
            for x in range(size):
                ddx, ddy = x - cx, y - cy
                if universe:
                    # a small triangle pointing at the centre
                    ux, uy = -math.cos(a), math.sin(a)
                    along = ddx * ux + ddy * uy
                    across = abs(-ddx * uy + ddy * ux)
                    inside = -1.4 <= along <= 1.6 and across <= (1.6 - along) * 0.75
                else:
                    inside = abs(ddx) <= 1.2 and abs(ddy) <= 1.2
                if inside:
                    px[x, y] = chevron + (255,)
    return im


def ink_glyphs():
    """gate_glyphs_ink.png: the gate's glyphs as black ink on white, for the Infinity gate.

    The glyphs in gate_glyphs.png are carved strokes, a little lighter than the stone round them.
    Strokes are found as what is lighter than the blurred stone, at four times the size so the
    lines come out smooth; specks of the stone's own grain are dropped; the result is drawn black
    on white at twice the size of the original.
    """
    src = Image.open(os.path.join(TEX, "entity", "gate_glyphs.png")).convert("L")
    scale = 4
    size = src.width * scale
    big = src.resize((size, size), Image.BICUBIC)
    lum_px = big.load()
    blur = big.filter(ImageFilter.GaussianBlur(5 * scale)).load()
    cell = 32 * scale
    edge = 3 * scale
    ink = [[0.0] * size for _ in range(size)]
    for y in range(size):
        for x in range(size):
            if min(x % cell, y % cell) < edge or max(x % cell, y % cell) >= cell - edge:
                continue
            ink[y][x] = max(0.0, min(1.0, (lum_px[x, y] - blur[x, y] - 7.0) / 7.0))
    # keep the strokes: the strong parts that make up more than a speck
    label = [[0] * size for _ in range(size)]
    keep = set()
    n = 0
    for y in range(size):
        for x in range(size):
            if ink[y][x] > 0.5 and not label[y][x]:
                n += 1
                label[y][x] = n
                todo = deque([(x, y)])
                count = 0
                while todo:
                    cx, cy = todo.popleft()
                    count += 1
                    for nx, ny in ((cx + 1, cy), (cx - 1, cy), (cx, cy + 1), (cx, cy - 1)):
                        if 0 <= nx < size and 0 <= ny < size and ink[ny][nx] > 0.5 and not label[ny][nx]:
                            label[ny][nx] = n
                            todo.append((nx, ny))
                if count > 260:
                    keep.add(n)
    kept = Image.new("L", (size, size), 0)
    kp = kept.load()
    for y in range(size):
        for x in range(size):
            if label[y][x] in keep:
                kp[x, y] = 255
    near = kept.filter(ImageFilter.MaxFilter(5)).load()
    out = Image.new("L", (size, size), 255)
    op = out.load()
    for y in range(size):
        for x in range(size):
            if near[x, y]:
                op[x, y] = int(255 - ink[y][x] * (255 - 16))
    out = out.resize((src.width * 2, src.height * 2), Image.LANCZOS)
    out.convert("RGBA").save(os.path.join(TEX, "entity", "gate_glyphs_ink.png"))


def row_icon():
    size = 32
    im = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = im.load()
    colours = [GATES[g] for g in ("milky_way", "pegasus", "universe")]
    for i, (name, ring, chev, centre, edge, *_) in enumerate(colours):
        cx, cy = 5.5 + i * 10.5, 15.0
        for y in range(size):
            for x in range(size):
                d = math.hypot(x - cx, y - cy)
                if d <= 5.2:
                    if d > 4.6 or 2.6 < d <= 3.2:
                        px[x, y] = tuple(v // 3 for v in ring) + (255,)
                    elif d > 3.2:
                        px[x, y] = ring + (255,)
                    else:
                        px[x, y] = lerp(centre, edge, d / 2.6) + (255,)
        for k in range(3):
            a = math.radians(90 - 120 * k + 60)
            x, y = int(round(cx + 3.9 * math.cos(a))), int(round(cy - 3.9 * math.sin(a)))
            px[x, y] = chev + (255,)
        # a DHD in front of each gate
        for y in range(24, 27):
            for x in range(int(cx) - 1, int(cx) + 2):
                px[x, y] = (150, 104, 60, 255) if y > 24 else (230, 60, 40, 255)
    for y in range(27, 31):
        for x in range(0, 32):
            brick = (y - 27) // 2
            seam = (x + (4 if brick else 0)) % 8 == 0 or y in (28, 30)
            px[x, y] = (88, 88, 90, 255) if seam else (132, 132, 134, 255)
    return im


def main():
    demossed_band()

    lang_path = os.path.join(ASSETS, "lang", "en_us.json")
    with open(lang_path, encoding="utf-8") as f:
        lang = json.load(f)

    ink_glyphs()

    for gid, (name, ring, chev, centre, edge, block, *icon) in GATES.items():
        bid = gid + "_stargate"
        opts = icon[0] if icon else {}
        gate_icon(ring, chev, centre, edge, universe=(gid == "universe"), **opts).save(os.path.join(TEX, "item", bid + ".png"))
        write_json(os.path.join(ASSETS, "blockstates", bid + ".json"),
                   {"variants": {f"facing={d}": {"model": f"stargatenox:block/{bid}"} for d in ("north", "east", "south", "west")}})
        write_json(os.path.join(ASSETS, "models", "block", bid + ".json"), {"textures": {"particle": "stargatenox:block/gate_stone"}})
        write_json(os.path.join(ASSETS, "models", "item", bid + ".json"),
                   {"parent": "item/generated", "textures": {"layer0": f"stargatenox:item/{bid}"}})
        write_json(os.path.join(DATA, "loot_tables", "blocks", bid + ".json"), loot(bid))
        write_json(os.path.join(DATA, "recipes", bid + ".json"), {
            "type": "minecraft:crafting_shaped",
            "category": "misc",
            "pattern": ["XOX", "IEI", "XOX"],
            "key": {
                "X": {"item": block},
                "O": {"item": "minecraft:obsidian"},
                "I": {"item": "minecraft:iron_block"},
                "E": {"item": "minecraft:ender_eye"},
            },
            "result": {"item": f"stargatenox:{bid}"},
        })
        lang[f"block.stargatenox.{bid}"] = f"{name} Stargate"

    sg = os.path.join(TEX, "block")
    for did, (name, top, side, blk, dome, speckle, extras, *more) in DHDS.items():
        steps = more[0] if more else 0
        recolour(os.path.join(sg, "sg_dhd_top.png"), *top, speckle=speckle, seed=1, steps=steps).save(os.path.join(sg, did + "_top.png"))
        recolour(os.path.join(sg, "sg_dhd_side.png"), *side, speckle=speckle, seed=2, steps=steps).save(os.path.join(sg, did + "_side.png"))
        recolour(os.path.join(sg, "sg_dhd_block.png"), *blk, speckle=speckle, seed=3, steps=steps).save(os.path.join(sg, did + "_block.png"))
        recolour(os.path.join(sg, "sg_dhd_button.png"), *dome, steps=steps).save(os.path.join(sg, did + "_button.png"))
        write_json(os.path.join(ASSETS, "blockstates", did + ".json"), {"variants": {
            "facing=south": {"model": f"stargatenox:block/{did}"},
            "facing=west": {"model": f"stargatenox:block/{did}", "y": 90},
            "facing=north": {"model": f"stargatenox:block/{did}", "y": 180},
            "facing=east": {"model": f"stargatenox:block/{did}", "y": 270},
        }})
        write_json(os.path.join(ASSETS, "models", "block", did + ".json"), {
            "parent": "minecraft:block/block",
            "loader": "forge:obj",
            "model": "stargatenox:models/block/sg_dhd.obj",
            "flip_v": False,
            "automatic_culling": False,
            "shade_quads": True,
            "render_type": "minecraft:cutout",
            "textures": {
                "top": f"stargatenox:block/{did}_top",
                "side": f"stargatenox:block/{did}_side",
                "block": f"stargatenox:block/{did}_block",
                "button": f"stargatenox:block/{did}_button",
                "particle": f"stargatenox:block/{did}_side",
            },
        })
        write_json(os.path.join(ASSETS, "models", "item", did + ".json"), {"parent": f"stargatenox:block/{did}"})
        write_json(os.path.join(DATA, "loot_tables", "blocks", did + ".json"), loot(did))
        write_json(os.path.join(DATA, "recipes", did + ".json"), {
            "type": "minecraft:crafting_shapeless",
            "category": "misc",
            "ingredients": [{"item": "stargatenox:dhd"}] + [{"item": e} for e in extras],
            "result": {"item": f"stargatenox:{did}"},
        })
        lang[f"block.stargatenox.{did}"] = name

    row_icon().save(os.path.join(TEX, "item", "gate_row.png"))
    write_json(os.path.join(ASSETS, "models", "item", "gate_row.json"),
               {"parent": "item/generated", "textures": {"layer0": "stargatenox:item/gate_row"}})
    # one of each gate in the row, and a DHD: nine items, a full crafting grid
    write_json(os.path.join(DATA, "recipes", "gate_row.json"), {
        "type": "minecraft:crafting_shapeless",
        "category": "misc",
        "ingredients": [{"item": f"stargatenox:{g}_stargate"} for g in GATES]
        + [{"item": "stargatenox:nox_stargate"}, {"item": "stargatenox:dhd"}],
        "result": {"item": "stargatenox:gate_row"},
    })
    lang["item.stargatenox.gate_row"] = "Gate Row"

    write_json(lang_path, lang)


def loot(item):
    return {
        "type": "minecraft:block",
        "pools": [{
            "rolls": 1,
            "entries": [{"type": "minecraft:item", "name": f"stargatenox:{item}"}],
            "conditions": [{"condition": "minecraft:survives_explosion"}],
        }],
    }


if __name__ == "__main__":
    main()
