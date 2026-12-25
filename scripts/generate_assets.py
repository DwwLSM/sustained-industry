#!/usr/bin/env python3
"""
Procedural 16x16 pixel-art texture, BlockState, Model, and LootTable generator
for Sustained Industry (`sustained_industry`, Minecraft 1.21.1 NeoForge).

Industrial Palette:
  - Deep Charcoal Steel: #2C3036 .. #434952
  - Oxidized Brass:      #B8934A .. #D9B66B
  - Dark Copper / Amber: #A6623B .. #E08A3C
  - Chemical Teal:       #3FA99C .. #65D4C6
  - Warning Warm Orange: #D96B27 .. #FF9A42
"""

from __future__ import annotations

import json
import os
import random
from pathlib import Path
from PIL import Image

MOD_ID = "sustained_industry"
ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "src" / "main" / "resources"
ASSETS = RES / "assets" / MOD_ID
DATA = RES / "data" / MOD_ID

# Palette tuples (R, G, B, A)
STEEL_DEEP = (40, 44, 50, 255)
STEEL_DARK = (44, 48, 54, 255)
STEEL_MID = (56, 61, 69, 255)
STEEL_LIGHT = (67, 73, 82, 255)
STEEL_HI = (86, 93, 104, 255)

BRASS_DARK = (132, 101, 46, 255)
BRASS_MID = (184, 147, 74, 255)
BRASS_LIGHT = (217, 182, 107, 255)
BRASS_HI = (238, 209, 142, 255)

COPPER_DARK = (122, 68, 39, 255)
COPPER_MID = (166, 98, 59, 255)
COPPER_GLOW = (232, 140, 56, 255)
COPPER_BRIGHT = (255, 190, 92, 255)

TEAL_DARK = (38, 106, 98, 255)
TEAL_MID = (63, 169, 156, 255)
TEAL_GLOW = (102, 220, 205, 255)

ORANGE_DARK = (156, 72, 24, 255)
ORANGE_MID = (217, 107, 39, 255)
ORANGE_GLOW = (255, 162, 66, 255)

GREEN_ACID_DARK = (62, 118, 54, 255)
GREEN_ACID_MID = (111, 184, 106, 255)
GREEN_ACID_GLOW = (165, 232, 134, 255)

SLATE_OFF = (98, 106, 118, 255)
GLASS_BG = (34, 48, 56, 210)
GLASS_SHINE = (176, 218, 224, 230)
TRANSPARENT = (0, 0, 0, 0)


def clamp(v: int) -> int:
    return max(0, min(255, v))


def jitter(color: tuple[int, int, int, int], rng: random.Random, amount: int = 6) -> tuple[int, int, int, int]:
    r, g, b, a = color
    if a == 0:
        return color
    d = rng.randint(-amount, amount)
    return (clamp(r + d), clamp(g + d), clamp(b + d), a)


def new_img(w: int = 16, h: int = 16) -> Image.Image:
    return Image.new("RGBA", (w, h), TRANSPARENT)


def save_png(img: Image.Image, path: Path) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path, format="PNG")


def write_json(path: Path, obj: dict) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def draw_steel_plate(img: Image.Image, seed: int, base=STEEL_MID, border=STEEL_DEEP,
                     bevel_hi=STEEL_LIGHT, bevel_lo=STEEL_DARK, rivets: bool = True,
                     seam_h: int | None = None, seam_v: int | None = None) -> None:
    rng = random.Random(seed)
    px = img.load()
    w, h = img.size
    for y in range(h):
        for x in range(w):
            if x == 0 or y == 0 or x == w - 1 or y == h - 1:
                px[x, y] = jitter(border, rng, 3)
            elif x == 1 or y == 1:
                px[x, y] = jitter(bevel_hi, rng, 4)
            elif x == w - 2 or y == h - 2:
                px[x, y] = jitter(bevel_lo, rng, 4)
            else:
                px[x, y] = jitter(base, rng, 6)
    if seam_h is not None and 0 < seam_h < h - 1:
        for x in range(1, w - 1):
            px[x, seam_h] = jitter(border, rng, 3)
            if seam_h + 1 < h - 1:
                px[x, seam_h + 1] = jitter(bevel_hi, rng, 3)
    if seam_v is not None and 0 < seam_v < w - 1:
        for y in range(1, h - 1):
            px[seam_v, y] = jitter(border, rng, 3)
            if seam_v + 1 < w - 1:
                px[seam_v + 1, y] = jitter(bevel_hi, rng, 3)
    if rivets:
        for rx, ry in [(2, 2), (w - 3, 2), (2, h - 3), (w - 3, h - 3)]:
            px[rx, ry] = STEEL_HI
            if rx + 1 < w - 1 and ry + 1 < h - 1:
                px[rx + 1, ry + 1] = STEEL_DEEP


def draw_brass_bands(img: Image.Image, seed: int, rows: list[int], accent_hi=BRASS_LIGHT, accent_mid=BRASS_MID, accent_dark=BRASS_DARK) -> None:
    rng = random.Random(seed)
    px = img.load()
    w, _ = img.size
    for y in rows:
        for x in range(1, w - 1):
            if x in (2, 7, 8, w - 3):
                px[x, y] = jitter(accent_hi, rng, 4)
            elif x in (1, w - 2):
                px[x, y] = jitter(accent_dark, rng, 3)
            else:
                px[x, y] = jitter(accent_mid, rng, 5)


def draw_create_vault_base(seed: int, brass_frame: bool = False) -> Image.Image:
    """Create Item Vault inspired dark riveted wrought-iron panel with top & bottom brass bands."""
    img = new_img()
    draw_steel_plate(img, seed, base=STEEL_DARK, border=(30, 33, 38, 255),
                     bevel_hi=STEEL_MID, bevel_lo=(36, 40, 46, 255), rivets=False)
    rng = random.Random(seed + 17)
    px = img.load()
    # Recessed inner iron corrugation lines (Create vault aesthetic)
    for y in range(4, 12):
        for x in range(2, 14):
            tone = STEEL_MID if (x % 3 == 0) else STEEL_DARK
            px[x, y] = jitter(tone, rng, 5)
    # Top and bottom brass hoop bands
    draw_brass_bands(img, seed + 31, [2, 13], BRASS_LIGHT, BRASS_MID, BRASS_DARK)
    # Dark shadow beneath top band & above bottom band
    for x in range(1, 15):
        px[x, 3] = (28, 31, 36, 255)
        px[x, 12] = (28, 31, 36, 255)
    # Corner brass/steel rivets
    for rx, ry in [(2, 2), (13, 2), (2, 13), (13, 13)]:
        px[rx, ry] = BRASS_HI
    if brass_frame:
        # Fine brushed brass vertical trim for Heap Vault family distinction
        for y in range(3, 13):
            px[1, y] = jitter(BRASS_DARK, rng, 4)
            px[14, y] = jitter(BRASS_DARK, rng, 4)
            if y in (5, 10):
                px[1, y] = BRASS_MID
                px[14, y] = BRASS_MID
    return img


def gen_stack_vault_textures() -> None:
    tex_dir = ASSETS / "textures" / "block"
    # Top / bottom texture: dark Create-style vault cap with subtle stacked-layer emblem
    top = new_img()
    draw_steel_plate(top, 101, base=STEEL_DARK, border=(28, 31, 36, 255), bevel_hi=STEEL_MID, rivets=True)
    px = top.load()
    # Brass corner frame accents
    for i in range(3, 13):
        px[i, 2] = BRASS_DARK
        px[i, 13] = BRASS_DARK
        px[2, i] = BRASS_DARK
        px[13, i] = BRASS_DARK
    # Stacked layer LIFO icon (3 horizontal amber-copper bars)
    for y_bar in (5, 7, 9):
        for x in range(5, 11):
            px[x, y_bar] = COPPER_GLOW if y_bar == 5 else COPPER_MID
    save_png(top, tex_dir / "stack_vault_top.png")

    # Side textures for fill_level 0..4: amber-copper vertical stack gauge in center-right slot
    for level in range(5):
        side = draw_create_vault_base(110 + level, brass_frame=False)
        px = side.load()
        # Recessed vertical gauge housing at x = 6..9, y = 4..11
        for y in range(4, 12):
            for x in range(6, 10):
                px[x, y] = (24, 27, 32, 255)
        # Copper side rails
        for y in range(4, 12):
            px[5, y] = COPPER_DARK
            px[10, y] = COPPER_DARK
        # 4 rungs from bottom (y=10..11, 8..9, 6..7, 4..5)
        rungs = [(10, 11), (8, 9), (6, 7), (4, 5)]
        for idx, (y1, y2) in enumerate(rungs):
            lit = idx < level
            for x in (7, 8):
                if lit:
                    px[x, y1] = COPPER_BRIGHT if idx == level - 1 else COPPER_GLOW
                    px[x, y2] = COPPER_MID
                else:
                    px[x, y1] = (46, 38, 34, 255)
                    px[x, y2] = (36, 30, 28, 255)
        save_png(side, tex_dir / f"stack_vault_side_{level}.png")


def gen_heap_vault_textures() -> None:
    tex_dir = ASSETS / "textures" / "block"
    # Top texture: Create vault cap with brushed brass diamond/heap crest
    top = new_img()
    draw_steel_plate(top, 201, base=STEEL_DARK, border=(28, 31, 36, 255), bevel_hi=STEEL_MID, rivets=True)
    px = top.load()
    for i in range(2, 14):
        px[i, 1] = BRASS_MID
        px[i, 14] = BRASS_MID
        px[1, i] = BRASS_MID
        px[14, i] = BRASS_MID
    # Small pyramid / heap glyph in brass
    for x in range(7, 9):
        px[x, 5] = BRASS_HI
    for x in range(6, 10):
        px[x, 7] = BRASS_LIGHT
    for x in range(5, 11):
        px[x, 9] = BRASS_MID
    save_png(top, tex_dir / "heap_vault_top.png")

    mode_colors = {
        "off": (SLATE_OFF, STEEL_LIGHT),
        "max": (ORANGE_GLOW, ORANGE_MID),
        "min": (TEAL_GLOW, TEAL_MID),
    }

    for mode, (hi_c, mid_c) in mode_colors.items():
        for level in range(5):
            side = draw_create_vault_base(220 + level * 7 + len(mode), brass_frame=True)
            px = side.load()
            # Mode indicator bar along upper-middle window (y=4..5, x=4..11)
            for x in range(3, 13):
                px[x, 4] = (24, 27, 32, 255)
                px[x, 5] = (24, 27, 32, 255)
            for x in range(4, 12):
                px[x, 4] = hi_c if x in (5, 6, 9, 10) else mid_c
                px[x, 5] = mid_c
            # Horizontal 4-segment fill gauge below (y=8..10, x=4..11)
            for x in range(3, 13):
                for y in range(8, 11):
                    px[x, y] = (24, 27, 32, 255)
            segs = [(4, 5), (6, 7), (8, 9), (10, 11)]
            for idx, (x1, x2) in enumerate(segs):
                lit = idx < level
                c1 = BRASS_HI if lit else (46, 48, 52, 255)
                c2 = BRASS_MID if lit else (36, 38, 42, 255)
                px[x1, 9] = c1
                px[x2, 9] = c2
            save_png(side, tex_dir / f"heap_vault_side_{mode}_{level}.png")


def gen_bulk_chute_textures() -> None:
    tex_dir = ASSETS / "textures" / "block"
    for bulk in (False, True):
        suffix = "bulk" if bulk else "std"
        accent_hi = COPPER_BRIGHT if bulk else BRASS_LIGHT
        accent_mid = ORANGE_MID if bulk else BRASS_MID
        accent_dark = ORANGE_DARK if bulk else BRASS_DARK

        # Side of chute: riveted black-gold sleeve with directional chevron pointing DOWN (toward -Y / output)
        side = new_img()
        draw_steel_plate(side, 300 + (10 if bulk else 0), base=STEEL_DARK, border=(24, 27, 32, 255), rivets=True)
        draw_brass_bands(side, 305, [2, 13], accent_hi, accent_mid, accent_dark)
        px = side.load()
        # Directional arrow pointing down (y=5..10)
        for y in range(5, 9):
            px[7, y] = accent_hi
            px[8, y] = accent_mid
        for dx in range(-2, 3):
            px[7 + dx if dx <= 0 else 8 + dx - 1, 8] = accent_mid
        px[6, 9] = accent_mid
        px[7, 9] = accent_hi
        px[8, 9] = accent_hi
        px[9, 9] = accent_mid
        px[7, 10] = accent_hi
        px[8, 10] = accent_mid
        save_png(side, tex_dir / f"bulk_chute_side_{suffix}.png")

        # Open end / flange
        end = new_img()
        draw_steel_plate(end, 320 + (10 if bulk else 0), base=STEEL_DARK, border=(24, 27, 32, 255), rivets=True)
        px = end.load()
        for i in range(3, 13):
            px[i, 3] = accent_mid
            px[i, 12] = accent_mid
            px[3, i] = accent_mid
            px[12, i] = accent_mid
        for y in range(4, 12):
            for x in range(4, 12):
                px[x, y] = (18, 20, 24, 255)
        for y in range(5, 11):
            px[5, y] = (30, 34, 40, 255)
            px[10, y] = (30, 34, 40, 255)
        save_png(end, tex_dir / f"bulk_chute_end_{suffix}.png")


def gen_pallet_packer_textures() -> None:
    tex_dir = ASSETS / "textures" / "block"
    top = new_img()
    draw_steel_plate(top, 401, base=STEEL_MID, seam_h=7, seam_v=7, rivets=True)
    draw_brass_bands(top, 402, [2, 13])
    save_png(top, tex_dir / "pallet_packer_top.png")

    side = new_img()
    draw_steel_plate(side, 403, base=STEEL_MID, seam_h=8, rivets=True)
    draw_brass_bands(side, 404, [3, 12])
    save_png(side, tex_dir / "pallet_packer_side.png")

    for unpack in (False, True):
        for active in (False, True):
            m = "unpack" if unpack else "pack"
            a = "on" if active else "off"
            front = new_img()
            draw_steel_plate(front, 410 + (1 if unpack else 0) + (2 if active else 0), base=STEEL_DARK, rivets=True)
            px = front.load()
            # Press bay window
            for y in range(4, 13):
                for x in range(3, 13):
                    px[x, y] = (24, 27, 32, 255)
            # Brass frame
            for i in range(3, 13):
                px[i, 3] = BRASS_MID
                px[i, 13] = BRASS_MID
            # Crate / pallet silhouette inside bay
            crate_c = COPPER_GLOW if active else COPPER_MID
            for y in range(7, 11):
                for x in range(5, 11):
                    px[x, y] = crate_c if (x in (5, 10) or y in (7, 10)) else BRASS_DARK
            # Mode indicator arrow at top of bay (inward for pack = teal, outward for unpack = orange)
            led = (TEAL_GLOW if not unpack else ORANGE_GLOW) if active else (TEAL_DARK if not unpack else ORANGE_DARK)
            for x in (6, 7, 8, 9):
                px[x, 5] = led
            if unpack:
                px[4, 5] = led
                px[11, 5] = led
            else:
                px[7, 6] = led
                px[8, 6] = led
            save_png(front, tex_dir / f"pallet_packer_front_{m}_{a}.png")


def gen_universal_bus_texture() -> None:
    tex_dir = ASSETS / "textures" / "block"
    img = new_img()
    draw_steel_plate(img, 501, base=STEEL_DARK, rivets=True)
    px = img.load()
    # Central recessed manifold (4..11)
    for y in range(3, 13):
        for x in range(3, 13):
            px[x, y] = (26, 29, 34, 255)
    for i in range(3, 13):
        px[i, 3] = BRASS_MID
        px[i, 12] = BRASS_MID
        px[3, i] = BRASS_MID
        px[12, i] = BRASS_MID
    # Quad channels: Item (Copper TL), Fluid (Teal TR), Energy (Orange BL), Chemical (Acid Green BR)
    quads = [
        (5, 5, COPPER_GLOW, COPPER_MID),
        (9, 5, TEAL_GLOW, TEAL_MID),
        (5, 9, ORANGE_GLOW, ORANGE_MID),
        (9, 9, GREEN_ACID_GLOW, GREEN_ACID_MID),
    ]
    for qx, qy, hi, mid in quads:
        px[qx, qy] = hi
        px[qx + 1, qy] = mid
        px[qx, qy + 1] = mid
        px[qx + 1, qy + 1] = hi
    save_png(img, tex_dir / "universal_bus_hatch.png")


def gen_structural_textures() -> None:
    tex_dir = ASSETS / "textures" / "block"
    # 1. riveted_steel_casing
    casing = new_img()
    draw_steel_plate(casing, 601, base=STEEL_MID, seam_h=7, seam_v=8, rivets=True)
    px = casing.load()
    # Extra mid-edge rivets
    for rx, ry in [(7, 2), (8, 13), (2, 8), (13, 7)]:
        px[rx, ry] = STEEL_HI
    save_png(casing, tex_dir / "riveted_steel_casing.png")

    # 2. industrial_steel_frame (cutout truss)
    frame = new_img()
    rng = random.Random(602)
    px = frame.load()
    for y in range(16):
        for x in range(16):
            on_edge = x < 2 or x >= 14 or y < 2 or y >= 14
            on_diag = abs(x - y) <= 1 or abs((15 - x) - y) <= 1
            if on_edge:
                c = STEEL_DEEP if (x in (0, 15) or y in (0, 15)) else STEEL_LIGHT
                px[x, y] = jitter(c, rng, 4)
            elif on_diag:
                c = BRASS_DARK if (x == y or (15 - x) == y) else STEEL_MID
                px[x, y] = jitter(c, rng, 4)
    # Corner brass gusset rivets
    for rx, ry in [(1, 1), (14, 1), (1, 14), (14, 14)]:
        px[rx, ry] = BRASS_LIGHT
    save_png(frame, tex_dir / "industrial_steel_frame.png")

    # 3. industrial_sight_glass (fill_level 0..4)
    for level in range(5):
        glass = new_img()
        rng = random.Random(610 + level)
        px = glass.load()
        for y in range(16):
            for x in range(16):
                if x < 2 or x >= 14 or y < 2 or y >= 14:
                    c = STEEL_DEEP if (x in (0, 15) or y in (0, 15)) else STEEL_MID
                    px[x, y] = jitter(c, rng, 4)
                else:
                    px[x, y] = GLASS_BG
        # Corner brass bolts
        for rx, ry in [(1, 1), (14, 1), (1, 14), (14, 14)]:
            px[rx, ry] = BRASS_MID
        # Glass diagonal reflection
        for i in range(3, 6):
            px[i, 15 - i - 6] = GLASS_SHINE
        # Fill level bar inside sight glass (bottom up, 3px per level)
        fill_rows = level * 3
        for y in range(13, 13 - fill_rows, -1):
            for x in range(3, 13):
                c = TEAL_GLOW if y == 14 - fill_rows else TEAL_MID
                px[x, y] = jitter(c, rng, 6)
        # Side tick marks
        for ty in (4, 7, 10, 13):
            px[2, ty] = BRASS_LIGHT
            px[13, ty] = BRASS_LIGHT
        save_png(glass, tex_dir / f"industrial_sight_glass_{level}.png")


def gen_heavy_machine_textures() -> None:
    tex_dir = ASSETS / "textures" / "block"
    # Shared dark reinforced side & top for machine controllers
    m_side = new_img()
    draw_steel_plate(m_side, 700, base=STEEL_DARK, seam_h=7, rivets=True)
    draw_brass_bands(m_side, 701, [2, 13])
    save_png(m_side, tex_dir / "machine_side.png")

    m_top = new_img()
    draw_steel_plate(m_top, 702, base=STEEL_MID, seam_h=7, seam_v=7, rivets=True)
    px = m_top.load()
    for i in range(4, 12):
        px[i, 4] = BRASS_DARK
        px[i, 11] = BRASS_DARK
        px[4, i] = BRASS_DARK
        px[11, i] = BRASS_DARK
    save_png(m_top, tex_dir / "machine_top.png")

    machines = {
        "deep_crust_drill": (ORANGE_GLOW, COPPER_MID, "drill"),
        "froth_flotation_cell": (TEAL_GLOW, TEAL_MID, "flotation"),
        "acid_leaching_column": (GREEN_ACID_GLOW, GREEN_ACID_MID, "acid"),
        "hpht_press": (ORANGE_GLOW, (105, 224, 245, 255), "hpht"),
        "hydrothermal_autoclave": (TEAL_GLOW, ORANGE_MID, "autoclave"),
    }

    for name, (glow_hi, glow_mid, motif) in machines.items():
        for active in (False, True):
            img = new_img()
            draw_steel_plate(img, 710 + hash(name) % 97 + (1 if active else 0), base=STEEL_DARK, rivets=True)
            draw_brass_bands(img, 720, [2, 13])
            px = img.load()
            # Front display core bay (x=3..12, y=4..11)
            for y in range(4, 12):
                for x in range(3, 13):
                    px[x, y] = (20, 23, 28, 255)
            hi = glow_hi if active else (58, 64, 72, 255)
            mid = glow_mid if active else (44, 49, 56, 255)

            if motif == "drill":
                # Downward rotary bit chevron + geothermal vent
                for y in range(5, 11):
                    px[7, y] = hi
                    px[8, y] = hi
                for x in (5, 6, 9, 10):
                    px[x, 5] = mid
                    px[x, 7] = mid
                px[6, 9] = mid
                px[9, 9] = mid
            elif motif == "flotation":
                # Froth wave & rising bubbles
                for x in range(4, 12):
                    px[x, 9] = mid
                    px[x, 10] = mid
                    px[x, 6] = hi if x % 2 == 0 else mid
                px[5, 8] = hi
                px[8, 7] = hi
                px[10, 8] = hi
            elif motif == "acid":
                # Twin reflux columns
                for y in range(5, 11):
                    px[5, y] = hi if (y % 2 == 0) else mid
                    px[6, y] = mid
                    px[9, y] = mid
                    px[10, y] = hi if (y % 2 == 1) else mid
                px[7, 7] = BRASS_LIGHT
                px[8, 7] = BRASS_LIGHT
            elif motif == "hpht":
                # Opposing hydraulic anvils + central diamond crystal
                for x in range(4, 12):
                    px[x, 4] = BRASS_MID
                    px[x, 11] = BRASS_MID
                # Diamond shape in center
                px[7, 6] = mid
                px[8, 6] = mid
                px[6, 7] = mid
                px[7, 7] = hi
                px[8, 7] = hi
                px[9, 7] = mid
                px[6, 8] = mid
                px[7, 8] = hi
                px[8, 8] = hi
                px[9, 8] = mid
                px[7, 9] = mid
                px[8, 9] = mid
            elif motif == "autoclave":
                # Circular bolted pressure hatch with steam core
                for x in range(5, 11):
                    px[x, 5] = BRASS_MID
                    px[x, 10] = BRASS_MID
                for y in range(5, 11):
                    px[5, y] = BRASS_MID
                    px[10, y] = BRASS_MID
                for y in range(6, 10):
                    for x in range(6, 10):
                        px[x, y] = hi if (x in (7, 8) and y in (7, 8)) else mid

            # Top-right status LED
            px[13, 3] = (90, 240, 120, 255) if active else (130, 50, 44, 255)
            save_png(img, tex_dir / f"{name}_front_{'on' if active else 'off'}.png")


def gen_fluid_textures() -> None:
    tex_dir = ASSETS / "textures" / "fluid"
    fluids = {
        "drilling_mud": ((111, 98, 84, 255), (132, 118, 102, 255), (86, 74, 62, 255)),
        "polymetallic_slurry": ((75, 94, 91, 255), (168, 124, 72, 255), (52, 68, 66, 255)),
        "weak_acid_filtrate": ((111, 184, 106, 225), (156, 224, 138, 235), (72, 138, 76, 220)),
    }
    for name, (base, hi, dark) in fluids.items():
        # Still 16x64 (4 frames of 16x16)
        still = new_img(16, 64)
        px = still.load()
        for frame in range(4):
            rng = random.Random(800 + hash(name) % 100 + frame * 13)
            for y in range(16):
                for x in range(16):
                    wave = (x + y + frame * 2) % 6
                    c = hi if wave == 0 else (dark if wave == 3 else base)
                    px[x, frame * 16 + y] = jitter(c, rng, 8)
        save_png(still, tex_dir / f"{name}_still.png")
        write_json(tex_dir / f"{name}_still.png.mcmeta", {"animation": {"frametime": 4, "interpolate": True}})

        # Flowing 16x64 (4 frames)
        flow = new_img(16, 64)
        px = flow.load()
        for frame in range(4):
            rng = random.Random(850 + hash(name) % 100 + frame * 17)
            for y in range(16):
                for x in range(16):
                    streak = (y + frame * 4) % 8
                    c = hi if streak in (0, 1) and x % 3 == 0 else (dark if streak == 4 else base)
                    px[x, frame * 16 + y] = jitter(c, rng, 8)
        save_png(flow, tex_dir / f"{name}_flow.png")
        write_json(tex_dir / f"{name}_flow.png.mcmeta", {"animation": {"frametime": 2, "interpolate": True}})


def gen_item_textures() -> None:
    tex_dir = ASSETS / "textures" / "item"

    # 1. bulk_pallet: compact wood/steel industrial pallet crate with crossed steel straps
    pallet = new_img()
    rng = random.Random(901)
    px = pallet.load()
    wood_hi = (176, 136, 84, 255)
    wood_mid = (146, 108, 64, 255)
    wood_dark = (104, 74, 42, 255)
    for y in range(2, 14):
        for x in range(2, 14):
            if x in (2, 13) or y in (2, 13):
                px[x, y] = STEEL_DEEP
            elif x in (3, 12) or y in (3, 12):
                px[x, y] = jitter(STEEL_LIGHT, rng, 4)
            elif x in (7, 8) or y in (7, 8):
                # Crossed steel binding straps
                px[x, y] = jitter(STEEL_MID, rng, 4)
            else:
                plank = wood_hi if y % 2 == 0 else wood_mid
                px[x, y] = jitter(plank, rng, 6)
    # Brass strap lock & corner clips
    for cx, cy in [(3, 3), (12, 3), (3, 12), (12, 12), (7, 7), (8, 8)]:
        px[cx, cy] = BRASS_LIGHT
    # Bottom pallet skids
    for x in (3, 4, 7, 8, 11, 12):
        px[x, 14] = wood_dark
    save_png(pallet, tex_dir / "bulk_pallet.png")

    # 2. silicate_tailings: fine mineral sand mound with pale quartz glints
    draw_powder_item(tex_dir / "silicate_tailings.png", 902,
                     (158, 152, 138, 255), (192, 186, 170, 255), (112, 106, 94, 255), (228, 232, 236, 255))

    # 3. spent_gypsum_sand: warm chalky neutralized gypsum sand
    draw_powder_item(tex_dir / "spent_gypsum_sand.png", 903,
                     (214, 208, 194, 255), (238, 234, 224, 255), (164, 156, 142, 255), (248, 246, 240, 255))

    # 4. compressed_graphite_block: dense dark hexagonal/chamfered carbon briquette
    graph = new_img()
    rng = random.Random(904)
    px = graph.load()
    for y in range(2, 14):
        for x in range(2, 14):
            dist = abs(x - 7.5) + abs(y - 7.5)
            if dist > 9.0:
                continue
            if dist > 7.8:
                px[x, y] = (20, 22, 26, 255)
            elif x + y < 12:
                px[x, y] = jitter((74, 80, 90, 255), rng, 6)
            elif x + y > 18:
                px[x, y] = jitter((32, 35, 42, 255), rng, 5)
            else:
                px[x, y] = jitter((50, 54, 62, 255), rng, 6)
    # Metallic sheen diagonal
    for i in range(4, 10):
        px[i, 13 - i] = (108, 118, 132, 255)
    save_png(graph, tex_dir / "compressed_graphite_block.png")

    # 5. carbon_slag: charred porous clinker with warm ember/crystal specks
    slag = new_img()
    rng = random.Random(905)
    px = slag.load()
    for y in range(3, 14):
        for x in range(3, 14):
            if (x - 7.5) ** 2 + (y - 8.0) ** 2 <= 23 + rng.randint(-3, 3):
                r = rng.random()
                if r < 0.12:
                    px[x, y] = ORANGE_MID
                elif r < 0.28:
                    px[x, y] = (68, 72, 78, 255)
                else:
                    px[x, y] = jitter((30, 32, 36, 255), rng, 7)
    save_png(slag, tex_dir / "carbon_slag.png")

    # 6. industrial_wrench: forged steel spanner with brass jaw & teal grip
    wrench = new_img()
    px = wrench.load()
    # Shaft diagonal from bottom-left (3,12) to top-right (10,5)
    for i in range(8):
        x, y = 3 + i, 12 - i
        px[x, y] = STEEL_LIGHT if i >= 3 else TEAL_MID
        px[x + 1, y] = STEEL_DARK if i >= 3 else TEAL_DARK
        if i < 3:
            px[x, y + 1] = TEAL_GLOW if i == 1 else TEAL_DARK
    # Brass open-end spanner head at top-right (9..13, 2..6)
    head_pixels = [
        (9, 4), (10, 3), (11, 2), (12, 2), (13, 3),
        (11, 4), (12, 5), (13, 5), (12, 6), (11, 6), (10, 5),
    ]
    for hx, hy in head_pixels:
        px[hx, hy] = BRASS_LIGHT if hy <= 3 else BRASS_MID
    px[10, 4] = BRASS_HI
    # Pommel rivet
    px[2, 13] = BRASS_MID
    px[3, 13] = STEEL_DEEP
    save_png(wrench, tex_dir / "industrial_wrench.png")

    # 7. Fluid buckets
    bucket_fluids = {
        "drilling_mud_bucket": ((111, 98, 84, 255), (144, 130, 114, 255)),
        "polymetallic_slurry_bucket": ((75, 94, 91, 255), (176, 130, 74, 255)),
        "weak_acid_filtrate_bucket": ((111, 184, 106, 255), (168, 236, 144, 255)),
    }
    for bname, (f_mid, f_hi) in bucket_fluids.items():
        draw_bucket_item(tex_dir / f"{bname}.png", f_mid, f_hi)


def draw_powder_item(path: Path, seed: int, mid, hi, dark, glint) -> None:
    img = new_img()
    rng = random.Random(seed)
    px = img.load()
    for y in range(5, 14):
        half_w = min(6, (y - 4) + 1)
        if y == 13:
            half_w = 5
        for x in range(8 - half_w, 8 + half_w):
            if y == 13 or x == 8 - half_w or x == 8 + half_w - 1:
                px[x, y] = jitter(dark, rng, 6)
            elif y <= 7:
                px[x, y] = jitter(hi, rng, 6)
            else:
                r = rng.random()
                c = glint if r < 0.14 else (hi if r < 0.4 else mid)
                px[x, y] = jitter(c, rng, 7)
    save_png(img, path)


def draw_bucket_item(path: Path, f_mid, f_hi) -> None:
    img = new_img()
    px = img.load()
    # Industrial forged steel bucket silhouette
    rim = [(4, 4), (5, 3), (6, 3), (7, 3), (8, 3), (9, 3), (10, 3), (11, 4),
           (4, 5), (11, 5)]
    for x, y in rim:
        px[x, y] = STEEL_HI if y == 3 else STEEL_LIGHT
    # Fluid meniscus inside rim
    for x in range(5, 11):
        px[x, 4] = f_hi if x in (6, 7) else f_mid
        px[x, 5] = f_mid
    # Bucket body
    for y in range(6, 13):
        left = 4 if y < 10 else 5
        right = 11 if y < 10 else 10
        for x in range(left, right + 1):
            if x == left or x == right or y == 12:
                px[x, y] = STEEL_DEEP
            elif x == left + 1:
                px[x, y] = STEEL_HI
            else:
                px[x, y] = STEEL_MID if y != 8 else BRASS_MID
    save_png(img, path)


def gen_models_and_blockstates() -> None:
    bs = ASSETS / "blockstates"
    bm = ASSETS / "models" / "block"
    im = ASSETS / "models" / "item"

    # 1. stack_vault (fill_level 0..4)
    sv_variants = {}
    for lvl in range(5):
        mname = f"stack_vault_{lvl}"
        write_json(bm / f"{mname}.json", {
            "parent": "minecraft:block/cube_column",
            "textures": {
                "end": f"{MOD_ID}:block/stack_vault_top",
                "side": f"{MOD_ID}:block/stack_vault_side_{lvl}",
            },
        })
        sv_variants[f"fill_level={lvl}"] = {"model": f"{MOD_ID}:block/{mname}"}
    write_json(bs / "stack_vault.json", {"variants": sv_variants})
    write_json(im / "stack_vault.json", {"parent": f"{MOD_ID}:block/stack_vault_2"})

    # 2. heap_vault (mode=off/max/min, fill_level=0..4)
    hv_variants = {}
    for mode in ("off", "max", "min"):
        for lvl in range(5):
            mname = f"heap_vault_{mode}_{lvl}"
            write_json(bm / f"{mname}.json", {
                "parent": "minecraft:block/cube_column",
                "textures": {
                    "end": f"{MOD_ID}:block/heap_vault_top",
                    "side": f"{MOD_ID}:block/heap_vault_side_{mode}_{lvl}",
                },
            })
            hv_variants[f"fill_level={lvl},mode={mode}"] = {"model": f"{MOD_ID}:block/{mname}"}
    write_json(bs / "heap_vault.json", {"variants": hv_variants})
    write_json(im / "heap_vault.json", {"parent": f"{MOD_ID}:block/heap_vault_off_2"})

    # 3. bulk_chute (facing 6 dirs, bulk_mode false/true)
    for bulk, suffix in ((False, "std"), (True, "bulk")):
        write_json(bm / f"bulk_chute_{suffix}.json", {
            "parent": "minecraft:block/block",
            "textures": {
                "side": f"{MOD_ID}:block/bulk_chute_side_{suffix}",
                "end": f"{MOD_ID}:block/bulk_chute_end_{suffix}",
                "particle": f"{MOD_ID}:block/bulk_chute_side_{suffix}",
            },
            "elements": [{
                "from": [2, 0, 2],
                "to": [14, 16, 14],
                "faces": {
                    "down": {"texture": "#end", "cullface": "down"},
                    "up": {"texture": "#end", "cullface": "up"},
                    "north": {"texture": "#side"},
                    "south": {"texture": "#side"},
                    "west": {"texture": "#side"},
                    "east": {"texture": "#side"},
                },
            }],
        })
    dir_rot = {
        "down": {},
        "up": {"x": 180},
        "north": {"x": 90},
        "south": {"x": 90, "y": 180},
        "west": {"x": 90, "y": 270},
        "east": {"x": 90, "y": 90},
    }
    chute_variants = {}
    for bulk, suffix in (("false", "std"), ("true", "bulk")):
        for d, rot in dir_rot.items():
            entry = {"model": f"{MOD_ID}:block/bulk_chute_{suffix}"}
            entry.update(rot)
            chute_variants[f"bulk_mode={bulk},facing={d}"] = entry
    write_json(bs / "bulk_chute.json", {"variants": chute_variants})
    write_json(im / "bulk_chute.json", {"parent": f"{MOD_ID}:block/bulk_chute_std"})

    # 4. pallet_packer (facing horizontal, unpack false/true, active false/true)
    h_rot = {"north": 0, "east": 90, "south": 180, "west": 270}
    pp_variants = {}
    for unpack, m in (("false", "pack"), ("true", "unpack")):
        for active, a in (("false", "off"), ("true", "on")):
            mname = f"pallet_packer_{m}_{a}"
            write_json(bm / f"{mname}.json", {
                "parent": "minecraft:block/orientable",
                "textures": {
                    "top": f"{MOD_ID}:block/pallet_packer_top",
                    "front": f"{MOD_ID}:block/pallet_packer_front_{m}_{a}",
                    "side": f"{MOD_ID}:block/pallet_packer_side",
                },
            })
            for d, yrot in h_rot.items():
                entry = {"model": f"{MOD_ID}:block/{mname}"}
                if yrot:
                    entry["y"] = yrot
                pp_variants[f"active={active},facing={d},unpack={unpack}"] = entry
    write_json(bs / "pallet_packer.json", {"variants": pp_variants})
    write_json(im / "pallet_packer.json", {"parent": f"{MOD_ID}:block/pallet_packer_pack_off"})

    # 5. universal_bus_hatch
    write_json(bm / "universal_bus_hatch.json", {
        "parent": "minecraft:block/cube_all",
        "textures": {"all": f"{MOD_ID}:block/universal_bus_hatch"},
    })
    write_json(bs / "universal_bus_hatch.json", {"variants": {"": {"model": f"{MOD_ID}:block/universal_bus_hatch"}}})
    write_json(im / "universal_bus_hatch.json", {"parent": f"{MOD_ID}:block/universal_bus_hatch"})

    # 6. Structural blocks
    write_json(bm / "riveted_steel_casing.json", {
        "parent": "minecraft:block/cube_all",
        "textures": {"all": f"{MOD_ID}:block/riveted_steel_casing"},
    })
    write_json(bs / "riveted_steel_casing.json", {"variants": {"": {"model": f"{MOD_ID}:block/riveted_steel_casing"}}})
    write_json(im / "riveted_steel_casing.json", {"parent": f"{MOD_ID}:block/riveted_steel_casing"})

    write_json(bm / "industrial_steel_frame.json", {
        "parent": "minecraft:block/cube_all",
        "render_type": "minecraft:cutout",
        "textures": {"all": f"{MOD_ID}:block/industrial_steel_frame"},
    })
    write_json(bs / "industrial_steel_frame.json", {"variants": {"": {"model": f"{MOD_ID}:block/industrial_steel_frame"}}})
    write_json(im / "industrial_steel_frame.json", {"parent": f"{MOD_ID}:block/industrial_steel_frame"})

    sg_variants = {}
    for lvl in range(5):
        mname = f"industrial_sight_glass_{lvl}"
        write_json(bm / f"{mname}.json", {
            "parent": "minecraft:block/cube_all",
            "render_type": "minecraft:translucent",
            "textures": {"all": f"{MOD_ID}:block/industrial_sight_glass_{lvl}"},
        })
        sg_variants[f"fill_level={lvl}"] = {"model": f"{MOD_ID}:block/{mname}"}
    write_json(bs / "industrial_sight_glass.json", {"variants": sg_variants})
    write_json(im / "industrial_sight_glass.json", {"parent": f"{MOD_ID}:block/industrial_sight_glass_2"})

    # 7. Five Heavy Machines
    for m in (
        "deep_crust_drill",
        "froth_flotation_cell",
        "acid_leaching_column",
        "hpht_press",
        "hydrothermal_autoclave",
    ):
        variants = {}
        for active, a in (("false", "off"), ("true", "on")):
            mname = f"{m}_{a}"
            write_json(bm / f"{mname}.json", {
                "parent": "minecraft:block/orientable",
                "textures": {
                    "top": f"{MOD_ID}:block/machine_top",
                    "front": f"{MOD_ID}:block/{m}_front_{a}",
                    "side": f"{MOD_ID}:block/machine_side",
                },
            })
            for d, yrot in h_rot.items():
                entry = {"model": f"{MOD_ID}:block/{mname}"}
                if yrot:
                    entry["y"] = yrot
                variants[f"active={active},facing={d}"] = entry
        write_json(bs / f"{m}.json", {"variants": variants})
        write_json(im / f"{m}.json", {"parent": f"{MOD_ID}:block/{m}_off"})

    # 8. Fluid liquid blockstates & particle models
    for fl in ("drilling_mud", "polymetallic_slurry", "weak_acid_filtrate"):
        write_json(bm / f"{fl}.json", {
            "textures": {"particle": f"{MOD_ID}:fluid/{fl}_still"},
        })
        write_json(bs / f"{fl}.json", {"variants": {"": {"model": f"{MOD_ID}:block/{fl}"}}})

    # 9. Standalone Item models (item/generated)
    generated_items = [
        "bulk_pallet",
        "silicate_tailings",
        "spent_gypsum_sand",
        "compressed_graphite_block",
        "carbon_slag",
        "drilling_mud_bucket",
        "polymetallic_slurry_bucket",
        "weak_acid_filtrate_bucket",
    ]
    for it in generated_items:
        write_json(im / f"{it}.json", {
            "parent": "minecraft:item/generated",
            "textures": {"layer0": f"{MOD_ID}:item/{it}"},
        })
    write_json(im / "industrial_wrench.json", {
        "parent": "minecraft:item/handheld",
        "textures": {"layer0": f"{MOD_ID}:item/industrial_wrench"},
    })


def gen_loot_tables() -> None:
    # Minecraft 1.21.1 singular directory: data/sustained_industry/loot_table/blocks/
    lt_dir = DATA / "loot_table" / "blocks"
    blocks = [
        "stack_vault",
        "heap_vault",
        "bulk_chute",
        "pallet_packer",
        "universal_bus_hatch",
        "deep_crust_drill",
        "froth_flotation_cell",
        "acid_leaching_column",
        "hpht_press",
        "hydrothermal_autoclave",
        "riveted_steel_casing",
        "industrial_steel_frame",
        "industrial_sight_glass",
    ]
    for b in blocks:
        entry: dict = {
            "type": "minecraft:item",
            "name": f"{MOD_ID}:{b}",
        }
        if b in ("stack_vault", "heap_vault"):
            entry["functions"] = [{
                "function": "minecraft:copy_components",
                "source": "block_entity",
                "include": [f"{MOD_ID}:vault_contents"],
            }]
        write_json(lt_dir / f"{b}.json", {
            "type": "minecraft:block",
            "pools": [{
                "rolls": 1.0,
                "bonus_rolls": 0.0,
                "entries": [entry],
                "conditions": [{
                    "condition": "minecraft:survives_explosion",
                }],
            }],
        })

    # Mineable pickaxe tag (1.21.1 singular: data/minecraft/tags/block/mineable/pickaxe.json)
    pickaxe_tag = RES / "data" / "minecraft" / "tags" / "block" / "mineable" / "pickaxe.json"
    write_json(pickaxe_tag, {
        "replace": False,
        "values": [f"{MOD_ID}:{b}" for b in blocks],
    })


def main() -> None:
    gen_stack_vault_textures()
    gen_heap_vault_textures()
    gen_bulk_chute_textures()
    gen_pallet_packer_textures()
    gen_universal_bus_texture()
    gen_structural_textures()
    gen_heavy_machine_textures()
    gen_fluid_textures()
    gen_item_textures()
    gen_models_and_blockstates()
    gen_loot_tables()
    print("[generate_assets] Generated all textures, models, blockstates, and loot tables successfully.")


if __name__ == "__main__":
    main()
