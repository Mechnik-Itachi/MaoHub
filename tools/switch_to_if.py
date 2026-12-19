#!/usr/bin/env python3
"""switch(R.x.y) -> if/else (AGP 9: R-поля не константы). Запуск из корня репо."""
import re, sys, pathlib

ROOT = pathlib.Path(sys.argv[1] if len(sys.argv) > 1 else "app/src")
RLBL = re.compile(r"\bR\.[a-z]+\.\w+")
LABEL = re.compile(r"\bcase\s+([^:;{}]+?)\s*:(?!:)|\bdefault\s*:")
SIMPLE = re.compile(r"^[\w.]+(\(\))?$")
report = []

def mask(s):
    out, i, n = [], 0, len(s)
    while i < n:
        c = s[i]
        if s.startswith("//", i):
            j = s.find("\n", i); j = n if j < 0 else j
            out.append(" " * (j - i)); i = j
        elif s.startswith("/*", i):
            j = s.find("*/", i + 2); j = n if j < 0 else j + 2
            out.append("".join(ch if ch == "\n" else " " for ch in s[i:j])); i = j
        elif c in "\"'":
            j = i + 1
            while j < n and s[j] != c:
                j += 2 if s[j] == "\\" else 1
            j = min(j + 1, n)
            out.append(c + " " * (j - i - 2) + c if j - i >= 2 else c); i = j
        else:
            out.append(c); i += 1
    return "".join(out)

def match(m, i):
    o = m[i]; cl = ")" if o == "(" else "}"; d = 0
    for j in range(i, len(m)):
        if m[j] == o: d += 1
        elif m[j] == cl:
            d -= 1
            if d == 0: return j
    return -1

def convert(src, pos, tmp):
    m = mask(src)
    p = m.index("(", pos); pe = match(m, p)
    b = m.index("{", pe); be = match(m, b)
    expr = src[p + 1:pe].strip()
    bm, bs = m[b + 1:be], src[b + 1:be]
    depth, lv = [], 0
    for ch in bm:
        if ch in "({": lv += 1
        depth.append(lv)
        if ch in ")}": lv -= 1
    labs = [x for x in LABEL.finditer(bm) if depth[x.start()] == 0]
    if not labs or not any(RLBL.search(x.group(1) or "") for x in labs):
        return None
    groups, cur = [], []
    for k, x in enumerate(labs):
        end = labs[k + 1].start() if k + 1 < len(labs) else len(bm)
        cur.append(x.group(1) if x.group(1) else None)
        mb, sb = bm[x.end():end], bs[x.end():end]
        if mb.strip() == "" and k + 1 < len(labs):
            continue
        groups.append((cur, mb, sb)); cur = []
    var = expr if SIMPLE.match(expr) else tmp
    res, dflt = [], None
    TERM = re.compile(r"(\bbreak|\breturn\b[^;]*|\bcontinue|\bthrow\b[^;]*)\s*;$")
    for gi, (ls, mb, sb) in enumerate(groups):
        last = gi == len(groups) - 1
        if not last and not TERM.search(mb.rstrip()) and not mb.rstrip().endswith("}"):
            return ("fallthrough", expr)
        for _ in range(2):
            t = mb.rstrip()
            mt = re.search(r"\bbreak\s*;$", t)
            if mt:
                sb = sb[:mt.start()]; mb = t[:mt.start()]
            t = mb.rstrip(); i0 = mb.find("{")
            if i0 >= 0 and mb[:i0].strip() == "" and match(mb, i0) == len(t) - 1:
                sb = sb[i0 + 1:len(t) - 1]; mb = mb[i0 + 1:len(t) - 1]
        if re.search(r"\bbreak\b", mb):
            return ("break внутри case", expr)
        lines = sb.strip("\n").split("\n")
        body = "\n".join(l[4:] if l.startswith("    ") else l for l in lines).rstrip()
        if None in ls: dflt = body
        else: res.append((" || ".join(f"{var} == {l}" for l in ls), body))
    ls_ = src.rfind("\n", 0, pos) + 1
    ind = re.match(r"[ \t]*", src[ls_:pos]).group(0)
    out = ""
    if var == tmp: out += f"final int {tmp} = {expr};\n{ind}"
    for k, (c, body) in enumerate(res):
        out += ("if" if k == 0 else " else if") + f" ({c}) {{\n{body}\n{ind}}}"
    if dflt:
        out += (" else {\n" + dflt + f"\n{ind}}}") if res else "{\n" + dflt + f"\n{ind}}}"
    return (out if res or dflt else ";"), be + 1

for f in sorted(ROOT.rglob("*.java")):
    src = f.read_text(encoding="utf-8"); orig = src; n = 0
    for pos in sorted((x.start() for x in re.finditer(r"\bswitch\s*\(", mask(src))), reverse=True):
        r = convert(src, pos, f"sw{n}_{pos}")
        if r is None: continue
        if isinstance(r[1], int):
            src = src[:pos] + r[0] + src[r[1]:]; n += 1
        else:
            report.append(f"SKIP {f}: {r[0]} в switch({r[1]})")
    if src != orig:
        f.write_text(src, encoding="utf-8"); print(f"{f}: {n}")
for l in report: print(l)