#!/usr/bin/env python3
"""Makes the resources for the gate row added in Stargate Nox 1.3.0.

Run from the project folder:  python3 tools/make_resources.py
It writes textures, block states, models, loot tables, recipes and names
under src/main/resources. The DHD textures are recoloured from the
SGCraft DHD textures already in the mod (MIT, see LICENSE-SGCraft.txt).
"""
import json
import math
import os
import random

from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources")
ASSETS = os.path.join(ROOT, "assets", "stargatenox")
DATA = os.path.join(ROOT, "data", "stargatenox")
TEX = os.path.join(ASSETS, "textures")

GATES = {
    # id: (name, ring colour, chevron colour, horizon centre, horizon edge, recipe block)
    "milky_way": ("Milky Way", (150, 152, 160), (255, 132, 40), (150, 196, 255), (40, 86, 196), "minecraft:polished_deepslate"),
    "movie": ("Movie", (128, 110, 90), (255, 180, 80), (150, 196, 255), (40, 86, 196), "minecraft:smooth_sandstone"),
    "pegasus": ("Pegasus", (150, 170, 196), (100, 196, 255), (170, 224, 255), (36, 120, 210), "minecraft:prismarine_bricks"),
    "ori": ("Ori", (56, 54, 62), (214, 232, 255), (236, 240, 255), (140, 156, 214), "minecraft:crying_obsidian"),
    "universe": ("Universe", (86, 88, 94), (255, 255, 255), (176, 200, 240), (60, 82, 150), "minecraft:black_concrete"),
}

DHDS = {
    # id: (name, top dark/light, side dark/light, block dark/light, dome dark/light, speckle, recipe extras)
    "movie_dhd": ("Movie DHD", ((52, 34, 18), (220, 166, 96)), ((60, 40, 22), (176, 124, 72)), ((92, 76, 58), (196, 172, 140)),
                  ((120, 10, 6), (255, 86, 64)), False, ["minecraft:copper_ingot", "minecraft:red_dye"]),
    "pegasus_dhd": ("Pegasus DHD", ((22, 32, 50), (156, 192, 226)), ((30, 42, 58), (122, 152, 184)), ((70, 80, 96), (172, 182, 198)),
                    ((10, 40, 140), (130, 208, 255)), False, ["minecraft:prismarine_crystals", "minecraft:blue_dye"]),
    "ori_dhd": ("Ori DHD", ((12, 10, 14), (236, 196, 96)), ((10, 10, 12), (74, 68, 78)), ((20, 20, 24), (92, 92, 102)),
                ((150, 150, 172), (255, 255, 255)), False, ["minecraft:gold_ingot", "minecraft:glowstone_dust"]),
    "universe_dhd": ("Universe DHD", ((22, 22, 24), (176, 176, 176)), ((24, 24, 26), (112, 112, 114)), ((40, 40, 42), (132, 132, 134)),
                     ((10, 90, 20), (150, 255, 128)), True, ["minecraft:black_dye", "minecraft:lime_dye"]),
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


def recolour(src, dark, light, speckle=False, seed=0, stretch=True):
    """Maps an image's brightness onto a dark-to-light colour ramp."""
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


def gate_icon(ring, chevron, centre, edge, universe=False):
    size = 32
    im = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = im.load()
    rng = random.Random(hash(ring) & 0xFFFF)
    c = 15.5
    outline = tuple(max(0, v // 3) for v in ring)
    for y in range(size):
        for x in range(size):
            dx, dy = x - c, y - c
            d = math.hypot(dx, dy)
            if d > 15.6:
                continue
            if d > 14.6 or 9.6 < d <= 10.6:
                px[x, y] = outline + (255,)
            elif d > 10.6:
                shade = 1.0 + rng.choice((-0.08, 0, 0, 0.06)) - 0.12 * (dy / 15.0)
                px[x, y] = tuple(max(0, min(255, int(v * shade))) for v in ring) + (255,)
            else:
                t = d / 9.6
                col = lerp(centre, edge, t)
                swirl = math.sin(math.atan2(dy, dx) * 3 + d * 0.9)
                if swirl > 0.82 and d < 8.5:
                    col = lerp(col, (255, 255, 255), 0.55)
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


def row_icon():
    size = 32
    im = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = im.load()
    colours = [GATES[g] for g in ("milky_way", "pegasus", "universe")]
    for i, (name, ring, chev, centre, edge, _) in enumerate(colours):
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

    for gid, (name, ring, chev, centre, edge, block) in GATES.items():
        bid = gid + "_stargate"
        gate_icon(ring, chev, centre, edge, universe=(gid == "universe")).save(os.path.join(TEX, "item", bid + ".png"))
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
    for did, (name, top, side, blk, dome, speckle, extras) in DHDS.items():
        recolour(os.path.join(sg, "sg_dhd_top.png"), *top, speckle=speckle, seed=1).save(os.path.join(sg, did + "_top.png"))
        recolour(os.path.join(sg, "sg_dhd_side.png"), *side, speckle=speckle, seed=2).save(os.path.join(sg, did + "_side.png"))
        recolour(os.path.join(sg, "sg_dhd_block.png"), *blk, speckle=speckle, seed=3).save(os.path.join(sg, did + "_block.png"))
        recolour(os.path.join(sg, "sg_dhd_button.png"), *dome).save(os.path.join(sg, did + "_button.png"))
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
    write_json(os.path.join(DATA, "recipes", "gate_row.json"), {
        "type": "minecraft:crafting_shapeless",
        "category": "misc",
        "ingredients": [{"item": f"stargatenox:{g}_stargate"} for g in GATES]
        + [{"item": "stargatenox:dhd"}] + [{"item": "minecraft:stone_bricks"}] * 3,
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
