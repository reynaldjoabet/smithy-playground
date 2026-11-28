#!/usr/bin/env python3
"""Checks the diagrams in Markdown files: every box's borders on matching columns, arrows and joins landing on
something, characters the preview font has glyphs for, and a width that fits the preview.

Checks every fenced code block that draws a box, in either style:
  - box drawing: ┌─┐ │ └─┘, joins ┬ ┴, arrows ▼ ▲;
  - ASCII: +--+ corners, | sides, v ^ arrows.

For a box, every row between its top and bottom corners must have its side borders on the corners'
columns, and the bottom border must be unbroken (joins allowed). A ▼ or v must have a line, a join or
text above it and land on something below; a ▲ or ^ must have a line or a join below it. A ┴ must sit
under a line, and a ┬ above one.

Glyphs are checked in every code block, diagram or not, against Menlo (macOS) when fontTools is installed: a character the font lacks is drawn
by a fallback font, often wider, which pushes the rest of the row out of line. Run with /usr/bin/python3
on macOS, which has fontTools; without it, the glyph check is skipped.

Usage:
  scripts/check-diagrams.py                      # every .md file under docs/
  scripts/check-diagrams.py docs/aws-networking  # a directory or files
  scripts/check-diagrams.py --width 100          # the widest a diagram line may be (default 100)
Exits 1 if any diagram has a problem.
"""
import argparse, re, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
FENCE = re.compile(r"^```[^\n]*\n(.*?)^```", re.S | re.M)
MENLO = "/System/Library/Fonts/Menlo.ttc"


def glyphs():
    try:
        from fontTools.ttLib import TTCollection
        return TTCollection(MENLO)[0].getBestCmap()
    except Exception:
        return None


def is_diagram(block):
    return "┌" in block or re.search(r"^\s*\+-{2,}", block, re.M) is not None


def check_block(lines, cmap, width):
    problems = []
    w = max((len(l) for l in lines), default=0)
    grid = [l.ljust(w) for l in lines]
    at = lambda r, c: grid[r][c] if 0 <= r < len(grid) and 0 <= c < w else " "

    for style in ("box", "ascii"):
        tl, tr, bl, br, side = ("┌", "┐", "└", "┘", "│") if style == "box" else ("+", "+", "+", "+", "|")
        horiz, joins = ("─", "┬┴┼") if style == "box" else ("-", "+")
        for r, row in enumerate(grid):
            for c, ch in enumerate(row):
                if ch != tl or at(r + 1, c) != side: continue          # a corner of a join line, not a box
                if style == "ascii" and at(r, c + 1) != "-": continue
                e = next((x for x in range(c + 1, w) if at(r, x) == tr and at(r + 1, x) == side), None)
                if e is None:
                    problems.append((r, f"box at column {c} has no top-right corner")); continue
                rr = r + 1
                while rr < len(grid) and at(rr, c) != bl:
                    if at(rr, c) != side or at(rr, e) != side:
                        problems.append((rr, f"box from column {c} to {e}: side border off (found {at(rr, c)!r} and {at(rr, e)!r})"))
                        break
                    rr += 1
                else:
                    if rr >= len(grid): problems.append((r, f"box at column {c} never closes")); continue
                if at(rr, c) == bl and (at(rr, e) != br or any(at(rr, x) not in horiz + joins for x in range(c + 1, e))):
                    problems.append((rr, f"box from column {c} to {e}: bottom border off"))

    for r, row in enumerate(grid):
        for c, ch in enumerate(row):
            above, below = at(r - 1, c), at(r + 1, c)
            if ch in "▼" and (above == " " or below == " "):
                problems.append((r, f"▼ at column {c} doesn't connect ({above!r} above, {below!r} below)"))
            if ch in "▲" and (below not in "│┴┬" or above == " "):
                problems.append((r, f"▲ at column {c} doesn't connect ({above!r} above, {below!r} below)"))
            if ch == "┴" and above not in "│┼▲▼": problems.append((r, f"┴ at column {c} isn't under a line"))
            if ch == "┬" and below not in "│┼▼▲": problems.append((r, f"┬ at column {c} isn't over a line"))
            if ch == "┼" and (above not in "│┬┼▲▼" or below not in "│┴┼▼▲"): problems.append((r, f"┼ at column {c} isn't on a line"))
    missing = sorted({ch for l in lines for ch in l if cmap is not None and ord(ch) > 127 and ord(ch) not in cmap})
    if missing: problems.append((0, f"characters Menlo has no glyph for: {' '.join(missing)}"))
    for r, l in enumerate(lines):
        if len(l) > width: problems.append((r, f"line is {len(l)} columns wide (limit {width})"))
    return problems


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("paths", nargs="*", default=[str(ROOT / "docs")])
    ap.add_argument("--width", type=int, default=100)
    a = ap.parse_args()
    cmap = glyphs()
    if cmap is None: print("fontTools or Menlo not found: skipping the glyph check", file=sys.stderr)
    files = sorted({f for p in map(Path, a.paths) for f in ([p] if p.is_file() else p.rglob("*.md"))})
    bad = diagrams = 0
    for f in files:
        text = f.read_text()
        for m in FENCE.finditer(text):
            block = m.group(1)
            if not is_diagram(block):
                # Not a diagram, but the glyph rule applies to every code block: a fallback glyph is wider.
                missing = sorted({ch for ch in block if cmap is not None and ord(ch) > 127 and ord(ch) not in cmap})
                if missing:
                    bad += 1
                    print(f"{f.relative_to(ROOT) if f.is_relative_to(ROOT) else f}:{text.count(chr(10), 0, m.start(1)) + 1}: "
                          f"code block uses characters Menlo has no glyph for: {' '.join(missing)}")
                continue
            diagrams += 1
            first_line = text.count("\n", 0, m.start(1)) + 1
            for r, msg in check_block(block.rstrip("\n").split("\n"), cmap, a.width):
                bad += 1
                print(f"{f.relative_to(ROOT) if f.is_relative_to(ROOT) else f}:{first_line + r}: {msg}")
    print(f"{diagrams} diagrams in {len(files)} files: " + ("all OK" if not bad else f"{bad} problems"))
    sys.exit(1 if bad else 0)


if __name__ == "__main__":
    main()
