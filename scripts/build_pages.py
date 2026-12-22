#!/usr/bin/env python3
"""Build the colouring-page library from art/pages/manifest.csv.

Every row in the manifest points at a CC0 Openclipart SVG. The script:

  1. downloads the SVG into art/pages/svg/<id>.svg (cached, git-ignored),
  2. rasterises it with rsvg-convert into 720x960 line art on a white page
     with a 28 px margin,
  3. validates the result (>= 60% white pixels, >= 0.5% ink pixels),
  4. writes app/src/main/assets/pages/<folder>/<id>.png and a base64 text
     copy in art/pages/png_b64/<folder>/<id>.png.b64 (the copy that is tracked
     in git; Gradle decodes it into assets at build time),
  5. writes app/src/main/assets/pages/index.csv, art/pages/LICENSES.md and
     art/pages/contact_sheet.png (both PNG outputs are git-ignored).

Usage:
  python3 scripts/build_pages.py            # fetch missing SVGs, render all pages
  python3 scripts/build_pages.py --check    # verify outputs, exit 0 only if valid
"""

from __future__ import annotations

import argparse
import base64
import csv
import io
import subprocess
import sys
import tempfile
import urllib.request
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent.parent
MANIFEST = ROOT / "art/pages/manifest.csv"
SVG_DIR = ROOT / "art/pages/svg"
B64_DIR = ROOT / "art/pages/png_b64"
ASSETS_DIR = ROOT / "app/src/main/assets/pages"
INDEX_CSV = ASSETS_DIR / "index.csv"
LICENSES = ROOT / "art/pages/LICENSES.md"
CONTACT = ROOT / "art/pages/contact_sheet.png"

PAGE_W, PAGE_H, MARGIN = 720, 960, 28
MIN_WHITE = 0.60
MIN_INK = 0.005
EXPECTED = {"animals": 16, "dinosaurs": 12, "shapes": 20}
COLUMNS = ["id", "folder", "title_ar", "source_url", "license", "author"]
USER_AGENT = "khaled-MK-coloring-pages/1.0 (offline kids colouring app; CC0 sources)"


def read_manifest() -> list[dict[str, str]]:
    with MANIFEST.open(newline="", encoding="utf-8") as fh:
        reader = csv.DictReader(fh)
        if reader.fieldnames != COLUMNS:
            raise SystemExit(f"manifest columns {reader.fieldnames} != {COLUMNS}")
        return [row for row in reader if any(v.strip() for v in row.values())]


def fetch_svg(row: dict[str, str]) -> Path:
    SVG_DIR.mkdir(parents=True, exist_ok=True)
    dest = SVG_DIR / f"{row['id']}.svg"
    if dest.exists() and dest.stat().st_size > 200:
        return dest
    req = urllib.request.Request(row["source_url"], headers={"User-Agent": USER_AGENT})
    with urllib.request.urlopen(req, timeout=60) as resp:
        data = resp.read()
    if b"<svg" not in data[:4000] and b"<svg" not in data:
        raise SystemExit(f"{row['id']}: {row['source_url']} did not return an SVG")
    dest.write_bytes(data)
    return dest


def render_page(svg_path: Path, out_path: Path) -> None:
    out_path.parent.mkdir(parents=True, exist_ok=True)
    inner = (PAGE_W - 2 * MARGIN, PAGE_H - 2 * MARGIN)
    with tempfile.TemporaryDirectory(prefix="page-") as tmp:
        raw = Path(tmp) / "raw.png"
        cmd = [
            "rsvg-convert",
            "-w", str(inner[0]),
            "-h", str(inner[1]),
            "-a",
            "-b", "white",
            "-o", str(raw),
            str(svg_path),
        ]
        result = subprocess.run(cmd, capture_output=True, text=True)
        if result.returncode != 0 or not raw.exists():
            raise SystemExit(f"rsvg-convert failed for {svg_path.name}: {result.stderr.strip()}")
        with Image.open(raw) as im:
            canvas = Image.new("RGB", (PAGE_W, PAGE_H), (255, 255, 255))
            art = im.convert("RGB")
            if art.width > inner[0] or art.height > inner[1]:
                art.thumbnail(inner, Image.LANCZOS)
            x = (PAGE_W - art.width) // 2
            y = (PAGE_H - art.height) // 2
            canvas.paste(art, (x, y))
            # Line art is monochrome: an 8-bit grayscale PNG is much smaller in the APK.
            gray = canvas.convert("L")
            gray.save(out_path, "PNG", optimize=True)


def page_stats(data: bytes) -> tuple[int, int, float, float]:
    with Image.open(io.BytesIO(data)) as im:
        gray = im.convert("L")
        w, h = gray.size
        hist = gray.histogram()
    total = w * h
    white = sum(hist[200:]) / total
    ink = sum(hist[:128]) / total
    return w, h, white, ink


def b64_path(row: dict[str, str]) -> Path:
    return B64_DIR / row["folder"] / f"{row['id']}.png.b64"


def write_b64(row: dict[str, str], png_path: Path) -> None:
    dest = b64_path(row)
    dest.parent.mkdir(parents=True, exist_ok=True)
    dest.write_bytes(base64.encodebytes(png_path.read_bytes()))


def read_b64(row: dict[str, str]) -> bytes | None:
    path = b64_path(row)
    if not path.exists():
        return None
    try:
        return base64.b64decode(path.read_bytes())
    except Exception:
        return b""


def validate_row(row: dict[str, str], path: Path) -> list[str]:
    errors: list[str] = []
    if row["license"] != "CC0-1.0":
        errors.append(f"{row['id']}: license {row['license']!r} is not CC0-1.0")
    if not row["author"].strip():
        errors.append(f"{row['id']}: missing author")
    if row["source_url"] != f"https://openclipart.org/download/{row['id']}/":
        errors.append(f"{row['id']}: unexpected source_url {row['source_url']}")
    data = read_b64(row)
    if data is None:
        errors.append(f"{row['id']}: missing {b64_path(row).relative_to(ROOT)}")
        return errors
    if not data.startswith(b"\x89PNG\r\n\x1a\n"):
        errors.append(f"{row['id']}: base64 copy is not a valid PNG")
        return errors
    if not path.exists():
        # Fresh clones only carry the base64 text: restore the asset from it.
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(data)
    elif path.read_bytes() != data:
        errors.append(f"{row['id']}: {path.relative_to(ROOT)} differs from the tracked base64 copy")
    w, h, white, ink = page_stats(data)
    if (w, h) != (PAGE_W, PAGE_H):
        errors.append(f"{row['id']}: size {w}x{h}, expected {PAGE_W}x{PAGE_H}")
    if white < MIN_WHITE:
        errors.append(f"{row['id']}: only {white:.1%} white (need >= {MIN_WHITE:.0%})")
    if ink < MIN_INK:
        errors.append(f"{row['id']}: only {ink:.2%} ink (looks blank)")
    return errors


def write_index(rows: list[dict[str, str]]) -> None:
    INDEX_CSV.parent.mkdir(parents=True, exist_ok=True)
    with INDEX_CSV.open("w", newline="", encoding="utf-8") as fh:
        writer = csv.writer(fh)
        writer.writerow(["folder", "id", "title_ar"])
        for row in rows:
            writer.writerow([row["folder"], row["id"], row["title_ar"]])


def write_licenses(rows: list[dict[str, str]]) -> None:
    lines = [
        "# Page library licences",
        "",
        "All pages in `app/src/main/assets/pages/` come from Openclipart.",
        "Openclipart releases its content under **CC0 1.0 Universal** (public domain dedication):",
        "https://creativecommons.org/publicdomain/zero/1.0/",
        "",
        "Each file was rasterised from the SVG at `source_url` with `rsvg-convert` and centred",
        "on a 720x960 white page. The 24 pages drawn in code in `StarterPages.kt` are original",
        "work for this app and are not listed here.",
        "",
        f"Pages: {len(rows)} (animals: {sum(1 for r in rows if r['folder'] == 'animals')}, "
        f"dinosaurs: {sum(1 for r in rows if r['folder'] == 'dinosaurs')}, "
        f"shapes: {sum(1 for r in rows if r['folder'] == 'shapes')})",
        "",
        "| # | id | folder | title | author | source | licence |",
        "|---|----|--------|-------|--------|--------|---------|",
    ]
    for i, row in enumerate(rows, 1):
        lines.append(
            f"| {i} | {row['id']} | {row['folder']} | {row['title_ar']} | "
            f"{row['author']} | {row['source_url']} | CC0-1.0 |"
        )
    lines.append("")
    LICENSES.write_text("\n".join(lines), encoding="utf-8")


def write_contact_sheet(rows: list[dict[str, str]]) -> None:
    cols = 8
    thumb_w, thumb_h = 180, 240
    label_h = 24
    cell_w, cell_h = thumb_w + 12, thumb_h + label_h + 12
    grid_rows = (len(rows) + cols - 1) // cols
    sheet = Image.new("RGB", (cols * cell_w, grid_rows * cell_h), (245, 245, 245))
    draw = ImageDraw.Draw(sheet)
    try:
        font = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 15)
    except OSError:
        font = ImageFont.load_default()
    for i, row in enumerate(rows):
        x = (i % cols) * cell_w
        y = (i // cols) * cell_h
        path = ASSETS_DIR / row["folder"] / f"{row['id']}.png"
        if path.exists():
            with Image.open(path) as im:
                thumb = im.convert("RGB")
                thumb.thumbnail((thumb_w, thumb_h))
                sheet.paste(thumb, (x + 6 + (thumb_w - thumb.width) // 2, y + 6 + (thumb_h - thumb.height) // 2))
        draw.rectangle([x + 6, y + 6, x + 6 + thumb_w, y + 6 + thumb_h], outline=(200, 200, 200))
        draw.text((x + 8, y + thumb_h + 8), f"{row['id']} {row['folder'][:3]}", fill=(20, 20, 20), font=font)
    CONTACT.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(CONTACT, "PNG", optimize=True)


def check(rows: list[dict[str, str]]) -> int:
    errors: list[str] = []
    if len(rows) != sum(EXPECTED.values()):
        errors.append(f"manifest has {len(rows)} rows, expected {sum(EXPECTED.values())}")
    counts: dict[str, int] = {}
    for row in rows:
        counts[row["folder"]] = counts.get(row["folder"], 0) + 1
    for folder, n in EXPECTED.items():
        if counts.get(folder, 0) != n:
            errors.append(f"folder {folder}: {counts.get(folder, 0)} rows, expected {n}")
    ids = [row["id"] for row in rows]
    if len(set(ids)) != len(ids):
        errors.append("duplicate ids in manifest")
    for row in rows:
        if row["folder"] not in EXPECTED:
            errors.append(f"{row['id']}: unknown folder {row['folder']!r}")
            continue
        errors.extend(validate_row(row, ASSETS_DIR / row["folder"] / f"{row['id']}.png"))
    expected_files = {f"{row['folder']}/{row['id']}.png" for row in rows}
    if ASSETS_DIR.exists():
        actual_files = {
            str(p.relative_to(ASSETS_DIR)).replace("\\", "/")
            for p in ASSETS_DIR.rglob("*.png")
        }
        for orphan in sorted(actual_files - expected_files):
            errors.append(f"orphan asset {orphan}")
        for missing in sorted(expected_files - actual_files):
            errors.append(f"missing asset {missing}")
    else:
        errors.append("assets/pages directory is missing")
    expected_b64 = {f"{row['folder']}/{row['id']}.png.b64" for row in rows}
    actual_b64 = (
        {str(p.relative_to(B64_DIR)).replace("\\", "/") for p in B64_DIR.rglob("*.b64")}
        if B64_DIR.exists()
        else set()
    )
    for orphan in sorted(actual_b64 - expected_b64):
        errors.append(f"orphan base64 {orphan}")
    if not INDEX_CSV.exists():
        errors.append("assets/pages/index.csv is missing")
    if not LICENSES.exists():
        errors.append("art/pages/LICENSES.md is missing")
    else:
        text = LICENSES.read_text(encoding="utf-8")
        missing = [row["id"] for row in rows if row["id"] not in text]
        if missing:
            errors.append(f"LICENSES.md misses ids {missing[:5]}")
    if not CONTACT.exists():
        errors.append("art/pages/contact_sheet.png is missing")
    if errors:
        print(f"FAIL: {len(errors)} problem(s)")
        for e in errors:
            print(" -", e)
        return 1
    total = sum(counts.values())
    print(
        f"OK: {total} pages (animals={counts['animals']}, dinosaurs={counts['dinosaurs']}, "
        f"shapes={counts['shapes']}); assets, base64 copies, index, licences and contact sheet valid"
    )
    return 0


def build(rows: list[dict[str, str]]) -> int:
    failures: list[str] = []
    for row in rows:
        dest = ASSETS_DIR / row["folder"] / f"{row['id']}.png"
        try:
            svg = fetch_svg(row)
            render_page(svg, dest)
            write_b64(row, dest)
        except SystemExit as exc:
            failures.append(str(exc))
            continue
        errors = validate_row(row, dest)
        if errors:
            failures.extend(errors)
            print(f"INVALID {row['id']} ({row['title_ar']}): {'; '.join(errors)}")
        else:
            w, h, white, ink = page_stats(dest.read_bytes())
            print(f"ok {row['id']:>7} {row['folder']:<9} white={white:.0%} ink={ink:.1%} {row['title_ar']}")
    write_index(rows)
    write_licenses(rows)
    write_contact_sheet(rows)
    if failures:
        print(f"\n{len(failures)} failure(s); fix the manifest and rerun.")
        return 1
    return check(rows)


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="verify the built pages without rebuilding")
    args = parser.parse_args()
    rows = read_manifest()
    if args.check:
        return check(rows)
    return build(rows)


if __name__ == "__main__":
    sys.exit(main())
