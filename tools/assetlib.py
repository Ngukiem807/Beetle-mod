"""Thư viện nhỏ sinh texture/model/công thức/tên cho nội dung mới (dùng chung bởi tools/gen_p*.py)."""
import json, random, pathlib
from PIL import Image, ImageDraw

ROOT = pathlib.Path(__file__).resolve().parent.parent
RES = ROOT / "common/src/main/resources"
A = RES / "assets/beetlebreeding"
D = RES / "data/beetlebreeding"
NS = "beetlebreeding:"

def jw(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, ensure_ascii=False, indent=1) + "\n", "utf-8")

def _c(h, a=255): return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (a,)

# ---------- texture 16x16 ----------
def noise(base, var=12, seed=1):
    r = random.Random(seed); b = _c(base); img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            d = r.randint(-var, var)
            img.putpixel((x, y), tuple(max(0, min(255, v + d)) for v in b[:3]) + (255,))
    return img

def blank(): return Image.new("RGBA", (16, 16), (0, 0, 0, 0))

def rect(img, box, color): ImageDraw.Draw(img).rectangle(box, fill=_c(color)); return img
def line(img, pts, color, w=1): ImageDraw.Draw(img).line(pts, fill=_c(color), width=w); return img
def dots(img, color, n, seed=3):
    r = random.Random(seed)
    for _ in range(n): img.putpixel((r.randrange(16), r.randrange(16)), _c(color))
    return img

def rings(base, ring, seed=2):
    img = noise(base, 8, seed)
    for k in (1, 4, 6): ImageDraw.Draw(img).rectangle((k, k, 15 - k, 15 - k), outline=_c(ring))
    return img

def bark(base, crack, seed=4):
    img = noise(base, 10, seed); r = random.Random(seed)
    for x in (2, 6, 9, 13):
        for y in range(16):
            if r.random() < .7: img.putpixel((x + (r.random() < .2), y), _c(crack))
    return img

def btex(name, img):
    p = A / "textures/block" / (name + ".png"); p.parent.mkdir(parents=True, exist_ok=True); img.save(p)

def itex(name, img):
    p = A / "textures/item" / (name + ".png"); p.parent.mkdir(parents=True, exist_ok=True); img.save(p)

def pile(name, base, dark, seed):
    """Icon đống nguyên liệu."""
    img = blank(); r = random.Random(seed)
    for y in range(6, 14):
        half = min(7, (y - 5))
        for x in range(8 - half, 8 + half):
            img.putpixel((x, y), _c(dark if r.random() < .28 or y == 13 else base))
    itex(name, img)

# ---------- model / blockstate ----------
def T(t): return t if ":" in t else NS + "block/" + t

def model(name, obj): jw(A / "models/block" / (name + ".json"), obj)
def cube_all(name, tex): model(name, {"parent": "minecraft:block/cube_all", "textures": {"all": T(tex)}})
def cube_column(name, side, end):
    model(name, {"parent": "minecraft:block/cube_column", "textures": {"side": T(side), "end": T(end)}})
def cube_bt(name, side, top, bottom=None):
    model(name, {"parent": "minecraft:block/cube_bottom_top",
                 "textures": {"side": T(side), "top": T(top), "bottom": T(bottom or top)}})

def box(a, b, key):
    return {"from": list(a), "to": list(b),
            "faces": {f: {"texture": "#" + key} for f in ("up", "down", "north", "south", "east", "west")}}

def elements(name, textures, boxes, particle=None):
    tx = {k: T(v) for k, v in textures.items()}
    tx["particle"] = T(particle) if particle else next(iter(tx.values()))
    model(name, {"parent": "minecraft:block/block", "textures": tx, "elements": boxes})

def blockstate(name, variants=None, multipart=None):
    if multipart is not None:
        jw(A / "blockstates" / (name + ".json"), {"multipart": multipart}); return
    variants = variants or {"": {"model": NS + "block/" + name}}
    jw(A / "blockstates" / (name + ".json"), {"variants": variants})

def facing(name, model_name=None):
    m = NS + "block/" + (model_name or name)
    blockstate(name, {f"facing={d}": {"model": m, **({"y": y} if y else {})}
                      for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))})

def block_item(name, parent=None):
    jw(A / "models/item" / (name + ".json"), {"parent": NS + "block/" + (parent or name)})

def flat_item(name, tex=None):
    jw(A / "models/item" / (name + ".json"),
       {"parent": "minecraft:item/generated", "textures": {"layer0": tex or NS + "item/" + name}})

# ---------- loot / công thức / tên ----------
def loot_self(name, item=None):
    jw(D / "loot_tables/blocks" / (name + ".json"), {"type": "minecraft:block", "pools": [{
        "rolls": 1, "entries": [{"type": "minecraft:item", "name": item or NS + name}],
        "conditions": [{"condition": "minecraft:survives_explosion"}]}]})

def loot_none(name):
    jw(D / "loot_tables/blocks" / (name + ".json"), {"type": "minecraft:block", "pools": []})

def _ing(v):
    if isinstance(v, list): return [_ing(x) for x in v]
    if v.startswith("#"): return {"tag": v[1:]}
    return {"item": v if ":" in v else NS + v}

def _res(out, count): return {"item": out if ":" in out else NS + out, "count": count}

def shaped(out, pattern, key, count=1, file=None):
    jw(D / "recipes" / ((file or out.split(":")[-1]) + ".json"), {
        "type": "minecraft:crafting_shaped", "pattern": pattern,
        "key": {k: _ing(v) for k, v in key.items()}, "result": _res(out, count)})

def shapeless(out, ingredients, count=1, file=None):
    jw(D / "recipes" / ((file or out.split(":")[-1]) + ".json"), {
        "type": "minecraft:crafting_shapeless", "ingredients": [_ing(v) for v in ingredients],
        "result": _res(out, count)})

def lang(entries):
    """entries: {khoá: (vi, en)}; khoá ngắn 'block:x' / 'item:x' được nở ra đầy đủ."""
    for i, code in enumerate(("vi_vn", "en_us")):
        p = A / "lang" / (code + ".json"); data = json.loads(p.read_text("utf-8"))
        for k, v in entries.items():
            if k.startswith(("block:", "item:", "entity:")):
                kind, n = k.split(":"); k = f"{kind}.beetlebreeding.{n}"
            data[k] = v[i]
        jw(p, data)
