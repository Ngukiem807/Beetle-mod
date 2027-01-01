#!/usr/bin/env python3
"""Phần 1: tài nguyên cho các khối/vật phẩm Giai đoạn 4 còn thiếu."""
from assetlib import *

# texture khối
wood = noise("8a6a45", 10, 11)
for y in (3, 7, 11, 15): line(wood, [(0, y), (15, y)], "6b4f31")
btex("rack_wood", wood)
btex("frame_board", rect(rect(noise("6e4b2a", 8, 5), (2, 2, 13, 13), "e8dfc8"), (7, 12, 8, 12), "999999"))
btex("corpse_litter", dots(noise("6b5a3e", 14, 6), "3a2d1c", 40))
btex("dead_log_end", rings("8c7355", "5c4a35"))
for s, (base, crack) in enumerate((("6d5b45", "3f3325"), ("73654f", "45392a"), ("7d7158", "4a3f2e"))):
    img = bark(base, crack, 20 + s)
    if s: dots(img, "d9d2bd", 10 * s, 30 + s)
    btex(f"dead_log_side{s}", img)
btex("conifer_log_end", rings("6a4a30", "3f2a1a"))
for s, (base, crack) in enumerate((("4d3a28", "2a1e12"), ("55432f", "2f2316"), ("5f4d38", "36291a"))):
    img = bark(base, crack, 40 + s)
    if s: dots(img, "b9b09a", 8 * s, 50 + s)
    btex(f"dead_conifer_side{s}", img)
btex("conifer_rotten_side", dots(bark("7a5a3a", "4a3320", 7), "c9a97a", 30))
btex("conifer_rotten_top", dots(rings("8a6844", "5a3f28", 8), "c9a97a", 24))
btex("foam_dry", dots(noise("6f9a4c", 8, 9), "557a38", 40))
btex("foam_wet", dots(noise("3f6b33", 8, 9), "2f5226", 40))
metal = rect(noise("9aa3ad", 7, 12), (0, 0, 15, 1), "6d7680"); rect(metal, (0, 14, 15, 15), "6d7680")
side = metal.copy(); rect(side, (4, 4, 11, 11), "2f3b47"); rect(side, (6, 7, 9, 10), "4fc3f7"); btex("humidifier_side", side)
top = metal.copy()
for x in (4, 7, 10): rect(top, (x, 3, x + 1, 12), "2f3b47")
btex("humidifier_top", top)
side = metal.copy(); rect(side, (3, 3, 12, 12), "3d4650"); line(side, [(4, 4), (11, 11)], "ffb300", 2); line(side, [(11, 4), (4, 11)], "ffb300", 2); btex("mixer_side", side)
top = metal.copy(); rect(top, (2, 2, 13, 13), "4e342e"); dots(top, "c9a97a", 30); btex("mixer_top", top)
btex("arena_top", rings("a0794e", "7a5a37", 13))
btex("arena_side", bark("6b4f31", "44311e", 14))

# kệ nuôi
posts = [box((x, 0, z), (x + 1, 16, z + 1), "w") for x in (0, 15) for z in (1, 13)]
shelves = [box((0, y, 1), (16, y + 1, 14), "w") for y in (0, 8, 15)]
elements("beetle_rack", {"w": "rack_wood"}, posts + shelves)
facing("beetle_rack")
# khung tiêu bản (dán tường)
elements("specimen_frame", {"f": "frame_board"}, [box((1, 1, 13), (15, 15, 16), "f")])
facing("specimen_frame")
elements("beetle_corpse", {"c": "corpse_litter"}, [box((3, 0, 3), (13, 0.5, 13), "c")])
blockstate("beetle_corpse")
# thân gỗ chết 3 giai đoạn, xoay theo trục
for name, side, end in (("dead_log", "dead_log_side", "dead_log_end"),
                        ("dead_conifer_log", "dead_conifer_side", "conifer_log_end")):
    v = {}
    for s in range(3):
        m = name if s == 0 else f"{name}_{s}"
        cube_column(m, side + str(s), end)
        for axis, rot in (("y", {}), ("z", {"x": 90}), ("x", {"x": 90, "y": 90})):
            v[f"axis={axis},stage={s}"] = {"model": NS + "block/" + m, **rot}
    blockstate(name, v)
cube_column("conifer_rotten_wood", "conifer_rotten_side", "conifer_rotten_top")
blockstate("conifer_rotten_wood")
cube_all("floral_foam_dry", "foam_dry"); cube_all("floral_foam_wet", "foam_wet")
blockstate("floral_foam_block", {"wet=false": {"model": NS + "block/floral_foam_dry"},
                                 "wet=true": {"model": NS + "block/floral_foam_wet"}})
cube_bt("auto_humidifier", "humidifier_side", "humidifier_top"); blockstate("auto_humidifier")
cube_bt("auto_mixer", "mixer_side", "mixer_top"); blockstate("auto_mixer")
elements("beetle_arena", {"s": "arena_side", "t": "arena_top"}, [{
    "from": [0, 0, 0], "to": [16, 8, 16],
    "faces": {f: {"texture": "#t" if f in ("up", "down") else "#s"}
              for f in ("up", "down", "north", "south", "east", "west")}}], "arena_side")
blockstate("beetle_arena")
for b in ("beetle_rack", "specimen_frame", "beetle_arena", "dead_log", "dead_conifer_log",
          "conifer_rotten_wood", "auto_humidifier", "auto_mixer"):
    block_item(b); loot_self(b)
loot_self("floral_foam_block", NS + "floral_foam_block")
loot_none("beetle_corpse")

# icon vật phẩm
pile("conifer_sawdust", "b98a58", "8a5f38", 1)
pile("conifer_flake_soil", "5a3d28", "33221a", 2)
pile("frass", "4a3a22", "2a1f10", 3)
img = blank(); rect(img, (4, 6, 11, 10), "7a4a22"); rect(img, (5, 5, 10, 11), "8d5a2c"); line(img, [(8, 5), (8, 11)], "5d3716")
rect(img, (11, 7, 12, 9), "5d3716"); itex("chitin", img)
img = blank(); rect(img, (6, 2, 9, 4), "8d6e63"); rect(img, (5, 5, 10, 13), "d7eef7"); rect(img, (6, 8, 9, 12), "9fd8ef"); itex("ethanol", img)
img = blank(); line(img, [(3, 14), (13, 14)], "37474f", 2); line(img, [(9, 13), (11, 8), (8, 4)], "546e7a", 2)
line(img, [(4, 3), (9, 7)], "90a4ae", 3); rect(img, (3, 11, 9, 11), "b0bec5"); itex("microscope", img)
for n in ("conifer_sawdust", "conifer_flake_soil", "frass", "chitin", "ethanol", "microscope"): flat_item(n)

# công thức
IRON, RS = "minecraft:iron_ingot", "minecraft:redstone"
shaped("beetle_rack", ["PPP", "S S", "PPP"], {"P": "#minecraft:planks", "S": "minecraft:stick"})
shaped("specimen_frame", ["SSS", "SPS", "SSS"], {"S": "minecraft:stick", "P": "minecraft:glass_pane"})
shaped("auto_humidifier", ["IGI", "IRI", "ICI"], {"I": IRON, "G": "minecraft:glass", "R": RS, "C": "minecraft:copper_ingot"})
shaped("auto_mixer", ["ISI", "IPI", "IRI"], {"I": IRON, "S": "minecraft:stick", "P": "minecraft:piston", "R": RS})
shaped("beetle_arena", ["SDS", "LLL"], {"S": "minecraft:stick", "D": "sawdust", "L": "#minecraft:logs"})
shaped("microscope", [" G ", " C ", "III"], {"G": "minecraft:glass_pane", "C": "minecraft:copper_ingot", "I": IRON})
shapeless("ethanol", ["minecraft:glass_bottle", "minecraft:sugar", "yeast"])
HARD = [f"minecraft:{w}_log" for w in ("oak", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry")]
shapeless("sawdust", [HARD, HARD], 8)
shapeless("conifer_sawdust", ["minecraft:spruce_log", "minecraft:spruce_log"], 8)
shapeless("dead_log", [HARD, "yeast"])
shapeless("dead_conifer_log", ["minecraft:spruce_log", "yeast"])
shaped("conifer_rotten_wood", ["SS", "SS"], {"S": "conifer_sawdust"})

lang({
 "block:beetle_rack": ("Kệ nuôi bọ", "Beetle Rack"), "block:specimen_frame": ("Khung tiêu bản", "Specimen Frame"),
 "block:beetle_corpse": ("Xác bọ", "Beetle Remains"), "block:dead_log": ("Thân gỗ chết", "Dead Log"),
 "block:dead_conifer_log": ("Thân gỗ thông chết", "Dead Conifer Log"),
 "block:conifer_rotten_wood": ("Gỗ thông mục", "Rotten Conifer Wood"),
 "block:auto_humidifier": ("Máy cấp ẩm tự động", "Auto Humidifier"), "block:auto_mixer": ("Máy trộn mùn", "Substrate Mixer"),
 "block:beetle_arena": ("Đấu trường bọ", "Beetle Arena"),
 "item:chitin": ("Vỏ kitin", "Chitin"), "item:conifer_flake_soil": ("Mùn gỗ thông", "Conifer Flake Soil"),
 "item:conifer_sawdust": ("Mùn cưa gỗ thông", "Conifer Sawdust"), "item:ethanol": ("Cồn ngâm tiêu bản", "Ethanol"),
 "item:frass": ("Phân ấu trùng", "Frass"), "item:microscope": ("Kính hiển vi", "Microscope"),
})
