#!/usr/bin/env python3
"""Phần 3: hũ đại, máy móc, điện, bẫy 3x3x3, ngâm cồn, giáp/vũ khí từ bọ, đột biến; vẽ lại khối đặc."""
import json, random
from PIL import Image
from assetlib import *

def el(a, b, key): return box(a, b, key)
def cut(name, textures, boxes, particle=None):
    tx = {k: T(v) for k, v in textures.items()}
    tx["particle"] = T(particle) if particle else next(iter(tx.values()))
    model(name, {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": tx, "elements": boxes})
def pal(*rows_colors):  # vẽ pixel art từ lưới ký tự
    rows, colors = rows_colors
    img = blank()
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in colors: rect(img, (x, y, x, y), colors[ch])
    return img

# ---------- texture khối ----------
def metal(base, edge, seed):
    img = noise(base, 7, seed)
    for i in range(16):
        for p in ((i, 0), (i, 15), (0, i), (15, i)): rect(img, p + p, edge)
    for p in ((2, 2), (13, 2), (2, 13), (13, 13)): rect(img, p + p, "d7dadd")
    return img
btex("machine", metal("8b929a", "5a6068", 3))
btex("machine_dark", metal("454b52", "2b2f34", 4))
btex("copper_coil", noise("c1703f", 16, 5))
cable = noise("2b2b30", 6, 6)
for x in range(0, 16, 4): line(cable, [(x, 0), (x, 15)], "c1703f")
btex("cable", cable)
solar = noise("16336b", 8, 7)
for k in (0, 5, 10, 15):
    line(solar, [(k, 0), (k, 15)], "9fb4d6"); line(solar, [(0, k), (15, k)], "9fb4d6")
btex("solar_cell", solar)
mesh = blank()
for k in range(0, 16, 3):
    line(mesh, [(k, 0), (k, 15)], "c9c3a8"); line(mesh, [(0, k), (15, k)], "c9c3a8")
btex("mesh", mesh)
liquid = blank()
for y in range(16):
    for x in range(16):
        if (x + y) % 2 == 0: rect(liquid, (x, y, x, y), "d8a23c" if y > 1 else "f3d27a")
btex("ethanol_liquid", liquid)
for n, c in enumerate(("5a2a2a", "d6a13a", "a8c94a", "55c95a")):
    img = metal("3d4a3f", "222a24", 8)
    rect(img, (4, 5, 11, 10), "151515"); rect(img, (5, 6, 5 + n * 2, 9), c)
    btex(f"battery_{n}", img)
burner = metal("6f7379", "45494f", 9); rect(burner, (3, 7, 12, 13), "1b1b1b")
for x in (5, 8, 11): line(burner, [(x, 7), (x, 13)], "55595f")
btex("burner_off", burner)
fire = burner.copy()
for x in (4, 6, 7, 9, 10): rect(fire, (x, 10, x, 13), "ff8a1c"); rect(fire, (x, 12, x, 13), "ffd23c")
btex("burner_on", fire)
wall = noise("8d8f8c", 10, 10)
for y in (0, 8): line(wall, [(0, y), (15, y)], "5f625f")
rect(wall, (6, 6, 9, 9), "4b4e52"); rect(wall, (7, 7, 8, 8), "c1703f")
btex("conduit", wall)
shade = noise("3f5c3a", 10, 11)
for x in range(0, 16, 4): line(shade, [(x, 0), (x, 15)], "24381f")
btex("shade_cloth", shade)
btex("trap_wood", bark("8a6a3f", "5b4326", 12))
hole = noise("1c120a", 5, 13); btex("dark_hole", hole)

# ---------- hũ đại 5 lít ----------
J = {"glass": "minecraft:block/glass", "lid": "minecraft:block/cyan_concrete", "hole": "minecraft:block/black_concrete",
     "base": "minecraft:block/white_stained_glass"}
jar = [el((0.5, 0, 0.5), (15.5, 1, 15.5), "base"), el((0.5, 1, 0.5), (1, 14, 15.5), "glass"),
       el((15, 1, 0.5), (15.5, 14, 15.5), "glass"), el((1, 1, 0.5), (15, 14, 1), "glass"),
       el((1, 1, 15), (15, 14, 15.5), "glass"), el((0, 14, 0), (16, 15.5, 16), "lid")]
jar += [el((x, 15.5, z), (x + 1.5, 15.7, z + 1.5), "hole") for x in (3, 7.25, 11.5) for z in (3, 7.25, 11.5)]
cut("rearing_jar_5000ml", J, jar, "minecraft:block/glass")
blockstate("rearing_jar_5000ml"); block_item("rearing_jar_5000ml")

# ---------- hộp ngâm cồn ----------
E = {"glass": "minecraft:block/glass", "metal": "machine", "liquid": "ethanol_liquid", "dark": "machine_dark"}
eth = [el((2, 0, 3), (14, 1, 13), "dark"), el((2, 1, 3), (2.5, 12, 13), "glass"), el((13.5, 1, 3), (14, 12, 13), "glass"),
       el((2.5, 1, 3), (13.5, 12, 3.5), "glass"), el((2.5, 1, 12.5), (13.5, 12, 13), "glass"),
       el((1.75, 12, 2.75), (14.25, 13, 13.25), "metal"), el((6.5, 13, 6.5), (9.5, 14, 9.5), "dark")]
cut("ethanol_box", E, eth, "machine")
cut("ethanol_box_full", E, eth + [el((2.6, 1, 3.6), (13.4, 10, 12.4), "liquid")], "machine")
blockstate("ethanol_box", {f"look={i},waterlogged={w}": {"model": NS + ("block/ethanol_box" if i == 0 else "block/ethanol_box_full")}
                           for i in range(4) for w in ("false", "true")})
block_item("ethanol_box")

# ---------- máy ----------
M = {"m": "machine", "d": "machine_dark", "c": "copper_coil", "h": "dark_hole"}
cut("material_crusher", M, [el((2, 0, 2), (4, 4, 4), "d"), el((12, 0, 2), (14, 4, 4), "d"), el((2, 0, 12), (4, 4, 14), "d"),
    el((12, 0, 12), (14, 4, 14), "d"), el((1, 4, 1), (15, 10, 15), "m"), el((3, 10, 3), (13, 11, 13), "d"),
    el((3, 11, 3), (13, 14, 4), "m"), el((3, 11, 12), (13, 14, 13), "m"), el((3, 11, 4), (4, 14, 12), "m"),
    el((12, 11, 4), (13, 14, 12), "m"), el((4, 11, 4), (12, 11.2, 12), "h"), el((15, 6, 7), (16, 8, 9), "c"),
    el((15, 8, 7.5), (16, 12, 8.5), "c"), el((5, 5, 0.6), (11, 7, 1), "h")])
blockstate("material_crusher"); block_item("material_crusher")
for suffix, front in (("", "burner_off"), ("_on", "burner_on")):
    cut("fuel_generator" + suffix, dict(M, f=front), [el((1, 0, 2), (15, 10, 14), "m"), el((3, 1, 1.6), (13, 9, 2), "f"),
        el((2, 10, 3), (9, 12, 13), "d"), el((11, 10, 9), (14, 13, 12), "d"), el((2, 12, 4), (3, 13, 12), "c"),
        el((5, 12, 4), (6, 13, 12), "c"), el((8, 12, 4), (9, 13, 12), "c")], "machine")
blockstate("fuel_generator", {f"look={i},waterlogged={w}": {"model": NS + "block/fuel_generator" + ("_on" if i == 1 else "")}
                              for i in range(4) for w in ("false", "true")})
block_item("fuel_generator")
cut("solar_panel", dict(M, s="solar_cell"), [el((6, 0, 6), (10, 3, 10), "d"), el((3, 0, 3), (13, 1, 13), "d"),
    el((0, 3, 0), (16, 5, 16), "m"), el((0.5, 5, 0.5), (15.5, 5.3, 15.5), "s")], "solar_cell")
blockstate("solar_panel"); block_item("solar_panel")
cut("bio_generator", dict(M, n="mesh"), [el((2, 0, 2), (14, 3, 14), "d"), el((2, 13, 2), (14, 15, 14), "m"),
    el((2, 3, 2), (3, 13, 3), "c"), el((13, 3, 2), (14, 13, 3), "c"), el((2, 3, 13), (3, 13, 14), "c"),
    el((13, 3, 13), (14, 13, 14), "c"), el((3, 3, 2.2), (13, 13, 2.3), "n"), el((3, 3, 13.7), (13, 13, 13.8), "n"),
    el((2.2, 3, 3), (2.3, 13, 13), "n"), el((13.7, 3, 3), (13.8, 13, 13), "n"), el((4, 3, 4), (12, 3.4, 12), "c")], "machine")
blockstate("bio_generator"); block_item("bio_generator")
for n in range(4):
    cut(f"battery_{n}", dict(M, f=f"battery_{n}"), [el((2, 0, 2), (14, 12, 14), "f"), el((4, 12, 6), (6, 14, 10), "c"),
        el((10, 12, 6), (12, 14, 10), "m")], f"battery_{n}")
blockstate("battery", {f"look={i},waterlogged={w}": {"model": NS + f"block/battery_{i}"}
                       for i in range(4) for w in ("false", "true")})
block_item("battery", "battery_0")

# ---------- dây điện, tường luồn dây ----------
cut("power_cable_core", {"c": "cable"}, [el((6, 6, 6), (10, 10, 10), "c")])
cut("power_cable_arm", {"c": "cable"}, [el((6.5, 6.5, 0), (9.5, 9.5, 6), "c")])
cut("power_cable_item", {"c": "cable"}, [el((6, 6, 6), (10, 10, 10), "c"), el((6.5, 6.5, 0), (9.5, 9.5, 6), "c"),
                                          el((6.5, 6.5, 10), (9.5, 9.5, 16), "c")])
arm = NS + "block/power_cable_arm"
parts = [{"apply": {"model": NS + "block/power_cable_core"}}]
for d, rot in (("north", {}), ("south", {"y": 180}), ("west", {"y": 270}), ("east", {"y": 90}),
               ("up", {"x": 270}), ("down", {"x": 90})):
    parts.append({"when": {d: "true"}, "apply": dict({"model": arm}, **rot)})
blockstate("power_cable", multipart=parts); block_item("power_cable", "power_cable_item")
cube_all("conduit_wall", "conduit")
blockstate("conduit_wall", {f"look={i},waterlogged={w}": {"model": NS + "block/conduit_wall"}
                            for i in range(4) for w in ("false", "true")})
block_item("conduit_wall")

# ---------- bẫy 3x3x3, màn che ----------
frame = []
for a in (0, 14):
    for b in (0, 14):
        frame += [el((a, 0, b), (a + 2, 16, b + 2), "w")]
for y in (0, 14):
    frame += [el((2, y, 0), (14, y + 2, 2), "w"), el((2, y, 14), (14, y + 2, 16), "w"),
              el((0, y, 2), (2, y + 2, 14), "w"), el((14, y, 2), (16, y + 2, 14), "w")]
frame += [el((2, 2, 0.9), (14, 14, 1), "n"), el((2, 2, 15), (14, 14, 15.1), "n"),
          el((0.9, 2, 2), (1, 14, 14), "n"), el((15, 2, 2), (15.1, 14, 14), "n")]
cut("trap_frame", {"w": "trap_wood", "n": "mesh"}, frame)
blockstate("trap_frame"); block_item("trap_frame")
for n, glow in enumerate(("minecraft:block/brown_terracotta", "minecraft:block/orange_concrete",
                          "minecraft:block/lime_concrete")):
    cut(f"trap_core_{n}", {"w": "trap_wood", "d": "machine_dark", "b": glow}, [el((0, 0, 0), (16, 3, 16), "w"),
        el((2, 3, 2), (14, 5, 14), "d"), el((3, 5, 3), (13, 8, 4), "w"), el((3, 5, 12), (13, 8, 13), "w"),
        el((3, 5, 4), (4, 8, 12), "w"), el((12, 5, 4), (13, 8, 12), "w"), el((4, 5, 4), (12, 6.5, 12), "b"),
        el((7, 6.5, 7), (9, 10, 9), "d")], "trap_wood")
blockstate("trap_core", {f"look={i},waterlogged={w}": {"model": NS + f"block/trap_core_{min(i, 2)}"}
                         for i in range(4) for w in ("false", "true")})
block_item("trap_core", "trap_core_1")
cut("sun_shade", {"s": "shade_cloth", "w": "trap_wood"}, [el((x, 14, 0), (x + 3, 15, 16), "s") for x in (0.5, 4.5, 8.5, 12.5)]
    + [el((0, 13, 2), (16, 14, 3), "w"), el((0, 13, 13), (16, 14, 14), "w")], "shade_cloth")
blockstate("sun_shade"); block_item("sun_shade")

# ---------- vẽ lại các khối còn là khối đặc ----------
def wood(name, side, end, seed):
    r = random.Random(seed)
    boxes = [el((1, 0, 1), (15, 16, 15), "s")]
    for k in range(3):
        x = 2 + k * 5
        y0 = r.randint(0, 5); y1 = r.randint(10, 16)
        boxes += [el((x, y0, 0), (x + 2, y1, 1), "s"), el((x, 16 - y1, 15), (x + 2, 16 - y0, 16), "s"),
                  el((0, y0, x), (1, y1, x + 2), "s"), el((15, 16 - y1, x), (16, 16 - y0, x + 2), "s")]
    boxes += [el((3, 16, 3), (13, 16.05, 13), "e")]
    for _ in range(3):
        x, y = r.randint(3, 10), r.randint(3, 11)
        boxes += [el((x, y, 0.9), (x + 2, y + 2, 1.02), "h"), el((14.98, y, x), (15.1, y + 2, x + 2), "h")]
    cut(name, {"s": side, "e": end, "h": "dark_hole"}, boxes, side)
wood("white_rotten_wood", "rotten_wood_side", "rotten_wood_top", 21)
wood("conifer_rotten_wood", "conifer_rotten_side", "conifer_rotten_top", 22)
for i in range(3):
    s = "" if i == 0 else f"_{i}"
    wood("dead_log" + s, f"dead_log_side{i}", "dead_log_end", 30 + i)
    wood("dead_conifer_log" + s, f"dead_conifer_side{i}", "conifer_log_end", 40 + i)
for wet in ("dry", "wet"):
    boxes = [el((1, 0, 3), (15, 11, 13), "f")]
    boxes += [el((x, 11, z), (x + 1, 11.05, z + 1), "h") for x, z in ((3, 5), (6, 9), (9, 5), (12, 10), (7, 6))]
    cut(f"floral_foam_{wet}", {"f": f"foam_{wet}", "h": "dark_hole"}, boxes, f"foam_{wet}")
def tray(name, side, floor, height, divider):
    boxes = [el((0, 0, 0), (16, 1, 16), "f"), el((0, 1, 0), (1, height, 16), "s"), el((15, 1, 0), (16, height, 16), "s"),
             el((1, 1, 0), (15, height, 1), "s"), el((1, 1, 15), (15, height, 16), "s"),
             el((0, height, 0), (16, height + 1, 1.5), "l"), el((0, height, 14.5), (16, height + 1, 16), "l"),
             el((0, height, 1.5), (1.5, height + 1, 14.5), "l"), el((14.5, height, 1.5), (16, height + 1, 14.5), "l")]
    boxes += [el((x, height - 3, -0.05), (x + 1, height - 2, 0), "h") for x in (3, 7, 11)]
    if divider:
        boxes += [el((7.75, 1, z), (8.25, height - 1, z + 1), "l") for z in (1, 4, 11, 14)]
        boxes += [el((7.75, height - 2, 1), (8.25, height - 1, 15), "l")]
    cut(name, {"s": side, "f": floor, "l": "trap_wood", "h": "dark_hole"}, boxes, side)
tray("egg_box", "egg_box", "box_floor", 11, False)
tray("mating_box", "mating_box", "box_floor", 8, True)
cut("beetle_arena", {"s": "arena_side", "t": "arena_top", "h": "dark_hole"}, [el((0, 0, 3), (16, 7, 13), "s"),
    el((0, 1, 2), (16, 6, 3), "s"), el((0, 1, 13), (16, 6, 14), "s"), el((0, 7, 4), (16, 8, 12), "t"),
    el((3, 0, 1), (6, 2, 2), "s"), el((10, 0, 14), (13, 2, 15), "s"), el((-0.05, 2, 6), (0, 5, 10), "h"),
    el((16, 2, 6), (16.05, 5, 10), "h")], "arena_side")
cut("auto_humidifier", {"s": "humidifier_side", "t": "humidifier_top", "m": "machine", "w": "minecraft:block/light_blue_concrete"}, [
    el((1, 0, 1), (15, 2, 15), "m"), el((2, 2, 2), (14, 10, 14), "s"), el((3, 10, 3), (13, 11, 13), "t"),
    el((6, 11, 6), (10, 13, 10), "m"), el((5, 13, 5), (11, 14, 11), "t"), el((4, 4, 1.8), (6, 9, 2), "w")], "humidifier_side")
cut("auto_mixer", {"s": "mixer_side", "t": "mixer_top", "m": "machine", "d": "machine_dark", "h": "dark_hole"}, [
    el((1, 0, 1), (3, 5, 3), "d"), el((13, 0, 1), (15, 5, 3), "d"), el((1, 0, 13), (3, 5, 15), "d"), el((13, 0, 13), (15, 5, 15), "d"),
    el((2, 3, 2), (14, 11, 14), "s"), el((1.5, 5, 1.5), (14.5, 6, 14.5), "m"), el((1.5, 9, 1.5), (14.5, 10, 14.5), "m"),
    el((4, 11, 4), (12, 13, 12), "t"), el((3, 13, 3), (13, 16, 13), "m"), el((4, 16, 4), (12, 16.05, 12), "h"),
    el((6, 2, 0), (10, 4, 3), "d"), el((14, 5, 5), (16, 10, 11), "d")], "mixer_side")
dirt = "minecraft:block/dirt"
clumps = [el((0, 0, 0), (16, 16, 16), "s")] + [el((x, 16, z), (x + w, 16 + h, z + w), "t")
          for x, z, w, h in ((1, 2, 3, 1), (7, 1, 2, .6), (11, 4, 3, 1.2), (3, 10, 2, .8), (8, 8, 4, .7), (12, 12, 2, 1))]
clumps[0]["faces"]["up"]["texture"] = "#t"
model("dug_soil", {"parent": "minecraft:block/block", "textures": {"s": dirt, "t": T("dug_soil"), "particle": dirt},
                   "elements": clumps})

# ---------- icon vật phẩm ----------
def icon(name, rows, colors):
    itex(name, pal(rows, colors)); flat_item(name)
BLANK = "................"
icon("magnifier", [BLANK, ".....ooooo......", "....oaaaaao.....", "...oabaaaaao....", "...oabaaaaao....", "...oaaaaaaao....",
     "...oaaaaaaao....", "....oaaaaao.....", ".....ooooo......", "........ooh.....", ".........ohh....", "..........ohh...",
     "...........ohh..", "............oh..", BLANK, BLANK], {"o": "5d6166", "a": "bfe6f5", "b": "ffffff", "h": "8a5a2b"})
icon("foam_piece", [BLANK, BLANK, BLANK, BLANK, ".....llllll.....", "....llllllld....", "...ffffffffdd...", "...ffhfffffdd...",
     "...ffffffhfdd...", "...ffffffffdd...", "...ffffffffd....", BLANK, BLANK, BLANK, BLANK, BLANK],
     {"l": "8fd06a", "f": "5ea845", "d": "3f7a30", "h": "2c5522"})
icon("dissection_knife", [BLANK, "............ss..", "...........ssw..", "..........sswd..", ".........sswd...", "........sswd....",
     ".......sswd.....", "......sswd......", ".....kkd........", "....hhk.........", "...hhh..........", "..hhh...........",
     ".hhh............", BLANK, BLANK, BLANK], {"s": "dfe4e8", "w": "aab2ba", "d": "6d757d", "k": "3b3f44", "h": "7a4a24"})
HORN = [BLANK, "...........kk...", "..........kkl...", ".........kkl....", ".....k..kkk.....", "......kkkk......",
        "......kkk.......", ".....kkk........", "....kkk.........", "...kkkk.........", "..kkbbk.........", "..kbbbk.........",
        "..kbbk..........", "...kk...........", BLANK, BLANK]
icon("beetle_horn", HORN, {"k": "2a1c12", "l": "6a4a30", "b": "8a6a48"})
icon("giant_beetle_horn", HORN, {"k": "3a1205", "l": "e0a02c", "b": "f0c860"})
JAW = [BLANK, ".....kk.........", "....kkl.........", "...kkl..........", "..kkk...........", "..kkk.kk........",
       "..kkk..k........", "..kkk...........", "..kkkk..........", "...kkkk.........", "....kkkk........", ".....kkkk.......",
       "......kbbk......", ".......bbbb.....", BLANK, BLANK]
icon("beetle_mandible", JAW, {"k": "241714", "l": "7a4a38", "b": "8a6a48"})
icon("giant_beetle_mandible", JAW, {"k": "5a1408", "l": "ff9a3c", "b": "f0c860"})
icon("flower_scale", [BLANK, BLANK, "......aa........", ".....abba.......", "....abccba......", "....abccba......",
     ".....abba..aa...", "......aa..abba..", "..........abca..", "....aa.....aa...", "...abba.........", "...abca.........",
     "....aa..........", BLANK, BLANK, BLANK], {"a": "2f8f6a", "b": "6fe0b0", "c": "f2ffd0"})
pile("chitin_powder", "8a6038", "4f3420", 71); flat_item("chitin_powder")
icon("resin", [BLANK, BLANK, BLANK, "......oo........", ".....oyyo.......", "....oyyyyo......", "...oyyhyyyo.....",
     "...oyhyyyyoo....", "...oyyyyyyyyo...", "...oyyyyyhyyo...", "....oyyyyyyo....", ".....oooooo.....", BLANK, BLANK, BLANK, BLANK],
     {"o": "8a4e0c", "y": "d98a1c", "h": "ffd873"})
LANCE = [".............kk.", "............kkl.", "...........kkl..", "..........kkk...", ".......k.kkk....", "........kkk.....",
         ".......ggg......", "......ggg.......", ".....sg.........", "....ss..........", "...ss...........", "..ss............",
         ".ss.............", "ss..............", BLANK, BLANK]
icon("horn_lance", LANCE, {"k": "2a1c12", "l": "8a6a48", "g": "b0892f", "s": "8a5a2b"})
icon("giant_horn_lance", LANCE, {"k": "4a1606", "l": "ffc040", "g": "c9ccd1", "s": "5a3418"})
BLADE = ["..........kk....", ".........kk..kk.", "........kk..kk..", ".......kk..kk...", "......kkk.kk....", "......kkkkk.....",
         ".....kkkkk......", "....ggggg.......", "....sgg.........", "...ss...........", "..ss............", ".ss.............",
         BLANK, BLANK, BLANK, BLANK]
icon("mandible_blade", BLADE, {"k": "241714", "g": "b0892f", "s": "8a5a2b"})
icon("giant_mandible_blade", BLADE, {"k": "6a1a0a", "g": "c9ccd1", "s": "5a3418"})
ARMOR = {
 "helmet": [BLANK, BLANK, BLANK, "....oooooooo....", "...ollmmmmmmo...", "..ollmmmmmmmmo..", "..olmmmmmmmmmo..",
            "..ommoooooommo..", "..ommo....ommo..", "..ooo......ooo..", BLANK, BLANK, BLANK, BLANK, BLANK, BLANK],
 "chestplate": [BLANK, "..ooo......ooo..", ".olmmo....ommmo.", ".olmmmoooommmmo.", ".ooolmmmmmmmooo.", "...olmmoommmo...",
            "...olmmoommmo...", "...olmmoommmo...", "...ommmoommmo...", "...ommmoommmo...", "....oooooooo....",
            BLANK, BLANK, BLANK, BLANK, BLANK],
 "leggings": [BLANK, BLANK, "...oooooooooo...", "...olllmmmmmo...", "...olmmoommmo...", "...olmo..ommo...",
            "...olmo..ommo...", "...olmo..ommo...", "...ommo..ommo...", "...ommo..ommo...", "...oooo..oooo...",
            BLANK, BLANK, BLANK, BLANK, BLANK],
 "boots": [BLANK, BLANK, BLANK, BLANK, BLANK, "..oooo....oooo..", "..olmo....olmo..", "..olmo....olmo..",
           ".oolmo....olmoo.", ".olmmo....olmmo.", ".oooooo..oooooo.", BLANK, BLANK, BLANK, BLANK, BLANK]}
for part, rows in ARMOR.items():
    icon("chitin_" + part, rows, {"o": "1e120a", "l": "a9733f", "m": "6b4222"})
    icon("scale_" + part, rows, {"o": "1f5a48", "l": "d8ffe0", "m": "4fc79a"})

# ---------- ảnh giáp mặc trên người (64x32) ----------
armor_dir = RES / "assets/minecraft/textures/models/armor"; armor_dir.mkdir(parents=True, exist_ok=True)
def armor_layer(name, layer, scale):
    img = Image.new("RGBA", (64, 32), (0, 0, 0, 0)); r = random.Random(len(name) * 7 + layer)
    def fill(x0, y0, x1, y1):
        for y in range(y0, y1):
            for x in range(x0, x1):
                if scale:  # giáp vảy: lốm đốm rất thưa để gần như tàng hình được
                    if (x + 2 * y) % 7 == 0 and r.random() < .6:
                        img.putpixel((x, y), r.choice([(111, 224, 176, 255), (216, 255, 224, 255), (64, 170, 200, 255)]))
                else:
                    c = (107, 66, 34) if y % 4 else (42, 26, 14)
                    if y % 4 == 1: c = (169, 115, 63)
                    d = r.randint(-8, 8)
                    img.putpixel((x, y), tuple(max(0, min(255, v + d)) for v in c) + (255,))
    if layer == 1:
        fill(8, 0, 24, 8); fill(0, 8, 8, 16); fill(16, 8, 32, 16); fill(8, 8, 16, 11)  # mũ chừa mặt
        fill(20, 16, 36, 20); fill(16, 20, 40, 32); fill(44, 16, 52, 20); fill(40, 20, 56, 28)  # áo, tay
        fill(8, 16, 12, 20); fill(0, 27, 16, 32)  # giày
    else:
        fill(16, 27, 40, 32); fill(4, 16, 8, 20); fill(0, 20, 16, 29)  # thắt lưng, quần
    img.save(armor_dir / f"{name}_layer_{layer}.png")
for layer in (1, 2):
    armor_layer("beetlebreeding_chitin", layer, False)
    armor_layer("beetlebreeding_scale", layer, True)

# ---------- texture đột biến ----------
mdir = A / "textures/item/mutant"; mdir.mkdir(parents=True, exist_ok=True)
def mutant(name, base, var, streak, count, seed):
    img = noise(base, var, seed); r = random.Random(seed)
    for _ in range(count):
        x, y = r.randrange(16), r.randrange(16)
        for k in range(r.randint(2, 5)):
            img.putpixel(((x + k) % 16, (y + (k // 2)) % 16), tuple(int(streak[i:i+2], 16) for i in (0, 2, 4)) + (255,))
    img.save(mdir / f"{name}.png")
mutant("iron", "9aa1a9", 10, "e8ecf0", 9, 51); mutant("energy", "0e2a44", 8, "4ff4ff", 12, 52)
mutant("ember", "2a100a", 8, "ff7a1c", 12, 53); mutant("frost", "9ccbe8", 14, "ffffff", 10, 54)
mutant("crystal", "7a55c8", 22, "c9fbff", 11, 55); mutant("golden", "d9a520", 14, "fff1a0", 10, 56)
mutant("phantom", "6c6a84", 16, "c8c4e8", 7, 57)

# ---------- công thức ----------
def raw(file, obj): jw(D / "recipes" / (file + ".json"), obj)
shaped("rearing_jar_5000ml", ["G G", "G G", "GIG"], {"G": "minecraft:glass", "I": "minecraft:iron_ingot"})
shaped("ethanol_box", ["GGG", "G G", "III"], {"G": "minecraft:glass", "I": "minecraft:iron_ingot"})
shaped("material_crusher", ["IFI", "S S", "SSS"], {"I": "minecraft:iron_ingot", "F": "minecraft:flint", "S": "minecraft:cobblestone"})
shaped("fuel_generator", ["III", "CFC", "IRI"], {"I": "minecraft:iron_ingot", "C": "minecraft:copper_ingot",
       "F": "minecraft:furnace", "R": "minecraft:redstone"})
shaped("solar_panel", ["GGG", "LCL", "III"], {"G": "minecraft:glass", "L": "minecraft:lapis_lazuli",
       "C": "minecraft:copper_ingot", "I": "minecraft:iron_ingot"})
shaped("bio_generator", ["BCB", "B B", "IRI"], {"B": "minecraft:iron_bars", "C": "minecraft:copper_ingot",
       "I": "minecraft:iron_ingot", "R": "minecraft:redstone"})
shaped("battery", ["ICI", "IRI", "ICI"], {"I": "minecraft:iron_ingot", "C": "minecraft:copper_ingot", "R": "minecraft:redstone_block"})
shaped("power_cable", ["SSS", "CCC", "SSS"], {"S": "minecraft:string", "C": "minecraft:copper_ingot"}, 8)
shaped("conduit_wall", ["SSS", "SCS", "SSS"], {"S": "minecraft:stone_bricks", "C": "power_cable"}, 8)
shaped("trap_core", ["SLS", "IRI", "SSS"], {"S": "minecraft:smooth_stone", "L": "beetle_lure",
       "I": "minecraft:iron_ingot", "R": "minecraft:redstone"})
shaped("trap_frame", ["SSS", "S S", "SSS"], {"S": "minecraft:stick"}, 4)
shaped("sun_shade", ["WWW", "S S"], {"W": "#minecraft:wool", "S": "minecraft:stick"}, 3)
shapeless("magnifier", ["minecraft:glass_pane", "minecraft:iron_nugget", "minecraft:stick"])
shapeless("dissection_knife", ["minecraft:iron_ingot", "minecraft:flint", "minecraft:stick"])
shapeless("foam_piece", ["floral_foam_block"], 6)
raw("foam_piece_cutting", {"type": "minecraft:stonecutting", "ingredient": {"item": NS + "floral_foam_block"},
                           "result": NS + "foam_piece", "count": 6})
raw("resin", {"type": "minecraft:smelting", "ingredient": {"item": NS + "sap_bottle"}, "result": NS + "resin",
              "experience": 0.1, "cookingtime": 200})
shapeless("floral_foam_block", ["resin", "minecraft:green_dye", "minecraft:paper"], 1, file="floral_foam_block_from_resin")
shapeless("additive_powder", ["chitin_powder", "minecraft:sugar", "yeast"], 2, file="additive_powder_from_chitin")
for prefix, head in (("", "beetle"), ("giant_", "giant_beetle")):
    shaped(prefix + "horn_lance", ["H", "S", "S"], {"H": head + "_horn", "S": "minecraft:stick"})
    shaped(prefix + "mandible_blade", ["M M", " S "], {"M": head + "_mandible", "S": "minecraft:stick"})
PATTERNS = {"helmet": ["XXX", "X X"], "chestplate": ["X X", "XXX", "XXX"], "leggings": ["XXX", "X X", "X X"],
            "boots": ["X X", "X X"]}
for prefix, mat in (("chitin_", "chitin"), ("scale_", "flower_scale")):
    for part, pattern in PATTERNS.items():
        shaped(prefix + part, pattern, {"X": mat})

# ---------- loot và tên ----------
for name in ("rearing_jar_5000ml", "ethanol_box", "material_crusher", "fuel_generator", "solar_panel", "bio_generator",
             "battery", "power_cable", "conduit_wall", "trap_core", "trap_frame", "sun_shade"):
    if name == "rearing_jar_5000ml":  # cùng kiểu với các hũ khác: khối tự nhả item kèm dữ liệu
        loot_none(name)
    else:
        loot_self(name)
BLOCKS = {"rearing_jar_5000ml": ("Hũ nuôi đại 5000ml", "Giant Rearing Jar 5000ml"),
          "ethanol_box": ("Hộp ngâm cồn", "Ethanol Specimen Box"), "material_crusher": ("Máy nghiền nguyên liệu", "Material Crusher"),
          "fuel_generator": ("Máy phát điện nhiên liệu", "Fuel Generator"), "solar_panel": ("Pin mặt trời", "Solar Panel"),
          "bio_generator": ("Lồng phát điện sinh học", "Beetle Dynamo Cage"), "battery": ("Pin lưu điện", "Battery"),
          "power_cable": ("Dây điện", "Power Cable"), "conduit_wall": ("Tường luồn dây âm", "Conduit Wall"),
          "trap_core": ("Lõi bẫy sinh thái 3x3x3", "3x3x3 Trap Core"), "trap_frame": ("Khung bẫy", "Trap Frame"),
          "sun_shade": ("Màn chắn nắng", "Sun Shade")}
ITEMS = {"magnifier": ("Kính lúp quan sát", "Magnifying Glass"), "dissection_knife": ("Dao giải phẫu", "Dissection Knife"),
         "foam_piece": ("Cục mút nhỏ", "Foam Piece"), "resin": ("Nhựa resin", "Resin"), "chitin_powder": ("Bột kitin", "Chitin Powder"),
         "flower_scale": ("Vảy bọ hoa", "Flower Beetle Scale"), "beetle_horn": ("Sừng bọ", "Beetle Horn"),
         "giant_beetle_horn": ("Sừng khổng lồ", "Giant Beetle Horn"), "beetle_mandible": ("Kìm bọ", "Beetle Mandible"),
         "giant_beetle_mandible": ("Kìm khổng lồ", "Giant Mandible"), "horn_lance": ("Giáo sừng", "Horn Lance"),
         "giant_horn_lance": ("Giáo sừng khổng lồ", "Giant Horn Lance"), "mandible_blade": ("Đao kìm", "Mandible Blade"),
         "giant_mandible_blade": ("Đại đao kìm", "Giant Mandible Blade")}
for part, vi, en in (("helmet", "Mũ", "Helmet"), ("chestplate", "Áo giáp", "Chestplate"),
                     ("leggings", "Quần giáp", "Leggings"), ("boots", "Giày", "Boots")):
    ITEMS["chitin_" + part] = (vi + " kitin", "Chitin " + en)
    ITEMS["scale_" + part] = (vi + " vảy bọ hoa", "Scale " + en)
lang({**{"block:" + k: v for k, v in BLOCKS.items()}, **{"item:" + k: v for k, v in ITEMS.items()}})
print("gen_p3: xong", len(BLOCKS), "khối,", len(ITEMS), "vật phẩm")
