"""Chi tiết riêng cho từng loài (theo đặc điểm ngoài đời), vẫn ghép bằng khối hộp.
Khối thêm có phần tử thứ 8 = nhóm khớp: body, ely, horn, mand, ant."""

# W/H/L = tỉ lệ rộng/cao/dài bụng; a1..a3 = kiểu râu; th/tt = gai dưới/trên sừng theo z; mt = răng kìm z*dài;
# fk = ngọn chẻ; sp = gai bên ngực; tb = u ngực; hw = đầu rộng; sc = mảnh thuẫn; edge/ridge/groove/fur/brush/knob/tail/sh/crest/tuft
DETAIL = {
 # Dynastinae
 "HERCULES": "a1 brush th:-1", "NEPTUNE": "a1 tt:0,1.5 th:-2", "SATANAS": "a1 brush th:0 groove W1.04",
 "TITYUS": "a1 sp:1 H0.94 L0.92", "GRANTII": "a1 th:-3 sh W0.95", "HYLLUS": "a1 tt:1 knob tail",
 "MAYA": "a1 tt:-0.5,0.5,1.5 L1.04", "ACTAEON": "a1 sp:1 W1.14 H1.08", "ELEPHAS": "a1 fur tuft W1.08",
 "MARS": "a1 fk edge W1.1 L1.05", "ANUBIS": "a1 fk tail W0.94 H0.95", "GYAS": "a1 sp:1 fur H1.04",
 "OCCIDENTALE": "a1 sp:2 groove W1.12", "CAUCASUS": "a1 tt:-1 edge", "ATLAS": "a1 ridge W0.95 L0.94",
 "MOELLENKAMPI": "a1 sp:1 sh W0.92 L1.04", "KABUTO": "a3 fk tb:1 H0.96", "GRACILICORNIS": "a1 tb:2 ridge W1.02",
 "BIRMANICUS": "a1 tb:2 groove L0.92", "BECCARII": "a1 sp:2 knob", "GIDEON": "a3 th:-1 edge L1.03",
 "ULYSSES": "a3 tt:1 sh W1.06", "PORTERI": "a1 brush fur L1.06", "CLAVIGER": "a1 fk brush H1.05",
 "EACUS": "a1 brush W0.9 L0.93", "AUGOSOMA": "a1 fk edge L1.05", "RHINOCEROS": "a3 tb:2 knob W1.04",
 "NASICORNIS": "a3 tb:3 tuft W0.98", "ALOEUS": "a1 sp:1 tb:1 groove", "BARBAROSSA": "a1 tb:2 fur W1.03",
 "DAVIDIS": "a3 fk tb:1 tail",
 # Lucanidae
 "TITANUS": "a2 groove", "HOPEI": "a2 mt:0*1.3 W1.04 groove", "CURVIDENS": "a2 mt:-2*0.8 H1.05",
 "ANTAEUS": "a2 mt:-1*1.6 hw:1.12 W1.08", "GRANDIS": "a2 mt:-3.5*1.5 L1.06", "ALCIDES": "a2 mt:1.5*1.4 hw:1.24 W1.1",
 "BUCEPHALUS": "a2 mt:1*1.0 hw:1.3 H1.1", "RECTUS": "a2 mt:0*0.6 W0.9 H0.9", "SCHENKLINGI": "a2 mt:-1.5*1.2 sh",
 "REICHEI": "a2 mt:0.5*0.6,-1*0.6 W0.92 L0.9", "GIRAFFA": "a2 mt:0*0.6,-2*0.6,-4*0.6,-6*0.6 ridge",
 "INCLINATUS": "a2 mt:0*0.8,-1.5*0.8,-3*0.8 tail", "BISON": "a2 mt:0*0.9,-3*0.9 edge", "ZEBRA": "a2 mt:0*0.6,-2.5*0.6 groove W0.94",
 "SAVAGEI": "a2 mt:-2*0.7,-3*0.7,-4*0.7 H0.94", "ASTACOIDES": "a2 mt:-1*0.8 fk", "CERVUS": "a2 mt:0*0.9,-2*0.9 fk knob",
 "MIYAMA": "a2 crest fur mt:-1.5*0.8", "ELAPHUS": "a2 mt:0*1.2,-1.5*1.0,-3*0.8 fk hw:1.1",
 "FORMOSANUS": "a2 crest mt:-2*0.9 L0.96", "METALLIFER": "a2 mt:-4*0.7 ridge W0.92", "CYC_ELAPHUS": "a2 mt:-2*0.7,-4*0.7,-6*0.7",
 "MNISZECHI": "a2 mt:-5*0.6 edge L1.08", "ROSENBERGI": "a2 mt:-2*0.9,-3*0.7 sh", "ALLO_MOELL": "a2 mt:-1*1.3 fur",
 "TARANDUS": "a2 fk H1.12 W1.06", "MELLYI": "a2 mt:1*1.1 edge tail", "MANDIBULARIS": "a2 mt:1.5*1.0,-4*0.6 L1.1",
 "PARRYI": "a2 mt:0*0.7,-2*0.7,-4*0.7 edge", "CUVERA": "a2 edge mt:-2*1.1", "FEMORALIS": "a2 edge tuft mt:-1*0.8",
 "SIVA": "a2 edge mt:0.5*1.0,-1.5*0.8 hw:1.08", "MUELLERI": "a2 ridge", "ADOLPHINAE": "a2 mt:0*0.5,-1*0.5 H0.92",
 "WESTWOODI": "a2 mt:-1*1.2 knob W1.04", "DIDIERI": "a2 mt:0*1.0,-2.5*1.0 fk", "CRENATUS": "a2 mt:0.5*0.7,-1*0.7,-2.5*0.7 hw:1.15",
 "CHIASOGNATHUS": "a2 mt:-2*0.5,-4*0.5,-6*0.5,-8*0.5 tuft", "NEOLUCANUS": "a2 hw:0.9 W1.16 H1.12 L0.9",
 # Cetoniinae
 "GOLIATUS": "a3 sc:3 sh W1.1 L1.05", "ORIENTALIS": "a3 sc:2.5 W1.08 edge", "TORQUATA": "a3 sc:2 fk H1.06",
 "POLYPHEMUS": "a3 sc:2 sp:1", "DERBYANA": "a3 sc:1.5 tb:2 L0.95", "RUCKERI": "a3 sc:3.5 tuft W0.94",
 "MARGINATA": "a3 sc:2.5 edge L0.92", "GUTTATA": "a3 sc:1.5 ridge W0.96", "GRALLI": "a3 sc:3 knob", "SPECIOSA": "a3 sc:2 W0.9 H0.92",
}

def _r(v): return round(v, 3)
def _box(x0, y0, z0, x1, y1, z1, t, g): return [_r(x0), _r(y0), _r(z0), _r(x1), _r(y1), _r(z1), t, g]
def _pair(out, x0, y0, z0, x1, y1, z1, t, g):
    out.append(_box(x0, y0, z0, x1, y1, z1, t, g))
    out.append(_box(16-x1, y0, z0, 16-x0, y1, z1, t, g))

def apply(sid, index, fam, male, boxes, has_t=True):
    tokens = DETAIL.get(sid, "").split()
    num = {k: float(t[1:]) for t in tokens for k in "WHL" if t.startswith(k) and t[1:2].isdigit()}
    # sai khác nhỏ cố định theo loài: bảo đảm không hai loài nào trùng hình
    w = num.get("W", 1) * (1 + ((index*5) % 11 - 5)*0.006)
    h = num.get("H", 1) * (1 + ((index*3) % 7 - 3)*0.008)
    l = num.get("L", 1) * (1 + ((index*7) % 13 - 6)*0.007)
    t = "t" if has_t else "b"
    flags = {k.split(":")[0]: (k.split(":")[1] if ":" in k else "") for k in tokens}
    if sid == "":
        return boxes

    base = []
    for b in boxes:
        x0, y0, z0, x1, y1, z1, tex = b[:7]
        leg = y1 <= 2.01 and (x1 <= 5.01 or x0 >= 10.99) and z0 >= 5
        if not leg:
            x0, x1 = 8+(x0-8)*w, 8+(x1-8)*w
            if y0 > 1.5: y0 = 1.5+(y0-1.5)*h
            if y1 > 1.5: y1 = 1.5+(y1-1.5)*h
            if z0 >= 7.99: z0 = 8+(z0-8)*l
            if z1 > 8: z1 = 8+(z1-8)*l
            if "hw" in flags and fam == "L" and abs(z1-5) < .01 and z0 < 3:
                f = float(flags["hw"]); x0, x1 = 8+(x0-8)*f, 8+(x1-8)*f
        base.append([_r(x0), _r(y0), _r(z0), _r(x1), _r(y1), _r(z1), tex])

    legs = lambda b: b[4] <= 2.01 and (b[3] <= 5.01 or b[0] >= 10.99) and b[2] >= 5
    abdomen = max((b for b in base if abs(b[2]-8) < .01 and not legs(b)), key=lambda b: (b[3]-b[0])*(b[4]-b[1]))
    ax0, ax1, top, tail = abdomen[0], abdomen[3], abdomen[4], abdomen[5]
    chest = [b for b in base if b[2] < 7.9 and b[5] <= 8.01 and b[3]-b[0] > 4 and b[1] <= 1.51]
    thorax = max(chest, key=lambda b: b[2]) if chest else abdomen
    heads = [b for b in base if 2.4 <= b[2] <= 3.1 and b[5] <= 5.1 and b[1] <= 1.6]
    head = heads[0] if heads else [6, 1.5, 3, 10, 3.5, 5, "b"]
    horn = [b for b in base if b[2] < 4.5 and b[1] > 1.6 and abs((b[0]+b[3])/2-8) < 1 and b[5] <= 8.01]
    mand = [b for b in base if fam == "L" and b[5] <= 3.5 and abs((b[0]+b[3])/2-8) > .5]
    out = []

    # râu (đực và cái đều có)
    z = head[2]; hx = head[0]
    style = "a1" if "a1" in flags else "a2" if "a2" in flags else "a3"
    if style == "a1":
        _pair(out, hx-.6, 2.9, z-.9, hx+.1, 3.4, z+.4, "b", "ant")
        _pair(out, hx-1.2, 2.75, z-1.7, hx, 3.6, z-.9, t, "ant")
    elif style == "a2":
        _pair(out, hx-1.8, 2.6, z+.8, hx, 3.0, z+1.2, "b", "ant")
        _pair(out, hx-2.2, 2.6, z-.8, hx-1.8, 3.0, z+1.2, "b", "ant")
        _pair(out, hx-2.7, 2.5, z-1.7, hx-1.7, 3.2, z-.8, t, "ant")
    else:
        _pair(out, hx-.4, 3.0, z-1.6, hx+.1, 3.4, z+.2, "b", "ant")
        _pair(out, hx-1.1, 2.9, z-2.3, hx+.2, 3.5, z-1.6, t, "ant")

    def span(cands, at):
        hit = [b for b in cands if b[2]-.01 <= at <= b[5]+.01]
        return hit or [min(cands, key=lambda b: abs((b[2]+b[5])/2-at))]

    if male and fam != "L" and horn:
        for key, under in (("th", True), ("tt", False)):
            for at in (float(v) for v in flags.get(key, "").split(",") if v):
                if under:
                    b = max(span(horn, at), key=lambda b: b[1]); out.append(_box(7.6, b[1]-.9, at, 8.4, b[1], at+.6, "b", "horn"))
                else:
                    b = min(span(horn, at), key=lambda b: b[1]); out.append(_box(7.6, b[4], at, 8.4, b[4]+.9, at+.6, "b", "horn"))
        if "brush" in flags:
            upper = max(horn, key=lambda b: b[4])
            z0 = max(upper[2], -3)
            for k in range(5):
                zz = z0 + k*1.0
                b = max(span(horn, zz), key=lambda b: b[1]); out.append(_box(7.7, b[1]-.45, zz, 8.3, b[1], zz+.35, t, "horn"))
        if "fk" in flags:
            tip = min(horn, key=lambda b: b[2])
            _pair(out, 6.5, tip[1], tip[2]-1.4, 7.4, tip[4], tip[2]+.2, "b", "horn")
    if fam == "L" and mand:
        left = [b for b in mand if (b[0]+b[3])/2 < 8]
        if male:
            for spec in flags.get("mt", "").split(","):
                if not spec: continue
                at, size = (float(v) for v in spec.split("*"))
                b = max(span(left, at), key=lambda b: b[3])
                _pair(out, b[3], b[1]+.1, at, min(7.9, b[3]+size), b[4]-.1, at+.55, "b", "mand")
            if "fk" in flags:
                tip = min(left, key=lambda b: b[2])
                _pair(out, tip[0]-.9, tip[1], tip[2]-.7, tip[0]+.2, tip[4], tip[2]+.4, "b", "mand")
        else:
            _pair(out, left[0][3], left[0][1], 1.6, left[0][3]+.4, left[0][4], 2.1, "b", "mand")

    weak = 1 if male else .55  # con cái u, gai nhỏ hơn
    if "sp" in flags:
        for k in range(int(flags["sp"])):
            zz = thorax[2] + .6 + k*1.4
            _pair(out, thorax[0]-1.1*weak, 3, zz, thorax[0], 3.7, zz+.8, "b", "body")
    for k in range(int(flags.get("tb") or 0)):
        xs = {0: 7.5, 1: 6, 2: 9}[k] if int(flags["tb"]) != 2 else (6.2, 8.8)[k]
        out.append(_box(xs, thorax[4], thorax[2]+1.2, xs+1, thorax[4]+.8*weak, thorax[2]+2.2, "b", "body"))
    if "edge" in flags:
        _pair(out, ax0-.4, 1.5, 8, ax0, 2.4, tail-.2, t, "ely")
    if "ridge" in flags:
        _pair(out, 7.6, top, 8, 8, top+.4, tail-.4, "b", "ely")
    if "groove" in flags:
        for off in (1.3, 2.4):
            _pair(out, 8-off-.2, top, 8.4, 8-off+.1, top+.18, tail-1, "b", "ely")
    if "tail" in flags:
        _pair(out, 6.8, 1.5, tail, 8, 2.8, tail+1.1, "a", "ely")
    if "sh" in flags:
        _pair(out, ax0+.3, top, 8.2, ax0+1.7, top+.5, 9.6, "a", "ely")
    if "fur" in flags:
        for k, (dx, dz) in enumerate(((1.0, .5), (2.4, 1.6), (.8, 2.5), (2.9, .4))):
            _pair(out, thorax[0]+dx, thorax[4], thorax[2]+dz, thorax[0]+dx+.3, thorax[4]+.45, thorax[2]+dz+.3, t, "body")
        for dz in (1.2, 3.0):
            _pair(out, ax0+1, top, 8+dz, ax0+1.3, top+.3, 8+dz+.3, t, "ely")
    if "knob" in flags:
        out.append(_box(7.2, head[4], head[2]+.4, 8.8, head[4]+.8*weak, head[2]+1.4, "b", "body"))
    if "crest" in flags:
        _pair(out, head[0]-.5, head[4]-.2, head[2]+.6, head[0]+.5, head[4]+.9*weak, head[5]-.2, "b", "body")
    if "tuft" in flags:
        for zz in (5.6, 8.6):
            _pair(out, 3.2, 1.9, zz, 3.7, 2.4, zz+.5, t, "body")
    if "sc" in flags:
        s = float(flags["sc"])
        _pair(out, 6.9, top, 8, 8, top+.25, 8.9, t, "body")
        _pair(out, 7.5, top, 8.9, 8, top+.25, 8.9+s, t, "body")
    return base + out
