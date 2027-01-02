#!/usr/bin/env python3
"""Sinh Species.java, rig 3D, icon item và ảnh xem trước từ species.txt. Chạy: python3 tools/gen.py"""
import json, math, random, shutil, pathlib, sys
from PIL import Image, ImageDraw, ImageFont
import detail

ROOT = pathlib.Path(__file__).resolve().parent.parent
RES = ROOT / "common/src/main/resources/assets/beetlebreeding"
JAVA = ROOT / "common/src/main/java/com/example/beetle/core/Species.java"
rows = [l.rstrip("\n").split("|") for l in (ROOT / "tools/species.txt").read_text("utf-8").splitlines()
        if l.strip() and not l.startswith("#")]
assert len(rows) == 80 and len({r[0] for r in rows}) == 80 and len({r[1] for r in rows}) == 80

# ---------------- Species.java ----------------
def clamp(v, lo, hi): return max(lo, min(hi, v))

def min_jar(sid, latin, fam, w):
    """Dung tích hũ tối thiểu cho L3 (ml)."""
    if fam == "D": return 3200 if w >= 80 else 1400 if w >= 30 else 800
    if fam == "L": return 1400 if w >= 35 or latin.startswith("Lucanus") or sid == "GIRAFFA" else 800
    return 3200 if w >= 80 else 1400 if w >= 40 else 800

def java_row(r):
    i, latin, vi, fam, diet, temp, w, mn, mx, fmx, larva, adult, biome = r[:13]
    w, larva, adult = float(w), float(larva), float(adult)
    lo, hi = temp.split(",")
    # Mọi mốc là NGÀY THẬT (trong game: 7 ngày Minecraft = 365 ngày thật)
    total = round(larva*30)
    l1 = clamp(round(total*.10), 14, 35)
    l2 = clamp(round(total*.17), 21, 60)
    l3 = total - l1 - l2
    big = w >= 60
    egg = {"D": 28 if big else 24, "L": 21, "C": 14}[fam]
    pre = {"D": 28 if big else 21, "L": 21, "C": 14}[fam]
    pupa = {"D": 56 if big else 45, "L": 42 if w >= 30 else 35, "C": 35 if w >= 20 else 28}[fam]
    teneral = {"D": 14, "L": 14 if w >= 20 else 10, "C": 7}[fam]
    dorm = {"D": 60 if big else 45, "L": 90 if adult >= 18 else 60, "C": 30}[fam]
    jar = min_jar(i, latin, fam, w)
    humid = {"D": (60, 78), "L": (55, 72), "C": (58, 72)}[fam]
    fw = w * {"D": .55, "L": .5, "C": .7}[fam]
    cannibal = fam != "C" or i in ("GOLIATUS", "ORIENTALIS", "TORQUATA")
    diet = {"F": "FLAKE", "W": "KINSHI_OR_WOOD", "K": "KINSHI_OR_FLAKE"}[diet]
    fam_j = {"D": "DYNASTINAE", "L": "LUCANIDAE", "C": "CETONIINAE"}[fam]
    return (f'    {i}("{latin}", "{vi}", Family.{fam_j}, Diet.{diet}, {lo}, {hi}, {humid[0]}, {humid[1]},\n'
            f'        {round(w*.4,1)}, {w}, {mn}, {mx}, {round(fw,1)}, {fmx}, {egg}, {l1}, {l2}, {l3}, '
            f'{pre}, {pupa}, {teneral}, {dorm}, {round(adult*30)}, {jar}, '
            f'{str(cannibal).lower()}, {str(biome=="J").lower()}, {str("m" in r[17]).lower()})')

JAVA.write_text('''package com.example.beetle.core;

/** SINH TỰ ĐỘNG bởi tools/gen.py từ tools/species.txt. Trọng lượng = gram, size = mm, thời gian = ngày thật (xem BioTime). */
public enum Species {
''' + ",\n".join(java_row(r) for r in rows) + ''';

    public enum Diet { FLAKE, KINSHI_OR_WOOD, KINSHI_OR_FLAKE }
    public enum Family { DYNASTINAE, LUCANIDAE, CETONIINAE }

    public final String latin, vi;
    public final Family family;
    public final Diet diet;
    public final double tempLo, tempHi, humidLo, humidHi;
    public final double maleMinW, maleMaxW, maleMinMm, maleMaxMm, femaleMaxW, femaleMaxMm;
    public final int eggDays, l1Days, l2Days, l3Days, prepupaDays, pupaDays, teneralDays, dormancyDays, adultDays;
    /** Dung tích hũ tối thiểu cho ấu trùng L3 (ml). */
    public final int minJarMl;
    public final boolean cannibal, jungle, metallic;

    Species(String latin, String vi, Family family, Diet diet, double tempLo, double tempHi, double humidLo, double humidHi,
            double maleMinW, double maleMaxW, double maleMinMm, double maleMaxMm, double femaleMaxW, double femaleMaxMm,
            int eggDays, int l1Days, int l2Days, int l3Days, int prepupaDays, int pupaDays,
            int teneralDays, int dormancyDays, int adultDays, int minJarMl,
            boolean cannibal, boolean jungle, boolean metallic) {
        this.latin = latin; this.vi = vi; this.family = family; this.diet = diet;
        this.tempLo = tempLo; this.tempHi = tempHi; this.humidLo = humidLo; this.humidHi = humidHi;
        this.maleMinW = maleMinW; this.maleMaxW = maleMaxW; this.maleMinMm = maleMinMm; this.maleMaxMm = maleMaxMm;
        this.femaleMaxW = femaleMaxW; this.femaleMaxMm = femaleMaxMm;
        this.eggDays = eggDays; this.l1Days = l1Days; this.l2Days = l2Days; this.l3Days = l3Days;
        this.prepupaDays = prepupaDays; this.pupaDays = pupaDays;
        this.teneralDays = teneralDays; this.dormancyDays = dormancyDays; this.adultDays = adultDays;
        this.minJarMl = minJarMl;
        this.cannibal = cannibal; this.jungle = jungle; this.metallic = metallic;
    }

    public boolean isStag() { return family == Family.LUCANIDAE; }
    /** Kẹp kìm đẻ trong gỗ mục; nhóm đẻ trong mùn (Lucanus, Odontolabis...) thì không cần. */
    public boolean needsWood() { return isStag() && diet != Diet.FLAKE; }
    /** Con đực có sừng hoặc kìm lớn. */
    public boolean hasWeapon() { return this != RUCKERI && this != MARGINATA && this != SPECIOSA; }
}
''', "utf-8")

# ---------------- Model khối kiểu voxel ----------------
# Toạ độ model Minecraft: đầu quay về -z, tâm x = 8. Khối = (x0,y0,z0,x1,y1,z1,texture)
BASE = ROOT/"tools/base"
ORIG = ("HERCULES", "CAUCASUS", "TITANUS", "MUELLERI")

def nums(s): return [[float(v) for v in b.split(",")] for b in s.split()]
def mirror(b): return [16-b[3], b[1], b[2], 16-b[0], b[4], b[5]]

# sừng: (khối giữa, khối một bên sẽ lật đối xứng)
H = {
 "herc": ("7,6,2,9,7.5,6 7.25,5.5,-4,8.75,6.75,2 7.25,4.5,-5,8.75,5.5,-4 7.25,2,-2,8.75,3,3 7.25,3,-2,8.75,4,-1", ""),
 "nept": ("7,6,2,9,7.5,6 7.25,6,-4,8.75,7,2 7.25,5,-6,8.75,6,-4 7.25,2,-3,8.75,3,3 7.25,3,-4,8.75,4.5,-3", "5,5,1.5,6,6,4.5"),
 "mega": ("7,2,-1,9,4,3 7,4,-2,9,6,0", "4.5,4.5,2.5,6,6,5 4.5,4.5,1,5.5,5.5,2.5 5.75,6,-2.75,7.25,7,-1"),
 "mars": ("7,2,-2,9,4,3 7,3.5,-3.5,9,5,-2", "3.5,4.5,3.5,5,6,5 5.75,5,-4,7,6,-3"),
 "chal": ("7.5,2,-1,8.5,3,3 7.5,3,-2,8.5,5,-1", "4.5,5,0,5.75,6.25,5 5.5,5,-2,6.75,6,0.5"),
 "atlas": ("7.5,2,0,8.5,3,3 7.5,3,-1,8.5,4.5,0", "4.5,5,1.5,5.75,6.25,5 5.5,5,0,6.75,6,1.5"),
 "kabuto": ("7.25,2,0,8.75,3.5,3 7.25,3.5,-1.5,8.75,5,0.5 7.25,5,-3,8.75,6.5,-1 7.25,6,4,8.75,7,5.5 7.25,6.25,3,8.75,7,4",
            "6,6.5,-4,7.25,7.5,-2.5 5.25,7.5,-4.5,6.25,8.5,-3.5"),
 "eupa": ("7.5,2,-2,8.5,3,3 7.5,3,-3,8.5,6,-2", "4.25,5,1.5,5.5,6,5 4.25,6,0.5,5.5,7,1.5 6,6,3,7,7,5 6,7,2,7,8,3"),
 "becc": ("7.25,2,-2,8.75,3,3 7.25,3,-3,8.75,5,-2 7.5,5,-3,8.5,7,-2", "5.25,6,3,6.25,7,6 5.25,6,2,6.25,6.75,3"),
 "xylo": ("7,6,3,9,7,6 7.25,6,1,8.75,7,3 7.25,2,0,8.75,3,3 7.25,3,-1,8.75,5,0.5", "6.25,5.75,0,7.25,6.75,1 6.25,5,-1.5,7.25,6,-0.5"),
 "golofa": ("7.25,6,4,8.75,9,5.5 7.25,9,4,8.75,10,5 7.25,2,0,8.75,3,3 7.25,3,-1,8.75,5,0.5 7.25,5,-1.5,8.75,9,0 7.25,8,0,8.75,9,1", ""),
 "augo": ("7.25,2,0,8.75,3,3 7.25,3,-1,8.75,6,0 7.25,6,-0.5,8.75,7,1", "5,5,1.5,6,6.5,5"),
 "oryc": ("7.25,3,2,8.75,7,3.5 7.25,7,2.5,8.75,8.5,4", ""),
 "strat": ("7.25,6,4.5,8.75,8,5.5 7.5,4,3,8.5,5,4", "5,6,3,6,7.5,4.5"),
 "xylos": ("7.25,2,0,8.75,3,3 7.25,3,-1,8.75,5.5,0.5 7,6,2,9,7,5", "6,6,0.5,7,7,2"),
 "yhorn": ("7,2.5,0,9,3.5,3", "6,3,-1.5,7.25,4.5,0"),
 "spike": ("7.5,3,0.5,8.5,4,3 7.5,4,0,8.5,5,1", ""),
 "none": ("", ""),
}
# kìm (một bên, sẽ lật đối xứng)
J = {
 "titan": "5,2,-1,6.5,3,2.5 4.5,2,-3,5.75,3,-1 5.5,2,-4,7,3,-3 6.5,2,-0.5,7.25,3,0.5",
 "curved": "5,2,0,6.5,3,2.5 4,2,-2,5.5,3,0 4.5,2,-3,6,3,-2 6,2,-3.5,7.5,3,-2.5 5.5,2,-1,6.5,3,0",
 "antaeus": "5,2,-1,6.75,3.25,2.5 4.5,2,-3.5,6.25,3.25,-1 5.5,2,-4.5,7.25,3,-3.5 6.25,2,-2,7.25,3,-1",
 "giraffe": "5.5,2,-1,6.75,3,2.5 5,2,-5,6.25,3,-1 5,2,-8,6,3,-5 5.5,2,-9,7,3,-8 6.25,2,-3,7,3,-2.25 6,2,-5.5,6.75,3,-4.75 6,2,-7.5,6.75,3,-6.75",
 "saw": "5,2,-1,6.25,3,2.5 4.5,2,-4,5.75,3,-1 5.25,2,-5,7,3,-4 6.25,2,0,7,3,0.75 5.75,2,-1.75,6.5,3,-1 5.75,2,-3.25,6.5,3,-2.5",
 "cervus": "5,2,0,6.25,3,2.5 4,3,-2,5.5,4.25,0 4,3.5,-4,5.25,4.5,-2 5,3.5,-5,6.5,4.5,-4 5.5,3,-2,7,4,-1 3.5,3.5,-5.25,4.5,4.5,-4",
 "miyama": "5,2,0,6.25,3,2.5 4,3,-2,5.5,4.25,0 4.25,3.25,-4,5.5,4.25,-2 5.5,2.5,-4.75,6.75,3.5,-4 6.25,2,0,7,3,1 5.5,3,-1.5,6.5,4,-0.75 5.5,3,-3,6.25,4,-2.25",
 "cyclo": "5.75,2,-1,6.75,2.75,2.5 5.25,2,-5,6,2.75,-1 5,2,-8,5.75,2.75,-5 5.5,2,-9.5,7.5,2.75,-8 6.5,2,-1,7,2.75,-0.25 5.75,2,-5.5,6.5,2.75,-4.75",
 "allot": "5,2,0,6.25,3,2.5 4.25,2.5,-2,5.5,3.5,0 4.75,3.5,-3,6,4.5,-2 5.75,4.5,-3.5,7,5.5,-2.5 5.75,2.75,-1.25,6.75,3.5,-0.5",
 "tarand": "4.75,2,0,6.5,3.5,2.5 4.25,2,-1.5,6,3.5,0 5.5,2,-2.5,7.5,3.5,-1.5 6.25,2,-0.25,7,3,0.75",
 "hexa": "4.75,2.5,0,6.25,3.75,2.5 4,2.5,-3,5.25,3.75,0 4.5,1.5,-5,5.75,2.75,-3 5.75,1,-6,7.25,2,-5 6,2.5,-1,7,3.5,-0.25",
 "rhaet": "5,2,0,6.25,3,2.5 4,2.5,-2,5.25,3.75,0 4,3.75,-3,5.25,5,-2 5,5,-3,6.5,6,-2",
 "chias": "5.75,2.5,-1,6.5,3.25,2.5 5,2.75,-5,5.75,3.5,-1 5.25,2,-8,6,2.75,-5 6,1.25,-10,6.75,2,-8 6.5,2.5,-2,7.25,3.25,-1.25 5.75,2.25,-6,6.5,3,-5.25",
 "small": "6,2.5,0,7,3.5,3 5.75,3,-1.5,6.75,4,0 5.75,4,-2.5,6.75,5,-1.5 6.25,5,-2.5,7.25,5.75,-1.75",
}

def adult(r, male):
    fam, style = r[3], r[13]
    out = []
    def add(t, *b): out.append([float(v) for v in b] + [t])
    if fam == "D":
        w = 3.75 if style in ("mega", "mars") else 3.5 if style in ("chal", "atlas") else 3
        h = 6 if style in ("mega", "mars") else 5.5
        add("a", 8-w,1.5,8, 8+w,h,14); add("a", 8.5-w,1.5,14, 7.5+w,h-1,15)
        add("t", 8-w,1.5,4.5, 8+w,h+.5,8); add("b", 6.5,1.5,3, 9.5,4,4.5)
    elif fam == "L":
        g = r[1].split()[0]
        w = {"Prosopocoilus": 2.5, "Cyclommatus": 2.25, "Chiasognathus": 2.25, "Lamprima": 2.5, "Lucanus": 2.75}.get(g, 3)
        h = 4 if g in ("Dorcus", "Prosopocoilus", "Cyclommatus", "Hexarthrius") else 5
        hw = min(w, 3) if male else 2
        add("a", 8-w,1.5,8, 8+w,h,14.5); add("t", 7.75-w,1.5,5, 8.25+w,h,8); add("b" if male else "t", 8-hw,1.5,2.5, 8+hw,h-.5,5)
    else:
        w = 3.5
        add("a", 4.5,1.5,8, 11.5,4.5,13.5); add("a", 5.5,1.5,13.5, 10.5,3.5,14.5)
        add("t", 5,1.5,4.5, 11,4.75,8); add("b", 6.5,1.5,3, 9.5,3.5,4.5)
    if male and fam != "L":
        mid, side = H[style]
        ht = "t" if r[0] in ("GOLIATUS", "ORIENTALIS") else "b"
        for b in nums(mid): add(ht, *b)
        for b in nums(side): add(ht, *b); add(ht, *mirror(b))
    elif fam == "L":
        for b in nums(J[style] if male else "6,2,1,7,3,2.5"): add("b", *b); add("b", *mirror(b))
    dx = max(0, w-3)
    for z in (5.5, 8.5, 11.5):
        for b in ([2.5-dx,1,z, 5-dx,2,z+1], [2-dx,0,z, 3-dx,1,z+1]): add("b", *b); add("b", *mirror(b))
    return out

def pupa(r, male):
    out = [b+["a"] for b in nums("5.5,0,6,10.5,4,13 6,0,3.5,10,4,6 6.5,0.5,13,9.5,3,15 5,0,7.5,11,2,11")]
    fam, style = r[3], r[13]
    extra = []
    if male and fam == "D":
        extra = nums("7.25,3,-2,8.75,4.5,4")
        if style in ("chal", "atlas", "mega", "mars", "eupa", "becc"): extra += nums("5.5,3,0,6.5,4,4 9.5,3,0,10.5,4,4")
    elif male and fam == "L":
        z = -2 if style in ("giraffe", "cyclo", "chias") else 1
        extra = nums(f"6,0.5,{z},7.25,1.75,4 8.75,0.5,{z},10,1.75,4")
    elif male and style in ("yhorn", "spike"):
        extra = nums("7.25,2,1.5,8.75,3,3.5")
    return out + [b+["a"] for b in extra]

def load_model(name):
    d = json.loads((BASE/"models"/f"{name}.json").read_text())
    boxes = [e["from"]+e["to"]+[e["faces"]["up"]["texture"][1:]] for e in d["elements"]]
    tex = {k: v.split("/")[-1] for k, v in d["textures"].items() if k != "particle"}
    return d, boxes, tex

def elements(boxes):
    out = []
    for x0,y0,z0,x1,y1,z1,t,*_ in boxes:
        dx, dy, dz = (round(min(16, v), 2) for v in (x1-x0, y1-y0, z1-z0))
        sizes = dict(north=(dx,dy), south=(dx,dy), east=(dz,dy), west=(dz,dy), up=(dx,dz), down=(dx,dz))
        out.append({"from": [x0,y0,z0], "to": [x1,y1,z1],
                    "faces": {f: {"uv": [0,0,u,v], "texture": "#"+t} for f, (u, v) in sizes.items()}})
    return out

# ---------------- Texture 16×16 ----------------
def rgbt(h): return tuple(int(h[i:i+2], 16) for i in (0, 2, 4))
def lerp(a, b, t): return tuple(int(x*(1-t) + y*t) for x, y in zip(a, b))
def lum(c): return .3*c[0] + .6*c[1] + .1*c[2]

def texture(base, seed, pattern="", mark=(23,18,14)):
    rnd = random.Random(seed)
    n = 4 if lum(base) < 45 else 9
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            c = base
            if "m" in pattern: c = lerp(c, (min(255, c[0]+110), min(255, c[1]+80), c[2]//2), min(1, (x+y)/11)*.6)
            if "s" in pattern and (x % 8, y % 8) in ((1,1),(2,1),(1,2),(4,2),(3,4),(4,4),(5,5),(0,6)): c = mark
            if "z" in pattern and x % 8 in (1, 4): c = mark
            if "t" in pattern and x % 8 in (1, 4) and y % 16 < 12: c = mark
            if "g" in pattern and (x, y) in ((1,1),(2,1),(1,2)): c = lerp(c, (200,180,170), .28)
            d = rnd.randint(-n, n)
            img.putpixel((x, y), tuple(max(0, min(255, v+d)) for v in c) + (255,))
    return img

def species_textures(r, texdir):
    sid, fam, flags = r[0], r[3], r[17]
    if sid in ORIG:
        low = sid.lower()
        _, _, tex = load_model(f"adult_{low}_male")
        a, b = tex["a"], tex["b"]
        return {"a": a, "t": b, "b": b}, f"{low}_mutant"
    a, t, b = rgbt(r[14]), rgbt(r[15]), rgbt(r[16])
    pat = "".join(c for c in flags if c in "szm")
    if lum(a) < 45: pat = pat.replace("m", "g")
    if not pat and fam == "L": pat = "g"
    mark = (232,226,208) if fam == "C" and sid != "ORIENTALIS" else (23,18,14)
    if "z" in flags: mark = (40,26,12)
    low = sid.lower()
    names = {"a": f"{low}_a", "t": f"{low}_t", "b": f"{low}_b"}
    texture(a, sid, pat, mark).save(texdir/f"{names['a']}.png")
    texture(t, sid+"t", "t" if "t" in flags else "", (26,18,16) if lum(t) > 128 else (232,226,208)).save(texdir/f"{names['t']}.png")
    texture(b, sid+"b").save(texdir/f"{names['b']}.png")
    mut = lerp((a[2], a[0], a[1]), (48,72,160), .35)
    if lum(mut) < 45: mut = (58,44,110)
    texture(mut, sid+"mu", pat.replace("m", "")+"m", mark).save(texdir/f"{low}_mutant.png")
    return names, f"{low}_mutant"

# ---------------- Rig cho hộp nuôi (khớp chuyển động) ----------------
U = 20.0
ZC = 8.0
def center(boxes):
    global ZC
    ZC = (min(b[2] for b in boxes) + max(b[5] for b in boxes)) / 2
def to_rig(b, t, uo=0):
    x0,y0,z0,x1,y1,z1 = b[:6]
    return [round(v, 4) for v in ((8-x1)/U, y0/U, (ZC-z1)/U, (8-x0)/U, y1/U, (ZC-z0)/U)] + [t, uo]
def pv(x, y, z): return [round((8-x)/U, 4), round(y/U, 4), round((ZC-z)/U, 4)]

def rig_parts(boxes, keys, stag, wings=True):
    parts = {}
    def part(g, i, pivot): return parts.setdefault((g, i), {"g": g, "i": i, "pv": pivot, "b": []})
    top = 4
    for bx in boxes:
        x0,y0,z0,x1,y1,z1,t = bx[:7]
        tag = bx[7] if len(bx) > 7 else None
        k = keys.index(t)
        cx = (x0+x1)/2
        side = 0 if cx > 8 else 1
        if tag == "ant":
            part("ant", side, pv(8+(-1.6 if cx < 8 else 1.6), 3.2, 3))["b"].append(to_rig(bx, k))
        elif tag == "horn":
            part("horn", 0, pv(8, 3.5, 4.5))["b"].append(to_rig(bx, k))
        elif tag == "mand":
            part("mand", side, pv(8+(-2 if cx < 8 else 2), (y0+y1)/2, 2.5))["b"].append(to_rig(bx, k))
        elif tag == "ely":
            part("ely", side, pv(8, 4.5, 8))["b"].append(to_rig(bx, k))
        elif tag == "body":
            part("body", 0, pv(8, 0, 8))["b"].append(to_rig(bx, k))
        elif y1 <= 2.01 and (x1 <= 5.01 or x0 >= 10.99) and z0 >= 5:
            i = int(round((z0-5.5)/3))*2 + side
            part("leg", i, pv(x1 if cx < 8 else x0, 1.5, z0+.5))["b"].append(to_rig(bx, k))
        elif stag and z1 <= 3.5 and abs(cx-8) > .5:
            part("mand", side, pv(cx, (y0+y1)/2, 2.5))["b"].append(to_rig(bx, k))
        elif not stag and y0 > 1.6 and z1 <= 8.01:
            part("horn", 0, pv(8, 3.5, 4.5))["b"].append(to_rig(bx, k))
        elif z0 >= 7.99 and x1-x0 > 3 and wings:
            top = max(top, y1)
            half = (x1-x0)/2
            part("ely", 0, pv(8, y1, 8))["b"].append(to_rig([8,y0,z0,x1,y1,z1], k, round(half/16, 4)))
            part("ely", 1, pv(8, y1, 8))["b"].append(to_rig([x0,y0,z0,8,y1,z1], k))
        else:
            part("body", 0, pv(8, 0, 8))["b"].append(to_rig(bx, k))
    if wings and ("ely", 0) in parts:
        for side, (a, b) in enumerate(((8, 11.5), (4.5, 8))):
            part("wing", side, pv(8, top-.5, 8.5))["b"].append(to_rig([a,top-.75,8.5,b,top-.5,16], len(keys)))
    # mắt: hai khối nhỏ ở hai bên đầu (màu do gene quyết định khi vẽ)
    heads = [b for b in boxes if 2.4 <= b[2] <= 3.1 and b[5] <= 5.1 and b[1] <= 1.6 and b[3]-b[0] >= 2.5]
    if wings and heads:
        x0,y0,z0,x1,y1,z1 = heads[0][:6]
        for side, (a, b) in enumerate(((x1-.3, x1+.3), (x0-.3, x0+.3))):
            part("eye", side, pv((a+b)/2, y1-.8, z0+.5))["b"].append(to_rig([a,y1-1.25,z0+.1,b,y1-.35,z0+1], 0))
    return list(parts.values())

# ---------------- Ảnh xem trước (chiếu isometric) ----------------
def iso(boxes, texs, W, Hh):
    proj = lambda x, y, z: (.866*(x+z), .5*(x-z) - y)
    pts = [proj(x, y, z) for b in boxes for x in (b[0], b[3]) for y in (b[1], b[4]) for z in (b[2], b[5])]
    lx, hx = min(p[0] for p in pts), max(p[0] for p in pts)
    ly, hy = min(p[1] for p in pts), max(p[1] for p in pts)
    s = min(6.5, (W-8)/(hx-lx), (Hh-8)/(hy-ly))
    ox, oy = W/2 - (lx+hx)/2*s, Hh/2 - (ly+hy)/2*s
    cells = []
    def steps(n): return [(i, min(n, i+1)) for i in range(int(math.ceil(n - 1e-6)))]
    for x0,y0,z0,x1,y1,z1,t,*_ in boxes:
        px = texs[t].load()
        for du, dv, shade, pt in ((x1-x0, z1-z0, 1.12, lambda u, v: (x0+u, y1, z0+v)),
                                  (x1-x0, y1-y0, .85, lambda u, v: (x0+u, y1-v, z0)),
                                  (z1-z0, y1-y0, .68, lambda u, v: (x1, y1-v, z0+u))):
            for u0, u1 in steps(du):
                for v0, v1 in steps(dv):
                    q = [pt(u0,v0), pt(u1,v0), pt(u1,v1), pt(u0,v1)]
                    c = px[int(u0) % 16, int(v0) % 16]
                    depth = sum(p[0]-p[2]+p[1]*1.2 for p in q)
                    cells.append((depth, [(ox+a*s, oy+b*s) for a, b in (proj(*p) for p in q)],
                                  tuple(min(255, int(c[i]*shade)) for i in range(3))))
    img = Image.new("RGBA", (W*2, Hh*2))
    d = ImageDraw.Draw(img)
    for _, q, c in sorted(cells, key=lambda f: f[0]):
        d.polygon([(x*2, y*2) for x, y in q], fill=c+(255,), outline=c+(255,))
    return img.resize((W, Hh), Image.LANCZOS)

def main():
    if "--species-only" in sys.argv: return
    rigs, texdir, modeldir = RES/"rigs", RES/"textures/item/beetle", RES/"models/item/beetle"
    for p in (rigs, texdir, modeldir):
        shutil.rmtree(p, ignore_errors=True); p.mkdir(parents=True)
    shutil.rmtree(RES/"textures/entity", ignore_errors=True)
    for f in (BASE/"textures").glob("*.png"): shutil.copy(f, texdir)
    def dump(path, obj): path.write_text(json.dumps(obj, separators=(",", ":")), "utf-8")
    ns = "beetlebreeding:item/beetle/"
    def path(n): return f"beetlebreeding:textures/item/beetle/{n}.png"
    overrides = []
    def over(n, m): overrides.append({"predicate": {"custom_model_data": n}, "model": ns+m})

    larva_t = {}
    for n, name in enumerate(("egg", "larva_l1", "larva_l2", "larva_l3", "prepupa"), 1):
        shutil.copy(BASE/"models"/f"{name}.json", modeldir)
        over(n, name)
        d, boxes, tex = load_model(name)
        keys = sorted(tex)
        center(boxes)
        larva_t[name] = [path(tex[k]) for k in keys]
        if name == "egg":
            dump(rigs/"egg.json", {"t": {"egg": larva_t[name]},
                                   "p": [{"g": "body", "i": 0, "pv": [0,0,0], "b": [to_rig(b, keys.index(b[6])) for b in boxes]}]})
        elif name == "larva_l3":
            dump(rigs/"larva.json", {"t": None, "p": [{"g": "seg", "i": i, "pv": pv((b[0]+b[3])/2, b[1], (b[2]+b[5])/2),
                                                      "b": [to_rig(b, keys.index(b[6]))]} for i, b in enumerate(boxes)]})
    larva = json.loads((rigs/"larva.json").read_text())
    larva["t"] = {k.replace("larva_", ""): v for k, v in larva_t.items() if k != "egg"}
    dump(rigs/"larva.json", larva)

    built = {}
    for n, r in enumerate(rows):
        sid, low = r[0], r[0].lower()
        names, mutant = species_textures(r, texdir)
        for sx, sex in enumerate(("male", "female")):
            v = n*2 + sx
            name = f"adult_{low}_{sex}"
            if sid in ORIG:
                d, boxes, tex = load_model(name)
                boxes = [b[:6] + [b[6]] for b in boxes]
                _, pboxes, _ = load_model(f"pupa_{low}_{sex}")
                pboxes = [b[:6] + ["a"] for b in pboxes]
                keys = ["a", "b"]
                boxes = detail.apply(sid, n, r[3], sx == 0, boxes, has_t=False)
                d["elements"] = elements(boxes)
                dump(modeldir/f"{name}.json", d)
            else:
                boxes, pboxes, keys = adult(r, sx == 0), pupa(r, sx == 0), ["a", "t", "b"]
                boxes = detail.apply(sid, n, r[3], sx == 0, boxes)
                refs = {k: ns+names[k] for k in keys}
                model = {"parent": "minecraft:block/block", "textures": {"particle": refs["a"], **refs}, "elements": elements(boxes)}
                length = max(b[5] for b in boxes) - min(b[2] for b in boxes)
                if length > 20:
                    sc = round(.625*20/length, 3)
                    model["display"] = {"gui": {"rotation": [30,225,0], "translation": [0,0,0], "scale": [sc,sc,sc]}}
                dump(modeldir/f"{name}.json", model)
            teneral = {"a": "teneral", "t": "teneral_dark", "b": "teneral_dark"}
            dump(modeldir/f"teneral_{low}_{sex}.json", {"parent": ns+name, "textures": {k: ns+teneral[k] for k in keys}})
            dump(modeldir/f"mutant_{low}_{sex}.json", {"parent": ns+name, "textures": {"a": ns+mutant}})
            dump(modeldir/f"pupa_{low}_{sex}.json", {"parent": "minecraft:block/block",
                 "textures": {"particle": ns+"pupa", "a": ns+"pupa"}, "elements": elements(pboxes)})
            normal = [path(names[k]) for k in keys]
            center(boxes)
            body = rig_parts(boxes, keys, r[3] == "L")
            center(pboxes)
            shell = [{"g": "body", "i": 0, "pv": [0,0,0], "b": [to_rig(b, 0) for b in pboxes]}]
            dump(rigs/f"{low}_{'m' if sx == 0 else 'f'}.json", {
                "t": {"adult": normal + [path("teneral")], "teneral": [path(teneral[k]) for k in keys] + [path("teneral")],
                      "mutant": [path(mutant if k == "a" else names[k]) for k in keys] + [path("teneral")], "pupa": [path("pupa")]},
                "p": body, "pp": shell})
            built[(n, sx)] = (boxes, {k: Image.open(texdir/f"{names[k]}.png").convert("RGBA") for k in keys})
    for base, kind in ((10000, "pupa"), (20000, "adult"), (30000, "teneral"), (40000, "mutant")):
        for n, r in enumerate(rows):
            for sx, sex in enumerate(("male", "female")):
                over(base + n*2 + sx, f"{kind}_{r[0].lower()}_{sex}")
    dump(RES/"models/item/beetle.json", {"parent": ns+"egg", "overrides": overrides})

    font = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", 11) if pathlib.Path(
        "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf").exists() else ImageFont.load_default()
    shutil.rmtree(ROOT/"preview", ignore_errors=True); (ROOT/"preview").mkdir()
    for sx, fn in ((0, "duc.png"), (1, "cai.png")):
        sheet = Image.new("RGB", (8*160, 10*150), (209, 214, 204))
        d = ImageDraw.Draw(sheet)
        for n, r in enumerate(rows):
            x, y = n % 8*160, n//8*150
            im = iso(*built[(n, sx)], 160, 130)
            sheet.paste(im, (x, y), im)
            d.text((x+80, y+139), r[1], fill=(30, 25, 20), font=font, anchor="mm")
        sheet.save(ROOT/"preview"/fn, optimize=True)
    print("models", len(list(modeldir.glob("*.json"))), "rigs", len(list(rigs.glob("*.json"))), "textures", len(list(texdir.glob("*.png"))))

main()
