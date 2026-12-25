#!/usr/bin/env python3
"""
Automated asset & data integrity auditor for Sustained Industry (`sustained_industry`).

Verifies 5 mandatory release gates:
  1. Every block has a BlockState JSON and every referenced model JSON exists.
  2. Every Model JSON texture reference exists as a valid PNG (16x16, or 16x(16*N) animated strip).
  3. Every registered item has an item model JSON with valid parent/textures.
  4. zh_cn.json and en_us.json exist, parse cleanly, share identical keys, and cover
     every block, item, fluid, creative tab, mode, tooltip, and diagnostic key.
  5. Every placeable block has a valid 1.21.1 loot_table JSON.
"""

from __future__ import annotations

import json
import sys
from pathlib import Path
from PIL import Image

MOD_ID = "sustained_industry"
ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "src" / "main" / "resources"
ASSETS = RES / "assets" / MOD_ID
DATA = RES / "data" / MOD_ID

PLACEABLE_BLOCKS = [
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

FLUIDS = [
    "drilling_mud",
    "polymetallic_slurry",
    "weak_acid_filtrate",
]

STANDALONE_ITEMS = [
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

ALL_ITEMS = PLACEABLE_BLOCKS + STANDALONE_ITEMS


def resolve_model_path(model_ref: str) -> Path | None:
    if model_ref.startswith("minecraft:"):
        return None
    if ":" in model_ref:
        ns, path = model_ref.split(":", 1)
    else:
        ns, path = MOD_ID, model_ref
    if ns != MOD_ID:
        return None
    return ASSETS / "models" / f"{path}.json"


def resolve_tex_path(tex_ref: str) -> Path | None:
    if tex_ref.startswith("#") or tex_ref.startswith("minecraft:"):
        return None
    if ":" in tex_ref:
        ns, path = tex_ref.split(":", 1)
    else:
        ns, path = MOD_ID, tex_ref
    if ns != MOD_ID:
        return None
    return ASSETS / "textures" / f"{path}.png"


def check_model(model_path: Path, errors: list[str], checked_models: set[Path], checked_tex: set[Path]) -> None:
    if model_path in checked_models:
        return
    checked_models.add(model_path)
    if not model_path.exists():
        errors.append(f"Missing model JSON: {model_path.relative_to(ROOT)}")
        return
    try:
        data = json.loads(model_path.read_text(encoding="utf-8"))
    except Exception as exc:
        errors.append(f"Invalid JSON in {model_path.relative_to(ROOT)}: {exc}")
        return

    parent = data.get("parent")
    if isinstance(parent, str):
        p_path = resolve_model_path(parent)
        if p_path is not None:
            check_model(p_path, errors, checked_models, checked_tex)

    for _, tex_ref in data.get("textures", {}).items():
        if not isinstance(tex_ref, str):
            continue
        t_path = resolve_tex_path(tex_ref)
        if t_path is None or t_path in checked_tex:
            continue
        checked_tex.add(t_path)
        if not t_path.exists():
            errors.append(f"Missing PNG texture: {t_path.relative_to(ROOT)} (referenced by {model_path.relative_to(ROOT)})")
            continue
        try:
            with Image.open(t_path) as im:
                w, h = im.size
                if w != 16 or h < 16 or (h % 16 != 0):
                    errors.append(f"Invalid texture resolution {w}x{h} for {t_path.relative_to(ROOT)} (expected 16x16 or 16x16*N)")
                if h > 16 and not Path(str(t_path) + ".mcmeta").exists():
                    errors.append(f"Animated texture missing .mcmeta: {t_path.relative_to(ROOT)}")
        except Exception as exc:
            errors.append(f"Unreadable PNG {t_path.relative_to(ROOT)}: {exc}")


def main() -> int:
    errors: list[str] = []
    checked_models: set[Path] = set()
    checked_tex: set[Path] = set()

    # 1. BlockStates & referenced block models
    for block in PLACEABLE_BLOCKS + FLUIDS:
        bs_path = ASSETS / "blockstates" / f"{block}.json"
        if not bs_path.exists():
            errors.append(f"Missing BlockState JSON: {bs_path.relative_to(ROOT)}")
            continue
        try:
            bs_data = json.loads(bs_path.read_text(encoding="utf-8"))
        except Exception as exc:
            errors.append(f"Invalid BlockState JSON {bs_path.relative_to(ROOT)}: {exc}")
            continue

        variants = bs_data.get("variants", {})
        if not variants:
            errors.append(f"Empty variants in BlockState: {bs_path.relative_to(ROOT)}")
        for v_val in variants.values():
            entries = v_val if isinstance(v_val, list) else [v_val]
            for entry in entries:
                mref = entry.get("model")
                if isinstance(mref, str):
                    mp = resolve_model_path(mref)
                    if mp is not None:
                        check_model(mp, errors, checked_models, checked_tex)

    # 2. Fluid textures directly referenced by FluidType
    for fl in FLUIDS:
        for kind in ("still", "flow"):
            p = ASSETS / "textures" / "fluid" / f"{fl}_{kind}.png"
            if not p.exists():
                errors.append(f"Missing fluid texture: {p.relative_to(ROOT)}")
            elif p not in checked_tex:
                checked_tex.add(p)
                with Image.open(p) as im:
                    w, h = im.size
                    if w != 16 or h < 16 or (h % 16 != 0):
                        errors.append(f"Invalid fluid texture dimensions {w}x{h}: {p.relative_to(ROOT)}")

    # 3. Item models
    for item in ALL_ITEMS:
        im_path = ASSETS / "models" / "item" / f"{item}.json"
        check_model(im_path, errors, checked_models, checked_tex)

    # 4. Languages (zh_cn.json and en_us.json)
    lang_files = {}
    for lang in ("en_us", "zh_cn"):
        lp = ASSETS / "lang" / f"{lang}.json"
        if not lp.exists():
            errors.append(f"Missing language file: {lp.relative_to(ROOT)}")
            continue
        try:
            lang_files[lang] = json.loads(lp.read_text(encoding="utf-8"))
        except Exception as exc:
            errors.append(f"Invalid lang JSON {lp.relative_to(ROOT)}: {exc}")

    required_keys = (
        [f"block.{MOD_ID}.{b}" for b in PLACEABLE_BLOCKS]
        + [f"item.{MOD_ID}.{i}" for i in STANDALONE_ITEMS]
        + [f"fluid_type.{MOD_ID}.{f}" for f in FLUIDS]
        + [f"tooltip.{MOD_ID}.{i}.summary" for i in ALL_ITEMS]
        + [f"tooltip.{MOD_ID}.{i}.detail" for i in ALL_ITEMS]
        + [
            f"itemGroup.{MOD_ID}",
            f"tooltip.{MOD_ID}.hold_shift",
            f"mode.{MOD_ID}.heap.off",
            f"mode.{MOD_ID}.heap.max",
            f"mode.{MOD_ID}.heap.min",
            f"message.{MOD_ID}.multiblock.formed",
            f"message.{MOD_ID}.multiblock.missing",
        ]
    )

    for lang, data in lang_files.items():
        for key in required_keys:
            if key not in data or not str(data[key]).strip():
                errors.append(f"Missing/empty translation key '{key}' in {lang}.json")

    if "en_us" in lang_files and "zh_cn" in lang_files:
        en_keys = set(lang_files["en_us"].keys())
        zh_keys = set(lang_files["zh_cn"].keys())
        for k in sorted(en_keys - zh_keys):
            errors.append(f"Key '{k}' present in en_us.json but missing in zh_cn.json")
        for k in sorted(zh_keys - en_keys):
            errors.append(f"Key '{k}' present in zh_cn.json but missing in en_us.json")

    # 5. Loot tables (1.21.1 singular loot_table)
    for block in PLACEABLE_BLOCKS:
        lt_path = DATA / "loot_table" / "blocks" / f"{block}.json"
        if not lt_path.exists():
            errors.append(f"Missing loot table: {lt_path.relative_to(ROOT)}")
        else:
            try:
                lt_data = json.loads(lt_path.read_text(encoding="utf-8"))
                if lt_data.get("type") != "minecraft:block" or not lt_data.get("pools"):
                    errors.append(f"Malformed loot table: {lt_path.relative_to(ROOT)}")
            except Exception as exc:
                errors.append(f"Invalid loot table JSON {lt_path.relative_to(ROOT)}: {exc}")

    # 6. Validate all recipe JSONs under data/sustained_industry/recipe
    recipe_dir = DATA / "recipe"
    recipe_count = 0
    if recipe_dir.exists():
        for rp in sorted(recipe_dir.rglob("*.json")):
            recipe_count += 1
            try:
                rdata = json.loads(rp.read_text(encoding="utf-8"))
                if "type" not in rdata:
                    errors.append(f"Recipe missing 'type': {rp.relative_to(ROOT)}")
            except Exception as exc:
                errors.append(f"Invalid recipe JSON {rp.relative_to(ROOT)}: {exc}")

    if errors:
        print(f"[verify_assets] FAILED with {len(errors)} error(s):")
        for e in errors:
            print(f"  - {e}")
        return 1

    print(
        f"[verify_assets] PASSED 100%! "
        f"Checked {len(PLACEABLE_BLOCKS)} blocks, {len(FLUIDS)} fluids, {len(ALL_ITEMS)} items, "
        f"{len(checked_models)} models, {len(checked_tex)} PNG textures, {recipe_count} recipes, "
        f"and {len(lang_files.get('en_us', {}))} bilingual translation keys."
    )
    return 0


if __name__ == "__main__":
    sys.exit(main())
