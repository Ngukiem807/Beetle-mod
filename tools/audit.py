#!/usr/bin/env python3
"""Kiểm tra: khối/vật phẩm đăng ký có đủ blockstate, model, tên, loot; công thức và texture trỏ đúng."""
import json, re, pathlib, sys
ROOT = pathlib.Path(__file__).resolve().parent.parent
RES = ROOT / "common/src/main/resources"; A = RES / "assets/beetlebreeding"; D = RES / "data/beetlebreeding"
src = (ROOT / "common/src/main/java/com/example/beetle/BeetleContent.java").read_text("utf-8")
blocks = set(re.findall(r'(?:r\.block\(|jar\(r, |box\(r, |chamber\(r, |simple\(r, )\s*"([a-z0-9_]+)"', src))
items = set(re.findall(r'(?:vessel\(r, |blockItem\(r, |hidden\(r, |r\.item\(|listed\(r, |stack\(r, |measure\(r, |tool\(r, |food\(r, |spawnEgg\(|weapon\(r, )\s*"([a-z0-9_]+)"', src))
if "BeetleArmorItem.Material" in src:  # đăng ký bằng vòng lặp
    items |= {f"{m}_{t}" for m in ("chitin", "scale") for t in ("helmet", "chestplate", "leggings", "boots")}
guide = (ROOT / "common/src/main/java/com/example/beetle/core/ItemGuide.java").read_text("utf-8")
documented = set(re.findall(r'add\("([a-z0-9_]+)"', guide))
bad = []
for b in blocks:
    if not (A / "blockstates" / f"{b}.json").exists(): bad.append(f"thiếu blockstate {b}")
    if not (D / "loot_tables/blocks" / f"{b}.json").exists(): bad.append(f"thiếu loot {b}")
for i in items:
    if not (A / "models/item" / f"{i}.json").exists(): bad.append(f"thiếu model item {i}")
for i in items - documented:
    bad.append(f"sổ tay chưa có mục cho {i}")
for code in ("vi_vn", "en_us"):
    L = json.loads((A / "lang" / f"{code}.json").read_text("utf-8"))
    for n in blocks | items:
        if f"item.beetlebreeding.{n}" not in L and f"block.beetlebreeding.{n}" not in L: bad.append(f"thiếu tên {code} {n}")
def walk(o):
    if isinstance(o, dict):
        for k, v in o.items():
            yield k, v
            yield from walk(v)
    elif isinstance(o, list):
        for v in o: yield from walk(v)
for p in list(RES.rglob("*.json")) + list((ROOT / "forge/src/main/resources").rglob("*.json")):
    o = json.loads(p.read_text("utf-8"))
    for k, v in walk(o):
        if not isinstance(v, str) or not v.startswith("beetlebreeding:"): continue
        n = v.split(":", 1)[1]
        if k in ("item", "name") and "recipes" in str(p) + "" or k == "name" and "loot_tables" in str(p):
            if n not in items: bad.append(f"{p.name}: item lạ {n}")
        if k in ("model", "parent") and (A.parts[-2] in p.parts) and n.startswith(("block/", "item/")):
            if not (A / "models" / f"{n}.json").exists(): bad.append(f"{p.name}: thiếu model {n}")
    if "models" in p.parts:
        for v in o.get("textures", {}).values():
            if v.startswith("beetlebreeding:") and not (A / "textures" / f"{v.split(':',1)[1]}.png").exists():
                bad.append(f"{p.name}: thiếu texture {v}")
print(f"{len(blocks)} khối, {len(items)} vật phẩm;", "TÀI NGUYÊN ĐỦ" if not bad else f"{len(bad)} lỗi")
for b in sorted(set(bad))[:40]: print(" ", b)
sys.exit(1 if bad else 0)
