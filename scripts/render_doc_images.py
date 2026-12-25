#!/usr/bin/env python3
"""
Data-driven pixel-sharp documentation image renderer for Sustained Industry (`sustained_industry`).

Rules:
  - Strictly uses Image.Resampling.NEAREST everywhere (zero blurry anti-aliasing).
  - Parses real JSON recipes under `src/main/resources/data/sustained_industry/recipe/` and
    renders our own 16x16 textures directly into `docs/assets/`.
  - For vanilla item/block icons on recipe cards, reads cached local Minecraft client resource JARs
    READ-ONLY at runtime (never copies any vanilla Mojang texture into `src/main/resources/` or
    the built Mod JAR); falls back gracefully to crisp labeled pixel icons if offline.
  - Strictly language-agnostic visuals (icons, counts, %, mB, FE/t, s, Y=0..N) so English,
    Hong Kong Traditional Chinese, and Simplified Chinese docs reuse the exact same image set.

Outputs:
  1. docs/assets/icons/*.png       — 64x64 crisp 2.5D isometric block icons & 4x item/fluid icons
  2. docs/assets/recipes/*.png     — All 3x3 crafting grids & heavy machine recipe cards
  3. docs/assets/multiblocks/*.png — All 5 heavy multiblock layered top-down blueprints
"""

from __future__ import annotations

import io
import json
import math
import os
import sys
import zipfile
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

MOD_ID = "sustained_industry"
ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "src" / "main" / "resources"
ASSETS = RES / "assets" / MOD_ID
DATA = RES / "data" / MOD_ID
OUT_ROOT = ROOT / "docs" / "assets"

# Industrial dark UI palette
BG_PANEL = (30, 34, 40, 255)
BG_INNER = (38, 43, 51, 255)
BG_SLOT = (22, 25, 30, 255)
BORDER_OUTER = (67, 73, 82, 255)
BORDER_SLOT = (56, 62, 72, 255)
BRASS_MID = (184, 147, 74, 255)
BRASS_LIGHT = (217, 182, 107, 255)
TEAL_GLOW = (94, 212, 198, 255)
ORANGE_GLOW = (242, 150, 62, 255)
CRIMSON = (224, 92, 82, 255)
TEXT_WHITE = (242, 245, 248, 255)
TEXT_MUTED = (165, 174, 188, 255)
SHADOW_BLACK = (12, 14, 18, 255)
TRANSPARENT = (0, 0, 0, 0)

# Built-in crisp 3x5 / 5x7 pixel bitmap font for ultra-sharp NEAREST numbers & badges
PIXEL_FONT_5X7: dict[str, list[str]] = {
    "0": ["01110", "10001", "10011", "10101", "11001", "10001", "01110"],
    "1": ["00100", "01100", "00100", "00100", "00100", "00100", "01110"],
    "2": ["01110", "10001", "00001", "00110", "01000", "10000", "11111"],
    "3": ["11110", "00001", "00001", "01110", "00001", "00001", "11110"],
    "4": ["00010", "00110", "01010", "10010", "11111", "00010", "00010"],
    "5": ["11111", "10000", "11110", "00001", "00001", "10001", "01110"],
    "6": ["01110", "10000", "11110", "10001", "10001", "10001", "01110"],
    "7": ["11111", "00001", "00010", "00100", "01000", "01000", "01000"],
    "8": ["01110", "10001", "10001", "01110", "10001", "10001", "01110"],
    "9": ["01110", "10001", "10001", "01111", "00001", "00010", "11100"],
    "A": ["01110", "10001", "10001", "11111", "10001", "10001", "10001"],
    "B": ["11110", "10001", "10001", "11110", "10001", "10001", "11110"],
    "C": ["01110", "10001", "10000", "10000", "10000", "10001", "01110"],
    "D": ["11100", "10010", "10001", "10001", "10001", "10010", "11100"],
    "E": ["11111", "10000", "10000", "11110", "10000", "10000", "11111"],
    "F": ["11111", "10000", "10000", "11110", "10000", "10000", "10000"],
    "G": ["01110", "10001", "10000", "10111", "10001", "10001", "01110"],
    "H": ["10001", "10001", "10001", "11111", "10001", "10001", "10001"],
    "I": ["01110", "00100", "00100", "00100", "00100", "00100", "01110"],
    "J": ["00111", "00010", "00010", "00010", "10010", "10010", "01100"],
    "K": ["10001", "10010", "10100", "11000", "10100", "10010", "10001"],
    "L": ["10000", "10000", "10000", "10000", "10000", "10000", "11111"],
    "M": ["10001", "11011", "10101", "10101", "10001", "10001", "10001"],
    "N": ["10001", "11001", "10101", "10011", "10001", "10001", "10001"],
    "O": ["01110", "10001", "10001", "10001", "10001", "10001", "01110"],
    "P": ["11110", "10001", "10001", "11110", "10000", "10000", "10000"],
    "Q": ["01110", "10001", "10001", "10001", "10101", "10010", "01101"],
    "R": ["11110", "10001", "10001", "11110", "10100", "10010", "10001"],
    "S": ["01111", "10000", "10000", "01110", "00001", "00001", "11110"],
    "T": ["11111", "00100", "00100", "00100", "00100", "00100", "00100"],
    "U": ["10001", "10001", "10001", "10001", "10001", "10001", "01110"],
    "V": ["10001", "10001", "10001", "10001", "10001", "01010", "00100"],
    "W": ["10001", "10001", "10001", "10101", "10101", "11011", "10001"],
    "X": ["10001", "10001", "01010", "00100", "01010", "10001", "10001"],
    "Y": ["10001", "10001", "01010", "00100", "00100", "00100", "00100"],
    "Z": ["11111", "00001", "00010", "00100", "01000", "10000", "11111"],
    "m": ["00000", "00000", "11010", "10101", "10101", "10001", "10001"],
    "s": ["00000", "00000", "01111", "10000", "01110", "00001", "11110"],
    "t": ["00100", "00100", "11110", "00100", "00100", "00101", "00010"],
    "x": ["00000", "00000", "10001", "01010", "00100", "01010", "10001"],
    "×": ["00000", "00000", "10001", "01010", "00100", "01010", "10001"],
    ".": ["00000", "00000", "00000", "00000", "00000", "01100", "01100"],
    ",": ["00000", "00000", "00000", "00000", "00100", "00100", "01000"],
    "/": ["00001", "00010", "00010", "00100", "01000", "01000", "10000"],
    "%": ["11001", "11010", "00010", "00100", "01000", "01011", "10011"],
    "+": ["00000", "00100", "00100", "11111", "00100", "00100", "00000"],
    "-": ["00000", "00000", "00000", "11111", "00000", "00000", "00000"],
    "=": ["00000", "00000", "11111", "00000", "11111", "00000", "00000"],
    ":": ["00000", "00100", "00100", "00000", "00100", "00100", "00000"],
    "#": ["01010", "11111", "01010", "01010", "11111", "01010", "00000"],
    "(": ["00010", "00100", "01000", "01000", "01000", "00100", "00010"],
    ")": ["01000", "00100", "00010", "00010", "00010", "00100", "01000"],
    "[": ["01110", "01000", "01000", "01000", "01000", "01000", "01110"],
    "]": ["01110", "00010", "00010", "00010", "00010", "00010", "01110"],
    " ": ["00000", "00000", "00000", "00000", "00000", "00000", "00000"],
}


def draw_pixel_text(img: Image.Image, x: int, y: int, text: str, color=TEXT_WHITE, scale: int = 1, shadow: bool = True) -> int:
    px = img.load()
    w, h = img.size
    cx = x
    for ch in text:
        glyph = PIXEL_FONT_5X7.get(ch) or PIXEL_FONT_5X7.get(ch.upper()) or PIXEL_FONT_5X7[" "]
        for gy, row in enumerate(glyph):
            for gx, bit in enumerate(row):
                if bit == "1":
                    for sy in range(scale):
                        for sx in range(scale):
                            tx = cx + gx * scale + sx
                            ty = y + gy * scale + sy
                            if shadow and 0 <= tx + scale < w and 0 <= ty + scale < h:
                                px[tx + scale, ty + scale] = SHADOW_BLACK
                            if 0 <= tx < w and 0 <= ty < h:
                                px[tx, ty] = color
        cx += 6 * scale
    return cx - x


def measure_pixel_text(text: str, scale: int = 1) -> int:
    return max(0, len(text) * 6 * scale - scale)


def shade_rgba(c: tuple[int, int, int, int], factor: float) -> tuple[int, int, int, int]:
    r, g, b, a = c
    return (
        max(0, min(255, int(r * factor))),
        max(0, min(255, int(g * factor))),
        max(0, min(255, int(b * factor))),
        a,
    )


def render_iso_block(top_img: Image.Image, left_img: Image.Image, right_img: Image.Image, size: int = 64) -> Image.Image:
    """
    Renders a crisp 2.5D isometric cube (size x size) using exact nearest-neighbor texel sampling
    (zero blur, zero anti-aliasing).
    """
    top = top_img.convert("RGBA").resize((16, 16), Image.Resampling.NEAREST)
    left = left_img.convert("RGBA").resize((16, 16), Image.Resampling.NEAREST)
    right = right_img.convert("RGBA").resize((16, 16), Image.Resampling.NEAREST)
    t_px, l_px, r_px = top.load(), left.load(), right.load()

    out = Image.new("RGBA", (size, size), TRANSPARENT)
    o_px = out.load()

    # Isometric projection parameters tuned for 64x64 crisp fit
    cx = size / 2.0
    cy = size / 2.0
    scale_x = size * 0.42
    scale_y = size * 0.21
    scale_z = size * 0.44

    # Draw back-to-front or directly test each pixel against the 3 visible faces
    # Using exact barycentric/affine inverse mapping per face for 100% gap-free crispness!
    def put_if_opaque(px_x: int, px_y: int, col: tuple[int, int, int, int]) -> None:
        if 0 <= px_x < size and 0 <= px_y < size and col[3] > 20:
            if col[3] >= 250 or o_px[px_x, px_y][3] == 0:
                o_px[px_x, px_y] = col
            else:
                # Alpha blend translucent glass cleanly
                sr, sg, sb, sa = col
                dr, dg, db, da = o_px[px_x, px_y]
                a = sa / 255.0
                o_px[px_x, px_y] = (
                    int(sr * a + dr * (1 - a)),
                    int(sg * a + dg * (1 - a)),
                    int(sb * a + db * (1 - a)),
                    min(255, max(sa, da)),
                )

    # Top diamond: origin at (cx, cy - scale_z)
    # Screen point for (u, v) in [0,1]^2:
    #   x = cx + (u - v) * scale_x
    #   y = (cy - scale_z) + (u + v) * scale_y
    top_y0 = cy - scale_z
    for py in range(size):
        for px_i in range(size):
            # 1. Top face inverse:
            #   u - v = (px - cx) / scale_x = dx
            #   u + v = (py - top_y0) / scale_y = dy
            dx = (px_i + 0.5 - cx) / scale_x
            dy = (py + 0.5 - top_y0) / scale_y
            u = 0.5 * (dx + dy)
            v = 0.5 * (dy - dx)
            if 0.0 <= u < 1.0 and 0.0 <= v < 1.0:
                tx = min(15, int(u * 16))
                ty = min(15, int(v * 16))
                put_if_opaque(px_i, py, shade_rgba(t_px[tx, ty], 1.0))
                continue

            # 2. Left face (front-left, facing south-west):
            #   u in [0, 1] runs from left corner (cx - scale_x, cy - scale_z + scale_y) to center (cx, cy - scale_z + 2*scale_y)
            #   w in [0, 1] runs downward by scale_z
            if px_i + 0.5 < cx:
                u_l = (px_i + 0.5 - (cx - scale_x)) / scale_x
                if 0.0 <= u_l < 1.0:
                    y_top_edge = top_y0 + (1.0 + u_l) * scale_y
                    w_l = (py + 0.5 - y_top_edge) / scale_z
                    if 0.0 <= w_l < 1.0:
                        tx = min(15, int(u_l * 16))
                        ty = min(15, int(w_l * 16))
                        put_if_opaque(px_i, py, shade_rgba(l_px[tx, ty], 0.88))
                        continue
            else:
                # 3. Right face (front-right, facing south-east):
                u_r = (px_i + 0.5 - cx) / scale_x
                if 0.0 <= u_r < 1.0:
                    y_top_edge = top_y0 + (2.0 - u_r) * scale_y
                    w_r = (py + 0.5 - y_top_edge) / scale_z
                    if 0.0 <= w_r < 1.0:
                        tx = min(15, int(u_r * 16))
                        ty = min(15, int(w_r * 16))
                        put_if_opaque(px_i, py, shade_rgba(r_px[tx, ty], 0.68))
                        continue

    return out


class VanillaTextureLookup:
    """
    Read-only extractor for vanilla Minecraft 1.21.1 16x16 textures from local Gradle / ModDev
    artifact JARs. NEVER writes or copies vanilla textures into `src/main/resources/`.
    """

    def __init__(self) -> None:
        self._zips: list[zipfile.ZipFile] = []
        self._cache: dict[str, Image.Image | None] = {}
        self._discover_jars()

    def _discover_jars(self) -> None:
        candidates: list[Path] = []
        moddev_art = ROOT / "build" / "moddev" / "artifacts"
        if moddev_art.exists():
            candidates.extend(sorted(moddev_art.glob("*minecraft-resources*.jar")))
            candidates.extend(sorted(moddev_art.glob("*client*.jar")))

        gradle_home = Path(os.environ.get("GRADLE_USER_HOME", Path.home() / ".gradle"))
        nfrt_dir = gradle_home / "caches" / "neoformruntime"
        if nfrt_dir.exists():
            for p in nfrt_dir.rglob("*.jar"):
                if "client" in p.name.lower() or "resources" in p.name.lower():
                    candidates.append(p)
                    if len(candidates) >= 8:
                        break

        seen = set()
        for jar in candidates:
            if jar in seen or not jar.is_file():
                continue
            seen.add(jar)
            try:
                zf = zipfile.ZipFile(jar, "r")
                self._zips.append(zf)
            except Exception:
                pass

    def get_texture(self, rel_path: str) -> Image.Image | None:
        """Reads `assets/minecraft/textures/<rel_path>.png` read-only from cached MC JAR."""
        if rel_path in self._cache:
            return self._cache[rel_path]
        entry = f"assets/minecraft/textures/{rel_path}.png"
        for zf in self._zips:
            try:
                raw = zf.read(entry)
                im = Image.open(io.BytesIO(raw)).convert("RGBA")
                # Crop first 16x16 frame if animated strip (e.g., water_still)
                if im.width == 16 and im.height > 16:
                    im = im.crop((0, 0, 16, 16))
                self._cache[rel_path] = im
                return im
            except KeyError:
                continue
            except Exception:
                continue
        self._cache[rel_path] = None
        return None

    def close(self) -> None:
        for zf in self._zips:
            try:
                zf.close()
            except Exception:
                pass


# Mapping from Minecraft item/block IDs to (kind, texture_paths) for read-only vanilla lookup
VANILLA_BLOCK_FACES: dict[str, tuple[str, str, str]] = {
    "minecraft:stone": ("block/stone", "block/stone", "block/stone"),
    "minecraft:cobblestone": ("block/cobblestone", "block/cobblestone", "block/cobblestone"),
    "minecraft:tuff": ("block/tuff", "block/tuff", "block/tuff"),
    "minecraft:andesite": ("block/andesite", "block/andesite", "block/andesite"),
    "minecraft:sand": ("block/sand", "block/sand", "block/sand"),
    "minecraft:gravel": ("block/gravel", "block/gravel", "block/gravel"),
    "minecraft:clay": ("block/clay", "block/clay", "block/clay"),
    "minecraft:glass": ("block/glass", "block/glass", "block/glass"),
    "minecraft:oak_planks": ("block/oak_planks", "block/oak_planks", "block/oak_planks"),
    "minecraft:coal_block": ("block/coal_block", "block/coal_block", "block/coal_block"),
    "minecraft:copper_block": ("block/copper_block", "block/copper_block", "block/copper_block"),
    "minecraft:redstone_block": ("block/redstone_block", "block/redstone_block", "block/redstone_block"),
    "minecraft:quartz_block": ("block/quartz_block_top", "block/quartz_block_side", "block/quartz_block_side"),
    "minecraft:obsidian": ("block/obsidian", "block/obsidian", "block/obsidian"),
    "minecraft:ancient_debris": ("block/ancient_debris_top", "block/ancient_debris_side", "block/ancient_debris_side"),
    "minecraft:white_concrete_powder": ("block/white_concrete_powder", "block/white_concrete_powder", "block/white_concrete_powder"),
    "minecraft:barrel": ("block/barrel_top", "block/barrel_side", "block/barrel_side"),
    "minecraft:piston": ("block/piston_top", "block/piston_side", "block/piston_side"),
    "minecraft:blast_furnace": ("block/blast_furnace_top", "block/blast_furnace_front", "block/blast_furnace_side"),
    "minecraft:anvil": ("block/anvil_top", "block/anvil", "block/anvil"),
}

TAG_REPRESENTATIVE: dict[str, tuple[str, str]] = {
    "c:ingots/iron": ("minecraft:iron_ingot", "Fe"),
    "c:ingots/copper": ("minecraft:copper_ingot", "Cu"),
    "c:ingots/gold": ("minecraft:gold_ingot", "Au"),
    "c:stones": ("minecraft:stone", "ST"),
    "c:glass_blocks": ("minecraft:glass", "GL"),
    "minecraft:planks": ("minecraft:oak_planks", "PL"),
    f"{MOD_ID}:flotation_reagents": ("minecraft:charcoal", "CH"),
    f"{MOD_ID}:leachable_tailings": (f"{MOD_ID}:silicate_tailings", "TL"),
    f"{MOD_ID}:weatherable_minerals": (f"{MOD_ID}:spent_gypsum_sand", "GY"),
    f"{MOD_ID}:sulfur_reagents": ("minecraft:gunpowder", "S"),
    "c:raw_materials/copper": ("minecraft:raw_copper", "Cu"),
    "c:raw_materials/zinc": ("custom:zinc", "Zn"),
    "c:raw_materials/tin": ("custom:tin", "Sn"),
    "c:raw_materials/lead": ("custom:lead", "Pb"),
    "c:raw_materials/osmium": ("custom:osmium", "Os"),
    "c:raw_materials/iron": ("minecraft:raw_iron", "Fe"),
    "c:raw_materials/gold": ("minecraft:raw_gold", "Au"),
    "c:raw_materials/uranium": ("custom:uranium", "U"),
    "c:dusts/lead": ("custom:lead_dust", "Pb"),
    "c:dusts/osmium": ("custom:osmium_dust", "Os"),
    "c:sulfuric_acid": (f"{MOD_ID}:weak_acid_filtrate", "H2SO4"),
}

# Clean metallic ore / dust icons for optional Create/Mekanism tag outputs on recipe cards
CUSTOM_TAG_COLORS: dict[str, tuple[tuple[int, int, int, int], tuple[int, int, int, int], str]] = {
    "custom:zinc": ((166, 206, 194, 255), (104, 146, 134, 255), "Zn"),
    "custom:tin": ((196, 212, 224, 255), (132, 148, 162, 255), "Sn"),
    "custom:lead": ((104, 114, 138, 255), (62, 68, 86, 255), "Pb"),
    "custom:osmium": ((124, 178, 226, 255), (72, 118, 164, 255), "Os"),
    "custom:uranium": ((122, 226, 108, 255), (64, 148, 56, 255), "U"),
    "custom:lead_dust": ((118, 126, 148, 255), (72, 78, 96, 255), "Pb"),
    "custom:osmium_dust": ((142, 196, 238, 255), (84, 132, 178, 255), "Os"),
}

MOD_BLOCK_FACES: dict[str, tuple[str, str, str]] = {
    "stack_vault": ("block/stack_vault_top", "block/stack_vault_side_2", "block/stack_vault_side_2"),
    "heap_vault": ("block/heap_vault_top", "block/heap_vault_side_max_2", "block/heap_vault_side_min_2"),
    "bulk_chute": ("block/bulk_chute_end_std", "block/bulk_chute_side_std", "block/bulk_chute_side_std"),
    "pallet_packer": ("block/pallet_packer_top", "block/pallet_packer_front_pack_on", "block/pallet_packer_side"),
    "universal_bus_hatch": ("block/universal_bus_hatch", "block/universal_bus_hatch", "block/universal_bus_hatch"),
    "deep_crust_drill": ("block/machine_top", "block/deep_crust_drill_front_on", "block/machine_side"),
    "froth_flotation_cell": ("block/machine_top", "block/froth_flotation_cell_front_on", "block/machine_side"),
    "acid_leaching_column": ("block/machine_top", "block/acid_leaching_column_front_on", "block/machine_side"),
    "hpht_press": ("block/machine_top", "block/hpht_press_front_on", "block/machine_side"),
    "hydrothermal_autoclave": ("block/machine_top", "block/hydrothermal_autoclave_front_on", "block/machine_side"),
    "riveted_steel_casing": ("block/riveted_steel_casing", "block/riveted_steel_casing", "block/riveted_steel_casing"),
    "industrial_steel_frame": ("block/industrial_steel_frame", "block/industrial_steel_frame", "block/industrial_steel_frame"),
    "industrial_sight_glass": ("block/industrial_sight_glass_2", "block/industrial_sight_glass_2", "block/industrial_sight_glass_2"),
}

STANDALONE_MOD_ITEMS = [
    "bulk_pallet",
    "silicate_tailings",
    "spent_gypsum_sand",
    "compressed_graphite_block",
    "carbon_slag",
    "industrial_wrench",
    "drilling_mud_bucket",
    "polymetallic_slurry_bucket",
    "weak_acid_filtrate_bucket",
]

MOD_FLUIDS = [
    "drilling_mud",
    "polymetallic_slurry",
    "weak_acid_filtrate",
]


def load_mod_tex(rel_path: str) -> Image.Image:
    p = ASSETS / "textures" / f"{rel_path}.png"
    im = Image.open(p).convert("RGBA")
    if im.width == 16 and im.height > 16:
        im = im.crop((0, 0, 16, 16))
    return im


def make_custom_ore_icon(hi: tuple[int, int, int, int], dark: tuple[int, int, int, int], label: str, size: int = 32) -> Image.Image:
    img = Image.new("RGBA", (16, 16), TRANSPARENT)
    px = img.load()
    # Chunky raw ore / dust silhouette
    for y in range(3, 13):
        for x in range(3, 13):
            if (x - 7.5) ** 2 + (y - 7.5) ** 2 <= 22:
                if x in (3, 12) or y in (3, 12) or (x - 7.5) ** 2 + (y - 7.5) ** 2 > 15:
                    px[x, y] = dark
                else:
                    px[x, y] = hi if (x + y) % 3 != 0 else dark
    scaled = img.resize((size, size), Image.Resampling.NEAREST)
    tw = measure_pixel_text(label, 1)
    draw_pixel_text(scaled, (size - tw) // 2, size - 9, label, TEXT_WHITE, 1, shadow=True)
    return scaled


def make_fallback_badge(label: str, size: int = 32) -> Image.Image:
    img = Image.new("RGBA", (size, size), (48, 54, 64, 255))
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, size - 1, size - 1], outline=BRASS_MID, width=1)
    short = label.split(":")[-1][:4].upper()
    tw = measure_pixel_text(short, 1)
    draw_pixel_text(img, max(2, (size - tw) // 2), (size - 7) // 2, short, BRASS_LIGHT, 1, shadow=True)
    return img


class IconResolver:
    def __init__(self, vanilla: VanillaTextureLookup) -> None:
        self.vanilla = vanilla
        self.icons_64: dict[str, Image.Image] = {}

    def build_mod_icons(self) -> None:
        icons_dir = OUT_ROOT / "icons"
        icons_dir.mkdir(parents=True, exist_ok=True)

        # 13 placeable blocks as 64x64 2.5D isometric cubes
        for block_id, (top_p, left_p, right_p) in MOD_BLOCK_FACES.items():
            icon = render_iso_block(load_mod_tex(top_p), load_mod_tex(left_p), load_mod_tex(right_p), 64)
            icon.save(icons_dir / f"{block_id}.png", format="PNG")
            self.icons_64[f"{MOD_ID}:{block_id}"] = icon

        # 9 standalone items & buckets as 64x64 NEAREST
        for item_id in STANDALONE_MOD_ITEMS:
            icon = load_mod_tex(f"item/{item_id}").resize((64, 64), Image.Resampling.NEAREST)
            icon.save(icons_dir / f"{item_id}.png", format="PNG")
            self.icons_64[f"{MOD_ID}:{item_id}"] = icon

        # 3 fluid swatches as 64x64 NEAREST framed tiles
        for fl_id in MOD_FLUIDS:
            raw = load_mod_tex(f"fluid/{fl_id}_still").resize((56, 56), Image.Resampling.NEAREST)
            tile = Image.new("RGBA", (64, 64), BG_SLOT)
            tile.paste(raw, (4, 4), raw)
            d = ImageDraw.Draw(tile)
            d.rectangle([0, 0, 63, 63], outline=BRASS_MID, width=2)
            tile.save(icons_dir / f"fluid_{fl_id}.png", format="PNG")
            self.icons_64[f"fluid:{MOD_ID}:{fl_id}"] = tile

    def get_icon(self, item_or_fluid_id: str, size: int = 32, is_fluid: bool = False) -> Image.Image:
        if is_fluid:
            if item_or_fluid_id == "minecraft:water":
                tex = self.vanilla.get_texture("block/water_still")
                if tex is not None:
                    # Apply Minecraft water tint (#3F76E4)
                    tinted = Image.new("RGBA", tex.size)
                    sp, dp = tex.load(), tinted.load()
                    for y in range(tex.height):
                        for x in range(tex.width):
                            r, g, b, a = sp[x, y]
                            dp[x, y] = (int(r * 0.25), int(g * 0.52), int(b * 0.92), 255)
                    return tinted.resize((size, size), Image.Resampling.NEAREST)
                # Clean blue water swatch fallback
                w_img = Image.new("RGBA", (size, size), (46, 118, 214, 255))
                return w_img
            if item_or_fluid_id.startswith(f"{MOD_ID}:"):
                fl_name = item_or_fluid_id.split(":", 1)[1]
                raw = load_mod_tex(f"fluid/{fl_name}_still")
                return raw.resize((size, size), Image.Resampling.NEAREST)
            return make_fallback_badge(item_or_fluid_id, size)

        # Custom tag ore/dust icons
        if item_or_fluid_id in CUSTOM_TAG_COLORS:
            hi, dark, lbl = CUSTOM_TAG_COLORS[item_or_fluid_id]
            return make_custom_ore_icon(hi, dark, lbl, size)

        # Mod icons
        if item_or_fluid_id in self.icons_64:
            return self.icons_64[item_or_fluid_id].resize((size, size), Image.Resampling.NEAREST)

        # Vanilla blocks (2.5D iso)
        if item_or_fluid_id in VANILLA_BLOCK_FACES:
            t_p, l_p, r_p = VANILLA_BLOCK_FACES[item_or_fluid_id]
            ti = self.vanilla.get_texture(t_p)
            li = self.vanilla.get_texture(l_p)
            ri = self.vanilla.get_texture(r_p)
            if ti and li and ri:
                return render_iso_block(ti, li, ri, size)

        # Vanilla items
        if item_or_fluid_id.startswith("minecraft:"):
            path = item_or_fluid_id.split(":", 1)[1]
            im = self.vanilla.get_texture(f"item/{path}")
            if im is None:
                im = self.vanilla.get_texture(f"block/{path}")
            if im is not None:
                return im.resize((size, size), Image.Resampling.NEAREST)

        return make_fallback_badge(item_or_fluid_id, size)

    def resolve_ingredient_icon(self, ing: dict, size: int = 32) -> tuple[Image.Image, bool]:
        if "item" in ing:
            return self.get_icon(ing["item"], size), False
        if "tag" in ing:
            tag = ing["tag"]
            if tag in TAG_REPRESENTATIVE:
                rep_id, _ = TAG_REPRESENTATIVE[tag]
                return self.get_icon(rep_id, size), True
            return make_fallback_badge(tag, size), True
        return make_fallback_badge("?", size), False


def draw_slot_box(canvas: Image.Image, x: int, y: int, box_size: int, icon: Image.Image | None = None,
                  count_str: str | None = None, sub_badge: str | None = None, sub_color=TEXT_MUTED,
                  is_tag: bool = False, border_color=BORDER_SLOT) -> None:
    d = ImageDraw.Draw(canvas)
    d.rectangle([x, y, x + box_size - 1, y + box_size - 1], fill=BG_SLOT, outline=border_color, width=1)
    if icon is not None:
        pad = (box_size - icon.width) // 2
        canvas.paste(icon, (x + pad, y + pad), icon)
    if is_tag:
        # Subtle brass '#' pip at top-left to denote tag ingredient
        d.rectangle([x + 1, y + 1, x + 7, y + 9], fill=(32, 28, 20, 230))
        draw_pixel_text(canvas, x + 2, y + 2, "#", BRASS_LIGHT, 1, shadow=False)
    if count_str:
        tw = measure_pixel_text(count_str, 1)
        bx = x + box_size - tw - 3
        by = y + box_size - 9
        d.rectangle([bx - 1, by - 1, x + box_size - 2, y + box_size - 2], fill=(18, 20, 24, 215))
        draw_pixel_text(canvas, bx, by, count_str, TEXT_WHITE, 1, shadow=True)
    if sub_badge:
        tw = measure_pixel_text(sub_badge, 1)
        bx = x + (box_size - tw) // 2
        by = y + box_size + 3
        draw_pixel_text(canvas, bx, by, sub_badge, sub_color, 1, shadow=True)


def draw_arrow(canvas: Image.Image, x: int, y: int, width: int = 26, color=BRASS_LIGHT) -> None:
    d = ImageDraw.Draw(canvas)
    cy = y
    d.rectangle([x, cy - 2, x + width - 7, cy + 2], fill=BRASS_MID)
    d.rectangle([x, cy - 1, x + width - 6, cy + 1], fill=color)
    # Arrowhead pixels
    for step in range(7):
        ax = x + width - 7 + step
        half = 6 - step
        d.line([(ax, cy - half), (ax, cy + half)], fill=color)


def render_crafting_recipes(resolver: IconResolver) -> int:
    craft_dir = DATA / "recipe" / "crafting"
    out_dir = OUT_ROOT / "recipes"
    out_dir.mkdir(parents=True, exist_ok=True)
    count = 0

    for rp in sorted(craft_dir.glob("*.json")):
        data = json.loads(rp.read_text(encoding="utf-8"))
        rtype = data.get("type", "")
        result = data.get("result", {})
        res_id = result.get("id", "")
        res_count = int(result.get("count", 1))

        grid: list[list[dict | None]] = [[None] * 3 for _ in range(3)]
        if rtype == "minecraft:crafting_shaped":
            pattern = data.get("pattern", [])
            key_map = data.get("key", {})
            for r_idx, row in enumerate(pattern[:3]):
                for c_idx, ch in enumerate(row[:3]):
                    if ch != " " and ch in key_map:
                        grid[r_idx][c_idx] = key_map[ch]
        elif rtype == "minecraft:crafting_shapeless":
            ings = data.get("ingredients", [])
            for idx, ing in enumerate(ings[:9]):
                grid[idx // 3][idx % 3] = ing

        # Canvas: 248 x 146 crisp industrial recipe panel
        w, h = 248, 146
        img = Image.new("RGBA", (w, h), BG_PANEL)
        d = ImageDraw.Draw(img)
        d.rectangle([0, 0, w - 1, h - 1], outline=BORDER_OUTER, width=2)
        d.rectangle([4, 4, w - 5, h - 5], outline=(48, 53, 62, 255), width=1)
        # Brass corner rivets
        for rx, ry in [(6, 6), (w - 9, 6), (6, h - 9), (w - 9, h - 9)]:
            d.rectangle([rx, ry, rx + 2, ry + 2], fill=BRASS_MID)

        # 3x3 crafting grid (left)
        gx0, gy0 = 16, 15
        slot_sz = 36
        gap = 4
        for r in range(3):
            for c in range(3):
                sx = gx0 + c * (slot_sz + gap)
                sy = gy0 + r * (slot_sz + gap)
                ing = grid[r][c]
                if ing is not None:
                    ic, is_tag = resolver.resolve_ingredient_icon(ing, 32)
                    draw_slot_box(img, sx, sy, slot_sz, ic, is_tag=is_tag)
                else:
                    draw_slot_box(img, sx, sy, slot_sz, None)

        # Arrow
        draw_arrow(img, 144, h // 2, 28, BRASS_LIGHT)

        # Output slot (larger brass-framed slot)
        out_sz = 48
        ox, oy = 184, (h - out_sz) // 2
        out_icon = resolver.get_icon(res_id, 40)
        draw_slot_box(
            img, ox, oy, out_sz, out_icon,
            count_str=f"x{res_count}" if res_count > 1 else None,
            border_color=BRASS_LIGHT,
        )

        # Shapeless indicator pip if shapeless
        if rtype == "minecraft:crafting_shapeless":
            draw_pixel_text(img, 188, oy + out_sz + 8, "ANY", TEXT_MUTED, 1, shadow=True)

        img.save(out_dir / f"crafting_{rp.stem}.png", format="PNG")
        count += 1
    return count


def render_machine_recipes(resolver: IconResolver) -> int:
    machines_dir = DATA / "recipe" / "machines"
    out_dir = OUT_ROOT / "recipes"
    out_dir.mkdir(parents=True, exist_ok=True)
    count = 0

    for rp in sorted(machines_dir.rglob("*.json")):
        machine_id = rp.parent.name
        data = json.loads(rp.read_text(encoding="utf-8"))

        item_inputs = data.get("item_inputs", [])
        fluid_inputs = data.get("fluid_inputs", [])
        item_outputs = data.get("item_outputs", [])
        fluid_outputs = data.get("fluid_outputs", [])
        fe_t = int(data.get("energy_per_tick", 0))
        dur = int(data.get("duration_ticks", 20))
        secs = dur / 20.0

        # Layout slots dynamically so cards stay compact and crisp
        in_entries: list[tuple[Image.Image, str | None, str | None, tuple[int, int, int, int], bool]] = []
        for ii in item_inputs:
            ic, is_tag = resolver.resolve_ingredient_icon(ii["ingredient"], 32)
            cnt = int(ii.get("count", 1))
            in_entries.append((ic, f"x{cnt}", None, TEXT_WHITE, is_tag))
        for fi in fluid_inputs:
            fid = fi.get("fluid") or fi.get("fallback_fluid") or "minecraft:water"
            is_tag = "tag" in fi
            ic = resolver.get_icon(fid, 32, is_fluid=True)
            amt = int(fi.get("amount", 1000))
            in_entries.append((ic, None, f"{amt}mB", TEAL_GLOW, is_tag))

        out_entries: list[tuple[Image.Image, str | None, str | None, tuple[int, int, int, int], bool]] = []
        for io_item in item_outputs:
            tag = io_item.get("tag")
            fb = io_item.get("fallback", "minecraft:stone")
            if tag and tag in TAG_REPRESENTATIVE:
                ic = resolver.get_icon(TAG_REPRESENTATIVE[tag][0], 32)
                is_tag = True
            else:
                ic = resolver.get_icon(fb, 32)
                is_tag = bool(tag)
            cnt = int(io_item.get("count", 1))
            chance = float(io_item.get("chance", 1.0))
            nether = bool(io_item.get("nether_only", False))
            if nether:
                badge = f"{chance * 100:.1f}%[N]"
                bcol = CRIMSON
            elif chance < 1.0:
                badge = f"{int(round(chance * 100))}%"
                bcol = ORANGE_GLOW
            else:
                badge = None
                bcol = TEXT_MUTED
            out_entries.append((ic, f"x{cnt}" if cnt > 1 else None, badge, bcol, is_tag))
        for fo in fluid_outputs:
            fid = fo.get("fluid", "minecraft:water")
            ic = resolver.get_icon(fid, 32, is_fluid=True)
            amt = int(fo.get("amount", 1000))
            out_entries.append((ic, None, f"{amt}mB", TEAL_GLOW, False))

        in_cols = min(2, max(1, len(in_entries)))
        in_rows = max(1, math.ceil(len(in_entries) / in_cols))
        out_cols = min(4, max(1, len(out_entries)))
        out_rows = max(1, math.ceil(len(out_entries) / out_cols))

        cell_w = 50
        cell_h = 52
        header_h = 44
        body_rows = max(in_rows, out_rows)
        w = 24 + in_cols * cell_w + 46 + out_cols * cell_w + 16
        w = max(w, 290)
        h = header_h + body_rows * cell_h + 18

        img = Image.new("RGBA", (w, h), BG_PANEL)
        d = ImageDraw.Draw(img)
        d.rectangle([0, 0, w - 1, h - 1], outline=BORDER_OUTER, width=2)
        d.rectangle([4, 4, w - 5, header_h - 4], fill=BG_INNER, outline=(52, 58, 68, 255), width=1)

        # Header: Machine 2.5D icon + FE/t pill + duration pill
        m_icon = resolver.get_icon(f"{MOD_ID}:{machine_id}", 32)
        img.paste(m_icon, (10, 6), m_icon)

        fe_text = f"{fe_t} FE/t"
        sec_text = f"{secs:.1f}s"
        draw_pixel_text(img, 50, 16, fe_text, ORANGE_GLOW, 1, shadow=True)
        sec_x = 50 + measure_pixel_text(fe_text, 1) + 18
        draw_pixel_text(img, sec_x, 16, sec_text, TEAL_GLOW, 1, shadow=True)

        # Draw inputs
        in_x0 = 16
        in_y0 = header_h + 8
        for idx, (ic, cnt_s, sub_s, sub_c, is_tag) in enumerate(in_entries):
            c = idx % in_cols
            r = idx // in_cols
            sx = in_x0 + c * cell_w + 5
            sy = in_y0 + r * cell_h
            draw_slot_box(img, sx, sy, 38, ic, count_str=cnt_s, sub_badge=sub_s, sub_color=sub_c, is_tag=is_tag)

        # Arrow
        arrow_x = in_x0 + in_cols * cell_w + 8
        arrow_y = in_y0 + (body_rows * cell_h - 14) // 2
        draw_arrow(img, arrow_x, arrow_y, 28, BRASS_LIGHT)

        # Draw outputs
        out_x0 = arrow_x + 38
        for idx, (ic, cnt_s, sub_s, sub_c, is_tag) in enumerate(out_entries):
            c = idx % out_cols
            r = idx // out_cols
            sx = out_x0 + c * cell_w + 5
            sy = in_y0 + r * cell_h
            draw_slot_box(img, sx, sy, 38, ic, count_str=cnt_s, sub_badge=sub_s, sub_color=sub_c, is_tag=is_tag, border_color=BRASS_MID)

        img.save(out_dir / f"machine_{machine_id}_{rp.stem}.png", format="PNG")
        count += 1
    return count


def render_multiblock_blueprints(resolver: IconResolver) -> int:
    """
    Renders layered top-down 3x3 multiblock blueprints matching MultiblockPattern.java 1:1.
    Rows in each 3x3 slice: top row = back (b=2), middle = center (b=1), bottom = front (b=0, controller facing south).
    """
    out_dir = OUT_ROOT / "multiblocks"
    out_dir.mkdir(parents=True, exist_ok=True)

    # Top-down textures (16x16 -> 44x44 NEAREST)
    tex_casing = load_mod_tex("block/riveted_steel_casing").resize((44, 44), Image.Resampling.NEAREST)
    tex_frame = load_mod_tex("block/industrial_steel_frame").resize((44, 44), Image.Resampling.NEAREST)
    tex_glass = load_mod_tex("block/industrial_sight_glass_2").resize((44, 44), Image.Resampling.NEAREST)
    tex_bus = load_mod_tex("block/universal_bus_hatch").resize((44, 44), Image.Resampling.NEAREST)

    # Exact definitions from MultiblockPattern.java
    # Legend codes: K=Controller, C=Casing (or Bus), F=Steel Frame, G=Sight Glass, .=Air
    blueprints = [
        (
            "deep_crust_drill",
            "3x3x7",
            [
                ("Y=0", ["CCC", "CCC", "CKC"]),
                ("Y=1", ["CCC", "CCC", "CCC"]),
                ("Y=2..5 (x4)", ["F.F", ".F.", "F.F"]),
                ("Y=6", ["FFF", "FCF", "FFF"]),
            ],
        ),
        (
            "froth_flotation_cell",
            "3x3x3",
            [
                ("Y=0", ["CCC", "CCC", "CKC"]),
                ("Y=1", ["CGC", "G.G", "CGC"]),
                ("Y=2", ["CCC", "CCC", "CCC"]),
            ],
        ),
        (
            "acid_leaching_column",
            "3x3x6",
            [
                ("Y=0", ["CCC", "CCC", "CKC"]),
                ("Y=1..4 (x4)", ["CGC", "G.G", "CGC"]),
                ("Y=5", ["CCC", "CCC", "CCC"]),
            ],
        ),
        (
            "hpht_press",
            "3x3x4",
            [
                ("Y=0", ["CCC", "CCC", "CKC"]),
                ("Y=1..2 (x2)", ["F.F", ".C.", "F.F"]),
                ("Y=3", ["CCC", "CCC", "CCC"]),
            ],
        ),
        (
            "hydrothermal_autoclave",
            "3x3x3",
            [
                ("Y=0", ["CCC", "CCC", "CKC"]),
                ("Y=1", ["CCC", "GCG", "CGC"]),
                ("Y=2", ["CCC", "CCC", "CCC"]),
            ],
        ),
    ]

    for m_id, dims_label, layers in blueprints:
        tex_ctrl = load_mod_tex(f"block/{m_id}_front_on").resize((44, 44), Image.Resampling.NEAREST)
        n_layers = len(layers)
        cell = 46
        grid_px = cell * 3
        col_gap = 22
        pad_x = 18
        header_h = 46
        footer_h = 56
        w = pad_x * 2 + n_layers * grid_px + (n_layers - 1) * col_gap
        h = header_h + 22 + grid_px + 22 + footer_h

        img = Image.new("RGBA", (w, h), BG_PANEL)
        d = ImageDraw.Draw(img)
        d.rectangle([0, 0, w - 1, h - 1], outline=BORDER_OUTER, width=2)
        d.rectangle([4, 4, w - 5, header_h - 2], fill=BG_INNER, outline=(52, 58, 68, 255), width=1)

        # Header: 2.5D machine icon + dimensions pill
        m_iso = resolver.get_icon(f"{MOD_ID}:{m_id}", 34)
        img.paste(m_iso, (12, 6), m_iso)
        draw_pixel_text(img, 54, 15, dims_label, BRASS_LIGHT, 2, shadow=True)

        # Count total blocks across layers (respecting xN repeat suffix)
        counts = {"K": 0, "C": 0, "F": 0, "G": 0}
        for l_idx, (lbl, rows) in enumerate(layers):
            mult = 1
            if "(x" in lbl:
                mult = int(lbl.split("(x")[1].split(")")[0])
            lx = pad_x + l_idx * (grid_px + col_gap)
            ly = header_h + 22

            # Layer label centered above grid
            tw = measure_pixel_text(lbl, 1)
            draw_pixel_text(img, lx + (grid_px - tw) // 2, header_h + 8, lbl, TEAL_GLOW, 1, shadow=True)

            for r_i, row in enumerate(rows):
                for c_i, ch in enumerate(row):
                    if ch in counts:
                        counts[ch] += mult
                    cx = lx + c_i * cell
                    cy = ly + r_i * cell
                    d.rectangle([cx, cy, cx + cell - 1, cy + cell - 1], fill=BG_SLOT, outline=BORDER_SLOT, width=1)
                    if ch == "K":
                        img.paste(tex_ctrl, (cx + 1, cy + 1), tex_ctrl)
                        d.rectangle([cx, cy, cx + cell - 1, cy + cell - 1], outline=ORANGE_GLOW, width=2)
                    elif ch == "C":
                        img.paste(tex_casing, (cx + 1, cy + 1), tex_casing)
                    elif ch == "F":
                        img.paste(tex_frame, (cx + 1, cy + 1), tex_frame)
                    elif ch == "G":
                        img.paste(tex_glass, (cx + 1, cy + 1), tex_glass)
                    else:
                        # Air cell: subtle inner crosshatch
                        d.line([(cx + 16, cy + 23), (cx + 30, cy + 23)], fill=(54, 60, 70, 255))
                        d.line([(cx + 23, cy + 16), (cx + 23, cy + 30)], fill=(54, 60, 70, 255))

            # Front indicator chevron below Y=0
            if l_idx == 0:
                fx = lx + grid_px // 2
                fy = ly + grid_px + 6
                for s in range(5):
                    d.line([(fx - s, fy + s), (fx + s, fy + s)], fill=ORANGE_GLOW)

        # Footer legend: crisp 2.5D icons + exact block totals (+ Bus substitution indicator)
        fy0 = h - footer_h + 8
        d.line([(12, fy0 - 6), (w - 12, fy0 - 6)], fill=(52, 58, 68, 255))
        legend_items = [
            (f"{MOD_ID}:{m_id}", counts["K"], ORANGE_GLOW),
            (f"{MOD_ID}:riveted_steel_casing", counts["C"], TEXT_WHITE),
            (f"{MOD_ID}:industrial_steel_frame", counts["F"], TEXT_WHITE),
            (f"{MOD_ID}:industrial_sight_glass", counts["G"], TEAL_GLOW),
        ]
        cur_x = 16
        for item_id, cnt, col in legend_items:
            if cnt <= 0:
                continue
            ic = resolver.get_icon(item_id, 34)
            img.paste(ic, (cur_x, fy0), ic)
            txt = f"x{cnt}"
            draw_pixel_text(img, cur_x + 38, fy0 + 13, txt, col, 1, shadow=True)
            cur_x += 38 + measure_pixel_text(txt, 1) + 18

        # Show Universal Bus Hatch substitution pill (C <-> Bus)
        if cur_x + 90 <= w:
            ic_bus = resolver.get_icon(f"{MOD_ID}:universal_bus_hatch", 30)
            img.paste(ic_bus, (w - 92, fy0 + 2), ic_bus)
            draw_pixel_text(img, w - 56, fy0 + 13, "BUS", BRASS_LIGHT, 1, shadow=True)

        img.save(out_dir / f"{m_id}.png", format="PNG")

    return len(blueprints)


def main() -> int:
    vanilla = VanillaTextureLookup()
    try:
        resolver = IconResolver(vanilla)
        resolver.build_mod_icons()
        n_craft = render_crafting_recipes(resolver)
        n_mach = render_machine_recipes(resolver)
        n_multi = render_multiblock_blueprints(resolver)
        print(
            f"[render_doc_images] Generated {len(resolver.icons_64)} icons (64x64 NEAREST), "
            f"{n_craft} crafting grids, {n_mach} machine recipe cards, and {n_multi} multiblock blueprints "
            f"under docs/assets/ (vanilla jars scanned read-only: {len(vanilla._zips)})."
        )
        return 0
    finally:
        vanilla.close()


if __name__ == "__main__":
    sys.exit(main())
