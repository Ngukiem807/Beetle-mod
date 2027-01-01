#!/usr/bin/env python3
"""Phần 2: đất đào, nhựa cây."""
from assetlib import *
import json

soil = noise("6b4a2e", 16, 61)
dots(soil, "3b2715", 46, 62); dots(soil, "8f6a45", 30, 63)
for x, y in ((2, 3), (10, 2), (5, 10), (11, 11)):
    rect(soil, (x, y, x + 2, y + 1), "2a1b0e"); line(soil, [(x, y - 1), (x + 2, y - 1)], "9a764f")
btex("dug_soil", soil)
model("dug_soil", {"parent": "minecraft:block/cube_bottom_top",
                   "textures": {"top": T("dug_soil"), "side": "minecraft:block/dirt", "bottom": "minecraft:block/dirt"}})
blockstate("dug_soil", {f"origin={o}": [{"model": NS + "block/dug_soil", **({"y": y} if y else {})}
                                        for y in (0, 90, 180, 270)] for o in range(3)})
loot_self("dug_soil", "minecraft:dirt")
jw(RES / "data/minecraft/tags/blocks/dirt.json", {"replace": False, "values": [NS + "dug_soil"]})
jw(RES / "data/minecraft/tags/blocks/mineable/shovel.json", {"replace": False, "values": [NS + "dug_soil"]})

sap = blank()
for box_, c in (((4, 2, 11, 8), "b8761d"), ((5, 8, 9, 11), "c98a24"), ((6, 11, 8, 14), "b8761d"),
                ((10, 8, 11, 10), "a76514")):
    rect(sap, box_, c)
dots_at = ((5, 3), (6, 3), (5, 4), (6, 9), (7, 12))
for p in dots_at: rect(sap, (p[0], p[1], p[0], p[1]), "f6d06a")
btex("tree_sap", sap)
model("tree_sap", {"render_type": "minecraft:cutout", "ambientocclusion": False,
                   "textures": {"s": T("tree_sap"), "particle": T("tree_sap")},
                   "elements": [{"from": [0, 0, 0], "to": [16, 16, 0.4],
                                 "faces": {"south": {"texture": "#s"}, "north": {"texture": "#s"}}}]})
blockstate("tree_sap", {f"facing={d}": {"model": NS + "block/tree_sap", **({"y": y} if y else {})}
                        for d, y in (("south", 0), ("west", 90), ("north", 180), ("east", 270))})
loot_none("tree_sap")

img = blank(); rect(img, (6, 2, 9, 3), "8d6e63"); rect(img, (6, 4, 9, 5), "d7eef7")
rect(img, (4, 6, 11, 14), "d7eef7"); rect(img, (5, 8, 10, 13), "c98a24"); rect(img, (6, 9, 6, 11), "f6d06a")
itex("sap_bottle", img); flat_item("sap_bottle")

shapeless("beetle_jelly", ["sap_bottle", "minecraft:sugar"], 4, file="beetle_jelly_from_sap")
shapeless("beetle_lure", ["sap_bottle", "minecraft:apple", "yeast"], 6, file="beetle_lure_from_sap")

lang({
 "block:dug_soil": ("Đất đã đào", "Dug Soil"), "block:tree_sap": ("Nhựa cây", "Tree Sap"),
 "item:sap_bottle": ("Chai nhựa cây", "Sap Bottle"),
})
